package app.together.api.support

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.interfaces.ECPrivateKey
import java.security.interfaces.ECPublicKey
import java.security.interfaces.RSAPrivateKey
import java.security.interfaces.RSAPublicKey
import java.security.spec.ECGenParameterSpec
import java.time.Instant
import java.util.Base64
import java.util.concurrent.Executors

/** A local identity provider: serves a key set over HTTP and signs tokens with its keys. */
object TestIssuer {
    const val ISSUER = "https://issuer.test"
    const val AUDIENCE = "together-api"

    private class Key(val id: String, val pair: KeyPair, val alg: String? = null)

    private fun rsa(id: String, alg: String? = null) = Key(id, KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair(), alg)
    private fun ec(id: String, curve: String) = Key(id, KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec(curve)) }.generateKeyPair())

    private val KEY = rsa("test-key")
    private val OTHER_KEY = rsa("test-key") // same id, different key: a bad signature
    private val NEXT_KEY = rsa("next-key")
    private val THIRD_KEY = rsa("third-key")
    private val STRANGER_KEY = rsa("stranger-key")
    private val EC_KEY = ec("ec-key", "secp256r1")
    private val EC384_KEY = ec("ec384-key", "secp384r1")
    private val EC521_KEY = ec("ec521-key", "secp521r1")
    private val RS512_KEY = rsa("rs512-key", alg = "RS512") // a key that names its algorithm

    private val DEFAULT = listOf(KEY, EC_KEY, EC384_KEY, EC521_KEY, RS512_KEY)

    @Volatile private var published = DEFAULT
    @Volatile private var failStatus = 0
    @Volatile private var stallMillis = 0L
    @Volatile private var brokenBody: String? = null

    private val server: HttpServer by lazy {
        HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            executor = Executors.newCachedThreadPool()
            createContext("/jwks.json") { exchange ->
                if (stallMillis > 0) Thread.sleep(stallMillis)
                val (status, body) = when {
                    failStatus != 0 -> failStatus to "{}"
                    brokenBody != null -> 200 to brokenBody!!
                    else -> 200 to keySet()
                }
                val bytes = body.toByteArray()
                exchange.responseHeaders.add("Content-Type", "application/json")
                exchange.sendResponseHeaders(status, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            }
            start()
        }
    }

    val jwkSetUri: String get() = "http://127.0.0.1:${server.address.port}/jwks.json"

    /** The provider starts publishing a second signing key, as on a key rotation. */
    fun rotate() { published = listOf(KEY, EC_KEY, NEXT_KEY) }

    /** A second rotation: the provider adds a third signing key. */
    fun rotateAgain() { published = listOf(KEY, EC_KEY, NEXT_KEY, THIRD_KEY) }

    /** The provider stops publishing the first key and signs with the next one. */
    fun retire() { published = listOf(EC_KEY, NEXT_KEY) }

    /** The provider publishes only the first key. */
    fun single() { published = listOf(KEY) }

    /** The provider replaces its only key with the next one. */
    fun replaceSingle() { published = listOf(NEXT_KEY) }

    /** The key set endpoint answers [status], as when the provider is down. */
    fun fail(status: Int = 503) { failStatus = status }

    /** The key set endpoint answers 200 with this body instead of the keys. */
    fun serve(body: String) { brokenBody = body }

    /** The key set endpoint answers only after this long. */
    fun stall(millis: Long) { stallMillis = millis }

    fun reset() {
        published = DEFAULT
        failStatus = 0
        stallMillis = 0
        brokenBody = null
    }

    fun token(
        sub: String? = "user-1",
        issuer: String = ISSUER,
        audience: String = AUDIENCE,
        audiences: List<String> = listOf(audience),
        notBefore: Instant? = null,
        issuedAt: Instant = Instant.now(),
        expiresAt: Instant? = Instant.now().plusSeconds(300),
        key: String = "test-key",
        algorithm: String = "RS256",
        withKeyId: Boolean = true,
    ): String {
        val builder = JWT.create().withIssuer(issuer).withAudience(*audiences.toTypedArray()).withIssuedAt(issuedAt)
        if (expiresAt != null) builder.withExpiresAt(expiresAt)
        if (sub != null) builder.withSubject(sub)
        if (notBefore != null) builder.withNotBefore(notBefore)
        val signer = when (algorithm) {
            "none" -> Algorithm.none()
            // Algorithm confusion: HMAC keyed with the published RSA key's bytes.
            "HS256" -> Algorithm.HMAC256(KEY.pair.public.encoded)
            // The published RSA key names no alg, so Ktor verifies with RS256 and must refuse this.
            "RS512" -> Algorithm.RSA512(KEY.pair.public as RSAPublicKey, KEY.pair.private as RSAPrivateKey)
            "ES256" -> Algorithm.ECDSA256(EC_KEY.pair.public as ECPublicKey, EC_KEY.pair.private as ECPrivateKey)
            "ES384" -> Algorithm.ECDSA384(EC384_KEY.pair.public as ECPublicKey, EC384_KEY.pair.private as ECPrivateKey)
            "ES512" -> Algorithm.ECDSA512(EC521_KEY.pair.public as ECPublicKey, EC521_KEY.pair.private as ECPrivateKey)
            "RS512-KEY" -> Algorithm.RSA512(RS512_KEY.pair.public as RSAPublicKey, RS512_KEY.pair.private as RSAPrivateKey)
            // The key names RS512, so a token signed RS256 with it must be refused.
            "RS256-ON-RS512" -> Algorithm.RSA256(RS512_KEY.pair.public as RSAPublicKey, RS512_KEY.pair.private as RSAPrivateKey)
            else -> {
                val signing = when (key) {
                    "next-key" -> NEXT_KEY
                    "third-key" -> THIRD_KEY
                    "stranger-key" -> STRANGER_KEY
                    "other-key" -> OTHER_KEY
                    else -> KEY
                }
                Algorithm.RSA256(signing.pair.public as RSAPublicKey, signing.pair.private as RSAPrivateKey)
            }
        }
        val kid = when (algorithm) {
            "ES256" -> EC_KEY.id
            "ES384" -> EC384_KEY.id
            "ES512" -> EC521_KEY.id
            "RS512-KEY", "RS256-ON-RS512" -> RS512_KEY.id
            "none" -> null
            else -> if (key == "other-key") KEY.id else key
        }
        if (kid != null && withKeyId) builder.withKeyId(kid)
        return builder.sign(signer)
    }

    private fun keySet(): String = published.joinToString(",", """{"keys":[""", "]}") { jwk(it) }

    private fun jwk(key: Key): String = when (val public = key.pair.public) {
        is RSAPublicKey -> """{"kty":"RSA","kid":"${key.id}","use":"sig",${key.alg?.let { "\"alg\":\"$it\"," } ?: ""}"n":"${b64(public.modulus.toByteArray())}","e":"${b64(public.publicExponent.toByteArray())}"}"""
        is ECPublicKey -> {
            val size = (public.params.curve.field.fieldSize + 7) / 8
            """{"kty":"EC","kid":"${key.id}","use":"sig","crv":"P-${public.params.curve.field.fieldSize}","x":"${b64(public.w.affineX.toByteArray(), size)}","y":"${b64(public.w.affineY.toByteArray(), size)}"}"""
        }
        else -> error("unsupported key")
    }

    private fun b64(bytes: ByteArray, size: Int? = null): String {
        val unsigned = bytes.dropWhile { it == 0.toByte() }.toByteArray()
        val sized = if (size != null && unsigned.size < size) ByteArray(size - unsigned.size) + unsigned else unsigned
        return Base64.getUrlEncoder().withoutPadding().encodeToString(sized)
    }
}

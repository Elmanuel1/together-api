package app.together.api.auth

import app.together.api.support.Scenarios
import app.together.api.support.TestIssuer
import app.together.api.support.call
import app.together.api.support.callWithHeader
import app.together.api.support.withApi
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldBeEmpty
import io.kotest.matchers.string.shouldStartWith
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import java.time.Instant
import java.time.temporal.ChronoUnit

class AuthScenariosTest : FunSpec({
    val endpoints = mapOf(
        "profile-read" to ("GET" to "/v1/me"),
        "profile-save" to ("PUT" to "/v1/me"),
        "account-delete" to ("DELETE" to "/v1/me"),
        "invite-create" to ("POST" to "/v1/invites"),
        "invite-preview" to ("POST" to "/v1/invite-previews"),
        "invite-accept" to ("POST" to "/v1/couples"),
        "event-post" to ("POST" to "/v1/couples/c1/events"),
        "event-read" to ("GET" to "/v1/couples/c1/events"),
        "event-delete" to ("DELETE" to "/v1/couples/c1/events/e1"),
        "couple-unlink" to ("PATCH" to "/v1/couples/c1"),
        "push-tokens" to ("PUT" to "/v1/me/push-tokens/00000000-0000-4000-8000-000000000001"),
        "push-token-delete" to ("DELETE" to "/v1/me/push-tokens/00000000-0000-4000-8000-000000000001"),
    )

    fun tokenFor(kind: String): String {
        val now = Instant.now().truncatedTo(ChronoUnit.SECONDS)
        return when (kind) {
            "valid" -> TestIssuer.token()
            "expired-58s" -> TestIssuer.token(expiresAt = now.minusSeconds(58))
            "not-yet-valid-59s" -> TestIssuer.token(notBefore = now.plusSeconds(59))
            "expired-62s" -> TestIssuer.token(expiresAt = now.minusSeconds(62))
            "not-yet-valid-62s" -> TestIssuer.token(notBefore = now.plusSeconds(62))
            "wrong-issuer" -> TestIssuer.token(issuer = "https://someone-else.test")
            "wrong-audience" -> TestIssuer.token(audience = "another-api")
            "bad-signature" -> TestIssuer.token(key = "other-key")
            "no-sub" -> TestIssuer.token(sub = null)
            "empty-sub" -> TestIssuer.token(sub = "")
            "blank-sub" -> TestIssuer.token(sub = "   ")
            "alg-none" -> TestIssuer.token(algorithm = "none")
            "alg-hs256" -> TestIssuer.token(algorithm = "HS256")
            "es256" -> TestIssuer.token(algorithm = "ES256")
            "es384" -> TestIssuer.token(algorithm = "ES384")
            "aud-list-with-api" -> TestIssuer.token(audiences = listOf(TestIssuer.AUDIENCE, "https://issuer.test/userinfo"))
            "aud-list-without-api" -> TestIssuer.token(audiences = listOf("other", "https://issuer.test/userinfo"))
            "rs512-key-alg" -> TestIssuer.token(algorithm = "RS512-KEY")
            "rs256-on-rs512-key" -> TestIssuer.token(algorithm = "RS256-ON-RS512")
            "no-exp" -> TestIssuer.token(expiresAt = null)
            "iat-future-58s" -> TestIssuer.token(issuedAt = now.plusSeconds(58))
            "iat-future-62s" -> TestIssuer.token(issuedAt = now.plusSeconds(62))
            "rs512-no-alg" -> TestIssuer.token(algorithm = "RS512")
            "no-kid" -> TestIssuer.token(withKeyId = false)
            else -> error("unknown token kind $kind")
        }
    }

    fun headerFor(kind: String): String? = when (kind) {
        "missing" -> null
        "empty-bearer" -> "Bearer "
        "malformed-jwt" -> "Bearer abc"
        "basic-scheme" -> "Basic dXNlcjpwYXNz"
        else -> "Bearer ${tokenFor(kind)}"
    }

    // The /v1 endpoints aren't built yet, so a request whose token passes reaches routing and gets 404.
    Scenarios.of("auth", listOf("API-001", "API-002")).forEach { scenario ->
        test("${scenario["ID"]}: ${scenario["token"]} token on ${scenario["endpoint"]}") {
            val (method, path) = endpoints.getValue(scenario.getValue("endpoint"))
            withApi {
                // Start the app first, so the token's time offsets aren't eaten by start-up.
                startApplication()
                call("/livez")
                val header = headerFor(scenario.getValue("token"))
                val response = callWithHeader(path, header, method)
                if (scenario["Proves"] == "API-001") {
                    response.status shouldBe HttpStatusCode.Unauthorized
                    response.headers[HttpHeaders.WWWAuthenticate].orEmpty() shouldStartWith "Bearer"
                    response.bodyAsText().shouldBeEmpty()
                } else {
                    response.status shouldBe HttpStatusCode.NotFound
                    callWithHeader("/test/whoami", header).bodyAsText() shouldBe "user-1"
                }
            }
        }
    }
})

package app.together.api.auth

import app.together.api.support.TestIssuer
import app.together.api.support.call
import app.together.api.support.testSettings
import app.together.api.support.withApi
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.longs.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.kotest.matchers.string.shouldStartWith
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import java.net.ServerSocket
import java.time.Duration
import java.time.Instant

// Each test runs a fresh application, so its key cache starts empty.
class KeySetTest : FunSpec({
    afterTest { TestIssuer.reset() }

    // A passing token reaches routing, where every /v1 path is 404 until it is built.
    fun HttpResponse.accepted() = status shouldBe HttpStatusCode.NotFound

    suspend fun HttpResponse.unavailable() {
        status shouldBe HttpStatusCode.ServiceUnavailable
        bodyAsText() shouldContain "\"code\":\"api.auth.unavailable\""
        headers[HttpHeaders.ContentType]!! shouldStartWith "application/problem+json"
    }

    test("API-009 (a): a token signed with the provider's new key is accepted after a key rotation") {
        withApi {
            call("/v1/me", TestIssuer.token()).accepted()
            TestIssuer.rotate()
            call("/v1/me", TestIssuer.token(key = "next-key")).accepted()
        }
    }

    test("API-009 (b): with nothing cached and the key-set host refusing connections, a token gets 503") {
        val closedPort = ServerSocket(0).use { it.localPort }
        withApi(testSettings(jwkSetUri = "http://127.0.0.1:$closedPort/jwks.json")) {
            call("/v1/me", TestIssuer.token()).unavailable()
        }
    }

    test("API-009 (d): two rotations seconds apart; a token signed with the second new key is accepted at once") {
        withApi {
            call("/v1/me", TestIssuer.token()).accepted()
            TestIssuer.rotate()
            call("/v1/me", TestIssuer.token(key = "next-key")).accepted()
            TestIssuer.rotateAgain()
            call("/v1/me", TestIssuer.token(key = "third-key")).accepted()
        }
    }

    test("API-009 (e): a key-set host that never answers gets 503 within the read timeout") {
        TestIssuer.stall(10_000)
        withApi(testSettings(overrides = arrayOf("TOGETHER_AUTH_KEY_SET_READ_TIMEOUT" to "1s"))) {
            val started = System.nanoTime()
            call("/v1/me", TestIssuer.token()).unavailable()
            Duration.ofNanos(System.nanoTime() - started).toMillis() shouldBeLessThan 3_000
        }
    }

    test("API-009 (f): a key id missing from a freshly fetched key set gets 401") {
        withApi {
            call("/v1/me", TestIssuer.token(key = "stranger-key")).status shouldBe HttpStatusCode.Unauthorized
        }
    }

    test("API-009 (g): with nothing cached, a key-set host answering 500 gets 503") {
        TestIssuer.fail(500)
        withApi { call("/v1/me", TestIssuer.token()).unavailable() }
    }

    test("API-009 (h): a key set that is not valid JSON gets 503") {
        TestIssuer.serve("{not json")
        withApi { call("/v1/me", TestIssuer.token()).unavailable() }
    }

    test("API-009 (j): once a new key id refreshes the key set, a key the provider withdrew gets 401") {
        withApi {
            call("/v1/me", TestIssuer.token()).accepted()
            TestIssuer.retire()
            call("/v1/me", TestIssuer.token(key = "next-key")).accepted()
            call("/v1/me", TestIssuer.token()).status shouldBe HttpStatusCode.Unauthorized
        }
    }

    test("API-009 (c): a fetched key id is still accepted during an outage, with no refetch") {
        withApi {
            call("/v1/me", TestIssuer.token()).accepted()
            TestIssuer.fail()
            call("/v1/me", TestIssuer.token()).accepted()
        }
    }

    test("API-009 (l): with one key in the set, a token with no kid is accepted") {
        TestIssuer.single()
        withApi { call("/v1/me", TestIssuer.token(withKeyId = false)).accepted() }
    }

    test("API-009 (m): a key entry without kty gets 503; an empty, absent or non-list key list gets 401") {
        TestIssuer.serve("""{"keys":[{"kid":"test-key","use":"sig"}]}""")
        withApi { call("/v1/me", TestIssuer.token()).unavailable() }
        TestIssuer.serve("""{"keys":[]}""")
        withApi { call("/v1/me", TestIssuer.token()).status shouldBe HttpStatusCode.Unauthorized }
        TestIssuer.serve("{}")
        withApi { call("/v1/me", TestIssuer.token()).status shouldBe HttpStatusCode.Unauthorized }
        TestIssuer.serve("""{"keys":{}}""")
        withApi { call("/v1/me", TestIssuer.token()).status shouldBe HttpStatusCode.Unauthorized }
    }

    test("API-009 (n): with the key-set host stalled, a fetched key id is answered at once while unknown key ids wait") {
        withApi(testSettings(overrides = arrayOf("TOGETHER_AUTH_KEY_SET_READ_TIMEOUT" to "1s"))) {
            call("/v1/me", TestIssuer.token()).accepted()
            TestIssuer.stall(10_000)
            coroutineScope {
                val waiting = (1..2).map { async { call("/v1/me", TestIssuer.token(key = "next-key")) } }
                delay(200)
                val started = System.nanoTime()
                call("/v1/me", TestIssuer.token()).accepted()
                Duration.ofNanos(System.nanoTime() - started).toMillis() shouldBeLessThan 500
                val unknownStarted = System.nanoTime()
                waiting.forEach { it.await().unavailable() }
                // Two fetches in turn, each cut off by the 1 s read timeout (the 5 s connect timeout never applies here).
                Duration.ofNanos(System.nanoTime() - unknownStarted).toMillis() shouldBeLessThan 2 * 6_000
            }
        }
    }

    test("API-009 (o): a token with no kid against a two-key set gets 401 with the host up and 503 with it down") {
        withApi {
            call("/v1/me", TestIssuer.token(withKeyId = false)).status shouldBe HttpStatusCode.Unauthorized
            TestIssuer.fail()
            call("/v1/me", TestIssuer.token(withKeyId = false)).unavailable()
        }
    }

    test("API-009 (d): no rate limit: more than 10 token checks in a minute are all accepted") {
        withApi {
            repeat(12) { call("/v1/me", TestIssuer.token()).accepted() }
        }
    }

    test("an I/O failure unrelated to the key set stays a 500, not a 503") {
        withApi {
            val response = call("/test/io-failure")
            response.status shouldBe HttpStatusCode.InternalServerError
            (response.bodyAsText().contains("api.auth.unavailable")) shouldBe false
        }
    }

    test("API-009 (p): with one key and no-kid tokens, a key replaced by the provider is not refetched: 401") {
        TestIssuer.single()
        withApi {
            call("/v1/me", TestIssuer.token(withKeyId = false)).accepted()
            TestIssuer.replaceSingle()
            call("/v1/me", TestIssuer.token(key = "next-key", withKeyId = false)).status shouldBe HttpStatusCode.Unauthorized
        }
    }

    test("API-009 (i): the leeway setting reaches the verifier: with 30s, a token expired by 45s gets 401") {
        withApi(testSettings(overrides = arrayOf("TOGETHER_AUTH_CLOCK_LEEWAY" to "30s"))) {
            startApplication()
            call("/v1/me", TestIssuer.token(expiresAt = Instant.now().minusSeconds(45))).status shouldBe HttpStatusCode.Unauthorized
            call("/v1/me", TestIssuer.token(expiresAt = Instant.now().minusSeconds(20))).accepted()
        }
    }

    test("API-009 (i): the audience setting reaches the verifier") {
        withApi(testSettings(overrides = arrayOf("TOGETHER_AUTH_AUDIENCE" to "other"))) {
            call("/v1/me", TestIssuer.token()).status shouldBe HttpStatusCode.Unauthorized
            call("/v1/me", TestIssuer.token(audience = "other")).accepted()
        }
    }

    test("API-002: a token signed ES512 with a published P-521 key is accepted") {
        withApi { call("/v1/me", TestIssuer.token(algorithm = "ES512")).accepted() }
    }

    test("API-009 (k): during an outage an unknown key id gets 503 and a cached key id is still accepted right after") {
        withApi {
            call("/v1/me", TestIssuer.token()).accepted()
            TestIssuer.fail()
            call("/v1/me", TestIssuer.token(key = "next-key")).unavailable()
            call("/v1/me", TestIssuer.token()).accepted()
        }
    }
})

package app.together.api.support

import app.together.api.AuthSettings
import app.together.api.module
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.principal
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import io.ktor.server.testing.ApplicationTestBuilder
import java.io.IOException
import io.ktor.server.testing.testApplication

/** The shipped defaults (read through [AuthSettings.from]), pointed at the local issuer; [overrides] set other variables. */
fun testSettings(jwkSetUri: String = TestIssuer.jwkSetUri, vararg overrides: Pair<String, String>): AuthSettings {
    val env = mapOf("TOGETHER_AUTH_ISSUER" to TestIssuer.ISSUER, "TOGETHER_AUTH_JWK_SET_URI" to jwkSetUri) + overrides
    return AuthSettings.from(env::get)
}

/** Runs [block] against a fresh application, so no key set is cached from an earlier test. */
fun withApi(settings: AuthSettings = testSettings(), block: suspend ApplicationTestBuilder.() -> Unit) =
    testApplication {
        application {
            module(settings)
            routing {
                // Test-only: who a request ran as, outside /v1.
                authenticate { get("/test/whoami") { call.respondText(call.principal<JWTPrincipal>()!!.subject!!) } }
                // Test-only: an I/O failure that has nothing to do with the key set.
                get("/test/io-failure") { throw IOException("disk") }
            }
        }
        block()
    }

suspend fun ApplicationTestBuilder.call(path: String, token: String? = null, method: String = "GET"): HttpResponse =
    callWithHeader(path, token?.let { "Bearer $it" }, method)

/** Sends [authorization] as the whole Authorization header, for headers that aren't a bearer JWT. */
suspend fun ApplicationTestBuilder.callWithHeader(path: String, authorization: String?, method: String = "GET"): HttpResponse =
    client.request(path) {
        this.method = HttpMethod.parse(method)
        if (authorization != null) header(HttpHeaders.Authorization, authorization)
    }

package app.together.api

import com.auth0.jwk.JwkException
import com.auth0.jwk.JwkProviderBuilder
import com.auth0.jwt.RegisteredClaims
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.jwt.jwt
import io.ktor.server.plugins.statuspages.StatusPagesConfig
import io.ktor.server.response.respondText
import java.io.IOException
import java.net.URI
import org.slf4j.LoggerFactory

private val log = LoggerFactory.getLogger("app.together.api.Authentication")

private const val KEY_SET_UNAVAILABLE =
    """{"type":"about:blank","title":"Service Unavailable","status":503,"code":"api.auth.unavailable"}"""

// Library settings only: jwks-rsa fetches the keys (refetching on any unknown key id), java-jwt checks the token,
// Ktor answers 401.
fun Application.configureAuthentication(settings: AuthSettings) {
    val keys = JwkProviderBuilder(URI(settings.jwkSetUri).toURL())
        .cached(false) // the fetcher keeps its own key list; a second, 10-hour cache would hide withdrawn keys
        // jwks-rsa's default bucket (10 a minute) would count every token check once the cache is off.
        .rateLimited(false)
        .timeouts(settings.keySetConnectTimeout.toMillis().toInt(), settings.keySetReadTimeout.toMillis().toInt())
        .build()

    install(Authentication) {
        jwt {
            verifier(keys, settings.issuer) {
                withAudience(settings.audience)
                withClaimPresence(RegisteredClaims.EXPIRES_AT) // java-jwt checks exp only when present
                acceptLeeway(settings.clockLeeway.seconds)
            }
            validate { credential -> credential.payload.subject?.takeIf { it.isNotBlank() }?.let { JWTPrincipal(credential.payload) } }
        }
    }
}

/** Ktor rethrows a key-set fetch failure as an IOException instead of answering; it means "try again later". */
fun StatusPagesConfig.keySetUnavailable() {
    exception<IOException> { call, cause ->
        // Coroutine stack-trace recovery may hand us a copy whose cause is the original exception.
        val keySetFailure = generateSequence<Throwable>(cause) { it.cause }.firstOrNull { it is JwkException } ?: throw cause
        log.warn("Token not checked, identity provider unavailable: {}", keySetFailure.message)
        call.respondText(KEY_SET_UNAVAILABLE, ContentType("application", "problem+json"), HttpStatusCode.ServiceUnavailable)
    }
}

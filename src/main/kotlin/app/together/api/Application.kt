package app.together.api

import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.auth.authenticate
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.route
import io.ktor.server.routing.routing

fun main() {
    val settings = AuthSettings.from(System::getenv)
    embeddedServer(Netty, port = System.getenv("PORT")?.takeIf { it.isNotBlank() }?.toInt() ?: 8080) {
        module(settings)
    }.start(wait = true)
}

fun Application.module(settings: AuthSettings) {
    configureAuthentication(settings)
    // The one StatusPages install: every error mapping is registered here.
    install(StatusPages) {
        keySetUnavailable()
    }
    routing {
        get("/livez") { call.respondText("""{"status":"UP"}""", ContentType.Application.Json) }
        get("/readyz") { call.respondText("""{"status":"UP"}""", ContentType.Application.Json) }
        authenticate {
            // Every /v1 path needs a token, built or not: a request reaches routing only once its token passes.
            route("/v1/{...}") {
                handle { call.respondText("", status = HttpStatusCode.NotFound) }
            }
        }
    }
}

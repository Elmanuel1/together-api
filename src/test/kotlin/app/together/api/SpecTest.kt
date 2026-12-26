package app.together.api

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.io.File

// specs/openapi.yaml is the contract the apps build against: it must name every endpoint and every error code
// the requirements define, and nothing else.
class SpecTest : FunSpec({
    val specFile = File("specs/openapi.yaml")
    val requirements = File(".specs/couples-v1/requirements.md").readText()
    val codePattern = Regex("""api(\.[a-z][A-Za-z]*)+""")

    test("the spec names exactly the endpoints the requirements define") {
        // Every key under a path other than these path-level fields is an operation, so a stray head or
        // options operation counts too.
        val pathFields = setOf("parameters", "summary", "description", "servers", "\$ref")
        val paths = ObjectMapper(YAMLFactory()).readTree(specFile).path("paths")
        val operations = paths.properties().flatMap { (path, item) ->
            item.properties().map { it.key }.filter { it !in pathFields }.map { "${it.uppercase()} $path" }
        }.toSet()
        operations shouldBe setOf(
            "GET /livez", "GET /readyz",
            "GET /v1/me", "PUT /v1/me", "DELETE /v1/me",
            "PUT /v1/me/push-tokens/{installationId}", "DELETE /v1/me/push-tokens/{installationId}",
            "POST /v1/invites", "POST /v1/invite-previews", "POST /v1/couples",
            "PATCH /v1/couples/{coupleId}",
            "GET /v1/couples/{coupleId}/events", "POST /v1/couples/{coupleId}/events",
            "DELETE /v1/couples/{coupleId}/events/{eventId}",
        )
    }

    test("the spec carries exactly the error codes the requirements define") {
        val inSpec = codePattern.findAll(specFile.readText()).map { it.value }.toSet()
        val inRequirements = codePattern.findAll(requirements).map { it.value }.toSet()
        inSpec shouldBe inRequirements
    }
})

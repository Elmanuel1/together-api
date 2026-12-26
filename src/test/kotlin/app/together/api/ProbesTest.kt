package app.together.api

import app.together.api.support.call
import app.together.api.support.withApi
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode

class ProbesTest : FunSpec({
    listOf("/livez", "/readyz").forEach { path ->
        test("API-065: $path answers 200 without a token and shows no details") {
            withApi {
                val response = call(path)
                response.status shouldBe HttpStatusCode.OK
                response.bodyAsText() shouldBe """{"status":"UP"}"""
            }
        }
    }
})

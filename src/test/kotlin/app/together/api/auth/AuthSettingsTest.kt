package app.together.api.auth

import app.together.api.AuthSettings
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.Duration

class AuthSettingsTest : FunSpec({
    val required = mapOf("TOGETHER_AUTH_ISSUER" to "https://issuer.test", "TOGETHER_AUTH_JWK_SET_URI" to "https://issuer.test/jwks.json")

    test("API-009 (i): key-set timeouts default to 5 s, the clock leeway to 60 s, the audience to together-api") {
        val settings = AuthSettings.from(required::get)
        settings.keySetConnectTimeout shouldBe Duration.ofSeconds(5)
        settings.keySetReadTimeout shouldBe Duration.ofSeconds(5)
        settings.clockLeeway shouldBe Duration.ofSeconds(60)
        settings.audience shouldBe "together-api"
    }

    test("API-009 (i): each setting is read from its variable") {
        val settings = AuthSettings.from((required + mapOf(
            "TOGETHER_AUTH_KEY_SET_CONNECT_TIMEOUT" to "3s",
            "TOGETHER_AUTH_KEY_SET_READ_TIMEOUT" to "7s",
            "TOGETHER_AUTH_CLOCK_LEEWAY" to "30s",
            "TOGETHER_AUTH_AUDIENCE" to "other",
        ))::get)
        settings.keySetConnectTimeout shouldBe Duration.ofSeconds(3)
        settings.keySetReadTimeout shouldBe Duration.ofSeconds(7)
        settings.clockLeeway shouldBe Duration.ofSeconds(30)
        settings.audience shouldBe "other"
    }

    val issuer = "TOGETHER_AUTH_ISSUER" to "https://issuer.test"
    val keySet = "TOGETHER_AUTH_JWK_SET_URI" to "http://localhost/jwks.json"

    test("API-082: the issuer is required, and a blank one counts as missing") {
        shouldThrow<IllegalStateException> { AuthSettings.from(mapOf(keySet)::get) }
        shouldThrow<IllegalStateException> { AuthSettings.from(mapOf(keySet, "TOGETHER_AUTH_ISSUER" to " ")::get) }
    }

    test("API-082: the key-set address is required, and a blank one counts as missing") {
        shouldThrow<IllegalStateException> { AuthSettings.from(mapOf(issuer)::get) }
        shouldThrow<IllegalStateException> { AuthSettings.from(mapOf(issuer, "TOGETHER_AUTH_JWK_SET_URI" to "")::get) }
    }

    test("API-082: a zero or negative timeout, or a negative leeway, is refused at start-up") {
        for ((name, value) in listOf(
            "TOGETHER_AUTH_KEY_SET_CONNECT_TIMEOUT" to "0s",
            "TOGETHER_AUTH_KEY_SET_CONNECT_TIMEOUT" to "-1s",
            "TOGETHER_AUTH_KEY_SET_READ_TIMEOUT" to "0s",
            "TOGETHER_AUTH_KEY_SET_READ_TIMEOUT" to "-1s",
            "TOGETHER_AUTH_CLOCK_LEEWAY" to "-1s",
        )) shouldThrow<IllegalStateException> { AuthSettings.from(mapOf(issuer, keySet, name to value)::get) }
        AuthSettings.from(mapOf(issuer, keySet, "TOGETHER_AUTH_CLOCK_LEEWAY" to "0s")::get).clockLeeway shouldBe Duration.ZERO
    }

    test("API-082: blank optional settings take their defaults") {
        val settings = AuthSettings.from(mapOf(issuer, keySet, "TOGETHER_AUTH_AUDIENCE" to "", "TOGETHER_AUTH_CLOCK_LEEWAY" to " ")::get)
        settings.audience shouldBe "together-api"
        settings.clockLeeway shouldBe Duration.ofSeconds(60)
    }
})

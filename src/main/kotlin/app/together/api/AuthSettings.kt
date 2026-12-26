package app.together.api

import java.time.Duration

data class AuthSettings(
    val issuer: String,
    val jwkSetUri: String,
    val audience: String,
    val keySetConnectTimeout: Duration,
    val keySetReadTimeout: Duration,
    val clockLeeway: Duration,
) {
    init {
        // A 0 timeout means "wait forever" to URLConnection, undoing the bound on a stalled provider.
        check(!keySetConnectTimeout.isNegative && !keySetConnectTimeout.isZero) { "TOGETHER_AUTH_KEY_SET_CONNECT_TIMEOUT must be above 0" }
        check(!keySetReadTimeout.isNegative && !keySetReadTimeout.isZero) { "TOGETHER_AUTH_KEY_SET_READ_TIMEOUT must be above 0" }
        check(!clockLeeway.isNegative) { "TOGETHER_AUTH_CLOCK_LEEWAY must not be negative" }
    }

    companion object {
        fun from(env: (String) -> String?): AuthSettings = AuthSettings(
            issuer = required(env, "TOGETHER_AUTH_ISSUER"),
            jwkSetUri = required(env, "TOGETHER_AUTH_JWK_SET_URI"),
            audience = value(env, "TOGETHER_AUTH_AUDIENCE") ?: "together-api",
            keySetConnectTimeout = seconds(env, "TOGETHER_AUTH_KEY_SET_CONNECT_TIMEOUT", 5),
            keySetReadTimeout = seconds(env, "TOGETHER_AUTH_KEY_SET_READ_TIMEOUT", 5),
            clockLeeway = seconds(env, "TOGETHER_AUTH_CLOCK_LEEWAY", 60),
        )

        // A variable set to blank counts as unset, as env-file templates often leave them.
        private fun value(env: (String) -> String?, name: String): String? = env(name)?.takeIf { it.isNotBlank() }

        private fun required(env: (String) -> String?, name: String): String = value(env, name) ?: error("$name must be set")

        private fun seconds(env: (String) -> String?, name: String, default: Long): Duration =
            Duration.ofSeconds(value(env, name)?.removeSuffix("s")?.toLong() ?: default)
    }
}

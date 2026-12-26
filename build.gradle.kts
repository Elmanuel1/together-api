plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.multiplatform) apply false
    application
}

group = "app.together"
version = "0.1.0"

kotlin {
    jvmToolchain(libs.versions.jdk.get().toInt())
}

application {
    mainClass = "app.together.api.ApplicationKt"
}

dependencyLocking {
    lockAllConfigurations()
}

dependencies {
    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.netty)
    implementation(libs.ktor.server.auth.jwt)
    implementation(libs.ktor.server.status.pages)
    implementation(libs.jwks.rsa)
    implementation(libs.java.jwt)
    runtimeOnly(libs.logback.classic)
    runtimeOnly(libs.ecs.logback.encoder)

    testImplementation(libs.ktor.server.test.host)
    testImplementation(libs.kotest.runner)
    testImplementation(libs.jackson.dataformat.yaml)
}

tasks.test {
    useJUnitPlatform()
    inputs.file(".specs/couples-v1/test-scenarios.md")
    inputs.file(".specs/couples-v1/requirements.md")
    inputs.file("specs/openapi.yaml")
}

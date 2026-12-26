import org.openapitools.generator.gradle.plugin.tasks.GenerateTask
import org.openapitools.generator.gradle.plugin.tasks.ValidateTask

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.openapi.generator)
}

group = "app.together"
version = "0.1.0"

dependencyLocking {
    lockAllConfigurations()
}

val spec = rootProject.layout.projectDirectory.file("specs/openapi.yaml")
val generatedDir = layout.buildDirectory.dir("generated/openapi")

// The API's request and response models, generated from the OpenAPI spec for the server and both apps.
val generateApiModels = tasks.named<GenerateTask>("openApiGenerate") {
    generatorName = "kotlin"
    library = "multiplatform"
    inputSpec = spec
    outputDir = generatedDir
    packageName = "app.together.shared"
    modelPackage = "app.together.shared.model"
    globalProperties = mapOf("models" to "", "modelDocs" to "false", "modelTests" to "false")
    configOptions = mapOf(
        "dateLibrary" to "string",
        "enumPropertyNaming" to "original",
        "sourceFolder" to "src/commonMain/kotlin",
    )
    cleanupOutput = true
}

tasks.named<ValidateTask>("openApiValidate") {
    inputSpec = spec
}

kotlin {
    jvmToolchain(libs.versions.jdk.get().toInt())
    jvm()
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain {
            kotlin.srcDir(generateApiModels.map { it.outputDir.dir("src/commonMain/kotlin") })
            dependencies {
                api(libs.kotlinx.serialization.json)
            }
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

tasks.named("check") {
    dependsOn("openApiValidate")
}

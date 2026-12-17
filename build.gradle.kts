import org.gradle.api.attributes.Bundling

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.room) apply false
}

val ktlintConfig = configurations.create("ktlintConfig") {
    attributes {
        attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.SHADOWED))
    }
}
val detektConfig = configurations.create("detektConfig")

dependencies {
    ktlintConfig(libs.ktlint.cli)
    detektConfig(libs.detekt.cli)
}

tasks.register<JavaExec>("ktlintCheck") {
    group = "verification"
    description = "Run ktlint code style checks on Kotlin sources"
    classpath = ktlintConfig
    mainClass.set("com.pinterest.ktlint.Main")
    args(
        "--reporter=plain",
        "app/src/**/*.kt",
    )
}

tasks.register<JavaExec>("ktlintFormat") {
    group = "formatting"
    description = "Format Kotlin sources with ktlint"
    classpath = ktlintConfig
    mainClass.set("com.pinterest.ktlint.Main")
    args(
        "-F",
        "app/src/**/*.kt",
    )
}

val detektConfigFile = layout.projectDirectory.file("config/detekt/detekt.yml")
val detektInputs = listOf("app/src/main/java", "app/src/test/java", "app/src/androidTest/java")
    .map { layout.projectDirectory.dir(it).asFile }
    .filter { it.exists() }
    .joinToString(",") { it.absolutePath }

tasks.register<JavaExec>("detekt") {
    group = "verification"
    description = "Run detekt static analysis on Kotlin sources"
    classpath = detektConfig
    mainClass.set("io.gitlab.arturbosch.detekt.cli.Main")
    args(
        "--input",
        detektInputs,
        "--config",
        detektConfigFile.asFile.absolutePath,
        "--build-upon-default-config",
        "--excludes",
        "**/build/**",
    )
}

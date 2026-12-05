import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.ktlint)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        apiVersion.set(KotlinVersion.KOTLIN_2_1)
        languageVersion.set(KotlinVersion.KOTLIN_2_1)
    }
}

dependencies {
    compileOnly(libs.ktlint.rule.engine.core)
    compileOnly(libs.ktlint.cli.ruleset.core)

    testImplementation(libs.ktlint.rule.engine.core)
    testImplementation(libs.ktlint.cli.ruleset.core)
    testImplementation(libs.ktlint.rule.engine)
    testImplementation(libs.junit)
    testRuntimeOnly(libs.slf4j.simple)
}

tasks.test {
    systemProperty("funphone.repoRoot", rootDir.absolutePath)
    inputs.file(rootProject.file(".editorconfig"))
    inputs.files(
        rootProject.fileTree(rootDir) {
            include("*/src/**/*.kt", "*/*/src/**/*.kt")
            exclude("**/build/**", ".claude/**")
        },
    ).withPropertyName("baselineSources")
}

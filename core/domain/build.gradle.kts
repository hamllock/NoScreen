import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.pitest)
}

val bytecodeTarget = libs.versions.jvmTarget.get()

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.fromTarget(bytecodeTarget)
    }
}

java {
    sourceCompatibility = JavaVersion.toVersion(bytecodeTarget)
    targetCompatibility = JavaVersion.toVersion(bytecodeTarget)
}

detekt {
    config.from(file("detekt.yml"))
}

tasks.named("detekt") {
    dependsOn("detektMain")
}

tasks.test {
    useJUnitPlatform()
}

pitest {
    pitestVersion = libs.versions.pitest
    junit5PluginVersion = libs.versions.pitestJunit5
    targetClasses = setOf("com.marcvales.noscreen.domain.*")
    failWhenNoMutations = false
}

dependencies {
    api(libs.coroutines.core)

    testImplementation(platform(libs.junit5.bom))
    testImplementation(libs.junit5.jupiter)
    testRuntimeOnly(libs.junit5.launcher)
}

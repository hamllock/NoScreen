import dev.detekt.gradle.extensions.DetektExtension
import org.jlleitschuh.gradle.ktlint.KtlintExtension

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.ktlint)
    alias(libs.plugins.pitest) apply false
    alias(libs.plugins.roborazzi) apply false
    alias(libs.plugins.room) apply false
}

val ktlintVersion = libs.versions.ktlint.get()
val detektPluginId =
    libs.plugins.detekt
        .get()
        .pluginId
val ktlintPluginId =
    libs.plugins.ktlint
        .get()
        .pluginId

allprojects {
    pluginManager.withPlugin(ktlintPluginId) {
        extensions.configure<KtlintExtension> { version = ktlintVersion }
    }
}

subprojects {
    if (buildFile.exists()) {
        pluginManager.apply(ktlintPluginId)
        pluginManager.apply(detektPluginId)
        extensions.configure<DetektExtension> {
            buildUponDefaultConfig = true
            config.setFrom(rootProject.file("config/detekt.yml"))
        }
    }

    tasks.withType<Test>().configureEach {
        filter.isFailOnNoMatchingTests = false
    }
}

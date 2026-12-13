// Root build file. Versions live in gradle/libs.versions.toml (keep the
// hardcoded KGP version below in sync with `kotlin` there).
buildscript {
    dependencies {
        // AGP 9 compiles Kotlin itself (built-in Kotlin); declaring a newer
        // Kotlin Gradle Plugin on the buildscript classpath pins the Kotlin
        // version without applying the kotlin-android plugin.
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.5.0")
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
}

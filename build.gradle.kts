plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    // The `:benchmark` module is an Android Test module (`com.android.test`). Declared here so it
    // resolves against the same AGP version as the app.
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.compose.compiler) apply false
    // The Compose Multiplatform plugin is deliberately not declared here. `apply false` would put
    // the hot-reload plugin version it prefers on the root build classpath, shadowing the newer one
    // SAGE's conventions bring; that older version uses Gradle APIs 9.9 deprecates and 10 removes.
    // :apps:jvm applies the alias itself, which pins the version just the same.

    // The SAGE base plugins (sage.android / sage.jvm / sage.kmp) apply detekt and ktlint by id.
    // Declaring them here `apply false` puts their runtime on the shared build classpath.
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.ktlint) apply false
    // :core:database runs Room's compiler through KSP; declared here so every module shares one
    // KSP plugin classpath.
    alias(libs.plugins.ksp) apply false
    // Puts the Kotlin/JS plugin types on the root's classpath for sage/gradle/js-toolchain.gradle.kts.
    alias(libs.plugins.kotlin.multiplatform) apply false
}

// One version for both apps: Android's versionName and the desktop build info both read it.
version = "0.1.0"

// Use the system Node + Yarn (Node 22 and Yarn 1.x are required) instead of letting Kotlin's JS
// plugin download its own: the download adds project-level nodejs.org / yarnpkg repositories, which
// settings.gradle.kts's FAIL_ON_PROJECT_REPOS rejects. SAGE's script sets the switches on the root.
apply(from = "sage/gradle/js-toolchain.gradle.kts")

plugins {
    alias(libs.plugins.sage.jvm)
    alias(libs.plugins.sage.server.web)
    alias(libs.plugins.kotlin.serialization)
    application
}

sageJvm {
    // Server only: the Ktor server, which no Android module depends on.
    androidApiCheck = false
}

application {
    mainClass.set("net.sigmabeta.sage.sample.server.MainKt")
    applicationName = "sage-sample-server"
    // Bundled SQLite loads a native library, which Java 24 and newer warn about at every start.
    applicationDefaultJvmArgs = listOf("--enable-native-access=ALL-UNNAMED")
}

// The browser bundle reaches the server's static resources through SAGE's plugin: -Psage.js=true
// includes :apps:js, `run` serves its development bundle, and shippable distributions
// (installDist, distZip, distTar) carry the production one. Without the flag the server is
// API-only (useful for route tests and IDE syncs that skip Kotlin/JS).
sageServerWeb {
    jsProject = ":apps:js"
}

dependencies {
    implementation(projects.core.repository.api)
    // The same deterministic generators the Android/desktop demo sources use. The server never
    // constructs the Settings-aware demo repositories; it calls DemoContent directly.
    implementation(projects.core.repository.demo)
    implementation(projects.core.models.api)
    // Users and Sessions: the shared credential rules over the server's Room database file.
    implementation(projects.core.identity)
    implementation(projects.core.database)

    // Env reads, the loopback check, the SPA bundle and the JSON API 404.
    implementation(libs.sage.common.server.support)
    implementation(libs.sage.common.server.metrics)
    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.netty)
    implementation(libs.ktor.server.content.negotiation)
    implementation(libs.ktor.server.status.pages)
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.logback.classic)

    testImplementation(kotlin("test"))
    testImplementation(libs.junit4)
    testImplementation(projects.core.identity.fake)
    testImplementation("io.ktor:ktor-server-test-host:${libs.versions.ktor.get()}")
}

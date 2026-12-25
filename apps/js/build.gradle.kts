plugins {
    // The single-target browser executable: the multiplatform plugin, ktlint and detekt over
    // jsMain, the generated WebBuildInfo and the bundle variant the server consumes.
    alias(libs.plugins.sage.js.app)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.metro)
    alias(libs.plugins.kotlin.serialization)
}

sageJsApp {
    outputFileName = "sage-sample.js"
    buildInfoPackage = "net.sigmabeta.sage.sample.js"
    // What the About rows show for the branch when git does not supply one (a build without `.git`).
    // The version falls back to SAGE's dev default, `0.0.0-dev` with code 1.
    fallbackBranch = "web"
    // telemetry-config.js: where a published bundle sends Telemetry. Blank, and the app silent, unless
    // the build was given SAGE_TELEMETRY_BUILD_URL and SAGE_TELEMETRY_BUILD_TOKEN.
    telemetryEndpoint = true
}

kotlin {
    sourceSets {
        named("jsMain") {
            dependencies {
                implementation(projects.core.ui.shell)
                implementation(projects.core.repository.remote)
                implementation(projects.core.repository.api)
                implementation(libs.sage.common.images.coil)
                implementation(projects.core.settings)
                // Telemetry, minus the browser's own parts (WebTelemetryBindings).
                implementation(projects.core.telemetry)
                implementation(projects.core.strings.api)
                implementation(projects.core.strings.real)
                implementation(projects.core.ui.components.api)

                implementation(libs.sage.common.di)
                implementation(libs.sage.common.appinfo)
                implementation(libs.sage.common.coroutines)
                implementation(libs.sage.common.coroutines.bindings)
                implementation(libs.sage.common.viewmodel.factory)
                implementation(libs.sage.common.logging)
                implementation(libs.sage.common.storage.common)
                implementation(libs.sage.common.ui.strings)
                implementation(libs.sage.common.ui.keyboardFocus)
                implementation(libs.sage.common.web.shell)

                implementation(libs.metrox.viewmodel)
                implementation(libs.metrox.viewmodel.compose)
                implementation(libs.androidx.lifecycle.viewmodel)
                implementation(libs.androidx.lifecycle.runtimeCompose)

                implementation(libs.voyager.navigator)
                implementation(libs.voyager.screenmodel)

                implementation(libs.ktor.client.core)
                implementation(libs.ktor.client.js)
                implementation(libs.ktor.client.content.negotiation)
                implementation(libs.ktor.serialization.kotlinx.json)
                implementation(libs.kotlinx.serialization.json)
                implementation(libs.kotlinx.coroutines.core)

                // Telemetry's queue: okio has no file system for the browser, so it is in memory.
                implementation(libs.okio.fakefilesystem)

                implementation(libs.jetbrains.compose.runtime)
                implementation(libs.jetbrains.compose.foundation)
                implementation(libs.jetbrains.compose.material3)
                implementation(libs.jetbrains.compose.ui)

                // okio's JS bundle calls `require('os').tmpdir()` from a static initializer.
                npm("os-browserify", "0.3.0")
            }
        }
    }
}

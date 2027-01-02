import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    // Same pure-JVM base as the feature modules: Kotlin/JVM, JVM 25, detekt and ktlint.
    alias(libs.plugins.sage.jvm)
    // Metro: this module owns the desktop graph and aggregates every feature's ViewModel.
    alias(libs.plugins.sage.di)
    // The desktop app module: the build's version, the generated `DesktopBuildInfo` and the
    // jpackage tasks' `packageVersion`. Only the build-info package has to be declared below.
    alias(libs.plugins.sage.desktop.app)
    // Compose Multiplatform desktop. The Kotlin Compose compiler handles @Composable codegen;
    // the JetBrains plugin supplies `compose.desktop.application`.
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.compose.multiplatform)
}

sageJvm {
    // Desktop only: the Compose Desktop app, which no Android module depends on.
    androidApiCheck = false
}

sageDesktopApp {
    buildInfoPackage.set("net.sigmabeta.sage.sample.jvm")
    // What the About rows show for the branch when git is unavailable. The generated values
    // otherwise come from git: the build's version name and code, the commit's time and the branch.
    fallbackBranch.set("desktop")
    // TelemetryBuildConfig: where a published build sends Telemetry. Blank, and the app silent, unless
    // the build was given SAGE_TELEMETRY_BUILD_URL and SAGE_TELEMETRY_BUILD_TOKEN.
    telemetryEndpoint = true
}

dependencies {
    // The Compose/Voyager shell, and through it the shared core modules and every feature.
    implementation(projects.core.ui.shell)
    // Binds the in-process demo repositories for this app's graph; the browser binds the
    // HTTP-backed implementations instead.
    implementation(projects.core.repository.demo)
    // The app provides the demo identity source's SampleDatabase (only it knows where the file lives).
    implementation(projects.core.database)

    // JVM platform seams used directly by this module.
    implementation(libs.sage.common.images.coil)
    implementation(projects.core.strings.real)
    implementation(projects.core.settings)
    // Telemetry and crash reporting, minus the desktop's own parts (JvmTelemetryBindings).
    implementation(projects.core.telemetry)
    implementation(projects.core.ui.components.api)

    // Metro's ViewModel map (`ViewModelGraph`) and the factory installed above the window.
    implementation(libs.metrox.viewmodel)
    implementation(libs.metrox.viewmodel.compose)
    // ViewModel + `LocalViewModelStoreOwner` for the window (the shell's SAGE
    // `WithPerScreenViewModelStore` gives each screen its own store on desktop).
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.lifecycle.viewModelCompose)

    implementation(libs.sage.common.appinfo)
    implementation(libs.sage.common.app.dirs)
    implementation(libs.sage.common.logging)
    implementation(libs.sage.common.coroutines)
    implementation(libs.sage.common.coroutines.bindings)
    implementation(libs.sage.common.viewmodel.factory)
    implementation(libs.sage.common.storage.common)
    // The engine Telemetry is sent with.
    implementation(libs.ktor.client.okhttp)
    implementation(libs.sage.common.ui.desktopWindow)
    implementation(libs.sage.common.ui.keyboardFocus)

    // `ui` brings the Skia natives of every desktop OS; packaging keeps those of the one it is for.
    implementation(libs.jetbrains.compose.runtime)
    implementation(libs.jetbrains.compose.foundation)
    implementation(libs.jetbrains.compose.ui)

    implementation(libs.kotlinx.coroutines.core)
    // Dispatchers.Main on the desktop target is the AWT event queue. ViewModels launch onto it,
    // so without this artifact `viewModelScope` fails with "Main dispatcher is missing".
    implementation(libs.kotlinx.coroutines.swing)

    // `SingletonImageLoader` registers SAGE's :common:images-coil `generated://` fetcher at startup.
    implementation(libs.coil.kt.meta)

    // Voyager supplies the `Screen`/`ScreenModel` types the per-screen store hangs off.
    implementation(libs.voyager.navigator)
    implementation(libs.voyager.screenmodel)

    testImplementation(libs.junit4)
    testImplementation(projects.core.telemetry.fake)
}

compose.desktop {
    application {
        mainClass = "net.sigmabeta.sage.sample.jvm.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Deb, TargetFormat.Rpm, TargetFormat.Msi, TargetFormat.Dmg)
            // A nightly is a separate app, so it installs beside the release. Reading the switch is
            // safe while configuring: it never reads git.
            packageName = if (sageAppVersion.nightly.get()) "sage-sample-nightly" else "sage-sample"
            // No packageVersion: sage.desktop.app versions the jpackage tasks from the desktop
            // version, lazily (git runs only when a packaging task needs it).
            // No includeAllModules either: sage.desktop.app bundles every module the JDK can link.
            windows {
                iconFile.set(project.file("icons/sage-sample.ico"))
            }
            linux {
                iconFile.set(project.file("icons/sage-sample.png"))
            }
            macOS {
                iconFile.set(project.file("icons/sage-sample.icns"))
            }
        }
    }
}

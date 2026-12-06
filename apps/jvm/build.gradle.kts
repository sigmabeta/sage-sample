import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    // Same pure-JVM base as the feature modules: Kotlin/JVM, JVM 17, detekt and ktlint.
    alias(libs.plugins.sage.jvm)
    // Metro: this module owns the desktop graph and aggregates every feature's ViewModel.
    alias(libs.plugins.sage.di)
    // The tag-derived version (the same scheme as Android and web) as `sageAppVersion.desktop`.
    alias(libs.plugins.sage.app.versioning)
    // Compose Multiplatform desktop. The Kotlin Compose compiler handles @Composable codegen;
    // the JetBrains plugin supplies `compose.desktop.currentOs` and `compose.desktop.application`.
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.compose.multiplatform)
}

// The version comes from the latest git tag, like Android's and the browser app's.
val appVersion = sageAppVersion.desktop
val generatedBuildInfoDir = layout.buildDirectory.dir("generated/build-info")
val generateBuildInfo = tasks.register("generateBuildInfo") {
    val outputDir = generatedBuildInfoDir
    // A provider, so the version is read when the task runs and the configuration cache can be
    // reused across commits and tags.
    val versionName = appVersion.map { it.name }
    outputs.dir(outputDir)
    outputs.upToDateWhen { false }
    doLast {
        val file = outputDir.get().file("sample-build-info.properties").asFile
        file.parentFile.mkdirs()
        file.writeText(
            "versionName=${versionName.get()}\nbuildTimeMs=${System.currentTimeMillis()}\n",
        )
    }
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
    implementation(projects.core.ui.components.api)

    // Metro's ViewModel map (`ViewModelGraph`) and the factory installed above the window.
    implementation(libs.metrox.viewmodel)
    implementation(libs.metrox.viewmodel.compose)
    // ViewModel + `LocalViewModelStoreOwner` for the window (the shell's SAGE
    // `WithPerScreenViewModelStore` gives each screen its own store on desktop).
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.lifecycle.viewModelCompose)

    implementation(libs.sage.common.appinfo)
    implementation(libs.sage.common.analytics)
    implementation(libs.sage.common.app.dirs)
    implementation(libs.sage.common.logging)
    implementation(libs.sage.common.coroutines)
    implementation(libs.sage.common.coroutines.bindings)
    implementation(libs.sage.common.viewmodel.factory)
    implementation(libs.sage.common.storage.common)
    implementation(libs.sage.common.ui.desktopWindow)
    implementation(libs.sage.common.ui.keyboardFocus)

    // Platform-agnostic Compose from the catalog; the per-OS Skia native comes from
    // `compose.desktop.currentOs` above.
    implementation(libs.jetbrains.compose.runtime)
    implementation(libs.jetbrains.compose.ui)
    implementation(compose.desktop.currentOs)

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
}

sourceSets.main {
    resources.srcDir(generatedBuildInfoDir)
}

tasks.named("processResources") {
    dependsOn(generateBuildInfo)
}

compose.desktop {
    application {
        mainClass = "net.sigmabeta.sage.sample.jvm.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Deb, TargetFormat.Rpm, TargetFormat.Msi, TargetFormat.Dmg)
            packageName = "sage-sample"
            // jpackage wants numeric MAJOR.MINOR.PATCH (no pre-release label, major at least 1).
            packageVersion = appVersion.get().packageVersion
            // Bundle the full JDK runtime: the app pulls in java.desktop (Compose Desktop uses
            // AWT/Swing) and module inference can miss it, surfacing only as a runtime error.
            includeAllModules = true
        }
    }
}

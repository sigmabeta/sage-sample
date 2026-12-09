plugins {
    // SDK levels, Java 17, Compose, detekt and ktlint come from SAGE's application plugin.
    alias(libs.plugins.sage.compose.android.app)
    // Metro is SAGE's DI compiler plugin. Every module that declares or consumes an
    // `@Inject` constructor / `@ContributesTo(AppScope::class)` binding applies it.
    alias(libs.plugins.metro)
}

android {
    namespace = "net.sigmabeta.sage.sample"

    defaultConfig {
        applicationId = "net.sigmabeta.sage.sample"
        // versionCode and versionName come from `sage.android.app`'s versioning: every build is
        // `0.0.0-dev` (code 1) unless SAGE_RELEASE is set, which gives release builds
        // `<tag>.<commits>` and the standard code.

        // Settings' About section displays these. The timestamp is captured when the build's
        // BuildConfig is generated, so it reflects the build rather than the install.
        buildConfigField("long", "BUILD_TIME_MS", "${System.currentTimeMillis()}L")
        // True only for the `benchmark` build type: MainActivity then reports the app fully drawn
        // when its first image cell composes, which the startup macrobenchmark records.
        buildConfigField("boolean", "BENCHMARK", "false")
    }

    buildTypes {
        getByName("debug") {
            isMinifyEnabled = false
        }
        getByName("release") {
            isMinifyEnabled = false
        }
        // The variant the `:benchmark` test APK instruments. Release-shaped and profileable so
        // numbers describe production code, but debug-signed so it installs anywhere.
        create("benchmark") {
            initWith(getByName("release"))
            isProfileable = true
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
            buildConfigField("boolean", "BENCHMARK", "true")
        }
    }

    // The benchmark launch hook (sign a Demo account in from an intent extra) lives in
    // `src/benchmark` only. Debug and release share the no-op stand-in from `src/nonBenchmark`, and
    // their unit tests (`src/testNonBenchmark`) assert the hook's class is not in them.
    sourceSets {
        listOf("debug", "release").forEach { buildType ->
            getByName(buildType).kotlin.directories.add("src/nonBenchmark/kotlin")
            getByName("test${buildType.replaceFirstChar(Char::uppercase)}").kotlin
                .directories.add("src/testNonBenchmark/kotlin")
        }
        getByName("test").kotlin.directories.add("src/testShared/kotlin")
    }

    buildFeatures {
        // BuildConfig.VERSION_NAME / VERSION_CODE / BUILD_TIME_MS feed the Settings About rows.
        buildConfig = true
    }
}

// AGP only creates unit tests for the tested build type (debug). The benchmark hook's test and the
// "not in release" check need their own variants' unit tests.
androidComponents {
    beforeVariants { variantBuilder ->
        (variantBuilder as? com.android.build.api.variant.HasUnitTestBuilder)?.enableUnitTest = true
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

    // Android platform seams used directly by this module.
    implementation(libs.sage.common.images.coil)
    implementation(projects.core.strings.real)
    implementation(projects.core.settings)
    implementation(projects.core.ui.components.api)

    // The AppScope marker (net.sigmabeta.sage.di.AppScope) used by the app graph.
    implementation(libs.sage.common.di)

    // Metro's ViewModel map (`ViewModelGraph`) and the factory installed above Compose.
    implementation(libs.metrox.viewmodel)
    implementation(libs.metrox.viewmodel.compose)

    implementation(libs.sage.common.appinfo)
    implementation(libs.sage.common.analytics)
    implementation(libs.sage.common.logging)
    implementation(libs.sage.common.coroutines)
    implementation(libs.sage.common.viewmodel.factory)
    implementation(libs.sage.common.ui.perfCompose)
    implementation(libs.sage.common.ui.strings)
    implementation(libs.sage.common.storage.common)

    implementation(libs.sage.android.coroutines)
    implementation(libs.sage.android.logging)
    implementation(libs.sage.android.ui.strings)
    // Edge-to-edge system bars whose icons follow the app's Theme setting.
    implementation(libs.sage.android.ui.themes)
    // Once-only reportFullyDrawn() for the benchmark build's first-content measurement.
    implementation(libs.sage.android.first.content)

    // Preferences DataStore backs the app's SAGE Storage implementation (settings, theme).
    implementation(libs.androidx.dataStore.preferences)

    implementation(libs.androidx.activity.compose)

    // `SingletonImageLoader` registers SAGE's :common:images-coil `generated://` fetcher at startup.
    implementation(libs.coil.kt.meta)

    testImplementation(libs.junit4)
    testImplementation(libs.kotlinx.coroutines.test)
}

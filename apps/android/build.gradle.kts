import net.sigmabeta.sage.plugins.versioning.VersioningMode
import net.sigmabeta.sage.plugins.versioning.versioningMode

plugins {
    // SDK levels, Java 25, Compose, detekt and ktlint come from SAGE's application plugin.
    alias(libs.plugins.sage.compose.android.app)
    // Reads this build's versioning mode (`sageAppVersion`): the nightly build gets its own label.
    alias(libs.plugins.sage.app.versioning)
    // Metro is SAGE's DI compiler plugin. Every module that declares or consumes an
    // `@Inject` constructor / `@ContributesTo(AppScope::class)` binding applies it.
    alias(libs.plugins.metro)
}

/** The build's versioning mode: a release, a nightly, or a dev build. */
val buildMode: VersioningMode = versioningMode()

// Packages build-info.properties (branch and commit time) for SAGE's readAppInfo.
sageAndroidApp {
    buildInfoAsset = true
    // Packages telemetry.properties: where a published release sends Telemetry. Blank, and the app
    // silent, in every other build type and unless the build was given SAGE_TELEMETRY_BUILD_URL and
    // SAGE_TELEMETRY_BUILD_TOKEN.
    telemetryEndpoint = true
}

// Release signing. The keystore is committed, so only its passwords are secrets; the key alias and
// the keystore's path are constants, and an environment variable can override each
// (SAMPLE_KEY_ALIAS, SAMPLE_KEYSTORE_FILE, for a build with another key). Blank counts as unset:
// GitHub Actions maps an undefined secret to an empty string, and signing with one could only fail.
val releaseKeystorePath = providers.environmentVariable("SAMPLE_KEYSTORE_FILE")
    .orElse(layout.projectDirectory.file("sage-sample-release.jks").asFile.absolutePath)
val releaseStorePassword = providers.environmentVariable("SAMPLE_KEYSTORE_PASSWORD")
val releaseKeyAlias = providers.environmentVariable("SAMPLE_KEY_ALIAS").orElse("sage-sample")
val releaseKeyPassword = providers.environmentVariable("SAMPLE_KEY_PASSWORD")
val signRelease = !releaseStorePassword.orNull.isNullOrBlank() && !releaseKeyPassword.orNull.isNullOrBlank()

android {
    namespace = "net.sigmabeta.sage.sample"

    defaultConfig {
        applicationId = "net.sigmabeta.sage.sample"
        // versionName and versionCode come from `sage.android.app`'s versioning: a release variant
        // takes the tag on HEAD as its name and the standard code, a nightly its date, and every
        // other build (dev variants included) is `0.0.0-dev` with code 1.
        // The launcher label: `@string/app_name`, or this app's nightly name below.
        manifestPlaceholders["appLabel"] = "@string/app_name"

        // True only for the `benchmark` build type: MainActivity then reports the app fully drawn
        // when its first image cell composes, which the startup macrobenchmark records.
        buildConfigField("boolean", "BENCHMARK", "false")
    }

    // Per-ABI split APKs (64-bit ARM and x86_64) plus a universal one, for nightlies only. A release keeps
    // its single universal APK: AGP 9.5.3 cannot produce the Play bundle (`bundleRelease`) with ABI splits
    // and resource shrinking both on ("Multiple shrunk-resources files found"). No per-ABI versionCode
    // offset: these are direct downloads, not Play tracks where each ABI needs a distinct code.
    splits {
        abi {
            isEnable = sageAppVersion.nightly.get()
            reset()
            include("arm64-v8a", "x86_64")
            isUniversalApk = true
        }
    }

    signingConfigs {
        // Empty until the passwords are present, so an ordinary build leaves the release APK unsigned.
        create("release") {
            if (signRelease) {
                storeFile = file(releaseKeystorePath.get())
                storePassword = releaseStorePassword.get()
                keyAlias = releaseKeyAlias.get()
                keyPassword = releaseKeyPassword.get()
            }
        }
    }

    buildTypes {
        getByName("debug") {
            isMinifyEnabled = false
        }
        getByName("release") {
            // Signed when the passwords are present; otherwise the APK is unsigned, as a local build
            // wants. A release or nightly build fails without them: see `checkReleaseSigningForRelease`.
            if (signRelease) signingConfig = signingConfigs.getByName("release")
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

    // The graph's host tests run the real logger and device facts over Android's stubs.
    testOptions.unitTests.isReturnDefaultValues = true

    buildFeatures {
        // BuildConfig.BENCHMARK and BuildConfig.DEBUG are read in code; Settings' About rows read
        // SAGE's AppInfo from `readAppInfo` and its build-info.properties asset instead.
        buildConfig = true
    }
}

// AGP only creates unit tests for the tested build type (debug). The benchmark hook's test and the
// "not in release" check need their own variants' unit tests. A nightly release variant is a
// separate app, so it gets its own launcher label; its id and version are `sage.android.app`'s.
androidComponents {
    beforeVariants { variantBuilder ->
        (variantBuilder as? com.android.build.api.variant.HasUnitTestBuilder)?.enableUnitTest = true
    }
    onVariants(selector().withBuildType("release")) { variant ->
        if (sageAppVersion.nightly.get()) {
            variant.manifestPlaceholders.put("appLabel", "SAGE Sample Nightly")
        }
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
    // Telemetry and crash reporting, minus Android's own parts (AndroidTelemetryBindings).
    implementation(projects.core.telemetry)
    implementation(projects.core.ui.components.api)

    // The AppScope marker (net.sigmabeta.sage.di.AppScope) used by the app graph.
    implementation(libs.sage.common.di)

    // Metro's ViewModel map (`ViewModelGraph`) and the factory installed above Compose.
    implementation(libs.metrox.viewmodel)
    implementation(libs.metrox.viewmodel.compose)

    implementation(libs.sage.common.appinfo)
    implementation(libs.sage.common.logging)
    implementation(libs.sage.common.coroutines)
    implementation(libs.sage.common.viewmodel.factory)
    implementation(libs.sage.common.ui.perfCompose)
    implementation(libs.sage.common.ui.strings)
    implementation(libs.sage.common.storage.common)
    // The engine Telemetry is sent with.
    implementation(libs.ktor.client.okhttp)

    implementation(libs.sage.android.coroutines)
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
    testImplementation(libs.sage.testing.testSupport)
    testImplementation(projects.core.telemetry.fake)
}

// A release or nightly build is distributed, so its release variant must be signed: when the
// passwords are missing, building the variant fails here with a message that names them, rather
// than shipping an unsigned or debug-signed APK. The variant's `preReleaseBuild` depends on the
// task, so only a build that builds the variant runs it, and it reads the variables when it runs.
val checkReleaseSigning = tasks.register("checkReleaseSigningForRelease", CheckReleaseSigning::class.java) {
    group = "verification"
    description = "Fails a release or nightly build of the release variant when the signing passwords are missing."
    mode.set(
        when (buildMode) {
            VersioningMode.Dev -> "dev"
            VersioningMode.Release -> "release"
            is VersioningMode.Nightly -> "nightly"
        },
    )
    keystorePath.set(releaseKeystorePath)
    storePassword.set(releaseStorePassword.orElse(""))
    keyPassword.set(releaseKeyPassword.orElse(""))
}
tasks.matching { it.name == "preReleaseBuild" }.configureEach { dependsOn(checkReleaseSigning) }

abstract class CheckReleaseSigning : DefaultTask() {
    /** The build's versioning mode; a dev build signs nothing for distribution. */
    @get:Input
    abstract val mode: Property<String>

    /** Where the keystore is, for the message. */
    @get:Input
    abstract val keystorePath: Property<String>

    @get:Input
    abstract val storePassword: Property<String>

    @get:Input
    abstract val keyPassword: Property<String>

    @TaskAction
    fun check() {
        // A dev build is not distributed: it ships unsigned (or debug-signed), as before.
        if (mode.get() == "dev") return
        val missing = listOfNotNull(
            "SAMPLE_KEYSTORE_PASSWORD".takeIf { storePassword.get().isBlank() },
            "SAMPLE_KEY_PASSWORD".takeIf { keyPassword.get().isBlank() },
        )
        check(missing.isEmpty()) {
            "This is a ${mode.get()} build, so the release APK is signed for distribution, and " +
                "${missing.joinToString(" and ")} ${if (missing.size == 1) "is" else "are"} not set. " +
                "Set ${if (missing.size == 1) "it" else "them"} for the build (see docs/development.md, " +
                "Releasing). The keystore is ${keystorePath.get()}."
        }
    }
}

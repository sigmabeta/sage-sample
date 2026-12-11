plugins {
    // `com.android.test`, SDK levels, Java 17, detekt and ktlint, the instrumentation runner, the
    // self-instrumenting test APK and the not-debuggable `benchmark` build type that matches the
    // app's variant by name all come from SAGE's benchmark plugin.
    alias(libs.plugins.sage.android.benchmark)
}

android {
    namespace = "net.sigmabeta.sage.sample.benchmark"

    targetProjectPath = ":apps:android"
}

dependencies {
    implementation(libs.androidx.test.ext.junit)
    implementation(libs.androidx.test.runner)
    implementation(libs.androidx.test.uiautomator)
    implementation(libs.androidx.benchmark.macro.junit4)
    // SAGE's device-side benchmark driver: gestures, launching, measuring and writing the result.
    // It exports the macrobenchmark / UiAutomator / test-runner libraries the Scenarios use.
    implementation(libs.sage.testing.perfbenchDevice)
    // `SampleDeepLink.SCHEME`, so the benchmark starts the app through the same scheme it registers
    // rather than a copy that can drift.
    implementation(projects.core.nav)
}

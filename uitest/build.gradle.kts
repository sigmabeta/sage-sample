import org.jetbrains.kotlin.gradle.plugin.KotlinDependencyHandler

plugins {
    // Android + JVM. The module has no main code: its specs and harness live in src/jvmTest.
    alias(libs.plugins.sage.kmp)
    // SAGE's UI-test rails: the Compose plugins, the on-device test component, the specs in
    // src/jvmTest mirrored onto androidDeviceTest, the compose-test and instrumentation deps, and the
    // failure-artifact directory and action delay the harness reads.
    alias(libs.plugins.sage.compose.uitest)
    // Metro, so the test source sets can declare the fake app graph the shell runs over.
    alias(libs.plugins.metro)
}

// The specs compile into two trees that cannot depend on each other (jvmTest for the desktop and
// androidDeviceTest for a device), so each tree gets this same list.
val harnessDependencies: KotlinDependencyHandler.() -> Unit = {
    // SAGE's run-time half: runSageUiTest, SageUiTest and its verbs.
    implementation(libs.sage.testing.uitestHarness)
    implementation(kotlin("test"))
    // FakeStorage behind the settings managers.
    implementation(libs.sage.testing.testSupport)
    // The scripted identity repository the fake graph starts signed in.
    implementation(projects.core.identity.fake)

    // The real shell, and through it every feature and its ViewModels.
    implementation(projects.core.ui.shell)
    // The deterministic demo content sources. Their database-backed identity and favorites are
    // left out of the test graph and replaced by in-memory fakes.
    implementation(projects.core.repository.demo)
    implementation(projects.core.repository.cache)
    implementation(projects.core.strings.real)
    // Telemetry, over an in-memory queue and Ktor's mock engine.
    implementation(projects.core.telemetry)
    implementation(libs.ktor.client.mock)
    implementation(libs.okio.fakefilesystem)

    implementation(libs.sage.common.di)
    implementation(libs.sage.common.appinfo)
    implementation(libs.sage.common.logging)
    implementation(libs.sage.common.coroutines)
    implementation(libs.sage.common.coroutines.bindings)
    implementation(libs.sage.common.viewmodel.factory)
    implementation(libs.sage.common.storage.common)
    implementation(libs.sage.common.ui.components)
    implementation(libs.metrox.viewmodel)
    implementation(libs.kotlinx.coroutines.core)
}

kotlin {
    android {
        namespace = "net.sigmabeta.sage.sample.uitest"
    }

    sourceSets {
        named("jvmTest") {
            dependencies {
                harnessDependencies()
                // Dispatchers.Main on the desktop is the AWT event queue, as in the desktop app;
                // viewModelScope fails without it. A device has Android's main looper.
                implementation(libs.kotlinx.coroutines.swing)
            }
        }
        named("androidDeviceTest") { dependencies { harnessDependencies() } }
    }
}

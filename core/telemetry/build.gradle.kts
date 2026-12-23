plugins {
    // Multiplatform: every app reports the same Events under the same name.
    alias(libs.plugins.sage.kmp)
    alias(libs.plugins.sage.kmp.js)
    // Metro compiler plugin: the reporter and the error forwarder are contributed to AppScope here.
    alias(libs.plugins.metro)
}

kotlin {
    android {
        namespace = "net.sigmabeta.sage.sample.telemetry"
    }

    sourceSets {
        named("commonMain") {
            dependencies {
                // `Telemetry`, its consent and the reporter's collaborators are in public signatures.
                api(libs.sage.common.telemetry)
                implementation(libs.sage.common.di)
                implementation(libs.kotlinx.coroutines.core)
            }
        }

        named("jvmSharedMain") {
            dependencies {
                // Crash files, for Android and the desktop. The browser sends its crashes as they happen.
                api(libs.sage.common.crash)
            }
        }

        named("commonTest") {
            dependencies {
                implementation(kotlin("test"))
                implementation(libs.sage.testing.testSupport)
                implementation(libs.kotlinx.coroutines.test)
                implementation(libs.ktor.client.mock)
                implementation(libs.okio.fakefilesystem)
            }
        }
    }
}

plugins {
    alias(libs.plugins.sage.kmp)
    alias(libs.plugins.sage.kmp.js)
    // Metro compiler plugin: `SharedAppBindings` is contributed to AppScope from here.
    alias(libs.plugins.metro)
}

kotlin {
    android {
        namespace = "net.sigmabeta.sage.sample.strings.real"
    }

    sourceSets {
        named("commonMain") {
            dependencies {
                api(projects.core.strings.api)
                implementation(libs.sage.common.di)
                implementation(libs.sage.common.analytics)
                implementation(libs.sage.common.logging)
            }
        }

        named("jvmTest") {
            dependencies {
                implementation(libs.junit4)
                implementation(libs.sage.testing.testSupport)
            }
        }
    }
}

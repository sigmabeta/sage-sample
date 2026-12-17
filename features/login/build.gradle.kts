plugins {
    alias(libs.plugins.sage.kmp)
    alias(libs.plugins.sage.kmp.js)
    alias(libs.plugins.metro)
}

kotlin {
    android {
        namespace = "net.sigmabeta.sage.sample.feature.login"
    }

    sourceSets {
        named("commonMain") {
            dependencies {
                implementation(libs.sage.common.di)
                // Sign in goes through the identity seam; each app decides whether the
                // implementation is the in-process demo source or the HTTP client.
                api(projects.core.repository.api)
                implementation(projects.core.strings.api)
                api(projects.core.viewmodel)
                api(libs.metrox.viewmodel)

                api(libs.sage.common.list)
                api(libs.sage.common.appcomm)
                api(libs.sage.common.analytics)
                api(libs.sage.common.logging)
                // The shared form rows (text fields, button, messages) and their renderers.
                api(libs.sage.common.ui.components)
                api(libs.sage.common.ui.strings)
            }
        }

        named("jvmTest") {
            dependencies {
                implementation(libs.sage.testing.testSupport)
                implementation(projects.core.identity.fake)
                implementation(libs.junit4)
                implementation(libs.kotlinx.coroutines.test)
            }
        }
    }
}

plugins {
    // Multiplatform: the navigation policy is pure Kotlin, and the browser app needs the same
    // route codec the Android and desktop apps use.
    alias(libs.plugins.sage.kmp)
    alias(libs.plugins.sage.kmp.js)
}

kotlin {
    android {
        namespace = "net.sigmabeta.sage.sample.nav"
    }

    sourceSets {
        named("commonMain") {
            dependencies {
                api(projects.core.models.api)
                api(projects.core.strings.api)
                // The Sign-in gate policy is defined over the identity seam's state and User.
                api(projects.core.repository.api)

                api(libs.sage.common.nav)
                api(libs.sage.common.route.url)
                api(libs.sage.common.appcomm)
                api(libs.sage.common.list)
                api(libs.sage.common.ui.components)
                api(libs.sage.common.ui.iconsApi)
            }
        }

        named("jvmTest") {
            dependencies {
                implementation(libs.junit4)
            }
        }
    }
}

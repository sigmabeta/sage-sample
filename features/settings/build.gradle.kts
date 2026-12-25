plugins {
    alias(libs.plugins.sage.kmp)
    alias(libs.plugins.sage.kmp.js)
    alias(libs.plugins.metro)
}

kotlin {
    android {
        namespace = "net.sigmabeta.sage.sample.feature.settings"
    }

    sourceSets {
        named("commonMain") {
            dependencies {
                implementation(libs.sage.common.di)
                // The feature reads through the repository seam; each app decides whether
                // the implementation is the in-process demo source or the HTTP client.
                api(projects.core.repository.api)
                implementation(projects.core.strings.api)
                // The persisted preferences the screen edits; also exposes the delay seam.
                api(projects.core.settings)
                // The Privacy row's consent and the setting changes' action Events.
                api(projects.core.telemetry)
                api(libs.metrox.viewmodel)

                api(libs.sage.common.list)
                api(libs.sage.common.appcomm)
                api(libs.sage.common.appinfo)
                api(libs.sage.common.analytics)
                api(libs.sage.common.logging)
                // The shared form rows (the Account section's Sign out button).
                api(libs.sage.common.ui.components)
                api(libs.sage.common.ui.strings)
                // The shared settings screen: state, contribution API, ViewModel base and strings.
                // Public API: SettingsViewModel extends SageSettingsViewModel and
                // sampleSettingsContribution returns SageSettingsContribution, so consumers see it.
                api(libs.sage.common.ui.settingsScreen)
            }
        }

        named("jvmTest") {
            dependencies {
                implementation(libs.sage.testing.testSupport)
                implementation(projects.core.identity.fake)
                implementation(libs.sage.common.storage.common)
                implementation(libs.junit4)
                implementation(libs.kotlinx.coroutines.test)
            }
        }
    }
}

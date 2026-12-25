plugins {
    alias(libs.plugins.sage.kmp)
    alias(libs.plugins.sage.kmp.js)
    alias(libs.plugins.sage.compose.kmp)
}

kotlin {
    android {
        namespace = "net.sigmabeta.sage.sample.ui.components.api"
    }

    sourceSets {
        named("commonMain") {
            dependencies {
                // Re-exported: consumers get SAGE's ListModel vocabulary, string/action seams and the
                // shared renderer suite (`ListModel.Content`, `SageRenderers`, shared-element locals)
                // from one dependency.
                api(libs.sage.common.ui.composables)

                // The `ProvideSampleText` overload takes SAGE's ListItemOverlayProvider, so
                // consumers of the helper see the provider type from one dependency.
                api(libs.sage.common.debug)

                // `sampleRenderers()`'s previewImage renders the shared preview art instead of a
                // Coil placeholder, keeping the Paparazzi goldens byte-identical.
                implementation(libs.sage.common.images.coil)
            }
        }
    }
}

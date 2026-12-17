plugins {
    alias(libs.plugins.sage.android)
    alias(libs.plugins.sage.compose.android)
}

android {
    namespace = "net.sigmabeta.sage.sample.ui.previews"
}

dependencies {
    // Re-exported: screenshot modules get the ListModel vocabulary, the shared renderers and
    // SAGE's string provider local through ProvideSampleText from one dependency.
    api(projects.core.ui.components.api)

    // The device matrix, test base class, list-screen previews and @DevicePreviews. Re-exported so
    // each screenshot module gets them through `sageScreenshot { previews(...) }`.
    api(libs.sage.testing.screenshotHarness)

    implementation(projects.core.models.api)
    implementation(projects.core.strings.real)
    implementation(projects.core.ui.theme.api)

    implementation(libs.sage.common.list)
    implementation(libs.sage.common.appcomm)
    implementation(libs.sage.common.ui.listScreens)
    implementation(libs.sage.common.ui.components)
    implementation(libs.sage.common.ui.iconsApi)
    implementation(libs.sage.common.ui.strings)
}

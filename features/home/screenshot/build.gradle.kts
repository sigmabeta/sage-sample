plugins {
    alias(libs.plugins.sage.screenshot)
}

sageScreenshot {
    previews(projects.core.ui.previews)
    // Fixtures resolve any literal text through the shared provider rather than an app-side map.
    implementation(
        projects.core.strings.real,
        // HomeState, SAGE's HomeSectionState/HomeModuleSection and SampleStringId.
        projects.features.home,
    )
}

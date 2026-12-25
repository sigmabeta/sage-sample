package net.sigmabeta.sage.sample.feature.componentlibrary

import net.sigmabeta.sage.components.TitleBarModel
import net.sigmabeta.sage.sample.strings.api.SampleStringId
import net.sigmabeta.sage.ui.StringProvider
import net.sigmabeta.sage.ui.componentlibrary.ComponentLibraryConfig
import net.sigmabeta.sage.ui.componentlibrary.ComponentLibraryState

/** The screen's title: the library's name, with back shown. */
private val sampleTitle: (StringProvider) -> TitleBarModel = { stringProvider ->
    TitleBarModel(
        title = stringProvider.getString(SampleStringId.NAV_COMPONENT_LIBRARY),
        shouldShowBack = true,
    )
}

/**
 * The Component Library's content: SAGE's catalog for [config] under the sample's title.
 *
 * [sampleTitle] is compared by reference (SAGE's state is a data class), so it lives in one
 * property and every state shares it.
 */
fun sampleComponentLibraryState(
    config: ComponentLibraryConfig = ComponentLibraryConfig(),
): ComponentLibraryState = ComponentLibraryState(
    config = config,
    titleOf = sampleTitle,
)

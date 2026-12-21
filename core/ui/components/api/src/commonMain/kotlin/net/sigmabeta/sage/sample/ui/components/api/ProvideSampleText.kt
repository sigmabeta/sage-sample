package net.sigmabeta.sage.sample.ui.components.api

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import net.sigmabeta.sage.debug.ListItemOverlayProvider
import net.sigmabeta.sage.ui.StringProvider
import net.sigmabeta.sage.ui.composables.ProvideSageRenderers

/**
 * Installs the sample's string provider and renderer configuration through SAGE's
 * [ProvideSageRenderers], which publishes both SAGE's `LocalSageStringProvider` and
 * `LocalSageRenderers` in one place.
 *
 * Every composition root — Android, desktop, web, the UI-test harness and the screenshot previews —
 * calls this so the shared renderer suite resolves accessibility labels through the sample's
 * provider. [showListItemDebugOverlay] is the app root's effective list-item overlay flag; the
 * default keeps previews and fixtures unchanged.
 */
@Composable
fun ProvideSampleText(
    stringProvider: StringProvider,
    showListItemDebugOverlay: Boolean = false,
    content: @Composable () -> Unit,
) {
    val renderers = remember(showListItemDebugOverlay) { sampleRenderers(showListItemDebugOverlay) }
    ProvideSageRenderers(
        stringProvider = stringProvider,
        renderers = renderers,
        content = content,
    )
}

/**
 * Installs the renderers with the list-item overlay flag collected from [overlayProvider].
 *
 * The app roots and the UI-test harness use this overload so the composition root does not repeat
 * the collection of SAGE's `showListItemOverlayFlow`; previews and fixtures use the boolean overload
 * above with the default off flag.
 */
@Composable
fun ProvideSampleText(
    stringProvider: StringProvider,
    overlayProvider: ListItemOverlayProvider,
    content: @Composable () -> Unit,
) {
    val showListItemDebugOverlay by overlayProvider.showListItemOverlayFlow.collectAsState()
    ProvideSampleText(
        stringProvider = stringProvider,
        showListItemDebugOverlay = showListItemDebugOverlay,
        content = content,
    )
}

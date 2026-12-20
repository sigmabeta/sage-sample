package net.sigmabeta.sage.sample.ui.components.api

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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

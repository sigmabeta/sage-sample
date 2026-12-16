package net.sigmabeta.sage.sample.ui.components.api

import androidx.compose.runtime.Composable
import net.sigmabeta.sage.ui.StringProvider
import net.sigmabeta.sage.ui.composables.ProvideSageRenderers

/**
 * Installs the sample's string provider and renderer configuration through SAGE's
 * [ProvideSageRenderers], which publishes both SAGE's `LocalSageStringProvider` and
 * `LocalSageRenderers` in one place.
 *
 * Every composition root — Android, desktop, web and the screenshot previews — calls this so the
 * shared renderer suite resolves accessibility labels through the sample's provider.
 */
@Composable
fun ProvideSampleText(
    stringProvider: StringProvider,
    content: @Composable () -> Unit,
) {
    ProvideSageRenderers(
        stringProvider = stringProvider,
        renderers = SampleRenderers,
        content = content,
    )
}

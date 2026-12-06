package net.sigmabeta.sage.sample.ui.previews

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontFamily
import net.sigmabeta.sage.list.ListState
import net.sigmabeta.sage.list.WidthClass
import net.sigmabeta.sage.sample.strings.real.SampleStringProvider
import net.sigmabeta.sage.sample.ui.components.api.ProvideSampleText
import net.sigmabeta.sage.sample.ui.theme.api.SampleTheme
import net.sigmabeta.sage.ui.StringProvider
import net.sigmabeta.sage.testing.screenshot.PreviewTheme
import net.sigmabeta.sage.testing.screenshot.ListScreenPreview as HarnessListScreenPreview
import net.sigmabeta.sage.testing.screenshot.ScreenPreview as HarnessScreenPreview

/**
 * Renders a screen's [ListState] through SAGE's screenshot harness, which drives the real list
 * pipeline as the app's navigation entry would, with no ViewModels or DI so it is Paparazzi- and
 * `@Preview`-safe.
 *
 * Text comes from the shared [SampleStringProvider] the apps use, so a golden pins real copy. The
 * sample's full chrome (nav bars, scrolling top bar) is app-owned and ViewModel-bound, so the
 * preview uses the harness's VM-free top bar. The nav suite is intentionally omitted — these
 * goldens regression-test screen content, not the shell.
 */
@Composable
fun ListScreenPreview(
    screenState: ListState,
    darkTheme: Boolean,
    syntheticWidthClass: WidthClass,
) = HarnessListScreenPreview(
    screenState = screenState,
    stringProvider = SampleStringProvider,
    syntheticWidthClass = syntheticWidthClass,
    theme = sampleTheme(darkTheme),
)

/**
 * For screens that own their presentation and don't render through the generic list pipeline
 * (Search draws its own field over an adaptive grid). Provides the same theme,
 * `LocalInspectionMode` and string provider as [ListScreenPreview], with no top bar, and hands the
 * [content] a [StringProvider] so it can turn a screen state into list items itself.
 */
@Composable
fun ScreenPreview(
    darkTheme: Boolean,
    content: @Composable (StringProvider) -> Unit,
) = HarnessScreenPreview(
    stringProvider = SampleStringProvider,
    theme = sampleTheme(darkTheme),
    content = content,
)

private fun sampleTheme(darkTheme: Boolean): PreviewTheme = { content ->
    SampleTheme(darkTheme = darkTheme, fontFamily = FontFamily.Default) {
        ProvideSampleText(stringProvider = SampleStringProvider) {
            content()
        }
    }
}

/**
 * Derives the width class the way the app does (SAGE's `WidthClass.fromDp`); used as the
 * `@Preview` default so the IDE gutter renders a sensible layout.
 */
@Composable
fun previewWidthClass(): WidthClass {
    val containerSize = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current
    return WidthClass.fromDp(with(density) { containerSize.width.toDp() }.value)
}

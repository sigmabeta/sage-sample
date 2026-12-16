package net.sigmabeta.sage.sample.ui.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import net.sigmabeta.sage.components.TitleBarModel
import net.sigmabeta.sage.list.WidthClass
import net.sigmabeta.sage.ui.tabshell.ReportShellTitle

/**
 * The active screen's report of its SAGE title state.
 *
 * The screen calls this whenever [net.sigmabeta.sage.list.ListStateActual.title] changes; inside
 * the shell it is routed to SAGE's [ReportShellTitle], and on the gated Login surface the gate
 * holds the value and derives its own title bar from it.
 */
fun interface SampleTitleBarSink {
    fun onTitleBar(titleBar: TitleBarModel)
}

/** Provided by the Sign-in gate around Login; there is no sensible default. */
val LocalSampleTitleBarSink = staticCompositionLocalOf<SampleTitleBarSink> {
    error("No SampleTitleBarSink provided — render gated screens inside the Sign-in gate.")
}

/** True inside the tab shell, where screen titles are reported to SAGE's shell. */
val LocalSampleInShell = staticCompositionLocalOf { false }

/** The current window's SAGE [WidthClass]; provided once by the shell host and the Sign-in gate. */
val LocalSampleWidthClass = staticCompositionLocalOf<WidthClass> {
    error("No WidthClass provided — render screens inside SampleNavHost.")
}

/**
 * Reports [title] to the active host: SAGE's shell inside [SageTabShell][net.sigmabeta.sage.ui.tabshell.SageTabShell],
 * or the Sign-in gate's own sink on Login.
 */
@Composable
internal fun SampleScreenTitle(title: TitleBarModel) {
    if (LocalSampleInShell.current) {
        ReportShellTitle(title)
    } else {
        val titleBarSink = LocalSampleTitleBarSink.current
        LaunchedEffect(title) {
            titleBarSink.onTitleBar(title)
        }
    }
}

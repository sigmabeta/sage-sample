package net.sigmabeta.sage.sample.ui.shell

import androidx.compose.runtime.staticCompositionLocalOf
import net.sigmabeta.sage.sample.nav.SampleRoute
import net.sigmabeta.sage.webshell.BrowserNavigation
import net.sigmabeta.sage.webshell.ShellNavigation

/**
 * The host's side of browser history, supplied by `:apps:js` (SAGE's `BrowserHistoryBridge` over
 * the sample's URL codec) and absent on Android/desktop.
 *
 * The shell reports the active route after every navigation and asks the host whether Back should
 * be handled by the browser (an app entry exists behind the current one). The host drives the
 * shell through [SampleShellNavigation] for deep links and `popstate`.
 */
typealias SampleBrowserNavigation = BrowserNavigation<SampleRoute>

/**
 * The shell's navigation entry point for hosts that own the route: the browser's URL and native
 * deep links ([SampleDeepLinkSource]) both land here. `isExternalNavigationPending` is true while an
 * externally driven route waits for its tab's inner navigator to register; the host ignores route
 * reports during that window.
 */
typealias SampleShellNavigation = ShellNavigation<SampleRoute>

/** Provided by `SampleApp`; null on hosts without a URL bar. */
val LocalSampleBrowserNavigation = staticCompositionLocalOf<SampleBrowserNavigation?> { null }

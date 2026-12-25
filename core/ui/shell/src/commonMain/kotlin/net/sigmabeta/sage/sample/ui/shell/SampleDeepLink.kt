package net.sigmabeta.sage.sample.ui.shell

import androidx.compose.runtime.staticCompositionLocalOf
import net.sigmabeta.sage.ui.tabshell.ShellDeepLinkSource

/**
 * The app's native deep-link source, provided by `SampleApp` so the Sign-in gate and the shell
 * reach the same one. Null on hosts without native deep links.
 */
val LocalSampleDeepLinkSource = staticCompositionLocalOf<ShellDeepLinkSource?> { null }

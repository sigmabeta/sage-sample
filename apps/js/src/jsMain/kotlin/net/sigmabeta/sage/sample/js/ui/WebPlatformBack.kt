package net.sigmabeta.sage.sample.js.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.flow.Flow
import net.sigmabeta.sage.ui.tabshell.ShellPlatformBack

/**
 * The browser window's Back input: Escape presses outside a text field.
 *
 * The shell asks the browser bridge first (an app entry behind the current URL), so Escape behaves
 * like the browser's Back button while in-app history exists. Backspace is deliberately not wired:
 * the browser already uses it for URL back-navigation, and text editing needs it.
 *
 * Like the desktop implementation, `enabled` is deliberately not applied: nothing else on the web
 * pops a pushed screen, and SAGE's Back policy itself decides Pop / SelectHome / Outer at every
 * level.
 */
class WebPlatformBack(private val backKeys: Flow<Unit>) : ShellPlatformBack {
    @Composable
    override fun Handler(enabled: Boolean, onBack: () -> Unit) {
        val currentOnBack by rememberUpdatedState(onBack)
        LaunchedEffect(backKeys) {
            backKeys.collect { currentOnBack() }
        }
    }
}

package net.sigmabeta.sage.sample.ui.shell

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontFamily
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import net.sigmabeta.sage.sample.repository.IdentityRepository
import net.sigmabeta.sage.sample.settings.FontChoice
import net.sigmabeta.sage.sample.settings.SampleSettingsManager
import net.sigmabeta.sage.sample.ui.theme.api.SampleTheme
import net.sigmabeta.sage.settings.GeneralSettingsManager
import net.sigmabeta.sage.settings.ThemeMode
import net.sigmabeta.sage.telemetry.ScreenViewRecorder
import net.sigmabeta.sage.ui.composables.LocalAnimationScale
import net.sigmabeta.sage.ui.tabshell.LocalShellBrowserNavigation
import net.sigmabeta.sage.ui.tabshell.ShellDeepLinkSource
import net.sigmabeta.sage.ui.tabshell.ShellTarget
import net.sigmabeta.sage.ui.voyager.LocalScreenLifecycleOwner
import net.sigmabeta.sage.webshell.BrowserNavigation

/**
 * Composition root shared by both apps. The theme wraps the navigation host; everything below it is
 * a destination.
 *
 * [identityRepository] is the client's Session. The Sign-in gate above the tabs follows its state:
 * nothing while the startup check runs, Login while Signed out, the tabbed shell while Signed in.
 *
 * [screenViews] records in Telemetry which screens are shown, Login included. This is the only place that
 * does; no screen or view model reports itself.
 *
 * [generalSettingsManager] owns the shared theme mode (`setting.general.theme`), so a theme chosen
 * on the shared Settings screen recomposes this root and applies immediately;
 * [settingsManager] provides the app's font and animation scale. [interFontFamily] is the
 * platform's bundled Inter family (Android `res/font`, desktop classpath resources), or the default
 * family when the app has no bundled weights.
 *
 * Platform seams keep this class platform-neutral:
 * - `LocalShellPlatformBack` (provided by the host where needed) supplies Back input and any
 *   window-level gesture; Android and the JVM/JS defaults come from SAGE's tab shell.
 * - [screenLifecycleOwner] is the foreground signal (activity lifecycle, or window focus on
 *   desktop); `null` falls back to the composition's `LocalLifecycleOwner`. It is provided as SAGE's
 *   `LocalScreenLifecycleOwner`, which `ScreenLifecycleEffect` observes.
 *
 * [onOuterBack] is what the shell does when Back reaches past the tab roots or Login; Android supplies
 * `finish()` and desktop leaves it empty.
 *
 * [browserNavigation] is the browser's history bridge (null on Android/desktop), provided to SAGE's
 * shell through `LocalShellBrowserNavigation`. The shell reports its route as a [ShellTarget] and
 * lets the bridge handle Back when an app entry exists behind the current URL.
 *
 * [deepLinkSource] carries a native one-shot route (an Android intent, a desktop launch argument),
 * or null when the host has none. The shell applies it once and consumes it; while gated, the
 * Sign-in gate takes it instead and the shell opens on it after Sign in.
 */
@Composable
fun SampleApp(
    identityRepository: IdentityRepository,
    screenViews: ScreenViewRecorder,
    settingsManager: SampleSettingsManager,
    generalSettingsManager: GeneralSettingsManager,
    interFontFamily: FontFamily = FontFamily.Default,
    screenLifecycleOwner: LifecycleOwner? = null,
    browserNavigation: BrowserNavigation<ShellTarget>? = null,
    deepLinkSource: ShellDeepLinkSource? = null,
    onOuterBack: () -> Unit = {},
) {
    val themeFlow = remember(generalSettingsManager) { generalSettingsManager.getThemeMode() }
    val themeMode by themeFlow.collectAsState(initial = ThemeMode.DEFAULT)
    val fontChoice by settingsManager.fontChoice.collectAsState()
    val animationScale by settingsManager.animationScale.collectAsState()
    val fontFamily = remember(fontChoice, interFontFamily) {
        fontFamilyFor(fontChoice, interFontFamily)
    }
    val lifecycleOwner = screenLifecycleOwner ?: LocalLifecycleOwner.current

    CompositionLocalProvider(
        LocalAnimationScale provides animationScale.multiplier,
        LocalShellBrowserNavigation provides browserNavigation,
        LocalSampleDeepLinkSource provides deepLinkSource,
        LocalScreenLifecycleOwner provides lifecycleOwner,
    ) {
        SampleTheme(
            darkTheme = themeMode.isDark(isSystemInDarkTheme()),
            fontFamily = fontFamily,
        ) {
            SampleSignInGateHost(
                identityRepository = identityRepository,
                screenViews = screenViews,
                onOuterBack = onOuterBack,
            )
        }
    }
}

/** The Compose family for [choice]; Inter is the platform-provided bundled family. */
private fun fontFamilyFor(choice: FontChoice, interFontFamily: FontFamily): FontFamily = when (choice) {
    FontChoice.STANDARD -> FontFamily.Default
    FontChoice.INTER -> interFontFamily
}

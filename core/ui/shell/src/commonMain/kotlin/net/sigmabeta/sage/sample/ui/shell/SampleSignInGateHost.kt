package net.sigmabeta.sage.sample.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import cafe.adriel.voyager.navigator.Navigator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import net.sigmabeta.sage.components.TitleBarModel
import net.sigmabeta.sage.sample.nav.SampleGateSurface
import net.sigmabeta.sage.sample.nav.gateBackFallsThroughToHost
import net.sigmabeta.sage.sample.repository.IdentityRepository
import net.sigmabeta.sage.sample.strings.api.SampleStringId
import net.sigmabeta.sage.sample.telemetry.SampleTelemetryScreen
import net.sigmabeta.sage.sample.telemetry.ScreenViewRecorder
import net.sigmabeta.sage.ui.composables.SageTopBar
import net.sigmabeta.sage.ui.composables.TopBarLeading
import net.sigmabeta.sage.ui.composables.rememberTopBarScroll
import net.sigmabeta.sage.ui.composables.text
import net.sigmabeta.sage.ui.list.currentWindowWidthClass
import net.sigmabeta.sage.ui.navscaffold.SageNavScaffold
import net.sigmabeta.sage.ui.navscaffold.ShellChrome
import net.sigmabeta.sage.ui.tabshell.LocalShellBrowserNavigation
import net.sigmabeta.sage.ui.tabshell.LocalShellPlatformBack
import net.sigmabeta.sage.ui.voyager.WithPerScreenViewModelStore

/**
 * The Sign-in gate above the tabbed shell.
 *
 * The surface comes from [SampleSignInGateHolder]: a blank surface while the startup check runs,
 * Login while Signed out, and the tabbed shell while Signed in. The shell is keyed on the User and
 * leaves composition whenever the client is not Signed in, so a Sign out (or a Session lost to a
 * 401) disposes every tab's inner navigator together with the screens and view models in it, and
 * the next Sign in opens fresh tab stacks.
 *
 * It also tells [screenViews] which screen is on display, across all three surfaces.
 *
 * Back on Blank or Login falls through to the host ([gateBackFallsThroughToHost]), like Back at the
 * shell's home root.
 */
@Composable
internal fun SampleSignInGateHost(
    identityRepository: IdentityRepository,
    screenViews: ScreenViewRecorder,
    onOuterBack: () -> Unit,
) {
    val holder = rememberSaveable(
        identityRepository,
        saver = SampleSignInGateHolder.saver(identityRepository),
    ) {
        SampleSignInGateHolder(identityRepository)
    }
    val deepLinks = LocalSampleDeepLinkSource.current
    LaunchedEffect(holder, deepLinks) {
        holder.observeIdentityAndGatedDeepLinks(deepLinks)
    }

    val outerBack by rememberUpdatedState(onOuterBack)
    val gate by holder.gate.collectAsState()
    // A deliberate Sign out runs in the gate's scope: it ends the Session, which takes the shell
    // (and every scope inside it) out of composition before the request may have finished.
    val signOutScope = rememberCoroutineScope()
    val browserNavigation = LocalShellBrowserNavigation.current

    // The screen on display, for Telemetry. The shell sets it from its routes; the gate's other surfaces here.
    val shownScreen = remember { MutableStateFlow<SampleTelemetryScreen?>(null) }
    LaunchedEffect(screenViews) { screenViews.follow(shownScreen) }
    LaunchedEffect(gate.surface) {
        when (gate.surface) {
            is SampleGateSurface.Shell -> Unit
            SampleGateSurface.Blank -> shownScreen.value = null
            SampleGateSurface.Login -> shownScreen.value = SampleTelemetryScreen.Login
        }
    }

    when (val surface = gate.surface) {
        is SampleGateSurface.Shell -> key(surface.user.id) {
            SampleNavHost(
                signInGate = holder,
                onScreenShown = { shownScreen.value = it },
                onOuterBack = onOuterBack,
                onSignOut = { signOutScope.launch { holder.signOut(browserNavigation) } },
            )
        }

        SampleGateSurface.Blank -> SampleBlankSurface(onBack = { gatedBack(surface, outerBack) })

        SampleGateSurface.Login -> SampleLoginSurface(onBack = { gatedBack(surface, outerBack) })
    }
}

private fun gatedBack(surface: SampleGateSurface, onOuterBack: () -> Unit) {
    if (gateBackFallsThroughToHost(surface)) onOuterBack()
}

/** Shown while the startup check runs: the theme's background and nothing else. */
@Composable
private fun SampleBlankSurface(onBack: () -> Unit) {
    val platformBack = LocalShellPlatformBack.current
    platformBack.Handler(enabled = true, onBack = onBack)
    Box(
        modifier = platformBack.wrap(Modifier.fillMaxSize(), onBack)
            .background(MaterialTheme.colorScheme.background),
    )
}

/**
 * Login on its own, on SAGE's scaffold and top bar: a centred title with no leading control, no
 * menu, no back arrow and no navigation bar or rail.
 *
 * [LoginScreen] gets its own root Voyager [Navigator], so its view model lives in a per-screen
 * store (SAGE's `WithPerScreenViewModelStore`) that is cleared when
 * Login leaves composition. Login's one-shot events are not navigation: the gate follows the
 * identity seam instead, so they are dropped here.
 */
@Composable
private fun SampleLoginSurface(onBack: () -> Unit) {
    var titleBar by remember { mutableStateOf<TitleBarModel?>(null) }
    val titleBarSink = remember { SampleTitleBarSink { reported -> titleBar = reported } }
    val navEffects = remember { SampleNavEffects { } }
    val platformBack = LocalShellPlatformBack.current
    val widthClass = currentWindowWidthClass()
    val title = titleBar?.title ?: SampleStringId.LOGIN_TITLE.text()
    val topBarScroll = rememberTopBarScroll()

    CompositionLocalProvider(
        LocalSampleNavEffects provides navEffects,
        LocalSampleTitleBarSink provides titleBarSink,
        LocalSampleWidthClass provides widthClass,
    ) {
        platformBack.Handler(enabled = true, onBack = onBack)

        SageNavScaffold(
            navItems = emptyList(),
            selectedKey = null,
            onSelect = {},
            widthClass = widthClass,
            chrome = ShellChrome(showNavBar = false),
            topBarScroll = topBarScroll,
            topBar = {
                SageTopBar(
                    title = title,
                    scroll = topBarScroll,
                    leading = TopBarLeading.None,
                    centered = true,
                )
            },
            modifier = platformBack.wrap(Modifier.fillMaxSize(), onBack),
        ) {
            Navigator(screen = LoginScreen, onBackPressed = null) { navigator ->
                val screen = navigator.lastItem
                navigator.saveableState("login", screen) {
                    WithPerScreenViewModelStore(screen) { screen.Content() }
                }
            }
        }
    }
}

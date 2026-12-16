package net.sigmabeta.sage.sample.ui.shell

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import net.sigmabeta.sage.appcomm.SageEvent
import net.sigmabeta.sage.sample.nav.SampleNavAction
import net.sigmabeta.sage.sample.nav.navActionFor
import net.sigmabeta.sage.sample.ui.components.api.text
import net.sigmabeta.sage.sample.strings.api.SampleStringId
import net.sigmabeta.sage.ui.composables.showSageSnackbar
import net.sigmabeta.sage.ui.list.currentWindowWidthClass
import net.sigmabeta.sage.ui.tabshell.LocalShellBrowserNavigation
import net.sigmabeta.sage.ui.tabshell.SageTabShell
import net.sigmabeta.sage.ui.tabshell.ShellTopBarOptions

/**
 * The app shell: SAGE's [SageTabShell] with the sample's Home, Browse and Search tabs.
 *
 * Each tab owns its retained inner Voyager `Navigator` and re-entry policy (SAGE's shell), and
 * feature navigation lands through [LocalSampleNavEffects]: a top-level route selects a tab, a
 * pushed route stays on the active tab, and Back runs SAGE's Back policy through the shell's
 * navigator. `ShowSnackbar` is rendered by the shell's snackbar host instead.
 *
 * The shell exists only while Signed in ([SampleSignInGateHost]). [onRouteChanged] reports its
 * active route to [signInGate], so a Session lost mid-use can come back to it, and on opening the
 * gate's route to restore is applied through the shell navigator. With a browser bridge the URL is
 * that request instead: the shell reports routes to the bridge and the bridge applies the loaded
 * URL when the shell is ready.
 *
 * [onOuterBack] is what SAGE's shell calls when its Back policy cannot pop or select the home tab.
 * [onSignOut] runs a feature's [net.sigmabeta.sage.sample.repository.SignOutRequested]. The host
 * owns it, because the sign-out outlives the shell: ending the Session takes this shell out of
 * composition.
 */
@Composable
internal fun SampleNavHost(
    signInGate: SampleSignInGateHolder,
    onOuterBack: () -> Unit = {},
    onSignOut: () -> Unit = {},
) {
    val navigatorHolder = remember { SampleShellNavigatorHolder() }
    val tabs = rememberSampleTabs(navigatorHolder)
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val widthClass = currentWindowWidthClass()
    val browserNavigation = LocalShellBrowserNavigation.current
    val deepLinkSource = LocalSampleDeepLinkSource.current
    val navigator = navigatorHolder.navigator
    val signOut by rememberUpdatedState(onSignOut)

    val menuDescription = SampleStringId.NAV_OPEN_SETTINGS_DESCRIPTION.text()
    val backDescription = SampleStringId.NAV_BACK_DESCRIPTION.text()
    val topBar = remember(navigatorHolder, menuDescription, backDescription) {
        ShellTopBarOptions(
            menuDescription = menuDescription,
            backDescription = backDescription,
            onMenu = { navigatorHolder.navigator?.push(SettingsScreen) },
        )
    }
    val navEffects = remember(navigatorHolder, snackbarHostState) {
        SampleNavEffects { event ->
            handleEffect(event, navigatorHolder, snackbarHostState, coroutineScope) { signOut() }
        }
    }

    // The route the Sign-in gate kept (a deep link that arrived while gated, or where a lost
    // Session left off). Applied once, before any deep link that is still waiting, so the newest
    // request wins. The browser applies its URL itself through SAGE's shell.
    LaunchedEffect(signInGate, navigator, browserNavigation) {
        val route = signInGate.gate.value.routeToRestore ?: return@LaunchedEffect
        if (navigator == null) return@LaunchedEffect
        if (browserNavigation == null) navigator.navigateTo(route.toShellTarget())
        signInGate.onRouteRestored()
    }
    // A native deep link (an Android intent or a desktop launch argument) is a one-shot target:
    // apply it through the shell navigator, then consume it so a recreated host cannot replay it.
    LaunchedEffect(deepLinkSource, navigator) {
        if (deepLinkSource == null || navigator == null) return@LaunchedEffect
        deepLinkSource.pending.collect { target ->
            if (target != null) {
                navigator.navigateTo(target)
                deepLinkSource.consume()
            }
        }
    }

    CompositionLocalProvider(
        LocalSampleNavEffects provides navEffects,
        LocalSampleWidthClass provides widthClass,
        LocalSampleInShell provides true,
    ) {
        SageTabShell(
            tabs = tabs,
            widthClass = widthClass,
            topBar = topBar,
            snackbarHostState = snackbarHostState,
            onRouteChanged = { target -> target.toSampleRoute()?.let(signInGate::onShellRoute) },
            onOuterBack = onOuterBack,
        )
    }
}

/**
 * Applies a feature's one-shot effect: a snackbar is rendered by the shell's host through SAGE's
 * [showSageSnackbar] (an action click or a dismissal is reported to the event's own sink), and
 * every other event goes through [navActionFor] to the shell navigator. A deliberate Sign out goes
 * to [onSignOut], the host's hand-off to the Sign-in gate.
 */
private fun handleEffect(
    event: SageEvent,
    navigatorHolder: SampleShellNavigatorHolder,
    snackbarHostState: SnackbarHostState,
    scope: CoroutineScope,
    onSignOut: () -> Unit,
) {
    if (event !is SageEvent.ShowSnackbar) {
        val navigator = navigatorHolder.navigator
        when (val action = navActionFor(event)) {
            is SampleNavAction.ShowTopLevel -> navigator?.selectTab(action.destination.destName)

            is SampleNavAction.Push -> navigator?.push(
                screenFor(
                    destination = action.destination,
                    contentId = action.contentId,
                    artworkSize = action.artworkSize,
                ),
            )

            SampleNavAction.Pop -> navigator?.back()

            SampleNavAction.SignOut -> onSignOut()

            null -> Unit
        }
        return
    }

    scope.launch {
        snackbarHostState.showSageSnackbar(event, snackbarDurationFor(event))
    }
}

/**
 * How long [event] stays up: Material's own `showSnackbar` default, which the shell kept before SAGE
 * made the duration explicit. A plain message is [SnackbarDuration.Short]; one with an action button
 * is [SnackbarDuration.Indefinite], so the user has time to act on it.
 */
internal fun snackbarDurationFor(event: SageEvent.ShowSnackbar): SnackbarDuration =
    if (event.actionDetails == null) SnackbarDuration.Short else SnackbarDuration.Indefinite

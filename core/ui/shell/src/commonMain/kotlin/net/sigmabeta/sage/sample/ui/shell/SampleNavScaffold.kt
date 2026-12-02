package net.sigmabeta.sage.sample.ui.shell
import net.sigmabeta.sage.sample.ui.components.api.text
import net.sigmabeta.sage.sample.nav.SampleTopBarState
import net.sigmabeta.sage.sample.nav.SampleScreenChrome
import net.sigmabeta.sage.sample.nav.SampleDestination
import net.sigmabeta.sage.sample.nav.SampleTopBarLeading
import net.sigmabeta.sage.sample.strings.api.SampleStringId

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import net.sigmabeta.sage.list.WidthClass
import net.sigmabeta.sage.ui.composables.ReExpandTopBarOnRouteChange
import net.sigmabeta.sage.ui.composables.SageTopBar
import net.sigmabeta.sage.ui.composables.TopBarLeading
import net.sigmabeta.sage.ui.composables.rememberTopBarScroll
import net.sigmabeta.sage.ui.composables.topBarNestedScroll
import net.sigmabeta.sage.ui.list.LocalListSideInsets
import net.sigmabeta.sage.ui.vector

/**
 * The app's navigation chrome: SAGE's animated [SageTopBar], plus the top-level destinations as a
 * bottom bar on [WidthClass.COMPACT] windows and a rail on anything wider.
 *
 * [selectedDestination] is the *active tab*, not the top screen: a pushed screen keeps its owning
 * tab highlighted in both the bottom bar and the rail. [chrome] comes from the active screen's
 * [SampleChromeController]. Search hides the top bar while it is visible (its overlay search field
 * replaces it); [SampleNavHost] resets the chrome on every route change. The Scaffold uses zero
 * content insets: the top and bottom bars supply their own system-bar insets, and
 * a screen that hides the top bar handles the status bar itself (as Search does). The width class is
 * computed once by [SampleNavHost] from the window size (see `currentWindowWidthClass`); using SAGE's
 * [WidthClass] keeps the nav suite and list/grid layout on the same breakpoints. The rail is a
 * sibling of the [Scaffold] rather than part of it, so it spans the full window height next to the
 * content instead of sitting below the top bar.
 *
 * Edge to edge, the rail pads itself past the start edge's cutout and system bars ([railInsetSides]);
 * the content gets the remaining side insets as SAGE's [LocalListSideInsets]
 * ([listSideInsetSides]), so list and grid rows stay clear of a landscape cutout or 3-button
 * navigation bar while their backgrounds still reach the window edge.
 *
 * The top bar shows the active screen's title and a hamburger that opens Settings
 * ([SampleTopBarLeading.MENU]) or a back arrow that pops the screen ([SampleTopBarLeading.BACK]).
 * It collapses as the active list or grid scrolls ([topBarNestedScroll]) and re-expands whenever
 * [activeRouteKey] changes — a tab switch, a deep push or a pop ([ReExpandTopBarOnRouteChange],
 * stretched by the animation-scale setting). The bottom bar and rail are outside that collapsing area.
 */
@Composable
fun SampleNavScaffold(
    selectedDestination: SampleDestination,
    widthClass: WidthClass,
    chrome: SampleScreenChrome,
    topBar: SampleTopBarState,
    activeRouteKey: String,
    snackbarHostState: SnackbarHostState,
    onSelectDestination: (SampleDestination) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    val useRail = widthClass != WidthClass.COMPACT
    val topBarScroll = rememberTopBarScroll()
    ReExpandTopBarOnRouteChange(topBarScroll, activeRouteKey)

    Row(modifier = Modifier.fillMaxSize()) {
        if (useRail) {
            NavigationRail(windowInsets = WindowInsets.safeDrawing.only(railInsetSides)) {
                SampleDestination.topLevel.forEach { item ->
                    NavigationRailItem(
                        selected = item == selectedDestination,
                        onClick = { onSelectDestination(item) },
                        icon = { DestinationIcon(item) },
                        label = { Text(item.label.text()) },
                    )
                }
            }
        }

        Scaffold(
            // Take the space left over beside the rail (or the whole window when there is none).
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .topBarNestedScroll(topBarScroll),
            topBar = {
                SageTopBar(
                    title = topBar.title,
                    scroll = topBarScroll,
                    leading = topBarLeading(topBar.leading, onOpenSettings, onBack),
                    visible = chrome.showTopBar,
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        SampleDestination.topLevel.forEach { item ->
                            NavigationBarItem(
                                selected = item == selectedDestination,
                                onClick = { onSelectDestination(item) },
                                icon = { DestinationIcon(item) },
                                label = { Text(item.label.text()) },
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            CompositionLocalProvider(
                LocalListSideInsets provides WindowInsets.safeDrawing.only(listSideInsetSides(useRail)),
            ) {
                content(innerPadding)
            }
        }
    }
}

/** The edges the navigation rail pads itself past: the start edge it sits on, and its full height. */
internal val railInsetSides: WindowInsetsSides = WindowInsetsSides.Start + WindowInsetsSides.Vertical

/**
 * The side edges list and grid content must clear itself ([LocalListSideInsets]): only the end
 * edge beside the rail, which already covers the start; both sides when there is no rail.
 */
internal fun listSideInsetSides(useRail: Boolean): WindowInsetsSides =
    if (useRail) WindowInsetsSides.End else WindowInsetsSides.Horizontal

/** The bar's leading button for [leading]; the descriptions are the sample's own text. */
@Composable
private fun topBarLeading(
    leading: SampleTopBarLeading,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
): TopBarLeading = when (leading) {
    SampleTopBarLeading.MENU -> TopBarLeading.Menu(
        description = SampleStringId.NAV_OPEN_SETTINGS_DESCRIPTION.text(),
        onClick = onOpenSettings,
    )

    SampleTopBarLeading.BACK -> TopBarLeading.Back(
        description = SampleStringId.NAV_BACK_DESCRIPTION.text(),
        onClick = onBack,
    )
}

/** The item's label is always rendered next to the icon, so the icon can stay decorative. */
@Composable
private fun DestinationIcon(destination: SampleDestination) {
    Icon(
        imageVector = destination.icon.vector(),
        contentDescription = null,
    )
}

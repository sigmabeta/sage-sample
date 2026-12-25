package net.sigmabeta.sage.sample.ui.shell

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import net.sigmabeta.sage.sample.models.ContentArtworkSize
import net.sigmabeta.sage.sample.models.ContentId
import net.sigmabeta.sage.sample.nav.SampleDestination
import net.sigmabeta.sage.ui.composables.text
import net.sigmabeta.sage.ui.navscaffold.ShellNavItem
import net.sigmabeta.sage.ui.tabshell.LocalShellNavigator
import net.sigmabeta.sage.ui.tabshell.ShellNavigator
import net.sigmabeta.sage.ui.tabshell.ShellTab
import net.sigmabeta.sage.ui.vector

/**
 * One top-level destination as a SAGE [ShellTab].
 *
 * [destination.destName] is the tab's key, which is also the tab segment of the sample's URLs and
 * [net.sigmabeta.sage.ui.tabshell.ShellTarget.tabKey]. [root] comes from [screenFor], a long-lived
 * `data object`, so Voyager keeps that screen's view model and saveable state while its tab is off
 * screen.
 */
internal class SampleTab(
    val destination: SampleDestination,
    label: String,
    private val navigatorHolder: SampleShellNavigatorHolder,
) : ShellTab(
    navItem = ShellNavItem(
        key = destination.destName,
        label = label,
        icon = { DestinationIcon(destination) },
    ),
    root = screenFor(destination),
) {
    @Composable
    override fun Content() {
        CaptureShellNavigator(navigatorHolder)
        super.Content()
    }
}

/** The top-level tabs in bottom-bar / rail display order, with labels from the shared string table. */
@Composable
internal fun rememberSampleTabs(navigatorHolder: SampleShellNavigatorHolder): List<SampleTab> {
    val homeLabel = SampleDestination.HOME.label.text()
    val browseLabel = SampleDestination.BROWSE.label.text()
    val searchLabel = SampleDestination.SEARCH.label.text()
    return remember(navigatorHolder, homeLabel, browseLabel, searchLabel) {
        listOf(
            SampleTab(SampleDestination.HOME, homeLabel, navigatorHolder),
            SampleTab(SampleDestination.BROWSE, browseLabel, navigatorHolder),
            SampleTab(SampleDestination.SEARCH, searchLabel, navigatorHolder),
        )
    }
}

/** The item's label is always rendered next to the icon, so the icon can stay decorative. */
@Composable
private fun DestinationIcon(destination: SampleDestination) {
    Icon(
        imageVector = destination.icon.vector(),
        contentDescription = null,
    )
}

/**
 * Holds the shell's [ShellNavigator] for effects that live above the shell (the gate's route
 * restore, native deep links and feature navigation effects). SAGE provides [LocalShellNavigator]
 * to the shell's screens and top bar only, so each tab captures the same navigator as soon as its
 * content composes.
 */
@Stable
internal class SampleShellNavigatorHolder {
    var navigator: ShellNavigator? by mutableStateOf(null)
        internal set
}

@Composable
internal fun CaptureShellNavigator(holder: SampleShellNavigatorHolder) {
    val navigator = LocalShellNavigator.current
    SideEffect { holder.navigator = navigator }
}

/**
 * The [SampleScreen] for a destination the app can reach (top-level roots and pushed screens).
 *
 * Only the parameterized Content detail destination consumes [contentId] and [artworkSize]; for
 * every other destination they are ignored.
 */
internal fun screenFor(
    destination: SampleDestination,
    contentId: ContentId? = null,
    artworkSize: ContentArtworkSize? = null,
): SampleScreen = when (destination) {
    SampleDestination.HOME -> HomeScreen
    SampleDestination.BROWSE -> BrowseScreen
    SampleDestination.LIST_ITEMS -> ListItemsScreen
    SampleDestination.LIST_ITEMS_WITH_IMAGES -> ListItemsWithImagesScreen
    SampleDestination.GRID_OF_IMAGES -> GridOfImagesScreen
    SampleDestination.CONTENT_DETAIL -> ContentDetailScreen(contentId?.value, artworkSize?.value)
    SampleDestination.SEARCH -> SearchScreen
    SampleDestination.SETTINGS -> SettingsScreen
    SampleDestination.COMPONENT_LIBRARY -> ComponentLibraryScreen
}

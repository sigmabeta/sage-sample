package net.sigmabeta.sage.sample.ui.shell

import net.sigmabeta.sage.sample.models.ContentId
import net.sigmabeta.sage.sample.nav.SampleDestination
import net.sigmabeta.sage.sample.nav.SampleRoute
import net.sigmabeta.sage.ui.tabshell.ShellTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The mapping between the sample's URL/gate route model ([SampleRoute]) and SAGE's shell route
 * ([ShellTarget]): a tab root has a null screen, and a pushed route carries the screen instance
 * the shell can match by equality.
 */
class SampleShellRouteTest {
    private val listItems = SampleRoute(SampleDestination.BROWSE, SampleDestination.LIST_ITEMS)
    private val detail = SampleRoute(
        SampleDestination.HOME,
        SampleDestination.CONTENT_DETAIL,
        ContentId("list-items:7"),
    )

    @Test
    fun `a tab root maps to the tab key with no screen`() {
        assertEquals(
            ShellTarget(tabKey = SampleDestination.HOME.destName, screen = null),
            SampleRoute.HOME.toShellTarget(),
        )
        assertEquals(
            SampleRoute.HOME,
            ShellTarget(SampleDestination.HOME.destName).toSampleRoute(),
        )
    }

    @Test
    fun `a pushed route maps to the tab key and its screen`() {
        assertEquals(
            ShellTarget(SampleDestination.BROWSE.destName, ListItemsScreen),
            listItems.toShellTarget(),
        )
        assertEquals(listItems, listItems.toShellTarget().toSampleRoute())
    }

    @Test
    fun `a content detail route keeps its content id through the mapping`() {
        val target = detail.toShellTarget()

        assertEquals(ShellTarget(SampleDestination.HOME.destName, ContentDetailScreen("list-items:7")), target)
        assertEquals(detail, target.toSampleRoute())
    }

    @Test
    fun `every destination maps between a sample route and a shell target`() {
        val expected = listOf(
            SampleDestination.HOME to
                ShellTarget(SampleDestination.HOME.destName, screen = null),
            SampleDestination.BROWSE to
                ShellTarget(SampleDestination.BROWSE.destName, screen = null),
            SampleDestination.SEARCH to
                ShellTarget(SampleDestination.SEARCH.destName, screen = null),
            SampleDestination.LIST_ITEMS to
                ShellTarget(SampleDestination.HOME.destName, ListItemsScreen),
            SampleDestination.LIST_ITEMS_WITH_IMAGES to
                ShellTarget(SampleDestination.HOME.destName, ListItemsWithImagesScreen),
            SampleDestination.GRID_OF_IMAGES to
                ShellTarget(SampleDestination.HOME.destName, GridOfImagesScreen),
            SampleDestination.CONTENT_DETAIL to
                ShellTarget(SampleDestination.HOME.destName, ContentDetailScreen()),
            SampleDestination.SETTINGS to
                ShellTarget(SampleDestination.HOME.destName, SettingsScreen),
            SampleDestination.COMPONENT_LIBRARY to
                ShellTarget(SampleDestination.HOME.destName, ComponentLibraryScreen),
        )

        assertEquals(SampleDestination.entries.toSet(), expected.map { it.first }.toSet())
        expected.forEach { (destination, target) ->
            val route = if (destination.isTopLevel) {
                SampleRoute(destination, destination)
            } else {
                SampleRoute(SampleDestination.HOME, destination)
            }

            assertEquals(target, route.toShellTarget())
            assertEquals(route, target.toSampleRoute())
        }
    }

    @Test
    fun `unknown tab keys or screens do not map to a route`() {
        assertNull(ShellTarget("nope").toSampleRoute())
        assertNull(ShellTarget(SampleDestination.HOME.destName, LoginScreen).toSampleRoute())
    }

    @Test
    fun `the URL codec round-trips through shell targets`() {
        listOf(
            SampleRoute.HOME,
            SampleRoute(SampleDestination.BROWSE, SampleDestination.BROWSE),
            listItems,
            detail,
            SampleRoute(SampleDestination.HOME, SampleDestination.SETTINGS),
        ).forEach { route ->
            val encoded = requireNotNull(encodeShellTarget(route.toShellTarget()))
            assertEquals(route, decodeShellTarget(encoded)?.toSampleRoute())
        }
    }
}

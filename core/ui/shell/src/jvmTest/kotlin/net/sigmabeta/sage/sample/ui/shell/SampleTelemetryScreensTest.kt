package net.sigmabeta.sage.sample.ui.shell

import net.sigmabeta.sage.sample.nav.SampleDestination
import org.junit.Assert.assertEquals
import org.junit.Test

/** The names Telemetry sends for the app's screens. Renaming one splits its history. */
class SampleTelemetryScreensTest {
    @Test
    fun `every destination has its own pinned name`() {
        assertEquals(
            mapOf(
                SampleDestination.HOME to "Home",
                SampleDestination.BROWSE to "Browse",
                SampleDestination.SEARCH to "Search",
                SampleDestination.LIST_ITEMS to "ListItems",
                SampleDestination.LIST_ITEMS_WITH_IMAGES to "ListItemsWithImages",
                SampleDestination.GRID_OF_IMAGES to "GridOfImages",
                SampleDestination.CONTENT_DETAIL to "ContentDetail",
                SampleDestination.SETTINGS to "Settings",
                SampleDestination.COMPONENT_LIBRARY to "ComponentLibrary",
            ),
            SampleDestination.entries.associateWith { it.telemetryScreen::class.simpleName },
        )
    }
}

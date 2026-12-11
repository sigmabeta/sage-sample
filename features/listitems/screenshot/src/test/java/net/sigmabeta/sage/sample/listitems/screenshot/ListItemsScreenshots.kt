package net.sigmabeta.sage.sample.listitems.screenshot

import net.sigmabeta.sage.testing.screenshot.ScreenshotTest
import org.junit.Test

class ListItemsScreenshots : ScreenshotTest() {
    @Test
    fun listItems() = snapshot { ListItems(syntheticWidthClass = widthClass) }

    @Test
    fun listItemsLoading() = snapshot {
        ListItemsLoading(syntheticWidthClass = widthClass)
    }

    @Test
    fun listItemsEmpty() = snapshot {
        ListItemsEmpty(syntheticWidthClass = widthClass)
    }

    @Test
    fun listItemsError() = snapshot {
        ListItemsError(syntheticWidthClass = widthClass)
    }
}

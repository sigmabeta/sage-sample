package net.sigmabeta.sage.sample.listitems.screenshot

import net.sigmabeta.sage.testing.screenshot.ScreenshotTest
import org.junit.Test

class ListItemsWithImagesScreenshots : ScreenshotTest() {
    @Test
    fun listItemsWithImages() = snapshot {
        ListItemsWithImages(syntheticWidthClass = widthClass)
    }

    @Test
    fun listItemsWithImagesLoading() = snapshot {
        ListItemsWithImagesLoading(syntheticWidthClass = widthClass)
    }

    @Test
    fun listItemsWithImagesEmpty() = snapshot {
        ListItemsWithImagesEmpty(syntheticWidthClass = widthClass)
    }

    @Test
    fun listItemsWithImagesError() = snapshot {
        ListItemsWithImagesError(syntheticWidthClass = widthClass)
    }
}

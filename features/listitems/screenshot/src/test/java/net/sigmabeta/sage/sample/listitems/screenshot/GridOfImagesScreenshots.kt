package net.sigmabeta.sage.sample.listitems.screenshot

import net.sigmabeta.sage.testing.screenshot.ScreenshotTest
import org.junit.Test

class GridOfImagesScreenshots : ScreenshotTest() {
    @Test
    fun gridOfImages() = snapshot { GridOfImages(syntheticWidthClass = widthClass) }

    @Test
    fun gridOfImagesLoading() = snapshot {
        GridOfImagesLoading(syntheticWidthClass = widthClass)
    }

    @Test
    fun gridOfImagesEmpty() = snapshot {
        GridOfImagesEmpty(syntheticWidthClass = widthClass)
    }

    @Test
    fun gridOfImagesError() = snapshot {
        GridOfImagesError(syntheticWidthClass = widthClass)
    }
}

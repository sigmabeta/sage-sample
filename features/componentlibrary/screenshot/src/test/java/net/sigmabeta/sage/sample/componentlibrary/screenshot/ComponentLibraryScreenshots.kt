package net.sigmabeta.sage.sample.componentlibrary.screenshot

import net.sigmabeta.sage.testing.screenshot.ScreenshotTest
import org.junit.Test

class ComponentLibraryScreenshots : ScreenshotTest() {
    @Test
    fun componentLibraryList() = snapshot { ComponentLibraryList(syntheticWidthClass = widthClass) }

    @Test
    fun componentLibraryGrid() = snapshot { ComponentLibraryGrid(syntheticWidthClass = widthClass) }

    @Test
    fun componentLibraryColumns() = snapshot { ComponentLibraryColumns(syntheticWidthClass = widthClass) }
}

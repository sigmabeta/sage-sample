package net.sigmabeta.sage.sample.browse.screenshot

import net.sigmabeta.sage.testing.screenshot.ScreenshotTest
import org.junit.Test

class BrowseScreenshots : ScreenshotTest() {
    @Test
    fun browse() = snapshot { Browse(syntheticWidthClass = widthClass) }
}

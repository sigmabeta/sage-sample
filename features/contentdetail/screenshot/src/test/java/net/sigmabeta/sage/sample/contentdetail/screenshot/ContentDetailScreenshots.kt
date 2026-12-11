package net.sigmabeta.sage.sample.contentdetail.screenshot

import net.sigmabeta.sage.testing.screenshot.ScreenshotTest
import org.junit.Test

class ContentDetailScreenshots : ScreenshotTest() {
    @Test
    fun contentDetailLoaded() = snapshot {
        ContentDetailLoaded(syntheticWidthClass = widthClass)
    }

    @Test
    fun contentDetailFavorited() = snapshot {
        ContentDetailFavorited(syntheticWidthClass = widthClass)
    }

    @Test
    fun contentDetailLoading() = snapshot {
        ContentDetailLoading(syntheticWidthClass = widthClass)
    }

    @Test
    fun contentDetailNotFound() = snapshot {
        ContentDetailNotFound(syntheticWidthClass = widthClass)
    }

    @Test
    fun contentDetailError() = snapshot {
        ContentDetailError(syntheticWidthClass = widthClass)
    }
}

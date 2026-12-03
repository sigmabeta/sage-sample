package net.sigmabeta.sage.sample.search.screenshot

import net.sigmabeta.sage.testing.screenshot.ScreenshotTest
import org.junit.Test

class SearchScreenshots : ScreenshotTest() {
    @Test
    fun searchResting() = snapshot { SearchResting() }

    @Test
    fun searchResults() = snapshot { SearchResults() }

    @Test
    fun searchLoading() = snapshot { SearchLoading() }

    @Test
    fun searchNoResults() = snapshot { SearchNoResults() }
}

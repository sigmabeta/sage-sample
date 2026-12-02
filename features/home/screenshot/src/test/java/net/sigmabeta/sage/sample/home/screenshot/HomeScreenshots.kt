package net.sigmabeta.sage.sample.home.screenshot

import net.sigmabeta.sage.testing.screenshot.ScreenshotTest
import org.junit.Test

/**
 * Paparazzi snapshots of each Home fixture across the device matrix.
 *
 * One `@Test` per fixture; the parameterized runner repeats every test per device × theme.
 */
class HomeScreenshots : ScreenshotTest() {
    @Test
    fun home() = snapshot { Home(syntheticWidthClass = widthClass) }

    @Test
    fun homeLoading() = snapshot { HomeLoading(syntheticWidthClass = widthClass) }

    @Test
    fun homeEmpty() = snapshot { HomeEmpty(syntheticWidthClass = widthClass) }

    @Test
    fun homeError() = snapshot { HomeError(syntheticWidthClass = widthClass) }
}

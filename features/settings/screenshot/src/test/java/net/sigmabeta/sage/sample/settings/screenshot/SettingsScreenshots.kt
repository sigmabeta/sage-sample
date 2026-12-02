package net.sigmabeta.sage.sample.settings.screenshot

import net.sigmabeta.sage.testing.screenshot.ScreenshotTest
import org.junit.Test

class SettingsScreenshots : ScreenshotTest() {
    @Test
    fun settings() = snapshot { Settings(syntheticWidthClass = widthClass) }

    @Test
    fun settingsExpandedDropdown() = snapshot {
        SettingsExpandedDropdown(syntheticWidthClass = widthClass)
    }
}

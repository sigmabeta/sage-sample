package net.sigmabeta.sage.sample

import androidx.compose.ui.graphics.toArgb
import java.io.File
import net.sigmabeta.sage.sample.ui.theme.api.SampleDarkColors
import net.sigmabeta.sage.sample.ui.theme.api.SampleLightColors
import net.sigmabeta.sage.testing.assertLaunchBackgroundMatches
import org.junit.Test

/** Pins the launch window's background to the sample's light and dark colour schemes. */
class LaunchBackgroundTest {
    @Test
    fun `the launch background is the theme's background`() = assertLaunchBackgroundMatches(
        resourceDirectory = File("src/main/res"),
        lightBackground = SampleLightColors.background.toArgb(),
        darkBackground = SampleDarkColors.background.toArgb(),
    )
}

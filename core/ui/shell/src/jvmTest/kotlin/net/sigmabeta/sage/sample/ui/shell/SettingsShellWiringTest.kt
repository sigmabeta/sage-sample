package net.sigmabeta.sage.sample.ui.shell

import net.sigmabeta.sage.appcomm.SageEvent
import net.sigmabeta.sage.sample.nav.SampleDestination
import net.sigmabeta.sage.ui.settings.SageSettingsEvent
import net.sigmabeta.sage.ui.tabshell.TablessScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** The shell's wiring for the shared settings screen and its events. */
class SettingsShellWiringTest {
    @Test
    fun `settings is the tabless screen for the settings destination`() {
        val screen: SampleScreen = SettingsScreen

        assertEquals(SampleDestination.SETTINGS, screen.destination)
        assertTrue(screen is TablessScreen)
    }

    @Test
    fun `the shared component library event navigates to the component library`() {
        assertEquals(
            SageEvent.NavigateTo(
                destination = SampleDestination.COMPONENT_LIBRARY.destName,
                source = "SettingsViewModel",
            ),
            settingsNavEvent(SageSettingsEvent.OpenComponentLibrary),
        )
    }

    @Test
    fun `other events pass through unchanged`() {
        val event = SageEvent.NavigateBack(source = "test")

        assertSame(event, settingsNavEvent(event))
    }
}

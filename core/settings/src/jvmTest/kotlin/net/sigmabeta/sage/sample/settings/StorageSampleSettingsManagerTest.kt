package net.sigmabeta.sage.sample.settings

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import net.sigmabeta.sage.settings.ThemeMode
import net.sigmabeta.sage.testing.FakeStorage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The Storage-backed manager's demo outcome: default when absent, and written/read across
 * manager instances through the same [Storage], which is what survives an app restart.
 */
class StorageSampleSettingsManagerTest {
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val storage = FakeStorage()

    @Test
    fun `demo outcome defaults to content when nothing is stored`() {
        assertEquals(DemoOutcome.CONTENT, manager().demoOutcome.value)
    }

    @Test
    fun `setting a demo outcome updates the observable value`() {
        val settings = manager()

        settings.setDemoOutcome(DemoOutcome.EMPTY)

        assertEquals(DemoOutcome.EMPTY, settings.demoOutcome.value)
    }

    @Test
    fun `demo outcome persists through storage for a new manager`() {
        manager().setDemoOutcome(DemoOutcome.ERROR)

        assertEquals(DemoOutcome.ERROR, manager().demoOutcome.value)
    }

    @Test
    fun `animation scale defaults to one time when nothing is stored`() {
        assertEquals(AnimationScale.ONE_X, manager().animationScale.value)
    }

    @Test
    fun `animation scale persists through storage for a new manager`() {
        manager().setAnimationScale(AnimationScale.FIVE_X)

        assertEquals(AnimationScale.FIVE_X, manager().animationScale.value)
    }

    @Test
    fun `settings written the old way keep their meaning`() {
        // Values and keys exactly as earlier releases stored them: users' choices must survive.
        val old = FakeStorage()
        old.saveString("setting.appearance.theme", "DARK")
        old.saveString("setting.appearance.font", "INTER")
        old.saveString("setting.debug.simulate_delay", "TWO_SECONDS")
        old.saveString("setting.debug.animation_scale", "THREE_X")
        old.saveString("setting.debug.home_shows_same_content", "false")
        old.saveString("setting.debug.demo_outcome", "EMPTY")

        val settings = StorageSampleSettingsManager(storage = old, scope = scope)

        assertEquals(ThemeMode.DARK, settings.themeMode.value)
        assertEquals(FontChoice.INTER, settings.fontChoice.value)
        assertEquals(SimulateDelay.TWO_SECONDS, settings.simulateDelay.value)
        assertEquals(AnimationScale.THREE_X, settings.animationScale.value)
        assertFalse(settings.homeShowsSameContent.value)
        assertEquals(DemoOutcome.EMPTY, settings.demoOutcome.value)
    }

    @Test
    fun `settings are still written under the old keys and values`() {
        val settings = manager()

        settings.setThemeMode(ThemeMode.LIGHT)
        settings.setFontChoice(FontChoice.INTER)
        settings.setSimulateDelay(SimulateDelay.FIVE_SECONDS)
        settings.setAnimationScale(AnimationScale.TWO_X)
        settings.setHomeShowsSameContent(false)
        settings.setDemoOutcome(DemoOutcome.ERROR)

        assertEquals("LIGHT", storage.raw("setting.appearance.theme"))
        assertEquals("INTER", storage.raw("setting.appearance.font"))
        assertEquals("FIVE_SECONDS", storage.raw("setting.debug.simulate_delay"))
        assertEquals("TWO_X", storage.raw("setting.debug.animation_scale"))
        assertEquals("false", storage.raw("setting.debug.home_shows_same_content"))
        assertEquals("ERROR", storage.raw("setting.debug.demo_outcome"))
    }

    @Test
    fun `missing or unrecognised stored values fall back to the defaults`() {
        storage.saveString("setting.appearance.theme", "BOGUS")
        storage.saveString("setting.debug.home_shows_same_content", "maybe")

        val settings = manager()

        assertEquals(ThemeMode.SYSTEM, settings.themeMode.value)
        assertEquals(FontChoice.STANDARD, settings.fontChoice.value)
        assertEquals(SimulateDelay.NONE, settings.simulateDelay.value)
        assertTrue(settings.homeShowsSameContent.value)
    }

    private fun manager(): StorageSampleSettingsManager =
        StorageSampleSettingsManager(storage = storage, scope = scope)
}

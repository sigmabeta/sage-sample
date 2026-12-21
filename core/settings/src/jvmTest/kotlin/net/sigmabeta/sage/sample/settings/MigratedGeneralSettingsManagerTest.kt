package net.sigmabeta.sage.sample.settings

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import net.sigmabeta.sage.settings.GeneralSettingsManager
import net.sigmabeta.sage.settings.ThemeMode
import net.sigmabeta.sage.testing.FakeStorage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The one-time theme migration from the sample's old key to SAGE's shared theme key. */
class MigratedGeneralSettingsManagerTest {
    @Test
    fun `a missing legacy and new key leaves the new key unset and reads the default`() = runBlocking {
        val storage = FakeStorage()
        val manager = migratedGeneralSettingsManager(storage)

        assertEquals(ThemeMode.DEFAULT, manager.getThemeMode().first())
        assertNull(storage.raw(SAGE_THEME_MODE_KEY))
    }

    @Test
    fun `a stored legacy theme copies once to the new key`() = runBlocking {
        ThemeMode.entries.forEach { mode ->
            val storage = FakeStorage(mapOf(LEGACY_THEME_MODE_KEY to mode.name))
            val manager = migratedGeneralSettingsManager(storage)

            assertEquals(mode.name, mode, manager.getThemeMode().first())
            assertEquals(mode.name, mode.name, storage.raw(SAGE_THEME_MODE_KEY))
            assertEquals(
                "legacy key is left in place",
                mode.name,
                storage.raw(LEGACY_THEME_MODE_KEY),
            )
        }
    }

    @Test
    fun `a value already on the new key wins over the legacy key`() = runBlocking {
        val storage = FakeStorage(
            mapOf(
                LEGACY_THEME_MODE_KEY to "DARK",
                SAGE_THEME_MODE_KEY to "LIGHT",
            ),
        )
        val manager = migratedGeneralSettingsManager(storage)

        assertEquals(ThemeMode.LIGHT, manager.getThemeMode().first())
        assertEquals("LIGHT", storage.raw(SAGE_THEME_MODE_KEY))
    }

    @Test
    fun `an invalid legacy value is not copied`() = runBlocking {
        listOf("", "garbage", "dark", "Dark", "1", " DARK").forEach { stored ->
            val storage = FakeStorage(mapOf(LEGACY_THEME_MODE_KEY to stored))
            val manager = migratedGeneralSettingsManager(storage)

            assertEquals("'$stored'", ThemeMode.DEFAULT, manager.getThemeMode().first())
            assertNull("'$stored'", storage.raw(SAGE_THEME_MODE_KEY))
        }
    }

    @Test
    fun `writing the new key is seen by the flow and stops migration`() = runBlocking {
        val storage = FakeStorage(mapOf(LEGACY_THEME_MODE_KEY to "DARK"))
        val manager = migratedGeneralSettingsManager(storage)
        assertEquals(ThemeMode.DARK, manager.getThemeMode().first())

        manager.setThemeMode(ThemeMode.LIGHT)
        assertEquals(ThemeMode.LIGHT, manager.getThemeMode().first())
        assertEquals("LIGHT", storage.raw(SAGE_THEME_MODE_KEY))
    }

    @Test
    fun `an invalid new key still wins over the legacy key`() = runBlocking {
        val storage = FakeStorage(
            mapOf(
                LEGACY_THEME_MODE_KEY to "DARK",
                SAGE_THEME_MODE_KEY to "BOGUS",
            ),
        )

        assertEquals(
            ThemeMode.DEFAULT,
            migratedGeneralSettingsManager(storage).getThemeMode().first(),
        )
        assertEquals("BOGUS", storage.raw(SAGE_THEME_MODE_KEY))
    }

    @Test
    fun `the bindings provider wraps storage with the migration`() = runBlocking {
        val storage = FakeStorage(mapOf(LEGACY_THEME_MODE_KEY to "DARK"))

        assertEquals(
            ThemeMode.DARK,
            SettingsManagerBindings.provideGeneralSettingsManager(storage).getThemeMode().first(),
        )
        assertEquals("DARK", storage.raw(SAGE_THEME_MODE_KEY))
    }

    @Test
    fun `other general settings pass through untouched`() = runBlocking {
        val storage = FakeStorage(mapOf("setting.general.screen" to "false"))
        val manager: GeneralSettingsManager = migratedGeneralSettingsManager(storage)

        assertEquals(false, manager.getKeepScreenOn().first())
        manager.setNeedsAutoMigrate(false)
        assertEquals("false", storage.raw("setting.general.automigrate"))
    }
}

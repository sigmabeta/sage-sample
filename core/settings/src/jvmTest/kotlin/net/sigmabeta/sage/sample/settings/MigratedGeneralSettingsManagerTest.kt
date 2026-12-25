package net.sigmabeta.sage.sample.settings

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import net.sigmabeta.sage.settings.ThemeMode
import net.sigmabeta.sage.settings.migratedGeneralSettingsManager
import net.sigmabeta.sage.testing.FakeStorage
import org.junit.Assert.assertEquals
import org.junit.Test

private const val LEGACY_THEME_KEY = "setting.appearance.theme"
private const val SAGE_THEME_KEY = "setting.general.theme"

/** The sample's real legacy theme key and values migrate through SAGE's shared migration. */
class MigratedGeneralSettingsManagerTest {
    @Test
    fun `the legacy theme key and values migrate to SAGE's shared key`() = runBlocking {
        ThemeMode.entries.forEach { mode ->
            val storage = FakeStorage(mapOf(LEGACY_THEME_KEY to mode.name))
            val manager = migratedGeneralSettingsManager(
                storage,
                legacyThemeKey = LEGACY_THEME_KEY,
            )

            assertEquals(mode, manager.getThemeMode().first())
            assertEquals(mode.name, storage.raw(SAGE_THEME_KEY))
            assertEquals("legacy key is left in place", mode.name, storage.raw(LEGACY_THEME_KEY))
        }

        val storage = FakeStorage(mapOf(LEGACY_THEME_KEY to "DARK"))
        assertEquals(
            ThemeMode.DARK,
            SettingsManagerBindings.provideGeneralSettingsManager(storage).getThemeMode().first(),
        )
        assertEquals("DARK", storage.raw(SAGE_THEME_KEY))
    }
}

package net.sigmabeta.sage.sample.uitest

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import net.sigmabeta.sage.components.DropdownSettingListModel
import net.sigmabeta.sage.settings.ThemeMode
import net.sigmabeta.sage.ui.SageSettingsStringId
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsTest {
    @Test
    fun choosingDarkThemeStoresIt() = runSampleUiTest(deepLink = "sagesample://settings") {
        assertTitle(SageSettingsStringId.SETTINGS_TITLE)
        assertItemDisplayed<DropdownSettingListModel>(
            text(SageSettingsStringId.LABEL_THEME),
            text(SageSettingsStringId.THEME_SYSTEM),
        )

        // The row opens a menu of the choices.
        click(text(SageSettingsStringId.LABEL_THEME))
        click(text(SageSettingsStringId.THEME_DARK))

        assertItemDisplayed<DropdownSettingListModel>(
            text(SageSettingsStringId.LABEL_THEME),
            text(SageSettingsStringId.THEME_DARK),
        )
        assertEquals(ThemeMode.DARK, storedThemeMode())
    }

    private fun SampleUiTest.storedThemeMode(): ThemeMode =
        runBlocking { generalSettingsManager.getThemeMode().first() }
}

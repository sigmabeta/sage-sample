package net.sigmabeta.sage.sample.uitest

import net.sigmabeta.sage.components.DropdownSettingListModel
import net.sigmabeta.sage.settings.ThemeMode
import net.sigmabeta.sage.sample.strings.api.SampleStringId
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsTest {
    @Test
    fun choosingDarkThemeStoresIt() = runSampleUiTest {
        openSettings()
        assertTitle(SampleStringId.SETTINGS_TITLE)
        assertItemDisplayed<DropdownSettingListModel>(
            text(SampleStringId.SETTINGS_LABEL_THEME),
            text(SampleStringId.SETTINGS_THEME_SYSTEM),
        )

        // The row opens a menu of the choices.
        click(text(SampleStringId.SETTINGS_LABEL_THEME))
        click(text(SampleStringId.SETTINGS_THEME_DARK))

        assertItemDisplayed<DropdownSettingListModel>(
            text(SampleStringId.SETTINGS_LABEL_THEME),
            text(SampleStringId.SETTINGS_THEME_DARK),
        )
        assertEquals(ThemeMode.DARK, settings.themeMode.value)
    }
}

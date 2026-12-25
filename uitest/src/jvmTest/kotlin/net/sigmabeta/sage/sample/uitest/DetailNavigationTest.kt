package net.sigmabeta.sage.sample.uitest

import net.sigmabeta.sage.components.SingleTextListModel
import net.sigmabeta.sage.sample.nav.SampleDestination
import net.sigmabeta.sage.sample.strings.api.SampleStringId
import net.sigmabeta.sage.ui.SageSettingsStringId
import kotlin.test.Test

/** Screens pushed onto a tab and popped with the top bar's back arrow. */
class DetailNavigationTest {
    @Test
    fun pushesAndPopsContentDetail() = runSampleUiTest {
        openTab(SampleDestination.BROWSE)
        clickItem<SingleTextListModel>(text(SampleStringId.BROWSE_OPEN_CONTENT_DETAIL))

        // The demo source loads the item off the Compose clock. The favorite button sits right
        // under the hero in every layout; the Details header may be below the fold on a phone, and
        // assertSectionHeader scrolls to it.
        waitForContent(SampleStringId.CONTENT_DETAIL_FAVORITE_ADD)
        assertTabSelected(SampleDestination.BROWSE)
        assertCtaDisplayed(text(SampleStringId.CONTENT_DETAIL_FAVORITE_ADD))
        assertSectionHeader(text(SampleStringId.CONTENT_DETAIL_SECTION_DETAILS))

        navigateBack()
        assertTitle(SampleStringId.BROWSE_TITLE)
        assertTabSelected(SampleDestination.BROWSE)
        assertTextNotInRow(text(SampleStringId.CONTENT_DETAIL_SECTION_DETAILS))
    }

    @Test
    fun opensSettingsFromMenuAndReturnsHome() = runSampleUiTest {
        assertTitle(SampleStringId.HOME_TITLE)
        openSettings()
        assertTitle(SageSettingsStringId.SETTINGS_TITLE)

        navigateBack()
        assertTitle(SampleStringId.HOME_TITLE)
        assertTabSelected(SampleDestination.HOME)
    }
}

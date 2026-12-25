package net.sigmabeta.sage.sample.uitest

import net.sigmabeta.sage.sample.models.DEFAULT_CONTENT_ID
import net.sigmabeta.sage.sample.nav.SampleDestination
import net.sigmabeta.sage.sample.strings.api.SampleStringId
import kotlin.test.Test

/** The Content detail screen itself, opened straight from an app link. */
class ContentDetailTest {
    @Test
    fun opensFromALinkAndBackReturnsToItsTabsRoot() = runSampleUiTest(
        deepLink = "sagesample://content-detail/${DEFAULT_CONTENT_ID.value}",
    ) {
        // The demo source loads the item off the Compose clock. The favorite button sits right
        // under the hero in every layout; the Details header may be below the fold on a phone, and
        // assertSectionHeader scrolls to it.
        waitForContent(SampleStringId.CONTENT_DETAIL_FAVORITE_ADD)
        assertTabSelected(SampleDestination.HOME)
        assertCtaDisplayed(text(SampleStringId.CONTENT_DETAIL_FAVORITE_ADD))
        assertSectionHeader(text(SampleStringId.CONTENT_DETAIL_SECTION_DETAILS))

        // A short content-detail link canonicalises to the Home tab, so the shell pushed it over
        // Home's root and Back pops it there rather than to Browse.
        navigateBack()
        assertTitle(SampleStringId.HOME_TITLE)
        assertTabSelected(SampleDestination.HOME)
        assertTextNotInRow(text(SampleStringId.CONTENT_DETAIL_SECTION_DETAILS))
    }
}

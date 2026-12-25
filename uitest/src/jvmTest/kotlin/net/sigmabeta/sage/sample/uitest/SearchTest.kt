package net.sigmabeta.sage.sample.uitest

import net.sigmabeta.sage.sample.nav.SampleDestination
import net.sigmabeta.sage.sample.strings.api.SampleStringId
import kotlin.test.Test

class SearchTest {
    @Test
    fun typingAQueryShowsResults() = runSampleUiTest(deepLink = "sagesample://search") {
        assertTitle(SampleStringId.SEARCH_TITLE)
        assertTabSelected(SampleDestination.SEARCH)
        assertDisplayed(text(SampleStringId.SEARCH_PROMPT))

        // The demo content is lorem ipsum, so a common word matches.
        typeSearch("lorem")
        waitForContent(SampleStringId.SEARCH_SECTION_LIST)
        assertSectionHeader(text(SampleStringId.SEARCH_SECTION_LIST))
        assertTextNotInRow(text(SampleStringId.SEARCH_PROMPT))
    }
}

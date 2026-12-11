package net.sigmabeta.sage.sample.uitest

import net.sigmabeta.sage.sample.nav.SampleDestination
import net.sigmabeta.sage.sample.strings.api.SampleStringId
import kotlin.test.Test

class TabsTest {
    @Test
    fun opensOnHome() = runSampleUiTest {
        assertTabSelected(SampleDestination.HOME)
        assertTitle(SampleStringId.HOME_TITLE)
    }

    @Test
    fun opensEachTab() = runSampleUiTest {
        openTab(SampleDestination.BROWSE)
        assertTabSelected(SampleDestination.BROWSE)
        assertTitle(SampleStringId.BROWSE_TITLE)

        openTab(SampleDestination.SEARCH)
        assertTabSelected(SampleDestination.SEARCH)
        assertTitle(SampleStringId.SEARCH_TITLE)

        openTab(SampleDestination.HOME)
        assertTabSelected(SampleDestination.HOME)
        assertTitle(SampleStringId.HOME_TITLE)
    }
}

package net.sigmabeta.sage.sample.contentdetail.screenshot

import net.sigmabeta.sage.appcomm.LCE
import org.junit.Assert.assertEquals
import org.junit.Test

class ContentDetailFixturesTest {
    @Test
    fun errorFixtureHasFixedStackTrace() {
        val error = (contentDetailErrorState().content as LCE.Error).error
        val expected = StackTraceElement("ScreenshotFixture", "error", "Fixture.kt", 1)
        assertEquals(listOf(expected), error.stackTrace.toList())
    }
}

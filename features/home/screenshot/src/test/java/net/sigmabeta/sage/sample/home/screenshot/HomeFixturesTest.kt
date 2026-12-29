package net.sigmabeta.sage.sample.home.screenshot

import net.sigmabeta.sage.appcomm.LCE
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeFixturesTest {
    @Test
    fun errorFixtureHasFixedStackTrace() {
        val error = (homeErrorState().sections.single().lce as LCE.Error).error
        val expected = StackTraceElement("ScreenshotFixture", "error", "Fixture.kt", 1)
        assertEquals(listOf(expected), error.stackTrace.toList())
    }
}

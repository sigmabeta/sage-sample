package net.sigmabeta.sage.sample.listitems.screenshot

import net.sigmabeta.sage.appcomm.LCE
import org.junit.Assert.assertEquals
import org.junit.Test

class ListItemsFixturesTest {
    @Test
    fun errorFixtureHasFixedStackTrace() {
        val error = (ListItemsFixtures.error as LCE.Error).error
        val expected = StackTraceElement("ScreenshotFixture", "error", "Fixture.kt", 1)
        assertEquals(listOf(expected), error.stackTrace.toList())
    }
}

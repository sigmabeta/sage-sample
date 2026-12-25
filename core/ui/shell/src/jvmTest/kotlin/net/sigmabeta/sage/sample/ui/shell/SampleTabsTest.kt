package net.sigmabeta.sage.sample.ui.shell

import net.sigmabeta.sage.sample.nav.SampleDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

/**
 * The app's destination-to-screen mapping: every destination has one screen, and each top-level
 * tab's root is a stable long-lived screen object so Voyager keeps its view model and saveable
 * state while the tab is off screen.
 */
class SampleTabsTest {
    @Test
    fun `every destination maps to a screen that keeps it`() {
        SampleDestination.entries.forEach { destination ->
            assertEquals(destination, screenFor(destination).destination)
        }
    }

    @Test
    fun `top-level roots are distinct stable instances`() {
        val roots = SampleDestination.topLevel.map(::screenFor)

        assertEquals(roots.size, roots.toSet().size)
        SampleDestination.topLevel.forEach { destination ->
            assertSame(screenFor(destination), screenFor(destination))
            assertSame(screenFor(destination), screenFor(destination, contentId = null))
        }
    }
}

package net.sigmabeta.sage.sample.ui.shell

import cafe.adriel.voyager.core.stack.StackEvent
import net.sigmabeta.sage.ui.composables.ScreenDirection
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Which way SAGE's push/pop transition runs for each Voyager stack event.
 *
 * Only a pop slides back toward the start edge; every other event (a push, a replace, the idle
 * state a navigator starts in) moves forward. The table names every [StackEvent], so a new one in a
 * future Voyager release fails here instead of silently animating as a push.
 */
class ScreenDirectionTest {
    @Test
    fun `only a pop runs the transition backwards`() {
        val expected = mapOf(
            StackEvent.Push to ScreenDirection.PUSH,
            StackEvent.Replace to ScreenDirection.PUSH,
            StackEvent.Idle to ScreenDirection.PUSH,
            StackEvent.Pop to ScreenDirection.POP,
        )

        assertEquals(
            "the table must name every StackEvent",
            StackEvent.entries.toSet(),
            expected.keys,
        )
        expected.forEach { (event, direction) ->
            assertEquals(event.name, direction, screenDirectionFor(event))
        }
    }
}

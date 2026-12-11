package net.sigmabeta.sage.sample.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/** Closed-set entries, their payloads and defaults. Parsing and persistence live in the manager test. */
class SettingsModelsTest {
    @Test
    fun `simulate delay keeps its millis`() {
        assertEquals(0L, SimulateDelay.NONE.millis)
        assertEquals(1_000L, SimulateDelay.ONE_SECOND.millis)
        assertEquals(2_000L, SimulateDelay.TWO_SECONDS.millis)
        assertEquals(5_000L, SimulateDelay.FIVE_SECONDS.millis)
    }

    @Test
    fun `animation scale keeps its multiplier`() {
        assertEquals(1f, AnimationScale.ONE_X.multiplier)
        assertEquals(2f, AnimationScale.TWO_X.multiplier)
        assertEquals(3f, AnimationScale.THREE_X.multiplier)
        assertEquals(5f, AnimationScale.FIVE_X.multiplier)
    }

    @Test
    fun `demo outcome selects exactly one datasource branch`() {
        assertEquals(
            "generated",
            DemoOutcome.CONTENT.select(
                content = { "generated" },
                empty = { "empty" },
                error = { "error" },
            ),
        )
        assertEquals(
            "empty",
            DemoOutcome.EMPTY.select(
                content = { "generated" },
                empty = { "empty" },
                error = { "error" },
            ),
        )
        assertEquals(
            "error",
            DemoOutcome.ERROR.select(
                content = { "generated" },
                empty = { "empty" },
                error = { "error" },
            ),
        )
    }

    @Test
    fun `the demo error outcome fails with one shared exception`() {
        val failure = assertThrows(IllegalStateException::class.java) {
            DemoOutcome.ERROR.select<Unit>(
                content = {},
                empty = {},
                error = { throw demoOutcomeFailure() },
            )
        }
        assertEquals("Demo outcome is ERROR", failure.message)
    }
}

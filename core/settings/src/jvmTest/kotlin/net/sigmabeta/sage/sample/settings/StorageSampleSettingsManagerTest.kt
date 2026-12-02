package net.sigmabeta.sage.sample.settings

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import net.sigmabeta.sage.testing.FakeStorage
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The Storage-backed manager's demo outcome: default when absent, and written/read across
 * manager instances through the same [Storage], which is what survives an app restart.
 */
class StorageSampleSettingsManagerTest {
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val storage = FakeStorage()

    @Test
    fun `demo outcome defaults to content when nothing is stored`() {
        assertEquals(DemoOutcome.CONTENT, manager().demoOutcome.value)
    }

    @Test
    fun `setting a demo outcome updates the observable value`() {
        val settings = manager()

        settings.setDemoOutcome(DemoOutcome.EMPTY)

        assertEquals(DemoOutcome.EMPTY, settings.demoOutcome.value)
    }

    @Test
    fun `demo outcome persists through storage for a new manager`() {
        manager().setDemoOutcome(DemoOutcome.ERROR)

        assertEquals(DemoOutcome.ERROR, manager().demoOutcome.value)
    }

    @Test
    fun `animation scale defaults to one time when nothing is stored`() {
        assertEquals(AnimationScale.ONE_X, manager().animationScale.value)
    }

    @Test
    fun `animation scale persists through storage for a new manager`() {
        manager().setAnimationScale(AnimationScale.FIVE_X)

        assertEquals(AnimationScale.FIVE_X, manager().animationScale.value)
    }

    private fun manager(): StorageSampleSettingsManager =
        StorageSampleSettingsManager(storage = storage, scope = scope)
}

package net.sigmabeta.sage.sample.settings

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import net.sigmabeta.sage.testing.FakeStorage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The app-default demo reset: clearing history and restoring the demo preferences must survive an
 * app restart, so each assertion re-reads the state through a new manager over the same storage.
 */
class DemoDataResetterTest {
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val storage = FakeStorage()

    @Test
    fun `reset clears persisted searches and restores the demo defaults`() = runBlocking {
        val history = historyManager()
        val settings = settingsManager()
        history.record("chrono")
        settings.setDemoOutcome(DemoOutcome.ERROR)
        settings.setHomeShowsSameContent(false)

        DefaultDemoDataResetter(
            searchHistoryManager = history,
            settingsManager = settings,
        ).reset()

        assertEquals(emptyList<String>(), historyManager().history.value)
        val reloaded = settingsManager()
        assertEquals(DemoOutcome.CONTENT, reloaded.demoOutcome.value)
        assertTrue(reloaded.homeShowsSameContent.value)
    }

    private fun historyManager() = StorageSearchHistoryManager(storage = storage, scope = scope)

    private fun settingsManager() = StorageSampleSettingsManager(storage = storage, scope = scope)
}

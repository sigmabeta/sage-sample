package net.sigmabeta.sage.sample.settings

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import net.sigmabeta.sage.testing.FakeStorage
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The Storage-backed recent-search list: writes go through one Storage key, so a manager built
 * after an app restart reads the same entries back.
 */
class StorageSearchHistoryManagerTest {
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val storage = FakeStorage()

    @Test
    fun `a recorded query is readable by a new manager over the same storage`() {
        manager().record("chrono")

        assertEquals(listOf("chrono"), manager().history.value)
    }

    @Test
    fun `recording an existing query moves it to the front without duplicating`() {
        val history = manager()
        history.record("chrono")
        history.record("ff7")
        history.record("chrono")

        assertEquals(listOf("chrono", "ff7"), history.history.value)
        assertEquals(listOf("chrono", "ff7"), manager().history.value)
    }

    @Test
    fun `recording keeps only the newest entries`() {
        val history = manager()
        repeat(SEARCH_HISTORY_MAX_ENTRIES + 5) { index ->
            history.record("query-$index")
        }

        val entries = history.history.value
        assertEquals(SEARCH_HISTORY_MAX_ENTRIES, entries.size)
        assertEquals("query-${SEARCH_HISTORY_MAX_ENTRIES + 4}", entries.first())
        assertEquals("query-5", entries.last())
    }

    @Test
    fun `removing an entry updates the observable list and the stored value`() {
        val history = manager()
        history.record("chrono")
        history.record("ff7")

        history.remove("chrono")

        assertEquals(listOf("ff7"), history.history.value)
        assertEquals(listOf("ff7"), manager().history.value)
    }

    @Test
    fun `clearing drops every entry from the observable list and storage`() {
        val history = manager()
        history.record("chrono")
        history.record("ff7")

        history.clear()

        assertEquals(emptyList<String>(), history.history.value)
        assertEquals(emptyList<String>(), manager().history.value)
    }

    @Test
    fun `blank queries are ignored`() {
        val history = manager()
        history.record("   ")
        history.record("")

        assertEquals(emptyList<String>(), history.history.value)
        assertEquals(emptyList<String>(), manager().history.value)
    }

    @Test
    fun `a query is trimmed before it is recorded`() {
        val history = manager()

        history.record("  chrono  ")

        assertEquals(listOf("chrono"), history.history.value)
    }

    @Test
    fun `malformed stored entries are ignored and duplicates collapse`() {
        storage.saveString(SEARCH_HISTORY_STORAGE_KEY, "  \n chrono \n\nchrono\nff7\n")

        assertEquals(listOf("chrono", "ff7"), manager().history.value)
    }

    @Test
    fun `multi-line and backslash queries round-trip through storage`() {
        val history = manager()

        history.record("a\nb")
        history.record("c\\d")

        assertEquals(listOf("c\\d", "a\nb"), history.history.value)
        assertEquals(listOf("c\\d", "a\nb"), manager().history.value)
    }

    private fun manager(): StorageSearchHistoryManager =
        StorageSearchHistoryManager(storage = storage, scope = scope)
}

package net.sigmabeta.sage.sample.feature.search
import net.sigmabeta.sage.testing.FakeAnalytics
import net.sigmabeta.sage.testing.FakeStringProvider
import net.sigmabeta.sage.testing.FakeTelemetry
import net.sigmabeta.sage.testing.setUpMainDispatcher
import net.sigmabeta.sage.testing.single
import net.sigmabeta.sage.testing.tearDownMainDispatcher
import net.sigmabeta.sage.sample.models.ContentId
import net.sigmabeta.sage.sample.repository.SEARCH_LIST_OPERATION_NAME
import net.sigmabeta.sage.sample.repository.SearchResultKind
import net.sigmabeta.sage.sample.repository.demo.DemoContent
import net.sigmabeta.sage.sample.models.SearchResult

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import net.sigmabeta.sage.appcomm.LCE
import net.sigmabeta.sage.appcomm.SageAction
import net.sigmabeta.sage.appcomm.SageEvent
import net.sigmabeta.sage.components.EmptyStateListModel
import net.sigmabeta.sage.components.ErrorStateListModel
import net.sigmabeta.sage.components.GridImageListModel
import net.sigmabeta.sage.components.ImageNameCaptionListModel
import net.sigmabeta.sage.components.ListModel
import net.sigmabeta.sage.components.LoadingItemListModel
import net.sigmabeta.sage.components.SearchHistoryListModel
import net.sigmabeta.sage.coroutines.SageDispatchers
import net.sigmabeta.sage.sample.settings.SampleDelayManager
import net.sigmabeta.sage.sample.telemetry.SampleTelemetryScreen
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * The view model owns the search timing: queries shorter than the minimum never
 * run, and a settled query runs two repository calls once after the debounce. The repository
 * records submissions per query, so these tests assert on what actually reached it rather than
 * on internal timing machinery.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {
    private lateinit var dispatcher: TestDispatcher
    private lateinit var repository: FakeSearchRepository
    private lateinit var historyManager: FakeSearchHistoryManager
    private val telemetry = FakeTelemetry()

    @Before
    fun setUp() {
        dispatcher = StandardTestDispatcher()
        setUpMainDispatcher(dispatcher)
        repository = FakeSearchRepository()
        historyManager = FakeSearchHistoryManager()
    }

    @After
    fun tearDown() {
        tearDownMainDispatcher()
    }

    @Test
    fun `queries below the minimum length never reach either repository query`() =
        runTest(dispatcher) {
            val viewModel = createViewModel()
            val state = viewModel.uiStateActual
            advanceUntilIdle()

            viewModel.sendAction(SageAction.SearchQueryEntered("ab"))
            advanceUntilIdle()

            assertTrue(repository.listQueries.isEmpty())
            assertTrue(repository.gridQueries.isEmpty())
            assertTrue(state.value.listItems.any { it is EmptyStateListModel })
        }

    @Test
    fun `a settled query runs one list and one grid query after the debounce`() =
        runTest(dispatcher) {
            val viewModel = createViewModel()
            val state = viewModel.uiStateActual
            advanceUntilIdle()

            viewModel.sendAction(SageAction.SearchQueryEntered("abc"))
            advanceTimeBy(SEARCH_DEBOUNCE_MILLIS - 1)
            assertTrue(repository.listQueries.isEmpty())
            assertTrue(repository.gridQueries.isEmpty())

            advanceUntilIdle()

            assertEquals(listOf("abc"), repository.listQueries)
            assertEquals(listOf("abc"), repository.gridQueries)

            val listRows = state.value.listItems.filterIsInstance<ImageNameCaptionListModel>()
            assertEquals(
                DemoContent.searchResults("abc", SearchResultKind.LIST).map { it.name },
                listRows.map { it.name },
            )

            val gridRows = state.value.listItems.filterIsInstance<GridImageListModel>()
            assertEquals(
                DemoContent.searchResults("abc", SearchResultKind.GRID).map { it.name },
                gridRows.map { it.name },
            )
        }

    @Test
    fun `results stay shown while the next query is still being typed`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        val state = viewModel.uiStateActual
        val query = viewModel.query
        advanceUntilIdle()

        viewModel.sendAction(SageAction.SearchQueryEntered("abc"))
        advanceUntilIdle()
        val settledListNames = state.value.listItems.listNames()
        val settledGridNames = state.value.listItems.gridNames()
        assertEquals(DemoContent.searchResults("abc", SearchResultKind.LIST).map { it.name }, settledListNames)
        assertEquals(DemoContent.searchResults("abc", SearchResultKind.GRID).map { it.name }, settledGridNames)

        viewModel.sendAction(SageAction.SearchQueryEntered("abcd"))
        advanceTimeBy(SEARCH_DEBOUNCE_MILLIS - 1)

        assertEquals("abcd", query.value)
        assertEquals(listOf("abc"), repository.listQueries)
        assertEquals(settledListNames, state.value.listItems.listNames())
        assertEquals(settledGridNames, state.value.listItems.gridNames())
        assertTrue(state.value.listItems.none { it is LoadingItemListModel })
    }

    @Test
    fun `a short non-blank query neither submits nor replaces valid results`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        val state = viewModel.uiStateActual
        val query = viewModel.query
        advanceUntilIdle()

        viewModel.sendAction(SageAction.SearchQueryEntered("abc"))
        advanceUntilIdle()
        val settledListNames = state.value.listItems.listNames()
        val settledGridNames = state.value.listItems.gridNames()

        viewModel.sendAction(SageAction.SearchQueryEntered("ab"))
        advanceUntilIdle()

        assertEquals("ab", query.value)
        assertEquals(listOf("abc"), repository.listQueries)
        assertEquals(listOf("abc"), repository.gridQueries)
        assertEquals(settledListNames, state.value.listItems.listNames())
        assertEquals(settledGridNames, state.value.listItems.gridNames())
    }

    @Test
    fun `clearing the field by deleting the text returns to the prompt immediately`() =
        runTest(dispatcher) {
            val viewModel = createViewModel()
            val state = viewModel.uiStateActual
            val query = viewModel.query
            advanceUntilIdle()

            viewModel.sendAction(SageAction.SearchQueryEntered("abc"))
            advanceUntilIdle()
            assertTrue(state.value.listItems.any { it is ImageNameCaptionListModel })

            viewModel.sendAction(SageAction.SearchQueryEntered(""))
            advanceUntilIdle()

            assertEquals("", query.value)
            val prompt = state.value.listItems.filterIsInstance<EmptyStateListModel>().single()
            assertEquals("str-SEARCH_PROMPT", prompt.explanation)
            assertTrue(
                state.value.listItems.none {
                    it is ImageNameCaptionListModel ||
                        it is GridImageListModel ||
                        it is LoadingItemListModel
                },
            )
            assertEquals(listOf("abc"), repository.listQueries)
            assertEquals(listOf("abc"), repository.gridQueries)
        }

    @Test
    fun `a whitespace-only query also returns to the prompt`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        val state = viewModel.uiStateActual
        advanceUntilIdle()

        viewModel.sendAction(SageAction.SearchQueryEntered("abc"))
        advanceUntilIdle()
        viewModel.sendAction(SageAction.SearchQueryEntered("   "))
        advanceUntilIdle()

        assertTrue(state.value.listItems.any { it is EmptyStateListModel })
        assertTrue(state.value.listItems.none { it is ImageNameCaptionListModel })
    }

    @Test
    fun `a superseded search is cancelled and cannot publish stale results`() =
        runTest(dispatcher) {
            val cancelled = mutableListOf<String>()
            val stale = SearchResult(id = 1L, name = "Stale Result", caption = "Old Query")
            repository = FakeSearchRepository(
                listFlow = { submitted ->
                    if (submitted == "abc") {
                        flow {
                            try {
                                delay(STALE_RESULT_DELAY_MILLIS)
                                emit(LCE.Content(listOf(stale)))
                            } finally {
                                cancelled += submitted
                            }
                        }
                    } else {
                        flow { emit(LCE.Content(DemoContent.searchResults(submitted, SearchResultKind.LIST))) }
                    }
                },
                gridFlow = { submitted ->
                    if (submitted == "abc") {
                        flow {
                            try {
                                delay(STALE_RESULT_DELAY_MILLIS)
                                emit(LCE.Content(DemoContent.searchResults(submitted, SearchResultKind.GRID)))
                            } finally {
                                cancelled += "grid:$submitted"
                            }
                        }
                    } else {
                        flow { emit(LCE.Content(DemoContent.searchResults(submitted, SearchResultKind.GRID))) }
                    }
                },
            )
            val viewModel = createViewModel()
            val state = viewModel.uiStateActual
            advanceUntilIdle()

            viewModel.sendAction(SageAction.SearchQueryEntered("abc"))
            advanceTimeBy(SEARCH_DEBOUNCE_MILLIS + 1)
            runCurrent()
            // "abc" is still in flight when the user settles a new query.
            viewModel.sendAction(SageAction.SearchQueryEntered("abcd"))
            advanceUntilIdle()

            assertTrue("the superseded list search should be cancelled", "abc" in cancelled)
            assertTrue("the superseded grid search should be cancelled", "grid:abc" in cancelled)
            assertEquals(listOf("abc", "abcd"), repository.listQueries)
            assertEquals(listOf("abc", "abcd"), repository.gridQueries)
            assertEquals(
                DemoContent.searchResults("abcd", SearchResultKind.LIST).map { it.name },
                state.value.listItems.listNames(),
            )
            assertTrue(state.value.listItems.listNames().none { it == stale.name })
        }

    @Test
    fun `one section can still be loading while the other shows results`() = runTest(dispatcher) {
        repository = FakeSearchRepository(
            listFlow = { submitted ->
                flow {
                    delay(LIST_RESULT_DELAY_MILLIS)
                    emit(LCE.Content(DemoContent.searchResults(submitted, SearchResultKind.LIST)))
                }
            },
            gridFlow = { submitted ->
                flow { emit(LCE.Content(DemoContent.searchResults(submitted, SearchResultKind.GRID))) }
            },
        )
        val viewModel = createViewModel()
        val state = viewModel.uiStateActual
        advanceUntilIdle()

        viewModel.sendAction(SageAction.SearchQueryEntered("abc"))
        advanceTimeBy(SEARCH_DEBOUNCE_MILLIS + 1)
        runCurrent()

        assertTrue(state.value.listItems.any { it is GridImageListModel })
        val loadingRows = state.value.listItems.filterIsInstance<LoadingItemListModel>()
        assertTrue(loadingRows.isNotEmpty())
        assertTrue(loadingRows.all { it.loadOperationName == SEARCH_LIST_OPERATION_NAME })
        assertTrue(state.value.listItems.none { it is ImageNameCaptionListModel })

        advanceUntilIdle()
        assertEquals(
            DemoContent.searchResults("abc", SearchResultKind.LIST).map { it.name },
            state.value.listItems.listNames(),
        )
        assertTrue(state.value.listItems.none { it is LoadingItemListModel })
    }

    @Test
    fun `a settled query is trimmed before it reaches the repositories`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        val query = viewModel.query
        advanceUntilIdle()

        viewModel.sendAction(SageAction.SearchQueryEntered("  abc  "))
        advanceUntilIdle()

        assertEquals("  abc  ", query.value)
        assertEquals(listOf("abc"), repository.listQueries)
        assertEquals(listOf("abc"), repository.gridQueries)
    }

    @Test
    fun `rapid typing only submits the settled query to both repositories`() =
        runTest(dispatcher) {
            val viewModel = createViewModel()
            viewModel.uiStateActual
            advanceUntilIdle()

            viewModel.sendAction(SageAction.SearchQueryEntered("abc"))
            advanceTimeBy(100)
            viewModel.sendAction(SageAction.SearchQueryEntered("abcd"))
            advanceTimeBy(100)
            viewModel.sendAction(SageAction.SearchQueryEntered("abcde"))
            advanceUntilIdle()

            assertEquals(listOf("abcde"), repository.listQueries)
            assertEquals(listOf("abcde"), repository.gridQueries)
        }

    @Test
    fun `clearing resets the query and both result sections`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        val state = viewModel.uiStateActual
        val query = viewModel.query
        advanceUntilIdle()

        viewModel.sendAction(SageAction.SearchQueryEntered("abc"))
        advanceUntilIdle()
        assertTrue(state.value.listItems.any { it is ImageNameCaptionListModel })
        assertTrue(state.value.listItems.any { it is GridImageListModel })

        viewModel.sendAction(SageAction.SearchClearClicked)
        advanceUntilIdle()

        assertEquals("", query.value)
        assertTrue(state.value.listItems.any { it is EmptyStateListModel })
        assertEquals(listOf("abc"), repository.listQueries)
        assertEquals(listOf("abc"), repository.gridQueries)
    }

    @Test
    fun `an error from one query keeps the other section visible`() = runTest(dispatcher) {
        repository = FakeSearchRepository(
            listResponse = {
                LCE.Error(SEARCH_LIST_OPERATION_NAME, IllegalStateException("boom"))
            },
            gridResponse = {
                LCE.Content(DemoContent.searchResults(it, SearchResultKind.GRID))
            },
        )
        val viewModel = createViewModel()
        val state = viewModel.uiStateActual
        advanceUntilIdle()

        viewModel.sendAction(SageAction.SearchQueryEntered("abc"))
        advanceUntilIdle()

        val error = state.value.listItems
            .filterIsInstance<ErrorStateListModel>()
            .single()
        assertEquals(SEARCH_LIST_OPERATION_NAME, error.failedOperationName)
        assertEquals("boom", error.error.message)
        assertTrue(state.value.listItems.any { it is GridImageListModel })
    }

    @Test
    fun `clicking a result opens the detail for its content id`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        val events = mutableListOf<SageEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiEvents.collect { event -> events += event }
        }

        viewModel.sendAction(
            SearchAction.ResultClicked(
                contentId = ContentId("search:list:123456:7"),
            ),
        )
        advanceUntilIdle()

        val navigation = events.filterIsInstance<SageEvent.NavigateTo>().single()
        assertEquals("content-detail/search:list:123456:7", navigation.destination)
        assertEquals("SearchViewModel", navigation.source)
        assertTrue(events.none { it is SageEvent.ShowSnackbar })
    }

    @Test
    fun `history from the manager appears in the rendered state`() = runTest(dispatcher) {
        historyManager = FakeSearchHistoryManager(listOf("chrono", "ff7"))
        val viewModel = createViewModel()
        val state = viewModel.uiStateActual
        advanceUntilIdle()

        assertEquals(
            listOf("chrono", "ff7"),
            state.value.listItems.filterIsInstance<SearchHistoryListModel>().map { it.name },
        )
    }

    @Test
    fun `clicking a history row refills the field and submits after the debounce`() =
        runTest(dispatcher) {
            val viewModel = createViewModel()
            val query = viewModel.query
            advanceUntilIdle()

            viewModel.sendAction(SearchAction.HistoryClicked("ff7"))
            runCurrent()

            assertEquals("ff7", query.value)
            assertTrue(repository.listQueries.isEmpty())

            advanceTimeBy(SEARCH_DEBOUNCE_MILLIS + 1)
            runCurrent()

            assertEquals(listOf("ff7"), repository.listQueries)
            assertEquals(listOf("ff7"), repository.gridQueries)
        }

    @Test
    fun `removing a history row updates the manager and the rendered list`() =
        runTest(dispatcher) {
            historyManager = FakeSearchHistoryManager(listOf("chrono", "ff7"))
            val viewModel = createViewModel()
            val state = viewModel.uiStateActual
            advanceUntilIdle()

            viewModel.sendAction(SearchAction.HistoryRemoved("chrono"))
            advanceUntilIdle()

            assertEquals(listOf("chrono"), historyManager.removed)
            assertEquals(
                listOf("ff7"),
                state.value.listItems.filterIsInstance<SearchHistoryListModel>().map { it.name },
            )
        }

    @Test
    fun `clearing the field preserves the rendered history`() = runTest(dispatcher) {
        historyManager = FakeSearchHistoryManager(listOf("chrono"))
        val viewModel = createViewModel()
        val state = viewModel.uiStateActual
        advanceUntilIdle()

        viewModel.sendAction(SageAction.SearchQueryEntered("abc"))
        advanceTimeBy(SEARCH_DEBOUNCE_MILLIS + 1)
        runCurrent()
        viewModel.sendAction(SageAction.SearchClearClicked)
        advanceUntilIdle()

        assertEquals(
            listOf("chrono"),
            state.value.listItems.filterIsInstance<SearchHistoryListModel>().map { it.name },
        )
    }

    @Test
    fun `a settled query with results is recorded once after the linger window`() =
        runTest(dispatcher) {
            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.sendAction(SageAction.SearchQueryEntered("abc"))
            advanceTimeBy(SEARCH_DEBOUNCE_MILLIS + 1)
            runCurrent()

            assertTrue("history must wait for the linger window", historyManager.recorded.isEmpty())

            advanceTimeBy(SEARCH_HISTORY_RECORD_DELAY_MILLIS + 1)
            runCurrent()
            assertEquals(listOf("abc"), historyManager.recorded)

            advanceTimeBy(SEARCH_HISTORY_RECORD_DELAY_MILLIS * 2)
            runCurrent()
            assertEquals("the record must happen exactly once", listOf("abc"), historyManager.recorded)
        }

    @Test
    fun `undoing an edit inside the debounce keeps the pending record`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.sendAction(SageAction.SearchQueryEntered("abc"))
        advanceTimeBy(SEARCH_DEBOUNCE_MILLIS + 1)
        runCurrent()
        advanceTimeBy(1_500)

        // Type one more character and take it back before the debounce fires.
        viewModel.sendAction(SageAction.SearchQueryEntered("abcd"))
        advanceTimeBy(SEARCH_DEBOUNCE_MILLIS / 2)
        viewModel.sendAction(SageAction.SearchQueryEntered("abc"))
        advanceUntilIdle()

        assertEquals(listOf("abc"), historyManager.recorded)
        assertEquals("the undone edit must not search again", listOf("abc"), repository.listQueries)
    }

    @Test
    fun `a settled query with no results is not recorded`() = runTest(dispatcher) {
        repository = FakeSearchRepository(
            listResponse = { LCE.Content(emptyList()) },
            gridResponse = { LCE.Content(emptyList()) },
        )
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.sendAction(SageAction.SearchQueryEntered("nothing-matches"))
        advanceUntilIdle()

        assertTrue(historyManager.recorded.isEmpty())
    }

    @Test
    fun `a new settled query cancels the pending record for the previous query`() =
        runTest(dispatcher) {
            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.sendAction(SageAction.SearchQueryEntered("abc"))
            advanceTimeBy(SEARCH_DEBOUNCE_MILLIS + 1)
            runCurrent()
            advanceTimeBy(1_500)

            viewModel.sendAction(SageAction.SearchQueryEntered("abcd"))
            advanceTimeBy(SEARCH_DEBOUNCE_MILLIS + 1)
            runCurrent()
            advanceTimeBy(SEARCH_HISTORY_RECORD_DELAY_MILLIS + 1)
            runCurrent()

            assertEquals(listOf("abcd"), historyManager.recorded)
        }

    @Test
    fun `a query slowed past the linger window records once its results arrive`() =
        runTest(dispatcher) {
            val viewModel = createViewModel(delayMillis = 5_000L)
            advanceUntilIdle()

            viewModel.sendAction(SageAction.SearchQueryEntered("abc"))
            advanceTimeBy(SEARCH_DEBOUNCE_MILLIS + 1)
            runCurrent()

            // The linger window has elapsed, but the simulated 5 s load is still in flight.
            advanceTimeBy(SEARCH_HISTORY_RECORD_DELAY_MILLIS + 1)
            runCurrent()
            assertTrue(
                "history must wait for the submitted query's results",
                historyManager.recorded.isEmpty(),
            )

            advanceUntilIdle()
            assertEquals(listOf("abc"), historyManager.recorded)
        }

    @Test
    fun `a query slowed past the linger window with no results is not recorded`() =
        runTest(dispatcher) {
            repository = FakeSearchRepository(
                listResponse = { LCE.Content(emptyList()) },
                gridResponse = { LCE.Content(emptyList()) },
            )
            val viewModel = createViewModel(delayMillis = 5_000L)
            advanceUntilIdle()

            viewModel.sendAction(SageAction.SearchQueryEntered("nothing-matches"))
            advanceUntilIdle()

            assertTrue(historyManager.recorded.isEmpty())
        }

    @Test
    fun `clearing the field cancels the pending record`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.sendAction(SageAction.SearchQueryEntered("abc"))
        advanceTimeBy(SEARCH_DEBOUNCE_MILLIS + 1)
        runCurrent()
        advanceTimeBy(1_500)

        viewModel.sendAction(SageAction.SearchClearClicked)
        advanceTimeBy(SEARCH_HISTORY_RECORD_DELAY_MILLIS * 2)
        runCurrent()

        assertTrue(historyManager.recorded.isEmpty())
    }

    @Test
    fun `a settled search is recorded once, as its number of results`() = runTest(dispatcher) {
        val viewModel = createViewModel()

        viewModel.sendAction(SageAction.SearchQueryEntered("abc"))
        advanceUntilIdle()
        // Typing on without settling on another query re-emits the same submission.
        viewModel.sendAction(SageAction.SearchQueryEntered("abcd"))
        viewModel.sendAction(SageAction.SearchQueryEntered("abc"))
        advanceUntilIdle()

        val state = viewModel.state.value
        val shown = listOf(state.listResults, state.gridResults).sumOf { (it as LCE.Content).data.size }
        assertEquals(listOf(FakeTelemetry.Call.Search(shown, SampleTelemetryScreen.Search)), telemetry.calls)
    }

    private fun List<ListModel>.listNames(): List<String> =
        filterIsInstance<ImageNameCaptionListModel>().map { it.name }

    private fun List<ListModel>.gridNames(): List<String> =
        filterIsInstance<GridImageListModel>().map { it.name }

    private fun createViewModel(delayMillis: Long = 0L) = SearchViewModel(
        stringProvider = FakeStringProvider.prefixed("str-"),
        analytics = FakeAnalytics(),
        dispatchers = SageDispatchers.single(dispatcher),
        delayManager = object : SampleDelayManager {
            override fun delayMillis() = delayMillis
        },
        repository = repository,
        historyManager = historyManager,
        telemetry = telemetry,
    )

    private companion object {
        const val STALE_RESULT_DELAY_MILLIS = 1_000L
        const val LIST_RESULT_DELAY_MILLIS = 1_000L
    }
}

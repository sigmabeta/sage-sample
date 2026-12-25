package net.sigmabeta.sage.sample.feature.search
import net.sigmabeta.sage.sample.models.contentDetailRoute

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import net.sigmabeta.sage.analytics.Analytics
import net.sigmabeta.sage.analytics.AnalyticsScreen
import net.sigmabeta.sage.appcomm.LCE
import net.sigmabeta.sage.appcomm.SageAction
import net.sigmabeta.sage.appcomm.SageEvent
import net.sigmabeta.sage.coroutines.SageDispatchers
import net.sigmabeta.sage.di.AppScope
import net.sigmabeta.sage.sample.settings.SampleDelayManager
import net.sigmabeta.sage.search.SearchPipeline
import net.sigmabeta.sage.search.SearchTimings
import net.sigmabeta.sage.search.allSettled
import net.sigmabeta.sage.search.anyHasContent
import net.sigmabeta.sage.sample.models.SearchResult
import net.sigmabeta.sage.sample.settings.SearchHistoryManager
import net.sigmabeta.sage.sample.viewmodel.SampleListViewModel
import net.sigmabeta.sage.telemetry.Telemetry
import net.sigmabeta.sage.ui.StringProvider
import net.sigmabeta.sage.sample.repository.MIN_SEARCH_QUERY_LENGTH
import net.sigmabeta.sage.sample.repository.SEARCH_GRID_OPERATION_NAME
import net.sigmabeta.sage.sample.repository.SEARCH_LIST_OPERATION_NAME
import net.sigmabeta.sage.sample.repository.SearchRepository

/** How long a settled query must stay current before it is worth remembering. */
internal const val SEARCH_HISTORY_RECORD_DELAY_MILLIS = 3_000L

/**
 * Search's view model.
 *
 * Query entry uses SAGE's shared [SageAction.SearchQueryEntered] / [SageAction.SearchClearClicked]
 * actions and feeds SAGE's [SearchPipeline], which owns the timing: it waits
 * [SEARCH_DEBOUNCE_MILLIS], submits a settled query of at least [MIN_SEARCH_QUERY_LENGTH]
 * characters, cancels the superseded search, and records a query in the history only once it has
 * lingered [SEARCH_HISTORY_RECORD_DELAY_MILLIS] *and* its two sections have settled with content.
 * Typing never touches the rendered results, so what is on screen stays until the next query
 * settles or the field is cleared.
 *
 * A search runs *two* repository queries, one for the row-shaped results and one for the grid
 * images; [SearchResults] carries both sections of a submission, so one can fail or still be
 * loading while the other shows content.
 *
 * [query] is the pipeline's text, which the search screen shows in its field. Selecting a history
 * row and clearing the field both go through the pipeline, so the field follows without a
 * separate channel. Recent searches come from [SearchHistoryManager]; clearing the field keeps
 * the history rendered.
 *
 * Each settled search is counted in Telemetry by [SearchTelemetryReporter], without its query.
 */
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
@ViewModelKey
@Inject
class SearchViewModel(
    override val stringProvider: StringProvider,
    override val analytics: Analytics,
    override val dispatchers: SageDispatchers,
    override val delayManager: SampleDelayManager,
    private val repository: SearchRepository,
    private val historyManager: SearchHistoryManager,
    telemetry: Telemetry,
) : SampleListViewModel<SearchState>() {
    override val screenIdentifier = AnalyticsScreen.SEARCH

    private val pipeline = SearchPipeline<SearchResults>(
        scope = viewModelScope,
        search = ::search,
        failure = { _, cause ->
            SearchResults(
                list = LCE.Error(SEARCH_LIST_OPERATION_NAME, cause),
                grid = LCE.Error(SEARCH_GRID_OPERATION_NAME, cause),
            )
        },
        isSettled = { allSettled(it.list, it.grid) },
        hasContent = { anyHasContent(it.list, it.grid) },
        record = { query -> historyManager.record(query) },
        timings = SearchTimings(
            minQueryLength = MIN_SEARCH_QUERY_LENGTH,
            debounceMillis = SEARCH_DEBOUNCE_MILLIS,
            historyRecordDelayMillis = SEARCH_HISTORY_RECORD_DELAY_MILLIS,
        ),
    )

    private val searchTelemetry = SearchTelemetryReporter(telemetry)

    /** The text of the search field, as the pipeline last received it. */
    val query: StateFlow<String> get() = pipeline.query

    override fun initialState(): SearchState = SearchState()

    init {
        sendAction(SageAction.InitNoArgs)
        observeHistory()
        observePipeline()
    }

    override fun handleAction(action: SageAction) {
        when (action) {
            is SageAction.SearchQueryEntered -> pipeline.setQuery(action.query)

            SageAction.SearchClearClicked -> pipeline.setQuery("")

            is SearchAction.HistoryClicked -> pipeline.setQuery(action.query)

            is SearchAction.HistoryRemoved -> historyManager.remove(action.query)

            is SearchAction.ResultClicked -> emitEvent(
                SageEvent.NavigateTo(
                    destination = contentDetailRoute(action.contentId, action.artwork),
                    source = "SearchViewModel",
                ),
            )

            else -> Unit
        }
    }

    /**
     * Runs both repository reads for [query], each section on its own and starting as loading, off
     * the main thread and after the Settings simulate-delay when one is set.
     */
    private fun search(query: String): Flow<SearchResults> {
        val shouldDelay = delayManager.shouldDelay()
        val delayMillis = if (shouldDelay) loadDelayMillis else 0L

        return combine(
            repository.searchList(query).onStart { emit(LCE.Loading(SEARCH_LIST_OPERATION_NAME)) },
            repository.searchGrid(query).onStart { emit(LCE.Loading(SEARCH_GRID_OPERATION_NAME)) },
            ::SearchResults,
        )
            .onStart { delay(delayMillis) }
            .flowOn(dispatchers.disk)
    }

    /** Mirrors the pipeline's text and current submission into the rendered state. */
    private fun observePipeline() {
        combine(pipeline.query, pipeline.submission) { text, submission -> text to submission }
            .onEach { (text, submission) ->
                updateState {
                    if (submission == null) {
                        // No search: the resting prompt, with the history kept.
                        SearchState(query = text, history = it.history)
                    } else {
                        val results = submission.results
                        it.copy(
                            query = text,
                            submittedQuery = submission.query,
                            listResults = results?.list ?: LCE.Loading(SEARCH_LIST_OPERATION_NAME),
                            gridResults = results?.grid ?: LCE.Loading(SEARCH_GRID_OPERATION_NAME),
                        )
                    }
                }
                searchTelemetry.onSubmission(submission)
            }
            .launchIn(viewModelScope)
    }

    /** Mirrors the persisted recent searches into the rendered state. */
    private fun observeHistory() {
        historyManager.history
            .onEach { entries -> updateState { it.copy(history = entries) } }
            .launchIn(viewModelScope)
    }
}

/** The two sections of one submitted query. */
internal data class SearchResults(
    val list: LCE<List<SearchResult>>,
    val grid: LCE<List<SearchResult>>,
)

# `:features:search`

Debounced search with two independent result sets (list rows and grid images) and a persisted
recent-search history. The screen is SAGE's `SearchScreen`; this module owns the query state and the results.

```kotlin
plugins {
    alias(libs.plugins.sage.kmp)
    alias(libs.plugins.sage.kmp.js)
    alias(libs.plugins.metro)
}
```

## Query lifecycle

`SearchViewModel : SampleListViewModel<SearchState>`:

The timing is SAGE's `SearchPipeline` (`:common:search`), configured with the sample's constants.

1. Typing sends SAGE's `SageAction.SearchQueryEntered` to the pipeline's `setQuery`. `SearchState.query`
   follows the pipeline's text; the previous results stay on screen while the next query is edited.
2. The pipeline trims and waits `SEARCH_DEBOUNCE_MILLIS = 300`.
3. A settled query of at least `MIN_SEARCH_QUERY_LENGTH` characters becomes `submittedQuery` and runs
   **two** repository calls, combined into one `SearchResults(list, grid)`:
   - `searchList` → `ImageNameCaptionListModel` rows (`search.list`)
   - `searchGrid` → `GridImageListModel` cells (`search.grid`)
4. The pipeline cancels the previous search first and drops results of a query that is no longer
   current, so a superseded search can neither waste work nor overwrite newer rows. The search runs
   on the disk dispatcher after the Settings simulate-delay.
5. `SearchTelemetryReporter` records one `search_performed` per submission once both sections have settled, with the number
   of results and never the query.
6. A blank query returns to the resting prompt immediately, without the debounce.

## Result generation

`DemoSearchRepository` seeds from the trimmed, lowercased query plus a `LIST`/`GRID` kind
(`searchSeedFor`). Each kind picks its own random count from 1–20, so the same query always
reproduces the same rows and `generated://` art while the two sections have independent sizes. The
repository reads `DemoOutcome` per call and maps `EMPTY`/`ERROR` onto both sections. Result taps
route through `content-detail/search:<kind>:<seed>:<id>`.

## State and resting screen

`SearchState`:

- `query` — the field text, mirrored from the pipeline
- `submittedQuery` — what is rendered
- `listResults` / `gridResults` — independent `LCE` slots, each with its own header, loading and
  error rows, so one can fail while the other shows content
- `history` — persisted recent searches

With no submitted query it renders recent searches (`SearchHistoryListModel`), plus the resting
prompt (`SEARCH_PROMPT`) while history has fewer than 5 rows. If both result sections are empty it
renders one `SEARCH_NO_RESULTS` state.

## Recent searches

`SearchHistoryManager` (`:core:settings`) is app-scoped and persisted. Search:

- mirrors `history` into state;
- records a query only after it has been settled for `SEARCH_HISTORY_RECORD_DELAY_MILLIS = 3_000`
  **and** both result sections are terminal **and** at least one has content (the pipeline's gate);
- cancels the pending record when a newer query settles or the field is cleared; typing an edit and
  undoing it inside the debounce keeps the record;
- `HistoryClicked` refills the field through the pipeline (the normal debounce submits it);
  `HistoryRemoved` deletes one entry.

`SearchViewModel.query` is the pipeline's text; the search screen passes it to SAGE's `SearchField`,
which keeps typed text and the cursor while that value catches up. There is no separate refill channel.

## String IDs

`SampleStringId` holds the title, hint, back/clear accessibility labels, prompt, no-results
template, and the two section headers. `SEARCH_NO_RESULTS` takes one argument (the query).

## Dependencies

| Dependency | Why |
|---|---|
| `:core:viewmodel` (`api`) | Base class |
| `:core:repository:api` (`api`) | Repository seams, constants and wire contract |
| `:core:settings` (`api`) | `SearchHistoryManager` |
| `:core:telemetry` (`api`) | `search_performed` |
| `:core:models:api` | `SearchResult` + the route codec |
| `:core:strings:api` | `SampleStringId` vocabulary |
| `:common:images-coil` (SAGE) | `generated://` URLs |
| `metrox-viewmodel` (`api`) | `@ViewModelKey` |
| SAGE `search` | `SearchPipeline` |
| SAGE `list`, `appcomm`, `analytics`, `logging`, `ui.components`, `ui.strings` | State/models, actions, analytics, `StringProvider` |

## Tests

`SearchResultGeneratorTest` (seeding, count bounds, kind independence),
`DemoSearchRepositoryTest` (determinism, outcomes), `SearchResultGeneratorTest` (shared seed and bounds), `SearchStateTest` (resting/history/sections/
no-results), `SearchTelemetryReporterTest` (what counts as one search), `SearchViewModelTest` (debounce, min length, cancellation, two calls, history gates, undone edits).

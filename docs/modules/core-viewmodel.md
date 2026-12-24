# `:core:viewmodel`

The base class most feature screens' view models extend: a thin subclass of SAGE's
`ListViewModel` (`:common:list`) that supplies the sample's dispatchers and settings-backed
simulated delay. Settings is the exception: its view model extends SAGE's `SageSettingsViewModel`.

```kotlin
plugins {
    alias(libs.plugins.sage.kmp)
    alias(libs.plugins.sage.kmp.js)
    alias(libs.plugins.metro)      // contributes the shared MetroViewModelFactory binding
}
```

## Why multiplatform

The base class depends only on `androidx.lifecycle`'s multiplatform `ViewModel` and SAGE's common
modules, so features stay free of Android types and every app can share them. The
`MetroViewModelFactory` behind `metroViewModel<T>()` is SAGE's `ViewModelFactoryBindings`, listed in
each app graph's `bindingContainers`; an app that wants its own factory simply leaves it out.

## Public API

`SampleListViewModel<StateType : ListState>` (`SampleListViewModel.kt`) is abstract and extends
SAGE's `ListViewModel<StateType>`, which implements `ActionSink` and owns the state, derivation,
events, background seam and foreground coalescing. The sample adds only abstract declarations for
the two injected seams — non-null `dispatchers` and `delayManager` (`SampleDelayManager`) — that
override SAGE's optional properties. SAGE's base builds the scheduler over `viewModelScope` from
them, derives on the computation dispatcher, and reads the selected simulated delay from the delay
manager. The Component Library's view model, whose base is SAGE's gallery view model, overrides the
same two SAGE properties directly.

Implementors supply:

| Member | Purpose |
|---|---|
| `stringProvider`, `analytics`, `dispatchers`, `delayManager` | Overridden abstract properties, injected into each feature view model |
| `screenIdentifier` | `AnalyticsScreen` used for screen-view/action logging |
| `initialState()` | The first state |
| `handleAction(action)` | Reduces one `SageAction` |

The base provides:

| Member | Purpose |
|---|---|
| `uiStateActual: StateFlow<ListStateActual>` | `state` mapped through `ListState.toActual(stringProvider)` on the computation dispatcher; what the app renders |
| `state: StateFlow<StateType>` | The typed state, read-only |
| `updateState { … }` | Applies a pure state transform on the main dispatcher |
| `updateStateNow { … }` | Same, without posting, for a guard the next action must see |
| `scheduler: SageScheduler` | SAGE's coroutine seam, backed by `viewModelScope` (not an app-wide scope) |
| `Flow.runInBackground(dispatcher)` | The single asynchronous seam: optional simulated delay (`loadDelayMillis`), then `flowOn(disk)`, collected in `viewModelScope` |
| `uiEvents: SharedFlow<SageEvent>` / `emitEvent` | One-shot effects (`replay = 0`), e.g. navigation and snackbars |
| `sendAction(action)` | Coalesces the foreground pair, logs analytics, then dispatches `handleAction` |

### Foreground coalescing

The shared screen sends `SageAction.Resume` on entering composition and `SageAction.Pause` on
leaving it. SAGE's `ListScreen`/`GridScreen` additionally emit `Resume` whenever the title changes.
`sendAction` accepts only a false→true `Resume` and a true→false `Pause`, so feature side effects
run once per real foreground entry, no matter how many title-change resumes arrive.

### One-shot events

`uiEvents` is a `MutableSharedFlow` with `replay = 0`. A screen re-pushed or recomposed cannot replay
an old navigation event; a collector only sees events emitted while it is subscribed.

### Lifecycle

The instance lives in the Voyager screen's `ViewModelStore` (Voyager supplies one per screen on
Android; on desktop and web the shell's SAGE `WithPerScreenViewModelStore` keeps one per navigator and screen). It is retained while
the screen stays in the back stack and cleared once a popped screen's closing slide ends, which cancels `viewModelScope` — and
therefore every `runInBackground` collector and the `scheduler`.

## Dependencies

| Dependency | Why |
|---|---|
| `androidx.lifecycle:viewmodel` (`api`) | `ViewModel`, `viewModelScope` |
| `metrox-viewmodel` (`api`) | `MetroViewModelFactory`, the shared factory's supertype |
| `:core:settings` (`api`) | `SampleDelayManager`, exposed as the base's delay seam |
| `sage.common.list` (`api`) | `ListState`, `ListStateActual`, `SageScheduler`, `DelayManager` |
| `sage.common.appcomm` (`api`) | `SageAction`, `SageEvent`, `ActionSink` |
| `sage.common.analytics` (`api`) | `Analytics`, `AnalyticsScreenId`, `isInitAction` |
| `sage.common.coroutines` (`api`) | `SageDispatchers` |
| `sage.common.ui.strings` (`api`) | `StringProvider` |

`api` rather than `implementation` because every feature sees these types through the base class's
public surface.

## Tests

`src/test/.../SampleListViewModelTest.kt` covers state mapping, action dispatch, foreground
coalescing, `runInBackground` delay/collection, and the non-replaying event flow. Test-only deps:
JUnit 4, `kotlinx-coroutines-test`, and `sage.common.ui.components` (its `ListModel` types are needed
by `ListState`; SAGE keeps `ui:components` internal).

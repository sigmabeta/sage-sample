# `:core:settings`

The app's persisted preference vocabulary and its `Storage`-backed managers. Shared by every app so
a setting means the same thing on Android and desktop.

```kotlin
plugins {
    alias(libs.plugins.sage.kmp)
    alias(libs.plugins.sage.kmp.js)
    alias(libs.plugins.metro)      // @Inject constructors and contributed bindings
}
```

## Contents

### Value types

| Type | Values / contract |
|---|---|
| `ThemeMode` | SAGE's `net.sigmabeta.sage.settings.ThemeMode` (`:common:settings:general`): `LIGHT`, `DARK`, `SYSTEM` (default), `isDark(systemDark)`, `darkOverride`. Persisted under `setting.appearance.theme` by `enumFlow`/`saveEnum`. |
| `FontChoice` | `STANDARD` (platform family, default), `INTER` (bundled). Compose-free: each app maps it to a `FontFamily`. |
| `SimulateDelay` | `NONE` (default), `ONE_SECOND`, `TWO_SECONDS`, `FIVE_SECONDS`, each with `millis`. |
| `AnimationScale` | `ONE_X` (default), `TWO_X`, `THREE_X`, `FIVE_X`, each with its `Float` multiplier. The shell supplies it as the renderers' `LocalAnimationScale`. |
| `DemoOutcome` | `CONTENT` (default), `EMPTY`, `ERROR`. `select(content, empty, error)` is the shared branch helper; `demoOutcomeFailure()` is the one exception every generated datasource throws for `ERROR`. |

### `SampleSettingsManager`

A `StateFlow`-based interface for `themeMode`, `fontChoice`, `simulateDelay`,
`animationScale`, `homeShowsSameContent`, and `demoOutcome`, plus a setter for each. `StateFlow`
because the composition roots read the current value without collecting, while screens still react
to changes.

`StorageSampleSettingsManager` (`@SingleIn(AppScope)`, `@ContributesBinding`) implements it over
SAGE's key-value `Storage`, one string key per preference (`setting.appearance.theme`,
`setting.debug.animation_scale`, …). Missing or unrecognised values fall back to each preference's
default instead of failing a screen.

### Delay seam

`SampleDelayManager : DelayManager` derives `shouldDelay()` from the duration: a positive
`delayMillis()` delays, zero does not. `SettingsDelayManager` overrides `delayMillis()` and reads
the persisted `SimulateDelay` **when a load starts**, so a change affects the next load, not one in
flight. SAGE's `runInBackground` is the consumer of the duration.

### `SearchHistoryManager`

Observable recent searches (`StateFlow<List<String>>`, newest first) with `record`, `remove`,
`clear`. `StorageSearchHistoryManager` keeps the list in memory, serializes read-modify-write
mutations behind a mutex, and persists one entry per line under `search.history`; it escapes
backslashes/newlines and drops malformed or duplicate entries on read. Capped at 20 entries.

### `DemoDataResetter`

`reset()` clears recent searches and restores `DemoOutcome.DEFAULT` plus
`DEFAULT_HOME_SHOWS_SAME_CONTENT`. `DefaultDemoDataResetter` sequences the app-scoped managers;
running it off the main thread is the caller's job (Settings does this).

## Dependencies

| Dependency | Why |
|---|---|
| `sage.common.storage.common` (`api`) | The key-value `Storage` seam |
| `sage.common.list` (`api`) | `DelayManager`, which `SampleDelayManager` extends |
| `sage.common.di` (`api`) | `AppScope` for the scoped bindings |
| `kotlinx-coroutines-core` | Flows, scopes, mutex |

## Runtime wiring

The concrete managers are `@SingleIn(AppScope::class)` + `@ContributesBinding(AppScope::class)`, so
Metro binds each interface to its implementation without a module listing them. Each app supplies
the `Storage` and `CoroutineScope`: Android uses Preferences DataStore
(SAGE's `DataStoreStorage`), desktop a properties file (SAGE's `PropertiesFileStorage`).

## Tests

- `SettingsModelsTest` — entry payloads and `DemoOutcome.select`.
- `StorageSampleSettingsManagerTest` — persistence, defaults, fallback parsing.
- `StorageSearchHistoryManagerTest` — ordering, dedupe, cap, escaping, persistence round-trip.
- `DemoDataResetterTest` — reset sequencing and defaults.

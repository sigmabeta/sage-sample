# `:features:componentlibrary`

The Component Library screen: SAGE's `:common:ui:component-library` gallery, wired in as the
reference integration. It is a debug tool reached from the shared Settings screen's Developer
section, which stays hidden until the user taps Build date five times to unlock developer options.

```kotlin
plugins {
    alias(libs.plugins.sage.kmp)
    alias(libs.plugins.sage.kmp.js)
    alias(libs.plugins.metro)
}
```

## State and rows

The state is SAGE's `ComponentLibraryState(config, titleOf)`; the sample builds it with
`sampleComponentLibraryState(config)` (`SampleComponentLibrary.kt`):

- `titleOf` is `NAV_COMPONENT_LIBRARY` with back shown. SAGE's state compares it by reference, so it
  is held in one property and every state shares it.
- SAGE's state reports the layout's column type and returns SAGE's component catalog, including its
  form rows. The sample adds no rows of its own (no `extraRowsOf`).

## View model

`ComponentLibraryViewModel` extends SAGE's `ComponentLibraryViewModel(stringProvider, opening)`, which
forwards every `ComponentLibraryAction` to `ComponentLibraryConfig.reduce` and ignores everything else.
The sample class only adds the Metro key, analytics (`AnalyticsScreen.NONE`), and overrides SAGE's
`dispatchers` and `delayManager` with the sample's injected values, the same seams
`SampleListViewModel` supplies; SAGE's base does the scheduler, derivation and delay wiring. It
exposes no style flow: the live style rides in the list as SAGE's
invisible `ComponentLibraryStyleListModel` carrier row, which the screen's host reads back from
`uiStateActual.listItems`.

## In the shell

`ComponentLibraryScreen` (in `:core:ui:shell`) resolves the view model, collects `uiStateActual`, and wraps
`SampleListScreen` in `ComponentLibraryHost(state.listItems)`. `SampleDestination.COMPONENT_LIBRARY` is
non-top-level, so `navActionFor` pushes it onto the active tab; the settings contribution enables
SAGE's Component library row, and the shell maps `SageSettingsEvent.OpenComponentLibrary` onto that
`NavigateTo` route.

## Tests

`ComponentLibraryStateTest` (column type per layout, title, unique `dataId`s, shared title
function) and `ComponentLibraryViewModelTest` (actions reach the config, the carried style and the
rows).

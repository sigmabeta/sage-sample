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

The state is SAGE's `ComponentLibraryState(config, titleOf, extraRowsOf)`; the sample builds it with
`sampleComponentLibraryState(config)` (`SampleComponentLibrary.kt`):

- `titleOf` is `NAV_COMPONENT_LIBRARY` with back shown.
- `extraRowsOf` is `sampleFormRows`. SAGE's state compares both functions by reference, so each is held
  in one property and every state shares it.
- SAGE's state reports the layout's column type and returns `componentLibraryItems(config, extras)`.

`sampleFormRows` adds one of each shared SAGE form row from `:common:ui:components`
(`TextFieldListModel`, `ButtonListModel`, and `FormMessageListModel` in both tones), with text from
existing Login ids and explicit `dataId`s from `componentLibraryExtraId(n)`, which cannot collide
with the catalog's. They render through SAGE's built-in renderers.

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

`ComponentLibraryStateTest` (column type per layout, title, form rows, unique `dataId`s with the
extras, shared function references) and `ComponentLibraryViewModelTest` (actions reach the config, the carried style and the rows).

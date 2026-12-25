# `:core:strings:api`

The sample's string **vocabulary**: one `SampleStringId` enum for feature text, navigation labels
and app chrome. SAGE's shared renderer accessibility labels (`SageComponentStringId`) and shared
settings screen labels (`SageSettingsStringId`) are mapped in the same `:core:strings:real` table.

```kotlin
plugins {
    alias(libs.plugins.sage.kmp)
    alias(libs.plugins.sage.kmp.js)
}
```

It is multiplatform but deliberately Compose-free, so feature modules can depend on it without
pulling Compose onto their classpath. `SageStringId` (and nothing else) comes from SAGE's string
module (`sage.common.ui.strings`).

## Why one enum

One `SampleStringId` enum is the whole vocabulary:

- makes `:core:strings:real` one exhaustive map with a completeness test,
- lets `:core:nav` name navigation labels as ids instead of Android resources,
- lets a feature declare text without owning a per-module key type.

The constant names are stable and grouped by surface: `APP_NAME`, `NAV_*`, `HOME_*`, `BROWSE_*`,
`CONTENT_DETAIL_*` (including favorite labels and the failure message), `LIST_ITEMS_*`,
`GRID_OF_IMAGES_*`, `LOGIN_*`, `SEARCH_*`, and `SETTINGS_*` for the app-contributed Settings rows
and sections (font, Simulation, Account and reset). The shared Settings screen's title, section
headers, Theme options, About labels, Developer rows and snackbars are SAGE's
`SageSettingsStringId`s.

## Where the composition local lives

SAGE's `LocalSageStringProvider` and the `SageStringId.text(...)` composable helpers live in
`:common:ui:composables`, not here. The sample installs its provider there through
`ProvideSampleText` in `:core:ui:components:api`. Keeping the ids in this module also keeps it free
of Compose.

## Using it

```kotlin
// Feature state / action code: emit an id, never text.
TitleBarModel(title = stringProvider.getString(SampleStringId.HOME_TITLE))

// Compose code: resolve through the shared local.
Text(text = SampleStringId.NAV_HOME.text())
```

## Dependencies

| Dependency | Why |
|---|---|
| `sage.common.ui.strings` (`api`) | `SageStringId`, the only type the id vocabulary needs |

## Tests

This module has no tests of its own: it is a plain enum. Completeness of the vocabulary is pinned
by `:core:strings:real`'s `SampleStringProviderTest`, which asserts every `SampleStringId`,
`SageComponentStringId` and `SageSettingsStringId` has text.

## Module facts

- **Plugins:** `sage.kmp` + `sage.kmp.js`
- **Targets:** Android + JVM, plus JS under `-Psage.js`
- **Source sets:** `src/commonMain/kotlin`
- **Consumers:** every feature, `:core:nav`, `:core:ui:previews`, every app

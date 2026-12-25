# `:features:search:screenshot`

Paparazzi visual-regression companion for Search. Search owns its chrome (the in-screen field
replaces the app top bar), so these previews render through `:core:ui:previews`' `ScreenPreview` and
SAGE's `SearchScreen` rather than the generic list pipeline.

```kotlin
plugins {
    alias(libs.plugins.sage.screenshot)
}

sageScreenshot {
    previews(projects.core.ui.previews)
    // Fixtures resolve any literal text through the shared provider rather than an app-side map.
    implementation(
        projects.core.strings.real,
        projects.features.search,
        libs.sage.common.ui.searchScreen,
    )
}
```

`previews(...)` adds `:core:ui:previews` as an `implementation` dependency; the `implementation(...)`
block adds the shared string table, the feature under test and SAGE's search screen. The
`sage.screenshot` convention applies `sage.android`, `sage.compose.android` and Paparazzi, derives
the namespace from the module path, contributes SAGE's `appcomm` and `list`, and turns off
Paparazzi's HTML/JUnit XML reports for Gradle 9. Nothing depends on this module.

## States

| Preview | Fixture |
|---|---|
| `SearchResting` | No submitted query, three history rows (`chiptune`, `soundtrack`, `pixel art`); below the five-row threshold, so the resting prompt follows them. |
| `SearchResults` | A settled `sample` query with four list rows and four grid cells, both from `FakeModelGenerator().randomSearchResults("List result" / "Grid result")`. |
| `SearchLoading` | Both result slots are `LCE.Loading` (`search.list`, `search.grid`), so each section renders its own placeholders. |
| `SearchNoResults` | Query `zzzz` with both slots at `LCE.Content(emptyList())`, producing the localized "no results" empty state. |

`SearchPreview` converts the `SearchState` with `toActual(provider)`, then calls SAGE's `SearchScreen`
with the hint, clear and back descriptions from `SampleStringId`, no-op callbacks and an `ActionSink`.
The previews take `darkTheme` only; there is no synthetic width-class parameter.

## Files

| File | What it is |
|---|---|
| `src/main/java/.../Search.kt` | The four `@DevicePreviews` composables, the `SearchState` fixtures and the private `SearchPreview`. |
| `src/test/java/.../SearchScreenshots.kt` | Paparazzi test extending SAGE's `ScreenshotTest`: one `@Test` per state, repeated over the harness device matrix. |
| `src/test/snapshots/images/` | The LFS goldens (4 states × 6 devices × 2 themes = 48 PNGs). |

## Module facts

- **Plugin:** `sage.screenshot` (`sage.android` + `sage.compose.android` + Paparazzi)
- **Targets:** Android only
- **Source sets:** `src/main/java` (fixtures) and `src/test/java` (tests)
- **Dependencies:** `:features:search`, `:core:strings:real`, `:core:ui:previews`,
  `libs.sage.common.ui.searchScreen`; SAGE `appcomm`/`list` from the convention. Text and theme
  come from the shared `SampleStringProvider` and `SampleTheme`, so the app and the golden cannot
  drift.

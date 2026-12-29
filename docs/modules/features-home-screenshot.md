# `:features:home:screenshot`

Paparazzi visual-regression companion for Home. It snapshots hand-built `HomeState` fixtures through
`:core:ui:previews`, so the goldens pin the SAGE list pipeline plus the sample's renderers without
touching DI, repositories, the daily seed or the demo delay.

```kotlin
plugins {
    alias(libs.plugins.sage.screenshot)
}

sageScreenshot {
    previews(projects.core.ui.previews)
    // Fixtures resolve any literal text through the shared provider rather than an app-side map.
    implementation(
        projects.core.strings.real,
        // HomeState, SAGE's HomeSectionState/HomeModuleSection and SampleStringId.
        projects.features.home,
    )
}
```

`previews(...)` adds `:core:ui:previews` as an `implementation` dependency; the `implementation(...)`
block adds the shared string table and the feature under test. The `sage.screenshot` convention
applies `sage.android`, `sage.compose.android` and Paparazzi, derives the namespace from the module
path, contributes SAGE's `appcomm` and `list`, and turns off Paparazzi's HTML/JUnit XML reports for
Gradle 9. Nothing depends on this module.

## States

| Preview | Fixture |
|---|---|
| `Home` | Two settled SAGE `HomeSectionState` sections (`hasEmitted = true`): one full-width hero (`maxWidthDp = 400`, 3:4 aspect) and a four-item horizontal scroller, built from `FakeModelGenerator().randomHomeItems(5)`. Titles come from `SampleStringProvider` (`HOME_SECTION_BIG_IMAGE`, `HOME_SECTION_GRID_IMAGES`). |
| `HomeLoading` | Two sections with `LCE.Loading("home.<id>.load")` and `hasEmitted = true`, so per-row loading rows render instead of the empty state. |
| `HomeEmpty` | `HomeState()` with no sections: all slots resolved to nothing, so the screen-level `HOME_EMPTY` row renders. |
| `HomeError` | One section with `LCE.Error("home.big_image_1.load", …)` and `hasEmitted = true`; every section has emitted and failed, so the screen-level `HOME_ALL_ERROR` row renders. |

Hero/grid artwork seeds are `screenshot://home/hero/<id>` and `screenshot://home/grid/<id>` with
`Icon.Album` placeholders, so the goldens show stable generated art without touching the repository.

## Files

| File | What it is |
|---|---|
| `src/main/java/.../Home.kt` | The four `@DevicePreviews` composables and their hand-built `HomeState` fixtures and item builders. |
| `src/test/java/.../HomeScreenshots.kt` | Paparazzi test extending SAGE's `ScreenshotTest`: one `@Test` per fixture, repeated over the harness device matrix. |
| `src/test/snapshots/images/` | The LFS goldens (4 states × 6 devices × 2 themes = 48 PNGs). |

## Using it

```sh
./gradlew :features:home:screenshot:verifyPaparazziDebug   # check (does not record)
./gradlew :features:home:screenshot:recordPaparazziDebug   # re-record
scripts/dev/paparazzi-diff.sh :features:home:screenshot:recordPaparazziDebug  # review diffs
```

## Module facts

- **Plugin:** `sage.screenshot` (`sage.android` + `sage.compose.android` + Paparazzi)
- **Targets:** Android only
- **Source sets:** `src/main/java` (fixtures) and `src/test/java` (tests)
- **Dependencies:** `:features:home`, `:core:strings:real`, `:core:ui:previews`; SAGE
  `appcomm`/`list` from the convention. Text and theme come from the shared `SampleStringProvider`
  and `SampleTheme`, so the app and the golden cannot drift.

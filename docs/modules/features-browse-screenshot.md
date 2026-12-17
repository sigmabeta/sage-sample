# `:features:browse:screenshot`

Paparazzi visual-regression companion for Browse. Browse's state is a `data object`, so the fixture
is the screen itself — there is nothing to build or seed.

```kotlin
plugins {
    alias(libs.plugins.sage.screenshot)
}

sageScreenshot {
    previews(projects.core.ui.previews)
    // Fixtures resolve any literal text through the shared provider rather than an app-side map.
    implementation(
        projects.core.strings.real,
        projects.features.browse,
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
| `Browse` | `BrowseState`: the four static destination rows (List Items, List Items with Images, Grid of Images, Content detail). |

## Files

| File | What it is |
|---|---|
| `src/main/java/.../Browse.kt` | The `@DevicePreviews` composable wrapping `BrowseState` in `ListScreenPreview`. |
| `src/test/java/.../BrowseScreenshots.kt` | Paparazzi test extending SAGE's `ScreenshotTest`; the snapshot runs over the harness device matrix. |
| `src/test/snapshots/images/` | The LFS goldens (1 state × 6 devices × 2 themes = 12 PNGs). |

## Module facts

- **Plugin:** `sage.screenshot` (`sage.android` + `sage.compose.android` + Paparazzi)
- **Targets:** Android only
- **Source sets:** `src/main/java` (fixtures) and `src/test/java` (tests)
- **Dependencies:** `:features:browse`, `:core:strings:real`, `:core:ui:previews`; SAGE
  `appcomm`/`list` from the convention. Text and theme come from the shared `SampleStringProvider`
  and `SampleTheme`, so the app and the golden cannot drift.

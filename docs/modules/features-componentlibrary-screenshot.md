# `:features:componentlibrary:screenshot`

Paparazzi visual-regression companion for the Component Library. Each fixture is the default
`ComponentLibraryConfig` for one layout (default style, fixed seed-0 content), wrapped in SAGE's
`ComponentLibraryHost` so the live style reaches the shared renderers.

```kotlin
plugins {
    alias(libs.plugins.sage.screenshot)
}

sageScreenshot {
    previews(projects.core.ui.previews)
    // Fixtures resolve any literal text through the shared provider rather than an app-side map.
    implementation(
        projects.core.strings.real,
        projects.features.componentlibrary,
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
| `ComponentLibraryList` | `sampleComponentLibraryState(ComponentLibraryConfig(layout = LIST))` |
| `ComponentLibraryGrid` | The same default state in `ComponentLibraryLayout.GRID` |
| `ComponentLibraryColumns` | The same default state in `ComponentLibraryLayout.COLUMNS` (detail-style layout) |

Each state is rendered through `ListScreenPreview` inside `ComponentLibraryHost(state.config.style)`;
the viewport shows the Controls section and the first showcase rows. The catalog's form rows sit
farther down the list and are covered by SAGE unit tests rather than the goldens.

## Files

| File | What it is |
|---|---|
| `src/main/java/.../ComponentLibrary.kt` | The three `@DevicePreviews` composables and the shared `Fixture(layout, …)` helper. |
| `src/test/java/.../ComponentLibraryScreenshots.kt` | Paparazzi test extending SAGE's `ScreenshotTest`: one `@Test` per layout, repeated over the harness device matrix. |
| `src/test/snapshots/images/` | The LFS goldens (3 states × 6 devices × 2 themes = 36 PNGs). |

## Module facts

- **Plugin:** `sage.screenshot` (`sage.android` + `sage.compose.android` + Paparazzi)
- **Targets:** Android only
- **Source sets:** `src/main/java` (fixtures) and `src/test/java` (tests)
- **Dependencies:** `:features:componentlibrary`, `:core:strings:real`, `:core:ui:previews`; SAGE
  `appcomm`/`list` from the convention. Text and theme come from the shared `SampleStringProvider`
  and `SampleTheme`, so the app and the golden cannot drift.

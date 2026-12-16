# `:features:listitems:screenshot`

Paparazzi visual-regression companion for the three List Items screens. All three consume the same
deterministic `SampleItem` catalog fixture, so the goldens show the text rows, the image rows and
the adaptive grid over identical content.

```kotlin
plugins {
    alias(libs.plugins.sage.screenshot)
}

sageScreenshot {
    previews(projects.core.ui.previews)
    // Fixtures resolve any literal text through the shared provider rather than an app-side map.
    implementation(
        projects.core.strings.real,
        projects.features.listitems,
    )
}
```

`previews(...)` adds `:core:ui:previews` as an `implementation` dependency; the `implementation(...)`
block adds the shared string table and the feature under test. The `sage.screenshot` convention
applies `sage.android`, `sage.compose.android` and Paparazzi, derives the namespace from the module
path, contributes SAGE's `appcomm` and `list`, and turns off Paparazzi's HTML/JUnit XML reports for
Gradle 9. Nothing depends on this module.

## States

`ListItemsFixtures` builds one deterministic catalog from
`FakeModelGenerator().randomSampleItems()` (12 rows) and the four `LCE` payloads (`loaded`, `empty`,
`loading`, `error`). The feature's own operation name is private, so the fixture repeats
`"list-items"` in its loading/error payloads. Each screen has four previews:

| Test class | Screens / states |
|---|---|
| `ListItemsScreenshots` | `ListItems`, `ListItemsLoading`, `ListItemsEmpty`, `ListItemsError` — text/caption rows. |
| `ListItemsWithImagesScreenshots` | `ListItemsWithImages`, `…Loading`, `…Empty`, `…Error` — image/name/caption rows; the states derive `generated://` artwork from the ids. |
| `GridOfImagesScreenshots` | `GridOfImages`, `…Loading`, `…Empty`, `…Error` — `ColumnType.Regular`, so compact windows snapshot a two-column grid and wider devices add columns. |

## Files

| File | What it is |
|---|---|
| `src/main/java/.../ListItemsFixtures.kt` | The shared `SampleItem` list and the four `LCE` fixtures. |
| `src/main/java/.../ListItems.kt` | The text-row previews wrapping `ListItemsState`. |
| `src/main/java/.../ListItemsWithImages.kt` | The image-row previews wrapping `ListItemsWithImagesState`. |
| `src/main/java/.../GridOfImages.kt` | The grid previews wrapping `GridOfImagesState`. |
| `src/test/java/.../` | One Paparazzi class per screen, each extending SAGE's `ScreenshotTest`. |
| `src/test/snapshots/images/` | The LFS goldens (3 screens × 4 states × 6 devices × 2 themes = 144 PNGs). |

## Module facts

- **Plugin:** `sage.screenshot` (`sage.android` + `sage.compose.android` + Paparazzi)
- **Targets:** Android only
- **Source sets:** `src/main/java` (fixtures) and `src/test/java` (tests)
- **Dependencies:** `:features:listitems`, `:core:strings:real`, `:core:ui:previews`; SAGE
  `appcomm`/`list` from the convention. Text and theme come from the shared `SampleStringProvider`
  and `SampleTheme`, so the app and the golden cannot drift.

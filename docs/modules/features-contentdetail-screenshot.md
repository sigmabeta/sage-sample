# `:features:contentdetail:screenshot`

Paparazzi visual-regression companion for Content detail. The content fixtures are hand-built
`ContentDetail` values from `FakeModelGenerator`, so the goldens do not depend on the generated
repository or a particular ID's seed.

```kotlin
plugins {
    alias(libs.plugins.sage.screenshot)
}

sageScreenshot {
    previews(projects.core.ui.previews)
    // Fixtures resolve any literal text through the shared provider rather than an app-side map.
    implementation(
        projects.core.strings.real,
        projects.features.contentdetail,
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
| `ContentDetailLoaded` | `ContentDetailState(content = LCE.Content(FakeModelGenerator().randomContentDetail()))`: hero, CTAs, metadata, a five-item related scroller, and six image/name/caption part rows. |
| `ContentDetailFavorited` | The same loaded detail with `isFavorite = true`, showing the active favorite toggle. |
| `ContentDetailLoading` | `LCE.Loading("content-detail")`, so each section renders its own loading shape. |
| `ContentDetailNotFound` | `LCE.Content(null)` — the explicit not-found explanation with the Back affordance. |
| `ContentDetailError` | `LCE.Error("content-detail", screenshotError())` from SAGE's screenshot harness (re-exported by `:core:ui:previews`), rendering the standard error row. |

The state declares `ColumnType.Staggered`, so compact windows snapshot the single-column list and
wider devices snapshot the staggered grid — the same split SAGE's `adaptiveLayoutFor` makes in the
app.

## Files

| File | What it is |
|---|---|
| `src/main/java/.../ContentDetail.kt` | The five `@DevicePreviews` composables wrapping `ContentDetailState` fixtures in `ListScreenPreview`. |
| `src/test/java/.../ContentDetailScreenshots.kt` | Paparazzi test extending SAGE's `ScreenshotTest`: one `@Test` per state, repeated over the harness device matrix. |
| `src/test/snapshots/images/` | The LFS goldens (5 states × 6 devices × 2 themes = 60 PNGs). |

## Module facts

- **Plugin:** `sage.screenshot` (`sage.android` + `sage.compose.android` + Paparazzi)
- **Targets:** Android only
- **Source sets:** `src/main/java` (fixtures) and `src/test/java` (tests)
- **Dependencies:** `:features:contentdetail`, `:core:strings:real`, `:core:ui:previews`; SAGE
  `appcomm`/`list` from the convention. Text and theme come from the shared `SampleStringProvider`
  and `SampleTheme`, so the app and the golden cannot drift.

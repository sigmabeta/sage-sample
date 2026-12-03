# `:core:ui:previews`

Paparazzi / `@Preview` scaffolding: renders a screen's SAGE `ListState` through the real list
pipeline with no ViewModels or DI, so a snapshot is deterministic and meaningful. The device matrix,
the `ScreenshotTest` base class, `@DevicePreviews` and the list-screen preview itself come from SAGE's
`:testing:screenshot-harness` (re-exported as `api`); this module adds the sample's theme, text and
fixtures on top.

```kotlin
plugins {
    alias(libs.plugins.sage.android)
    alias(libs.plugins.sage.compose.android)
}
```

It is Android-only because Paparazzi renders an Android window, and it is a **test-support leaf**:
only `:features:*:screenshot` modules depend on it, so the Paparazzi runtime never reaches either
shipped app.

## The main seam

`ScreenPreview.kt` exposes two composables:

| Composable | Use |
|---|---|
| `ListScreenPreview(screenState, darkTheme, syntheticWidthClass)` | A thin wrapper over the harness's `ListScreenPreview` with the sample's theme and `SampleStringProvider`. The harness calls `ListState.toActual`, then `AdaptiveListScreen`, as the app's `SampleListScreen` does. |
| `ScreenPreview(darkTheme, content)` | The harness's `ScreenPreview` with the same theme. For a screen that owns its presentation (Search draws its own field over an adaptive grid); gives `content` the shared `StringProvider` so it can turn a `ListStateActual` into items itself. |

Both install:

- `:core:ui:theme:api`'s `SampleTheme` (light/dark schemes + `sampleTypography`),
- `LocalInspectionMode = true`, so `CrossfadeImage` renders the shared `:common:images-coil` (SAGE) generated
  art instead of trying (and failing) to fetch through Coil,
- `LocalSampleStringProvider` backed by `:core:strings:real`'s `SampleStringProvider`, so the
  preview and the running app resolve identical text.

`ListScreenPreview` also wraps the content in the harness's VM-free `TopBarChrome`: a Material 3 top bar
showing the state's title. The nav bar/rail and the scrolling top bar are app-shell concerns and
are intentionally not snapshot.

## Other public surface

| File | Contents |
|---|---|
| `DevicePreviews.kt` | `@DevicePreviews` for the Search and Component Library screenshot modules; the other modules use the harness's. Delete with `PreviewTestUtils` once those two move onto `ScreenshotTest`. |
| `PreviewTestUtils.kt` | `INTERESTING_DEVICES`, `SUFFIX_TESTNAME` and `DeviceConfig.toWidthClass()`, now delegating to the harness; kept for the same two modules. |
| `fake/FakeModelGenerator.kt` | Deterministic `HomeItem` / `SampleItem` / `SearchResult` / `ContentDetail` generator seeded once per call. |

## Writing a screenshot test

A screenshot test class extends the harness's `ScreenshotTest` and keeps its package, class name and
method names: Paparazzi derives each golden's file name from them, so renaming any of them renames the
golden.

```kotlin
class HomeScreenshots : ScreenshotTest() {
    @Test
    fun home() = snapshot { Home(syntheticWidthClass = widthClass) }
}
```

## Using it

```kotlin
@DevicePreviews
@Composable
internal fun Home(
    darkTheme: Boolean = isSystemInDarkTheme(),
    syntheticWidthClass: WidthClass = previewWidthClass(),
) {
    ListScreenPreview(
        screenState = homeContentState(),      // HomeState built with FakeModelGenerator
        darkTheme = darkTheme,
        syntheticWidthClass = syntheticWidthClass,
    )
}
```

Fixtures are hand-built states, never ViewModels collected from DI or repositories: the goldens
must not depend on time, the demo delay, or a repository seed. `FakeModelGenerator` supplies the
domain rows so a fixture does not hardcode names and captions.

## Module facts

- **Plugin:** `sage.android` + `sage.compose.android` (not the screenshot convention — this module
  uses Paparazzi's `DeviceConfig` but is not itself a test module).
- **Targets:** Android only.
- **Source set:** `src/main/java`.
- **Dependencies:** `:core:ui:components:api` (`api`, for `ProvideSampleText` and the re-exported
  SAGE renderer suite, including `ListModel.Content`),
  `:core:models:api` (generator types), `:core:strings:real` (shared text), `:core:ui:theme:api`
  (theme), SAGE `list`, `appcomm`, `ui.listScreens`, `ui.components`, `ui.strings`, Compose via the
  convention, and `paparazzi.runtime` for `DeviceConfig`/`NightMode`, and `libs.sage.testing.screenshotHarness` (`api`).

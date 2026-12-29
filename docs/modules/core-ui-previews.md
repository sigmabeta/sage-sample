# `:core:ui:previews`

Paparazzi / `@Preview` scaffolding: renders a screen's SAGE `ListState` through the real list
pipeline with no ViewModels or DI, so a snapshot is deterministic and meaningful. The device matrix,
the `ScreenshotTest` base class, `@DevicePreviews`, the VM-free top bar and the list-screen preview
come from SAGE's `:testing:screenshot-harness` (re-exported as `api`); this module adds the
sample's theme, text, width-class helper and fixtures on top.

```kotlin
plugins {
    alias(libs.plugins.sage.android)
    alias(libs.plugins.sage.compose.android)
}
```

It is Android-only because Paparazzi renders an Android window, and it is a **test-support leaf**:
only `:features:*:screenshot` modules depend on it, so the Paparazzi runtime never reaches a
shipped app.

## The public surface

`ScreenPreview.kt` exposes:

| API | Use |
|---|---|
| `ListScreenPreview(screenState, darkTheme, syntheticWidthClass)` | Wraps the harness's list-screen preview with `SampleStringProvider` and the sample's theme. The harness drives the real list pipeline as the app's navigation entry would, with the VM-free `TopBarChrome`; the nav bars/rail are intentionally omitted because they are app-shell concerns. |
| `ScreenPreview(darkTheme, content)` | The harness's screen preview with the same theme and shared text provider, no top bar. Hands `content` the `StringProvider` for screens that own their presentation (Search draws its own field over an adaptive grid; Settings renders `SageSettingsContent` as the real host does). |
| `previewWidthClass()` | Derives the preview `WidthClass` from `LocalWindowInfo` and `LocalDensity` the way the app does, used as the `@Preview` default. |

`ScreenshotFixtures.kt` exposes:

| API | Use |
|---|---|
| `screenshotError()` | The `LCE.Error` fixture throwable. It carries one fixed `StackTraceElement`, so the error row renders the same frame no matter where the fixture sits and adding a line to a fixture cannot change its golden. |

Both previews install `:core:ui:theme:api`'s `SampleTheme` (light/dark color schemes plus
`sampleTypography`, with `FontFamily.Default`), `SampleStringProvider` through `ProvideSampleText`,
and `LocalInspectionMode = true` (the harness's inspection-mode rendering) so `CrossfadeImage`
renders the shared `:common:images-coil` (SAGE) generated art instead of fetching through Coil. The
preview and the running app therefore resolve identical text and theme.

`fake/FakeModelGenerator.kt` is the deterministic domain-model generator fixture rows come from.
Given a `seed` (default `1234`), it owns its own `Random` and SAGE `StringGenerator` and resets the
random to `seed + n` per call, so every call is reproducible independently:

| Function | Shape |
|---|---|
| `loadingName()` | One generated name |
| `randomSampleItems(count = 12)` | `SampleItem` rows with ids 1..count |
| `randomSearchResults(prefix, count = 4)` | `SearchResult` rows named `"$prefix <Title>"` |
| `randomHomeItems(count = 5)` | `HomeItem` rows |
| `randomContentDetail(id = ContentId("screenshot:content-detail"))` | A full `ContentDetail`: 4 fields, 2 CTAs from generic icons, 5 related rows, 6 item rows |

Feature fixtures build their states by hand from this generator and the shared string provider,
never from a ViewModel or repository, so a golden cannot drift with DI, the clock or the demo delay.

## Writing a screenshot test

A screenshot test class extends the harness's `ScreenshotTest` and keeps its package, class name
and method names: Paparazzi derives each golden's file name from them, so renaming any of them
renames the golden.

```kotlin
class HomeScreenshots : ScreenshotTest() {
    @Test
    fun home() = snapshot { Home(syntheticWidthClass = widthClass) }
}
```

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

Check goldens with `./gradlew :features:<x>:screenshot:verifyPaparazziDebug`; record only for an
intentional UI change with `recordPaparazziDebug`. See `sage/CODING_STANDARDS.md` for the review
workflow (`scripts/dev/paparazzi-diff.sh`).

## Dependencies

| Dependency | Why |
|---|---|
| `:core:ui:components:api` (`api`) | `ProvideSampleText` and the re-exported SAGE renderer suite (`ListModel.Content`) |
| `libs.sage.testing.screenshotHarness` (`api`) | Device matrix, `ScreenshotTest`, `@DevicePreviews`, list/screen previews |
| `:core:models:api` (`implementation`) | Types the generator returns |
| `:core:strings:real` (`implementation`) | The shared `SampleStringProvider` |
| `:core:ui:theme:api` (`implementation`) | `SampleTheme` |
| SAGE `list`, `appcomm`, `ui.listScreens`, `ui.components`, `ui.iconsApi`, `ui.strings` (`implementation`) | State/models, `ListState`, renderers, `StringProvider` |
| Compose & Material 3 (via `sage.compose.android`) | The preview composables |

The module has no tests of its own; it is exercised by every `:features:*:screenshot` module's
Paparazzi goldens.

## Module facts

- **Plugins:** `sage.android` + `sage.compose.android` (not the screenshot convention; this module
  uses the harness but is not itself a test module)
- **Targets:** Android only
- **Source set:** `src/main/java`
- **Consumers:** every `:features:*:screenshot` module (test-only leaves)

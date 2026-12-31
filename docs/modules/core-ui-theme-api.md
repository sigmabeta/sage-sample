# `:core:ui:theme:api`

The sample's single Compose theme: Material 3 color schemes plus the shared type scale.

```kotlin
plugins {
    alias(libs.plugins.sage.kmp)
    alias(libs.plugins.sage.kmp.js)
    alias(libs.plugins.sage.compose.kmp)
}
```

## Surface

| Piece | Role |
|---|---|
| `SampleLightColors` | The sample's light Material 3 colour scheme (`lightColorScheme()`); its background is pinned in the Android app's `values/colors.xml`. |
| `SampleDarkColors` | The sample's dark Material 3 colour scheme (`darkColorScheme()`); its background is pinned in the Android app's `values-night/colors.xml`. |
| `SampleTheme(darkTheme, fontFamily = FontFamily.Default, content)` | Delegates to SAGE's `SageTheme` with `SampleLightColors`/`SampleDarkColors`, `sampleTypography(fontFamily)` and an explicit `darkTheme`. |
| `sampleTypography(fontFamily = FontFamily.Default)` | SAGE's `sageTypography(brand = fontFamily, plain = fontFamily, base = Typography())`. The slots start from Material 3's own defaults (`base = Typography()`) so the sample's look stays Material-default; SAGE's builder applies the chosen family to the brand and plain slots. `FontFamily.Default` reproduces the Material defaults. |

Every app and `:core:ui:previews` use it, so the theme cannot drift between an app and a golden. The
Android app's `LaunchBackgroundTest` also compares its launch-window colours with `SampleLightColors`
and `SampleDarkColors` through SAGE's `assertLaunchBackgroundMatches`.

## Fonts stay app-side

The type scale is shared, but loading the *family* is platform-specific:

- Android maps `FontChoice.INTER` to `Font(R.font.inter_*, …)`.
- Desktop maps it to the classpath OTFs under `resources/fonts/`.
- Web uses the default family (no bundled Inter weights).

Each app passes the resulting `FontFamily` into `SampleTheme`; the theme module never touches
platform resources or `:core:settings`.

## Dependencies

| Dependency | Why |
|---|---|
| `sage.common.ui.theme` (`implementation`) | `SageTheme` wrapper; its `api` dependencies also expose `sageTypography` and Material 3 / Compose UI types (`ColorScheme`, `Typography`, `FontFamily`) |

## Tests

None in this module. The theme is pinned visually through the feature screenshot modules' Paparazzi
goldens, which all render through `:core:ui:previews`' `SampleTheme`, and its light and dark
backgrounds are pinned to the Android app's launch window by `:apps:android`'s `LaunchBackgroundTest`.

## Module facts

- **Plugins:** `sage.kmp` + `sage.kmp.js` + `sage.compose.kmp`
- **Targets:** Android + JVM, plus JS under `-Psage.js`
- **Source sets:** `src/commonMain/kotlin`
- **Consumers:** `:core:ui:shell`, `:core:ui:previews`, `:apps:android`, `:apps:jvm`, `:apps:js`

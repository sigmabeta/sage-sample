# `:features:settings:screenshot`

Paparazzi visual-regression companion for Settings. The fixture pins the Account and About values
that the app normally reads from its build config and identity seam, so the goldens do not change on
every build or sign-in state.

```kotlin
plugins {
    alias(libs.plugins.sage.screenshot)
}

sageScreenshot {
    previews(projects.core.ui.previews)
    // Fixtures resolve any literal text through the shared provider rather than an app-side map.
    implementation(
        projects.core.strings.real,
        projects.features.settings,
    )
}
```

`previews(...)` adds `:core:ui:previews` as an `implementation` dependency; the `implementation(...)`
block adds the shared string table and the feature under test. The `sage.screenshot` convention
applies `sage.android`, `sage.compose.android` and Paparazzi, derives the namespace from the module
path, contributes SAGE's `appcomm` and `list`, and turns off Paparazzi's HTML/JUnit XML reports for
Gradle 9. Nothing depends on this module.

## States

Both fixtures build the same settled `SettingsState`: `ThemeMode.SYSTEM`, `FontChoice.STANDARD`,
`SimulateDelay.NONE`, `AnimationScale.ONE_X`, `DemoOutcome.CONTENT`, `homeShowsSameContent = true`,
signed in as `User("user-demo", "demo")`, `appVersion = "0.1.0"` and `buildDate = "Nov 7, 2026"`.

| Preview | Fixture |
|---|---|
| `Settings` | The default state: Appearance, Simulation, Developer, Account and About rows, including the signed-in account and pinned version/build date. |
| `SettingsExpandedDropdown` | The same state with `expandedDropdownId = SampleStringId.SETTINGS_LABEL_THEME.name`, so the Theme dropdown is open showing Light / Dark / System and the selected marker. |

## Files

| File | What it is |
|---|---|
| `src/main/java/.../Settings.kt` | The two `@DevicePreviews` composables and the private `settingsState(expandedDropdownId)` fixture. |
| `src/test/java/.../SettingsScreenshots.kt` | Paparazzi test extending SAGE's `ScreenshotTest`: one `@Test` per state, repeated over the harness device matrix. |
| `src/test/snapshots/images/` | The LFS goldens (2 states × 6 devices × 2 themes = 24 PNGs). |

## Module facts

- **Plugin:** `sage.screenshot` (`sage.android` + `sage.compose.android` + Paparazzi)
- **Targets:** Android only
- **Source sets:** `src/main/java` (fixtures) and `src/test/java` (tests)
- **Dependencies:** `:features:settings`, `:core:strings:real`, `:core:ui:previews`; SAGE
  `appcomm`/`list` from the convention. Text and theme come from the shared `SampleStringProvider`
  and `SampleTheme`, so the app and the golden cannot drift.

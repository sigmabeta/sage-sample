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
        libs.sage.common.ui.settingsScreen,
    )
}
```

`previews(...)` adds `:core:ui:previews` as an `implementation` dependency; the `implementation(...)`
block adds the shared string table, the feature under test and the shared settings screen types.
The `sage.screenshot` convention applies `sage.android`, `sage.compose.android` and Paparazzi,
derives the namespace from the module path, contributes SAGE's `appcomm` and `list`, and turns off
Paparazzi's HTML/JUnit XML reports for Gradle 9. Nothing depends on this module.

## States

Both fixtures hand-build the same `SageSettingsState<SettingsState>`: the app contributes its font,
Account and Simulation rows through `sampleSettingsContribution`; the shared state pins
`ThemeMode.SYSTEM`, a signed-in `User("user-demo", "demo")`, the Developer section visible with the
overlay off, and fixed `AppInfo` (`versionName = "0.1.0"`, `buildTimeMs` at 2026-11-07T09:00Z, so the
ISO Build date is 2026-11-07 across common time zones). The app state uses `FontChoice.STANDARD`,
`SimulateDelay.NONE`, `AnimationScale.ONE_X`, `DemoOutcome.CONTENT` and
`homeShowsSameContent = true`.

| Preview | Fixture |
|---|---|
| `Settings` | The default state: Appearance (Theme and Font), Account, Simulation, About (Version and Build date) and the visible Developer section (overlay and Component library). |
| `SettingsExpandedDropdown` | The same state with `expandedDropdownId = SampleStringId.SETTINGS_LABEL_FONT.name`, so the app Font dropdown is open showing Standard / Inter and the selected marker. |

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
- **Dependencies:** `:features:settings`, `:core:strings:real`, `:core:ui:previews`, SAGE's
  `:common:ui:settings-screen`; SAGE `appcomm`/`list` from the convention. Text and theme come from
  the shared `SampleStringProvider` and `SampleTheme`, so the app and the golden cannot drift.

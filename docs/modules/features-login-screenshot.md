# `:features:login:screenshot`

Paparazzi visual-regression companion for Login. Each fixture is a hand-built `LoginState`, so the
goldens never wait on the identity seam or the simulated delay.

```kotlin
plugins {
    alias(libs.plugins.sage.screenshot)
}

sageScreenshot {
    previews(projects.core.ui.previews)
    // Fixtures resolve any literal text through the shared provider rather than an app-side map.
    implementation(
        projects.core.strings.real,
        projects.features.login,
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
| `LoginEmpty` | `LoginState()`: empty fields, Sign in disabled, the Demo account hint. |
| `LoginFilled` | `demo` / `sage` typed (password masked), Sign in enabled. |
| `LoginSubmitting` | Filled form mid-attempt (`LoginStatus.SUBMITTING`): the button reads "Signing in…" and is disabled. |
| `LoginRejected` | Filled form with `LoginStatus.REJECTED`: the wrong-credentials message above Sign in. |
| `LoginThrottled` | Filled form with `LoginStatus.THROTTLED`: the too-many-attempts message. |
| `LoginUnreachable` | Filled form with `LoginStatus.UNREACHABLE`: the can't-reach-the-server message. |

`filledState(status)` sets `username = "demo"` and `password = "sage"` — the published Demo
account the hint shows.

## Files

| File | What it is |
|---|---|
| `src/main/java/.../Login.kt` | The six `@DevicePreviews` composables and their `LoginState` fixtures. |
| `src/test/java/.../LoginScreenshots.kt` | Paparazzi test extending SAGE's `ScreenshotTest`: one `@Test` per state, repeated over the harness device matrix. |
| `src/test/snapshots/images/` | The LFS goldens (6 states × 6 devices × 2 themes = 72 PNGs). |

## Module facts

- **Plugin:** `sage.screenshot` (`sage.android` + `sage.compose.android` + Paparazzi)
- **Targets:** Android only
- **Source sets:** `src/main/java` (fixtures) and `src/test/java` (tests)
- **Dependencies:** `:features:login`, `:core:strings:real`, `:core:ui:previews`; SAGE
  `appcomm`/`list` from the convention. Text and theme come from the shared `SampleStringProvider`
  and `SampleTheme`, so the app and the golden cannot drift.

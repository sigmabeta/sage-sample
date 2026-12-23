# `:features:settings`

The sample's contribution to SAGE's shared settings screen (`:common:ui:settings-screen`). SAGE
owns the screen title, the shared theme, the About rows, the Developer unlock and the Component
library row; this module contributes the sample's own rows and sections, mirrors the app's
preferences and handles its actions.

```kotlin
plugins {
    alias(libs.plugins.sage.kmp)
    alias(libs.plugins.sage.kmp.js)
    alias(libs.plugins.metro)
}
```

## State and contribution

`SettingsState` is the app state behind `SageSettingsState`: `fontChoice`, `simulateDelay`,
`animationScale`, `demoOutcome`, `homeShowsSameContent`, `resetStatus` (`LCE<Unit>`) and
`signedInUser`. `sampleSettingsContribution` is one stable top-level function instance (SAGE
compares `SageSettingsState.contributionOf` by reference) mapping `(SageSettingsContext, SettingsState)`
to `SageSettingsContribution`.

The shared screen renders, in SAGE's fixed order:

1. **Appearance** — SAGE's Theme dropdown, then the app `appearanceRows`: the Font dropdown
   (`FontChoice`).
2. **Account** (app section, only while a User is signed in) — "Signed in as <username>"
   `LabelValueListModel` and a "Sign out" `ButtonListModel` (no confirmation).
3. **Simulation** (app section) — simulate-delay dropdown (`SimulateDelay`), animation-scale
   dropdown (`AnimationScale`), demo-outcome dropdown (`DemoOutcome`), "Home shows same content"
   checkbox and the "Reset demo data" row.
4. **Privacy** — SAGE's "Share usage and crash data" switch, over the caption `SETTINGS_CAPTION_TELEMETRY`.
5. **About** — SAGE's Version and Build date rows from `AppInfo`; the app contributes no About rows.
6. **Developer** (hidden until unlocked by tapping Build date five times) — SAGE's list-item debug
   overlay row, the Component library row (`componentLibrary = true`), then any app developer rows
   (none today).

App rows and section titles use their own ids outside SAGE's `sage.settings.` namespace and never
repeat SAGE's reserved visible titles or labels (`Appearance`, `Privacy`, `About`, `Developer`, `Version`,
`Build date`). Dropdowns are closed sets whose option order mirrors each enum's `entries`; app
dropdown expansion uses `context.expandAction(settingId)`, so all dropdowns share SAGE's
single-open-dropdown rule and the app collapses it with `collapseExpandedDropdown()` after a
selection.

## View model

`SettingsViewModel : SageSettingsViewModel<SettingsState>` owns the Metro `@ViewModelKey` and
passes `GeneralSettingsManager`, `DebugSettingsManager`, `AppInfo`, `sampleSettingsContribution`
the initial app state and a `SageTelemetrySetting` (the Privacy section) to the base:

- The base collects the shared theme (`setting.general.theme`), developer visibility and list-item
  overlay, handles `SageSettingsAction`s (theme, dropdown expansion, build-date taps and the
  Component library row) and emits the Developer snackbars.
- This class collects `fontChoice`, `simulateDelay`, `animationScale`, `demoOutcome` and
  `homeShowsSameContent` from `SampleSettingsManager`, and `IdentityRepository.state` into
  `signedInUser`.
- `FontChoiceSelected`, `SimulateDelaySelected`, `AnimationScaleSelected` and
  `DemoOutcomeSelected` write through `SampleSettingsManager` and collapse the dropdown.
- Each of those, and the Theme, is recorded in Telemetry as `setting_changed` when the value changes. SAGE's base handles
  the Theme row itself, so `sendAction` is overridden to see it.
- `HomeShowsSameContentToggled` writes the inverse of the current value.
- `SignOutClicked` emits `SignOutRequested` (from `:core:repository:api`) and never calls
  `IdentityRepository.signOut()`: the shell maps it to `SampleSignInGateHolder.signOut`, which marks
  the sign-out deliberate so the next Sign in opens Home (on the web the URL is first replaced
  with Home's).
- `ResetDemoDataClicked` runs `DemoDataResetter.reset()` on the disk dispatcher, replaces the row
  with inline progress (`LCE.Loading`), then shows a success/failure snackbar on the main
  dispatcher. The loading guard is set synchronously, so a double tap cannot start a parallel reset.
- `SageSettingsEvent.OpenComponentLibrary` is passed through `uiEvents` to the shell, which maps it
  onto the `component-library` route.

## Strings

`SampleStringId` covers the app's own rows and sections (font, Simulation, Account, reset
label/caption/snackbars). SAGE's shared settings titles, section headers, Theme options, About
labels, Developer rows and snackbars use `SageSettingsStringId`, merged into `SampleStringProvider`
from `SageSettingsStrings.english`.

## Dependencies

| Dependency | Why |
|---|---|
| `:core:settings` (`api`) | Preferences, `DemoDataResetter`, delay seam, shared settings managers |
| `:core:telemetry` (`api`) | The consent behind the Privacy switch, and `setting_changed` |
| `:core:repository:api` (`api`) | `User`, `IdentityRepository`, `SignOutRequested` |
| `metrox-viewmodel` (`api`) | `@ViewModelKey` |
| SAGE `:common:ui:settings-screen` (`api`) | Shared settings state, contribution API and ViewModel base exposed in this module's public API |
| SAGE `list`, `appcomm`, `appinfo`, `analytics`, `logging`, `ui.components`, `ui.strings` | State/models, actions, `AppInfo`, analytics |

## Tests

`SettingsContributionTest` (section order, app rows in their slots, reserved-title discipline,
dropdown labels/selection/expansion, Account visibility, reset row states, Component library in the
Developer section, no duplicate ids) and `SettingsViewModelTest` (mirroring, theme flow and write
through the shared key, app writes, Telemetry consent and setting changes, expansion toggling, reset success/failure and the double-tap
guard, identity/sign-out, Component library event, Developer unlock). Fixtures live in
`SettingsTestFixtures.kt`.

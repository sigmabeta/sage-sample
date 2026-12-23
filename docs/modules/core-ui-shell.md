# `:core:ui:shell`

The composition root and Compose/Voyager navigation host shared by every app. It owns everything
that would otherwise be duplicated between `:apps:android`, `:apps:jvm` and `:apps:js`; an app keeps
only its entry point, Metro graph/bindings, storage and platform seams.

```kotlin
plugins {
    alias(libs.plugins.sage.kmp)
    alias(libs.plugins.sage.kmp.js)
    alias(libs.plugins.sage.compose.kmp)
}
```

Sources live in `src/commonMain/kotlin` so every target compiles them; the desktop-only
`GeneratedBitmapPreview` is in `src/jvmMain` because the AndroidX `@Preview` artifact is not a JS
dependency. `jvmTest` holds the shared shell tests.

## Public API

| File | Role |
|---|---|
| `SampleApp.kt` | Composition root: selects `SampleTheme(darkTheme, fontFamily)` from `GeneralSettingsManager.getThemeMode()` and `SampleSettingsManager.fontChoice`, provides `LocalAnimationScale`, the deep-link source, browser navigation and lifecycle owner, renders the Sign-in gate. |
| `SampleSignInGateHost.kt` | Blank while Checking, Login while Signed out (own root `Navigator` on SAGE's `SageNavScaffold` + centred `SageTopBar` with `TopBarLeading.None`, no tabs or rail), and the `key(user.id)` `SampleNavHost` while Signed in. Back while gated falls through to the host. Feeds the screen on display to `ScreenViewRecorder`: the only place that records `screen_view`. |
| `SampleSignInGateHolder.kt` | Holds `:core:nav`'s gate: `observeIdentityAndGatedDeepLinks` follows `IdentityRepository.state` and takes deep links off the source while gated (deciding against the current gate in the same update that records the link), records the shell's route, saves the route to restore as a `SampleRouteUrl` string, and `signOut(browser)` (a deliberate sign-out restores Home; with a browser bridge the URL is first replaced with Home's). A feature's `SignOutRequested` reaches it through `handleEffect`. |
| `SampleNavHost.kt` | SAGE's `SageTabShell` with the sample's tabs and `ShellTopBarOptions` (only while Signed in; reports its route to the gate, opens on the gate's restore route and applies native deep links through the shell navigator). Translates feature `SageEvent`s via `SampleNavAction` and shows snackbars through SAGE's `showSageSnackbar`. |
| `SampleScreens.kt` | One Voyager `Screen` per destination, resolving its own view model with `metroViewModel<...>()`; the shared `SampleListScreen` renders title, adaptive layout and lifecycle. `SearchScreen` implements SAGE's `ShellChromeScreen` to hide the top bar; `SettingsScreen` implements SAGE's `TablessScreen` and renders `SageSettingsContent` with the app's title report, lifecycle and `uiEvents` (mapping `SageSettingsEvent.OpenComponentLibrary` onto the `component-library` route via `settingsNavEvent`); `ContentDetailScreen` stores its ID/artwork as wire strings because Voyager writes Screens into the Activity saved state as `java.io.Serializable`. |
| `SampleTabs.kt` | The Home/Browse/Search `ShellTab` definitions (label from `SampleStringId`, `screenFor` roots), the navigator holder the app effects use, and `screenFor`. Tab stacks, re-entry, transitions, Back and chrome are SAGE's `:common:ui:tab-shell`. |
| `SampleShellRoute.kt` | Maps `SampleRoute` ↔ SAGE's `ShellTarget` and encodes/decodes shell targets through `SampleRouteUrl` for the browser bridge. |
| `SampleTelemetryScreens.kt` | The Telemetry name of each `SampleDestination`. |
| `SampleNavEffects.kt` | `LocalSampleNavEffects`: forwards a feature `SageEvent` into the app; errors when no host provides it. |
| `SampleTitleBarSink.kt` | Width-class, in-shell and title-sink locals, plus `SampleScreenTitle` (SAGE's `ReportShellTitle` inside the shell, the Login surface's sink outside it). |
| `SampleDeepLink.kt` | Native deep-link seam: `SampleDeepLinkSource` (a pending `ShellTarget` + `consume`), the shared `MutableSampleDeepLinkSource` an Android/desktop host offers a decoded target to, and `LocalSampleDeepLinkSource`. Null on web. |
| `jvmMain/GeneratedBitmapPreview.kt` | Desktop `@Preview` harness for `:common:images-coil` (SAGE) placeholder art. |

## Platform seams

`SampleApp` takes the client's `identityRepository`, the graph's `screenViews` recorder, the app's
`settingsManager` and the shared `generalSettingsManager` (all required), then platform-specific values with preview-safe defaults:

| Parameter | Android | Desktop / Web |
|---|---|---|
| `interFontFamily` | `res/font` OTF family | classpath `fonts/` OTF family (desktop); default family (web) |
| `LocalShellPlatformBack` (SAGE) | Android default (`BackHandler`) | `DesktopShellPlatformBack` (Escape/Backspace + mouse back) provided by `Main` / `WebPlatformBack` (Escape) provided by `JsMain` |
| `screenLifecycleOwner` | `null` → activity lifecycle | `rememberWindowFocusLifecycleOwner()` (desktop); composition owner on web |
| `browserNavigation` | `null` | `null` (desktop) / `BrowserHistoryBridge<ShellTarget>` (web) provided as `LocalShellBrowserNavigation` |
| `deepLinkSource` | `MainActivity.deepLinks` (offered by that Activity's intents) | `MutableSampleDeepLinkSource` from the launch argument (desktop) / `null` (web) |

`onOuterBack` is the policy's `Outer` branch: Android supplies `finish()`, desktop leaves it empty.
`generalSettingsManager` drives the live theme (`setting.general.theme`); `settingsManager` drives
the font and animation scale; `identityRepository` drives the gate. Per-screen view-model stores
and the foreground `Resume`/`Pause` pair come from SAGE's
`:common:ui:voyager`: the tabs and the Login surface wrap every screen in `WithPerScreenViewModelStore`
(a passthrough on Android, a `ScreenModel`-held store on desktop and web), `SampleApp` provides
`screenLifecycleOwner` as `LocalScreenLifecycleOwner`, and `SampleListScreen` runs
`ScreenLifecycleEffect`.

## Dependencies

Re-exported (`api`), because the apps consume these through the shell: `:core:nav`,
`:core:models:api`, `:core:strings:api`, `:core:viewmodel`, `:core:settings`, `:core:telemetry`,
`:core:ui:components:api`, `:core:ui:theme:api`, `:common:images-coil` (SAGE), SAGE's
`:common:ui:tab-shell` (which re-exports nav-scaffold and web-shell) and every `:features:*` module
(`:features:login` included) so every app graph sees the contributed view models.

Internal: SAGE `list`, `appcomm`, `ui.components`, `ui.settingsScreen`, `ui.iconsReal`,
`ui.listScreens`, `ui.voyager`, `ui.searchScreen`, Metro's Compose resolver (`metrox-viewmodel-compose`),
`androidx.lifecycle.runtimeCompose`, Voyager navigator/screenmodel and coroutines. The desktop
`jvmMain` source set adds `coil-compose` and compile-only JetBrains `ui-tooling-preview` for the
preview harness; the Android target adds the AndroidX BOM and compile-only preview artifact.
Test-only: JUnit 4 and `kotlinx-coroutines-test`.

## Tests

`jvmTest` holds:

- `SampleTabsTest` — every destination maps to a screen that keeps it; top-level roots are distinct
  and stable.
- `SampleTelemetryScreensTest` — every destination's Telemetry name, pinned.
- `SettingsShellWiringTest` — Settings is the tabless screen for its destination; the shared
  Component library event maps to the component-library route and other events pass through.
- `SampleShellRouteTest` — `SampleRoute` ↔ `ShellTarget` mapping (including Content detail IDs and
  unknown keys/screens) and URL codec round trip through shell targets.
- `SampleDeepLinkSourceTest` — a pending native target is consumed once, a plain launch leaves it
  alone, a later link replaces it, and a consumed target can be offered again.
- `SampleSignInGateHolderTest` — the surface follows identity without a blank frame; gated deep
  links are held and consumed, including one racing the startup check to Signed in; losing the
  Session restores the shell's route; `signOut` restores Home (and rewrites the web URL first); the
  saver round trip.
- `AnimationScaleDefaultsTest` — renderer fallback matches the settings default multiplier and 1x
  is the authored speed.
- `ContentDetailScreenSerializationTest` — Content detail screens (including not-found) survive
  Voyager's `java.io.Serializable` saved-state round trip.

The pure policy tests stay in `:core:nav`; the shell's own Back/chrome/tab-reentry policy and
Compose UI tests live in SAGE's `:common:ui:tab-shell` and `:common:ui:nav-scaffold`.

## Module facts

- **Plugins:** `sage.kmp` + `sage.kmp.js` + `sage.compose.kmp`
- **Targets:** Android + JVM, plus JS under `-Psage.js`
- **Source sets:** `src/commonMain/kotlin` (host and `SampleApp`), `src/jvmMain/kotlin`
  (`GeneratedBitmapPreview`), `src/jvmTest/kotlin`
- **Consumers:** `:apps:android`, `:apps:jvm`, `:apps:js`; `:uitest` renders `SampleApp`'s shell
  over its fake graph

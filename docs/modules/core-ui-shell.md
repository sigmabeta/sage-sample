# `:core:ui:shell`

The composition root and Compose/Voyager navigation host shared by every app. It owns everything
that would otherwise be duplicated between `:apps:android` and `:apps:jvm`; an app keeps only its
entry point, Metro graph/bindings, storage and platform seams.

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
| `SampleApp.kt` | Composition root: selects `SampleTheme(darkTheme, fontFamily)` from the persisted settings, installs the platform seams as composition locals, renders the Sign-in gate. |
| `SampleSignInGateHost.kt` | Blank while Checking, Login (own root `Navigator`, centred title, no tabs or hamburger) while Signed out, and the `key(user.id)` `SampleNavHost` while Signed in. |
| `SampleSignInGateHolder.kt` | Holds the `:core:nav` gate: `observeIdentityAndGatedDeepLinks` follows `IdentityRepository.state` and takes deep links off the source while gated (deciding against the current gate in the same update that records the link), records the shell's route, saves the route to restore as a `SampleRouteUrl` string, and `signOut(browser)` (a deliberate sign-out restores Home; with a browser bridge the URL is first replaced with Home's). A feature's `SignOutRequested` reaches it through `handleEffect`. |
| `SampleNavHost.kt` | SAGE's `SageTabShell` with the sample's tabs and `ShellTopBarOptions` (only while Signed in; reports its route to the gate, opens on the gate's restore route and applies native deep links through the shell navigator). |
| `SampleScreens.kt` | One Voyager `Screen` per destination, resolving its own view model with `metroViewModel<...>()`; the shared `SampleListScreen` renders title, layout and lifecycle. `SearchScreen` implements SAGE's `ShellChromeScreen` to hide the top bar; `ContentDetailScreen` stores its ID/artwork as wire strings because Voyager writes Screens into the Activity saved state as `java.io.Serializable`. |
| `SampleTabs.kt` | The Home/Browse/Search `ShellTab` definitions (label from `SampleStringId`, `screenFor` roots), the navigator holder the app effects use, and `screenFor`. Tab stacks, re-entry, transitions, Back and chrome are SAGE's `:common:ui:tab-shell`. |
| `SampleShellRoute.kt` | Maps `SampleRoute` ↔ SAGE's `ShellTarget` and encodes/decodes shell targets through `SampleRouteUrl` for the browser bridge. |
| `SampleNavEffects.kt` | `LocalSampleNavEffects`: forwards a feature `SageEvent` into the app. |
| `SampleTitleBarSink.kt` | Width-class, in-shell and title-sink locals, plus `SampleScreenTitle` (SAGE's `ReportShellTitle` inside the shell, the Login surface's sink outside it). |
| `SampleDeepLink.kt` | Native deep-link seam: `SampleDeepLinkSource` (a pending `ShellTarget` + `consume`) and the shared `MutableSampleDeepLinkSource` an Android/desktop host offers a decoded target to. Null on web. |
| `jvmMain/GeneratedBitmapPreview.kt` | Desktop `@Preview` harness for `:common:images-coil` (SAGE) placeholder art. |

## Platform seams

`SampleApp` takes platform-specific values, all with preview-safe defaults:

| Parameter | Android | Desktop / Web |
|---|---|---|
| `identityRepository` (required) | graph's `IdentityRepository` (demo) | graph's `IdentityRepository` (demo on desktop, `RemoteIdentityRepository` on web) |
| `interFontFamily` | `res/font` OTF family | classpath `fonts/` OTF family (desktop); default family (web) |
| `LocalShellPlatformBack` (SAGE) | Android default (`BackHandler`) | `DesktopShellPlatformBack` (Escape/Backspace + mouse back) provided by `Main` / `WebPlatformBack` (Escape) provided by `JsMain` |
| `screenLifecycleOwner` | `null` → activity lifecycle | `rememberWindowFocusLifecycleOwner()` (desktop); composition owner on web |
| `browserNavigation` | `null` | `null` (desktop) / `BrowserHistoryBridge<ShellTarget>` (web) provided as `LocalShellBrowserNavigation` |
| `deepLinkSource` | `MainActivity.deepLinks` (offered by that Activity's intents) | `MutableSampleDeepLinkSource` from the launch argument (desktop) / `null` (web) |

`onOuterBack` is the policy's `Outer` branch: Android supplies `finish()`, desktop leaves it empty.

Per-screen view-model stores and the foreground `Resume`/`Pause` pair come from SAGE's
`:common:ui:voyager`: the tabs and the Login surface wrap every screen in `WithPerScreenViewModelStore`
(a passthrough on Android, a `ScreenModel`-held store on desktop and web), `SampleApp` provides
`screenLifecycleOwner` as `LocalScreenLifecycleOwner`, and `SampleListScreen` runs `ScreenLifecycleEffect`.

## Dependencies

Re-exported (`api`), because the apps consume these through the shell: `:core:nav`,
`:core:models:api`, `:core:strings:api`, `:core:viewmodel`, `:core:settings`,
`:core:ui:components:api`, `:core:ui:theme:api`, `:common:images-coil` (SAGE), SAGE's
`:common:ui:tab-shell` (which re-exports nav-scaffold and web-shell) and every `:features:*` module
(`:features:login` included)
(so every app graph sees the contributed view models). Internal: SAGE `list`, `appcomm`,
`ui.components`, `ui.iconsReal`, `ui.listScreens`, `ui.voyager`, `ui.searchScreen`, Metro's Compose
resolver, Voyager navigator/screenmodel, lifecycle-runtime-compose and coroutines. The
desktop `jvmMain` source set adds `coil-compose` and the JetBrains `ui-tooling-preview` for the
preview harness; the Android target uses the AndroidX BOM + preview artifact.

## Tests

`jvmTest` holds the shared `SampleTabsTest` (every destination mapped to a screen, top-level roots
distinct and stable), `SampleShellRouteTest` (the `SampleRoute` ↔ `ShellTarget` mapping and URL
codec round trip), `SampleDeepLinkSourceTest` (a pending native target is consumed once and a
plain launch leaves it alone), `SnackbarDurationTest` (a plain snackbar is short, one with an
action indefinite), `SampleSignInGateHolderTest` (the surface follows identity, gated deep links
are held and consumed — including one racing the startup check to Signed in, which is left for the
shell rather than dropped — a 401 restores the shell's route, `signOut` restores Home, the saver
round trip), `AnimationScaleDefaultsTest`, and `ContentDetailScreenSerializationTest` (the Content
detail Screen survives Voyager's `java.io.Serializable` saved-state round trip). The pure policy
tests stay in `:core:nav`; the shell's own policy and Compose UI tests live in SAGE's
`:common:ui:tab-shell` and `:common:ui:nav-scaffold`.

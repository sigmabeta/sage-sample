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
| `SampleNavHost.kt` | `TabNavigator` shell (only while Signed in; reports its route to the gate and opens on the gate's restore route): tab switching (leaves the outgoing stack alone, marks it to reopen at root), pushed screens, width class, chrome reset, Back application. |
| `SampleScreens.kt` | One Voyager `Screen` per destination, resolving its own view model with `metroViewModel<...>()`; the shared `SampleListScreen` renders title, layout and lifecycle. `ContentDetailScreen` stores its ID/artwork as wire strings because Voyager writes Screens into the Activity saved state as `java.io.Serializable`. |
| `SampleTabs.kt` | Home/Browse/Search tabs with retained inner `Navigator`s, SAGE's tab-switch transition between them (`SampleCurrentTab`) and its push/pop transition inside each tab, the per-tab navigator saver that reopens a left tab at its root, active-tab registration, the shared Back local, and `screenFor`. |
| `SampleNavEffects.kt` | `LocalSampleNavEffects`: forwards a feature `SageEvent` into the app. |
| `SampleNavScaffold.kt` | Bottom bar vs. rail by width class (the rail pads its own start edge; the content gets the remaining side insets as SAGE's `LocalListSideInsets`); SAGE's `SageTopBar` with the title/leading affordance from the active screen's SAGE title state, collapsing on scroll and re-expanding on every route change. |
| `SampleChrome.kt` | Compose state: `SampleChromeController`, title-bar/width/chrome locals. Policy lives in `:core:nav`. |
| `SamplePlatformBack.kt` | `SamplePlatformBack` seam + `SampleSystemBack`; the app supplies the platform input. |
| `SampleBrowserNavigation.kt` | Browser-history seam: typealiases of SAGE's `BrowserNavigation<SampleRoute>` / `ShellNavigation<SampleRoute>`; the shell reports `SampleRoute`s and accepts deep links/`popstate` through them. Null on Android/desktop. |
| `SampleDeepLink.kt` | Native deep-link seam: `SampleDeepLinkSource` (a pending route + `consume`) and the shared `MutableSampleDeepLinkSource` an Android/desktop host offers a decoded route to. Null on web. |
| `jvmMain/GeneratedBitmapPreview.kt` | Desktop `@Preview` harness for `:common:images-coil` (SAGE) placeholder art. |

## Platform seams

`SampleApp` takes platform-specific values, all with preview-safe defaults:

| Parameter | Android | Desktop / Web |
|---|---|---|
| `identityRepository` (required) | graph's `IdentityRepository` (demo) | graph's `IdentityRepository` (demo on desktop, `RemoteIdentityRepository` on web) |
| `interFontFamily` | `res/font` OTF family | classpath `fonts/` OTF family (desktop); default family (web) |
| `platformBack` | `AndroidPlatformBack` (`BackHandler`) | `DesktopPlatformBack` (Escape/Backspace + mouse back) / `WebPlatformBack` (Escape) |
| `screenLifecycleOwner` | `null` → activity lifecycle | `rememberWindowFocusLifecycleOwner()` (desktop); composition owner on web |
| `browserNavigation` | `null` | `null` (desktop) / `BrowserHistoryBridge` (web) |
| `deepLinkSource` | `MainActivity.deepLinks` (offered by that Activity's intents) | `MutableSampleDeepLinkSource` from the launch argument (desktop) / `null` (web) |

`onOuterBack` is the policy's `Outer` branch: Android supplies `finish()`, desktop leaves it empty.

Per-screen view-model stores and the foreground `Resume`/`Pause` pair come from SAGE's
`:common:ui:voyager`: the tabs and the Login surface wrap every screen in `WithPerScreenViewModelStore`
(a passthrough on Android, a `ScreenModel`-held store on desktop and web), `SampleApp` provides
`screenLifecycleOwner` as `LocalScreenLifecycleOwner`, and `SampleListScreen` runs `ScreenLifecycleEffect`.

## Dependencies

Re-exported (`api`), because the apps consume these through the shell: `:core:nav`,
`:core:models:api`, `:core:strings:api`, `:core:viewmodel`, `:core:settings`,
`:core:ui:components:api`, `:core:ui:theme:api`, `:common:images-coil` (SAGE), and every `:features:*` module
(`:features:login` included)
(so every app graph sees the contributed view models). Internal: SAGE `list`, `appcomm`,
`ui.components`, `ui.iconsReal`, `ui.listScreens`, `ui.voyager`, Metro's Compose resolver, Voyager
navigator/screenmodel/tab-navigator/transitions, lifecycle-runtime-compose and coroutines. The
desktop `jvmMain` source set adds `coil-compose` and the JetBrains `ui-tooling-preview` for the
preview harness; the Android target uses the AndroidX BOM + preview artifact.

## Tests

`jvmTest` holds the shared `SampleChromeTest` (chrome defaults/reset), `SampleTabsTest` (stable
tab roots, one tab per top-level destination, every destination mapped to a screen, and the pending
root reset a tab switch leaves behind), `SampleDeepLinkSourceTest` (a pending native route is
consumed once and a plain launch leaves it alone), `ScreenDirectionTest` (only a Voyager pop runs SAGE's push/pop transition backwards), `SnackbarDurationTest` (a plain snackbar is short, one with an action indefinite), `ListSideInsetsTest` (lists clear only the end edge beside the rail, both sides without it), `SampleSignInGateHolderTest` (the surface
follows identity, gated deep links are held and consumed — including one racing the startup check
to Signed in, which is left for the shell rather than dropped — a 401 restores the shell's route,
`signOut` restores Home, the saver round trip), and `ContentDetailScreenSerializationTest` (the
Content detail Screen survives Voyager's `java.io.Serializable` saved-state round trip). The pure
policy tests stay in `:core:nav`; desktop-only Back-key tests stay in `:apps:jvm`.

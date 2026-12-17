# `:core:nav`

The navigation shell's pure policy and URL codec, shared by every app.

```kotlin
plugins {
    alias(libs.plugins.sage.kmp)
    alias(libs.plugins.sage.kmp.js)
}
```

The Android and desktop apps used to carry identical copies of the destinations, route mapping, Back
policy, layout selection, top-bar derivation, tab keys and screen keys — plus duplicate tests. Those
decisions live here now; the Compose/Voyager host stays app-side.

## What lives here

| File | Contents |
|---|---|
| `SampleDestination.kt` | Every destination: `destName`, `SampleStringId` label, icon, top-level flag, `fromRoute`, `topLevel`. |
| `SampleNavAction.kt` | `SampleNavAction` (`ShowTopLevel` / `Push` / `Pop` / `SignOut`) and `navActionFor(SageEvent)`. |
| `SampleScreenKeys.kt` | `contentDetailScreenKey(contentId)`. |
| `SampleRoute.kt` | `SampleRoute` (tab + screen + optional content id) and `SampleRouteUrl` encode/decode over SAGE's `RouteUrlCodec<SampleRoute>`, with one rule per destination and a Home canonicalisation hook for tab-less links. |
| `SampleDeepLink.kt` | `SampleDeepLink.routeFor(value)`: `sagesample://` links (authority = first route segment) and bare paths, through SAGE's `DeepLinkParser` over the same codec. |
| `SampleSignInGate.kt` | The Sign-in gate: `SampleGateSurface` (`Blank` / `Login` / `Shell(user)`) and the immutable `SampleSignInGate` (`onIdentity`, `onRouteRequested`, `onShellRoute`, `onSignOutRequested`, `onRouteRestored`, `routeToRestore`), plus `gateBackFallsThroughToHost`. |

## What stays out of `:core:nav`

Compose and Voyager specifics that are genuinely host code now live in `:core:ui:shell`, shared by
every app, on SAGE's `:common:ui:tab-shell` and `:common:ui:nav-scaffold`:

- `SampleTabs` (`ShellTab` definitions, roots, navigator holder), `SampleShellRoute` (`SampleRoute`
  ↔ `ShellTarget` mapping and browser URL codec).
- `SampleNavHost` (SAGE's `SageTabShell`), `SampleScreens`, `SampleNavEffects`,
  `SampleTitleBarSink` (Compose state).
- Platform Back (Android `BackHandler`, desktop key handling) enters SAGE's
  `LocalShellPlatformBack`; the app supplies the implementation.

Navigation labels are **not** host code: `SampleDestination.label` is a `SampleStringId`, and each
app resolves it through the shared `StringProvider`.

## Tests

`SampleDestinationTest`, `SampleNavActionTest`, and `SampleContentDetailScreenKeyTest` pin the
app's destination and navigation-intent policy, plus `SampleRouteUrlTest`, which pins `/home`,
`/browse/list-items`, `/home/content-detail/{id}`, tab-less short links, trailing slashes, empty
segments, query/fragment ignoring, invalid IDs, canonical round trips, and malformed paths, and
`SampleDeepLinkTest`, which pins the native `sagesample://` form, case-insensitive schemes, trimmed
whitespace, bare launch-argument paths, rejected schemes/routes, invalid IDs and a canonical round
trip. `SampleSignInGateTest`
pins one surface per identity state, the route kept while gated (latest wins), the route a lost
Session restores, Home after a deliberate sign-out or a different User, and Back falling through
while gated. The shell's own Back, chrome, tab-reentry and route policy is tested in SAGE's
`:common:ui:tab-shell`; the app-side `SampleShellRouteTest`/`SampleTabsTest` live in
`:core:ui:shell`, and the apps keep only their platform tests.

## Module facts

- **Plugin:** `sage.kmp` + `sage.kmp.js` (pure Kotlin, no Compose)
- **Source sets:** `src/commonMain/kotlin`, tests in `src/jvmTest/kotlin`
- **Dependencies:** `:core:models:api`, `:core:strings:api`, `:core:repository:api` (`IdentityState`,
  `User`), SAGE `nav`, `route-url`, `appcomm`, `list`,
  `ui.components` and `ui.iconsApi` (all `api`).
- **Consumers:** `:apps:android`, `:apps:jvm`, `:apps:js` (the server does not navigate).

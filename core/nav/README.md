# `:core:nav`

The navigation shell's pure policy and URL codec, shared by every app: destinations, route mapping,
Back and Sign-in gate policy, layout/top-bar derivation and screen keys. Compose/Voyager hosting
lives in `:core:ui:shell`; this module stays pure Kotlin so it is testable without Compose and
compiles for the browser too.

```kotlin
plugins {
    alias(libs.plugins.sage.kmp)
    alias(libs.plugins.sage.kmp.js)
}
```

## What lives here

| File | Contents |
|---|---|
| `SampleDestination.kt` | Every destination (`RouteDescriptor`): `destName`, `SampleStringId` label, `Icon`, top-level flag, `argType`, `fromRoute`, `topLevel`. `CONTENT_DETAIL` matches its prefix plus any child route, including malformed ones. |
| `SampleNavAction.kt` | `SampleNavAction` (`ShowTopLevel`, `Push(destination, contentId, artworkSize)`, `Pop`, `SignOut`) and `navActionFor(SageEvent)`. |
| `SampleScreenKeys.kt` | `contentDetailScreenKey(contentId)` — embeds the full ID (or `none` for not-found) so each detail gets its own Voyager screen/ViewModel store. |
| `SampleRoute.kt` | `SampleRoute(tab, screen, contentId)` with validation, `isRoot`, `HOME`, and `SampleRouteUrl` encode/decode. |
| `SampleDeepLink.kt` | `SampleDeepLink.SCHEME = "sagesample"` and `routeFor(value)`: custom-scheme links (authority = first segment) and bare paths, decoded by `SampleRouteUrl`. |
| `SampleSignInGate.kt` | The Sign-in gate as an immutable value: `SampleGateSurface` (`Blank` / `Login` / `Shell(user)`), `SampleSignInGate` (`onIdentity`, `onRouteRequested`, `onShellRoute`, `onSignOutRequested`, `onRouteRestored`, `routeToRestore`), and `gateBackFallsThroughToHost`. |

`SampleDestination.label` is a `SampleStringId`; each app resolves it through the shared
`StringProvider`. `navActionFor` translates `SageEvent.NavigateTo`, `NavigateSingleTopLevel` and
`NavigateBack`, plus the sample's `SignOutRequested`, into a shell action. Unknown routes and other
events return `null` and are ignored rather than crashing. A top-level destination selects its tab;
anything else is pushed onto the active tab. Content detail routes also decode their optional
`ContentArtworkSize` into `Push.artworkSize`.

## What stays out of `:core:nav`

Compose and Voyager specifics that are host code live in `:core:ui:shell`, shared by every app on
SAGE's `:common:ui:tab-shell` and `:common:ui:nav-scaffold`:

- `SampleTabs` (`ShellTab` definitions, roots, navigator holder), `SampleShellRoute` (`SampleRoute`
  ↔ `ShellTarget` mapping and browser URL codec).
- `SampleNavHost` (SAGE's `SageTabShell`), `SampleScreens`, `SampleNavEffects`,
  `SampleTitleBarSink`, `SampleSignInGateHolder`/`Host` (Compose state and hosts).
- Platform Back (Android `BackHandler`, desktop key handling) enters SAGE's
  `LocalShellPlatformBack`; the app supplies the implementation.

## Route formats

| Form | Example |
|---|---|
| Native deep link | `sagesample://browse/list-items` (bare paths are accepted too) |
| Canonical URL | `/home`, `/browse/list-items`, `/home/content-detail/list-items:7`, `/settings` |
| Short link (canonicalized to Home on load) | `/settings`, `/content-detail/{id}` |

An invalid content ID segment decodes to a null `contentId` (the not-found state) rather than
failing the whole route. A deliberate Sign out restores Home on the next Sign in; losing the Session
keeps the route the shell last reported; another User never inherits the previous User's route.

## Tests

- `SampleDestinationTest` — destination labels, routes, top-level set and `fromRoute`.
- `SampleNavActionTest` — each navigation event's action, top-level vs push, Content detail ID and
  artwork size, `Pop`, `SignOut`, ignored events and unknown routes.
- `SampleContentDetailScreenKeyTest` — per-ID and not-found screen keys.
- `SampleRouteUrlTest` — canonical URLs, short links, tab-less pushes, round trips and malformed
  paths.
- `SampleDeepLinkTest` — `sagesample://` links, bare launch-argument paths, rejected schemes and
  routes, canonical round trip.
- `SampleSignInGateTest` — one surface per identity state, gated routes (latest wins), route restore
  after a lost Session, Home after deliberate Sign out or a different User, Back falling through
  while gated.

The shell's own Back, chrome, tab-reentry and route policy is tested in SAGE's
`:common:ui:tab-shell`; the sample's shell tests live in `:core:ui:shell`, and apps keep only their
platform tests.

## Module facts

- **Plugins:** `sage.kmp` + `sage.kmp.js` (pure Kotlin, no Compose)
- **Targets:** Android + JVM, plus JS under `-Psage.js`
- **Source sets:** `src/commonMain/kotlin`, tests in `src/jvmTest/kotlin`
- **Dependencies (all `api`):** `:core:models:api`, `:core:strings:api`, `:core:repository:api`
  (`IdentityState`, `User`, `SignOutRequested`), SAGE `nav`, `appcomm`, `list`, `ui.components`,
  `ui.iconsApi`
- **Consumers:** `:core:ui:shell` and every app; the server does not navigate

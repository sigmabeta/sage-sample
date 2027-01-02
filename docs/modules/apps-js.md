# `:apps:js`

The Kotlin/JS browser application — the web twin of `:apps:android` and `:apps:jvm`. It mounts the
same `SampleApp` shell in a `ComposeViewport`, persists settings in `window.localStorage`, and gets
its data from `:apps:server` through `:core:repository:remote`.

The module is gated behind `-Psage.js=true` (see `settings.gradle.kts`), together with the JS
variants of every shared `sage.kmp` module.

## Plugins and target

```kotlin
plugins {
    kotlin("multiplatform")              // single JS target
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.metro)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
}
```

The module applies SAGE's `sage.js.app` (the raw multiplatform plugin, not `sage.kmp`, which would add JVM + Android
targets a single-target executable does not want), configured by `sageJsApp { outputFileName = "sage-sample.js"; ... }`. It
sets up the browser executable, ktlint/detekt over `jsMain` and `generateWebBuildInfo`; webpack bundles it into `build/dist/js/<mode>Executable/`.

The Kotlin/JS toolchain uses the system Node 22 + Yarn 1.x (the root build applies SAGE's
`gradle/js-toolchain.gradle.kts`, which disables the plugin's download so it cannot add project repositories under
`FAIL_ON_PROJECT_REPOS`).

## Entry point and wiring

| File | Role |
|---|---|
| `JsMain.kt` | Makes the logger, puts up SAGE's browser crash listeners, builds `WebSampleAppGraph` with that logger and starts Telemetry; then wires Escape→Back (SAGE's `installEscapeListener` plus `WebPlatformBack` provided through `LocalShellPlatformBack`) and arrow-key focus (`arrowKeyFocus`), removes the splash (`removeSplashElement`), passes the graph's `ListItemOverlayProvider` to `ProvideSampleText` (which collects the overlay flow), and mounts `SampleApp` in `ComposeViewport`. It provides `LocalForceFakeImages = true`, so generated art renders directly instead of through Coil. |
| `di/WebSampleAppGraph.kt` | `@DependencyGraph(AppScope::class, bindingContainers = [AllDefaultDispatcherBindings, AppScopeBindings]) : ViewModelGraph` (browser dispatchers and the app scope come from SAGE); exposes `settingsManager`, `generalSettingsManager`, `debugSettingsManager`, `listItemOverlayProvider`, `stringProvider`, `browserNavigation`, `identityRepository` (the Sign-in gate's seam), `screenViewRecorder`, `telemetryReporter`, `telemetryConsent` and `appScope`. The shared settings managers and overlay provider come from `:core:settings`' `SettingsManagerBindings`. |
| `di/WebSampleBindings.kt` | `@BindingContainer @ContributesTo(AppScope)`: `AppInfo` from generated `WebBuildInfo`, SAGE's `LocalStorageStorage` (no key prefix), Ktor `HttpClient` + `SampleApiClient` (same-origin only: `window.location.origin`), SAGE's `BrowserHistoryBridge<ShellTarget>` (state tag `sagesample`) over `encodeShellTarget`/`decodeShellTarget` (the `SampleRouteUrl` codec mapped to `ShellTarget`): `pushState`/`replaceState`, `popstate` drives the shell navigator, Back delegation when an app entry exists behind the current URL. |
| `di/WebTelemetryBindings.kt` | The browser's `SampleTelemetryPlatform`: its own Ktor `Js` client, and a queue in memory. |
| `ui/WebPlatformBack.kt` | Escape (outside text fields) → SAGE's `ShellPlatformBack`, which runs the shared Back policy. |
| `src/jsMain/resources/index.html` | SPA shell; `<base href="/">` keeps assets at the site root for deep links; shows the splash (the icon and app name on the theme's background) until `JsMain` removes it; loads `build-info.js` and `telemetry-config.js` before the bundle. |
| `src/jsMain/resources/sage-sample-icon.svg` | The web app's icon, used by the splash and as the favicon. |

`generateWebBuildInfo` (from `sage.js.app`) writes the build identity (the build's version — a release's tag, a nightly's
date, or `0.0.0-dev` — plus branch and commit time) for the Settings About rows into `build-info.js`, which ships next to `index.html`. The generated
`WebBuildInfo.kt` reads it at runtime and is the same for every commit, so the compile and webpack stay cacheable.
`checkWebIndexHtml` fails the build if `index.html` doesn't load `build-info.js` before `sage-sample.js`. The version is the same
name and code as Android and desktop, with the web platform digit. Without git, or with no reachable tag, it falls
back to SAGE's dev version, `0.0.0-dev` with code 1, and branch `web` (`sageJsApp { fallbackBranch }`).

## Browser URLs

`:core:nav` owns the pure `SampleRoute`/`SampleRouteUrl` codec. The bridge only writes history and
applies `popstate`; route decoding, tab ownership and canonicalisation are unit-tested on the JVM.
Short links such as `/settings` land on Home and are canonicalised to `/home/settings`.

## Dependencies

| Dependency | Why |
|---|---|
| `:core:ui:shell` (`api` graph) | Same composition root, screens and policy |
| `:core:repository:remote` | HTTP implementations of every repository seam |
| `:core:repository:api` | Route constants, wire DTOs, search seed contract |
| `:common:images-coil` (SAGE), `:core:settings`, `:core:strings:*`, `:core:ui:components:api` | Shared art, preferences, text, renderers |
| Metro (`metrox-viewmodel`, `-compose`) + `androidx.lifecycle.viewmodel` | ViewModel map + per-screen stores |
| Voyager navigator/screenmodel | Same navigation stack as desktop |
| `:core:telemetry`, `okio-fakefilesystem` | Telemetry, and the in-memory file system its queue needs |
| Ktor client core/js/content-negotiation + serialization | JSON API |
| JetBrains Compose runtime/foundation/material3/ui | Compose for Web |

It never depends on `:core:repository:demo`: that module is JVM-only because SAGE's
`StringGenerator` lives in a JVM source set.

## Tests

The module has no JS test target. The pure pieces it depends on are covered on the JVM:
`:core:nav` (URL codec), `:core:repository:remote` (Ktor MockEngine), and `:apps:server`
(the route stack).

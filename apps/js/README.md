# `:apps:js`

The Kotlin/JS browser client. It mounts the shared `SampleApp` shell in a `ComposeViewport`, binds
the HTTP repositories from `:core:repository:remote`, and persists settings in `localStorage`.

```sh
./gradlew :apps:js:jsBrowserDevelopmentExecutableDistribution -Psage.js=true
```

Requires Node 22 + Yarn 1.x on `PATH`; the root build (SAGE's `js-toolchain.gradle.kts`) disables Kotlin's own Node/Yarn download
because `FAIL_ON_PROJECT_REPOS` rejects its project repositories. The module only exists when
`-Psage.js=true` is set.

## Layout

| File | Role |
|---|---|
| `src/jsMain/kotlin/…/JsMain.kt` | Logger, crash listeners, web graph, Telemetry, Escape/arrow-key handling, splash removal, `SampleApp` mount. |
| `…/di/WebSampleAppGraph.kt` | `@DependencyGraph(AppScope::class) : ViewModelGraph`. |
| `…/di/WebSampleBindings.kt` | `AppInfo`, localStorage storage, dispatchers, Ktor client, browser navigation (SAGE's `BrowserHistoryBridge` over `SampleRouteUrl`: `pushState`/`popstate` ↔ `SampleRoute`, Back delegates to `history.back()` when an app entry exists). |
| `…/di/WebTelemetryBindings.kt` | The browser's part of Telemetry: endpoint, device facts, Ktor client, in-memory queue. |
| `…/ui/WebPlatformBack.kt` | Escape (outside text fields) → the shared Back policy. |
| `src/jsMain/resources/index.html` | SPA shell with `<base href="/">`, the splash (icon and app name) and the favicon link. |
| `src/jsMain/resources/sage-sample-icon.svg` | The web app's icon, used by the splash and as the favicon. |
| `webpack.config.d/okio-node-polyfills.js` | `os`/`path`/`fs` fallbacks okio's JS bundle needs. |

`generateWebBuildInfo` writes `build-info.js` (version/branch/commit/time) for Settings > About; `index.html` loads it
before the bundle and the generated `WebBuildInfo` reads it at runtime.

## Tests

No JS test target. The URL codec is tested in `:core:nav`, the HTTP client in
`:core:repository:remote` (Ktor MockEngine), and the server stack in `:apps:server`.

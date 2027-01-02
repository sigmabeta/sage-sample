# `:apps:jvm`

The Compose Desktop application. It reuses the feature modules, the shared renderer suite and SAGE's
common UI, and renders the same `:core:ui:shell` navigation host with desktop-specific platform
seams.

```kotlin
plugins {
    alias(libs.plugins.sage.jvm)          // Kotlin/JVM 25, detekt, ktlint
    alias(libs.plugins.sage.di)           // Metro
    alias(libs.plugins.sage.desktop.app)  // version, DesktopBuildInfo, jpackage version, runtime modules
    alias(libs.plugins.compose.compiler)  // Compose codegen
    alias(libs.plugins.compose.multiplatform) // desktop application DSL
}

sageDesktopApp {
    buildInfoPackage.set("net.sigmabeta.sage.sample.jvm")
    fallbackBranch.set("desktop")
    telemetryEndpoint = true
}
```

`compose.desktop.application` sets `mainClass = net.sigmabeta.sage.sample.jvm.MainKt`, package name
`sage-sample`, and targets deb/rpm/msi/dmg. `sage.desktop.app` fills the bundled runtime with every module
the building JDK can link, so nothing the app reaches only through reflection is missing, and allows
native access, which Skiko needs on Java 25 to load without a warning.

The published packages are built with Compose's release tasks (`packageReleaseDeb`, `packageReleaseRpm`,
`packageReleaseMsi`, `packageReleaseDmg`), which shrink the app with ProGuard; the plain local tasks (`packageDeb`,
`packageRpm`, `packageMsi`, `packageDmg`) package it unshrunk. See [SAGE's releasing doc](../../sage/docs/releasing.md#shrunk-desktop-packages).

## Build info

`sage.desktop.app` generates `DesktopBuildInfo` into the main source set
(`build/generated/desktopBuildInfo`), from git: the build's version name and code — the tag in a
release, the date in a nightly, `0.0.0-dev` in a dev build (desktop platform digit 2) — the
commit's time, the branch and the short commit hash. Each field comes from
an override (`SAGE_DESKTOP_BUILD_*` / `sage.desktop.build.*`), else git, else the fallback
(`fallbackBranch = "desktop"` for the branch). `di/JvmSampleBindings.kt` reads it into `AppInfo` for
Settings' About rows, and `Main.kt` passes that `AppInfo` to the graph. The plugin also versions the jpackage tasks
from the same desktop version,
lazily; the module sets no `packageVersion`. `packageName` is `sage-sample`, and
`sage-sample-nightly` in a nightly so the two installs sit side by side.

The About rows therefore show the version the build's mode gives it (a release's tag, e.g. `3.1.0`), the standard version
code with the desktop digit, the **commit's** time rather than the build's, and the branch the build
came from.

## Icons and splash

`src/main/splash/splash.png` is the launch splash: `sage.desktop.app` packages it as
`resources/splash.png` and passes `-splash:$APPDIR/resources/splash.png` to the packaged launchers,
and `Main` calls SAGE's `CloseSplash()` once the window content composes. The window icon is
`src/main/resources/icons/sage-sample.png` on the classpath, loaded with SAGE's
`rememberWindowIcon`. The installers use `icons/sage-sample.png` on Linux, `.ico` on Windows and
`.icns` on macOS (`nativeDistributions`).

## Entry point and seams

| File | Role |
|---|---|
| `Main.kt` | Creates `JvmSampleAppGraph` with its `AppInfo` from `DesktopBuildInfo` and the endpoint from the generated `TelemetryBuildConfig`, starts Telemetry and crash reporting (`startTelemetry()`), registers `generatedImageLoader` as Coil's singleton, opens the window at the size it was closed with (SAGE's `rememberPersistedWindowState`) and with its icon (`rememberWindowIcon("icons/sage-sample.png")`), closes the launch splash (`CloseSplash()`), and opens the first launch argument that decodes as a `sagesample://` link. Window-level Escape/Backspace handling emits into a `MutableSharedFlow` and runs the shared Back policy once per physical press (SAGE's `BackKeyHandler`); `arrowKeyFocus` makes the arrow keys move focus. |
| `di/JvmSampleAppGraph.kt` | `@DependencyGraph(AppScope::class) : ViewModelGraph`; its factory takes the `AppInfo` and `TelemetryEndpoint`; exposes `settingsManager`, `generalSettingsManager`, `debugSettingsManager`, `listItemOverlayProvider`, `stringProvider`, `storage`, `identityRepository` (passed to `SampleApp` for the Sign-in gate), `screenViewRecorder`, `hatchet` and `SampleTelemetryLaunch`'s accessors. The shared settings managers and overlay provider come from `:core:settings`' `SettingsManagerBindings`. |
| `di/JvmSampleBindings.kt` | `@BindingContainer @ContributesTo(AppScope)`: `TelemetryJvmHatchet`, SAGE's `PropertiesFileStorage` over `settings.properties` (`-Dsage.sample.settingsFile`, else an existing `~/.sage-sample`, else SAGE's per-OS `appDataDir`, via `SampleDesktopPaths`), the identity `SampleDatabase` (`sage-sample.db` beside the settings file), and the `desktopAppInfo()` helper that reads `DesktopBuildInfo` for `Main` (`isDebug` in a dev build); nothing for dispatchers, scope or the string provider (the last is `:core:strings:real`'s `SharedAppBindings`): `JvmSampleAppGraph` lists SAGE's `JvmDispatcherBindings` (main = `Dispatchers.Main`, backed by the Swing artifact) and `AppScopeBindings` (an app-lifetime `CoroutineScope` over a `SupervisorJob`). |
| `di/JvmTelemetryBindings.kt` | The desktop's `SampleTelemetryPlatform` (OkHttp) and `CrashDirectory`: `telemetry/queue.jsonl` and `crashes/` beside the settings file. |
| `ui/WindowDefaults.kt` | The window's default size (1000×800 dp) and its stored keys (`window.width`/`window.height`), handed to SAGE's persisted window state. |

Each app graph lists SAGE's `ViewModelFactoryBindings` for the `MetroViewModelFactory` behind
`metroViewModel()`, so there is no per-app copy.

## Desktop rendering differences

- **Per-screen view models.** Voyager's per-screen `ViewModelStoreOwner` plumbing is Android-only. On
  desktop every screen would share the window's store. The shared shell wraps each screen in SAGE's
  `WithPerScreenViewModelStore` (`:common:ui:voyager`), which off Android keeps a
  `ViewModelStore` per navigator and screen (cleared once a popped screen's closing slide ends), so
  desktop and web need no app-side wrapper.
- **Window focus lifecycle.** SAGE's `rememberWindowFocusLifecycleOwner()` builds a `LifecycleOwner` from window
  focus and `Main` passes it as `screenLifecycleOwner`, so the foreground `Resume`/`Pause` pair follows
  focus exactly as Android follows the activity.
- **Back keys.** `Main` feeds Escape/Backspace (SAGE's `BackKeyHandler`) into SAGE's
  `DesktopShellPlatformBack` and provides it through `LocalShellPlatformBack`. That seam supplies the
  mouse back button and the shared Back policy for both the shell and the Sign-in gate.
- **Chrome and layout.** `:core:ui:shell` hosts SAGE's `SageTabShell`; its policy comes from SAGE's
  tab shell and the shared `:core:nav` (`SampleDestination`, `navActionFor`, routes, screen keys);
  top bar vs. rail and list vs. grid use the same width classes.
- **Theme/font.** The shared `SampleApp` uses `:core:ui:theme:api`'s `SampleTheme`, with the theme
  from `GeneralSettingsManager.getThemeMode()`; this app passes Inter loaded from the classpath
  (`resources/fonts/`) rather than `res/font`, and `Main` passes the graph's
  `ListItemOverlayProvider` to `ProvideSampleText`, which collects the overlay flow.

## Dependencies

`:core:ui:shell` (which re-exports the features and shared core modules), the in-process data
source `:core:repository:demo` (its Metro bindings supply every `*Repository`), and the desktop
seams: `:core:strings:real`, `:core:settings`, `:core:telemetry` with Ktor's OkHttp engine, `:core:ui:components:api`,
`:common:images-coil` (SAGE),
JetBrains Compose runtime/foundation/ui, `androidx.lifecycle`
viewmodel/viewModelCompose/runtimeCompose, `kotlinx-coroutines-swing` (provides `Dispatchers.Main`
on the AWT event queue), Voyager navigator/screenmodel (for the per-screen store), Coil core, and
JUnit 4.

## Tests

JVM tests beside the module:

- `JvmSampleAppGraphTest` — the graph resolves its entry points and ViewModel factory.
- `JvmTelemetryLaunchTest` — what the graph sends to a collector, and that it sends nothing without an endpoint or consent.
- `InterFontResourcesTest` — bundled font resources are present.
- `WindowIconResourcesTest` — the Java window icon is on the classpath and decodes.
- `WindowSizeContractTest` — the stored window keys and default size stay as they were, and a
  size saved by an earlier build restores. Back-key and window-state behaviour is tested in SAGE's
  `:common:ui:desktop-window`.

The shared chrome/tab tests live in `:core:ui:shell`'s `jvmTest`; the shared provider completeness
test and the shell policy tests live in `:core:strings:real` and `:core:nav`.

## Run

```sh
./gradlew :apps:jvm:run
./gradlew :apps:jvm:run --args="sagesample://browse/list-items"   # open a deep link
./gradlew :apps:jvm:assemble
```

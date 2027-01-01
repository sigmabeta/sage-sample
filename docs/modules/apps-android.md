# `:apps:android`

The Android application: entry point, Metro app graph and Android platform seams. The Compose/
Voyager shell itself is shared with the desktop app in `:core:ui:shell`.

```kotlin
plugins {
    alias(libs.plugins.sage.compose.android.app)   // application, Compose, SDK levels, detekt, ktlint
    alias(libs.plugins.sage.app.versioning)        // the build's versioning mode, for the nightly label
    alias(libs.plugins.metro)
}
```

`namespace`/`applicationId` are `net.sigmabeta.sage.sample`; `compileSdk` 37.1,
`targetSdk` 36, `minSdk` 26, JVM 25 (all from `sage.android.app`). Version comes from
`sage.android.app`'s versioning: a release variant takes the `X.Y.Z` tag on HEAD as its name and the
standard code (platform digit 1), a nightly its date and `.nightly` on the application id, and every
other build is `0.0.0-dev` with code 1. `sageAndroidApp { buildInfoAsset = true }` packages
`build-info.properties` (branch and commit time) into every variant's assets, and
`SampleApplication` passes the graph the `AppInfo` SAGE's `readAppInfo(context, isDebug =
BuildConfig.DEBUG)` builds from it (version from `PackageManager`) for Settings' About rows.
`buildConfig` is enabled for `BuildConfig.BENCHMARK` and `BuildConfig.DEBUG`. `sage.android.app`
minifies and shrinks `release` with R8, and `benchmark` inherits that through `initWith(release)`;
`debug` is unminified. `telemetryEndpoint = true` packages `telemetry.properties`, blank in every type but `release`; the manifest
asks for `INTERNET` for Telemetry only.

Release signing reads the committed `apps/android/sage-sample-release.jks` and the passwords from
`SAMPLE_KEYSTORE_PASSWORD` and `SAMPLE_KEY_PASSWORD` (secrets in CI; see
[Development § Releasing](../development.md#releasing)); with no passwords the release APK is
unsigned. `checkReleaseSigningForRelease`, which the release variant's `preReleaseBuild` depends on,
fails a release or nightly build instead. A nightly splits its APKs into arm64-v8a and x86_64 beside
the universal APK; a release publishes one universal APK. The manifest's label is the placeholder
`appLabel`, which is `@string/app_name` except in a nightly, where it is "SAGE Sample Nightly".

A third build type, `benchmark`, extends `release`, is non-debuggable + profileable, and sets
`BuildConfig.BENCHMARK = true`. The `:benchmark` test APK instruments it; only that variant wires
`LocalFirstContentReporter` to `Activity.reportFullyDrawn()` (once per Activity, through SAGE's
`:android:first-content` `firstContentReporter`), so the startup macrobenchmark can
measure first content without production paying for the callback.

The same variant is the only one that can start Signed in. `src/benchmark` holds `BenchmarkSignIn`,
which turns the launch extra `sagesample.benchmark.signIn=<demo username>` into a real Sign in
through `IdentityRepository` (a Session, not a gate bypass). While that Sign in runs, the gate sees
`Checking` rather than `SignedOut` (the hook's `gatedIdentity`, which `MainActivity` passes to
`SampleApp`), so a measured launch never draws Login. Debug and release get a
no-op `BenchmarkLaunchHook` from `src/nonBenchmark`; their unit tests (`NoBenchmarkHookTest`) assert
the hook's class is absent, and the benchmark test pins its name.

## Entry points

| File | Role |
|---|---|
| `SampleApplication.kt` | Creates the app-scoped `SampleAppGraph` first thing in `onCreate`, from the installed package's `AppInfo` and Telemetry endpoint, and starts Telemetry and crash reporting (`startTelemetry()`); registers `generatedImageLoader` as Coil's singleton; enables SAGE perf measurement in debug. |
| `MainActivity.kt` | Installs SAGE's shared launch theme with `installSplashScreen()` before `super.onCreate`, then draws edge to edge through SAGE's `ThemedSystemBars`, whose bar icons follow the shared Theme setting from `GeneralSettingsManager.getThemeMode()` (`ThemeMode.darkOverride`); installs `LocalMetroViewModelFactory`, SAGE's `LocalSageStringProvider` and the renderers through `ProvideSampleText(stringProvider, overlayProvider = graph.listItemOverlayProvider)` (which collects the overlay flow) and (benchmark builds) `LocalFirstContentReporter` above `SampleApp`, passes `generalSettingsManager` to `SampleApp`, supplies `finish()` as the outer Back action, and offers `sagesample://` intent links to the shell from `onNewIntent` and a fresh launch in `onCreate`, never when reopened from Recents. The manifest declares `android:theme="@style/Theme.Sage.Starting"` and `android:configChanges="allKnown"` on it, so the launch window matches the theme and configuration changes recompose in place rather than recreating the Activity. |
| `res/values{,-night}/colors.xml` | `sage_launch_background`, the launch window's light (`SampleLightColors.background`) and dark (`SampleDarkColors.background`) backgrounds. `LaunchBackgroundTest` keeps them pinned to the theme. |
| `res/values/drawables.xml` | `sage_launch_icon`, the launch window's icon, aliased to the adaptive `@mipmap/ic_launcher`. |
| `di/SampleAppGraph.kt` | `@DependencyGraph(AppScope::class) : ViewModelGraph`. Exposes `settingsManager`, `generalSettingsManager`, `debugSettingsManager`, `listItemOverlayProvider`, `stringProvider`, `identityRepository` (passed to `SampleApp` for the Sign-in gate), `screenViewRecorder`, `hatchet` and `SampleTelemetryLaunch`'s accessors; the shared settings managers and overlay provider come from `:core:settings`' `SettingsManagerBindings`. Provides the application `Context`. |
| `di/SampleBindings.kt` | `@BindingContainer @ContributesTo(AppScope)` — binds `Hatchet`, `Storage` (DataStore), the identity `SampleDatabase` (`AndroidSampleDatabases.file(context)`). The `Hatchet` is SAGE's `TelemetryAndroidHatchet`. The string provider comes from `:core:strings:real`'s `SharedAppBindings`; the app owns no text table. |
| `di/AndroidTelemetryBindings.kt` | Android's `SampleTelemetryPlatform` (OkHttp, `telemetry/queue.jsonl`) and `CrashDirectory` (`crashes`), both in `noBackupFilesDir`, so Android's backup leaves them out. |

Each app graph lists SAGE's `ViewModelFactoryBindings` for the `MetroViewModelFactory` behind
`metroViewModel()`, so there is no per-app copy.

## UI shell

`MainActivity` installs the graph's `MetroViewModelFactory` and `StringProvider`, then calls the
shared `SampleApp` from `:core:ui:shell`, passing the Android platform seams:

| Seam | Android value |
|---|---|
| `LocalShellPlatformBack` (SAGE) | not provided: SAGE's Android default is an `androidx.activity.compose.BackHandler`. |
| `interFontFamily` | the three Inter OTF weights from `res/font`. |
| `screenLifecycleOwner` | `null` → the activity's `LocalLifecycleOwner`. |
| `deepLinkSource` | `MainActivity.deepLinks`, a SAGE `MutableShellDeepLinkSource` owned by that Activity and offered its VIEW intents (mapped to a `ShellTarget`) — a per-Activity source stops an outgoing shell consuming the next launch's route. |
| `onOuterBack` | `finish()`. |

Deep links: the manifest claims the `sagesample` scheme (`singleTop`, so a link tapped while the
shell is on top arrives in `onNewIntent`). `MainActivity` decodes `intent.dataString` with
`:core:nav`'s `SampleDeepLink` and offers it to a SAGE `MutableShellDeepLinkSource`; the shell
applies it through SAGE's `ShellDeepLinkEffect` and consumes the applied target. Only a fresh
Activity offers the launch link in `onCreate`: when `savedInstanceState` is null and the intent lacks
`FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY`. So a process restore or other recreation does not reset the
stack, and reopening a finished task from Recents does not deliver the original VIEW intent as a new
link. Rotation and other known configuration changes stay in the same Activity because the manifest
declares `android:configChanges="allKnown"` on `.MainActivity`, and the UI recomposes in place.

```sh
adb shell am start -a android.intent.action.VIEW \
  -d "sagesample://browse/list-items" net.sigmabeta.sage.sample
```

The destinations, route mapping, Back policy, layout selection, chrome derivation and screen keys
live in `:core:nav`; the screens, tabs and nav host live in `:core:ui:shell`. The app keeps no
navigation code of its own.

Navigation facts worth knowing:

- Back at the home tab root is left to the system, which finishes the activity; a non-home tab
  root selects Home, and a pushed screen pops inside its tab.
- Search hides the top bar by declaring `ShellChromeScreen`; SAGE's shell resets chrome on every
  route change, so Search does not restore it on disposal.
- `ContentDetailScreen` keys its Voyager screen with `:core:nav`'s `contentDetailScreenKey`, so each
  ID gets its own view model and load.
- Layout is derived by SAGE's `AdaptiveListScreen`: `ColumnType.One` or at most one computed column renders
  `ListScreen`; more columns renders `GridScreen` (staggered when the column type asks).

## Dependencies

`:core:ui:shell` (which re-exports the six feature modules, `:core:nav`, `:core:models:api`,
`:core:strings:api`, `:core:viewmodel`, `:core:settings`, `:core:ui:components:api`,
`:core:ui:theme:api` and `:common:images-coil` ), plus the in-process data source
`:core:repository:demo` (its Metro bindings supply every `*Repository`) and the Android seams this
module implements directly: `:core:strings:real`, `:core:settings`, `:core:ui:components:api`,
`:common:images-coil` (SAGE),
`metrox-viewmodel(-compose)`, `:core:telemetry`, Ktor's OkHttp engine, SAGE di/appinfo/logging/coroutines/ui-strings/perf and the
Android logging/coroutines/strings/themes/first-content modules, AndroidX DataStore Preferences, activity-compose and
Coil core. Tests also use SAGE's `:testing:test-support` for the launch-background assertion.

## Tests

The Android module's own unit tests cover the build-type hook checks, what the graph sends to a collector
(`AndroidTelemetryLaunchTest`), `LaunchBackgroundTest`, which pins the launch window's light and dark
backgrounds to `:core:ui:theme:api`'s schemes through SAGE's `assertLaunchBackgroundMatches`, and
`MainActivityManifestTest`, which guards the manifest's `allKnown` configuration-change opt-in and
shared launch theme. The shell's tests live in `:core:ui:shell`'s `jvmTest`, and the pure policy tests
(`SampleDestinationTest`, `SampleNavActionTest`, `SampleContentDetailScreenKeyTest`,
`SampleRouteUrlTest`, `SampleDeepLinkTest`, `SampleSignInGateTest`) live once in `:core:nav`.

## Verify

```sh
./gradlew :apps:android:assembleDebug
./gradlew :apps:android:lintRelease :apps:android:assembleRelease
```

Do not boot an AVD; hand device testing to the user. The release APK needs signing before install.

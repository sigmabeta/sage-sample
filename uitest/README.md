# `:uitest`

> Compose UI specs that drive the real sample shell over a fake app graph, on the desktop JVM and on
> an Android device. The reference for adding SAGE's UI-test harness to an app.

A test-only module: no main source, and nothing depends on it. It is built from two SAGE pieces:

- the `sage.compose.uitest` Gradle plugin, which compiles the specs in `src/jvmTest` into the
  desktop unit-test tree (`jvmTest`) and mirrors the same files onto the on-device tree
  (`androidDeviceTest`);
- `:testing:uitest-harness` (`libs.sage.testing.uitestHarness`), which hosts the content, supplies
  the generic verbs, and writes a screenshot and a semantics dump when a spec fails. Read
  [its README](../sage/testing/uitest-harness/README.md) first.

## Copying it into another app

1. Apply `sage.kmp` + `sage.compose.uitest` + `metro`, and give **both** test trees the same
   dependency list (`harnessDependencies` in `build.gradle.kts`): they cannot depend on each other.
   The desktop tree also needs `kotlinx-coroutines-swing` for `Dispatchers.Main`.
2. Declare a test graph (`harness/TestSampleAppGraph.kt`): the app's graph with its platform seams
   bound to fakes, and `excludes` for any contribution that needs real storage, a database, or the
   network.
3. Subclass `SageUiTest` once (`SampleUiTest.kt`): `Content()` is the app's composition root exactly
   as the apps host it, and the subclass adds the verbs only this app can define.
4. Write specs as `@Test fun name() = runSampleUiTest { ... }`.

## Contents

| File | What it is |
| --- | --- |
| `SampleUiTest.kt` | `runSampleUiTest { }` and the DSL: SAGE's verbs plus `openTab`, `openSettings`, `navigateBack`, `typeSearch`, `stay`, `assertTitle(id)`, `assertTabSelected`, `generalSettingsManager`, and `text(id)` (any `SageStringId`) to look text up in the shared table. |
| `harness/TestSampleAppGraph.kt` | The Metro graph: every feature's real ViewModels and the demo content sources, with `FakeStorage`, a console logger, silent Telemetry (or a mock collector, for a spec that asks), fixed app info, the shared settings managers and `ListItemOverlayProvider`. The Room-backed identity and favorites contributions are excluded. |
| `harness/InMemoryFavoritesSource.kt` | An in-memory favorites source under the real User-keyed cache. The signed-in identity is the shared `FakeIdentityRepository` from `:core:identity:fake`. |
| `TabsTest.kt` | Opens on Home; selects each tab. |
| `DetailNavigationTest.kt` | Pushes content detail from Browse and pops it with the back arrow. |
| `SearchTest.kt` | Types a query and gets results. |
| `TelemetryTest.kt` | Reads the request bodies of real use: each screen once, no search text, content id or user name, a deep link, Login, and nothing with consent off. |
| `SettingsTest.kt` | Opens the shared Settings screen from the menu, picks the Dark theme, and checks the value stored in `GeneralSettingsManager`. |

## Writing a spec

- Look text up with `text(SampleStringId.X)` or `text(SageSettingsStringId.X)`, never as a literal,
  so a wording change does not break a spec.
- Content that loads off the Compose clock (every demo repository load) needs `waitForContent` before
  asserting; `waitForIdle` does not wait for it.
- A tab root's title reads the same as its tab label; use the app's `assertTitle(id)`, which skips the
  tabs, rather than SAGE's `assertTitle(String)`.
- Phone and desktop layouts differ (one column and a bottom bar against columns and a rail). Wait for
  and assert content near the top first, and let `assertSectionHeader` scroll to anything lower.
- On a phone the top bar collapses while the content scrolls, and any assertion that scrolls to a
  row is enough to collapse it. A collapsed bar clips its buttons, so a touch would miss them:
  `navigateBack` and `openSettings` use the buttons' click action, as an accessibility service
  does, and the bar is expected back after the next route change.
- On a device the app under test must stay in the foreground and RESUMED for the whole run. A locked
  phone or a screen that times out mid-run makes every query fail with "No compose hierarchies
  found", whatever the spec does. Wake and unlock the phone and keep it awake while the run lasts.
- A screen counts in Telemetry only once it has stayed: call `stay()` before asserting on a `screen_view`.
- Name specs without spaces: backtick names with spaces need minSdk 30 on the device tree.
- Each spec gets a fresh graph, so nothing it changes reaches the next spec.

## Running it

```sh
./gradlew :uitest:jvmTest                         # desktop, headless; part of scripts/ci/verify.sh
./gradlew :uitest:assembleAndroidDeviceTest       # build the device test APK
./gradlew :uitest:connectedAndroidDeviceTest      # run on an attached device (manual gate, not in CI)
./gradlew :uitest:connectedAndroidDeviceTest -Psage.uitest.actionDelayMs=1500   # slow enough to watch
```

A failed spec leaves `<TestClass>.<method>.png` and `<TestClass>.<method>-semantics.txt` in
`uitest/build/uitest-failures` on the desktop (collected by `verify.sh` and uploaded by CI), and in
`build/outputs/connected_android_test_additional_output/` after a device run.

## Module facts

- **Plugins:** `sage.kmp` + `sage.compose.uitest` + `metro`
- **Targets:** JVM (`jvmTest`) and Android (`androidDeviceTest`); no JS, no main code
- **Source sets:** `src/jvmTest`, mirrored onto `androidDeviceTest` by the plugin
- **Dependencies (test only):** `:core:ui:shell` (and through it every feature),
  `:core:repository:demo`, `:core:repository:cache`, `:core:strings:real`, SAGE's
  `uitest-harness` and `test-support`, and the SAGE seams the graph binds

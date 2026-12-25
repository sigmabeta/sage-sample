# `:uitest`

> Compose UI specs that drive the real `SampleApp` shell over a fake Metro graph, on the desktop JVM
> and on an Android device.

A test-only leaf: no main source, nothing depends on it. The specs in `src/jvmTest` run as
`:uitest:jvmTest` (headless, part of `scripts/ci/verify.sh` and the CI `unit-test` job), and SAGE's
`sage.compose.uitest` plugin mirrors the same files onto `androidDeviceTest`, which runs on a device
with `:uitest:connectedAndroidDeviceTest` as a manual gate.

- **Build:** `sage.kmp` + `sage.compose.uitest` + `metro`. Both test trees get the same dependency
  list; the desktop tree adds `kotlinx-coroutines-swing` for `Dispatchers.Main`.
- **Dependencies (test only):** `:core:ui:shell`, `:core:repository:demo`, `:core:repository:cache`,
  `:core:strings:real`, `:core:telemetry`, SAGE's `:testing:uitest-harness` and `:testing:test-support`, and the SAGE
  seams the test graph binds.
- **Key types:** `runSampleUiTest` / `SampleUiTest` (the DSL over SAGE's `SageUiTest`, with
  `text`/`assertTitle` accepting any `SageStringId`; a spec can launch on an app deep link by
  passing its text, decoded through `SampleDeepLink.routeFor` as the hosts do),
  `TestSampleAppGraph` (the app graph with `FakeStorage`, a signed-in `FakeIdentityRepository`,
  the shared settings managers and `ListItemOverlayProvider`, and in-memory favorites; the
  Room-backed demo identity and favorites are excluded).
- **Specs:** what Telemetry sends (including a changed setting opened by link), each tab, a pushed
  and popped content detail (clicked through to test the back stack), Settings opened from the top
  bar's menu and popped back to Home, Content detail, Search and the shared Settings screen launched
  straight by link, and Settings changing the theme stored through `GeneralSettingsManager`.

The module's [`README.md`](../../uitest/README.md) is the full reference: how to copy it into another
app, the spec-writing rules, and where failure artifacts land.

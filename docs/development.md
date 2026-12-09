# Development

Setup, running, versioning and verification for working on the sample. The build commands and requirements are in the [README](../README.md#building); the architecture is in [architecture.md](architecture.md).

## Setup

`local.properties` must point at an Android SDK (`sdk.dir=...`). `settings.gradle.kts` copies it
into the `sage/` submodule so both builds resolve the SDK.

Screenshot goldens are stored in Git LFS. Run `git lfs install` once per machine (and
`git lfs pull` after cloning) so `verifyPaparazziDebug` sees PNGs rather than pointer files.

## Running

Both native apps accept the sample's deep links. The Android build registers `sagesample://`, and the
desktop app reads a launch argument, so either can open a pushed screen directly:

```bash
adb shell am start -a android.intent.action.VIEW \
  -d "sagesample://browse/list-items" net.sigmabeta.sage.sample
./gradlew :apps:jvm:run --args="sagesample://browse/list-items"
```

The browser already deep-links from its URL (`/browse/list-items`); see
[Web app and server](architecture.md#web-app-and-server).

The server jobs require Node 22 and Yarn 1.x on `PATH` (the Kotlin/JS plugin is configured to use
the system tools). Open <http://localhost:8080>; `SAGE_SAMPLE_PORT` and `SAGE_SAMPLE_BIND_HOST`
override the listen address. A production distribution is
`./gradlew :apps:server:installDist -Psage.js=true`.

## Versions

Desktop and web builds take their version from the latest git tag, through SAGE, with nothing to
set in Gradle: the name is `<tag>.<commits since the tag>` and the code is SAGE's standard layout
with a platform digit (desktop 2, web 3). With no reachable tag they fall back to code 0 with a
warning.

Android is synthetic by default: every variant, debug included, is `0.0.0-dev` (code 1), so R8 and
lint-vital hit the build cache on every commit. A workflow that publishes a release sets
`SAGE_RELEASE: 'true'` at its top level, and release variants then take the same tag-derived version
with the Android digit (1); a release build with no reachable tag fails. This app has no release
workflow yet, so its CI build is `0.0.0-dev`.

Release from a clone with full history and tags — CI's setup action checks out with
`fetch-depth: 0` — and tag the commit before shipping. Android gets its version from
`sage.android.app`, the browser app from `sage.js.app`, and the desktop app from `sage.desktop.app`
(which generates `DesktopBuildInfo` and versions the jpackage tasks). See SAGE's
`sage/docs/app-versioning.md` and the `sage.desktop.app` section of `sage/docs/convention-plugins.md`.

## Verification

CI is `.github/workflows/ci.yml`. Six jobs run on every push, pull request, and manual dispatch:

| Job | Command |
|-----|---------|
| `static-analysis` | `./gradlew ktlintCheck detekt --continue` |
| `unit-test` | `./gradlew test …jvmTest :apps:server:test --continue` (screenshot modules excluded; the JVM source sets of the KMP modules are listed explicitly) |
| `screenshot` | `./gradlew verifyPaparazziDebug --continue` |
| `android` | `./gradlew :apps:android:lintRelease :benchmark:compileBenchmarkKotlin :apps:android:assembleDebug :apps:android:assembleRelease` |
| `jvm-app` | `./gradlew :apps:jvm:assemble` |
| `web` | `./gradlew -Psage.js=true :apps:js:ktlintCheck :apps:js:detekt :apps:js:jsBrowserDistribution :apps:server:installDist` |

The compile-heavy jobs wait for `static-analysis`, so a style/rule break fails fast.
Checkout, Java, the Android SDK and Gradle setup come from SAGE's shared setup action, and
`static-analysis` and `web` are SAGE's reusable workflows, all pinned at the tag `v6`. The action
checks out with full history, tags, submodules and LFS objects and installs SAGE's Android SDK spec
by default. `static-analysis` also runs SAGE's user-facing-string check before Gradle, so a
user-facing message cannot come from a Kotlin literal. The remote build cache is passed in from the
`GRADLE_CACHE_URL` repository variable (`cache-url`) with the `GRADLE_CACHE_USER` and
`GRADLE_CACHE_PASSWORD` secrets, which also let CI push; without them, as in a fork's pull request,
the cache is read-only. Every Gradle step also gets `GRADLE_ENCRYPTION_KEY`, which encrypts the
configuration cache that CI stores and restores between runs.
Reports, JUnit XML, the desktop JVM jar, Paparazzi diff images, and the APKs are uploaded as
workflow artifacts.

Locally, `scripts/ci/verify.sh` runs the same tasks sequentially, keeps going after a failure so
one run shows everything, and writes a summary with all reports to `build/verification/`:

```bash
scripts/ci/verify.sh                 # everything except the opt-in web suite
scripts/ci/verify.sh --web           # also build the browser bundle + server distribution
scripts/ci/verify.sh --skip-apps     # ktlint/detekt + unit tests only (fast inner loop)
scripts/ci/verify.sh static-analysis # just the named task(s)
scripts/ci/verify.sh --list          # task names
```

The `web` task needs Node 22 + Yarn 1.x and is much slower than the JVM tasks, so it is opt-in
locally (CI runs it in the separate `web` job).

Screenshots have their own loop:

```bash
./gradlew verifyPaparazziDebug                  # check the committed goldens
./gradlew recordPaparazziDebug                  # re-record after an intentional UI change
scripts/dev/paparazzi-diff.sh                   # rank changed goldens + write golden|diff|new montages
scripts/dev/paparazzi-diff.sh --top 10 --keep   # keep the re-render for review
```

The release APK is unsigned: the sample has no release signing config, so `assembleRelease`
produces an unsigned artifact that must be signed before installing.

### Performance benchmarks

A device macrobenchmark suite (`:benchmark`) measures UI scroll and app startup on the installed
`benchmark` build of `:apps:android`. UI scenarios use the app's own deep links, so each one starts
directly on the screen it measures. Results are written as `results-ui.json` / `results-startup.json`
in the run's additional test output directory. The harness (device driver, schema and the
shared device script) is SAGE's `testing/perfbench*`; the sample supplies only its Scenarios.

```bash
./gradlew :benchmark:connectedBenchmarkAndroidTest       # both axes on every attached device
scripts/benchmark/device-ui.sh                           # measure UI scroll on every attached device
scripts/benchmark/device-startup.sh --scenario <id>      # measure one startup Scenario
scripts/ci/verify.sh --device-ui                         # the same run inside verify.sh
```

A device script exits `3` (a flagged `SKIP`, not a failure) when no device is attached. Use a
physical device for real numbers; see [`benchmark/README.md`](../benchmark/README.md) for the scenario
table, startup first-content wiring, and device-driver notes.

Unit tests live beside each module (`src/test/kotlin`): plain JUnit in the feature modules,
`:core:viewmodel`, and the desktop app; `:common:images-coil` (SAGE), `:core:strings:real` and
`:core:ui:shell` use the KMP `jvmTest` source set. The per-feature screenshot modules
(`:features:<x>:screenshot`) use Paparazzi to compare hand-built `ListState` fixtures against
committed LFS goldens. No emulator or device is needed; there is no native target.

`:uitest` drives the real shell over a fake graph with SAGE's UI-test harness: the same specs run
headless on the desktop (`./gradlew :uitest:jvmTest`, part of `unit-test`) and on a device
(`./gradlew :uitest:connectedAndroidDeviceTest`, a manual gate outside CI). See
[`uitest/README.md`](../uitest/README.md).

Review-time judgement calls are in `CODING_STANDARDS.md`. Agent worktrees and closure gates use
`scripts/dev/`:

```bash
scripts/dev/worktree-add.sh <name> [base-ref]   # branch + local.properties + reference-cloned SAGE
scripts/dev/worktree-rm.sh <dir>                # submodule-aware removal
scripts/dev/check-worktree-hygiene.sh [dir]     # clean tree, no stash, submodule pin on a remote
scripts/dev/check-ticket-gates.sh --feature <slug>  # resolved boxes/comments + verify + JUnit
```

## Updating SAGE

SAGE is pinned by the submodule commit, so updates are explicit:

```bash
git -C sage fetch origin main
git -C sage checkout origin/main
./gradlew build
git add sage
git commit -m "Bump SAGE"
```

If SAGE renames a module, update the `libs.sage.*` alias used by the module that depends on it
(the version catalog is SAGE's own `gradle/libs.versions.toml`).

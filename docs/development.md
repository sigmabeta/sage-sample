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
override the listen address, and `SAGE_METRICS_PORT` / `SAGE_METRICS_BIND_HOST` move the server's
`/metrics` listener; a second server on the same host needs its own `SAGE_METRICS_PORT`, or `off`,
because a port clash stops startup. A production distribution is
`./gradlew :apps:server:installDist -Psage.js=true`.

## Telemetry

What is sent is in [privacy.md](privacy.md), and how it is wired in
[architecture.md](architecture.md#telemetry-and-crash-reporting). Only release and nightly builds send Telemetry;
development builds never do, even when given an endpoint. A release or nightly build sends only when both of these were
in its environment:

```bash
SAGE_NIGHTLY_DATE=261230 SAGE_TELEMETRY_BUILD_URL=http://127.0.0.1:4318/v1/logs SAGE_TELEMETRY_BUILD_TOKEN=local ./gradlew :apps:jvm:run
```

The `SAGE_NIGHTLY_DATE` gives the local build a nightly version, because a dev build stays silent. Only `release.yml`
and `nightly.yml` set the endpoint variables, through `build-dist.yml`, and only on the Gradle steps that build what
people install. Don't set them anywhere else. On Android only the `release` type takes them, and it refuses plain
`http`.

## Versions

Every build is one of three modes, chosen by SAGE from the environment; nothing is set in Gradle:

| Mode | Turned on by | Name | Code |
|------|--------------|------|------|
| Release | `SAGE_RELEASE=true` | the `X.Y.Z` tag HEAD is on | SAGE's standard layout, platform digit 1 |
| Nightly | `SAGE_NIGHTLY_DATE=<YYMMDD>` | the date, `261210` | `YYMMDD * 10 + 1` |
| Dev | neither | `0.0.0-dev` | `1` |

A dev build reads no git, so it needs no tag and is the same version on every commit: that is what lets
R8 and lint-vital hit the build cache. A release reads the tag when a task needs it and fails, rather
than shipping `0.0.0-dev`, when no tag is reachable or HEAD has moved past it. A nightly is a separate
app: `.nightly` on the Android application id, its own launcher label, and `sage-sample-nightly` as the
desktop package name.

Android gets its version from `sage.android.app`, the browser app from `sage.js.app`, and the desktop
app from `sage.desktop.app` (which generates `DesktopBuildInfo` and versions the jpackage tasks). The
rules are SAGE's `sage/docs/app-versioning.md`.

## Releasing

The process is SAGE's [`sage/docs/releasing.md`](../sage/docs/releasing.md): one `release` branch whose
commits are cut from `main`, a strict `X.Y.Z` tag on each, and reusable workflows that build, publish
and promote. This section lists only what this repository adds.

**Secrets** (repository settings, Actions secrets):

| Secret | Used by | What it is |
|--------|---------|------------|
| `RELEASE_DEPLOY_KEY` | `cut-release.yml` | the private half of a write deploy key on this repository; it pushes `release` and the tag, and bypasses the `release` ruleset |
| `SAMPLE_KEYSTORE_PASSWORD` | `release.yml`, `nightly.yml` | the release keystore's password |
| `SAMPLE_KEY_PASSWORD` | `release.yml`, `nightly.yml` | the release key's password |
| `TELEMETRY_TOKEN` | `release.yml`, `nightly.yml` | the write token of the Telemetry collector; optional, with the variable below |

**Variable** (Actions variables): `TELEMETRY_URL`, the collector's address with its whole path, such as
`https://collector.example.com/v1/logs`. With neither it nor `TELEMETRY_TOKEN`, the published apps send nothing. With
only one, the build fails and names the missing one.

The keystore is **committed**, at `apps/android/sage-sample-release.jks`: it is the sample's own key, and
its password is what protects it. The key alias is the constant `sage-sample`. `SAMPLE_KEYSTORE_FILE`
and `SAMPLE_KEY_ALIAS` override the path and the alias for a build with another key.
`checkReleaseSigningForRelease` fails a release or nightly build of the release variant when the two
passwords are missing, rather than publish an unsigned APK; an ordinary build signs nothing.

**Cutting a release:**

1. Merge what the release should contain to `main`, and wait for CI on that commit: the cut refuses a
   commit without a successful `ci.yml` run.
2. **Actions → Cut a release → Run workflow**, with the version (`1.2.3`). It creates the `release`
   commit, tags it, and pushes both; the tag starts **Release**, which builds the four distributions,
   creates the GitHub release from them, and refreshes the site.
3. The nightly builds itself every night at 07:17 UTC, or on demand with **Actions → Nightly**.

There is no Play upload and no promote workflow: the sample has no Play listing, so the signed universal
release APK is a release asset and the site links to it; a nightly publishes the split arm64-v8a and
x86_64 APKs beside its universal APK. The sample is the non-Play path.

One-time setup is in `releasing.md` (protect `release`, add the deploy key, allow outside actions);
this repository also needs Pages on "GitHub Actions" and the secrets above.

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
`static-analysis` and `web` are SAGE's reusable workflows, all pinned at the tag `v13`. The action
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

The release APK is signed with the committed keystore when `SAMPLE_KEYSTORE_PASSWORD` and
`SAMPLE_KEY_PASSWORD` are set (see [Releasing](#releasing)) and unsigned otherwise, which is what a
local `assembleRelease` wants. A release or nightly build fails without them. A nightly builds one
APK per ABI (arm64-v8a, x86_64) beside the universal APK; a release builds only the universal APK.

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

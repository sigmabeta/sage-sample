# AGENTS.md — SAGE Sample orientation

Orientation for coding agents. **Architecture lives in [`docs/architecture.md`](docs/architecture.md)** — its
"How the wiring works", "Screens", "Navigation" and "Layout" sections. This file is the
agent-only guardrails and pointers; prefer a pointer over repeating it.

## What this repo is

The canonical reference for building an app on [SAGE](sage/): one Android app (`:apps:android`), one
Compose Desktop app (`:apps:jvm`), one Kotlin/JS browser app (`:apps:js`) with a Ktor server
(`:apps:server`) that serves it, eight multiplatform feature modules over `:core:viewmodel`, and SAGE
itself as a Git submodule consumed through a Gradle composite build. Patterns added here are
copied by real SAGE apps, so prefer the conventional SAGE way over a local shortcut.

## Before doing any work

- Refresh SAGE to its current `main` line:
  `git -C sage fetch origin main && git -C sage checkout origin/main`.
  If that won't check out cleanly, stop and ask rather than merging or resetting. The
  submodule is a detached HEAD at a pinned commit — this repo is what pins it.
- On a fresh clone, initialise the submodule: `git submodule update --init --recursive`.
- Read the `README.md` of every SAGE module you depend on (`sage/<module>/README.md`).
- `local.properties` (gitignored) must point at an Android SDK with platform 37.1;
  `settings.gradle.kts` copies it into `sage/local.properties`. JDK 25+ (CI uses Temurin 25).

## Read before changing behaviour

- [`sage/docs/ui-guidelines.md`](sage/docs/ui-guidelines.md) — the shared UI guidelines: the SAGE
  scaffold and top bar, screens, lists, settings and components.
- [`docs/architecture.md § How the wiring works`](docs/architecture.md#how-the-wiring-works) — Metro DI, screens as
  ViewModels, Voyager navigation, the composite build, the version catalog.
- [`docs/architecture.md § Screens`](docs/architecture.md#screens) — feature-owns-state / app-owns-rendering, text
  ids, list-versus-grid selection.
- [`CODING_STANDARDS.md`](CODING_STANDARDS.md) — the review-time rules for closed-set tests,
  intent mapping, and text ownership.

## Guardrails

- **Code is never duplicated between apps unless absolutely necessary.** Anything more than one
  app needs belongs in a shared module — Compose/Voyager host code in
  `:core:ui:shell`, policy in `:core:nav`, text in `:core:strings:real`, and so on. An app keeps
  only what is genuinely platform-specific (entry point, graph/bindings, storage backend, Back
  input, window lifecycle, bundled font loading, the HTTP/local storage seams). If you find the
  same logic in more than one app, move it out rather than letting the copies drift.
- **DI is Metro** (`dev.zacsweers.metro`), not Hilt/Dagger. A screen contributes
  `@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())` + `@ViewModelKey` and
  resolves with `metroViewModel<...>()`. Do not add per-screen graph accessors and do not go
  back to a per-screen `ViewModel` shell around SAGE's list ViewModel.
- **A screen ViewModel lives in its Voyager screen's store**, not the app graph: no `@SingleIn`
  on a screen VM. Popping and re-pushing builds a fresh one; a tab root survives tab switches
  because each tab owns a retained inner `Navigator` (`TabNavigator`).
- **Features depend on repository interfaces, never on a concrete data source.**
  `:core:repository:api` holds the seams, wire DTOs and API route constants;
  `:core:repository:demo` holds the deterministic in-process sources (Android/desktop and
  `apps:server`); `:core:repository:remote` is the Ktor client the browser binds. A feature module
  must not import the demo or remote implementations.
- **Web is server-backed; local demo data is the non-web default.** The browser app must not depend
  on `:core:repository:demo` (it would drag the JVM-only `StringGenerator` into JS). All apps share
  `SampleRoute`/`SampleRouteUrl`, so URLs are derived from one pure codec.
- **Features emit `SageEvent`s; the app owns navigation.** The pure policy lives in `:core:nav`:
  `navActionFor` decides `ShowTopLevel` (select that tab),
  `Push` (onto the active tab), or `Pop` (the shell's Back policy). Don't navigate from a feature
  module.
- **Back is one policy** in SAGE's tab shell: a pushed screen pops inside the active tab, a
  non-home tab root selects Home, and the home root falls through to the host (Android system
  Back finishes the activity). The top-bar arrow, platform Back and `SageEvent.NavigateBack` all
  run it.
- **Chrome comes from the active screen's `ListStateActual.title`** (`title` +
  `shouldShowBack`) reported with SAGE's `ReportShellTitle`, with the tab label as the
  pre-report fallback. Screens hide parts of the chrome by implementing SAGE's `ShellChromeScreen`.
  Navigation-tab labels and icons stay app-owned.
- **Layout is derived:** SAGE's `AdaptiveListScreen` (`adaptiveLayoutFor(columnType, widthClass)`) keeps `ListScreen` at one or
  zero columns and uses `GridScreen` (staggered when the column type asks) above that.
- **One foreground pair:** the shared screen sends `Resume`/`Pause`; SAGE's list screens also
  send `Resume` on title change, coalesced by SAGE's `ListViewModel.sendAction` (the base of `SampleListViewModel`).
- **Text lives in `:core:strings:real`.** Every UI-bearing module emits a `SampleStringId`
  (`:core:strings:api`); `SampleStringProvider` is the single id → text table. Demo/repository
  content included. The apps bind it into their graph and install it through `ProvideSampleText`
  over SAGE's `ProvideSageRenderers`; they own no text table (Android keeps only `app_name` for
  the manifest). The renderer suite's accessibility labels are SAGE's eight
  `SageComponentStringId`s, mapped in the same table.
- **Renderers are shared, not per-app.** SAGE's `:common:ui:composables` owns the renderer suite:
  `ListModel.Content` dispatches every SAGE model (form rows included) to a renderer, customisable
  through `SageRenderers`. `:core:ui:components:api` keeps only `sampleRenderers` (with
  `ProvideSampleText` as a thin wrapper over SAGE's `ProvideSageRenderers`, with an overload that
  takes the app root's `ListItemOverlayProvider` and collects its overlay flow), whose `previewImage`
  draws `:common:images-coil` (SAGE) art and whose `showListItemDebugOverlay` comes from that flow.
  Both apps supply `ListModel.Content` to
  `ListScreen`/`GridScreen`; don't reintroduce app-local `ListItemContent` — add an app-owned row
  through `sampleRenderers().contentFor`.
- **The composition root and navigation wiring live in `:core:ui:shell`.** That module owns
  `SampleApp`, the tabs, screens, route mapping and screen lifecycle over SAGE's `SageTabShell`. An
  app keeps only its entry point, Metro graph/bindings, storage, and platform seams: its
  `LocalShellPlatformBack` where needed, a screen lifecycle owner, and its Inter family. Don't
  re-add a navigation host or a destination-to-screen mapping to an app.
- **Telemetry lives in `:core:telemetry`** ([its page](docs/modules/core-telemetry.md)). Only the shell records screens; a
  feature records an action through `SampleAction`, with an enum or a boolean. Never pass text, an id or a user name.
  Anything new that is sent goes in `docs/privacy.md` in the same change.
- **Component Library is the reference integration of `:common:ui:component-library`.** `:features:componentlibrary`
  holds the gallery config in its state and forwards `ComponentLibraryAction`s to SAGE's reducer; the shell wraps its
  screen in `ComponentLibraryHost`. Settings' Developer row reaches it by emitting a `NavigateTo`.
- **Module plugins:** `:features:*`, `:core:models:api`, `:core:nav`, `:core:viewmodel`,
  `:core:settings`, `:core:repository:api`, `:core:repository:cache` and `:core:repository:remote` apply `sage.kmp` +
  `sage.kmp.js` (the ones with Metro bindings also apply `metro` directly — `sage.di`'s
  top-level `implementation` does not fit KMP source sets). `:common:images-coil` (SAGE),
  `:core:strings:api`, `:core:strings:real`, `:core:telemetry`, `:core:ui:components:api`, `:core:ui:shell` and
  `:core:ui:theme:api` apply `sage.kmp` + `sage.kmp.js` (the UI/renderer modules also
  `sage.compose.kmp`). `:core:repository:demo` is JVM-only (`sage.jvm` + `metro`) because SAGE's
  `StringGenerator` lives in a JVM source set. `:core:database` applies `sage.kmp` + `ksp` (Room's
  compiler) and deliberately not `sage.kmp.js`: Room has no JS target, so the browser app must never
  depend on it. `:core:identity` applies `sage.kmp` only (no JS, for the same reason); its JDK
  crypto and Room implementations sit in the convention's `jvmSharedMain` source set, which Android
  and the JVM share. `:core:identity:fake` is plain `sage.jvm`, consumed from test source sets only
  (`testImplementation`, `jvmTest`, and `:uitest`'s harness), and so is `:core:telemetry:fake`. `:uitest` applies `sage.kmp` + `sage.compose.uitest` + `metro` (test source sets only).
  `:features:*:screenshot` applies SAGE's
  `sage.screenshot` convention, which layers `sage.android` +
  `sage.compose.android` + Paparazzi; `:apps:jvm` applies `sage.jvm` + `sage.di` + Compose Desktop
  (the Compose compiler and JetBrains Compose plugins); `:apps:android` applies
  SAGE's `sage.compose.android.app` + `metro` (and `:benchmark` applies `sage.android.benchmark`); `:apps:js` applies
  SAGE's `sage.js.app` (the multiplatform plugin with a single JS target, ktlint and detekt) + Compose + Metro +
  serialization;
  `:apps:server` applies `sage.jvm` + serialization + `application`. Add SAGE dependencies
  through `libs.sage.*`, never a local version.
- **Lint config is required:** `detekt-config.yml` and `.editorconfig` are read by SAGE's
  convention plugins — don't delete either.
  `sage.detekt.sharedRules=true` layers SAGE's shared detekt rules under `detekt-config.yml`; findings
  that predate it live in each module's `detekt-baseline.xml` (re-record with `./gradlew detektBaseline`,
  only deliberately). `:apps:js` gets detekt from `sage.js.app`, which reads only
  `detekt-config.yml`, not the shared rules.
- **Tests live beside their module:** converted KMP modules use `src/jvmTest` (JUnit 4, no JS
  test target; `:core:telemetry` uses `src/commonTest`, whose JS run neither CI nor `verify.sh` does:
  `./gradlew -Psage.js=true :core:telemetry:jsTest`); `:apps:server` and `:apps:jvm` use `src/test`; the seeded
  placeholder-art tests live in SAGE;
  `:core:database` round-trips its DAOs over an in-memory bundled-SQLite database in `src/jvmTest`;
  `:core:identity` tests its Room-backed rules and the limiter in `src/jvmTest` with an injected
  clock and a low PBKDF2 iteration count; `:core:identity:fake` uses `src/test`;
  `:core:nav` owns the pure destination/route policy tests and `:core:ui:shell` owns the
  route-mapping, gate and screen tests in its `jvmTest` source set; SAGE's tab shell owns the
  navigation/chrome policy tests; the apps keep only host-local tests; `:features:*:screenshot` uses
  Paparazzi over committed LFS goldens; `:uitest` runs Compose specs over the real shell and a fake
  graph, headless on the desktop in `unit-test` and on a device as a manual gate. No emulator or
  native code.
- **Screenshots snapshot hand-built state.** A `:features:<x>:screenshot` fixture is a `ListState`
  built from public model constructors (usually `FakeModelGenerator`) and rendered through
  `:core:ui:previews` — never collected from a ViewModel or repository, so the golden cannot drift
  with time, DI, or the demo delay. Text and theme come from the shared modules, not a per-module
  map. Add a state by adding a `@DevicePreviews` composable plus a matching `@Test`; verify with
  `./gradlew verifyPaparazziDebug`, re-record deliberately with `recordPaparazziDebug`.
  **Presenting screenshots to the user for review:** run `scripts/dev/paparazzi-diff.sh` and follow
  [`sage/CODING_STANDARDS.md`](sage/CODING_STANDARDS.md#presenting-screenshots-for-review).
- **Generated bitmaps are placeholder art:** `:common:images-coil` (SAGE) serves `@Preview`s and
  `generated://` Coil requests (seeded by the URL's scheme/authority/path; `?width=&height=`
  picks the size without changing the art). Don't treat them as real image content; add a
  network fetcher/decoder before pointing a request at an arbitrary URL.
- **Benchmarks only measure.** `:benchmark` (Android test APK) holds only the
  sample's Scenarios and drives them with SAGE's `:testing:perfbench-device`, which writes one
  `results-<axis>.json` per axis (schema: `:sage:testing:perfbench-core`); the thin
  `scripts/benchmark/device-<axis>.sh` wrappers run SAGE's shared device script, which keeps each device's
  result and judges nothing. Don't re-add harness code here; change it in SAGE.
  UI scenarios must start through the app's deep link (`sagesample://<route>`) rather than clicking
  through navigation, and there is no audio axis or media corpus. `TraceSection` is real on Android (Perfetto) and no-op on desktop/JS.
- **Search:** use `git grep`/`rg`; when using `find`/`grep`, prune `build/` and `.gradle/`.
  Generated Android lint/dependency XML is enormous.

## Worktrees

- Create a build-ready worktree with `scripts/dev/worktree-add.sh <name> [base-ref]` (copies
  `local.properties`, reference-clones SAGE); remove it with
  `scripts/dev/worktree-rm.sh <dir>`.
- Never `git stash` in a multi-worktree run: the stash is shared across linked worktrees.
- Check a worktree before hand-off with `scripts/dev/check-worktree-hygiene.sh [dir]`.

## Build / verify

```sh
./gradlew :apps:android:assembleDebug     # Android build
./gradlew :apps:android:installDebug      # install on an attached device
./gradlew :apps:jvm:run                   # run the Compose Desktop app
./gradlew :apps:server:run -Psage.js=true # build the browser bundle and serve it on :8080
./gradlew -Psage.js=true :apps:js:jsBrowserDistribution :apps:server:installDist
./gradlew ktlintCheck detekt              # lint — run BOTH, they gate commit/push
./gradlew ktlintFormat                    # auto-fix ktlint findings
./gradlew verifyPaparazziDebug            # check the committed screenshot goldens
./gradlew recordPaparazziDebug            # re-record goldens (intentional UI change only)
scripts/dev/paparazzi-diff.sh             # rank changed goldens + write review montages
./gradlew :uitest:jvmTest                 # UI specs over the real shell, headless desktop
./gradlew :uitest:connectedAndroidDeviceTest   # the same specs on an attached device
./gradlew :benchmark:compileBenchmarkKotlin          # compile the device benchmark APK
./gradlew :benchmark:connectedBenchmarkAndroidTest   # run both axes (physical device)
scripts/benchmark/device-ui.sh                       # measure the UI scroll axis on every attached device
scripts/benchmark/device-startup.sh                  # measure startup on every attached device
scripts/benchmark/device-ui.sh --scenario <id>       # measure one Scenario
./gradlew :sage:testing:perfbench-core:jvmTest \
  :sage:testing:perfbench-device:jvmTest :sage:testing:perfbench:deviceScriptTest   # harness host tests (SAGE)
scripts/ci/verify.sh                      # full CI-mirroring suite (web is opt-in)
scripts/ci/verify.sh --web                # ...plus the browser bundle + server distribution
```

- **Always run `scripts/ci/verify.sh` before any `git push`**, and only push when it reports
  `OVERALL: PASS`. Add `--web` when the change touches the browser app, the server or the
  repository split (the web suite is opt-in locally and runs as its own CI job). It mirrors
  `.github/workflows/ci.yml`, keeps going after a failure, and collates logs/reports/JUnit/APKs
  into `build/verification/` with a `summary.txt`.
  Scope it with `--list`, `--skip-apps`, `--rerun`, or task names.
- Heed its `WARNING:` lines: uncommitted changes or a SAGE commit that is not on a remote
  branch mean CI may not see what you tested.
- Kotlin and Android lint warnings, and Gradle deprecations, fail the build
  (`warningsAsErrors` and `org.gradle.warning.mode=fail` in `gradle.properties`). Fix the cause;
  don't suppress it.
- **CI mirrors the script; change them together.** CI has `static-analysis`, `unit-test`,
  `screenshot` (Paparazzi, LFS checkout), `android` (lint + debug/release APK), `jvm-app`
  (desktop jar), and `web` (Node 22 + Yarn 1.x, JS lint/bundle, server distribution) jobs, on
  Temurin 25 and SDK platform 37.1. Kotlin/JS uses the system Node/Yarn (`-Psage.js=true`); the root
  build (SAGE's `js-toolchain.gradle.kts`) disables the plugin's own download because `FAIL_ON_PROJECT_REPOS` rejects its project
  repositories.
- Gradle prints thousands of task lines: redirect a long run to a file and grep it
  (`./gradlew … > /tmp/build.log 2>&1`) rather than pulling them into context.
- The release APK is signed only when the signing passwords are in the environment; without them it
  is unsigned. Don't boot an AVD; stop after build + lint and hand device testing to the user.

## SAGE changes

`sage/` is a separate repository (`git@github.com:sigmabeta/sage.git`). Treat changes there as
needing explicit sign-off, and keep the two commits in order:

1. Land the SAGE change on `sage`'s `main` line through its normal PR flow.
2. Bump the gitlink here, then run `scripts/ci/verify.sh`.
3. Commit the bump in this repo (`git add sage && git commit -m "Bump SAGE"`).

Normal SAGE updates follow the same flow:

```sh
git -C sage fetch origin main
git -C sage checkout origin/main
scripts/ci/verify.sh
git add sage
git commit -m "Bump SAGE"
```

If a SAGE module is renamed, update the `libs.sage.*` alias used by the module that depends on
it (the catalog is SAGE's own `gradle/libs.versions.toml`).

## Push gate

Agents may push a branch, open a PR against `main`, and merge it, without asking each time.
`git push` requires all of the following — no exceptions for "tiny changes":

1. `scripts/ci/verify.sh` reports `OVERALL: PASS`.
2. The human has approved any changed goldens.
3. If the `sage` gitlink changed, the pinned commit is already on SAGE's remote.
   Verify with `git -C sage branch -r --contains "$(git rev-parse :sage)"`;
   otherwise CI's submodule checkout fails with `upload-pack: not our ref`.

Merge only when every CI check has passed on the PR's head commit
(`gh pr merge <n> --squash --match-head-commit <sha>`); never use `--admin` or `--auto`, and never
push to `main` directly.

Releases stay the human's call: don't push a version tag, touch the `release` branch or run
**Cut a release** without being asked. Never force-push.

## Layout

See [`docs/architecture.md § Layout`](docs/architecture.md#layout) for the file-by-file map. Top level: `apps/android/`
(Android application), `apps/jvm/` (Compose Desktop application), `benchmark/` (Android device
macrobenchmarks), `uitest/` (Compose UI specs, desktop + device), `core/ui/components/api/`
(`sampleRenderers`; the renderer suite itself is SAGE's `:common:ui:composables`),
`core/ui/shell/` (KMP Compose composition root + navigation host), `core/settings/`
and `core/viewmodel/`, `features/*` (pure JVM), `scripts/benchmark/` (thin per-axis device
wrappers), `scripts/ci/verify.sh` (CI mirror), `scripts/dev/` (agent tooling), `docs/agents/` (domain docs), `sage/` (submodule).

## Agent skills

### Issue tracker

Configured in the agent's machine-level instructions, not in this repo, so there is no
`docs/agents/issue-tracker.md`. `.scratch/` is read-only legacy history; never write new tickets
there.

### Triage labels

The five default roles, each label equal to its name (`needs-triage`, `needs-info`,
`ready-for-agent`, `ready-for-human`, `wontfix`). See `docs/agents/triage-labels.md`.

### Domain docs

Single-context: one `GLOSSARY.md` plus `docs/adr/` at the repo root. See
`docs/agents/domain.md`.

#!/usr/bin/env bash
#
# verify.sh — run the same verification tasks CI runs, summarize pass/fail, and collate every
# task's artifacts (lint/ktlint/detekt reports, JUnit XML, Paparazzi diffs, APKs) into one folder.
#
# It verifies the WORKING TREE, not the commit you're about to push: it warns (without failing)
# when there are uncommitted/untracked changes, when the SAGE submodule has local modifications,
# or when the pinned SAGE commit is not on any remote branch — CI checks the submodule out
# recursively, so that push would fail at checkout.
#
# Mirrors the gradle commands in .github/workflows/ci.yml. CI splits these across parallel jobs;
# locally they run sequentially with --continue-style independence: a failing task does NOT stop
# the others, so one run gives you the full picture. Differences from CI, on purpose: the Gradle
# daemon is left on (faster local reruns; CI uses --no-daemon) and --max-workers is left at the
# machine default.
#
# The `web` task is OPT-IN (`--web`, or naming `web` in the filter): it runs the Node/Yarn webpack
# bundle and the shippable server distribution, which needs Node 22 + Yarn 1.x on PATH and is much
# slower than the JVM tasks. A default run skips it. CI still runs it in its own `web` job.
#
# The `device-ui` / `device-startup` tasks are the ones CI does NOT mirror: each runs ONE on-device
# benchmark axis (scripts/benchmark/device-<axis>.sh) and reports what it
# measured. They are opt-in via their own flag and exit 3 to
# mean "skipped — no device", which the runner maps to SKIP instead of FAIL.
#
# Usage:
#   scripts/ci/verify.sh                     # run everything except the opt-in web suite
#   scripts/ci/verify.sh static-analysis unit-test   # run only the named task(s)
#   scripts/ci/verify.sh --skip-apps         # everything except lint + app builds (fast inner loop)
#   scripts/ci/verify.sh --web               # also run the browser bundle + server distribution
#   scripts/ci/verify.sh --device-ui         # also run the on-device UI-scroll benchmark
#   scripts/ci/verify.sh --device-startup    # also run the on-device startup benchmark
#   scripts/ci/verify.sh --rerun             # force every task to re-run (Gradle --rerun-tasks)
#   scripts/ci/verify.sh --list              # list task names
#   VERIFY_OUT=/tmp/v scripts/ci/verify.sh   # override the output folder
#
set -uo pipefail

# The runner lives in the SAGE submodule; say how to get it before sourcing a file that is not there.
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
if [ ! -f "$ROOT/sage/scripts/verify-lib.sh" ]; then
  echo "error: the SAGE submodule is not initialised (sage/scripts/verify-lib.sh is missing)." >&2
  echo "       run: git submodule update --init --recursive" >&2
  exit 2
fi
# shellcheck source=/dev/null
. "$ROOT/sage/scripts/verify-lib.sh"

VERIFY_ROOT="$ROOT"
# Match CI's caching flags; plain console so logs are grep-friendly.
VERIFY_GRADLE_FLAGS=(--build-cache --configuration-cache --console=plain)

# name | kind | command. Order = cheapest feedback first, then the jobs that need the Android SDK.
# Mirrors the CI jobs: static-analysis, unit-test, screenshot, android-lint + apk.
VERIFY_TASKS=(
  # Every SAGE repo copies SAGE's daemon JVM args verbatim so builds share daemons.
  "daemon-args|shell|sage/scripts/check-daemon-args.sh"
  # A user-facing SAGE event must take its text from a string resource, never a Kotlin literal
  # (sage/scripts/check-user-facing-strings.md). Cheapest check there is, so it runs early.
  "strings|shell|sage/scripts/check-user-facing-strings.sh --string-id-type SampleStringId"
  "static-analysis|gradle|ktlintCheck detekt androidApiCheck --continue"
  # Compiling the test APK is the only CI-sized check the benchmark module has; it is not run on a
  # device here (that is the opt-in device-* tasks below).
  "benchmark|gradle|:benchmark:compileBenchmarkKotlin"
  # The generic `test` lifecycle would also run each screenshot module's Paparazzi verify task;
  # those goldens are LFS objects and the dedicated `screenshot` task below owns them, so exclude
  # the modules here (the CI unit-test job does the same). The perfbench host tests (schema,
  # device-side logic, and the device script against stub adb/gradlew) live in SAGE and run
  # through the included build; the device script test needs bash and jq. :uitest:jvmTest drives
  # the real shell on the desktop (headless); its device half is a manual run, see uitest/README.md.
  "unit-test|gradle|test -x :features:browse:screenshot:test -x :features:contentdetail:screenshot:test -x :features:home:screenshot:test -x :features:listitems:screenshot:test -x :features:search:screenshot:test -x :features:login:screenshot:test -x :features:settings:screenshot:test :core:models:api:jvmTest :core:nav:jvmTest :core:settings:jvmTest :core:viewmodel:jvmTest :core:repository:api:jvmTest :core:repository:cache:jvmTest :core:repository:remote:jvmTest :core:database:jvmTest :core:identity:jvmTest :core:strings:real:jvmTest :core:telemetry:jvmTest :core:ui:shell:jvmTest :features:browse:jvmTest :features:contentdetail:jvmTest :features:home:jvmTest :features:listitems:jvmTest :features:login:jvmTest :features:search:jvmTest :features:settings:jvmTest :uitest:jvmTest :sage:testing:perfbench-core:jvmTest :sage:testing:perfbench-device:jvmTest :sage:testing:perfbench:deviceScriptTest :apps:server:test --continue"
  "screenshot|gradle|verifyPaparazziDebug --continue"
  "android-lint|gradle|:apps:android:lintRelease"
  "apk|gradle|:apps:android:assembleDebug :apps:android:assembleRelease"
  "jvm-app|gradle|:apps:jvm:assemble"
  # Browser client + the server distribution that ships it. Needs Node 22 + Yarn 1.x on PATH and
  # -Psage.js=true (the JS modules are gated behind that flag).
  "web|gradle|-Psage.js=true :apps:js:ktlintCheck :apps:js:detekt :apps:js:jsBrowserDistribution :apps:server:installDist"
  # The app's own script tests (scripts/tests/*-test.sh), run with /bin/bash; they need no build,
  # device or network. SAGE's runner tests live in SAGE.
  "shell-test|shell|scripts/tests/verify-test.sh"
  # Validate .sage/download-page.conf with SAGE's shared generator; no gh, no network, no build.
  "download-page|shell|scripts/ci/gen-download-page.sh --check"
)
# The on-device tasks: one per axis, each running scripts/benchmark/device-<axis>.sh (not Gradle).
# The script exits 3 to mean "skipped — no device", which the runner maps to SKIP instead of FAIL.
# SAGE's helper adds the rows, marks them opt-in, and collects and describes their results.
verify_device_tasks ui startup
# Opt-in: run only when named or enabled by a flag below.
VERIFY_OPT_IN="web"
# The screenshot/lint/APK/JVM-build/web tasks are the heavy ones: they need an Android SDK
# (local.properties / ANDROID_HOME), package the desktop app, or run the Node/Yarn browser build.
# --skip-apps leaves them out for a quick inner loop.
VERIFY_HEAVY="benchmark screenshot android-lint apk jvm-app web"
VERIFY_FLAGS=("--web|web" "--device-ui|device-ui" "--device-startup|device-startup")

verify_collect() {
  if verify_ran apk && [ -d apps/android/build/outputs/apk ]; then
    mkdir -p "$VERIFY_OUT_DIR/apk"; cp -r apps/android/build/outputs/apk/. "$VERIFY_OUT_DIR/apk/"
  fi
  # Paparazzi failure / diff images live under build/paparazzi, not build/reports.
  if verify_ran screenshot; then verify_collect_tree build/paparazzi paparazzi; fi
  # A failed UI spec leaves a screenshot and a semantics dump here.
  if verify_ran unit-test; then verify_collect_tree build/uitest-failures uitest-failures; fi
}

verify_describe() {
  verify_desc paparazzi      "screenshot diff/failure images (per module)"
  verify_desc uitest-failures "screenshot + semantics dump of each failed UI spec (uitest/build/uitest-failures)"
  verify_desc apk            "debug + release APKs (apps/android/build/outputs/apk; release is signed only when the signing passwords are set)"
}

verify_main "$@"

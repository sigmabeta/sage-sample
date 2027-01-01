#!/usr/bin/env bash
#
# verify-test.sh — tests for scripts/ci/verify.sh without a build, a device or a network: the task
# list and its order, the flags, a device axis with no device, and a failing task. SAGE's app-test
# harness supplies the scratch app, the stub ./gradlew and the assertions; the runner itself is
# tested in SAGE (sage/scripts/tests/verify-lib-test.sh).
#
# Usage: /bin/bash scripts/tests/verify-test.sh
set -uo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO="$(cd "$HERE/../.." && pwd)"
# shellcheck source=/dev/null
. "$REPO/sage/scripts/app-test/harness.sh"

app_test_init "$REPO"

# The tasks the wrapper runs are stubs: the shell-test row (this test, from the app root), the
# download-page config check and the two device axes. Everything else goes through the harness's
# stub ./gradlew.
scratch_app() { # scratch_app <case>
  app_test_new_app "$1"
  # daemon-args reads the app's gradle.properties against SAGE's; give the scratch app SAGE's two lines
  # so it matches by construction. Drift is the gate's job, not this test's.
  {
    grep '^org.gradle.jvmargs=' "$REPO/sage/gradle.properties"
    grep '^kotlin.daemon.jvmargs=' "$REPO/sage/gradle.properties"
  } > "$APP/gradle.properties"
  git -C "$APP" add -A
  git -C "$APP" commit -q -m properties
  app_test_stub scripts/tests/verify-test.sh
  app_test_stub scripts/ci/gen-download-page.sh
  app_test_stub scripts/benchmark/device-ui.sh STUB_DEVICE_RC
  app_test_stub scripts/benchmark/device-startup.sh STUB_DEVICE_RC
}

# ---- the task list and the options the script documents -----------------------------------------
scratch_app list

app_test_run -- --list
assert_rc "--list exits 0" 0 "$RC"
assert_eq "--list names every task, in order" \
  "daemon-args strings static-analysis benchmark unit-test screenshot android-lint apk jvm-app web shell-test download-page device-ui device-startup" \
  "$(echo $OUT)"

app_test_run -- --help
assert_rc "--help exits 0" 0 "$RC"
assert_contains "--help documents the device flags" "$OUT" "--device-startup"
assert_contains "--help documents the web flag" "$OUT" "--web"

app_test_run -- --bogus
assert_rc "unknown option exits 2" 2 "$RC"
app_test_run -- nope
assert_rc "unknown task exits 2" 2 "$RC"

# ---- a default run, and --skip-apps --------------------------------------------------------------
scratch_app default

app_test_run --
assert_rc "a default run passes" 0 "$RC"
assert_contains "a default run runs the APK build" "$CALLS" "assembleDebug"
assert_contains "a default run runs the script tests" "$CALLS" "verify-test.sh"
assert_contains "a default run runs the download-page config check" "$CALLS" "gen-download-page.sh --check"
assert_contains "a default run reports the download-page task" "$OUT" "──▶ download-page"
assert_contains "a default run runs the daemon-args check" "$OUT" "──▶ daemon-args"
assert_contains "a default run runs the user-facing-strings check" "$OUT" "──▶ strings"
assert_not_contains "a default run leaves the web build out" "$CALLS" "-Psage.js=true"
assert_not_contains "a default run leaves the device axes out" "$CALLS" "device-ui.sh"
assert_contains "the summary says the run passed" "$(cat "$APP/build/verification/summary.txt")" "OVERALL: PASS"

app_test_run -- --skip-apps
assert_rc "--skip-apps passes" 0 "$RC"
assert_not_contains "--skip-apps leaves out the APK build" "$CALLS" "assembleDebug"
assert_contains "--skip-apps keeps the unit tests" "$CALLS" "jvmTest"

# ---- --web: the JS flag reaches Gradle, and only when asked --------------------------------------
app_test_run -- --web
assert_rc "--web passes" 0 "$RC"
assert_contains "--web runs the web task with -Psage.js=true" "$CALLS" "-Psage.js=true"
assert_contains "--web builds the server distribution" "$CALLS" ":apps:server:installDist"

# ---- a device axis: exit 3 is a SKIP, not a failure, and its flag enables it ----------------------
app_test_run STUB_DEVICE_RC=3 -- device-ui
assert_rc "a device axis with no device does not fail the run" 0 "$RC"
assert_contains "…and is reported as SKIP" "$(cat "$APP/build/verification/summary.txt")" "device-ui"
assert_contains "…in the summary" "$OUT" "SKIP"

app_test_run -- --device-startup
assert_rc "--device-startup passes" 0 "$RC"
assert_contains "--device-startup runs the startup axis" "$CALLS" "device-startup.sh"

# ---- a failing task fails the run, and the others still ran ---------------------------------------
app_test_run STUB_GRADLE_RC=1 -- static-analysis
assert_rc "a failing task fails the run" 1 "$RC"
assert_contains "…in the summary" "$(cat "$APP/build/verification/summary.txt")" "OVERALL: FAIL"

app_test_run STUB_FAIL=detekt -- static-analysis benchmark
assert_rc "a failing Gradle task fails the run" 1 "$RC"
assert_contains "…after the other tasks ran" "$CALLS" "compileBenchmarkKotlin"

# ---- --rerun reaches Gradle ----------------------------------------------------------------------
app_test_run -- --rerun static-analysis
assert_contains "--rerun passes --rerun-tasks to Gradle" "$CALLS" "--rerun-tasks"

# ---- no SAGE submodule: the script says what to do ------------------------------------------------
app_test_new_app nosage --no-sage
app_test_run_in "$APP" --
assert_rc "no submodule exits 2" 2 "$RC"
assert_contains "no submodule prints the init hint" "$ERR" "git submodule update --init"

app_test_summary

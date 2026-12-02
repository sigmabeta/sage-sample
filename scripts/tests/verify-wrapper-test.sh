#!/usr/bin/env bash
#
# verify-wrapper-test.sh — checks that scripts/ci/verify.sh still exposes every task and flag the
# sample has, on top of SAGE's runner, and that it explains a missing submodule. It runs the script
# in a throwaway app root (a stub ./gradlew, a throwaway HOME); SAGE's own runner tests live in SAGE.
#
# Usage: /bin/bash scripts/tests/verify-wrapper-test.sh
set -uo pipefail

REPO="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
export HOME="$TMP/home"; mkdir -p "$HOME"

pass=0; fail=0
check() { # check <description> <condition-exit-status>
  if [ "$2" -eq 0 ]; then pass=$((pass + 1)); else fail=$((fail + 1)); echo "FAIL: $1"; fi
}
has() { printf '%s' "$1" | grep -q -- "$2"; }

APP="$TMP/app"
mkdir -p "$APP/scripts/ci" "$APP/scripts/benchmark"
cp "$REPO/scripts/ci/verify.sh" "$APP/scripts/ci/"
printf '#!/bin/sh\necho "gradle $*"\n' >"$APP/gradlew"; chmod +x "$APP/gradlew"
printf '#!/bin/sh\nexit 3\n' >"$APP/scripts/benchmark/device-ui.sh"
printf '#!/bin/sh\nexit 0\n' >"$APP/scripts/benchmark/device-startup.sh"
chmod +x "$APP"/scripts/benchmark/*.sh
(cd "$APP" && git init -q)

# Without the SAGE submodule the script says what to do, instead of failing on a missing file.
out="$(cd "$APP" && /bin/bash scripts/ci/verify.sh 2>&1)"; rc=$?
check "missing submodule exits 2" "$([ "$rc" -eq 2 ]; echo $?)"
check "missing submodule prints the init hint" "$(has "$out" 'git submodule update --init'; echo $?)"

mkdir -p "$APP/sage"; cp -R "$REPO/sage/scripts" "$APP/sage/scripts"

out="$(cd "$APP" && /bin/bash scripts/ci/verify.sh --list 2>&1)"
expected="static-analysis benchmark unit-test screenshot android-lint apk jvm-app web device-ui device-startup"
check "--list names every task in order" "$([ "$(printf '%s' "$out" | tr '\n' ' ' | sed 's/ $//')" = "$expected" ]; echo $?)"

out="$(cd "$APP" && /bin/bash scripts/ci/verify.sh --help 2>&1)"
check "--help prints the header" "$(has "$out" '--device-startup'; echo $?)"

out="$(cd "$APP" && /bin/bash scripts/ci/verify.sh --bogus 2>&1)"; rc=$?
check "unknown option exits 2" "$([ "$rc" -eq 2 ]; echo $?)"
out="$(cd "$APP" && /bin/bash scripts/ci/verify.sh nope 2>&1)"; rc=$?
check "unknown task exits 2" "$([ "$rc" -eq 2 ]; echo $?)"

# A default run leaves the opt-in tasks out; --skip-apps leaves the heavy ones out too.
out="$(cd "$APP" && /bin/bash scripts/ci/verify.sh 2>&1)"; rc=$?
check "default run passes" "$([ "$rc" -eq 0 ]; echo $?)"
check "default run skips web" "$(has "$out" '──▶ web'; [ $? -ne 0 ]; echo $?)"
check "default run skips the device tasks" "$(has "$out" '──▶ device-'; [ $? -ne 0 ]; echo $?)"
check "default run runs apk" "$(has "$out" '──▶ apk'; echo $?)"
out="$(cd "$APP" && /bin/bash scripts/ci/verify.sh --skip-apps 2>&1)"
check "--skip-apps leaves out apk" "$(has "$out" '──▶ apk'; [ $? -ne 0 ]; echo $?)"
check "--skip-apps keeps unit-test" "$(has "$out" 'unit-test'; echo $?)"

# --web runs the web task with the JS flag; a named task narrows the run.
(cd "$APP" && /bin/bash scripts/ci/verify.sh --web web >/dev/null 2>&1)
check "--web runs gradle with -Psage.js=true" "$(grep -q -- '-Psage.js=true' "$APP/build/verification/logs/web.log"; echo $?)"

# A device task's exit 3 is a SKIP, not a failure, and its flag enables it.
out="$(cd "$APP" && /bin/bash scripts/ci/verify.sh --device-ui --device-startup static-analysis device-ui 2>&1)"; rc=$?
check "device skip does not fail the run" "$([ "$rc" -eq 0 ]; echo $?)"
check "device-ui is reported SKIP" "$(grep -q 'device-ui *SKIP' "$APP/build/verification/summary.txt"; echo $?)"
(cd "$APP" && /bin/bash scripts/ci/verify.sh --device-startup >/dev/null 2>&1)
check "--device-startup runs the startup task" "$(grep -q 'device-startup *PASS' "$APP/build/verification/summary.txt"; echo $?)"

# --rerun reaches Gradle.
(cd "$APP" && /bin/bash scripts/ci/verify.sh --rerun static-analysis >/dev/null 2>&1)
check "--rerun passes --rerun-tasks to gradle" "$(grep -q -- '--rerun-tasks' "$APP/build/verification/logs/static-analysis.log"; echo $?)"

echo "verify-wrapper-test: $pass passed, $fail failed"
[ "$fail" -eq 0 ]

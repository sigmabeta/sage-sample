#!/usr/bin/env bash
#
# worktree-wrappers-test.sh — checks that scripts/dev/worktree-add.sh, worktree-rm.sh and
# check-worktree-hygiene.sh hand the sample's parameters to SAGE's scripts, and explain a missing
# submodule. SAGE's scripts get stand-ins that print their arguments, so nothing is created or
# deleted; the real behaviour is tested in SAGE (sage/scripts/tests/worktree-scripts-test.sh).
#
# Usage: /bin/bash scripts/tests/worktree-wrappers-test.sh
set -uo pipefail

REPO="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
export HOME="$TMP/home"; mkdir -p "$HOME"

pass=0; fail=0
check() { if [ "$2" -eq 0 ]; then pass=$((pass + 1)); else fail=$((fail + 1)); echo "FAIL: $1"; fi; }

APP="$TMP/app"
mkdir -p "$APP/scripts/dev"
for s in worktree-add worktree-rm check-worktree-hygiene; do cp "$REPO/scripts/dev/$s.sh" "$APP/scripts/dev/"; done
APP="$(cd "$APP" && pwd -P)"

for s in worktree-add worktree-rm check-worktree-hygiene; do
  out="$(/bin/bash "$APP/scripts/dev/$s.sh" x 2>&1)"; rc=$?
  check "$s: missing submodule exits 2" "$([ "$rc" -eq 2 ]; echo $?)"
  check "$s: missing submodule prints the init hint" "$(printf '%s' "$out" | grep -q 'git submodule update --init'; echo $?)"
done

mkdir -p "$APP/sage/scripts"
for s in worktree-add worktree-rm check-worktree-hygiene; do
  printf '#!/bin/sh\nprintf "%%s\\n" "$@"\n' >"$APP/sage/scripts/$s.sh"; chmod +x "$APP/sage/scripts/$s.sh"
done

out="$(/bin/bash "$APP/scripts/dev/worktree-add.sh" my-ticket main --no-submodule | tr '\n' ' ')"
check "worktree-add passes repo, submodule, branch prefix and the caller's arguments" \
  "$([ "$out" = "--repo $APP --submodule sage --branch-prefix worktree/ my-ticket main --no-submodule " ]; echo $?)"
out="$(/bin/bash "$APP/scripts/dev/worktree-rm.sh" --force "$TMP/wt" | tr '\n' ' ')"
check "worktree-rm passes its arguments through" "$([ "$out" = "--force $TMP/wt " ]; echo $?)"
out="$(/bin/bash "$APP/scripts/dev/check-worktree-hygiene.sh" "$TMP/wt" | tr '\n' ' ')"
check "check-worktree-hygiene passes repo, submodule, stray dir and the directory" \
  "$([ "$out" = "--repo $APP --submodule sage --stray .scratch $TMP/wt " ]; echo $?)"

echo "worktree-wrappers-test: $pass passed, $fail failed"
[ "$fail" -eq 0 ]

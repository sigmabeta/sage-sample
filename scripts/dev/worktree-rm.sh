#!/usr/bin/env bash
#
# worktree-rm.sh — remove worktrees that contain the SAGE submodule, after checking that no work
# would be lost (a thin wrapper over SAGE's sage/scripts/worktree-rm.sh; --help for the details).
#
# Usage:
#   scripts/dev/worktree-rm.sh [--force] <dir>...
#
set -uo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
if [ ! -f "$ROOT/sage/scripts/worktree-rm.sh" ]; then
  echo "error: the SAGE submodule is not initialised (sage/scripts/worktree-rm.sh is missing)." >&2
  echo "       run: git submodule update --init --recursive" >&2
  exit 2
fi
exec "$ROOT/sage/scripts/worktree-rm.sh" "$@"

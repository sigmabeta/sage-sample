#!/usr/bin/env bash
#
# worktree-add.sh — create a build-ready worktree for a ticket or chore branch (a thin wrapper over
# SAGE's sage/scripts/worktree-add.sh; run it with --help for every option).
#
# Copies local.properties and populates the SAGE submodule as a reference clone of this checkout's.
#
# Usage:
#   scripts/dev/worktree-add.sh <name> [base-ref] [--branch <branch>] [--dir <path>] [--no-submodule]
#
# Defaults: base-ref HEAD, branch worktree/<name>, dir ${WORKTREE_BASE:-<repo>-worktrees}/<name>
#
set -uo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
if [ ! -f "$ROOT/sage/scripts/worktree-add.sh" ]; then
  echo "error: the SAGE submodule is not initialised (sage/scripts/worktree-add.sh is missing)." >&2
  echo "       run: git submodule update --init --recursive" >&2
  exit 2
fi
exec "$ROOT/sage/scripts/worktree-add.sh" --repo "$ROOT" --submodule sage --branch-prefix worktree/ "$@"

#!/usr/bin/env bash
#
# check-worktree-hygiene.sh — pre-merge/pre-handoff checks for a ticket worktree (a thin wrapper over
# SAGE's sage/scripts/check-worktree-hygiene.sh; --help for the options).
#
# Fails when the tree is dirty, a stash exists (the stash is shared across linked worktrees), the
# SAGE submodule is out of date, or the pinned SAGE commit is not on a remote branch. A linked
# worktree holding a .scratch directory fails too. A detached HEAD is a warning.
#
# Usage:
#   scripts/dev/check-worktree-hygiene.sh [dir]
#
set -uo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
if [ ! -f "$ROOT/sage/scripts/check-worktree-hygiene.sh" ]; then
  echo "error: the SAGE submodule is not initialised (sage/scripts/check-worktree-hygiene.sh is missing)." >&2
  echo "       run: git submodule update --init --recursive" >&2
  exit 2
fi
exec "$ROOT/sage/scripts/check-worktree-hygiene.sh" --repo "$ROOT" --submodule sage --stray .scratch "$@"

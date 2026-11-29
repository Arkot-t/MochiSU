#!/bin/sh
# Build a brand-new repository with fresh history, ready to push to a new GitHub account.
#   scripts/export-clean.sh <output-dir> [owner/repo]
# - Takes the CURRENT contents of the branches main, hoshi and susfs of this checkout (not their history).
# - main gets one commit; hoshi and susfs branch from it with one commit each, so "merge main into hoshi/susfs" keeps working.
# - Nothing from the old history is carried over (author e-mails, old commit messages, old branches such as a06-kernel).
# - If you give owner/repo, scripts/set-repo-url.sh is run first so every link points at the new home.
# Author of the new commits: GIT_AUTHOR_NAME / GIT_AUTHOR_EMAIL (default: "MochiSU" <noreply@users.noreply.github.com>).
set -eu
OUT="${1:?usage: $0 <output-dir> [owner/repo]}"
SLUG="${2:-}"
SRC="$(cd "$(dirname "$0")/.." && pwd)"
[ -e "$OUT" ] && { echo "$OUT already exists, choose a new folder" >&2; exit 1; }
export GIT_AUTHOR_NAME="${GIT_AUTHOR_NAME:-MochiSU}" GIT_COMMITTER_NAME="${GIT_AUTHOR_NAME:-MochiSU}"
export GIT_AUTHOR_EMAIL="${GIT_AUTHOR_EMAIL:-noreply@users.noreply.github.com}" GIT_COMMITTER_EMAIL="${GIT_AUTHOR_EMAIL:-noreply@users.noreply.github.com}"

for b in main hoshi susfs; do
  git -C "$SRC" rev-parse --verify -q "$b" >/dev/null || { echo "branch $b is missing in $SRC" >&2; exit 1; }
done
mkdir -p "$OUT" && git -C "$OUT" init -q -b main

put() {  # put <branch>: replace the work tree of $OUT with that branch's files
  find "$OUT" -mindepth 1 -maxdepth 1 ! -name .git -exec rm -rf {} +
  git -C "$SRC" archive "$1" | tar -x -C "$OUT"
  if [ -n "$SLUG" ]; then sh "$OUT/scripts/set-repo-url.sh" "$SLUG" >/dev/null; fi
}

put main
git -C "$OUT" add -A && git -C "$OUT" commit -q -m "MochiSU: initial public release (edition: Mochi, any phone)"
for b in hoshi susfs; do
  git -C "$OUT" checkout -q -b "$b" main
  put "$b"
  git -C "$OUT" add -A
  git -C "$OUT" commit -q --allow-empty -m "MochiSU: $b edition (differences from main)"
done
git -C "$OUT" checkout -q main
echo "Fresh repository in $OUT:"; git -C "$OUT" log --all --oneline --decorate | cat

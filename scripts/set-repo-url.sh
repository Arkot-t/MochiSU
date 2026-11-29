#!/bin/sh
# Point every hard-coded link at the repository the project lives in now.
#   scripts/set-repo-url.sh <owner>/<repo>
# Run it once after moving the project to a new GitHub account. It changes:
#   kernel/setup.sh                       (the curl one-liner and the default owner/repo)
#   manager/app/.../ui/screen/Home.kt     (the maintainer link on the About card)
#   manager/app/src/main/res/values/strings.xml  (the "report an issue" link)
# The in-app updater is separate: build with -PBAKASU_UPDATE_REPO=<owner>/<repo> (empty = updater off).
set -eu
case "${1:-}" in
  */*) ;;
  *) echo "usage: $0 <owner>/<repo>   e.g. $0 my-account/MochiSU" >&2; exit 2 ;;
esac
OWNER="${1%%/*}"; REPO="${1#*/}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
# every spelling of the old location, replaced in one pass
for f in kernel/setup.sh \
         manager/app/src/main/java/io/github/cat323/bakasu/ui/screen/Home.kt \
         manager/app/src/main/res/values/strings.xml; do
  [ -f "$ROOT/$f" ] || { echo "missing $f" >&2; exit 1; }
  sed -i \
    -e "s#github.com/Cat-323/BakaSU-Next#github.com/$OWNER/$REPO#g" \
    -e "s#githubusercontent.com/Cat-323/BakaSU-Next#githubusercontent.com/$OWNER/$REPO#g" \
    -e "s#BAKASU_OWNER:-cat-323#BAKASU_OWNER:-$OWNER#" \
    -e "s#BAKASU_REPO:-BakaSU-Next#BAKASU_REPO:-$REPO#" \
    -e "s#login = \"cat-323\"#login = \"$OWNER\"#" \
    "$ROOT/$f"
done
echo "Links now point at https://github.com/$OWNER/$REPO"
grep -rn 'Cat-323\|cat-323' "$ROOT/kernel/setup.sh" "$ROOT/manager/app/src/main/res/values/strings.xml" \
     "$ROOT/manager/app/src/main/java/io/github/cat323/bakasu/ui/screen/Home.kt" || echo "No old link left in those files."

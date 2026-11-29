#!/usr/bin/env bash
# One-shot: integrate the driver, add hooks if the kernel needs them, and produce a
# verified .config. This is what the build workflows call.
#
#   prepare.sh --kernel <src> --out <dir> --defconfig <name> [--fragment <name>]...
#              [--profile nongki|samsung] [--driver auto|legacy|dev] [--hook-mode auto|...]
#              [--keep-protections] [--extra-config <file>] [--arch arm64]
#              [--version N] [--tag vX.Y.Z] -- <make args>
set -euo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

INTEGRATE=() CONFIGURE=() KERNEL=""
while [ $# -gt 0 ]; do
    case "$1" in
        --kernel) KERNEL="$2"; INTEGRATE+=(--kernel "$2"); CONFIGURE+=(--kernel "$2"); shift 2 ;;
        --driver | --version | --tag) INTEGRATE+=("$1" "$2"); shift 2 ;;
        --out | --arch | --defconfig | --fragment | --profile | --hook-mode | --extra-config)
            CONFIGURE+=("$1" "$2"); shift 2 ;;
        --keep-protections) CONFIGURE+=("$1"); shift ;;
        --) shift; break ;;
        *) echo "prepare.sh: unknown argument $1" >&2; exit 1 ;;
    esac
done
[ -n "$KERNEL" ] || { echo "prepare.sh: --kernel is required" >&2; exit 1; }

"$HERE/integrate.sh" "${INTEGRATE[@]}"
"$HERE/configure.sh" "${CONFIGURE[@]}" --apply-hooks -- "$@"

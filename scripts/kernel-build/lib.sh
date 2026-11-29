#!/usr/bin/env bash
# Shared helpers for the kernel build scripts. Source it, don't run it.

log() { printf '[bakasu] %s\n' "$*" >&2; }
warn() { printf '[bakasu] WARNING: %s\n' "$*" >&2; [ -z "${GITHUB_ACTIONS:-}" ] || printf '::warning::%s\n' "$*"; }
die() {
    printf '[bakasu] ERROR: %s\n' "$*" >&2
    [ -z "${GITHUB_ACTIONS:-}" ] || printf '::error::%s\n' "$*"
    exit 1
}

# kernel_version <source-root>  ->  "MAJOR MINOR SUBLEVEL"
kernel_version() {
    local mk="$1/Makefile" v p s
    v="$(sed -n 's/^VERSION[[:space:]]*=[[:space:]]*\([0-9]\+\).*/\1/p' "$mk" | head -1)"
    p="$(sed -n 's/^PATCHLEVEL[[:space:]]*=[[:space:]]*\([0-9]\+\).*/\1/p' "$mk" | head -1)"
    s="$(sed -n 's/^SUBLEVEL[[:space:]]*=[[:space:]]*\([0-9]\+\).*/\1/p' "$mk" | head -1)"
    [ -n "$v" ] && [ -n "$p" ] || die "cannot read the kernel version from $mk"
    echo "$v $p ${s:-0}"
}

#!/usr/bin/env bash
# Post-build checks on a finished kernel build. Catches the builds that compile fine
# and then either never grant root or are not what the release claims to be.
#
#   verify_image.sh --out <build dir> [--kernel <root>] [--hook-mode auto|...]
#
# Checks (each one fails the script):
#   * an Image exists and is not suspiciously small
#   * the resolved .config has CONFIG_KSU=y and the hook mode the build was meant to use
#   * vmlinux contains the driver (ksu_* symbols) and its core entry points
#   * manual mode: every patched kernel object really references the hook
#   * the MochiSU manager certificate hash is embedded, so the kernel trusts only that app
set -euo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=lib.sh
. "$HERE/lib.sh"

OUT="" KERNEL="" HOOK_MODE=""
while [ $# -gt 0 ]; do
    case "$1" in
        --out) OUT="$2"; shift 2 ;;
        --kernel) KERNEL="$2"; shift 2 ;;
        --hook-mode) HOOK_MODE="$2"; shift 2 ;;
        *) die "unknown argument: $1" ;;
    esac
done
[ -d "$OUT" ] || die "usage: verify_image.sh --out BUILD_DIR"
OUT="$(cd "$OUT" && pwd)"

ENV_FILE=""
for c in "$KERNEL/.bakasu-integration.env" "$KERNEL/common/.bakasu-integration.env"; do
    [ -n "$KERNEL" ] && [ -f "$c" ] && ENV_FILE="$c" && break
done
# shellcheck disable=SC1090
[ -z "$ENV_FILE" ] || . "$ENV_FILE"
[ -n "$HOOK_MODE" ] || HOOK_MODE="$(cat "$OUT/.bakasu-hook-mode" 2>/dev/null || echo unknown)"

fail=0
ok() { printf '  ok     %s\n' "$*"; }
bad() { printf '  FAILED %s\n' "$*"; fail=$((fail + 1)); }
# expect <ok message> <failure message> -- <command...>
expect() { local o="$1" b="$2"; shift 3; if "$@"; then ok "$o"; else bad "$b"; fi; }

# ---- image ----------------------------------------------------------------------------
IMG=""
for n in Image.gz-dtb Image.lz4-dtb Image.gz Image.lz4 Image; do
    [ -f "$OUT/arch/arm64/boot/$n" ] && IMG="$OUT/arch/arm64/boot/$n" && break
done
if [ -z "$IMG" ]; then
    bad "no kernel Image under $OUT/arch/arm64/boot"
else
    size=$(stat -c %s "$IMG")
    if [ "$size" -lt 4000000 ]; then bad "$(basename "$IMG") is only $size bytes (a real arm64 kernel is several MB)"; else ok "$(basename "$IMG") $((size / 1024)) KiB"; fi
fi

# ---- config ---------------------------------------------------------------------------
CFG="$OUT/.config"
if grep -q '^CONFIG_KSU=y$' "$CFG" 2>/dev/null; then ok "CONFIG_KSU=y"; else bad "CONFIG_KSU=y is not in the final .config"; fi
if [ "$HOOK_MODE" = "manual" ]; then
    expect "CONFIG_KSU_MANUAL_HOOK=y" "manual hook mode lost in .config" -- grep -q '^CONFIG_KSU_MANUAL_HOOK=y$' "$CFG"
elif [ "$HOOK_MODE" = "syscall-table" ]; then
    expect "CONFIG_KSU_SYSCALL_TABLE_HOOK=y" "syscall-table hook mode lost in .config" -- grep -q '^CONFIG_KSU_SYSCALL_TABLE_HOOK=y$' "$CFG"
fi

# ---- driver is really inside vmlinux ---------------------------------------------------------
NM="${NM:-nm}"
if [ -f "$OUT/vmlinux" ]; then
    syms="$("$NM" "$OUT/vmlinux" 2>/dev/null | awk '{print $NF}' | grep -E '^ksu_|^kernelsu' || true)"
    count=$(printf '%s\n' "$syms" | grep -c . || true)
    if [ "$count" -ge 40 ]; then ok "$count ksu_* symbols in vmlinux"; else bad "only $count ksu_* symbols in vmlinux (driver not linked in?)"; fi
    for s in ksu_handle_setresuid ksu_handle_sys_reboot; do
        if [ "${BAKASU_DRIVER:-}" = "dev" ] && [ "$s" = ksu_handle_sys_reboot ]; then continue; fi
        expect "symbol $s" "symbol $s missing from vmlinux" -- grep -qx "$s" <<<"$syms"
    done
else
    bad "no vmlinux in $OUT (needed to inspect symbols)"
fi

# ---- manual mode: patched objects must reference the hooks -----------------------------------
if [ "$HOOK_MODE" = "manual" ]; then
    for pair in fs/exec.o:ksu_handle_execveat fs/open.o:ksu_handle_faccessat fs/read_write.o:ksu_handle_sys_read \
        fs/stat.o:ksu_handle_stat kernel/reboot.o:ksu_handle_sys_reboot drivers/input/input.o:ksu_handle_input_handle_event; do
        obj="${pair%%:*}" sym="${pair##*:}"
        if [ ! -f "$OUT/$obj" ]; then bad "$obj was not built"; continue; fi
        objsyms="$("$NM" "$OUT/$obj" 2>/dev/null | awk '{print $NF}')"
        expect "$obj calls $sym" "$obj does not reference $sym (hook missing)" -- grep -qx "$sym" <<<"$objsyms"
    done
fi

# ---- the pinned manager certificate ------------------------------------------------------------
# The hash is compared with strcmp(); clang turns that into immediate loads, so the text is
# usually NOT greppable in vmlinux. What is reliable is the compiler command recorded for the
# object that checks the manager (kbuild stores it in .apk_sign.o.cmd).
if [ -n "${BAKASU_SIG_HASH:-}" ]; then
    cmdfile="$(find "$OUT/drivers/kernelsu" -name '.apk_sign.o.cmd' 2>/dev/null | head -1)"
    if [ -z "$cmdfile" ]; then
        bad "apk_sign.o was not built: the driver cannot check the manager"
    else
        built_hash="$(grep -o 'EXPECTED_MANAGER_HASH=\\*"[0-9a-fA-F]*' "$cmdfile" | head -1 | grep -o '[0-9a-fA-F]\{64\}' || true)"
        built_size="$(grep -o 'EXPECTED_MANAGER_SIZE=[0-9a-fx]*' "$cmdfile" | head -1 | cut -d= -f2 || true)"
        want_size="$(printf '%d' "${BAKASU_SIG_SIZE:-0}")"
        if [ "$built_hash" != "$BAKASU_SIG_HASH" ]; then
            bad "the driver was compiled with manager hash '${built_hash:-none}', expected ${BAKASU_SIG_HASH:0:16}...: the kernel would trust the wrong manager"
        elif [ -n "$built_size" ] && [ "$(printf '%d' "$built_size")" != "$want_size" ]; then
            bad "the driver was compiled with manager size $built_size, expected ${BAKASU_SIG_SIZE}"
        else
            ok "the driver was compiled to trust only the MochiSU certificate (${BAKASU_SIG_HASH:0:16}..., size $BAKASU_SIG_SIZE)"
        fi
    fi
fi

# ---- release string -----------------------------------------------------------------------------
if [ -f "$OUT/include/config/kernel.release" ]; then ok "kernel release: $(cat "$OUT/include/config/kernel.release")"; fi

if [ "$fail" -gt 0 ]; then die "$fail verification check(s) failed. Do not flash this build"; fi
log "all verification checks passed"

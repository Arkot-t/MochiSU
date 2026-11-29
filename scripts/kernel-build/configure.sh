#!/usr/bin/env bash
# Generate and verify the kernel .config for a build with the driver built in.
#
#   configure.sh --kernel <root> --out <dir> --arch arm64 --defconfig <name>
#                [--fragment <name>]... [--profile nongki|samsung]
#                [--hook-mode auto|syscall-table|manual|kprobes]
#                [--extra-config <file>] [--keep-protections] [--apply-hooks]
#                -- <make args, e.g. CC=clang CROSS_COMPILE=aarch64-linux-gnu->
#
# Needs integrate.sh to have run first (it writes .bakasu-integration.env).
#
# Profile "samsung" turns OFF Samsung's own protections (UH/RKP/KDP/DEFEX/PROCA/FIVE/TIMA)
# found in the resolved config, which is what community kernels do to avoid boot loops:
# those features expect Samsung's hypervisor and break when the kernel is modified.
# Whatever remains enabled afterwards makes the script fail instead of producing a kernel
# that crashes at boot.
set -euo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=lib.sh
. "$HERE/lib.sh"

KERNEL="" OUT="" ARCH="arm64" DEFCONFIG="" PROFILE="nongki" HOOK_MODE="auto" EXTRA="" KEEP=0 APPLY_HOOKS=0
FRAGMENTS=()
MAKE_ARGS=()

while [ $# -gt 0 ]; do
    case "$1" in
        --kernel) KERNEL="$2"; shift 2 ;;
        --out) OUT="$2"; shift 2 ;;
        --arch) ARCH="$2"; shift 2 ;;
        --defconfig) DEFCONFIG="$2"; shift 2 ;;
        --fragment) FRAGMENTS+=("$2"); shift 2 ;;
        --profile) PROFILE="$2"; shift 2 ;;
        --hook-mode) HOOK_MODE="$2"; shift 2 ;;
        --extra-config) EXTRA="$2"; shift 2 ;;
        --keep-protections) KEEP=1; shift ;;
        --apply-hooks) APPLY_HOOKS=1; shift ;;
        --) shift; MAKE_ARGS=("$@"); break ;;
        *) die "unknown argument: $1" ;;
    esac
done
[ -n "$KERNEL" ] && [ -n "$OUT" ] && [ -n "$DEFCONFIG" ] || die "usage: configure.sh --kernel DIR --out DIR --defconfig NAME [...] -- MAKE_ARGS"

ENV_FILE="$KERNEL/.bakasu-integration.env"
[ -f "$ENV_FILE" ] || ENV_FILE="$KERNEL/common/.bakasu-integration.env"
[ -f "$ENV_FILE" ] || die "run integrate.sh first (no .bakasu-integration.env found)"
# shellcheck disable=SC1090
. "$ENV_FILE"
ROOT="$BAKASU_KERNEL_ROOT"
OUT="$(mkdir -p "$OUT" && cd "$OUT" && pwd)"

# ---- resolve the hook mode ---------------------------------------------------------
KMAJ="$BAKASU_KERNEL_MAJOR" KMIN="$BAKASU_KERNEL_MINOR"
pt_regs_abi=0
{ [ "$KMAJ" -gt 4 ] || { [ "$KMAJ" -eq 4 ] && [ "$KMIN" -ge 17 ]; }; } && pt_regs_abi=1

if [ "$BAKASU_DRIVER" = "legacy" ]; then
    if [ "$HOOK_MODE" = "auto" ]; then
        if [ "$ARCH" = "arm64" ] && [ "$pt_regs_abi" = 1 ]; then HOOK_MODE="syscall-table"; else HOOK_MODE="manual"; fi
    fi
    case "$HOOK_MODE" in
        syscall-table)
            [ "$pt_regs_abi" = 1 ] || die "syscall-table hooks need kernel >= 4.17 (this is $KMAJ.$KMIN). Use manual hooks"
            case "$ARCH" in arm64 | x86_64) ;; *) die "syscall-table hooks only support arm64 and x86_64" ;; esac ;;
        manual) ;;
        kprobes) warn "kprobes hooks are reported to be unreliable on 4.x kernels; if the phone boot-loops, use manual hooks" ;;
        *) die "--hook-mode must be auto, syscall-table, manual or kprobes" ;;
    esac
else
    HOOK_MODE="builtin"
fi
log "driver=$BAKASU_DRIVER hook-mode=$HOOK_MODE profile=$PROFILE kernel=$KMAJ.$KMIN"

# Manual hooks live in the kernel source. With --apply-hooks they are inserted (all or
# nothing); either way the script refuses to continue unless every required hook is there,
# because a kernel with CONFIG_KSU_MANUAL_HOOK and no hooks boots fine but never grants root.
if [ "$HOOK_MODE" = "manual" ]; then
    if [ "$APPLY_HOOKS" = 1 ]; then
        log "applying manual hooks"
        python3 "$HERE/apply_hooks.py" --kernel "$ROOT" || die "could not apply the manual hooks to this kernel (see above)"
    fi
    python3 "$HERE/apply_hooks.py" --kernel "$ROOT" --check >/dev/null 2>&1 \
        || die "manual hooks are not in the kernel source: pass --apply-hooks, or add them by hand (docs/KERNEL_BUILD.md)"
fi

mk() { make -C "$ROOT" O="$OUT" ARCH="$ARCH" "${MAKE_ARGS[@]}" "$@"; }
cfg() { "$ROOT/scripts/config" --file "$OUT/.config" "$@"; }

# ---- base config ------------------------------------------------------------------
log "make $DEFCONFIG"
mk "$DEFCONFIG" >"$OUT/defconfig.log" 2>&1 || { tail -20 "$OUT/defconfig.log" >&2; die "make $DEFCONFIG failed"; }

for f in "${FRAGMENTS[@]}"; do
    path="$ROOT/arch/$ARCH/configs/$f"
    [ -f "$path" ] || path="$ROOT/$f"
    [ -f "$path" ] || die "config fragment not found: $f"
    log "merging fragment $f"
    KCONFIG_CONFIG="$OUT/.config" "$ROOT/scripts/kconfig/merge_config.sh" -m -O "$OUT" "$OUT/.config" "$path" >"$OUT/merge.log" 2>&1 \
        || { tail -20 "$OUT/merge.log" >&2; die "merging $f failed"; }
done

# ---- apply one "CONFIG_X=value" line --------------------------------------------------
apply_line() {
    local line="$1" name val
    [[ "$line" =~ ^[[:space:]]*(CONFIG_)?([A-Za-z0-9_]+)=(.*)$ ]] || return 0
    name="${BASH_REMATCH[2]}"
    val="${BASH_REMATCH[3]}"
    case "$val" in
        y) cfg -e "$name" ;;
        n) cfg -d "$name" ;;
        m) cfg -m "$name" ;;
        \"*\") cfg --set-str "$name" "${val//\"/}" ;;
        *) cfg --set-val "$name" "$val" ;;
    esac
}

# ---- driver + hook mode ---------------------------------------------------------------
REQUIRE=("CONFIG_KSU=y")
apply_line CONFIG_KSU=y
apply_line CONFIG_KALLSYMS=y
apply_line CONFIG_KALLSYMS_ALL=y   # the driver resolves symbols (e.g. sys_call_table) by name
if [ "$BAKASU_DRIVER" = "legacy" ]; then
    case "$HOOK_MODE" in
        syscall-table)
            apply_line CONFIG_KSU_MANUAL_HOOK=n
            apply_line CONFIG_KSU_SYSCALL_TABLE_HOOK=y
            REQUIRE+=("CONFIG_KSU_SYSCALL_TABLE_HOOK=y" "CONFIG_KALLSYMS_ALL=y") ;;
        manual)
            apply_line CONFIG_KSU_MANUAL_HOOK=y
            REQUIRE+=("CONFIG_KSU_MANUAL_HOOK=y") ;;
        kprobes)
            apply_line CONFIG_KSU_MANUAL_HOOK=n
            apply_line CONFIG_KPROBES=y
            apply_line CONFIG_KRETPROBES=y
            apply_line CONFIG_KSU_KPROBES_HOOK=y
            REQUIRE+=("CONFIG_KPROBES=y" "CONFIG_KSU_KPROBES_HOOK=y") ;;
    esac
else
    apply_line CONFIG_KPROBES=y
    apply_line CONFIG_EXT4_FS=y
    REQUIRE+=("CONFIG_KPROBES=y" "CONFIG_EXT4_FS=y")
fi

# ---- Samsung profile --------------------------------------------------------------
FORBID=""
if [ "$PROFILE" = "samsung" ]; then
    # marker the manager app reads to show the Samsung edition (changes no driver behaviour)
    apply_line CONFIG_KSU_EDITION_HOSHI=y
    REQUIRE+=("CONFIG_KSU_EDITION_HOSHI=y")
    if [ "$KEEP" = 1 ]; then
        [ "$BAKASU_DRIVER" = "dev" ] || die "--keep-protections needs the current driver (kernel >= 5.10); the legacy driver refuses to build with Samsung protections on"
        log "keeping Samsung protections and enabling the driver's compatibility layer"
        apply_line CONFIG_KSU_SAMSUNG_KDP=y
        apply_line CONFIG_KSU_SAMSUNG_RKP=y
        apply_line CONFIG_KSU_SAMSUNG_DEFEX=y
        apply_line CONFIG_KSU_SAMSUNG_NO_PATCH_TEXT=y
        REQUIRE+=("CONFIG_KSU_SAMSUNG_RKP=y" "CONFIG_KSU_SAMSUNG_NO_PATCH_TEXT=y")
    else
        # Disable whatever Samsung security features this kernel has. Discovered from the
        # resolved config rather than hard-coded, because the names differ per generation.
        SAMSUNG_RX='^CONFIG_(UH|RKP|KDP|TIMA|DEFEX|SECURITY_DEFEX|PROCA|FIVE)(_[A-Z0-9_]+)?$'
        mapfile -t found < <(grep -E "^CONFIG_(UH|RKP|KDP|TIMA|DEFEX|SECURITY_DEFEX|PROCA|FIVE)(_[A-Z0-9_]+)?=[ym]$" "$OUT/.config" | cut -d= -f1)
        if [ "${#found[@]}" -eq 0 ]; then
            log "no Samsung protections (UH/RKP/KDP/DEFEX/PROCA/FIVE/TIMA) enabled in this config"
        else
            log "disabling ${#found[@]} Samsung protection options: ${found[*]}"
            for s in "${found[@]}"; do cfg -d "${s#CONFIG_}"; done
        fi
        FORBID="$SAMSUNG_RX"
    fi
fi

# ---- 32-bit compat vDSO ---------------------------------------------------------------
# Needs a separate ARM32 cross toolchain; with clang it often cannot even assemble. Without
# one the build dies at link time, so turn the (optional) compat vDSO off instead. 32-bit
# apps then use the plain syscall for time functions, which is slower but correct.
if [ "$ARCH" = "arm64" ] && grep -q '^CONFIG_COMPAT_VDSO=y' "$OUT/.config"; then
    arm32=0
    for a in "${MAKE_ARGS[@]}"; do case "$a" in CROSS_COMPILE_ARM32=?*) arm32=1 ;; esac; done
    if [ "$arm32" = 0 ]; then
        log "CONFIG_COMPAT_VDSO is on but no CROSS_COMPILE_ARM32 was given: disabling it (32-bit apps lose the vDSO fast path only)"
        cfg -d COMPAT_VDSO
    fi
fi

# ---- user supplied extras ---------------------------------------------------------
if [ -n "$EXTRA" ] && [ -f "$EXTRA" ]; then
    while IFS= read -r line || [ -n "$line" ]; do
        line="${line%%#*}"
        [ -n "${line//[[:space:]]/}" ] && apply_line "$line"
    done < "$EXTRA"
fi

# ---- resolve dependencies, then verify what survived ------------------------------------
mk olddefconfig >"$OUT/olddefconfig.log" 2>&1 || { tail -20 "$OUT/olddefconfig.log" >&2; die "make olddefconfig failed"; }

log "verifying the resolved .config"
chk=(python3 "$HERE/check_config.py" "$OUT/.config" --require "${REQUIRE[@]}"
    --warn CONFIG_SECURITY_SELINUX=y CONFIG_OVERLAY_FS=y CONFIG_MODULES=y)
[ -z "$FORBID" ] || chk+=(--forbid-regex "$FORBID")
"${chk[@]}" || die "the resolved .config is not what the driver needs (see above). Kconfig dropped an option because of a missing dependency"

# A stale auto.conf from an earlier configuration of the same build directory would make the
# next make read the old options; dropping it forces kbuild to regenerate it from .config.
rm -f "$OUT/include/config/auto.conf" "$OUT/include/config/auto.conf.cmd" "$OUT/include/generated/autoconf.h"

echo "$HOOK_MODE" > "$OUT/.bakasu-hook-mode"
log ".config ready: $OUT/.config"

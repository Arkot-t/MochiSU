#!/usr/bin/env bash
# Look at a kernel source tree and tell you what you need to know before building it.
#
#   detect.sh --kernel <source> [--match <word>] [--defconfig <name> [--fragment <name>]...]
#
# Without --defconfig it prints the kernel version, which driver and hook mode apply, whether it
# is a Samsung tree and of which era, and (with --match) the defconfigs and fragments whose
# name contains the word, e.g. --match beryllium or --match x1q.
# With --defconfig it scans those files for Samsung protections and other things that decide
# whether the build can work. This is a static text scan: the real, authoritative check is the
# resolved .config that build.sh verifies.
set -euo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=lib.sh
. "$HERE/lib.sh"

KERNEL="" MATCH="" DEFCONFIG=""
FRAGMENTS=()
while [ $# -gt 0 ]; do
    case "$1" in
        --kernel) KERNEL="$2"; shift 2 ;;
        --match) MATCH="$2"; shift 2 ;;
        --defconfig) DEFCONFIG="$2"; shift 2 ;;
        --fragment) FRAGMENTS+=("$2"); shift 2 ;;
        *) die "unknown argument: $1" ;;
    esac
done
[ -n "$KERNEL" ] && [ -d "$KERNEL" ] || die "usage: detect.sh --kernel SOURCE_DIR [--match WORD] [--defconfig NAME]"
[[ "$MATCH" =~ ^[A-Za-z0-9_.+-]*$ ]] || die "--match may only contain letters, digits and . _ + -"

ROOT=""
for c in "$KERNEL" "$KERNEL/common" "$KERNEL/kernel_platform/common"; do
    if [ -f "$c/Makefile" ] && [ -d "$c/arch/arm64" ]; then ROOT="$c"; break; fi
done
[ -n "$ROOT" ] || die "no arch/arm64 under $KERNEL (is this an arm64 kernel source?)"

read -r KMAJ KMIN KSUB < <(kernel_version "$ROOT")
echo "kernel source : $ROOT"
echo "linux version : $KMAJ.$KMIN.$KSUB"

if [ "$KMAJ" -lt 5 ] || { [ "$KMAJ" -eq 5 ] && [ "$KMIN" -lt 10 ]; }; then
    echo "driver        : legacy (kernel-legacy/)"
    if [ "$KMAJ" -gt 4 ] || { [ "$KMAJ" -eq 4 ] && [ "$KMIN" -ge 17 ]; }; then
        echo "hook mode     : syscall-table (kernel >= 4.17, nothing in your source is modified)"
    else
        echo "hook mode     : manual (hooks are inserted into 6 kernel files; build fails loudly if one cannot be placed)"
    fi
    gki="no"
else
    echo "driver        : current (kernel/), built in"
    echo "hook mode     : built in (kprobes)"
    gki="yes"
fi

samsung="no"
if [ -d "$ROOT/arch/arm64/boot/dts/samsung" ] || [ -d "$ROOT/drivers/samsung" ] || [ -d "$ROOT/drivers/kperfmon" ] \
    || grep -rqs "CONFIG_KDP_CRED\|CONFIG_RKP\b\|CONFIG_UH\b" "$ROOT/kernel/cred.c" "$ROOT/security/Kconfig" 2>/dev/null; then
    samsung="yes"
fi
echo "samsung tree  : $samsung"
if [ "$samsung" = yes ]; then
    if [ "$gki" = yes ]; then
        echo "  -> GKI-era Samsung kernel. A full custom kernel is the usual cause of boot loops here"
        echo "     (vendor modules are built for Samsung's exact kernel). Prefer the Samsung LKM workflow."
    else
        echo "  -> classic Samsung vendor kernel: use profile 'samsung' (protections get switched off)."
    fi
fi

if [ -n "$MATCH" ]; then
    echo
    echo "defconfigs matching '$MATCH':"
    (cd "$ROOT/arch/arm64/configs" && find . -type f -name "*defconfig*" -iname "*$MATCH*" | sed 's|^\./||' | sort | head -30) || true
    echo "fragments matching '$MATCH':"
    (cd "$ROOT/arch/arm64/configs" && find . -type f -name "*.config" -iname "*$MATCH*" | sed 's|^\./||' | sort | head -30) || true
fi

if [ -n "$DEFCONFIG" ]; then
    echo
    files=()
    for f in "$DEFCONFIG" "${FRAGMENTS[@]}"; do
        p="$ROOT/arch/arm64/configs/$f"
        [ -f "$p" ] || die "not found: $p"
        files+=("$p")
    done
    echo "static scan of: ${files[*]##*/}"
    prot="$( { grep -hE '^CONFIG_(UH|RKP|KDP|TIMA|DEFEX|SECURITY_DEFEX|PROCA|FIVE)(_[A-Z0-9_]+)?=[ym]$' "${files[@]}" || true; } | cut -d= -f1 | sort -u | tr '\n' ' ')"
    if [ -n "$prot" ]; then
        echo "  Samsung protections enabled here: $prot"
        echo "  -> build with profile 'samsung' (they are switched off and verified afterwards)"
    else
        echo "  no Samsung protections named in these files (they may still come in through Kconfig defaults)"
    fi
    if grep -qs '^CONFIG_COMPAT_VDSO=y' "${files[@]}"; then
        echo "  CONFIG_COMPAT_VDSO=y: it needs an ARM32 toolchain, so the build turns it off unless you pass CROSS_COMPILE_ARM32"
    fi
    if ! grep -qs '^CONFIG_MODULES=y' "${files[@]}"; then
        echo "  note: CONFIG_MODULES is not set here (fine for a built-in driver)"
    fi
    echo
    echo "suggested run:"
    echo "  scripts/kernel-build/build.sh --kernel $KERNEL --out out --defconfig $DEFCONFIG$(printf ' --fragment %s' "${FRAGMENTS[@]:-}" | sed 's/ --fragment $//') $([ "$samsung" = yes ] && echo '--profile samsung ')"
fi

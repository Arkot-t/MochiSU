#!/usr/bin/env bash
# One command: integrate the driver, configure, build and verify a kernel.
#
#   build.sh --kernel <source> --out <dir> --defconfig <name> [--fragment <name>]...
#            [--profile nongki|samsung] [--driver auto|legacy|dev] [--hook-mode auto|...]
#            [--extra-config <file>] [--keep-protections] [--targets "Image.gz-dtb"]
#            [--make-args "CC=clang ..."] [--version N] [--tag vX.Y.Z] [--jobs N]
#            [--accept-gki-risk]   (Samsung profile on a 5.10+ kernel: acknowledge the module-mismatch risk)
#            [--no-verify]   (compile-check only: skip the image checks, e.g. targets=drivers/kernelsu/)
#
# Without --make-args the compiler arguments are chosen from the kernel version:
#   < 5.4  : CC=clang CLANG_TRIPLE=aarch64-linux-gnu- CROSS_COMPILE=aarch64-linux-gnu-
#   >= 5.4 : LLVM=1 CROSS_COMPILE=aarch64-linux-gnu-
# Needs clang and an aarch64 binutils/gcc cross toolchain in PATH.
set -euo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=lib.sh
. "$HERE/lib.sh"

KERNEL="" OUT="" DEFCONFIG="" PROFILE="nongki" DRIVER="auto" HOOK_MODE="auto" EXTRA="" KEEP=0
TARGETS="" MAKE_ARGS_STR="" VERSION="" TAG="" JOBS="$(nproc)" VERIFY=1 ACCEPT=0
FRAGMENTS=()
while [ $# -gt 0 ]; do
    case "$1" in
        --kernel) KERNEL="$2"; shift 2 ;;
        --out) OUT="$2"; shift 2 ;;
        --defconfig) DEFCONFIG="$2"; shift 2 ;;
        --fragment) FRAGMENTS+=("$2"); shift 2 ;;
        --profile) PROFILE="$2"; shift 2 ;;
        --driver) DRIVER="$2"; shift 2 ;;
        --hook-mode) HOOK_MODE="$2"; shift 2 ;;
        --extra-config) EXTRA="$2"; shift 2 ;;
        --keep-protections) KEEP=1; shift ;;
        --targets) TARGETS="$2"; shift 2 ;;
        --make-args) MAKE_ARGS_STR="$2"; shift 2 ;;
        --version) VERSION="$2"; shift 2 ;;
        --tag) TAG="$2"; shift 2 ;;
        --jobs) JOBS="$2"; shift 2 ;;
        --no-verify) VERIFY=0; shift ;;
        --accept-gki-risk) ACCEPT=1; shift ;;
        *) die "unknown argument: $1" ;;
    esac
done
[ -n "$KERNEL" ] && [ -n "$OUT" ] && [ -n "$DEFCONFIG" ] || die "usage: build.sh --kernel DIR --out DIR --defconfig NAME [...]"
[[ "$JOBS" =~ ^[0-9]+$ ]] || die "--jobs must be a number"

# ---- integrate -------------------------------------------------------------------------
integ=("$HERE/integrate.sh" --kernel "$KERNEL" --driver "$DRIVER")
[ -z "$VERSION" ] || integ+=(--version "$VERSION")
[ -z "$TAG" ] || integ+=(--tag "$TAG")
"${integ[@]}"

ENV_FILE="$KERNEL/.bakasu-integration.env"
[ -f "$ENV_FILE" ] || ENV_FILE="$KERNEL/common/.bakasu-integration.env"
# shellcheck disable=SC1090
. "$ENV_FILE"
ROOT="$BAKASU_KERNEL_ROOT"

# ---- Samsung + GKI-era kernel: refuse unless acknowledged -------------------------------
if [ "$PROFILE" = "samsung" ] && { [ "$BAKASU_KERNEL_MAJOR" -gt 5 ] || { [ "$BAKASU_KERNEL_MAJOR" -eq 5 ] && [ "$BAKASU_KERNEL_MINOR" -ge 10 ]; }; } && [ "$ACCEPT" = 0 ]; then
    cat >&2 <<MSG
[bakasu] This is a Samsung kernel of the GKI era ($BAKASU_KERNEL_MAJOR.$BAKASU_KERNEL_MINOR). Replacing it with a full custom
         kernel is the most common cause of boot loops on these phones: the vendor modules
         (vendor_dlkm) were built against Samsung's exact kernel, and any symbol-CRC or
         vermagic difference stops them loading (no Wi-Fi/modem/touch, or a loop at the logo).
         For these phones prefer the "Build Samsung LKM" workflow, which keeps the stock kernel.
         If you still want a full kernel, re-run with --accept-gki-risk (workflow: accept_gki_risk).
MSG
    die "refusing to build without --accept-gki-risk"
fi

# ---- compiler arguments -----------------------------------------------------------------
if [ -z "$MAKE_ARGS_STR" ]; then
    if [ "$BAKASU_KERNEL_MAJOR" -gt 5 ] || { [ "$BAKASU_KERNEL_MAJOR" -eq 5 ] && [ "$BAKASU_KERNEL_MINOR" -ge 4 ]; }; then
        MAKE_ARGS_STR="LLVM=1 CROSS_COMPILE=aarch64-linux-gnu-"
    else
        MAKE_ARGS_STR="CC=clang CLANG_TRIPLE=aarch64-linux-gnu- CROSS_COMPILE=aarch64-linux-gnu-"
    fi
    # old dtc/host tools fail to link with gcc >= 10 unless common symbols are allowed
    { [ "$BAKASU_KERNEL_MAJOR" -lt 5 ] || { [ "$BAKASU_KERNEL_MAJOR" -eq 5 ] && [ "$BAKASU_KERNEL_MINOR" -lt 10 ]; }; } && MAKE_ARGS_STR="$MAKE_ARGS_STR HOSTCFLAGS=-fcommon"
fi
[[ "$MAKE_ARGS_STR" =~ ^[A-Za-z0-9_=./:+,\ -]+$ ]] || die "--make-args contains characters that are not allowed"
read -ra MAKE_ARGS <<< "$MAKE_ARGS_STR"
[ -n "$TARGETS" ] || TARGETS="Image.gz-dtb"
[[ "$TARGETS" =~ ^[A-Za-z0-9_.\ /-]+$ ]] || die "--targets contains characters that are not allowed"
read -ra TARGET_LIST <<< "$TARGETS"

# ---- configure ----------------------------------------------------------------------------
conf=("$HERE/configure.sh" --kernel "$KERNEL" --out "$OUT" --arch arm64 --defconfig "$DEFCONFIG"
    --profile "$PROFILE" --hook-mode "$HOOK_MODE" --apply-hooks)
for f in "${FRAGMENTS[@]}"; do conf+=(--fragment "$f"); done
[ -z "$EXTRA" ] || conf+=(--extra-config "$EXTRA")
[ "$KEEP" = 0 ] || conf+=(--keep-protections)
"${conf[@]}" -- "${MAKE_ARGS[@]}"

OUT="$(cd "$OUT" && pwd)"
mk() { make -C "$ROOT" O="$OUT" ARCH=arm64 "${MAKE_ARGS[@]}" -j"$JOBS" "$@"; }

# ---- legacy driver: let its Kbuild patch the kernel tree BEFORE anything is compiled ---------
# The legacy Kbuild adds missing helpers (path_umount, can_umount, seccomp filter_count, SELinux
# accessors) to the kernel source with sed, while make is parsing it. In a parallel build on a
# fresh tree, directories such as fs/ can be compiled before that happens, which then fails at
# link time with "undefined reference to path_umount". Parsing the Kbuild once up front (-n runs
# nothing) makes the patches land first.
if [ "$BAKASU_DRIVER" = "legacy" ]; then
    log "applying the legacy driver's kernel compatibility patches"
    make -C "$ROOT" O="$(cd "$OUT" && pwd)" ARCH=arm64 "${MAKE_ARGS[@]}" -n drivers/kernelsu/ >"$OUT/patch-eval.log" 2>&1 \
        || { tail -20 "$OUT/patch-eval.log" >&2; die "could not evaluate the driver Kbuild"; }
    grep -E "KSU_NEXT: (adding|patching)" "$OUT/patch-eval.log" | sed 's/^/    /' || true
fi

# ---- build --------------------------------------------------------------------------------
# security/selinux generates flask.h/av_permissions.h that the driver includes, and kbuild may
# visit drivers/ before it. Building it first removes that ordering dependency.
log "pre-building security/selinux (headers the driver needs)"
mk prepare >"$OUT/prepare.log" 2>&1 || { tail -30 "$OUT/prepare.log" >&2; die "make prepare failed"; }
mk security/selinux/ >"$OUT/selinux.log" 2>&1 || { tail -30 "$OUT/selinux.log" >&2; die "building security/selinux failed"; }

log "building: ${TARGET_LIST[*]} (-j$JOBS)"
if ! mk "${TARGET_LIST[@]}" >"$OUT/build.log" 2>&1; then
    grep -E "error|Error|undefined reference" "$OUT/build.log" | head -30 >&2 || true
    tail -15 "$OUT/build.log" >&2
    if grep -q "Wint-conversion" "$OUT/build.log"; then
        cat >&2 <<'MSG'
[bakasu] Hint: the errors above mention an int/pointer conversion in the legacy driver. On old kernels a
         function can have a different prototype (kernel_read() in 4.9 takes the file position by value),
         and a call written for the modern prototype compiles without this check but fails at run time:
         the phone boots and the manager shows "Not installed". Fix the call (use the ksu_*_compat
         wrappers in kernel-legacy/compat) rather than silencing the warning.
MSG
    fi
    die "the kernel build failed (full log: $OUT/build.log)"
fi

# ---- verify -------------------------------------------------------------------------------
if [ "$VERIFY" = 1 ]; then
    "$HERE/verify_image.sh" --out "$OUT" --kernel "$KERNEL"
    log "build finished: $OUT/arch/arm64/boot"
else
    log "compile check finished (image verification skipped)"
fi

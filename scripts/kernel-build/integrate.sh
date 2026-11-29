#!/usr/bin/env bash
# Integrate the MochiSU driver into a kernel source tree (built-in, CONFIG_KSU=y).
#
#   integrate.sh --kernel <kernel-source> [--driver auto|legacy|dev]
#                [--version N] [--tag vX.Y.Z]
#
# What it does, and what it deliberately refuses to do:
#   * picks the driver: kernels older than 5.10 use ./kernel-legacy, newer ones ./kernel
#   * copies it to drivers/kernelsu and wires it into drivers/Makefile and drivers/Kconfig
#   * pins the MochiSU manager signature (size + SHA-256 of the release certificate,
#     read from kernel/Kbuild) so the kernel only trusts this manager
#   * pins the driver version so the manager never sees a "kernel too old" warning
#   * aborts if the driver and the manager speak a different UAPI version, because that
#     shows up on the phone as a red "update the kernel/manager" card and no root
#
# It never touches the kernel's own source files; hooks are a separate, explicit step
# (apply_hooks.py) and the driver's Kbuild still does its own compatibility checks.
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
# shellcheck source=lib.sh
. "$(dirname "${BASH_SOURCE[0]}")/lib.sh"

KERNEL=""
DRIVER="auto"
VERSION=""
TAG=""

usage() { sed -n '2,19p' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//'; exit "${1:-1}"; }

while [ $# -gt 0 ]; do
    case "$1" in
        --kernel) KERNEL="$2"; shift 2 ;;
        --driver) DRIVER="$2"; shift 2 ;;
        --version) VERSION="$2"; shift 2 ;;
        --tag) TAG="$2"; shift 2 ;;
        -h | --help) usage 0 ;;
        *) die "unknown argument: $1" ;;
    esac
done
[ -n "$KERNEL" ] || usage
[ -f "$KERNEL/Makefile" ] || die "$KERNEL does not look like a kernel source tree (no Makefile)"

# ---- locate the real source root (AOSP layouts keep it in common/) --------------
ROOT="$KERNEL"
if [ ! -d "$ROOT/drivers" ] && [ -d "$KERNEL/common/drivers" ]; then
    ROOT="$KERNEL/common"
fi
[ -d "$ROOT/drivers" ] || die "no drivers/ directory under $KERNEL"

read -r KMAJOR KMINOR KSUB < <(kernel_version "$ROOT")
log "kernel source: $ROOT (Linux $KMAJOR.$KMINOR.$KSUB)"

# ---- driver selection -----------------------------------------------------------
if [ "$DRIVER" = "auto" ]; then
    if [ "$KMAJOR" -lt 5 ] || { [ "$KMAJOR" -eq 5 ] && [ "$KMINOR" -lt 10 ]; }; then
        DRIVER="legacy"
    else
        DRIVER="dev"
    fi
fi
case "$DRIVER" in
    legacy) DRIVER_SRC="$REPO_ROOT/kernel-legacy" ;;
    dev) DRIVER_SRC="$REPO_ROOT/kernel" ;;
    *) die "--driver must be auto, legacy or dev (got '$DRIVER')" ;;
esac
[ -f "$DRIVER_SRC/Kbuild" ] || die "driver sources not found at $DRIVER_SRC"
log "driver: $DRIVER ($DRIVER_SRC)"

# ---- signature + version pinned from this repository ---------------------------
SIZE="$(sed -n 's/^KSU_NEXT_MANAGER_SIZE := \(0x[0-9a-fA-F]\+\)$/\1/p' "$REPO_ROOT/kernel/Kbuild" | head -1)"
HASH="$(sed -n 's/^KSU_NEXT_MANAGER_HASH := \([0-9a-f]\{64\}\)$/\1/p' "$REPO_ROOT/kernel/Kbuild" | head -1)"
[ -n "$SIZE" ] && [ -n "$HASH" ] || die "could not read the manager signature from kernel/Kbuild"

if [ -z "$VERSION" ]; then
    if git -C "$REPO_ROOT" rev-parse --git-dir >/dev/null 2>&1; then
        shallow="$(git -C "$REPO_ROOT" rev-parse --is-shallow-repository 2>/dev/null || echo false)"
        [ "$shallow" = "false" ] || die "the MochiSU checkout is shallow, so the commit count (and the version) would be wrong. Use fetch-depth: 0 or pass --version"
        VERSION=$((35000 + $(git -C "$REPO_ROOT" rev-list --count HEAD)))
    else
        die "not a git checkout: pass --version"
    fi
fi
[[ "$VERSION" =~ ^[0-9]+$ ]] || die "--version must be a number"
TAG="${TAG:-$(git -C "$REPO_ROOT" describe --tags --abbrev=0 2>/dev/null || echo v0.0.0)}"

MIN_KERNEL="$(sed -n 's/.*MINIMAL_SUPPORTED_KERNEL = \([0-9]\+\).*/\1/p' \
    "$REPO_ROOT/manager/app/src/main/java/io/github/cat323/bakasu/Natives.kt" | head -1)"
if [ -n "$MIN_KERNEL" ] && [ "$VERSION" -lt "$MIN_KERNEL" ]; then
    die "driver version $VERSION is lower than the minimum the manager accepts ($MIN_KERNEL)"
fi

# ---- driver and manager must speak the exact same protocol -------------------------
# Not just the version number: every command ID and struct must match, otherwise the
# phone shows root as "not installed" or misbehaves.
DRV_UAPI_DIR="$DRIVER_SRC/include/uapi"
[ -d "$DRV_UAPI_DIR" ] || die "driver has no include/uapi directory ($DRV_UAPI_DIR)"
python3 "$(dirname "${BASH_SOURCE[0]}")/check_uapi.py" "$DRV_UAPI_DIR" "$REPO_ROOT/uapi" >&2 \
    || die "the driver and the manager app disagree on the UAPI (see above). A kernel built like this would not work with the app"

# ---- copy the driver ------------------------------------------------------------
DEST="$ROOT/drivers/kernelsu"
rm -rf "$DEST"
mkdir -p "$DEST"
cp -aL "$DRIVER_SRC/." "$DEST/"   # -L: kernel/include/uapi is a symlink to ../../uapi
rm -f "$DEST/UPSTREAM.md" "$DEST/setup.sh"

# ---- pin the signature ---------------------------------------------------------
sed -i -E "s/^(KSU_NEXT_MANAGER_SIZE := ).*/\1$SIZE/; s/^(KSU_NEXT_MANAGER_HASH := ).*/\1$HASH/" "$DEST/Kbuild"
grep -q "^KSU_NEXT_MANAGER_SIZE := $SIZE\$" "$DEST/Kbuild" || die "failed to pin the signature size in $DEST/Kbuild"
grep -q "^KSU_NEXT_MANAGER_HASH := $HASH\$" "$DEST/Kbuild" || die "failed to pin the signature hash in $DEST/Kbuild"
log "manager signature pinned: size=$SIZE sha256=${HASH:0:16}..."
# The driver reads the certificate into a capped buffer; a certificate over the cap is rejected
# forever and the app says "Not installed". Refuse to build such a kernel.
python3 "$(dirname "${BASH_SOURCE[0]}")/check_signature_limits.py" "$DEST" --size "$SIZE" >&2 \
    || die "the driver cannot accept the pinned manager certificate (see above)"

# ---- pin the version -----------------------------------------------------------
if grep -q "KSU_VERSION_OVERRIDE" "$DEST/Kbuild"; then
    sed -i "1i KSU_VERSION_OVERRIDE := $VERSION\nKSU_VERSION_TAG_OVERRIDE := $TAG" "$DEST/Kbuild"
else
    sed -i -E "s/-DKSU_VERSION=\\\$\(KSU_VERSION[A-Z_]*\)/-DKSU_VERSION=$VERSION/g; s/-DKSU_VERSION_TAG=\\\\\"\\\$\(KSU_VERSION_TAG[A-Z_]*\)\\\\\"/-DKSU_VERSION_TAG=\\\\\"$TAG\\\\\"/g" "$DEST/Kbuild"
    grep -q -- "-DKSU_VERSION=$VERSION" "$DEST/Kbuild" || die "failed to pin the driver version"
fi
log "driver version pinned: $VERSION ($TAG)"

# ---- wire into drivers/Makefile and drivers/Kconfig (idempotent) ----------------
if ! grep -q 'kernelsu/' "$ROOT/drivers/Makefile"; then
    # shellcheck disable=SC2016 # $(CONFIG_KSU) is a literal Makefile expression
    printf '\nobj-$(CONFIG_KSU) += kernelsu/\n' >> "$ROOT/drivers/Makefile"
fi
if ! grep -q 'drivers/kernelsu/Kconfig' "$ROOT/drivers/Kconfig"; then
    last="$(grep -n '^endmenu' "$ROOT/drivers/Kconfig" | tail -1 | cut -d: -f1)"
    [ -n "$last" ] || die "no 'endmenu' in drivers/Kconfig to insert before"
    sed -i "${last}i source \"drivers/kernelsu/Kconfig\"" "$ROOT/drivers/Kconfig"
fi
grep -q 'kernelsu/' "$ROOT/drivers/Makefile" || die "drivers/Makefile was not updated"
grep -q 'drivers/kernelsu/Kconfig' "$ROOT/drivers/Kconfig" || die "drivers/Kconfig was not updated"

# machine-readable result for the following steps / workflow summary
cat > "$ROOT/.bakasu-integration.env" <<EOF
BAKASU_DRIVER=$DRIVER
BAKASU_VERSION=$VERSION
BAKASU_TAG=$TAG
BAKASU_SIG_SIZE=$SIZE
BAKASU_SIG_HASH=$HASH
BAKASU_KERNEL_ROOT=$ROOT
BAKASU_KERNEL_MAJOR=$KMAJOR
BAKASU_KERNEL_MINOR=$KMINOR
EOF
log "done: driver '$DRIVER' integrated into $ROOT/drivers/kernelsu"

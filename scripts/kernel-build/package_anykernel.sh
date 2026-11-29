#!/usr/bin/env bash
# Turn a finished build into a recovery-flashable AnyKernel3 zip.
#
#   package_anykernel.sh --out <build dir> --zip <file.zip> --name "<kernel name>"
#                        [--devices "beryllium,dipper"] [--info "<text for BUILD-INFO.txt>"]
#
# The installer takes the phone's CURRENT boot image, swaps only the kernel (and dtb) and
# writes it back, so ramdisk, fstab and vendor tweaks stay as they are. Before writing, it
# copies the current boot partition to internal storage so a bad flash can be undone.
# --devices limits flashing to those device codenames (recommended); empty disables the check.
set -euo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=lib.sh
. "$HERE/lib.sh"

AK3_REPO="https://github.com/osm0sis/AnyKernel3"
AK3_COMMIT="41f04bdb4ee30a44e429c2c1131d5e8bb32b15f1"

OUT="" ZIP="" NAME="MochiSU kernel" DEVICES="" INFO="" AK3_DIR=""
while [ $# -gt 0 ]; do
    case "$1" in
        --out) OUT="$2"; shift 2 ;;
        --zip) ZIP="$2"; shift 2 ;;
        --name) NAME="$2"; shift 2 ;;
        --devices) DEVICES="$2"; shift 2 ;;
        --info) INFO="$2"; shift 2 ;;
        --anykernel-dir) AK3_DIR="$2"; shift 2 ;; # use an existing checkout (offline / tests)
        *) die "unknown argument: $1" ;;
    esac
done
[ -d "$OUT" ] && [ -n "$ZIP" ] || die "usage: package_anykernel.sh --out BUILD_DIR --zip FILE.zip [--name ..] [--devices ..]"
[[ "$NAME" =~ ^[A-Za-z0-9\ ._+-]+$ ]] || die "--name may only contain letters, digits, spaces and . _ + -"
[[ -z "$DEVICES" || "$DEVICES" =~ ^[A-Za-z0-9_,.-]+$ ]] || die "--devices must be a comma separated list of codenames"

IMG=""
for n in Image.gz-dtb Image.lz4-dtb Image.gz Image.lz4 Image; do
    [ -f "$OUT/arch/arm64/boot/$n" ] && IMG="$OUT/arch/arm64/boot/$n" && break
done
[ -n "$IMG" ] || die "no kernel Image in $OUT/arch/arm64/boot"

WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT
if [ -n "$AK3_DIR" ]; then
    cp -a "$AK3_DIR/." "$WORK/"
else
    git clone -q "$AK3_REPO" "$WORK"
    git -C "$WORK" checkout -q "$AK3_COMMIT"
fi
rm -rf "$WORK/.git" "$WORK/.github" "$WORK/README.md" "$WORK/anykernel.sh"
cp "$IMG" "$WORK/$(basename "$IMG")"

# dtb produced separately (kernels that do not append it to the Image)
if [ ! -f "$OUT/arch/arm64/boot/Image.gz-dtb" ] && [ -f "$OUT/arch/arm64/boot/dtb" ]; then
    cp "$OUT/arch/arm64/boot/dtb" "$WORK/dtb"
fi

KREL="$(cat "$OUT/include/config/kernel.release" 2>/dev/null || echo unknown)"
{
    echo "$NAME"
    echo "kernel release : $KREL"
    echo "image          : $(basename "$IMG") ($(stat -c %s "$IMG") bytes, sha256 $(sha256sum "$IMG" | cut -d' ' -f1))"
    echo "hook mode      : $(cat "$OUT/.bakasu-hook-mode" 2>/dev/null || echo unknown)"
    echo "built          : $(date -u +%Y-%m-%dT%H:%M:%SZ)"
    [ -z "$INFO" ] || printf '%s\n' "$INFO"
} > "$WORK/BUILD-INFO.txt"

dev_check=0
[ -z "$DEVICES" ] || dev_check=1
{
    echo '### MochiSU kernel installer (AnyKernel3)'
    echo "properties() { '"
    echo "kernel.string=$NAME"
    echo "do.devicecheck=$dev_check"
    echo "do.modules=0"
    echo "do.systemless=1"
    echo "do.cleanup=1"
    echo "do.cleanuponabort=0"
    i=1
    IFS=',' read -ra devs <<< "$DEVICES"
    for d in "${devs[@]}"; do echo "device.name$i=$d"; i=$((i + 1)); done
    echo "supported.versions="
    echo "supported.patchlevels="
    echo "supported.vendorpatchlevels="
    echo "'; }"
    cat <<'SCRIPT'

boot_attributes() {
set_perm_recursive 0 0 755 644 $RAMDISK/*;
set_perm_recursive 0 0 750 750 $RAMDISK/init* $RAMDISK/sbin;
}

BLOCK=auto;
IS_SLOT_DEVICE=auto;
RAMDISK_COMPRESSION=auto;
PATCH_VBMETA_FLAG=auto;

. tools/ak3-core.sh;

dump_boot;

# Safety net: keep a copy of the boot image that is on the phone right now.
ui_print " " "Backing up the current boot image...";
BK="bakasu-boot-backup-$(date +%Y%m%d-%H%M%S).img";
BK_OK=0;
for d in /sdcard /data/media/0 /tmp; do
  if [ -d "$d" ] && dd if="$BLOCK" of="$d/$BK" 2>/dev/null && [ -s "$d/$BK" ]; then
    ui_print "Backup saved: $d/$BK";
    BK_OK=1;
    break;
  fi;
done;
[ "$BK_OK" = 1 ] || ui_print "WARNING: could not save a backup of the boot image. Make sure you have the stock one.";

write_boot;
SCRIPT
} > "$WORK/anykernel.sh"

mkdir -p "$(dirname "$ZIP")"
ZIP="$(cd "$(dirname "$ZIP")" && pwd)/$(basename "$ZIP")"
rm -f "$ZIP"
(cd "$WORK" && zip -q -r9 "$ZIP" . -x '.*')
log "wrote $ZIP ($(stat -c %s "$ZIP") bytes)"

#!/usr/bin/env python3
"""Replace the kernel inside YOUR OWN stock boot.img with a kernel you built.

  repack_boot.py --boot stock_boot.img --kernel Image.gz-dtb --out boot_new.img [--tar boot_new.tar]

For phones without a custom recovery (most Samsung Galaxies): flash the result with
fastboot, or flash the .tar with Odin (AP slot). Nothing but the kernel changes: the ramdisk,
command line, os version and every other field of the header are copied from your image.

Handles Android boot image headers v0-v4 (the format used by every phone since 2015).
Self-contained, no external tools.

Things it deliberately does NOT do, and tells you about:
  * It cannot re-sign. An image with an AVB footer needs an unlocked bootloader (or vbmeta
    flags that disable verification), exactly like any custom kernel.
  * It will not produce an image bigger than the one it was given, because the boot
    partition has a fixed size.
  * Samsung's trailing "SEANDROIDENFORCE" marker is kept, otherwise the bootloader rejects the image.
"""
import argparse
import hashlib
import struct
import sys
import tarfile
from pathlib import Path

MAGIC = b"ANDROID!"
SAMSUNG_TAIL = b"SEANDROIDENFORCE"
AVB_FOOTER_MAGIC = b"AVBf"


def align(n, page):
    return (n + page - 1) // page * page


def parse(img):
    if img[:8] != MAGIC:
        sys.exit("error: not an Android boot image (no ANDROID! magic)")
    version = struct.unpack_from("<I", img, 40)[0]
    if version > 4:
        sys.exit(f"error: unsupported boot header version {version}")
    h = {"version": version}
    if version <= 2:
        (h["kernel_size"], _, h["ramdisk_size"], _, h["second_size"], _, _, h["page_size"]) = struct.unpack_from("<8I", img, 8)
        if version >= 1:
            h["dtbo_size"] = struct.unpack_from("<I", img, 1632)[0]
        if version == 2:
            h["dtb_size"] = struct.unpack_from("<I", img, 1648)[0]
    else:
        h["kernel_size"], h["ramdisk_size"] = struct.unpack_from("<2I", img, 8)
        h["page_size"] = 4096
        if version == 4:
            h["signature_size"] = struct.unpack_from("<I", img, 1580)[0]
    return h


SECTION_KEYS = (("kernel", "kernel_size"), ("ramdisk", "ramdisk_size"), ("second", "second_size"),
                ("dtbo", "dtbo_size"), ("dtb", "dtb_size"), ("signature", "signature_size"))


def layout(img, h):
    """(name, offset, size) of every present section, and the offset where the sections end."""
    page = h["page_size"]
    off = page  # the header always occupies the first page (4096 for v3/v4)
    secs = []
    for name, key in SECTION_KEYS:
        size = h.get(key, 0)
        if size:
            secs.append((name, off, size))
            off += align(size, page)
    return secs, off


def rebuild(img, h, new_kernel):
    page = h["page_size"]
    secs, end = layout(img, h)
    if not secs or secs[0][0] != "kernel":
        sys.exit("error: could not locate the kernel in the boot image")
    out = bytearray(img[:page])
    struct.pack_into("<I", out, 8, len(new_kernel))
    pieces = [("kernel", new_kernel)] + [(n, img[o : o + s]) for n, o, s in secs[1:]]
    for _, data in pieces:
        out += data + b"\0" * (align(len(data), page) - len(data))
    if h["version"] <= 2:
        # the "id" field (offset 576) is SHA-1 over each section followed by its size, in the
        # order kernel, ramdisk, second, then recovery_dtbo (v1+) and dtb (v2)
        have = {n: d for n, d in pieces}
        order = ["kernel", "ramdisk", "second"] + (["dtbo"] if h["version"] >= 1 else []) + (["dtb"] if h["version"] >= 2 else [])
        sha = hashlib.sha1()
        for name in order:
            data = have.get(name, b"")
            sha.update(data)
            sha.update(struct.pack("<I", len(data)))
        out[576:576 + 32] = sha.digest().ljust(32, b"\0")
    return bytes(out), end


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--boot", required=True, help="your stock boot.img (dump it from the phone first)")
    ap.add_argument("--kernel", required=True, help="kernel built by MochiSU (Image / Image.gz / Image.gz-dtb)")
    ap.add_argument("--out", required=True)
    ap.add_argument("--tar", help="also write an Odin tar (AP slot) containing the image as boot.img")
    a = ap.parse_args()

    img = Path(a.boot).read_bytes()
    kernel = Path(a.kernel).read_bytes()
    h = parse(img)
    secs, end = layout(img, h)
    tail = img[end:]
    new, _ = rebuild(img, h, kernel)

    samsung = SAMSUNG_TAIL in tail or img.rstrip(b"\0").endswith(SAMSUNG_TAIL)
    avb = AVB_FOOTER_MAGIC in img[-64:]
    if samsung:
        new += SAMSUNG_TAIL
    if avb:
        print("warning: this image has an AVB footer. The footer will not match the new kernel, so the bootloader "
              "must be unlocked (or verification disabled) or the phone will refuse to boot it.", file=sys.stderr)
    if len(new) > len(img):
        sys.exit(f"error: the repacked image ({len(new)} bytes) is larger than your stock boot image ({len(img)} bytes) and "
                 "will not fit the boot partition. Build a smaller kernel (disable debug options, use Image.gz or Image.lz4).")
    new += b"\0" * (len(img) - len(new))
    if avb:
        # keep the original AVB footer at the very end, where the bootloader looks for it
        new = new[: len(img) - 64] + img[-64:]

    Path(a.out).write_bytes(new)
    print(f"header v{h['version']}, page {h['page_size']}: kernel {len(kernel)} bytes -> {a.out} ({len(new)} bytes)"
          + (", Samsung marker kept" if samsung else ""))
    if a.tar:
        with tarfile.open(a.tar, "w", format=tarfile.USTAR_FORMAT) as t:
            t.add(a.out, arcname="boot.img")
        print(f"Odin tar: {a.tar} (flash in the AP slot)")


if __name__ == "__main__":
    main()

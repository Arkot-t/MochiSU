#!/usr/bin/env python3
"""Round-trip tests for repack_boot.py on synthetic boot images (v0, v2, v3, v4)."""
import hashlib
import struct
import subprocess
import sys
import tempfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
TOOL = HERE.parent / "repack_boot.py"


def pad(b, page):
    return b + b"\0" * (-len(b) % page)


def make_image(version, kernel, ramdisk, page, tail=b"", total=None, dtb=b"", cmdline=b"console=ttyMSM0"):
    if version <= 2:
        hdr = bytearray(page)
        hdr[0:8] = b"ANDROID!"
        struct.pack_into("<8I", hdr, 8, len(kernel), 0x8000, len(ramdisk), 0x1000000, 0, 0, 0x100, page)
        struct.pack_into("<I", hdr, 40, version)
        hdr[64:64 + len(cmdline)] = cmdline
        if version >= 1:
            struct.pack_into("<I", hdr, 1632, 0)
            struct.pack_into("<I", hdr, 1644, 1648 if version == 1 else 1660)
        if version == 2:
            struct.pack_into("<I", hdr, 1648, len(dtb))
        body = pad(kernel, page) + pad(ramdisk, page) + (pad(dtb, page) if dtb else b"")
    else:
        hdr = bytearray(4096)
        hdr[0:8] = b"ANDROID!"
        struct.pack_into("<2I", hdr, 8, len(kernel), len(ramdisk))
        struct.pack_into("<I", hdr, 20, 4096)
        struct.pack_into("<I", hdr, 40, version)
        hdr[44:44 + len(cmdline)] = cmdline
        if version == 4:
            struct.pack_into("<I", hdr, 1580, 0)
        body = pad(kernel, 4096) + pad(ramdisk, 4096)
    img = bytes(hdr) + body + tail
    if total:
        img += b"\0" * (total - len(img))
    return img


def run(boot, kernel, extra=()):
    with tempfile.TemporaryDirectory() as d:
        d = Path(d)
        (d / "boot.img").write_bytes(boot)
        (d / "k").write_bytes(kernel)
        r = subprocess.run([sys.executable, "-I", str(TOOL), "--boot", str(d / "boot.img"), "--kernel", str(d / "k"),
                            "--out", str(d / "out.img"), *extra], capture_output=True, text=True)
        out = (d / "out.img").read_bytes() if (d / "out.img").exists() else None
        tarp = (d / "out.tar").exists()
        return r, out, tarp


def check(name, cond):
    print(("ok   " if cond else "FAIL ") + name)
    if not cond:
        check.failed += 1


check.failed = 0


def main():
    rd = bytes(range(256)) * 40
    old_k = b"K" * 5000
    new_k = b"N" * 7000

    for version, page in ((0, 2048), (0, 4096), (2, 4096), (3, 4096), (4, 4096)):
        dtb = b"D" * 300 if version == 2 else b""
        img = make_image(version, old_k, rd, page, total=64 * 1024, dtb=dtb)
        r, out, _ = run(img, new_k)
        label = f"v{version} page {page}"
        check(f"{label}: succeeds", r.returncode == 0 and out is not None)
        if out is None:
            continue
        check(f"{label}: size unchanged", len(out) == len(img))
        check(f"{label}: kernel size field", struct.unpack_from("<I", out, 8)[0] == len(new_k))
        check(f"{label}: kernel replaced", out[page if version <= 2 else 4096:][:len(new_k)] == new_k)
        rd_off = (page if version <= 2 else 4096) + len(pad(new_k, page if version <= 2 else 4096))
        check(f"{label}: ramdisk intact", out[rd_off:rd_off + len(rd)] == rd)
        a = bytearray(img[:page]); b = bytearray(out[:page])
        struct.pack_into("<I", a, 8, 0); struct.pack_into("<I", b, 8, 0)
        a[576:608] = b"\0" * 32; b[576:608] = b"\0" * 32
        check(f"{label}: other header fields identical", a == b)
        if version == 2:
            dtb_off = rd_off + len(pad(rd, page))
            check(f"{label}: dtb intact", out[dtb_off:dtb_off + 300] == dtb)
        if version <= 2:
            order = [(new_k), rd, b""] + ([b""] if version >= 1 else []) + ([dtb] if version == 2 else [])
            sha = hashlib.sha1()
            for data in order:
                sha.update(data)
                sha.update(struct.pack("<I", len(data)))
            check(f"{label}: id field is the SHA-1 of the sections", out[576:596] == sha.digest())

    # Samsung trailer is kept
    img = make_image(0, old_k, rd, 4096, tail=b"SEANDROIDENFORCE", total=64 * 1024 + 16)
    r, out, _ = run(img, new_k)
    check("samsung: marker present after the sections", out is not None and b"SEANDROIDENFORCE" in out)

    # too big is refused
    img = make_image(0, old_k, rd, 4096)  # no slack
    r, out, _ = run(img, b"X" * 200000)
    check("oversize kernel is refused", r.returncode != 0 and "larger" in r.stderr)

    # not a boot image
    r, out, _ = run(b"x" * 8192, new_k)
    check("garbage input is refused", r.returncode != 0)

    # odin tar
    with tempfile.TemporaryDirectory() as d:
        d = Path(d)
        (d / "b").write_bytes(make_image(0, old_k, rd, 4096, total=64 * 1024))
        (d / "k").write_bytes(new_k)
        r = subprocess.run([sys.executable, "-I", str(TOOL), "--boot", str(d / "b"), "--kernel", str(d / "k"),
                            "--out", str(d / "o"), "--tar", str(d / "o.tar")], capture_output=True, text=True)
        import tarfile
        names = tarfile.open(d / "o.tar").getnames() if (d / "o.tar").exists() else []
        check("odin tar contains boot.img", names == ["boot.img"])

    print(f"{check.failed} failure(s)")
    return 1 if check.failed else 0


if __name__ == "__main__":
    sys.exit(main())

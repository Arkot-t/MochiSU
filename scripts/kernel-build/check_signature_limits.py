#!/usr/bin/env python3
"""Fail if the kernel driver cannot accept the pinned manager certificate.

The driver compares the manager's signing certificate with a pinned size and SHA-256, and
reads it into a buffer capped by CERT_MAX_LENGTH in manager/apk_sign.c. A certificate bigger
than the cap is rejected every time, so the kernel boots fine, the module loads, and the app
says "Not installed" forever. That is exactly what happened with the 1278 byte MochiSU
certificate and the upstream 1024 byte cap, and nothing in the build noticed.

  check_signature_limits.py <driver dir> [--size 0x4fe]

Without --size the size is read from <driver dir>/Kbuild (KSU_NEXT_MANAGER_SIZE).
"""
import argparse
import re
import sys
from pathlib import Path


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("driver")
    ap.add_argument("--size", help="pinned certificate size, e.g. 0x4fe (default: from Kbuild)")
    a = ap.parse_args()
    d = Path(a.driver)

    src = d / "manager" / "apk_sign.c"
    if not src.is_file():
        print(f"error: {src} not found", file=sys.stderr)
        return 2
    m = re.search(r"^\s*#\s*define\s+CERT_MAX_LENGTH\s+(\d+)", src.read_text(errors="replace"), re.M)
    if not m:
        print(f"error: no CERT_MAX_LENGTH in {src}; this driver changed in a way this check does not understand", file=sys.stderr)
        return 2
    cap = int(m.group(1))

    if a.size:
        size = int(a.size, 0)
    else:
        kb = d / "Kbuild"
        k = re.search(r"^KSU_NEXT_MANAGER_SIZE\s*:=\s*(0x[0-9a-fA-F]+|\d+)\s*$", kb.read_text(errors="replace"), re.M) if kb.is_file() else None
        if not k:
            print(f"error: could not read KSU_NEXT_MANAGER_SIZE from {kb}", file=sys.stderr)
            return 2
        size = int(k.group(1), 0)

    if size > cap:
        print(f"FAILED: the pinned certificate is {size} bytes but {src} only accepts up to {cap}.\n"
              f"        A kernel built like this would never recognise the manager (the app says 'Not installed').",
              file=sys.stderr)
        return 1
    print(f"ok: certificate {size} bytes <= driver limit {cap} ({d})")
    return 0


if __name__ == "__main__":
    sys.exit(main())

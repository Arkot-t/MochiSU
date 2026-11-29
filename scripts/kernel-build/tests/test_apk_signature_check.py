#!/usr/bin/env python3
"""Run the REAL kernel manager-signature check, in user space, on APKs signed like ours.

Why this exists: the MochiSU release certificate is 1278 bytes (RSA-4096). The upstream
driver reads the certificate into a 1024 byte buffer and rejects anything bigger, so every
kernel built from this repository silently refused our manager ("Not installed"). The pinned
size and hash were right and the driver compiled, so nothing noticed.

This test extracts check_v2_signature() and its helpers from each driver's manager/apk_sign.c,
compiles them against a thin shim (tests/apk_check_shim.c) that replaces the kernel APIs with
libc/OpenSSL, creates throw-away keys of several sizes, signs a tiny APK with apksigner and asks
the kernel code whether it accepts it. For both drivers (kernel/ and kernel-legacy/):

  * a 4096-bit key (cert > 1024 bytes, like ours)        -> accepted with the right size/hash
  * a 2048-bit key (cert < 1024 bytes, like upstream)    -> accepted
  * the same APK with a wrong hash or a wrong size       -> rejected

Needs gcc, libssl-dev, keytool, zip and apksigner. Without them it skips (exit 0) unless
REQUIRE=1 is set, which CI does.
"""
import hashlib
import os
import re
import shutil
import struct
import subprocess
import sys
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
SHIM = ROOT / "scripts" / "kernel-build" / "tests" / "apk_check_shim.c"
REQUIRE = os.environ.get("REQUIRE") == "1"


def find_apksigner():
    p = shutil.which("apksigner")
    if p:
        return p
    for base in (os.environ.get("ANDROID_HOME"), os.environ.get("ANDROID_SDK_ROOT"), "/opt/android-sdk", "/usr/local/lib/android/sdk"):
        if base:
            cands = sorted(Path(base).glob("build-tools/*/apksigner"))
            if cands:
                return str(cands[-1])
    return None


def skip(why):
    print(f"SKIP: {why}")
    sys.exit(1 if REQUIRE else 0)


def extract(driver):
    src = (ROOT / driver / "manager" / "apk_sign.c").read_text()
    a = src.index("static bool read_exact")
    m = re.search(r"\n#ifdef CONFIG_KSU_DEBUG\n\s*\nint ksu_debug_manager_appid", src)
    end = m.start() if m else src.index("\n// /data/app/")
    return src[a:end]


def cert_of(apk):
    """(size, sha256) of the first certificate of the first v2 signer, parsed independently of the kernel code."""
    d = Path(apk).read_bytes()
    e = d.rfind(b"PK\x05\x06")
    cd = struct.unpack_from("<I", d, e + 16)[0]
    sz = struct.unpack_from("<Q", d, cd - 24)[0]
    pos, end, v2 = cd - sz, cd - 24, None
    while pos < end:
        ln = struct.unpack_from("<Q", d, pos)[0]
        i = struct.unpack_from("<I", d, pos + 8)[0]
        if i == 0x7109871A:
            v2 = d[pos + 12:pos + 8 + ln]
        pos += 8 + ln
    u = lambda b, o: struct.unpack_from("<I", b, o)[0]
    sl = u(v2, 4)
    signer = v2[8:8 + sl]
    sd = signer[4:4 + u(signer, 0)]
    o = 4 + u(sd, 0)
    certs = sd[o + 4:o + 4 + u(sd, o)]
    cert = certs[4:4 + u(certs, 0)]
    return len(cert), hashlib.sha256(cert).hexdigest()


def run(cmd, **kw):
    return subprocess.run(cmd, capture_output=True, text=True, **kw)


def main():
    for tool in ("gcc", "keytool", "zip"):
        if not shutil.which(tool):
            skip(f"{tool} not found")
    apksigner = find_apksigner()
    if not apksigner:
        skip("apksigner not found")

    fails = 0

    def check(name, cond):
        nonlocal fails
        print(("ok   " if cond else "FAIL ") + name)
        fails += 0 if cond else 1

    with tempfile.TemporaryDirectory() as t:
        t = Path(t)
        # signed APKs with different key sizes
        apks = {}
        for bits in (4096, 2048):
            ks = t / f"k{bits}.jks"
            r = run(["keytool", "-genkeypair", "-keystore", str(ks), "-storepass", "testtest", "-keypass", "testtest",
                     "-alias", "k", "-keyalg", "RSA", "-keysize", str(bits), "-validity", "3650",
                     "-dname", "CN=BakaSU test", "-noprompt"])
            if r.returncode:
                skip(f"keytool failed: {r.stderr.strip()[:120]}")
            raw = t / f"raw{bits}.apk"
            run(["zip", "-q", str(raw), "-r", "-j", str(SHIM)])  # any content works; the signing block is what matters
            out = t / f"app{bits}.apk"
            r = run([apksigner, "sign", "--ks", str(ks), "--ks-pass", "pass:testtest", "--key-pass", "pass:testtest",
                     "--min-sdk-version", "24", "--v1-signing-enabled", "false", "--v2-signing-enabled", "true",
                     "--v3-signing-enabled", "false", "--out", str(out), str(raw)])
            if r.returncode:
                skip(f"apksigner failed: {r.stderr.strip()[:160]}")
            apks[bits] = out

        for drv in ("kernel", "kernel-legacy"):
            d = t / drv
            d.mkdir()
            (d / "kernel_part.inc").write_text(extract(drv))
            shutil.copy(SHIM, d / "shim.c")
            exe = d / "apkcheck"
            r = run(["gcc", "-O1", "-w", "-o", str(exe), "shim.c", "-lcrypto"], cwd=d)
            if r.returncode:
                print(r.stderr[-800:])
                check(f"{drv}: the extracted kernel code compiles in user space", False)
                continue

            def accepts(apk, size, digest):
                return run([str(exe), str(apk), str(size), digest]).returncode == 0

            for bits, apk in apks.items():
                size, digest = cert_of(apk)
                tag = f"{drv}: {bits}-bit key, certificate {size} bytes"
                check(f"{tag} -> accepted with the right size and hash", accepts(apk, size, digest))
                check(f"{tag} -> rejected with a wrong hash", not accepts(apk, size, "0" * 64))
                check(f"{tag} -> rejected with a wrong size", not accepts(apk, size + 1, digest))
            big, _ = cert_of(apks[4096])
            check(f"{drv}: the certificate really is bigger than the old 1024 byte cap ({big})", big > 1024)

    print(f"{fails} failure(s)")
    return 1 if fails else 0


if __name__ == "__main__":
    sys.exit(main())

#!/usr/bin/env python3
"""check_signature_limits.py must pass for the real drivers and fail for the old 1024 cap."""
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
TOOL = ROOT / "scripts" / "kernel-build" / "check_signature_limits.py"
fails = 0


def run(driver, *extra):
    return subprocess.run([sys.executable, "-I", str(TOOL), str(driver), *extra], capture_output=True, text=True)


def check(name, cond):
    global fails
    print(("ok   " if cond else "FAIL ") + name)
    fails += 0 if cond else 1


for drv in ("kernel", "kernel-legacy"):
    r = run(ROOT / drv, "--size", "0x4fe")
    check(f"{drv}: the 1278 byte MochiSU certificate fits", r.returncode == 0)

with tempfile.TemporaryDirectory() as t:
    d = Path(t) / "drv"
    (d / "manager").mkdir(parents=True)
    shutil.copy(ROOT / "kernel" / "manager" / "apk_sign.c", d / "manager" / "apk_sign.c")
    src = d / "manager" / "apk_sign.c"
    src.write_text(src.read_text().replace("#define CERT_MAX_LENGTH 8192", "#define CERT_MAX_LENGTH 1024"))
    r = run(d, "--size", "0x4fe")
    check("the old 1024 byte cap is rejected for the 1278 byte certificate", r.returncode == 1 and "never recognise" in r.stderr)
    r = run(d, "--size", "0x3e6")
    check("the old cap still accepts a 998 byte certificate", r.returncode == 0)
    src.write_text("int nothing;\n")
    r = run(d, "--size", "0x4fe")
    check("a driver without the cap constant is flagged, not silently accepted", r.returncode == 2)

print(f"{fails} failure(s)")
sys.exit(1 if fails else 0)

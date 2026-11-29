#!/usr/bin/env python3
"""Check that a kernel driver and the manager app speak exactly the same protocol.

The manager talks to the kernel through numeric command IDs and C structs shared in
uapi/*.h. Two copies can both say "UAPI version 6" and still disagree on an ID or a
struct field; the phone then shows root as "not installed" or misbehaves.

This compares every constant (#define NAME value / static const T NAME = value),
every enum and every struct body, ignoring formatting, so a driver that writes
`#define X 1` and an app that writes `static const __u32 X = 1;` are equal.

  check_uapi.py <driver include/uapi dir> <manager uapi dir>
"""
import re
import sys
from pathlib import Path


def strip_comments(s):
    s = re.sub(r"/\*.*?\*/", "", s, flags=re.S)
    return re.sub(r"//[^\n]*", "", s)


def norm(v):
    return re.sub(r"\s+", "", v).replace("(", "").replace(")", "").lower()


def parse(path):
    s = strip_comments(Path(path).read_text(encoding="utf-8", errors="replace"))
    consts = {}
    for m in re.finditer(r"^[ \t]*#define\s+([A-Za-z0-9_]+)[ \t]+([^\n]+)", s, re.M):
        consts[m.group(1)] = norm(m.group(2).rstrip("\\"))
    for m in re.finditer(r"static\s+const\s+[\w\s\*]+?\b([A-Za-z0-9_]+)\s*=\s*([^;]+);", s):
        consts[m.group(1)] = norm(m.group(2))
    structs = {m.group(1): re.sub(r"\s+", " ", m.group(2)).strip() for m in re.finditer(r"struct\s+(\w+)\s*\{([^}]*)\}", s)}
    enums = {m.group(1) or f"#{i}": norm(m.group(2)) for i, m in enumerate(re.finditer(r"enum\s*(\w*)\s*\{([^}]*)\}", s))}
    return consts, structs, enums


def main():
    if len(sys.argv) != 3:
        print(__doc__)
        return 2
    drv, app = Path(sys.argv[1]), Path(sys.argv[2])
    problems = []
    checked = 0
    for h in sorted(drv.glob("*.h")):
        other = app / h.name
        if not other.is_file():
            problems.append(f"{h.name}: the driver has it but the manager does not")
            continue
        checked += 1
        dc, ds, de = parse(h)
        ac, as_, ae = parse(other)
        for k in sorted(set(dc) | set(ac)):
            if k not in dc:
                problems.append(f"{h.name}: {k} exists only in the manager")
            elif k not in ac:
                problems.append(f"{h.name}: {k} exists only in the driver")
            elif dc[k] != ac[k]:
                problems.append(f"{h.name}: {k} differs (driver={dc[k]} manager={ac[k]})")
        for k in sorted(set(ds) | set(as_)):
            if ds.get(k) != as_.get(k):
                problems.append(f"{h.name}: struct {k} differs")
        if de != ae:
            problems.append(f"{h.name}: an enum differs")
    if problems:
        print("UAPI MISMATCH between the driver and the manager:")
        for p in problems:
            print("  -", p)
        return 1
    print(f"UAPI identical across {checked} headers")
    return 0


if __name__ == "__main__":
    sys.exit(main())

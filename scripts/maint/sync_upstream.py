#!/usr/bin/env python3
"""Bring upstream KernelSU-Next changes into MochiSU with a real three-way merge.

MochiSU does not carry upstream's git history, so a plain `git merge` is not possible. This script
rebuilds the merge file by file: for every file upstream changed between BASE (the commit MochiSU was
last synced with, recorded in docs/UPSTREAM.md) and TARGET (the new upstream commit) it merges

    ours   = the file in this repository
    base   = the file at BASE upstream
    theirs = the file at TARGET upstream

with `git merge-file`. Files MochiSU never touched are simply replaced; files MochiSU changed (Samsung
layer, pinned signature, edition marker, ...) keep their changes and receive the upstream ones. Anything
that cannot be merged cleanly is left with conflict markers and listed, never silently dropped.

Usage (dry run first, nothing is written without --write):

    git clone --filter=blob:none --no-checkout https://github.com/KernelSU-Next/KernelSU-Next /tmp/ksun
    scripts/maint/sync_upstream.py --upstream /tmp/ksun --base <commit in docs/UPSTREAM.md> --target origin/dev
    scripts/maint/sync_upstream.py --upstream /tmp/ksun --base <same> --target origin/dev --write

Afterwards: update docs/UPSTREAM.md and NOTICE.md, and compile (see docs/UPSTREAM.md, "How it was checked").
A merge that is clean does not prove the result is correct: build it.
"""
import argparse
import os
import subprocess
import sys
import tempfile

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))


def git(upstream, *args):
    return subprocess.run(["git", *args], cwd=upstream, capture_output=True)


def show(upstream, rev, path):
    r = git(upstream, "show", f"{rev}:{path}")
    return r.stdout if r.returncode == 0 else None


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--upstream", required=True, help="a clone of KernelSU-Next with its history")
    ap.add_argument("--base", required=True, help="upstream commit MochiSU was last synced with")
    ap.add_argument("--target", default="origin/dev", help="upstream commit to bring in (default origin/dev)")
    ap.add_argument("--paths", nargs="+", default=["kernel", "uapi", "userspace"],
                    help="directories to sync (default: kernel uapi userspace)")
    ap.add_argument("--write", action="store_true", help="write the result into this repository")
    a = ap.parse_args()

    r = git(a.upstream, "rev-parse", "--verify", a.target + "^{commit}")
    if r.returncode != 0:
        sys.exit(f"target {a.target} not found in {a.upstream}")
    target_sha = r.stdout.decode().strip()
    if git(a.upstream, "rev-parse", "--verify", a.base + "^{commit}").returncode != 0:
        sys.exit(f"base {a.base} not found in {a.upstream}")

    listing = git(a.upstream, "diff", "--name-status", "--no-renames", a.base, a.target, "--", *a.paths)
    if listing.returncode != 0:
        sys.exit(listing.stderr.decode())
    lines = [l for l in listing.stdout.decode().splitlines() if l.strip()]

    added, deleted, clean, same, skipped, conflicts = [], [], [], [], [], []
    for line in lines:
        status, path = line.split("\t", 1)
        mine = os.path.join(ROOT, path)
        base = show(a.upstream, a.base, path)
        theirs = show(a.upstream, a.target, path)
        ours = open(mine, "rb").read() if os.path.isfile(mine) else None

        def write(data):
            if a.write:
                os.makedirs(os.path.dirname(mine), exist_ok=True)
                open(mine, "wb").write(data)

        if status == "A":
            if ours is None:
                write(theirs)
                added.append(path)
            elif ours == theirs:
                same.append(path)
            else:
                conflicts.append((path, "added upstream but a different file exists here"))
            continue
        if status == "D":
            if ours is None:
                continue
            if ours == base:
                if a.write:
                    os.remove(mine)
                deleted.append(path)
            else:
                conflicts.append((path, "deleted upstream but modified here"))
            continue
        # modified upstream
        if ours is None:
            skipped.append((path, "does not exist in MochiSU (removed on purpose?)"))
            continue
        if ours == theirs:
            same.append(path)
            continue
        if ours == base:
            write(theirs)
            clean.append((path, "replaced by upstream (not touched here)"))
            continue
        with tempfile.TemporaryDirectory() as d:
            fo, fb, ft = (os.path.join(d, n) for n in ("ours", "base", "theirs"))
            open(fo, "wb").write(ours)
            open(fb, "wb").write(base)
            open(ft, "wb").write(theirs)
            m = subprocess.run(["git", "merge-file", "-p", "-L", "MochiSU", "-L", "upstream-base", "-L", "upstream-target",
                                fo, fb, ft], capture_output=True)
        write(m.stdout)
        if m.returncode == 0:
            clean.append((path, "merged with our local changes"))
        else:
            conflicts.append((path, f"{m.returncode} conflict hunk(s), markers left in the file"))

    print(f"upstream {a.base[:9]} -> {target_sha[:9]}   ({'WRITTEN' if a.write else 'dry run, nothing written'})")
    print(f"added {len(added)}, deleted {len(deleted)}, merged/replaced {len(clean)}, already identical {len(same)}, "
          f"skipped {len(skipped)}, CONFLICTS {len(conflicts)}")
    for p in added:
        print("  +", p)
    for p in deleted:
        print("  -", p)
    for p, why in clean:
        print("  ~", p, "-", why)
    for p, why in skipped:
        print("  ?", p, "-", why)
    for p, why in conflicts:
        print("  !!", p, "-", why)
    return 1 if conflicts else 0


if __name__ == "__main__":
    sys.exit(main())

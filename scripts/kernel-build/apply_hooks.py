#!/usr/bin/env python3
"""Add the KernelSU Next manual hooks to a kernel source tree (old kernels, < 4.17).

Kernels older than 4.17 have no pt_regs syscall ABI, so the driver cannot hook the
syscall table and the hooks must live in the kernel source. This script inserts them.

Safety rules (a half-patched kernel is worse than an unpatched one):
  * ALL-OR-NOTHING: every hook is located first; if any required one cannot be found
    (unusual kernel layout) nothing is written and the exit code is 2.
  * Anchors are function names and statements, never line numbers.
  * Idempotent: hooks that are already present are left alone.
  * Everything is wrapped in "#ifdef CONFIG_KSU", so a kernel configured without
    CONFIG_KSU compiles exactly as before.

Hook signatures follow the driver in kernel-legacy/ (not the older public guide, which
predates ksu_handle_sys_read(fd) and ksu_handle_newfstat_ret()).

  apply_hooks.py --kernel <source-root>            patch
  apply_hooks.py --kernel <source-root> --check    only report which hooks are present
"""
import argparse
import re
import sys
from pathlib import Path


# --------------------------------------------------------------------------------------
# Minimal C scanning: enough to find a function and its braces without being fooled by
# comments, strings or character literals.
# --------------------------------------------------------------------------------------
def _skip_non_code(s, i):
    """If s[i] starts a comment/string/char literal return the index after it, else i."""
    if s.startswith("/*", i):
        j = s.find("*/", i + 2)
        return len(s) if j < 0 else j + 2
    if s.startswith("//", i):
        j = s.find("\n", i)
        return len(s) if j < 0 else j
    if s[i] in "\"'":
        q = s[i]
        j = i + 1
        while j < len(s) and s[j] != q:
            j += 2 if s[j] == "\\" else 1
        return j + 1
    return i


def match_close(s, open_idx, open_ch, close_ch):
    """Index of the bracket closing the one at open_idx, or -1."""
    depth = 0
    i = open_idx
    while i < len(s):
        j = _skip_non_code(s, i)
        if j != i:
            i = j
            continue
        if s[i] == open_ch:
            depth += 1
        elif s[i] == close_ch:
            depth -= 1
            if depth == 0:
                return i
        i += 1
    return -1


def find_function(s, header_re):
    """Locate a function definition whose header starts at a line matching header_re.

    Returns (header_start, body_open, body_close) or None. Prototypes (';' after the
    parameter list) are skipped.
    """
    for m in re.finditer(header_re, s, re.M):
        paren = s.find("(", m.start())
        if paren < 0:
            continue
        pclose = match_close(s, paren, "(", ")")
        if pclose < 0:
            continue
        k = pclose + 1
        while k < len(s) and s[k] in " \t\r\n":
            k += 1
        if k < len(s) and s[k] == "{":
            end = match_close(s, k, "{", "}")
            if end > 0:
                return m.start(), k, end
    return None


class Patch:
    """One source file being edited in memory."""

    def __init__(self, path):
        self.path = path
        self.text = path.read_text(encoding="utf-8", errors="surrogateescape")
        self.changed = False

    def insert_at(self, idx, block):
        self.text = self.text[:idx] + block + self.text[idx:]
        self.changed = True


def line_start(s, idx):
    return s.rfind("\n", 0, idx) + 1


def code_find(s, regex, lo, hi):
    """First regex match within s[lo:hi] that is real code (not in a comment or string)."""
    # one pass over the region to record every comment/string span, so multi-line
    # comments that start before the match are handled too
    spans = []
    i = lo
    while i < hi:
        j = _skip_non_code(s, i)
        if j != i:
            spans.append((i, j))
            i = j
        else:
            i += 1
    for m in re.finditer(regex, s[lo:hi]):
        pos = lo + m.start()
        if not any(a <= pos < b for a, b in spans):
            return pos, lo + m.end()
    return None


# --------------------------------------------------------------------------------------
# The hooks
# --------------------------------------------------------------------------------------
IF_KSU = "#ifdef CONFIG_KSU\n"
ENDIF = "#endif\n"


def decl(text):
    return IF_KSU + text.rstrip("\n") + "\n" + ENDIF


def call(text):
    return IF_KSU + text.rstrip("\n") + "\n" + ENDIF


# Each hook: file, [function header regexes tried in order], anchor inside the body
# (regex + whether to insert before or after the anchor's line), declaration, call,
# marker (text whose presence means "already patched"), required?
HOOKS = [
    dict(
        name="execve",
        file="fs/exec.c",
        funcs=[r"^int\s+do_execve\s*\("],
        anchor=r"return\s+do_execveat_common\s*\(\s*AT_FDCWD\s*,\s*filename\s*,\s*argv\s*,\s*envp\s*,\s*0\s*\)\s*;",
        where="before",
        decl="extern int ksu_handle_execveat(int *fd, struct filename **filename_ptr, void *argv, void *envp, int *flags);",
        call="\tksu_handle_execveat((int *)AT_FDCWD, &filename, &argv, &envp, 0);",
        marker=r"ksu_handle_execveat\s*\(\s*\(int \*\)AT_FDCWD",
        required=True,
    ),
    dict(
        name="compat_execve",
        file="fs/exec.c",
        funcs=[r"^(?:static\s+)?int\s+compat_do_execve\s*\("],
        anchor=r"return\s+do_execveat_common\s*\(\s*AT_FDCWD\s*,\s*filename\s*,\s*argv\s*,\s*envp\s*,\s*0\s*\)\s*;",
        where="before",
        decl=None,
        call="\tksu_handle_execveat((int *)AT_FDCWD, &filename, &argv, &envp, 0);",
        marker=None,  # shares the marker check with execve by position (see below)
        required=False,
    ),
    dict(
        name="faccessat",
        file="fs/open.c",
        funcs=[r"^SYSCALL_DEFINE3\s*\(\s*faccessat\b", r"^(?:static\s+)?long\s+do_faccessat\s*\("],
        anchor=r"if\s*\(\s*mode\s*&\s*~S_IRWXO\s*\)",
        where="before",
        decl="extern int ksu_handle_faccessat(int *dfd, const char __user **filename_user, int *mode, int *flags);",
        call="\tksu_handle_faccessat(&dfd, &filename, &mode, NULL);",
        marker=r"ksu_handle_faccessat\s*\(",
        required=True,
    ),
    dict(
        name="read",
        file="fs/read_write.c",
        funcs=[r"^ssize_t\s+ksys_read\s*\(", r"^SYSCALL_DEFINE3\s*\(\s*read\b"],
        anchor=r"if\s*\(\s*f\.file\s*\)",
        where="before",
        decl="extern bool ksu_vfs_read_hook __read_mostly;\nextern void ksu_handle_sys_read(unsigned int fd);",
        call="\tif (unlikely(ksu_vfs_read_hook))\n\t\tksu_handle_sys_read(fd);",
        marker=r"ksu_handle_sys_read\s*\(",
        required=True,
    ),
    dict(
        name="newfstatat",
        file="fs/stat.c",
        funcs=[r"^SYSCALL_DEFINE4\s*\(\s*newfstatat\b"],
        anchor=r"error\s*=\s*vfs_fstatat\s*\(",
        where="before",
        decl="extern int ksu_handle_stat(int *dfd, const char __user **filename_user, int *flags);",
        call="\tksu_handle_stat(&dfd, &filename, &flag);",
        marker=r"ksu_handle_stat\s*\(",
        required=True,
    ),
    dict(
        name="newfstat",
        file="fs/stat.c",
        funcs=[r"^SYSCALL_DEFINE2\s*\(\s*newfstat\b"],
        anchor=r"return\s+error\s*;",
        where="before",
        decl="extern void ksu_handle_newfstat_ret(unsigned int *fd, struct stat __user **statbuf_ptr);",
        call="\tksu_handle_newfstat_ret(&fd, &statbuf);",
        marker=r"ksu_handle_newfstat_ret\s*\(",
        required=True,
    ),
    dict(
        name="reboot",
        file="kernel/reboot.c",
        funcs=[r"^SYSCALL_DEFINE4\s*\(\s*reboot\b"],
        anchor=r"if\s*\(\s*!\s*ns_capable\s*\(",
        where="before",
        decl="extern int ksu_handle_sys_reboot(int magic1, int magic2, unsigned int cmd, void __user **arg);",
        call="\tksu_handle_sys_reboot(magic1, magic2, cmd, &arg);",
        marker=r"ksu_handle_sys_reboot\s*\(",
        required=True,
    ),
    dict(
        name="input",
        file="drivers/input/input.c",
        funcs=[r"^static\s+void\s+input_handle_event\s*\("],
        anchor=r"int\s+disposition\s*=\s*input_get_disposition\s*\([^;]*\)\s*;",
        where="after",
        decl="extern int ksu_handle_input_handle_event(unsigned int *type, unsigned int *code, int *value);",
        call="\tksu_handle_input_handle_event(&type, &code, &value);",
        marker=r"ksu_handle_input_handle_event\s*\(",
        required=True,
    ),
]


def plan(root):
    """Compute the edits for every hook without writing anything.

    Returns (edits, report) where edits maps Path -> new text.
    """
    patches = {}
    report = []
    ok = True
    decl_done = set()

    for h in HOOKS:
        path = root / h["file"]
        if not path.is_file():
            report.append((h["name"], "MISSING-FILE" if h["required"] else "skipped (file absent)"))
            ok = ok and not h["required"]
            continue
        p = patches.setdefault(path, Patch(path))
        s = p.text

        # already patched?
        if h["marker"] and re.search(h["marker"], s):
            report.append((h["name"], "already present"))
            continue

        # Try each candidate function until one contains the anchor statement. Some
        # kernels keep the real code in a helper (e.g. do_faccessat) and leave the
        # SYSCALL_DEFINE as a thin wrapper, so "function found" is not enough.
        loc = None
        a = None
        saw_function = False
        for fre in h["funcs"]:
            cand = find_function(s, fre)
            if not cand:
                continue
            saw_function = True
            hdr, bopen, bclose = cand
            # the optional compat hook: skip if the call is already inside this function
            if h["marker"] is None and "ksu_handle_execveat" in s[bopen:bclose]:
                loc, a = cand, "present"
                break
            found = code_find(s, h["anchor"], bopen, bclose)
            if found:
                loc, a = cand, found
                break
        if not loc:
            why = "NOT FOUND (anchor statement)" if saw_function else "NOT FOUND (function)"
            report.append((h["name"], why if h["required"] else "skipped (not present in this kernel)"))
            ok = ok and not h["required"]
            continue
        if a == "present":
            report.append((h["name"], "already present"))
            continue
        hdr, bopen, bclose = loc
        astart, aend = a

        # 1) the call (done first: it is after the declaration position, so indexes stay valid)
        if h["where"] == "before":
            ins = line_start(s, astart)
        else:
            ins = s.find("\n", aend) + 1
        p.insert_at(ins, call(h["call"]))

        # 2) the extern declaration, once per (file, text), before the function header
        key = (h["file"], h["decl"])
        if h["decl"] and key not in decl_done and h["decl"].split("(")[0] not in p.text[: hdr + 1]:
            p.insert_at(line_start(p.text, hdr), decl(h["decl"]) + "\n")
            decl_done.add(key)
        report.append((h["name"], "patched"))

    edits = {path: p.text for path, p in patches.items() if p.changed}
    return edits, report, ok


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--kernel", required=True, help="kernel source root (contains fs/, kernel/, drivers/)")
    ap.add_argument("--check", action="store_true", help="only report, never write")
    args = ap.parse_args()

    root = Path(args.kernel)
    if not (root / "fs" / "exec.c").is_file():
        print(f"error: {root} does not look like a kernel source root (no fs/exec.c)", file=sys.stderr)
        return 1

    edits, report, ok = plan(root)
    width = max(len(n) for n, _ in report)
    for name, state in report:
        print(f"  {name:<{width}}  {state}")

    if not ok:
        print("\nERROR: at least one required hook could not be placed. NOTHING was written.\n"
              "This kernel's layout differs from what the patcher knows. Options: apply the hooks by hand\n"
              "(see docs/KERNEL_BUILD.md), use a kernel >= 4.17 (no source hooks needed), or use a kernel\n"
              "tree that already contains the KernelSU hooks.", file=sys.stderr)
        return 2
    if args.check:
        pending = [n for n, st in report if st == "patched"]
        if pending:
            print(f"\n{len(pending)} hook(s) still missing: {', '.join(pending)}")
            return 3
        print("\nall required hooks are present")
        return 0

    for path, text in edits.items():
        path.write_text(text, encoding="utf-8", errors="surrogateescape")
    print(f"\n{len(edits)} file(s) modified" if edits else "\nnothing to do")
    return 0


if __name__ == "__main__":
    sys.exit(main())

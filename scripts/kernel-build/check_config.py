#!/usr/bin/env python3
"""Verify a final kernel .config. Kconfig silently drops options whose dependencies are
not met, so "I set CONFIG_KSU=y" proves nothing until the resolved .config says so.

  check_config.py <.config> --require CONFIG_A=y CONFIG_B=y
                            --forbid-regex '^CONFIG_(UH|RKP|KDP)(_[A-Z0-9_]+)?$'
                            --warn CONFIG_C=y

Exit status: 0 ok, 1 a required option is wrong or a forbidden one is still enabled.
"""
import argparse
import re
import sys


def load(path):
    cfg = {}
    with open(path, encoding="utf-8", errors="replace") as f:
        for line in f:
            line = line.rstrip("\n")
            m = re.match(r"^(CONFIG_[A-Za-z0-9_]+)=(.*)$", line)
            if m:
                cfg[m.group(1)] = m.group(2)
                continue
            m = re.match(r"^# (CONFIG_[A-Za-z0-9_]+) is not set$", line)
            if m:
                cfg[m.group(1)] = "n"
    return cfg


def want(cfg, spec):
    name, _, val = spec.partition("=")
    return cfg.get(name, "n") == (val or "y")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("config")
    ap.add_argument("--require", nargs="*", default=[])
    ap.add_argument("--warn", nargs="*", default=[])
    ap.add_argument("--forbid-regex", default=None)
    args = ap.parse_args()

    cfg = load(args.config)
    bad = 0

    for spec in args.require:
        have = cfg.get(spec.partition("=")[0], "n")
        if want(cfg, spec):
            print(f"  ok       {spec}")
        else:
            print(f"  MISSING  {spec}   (resolved config has {have!r}; a dependency is probably unmet)")
            bad += 1

    for spec in args.warn:
        if not want(cfg, spec):
            print(f"  warning  {spec} is not enabled")

    if args.forbid_regex:
        rx = re.compile(args.forbid_regex)
        still = sorted(k for k, v in cfg.items() if rx.match(k) and v not in ("n", ""))
        for k in still:
            print(f"  FORBIDDEN {k}={cfg[k]} is still enabled")
        bad += len(still)

    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())

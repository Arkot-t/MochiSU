# 🍡 MochiSU <number> · Mochi

Kernel-based root for Android, for **any phone**.

## Tested

| Phone | Setup | Result |
| --- | --- | --- |
| Poco F1 (LineageOS 22.2, kernel 4.9) | full kernel with the legacy driver | boots, **Working**, `su` gives `uid=0` |
| Galaxy A06 and A56 | with the Hoshi app, see its release | **Working** |
| Galaxy A14 5G (Exynos, Android 15) | with this app (0.2.1), module patched into the boot image | **boot loop** (one attempt). The Hoshi app worked on it, preliminary: see the Hoshi release |

The 0.2.0 apps of all three editions were installed and worked on the maintainer's phones. At release time, <number> itself had not been tried on a phone. MochiSU does **not** hide root from other apps. **On a Samsung phone use MochiSU Hoshi.**

## Install

1. Install **`MochiSU_<version>_*-release.apk`**. (The `spoofed` file is the same app under a random package name, for apps that look for root managers by package name. Most people do not need it.)
2. The app only works with a kernel or module built from this project, because the kernel trusts one signing key:

| Your phone | What to use |
| --- | --- |
| Android 12+ with a GKI kernel | the `*_kernelsu.ko` for your kernel in the files below. In the app, open **Install**, patch your `boot.img` / `init_boot.img` and flash it |
| Older or non-GKI kernel | a full kernel with the MochiSU driver, see `docs/KERNEL_BUILD.md` |

3. Reboot and open the app. It should say **Working** and **MochiSU release key ✓**.

> Keep a copy of your stock `boot` / `init_boot` image and know how to restore it before you flash anything.

## Files

| File | What it is |
| --- | --- |
| `MochiSU_<version>_*-release.apk` | the app |
| `…spoofed….apk` | the same app with a random package name |
| `*_kernelsu.ko` | loadable module, one per Android kernel version |
| `*_susfs_guard_lkm.ko` | SuSFS guard module (loaded from the app's Settings) |
| `ksud-*` | the command-line tool (already inside the app) |
| `SHA256SUMS.txt` | checksums: `sha256sum -c SHA256SUMS.txt --ignore-missing` |

Source code: https://github.com/Arkot-t/MochiSU

All apps are signed with the same key (certificate SHA-256 `89ddfd2882cd972f4dcc0e2296b0fa5116c0897ce2214d33de58df8299e42f07`). Built on [KernelSU Next](https://github.com/KernelSU-Next/KernelSU-Next) (GPL).

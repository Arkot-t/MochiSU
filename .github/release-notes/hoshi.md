# 🌟 MochiSU Hoshi <number> · Samsung edition

The Samsung edition of MochiSU: the same app plus the Samsung layer (KDP / RKP / DEFEX) and a night-sky look.

## Tested

| Phone | Setup | Result |
| --- | --- | --- |
| Galaxy A06 4G (`SM-A065M`, `android15-6.6.56`) | **full kernel** flashed with Odin | boots, **Working**, root, modules load, Wi-Fi and camera normal |
| Galaxy A56 (`android15-6.6`) | Samsung-variant module loaded in RAM | **Working**, modules run (temporary: gone after a reboot) |
| Galaxy A14 5G (`SM-A146M`, Exynos 1330, Android 15), **preliminary** | module patched into **both** `init_boot` and `vendor_boot` with the app (0.2.1), flashed | boots, the app shows **Working**; root for apps and modules not checked yet. With only one of the two images it booted **without root** (the stock images show `/init` only in `init_boot`, so a test with `init_boot` alone is pending) |

The 0.2.0 apps of all three editions were installed and worked on the maintainer's phones. At release time, <number> itself had not been tried on a phone. MochiSU does **not** hide root from other apps.

> **On a Samsung use the full kernel or the Hoshi module.** The generic `android15-6.6` module rebooted the Galaxy A56, so in this release that module is the Samsung variant. The modules for other kernel versions are generic. Apart from the preliminary Galaxy A14 5G result (`android13-5.15`, read from its stock images), they have not been tried on a Samsung phone, where RKP may reboot it.

## Install

1. Install **`MochiSU_Hoshi_<version>_*-release.apk`**. (The `spoofed` file is the same app under a random package name, for apps that look for root managers by package name. Most people do not need it.)
2. The app only works with a kernel or module built from this project, because the kernel trusts one signing key:

| Your phone | What to use |
| --- | --- |
| Android 12+ with a GKI kernel | the `*_kernelsu.ko` for your kernel in the files below. In the app, open **Install**, patch your `boot.img` / `init_boot.img` and flash it |
| Samsung Exynos with a GKI kernel (seen on the Galaxy A14 5G, preliminary) | the same module, patched into **both** `init_boot.img` **and** `vendor_boot.img`: *Install → Select a file*, once for each image (the app patches one image per run), then flash both, which is what worked on that phone (one phone only). The stock images show `/init` only in `init_boot`, so `init_boot` alone should be enough; that test is pending. Never flash a patched `vendor_boot` without the patched `init_boot` |
| Older or non-GKI kernel | a full kernel with the MochiSU driver, see `docs/KERNEL_BUILD.md` |

3. Reboot and open the app. It should say **Working** and **MochiSU release key ✓**.

> Keep a copy of your stock `boot` / `init_boot` image (and `vendor_boot` on an Exynos) and know how to restore it before you flash anything.

### Full kernel on a Samsung

1. Build the kernel with the MochiSU driver (see `docs/KERNEL_BUILD.md`).
2. Put it into **your own** stock `boot.img` with `scripts/kernel-build/repack_boot.py --boot stock_boot.img --kernel Image.gz --out boot_new.img --tar boot_new.tar`. It keeps the Samsung marker and the AVB footer.
3. Download mode, Odin, `boot_new.tar` in **AP**, Start. The bootloader must be unlocked. Keep the stock `boot.img` as a tar to flash back.

## Files

| File | What it is |
| --- | --- |
| `MochiSU_Hoshi_<version>_*-release.apk` | the app |
| `…spoofed….apk` | the same app with a random package name |
| `*_kernelsu.ko` | loadable module, one per Android kernel version |
| `*_susfs_guard_lkm.ko` | SuSFS guard module (loaded from the app's Settings) |
| `ksud-*` | the command-line tool (already inside the app) |
| `SHA256SUMS.txt` | checksums: `sha256sum -c SHA256SUMS.txt --ignore-missing` |

Source code: https://github.com/Arkot-t/MochiSU

All apps are signed with the same key (certificate SHA-256 `89ddfd2882cd972f4dcc0e2296b0fa5116c0897ce2214d33de58df8299e42f07`). Built on [KernelSU Next](https://github.com/KernelSU-Next/KernelSU-Next) (GPL).

# 🌟 MochiSU Hoshi <version> · Samsung edition

**The Samsung edition of MochiSU.** Same code as Mochi, plus the Samsung layer (KDP / RKP / DEFEX) and a night-sky look. Pre-release.

## ✅ Tested on real Samsung phones

| Phone | Setup | Result |
| --- | --- | --- |
| **Galaxy A06 4G** (`SM-A065M`, firmware `A065MUBUBCZD2`, `android15-6.6.56`) | **full kernel**, built from the source Samsung publishes with the public AOSP toolchain, repacked into the stock `boot.img`, flashed with Odin | Boots first time, no boot loop, no AVB errors. App says **Working** with `MochiSU release key ✓`, real root (`uid=0`), modules load and run, Wi-Fi, camera and hardware normal with the stock vendor modules. Persistent. |
| **Galaxy A56** (`android15-6.6`) | the Samsung-variant module loaded **in RAM** (nothing written to boot) | App recognises it and shows *Hoshi edition (Samsung)*, modules start, even after a soft reboot. Temporary: a full reboot removes it. |

One device of each kind, tested by the maintainer. The details, and what was **not** checked, are in the README's status table.

> ℹ️ The phone tests above were made on earlier builds of the same code. The exact files attached here have not each been installed on a phone yet.

> ⚠️ **Use the Hoshi module on Samsung.** The generic (non-Samsung) `android15-6.6` module **rebooted the Galaxy A56** when loaded. In this release the `android15-6.6` module is the Samsung variant; the modules for the other kernels are generic and have **not** been tried on a Samsung phone, where RKP may reboot it. On a Samsung the proven route is a **full kernel**.
>
> 🧪 Not measured: what KDP / RKP / DEFEX change in practice, and long-term stability. **MochiSU does not hide root.**

## 📦 What is in this release

| File | What it is |
| --- | --- |
| `MochiSU_Hoshi_<version>_*-release.apk` | the app |
| `…-spoofed-…apk` | the same app with a random package name |
| `*_kernelsu.ko` | loadable kernel module, one per Android kernel (KMI) |
| `*_susfs_guard_lkm.ko` | the SuSFS guard module, loaded from the app's Settings |
| `ksud-*` | the command-line tool, for developers (it is already inside the APK) |
| `SHA256SUMS.txt` | checksums |

## 🛠️ Flash a full kernel on a Samsung (what worked on the A06)

1. Build the kernel with the workflow (see `build-a06.yml` and docs/KERNEL_BUILD.md). Use **your own** stock `boot.img` for your exact firmware.
2. Repack it: `scripts/kernel-build/repack_boot.py --boot stock_boot.img --kernel Image.gz --out boot_new.img --tar boot_new.tar`. It keeps the Samsung marker and the AVB footer.
3. Put the phone in Download mode, open Odin, put `boot_new.tar` in **AP** and press Start. The bootloader must be unlocked.
4. Keep the stock `boot.img` as a tar so you can flash it back if something goes wrong.

## 📥 Install

1. **Install the app.** Pick the `MochiSU_Hoshi_<version>_*-release.apk` file below. (The `…-spoofed-…` one is the same app with a random package name, for apps that look for root managers by package. Most people do not need it.)
2. **Install the kernel part.** The kernel only accepts the MochiSU signature, so the app needs a kernel or module built from this project:

| Your phone | What to flash |
| --- | --- |
| GKI 5.10+ (most Android 12+ phones) | the matching `*_kernelsu.ko` from the assets, via the app's install screen, patching your `boot.img` / `init_boot.img` |
| Samsung with a stock GKI kernel | a **full kernel**. See docs/KERNEL_BUILD.md and `build-a06.yml` as a worked example |
| Non-GKI / older (4.4 to 5.4) | a full kernel with the legacy driver (`build-mochisu.yml`, `build-poco-f1.yml`) |

3. Reboot and open the app. It should say **Working** and **MochiSU release key ✓**.

> 💾 **Keep a copy of your stock `boot` / `init_boot` image** and know how to restore it (Odin, fastboot or recovery) before you flash anything. A wrong kernel can boot-loop a phone. No warranty.

## 🔐 Verify your download

```sh
sha256sum -c SHA256SUMS.txt --ignore-missing
```

All APKs are signed with the same key, certificate SHA-256 `89ddfd2882cd972f4dcc0e2296b0fa5116c0897ce2214d33de58df8299e42f07`. The kernel trusts only that certificate.

<sub>Built on [KernelSU Next](https://github.com/KernelSU-Next/KernelSU-Next) (GPL-2.0). Source for this release: the tag of this repository. · (=^･ω･^=)</sub>

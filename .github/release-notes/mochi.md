# 🍡 MochiSU <version> · Mochi

**Kernel-based root for Android, for any phone.** Pre-release.

## ✅ Tested on real phones

| Phone | Setup | Result |
| --- | --- | --- |
| **Poco F1** (LineageOS 22.2, kernel 4.9) | full kernel with the legacy driver, flashed from recovery | Boots, app says **Working** (`BUILT-IN (LEGACY)`), `adb shell su` gives `uid=0` in `u:r:ksu:s0` |
| **Galaxy A06 4G** (`SM-A065M`, `android15-6.6.56`) | full kernel built in GitHub Actions, flashed with Odin | Boots first time, root works, modules load. Wi-Fi and camera normal (tested with the Hoshi app) |
| **Galaxy A56** (`android15-6.6`) | Samsung-variant module loaded in RAM | Works, modules run (Hoshi app). Temporary: gone after a reboot |

One device of each kind, tested by the maintainer. The details, and what was **not** checked, are in the README's status table.

> ℹ️ The phone tests above were made on earlier builds of the same code. The exact files attached here have not each been installed on a phone yet.

> ⚠️ **MochiSU does not hide root.** Detector apps can still see it.

## 📦 What is in this release

| File | What it is |
| --- | --- |
| `MochiSU_<version>_*-release.apk` | the app |
| `…-spoofed-…apk` | the same app with a random package name |
| `*_kernelsu.ko` | loadable kernel module, one per Android kernel (KMI) |
| `*_susfs_guard_lkm.ko` | the SuSFS guard module, loaded from the app's Settings |
| `ksud-*` | the command-line tool, for developers (it is already inside the APK) |
| `SHA256SUMS.txt` | checksums |

## 📥 Install

1. **Install the app.** Pick the `MochiSU_<version>_*-release.apk` file below. (The `…-spoofed-…` one is the same app with a random package name, for apps that look for root managers by package. Most people do not need it.)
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

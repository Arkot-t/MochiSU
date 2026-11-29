# 🦊 MochiSU Kitsune <version> · SuSFS edition

**Testing only, at your own risk.** Pre-release.

> ⚠️ **Kitsune has not been tried on any phone.** It is the same app as Mochi, plus a SuSFS status card on the home screen and the SuSFS guard module loaded from Settings. Everything proven for Mochi and Hoshi (see their releases) was proven **without** the SuSFS part.
>
> Install it only on a phone you can recover (keep a copy of your `boot`). If you try it, please report what happened.

## ✅ What is known

| | |
| --- | --- |
| Same code and signing key as Mochi and Hoshi | Mochi was tested on a Poco F1 and Hoshi on a Galaxy A06 and A56, see their releases |
| Kitsune on a phone | **Not tested** |
| SuSFS guard module | **Not tested** on any phone |

> ⚠️ **MochiSU does not hide root.**

## 📦 What is in this release

| File | What it is |
| --- | --- |
| `MochiSU_Kitsune_<version>_*-release.apk` | the app |
| `…-spoofed-…apk` | the same app with a random package name |
| `*_kernelsu.ko` | loadable kernel module, one per Android kernel (KMI) |
| `*_susfs_guard_lkm.ko` | the SuSFS guard module, loaded from the app's Settings |
| `ksud-*` | the command-line tool, for developers (it is already inside the APK) |
| `SHA256SUMS.txt` | checksums |

## 📥 Install

1. **Install the app.** Pick the `MochiSU_Kitsune_<version>_*-release.apk` file below. (The `…-spoofed-…` one is the same app with a random package name, for apps that look for root managers by package. Most people do not need it.)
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

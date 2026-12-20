> **Branch `hoshi` - MochiSU Hoshi, the Samsung edition.** Same code as `main`; builds the Hoshi app by default and carries Samsung experiments before they are proven. See `docs/BRANCHES.md`.

<div align="center">

**English** · [Español](README.es.md) · [日本語](README.ja.md)

<img src="docs/images/banner.png" alt="MochiSU: kernel-based root for Android. Mochi, Hoshi and Kitsune, the mascots." width="100%">

### 🍡 Kernel-based root for Android, with a friendly face 🍡

[![License](https://img.shields.io/badge/License-GPL%20v3-8ecae6?style=for-the-badge)](LICENSE)
[![Status](https://img.shields.io/badge/Status-verified%20on%203%20phones-b5ead7?style=for-the-badge)](#-status-what-is-and-is-not-verified)

</div>

---

## 🐾 Meet the family

<table>
<tr>
<td align="center" width="33%">
<img src="docs/images/mochi.png" alt="Mochi, a cream-white cat with a sakura clip" width="180"><br>
<b>Mochi</b><br>
<sub>MochiSU, for <b>any phone</b>.<br>She is happy when root works and asleep when it is not installed yet.</sub>
</td>
<td align="center" width="33%">
<img src="docs/images/hoshi.png" alt="Hoshi, a lavender cat with a star collar" width="180"><br>
<b>Hoshi</b> (星, "star")<br>
<sub>MochiSU Hoshi, for <b>Samsung phones</b>.<br>Mochi's lavender sister: same code, plus the Samsung layer.</sub>
</td>
<td align="center" width="33%">
<img src="docs/images/kitsune.png" alt="Kitsune, a fox with a ninja headband" width="180"><br>
<b>Kitsune</b><br>
<sub>MochiSU Kitsune, the <b>SuSFS edition</b>.<br>Adds a SuSFS status card to the home screen.</sub>
</td>
</tr>
</table>

<p align="center"><sub>The sheet with every state (<a href="docs/images/mascots.png">docs/images/mascots.png</a>) is <b>concept art</b>. The app draws all three itself and today shows four moods: happy, sleepy, worried and in love. The "root granted" sparkle and the "confused" face exist only in the sheet.</sub></p>

## 🧭 Which app do I need?

| | **MochiSU** | **MochiSU Hoshi** | **MochiSU Kitsune** |
|---|---|---|---|
| For | any Android phone | Samsung phones | any phone, when you want SuSFS front and centre |
| Mascot | Mochi | Hoshi | Kitsune |
| App id | `app.mochisu` | `app.mochisu.hoshi` | `app.mochisu.kitsune` |
| Workflow | [`build-mochisu.yml`](.github/workflows/build-mochisu.yml) | [`build-hoshi.yml`](.github/workflows/build-hoshi.yml) | [`build-kitsune.yml`](.github/workflows/build-kitsune.yml) |
| Branch | `main` | `hoshi` | `susfs` |

All three apps come from the **same code** and are signed with the **same key**, so a MochiSU kernel recognises any of them. Hoshi adds the
Samsung compiler profile, the Samsung compatibility layer (KDP / RKP / DEFEX, credit: Ben2557) and its own look. Kitsune adds a SuSFS status
card to the home screen (SuSFS itself is loaded as the guard module from Settings, in every edition) and its own look. Keeping the editions
apart means a problem that shows up only on a Samsung can be told from one that shows up everywhere.
Details: [docs/BRANCHES.md](docs/BRANCHES.md).

## 🖼️ How it looks

> **These are mockups, not screenshots.** They re-draw the app's real layout with its real palette colours, its real font (Nunito) and its real Spanish strings, over made-up data (fake root apps, fake modules). They were not captured from a phone or an emulator. Containers are approximated from the palette.

| | |
|---|---|
| **MochiSU** | [home in four states](docs/images/mockups/mochi_inicio.png) · [superuser, modules, settings](docs/images/mockups/mochi_pantallas.png) |
| **MochiSU Hoshi** | [home in four states](docs/images/mockups/hoshi_inicio.png) · [superuser, modules, settings](docs/images/mockups/hoshi_pantallas.png) |
| **MochiSU Kitsune** | [home in four states](docs/images/mockups/kitsune_inicio.png) · [superuser, modules, settings, SuSFS](docs/images/mockups/kitsune_pantallas.png) |

<p align="center"><img src="docs/images/mockups/mochi_inicio.png" alt="Mockup of MochiSU: working, not installed, kernel not responding and warning" width="100%"></p>

## ✨ What you get

- 🔏 **Only your manager gets root.** The kernel trusts **one** signing key, pinned at build time. The stock KernelSU Next manager, or anyone else's build, cannot take over root. The home screen shows whether the app carries that key.
- 🩺 **A diagnostics report that says what is wrong.** One tap gives a verdict (is the kernel link working, was the kernel found, is this app recognised) plus device, kernel, bootloader and signature data, so a report from a user can be understood without guessing.
- 🎨 **Make it yours.** Five palettes (**Sakura**, **Yoru**, **Sora**, **Matcha**, **Monet**), light / dark / system / AMOLED, the rounded Nunito font and falling petals. Hoshi starts on the night palette.
- 🧩 **Everything from KernelSU Next.** Modules and metamodules, per-app root profiles, WebUI, SUSFS loading, su log, backup and restore.
- 📊 **Counters that roll and a modules donut** on the home screen (adapted from FinaSU, see [NOTICE.md](NOTICE.md)).
- 🌍 **English, Español and 日本語** on every screen, plus the languages inherited from KernelSU Next.

## 📥 Install

1. **Install the app.** Download `MochiSU_*-release.apk` (any phone) or `MochiSU_Hoshi_*-release.apk` (Samsung) from the [Releases page](https://github.com/Arkot-t/MochiSU/releases). Not the `spoofed` one, unless you know you need a random package name.
2. **Find your kernel version** in *Settings → About phone → Software information → Kernel version* (for example `5.15.x-android14` means KMI `android14-5.15`).
3. **Install the kernel part.** Pick the row that matches your phone:

| Your phone | What to flash | How |
| --- | --- | --- |
| **GKI 5.10+** (most phones on Android 12+) | the LKM for your KMI | In the app tap install, patch your `boot.img` (`init_boot.img` on Android 13+) and flash it. Unlocked bootloader required. |
| **Samsung with a stock GKI kernel** (A / S series) | usually a **full kernel**, see the note below | Run [`build-hoshi.yml`](.github/workflows/build-hoshi.yml) with your kernel source, then repack your own `boot.img` and flash the `.tar` with Odin (AP). A Samsung LKM exists but is **experimental**. |
| **Samsung Exynos with a GKI kernel** (seen on the Galaxy A14 5G, **preliminary**) | the LKM, patched into **both** `init_boot.img` **and** `vendor_boot.img` | Install the **Hoshi** app. In *Install → Select a file* patch `init_boot.img`, then patch `vendor_boot.img` (the app patches one image per run) and flash **both** patched images, which is what worked on that phone. Never flash a patched `vendor_boot` **without** the patched `init_boot`. See the Exynos note below. |
| **Non-GKI / older** (4.4–5.4: Poco F1, OnePlus 6/8, LineageOS kernels) | a full kernel with the **legacy driver** | Run [`build-mochisu.yml`](.github/workflows/build-mochisu.yml) with your kernel repo, branch and defconfig. It builds the kernel, checks that the root hooks are really inside it and gives you an AnyKernel3 zip for TWRP / OrangeFox, which backs up your boot partition first. |
| **Samsung, older vendor kernel** (4.14 / 4.19: S9, S10, S20, many A series) | a full kernel with Samsung's protections switched off | Run [`build-hoshi.yml`](.github/workflows/build-hoshi.yml), then repack your own `boot.img` with `scripts/kernel-build/repack_boot.py`. |

Reboot and open the app: it should say **Working**, and show **Manager signature: MochiSU release key ✓**. Full guide: **[docs/KERNEL_BUILD.md](docs/KERNEL_BUILD.md)**.

> 💾 **Keep a copy of your stock `boot` / `init_boot` image** and know how to restore it (Odin download mode, fastboot or recovery) *before* flashing anything. A wrong kernel can boot-loop the phone, and a wrong flash can force a data wipe.
>
> 📱 **About Samsung and loadable modules.** Samsung's protections (RKP / RDP) can stop a module from loading on a stock GKI kernel. On a Galaxy A06 (`android15-6.6.56`) loading a generic module ended in a boot loop, and a user with the same model and kernel reports the same in [KernelSU issue #3500](https://github.com/tiann/KernelSU/issues/3500), where the maintainer says the only option is to compile the kernel source with KernelSU integrated. That is what MochiSU Hoshi did: its full kernel **boots and gives root on the A06** (see the status table), and its Samsung-variant module also works when loaded into RAM on a Galaxy A56. Samsung is not a lost cause: it just asks for extra work, which is what the Hoshi edition is for.
>
> 🔧 **Exynos: what worked on the Galaxy A14 5G (Exynos 1330).** The maintainer got root there only after patching **both** `init_boot.img` and `vendor_boot.img` with the app and flashing both; with only one of the two the phone booted without root. That is **one phone** and the maintainer's own conclusion, not a controlled test. The stock images of that firmware (`A146MUBU8DYF4`) were opened afterwards: `/init` is only in `init_boot` (the `vendor_boot` ramdisks hold firmware files and the vendor modules), so `init_boot` is the image that has to be patched, and a patched `vendor_boot` on its own cannot give root (it changes nothing, or it can leave the phone with no init to start and boot-loop). Why a second image was also needed is **not explained** by that layout; a test with only `init_boot` patched is pending ([details](docs/KERNEL_BUILD.md#samsung-exynos-what-worked-on-one-phone-and-what-its-stock-images-show)). Until then: patch `init_boot`, flash a patched `vendor_boot` only **together with it**, and keep your stock copy of **both** images so you can put each one back.

## 🧪 Status: what is and is not verified

Tested by the maintainer, one device of each kind. "Verified" means it was seen working on that phone, not that it was tested at scale. The v0.2.0 apps of all three editions were later installed on the maintainer's phones and worked.

| Phone | What was tested | Result |
| --- | --- | --- |
| **Galaxy A06 4G** (`SM-A065M`, firmware `A065MUBUBCZD2`, `android15-6.6.56`) | A **full kernel** built in GitHub Actions from the kernel source Samsung publishes for that model, with the public AOSP toolchain (no proprietary Samsung toolchain package), repacked into the stock `boot.img` and flashed with Odin | Boots first time, no boot loop, no AVB/vbmeta errors. MochiSU Hoshi shows **Working** with `MochiSU release key ✓`, real root (`uid=0`), modules load and run, Wi-Fi, camera and the rest of the hardware behave normally with the stock vendor modules. Persistent: it is a flashed kernel. |
| **Poco F1** (LineageOS 22.2, kernel 4.9) | A **full kernel** with the **legacy driver**, built in GitHub Actions and flashed with a custom recovery | Boots, MochiSU shows **Working** (`BUILT-IN (LEGACY)`), `adb shell su` gives `uid=0` in context `u:r:ksu:s0`. |
| **Galaxy A56** (`android15-6.6`) | The **Samsung-variant loadable module** (Hoshi) loaded into RAM, nothing written to the boot partition | Works and modules run; it is temporary and goes away on reboot. The generic (non-Samsung) module **rebooted this phone**, so on Samsung use the Hoshi build. |
| **Galaxy A14 5G** (`SM-A146M`, Exynos 1330, Android 15 / One UI 7.0, firmware `A146MUBU8DYF4`, binary 8): **preliminary** | The **loadable module** (LKM, GKI 2) patched into the boot image with the app's own patcher (**MochiSU Hoshi 0.2.1**, `35010-6`) and flashed the normal way, so it is written to the phone and not loaded into RAM | **MochiSU (Mochi)** 0.2.1: boot loop. **Hoshi**, first attempt: boots, no root. **Hoshi**, second attempt: boots and the app shows **Working** ("root is ready") with *LKM (GKI2)*, interception *Tracepoint* and *official MochiSU key ✓*; the counters read 0 superusers and 0 modules. The maintainer's finding on this phone is that root needs **both** `init_boot` and `vendor_boot` patched with the app and flashed, and that with only one of them the phone boots without root; no controlled test (the same build, one image against two) is recorded here, so whether that is what separated the two Hoshi attempts is **not confirmed**. The kernel is `5.15.153-android13-3-31192385` (KMI `android13-5.15`), read from the vendor modules inside the stock `vendor_boot`, not from the phone itself; for that KMI both apps bundle the **same** generic module, so the Mochi / Hoshi difference on this phone is not in the module. Root for an app (`uid=0`), modules and stability are **not checked yet**; they are planned on the maintainer's own device. |

| Not verified yet |
| --- |
| What SuSFS does on a given phone (**MochiSU Kitsune**). The app was installed and ran, but SuSFS behaviour depends on the kernel and was not verified. |
| Any other phone or ROM. Samsung models other than the ones above, other vendors, other kernel versions. |
| Whether patching **both** `init_boot` and `vendor_boot` is really needed on the Galaxy A14 5G (the stock images show `/init` only in `init_boot`, so `init_boot` alone should be enough; that test is pending), and whether other Exynos phones behave the same. |
| Stability over days and weeks, battery and performance impact. |
| What the Samsung layer (KDP / RKP / DEFEX) really changes on each phone. It is compiled in and the phones boot, but its effect was not measured. |
| Hiding root from other apps. **MochiSU does not hide root**, and detector apps still see it. |
| The Windows build scripts in the `server-build` branch (hand-reviewed, never run on Windows). |
| How the interface looks on your screen: the pictures above are mockups, not screenshots. |

## 💖 Credits

MochiSU stands on the shoulders of these projects and the people behind them. Exactly what was taken, and what was changed, is in **[NOTICE.md](NOTICE.md)**.

| | Project | What MochiSU owes them |
| :---: | --- | --- |
| 🧠 | **[KernelSU Next](https://github.com/KernelSU-Next/KernelSU-Next)** by [rifsxd](https://github.com/rifsxd), [fatalcoder524](https://github.com/fatalcoder524), [pershoot](https://github.com/pershoot), [maxsteeel](https://github.com/maxsteeel) and [all contributors](https://github.com/KernelSU-Next/KernelSU-Next/graphs/contributors) | The whole base: kernel driver, `ksud`, the module system and the manager. |
| 🌸 | **[BakaSU](https://github.com/Baka-SU/BakaSU)** by the [Baka-SU](https://github.com/Baka-SU) team | The original idea of an anime-styled fork (and the name of earlier versions of this project). |
| 📱 | **[Ben2557 / android_kernel_samsung_sm8550_dm2q](https://github.com/Ben2557/android_kernel_samsung_sm8550_dm2q)** | The Samsung KDP / RKP / DEFEX compatibility layer. The files carry no author line, so the author is unknown to us; if it is you, tell us and we will credit you. |
| 🎛️ | **[FinaSU](https://github.com/LyraVoid/FinaSU)** by LyraVoid | The rolling counters and the modules donut on the home screen. |
| 🔎 | **SukiSU Nova**, **diabl0w/KernelSU** | Read as references (hiding, Samsung runtime compatibility); no code taken. |
| 🧱 | **[KernelSU](https://github.com/tiann/KernelSU)** by [tiann](https://github.com/tiann) | Where it all began. |

Motion in the app follows Emil Kowalski's [design-engineering skills](https://github.com/emilkowalski/skills) (ease-out curves, motion only with a purpose).

---

<details>
<summary><b>🛠️ For maintainers: signing, building, the workflows</b></summary>

### Before you trigger anything
Every workflow here is **manual** (`workflow_dispatch`) on purpose, and Actions may be limited to one run at a time. Read [docs/CI_MANUAL.md](docs/CI_MANUAL.md).

### Signing
1. `kernel/Kbuild` pins the certificate size and SHA-256 (`KSU_NEXT_MANAGER_SIZE` / `KSU_NEXT_MANAGER_HASH`).
2. The kernel checks the v2 signature of every candidate APK and gives the manager role only to a match.
3. The app reads the same hash at build time and shows it on the home screen.

The release key's certificate is **1278 bytes** (RSA-4096). Upstream KernelSU variants cap the certificate at 1024 bytes in the kernel, so MochiSU raised the cap to 8192 and a build-time guard (`scripts/kernel-build/check_signature_limits.py`) fails if the pinned certificate ever outgrows it.

Secrets for the release workflow, in **Settings → Secrets and variables → Actions**:

| Secret | Value |
| --- | --- |
| `KEYSTORE` | the `.jks` file, base64 |
| `KEYSTORE_PASSWORD` | keystore password |
| `KEY_ALIAS` | key alias |
| `KEY_PASSWORD` | key password |

**Never commit the `.jks` or its passwords, not even to a private repository, and keep a backup: losing the key means the app can never be updated again.**

```sh
scripts/mochisu-keygen.sh new my-key.jks <alias>     # create a key and update kernel/Kbuild
scripts/mochisu-keygen.sh show my-key.jks <alias>    # print size and hash of an existing key
scripts/mochisu-keygen.sh apply my-key.jks <alias>   # write an existing key into kernel/Kbuild
```

### Build the apps locally
```sh
cd manager
./gradlew assembleMochiRelease assembleHoshiRelease \
  -PKEYSTORE_FILE=/path/key.jks -PKEYSTORE_PASSWORD=... -PKEY_ALIAS=... -PKEY_PASSWORD=...
```
The version number lives in the `VERSION` file at the repository root; the app, `ksud` and the kernel driver all report it, and the release workflow checks that the tag matches it. The app links to `https://github.com/Arkot-t/MochiSU` as its source and its in-app updater reads this repository's releases. For a fork pass `-PMOCHISU_REPO=owner/repo`; `-PBAKASU_UPDATE_REPO=` (empty) turns the updater off.

### Mascots
The art is generated by [`tools/make_mascots.py`](tools/make_mascots.py) (`python3 tools/make_mascots.py banner banner.svg`, `... single mochi mochi.svg`). The in-app versions are Compose Canvas code in `BakaMascot.kt` and vector drawables in `manager/app/src/hoshi/res/drawable`.

</details>

## 📜 License

- Kernel: **GPL-2.0** ([kernel/LICENSE](kernel/LICENSE)). Manager and userspace: **GPL-3.0** ([LICENSE](LICENSE)).
- [Nunito](https://github.com/googlefonts/nunito) font: SIL Open Font License 1.1 ([docs/licenses/Nunito-OFL.txt](docs/licenses/Nunito-OFL.txt)).
- Mochi, Hoshi, Kitsune, the icons, the banner and the palettes are original artwork of this project.

<p align="center"><sub>Made with 💗 and a lot of nya~ · ฅ^•ﻌ•^ฅ</sub></p>

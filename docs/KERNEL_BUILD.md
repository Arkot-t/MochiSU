<p align="center"><img src="images/banner.png" alt="MochiSU" width="100%"></p>

# Building a kernel with MochiSU

MochiSU needs its driver inside your phone's kernel. There are three ways to get it
there; which one applies depends on the kernel, not on the brand.

Two apps use the same kernels: **MochiSU** (Mochi, any phone) and **MochiSU Hoshi** (Hoshi, the Samsung
edition). For a full kernel there is one *app + kernel in one run* workflow per edition:
[`build-mochisu.yml`](../.github/workflows/build-mochisu.yml) (profile `nongki`) and
[`build-hoshi.yml`](../.github/workflows/build-hoshi.yml) (profile `samsung`). The older single-purpose
workflows named in the table below still exist.

| Your phone's kernel | What to use | Workflow |
|---|---|---|
| GKI, 5.10+ (Pixel 6+, most 2022+ phones, Galaxy S23/A55/A56 and similar) | LKM: a loadable module patched into `init_boot`/`boot` through the app. Keeps the stock kernel. | `Build LKM` (Samsung: `Build Samsung LKM`) |
| Not GKI: 4.4 – 4.19 (and 5.4 vendor kernels): Poco F1, OnePlus 6/8, Pixel 3/4, LineageOS and other custom ROM kernels | Full kernel with the **legacy driver** built in | `Build kernel (non-GKI / 4.x)` |
| Samsung with an older vendor kernel (4.14 / 4.19: S9, S10, S20, many A-series) | Full kernel with the legacy driver, Samsung protections switched off | `Build kernel (Samsung)` |
| Samsung **Exynos** with a GKI kernel (Galaxy A14 5G, **preliminary**, one phone) | The LKM bundled in the MochiSU **Hoshi** app, patched into **both** `init_boot.img` and `vendor_boot.img`; see [the Exynos section](#samsung-exynos-patch-both-init_boot-and-vendor_boot) | none: the module comes inside the app |

Check your kernel in *Settings → About phone → Software information → Kernel version*.
`5.10.x-android12` and newer means GKI, so use the LKM workflows.

> **Honest limits.** All of this compiles and is checked automatically, but none of it has been
> run on a physical phone by the people who wrote it. A kernel that compiles can still fail to
> boot on a particular device. Always keep your stock `boot.img`/`init_boot.img` and know how to
> flash it back. The tooling is built so that the common failure causes are caught at build time
> (see [What is checked](#what-is-checked)), which lowers the risk. It cannot remove it.

## Correction for earlier Samsung LKM builds

`.ko` files produced by the first version of the *Build Samsung LKM* workflow did not set
`CONFIG_KSU_SAMSUNG_NO_PATCH_TEXT`. On Samsung phones whose hypervisor (RKP, EL2) rejects live
writes to kernel text this can panic the phone as soon as the module loads. The workflow now
turns it on by default. Do not flash modules built before that change.

## The non-GKI workflow

1. Find your device's kernel source. For LineageOS devices it is
   `LineageOS/android_kernel_<vendor>_<soc>` (for example `LineageOS/android_kernel_xiaomi_sdm845`
   for the Poco F1); for stock-based kernels use your vendor's open-source release.
2. Find the defconfig and any fragments your ROM uses. The ROM's device tree or build script
   names them. On a Lineage tree look in `arch/arm64/configs/` (for Poco F1:
   `vendor/xiaomi/mi845_defconfig` plus `vendor/xiaomi/beryllium.config`).
3. *Actions → Build kernel (non-GKI / 4.x) → Run workflow* and fill in repository, branch,
   defconfig, fragments and the device codename (used for the flash-time device check).
4. Download the artifact: the AnyKernel3 zip, the raw image, `final.config`, `SHA256SUMS`.
5. Back up your boot partition, flash the zip from TWRP/OrangeFox. The installer also copies
   the current boot partition to `/sdcard/bakasu-boot-backup-*.img` before writing.
6. Install the MochiSU manager APK. It reports the kernel version on first start.

### Not sure which defconfig to use?

Point `detect.sh` at your kernel source. It prints the Linux version, which driver and hook mode
apply, whether it is a Samsung tree and of which era, and lists the defconfigs and fragments whose
name matches a word (your device codename):

```sh
scripts/kernel-build/detect.sh --kernel ~/android_kernel_xiaomi_sdm845 --match beryllium
scripts/kernel-build/detect.sh --kernel ~/android_kernel_xiaomi_sdm845 \
  --defconfig vendor/xiaomi/mi845_defconfig --fragment vendor/xiaomi/beryllium.config
```

The second form scans those files for Samsung protections and prints a ready-to-run `build.sh`
command. It is a text scan; `build.sh` still verifies the real resolved `.config`.

### Hook modes

The legacy driver needs to see a handful of kernel events (program execution, file access, the
reboot syscall, input). It can get them three ways:

* **syscall-table** (default on 4.17+): the driver replaces entries in the syscall table at boot.
  Nothing in your source is modified.
* **manual** (default below 4.17): small calls are inserted into six kernel source files. The
  build does this itself with `apply_hooks.py`. Each insertion is anchored to the surrounding
  code and the script applies all of them or none; it fails loudly when a function it needs is
  not found, and `verify_image.sh` then checks the compiled objects really call the hooks.
* **kprobes**: reported unreliable on 4.x. Only for experiments.

A kernel built with `CONFIG_KSU_MANUAL_HOOK` and no hooks boots normally and never grants root;
that is why the hook check is a hard failure.

## Editions: Mochi and Hoshi

MochiSU ships one app and one driver codebase in two editions:

* **Mochi**: the common edition, for every phone.
* **Hoshi**: the Samsung edition. The Samsung profile (`--profile samsung`, the *Build kernel (Samsung)* and
  *Build Samsung LKM* workflows) sets `CONFIG_KSU_EDITION_HOSHI=y`, which changes **no driver behaviour**: it only
  makes the driver report the edition (and which Samsung layers are on: KDP, RKP, DEFEX) through `GET_INFO`
  (private bits 16-19 of `flags`, see `uapi/supercall.h`).

The app reads those bits to name the edition on the home card and in the Diagnostics report. The icon and the name come from
which APK you installed (MochiSU or MochiSU Hoshi), not from the kernel. When the kernel does not answer at all, the app cannot read
any bit, so the failure card uses `Build.MANUFACTURER` to show the Samsung advice.
`configure.sh` requires the option when the Samsung profile is used, so a Samsung build that silently dropped it fails.

## The Samsung workflow

Samsung adds its own protections: UH, RKP, KDP, DEFEX, PROCA, FIVE, TIMA. They rely on
Samsung's hypervisor, and a modified kernel makes them panic or loop at the logo. For the legacy
driver the workflow therefore:

* finds every one of those options that is enabled in the resolved `.config` (the names differ
  per generation, so they are discovered, not hard-coded) and switches it off,
* re-reads the final `.config` and **fails the build** if any is still on (Kconfig silently drops
  options whose dependencies are unmet, so setting an option proves nothing until it is read back),
* the legacy driver also refuses to compile if it finds a Samsung protection enabled.

Kernels 5.10+ (GKI era: Galaxy S23, A55, A56, A06, …) have two ways in, and both have a catch:

* **A loadable module (`Build Samsung LKM`)** keeps the stock kernel, so the vendor modules keep matching. But Samsung's
  protections (RKP / RDP) can stop a module from loading at all. On a Galaxy A06 (`android15-6.6.56`) loading the module ended
  in a boot loop, and a user with the same model and kernel reports the same in
  [KernelSU issue #3500](https://github.com/tiann/KernelSU/issues/3500), where the maintainer answers that the only option is to
  compile the official kernel source with KernelSU integrated. Nobody confirmed a fix in that thread.
* **A full kernel (`build-hoshi.yml`)** avoids the module problem, but the vendor modules on those phones are built against
  Samsung's exact kernel. A kernel that differs in symbol CRCs or `vermagic` leaves them unloadable: no touchscreen, Wi-Fi or
  modem, or a loop at the logo. The workflow therefore **refuses** these kernels unless you tick *accept_gki_risk*, and the kernel
  must be built from Samsung's published source for your exact firmware, with the same configuration.

Whether a given Samsung's firmware blocks the module is something only a boot test answers: a kernel's `.config` does not show what
the hypervisor enforces. (The Galaxy A06 tree, for example, enables none of UH / RKP / KDP / DEFEX / PROCA / FIVE / TIMA in its
configuration.)

Samsung phones have no custom recovery in most cases. After the build, repack your own stock
boot image:

```sh
python3 scripts/kernel-build/repack_boot.py --boot stock_boot.img --kernel Image --out boot_new.img --tar boot_new.tar
```

You can also let the workflow do this: give it `stock_boot_url` (an https link to your own stock
`boot.img`, plus optionally its SHA-256) and the artifact contains `boot_new.img` and `boot_new.tar`
next to the raw kernel. Only the kernel is replaced.

Flash `boot_new.tar` in the **AP** slot with Odin (or `fastboot flash boot` where available).
The tool keeps the ramdisk and header, keeps Samsung's `SEANDROIDENFORCE` trailer, warns about an
AVB footer (an unlocked bootloader is required either way) and refuses an image that would be
larger than your stock one.

### Samsung Exynos: patch both `init_boot` and `vendor_boot`

**One phone, preliminary.** On the Galaxy A14 5G (`SM-A146M`, Exynos 1330) the maintainer reports that root only came up after the app's
patcher was run on **both** `init_boot.img` and `vendor_boot.img` and both patched images were flashed. With only one of the two the phone
booted and the app had no root. How that is done with the app:

1. Take the stock `init_boot.img` and `vendor_boot.img` of **your exact firmware** (from the AP package) and keep an untouched copy of both.
2. In the MochiSU Hoshi app open *Install → Select a file*, pick `init_boot.img` and patch it. Then do the same with `vendor_boot.img`.
   The patcher (`ksud boot-patch`) works on **one image per run** and detects the kind of image from its header, so there is no "both"
   option and nothing to choose.
3. Flash the two patched images the way you flash one (on a Samsung, Odin in the AP slot).
4. Reboot and open the app.

**Direct install cannot do this.** It picks `init_boot` when the phone has one (and the kernel is not `android12-*`), otherwise `boot`;
the app never asks for `vendor_boot` there. Only *Select a file* patches a `vendor_boot` image.

What is known and what is not:

* It is **one phone in one session**, and the report is the maintainer's conclusion, not a controlled test: no run of the same build with
  one image against two is recorded, and it was not recorded which attempt used which images. Treat it as a lead for other Exynos phones,
  not as a rule.
* **Why** is not known, and nobody looked: no stock `init_boot.img` / `vendor_boot.img` of this firmware was available when this was written.
  KernelSU's own installation guide patches only the image that holds the generic ramdisk (`init_boot` where the phone has one, otherwise
  `boot`) and never mentions `vendor_boot`. On the other side, KernelSU-Next issue #1767 (closed; its cause was not read) reports a Pixel 10
  on an Android 17 beta where patching `vendor_boot` loaded nothing while patching `init_boot` worked. So `vendor_boot` is not normally the
  place that matters, and the A14 5G result points at something in how this phone's images are laid out.
* A way to find out: look at the two stock images. Which ramdisk holds `/init`, which entry of `vendor_boot` the patcher edits (it
  takes the vendor ramdisk entry named `init_boot`, else the one with an empty name), and in which order the bootloader hands the ramdisks
  to the kernel. Not done.
* Not tested: any other Exynos phone, and a phone whose firmware has no `init_boot`.

## What is checked

`build.sh` runs the pieces below; any failure stops the build before an artifact exists.

| Step | What it catches |
|---|---|
| `check_uapi.py` | Driver and manager disagree on a command ID or struct (root shows as "not installed"). |
| `integrate.sh` | Pins the manager certificate (only this app may use root) and the driver version (no "kernel too old" card). |
| `apply_hooks.py` | Inserts manual hooks all-or-nothing, idempotently. |
| `configure.sh` + `check_config.py` | Required options dropped by Kconfig; Samsung protections still enabled; stale `auto.conf`; compat vDSO without a 32-bit toolchain. |
| `build.sh` | Builds `security/selinux` first (it generates headers the driver includes). |
| `verify_image.sh` | Image exists and is plausible; `CONFIG_KSU=y`; driver symbols present in `vmlinux`; every hooked object references its hook; pinned certificate hash embedded. |
| `package_anykernel.sh` | Flashable zip with device check and automatic boot backup. |
| `repack_boot.py` | Boot image round-trip tested on synthetic v0/v2/v3/v4 images. |

### What was tested for real

* Poco F1 (`LineageOS/android_kernel_xiaomi_sdm845`, branch `lineage-22.2`, 4.9.337, manual hooks): the complete pipeline
  ran, producing a 20 MiB `Image.gz-dtb` that passed every `verify_image.sh` check (246 driver symbols in `vmlinux`, all six
  hooked objects call their hooks, driver compiled with the MochiSU certificate).
* Galaxy S20 family (`LineageOS/android_kernel_samsung_sm8250`, 4.19, syscall-table hooks): integration, configuration, driver
  compiled with `--profile samsung`, edition option kept in the final `.config`.
* OnePlus 8 (`LineageOS/android_kernel_oneplus_sm8250`, 4.19): the manual hooks apply cleanly.
* Galaxy S23 tree (5.15, GKI era, current driver): the Samsung profile turns the protections off and the driver compiles with the
  pinned signature; **also with the protections kept** and the compatibility layer on (KDP, RKP, DEFEX, no-patch-text). That second
  path found two compile problems (a type that 5.15 names differently, and a guard that refused to build) and both are fixed.
* Galaxy A06 tree (6.6.56, Kleaf): the driver compiles with the Samsung profile, and **the whole kernel was built in GitHub Actions** (Bazel/Kleaf, in two runs of about an hour because a runner has 2 cores; the workflow is not part of this repository, since it needs the vendor kernel tree). The toolchain
  folders (`prebuilts/`, `external/`) came from the public AOSP manifest `common-android15-6.6`, including the `clang r510928` the tree asks for. The result
  (`Image.gz` 14.5 MB, `Image` 41.4 MB, 927 modules) contains the pinned MochiSU certificate and the KernelSU strings, and reports
  `6.6.56-android15-8-gd24943e43e9c-<suffix>`. (The kernel name suffix is `-Hoshi` from the next build on; images built before that carry another suffix.) **It was then booted on the phone, see "Tested on a phone" below.** It was not compared byte for byte with Samsung's own build of firmware `A065MUBUBCZD2`.
* `repack_boot.py`: synthetic boot images (header v0, v2, v3, v4).
* The manager signature check runs in user space, from the drivers' own code, on APKs signed with 4096 and 2048-bit keys.

### Tested on a phone (four devices, one session each, the fourth only preliminary: take it as first data points, not a guarantee)

Results below are what the maintainer reported seeing on their own phones.

* **Galaxy A56**, bootloader unlocked, stock kernel (`android15-6.6`) with the protections neutralised (the owner's description), module
  loaded **in RAM** by an external loader that takes the loadable module out of the app's `libksud.so`. By design nothing is written to
  the boot partitions, so a full reboot removes the module.
  * The **generic** `android15-6.6` module from the first CI build rebooted the phone when it was loaded. The Samsung-variant module
    from the second build did not. A comment in `build-lkm-samsung.yml` (taken from another project's device notes, not re-checked)
    describes the same kind of panic on an A56. A plausible cause is the module patching kernel text live, but a single test does not
    prove it.
  * With the **Samsung variant** (CI run 46068759051, commit `1477fd698`: `CONFIG_KSU_EDITION_HOSHI`, `KDP`, `RKP`, `DEFEX`,
    `NO_PATCH_TEXT`) the app showed *Working*, *Official MochiSU key ✓*, *Hoshi edition (Samsung): KDP, RKP, DEFEX*, interception
    method *Tracepoint*, "jailbreak mode" (loaded late) and "custom LKM" (not the bundled one). That confirms the chain pinned certificate
    (1278-byte certificate, heap buffer) -> manager recognised -> edition bits read by the app.
  * After a **soft reboot** the installed modules came up (Magic Mount-rs, NeoZygisk, LSPosed: LSPosed's "loaded" notification appeared).
    Whether the loader had to be run again after the soft reboot was not recorded.
* The root shell itself (`su -c id` from a terminal app) and the Samsung layers actually doing anything were **not** checked.

**Poco F1 (beryllium)**, LineageOS 22.2, full kernel with the legacy driver built in (CI run 46073056506, commit `9f226aca4`:
`LineageOS/android_kernel_xiaomi_sdm845` `lineage-22.2`, 4.9, manual hooks), flashed with the AnyKernel3 zip from recovery.
* The phone booted to the system (LineageOS boot animation, then the setup screen) on the first try, after wiping `/data`.
* The app (MochiSU, version 35014) showed *Working*, *Built-in (legacy)*, *Official MochiSU key ✓* and interception method *Manual*.
  The 1278-byte certificate is accepted by the legacy driver.
* `adb shell` then `su` then `id` returned `uid=0(root) gid=0(root) groups=0(root) context=u:r:ksu:s0`: a real root shell in the
  KernelSU SELinux domain.
* Not checked: how long it stays stable, installing modules, granting root to other apps, and the in-app *Superusers* counter after
  the first grant.

**Galaxy A06 4G (`SM-A065M`, firmware `A065MUBUBCZD2`)**, full kernel built with Kleaf from the vendor tree, the stock
`boot.img` repacked with `scripts/kernel-build/repack_boot.py` (header v4, gzip kernel, Samsung marker and AVB footer kept) and flashed with Odin
(AP slot). Bootloader unlocked.
* Booted on the first try: no boot loop, no AVB/vbmeta error, no Odin warning.
* MochiSU Hoshi showed *Working* and *MochiSU release key ✓*, and gave real root (`uid=0`).
* Modules loaded and worked without errors or reboots. Wi-Fi, camera and the rest of the hardware worked with the stock vendor modules, so the
  custom local version suffix and the changed build stamp did not stop them loading (the module loader compares symbol CRCs with `CONFIG_MODVERSIONS`, not the release string). The `-Hoshi` suffix itself has not been booted yet.
* Because it is a flashed kernel, the root persists across reboots.
* Not checked: how long it stays stable, battery and performance, SELinux denials in the log, whether the Samsung layers (KDP / RKP / DEFEX) do anything.

**Galaxy A14 5G (`SM-A146M`, Exynos 1330 / S5E8535, Android 15 / One UI 7.0, firmware `A146MUBU8DYF4`, binary 8)**, the loadable module patched
into the boot image with the app's own patcher and flashed the normal way (written to the phone, not loaded into RAM).
**Preliminary: one phone, three attempts; only the boot and the manager's own report were looked at.**
* **MochiSU (Mochi, generic) 0.2.1**: boot loop.
* **MochiSU Hoshi 0.2.1, first attempt**: booted, no root.
* **MochiSU Hoshi 0.2.1, second attempt**: booted, and the Home screen showed *Working* ("root is ready"), version `0.2.1 (35010-6)`,
  implementation *LKM (GKI2)*, interception method *Tracepoint*, manager signature *Official MochiSU key ✓*, meta-module not installed,
  0 superusers and 0 modules (a screenshot of that screen was provided).
* The maintainer's finding on this phone: root needs **both** `init_boot` and `vendor_boot` patched with the app and flashed; with only
  one of them it boots without root (see [Samsung Exynos](#samsung-exynos-patch-both-init_boot-and-vendor_boot)). It is the maintainer's
  conclusion, not a recorded before/after test, so it is **not confirmed** that this is what separated the two Hoshi attempts.
* Not recorded: the phone's kernel version string (so the KMI, and which bundled module the patcher chose, are not known), which images
  each attempt used, and whether the Diagnostics showed the Samsung-layer line.
* Not checked: a root shell (`su -c id`), granting root to an app, installing modules, whether it survives reboots over time, stability,
  battery. These are planned on the maintainer's own device.
* An observation, not a conclusion: on the Galaxy A56 the generic module also failed (it rebooted the phone) where the Samsung variant
  worked, and here the generic Mochi build is again the one that looped. If this phone's kernel is not `android15-6.6` (not recorded), the
  Hoshi app bundles the same generic module as Mochi for it (only `android15-6.6` has a Samsung variant), and then the difference between
  the two editions is not explained by the module. It needs the kernel version and a repeat on the same phone to say more.

Not tested: any other device, Kitsune (the SuSFS edition) on any phone, and a clean (non-soft) boot of the A56 with a loader that persists nothing.

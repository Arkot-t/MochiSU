# MochiSU Hoshi on the Galaxy A06 (SM-A065M): what was done and what was checked

Kernel: Samsung's A065 open-source release (Linux 6.6.56, MediaTek MT6768, Bazel/Kleaf) with the MochiSU driver in `kernel-6.6/drivers/kernelsu`
(`CONFIG_KSU=y`, `CONFIG_KSU_EDITION_HOSHI=y` in `mt6768_overlay.config`). Kernel name suffix: `-Hoshi`.
Driver version: tag `v0.2.1`, number `35010` (taken from the MochiSU `hoshi` branch at the commit the `v0.2.1-hoshi` release was built from).

## Checked

- **The whole kernel builds in GitHub Actions** (two to three parts because a runner has 2 cores): Image.gz, Image and 927 modules.
  The toolchain comes from the public AOSP manifest `common-android15-6.6`.
- **Inside the built image** (read by the build workflow): the pinned MochiSU certificate hash, the `KernelSU` strings, the tag `v0.2.1`,
  and the kernel release string ending in `-Hoshi`.
- **An earlier build of this branch booted** on a Galaxy A06 4G (`SM-A065M`, firmware `A065MUBUBCZD2`), flashed with Odin inside the stock `boot.img`:
  first boot, no boot loop, no AVB/vbmeta error. MochiSU Hoshi showed *Working*, root worked (`uid=0`), modules loaded, and Wi-Fi, camera
  and the rest of the hardware worked with the stock vendor modules. Reported by the phone's owner.

## NOT checked

- **The latest build (driver 0.2.1 / 35010, `-Hoshi` name) on a phone.** The owner had not reported it when this was written. Edit this line after you test it.
- Long-term stability, battery, performance, SELinux denials in the log.
- Whether the Samsung layers (KDP / RKP / DEFEX) change anything on this phone (the resolved config enables none of UH / RKP / KDP / DEFEX / PROCA / FIVE / TIMA,
  but that says nothing about what the firmware or hypervisor enforces).
- Other A06 variants or firmware versions. Tested model/firmware: `SM-A065M`, `A065MUBUBCZD2` only.
- Byte-for-byte equality with Samsung's own build.

## What differs from Samsung's tree

- `kernel-6.6/drivers/kernelsu/`: the MochiSU driver (replaces the older KernelSU Next based copy). Only a manager signed with the MochiSU release key is accepted.
- `kernel/kernel_device_modules-6.6/kernel/configs/mt6768_overlay.config`: `CONFIG_KSU=y`, `CONFIG_KSU_EDITION_HOSHI=y`, `CONFIG_KPROBES=y`, `CONFIG_LOCALVERSION="-Hoshi"`.
- The driver's `Kbuild` has the version written in plainly (`KSU_VERSION=35010`, tag `v0.2.1`) because Bazel's sandbox cannot see git. The CI step that writes it is described in the `main` branch docs.
- **Removed from this public copy:** `kernel/kernel_device_modules-6.6/certs/mtk_signing_key.pem` (a module-signing key; create your own to build).

## Install (Odin, your own phone, your own risk)

1. Unlocked bootloader, a full backup, and Samsung's stock firmware (BL/AP/CP/CSC) downloaded for your exact model.
2. Take **your own stock `boot.img`** of the same firmware, put the new `Image.gz` in it with `repack_boot.py` (branch `main`, `scripts/kernel-build/`), which keeps Samsung's header, marker and AVB footer.
3. Flash the resulting `boot.tar` in the **AP** slot of Odin. Install the MochiSU Hoshi app (same release key as the kernel pins).

## Go back

Flash the original stock `boot.img` (as a tar in the AP slot), or the full stock firmware. Keep the original file before you start.

## Credits

Samsung Electronics, MediaTek, Google / AOSP, tiann / KernelSU, KernelSU Next contributors, Ben2557 (Samsung compatibility layer), the MochiSU project (Arkot-t), and Claude (AI assistant by Anthropic) for help with code and docs.
See [`ORIGINAL_DEV_NOTICE.md`](ORIGINAL_DEV_NOTICE.md) for the starting tree.

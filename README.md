# MochiSU Hoshi kernel for the Galaxy A06 (SM-A065M)

A **Linux 6.6.56** kernel for the **Samsung Galaxy A06 4G (SM-A065M, MediaTek MT6768)** with the **MochiSU** root driver built in (`CONFIG_KSU=y`).
It is Samsung's own open-source kernel release for the A065 plus the MochiSU driver. Nothing else in the kernel was changed on purpose.

> **Status:** an earlier build of this branch was flashed with Odin on a real A06 (firmware `A065MUBUBCZD2`) and booted first time; MochiSU Hoshi
> showed *Working* and gave root. The **latest build** (driver `0.2.1`, number `35010`) is built and checked inside the image, but **was not yet reported on a phone when this
> was written**: see [`MOCHISU_A06.md`](MOCHISU_A06.md) for exactly what was and was not checked. Use at your own risk and keep your stock firmware at hand.

## Why a full kernel and not a module

On this phone Samsung's RKP / RDP refuse loadable root modules on the stock GKI kernel (a module attempt ended in a boot loop for the owner, and the
same is reported in tiann/KernelSU issue #3500). The route that works is to build the kernel from Samsung's source with the driver compiled in: this branch.

## What you get

- Root from a driver **built into the kernel**: no module to load, nothing to re-patch after every boot.
- Only the **MochiSU / MochiSU Hoshi manager signed with the project key** is accepted (certificate SHA-256 `89ddfd2882cd972f4dcc0e2296b0fa5116c0897ce2214d33de58df8299e42f07`
  is pinned in `kernel-6.6/drivers/kernelsu/Kbuild`), so a random app cannot claim to be the manager.
- Samsung layer in the driver (KDP / RKP / DEFEX compatibility) that does not fail on a kernel that lacks them.
- The kernel reports the **same version as the app** (`v0.2.1`, number `35010`), so the manager shows a matching *Working* line.
- Kernel name suffix `-Hoshi`. The stock vendor modules still load (CRC-checked), so Wi-Fi, camera and the rest keep working.
- Source for everything, built in public CI-style steps you can repeat (below).

Not in this kernel: SUSFS (that is the *Kitsune* edition, a different build).

## Where things are

| Path | What |
| --- | --- |
| `kernel-6.6/` | Samsung's A065 kernel source (Linux 6.6.56) |
| `kernel/kernel_device_modules-6.6/` | MediaTek device modules / MT6768 platform, with `configs/mt6768_overlay.config` (`CONFIG_KSU=y`, `-Hoshi`) |
| `kernel-6.6/drivers/kernelsu/` | The MochiSU driver (same code as the `hoshi` branch, `kernel/` folder) |
| `build_kernel.sh` | Samsung's build entry point (Kleaf / Bazel) |
| `MOCHISU_A06.md` | What was built, tested and not tested; install and restore steps |
| `XDA_POST.bbcode.txt`, `PROMO.md` | Ready-to-post texts |

## Build it yourself

1. Get the toolchain folders (`prebuilts/`, `external/`, `build/bazel_common_rules`, `tools/mkbootimg`) from the public AOSP manifest `common-android15-6.6`
   (clang r510928). JDK 21 is required.
2. A MediaTek module-signing key is **not included** in this repository. Create your own at
   `kernel/kernel_device_modules-6.6/certs/mtk_signing_key.pem` (any RSA key in PEM; it only signs the modules of your own build).
3. Run `./build_kernel.sh` from the repository root (see Samsung's text below). On a 2-core machine expect several hours.
4. Put `Image.gz` into **your own** stock `boot.img` with `scripts/kernel-build/repack_boot.py` from the `main` branch of this repository.

## Credits

| Who | What |
| --- | --- |
| **Samsung Electronics** | The Galaxy A065 open-source kernel release this branch is made from (Linux 6.6.56, GPL-2.0) |
| **MediaTek** | `kernel_device_modules-6.6` and the MT6768 platform code (GPL-2.0) |
| **Google / AOSP** | The Android common kernel, the Kleaf (Bazel) build system, and the public toolchain (clang r510928) |
| **tiann / KernelSU** and **KernelSU Next contributors** | The KernelSU driver MochiSU's driver is based on |
| **Ben2557** | The Samsung KDP / RKP / DEFEX compatibility layer |
| **MochiSU project** (Arkot-t) | The MochiSU driver and manager, the A06 integration, builds and testing |
| **Claude (AI assistant by Anthropic)** | Helped write code, CI and documentation, working with the maintainer |

Where the starting kernel tree came from: [`ORIGINAL_DEV_NOTICE.md`](ORIGINAL_DEV_NOTICE.md).

## License

The kernel is **GPL-2.0** (Samsung, MediaTek, Google and contributors); their headers are untouched. This repository is the corresponding source of the kernel image
published with it. Do not flash a kernel from an unknown source: build it, or compare it with the published hashes.

The rest of this file is Samsung's original build text for the A065 release, unchanged.

---

# A065

############################################################################################################################################
1. How to Build
   - get Toolchain
     get the proper toolchain packages from AOSP or Samsung Open Source or ETC.

     (1) AOSP Kernel
         https://source.android.com/docs/setup/build/building-kernels
         $ repo init -u https://android.googlesource.com/kernel/manifest -b common-android14-6.1
         $ repo sync

     (2) Samsung Open Source
         https://opensource.samsung.com/uploadSearch?searchValue=toolchain

         copy the following list to the root directory
         - build/
         - external/
         - prebuilts/
         - tools/

         (3) jdk21 is required. Please set to JAVA_HOME.

   - Set Build Environment and Export Target Config
      $ cd kernel
      $ python kernel_device_modules-6.6/scripts/gen_build_config.py
                                            --kernel-defconfig mediatek-bazel_defconfig
                                            --kernel-defconfig-overlays "mt6768_overlay.config o8.config"
                                            --kernel-build-config-overlays ""
                                            -m user -o ../out/target/product/a06/obj/KERNEL_OBJ/build.config

      $ export DEVICE_MODULES_DIR="kernel_device_modules-6.6"
      $ export BUILD_CONFIG="../out/target/product/a06/obj/KERNEL_OBJ/build.config"
      $ export OUT_DIR="../out/target/product/a06/obj/KLEAF_OBJ"
      $ export DIST_DIR="../out/target/product/a06/obj/KLEAF_OBJ/dist"
      $ export DEFCONFIG_OVERLAYS="mt6768_overlay.config o8.config"
      $ export PROJECT="mgk_64_k66"
      $ export MODE="user"

   - To Build
      $ ./kernel_device_modules-6.6/build.sh

2. Output Files
   - Kernel : out/target/product/a06/obj/KLEAF_OBJ/dist/kernel_device_modules-6.6/mgk_64_k66_kernel_aarch64.user/Image.gz
   - Module : out/target/product/a06/obj/KLEAF_OBJ/dist/*/*.ko
############################################################################################################################################



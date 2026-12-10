# Third-party code in MochiSU

MochiSU is built on other people's work. This file lists what was taken, from where,
and whether it was changed. Licenses: the `kernel/` and `kernel-legacy/` directories are
GPL-2.0 (see their `LICENSE`), everything else follows the top-level `LICENSE`.

| Part | Source | Changes |
| --- | --- | --- |
| Whole base (`kernel/`, `uapi/`, `userspace/ksud`, module system, manager base) | [KernelSU Next](https://github.com/KernelSU-Next/KernelSU-Next) by rifsxd and contributors, itself based on [KernelSU](https://github.com/tiann/KernelSU) by tiann. Last synced with its `dev` branch at commit `b810f4c6` (2026-12-06), see [`docs/UPSTREAM.md`](docs/UPSTREAM.md) | Rebranded, new manager UI, pinned signature, Samsung glue. |
| `kernel/susfs/` | Same KernelSU Next tree. Its comments say parts were ported from KernelSU/SukiSU. | None (identical to upstream). |
| `kernel-legacy/` | KernelSU Next, branch `legacy`, commit `e5f5ec99`. See `kernel-legacy/UPSTREAM.md`. | Two: a real copy of `include/uapi` instead of a symlink; the certificate size cap in `manager/apk_sign.c` (1024 → 8192, heap buffer); old-kernel `kernel_read`/`kernel_write` calls routed through the compat wrappers and the int/pointer warning re-enabled (see `kernel-legacy/UPSTREAM.md`). |
| `kernel/compat/samsung_defex.{c,h}`, `samsung_kdp.c`, `samsung_rkp.{c,h}`, `kernel/include/ksu_samsung_kdp.h` | [Ben2557/android_kernel_samsung_sm8550_dm2q](https://github.com/Ben2557/android_kernel_samsung_sm8550_dm2q), branch `ROOT-LKM`, `drivers/kernelsu/compat/` | `samsung_kdp.c` and `samsung_defex.c`: two local changes: the init no longer fails the whole driver on a kernel that has no KDP/DEFEX at all (it logs and keeps the standard path), and the KDP rlimit function types are taken from the kernel's own prototypes so it compiles on 5.15. Other files unchanged apart from the provenance header. The original author is not named in the files. |
| Samsung wiring (`kernel/core/init.c`, `kernel/hook/`, `kernel/Kbuild`, `kernel/Kconfig`, `CONFIG_KSU_SAMSUNG_NO_PATCH_TEXT`) | Written for MochiSU, guided by public notes on how Samsung's hypervisor (RKP) rejects live writes to kernel text. | n/a |
| `manager/.../ui/component/MorphDigits.kt`, `ui/component/chart/ModulePieChart.kt` | [FinaSU](https://github.com/LyraVoid/FinaSU) by LyraVoid (GPL-3.0), commit `a85c03a` | Package renamed. MorphDigits: ease-out curve. ModulePieChart: ring width as a parameter, composable centre slot, angle maths moved to a tested function (`pieSweeps`), ease-out grow-in. Used on the Home stat cards (rolling counters and an enabled/disabled modules donut). |
| Kernel flashing zips | [AnyKernel3](https://github.com/osm0sis/AnyKernel3) by osm0sis, downloaded at build time (pinned commit `41f04bdb`) and shipped inside the zip with its own license | None. |
| Name and original idea | [BakaSU](https://github.com/Baka-SU/BakaSU) (Baka-SU team) | No artwork or code copied for the UI. |
| Two build fixes for the preinit runner in `kernel/Kbuild` and `kernel-legacy/Kbuild` | [BakaSU](https://github.com/Baka-SU/BakaSU) (kernel, GPL-2.0): #688 by seriaTvT (target flags when `CLANG_FLAGS` is not exported to sub-makes) and #690 by ketikai (fall back to `ld.lld` when `ld.gold` lacks `-z noseparate-code`) | Re-written for the Kbuild of this repository; the comments name the pull requests. |

Written for MochiSU: `scripts/kernel-build/`, the kernel build workflows, `docs/KERNEL_BUILD.md`,
the anime manager UI and artwork.

If something here is wrong or you would like to be credited differently, open an issue.

# Upstream sources: which version is in MochiSU and how it was synced

MochiSU is built on other projects. [`NOTICE.md`](../NOTICE.md) says who wrote what and under which licence; this page says
**which version of each one is in this repository** and how to bring it up to date again.

Last full review: **2026-12-10**. Everything below was checked against the upstream repositories on that day.

## What is where

| Part | Upstream | In MochiSU now | Upstream newest (2026-12-10) | State |
| --- | --- | --- | --- | --- |
| `kernel/`, `uapi/`, `userspace/` (driver, `ksud`, `ksuinit`) | [KernelSU-Next](https://github.com/KernelSU-Next/KernelSU-Next) branch `dev` | `b810f4c6` (2026-12-06) | `b810f4c6` | Synced. Before this: `896f45a78` (2026-11-21). |
| `manager/` base | KernelSU-Next | unchanged | nothing | KernelSU-Next had **no commit touching `manager/`** between the two dates above. The UI is MochiSU's own. |
| `kernel-legacy/` | KernelSU-Next branch `legacy` | `e5f5ec99` (2026-11-09) | `e5f5ec99` | Up to date, plus our own fixes (see `kernel-legacy/UPSTREAM.md`). |
| Samsung layer in `kernel/compat/` | [Ben2557](https://github.com/Ben2557/android_kernel_samsung_sm8550_dm2q), branch `ROOT-LKM` | copied in 2026-11 | branch tip is from 2026-10-09 | Nothing newer exists. |
| `MorphDigits.kt`, `ModulePieChart.kt` | [FinaSU](https://github.com/LyraVoid/FinaSU) | `a85c03a` (2026-11-22) | `dev`; tag `v1.8.4` | Up to date: the last change to each of the two files (2026-11-04 and 2026-10-08) is inside `a85c03a`. |
| AnyKernel3 (downloaded at build time) | [osm0sis/AnyKernel3](https://github.com/osm0sis/AnyKernel3) | `41f04bdb` | `master` is `41f04bdb` | Up to date. |
| Name and two build fixes | [BakaSU](https://github.com/Baka-SU/BakaSU) | see below | `main` (2026-12-09) | Two fixes taken, the rest reviewed. |

How the KernelSU-Next base commit was found: MochiSU does not carry upstream's history, so the file hashes of `kernel/` were
compared with the last 60 upstream commits that touched it. `896f45a78` matched 358 of the 380 files (the other 22 are our Samsung,
edition and signature changes).

## What the 2026-12 sync brought (33 files, merged without conflicts)

From the upstream commit messages (the code was built, not audited line by line):

* **Hardening:** the SELinux policy patch call now needs the `LOAD_POLICY` permission (`8b259575`); `ksud` validates `module_id` in
  `disable_module` and `clear_config` (`3660779e`).
* **Compatibility:** non-exported SELinux symbols are resolved through kallsyms (`95f7b58c`); the `ANDROID_GKI_VFS_internal` namespace
  for android17-6.18 (`591d3b92`).
* **Late load:** the ksud execve hook is disabled in late-load mode (`4db69eac`); `ksud` switches to the init mount namespace there
  (`e374218a`) and no longer re-inflates bundled binaries that exist at boot (`30d9bade`).
* **New:** volume-up fastbootd rescue (`b810f4c6`) with a new command `KSU_IOCTL_CHECK_FASTBOOTD` in `uapi/supercall.h`.
* **`ksud`:** the `bootctl` call and `prop-rs-android` (`56518993`, `c0f28980`).
* **SuSFS loadable module (`kernel/susfs`, the Kitsune edition):** dozens of fixes to `sus_path`, `sus_mount`, `kstat`, the priority
  UID filter and the SELinux hide layer.

## BakaSU: what was taken and what was not

BakaSU has grown its own features that MochiSU does not have, so most of its patches do not apply. Reviewed on 2026-12-10:

| BakaSU change | Decision |
| --- | --- |
| #688 preinit runner: recover target flags when `CLANG_FLAGS` is not exported (seriaTvT) | **Taken** (`kernel/Kbuild`, `kernel-legacy/Kbuild`). |
| #690 preinit runner: fall back to `ld.lld` when `ld.gold` has no `-z noseparate-code` (ketikai) | **Taken**, same files. |
| #692 stop using `strncpy()` | Not needed: our driver has no raw `strncpy()` (only `strncpy_from_user*`). |
| #693 arm64: first syscall argument on Linux 7.3+ | Not taken: only matters for kernels newer than the ones we build for. |
| #694 `module_blacklist` field name; #672, `4ca505a8` and `6a9851e0` (`selinux_hide_auto`, sepolicy compat) | Not taken: they change files or features that MochiSU does not have. |
| #701 `ksu_susfs` link, #703 busybox unzip for AnyKernel3 | Not taken: `ksud` here has no `ensure_susfs_link` nor `anykernel3.rs`. |

## SuSFS

The in-tree SuSFS module comes from KernelSU-Next (ABI string `v2.3.0`). The official `susfs4ksu` kernel patches are a different
implementation and are at `v2.4.0` on the GKI branches; they were **not** brought in.

## Manager libraries

The manager is built with AGP 8.13 and compileSdk 36. Libraries were raised to the newest versions that pass the AAR metadata check
with that toolchain (found by trying versions from the newest down):

| Library | Before | Now | Newest published |
| --- | --- | --- | --- |
| AGP | 8.13.1 | 8.13.2 | 8.13.2 (9.5.3 needs a migration) |
| Compose BOM | 2025.07.00 | 2026.06.01 | 2026.12.00 |
| Navigation | 2.9.1 | 2.9.8 | 2.10.2 |
| Lifecycle | 2.9.2 | 2.10.0 | 2.11.1 |
| Activity Compose | 1.10.1 | 1.13.0 | 1.13.0 |
| WebKit | 1.14.0 | 1.18.0 | 1.18.0 |
| kotlinx-coroutines | 1.10.2 | 1.11.0 | 1.11.0 |
| Kotlin | 2.2.0 | 2.5.0 | 2.5.0 |
| KSP | 2.2.0-2.0.2 | 2.3.15 | 2.3.15 |

Kotlin 2.5 no longer accepts two things in `manager/app/build.gradle.kts`: `kotlinOptions { jvmTarget }` (now `kotlin { compilerOptions { jvmTarget } }`) and the manual `kotlin.sourceSets { srcDir("build/generated/ksp/...") }` (KSP registers its output itself). Both were changed. The plugin `org.jetbrains.kotlin.android` prints a deprecation notice because AGP 9 builds Kotlin in; that goes away with the AGP 9 migration below.

**Not raised, and why:** Compose BOM 2026.08 and later, Navigation 2.10 and Lifecycle 2.11 require **compileSdk 37 and AGP 9.1 or
newer**, and the new Material 3 removes `MenuAnchorType`, which two of our screens use. That is a migration of its own and needs the
screens looked at on a phone. Coil (2.7.0 here, 3.x is a major rewrite), `compose-destinations` (2.2.0, 2.3.0 exists),
MMRL `ui` (`v33953`, `v34410` exists) and the Cargo dependencies were left as upstream has them: `cargo update` would move 129 crates of `ksud`
(and several of `ksuinit`), and some of those are git branch dependencies (`libc`, `android_bootimg`, `ksu_props`, `rustix`),
which would pull in changes nobody has reviewed into a daemon that runs as root. KernelSU-Next's own Dependabot pull requests from
October were never merged either.

## CI

`actions/checkout` and `actions/upload-artifact` were raised to `@v7`, the version the rest of the workflows already use. The DDK
image for the loadable modules stays at `20260828`: that is also what KernelSU-Next and BakaSU use today, although `20261202` has
been published. Newer majors of `setup-java`, `gradle/actions` and `softprops/action-gh-release` exist; they were not changed because
the release pipeline cannot be tested from outside GitHub.

## How to sync again

```sh
git clone --filter=blob:none --no-checkout https://github.com/KernelSU-Next/KernelSU-Next /tmp/ksun
# dry run: lists what would change, writes nothing
scripts/maint/sync_upstream.py --upstream /tmp/ksun --base b810f4c6 --target origin/dev
# then for real, on a new branch
scripts/maint/sync_upstream.py --upstream /tmp/ksun --base b810f4c6 --target origin/dev --write
```

Then update the table above and `NOTICE.md`, and build (next section). The tool does a real three-way merge per file: files we
never touched are replaced, files we changed keep our changes, and anything that cannot be merged is left with conflict markers and
listed. Merging cleanly does not prove the result is right.

## How this sync was checked

On 2026-12-10, in a local container:

* `kernel/` (modern driver) compiled against Linux 6.6.56 (Samsung A065 tree, `gki_defconfig`, clang): standard profile and Samsung
  profile with the KDP, RKP and DEFEX layers switched on. No errors. The preinit `runner.elf` came out as arm64.
* `kernel/susfs` built as a loadable module against the same tree: all 85 objects compile with no warnings; the final `modpost`
  symbol check cannot pass without a fully built kernel.
* `kernel-legacy/` compiled against Linux 4.19.325 (the Poco F1 kernel of PixelOS).
* `ksud` type-checks for `aarch64-linux-android` (`cargo check`).
* The manager builds for all three editions (Hoshi, Mochi, Kitsune) as debug, Hoshi also as a minified (R8) release, and its 3 unit tests pass.
* `scripts/kernel-build/check_uapi.py` (driver and app speak the same protocol) passes for both drivers.

**Not checked:** nothing here was run on a phone. A clean build and a clean merge do not show that root works, that SuSFS hides what
it should, or that the screens still look right with the newer Compose. Test a build before releasing it.

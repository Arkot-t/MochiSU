<p align="center"><img src="images/mochi.png" alt="Mochi" width="120"></p>

# How MochiSU recognises its manager and hands out root

*Mochi's guided tour of the path from "the phone booted" to "the app says Working".*

This is the path a request takes, checked against the source of this repository and of the other
KernelSU projects (read on 2026-11-23: KernelSU `2a60b28`, KernelSU-Next `896f45a`, BakaSU `57b2db6`,
SukiSU Nova `1439545`). It exists because "the kernel boots, the driver is there, the app says *Not
installed*" can have several causes that look identical from the phone.

## 1. The path, step by step

| # | What happens | Where | Log line you can look for |
|---|---|---|---|
| 1 | The driver starts and hooks the syscalls it needs (syscall table, kprobes, or manual hooks inserted into the kernel source). | `kernel*/core/init.c`, `hook/` | `welcome to KernelSU` |
| 2 | Android rewrites `/data/system/packages.list` (every boot, and at every install/update). The driver watches that file. | `manager/pkg_observer.c` | `packages.list detected` |
| 3 | The driver walks `/data/app` (two levels) and opens each `base.apk`. | `manager/throne_tracker.c` | `Searching manager...` |
| 4 | For each APK it reads the APK v2 signing block: first signer, first certificate. The certificate must have exactly the pinned **size** and its SHA-256 must equal the pinned **hash**. | `manager/apk_sign.c` | `Found manager base.apk ... is_manager: 0/1`, `sha256: <actual>, expected: <pinned>` |
| 5 | On a match it takes the package name from the directory name, finds its uid in `packages.list` and remembers it as the manager uid. | `throne_tracker.c`, `manager_identity.h` | `Crowning manager` |
| 6 | When a process of that uid starts (zygote calls `setresuid`), the driver puts a `[ksu_driver]` file descriptor into it. | `hook/setuid_hook.c` | `handle_setresuid from X to <uid>`, `install fd for manager` |
| 7 | The app finds that descriptor in `/proc/self/fd` and talks to the driver with ioctls. `Natives.isManager` becomes true and the card says *Working*. | `manager/.../cpp/ksu.cc` | (none) |

If the card says *Not installed* / *Kernel not responding*, the steps above stop somewhere. The app's
**Diagnostics** button and the kernel log (`adb root`, `adb shell "dmesg | grep -i KernelSU"`) tell you where:

* `Found manager base.apk ... is_manager: 0` for your app: step 4 refused it (wrong certificate size/hash, or the
  check itself failed, see "Bugs found" below).
* `packages.list detected` but no `Searching manager...`: step 3 never ran.
* `handle_setresuid` lines but no `install fd for manager`: step 5 did not crown the app.
* No `KernelSU` lines at all: the driver is not in that kernel, or the log already scrolled (run it within the first minutes after boot).

## 2. How root is given

* **To the manager's own commands** (installing modules, listing apps, ...): the app starts the bundled
  `libksud.so debug su`. That child process has no descriptor of its own (the descriptor is `O_CLOEXEC`), so `ksud` calls
  `reboot(KSU_INSTALL_MAGIC1, KSU_INSTALL_MAGIC2, 0, &fd)`. The `reboot` hook (`ksu_handle_sys_reboot`) must run **before**
  the kernel's `CAP_SYS_BOOT` check, otherwise a non-root caller gets `EPERM` first; `scripts/kernel-build/apply_hooks.py`
  inserts it there. With the descriptor `ksud` issues `KSU_IOCTL_GRANT_ROOT` and execs a shell.
* **To other apps**: the manager stores a per-uid profile in the kernel allowlist (`set_app_profile`). When an allowed uid
  executes `su`, the exec hook rewrites `/system/bin/su` to `/data/adb/ksud`, which acts as `su` and asks the kernel to
  switch the caller to root. Apps that are not in the allowlist get nothing.
* Test it with a normal app (Termux, `su -c id`), **not** with `adb shell`: LineageOS userdebug builds give `adb root` for
  free, which proves nothing about this driver.

## 3. How the other projects compare

| | KernelSU | KernelSU-Next | BakaSU (original) | SukiSU Nova | MochiSU (this repo) |
|---|---|---|---|---|---|
| Manager check | pinned size + SHA-256 | same | list of keys (multi-manager) | same as Next + dynamic manager | pinned size + SHA-256 |
| Certificate buffer cap in the kernel | 1024 B | 1024 B | 1024 B | 1024 B | **8192 B** (our RSA-4096 certificate is 1278 B) |
| File reads in `apk_sign.c` | raw `kernel_read` | raw `kernel_read` | `ksu_kernel_read_compat` | raw `kernel_read` | raw (≥5.10 driver) / compat wrapper (legacy driver) |
| Kernels | GKI 5.10+ | 4.4+ (legacy branch) / 5.10+ | 3.4+ with manual hooks | 4.14+ / 5.10+ | 4.x via legacy driver, 5.10+ via current driver |
| Manager search triggers | `packages.list` event, prune at boot-completed | same | same **plus a full scan at post-fs-data** | same as Next | same as Next |
| Native layer of the app | n/a | reference | n/a | n/a | identical to Next apart from the package name and our diagnostics |

FinaSU (`a85c03a`) and diabl0w/KernelSU (`76a088c`), read later, have the same 1024 byte cap. The cap is the same everywhere because every upstream release certificate is RSA-2048. Ours is not,
which is why it needed its own change. `BakaSU`'s extra scan at post-fs-data would make the manager available even on a
boot where Android does not rewrite `packages.list`; on the Poco F1 the rewrite does happen at every boot (seen at 19 s and 25 s in
its log), so it was not needed there. It stays a possible hardening, not a fix.

## 4. Bugs found in MochiSU while doing this

1. **Certificate larger than the driver's buffer** (`CERT_MAX_LENGTH 1024`, certificate 1278 B). Every kernel and module built
   before PR #13 refused the app, silently. Fixed: cap 8192, heap buffer. `scripts/kernel-build/check_signature_limits.py`
   fails the build if it recurs.
2. **`kernel_read()` with the modern prototype on a 4.9 kernel** (PR #14). The legacy driver passed `(file, buf, count, &pos)` to a
   function that takes `(file, pos, buf, count)`; its own `Kbuild` had turned the warning off, so it compiled and every read
   failed. Fixed with the compat wrappers; `-Wint-conversion` is on now, and putting the raw call back breaks the build.
3. The failure card claimed "Non-GKI kernels are not supported" and Diagnostics compared against a hash that says nothing about
   the running kernel. Both reworded.

`scripts/kernel-build/tests/test_apk_signature_check.py` runs the real signature check of both drivers in user space on APKs
signed with throw-away 4096 and 2048-bit keys, and CI runs it. It fails on the drivers as they were before fix 1.

## 5. What is still not verified

* The complete path (steps 1-7 and the root grant) has been seen working on three phones: a Poco F1 (legacy driver, built in), a Galaxy A06 and
  a Galaxy A56 (GKI driver; full kernel on the A06, module loaded in RAM on the A56). See "Tested on a phone" in [KERNEL_BUILD.md](KERNEL_BUILD.md).
* A fourth phone, a Galaxy A14 5G (`SM-A146M`, Android 15), booted with the module patched into its boot image and the app reported *Working*. The root grant was not checked there, so it is **preliminary** (see KERNEL_BUILD.md).
* On that Exynos phone the maintainer reports that root needed **both** `init_boot` and `vendor_boot` patched with the app and flashed; with
  only one the phone booted without root. That is about getting the module loaded at boot, which comes *before* step 1 of the table in
  section 1. The stock images show `/init` only in `init_boot`, so that image alone should be enough, and why a second one was needed is not
  explained; a test with only `init_boot` patched is pending. See "Samsung Exynos" in [KERNEL_BUILD.md](KERNEL_BUILD.md).
* Still untested: other models and ROMs, long-term stability, and what the Samsung layers (KDP/RKP/DEFEX) change in practice.

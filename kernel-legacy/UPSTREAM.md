# kernel-legacy: KernelSU Next driver for older kernels

This directory is a copy (eight small local changes, see below) of the `kernel/` directory of the
`legacy` branch of [KernelSU-Next](https://github.com/KernelSU-Next/KernelSU-Next)
(GPL-2.0, see `LICENSE` in this directory).

| | |
| --- | --- |
| Upstream | https://github.com/KernelSU-Next/KernelSU-Next (branch `legacy`) |
| Commit | `e5f5ec998de88b9fc43c62cff8f7ae12d3f4800a` (2026-11-09), still the head of upstream `legacy` when checked on 2026-12-10 |
| Local changes | **Eight**, none changes how the protocol works: (1) `include/uapi` is a real copy of this repository's `uapi/*.h` (kept identical, `scripts/kernel-build/check_uapi.py` refuses to build otherwise) instead of a symlink to a directory this repository does not have. The 2026-12 sync added `KSU_IOCTL_CHECK_FASTBOOTD` there; this driver does not implement it (an unknown command is answered with `-ENOTTY`) and the app does not call it. (2) `manager/apk_sign.c`: the certificate size cap goes from 1024 to 8192 bytes and the certificate is read into a heap buffer, because the 1278 byte MochiSU certificate was rejected by the upstream cap (the app showed "Not installed"). (3) Old-kernel API: every raw `kernel_read()` / `kernel_write()` goes through `ksu_kernel_read_compat()` / `ksu_kernel_write_compat()`. On 4.9 the raw call has a different prototype; with `-Wint-conversion` switched off it compiled silently and failed at run time, so the manager was never recognised. (4) `Kbuild` no longer disables `-Wint-conversion` (it is an error now) and the remaining int/pointer idioms got explicit casts (`adb_root.c`, `supercall.c`, `dispatch.c`, `ksud_integration.c`, `su_mount_ns.c`, `patch_memory.c`, `symbol_resolver.c`). (5) Edition marker: Kconfig option `KSU_EDITION_HOSHI` and four extra bits (16-19) in the `GET_INFO` flags (`include/uapi/supercall.h`, `supercall/dispatch.c`), so the app can tell the Samsung edition. They are in a range upstream does not use, and change no behaviour. (6) `hook/patch_memory.c`: `phys_from_virt()` also recognises 2 MB / 1 GB block mappings with `pmd_sect()` / `pud_sect()`, because `pmd_leaf()` / `pud_leaf()` do not exist before 5.x; without it the syscall-table hook failed on a 4.19 kernel whose `sys_call_table` sits in a block mapping (`failed to find phy addr`, `0/4 syscalls hooked`, found on a Poco F1). (7) `Kbuild` + `hook/patch_memory.c`: no `copy_to_kernel_nofault` macro on 4.19 trees that already carry that function (it broke its declaration in `<linux/uaccess.h>`). (8) `Kbuild`: the preinit runner build keeps the target flags when `CLANG_FLAGS` is not exported and falls back to `ld.lld` when `ld.gold` is the linker (both fixes from BakaSU, see `NOTICE.md`). |

## When it is used

`scripts/kernel-build/integrate.sh --driver auto` picks this driver for kernels
older than 5.10 (4.9 / 4.14 / 4.19 / 5.4, Samsung included). Kernels 5.10 and
newer use the driver in `../kernel/`.

It talks to the same manager app as `../kernel/` (same UAPI version, checked
when this copy was made), and its Kbuild refuses to build when Samsung's
UH/KDP/RKP are enabled, instead of producing a kernel that crashes.

## Updating

```sh
git clone --depth 1 -b legacy https://github.com/KernelSU-Next/KernelSU-Next.git /tmp/ksun
rm -rf kernel-legacy && cp -r /tmp/ksun/kernel kernel-legacy
```

then update the commit above and re-run the smoke build
(`.github/workflows/build-kernel-nongki.yml` on a pull request).

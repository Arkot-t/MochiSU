/*
 * Samsung KDP/RKP/DEFEX compatibility layer.
 *
 * Provenance: this file was taken, without code changes, from
 *   https://github.com/Ben2557/android_kernel_samsung_sm8550_dm2q
 *   (branch ROOT-LKM, path drivers/kernelsu/compat/samsung_defex.h)
 * and is distributed here under the same terms as the rest of the KernelSU
 * kernel driver (GNU GPL v2, see kernel/LICENSE). The file carries no author
 * line upstream, so the original author is not known to MochiSU; credit
 * goes to Ben2557 for publishing it. If you wrote it and want it credited
 * differently, please open an issue.
 *
 * Only the lines that connect it to the driver (core/init.c, hook/, Kbuild,
 * Kconfig) were written for MochiSU. See NOTICE.md.
 */
#ifndef __KSU_SAMSUNG_DEFEX_H
#define __KSU_SAMSUNG_DEFEX_H

int ksu_samsung_defex_init(void);
void ksu_samsung_defex_exit(void);
void ksu_samsung_defex_sync_current(void);

#endif

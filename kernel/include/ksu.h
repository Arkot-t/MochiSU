#ifndef __KSU_H_KSU
#define __KSU_H_KSU

#include <linux/types.h>
#include <linux/cred.h>
#include <linux/workqueue.h>

// Samsung: KDP/RKP/UH write-protect struct cred, so granting root would
// panic the device. Fail the build early with a clear message instead, unless the Samsung
// compatibility layer (CONFIG_KSU_SAMSUNG_KDP + CONFIG_KSU_SAMSUNG_RKP, the "keep protections"
// profile) is on: that layer exists to handle exactly these protections.
#ifdef SAMSUNG_UH_DRIVER_EXIST
#if (defined(CONFIG_UH) || defined(CONFIG_KDP) || defined(CONFIG_RKP)) &&                      \
	!(defined(CONFIG_KSU_SAMSUNG_KDP) && defined(CONFIG_KSU_SAMSUNG_RKP))
#error "CONFIG_UH, CONFIG_KDP and CONFIG_RKP are enabled! Disable them, or enable CONFIG_KSU_SAMSUNG_KDP and CONFIG_KSU_SAMSUNG_RKP (--keep-protections), before building a Samsung kernel with BakaSU."
#endif
#endif

#define KERNEL_SU_VERSION KSU_VERSION
#define KERNEL_SU_VERSION_TAG KSU_VERSION_TAG

extern struct cred *ksu_cred;
extern bool ksu_late_loaded;
extern bool allow_shell;
#ifdef MODULE
extern bool ksu_bundled;
#endif
extern struct selinux_policy *backup_sepolicy;
extern bool ksu_no_custom_rc;

#ifdef CONFIG_ANDROID
#include <linux/security.h>
#define ksu_security_secctx_to_secid security_secctx_to_secid
#else
int ksu_security_secctx_to_secid(const char *secdata, u32 seclen, u32 *secid);
#endif

static inline int startswith(char *s, char *prefix)
{
	return strncmp(s, prefix, strlen(prefix));
}

static inline int endswith(const char *s, const char *t)
{
	size_t slen = strlen(s);
	size_t tlen = strlen(t);
	if (tlen > slen)
		return 1;
	return strcmp(s + slen - tlen, t);
}

#endif

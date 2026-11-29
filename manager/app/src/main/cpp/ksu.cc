//
// Created by weishu on 2022/12/9.
//

#include <sys/prctl.h>
#include <cstdint>
#include <cstring>
#include <cstdio>
#include <unistd.h>
#include <utility>
#include <android/log.h>
#include <dirent.h>
#include <cstdlib>

#include <unistd.h>
#include <climits>
#include <sys/syscall.h>
#include <cerrno>
#include <fcntl.h>
#include <string>
#include "ksu.h"

static int fd = -1;

static inline int scan_driver_fd() {
    const char *kName = "[ksu_driver]";
    DIR *dir = opendir("/proc/self/fd");
    if (!dir) {
        return -1;
    }

    int found = -1;
    struct dirent *de;
    char path[64];
    char target[PATH_MAX];

    while ((de = readdir(dir)) != NULL) {
        if (de->d_name[0] == '.') {
            continue;
        }

        char *endptr = NULL;
        long fd_long = strtol(de->d_name, &endptr, 10);
        if (!de->d_name[0] || *endptr != '\0' || fd_long < 0 || fd_long > INT_MAX) {
            continue;
        }

        snprintf(path, sizeof(path), "/proc/self/fd/%s", de->d_name);
        ssize_t n = readlink(path, target, sizeof(target) - 1);
        if (n < 0) {
            continue;
        }
        target[n] = '\0';

        const char *base = strrchr(target, '/');
        base = base ? base + 1 : target;

        if (strstr(base, kName)) {
            found = (int)fd_long;
            break;
        }
    }

    closedir(dir);
    return found;
}

template<typename... Args>
static int ksuctl(unsigned long op, Args &&... args) {

    if (fd < 0) {
        fd = scan_driver_fd();
    }

    static_assert(sizeof...(Args) <= 1, "ioctl expects at most one extra argument");

    return ioctl(fd, op, std::forward<Args>(args)...);
}

static struct ksu_get_info_cmd g_version {};

struct ksu_get_info_cmd get_info() {
    if (!g_version.version) {
        if (ksuctl(KSU_IOCTL_GET_INFO, &g_version) < 0) {
            ksuctl(KSU_IOCTL_GET_INFO_LEGACY, &g_version);
            g_version.uapi_version = 0;
        }
    }
    return g_version;
}

uint32_t get_kernel_uapi_version() {
    auto info = get_info();
    return info.uapi_version;
}

uint32_t get_manager_uapi_version() {
    return KERNEL_SU_UAPI_VERSION;
}

uint32_t get_version() {
    auto info = get_info();
    return info.version;
}

bool get_allow_list(struct ksu_new_get_allow_list_cmd *cmd) {
    return ksuctl(KSU_IOCTL_NEW_GET_ALLOW_LIST, cmd) == 0;
}

bool is_safe_mode() {
    struct ksu_check_safemode_cmd cmd = {};
    ksuctl(KSU_IOCTL_CHECK_SAFEMODE, &cmd);
    return cmd.in_safe_mode;
}

bool is_lkm_mode() {
    auto info = get_info();
    if (info.version > 0) {
        return (info.flags & KSU_GET_INFO_FLAG_LKM) != 0;
    }
    return (legacy_get_info().second & KSU_GET_INFO_FLAG_LKM) != 0;
}

bool is_lkm_bundled() {
    auto info = get_info();
    return (info.flags & KSU_GET_INFO_FLAG_LKM) != 0 &&
           (info.flags & KSU_GET_INFO_FLAG_BUNDLED) != 0;
}

bool is_late_load_mode() {
    auto info = get_info();
    if (info.version > 0) {
        return (info.flags & KSU_GET_INFO_FLAG_LATE_LOAD) != 0;
    }
    return false;
}

uint32_t get_edition_flags() {
    auto info = get_info();
    uint32_t flags = info.version > 0 ? info.flags : legacy_get_info().second;
    return flags & (KSU_GET_INFO_FLAG_EDITION_HOSHI | KSU_GET_INFO_FLAG_HOSHI_KDP |
                    KSU_GET_INFO_FLAG_HOSHI_RKP | KSU_GET_INFO_FLAG_HOSHI_DEFEX);
}

bool is_manager() {
    auto info = get_info();
    if (info.version > 0) {
        return (info.flags & KSU_GET_INFO_FLAG_MANAGER) != 0;
    }
    return legacy_get_info().first > 0;
}

bool uid_should_umount(int uid) {
    struct ksu_uid_should_umount_cmd cmd = {};
    cmd.uid = uid;
    ksuctl(KSU_IOCTL_UID_SHOULD_UMOUNT, &cmd);
    return cmd.should_umount;
}

bool set_app_profile(const app_profile *profile) {
    struct ksu_set_app_profile_cmd cmd = {};
    cmd.profile = *profile;
    return ksuctl(KSU_IOCTL_SET_APP_PROFILE, &cmd) == 0;
}

int get_app_profile(app_profile *profile) {
    struct ksu_get_app_profile_cmd cmd = {.profile = *profile};
    int ret = ksuctl(KSU_IOCTL_GET_APP_PROFILE, &cmd);
    *profile = cmd.profile;
    return ret;
}

bool set_su_enabled(bool enabled) {
    struct ksu_set_feature_cmd cmd = {};
    cmd.feature_id = KSU_FEATURE_SU_COMPAT;
    cmd.value = enabled ? 1 : 0;
    return ksuctl(KSU_IOCTL_SET_FEATURE, &cmd) == 0;
}

bool is_su_enabled() {
    struct ksu_get_feature_cmd cmd = {};
    cmd.feature_id = KSU_FEATURE_SU_COMPAT;
    if (ksuctl(KSU_IOCTL_GET_FEATURE, &cmd) != 0) {
        return false;
    }
    if (!(cmd.supported & KSU_FEATURE_FLAG_SUPPORTED)) {
        return false;
    }
    return cmd.value != 0;
}

static inline bool get_feature(uint32_t feature_id, uint64_t *out_value, bool *out_supported) {
    struct ksu_get_feature_cmd cmd = {};
    cmd.feature_id = feature_id;
    if (ksuctl(KSU_IOCTL_GET_FEATURE, &cmd) != 0) {
        return false;
    }
    if (out_value) *out_value = cmd.value;
    if (out_supported) *out_supported = cmd.supported & KSU_FEATURE_FLAG_SUPPORTED;
    return true;
}

static inline bool set_feature(uint32_t feature_id, uint64_t value) {
    struct ksu_set_feature_cmd cmd = {};
    cmd.feature_id = feature_id;
    cmd.value = value;
    return ksuctl(KSU_IOCTL_SET_FEATURE, &cmd) == 0;
}

bool set_kernel_umount_enabled(bool enabled) {
    return set_feature(KSU_FEATURE_KERNEL_UMOUNT, enabled ? 1 : 0);
}

bool is_kernel_umount_enabled() {
    uint64_t value = 0;
    bool supported = false;
    if (!get_feature(KSU_FEATURE_KERNEL_UMOUNT, &value, &supported)) {
        return false;
    }
    if (!supported) {
        return false;
    }
    return value != 0;
}

bool set_adb_root_enabled(bool enabled) {
    return set_feature(KSU_FEATURE_ADB_ROOT, enabled ? 1 : 0);
}

bool is_adb_root_enabled() {
    uint64_t value = 0;
    bool supported = false;
    if (!get_feature(KSU_FEATURE_ADB_ROOT, &value, &supported)) {
        return false;
    }
    if (!supported) {
        return false;
    }
    return value != 0;
}

int set_selinux_hide_enabled(bool enabled) {
    if (!set_feature(KSU_FEATURE_SELINUX_HIDE, enabled ? 1 : 0)) {
        return -errno;
    }
    return 0;
}

bool is_selinux_hide_enabled() {
    uint64_t value = 0;
    bool supported = false;
    if (!get_feature(KSU_FEATURE_SELINUX_HIDE, &value, &supported)) {
        return false;
    }
    if (!supported) {
        return false;
    }
    return value != 0;
}

bool set_avc_spoof_enabled(bool enabled) {
    struct ksu_set_feature_cmd cmd = {};
    cmd.feature_id = KSU_FEATURE_AVC_SPOOF;
    cmd.value = enabled ? 1 : 0;
    return ksuctl(KSU_IOCTL_SET_FEATURE, &cmd) == 0;
}

bool is_avc_spoof_enabled() {
    struct ksu_get_feature_cmd cmd = {};
    cmd.feature_id = KSU_FEATURE_AVC_SPOOF;
    if (ksuctl(KSU_IOCTL_GET_FEATURE, &cmd) != 0) {
        return false;
    }
    if (!cmd.supported) {
        return false;
    }
    return cmd.value != 0;
}

const char* get_hook_mode(void)
{
    static struct ksu_get_hook_mode_cmd cmd = {0};

    if (ksuctl(KSU_IOCTL_GET_HOOK_MODE, &cmd) == 0)
        return cmd.mode;

    return "Unknown";
}

uid_t get_manager_appid(void)
{
    static struct ksu_get_manager_appid_cmd cmd = {0};

    if (ksuctl(KSU_IOCTL_GET_MANAGER_APPID, &cmd) == 0)
        return cmd.appid;

    return 0;
}

const char* get_version_tag(void)
{
    static struct ksu_get_version_tag_cmd cmd = {0};

    if (ksuctl(KSU_IOCTL_GET_VERSION_TAG, &cmd) == 0)
        return cmd.tag;

    return "Unknown";
}

bool is_zygisk_enabled() {
    return !!getenv("ZYGISK_ENABLED");
}

// ---------------------------------------------------------------------------------------
// Diagnostics. Explains, step by step, why this process can (not) talk to the kernel driver.
// It re-scans /proc/self/fd and issues its own ioctls instead of reusing the cached state, so
// the report shows what the kernel does right now.
// ---------------------------------------------------------------------------------------
static std::string read_small_file(const char *path) {
    int f = open(path, O_RDONLY | O_CLOEXEC);
    if (f < 0) {
        return std::string("<unreadable: ") + strerror(errno) + ">";
    }
    char buf[256];
    ssize_t n = read(f, buf, sizeof(buf) - 1);
    close(f);
    if (n <= 0) {
        return "<empty>";
    }
    buf[n] = '\0';
    while (n > 0 && (buf[n - 1] == '\n' || buf[n - 1] == '\0')) {
        buf[--n] = '\0';
    }
    return buf;
}

std::string diagnose_kernel_link() {
    char line[320];
    std::string out;

    snprintf(line, sizeof(line), "uid=%d pid=%d\n", (int) getuid(), (int) getpid());
    out += line;
    out += "selinux context: " + read_small_file("/proc/self/attr/current") + "\n";

    // Step 1: has the kernel handed this process the driver fd?
    // The kernel only installs it when a process of the manager uid is started (setresuid in
    // zygote), and only once it has recognised the manager by its signature.
    DIR *dir = opendir("/proc/self/fd");
    int driver_fd = -1;
    if (dir) {
        struct dirent *de;
        char path[64], target[PATH_MAX];
        while ((de = readdir(dir)) != nullptr) {
            if (de->d_name[0] == '.') continue;
            snprintf(path, sizeof(path), "/proc/self/fd/%s", de->d_name);
            ssize_t n = readlink(path, target, sizeof(target) - 1);
            if (n < 0) continue;
            target[n] = '\0';
            if (strstr(target, "ksu")) {
                snprintf(line, sizeof(line), "  open fd %s -> %s\n", de->d_name, target);
                out += line;
                if (strstr(target, "[ksu_driver]") && driver_fd < 0) {
                    driver_fd = (int) strtol(de->d_name, nullptr, 10);
                }
            }
        }
        closedir(dir);
    }
    snprintf(line, sizeof(line), "1. driver fd [ksu_driver] in this process: %s\n",
             driver_fd >= 0 ? "FOUND" : "NOT FOUND");
    out += line;
    if (driver_fd < 0) {
        out += "   -> the kernel never gave this app the fd. Either the module is not loaded, "
               "or the kernel did not recognise this app as the manager (signature), or the app "
               "was already running when the module loaded (force-stop it and open it again).\n";
        return out;
    }

    // Step 2: ask the driver for its info.
    struct ksu_get_info_cmd info = {};
    errno = 0;
    int r = ioctl(driver_fd, KSU_IOCTL_GET_INFO, &info);
    int e = errno;
    snprintf(line, sizeof(line), "2. ioctl GET_INFO: ret=%d errno=%d (%s)\n", r, e, r < 0 ? strerror(e) : "ok");
    out += line;
    if (r < 0) {
        struct ksu_get_info_cmd legacy = {};
        errno = 0;
        int r2 = ioctl(driver_fd, KSU_IOCTL_GET_INFO_LEGACY, &legacy);
        snprintf(line, sizeof(line), "   legacy GET_INFO: ret=%d errno=%d (%s)\n", r2, errno, r2 < 0 ? strerror(errno) : "ok");
        out += line;
        out += "   -> the fd exists but the driver rejected the request: kernel module and app speak a different protocol version.\n";
        return out;
    }

    snprintf(line, sizeof(line),
             "3. kernel reports: version=%u uapi=%u (app speaks uapi=%u) flags=0x%x\n",
             info.version, info.uapi_version, (unsigned) KERNEL_SU_UAPI_VERSION, info.flags);
    out += line;
    snprintf(line, sizeof(line), "   manager=%s lkm=%s late_load=%s\n",
             (info.flags & KSU_GET_INFO_FLAG_MANAGER) ? "YES" : "NO",
             (info.flags & KSU_GET_INFO_FLAG_LKM) ? "yes" : "no",
             (info.flags & KSU_GET_INFO_FLAG_LATE_LOAD) ? "yes" : "no");
    out += line;
    if (!(info.flags & KSU_GET_INFO_FLAG_MANAGER)) {
        out += "   -> the kernel answered but does NOT consider this app the manager: the signature the "
               "kernel was built to trust differs from this app's, or the scan has not found this app yet.\n";
    } else if (info.uapi_version != KERNEL_SU_UAPI_VERSION) {
        out += "   -> manager and kernel disagree on the protocol version.\n";
    } else {
        out += "   -> the link works.\n";
    }
    return out;
}

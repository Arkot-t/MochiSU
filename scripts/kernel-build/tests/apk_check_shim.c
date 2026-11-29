// User-space shim: compiles the REAL kernel signature-check code (kernel_part.inc, extracted from a
// driver's manager/apk_sign.c by test_apk_signature_check.py) and runs it on an APK file.
#define _GNU_SOURCE
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <stdint.h>
#include <stdbool.h>
#include <limits.h>
#include <unistd.h>
#include <fcntl.h>
#include <sys/types.h>
#include <openssl/evp.h>

typedef uint8_t u8; typedef uint16_t u16; typedef uint32_t u32; typedef uint64_t u64;
#define SEEK_END 2
#define GFP_KERNEL 0
#define SHA256_DIGEST_SIZE 32
#define unlikely(x) (x)
#define pr_info(...) do { printf("  [kernel pr_info] " __VA_ARGS__); } while (0)
#define pr_err(...)  do { printf("  [kernel pr_err ] " __VA_ARGS__); } while (0)
struct file { int fd; };
#define IS_ERR(p) ((p) == NULL)
static struct file *ksu_filp_open_nonotify(const char *path, int flags, ...) {
    int fd = open(path, O_RDONLY); if (fd < 0) return NULL;
    struct file *f = malloc(sizeof *f); f->fd = fd; return f;
}
static void filp_close(struct file *f, void *id) { close(f->fd); free(f); }
static loff_t generic_file_llseek(struct file *f, loff_t off, int whence) { return lseek(f->fd, off, whence); }
static ssize_t kernel_read(struct file *f, void *buf, size_t n, loff_t *pos) {
    ssize_t r = pread(f->fd, buf, n, *pos); if (r > 0) *pos += r; return r;
}
/* The legacy driver reads through ksu_kernel_read_compat() (see kernel-legacy/compat/kernel_compat.h),
 * which is what makes the same code work on 4.9 and on 5.x kernels. In user space both are pread(). */
ssize_t ksu_kernel_read_compat(struct file *f, void *buf, size_t n, loff_t *pos) {
    return kernel_read(f, buf, n, pos);
}
static void *kmalloc(size_t n, int f) { return malloc(n); }
static void kfree(void *p) { free(p); }
static void *kvmalloc(size_t n, int f) { return malloc(n); }
static void kvfree(void *p) { free(p); }
static void bin2hex(char *dst, const unsigned char *src, size_t n) {
    static const char h[] = "0123456789abcdef"; for (size_t i = 0; i < n; i++) { *dst++ = h[src[i] >> 4]; *dst++ = h[src[i] & 15]; } }
static int ksu_sha256(const unsigned char *d, unsigned int n, unsigned char *out) {
    unsigned int l = 0; EVP_MD_CTX *c = EVP_MD_CTX_new();
    EVP_DigestInit_ex(c, EVP_sha256(), NULL); EVP_DigestUpdate(c, d, n); EVP_DigestFinal_ex(c, out, &l); EVP_MD_CTX_free(c); return 0; }

#include "kernel_part.inc"

int main(int argc, char **argv) {
    if (argc != 4) { fprintf(stderr, "usage: %s apk size sha256\n", argv[0]); return 2; }
    unsigned size = (unsigned) strtoul(argv[2], NULL, 0);
    printf("checking %s with expected size=%u hash=%.16s...\n", argv[1], size, argv[3]);
    bool ok = check_v2_signature(argv[1], size, argv[3]);
    printf("RESULT is_manager = %d\n", ok);
    return ok ? 0 : 1;
}

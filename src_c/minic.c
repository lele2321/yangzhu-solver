/* 极简 libc：给无 libc 的 .so 用（mmap 分配 + 系统调用） */
#include <stddef.h>
#include <stdint.h>

static long sc6(long n, long a0, long a1, long a2, long a3, long a4, long a5) {
    register long x8 __asm__("x8") = n;
    register long x0 __asm__("x0") = a0;
    register long x1 __asm__("x1") = a1;
    register long x2 __asm__("x2") = a2;
    register long x3 __asm__("x3") = a3;
    register long x4 __asm__("x4") = a4;
    register long x5 __asm__("x5") = a5;
    __asm__ volatile("svc #0" : "+r"(x0) : "r"(x8), "r"(x1), "r"(x2), "r"(x3), "r"(x4), "r"(x5) : "memory");
    return x0;
}

static void *sys_mmap(size_t len) {
    /* PROT_READ|PROT_WRITE = 3, MAP_PRIVATE|MAP_ANONYMOUS = 0x22 */
    long r = sc6(222, 0, (long) len, 3, 0x22, -1, 0);
    if (r < 0 && r > -4096) return NULL;
    return (void *) r;
}
static void sys_munmap(void *p, size_t len) { sc6(215, (long) p, (long) len, 0, 0, 0, 0); }

typedef struct { size_t len; } hdr;

void *malloc(size_t n) {
    if (n == 0) n = 1;
    size_t total = (n + 15 + sizeof(hdr)) & ~(size_t) 15;
    hdr *h = (hdr *) sys_mmap(total);
    if (!h) return NULL;
    h->len = total;
    return (void *) (h + 1);
}
void *calloc(size_t a, size_t b) {
    size_t n = a * b;
    void *p = malloc(n);
    if (p) { unsigned char *q = (unsigned char *) p; for (size_t i = 0; i < n; i++) q[i] = 0; }
    return p;
}
void free(void *p) {
    if (!p) return;
    hdr *h = ((hdr *) p) - 1;
    sys_munmap(h, h->len);
}
void *memcpy(void *d, const void *s, size_t n) {
    unsigned char *a = (unsigned char *) d; const unsigned char *b = (const unsigned char *) s;
    for (size_t i = 0; i < n; i++) a[i] = b[i];
    return d;
}
void *memmove(void *d, const void *s, size_t n) {
    unsigned char *a = (unsigned char *) d; const unsigned char *b = (const unsigned char *) s;
    if (a < b) { for (size_t i = 0; i < n; i++) a[i] = b[i]; }
    else { for (size_t i = n; i > 0; i--) a[i - 1] = b[i - 1]; }
    return d;
}
void *memset(void *d, int c, size_t n) {
    unsigned char *a = (unsigned char *) d;
    for (size_t i = 0; i < n; i++) a[i] = (unsigned char) c;
    return d;
}
int memcmp(const void *a, const void *b, size_t n) {
    const unsigned char *x = (const unsigned char *) a, *y = (const unsigned char *) b;
    for (size_t i = 0; i < n; i++) if (x[i] != y[i]) return x[i] < y[i] ? -1 : 1;
    return 0;
}
int clock_gettime(int clk, void *ts) {
    long r = sc6(113, clk, (long) ts, 0, 0, 0, 0);
    return (int) r;
}
int __clock_gettime64(int clk, void *ts) { return clock_gettime(clk, ts); }

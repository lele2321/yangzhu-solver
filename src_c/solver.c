// 羊了个羊 大世界牌面 —— 高速 DFS 求解器（复刻 worldflow/solver.py 的算法，修复 undo 哈希）
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <stdint.h>
#include <time.h>
#include <pthread.h>

#define MAXN 512
#define MAXK 32

static int n, nk;
static int kind[MAXN], layer_[MAXN], rol[MAXN], row_[MAXN];
static int *unlocks[MAXN], *blockers[MAXN];
static int nunlock[MAXN], nblock[MAXN];
static double staticScore[MAXN];
static uint32_t unlockHash[MAXN];

static uint8_t alive[MAXN];
static int blocked[MAXN], slots[MAXK], slotTotal, left, cntKind[MAXK];
static int freeArr[MAXN], freePos[MAXN], freeSize;
static uint64_t zCard[MAXN], zSlot[MAXK][3], hash_;
static int path[MAXN], pathLen, minLeft;
static int bestPath[MAXN], bestLen;
static int finalSteps[MAXN], finalLen;
static long long nodes;
static long long nodeBudget = 100000000LL;
static double deadline_, roundDeadline;
static int aborted, randomized;
static double jitter;

/* ---------- 共享：结果 / 终止标志 ---------- */
static volatile int g_found = 0;
static volatile int g_exhausted = 0;
static int g_sol[MAXN], g_sol_len = 0, g_sol_tid = -1;
static long long g_sol_nodes = 0;
static double g_sol_time = 0.0, g_sol_jitter = 0.0, g_t0 = 0.0;
static pthread_mutex_t g_lock = PTHREAD_MUTEX_INITIALIZER;

static inline double now_sec(void) {
    struct timespec ts; clock_gettime(CLOCK_MONOTONIC, &ts);
    return ts.tv_sec + ts.tv_nsec * 1e-9;
}
static uint64_t rngState = 0x5EEDBEEF12345678ULL;
static inline uint64_t rng64(void) {
    uint64_t x = rngState;
    x ^= x >> 12; x ^= x << 25; x ^= x >> 27;
    rngState = x;
    return x * 2685821657736338717ULL;
}
static inline double rngd(void) { return (rng64() >> 11) * (1.0 / 9007199254740992.0); }

static inline void addFree(int x) { freePos[x] = freeSize; freeArr[freeSize++] = x; }
static inline void removeFree(int x) {
    int p = freePos[x]; int last = freeArr[--freeSize];
    freeArr[p] = last; freePos[last] = p;
}

static void reset_state(void) {
    freeSize = 0; slotTotal = 0; left = n; pathLen = 0;
    memset(cntKind, 0, sizeof(int) * nk);
    memset(slots, 0, sizeof(int) * nk);
    uint64_t h = 0;
    for (int k = 0; k < nk; k++) h ^= zSlot[k][0];
    for (int i = 0; i < n; i++) {
        alive[i] = 1; blocked[i] = nblock[i]; cntKind[kind[i]]++;
        if (blocked[i] == 0) addFree(i);
        h ^= zCard[i];
    }
    hash_ = h;
}

static int apply(int c) {
    int k = kind[c];
    alive[c] = 0; left--; cntKind[k]--;
    removeFree(c);
    hash_ ^= zCard[c];
    for (int t = 0; t < nunlock[c]; t++) {
        int j = unlocks[c][t];
        if (--blocked[j] == 0 && alive[j]) addFree(j);
    }
    int old = slots[k]; int nv = (old == 2) ? 0 : old + 1;
    hash_ ^= zSlot[k][old] ^ zSlot[k][nv];
    slots[k] = nv;
    slotTotal += 1 - (nv == 0 ? 3 : 0);
    return old;
}
static void undo(int c, int old) {
    int k = kind[c];
    int nv = slots[k];
    slotTotal -= 1 - (nv == 0 ? 3 : 0);
    hash_ ^= zCard[c];
    hash_ ^= zSlot[k][nv] ^ zSlot[k][old];
    slots[k] = old;
    for (int t = 0; t < nunlock[c]; t++) {
        int j = unlocks[c][t];
        if (++blocked[j] == 1) removeFree(j);
    }
    addFree(c); alive[c] = 1; left++; cntKind[k]++;
}

static int candC[MAXN]; static int candS[MAXN];
static int candidates(void) {
    if (freeSize == 0) return 0;
    int freeKind[MAXK]; memset(freeKind, 0, sizeof(int) * nk);
    for (int t = 0; t < freeSize; t++) freeKind[kind[freeArr[t]]]++;
    int mustClear = slotTotal >= 6;
    // 安全步：有可立刻凑满 3 张的牌时，只走这种牌
    int anyComplete = 0;
    for (int t = 0; t < freeSize; t++) {
        if (slots[kind[freeArr[t]]] == 2) { anyComplete = 1; break; }
    }
    int m = 0;
    for (int t = 0; t < freeSize; t++) {
        int c = freeArr[t]; int k = kind[c]; int v = slots[k];
        if (anyComplete && v != 2) continue;
        int s;
        if (v == 2) s = 1000000;
        else if (v == 1) s = 1200;
        else { if (mustClear) continue; s = 0; }
        /* staticScore removed */
        /* cntKind bonus removed */
        /* freeKind bonus removed */
        if (randomized && jitter > 0) s += (int) (rngd() * (jitter + 1.0));
        candC[m] = c; candS[m] = s; m++;
    }
    // 廉价支配规则：同种类且解锁集合相同的可选牌只留一张
    int mm = 0;
    for (int i = 0; i < m; i++) {
        int c = candC[i]; int dup = 0;
        for (int q = 0; q < mm; q++) {
            int c2 = candC[q];
            if (kind[c] == kind[c2] && unlockHash[c] == unlockHash[c2] &&
                nunlock[c] == nunlock[c2] &&
                memcmp(unlocks[c], unlocks[c2], sizeof(int) * nunlock[c]) == 0) {
                dup = 1; break;
            }
        }
        if (!dup) { candC[mm] = c; candS[mm] = candS[i]; mm++; }
    }
    m = mm;
    // 与 Java 版排序一致：按 (score, idx) 降序（同分时牌号大的优先）
    for (int i = 1; i < m; i++) {
        int sv = candS[i]; int iv = candC[i]; int j = i - 1;
        long long kv = ((long long) sv << 20) | iv;
        while (j >= 0) {
            long long k2 = ((long long) candS[j] << 20) | candC[j];
            if (k2 >= kv) break;
            candS[j+1] = candS[j]; candC[j+1] = candC[j]; j--;
        }
        candS[j+1] = sv; candC[j+1] = iv;
    }
    return m;
}

/* ---------------- failed set (open addressing) ---------------- */
typedef struct { uint64_t *tab; size_t cap; size_t sz; } USet;
static USet failed;
static size_t SET_MAX_CAP = (size_t)1 << 26;   /* 134M entries ~ 1GB */

static int set_oom = 0;
static void set_init(size_t cap) {
    int n = 1; while ((size_t)n < cap && n < (1 << 30)) n <<= 1;
    failed.cap = n; failed.sz = 0;
    failed.tab = calloc(failed.cap, sizeof(uint64_t));
    if (!failed.tab) { failed.cap = 0; set_oom = 1; }
}
static inline size_t set_idx(uint64_t x) {
    return (size_t)((x ^ (x >> 32)) & (failed.cap - 1));
}
static int set_contains(uint64_t x) {
    if (failed.cap == 0) return 0;
    if (x == 0) x = 0x9e3779b97f4a7c15ULL;
    size_t i = set_idx(x);
    while (1) {
        uint64_t v = failed.tab[i];
        if (v == 0) return 0;
        if (v == x) return 1;
        i = (i + 1) & (failed.cap - 1);
    }
}
static void set_grow(void) {
    uint64_t *old = failed.tab; size_t oldcap = failed.cap;
    if (failed.cap * 2 > SET_MAX_CAP) return;   /* 停增，避免 OOM */
    size_t ncap = failed.cap * 2;
    failed.tab = calloc(ncap, sizeof(uint64_t));
    if (!failed.tab) { failed.tab = old; set_oom = 1; return; }
    failed.cap = ncap; failed.sz = 0;
    for (size_t i = 0; i < oldcap; i++)
        if (old[i]) {
            uint64_t x = old[i]; size_t j = set_idx(x);
            while (failed.tab[j]) j = (j + 1) & (failed.cap - 1);
            failed.tab[j] = x; failed.sz++;
        }
    free(old);
}
static void set_add(uint64_t x) {
    if (failed.cap == 0 || set_oom) return;
    if (x == 0) x = 0x9e3779b97f4a7c15ULL;
    if (failed.sz * 2 >= failed.cap) {
        size_t before = failed.cap; set_grow();
        if (failed.cap == before) return;  /* 达到上限：不再增长 */
    }
    size_t i = set_idx(x);
    while (1) {
        uint64_t v = failed.tab[i];
        if (v == 0) { failed.tab[i] = x; failed.sz++; return; }
        if (v == x) return;
        i = (i + 1) & (failed.cap - 1);
    }
}


static int dfs(void) {
    if (set_oom) { aborted = 1; return 0; }
    if (left == 0) return 1;
    if (++nodes > nodeBudget) { aborted = 1; return 0; }
    if ((nodes & 0x3FF) == 0) {
        if (now_sec() > roundDeadline || g_found || g_exhausted) { aborted = 1; return 0; }
    }
    if (set_contains(hash_)) return 0;
    if (left < minLeft) { minLeft = left; bestLen = pathLen; memcpy(bestPath, path, pathLen * sizeof(int)); }
    int m = candidates();
    if (m == 0) { set_add(hash_); return 0; }
    int localC[MAXN]; memcpy(localC, candC, m * sizeof(int));
    for (int t = 0; t < m; t++) {
        int c = localC[t]; int k = kind[c];
        if (slotTotal >= 6 && slots[k] != 2) continue;
        int old = slots[k];
        apply(c); path[pathLen++] = c;
        int ok;
        if (left == 0) ok = 1;
        else if (slotTotal >= 7) ok = 0;
        else {
            int sc = slots[k];
            if (sc != 0 && cntKind[k] < 3 - sc) ok = 0;
            else ok = dfs();
        }
        if (ok) return 1;
        pathLen--; undo(c, old);
        if (aborted) return 0;
    }
    set_add(hash_);
    return 0;
}

static int greedy(void) {
    while (left > 0) {
        int m = candidates();
        if (m == 0) return 0;
        int c = candC[0];
        apply(c); path[pathLen++] = c;
        if (slotTotal >= 7 && left > 0) return 0;
    }
    return 1;
}


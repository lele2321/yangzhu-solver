/* 羊了个羊 大世界牌面求解器 —— 命令行入口（C 核心版） */
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#include "solver.c"

static int read_board(const char *path) {
    FILE *f = fopen(path, "r");
    if (!f) { perror("open"); return -1; }
    char line[256];
    n = 0;
    while (fgets(line, sizeof line, f)) {
        int a, b, c, d;
        if (sscanf(line, "%d,%d,%d,%d", &a, &b, &c, &d) == 4) {
            if (n >= MAXN) { fclose(f); return -1; }
            kind[n] = a; layer_[n] = b; rol[n] = c; row_[n] = d; n++;
        }
    }
    fclose(f);
    if (n <= 0) return -1;
    nk = 0;
    for (int i = 0; i < n; i++) if (kind[i] + 1 > nk) nk = kind[i] + 1;
    if (nk > MAXK) return -1;
    return 0;
}

static int setup_graph(void) {
    for (int i = 0; i < n; i++) { nblock[i] = 0; nunlock[i] = 0; }
    for (int i = 0; i < n; i++) {
        for (int j = 0; j < n; j++) {
            if (layer_[j] > layer_[i] && abs(rol[i] - rol[j]) * 8 < 60 &&
                abs(row_[i] - row_[j]) * 8 < 60) {
                nblock[i]++; nunlock[j]++;
            }
        }
    }
    for (int i = 0; i < n; i++) {
        blockers[i] = nblock[i] ? (int *) malloc(sizeof(int) * (size_t) nblock[i]) : NULL;
        unlocks[i] = nunlock[i] ? (int *) malloc(sizeof(int) * (size_t) nunlock[i]) : NULL;
        if ((nblock[i] && !blockers[i]) || (nunlock[i] && !unlocks[i])) return -1;
    }
    int bcnt[MAXN], ucnt[MAXN];
    for (int i = 0; i < n; i++) { bcnt[i] = 0; ucnt[i] = 0; }
    for (int i = 0; i < n; i++) {
        for (int j = 0; j < n; j++) {
            if (layer_[j] > layer_[i] && abs(rol[i] - rol[j]) * 8 < 60 &&
                abs(row_[i] - row_[j]) * 8 < 60) {
                blockers[i][bcnt[i]++] = j;
                unlocks[j][ucnt[j]++] = i;
            }
        }
    }
    for (int i = 0; i < n; i++) {
        uint32_t h = 2166136261u;
        for (int u = 0; u < nunlock[i]; u++) {
            h ^= (uint32_t) unlocks[i][u];
            h *= 16777619u;
        }
        unlockHash[i] = h ? h : 1u;
        staticScore[i] = 0.0;
    }
    rngState = 0x5EEDBEEFULL;
    for (int i = 0; i < n; i++) zCard[i] = rng64();
    for (int k = 0; k < nk; k++) for (int v = 0; v < 3; v++) zSlot[k][v] = rng64();
    return 0;
}

int main(int argc, char **argv) {
    if (argc < 2) {
        fprintf(stderr, "usage: %s board.csv [timeout_ms=15000] [restarts=1]\n", argv[0]);
        return 1;
    }
    long long timeout_ms = argc > 2 ? atoll(argv[2]) : 15000;
    int restarts = argc > 3 ? atoi(argv[3]) : 1;
    if (timeout_ms <= 0) timeout_ms = 15000;
    if (restarts < 1) restarts = 1;
    if (restarts > 32) restarts = 32;
    if (read_board(argv[1]) != 0) { fprintf(stderr, "bad board\n"); return 1; }
    if (setup_graph() != 0) { fprintf(stderr, "graph oom\n"); return 1; }

    double timeout = (double) timeout_ms / 1000.0;
    double t0 = now_sec();
    deadline_ = t0 + timeout;
    nodeBudget = 500000000LL;
    SET_MAX_CAP = (size_t) 1 << 26;
    set_init((size_t) 1 << 22);

    int solved = 0;
    minLeft = n; bestLen = 0;
    nodes = 0; aborted = 0; randomized = 0; jitter = 0.0;
    reset_state();
    if (greedy()) {
        solved = 1;
    } else {
        for (int rd = 0; rd < restarts && !solved; rd++) {
            if (set_oom) { aborted = 1; break; }
            double now = now_sec();
            double rem = deadline_ - now;
            if (rem <= 0.0) break;
            double slice = (rd == restarts - 1) ? rem : rem / (double)(restarts - rd);
            roundDeadline = now + slice;
            reset_state();
            randomized = rd > 0;
            jitter = rd == 0 ? 0.0 : 700.0 * (double) rd;
            nodes = 0; aborted = 0;
            if (dfs()) solved = 1;
            else if (!aborted) { g_exhausted = 1; break; }
        }
    }
    double elapsed = (now_sec() - t0) * 1000.0;
    printf("%s steps=%d nodes=%lld elapsed=%.0fms exhausted=%d\n",
           solved ? "SOLVED" : "NOT_SOLVED", solved ? pathLen : 0, nodes, elapsed, g_exhausted);
    if (solved) {
        for (int i = 0; i < pathLen; i++) printf("%s%d", i ? "," : "", path[i]);
        printf("\n");
    }
    return solved ? 0 : 2;
}

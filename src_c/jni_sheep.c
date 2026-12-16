#include <jni.h>
#include <stdlib.h>
#include <string.h>

#define main sheep_solver_cli_main
#include "solver.c"
#undef main

static int g_graph_n = 0;

static void free_graph(void) {
    for (int i = 0; i < g_graph_n; i++) {
        free(unlocks[i]);
        unlocks[i] = NULL;
        free(blockers[i]);
        blockers[i] = NULL;
    }
    g_graph_n = 0;
}

static int setup_graph(const jint *t, const jint *l, const jint *c, const jint *r, int count) {
    if (count <= 0 || count > MAXN) return -1;
    free_graph();
    n = count;
    int maxk = 0;
    for (int i = 0; i < n; i++) {
        kind[i] = t[i];
        layer_[i] = l[i];
        rol[i] = c[i];
        row_[i] = r[i];
        if (t[i] + 1 > maxk) maxk = t[i] + 1;
        if (t[i] < 0) return -1;
    }
    if (maxk > MAXK) return -1;
    nk = maxk;
    for (int i = 0; i < n; i++) {
        nblock[i] = 0;
        nunlock[i] = 0;
    }
    for (int i = 0; i < n; i++) {
        for (int j = 0; j < n; j++) {
            if (layer_[j] > layer_[i] && abs(rol[i] - rol[j]) * 8 < 60 &&
                abs(row_[i] - row_[j]) * 8 < 60) {
                nblock[i]++;
                nunlock[j]++;
            }
        }
    }
    for (int i = 0; i < n; i++) {
        blockers[i] = nblock[i] ? (int *) malloc(sizeof(int) * (size_t) nblock[i]) : NULL;
        unlocks[i] = nunlock[i] ? (int *) malloc(sizeof(int) * (size_t) nunlock[i]) : NULL;
        if ((nblock[i] && !blockers[i]) || (nunlock[i] && !unlocks[i])) return -1;
    }
    int bcnt[MAXN], ucnt[MAXN];
    for (int i = 0; i < n; i++) {
        bcnt[i] = 0;
        ucnt[i] = 0;
    }
    for (int i = 0; i < n; i++) {
        for (int j = 0; j < n; j++) {
            if (layer_[j] > layer_[i] && abs(rol[i] - rol[j]) * 8 < 60 &&
                abs(row_[i] - row_[j]) * 8 < 60) {
                blockers[i][bcnt[i]++] = j;
                unlocks[j][ucnt[j]++] = i;
            }
        }
    }
    g_graph_n = n;
    for (int i = 0; i < n; i++) {
        uint32_t h = 2166136261u;
        for (int u = 0; u < nunlock[i]; u++) {
            h ^= (uint32_t) unlocks[i][u];
            h *= 16777619u;
        }
        unlockHash[i] = h ? h : 1u;
    }
    for (int i = 0; i < n; i++) {
        staticScore[i] = 0.0;
    }
    rngState = 0x5EEDBEEFULL;
    for (int i = 0; i < n; i++) zCard[i] = rng64();
    for (int k = 0; k < nk; k++) {
        for (int v = 0; v < 3; v++) zSlot[k][v] = rng64();
    }
    return 0;
}

JNIEXPORT jintArray JNICALL Java_com_lc_sheepassist_NativeSheep_solveNative(
        JNIEnv *env, jclass cls, jintArray jt, jintArray jl, jintArray jc, jintArray jr,
        jint slotLimit, jlong timeoutMs, jint restarts, jlongArray jstats) {
    (void) cls;
    jsize cnt = (*env)->GetArrayLength(env, jt);
    if (cnt <= 0 || cnt > MAXN) return NULL;
    if ((*env)->GetArrayLength(env, jl) != cnt || (*env)->GetArrayLength(env, jc) != cnt ||
        (*env)->GetArrayLength(env, jr) != cnt) {
        return NULL;
    }
    jint *t = (*env)->GetIntArrayElements(env, jt, NULL);
    jint *l = (*env)->GetIntArrayElements(env, jl, NULL);
    jint *c = (*env)->GetIntArrayElements(env, jc, NULL);
    jint *r = (*env)->GetIntArrayElements(env, jr, NULL);
    if (!t || !l || !c || !r) {
        if (t) (*env)->ReleaseIntArrayElements(env, jt, t, JNI_ABORT);
        if (l) (*env)->ReleaseIntArrayElements(env, jl, l, JNI_ABORT);
        if (c) (*env)->ReleaseIntArrayElements(env, jc, c, JNI_ABORT);
        if (r) (*env)->ReleaseIntArrayElements(env, jr, r, JNI_ABORT);
        return NULL;
    }
    int rc = setup_graph(t, l, c, r, (int) cnt);
    (*env)->ReleaseIntArrayElements(env, jt, t, JNI_ABORT);
    (*env)->ReleaseIntArrayElements(env, jl, l, JNI_ABORT);
    (*env)->ReleaseIntArrayElements(env, jc, c, JNI_ABORT);
    (*env)->ReleaseIntArrayElements(env, jr, r, JNI_ABORT);
    if (rc != 0) return NULL;

    if (slotLimit < 1) slotLimit = 7;
    double timeout = (double) timeoutMs / 1000.0;
    if (timeout <= 0.0) timeout = 0.001;

    g_found = 0;
    g_exhausted = 0;
    g_sol_len = 0;
    g_sol_tid = -1;
    double t0 = now_sec();
    deadline_ = t0 + timeout;
    nodeBudget = 500000000LL;
    SET_MAX_CAP = (size_t) 1 << 26;
    if (failed.tab) {
        free(failed.tab);
        failed.tab = NULL;
    }
    failed.cap = 0;
    failed.sz = 0;
    set_oom = 0;
    set_init((size_t) 1 << 22);

    int rounds = restarts < 1 ? 1 : restarts;
    if (rounds > 32) rounds = 32;
    int solved = 0;

    minLeft = n;
    bestLen = 0;
    nodes = 0;
    aborted = 0;
    randomized = 0;
    jitter = 0.0;
    reset_state();
    if (greedy()) {
        solved = 1;
    } else {
        for (int rd = 0; rd < rounds && !solved; rd++) {
            if (set_oom) {
                aborted = 1;
                break;
            }
            double now = now_sec();
            double rem = deadline_ - now;
            if (rem <= 0.0) break;
            double slice = (rd == rounds - 1) ? rem : rem / (double) (rounds - rd);
            roundDeadline = now + slice;
            reset_state();
            randomized = rd > 0;
            jitter = rd == 0 ? 0.0 : 700.0 * (double) rd;
            nodes = 0;
            aborted = 0;
            if (dfs()) {
                solved = 1;
            } else if (!aborted) {
                g_exhausted = 1;
                break;
            }
        }
    }

    double elapsed = (now_sec() - t0) * 1000.0;
    jlong stats[4];
    stats[0] = (jlong) nodes;
    stats[1] = (jlong) (elapsed + 0.5);
    stats[2] = g_exhausted ? 1 : 0;
    stats[3] = solved ? 1 : 0;
    if (jstats && (*env)->GetArrayLength(env, jstats) >= 4) {
        (*env)->SetLongArrayRegion(env, jstats, 0, 4, stats);
    }
    if (!solved) return NULL;

    jintArray out = (*env)->NewIntArray(env, pathLen);
    if (out) {
        (*env)->SetIntArrayRegion(env, out, 0, pathLen, (const jint *) path);
    }
    return out;
}

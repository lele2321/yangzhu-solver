package com.yangyang.pass.core;

import java.lang.reflect.Array;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public final class SheepSolver {
    public static final int DEFAULT_RESTARTS = 1;
    public static final int DEFAULT_SLOT_LIMIT = 7;
    public static final long DEFAULT_TIMEOUT_MS = 60000;
    public static final int SCALE = 8;
    public static final int WIDTH = 60;

    private SheepSolver() {
    }

    public static final class Result {
        public final int[] bestSteps;
        public final long elapsedMs;
        public final boolean exhausted;
        public final long nodes;
        public final boolean solved;
        public final int[] steps;

        public Result(boolean z, int[] iArr, long j, long j2, boolean z2, int[] iArr2) {
            this.solved = z;
            this.steps = iArr;
            this.nodes = j;
            this.elapsedMs = j2;
            this.exhausted = z2;
            this.bestSteps = iArr2;
        }

        public String toString() {
            StringBuilder sb = new StringBuilder();
            sb.append(this.solved ? "解出" : this.exhausted ? "确认无解" : "未定（超预算）");
            sb.append(" 步数=");
            sb.append(this.steps.length);
            sb.append(" 节点=");
            sb.append(this.nodes);
            sb.append(" 耗时=");
            sb.append(this.elapsedMs);
            sb.append("ms");
            return sb.toString();
        }
    }

    public static Result solve(List<Card> list) {
        return solve(list, DEFAULT_SLOT_LIMIT, DEFAULT_TIMEOUT_MS, DEFAULT_RESTARTS);
    }

    public static Result solve(List<Card> list, int i, long j, int i2) {
        return solve(list, i, j, i2, System.nanoTime() * (-7046029254386353131L));
    }

    public static Result solve(List<Card> list, int i, long j, int i2, long j2) {
        int size = list.size();
        int[] iArr = new int[size];
        int[] iArr2 = new int[size];
        int[] iArr3 = new int[size];
        int[] iArr4 = new int[size];
        for (int i3 = 0; i3 < size; i3++) {
            Card card = list.get(i3);
            iArr[i3] = card.getType();
            iArr2[i3] = card.getLayerNum();
            iArr3[i3] = card.getRolNum();
            iArr4[i3] = card.getRowNum();
        }
        return solveRaw(iArr, iArr2, iArr3, iArr4, i, j, i2, j2);
    }

    public static Result solveRaw(int[] iArr, int[] iArr2, int[] iArr3, int[] iArr4, int i, long j, int i2) {
        return solveRaw(iArr, iArr2, iArr3, iArr4, i, j, i2, 1592639215L);
    }

    public static Result solveRaw(int[] iArr, int[] iArr2, int[] iArr3, int[] iArr4, int i, long j, int i2, long j2) {
        int length = iArr.length;
        if (length == 0) {
            return new Result(false, new int[0], 0L, 0L, true, new int[0]);
        }
        int i3 = 0;
        for (int i4 : iArr) {
            if (i4 < 0) {
                return new Result(false, new int[0], 0L, 0L, true, new int[0]);
            }
            i3 = Math.max(i3, i4 + 1);
        }
        int[] iArr5 = new int[length];
        int[] iArr6 = new int[length];
        int[][] iArr7 = (int[][]) Array.newInstance((Class<?>) Integer.TYPE, length, 4);
        int[][] iArr8 = (int[][]) Array.newInstance((Class<?>) Integer.TYPE, length, 4);
        for (int i5 = 0; i5 < length; i5++) {
            for (int i6 = 0; i6 < length; i6++) {
                if (iArr2[i6] > iArr2[i5] && Math.abs(iArr3[i5] - iArr3[i6]) * 8 < 60 && Math.abs(iArr4[i5] - iArr4[i6]) * 8 < 60) {
                    int i7 = iArr5[i5];
                    int[] iArr9 = iArr7[i5];
                    if (i7 == iArr9.length) {
                        iArr7[i5] = Arrays.copyOf(iArr9, i7 * 2);
                    }
                    int[] iArr10 = iArr7[i5];
                    int i8 = iArr5[i5];
                    iArr5[i5] = i8 + 1;
                    iArr10[i8] = i6;
                    int i9 = iArr6[i6];
                    int[] iArr11 = iArr8[i6];
                    if (i9 == iArr11.length) {
                        iArr8[i6] = Arrays.copyOf(iArr11, i9 * 2);
                    }
                    int[] iArr12 = iArr8[i6];
                    int i10 = iArr6[i6];
                    iArr6[i6] = i10 + 1;
                    iArr12[i10] = i5;
                }
            }
        }
        int[][] iArr13 = new int[length][];
        int[][] iArr14 = new int[length][];
        for (int i11 = 0; i11 < length; i11++) {
            iArr13[i11] = Arrays.copyOf(iArr7[i11], iArr5[i11]);
            iArr14[i11] = Arrays.copyOf(iArr8[i11], iArr6[i11]);
        }
        return new Search(iArr, iArr2, i3, iArr13, iArr14, i, j, i2, j2).run();
    }

    public static Result solveParallel(List<Card> list, final int i, final long j, final int i2, int i3) {
        int size = list.size();
        if (size == 0) {
            return new Result(false, new int[0], 0L, 0L, true, new int[0]);
        }
        int[] iArr = new int[size];
        final int[] iArr2 = new int[size];
        int[] iArr3 = new int[size];
        int[] iArr4 = new int[size];
        int i4 = 0;
        for (int i5 = 0; i5 < size; i5++) {
            Card card = list.get(i5);
            iArr[i5] = card.getType();
            iArr2[i5] = card.getLayerNum();
            iArr3[i5] = card.getRolNum();
            iArr4[i5] = card.getRowNum();
            int i6 = iArr[i5];
            if (i6 < 0) {
                return new Result(false, new int[0], 0L, 0L, true, new int[0]);
            }
            i4 = Math.max(i4, i6 + 1);
        }
        int[] iArr5 = new int[size];
        int[] iArr6 = new int[size];
        int[][] iArr7 = (int[][]) Array.newInstance((Class<?>) Integer.TYPE, size, 4);
        int[][] iArr8 = (int[][]) Array.newInstance((Class<?>) Integer.TYPE, size, 4);
        for (int i7 = 0; i7 < size; i7++) {
            for (int i8 = 0; i8 < size; i8++) {
                if (iArr2[i8] > iArr2[i7] && Math.abs(iArr3[i7] - iArr3[i8]) * 8 < 60 && Math.abs(iArr4[i7] - iArr4[i8]) * 8 < 60) {
                    int i9 = iArr5[i7];
                    int[] iArr9 = iArr7[i7];
                    if (i9 == iArr9.length) {
                        iArr7[i7] = Arrays.copyOf(iArr9, i9 * 2);
                    }
                    int[] iArr10 = iArr7[i7];
                    int i10 = iArr5[i7];
                    iArr5[i7] = i10 + 1;
                    iArr10[i10] = i8;
                    int i11 = iArr6[i8];
                    int[] iArr11 = iArr8[i8];
                    if (i11 == iArr11.length) {
                        iArr8[i8] = Arrays.copyOf(iArr11, i11 * 2);
                    }
                    int[] iArr12 = iArr8[i8];
                    int i12 = iArr6[i8];
                    iArr6[i8] = i12 + 1;
                    iArr12[i12] = i7;
                }
            }
        }
        final int[][] iArr13 = new int[size][];
        final int[][] iArr14 = new int[size][];
        for (int i13 = 0; i13 < size; i13++) {
            iArr13[i13] = Arrays.copyOf(iArr7[i13], iArr5[i13]);
            iArr14[i13] = Arrays.copyOf(iArr8[i13], iArr6[i13]);
        }
        int max = Math.max(1, Math.min(i3, Runtime.getRuntime().availableProcessors()));
        final Search[] searchArr = new Search[max];
        final Result[] resultArr = new Result[max];
        final CountDownLatch countDownLatch = new CountDownLatch(max);
        final AtomicBoolean atomicBoolean = new AtomicBoolean(false);
        int i14 = 0;
        while (i14 < max) {
            final int[] iArr15 = iArr;
            final int i15 = i4;
            final int i16 = i14;
            new Thread(new Runnable() { // from class: com.yangyang.pass.core.SheepSolver$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    SheepSolver.lambda$solveParallel$0(iArr15, iArr2, i15, iArr13, iArr14, i, j, i2, i16, searchArr, resultArr, atomicBoolean, countDownLatch);
                }
            }).start();
            i14 = i16 + 1;
            iArr = iArr;
        }
        long currentTimeMillis = System.currentTimeMillis() + j + 2000;
        while (countDownLatch.getCount() > 0 && !atomicBoolean.get() && System.currentTimeMillis() <= currentTimeMillis) {
            try {
                Thread.sleep(50L);
            } catch (InterruptedException unused) {
            }
        }
        for (int i17 = 0; i17 < max; i17++) {
            Search search = searchArr[i17];
            if (search != null) {
                search.cancel();
            }
        }
        try {
            countDownLatch.await(2L, TimeUnit.SECONDS);
        } catch (InterruptedException unused2) {
        }
        Result result = null;
        for (int i18 = 0; i18 < max; i18++) {
            Result result2 = resultArr[i18];
            if (result2 != null) {
                if (result2.solved) {
                    return result2;
                }
                if (result == null || result2.bestSteps.length > result.bestSteps.length) {
                    result = result2;
                }
            }
        }
        return result != null ? result : new Result(false, new int[0], 0L, 0L, false, new int[0]);
    }

    static /* synthetic */ void lambda$solveParallel$0(int[] iArr, int[] iArr2, int i, int[][] iArr3, int[][] iArr4, int i2, long j, int i3, int i4, Search[] searchArr, Result[] resultArr, AtomicBoolean atomicBoolean, CountDownLatch countDownLatch) {
        try {
            Search search = new Search(iArr, iArr2, i, iArr3, iArr4, i2, j, i3, (i4 * (-7046029254386353131L)) + 1592639215);
            searchArr[i4] = search;
            Result run = search.run();
            resultArr[i4] = run;
            if (run.solved) {
                atomicBoolean.set(true);
            }
        } catch (Throwable unused) {
        }
        countDownLatch.countDown();
    }

    private static final class LongSet {
        private static final long ZERO = -7046029254386353131L;
        /** 按当前 Java 堆上限算安全的最大表长（grow 峰值 = 1.5*cap*8 字节），避免 OOM。 */
        private static final int MAX_TABLE = maxTable();

        private static int maxTable() {
            long max = Runtime.getRuntime().maxMemory();
            long usable = max - (48L << 20);
            if (usable < (32L << 20)) {
                usable = 32L << 20;
            }
            long c = usable / 12L;
            int cap = 1 << 16;
            int maxCap = 1 << 25;
            while (cap < maxCap && ((long) cap) * 2 <= c) {
                cap <<= 1;
            }
            return cap;
        }
        private int mask;
        private int size;
        private long[] tab;

        private static long fix(long j) {
            return j == 0 ? ZERO : j;
        }

        private static int idx(long j, int i) {
            long j2 = j ^ (j >>> 32);
            return ((int) (j2 ^ (j2 >>> 16))) & i;
        }

        LongSet(int i) {
            int i2 = 1;
            while (i2 < i) {
                i2 <<= 1;
            }
            this.tab = new long[i2];
            this.mask = i2 - 1;
        }

        boolean contains(long j) {
            long fix = fix(j);
            int idx = idx(fix, this.mask);
            while (true) {
                long j2 = this.tab[idx];
                if (j2 == 0) {
                    return false;
                }
                if (j2 == fix) {
                    return true;
                }
                idx = (idx + 1) & this.mask;
            }
        }

        void add(long j) {
            long fix = fix(j);
            long j2 = (this.size + 1) * 4;
            long[] jArr = this.tab;
            if (j2 >= ((long) jArr.length) * 3) {
                if (jArr.length >= MAX_TABLE) {
                    return;
                } else {
                    grow();
                }
            }
            int idx = idx(fix, this.mask);
            while (true) {
                long[] jArr2 = this.tab;
                long j3 = jArr2[idx];
                if (j3 == 0) {
                    jArr2[idx] = fix;
                    this.size++;
                    return;
                } else if (j3 == fix) {
                    return;
                } else {
                    idx = (idx + 1) & this.mask;
                }
            }
        }

        private void grow() {
            long[] jArr = this.tab;
            this.tab = new long[jArr.length << 1];
            this.mask = this.tab.length - 1;
            this.size = 0;
            for (long j : jArr) {
                if (j != 0) {
                    add(j);
                }
            }
        }

        void clear() {
            Arrays.fill(this.tab, 0L);
            this.size = 0;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class Search {
        private boolean aborted;
        private final boolean[] alive;
        private final int[] blocked;
        private final int[][] blockers;
        private volatile boolean cancelled;
        private final int[][] candBuf;
        private final int[] cntKind;
        private final long deadline;
        private final int[] freeArr;
        private final int[] freeKindBuf;
        private final int[] unlockHash;
        private final int[] freePos;
        private int freeSize;
        private long hash;
        private int jitter;
        private final int[] kind;
        private int left;
        private int minLeft;
        private final int n;
        private final int nKinds;
        private long nodes;
        private final int[] path;
        private int pathLen;
        private boolean randomized;
        private final int restarts;
        private final Random rnd;
        private long roundDeadline;
        private final int slotLimit;
        private int slotTotal;
        private final int[] slots;
        private final int[] staticScore;
        private final int[][] unlocks;
        private final long[] zCard;
        private final long[][] zSlot;
        private final LongSet failed = new LongSet(65536);
        private final int[] scratchC = new int[512];
        private final long[] keyBuf = new long[512];
        private int[] bestPath = new int[0];

        Search(int[] iArr, int[] iArr2, int i, int[][] iArr3, int[][] iArr4, int i2, long j, int i3, long j2) {
            this.rnd = new Random(j2);
            int length = iArr.length;
            this.n = length;
            this.nKinds = i;
            this.blockers = iArr3;
            this.unlocks = iArr4;
            this.unlockHash = new int[length];
            for (int i0 = 0; i0 < length; i0++) {
                this.unlockHash[i0] = Arrays.hashCode(iArr4[i0]);
            }
            this.kind = iArr;
            this.slotLimit = i2;
            this.restarts = Math.max(1, i3);
            this.alive = new boolean[length];
            this.blocked = new int[length];
            this.cntKind = new int[i];
            this.slots = new int[i];
            this.freeArr = new int[length];
            this.freePos = new int[length];
            this.path = new int[length];
            this.freeKindBuf = new int[i];
            this.candBuf = new int[length + 1][];
            Random random = new Random(1592639215L);
            this.zCard = new long[length];
            for (int i4 = 0; i4 < this.n; i4++) {
                this.zCard[i4] = random.nextLong();
            }
            this.zSlot = (long[][]) Array.newInstance((Class<?>) Long.TYPE, i, 3);
            for (int i5 = 0; i5 < i; i5++) {
                for (int i6 = 0; i6 < 3; i6++) {
                    this.zSlot[i5][i6] = random.nextLong();
                }
            }
            this.staticScore = new int[this.n];
            for (int i7 = 0; i7 < this.n; i7++) {
                this.staticScore[i7] = (iArr2[i7] * 2) + (iArr4[i7].length * 4);
            }
            this.deadline = System.nanoTime() + (Math.max(1L, j) * 1000000);
        }

        Result run() {
            boolean z;
            long nanoTime = System.nanoTime();
            this.minLeft = this.n;
            reset();
            if (greedy()) {
                return new Result(true, copyPath(), 0L, elapsedMs(nanoTime), true, new int[0]);
            }
            int i = this.restarts;
            int i2 = 0;
            boolean z2 = true;
            while (true) {
                if (i2 >= i) {
                    z = z2;
                    break;
                }
                reset();
                this.randomized = i2 > 0;
                this.jitter = i2 == 0 ? 0 : 700 * i2;
                this.nodes = 0L;
                this.aborted = false;
                long nanoTime2 = System.nanoTime();
                long j = this.deadline - nanoTime2;
                if (j > 0) {
                    if (i2 != i - 1) {
                        j = Math.max(j / (i - i2), 1L);
                    }
                    this.roundDeadline = nanoTime2 + j;
                    if (dfs()) {
                        return new Result(true, copyPath(), this.nodes, elapsedMs(nanoTime), true, new int[0]);
                    }
                    if (!this.aborted) {
                        z = true;
                        break;
                    }
                    i2++;
                    z2 = false;
                } else {
                    z = false;
                    break;
                }
            }
            return new Result(false, new int[0], this.nodes, elapsedMs(nanoTime), z, copyPath());
        }

        private static long elapsedMs(long j) {
            return (System.nanoTime() - j) / 1000000;
        }

        private void reset() {
            this.freeSize = 0;
            this.slotTotal = 0;
            this.left = this.n;
            this.pathLen = 0;
            Arrays.fill(this.cntKind, 0);
            Arrays.fill(this.slots, 0);
            long j = 0;
            for (int i = 0; i < this.nKinds; i++) {
                j ^= this.zSlot[i][0];
            }
            for (int i2 = 0; i2 < this.n; i2++) {
                this.alive[i2] = true;
                int[] iArr = this.blocked;
                iArr[i2] = this.blockers[i2].length;
                int[] iArr2 = this.cntKind;
                int i3 = this.kind[i2];
                iArr2[i3] = iArr2[i3] + 1;
                if (iArr[i2] == 0) {
                    addFree(i2);
                }
            }
            for (int i4 = 0; i4 < this.n; i4++) {
                j ^= this.zCard[i4];
            }
            this.hash = j;
        }

        private void addFree(int i) {
            int[] iArr = this.freePos;
            int i2 = this.freeSize;
            iArr[i] = i2;
            int[] iArr2 = this.freeArr;
            this.freeSize = i2 + 1;
            iArr2[i2] = i;
        }

        private void removeFree(int i) {
            int[] iArr = this.freePos;
            int i2 = iArr[i];
            int[] iArr2 = this.freeArr;
            int i3 = this.freeSize - 1;
            this.freeSize = i3;
            int i4 = iArr2[i3];
            iArr2[i2] = i4;
            iArr[i4] = i2;
        }

        private void apply(int i) {
            int i2 = this.kind[i];
            this.alive[i] = false;
            this.left--;
            this.cntKind[i2] = this.cntKind[i2] - 1;
            removeFree(i);
            this.hash ^= this.zCard[i];
            for (int i3 : this.unlocks[i]) {
                int[] iArr = this.blocked;
                int i4 = iArr[i3] - 1;
                iArr[i3] = i4;
                if (i4 == 0 && this.alive[i3]) {
                    addFree(i3);
                }
            }
            int[] iArr2 = this.slots;
            int i5 = iArr2[i2];
            int i6 = i5 == 2 ? 0 : i5 + 1;
            long j = this.hash;
            long[] jArr = this.zSlot[i2];
            this.hash = j ^ (jArr[i5] ^ jArr[i6]);
            iArr2[i2] = i6;
            this.slotTotal += 1 - (i6 == 0 ? 3 : 0);
        }

        private void undo(int i, int i2) {
            int i3 = this.kind[i];
            int[] iArr = this.slots;
            int i4 = iArr[i3];
            this.slotTotal -= 1 - (i4 == 0 ? 3 : 0);
            long j = this.hash ^ this.zCard[i];
            long[] jArr = this.zSlot[i3];
            this.hash = (jArr[i2] ^ jArr[i4]) ^ j;
            iArr[i3] = i2;
            for (int i5 : this.unlocks[i]) {
                int[] iArr2 = this.blocked;
                int i6 = iArr2[i5] + 1;
                iArr2[i5] = i6;
                if (i6 == 1) {
                    removeFree(i5);
                }
            }
            addFree(i);
            this.alive[i] = true;
            this.left++;
            int[] iArr3 = this.cntKind;
            iArr3[i3] = iArr3[i3] + 1;
        }

        private boolean greedy() {
            while (this.left > 0) {
                int pickBest = pickBest();
                if (pickBest < 0) {
                    return false;
                }
                apply(pickBest);
                int[] iArr = this.path;
                int i = this.pathLen;
                this.pathLen = i + 1;
                iArr[i] = pickBest;
                if (this.slotTotal >= this.slotLimit && this.left > 0) {
                    return false;
                }
            }
            return true;
        }

        private int pickBest() {
            if (candidates() == 0) {
                return -1;
            }
            return this.scratchC[0];
        }

        private int candidates() {
            if (this.freeSize == 0) {
                return 0;
            }
            int[] iArr = this.freeKindBuf;
            Arrays.fill(iArr, 0);
            for (int i2 = 0; i2 < this.freeSize; i2++) {
                int i3 = this.kind[this.freeArr[i2]];
                iArr[i3] = iArr[i3] + 1;
            }
            boolean z = this.slotTotal >= this.slotLimit - 1;
            // 安全步：有能立刻凑满 3 张的可拿牌时，只走这种牌（免费腾槽位，不影响其余步）
            boolean anyComplete = false;
            for (int i5 = 0; i5 < this.freeSize; i5++) {
                int i6 = this.freeArr[i5];
                if (this.slots[this.kind[i6]] == 2) {
                    anyComplete = true;
                    break;
                }
            }
            int n = 0;
            for (int i5 = 0; i5 < this.freeSize; i5++) {
                int i6 = this.freeArr[i5];
                int i7 = this.kind[i6];
                int i8 = this.slots[i7];
                if (anyComplete && i8 != 2) {
                    continue;
                }
                int d;
                if (i8 == 2) {
                    d = 1000000;
                } else if (i8 == 1) {
                    d = 1200;
                } else {
                    if (z) {
                        continue;
                    }
                    d = 0;
                }
                int score = d + this.staticScore[i6];
                if (this.cntKind[i7] <= 3) {
                    score += 250;
                }
                if (iArr[i7] >= 3) {
                    score += 400;
                }
                if (this.randomized && this.jitter > 0) {
                    score += this.rnd.nextInt(this.jitter + 1);
                }
                this.keyBuf[n] = (((long) score) << 20) | i6;
                n++;
            }
            // 廉价支配规则：同种类且解锁集合相同的可选牌只留一张（用预计算哈希快速比较）
            int m = 0;
            for (int t = 0; t < n; t++) {
                int idx = (int) (this.keyBuf[t] & 0xFFFFF);
                boolean dup = false;
                for (int q = 0; q < m; q++) {
                    int idx2 = (int) (this.keyBuf[q] & 0xFFFFF);
                    if (this.kind[idx] == this.kind[idx2] && this.unlockHash[idx] == this.unlockHash[idx2]
                            && Arrays.equals(this.unlocks[idx], this.unlocks[idx2])) {
                        dup = true;
                        break;
                    }
                }
                if (!dup) {
                    this.keyBuf[m] = this.keyBuf[t];
                    m++;
                }
            }
            n = m;
            Arrays.sort(this.keyBuf, 0, n);
            for (int t = 0; t < n; t++) {
                this.scratchC[t] = (int) (this.keyBuf[n - 1 - t] & 0xFFFFF);
            }
            return n;
        }

        private boolean dfs() {
            boolean dfs;
            if (this.left == 0) {
                return true;
            }
            long j = this.nodes + 1;
            this.nodes = j;
            if (j > 500000000) {
                this.aborted = true;
                return false;
            }
            if ((j & 1023) == 0 && (this.cancelled || System.nanoTime() > this.roundDeadline)) {
                this.aborted = true;
                return false;
            }
            long j2 = this.hash;
            if (this.failed.contains(j2)) {
                return false;
            }
            int i = this.left;
            if (i < this.minLeft) {
                this.minLeft = i;
                this.bestPath = copyPath();
            }
            int candidates = candidates();
            if (candidates == 0) {
                this.failed.add(j2);
                return false;
            }
            int[] iArr = this.candBuf[this.pathLen];
            if (iArr == null || iArr.length < candidates) {
                iArr = new int[Math.max(16, candidates * 2)];
                this.candBuf[this.pathLen] = iArr;
            }
            System.arraycopy(this.scratchC, 0, iArr, 0, candidates);
            for (int i2 = 0; i2 < candidates; i2++) {
                int i3 = iArr[i2];
                int i4 = this.kind[i3];
                if (this.slotTotal < this.slotLimit - 1 || this.slots[i4] == 2) {
                    int i5 = this.slots[i4];
                    apply(i3);
                    int[] iArr2 = this.path;
                    int i6 = this.pathLen;
                    this.pathLen = i6 + 1;
                    iArr2[i6] = i3;
                    if (this.left == 0) {
                        dfs = true;
                    } else if (this.slotTotal >= this.slotLimit) {
                        dfs = false;
                    } else {
                        int curSlot = this.slots[i4];
                        if (curSlot != 0 && this.cntKind[i4] < 3 - curSlot) {
                            dfs = false;
                        } else {
                            dfs = dfs();
                        }
                    }
                    if (dfs) {
                        return true;
                    }
                    this.pathLen--;
                    undo(i3, i5);
                    if (this.aborted) {
                        return false;
                    }
                }
            }
            this.failed.add(j2);
            return false;
        }

        void cancel() {
            this.cancelled = true;
        }

        private int[] copyPath() {
            return Arrays.copyOf(this.path, this.pathLen);
        }
    }
}

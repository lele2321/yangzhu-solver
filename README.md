# 羊了个羊 · 求解内核（C）

纯 C99 求解器，零第三方依赖（Linux/Android 上用极简 libc 都能跑）。输入牌面（每张牌的种类、层、行列），输出一个通关点击顺序。

> 早期为 Java 版，现已全部改为 **C 核心**。

## 目录

```
src_c/
  solver.c        核心：状态、候选、剪枝、DFS、Zobrist 失败集
  solver_cli.c    命令行入口
  jni_sheep.c     Android JNI 封装（可选）
  minic.c         无 libc 交叉编译用的极简 libc（mmap + 系统调用）
samples/
  small.csv            小样例
  world_291.csv        291 张的大例子
  world_291_1eb653.csv 291 张的另一个例子
Makefile
```

## 算法

- 规则：卡槽 7 格，同种凑满 3 张消除；放第 7 张且不消除 = 失败；场上清空 = 通关
- 遮挡：牌 i 压住牌 j 的条件：`layer(j) > layer(i) && |Δcol|*8 < 60 && |Δrow|*8 < 60`
- 搜索：贪心选牌 → 全宽 DFS（候选按优先级排序）
- 候选优先级：只有能立刻凑满 3 张的牌优先（`slot==2`，安全步也会强制走）；去掉了 `slot==1` 的加成，同分按牌号降序（20 张盘 15 秒盲测：解出 11/20，原版 9/20）
- 候选生成不再做已无用的 freeKind 统计；固定 3000 万节点耗时从 6.6s 降到 5.8s
- 失败集起始容量 2^22 → 2^23（少一次 rehash，固定 2000 万节点耗时约 -4%）
- 安全步：有牌能立刻凑满 3 张时，只走这种牌
- 死种类剪枝：槽位里已有 k 张（1/2）而剩余存活牌 < 3-k → 立即回溯
- 支配规则：同种类且解锁集合相同的可选牌只留一张（FNV 哈希 + memcmp）
- 记忆化：Zobrist 哈希 → 开放寻址失败集（2^22 起，封顶 2^26）
- 节点预算 500,000,000；超时返回 `exhausted=0`（未定，不是无解）
- 重启：`restarts` 轮，均分超时，`jitter = 700 * 轮号`

## 构建 / 运行

```bash
# 直接编译（没有 make 也行）
gcc -O3 -pthread -o solver src_c/solver_cli.c
./solver samples/small.csv 5000 1
# usage: solver <board.csv> [timeout_ms=15000] [restarts=1]
```

CSV 每行 4 列：`type,layer,rolNum,rowNum`。

## 实测（桌面，gcc -O3，单线程）

| 牌面 | 牌数 | 结果 | 节点 | 耗时 |
|---|---|---|---|---|
| `samples/small.csv` | 12 | 解出 | — | 几毫秒 |
| `samples/world_291_1eb653.csv` | 291 | 解出 | 662,053 | 0.12s |
| `samples/world_291.csv` | 291 | 解出 | 8,428,611 | 1.46s |

Java 版最初基线：1eb653 18,736,063 节点 / 3.98s；world_291 88,262,356 节点 / 20.76s。

## Android / JNI

`jni_sheep.c` 导出 `Java_com_lc_sheepassist_NativeSheep_solveNative`，
用 NDK 或 zig cc 交叉编译为 `lib/arm64-v8a/libsheep.so` 即可。
带 `minic.c` 时可用 `-nostdlib` 编成不依赖 libc 的自包含 .so（16KB 页对齐：`-Wl,-z,max-page-size=16384`）。

## License

**非商业同源许可 v1.0**（详见 `LICENSE`）

- 允许学习、研究、修改
- **禁止商用**
- 衍生作品必须**同许可开源**（禁止闭源分发）
- 保留版权声明与许可声明
- 这不是 OSI 开源许可（开源许可不能限制商业使用）

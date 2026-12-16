# 羊了个羊 · 求解内核（Java）

一个**纯 Java 的求解器**，不依赖 Android。输入牌面（每张牌的种类、层、行列），输出一个通关点击顺序。
输入牌面（每张牌的种类、层、行列），输出一个通关点击顺序。

## 目录

```
src/com/yangyang/pass/core/
  Card.java        牌：type / layerNum / rolNum / rowNum / idx
  SheepSolver.java 求解器（Search、LongSet、Result 都是它的内部类）
  Main.java        命令行示例
samples/
  small.csv        小样例
  world_291.csv    291 张的大例子
```

## 算法

- 规则：卡槽 7 格，同种凑满 3 张消除；放第 7 张且不消除 = 失败；场上清空 = 通关
- 遮挡：牌 i 压住牌 j 的条件：`layer(j) > layer(i) && |Δcol|*8 < 60 && |Δrow|*8 < 60`
  （等价于格子坐标差 ≤ 7，牌宽 60 / 格距 8）
- 搜索：贪心选牌 → 全宽 DFS（候选按分数排序）
- 候选打分：`slot==2 → 1e6`、`slot==1 → 1200`、`layer*2 + unlocks*6`、`cntKind<=3 → +250`、`freeKind>=3 → +400`，重启时加 `jitter`（`700 * 轮号`）
- 记忆化：Zobrist 哈希 → 开放寻址 `LongSet`（线性探测 + 0.75 装载率），存「已失败的状态」
- 重启：`restarts` 轮，`jitter` 不同，均分超时
- 节点预算：`500,000,000` 个节点
- 超时返回：`exhausted=false` + `bestSteps`（走到过的最长路径）

## 参数

```java
public static final int DEFAULT_SLOT_LIMIT = 7;
public static final int DEFAULT_RESTARTS = 1;
public static final long DEFAULT_TIMEOUT_MS = 60000;
```

```java
SheepSolver.Result r = SheepSolver.solve(cards, 7, timeoutMs, restarts);
// 或直接给原始数组
SheepSolver.solveRaw(type[], layer[], rol[], row[], slotLimit, timeoutMs, restarts[, seed]);
```

## 构建 / 运行

```bash
javac -encoding UTF-8 -d out src/com/yangyang/pass/core/*.java
java -cp out com.yangyang.pass.core.Main samples/small.csv 5000 1
# usage: Main <board.csv> [timeoutMs] [restarts]
```

CSV 每行 4 列：`type,layer,rolNum,rowNum`。

## 内存

- `LongSet` 的最大表长不再写死，而是按 `Runtime.getRuntime().maxMemory()` 算：
  `usable = maxMemory - 48MB`，取满足 `1.5 * cap * 8 <= usable` 的最大 2 的幂（封顶 2^25）
  - 256MB 堆 → 2^24（128MB 表）
  - 512MB 堆 → 2^25（256MB 表）
- 到上限后不再扩张（性能变差但不会 OOM）
- 如需解更大的盘，可用 `-Xmx2g` 启动 JVM（上限封顶 2^25）

## 优化

- 死种类剪枝：槽位里已有 k 张（1/2）而剩余存活牌 < 3-k → 该状态必死，立即回溯
- 候选打分改为整数分数，用 `Arrays.sort` 取代 O(k²) 插入排序
- 安全步剪枝：有牌能立刻凑满 3 张（槽位里已有 2 张同种）时，只走这种牌；拿掉它只会腾槽位、解锁更多牌，不会更差
- 去掉打分权重：layer / unlock / cntKind / freeKind 的加权全部清零，只保留硬优先级（槽内凑满 > 槽内 1 张），避免对样本牌面过拟合
- 廉价支配规则：同种类且解锁集合相同的可选牌只留一张（预计算 unlockHash 快速比较）

效果（同机、-Xmx512m）：
- 初始：1eb653 18,736,063 节点 / 3.98s；6eb822 88,262,356 节点 / 20.76s
- 去权重后：1eb653 4,054,136 节点 / 0.60s；6eb822 37,800,909 节点 / 6.5s

## 实测（桌面 JVM，-Xmx512m，timeout=120s，restarts=1）

| 牌面 | 牌数 | 结果 | 步数 | 节点 | 耗时 |
|---|---|---|---|---|---|
| `samples/small.csv` | 12 | 解出 | 12 | — | 几毫秒 |
| `samples/world_291_1eb653.csv` | 291 | 解出 | 291 | 4,054,136 | 0.60s |
| `samples/world_291.csv` | 291 | 解出 | 291 | 37,800,909 | 6.5s |

优化前对照（同条件）：1eb653 18,736,063 节点 / 3.98s；world_291 88,262,356 节点 / 20.76s。

## License

**非商业同源许可 v1.0**（详见 `LICENSE`）

- 允许学习、研究、修改
- **禁止商用**
- 衍生作品必须**同许可开源**（禁止闭源分发）
- 保留版权声明与许可声明
- 这不是 OSI 开源许可（开源许可不能限制商业使用）

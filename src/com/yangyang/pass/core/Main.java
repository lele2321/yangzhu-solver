package com.yangyang.pass.core;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * 命令行示例。
 * 用法: java -cp out com.yangyang.pass.core.Main &lt;board.csv&gt; [timeoutMs] [restarts]
 * CSV 每行: type,layer,rolNum,rowNum（rolNum 即列）
 */
public class Main {
    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.out.println("usage: Main <board.csv> [timeoutMs] [restarts]");
            return;
        }
        List<String> lines = Files.readAllLines(Paths.get(args[0]));
        List<Card> cards = new ArrayList<Card>();
        int i = 0;
        for (String ln : lines) {
            ln = ln.trim();
            if (ln.isEmpty() || ln.startsWith("#") || ln.startsWith("type")) {
                continue;
            }
            String[] p = ln.split(",");
            if (p.length < 4) {
                continue;
            }
            Card c = new Card();
            c.type = Integer.parseInt(p[0].trim());
            c.layerNum = Integer.parseInt(p[1].trim());
            c.rolNum = Integer.parseInt(p[2].trim());
            c.rowNum = Integer.parseInt(p[3].trim());
            c.idx = i++;
            cards.add(c);
        }
        long timeout = args.length > 1 ? Long.parseLong(args[1]) : SheepSolver.DEFAULT_TIMEOUT_MS;
        int restarts = args.length > 2 ? Integer.parseInt(args[2]) : SheepSolver.DEFAULT_RESTARTS;
        long t0 = System.currentTimeMillis();
        SheepSolver.Result r = SheepSolver.solve(cards, SheepSolver.DEFAULT_SLOT_LIMIT, timeout, restarts);
        System.out.println(r);
        System.out.println("solved=" + r.solved + " steps=" + r.steps.length + " nodes=" + r.nodes
                + " exhausted=" + r.exhausted + " wall=" + (System.currentTimeMillis() - t0) + "ms");
        if (r.solved) {
            StringBuilder sb = new StringBuilder();
            for (int k = 0; k < r.steps.length; k++) {
                if (k > 0) {
                    sb.append(',');
                }
                sb.append(r.steps[k]);
            }
            System.out.println("steps=" + sb);
        }
    }
}

package com.tyxy.ga;

public class Tasks {

    static Thread[] snap() {
        Thread[] all = new Thread[Thread.activeCount() + 64];
        Thread.enumerate(all);
        return all;
    }

    public static int live(String prefix) {
        Thread[] all = snap();
        int c = 0;
        for (int i = 0; i < all.length; i++) {
            Thread t = all[i];
            if (t == null || !t.isAlive()) {
                continue;
            }
            String nm = t.getName();
            if (nm != null && nm.indexOf(prefix) == 0) {
                c++;
            }
        }
        return c;
    }

    public static String summary() {
        Thread[] all = snap();
        StringBuilder b = new StringBuilder();
        int live = 0;
        for (int i = 0; i < all.length; i++) {
            Thread t = all[i];
            if (t == null || !t.isAlive()) {
                continue;
            }
            String nm = t.getName();
            if (nm == null || nm.indexOf("tyxy-") != 0) {
                continue;
            }
            live++;
            if (b.length() < 400) {
                b.append(nm).append("  ");
            }
        }
        if (live == 0) {
            return "现在没有后台任务在跑";
        }
        return live + " 个：" + b.toString();
    }

    public static String scanLeft() {
        int c = live("tyxy-scan-") + live("tyxy-nscan-");
        if (c == 0 || Mem.state == Mem.RUN) {
            return "";
        }
        return "有 " + c + " 条扫描线程没退干净（搜索已经结束但线程还挂着），面板重开会清掉";
    }

    public static String coreState() {
        StringBuilder b = new StringBuilder();
        b.append("扫描 ").append(Mem.RUN == Mem.state ? "在跑" : "空闲");
        b.append(" · 冻结 ").append(Mem.frozenCount());
        b.append(" · 盯住 ").append(Mem.watchState());
        b.append(" · 触发 ").append(Trig.running() ? "开" : "关");
        b.append(" · 录制 ").append(Rec.on ? "开" : "关");
        return b.toString();
    }
}

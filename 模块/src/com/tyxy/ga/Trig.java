package com.tyxy.ga;

import android.app.Activity;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;

public class Trig {

    public static class R {
        public String name = "";
        public String cond = "";
        public String code = "";
        public boolean on;
        public int cool = 1000;
        public boolean once;
        public int hits;
        public long last;
        public String lastWhy = "";
    }

    public static final ArrayList<R> list = new ArrayList<R>();

    static final StringBuilder LOG = new StringBuilder();
    static volatile boolean running;
    static Thread th;
    static volatile Activity act;
    static volatile String screen = "";

    static File dir(Activity a) {
        File d = new File(a.getFilesDir(), "tyxy");
        if (!d.exists()) {
            d.mkdirs();
        }
        return d;
    }

    static File file(Activity a) {
        return new File(dir(a), "triggers.txt");
    }

    static String b64(String s) {
        try {
            return android.util.Base64.encodeToString(s.getBytes("UTF-8"), android.util.Base64.NO_WRAP);
        } catch (Throwable t) {
            return "";
        }
    }

    static String un(String s) {
        try {
            return new String(android.util.Base64.decode(s, android.util.Base64.NO_WRAP), "UTF-8");
        } catch (Throwable t) {
            return "";
        }
    }

    static byte[] readAll(File f) {
        byte[] out = new byte[0];
        try {
            FileInputStream fi = new FileInputStream(f);
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = fi.read(buf)) > 0) {
                bo.write(buf, 0, n);
            }
            fi.close();
            out = bo.toByteArray();
        } catch (Throwable t) {
        }
        return out;
    }

    public static String logText() {
        synchronized (LOG) {
            return LOG.toString();
        }
    }

    public static void clearLog() {
        synchronized (LOG) {
            LOG.setLength(0);
        }
    }

    public static void logln(String s) {
        synchronized (LOG) {
            if (LOG.length() > 8000) {
                LOG.delete(0, 5000);
            }
            LOG.append(stamp()).append(' ').append(s).append('\n');
        }
    }

    static String stamp() {
        java.util.Calendar c = java.util.Calendar.getInstance();
        int h = c.get(java.util.Calendar.HOUR_OF_DAY);
        int m = c.get(java.util.Calendar.MINUTE);
        int s = c.get(java.util.Calendar.SECOND);
        return (h < 10 ? "0" : "") + h + ":" + (m < 10 ? "0" : "") + m + ":" + (s < 10 ? "0" : "") + s;
    }

    public static void load(Activity a) {
        if (a != null) {
            act = a;
        }
        synchronized (list) {
            list.clear();
        }
        try {
            File f = file(a);
            if (!f.exists()) {
                return;
            }
            byte[] buf = readAll(f);
            String[] ls = new String(buf, "UTF-8").split("\n");
            for (int i = 0; i < ls.length; i++) {
                String s = ls[i].trim();
                if (s.length() == 0) {
                    continue;
                }
                String[] p = s.split("\\|", -1);
                if (p.length < 6) {
                    continue;
                }
                R r = new R();
                r.name = un(p[0]);
                r.cond = un(p[1]);
                r.code = un(p[2]);
                r.on = "1".equals(p[3]);
                r.cool = (int) dbl(p[4], 1000);
                r.once = "1".equals(p[5]);
                r.hits = p.length > 6 ? (int) dbl(p[6], 0) : 0;
                if (r.name.length() > 0) {
                    list.add(r);
                }
            }
        } catch (Throwable t) {
        }
    }

    public static void save(Activity a) {
        Activity use = a == null ? act : a;
        if (use == null) {
            return;
        }
        try {
            ArrayList<R> snap;
            synchronized (list) {
                snap = new ArrayList<R>(list);
            }
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < snap.size(); i++) {
                R r = snap.get(i);
                b.append(b64(r.name)).append('|')
                        .append(b64(r.cond)).append('|')
                        .append(b64(r.code)).append('|')
                        .append(r.on ? "1" : "0").append('|')
                        .append(r.cool).append('|')
                        .append(r.once ? "1" : "0").append('|')
                        .append(r.hits).append('\n');
            }
            FileOutputStream fo = new FileOutputStream(file(use));
            fo.write(b.toString().getBytes("UTF-8"));
            fo.flush();
            fo.close();
        } catch (Throwable t) {
        }
    }

    public static ArrayList<R> snapshot() {
        synchronized (list) {
            return new ArrayList<R>(list);
        }
    }

    public static R find(String name) {
        synchronized (list) {
            for (int i = 0; i < list.size(); i++) {
                if (list.get(i).name.equals(name)) {
                    return list.get(i);
                }
            }
        }
        return null;
    }

    public static R add(String name, String cond, String code) {
        R r = find(name);
        if (r == null) {
            r = new R();
            r.name = name;
            synchronized (list) {
                list.add(r);
            }
        }
        if (cond != null) {
            r.cond = cond;
        }
        if (code != null) {
            r.code = code;
        }
        return r;
    }

    public static void remove(R r) {
        synchronized (list) {
            list.remove(r);
        }
    }

    public static boolean running() {
        return running;
    }

    public static int onCount() {
        int n = 0;
        synchronized (list) {
            for (int i = 0; i < list.size(); i++) {
                if (list.get(i).on) {
                    n++;
                }
            }
        }
        return n;
    }

    public static int anyOn() {
        return onCount();
    }

    public static void start() {
        if (running) {
            return;
        }
        running = true;
        logln("侦听开始");
        th = new Thread(new Runnable() {
            public void run() {
                loop();
            }
        }, "tyxy-trig");
        th.setDaemon(true);
        th.start();
    }

    public static void stop() {
        if (!running) {
            return;
        }
        running = false;
        act = null;
        logln("侦听停止");
    }

    static long screenAt;

    static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (Throwable t) {
        }
    }

    static void loop() {
        while (running) {
            try {
                tick();
            } catch (Throwable t) {
                logln("出错 " + t);
            }
            sleep(250);
        }
    }

    static void tick() {
        ArrayList<R> snap;
        synchronized (list) {
            snap = new ArrayList<R>(list);
        }
        if (snap.isEmpty()) {
            return;
        }
        boolean wantText = false;
        for (int i = 0; i < snap.size(); i++) {
            R r = snap.get(i);
            if (!r.on) {
                continue;
            }
            String c = r.cond.toLowerCase();
            if (c.indexOf("text ") >= 0) {
                if (System.currentTimeMillis() - r.last >= r.cool) {
                    wantText = true;
                }
            }
        }
        if (wantText && System.currentTimeMillis() - screenAt >= 600) {
            screenAt = System.currentTimeMillis();
            refreshScreen();
        }
        long t = System.currentTimeMillis();
        for (int i = 0; i < snap.size(); i++) {
            R r = snap.get(i);
            if (!r.on) {
                continue;
            }
            int gap = r.cool;
            int tg = timeGap(r.cond);
            if (tg > 0) {
                gap = tg;
            }
            if (t - r.last < gap) {
                continue;
            }
            String why = check(r.cond);
            if (why == null) {
                continue;
            }
            fire(r, why);
        }
    }

    static int timeGap(String cond) {
        try {
            String[] parts = cond.split("&&");
            for (int i = 0; i < parts.length; i++) {
                String s = parts[i].trim();
                if (s.toLowerCase().startsWith("time ")) {
                    double v = dbl(s.substring(5).trim(), 0);
                    if (v > 0) {
                        return (int) (v * 1000);
                    }
                }
            }
        } catch (Throwable t) {
        }
        return 0;
    }

    static void fire(final R r, String why) {
        r.last = System.currentTimeMillis();
        r.hits++;
        r.lastWhy = why;
        logln("触发「" + r.name + "」· " + why);
        if (r.once) {
            r.on = false;
            save(act);
            logln("「" + r.name + "」是一次性，已自动关掉");
        }
        if (Vm.running) {
            logln("「" + r.name + "」跳过：上一个脚本还在跑");
            return;
        }
        if (r.code == null || r.code.trim().length() == 0) {
            logln("「" + r.name + "」没有脚本");
            return;
        }
        Vm.run(r.code, act);
    }

    public static String run(String name) {
        R r = find(name);
        if (r == null) {
            return "没有这条规则";
        }
        if (Vm.running) {
            return "上一个脚本还在跑";
        }
        if (r.code.trim().length() == 0) {
            return "没有脚本";
        }
        logln("手动跑「" + name + "」");
        Vm.run(r.code, act);
        return "已开始";
    }

    public static String check(String cond) {
        if (cond == null) {
            return null;
        }
        String s = cond.trim();
        if (s.length() == 0) {
            return "无条件";
        }
        String[] parts = s.split("&&");
        StringBuilder why = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            String one = parts[i].trim();
            if (one.length() == 0) {
                continue;
            }
            String w = one(one);
            if (w == null) {
                return null;
            }
            if (why.length() > 0) {
                why.append(" 且 ");
            }
            why.append(w);
        }
        return why.length() == 0 ? "无条件" : why.toString();
    }

    static String one(String s) {
        String low = s.toLowerCase();
        if (low.startsWith("always") || low.equals("1") || s.startsWith("总是")) {
            return "总是";
        }
        if (low.startsWith("time ")) {
            return "定时";
        }
        if (low.startsWith("mem ")) {
            return memOne(s.substring(4).trim());
        }
        if (low.startsWith("text ")) {
            return textOne(s.substring(5).trim());
        }
        if (low.startsWith("screen ")) {
            return textOne(s.substring(7).trim());
        }
        return null;
    }

    static int typeOf(String s) {
        String t = s.toLowerCase();
        if (t.equals("float") || t.equals("f")) {
            return Mem.FLOAT;
        }
        if (t.equals("double") || t.equals("d")) {
            return Mem.DOUBLE;
        }
        if (t.equals("long") || t.equals("l")) {
            return Mem.LONG;
        }
        if (t.equals("short") || t.equals("s")) {
            return Mem.SHORT;
        }
        if (t.equals("byte") || t.equals("b")) {
            return Mem.BYTE;
        }
        return Mem.INT;
    }

    static long target(String s) {
        try {
            String t = s.trim();
            if (t.length() > 1 && (t.charAt(0) == 'r' || t.charAt(0) == 'R')) {
                int i = (int) dbl(t.substring(1), -1);
                if (i < 0 || i >= Mem.addr.size()) {
                    return 0;
                }
                return Mem.addr.get(i);
            }
            if (t.indexOf('#') > 0) {
                return Mem.resolve(t);
            }
            if (t.length() > 2 && (t.startsWith("0x") || t.startsWith("0X"))) {
                return Long.parseLong(t.substring(2), 16);
            }
            return (long) dbl(t, 0);
        } catch (Throwable t) {
            return 0;
        }
    }

    static String memOne(String s) {
        String[] p = s.split("\\s+");
        if (p.length < 3) {
            return null;
        }
        long a = target(p[0]);
        if (a == 0) {
            return null;
        }
        int ty = Mem.type;
        String t = p[0].trim();
        if (t.length() > 1 && (t.charAt(0) == 'r' || t.charAt(0) == 'R')) {
            int i = (int) dbl(t.substring(1), -1);
            if (i >= 0) {
                ty = Mem.typeAt(i);
            }
        }
        if (p.length > 3) {
            ty = typeOf(p[3]);
        }
        double v = Mem.peek(a, ty);
        String op = p[1];
        double x = dbl(p[2], 0);
        boolean ok;
        if (op.equals(">")) {
            ok = v > x;
        } else if (op.equals("<")) {
            ok = v < x;
        } else if (op.equals(">=")) {
            ok = v >= x;
        } else if (op.equals("<=")) {
            ok = v <= x;
        } else if (op.equals("=") || op.equals("==")) {
            ok = v == x;
        } else if (op.equals("!=") || op.equals("<>")) {
            ok = v != x;
        } else {
            return null;
        }
        if (!ok) {
            return null;
        }
        return "内存 " + Long.toHexString(a) + " = " + show(v) + " " + op + " " + show(x);
    }

    static String show(double v) {
        if (v == (long) v && Math.abs(v) < 1e15) {
            return String.valueOf((long) v);
        }
        return String.valueOf(v);
    }

    static String textOne(String s) {
        String mode = "包含";
        String body = s;
        int sp = s.indexOf(' ');
        if (sp > 0) {
            String h = s.substring(0, sp);
            String hl = h.toLowerCase();
            if (h.equals("包含") || h.equals("等于") || h.equals("不含") || hl.equals("contains") || hl.equals("equals") || hl.equals("not")) {
                mode = h;
                body = s.substring(sp + 1).trim();
            }
        }
        if (body.length() == 0) {
            return null;
        }
        String scr = screen;
        if (scr.length() == 0) {
            return null;
        }
        boolean hit;
        if (mode.equals("等于") || mode.equalsIgnoreCase("equals")) {
            hit = scr.trim().equals(body);
        } else if (mode.equals("不含") || mode.equalsIgnoreCase("not")) {
            hit = scr.indexOf(body) < 0;
        } else {
            hit = scr.indexOf(body) >= 0;
        }
        if (!hit) {
            return null;
        }
        return "屏幕「" + body + "」";
    }

    static void refreshScreen() {
        final Activity a = act;
        if (a == null) {
            return;
        }
        final ArrayList<String> out = new ArrayList<String>();
        final boolean[] done = new boolean[]{false};
        try {
            Work.ui(new Runnable() {
                public void run() {
                    try {
                        android.view.View root = a.findViewById(android.R.id.content);
                        if (root == null) {
                            root = a.getWindow().getDecorView();
                        }
                        walk(root, out, 0);
                    } catch (Throwable t) {
                    } finally {
                        done[0] = true;
                    }
                }
            });
            long end = System.currentTimeMillis() + 700;
            while (!done[0] && System.currentTimeMillis() < end) {
                sleep(20);
            }
        } catch (Throwable t) {
        }
        if (!done[0]) {
            return;
        }
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < out.size(); i++) {
            b.append(out.get(i)).append('\n');
        }
        screen = b.toString();
    }

    static void walk(android.view.View v, ArrayList<String> out, int d) {
        if (v == null || d > 40 || out.size() > 400) {
            return;
        }
        if (v instanceof android.widget.TextView) {
            CharSequence cs = null;
            try {
                cs = ((android.widget.TextView) v).getText();
            } catch (Throwable t) {
            }
            String s = cs == null ? "" : cs.toString().trim();
            if (s.length() > 0 && s.length() < 80) {
                out.add(s);
            }
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                walk(g.getChildAt(i), out, d + 1);
            }
        }
    }

    static double dbl(String s, double def) {
        try {
            return Double.parseDouble(s.trim());
        } catch (Throwable t) {
            return def;
        }
    }
}
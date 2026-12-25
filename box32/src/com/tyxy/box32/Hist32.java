package com.tyxy.box32;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;

final class Hist32 {

    static final int MAX = 40;

    private Hist32() {
    }

    static File dir() {
        File d = new File(Share.dir(), "hist");
        if (!d.exists()) {
            d.mkdirs();
        }
        return d;
    }

    static File index() {
        return new File(dir(), "index.txt");
    }

    static HashSet<String> set(String csv) {
        HashSet<String> s = new HashSet<String>();
        if (csv == null || csv.length() == 0 || "none".equals(csv)) {
            return s;
        }
        String[] p = csv.split(",");
        for (int i = 0; i < p.length; i++) {
            String t = p[i].trim();
            int at = t.indexOf('@');
            if (at > 0) {
                t = t.substring(0, at);
            }
            if (t.length() > 0) {
                s.add(t);
            }
        }
        return s;
    }

    static ArrayList<String> added(String before, String after) {
        HashSet<String> b = set(before);
        ArrayList<String> out = new ArrayList<String>();
        for (String t : set(after)) {
            if (!b.contains(t)) {
                out.add(t);
            }
        }
        return out;
    }

    static ArrayList<String> removed(String before, String after) {
        HashSet<String> a = set(after);
        ArrayList<String> out = new ArrayList<String>();
        for (String t : set(before)) {
            if (!a.contains(t)) {
                out.add(t);
            }
        }
        return out;
    }

    static void rec(String act, String before, String after) {
        String b = before == null ? "" : before;
        String a = after == null ? "" : after;
        if (b.equals(a)) {
            return;
        }
        try {
            long ts = System.currentTimeMillis();
            String fn = ts + "-kernel32.txt";
            File f = new File(dir(), fn);
            StringBuilder sb = new StringBuilder();
            sb.append("[after]\n").append(a).append("\n[before]\n").append(b).append('\n');
            Io.writeAtomic(f, Io.u8(sb.toString()));
            StringBuilder ln = new StringBuilder();
            ln.append(ts).append("|kernel32|").append(act == null ? "" : act)
                    .append('|').append(added(b, a).size()).append('|').append(removed(b, a).size())
                    .append('|').append(fn).append('\n');
            Io.append(index(), Io.u8(ln.toString()));
            if (!index().isFile() || index().length() <= 0) {
                f.delete();
            }
            prune();
        } catch (Throwable t) {
        }
    }

    static ArrayList<String[]> list() {
        ArrayList<String[]> out = new ArrayList<String[]>();
        File f = index();
        if (!f.isFile() || f.length() <= 0) {
            return out;
        }
        try {
            String[] ls = Io.readTextAll(f, 262144).split("\n");
            for (int i = 0; i < ls.length; i++) {
                String t = ls[i].trim();
                if (t.length() == 0) {
                    continue;
                }
                String[] p = t.split("\\|");
                if (p.length < 6) {
                    continue;
                }
                out.add(p);
            }
        } catch (Throwable t) {
        }
        java.util.Collections.reverse(out);
        return out;
    }

    static String[] body(String fn) {
        String[] r = new String[]{"", ""};
        File f = new File(dir(), fn);
        if (!f.isFile() || f.length() <= 0 || f.length() > 4194304) {
            return r;
        }
        try {
            String s = Io.readTextAll(f, 4194304);
            int i1 = s.indexOf("[after]\n");
            int i2 = s.indexOf("[before]\n");
            if (i1 >= 0 && i2 > i1) {
                r[0] = s.substring(i1 + 8, i2).trim();
                r[1] = s.substring(i2 + 9).trim();
            }
        } catch (Throwable t) {
        }
        return r;
    }

    static void prune() {
        ArrayList<String[]> all = list();
        java.util.HashSet<String> used = new java.util.HashSet<String>();
        StringBuilder keep = new StringBuilder();
        for (int i = 0; i < all.size() && i < MAX; i++) {
            String[] p = all.get(i);
            used.add(p[5]);
            StringBuilder ln = new StringBuilder();
            for (int j = 0; j < p.length; j++) {
                if (j > 0) {
                    ln.append('|');
                }
                ln.append(p[j]);
            }
            keep.append(ln).append('\n');
        }
        for (int i = MAX; i < all.size(); i++) {
            new File(dir(), all.get(i)[5]).delete();
        }
        File[] fs = dir().listFiles();
        if (fs != null) {
            for (int i = 0; i < fs.length; i++) {
                String n = fs[i].getName();
                if (n.endsWith(".txt") && !n.equals("index.txt") && !used.contains(n)) {
                    fs[i].delete();
                }
            }
        }
        Io.writeAtomic(index(), Io.u8(keep.toString()));
    }

    static String ago(long ts) {
        long m = (System.currentTimeMillis() - ts) / 60000L;
        if (m < 1) {
            return "刚刚";
        }
        if (m < 60) {
            return m + " 分钟前";
        }
        if (m < 1440) {
            return (m / 60) + " 小时前";
        }
        return (m / 1440) + " 天前";
    }

    static String stamp(long ts) {
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.CHINA);
        return f.format(new java.util.Date(ts));
    }
}
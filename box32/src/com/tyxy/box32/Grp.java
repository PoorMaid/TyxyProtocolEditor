package com.tyxy.box32;

import android.os.Environment;

import java.io.File;
import java.util.ArrayList;

public class Grp {

    static final String DEF = "游戏,工具,社交,影音";
    static final ArrayList<String> G = new ArrayList<String>();
    static final ArrayList<String[]> M = new ArrayList<String[]>();
    static volatile long at;

    public static File file() {
        File d = new File(Environment.getExternalStorageDirectory(), "LizardBox");
        if (!d.exists()) {
            d.mkdirs();
        }
        return new File(d, "groups.txt");
    }

    static String read(File f) {
        return Io.readTextAll(f, 262144);
    }

    public static synchronized void load(boolean force) {
        long now = System.currentTimeMillis();
        if (!force && now - at < 2000) {
            return;
        }
        at = now;
        G.clear();
        M.clear();
        String[] ls = read(file()).split("\n");
        for (int i = 0; i < ls.length; i++) {
            String s = ls[i].trim();
            if (s.length() == 0 || s.startsWith("#")) {
                continue;
            }
            int p = s.indexOf('=');
            if (p <= 0) {
                continue;
            }
            String k = s.substring(0, p).trim();
            String v = s.substring(p + 1).trim();
            if ("list".equals(k)) {
                String[] gs = v.split(",");
                for (int j = 0; j < gs.length; j++) {
                    String g = gs[j].trim();
                    if (g.length() > 0 && !G.contains(g)) {
                        G.add(g);
                    }
                }
            } else if (k.length() > 2 && v.length() > 0) {
                M.add(new String[]{k, v});
                if (!G.contains(v)) {
                    G.add(v);
                }
            }
        }
        if (G.size() == 0) {
            String[] gs = DEF.split(",");
            for (int j = 0; j < gs.length; j++) {
                G.add(gs[j]);
            }
        }
    }

    public static synchronized ArrayList<String> list() {
        load(false);
        ArrayList<String> out = new ArrayList<String>();
        for (int i = 0; i < G.size(); i++) {
            out.add(G.get(i));
        }
        return out;
    }

    public static synchronized String of(String pkg) {
        load(false);
        if (pkg == null) {
            return "";
        }
        for (int i = 0; i < M.size(); i++) {
            if (pkg.equals(M.get(i)[0])) {
                return M.get(i)[1];
            }
        }
        return "";
    }

    public static synchronized ArrayList<String> members(String g) {
        load(false);
        ArrayList<String> out = new ArrayList<String>();
        if (g == null || g.length() == 0) {
            return out;
        }
        for (int i = 0; i < M.size(); i++) {
            if (g.equals(M.get(i)[1]) && !out.contains(M.get(i)[0])) {
                out.add(M.get(i)[0]);
            }
        }
        return out;
    }

    public static synchronized int count(String g) {
        load(false);
        int n = 0;
        for (int i = 0; i < M.size(); i++) {
            if (g == null || g.length() == 0 ? false : g.equals(M.get(i)[1])) {
                n++;
            }
        }
        return n;
    }

    public static synchronized int unCount(ArrayList<String> pkgs) {
        load(false);
        if (pkgs == null) {
            return 0;
        }
        int n = 0;
        for (int i = 0; i < pkgs.size(); i++) {
            if (of(pkgs.get(i)).length() == 0) {
                n++;
            }
        }
        return n;
    }

    public static synchronized java.util.HashMap<String, Integer> stat(ArrayList<String> pkgs) {
        load(false);
        java.util.HashMap<String, Integer> out = new java.util.HashMap<String, Integer>();
        if (pkgs == null) {
            return out;
        }
        for (int i = 0; i < pkgs.size(); i++) {
            String g = of(pkgs.get(i));
            Integer c = out.get(g);
            out.put(g, Integer.valueOf(c == null ? 1 : c.intValue() + 1));
        }
        return out;
    }

    public static synchronized void move(String g, int dir) {
        if (g == null) {
            return;
        }
        load(true);
        int i = G.indexOf(g);
        if (i < 0) {
            return;
        }
        int j = i + (dir < 0 ? -1 : 1);
        if (j < 0 || j >= G.size()) {
            return;
        }
        G.remove(i);
        G.add(j, g);
        save();
        Audit.log("分组排序：" + g + (dir < 0 ? " 上移" : " 下移"));
    }

    public static synchronized void set(String pkg, String g) {
        if (pkg == null || pkg.length() == 0) {
            return;
        }
        load(true);
        for (int i = M.size() - 1; i >= 0; i--) {
            if (pkg.equals(M.get(i)[0])) {
                M.remove(i);
            }
        }
        if (g != null && g.length() > 0) {
            M.add(new String[]{pkg, g});
            if (!G.contains(g)) {
                G.add(g);
            }
        }
        save();
        Audit.log("分组：" + pkg + " → " + (g == null || g.length() == 0 ? "不分组" : g));
    }

    public static synchronized void addGroup(String g) {
        if (g == null || g.trim().length() == 0) {
            return;
        }
        load(true);
        if (!G.contains(g.trim())) {
            G.add(g.trim());
        }
        save();
        Audit.log("新建分组：" + g.trim());
    }

    public static synchronized void rename(String a, String b) {
        if (a == null || b == null || b.trim().length() == 0) {
            return;
        }
        load(true);
        int idx = G.indexOf(a);
        if (idx >= 0) {
            G.set(idx, b.trim());
        }
        for (int i = 0; i < M.size(); i++) {
            if (a.equals(M.get(i)[1])) {
                M.get(i)[1] = b.trim();
            }
        }
        save();
        Audit.log("分组改名：" + a + " → " + b.trim());
    }

    public static synchronized void drop(String g) {
        load(true);
        G.remove(g);
        for (int i = M.size() - 1; i >= 0; i--) {
            if (g != null && g.equals(M.get(i)[1])) {
                M.remove(i);
            }
        }
        save();
        Audit.log("删掉分组：" + g);
    }

    public static synchronized void prune(ArrayList<String> installed) {
        load(true);
        boolean ch = false;
        for (int i = M.size() - 1; i >= 0; i--) {
            if (installed == null || !installed.contains(M.get(i)[0])) {
                M.remove(i);
                ch = true;
            }
        }
        if (ch) {
            save();
        }
    }

    static synchronized void save() {
        StringBuilder sb = new StringBuilder();
        sb.append("list=");
        for (int i = 0; i < G.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(G.get(i));
        }
        sb.append('\n');
        for (int i = 0; i < M.size(); i++) {
            sb.append(M.get(i)[0]).append('=').append(M.get(i)[1]).append('\n');
        }
        try {
            Io.writeAtomic(file(), Io.u8(sb.toString()));
        } catch (Throwable e) {
        }
        at = System.currentTimeMillis();
    }
}
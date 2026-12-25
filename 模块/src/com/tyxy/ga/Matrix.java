package com.tyxy.ga;

import java.util.ArrayList;

public class Matrix {

    public static class E {
        public String src = "";
        public String key = "";
        public boolean ok;
        public String err = "";
        public long t;
        public boolean change;
    }

    static final ArrayList<E> LIST = new ArrayList<E>();

    public static void clear() {
        synchronized (LIST) {
            LIST.clear();
        }
    }

    public static void add(String src, String key, boolean ok) {
        add(src, key, false, ok, null);
    }

    public static void add(String src, String key, boolean ok, String err) {
        add(src, key, false, ok, err);
    }

    public static void batch(String src, String[] keys, boolean change) {
        for (int i = 0; i < keys.length; i++) {
            add(src, keys[i], change, true, null);
        }
    }

    public static void add(String src, String key, boolean change, boolean ok, String err) {
        try {
            E e = new E();
            e.src = src == null ? "?" : src;
            e.key = key == null ? "?" : key;
            e.ok = ok;
            e.err = err == null ? "" : err;
            e.t = System.currentTimeMillis();
            e.change = change;
            synchronized (LIST) {
                for (int i = 0; i < LIST.size(); i++) {
                    E o = LIST.get(i);
                    if (o.src.equals(e.src) && o.key.equals(e.key)) {
                        o.ok = e.ok;
                        o.err = e.err;
                        o.t = e.t;
                        o.change = e.change;
                        return;
                    }
                }
                LIST.add(e);
            }
        } catch (Throwable t) {
        }
    }

    public static int count() {
        synchronized (LIST) {
            return LIST.size();
        }
    }

    public static int okCount() {
        int n = 0;
        synchronized (LIST) {
            for (int i = 0; i < LIST.size(); i++) {
                if (LIST.get(i).ok) {
                    n++;
                }
            }
        }
        return n;
    }

    public static int badCount() {
        return count() - okCount();
    }

    static int keyUses(String key) {
        int n = 0;
        synchronized (LIST) {
            for (int i = 0; i < LIST.size(); i++) {
                E e = LIST.get(i);
                if (e.key.equals(key) && e.ok) {
                    n++;
                }
            }
        }
        return n;
    }

    public static int changeUses(String key) {
        int n = 0;
        synchronized (LIST) {
            for (int i = 0; i < LIST.size(); i++) {
                E e = LIST.get(i);
                if (e.key.equals(key) && e.ok && e.change) {
                    n++;
                }
            }
        }
        return n;
    }

    public static int conflicts() {
        int n = 0;
        synchronized (LIST) {
            ArrayList<String> seen = new ArrayList<String>();
            for (int i = 0; i < LIST.size(); i++) {
                E e = LIST.get(i);
                if (!e.ok || seen.contains(e.key)) {
                    continue;
                }
                seen.add(e.key);
                if (changeUses(e.key) >= 2) {
                    n++;
                }
            }
        }
        return n;
    }

    public static boolean risky(String key) {
        if (key == null) {
            return false;
        }
        return key.indexOf("AssetManager#open") >= 0
                || key.indexOf("Activity#onCreate") >= 0
                || key.indexOf("Activity#onResume") >= 0
                || key.indexOf("Toast#show") >= 0
                || key.indexOf("Socket") >= 0
                || key.indexOf("SSL") >= 0
                || key.indexOf("SensorManager#registerListener") >= 0
                || key.indexOf("ImageConversion#LoadImage") >= 0
                || key.indexOf("ClassLoader#loadClass") >= 0;
    }

    public static String report() {
        StringBuilder b = new StringBuilder();
        ArrayList<String> keys = new ArrayList<String>();
        synchronized (LIST) {
            for (int i = 0; i < LIST.size(); i++) {
                E e = LIST.get(i);
                if (!keys.contains(e.key)) {
                    keys.add(e.key);
                }
            }
        }
        for (int i = 0; i < keys.size(); i++) {
            String k = keys.get(i);
            StringBuilder srcs = new StringBuilder();
            String err = "";
            boolean anyOk = false;
            synchronized (LIST) {
                for (int j = 0; j < LIST.size(); j++) {
                    E e = LIST.get(j);
                    if (!e.key.equals(k)) {
                        continue;
                    }
                    if (srcs.length() > 0) {
                        srcs.append(" + ");
                    }
                    srcs.append(e.src).append(e.ok ? "" : "✗");
                    if (e.ok) {
                        anyOk = true;
                    } else if (err.length() == 0) {
                        err = e.err;
                    }
                }
            }
            int n = keyUses(k);
            int cn = changeUses(k);
            b.append(anyOk ? "✓ " : "✗ ").append(k).append("  ← ").append(srcs);
            if (n >= 2) {
                b.append("  [共 ").append(n).append(" 层]");
            }
            if (cn >= 2) {
                b.append("  [冲突：").append(cn).append(" 层都在改结果]");
            }
            if (err.length() > 0) {
                b.append("  失败：").append(err.length() > 60 ? err.substring(0, 60) : err);
            }
            if (cn >= 2) {
                b.append("  建议：都在改同一个方法的结果，后设的会盖掉先设的，只留一个");
            }
            b.append('\n');
        }
        if (b.length() == 0) {
            return "还没有挂任何钩子";
        }
        return b.toString();
    }

    public static String brief() {
        int n = count();
        if (n == 0) {
            return "还没挂";
        }
        return okCount() + "/" + n + (conflicts() > 0 ? ("，冲突 " + conflicts()) : "");
    }

    public static ArrayList<String> keys() {
        ArrayList<String> r = new ArrayList<String>();
        synchronized (LIST) {
            for (int i = 0; i < LIST.size(); i++) {
                String k = LIST.get(i).key;
                if (!r.contains(k)) {
                    r.add(k);
                }
            }
        }
        return r;
    }

    public static int uninstallHint(String key) {
        if (key == null) {
            return 0;
        }
        if (key.startsWith("Inj#")) {
            String k = key.substring(4);
            Inj.set(k, false);
            return 1;
        }
        if (key.startsWith("Sens#")) {
            Sens.on = false;
            return 1;
        }
        if (key.startsWith("Swap#")) {
            Swap.texOn = false;
            return 1;
        }
        if (key.startsWith("Net#")) {
            Net.outOn = false;
            Net.inOn = false;
            Net.save(null);
            return 1;
        }
        return 0;
    }

    public static String tips() {
        return "共 N 层是正常的：Xposed 允许多个模块挂同一个方法，链式执行，各干各的。\n"
                + "冲突是另一回事：同一个方法上有多层都在改结果（setResult 或整体替换），后设的会把先设的盖掉，这时候功能会莫名其妙不生效，必须只留一个。\n"
                + "高风险的几家：AssetManager#open（挂资源替换的地方）、Activity#onCreate/onResume（面板和快捷键挂这里）、Socket/SSL（抓包）、Toast#show、SensorManager#registerListener、ImageConversion#LoadImage。";
    }
}
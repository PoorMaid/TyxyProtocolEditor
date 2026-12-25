package com.tyxy.ga;

public class Rec {

    public static volatile boolean on = true;
    static final StringBuilder B = new StringBuilder();

    static String ts() {
        try {
            return new java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(new java.util.Date());
        } catch (Throwable t) {
            return "";
        }
    }

    public static void add(String s) {
        if (!on || s == null) {
            return;
        }
        synchronized (B) {
            if (B.length() > 90000) {
                B.delete(0, 30000);
            }
            B.append(ts()).append(' ').append(s).append('\n');
        }
    }

    public static String dump() {
        synchronized (B) {
            return B.toString();
        }
    }

    public static String tail(int n) {
        if (n < 1) {
            n = 1;
        }
        String all;
        synchronized (B) {
            all = B.toString();
        }
        if (all.length() == 0) {
            return "";
        }
        String[] ls = all.split("\n");
        int st = ls.length > n ? ls.length - n : 0;
        StringBuilder sb = new StringBuilder();
        for (int i = st; i < ls.length; i++) {
            sb.append(ls[i]).append('\n');
        }
        return sb.toString();
    }

    public static int lines() {
        synchronized (B) {
            String s = B.toString();
            if (s.length() == 0) {
                return 0;
            }
            int n = 1;
            for (int i = 0; i < s.length(); i++) {
                if (s.charAt(i) == '\n') {
                    n++;
                }
            }
            return n;
        }
    }

    public static void clear() {
        synchronized (B) {
            B.setLength(0);
        }
    }

    public static String save(int n) {
        try {
            java.io.File d = Cfg.DIR;
            if (d == null) {
                return "没有数据目录";
            }
            d.mkdirs();
            java.io.File f = new java.io.File(d, "log-" + System.currentTimeMillis() + ".txt");
            java.io.FileOutputStream o = new java.io.FileOutputStream(f);
            o.write(tail(n).getBytes("UTF-8"));
            o.flush();
            o.close();
            return f.getAbsolutePath();
        } catch (Throwable t) {
            return "写不出去：" + t;
        }
    }
}

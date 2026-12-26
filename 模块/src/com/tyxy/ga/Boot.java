package com.tyxy.ga;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.util.ArrayList;

public class Boot {

    static File file() {
        try {
            File d = Cfg.DIR;
            if (d == null) {
                return null;
            }
            d.mkdirs();
            return new File(d, "boot.txt");
        } catch (Throwable t) {
            return null;
        }
    }

    static java.util.concurrent.ConcurrentHashMap<String, Long> lastAt = new java.util.concurrent.ConcurrentHashMap<String, Long>();

    public static void log(String pkg, String step) {
        try {
            String key = (pkg == null ? "?" : pkg) + "|" + (step == null ? "" : step);
            Long t0 = lastAt.get(key);
            long nw = System.currentTimeMillis();
            if (t0 != null && nw - t0.longValue() < 3000L) {
                return;
            }
            if (lastAt.size() > 200) {
                lastAt.clear();
            }
            lastAt.put(key, Long.valueOf(nw));
        } catch (Throwable t) {
        }
        File f = file();
        if (f == null) {
            return;
        }
        try {
            Cfg.append(f.getName(), now() + " " + pkg + " " + step);
            if (f.length() > 60000) {
                String all = Cfg.read(f);
                if (all.length() > 20000) {
                    all = all.substring(all.length() - 16000);
                }
                FileOutputStream o = null;
                OutputStreamWriter w = null;
                try {
                    o = new FileOutputStream(f);
                    w = new OutputStreamWriter(o, "UTF-8");
                    w.write(all);
                    w.flush();
                } catch (Throwable t) {
                } finally {
                    try { if (w != null) w.close(); } catch (Throwable t) {
                    }
                    try { if (o != null) o.close(); } catch (Throwable t) {
                    }
                }
            }
        } catch (Throwable t) {
        }
    }

    static String now() {
        try {
            java.text.SimpleDateFormat s = new java.text.SimpleDateFormat("MM-dd HH:mm:ss");
            return s.format(new java.util.Date());
        } catch (Throwable t) {
            return String.valueOf(System.currentTimeMillis() / 1000);
        }
    }

    public static ArrayList<String> tail(int max) {
        ArrayList<String> o = new ArrayList<String>();
        File f = file();
        if (f == null) {
            return o;
        }
        String s = Cfg.read(f);
        if (s.length() == 0) {
            return o;
        }
        String[] ls = s.split("\n");
        int start = ls.length - max;
        if (start < 0) {
            start = 0;
        }
        for (int i = start; i < ls.length; i++) {
            if (ls[i].trim().length() > 0) {
                o.add(ls[i]);
            }
        }
        return o;
    }

    public static void clear() {
        File f = file();
        if (f == null) {
            return;
        }
        FileOutputStream o = null;
        try {
            o = new FileOutputStream(f);
            o.write(new byte[0]);
        } catch (Throwable t) {
        } finally {
            try { if (o != null) o.close(); } catch (Throwable t) {
            }
        }
    }

    public static int fatal(String pkg) {
        File f = file();
        if (f == null || pkg == null) {
            return 0;
        }
        String s = Cfg.read(f);
        if (s.length() == 0) {
            return 0;
        }
        int last = s.lastIndexOf(pkg + " ok");
        if (last >= 0) {
            s = s.substring(last);
        }
        int n = 0;
        String[] ls = s.split("\n");
        for (int i = 0; i < ls.length; i++) {
            if (ls[i].indexOf("fatal") >= 0 || ls[i].indexOf(" crash ") >= 0) {
                n++;
            }
        }
        return n;
    }

    public static int crashCount(String pkg) {
        File f = file();
        if (f == null || pkg == null) {
            return 0;
        }
        String s = Cfg.read(f);
        if (s.length() == 0) {
            return 0;
        }
        int last = s.lastIndexOf(pkg + " ok");
        if (last >= 0) {
            s = s.substring(last);
        }
        int n = 0;
        String[] ls = s.split("\n");
        for (int i = 0; i < ls.length; i++) {
            if (ls[i].indexOf(" crash ") >= 0) {
                n++;
            }
        }
        return n;
    }

    public static String lastLine(String pkg) {
        File f = file();
        if (f == null || pkg == null) {
            return "";
        }
        String s = Cfg.read(f);
        String[] ls = s.split("\n");
        for (int i = ls.length - 1; i >= 0; i--) {
            if (ls[i].indexOf(pkg + " ") >= 0) {
                return ls[i];
            }
        }
        return "";
    }

    public static void safe(boolean on) {
        Cfg.safe = on;
        Cfg.put("safe", on ? "1" : "0");
    }
}

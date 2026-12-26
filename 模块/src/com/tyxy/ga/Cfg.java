package com.tyxy.ga;

import android.content.Context;
import android.os.Environment;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.LinkedHashMap;

public class Cfg {

    public static File DIR;
    public static final Object LOCK = new Object();
    private static final LinkedHashMap<String, String> map = new LinkedHashMap<String, String>();
    public static boolean enabled = true;
    public static boolean autostart = false;
    public static String scriptText = "";
    public static String hookText = "";
    public static String allow = "*";
    public static String deny = "";
    public static boolean safe = false;
    public static int delay = 0;
    public static boolean low = false;
    public static boolean webInj = true;
    public static boolean jsBall = false;
    public static boolean sysBall = false;
    public static boolean lean = true;
    public static int arSec = 0;


    static final String SAMPLE = "log 框架就绪\nwait 800\n";

    public static File dir(Context c) {
        if (DIR != null) {
            return DIR;
        }
        File d = null;
        try {
            d = new File(Environment.getExternalStorageDirectory(), "Download/TYXY/" + tag());
            if (!d.exists()) {
                d.mkdirs();
            }
            if (!d.isDirectory() || !d.canWrite()) {
                d = null;
            }
        } catch (Throwable t) {
            d = null;
        }
        if (d == null && c != null) {
            try {
                d = c.getExternalFilesDir(null);
            } catch (Throwable t) {
                d = null;
            }
            if (d == null) {
                d = c.getFilesDir();
            }
            d = new File(d, "ga");
            if (!d.exists()) {
                d.mkdirs();
            }
        }
        DIR = d;
        return d;
    }

    static String tag() {
        String p = Env.selfPkg();
        if (p == null || p.length() == 0 || "com.tyxy.ga".equals(p)) {
            return "ga";
        }
        return "ga_" + p;
    }

    public static void load(Context c) {
        File d = dir(c);
        if (d == null) {
            return;
        }
        synchronized (LOCK) {
            map.clear();
            String cfg = read(new File(d, "config.txt"));
            String[] ls = cfg.split("\n");
            for (int i = 0; i < ls.length; i++) {
                String s = ls[i].trim();
                int p = s.indexOf('=');
                if (p > 0) {
                    map.put(s.substring(0, p).trim(), s.substring(p + 1).trim());
                }
            }
        }
        enabled = !"0".equals(get("enabled", "1"));
        autostart = "1".equals(get("autostart", "0"));
        allow = get("packages", "*");
        deny = get("deny", "");
        safe = "1".equals(get("safe", "0"));
        low = "1".equals(get("low", "0"));
        webInj = !"0".equals(get("webinj", "1"));
        jsBall = "1".equals(get("jsball", "0"));
        sysBall = "1".equals(get("sysball", "0"));
        lean = "1".equals(get("lean", "1"));
        try {
            arSec = Integer.parseInt(get("autoref", "0"));
        } catch (Throwable ta) {
            arSec = 0;
        }
        if (arSec < 0) {
            arSec = 0;
        }
        delay = getInt("delay", 0);
        if (delay < 0) {
            delay = 0;
        }
        if (delay > 15000) {
            delay = 15000;
        }
        scriptText = read(new File(d, "main.txt"));
        if (scriptText.length() == 0) {
            scriptText = SAMPLE;
            save("main.txt", scriptText);
        }
        hookText = read(new File(d, "hook.txt"));
        try {
            Mem.fzMode = getInt("fzmode", 0);
            Mem.fzLo = Double.parseDouble(get("fzlo", "1"));
            Mem.fzHi = Double.parseDouble(get("fzhi", "100"));
        } catch (Throwable t) {
        }
    }

    static long stamp = -1;
    static long quiet;

    public static long fileStamp() {
        try {
            File f = new File(dir(null), "config.txt");
            if (!f.isFile()) {
                return 0;
            }
            return f.lastModified() * 1000L + f.length();
        } catch (Throwable t) {
            return 0;
        }
    }

    public static boolean reloadIfChanged() {
        if (System.currentTimeMillis() - quiet < 1500) {
            return false;
        }
        long s = fileStamp();
        if (s == stamp) {
            return false;
        }
        stamp = s;
        try {
            load(null);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static void markQuiet() {
        quiet = System.currentTimeMillis();
        stamp = fileStamp();
    }

    public static void put(String k, String v) {
        if (k == null || v == null) {
            return;
        }
        synchronized (LOCK) {
            map.put(k, v);
            StringBuilder b = new StringBuilder();
            java.util.Iterator<String> it = map.keySet().iterator();
            while (it.hasNext()) {
                String key = it.next();
                String val = map.get(key);
                if (key == null || val == null) {
                    continue;
                }
                b.append(key).append('=').append(val).append('\n');
            }
            save("config.txt", b.toString());
        }
        stamp = fileStamp();
        quiet = System.currentTimeMillis();
        enabled = !"0".equals(get("enabled", "1"));
        autostart = "1".equals(get("autostart", "0"));
        allow = get("packages", "*");
        deny = get("deny", "");
        safe = "1".equals(get("safe", "0"));
        low = "1".equals(get("low", "0"));
        webInj = !"0".equals(get("webinj", "1"));
        jsBall = "1".equals(get("jsball", "0"));
        sysBall = "1".equals(get("sysball", "0"));
        lean = "1".equals(get("lean", "1"));
    }

    public static boolean isEmpty() {
        synchronized (LOCK) {
            return map.isEmpty();
        }
    }

    public static void clear() {
        synchronized (LOCK) {
            map.clear();
        }
    }

    public static boolean inj(String k, boolean d) {
        return "1".equals(get("inj_" + k, d ? "1" : "0"));
    }

    public static void setInj(String k, boolean b) {
        put("inj_" + k, b ? "1" : "0");
    }

    public static String get(String k, String def) {
        synchronized (LOCK) {
            String v = map.get(k);
            return v == null ? def : v;
        }
    }

    public static int getInt(String k, int def) {
        try {
            return Integer.parseInt(get(k, String.valueOf(def)));
        } catch (Throwable t) {
            return def;
        }
    }

    public static boolean denied(String pkg) {
        if (pkg == null || deny == null || deny.length() == 0) {
            return false;
        }
        String[] ls = deny.split(",");
        for (int i = 0; i < ls.length; i++) {
            String s = ls[i].trim();
            if (s.length() > 0 && s.equals(pkg)) {
                return true;
            }
        }
        return false;
    }

    public static boolean allowPkg(String pkg) {
        if (pkg == null || pkg.length() == 0) {
            return false;
        }
        if (denied(pkg)) {
            return false;
        }
        if (allow.length() == 0 || "*".equals(allow)) {
            return true;
        }
        String[] ls = allow.split(",");
        for (int i = 0; i < ls.length; i++) {
            String s = ls[i].trim();
            if (s.length() == 0) {
                continue;
            }
            if (s.equals(pkg) || pkg.startsWith(s)) {
                return true;
            }
        }
        return false;
    }

    public static void save(String name, String text) {
        try {
            File d = DIR;
            if (d == null) {
                return;
            }
            FileOutputStream fo = new FileOutputStream(new File(d, name));
            fo.write(text.getBytes("UTF-8"));
            fo.close();
        } catch (Throwable t) {
        }
    }

    public static void append(String name, String line) {
        if (DIR == null || name == null) {
            return;
        }
        try {
            File f = new File(DIR, name);
            boolean needNl = false;
            if (f.exists() && f.length() > 0) {
                java.io.RandomAccessFile r = new java.io.RandomAccessFile(f, "r");
                try {
                    r.seek(f.length() - 1);
                    needNl = r.read() != '\n';
                } finally {
                    r.close();
                }
            }
            java.io.FileOutputStream o = new java.io.FileOutputStream(f, true);
            String t = (needNl ? "\n" : "") + (line == null ? "" : line) + "\n";
            o.write(t.getBytes("UTF-8"));
            o.flush();
            o.close();
        } catch (Throwable t) {
        }
    }

    public static String read(File f) {
        FileInputStream in = null;
        try {
            if (f == null || !f.exists()) {
                return "";
            }
            in = new FileInputStream(f);
            return all(in);
        } catch (Throwable t) {
            return "";
        } finally {
            try {
                if (in != null) {
                    in.close();
                }
            } catch (Throwable t) {
            }
        }
    }

    static String all(InputStream in) throws Exception {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] b = new byte[8192];
        int n;
        while ((n = in.read(b)) > 0) {
            bo.write(b, 0, n);
        }
        return new String(bo.toByteArray(), "UTF-8");
    }
}
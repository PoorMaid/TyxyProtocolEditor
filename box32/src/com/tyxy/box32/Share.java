package com.tyxy.box32;

import android.os.Environment;
import android.os.FileObserver;

import java.io.File;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class Share {

    static final ConcurrentHashMap<String, String> M = new ConcurrentHashMap<String, String>();
    static volatile long at;
    static FileObserver ob;

    public static File dir() {
        File d = new File(Environment.getExternalStorageDirectory(), "LizardBox");
        if (!d.exists()) {
            d.mkdirs();
        }
        return d;
    }

    public static File file() {
        return new File(dir(), "set.txt");
    }

    public static File scope() {
        return new File(dir(), "xp_scope.txt");
    }

    public static synchronized void load() {
        M.clear();
        File f = file();
        if (!f.isFile() || f.length() <= 0 || f.length() > 262144) {
            at = System.currentTimeMillis();
            return;
        }
        try {
            String raw = Io.readTextAll(f, 262144);
            String[] ls = raw.split("\n");
            for (int i = 0; i < ls.length; i++) {
                String t = ls[i].trim();
                if (t.length() == 0 || t.startsWith("#")) {
                    continue;
                }
                int p = t.indexOf('=');
                if (p <= 0) {
                    continue;
                }
                M.put(t.substring(0, p).trim(), t.substring(p + 1).trim());
            }
        } catch (Throwable t) {
        }
        at = System.currentTimeMillis();
    }

    static synchronized void ensure() {
        if (M.isEmpty()) {
            load();
        }
    }

    public static String get(String k, String def) {
        ensure();
        String v = M.get(k);
        return v == null || v.length() == 0 ? def : v;
    }

    public static boolean has(String k) {
        ensure();
        String v = M.get(k);
        return v != null && v.length() > 0;
    }

    public static int getInt(String k, int def) {
        try {
            return Integer.parseInt(get(k, ""));
        } catch (Throwable t) {
            return def;
        }
    }

    public static boolean getBool(String k, boolean def) {
        String v = get(k, "");
        if (v.length() == 0) {
            return def;
        }
        return "1".equals(v) || "true".equals(v);
    }

    public static synchronized void put(String k, String v) {
        if (k == null || k.length() == 0) {
            return;
        }
        ensure();
        StringBuilder sb = new StringBuilder();
        boolean hit = false;
        for (Map.Entry<String, String> e : M.entrySet()) {
            if (e.getKey().equals(k)) {
                sb.append(k).append('=').append(v == null ? "" : v).append('\n');
                hit = true;
            } else {
                sb.append(e.getKey()).append('=').append(e.getValue()).append('\n');
            }
        }
        if (!hit) {
            sb.append(k).append('=').append(v == null ? "" : v).append('\n');
        }
        M.put(k, v == null ? "" : v);
        try {
            Io.writeAtomic(file(), Io.u8(sb.toString()));
        } catch (Throwable t) {
        }
    }

    public static synchronized void putAll(String[] kv) {
        if (kv == null) {
            return;
        }
        for (int i = 0; i + 1 < kv.length; i += 2) {
            put(kv[i], kv[i + 1]);
        }
    }

    public static boolean fresher(long t) {
        File f = file();
        return f.isFile() && f.lastModified() > t;
    }

    public static void watch(final Runnable cb) {
        if (ob != null) {
            return;
        }
        try {
            ob = new FileObserver(dir().getAbsolutePath(), FileObserver.MODIFY | FileObserver.CLOSE_WRITE | FileObserver.CREATE) {
                public void onEvent(int e, String p) {
                    if (p == null) {
                        return;
                    }
                    if (!p.equals("set.txt") && !p.equals("xp_scope.txt")) {
                        return;
                    }
                    try {
                        if (System.currentTimeMillis() - at < 350) {
                            return;
                        }
                        if (p.equals("set.txt")) {
                            load();
                        }
                        if (cb != null) {
                            cb.run();
                        }
                    } catch (Throwable t) {
                    }
                }
            };
            ob.startWatching();
        } catch (Throwable t) {
            ob = null;
        }
    }
}
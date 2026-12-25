package com.tyxy.box;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;

final class Own {

    private static final int TTL = 2000;
    private static final HashMap<String, Object[]> C = new HashMap<String, Object[]>();
    private static HashSet<String> N;
    private static long at;

    private Own() {
    }

    static File dir() {
        return new File(Share.dir(), "scope");
    }

    static File fileOf(String pkg) {
        return new File(dir(), pkg.replace('/', '_') + ".txt");
    }

    static synchronized HashSet<String> names() {
        long nw = System.currentTimeMillis();
        if (N != null && nw - at < TTL) {
            return N;
        }
        HashSet<String> s = new HashSet<String>();
        try {
            File[] fs = dir().listFiles();
            if (fs != null) {
                for (int i = 0; i < fs.length; i++) {
                    String n = fs[i].getName();
                    if (n.endsWith(".txt") && n.length() > 4) {
                        s.add(n.substring(0, n.length() - 4));
                    }
                }
            }
        } catch (Throwable t) {
        }
        N = s;
        at = nw;
        return s;
    }

    static synchronized void invalidate() {
        N = null;
        at = 0;
        C.clear();
    }

    static boolean has(String pkg) {
        return pkg != null && pkg.length() > 0 && names().contains(pkg.replace('/', '_'));
    }

    static synchronized ArrayList<String> lines(String pkg) {
        ArrayList<String> out = new ArrayList<String>();
        if (pkg == null || pkg.length() == 0 || !has(pkg)) {
            return out;
        }
        File f = fileOf(pkg);
        long mt = f.lastModified();
        Object[] c = C.get(pkg);
        if (c != null && ((Long) c[0]).longValue() == mt) {
            return cast(c[1]);
        }
        try {
            if (f.isFile() && f.length() > 0 && f.length() <= 65536) {
                String raw = Io.readTextAll(f, 65536);
                String[] ls = raw.split("\n");
                for (int i = 0; i < ls.length; i++) {
                    String t = ls[i].trim();
                    if (t.length() > 0 && !t.startsWith("#")) {
                        out.add(t);
                    }
                }
            }
        } catch (Throwable t) {
        }
        if (C.size() > 64) {
            C.clear();
        }
        C.put(pkg, new Object[]{Long.valueOf(mt), out});
        return out;
    }

    @SuppressWarnings("unchecked")
    private static ArrayList<String> cast(Object o) {
        return (ArrayList<String>) o;
    }

    static boolean in(String pkg, String mp) {
        ArrayList<String> ls = lines(pkg);
        for (int i = 0; i < ls.size(); i++) {
            if (mp.equals(ls.get(i))) {
                return true;
            }
        }
        return false;
    }

    static String body(String pkg) {
        ArrayList<String> ls = lines(pkg);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ls.size(); i++) {
            if (i > 0) {
                sb.append('\n');
            }
            sb.append(ls.get(i));
        }
        return sb.toString();
    }

    static synchronized boolean set(String pkg, String mp, boolean on) {
        File d = dir();
        if (!d.exists()) {
            d.mkdirs();
        }
        File f = fileOf(pkg);
        ArrayList<String> keep = new ArrayList<String>();
        boolean had = false;
        try {
            if (f.isFile() && f.length() > 0 && f.length() <= 65536) {
                String raw = Io.readTextAll(f, 65536);
                String[] ls = raw.split("\n");
                for (int i = 0; i < ls.length; i++) {
                    String t = ls[i].trim();
                    if (t.length() == 0) {
                        continue;
                    }
                    if (t.startsWith("#")) {
                        keep.add(t);
                        continue;
                    }
                    if (t.equals(mp)) {
                        had = true;
                        continue;
                    }
                    keep.add(t);
                }
            }
        } catch (Throwable t) {
        }
        if (on && !had) {
            keep.add(mp);
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < keep.size(); i++) {
            sb.append(keep.get(i)).append('\n');
        }
        try {
            Io.writeAtomic(f, Io.u8(sb.toString()));
            invalidate();
            return f.exists();
        } catch (Throwable t) {
            invalidate();
            return false;
        }
    }

    static synchronized boolean del(String pkg) {
        boolean ok = false;
        try {
            File f = fileOf(pkg);
            ok = !f.exists() || f.delete();
        } catch (Throwable t) {
        }
        invalidate();
        return ok;
    }

    static int count() {
        return names().size();
    }
}
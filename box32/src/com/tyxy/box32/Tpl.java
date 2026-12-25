package com.tyxy.box32;

import android.os.Environment;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;

public class Tpl {

    public static File dir() {
        File d = new File(Environment.getExternalStorageDirectory(), "LizardBox/tpl");
        if (!d.exists()) {
            d.mkdirs();
        }
        return d;
    }

    static String clean(String name) {
        if (name == null) {
            return "";
        }
        String s = name.trim();
        s = s.replace('/', '_').replace('\\', '_').replace(':', '_').replace('*', '_')
                .replace('?', '_').replace('"', '_').replace('<', '_').replace('>', '_').replace('|', '_');
        if (s.length() > 40) {
            s = s.substring(0, 40);
        }
        return s;
    }

    public static File fileOf(String name) {
        String s = clean(name);
        if (s.length() == 0) {
            return null;
        }
        return new File(dir(), s + ".txt");
    }

    public static ArrayList<String> names() {
        ArrayList<String> out = new ArrayList<String>();
        File[] fs = dir().listFiles();
        if (fs == null) {
            return out;
        }
        for (int i = 0; i < fs.length; i++) {
            String n = fs[i].getName();
            if (fs[i].isFile() && n.endsWith(".txt") && n.length() > 4) {
                out.add(n.substring(0, n.length() - 4));
            }
        }
        Collections.sort(out);
        return out;
    }

    static String read(File f) {
        return Io.readTextAll(f, 262144);
    }

    static final java.util.HashMap<String, Object[]> C = new java.util.HashMap<String, Object[]>();
    static final int MAXPKG = 5000;

    public static ArrayList<String> of(String name) {
        ArrayList<String> out = new ArrayList<String>();
        File f = fileOf(name);
        if (f == null) {
            return out;
        }
        String gname = grpOf(name);
        long gmt = Grp.file().lastModified();
        String key = f.getAbsolutePath() + "|" + (gname.length() > 0 ? gname + "@" + gmt : "-");
        long mt = f.lastModified();
        synchronized (C) {
            Object[] c = C.get(key);
            if (c != null && ((Long) c[0]).longValue() == mt) {
                @SuppressWarnings("unchecked")
                ArrayList<String> hit = (ArrayList<String>) c[1];
                return new ArrayList<String>(hit);
            }
        }
        java.util.LinkedHashSet<String> set = new java.util.LinkedHashSet<String>();
        if (gname.length() > 0 && Grp.list().contains(gname)) {
            ArrayList<String> gm = Grp.members(gname);
            for (int i = 0; i < gm.size() && set.size() < MAXPKG; i++) {
                set.add(gm.get(i));
            }
            ArrayList<String> snap = new ArrayList<String>(set);
            synchronized (C) {
                if (C.size() > 12) {
                    C.clear();
                }
                C.put(key, new Object[]{Long.valueOf(mt), snap});
            }
            return snap;
        }
        String[] ls = read(f).split("\n");
        for (int i = 0; i < ls.length && set.size() < MAXPKG; i++) {
            String t = ls[i].trim();
            if (t.length() == 0 || t.startsWith("#") || t.indexOf(' ') >= 0) {
                continue;
            }
            set.add(t);
        }
        out.addAll(set);
        synchronized (C) {
            if (C.size() > 12) {
                C.clear();
            }
            C.put(key, new Object[]{Long.valueOf(mt), new ArrayList<String>(out)});
        }
        return out;
    }

    public static int count(String name) {
        return of(name).size();
    }

    public static String path(String name) {
        File f = fileOf(name);
        return f == null ? "" : f.getAbsolutePath();
    }

    public static boolean save(String name, ArrayList<String> pkgs) {
        File f = fileOf(name);
        if (f == null) {
            return false;
        }
        try {
            StringBuilder sb = new StringBuilder();
            sb.append("# 作用域模板 ").append(clean(name)).append("\n");
            if (pkgs != null) {
                for (int i = 0; i < pkgs.size(); i++) {
                    String p = pkgs.get(i);
                    if (p == null || p.trim().length() == 0) {
                        continue;
                    }
                    sb.append(p.trim()).append('\n');
                }
            }
            Io.writeAtomic(f, Io.u8(sb.toString()));
            return true;
        } catch (Throwable e) {
            return false;
        }
    }

    public static boolean saveGrp(String name, String g, ArrayList<String> snapshot) {
        File f = fileOf(name);
        if (f == null || g == null || g.length() == 0) {
            return false;
        }
        try {
            StringBuilder sb = new StringBuilder();
            sb.append("# 作用域模板 ").append(clean(name)).append(" @grp=").append(g).append("\n");
            if (snapshot != null) {
                for (int i = 0; i < snapshot.size(); i++) {
                    String p2 = snapshot.get(i);
                    if (p2 == null || p2.trim().length() == 0) {
                        continue;
                    }
                    sb.append(p2.trim()).append('\n');
                }
            }
            Io.writeAtomic(f, Io.u8(sb.toString()));
            return true;
        } catch (Throwable e) {
            return false;
        }
    }

    public static String grpOf(String name) {
        File f = fileOf(name);
        if (f == null) {
            return "";
        }
        String tx = read(f);
        int nl = tx.indexOf('\n');
        String h = nl > 0 ? tx.substring(0, nl) : tx;
        int q = h.indexOf("@grp=");
        if (q < 0) {
            return "";
        }
        return h.substring(q + 5).trim();
    }

    public static boolean isDynamic(String name) {
        return grpOf(name).length() > 0;
    }

    public static boolean drop(String name) {
        File f = fileOf(name);
        return f != null && f.isFile() && f.delete();
    }
}

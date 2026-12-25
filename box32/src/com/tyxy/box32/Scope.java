package com.tyxy.box32;

import android.content.Context;
import android.os.Environment;

import java.io.File;
import java.util.ArrayList;

public class Scope {

    public static File dir() {
        File d = new File(Environment.getExternalStorageDirectory(), "LizardBox/scope");
        if (!d.exists()) {
            d.mkdirs();
        }
        return d;
    }

    public static File fileOf(String pkg) {
        if (pkg == null || pkg.length() == 0) {
            return null;
        }
        return new File(dir(), pkg.replace('/', '_') + ".txt");
    }

    public static ArrayList<String> get(String pkg) {
        ArrayList<String> o = new ArrayList<String>();
        File f = fileOf(pkg);
        if (f == null || !f.isFile()) {
            return o;
        }
        try {
            String raw = Io.readTextAll(f, 262144);
            if (raw.length() <= 0) {
                return o;
            }
            String[] ls = raw.split("\n");
            for (int i = 0; i < ls.length; i++) {
                String t = ls[i].trim();
                if (t.length() > 0 && !t.startsWith("#")) {
                    o.add(t);
                }
            }
        } catch (Throwable t) {
        }
        return o;
    }

    public static boolean restricted(String pkg) {
        File f = fileOf(pkg);
        return f != null && f.isFile();
    }

    public static java.io.File xpFile() {
        return new File(Environment.getExternalStorageDirectory(), "LizardBox/xp_scope.txt");
    }

    public static String xpValue(String module) {
        File f = xpFile();
        if (!f.isFile()) {
            return null;
        }
        try {
            String raw = Io.readTextAll(f, 262144);
            if (raw.length() <= 0) {
                return null;
            }
            String[] ls = raw.split("\n");
            for (int i = 0; i < ls.length; i++) {
                String t = ls[i].trim();
                int p = t.indexOf('=');
                if (p > 0 && t.substring(0, p).trim().equals(module)) {
                    return t.substring(p + 1).trim();
                }
            }
        } catch (Throwable t) {
        }
        return null;
    }

    static boolean inList(String v, String pkg) {
        if (v == null) {
            return true;
        }
        if ("*".equals(v)) {
            return true;
        }
        String[] it = v.split(",");
        for (int i = 0; i < it.length; i++) {
            String one = it[i].trim();
            int p = one.indexOf('@');
            if (p > 0) {
                one = one.substring(0, p);
            }
            if (one.equals(pkg)) {
                return true;
            }
        }
        return false;
    }

    public static boolean check(String pkg, String module) {
        if (!restricted(pkg)) {
            return inList(xpValue(module), pkg);
        }
        ArrayList<String> ls = get(pkg);
        for (int i = 0; i < ls.size(); i++) {
            if (ls.get(i).equals(module)) {
                return true;
            }
        }
        return false;
    }

    public static boolean set(String pkg, String module, boolean on) {
        File f = fileOf(pkg);
        if (f == null) {
            return false;
        }
        ArrayList<String> ls = get(pkg);
        boolean has = false;
        for (int i = 0; i < ls.size(); i++) {
            if (ls.get(i).equals(module)) {
                has = true;
                if (!on) {
                    ls.remove(i);
                }
                break;
            }
        }
        if (on && !has) {
            ls.add(module);
        }
        try {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < ls.size(); i++) {
                sb.append(ls.get(i)).append("\n");
            }
            Io.writeAtomic(f, Io.u8(sb.toString()));
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean clear(String pkg) {
        File f = fileOf(pkg);
        return f != null && f.exists() && f.delete();
    }

    public static String dump() {
        File d = dir();
        File[] fs = d.listFiles();
        if (fs == null || fs.length == 0) {
            return "（没有按应用设过作用域，全部模块对所有应用生效）";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fs.length; i++) {
            String nm = fs[i].getName();
            if (!nm.endsWith(".txt")) {
                continue;
            }
            String pkg = nm.substring(0, nm.length() - 4);
            ArrayList<String> ls = get(pkg);
            sb.append(pkg).append("：");
            if (ls.size() == 0) {
                sb.append("（一个模块都不生效）");
            } else {
                for (int k = 0; k < ls.size(); k++) {
                    if (k > 0) {
                        sb.append(", ");
                    }
                    sb.append(ls.get(k));
                }
            }
            sb.append("\n");
        }
        return sb.length() == 0 ? "（没有按应用设过作用域）" : sb.toString();
    }

    public static String[] allPkgs() {
        File d = dir();
        File[] fs = d.listFiles();
        if (fs == null) {
            return new String[0];
        }
        ArrayList<String> o = new ArrayList<String>();
        for (int i = 0; i < fs.length; i++) {
            String nm = fs[i].getName();
            if (nm.endsWith(".txt")) {
                o.add(nm.substring(0, nm.length() - 4));
            }
        }
        return o.toArray(new String[0]);
    }

    public static void touch(Context c, String pkg) {
        File f = fileOf(pkg);
        if (f != null && !f.exists()) {
            try {
                f.createNewFile();
            } catch (Throwable t) {
            }
        }
    }
}
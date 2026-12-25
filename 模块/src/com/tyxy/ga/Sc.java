package com.tyxy.ga;

import android.os.Environment;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

public class Sc {

    public static File dir() {
        return new File(Environment.getExternalStorageDirectory(), "LizardBox");
    }

    public static File file() {
        return new File(dir(), "set.txt");
    }

    public static File scope() {
        return new File(dir(), "xp_scope.txt");
    }

    static void ensure() {
        File d = dir();
        if (!d.exists()) {
            d.mkdirs();
        }
    }

    public static String get(String key, String def) {
        File f = file();
        if (!f.isFile()) {
            return def;
        }
        try {
            FileInputStream in = new FileInputStream(f);
            byte[] b = new byte[(int) f.length()];
            int n = in.read(b);
            in.close();
            if (n <= 0) {
                return def;
            }
            String[] ls = new String(b, 0, n, "UTF-8").split("\n");
            for (int i = 0; i < ls.length; i++) {
                String t = ls[i].trim();
                int p = t.indexOf('=');
                if (p > 0 && t.substring(0, p).trim().equals(key)) {
                    return t.substring(p + 1).trim();
                }
            }
        } catch (Throwable t) {
        }
        return def;
    }

    public static int getInt(String key, int def) {
        try {
            return Integer.parseInt(get(key, String.valueOf(def)));
        } catch (Throwable t) {
            return def;
        }
    }

    public static boolean getBool(String key, boolean def) {
        String v = get(key, null);
        if (v == null) {
            return def;
        }
        return "1".equals(v) || "true".equals(v) || "on".equals(v);
    }

    public static synchronized boolean put(String key, String val) {
        ensure();
        File f = file();
        StringBuilder sb = new StringBuilder();
        boolean hit = false;
        try {
            if (f.isFile()) {
                FileInputStream in = new FileInputStream(f);
                byte[] b = new byte[(int) f.length()];
                int n = in.read(b);
                in.close();
                if (n > 0) {
                    String[] ls = new String(b, 0, n, "UTF-8").split("\n", -1);
                    for (int i = 0; i < ls.length; i++) {
                        String t = ls[i];
                        int p = t.indexOf('=');
                        if (p > 0 && t.substring(0, p).trim().equals(key)) {
                            if (!hit) {
                                sb.append(key).append('=').append(val == null ? "" : val).append('\n');
                                hit = true;
                            }
                            continue;
                        }
                        if (t.length() == 0) {
                            continue;
                        }
                        sb.append(t).append('\n');
                    }
                }
            }
            if (!hit) {
                sb.append(key).append('=').append(val == null ? "" : val).append('\n');
            }
            FileOutputStream o = new FileOutputStream(f, false);
            o.write(sb.toString().getBytes("UTF-8"));
            o.close();
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static String all() {
        File f = file();
        if (!f.isFile()) {
            return "";
        }
        try {
            FileInputStream in = new FileInputStream(f);
            byte[] b = new byte[(int) f.length()];
            int n = in.read(b);
            in.close();
            return n <= 0 ? "" : new String(b, 0, n, "UTF-8");
        } catch (Throwable t) {
            return "";
        }
    }

    public static String lkHash(String pw, String kind) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            md.update(("tyxy.box.lock." + kind + "|" + pw).getBytes("UTF-8"));
            byte[] d = md.digest();
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < d.length; i++) {
                String h = Integer.toHexString(d[i] & 0xff);
                if (h.length() == 1) {
                    sb.append('0');
                }
                sb.append(h);
            }
            return sb.toString();
        } catch (Throwable t) {
            return "";
        }
    }
}
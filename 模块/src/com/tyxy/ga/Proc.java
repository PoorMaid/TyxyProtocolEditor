package com.tyxy.ga;

import android.app.Activity;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.RandomAccessFile;
import java.util.ArrayList;

public class Proc {

    public static final String ALL = "*";

    public static String self() {
        try {
            RandomAccessFile f = new RandomAccessFile("/proc/self/cmdline", "r");
            byte[] b = new byte[256];
            int n = f.read(b);
            f.close();
            if (n <= 0) {
                return "";
            }
            int e = 0;
            while (e < n && b[e] != 0) {
                e++;
            }
            return new String(b, 0, e, "UTF-8");
        } catch (Throwable t) {
            return "";
        }
    }

    public static String selfStart() {
        try {
            RandomAccessFile f = new RandomAccessFile("/proc/self/stat", "r");
            byte[] b = new byte[1024];
            int n = f.read(b);
            f.close();
            if (n <= 0) {
                return "";
            }
            String s = new String(b, 0, n, "UTF-8");
            int k = s.lastIndexOf(')');
            if (k < 0) {
                return "";
            }
            String[] p = s.substring(k + 1).trim().split("\\s+");
            if (p.length < 20) {
                return "";
            }
            return p[19].trim();
        } catch (Throwable t) {
            return "";
        }
    }

    public static int selfPid() {
        try {
            return android.os.Process.myPid();
        } catch (Throwable t) {
            return 0;
        }
    }

    static String uid(int pid) {
        try {
            RandomAccessFile f = new RandomAccessFile("/proc/" + pid + "/status", "r");
            String line;
            while ((line = f.readLine()) != null) {
                if (line.startsWith("Uid:")) {
                    String[] p = line.trim().split("\\s+");
                    f.close();
                    return p.length > 1 ? p[1] : "";
                }
            }
            f.close();
        } catch (Throwable t) {
        }
        return "";
    }

    public static ArrayList<String> list() {
        ArrayList<String> out = new ArrayList<String>();
        String mine = "";
        try {
            mine = uid(selfPid());
        } catch (Throwable t) {
        }
        File d = new File("/proc");
        String[] ns = d.list();
        if (ns == null) {
            return out;
        }
        for (int i = 0; i < ns.length; i++) {
            String n = ns[i];
            if (n.length() == 0 || n.charAt(0) < '0' || n.charAt(0) > '9') {
                continue;
            }
            int pid;
            try {
                pid = Integer.parseInt(n);
            } catch (Throwable t) {
                continue;
            }
            String u = uid(pid);
            if (u.length() == 0) {
                continue;
            }
            if (mine.length() > 0 && !mine.equals(u)) {
                continue;
            }
            String name = cmd(pid);
            if (name.length() == 0) {
                continue;
            }
            out.add(pid + " " + name);
        }
        return out;
    }

    static String cmd(int pid) {
        try {
            RandomAccessFile f = new RandomAccessFile("/proc/" + pid + "/cmdline", "r");
            byte[] b = new byte[256];
            int n = f.read(b);
            f.close();
            if (n <= 0) {
                return "";
            }
            int e = 0;
            while (e < n && b[e] != 0) {
                e++;
            }
            return new String(b, 0, e, "UTF-8");
        } catch (Throwable t) {
            return "";
        }
    }

    static File file(Activity a) {
        File d = new File(a.getFilesDir(), "tyxy");
        if (!d.exists()) {
            d.mkdirs();
        }
        return new File(d, "proc.txt");
    }

    public static String bound(Activity a) {
        try {
            File f = file(a);
            if (!f.exists()) {
                return "";
            }
            byte[] b = new byte[(int) f.length()];
            FileInputStream fi = new FileInputStream(f);
            fi.read(b);
            fi.close();
            return new String(b, "UTF-8").trim();
        } catch (Throwable t) {
            return "";
        }
    }

    public static void bind(Activity a, String name) {
        try {
            FileOutputStream fo = new FileOutputStream(file(a));
            fo.write((name == null ? "" : name.trim()).getBytes("UTF-8"));
            fo.flush();
            fo.close();
        } catch (Throwable t) {
        }
    }

    public static volatile boolean strict;

    static File strictFile(Activity a) {
        File d = new File(a.getFilesDir(), "tyxy");
        if (!d.exists()) {
            d.mkdirs();
        }
        return new File(d, "strict.txt");
    }

    public static boolean strictOn(Activity a) {
        try {
            return strict || strictFile(a).exists();
        } catch (Throwable t) {
            return strict;
        }
    }

    public static void setStrict(Activity a, boolean b) {
        strict = b;
        try {
            File f = strictFile(a);
            if (b) {
                FileOutputStream fo = new FileOutputStream(f, false);
                fo.write("1".getBytes("UTF-8"));
                fo.flush();
                fo.close();
            } else {
                f.delete();
            }
        } catch (Throwable t) {
        }
    }

    public static boolean allow(Activity a) {
        if (!strictOn(a)) {
            return true;
        }
        String b = bound(a);
        if (b.length() == 0 || ALL.equals(b)) {
            return true;
        }
        String me = self();
        if (me.length() == 0) {
            return true;
        }
        if (b.equals(me)) {
            return true;
        }
        if (me.startsWith(b + ":")) {
            return true;
        }
        String low = me.toLowerCase(java.util.Locale.US);
        if (low.indexOf("blackbox") >= 0 || low.indexOf("niunaijun") >= 0 || low.indexOf("tyxy") >= 0) {
            return true;
        }
        if (!alive(b)) {
            return true;
        }
        return false;
    }

    static boolean alive(String name) {
        File d = new File("/proc");
        String[] ns = d.list();
        if (ns == null) {
            return true;
        }
        for (int i = 0; i < ns.length; i++) {
            String n = ns[i];
            if (n.length() == 0 || n.charAt(0) < '0' || n.charAt(0) > '9') {
                continue;
            }
            int pid;
            try {
                pid = Integer.parseInt(n);
            } catch (Throwable t) {
                continue;
            }
            String c = cmd(pid);
            if (c.equals(name) || c.startsWith(name + ":")) {
                return true;
            }
        }
        return false;
    }

    public static String state(Activity a) {
        String b = bound(a);
        String me = self();
        String tag = b.length() == 0 ? "未绑定（所有进程都出球）" : ALL.equals(b) ? "已绑定全部进程" : ("已绑定 " + b);
        return tag + " · 当前进程 " + me + " (" + selfPid() + ")";
    }
}
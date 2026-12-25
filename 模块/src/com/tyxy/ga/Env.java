package com.tyxy.ga;

import android.content.Context;
import android.os.Build;
import android.os.Process;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.ArrayList;

public class Env {

    static final String[] SU = {
            "/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su",
            "/system/sbin/su", "/vendor/bin/su", "/data/local/bin/su", "/data/local/xbin/su"
    };

    static final String[] MAGISK = {
            "/data/adb/magisk", "/data/adb/modules", "/sbin/.magisk", "/debug_ramdisk"
    };

    static final String[] CONTAINER = {
            "com.lody.virtual", "io.va.exposed", "me.weishu.exp", "com.excelliance",
            "io.virtualapp", "com.vphone", "com.bf.double", "com.parallel"
    };

    static Boolean rootCache;
    static String fwCache;
    static String cmdCache;

    static String selfCache;

    public static String apkPath() {
        try {
            ClassLoader cl = Main.class.getClassLoader();
            Class<?> c = cl.getClass();
            java.lang.reflect.Field pl = null;
            while (c != null && pl == null) {
                try {
                    pl = c.getDeclaredField("pathList");
                } catch (Throwable t) {
                    c = c.getSuperclass();
                }
            }
            if (pl == null) {
                return null;
            }
            pl.setAccessible(true);
            Object p = pl.get(cl);
            if (p == null) {
                return null;
            }
            java.lang.reflect.Field de = p.getClass().getDeclaredField("dexElements");
            de.setAccessible(true);
            Object[] arr = (Object[]) de.get(p);
            if (arr == null || arr.length == 0) {
                return null;
            }
            java.lang.reflect.Field fp = arr[0].getClass().getDeclaredField("path");
            fp.setAccessible(true);
            Object path = fp.get(arr[0]);
            if (path == null) {
                return null;
            }
            String s = String.valueOf(path);
            int i = s.indexOf(':');
            if (i > 0) {
                s = s.substring(0, i);
            }
            File f = new File(s);
            return f.isFile() ? f.getAbsolutePath() : null;
        } catch (Throwable t) {
            return null;
        }
    }

    public static String selfPkg() {
        if (selfCache != null) {
            return selfCache;
        }
        try {
            String ap = apkPath();
            Context c = Res.ctx();
            if (ap != null && c != null) {
                android.content.pm.PackageInfo pi = c.getPackageManager().getPackageArchiveInfo(ap, 0);
                if (pi != null && pi.packageName != null) {
                    selfCache = pi.packageName;
                    return selfCache;
                }
            }
        } catch (Throwable t) {
        }
        try {
            Context c = Res.ctx();
            if (c != null) {
                selfCache = c.getPackageName();
                return selfCache;
            }
        } catch (Throwable t2) {
        }
        selfCache = "com.tyxy.ga";
        return selfCache;
    }

    public static String cmdline() {
        if (cmdCache != null) {
            return cmdCache;
        }
        String r = "";
        try {
            BufferedReader b = new BufferedReader(new FileReader("/proc/self/cmdline"));
            String s = b.readLine();
            b.close();
            r = s == null ? "" : s.replace('\u0000', ' ').trim();
        } catch (Throwable t) {
        }
        if (r.length() == 0) {
            try {
                r = Process.myPid() + " " + (Context.class.getName());
            } catch (Throwable t) {
            }
        }
        cmdCache = r;
        return r;
    }

    public static boolean hasRoot() {
        if (rootCache != null) {
            return rootCache.booleanValue();
        }
        boolean ok = false;
        try {
            for (int i = 0; i < SU.length; i++) {
                File f = new File(SU[i]);
                if (f.exists()) {
                    ok = true;
                    break;
                }
            }
            if (!ok) {
                for (int i = 0; i < MAGISK.length; i++) {
                    if (new File(MAGISK[i]).exists()) {
                        ok = true;
                        break;
                    }
                }
            }
            if (!ok) {
                String tags = Build.TAGS;
                if (tags != null && tags.contains("test-keys")) {
                    ok = true;
                }
            }
        } catch (Throwable t) {
        }
        rootCache = Boolean.valueOf(ok);
        return ok;
    }

    public static String rootText() {
        if (!hasRoot()) {
            return "无（免 root 路线）";
        }
        if (new File("/data/adb/magisk").exists() || new File("/sbin/.magisk").exists()) {
            return "有（Magisk 系）";
        }
        return "有（su 可用）";
    }

    public static String framework() {
        if (fwCache != null) {
            return fwCache;
        }
        String r = null;
        try {
            Class.forName("de.robv.android.xposed.XposedBridge", false, Env.class.getClassLoader());
            r = "Xposed";
        } catch (Throwable t) {
        }
        if (r == null) {
            try {
                Class.forName("org.lsposed.lspd.core.Main", false, Env.class.getClassLoader());
                r = "LSPosed";
            } catch (Throwable t) {
            }
        }
        if (r == null) {
            try {
                Class.forName("de.robv.android.xposed.XposedHelpers", false, Env.class.getClassLoader());
                r = "EdXposed/太极";
            } catch (Throwable t) {
            }
        }
        String cl = cmdline().toLowerCase();
        if (r == null && cl.length() > 0) {
            for (int i = 0; i < CONTAINER.length; i++) {
                if (cl.contains(CONTAINER[i])) {
                    r = "免 root 容器";
                    break;
                }
            }
            if (r == null && cl.indexOf(':') >= 0) {
                r = "容器/多开进程";
            }
        }
        if (r == null) {
            r = "读不到框架类";
        }
        fwCache = r;
        return r;
    }

    public static String mode() {
        String f = framework();
        boolean rt = hasRoot();
        if (f.indexOf("容器") >= 0 || f.indexOf("多开") >= 0 || f.indexOf("读不到") >= 0) {
            return rt ? "免 root 容器 · 但本机有 root" : "免 root 容器";
        }
        return rt ? ("root · " + f) : ("免 root · " + f);
    }

    public static ArrayList<String> lines() {
        ArrayList<String> r = new ArrayList<String>();
        r.add("运行模式 " + mode());
        r.add("root " + rootText());
        r.add("框架 " + framework());
        r.add("进程 " + cmdline());
        r.add("安卓 " + Build.VERSION.RELEASE + " / SDK " + Build.VERSION.SDK_INT);
        r.add("机型 " + Build.MANUFACTURER + " " + Build.MODEL);
        return r;
    }

    public static String advice(Context c) {
        int v = Diag.xpVer();
        boolean pa = false;
        try {
            pa = Probe.active(c);
        } catch (Throwable t) {
        }
        if (v > 0) {
            return "框架类已连上，直接勾作用域就行。若某个应用一进就闪退，去工具页开「安全模式」再试，它只挂面板和弹窗过滤，其它全部不碰。";
        }
        if (pa) {
            return "注入过但读不到框架类，这是容器的常态：容器把模块塞进目标进程，不往你自己的进程放框架类。以「自身注入 / 目标注入」有记录为准，别纠结框架那一栏。";
        }
        if (hasRoot()) {
            return "本机有 root 但没连上框架：装 LSPosed，在模块列表里启用本模块，再勾作用域，然后强制停止目标应用后重开。";
        }
        return "没有 root：用 VirtualXposed / 太极这类免 root 容器，把本模块和目标应用同时装进容器并启用模块。容器的「模块」开关打开后，先重启容器再开应用。";
    }
}
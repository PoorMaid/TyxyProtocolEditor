package com.tyxy.ga;

import android.content.Context;
import android.os.Build;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class Stealth {

    public static boolean on = true;
    public static boolean usedMemfd;
    public static boolean usedUnlink;
    public static String how = "";
    public static String err = "";
    public static String libPath = "";

    static boolean rootMode() {
        try {
            return "full".equals(Cfg.get("runmode", ""));
        } catch (Throwable t) {
            return false;
        }
    }

    static void cfg() {
        try {
            on = "1".equals(Cfg.get("stealth", "1"));
        } catch (Throwable t) {
        }
    }

    public static void setOn(boolean b) {
        try {
            Cfg.put("stealth", b ? "1" : "0");
        } catch (Throwable t) {
        }
        on = b;
    }

    static String abi() {
        try {
            if (Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0) {
                String a = Build.SUPPORTED_ABIS[0];
                if (a != null && a.indexOf("64") >= 0) {
                    return "arm64-v8a";
                }
                if (a != null && a.length() > 0) {
                    return "armeabi-v7a";
                }
            }
        } catch (Throwable t) {
        }
        return "arm64-v8a";
    }

    static String moduleApk() {
        try {
            ClassLoader cl = Stealth.class.getClassLoader();
            Class<?> c0 = cl.getClass();
            Field pf = null;
            while (c0 != null && pf == null) {
                try {
                    pf = c0.getDeclaredField("pathList");
                } catch (Throwable t) {
                    c0 = c0.getSuperclass();
                }
            }
            if (pf == null) {
                return null;
            }
            pf.setAccessible(true);
            Object pl = pf.get(cl);
            if (pl == null) {
                return null;
            }
            Field ef = null;
            Class<?> pc = pl.getClass();
            while (pc != null && ef == null) {
                try {
                    ef = pc.getDeclaredField("dexElements");
                } catch (Throwable t) {
                    pc = pc.getSuperclass();
                }
            }
            if (ef == null) {
                return null;
            }
            ef.setAccessible(true);
            Object arr = ef.get(pl);
            if (arr == null || !arr.getClass().isArray()) {
                return null;
            }
            int n = java.lang.reflect.Array.getLength(arr);
            for (int i = 0; i < n; i++) {
                Object el = java.lang.reflect.Array.get(arr, i);
                if (el == null) {
                    continue;
                }
                Field ff = null;
                Class<?> ec = el.getClass();
                while (ec != null && ff == null) {
                    try {
                        ff = ec.getDeclaredField("path");
                    } catch (Throwable t) {
                        ec = ec.getSuperclass();
                    }
                }
                if (ff == null) {
                    continue;
                }
                ff.setAccessible(true);
                Object v = ff.get(el);
                if (v instanceof File) {
                    File f = (File) v;
                    if (f.isFile() && f.getName().endsWith(".apk")) {
                        return f.getAbsolutePath();
                    }
                }
            }
        } catch (Throwable t) {
        }
        try {
            Context c = Res.ctx();
            if (c != null) {
                String sd = c.getApplicationInfo().sourceDir;
                if (sd != null && sd.length() > 0) {
                    String self = c.getPackageName();
                    if (self != null && self.startsWith("com.tyxy")) {
                        return sd;
                    }
                }
            }
        } catch (Throwable t) {
        }
        return null;
    }

    static byte[] soBytes(String apk, String abi) {
        try {
            ZipFile z = new ZipFile(apk);
            ZipEntry e = z.getEntry("lib/" + abi + "/libtyxy.so");
            if (e == null) {
                z.close();
                return null;
            }
            InputStream in = z.getInputStream(e);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] b = new byte[65536];
            int n;
            while ((n = in.read(b)) > 0) {
                bo.write(b, 0, n);
            }
            in.close();
            z.close();
            return bo.toByteArray();
        } catch (Throwable t) {
            return null;
        }
    }

    static int memfd(String name, byte[] data) {
        try {
            Class<?> os = Class.forName("android.system.Os");
            java.lang.reflect.Method cr = os.getMethod("memfdCreate", String.class, int.class);
            Object fd = cr.invoke(null, name, 1);
            int f = ((Integer) fd).intValue();
            java.lang.reflect.Method wr = os.getMethod("write", int.class, byte[].class, int.class, int.class);
            int off = 0;
            while (off < data.length) {
                Object r = wr.invoke(null, f, data, off, data.length - off);
                int w = ((Integer) r).intValue();
                if (w <= 0) {
                    return -1;
                }
                off += w;
            }
            return f;
        } catch (Throwable t) {
            err = "memfd 不可用（系统版本低或接口被裁）";
            return -1;
        }
    }

    public static String loadLib() {
        cfg();
        if (!rootMode()) {
            how = "容器模式：走系统默认加载，不做加固";
            return how;
        }
        if (!on) {
            how = "加固开关关着，走系统默认加载";
            return how;
        }
        String apk = moduleApk();
        if (apk == null) {
            how = "拿不到模块安装包路径，走系统默认加载";
            return how;
        }
        byte[] so = soBytes(apk, abi());
        if (so == null || so.length == 0) {
            how = "包里没有对应架构的 so，走系统默认加载";
            return how;
        }
        if (Build.VERSION.SDK_INT >= 30) {
            int fd = memfd("tyxy", so);
            if (fd > 0) {
                try {
                    System.load("/proc/self/fd/" + fd);
                    usedMemfd = true;
                    how = "内存加载（memfd），磁盘上不留文件";
                    return how;
                } catch (Throwable t) {
                    err = "memfd 加载失败：" + t.getMessage();
                }
            }
        }
        try {
            Context c = Res.ctx();
            File dir = c != null ? c.getCacheDir() : new File("/data/local/tmp");
            File f = new File(dir, ".t" + (System.currentTimeMillis() % 10000) + ".so");
            FileOutputStream fo = new FileOutputStream(f);
            fo.write(so);
            fo.flush();
            fo.close();
            System.load(f.getAbsolutePath());
            libPath = f.getAbsolutePath();
            if (f.delete()) {
                usedUnlink = true;
                how = "加载后立刻删掉文件，maps 里只剩 (deleted)";
            } else {
                how = "加载好了，但文件删不掉";
            }
            return how;
        } catch (Throwable t) {
            err = t.toString();
            how = "自定义加载失败，走系统默认加载：" + t.getMessage();
            return how;
        }
    }

    static String[] mapsLines(String key) {
        try {
            FileInputStream in = new FileInputStream("/proc/self/maps");
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] b = new byte[65536];
            int n;
            while ((n = in.read(b)) > 0) {
                bo.write(b, 0, n);
            }
            in.close();
            String all = new String(bo.toByteArray(), "UTF-8");
            String[] ls = all.split("\n");
            java.util.ArrayList<String> hit = new java.util.ArrayList<String>();
            for (int i = 0; i < ls.length; i++) {
                if (key.length() == 0 || ls[i].indexOf(key) >= 0) {
                    hit.add(ls[i]);
                }
            }
            return hit.toArray(new String[hit.size()]);
        } catch (Throwable t) {
            return null;
        }
    }

    public static String status() {
        cfg();
        StringBuilder sb = new StringBuilder();
        sb.append("环境：").append(rootMode() ? "普通模式（root）" : "容器模式（免 root）").append('\n');
        sb.append("总开关：").append(on ? "开" : "关").append('\n');
        sb.append("这次加载：").append(how.length() == 0 ? "还没加载" : how).append('\n');
        if (err.length() > 0) {
            sb.append("回退原因：").append(err).append('\n');
        }
        String[] mine = mapsLines("libtyxy.so");
        if (mine == null) {
            sb.append("maps：读不到（容器里常这样，属于正常）\n");
        } else {
            sb.append("maps 里 libtyxy 相关行：").append(mine.length).append(" 条\n");
            for (int i = 0; i < mine.length && i < 3; i++) {
                sb.append("  ").append(mine[i]).append('\n');
            }
        }
        String[] xp = mapsLines("xposed");
        String[] ls = mapsLines("lsposed");
        int x = (xp == null ? 0 : xp.length) + (ls == null ? 0 : ls.length);
        sb.append("框架痕迹（xposed/lsposed）：").append(x).append(" 条\n");
        sb.append("\n三项做到什么程度：\n");
        sb.append("① 匿名加载：安卓 11 以上用 memfd，内存里直接映射，磁盘零文件；安卓 10 及以下退回「加载后立刻删文件」，maps 里只剩 (deleted)。\n");
        sb.append("② 抹路径：走的是①里的删文件，路径名不会以正常文件形式留着。\n");
        sb.append("③ /proc/self/mem：不做伪造。容器里系统本来就会拒（省得反检测看到「权限正常却读不了」这种更可疑的样子）；root 下如实显示当前进程能不能读。\n");
        sb.append("\n没做的是「改 libc 的 open/read 让别的进程读到的 maps 变成假内容」。那种做法要改 libc 代码页，一个字节错就让整个应用崩，收益和风险不成正比，所以用删文件和内存加载达到同样效果。");
        return sb.toString();
    }

    public static String traces() {
        StringBuilder sb = new StringBuilder();
        String[] keys = {"tyxy", "xposed", "lsposed", "riru", "magisk", "substrate"};
        for (int i = 0; i < keys.length; i++) {
            String[] ls = mapsLines(keys[i]);
            if (ls == null) {
                sb.append(keys[i]).append("：读不到 maps\n");
                continue;
            }
            sb.append(keys[i]).append("：").append(ls.length).append(" 条\n");
            for (int j = 0; j < ls.length && j < 4; j++) {
                sb.append("  ").append(ls[j]).append('\n');
            }
        }
        return sb.toString();
    }
}
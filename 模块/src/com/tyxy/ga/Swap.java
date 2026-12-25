package com.tyxy.ga;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

public class Swap {

    static final ArrayList<String[]> TEX = new ArrayList<String[]>();
    static boolean texLoaded;
    public static volatile boolean texOn = true;
    public static volatile int texHits;
    public static volatile int dirHits;
    public static volatile int restoreHits;

    static File f() {
        return Res.file("texmap.txt");
    }

    public static void loadTex() {
        if (texLoaded) {
            return;
        }
        texLoaded = true;
        synchronized (TEX) {
            TEX.clear();
            try {
                File x = f();
                if (x == null || !x.exists()) {
                    return;
                }
                byte[] d = new byte[(int) x.length()];
                FileInputStream fi = new FileInputStream(x);
                fi.read(d);
                fi.close();
                String[] ls = new String(d, "UTF-8").split("\n");
                for (int i = 0; i < ls.length; i++) {
                    String[] p = ls[i].split("\\|", 2);
                    if (p.length == 2 && p[0].length() > 0) {
                        TEX.add(new String[]{p[0], p[1]});
                    }
                }
            } catch (Throwable t) {
            }
        }
    }

    static void saveTex() {
        try {
            StringBuilder b = new StringBuilder();
            synchronized (TEX) {
                for (int i = 0; i < TEX.size(); i++) {
                    b.append(TEX.get(i)[0]).append('|').append(TEX.get(i)[1]).append('\n');
                }
            }
            File x = f();
            if (x == null) {
                return;
            }
            FileOutputStream fo = new FileOutputStream(x);
            fo.write(b.toString().getBytes("UTF-8"));
            fo.flush();
            fo.close();
        } catch (Throwable t) {
        }
    }

    public static int addTex(String name, String res) {
        if (name == null || name.trim().length() == 0 || res == null || res.length() == 0) {
            return 0;
        }
        String n = name.trim();
        loadTex();
        synchronized (TEX) {
            for (int i = 0; i < TEX.size(); i++) {
                if (TEX.get(i)[0].equals(n)) {
                    TEX.get(i)[1] = res;
                    saveTex();
                    return 1;
                }
            }
            TEX.add(new String[]{n, res});
        }
        saveTex();
        return 1;
    }

    public static int delTex(String name) {
        loadTex();
        synchronized (TEX) {
            for (int i = 0; i < TEX.size(); i++) {
                if (TEX.get(i)[0].equals(name)) {
                    TEX.remove(i);
                    saveTex();
                    return 1;
                }
            }
        }
        return 0;
    }

    public static String texText() {
        loadTex();
        StringBuilder b = new StringBuilder();
        synchronized (TEX) {
            for (int i = 0; i < TEX.size(); i++) {
                b.append('#').append(i).append(' ').append(TEX.get(i)[0]).append(" => ").append(TEX.get(i)[1]).append('\n');
            }
        }
        if (b.length() == 0) {
            return "还没有贴图映射";
        }
        return b.toString();
    }

    static String res(String name) {
        return name;
    }

    static byte[] bytes(String resName) {
        try {
            File x = new File(Res.dir(), resName);
            if (!x.exists() || x.length() <= 0 || x.length() > 64 * 1024 * 1024) {
                return null;
            }
            byte[] d = new byte[(int) x.length()];
            FileInputStream fi = new FileInputStream(x);
            int n = 0;
            while (n < d.length) {
                int r = fi.read(d, n, d.length - n);
                if (r <= 0) {
                    break;
                }
                n += r;
            }
            fi.close();
            return d;
        } catch (Throwable t) {
            return null;
        }
    }

    static String texName(Object o) {
        if (o == null) {
            return null;
        }
        try {
            Object v = XposedHelpers.getObjectField(o, "name");
            if (v != null) {
                return String.valueOf(v);
            }
        } catch (Throwable t) {
        }
        try {
            Object v = XposedHelpers.callMethod(o, "get_name");
            if (v != null) {
                return String.valueOf(v);
            }
        } catch (Throwable t) {
        }
        try {
            Object v = XposedHelpers.callMethod(o, "getName");
            if (v != null) {
                return String.valueOf(v);
            }
        } catch (Throwable t) {
        }
        return null;
    }

    public static void installUnity() {
        try {
            ClassLoader cl = Main.class.getClassLoader();
            Class<?> ic = XposedHelpers.findClassIfExists("UnityEngine.ImageConversion", cl);
            if (ic != null) {
                XposedBridge.hookAllMethods(ic, "LoadImage", new XC_MethodHook() {
                    protected void beforeHookedMethod(MethodHookParam p) {
                        try {
                            swap(p);
                        } catch (Throwable t) {
                        }
                    }
                });
                Matrix.add("Swap", "ImageConversion#LoadImage", true, true, null);
            }
            Class<?> t2 = XposedHelpers.findClassIfExists("UnityEngine.Texture2D", cl);
            if (t2 != null) {
                XposedBridge.hookAllMethods(t2, "LoadImage", new XC_MethodHook() {
                    protected void beforeHookedMethod(MethodHookParam p) {
                        try {
                            swap(p);
                        } catch (Throwable t) {
                        }
                    }
                });
                Matrix.add("Swap", "Texture2D#LoadImage", true, true, null);
            }
        } catch (Throwable t) {
            Rec.add("贴图替换挂不上：" + t.getMessage());
        }
    }

    static void swap(XC_MethodHook.MethodHookParam p) {
        if (!texOn) {
            return;
        }
        loadTex();
        Object[] a = p.args;
        if (a == null || a.length == 0) {
            return;
        }
        String name = texName(a[0]);
        if (name == null) {
            return;
        }
        String res = null;
        synchronized (TEX) {
            for (int i = 0; i < TEX.size(); i++) {
                if (TEX.get(i)[0].equals(name)) {
                    res = TEX.get(i)[1];
                    break;
                }
            }
        }
        if (res == null) {
            return;
        }
        byte[] d = bytes(res);
        if (d == null) {
            return;
        }
        for (int i = a.length - 1; i >= 0; i--) {
            if (a[i] instanceof byte[]) {
                a[i] = d;
                texHits++;
                return;
            }
        }
    }

    public static boolean glob(String pat, String name) {
        if (pat == null || pat.length() == 0 || pat.equals("*")) {
            return true;
        }
        String p = pat.toLowerCase(java.util.Locale.US);
        String n = name.toLowerCase(java.util.Locale.US);
        int pi = 0;
        int ni = 0;
        int st = -1;
        int mk = 0;
        while (ni < n.length()) {
            if (pi < p.length() && (p.charAt(pi) == '?' || p.charAt(pi) == n.charAt(ni))) {
                pi++;
                ni++;
            } else if (pi < p.length() && p.charAt(pi) == '*') {
                st = pi++;
                mk = ni;
            } else if (st >= 0) {
                pi = st + 1;
                ni = ++mk;
            } else {
                return false;
            }
        }
        while (pi < p.length() && p.charAt(pi) == '*') {
            pi++;
        }
        return pi == p.length();
    }

    public static int applyDir(String base, String glob, String resName, boolean deep) {
        if (base == null || base.trim().length() == 0 || resName == null || resName.length() == 0) {
            return 0;
        }
        File src = new File(Res.dir(), resName);
        if (!src.exists() || src.length() <= 0) {
            return 0;
        }
        int n = walk(new File(base.trim()), glob, resName, src, deep, 0);
        dirHits += n;
        return n;
    }

    static int walk(File d, String glob, String resName, File src, boolean deep, int depth) {
        if (d == null || !d.exists() || depth > 8) {
            return 0;
        }
        File[] ls = d.listFiles();
        if (ls == null) {
            return 0;
        }
        int n = 0;
        for (int i = 0; i < ls.length; i++) {
            File x = ls[i];
            try {
                if (x.isDirectory()) {
                    if (deep && !x.getName().startsWith(".")) {
                        n += walk(x, glob, resName, src, deep, depth + 1);
                    }
                    continue;
                }
                if (!glob(glob, x.getName())) {
                    continue;
                }
                if (!x.canWrite()) {
                    continue;
                }
                File bak = new File(x.getAbsolutePath() + ".tyxybak");
                if (!bak.exists()) {
                    copy(x, bak);
                }
                copy(src, x);
                Res.add("F", x.getAbsolutePath(), resName);
                n++;
            } catch (Throwable t) {
            }
        }
        return n;
    }

    static void copy(File a, File b) throws Exception {
        FileInputStream in = new FileInputStream(a);
        FileOutputStream out = new FileOutputStream(b);
        byte[] buf = new byte[16384];
        int n;
        while ((n = in.read(buf)) > 0) {
            out.write(buf, 0, n);
        }
        out.flush();
        out.close();
        in.close();
    }

    public static int restoreAll() {
        int n = 0;
        ArrayList<String[]> m = Res.maps();
        for (int i = 0; i < m.size(); i++) {
            String[] r = m.get(i);
            if (!"F".equals(r[0])) {
                continue;
            }
            if (Res.restoreFile(r[1])) {
                n++;
            }
        }
        restoreHits += n;
        return n;
    }

    public static String listText() {
        StringBuilder b = new StringBuilder();
        ArrayList<String[]> m = Res.maps();
        int n = 0;
        for (int i = 0; i < m.size(); i++) {
            String[] r = m.get(i);
            if (!"F".equals(r[0])) {
                continue;
            }
            n++;
            boolean bak = new File(r[1] + ".tyxybak").exists();
            b.append('#').append(n).append(' ').append(r[1]);
            b.append(bak ? "  [可还原]" : "  [已还原]");
            b.append("  ← ").append(r[2]).append('\n');
        }
        if (n == 0) {
            return "还没有换过文件";
        }
        return b.toString();
    }

    public static int count() {
        int n = 0;
        ArrayList<String[]> m = Res.maps();
        for (int i = 0; i < m.size(); i++) {
            if ("F".equals(m.get(i)[0])) {
                n++;
            }
        }
        return n;
    }

    public static String presetDir(String game) {
        if (game == null) {
            return "";
        }
        String g = game.toLowerCase(java.util.Locale.US);
        if (g.indexOf("unity") >= 0) {
            return "/sdcard/Android/data/<包名>/files";
        }
        if (g.indexOf("ue") >= 0 || g.indexOf("unreal") >= 0) {
            return "/sdcard/Android/data/<包名>/files/UE4Game";
        }
        return "/sdcard/Android/data/<包名>/files";
    }
}
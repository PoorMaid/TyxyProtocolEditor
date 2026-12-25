package com.tyxy.ga;

import android.content.Context;
import android.net.Uri;
import android.webkit.WebView;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;

public class Res {

    static Context APP;

    public static void init(Context c) {
        try {
            if (c != null) {
                APP = c.getApplicationContext();
            }
        } catch (Throwable t) {
        }
    }

    public static Context ctx() {
        if (APP != null) {
            return APP;
        }
        try {
            Class<?> at = Class.forName("android.app.ActivityThread");
            Object o = at.getMethod("currentApplication").invoke(null);
            if (o instanceof Context) {
                APP = (Context) o;
            }
        } catch (Throwable t) {
        }
        return APP;
    }

    public static File dir() {
        Context c = ctx();
        if (c == null) {
            return new File("/data/local/tmp/tyxyres");
        }
        File d = new File(c.getFilesDir(), "tyxy/res");
        if (!d.exists()) {
            d.mkdirs();
        }
        return d;
    }

    public static File file(String name) {
        return new File(dir(), name);
    }

    public static ArrayList<String> list() {
        ArrayList<String> out = new ArrayList<String>();
        File[] fs = dir().listFiles();
        if (fs == null) {
            return out;
        }
        for (int i = 0; i < fs.length; i++) {
            if (fs[i].isFile() && !fs[i].getName().endsWith(".txt")) {
                out.add(fs[i].getName() + "  " + (fs[i].length() / 1024) + "KB");
            }
        }
        return out;
    }

    public static String name(String line) {
        int i = line.indexOf("  ");
        return i > 0 ? line.substring(0, i) : line;
    }

    public static String importUri(Uri u) {
        Context c = ctx();
        if (c == null || u == null) {
            return "";
        }
        String nm = u.getLastPathSegment();
        if (nm == null) {
            nm = "res" + System.currentTimeMillis();
        }
        int slash = nm.lastIndexOf('/');
        if (slash >= 0) {
            nm = nm.substring(slash + 1);
        }
        if (nm.indexOf('.') < 0) {
            nm = nm + ".bin";
        }
        File out = new File(dir(), nm);
        if (out.exists()) {
            int dot = nm.lastIndexOf('.');
            String base = dot > 0 ? nm.substring(0, dot) : nm;
            String ext = dot > 0 ? nm.substring(dot) : "";
            int k = 2;
            while (out.exists() && k < 999) {
                out = new File(dir(), base + " (" + k + ")" + ext);
                k++;
            }
        }
        try {
            InputStream in = c.getContentResolver().openInputStream(u);
            if (in == null) {
                return "";
            }
            FileOutputStream fo = new FileOutputStream(out);
            byte[] b = new byte[16384];
            int n;
            long total = 0;
            while ((n = in.read(b)) > 0) {
                fo.write(b, 0, n);
                total += n;
                if (total > 64L * 1024 * 1024) {
                    fo.flush();
                    fo.close();
                    in.close();
                    out.delete();
                    return "";
                }
            }
            fo.flush();
            fo.close();
            in.close();
            if (out.length() == 0) {
                out.delete();
                return "";
            }
            return out.getName();
        } catch (Throwable t) {
            return "";
        }
    }

    public static boolean del(String name) {
        boolean d = new File(dir(), name).delete();
        try {
            ArrayList<String[]> m = maps();
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < m.size(); i++) {
                String[] r = m.get(i);
                if (r.length > 2 && name.equals(r[2])) {
                    continue;
                }
                b.append(r[0]).append('|').append(r[1]).append('|').append(r[2]).append('\n');
            }
            File f = mapFile();
            FileOutputStream fo = new FileOutputStream(f, false);
            fo.write(b.toString().getBytes("UTF-8"));
            fo.flush();
            fo.close();
        } catch (Throwable t) {
        }
        return d;
    }

    static File mapFile() {
        Context c = ctx();
        if (c == null) {
            return new File(dir(), "maps.txt");
        }
        File d = new File(c.getFilesDir(), "tyxy");
        if (!d.exists()) {
            d.mkdirs();
        }
        return new File(d, "maps.txt");
    }

    public static ArrayList<String[]> maps() {
        ArrayList<String[]> out = new ArrayList<String[]>();
        try {
            File f = mapFile();
            if (!f.exists()) {
                return out;
            }
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            FileInputStream fi = new FileInputStream(f);
            byte[] buf = new byte[4096];
            int r;
            while ((r = fi.read(buf)) > 0) {
                bo.write(buf, 0, r);
            }
            fi.close();
            String[] ls = new String(bo.toByteArray(), "UTF-8").split("\n");
            for (int i = 0; i < ls.length; i++) {
                String[] p = ls[i].split("\\|", 3);
                if (p.length == 3) {
                    out.add(p);
                }
            }
        } catch (Throwable t) {
        }
        return out;
    }

    static void save(ArrayList<String[]> m) {
        try {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < m.size(); i++) {
                b.append(m.get(i)[0]).append('|').append(m.get(i)[1]).append('|').append(m.get(i)[2]).append('\n');
            }
            FileOutputStream fo = new FileOutputStream(mapFile());
            fo.write(b.toString().getBytes("UTF-8"));
            fo.flush();
            fo.close();
        } catch (Throwable t) {
        }
    }

    public static void add(String kind, String target, String res) {
        ArrayList<String[]> m = maps();
        for (int i = 0; i < m.size(); i++) {
            if (m.get(i)[0].equals(kind) && m.get(i)[1].equals(target)) {
                m.get(i)[2] = res;
                save(m);
                return;
            }
        }
        m.add(new String[]{kind, target, res});
        save(m);
    }

    public static void remove(String kind, String target) {
        ArrayList<String[]> m = maps();
        for (int i = 0; i < m.size(); i++) {
            if (m.get(i)[0].equals(kind) && m.get(i)[1].equals(target)) {
                m.remove(i);
                save(m);
                return;
            }
        }
    }

    public static InputStream open(String path) {
        if (path == null) {
            return null;
        }
        ArrayList<String[]> m = maps();
        for (int i = 0; i < m.size(); i++) {
            String[] r = m.get(i);
            if (!"A".equals(r[0])) {
                continue;
            }
            String a = r[1];
            String b = a.startsWith("/") ? a.substring(1) : a;
            String p2 = path.startsWith("/") ? path.substring(1) : path;
            if (b.equals(p2) || a.equals(path)) {
                File f = new File(dir(), r[2]);
                if (f.exists() && f.length() > 0) {
                    try {
                        return new FileInputStream(f);
                    } catch (Throwable t) {
                    }
                }
            }
        }
        return null;
    }

    public static boolean replaceFile(String target, String res) {
        try {
            File src = new File(dir(), res);
            File dst = new File(target);
            if (!src.exists() || !dst.exists()) {
                return false;
            }
            File bak = new File(target + ".tyxybak");
            if (!bak.exists()) {
                copy(dst, bak);
            }
            copy(src, dst);
            add("F", target, res);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean restoreFile(String target) {
        try {
            File bak = new File(target + ".tyxybak");
            if (!bak.exists()) {
                return false;
            }
            copy(bak, new File(target));
            bak.delete();
            remove("F", target);
            return true;
        } catch (Throwable t) {
            return false;
        }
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

    static volatile boolean installed;

    public static void install() {
        if (installed) {
            return;
        }
        installed = true;
        boolean exact = false;
        try {
            exact = hookOpenInt();
            hookNonAsset();
        } catch (Throwable t) {
            Matrix.add("Res", "AssetManager#open(String,int)", true, false, String.valueOf(t));
        }
        if (!exact) {
            try {
                hookOpenAll();
            } catch (Throwable t) {
                Matrix.add("Res", "AssetManager#open(全部)", true, false, String.valueOf(t));
            }
        }
    }

    static void hookOpenAll() {
        try {
            de.robv.android.xposed.XposedBridge.hookAllMethods(android.content.res.AssetManager.class, "open", new de.robv.android.xposed.XC_MethodHook() {
                protected void beforeHookedMethod(MethodHookParam p) {
                    try {
                        Object a0 = p.args != null && p.args.length > 0 ? p.args[0] : null;
                        if (!(a0 instanceof String)) {
                            return;
                        }
                        InputStream in = open((String) a0);
                        if (in != null) {
                            p.setResult(in);
                        }
                    } catch (Throwable t) {
                    }
                }
            });
            Matrix.add("Res", "AssetManager#open(全部)", true, true, null);
        } catch (Throwable t) {
            Matrix.add("Res", "AssetManager#open(全部)", true, false, String.valueOf(t));
        }
    }

    static boolean hookOpenInt() {
        boolean ok = false;
        try {
            de.robv.android.xposed.XposedHelpers.findAndHookMethod(android.content.res.AssetManager.class, "open",
                    String.class, int.class, new de.robv.android.xposed.XC_MethodHook() {
                        protected void beforeHookedMethod(MethodHookParam p) {
                            try {
                                Object a0 = p.args != null && p.args.length > 0 ? p.args[0] : null;
                                if (!(a0 instanceof String)) {
                                    return;
                                }
                                InputStream in = open((String) a0);
                                if (in != null) {
                                    p.setResult(in);
                                }
                            } catch (Throwable t) {
                            }
                        }
                    });
            ok = true;
            Matrix.add("Res", "AssetManager#open(String,int)", true, true, null);
        } catch (Throwable t) {
            Matrix.add("Res", "AssetManager#open(String,int)", true, false, String.valueOf(t));
        }
        return ok;
    }

    static void hookNonAsset() {
        String[] names = {"openNonAsset", "openNonAssetFile"};
        for (int i = 0; i < names.length; i++) {
            try {
                de.robv.android.xposed.XposedHelpers.findAndHookMethod(android.content.res.AssetManager.class, names[i],
                        String.class, int.class, new de.robv.android.xposed.XC_MethodHook() {
                            protected void beforeHookedMethod(MethodHookParam p) {
                                try {
                                    Object a0 = p.args != null && p.args.length > 1 ? p.args[1] : null;
                                    if (!(a0 instanceof String)) {
                                        return;
                                    }
                                    InputStream in = open((String) a0);
                                    if (in != null) {
                                        p.setResult(in);
                                    }
                                } catch (Throwable t) {
                                }
                            }
                        });
                Matrix.add("Res", "AssetManager#" + names[i], true, true, null);
            } catch (Throwable t) {
                Matrix.add("Res", "AssetManager#" + names[i], true, false, String.valueOf(t));
            }
        }
    }

    public static java.util.ArrayList<String> apkEntries(String apk, String kw, int max) {
        java.util.ArrayList<String> o = new java.util.ArrayList<String>();
        java.util.zip.ZipFile z = null;
        try {
            z = new java.util.zip.ZipFile(apk);
            java.util.Enumeration<? extends java.util.zip.ZipEntry> en = z.entries();
            int g = 0;
            while (en.hasMoreElements() && o.size() < max && g < 40000) {
                g++;
                java.util.zip.ZipEntry e = en.nextElement();
                if (e.isDirectory()) {
                    continue;
                }
                String n = e.getName();
                if (n.startsWith("assets/")) {
                    n = n.substring(7);
                } else {
                    continue;
                }
                String ln = n.toLowerCase();
                if (kw != null && kw.length() > 0) {
                    if (ln.indexOf(kw) < 0) {
                        continue;
                    }
                } else {
                    if (!(ln.endsWith(".png") || ln.endsWith(".jpg") || ln.endsWith(".webp") || ln.endsWith(".atlas")
                            || ln.endsWith(".skel") || ln.endsWith(".obj") || ln.endsWith(".fbx") || ln.endsWith(".glb")
                            || ln.endsWith(".gltf") || ln.endsWith(".bin") || ln.endsWith(".dat") || ln.endsWith(".json")
                            || ln.endsWith(".ktx") || ln.endsWith(".pvr") || ln.endsWith(".mp3") || ln.endsWith(".ogg"))) {
                        continue;
                    }
                }
                o.add(n);
            }
        } catch (Throwable t) {
        } finally {
            try {
                if (z != null) {
                    z.close();
                }
            } catch (Throwable t2) {
            }
        }
        return o;
    }

    public static String apkPath(android.content.Context c) {
        try {
            return c.getPackageManager().getApplicationInfo(c.getPackageName(), 0).sourceDir;
        } catch (Throwable t) {
            return null;
        }
    }

    public static String imgName(String line) {
        String n = name(line);
        int dot = n.lastIndexOf('.');
        return dot > 0 ? n.substring(dot + 1).toLowerCase() : "png";
    }

    public static String dataUrl(String resName) {
        try {
            File f = new File(dir(), resName);
            if (!f.exists() || f.length() > 4L * 1024 * 1024) {
                return "";
            }
            byte[] b = new byte[(int) f.length()];
            FileInputStream fi = new FileInputStream(f);
            fi.read(b);
            fi.close();
            String ext = imgName(resName);
            String mime = "image/png";
            if (ext.equals("jpg") || ext.equals("jpeg")) {
                mime = "image/jpeg";
            } else if (ext.equals("gif")) {
                mime = "image/gif";
            } else if (ext.equals("webp")) {
                mime = "image/webp";
            }
            return "data:" + mime + ";base64," + android.util.Base64.encodeToString(b, android.util.Base64.NO_WRAP);
        } catch (Throwable t) {
            return "";
        }
    }

    public static boolean webImg(WebView w, int idx, String resName) {
        String url = dataUrl(resName);
        if (url.length() == 0 || w == null) {
            return false;
        }
        try {
            w.evaluateJavascript("(function(){var a=document.images;if(!a||!a[" + idx + "])return '0';a[" + idx + "].src='" + url + "';return '1';})()", null);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static int webImgCount(WebView w) {
        return 0;
    }
}
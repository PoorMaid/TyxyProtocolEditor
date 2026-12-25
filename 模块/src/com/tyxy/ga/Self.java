package com.tyxy.ga;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class Self {

    static File cacheDir() {
        File d = Cfg.DIR;
        if (d == null) {
            d = Res.dir();
        }
        if (d == null) {
            d = new File("/data/local/tmp/tyxyres");
        }
        d.mkdirs();
        return d;
    }

    static String cacheName(String name) {
        return "self_" + name;
    }

    public static File cachedFile(String name) {
        return new File(cacheDir(), cacheName(name));
    }

    public static byte[] asset(String name) {
        if (name == null || name.length() == 0) {
            return null;
        }
        try {
            File cf = cachedFile(name);
            if (cf.isFile() && cf.length() > 0) {
                return readFile(cf);
            }
        } catch (Throwable t) {
        }
        byte[] data = fromAssets(name);
        if (data == null) {
            data = fromOwnPkg(name);
        }
        if (data == null) {
            data = fromClassLoader(name);
        }
        if (data != null && data.length > 0) {
            try {
                File cf = cachedFile(name);
                FileOutputStream fo = new FileOutputStream(cf);
                fo.write(data);
                fo.flush();
                fo.close();
            } catch (Throwable t) {
            }
            return data;
        }
        return null;
    }

    static byte[] fromAssets(String name) {
        try {
            android.content.Context c = Res.ctx();
            if (c == null) {
                return null;
            }
            InputStream in = c.getAssets().open(name);
            byte[] b = drain(in);
            in.close();
            return b;
        } catch (Throwable t) {
            return null;
        }
    }

    static byte[] fromOwnPkg(String name) {
        try {
            android.content.Context c = Res.ctx();
            if (c == null) {
                return null;
            }
            android.content.pm.PackageInfo pi = c.getPackageManager().getPackageInfo("com.tyxy.ga", 0);
            String src = pi == null || pi.applicationInfo == null ? null : pi.applicationInfo.sourceDir;
            if (src == null) {
                return null;
            }
            return fromZip(src, "assets/" + name);
        } catch (Throwable t) {
            return null;
        }
    }

    static byte[] fromClassLoader(String name) {
        try {
            String src = Env.apkPath();
            if (src == null) {
                return null;
            }
            return fromZip(src, "assets/" + name);
        } catch (Throwable t) {
            return null;
        }
    }

    static byte[] fromZip(String apk, String entry) {
        ZipFile zf = null;
        try {
            zf = new ZipFile(apk);
            ZipEntry e = zf.getEntry(entry);
            if (e == null) {
                return null;
            }
            InputStream in = zf.getInputStream(e);
            byte[] b = drain(in);
            in.close();
            return b;
        } catch (Throwable t) {
            return null;
        } finally {
            if (zf != null) {
                try { zf.close(); } catch (Throwable t) {}
            }
        }
    }

    static byte[] drain(InputStream in) throws Throwable {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] b = new byte[8192];
        int k;
        while ((k = in.read(b)) > 0) {
            bo.write(b, 0, k);
        }
        return bo.toByteArray();
    }

    static byte[] readFile(File f) throws Throwable {
        FileInputStream in = new FileInputStream(f);
        byte[] b = drain(in);
        in.close();
        return b;
    }

    public static File ownKeyFile() {
        File cached = cachedFile("ga.p12");
        if (cached.isFile() && cached.length() > 0) {
            return cached;
        }
        byte[] data = asset("ga.p12");
        if (data != null && data.length > 0) {
            return cached;
        }
        File legacy = new File(cacheDir(), "ga.p12");
        return legacy;
    }

    public static String ownApkPath() {
        String p = Env.apkPath();
        if (p != null && new File(p).isFile()) {
            return p;
        }
        try {
            android.content.Context c = Res.ctx();
            String pkg = Env.selfPkg();
            if (c != null && pkg != null && pkg.length() > 0) {
                android.content.pm.ApplicationInfo ai = c.getPackageManager().getApplicationInfo(pkg, 0);
                if (ai != null && ai.sourceDir != null && new File(ai.sourceDir).isFile()) {
                    return ai.sourceDir;
                }
            }
        } catch (Throwable t) {
        }
        try {
            android.content.Context c = Res.ctx();
            String pkg = Env.selfPkg();
            if (c != null && c.getPackageName() != null && c.getPackageName().equals(pkg)) {
                String s = c.getApplicationInfo().sourceDir;
                if (s != null && new File(s).isFile()) {
                    return s;
                }
            }
        } catch (Throwable t) {
        }
        return null;
    }
}

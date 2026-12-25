package com.tyxy.box32;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public class K32Pro extends ContentProvider {

    public static final String AUTH = "com.tyxy.box32.prov";

    public boolean onCreate() {
        return true;
    }

    File userRoot() {
        return new File(new File(getContext().getFilesDir().getParentFile(), "blackbox/data/user/0"), "");
    }

    File dataDir(String pkg) {
        return new File(userRoot(), pkg);
    }

    public Bundle call(String method, String arg, Bundle ext) {
        Bundle b = new Bundle();
        try {
            if ("ping".equals(method)) {
                b.putInt("ver", 55);
            } else if ("setpwd".equals(method)) {
                L32.sp(getContext()).edit().putString("lk_p", arg == null ? "" : arg).commit();
                b.putBoolean("r", true);
            } else if ("setwipe".equals(method)) {
                L32.sp(getContext()).edit().putString("lk_w", arg == null ? "" : arg).commit();
                b.putBoolean("r", true);
            } else if ("lockstate".equals(method)) {
                b.putBoolean("p", L32.hasPwd(getContext()));
                b.putBoolean("w", L32.hasWipe(getContext()));
            } else if ("wipeall".equals(method)) {
                L32.wipeSelf(null, false, false);
                b.putBoolean("r", true);
            } else if ("list".equals(method)) {
                ArrayList<String[]> li = Bb.installedApps(0);
                String[] p = new String[li.size()];
                String[] l = new String[li.size()];
                for (int i = 0; i < li.size(); i++) {
                    p[i] = li.get(i)[0];
                    l[i] = li.get(i)[1];
                }
                b.putStringArray("pkgs", p);
                b.putStringArray("labels", l);
            } else if ("installed".equals(method)) {
                b.putBoolean("r", Bb.installed(arg, 0));
            } else if ("uninstall".equals(method)) {
                b.putBoolean("r", Bb.uninstall(arg, 0));
            } else if ("launch".equals(method)) {
                b.putBoolean("r", Bb.launch(arg, 0));
            } else if ("wipe".equals(method)) {
                File d = dataDir(arg);
                if (d.exists()) {
                    rm(d);
                }
                b.putBoolean("r", true);
            } else if ("size".equals(method)) {
                b.putLong("size", size(dataDir(arg)));
            } else if ("backup".equals(method)) {
                b.putString("path", backup(arg));
            } else if ("restore".equals(method)) {
                b.putBoolean("r", restore(arg, ext == null ? null : ext.getString("path")));
            } else if ("stopall".equals(method)) {
                int n = 0;
                try {
                    java.util.ArrayList<String[]> li = Bb.installedApps(0);
                    for (int i = 0; i < li.size(); i++) {
                        if (Bb.stop(li.get(i)[0])) {
                            n++;
                        }
                    }
                } catch (Throwable t) {
                }
                Bundle r = new Bundle();
                r.putString("v", String.valueOf(n));
                return r;
            } else if ("mods".equals(method)) {
                Bundle r = new Bundle();
                String ga = (Bb.installed("com.tyxy.ga", 0) ? "1" : "0") + (Bb.moduleEnabled("com.tyxy.ga") ? "1" : "0");
                String fx = (Bb.installed("com.tyxy.fx", 0) ? "1" : "0") + (Bb.moduleEnabled("com.tyxy.fx") ? "1" : "0");
                String tr = (Bb.installed("com.tyxy.tmod", 0) ? "1" : "0") + (Bb.moduleEnabled("com.tyxy.tmod") ? "1" : "0");
                r.putString("v", ga + "," + fx + "," + tr);
                return r;
            } else if ("stop".equals(method)) {
                b.putBoolean("r", Bb.stop(arg));
            } else if ("scope.get".equals(method)) {
                java.util.ArrayList<String> ls = Scope.get(arg);
                b.putStringArray("mods", ls.toArray(new String[0]));
                b.putBoolean("restricted", Scope.restricted(arg));
            } else if ("scope.set".equals(method)) {
                String mod = ext == null ? "" : ext.getString("mod");
                boolean on = ext == null || ext.getBoolean("on", true);
                b.putBoolean("r", Scope.set(arg, mod, on));
            } else if ("scope.clear".equals(method)) {
                b.putBoolean("r", Scope.clear(arg));
            } else if ("scope.dump".equals(method)) {
                b.putString("v", Scope.dump());
            } else if ("scope.check".equals(method)) {
                String mod = ext == null ? "" : ext.getString("mod");
                b.putBoolean("r", Scope.check(arg, mod));
            } else if ("scope.pkgs".equals(method)) {
                b.putStringArray("pkgs", Scope.allPkgs());
            } else if ("log.path".equals(method)) {
                java.io.File ld = new java.io.File(android.os.Environment.getExternalStorageDirectory(), "LizardBox");
                b.putString("v", new java.io.File(ld, "log.txt").getAbsolutePath());
            }
        } catch (Throwable t) {
            b.putString("err", String.valueOf(t));
        }
        return b;
    }

    long size(File f) {
        if (f == null || !f.exists()) {
            return 0;
        }
        if (f.isFile()) {
            return f.length();
        }
        long n = 0;
        File[] fs = f.listFiles();
        if (fs != null) {
            for (int i = 0; i < fs.length; i++) {
                n += size(fs[i]);
            }
        }
        return n;
    }

    void rm(File f) {
        if (f.isDirectory()) {
            File[] fs = f.listFiles();
            if (fs != null) {
                for (int i = 0; i < fs.length; i++) {
                    rm(fs[i]);
                }
            }
        }
        f.delete();
    }

    String backup(String pkg) {
        File d = dataDir(pkg);
        if (!d.exists()) {
            return "";
        }
        File out = new File(new File("/sdcard/LizardBox/backup32"), pkg + "-" + System.currentTimeMillis() + ".zip");
        ZipOutputStream z = null;
        try {
            File p = out.getParentFile();
            if (p != null && !p.exists()) {
                p.mkdirs();
            }
            z = new ZipOutputStream(new FileOutputStream(out));
            zip(d, d, z);
            return out.getAbsolutePath();
        } catch (Throwable t) {
            return "err " + t;
        } finally {
            Io.close(z);
        }
    }

    void zip(File root, File f, ZipOutputStream z) throws Exception {
        if (f.isDirectory()) {
            File[] fs = f.listFiles();
            if (fs != null) {
                for (int i = 0; i < fs.length; i++) {
                    zip(root, fs[i], z);
                }
            }
            return;
        }
        String name = f.getAbsolutePath().substring(root.getAbsolutePath().length() + 1);
        z.putNextEntry(new ZipEntry(name));
        FileInputStream in = null;
        try {
            in = new FileInputStream(f);
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) {
                z.write(buf, 0, n);
            }
        } finally {
            Io.close(in);
            z.closeEntry();
        }
    }

    boolean restore(String pkg, String path) {
        if (path == null || path.length() == 0) {
            return false;
        }
        File zf = new File(path);
        if (!zf.exists()) {
            return false;
        }
        File d = dataDir(pkg);
        if (!d.exists()) {
            d.mkdirs();
        }
        ZipInputStream z = null;
        try {
            z = new ZipInputStream(new FileInputStream(zf));
            ZipEntry e;
            byte[] buf = new byte[65536];
            while ((e = z.getNextEntry()) != null) {
                File out = new File(d, e.getName());
                if (e.isDirectory()) {
                    out.mkdirs();
                    continue;
                }
                File p = out.getParentFile();
                if (p != null && !p.exists()) {
                    p.mkdirs();
                }
                FileOutputStream os = null;
                try {
                    os = new FileOutputStream(out);
                    int n;
                    while ((n = z.read(buf)) > 0) {
                        os.write(buf, 0, n);
                    }
                } finally {
                    Io.close(os);
                    z.closeEntry();
                }
            }
            return true;
        } catch (Throwable t) {
            return false;
        } finally {
            Io.close(z);
        }
    }

    public Cursor query(Uri u, String[] p, String s, String[] a, String o) {
        return null;
    }

    public String getType(Uri u) {
        return null;
    }

    public Uri insert(Uri u, ContentValues v) {
        return null;
    }

    public int delete(Uri u, String s, String[] a) {
        return 0;
    }

    public int update(Uri u, ContentValues v, String s, String[] a) {
        return 0;
    }
}

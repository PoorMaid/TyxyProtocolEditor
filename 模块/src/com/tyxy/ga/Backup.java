package com.tyxy.ga;

import android.app.Activity;
import android.os.Environment;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public class Backup {

    static final long MAX = 16L * 1024L * 1024L;

    public static File out(Activity a) {
        File d = null;
        try {
            d = new File(Environment.getExternalStorageDirectory(), "Download/TYXY");
            if (!d.exists()) {
                d.mkdirs();
            }
            if (!d.isDirectory() || !d.canWrite()) {
                d = null;
            }
        } catch (Throwable t) {
            d = null;
        }
        if (d == null && a != null) {
            try {
                d = a.getExternalFilesDir(null);
            } catch (Throwable t) {
                d = null;
            }
            if (d == null) {
                d = a.getFilesDir();
            }
            d = new File(d, "backup");
            if (!d.exists()) {
                d.mkdirs();
            }
        }
        return d;
    }

    public static File src(Activity a) {
        return Io.dir(a);
    }

    public static String stamp() {
        return new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date());
    }

    public static String export(Activity a) {
        File s = src(a);
        File d = out(a);
        if (d == null) {
            return "ERR:备份目录不可写";
        }
        File z = new File(d, "backup-" + stamp() + ".zip");
        ZipOutputStream zo = null;
        try {
            zo = new ZipOutputStream(new FileOutputStream(z));
            int n = pack(zo, s, "");
            zo.close();
            zo = null;
            if (n == 0) {
                z.delete();
                return "ERR:没有可备份的数据";
            }
            return z.getAbsolutePath() + "|" + n + "|" + z.length();
        } catch (Throwable t) {
            try {
                if (zo != null) {
                    zo.close();
                }
            } catch (Throwable t2) {
            }
            z.delete();
            return "ERR:" + t;
        }
    }

    static int pack(ZipOutputStream zo, File dir, String pre) throws Exception {
        File[] fs = dir.listFiles();
        if (fs == null) {
            return 0;
        }
        int n = 0;
        for (int i = 0; i < fs.length; i++) {
            File c = fs[i];
            if (c == null) {
                continue;
            }
            String nm = pre + c.getName();
            if (c.isDirectory()) {
                n += pack(zo, c, nm + "/");
                continue;
            }
            if (c.length() > MAX) {
                continue;
            }
            InputStream in = new FileInputStream(c);
            zo.putNextEntry(new ZipEntry(nm));
            byte[] b = new byte[8192];
            int r;
            while ((r = in.read(b)) > 0) {
                zo.write(b, 0, r);
            }
            in.close();
            zo.closeEntry();
            n++;
        }
        return n;
    }

    public static ArrayList<String> list(Activity a) {
        ArrayList<String> r = new ArrayList<String>();
        File d = out(a);
        if (d == null) {
            return r;
        }
        File[] fs = d.listFiles();
        if (fs == null) {
            return r;
        }
        for (int i = 0; i < fs.length; i++) {
            File f = fs[i];
            if (f == null || !f.isFile()) {
                continue;
            }
            String nm = f.getName();
            if (nm.toLowerCase(Locale.US).endsWith(".zip")) {
                r.add(f.getAbsolutePath() + "|" + f.length());
            }
        }
        return r;
    }

    public static boolean del(String path) {
        try {
            File f = new File(path);
            return f.isFile() && f.delete();
        } catch (Throwable t) {
            return false;
        }
    }

    public static String imp(Activity a, String path, boolean merge) {
        File z = new File(path == null ? "" : path);
        if (!z.isFile()) {
            return "ERR:文件不存在";
        }
        File d = src(a);
        boolean ok = d.isDirectory() || d.mkdirs();
        if (!ok) {
            return "ERR:数据目录不可用";
        }
        int put = 0;
        int skip = 0;
        int fail = 0;
        ZipInputStream zi = null;
        try {
            zi = new ZipInputStream(new FileInputStream(z));
            ZipEntry e;
            byte[] b = new byte[8192];
            while ((e = zi.getNextEntry()) != null) {
                String nm = e.getName();
                if (nm == null) {
                    continue;
                }
                if (nm.indexOf("..") >= 0 || nm.startsWith("/") || nm.indexOf(':') >= 0) {
                    skip++;
                    continue;
                }
                if (e.isDirectory()) {
                    new File(d, nm).mkdirs();
                    continue;
                }
                File t = new File(d, nm);
                boolean text = nm.endsWith(".txt") || nm.endsWith(".json") || nm.endsWith(".js") || nm.endsWith(".md");
                if (merge && text && t.isFile()) {
                    String add = Cfg.all(zi);
                    String old = Cfg.read(t);
                    String mg = join(old, add);
                    File pf = t.getParentFile();
                    if (pf != null && !pf.exists()) {
                        pf.mkdirs();
                    }
                    OutputStream o = new FileOutputStream(t);
                    o.write(mg.getBytes("UTF-8"));
                    o.close();
                    skip++;
                    continue;
                }
                if (merge && t.isFile()) {
                    skip++;
                    while (zi.read(b) > 0) {
                    }
                    continue;
                }
                File pf = t.getParentFile();
                if (pf != null && !pf.exists()) {
                    pf.mkdirs();
                }
                OutputStream o = new FileOutputStream(t);
                int r;
                while ((r = zi.read(b)) > 0) {
                    o.write(b, 0, r);
                }
                o.close();
                put++;
            }
            zi.close();
        } catch (Throwable t2) {
            try {
                if (zi != null) {
                    zi.close();
                }
            } catch (Throwable t3) {
            }
            fail++;
            return "ERR:" + t2 + "（已写 " + put + " 个）";
        }
        return "OK|" + put + "|" + skip + "|" + fail;
    }

    static String join(String old, String add) {
        LinkedHashSet<String> seen = new LinkedHashSet<String>();
        StringBuilder b = new StringBuilder();
        String[] a1 = old.split("\n");
        for (int i = 0; i < a1.length; i++) {
            String s = a1[i];
            String k = s.trim();
            if (k.length() == 0) {
                continue;
            }
            if (seen.add(k)) {
                b.append(s).append('\n');
            }
        }
        String[] a2 = add.split("\n");
        for (int i = 0; i < a2.length; i++) {
            String s = a2[i];
            String k = s.trim();
            if (k.length() == 0) {
                continue;
            }
            int q = k.indexOf('=');
            if (q > 0) {
                String key = k.substring(0, q).trim();
                String hit = null;
                java.util.Iterator<String> it = seen.iterator();
                while (it.hasNext()) {
                    String x = it.next();
                    int w = x.indexOf('=');
                    if (w > 0 && x.substring(0, w).trim().equals(key)) {
                        hit = x;
                        break;
                    }
                }
                if (hit != null) {
                    continue;
                }
            }
            if (seen.add(k)) {
                b.append(s).append('\n');
            }
        }
        return b.toString();
    }
}
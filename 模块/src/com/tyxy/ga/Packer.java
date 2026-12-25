package com.tyxy.ga;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

public class Packer {

    static final String[] DPI = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"};
    static final int[] PX = {48, 72, 96, 144, 192};

    public static final java.util.ArrayList<String> trace = new java.util.ArrayList<String>();

    public static class Err extends RuntimeException {
        public Err(String m, Throwable c) {
            super(m, c);
        }
    }

    static void tr(String s) {
        trace.add(s);
        Rec.add("[打包] " + s);
    }

    static String one(Throwable t) {
        if (t == null) {
            return "未知错误";
        }
        String m = t.getMessage();
        if (m == null || m.length() == 0) {
            m = t.getClass().getName();
        }
        return t.getClass().getSimpleName() + ": " + m;
    }

    static String size(long n) {
        if (n < 1024) {
            return n + "B";
        }
        if (n < 1048576) {
            return (n / 1024) + "KB";
        }
        return (n / 1048576) + "MB";
    }

    static String free(String path) {
        try {
            android.os.StatFs st = new android.os.StatFs(path);
            return size(st.getAvailableBytes());
        } catch (Throwable t) {
            return "读不到";
        }
    }

    public static java.util.ArrayList<String[]> check(String packId, String appName, String pkg) {
        java.util.ArrayList<String[]> r = new java.util.ArrayList<String[]>();
        String self = "";
        try {
            android.content.Context c = Res.ctx();
            r.add(new String[]{"模块上下文", c == null ? "FAIL" : "OK", c == null ? "模块还没起来" : c.getPackageName()});
        } catch (Throwable t) {
            r.add(new String[]{"模块上下文", "FAIL", one(t)});
        }
        try {
            android.content.Context c = Res.ctx();
            self = c == null ? "" : c.getApplicationInfo().sourceDir;
            File f = self == null ? null : new File(self);
            boolean ok = f != null && f.isFile() && f.canRead();
            r.add(new String[]{"自身安装包", ok ? "OK" : "FAIL", (self == null ? "取不到路径" : self + " · " + (f != null && f.exists() ? size(f.length()) : "不存在"))});
        } catch (Throwable t) {
            r.add(new String[]{"自身安装包", "FAIL", one(t)});
        }
        try {
            Pack.P pp = Pack.byId(packId);
            if (pp == null) {
                r.add(new String[]{"脚本集", "FAIL", "找不到 id=" + packId + "，现有：" + Pack.listText().replace('\n', ' ')});
            } else {
                File d = pp.dir;
                boolean ex = d != null && d.isDirectory();
                int cnt = 0;
                if (ex) {
                    String[] fs = d.list();
                    cnt = fs == null ? 0 : fs.length;
                }
                r.add(new String[]{"脚本集目录", ex ? "OK" : "FAIL", (d == null ? "没有目录" : d.getAbsolutePath()) + " · 文件 " + cnt + " 个 · 可读 " + (ex && d.canRead())});
            }
        } catch (Throwable t) {
            r.add(new String[]{"脚本集目录", "FAIL", one(t)});
        }
        try {
            String od = outDir();
            File f = new File(od);
            boolean w = f.isDirectory() ? f.canWrite() : f.mkdirs() && f.canWrite();
            r.add(new String[]{"输出目录", w ? "OK" : "FAIL", od + " · 可写 " + w + " · 剩余 " + free(od)});
        } catch (Throwable t) {
            r.add(new String[]{"输出目录", "FAIL", one(t)});
        }
        try {
            File d = Cfg.DIR;
            boolean w = d != null && (d.isDirectory() || d.mkdirs()) && d.canWrite();
            r.add(new String[]{"工作目录", w ? "OK" : "FAIL", (d == null ? "null" : d.getAbsolutePath()) + " · 可写 " + w + " · 剩余 " + (d == null ? "-" : free(d.getAbsolutePath()))});
        } catch (Throwable t) {
            r.add(new String[]{"工作目录", "FAIL", one(t)});
        }
        try {
            byte[] pk8 = readAsset("ga.key");
            byte[] cer = readAsset("ga.cer");
            byte[] p12 = readAsset("ga.p12");
            String how;
            if (pk8 != null && pk8.length > 0 && cer != null && cer.length > 0) {
                Sign.loadKeyDer(pk8, cer);
                how = "DER 直读 · ga.key " + size(pk8.length) + " + ga.cer " + size(cer.length);
            } else if (p12 != null && p12.length > 0) {
                Sign.loadKey(p12, "ga", "gapass");
                how = "包内 ga.p12 · " + size(p12.length) + " · 能解开";
            } else {
                File lf = Self.ownKeyFile();
                if (lf.isFile()) {
                    Sign.loadKeyFile(lf, "ga", "gapass");
                    how = "数据目录 ga.p12 · " + size(lf.length()) + " · 能解开";
                } else {
                    how = "自身包和数据目录都没有，重装辅助模块";
                }
            }
            boolean ok = how.indexOf("能解开") >= 0 || how.indexOf("DER") >= 0;
            r.add(new String[]{"签名密钥", ok ? "OK" : "FAIL", how});
        } catch (Throwable t) {
            r.add(new String[]{"签名密钥", "FAIL", one(t)});
        }
        try {
            boolean ok = pkg != null && pkg.matches("[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+");
            r.add(new String[]{"包名", ok ? "OK" : "FAIL", (pkg == null ? "空" : pkg) + (ok ? "" : " · 要像 com.xxx.yyy，每段字母开头")});
        } catch (Throwable t) {
            r.add(new String[]{"包名", "FAIL", one(t)});
        }
        try {
            boolean box = false;
            try {
                box = Mode.isBox(Res.ctx());
            } catch (Throwable t) {
            }
            r.add(new String[]{"运行环境", "OK", (box ? "容器内" : "本机") + " · Android " + android.os.Build.VERSION.RELEASE + " · " + android.os.Build.MODEL});
        } catch (Throwable t) {
            r.add(new String[]{"运行环境", "OK", one(t)});
        }
        return r;
    }

    public static String checkText(String packId, String appName, String pkg) {
        java.util.ArrayList<String[]> r = check(packId, appName, pkg);
        StringBuilder b = new StringBuilder();
        int bad = 0;
        for (int i = 0; i < r.size(); i++) {
            String[] a = r.get(i);
            if (!"OK".equals(a[1])) {
                bad++;
            }
            b.append("OK".equals(a[1]) ? "[通过] " : "[不行] ").append(a[0]).append("：").append(a[2]).append('\n');
        }
        b.append('\n');
        b.append(bad == 0 ? "九项都过，可以直接打包。" : ("有 " + bad + " 项过不去，先修这几项再打包。"));
        return b.toString();
    }

    public static String report(Throwable t) {
        StringBuilder b = new StringBuilder();
        b.append("失败：").append(one(t)).append("\n\n");
        try {
            android.content.Context c = Res.ctx();
            String self = c == null ? "" : c.getApplicationInfo().sourceDir;
            File sf = self == null ? null : new File(self);
            b.append("自身包：").append(self == null ? "取不到" : self).append("\n  存在=").append(sf != null && sf.exists()).append(" 可读=").append(sf != null && sf.canRead()).append("\n");
            File d = Cfg.DIR;
            b.append("工作目录：").append(d == null ? "null" : d.getAbsolutePath()).append("\n  存在=").append(d != null && d.exists()).append(" 可写=").append(d != null && d.canWrite()).append(" 剩余=").append(d == null ? "-" : free(d.getAbsolutePath())).append("\n");
            String od = "";
            try {
                od = outDir();
            } catch (Throwable t2) {
            }
            if (od.length() > 0) {
                File of = new File(od);
                b.append("输出目录：").append(od).append("\n  存在=").append(of.exists()).append(" 可写=").append(of.canWrite()).append(" 剩余=").append(free(od)).append("\n");
            }
            boolean box = false;
            try {
                box = Mode.isBox(c);
            } catch (Throwable t3) {
            }
            b.append("环境：").append(box ? "容器内" : "本机").append(" · Android ").append(android.os.Build.VERSION.RELEASE).append(" · ").append(android.os.Build.MODEL).append("\n\n");
        } catch (Throwable t4) {
        }
        b.append("步骤：\n");
        if (trace.size() == 0) {
            b.append("（没记到步骤）\n");
        } else {
            for (int i = 0; i < trace.size(); i++) {
                b.append(i + 1).append(". ").append(trace.get(i)).append('\n');
            }
        }
        b.append("\n下一步：把它整段复制出来发我，或点「导出日志」发文件。");
        return b.toString();
    }

    static byte[] readEntry(String apk, String name) throws Throwable {
        ZipFile zf = new ZipFile(apk);
        ZipEntry e = zf.getEntry(name);
        if (e == null) {
            zf.close();
            return null;
        }
        InputStream in = zf.getInputStream(e);
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] b = new byte[65536];
        int k;
        while ((k = in.read(b)) > 0) {
            bo.write(b, 0, k);
        }
        in.close();
        zf.close();
        return bo.toByteArray();
    }

    static byte[] readAsset(String name) throws Throwable {
        byte[] b = Self.asset(name);
        if (b != null) {
            return b;
        }
        File f = new File(Cfg.DIR, name);
        if (f.isFile()) {
            FileInputStream in = new FileInputStream(f);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int k;
            while ((k = in.read(buf)) > 0) {
                bo.write(buf, 0, k);
            }
            in.close();
            return bo.toByteArray();
        }
        return null;
    }

    public static Bitmap square(Bitmap src, int size) {
        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        c.drawColor(0x00000000);
        float sw = src.getWidth();
        float sh = src.getHeight();
        float scale = Math.max(size / sw, size / sh);
        float dw = sw * scale;
        float dh = sh * scale;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setFilterBitmap(true);
        c.save();
        Path path = new Path();
        RectF r = new RectF(0, 0, size, size);
        float rad = size * 0.22f;
        path.addRoundRect(r, rad, rad, Path.Direction.CW);
        c.clipPath(path);
        c.drawBitmap(src, new android.graphics.Rect((int) ((size - dw) / 2f), (int) ((size - dh) / 2f), (int) ((size + dw) / 2f), (int) ((size + dh) / 2f)), r, p);
        c.restore();
        return out;
    }

    static byte[] png(Bitmap b) throws Throwable {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        b.compress(Bitmap.CompressFormat.PNG, 100, bo);
        return bo.toByteArray();
    }

    public static byte[] iconPng(byte[] raw, int size) throws Throwable {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = false;
        Bitmap src = BitmapFactory.decodeByteArray(raw, 0, raw.length, o);
        if (src == null) {
            return null;
        }
        Bitmap sq = square(src, size);
        byte[] b = png(sq);
        sq.recycle();
        return b;
    }

    static byte[] zipDir(File dir) throws Throwable {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        ZipOutputStream zo = new ZipOutputStream(bo);
        walk(dir, dir, zo);
        zo.close();
        return bo.toByteArray();
    }

    static void walk(File base, File d, ZipOutputStream zo) throws Throwable {
        File[] fs = d.listFiles();
        if (fs == null) {
            return;
        }
        for (int i = 0; i < fs.length; i++) {
            if (fs[i].isDirectory()) {
                walk(base, fs[i], zo);
                continue;
            }
            String rel = fs[i].getAbsolutePath().substring(base.getAbsolutePath().length() + 1);
            ZipEntry e = new ZipEntry(rel.replace(File.separatorChar, '/'));
            zo.putNextEntry(e);
            FileInputStream in = new FileInputStream(fs[i]);
            byte[] b = new byte[16384];
            int k;
            while ((k = in.read(b)) > 0) {
                zo.write(b, 0, k);
            }
            in.close();
            zo.closeEntry();
        }
    }

    public static String defaultPkg(String id) {
        StringBuilder sb = new StringBuilder("com.tyxy.ga.p");
        for (int i = 0; i < id.length() && sb.length() < 40; i++) {
            char c = id.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9')) {
                sb.append(c);
            } else if (c >= 'A' && c <= 'Z') {
                sb.append((char) (c - 'A' + 'a'));
            } else {
                sb.append('_');
            }
        }
        return sb.toString();
    }

    public static String outDir() {
        File d = new File("/sdcard/Download");
        if (!d.exists()) {
            d.mkdirs();
        }
        if (!d.isDirectory() || !d.canWrite()) {
            try {
                d = Res.ctx().getExternalFilesDir(null);
            } catch (Throwable t) {
                d = new File(Cfg.DIR, "out");
            }
        }
        return d.getAbsolutePath();
    }

    public static String build(String packId, String appName, String pkg, int verCode, String verName, byte[] iconRaw, boolean hide) throws Throwable {
        trace.clear();
        tr("开始 集=" + packId + " 名=" + appName + " 包=" + pkg + " 版=" + verName);
        try {
        if (Res.ctx() == null) {
            throw new RuntimeException("模块还没起来");
        }
        String self = Res.ctx().getApplicationInfo().sourceDir;
        tr("自身安装包 " + self);
        if (self == null || !new File(self).isFile()) {
            throw new Err("找不到自己的安装包：" + self, null);
        }
        Pack.P pp = Pack.byId(packId);
        if (pp == null) {
            throw new RuntimeException("没有这个脚本集：" + packId);
        }
        byte[] ax = readEntry(self, "AndroidManifest.xml");
        if (ax == null) {
            throw new RuntimeException("安装包里没有清单");
        }
        byte[] nax = Ax.patch(ax, pkg, appName, appName + " · 独立脚本应用", verCode, verName);
        tr("清单改好 " + nax.length + "B");
        HashMap<String, byte[]> ex = new HashMap<String, byte[]>();
        if (iconRaw != null && iconRaw.length > 0) {
            for (int i = 0; i < DPI.length; i++) {
                byte[] img = iconPng(iconRaw, PX[i]);
                if (img != null) {
                    ex.put("res/mipmap-" + DPI[i] + "-v4/ic_launcher.png", img);
                }
            }
        }
        byte[] pz = zipDir(pp.dir);
        tr("脚本集打包 " + (pz == null ? -1 : pz.length) + "B 目录=" + pp.dir);
        ex.put("assets/seed_pack.zip", pz);
        StringBuilder cfg = new StringBuilder();
        cfg.append("{\"pack\": \"").append(pp.id.replace("\\", "\\\\").replace("\"", "\\\"")).append("\", ");
        cfg.append("\"name\": \"").append(appName.replace("\\", "\\\\").replace("\"", "\\\"")).append("\", ");
        cfg.append("\"hide\": ").append(hide ? 1 : 0).append(", ");
        cfg.append("\"ver\": \"").append(verName).append("\"}");
        ex.put("assets/seed.cfg", cfg.toString().getBytes("UTF-8"));
        byte[] pk8 = readAsset("ga.key");
        byte[] cer = readAsset("ga.cer");
        byte[] p12 = readAsset("ga.p12");
        Sign.Key k;
        if (pk8 != null && pk8.length > 0 && cer != null && cer.length > 0) {
            k = Sign.loadKeyDer(pk8, cer);
            ex.put("assets/ga.key", pk8);
            ex.put("assets/ga.cer", cer);
            if (p12 != null) {
                ex.put("assets/ga.p12", p12);
            }
        } else if (p12 != null) {
            k = Sign.loadKey(p12, "ga", "gapass");
            ex.put("assets/ga.p12", p12);
        } else {
            File local = Self.ownKeyFile();
            if (!local.isFile()) {
                throw new RuntimeException("缺签名密钥，重装辅助模块再打包");
            }
            k = Sign.loadKeyFile(local, "ga", "gapass");
            k.cert.checkValidity();
        }
        File out = new File(outDir(), appName + "-" + verName + ".apk");
        tr("输出 " + out.getAbsolutePath() + " 剩余=" + free(outDir()));
        int n = 1;
        while (out.exists()) {
            out = new File(outDir(), appName + "-" + verName + "-" + n + ".apk");
            n++;
        }
        File tmp = new File(Cfg.DIR, "_pack_tmp.apk");
        tr("写临时包 " + tmp.getAbsolutePath());
        Sign.build(new File(self), tmp, k, nax, ex);
        tr("签名完成 " + (tmp.exists() ? tmp.length() : -1) + "B");
        if (out.exists()) {
            out.delete();
        }
        copy(tmp, out);
        tmp.delete();
        tr("拷到输出 " + out.getAbsolutePath());
        checkOut(out);
        Rec.add("打包独立应用 " + out.getName() + "（" + out.length() / 1024 + "KB）");
        return out.getAbsolutePath();
        } catch (Throwable t) {
            tr("中断 " + one(t));
            throw t;
        }
    }

    static void checkOut(File out) throws Throwable {
        java.util.zip.ZipFile zf = null;
        try {
            zf = new java.util.zip.ZipFile(out);
            ZipEntry c = zf.getEntry("assets/seed.cfg");
            ZipEntry p = zf.getEntry("assets/seed_pack.zip");
            long cl = c == null ? -1 : c.getSize();
            long pl = p == null ? -1 : p.getSize();
            tr("回读自检 seed.cfg=" + cl + "B seed_pack.zip=" + pl + "B");
            if (c == null || cl <= 0) {
                throw new Err("打好的包里没有 assets/seed.cfg（" + cl + "），这个包装上去脚本集铺不进去。已留在 " + out.getAbsolutePath(), null);
            }
            if (p == null || pl <= 0) {
                throw new Err("打好的包里没有 assets/seed_pack.zip（" + pl + "），脚本集内容丢了。已留在 " + out.getAbsolutePath(), null);
            }
        } finally {
            if (zf != null) {
                try { zf.close(); } catch (Throwable t) {}
            }
        }
    }

    static void copy(File a, File b) throws Throwable {
        FileInputStream in = new FileInputStream(a);
        FileOutputStream o = new FileOutputStream(b);
        byte[] buf = new byte[65536];
        int k;
        while ((k = in.read(buf)) > 0) {
            o.write(buf, 0, k);
        }
        o.flush();
        o.close();
        in.close();
    }
}
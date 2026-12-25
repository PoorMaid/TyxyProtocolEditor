package com.tyxy.ga;

import android.content.Context;
import android.util.Base64;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

public class Fs {

    public static final String DIRECT = "direct";
    public static final String ROOT = "root";
    public static final String SHIZUKU = "shizuku";
    public static final String DHIZUKU = "dhizuku";

    public static String backend() {
        if (Root.state == Root.OK) {
            return ROOT;
        }
        if (Shk.granted()) {
            return SHIZUKU;
        }
        Context c = Res.ctx();
        if (c != null && Dz.granted(c)) {
            return DHIZUKU;
        }
        return DIRECT;
    }

    public static String sh(String cmd) {
        String b = backend();
        if (ROOT.equals(b)) {
            return Root.exec(cmd);
        }
        if (SHIZUKU.equals(b)) {
            return Shk.exec(cmd);
        }
        if (DHIZUKU.equals(b)) {
            return Dz.exec(cmd);
        }
        return "";
    }

    public static boolean canShell() {
        return !DIRECT.equals(backend());
    }

    public static String ls(String path) {
        if (path == null || path.length() == 0) {
            return "路径是空的";
        }
        File f = new File(path);
        if (f.exists() && f.canRead()) {
            String[] ns = f.list();
            if (ns != null) {
                StringBuilder sb = new StringBuilder();
                java.util.Arrays.sort(ns);
                for (int i = 0; i < ns.length && i < 500; i++) {
                    File s = new File(f, ns[i]);
                    sb.append(s.isDirectory() ? "d " : "- ").append(ns[i]);
                    if (!s.isDirectory()) {
                        sb.append("  ").append(s.length());
                    }
                    sb.append("\n");
                }
                if (ns.length == 0) {
                    sb.append("（空目录）");
                }
                return sb.toString();
            }
        }
        if (!canShell()) {
            return "读不到：" + path + "（没有权限，去开「所有文件访问」或走 Shizuku / root）";
        }
        String o = sh("ls -la " + q(path));
        return o == null || o.length() == 0 ? "读不到：" + path : o;
    }

    public static String read(String path) {
        byte[] b = readBytes(path);
        if (b == null) {
            return null;
        }
        try {
            return new String(b, "UTF-8");
        } catch (Throwable t) {
            return new String(b);
        }
    }

    public static byte[] readBytes(String path) {
        if (path == null || path.length() == 0) {
            return null;
        }
        try {
            File f = new File(path);
            if (f.isFile() && f.canRead() && f.length() <= 8 * 1024 * 1024) {
                FileInputStream in = new FileInputStream(f);
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) {
                    bo.write(buf, 0, n);
                }
                in.close();
                return bo.toByteArray();
            }
        } catch (Throwable t) {
        }
        if (!canShell()) {
            return null;
        }
        String o = sh("base64 " + q(path) + " 2>/dev/null");
        if (o == null || o.trim().length() == 0) {
            o = sh("cat " + q(path) + " 2>/dev/null");
            if (o == null || o.length() == 0) {
                return null;
            }
            return o.getBytes();
        }
        try {
            String s = o.replace("\n", "").replace("\r", "").trim();
            return Base64.decode(s, Base64.DEFAULT);
        } catch (Throwable t) {
            return null;
        }
    }

    public static boolean write(String path, String text) {
        if (text == null) {
            text = "";
        }
        return writeBytes(path, text.getBytes());
    }

    public static boolean writeBytes(String path, byte[] data) {
        if (path == null || path.length() == 0 || data == null) {
            return false;
        }
        if (canShell()) {
            String b64;
            try {
                b64 = Base64.encodeToString(data, Base64.NO_WRAP);
            } catch (Throwable t) {
                return false;
            }
            int step = 4000;
            String cmd;
            if (b64.length() <= step) {
                cmd = "printf %s " + q(b64) + " | base64 -d > " + q(path);
            } else {
                StringBuilder sb = new StringBuilder();
                sb.append(": > ").append(q(path)).append(".tyxyb64; ");
                for (int i = 0; i < b64.length(); i += step) {
                    sb.append("printf %s ").append(q(b64.substring(i, Math.min(b64.length(), i + step))))
                            .append(" >> ").append(q(path)).append(".tyxyb64; ");
                }
                sb.append("base64 -d ").append(q(path)).append(".tyxyb64 > ").append(q(path))
                        .append("; rm -f ").append(q(path)).append(".tyxyb64");
                cmd = sb.toString();
            }
            String o = sh(cmd + " && echo TYXY_OK");
            if (o != null && o.indexOf("TYXY_OK") >= 0) {
                return true;
            }
        }
        try {
            File f = new File(path);
            File p = f.getParentFile();
            if (p != null && !p.exists()) {
                p.mkdirs();
            }
            FileOutputStream out = new FileOutputStream(f);
            out.write(data);
            out.flush();
            out.close();
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static String stat(String path) {
        File f = new File(path);
        if (f.exists()) {
            return (f.isDirectory() ? "目录" : "文件") + " · " + f.length() + " B · 可读 " + f.canRead() + " · 可写 " + f.canWrite();
        }
        if (!canShell()) {
            return "不存在或读不到：" + path;
        }
        String o = sh("ls -ld " + q(path));
        return o == null || o.length() == 0 ? "不存在：" + path : o;
    }

    public static boolean rm(String path) {
        if (path == null || path.length() == 0) {
            return false;
        }
        if (canShell()) {
            String o = sh("rm -rf " + q(path) + " && echo TYXY_OK");
            if (o != null && o.indexOf("TYXY_OK") >= 0) {
                return true;
            }
        }
        return del(new File(path));
    }

    static boolean del(File f) {
        try {
            if (!f.exists()) {
                return false;
            }
            if (f.isDirectory()) {
                File[] fs = f.listFiles();
                if (fs != null) {
                    for (int i = 0; i < fs.length; i++) {
                        del(fs[i]);
                    }
                }
            }
            return f.delete();
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean mkdirs(String path) {
        if (canShell()) {
            String o = sh("mkdir -p " + q(path) + " && echo TYXY_OK");
            if (o != null && o.indexOf("TYXY_OK") >= 0) {
                return true;
            }
        }
        try {
            return new File(path).mkdirs();
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean copy(String from, String to) {
        byte[] b = readBytes(from);
        if (b == null) {
            if (canShell()) {
                String o = sh("cp -f " + q(from) + " " + q(to) + " && echo TYXY_OK");
                return o != null && o.indexOf("TYXY_OK") >= 0;
            }
            return false;
        }
        return writeBytes(to, b);
    }

    public static String find(String dir, String name) {
        if (dir == null || name == null) {
            return "参数不全";
        }
        if (!canShell()) {
            return walkFind(new File(dir), name, 0);
        }
        String o = sh("find " + q(dir) + " -iname " + q("*" + name + "*") + " 2>/dev/null | head -80");
        return o == null || o.length() == 0 ? "没找到" : o;
    }

    static String walkFind(File d, String name, int dep) {
        StringBuilder sb = new StringBuilder();
        walkFind2(d, name, dep, sb);
        return sb.length() == 0 ? "没找到" : sb.toString();
    }

    static void walkFind2(File d, String name, int dep, StringBuilder sb) {
        if (d == null || dep > 5 || sb.length() > 4000) {
            return;
        }
        File[] fs = d.listFiles();
        if (fs == null) {
            return;
        }
        String ln = name.toLowerCase();
        for (int i = 0; i < fs.length && sb.length() < 4000; i++) {
            if (fs[i].getName().toLowerCase().indexOf(ln) >= 0) {
                sb.append(fs[i].getAbsolutePath()).append("\n");
            }
            if (fs[i].isDirectory()) {
                walkFind2(fs[i], name, dep + 1, sb);
            }
        }
    }

    public static String q(String s) {
        if (s == null) {
            return "''";
        }
        return "'" + s.replace("'", "'\\''") + "'";
    }

    public static String status() {
        String b = backend();
        StringBuilder sb = new StringBuilder();
        sb.append("文件通道：");
        if (DIRECT.equals(b)) {
            sb.append("只能读本应用和有存储权限的公共目录");
        } else if (ROOT.equals(b)) {
            sb.append("root（能读全盘，含 /data/data 下别的应用私有目录）");
        } else if (SHIZUKU.equals(b)) {
            sb.append("Shizuku（shell 身份，能读大部分受保护目录，private 里个别受限）");
        } else {
            sb.append("Dhizuku（设备所有者身份）");
        }
        if (!DIRECT.equals(b)) {
            sb.append(" · 写文件走 base64 传输，不怕中文和特殊字符");
        }
        return sb.toString();
    }

    public static String hint() {
        return "读别的应用私有目录（/data/data/包名）需要特权：root 最全，Shizuku 次之。公共目录用「所有文件访问」就够。还有一个办法是 SAF 授权某个目录，授权一次长期有效，之后能直接读写那个目录，不用特权。";
    }
}
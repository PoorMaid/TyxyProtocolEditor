package com.tyxy.ga;

import android.app.Activity;
import android.content.Context;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

public class Tree {

    public static final int FS = 0;
    public static final int MEM = 1;

    public static int mode = FS;
    public static String dir = "";
    public static long focus = -1;

    public static class Row {
        public int type;
        public String name = "";
        public String detail = "";
        public String path = "";
        public long addr;
        public long size;
        public boolean canWrite;
    }

    public static String base(Context c) {
        try {
            File d = c.getExternalFilesDir(null).getParentFile().getParentFile();
            return d.getAbsolutePath();
        } catch (Throwable t) {
            return "/sdcard/Android/data";
        }
    }

    public static String appData(Context c) {
        try {
            return c.getExternalFilesDir(null).getParentFile().getAbsolutePath();
        } catch (Throwable t) {
            return "/sdcard/Android/data";
        }
    }

    public static void jump(String s) {
        try {
            String t = s.trim();
            if (t.startsWith("0x") || t.startsWith("0X")) {
                t = t.substring(2);
            }
            focus = Long.parseLong(t, 16);
        } catch (Throwable e) {
            focus = -1;
        }
    }

    public static void home(Context c) {
        mode = FS;
        dir = appData(c);
    }

    public static String up() {
        if (mode == MEM) {
            return dir;
        }
        int i = dir.lastIndexOf('/');
        if (i > 1) {
            dir = dir.substring(0, i);
        } else {
            dir = "/";
        }
        return dir;
    }

    public static String size(long n) {
        if (n < 1024) {
            return n + "B";
        }
        if (n < 1048576) {
            return (n / 1024) + "K";
        }
        if (n < 1073741824L) {
            return (n / 1048576) + "M";
        }
        return (n / 1073741824L) + "G";
    }

    public static ArrayList<Row> list(Activity a) {
        if (mode == MEM) {
            return maps();
        }
        return files(a);
    }

    static ArrayList<Row> files(Activity a) {
        ArrayList<Row> out = new ArrayList<Row>();
        try {
            File d = new File(dir);
            if (!d.exists()) {
                dir = "/sdcard";
                d = new File(dir);
            }
            File[] fs = d.listFiles();
            if (fs == null) {
                return out;
            }
            for (int i = 0; i < fs.length; i++) {
                Row r = new Row();
                r.path = fs[i].getAbsolutePath();
                r.name = fs[i].getName();
                r.type = fs[i].isDirectory() ? 1 : 0;
                r.size = fs[i].isDirectory() ? 0 : fs[i].length();
                r.canWrite = fs[i].canWrite();
                r.detail = fs[i].isDirectory() ? "目录" : size(r.size);
                out.add(r);
            }
            Collections.sort(out, new Comparator<Row>() {
                public int compare(Row x, Row y) {
                    if (x.type != y.type) {
                        return y.type - x.type;
                    }
                    return x.name.compareToIgnoreCase(y.name);
                }
            });
        } catch (Throwable t) {
        }
        return out;
    }

    static ArrayList<Row> maps() {
        ArrayList<Row> out = new ArrayList<Row>();
        try {
            byte[] b = new byte[(int) new File("/proc/self/maps").length()];
            FileInputStream fi = new FileInputStream("/proc/self/maps");
            fi.read(b);
            fi.close();
            String[] ls = new String(b, "UTF-8").split("\n");
            for (int i = 0; i < ls.length; i++) {
                String s = ls[i].trim();
                if (s.length() == 0) {
                    continue;
                }
                String[] p = s.split("\\s+");
                if (p.length < 2) {
                    continue;
                }
                int k = p[0].indexOf('-');
                if (k < 0) {
                    continue;
                }
                long st;
                long en;
                try {
                    st = Long.parseLong(p[0].substring(0, k), 16);
                    en = Long.parseLong(p[0].substring(k + 1), 16);
                } catch (Throwable t) {
                    continue;
                }
                if (en - st < 4096) {
                    continue;
                }
                String name = p.length > 5 ? p[5] : "[anon]";
                if (name.startsWith("/dev/") || name.startsWith("/system/fonts") || name.contains("/apex/")) {
                    continue;
                }
                Row r = new Row();
                r.type = 2;
                r.name = name;
                r.addr = st;
                r.size = en - st;
                r.canWrite = p[1].startsWith("rw");
                r.detail = "0x" + Long.toHexString(st) + "-0x" + Long.toHexString(en) + "  " + size(en - st) + "  " + p[1];
                out.add(r);
            }
            Collections.sort(out, new Comparator<Row>() {
                public int compare(Row x, Row y) {
                    return x.size > y.size ? -1 : (x.size == y.size ? 0 : 1);
                }
            });
            if (focus > 0) {
                for (int i = 0; i < out.size(); i++) {
                    Row r = out.get(i);
                    if (focus >= r.addr && focus < r.addr + r.size) {
                        out.remove(i);
                        out.add(0, r);
                        break;
                    }
                }
            }
            if (out.size() > 400) {
                out = new ArrayList<Row>(out.subList(0, 400));
            }
        } catch (Throwable t) {
        }
        return out;
    }

    static boolean isText(File f) {
        try {
            if (f.length() > 4 * 1024 * 1024) {
                return false;
            }
            int n = (int) Math.min(2048, f.length());
            byte[] b = new byte[n];
            FileInputStream fi = new FileInputStream(f);
            fi.read(b);
            fi.close();
            int ok = 0;
            for (int i = 0; i < n; i++) {
                int c = b[i] & 0xFF;
                if (c == 9 || c == 10 || c == 13 || (c >= 32 && c < 127) || c >= 0xC2) {
                    ok++;
                }
            }
            return n == 0 || ok * 100 / n > 88;
        } catch (Throwable t) {
            return false;
        }
    }

    public static String read(File f, int max) {
        try {
            int n = (int) Math.min(max, f.length());
            byte[] b = new byte[n];
            FileInputStream fi = new FileInputStream(f);
            int r = 0;
            while (r < n) {
                int k = fi.read(b, r, n - r);
                if (k <= 0) {
                    break;
                }
                r += k;
            }
            fi.close();
            return new String(b, 0, r, "UTF-8");
        } catch (Throwable t) {
            return "";
        }
    }

    public static String hexFile(File f, long off, int len) {
        try {
            byte[] b = new byte[len];
            FileInputStream fi = new FileInputStream(f);
            long sk = 0;
            while (sk < off) {
                long k = fi.skip(off - sk);
                if (k <= 0) {
                    break;
                }
                sk += k;
            }
            int n = 0;
            while (n < len) {
                int k = fi.read(b, n, len - n);
                if (k <= 0) {
                    break;
                }
                n += k;
            }
            fi.close();
            if (n <= 0) {
                return "";
            }
            StringBuilder s = new StringBuilder();
            for (int i = 0; i < n; i += 16) {
                StringBuilder h = new StringBuilder();
                StringBuilder t = new StringBuilder();
                for (int k = 0; k < 16 && i + k < n; k++) {
                    int v = b[i + k] & 0xFF;
                    if (v < 16) {
                        h.append('0');
                    }
                    h.append(Integer.toHexString(v)).append(' ');
                    t.append(v >= 32 && v < 127 ? (char) v : '.');
                }
                while (h.length() < 48) {
                    h.append(' ');
                }
                s.append(String.format("%08x  ", off + i)).append(h).append(' ').append(t).append('\n');
            }
            return s.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    public static boolean save(File f, String text) {
        try {
            File bak = new File(f.getAbsolutePath() + ".tyxybak");
            if (f.exists() && !bak.exists()) {
                copy(f, bak);
            }
            FileOutputStream fo = new FileOutputStream(f, false);
            fo.write(text.getBytes("UTF-8"));
            fo.flush();
            fo.close();
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean copy(File a, File b) {
        try {
            FileInputStream fi = new FileInputStream(a);
            FileOutputStream fo = new FileOutputStream(b, false);
            byte[] buf = new byte[16384];
            int n;
            while ((n = fi.read(buf)) > 0) {
                fo.write(buf, 0, n);
            }
            fo.flush();
            fo.close();
            fi.close();
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean restore(File f) {
        File bak = new File(f.getAbsolutePath() + ".tyxybak");
        return bak.exists() && copy(bak, f);
    }

    public static boolean rename(File f, String nn) {
        try {
            File t = new File(f.getParentFile(), nn);
            return f.renameTo(t);
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean del(File f) {
        try {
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
}
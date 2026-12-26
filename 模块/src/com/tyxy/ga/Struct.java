package com.tyxy.ga;

import android.app.Activity;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.util.ArrayList;
import java.util.HashMap;

public class Struct {

    public static class F {
        public String name;
        public int off;
        public int type;

        public F(String n, int o, int t) {
            name = n;
            off = o;
            type = t;
        }
    }

    public static class S {
        public String name;
        public String base;
        public final ArrayList<F> fs = new ArrayList<F>();

        public S(String n, String b) {
            name = n;
            base = b;
        }
    }

    public static final ArrayList<S> list = new ArrayList<S>();
    static boolean loaded;
    static final HashMap<String, Long> MOD = new HashMap<String, Long>();

    static File file(Activity a) {
        File d = new File(a.getFilesDir(), "tyxy");
        d.mkdirs();
        return new File(d, "struct.txt");
    }

    public static void reload(Activity a) {
        loaded = false;
        load(a);
    }

    public static void load(Activity a) {
        if (loaded) {
            return;
        }
        loaded = true;
        list.clear();
        FileInputStream in = null;
        try {
            File f = file(a);
            byte[] b = new byte[(int) f.length()];
            in = new FileInputStream(f);
            int r = in.read(b);
            if (r <= 0) {
                return;
            }
            String[] ls = new String(b, 0, r, "UTF-8").split("\n");
            S cur = null;
            for (int i = 0; i < ls.length; i++) {
                String s = ls[i].trim();
                if (s.length() == 0) {
                    continue;
                }
                if (s.startsWith("S|")) {
                    String[] p = s.split("\\|");
                    if (p.length >= 3) {
                        cur = new S(p[1], p[2]);
                        list.add(cur);
                    }
                } else if (s.startsWith("F|") && cur != null) {
                    String[] p = s.split("\\|");
                    if (p.length >= 4) {
                        cur.fs.add(new F(p[1], Integer.parseInt(p[2]), Integer.parseInt(p[3])));
                    }
                }
            }
        } catch (Throwable t) {
        } finally {
            try {
                if (in != null) {
                    in.close();
                }
            } catch (Throwable t) {
            }
        }
    }

    public static void save(Activity a) {
        try {
            FileOutputStream o = new FileOutputStream(file(a));
            OutputStreamWriter w = new OutputStreamWriter(o, "UTF-8");
            for (int i = 0; i < list.size(); i++) {
                S s = list.get(i);
                w.write("S|" + s.name + "|" + s.base + "\n");
                for (int k = 0; k < s.fs.size(); k++) {
                    F f = s.fs.get(k);
                    w.write("F|" + f.name + "|" + f.off + "|" + f.type + "\n");
                }
            }
            w.flush();
            w.close();
        } catch (Throwable t) {
        }
    }

    static long module(String name) {
        if (MOD.containsKey(name)) {
            return MOD.get(name);
        }
        long r = -1;
        try {
            byte[] b = new byte[(int) new File("/proc/self/maps").length()];
            FileInputStream fi = new FileInputStream("/proc/self/maps");
            int rd = 0;
            while (rd < b.length) {
                int k = fi.read(b, rd, b.length - rd);
                if (k <= 0) {
                    break;
                }
                rd += k;
            }
            fi.close();
            String[] ls = new String(b, 0, rd, "UTF-8").split("\n");
            for (int i = 0; i < ls.length; i++) {
                String s = ls[i];
                if (!s.contains(name)) {
                    continue;
                }
                String[] p = s.trim().split("\\s+");
                if (p.length < 2) {
                    continue;
                }
                String path = p.length > 5 ? p[5] : "";
                if (!path.endsWith(name) && !path.contains("/" + name)) {
                    continue;
                }
                int k = p[0].indexOf('-');
                if (k < 0) {
                    continue;
                }
                long st = Long.parseLong(p[0].substring(0, k), 16);
                if (r < 0 || st < r) {
                    r = st;
                }
            }
        } catch (Throwable t) {
        }
        if (r >= 0) {
            MOD.put(name, r);
        }
        return r;
    }

    public static long base(String expr) {
        String s = expr == null ? "" : expr.trim();
        if (s.length() == 0) {
            return -1;
        }
        try {
            long add = 0;
            int p = s.indexOf('+');
            String head = s;
            if (p > 0) {
                head = s.substring(0, p).trim();
                String tail = s.substring(p + 1).trim();
                if (tail.startsWith("0x") || tail.startsWith("0X")) {
                    add = Long.parseLong(tail.substring(2), 16);
                } else {
                    add = Long.parseLong(tail);
                }
            }
            if (head.startsWith("0x") || head.startsWith("0X")) {
                return Long.parseLong(head.substring(2), 16) + add;
            }
            if (head.length() > 0 && Character.isDigit(head.charAt(0))) {
                return Long.parseLong(head) + add;
            }
            long m = module(head);
            if (m < 0) {
                return -1;
            }
            return m + add;
        } catch (Throwable t) {
            return -1;
        }
    }

    public static String read(S s) {
        long b = base(s.base);
        if (b < 0) {
            return "基址算不出来：" + s.base + "\n写法：0x1234abcd 绝对地址；libil2cpp.so+0x1a2b 模块+偏移";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(s.name).append("  @0x").append(Long.toHexString(b)).append('\n');
        for (int i = 0; i < s.fs.size(); i++) {
            F f = s.fs.get(i);
            double v = Mem.peek(b + f.off, f.type);
            sb.append(f.name).append(" +0x").append(Integer.toHexString(f.off)).append("  ")
                    .append(Mem.fmt(v, f.type)).append("  [").append(Mem.name(f.type)).append("]\n");
        }
        return sb.toString();
    }

    public static String table(S s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.fs.size(); i++) {
            F f = s.fs.get(i);
            sb.append(f.name).append(':').append(f.off).append(':').append(Mem.name(f.type).toLowerCase());
            if (i + 1 < s.fs.size()) {
                sb.append(';');
            }
        }
        return sb.toString();
    }

    public static void parseFields(S s, String text) {
        s.fs.clear();
        String[] ps = text.split(";");
        for (int i = 0; i < ps.length; i++) {
            String[] q = ps[i].trim().split(":");
            if (q.length < 3) {
                continue;
            }
            int t = Mem.INT;
            String tn = q[2].trim().toLowerCase();
            if (tn.startsWith("float")) {
                t = Mem.FLOAT;
            } else if (tn.startsWith("double")) {
                t = Mem.DOUBLE;
            } else if (tn.startsWith("long")) {
                t = Mem.LONG;
            } else if (tn.startsWith("short")) {
                t = Mem.SHORT;
            } else if (tn.startsWith("byte")) {
                t = Mem.BYTE;
            }
            int off;
            try {
                off = q[1].trim().startsWith("0x") ? Integer.parseInt(q[1].trim().substring(2), 16) : Integer.parseInt(q[1].trim());
            } catch (Throwable e) {
                continue;
            }
            s.fs.add(new F(q[0].trim(), off, t));
        }
    }

    public static boolean write(S s, F f, double v) {
        long b = base(s.base);
        if (b < 0) {
            return false;
        }
        return Mem.write(b + f.off, f.type, v);
    }
}
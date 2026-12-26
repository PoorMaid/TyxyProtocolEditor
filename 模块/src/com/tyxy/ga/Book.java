package com.tyxy.ga;

import android.app.Activity;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.util.ArrayList;

public class Book {

    public static class E {
        public String name;
        public long addr;
        public int type;
        public boolean stale;
        public String chain;
        public String plink;

        public E(String n, long a, int t) {
            name = n;
            addr = a;
            type = t;
        }

        public String line() {
            String c = chain == null ? "" : chain.replace('|', '>');
            String k = plink == null ? "" : plink.replace('|', '>');
            return name + "|" + addr + "|" + type + "|" + c + "|" + (stale ? "1" : "0") + "|" + k;
        }

        public String text() {
            String lk = (plink != null && plink.length() > 0) ? " [链]" : "";
            if (stale) {
                return name + lk + "  [失效]  [" + Mem.name(type) + "]  0x" + Long.toHexString(addr);
            }
            return name + lk + "  " + Mem.fmt(Mem.peek(addr, type)) + "  [" + Mem.name(type) + "]  0x" + Long.toHexString(addr);
        }
    }

    public static final ArrayList<E> list = new ArrayList<E>();
    static boolean loaded;
    static String tag = "";

    public static String tag() {
        if (tag.length() > 0) {
            return tag;
        }
        String s = Proc.selfStart();
        if (s.length() == 0) {
            s = Proc.selfPid() + "-" + System.currentTimeMillis() / 1000;
        }
        tag = s;
        return tag;
    }

    static File file(Activity a) {
        File d = new File(a.getFilesDir(), "tyxy");
        d.mkdirs();
        return new File(d, "book.txt");
    }

    static String readAll(File f) {
        FileInputStream in = null;
        try {
            in = new FileInputStream(f);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] b = new byte[4096];
            int r;
            while ((r = in.read(b)) > 0) {
                bo.write(b, 0, r);
            }
            return new String(bo.toByteArray(), "UTF-8");
        } catch (Throwable t) {
            return "";
        } finally {
            try {
                if (in != null) {
                    in.close();
                }
            } catch (Throwable t) {
            }
        }
    }

    public static void load(Activity a) {
        if (loaded) {
            return;
        }
        loaded = true;
        list.clear();
        try {
            File f = file(a);
            if (!f.exists()) {
                return;
            }
            String[] ls = readAll(f).split("\n");
            String saved = "";
            for (int i = 0; i < ls.length; i++) {
                String s = ls[i].trim();
                if (s.length() == 0) {
                    continue;
                }
                if (s.startsWith("@proc ")) {
                    saved = s.substring(6).trim();
                    continue;
                }
                String[] p = s.split("\\|");
                if (p.length < 3) {
                    continue;
                }
                E e = new E(p[0], Long.parseLong(p[1]), Integer.parseInt(p[2]));
                if (p.length >= 4 && p[3].length() > 0) {
                    e.chain = p[3].replace('>', '|');
                }
                if (p.length >= 6 && p[5].length() > 0) {
                    e.plink = p[5].replace('>', '|');
                }
                boolean pidChanged = saved.length() > 0 && !saved.equals(tag());
                if (p.length >= 5) {
                    e.stale = "1".equals(p[4]) || pidChanged;
                } else {
                    e.stale = pidChanged;
                }
                list.add(e);
            }
        } catch (Throwable t) {
        }
    }

    public static void reload(Activity a) {
        loaded = false;
        list.clear();
        load(a);
    }

    public static void save(Activity a) {
        try {
            FileOutputStream o = new FileOutputStream(file(a));
            OutputStreamWriter w = new OutputStreamWriter(o, "UTF-8");
            w.write("@proc " + tag() + "\n");
            for (int i = 0; i < list.size(); i++) {
                w.write(list.get(i).line());
                w.write("\n");
            }
            w.flush();
            w.close();
        } catch (Throwable t) {
        }
    }

    public static void add(Activity a, String name, long addr, int type) {
        load(a);
        E e = new E(name, addr, type);
        try {
            e.chain = Mem.chain(addr);
        } catch (Throwable t) {
        }
        list.add(0, e);
        save(a);
    }

    public static int addMany(Activity a, String pre, int n) {
        load(a);
        int c = 0;
        for (int i = 0; i < n; i++) {
            long ad = Mem.addrAt(i);
            if (ad == 0L) {
                continue;
            }
            E e = new E(pre + (i + 1), ad, Mem.typeAt(i));
            try {
                e.chain = Mem.chain(ad);
            } catch (Throwable t) {
            }
            list.add(0, e);
            c++;
        }
        save(a);
        return c;
    }

    public static int lockAll() {
        int n = 0;
        for (int i = 0; i < list.size(); i++) {
            E e = list.get(i);
            if (e == null || e.stale) {
                continue;
            }
            try {
                Mem.freeze(e.addr, e.type, Mem.peek(e.addr, e.type));
                n++;
            } catch (Throwable t) {
            }
        }
        return n;
    }

    public static int relocate(Activity a) {
        load(a);
        int ok = 0;
        for (int i = 0; i < list.size(); i++) {
            E e = list.get(i);
            if (!e.stale || e.chain == null || e.chain.length() == 0) {
                continue;
            }
            long p = 0;
            if (e.plink != null && e.plink.length() > 0) {
                p = resolvePlink(e.plink);
            }
            if (p == 0L) {
                try {
                    p = Mem.resolve(e.chain);
                } catch (Throwable t) {
                    p = 0;
                }
            }
            if (p == 0) {
                continue;
            }
            e.addr = p;
            e.stale = false;
            try {
                e.chain = Mem.chain(p);
            } catch (Throwable t) {
            }
            ok++;
        }
        if (ok > 0) {
            save(a);
        }
        return ok;
    }

    public static long resolvePlink(String s) {
        if (s == null || s.length() == 0) {
            return 0L;
        }
        int b = s.lastIndexOf('|');
        if (b <= 0 || b >= s.length() - 1) {
            return 0L;
        }
        long base = 0L;
        try {
            base = Mem.resolve(s.substring(0, b));
        } catch (Throwable t) {
            base = 0L;
        }
        if (base == 0L) {
            return 0L;
        }
        try {
            return Mem.chainResolve(base, Mem.offsOf(s.substring(b + 1)));
        } catch (Throwable t) {
            return 0L;
        }
    }

    public static void addLink(Activity a, String name, long addr, int type, String plink) {
        load(a);
        E e = new E(name, addr, type);
        e.plink = plink;
        try {
            e.chain = Mem.chain(addr);
        } catch (Throwable t) {
        }
        list.add(0, e);
        save(a);
    }

    static long followAt;

    public static int follow(Activity a) {
        if (System.currentTimeMillis() - followAt < 4000) {
            return 0;
        }
        followAt = System.currentTimeMillis();
        load(a);
        int n = 0;
        for (int i = 0; i < list.size(); i++) {
            E e = list.get(i);
            if (e.plink == null || e.plink.length() == 0) {
                continue;
            }
            if (!e.stale) {
                continue;
            }
            long p = resolvePlink(e.plink);
            if (p == 0L) {
                continue;
            }
            e.addr = p;
            e.stale = false;
            n++;
        }
        if (n > 0) {
            save(a);
        }
        return n;
    }

    public static void del(Activity a, int i) {
        if (i >= 0 && i < list.size()) {
            list.remove(i);
            save(a);
        }
    }

    public static int clearStale(Activity a) {
        int n = 0;
        for (int i = list.size() - 1; i >= 0; i--) {
            if (list.get(i).stale) {
                list.remove(i);
                n++;
            }
        }
        if (n > 0) {
            save(a);
        }
        return n;
    }

    public static int staleCount() {
        int n = 0;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).stale) {
                n++;
            }
        }
        return n;
    }

    public static boolean write(Activity a, int i, double v) {
        if (i < 0 || i >= list.size()) {
            return false;
        }
        E e = list.get(i);
        if (e.stale) {
            return false;
        }
        return Mem.write(e.addr, e.type, v);
    }

    public static boolean freeze(Activity a, int i, double v) {
        if (i < 0 || i >= list.size()) {
            return false;
        }
        E e = list.get(i);
        if (e.stale) {
            return false;
        }
        Mem.write(e.addr, e.type, v);
        Mem.freeze(e.addr, e.type, v);
        return true;
    }

    public static int unfreezeAll() {
        int n = 0;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).stale) {
                continue;
            }
            if (Mem.isFrozen(list.get(i).addr)) {
                Mem.unfreeze(list.get(i).addr);
                n++;
            }
        }
        return n;
    }
}
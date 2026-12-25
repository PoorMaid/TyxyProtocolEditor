package com.tyxy.ga;

import android.app.Activity;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;

public class Lock {

    public static class Item {
        public String name = "";
        public String tag = "";
        public long abs;
        public int type = Mem.INT;
        public double on;
        public double off;
        public boolean live;
    }

    public static final ArrayList<Item> items = new ArrayList<Item>();

    static File file(Activity a) {
        File d = new File(a.getFilesDir(), "tyxy");
        if (!d.exists()) {
            d.mkdirs();
        }
        return new File(d, "locks.txt");
    }

    static String b64(String s) {
        try {
            return android.util.Base64.encodeToString(s.getBytes("UTF-8"), android.util.Base64.NO_WRAP);
        } catch (Throwable t) {
            return "";
        }
    }

    static String un(String s) {
        try {
            return new String(android.util.Base64.decode(s, android.util.Base64.NO_WRAP), "UTF-8");
        } catch (Throwable t) {
            return "";
        }
    }

    public static void load(Activity a) {
        items.clear();
        try {
            File f = file(a);
            if (!f.exists()) {
                return;
            }
            byte[] buf = new byte[(int) f.length()];
            FileInputStream fi = new FileInputStream(f);
            fi.read(buf);
            fi.close();
            String[] ls = new String(buf, "UTF-8").split("\n");
            for (int i = 0; i < ls.length; i++) {
                String s = ls[i].trim();
                if (s.length() == 0) {
                    continue;
                }
                String[] p = s.split("\\|", -1);
                if (p.length < 7) {
                    continue;
                }
                Item it = new Item();
                it.name = un(p[0]);
                it.tag = un(p[1]);
                it.abs = Long.parseLong(p[2], 16);
                it.type = Integer.parseInt(p[3]);
                it.on = Double.parseDouble(p[4]);
                it.off = Double.parseDouble(p[5]);
                it.live = "1".equals(p[6]);
                if (it.name.length() > 0) {
                    items.add(it);
                }
            }
        } catch (Throwable t) {
        }
    }

    public static void save(Activity a) {
        try {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < items.size(); i++) {
                Item it = items.get(i);
                b.append(b64(it.name)).append('|')
                        .append(b64(it.tag)).append('|')
                        .append(Long.toHexString(it.abs)).append('|')
                        .append(it.type).append('|')
                        .append(it.on).append('|')
                        .append(it.off).append('|')
                        .append(it.live ? "1" : "0").append('\n');
            }
            FileOutputStream fo = new FileOutputStream(file(a));
            fo.write(b.toString().getBytes("UTF-8"));
            fo.close();
        } catch (Throwable t) {
        }
    }

    public static long addrOf(Item it) {
        long p = 0;
        if (it.tag != null && it.tag.length() > 0) {
            p = Mem.resolve(it.tag);
        }
        if (p == 0) {
            p = it.abs;
        }
        return p;
    }

    public static boolean set(Item it, boolean on) {
        long p = addrOf(it);
        if (p == 0) {
            return false;
        }
        it.live = on;
        if (on) {
            if (!Mem.write(p, it.type, it.on)) {
                return false;
            }
            Mem.freeze(p, it.type, it.on);
        } else {
            Mem.unfreeze(p);
            Mem.write(p, it.type, it.off);
        }
        return true;
    }

    public static int applyLive(Activity a) {
        load(a);
        int n = 0;
        for (int i = 0; i < items.size(); i++) {
            Item it = items.get(i);
            if (!it.live) {
                continue;
            }
            long p = addrOf(it);
            if (p == 0) {
                continue;
            }
            Mem.write(p, it.type, it.on);
            Mem.freeze(p, it.type, it.on);
            n++;
        }
        return n;
    }

    public static Item find(String name) {
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).name.equals(name)) {
                return items.get(i);
            }
        }
        return null;
    }

    public static Item add(String name, long p, String tag, int type, double on, double off) {
        Item it = find(name);
        if (it == null) {
            it = new Item();
            items.add(it);
        }
        it.name = name;
        it.abs = p;
        it.tag = tag;
        it.type = type;
        it.on = on;
        it.off = off;
        it.live = false;
        return it;
    }
}
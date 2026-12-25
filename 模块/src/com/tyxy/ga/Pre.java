package com.tyxy.ga;

import android.app.Activity;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;

public class Pre {

    public static class Item {
        public String name = "";
        public String script = "";
        public String tags = "";
        public double speed = 1.0;
        public boolean out = true;
        public boolean in = true;
    }

    public static final ArrayList<Item> items = new ArrayList<Item>();

    static File file(Activity a) {
        File d = new File(a.getFilesDir(), "tyxy");
        if (!d.exists()) {
            d.mkdirs();
        }
        return new File(d, "presets.txt");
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
                if (p.length < 6) {
                    continue;
                }
                Item it = new Item();
                it.name = un(p[0]);
                it.script = un(p[1]);
                it.speed = Double.parseDouble(p[2]);
                it.out = "1".equals(p[3]);
                it.in = "1".equals(p[4]);
                it.tags = un(p[5]);
                if (it.name.length() == 0) {
                    continue;
                }
                items.add(it);
            }
        } catch (Throwable t) {
        }
    }

    public static void save(Activity a, Item it) {
        load(a);
        boolean done = false;
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).name.equals(it.name)) {
                items.set(i, it);
                done = true;
            }
        }
        if (!done) {
            items.add(it);
        }
        flush(a);
    }

    public static void remove(Activity a, String name) {
        load(a);
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).name.equals(name)) {
                items.remove(i);
                break;
            }
        }
        flush(a);
    }

    static void flush(Activity a) {
        try {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < items.size(); i++) {
                Item it = items.get(i);
                b.append(b64(it.name)).append('|')
                        .append(b64(it.script)).append('|')
                        .append(it.speed).append('|')
                        .append(it.out ? "1" : "0").append('|')
                        .append(it.in ? "1" : "0").append('|')
                        .append(b64(it.tags)).append('\n');
            }
            FileOutputStream fo = new FileOutputStream(file(a));
            fo.write(b.toString().getBytes("UTF-8"));
            fo.close();
        } catch (Throwable t) {
        }
    }

    public static String tagsOf() {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < Mem.addr.size() && i < 64; i++) {
            String c = Mem.chain(Mem.addr.get(i));
            if (c.length() == 0) {
                continue;
            }
            if (b.length() > 0) {
                b.append(',');
            }
            b.append(c).append('@').append(Mem.typeAt(i));
        }
        return b.toString();
    }

    public static int applyTags(String tags) {
        if (tags == null || tags.length() == 0) {
            return 0;
        }
        String[] p = tags.split(",");
        int n = 0;
        for (int i = 0; i < p.length; i++) {
            try {
                String s = p[i];
                int at = s.lastIndexOf('@');
                int t = Integer.parseInt(s.substring(at + 1));
                long a = Mem.resolve(s.substring(0, at));
                if (a == 0) {
                    continue;
                }
                Mem.addr.add(a);
                Mem.vals.add(Mem.peek(a, t));
                Mem.typs.add(t);
                n++;
            } catch (Throwable e) {
            }
        }
        return n;
    }
}
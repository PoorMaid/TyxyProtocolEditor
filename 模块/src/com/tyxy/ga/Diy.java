package com.tyxy.ga;

import android.app.Activity;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;

public class Diy {

    public static class Act {
        public String name = "";
        public String code = "";
    }

    public static final ArrayList<Act> acts = new ArrayList<Act>();
    public static final ArrayList<Act> scripts = new ArrayList<Act>();
    public static final ArrayList<String> hooks = new ArrayList<String>();

    static File dir(Activity a) {
        File d = new File(a.getFilesDir(), "tyxy");
        if (!d.exists()) {
            d.mkdirs();
        }
        return d;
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

    static ArrayList<String> read(File f) {
        ArrayList<String> out = new ArrayList<String>();
        try {
            if (!f.exists()) {
                return out;
            }
            byte[] b = new byte[(int) f.length()];
            FileInputStream fi = new FileInputStream(f);
            fi.read(b);
            fi.close();
            String[] ls = new String(b, "UTF-8").split("\n");
            for (int i = 0; i < ls.length; i++) {
                if (ls[i].trim().length() > 0) {
                    out.add(ls[i]);
                }
            }
        } catch (Throwable t) {
        }
        return out;
    }

    static void write(File f, ArrayList<String> ls) {
        try {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < ls.size(); i++) {
                b.append(ls.get(i)).append('\n');
            }
            FileOutputStream fo = new FileOutputStream(f);
            fo.write(b.toString().getBytes("UTF-8"));
            fo.close();
        } catch (Throwable t) {
        }
    }

    public static void load(Activity a) {
        acts.clear();
        scripts.clear();
        hooks.clear();
        ArrayList<String> l1 = read(new File(dir(a), "actions.txt"));
        for (int i = 0; i < l1.size(); i++) {
            String[] p = l1.get(i).split("\\|", -1);
            if (p.length < 2) {
                continue;
            }
            Act x = new Act();
            x.name = un(p[0]);
            x.code = un(p[1]);
            if (x.name.length() > 0) {
                acts.add(x);
            }
        }
        ArrayList<String> l2 = read(new File(dir(a), "scripts.txt"));
        for (int i = 0; i < l2.size(); i++) {
            String[] p = l2.get(i).split("\\|", -1);
            if (p.length < 2) {
                continue;
            }
            Act x = new Act();
            x.name = un(p[0]);
            x.code = un(p[1]);
            if (x.name.length() > 0) {
                scripts.add(x);
            }
        }
        hooks.addAll(read(new File(dir(a), "hooks.txt")));
    }

    public static void saveActs(Activity a) {
        ArrayList<String> l = new ArrayList<String>();
        for (int i = 0; i < acts.size(); i++) {
            l.add(b64(acts.get(i).name) + "|" + b64(acts.get(i).code));
        }
        write(new File(dir(a), "actions.txt"), l);
    }

    public static void saveScripts(Activity a) {
        ArrayList<String> l = new ArrayList<String>();
        for (int i = 0; i < scripts.size(); i++) {
            l.add(b64(scripts.get(i).name) + "|" + b64(scripts.get(i).code));
        }
        write(new File(dir(a), "scripts.txt"), l);
    }

    public static void saveHooks(Activity a) {
        write(new File(dir(a), "hooks.txt"), hooks);
    }

    public static void put(ArrayList<Act> list, String name, String code) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).name.equals(name)) {
                list.get(i).code = code;
                return;
            }
        }
        Act x = new Act();
        x.name = name;
        x.code = code;
        list.add(x);
    }

    public static Act get(ArrayList<Act> list, String name) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).name.equals(name)) {
                return list.get(i);
            }
        }
        return null;
    }
}
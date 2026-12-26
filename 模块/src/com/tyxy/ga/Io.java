package com.tyxy.ga;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.net.Uri;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Locale;

public class Io {

    public static final String[] SEG = {"脚本", "快捷动作", "钩子", "动作编排", "预设", "网络", "触发器"};
    public static final String[] FILE = {"scripts.txt", "actions.txt", "hooks.txt", "macro.txt", "presets.txt", "net.txt", "triggers.txt"};

    public static boolean[] all() {
        boolean[] m = new boolean[SEG.length];
        for (int i = 0; i < m.length; i++) {
            m[i] = true;
        }
        return m;
    }

    static File dir(Activity a) {
        File d = new File(a.getFilesDir(), "tyxy");
        if (!d.exists()) {
            d.mkdirs();
        }
        return d;
    }

    static String b64(byte[] b) {
        try {
            return android.util.Base64.encodeToString(b, android.util.Base64.NO_WRAP);
        } catch (Throwable t) {
            return "";
        }
    }

    static byte[] un(String s) {
        try {
            return android.util.Base64.decode(s, android.util.Base64.NO_WRAP);
        } catch (Throwable t) {
            return new byte[0];
        }
    }

    static String enc(String s) {
        try {
            return android.util.Base64.encodeToString(s.getBytes("UTF-8"), android.util.Base64.NO_WRAP);
        } catch (Throwable t) {
            return "";
        }
    }

    static String dec(String s) {
        try {
            return new String(android.util.Base64.decode(s, android.util.Base64.NO_WRAP), "UTF-8");
        } catch (Throwable t) {
            return "";
        }
    }

    static byte[] readBytes(File f) {
        if (f == null || !f.exists()) {
            return new byte[0];
        }
        FileInputStream fi = null;
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
        try {
            fi = new FileInputStream(f);
            byte[] b = new byte[4096];
            int n;
            while ((n = fi.read(b)) > 0) {
                bo.write(b, 0, n);
            }
        } catch (Throwable t) {
        } finally {
            try {
                if (fi != null) {
                    fi.close();
                }
            } catch (Throwable e) {
            }
        }
        return bo.toByteArray();
    }

    static ArrayList<String> readLines(File f) {
        ArrayList<String> out = new ArrayList<String>();
        if (f == null || !f.exists()) {
            return out;
        }
        FileInputStream fi = null;
        try {
            byte[] b = new byte[(int) f.length()];
            fi = new FileInputStream(f);
            int n = 0;
            while (n < b.length) {
                int r = fi.read(b, n, b.length - n);
                if (r < 0) {
                    break;
                }
                n += r;
            }
            String[] ls = new String(b, 0, n, "UTF-8").split("\n");
            for (int i = 0; i < ls.length; i++) {
                if (ls[i].trim().length() > 0) {
                    out.add(ls[i]);
                }
            }
        } catch (Throwable t) {
        } finally {
            try {
                if (fi != null) {
                    fi.close();
                }
            } catch (Throwable e) {
            }
        }
        return out;
    }

    static boolean atomicWrite(File f, byte[] d) {
        File dirf = f.getParentFile();
        if (dirf != null && !dirf.exists()) {
            try {
                dirf.mkdirs();
            } catch (Throwable t) {
            }
        }
        File tmp = new File(f.getAbsolutePath() + ".tmp");
        FileOutputStream fo = null;
        try {
            fo = new FileOutputStream(tmp);
            fo.write(d);
            fo.flush();
            try {
                fo.getFD().sync();
            } catch (Throwable t) {
            }
            fo.close();
            fo = null;
            if (f.exists() && !f.delete()) {
                try {
                    f.delete();
                } catch (Throwable t) {
                }
            }
            if (!tmp.renameTo(f)) {
                FileOutputStream f2 = new FileOutputStream(f);
                f2.write(d);
                f2.flush();
                try {
                    f2.getFD().sync();
                } catch (Throwable t) {
                }
                f2.close();
                tmp.delete();
            }
            return f.exists() && f.length() == d.length;
        } catch (Throwable t) {
            try {
                if (fo != null) {
                    fo.close();
                }
            } catch (Throwable t2) {
            }
            try {
                tmp.delete();
            } catch (Throwable t3) {
            }
            return false;
        }
    }

    static void writeLines(File f, ArrayList<String> ls) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < ls.size(); i++) {
            b.append(ls.get(i)).append('\n');
        }
        byte[] d;
        try {
            d = b.toString().getBytes("UTF-8");
        } catch (Throwable t) {
            return;
        }
        if (!atomicWrite(f, d)) {
            try {
                Panel.log("落盘失败 " + f.getName() + "（空间不足或没权限？）");
            } catch (Throwable t) {
            }
        }
    }

    public static String exportText(Activity a, boolean[] mask) {
        StringBuilder b = new StringBuilder();
        b.append("# 田园蜥蜴辅助备份 2\n");
        b.append("# 每段可以单独导出，导入是合并，不会覆盖已有内容\n");
        if (mask == null) {
            mask = all();
        }
        for (int i = 0; i < FILE.length; i++) {
            if (i < mask.length && !mask[i]) {
                continue;
            }
            File f = new File(dir(a), FILE[i]);
            if (!f.exists() || f.length() == 0) {
                continue;
            }
            try {
                byte[] d = new byte[(int) f.length()];
                FileInputStream fi = new FileInputStream(f);
                fi.read(d);
                fi.close();
                b.append("== ").append(FILE[i]).append(" ==\n");
                b.append(b64(d)).append('\n');
            } catch (Throwable t) {
            }
        }
        return b.toString();
    }

    static HashMap<String, ArrayList<String>> sections(String text) {
        HashMap<String, ArrayList<String>> map = new HashMap<String, ArrayList<String>>();
        String[] ls = text.split("\n");
        String cur = null;
        for (int i = 0; i < ls.length; i++) {
            String s = ls[i].trim();
            if (s.startsWith("== ") && s.endsWith(" ==")) {
                String n = s.substring(3, s.length() - 3).trim();
                boolean ok = false;
                for (int k = 0; k < FILE.length; k++) {
                    if (FILE[k].equals(n)) {
                        ok = true;
                    }
                }
                cur = ok ? n : null;
                if (cur != null) {
                    map.put(cur, new ArrayList<String>());
                }
                continue;
            }
            if (cur == null || s.length() == 0) {
                continue;
            }
            byte[] d = un(s);
            if (d.length == 0) {
                continue;
            }
            try {
                String body = new String(d, "UTF-8");
                String[] bl = body.split("\n");
                ArrayList<String> t = map.get(cur);
                for (int k = 0; k < bl.length; k++) {
                    if (bl[k].trim().length() > 0) {
                        t.add(bl[k].trim());
                    }
                }
            } catch (Throwable t) {
            }
        }
        return map;
    }

    static String keyOf(String line, int field) {
        String[] p = line.split("\\|", -1);
        if (p.length <= field) {
            return "";
        }
        String n = dec(p[field]);
        return n.length() == 0 ? p[field] : n;
    }

    static String rename(String line, int field, String nn) {
        String[] p = line.split("\\|", -1);
        if (p.length <= field) {
            return line;
        }
        p[field] = enc(nn);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < p.length; i++) {
            if (i > 0) {
                b.append('|');
            }
            b.append(p[i]);
        }
        return b.toString();
    }

    public static int[] importMerge(Activity a, String text, boolean[] mask) {
        int[] n = new int[FILE.length];
        if (text == null || text.trim().length() == 0) {
            return n;
        }
        HashMap<String, ArrayList<String>> map = sections(text);
        if (mask == null) {
            mask = all();
        }
        for (int i = 0; i < FILE.length; i++) {
            if (i < mask.length && !mask[i]) {
                continue;
            }
            ArrayList<String> inc = map.get(FILE[i]);
            if (inc == null || inc.isEmpty()) {
                continue;
            }
            File f = new File(dir(a), FILE[i]);
            ArrayList<String> cur = readLines(f);
            if (i == 2) {
                LinkedHashSet<String> set = new LinkedHashSet<String>(cur);
                for (int k = 0; k < inc.size(); k++) {
                    if (set.add(inc.get(k))) {
                        n[i]++;
                    }
                }
                writeLines(f, new ArrayList<String>(set));
            } else if (i == 3) {
                LinkedHashSet<String> steps = new LinkedHashSet<String>();
                ArrayList<String> out = new ArrayList<String>();
                if (!cur.isEmpty()) {
                    for (int k = 0; k < cur.size(); k++) {
                        String s = cur.get(k);
                        if (s.startsWith("@")) {
                            out.add(s);
                        } else if (steps.add(s)) {
                            out.add(s);
                        }
                    }
                } else {
                    int rep = 1;
                    int gap = 300;
                    for (int k = 0; k < inc.size(); k++) {
                        String s = inc.get(k);
                        if (s.startsWith("@repeat ")) {
                            try {
                                rep = (int) Double.parseDouble(s.substring(8).trim());
                            } catch (Throwable t) {
                            }
                        } else if (s.startsWith("@gap ")) {
                            try {
                                gap = (int) Double.parseDouble(s.substring(5).trim());
                            } catch (Throwable t) {
                            }
                        }
                    }
                    out.add("@repeat " + rep);
                    out.add("@gap " + gap);
                }
                for (int k = 0; k < inc.size(); k++) {
                    String s = inc.get(k);
                    if (s.startsWith("@")) {
                        continue;
                    }
                    if (steps.add(s)) {
                        out.add(s);
                        n[i]++;
                    }
                }
                writeLines(f, out);
            } else if (i == 5) {
                writeLines(f, inc);
                n[i] = inc.size();
                Net.load(a);
            } else {
                int field = 0;
                LinkedHashSet<String> set = new LinkedHashSet<String>();
                for (int k = 0; k < cur.size(); k++) {
                    set.add(keyOf(cur.get(k), field));
                }
                for (int k = 0; k < inc.size(); k++) {
                    String line = inc.get(k);
                    String base = keyOf(line, field);
                    String key = base;
                    String use = line;
                    int c = 2;
                    while (set.contains(key)) {
                        key = base + " (" + c + ")";
                        use = rename(line, field, key);
                        c++;
                    }
                    set.add(key);
                    cur.add(use);
                    n[i]++;
                }
                writeLines(f, cur);
                if (i == 6) {
                    Trig.load(a);
                }
            }
        }
        return n;
    }

    public static String name() {
        return "田园蜥蜴备份-" + new SimpleDateFormat("MMdd-HHmm", Locale.CHINA).format(new Date()) + ".txt";
    }

    public static boolean saveUri(Activity a, Uri u, String text) {
        try {
            OutputStream o = a.getContentResolver().openOutputStream(u, "wt");
            if (o == null) {
                return false;
            }
            o.write(text.getBytes("UTF-8"));
            o.flush();
            o.close();
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static String readUri(Activity a, Uri u) {
        try {
            InputStream in = a.getContentResolver().openInputStream(u);
            if (in == null) {
                return "";
            }
            byte[] buf = new byte[8192];
            StringBuilder b = new StringBuilder();
            int n;
            while ((n = in.read(buf)) > 0) {
                b.append(new String(buf, 0, n, "UTF-8"));
            }
            in.close();
            return b.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    public static String saveLocal(Activity a, String text) {
        try {
            File d = a.getExternalFilesDir(null);
            if (d == null) {
                d = dir(a);
            }
            File out = new File(d, name());
            byte[] dd = text.getBytes("UTF-8");
            if (!atomicWrite(out, dd)) {
                return "";
            }
            if (out.length() == 0) {
                return "";
            }
            return out.getAbsolutePath();
        } catch (Throwable t) {
            return "";
        }
    }

    public static void copy(Context c, String text) {
        try {
            ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("tyxy", text));
        } catch (Throwable t) {
        }
    }

    public static String paste(Context c) {
        try {
            ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm == null || cm.getPrimaryClip() == null || cm.getPrimaryClip().getItemCount() == 0) {
                return "";
            }
            CharSequence s = cm.getPrimaryClip().getItemAt(0).coerceToText(c);
            return s == null ? "" : s.toString();
        } catch (Throwable t) {
            return "";
        }
    }
}
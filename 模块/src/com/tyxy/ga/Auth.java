package com.tyxy.ga;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.util.ArrayList;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

public class Auth {

    public static volatile boolean on;
    public static volatile boolean jsonOn;
    public static volatile int jsonHits;
    public static volatile String key = "";
    public static final ArrayList<String> rules = new ArrayList<String>();
    static boolean installed;
    static String pkg = "";

    public static final String[] WORDS = {"vip", "svip", "member", "premium", "activate", "activated",
            "isactivate", "authorized", "auth", "verified", "license", "licence", "unlock", "unlocked",
            "purchase", "purchased", "paid", "trial", "expire", "expires", "expiry", "deadline", "valid",
            "pro", "forever", "permanent", "卡密", "激活", "授权", "会员"};

    static File file() {
        try {
            File d = Cfg.DIR;
            if (d == null) {
                return null;
            }
            d.mkdirs();
            return new File(d, "auth.txt");
        } catch (Throwable t) {
            return null;
        }
    }

    static String readAll(File f) {
        try {
            FileInputStream in = new FileInputStream(f);
            byte[] b = new byte[(int) f.length()];
            int n = in.read(b);
            in.close();
            if (n <= 0) {
                return "";
            }
            return new String(b, 0, n, "UTF-8");
        } catch (Throwable t) {
            return "";
        }
    }

    static void writeAll(File f, String s) {
        try {
            FileOutputStream o = new FileOutputStream(f);
            OutputStreamWriter w = new OutputStreamWriter(o, "UTF-8");
            w.write(s);
            w.flush();
            w.close();
            o.close();
        } catch (Throwable t) {
        }
    }

    public static void load(String p) {
        if (p != null && p.length() > 0) {
            pkg = p;
        }
        rules.clear();
        File f = file();
        if (f == null || !f.exists()) {
            on = false;
            return;
        }
        String s = readAll(f);
        String[] ls = s.split("\n");
        for (int i = 0; i < ls.length; i++) {
            String t = ls[i].trim();
            if (t.length() == 0 || t.startsWith("#")) {
                continue;
            }
            if (t.startsWith("on=")) {
                on = "1".equals(t.substring(3).trim());
                continue;
            }
            if (t.startsWith("json=")) {
                jsonOn = "1".equals(t.substring(5).trim());
                continue;
            }
            if (t.startsWith("key=")) {
                key = t.substring(4).trim();
                continue;
            }
            rules.add(t);
        }
    }

    public static void save() {
        File f = file();
        if (f == null) {
            return;
        }
        StringBuilder b = new StringBuilder();
        b.append("on=").append(on ? "1" : "0").append("\n");
        b.append("key=").append(key).append("\n");
        b.append("json=").append(jsonOn ? "1" : "0").append("\n");
        for (int i = 0; i < rules.size(); i++) {
            b.append(rules.get(i)).append("\n");
        }
        writeAll(f, b.toString());
    }

    public static String stat() {
        return (on ? "直通：开" : "直通：关") + " · 规则 " + rules.size() + " 条";
    }

    static boolean hit(String key) {
        if (key == null) {
            return false;
        }
        String k = key.toLowerCase(Locale.US);
        boolean ok = false;
        synchronized (rules) {
            try {
                for (int i = 0; i < rules.size(); i++) {
                    String r = rules.get(i);
                    if (r == null || r.length() == 0) {
                        continue;
                    }
                    r = r.toLowerCase(Locale.US);
                    if (k.equals(r) || k.indexOf(r) >= 0) {
                        ok = true;
                        break;
                    }
                }
            } catch (Throwable t) {
                ok = false;
            }
        }
        return ok;
    }

    static boolean suspect(String key) {
        if (key == null) {
            return false;
        }
        String k = key.toLowerCase(Locale.US);
        for (int i = 0; i < WORDS.length; i++) {
            if (k.indexOf(WORDS[i].toLowerCase(Locale.US)) >= 0) {
                return true;
            }
        }
        return false;
    }


    static final Pattern JB = Pattern.compile("(\"(?:is_?vip|vip|svip|member|is_?member|premium|is_?premium|activated|is_?activated|is_?auth[a-z]*|authorized|verified|unlocked|paid|is_?pay|forever|permanent)\"\\s*:\\s*)(false|\"0\"|\"false\"|0)(\\s*[,}\\]])", Pattern.CASE_INSENSITIVE);
    static final Pattern JN = Pattern.compile("(\"(?:vip_?level|vipLevel|level|member_?level|svip_?level)\"\\s*:\\s*)(0)(\\s*[,}\\]])", Pattern.CASE_INSENSITIVE);

    public static String fixJson(String s) {
        if (s == null || s.length() == 0 || s.length() > 200000) {
            return s;
        }
        try {
            String o = JB.matcher(s).replaceAll("$1true$3");
            o = JN.matcher(o).replaceAll("$19$2");
            if (!o.equals(s)) {
                jsonHits++;
            }
            return o;
        } catch (Throwable t) {
            return s;
        }
    }

    public static void install(final ClassLoader cl) {
        if (installed) {
            return;
        }
        installed = true;
        try {
            final Class<?> c = Class.forName("android.app.SharedPreferencesImpl", false, cl);
            XposedBridge.hookAllMethods(c, "getBoolean", new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam p) throws Throwable {
                    if (!on || p.args == null || p.args.length < 1) {
                        return;
                    }
                    if (hit(String.valueOf(p.args[0])) && Boolean.FALSE.equals(p.getResult())) {
                        p.setResult(Boolean.TRUE);
                    }
                }
            });
            XposedBridge.hookAllMethods(c, "getInt", new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam p) throws Throwable {
                    if (!on || p.args == null || p.args.length < 1) {
                        return;
                    }
                    Object r = p.getResult();
                    if (hit(String.valueOf(p.args[0])) && r instanceof Integer && ((Integer) r).intValue() <= 0) {
                        p.setResult(Integer.valueOf(1));
                    }
                }
            });
            XposedBridge.hookAllMethods(c, "getLong", new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam p) throws Throwable {
                    if (!on || p.args == null || p.args.length < 1) {
                        return;
                    }
                    Object r = p.getResult();
                    if (hit(String.valueOf(p.args[0])) && r instanceof Long) {
                        long v = ((Long) r).longValue();
                        if (v < 4102444800L) {
                            p.setResult(Long.valueOf(4102444800L));
                        }
                    }
                }
            });
            XposedBridge.hookAllMethods(c, "getString", new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam p) throws Throwable {
                    if (!on || p.args == null || p.args.length < 1) {
                        return;
                    }
                    if (!hit(String.valueOf(p.args[0]))) {
                        return;
                    }
                    Object r = p.getResult();
                    String k = String.valueOf(p.args[0]).toLowerCase(Locale.US);
                    if (r == null || String.valueOf(r).length() == 0 || "0".equals(String.valueOf(r)) || "false".equals(String.valueOf(r))) {
                        if (k.indexOf("time") >= 0 || k.indexOf("date") >= 0 || k.indexOf("expire") >= 0 || k.indexOf("deadline") >= 0) {
                            p.setResult("2099-12-31 23:59:59");
                        } else {
                            p.setResult("1");
                        }
                    }
                }
            });
            XposedBridge.hookAllMethods(c, "getFloat", new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam p) throws Throwable {
                    if (!on || p.args == null || p.args.length < 1) {
                        return;
                    }
                    Object r = p.getResult();
                    if (hit(String.valueOf(p.args[0])) && r instanceof Float && ((Float) r).floatValue() <= 0f) {
                        p.setResult(Float.valueOf(1f));
                    }
                }
            });
        } catch (Throwable t) {
            try {
                XposedBridge.log("GA auth sp fail " + t);
            } catch (Throwable t2) {
            }
        }
        try {
            Class<?> e = Class.forName("android.app.SharedPreferencesImpl$EditorImpl", false, cl);
            XposedBridge.hookAllMethods(e, "putBoolean", new XC_MethodHook() {
                protected void beforeHookedMethod(MethodHookParam p) throws Throwable {
                    if (!on || p.args == null || p.args.length < 2) {
                        return;
                    }
                    if (hit(String.valueOf(p.args[0])) && Boolean.FALSE.equals(p.args[1])) {
                        p.args[1] = Boolean.TRUE;
                    }
                }
            });
            XposedBridge.hookAllMethods(e, "putInt", new XC_MethodHook() {
                protected void beforeHookedMethod(MethodHookParam p) throws Throwable {
                    if (!on || p.args == null || p.args.length < 2) {
                        return;
                    }
                    if (hit(String.valueOf(p.args[0])) && p.args[1] instanceof Integer && ((Integer) p.args[1]).intValue() <= 0) {
                        p.args[1] = Integer.valueOf(1);
                    }
                }
            });
        } catch (Throwable t3) {
            try {
                XposedBridge.log("GA auth ed fail " + t3);
            } catch (Throwable t4) {
            }
        }
    }

    static File prefsDir(Context c) {
        try {
            File d = new File(c.getApplicationInfo().dataDir, "shared_prefs");
            return d;
        } catch (Throwable t) {
            return null;
        }
    }

    public static ArrayList<String[]> scan(Context c) {
        ArrayList<String[]> o = new ArrayList<String[]>();
        File d = prefsDir(c);
        if (d == null || !d.isDirectory()) {
            return o;
        }
        File[] fs = d.listFiles();
        if (fs == null) {
            return o;
        }
        Pattern p = Pattern.compile("<(boolean|int|long|float|string)\\s+name=\"([^\"]+)\"\\s+value=\"([^\"]*)\"");
        for (int i = 0; i < fs.length; i++) {
            if (fs[i] == null || !fs[i].isFile() || fs[i].length() > 512 * 1024) {
                continue;
            }
            String s = readAll(fs[i]);
            Matcher m = p.matcher(s);
            while (m.find()) {
                String key = m.group(2);
                if (!suspect(key)) {
                    continue;
                }
                o.add(new String[]{fs[i].getName(), key, m.group(1), m.group(3)});
                if (o.size() >= 200) {
                    return o;
                }
            }
        }
        return o;
    }

    public static int addRule(String key) {
        if (key == null || key.length() == 0) {
            return 0;
        }
        synchronized (rules) {
            for (int i = 0; i < rules.size(); i++) {
                if (rules.get(i).equalsIgnoreCase(key)) {
                    return 0;
                }
            }
            rules.add(key);
        }
        save();
        return 1;
    }

    public static boolean patchXml(Context c, String fileName, String key) {
        File d = prefsDir(c);
        if (d == null) {
            return false;
        }
        File f = new File(d, fileName);
        if (!f.isFile()) {
            return false;
        }
        String s = readAll(f);
        if (s.length() == 0) {
            return false;
        }
        String lk = key.toLowerCase(Locale.US);
        boolean bool = true;
        String nv = "true";
        if (lk.indexOf("expire") >= 0 || lk.indexOf("time") >= 0 || lk.indexOf("date") >= 0 || lk.indexOf("deadline") >= 0) {
            bool = false;
            nv = "4102444800000";
        } else if (lk.indexOf("level") >= 0 || lk.indexOf("count") >= 0 || lk.indexOf("num") >= 0) {
            bool = false;
            nv = "9";
        } else if (lk.indexOf("name") >= 0 || lk.indexOf("code") >= 0 || lk.indexOf("key") >= 0) {
            bool = false;
            nv = "ACTIVATED";
        }
        Pattern p = Pattern.compile("(<(boolean|int|long|float|string)\\s+name=\"" + Pattern.quote(key) + "\"\\s+value=\")([^\"]*)(\")");
        Matcher m = p.matcher(s);
        if (!m.find()) {
            return false;
        }
        String tp = m.group(2);
        String real = nv;
        if ("boolean".equals(tp)) {
            real = "true";
        } else if ("int".equals(tp)) {
            real = bool ? "1" : nv;
        } else if ("long".equals(tp)) {
            real = bool ? "1" : nv;
        } else if ("float".equals(tp)) {
            real = "1.0";
        }
        String out = m.replaceFirst(Matcher.quoteReplacement(m.group(1) + real + m.group(4)));
        File bak = new File(d, fileName + ".tyxybak");
        if (!bak.exists()) {
            writeAll(bak, s);
        }
        writeAll(f, out);
        return true;
    }

    public static int patchAll(Context c, ArrayList<String[]> sel) {
        int n = 0;
        for (int i = 0; i < sel.size(); i++) {
            try {
                addRule(sel.get(i)[1]);
                if (patchXml(c, sel.get(i)[0], sel.get(i)[1])) {
                    n++;
                }
            } catch (Throwable t) {
            }
        }
        on = true;
        save();
        return n;
    }

    public static int applyAll(Context c) {
        ArrayList<String[]> ls = scan(c);
        return patchAll(c, ls);
    }

    public static void off() {
        on = false;
        save();
    }


    public static void installJson(final ClassLoader cl) {
        try {
            final Class<?> rb = Class.forName("okhttp3.ResponseBody", false, cl);
            XposedBridge.hookAllMethods(rb, "string", new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam p) throws Throwable {
                    if (!jsonOn) {
                        return;
                    }
                    Object r = p.getResult();
                    if (r instanceof String) {
                        p.setResult(fixJson((String) r));
                    }
                }
            });
        } catch (Throwable t) {
            try {
                XposedBridge.log("GA auth json skip " + t);
            } catch (Throwable t2) {
            }
        }
    }

    public static ArrayList<String[]> dbScan(Context c) {
        ArrayList<String[]> o = new ArrayList<String[]>();
        File d = dbDir(c);
        if (d == null || !d.isDirectory()) {
            return o;
        }
        File[] fs = d.listFiles();
        if (fs == null) {
            return o;
        }
        for (int i = 0; i < fs.length && o.size() < 120; i++) {
            if (fs[i] == null || !fs[i].isFile() || fs[i].length() == 0 || fs[i].length() > 20 * 1024 * 1024) {
                continue;
            }
            String nm = fs[i].getName();
            if (nm.endsWith("-wal") || nm.endsWith("-shm") || nm.endsWith("-journal")) {
                continue;
            }
            try {
                android.database.sqlite.SQLiteDatabase db = android.database.sqlite.SQLiteDatabase.openDatabase(fs[i].getAbsolutePath(), null, android.database.sqlite.SQLiteDatabase.OPEN_READONLY);
                android.database.Cursor tc = db.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null);
                ArrayList<String> ts = new ArrayList<String>();
                while (tc.moveToNext() && ts.size() < 30) {
                    String t = tc.getString(0);
                    if (t != null && !t.startsWith("sqlite_") && !t.startsWith("android_")) {
                        ts.add(t);
                    }
                }
                tc.close();
                for (int k = 0; k < ts.size() && o.size() < 120; k++) {
                    android.database.Cursor cc = db.rawQuery("PRAGMA table_info(" + ts.get(k) + ")", null);
                    while (cc.moveToNext() && o.size() < 120) {
                        String col = cc.getString(1);
                        String tp = cc.getString(2);
                        if (col != null && suspect(col)) {
                            o.add(new String[]{nm, ts.get(k), col, tp == null ? "" : tp});
                        }
                    }
                    cc.close();
                }
                db.close();
            } catch (Throwable t) {
            }
        }
        return o;
    }

    static File dbDir(Context c) {
        try {
            return new File(c.getApplicationInfo().dataDir, "databases");
        } catch (Throwable t) {
            return null;
        }
    }

    public static int dbPatch(Context c, String dbName) {
        File d = dbDir(c);
        if (d == null) {
            return 0;
        }
        File f = new File(d, dbName);
        if (!f.isFile()) {
            return 0;
        }
        int n = 0;
        try {
            File bak = new File(d, dbName + ".tyxybak");
            if (!bak.exists()) {
                copy(f, bak);
            }
            android.database.sqlite.SQLiteDatabase db = android.database.sqlite.SQLiteDatabase.openDatabase(f.getAbsolutePath(), null, android.database.sqlite.SQLiteDatabase.OPEN_READWRITE);
            android.database.Cursor tc = db.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null);
            ArrayList<String> ts = new ArrayList<String>();
            while (tc.moveToNext() && ts.size() < 30) {
                String t = tc.getString(0);
                if (t != null && !t.startsWith("sqlite_") && !t.startsWith("android_")) {
                    ts.add(t);
                }
            }
            tc.close();
            for (int k = 0; k < ts.size(); k++) {
                android.database.Cursor cc = db.rawQuery("PRAGMA table_info(" + ts.get(k) + ")", null);
                ArrayList<String> cols = new ArrayList<String>();
                while (cc.moveToNext()) {
                    String col = cc.getString(1);
                    if (col != null && suspect(col)) {
                        cols.add(col);
                    }
                }
                cc.close();
                for (int m = 0; m < cols.size(); m++) {
                    String col = cols.get(m);
                    String lk = col.toLowerCase(Locale.US);
                    try {
                        if (lk.indexOf("time") >= 0 || lk.indexOf("date") >= 0 || lk.indexOf("expire") >= 0 || lk.indexOf("deadline") >= 0) {
                            db.execSQL("UPDATE " + ts.get(k) + " SET " + col + "=4102444800");
                        } else if (lk.indexOf("name") >= 0 || lk.indexOf("key") >= 0 || lk.indexOf("code") >= 0) {
                            db.execSQL("UPDATE " + ts.get(k) + " SET " + col + "='ACTIVATED'");
                        } else {
                            db.execSQL("UPDATE " + ts.get(k) + " SET " + col + "=1");
                        }
                        n++;
                    } catch (Throwable t2) {
                    }
                }
            }
            db.close();
        } catch (Throwable t3) {
        }
        return n;
    }

    static void copy(File a, File b) {
        try {
            FileInputStream in = new FileInputStream(a);
            FileOutputStream out = new FileOutputStream(b);
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            in.close();
            out.close();
        } catch (Throwable t) {
        }
    }

    public static ArrayList<String[]> fileScan(Context c) {
        ArrayList<String[]> o = new ArrayList<String[]>();
        try {
            File base = new File(c.getApplicationInfo().dataDir);
            walk(base, new File(base, "shared_prefs").getAbsolutePath(), o, 0);
        } catch (Throwable t) {
        }
        return o;
    }

    static void walk(File d, String skip, ArrayList<String[]> o, int dep) {
        if (d == null || dep > 6 || o.size() >= 60) {
            return;
        }
        File[] fs = d.listFiles();
        if (fs == null) {
            return;
        }
        for (int i = 0; i < fs.length && o.size() < 60; i++) {
            File f = fs[i];
            if (f == null) {
                continue;
            }
            String p = f.getAbsolutePath();
            if (f.isDirectory()) {
                String nm = f.getName();
                if (nm.equals("shared_prefs") || nm.equals("databases") || nm.equals("cache") || nm.equals("code_cache") || nm.equals("lib") || nm.equals("no_backup")) {
                    continue;
                }
                walk(f, skip, o, dep + 1);
                continue;
            }
            long len = f.length();
            if (len == 0 || len > 256 * 1024) {
                continue;
            }
            String nm = f.getName();
            if (!(nm.endsWith(".json") || nm.endsWith(".xml") || nm.endsWith(".cfg") || nm.endsWith(".ini") || nm.endsWith(".dat") || nm.endsWith(".txt") || nm.endsWith(".conf") || nm.endsWith(".properties"))) {
                continue;
            }
            String s = readAll(f);
            if (s.length() == 0) {
                continue;
            }
            String lk = s.toLowerCase(Locale.US);
            for (int k = 0; k < WORDS.length; k++) {
                if (lk.indexOf(WORDS[k].toLowerCase(Locale.US)) >= 0) {
                    o.add(new String[]{p, WORDS[k]});
                    break;
                }
            }
        }
    }

    public static int filePatch(Context c, String path) {
        File f = new File(path);
        if (!f.isFile() || f.length() > 256 * 1024) {
            return 0;
        }
        String s = readAll(f);
        if (s.length() == 0) {
            return 0;
        }
        String o = fixJson(s);
        o = o.replaceAll("(?i)(\b(?:is_?vip|vip|svip|is_?member|member|premium|activated|is_?auth[a-z]*|verified|unlocked|paid)\"?\\s*[=:]\\s*)\"?(?:0|false)\"?", "$1true");
        o = o.replaceAll("(?i)(\b(?:is_?vip|vip|svip|is_?member|member|premium|activated|verified|unlocked|paid)\"?\\s*[=:]\\s*)\"?(?:0|false)\"?", "$1true");
        if (o.equals(s)) {
            return 0;
        }
        if (!new File(path + ".tyxybak").exists()) {
            writeAll(new File(path + ".tyxybak"), s);
        }
        writeAll(f, o);
        return 1;
    }

    public static void attach(Activity a) {
        load(null);
        install(Auth.class.getClassLoader());
    }
}
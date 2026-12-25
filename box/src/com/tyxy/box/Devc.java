package com.tyxy.box;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Environment;

import java.io.File;
import java.util.Random;

public class Devc {

    public static final String[][] PRESET = new String[][]{
            {"小米 13", "Xiaomi", "2211133C", "fuxi", "fuxi", "0"},
            {"红米 K60", "Redmi", "23013RK75C", "mondrian", "mondrian", "0"},
            {"华为 Mate 50", "HUAWEI", "CET-AL00", "CET", "CET-AL00", "0"},
            {"OPPO Find X6", "OPPO", "PGFM10", "OP594DL1", "PGFM10", "0"},
            {"vivo X90", "vivo", "V2241A", "PD2241", "V2241A", "0"},
            {"三星 S23", "samsung", "SM-S9110", "dm3q", "dm3q", "0"},
            {"小米平板 6", "Xiaomi", "23043RP34C", "liuqin", "liuqin", "1"},
            {"华为平板 MatePad", "HUAWEI", "DBY-W09", "DBY", "DBY-W09", "1"}
    };

    static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("box", 0);
    }

    public static boolean on(Context c) {
        return sp(c).getBoolean("devOn", false);
    }

    public static String get(Context c, String k, String d) {
        String v = sp(c).getString("dev" + k, d);
        return v == null ? d : v;
    }

    public static void put(Context c, String k, String v) {
        sp(c).edit().putString("dev" + k, v).commit();
    }

    public static String aid(Context c) {
        String a = get(c, "Aid", "");
        if (a.length() == 0) {
            a = randAid();
            put(c, "Aid", a);
        }
        return a;
    }

    public static String randAid() {
        Random r = new Random();
        StringBuilder sb = new StringBuilder();
        String hex = "0123456789abcdef";
        for (int i = 0; i < 16; i++) {
            sb.append(hex.charAt(r.nextInt(16)));
        }
        return sb.toString();
    }

    public static File file() {
        File d = new File(Environment.getExternalStorageDirectory(), "Download/TYXY");
        if (!d.exists()) {
            d.mkdirs();
        }
        return new File(d, "device.cfg");
    }

    public static void save(Context c) {
        StringBuilder sb = new StringBuilder();
        sb.append("on=").append(on(c) ? "1" : "0").append("\n");
        sb.append("brand=").append(get(c, "Brand", "")).append("\n");
        sb.append("model=").append(get(c, "Model", "")).append("\n");
        sb.append("device=").append(get(c, "Device", "")).append("\n");
        sb.append("product=").append(get(c, "Product", "")).append("\n");
        sb.append("aid=").append(get(c, "Aid", "")).append("\n");
        sb.append("tablet=").append(sp(c).getBoolean("devTab", false) ? "1" : "0").append("\n");
        sb.append("scope=").append(get(c, "Scope", "all")).append("\n");
        sb.append("pkgs=").append(get(c, "Pkgs", "")).append("\n");
        try {
            Io.writeAtomic(file(), Io.u8(sb.toString()));
        } catch (Throwable t) {
        }
    }

    public static void clear(Context c) {
        SharedPreferences.Editor e = sp(c).edit();
        e.remove("devOn");
        e.remove("devBrand");
        e.remove("devModel");
        e.remove("devDevice");
        e.remove("devProduct");
        e.remove("devAid");
        e.remove("devTab");
        e.remove("devScope");
        e.remove("devPkgs");
        e.commit();
        try {
            file().delete();
        } catch (Throwable t) {
        }
    }

    public static String presetName(Context c) {
        String m = get(c, "Preset", "");
        return m.length() == 0 ? "自定义" : m;
    }

    public static void applyPreset(Context c, int idx) {
        String[] p = PRESET[idx];
        put(c, "Preset", p[0]);
        put(c, "Brand", p[1]);
        put(c, "Model", p[2]);
        put(c, "Device", p[3]);
        put(c, "Product", p[4]);
        sp(c).edit().putBoolean("devTab", "1".equals(p[5])).commit();
        put(c, "Aid", randAid());
    }

    public static void randomAll(Context c) {
        Random r = new Random();
        int i = r.nextInt(PRESET.length);
        String[] p = PRESET[i];
        put(c, "Preset", p[0] + "（随机）");
        put(c, "Brand", p[1]);
        put(c, "Model", p[2]);
        put(c, "Device", p[3]);
        put(c, "Product", p[4]);
        sp(c).edit().putBoolean("devTab", "1".equals(p[5])).commit();
        put(c, "Aid", randAid());
    }

    public static String summary(Context c) {
        if (!on(c)) {
            return "没开 · 打开后容器里的应用看到的是下面这套";
        }
        String b = get(c, "Brand", "");
        String m = get(c, "Model", "");
        String sc = get(c, "Scope", "all");
        String s = "all".equals(sc) ? "全部应用" : ("allow".equals(sc) ? "只对选中的应用" : "除选中的应用外");
        return b + " " + m + " · " + s + (sp(c).getBoolean("devTab", false) ? " · 平板模式" : "");
    }
}
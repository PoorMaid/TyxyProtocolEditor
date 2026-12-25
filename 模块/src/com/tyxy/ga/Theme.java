package com.tyxy.ga;

public class Theme {

    public static final String[] NAMES = new String[]{"墨绿夜景", "深海蓝夜", "浅色白昼", "琥珀夜"};

    static final int[][] P = new int[][]{
            {0xFF4CE0B3, 0xFFE9F2F8, 0xFF93A9BA, 0xFFFFD36E, 0xF40A1016, 0xFF16232E, 0xFF23323E},
            {0xFF4AA8FF, 0xFFE6F1FF, 0xFF9CB4CE, 0xFFFFD36E, 0xF4061018, 0xFF101E2C, 0xFF1B2C3E},
            {0xFF0B6E4F, 0xFF16232E, 0xFF445565, 0xFF7A4A00, 0xFAF5F8FA, 0xFFE8EEF3, 0xFFD3DEE7},
            {0xFFFFB648, 0xFFF6EEE4, 0xFFC2A385, 0xFFFF7A59, 0xF41A120A, 0xFF2A1E13, 0xFF3D2C1C}
    };

    public static int idx;
    public static volatile boolean anim = true;
    static boolean loaded;

    public static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        try {
            idx = Cfg.getInt("theme", 0);
            anim = Cfg.getInt("anim", 1) != 0;
        } catch (Throwable t) {
            idx = 0;
        }
        if (idx < 0 || idx >= P.length) {
            idx = 0;
        }
    }

    public static void save() {
        try {
            Cfg.put("theme", String.valueOf(idx));
            Cfg.put("anim", anim ? "1" : "0");
        } catch (Throwable t) {
        }
    }

    public static String name() {
        if (idx < 0 || idx >= NAMES.length) {
            return NAMES[0];
        }
        return NAMES[idx];
    }

    public static int next() {
        idx = (idx + 1) % P.length;
        save();
        apply();
        return idx;
    }

    public static void set(int i) {
        if (i < 0 || i >= P.length) {
            return;
        }
        idx = i;
        save();
        apply();
    }

    public static void setAnim(boolean b) {
        anim = b;
        save();
    }

    public static void apply() {
        if (idx < 0 || idx >= P.length) {
            idx = 0;
        }
        int[] c = P[idx];
        Panel.ACC = c[0];
        Panel.TXT = c[1];
        Panel.SUB = c[2];
        Panel.WARN = c[3];
        Panel.BGC = c[4];
        Panel.DIM = c[5];
        Panel.LINE = c[6];
        try {
            Esp.crossColor = c[0];
        } catch (Throwable t) {
        }
    }

    public static int[] colors() {
        int i = idx;
        if (i < 0 || i >= P.length) {
            i = 0;
        }
        return P[i];
    }

    public static boolean light() {
        return idx == 2;
    }

    static double lum(int c) {
        double r = ((c >> 16) & 255) / 255.0;
        double g = ((c >> 8) & 255) / 255.0;
        double b = (c & 255) / 255.0;
        r = r <= 0.04045 ? r / 12.92 : Math.pow((r + 0.055) / 1.055, 2.4);
        g = g <= 0.04045 ? g / 12.92 : Math.pow((g + 0.055) / 1.055, 2.4);
        b = b <= 0.04045 ? b / 12.92 : Math.pow((b + 0.055) / 1.055, 2.4);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    public static double ratio(int a, int b) {
        double la = lum(a);
        double lb = lum(b);
        double hi = la > lb ? la : lb;
        double lo = la > lb ? lb : la;
        return (hi + 0.05) / (lo + 0.05);
    }

    public static int onAcc() {
        int[] c = colors();
        return onColor(c[0]);
    }

    public static int onColor(int bg) {
        double w = ratio(0xFFFFFFFF, bg);
        double d = ratio(0xFF06231B, bg);
        return d >= w ? 0xFF06231B : 0xFFFFFFFF;
    }
}
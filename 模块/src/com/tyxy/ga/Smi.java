package com.tyxy.ga;

public class Smi {

    public static volatile boolean on;
    public static volatile double mul = 2d;
    public static volatile double add = 1d;

    public static double enc(double v) {
        if (!on) {
            return v;
        }
        return v * mul + add;
    }

    public static double dec(double v) {
        if (!on) {
            return v;
        }
        return (v - add) / mul;
    }

    public static String num(double d) {
        if (d == (long) d) {
            return String.valueOf((long) d);
        }
        return String.valueOf(d);
    }

    public static String text() {
        if (!on) {
            return "关（按原值搜索、原值写入）";
        }
        return "开 · 内存值 = 你输入的值 × " + num(mul) + " + " + num(add);
    }

    public static String hint() {
        if (!on) {
            return "有些游戏把数值在内存里存成 值×2+1 这类形式，直接搜原值搜不到。开了这项，你在搜索框和写值框里照常填游戏里看到的数字，模块自己换算成内存里的样子。游戏不同，公式可能不同，下面的系数能自己改。";
        }
        return "现在搜索和写值都按上面的公式换算。搜出来的结果列表显示的是内存里的原始数字，不是游戏里那个数，别被吓到。";
    }

    public static void set(boolean b) {
        on = b;
        Cfg.put("smi", b ? "1" : "0");
    }

    public static void setK(double m, double a) {
        if (m == 0) {
            m = 1;
        }
        mul = m;
        add = a;
        Cfg.put("smi_mul", num(m));
        Cfg.put("smi_add", num(a));
    }

    public static void load() {
        on = "1".equals(Cfg.get("smi", "0"));
        try {
            mul = Double.parseDouble(Cfg.get("smi_mul", "2"));
        } catch (Throwable t) {
            mul = 2;
        }
        try {
            add = Double.parseDouble(Cfg.get("smi_add", "1"));
        } catch (Throwable t) {
            add = 1;
        }
        if (mul == 0) {
            mul = 1;
        }
    }
}
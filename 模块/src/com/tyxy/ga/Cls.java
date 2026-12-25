package com.tyxy.ga;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;

public class Cls {

    static Class<?> find(String name) {
        String n = name == null ? "" : name.trim();
        if (n.length() == 0) {
            return null;
        }
        ClassLoader cl = HookKit.cl;
        try {
            return Class.forName(n, false, cl);
        } catch (Throwable t) {
        }
        try {
            return Class.forName(n);
        } catch (Throwable t) {
        }
        try {
            Package p = Cls.class.getPackage();
            String guess = (p == null ? "" : p.getName() + ".") + n;
            return Class.forName(guess, false, cl);
        } catch (Throwable t) {
        }
        return null;
    }

    public static String superOf(Class<?> c) {
        StringBuilder b = new StringBuilder();
        Class<?> s = c.getSuperclass();
        while (s != null && s != Object.class) {
            b.append(s.getName()).append(" < ");
            s = s.getSuperclass();
        }
        return b.length() == 0 ? "" : b.substring(0, b.length() - 3);
    }

    public static String info(String name) {
        Class<?> c = find(name);
        if (c == null) {
            return "找不到这个类。可能是混淆名、或者还没被加载。\n可以试：完整包名，或者去掉包名只写类名。";
        }
        StringBuilder b = new StringBuilder();
        b.append("类 ").append(c.getName()).append('\n');
        int mod = c.getModifiers();
        b.append(Modifier.isAbstract(mod) ? "abstract " : "").append(Modifier.isInterface(mod) ? "interface " : "class ").append('\n');
        String sp = superOf(c);
        if (sp.length() > 0) {
            b.append("继承 ").append(sp).append('\n');
        }
        Class<?>[] is = c.getInterfaces();
        for (int i = 0; i < is.length && i < 6; i++) {
            b.append("实现 ").append(is[i].getName()).append('\n');
        }
        b.append('\n');

        Field[] fs = c.getDeclaredFields();
        b.append("字段 ").append(fs.length).append('\n');
        for (int i = 0; i < fs.length && i < 40; i++) {
            b.append("  ").append(tn(fs[i].getType())).append(' ').append(fs[i].getName());
            if (Modifier.isStatic(fs[i].getModifiers())) {
                try {
                    fs[i].setAccessible(true);
                    Object v = fs[i].get(null);
                    if (v != null && (v instanceof Number || v instanceof Boolean || v instanceof String)) {
                        b.append(" = ").append(v);
                    }
                } catch (Throwable t) {
                }
            }
            b.append('\n');
        }
        if (fs.length > 40) {
            b.append("  …还有 ").append(fs.length - 40).append(" 个\n");
        }

        Method[] ms = c.getDeclaredMethods();
        b.append("\n方法 ").append(ms.length).append('\n');
        for (int i = 0; i < ms.length && i < 60; i++) {
            b.append("  ").append(tn(ms[i].getReturnType())).append(' ').append(ms[i].getName()).append('(');
            Class<?>[] ps = ms[i].getParameterTypes();
            for (int k = 0; k < ps.length; k++) {
                if (k > 0) {
                    b.append(", ");
                }
                b.append(tn(ps[k]));
            }
            b.append(")\n");
        }
        if (ms.length > 60) {
            b.append("  …还有 ").append(ms.length - 60).append(" 个\n");
        }

        Constructor<?>[] cs = c.getDeclaredConstructors();
        b.append("\n构造 ").append(cs.length).append('\n');
        for (int i = 0; i < cs.length && i < 10; i++) {
            b.append("  (");
            Class<?>[] ps = cs[i].getParameterTypes();
            for (int k = 0; k < ps.length; k++) {
                if (k > 0) {
                    b.append(", ");
                }
                b.append(tn(ps[k]));
            }
            b.append(")\n");
        }
        b.append("\n提示：方法名+签名可以直接写进「钩子」页的规则里。");
        return b.toString();
    }

    public static String methods(String name) {
        Class<?> c = find(name);
        if (c == null) {
            return "";
        }
        ArrayList<String> out = new ArrayList<String>();
        Method[] ms = c.getDeclaredMethods();
        for (int i = 0; i < ms.length && out.size() < 200; i++) {
            StringBuilder b = new StringBuilder();
            b.append(ms[i].getName()).append('(');
            Class<?>[] ps = ms[i].getParameterTypes();
            for (int k = 0; k < ps.length; k++) {
                if (k > 0) {
                    b.append(", ");
                }
                b.append(tn(ps[k]));
            }
            b.append(')');
            out.add(b.toString());
        }
        StringBuilder r = new StringBuilder();
        for (int i = 0; i < out.size(); i++) {
            r.append(out.get(i)).append('\n');
        }
        return r.toString();
    }

    static String tn(Class<?> c) {
        if (c == null) {
            return "?";
        }
        String n = c.getName();
        if (n.startsWith("java.lang.")) {
            return n.substring(10);
        }
        return n;
    }
}
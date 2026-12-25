package com.tyxy.box32;

import android.content.Context;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

public class Bb {

    public static final String CORE = "top.niunaijun.blackbox.BlackBoxCore";

    static Object core() throws Exception {
        Class<?> k = Class.forName(CORE);
        return k.getMethod("get").invoke(null);
    }

    static Method m(Object inst, String name, Class<?>... t) {
        try {
            return inst.getClass().getMethod(name, t);
        } catch (Exception e) {
            return null;
        }
    }

    public static boolean flag(Object o, String n) {
        try {
            Field f = o.getClass().getField(n);
            return f.getBoolean(o);
        } catch (Throwable e) {
            return false;
        }
    }

    public static String text(Object o, String n) {
        try {
            Field f = o.getClass().getField(n);
            Object v = f.get(o);
            return v == null ? "" : String.valueOf(v);
        } catch (Throwable e) {
            return "";
        }
    }

    public static boolean mkUser(int id) {
        if (id <= 0) {
            return true;
        }
        try {
            Object inst = core();
            Method c = m(inst, "createUser", int.class);
            if (c == null) {
                return false;
            }
            c.invoke(inst, id);
            return true;
        } catch (Throwable e) {
            return false;
        }
    }

    public static String install(File apk, int user) {
        try {
            if (user > 0 && !mkUser(user)) {
                return "用户空间没建成";
            }
            Object inst = core();
            Method ip = m(inst, "installPackageAsUser", File.class, int.class);
            if (ip == null) {
                return "安装接口缺失";
            }
            Object r = ip.invoke(inst, apk, user);
            if (flag(r, "success")) {
                return "ok";
            }
            return "失败：" + text(r, "msg");
        } catch (Throwable e) {
            Throwable t = e.getCause() != null ? e.getCause() : e;
            return "异常：" + t;
        }
    }

    public static boolean uninstall(String pkg, int user) {
        try {
            Object inst = core();
            Method un = m(inst, "uninstallPackageAsUser", String.class, int.class);
            if (un == null) {
                return false;
            }
            un.invoke(inst, pkg, user);
            return true;
        } catch (Throwable e) {
            return false;
        }
    }

    public static boolean installed(String pkg, int user) {
        try {
            Object inst = core();
            Method is = m(inst, "isInstalled", String.class, int.class);
            if (is == null) {
                return false;
            }
            return Boolean.TRUE.equals(is.invoke(inst, pkg, user));
        } catch (Throwable e) {
            return false;
        }
    }

    public static boolean launch(String pkg, int user) {
        try {
            if (user > 0) {
                mkUser(user);
            }
            Object inst = core();
            Method l = m(inst, "launchApk", String.class, int.class);
            if (l == null) {
                return false;
            }
            return Boolean.TRUE.equals(l.invoke(inst, pkg, user));
        } catch (Throwable e) {
            return false;
        }
    }

    public static boolean xp(boolean on) {
        try {
            Object inst = core();
            Method en = m(inst, "setXPEnable", boolean.class);
            if (en == null) {
                return false;
            }
            en.invoke(inst, Boolean.valueOf(on));
            return true;
        } catch (Throwable e) {
            return false;
        }
    }

    public static boolean moduleEnabled(String pkg) {
        try {
            Object inst = core();
            Method g = m(inst, "isModuleEnable", String.class);
            if (g == null) {
                return false;
            }
            return Boolean.TRUE.equals(g.invoke(inst, pkg));
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean moduleSet(String pkg, boolean on) {
        try {
            Object inst = core();
            Method g = m(inst, "setModuleEnable", String.class, boolean.class);
            if (g == null) {
                return false;
            }
            g.invoke(inst, pkg, Boolean.valueOf(on));
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static String module(File apk, String pkg) {
        try {
            Object inst = core();
            Method en = m(inst, "setXPEnable", boolean.class);
            if (en != null) {
                en.invoke(inst, Boolean.TRUE);
            }
            Method im = m(inst, "installXPModule", File.class);
            if (im == null) {
                return "XP 接口缺失";
            }
            Object r = im.invoke(inst, apk);
            if (!flag(r, "success")) {
                return "装模块失败：" + text(r, "msg");
            }
            Method se = m(inst, "setModuleEnable", String.class, boolean.class);
            if (se != null) {
                se.invoke(inst, pkg, Boolean.TRUE);
            }
            return "ok";
        } catch (Throwable e) {
            Throwable t = e.getCause() != null ? e.getCause() : e;
            return "异常：" + t;
        }
    }

    public static java.util.ArrayList<String[]> installedApps(int user) {
        java.util.ArrayList<String[]> out = new java.util.ArrayList<String[]>();
        Object inst = null;
        try {
            inst = core();
        } catch (Throwable t) {
            return out;
        }
        try {
            Method g = null;
            try {
                g = inst.getClass().getMethod("getInstalledPackages", int.class, int.class);
            } catch (Throwable t) {
            }
            Object l = null;
            if (g != null) {
                l = g.invoke(inst, Integer.valueOf(0), Integer.valueOf(user));
            }
            if (l == null) {
                Method g2 = m(inst, "getInstalledPackages", int.class);
                if (g2 != null) {
                    l = g2.invoke(inst, Integer.valueOf(user));
                }
            }
            collect(l, out);
        } catch (Throwable t) {
        }
        if (out.isEmpty()) {
            try {
                Method g = null;
                try {
                    g = inst.getClass().getMethod("getInstalledApplications", int.class, int.class);
                } catch (Throwable t) {
                }
                Object l = null;
                if (g != null) {
                    l = g.invoke(inst, Integer.valueOf(0), Integer.valueOf(user));
                }
                if (l == null) {
                    Method g2 = m(inst, "getInstalledApplications", int.class);
                    if (g2 != null) {
                        l = g2.invoke(inst, Integer.valueOf(user));
                    }
                }
                collect(l, out);
            } catch (Throwable t) {
            }
        }
        return out;
    }

    static void collect(Object l, java.util.ArrayList<String[]> out) {
        if (!(l instanceof List)) {
            return;
        }
        List<?> li = (List<?>) l;
        for (int i = 0; i < li.size(); i++) {
            Object o = li.get(i);
            String pkg = text(o, "packageName");
            if (pkg == null || pkg.length() == 0) {
                pkg = text(o, "package");
            }
            if (pkg == null || pkg.length() == 0) {
                continue;
            }
            boolean dup = false;
            for (int j = 0; j < out.size(); j++) {
                if (out.get(j)[0].equals(pkg)) {
                    dup = true;
                    break;
                }
            }
            if (dup) {
                continue;
            }
            String label = text(o, "label");
            if (label == null || label.length() == 0) {
                label = text(o, "name");
            }
            out.add(new String[]{pkg, label == null ? "" : label});
        }
    }

    public static boolean stop(String pkg) {
        try {
            Object inst = core();
            Method st = m(inst, "stopPackage", String.class, int.class);
            if (st == null) {
                st = m(inst, "stopPackage", String.class);
            }
            if (st == null) {
                return false;
            }
            Object r = st.getParameterTypes().length == 1 ? st.invoke(inst, pkg) : st.invoke(inst, pkg, 0);
            return r == null || Boolean.TRUE.equals(r) || "true".equals(String.valueOf(r));
        } catch (Throwable e) {
            return false;
        }
    }

    static Object conv(Object v, Class<?> t) {
        if (v == null) {
            return null;
        }
        if (t.isInstance(v)) {
            return v;
        }
        if (t == int.class || t == Integer.class) {
            return v instanceof Number ? Integer.valueOf(((Number) v).intValue()) : null;
        }
        if (t == long.class || t == Long.class) {
            return v instanceof Number ? Long.valueOf(((Number) v).longValue()) : null;
        }
        if (t == boolean.class || t == Boolean.class) {
            return v instanceof Boolean ? v : null;
        }
        if (t == String.class) {
            return String.valueOf(v);
        }
        if (t == CharSequence.class || t == Object.class) {
            return v;
        }
        return null;
    }

    public static Object ask(Object inst, String name, Object[] args, boolean[] hit) {
        if (inst == null || name == null) {
            return null;
        }
        int n = args == null ? 0 : args.length;
        Method[] ms = inst.getClass().getMethods();
        for (int i = 0; i < ms.length; i++) {
            Method md = ms[i];
            if (!name.equals(md.getName())) {
                continue;
            }
            Class<?>[] pt = md.getParameterTypes();
            if (pt.length != n) {
                continue;
            }
            Object[] av = new Object[n];
            boolean ok = true;
            for (int j = 0; j < n; j++) {
                av[j] = conv(args[j], pt[j]);
                if (av[j] == null && args[j] != null) {
                    ok = false;
                    break;
                }
            }
            if (!ok) {
                continue;
            }
            try {
                md.setAccessible(true);
                Object r = md.invoke(inst, av);
                if (hit != null) {
                    hit[0] = true;
                }
                return r;
            } catch (Throwable t) {
            }
        }
        return null;
    }

    public static boolean fire(Object inst, String name, Object... args) {
        boolean[] hit = new boolean[1];
        ask(inst, name, args, hit);
        return hit[0];
    }

    public static boolean killAll() {
        try {
            Object inst = core();
            boolean a = fire(inst, "killAll");
            boolean b = fire(inst, "killAllByUserId", Integer.valueOf(0), Boolean.FALSE);
            boolean c = fire(inst, "killAllByUserId", Integer.valueOf(0));
            return a || b || c;
        } catch (Throwable t) {
            return false;
        }
    }

    public static java.util.ArrayList<Integer> users() {
        java.util.ArrayList<Integer> out = new java.util.ArrayList<Integer>();
        try {
            Object inst = core();
            Method g = m(inst, "getUsers");
            if (g != null) {
                Object o = g.invoke(inst);
                if (o instanceof List) {
                    List<?> li = (List<?>) o;
                    for (int i = 0; i < li.size(); i++) {
                        Object u = li.get(i);
                        int id = 0;
                        try {
                            Field f = u.getClass().getField("id");
                            Object v = f.get(u);
                            id = v instanceof Number ? ((Number) v).intValue() : 0;
                        } catch (Throwable t) {
                        }
                        out.add(Integer.valueOf(id));
                    }
                }
            }
        } catch (Throwable t) {
        }
        if (out.isEmpty()) {
            out.add(Integer.valueOf(0));
        }
        return out;
    }

    public static boolean installedInAnyUser(String pkg) {
        if (installed(pkg, 0)) {
            return true;
        }
        java.util.ArrayList<Integer> us = users();
        for (int i = 0; i < us.size(); i++) {
            int u = us.get(i).intValue();
            if (u > 0 && installed(pkg, u)) {
                return true;
            }
        }
        return false;
    }

    public static int appVC(String pkg) {
        try {
            Object inst = core();
            Method g = m(inst, "getPackageManager");
            if (g == null) {
                return -1;
            }
            Object pm = g.invoke(inst);
            if (pm == null) {
                return -1;
            }
            Method gi = m(pm, "getPackageInfo", String.class, int.class);
            if (gi == null) {
                return -1;
            }
            Object pi = gi.invoke(pm, pkg, Integer.valueOf(0));
            if (pi == null) {
                return -1;
            }
            Object v;
            try {
                Field f = pi.getClass().getField("versionCode");
                v = f.get(pi);
            } catch (Throwable t) {
                v = null;
            }
            return v instanceof Number ? ((Number) v).intValue() : -1;
        } catch (Throwable t) {
            return -1;
        }
    }

    public static int moduleVC(String pkg) {
        try {
            Object o = ask(core(), "getInstalledXPModules", new Object[0], null);
            if (o instanceof java.util.List) {
                java.util.List<?> l = (java.util.List<?>) o;
                for (int i = 0; i < l.size(); i++) {
                    Object e = l.get(i);
                    if (e == null) {
                        continue;
                    }
                    String p = text(e, "packageName");
                    if (p.length() == 0) {
                        p = text(e, "name");
                    }
                    if (pkg.equals(p)) {
                        return 0;
                    }
                }
            }
        } catch (Throwable t) {
        }
        if (installedInAnyUser(pkg)) {
            int v = appVC(pkg);
            return v > 0 ? v : 0;
        }
        return -1;
    }

    public static android.graphics.drawable.Drawable iconOf(Context c, String pkg) {
        try {
            Object inst = core();
            Object pm = m(inst, "getPackageManager").invoke(inst);
            Object d = pm.getClass().getMethod("getApplicationIcon", String.class).invoke(pm, pkg);
            if (d instanceof android.graphics.drawable.Drawable) {
                return (android.graphics.drawable.Drawable) d;
            }
        } catch (Throwable t) {
        }
        try {
            return c.getPackageManager().getApplicationIcon(pkg);
        } catch (Throwable t) {
        }
        return null;
    }
}

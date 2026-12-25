package com.tyxy.box;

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

    public static void init(android.content.Context c) {
        try {
            Class<?> k = Class.forName(CORE);
            Object inst = k.getMethod("get").invoke(null);
            k.getMethod("doCreate").invoke(inst);
        } catch (Throwable t) {
        }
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

    public static android.content.pm.PackageManager guestPm() {
        try {
            Object inst = core();
            Method g = m(inst, "getPackageManager");
            if (g == null) {
                return null;
            }
            Object o = g.invoke(inst);
            if (o instanceof android.content.pm.PackageManager) {
                return (android.content.pm.PackageManager) o;
            }
        } catch (Throwable e) {
        }
        return null;
    }

    public static int userCount() {
        try {
            Object inst = core();
            Method g = m(inst, "getUsers");
            if (g == null) {
                return 1;
            }
            Object o = g.invoke(inst);
            if (o instanceof List) {
                int n = ((List<?>) o).size();
                return n < 1 ? 1 : n;
            }
        } catch (Throwable e) {
        }
        return 1;
    }

    static String labelOf(Object o) {
        try {
            Field f = o.getClass().getField("applicationInfo");
            Object ai = f.get(o);
            if (ai instanceof android.content.pm.ApplicationInfo) {
                android.content.pm.ApplicationInfo a = (android.content.pm.ApplicationInfo) ai;
                android.content.pm.PackageManager pm = guestPm();
                if (pm != null) {
                    try {
                        CharSequence cs = pm.getApplicationLabel(a);
                        if (cs != null && cs.length() > 0) {
                            return String.valueOf(cs);
                        }
                    } catch (Throwable t) {
                    }
                    try {
                        CharSequence cs = a.loadLabel(pm);
                        if (cs != null && cs.length() > 0 && !"null".equals(String.valueOf(cs))) {
                            return String.valueOf(cs);
                        }
                    } catch (Throwable t) {
                    }
                }
            }
        } catch (Throwable t) {
        }
        return "";
    }

    public static java.util.ArrayList<String[]> installedApps(int user) {
        java.util.ArrayList<String[]> out = new java.util.ArrayList<String[]>();
        java.util.LinkedHashSet<String> seen = new java.util.LinkedHashSet<String>();
        try {
            Object inst = core();
            Method g = m(inst, "getInstalledPackages", int.class, int.class);
            if (g != null) {
                Object l = g.invoke(inst, Integer.valueOf(0), Integer.valueOf(user));
                if (l instanceof List) {
                    List<?> li = (List<?>) l;
                    for (int i = 0; i < li.size(); i++) {
                        Object o = li.get(i);
                        String pkg = text(o, "packageName");
                        if (pkg == null || pkg.length() == 0 || !seen.add(pkg)) {
                            continue;
                        }
                        out.add(new String[]{pkg, labelOf(o)});
                    }
                }
            }
            if (out.isEmpty()) {
                Method g2 = m(inst, "getInstalledApplications", int.class, int.class);
                if (g2 != null) {
                    Object l2 = g2.invoke(inst, Integer.valueOf(0), Integer.valueOf(user));
                    if (l2 instanceof List) {
                        List<?> li2 = (List<?>) l2;
                        for (int i = 0; i < li2.size(); i++) {
                            Object o = li2.get(i);
                            String pkg = text(o, "packageName");
                            if (pkg == null || pkg.length() == 0 || !seen.add(pkg)) {
                                continue;
                            }
                            out.add(new String[]{pkg, ""});
                        }
                    }
                }
            }
        } catch (Throwable e) {
        }
        return out;
    }

    public static boolean clear(String pkg, int user) {
        try {
            Object inst = core();
            Method m1 = m(inst, "clearPackage", String.class, int.class);
            if (m1 == null) {
                return false;
            }
            m1.invoke(inst, pkg, Integer.valueOf(user));
            return true;
        } catch (Throwable e) {
            return false;
        }
    }

    public static boolean stop(String pkg, int user) {
        try {
            Object inst = core();
            Method m1 = m(inst, "stopPackage", String.class, int.class);
            if (m1 == null) {
                return false;
            }
            m1.invoke(inst, pkg, Integer.valueOf(user));
            return true;
        } catch (Throwable e) {
            return false;
        }
    }

    public static boolean delUser(int id) {
        if (id <= 0) {
            return false;
        }
        try {
            Object inst = core();
            Method m1 = m(inst, "deleteUser", int.class);
            if (m1 == null) {
                return false;
            }
            m1.invoke(inst, Integer.valueOf(id));
            return true;
        } catch (Throwable e) {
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
                        out.add(Integer.valueOf((int) numOf(u)));
                    }
                }
            }
        } catch (Throwable e) {
        }
        if (out.isEmpty()) {
            out.add(Integer.valueOf(0));
        }
        return out;
    }

    static long numOf(Object o) {
        try {
            java.lang.reflect.Field f = o.getClass().getField("id");
            Object v = f.get(o);
            if (v instanceof Integer) {
                return ((Integer) v).intValue();
            }
            if (v instanceof Number) {
                return ((Number) v).longValue();
            }
        } catch (Throwable e) {
        }
        try {
            String s = String.valueOf(o);
            int i = s.indexOf("id=");
            if (i >= 0) {
                int j = s.indexOf(',', i);
                String part = j > i ? s.substring(i + 3, j) : s.substring(i + 3);
                return Long.parseLong(part.replaceAll("[^0-9]", ""));
            }
        } catch (Throwable e) {
        }
        return 0;
    }

    public static java.util.ArrayList<String[]> modules() {
        java.util.ArrayList<String[]> out = new java.util.ArrayList<String[]>();
        try {
            Object inst = core();
            Method g = m(inst, "getInstalledXPModules");
            if (g == null) {
                return out;
            }
            Object l = g.invoke(inst);
            if (!(l instanceof List)) {
                return out;
            }
            List<?> li = (List<?>) l;
            for (int i = 0; i < li.size(); i++) {
                Object o = li.get(i);
                String pkg = text(o, "packageName");
                if (pkg == null || pkg.length() == 0) {
                    continue;
                }
                boolean en = flag(o, "enable");
                out.add(new String[]{pkg, text(o, "name"), text(o, "desc"), text(o, "main"), en ? "1" : "0"});
            }
        } catch (Throwable t) {
        }
        return out;
    }

    public static boolean isXp(File f) {
        try {
            Object inst = core();
            Method g = m(inst, "isXposedModule", File.class);
            if (g == null) {
                return false;
            }
            return Boolean.TRUE.equals(g.invoke(inst, f));
        } catch (Throwable t) {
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

    public static boolean xpOn() {
        try {
            Object inst = core();
            Method g = m(inst, "isXPEnable");
            if (g == null) {
                return false;
            }
            return Boolean.TRUE.equals(g.invoke(inst));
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

    public static boolean moduleOn(String pkg) {
        try {
            Object inst = core();
            Method m1 = m(inst, "setModuleEnable", String.class, boolean.class);
            if (m1 == null) {
                return false;
            }
            m1.invoke(inst, pkg, Boolean.TRUE);
            return true;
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
            boolean b = fire(inst, "killAllByUserId", Integer.valueOf(0));
            boolean c = fire(inst, "killAllByUserId", Integer.valueOf(0), Boolean.FALSE);
            boolean d = fire(inst, "killAllProcess");
            return a || b || c || d;
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean killPkg(String pkg) {
        try {
            Object inst = core();
            if (fire(inst, "killPackage", pkg, Integer.valueOf(0))) {
                return true;
            }
            if (fire(inst, "killPackage", pkg)) {
                return true;
            }
            return fire(inst, "killPackageAsUser", pkg, Integer.valueOf(0));
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean unmodule(String pkg) {
        try {
            return fire(core(), "uninstallXPModule", pkg);
        } catch (Throwable t) {
            return false;
        }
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
            boolean[] hit = new boolean[1];
            Object o = ask(core(), "getInstalledXPModules", new Object[0], hit);
            if (o instanceof List) {
                List<?> l = (List<?>) o;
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

    public static int count(int user) {
        return installedApps(user).size();
    }

    public static String apkPath(String pkg) {
        try {
            Object inst = core();
            Method g = m(inst, "getPackageManager");
            if (g == null) {
                return "";
            }
            Object pm = g.invoke(inst);
            if (pm == null) {
                return "";
            }
            Method ai = null;
            try {
                ai = pm.getClass().getMethod("getApplicationInfo", String.class, int.class);
            } catch (Throwable t) {
                ai = null;
            }
            Object info = null;
            if (ai != null) {
                try {
                    info = ai.invoke(pm, pkg, Integer.valueOf(0));
                } catch (Throwable t) {
                    info = null;
                }
            }
            if (info == null) {
                try {
                    Method ai2 = pm.getClass().getMethod("getApplicationInfo", String.class, int.class);
                    info = ai2.invoke(pm, pkg, Integer.valueOf(128));
                } catch (Throwable t) {
                    info = null;
                }
            }
            if (info == null) {
                return "";
            }
            return text(info, "sourceDir");
        } catch (Throwable t) {
            return "";
        }
    }

    public static boolean gmsSupport() {
        try {
            Object inst = core();
            Method g = m(inst, "isSupportGms");
            return g != null && Boolean.TRUE.equals(g.invoke(inst));
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean gmsHas(int user) {
        try {
            Object inst = core();
            Method g = m(inst, "isInstallGms", int.class);
            return g != null && Boolean.TRUE.equals(g.invoke(inst, Integer.valueOf(user)));
        } catch (Throwable t) {
            return false;
        }
    }

    public static String gmsInstall(int user) {
        try {
            Object inst = core();
            Method g = m(inst, "installGms", int.class);
            if (g == null) {
                return "这个内核不支持 GMS 安装";
            }
            g.invoke(inst, Integer.valueOf(user));
            return "ok";
        } catch (Throwable e) {
            Throwable t = e.getCause() != null ? e.getCause() : e;
            return "失败：" + t;
        }
    }

    public static String gmsRemove(int user) {
        try {
            Object inst = core();
            Method g = m(inst, "uninstallGms", int.class);
            if (g == null) {
                return "这个内核不支持 GMS 卸载";
            }
            g.invoke(inst, Integer.valueOf(user));
            return "ok";
        } catch (Throwable e) {
            Throwable t = e.getCause() != null ? e.getCause() : e;
            return "失败：" + t;
        }
    }

    public static boolean realHideRoot() {
        try {
            Object inst = core();
            Method g = m(inst, "isHideRoot");
            return g != null && Boolean.TRUE.equals(g.invoke(inst));
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean realHideXposed() {
        try {
            Object inst = core();
            Method g = m(inst, "isHideXposed");
            return g != null && Boolean.TRUE.equals(g.invoke(inst));
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean cfgGet(String prop) {
        Object l = loader();
        if (l == null) {
            return false;
        }
        String cap = "M" + prop;
        try {
            Method g = l.getClass().getMethod("get" + cap);
            return Boolean.TRUE.equals(g.invoke(l));
        } catch (Throwable t) {
        }
        try {
            Method g = l.getClass().getMethod("access$get" + cap + "$p", l.getClass());
            Object r = g.invoke(null, l);
            return Boolean.TRUE.equals(r);
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean cfgSet(String prop, boolean on) {
        Object l = loader();
        if (l == null) {
            return false;
        }
        String cap = "M" + prop;
        try {
            Method st = l.getClass().getMethod("set" + cap, boolean.class);
            st.invoke(l, Boolean.valueOf(on));
            if (cfgGet(prop) == on) {
                return true;
            }
        } catch (Throwable t) {
        }
        try {
            Method st = l.getClass().getMethod("access$set" + cap + "$p", l.getClass(), boolean.class);
            st.invoke(null, l, Boolean.valueOf(on));
            if (cfgGet(prop) == on) {
                return true;
            }
        } catch (Throwable t) {
        }
        return false;
    }

    public static Object loader() {
        try {
            Class<?> k = Class.forName("top.niunaijun.blackboxa.app.AppManager");
            return k.getMethod("getMBlackBoxLoader").invoke(null);
        } catch (Throwable t) {
            return null;
        }
    }
}

package com.tyxy.ga;

import java.lang.reflect.Member;
import java.util.HashSet;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

public class Hook2 {

    static final StringBuilder LOG = new StringBuilder();
    static volatile int hits;
    static volatile int ok;
    static volatile int bad;
    static final HashSet<String> DONE = new HashSet<String>();

    public static int hits() {
        return hits;
    }

    public static String log() {
        synchronized (LOG) {
            return LOG.toString();
        }
    }

    public static void clear() {
        synchronized (LOG) {
            LOG.setLength(0);
        }
        hits = 0;
    }

    static void logln(String s) {
        synchronized (LOG) {
            if (LOG.length() > 6000) {
                LOG.delete(0, 3000);
            }
            LOG.append(s).append('\n');
        }
    }

    public static void apply(String text) {
        ok = 0;
        bad = 0;
        if (text == null || text.trim().length() == 0) {
            return;
        }
        String[] ls = text.split("\n");
        for (int i = 0; i < ls.length; i++) {
            String s = ls[i].trim();
            if (s.length() == 0 || s.startsWith("#") || s.startsWith("//")) {
                continue;
            }
            String[] p = s.split("#");
            if (p.length < 2) {
                bad++;
                continue;
            }
            try {
                String key = s;
                synchronized (DONE) {
                    if (DONE.contains(key)) {
                        logln("已在挂 " + s);
                        continue;
                    }
                }
                Class<?> c = Class.forName(p[0].trim(), false, HookKit.cl);
                String mode = p.length > 2 ? p[2].trim() : "log";
                int n = hook(c, p[1].trim(), mode);
                boolean ch = !"log".equals(mode) && !"trace".equals(mode);
                Matrix.add("自定义", simple(p[0].trim()) + "#" + p[1].trim(), ch, n > 0, n > 0 ? null : "没这个方法");
                if (n > 0) {
                    synchronized (DONE) {
                        DONE.add(key);
                    }
                    ok++;
                } else {
                    bad++;
                    logln("没这个方法 " + s);
                }
            } catch (Throwable t) {
                bad++;
                logln("失败 " + s + " " + t);
            }
        }
        logln("钩子 成功 " + ok + " 失败 " + bad);
        Panel.log("钩子载入 成功 " + ok + " 失败 " + bad);
    }

    static String simple(String cn) {
        int k = cn.lastIndexOf('.');
        return k < 0 ? cn : cn.substring(k + 1);
    }

    static int hook(Class<?> c, String m, final String mode) {
        java.util.Set<XC_MethodHook.Unhook> set = XposedBridge.hookAllMethods(c, m, new XC_MethodHook() {
            protected void beforeHookedMethod(MethodHookParam p) {
                hits++;
                String tag = tag(p);
                try {
                    if (mode.startsWith("ret=")) {
                        p.setResult(value(mode.substring(4)));
                        logln("改返回 " + tag + " -> " + mode.substring(4));
                    } else if ("block".equals(mode)) {
                        p.setResult(null);
                        logln("拦截 " + tag);
                    } else {
                        logln("→ " + tag + args(p.args));
                    }
                } catch (Throwable t) {
                }
            }

            protected void afterHookedMethod(MethodHookParam p) {
                if ("trace".equals(mode)) {
                    logln("← " + tag(p) + " = " + p.getResult());
                }
            }
        });
        return set == null ? 0 : set.size();
    }

    static String tag(XC_MethodHook.MethodHookParam p) {
        Member m = p.method;
        if (m == null) {
            return "?";
        }
        String cn = m.getDeclaringClass() == null ? "?" : m.getDeclaringClass().getSimpleName();
        return cn + "." + m.getName();
    }

    static String args(Object[] a) {
        if (a == null || a.length == 0) {
            return "()";
        }
        StringBuilder b = new StringBuilder("(");
        for (int i = 0; i < a.length; i++) {
            if (i > 0) {
                b.append(", ");
            }
            b.append(a[i]);
        }
        return b.append(')').toString();
    }

    static Object value(String v) {
        if ("true".equals(v)) {
            return Boolean.TRUE;
        }
        if ("false".equals(v)) {
            return Boolean.FALSE;
        }
        if ("null".equals(v)) {
            return null;
        }
        try {
            return Integer.valueOf(v);
        } catch (Throwable t) {
        }
        try {
            return Long.valueOf(v);
        } catch (Throwable t) {
        }
        return v;
    }
}
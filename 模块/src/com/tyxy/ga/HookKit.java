package com.tyxy.ga;

import java.lang.reflect.Member;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

public class HookKit {

    public static ClassLoader cl;
    static int ok;
    static int bad;
    static final java.util.ArrayList<String> badTags = new java.util.ArrayList<String>();

    public static int ok() {
        return ok;
    }

    public static int bad() {
        return bad;
    }

    public static void load(String text) {
        ok = 0;
        bad = 0;
        badTags.clear();
        if (text == null) {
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
                mark(s);
                continue;
            }
            String cn = p[0].trim();
            String mn = p[1].trim();
            String mode = p.length > 2 ? p[2].trim() : "log";
            try {
                Class<?> c = Class.forName(cn, false, cl);
                hook(c, mn, mode);
                ok++;
            } catch (Throwable t) {
                bad++;
                mark(cn + "#" + mn);
                Runner.log("钩子失败 " + cn + "#" + mn + " " + t);
            }
        }
        Runner.log("钩子载入 成功 " + ok + " 失败 " + bad);
    }

    static void mark(String tag) {
        try {
            if (tag == null || tag.length() == 0) {
                return;
            }
            if (badTags.size() < 24) {
                badTags.add(tag);
            }
        } catch (Throwable t) {
        }
    }

    public static String badTop() {
        try {
            if (badTags.isEmpty()) {
                return "";
            }
            java.util.LinkedHashMap<String, Integer> c = new java.util.LinkedHashMap<String, Integer>();
            for (int i = 0; i < badTags.size(); i++) {
                String k = badTags.get(i);
                Integer n = c.get(k);
                c.put(k, Integer.valueOf(n == null ? 1 : n.intValue() + 1));
            }
            StringBuilder sb = new StringBuilder();
            int shown = 0;
            for (java.util.Iterator<String> it = c.keySet().iterator(); it.hasNext() && shown < 3; ) {
                String k = it.next();
                if (shown > 0) {
                    sb.append(" · ");
                }
                sb.append(k);
                int n = c.get(k).intValue();
                if (n > 1) {
                    sb.append('×').append(n);
                }
                shown++;
            }
            return sb.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    static void hook(Class<?> c, String m, final String mode) {
        XposedBridge.hookAllMethods(c, m, new XC_MethodHook() {
            protected void beforeHookedMethod(MethodHookParam param) {
                try {
                    if (mode.startsWith("ret=")) {
                        param.setResult(value(mode.substring(4)));
                    } else if ("block".equals(mode)) {
                        param.setResult(null);
                    } else {
                        Runner.log("→ " + tag(param) + " " + dump(param.args));
                    }
                } catch (Throwable t) {
                }
            }

            protected void afterHookedMethod(MethodHookParam param) {
                if ("trace".equals(mode)) {
                    Runner.log("← " + tag(param) + " = " + param.getResult());
                }
            }
        });
    }

    static String tag(XC_MethodHook.MethodHookParam p) {
        Member m = p.method;
        if (m == null) {
            return "?";
        }
        String cn = m.getDeclaringClass() == null ? "?" : m.getDeclaringClass().getSimpleName();
        return cn + "." + m.getName();
    }

    static String dump(Object[] a) {
        if (a == null || a.length == 0) {
            return "()";
        }
        StringBuilder sb = new StringBuilder("(");
        for (int i = 0; i < a.length; i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(a[i]);
        }
        return sb.append(')').toString();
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
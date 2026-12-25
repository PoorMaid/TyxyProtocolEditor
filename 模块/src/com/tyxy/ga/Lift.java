package com.tyxy.ga;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

public class Lift {

    static final String INS = "(window.__tyxyLifts=window.__tyxyLifts||[]).push(function(s){try{return eval(s)}catch(e){return null}});";
    static final String OPEN = "(function(){";
    static final Map<Object, byte[]> CACHE = new IdentityHashMap<Object, byte[]>();
    static volatile boolean on;
    static int hits;

    public static void init(ClassLoader cl) {
        if (on) {
            return;
        }
        on = true;
        Class<?> c;
        try {
            c = Class.forName("android.webkit.WebResourceResponse", true, cl);
        } catch (Throwable t) {
            log("class " + t);
            return;
        }
        try {
            XposedBridge.hookAllConstructors(c, new XC_MethodHook() {
                protected void beforeHookedMethod(MethodHookParam p) {
                    try {
                        ctor(p);
                    } catch (Throwable t) {
                    }
                }
            });
        } catch (Throwable t) {
            log("ctor " + t);
        }
        try {
            XposedHelpers.findAndHookMethod(c, "getData", new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam p) {
                    try {
                        stream(p);
                    } catch (Throwable t) {
                    }
                }
            });
        } catch (Throwable t) {
            log("getData " + t);
        }
    }

    static void ctor(XC_MethodHook.MethodHookParam p) {
        Object[] args = p.args;
        if (args == null) {
            return;
        }
        int si = -1;
        int ii = -1;
        for (int i = 0; i < args.length; i++) {
            if (args[i] instanceof InputStream) {
                ii = i;
            } else if (args[i] instanceof String) {
                String s = (String) args[i];
                if (s.toLowerCase().indexOf("html") >= 0) {
                    si = i;
                }
            }
        }
        if (si < 0 || ii < 0) {
            return;
        }
        byte[] raw;
        try {
            raw = read((InputStream) args[ii]);
        } catch (Throwable t) {
            return;
        }
        String text;
        String out;
        try {
            text = new String(raw, "UTF-8");
            out = patch(text);
        } catch (Throwable t) {
            args[ii] = new ByteArrayInputStream(raw);
            return;
        }
        if (out == null) {
            args[ii] = new ByteArrayInputStream(raw);
            return;
        }
        try {
            args[ii] = new ByteArrayInputStream(out.getBytes("UTF-8"));
        } catch (Throwable t) {
            args[ii] = new ByteArrayInputStream(raw);
            return;
        }
        hits++;
        log("构造注入 " + text.length() + " → " + out.length());
    }

    static void stream(XC_MethodHook.MethodHookParam p) {
        Object self = p.thisObject;
        Object r = p.getResult();
        if (self == null || !(r instanceof InputStream)) {
            return;
        }
        Object mime;
        try {
            mime = XposedHelpers.callMethod(self, "getMimeType");
        } catch (Throwable t) {
            return;
        }
        if (!(mime instanceof String) || ((String) mime).toLowerCase().indexOf("html") < 0) {
            return;
        }
        byte[] body = CACHE.get(self);
        if (body == null) {
            try {
                body = read((InputStream) r);
            } catch (Throwable t) {
                return;
            }
            try {
                String text = new String(body, "UTF-8");
                String out = patch(text);
                if (out != null) {
                    body = out.getBytes("UTF-8");
                    hits++;
                    log("注入 " + text.length() + " → " + body.length);
                }
            } catch (Throwable t) {
            }
            if (CACHE.size() > 48) {
                CACHE.clear();
            }
            CACHE.put(self, body);
        }
        p.setResult(new ByteArrayInputStream(body));
    }

    static byte[] read(InputStream in) throws Exception {
        ByteArrayOutputStream bo = new ByteArrayOutputStream(1 << 16);
        byte[] b = new byte[16384];
        int n;
        while ((n = in.read(b)) > 0) {
            bo.write(b, 0, n);
        }
        try {
            in.close();
        } catch (Throwable t) {
        }
        return bo.toByteArray();
    }

    static int skip(String s, int i) {
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == ' ' || c == '\t' || c == '\r' || c == '\n' || c == '\f') {
                i++;
            } else {
                break;
            }
        }
        return i;
    }

    static String patch(String s) {
        if (s == null || s.indexOf(OPEN) < 0 || s.indexOf("__tyxyLifts") >= 0) {
            return null;
        }
        StringBuilder sb = new StringBuilder(s.length() + 8192);
        int i = 0;
        int c = 0;
        while (c < 64) {
            int k = s.indexOf(OPEN, i);
            if (k < 0) {
                break;
            }
            int end = k + OPEN.length();
            sb.append(s, i, end);
            int d = skip(s, end);
            int q = -1;
            if (s.startsWith("\"use strict\"", d)) {
                q = d + 12;
            } else if (s.startsWith("'use strict'", d)) {
                q = d + 12;
            }
            if (q > 0) {
                q = skip(s, q);
                if (q < s.length() && s.charAt(q) == ';') {
                    q++;
                }
                sb.append(s, end, q);
                i = q;
            } else {
                i = end;
            }
            sb.append(INS);
            c++;
        }
        if (c == 0) {
            return null;
        }
        sb.append(s, i, s.length());
        return named(sb.toString());
    }

    static String named(String html) {
        if (html.indexOf("__tyxyNames") >= 0) {
            return html;
        }
        LinkedHashSet<String> set = new LinkedHashSet<String>();
        Matcher m = Pattern.compile("\\b(?:var|let|const)\\s+([A-Za-z_$][A-Za-z0-9_$]*)\\s*=\\s*\\{").matcher(html);
        while (m.find() && set.size() < 90) {
            set.add(m.group(1));
        }
        if (set.isEmpty()) {
            return html;
        }
        StringBuilder js = new StringBuilder("<script>window.__tyxyNames=[");
        int i = 0;
        for (String n : set) {
            if (i++ > 0) {
                js.append(',');
            }
            js.append('"').append(n).append('"');
        }
        js.append("];</script>");
        String tag = js.toString();
        int at = -1;
        int h = html.indexOf("<head");
        if (h >= 0) {
            at = html.indexOf('>', h) + 1;
        } else {
            int b = html.indexOf("<body");
            if (b >= 0) {
                at = html.indexOf('>', b) + 1;
            }
        }
        if (at <= 0 || at > html.length()) {
            return html;
        }
        return html.substring(0, at) + tag + html.substring(at);
    }

    static void log(String s) {
        try {
            XposedBridge.log("GA lift " + s);
        } catch (Throwable t) {
        }
    }
}
package com.tyxy.ga;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;

import java.lang.ref.WeakReference;
import java.util.ArrayList;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

public class WebKit {

    public interface Val {
        void onValue(String s);
    }

    public static class Inst {
        public WeakReference<Object> ref;
        public String kind;
        public long born;
        public String lastUrl;
        public long at;
        public int fails;
        public int ok;
        public long seen;
        public long probeAt;
    }

    public static final ArrayList<Inst> INST = new ArrayList<Inst>();
    public static final int MAX_INST = 24;
    static final Handler H = new Handler(Looper.getMainLooper());
    static volatile boolean installed;
    static volatile boolean started;
    static volatile boolean auto = true;
    static volatile long lastTick;

    public static void install() {
        if (installed) {
            return;
        }
        installed = true;
        try {
            XposedBridge.hookAllConstructors(android.webkit.WebView.class, new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam p) {
                    reg(p.thisObject, "sys");
                }
            });
        } catch (Throwable t) {
        }
        try {
            XposedBridge.hookAllMethods(android.webkit.WebView.class, "loadUrl", new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam p) {
                    if (p.args.length == 0) {
                        return;
                    }
                    Object u = p.args[0];
                    if (!(u instanceof String)) {
                        return;
                    }
                    Inst i = reg(p.thisObject, "sys");
                    if (i != null) {
                        i.lastUrl = String.valueOf(u);
                        i.at = 0;
                    }
                }
            });
        } catch (Throwable t) {
        }
        hookExtra(android.webkit.WebView.class, "sys", "reload");
        hookExtra(android.webkit.WebView.class, "sys", "postUrl");
        hookExtra(android.webkit.WebView.class, "sys", "loadDataWithBaseURL");
        hookX5();
        hookXWalk();
        start();
    }

    static void hookExtra(Class<?> c, String kind, String name) {
        try {
            XposedBridge.hookAllMethods(c, name, new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam p) {
                    Inst i = reg(p.thisObject, kind);
                    if (i != null) {
                        i.at = 0;
                    }
                }
            });
        } catch (Throwable t) {
        }
    }

    static void hookX5() {
        try {
            Class<?> c = Class.forName("com.tencent.smtt.sdk.WebView");
            XposedBridge.hookAllConstructors(c, new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam p) {
                    reg(p.thisObject, "x5");
                }
            });
            hookX5Load(c, "loadUrl");
            hookX5Load(c, "reload");
            hookX5Load(c, "loadDataWithBaseURL");
        } catch (Throwable t) {
        }
    }

    static void hookX5Load(Class<?> c, String name) {
        try {
            XposedBridge.hookAllMethods(c, name, new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam p) {
                    Inst i = reg(p.thisObject, "x5");
                    if (i != null) {
                        i.at = 0;
                        if (p.args.length > 0 && p.args[0] instanceof String) {
                            i.lastUrl = String.valueOf(p.args[0]);
                        }
                    }
                }
            });
        } catch (Throwable t) {
        }
    }

    static void hookXWalk() {
        try {
            Class<?> c = Class.forName("org.xwalk.core.XWalkView");
            XposedBridge.hookAllConstructors(c, new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam p) {
                    reg(p.thisObject, "xwalk");
                }
            });
        } catch (Throwable t) {
        }
    }

    public static Inst reg(Object v, String kind) {
        if (v == null) {
            return null;
        }
        synchronized (INST) {
            for (int i = 0; i < INST.size(); i++) {
                Inst o = INST.get(i);
                Object w = o.ref == null ? null : o.ref.get();
                if (w == v) {
                    return o;
                }
            }
            Inst o = new Inst();
            o.ref = new WeakReference<Object>(v);
            o.kind = kind;
            o.born = System.currentTimeMillis();
            INST.add(o);
            while (INST.size() > MAX_INST) {
                INST.remove(0);
            }
            return o;
        }
    }

    public static void start() {
        if (started) {
            return;
        }
        started = true;
        H.postDelayed(new Runnable() {
            public void run() {
                try {
                    tick();
                } catch (Throwable t) {
                }
                H.postDelayed(this, 1000);
            }
        }, 1200);
    }

    static void tick() {
        lastTick = System.currentTimeMillis();
        ArrayList<Inst> live = live();
        if (live.isEmpty()) {
            return;
        }
        if (!Cfg.webInj) {
            return;
        }
        long now = System.currentTimeMillis();
        for (int i = 0; i < live.size(); i++) {
            Inst in = live.get(i);
            String u = url(in);
            if (u == null || u.length() == 0 || u.startsWith("about:") || u.startsWith("data:")) {
                continue;
            }
            long gap = in.fails >= 6 ? 12000 : (in.fails >= 2 ? 4000 : 1200);
            if (now - in.at < gap) {
                continue;
            }
            if (!u.equals(in.lastUrl)) {
                in.lastUrl = u;
                in.ok = 0;
                in.fails = 0;
                in.seen = 0;
                inject(in, true);
                continue;
            }
            if (in.ok > 0) {
                long fresh = in.seen > 0 ? in.seen : in.at;
                if (now - fresh < 3500) {
                    continue;
                }
                if (now - in.probeAt < 1500) {
                    continue;
                }
                in.probeAt = now;
                probe(in);
                continue;
            }
            inject(in, false);
        }
    }

    public static ArrayList<Inst> live() {
        ArrayList<Inst> out = new ArrayList<Inst>();
        synchronized (INST) {
            for (int i = INST.size() - 1; i >= 0; i--) {
                Inst o = INST.get(i);
                Object w = o.ref == null ? null : o.ref.get();
                if (w == null) {
                    INST.remove(i);
                    continue;
                }
                out.add(o);
            }
        }
        return out;
    }

    public static int count() {
        return live().size();
    }

    public static Object view(Inst i) {
        return i == null || i.ref == null ? null : i.ref.get();
    }

    public static String url(Inst i) {
        Object v = view(i);
        if (v == null) {
            return "";
        }
        try {
            Object r = v.getClass().getMethod("getUrl").invoke(v);
            return r == null ? "" : String.valueOf(r);
        } catch (Throwable t) {
        }
        try {
            Object r = v.getClass().getMethod("getLocation").invoke(v);
            return r == null ? "" : String.valueOf(r);
        } catch (Throwable t2) {
        }
        return "";
    }

    public static boolean attached(Inst i) {
        Object v = view(i);
        if (v instanceof View) {
            try {
                return ((View) v).getWindowToken() != null;
            } catch (Throwable t) {
                return false;
            }
        }
        return v != null;
    }

    static volatile Inst bind;

    public static Inst pick(Activity a) {
        Inst bd = bind;
        if (bd != null) {
            Object bv = view(bd);
            if (bv != null) {
                String bu = url(bd);
                if (bu.length() > 0) {
                    return bd;
                }
            } else {
                bind = null;
            }
        }
        ArrayList<Inst> live = live();
        Inst best = null;
        for (int i = 0; i < live.size(); i++) {
            Inst in = live.get(i);
            String u = url(in);
            if (u.length() == 0 || u.startsWith("about:") || u.startsWith("data:")) {
                continue;
            }
            if (in.ok > 0) {
                if (best == null || in.ok > best.ok) {
                    best = in;
                }
            }
        }
        if (best != null) {
            return best;
        }
        for (int i = 0; i < live.size(); i++) {
            Inst in = live.get(i);
            String u = url(in);
            if (u.length() == 0 || u.startsWith("about:") || u.startsWith("data:")) {
                continue;
            }
            if (attached(in)) {
                return in;
            }
        }
        if (best != null) {
            return best;
        }
        if (a != null) {
            ArrayList<Inst> sc = scan(a);
            if (!sc.isEmpty()) {
                return sc.get(0);
            }
        }
        return live.isEmpty() ? null : live.get(0);
    }

    public static ArrayList<Inst> scan(Activity a) {
        ArrayList<Inst> out = new ArrayList<Inst>();
        if (a == null) {
            return out;
        }
        try {
            collect(a.getWindow().getDecorView(), out, 0);
        } catch (Throwable t) {
        }
        return out;
    }

    static void collect(View v, ArrayList<Inst> out, int d) {
        if (v == null || d > 40 || out.size() >= 8) {
            return;
        }
        String cn = "";
        try {
            cn = v.getClass().getName();
        } catch (Throwable t) {
        }
        if (v instanceof android.webkit.WebView) {
            out.add(reg(v, "sys"));
        } else if ("com.tencent.smtt.sdk.WebView".equals(cn)) {
            out.add(reg(v, "x5"));
        } else if (cn.startsWith("org.xwalk.core.XWalkView")) {
            out.add(reg(v, "xwalk"));
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                collect(g.getChildAt(i), out, d + 1);
            }
        }
    }

    public static void eval(Inst i, String js, final Val cb) {
        Object v = view(i);
        if (v == null) {
            if (cb != null) {
                cb.onValue("");
            }
            return;
        }
        String kind = i.kind;
        if ("sys".equals(kind) && v instanceof android.webkit.WebView) {
            try {
                ((android.webkit.WebView) v).evaluateJavascript(js, new android.webkit.ValueCallback<String>() {
                    public void onReceiveValue(String s) {
                        if (cb != null) {
                            cb.onValue(s);
                        }
                    }
                });
                return;
            } catch (Throwable t) {
            }
            try {
                ((android.webkit.WebView) v).loadUrl("javascript:" + oneLine(js));
                if (cb != null) {
                    cb.onValue("");
                }
                return;
            } catch (Throwable t2) {
                if (cb != null) {
                    cb.onValue("");
                }
                return;
            }
        }
        try {
            Class<?> vc = Class.forName("android.webkit.ValueCallback");
            Object proxy = java.lang.reflect.Proxy.newProxyInstance(vc.getClassLoader(), new Class[]{vc},
                    new java.lang.reflect.InvocationHandler() {
                        public Object invoke(Object p, java.lang.reflect.Method m, Object[] a) {
                            if (cb != null && a != null && a.length > 0 && a[0] instanceof String) {
                                cb.onValue((String) a[0]);
                            } else if (cb != null) {
                                cb.onValue("");
                            }
                            return null;
                        }
                    });
            java.lang.reflect.Method m = v.getClass().getMethod("evaluateJavascript", String.class, vc);
            m.invoke(v, js, proxy);
            return;
        } catch (Throwable t) {
        }
        try {
            java.lang.reflect.Method m = v.getClass().getMethod("evaluateJavascript", String.class, String.class);
            m.invoke(v, js, null);
            if (cb != null) {
                cb.onValue("");
            }
            return;
        } catch (Throwable t2) {
        }
        try {
            java.lang.reflect.Method m = v.getClass().getMethod("loadUrl", String.class);
            m.invoke(v, "javascript:" + oneLine(js));
        } catch (Throwable t3) {
        }
        if (cb != null) {
            cb.onValue("");
        }
    }

    static String oneLine(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("\r", " ").replace("\n", " ");
    }

    public static String pkg() {
        Activity a = Panel.act();
        if (a == null) {
            return "";
        }
        try {
            return a.getPackageName();
        } catch (Throwable t) {
            return "";
        }
    }

    public static void inject(Inst i, boolean force) {
        if (i == null) {
            return;
        }
        if (!Cfg.webInj || !Cfg.enabled) {
            return;
        }
        final Inst in = i;
        String js = "try{window.__tyxyJsBall=" + (Cfg.jsBall ? "1" : "0") + ";}catch(e){};" + WebBox.boot(force) + ";try{" + WebCap.JS + "}catch(e){}";
        in.at = System.currentTimeMillis();
        eval(in, js, new Val() {
            public void onValue(String s) {
                verifyLater(in, 260);
            }
        });
    }

    static void probe(final Inst in) {
        eval(in, "(function(){try{return (typeof window.__tyxyBox)+(window.__tyxyBox&&window.__tyxyBox.v?'':'#')}catch(e){return 'err'}})", new Val() {
            public void onValue(String s) {
                String t = s == null ? "" : s.trim().replace("\"", "");
                if ("object".equals(t)) {
                    in.seen = System.currentTimeMillis();
                    return;
                }
                in.ok = 0;
                in.fails = in.fails + 1;
                in.seen = 0;
                in.at = 0;
                inject(in, true);
            }
        });
    }

    static void verifyLater(final Inst in, final int delay) {
        H.postDelayed(new Runnable() {
            public void run() {
                eval(in, "(typeof window.__tyxyBox)", new Val() {
                    public void onValue(String s) {
                        mark(in, s);
                    }
                });
            }
        }, delay);
    }

    static void mark(Inst in, String s) {
        if (in == null) {
            return;
        }
        String t = s == null ? "" : s.trim().replace("\"", "");
        if ("object".equals(t)) {
            in.ok = in.ok + 1;
            in.fails = 0;
            in.at = System.currentTimeMillis();
            in.seen = in.at;
        } else {
            in.fails = in.fails + 1;
            in.at = 0;
        }
    }

    public static boolean ready(Inst i) {
        return i != null && i.ok > 0 && i.fails == 0;
    }

    public static int injectNow(Inst i, long waitMs) {
        if (i == null) {
            return -1;
        }
        inject(i, true);
        long end = System.currentTimeMillis() + waitMs;
        while (System.currentTimeMillis() < end) {
            if (i.ok > 0 && i.fails == 0) {
                return 1;
            }
            try {
                Thread.sleep(60);
            } catch (Throwable t) {
                break;
            }
        }
        return i.ok > 0 ? 1 : 0;
    }

    public static int injectAll(boolean force) {
        ArrayList<Inst> live = live();
        int n = 0;
        for (int i = 0; i < live.size(); i++) {
            Inst in = live.get(i);
            String u = url(in);
            if (u.length() == 0 || u.startsWith("about:")) {
                continue;
            }
            inject(in, force);
            n++;
        }
        return n;
    }

    public static void openBox(final Val cb) {
        Inst i = pick(Panel.act());
        if (i == null) {
            if (cb != null) {
                cb.onValue("");
            }
            return;
        }
        inject(i, true);
        H.postDelayed(new Runnable() {
            public void run() {
                Inst j = pick(Panel.act());
                eval(j, "(function(){try{if(!window.__tyxyBox){return 'no'}window.__tyxyBox.show();return 'ok'}catch(e){return 'err'}})()", cb);
            }
        }, 420);
    }

    public static void diag(final Val cb) {
        Inst i = pick(Panel.act());
        if (i == null) {
            if (cb != null) {
                cb.onValue("");
            }
            return;
        }
        eval(i, "(function(){try{if(!window.__tyxyBox){return ''}return JSON.stringify(window.__tyxyBox.diag())}catch(e){return ''}})()", cb);
    }

    public static String info() {
        Inst i = pick(Panel.act());
        int n = count();
        if (i == null) {
            return "网页实例 " + n + " · 没有可用的网页视图";
        }
        String k = i.kind;
        String kn = "系统 WebView";
        if ("x5".equals(k)) {
            kn = "腾讯 X5";
        } else if ("xwalk".equals(k)) {
            kn = "Crosswalk";
        }
        return "网页实例 " + n + " · 当前 " + kn + " · " + cut(url(i));
    }

    static String cut(String u) {
        if (u == null || u.length() == 0) {
            return "空";
        }
        if (u.length() > 60) {
            return u.substring(0, 60) + "…";
        }
        return u;
    }

    public static void setAuto(boolean b) {
        auto = b;
    }

    public static boolean getAuto() {
        return auto;
    }
}
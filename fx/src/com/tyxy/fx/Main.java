package com.tyxy.fx;

import android.app.Activity;
import android.app.Application;
import android.app.Instrumentation;
import android.os.Environment;
import android.os.Vibrator;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class Main implements IXposedHookLoadPackage {

    static int touch = 1;
    static int fx = 2;
    static int hue = 152;
    static int vib = 0;
    static int press = 1;
    static int ms = 420;
    static int pow = 3;
    static int trail = 1;
    static int size = 100;
    static int glow = 0;
    static int hold = 1;
    static int low = 0;
    static boolean on = false;
    static Touch cur = null;
    static ViewGroup rootView = null;
    static String scope = "";
    static String skip = "";
    static boolean hooked = false;

    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lp) {
        if (lp == null || lp.packageName == null || lp.packageName.equals("android")) {
            return;
        }
        low = detectLow();
        String pn = lp.packageName;
        if (pn.equals("com.tyxy.fx")) {
            return;
        }
        try {
            String t = packText(lp);
            String[] ls = t.split("\n");
            for (int i = 0; i < ls.length; i++) {
                String s = ls[i].trim();
                if (s.startsWith("touch=")) {
                    touch = num(s.substring(6), 1);
                } else if (s.startsWith("fx=")) {
                    fx = num(s.substring(3), 2);
                } else if (s.startsWith("hue=")) {
                    hue = num(s.substring(4), 152);
                } else if (s.startsWith("vib=")) {
                    vib = num(s.substring(4), 0);
                } else if (s.startsWith("press=")) {
                    press = num(s.substring(6), 1);
                } else if (s.startsWith("ms=")) {
                    ms = num(s.substring(3), 420);
                } else if (s.startsWith("pow=")) {
                    pow = num(s.substring(4), 3);
                } else if (s.startsWith("trail=")) {
                    trail = num(s.substring(6), 1);
                } else if (s.startsWith("size=")) {
                    size = num(s.substring(5), 100);
                } else if (s.startsWith("glow=")) {
                    glow = num(s.substring(5), 0);
                } else if (s.startsWith("hold=")) {
                    hold = num(s.substring(5), 1);
                } else if (s.startsWith("scope=")) {
                    scope = s.substring(6).trim();
                } else if (s.startsWith("skip=")) {
                    skip = s.substring(5).trim();
                }
            }
        } catch (Throwable e) {
        }
        if (touch != 1) {
            return;
        }
        if (skip.length() > 0) {
            String[] ss = skip.split(",");
            for (int i = 0; i < ss.length; i++) {
                String p = ss[i].trim();
                if (p.length() == 0) {
                    continue;
                }
                if (p.equals(pn) || pn.startsWith(p + ".")) {
                    return;
                }
            }
        }
        if (scope.length() > 0 && scope.indexOf("all") < 0) {
            boolean hit = false;
            int uid = uid();
            String[] ps = scope.split(",");
            for (int i = 0; i < ps.length; i++) {
                String p = ps[i].trim();
                if (p.length() == 0) {
                    continue;
                }
                int u = -1;
                int k = p.lastIndexOf('@');
                if (k > 0) {
                    u = num(p.substring(k + 1), -1);
                    p = p.substring(0, k);
                }
                if (p.equals(pn) || pn.startsWith(p + ".")) {
                    if (u < 0 || u == uid) {
                        hit = true;
                    }
                }
            }
            if (!hit) {
                return;
            }
        }
        if (hooked) {
            return;
        }
        hooked = true;
        on = true;
        try {
            XposedBridge.hookAllMethods(Instrumentation.class, "callActivityOnResume", new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam p) {
                    try {
                        if (p.args != null && p.args.length > 0 && p.args[0] instanceof Activity) {
                            attach((Activity) p.args[0]);
                        }
                    } catch (Throwable e) {
                    }
                }
            });
            XposedBridge.hookAllMethods(ViewGroup.class, "dispatchTouchEvent", new XC_MethodHook() {
                protected void beforeHookedMethod(MethodHookParam p) {
                    try {
                        Touch t = cur;
                        if (t == null || p.args == null || p.args.length == 0) {
                            return;
                        }
                        if (p.thisObject != rootView) {
                            return;
                        }
                        if (!(p.args[0] instanceof MotionEvent)) {
                            return;
                        }
                        t.feed((MotionEvent) p.args[0]);
                    } catch (Throwable e) {
                    }
                }
            });
            XposedBridge.hookAllMethods(Application.class, "onCreate", new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam p) {
                    try {
                        if (p.thisObject instanceof Application) {
                            hookAct((Application) p.thisObject);
                        }
                    } catch (Throwable e) {
                    }
                }
            });
        } catch (Throwable e) {
            XposedBridge.log(e);
        }
    }

    static int detectLow() {
        try {
            android.content.Context c = app();
            if (c == null) {
                return 0;
            }
            android.app.ActivityManager am = (android.app.ActivityManager) c.getSystemService(android.content.Context.ACTIVITY_SERVICE);
            if (am != null) {
                if (am.isLowRamDevice()) {
                    return 1;
                }
                android.app.ActivityManager.MemoryInfo mi = new android.app.ActivityManager.MemoryInfo();
                am.getMemoryInfo(mi);
                if (mi.totalMem > 0 && mi.totalMem < 2684354560L) {
                    return 1;
                }
            }
            if (c.getResources().getDisplayMetrics().densityDpi <= 240) {
                return 1;
            }
        } catch (Throwable e) {
        }
        return 0;
    }

    static void hookAct(Application app) {
        try {
            app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
                public void onActivityCreated(Activity a, android.os.Bundle b) {
                }

                public void onActivityStarted(Activity a) {
                }

                public void onActivityResumed(Activity a) {
                    attach(a);
                }

                public void onActivityPaused(Activity a) {
                }

                public void onActivityStopped(Activity a) {
                }

                public void onActivitySaveInstanceState(Activity a, android.os.Bundle b) {
                }

                public void onActivityDestroyed(Activity a) {
                    if (a == null) {
                        return;
                    }
                    try {
                        View d = a.getWindow() == null ? null : a.getWindow().peekDecorView();
                        if (d == rootView) {
                            cur = null;
                            rootView = null;
                        }
                    } catch (Throwable e) {
                    }
                }
            });
        } catch (Throwable e) {
        }
    }

    static void attach(Activity a) {
        if (a == null || !on) {
            return;
        }
        try {
            Window w = a.getWindow();
            if (w == null) {
                return;
            }
            View d = w.peekDecorView();
            if (!(d instanceof ViewGroup)) {
                return;
            }
            ViewGroup vg = (ViewGroup) d;
            if (cur != null && cur.getParent() == vg) {
                rootView = vg;
                cur.fx = fx;
                cur.vib = vib;
                cur.press = press;
                cur.ms = ms;
                cur.pow = pow;
                cur.trailOn = trail;
                cur.size = size;
                cur.glowOn = glow;
                cur.holdOn = hold;
                cur.lowEnd = low;
                return;
            }
            if (cur != null && cur.getParent() != null) {
                try {
                    ((ViewGroup) cur.getParent()).removeView(cur);
                } catch (Throwable e) {
                }
                cur = null;
            }
            Touch t = Touch.attach(vg, hue);
            if (t != null) {
                t.fx = fx;
                t.vib = vib;
                t.press = press;
                t.ms = ms;
                t.pow = pow;
                t.trailOn = trail;
                t.size = size;
                t.glowOn = glow;
                t.holdOn = hold;
                t.lowEnd = low;
                t.bindVibrator(a);
                cur = t;
                rootView = vg;
            }
        } catch (Throwable e) {
        }
    }

    static android.content.Context app() {
        try {
            Class<?> at = Class.forName("android.app.ActivityThread");
            Object o = at.getMethod("currentApplication").invoke(null);
            if (o instanceof android.content.Context) {
                return (android.content.Context) o;
            }
        } catch (Throwable e) {
        }
        return null;
    }

    static String readFile(java.io.File f) {
        try {
            if (f == null || !f.exists() || f.length() < 2) {
                return "";
            }
            byte[] b = new byte[(int) f.length()];
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            int n = 0;
            while (n < b.length) {
                int r = in.read(b, n, b.length - n);
                if (r <= 0) {
                    break;
                }
                n += r;
            }
            in.close();
            return new String(b, 0, n, "UTF-8");
        } catch (Throwable e) {
            return "";
        }
    }

    static String packText(XC_LoadPackage.LoadPackageParam lp) {
        android.content.Context c = app();
        java.util.ArrayList<java.io.File> fs = new java.util.ArrayList<java.io.File>();
        try {
            fs.add(new java.io.File(Environment.getExternalStorageDirectory(), "tyxy_fx.pack"));
        } catch (Throwable e) {
        }
        fs.add(new java.io.File("/sdcard/tyxy_fx.pack"));
        if (c != null) {
            try {
                fs.add(new java.io.File(c.getExternalFilesDir(null), "tyxy_fx.pack"));
            } catch (Throwable e) {
            }
            try {
                fs.add(new java.io.File(c.getFilesDir(), "tyxy_fx.pack"));
            } catch (Throwable e) {
            }
        }
        fs.add(new java.io.File("/data/data/top.niunaijun.blackboxa64/files/tyxy_fx.pack"));
        fs.add(new java.io.File("/data/data/top.niunaijun.blackboxa32/files/tyxy_fx.pack"));
        fs.add(new java.io.File("/data/user/0/top.niunaijun.blackboxa64/files/tyxy_fx.pack"));
        fs.add(new java.io.File("/data/user/0/top.niunaijun.blackboxa32/files/tyxy_fx.pack"));
        for (int i = 0; i < fs.size(); i++) {
            String t = readFile(fs.get(i));
            if (t.length() > 2) {
                return t;
            }
        }
        if (c != null) {
            try {
                java.io.InputStream in = c.getAssets().open("tyxy_fx.ini");
                java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
                byte[] b = new byte[4096];
                int n;
                while ((n = in.read(b)) > 0) {
                    o.write(b, 0, n);
                }
                in.close();
                String t = new String(o.toByteArray(), "UTF-8");
                if (t.length() > 2) {
                    return t;
                }
            } catch (Throwable e) {
            }
        }
        return "";
    }

    static int uid() {
        try {
            Class<?> k = Class.forName("top.niunaijun.blackbox.app.BActivityThread");
            Object v = k.getMethod("getUserId").invoke(null);
            if (v instanceof Integer) {
                return ((Integer) v).intValue();
            }
        } catch (Throwable e) {
        }
        return 0;
    }

    static int num(String s, int d) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Throwable e) {
            return d;
        }
    }
}
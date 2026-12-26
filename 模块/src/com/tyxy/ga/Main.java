package com.tyxy.ga;

import android.app.Activity;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class Main implements IXposedHookLoadPackage {

    static volatile boolean inited;

    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam p) {
        try {
            run(p);
        } catch (Throwable t) {
            try {
                Boot.log(p == null ? "?" : p.packageName, "fatal " + t);
                XposedBridge.log("GA fatal " + t);
            } catch (Throwable t2) {
            }
        }
    }

    static void run(XC_LoadPackage.LoadPackageParam p) {
        if (p == null || p.packageName == null || p.packageName.length() == 0) {
            return;
        }
        final String pkg = p.packageName;
        if ("android".equals(pkg)) {
            return;
        }
        try {
            Boot.log(pkg, "load " + p.processName);
        } catch (Throwable tl) {
        }
        boolean isSelf = "com.tyxy.ga".equals(pkg);
        if (isSelf || pkg.startsWith("com.tyxy.xp") || pkg.startsWith("top.niunaijun.")) {
            if (isSelf) {
                try {
                    Probe.mark(p.processName);
                    XposedBridge.log("GA self probe " + p.processName);
                } catch (Throwable t) {
                }
            }
            return;
        }
        try {
            Cfg.load(null);
            if ("1".equals(Cfg.get("hidehost", "0")) && "com.tyxy.ga".equals(Env.selfPkg())) {
                Cfg.put("hidehost", "0");
                Boot.log(pkg, "hidehost reset");
            }
        } catch (Throwable tc) {
        }
        try {
            boolean ok = Scope.allowed(pkg);
            Boot.log(pkg, (ok ? "scope ok · " : "scope skip · ") + Scope.why(pkg) + " · " + Scope.where()
                    + " · uid=" + android.os.Process.myUid());
            if (!ok) {
                return;
            }
        } catch (Throwable ts) {
            Boot.log(pkg, "scope 判定异常 " + ts);
        }
        try {
            if (!Cfg.safe && Boot.fatal(pkg) >= 3) {
                Cfg.safe = true;
                Boot.log(pkg, "auto safe: 最近 3 次有失败记录，这次只挂基础");
            }
        } catch (Throwable t5) {
        }
        final long tStart = System.currentTimeMillis();
        Boot.log(pkg, "begin" + (Cfg.safe ? " safe" : ""));
        try {
            Purify.load(pkg);
        } catch (Throwable t0) {
            Boot.log(pkg, "purify load fail " + t0);
        }
        if (!Cfg.enabled) {
            Boot.log(pkg, "disabled");
            return;
        }
        if (!Cfg.allowPkg(pkg)) {
            Boot.log(pkg, "not in allow list");
            return;
        }
        HookKit.cl = p.classLoader;
        try {
            Dev.install(pkg);
        } catch (Throwable td) {
            Boot.log(pkg, "dev load fail " + td);
        }
        if (!Cfg.safe) {
            try {
                Auth.load(pkg);
                Auth.install(p.classLoader);
                Auth.installJson(p.classLoader);
                Boot.log(pkg, "auth ok");
            } catch (Throwable ta) {
                Boot.log(pkg, "auth fail " + ta);
                try {
                    XposedBridge.log("GA auth " + ta);
                } catch (Throwable tb) {
                }
            }
        }
        try {
            XposedBridge.log("GA " + pkg);
        } catch (Throwable t) {
        }
        if (Cfg.safe) {
            Boot.log(pkg, "safe mode: hooks skipped");
        } else {
            try {
                Lift.init(p.classLoader);
                Boot.log(pkg, "lift ok");
            } catch (Throwable tl) {
                Boot.log(pkg, "lift fail " + tl);
            }
            try {
                Net.install();
                Boot.log(pkg, "net ok");
            } catch (Throwable tn) {
                Boot.log(pkg, "net fail " + tn);
            }
            try {
                WebCap.install();
                Boot.log(pkg, "webcap ok");
            } catch (Throwable tw) {
                Boot.log(pkg, "webcap fail " + tw);
            }
            try {
                WebKit.install();
                Boot.log(pkg, "webkit ok");
            } catch (Throwable tk) {
                Boot.log(pkg, "webkit fail " + tk);
            }
            try {
                Inj.install(p.classLoader, pkg);
            } catch (Throwable ti) {
                Boot.log(pkg, "inj fail " + ti);
            }
            try {
                Swap.installUnity();
                Boot.log(pkg, "swap ok");
            } catch (Throwable tw) {
                Boot.log(pkg, "swap fail " + tw);
            }
            try {
                Smi.load();
                Sens.load();
                Sens.install();
                Boot.log(pkg, "sens ok");
            } catch (Throwable ts) {
                Boot.log(pkg, "sens fail " + ts);
            }
            try {
                Speed.install();
                Boot.log(pkg, "speed ok");
            } catch (Throwable tsp) {
                Boot.log(pkg, "speed fail " + tsp);
            }
            try {
                Res.init(null);
                Res.install();
                Boot.log(pkg, "res ok");
            } catch (Throwable tr) {
                Boot.log(pkg, "res fail " + tr);
            }
        }
        uiHook(pkg);
        try {
            Ball.hook(pkg);
        } catch (Throwable tb) {
            Boot.log(pkg, "ball hook fail " + tb);
        }
        try {
            String bad = HookKit.badTop();
            Boot.log(pkg, "done " + (System.currentTimeMillis() - tStart) + "ms"
                    + (bad.length() == 0 ? "" : " · 失败点 " + bad));
        } catch (Throwable tt) {
        }
    }

    static void hookAll(Class<?> c, String name, XC_MethodHook h) {
        try {
            java.util.Set<?> st = XposedBridge.hookAllMethods(c, name, h);
            int n = st == null ? 0 : st.size();
            Boot.log("hook", name + " all=" + n);
            return;
        } catch (Throwable t) {
            Boot.log("hook", name + " all fail " + t);
        }
        try {
            XposedHelpers.findAndHookMethod(c, name, h);
            Boot.log("hook", name + " single ok");
        } catch (Throwable t2) {
            Boot.log("hook", name + " single fail " + t2);
        }
    }

    static void touch(final Activity a, String pkg) {
        if (a == null) {
            return;
        }
        try {
            if (a.isFinishing()) {
                return;
            }
            if ("com.tyxy.ga".equals(a.getPackageName())) {
                return;
            }
            Panel.attach(a);
        } catch (Throwable t) {
            Boot.log(pkg == null ? "touch" : pkg, "attach fail " + t);
        }
    }

    static void uiHook(final String pkg) {
        hookAll(Activity.class, "onCreate", new XC_MethodHook() {
            protected void afterHookedMethod(MethodHookParam param) {
                try {
                    Object o = param.thisObject;
                    if (!(o instanceof Activity)) {
                        return;
                    }
                    final Activity a = (Activity) o;
                    String cn = a.getClass().getName();
                    if (cn.indexOf("android.") == 0 || cn.indexOf("com.android.internal") == 0) {
                        return;
                    }
                    a.getWindow().getDecorView().postDelayed(new Runnable() {
                        public void run() {
                            touch(a, pkg);
                        }
                    }, 220);
                } catch (Throwable t) {
                }
            }
        });
        hookAll(Activity.class, "onResume", new XC_MethodHook() {
            protected void afterHookedMethod(MethodHookParam param) {
                try {
                Object o = param.thisObject;
                if (!(o instanceof Activity)) {
                    return;
                }
                Activity a = (Activity) o;
                try {
                    XposedBridge.log("GA resume " + a.getClass().getName() + " / " + a.getPackageName());
                } catch (Throwable t) {
                }
                if (!Proc.allow(a)) {
                    Boot.log(pkg, "resume skip proc " + Proc.self());
                    return;
                }
                if (!inited) {
                    inited = true;
                    boot(a);
                }
                try {
                    if (Cfg.reloadIfChanged()) {
                        Boot.log(pkg, "cfg reloaded");
                    }
                    Ball.refresh();
                } catch (Throwable tr) {
                }
                try {
                    if (!"com.tyxy.ga".equals(a.getPackageName())) {
                        Panel.attachDelay(a);
                    }
                } catch (Throwable t8) {
                }
                try {
                    Panel.sysVisible(true);
                } catch (Throwable t9) {
                }
                try {
                    Purify.onShow(a);
                } catch (Throwable t1) {
                }
                } catch (Throwable t) {
                }
            }
        });
        hookAll(Activity.class, "onPause", new XC_MethodHook() {
            protected void afterHookedMethod(MethodHookParam param) {
                try {
                    Object o = param.thisObject;
                    if (o instanceof Activity) {
                        Activity a = (Activity) o;
                        if (Proc.allow(a)) {
                            Panel.sysVisible(false);
                        }
                    }
                } catch (Throwable t) {
                }
            }
        });
        hookAll(Activity.class, "onDestroy", new XC_MethodHook() {
            protected void afterHookedMethod(MethodHookParam param) {
                try {
                    if (Panel.act() != null && Panel.act() == param.thisObject) {
                        Panel.release();
                    }
                } catch (Throwable t) {
                }
            }
        });
        hookAll(Activity.class, "onActivityResult", new XC_MethodHook() {
            protected void afterHookedMethod(MethodHookParam param) {
                try {
                    Panel.onResult(((Integer) param.args[0]).intValue(), ((Integer) param.args[1]).intValue(),
                            (android.content.Intent) param.args[2]);
                } catch (Throwable t) {
                }
            }
        });
        hookAll(Activity.class, "dispatchKeyEvent", new XC_MethodHook() {
            protected void beforeHookedMethod(MethodHookParam param) {
                try {
                    if (!(param.thisObject instanceof Activity)) {
                        return;
                    }
                    Object k = param.args[0];
                    if (!(k instanceof android.view.KeyEvent)) {
                        return;
                    }
                    android.view.KeyEvent e = (android.view.KeyEvent) k;
                    if (e.getKeyCode() != android.view.KeyEvent.KEYCODE_BACK || e.getAction() != android.view.KeyEvent.ACTION_DOWN) {
                        return;
                    }
                    if (Ball.menuOn()) {
                        Ball.closeMenu();
                        param.setResult(Boolean.TRUE);
                        return;
                    }
                    if (Panel.isOpen()) {
                        Panel.close();
                        param.setResult(Boolean.TRUE);
                    }
                } catch (Throwable t) {
                }
            }
        });
        hookAll(android.app.Dialog.class, "show", new XC_MethodHook() {
            protected void afterHookedMethod(MethodHookParam param) {
                try {
                    Object o = param.thisObject;
                    if (o instanceof android.app.Dialog) {
                        Panel.onDialog(true);
                    }
                } catch (Throwable t) {
                }
            }
        });
        hookAll(android.app.Dialog.class, "dismiss", new XC_MethodHook() {
            protected void afterHookedMethod(MethodHookParam param) {
                try {
                    Panel.onDialog(false);
                } catch (Throwable t) {
                }
            }
        });
    }

    static void boot(Activity a) {
        try {
            Boot.log(a.getPackageName(), "ok");
        } catch (Throwable t0) {
        }
        try {
            Crash.install(a.getApplicationContext());
        } catch (Throwable t) {
        }
        try {
            Desk.mark(a.getPackageName());
        } catch (Throwable t) {
        }
        try {
            Res.init(a.getApplicationContext());
            Cfg.load(a.getApplicationContext());
            Net.load(a);
            Lock.load(a);
            Trig.load(a);
            if (Trig.onCount() > 0) {
                Trig.start();
            }
            if (HookKit.cl != null) {
                HookKit.load(Cfg.hookText);
            }
        } catch (Throwable t) {
        }
    }
}
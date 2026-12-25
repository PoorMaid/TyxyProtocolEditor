package com.tyxy.ga;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.os.Build;
import android.provider.Settings;
import android.widget.Toast;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XC_MethodReplacement;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

public class Inj {

    public static final String[] KEYS = {"shot", "ssl", "clear", "dev", "jump", "toast", "kill", "webdbg", "hide", "sig", "keep", "noad", "orient", "notoast"};

    public static final String[] NAMES = {"允许截屏", "关掉证书校验", "允许明文 HTTP", "伪装设备信息", "拦外部跳转", "记下 Toast", "防被系统杀", "WebView 可调试", "藏起 root / 框架痕迹", "跳过签名校验", "屏幕常亮", "自动关全屏广告", "强制横屏", "屏蔽应用提示"};

    public static final String[] DESC = {
        "清掉禁止截屏的标记，原本截出来是黑的页面也能截",
        "换成放行的证书校验，自签服务、抓包工具能连上",
        "应用要求走 https 也不拦 http:// 请求",
        "机型、品牌、序列号、AndroidID 统一成一组假值",
        "点广告不再跳浏览器或应用市场，本包内的跳转照常",
        "应用弹出的提示写进日志，方便定位是哪个动作弹的",
        "拦掉对本进程的 killProcess 和 System.exit",
        "打开 WebView 远程调试，电脑上 chrome://inspect 就能看页面",
        "su 路径说没有、调试连接说没连、magisk/LSPosed 包说没装、Build.TAGS 改成正式版",
        "签名比较一律判为相同，自己重签名过的包也能过校验",
        "进每个界面都加常亮标记，挂机看数值不黑屏",
        "见到 Interstitial / RewardVideo / SplashAd 这类广告页直接关掉（按类名猜，可能误关同名页）",
        "每个界面都按横屏打开，竖屏游戏别开",
        "应用自己弹的 Toast 一律不显示（和「记下 Toast」二选一，同时开只生效这个）"
    };

    public static volatile int mounted = -1;
    static long lastToastAt;
    static String lastToast = "";

    static String PKGC;
    static String PKGA;

    static String pkgn() {
        if (PKGA != null && PKGA.length() > 0) {
            return PKGA;
        }
        if (PKGC != null && PKGC.length() > 0) {
            return PKGC;
        }
        try {
            String p = selfPkg();
            if (p != null && p.length() > 0) {
                PKGC = p;
                return p;
            }
        } catch (Throwable t) {
        }
        return null;
    }

    public static boolean on(String k) {
        String p = pkgn();
        if (p != null) {
            String v = Cfg.get("inj_" + p + "_" + k, "");
            if (v.length() > 0) {
                return "1".equals(v);
            }
        }
        return Cfg.inj(k, false);
    }

    public static void set(String k, boolean b) {
        String p = pkgn();
        if (p != null) {
            Cfg.put("inj_" + p + "_" + k, b ? "1" : "0");
        } else {
            Cfg.setInj(k, b);
        }
    }

    public static String scope() {
        String p = pkgn();
        return p == null ? "（拿不到当前包名，这一套对所有应用生效）" : p;
    }

    public static String name(String k) {
        for (int i = 0; i < KEYS.length; i++) {
            if (KEYS[i].equals(k)) {
                return NAMES[i];
            }
        }
        return k;
    }

    public static int onCount() {
        int n = 0;
        for (int i = 0; i < KEYS.length; i++) {
            if (on(KEYS[i])) {
                n++;
            }
        }
        return n;
    }

    public static void install(ClassLoader cl) {
        install(cl, null);
    }

    public static void install(ClassLoader cl, String pkgArg) {
        if (pkgArg != null && pkgArg.length() > 0) {
            PKGA = pkgArg;
            PKGC = pkgArg;
        }
        int n = 0;
        if (on("shot")) {
            try {
                shot();
                n++;
            } catch (Throwable t) {
                Boot.log("inj", "shot fail " + t);
            }
        }
        if (on("ssl")) {
            try {
                ssl(cl);
                n++;
            } catch (Throwable t) {
                Boot.log("inj", "ssl fail " + t);
            }
        }
        if (on("clear")) {
            try {
                clear(cl);
                n++;
            } catch (Throwable t) {
                Boot.log("inj", "clear fail " + t);
            }
        }
        if (on("dev")) {
            try {
                dev();
                n++;
            } catch (Throwable t) {
                Boot.log("inj", "dev fail " + t);
            }
        }
        if (on("jump")) {
            try {
                jump();
                n++;
            } catch (Throwable t) {
                Boot.log("inj", "jump fail " + t);
            }
        }
        if (on("toast")) {
            try {
                toastLog();
                n++;
            } catch (Throwable t) {
                Boot.log("inj", "toast fail " + t);
            }
        }
        if (on("kill")) {
            try {
                kill();
                n++;
            } catch (Throwable t) {
                Boot.log("inj", "kill fail " + t);
            }
        }
        if (on("webdbg")) {
            try {
                webdbg();
                n++;
            } catch (Throwable t) {
                Boot.log("inj", "webdbg fail " + t);
            }
        }
        if (on("hide")) {
            try {
                hide();
                n++;
            } catch (Throwable t) {
                Boot.log("inj", "hide fail " + t);
            }
        }
        if (on("sig")) {
            try {
                sig();
                n++;
            } catch (Throwable t) {
                Boot.log("inj", "sig fail " + t);
            }
        }
        if (on("keep")) {
            try {
                keep();
                n++;
            } catch (Throwable t) {
                Boot.log("inj", "keep fail " + t);
            }
        }
        if (on("noad")) {
            try {
                noad();
                n++;
            } catch (Throwable t) {
                Boot.log("inj", "noad fail " + t);
            }
        }
        if (on("orient")) {
            try {
                orient();
                n++;
            } catch (Throwable t) {
                Boot.log("inj", "orient fail " + t);
            }
        }
        if (on("notoast")) {
            try {
                notoast();
                n++;
            } catch (Throwable t) {
                Boot.log("inj", "notoast fail " + t);
            }
        }
        mounted = n;
        matrixKeys();
        Boot.log("inj", "boot hooks " + n + "/" + KEYS.length);
    }

    static final String[][] MK = {
            {"shot", "Window#setFlags", "1"},
            {"ssl", "SSLContext#init", "1"},
            {"clear", "TrustManager#checkTrusted", "1"},
            {"dev", "Settings.Secure#getString", "1"},
            {"jump", "ContextWrapper#startActivity", "1"},
            {"toast", "Toast#show", "0"},
            {"kill", "Process#killProcess", "1"},
            {"webdbg", "WebView#构造", "1"},
            {"hide", "File#exists", "1"},
            {"sig", "PackageManager#getPackageInfo", "1"},
            {"keep", "Activity#onResume", "0"},
            {"noad", "Activity#onResume", "0"},
            {"orient", "Activity#onCreate", "0"},
            {"notoast", "Toast#show", "1"}
    };

    static void matrixKeys() {
        for (int i = 0; i < MK.length; i++) {
            if (on(MK[i][0])) {
                Matrix.add("Inj." + MK[i][0], MK[i][1], "1".equals(MK[i][2]), true, null);
            }
        }
    }

    static void shot() throws Throwable {
        XC_MethodHook h = new XC_MethodHook() {
            protected void beforeHookedMethod(MethodHookParam p) {
                try {
                    int mask = ((Integer) p.args[1]).intValue();
                    if ((mask & android.view.WindowManager.LayoutParams.FLAG_SECURE) == 0) {
                        return;
                    }
                    int f = ((Integer) p.args[0]).intValue();
                    p.args[0] = Integer.valueOf(f & ~android.view.WindowManager.LayoutParams.FLAG_SECURE);
                    p.args[1] = Integer.valueOf(mask & ~android.view.WindowManager.LayoutParams.FLAG_SECURE);
                } catch (Throwable t) {
                }
            }
        };
        XposedHelpers.findAndHookMethod(android.view.Window.class, "setFlags", int.class, int.class, h);
        XposedHelpers.findAndHookMethod(android.view.Window.class, "addFlags", int.class, new XC_MethodHook() {
            protected void beforeHookedMethod(MethodHookParam p) {
                try {
                    int f = ((Integer) p.args[0]).intValue();
                    if ((f & android.view.WindowManager.LayoutParams.FLAG_SECURE) != 0) {
                        p.args[0] = Integer.valueOf(f & ~android.view.WindowManager.LayoutParams.FLAG_SECURE);
                    }
                } catch (Throwable t) {
                }
            }
        });
    }

    static javax.net.ssl.X509TrustManager trustAll() {
        return new javax.net.ssl.X509TrustManager() {
            public void checkClientTrusted(java.security.cert.X509Certificate[] c, String a) {
            }

            public void checkServerTrusted(java.security.cert.X509Certificate[] c, String a) {
            }

            public java.security.cert.X509Certificate[] getAcceptedIssuers() {
                return new java.security.cert.X509Certificate[0];
            }
        };
    }

    static void ssl(ClassLoader cl) throws Throwable {
        XposedHelpers.findAndHookMethod(javax.net.ssl.SSLContext.class, "init", javax.net.ssl.KeyManager[].class, javax.net.ssl.TrustManager[].class, java.security.SecureRandom.class, new XC_MethodHook() {
            protected void beforeHookedMethod(MethodHookParam p) {
                try {
                    p.args[1] = new javax.net.ssl.TrustManager[]{trustAll()};
                } catch (Throwable t) {
                }
            }
        });
        try {
            Class<?> cp = cl == null ? XposedHelpers.findClass("okhttp3.CertificatePinner", null) : XposedHelpers.findClass("okhttp3.CertificatePinner", cl);
            XposedBridge.hookAllMethods(cp, "check", new XC_MethodReplacement() {
                protected Object replaceHookedMethod(MethodHookParam p) {
                    return null;
                }
            });
        } catch (Throwable t) {
        }
        try {
            Class<?> tm = cl == null ? XposedHelpers.findClass("com.android.org.conscrypt.TrustManagerImpl", null) : XposedHelpers.findClass("com.android.org.conscrypt.TrustManagerImpl", cl);
            XposedBridge.hookAllMethods(tm, "checkTrusted", new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam p) {
                    try {
                        if (p.getResult() == null) {
                            p.setResult(new java.util.ArrayList());
                        }
                    } catch (Throwable t) {
                    }
                }
            });
            XposedBridge.hookAllMethods(tm, "verifyChain", new XC_MethodReplacement() {
                protected Object replaceHookedMethod(MethodHookParam p) {
                    return p.args.length > 0 ? p.args[0] : null;
                }
            });
        } catch (Throwable t) {
        }
    }

    static void clear(ClassLoader cl) throws Throwable {
        Class<?> nsp = cl == null ? XposedHelpers.findClass("android.security.NetworkSecurityPolicy", null) : XposedHelpers.findClass("android.security.NetworkSecurityPolicy", cl);
        XposedBridge.hookAllMethods(nsp, "isCleartextTrafficPermitted", new XC_MethodReplacement() {
            protected Object replaceHookedMethod(MethodHookParam p) {
                return Boolean.TRUE;
            }
        });
    }

    static void field(String f, String v) {
        try {
            java.lang.reflect.Field fd = Build.class.getDeclaredField(f);
            fd.setAccessible(true);
            fd.set(null, v);
        } catch (Throwable t) {
        }
    }

    static String selfPkg() {
        try {
            Class<?> c = Class.forName("android.app.AndroidAppHelper");
            Object o = c.getMethod("currentPackageName").invoke(null);
            if (o != null) {
                return o.toString();
            }
        } catch (Throwable t) {
        }
        try {
            Class<?> c = Class.forName("android.app.ActivityThread");
            Object o = c.getMethod("currentPackageName").invoke(null);
            if (o != null) {
                return o.toString();
            }
        } catch (Throwable t2) {
        }
        return null;
    }

    static String toastText(Object t) {
        try {
            java.lang.reflect.Field f = Toast.class.getDeclaredField("mText");
            f.setAccessible(true);
            Object o = f.get(t);
            if (o instanceof CharSequence) {
                return o.toString();
            }
            if (o instanceof android.text.Spanned) {
                return o.toString();
            }
        } catch (Throwable x) {
        }
        return null;
    }

    static void dev() throws Throwable {
        field("BRAND", "Xiaomi");
        field("MANUFACTURER", "Xiaomi");
        field("MODEL", "MI 8");
        field("DEVICE", "dipper");
        field("PRODUCT", "dipper");
        field("HARDWARE", "qcom");
        field("BOARD", "sdm845");
        field("SERIAL", "8a1b2c3d5e6f7081");
        field("FINGERPRINT", "Xiaomi/dipper/dipper:10/QKQ1.190828.002/20.1.1:user/release-keys");
        try {
            XposedHelpers.findAndHookMethod(Settings.Secure.class, "getString", android.content.ContentResolver.class, String.class, new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam p) {
                    try {
                        if ("android_id".equals(p.args[1])) {
                            p.setResult("8a1b2c3d5e6f7081");
                        }
                    } catch (Throwable t) {
                    }
                }
            });
        } catch (Throwable t) {
        }
    }

    static String dest(Object ctx, Intent it) {
        if (it == null) {
            return null;
        }
        ComponentName cn = it.getComponent();
        if (cn != null && cn.getPackageName() != null) {
            return cn.getPackageName();
        }
        try {
            ResolveInfo ri = ((Context) ctx).getPackageManager().resolveActivity(it, 0);
            if (ri != null && ri.activityInfo != null && ri.activityInfo.packageName != null) {
                return ri.activityInfo.packageName;
            }
        } catch (Throwable t) {
        }
        return it.getPackage();
    }

    static void jump() throws Throwable {
        XC_MethodHook h = new XC_MethodHook() {
            protected void beforeHookedMethod(MethodHookParam p) {
                try {
                    String self = selfPkg();
                    if (self == null || self.length() == 0) {
                        return;
                    }
                    String tp = dest(p.thisObject, (Intent) p.args[0]);
                    if (tp == null || tp.length() == 0) {
                        return;
                    }
                    if (tp.equals(self) || tp.startsWith("com.tyxy")) {
                        return;
                    }
                    p.setResult(null);
                    Boot.log("inj", "block jump " + tp);
                } catch (Throwable t) {
                }
            }
        };
        XposedBridge.hookAllMethods(android.content.ContextWrapper.class, "startActivity", h);
        XposedBridge.hookAllMethods(android.content.ContextWrapper.class, "startActivityForResult", h);
    }

    static void toastLog() throws Throwable {
        XposedBridge.hookAllMethods(Toast.class, "show", new XC_MethodHook() {
            protected void afterHookedMethod(MethodHookParam p) {
                try {
                    String s = toastText(p.thisObject);
                    if (s == null || s.length() == 0) {
                        return;
                    }
                    long now = System.currentTimeMillis();
                    if (s.equals(lastToast) && now - lastToastAt < 2000) {
                        return;
                    }
                    lastToast = s;
                    lastToastAt = now;
                    Boot.log("toast", s);
                } catch (Throwable t) {
                }
            }
        });
    }

    static void webdbg() throws Throwable {
        XposedHelpers.callStaticMethod(android.webkit.WebView.class, "setWebContentsDebuggingEnabled", Boolean.TRUE);
        XposedBridge.hookAllConstructors(android.webkit.WebView.class, new XC_MethodHook() {
            protected void afterHookedMethod(MethodHookParam p) {
                try {
                    XposedHelpers.callStaticMethod(android.webkit.WebView.class, "setWebContentsDebuggingEnabled", Boolean.TRUE);
                } catch (Throwable t) {
                }
            }
        });
    }

    static void kill() throws Throwable {
        XposedHelpers.findAndHookMethod(android.os.Process.class, "killProcess", int.class, new XC_MethodHook() {
            protected void beforeHookedMethod(MethodHookParam p) {
                try {
                    if (((Integer) p.args[0]).intValue() == android.os.Process.myPid()) {
                        p.setResult(null);
                    }
                } catch (Throwable t) {
                }
            }
        });
        XposedHelpers.findAndHookMethod(java.lang.System.class, "exit", int.class, new XC_MethodReplacement() {
            protected Object replaceHookedMethod(MethodHookParam p) {
                return null;
            }
        });
    }

    static class FakeProc extends Process {
        public java.io.OutputStream getOutputStream() {
            return new java.io.ByteArrayOutputStream();
        }

        public java.io.InputStream getInputStream() {
            return new java.io.ByteArrayInputStream(new byte[0]);
        }

        public java.io.InputStream getErrorStream() {
            return new java.io.ByteArrayInputStream(new byte[0]);
        }

        public int waitFor() {
            return 1;
        }

        public int exitValue() {
            return 1;
        }

        public void destroy() {
        }
    }

    static final String[] SU_PATHS = {
        "/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su", "/vendor/bin/su",
        "/system/app/Superuser.apk", "/system/app/SuperSU.apk", "/data/adb/magisk", "/data/adb/modules",
        "/system/etc/init.d/99SuperSUDaemon", "/magisk/.core"
    };

    static final String[] FRAME_PKGS = {
        "de.robv.android.xposed.installer", "org.lsposed.manager", "com.topjohnwu.magisk",
        "me.weishu.exp", "io.va.exposed", "com.saurik.substrate"
    };

    static boolean isFrame(String pn) {
        if (pn == null) {
            return false;
        }
        for (int i = 0; i < FRAME_PKGS.length; i++) {
            if (FRAME_PKGS[i].equals(pn)) {
                return true;
            }
        }
        return false;
    }

    static boolean suPath(String p2) {
        if (p2 == null) {
            return false;
        }
        for (int i = 0; i < SU_PATHS.length; i++) {
            if (SU_PATHS[i].equals(p2) || p2.endsWith("/su")) {
                return true;
            }
        }
        return false;
    }

    static void hide() throws Throwable {
        field("TAGS", "release-keys");
        XposedHelpers.findAndHookMethod(java.io.File.class, "exists", new XC_MethodHook() {
            protected void afterHookedMethod(MethodHookParam p) {
                try {
                    if (!Boolean.TRUE.equals(p.getResult())) {
                        return;
                    }
                    String ap = ((java.io.File) p.thisObject).getAbsolutePath();
                    if (ap.length() > 64 || (ap.indexOf("su") < 0 && ap.indexOf("magisk") < 0 && ap.indexOf("SuperSU") < 0)) {
                        return;
                    }
                    if (suPath(ap)) {
                        p.setResult(Boolean.FALSE);
                    }
                } catch (Throwable t) {
                }
            }
        });
        XposedHelpers.findAndHookMethod(android.os.Debug.class, "isDebuggerConnected", new XC_MethodReplacement() {
            protected Object replaceHookedMethod(MethodHookParam p) {
                return Boolean.FALSE;
            }
        });
        try {
            Class<?> apm = XposedHelpers.findClass("android.app.ApplicationPackageManager", null);
            XposedBridge.hookAllMethods(apm, "getPackageInfo", new XC_MethodHook() {
                protected void beforeHookedMethod(MethodHookParam p) {
                    try {
                        if (p.args == null || p.args.length == 0 || !(p.args[0] instanceof String)) {
                            return;
                        }
                        String pn = (String) p.args[0];
                        for (int i = 0; i < FRAME_PKGS.length; i++) {
                            if (FRAME_PKGS[i].equals(pn)) {
                                throw new android.content.pm.PackageManager.NameNotFoundException(pn);
                            }
                        }
                    } catch (android.content.pm.PackageManager.NameNotFoundException e) {
                        p.setThrowable(e);
                    } catch (Throwable t) {
                    }
                }
            });
        } catch (Throwable t) {
        }
        try {
            Class<?> apm2 = XposedHelpers.findClass("android.app.ApplicationPackageManager", null);
            XposedBridge.hookAllMethods(apm2, "getInstalledPackages", new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam p) {
                    try {
                        Object r = p.getResult();
                        if (!(r instanceof java.util.List)) {
                            return;
                        }
                        java.util.List src = (java.util.List) r;
                        java.util.ArrayList keep = new java.util.ArrayList();
                        for (int i = 0; i < src.size(); i++) {
                            Object o = src.get(i);
                            String pn = null;
                            if (o instanceof android.content.pm.PackageInfo) {
                                pn = ((android.content.pm.PackageInfo) o).packageName;
                            }
                            if (!isFrame(pn)) {
                                keep.add(o);
                            }
                        }
                        p.setResult(keep);
                    } catch (Throwable t) {
                    }
                }
            });
        } catch (Throwable t) {
        }
        try {
            XposedBridge.hookAllMethods(java.lang.Runtime.class, "exec", new XC_MethodHook() {
                protected void beforeHookedMethod(MethodHookParam p) {
                    try {
                        if (p.args == null || p.args.length == 0 || !(p.args[0] instanceof String)) {
                            return;
                        }
                        String c = (String) p.args[0];
                        String cc = c == null ? "" : c.trim();
                        boolean bad = cc.equals("su") || cc.startsWith("su ") || cc.indexOf(" su ") >= 0
                                || cc.indexOf("/su ") >= 0 || cc.indexOf("which su") >= 0
                                || cc.indexOf("magisk") >= 0 || cc.indexOf("supersu") >= 0
                                || cc.indexOf("superuser") >= 0;
                        if (bad) {
                            Boot.log("inj", "block exec " + c);
                            p.setResult(new FakeProc());
                        }
                    } catch (Throwable t) {
                    }
                }
            });
        } catch (Throwable t) {
        }
    }

    static void sig() throws Throwable {
        XposedBridge.hookAllMethods(android.content.pm.Signature.class, "equals", new XC_MethodReplacement() {
            protected Object replaceHookedMethod(MethodHookParam p) {
                return Boolean.TRUE;
            }
        });
        XposedBridge.hookAllMethods(android.content.pm.Signature.class, "hashCode", new XC_MethodReplacement() {
            protected Object replaceHookedMethod(MethodHookParam p) {
                return Integer.valueOf(0x54595859);
            }
        });
    }

    static void keep() throws Throwable {
        XposedBridge.hookAllMethods(android.app.Activity.class, "onResume", new XC_MethodHook() {
            protected void afterHookedMethod(MethodHookParam p) {
                try {
                    android.view.Window w = ((android.app.Activity) p.thisObject).getWindow();
                    if (w != null) {
                        w.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                    }
                } catch (Throwable t) {
                }
            }
        });
    }

    static final String[] AD_WORDS = {"Interstitial", "RewardVideo", "SplashAd", "FullScreenAd", "AdActivity", "AdShow"};

    static void noad() throws Throwable {
        XposedBridge.hookAllMethods(android.app.Activity.class, "onResume", new XC_MethodHook() {
            protected void afterHookedMethod(MethodHookParam p) {
                try {
                    Object o = p.thisObject;
                    if (!(o instanceof android.app.Activity)) {
                        return;
                    }
                    String cn = o.getClass().getName();
                    String simple = cn.substring(cn.lastIndexOf('.') + 1);
                    for (int i = 0; i < AD_WORDS.length; i++) {
                        if (simple.startsWith(AD_WORDS[i])) {
                            Boot.log("inj", "close ad " + cn);
                            ((android.app.Activity) o).finish();
                            return;
                        }
                    }
                } catch (Throwable t) {
                }
            }
        });
    }

    static void orient() throws Throwable {
        XposedBridge.hookAllMethods(android.app.Activity.class, "onCreate", new XC_MethodHook() {
            protected void afterHookedMethod(MethodHookParam p) {
                try {
                    ((android.app.Activity) p.thisObject).setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
                } catch (Throwable t) {
                }
            }
        });
    }

    static void notoast() throws Throwable {
        XposedBridge.hookAllMethods(Toast.class, "show", new XC_MethodHook() {
            protected void beforeHookedMethod(MethodHookParam p) {
                p.setResult(null);
            }
        });
    }
}

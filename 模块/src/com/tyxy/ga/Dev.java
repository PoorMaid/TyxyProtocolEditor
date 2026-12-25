package com.tyxy.ga;

import android.content.ContentResolver;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.util.HashMap;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;

public class Dev {

    public static boolean on = false;
    public static String brand = "";
    public static String model = "";
    public static String device = "";
    public static String product = "";
    public static String aid = "";
    public static boolean tablet = false;
    public static String scope = "all";
    public static String pkgs = "";
    public static long stamp = 0;
    static boolean installed = false;

    public static File file() {
        File a = new File(Environment.getExternalStorageDirectory(), "Download/TYXY/device.cfg");
        if (a.exists()) {
            return a;
        }
        File b = new File(Cfg.DIR == null ? a.getParentFile() : Cfg.DIR, "device.cfg");
        return b;
    }

    public static void load() {
        try {
            File f = file();
            if (f == null || !f.exists()) {
                on = false;
                return;
            }
            stamp = f.lastModified();
            HashMap<String, String> m = new HashMap<String, String>();
            BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"));
            String ln;
            while ((ln = r.readLine()) != null) {
                int i = ln.indexOf('=');
                if (i <= 0) {
                    continue;
                }
                m.put(ln.substring(0, i).trim(), ln.substring(i + 1).trim());
            }
            r.close();
            on = "1".equals(m.get("on"));
            brand = s(m.get("brand"));
            model = s(m.get("model"));
            device = s(m.get("device"));
            product = s(m.get("product"));
            aid = s(m.get("aid"));
            tablet = "1".equals(m.get("tablet"));
            scope = s(m.get("scope"));
            if (scope.length() == 0) {
                scope = "all";
            }
            pkgs = s(m.get("pkgs"));
        } catch (Throwable t) {
            on = false;
        }
    }

    static String s(String v) {
        return v == null ? "" : v;
    }

    public static boolean active(String pkg) {
        if (!on || pkg == null) {
            return false;
        }
        if ("allow".equals(scope)) {
            return has(pkg);
        }
        if ("deny".equals(scope)) {
            return !has(pkg);
        }
        return true;
    }

    static boolean has(String pkg) {
        if (pkgs.length() == 0) {
            return false;
        }
        String[] a = pkgs.split(",");
        for (int i = 0; i < a.length; i++) {
            if (a[i].trim().equals(pkg)) {
                return true;
            }
        }
        return false;
    }

    public static void install(final String pkg) {
        load();
        if (!active(pkg)) {
            return;
        }
        if (!installed) {
            installed = true;
            try {
                XposedHelpers.findAndHookMethod(Settings.Secure.class, "getString", ContentResolver.class, String.class, new XC_MethodHook() {
                    protected void afterHookedMethod(MethodHookParam p) {
                        try {
                            if (aid.length() > 0 && p.args != null && p.args.length > 1 && "android_id".equals(p.args[1])) {
                                p.setResult(aid);
                            }
                        } catch (Throwable t) {
                        }
                    }
                });
            } catch (Throwable t) {
            }
        }
        try {
            set("BRAND", brand);
            set("MANUFACTURER", brand);
            set("MODEL", model);
            set("DEVICE", device.length() > 0 ? device : model);
            set("PRODUCT", product.length() > 0 ? product : model);
            if (tablet) {
                set("CHARACTERISTICS", "tablet");
            }
            Boot.log(pkg, "dev " + brand + " " + model + (tablet ? " tablet" : "") + (aid.length() > 0 ? " aid" : ""));
        } catch (Throwable t) {
            Boot.log(pkg, "dev fail " + t);
        }
    }

    static void set(String k, String v) {
        if (v == null || v.length() == 0) {
            return;
        }
        try {
            java.lang.reflect.Field f = Build.class.getDeclaredField(k);
            f.setAccessible(true);
            try {
                java.lang.reflect.Field m = java.lang.reflect.Field.class.getDeclaredField("accessFlags");
                m.setAccessible(true);
                m.setInt(f, f.getModifiers() & ~java.lang.reflect.Modifier.FINAL);
            } catch (Throwable t2) {
            }
            f.set(null, v);
        } catch (Throwable t) {
        }
    }
}
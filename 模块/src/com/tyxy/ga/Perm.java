package com.tyxy.ga;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;

public class Perm {

    public static final String OVERLAY = "overlay";
    public static final String ABLE = "able";
    public static final String NOTIFY = "notify";
    public static final String BATTERY = "battery";
    public static final String STORAGE = "storage";
    public static final String SHIZUKU = "shizuku";

    public static boolean overlay(Context c) {
        try {
            return Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(c);
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean able(Context c) {
        if (Able.ready()) {
            return true;
        }
        try {
            String s = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            return s != null && s.contains(c.getPackageName() + "/" + Able.class.getName());
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean notify(Context c) {
        try {
            if (Build.VERSION.SDK_INT < 24) {
                return true;
            }
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            return nm == null || nm.areNotificationsEnabled();
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean battery(Context c) {
        try {
            PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
            return pm != null && pm.isIgnoringBatteryOptimizations(c.getPackageName());
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean storage(Context c) {
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                return android.os.Environment.isExternalStorageManager() || c.checkSelfPermission("android.permission.READ_EXTERNAL_STORAGE") == 0;
            }
            return c.checkSelfPermission("android.permission.READ_EXTERNAL_STORAGE") == 0;
        } catch (Throwable t) {
            return false;
        }
    }

    public static String text(Context c) {
        StringBuilder sb = new StringBuilder();
        sb.append("悬浮窗 ").append(overlay(c) ? "已给" : "没给");
        sb.append(" · 无障碍 ").append(able(c) ? "已开" : "没开");
        sb.append(" · 通知 ").append(notify(c) ? "已给" : "没给");
        sb.append(" · 电池豁免 ").append(battery(c) ? "已加" : "没加");
        sb.append(" · 文件读取 ").append(storage(c) ? "已给" : "没给");
        return sb.toString();
    }

    public static String hint() {
        return "这五项是免 root、免容器模式下能长期干活的前提：悬浮窗让它能盖在别的应用上面，无障碍让它能点屏幕，通知让它能挂常驻通知不被清后台，电池豁免让它别被系统冻结，文件读取让它能改存档和配置。能给的都能在这里直接申请，跳过去的页面自己点一下开关就行。";
    }

    public static boolean ask(Activity a, String kind) {
        if (a == null) {
            return false;
        }
        try {
            if (OVERLAY.equals(kind)) {
                Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + a.getPackageName()));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                a.startActivity(i);
                return true;
            }
            if (ABLE.equals(kind)) {
                Intent i = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                a.startActivity(i);
                return true;
            }
            if (NOTIFY.equals(kind)) {
                Intent i;
                if (Build.VERSION.SDK_INT >= 26) {
                    i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                    i.putExtra(Settings.EXTRA_APP_PACKAGE, a.getPackageName());
                } else {
                    i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.getPackageName()));
                }
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                a.startActivity(i);
                return true;
            }
            if (BATTERY.equals(kind)) {
                Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + a.getPackageName()));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                a.startActivity(i);
                return true;
            }
            if (STORAGE.equals(kind)) {
                Intent i;
                if (Build.VERSION.SDK_INT >= 30) {
                    i = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + a.getPackageName()));
                } else {
                    i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.getPackageName()));
                }
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                a.startActivity(i);
                return true;
            }
            if (SHIZUKU.equals(kind)) {
                return Shk.request(a);
            }
        } catch (Throwable t) {
            return false;
        }
        return false;
    }

    public static String missing(Context c) {
        StringBuilder sb = new StringBuilder();
        if (!overlay(c)) {
            sb.append("悬浮窗、");
        }
        if (!able(c)) {
            sb.append("无障碍、");
        }
        if (!notify(c)) {
            sb.append("通知、");
        }
        if (!battery(c)) {
            sb.append("电池豁免、");
        }
        if (!storage(c)) {
            sb.append("文件读取、");
        }
        if (sb.length() == 0) {
            return "五项都齐了";
        }
        sb.setLength(sb.length() - 1);
        return sb.toString();
    }
}
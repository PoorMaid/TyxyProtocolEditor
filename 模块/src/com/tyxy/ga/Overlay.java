package com.tyxy.ga;

import android.content.Context;
import android.graphics.PixelFormat;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;

public class Overlay {

    static WindowManager wm;
    static View v;
    static WindowManager.LayoutParams lp;
    static boolean on;

    public static String last = "";

    public static boolean perm(Context c) {
        if (c == null) {
            last = "没有上下文";
            return false;
        }
        try {
            if (Build.VERSION.SDK_INT < 23) {
                return true;
            }
        } catch (Throwable t) {
        }
        try {
            if (android.provider.Settings.canDrawOverlays(c)) {
                last = "";
                return true;
            }
        } catch (Throwable t) {
            last = "查悬浮窗权限失败 " + t;
        }
        try {
            Object m = c.getSystemService(Context.APP_OPS_SERVICE);
            java.lang.reflect.Method md = m.getClass().getMethod("checkOpNoThrow", int.class, int.class, String.class);
            md.setAccessible(true);
            Object r = md.invoke(m, 24, android.os.Process.myUid(), c.getPackageName());
            if (r instanceof Integer && ((Integer) r).intValue() == 0) {
                last = "";
                return true;
            }
            last = "AppOps 拒绝（" + r + "）";
        } catch (Throwable t) {
            last = "AppOps 查不了 " + t;
        }
        return false;
    }

    public static boolean add(Context c, View view, int size, int x, int y) {
        if (c == null || view == null) {
            return false;
        }
        if (on) {
            remove();
        }
        try {
            wm = (WindowManager) c.getApplicationContext().getSystemService(Context.WINDOW_SERVICE);
        } catch (Throwable t) {
            wm = null;
        }
        if (wm == null) {
            return false;
        }
        WindowManager.LayoutParams p = new WindowManager.LayoutParams();
        if (Build.VERSION.SDK_INT >= 26) {
            p.type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        } else {
            p.type = WindowManager.LayoutParams.TYPE_PHONE;
        }
        p.format = PixelFormat.TRANSLUCENT;
        p.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN;
        p.width = size;
        p.height = size;
        p.gravity = Gravity.TOP | Gravity.START;
        p.x = x;
        p.y = y;
        try {
            wm.addView(view, p);
            lp = p;
            v = view;
            on = true;
            last = "";
            return true;
        } catch (Throwable t) {
            lp = null;
            v = null;
            on = false;
            last = "加不上窗 " + t;
            return false;
        }
    }

    public static int x() {
        return lp == null ? 0 : lp.x;
    }

    public static int y() {
        return lp == null ? 0 : lp.y;
    }

    public static boolean isOn() {
        return on && v != null;
    }

    public static void move(int px, int py) {
        if (!on || wm == null || v == null || lp == null) {
            return;
        }
        lp.x = px;
        lp.y = py;
        try {
            wm.updateViewLayout(v, lp);
        } catch (Throwable t) {
        }
    }

    public static void show(boolean b) {
        if (v == null) {
            return;
        }
        try {
            v.setVisibility(b ? View.VISIBLE : View.GONE);
        } catch (Throwable t) {
        }
    }

    public static void remove() {
        if (wm != null && v != null) {
            try {
                wm.removeView(v);
            } catch (Throwable t) {
            }
        }
        on = false;
        v = null;
        lp = null;
    }

    static WindowManager pw;
    static View pv;

    public static boolean addPanel(Context c, View view) {
        removePanel();
        if (c == null || view == null) {
            return false;
        }
        try {
            pw = (WindowManager) c.getApplicationContext().getSystemService(Context.WINDOW_SERVICE);
        } catch (Throwable t) {
            pw = null;
        }
        if (pw == null) {
            return false;
        }
        WindowManager.LayoutParams p = new WindowManager.LayoutParams();
        if (Build.VERSION.SDK_INT >= 26) {
            p.type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        } else {
            p.type = WindowManager.LayoutParams.TYPE_PHONE;
        }
        p.format = PixelFormat.TRANSLUCENT;
        p.flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL;
        int sh = 800;
        try {
            android.util.DisplayMetrics dm = c.getResources().getDisplayMetrics();
            sh = dm.heightPixels;
        } catch (Throwable t0) {
        }
        p.width = -1;
        p.height = (int) (sh * 0.58f);
        p.gravity = Gravity.BOTTOM | Gravity.START;
        p.y = 0;
        try {
            pw.addView(view, p);
            pv = view;
            return true;
        } catch (Throwable t) {
            last = "面板加不上 " + t;
            pv = null;
            pw = null;
            return false;
        }
    }

    public static boolean panelOn() {
        return pv != null;
    }

    public static void removePanel() {
        if (pw != null && pv != null) {
            try {
                pw.removeView(pv);
            } catch (Throwable t) {
            }
        }
        pv = null;
        pw = null;
    }
}
package com.tyxy.ga;

import android.app.Activity;
import android.content.Context;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

public class Ball {

    static final Handler H = Work.H;

    static View view;
    static TextView label;
    static WindowManager wm;
    static WindowManager.LayoutParams wlp;
    static boolean on;
    static boolean deco;
    static String last = "";
    static String pkg = "";
    static long shownAt;
    static int ghostN;
    static java.lang.ref.WeakReference<Activity> host;
    static int lx;
    static int ly;
    static int tmpX = -1;
    static int tmpY = -1;
    static boolean dragging;
    static boolean moved;
    static boolean longFired;
    static View menu;
    static long menuAt;
    static boolean lifted;
    static boolean hiddenTmp;
    static Runnable longTask;
    static long lastTap;
    static long lastBeat;
    static String keyCache;

    public static void hook(final String p) {
        pkg = p;
        XC_MethodHook cb = new XC_MethodHook() {
            protected void afterHookedMethod(MethodHookParam param) {
                try {
                    Object o = null;
                    if (param.args != null) {
                        for (int i = 0; i < param.args.length; i++) {
                            if (param.args[i] instanceof Activity) {
                                o = param.args[i];
                                break;
                            }
                        }
                    }
                    if (o == null && param.thisObject instanceof Activity) {
                        o = param.thisObject;
                    }
                    if (o instanceof Activity) {
                        show((Activity) o, p);
                    }
                } catch (Throwable t) {
                    last = "回调 " + t;
                }
            }
        };
        try {
            XposedBridge.hookAllMethods(android.app.Instrumentation.class, "callActivityOnResume", cb);
        } catch (Throwable t) {
            last = "hookResume " + t;
            Boot.log(p, "ball hookInstrumentation fail " + t);
        }
        try {
            XposedBridge.hookAllMethods(Activity.class, "onResume", cb);
        } catch (Throwable t2) {
            last = "hookActivity " + t2;
            Boot.log(p, "ball hookActivity fail " + t2);
        }
        try {
            XposedBridge.hookAllMethods(Activity.class, "onCreate", cb);
        } catch (Throwable t3) {
            Boot.log(p, "ball hookCreate fail " + t3);
        }
        XC_MethodHook leave = new XC_MethodHook() {
            protected void afterHookedMethod(MethodHookParam param) {
                try {
                    Object o = param.thisObject instanceof Activity ? param.thisObject : null;
                    if (o == null && param.args != null) {
                        for (int i = 0; i < param.args.length; i++) {
                            if (param.args[i] instanceof Activity) {
                                o = param.args[i];
                                break;
                            }
                        }
                    }
                    if (!(o instanceof Activity)) {
                        return;
                    }
                    Activity h = host == null ? null : host.get();
                    if (h == o) {
                        try {
                            if (Panel.isOpen() && Panel.act() == o) {
                                Panel.close();
                            }
                        } catch (Throwable tp) {
                        }
                        hide();
                    }
                } catch (Throwable t) {
                }
            }
        };
        try {
            XposedBridge.hookAllMethods(Activity.class, "onStop", leave);
        } catch (Throwable t4) {
            Boot.log(p, "ball hookStop fail " + t4);
        }
        try {
            XposedBridge.hookAllMethods(Activity.class, "onDestroy", leave);
        } catch (Throwable t5) {
            Boot.log(p, "ball hookDestroy fail " + t5);
        }
        guard(p);
    }

    static java.lang.reflect.Method mCur;
    static java.lang.reflect.Field fActs;

    static Object topAct() {
        try {
            Class<?> at = Class.forName("android.app.ActivityThread");
            if (mCur == null) {
                mCur = at.getDeclaredMethod("currentActivityThread", new Class[0]);
                mCur.setAccessible(true);
            }
            Object th = mCur.invoke(null, new Object[0]);
            if (th == null) {
                return null;
            }
            if (fActs == null) {
                fActs = at.getDeclaredField("mActivities");
                fActs.setAccessible(true);
            }
            Object m = fActs.get(th);
            if (!(m instanceof java.util.Map)) {
                return null;
            }
            java.util.Map<?, ?> mp = (java.util.Map<?, ?>) m;
            Object best = null;
            for (java.util.Iterator<?> it = mp.values().iterator(); it.hasNext(); ) {
                Object rec = it.next();
                if (rec == null) {
                    continue;
                }
                try {
                    java.lang.reflect.Field fa = rec.getClass().getDeclaredField("activity");
                    fa.setAccessible(true);
                    Object v = fa.get(rec);
                    if (v instanceof Activity) {
                        Activity ac = (Activity) v;
                        if (ac.isFinishing()) {
                            continue;
                        }
                        boolean paused = false;
                        try {
                            java.lang.reflect.Field fp = rec.getClass().getDeclaredField("paused");
                            fp.setAccessible(true);
                            paused = fp.getBoolean(rec);
                        } catch (Throwable tp) {
                            paused = false;
                        }
                        if (!paused) {
                            return ac;
                        }
                        best = ac;
                    }
                } catch (Throwable t) {
                }
            }
            return best;
        } catch (Throwable t) {
            return null;
        }
    }

    static Activity topResumed() {
        try {
            Class<?> at = Class.forName("android.app.ActivityThread");
            Object th = at.getDeclaredMethod("currentActivityThread", new Class[0]).invoke(null);
            if (th == null) {
                return null;
            }
            java.lang.reflect.Field f = at.getDeclaredField("mActivities");
            f.setAccessible(true);
            Object m = f.get(th);
            if (!(m instanceof java.util.Map)) {
                return null;
            }
            java.util.Map<?, ?> mp = (java.util.Map<?, ?>) m;
            for (Object rec : mp.values()) {
                try {
                    java.lang.reflect.Field fa = rec.getClass().getDeclaredField("activity");
                    fa.setAccessible(true);
                    Object v = fa.get(rec);
                    if (!(v instanceof Activity)) {
                        continue;
                    }
                    Activity ac = (Activity) v;
                    if (ac.isFinishing()) {
                        continue;
                    }
                    boolean paused = false;
                    try {
                        java.lang.reflect.Field fp = rec.getClass().getDeclaredField("paused");
                        fp.setAccessible(true);
                        paused = fp.getBoolean(rec);
                    } catch (Throwable tp) {
                        paused = false;
                    }
                    if (!paused) {
                        return ac;
                    }
                } catch (Throwable t) {
                }
            }
            return null;
        } catch (Throwable t) {
            return null;
        }
    }

    static void probe(final String p) {
        H.postDelayed(new Runnable() {
            public void run() {
                try {
                    Activity o = topResumed();
                    if (o != null) {
                        show(o, p);
                    }
                } catch (Throwable t) {
                    last = "探测 " + t;
                }
            }
        }, 260);
    }

    static void guard(final String p) {
        H.postDelayed(new Runnable() {
            int n;

            public void run() {
                n++;
                try {
                    if (!on && !hiddenTmp) {
                        probe(p);
                    }
                    if (on) {
                        keep();
                        H.postDelayed(this, 3000);
                        return;
                    }
                    if (n < 150) {
                        H.postDelayed(this, 2000);
                    } else {
                        Boot.log(p, "ball guard give up " + last);
                    }
                } catch (Throwable t) {
                    last = "guard " + t;
                }
            }
        }, 900);
    }

    static boolean want(Activity a) {
        try {
            if (!Cfg.enabled) {
                return false;
            }
            if ("0".equals(Cfg.get("ball", "1"))) {
                return false;
            }
            if (hiddenTmp) {
                return false;
            }
            if ("com.tyxy.ga".equals(a.getPackageName())) {
                return false;
            }
            if (!Scope.allowed(a.getPackageName())) {
                return false;
            }
            String self = Env.selfPkg();
            boolean guest = !"com.tyxy.ga".equals(a.getPackageName());
            if (guest && self != null && !"com.tyxy.ga".equals(self) && Seed.hidden()) {
                return false;
            }
            return true;
        } catch (Throwable t) {
            return true;
        }
    }

    static int dp(int v) {
        try {
            float d;
            Activity a = act();
            if (a != null) {
                d = a.getResources().getDisplayMetrics().density;
            } else {
                d = android.content.res.Resources.getSystem().getDisplayMetrics().density;
            }
            if (d <= 0f) {
                d = 3f;
            }
            return (int) (v * d + 0.5f);
        } catch (Throwable t) {
            return v * 3;
        }
    }

    static Activity act() {
        try {
            return Panel.act();
        } catch (Throwable t) {
            return null;
        }
    }

    static Activity cur() {
        if (host != null) {
            Activity a = host.get();
            if (a != null && !a.isFinishing()) {
                return a;
            }
        }
        Object o = topAct();
        if (o instanceof Activity) {
            return (Activity) o;
        }
        return act();
    }

    static int sz() {
        int v = 46;
        try {
            v = Cfg.getInt("ballsize", 46);
        } catch (Throwable t) {
            v = 46;
        }
        if (v < 36) {
            v = 36;
        }
        if (v > 76) {
            v = 76;
        }
        return dp(v);
    }

    static float alphaF() {
        int v = 95;
        try {
            v = Cfg.getInt("ballalpha", 95);
        } catch (Throwable t) {
            v = 95;
        }
        if (v < 35) {
            v = 35;
        }
        if (v > 100) {
            v = 100;
        }
        return v / 100f;
    }

    static boolean snapOn() {
        try {
            return !"0".equals(Cfg.get("ballsnap", "1"));
        } catch (Throwable t) {
            return true;
        }
    }

    static int[] size(Activity a) {
        int w = 0;
        int h = 0;
        try {
            android.util.DisplayMetrics dm = a.getResources().getDisplayMetrics();
            w = dm.widthPixels;
            h = dm.heightPixels;
        } catch (Throwable t) {
            w = 1080;
            h = 1920;
        }
        if (w <= 0) {
            w = 1080;
        }
        if (h <= 0) {
            h = 1920;
        }
        return new int[]{w, h};
    }

    static int clampX(Activity a, int v) {
        int[] wh = size(a);
        int s = sz();
        if (v < 0) {
            v = 0;
        }
        if (v > wh[0] - s) {
            v = wh[0] - s;
        }
        return v;
    }

    static int clampY(Activity a, int v) {
        int[] wh = size(a);
        int s = sz();
        if (v < dp(24)) {
            v = dp(24);
        }
        if (v > wh[1] - s - dp(12)) {
            v = wh[1] - s - dp(12);
        }
        return v;
    }

    static void show(final Activity a, final String p) {
        if (a == null || hiddenTmp) {
            return;
        }
        try {
            if (a.isFinishing()) {
                return;
            }
        } catch (Throwable t) {
        }
        if (!want(a)) {
            return;
        }
        try {
            if (lifted && !Panel.isOpen()) {
                back();
            }
        } catch (Throwable tl) {
        }
        if (on && view != null) {
            boolean alive = false;
            try {
                alive = view.isAttachedToWindow();
            } catch (Throwable t) {
                alive = false;
            }
            if (alive && deco) {
                Activity h0 = host == null ? null : host.get();
                if (h0 != a) {
                    alive = false;
                }
            }
            if (alive) {
                try {
                    if (view.getVisibility() != View.VISIBLE) {
                        view.setVisibility(View.VISIBLE);
                    }
                    view.bringToFront();
                } catch (Throwable t) {
                }
                return;
            }
            hide();
        }
        try {
            add(a);
        } catch (Throwable t) {
            last = "建球 " + t;
            Boot.log(p, "ball add fail " + t);
        }
    }

    static TextView build(final Activity a) {
        TextView b = new TextView(a.getApplicationContext());
        b.setText("蜥");
        b.setTextColor(0xFF06231B);
        b.setTextSize(Cfg.getInt("ballsize", 46) >= 56 ? 17 : 15);
        b.setGravity(Gravity.CENTER);
        b.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        b.setBackground(round(Panel.isOpen() ? 0xFFF0A24C : 0xFF4CE0B3));
        b.setAlpha(alphaF());
        b.setElevation(dp(8));
        return b;
    }

    static GradientDrawable round(int color) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        g.setStroke(dp(2), 0xCC000000);
        return g;
    }

    static void add(final Activity a) {
        int s = sz();
        int x0 = Cfg.getInt("bx", -1);
        int y0 = Cfg.getInt("by", -1);
        int[] wh = size(a);
        if (x0 < 0 || x0 > wh[0] - s) {
            x0 = dp(8);
        }
        if (y0 < 0 || y0 > wh[1] - s) {
            y0 = (int) (wh[1] * 0.55f);
        }
        lx = x0;
        ly = y0;
        final TextView b = build(a);
        b.setOnTouchListener(new View.OnTouchListener() {
            float rx;
            float ry;
            int sx;
            int sy;
            long t0;

            public boolean onTouch(View v, MotionEvent e) {
                int ac = e.getActionMasked();
                if (ac == MotionEvent.ACTION_DOWN) {
                    closeMenu();
                    rx = e.getRawX();
                    ry = e.getRawY();
                    sx = lx;
                    sy = ly;
                    t0 = System.currentTimeMillis();
                    moved = false;
                    longFired = false;
                    dragging = true;
                    b.setAlpha(alphaF() * 0.7f);
                    try {
                        b.setScaleX(1.06f);
                        b.setScaleY(1.06f);
                    } catch (Throwable t) {
                    }
                    if (longTask != null) {
                        H.removeCallbacks(longTask);
                        longTask = null;
                    }
                    return true;
                }
                if (ac == MotionEvent.ACTION_MOVE) {
                    int dx = (int) (e.getRawX() - rx);
                    int dy = (int) (e.getRawY() - ry);
                    if (!moved && (Math.abs(dx) > dp(6) || Math.abs(dy) > dp(6))) {
                        moved = true;
                        if (longTask != null) {
                            H.removeCallbacks(longTask);
                        }
                    }
                    if (moved) {
                        int nx = clampX(a, sx + dx);
                        int ny = clampY(a, sy + dy);
                        drag(nx, ny, nx - sx, ny - sy);
                    }
                    return true;
                }
                if (ac == MotionEvent.ACTION_UP || ac == MotionEvent.ACTION_CANCEL) {
                    dragging = false;
                    if (longTask != null) {
                        H.removeCallbacks(longTask);
                    }
                    b.setAlpha(alphaF());
                    try {
                        b.setScaleX(1f);
                        b.setScaleY(1f);
                    } catch (Throwable t) {
                    }
                    if (longFired) {
                        longFired = false;
                        return true;
                    }
                    if (moved) {
                        moved = false;
                        snapDone(a);
                        Cfg.put("bx", String.valueOf(lx));
                        Cfg.put("by", String.valueOf(ly));
                        return true;
                    }
                    if (ac == MotionEvent.ACTION_UP) {
                        long now = System.currentTimeMillis();
                        if (now - lastTap > 220) {
                            lastTap = now;
                            tap();
                        }
                    }
                    return true;
                }
                return false;
            }
        });
        boolean box = false;
        try {
            box = !preferOverlay(a);
        } catch (Throwable tb) {
            box = false;
        }
        boolean first = box ? decoAdd(a, b, s, x0, y0) : overlay(a, b, s, x0, y0);
        if (first) {
            view = b;
            label = b;
            on = true;
            deco = box;
            host = new java.lang.ref.WeakReference<Activity>(a);
            shownAt = System.currentTimeMillis();
            try {
                Panel.hideWinBall();
            } catch (Throwable t) {
            }
            Boot.log(pkg, "ball " + (box ? "deco" : "overlay") + " ok " + x0 + "," + y0);
            sync();
            return;
        }
        if (box ? overlay(a, b, s, x0, y0) : decoAdd(a, b, s, x0, y0)) {
            view = b;
            label = b;
            on = true;
            deco = !box;
            host = new java.lang.ref.WeakReference<Activity>(a);
            shownAt = System.currentTimeMillis();
            try {
                Panel.hideWinBall();
            } catch (Throwable t) {
            }
            Boot.log(pkg, "ball " + (box ? "overlay" : "deco") + " ok " + x0 + "," + y0);
            sync();
            return;
        }
        Boot.log(pkg, "ball all fail " + last);
    }

    static boolean preferOverlay(Activity a) {
        try {
            String m = Cfg.get("sysmode", "auto");
            if ("sys".equals(m)) {
                return true;
            }
            if ("window".equals(m)) {
                return false;
            }
            if (Mode.isAble(a) || Mode.isBox(a)) {
                return false;
            }
            return Mode.isFull(a);
        } catch (Throwable t) {
            return false;
        }
    }

    static int idleN;
    static boolean resProven;

    static void keep() {
        try {
            if (on && view != null) {
                boolean att = false;
                try {
                    att = view.isAttachedToWindow();
                } catch (Throwable tg) {
                    att = false;
                }
                if (att) {
                    ghostN = 0;
                } else {
                    ghostN++;
                    if (ghostN >= 2) {
                        ghostN = 0;
                        Activity g = cur();
                        hide();
                        if (g != null) {
                            show(g, pkg);
                        }
                    }
                }
            }
            if (host != null && view != null) {
                Activity h = host.get();
                if (h == null || h.isFinishing()) {
                    hide();
                    return;
                }
                Activity now = cur();
                if (!deco && now != null && now != h) {
                    hide();
                    return;
                }
            }
            if (lifted && view != null && !Panel.isOpen()) {
                back();
            }
            if (menu != null && menuAt > 0 && System.currentTimeMillis() - menuAt > 90000) {
                closeMenu();
            }
            if (view == null || dragging || !view.isAttachedToWindow()) {
                return;
            }
            try {
                Activity res = topResumed();
                if (res != null) {
                    resProven = true;
                    idleN = 0;
                } else if (resProven) {
                    idleN++;
                    if (idleN >= 8) {
                        idleN = 0;
                        hide();
                        return;
                    }
                }
            } catch (Throwable ti) {
            }
            Activity a = cur();
            if (a == null) {
                return;
            }
            int[] wh = size(a);
            int s = sz();
            boolean fix = false;
            if (lx > wh[0] - s) {
                lx = wh[0] - s;
                fix = true;
            }
            if (ly > wh[1] - s) {
                ly = wh[1] - s;
                fix = true;
            }
            if (fix && deco) {
                FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) view.getLayoutParams();
                p.leftMargin = lx;
                p.topMargin = ly;
                view.setLayoutParams(p);
            }
            if (deco && !lifted) {
                try {
                    android.view.ViewParent vp = view.getParent();
                    if (vp instanceof FrameLayout) {
                        FrameLayout fg = (FrameLayout) vp;
                        int cn = fg.getChildCount();
                        if (cn > 0 && fg.getChildAt(cn - 1) != view) {
                            view.bringToFront();
                        }
                    }
                } catch (Throwable tb) {
                }
            }
            long now = System.currentTimeMillis();
            if (now - lastBeat > 12000) {
                lastBeat = now;
                try {
                    Cfg.save("inj_ball.ts", String.valueOf(now));
                } catch (Throwable t) {
                }
            }
        } catch (Throwable t) {
        }
    }

    static String keyNow() {
        return Cfg.get("ballsize", "46") + "/" + Cfg.get("ballalpha", "95") + "/"
                + Cfg.get("sysmode", "auto") + "/" + Cfg.get("ball", "1") + "/"
                + Cfg.get("ballsnap", "1") + "/" + Cfg.get("runmode", "") + "/"
                + Cfg.get("enabled", "1");
    }

    static void refresh() {
        try {
            String k = keyNow();
            if (k.equals(keyCache)) {
                return;
            }
            keyCache = k;
            if (view == null) {
                return;
            }
            Activity a = cur();
            hide();
            if (a != null) {
                show(a, pkg);
            }
        } catch (Throwable t) {
        }
    }

    static void drag(int nx, int ny, int dx, int dy) {
        lx = nx;
        ly = ny;
        if (!deco) {
            move(nx, ny);
            return;
        }
        try {
            view.setTranslationX(dx);
            view.setTranslationY(dy);
        } catch (Throwable t) {
        }
    }

    static void snapDone(Activity a) {
        int s = sz();
        int[] wh = size(a);
        try {
            if (Panel.isOpen()) {
                int top = (int) (wh[1] * 0.36f) - s;
                if (ly > top) {
                    ly = dp(24);
                }
            }
        } catch (Throwable t) {
        }
        int nx = lx;
        if (snapOn()) {
            nx = (lx + s / 2 < wh[0] / 2) ? 0 : (wh[0] - s);
        }
        lx = nx;
        if (deco) {
            try {
                FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) view.getLayoutParams();
                p.leftMargin = lx;
                p.topMargin = ly;
                view.setLayoutParams(p);
                view.setTranslationX(0f);
                view.setTranslationY(0f);
            } catch (Throwable t) {
            }
            return;
        }
        move(lx, ly);
    }

    static boolean overlay(Activity a, View b, int s, int x, int y) {
        try {
            wm = (WindowManager) a.getApplicationContext().getSystemService(Context.WINDOW_SERVICE);
        } catch (Throwable t) {
            wm = null;
        }
        if (wm == null) {
            last = "没有 WindowManager";
            return false;
        }
        WindowManager.LayoutParams p = new WindowManager.LayoutParams();
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                p.type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
            } else {
                p.type = WindowManager.LayoutParams.TYPE_PHONE;
            }
        } catch (Throwable t) {
            p.type = 2002;
        }
        p.format = PixelFormat.TRANSLUCENT;
        p.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;
        p.width = s;
        p.height = s;
        p.gravity = Gravity.TOP | Gravity.START;
        p.x = x;
        p.y = y;
        try {
            wm.addView(b, p);
            wlp = p;
            return true;
        } catch (Throwable t) {
            last = "系统窗 " + t;
            return false;
        }
    }

    static boolean decoAdd(Activity a, View b, int s, int x, int y) {
        try {
            ViewGroup d = (ViewGroup) a.getWindow().getDecorView();
            FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(s, s);
            p.leftMargin = x;
            p.topMargin = y;
            d.addView(b, p);
            return true;
        } catch (Throwable t) {
            last = "窗口内 " + t;
            return false;
        }
    }

    static void move(int x, int y) {
        if (wlp == null || wm == null || view == null) {
            return;
        }
        lx = x;
        ly = y;
        wlp.x = x;
        wlp.y = y;
        try {
            wm.updateViewLayout(view, wlp);
        } catch (Throwable t) {
        }
    }

    static void tap() {
        try {
            closeMenu();
            boolean zombie = false;
            try {
                zombie = view == null || !view.isAttachedToWindow();
            } catch (Throwable tz) {
                zombie = true;
            }
            if (zombie) {
                last = "点球：球是僵尸态，已重建";
                hide();
                Activity tz2 = cur();
                if (tz2 != null) {
                    show(tz2, pkg);
                }
            }
            if (host != null && host.get() == null) {
                hide();
                Activity t0 = cur();
                if (t0 != null) {
                    show(t0, pkg);
                }
                return;
            }
            Activity a = cur();
            if (a != null && Panel.act() != a) {
                Panel.attach(a);
            }
            boolean was = Panel.isOpen();
            Panel.toggle();
            if (!was && !Panel.isOpen()) {
                Panel.toast("面板没起来，点设置页「球去哪了」看一眼");
            }
            front();
            sync();
            if (Panel.isOpen() && !"1".equals(Cfg.get("ball_tip", "0"))) {
                Cfg.put("ball_tip", "1");
                Panel.toast("再点一次球、点「收起」、或按返回键都能收起面板");
            }
        } catch (Throwable t) {
            last = "点球 " + t;
            try {
                Boot.log(pkg, "ball tap fail " + t);
            } catch (Throwable t2) {
            }
        }
    }

    static void sync() {
        try {
            if (label == null) {
                return;
            }
            label.setText("蜥");
            label.setBackground(round(0xFF4CE0B3));
            label.setAlpha(alphaF());
            if (view != null) {
                FrameLayout.LayoutParams p = null;
                try {
                    p = (FrameLayout.LayoutParams) view.getLayoutParams();
                } catch (Throwable t) {
                    p = null;
                }
                if (p != null) {
                    int s = sz();
                    if (p.width != s || p.height != s) {
                        p.width = s;
                        p.height = s;
                        view.setLayoutParams(p);
                    }
                }
            }
        } catch (Throwable t) {
        }
    }

    static void front() {
        try {
            if (view != null && view.getParent() != null) {
                view.bringToFront();
            }
        } catch (Throwable t) {
        }
    }

    static void lift() {
        if (!on || view == null) {
            return;
        }
        try {
            if (lifted) {
                return;
            }
            lifted = true;
            tmpX = lx;
            tmpY = ly;
            front();
            sync();
        } catch (Throwable t) {
        }
    }

    static void back() {
        if (!lifted) {
            return;
        }
        lifted = false;
        try {
            front();
            sync();
        } catch (Throwable t) {
        }
    }

    static void openMenu() {
        final Activity a = cur();
        if (a == null) {
            return;
        }
        closeMenu();
        try {
            ViewGroup d = (ViewGroup) a.getWindow().getDecorView();
            FrameLayout m = new FrameLayout(a);
            View mk = new View(a);
            m.addView(mk, new FrameLayout.LayoutParams(-1, -1));
            mk.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    closeMenu();
                }
            });
            LinearLayout box = new LinearLayout(a);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setBackground(card(0xF20E1519, 14, 0xFF2C3A42));
            box.setPadding(dp(8), dp(8), dp(8), dp(8));
            TextView t1 = item(a, Panel.isOpen() ? "收起面板" : "打开面板");
            t1.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    closeMenu();
                    tap();
                }
            });
            box.addView(t1);
            TextView t2 = item(a, "藏 30 秒");
            t2.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    closeMenu();
                    hideTmp(30);
                }
            });
            box.addView(t2);
            TextView t3 = item(a, "换个大小");
            t3.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    closeMenu();
                    cycleSize();
                }
            });
            box.addView(t3);
            TextView t4 = item(a, "透明一点");
            t4.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    closeMenu();
                    cycleAlpha();
                }
            });
            box.addView(t4);
            TextView t5 = item(a, "回原位");
            t5.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    closeMenu();
                    reset();
                }
            });
            box.addView(t5);
            FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(dp(112), -2);
            int[] wh = size(a);
            int bw = dp(112);
            if (lx + sz() / 2 < wh[0] / 2) {
                bp.leftMargin = Math.min(wh[0] - bw - dp(4), lx + sz() + dp(6));
            } else {
                bp.leftMargin = Math.max(dp(4), lx - bw - dp(6));
            }
            bp.topMargin = Math.max(dp(20), Math.min(wh[1] - dp(230), ly));
            m.addView(box, bp);
            d.addView(m, new FrameLayout.LayoutParams(-1, -1));
            menu = m;
            menuAt = System.currentTimeMillis();
            front();
            Boot.log(pkg, "ball menu open");
        } catch (Throwable t) {
            last = "菜单 " + t;
        }
    }

    static GradientDrawable card(int color, int r, int stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(r));
        g.setStroke(dp(1), stroke);
        return g;
    }

    static TextView item(Activity a, String s) {
        TextView v = new TextView(a);
        v.setText(s);
        v.setTextSize(12);
        v.setTextColor(0xFFD8E6EE);
        v.setGravity(Gravity.CENTER_VERTICAL);
        v.setPadding(dp(6), dp(9), dp(6), dp(9));
        v.setSingleLine(true);
        return v;
    }

    static void closeMenu() {
        menuAt = 0;
        if (menu == null) {
            return;
        }
        try {
            ViewGroup p = (ViewGroup) menu.getParent();
            if (p != null) {
                p.removeView(menu);
            }
        } catch (Throwable t) {
        }
        menu = null;
        front();
    }

    static boolean menuOn() {
        return menu != null;
    }

    static void cycleSize() {
        int v = Cfg.getInt("ballsize", 46);
        int n = v >= 64 ? 40 : (v >= 54 ? 64 : (v >= 46 ? 54 : 46));
        Cfg.put("ballsize", String.valueOf(n));
        rebuild("大小 " + n);
    }

    static void cycleAlpha() {
        int v = Cfg.getInt("ballalpha", 95);
        int n = v >= 95 ? 78 : (v >= 78 ? 58 : 95);
        Cfg.put("ballalpha", String.valueOf(n));
        if (label != null) {
            label.setAlpha(alphaF());
        }
        Panel.toast("球透明度 " + n + "%");
    }

    static void rebuild(String why) {
        try {
            Panel.toast("球：" + why);
            hide();
            probe(pkg);
        } catch (Throwable t) {
        }
    }

    static void hideTmp(int sec) {
        hiddenTmp = true;
        hide();
        Panel.toast("球藏 " + sec + " 秒");
        H.postDelayed(new Runnable() {
            public void run() {
                try {
                    hiddenTmp = false;
                    probe(pkg);
                } catch (Throwable t) {
                }
            }
        }, sec * 1000L);
    }

    static void reset() {
        Cfg.put("bx", "-1");
        Cfg.put("by", "-1");
        rebuild("回原位");
    }

    public static boolean installed() {
        return pkg != null && pkg.length() > 0;
    }

    public static void hide() {
        closeMenu();
        try {
            if (wm != null && view != null) {
                wm.removeView(view);
            }
        } catch (Throwable t) {
            try {
                if (view != null) {
                    view.setVisibility(View.GONE);
                }
            } catch (Throwable t1) {
            }
            last = "球移除失败 " + t;
        }
        wm = null;
        if (deco && view != null) {
            try {
                ViewGroup p = view.getParent() instanceof ViewGroup ? (ViewGroup) view.getParent() : null;
                if (p != null) {
                    p.removeView(view);
                    p.postInvalidate();
                }
            } catch (Throwable t2) {
                try {
                    view.setVisibility(View.GONE);
                } catch (Throwable t3) {
                }
            }
        }
        view = null;
        label = null;
        wlp = null;
        on = false;
        deco = false;
        host = null;
        lifted = false;
    }

    public static String state() {
        return "ball on=" + on + " deco=" + deco + " x=" + lx + " y=" + ly + " last=" + last;
    }
}
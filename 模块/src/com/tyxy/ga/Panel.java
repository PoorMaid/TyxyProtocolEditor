package com.tyxy.ga;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.webkit.WebView;

import java.io.File;
import java.util.ArrayList;

public class Panel {

    static int ACC = 0xFF4CE0B3;
    static int TXT = 0xFFE9F2F8;
    static int SUB = 0xFF93A9BA;
    static int WARN = 0xFFFFD36E;
    static int BGC = 0xF40A1016;
    static int DIM = 0xFF16232E;
    static int LINE = 0xFF23323E;

    static Activity act;
    static ViewGroup dec;
    static FrameLayout wrap;
    static TextView ball;
    static LinearLayout sheet;
    static LinearLayout body;
    static ScrollView scroll;
    static final int[] scrollY = new int[24];
    static int lastTab = -1;
    static LinearLayout tabBar2;
    static LinearLayout tabBar;
    static TextView head;
    static TextView foot;
    static boolean open;
    static int tab = 0;
    static boolean rec;
    static View recView;
    static String memTags = "";
    static TextView homeLog;
    static boolean tickOn;
    static boolean scriptTickOn;
    static TextView scriptLog;
    static TextView termLog;
    static EditText termIn;
    static ScrollView termSv;
    static boolean termTickOn;
    static boolean termFollow = true;
    static boolean termTouch = false;
    static boolean termManual = false;
    static final Handler H = Work.H;
    static final StringBuilder logs = new StringBuilder();

    static EditText memV;
    static EditText memB;
    static EditText code;
    static EditText offX;
    static EditText offY;
    static EditText jit;
    static EditText rp;
    static EditText spd;

    static final String[] TN = {"首页", "内存", "数据", "文本", "状态", "脚本", "动作", "进程", "编辑", "资源", "钩子", "预设", "工具", "网络", "浏览", "触发", "总览", "净化", "文件", "脚本集", "MCP", "注入", "AI"};
    static final int T_HOME = 0;
    static final int T_MEM = 1;
    static final int T_BROWSE = 2;
    static final int T_TXT = 3;
    static final int T_STATUS = 4;
    static final int T_SCRIPT = 5;
    static final int T_AUTO = 6;
    static final int T_PROC = 7;
    static final int T_EDIT = 8;
    static final int T_RES = 9;
    static final int T_HOOK = 10;
    static final int T_PRE = 11;
    static final int T_TOOL = 12;
    static final int T_NET = 13;
    static final int T_TREE = 14;
    static final int T_TRIG = 15;
    static final int T_DESK = 16;
    static final int T_PUR = 17;
    static final int T_FS = 18;
    static final int T_PACK = 19;
    static final int T_MCP = 20;
    static final int T_DIAG = 21;
    static final int T_AI = 22;
    static boolean loopOn;
    static int loopMs = 1500;
    static EditText colorIn;
    static EditText tolIn;
    static EditText stepIn;
    static TextView hkLog;
    static EditText hkText;
    static String aiDraft = "";
    static EditText aiInput;
    static LinearLayout aiMsgBox;
    static String hookDraft;
    static int mode;
    static EditText memP;
    static EditText memC;
    static EditText brAddr;
    static TextView hexView;

    public static void attachDelay(final Activity a) {
        if (a == null) {
            return;
        }
        int d = Cfg.delay;
        if (d <= 0) {
            attach(a);
            return;
        }
        try {
            a.getWindow().getDecorView().postDelayed(new Runnable() {
                public void run() {
                    try {
                        if (!a.isFinishing()) {
                            attach(a);
                        }
                    } catch (Throwable t) {
                    }
                }
            }, d);
        } catch (Throwable t) {
            attach(a);
        }
    }

    public static void attach(Activity a) {
        if (a == null) {
            return;
        }
        try {
            Theme.load();
            Theme.apply();
            Work.loadLevel();
            Mem.loadLevel();
        } catch (Throwable tt) {
        }
        Activity base = a;
        if (floating(a)) {
            Activity b = null;
            try {
                b = baseRef == null ? null : baseRef.get();
            } catch (Throwable t) {
                b = null;
            }
            if (b != null && b != a && !b.isFinishing()) {
                base = b;
            }
        } else {
            baseRef = new java.lang.ref.WeakReference<Activity>(a);
        }
        ViewGroup d = null;
        try {
            d = (ViewGroup) base.getWindow().getDecorView();
            if (base != a && (d == null || !d.isShown())) {
                d = null;
            }
        } catch (Throwable t) {
            d = null;
        }
        if (d == null && base != a) {
            base = a;
            try {
                d = (ViewGroup) a.getWindow().getDecorView();
            } catch (Throwable t) {
                return;
            }
        }
        if (d == null) {
            return;
        }
        if (wrap != null && wrap.getParent() == d && act == a && ball != null) {
            Touch.bind(d);
            return;
        }
        try {
            if (wrap != null && wrap.getParent() != null) {
                ((ViewGroup) wrap.getParent()).removeView(wrap);
            }
        } catch (Throwable t) {
        }
        act = a;
        dec = d;
        Touch.load();
        open = false;
        dropPanel();
        tickOn = false;
        scriptTickOn = false;
        termTickOn = false;
        termFollow = true;
        termTouch = false;
        termManual = false;
        sheet = null;
        body = null;
        ball = null;
        try {
            if (!Scope.allowed(a.getPackageName())) {
                return;
            }
        } catch (Throwable tsc) {
        }
        memV = null;
        memB = null;
        if (code != null) {
            Cfg.scriptText = code.getText().toString();
        }
        colorIn = null;
        tolIn = null;
        stepIn = null;
        hkLog = null;
        code = null;
        boolean wasOpen = open;
        loadUi();
        loadLock();
        Touch.bind(d);
        try {
            Esp.attach(a);
        } catch (Throwable te0) {
        }
        try {
            autoPacks();
        } catch (Throwable tp0) {
        }
        FrameLayout nw = null;
        if (wrap != null) {
            try {
                android.view.ViewParent pp = wrap.getParent();
                if (pp instanceof ViewGroup) {
                    ((ViewGroup) pp).removeView(wrap);
                }
            } catch (Throwable t) {
            }
            if (wrap.getParent() == null) {
                nw = wrap;
            } else {
                return;
            }
        }
        if (nw == null) {
            nw = new FrameLayout(a);
        }
        nw.removeAllViews();
        nw.setClipChildren(false);
        wrap = nw;
        nw.setOnClickListener(null);
        nw.setOnTouchListener(null);
        nw.setClickable(false);
        nw.setLongClickable(false);
        nw.setFocusable(false);
        nw.setFocusableInTouchMode(false);
        nw.setBackground(null);
        try {
            d.addView(wrap, new FrameLayout.LayoutParams(-1, dp(480), Gravity.BOTTOM));
        } catch (Throwable t) {
            return;
        }
        try {
            Win.remountAll();
        } catch (Throwable tw) {
        }
        boolean guest = false;
        try {
            guest = !a.getPackageName().equals(Env.selfPkg());
        } catch (Throwable tg) {
            guest = false;
        }
        if (!(Seed.hidden() && guest)) {
            try {
                buildBall();
            } catch (Throwable tb) {
                log("球建失败 " + tb);
            }
            try {
                sysBall(a);
            } catch (Throwable ts) {
                log("系统球失败 " + ts);
            }
            startKeeper();
            log("球态 " + ballDiag());
        } else {
            log("跳过球：脚本集隐藏宿主");
        }
        if (wasOpen) {
            H.postDelayed(new Runnable() {
                public void run() {
                    try {
                        if (act != null && !act.isFinishing() && !open) {
                            show0();
                        }
                    } catch (Throwable t) {
                    }
                }
            }, 60);
        }
        if (Guide.shouldAuto(a)) {
            H.postDelayed(new Runnable() {
                public void run() {
                    try {
                        if (act != null && !act.isFinishing()) {
                            Guide.show(act);
                        }
                    } catch (Throwable t) {
                    }
                }
            }, 1200);
        }
        try {
            Pick.loadWords(a);
        } catch (Throwable t) {
        }
        try {
            int ln = Lock.applyLive(a);
            if (ln > 0) {
                log("恢复快捷锁 " + ln + " 条");
            }
        } catch (Throwable t) {
        }
        try {
            Ball.front();
            Ball.sync();
        } catch (Throwable tbf) {
        }
        log("挂载 " + a.getPackageName());
        if (always) {
            startKeeper();
            H.postDelayed(new Runnable() {
                public void run() {
                    try {
                        keepBall();
                    } catch (Throwable t) {
                        Crash.note("keepBall 异常：" + t.getMessage());
                    }
                }
            }, 600);
        }
        WebKit.start();
        startGuard();
        try {
            Cfg.load(a.getApplicationContext());
        } catch (Throwable t) {
        }
        if (Cfg.autostart && !Vm.running) {
            String s = Cfg.scriptText;
            if (s != null && s.trim().length() > 0) {
                Vm.run(s, a);
            }
        }
    }

    static java.lang.ref.WeakReference<Activity> baseRef;

    static boolean dlgOn;

    static boolean floating(Activity a) {
        try {
            android.util.TypedValue tv = new android.util.TypedValue();
            if (a.getTheme().resolveAttribute(android.R.attr.windowIsFloating, tv, true) && tv.data != 0) {
                return true;
            }
        } catch (Throwable t) {
        }
        try {
            android.view.WindowManager.LayoutParams lp = a.getWindow().getAttributes();
            if (lp != null && lp.width == ViewGroup.LayoutParams.WRAP_CONTENT) {
                return true;
            }
        } catch (Throwable t) {
        }
        return false;
    }

    public static void onDialog(boolean show) {
        dlgOn = show;
        if (show) {
            try {
                if (open) {
                    close();
                }
            } catch (Throwable t) {
            }
            return;
        }
        try {
            reglue();
        } catch (Throwable t) {
        }
    }

    static void reglue() {
        if (wrap == null || act == null) {
            return;
        }
        ViewGroup dd = null;
        try {
            dd = (ViewGroup) act.getWindow().getDecorView();
        } catch (Throwable t) {
            dd = null;
        }
        if (dd == null) {
            return;
        }
        if (wrap.getParent() == dd) {
            return;
        }
        try {
            android.view.ViewParent pp = wrap.getParent();
            if (pp instanceof ViewGroup) {
                ((ViewGroup) pp).removeView(wrap);
            }
        } catch (Throwable t) {
        }
        if (wrap.getParent() != null) {
            return;
        }
        try {
            dd.addView(wrap, new FrameLayout.LayoutParams(-1, -1));
            dec = dd;
            Touch.bind(dd);
            if (ball != null) {
                styleBall();
            }
        } catch (Throwable t) {
        }
    }

    static TextView sball;
    static boolean sysOn;
    static boolean posPending;

    static void saveSysPos() {
        if (posPending) {
            return;
        }
        posPending = true;
        H.postDelayed(new Runnable() {
            public void run() {
                posPending = false;
                try {
                    Cfg.put("sysx", String.valueOf(Overlay.x()));
                    Cfg.put("sysy", String.valueOf(Overlay.y()));
                } catch (Throwable t) {
                }
            }
        }, 1200);
    }

    static long lastShow;

    public static void sysVisible(boolean b) {
        if (!sysOn) {
            return;
        }
        if (b) {
            lastShow = System.currentTimeMillis();
            Overlay.show(true);
            return;
        }
        final long t0 = System.currentTimeMillis();
        H.postDelayed(new Runnable() {
            public void run() {
                try {
                    if (System.currentTimeMillis() - lastShow > 700) {
                        Overlay.show(false);
                    }
                } catch (Throwable t) {
                }
            }
        }, 900);
    }

    static boolean inBox(Context c) {
        try {
            String v = Cfg.get("runmode", "");
            if ("box".equals(v)) {
                return true;
            }
            if ("full".equals(v)) {
                return false;
            }
        } catch (Throwable t) {
        }
        try {
            String cl = Env.cmdline().toLowerCase(java.util.Locale.US);
            if (cl.indexOf("blackbox") >= 0 || cl.indexOf("niunaijun") >= 0) {
                return true;
            }
        } catch (Throwable t2) {
        }
        try {
            if (c != null) {
                String p = c.getPackageName();
                String host = c.getPackageManager().getNameForUid(android.os.Process.myUid());
                if (host != null && host.length() > 0 && !host.equals(p)) {
                    String low = host.toLowerCase(java.util.Locale.US);
                    if (low.indexOf("blackbox") >= 0 || low.indexOf("tyxy") >= 0) {
                        return true;
                    }
                }
            }
        } catch (Throwable t3) {
        }
        return false;
    }

    static boolean findSurface(View v, int d) {
        if (v == null || d > 24) {
            return false;
        }
        if (v instanceof android.view.SurfaceView) {
            try {
                if (v.getVisibility() == View.VISIBLE) {
                    return true;
                }
            } catch (Throwable t) {
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            int n = g.getChildCount();
            for (int i = 0; i < n; i++) {
                if (findSurface(g.getChildAt(i), d + 1)) {
                    return true;
                }
            }
        }
        return false;
    }

    static boolean hasSurface(Activity a) {
        try {
            return findSurface(a.getWindow().getDecorView(), 0);
        } catch (Throwable t) {
            return false;
        }
    }

    static boolean sysWant(Activity a) {
        String m = "auto";
        try {
            m = Cfg.get("sysmode", "auto");
        } catch (Throwable t) {
            m = "auto";
        }
        if (Ball.installed()) {
            return false;
        }
        if ("sys".equals(m)) {
            return true;
        }
        if ("window".equals(m)) {
            return false;
        }
        try {
            if ("1".equals(Cfg.get("sysball", ""))) {
                return true;
            }
        } catch (Throwable t) {
        }
        if (inBox(a)) {
            return true;
        }
        try {
            String rm = Cfg.get("runmode", "");
            if ("able".equals(rm)) {
                return true;
            }
        } catch (Throwable t) {
        }
        return hasSurface(a);
    }

    static void sysBall(Activity a) {
        if (a == null) {
            return;
        }
        if (Ball.installed()) {
            if (sysOn) {
                Overlay.remove();
                sysOn = false;
                sball = null;
            }
            if (ball != null) {
                ball.setVisibility(View.GONE);
            }
            return;
        }
        if (!sysWant(a)) {
            if (sysOn) {
                Overlay.remove();
                sysOn = false;
                sball = null;
                if (ball != null) {
                    ball.setVisibility(View.VISIBLE);
                }
            }
            return;
        }
        if (ball != null) {
            ball.setVisibility(View.GONE);
        }
        if (sysOn && sball != null) {
            return;
        }
        if (sball != null) {
            try {
                android.view.ViewParent p = sball.getParent();
                if (p instanceof ViewGroup) {
                    ((ViewGroup) p).removeView(sball);
                }
            } catch (Throwable t) {
            }
            sball = null;
        }
        TextView b = new TextView(a.getApplicationContext());
        b.setText("蜥");
        b.setTextColor(Theme.onAcc());
        b.setTextSize(15);
        b.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFF4CE0B3);
        g.setShape(GradientDrawable.OVAL);
        b.setBackground(g);
        final int sz = dp(46);
        int x0 = Cfg.getInt("sysx", -1);
        int y0 = Cfg.getInt("sysy", -1);
        if (x0 < 0 || y0 < 0) {
            try {
                android.util.DisplayMetrics dm = a.getResources().getDisplayMetrics();
                x0 = dp(8);
                y0 = (int) (dm.heightPixels * 0.7f);
            } catch (Throwable t) {
                x0 = dp(100);
                y0 = dp(200);
            }
        }
        final TextView fb = b;
        b.setOnTouchListener(new View.OnTouchListener() {
            float rx;
            float ry;
            int sx;
            int sy;
            long t0;
            boolean moved;

            public boolean onTouch(View v, MotionEvent e) {
                int ac = e.getActionMasked();
                if (ac == MotionEvent.ACTION_DOWN) {
                    rx = e.getRawX();
                    ry = e.getRawY();
                    sx = Overlay.x();
                    sy = Overlay.y();
                    t0 = System.currentTimeMillis();
                    moved = false;
                    fb.setAlpha(0.72f);
                    return true;
                }
                if (ac == MotionEvent.ACTION_MOVE) {
                    int nx = sx + (int) (e.getRawX() - rx);
                    int ny = sy + (int) (e.getRawY() - ry);
                    if (Math.abs(nx - sx) > dp(5) || Math.abs(ny - sy) > dp(5)) {
                        moved = true;
                    }
                    try {
                        android.util.DisplayMetrics dm = fb.getResources().getDisplayMetrics();
                        if (nx < 0) {
                            nx = 0;
                        }
                        if (ny < 0) {
                            ny = 0;
                        }
                        if (nx > dm.widthPixels - sz) {
                            nx = dm.widthPixels - sz;
                        }
                        if (ny > dm.heightPixels - sz) {
                            ny = dm.heightPixels - sz;
                        }
                    } catch (Throwable t) {
                    }
                    Overlay.move(nx, ny);
                    return true;
                }
                if (ac == MotionEvent.ACTION_UP || ac == MotionEvent.ACTION_CANCEL) {
                    fb.setAlpha(1f);
                    if (!moved && System.currentTimeMillis() - t0 > 620) {
                        try {
                            Overlay.show(false);
                            toast("球让开 10 秒，到点自己回来");
                            H.postDelayed(new Runnable() {
                                public void run() {
                                    try {
                                        if (sysOn) {
                                            Overlay.show(true);
                                        }
                                    } catch (Throwable t) {
                                    }
                                }
                            }, 10000);
                        } catch (Throwable t) {
                        }
                        return true;
                    }
                    if (!moved) {
                        try {
                            if (open) {
                                close();
                                return true;
                            }
                            show0();
                        } catch (Throwable t) {
                        }
                    } else {
                        try {
                            android.util.DisplayMetrics dm = fb.getResources().getDisplayMetrics();
                            int nx = Overlay.x();
                            int ny = Overlay.y();
                            if (nx + sz / 2 < dm.widthPixels / 2) {
                                nx = dp(8);
                            } else {
                                nx = dm.widthPixels - sz - dp(8);
                            }
                            if (ny < 0) {
                                ny = 0;
                            }
                            if (ny > dm.heightPixels - sz) {
                                ny = dm.heightPixels - sz;
                            }
                            Overlay.move(nx, ny);
                            saveSysPos();
                        } catch (Throwable t) {
                        }
                    }
                    return true;
                }
                return false;
            }
        });
        boolean ok = Overlay.add(a, b, sz, x0, y0);
        if (!ok) {
            sball = null;
            sysOn = false;
            if (ball != null) {
                ball.setVisibility(View.VISIBLE);
            }
            log("系统球加不上 " + Overlay.last);
            return;
        }
        sball = b;
        sysOn = true;
    }

    public static void attachWindow(android.view.Window w) {
        if (w == null || act == null || wrap == null) {
            return;
        }
        try {
            android.view.WindowManager.LayoutParams lp = w.getAttributes();
            if (lp != null && lp.width != ViewGroup.LayoutParams.MATCH_PARENT) {
                return;
            }
        } catch (Throwable t) {
            return;
        }
        ViewGroup d;
        try {
            d = (ViewGroup) w.getDecorView();
        } catch (Throwable t) {
            return;
        }
        if (d == null) {
            return;
        }
        try {
            if (wrap.getParent() == d) {
                Touch.bind(d);
                return;
            }
        } catch (Throwable t) {
        }
        if (open || sheet != null) {
            return;
        }
        try {
            android.view.ViewParent pp = wrap.getParent();
            if (pp instanceof ViewGroup) {
                ((ViewGroup) pp).removeView(wrap);
            }
        } catch (Throwable t) {
        }
        if (wrap.getParent() != null) {
            return;
        }
        try {
            d.addView(wrap, new FrameLayout.LayoutParams(-1, -1));
            Touch.bind(d);
            if (ball != null) {
                styleBall();
            }
        } catch (Throwable t) {
        }
    }

    public static void backToActivity() {
        if (act == null) {
            return;
        }
        try {
            ViewGroup dd = (ViewGroup) act.getWindow().getDecorView();
            if (wrap != null && dd != null && wrap.getParent() != dd) {
                android.view.ViewParent pp = wrap.getParent();
                if (pp instanceof ViewGroup) {
                    ((ViewGroup) pp).removeView(wrap);
                }
                if (wrap.getParent() == null) {
                    dd.addView(wrap, new FrameLayout.LayoutParams(-1, -1));
                    Touch.bind(dd);
                    if (ball != null) {
                        styleBall();
                    }
                }
            }
        } catch (Throwable t) {
        }
        attach(act);
    }

    public static Activity act() {
        return act;
    }

    public static boolean isOpen() {
        return open && sheet != null;
    }

    public static void hideWinBall() {
        try {
            if (ball != null) {
                ball.setVisibility(View.GONE);
            }
        } catch (Throwable t) {
        }
    }

    static int dp(int v) {
        try {
            return (int) (v * act.getResources().getDisplayMetrics().density + 0.5f);
        } catch (Throwable t) {
            return v * 2;
        }
    }

    static String vname() {
        if (Build.VER != null && Build.VER.length() > 0) {
            return Build.VER;
        }
        try {
            android.content.pm.PackageInfo pi = act.getPackageManager().getPackageInfo(act.getPackageName(), 0);
            if (pi != null && pi.versionName != null) {
                return pi.versionName;
            }
        } catch (Throwable t) {
        }
        try {
            String ap = Env.apkPath();
            if (ap != null) {
                android.content.pm.PackageInfo pi = act.getPackageManager().getPackageArchiveInfo(ap, 0);
                if (pi != null && pi.versionName != null) {
                    return pi.versionName;
                }
            }
        } catch (Throwable t2) {
        }
        return "?";
    }

    static GradientDrawable box(int color, int radius, int stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radius));
        if (stroke != 0) {
            g.setStroke(dp(1), stroke);
        }
        return g;
    }

    static TextView tv(String s, int size, int color) {
        TextView t = new TextView(act);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setLineSpacing(dp(2), 1f);
        return t;
    }

    static TextView btn(String s, View.OnClickListener l) {
        int ts = s == null ? 11 : (s.length() > 9 ? 9 : (s.length() > 6 ? 10 : 11));
        TextView b = tv(s, ts, TXT);
        b.setGravity(Gravity.CENTER);
        b.setSingleLine(true);
        b.setEllipsize(android.text.TextUtils.TruncateAt.END);
        b.setBackground(box(DIM, 9, LINE));
        b.setPadding(dp(8), dp(6), dp(8), dp(6));
        b.setOnClickListener(l);
        return b;
    }

    static TextView acc(String s, View.OnClickListener l) {
        TextView b = btn(s, l);
        b.setTextColor(Theme.onAcc());
        b.setBackground(box(ACC, 9, ACC));
        return b;
    }

    static TextView pri(String s, View.OnClickListener l) {
        TextView b = btn(s, l);
        b.setTextColor(Theme.onAcc());
        b.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        b.setBackground(box(ACC, 10, ACC));
        return b;
    }

    static TextView dan(String s, View.OnClickListener l) {
        TextView b = btn(s, l);
        b.setTextColor(0xFFFF9A8A);
        b.setBackground(box(0x33FF5A45, 9, 0x66FF5A45));
        return b;
    }

    static TextView gho(String s, View.OnClickListener l) {
        TextView b = btn(s, l);
        b.setTextColor(TXT);
        b.setBackground(box(0x00000000, 9, 0xFF33495C));
        return b;
    }

    static void sec(String title) {
        LinearLayout r = row();
        View bar = new View(act);
        bar.setBackgroundColor(ACC);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(dp(3), dp(13));
        bp.rightMargin = dp(7);
        r.addView(bar, bp);
        TextView t = tv(title, 11, TXT);
        t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        r.addView(t, lp(-2, -2, 0));
        body.addView(r);
    }

    static class Box extends LinearLayout {
        Box(Activity a) {
            super(a);
        }

        static void det(View v) {
            if (v == null) {
                return;
            }
            try {
                android.view.ViewParent p = v.getParent();
                if (p instanceof ViewGroup) {
                    ((ViewGroup) p).removeView(v);
                }
            } catch (Throwable t) {
            }
        }

        public void addView(View v) {
            det(v);
            super.addView(v);
        }

        public void addView(View v, int i) {
            det(v);
            super.addView(v, i);
        }

        public void addView(View v, int w, int h) {
            det(v);
            super.addView(v, w, h);
        }

        public void addView(View v, ViewGroup.LayoutParams p) {
            det(v);
            super.addView(v, p);
        }

        public void addView(View v, int i, ViewGroup.LayoutParams p) {
            det(v);
            super.addView(v, i, p);
        }
    }

    static LinearLayout row() {
        LinearLayout l = new Box(act);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    static LinearLayout col() {
        LinearLayout l = new Box(act);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    static LinearLayout.LayoutParams lp(int w, int h, float weight) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.rightMargin = dp(6);
        p.topMargin = dp(6);
        if (weight > 0) {
            p.weight = weight;
            p.width = 0;
        }
        return p;
    }

    static EditText inp(String hint, String val, boolean num) {
        EditText e = new EditText(act);
        e.setTextSize(12);
        e.setSingleLine(true);
        e.setHint(hint);
        e.setText(val == null ? "" : val);
        e.setTextColor(TXT);
        e.setHintTextColor(SUB);
        e.setBackground(box(0xFF0A1218, 8, LINE));
        e.setPadding(dp(8), dp(4), dp(8), dp(4));
        if (num) {
            e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        }
        try {
            e.setBackgroundTintList(null);
        } catch (Throwable t) {
        }
        return e;
    }

    static void add(LinearLayout p, View v, LinearLayout.LayoutParams l) {
        if (v.getParent() instanceof ViewGroup) {
            ((ViewGroup) v.getParent()).removeView(v);
        }
        p.addView(v, l);
    }

    static int ballL = -1;
    static int ballT = -1;

    static volatile boolean always;
    static volatile boolean thin;
    static volatile boolean keeperOn;

    static void startKeeper() {
        if (keeperOn) {
            return;
        }
        keeperOn = true;
        H.postDelayed(new Runnable() {
            public void run() {
                try {
                    if (needBall()) {
                        keepBall();
                    }
                } catch (Throwable t) {
                }
                H.postDelayed(this, always ? 1500 : 2500);
            }
        }, 1500);
    }

    static long lastTick;
    static boolean guardOn;

    static void startGuard() {
        if (guardOn) {
            return;
        }
        guardOn = true;
        H.postDelayed(new Runnable() {
            public void run() {
                try {
                    long now = System.currentTimeMillis();
                    if (lastTick > 0) {
                        long gap = now - lastTick;
                        if (gap > 1300) {
                            Crash.note("界面卡了 " + gap + "ms（停在第 " + TN[tab] + " 页）");
                        }
                    }
                    lastTick = now;
                } catch (Throwable t) {
                }
                H.postDelayed(this, 900);
            }
        }, 900);
    }

    static boolean needBall() {
        try {
            if (Ball.installed()) {
                return false;
            }
            if (wrap == null || act == null || open || sheet != null || act.isFinishing()) {
                return false;
            }
            if (sysOn && sball != null) {
                return false;
            }
            ViewGroup d = (ViewGroup) act.getWindow().getDecorView();
            if (wrap.getParent() != d) {
                return true;
            }
            if (ball == null) {
                return false;
            }
            return ball.getVisibility() != View.VISIBLE;
        } catch (Throwable t) {
            return false;
        }
    }

    static void keepBall() {
        try {
            if (wrap == null || act == null || open || sheet != null) {
                return;
            }
            if (act.isFinishing()) {
                return;
            }
            ViewGroup d = (ViewGroup) act.getWindow().getDecorView();
            if (wrap.getParent() != d) {
                if (wrap.getParent() instanceof ViewGroup) {
                    ((ViewGroup) wrap.getParent()).removeView(wrap);
                }
                d.addView(wrap, new FrameLayout.LayoutParams(-1, -1));
            } else {
                if (wrap.getVisibility() != View.VISIBLE) {
                    wrap.setVisibility(View.VISIBLE);
                }
            }
            if (ball != null) {
                if (ball.getVisibility() != View.VISIBLE) {
                    ball.setVisibility(View.VISIBLE);
                    ball.bringToFront();
                }
                if (ball.getElevation() != dp(30)) {
                    ball.setElevation(dp(30));
                }
            }
        } catch (Throwable t) {
        }
    }

    static String ballDiag() {
        StringBuilder b = new StringBuilder();
        try {
            b.append("界面 ").append(act == null ? "无" : act.getClass().getSimpleName());
            b.append(" · 容器 ").append(dec == null ? "无" : (dec.getWidth() + "x" + dec.getHeight()));
            b.append(" · 层 ").append(wrap == null ? "无" : (wrap.isAttachedToWindow() ? "已挂" : "未挂"));
            b.append(" · 子 ").append(dec == null ? 0 : dec.getChildCount());
            b.append(" · 常显 ").append(always ? "开" : "关");
            b.append(" · 球 ").append(ball == null ? "未建" : (ball.getVisibility() == View.VISIBLE ? "可见" : "隐藏"));
            b.append(" · 系统球 ").append(sysOn ? "开" : "关");
        } catch (Throwable t) {
            b.append("读不出");
        }
        return b.toString();
    }

    static String ballWhy(Context c) {
        StringBuilder b = new StringBuilder();
        try {
            b.append("进程 ").append(Env.cmdline()).append("\n");
            b.append("容器内=").append(inBox(c) ? "是" : "否");
            b.append(" · 运行模式=").append(Cfg.get("runmode", "自动"));
            b.append(" · XP版本=").append(Diag.xpVer()).append("\n");
            b.append("球方式=").append(Cfg.get("sysmode", "auto"));
            b.append(" · 需要系统球=").append(act == null ? "无界面" : (sysWant(act) ? "是" : "否"));
            b.append(" · 有SurfaceView=").append(act == null ? "无界面" : (hasSurface(act) ? "是" : "否")).append("\n");
            b.append("注入 ").append(ballDiag()).append("\n");
            b.append("球坐标 x=").append(ballL).append(" y=").append(ballT);
            b.append(" · 屏 ").append(screen()[0]).append("x").append(screen()[1]).append("\n");
            b.append("悬浮窗权限 ").append(Overlay.perm(c) ? "有" : "没有");
            if (Overlay.last.length() > 0) {
                b.append("（").append(Overlay.last).append("）");
            }
            b.append("\n作用域 ").append(Scope.allowed(c == null ? "" : c.getPackageName()) ? "放行" : "被拦住");
            b.append(" · 规则文件 ").append(Scope.where()).append("\n");
            b.append("注入总开关=").append(Cfg.enabled ? "开" : "关");
            b.append(" · 白名单=").append(Cfg.allow.length() == 0 ? "*" : Cfg.allow);
            b.append(" · 安全模式=").append(Cfg.safe ? "开" : "关").append("\n");
            b.append("常显=").append(always ? "开" : "关");
            b.append(" · 半透明=").append(thin ? "开" : "关");
            b.append(" · 隐藏宿主=").append(Seed.hidden() ? "开" : "关").append("\n");
            b.append("\n注入球（Ball）：").append(Ball.installed() ? "已接管" : "没接管");
            b.append(" · 状态 ").append(Ball.on ? "在" : "没建");
            b.append(" · 坐标 ").append(Ball.lx).append(",").append(Ball.ly);
            b.append(Ball.lifted ? " · 面板开着，球在右上让位" : "").append("\n");
            b.append("\n结论：");
            if (act == null) {
                b.append("现在看的是模块自己的界面，注入状态要进目标应用里看。");
            } else if (!Ball.installed()) {
                b.append("这个进程里注入没接管，球不会是这套逻辑建的。先确认「应用」页勾了它、并且杀掉进程重开一次。");
            } else if (Ball.on) {
                b.append("球在，坐标见上面。看不到多半是被应用自己的全屏层盖住：把球方式改成「系统窗」再试，系统窗一定压得住。");
            } else {
                b.append("注入接管了但球还没建，原因：").append(Ball.last.length() == 0 ? "刚启动，等两秒" : Ball.last);
                b.append("。在容器里还要确认容器把本模块当 XP 模块装（容器 设置 → XP 框架 → 重装内置模块）。");
            }
            b.append("\n");
            java.util.ArrayList<String> tl = Boot.tail(12);
            if (tl.size() > 0) {
                b.append("\n最近注入日志：\n");
                for (int i = 0; i < tl.size(); i++) {
                    b.append(tl.get(i)).append("\n");
                }
            }
            b.append("\n看不懂就点下面两个按钮：把球挪回左上角 / 强制改用系统悬浮窗球。");
        } catch (Throwable t) {
            b.append("诊断失败 ").append(t);
        }
        return b.toString();
    }

    static void resetBall() {
        ballL = -1;
        ballT = -1;
        try {
            File f = new File(Cfg.DIR, "ui.txt");
            String old = Cfg.read(f);
            StringBuilder sb = new StringBuilder();
            if (old != null) {
                String[] ls = old.split("\n");
                for (int i = 0; i < ls.length; i++) {
                    String s = ls[i].trim();
                    if (s.startsWith("ballL=") || s.startsWith("ballT=")) {
                        continue;
                    }
                    if (s.length() > 0) {
                        sb.append(s).append("\n");
                    }
                }
            }
            sb.append("ballL=-1\nballT=-1\n");
            Cfg.save("ui.txt", sb.toString());
            uiAt = -1;
        } catch (Throwable t) {
        }
        try {
            if (ball != null) {
                FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) ball.getLayoutParams();
                p.leftMargin = dp(4);
                p.topMargin = dp(150);
                ball.setLayoutParams(p);
                ball.setVisibility(View.VISIBLE);
            }
        } catch (Throwable t2) {
        }
        try {
            if (sysOn) {
                Overlay.move(dp(8), dp(300));
            }
        } catch (Throwable t3) {
        }
    }

    static long uiAt = -1;

    static String recent = "";

    static void rememberTab(int t) {
        try {
            String[] p = recent.length() == 0 ? new String[0] : recent.split(",");
            StringBuilder b = new StringBuilder();
            b.append(t);
            int n = 1;
            for (int i = 0; i < p.length && n < 5; i++) {
                String x = p[i].trim();
                if (x.length() == 0 || x.equals(String.valueOf(t))) {
                    continue;
                }
                b.append(',').append(x);
                n++;
            }
            recent = b.toString();
            saveUiLater();
        } catch (Throwable th) {
        }
    }

    static void loadUi() {
        try {
            File f = new File(Cfg.DIR, "ui.txt");
            long mt = f.exists() ? f.lastModified() : 0;
            if (mt == uiAt) {
                return;
            }
            uiAt = mt;
            String t = Cfg.read(f);
            if (t == null || t.length() == 0) {
                return;
            }
            String[] ls = t.split("\n");
            for (int i = 0; i < ls.length; i++) {
                int k = ls[i].indexOf('=');
                if (k <= 0) {
                    continue;
                }
                String key = ls[i].substring(0, k).trim();
                String v = ls[i].substring(k + 1).trim();
                if (key.equals("ballL")) {
                    try { ballL = Integer.parseInt(v); } catch (Throwable t2) {}
                } else if (key.equals("ballT")) {
                    try { ballT = Integer.parseInt(v); } catch (Throwable t2) {}
                } else if (key.equals("always")) {
                    always = "1".equals(v);
                } else if (key.equals("thin")) {
                    thin = "1".equals(v);
                } else if (key.equals("recent")) {
                    recent = v;
                }
            }
        } catch (Throwable t) {
        }
    }

    static long lockAt = -1;

    static void loadLock() {
        try {
            File lf = new File(Cfg.DIR, "lock.txt");
            long mt = lf.exists() ? lf.lastModified() : 0;
            if (mt == lockAt) {
                return;
            }
            lockAt = mt;
            String t = Cfg.read(lf);
            if (t == null || t.length() == 0) {
                return;
            }
            String[] ls = t.split("\n");
            boolean st = false;
            int ms = 16;
            boolean sp = false;
            for (int i = 0; i < ls.length; i++) {
                int k = ls[i].indexOf('=');
                if (k <= 0) {
                    continue;
                }
                String key = ls[i].substring(0, k).trim();
                String v = ls[i].substring(k + 1).trim();
                if (key.equals("strong")) {
                    st = v.equals("1");
                } else if (key.equals("ms")) {
                    try { ms = Integer.parseInt(v); } catch (Throwable t2) {}
                } else if (key.equals("spread")) {
                    sp = v.equals("1");
                } else if (key.equals("verify")) {
                    Mem.verifyOn = v.equals("1");
                }
            }
            Mem.spread = sp;
            Mem.strongMs = ms >= 4 && ms <= 500 ? ms : 16;
            if (st) {
                Mem.setStrong(true, Mem.strongMs);
            }
        } catch (Throwable t) {
        }
    }

    static void saveLock() {
        try {
            Cfg.save("lock.txt", "strong=" + (Mem.strong ? 1 : 0) + "\nms=" + Mem.strongMs + "\nspread=" + (Mem.spread ? 1 : 0) + "\nverify=" + (Mem.verifyOn ? 1 : 0) + "\n");
        } catch (Throwable t) {
        }
    }

    static Runnable saveUiTask;

    static void saveUiLater() {
        try {
            if (saveUiTask == null) {
                saveUiTask = new Runnable() {
                    public void run() {
                        saveUi();
                    }
                };
            }
            H.removeCallbacks(saveUiTask);
            H.postDelayed(saveUiTask, 600);
        } catch (Throwable t) {
            saveUi();
        }
    }

    static void saveUi() {
        try {
            java.util.LinkedHashMap<String, String> m = new java.util.LinkedHashMap<String, String>();
            String old = Cfg.read(new File(Cfg.DIR, "ui.txt"));
            if (old != null && old.length() > 0) {
                String[] ls = old.split("\n");
                for (int i = 0; i < ls.length; i++) {
                    int k = ls[i].indexOf('=');
                    if (k > 0) {
                        String kk = ls[i].substring(0, k).trim();
                        if (kk.length() > 0) {
                            m.put(kk, ls[i].substring(k + 1).trim());
                        }
                    }
                }
            }
            m.put("ballL", String.valueOf(ballL));
            m.put("ballT", String.valueOf(ballT));
            m.put("always", always ? "1" : "0");
            m.put("thin", thin ? "1" : "0");
            m.put("recent", recent == null ? "" : recent);
            StringBuilder b = new StringBuilder();
            java.util.Iterator<String> it = m.keySet().iterator();
            while (it.hasNext()) {
                String k2 = it.next();
                b.append(k2).append('=').append(m.get(k2)).append('\n');
            }
            Cfg.save("ui.txt", b.toString());
            uiAt = -1;
        } catch (Throwable t) {
        }
    }

    static void styleBall() {
        try {
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(ACC);
            g.setStroke(dp(1), 0x66000000);
            ball.setBackground(g);
            ball.setAlpha(0.93f);
            ball.setTextColor(Theme.onAcc());
            ball.setPadding(0, 0, 0, 0);
        } catch (Throwable t) {
        }
    }

    static void buildBall() {
        if (Ball.installed()) {
            ball = null;
            return;
        }
        ball = new TextView(act);
        ball.setText("蜥");
        ball.setTextColor(Theme.onAcc());
        ball.setTextSize(thin ? 11 : 15);
        ball.setGravity(Gravity.CENTER);
        ball.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(ACC);
        g.setStroke(dp(1), 0x66000000);
        ball.setBackground(g);
        ball.setAlpha(thin ? 0.45f : 0.93f);
        final int bsz = dp(thin ? 30 : 44);
        int[] wh = screen();
        int px = ballL >= 0 ? dp(ballL) : dp(4);
        int py = ballT >= 0 ? dp(ballT) : dp(150);
        if (px < 0) {
            px = dp(4);
        }
        if (py < 0) {
            py = dp(4);
        }
        if (px > wh[0] - bsz) {
            px = Math.max(0, wh[0] - bsz - dp(4));
        }
        if (py > wh[1] - bsz) {
            py = Math.max(0, wh[1] - bsz - dp(4));
        }
        final FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(bsz, bsz);
        lp.leftMargin = px;
        lp.topMargin = py;
        wrap.addView(ball, lp);
        ball.setOnTouchListener(new View.OnTouchListener() {
            float dx;
            float dy;
            long t0;

            public boolean onTouch(View v, MotionEvent e) {
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    dx = e.getRawX() - lp.leftMargin;
                    dy = e.getRawY() - lp.topMargin;
                    t0 = System.currentTimeMillis();
                    return true;
                }
                if (e.getActionMasked() == MotionEvent.ACTION_MOVE) {
                    int nx = (int) (e.getRawX() - dx);
                    int ny = (int) (e.getRawY() - dy);
                    int[] w2 = screen();
                    lp.leftMargin = Math.max(0, Math.min(w2[0] - bsz, nx));
                    lp.topMargin = Math.max(0, Math.min(w2[1] - bsz, ny));
                    ballL = Math.round(lp.leftMargin / (float) dp(1));
                    ballT = Math.round(lp.topMargin / (float) dp(1));
                    ball.setLayoutParams(lp);
                    if (sheet != null && open) {
                        placeSheet();
                    }
                    return true;
                }
                if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                    saveUi();
                    if (System.currentTimeMillis() - t0 < 260) {
                        toggle();
                    }
                    return true;
                }
                return false;
            }
        });
    }

    static int[] screen() {
        int w = 0;
        int h = 0;
        try {
            if (act != null) {
                View dv = act.getWindow().getDecorView();
                w = dv.getWidth();
                h = dv.getHeight();
            }
        } catch (Throwable t) {
            w = 0;
            h = 0;
        }
        if (w <= 0 || h <= 0) {
            try {
                android.util.DisplayMetrics dm = act.getResources().getDisplayMetrics();
                w = dm.widthPixels;
                h = dm.heightPixels;
            } catch (Throwable t2) {
                w = 1080;
                h = 1920;
            }
        }
        if (w <= 0) {
            w = 1080;
        }
        if (h <= 0) {
            h = 1920;
        }
        return new int[]{w, h};
    }

    static void toggle() {
        if (open) {
            close();
        } else {
            show();
        }
    }

    public static void show() {
        try {
            show0();
        } catch (Throwable t) {
        }
    }

    static void show0() {
        if (sysOn) {
            Overlay.show(false);
        }
        try {
            if (!sysOn && wrap != null && act != null) {
                wrap.setVisibility(View.VISIBLE);
                ViewGroup.LayoutParams wl = wrap.getLayoutParams();
                if (wl != null) {
                    wl.width = -1;
                    wl.height = dp(480);
                    wrap.setLayoutParams(wl);
                }
                if (wrap.getParent() == null) {
                    ((ViewGroup) act.getWindow().getDecorView()).addView(wrap, new FrameLayout.LayoutParams(-1, dp(480), Gravity.BOTTOM));
                }
            }
        } catch (Throwable tr0) {
        }
        if (buildSheet()) {
            placeSheet();
            sheet.setVisibility(View.VISIBLE);
            try {
                Ball.lift();
            } catch (Throwable tl0) {
            }
            if (Theme.anim) {
                try {
                    sheet.setAlpha(0f);
                    sheet.setTranslationY(dp(26));
                    sheet.animate().alpha(1f).translationY(0f).setDuration(190).start();
                } catch (Throwable t) {
                }
            } else {
                try {
                    sheet.setAlpha(1f);
                    sheet.setTranslationY(0f);
                } catch (Throwable t) {
                }
            }
            open = true;
            if (ball != null) {
                ball.bringToFront();
            }
            try {
                Ball.front();
                Ball.sync();
            } catch (Throwable tf0) {
            }
            render();
        }
    }

    static void close() {
        if (sheet != null) {
            if (Theme.anim) {
                final View sv = sheet;
                try {
                    sv.animate().alpha(0f).translationY(dp(26)).setDuration(130).withEndAction(new Runnable() {
                        public void run() {
                            try {
                                if (!open) {
                                    sv.setVisibility(View.GONE);
                                }
                            } catch (Throwable t) {
                            }
                        }
                    }).start();
                } catch (Throwable t) {
                    sv.setVisibility(View.GONE);
                }
            } else {
                sheet.setVisibility(View.GONE);
            }
        }
        open = false;
        try {
            if (wrap != null) {
                wrap.setClickable(false);
                wrap.setOnClickListener(null);
                wrap.setOnTouchListener(null);
                wrap.removeAllViews();
                wrap.setVisibility(View.GONE);
            }
        } catch (Throwable tc1) {
        }
        try {
            Ball.back();
            Ball.front();
            Ball.sync();
        } catch (Throwable tb1) {
        }
        if (sysOn) {
            boolean vis = true;
            try {
                vis = dec != null && dec.isShown();
            } catch (Throwable t) {
                vis = true;
            }
            Overlay.show(vis);
        }
        dropPanel();
    }

    static FrameLayout ovHost;

    static ViewGroup host() {
        if (!sysOn || act == null) {
            return wrap;
        }
        if (ovHost != null && ovHost.getParent() != null) {
            return ovHost;
        }
        ovHost = null;
        FrameLayout f = new FrameLayout(act.getApplicationContext());
        f.setClipChildren(false);
        if (!Overlay.addPanel(act.getApplicationContext(), f)) {
            log("面板窗加不上 " + Overlay.last);
            ovHost = null;
            return wrap;
        }
        ovHost = f;
        return ovHost;
    }

    static void dropPanel() {
        if (ovHost == null) {
            return;
        }
        try {
            if (sheet != null && sheet.getParent() == ovHost) {
                ovHost.removeView(sheet);
            }
        } catch (Throwable t) {
        }
        try {
            ovHost.removeAllViews();
        } catch (Throwable t2) {
        }
        Overlay.removePanel();
        ovHost = null;
    }

    public static int sheetTop() {
        try {
            if (sheet == null || sheet.getParent() == null) {
                return 0;
            }
            FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) sheet.getLayoutParams();
            return p == null ? 0 : p.topMargin;
        } catch (Throwable t) {
            return 0;
        }
    }

    static void placeSheet() {
        if (sheet == null) {
            return;
        }
        FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) sheet.getLayoutParams();
        int h = screen()[1];
        if (h <= 0) {
            h = dp(800);
        }
        int hh = (int) (h * 0.56f);
        if (hh < dp(300)) {
            hh = Math.min(dp(300), h - dp(60));
        }
        p.height = hh;
        p.bottomMargin = dp(6);
        p.leftMargin = dp(6);
        p.rightMargin = dp(6);
        if (sheet.getParent() == wrap) {
            p.topMargin = 0;
            try {
                ViewGroup.LayoutParams wl = wrap.getLayoutParams();
                if (wl != null) {
                    wl.width = -1;
                    wl.height = hh;
                    wrap.setLayoutParams(wl);
                }
            } catch (Throwable t) {
            }
        } else {
            p.topMargin = h - hh - dp(6);
        }
        sheet.setLayoutParams(p);
        try {
            sheet.bringToFront();
        } catch (Throwable t) {
        }
    }

    static boolean buildSheet() {
        if (sheet != null) {
            ViewGroup hg = null;
            try {
                hg = host();
            } catch (Throwable t) {
                hg = null;
            }
            if (sheet.getParent() != null) {
                placeSheet();
                return true;
            }
            if (hg != null) {
                try {
                    hg.addView(sheet);
                    placeSheet();
                    return true;
                } catch (Throwable t2) {
                }
            }
        }
        if (wrap == null) {
            return false;
        }
        sheet = col();
        sheet.setBackground(box(BGC, 22, LINE));
        try {
            sheet.setElevation(dp(18));
        } catch (Throwable tE) {
        }
        sheet.setPadding(dp(12), dp(5), dp(12), dp(10));
        View grip = new View(act);
        grip.setBackground(box(0x33FFFFFF, 3, 0));
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(dp(40), dp(4));
        gp.gravity = Gravity.CENTER_HORIZONTAL;
        gp.topMargin = dp(5);
        gp.bottomMargin = dp(7);
        sheet.addView(grip, gp);
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-1, dp(480));
        sheet.setLayoutParams(p);

        LinearLayout h = row();
        View hd = new View(act);
        hd.setBackground(box(ACC, 5, 0));
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(dp(7), dp(7));
        hp.rightMargin = dp(7);
        h.addView(hd, hp);
        head = tv("田园蜥蜴 v" + vname(), 13, ACC);
        head.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        h.addView(head, lp(-1, -2, 1));
        h.addView(btn("收起", new View.OnClickListener() {
            public void onClick(View v) {
                close();
            }
        }));
        sheet.addView(h);

        tabBar = row();
        tabBar2 = row();
        HorizontalScrollView hs = new HorizontalScrollView(act);
        hs.setHorizontalScrollBarEnabled(false);
        hs.addView(tabBar);
        sheet.addView(hs, new LinearLayout.LayoutParams(-1, -2));
        HorizontalScrollView hs2 = new HorizontalScrollView(act);
        hs2.setHorizontalScrollBarEnabled(false);
        hs2.addView(tabBar2);
        sheet.addView(hs2, new LinearLayout.LayoutParams(-1, -2));

        ScrollView sc = new ScrollView(act);
        scroll = sc;
        body = col();
        sc.addView(body);
        sheet.addView(sc, new LinearLayout.LayoutParams(-1, 0, 1));

        foot = tv("", 10, SUB);
        foot.setPadding(dp(10), dp(5), dp(10), dp(5));
        foot.setBackground(box(0x0FFFFFFF, 11, LINE));
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, -2);
        fp.topMargin = dp(6);
        sheet.addView(foot, fp);

        ViewGroup hg0 = host();
        if (hg0 == null) {
            sheet = null;
            return false;
        }
        hg0.addView(sheet);
        placeSheet();
        if (scroll != null) {
            final int y = scrollY[tab];
            scroll.post(new Runnable() {
                public void run() {
                    if (scroll != null) {
                        scroll.scrollTo(0, y);
                    }
                }
            });
        }
        return true;
    }

    static boolean rendering;
    static boolean dirty;

    static String cRegKey = "";
    static String cRegVal = "";
    static String cTopKey = "";
    static String cTopVal = "";
    static final java.util.ArrayList<Object[]> arRows = new java.util.ArrayList<Object[]>();
    static int arGen;
    static Runnable arTask;

    static int arTabCache = -1;
    static int arSecCache = -1;

    static void arSync() {
        if (tab != T_MEM || Cfg.arSec <= 0) {
            arStop();
            arTabCache = -1;
            arSecCache = -1;
            return;
        }
        if (arTabCache == tab && arSecCache == Cfg.arSec && arTask != null) {
            return;
        }
        arStop();
        arGen++;
        final int g = arGen;
        arTask = new Runnable() {
            public void run() {
                if (g != arGen) {
                    return;
                }
                if (tab != T_MEM || Cfg.arSec <= 0) {
                    return;
                }
                try {
                    arTick();
                } catch (Throwable t) {
                    Crash.note("arTick 异常：" + t.getMessage());
                }
                if (g == arGen) {
                    H.postDelayed(this, Cfg.arSec * 1000);
                }
            }
        };
        H.postDelayed(arTask, Cfg.arSec * 1000);
        arTabCache = tab;
        arSecCache = Cfg.arSec;
    }

    static void arStop() {
        arGen++;
        if (arTask != null) {
            H.removeCallbacks(arTask);
            arTask = null;
        }
    }

    static void arTick() {
        int sz = Mem.addr.size();
        for (int j = 0; j < arRows.size(); j++) {
            Object[] o = arRows.get(j);
            int i = ((Integer) o[3]).intValue();
            if (i < 0 || i >= sz) {
                continue;
            }
            try {
                ((TextView) o[0]).setText(fmtRow(((Long) o[1]).longValue(), ((Integer) o[2]).intValue(), i));
            } catch (Throwable te) {
            }
        }
    }

    static String fmtRow(long p, int t, int i) {
        double vv;
        try {
            vv = Mem.peek(p, t);
        } catch (Throwable tp) {
            vv = 0;
        }
        boolean lk;
        try {
            lk = Mem.isFrozen(p);
        } catch (Throwable tl) {
            lk = false;
        }
        boolean ch = false;
        try {
            ch = i >= 0 && i < Mem.CHANGED.length && Mem.CHANGED[i];
        } catch (Throwable tc) {
        }
        return Mem.fmt(vv) + "  [" + Mem.name(t) + "]" + (lk ? "  [锁]" : "") + (ch ? "  ← 刚变过" : "");
    }

    static boolean bridgeTried;

    static void autoBridge() {
        if (bridgeTried) {
            return;
        }
        bridgeTried = true;
        if (!"1".equals(Cfg.get("webauto", "0"))) {
            return;
        }
        try {
            int lv = Integer.parseInt(Cfg.get("weblevel", "1"));
            Bridge.level = lv < 0 ? 0 : (lv > 2 ? 2 : lv);
            Bridge.lan = "1".equals(Cfg.get("weblan", "0"));
            Bridge.setPort(Integer.parseInt(Cfg.get("webport", "47830")));
            String r = Bridge.start();
            Rec.add("自动拉起 AI 服务：" + r);
        } catch (Throwable t) {
            Rec.add("自动拉起 AI 服务失败：" + t.getMessage());
        }
    }

    static void render() {
        if (rendering) {
            dirty = true;
            return;
        }
        autoBridge();
        autoPacks();
        rendering = true;
        long r0 = System.currentTimeMillis();
        try {
            render0();
        } catch (Throwable t) {
            Crash.log("渲染 " + TN[tab], t);
            showError(t);
        } finally {
            rendering = false;
        }
        long used = System.currentTimeMillis() - r0;
        if (used > 260) {
            Crash.note("慢渲染 " + TN[tab] + " " + used + "ms");
        }
        arSync();
        if (dirty) {
            dirty = false;
            Work.ui(new Runnable() {
                public void run() {
                    render();
                }
            });
        }
    }

    static void info(String title, String body) {
        if (act == null) {
            return;
        }
        LinearLayout l = col();
        l.setPadding(dp(14), dp(8), dp(14), dp(6));
        TextView t = tv(body == null || body.length() == 0 ? "（空）" : body, 10, TXT);
        t.setTextIsSelectable(true);
        ScrollView sv = new ScrollView(act);
        sv.addView(t, new LinearLayout.LayoutParams(-1, -2));
        l.addView(sv, new LinearLayout.LayoutParams(-1, dp(320)));
        new AlertDialog.Builder(act)
                .setTitle(title)
                .setView(l)
                .setPositiveButton("复制", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        Io.copy(act, body);
                        toast("已复制");
                    }
                })
                .setNegativeButton("关闭", null)
                .show();
    }

    static void showError(Throwable t) {
        try {
            if (body == null) {
                return;
            }
            body.removeAllViews();
            sec("这一页出错了");
            body.addView(tv(String.valueOf(t), 10, WARN));
            body.addView(tv("完整堆栈在「工具」页 → 崩溃日志。点下面回到首页。", 10, SUB));
            LinearLayout r = row();
            r.addView(acc("回首页", new View.OnClickListener() {
                public void onClick(View v) {
                    tab = T_HOME;
                    render();
                }
            }), lp(0, dp(32), 1));
            body.addView(r);
        } catch (Throwable t2) {
        }
    }

    static void render0() {
        if (body == null) {
            return;
        }
        try {
            if (scroll != null && lastTab >= 0 && lastTab < scrollY.length) {
                scrollY[lastTab] = scroll.getScrollY();
            }
        } catch (Throwable t) {
        }
        final boolean tabChanged = lastTab >= 0 && lastTab != tab;
        if (tabChanged) {
            rememberTab(lastTab);
        }
        lastTab = tab;
        body.removeAllViews();
        tabBar.removeAllViews();
        tabBar2.removeAllViews();
        int[] main = {T_DESK, T_HOME, T_MCP, T_PUR, T_FS, T_MEM, T_BROWSE, T_TREE, T_TXT, T_STATUS, T_DIAG};
        int[] more = {T_SCRIPT, T_PACK, T_AUTO, T_PROC, T_EDIT, T_RES, T_HOOK, T_PRE, T_TOOL, T_NET, T_TRIG, T_AI};
        LinearLayout first = tabBar;
        TextView find = btn("找功能", new View.OnClickListener() {
            public void onClick(View v) {
                findFn();
            }
        });
        find.setTextColor(0xFFFFD479);
        find.setBackground(box(0xFF2A2110, 9, 0xFF5A4520));
        first.addView(find, lp(-2, -2, 0));
        for (int i = 0; i < main.length; i++) {
            final int k = main[i];
            TextView b = btn(TN[k], new View.OnClickListener() {
                public void onClick(View v) {
                    tab = k;
                    render();
                }
            });
            if (k == tab) {
                b.setTextColor(Theme.onAcc());
                b.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
                b.setBackground(box(ACC, 9, ACC));
            } else {
                b.setTextColor(TXT);
                b.setBackground(box(DIM, 9, LINE));
            }
            first.addView(b, lp(-2, -2, 0));
        }
        for (int i = 0; i < more.length; i++) {
            final int k = more[i];
            TextView b = btn(TN[k], new View.OnClickListener() {
                public void onClick(View v) {
                    tab = k;
                    render();
                }
            });
            if (k == tab) {
                b.setTextColor(Theme.onAcc());
                b.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
                b.setBackground(box(ACC, 9, ACC));
            } else {
                b.setTextColor(SUB);
                b.setBackground(box(0x66000000, 9, LINE));
            }
            tabBar2.addView(b, lp(-2, -2, 0));
        }
        try {
            head.setText("田园蜥蜴 v" + vname() + " · " + shortPkg());
        } catch (Throwable t) {
        }
        foot.setText((Speed.paused ? "⏸ 已暂停 · " : (Speed.scale != 1.0 ? "x" + Speed.scale + " · " : "")) + (Mem.strong ? "强锁 " + Mem.strongMs + "ms · " : "") + "结果 " + Mem.addr.size() + " · 冻结 " + Mem.frozenCount() + " · 触发 " + Trig.onCount() + (Trig.running() ? " 开" : " 关") + " · 速度 x" + Speed.scale + " · 发包 " + (Net.outOn ? "通" : "停") + " · 录制 " + (Rec.on ? "开" : "关"));
        if (tab == T_DESK) {
            desk();
        } else if (tab == T_DIAG) {
            diag();
        } else if (tab == T_HOME) {
            home();
        } else if (tab == T_PUR) {
            purify();
        } else if (tab == T_FS) {
            fsPage();
        } else if (tab == T_MEM) {
            mem();
        } else if (tab == T_BROWSE) {
            data();
        } else if (tab == T_STATUS) {
            status();
        } else if (tab == T_TXT) {
            txt();
        } else if (tab == T_SCRIPT) {
            script();
        } else if (tab == T_AUTO) {
            macro();
        } else if (tab == T_PROC) {
            proc();
        } else if (tab == T_EDIT) {
            editPage();
        } else if (tab == T_RES) {
            resPage();
        } else if (tab == T_HOOK) {
            hook();
        } else if (tab == T_PRE) {
            pre();
        } else if (tab == T_TOOL) {
            tools();
        } else if (tab == T_TREE) {
            treePage();
        } else if (tab == T_TRIG) {
            trigPage();
        } else if (tab == T_PACK) {
            packPage();
        } else if (tab == T_MCP) {
            mcp();
        } else if (tab == T_AI) {
            aiPage();
        } else {
            net();
        }
        if (tabChanged && Theme.anim) {
            try {
                body.setAlpha(0f);
                body.setTranslationX(dp(12));
                body.animate().alpha(1f).translationX(0f).setDuration(160).start();
            } catch (Throwable t) {
            }
        } else {
            try {
                body.setAlpha(1f);
                body.setTranslationX(0f);
            } catch (Throwable t) {
            }
        }
        final int sy = scrollY[tab];
        if (scroll != null) {
            scroll.post(new Runnable() {
                public void run() {
                    if (scroll != null) {
                        scroll.scrollTo(0, sy);
                    }
                }
            });
        }
    }

    static String shortPkg() {
        try {
            String p = act.getPackageName();
            return p.length() > 22 ? p.substring(0, 22) : p;
        } catch (Throwable t) {
            return "?";
        }
    }

    static String cls() {
        try {
            String c = act.getClass().getName();
            return c.length() > 46 ? c.substring(0, 46) : c;
        } catch (Throwable t) {
            return "";
        }
    }

    static EditText findIn;
    static final String[][] FIND = {
            {"搜值/改值/冻结", "内存"}, {"未知值怎么找", "内存"}, {"地址簿", "数据"},
            {"改金币", "内存"}, {"改血量", "内存"}, {"改文字", "文本"},
            {"点屏幕/连点", "动作"}, {"滑动", "动作"}, {"长按", "动作"},
            {"脚本", "脚本"}, {"抓包", "网络"}, {"弱网", "网络"}, {"停发包", "网络"},
            {"网页请求", "网络"}, {"改界面", "编辑"}, {"换图片", "编辑"}, {"网页元素", "编辑"},
            {"删控件", "编辑"}, {"改文件", "浏览"}, {"内存段", "浏览"}, {"资源替换", "资源"},
            {"钩子", "钩子"}, {"改返回值", "钩子"}, {"类查询", "工具"}, {"免黑屏截屏", "工具"},
            {"取色", "工具"}, {"找图", "工具"}, {"备份", "工具"}, {"导入", "工具"},
            {"进程", "进程"}, {"球不出现", "进程"}, {"变速", "工具"}, {"教程", "工具"},
            {"触发", "触发"}, {"定时任务", "触发"}, {"条件自动化", "触发"}, {"自动跑脚本", "触发"},
            {"模块没生效", "注入"}, {"注入日志", "注入"}, {"作用域被拦", "注入"}, {"诊断", "注入"}
    };

    static int deskMode;
    static String deskQ = "";

    static View.OnClickListener go(final int k) {
        return new View.OnClickListener() {
            public void onClick(View v) {
                tab = k;
                render();
            }
        };
    }

    static void pickTarget() {
        final Activity a = act;
        final ArrayList<Desk.App> ls = new ArrayList<Desk.App>();
        if (Desk.loading) {
            toast("还在扫描应用，稍等一下再点一次");
            Desk.load(a);
            return;
        }
        synchronized (Desk.class) {
            for (int i = 0; i < Desk.ALL.size(); i++) {
                Desk.App ap = Desk.ALL.get(i);
                if (ap.in) {
                    ls.add(ap);
                }
            }
        }
        if (ls.size() == 0) {
            toast("作用域里没有可启动的应用，先去下面加到作用域");
            return;
        }
        String[] nm = new String[ls.size()];
        for (int i = 0; i < ls.size(); i++) {
            nm[i] = ls.get(i).label + "  " + ls.get(i).pkg;
        }
        new AlertDialog.Builder(a).setTitle("打开哪个应用").setItems(nm, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (w < 0 || w >= ls.size()) {
                    return;
                }
                if (!Desk.open(a, ls.get(w).pkg)) {
                    toast("打不开，可能已卸载或不支持启动");
                }
            }
        }).show();
    }

    static void filterDlg() {
        final EditText e = inp("包名或名称关键字", deskQ, false);
        new AlertDialog.Builder(act).setTitle("筛选应用").setView(e).setPositiveButton("确定", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                deskQ = e.getText().toString().trim();
                render();
            }
        }).setNegativeButton("清空", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                deskQ = "";
                render();
            }
        }).show();
    }

    static void doExp() {
        final Activity a = act;
        toast("打包中…");
        Work.run(new Runnable() {
            public void run() {
                final String r = Backup.export(a);
                H.post(new Runnable() {
                    public void run() {
                        if (r.startsWith("ERR")) {
                            toast("导出失败：" + r.substring(4));
                            return;
                        }
                        String[] p = r.split("\\|");
                        String sz = "";
                        try {
                            sz = Desk.kb(Long.parseLong(p[2]));
                        } catch (Throwable t3) {
                            sz = "?";
                        }
                        info("备份已生成", "文件数 " + p[1] + " · 大小 " + sz + "\n" + p[0] + "\n\n把这个 zip 拷到新手机，用「从路径导入」或放进同一个 Download/TYXY 目录就能在备份列表里选。");
                        render();
                    }
                });
            }
        }, "tyxy-exp");
    }

    static void impPick(final boolean merge) {
        final Activity a = act;
        final ArrayList<String> ps = Backup.list(a);
        if (ps.size() == 0) {
            toast("还没备份文件。先点「导出备份」，或放到 Download/TYXY 下再刷新");
            return;
        }
        String[] nm = new String[ps.size()];
        for (int i = 0; i < ps.size(); i++) {
            String one = ps.get(i);
            int q = one.lastIndexOf('|');
            String path = q > 0 ? one.substring(0, q) : one;
            String cl = q > 0 ? one.substring(q + 1) : "0";
            long n = 0;
            try {
                n = Long.parseLong(cl);
            } catch (Throwable t3) {
                n = 0;
            }
            int s = path.lastIndexOf('/');
            nm[i] = (s >= 0 ? path.substring(s + 1) : path) + "  " + Desk.kb(n);
        }
        new AlertDialog.Builder(a).setTitle(merge ? "选择备份 · 并存合并" : "选择备份 · 覆盖").setItems(nm, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (w < 0 || w >= ps.size()) {
                    return;
                }
                String one = ps.get(w);
                int q = one.lastIndexOf('|');
                doImp(q > 0 ? one.substring(0, q) : one, merge);
            }
        }).show();
    }

    static void listBak() {
        final Activity a = act;
        final ArrayList<String> ps = Backup.list(a);
        if (ps.size() == 0) {
            toast("备份目录里没有 zip：" + Backup.out(a));
            return;
        }
        String[] nm = new String[ps.size()];
        for (int i = 0; i < ps.size(); i++) {
            String one = ps.get(i);
            int q = one.lastIndexOf('|');
            String path = q > 0 ? one.substring(0, q) : one;
            String cl = q > 0 ? one.substring(q + 1) : "0";
            long n = 0;
            try {
                n = Long.parseLong(cl);
            } catch (Throwable t3) {
                n = 0;
            }
            int s = path.lastIndexOf('/');
            nm[i] = (s >= 0 ? path.substring(s + 1) : path) + "  " + Desk.kb(n);
        }
        new AlertDialog.Builder(a).setTitle("备份列表（" + ps.size() + "）").setItems(nm, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (w < 0 || w >= ps.size()) {
                    return;
                }
                final String one = ps.get(w);
                int q = one.lastIndexOf('|');
                final String path = q > 0 ? one.substring(0, q) : one;
                new AlertDialog.Builder(act).setTitle("这个备份怎么用").setMessage(path).setPositiveButton("覆盖导入", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d2, int w2) {
                        doImp(path, false);
                    }
                }).setNeutralButton("并存导入", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d2, int w2) {
                        doImp(path, true);
                    }
                }).setNegativeButton("删除", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d2, int w2) {
                        if (Backup.del(path)) {
                            toast("已删除");
                            render();
                        } else {
                            toast("删不掉，可能没有存储权限");
                        }
                    }
                }).show();
            }
        }).show();
    }

    static void pathImp() {
        final EditText e = inp("备份 zip 的完整路径", "", false);
        new AlertDialog.Builder(act).setTitle("从路径导入").setView(e).setPositiveButton("覆盖", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                doImp(e.getText().toString().trim(), false);
            }
        }).setNeutralButton("并存", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                doImp(e.getText().toString().trim(), true);
            }
        }).setNegativeButton("取消", null).show();
    }

    static void doImp(final String path, final boolean merge) {
        final Activity a = act;
        if (path == null || path.length() == 0) {
            toast("路径是空的");
            return;
        }
        toast(merge ? "并存导入中…" : "覆盖导入中…");
        Work.run(new Runnable() {
            public void run() {
                final String r = Backup.imp(a, path, merge);
                H.post(new Runnable() {
                    public void run() {
                        if (r.startsWith("OK")) {
                            String[] p = r.split("\\|");
                            String b = "写入 " + p[1] + " 个";
                            if (p.length > 2) {
                                b = b + " · 跳过 " + p[2] + " 个";
                            }
                            toast("导入完成：" + b);
                            Cfg.load(a);
                            render();
                        } else {
                            toast(r.startsWith("ERR") ? ("导入失败：" + r.substring(4)) : r);
                        }
                    }
                });
            }
        }, "tyxy-imp");
    }

    static void copy(String txt, String what) {
        if (txt == null || txt.length() == 0) {
            toast("没有内容");
            return;
        }
        try {
            android.content.ClipboardManager cm = (android.content.ClipboardManager) act.getSystemService(android.content.Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(android.content.ClipData.newPlainText("tyxy", txt));
            toast(what + " 已复制（" + txt.length() + " 字）");
        } catch (Throwable t) {
            toast("复制失败 " + t);
        }
    }

    static void aiPage() {
        sec("AI 助手 · 免登录直连");
        body.addView(tv((Ai.busy() || Agent.busy() ? "执行中…" : "就绪") + modelHint(), 11, (Ai.busy() || Agent.busy()) ? WARN : ACC));
        body.addView(tv("直接说需求即可，它会自己调工具完成：搜内存、改值、冻结、注入开关、抓包看包、改包规则、点按、读文件等。每步动作和结果会在下面列出。", 10, SUB));
        body.addView(tv("直连公开接口，无需账号；返回 429 表示触发限流，稍后再试。能做的操作受当前接口授权级别约束，越权会被拒绝。", 10, SUB));

        aiMsgBox = col();
        body.addView(aiMsgBox);
        renderAiMsgs();

        LinearLayout inRow = row();
        aiInput = new EditText(act);
        aiInput.setTextSize(13);
        aiInput.setHint("问点什么，比如：这段数值该怎么找");
        aiInput.setTextColor(TXT);
        aiInput.setHintTextColor(SUB);
        aiInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        aiInput.setMaxLines(4);
        aiInput.setBackground(box(0xFF0A1218, 8, LINE));
        aiInput.setPadding(dp(8), dp(6), dp(8), dp(6));
        inRow.addView(aiInput, lp(1, dp(72), 1));
        body.addView(inRow);

        LinearLayout r1 = row();
        final boolean aiBusy = Ai.busy() || Agent.busy();
        r1.addView(acc(aiBusy ? "停止" : "发送", new View.OnClickListener() {
            public void onClick(View v) {
                if (Ai.busy() || Agent.busy()) {
                    Agent.stop();
                    return;
                }
                sendAi();
            }
        }), lp(0, dp(32), 1));
        r1.addView(btn("清空对话", new View.OnClickListener() {
            public void onClick(View v) {
                Ai.reset();
                Agent.clearActions();
                aiDraft = "";
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(r1);

        LinearLayout r2 = row();
        r2.addView(btn(aiReasonLabel(), new View.OnClickListener() {
            public void onClick(View v) {
                boolean now = "1".equals(Cfg.get("aireason", "0"));
                Cfg.put("aireason", now ? "0" : "1");
                render();
            }
        }), lp(0, dp(30), 1));
        r2.addView(btn("历史条数", new View.OnClickListener() {
            public void onClick(View v) {
                ask("保留历史条数", "上下文里带最近多少条对话（2~60）", String.valueOf(Cfg.getInt("aihist", 12)), new Done() {
                    public void ok(String s) {
                        try {
                            int n = Integer.parseInt(s.trim());
                            if (n < 2) {
                                n = 2;
                            }
                            if (n > 60) {
                                n = 60;
                            }
                            Cfg.put("aihist", String.valueOf(n));
                            toast("历史条数 " + n);
                            render();
                        } catch (Throwable t) {
                            toast("不是数字");
                        }
                    }
                });
            }
        }), lp(0, dp(30), 1));
        r2.addView(btn("接口地址", new View.OnClickListener() {
            public void onClick(View v) {
                ask("接口地址", "默认 https://chagpt.ai，留空恢复默认", Ai.endpoint(), new Done() {
                    public void ok(String s) {
                        String t = s == null ? "" : s.trim();
                        if (t.length() == 0) {
                            t = "https://chagpt.ai";
                        }
                        Cfg.put("aiurl", t);
                        toast("接口已改");
                        render();
                    }
                });
            }
        }), lp(0, dp(30), 1));
        body.addView(r2);
    }

    static void renderAiMsgs() {
        if (aiMsgBox == null) {
            return;
        }
        aiMsgBox.removeAllViews();
        java.util.ArrayList<Ai.Msg> ls = Ai.snapshot();
        for (int i = 0; i < ls.size(); i++) {
            Ai.Msg m = ls.get(i);
            bubble(aiMsgBox, m.role, m.content, m.reasoning);
        }
        java.util.ArrayList<String> acts = Agent.actions();
        for (int i = 0; i < acts.size(); i++) {
            actionBubble(aiMsgBox, acts.get(i));
        }
        if (Ai.busy() || Agent.busy()) {
            bubble(aiMsgBox, "assistant", aiDraft.length() > 0 ? aiDraft : "（正在生成…）", "");
        }
    }

    static void actionBubble(LinearLayout parent, String line) {
        LinearLayout wrap = new Box(act);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setGravity(Gravity.LEFT);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-2, -2);
        rp.topMargin = dp(6);
        LinearLayout b = col();
        b.setBackground(box(0x330A1218, 10, LINE));
        b.setPadding(dp(10), dp(6), dp(10), dp(6));
        b.addView(tv("🔧 AI 执行动作", 9, WARN));
        TextView ct = tv(line == null || line.length() == 0 ? "（空）" : line, 10, SUB);
        ct.setTextIsSelectable(true);
        b.addView(ct);
        wrap.addView(b, rp);
        parent.addView(wrap);
    }

    static void bubble(LinearLayout parent, String role, String text, String reasoning) {
        boolean me = "user".equals(role);
        LinearLayout wrap = new Box(act);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setGravity(me ? Gravity.RIGHT : Gravity.LEFT);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-2, -2);
        rp.topMargin = dp(6);
        LinearLayout b = col();
        b.setBackground(box(me ? 0x334CE0B3 : DIM, 10, me ? ACC : LINE));
        b.setPadding(dp(10), dp(7), dp(10), dp(7));
        b.addView(tv(me ? "我" : "AI", 9, me ? ACC : SUB));
        TextView ct = tv(text == null || text.length() == 0 ? "（空）" : text, 11, TXT);
        ct.setTextIsSelectable(true);
        b.addView(ct);
        if (reasoning != null && reasoning.length() > 0) {
            TextView rt = tv("思考：" + reasoning, 9, SUB);
            rt.setTextIsSelectable(true);
            b.addView(rt);
        }
        wrap.addView(b, rp);
        parent.addView(wrap);
    }

    static void sendAi() {
        String q = aiInput == null ? "" : aiInput.getText().toString().trim();
        if (q.length() == 0) {
            toast("先写内容");
            return;
        }
        aiDraft = "";
        Agent.clearActions();
        Agent.run(q, new Agent.Cb() {
            public void onAction(String name, String args, String result) {
                Work.ui(new Runnable() {
                    public void run() {
                        renderAiMsgs();
                    }
                });
            }

            public void onDone(boolean ok, String err, String answer) {
                if (ok) {
                    Ai.Msg um = new Ai.Msg("user", q, "");
                    Ai.Msg am = new Ai.Msg("assistant", answer, "");
                    appendHist(um, am);
                    aiDraft = answer;
                } else {
                    aiDraft = "";
                    toast("AI：" + err);
                }
                render();
            }
        });
        render();
    }

    static void appendHist(Ai.Msg um, Ai.Msg am) {
        Ai.append(um.role, um.content);
        Ai.append(am.role, am.content);
    }

    static String aiReasonLabel() {
        return "思考过程：" + ("1".equals(Cfg.get("aireason", "0")) ? "显示" : "隐藏");
    }

    static String modelHint() {
        int n = 0;
        try {
            org.json.JSONArray arr = Api.tools().optJSONArray("tools");
            if (arr != null) {
                n = arr.length();
            }
        } catch (Throwable t) {
        }
        String h = " · L" + Bridge.level + " · 工具" + n;
        if (Ai.model != null && Ai.model.length() > 0) {
            h += " · " + Ai.model;
        }
        return h;
    }

    static void mcp() {
        sec("AI 接口 · MCP / HTTP");
        body.addView(tv(Bridge.on ? ("运行中 · " + Bridge.urlLocal()) : "现在没开", 11, Bridge.on ? ACC : SUB));
        body.addView(tv("四种接法都能用：① 标准 MCP 客户端把 " + Bridge.urlLocal() + "mcp 当 Streamable HTTP 服务器（JSON-RPC 2.0，支持 initialize / tools/list / tools/call / 批量）；② 只支持老式 SSE 的客户端用 GET " + Bridge.urlLocal() + "sse；③ 普通程序 POST " + Bridge.urlLocal() + "call，body 是 {m,p}；④ 浏览器直接看 " + Bridge.urlLocal() + " 。", 10, SUB));
        boolean need = Bridge.pass() != null && Bridge.pass().length() > 0;
        body.addView(tv(need ? "现在需要认证：Authorization: Bearer 口令 / X-Api-Key: 口令 / 地址带 ?k=口令，三选一。接口路径不会再有登录页。" : "现在不需要认证（口令为空）：任何程序直接连就能用，适合只在 127.0.0.1 用。要防局域网上的别人，就把口令设上。", 10, need ? SUB : ACC));
        body.addView(tv("认证失败一律回 401 + JSON（带 WWW-Authenticate），不会是 HTML；成功 {ok:true,data}，失败 {ok:false,err,code}。", 10, SUB));
        body.addView(tv("网页/H5 改数值走这条：web.nums 拿序号和当前值 → web.set {i,v,lock:true} 改并用锁追写。改文字、存储、请求记录同理，全在 web.* 里。换目标应用：app.list 找包名 → app.open 拉起 → sys.info 确认。", 10, ACC));
        LinearLayout r1 = row();
        r1.addView(acc(Bridge.on ? "关掉接口" : "打开接口", new View.OnClickListener() {
            public void onClick(View v) {
                if (Bridge.on) {
                    Bridge.stop();
                    toast("接口已关");
                } else {
                    toast(Bridge.start());
                }
                render();
            }
        }), lp(0, dp(32), 1));
        r1.addView(btn("复制配置", new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    android.content.ClipboardManager cm = (android.content.ClipboardManager) act.getSystemService(android.content.Context.CLIPBOARD_SERVICE);
                    cm.setPrimaryClip(android.content.ClipData.newPlainText("tyxy", Bridge.confText()));
                    toast("配置已复制");
                } catch (Throwable t) {
                    toast("复制失败 " + t);
                }
            }
        }), lp(0, dp(32), 1));
        body.addView(r1);
        LinearLayout r2 = row();
        r2.addView(btn("地址与口令", new View.OnClickListener() {
            public void onClick(View v) {
                info("接口地址", "本机 " + Bridge.urlLocal() + "\n局域网 " + Bridge.urlLan() + "\n口令 " + (Bridge.pass().length() == 0 ? "（空，不需要认证）" : Bridge.pass()) + "\n级别 " + Bridge.level + "（0 只读 / 1 常规 / 2 全权）\n\n标准 MCP：POST " + Bridge.urlLocal() + "mcp\n  头 Authorization: Bearer 口令（口令为空就不用带）\n  头 Accept: application/json, text/event-stream\n\n老式 SSE：GET " + Bridge.urlLocal() + "sse?k=口令\n\n简单调用：POST " + Bridge.urlLocal() + "call\n  {\"m\":\"sys.info\",\"p\":{}}\n\n方法清单：GET " + Bridge.urlLocal() + "methods（每项带 JSON Schema）\n存活探针：GET " + Bridge.urlLocal() + "health（免认证）\nOpenAPI：GET " + Bridge.urlLocal() + "openapi.json");
            }
        }), lp(0, dp(30), 1));
        r2.addView(btn("复制给 AI", new View.OnClickListener() {
            public void onClick(View v) {
                copy(Bridge.brief(), "给 AI 的连接说明");
            }
        }), lp(0, dp(30), 1));
        body.addView(r2);
        LinearLayout r3 = row();
        r3.addView(btn("换端口", new View.OnClickListener() {
            public void onClick(View v) {
                ask("接口端口", "现在 " + Bridge.port() + "，1024 ~ 65535", String.valueOf(Bridge.port()), new Done() {
                    public void ok(String v1) {
                        try {
                            int p1 = Integer.parseInt(v1.trim());
                            if (p1 > 1023 && p1 < 65536) {
                                Bridge.setPort(p1);
                                toast(Bridge.on ? "端口改成 " + p1 + "，已重启" : "端口改成 " + p1);
                                render();
                            } else {
                                toast("端口范围不对");
                            }
                        } catch (Throwable t) {
                            toast("不是数字");
                        }
                    }
                });
            }
        }), lp(0, dp(30), 1));
        r3.addView(btn("换口令", new View.OnClickListener() {
            public void onClick(View v) {
                ask("接口口令", "外部调用要带的 Bearer 口令", Bridge.pass(), new Done() {
                    public void ok(String v1) {
                        try {
                            String p1 = v1 == null ? "" : v1.trim();
                            if (p1.length() > 0 && p1.length() < 4) {
                                toast("要么留空，要么至少 4 位");
                                return;
                            }
                            Bridge.setPass(p1);
                            toast(p1.length() == 0 ? "口令已清空，现在不需要认证" : "口令已改");
                            render();
                        } catch (Throwable t) {
                            toast("改失败 " + t);
                        }
                    }
                });
            }
        }), lp(0, dp(30), 1));
        body.addView(r3);
        LinearLayout r4 = row();
        r4.addView(acc("级别 " + Bridge.level, new View.OnClickListener() {
            public void onClick(View v) {
                Bridge.level = (Bridge.level + 1) % 3;
                Cfg.put("apilevel", String.valueOf(Bridge.level));
                toast("级别 " + Bridge.level + (Bridge.level == 0 ? " 只读" : Bridge.level == 1 ? " 常规" : " 全权"));
                render();
            }
        }), lp(0, dp(30), 1));
        r4.addView(btn("自测", new View.OnClickListener() {
            public void onClick(View v) {
                if (!Bridge.on) {
                    toast("接口没开");
                    return;
                }
                final String u = Bridge.urlLocal() + "methods";
                Work.run(new Runnable() {
                    public void run() {
                        String out;
                        java.net.HttpURLConnection c = null;
                        try {
                            c = (java.net.HttpURLConnection) new java.net.URL(u).openConnection();
                            c.setRequestProperty("Authorization", "Bearer " + Bridge.pass());
                            c.setConnectTimeout(4000);
                            c.setReadTimeout(4000);
                            int code = c.getResponseCode();
                            java.io.InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
                            try {
                                byte[] buf = new byte[8192];
                                int n = is == null ? 0 : is.read(buf);
                                out = "HTTP " + code + "\n" + (n > 0 ? new String(buf, 0, n) : "");
                            } finally {
                                try {
                                    if (is != null) {
                                        is.close();
                                    }
                                } catch (Throwable t) {
                                }
                            }
                        } catch (Throwable t) {
                            out = "请求失败 " + t;
                        } finally {
                            if (c != null) {
                                c.disconnect();
                            }
                        }
                        final String o1 = out.length() > 1200 ? out.substring(0, 1200) : out;
                        Work.ui(new Runnable() {
                            public void run() {
                                info("接口自测", o1);
                            }
                        });
                    }
                });
            }
        }), lp(0, dp(30), 1));
        body.addView(r4);
        LinearLayout r5 = row();
        r5.addView(btn("怎么接 MCP", new View.OnClickListener() {
            public void onClick(View v) {
                info("怎么接 MCP", Bridge.howTo() + "\n\n" + Bridge.skillText());
            }
        }), lp(0, dp(30), 1));
        r5.addView(btn("AI 调用记录", new View.OnClickListener() {
            public void onClick(View v) {
                info("AI 调用记录", Bridge.recentText(60) + "\n\n这就是 AI 完整任务链：按顺序调了哪些方法、带什么参数、各花多久。");
            }
        }), lp(0, dp(30), 1));
        body.addView(r5);
        LinearLayout r6 = row();
        r6.addView(btn("复制完整任务链", new View.OnClickListener() {
            public void onClick(View v) {
                copy(Bridge.recentText(200), "AI 任务链");
            }
        }), lp(0, dp(30), 1));
        r6.addView(btn("导出任务链文件", new View.OnClickListener() {
            public void onClick(View v) {
                String f = Bridge.saveRecent();
                if (f.startsWith("/")) {
                    info("已导出", f + "\n\n文件里是按顺序的完整调用链，可以直接发出去。");
                } else {
                    toast(f);
                }
            }
        }), lp(0, dp(30), 1));
        body.addView(r6);
        body.addView(tv("命中 " + Bridge.hits + " 次 · 最近错误：" + (Bridge.lastErr == null || Bridge.lastErr.length() == 0 ? "无" : Bridge.lastErr), 10, SUB));
    }

    static void desk() {
        final Activity a = act;
        final File dd = Io.dir(a);
        Desk.load(a);
        Desk.bindSeen(a);

        sec("悬浮球");
        final boolean bOn = !"0".equals(Cfg.get("ball", "1"));
        body.addView(tv("主球 " + (bOn ? "开着" : "关了") + " · 网页球 " + (Cfg.jsBall ? "开着（页面里也有一个）" : "只留系统球") + " · 层级：主球最高，其次其他球，再是主球面板，再是其他面板", 10, SUB));
        LinearLayout bl1 = row();
        bl1.addView(acc(bOn ? "关主球" : "开主球", new View.OnClickListener() {
            public void onClick(View v) {
                Cfg.put("ball", bOn ? "0" : "1");
                Ball.refresh();
                toast(bOn ? "主球已关" : "主球已开");
                render();
            }
        }), lp(0, dp(30), 1));
        bl1.addView(acc(Cfg.jsBall ? "关网页球" : "开网页球", new View.OnClickListener() {
            public void onClick(View v) {
                Cfg.put("jsball", Cfg.jsBall ? "0" : "1");
                toast(Cfg.jsBall ? "已关，页面里的球下次刷新消失" : "已开，刷新页面出现网页球");
                render();
            }
        }), lp(0, dp(30), 1));
        body.addView(bl1);
        LinearLayout bl2 = row();
        bl2.addView(btn("打开主面板", new View.OnClickListener() {
            public void onClick(View v) {
                Panel.show();
            }
        }), lp(0, dp(30), 1));
        bl2.addView(btn("球自检", new View.OnClickListener() {
            public void onClick(View v) {
                info("球自检", ballWhy(act));
            }
        }), lp(0, dp(30), 1));
        bl2.addView(btn("网页球自检", new View.OnClickListener() {
            public void onClick(View v) {
                WebBox.why();
            }
        }), lp(0, dp(30), 1));
        body.addView(bl2);
        body.addView(btn("球回到默认位置", new View.OnClickListener() {
            public void onClick(View v) {
                Cfg.put("bx", "");
                Cfg.put("by", "");
                Ball.refresh();
                toast("下次显示回到左边中部");
                render();
            }
        }), lp(0, dp(30), 0));

        sec("权限通道");
        body.addView(tv(Shk.status(a), 10, SUB));
        LinearLayout pm1 = row();
        pm1.addView(acc("申请 Shizuku", new View.OnClickListener() {
            public void onClick(View v) {
                boolean ok = Shk.request(act);
                toast(Shk.last);
                if (ok) {
                    render();
                }
            }
        }), lp(0, dp(30), 1));
        pm1.addView(btn("Shizuku 实测", new View.OnClickListener() {
            public void onClick(View v) {
                info("Shizuku 实测", Shk.probe());
            }
        }), lp(0, dp(30), 1));
        body.addView(pm1);
        LinearLayout pm2 = row();
        pm2.addView(acc("申请 Dhizuku", new View.OnClickListener() {
            public void onClick(View v) {
                boolean ok = Dz.request(act);
                toast(Dz.last);
                if (ok) {
                    render();
                }
            }
        }), lp(0, dp(30), 1));
        pm2.addView(btn("Dhizuku 实测", new View.OnClickListener() {
            public void onClick(View v) {
                String r = Dz.granted(a) ? Dz.exec("id") : "还没授权，先点「申请 Dhizuku」";
                info("Dhizuku 实测", r);
            }
        }), lp(0, dp(30), 1));
        body.addView(pm2);

        sec("运行日志");
        body.addView(tv("所有操作都记在这里（时间 + 事件），最多保留最近 9 万字符。打包、脚本、注入、授权都会写。", 10, SUB));
        final String rt = Rec.tail(12);
        body.addView(tv(rt.length() == 0 ? "还没有记录" : rt, 10, 0xFFB4C7D5));
        LinearLayout lg1 = row();
        lg1.addView(acc("复制最近 100 条", new View.OnClickListener() {
            public void onClick(View v) {
                copy(Rec.tail(100), "最近 100 条日志");
            }
        }), lp(0, dp(30), 1));
        lg1.addView(btn("复制最近 500 条", new View.OnClickListener() {
            public void onClick(View v) {
                copy(Rec.tail(500), "最近 500 条日志");
            }
        }), lp(0, dp(30), 1));
        body.addView(lg1);
        LinearLayout lg2 = row();
        lg2.addView(btn("导出日志文件", new View.OnClickListener() {
            public void onClick(View v) {
                String f = Rec.save(2000);
                if (f.startsWith("/")) {
                    info("日志已导出", f + "\n\n这个文件可以直接发出去。");
                } else {
                    toast(f);
                }
            }
        }), lp(0, dp(30), 1));
        lg2.addView(btn("清空", new View.OnClickListener() {
            public void onClick(View v) {
                Rec.clear();
                toast("已清空");
                render();
            }
        }), lp(0, dp(30), 1));
        body.addView(lg2);

        sec("运行模式");
        body.addView(tv(Mode.name(a) + " · " + Mode.sub(a), 11, Mode.isBox(a) ? SUB : ACC));
        body.addView(tv("判定依据：" + Mode.why(a) + "。第一次启动自动判一次，之后不自己变；想换随时点下面，功能不会因为换模式被关掉。", 10, SUB));
        LinearLayout rm = row();
        rm.addView(acc(Mode.isFull(a) ? "已是普通模式" : "切到普通模式", new View.OnClickListener() {
            public void onClick(View v) {
                Mode.set(a, Mode.FULL);
                toast("已切到普通模式：全功能，按 root + LSPosed 走");
                render();
            }
        }), lp(0, dp(30), 1));
        rm.addView(btn(Mode.isBox(a) ? "已是容器模式" : "切到容器模式", new View.OnClickListener() {
            public void onClick(View v) {
                Mode.set(a, Mode.BOX);
                toast("已切到容器模式：走 process_vm_readv 和净化/编辑这些能走的路");
                render();
            }
        }), lp(0, dp(30), 1));
        rm.addView(btn("重新检测", new View.OnClickListener() {
            public void onClick(View v) {
                Mode.set(a, Mode.AUTO);
                toast("已重新检测：" + Mode.name(a));
                render();
            }
        }), lp(-2, dp(30), 0));
        body.addView(rm);
        LinearLayout rm2 = row();
        rm2.addView(btn(Mode.isAble(a) ? "已是无障碍模式" : "切到无障碍模式", new View.OnClickListener() {
            public void onClick(View v) {
                Mode.set(a, Mode.ABLE);
                if (!Perm.able(a)) {
                    toast("还没开无障碍服务，下面点「无障碍」申请");
                } else {
                    toast("已切到无障碍模式：靠点屏幕和读界面干活");
                }
                render();
            }
        }), lp(0, dp(30), 1));
        rm2.addView(btn("权限与保活", new View.OnClickListener() {
            public void onClick(View v) {
                info("权限与保活", Perm.text(a) + "\n\n" + Perm.hint() + "\n\n缺：" + Perm.missing(a) + "\n\n" + Shk.status(a) + "\n\n" + Shk.hint());
            }
        }), lp(0, dp(30), 1));
        body.addView(rm2);
        LinearLayout rm3 = row();
        rm3.addView(btn(Perm.overlay(a) ? "悬浮窗 ✓" : "悬浮窗", new View.OnClickListener() {
            public void onClick(View v) {
                Perm.ask(a, Perm.OVERLAY);
            }
        }), lp(0, dp(30), 1));
        rm3.addView(btn(Perm.able(a) ? "无障碍 ✓" : "无障碍", new View.OnClickListener() {
            public void onClick(View v) {
                Perm.ask(a, Perm.ABLE);
            }
        }), lp(0, dp(30), 1));
        rm3.addView(btn(Perm.battery(a) ? "电池豁免 ✓" : "电池豁免", new View.OnClickListener() {
            public void onClick(View v) {
                Perm.ask(a, Perm.BATTERY);
            }
        }), lp(0, dp(30), 1));
        rm3.addView(btn(Shk.granted() ? "Shizuku ✓" : "Shizuku", new View.OnClickListener() {
            public void onClick(View v) {
                if (!Shk.request(a)) {
                    toast(Shk.last);
                } else {
                    toast("去 Shizuku 点允许");
                }
                render();
            }
        }), lp(-2, dp(30), 0));
        body.addView(rm3);
        LinearLayout rm4 = row();
        rm4.addView(btn(Dz.granted(a) ? "Dhizuku ✓" : "申请 Dhizuku", new View.OnClickListener() {
            public void onClick(View v) {
                if (!Dz.request(a)) {
                    toast(Dz.last);
                } else {
                    toast("去 Dhizuku 点允许");
                }
                render();
            }
        }), lp(0, dp(30), 1));
        rm4.addView(btn(Root.state == Root.OK ? "root ✓" : "申请 root", new View.OnClickListener() {
            public void onClick(View v) {
                toast("正在叫 root，第一次请在管理器里点允许");
                Work.run(new Runnable() {
                    public void run() {
                        Root.ask();
                        Work.ui(new Runnable() {
                            public void run() {
                                toast(Root.last);
                                render();
                            }
                        });
                    }
                }, "tyxy-rootask");
            }
        }), lp(0, dp(30), 1));
        rm4.addView(btn("一键申请", new View.OnClickListener() {
            public void onClick(View v) {
                toast(Gate.ask(a));
                render();
            }
        }), lp(0, dp(30), 1));
        rm4.addView(btn("三通道状态", new View.OnClickListener() {
            public void onClick(View v) {
                info("三条通道", Gate.text(a) + "\n\n" + Gate.hint());
            }
        }), lp(-2, dp(30), 0));
        rm4.addView(btn("Dhizuku 说明", new View.OnClickListener() {
            public void onClick(View v) {
                info("Dhizuku", Dz.hint() + "\n\n" + Dz.status(a) + "\n\n" + Root.hint() + "\n\n" + Root.status());
            }
        }), lp(-2, dp(30), 0));
        body.addView(rm4);

        sec("诊断与作用域");
        LinearLayout dg1 = row();
        dg1.addView(btn("导出日志", new View.OnClickListener() {
            public void onClick(View v) {
                toast(Diag2.export(a));
            }
        }), lp(0, dp(30), 1));
        dg1.addView(btn("作用域", new View.OnClickListener() {
            public void onClick(View v) {
                info("模块作用域", Scope.dump() + "\n\n" + Scope.hint());
            }
        }), lp(-2, dp(30), 0));
        body.addView(dg1);

        sec("文件与目录");
        body.addView(tv(Fs.status(), 10, SUB));
        body.addView(tv(Docs.status(), 10, SUB));
        LinearLayout fb1 = row();
        fb1.addView(btn("浏览目录", new View.OnClickListener() {
            public void onClick(View v) {
                ask("浏览目录", "填绝对路径", "/sdcard/Download", new Done() {
                    public void ok(String p1) {
                        info(p1, Fs.ls(p1));
                    }
                });
            }
        }), lp(0, dp(30), 1));
        fb1.addView(btn("私有目录", new View.OnClickListener() {
            public void onClick(View v) {
                ask("应用私有目录", "填包名", "", new Done() {
                    public void ok(String pkg) {
                        if (pkg.length() == 0) {
                            return;
                        }
                        info("/data/data/" + pkg, Fs.ls("/data/data/" + pkg));
                    }
                });
            }
        }), lp(0, dp(30), 1));
        fb1.addView(btn("改文件", new View.OnClickListener() {
            public void onClick(View v) {
                ask("改文件", "填文件绝对路径", "", new Done() {
                    public void ok(final String path) {
                        if (path.length() == 0) {
                            return;
                        }
                        final String[] items = new String[]{"看内容", "备份", "还原"};
                        new android.app.AlertDialog.Builder(a).setTitle(path).setItems(items, new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface d, int w) {
                                if (w == 0) {
                                    String c1 = Fs.read(path);
                                    info(path, c1 == null ? "读不到（要特权或授权目录）" : c1);
                                } else if (w == 1) {
                                    toast(Fix.bak(path));
                                } else {
                                    toast(Fix.restore(path));
                                }
                            }
                        }).show();
                    }
                });
            }
        }), lp(-2, dp(30), 0));
        body.addView(fb1);
        LinearLayout fb2 = row();
        fb2.addView(btn(Docs.ok() ? "目录 ✓" : "授权目录", new View.OnClickListener() {
            public void onClick(View v) {
                if (a instanceof Home) {
                    Docs.ask((Home) a);
                } else {
                    toast("这项要在模块首页的设置里点：这里没有系统的文件选择器回调");
                }
            }
        }), lp(0, dp(30), 1));
        fb2.addView(btn(Perm.storage(a) ? "全盘 ✓" : "所有文件", new View.OnClickListener() {
            public void onClick(View v) {
                Perm.ask(a, Perm.STORAGE);
            }
        }), lp(0, dp(30), 1));
        fb2.addView(btn("文件说明", new View.OnClickListener() {
            public void onClick(View v) {
                info("文件通道", Fs.status() + "\n\n" + Fs.hint() + "\n\n" + Docs.hint() + "\n\n" + Fix.hint());
            }
        }), lp(-2, dp(30), 0));
        body.addView(fb2);

        sec("无障碍模式能力");
        body.addView(tv(Able.status(), 10, Able.ready() ? ACC : SUB));
        body.addView(tv(Able.hint(), 10, SUB));
        LinearLayout ab = row();
        ab.addView(btn("读界面文字", new View.OnClickListener() {
            public void onClick(View v) {
                info("当前界面文字", Able.text());
            }
        }), lp(0, dp(30), 1));
        ab.addView(btn("按文字找", new View.OnClickListener() {
            public void onClick(View v) {
                ask("按文字找控件", "填界面上的文字，返回中心坐标", "", new Done() {
                    public void ok(String s1) {
                        info("查找「" + s1 + "」", Able.find(s1));
                    }
                });
            }
        }), lp(0, dp(30), 1));
        ab.addView(btn("按文字点", new View.OnClickListener() {
            public void onClick(View v) {
                ask("按文字点控件", "填界面上的文字，点了会真的按下", "", new Done() {
                    public void ok(String s2) {
                        boolean r = Able.click(s2);
                        toast(r ? Able.last : "没点到：" + Able.last);
                    }
                });
            }
        }), lp(-2, dp(30), 0));
        body.addView(ab);

        sec("隐身加固");
        final boolean full = Mode.isFull(a);
        Stealth.cfg();
        body.addView(tv(full ? "只在普通模式生效：把 native 库改成内存加载、加载完不留文件，减少被扫描到的路径。" : "容器模式下这三项本来就不适用（虚拟机里没有真 root），所以自动跳过，不影响任何其它功能。", 10, SUB));
        LinearLayout sk = row();
        sk.addView(tv("总开关", 10, TXT), lp(0, -2, 1));
        sk.addView(tv(Stealth.on ? "开 · 启动时按下面方式加载" : "关 · 走系统默认加载", 10, Stealth.on ? ACC : SUB), lp(-2, -2, 0));
        sk.addView(btn(Stealth.on ? "关掉" : "打开", new View.OnClickListener() {
            public void onClick(View v) {
                Stealth.setOn(!Stealth.on);
                toast(Stealth.on ? "已打开，下次启动生效" : "已关掉加固");
                render();
            }
        }), lp(-2, dp(28), 0));
        body.addView(sk);
        body.addView(tv("这次加载：" + (Stealth.how.length() == 0 ? "还没记录" : Stealth.how), 10, full ? ACC : SUB));
        LinearLayout st = row();
        st.addView(btn("看状态", new View.OnClickListener() {
            public void onClick(View v) {
                info("隐身加固状态", Stealth.status());
            }
        }), lp(0, dp(30), 1));
        st.addView(btn("看当前痕迹", new View.OnClickListener() {
            public void onClick(View v) {
                info("当前进程里能被扫到的痕迹", Stealth.traces());
            }
        }), lp(0, dp(30), 1));
        body.addView(st);

        sec("系统层（全屏接管 · 点屏幕）");
        body.addView(tv(Sys.status(), 10, Sys.isOn() ? ACC : SUB));
        body.addView(tv(Sys.hint(), 10, SUB));
        LinearLayout sy = row();
        sy.addView(acc(Sys.isOn() ? "收起系统层" : "展开系统层", new View.OnClickListener() {
            public void onClick(View v) {
                Sys.toggle();
                toast(Sys.isOn() ? "卡片外点一下就是点游戏一下" : "已收起系统层");
                render();
            }
        }), lp(0, dp(32), 1));
        sy.addView(btn("点击通道", new View.OnClickListener() {
            public void onClick(View v) {
                info("点屏幕走哪条路", Tap.hint() + "\n\n现在的记录：" + Tap.text() + (Tap.last.length() == 0 ? "" : ("\n\n最近一次：" + Tap.last)));
            }
        }), lp(0, dp(32), 1));
        body.addView(sy);

        sec("陀螺仪自瞄");
        body.addView(tv(Sens.aimText(), 10, Sens.aimOn ? ACC : SUB));
        body.addView(tv(Sens.aimHint(), 10, SUB));
        LinearLayout gy = row();
        gy.addView(acc(Sens.aimOn ? "关掉" : "打开", new View.OnClickListener() {
            public void onClick(View v) {
                Sens.setAim(!Sens.aimOn);
                toast(Sens.aimOn ? "开了，等脚本或透视给偏移" : "已关，偏移清零");
                render();
            }
        }), lp(0, dp(30), 1));
        gy.addView(btn("调灵敏度", new View.OnClickListener() {
            public void onClick(View v) {
                ask("陀螺仪灵敏度", "现在 " + Sens.aimK + "，越大推得越快。常用 0.0005 ~ 0.01", String.valueOf(Sens.aimK), new Done() {
                    public void ok(String s1) {
                        try {
                            float k = Float.parseFloat(s1.trim());
                            if (k > 0) {
                                Sens.aimK = k;
                                Cfg.put("sensaim_k", String.valueOf(k));
                                toast("灵敏度 " + k);
                            }
                        } catch (Throwable t) {
                            toast("这不是数字");
                        }
                        render();
                    }
                });
            }
        }), lp(0, dp(30), 1));
        gy.addView(btn("调衰减", new View.OnClickListener() {
            public void onClick(View v) {
                ask("每帧衰减", "现在 " + Sens.aimDecay + "（0.05 ~ 0.95）。越大越快收手，越小推得越久", String.valueOf(Sens.aimDecay), new Done() {
                    public void ok(String s2) {
                        try {
                            float dd2 = Float.parseFloat(s2.trim());
                            if (dd2 >= 0.05f && dd2 <= 0.95f) {
                                Sens.aimDecay = dd2;
                                Cfg.put("sensaim_d", String.valueOf(dd2));
                                toast("衰减 " + dd2);
                            } else {
                                toast("超出范围");
                            }
                        } catch (Throwable t) {
                            toast("这不是数字");
                        }
                        render();
                    }
                });
            }
        }), lp(-2, dp(30), 0));
        body.addView(gy);
        LinearLayout gx = row();
        gx.addView(btn("XY 互换", new View.OnClickListener() {
            public void onClick(View v) {
                Sens.aimSwap = !Sens.aimSwap;
                Cfg.put("sensaim_swap", Sens.aimSwap ? "1" : "0");
                toast(Sens.aimSwap ? "已互换" : "已恢复");
                render();
            }
        }), lp(0, dp(28), 1));
        gx.addView(btn("X 反向", new View.OnClickListener() {
            public void onClick(View v) {
                Sens.aimFlipX = !Sens.aimFlipX;
                Cfg.put("sensaim_fx", Sens.aimFlipX ? "1" : "0");
                render();
            }
        }), lp(0, dp(28), 1));
        gx.addView(btn("Y 反向", new View.OnClickListener() {
            public void onClick(View v) {
                Sens.aimFlipY = !Sens.aimFlipY;
                Cfg.put("sensaim_fy", Sens.aimFlipY ? "1" : "0");
                render();
            }
        }), lp(0, dp(28), 1));
        body.addView(gx);

        sec("值编码（SMI）");
        body.addView(tv(Smi.text(), 10, Smi.on ? ACC : SUB));
        body.addView(tv(Smi.hint(), 10, SUB));
        LinearLayout sv = row();
        sv.addView(acc(Smi.on ? "关掉" : "打开", new View.OnClickListener() {
            public void onClick(View v) {
                Smi.set(!Smi.on);
                toast(Smi.on ? "开启：搜索和写值按公式换算" : "关闭：回到原值");
                render();
            }
        }), lp(0, dp(30), 1));
        sv.addView(btn("改公式", new View.OnClickListener() {
            public void onClick(View v) {
                ask("值编码公式", "填两个数：乘数,加数。现在 " + Smi.num(Smi.mul) + "," + Smi.num(Smi.add), Smi.num(Smi.mul) + "," + Smi.num(Smi.add), new Done() {
                    public void ok(String s3) {
                        String t3 = s3.replace("，", ",").replace(" ", "");
                        int i3 = t3.indexOf(',');
                        if (i3 <= 0) {
                            toast("写成 2,1 这样");
                            return;
                        }
                        try {
                            double m3 = Double.parseDouble(t3.substring(0, i3));
                            double a3 = Double.parseDouble(t3.substring(i3 + 1));
                            Smi.setK(m3, a3);
                            toast("公式已改：" + Smi.num(m3) + "," + Smi.num(a3));
                        } catch (Throwable t) {
                            toast("不是数字");
                        }
                        render();
                    }
                });
            }
        }), lp(-2, dp(30), 0));
        body.addView(sv);

        sec("工作台");
        body.addView(tv("宿主 " + a.getPackageName() + " · pid " + android.os.Process.myPid() + " · 模块在这台机器上已注入", 10, SUB));

        LinearLayout r1 = row();
        r1.addView(acc("打开目标应用", new View.OnClickListener() {
            public void onClick(View v) {
                pickTarget();
            }
        }), lp(0, dp(34), 1));
        r1.addView(btn("复制包名", new View.OnClickListener() {
            public void onClick(View v) {
                Io.copy(a, a.getPackageName());
                toast("已复制");
            }
        }), lp(-2, dp(34), 0));
        r1.addView(btn("复制数据路径", new View.OnClickListener() {
            public void onClick(View v) {
                Io.copy(a, dd.getAbsolutePath());
                toast("已复制");
            }
        }), lp(-2, dp(34), 0));
        body.addView(r1);

        sec("作用域体检");
        int scN = Desk.scopeSize();
        int scInj = Desk.injectedCount();
        if (Desk.dirtyScope()) {
            body.addView(tv("名单不对劲：配置里写了 " + scN + " 个包，但真正注入成功过的只有 " + scInj + " 个。"
                    + "这多半是旧版本「移出」把通配撑成了全量名单，跟「已注入」是两回事。点下面一键收拾干净。", 9, WARN));
            LinearLayout fx = row();
            fx.addView(acc("一键收拾（只留实测注入）", new View.OnClickListener() {
                public void onClick(View v) {
                    int cut = Desk.pruneNever(act);
                    Desk.dedupe();
                    Desk.loaded = false;
                    Desk.load(act);
                    toast(cut == 0 ? "名单本来就是干净的" : ("已去掉 " + cut + " 个从没注入过的包"));
                    render();
                }
            }), lp(0, dp(32), 2));
            fx.addView(btn("改成通配", new View.OnClickListener() {
                public void onClick(View v) {
                    Cfg.put("packages", "*");
                    Cfg.allow = "*";
                    Desk.loaded = false;
                    Desk.load(act);
                    toast("已改成通配：所有应用都会尝试注入，用「移出」排除个别");
                    render();
                }
            }), lp(0, dp(32), 1));
            body.addView(fx);
        } else {
            body.addView(tv(scN == 0 ? "通配模式：所有应用都会尝试注入，没有白名单。想收紧就点下面的「只留已实测注入」。" : ("白名单 " + scN + " 个包 · 其中实测生效 " + scInj + " 个"), 10, scN == 0 ? SUB : ACC));
        }

        sec("作用域应用");
        int stInj = Desk.injectedCount();
        int stWild = Desk.wildCount();
        int stIn = Desk.inCount();
        String stTxt = "已装可启动 " + Desk.ALL.size() + " 个 · 实测生效 " + stInj + " 个";
        if (stWild > 0) {
            stTxt = stTxt + " · 通配覆盖 " + stWild + " 个（只是会去试，不等于生效）";
        } else {
            stTxt = stTxt + " · 白名单 " + stIn + " 个";
        }
        body.addView(tv(Desk.loading ? "扫描中…" : stTxt, 10, SUB));
        LinearLayout f1 = row();
        f1.addView(btn(deskMode == 0 ? "只看已生效/已勾选" : "看全部（含通配）", new View.OnClickListener() {
            public void onClick(View v) {
                deskMode = 1 - deskMode;
                render();
            }
        }), lp(0, dp(30), 1));
        f1.addView(btn(deskQ.length() == 0 ? "筛选…" : "筛选：" + deskQ, new View.OnClickListener() {
            public void onClick(View v) {
                filterDlg();
            }
        }), lp(0, dp(30), 1));
        f1.addView(btn("重新扫描", new View.OnClickListener() {
            public void onClick(View v) {
                Desk.loaded = false;
                Desk.load(a);
                toast("重新扫描中，一秒后再回来");
                render();
            }
        }), lp(0, dp(30), 1));
        body.addView(f1);

        int inj = Desk.injectedCount();
        int wild = Desk.wildCount();
        body.addView(tv("已实测注入 " + inj + " 个" + (wild > 0 ? " · 通配覆盖 " + wild + " 个（这些只是「会去试」，不代表已经生效）" : ""), 10, inj > 0 ? ACC : WARN));
        if (wild > 0) {
            body.addView(tv("现在是通配：所有应用都会尝试注入。列表里标「通配 · 未确认」的，是还没真正注入过的，不是已生效。"
                    + "想让作用域有明确边界，点下面的「只留已实测注入」。", 9, SUB));
        }
        LinearLayout f1b = row();
        f1b.addView(acc("只留已实测注入", new View.OnClickListener() {
            public void onClick(View v) {
                int n = Desk.keepInjected(a);
                if (n == 0) {
                    toast("还没有任何注入记录，先给一个应用勾上并打开它");
                    return;
                }
                toast("作用域已改成这 " + n + " 个，重启宿主生效");
                Desk.loaded = false;
                Desk.load(a);
                render();
            }
        }), lp(0, dp(30), 2));
        f1b.addView(btn("打开框架管理器", new View.OnClickListener() {
            public void onClick(View v) {
                toast("在容器的模块页里勾选应用；本页只是显示实测结果");
            }
        }), lp(0, dp(30), 1));
        body.addView(f1b);
        int shown = 0;
        String q = deskQ.toLowerCase(java.util.Locale.US);
        ArrayList<Desk.App> snap = new ArrayList<Desk.App>();
        synchronized (Desk.class) {
            snap.addAll(Desk.ALL);
        }
        {
            for (int i = 0; i < snap.size() && shown < 40; i++) {
                final Desk.App ap = snap.get(i);
                if (deskMode == 0 && ap.rank() > 1) {
                    continue;
                }
                if (q.length() > 0) {
                    String lp1 = ap.pkg == null ? "" : ap.pkg.toLowerCase(java.util.Locale.US);
                    String lb1 = ap.label == null ? "" : ap.label.toLowerCase(java.util.Locale.US);
                    if (lp1.indexOf(q) < 0 && lb1.indexOf(q) < 0) {
                        continue;
                    }
                }
                shown++;
                LinearLayout line = row();
                LinearLayout c2 = col();
                c2.addView(tv(ap.label, 12, TXT));
                c2.addView(tv(ap.pkg + " · " + ap.state(), 10, ap.injected ? ACC : (ap.inList ? TXT : SUB)));
                line.addView(c2, lp(0, -2, 1));
                line.addView(btn("开", new View.OnClickListener() {
                    public void onClick(View v) {
                        if (!Desk.open(a, ap.pkg)) {
                            toast("打不开");
                        }
                    }
                }), lp(-2, dp(30), 0));
                line.addView(btn(ap.denied ? "恢复" : (ap.in ? "移出" : "加入"), new View.OnClickListener() {
                    public void onClick(View v) {
                        Desk.scope(a, ap.pkg, !ap.in);
                        toast(ap.denied ? "已恢复：这个应用又会被尝试注入" : (ap.in ? "已排除，不再尝试注入它" : "已加入，重启宿主后生效"));
                        render();
                    }
                }), lp(-2, dp(30), 0));
                body.addView(line);
            }
        }
        if (shown == 0) {
            body.addView(tv(Desk.loading ? "还在扫，稍等再刷一次" : (deskMode == 0 ? "作用域里没有应用。点「看全部应用」挑一个加入，或者先在容器里勾选。" : "这个筛选没结果。"), 10, SUB));
        } else if (shown >= 40) {
            body.addView(tv("只显示前 40 个，用「筛选」缩小范围", 10, SUB));
        }

        sec("数据与配置");
        String[] fn = {"scripts.txt", "actions.txt", "hooks.txt", "macro.txt", "presets.txt", "triggers.txt", "book.txt", "locks.txt", "struct.txt", "flow.txt", "touch.txt"};
        String[] fl = {"脚本", "动作", "钩子", "编排", "预设", "触发", "书签", "锁定", "结构", "流程", "触控"};
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fn.length; i++) {
            int n = Desk.lines(a, fn[i]);
            if (n > 0) {
                if (sb.length() > 0) {
                    sb.append(" · ");
                }
                sb.append(fl[i]).append(' ').append(n);
            }
        }
        long[] sz = Desk.size(a, dd);
        body.addView(tv(sb.length() == 0 ? "还没有存数据" : sb.toString(), 10, TXT));
        body.addView(tv("文件 " + sz[0] + " 个 · 占用 " + Desk.kb(sz[1]), 10, SUB));
        body.addView(tv(dd.getAbsolutePath(), 10, SUB));
        LinearLayout g1 = row();
        g1.addView(btn("写脚本", go(T_SCRIPT)), lp(0, dp(32), 1));
        g1.addView(btn("动作编排", go(T_AUTO)), lp(0, dp(32), 1));
        g1.addView(btn("钩子", go(T_HOOK)), lp(0, dp(32), 1));
        g1.addView(btn("触发器", go(T_TRIG)), lp(0, dp(32), 1));
        body.addView(g1);
        LinearLayout g2 = row();
        g2.addView(btn("预设", go(T_PRE)), lp(0, dp(32), 1));
        g2.addView(btn("资源", go(T_RES)), lp(0, dp(32), 1));
        g2.addView(btn("网络", go(T_NET)), lp(0, dp(32), 1));
        g2.addView(btn("工具", go(T_TOOL)), lp(0, dp(32), 1));
        body.addView(g2);

        sec("备份与迁移");
        body.addView(tv("覆盖：清掉现有同名文件再写，换机恢复用这个。并存：保留现有条目，只补缺的，两份配置合并时用这个。备份落在 Download/TYXY。", 10, SUB));
        LinearLayout b1 = row();
        b1.addView(acc("导出备份", new View.OnClickListener() {
            public void onClick(View v) {
                doExp();
            }
        }), lp(0, dp(34), 1));
        b1.addView(btn("覆盖导入", new View.OnClickListener() {
            public void onClick(View v) {
                impPick(false);
            }
        }), lp(0, dp(34), 1));
        b1.addView(btn("并存导入", new View.OnClickListener() {
            public void onClick(View v) {
                impPick(true);
            }
        }), lp(0, dp(34), 1));
        body.addView(b1);
        LinearLayout b2 = row();
        b2.addView(btn("备份列表 / 删除", new View.OnClickListener() {
            public void onClick(View v) {
                listBak();
            }
        }), lp(0, dp(32), 1));
        b2.addView(btn("从路径导入", new View.OnClickListener() {
            public void onClick(View v) {
                pathImp();
            }
        }), lp(0, dp(32), 1));
        body.addView(b2);

        sec("开关");
        LinearLayout s1 = row();
        s1.addView(btn(Cfg.enabled ? "模块：开" : "模块：关", new View.OnClickListener() {
            public void onClick(View v) {
                Cfg.put("enabled", Cfg.enabled ? "0" : "1");
                toast(Cfg.enabled ? "已启用，重启宿主生效" : "已停用，重启宿主生效");
                render();
            }
        }), lp(0, dp(32), 1));
        s1.addView(btn(Cfg.autostart ? "自启：开" : "自启：关", new View.OnClickListener() {
            public void onClick(View v) {
                Cfg.put("autostart", Cfg.autostart ? "0" : "1");
                render();
            }
        }), lp(0, dp(32), 1));
        s1.addView(btn("网页数据台", go(T_BROWSE)), lp(0, dp(32), 1));
        body.addView(s1);
        LinearLayout s2 = row();
        s2.addView(btn("作用域全开", new View.OnClickListener() {
            public void onClick(View v) {
                Cfg.put("packages", "*");
                synchronized (Desk.class) {
                    for (int i = 0; i < Desk.ALL.size(); i++) {
                        Desk.ALL.get(i).in = Cfg.allowPkg(Desk.ALL.get(i).pkg);
                    }
                }
                toast("所有应用都会注入，重启宿主生效");
                render();
            }
        }), lp(0, dp(32), 1));
        s2.addView(btn("只留本应用", new View.OnClickListener() {
            public void onClick(View v) {
                Cfg.put("packages", a.getPackageName());
                synchronized (Desk.class) {
                    for (int i = 0; i < Desk.ALL.size(); i++) {
                        Desk.ALL.get(i).in = Cfg.allowPkg(Desk.ALL.get(i).pkg);
                    }
                }
                toast("只注入当前这个应用");
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(s2);

        sec("关于");
        TextView nm1 = tv("田园蜥蜴辅助", 14, ACC);
        nm1.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        body.addView(nm1);
        body.addView(tv("版本 " + Desk.ver(a), 10, TXT));
        body.addView(tv("作者 田园蜥蜴", 10, TXT));
        body.addView(tv("签名 " + Desk.fp(a) + " · 安装于 " + Desk.when(), 10, SUB));
        body.addView(tv("Android " + android.os.Build.VERSION.RELEASE + " · API " + android.os.Build.VERSION.SDK_INT + " · " + android.os.Build.MODEL, 10, SUB));
        body.addView(tv("容器内运行，不需要 root，也不改系统。数据在目标 App 自己的目录里，卸载目标 App 会一起没，重要配置记得导出备份。", 10, SUB));
    }

    static void home() {
        body.addView(tv("目标 " + shortPkg() + " · " + Mode.name(act), 10, SUB));
        body.addView(tv(cls(), 10, SUB));
        if (recent != null && recent.length() > 0) {
            LinearLayout rn = row();
            String[] rs = recent.split(",");
            int cnt = 0;
            for (int i = 0; i < rs.length && cnt < 5; i++) {
                int t = -1;
                try {
                    t = Integer.parseInt(rs[i].trim());
                } catch (Throwable th) {
                    continue;
                }
                if (t < 0 || t >= TN.length || t == T_HOME) {
                    continue;
                }
                rn.addView(btn(TN[t], go(t)), lp(0, dp(28), 1));
                cnt++;
            }
            if (cnt > 0) {
                body.addView(tv("最近去过", 10, SUB));
                body.addView(rn);
            }
        }

        if (findIn == null) {
            findIn = inp("想干什么？比如：冻结 / 改文字 / 抓包 / 找图", "", false);
        }
        LinearLayout f0 = row();
        add(f0, findIn, lp(0, dp(32), 1));
        f0.addView(acc("找", new View.OnClickListener() {
            public void onClick(View v) {
                String k = findIn.getText().toString().trim();
                if (k.length() == 0) {
                    toast("随便写两个字，比如 冻结");
                    return;
                }
                final ArrayList<String> hit = new ArrayList<String>();
                for (int i = 0; i < FIND.length; i++) {
                    if (FIND[i][0].contains(k) || k.contains(FIND[i][0])) {
                        hit.add(FIND[i][0] + " → " + FIND[i][1] + "页");
                    }
                }
                if (hit.isEmpty()) {
                    for (int i = 0; i < FN.length; i++) {
                        String all = (FN[i][0] + " " + FN[i][1] + " " + FN[i][2]).toLowerCase(java.util.Locale.US);
                        if (all.indexOf(k.toLowerCase(java.util.Locale.US)) >= 0) {
                            hit.add(FN[i][0] + " → " + FN[i][1] + "页");
                        }
                    }
                }
                if (hit.isEmpty()) {
                    toast("没找到，换个词：搜索/文字/点击/网络/编辑/资源/卡密/壳");
                    return;
                }
                String[] it = new String[hit.size()];
                for (int i = 0; i < hit.size(); i++) {
                    it[i] = hit.get(i);
                }
                new AlertDialog.Builder(act).setTitle("这些地方有").setItems(it, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface di, int k2) {
                        String p2 = hit.get(k2);
                        String pg = p2.substring(p2.indexOf("→ ") + 2, p2.length() - 1);
                        for (int t = 0; t < TN.length; t++) {
                            if (TN[t].equals(pg)) {
                                tab = t;
                                break;
                            }
                        }
                        render();
                    }
                }).show();
            }
        }), lp(-2, dp(32), 0));
        body.addView(f0);

        LinearLayout f1 = row();
        f1.addView(acc(Edit.on() ? "框选：开 · 去挑控件" : "框选控件（点一下挑）", new View.OnClickListener() {
            public void onClick(View v) {
                if (!Edit.on()) {
                    Edit.start(act);
                }
                tab = T_EDIT;
                render();
            }
        }), lp(0, dp(32), 2));
        f1.addView(btn("还原全部改动", new View.OnClickListener() {
            public void onClick(View v) {
                Edit.restoreAll();
                toast("已还原");
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(f1);

        LinearLayout f2 = row();
        f2.addView(acc("一键：去广告 + 过校验", new View.OnClickListener() {
            public void onClick(View v) {
                toast("正在配规则和校验直通…");
                Work.run(new Runnable() {
                    public void run() {
                        try {
                            Purify.load(shortPkg());
                            Purify.on = true;
                            Purify.keyblock = true;
                            Purify.out = true;
                            double n1 = Purify.preset();
                            Purify.save();
                            Purify.load(shortPkg());
                            Auth.load(null);
                            int n2 = Auth.applyAll(act);
                            Auth.jsonOn = true;
                            Auth.on = true;
                            Auth.save();
                            final int f1n = (int) n1;
                            final int f2n = n2;
                            Work.ui(new Runnable() {
                                public void run() {
                                    toast("广告规则 " + f1n + " 条 · 校验键 " + f2n + " 个，重启应用看效果");
                                    render();
                                }
                            });
                        } catch (Throwable t) {
                            Work.ui(new Runnable() {
                                public void run() {
                                    toast("出错了：" + t);
                                }
                            });
                        }
                    }
                }, "tyxy-one");
            }
        }), lp(0, dp(32), 2));
        f2.addView(btn("恢复默认", new View.OnClickListener() {
            public void onClick(View v) {
                Purify.on = false;
                Purify.out = false;
                Purify.save();
                Auth.off();
                Auth.jsonOn = false;
                Auth.save();
                toast("已关掉净化和直通");
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(f2);

        LinearLayout r1 = row();
        r1.addView(acc("运行脚本", new View.OnClickListener() {
            public void onClick(View v) {
                runScript();
            }
        }), lp(0, dp(34), 1));
        r1.addView(btn("停止", new View.OnClickListener() {
            public void onClick(View v) {
                Vm.stop = true;
                log("已请求停止");
            }
        }), lp(0, dp(34), 1));
        body.addView(r1);

        LinearLayout r2 = row();
        r2.addView(btn(Rec.on ? "录制：开" : "录制：关", new View.OnClickListener() {
            public void onClick(View v) {
                Rec.on = !Rec.on;
                render();
            }
        }), lp(0, dp(32), 1));
        r2.addView(btn("看日志" + (Rec.lines() > 0 ? "（" + Rec.lines() + "）" : ""), new View.OnClickListener() {
            public void onClick(View v) {
                String s = Rec.dump();
                if (s.length() == 0) {
                    toast("还没有记录。录制打开后，搜索、改值、冻结都会记一行");
                    return;
                }
                String[] ls = s.split("\n");
                int from = ls.length > 30 ? ls.length - 30 : 0;
                StringBuilder b = new StringBuilder();
                for (int i = from; i < ls.length; i++) {
                    b.append(ls[i]).append('\n');
                }
                new AlertDialog.Builder(act).setTitle("最近 " + (ls.length - from) + " 条（共 " + ls.length + "）").setMessage(b.toString())
                        .setPositiveButton("复制全部", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int w) {
                                Io.copy(act, Rec.dump());
                                toast("已复制到剪贴板");
                            }
                        }).setNeutralButton("清空", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        Rec.clear();
                        toast("清了");
                        render();
                    }
                }).setNegativeButton("关", null).show();
            }
        }), lp(0, dp(32), 1));
        body.addView(r2);
        LinearLayout r2b = row();
        r2b.addView(btn("录制→脚本", new View.OnClickListener() {
            public void onClick(View v) {
                String s = Rec.dump();
                if (s.length() == 0) {
                    toast("还没录制到操作");
                    return;
                }
                if (code == null) {
                    code = new EditText(act);
                }
                code.setText(s);
                tab = T_SCRIPT;
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(r2b);

        WebBox.home(body, act);

        sec("一键还原");
        LinearLayout rs = row();
        rs.addView(acc("解冻全部", new View.OnClickListener() {
            public void onClick(View v) {
                Mem.unfreezeAll();
                toast("冻结已清空");
                render();
            }
        }), lp(0, dp(30), 1));
        rs.addView(btn(Speed.paused ? "继续" : "暂停", new View.OnClickListener() {
            public void onClick(View v) {
                Speed.pause(!Speed.paused);
                toast(Speed.paused ? "已暂停" : "已继续");
                render();
            }
        }), lp(0, dp(30), 1));
        rs.addView(btn("停文本锁", new View.OnClickListener() {
            public void onClick(View v) {
                Txt.unlock();
                toast("文字锁定已停");
                render();
            }
        }), lp(0, dp(30), 1));
        body.addView(rs);
        LinearLayout rs2 = row();
        rs2.addView(btn("停动作", new View.OnClickListener() {
            public void onClick(View v) {
                Macro.stop();
                toast("动作已停");
                render();
            }
        }), lp(0, dp(30), 1));
        rs2.addView(btn("停脚本", new View.OnClickListener() {
            public void onClick(View v) {
                Vm.stop = true;
                toast("脚本已停");
                render();
            }
        }), lp(0, dp(30), 1));
        rs2.addView(btn("停触发", new View.OnClickListener() {
            public void onClick(View v) {
                Trig.stop();
                toast("触发的侦听已停");
                render();
            }
        }), lp(0, dp(30), 1));
        body.addView(rs2);

        LinearLayout rv = row();
        rv.addView(btn("按值区间筛", new View.OnClickListener() {
            public void onClick(View v) {
                if (Mem.addr.isEmpty()) {
                    toast("还没有结果");
                    return;
                }
                ask("只留值在这个区间的", "写法：10~100（含两头）、>100、<0.5。用来把没用的地址一次砍掉。", "", new Done() {
                    public void ok(String str) {
                        String t = str == null ? "" : str.trim().replace(" ", "");
                        if (t.length() == 0) {
                            return;
                        }
                        double lo = -Double.MAX_VALUE;
                        double hi = Double.MAX_VALUE;
                        try {
                            if (t.startsWith(">")) {
                                lo = Double.parseDouble(t.substring(1));
                            } else if (t.startsWith("<")) {
                                hi = Double.parseDouble(t.substring(1));
                            } else if (t.indexOf('~') > 0) {
                                String[] p = t.split("~");
                                lo = Double.parseDouble(p[0]);
                                hi = Double.parseDouble(p[1]);
                            } else {
                                double v = Double.parseDouble(t);
                                lo = v;
                                hi = v;
                            }
                        } catch (Throwable te) {
                            toast("写法看不懂，用 10~100 或 >100");
                            return;
                        }
                        final double flo = Math.min(lo, hi);
                        final double fhi = Math.max(lo, hi);
                        Work.run(new Runnable() {
                            public void run() {
                                final int cut = Mem.filterValue(flo, fhi, true);
                                Work.ui(new Runnable() {
                                    public void run() {
                                        toast("去掉 " + cut + " 条，剩 " + Mem.addr.size() + " 条");
                                        render();
                                    }
                                });
                            }
                        }, "tyxy-vfilter");
                    }
                });
            }
        }), lp(0, dp(30), 1));
        rv.addView(btn("排除这个区间", new View.OnClickListener() {
            public void onClick(View v) {
                if (Mem.addr.isEmpty()) {
                    toast("还没有结果");
                    return;
                }
                ask("把值在区间的踢掉", "写法同上：0~9 会把 0 到 9 的全清掉。", "", new Done() {
                    public void ok(String str) {
                        String t = str == null ? "" : str.trim().replace(" ", "");
                        if (t.length() == 0) {
                            return;
                        }
                        double lo;
                        double hi;
                        try {
                            if (t.indexOf('~') > 0) {
                                String[] p = t.split("~");
                                lo = Double.parseDouble(p[0]);
                                hi = Double.parseDouble(p[1]);
                            } else {
                                lo = hi = Double.parseDouble(t);
                            }
                        } catch (Throwable te) {
                            toast("写法看不懂，用 0~9");
                            return;
                        }
                        final double flo = Math.min(lo, hi);
                        final double fhi = Math.max(lo, hi);
                        Work.run(new Runnable() {
                            public void run() {
                                final int cut = Mem.filterValue(flo, fhi, false);
                                Work.ui(new Runnable() {
                                    public void run() {
                                        toast("去掉 " + cut + " 条，剩 " + Mem.addr.size() + " 条");
                                        render();
                                    }
                                });
                            }
                        }, "tyxy-vfilter2");
                    }
                });
            }
        }), lp(0, dp(30), 1));
        body.addView(rv);

        LinearLayout rt = row();
        rt.addView(btn("统一类型", new View.OnClickListener() {
            public void onClick(View v) {
                if (Mem.addr.isEmpty()) {
                    toast("还没有结果");
                    return;
                }
                final String[] nm = {"字节", "短整", "整数", "长整", "浮点", "双精度"};
                final int[] ts = {Mem.BYTE, Mem.SHORT, Mem.INT, Mem.LONG, Mem.FLOAT, Mem.DOUBLE};
                new AlertDialog.Builder(act).setTitle("全部按这个类型重读值").setItems(nm, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, final int w) {
                        Work.run(new Runnable() {
                            public void run() {
                                final int ok = Mem.retypeAll(ts[w]);
                                Work.ui(new Runnable() {
                                    public void run() {
                                        toast("已按 " + nm[w] + " 重读 " + ok + " 条");
                                        render();
                                    }
                                });
                            }
                        }, "tyxy-retype");
                    }
                }).show();
            }
        }), lp(0, dp(30), 1));
        if (Mem.prevCount() > 0) {
            rt.addView(btn("退回上次结果（" + Mem.prevCount() + "）", new View.OnClickListener() {
                public void onClick(View v) {
                    int n = Mem.popResults();
                    toast(n > 0 ? ("已退回 " + n + " 条") : "没有可退回的");
                    render();
                }
            }), lp(0, dp(30), 1));
        }
        body.addView(rt);

        LinearLayout rx = row();
        rx.addView(btn("异或加密值搜索", new View.OnClickListener() {
            public void onClick(View v) {
                xorDlg();
            }
        }), lp(0, dp(30), 1));
        rx.addView(btn("逐条试改", new View.OnClickListener() {
            public void onClick(View v) {
                probeGo();
            }
        }), lp(dp(6), dp(30), 1));
        body.addView(rx);

        LinearLayout rz = row();
        rz.addView(btn("范围：" + Mem.scopeName() + " " + (Mem.regionBytes() / 1048576) + "M", new View.OnClickListener() {
            public void onClick(View v) {
                Mem.cycleScope();
                toast("范围改成「" + Mem.scopeName() + "」，下次搜生效（" + Mem.regsCount() + " 个段 / "
                        + (Mem.regionBytes() / 1048576) + "M）");
                render();
            }
        }), lp(0, dp(30), 1));
        rz.addView(btn("看有哪些段", new View.OnClickListener() {
            public void onClick(View v) {
                regionList();
            }
        }), lp(dp(6), dp(30), 1));
        body.addView(rz);
        body.addView(tv("搜不到就换回「全部」；结果太多、太慢就缩到「只堆」或「只匿名段」。模块段里多是代码常量，一般不是游戏数值。", 8, SUB));

        if (Mem.undoCount() > 0) {
            body.addView(acc("撤销上一步（这次 " + Mem.undoCount() + " 条，还能退 " + Mem.undoDepth() + " 步）", new View.OnClickListener() {
                public void onClick(View v) {
                    toast("正在写回…");
                    Work.run(new Runnable() {
                        public void run() {
                            final int ok = Mem.undoLast();
                            Work.ui(new Runnable() {
                                public void run() {
                                    toast(ok > 0 ? ("已写回 " + ok + " 条原值") : "写回失败，可能地址已释放");
                                    render();
                                }
                            });
                        }
                    }, "tyxy-undo");
                }
            }));
            if (Mem.undoDepth() > 1) {
                body.addView(btn("一路退到底（共 " + Mem.undoDepth() + " 步）", new View.OnClickListener() {
                    public void onClick(View v) {
                        toast("正在全部写回…");
                        Work.run(new Runnable() {
                            public void run() {
                                final int ok = Mem.undoAll();
                                Work.ui(new Runnable() {
                                    public void run() {
                                        toast(ok > 0 ? ("已写回 " + ok + " 条") : "没有可写的");
                                        render();
                                    }
                                });
                            }
                        }, "tyxy-undoall");
                    }
                }));
            }
        }

        Diy.load(act);
        if (!Diy.acts.isEmpty()) {
            body.addView(tv("快捷动作（自动化页可增删）", 10, ACC));
            LinearLayout chip = row();
            int n = 0;
            for (int i = 0; i < Diy.acts.size(); i++) {
                final Diy.Act a2 = Diy.acts.get(i);
                chip.addView(btn(a2.name, new View.OnClickListener() {
                    public void onClick(View v) {
                        Vm.clear();
                        Vm.run(a2.code, act);
                        log("执行 " + a2.name);
                        tab = T_SCRIPT;
                        render();
                    }
                }), lp(0, dp(30), 1));
                if (++n % 3 == 0) {
                    body.addView(chip);
                    chip = row();
                }
            }
            body.addView(chip);
        }

        LinearLayout tg = row();
        tg.addView(acc("新手导航", new View.OnClickListener() {
            public void onClick(View v) {
                Guide.show(act);
            }
        }), lp(0, dp(30), 1));
        tg.addView(btn("别再自动弹", new View.OnClickListener() {
            public void onClick(View v) {
                Guide.mark(act);
                toast("已关掉自动弹出（多开环境会尽量写到共享目录；写不进去就只对当前实例生效）");
            }
        }), lp(0, dp(30), 1));
        tg.addView(btn("教程", new View.OnClickListener() {
            public void onClick(View v) {
                final String[] ts = new String[Guide.DOCS.length];
                for (int i = 0; i < ts.length; i++) {
                    ts[i] = Guide.DOCS[i][0];
                }
                new AlertDialog.Builder(act).setTitle("教程").setItems(ts, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        Guide.doc(act, w);
                    }
                }).show();
            }
        }), lp(0, dp(30), 1));
        body.addView(tg);

        LinearLayout r3 = row();
        r3.addView(btn(rec ? "结束取点" : "取点录制", new View.OnClickListener() {
            public void onClick(View v) {
                if (rec) {
                    stopRec();
                } else {
                    startRec();
                }
                render();
            }
        }), lp(0, dp(32), 1));
        r3.addView(btn(Touch.rapidOn ? "连点：开" : "连点器", new View.OnClickListener() {
            public void onClick(View v) {
                Touch.rapid(!Touch.rapidOn);
                toast("连点 " + (Touch.rapidOn ? "开" : "关"));
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(r3);

        body.addView(tv("日志", 10, ACC));
        homeLog = tv(tail(), 10, SUB);
        body.addView(homeLog);
        tickLog();
    }

    static void mem() {
        arRows.clear();
        int pfm = 0;
        String pft = "原生未加载";
        try {
            pfm = Native.pvmFlags();
            pft = pfm > 0 ? Native.pvmText() : (Native.ok ? "原生不可用" : "原生没加载（" + Native.msg + "）");
        } catch (Throwable tn) {
            pft = "原生状态未知";
        }
        boolean wOk = (pfm == 3) || (Mem.chan.indexOf(" rw") >= 0);
        body.addView(tv("读写通道：" + (Mem.chan.length() > 0 ? Mem.chan : (Mem.ro ? "只读" : "还没打开"))
                + " · " + pft + " · maps " + (Mem.mapsVia.length() > 0 ? Mem.mapsVia : "未读"), 9, wOk ? SUB : WARN));
        if (!wOk) {
            body.addView(tv("现在改不了内存：proc 打不开、原生也写不进。改值请走「净化」页的数据库/配置/网络三条，或用「编辑」页改界面，不需要内存权限。", 10, WARN));
        }
        if (Mem.note != null && Mem.note.length() > 0) {
            body.addView(tv(Mem.note, 10, Mem.state == Mem.FAIL ? WARN : ACC));
        }
        if (Mem.state == Mem.RUN) {
            body.addView(tv("扫描中 " + Mem.progress + "%", 10, WARN));
        }
        if (Mem.addr.size() > 80000) {
            body.addView(tv("结果 " + Mem.addr.size() + " 条，太多了：翻页会卡，也容易改错。建议先加条件（改类型、写范围）或用下面的「取交集」砍掉一半", 10, WARN));
        }
        if (Mem.hasLast) {
            String lt = "上次：" + Mem.name(Mem.lastT) + " " + Mem.fmt(Mem.lastA, Mem.lastT);
            if (Math.abs(Mem.lastB - Mem.lastA) > 0.000001) {
                lt = lt + " ~ " + Mem.fmt(Mem.lastB, Mem.lastT);
            }
            body.addView(btn(lt + "（点一下按这个条件再搜）", new View.OnClickListener() {
                public void onClick(View v) {
                    scanGo(Mem.lastA, Mem.lastB, Mem.lastMode, false, "re:" + Mem.lastA);
                }
            }), lp(-1, dp(30), 0));
        }
        LinearLayout qk = row();
        qk.addView(btn(Mem.strongState(), new View.OnClickListener() {
            public void onClick(View v) {
                Mem.setStrong(!Mem.strong, Mem.strongMs);
                saveLock();
                toast(Mem.strong ? "强锁已开 " + Mem.strongMs + "ms" : "强锁已关");
                render();
            }
        }), lp(0, dp(30), 1));
        qk.addView(btn("自检", new View.OnClickListener() {
            public void onClick(View v) {
                toast("正在测读/写，别动…");
                Work.run(new Runnable() {
                    public void run() {
                        final String r = Mem.selfTest();
                        Panel.toastUi("自检：" + r);
                    }
                }, "tyxy-self");
            }
        }), lp(0, dp(30), 1));
        qk.addView(btn("追写 " + Mem.fzFix, new View.OnClickListener() {
            public void onClick(View v) {
                toast(Mem.strongState() + " · 追写 " + Mem.fzFix + " · 失败 " + Mem.fzMiss + " · " + fzHint());
            }
        }), lp(0, dp(30), 1));
        body.addView(qk);
        LinearLayout vf = row();
        vf.addView(btn(Mem.verifyOn ? "回读校验：开（写完再读一遍）" : "回读校验：关（写得更快）", new View.OnClickListener() {
            public void onClick(View v) {
                Mem.verifyOn = !Mem.verifyOn;
                saveLock();
                toast(Mem.verifyOn ? "现在每次单条改都会回读确认" : "已关闭回读，写得快但不知道有没有生效");
                render();
            }
        }), lp(0, dp(28), 1));
        vf.addView(btn("值变了会亮黄", new View.OnClickListener() {
            public void onClick(View v) {
                toast("结果列表里，值跟上次不一样的行会标「← 刚变过」");
            }
        }), lp(0, dp(28), 1));
        body.addView(vf);
        if (!Mem.HIST.isEmpty()) {
            body.addView(tv("最近搜过（点一下重搜）", 10, SUB));
            HorizontalScrollView hh = new HorizontalScrollView(act);
            hh.setHorizontalScrollBarEnabled(false);
            LinearLayout hr = row();
            String[] hs = null;
            synchronized (Mem.HIST) {
                hs = Mem.HIST.toArray(new String[Mem.HIST.size()]);
            }
            for (int i = 0; i < hs.length && i < 10; i++) {
                final String e = hs[i];
                int c = e.indexOf(':');
                if (c <= 0) {
                    continue;
                }
                final int tt = (int) toD(e.substring(0, c));
                final double vv = toD(e.substring(c + 1));
                hr.addView(btn(Mem.name(tt) + " " + Mem.fmt(vv, tt), new View.OnClickListener() {
                    public void onClick(View v) {
                        Mem.start(tt, vv, 0, 0, false);
                        toast("重搜 " + Mem.fmt(vv, tt));
                        render();
                    }
                }), lp(-2, dp(26), 0));
            }
            hh.addView(hr);
            body.addView(hh);
        }
        body.addView(tv("常用值（一次写给全部结果）", 10, ACC));
        HorizontalScrollView vs = new HorizontalScrollView(act);
        LinearLayout vr = row();
        final double[] vs2 = {0, 1, -1, 99, 999, 9999, 99999, 999999, 9999999, 2147483647, -99999};
        for (int i = 0; i < vs2.length; i++) {
            final double k = vs2[i];
            TextView b = btn(String.valueOf((long) k), new View.OnClickListener() {
                public void onClick(View v) {
                    if (Mem.addr.isEmpty()) {
                        toast("还没有结果");
                        return;
                    }
                    int c = Mem.editFreezeAll(k);
                    toast("已写并锁 " + (long) k + " × " + c + (c < Mem.addr.size() ? "（超 512 只锁前 512）" : ""));
                    render();
                }
            });
            vr.addView(b, lp(-2, dp(26), 0));
        }
        String cq = Cfg.get("quick", "");
        if (cq.length() > 0) {
            String[] cqa = cq.split(",");
            for (int i = 0; i < cqa.length; i++) {
                final String raw = cqa[i].trim();
                if (raw.length() == 0) {
                    continue;
                }
                vr.addView(btn(raw, new View.OnClickListener() {
                    public void onClick(View v) {
                        if (Mem.addr.isEmpty()) {
                            toast("还没有结果");
                            return;
                        }
                        double dv = toD(raw);
                        int c = Mem.editFreezeAll(dv);
                        toast("已写并锁 " + raw + " × " + c);
                        render();
                    }
                }), lp(-2, dp(26), 0));
            }
        }
        vr.addView(btn("+ 自定义", new View.OnClickListener() {
            public void onClick(View v) {
                final EditText e = inp("用逗号隔开，比如 8888,666666,2147483647（留空就清掉）", Cfg.get("quick", ""), false);
                new AlertDialog.Builder(act).setTitle("自定义常用值").setView(e)
                        .setPositiveButton("保存", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int w) {
                                String sv = e.getText().toString().trim().replace(" ", "");
                                Cfg.put("quick", sv);
                                toast(sv.length() == 0 ? "已清掉自定义值" : "已保存，下次还在");
                                render();
                            }
                        }).setNegativeButton("取消", null).show();
            }
        }), lp(-2, dp(26), 0));
        vs.addView(vr);
        body.addView(vs);

        HorizontalScrollView hs = new HorizontalScrollView(act);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout tr = row();
        int[] ts = {Mem.INT, Mem.FLOAT, Mem.DOUBLE, Mem.LONG, Mem.SHORT, Mem.BYTE};
        for (int i = 0; i < ts.length; i++) {
            final int k = ts[i];
            TextView b = btn(Mem.name(k), new View.OnClickListener() {
                public void onClick(View v) {
                    Mem.typeAll = false;
                    Mem.type = k;
                    render();
                }
            });
            if (!Mem.typeAll && k == Mem.type) {
                b.setTextColor(Theme.onAcc());
                b.setBackground(box(ACC, 9, ACC));
            }
            tr.addView(b, lp(-2, -2, 0));
        }
        TextView allb = btn("全部(整/浮/双)", new View.OnClickListener() {
            public void onClick(View v) {
                Mem.typeAll = !Mem.typeAll;
                toast(Mem.typeAll ? "全类型：整数+浮点+双精度一次搜完，条数约 3 倍，但不用赌类型" : "回到单一类型");
                render();
            }
        });
        if (Mem.typeAll) {
            allb.setTextColor(Theme.onAcc());
            allb.setBackground(box(ACC, 9, ACC));
        }
        tr.addView(allb, lp(-2, -2, 0));
        hs.addView(tr);
        body.addView(hs);
        final String[] eng = Mem.engine();
        TextView engt = tv("引擎：" + eng[0] + " · " + eng[1] + "（点开看怎么搜）", 8, SUB);
        engt.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                engineDlg(eng);
            }
        });
        body.addView(engt);

        LinearLayout uk = row();
        uk.addView(btn("未知值：拍快照", new View.OnClickListener() {
            public void onClick(View v) {
                toast("正在拍快照，别乱动…");
                Work.run(new Runnable() {
                    public void run() {
                        final int c = Mem.snap();
                        Panel.toastUi("快照 " + c + " 个 · 回游戏让值变化，再点变了/没变/变大/变小");
                    }
                });
            }
        }), lp(0, dp(30), 1));
        final int[] um = {0, 1, 2, 3};
        String[] un = {"变了", "没变", "变大", "变小"};
        for (int i = 0; i < un.length; i++) {
            final int m = um[i];
            uk.addView(btn(un[i], new View.OnClickListener() {
                public void onClick(View v) {
                    if (Mem.snapCount() == 0) {
                        toast("先点「拍快照」");
                        return;
                    }
                    toast("筛 " + un[m] + "…");
                    Work.run(new Runnable() {
                        public void run() {
                            final int c = Mem.snapFilterT(m, Mem.type);
                            Work.ui(new Runnable() {
                                public void run() {
                                    toast("筛完 " + c + " 个 · " + Mem.name(Mem.type));
                                    render();
                                }
                            });
                        }
                    });
                }
            }), lp(0, dp(30), 1));
        }
        body.addView(uk);
        final String swork = Mem.snapWorkInfo();
        LinearLayout wk = row();
        wk.addView(btn("存下这条线索", new View.OnClickListener() {
            public void onClick(View v) {
                if (Mem.snapCount() <= 0) {
                    toast("还没有快照可存，先点「未知值：拍快照」");
                    return;
                }
                toast("正在存…");
                Work.run(new Runnable() {
                    public void run() {
                        final int n = Mem.snapSaveWork();
                        Work.ui(new Runnable() {
                            public void run() {
                                toast(n > 0 ? ("已存 " + n + " 条线索，重启应用后能接着筛") : "存失败（数据目录不可写）");
                                render();
                            }
                        });
                    }
                }, "tyxy-snapw");
            }
        }), lp(0, dp(30), 1));
        wk.addView(btn(swork.length() > 0 ? ("恢复线索（" + swork + "）") : "恢复线索（还没有存档）", new View.OnClickListener() {
            public void onClick(View v) {
                if (Mem.snapWorkInfo().length() == 0) {
                    toast("还没有存过线索");
                    return;
                }
                toast("正在恢复…");
                Work.run(new Runnable() {
                    public void run() {
                        final int n = Mem.snapLoadWork();
                        Work.ui(new Runnable() {
                            public void run() {
                                toast(n > 0 ? ("恢复了 " + n + " 条线索，点「变了 / 没变」接着筛") : "存档读不出来");
                                render();
                            }
                        });
                    }
                }, "tyxy-snapw2");
            }
        }), lp(0, dp(30), 1));
        body.addView(wk);
        body.addView(tv("不知道数值是多少就用这条路：先选类型（整数搜不到就试 FLOAT）→ 拍快照 → 回游戏玩一下 → 回来点「变了」→ 再玩一下再筛，几轮就剩几个。", 10, SUB));

        if (memV == null) {
            memV = inp("数值", "", true);
        }
        if (memB == null) {
            memB = inp("上限 / 间距", "", true);
        }
        if (memP == null) {
            memP = inp("文本 / 特征码", "", false);
        }
        if (memC == null) {
            memC = inp("可选", "", true);
        }

        HorizontalScrollView mh = new HorizontalScrollView(act);
        mh.setHorizontalScrollBarEnabled(false);
        LinearLayout mrw = row();
        String[] mn = {"数值", "范围", "模式码", "字符串", "组", "坐标"};
        for (int i = 0; i < mn.length; i++) {
            final int k = i;
            TextView b = btn(mn[i], new View.OnClickListener() {
                public void onClick(View v) {
                    mode = k;
                    render();
                }
            });
            if (k == mode) {
                b.setTextColor(Theme.onAcc());
                b.setBackground(box(ACC, 9, ACC));
            }
            mrw.addView(b, lp(-2, -2, 0));
        }
        mh.addView(mrw);
        body.addView(mh);

        if (mode == 0) {
            LinearLayout r1 = row();
            add(r1, memV, lp(0, dp(34), 1));
            r1.addView(acc("搜索", new View.OnClickListener() {
                public void onClick(View v) {
                    double x = num(memV);
                    scanGo(x, 0, 0, false, "search(" + Mem.type + ", " + Mem.fmt(x) + ")");
                }
            }), lp(-2, dp(34), 0));
            r1.addView(btn("多类型", new View.OnClickListener() {
                public void onClick(View v) {
                    double x = num(memV);
                    if (Mem.state == Mem.RUN) {
                        toast("还在扫，等它完或点停止");
                        return;
                    }
                    Mem.startAll(x);
                    Rec.add("searchAll(" + Mem.fmt(x) + ")");
                    tick();
                }
            }), lp(-2, dp(34), 0));
            body.addView(r1);
        } else if (mode == 1) {
            LinearLayout r1 = row();
            add(r1, memV, lp(0, dp(34), 1));
            add(r1, memB, lp(0, dp(34), 1));
            r1.addView(acc("范围", new View.OnClickListener() {
                public void onClick(View v) {
                    double a = num(memV);
                    double b = num(memB);
                    if (b < a) {
                        double t2 = a;
                        a = b;
                        b = t2;
                    }
                    scanGo(a, b, 1, false, "searchRange(" + Mem.type + ", " + Mem.fmt(a) + ", " + Mem.fmt(b) + ")");
                }
            }), lp(-2, dp(34), 0));
            body.addView(r1);
        } else if (mode == 2) {
            body.addView(tv("特征码：十六进制字节，?? 是通配。例 1F 8B ?? 00 ?? ?? 4D", 10, SUB));
            LinearLayout r1 = row();
            add(r1, memP, lp(0, dp(34), 1));
            r1.addView(acc("扫特征码", new View.OnClickListener() {
                public void onClick(View v) {
                    final String pat = memP.getText().toString().trim();
                    if (pat.length() == 0) {
                        toast("先写特征码");
                        return;
                    }
                    Work.run(new Runnable() {
                        public void run() {
                            final int n = Mem.aob(pat);
                            H.post(new Runnable() {
                                public void run() {
                                    toast("特征码命中 " + n);
                                    render();
                                }
                            });
                        }
                    });
                    Rec.add("aob(\"" + pat + "\")");
                    tick();
                }
            }), lp(-2, dp(34), 0));
            body.addView(r1);
        } else if (mode == 3) {
            LinearLayout r1 = row();
            add(r1, memP, lp(0, dp(34), 1));
            r1.addView(acc("UTF8", new View.OnClickListener() {
                public void onClick(View v) {
                    strGo(false);
                }
            }), lp(-2, dp(34), 0));
            r1.addView(btn("UTF16", new View.OnClickListener() {
                public void onClick(View v) {
                    strGo(true);
                }
            }), lp(-2, dp(34), 0));
            body.addView(r1);
            body.addView(tv("字符串命中后可在「浏览」页按地址改字节，改昵称、改公告都靠它。", 10, SUB));
        } else if (mode == 4) {
            body.addView(tv("一组值用分号隔开，间距=相邻值的字节距离。例 100;50;20 间距 4", 9, SUB));
            LinearLayout r1 = row();
            add(r1, memV, lp(0, dp(34), 1));
            add(r1, memB, lp(0, dp(34), 1));
            r1.addView(acc("组搜索", new View.OnClickListener() {
                public void onClick(View v) {
                    groupGo();
                }
            }), lp(-2, dp(34), 0));
            body.addView(r1);
        } else {
            body.addView(tv("坐标搜索：写 x1,x2,y1,y2,z1,z2 六个小数，按连续三个 float 找。人物坐标一般在 -3000 到 3000 之间。", 10, SUB));
            LinearLayout r1 = row();
            add(r1, memP, lp(0, dp(34), 1));
            r1.addView(acc("坐标搜索", new View.OnClickListener() {
                public void onClick(View v) {
                    vecGo();
                }
            }), lp(-2, dp(34), 0));
            body.addView(r1);
        }

        LinearLayout r3 = row();
        r3.addView(btn("再次 =", new View.OnClickListener() {
            public void onClick(View v) {
                double x = num(memV);
                scanGo(x, 0, 0, true, "refine(\"eq\")");
            }
        }), lp(0, dp(30), 1));
        r3.addView(btn("变大", new View.OnClickListener() {
            public void onClick(View v) {
                scanGo(0, 0, 2, true, "refine(\"inc\")");
            }
        }), lp(0, dp(30), 1));
        r3.addView(btn("变小", new View.OnClickListener() {
            public void onClick(View v) {
                scanGo(0, 0, 3, true, "refine(\"dec\")");
            }
        }), lp(0, dp(30), 1));
        body.addView(r3);

        LinearLayout r4 = row();
        r4.addView(btn("没变", new View.OnClickListener() {
            public void onClick(View v) {
                scanGo(0, 0, 4, true, "refine(\"same\")");
            }
        }), lp(0, dp(30), 1));
        r4.addView(btn("变了", new View.OnClickListener() {
            public void onClick(View v) {
                scanGo(0, 0, 5, true, "refine(\"changed\")");
            }
        }), lp(0, dp(30), 1));
        r4.addView(btn("停止", new View.OnClickListener() {
            public void onClick(View v) {
                Mem.stop();
                render();
            }
        }), lp(0, dp(30), 1));
        body.addView(r4);

        LinearLayout r5 = row();
        r5.addView(acc("全部写入", new View.OnClickListener() {
            public void onClick(View v) {
                ask("全部写入", Mem.addr.size() + " 个地址", "", new Done() {
                    public void ok(String s) {
                        double x = toD(s);
                        Mem.editAll(Smi.enc(x));
                        Rec.add("editAll(" + Mem.fmt(x) + ")");
                        render();
                    }
                });
            }
        }), lp(0, dp(32), 1));
        r5.addView(btn("+1", new View.OnClickListener() {
            public void onClick(View v) {
                Mem.editAdd(1);
                Rec.add("addAll(1)");
                render();
            }
        }), lp(0, dp(32), 1));
        r5.addView(btn("-1", new View.OnClickListener() {
            public void onClick(View v) {
                Mem.editAdd(-1);
                Rec.add("addAll(-1)");
                render();
            }
        }), lp(0, dp(32), 1));
        r5.addView(btn("x2", new View.OnClickListener() {
            public void onClick(View v) {
                Mem.editMul(2);
                Rec.add("editMul(2)");
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(r5);

        LinearLayout r6 = row();
        r6.addView(btn("清空", new View.OnClickListener() {
            public void onClick(View v) {
                Mem.reset();
                render();
            }
        }), lp(0, dp(30), 1));
        r6.addView(btn("保存地址", new View.OnClickListener() {
            public void onClick(View v) {
                saveAddr();
            }
        }), lp(0, dp(30), 1));
        r6.addView(btn("载入地址", new View.OnClickListener() {
            public void onClick(View v) {
                loadAddr();
            }
        }), lp(0, dp(30), 1));
        body.addView(r6);

        LinearLayout r7 = row();
        r7.addView(btn("记为静态", new View.OnClickListener() {
            public void onClick(View v) {
                memTags = Pre.tagsOf();
                toast(memTags.length() == 0 ? "没有可记录的静态地址" : "已记录 " + memTags.split(",").length + " 个");
                render();
            }
        }), lp(0, dp(30), 1));
        r7.addView(btn("重定位", new View.OnClickListener() {
            public void onClick(View v) {
                int n = Pre.applyTags(memTags);
                toast("重定位 " + n + " 个");
                render();
            }
        }), lp(0, dp(30), 1));
        r7.addView(btn("导出结果", new View.OnClickListener() {
            public void onClick(View v) {
                memExport();
            }
        }), lp(0, dp(30), 1));
        r7.addView(btn("指针", new View.OnClickListener() {
            public void onClick(View v) {
                if (Mem.addr.isEmpty()) {
                    toast("先搜一个地址");
                    return;
                }
                final long a = Mem.addrAt(0);
                toast("指针扫描中");
                Work.run(new Runnable() {
                    public void run() {
                        final int n = Mem.ptrScan(a, 0x10000);
                        H.post(new Runnable() {
                            public void run() {
                                toast("找到 " + n + " 个指针");
                                render();
                            }
                        });
                    }
                });
            }
        }), lp(0, dp(30), 1));
        body.addView(r7);

        LinearLayout r8 = row();
        r8.addView(acc("导入写值", new View.OnClickListener() {
            public void onClick(View v) {
                memImport();
            }
        }), lp(0, dp(30), 1));
        r8.addView(btn("全部改成", new View.OnClickListener() {
            public void onClick(View v) {
                if (Mem.addr.isEmpty()) {
                    toast("还没有结果");
                    return;
                }
                ask("全部改成", "当前 " + Mem.addr.size() + " 条都写成这个值", Mem.addr.size() > 0 ? Mem.fmt(Mem.peek(Mem.addrAt(0), Mem.typeAt(0)), Mem.typeAt(0)) : "", new Done() {
                    public void ok(String str) {
                        double v = parseNum(str.trim());
                        Mem.editAll(Smi.enc(v));
                        toast("已写 " + Mem.addr.size() + " 条 = " + Mem.fmt(v, Mem.type));
                        render();
                    }
                });
            }
        }), lp(0, dp(30), 1));
        r8.addView(btn("整体加减", new View.OnClickListener() {
            public void onClick(View v) {
                if (Mem.addr.isEmpty()) {
                    toast("还没有结果");
                    return;
                }
                ask("整体加减", "全部加这个数，负数就是减", "1", new Done() {
                    public void ok(String str) {
                        double v = parseNum(str.trim());
                        Mem.editAdd(v);
                        toast("已加 " + v);
                        render();
                    }
                });
            }
        }), lp(0, dp(30), 1));
        r8.addView(btn("整体乘", new View.OnClickListener() {
            public void onClick(View v) {
                if (Mem.addr.isEmpty()) {
                    toast("还没有结果");
                    return;
                }
                ask("整体乘", "全部乘这个数，比如 2 就是翻倍", "2", new Done() {
                    public void ok(String str) {
                        double v = parseNum(str.trim());
                        Mem.editMul(v);
                        toast("已乘 " + v);
                        render();
                    }
                });
            }
        }), lp(0, dp(30), 1));
        body.addView(r8);

        LinearLayout r9 = row();
        r9.addView(btn("存进地址簿", new View.OnClickListener() {
            public void onClick(View v) {
                if (Mem.addr.isEmpty()) {
                    toast("还没有结果");
                    return;
                }
                int max = Math.min(20, Mem.addr.size());
                for (int i = 0; i < max; i++) {
                    Book.add(act, "结果" + i, Mem.addrAt(i), Mem.typeAt(i));
                }
                toast("已存 " + max + " 条");
                render();
            }
        }), lp(0, dp(30), 1));
        r9.addView(btn("转成脚本", new View.OnClickListener() {
            public void onClick(View v) {
                memToScript();
            }
        }), lp(0, dp(30), 1));
        r9.addView(btn("导出地址簿", new View.OnClickListener() {
            public void onClick(View v) {
                Book.load(act);
                if (Book.list.isEmpty()) {
                    toast("地址簿是空的");
                    return;
                }
                StringBuilder b = new StringBuilder();
                for (int i = 0; i < Book.list.size(); i++) {
                    b.append(Book.list.get(i).line()).append("\n");
                }
                Io.copy(act, b.toString());
                String p = writeOut("txt", b.toString());
                toast(p.length() > 0 ? "已存 " + p : "已复制到剪贴板");
            }
        }), lp(0, dp(30), 1));
        body.addView(r9);

        LinearLayout r10 = row();
        r10.addView(btn("+100", new View.OnClickListener() {
            public void onClick(View v) {
                quickOp(100, 0, 0);
            }
        }), lp(0, dp(28), 1));
        r10.addView(btn("+1000", new View.OnClickListener() {
            public void onClick(View v) {
                quickOp(1000, 0, 0);
            }
        }), lp(0, dp(28), 1));
        r10.addView(btn("×10", new View.OnClickListener() {
            public void onClick(View v) {
                quickOp(0, 0, 10);
            }
        }), lp(0, dp(28), 1));
        r10.addView(btn("归零", new View.OnClickListener() {
            public void onClick(View v) {
                quickOp(0, 1, 0);
            }
        }), lp(0, dp(28), 1));
        body.addView(r10);

        String ws = "";
        try {
            ws = Mem.watchState();
        } catch (Throwable tw2) {
            ws = "";
        }
        if (ws.length() > 0) {
            LinearLayout wr = row();
            wr.addView(tv("正在一直盯：" + ws, 10, WARN), lp(0, -2, 1));
            wr.addView(btn("历史", new View.OnClickListener() {
                public void onClick(View v) {
                    if (Mem.WLOG.isEmpty()) {
                        toast("还没有变化记录，等它变一次再看");
                        return;
                    }
                    StringBuilder b = new StringBuilder();
                    int n = Mem.WLOG.size() > 20 ? 20 : Mem.WLOG.size();
                    for (int wi = 0; wi < n; wi++) {
                        b.append(Mem.WLOG.get(wi)).append("\n");
                    }
                    new AlertDialog.Builder(act).setTitle("最近 " + n + " 次变化（新在上）").setMessage(b.toString()).setPositiveButton("知道了", null).show();
                }
            }), lp(-2, dp(28), 0));
            wr.addView(btn("停", new View.OnClickListener() {
                public void onClick(View v) {
                    Mem.watchStop();
                    toast("已停掉一直盯");
                    render();
                }
            }), lp(-2, dp(28), 0));
            body.addView(wr);
        }

        LinearLayout cr = row();
        cr.addView(btn("存这一批（做交集用）", new View.OnClickListener() {
            public void onClick(View v) {
                int n = Mem.saveSet();
                toast(n <= 0 ? "现在没有结果可存" : ("记下 " + n + " 条，改个条件再搜一次，然后点「取交集」"));
                render();
            }
        }), lp(0, dp(30), 1));
        cr.addView(btn("取交集", new View.OnClickListener() {
            public void onClick(View v) {
                int n = Mem.setOp(0);
                toast(n < 0 ? "还没存过一批，先点左边的「存这一批」" : ("交集留下 " + n + " 条（两次都命中的才算）"));
                render();
            }
        }), lp(0, dp(30), 1));
        cr.addView(btn("取差集", new View.OnClickListener() {
            public void onClick(View v) {
                int n = Mem.setOp(1);
                toast(n < 0 ? "还没存过一批，先点左边的「存这一批」" : ("差集剩 " + n + " 条（这次有、上次没有的）"));
                render();
            }
        }), lp(0, dp(30), 1));
        body.addView(cr);

        LinearLayout cr2 = row();
        cr2.addView(btn("追静态指针链（找基址+偏移）", new View.OnClickListener() {
            public void onClick(View v) {
                chainDlg();
            }
        }), lp(0, dp(30), 1));
        cr2.addView(btn("清", new View.OnClickListener() {
            public void onClick(View v) {
                Mem.chainClear();
                render();
            }
        }), lp(-2, dp(30), 0));
        body.addView(cr2);
        if (Mem.chainRun) {
            body.addView(tv("正在追链（内存大的话十几秒），等它出结果", 10, WARN));
        } else if (Mem.CHAINOUT.size() > 0) {
            body.addView(tv(Mem.chainMsg, 10, SUB));
            for (int ci = 0; ci < Mem.CHAINOUT.size(); ci++) {
                final int ck = ci;
                TextView cb = btn(Mem.CHAINOUT.get(ci), new View.OnClickListener() {
                    public void onClick(View v) {
                        chainUse(ck);
                    }
                });
                cb.setTextColor(0xFFBFE3D2);
                cb.setBackground(box(0xFF121E1A, 9, 0xFF2A4A3E));
                cb.setOnLongClickListener(new View.OnLongClickListener() {
                    public boolean onLongClick(View v) {
                        chainMenu(ck);
                        return true;
                    }
                });
                body.addView(cb, lp(-1, -2, 0));
            }
        } else if (Mem.chainMsg.length() > 0) {
            body.addView(tv(Mem.chainMsg, 10, WARN));
        }
        Mem.pchainLoad();
        if (!Mem.PCHAIN.isEmpty()) {
            int okn = Mem.pchainCheck();
            final int pcn = Mem.PCHAIN.size();
            final int[] conf = new int[pcn];
            int agree = 0;
            for (int i = 0; i < pcn; i++) {
                long ai = i < Mem.PCA.size() ? Mem.PCA.get(i).longValue() : 0L;
                if (ai == 0L) {
                    continue;
                }
                int cc = 0;
                for (int j = 0; j < pcn; j++) {
                    if (i == j || !Mem.PCHAIN.get(j)[0].equals(Mem.PCHAIN.get(i)[0])) {
                        continue;
                    }
                    long aj = j < Mem.PCA.size() ? Mem.PCA.get(j).longValue() : 0L;
                    if (aj == ai) {
                        cc++;
                    }
                }
                conf[i] = cc;
                if (cc > 0) {
                    agree++;
                }
            }
            body.addView(tv("链库 " + pcn + " 条，现在 " + okn + " 条算得出来" + (agree > 0 ? ("，其中 " + agree + " 条有同组佐证（同名的另一条链指到同一个地址）") : "") + "：点一条设成唯一结果，长按出菜单。✔✔ 表示同组有另一条链指向它，可信度高", 10, okn < pcn ? WARN : SUB));
            for (int pi = 0; pi < Mem.PCHAIN.size() && pi < 40; pi++) {
                final int pk = pi;
                final boolean pok = pi < Mem.PCK.size() && Mem.PCK.get(pi).booleanValue();
                String pnm = Mem.PCHAIN.get(pi)[0];
                if (pnm.length() == 0) {
                    pnm = "（没名字）";
                }
                String phx = "";
                if (pok) {
                    long pa = pi < Mem.PCA.size() ? Mem.PCA.get(pi).longValue() : 0L;
                    String phs = Long.toHexString(pa);
                    if (phs.length() > 6) {
                        phs = phs.substring(phs.length() - 6);
                    }
                    phx = "  …" + phs;
                }
                String pmark = pok ? (pi < conf.length && conf[pi] > 0 ? "✔✔ " : "✔ ") : "✘ ";
                TextView pb = btn(pmark + pnm + phx, new View.OnClickListener() {
                    public void onClick(View v) {
                        long ad = pk < Mem.PCA.size() ? Mem.PCA.get(pk).longValue() : Mem.pchainResolve(pk);
                        if (ad == 0L) {
                            toast("这条解析不出来：基址变了或模块换了，重新追一次");
                            return;
                        }
                        int pt2 = Mem.pchainType(pk);
                        Mem.keepOnly(ad, pt2 == 0 ? Mem.type : pt2);
                        toast("0x" + Long.toHexString(ad) + " 已设成唯一结果");
                        render();
                    }
                });
                pb.setTextColor(pok ? 0xFF8FE3C0 : 0xFFE0A0A0);
                pb.setBackground(pok ? box(0xFF12251F, 9, 0xFF2C5A48) : box(0xFF241416, 9, 0xFF5A2C2C));
                pb.setOnLongClickListener(new View.OnLongClickListener() {
                    public boolean onLongClick(View v) {
                        pchainMenu(pk);
                        return true;
                    }
                });
                body.addView(pb, lp(-1, -2, 0));
            }
        }

        LinearLayout rr = row();
        rr.addView(btn("条件写（只改满足条件的）", new View.OnClickListener() {
            public void onClick(View v) {
                condDlg();
            }
        }), lp(0, dp(32), 1));
        rr.addView(btn("只留某个内存段", new View.OnClickListener() {
            public void onClick(View v) {
                regionDlg();
            }
        }), lp(0, dp(32), 1));
        body.addView(rr);

        LinearLayout rr2 = row();
        rr2.addView(btn("排序", new View.OnClickListener() {
            public void onClick(View v) {
                sortDlg();
            }
        }), lp(0, dp(30), 1));
        rr2.addView(btn("冻结管理 " + Mem.frozenCount() + " 条", new View.OnClickListener() {
            public void onClick(View v) {
                freezeDlg();
            }
        }), lp(0, dp(30), 1));
        rr2.addView(btn("去重", new View.OnClickListener() {
            public void onClick(View v) {
                Work.run(new Runnable() {
                    public void run() {
                        final int cut = Mem.dedupeAddr();
                        Work.ui(new Runnable() {
                            public void run() {
                                toast(cut == 0 ? "没有重复地址" : ("去掉 " + cut + " 条重复，剩 " + Mem.addr.size()));
                                render();
                            }
                        });
                    }
                }, "tyxy-dedupe");
            }
        }), lp(0, dp(30), 1));
        rr2.addView(btn("冻结组", new View.OnClickListener() {
            public void onClick(View v) {
                fzGroupDlg();
            }
        }), lp(0, dp(30), 1));
        body.addView(rr2);

        final String engSegs = Mem.addr.size() > 0 ? Mem.engineSegs() : "";
        if (engSegs.length() > 0) {
            final int engN = engSegs.split(",").length;
            LinearLayout rr3 = row();
            rr3.addView(btn("只留引擎段（" + engN + " 段）", new View.OnClickListener() {
                public void onClick(View v) {
                    engFilter(true);
                }
            }), lp(0, dp(30), 1));
            rr3.addView(btn("排除引擎段", new View.OnClickListener() {
                public void onClick(View v) {
                    engFilter(false);
                }
            }), lp(0, dp(30), 1));
            body.addView(rr3);
            body.addView(tv("引擎段：" + (engSegs.length() > 180 ? engSegs.substring(0, 180) + "…" : engSegs), 8, SUB));
        }

        LinearLayout rs = row();
        rs.addView(btn("存快照", new View.OnClickListener() {
            public void onClick(View v) {
                if (Mem.addr.isEmpty()) {
                    toast("还没有结果，没法存快照");
                    return;
                }
                ask("快照名字", "同一份快照可以反复对比：回游戏跑一圈，再点「对比快照」看哪些地址变了。", "s" + Mem.addr.size(), new Done() {
                    public void ok(String str) {
                        String nm = str == null ? "" : str.trim();
                        if (nm.length() == 0) {
                            return;
                        }
                        Work.run(new Runnable() {
                            public void run() {
                                final int n = Mem.snapSave(nm);
                                Work.ui(new Runnable() {
                                    public void run() {
                                        toast(n > 0 ? ("已存 " + n + " 条到快照 " + nm) : "存失败（数据目录不可写）");
                                        render();
                                    }
                                });
                            }
                        }, "tyxy-snapsave");
                    }
                });
            }
        }), lp(0, dp(30), 1));
        rs.addView(btn("对比快照", new View.OnClickListener() {
            public void onClick(View v) {
                final java.util.ArrayList<String> ls = Mem.snapList();
                if (ls.isEmpty()) {
                    toast("还没有快照，先点「存快照」");
                    return;
                }
                String[] names = ls.toArray(new String[ls.size()]);
                new AlertDialog.Builder(act).setTitle("选一个快照对比").setItems(names, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        final String nm = ls.get(w);
                        String[] md = {"值变了", "值没变", "变大了", "变小了", "恢复成结果", "删掉这个快照"};
                        new AlertDialog.Builder(act).setTitle("和 " + nm + " 比").setItems(md, new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d2, int w2) {
                                if (w2 == 5) {
                                    Mem.snapDrop(nm);
                                    toast("已删除 " + nm);
                                    render();
                                    return;
                                }
                                if (w2 == 4) {
                                    Work.run(new Runnable() {
                                        public void run() {
                                            final int n = Mem.snapLoad(nm);
                                            Work.ui(new Runnable() {
                                                public void run() {
                                                    toast(n > 0 ? ("已恢复 " + n + " 条结果（值按当前内存重读）") : "快照是空的");
                                                    render();
                                                }
                                            });
                                        }
                                    }, "tyxy-snapload");
                                    return;
                                }
                                final int mode = w2;
                                toast("正在对比 " + nm + "，别动…");
                                Work.run(new Runnable() {
                                    public void run() {
                                        final int kept = Mem.snapCompare(nm, mode);
                                        Work.ui(new Runnable() {
                                            public void run() {
                                                toast("对比完：留下 " + kept + " 条");
                                                render();
                                            }
                                        });
                                    }
                                }, "tyxy-snapcmp");
                            }
                        }).setNegativeButton("取消", null).show();
                    }
                }).setNegativeButton("取消", null).show();
            }
        }), lp(0, dp(30), 1));
        body.addView(rs);

        LinearLayout rb = row();
        rb.addView(btn("批量改（整页 / 前 500 条）", new View.OnClickListener() {
            public void onClick(View v) {
                if (Mem.addr.isEmpty()) {
                    toast("还没有结果");
                    return;
                }
                final int pageFrom = memPage * 40;
                final int pageTo = pageFrom + 40;
                final int capTo = 500;
                String[] md = {"这页 40 条：都设为", "这页 40 条：都加", "这页 40 条：都减",
                        "前 500 条：都设为", "前 500 条：都加", "前 500 条：都减"};
                new AlertDialog.Builder(act).setTitle("批量改（逐条回读确认）").setItems(md, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, final int w) {
                        boolean page = w < 3;
                        final int from = page ? pageFrom : 0;
                        final int to = page ? pageTo : capTo;
                        final int op = w % 3;
                        String tip = op == 0 ? "改成多少（每一条都设成这个值）" : op == 1 ? "加多少（每条在当前值上加）" : "减多少（每条在当前值上减）";
                        ask("批量改", tip + "\n范围：" + (from + 1) + " ~ " + Math.min(to, Mem.addr.size()) + " 条", "", new Done() {
                            public void ok(String str) {
                                final double v = toD(str);
                                Mem.batchStop = false;
                                toast("开始改；要中途停就点旁边的「停批量」");
                                Work.run(new Runnable() {
                                    public void run() {
                                        final int n = Mem.batch(from, to, op, v);
                                        Work.ui(new Runnable() {
                                            public void run() {
                                                toast("批量改完 " + n + " 条（回读一致的才算成功）");
                                                render();
                                            }
                                        });
                                    }
                                }, "tyxy-batch");
                            }
                        });
                    }
                }).setNegativeButton("取消", null).show();
            }
        }), lp(0, dp(30), 1));
        rb.addView(btn("停批量", new View.OnClickListener() {
            public void onClick(View v) {
                Mem.batchStop = true;
                toast("这批写完当前这条就停");
            }
        }), lp(-2, dp(30), 0));
        body.addView(rb);

        LinearLayout rbk = row();
        rbk.addView(btn("这批存书签（前 50 条）", new View.OnClickListener() {
            public void onClick(View v) {
                final int n = Math.min(50, Mem.addr.size());
                if (n <= 0) {
                    toast("还没有结果");
                    return;
                }
                ask("批量存书签", "一共 " + n + " 条，名字会存成「前缀1 … 前缀" + n + "」，以后在数据页能按名字定位", "批量", new Done() {
                    public void ok(String str) {
                        String pre = str == null ? "" : str.trim();
                        if (pre.length() == 0) {
                            pre = "批量";
                        }
                        int done = 0;
                        try {
                            done = Book.addMany(act, pre, n);
                        } catch (Throwable t) {
                        }
                        toast("已存 " + done + " 条书签，重开应用后会自动找回来");
                        render();
                    }
                });
            }
        }), lp(0, dp(30), 1));
        body.addView(rbk);

        if (memTags.length() > 0) {
            body.addView(tv("静态地址 " + memTags.split(",").length + " 个，可存进预设跨启动用", 10, WARN));
        }

        if (Mem.addr.size() > 0) {
            int szCache = Mem.addr.size();
            long kA = szCache > 0 ? Mem.addrAt(0) : 0;
            long kB = szCache > 0 ? Mem.addrAt(szCache / 2) : 0;
            long kC = szCache > 0 ? Mem.addrAt(szCache - 1) : 0;
            String rk = szCache + "|" + kA + "|" + kB + "|" + kC;
            if (!rk.equals(cRegKey)) {
                cRegKey = rk;
                cRegVal = Mem.regionStats(4);
            }
            String st = cRegVal;
            if (st.length() > 0) {
                body.addView(tv("结果分布在：" + st, 8, SUB));
            }
            String tk = rk + "|" + Mem.wgen;
            if (!tk.equals(cTopKey)) {
                cTopKey = tk;
                cTopVal = Mem.valueTop(6);
            }
            String vt = cTopVal;
            if (vt.length() > 0) {
                if (Mem.addr.size() > 30) {
                    body.addView(btn("值分布：" + vt + "（点开可剔除）", new View.OnClickListener() {
                        public void onClick(View v) {
                            valueDlg();
                        }
                    }), lp(-2, dp(28), 0));
                } else {
                    body.addView(tv("这批结果的值：" + vt, 8, SUB));
                }
            }
        }

        if (!Mem.ptr.isEmpty()) {
            body.addView(tv("指针（基址 → 值）", 10, ACC));
            for (int i = 0; i < Mem.ptr.size() && i < 6; i++) {
                long[] p = Mem.ptr.get(i);
                body.addView(tv("0x" + Long.toHexString(p[0]) + " -> 0x" + Long.toHexString(p[1]) + " 偏移 " + (Mem.ptrOff.get(i) >= 0 ? "+" : "") + Mem.ptrOff.get(i), 10, SUB));
            }
        }

        int n = Mem.addr.size();
        int per = 40;
        int pages = n > 0 ? (n + per - 1) / per : 1;
        if (memPage < 0) {
            memPage = 0;
        }
        if (memPage >= pages) {
            memPage = pages - 1;
        }
        int from = memPage * per;
        int to = from + per;
        if (to > n) {
            to = n;
        }
        if (n == 0) {
            body.addView(tv("没结果。单机：搜屏幕上的数字，回游戏让它变，再「再次 =」或「变大/变小」。联机：本地值只影响自己画面，服务端会纠正。", 10, SUB));
            LinearLayout z0 = row();
            z0.addView(btn("换类型再搜", new View.OnClickListener() {
                public void onClick(View v) {
                    final int[] ts = {Mem.SHORT, Mem.INT, Mem.LONG, Mem.FLOAT, Mem.DOUBLE};
                    final String[] tn = {"短整", "整数", "长整", "浮点", "双精度"};
                    new AlertDialog.Builder(act).setTitle("换成哪个类型再搜").setItems(tn, new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, final int w) {
                            ask("搜多少", "填屏幕上那个数字", "", new Done() {
                                public void ok(String str) {
                                    double v;
                                    try {
                                        v = Double.parseDouble(str.trim());
                                    } catch (Throwable te) {
                                        toast("要数字");
                                        return;
                                    }
                                    Mem.type = ts[w];
                                    scanGo(v, 0, 0, false, "search(" + ts[w] + ", " + Mem.fmt(v) + ")");
                                }
                            });
                        }
                    }).show();
                }
            }), lp(0, dp(30), 1));
            z0.addView(btn("异或搜索", new View.OnClickListener() {
                public void onClick(View v) {
                    xorDlg();
                }
            }), lp(dp(6), dp(30), 1));
            z0.addView(btn("拍快照走未知值", new View.OnClickListener() {
                public void onClick(View v) {
                    toast("正在拍快照，别乱动…");
                    Work.run(new Runnable() {
                        public void run() {
                            final int c = Mem.snap();
                            Panel.toastUi("快照 " + c + " 个 · 回游戏让值变化，再点变了/没变/变大/变小");
                        }
                    });
                }
            }), lp(dp(6), dp(30), 1));
            body.addView(z0);
            body.addView(tv("搜不到多半是三种情况：类型猜错（游戏常把整数用浮点存）、值被异或加密、值在服务端（本地改了会被纠正）。前两种点上面两个按钮就能解决。", 8, SUB));
        } else {
            LinearLayout hd = row();
            hd.addView(tv("结果 " + n + " · 第 " + (from + 1) + "~" + to + " 条 · 共 " + pages + " 页", 10, ACC), lp(0, -2, 1));
            if (n > per) {
                hd.addView(btn("只留这页", new View.OnClickListener() {
                    public void onClick(View v) {
                        int m2 = Mem.keepRange(memPage * 40, memPage * 40 + 40);
                        if (m2 < 0) {
                            toast("这页没东西");
                            return;
                        }
                        memPage = 0;
                        toast("只剩这页 " + m2 + " 条");
                        render();
                    }
                }), lp(-2, dp(26), 0));
            }
            body.addView(hd);
            LinearLayout ar = row();
            ar.addView(btn("自动刷新：" + (Cfg.arSec <= 0 ? "关" : (Cfg.arSec + " 秒")), new View.OnClickListener() {
                public void onClick(View v) {
                    if (Cfg.arSec <= 0) {
                        Cfg.arSec = 1;
                    } else if (Cfg.arSec == 1) {
                        Cfg.arSec = 2;
                    } else if (Cfg.arSec == 2) {
                        Cfg.arSec = 5;
                    } else {
                        Cfg.arSec = 0;
                    }
                    Cfg.put("autoref", String.valueOf(Cfg.arSec));
                    toast(Cfg.arSec <= 0 ? "自动刷新已关（点刷新才更新）" : ("每 " + Cfg.arSec + " 秒重读这一页的值，只更新文字，不重建页面"));
                    arSync();
                }
            }), lp(-2, dp(26), 0));
            ar.addView(tv("只重读当前页这 40 条，值变了能直接看到", 8, SUB), lp(0, -2, 1));
            body.addView(ar);
            final int f0 = from;
            final int t0 = to > Mem.addr.size() ? Mem.addr.size() : to;
            LinearLayout vfr = row();
            vfr.addView(btn("校验本页（哪些地址已经读不到）", new View.OnClickListener() {
                public void onClick(View v) {
                    final int a0 = f0;
                    final int b0 = t0;
                    toast("正在逐条读…");
                    Work.run(new Runnable() {
                        public void run() {
                            final int dead = Mem.pageDead(a0, b0);
                            final int cnt = b0 - a0;
                            Work.ui(new Runnable() {
                                public void run() {
                                    if (dead == 0) {
                                        toast("本页 " + cnt + " 条全都能读，地址还有效");
                                    } else {
                                        info("校验结果", "本页 " + cnt + " 条里有 " + dead + " 条读不到。\n\n常见原因：\n· 目标进程重启过（地址整体失效，只能重搜）\n· 这段内存被释放了（对象被回收、地图或关卡切换）\n· 这一页类型对不上（比如按双精度读一个 4 字节整数）\n\n接着用的话：能读的留下继续改，读不到的别浪费力气；实在不行就清空重搜。");
                                    }
                                }
                            });
                        }
                    }, "tyxy-vfy");
                }
            }), lp(0, dp(30), 1));
            vfr.addView(btn("清掉读不到的", new View.OnClickListener() {
                public void onClick(View v) {
                    final int n0 = Mem.addr.size();
                    if (n0 == 0) {
                        toast("现在没有结果");
                        return;
                    }
                    toast("正在逐条查 " + n0 + " 条，稍等…");
                    Work.run(new Runnable() {
                        public void run() {
                            long t0 = System.currentTimeMillis();
                            int dead = Mem.pruneDead();
                            final long ms = System.currentTimeMillis() - t0;
                            final int deadF = dead;
                            final int leftF = Mem.addr.size();
                            final boolean cut = Mem.pruneStop;
                            Work.ui(new Runnable() {
                                public void run() {
                                    toast((cut ? "中途停了：" : "清完：") + "去掉 " + deadF + " 条读不到的，剩 " + leftF + " 条（" + ms + "ms）");
                                    render();
                                }
                            });
                        }
                    }, "tyxy-prune");
                }
            }), lp(0, dp(30), 1));
            body.addView(vfr);
            if (n > 20000) {
                body.addView(tv("结果偏多（" + n + " 条）：回游戏让这个数字变一下，再回来点「再次 =」或「变大 / 变小」，几轮就剩几十条。也可以点上面「只留这页」先圈住一段。", 10, WARN));
            } else if (n > 60) {
                body.addView(tv("还剩 " + n + " 条：再让数字变一次点「再次 =」还能再缩；急着用就直接「改」或「冻」。", 10, SUB));
            } else if (n > 0) {
                body.addView(tv("只剩 " + n + " 条：直接「改」成目标值，或「冻」住不让它变；想下次还能找到就点「书」存进地址簿（长按行有更多）。", 10, ACC));
            }
        }
        for (int i = from; i < to; i++) {
            final int k = i;
            final long p = Mem.addrAt(i);
            final int t = Mem.typeAt(i);
            final boolean smode = Mem.strMode;
            final String sx = smode ? Mem.strAt(p, Mem.strWide, 160) : "";
            LinearLayout line = row();
            LinearLayout l2 = col();
            final TextView vTv;
            if (smode) {
                vTv = tv("\"" + (sx.length() == 0 ? "（读不出）" : sx) + "\"", 12, TXT);
                l2.addView(vTv);
            } else {
                boolean ch = false;
                double vv = 0;
                try {
                    vv = Mem.track(i, p, t);
                    ch = Mem.CHANGED[i];
                } catch (Throwable tv1) {
                    vv = Mem.peek(p, t);
                }
                boolean lk = false;
                try {
                    lk = Mem.isFrozen(p);
                } catch (Throwable tl) {
                }
                vTv = tv(Mem.fmt(vv) + "  [" + Mem.name(t) + "]" + (lk ? "  [锁]" : "") + (ch ? "  ← 刚变过" : ""), 12, ch ? 0xFFFFD479 : TXT);
                l2.addView(vTv);
            }
            l2.addView(tv("0x" + Long.toHexString(p), 10, SUB));
            line.addView(l2, lp(0, -2, 1));
            if (!smode) {
                arRows.add(new Object[]{vTv, Long.valueOf(p), Integer.valueOf(t), Integer.valueOf(i)});
            }
            if (smode) {
                line.addView(btn("改字", new View.OnClickListener() {
                    public void onClick(View v) {
                        ask("改成什么字", "原文字：" + sx + "\n长度不能超过原来，超了会被截断", sx, new Done() {
                            public void ok(String ns) {
                                int cap = Mem.strWide ? (sx.length() + 1) * 2 : bytesOf(sx) + 1;
                                int r = Mem.writeStr(p, ns, Mem.strWide, cap);
                                if (r == 0) {
                                    toast("已写入（超长会截断）");
                                } else {
                                    toast("写不进去，可能这页是只读数据");
                                }
                                render();
                            }
                        });
                    }
                }), lp(-2, dp(30), 0));
            } else {
                line.addView(btn("改", new View.OnClickListener() {
                    public void onClick(View v) {
                        Pick.num(act, "0x" + Long.toHexString(p) + " · " + Mem.name(t), Mem.peek(p, t), new Pick.Done() {
                            public void ok(String s) {
                                double x = toD(s);
                                boolean ok = Mem.writeSafe(p, t, Smi.enc(x));
                                Rec.add("set(" + k + ", " + Mem.fmt(x) + ")");
                                vTv.setText(rowText(p, t, k));
                                toast(ok ? "已写入并回读确认" : "写了但回读不一样：这条可能是只读/会被立刻改回");
                            }
                        });
                    }
                }), lp(-2, dp(30), 0));
            }
            if (!Cfg.lean) {
                line.addView(btn("附近", new View.OnClickListener() {
                    public void onClick(View v) {
                        nearbyDlg(p);
                    }
                }), lp(-2, dp(30), 0));
            }
            if (smode) {
                body.addView(line, lp(-1, -2, 0));
                continue;
            }
            if (!Cfg.lean) {
                line.addView(btn("改+锁", new View.OnClickListener() {
                    public void onClick(View v) {
                        Pick.num(act, "改成并锁住", Mem.peek(p, t), new Pick.Done() {
                            public void ok(String s2) {
                                Mem.editFreezeRow(k, toD(s2));
                                Rec.add("set(" + k + ", " + s2 + ") freeze(" + k + ")");
                                vTv.setText(rowText(p, t, k));
                                toast("已写并锁");
                            }
                        });
                    }
                }), lp(-2, dp(30), 0));
            }
            if (!Cfg.lean) {
                line.addView(btn("-", new View.OnClickListener() {
                    public void onClick(View v) {
                        Mem.write(p, t, Mem.peek(p, t) - 1);
                        vTv.setText(rowText(p, t, k));
                    }
                }), lp(-2, dp(30), 0));
                line.addView(btn("类", new View.OnClickListener() {
                    public void onClick(View v) {
                        typeDlg(p, t);
                    }
                }), lp(-2, dp(30), 0));
            }
            if (!Cfg.lean) {
                line.addView(btn("书", new View.OnClickListener() {
                    public void onClick(View v) {
                        final EditText nm = inp("给这个地址起个名（比如 金币）", "", false);
                        new AlertDialog.Builder(act).setTitle("存进地址簿 0x" + Long.toHexString(p)).setView(nm)
                                .setPositiveButton("存", new DialogInterface.OnClickListener() {
                                    public void onClick(DialogInterface di, int w) {
                                        String s2 = nm.getText().toString().trim();
                                        Book.add(act, s2.length() == 0 ? "0x" + Long.toHexString(p) : s2, p, t);
                                        toast("已存，数据页能直接读/写/锁");
                                        render();
                                    }
                                }).setNegativeButton("取消", null).show();
                    }
                }), lp(-2, dp(30), 0));
            }
            line.addView(btn(Mem.isFrozen(p) ? "解" : "冻", new View.OnClickListener() {
                public void onClick(View v) {
                    if (Mem.isFrozen(p)) {
                        Mem.unfreeze(p);
                    } else {
                        Mem.freeze(p, t, Mem.peek(p, t));
                        Rec.add("freeze(" + k + ")");
                    }
                    render();
                }
            }), lp(-2, dp(30), 0));
            if (Cfg.lean) {
                line.addView(btn("⋯", new View.OnClickListener() {
                    public void onClick(View v) {
                        watchMenu(p, t, k);
                    }
                }), lp(-2, dp(30), 0));
            }
            line.setOnLongClickListener(new View.OnLongClickListener() {
                public boolean onLongClick(View v) {
                    watchMenu(p, t, k);
                    return true;
                }
            });
            body.addView(line);
        }
        if (n > per) {
            LinearLayout mr = row();
            mr.addView(btn("< 上一页", new View.OnClickListener() {
                public void onClick(View v) {
                    if (memPage > 0) {
                        memPage--;
                        render();
                    }
                }
            }), lp(0, dp(32), 1));
            mr.addView(btn((memPage + 1) + " / " + pages, new View.OnClickListener() {
                public void onClick(View v) {
                    ask("跳到第几页", "共 " + pages + " 页，填 1~" + pages + "；填 0 回第一页", String.valueOf(memPage + 1), new Done() {
                        public void ok(String str) {
                            int pg;
                            try {
                                pg = Integer.parseInt(str.trim());
                            } catch (Throwable te) {
                                toast("要整数");
                                return;
                            }
                            if (pg < 1) {
                                pg = 1;
                            }
                            if (pg > pages) {
                                pg = pages;
                            }
                            memPage = pg - 1;
                            render();
                        }
                    });
                }
            }), lp(dp(70), dp(32), 0));
            mr.addView(btn("下一页 >", new View.OnClickListener() {
                public void onClick(View v) {
                    if (memPage < pages - 1) {
                        memPage++;
                        render();
                    }
                }
            }), lp(0, dp(32), 1));
            body.addView(mr);
        }
        bookSection();
    }

    static String rowText(long p, int t, int i) {
        double vv;
        try {
            vv = Mem.track(i, p, t);
        } catch (Throwable te) {
            vv = Mem.peek(p, t);
        }
        boolean ch = false;
        try {
            ch = Mem.CHANGED[i];
        } catch (Throwable te2) {
        }
        boolean lk;
        try {
            lk = Mem.isFrozen(p);
        } catch (Throwable tl) {
            lk = false;
        }
        return Mem.fmt(vv) + "  [" + Mem.name(t) + "]" + (lk ? "  [锁]" : "") + (ch ? "  ← 刚变过" : "");
    }

    static int memPage;

    static void scanGo(double a, double b, int mode, boolean old, String rec) {
        if (Mem.state == Mem.RUN) {
            toast("还在扫，等它完或点「停止」");
            return;
        }
        memPage = 0;
        Mem.start(Mem.type, a, b, mode, old);
        Rec.add(rec);
        tick();
    }


    static String joinL(ArrayList<String> a) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < a.size(); i++) {
            if (i > 0) {
                b.append(" / ");
            }
            b.append(a.get(i));
        }
        return b.toString();
    }

    static String writeNamed(String prefix, String ext, String s) {
        try {
            File d = new File(Cfg.DIR, "out");
            d.mkdirs();
            File f = new File(d, prefix + "-" + System.currentTimeMillis() / 1000 + "." + ext);
            Io.atomicWrite(f, s.getBytes("UTF-8"));
            return f.getAbsolutePath();
        } catch (Throwable t) {
            return "";
        }
    }

    static String writeOut(String ext, String s) {
        try {
            File d = new File(Cfg.DIR, "out");
            d.mkdirs();
            File f = new File(d, "mem-" + System.currentTimeMillis() / 1000 + "." + ext);
            Io.atomicWrite(f, s.getBytes("UTF-8"));
            return f.getAbsolutePath();
        } catch (Throwable t) {
            return "";
        }
    }


    static void engFilter(final boolean keep) {
        toast("筛一下…");
        Work.run(new Runnable() {
            public void run() {
                final int cut = Mem.filterEngine(keep);
                Work.ui(new Runnable() {
                    public void run() {
                        String ex = "";
                        if (keep && Mem.addr.size() == 0) {
                            ex = "（这次搜索范围里没有模块段，去「范围」换回全部再搜）";
                        }
                        toast("去掉 " + cut + " 条，剩 " + Mem.addr.size() + " 条" + ex);
                        render();
                    }
                });
            }
        }, "tyxy-engf");
    }

    static void valueDlg() {
        final java.util.ArrayList<double[]> ds = Mem.valueDup(12);
        if (ds.size() == 0) {
            toast("没有结果");
            return;
        }
        final int t = Mem.typeAt(0);
        String[] it = new String[ds.size()];
        for (int i = 0; i < ds.size(); i++) {
            it[i] = Mem.fmt(ds.get(i)[0], t) + "   出现 " + (int) ds.get(i)[1] + " 次";
        }
        new AlertDialog.Builder(act).setTitle("这批结果里的值（点一个再决定留还是剔）").setItems(it, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, final int w) {
                final double v = ds.get(w)[0];
                final double e = Math.abs(v) * 1e-6 + 1e-6;
                new AlertDialog.Builder(act).setTitle("值 " + Mem.fmt(v, t) + " 有 " + (int) ds.get(w)[1] + " 条")
                        .setMessage("「只留这个值」= 其余全删；「剔掉这个值」= 只删这一个值的所有条目。两种都能靠「退回上次结果」反悔。")
                        .setPositiveButton("只留这个值", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d2, int x) {
                                Mem.pushResults();
                                int cut = Mem.filterValue(v - e, v + e, true);
                                toast("去掉 " + cut + " 条，剩 " + Mem.addr.size());
                                render();
                            }
                        })
                        .setNeutralButton("剔掉这个值", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d2, int x) {
                                Mem.pushResults();
                                int cut = Mem.filterValue(v - e, v + e, false);
                                toast("去掉 " + cut + " 条，剩 " + Mem.addr.size());
                                render();
                            }
                        })
                        .setNegativeButton("不动", null)
                        .show();
            }
        }).setNegativeButton("关", null).show();
    }

    static void regionList() {
        final String[] ns = Mem.regNames();
        final long[][] rs = Mem.regRange();
        if (ns.length == 0) {
            toast("读不到段表");
            return;
        }
        String[] it = new String[ns.length];
        for (int i = 0; i < ns.length; i++) {
            it[i] = "0x" + Long.toHexString(rs[i][0]) + "  " + ((rs[i][1] - rs[i][0]) / 1024) + "K  " + ns[i];
        }
        new AlertDialog.Builder(act).setTitle("可写段 " + ns.length + " 个（当前范围：" + Mem.scopeName() + "）")
                .setItems(it, null)
                .setPositiveButton("导出段表", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        Mem.dumpAll();
                        toast("已写到 " + Cfg.DIR + "/segs.txt");
                    }
                })
                .setNegativeButton("关", null)
                .show();
    }

    static void probeGo() {
        if (Mem.addr.size() == 0) {
            toast("先搜一次，有结果了再试改");
            return;
        }
        final int t = Mem.typeAt(0);
        String def = Mem.addr.size() > 0 ? Mem.fmt(Mem.peek(Mem.addrAt(0), t), t) : "";
        ask("屏幕上现在显示多少", "我临时把一条候选改成「这个数 + 137」，你看屏幕变没变。变了就是它，没变我改回去换下一条。原值会先存着，不会写坏。", def, new Done() {
            public void ok(String str) {
                double v;
                try {
                    v = Double.parseDouble(str.trim());
                } catch (Throwable te) {
                    toast("要填数字");
                    return;
                }
                if (Mem.addr.size() > 60) {
                    toast("候选 " + Mem.addr.size() + " 条，先「再次 =」缩到 60 以内再试更省时间");
                }
                Locate.probe(act, v, t, 0);
            }
        });
    }

    static void xorDlg() {
        final int[] ts = {Mem.SHORT, Mem.INT, Mem.LONG, Mem.FLOAT, Mem.DOUBLE};
        final String[] tn = {"短整", "整数", "长整", "浮点", "双精度"};
        new AlertDialog.Builder(act).setTitle("值是按这个类型存的").setItems(tn, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, final int w) {
                ask("游戏里显示的值", "很多游戏不直接存原值，而是每个字节异或一个固定 key。写原值就行，key 它自己会算出来。", "", new Done() {
                    public void ok(String str) {
                        final double v;
                        try {
                            v = Double.parseDouble(str.trim());
                        } catch (Throwable te) {
                            toast("要写数字");
                            return;
                        }
                        toast("全内存找异或值，可能要几十秒…");
                        Work.run(new Runnable() {
                            public void run() {
                                String err = "";
                                final java.util.ArrayList<long[]> r;
                                try {
                                    r = Mem.xorScan(ts[w], v, 200);
                                } catch (Throwable te) {
                                    final String em = te.getMessage() == null ? "扫不动（原生通道不可用）" : te.getMessage();
                                    Work.ui(new Runnable() {
                                        public void run() {
                                            toast(em);
                                        }
                                    });
                                    return;
                                }
                                final String e2 = err;
                                Work.ui(new Runnable() {
                                    public void run() {
                                        if (r.isEmpty()) {
                                            toast("没找到。换个类型试试（游戏常把浮点当整数存）");
                                            return;
                                        }
                                        String[] it = new String[r.size()];
                                        for (int i = 0; i < r.size(); i++) {
                                            long a = r.get(i)[0];
                                            int key = (int) r.get(i)[1];
                                            it[i] = "0x" + Long.toHexString(a) + "   key=0x" + Integer.toHexString(key)
                                                    + "   现值 " + Mem.fmt(Mem.peek(a, ts[w]));
                                        }
                                        new AlertDialog.Builder(act).setTitle("找到 " + r.size() + " 个（前 200）").setItems(it, new DialogInterface.OnClickListener() {
                                            public void onClick(DialogInterface d3, final int idx) {
                                                final long a = r.get(idx)[0];
                                                final int key = (int) r.get(idx)[1];
                                                ask("按 key 0x" + Integer.toHexString(key) + " 写成什么值", "写进去会被自动异或，游戏里看到的就是你填的这个数。", "", new Done() {
                                                    public void ok(String sv) {
                                                        double nv;
                                                        try {
                                                            nv = Double.parseDouble(sv.trim());
                                                        } catch (Throwable te) {
                                                            toast("要写数字");
                                                            return;
                                                        }
                                                        boolean ok = Mem.writeXorVal(a, ts[w], nv, key);
                                                        toast(ok ? "已按异或写入" : "写不进（可能只读页）");
                                                        render();
                                                    }
                                                });
                                            }
                                        }).setNegativeButton("关", null).show();
                                    }
                                });
                            }
                        }, "tyxy-xor");
                    }
                });
            }
        }).show();
    }

    static void sortDlg() {
        if (Mem.addr.size() < 2) {
            toast("结果太少，不用排");
            return;
        }
        String[] it = {"按值从小到大", "按值从大到小", "按地址从小到大", "按地址从大到小"};
        new AlertDialog.Builder(act).setTitle("排序 " + Mem.addr.size() + " 条").setItems(it, new DialogInterface.OnClickListener() {
            public void onClick(final DialogInterface d, final int w) {
                toast("排一下…");
                Work.run(new Runnable() {
                    public void run() {
                        Mem.sortResults(w);
                        Work.ui(new Runnable() {
                            public void run() {
                                toast("已按「" + it[w] + "」重排");
                                render();
                            }
                        });
                    }
                }, "tyxy-sort");
            }
        }).show();
    }

    static void freezeDlg() {
        int n = Mem.frozenCount();
        if (n == 0) {
            toast("现在没有冻结的地址");
            return;
        }
        LinearLayout l = col();
        l.addView(tv("共冻结 " + n + " 条，每 16~50ms 回写一次。点哪条就解掉哪条。", 10, SUB));
        ScrollView sv = new ScrollView(act);
        LinearLayout in = col();
        int show = Math.min(20, n);
        for (int i = 0; i < show; i++) {
            final long[] ft = Mem.frozenAt(i);
            if (ft == null) {
                continue;
            }
            final long p = ft[0];
            int t = (int) ft[1];
            double v = Mem.frozenVal(i);
            LinearLayout r = row();
            LinearLayout c = col();
            c.addView(tv(Mem.fmt(v, t) + "  [" + Mem.name(t) + "]", 11, TXT));
            c.addView(tv("0x" + Long.toHexString(p), 10, SUB));
            r.addView(c, lp(0, -2, 1));
            r.addView(btn("解冻", new View.OnClickListener() {
                public void onClick(View v) {
                    Mem.unfreeze(p);
                    toast("已解冻 0x" + Long.toHexString(p));
                    render();
                }
            }), lp(-2, dp(28), 0));
            in.addView(r);
        }
        if (n > show) {
            in.addView(tv("只列前 " + show + " 条，其余用「全部解冻」", 10, SUB));
        }
        sv.addView(in);
        l.addView(sv, new LinearLayout.LayoutParams(-1, dp(300)));
        new AlertDialog.Builder(act).setTitle("冻结管理").setView(l)
                .setPositiveButton("全部解冻", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        Mem.unfreezeAll();
                        toast("全解了");
                        render();
                    }
                }).setNegativeButton("关", null).show();
    }

    static void regionDlg() {
        if (Mem.addr.isEmpty()) {
            toast("先搜出结果");
            return;
        }
        final String[] ks = {"heap", "anon", "dalvik", "stack", ".so", "libc"};
        final String[] lb = {"Java 堆", "匿名段", "Dalvik/ART", "线程栈", "so 库", "libc 映射"};
        String[] it = new String[ks.length + 1];
        for (int i = 0; i < ks.length; i++) {
            it[i] = lb[i] + "（" + ks[i] + "）";
        }
        it[ks.length] = "排除 anon 段（多半是解码后的图片/资源）";
        new AlertDialog.Builder(act).setTitle("只留哪一段（" + Mem.addr.size() + " 条）").setItems(it, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                boolean keep = w < ks.length;
                String k = keep ? ks[w] : "anon";
                final int cut = Mem.filterRegion(k, keep);
                toast(cut == 0 ? "这一段里没有你的结果" : (keep ? ("已留下 " + k + " 段，砍掉 " + cut + " 条") : ("已排除 " + k + " 段，砍掉 " + cut + " 条")));
                render();
            }
        }).show();
    }

    static void fzGroupDlg() {
        LinearLayout l = col();
        l.setPadding(dp(14), dp(8), dp(14), 0);
        l.addView(tv("把现在冻结的地址存成一组，下次一键装回来。适合「人物属性」「金币」这种成套的值。", 10, SUB));
        final ArrayList<String> gs = Mem.fzGroups();
        if (gs.isEmpty()) {
            l.addView(tv("现在还没有存过组。", 10, WARN));
        }
        for (int i = 0; i < gs.size(); i++) {
            final String nm = gs.get(i);
            LinearLayout r = row();
            r.addView(btn(nm + " · " + Mem.fzGroupInfo(nm), new View.OnClickListener() {
                public void onClick(View v) {
                    int n = Mem.fzApplyGroup(nm);
                    toast(n > 0 ? ("已装回 " + n + " 条，正在冻结") : "这个组装不回来，地址多半已失效");
                    render();
                }
            }), lp(0, dp(30), 1));
            r.addView(btn("删", new View.OnClickListener() {
                public void onClick(View v) {
                    Mem.fzDelGroup(nm);
                    toast("已删 " + nm);
                    render();
                }
            }), lp(-2, dp(30), 0));
            l.addView(r);
        }
        LinearLayout r2 = row();
        r2.addView(btn("存成新组", new View.OnClickListener() {
            public void onClick(View v) {
                ask("冻结组名字", "把现在冻结的 " + Mem.frozenCount() + " 条存起来", "", new Done() {
                    public void ok(String s) {
                        String r = Mem.fzSaveGroup(s);
                        toast(r.startsWith("OK:") ? ("已存 " + r.substring(3) + " 条") : r.substring(r.indexOf(':') + 1));
                        render();
                    }
                });
            }
        }), lp(0, dp(32), 1));
        r2.addView(btn("全部解冻", new View.OnClickListener() {
            public void onClick(View v) {
                Mem.unfreezeAll();
                toast("已全部解冻");
                render();
            }
        }), lp(0, dp(32), 1));
        l.addView(r2);
        new AlertDialog.Builder(act).setTitle("冻结组").setView(l)
                .setPositiveButton("关闭", null).create().show();
    }

    static void condDlg() {
        if (Mem.addr.isEmpty()) {
            toast("先搜出结果");
            return;
        }
        LinearLayout l = col();
        final EditText c1 = inp("条件值，区间模式填下限", "", true);
        final EditText c3 = inp("上限（只有区间模式要点）", "", true);
        final EditText c2 = inp("改成多少，例如 0", "", true);
        final String[] ops = {"大于", "小于", "等于", "不等于", "在区间内", "在区间外"};
        final int[] sel = {0};
        l.addView(tv("哪些行算数", 10, SUB));
        for (int r0 = 0; r0 < 2; r0++) {
            LinearLayout orow = row();
            for (int i = r0 * 3; i < r0 * 3 + 3; i++) {
                final int k = i;
                orow.addView(btn(ops[i], new View.OnClickListener() {
                    public void onClick(View v) {
                        sel[0] = k;
                        toast("条件：" + ops[k]);
                    }
                }), lp(0, dp(28), 1));
            }
            l.addView(orow);
        }
        l.addView(tv("选「在区间内 / 在区间外」时，填下限、上限、改成多少三个数；区间外 = 低于下限或高于上限的都算。", 8, SUB));
        add(l, c1, lp(-1, dp(36), 0));
        add(l, c3, lp(-1, dp(36), 0));
        add(l, c2, lp(-1, dp(36), 0));
        new AlertDialog.Builder(act).setTitle("条件写").setView(l)
                .setPositiveButton("先看有多少", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        final int op = sel[0];
                        final double a1 = toD(c1.getText().toString());
                        final double a2 = toD(c3.getText().toString());
                        Work.run(new Runnable() {
                            public void run() {
                                final int n = op >= 4 ? Mem.countRange(a1, a2, op == 4) : Mem.countIf(op, a1);
                                Panel.toastUi("符合条件的有 " + n + " 条（共 " + Mem.addr.size() + "）");
                            }
                        }, "tyxy-cond");
                    }
                })
                .setNeutralButton("直接写", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        final int op = sel[0];
                        final double a1 = toD(c1.getText().toString());
                        final double a2 = toD(c3.getText().toString());
                        final double v = toD(c2.getText().toString());
                        toast("正在写，别动…");
                        Work.run(new Runnable() {
                            public void run() {
                                final int n = op >= 4 ? Mem.writeRange(a1, a2, v, op == 4) : Mem.writeIf(op, a1, v);
                                Rec.add(op >= 4 ? ("writeRange(" + ops[op] + " " + Mem.fmt(a1) + "~" + Mem.fmt(a2) + ", " + Mem.fmt(v) + ")")
                                        : ("writeIf(" + ops[op] + " " + Mem.fmt(a1, Mem.type) + ", " + Mem.fmt(v, Mem.type) + ")"));
                                Work.ui(new Runnable() {
                                    public void run() {
                                        toast("改了 " + n + " 条");
                                        render();
                                    }
                                });
                            }
                        }, "tyxy-cond2");
                    }
                }).setNegativeButton("取消", null).show();
    }

    static void quickOp(double add, double zero, double mul) {
        if (Mem.addr.isEmpty()) {
            toast("还没有结果");
            return;
        }
        if (Mem.strMode) {
            toast("字符串结果不支持这个");
            return;
        }
        final double fAdd = add;
        final double fMul = mul;
        final boolean fZero = zero > 0;
        toast("正在写给全部结果，别动…");
        Work.run(new Runnable() {
            public void run() {
                int total = Mem.addr.size();
                int ok;
                String act1;
                if (fZero) {
                    ok = Mem.editAll(0);
                    act1 = "归零";
                } else if (fMul > 0) {
                    ok = Mem.editMul(fMul);
                    act1 = "×" + fMul;
                } else {
                    ok = Mem.editAdd(fAdd);
                    act1 = "+" + fAdd;
                }
                Rec.add("editAll(" + act1 + ")");
                final String msg = ok == total ? ("已全部" + act1 + "（" + ok + " 条）")
                        : ("已" + act1 + "：" + total + " 条里成功 " + ok + " 条，其余写不进（只读或已释放）");
                Work.ui(new Runnable() {
                    public void run() {
                        toast(msg);
                        render();
                    }
                });
            }
        }, "tyxy-editall");
    }

    static void memExport() {
        if (Mem.addr.isEmpty()) {
            toast("还没有结果");
            return;
        }
        final String[] fm = {"CSV：地址,类型,值（表格能开）", "TXT：一行一个值", "JSON"};
        new AlertDialog.Builder(act).setTitle("导出 " + Mem.addr.size() + " 条").setItems(fm, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                StringBuilder b = new StringBuilder();
                int max = Math.min(2000, Mem.addr.size());
                if (w == 0) {
                    b.append("addr,type,value\n");
                    for (int i = 0; i < max; i++) {
                        long p = Mem.addrAt(i);
                        int t = Mem.typeAt(i);
                        b.append("0x").append(Long.toHexString(p)).append(",").append(Mem.name(t)).append(",").append(Mem.fmt(Mem.peek(p, t), t)).append("\n");
                    }
                } else if (w == 1) {
                    for (int i = 0; i < max; i++) {
                        long p = Mem.addrAt(i);
                        int t = Mem.typeAt(i);
                        b.append(Mem.fmt(Mem.peek(p, t), t)).append("\n");
                    }
                } else {
                    b.append("[");
                    for (int i = 0; i < max; i++) {
                        long p = Mem.addrAt(i);
                        int t = Mem.typeAt(i);
                        if (i > 0) {
                            b.append(",");
                        }
                        b.append("{\"addr\":\"0x").append(Long.toHexString(p)).append("\",\"type\":\"").append(Mem.name(t)).append("\",\"value\":\"").append(Mem.fmt(Mem.peek(p, t), t)).append("\"}");
                    }
                    b.append("]");
                }
                String p2 = writeOut(w == 0 ? "csv" : (w == 1 ? "txt" : "json"), b.toString());
                Io.copy(act, b.toString());
                toast(p2.length() > 0 ? "已存 out 目录，也复制了" : "已复制到剪贴板");
            }
        }).show();
    }

    static int typeOf(String n) {
        if (n == null) {
            return Mem.INT;
        }
        String s = n.trim().toUpperCase();
        if (s.indexOf("BYTE") >= 0) {
            return Mem.BYTE;
        }
        if (s.indexOf("SHORT") >= 0) {
            return Mem.SHORT;
        }
        if (s.indexOf("LONG") >= 0) {
            return Mem.LONG;
        }
        if (s.indexOf("FLOAT") >= 0) {
            return Mem.FLOAT;
        }
        if (s.indexOf("DOUBLE") >= 0) {
            return Mem.DOUBLE;
        }
        return Mem.INT;
    }

    static void memImport() {
        final ArrayList<String> fs = new ArrayList<String>();
        try {
            File d = new File(Cfg.DIR, "out");
            File[] l = d.listFiles();
            if (l != null) {
                for (int i = 0; i < l.length; i++) {
                    String nm = l[i].getName();
                    if (nm.endsWith(".csv") || nm.endsWith(".txt") || nm.endsWith(".json")) {
                        fs.add(l[i].getAbsolutePath());
                    }
                }
            }
        } catch (Throwable t) {
        }
        if (fs.isEmpty()) {
            toast("out 目录还没有导出过的文件，先「导出结果」");
            return;
        }
        String[] nm = new String[fs.size()];
        for (int i = 0; i < fs.size(); i++) {
            String p = fs.get(i);
            nm[i] = p.substring(p.lastIndexOf('/') + 1);
        }
        new AlertDialog.Builder(act).setTitle("从哪个文件写回去").setItems(nm, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (w < 0 || w >= nm.length) {
                    return;
                }
                final String path = fs.get(w);
                Work.run(new Runnable() {
                    public void run() {
                        int ok = 0;
                        int bad = 0;
                        try {
                            java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(new java.io.FileInputStream(path), "UTF-8"));
                            String ln;
                            while ((ln = r.readLine()) != null) {
                                ln = ln.trim();
                                if (ln.length() == 0 || ln.startsWith("addr,") || ln.startsWith("#") || ln.equals("[") || ln.equals("]")) {
                                    continue;
                                }
                                long a = -1;
                                int t = Mem.INT;
                                String v = null;
                                if (ln.startsWith("{")) {
                                    int ia = ln.indexOf("0x");
                                    if (ia < 0) {
                                        continue;
                                    }
                                    int ea = ia + 2;
                                    while (ea < ln.length() && "0123456789abcdefABCDEF".indexOf(ln.charAt(ea)) >= 0) {
                                        ea++;
                                    }
                                    a = Long.parseLong(ln.substring(ia + 2, ea), 16);
                                    int it = ln.indexOf("type\":\"");
                                    if (it >= 0) {
                                        int e2 = ln.indexOf("\"", it + 7);
                                        t = typeOf(ln.substring(it + 7, e2));
                                    }
                                    int iv = ln.indexOf("value\":\"");
                                    if (iv >= 0) {
                                        int e3 = ln.indexOf("\"", iv + 8);
                                        v = ln.substring(iv + 8, e3);
                                    }
                                } else if (ln.indexOf(",") > 0) {
                                    String[] c = ln.split(",");
                                    if (c.length < 3) {
                                        continue;
                                    }
                                    a = Long.parseLong(c[0].trim().replace("0x", ""), 16);
                                    t = typeOf(c[1]);
                                    v = c[2].trim();
                                } else {
                                    int ix = ln.indexOf("0x");
                                    if (ix < 0) {
                                        continue;
                                    }
                                    int e = ix + 2;
                                    while (e < ln.length() && "0123456789abcdefABCDEF".indexOf(ln.charAt(e)) >= 0) {
                                        e++;
                                    }
                                    a = Long.parseLong(ln.substring(ix + 2, e), 16);
                                    int sp = ln.indexOf("  ", e);
                                    if (sp > 0) {
                                        v = ln.substring(sp + 2).trim();
                                    }
                                }
                                if (a <= 0 || v == null) {
                                    bad++;
                                    continue;
                                }
                                double dv = Smi.enc(parseNum(v));
                                if (Mem.write(a, t, dv)) {
                                    ok++;
                                } else {
                                    bad++;
                                }
                            }
                            r.close();
                        } catch (Throwable t) {
                            bad++;
                        }
                        final int fo = ok;
                        final int fb = bad;
                        Work.ui(new Runnable() {
                            public void run() {
                                toast("写回 " + fo + " 条，没写进去 " + fb + " 条（地址可能已失效）");
                                render();
                            }
                        });
                    }
                }, "tyxy-imp");
            }
        }).show();
    }

    static void memToScript() {
        if (Mem.addr.isEmpty()) {
            toast("还没有结果");
            return;
        }
        final String[] fm = {"只存「全部改成」一行（可复用）", "逐条写地址（前 20 条，硬编码）", "只复制数值列表"};
        new AlertDialog.Builder(act).setTitle("转成脚本").setItems(fm, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                String code;
                if (w == 0) {
                    code = "editAll(" + Mem.fmt(Mem.peek(Mem.addrAt(0), Mem.typeAt(0)), Mem.typeAt(0)) + ")\n";
                } else if (w == 1) {
                    StringBuilder b = new StringBuilder();
                    int max = Math.min(20, Mem.addr.size());
                    for (int i = 0; i < max; i++) {
                        long p = Mem.addrAt(i);
                        int t = Mem.typeAt(i);
                        b.append("w(0x").append(Long.toHexString(p)).append(", ").append(Mem.fmt(Mem.peek(p, t), t)).append(", \"").append(Mem.name(t)).append("\")\n");
                    }
                    code = b.toString();
                } else {
                    StringBuilder b = new StringBuilder();
                    for (int i = 0; i < Mem.addr.size() && i < 200; i++) {
                        long p = Mem.addrAt(i);
                        int t = Mem.typeAt(i);
                        b.append(Mem.fmt(Mem.peek(p, t), t)).append("\n");
                    }
                    code = b.toString();
                }
                Io.copy(act, code);
                toast("已复制脚本片段，去「脚本」页粘贴");
            }
        }).show();
    }


    static void watchMenu(final long p, final int t, final int k) {
        final String[] op = {"盯住 6 秒（看值在不在变）", "一直盯住（变了就弹提示）", "停掉一直盯", "各类型读一遍", "复制这个地址", "删掉这一条", "存进地址簿", "看这段内存", "看附近 32 字节", "减 1", "冻结成…", "解锁这一条", "内存编辑器（256 字节）"};
        new AlertDialog.Builder(act).setTitle("0x" + Long.toHexString(p)).setItems(op, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (w == 1) {
                    Mem.watchStart(p, t, "0x" + Long.toHexString(p));
                    toast("一直盯住 0x" + Long.toHexString(p) + "，值一变就提示");
                    render();
                } else if (w == 2) {
                    Mem.watchStop();
                    toast("已停掉一直盯");
                    render();
                } else if (w == 3) {
                    new AlertDialog.Builder(act).setTitle("同一地址换几种读法").setMessage(Mem.typePeek(p)).setPositiveButton("知道了", null).show();
                } else if (w == 4) {
                    Io.copy(act, "0x" + Long.toHexString(p));
                    toast("地址已复制");
                } else if (w == 5) {
                    Mem.removeAt(k);
                    toast("删了，剩 " + Mem.addr.size() + " 条");
                    render();
                } else if (w == 6) {
                    Book.add(act, "0x" + Long.toHexString(p), p, t);
                    toast("已存进地址簿");
                } else if (w == 7) {
                    try {
                        if (brAddr != null) {
                            brAddr.setText(Long.toHexString(p));
                        }
                    } catch (Throwable x) {
                    }
                    tab = T_BROWSE;
                    render();
                } else if (w == 8) {
                    nearbyDlg(p);
                } else if (w == 9) {
                    Mem.write(p, t, Mem.peek(p, t) - 1);
                    render();
                } else if (w == 10) {
                    Pick.num(act, "冻结成", Mem.peek(p, t), new Pick.Done() {
                        public void ok(String s3) {
                            double v3 = toD(s3);
                            Mem.freeze(p, t, v3);
                            toast("已冻结（" + Mem.fzModeName() + "）");
                            render();
                        }
                    });
                } else if (w == 12) {
                    hexDlg(p);
                } else if (w == 11) {
                    if (Mem.isFrozen(p)) {
                        Mem.unfreeze(p);
                        toast("已解冻");
                    } else {
                        toast("这条没在冻结");
                    }
                    render();
                } else if (w == 0) {
                    watch(p, t);
                }
            }
        }).show();
    }

    static void watch(final long p, final int t) {
        toast("盯 6 秒，别切走…");
        Work.run(new Runnable() {
            public void run() {
                StringBuilder b = new StringBuilder();
                for (int i = 0; i < 12; i++) {
                    double v = Mem.peek(p, t);
                    b.append(i * 500).append("ms   ").append(Mem.fmt(v)).append("\n");
                    try {
                        Thread.sleep(500);
                    } catch (Throwable x) {
                    }
                }
                String s = b.toString();
                final String out = s;
                Work.ui(new Runnable() {
                    public void run() {
                        ask("0x" + Long.toHexString(p) + " 的变化", "每 0.5 秒读一次。一直不变=可能是常量或界面值；跟着游戏变=就是目标。", out, new Done() {
                            public void ok(String str) {
                                Io.copy(act, str);
                                toast("已复制");
                            }
                        });
                    }
                });
            }
        }, "tyxy-watch");
    }

    static void typeDlg(final long p, final int cur) {
        final int[] ts = {Mem.BYTE, Mem.SHORT, Mem.INT, Mem.LONG, Mem.FLOAT, Mem.DOUBLE};
        String[] nm = new String[ts.length];
        for (int i = 0; i < ts.length; i++) {
            String v;
            try {
                v = Mem.fmt(Mem.peek(p, ts[i]), ts[i]);
            } catch (Throwable t) {
                v = "?";
            }
            nm[i] = Mem.name(ts[i]) + " = " + v + (ts[i] == cur ? "   （现在这个）" : "");
        }
        new AlertDialog.Builder(act).setTitle("同一块地址换个类型看").setItems(nm, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (w < 0 || w >= ts.length) {
                    return;
                }
                final int nt = ts[w];
                Pick.num(act, "按 " + Mem.name(nt) + " 写", Mem.peek(p, nt), new Pick.Done() {
                    public void ok(String s2) {
                        double x = toD(s2);
                        if (Mem.write(p, nt, x)) {
                            toast("已按 " + Mem.name(nt) + " 写入");
                        } else {
                            toast("写不进去");
                        }
                        render();
                    }
                });
            }
        }).show();
    }

    static void chainUse(int k) {
        if (k < 0 || k >= Mem.CHAINOUT.size()) {
            return;
        }
        long b2 = Mem.CHAINBASE.get(k).longValue();
        long[] of2 = Mem.CHAINOFF.get(k);
        long ad = Mem.chainResolve(b2, of2);
        if (ad == 0L) {
            toast("这条现在解析不出来，基址多半换了，重新追一次");
            return;
        }
        Mem.keepOnly(ad, Mem.type);
        toast("解析到 0x" + Long.toHexString(ad) + "，已设成唯一结果");
        render();
    }

    static void chainMenu(final int k) {
        final String[] op = {"存进链库（重启后还能用）", "复制这条链", "按这条链解析一次"};
        new AlertDialog.Builder(act).setTitle(Mem.CHAINOUT.get(k)).setItems(op, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (w == 0) {
                    String r = Mem.pchainAdd(Mem.CHAINOUT.get(k), Mem.CHAINBASE.get(k).longValue(), Mem.CHAINOFF.get(k));
                    toast(r);
                    render();
                } else if (w == 1) {
                    Io.copy(act, Mem.CHAINOUT.get(k));
                    toast("链已复制");
                } else {
                    chainUse(k);
                }
            }
        }).show();
    }

    static void engineDlg(final String[] eng) {
        final String engNow = eng[0];
        String t = "当前引擎：" + eng[0] + "\n\n这个引擎怎么搜：\n" + eng[1] + "\n\n"
                + "不管哪种引擎，搜不到先排这五种：\n"
                + "1）类型猜错 —— 点「全部(整/浮/双)」一次搜三种，别赌。\n"
                + "2）定点存储 —— 界面显示 10.00，内存里可能是 1000（×100）。搜 1000 而不是 10。\n"
                + "3）被加密 —— 每个字节异或一个固定 key。用「异或搜索」，写原值它会自己算 key。\n"
                + "4）值在服务端 —— 联机游戏的钱、等级、抽卡次数多半只存在服务器，本地改了下次同步就还原，这类改不动是正常的。\n"
                + "5）对象被回收搬走 —— 找到地址后先冻结再改，别拖。\n\n"
                + "网页/小程序类（JS 引擎）还有一个坑：数值在 JS 堆里，整型常是 值×2+1 存放，"
                + "直接搜原值搜不到。看到这种，优先用「浏览」页的数据台或接口改，别硬啃内存。";
        new AlertDialog.Builder(act).setTitle("按引擎搜").setMessage(t)
                .setPositiveButton("照这个引擎设好", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        engApply(engNow);
                    }
                })
                .setNegativeButton("知道了", null)
                .setNeutralButton("重新识别", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        Mem.engineReset();
                        toast("已清缓存，下次进内存页重新认");
                        render();
                    }
                }).show();
    }

    static void engApply(String nm) {
        if (nm == null) {
            nm = "";
        }
        boolean all = false;
        boolean lowSet = false;
        int ty = -1;
        String what;
        if (nm.indexOf("Unity") >= 0) {
            all = true;
            what = "全类型（整/浮/双）一次搜，条数多但不用赌类型";
        } else if (nm.indexOf("Unreal") >= 0) {
            ty = Mem.FLOAT;
            what = "按 4 字节浮点搜";
        } else if (nm.indexOf("Flutter") >= 0) {
            ty = Mem.DOUBLE;
            what = "按 8 字节双精度搜";
        } else if (nm.indexOf("JS") >= 0) {
            ty = Mem.DOUBLE;
            lowSet = true;
            what = "按双精度搜，并切低耗模式（JS 对象多，全速扫容易拖死应用）";
        } else if (nm.indexOf("Godot") >= 0) {
            ty = Mem.LONG;
            what = "按 8 字节长整搜";
        } else if (nm.indexOf("Cocos") >= 0) {
            all = true;
            what = "全类型一次搜（脚本层双精度、引擎层浮点）";
        } else if (nm.indexOf("WebView") >= 0) {
            info("这个引擎不建议硬搜内存", "网页应用的数值在 JS 堆里，改了很快被回收冲掉。\n\n建议：\n· 先用「浏览」页看页面里的数据和接口\n· 要在 JS 里改，用「脚本」页注入一小段去改页面自己的变量\n· 内存这条只当兜底");
            return;
        } else if (nm.indexOf("Lua") >= 0) {
            ty = Mem.DOUBLE;
            what = "按双精度搜（LuaJIT 一律双精度）";
        } else if (nm.indexOf(".NET") >= 0) {
            ty = Mem.DOUBLE;
            what = "按双精度搜";
        } else if (nm.indexOf("Python") >= 0) {
            ty = Mem.DOUBLE;
            what = "按双精度搜";
        } else if (nm.indexOf("原生") >= 0) {
            ty = Mem.INT;
            what = "按 4 字节整数搜";
        } else {
            Mem.typeAll = true;
            toast("认不出引擎，已改成「全类型」：一次搜整/浮/双，慢一点但不会因为猜错类型白搜");
            tab = T_MEM;
            render();
            return;
        }
        Mem.typeAll = all;
        if (ty > 0) {
            Mem.type = ty;
        }
        if (lowSet) {
            Cfg.low = true;
            Cfg.put("low", "1");
        }
        toast("已设好：" + what + "。回内存页填个数字直接搜");
        tab = T_MEM;
        render();
    }

    static void elogDlg() {
        Mem.elogLoad();
        int n = Mem.ELOG.size();
        if (n == 0) {
            info("改值记录", "还没改过值。\n\n以后每次改值都会记一条（最多 600 条，存在数据目录的 editlog.txt），改坏了能挑单条撤回，不必整局重开。");
            return;
        }
        int lim = n > 80 ? 80 : n;
        String[] items = new String[lim];
        for (int i = 0; i < lim; i++) {
            Mem.EL e = Mem.ELOG.get(i);
            String tm = "";
            try {
                tm = new java.text.SimpleDateFormat("MM-dd HH:mm:ss", java.util.Locale.US).format(new java.util.Date(e.ts));
            } catch (Throwable t) {
            }
            items[i] = (e.undone ? "✔ " : "") + "0x" + Long.toHexString(e.addr) + "  " + Mem.name(e.type) + "  " + Mem.fmt(e.oldV) + " → " + Mem.fmt(e.newV) + "  " + tm;
        }
        new AlertDialog.Builder(act).setTitle("改值记录（最近 " + lim + " / 共 " + n + " 条）")
                .setItems(items, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        elogMenu(w);
                    }
                })
                .setNeutralButton("全清", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        Mem.elogClear();
                        toast("记录已清空（内存里的值不变）");
                        render();
                    }
                })
                .setNegativeButton("关", null)
                .show();
    }

    static void elogMenu(final int k) {
        if (k < 0 || k >= Mem.ELOG.size()) {
            return;
        }
        final Mem.EL e = Mem.ELOG.get(k);
        String[] op = {"撤回这一条（写回 " + Mem.fmt(e.oldV) + "）", "看这一条的详情", "复制地址", "打开内存编辑器"};
        new AlertDialog.Builder(act).setTitle("0x" + Long.toHexString(e.addr)).setItems(op, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (w == 0) {
                    if (e.undone) {
                        toast("这条已经撤回过，不用再撤");
                        return;
                    }
                    if (!Mem.canRead(e.addr, e.type)) {
                        toast("这个地址现在读不到（进程重启或这段被释放了），撤回写不进去");
                        return;
                    }
                    boolean ok = Mem.elogUndo(k);
                    toast(ok ? "已写回旧值 " + Mem.fmt(e.oldV) : "撤回失败：这段现在是只读或被系统挡写");
                    render();
                } else if (w == 1) {
                    double now = Mem.peek(e.addr, e.type);
                    boolean alive = Mem.canRead(e.addr, e.type);
                    info("这一条", "地址 0x" + Long.toHexString(e.addr) + "\n类型 " + Mem.name(e.type) + "\n改前 " + Mem.fmt(e.oldV) + "\n改后 " + Mem.fmt(e.newV) + "\n现在 " + Mem.fmt(now) + "\n状态 " + (e.undone ? "已撤回" : "未撤回") + "\n\n" + (alive ? "这段地址现在还能读，有效。" : "这段现在读不到，地址已失效（进程重启或内存被释放）。"));
                } else if (w == 2) {
                    Io.copy(act, "0x" + Long.toHexString(e.addr));
                    toast("地址已复制");
                } else {
                    hexDlg(e.addr);
                }
            }
        }).show();
    }

    static void pchainMenu(final int k) {
        if (k < 0 || k >= Mem.PCHAIN.size()) {
            return;
        }
        final long ad = k < Mem.PCA.size() ? Mem.PCA.get(k).longValue() : Mem.pchainResolve(k);
        String[] op = {"设成唯一结果（去改值）", "复制解析到的地址", "把这个地址冻结住", "存进地址簿（跟着链走）", "从链库删掉"};
        new AlertDialog.Builder(act).setTitle(Mem.PCHAIN.get(k)[0].length() == 0 ? "这条链" : Mem.PCHAIN.get(k)[0]).setItems(op, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (w == 4) {
                    Mem.pchainDel(k);
                    toast("链库少了一条");
                    render();
                    return;
                }
                if (ad == 0L) {
                    toast("这条现在解析不出来：基址变了或模块换了，重新追一次");
                    return;
                }
                if (w == 3) {
                    String[] pc = Mem.PCHAIN.get(k);
                    String nm3 = pc[0].length() == 0 ? ("链" + k) : pc[0];
                    int pt3 = Mem.pchainType(k);
                    Book.addLink(act, nm3, ad, pt3 == 0 ? Mem.type : pt3, pc[1] + "|" + pc[2]);
                    toast("已存进地址簿，以后链一解析成功，这条地址就自动跟着变");
                    render();
                    return;
                }
                if (w == 0) {
                    int pt1 = Mem.pchainType(k);
                    Mem.keepOnly(ad, pt1 == 0 ? Mem.type : pt1);
                    toast("0x" + Long.toHexString(ad) + " 已设成唯一结果");
                    render();
                } else if (w == 1) {
                    Io.copy(act, "0x" + Long.toHexString(ad));
                    toast("地址已复制");
                } else {
                    final long adf = ad;
                    ask("冻结成多少", "填目标值，之后会一直按「" + Mem.fzModeName() + "」盯着", Mem.fmt(Mem.peek(adf, Mem.type), Mem.type), new Done() {
                        public void ok(String str) {
                            double v;
                            try {
                                v = Double.parseDouble(str.trim());
                            } catch (Throwable te) {
                                toast("要数字");
                                return;
                            }
                            Mem.freeze(adf, Mem.type, v);
                            toast("已冻结 0x" + Long.toHexString(adf));
                            render();
                        }
                    });
                }
            }
        }).show();
    }

    static void addrCalc() {
        ask("地址偏移计算", "十六进制，写成 7f1234000+1c 或 7f1234000-40（不带 0x 也行），算完会告诉你落在哪个段", "", new Done() {
            public void ok(String s) {
                try {
                    String t = s.trim().replace(" ", "").replace("0x", "").replace("0X", "");
                    int k = -1;
                    char op = '+';
                    for (int i = 1; i < t.length(); i++) {
                        char c = t.charAt(i);
                        if (c == '+' || c == '-') {
                            k = i;
                            op = c;
                            break;
                        }
                    }
                    if (k < 0) {
                        toast("要写成 地址+偏移 或 地址-偏移");
                        return;
                    }
                    long a = Long.parseLong(t.substring(0, k), 16);
                    long b = Long.parseLong(t.substring(k + 1), 16);
                    long r = op == '+' ? a + b : a - b;
                    String rg = Mem.regionOf(r);
                    toast("0x" + Long.toHexString(r) + (rg.length() > 0 ? (" · " + rg) : " · 不在任何段里"));
                } catch (Throwable e) {
                    toast("数字不对，用十六进制，比如 7f1234000+1c");
                }
            }
        });
    }

    static void fzList() {
        final int n = Mem.frozenCount();
        if (n == 0) {
            toast("现在没有冻结的地址");
            return;
        }
        final int lim = n > 40 ? 40 : n;
        final String[] items = new String[lim];
        for (int i = 0; i < lim; i++) {
            long[] f = Mem.frozenAt(i);
            if (f == null) {
                items[i] = "（这条读不到了）";
                continue;
            }
            int md = Mem.frozenMode(i);
            String tag = md == 1 ? "↑ " : (md == 2 ? "↓ " : (md == 3 ? "↔ " : ""));
            String val = Mem.fmt(Mem.frozenVal(i), (int) f[1]);
            double[] rg = Mem.frozenRange(i);
            if (rg != null) {
                val = Mem.fmt(rg[0]) + "~" + Mem.fmt(rg[1]);
            }
            items[i] = tag + "0x" + Long.toHexString(f[0]) + "  " + Mem.name((int) f[1]) + "  " + val;
        }
        new AlertDialog.Builder(act).setTitle("冻结中 " + n + " 条（点一条解冻）").setItems(items, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                long[] f = Mem.frozenAt(w);
                if (f == null) {
                    toast("这条已经不在冻结列表里了");
                    render();
                    return;
                }
                Mem.unfreeze(f[0]);
                toast("解冻 0x" + Long.toHexString(f[0]) + "，还剩 " + Mem.frozenCount() + " 条");
                render();
            }
        }).setNegativeButton("全部解冻", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                Mem.unfreezeAll();
                toast("全解了");
                render();
            }
        }).show();
    }

    static void chainDlg() {
        if (Mem.state == Mem.RUN) {
            toast("先等搜索跑完");
            return;
        }
        if (Mem.addr.isEmpty()) {
            toast("先搜出几条结果，再对第一条追链");
            return;
        }
        final long t0 = Mem.addr.get(0).longValue();
        ask("追指针链", "从 0x" + Long.toHexString(t0) + " 往上找「静态基址 + 偏移」。\n填深度：2~4 层，3 最常见；层数越多越慢。", "3", new Done() {
            public void ok(String s) {
                int d = 3;
                try {
                    d = Integer.parseInt(s.trim());
                } catch (Throwable t) {
                    d = 3;
                }
                if (d < 1) {
                    d = 1;
                }
                if (d > 5) {
                    d = 5;
                }
                final int dd = d;
                toast("开始追 " + dd + " 层，等一会");
                Work.run(new Runnable() {
                    public void run() {
                        Mem.ptrChain(t0, dd, 4096L);
                        Work.ui(new Runnable() {
                            public void run() {
                                toast(Mem.CHAINOUT.isEmpty() ? "没追出链，看下面的提示" : ("追到 " + Mem.CHAINOUT.size() + " 条链"));
                                render();
                            }
                        });
                    }
                }, "tyxy-chain");
                render();
            }
        });
    }

    static String bookQ = "";
    static boolean bookAll;
    static EditText bookQIn;

    static void bookSection() {
        Book.load(act);
        final int fl = Book.follow(act);
        sec("地址簿");
        body.addView(tv("改过、确认有用的地址存这里。读的是当下内存里的真值。\n地址只在这次进程里有效：重开 App 内存会重排，旧地址会标成「失效」，不会拿错地址去写。存的时候另外记了「段名 + 段内偏移」，重启后点「重定位」有机会找回同一处（不保证，库换代就找不回）。\n带 [链] 的条目是从链库存过来的，带着完整的多层指针链：每次打开这一页会自动按链重新解析，地址自己跟着变，重开应用也能接上。", 10, SUB));
        if (fl > 0) {
            body.addView(tv("刚按链刷新了 " + fl + " 条地址", 10, ACC));
        }
        if (!Book.list.isEmpty()) {
            final int st = Book.staleCount();
            if (st > 0) {
                LinearLayout sb = row();
                sb.addView(tv("有 " + st + " 条是上次进程的地址，已失效", 10, WARN), lp(0, -2, 1));
                sb.addView(btn("重定位", new View.OnClickListener() {
                    public void onClick(View v) {
                        int n = Book.relocate(act);
                        if (n > 0) {
                            toast("按「链 / 段名 + 偏移」恢复 " + n + " 条：值可能已变，逐条看一遍再写");
                        } else {
                            toast("段名对不上，恢复不了（库换代或换包了），只能重搜");
                        }
                        render();
                    }
                }), lp(-2, dp(26), 0));
                sb.addView(btn("清失效", new View.OnClickListener() {
                    public void onClick(View v) {
                        toast("清了 " + Book.clearStale(act) + " 条");
                        render();
                    }
                }), lp(-2, dp(26), 0));
                body.addView(sb);
            }
        }
        if (Book.list.isEmpty()) {
            body.addView(tv("还空着。上面结果行点「书」就存进来。", 10, SUB));
            return;
        }
        LinearLayout qRow = row();
        bookQIn = inp("按名字筛（留空=全看）", bookQ, false);
        qRow.addView(bookQIn, lp(0, dp(34), 1));
        qRow.addView(btn("筛", new View.OnClickListener() {
            public void onClick(View v) {
                bookQ = bookQIn == null ? "" : bookQIn.getText().toString().trim();
                render();
            }
        }), lp(-2, dp(34), 0));
        body.addView(qRow);
        int shown = 0;
        for (int i = 0; i < Book.list.size() && (bookAll || shown < 20); i++) {
            final int k = i;
            final Book.E e = Book.list.get(i);
            if (bookQ.length() > 0 && (e.name == null || e.name.toLowerCase().indexOf(bookQ.toLowerCase()) < 0)) {
                continue;
            }
            shown++;
            LinearLayout l = row();
            l.addView(tv(e.text(), 10, e.stale ? WARN : TXT), lp(0, -2, 1));
            l.addView(btn("改", new View.OnClickListener() {
                public void onClick(View v) {
                    if (e.stale) {
                        toast("这条地址是上次进程的，已失效，重新搜一次再存");
                        return;
                    }
                    Pick.num(act, e.name, Mem.peek(e.addr, e.type), new Pick.Done() {
                        public void ok(String s2) {
                            toast(Book.write(act, k, toD(s2)) ? "已写" : "写不进去：地址已失效");
                            render();
                        }
                    });
                }
            }), lp(-2, dp(28), 0));
            l.addView(btn("写+锁", new View.OnClickListener() {
                public void onClick(View v) {
                    if (e.stale) {
                        toast("这条地址是上次进程的，已失效，重新搜一次再存");
                        return;
                    }
                    Pick.num(act, e.name + "（写并锁）", Mem.peek(e.addr, e.type), new Pick.Done() {
                        public void ok(String s2) {
                            toast(Book.freeze(act, k, toD(s2)) ? "已写并锁" : "写不进去：地址已失效");
                            render();
                        }
                    });
                }
            }), lp(-2, dp(28), 0));
            l.addView(btn("删", new View.OnClickListener() {
                public void onClick(View v) {
                    Book.del(act, k);
                    render();
                }
            }), lp(-2, dp(28), 0));
            body.addView(l);
        }
        if (!bookAll && Book.list.size() > shown) {
            final int rest = Book.list.size() - shown;
            body.addView(btn("还有 " + rest + " 条，看全部（点这里）", new View.OnClickListener() {
                public void onClick(View v) {
                    bookAll = true;
                    render();
                }
            }), lp(-1, dp(28), 0));
        } else if (bookAll && Book.list.size() > 20) {
            body.addView(btn("收起（只显示前 20 条）", new View.OnClickListener() {
                public void onClick(View v) {
                    bookAll = false;
                    render();
                }
            }), lp(-1, dp(28), 0));
        }
        LinearLayout bl = row();
        bl.addView(btn("全部锁定", new View.OnClickListener() {
            public void onClick(View v) {
                int n = Book.lockAll();
                toast("锁了 " + n + " 条（上限 " + Mem.MAX_FZ + "）· 当前冻结 " + Mem.frozenCount());
                render();
            }
        }), lp(0, dp(30), 1));
        bl.addView(btn("全部解锁", new View.OnClickListener() {
            public void onClick(View v) {
                toast("解了 " + Book.unfreezeAll() + " 个");
                render();
            }
        }), lp(dp(6), dp(30), 1));
        body.addView(bl);
    }

    static String idCheck(String s17) {
        int[] w = {7, 9, 10, 5, 8, 4, 2, 1, 6, 3, 7, 9, 10, 5, 8, 4, 2};
        String m = "10X98765432";
        int sum = 0;
        for (int i = 0; i < 17; i++) {
            sum += (s17.charAt(i) - '0') * w[i];
        }
        return String.valueOf(m.charAt(sum % 11));
    }

    static void builder() {
        body.addView(tv("填值助手：不再一口气敲整串，点按钮拼出来", 10, ACC));
        LinearLayout r = row();
        r.addView(acc("数字", new View.OnClickListener() {
            public void onClick(View v) {
                Pick.num(act, "填数字", built.length() > 0 ? toD(built) : 0, new Pick.Done() {
                    public void ok(String s) {
                        built = s;
                        render();
                    }
                });
            }
        }), lp(0, dp(32), 1));
        r.addView(btn("文字", new View.OnClickListener() {
            public void onClick(View v) {
                Pick.text(act, "填文字", built, new Pick.Done() {
                    public void ok(String s) {
                        built = s;
                        render();
                    }
                });
            }
        }), lp(0, dp(32), 1));
        r.addView(btn("颜色", new View.OnClickListener() {
            public void onClick(View v) {
                Pick.color(act, "选颜色", built.length() > 0 ? built : "#FFFFFF", new Pick.Done() {
                    public void ok(String s) {
                        built = s;
                        render();
                    }
                });
            }
        }), lp(0, dp(32), 1));
        body.addView(r);
        if (built.length() > 0) {
            body.addView(tv("结果：" + built, 11, 0xFF00E5A0));
            LinearLayout r3 = row();
            r3.addView(acc("复制", new View.OnClickListener() {
                public void onClick(View v) {
                    Io.copy(act, built);
                    toast("已复制");
                }
            }), lp(0, dp(30), 1));
            r3.addView(btn("写到界面文字", new View.OnClickListener() {
                public void onClick(View v) {
                    Txt.scan(act);
                    Txt.setAll(built);
                    toast("已写");
                }
            }), lp(0, dp(30), 1));
            r3.addView(btn("写进脚本", new View.OnClickListener() {
                public void onClick(View v) {
                    Cfg.scriptText = (Cfg.scriptText == null ? "" : Cfg.scriptText) + "\n-- " + built + "\n";
                    toast("已写入脚本页");
                }
            }), lp(0, dp(30), 1));
            body.addView(r3);
        }
        body.addView(tv("数字里带 ±1 ±10 ±100 ×2 ×10 满值 随机 当前值；文字里能一键取剪贴板、今天、明天和存下来的词条；颜色是色板点选。下面单段改文字、编辑页改文字，用的都是这套。", 10, SUB));
    }

    static void txt() {
        builder();
        LinearLayout lk = row();
        lk.addView(acc("改并锁定", new View.OnClickListener() {
            public void onClick(View v) {
                Pick.text(act, "改成什么", "", new Pick.Done() {
                    public void ok(String t) {
                        Txt.scan(act);
                        Txt.setAll(t);
                        Txt.lockAll(t);
                        toast("已改并锁");
                        render();
                    }
                });
            }
        }), lp(0, dp(30), 1));
        lk.addView(btn(Txt.locked() ? "停止锁定" : "未锁定", new View.OnClickListener() {
            public void onClick(View v) {
                if (Txt.locked()) {
                    Txt.unlock();
                    toast("已停");
                }
                render();
            }
        }), lp(0, dp(30), 1));
        body.addView(lk);
        LinearLayout r = row();
        r.addView(acc("扫描界面", new View.OnClickListener() {
            public void onClick(View v) {
                int n = Txt.scan(act);
                toast("扫到 " + n + " 段文字");
                render();
            }
        }), lp(0, dp(32), 1));
        r.addView(btn("全部改", new View.OnClickListener() {
            public void onClick(View v) {
                Pick.text(act, "全部替换 " + Txt.VS.size() + " 段", "", new Pick.Done() {
                    public void ok(String s) {
                        Txt.setAll(s);
                        render();
                    }
                });
            }
        }), lp(0, dp(32), 1));
        body.addView(r);
        body.addView(tv("点单段单独改：公告、昵称、按钮文案、排行榜数字都能换。", 10, SUB));
        for (int i = 0; i < Txt.VS.size() && i < 60; i++) {
            final int k = i;
            String s = Txt.at(i);
            if (s.length() > 28) {
                s = s.substring(0, 28) + "…";
            }
            LinearLayout line = row();
            line.addView(tv(s, 12, TXT), lp(0, -2, 1));
            line.addView(btn("改", new View.OnClickListener() {
                public void onClick(View v) {
                    Pick.text(act, "改文字", Txt.at(k), new Pick.Done() {
                        public void ok(String s2) {
                            Txt.set(k, s2);
                            render();
                        }
                    });
                }
            }), lp(-2, dp(28), 0));
            body.addView(line);
        }
    }

    static void script() {
        body.addView(tv("Lua 子集。例：local a=100  search(4,a)  while count()>10 do refine(\"inc\") sleep(300) end  editAll(999)  freezeAll()", 10, SUB));
        if (code == null) {
            code = new EditText(act);
            code.setTextSize(11);
            code.setTextColor(TXT);
            code.setGravity(Gravity.TOP | Gravity.LEFT);
            code.setBackground(box(0xFF0A1218, 8, LINE));
            code.setPadding(dp(8), dp(6), dp(8), dp(6));
            String sv = Cfg.scriptText;
            if (sv == null || sv.trim().length() == 0) {
                sv = "-- 示例：搜 100，筛一次，全改\nlocal v = 100\nsearch(4, v)\nsleep(500)\nlog(\"命中 \" .. count())\neditAll(9999)\n";
            }
            code.setText(sv);
        }
        add(body, code, new LinearLayout.LayoutParams(-1, dp(210)));

        HorizontalScrollView exh = new HorizontalScrollView(act);
        exh.setHorizontalScrollBarEnabled(false);
        LinearLayout exr = row();
        final String[][] ex = {
                {"找金币", "-- 金币：搜当前值，花一点再筛\nsearch(4, 1234)\nsleep(800)\nsearch(4, 1200)\ncount()\neditAll(99999)\nfreezeAll(99999)\n"},
                {"锁血", "-- 血量：未知值路线\nunknown(4)\nsleep(800)\nunknownFilter(\"inc\")\ncount()\neditAll(99999)\nfreezeAll(99999)\n"},
                {"自动点", "-- 每 800ms 点一次\nrapid(1)\nwhile true do\n  click(540, 1200)\n  sleep(800)\nend\n"},
                {"找图点它", "if capOn() == 0 then toast(\"先去工具页开捕捉\") stop() end\nimgTap(\"开始按钮\", 24)\n"},
                {"弱网", "weak(1)\nweakOff()\n"},
                {"停发包", "netOut(0)\nsleep(3000)\nnetOut(1)\n"},
                {"自动过弹窗", "-- 界面出现这些字就点掉\nwhile true do\n  if uiClick(\"确定\") == 1 then sleep(400) end\n  if uiClick(\"取消\") == 1 then sleep(400) end\n  if uiClick(\"我知道了\") == 1 then sleep(400) end\n  if uiClick(\"以后再说\") == 1 then sleep(400) end\n  if uiClick(\"跳过\") == 1 then sleep(400) end\n  sleep(1500)\nend\n"},
                {"领金币循环", "-- 找图点它，直到点不到\nif capOn() == 0 then toast(\"先去工具页开捕捉\") stop() end\nlocal n = 0\nwhile imgTap(\"领金币\", 28) == 1 do\n  n = n + 1\n  toast(\"第 \" .. n .. \" 次\")\n  sleep(1200)\nend\ntoast(\"一共领了 \" .. n .. \" 次\")\n"},
                {"坐标锁定", "-- 先按未知值搜一遍，再筛\nunknown(4)\nsleep(800)\nunknownFilter(\"inc\")\nlog(\"剩 \" .. count())\nfreezeAll()\n"},
                {"改完回读校验", "-- 改完逐个回读，报成功几个\nlocal ok = 0\nfor i = 0, count() - 1 do\n  set(i, 99999)\n  if get(i) == 99999 then ok = ok + 1 end\nend\ntoast(\"成功 \" .. ok .. \" / \" .. count())\n"},
                {"慢速人脸点击", "-- 带随机停顿，不像机器人\nlocal t = 0\nwhile t < 20 do\n  click(540, 1200)\n  sleepRand(600, 1400)\n  t = t + 1\nend\n"}
        };
        for (int i = 0; i < ex.length; i++) {
            final String snip = ex[i][1];
            exr.addView(btn(ex[i][0], new View.OnClickListener() {
                public void onClick(View v) {
                    code.setText(snip);
                    toast("已填入模板，改数字就能用");
                }
            }), lp(-2, dp(28), 0));
        }
        exh.addView(exr);
        body.addView(exh);
        body.addView(tv("这些是模板不是定值：数字换成你屏幕上的、图名换成资源库里的。", 10, SUB));
        body.addView(btn("函数手册 · 点一下自动插进脚本", new View.OnClickListener() {
            public void onClick(View v) {
                fnHelp();
            }
        }), lp(-1, dp(34), 0));

        LinearLayout r = row();
        r.addView(acc("运行", new View.OnClickListener() {
            public void onClick(View v) {
                if (Vm.running) {
                    toast("上一个脚本还在跑，点「停止」或等它结束");
                    return;
                }
                String src = code.getText().toString();
                if (src.trim().length() == 0) {
                    toast("脚本是空的");
                    return;
                }
                Vm.clear();
                Vm.run(src, act);
                Cfg.scriptText = src;
                Cfg.save("main.txt", src);
                toast("开始跑");
                render();
            }
        }), lp(0, dp(32), 1));
        r.addView(btn("停止", new View.OnClickListener() {
            public void onClick(View v) {
                Vm.stop = true;
            }
        }), lp(0, dp(32), 1));
        r.addView(btn("保存", new View.OnClickListener() {
            public void onClick(View v) {
                String src = code.getText().toString();
                Cfg.scriptText = src;
                Cfg.save("main.txt", src);
                toast("已保存，下次打开还在");
            }
        }), lp(0, dp(32), 1));
        r.addView(btn("清空", new View.OnClickListener() {
            public void onClick(View v) {
                code.setText("");
            }
        }), lp(0, dp(32), 1));
        body.addView(r);

        LinearLayout r2 = row();
        r2.addView(btn("导出录制", new View.OnClickListener() {
            public void onClick(View v) {
                code.setText(Rec.dump());
                toast("已导出 " + Rec.lines() + " 行");
                render();
            }
        }), lp(0, dp(30), 1));
        r2.addView(btn("清录制", new View.OnClickListener() {
            public void onClick(View v) {
                Rec.clear();
                toast("录制已清空");
            }
        }), lp(0, dp(30), 1));
        r2.addView(btn("清日志", new View.OnClickListener() {
            public void onClick(View v) {
                Vm.clear();
                render();
            }
        }), lp(0, dp(30), 1));
        body.addView(r2);

        sec("函数片段");
        HorizontalScrollView sh = new HorizontalScrollView(act);
        sh.setHorizontalScrollBarEnabled(false);
        LinearLayout sn = row();
        final String[][] SN = {
                {"搜整数", "search(4, 100)\nsleep(800)\nlog(\"命中 \" .. count())"},
                {"全改", "editAll(999999)"},
                {"改并锁", "editAll(999999)\nfreezeAll()"},
                {"连点", "for i = 1, 100 do\n  click(540, 960)\n  sleep(120)\nend"},
                {"按文字点", "uiClick(\"开始游戏\")"},
                {"发命令", "type(\"/tp 0 64 0\")\nenter()"},
                {"弱网", "weak(300, 120, 3, 0)"},
                {"循环", "for i = 1, 10 do\n  log(i)\n  sleep(500)\nend"}
        };
        for (int i = 0; i < SN.length; i++) {
            final String add = SN[i][1];
            sn.addView(btn(SN[i][0], new View.OnClickListener() {
                public void onClick(View v) {
                    code.setText(code.getText().toString() + "\n" + add + "\n");
                    toast("已插入");
                }
            }), lp(-2, dp(28), 0));
        }
        sh.addView(sn);
        body.addView(sh);

        body.addView(tv("运行日志", 10, ACC));
        scriptLog = tv(Vm.log(), 10, SUB);
        scriptLog.setTextIsSelectable(true);
        body.addView(scriptLog);
        scriptTick();
    }

    static void scriptTick() {
        if (scriptTickOn) {
            return;
        }
        scriptTickOn = true;
        H.postDelayed(new Runnable() {
            public void run() {
                if (!open || tab != T_SCRIPT || scriptLog == null) {
                    scriptTickOn = false;
                    return;
                }
                try {
                    scriptLog.setText(Vm.log());
                } catch (Throwable t) {
                    Crash.note("scriptTick 异常：" + t.getMessage());
                }
                H.postDelayed(this, 800);
            }
        }, 800);
    }

    static void sendTerm() {
        if (termIn == null) {
            return;
        }
        String s = termIn.getText().toString().trim();
        if (s.length() == 0) {
            return;
        }
        Vm.logln("> " + s);
        Vm.runLine(s);
        termIn.setText("");
    }

    static void termTick() {
        if (termTickOn) {
            return;
        }
        termTickOn = true;
        H.postDelayed(new Runnable() {
            public void run() {
                if (!open || tab != T_PACK || termLog == null) {
                    termTickOn = false;
                    return;
                }
                try {
                    termLog.setText(Vm.log());
                    if (termSv != null && termFollow && !termTouch && !termManual) {
                        int h = termSv.getChildCount() > 0 ? termSv.getChildAt(0).getHeight() : 0;
                        termSv.scrollTo(0, h);
                    }
                } catch (Throwable t) {
                    Crash.note("termTick 异常：" + t.getMessage());
                }
                H.postDelayed(this, 800);
            }
        }, 800);
    }

    static void pre() {
        Pre.load(act);
        LinearLayout r = row();
        r.addView(acc("保存当前", new View.OnClickListener() {
            public void onClick(View v) {
                ask("预设名称", "速度/发包/地址/脚本一起存", "", new Done() {
                    public void ok(String s) {
                        Pre.Item it = new Pre.Item();
                        it.name = s.trim();
                        if (it.name.length() == 0) {
                            return;
                        }
                        it.script = code == null ? Cfg.scriptText : code.getText().toString();
                        it.speed = Speed.scale;
                        it.out = Net.outOn;
                        it.in = Net.inOn;
                        it.tags = memTags.length() > 0 ? memTags : Pre.tagsOf();
                        Pre.save(act, it);
                        toast("已保存 " + it.name);
                        render();
                    }
                });
            }
        }), lp(0, dp(32), 1));
        r.addView(btn("刷新", new View.OnClickListener() {
            public void onClick(View v) {
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(r);
        body.addView(tv("预设按包名存在应用私有目录。应用 = 重定位地址（值不动）+ 套用倍速和发包开关 + 把脚本载进脚本页（不自动跑，避免一进来就乱点）。", 10, SUB));
        if (Pre.items.isEmpty()) {
            body.addView(tv("还没有预设。调好之后点「保存当前」。", 10, SUB));
            return;
        }
        for (int i = 0; i < Pre.items.size(); i++) {
            final Pre.Item it = Pre.items.get(i);
            LinearLayout line = row();
            LinearLayout l2 = col();
            l2.addView(tv(it.name, 12, TXT));
            l2.addView(tv("x" + it.speed + " · 地址 " + (it.tags.length() == 0 ? 0 : it.tags.split(",").length) + " · 脚本 " + (it.script.length() > 0 ? "有" : "无"), 10, SUB));
            line.addView(l2, lp(0, -2, 1));
            line.addView(btn("应用", new View.OnClickListener() {
                public void onClick(View v) {
                    Speed.set(it.speed);
                    Net.setOut(it.out);
                    Net.setIn(it.in);
                    Mem.addr.clear();
                    Mem.vals.clear();
                    Mem.typs.clear();
                    int n = Pre.applyTags(it.tags);
                    if (code != null) {
                        code.setText(it.script);
                    }
                    Cfg.scriptText = it.script;
                    Cfg.save("main.txt", it.script);
                    Net.save(act);
                    Touch.save();
                    toast("已应用 " + it.name + " · 地址 " + n + " · 脚本已载入（要跑点脚本页运行）");
                    render();
                }
            }), lp(-2, dp(30), 0));
            line.addView(btn("删", new View.OnClickListener() {
                public void onClick(View v) {
                    Pre.remove(act, it.name);
                    render();
                }
            }), lp(-2, dp(30), 0));
            body.addView(line);
        }
    }

    static EditText clsIn;
    static EditText webIn;
    static EditText instIn;
    static EditText ocrIn;
    static EditText glName;
    static EditText glX;
    static EditText glY;
    static EditText glW;
    static EditText glH;
    static EditText flowIn;
    static EditText netRuleIn;
    static EditText syncIn;

static EditText trgName;
    static EditText trgCond;
    static EditText trgCode;
    static AlertDialog TRGDLG;

    static void trigPage() {
        body.addView(tv("条件成立就跑脚本，跑在后台线程，和「脚本」页同一套语法。规则存在 files/tyxy/triggers.txt，跟着备份一起走。", 10, SUB));
        LinearLayout s0 = row();
        if (Trig.running()) {
            s0.addView(acc("侦听中 · 点这里停", new View.OnClickListener() {
                public void onClick(View v) {
                    Trig.stop();
                    render();
                }
            }), lp(0, dp(34), 1));
        } else {
            s0.addView(pri("开始侦听", new View.OnClickListener() {
                public void onClick(View v) {
                    Trig.start();
                    toast("条件每 250ms 判一次");
                    render();
                }
            }), lp(0, dp(34), 1));
        }
        s0.addView(btn("全开", new View.OnClickListener() {
            public void onClick(View v) {
                ArrayList<Trig.R> ls = Trig.snapshot();
                for (int i = 0; i < ls.size(); i++) {
                    ls.get(i).on = true;
                }
                Trig.save(act);
                render();
            }
        }), lp(0, dp(34), 1));
        s0.addView(btn("全关", new View.OnClickListener() {
            public void onClick(View v) {
                ArrayList<Trig.R> ls = Trig.snapshot();
                for (int i = 0; i < ls.size(); i++) {
                    ls.get(i).on = false;
                }
                Trig.save(act);
                render();
            }
        }), lp(0, dp(34), 1));
        body.addView(s0);

        LinearLayout s1 = row();
        s1.addView(btn("+ 定时", new View.OnClickListener() {
            public void onClick(View v) {
                trigNew("time 3", "");
            }
        }), lp(0, dp(30), 1));
        s1.addView(btn("+ 内存", new View.OnClickListener() {
            public void onClick(View v) {
                trigNew("mem r0 < 10", "");
            }
        }), lp(0, dp(30), 1));
        s1.addView(btn("+ 文字", new View.OnClickListener() {
            public void onClick(View v) {
                trigNew("text 包含 开始", "");
            }
        }), lp(0, dp(30), 1));
        s1.addView(btn("+ 空白", new View.OnClickListener() {
            public void onClick(View v) {
                trigNew("always", "");
            }
        }), lp(0, dp(30), 1));
        body.addView(s1);

        LinearLayout s2 = row();
        s2.addView(btn("语法说明", new View.OnClickListener() {
            public void onClick(View v) {
                info("触发条件怎么写", TRG_HELP);
            }
        }), lp(0, dp(28), 1));
        s2.addView(btn("刷新", new View.OnClickListener() {
            public void onClick(View v) {
                Trig.load(act);
                render();
            }
        }), lp(0, dp(28), 1));
        s2.addView(btn("清日志", new View.OnClickListener() {
            public void onClick(View v) {
                Trig.clearLog();
                render();
            }
        }), lp(0, dp(28), 1));
        body.addView(s2);

        sec("规则");
        ArrayList<Trig.R> ls = Trig.snapshot();
        if (ls.isEmpty()) {
            body.addView(tv("还没有规则。点上面「+ 定时 / + 内存 / + 文字」建一条：条件成立就跑那段脚本。", 10, SUB));
        }
        for (int i = 0; i < ls.size(); i++) {
            final Trig.R r = ls.get(i);
            LinearLayout c = col();
            c.setBackground(box(0xFF0E1A22, 10, r.on ? 0xFF2F6B5C : LINE));
            c.setPadding(dp(9), dp(3), dp(9), dp(7));
            LinearLayout h = row();
            TextView nm = tv(r.name, 11, r.on ? ACC : SUB);
            nm.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            h.addView(nm, lp(0, -2, 1));
            h.addView(btn(r.on ? "关" : "开", new View.OnClickListener() {
                public void onClick(View v) {
                    r.on = !r.on;
                    Trig.save(act);
                    render();
                }
            }), lp(-2, dp(26), 0));
            h.addView(btn("跑", new View.OnClickListener() {
                public void onClick(View v) {
                    String s = Trig.run(r.name);
                    toast(s);
                    render();
                }
            }), lp(-2, dp(26), 0));
            h.addView(btn("改", new View.OnClickListener() {
                public void onClick(View v) {
                    trigEdit(r);
                }
            }), lp(-2, dp(26), 0));
            h.addView(btn("删", new View.OnClickListener() {
                public void onClick(View v) {
                    Trig.remove(r);
                    Trig.save(act);
                    toast("已删除");
                    render();
                }
            }), lp(-2, dp(26), 0));
            c.addView(h, new LinearLayout.LayoutParams(-1, -2));
            c.addView(tv(r.cond.length() == 0 ? "无条件" : r.cond, 10, 0xFF8FB3C4));
            StringBuilder sub = new StringBuilder();
            sub.append("冷却 ").append(r.cool).append("ms · 命中 ").append(r.hits);
            if (r.once) {
                sub.append(" · 一次性");
            }
            if (r.lastWhy.length() > 0) {
                sub.append(" · 上次 ").append(r.lastWhy);
            }
            if (r.code.trim().length() == 0) {
                sub.append(" · 没写脚本");
            }
            c.addView(tv(sub.toString(), 10, SUB));
            body.addView(c, lp(-1, -2, 0));
        }

        sec("日志");
        body.addView(tv(tailOf(Trig.logText(), 12), 10, 0xFF9FB6C6));
        body.addView(tv("脚本函数：trigRun(名字) / trigOn(名字) / trigOff(名字) / trigList()", 10, SUB));
    }

    static String tailOf(String s, int n) {
        if (s == null || s.length() == 0) {
            return "还没有记录。开侦听后，命中一次这里就多一行。";
        }
        String[] ls = s.split("\n");
        StringBuilder b = new StringBuilder();
        int from = Math.max(0, ls.length - n);
        for (int i = from; i < ls.length; i++) {
            b.append(ls[i]).append('\n');
        }
        return b.toString();
    }

    static final String TRG_HELP = "一行一条规则，条件可以 && 串联，全部成立才跑脚本。\n\n"
            + "time 3\n每 3 秒来一次。\n\n"
            + "mem r0 < 10\n看第 0 条搜索结果。目标写法：\n"
            + "  r0 / r3      搜索结果第几条，类型自动跟着结果走\n"
            + "  0x7f3a0000   绝对地址，默认用内存页当前类型\n"
            + "  12|libil2cpp.so#1a2b  静态地址串（记为静态得到的那种）\n"
            + "运算符：> < >= <= = == != ，可以补第 4 个词指定类型 int/float/double/long/short/byte。\n"
            + "例：mem 0x7f00 int < 10    mem r0 float >= 100\n\n"
            + "text 包含 开始\ntext 等于 继续\ntext 不含 广告\n读当前界面所有文字（TextView），包含/等于/不含都可以。\n\n"
            + "always\n每次都成立，配合冷却用，等于「每 N 毫秒一次」。\n\n"
            + "写法示例：\n"
            + "mem r0 < 10 && text 包含 失败  =>  脚本里写 click(540,1200)\n\n"
            + "脚本里能用的：内存搜索改写冻结、点击滑动、找色、改文字、变速、网络开关这些全都在，和「脚本」页一致。\n\n"
            + "注意：脚本是单线程的，上一条还没跑完，新的触发会被跳过（日志会写一行跳过）。真要连点，用 click 循环写在脚本里，不要靠高频触发。";

    static void trigNew(final String cond, final String code) {
        ask("新建触发", "起个名字，比如：血少回血 / 每 3 秒点一下", "", new Done() {
            public void ok(String s) {
                String n = s.trim();
                if (n.length() == 0) {
                    toast("名字不能空");
                    return;
                }
                if (Trig.find(n) != null) {
                    toast("已经有同名规则");
                    return;
                }
                Trig.R r = Trig.add(n, cond, code);
                r.on = true;
                r.cool = 1000;
                Trig.save(act);
                render();
                trigEdit(r);
            }
        });
    }

    static void trigEdit(final Trig.R r) {
        LinearLayout l = col();
        l.setPadding(dp(14), dp(6), dp(14), 0);
        trgName = inp("名字", r.name, false);
        trgCond = inp("time 3 / mem r0 < 10 / text 包含 开始", r.cond, false);
        final EditText cool2 = inp("冷却毫秒", String.valueOf(r.cool), true);
        trgCode = new EditText(act);
        trgCode.setTextSize(11);
        trgCode.setHint("脚本，比如：click(540,1200)");
        trgCode.setHintTextColor(SUB);
        trgCode.setTextColor(TXT);
        trgCode.setBackground(box(0xFF0A1218, 8, LINE));
        trgCode.setPadding(dp(8), dp(6), dp(8), dp(6));
        trgCode.setGravity(Gravity.TOP | Gravity.LEFT);
        trgCode.setMinLines(5);
        trgCode.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        trgCode.setText(r.code);
        l.addView(tv("名字", 10, SUB));
        l.addView(trgName, new LinearLayout.LayoutParams(-1, dp(36)));
        l.addView(tv("条件（点「语法说明」看写法）", 10, SUB));
        l.addView(trgCond, new LinearLayout.LayoutParams(-1, dp(36)));
        l.addView(tv("冷却毫秒（两次触发至少隔这么久）", 10, SUB));
        l.addView(cool2, new LinearLayout.LayoutParams(-1, dp(36)));
        l.addView(tv("脚本", 10, SUB));
        l.addView(trgCode, new LinearLayout.LayoutParams(-1, dp(140)));
        final EditText onceBox = inp("一次性：填 1 触发一次就自动关，0 是反复", r.once ? "1" : "0", false);
        l.addView(onceBox, new LinearLayout.LayoutParams(-1, dp(36)));
        try {
            if (TRGDLG != null && TRGDLG.isShowing()) {
                TRGDLG.dismiss();
            }
        } catch (Throwable t) {
        }
        TRGDLG = new AlertDialog.Builder(act)
                .setTitle("触发规则")
                .setView(l)
                .setPositiveButton("保存", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        String n = trgName.getText().toString().trim();
                        if (n.length() == 0) {
                            toast("名字不能空");
                            return;
                        }
                        Trig.R other = Trig.find(n);
                        if (other != null && other != r) {
                            toast("已经有同名规则");
                            return;
                        }
                        r.name = n;
                        r.cond = trgCond.getText().toString().trim();
                        r.code = trgCode.getText().toString();
                        r.cool = (int) num(cool2);
                        if (r.cool < 100) {
                            r.cool = 100;
                        }
                        r.once = "1".equals(onceBox.getText().toString().trim());
                        Trig.save(act);
                        toast("已保存");
                        render();
                    }
                })
                .setNeutralButton("打开脚本页写", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        if (code == null) {
                            code = new EditText(act);
                        }
                        code.setText(r.code);
                        tab = T_SCRIPT;
                        render();
                    }
                })
                .setNegativeButton("取消", null)
                .create();
        TRGDLG.show();
    }

    static void convDlg() {
        ask("界面上显示的数", "照屏幕上看到的填，金币 1000、血量 12.5 都行", "", new Done() {
            public void ok(String str) {
                double v;
                try {
                    v = Double.parseDouble(str.trim());
                } catch (Throwable te) {
                    toast("要数字");
                    return;
                }
                showConv(v);
            }
        });
    }

    static void showConv(final double v) {
        final java.util.ArrayList<String> lb = new java.util.ArrayList<String>();
        final java.util.ArrayList<Double> vv = new java.util.ArrayList<Double>();
        final java.util.ArrayList<Integer> tt = new java.util.ArrayList<Integer>();
        long smi = Math.round(v) * 2L + 1L;
        lb.add("整数原值 " + Mem.fmt(v, Mem.INT));
        vv.add(Double.valueOf(v));
        tt.add(Integer.valueOf(Mem.INT));
        lb.add("浮点原值 " + Mem.fmt(v) + "（4 字节）");
        vv.add(Double.valueOf(v));
        tt.add(Integer.valueOf(Mem.FLOAT));
        lb.add("双精度原值 " + Mem.fmt(v) + "（8 字节）");
        vv.add(Double.valueOf(v));
        tt.add(Integer.valueOf(Mem.DOUBLE));
        lb.add("SMI " + smi + "（JS 引擎：值×2+1）");
        vv.add(Double.valueOf((double) smi));
        tt.add(Integer.valueOf(Mem.INT));
        lb.add("定点 ×10 " + Math.round(v * 10) + "（内存里存的是这个整数）");
        vv.add(Double.valueOf((double) Math.round(v * 10)));
        tt.add(Integer.valueOf(Mem.INT));
        lb.add("定点 ×100 " + Math.round(v * 100) + "（金额按分存最常见）");
        vv.add(Double.valueOf((double) Math.round(v * 100)));
        tt.add(Integer.valueOf(Mem.INT));
        lb.add("定点 ×1000 " + Math.round(v * 1000));
        vv.add(Double.valueOf((double) Math.round(v * 1000)));
        tt.add(Integer.valueOf(Mem.INT));
        if (v != Math.floor(v)) {
            lb.add("取整 " + Math.round(v) + "（小数部分被截掉的存法）");
            vv.add(Double.valueOf((double) Math.round(v)));
            tt.add(Integer.valueOf(Mem.INT));
        }
        String[] items = new String[lb.size()];
        for (int i = 0; i < items.length; i++) {
            items[i] = lb.get(i);
        }
        new AlertDialog.Builder(act).setTitle("「" + Mem.fmt(v) + "」可能存成这些，点一个直接搜").setItems(items, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                Mem.typeAll = false;
                Mem.type = tt.get(w).intValue();
                tab = T_MEM;
                scanGo(vv.get(w).doubleValue(), 0, 0, false, "conv(" + lb.get(w) + ")");
                toast("按「" + lb.get(w) + "」在搜");
            }
        }).setNeutralButton("反算：内存值→界面值", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                ask("内存里看到的值", "比如 2001、100000", "", new Done() {
                    public void ok(String str) {
                        long m;
                        try {
                            m = Long.parseLong(str.trim());
                        } catch (Throwable te) {
                            toast("要整数");
                            return;
                        }
                        StringBuilder b = new StringBuilder();
                        b.append("2001 这种（SMI）→ 界面 ").append((m - 1) / 2).append('\n');
                        b.append("×10 定点 → 界面 ").append(Mem.fmt(m / 10.0)).append('\n');
                        b.append("×100 定点 → 界面 ").append(Mem.fmt(m / 100.0)).append('\n');
                        b.append("×1000 定点 → 界面 ").append(Mem.fmt(m / 1000.0)).append('\n');
                        b.append("原值 → 界面 ").append(m).append('\n');
                        b.append("\n哪个像屏幕上的数，就说明是那种存法。");
                        new AlertDialog.Builder(act).setTitle("反算结果").setMessage(b.toString())
                                .setPositiveButton("知道了", null).show();
                    }
                });
            }
        }).setNegativeButton("关", null).show();
    }

    static void tools() {
        body.addView(tv("外观", 10, ACC));
        body.addView(tv("主题现在是「" + Theme.name() + "」，换一套整个面板的颜色立刻跟着变；动画是面板弹起、切页时的淡入，嫌卡就关掉。", 10, SUB));
        LinearLayout th = row();
        th.addView(acc("换主题", new View.OnClickListener() {
            public void onClick(View v) {
                Theme.next();
                toast("主题：" + Theme.name());
                render();
            }
        }), lp(0, dp(32), 1));
        th.addView(acc(Theme.anim ? "动画已开" : "动画已关", new View.OnClickListener() {
            public void onClick(View v) {
                Theme.setAnim(!Theme.anim);
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(th);
        LinearLayout th2 = row();
        for (int i = 0; i < Theme.NAMES.length; i++) {
            final int ti = i;
            th2.addView(btn(Theme.NAMES[i], new View.OnClickListener() {
                public void onClick(View v) {
                    Theme.set(ti);
                    toast("主题：" + Theme.name());
                    render();
                }
            }), lp(0, dp(28), 1));
        }
        body.addView(th2);
        body.addView(tv("线程与内存档位", 10, ACC));
        body.addView(tv("后台线程数越大同时跑的任务越多；内存档位影响搜索块大小和结果上限，机器卡就往省电调。", 10, SUB));
        LinearLayout wl = row();
        wl.addView(acc("线程 " + Work.levelName(), new View.OnClickListener() {
            public void onClick(View v) {
                Work.nextLevel();
                toast("线程档位：" + Work.levelName() + "（" + Work.CORE + " 条）");
                render();
            }
        }), lp(0, dp(32), 1));
        wl.addView(acc("内存 " + Mem.levelName(), new View.OnClickListener() {
            public void onClick(View v) {
                Mem.nextLevel();
                toast("内存档位：" + Mem.levelName());
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(wl);
        body.addView(tv("现在活跃 " + Work.busy() + " 条、排队 " + Work.queued() + " 项；内存块 " + Mem.blockKb() + "KB、结果上限 " + Mem.resMax(), 10, SUB));

        String pkgNow;
        try {
            pkgNow = Inj.pkgn();
        } catch (Throwable tp) {
            pkgNow = null;
        }
        String engNow;
        try {
            engNow = Mem.engine()[0];
        } catch (Throwable te) {
            engNow = "未知";
        }
        body.addView(tv("这个应用：" + (pkgNow == null ? "拿不到包名" : pkgNow)
                + " · " + Mem.ptrBits() + " 位 · 引擎 " + engNow
                + " · 通道 " + (Mem.chan.length() > 0 ? Mem.chan : "还没读过")
                + (Mem.mapsVia.length() > 0 ? (" · maps " + Mem.mapsVia) : "")
                + " · " + Env.mode(), 9, SUB));
        LinearLayout acRow = row();
        acRow.addView(acc("地址 + 偏移 计算", new View.OnClickListener() {
            public void onClick(View v) {
                addrCalc();
            }
        }), lp(0, dp(30), 1));
        acRow.addView(acc("看当前冻结清单", new View.OnClickListener() {
            public void onClick(View v) {
                fzList();
            }
        }), lp(0, dp(30), 1));
        acRow.addView(acc("数值换算（引擎编码）", new View.OnClickListener() {
            public void onClick(View v) {
                convDlg();
            }
        }), lp(0, dp(30), 1));
        body.addView(acRow);
        LinearLayout fmRow = row();
        fmRow.addView(acc("冻结方式：" + Mem.fzModeName(), new View.OnClickListener() {
            public void onClick(View v) {
                Mem.fzMode = (Mem.fzMode + 1) % 4;
                Cfg.put("fzmode", String.valueOf(Mem.fzMode));
                if (Mem.fzMode == 3) {
                    ask("区间下限", "跌到这个数以下才补回来，例如 80", Mem.fmt(Mem.fzLo), new Done() {
                        public void ok(String a1) {
                            final double lo;
                            try {
                                lo = Double.parseDouble(a1.trim());
                            } catch (Throwable te) {
                                toast("要数字");
                                return;
                            }
                            ask("区间上限", "涨到这个数以上才压回去，例如 120", Mem.fmt(Mem.fzHi), new Done() {
                                public void ok(String a2) {
                                    double hi;
                                    try {
                                        hi = Double.parseDouble(a2.trim());
                                    } catch (Throwable te) {
                                        toast("要数字");
                                        return;
                                    }
                                    Mem.fzLo = lo;
                                    Mem.fzHi = hi;
                                    Cfg.put("fzlo", Mem.fmt(lo));
                                    Cfg.put("fzhi", Mem.fmt(hi));
                                    toast("只锁区间：" + Mem.fmt(lo) + "~" + Mem.fmt(hi) + "，区间里不动，出去了才拉回最近的边");
                                    render();
                                }
                            });
                        }
                    });
                    return;
                }
                toast(Mem.fzMode == 0 ? "硬写：一直是这个值（最直接，也最容易被服务器看出异常）"
                        : (Mem.fzMode == 1 ? "只往上补：只有它掉到目标以下才补回去，不削高"
                                : "只往下压：只有它涨到目标以上才压回去，不补低"));
                render();
            }
        }), lp(0, dp(30), 1));
        fmRow.getChildAt(0).setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View v) {
                ask("区间下限", "当前 " + Mem.fmt(Mem.fzLo) + "，跌到这以下才补回来", Mem.fmt(Mem.fzLo), new Done() {
                    public void ok(String a1) {
                        final double lo;
                        try {
                            lo = Double.parseDouble(a1.trim());
                        } catch (Throwable te) {
                            toast("要数字");
                            return;
                        }
                        ask("区间上限", "当前 " + Mem.fmt(Mem.fzHi) + "，涨到这以上才压回去", Mem.fmt(Mem.fzHi), new Done() {
                            public void ok(String a2) {
                                double hi;
                                try {
                                    hi = Double.parseDouble(a2.trim());
                                } catch (Throwable te) {
                                    toast("要数字");
                                    return;
                                }
                                Mem.fzLo = lo;
                                Mem.fzHi = hi;
                                Cfg.put("fzlo", Mem.fmt(lo));
                                Cfg.put("fzhi", Mem.fmt(hi));
                                toast("区间改成 " + Mem.fmt(lo) + "~" + Mem.fmt(hi) + "（已经冻着的按新区间算）");
                                render();
                            }
                        });
                    }
                });
                return true;
            }
        });
        body.addView(fmRow);

        sec("崩溃记录（闪退过一次就来这里看）");
        String cLast = Crash.LAST;
        if (cLast.length() > 0) {
            String one = "";
            String[] cl = cLast.split("\n");
            for (int ci = 0; ci < cl.length; ci++) {
                String ln = cl[ci];
                if (ln.indexOf("Exception") >= 0 || ln.indexOf("Error") >= 0) {
                    one = ln.trim();
                    break;
                }
            }
            if (one.length() == 0) {
                one = cl.length > 2 ? cl[2].trim() : cLast.trim();
            }
            if (one.length() > 90) {
                one = one.substring(0, 90) + "…";
            }
            body.addView(tv("上次崩溃：" + one, 10, WARN));
        } else {
            body.addView(tv("这次进程里还没崩过。崩溃记录只写在本应用自己的 files/tyxy/crash.txt，不进日志墙。", 10, SUB));
        }
        LinearLayout cr = row();
        cr.addView(btn("看崩溃记录", new View.OnClickListener() {
            public void onClick(View v) {
                info("崩溃记录", Crash.text());
            }
        }), lp(0, dp(30), 1));
        cr.addView(btn("清空", new View.OnClickListener() {
            public void onClick(View v) {
                Crash.clear();
                toast("已清空崩溃记录");
                render();
            }
        }), lp(-2, dp(30), 0));
        body.addView(cr);

        LinearLayout dm = row();
        dm.addView(btn("数据文件（看占用 / 单独删）", new View.OnClickListener() {
            public void onClick(View v) {
                dataList();
            }
        }), lp(0, dp(30), 1));
        dm.addView(btn("内存编辑器（填地址）", new View.OnClickListener() {
            public void onClick(View v) {
                ask("看哪里的内存", "十六进制地址，比如 7f3c1a2b4000；会显示这段起 256 字节", "", new Done() {
                    public void ok(String str) {
                        try {
                            long a = Long.parseLong(str.trim().replace("0x", ""), 16);
                            hexDlg(a);
                        } catch (Throwable t) {
                            toast("地址要写成十六进制");
                        }
                    }
                });
            }
        }), lp(0, dp(30), 1));
        body.addView(dm);

        sec("后台任务（现在到底在跑什么）");
        String sl = Tasks.scanLeft();
        body.addView(tv(Tasks.coreState() + "\n" + Tasks.summary() + (sl.length() > 0 ? "\n" + sl : ""), 10, sl.length() > 0 ? WARN : SUB));
        LinearLayout tkr = row();
        tkr.addView(btn("刷新", new View.OnClickListener() {
            public void onClick(View v) {
                render();
            }
        }), lp(0, dp(30), 1));
        tkr.addView(btn("停冻结追写", new View.OnClickListener() {
            public void onClick(View v) {
                int n = Mem.frozenCount();
                Mem.unfreezeAll();
                toast(n == 0 ? "本来就没在冻结" : ("解冻了 " + n + " 条，追写线程会自己停"));
                render();
            }
        }), lp(0, dp(30), 1));
        tkr.addView(btn("停盯住", new View.OnClickListener() {
            public void onClick(View v) {
                Mem.watchStop();
                toast("盯住已停");
                render();
            }
        }), lp(0, dp(30), 1));
        body.addView(tkr);
        LinearLayout tkr2 = row();
        tkr2.addView(btn("结果行：" + (Cfg.lean ? "精简（改/冻/⋯）" : "完整（7 个键）"), new View.OnClickListener() {
            public void onClick(View v) {
                Cfg.lean = !Cfg.lean;
                Cfg.put("lean", Cfg.lean ? "1" : "0");
                toast(Cfg.lean ? "已改精简：每行只留 改 / 冻 / ⋯，其余在 ⋯ 里，翻页明显轻" : "已改完整：所有按钮都摆出来，行会变宽");
                render();
            }
        }), lp(0, dp(30), 1));
        body.addView(tkr2);
        LinearLayout tkr3 = row();
        tkr3.addView(btn("改值记录（" + Mem.elogCount() + " 条，可单条撤回）", new View.OnClickListener() {
            public void onClick(View v) {
                elogDlg();
            }
        }), lp(0, dp(30), 1));
        tkr3.addView(btn("清空", new View.OnClickListener() {
            public void onClick(View v) {
                Mem.elogClear();
                toast("改值记录已清空（内存里的值不变）");
                render();
            }
        }), lp(-2, dp(30), 0));
        body.addView(tkr3);

        sec("AI 接口 · 网页管理器（给外部 AI / 电脑浏览器用）");
        boolean won = Bridge.on;
        body.addView(tv(won ? ("运行中 · " + Bridge.urlLocal() + (Bridge.urlLan().length() > 0 ? ("　局域网 " + Bridge.urlLan()) : "　（局域网地址取不到，可能没连 Wi-Fi）")) : "现在是关的。开了之后，手机浏览器或同一 Wi-Fi 下的电脑浏览器都能进；端口被占会自动往后找。", 10, won ? ACC : SUB));
        LinearLayout wb1 = row();
        wb1.addView(btn("一键自检", new View.OnClickListener() {
            public void onClick(View v) {
                aiSelfCheck();
            }
        }), lp(0, dp(30), 1));
        wb1.addView(btn(won ? "关掉服务" : "开服务", new View.OnClickListener() {
            public void onClick(View v) {
                if (Bridge.on) {
                    Bridge.stop();
                    Cfg.put("webon", "0");
                    toast("已关");
                } else {
                    int lv = Integer.parseInt(Cfg.get("weblevel", "1"));
                    Bridge.level = lv < 0 ? 0 : (lv > 2 ? 2 : lv);
                    Bridge.lan = "1".equals(Cfg.get("weblan", "0"));
                    Bridge.setPort(Integer.parseInt(Cfg.get("webport", "47830")));
                    String r = Bridge.start();
                    if (Bridge.on) {
                        Cfg.put("webon", "1");
                    }
                    toast(r);
                }
                render();
            }
        }), lp(0, dp(30), 1));
        wb1.addView(btn("打开网页", new View.OnClickListener() {
            public void onClick(View v) {
                if (!Bridge.on) {
                    toast("服务没开");
                    return;
                }
                try {
                    android.content.Intent it = new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(Bridge.urlLocal()));
                    it.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
                    Res.ctx().startActivity(it);
                } catch (Throwable t) {
                    toast("打不开浏览器：" + t.getMessage());
                }
            }
        }), lp(-2, dp(30), 0));
        body.addView(wb1);
        LinearLayout wb2 = row();
        wb2.addView(btn("复制地址", new View.OnClickListener() {
            public void onClick(View v) {
                Io.copy(act, Bridge.urlLocal());
                toast("地址已复制：" + Bridge.urlLocal());
            }
        }), lp(0, dp(30), 1));
        wb2.addView(btn("复制密码", new View.OnClickListener() {
            public void onClick(View v) {
                Io.copy(act, Bridge.pass());
                toast("密码已复制");
            }
        }), lp(0, dp(30), 1));
        wb2.addView(btn("复制整段配置", new View.OnClickListener() {
            public void onClick(View v) {
                Io.copy(act, Bridge.confText());
                toast("整段配置已复制，粘给 AI 或存起来都行");
            }
        }), lp(0, dp(30), 1));
        body.addView(wb2);
        LinearLayout wb3 = row();
        wb3.addView(btn("改密码（现在 " + (Bridge.pass().length() == 8 ? "8 位" : "已设") + "）", new View.OnClickListener() {
            public void onClick(View v) {
                ask("设新密码", "纯数字，4~32 位；改完所有已登录的网页会立刻掉线，要用新密码重进", "", new Done() {
                    public void ok(String str) {
                        try {
                            Bridge.setPass(str);
                            toast("密码已改，旧会话已全部失效");
                            render();
                        } catch (Throwable t) {
                            toast(t.getMessage() == null ? "改不了" : t.getMessage());
                        }
                    }
                });
            }
        }), lp(0, dp(30), 1));
        wb3.addView(btn("授权 L" + Bridge.level + "（点着调）", new View.OnClickListener() {
            public void onClick(View v) {
                final String[] lv = {"L0 只读（看状态、读内存、看文件）", "L1 普通（搜索、跑脚本、弹提示）", "L2 高危（写内存、改配置、删文件）"};
                new AlertDialog.Builder(act).setTitle("外部 AI 能用到哪一级").setItems(lv, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        Bridge.level = w;
                        Cfg.put("weblevel", String.valueOf(w));
                        toast(w == 2 ? "已开到 L2：局域网上任何拿到密码的人都能改内存、删文件，谨慎" : ("已设为 L" + w));
                        render();
                    }
                }).show();
            }
        }), lp(0, dp(30), 1));
        body.addView(wb3);
        LinearLayout wb4 = row();
        wb4.addView(btn(Cfg.get("weblan", "0").equals("1") ? "局域网访问：开（有暴露风险）" : "局域网访问：只本机", new View.OnClickListener() {
            public void onClick(View v) {
                boolean b = !"1".equals(Cfg.get("weblan", "0"));
                Cfg.put("weblan", b ? "1" : "0");
                Bridge.lan = b;
                if (Bridge.on) {
                    Bridge.stop();
                    Bridge.start();
                }
                toast(b ? "已允许同一 Wi-Fi 的设备连入；不用时记得关" : "已收回，只允许本机 127.0.0.1");
                render();
            }
        }), lp(0, dp(30), 1));
        wb4.addView(btn(Cfg.get("webauto", "0").equals("1") ? "开机自启：开" : "开机自启：关", new View.OnClickListener() {
            public void onClick(View v) {
                boolean b = !"1".equals(Cfg.get("webauto", "0"));
                Cfg.put("webauto", b ? "1" : "0");
                toast(b ? "以后进目标应用会自动把服务拉起来" : "已关自动启动");
                render();
            }
        }), lp(0, dp(30), 1));
        body.addView(wb4);
        body.addView(tv("给 AI 的说明书在 " + (Bridge.on ? Bridge.urlLocal() : "http://127.0.0.1:" + Bridge.port() + "/") + "skill.md，把地址和密码一起给它，它自己会读。当前级别 L" + Bridge.level + (Bridge.level < 2 ? "，写内存这类高危方法会被拒，需要你在上面调到 L2。" : "，高危方法已放行。"), 10, Bridge.level >= 2 ? WARN : SUB));

        sec("启动注入（点一下开，重开目标应用就带上）");
        String mtxt;
        if (Inj.mounted >= 0) {
            mtxt = "本次进程实际装上 " + Inj.mounted + " 项";
            if (Inj.mounted < Inj.onCount()) {
                mtxt += "（开了 " + Inj.onCount() + " 项，有 " + (Inj.onCount() - Inj.mounted) + " 项没挂上：多半是这台系统没有对应的方法，换一个系统版本或关掉它）";
            }
        } else {
            mtxt = "本次进程还没装（正常：面板不在被注入的目标里时就是这个状态）";
        }
        body.addView(tv("这套开关只对「" + Inj.scope() + "」生效，别的应用各记各的，互不牵连。hook 在应用启动时装，改完要「重开目标应用」。现在开着 " + Inj.onCount() + " / " + Inj.KEYS.length + " 项 · " + mtxt + "。拿不准就全关，出问题先全关再逐个开。", 10, Inj.onCount() > 0 ? WARN : SUB));
        for (int ii = 0; ii < Inj.KEYS.length; ii++) {
            final String ik = Inj.KEYS[ii];
            final String inm = Inj.NAMES[ii];
            boolean ion = Inj.on(ik);
            LinearLayout ir = row();
            TextView ib = btn((ion ? "✔ " : "· ") + inm, new View.OnClickListener() {
                public void onClick(View v) {
                    boolean nb = !Inj.on(ik);
                    Inj.set(ik, nb);
                    toast(nb ? (inm + " 已开，重开目标应用生效") : (inm + " 已关，重开目标应用生效"));
                    render();
                }
            });
            if (ion) {
                ib.setTextColor(Theme.onAcc());
                ib.setBackground(box(ACC, 9, ACC));
            } else {
                ib.setTextColor(TXT);
                ib.setBackground(box(0xFF16232E, 9, 0xFF27404F));
            }
            ir.addView(ib, lp(0, dp(30), 1));
            body.addView(ir);
            body.addView(tv(Inj.DESC[ii], 8, SUB));
        }
        LinearLayout iRow = row();
        iRow.addView(acc("全部关掉", new View.OnClickListener() {
            public void onClick(View v) {
                for (int j2 = 0; j2 < Inj.KEYS.length; j2++) {
                    Inj.set(Inj.KEYS[j2], false);
                }
                toast("启动注入全关了，重开目标应用生效");
                render();
            }
        }), lp(0, dp(30), 1));
        iRow.addView(acc("全部打开", new View.OnClickListener() {
            public void onClick(View v) {
                for (int j2 = 0; j2 < Inj.KEYS.length; j2++) {
                    Inj.set(Inj.KEYS[j2], true);
                }
                toast("启动注入全开了，重开目标应用生效");
                render();
            }
        }), lp(0, dp(30), 1));
        body.addView(iRow);

        sec("性能与兼容（卡顿或冲突时按需开关）");
        body.addView(tv(Cfg.low ? "低功耗：开（搜索只用 2 个线程、冻结间隔放慢 3 倍，省电省热，改值反应稍慢）。改完要重开目标应用才生效。"
                : "低功耗：关（搜索用满线程、冻结 120ms 一轮）。发热、掉帧、几个功能同时开就卡，先开这个。", 9, Cfg.low ? WARN : SUB));
        body.addView(tv(Cfg.webInj ? "网页注入：开（浏览器类应用里给页面挂球和数据台）"
                : "网页注入：关（完全不往网页里塞东西，最不容易和页面自身脚本打架）。", 9, Cfg.webInj ? SUB : WARN));
        body.addView(tv(Cfg.jsBall ? "注入球：两套都留（两个球可能重叠、互相遮挡，不推荐）"
                : "注入球：只留一个（页面数据台优先，会自动收掉另一套，避免双球互相挡）。", 9, Cfg.jsBall ? WARN : SUB));
        body.addView(tv(Cfg.sysBall ? "系统球：开（球挂在系统层，弹窗、小窗、桌面上都能拖，需要「显示在其他应用上层」权限；开了会一直显示到关掉或退出应用）"
                : "系统球：关（球挂在当前页面里，遇到弹窗或小窗口会被窗口边界限制）。球被吸住/拉不出来，就开这个。", 9, Cfg.sysBall ? WARN : SUB));
        LinearLayout pRow = row();
        pRow.addView(acc(Cfg.low ? "关低功耗" : "开低功耗", new View.OnClickListener() {
            public void onClick(View v) {
                Cfg.put("low", Cfg.low ? "0" : "1");
                toast(Cfg.low ? "低功耗已开" : "低功耗已关");
                render();
            }
        }), lp(0, dp(30), 1));
        pRow.addView(acc(Cfg.webInj ? "关网页注入" : "开网页注入", new View.OnClickListener() {
            public void onClick(View v) {
                Cfg.put("webinj", Cfg.webInj ? "0" : "1");
                toast(Cfg.webInj ? "已关，重开目标应用生效" : "已开，重开目标应用生效");
                render();
            }
        }), lp(0, dp(30), 1));
        body.addView(pRow);
        LinearLayout pRow2 = row();
        pRow2.addView(acc(Cfg.jsBall ? "只留一个球" : "两套都留", new View.OnClickListener() {
            public void onClick(View v) {
                Cfg.put("jsball", Cfg.jsBall ? "0" : "1");
                toast(Cfg.jsBall ? "已改成只留一个" : "已开双球，可能重叠");
                render();
            }
        }), lp(0, dp(30), 1));
        body.addView(acc("去授权「显示在其他应用上层」", new View.OnClickListener() {
            public void onClick(View v) {
                if (act == null) {
                    toast("先切到目标应用");
                    return;
                }
                try {
                    android.content.Intent it = new android.content.Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:" + act.getPackageName()));
                    it.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
                    act.startActivity(it);
                    toast("把这一项打开，回来再开系统球");
                } catch (Throwable t) {
                    toast("这个系统没有这个设置页，去手机设置里找「悬浮窗/显示在其他应用上层」");
                }
            }
        }), lp(-1, dp(32), 1));
        pRow2.addView(acc(Cfg.sysBall ? "关系统球" : "开系统球", new View.OnClickListener() {
            public void onClick(View v) {
                boolean b = !Cfg.sysBall;
                Cfg.put("sysball", b ? "1" : "0");
                if (b) {
                    sysBall(act);
                    if (sysOn) {
                        toast("系统球已开：弹窗、小窗、桌面上都能拖");
                    } else if (act != null && !Overlay.perm(act)) {
                        toast("没成：缺「显示在其他应用上层」权限，还是用原来的球");
                    } else {
                        toast("没成：系统不允许加悬浮窗，还是用原来的球");
                    }
                } else {
                    if (sysOn) {
                        Overlay.remove();
                        sysOn = false;
                        sball = null;
                    }
                    if (ball != null) {
                        ball.setVisibility(View.VISIBLE);
                    }
                    toast("系统球已关");
                }
                render();
            }
        }), lp(0, dp(30), 1));
        body.addView(pRow2);

        sec("运行环境");
        body.addView(tv(Env.mode(), 11, TXT));
        for (int i = 0; i < Env.lines().size(); i++) {
            body.addView(tv(Env.lines().get(i), 10, SUB));
        }
        body.addView(tv(Env.advice(act), 10, always ? SUB : WARN));
        try {
            String wmTxt = "窗口：挂载 " + (dec == null ? "无" : (dec.getWidth() + "x" + dec.getHeight()));
            if (dlgOn) {
                wmTxt = wmTxt + " · 有弹窗盖着（球暂时看不见，关掉就回来）";
            } else {
                wmTxt = wmTxt + " · 无弹窗";
            }
            if (act != null && floating(act)) {
                wmTxt = wmTxt + " · 当前是浮动小窗（球只能在窗口内动，系统限制）";
            }
            body.addView(tv(wmTxt, 10, dlgOn ? WARN : SUB));
        } catch (Throwable tw) {
        }
        LinearLayout er = row();
        er.addView(btn("重新识别环境", new View.OnClickListener() {
            public void onClick(View v) {
                Env.rootCache = null;
                Env.fwCache = null;
                Env.cmdCache = null;
                toast(Env.mode());
                render();
            }
        }), lp(0, dp(30), 1));
        er.addView(btn("复制环境信息", new View.OnClickListener() {
            public void onClick(View v) {
                StringBuilder b = new StringBuilder();
                for (int i = 0; i < Env.lines().size(); i++) {
                    b.append(Env.lines().get(i)).append('\n');
                }
                Io.copy(act, b.toString());
                toast("已复制");
            }
        }), lp(0, dp(30), 1));
        body.addView(er);

        sec("目标引擎 / 加固");
        ArrayList<String> sh = Shell.scan(act);
        if (sh.isEmpty()) {
            body.addView(tv("这个应用没识别到加固壳或已知引擎，是最省事的情况。", 10, SUB));
        } else {
            for (int i = 0; i < sh.size(); i++) {
                body.addView(tv("· " + sh.get(i), 10, Shell.hardened(sh) ? WARN : TXT));
            }
        }
        String sAdv = Shell.advice(sh);
        if (sAdv.length() > 0) {
            body.addView(tv(sAdv, 10, SUB));
        }

        sec("重置");
        body.addView(btn("恢复出厂设置（先自动备份）", new View.OnClickListener() {
            public void onClick(View v) {
                new AlertDialog.Builder(act).setTitle("恢复出厂设置").setMessage("会先打一个备份包，然后把所有配置清回默认：作用域、规则、脚本、动作、书签、锁定、预设、触发。out 目录和资源库不动。")
                        .setPositiveButton("确认重置", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int w) {
                                String bak = Backup.export(act);
                                resetAll();
                                toast(bak.startsWith("ERR") ? "重置了，但备份失败：" + bak : "已重置，备份在 " + bak.split("\\|")[0]);
                                render();
                            }
                        }).setNegativeButton("算了", null).show();
            }
        }), lp(-1, dp(32), 0));

        sec("启动保护（一进就闪退先调这里）");
        body.addView(tv(Cfg.delay == 0 ? "现在是立刻挂载。检测型应用常在启动那 1~2 秒里扫一遍，撞上了就闪退。" : ("现在是延迟 " + (Cfg.delay / 1000.0) + " 秒再挂载，先让它把启动检查跑完。"), 10, Cfg.delay == 0 ? SUB : ACC));
        LinearLayout dl = row();
        final int[] dv = {0, 800, 1500, 2500, 4000};
        for (int i = 0; i < dv.length; i++) {
            final int ms = dv[i];
            String lb = ms == 0 ? "立刻" : (ms < 1000 ? (ms + "ms") : (ms / 1000) + "s");
            dl.addView(btn(Cfg.delay == ms ? "· " + lb : lb, new View.OnClickListener() {
                public void onClick(View v) {
                    Cfg.put("delay", String.valueOf(ms));
                    toast(ms == 0 ? "已改成立刻挂载" : ("启动后 " + ms + "ms 才挂球，重开应用生效"));
                    render();
                }
            }), lp(0, dp(30), 1));
        }
        body.addView(dl);

        sec("悬浮球");
        LinearLayout bl = row();
        bl.addView(btn(always ? "常显：开" : "常显：关", new View.OnClickListener() {
            public void onClick(View v) {
                always = !always;
                saveUi();
                if (always) {
                    startKeeper();
                    keepBall();
                }
                toast(always ? "已开：球丢了会自动补回来，一进应用就显示" : "已关：只在正常时机挂载");
                render();
            }
        }), lp(0, dp(30), 1));
        bl.addView(btn("马上补挂", new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    attach(act);
                } catch (Throwable t) {
                }
                keepBall();
                toast("已重挂");
                render();
            }
        }), lp(0, dp(30), 1));
        bl.addView(btn(thin ? "半透明：开" : "半透明：关", new View.OnClickListener() {
            public void onClick(View v) {
                thin = !thin;
                saveUi();
                try {
                    if (ball != null && wrap != null) {
                        wrap.removeView(ball);
                    }
                    buildBall();
                } catch (Throwable t) {
                }
                toast(thin ? "已变小变淡" : "已恢复");
                render();
            }
        }), lp(0, dp(30), 1));
        bl.addView(btn("复位位置", new View.OnClickListener() {
            public void onClick(View v) {
                ballL = 0;
                ballT = 0;
                saveUi();
                try {
                    buildBall();
                } catch (Throwable t) {
                }
                toast("球回到左上角");
                render();
            }
        }), lp(0, dp(30), 1));
        body.addView(bl);
        body.addView(tv(ballDiag(), 10, SUB));
        body.addView(tv("球不出来时看这一行：容器 0x0 说明界面还没画完，层「未挂」说明被系统或别的窗口顶掉，这时候点「马上补挂」。开了常显之后每 1.5 秒自己查一次，丢了就补。", 10, SUB));

        sec("会员 / 到期");
        body.addView(tv("先按字段名把会员相关的数据全捞出来，命中就在【内存】页，每行点「附近」能看到旁边的时间戳、等级、开关。", 10, SUB));
        LinearLayout vip1 = row();
        vip1.addView(acc("找会员字段", new View.OnClickListener() {
            public void onClick(View v) {
                huntVip();
            }
        }), lp(0, dp(32), 1));
        vip1.addView(btn("找到期时间", new View.OnClickListener() {
            public void onClick(View v) {
                huntExpire();
            }
        }), lp(0, dp(32), 1));
        body.addView(vip1);
        LinearLayout vip2 = row();
        vip2.addView(btn("时间戳换算", new View.OnClickListener() {
            public void onClick(View v) {
                ask("时间换算", "填日期 2027-01-01，或填数字 1800000000 反查日期", "", new Done() {
                    public void ok(String s) {
                        toast(timeHelp(s));
                    }
                });
            }
        }), lp(0, dp(30), 1));
        vip2.addView(btn("写到选中地址", new View.OnClickListener() {
            public void onClick(View v) {
                ask("写到期时间", "日期 2027-01-01，或 永久 表示写成很大的数", "", new Done() {
                    public void ok(String s) {
                        writeTime(s);
                    }
                });
            }
        }), lp(0, dp(30), 1));
        body.addView(vip2);
        body.addView(tv("「永久会员」通常就是把到期时间写成一个很大的数（2099 年或 0 表示不过期，两种都可能），或者把 isVip 那个布尔写 1。先在附近里看清楚是哪种再动。", 10, SUB));

        sec("诊断");
        LinearLayout dg = row();
        dg.addView(btn("崩溃日志", new View.OnClickListener() {
            public void onClick(View v) {
                String t = Crash.text();
                ask("崩溃日志", "后台线程崩了、页面白了，都是这里先看。", t.length() > 1500 ? t.substring(0, 1500) : t, new Done() {
                    public void ok(String x) {
                        Io.copy(act, x);
                        toast("已复制");
                    }
                });
            }
        }), lp(0, dp(30), 1));
        dg.addView(btn("清日志", new View.OnClickListener() {
            public void onClick(View v) {
                Crash.clear();
                toast("已清");
            }
        }), lp(0, dp(30), 1));
        dg.addView(btn("线程/内存", new View.OnClickListener() {
            public void onClick(View v) {
                Runtime r = Runtime.getRuntime();
                ask("运行状态", "看是不是线程开太多或堆快满了", "线程 " + Thread.activeCount() + " · 堆用 " + ((r.totalMemory() - r.freeMemory()) / 1048576) + "MB / " + (r.maxMemory() / 1048576) + "MB · 结果 " + Mem.addr.size() + " · 冻结 " + Mem.frozenCount(), null);
            }
        }), lp(0, dp(30), 1));
        body.addView(dg);

        sec("免黑屏截屏（MediaProjection）");
        body.addView(tv("SurfaceView / 纯 GPU 画面普通截屏是黑的，这条路拿的是系统合成后的画面，3D 游戏也能取色找图。开启时系统会弹一次授权。", 10, SUB));
        LinearLayout c1 = row();
        c1.addView(acc(Cap.on() ? "捕捉中" : "开启捕捉", new View.OnClickListener() {
            public void onClick(View v) {
                if (Cap.on()) {
                    toast("已经在捕捉了（" + (Cap.w == 0 ? "?" : Cap.w + "×" + Cap.h) + "）");
                    return;
                }
                Cap.request(act);
            }
        }), lp(0, dp(32), 1));
        c1.addView(btn("关闭", new View.OnClickListener() {
            public void onClick(View v) {
                Cap.stop();
                toast("已关闭");
                render();
            }
        }), lp(0, dp(32), 1));
        c1.addView(btn("取色(屏幕中心)", new View.OnClickListener() {
            public void onClick(View v) {
                if (!Cap.on()) {
                    toast("先开启捕捉");
                    return;
                }
                int c = Cap.color(Cap.screenW() / 2, Cap.screenH() / 2);
                toast(c < 0 ? "取不到" : String.format("#%06X", c & 0xFFFFFF));
            }
        }), lp(0, dp(32), 1));
        body.addView(c1);
        LinearLayout c2 = row();
        c2.addView(btn("精确找图（慢）", new View.OnClickListener() {
            public void onClick(View v) {
                if (!Cap.on()) {
                    toast("先开启捕捉");
                    return;
                }
                final ArrayList<String> ls2 = Res.list();
                if (ls2.isEmpty()) {
                    toast("资源库是空的");
                    return;
                }
                String[] nm2 = new String[ls2.size()];
                for (int i = 0; i < ls2.size(); i++) {
                    nm2[i] = ls2.get(i);
                }
                new AlertDialog.Builder(act).setTitle("精确找哪张（原分辨率逐点比）").setItems(nm2, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface di, int k) {
                        String nm = nm2[k];
                        android.graphics.Bitmap bm = android.graphics.BitmapFactory.decodeFile(Res.file(Res.name(nm)).getAbsolutePath());
                        if (bm == null) {
                            toast("不是图片");
                            return;
                        }
                        String xy = Cap.findImgEx(bm, 12, true);
                        bm.recycle();
                        toast(xy.length() == 0 ? "没找到" : "在 " + xy);
                    }
                }).show();
            }
        }), lp(0, dp(32), 1));
        c2.addView(btn("找图（从资源库）", new View.OnClickListener() {
            public void onClick(View v) {
                if (!Cap.on()) {
                    toast("先开启捕捉");
                    return;
                }
                final ArrayList<String> ls = Res.list();
                if (ls.isEmpty()) {
                    toast("资源库是空的，先去「资源」页导入一张图");
                    return;
                }
                String[] names = new String[ls.size()];
                for (int i = 0; i < ls.size(); i++) {
                    names[i] = ls.get(i);
                }
                new AlertDialog.Builder(act).setTitle("拿哪张图去找").setItems(names, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface di, int k) {
                        String nm = names[k];
                        android.graphics.Bitmap bm = android.graphics.BitmapFactory.decodeFile(Res.file(Res.name(nm)).getAbsolutePath());
                        if (bm == null) {
                            toast("这张不是图片");
                            return;
                        }
                        String xy = Cap.findImg(bm, 24);
                        bm.recycle();
                        toast(xy.length() == 0 ? "没找到（缩小到 1/4 找的， toler 24）" : "在 " + xy + "，用动作页点它");
                        render();
                    }
                }).setNegativeButton("取消", null).show();
            }
        }), lp(0, dp(32), 1));
        body.addView(c2);

        sec("类查询（写钩子前先看清结构）");
        if (clsIn == null) {
            clsIn = inp("完整类名，如 com.tyxy.yxhj.MainActivity", "", false);
        }
        LinearLayout k1 = row();
        add(k1, clsIn, lp(0, dp(34), 1));
        k1.addView(acc("查", new View.OnClickListener() {
            public void onClick(View v) {
                String n = clsIn.getText().toString().trim();
                if (n.length() == 0) {
                    toast("先写类名");
                    return;
                }
                String t = Cls.info(n);
                ask(n.length() > 24 ? n.substring(0, 24) + "…" : n, "字段和方法都能直接写进钩子规则", t, new Done() {
                    public void ok(String s2) {
                        Io.copy(act, s2);
                        toast("已复制");
                    }
                });
            }
        }), lp(-2, dp(34), 0));
        body.addView(k1);
        body.addView(tv("看不到实例值：无 root 的 JVM 里没法枚举「某个类活着的对象」，那需要 agent。字段值只对 static 常量有效。", 10, WARN));

        sec("结构体向导（一个对象一次读完）");
        Struct.load(act);
        body.addView(tv("基址写法：0x1234abcd 绝对地址，或 libil2cpp.so+0x1a2b 模块+偏移。字段写法：名字:偏移:类型;名字:偏移:类型（类型 int/float/double/long/short/byte）。", 9, SUB));
        for (int i = 0; i < Struct.list.size() && i < 8; i++) {
            final int k = i;
            final Struct.S st = Struct.list.get(i);
            LinearLayout l = row();
            l.addView(tv(st.name + " · " + st.fs.size() + " 字段", 10, TXT), lp(0, -2, 1));
            l.addView(btn("读", new View.OnClickListener() {
                public void onClick(View v) {
                    info(st.name, Struct.read(st));
                }
            }), lp(-2, dp(28), 0));
            l.addView(btn("删", new View.OnClickListener() {
                public void onClick(View v) {
                    Struct.list.remove(k);
                    Struct.save(act);
                    render();
                }
            }), lp(-2, dp(28), 0));
            body.addView(l);
        }
        LinearLayout st1 = row();
        st1.addView(acc("新建结构体", new View.OnClickListener() {
            public void onClick(View v) {
                LinearLayout box = col();
                final EditText n1 = inp("名字，如 敌人", "", false);
                final EditText b1 = inp("基址，如 libil2cpp.so+0x1a2b 或 0x7f3a0000", "", false);
                final EditText f1 = inp("字段 hp:0x10:float;x:0x20:float;name:0x30:int", "", false);
                add(box, n1, lp(-1, dp(36), 1));
                add(box, b1, lp(-1, dp(36), 1));
                add(box, f1, lp(-1, dp(64), 1));
                new AlertDialog.Builder(act).setTitle("结构体").setView(box)
                        .setPositiveButton("存", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface di, int w) {
                                String nm = n1.getText().toString().trim();
                                if (nm.length() == 0) {
                                    toast("得有个名字");
                                    return;
                                }
                                Struct.S st = new Struct.S(nm, b1.getText().toString().trim());
                                Struct.parseFields(st, f1.getText().toString());
                                Struct.list.add(st);
                                Struct.save(act);
                                toast("存了 " + st.fs.size() + " 个字段");
                                render();
                            }
                        }).setNegativeButton("取消", null).show();
            }
        }), lp(0, dp(30), 1));
        body.addView(st1);

        sec("实例跟踪（盯住某个类的新对象）");
        if (instIn == null) {
            instIn = inp("类名，如 com.xxx.Enemy", "", false);
        }
        LinearLayout in1 = row();
        add(in1, instIn, lp(0, dp(32), 1));
        in1.addView(acc("盯住", new View.OnClickListener() {
            public void onClick(View v) {
                toast(Inst.watch(instIn.getText().toString().trim()));
                render();
            }
        }), lp(-2, dp(32), 0));
        in1.addView(btn("看实例", new View.OnClickListener() {
            public void onClick(View v) {
                info("活实例", Inst.list(instIn.getText().toString().trim()));
            }
        }), lp(-2, dp(32), 0));
        body.addView(in1);
        LinearLayout in2 = row();
        final EditText fld = inp("字段名", "", false);
        final EditText fv = inp("新值", "", true);
        add(in2, fld, lp(0, dp(30), 1));
        add(in2, fv, lp(0, dp(30), 1));
        in2.addView(btn("改最新那个", new View.OnClickListener() {
            public void onClick(View v) {
                toast(Inst.setFirst(instIn.getText().toString().trim(), fld.getText().toString().trim(), num(fv)));
            }
        }), lp(-2, dp(30), 0));
        body.addView(in2);
        body.addView(tv("这是纯 Java 能做到的「活对象」方案：挂构造函数收集实例。已经存在的对象抓不到，得让它重新创建一次。", 10, WARN));

        sec("OCR 网桥（电脑识别，手机拿字）");
        Ocr.load(act);
        if (ocrIn == null) {
            ocrIn = inp("http://电脑IP:8765/ocr", Ocr.url, false);
        }
        LinearLayout oc = row();
        add(oc, ocrIn, lp(0, dp(32), 1));
        oc.addView(btn("保存", new View.OnClickListener() {
            public void onClick(View v) {
                Ocr.save(act, ocrIn.getText().toString());
                toast("记下了");
            }
        }), lp(-2, dp(32), 0));
        oc.addView(acc("识别屏幕", new View.OnClickListener() {
            public void onClick(View v) {
                if (!Cap.on()) {
                    toast("先去上面开捕捉");
                    return;
                }
                toast("发去识别…");
                Work.run(new Runnable() {
                    public void run() {
                        final String r = Ocr.read();
                        Work.ui(new Runnable() {
                            public void run() {
                                ask("识别结果", Ocr.url, r, new Done() {
                                    public void ok(String x) {
                                        Io.copy(act, x);
                                        toast("已复制");
                                    }
                                });
                            }
                        });
                    }
                });
            }
        }), lp(-2, dp(32), 0));
        body.addView(oc);
        body.addView(tv("用法：电脑上跑 tools/ocr_server.py（见源码包），手机和电脑同一个 Wi-Fi，把电脑地址填这里。识别在电脑算，手机只负责发图和收字，所以不需要在手机里塞 OCR 库。", 10, SUB));

        sec("底层 native（实验，仅 arm64）");
        body.addView(tv(Native.state(), 10, ACC));
        if (Native.ok && Native.lite) {
            body.addView(tv("这是 32 位精简原生库：内存读改写都能用，变速/抓包/时钟钩子在这个库里没有实现，点了不会生效。要那几样得在 64 位进程里跑。", 10, WARN));
        }
        body.addView(tv("改机器码被 SELinux 拦的时候，上面那行会显示当前上下文（u:r:…）。挂不上基本就是这个原因，不是代码写错。", 10, SUB));
        body.addView(tv("这里面是 C：直接改 libc 的机器码（inline patch），所以能做 Java 层做不到的三件事——\n· 让代码段可写（mprotect r-xp → rwx），改指令\n· 挂 clock_gettime / gettimeofday（libc 和 vDSO 都挂），做 C++ 引擎的真变速\n· 挂 sendto/recvfrom/send/recv，抓 native UDP/TCP 的收发量并按比例丢包\n\n权限处理：每次写入前只把那一页临时加写位，写完立刻按 /proc/self/maps 里记录的原始权限改回去（r-xp 还是 r-xp），不会留一个 rwx 在那儿。所有被改过的地址都记着原字节，「撤回全部补丁」能还原，不用重启。\n\n注意：不同 ROM 的 libc 可能内联这些函数，挂不上会明确报失败；armv7/x86 没有这个库，会显示没加载，其它功能照常。", 10, SUB));
        LinearLayout nt = row();
        nt.addView(acc("挂时钟（真变速）", new View.OnClickListener() {
            public void onClick(View v) {
                if (!Native.ok) {
                    toast("native 没加载，这台设备用不了");
                    return;
                }
                int r = Native.hookClock();
                toast(r == 0 ? "挂上了。现在调变速，C++ 引擎也跟着变" : "没挂上（找不到符号或页不可写）");
            }
        }), lp(0, dp(32), 1));
        nt.addView(btn("变速 x" + String.format("%.2f", Speed.scale), new View.OnClickListener() {
            public void onClick(View v) {
                final String[] k = {"0.1x 极慢", "0.25x", "0.5x", "1x 正常", "1.5x", "2x", "3x", "5x", "10x", "20x"};
                final double[] kk = {0.1, 0.25, 0.5, 1, 1.5, 2, 3, 5, 10, 20};
                new AlertDialog.Builder(act).setTitle("倍速").setItems(k, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface di, int i) {
                        Speed.set(kk[i]);
                        Speed.pause(false);
                        toast("x" + Speed.scale + (Native.ok ? "（native 也生效）" : "（只 Java 层）"));
                        render();
                    }
                }).show();
            }
        }), lp(0, dp(32), 1));
        nt.addView(btn(Speed.paused ? "继续" : "暂停", new View.OnClickListener() {
            public void onClick(View v) {
                Speed.pause(!Speed.paused);
                toast(Speed.paused ? "已暂停：动画、倒计时、冷却都停住，点继续恢复" : "已继续");
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(nt);
        LinearLayout spdRow = row();
        final double[] qk = {0.5, 1, 2, 3, 5};
        for (int i = 0; i < qk.length; i++) {
            final double qv = qk[i];
            spdRow.addView(btn(qv == 1 ? "正常" : "x" + qv, new View.OnClickListener() {
                public void onClick(View v) {
                    Speed.pause(false);
                    Speed.set(qv);
                    toast("速度 " + Speed.state());
                    render();
                }
            }), lp(0, dp(30), 1));
        }
        body.addView(spdRow);
        body.addView(tv("变速原理：挂 System.currentTimeMillis / nanoTime / SystemClock.uptimeMillis 和 sleep，把游戏看到的「现在」按比例缩放；C++ 引擎再用上面「挂时钟」走 native。暂停是让时钟停住（不是杀进程），所以界面还能点、能随时恢复。模块自己的线程（tyxy-*）和主线程不受影响，不会把自己也变慢。", 10, SUB));
        LinearLayout nt2 = row();
        nt2.addView(btn("挂底层收发", new View.OnClickListener() {
            public void onClick(View v) {
                if (!Native.ok) {
                    toast("native 没加载");
                    return;
                }
                int r = Native.hookNet(0);
                toast(r > 0 ? "挂了 " + r + " 个符号，统计在下面" : "没挂上");
                render();
            }
        }), lp(0, dp(32), 1));
        nt2.addView(btn("看统计", new View.OnClickListener() {
            public void onClick(View v) {
                if (!Native.ok) {
                    toast("native 没加载");
                    return;
                }
                toast(Native.wifi());
                Native.reset();
            }
        }), lp(0, dp(32), 1));
        nt2.addView(btn("代码段可写", new View.OnClickListener() {
            public void onClick(View v) {
                if (!Native.ok) {
                    toast("native 没加载");
                    return;
                }
                LinearLayout bx = col();
                final EditText a1 = inp("地址 0x…（模块基址+偏移也行）", "", false);
                final EditText l1 = inp("长度（字节）", "4096", true);
                add(bx, a1, lp(-1, dp(36), 1));
                add(bx, l1, lp(-1, dp(36), 1));
                new AlertDialog.Builder(act).setTitle("mprotect").setView(bx)
                        .setPositiveButton("改", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface di, int w) {
                                long a = Struct.base(a1.getText().toString().trim());
                                if (a <= 0) {
                                    toast("地址算不出来");
                                    return;
                                }
                                int r = Native.protect(a, (long) num(l1));
                                toast(r == 0 ? "这段现在 rwx，可以 patch 了" : "失败 " + r);
                            }
                        }).setNegativeButton("取消", null).show();
            }
        }), lp(0, dp(32), 1));
        body.addView(nt2);
        LinearLayout nt3 = row();
        nt3.addView(acc("native 自检", new View.OnClickListener() {
            public void onClick(View v) {
                ask("native 自检", "查的是：读 maps、解析 libc 符号、改机器码、撤回", Native.test(), null);
            }
        }), lp(0, dp(32), 1));
        nt3.addView(btn("撤回补丁", new View.OnClickListener() {
            public void onClick(View v) {
                if (!Native.ok) {
                    toast("native 没加载");
                    return;
                }
                int n = Native.restore();
                toast(n > 0 ? "还原了 " + n + " 处机器码" : "没有可撤回的补丁");
            }
        }), lp(0, dp(32), 1));
        nt3.addView(btn("权限自检", new View.OnClickListener() {
            public void onClick(View v) {
                if (!Native.ok) {
                    toast("native 没加载");
                    return;
                }
                int b = Native.audit();
                toast(b == 0 ? "干净：补丁所在页都已回到原始权限" : "有 " + b + " 页还是可写，点「撤回补丁」处理");
            }
        }), lp(0, dp(32), 1));
        body.addView(nt3);
        body.addView(tv("改包（拦下来改完再放行）：靠 trampoline 保留原函数，所以能「收→改→交回原逻辑」。规则是等长替换，收和发两个方向都做；只对走 libc 的 TCP/UDP 有效。格式：AA BB>CC DD，一行一条，最多 8 条。", 10, SUB));
        if (netRuleIn == null) {
            netRuleIn = inp("规则，例如 01 00 00 00>63 00 00 00", "", false);
        }
        body.addView(netRuleIn);
        LinearLayout nt4 = row();
        nt4.addView(acc("挂底层收发", new View.OnClickListener() {
            public void onClick(View v) {
                if (!Native.ok) {
                    toast("native 没加载");
                    return;
                }
                int r = Native.hookNet(0);
                toast(r > 0 ? "装了 " + r + " 个 trampoline hook（这次能改完放行）" : "没装上（符号找不到或被拦）");
                render();
            }
        }), lp(0, dp(32), 1));
        nt4.addView(btn("应用规则", new View.OnClickListener() {
            public void onClick(View v) {
                if (!Native.ok) {
                    toast("native 没加载");
                    return;
                }
                Native.netClearRules();
                int n = Native.addRule(netRuleIn.getText().toString());
                toast(n > 0 ? "上了 " + n + " 条改包规则" : "没有合法规则（要等长十六进制，A>B）");
            }
        }), lp(0, dp(32), 1));
        nt4.addView(btn(Native.netOnFlag() ? "改包：开" : "改包：关", new View.OnClickListener() {
            public void onClick(View v) {
                if (!Native.ok) {
                    toast("native 没加载");
                    return;
                }
                Native.netOn(Native.netOnFlag() ? 0 : 1);
                toast(Native.netOnFlag() ? "改包关了（只统计/丢包）" : "改包开了");
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(nt4);
        LinearLayout nt5 = row();
        nt5.addView(btn("改包命中数", new View.OnClickListener() {
            public void onClick(View v) {
                toast("改过 " + Native.netHits() + " 处");
            }
        }), lp(0, dp(32), 1));
        nt5.addView(btn("清空规则", new View.OnClickListener() {
            public void onClick(View v) {
                toast("清了 " + Native.netClearRules() + " 条");
            }
        }), lp(0, dp(32), 1));
        nt5.addView(btn("挂时钟含 vDSO", new View.OnClickListener() {
            public void onClick(View v) {
                if (!Native.ok) {
                    toast("native 没加载");
                    return;
                }
                ask("挂 vDSO", "vDSO 是内核映射的代码页，改它风险比 libc 高（部分内核直接拒绝或崩）", "要试就点确定", new Done() {
                    public void ok(String x) {
                        int r = Native.hookClockV(1);
                        toast(r == 0 ? "挂上了（libc + vDSO）" : "没挂上，vDSO 被拒或符号缺失");
                    }
                });
            }
        }), lp(0, dp(32), 1));
        body.addView(nt5);

        sec("离线字库（不联网认数字/字母）");
        Glyph.load(act);
        body.addView(tv("原理：把屏幕上某个字截下来当模板（学一次），之后自动二值化、切字、和模板比对。字库 " + Glyph.TPL.size() + " 个字：" + Glyph.list(), 10, SUB));
        body.addView(tv("学习：开捕捉 → 在画面上找到这个字 → 填它的位置和大小（坐标是画面像素，不是屏幕像素）→ 起名（0-9 / A-Z）→ 学。同一字体学齐 0-9 就能认所有数字。", 10, SUB));
        if (glName == null) {
            glName = inp("字（0-9 A-Z）", "", false);
            glX = inp("x", "0", true);
            glY = inp("y", "0", true);
            glW = inp("w", "0", true);
            glH = inp("h", "0", true);
        }
        LinearLayout g1 = row();
        add(g1, glName, lp(0, dp(30), 1));
        add(g1, glX, lp(0, dp(30), 1));
        add(g1, glY, lp(0, dp(30), 1));
        add(g1, glW, lp(0, dp(30), 1));
        add(g1, glH, lp(0, dp(30), 1));
        body.addView(g1);
        LinearLayout g2 = row();
        g2.addView(acc("学这个字", new View.OnClickListener() {
            public void onClick(View v) {
                if (!Cap.on()) {
                    toast("先开捕捉");
                    return;
                }
                toast(Glyph.learn(act, glName.getText().toString(), (int) num(glX), (int) num(glY), (int) num(glW), (int) num(glH)));
                render();
            }
        }), lp(0, dp(32), 1));
        g2.addView(btn("认这一块", new View.OnClickListener() {
            public void onClick(View v) {
                if (!Cap.on()) {
                    toast("先开捕捉");
                    return;
                }
                String t = Glyph.read((int) num(glX), (int) num(glY), (int) num(glW), (int) num(glH));
                toast(t.length() == 0 ? "没认出来（字库空或没学到这个字体）" : "认到：" + t);
            }
        }), lp(0, dp(32), 1));
        g2.addView(btn("认全屏", new View.OnClickListener() {
            public void onClick(View v) {
                if (!Cap.on()) {
                    toast("先开捕捉");
                    return;
                }
                String t = Glyph.read(0, 0, 0, 0);
                ask("离线识别", "字库 " + Glyph.TPL.size() + " 个字", t.length() == 0 ? "没认出来" : t, new Done() {
                    public void ok(String x) {
                        Io.copy(act, x);
                        toast("已复制");
                    }
                });
            }
        }), lp(0, dp(32), 1));
        body.addView(g2);

        sec("流程 / 状态机（条件 → 动作）");
        Flow.load(act);
        body.addView(tv("一行一条规则：条件 => 动作。条件可 && 连，动作可 ; 连。\n条件：mem 0x地址 int < 10 ／ color 540,900,#FF0000,30 ／ glyph 100,200,300,60 contains 开始 ／ time 5\n动作：tap 540,1200 ／ swipe 100,800,100,300,300 ／ set 0x地址 int 99999 ／ toast 文字 ／ wait 300 ／ stop", 9, SUB));
        if (flowIn == null) {
            flowIn = inp("mem 0x7f000000 int < 10 && color 540,900,#00FF00,30 => tap 540,1200", "", false);
            flowIn.setSingleLine(false);
            flowIn.setMinLines(4);
        }
        body.addView(flowIn);
        LinearLayout fl = row();
        fl.addView(acc(Flow.run ? "流程：跑着" : "开始跑", new View.OnClickListener() {
            public void onClick(View v) {
                Flow.RULES.clear();
                String[] ls = flowIn.getText().toString().split("\n");
                for (int i = 0; i < ls.length; i++) {
                    if (ls[i].trim().length() > 0) {
                        Flow.RULES.add(ls[i].trim());
                    }
                }
                Flow.save(act);
                if (Flow.run) {
                    Flow.stop();
                    toast("已停");
                } else {
                    if (Flow.RULES.isEmpty()) {
                        toast("先写一条");
                        return;
                    }
                    Flow.start();
                    toast("跑起来了，每 " + Flow.interval + "ms 判一次");
                }
                render();
            }
        }), lp(0, dp(32), 1));
        fl.addView(btn("存", new View.OnClickListener() {
            public void onClick(View v) {
                Flow.RULES.clear();
                String[] ls = flowIn.getText().toString().split("\n");
                for (int i = 0; i < ls.length; i++) {
                    if (ls[i].trim().length() > 0) {
                        Flow.RULES.add(ls[i].trim());
                    }
                }
                Flow.save(act);
                toast("存了 " + Flow.RULES.size() + " 条");
            }
        }), lp(0, dp(32), 1));
        fl.addView(btn("示例", new View.OnClickListener() {
            public void onClick(View v) {
                flowIn.setText("mem 0x7f000000 int < 10 => tap 540,1200; toast 血少了\ncolor 100,200,#FF0000,30 => swipe 100,800,100,300,300; wait 500\nglyph 100,200,300,60 contains 开始 => tap 540,1600");
                toast("填了三条示例，改成你的");
            }
        }), lp(0, dp(32), 1));
        body.addView(fl);

        sec("多开同步（同机多实例）");
        body.addView(tv("同一個游戏开了两个窗口时：一个当主，另一个连 127.0.0.1:" + Sync.PORT + "，主收到指令会原样执行（tap / swipe / set / script）。地址在两个进程里不一样，set 只适合同布局的单机；跨窗口更稳的是同步点击和脚本。", 10, SUB));
        body.addView(tv(Sync.state(), 10, ACC));
        body.addView(tv("共享状态：" + (Sync.states().length() == 0 ? "（还没有，发一条 state hp 120 试试）" : Sync.states()), 10, SUB));
        LinearLayout sy = row();
        sy.addView(acc("开总线(主)", new View.OnClickListener() {
            public void onClick(View v) {
                Sync.startServer();
                toast("主总线开着，端口 " + Sync.PORT);
                render();
            }
        }), lp(0, dp(32), 1));
        sy.addView(btn("连主", new View.OnClickListener() {
            public void onClick(View v) {
                Sync.connect();
                toast("连 127.0.0.1:" + Sync.PORT);
                render();
            }
        }), lp(0, dp(32), 1));
        sy.addView(btn("停", new View.OnClickListener() {
            public void onClick(View v) {
                Sync.stop();
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(sy);
        if (syncIn == null) {
            syncIn = inp("要同步的指令，如 tap 540,1200", "", false);
        }
        LinearLayout sy2 = row();
        add(sy2, syncIn, lp(0, dp(30), 1));
        sy2.addView(btn("发", new View.OnClickListener() {
            public void onClick(View v) {
                String c = syncIn.getText().toString().trim();
                if (c.length() == 0) {
                    toast("写点东西");
                    return;
                }
                Sync.send(c);
                toast("发出去了");
            }
        }), lp(-2, dp(30), 0));
        body.addView(sy2);

        sec("备份与迁移");
        body.addView(tv("备份 / 合并导入（可只导某几段）", 10, ACC));
        LinearLayout b1 = row();
        b1.addView(acc("导出到文件", new View.OnClickListener() {
            public void onClick(View v) {
                maskDialog("导出哪几段", new MaskPick() {
                    public void ok(boolean[] m) {
                        pickSave(Io.exportText(act, m));
                    }
                });
            }
        }), lp(0, dp(32), 1));
        b1.addView(btn("复制到剪贴板", new View.OnClickListener() {
            public void onClick(View v) {
                maskDialog("导出哪几段", new MaskPick() {
                    public void ok(boolean[] m) {
                        String t = Io.exportText(act, m);
                        Io.copy(act, t);
                        toast("已复制 " + t.length() + " 字符");
                    }
                });
            }
        }), lp(0, dp(32), 1));
        b1.addView(btn("存到本机", new View.OnClickListener() {
            public void onClick(View v) {
                maskDialog("导出哪几段", new MaskPick() {
                    public void ok(boolean[] m) {
                        String p = Io.saveLocal(act, Io.exportText(act, m));
                        toast(p.length() == 0 ? "保存失败" : ("存好了：" + p));
                    }
                });
            }
        }), lp(0, dp(32), 1));
        body.addView(b1);
        LinearLayout b2 = row();
        b2.addView(acc("从文件导入", new View.OnClickListener() {
            public void onClick(View v) {
                maskDialog("导入哪几段（合并，不覆盖）", new MaskPick() {
                    public void ok(boolean[] m) {
                        pendingMask = m;
                        pickOpen();
                    }
                });
            }
        }), lp(0, dp(32), 1));
        b2.addView(btn("从剪贴板导入", new View.OnClickListener() {
            public void onClick(View v) {
                maskDialog("导入哪几段（合并，不覆盖）", new MaskPick() {
                    public void ok(boolean[] m) {
                        String t = Io.paste(act);
                        if (t.length() == 0) {
                            toast("剪贴板是空的");
                            return;
                        }
                        int[] n = Io.importMerge(act, t, m);
                        Diy.load(act);
                        Macro.load(act);
                        Pre.load(act);
                        Flow.reload(act);
                        Struct.reload(act);
                        Glyph.reload(act);
                        toast("合并 " + n[0] + " 脚本 / " + n[1] + " 动作 / " + n[2] + " 钩子 / " + n[3] + " 步骤 / " + n[4] + " 预设");
                        render();
                    }
                });
            }
        }), lp(0, dp(32), 1));
        body.addView(b2);
        body.addView(tv("同名不覆盖：导入时自动改成「名字 (2)」，并存不冲突。绑定进程不在备份里，避免串机。", 10, SUB));

        if (offX == null) {
            offX = inp("dx", String.valueOf(Touch.offX), true);
            offY = inp("dy", String.valueOf(Touch.offY), true);
            jit = inp("抖动", String.valueOf(Touch.jitter), true);
            rp = inp("连点ms", String.valueOf(Touch.rapidMs), true);
            spd = inp("倍速", String.valueOf(Speed.scale), true);
        }
        body.addView(tv("点击偏移（点位校正）", 10, ACC));
        LinearLayout r1 = row();
        add(r1, offX, lp(0, dp(32), 1));
        add(r1, offY, lp(0, dp(32), 1));
        r1.addView(btn("应用", new View.OnClickListener() {
            public void onClick(View v) {
                Touch.offX = (int) num(offX);
                Touch.offY = (int) num(offY);
                Touch.jitter = (int) num(jit);
                Touch.rapidMs = (int) num(rp);
                Speed.set(num(spd));
                Touch.save();
                toast("偏移 " + Touch.offX + "," + Touch.offY + " · 抖动 " + Touch.jitter + " · 连点 " + Touch.rapidMs + "ms · 倍速 x" + Speed.scale);
            }
        }), lp(-2, dp(32), 0));
        body.addView(r1);

        LinearLayout r2 = row();
        add(r2, jit, lp(0, dp(32), 1));
        r2.addView(btn("抖动半径", new View.OnClickListener() {
            public void onClick(View v) {
                Touch.jitter = (int) num(jit);
                toast("抖动 ±" + Touch.jitter);
            }
        }), lp(0, dp(32), 1));
        body.addView(r2);

        LinearLayout r3 = row();
        add(r3, rp, lp(0, dp(32), 1));
        r3.addView(btn(Touch.rapidOn ? "连点：开" : "连点：关", new View.OnClickListener() {
            public void onClick(View v) {
                Touch.rapidMs = (int) num(rp);
                Touch.rapid(!Touch.rapidOn);
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(r3);

        body.addView(tv("速度：只对读 System.currentTimeMillis 的应用有效。Unity/UE 多走 nanoTime 或原生时钟，这里改不动。", 10, SUB));
        LinearLayout r4 = row();
        add(r4, spd, lp(0, dp(32), 1));
        r4.addView(acc("应用", new View.OnClickListener() {
            public void onClick(View v) {
                double f = num(spd);
                Speed.set(f);
                Rec.add("speed(" + f + ")");
                toast("速度 x" + Speed.scale);
                render();
            }
        }), lp(-2, dp(32), 0));
        r4.addView(btn("复位", new View.OnClickListener() {
            public void onClick(View v) {
                Speed.set(1.0);
                render();
            }
        }), lp(-2, dp(32), 0));
        body.addView(r4);

        body.addView(tv("屏幕 " + Touch.sw() + "x" + Touch.sh() + " px", 10, SUB));

        body.addView(tv("冻结列表", 10, ACC));
        if (Mem.frozenCount() == 0) {
            body.addView(tv("没有冻结项。内存页结果里点「冻」锁住。", 10, SUB));
        }
        for (int i = 0; i < Mem.frozenCount() && i < 10; i++) {
            long[] f = Mem.frozenAt(i);
            if (f == null) {
                continue;
            }
            final long p = f[0];
            LinearLayout line = row();
            line.addView(tv("0x" + Long.toHexString(f[0]) + " = " + Mem.fmt(Mem.peek(f[0], (int) f[1])), 10, TXT), lp(0, -2, 1));
            line.addView(btn("解", new View.OnClickListener() {
                public void onClick(View v) {
                    Mem.unfreeze(p);
                    render();
                }
            }), lp(-2, dp(28), 0));
            body.addView(line);
        }
        LinearLayout r5 = row();
        r5.addView(btn("全部解冻", new View.OnClickListener() {
            public void onClick(View v) {
                Mem.unfreezeAll();
                render();
            }
        }), lp(0, dp(30), 1));
        r5.addView(btn(rec ? "结束取点" : "开始取点", new View.OnClickListener() {
            public void onClick(View v) {
                if (rec) {
                    stopRec();
                } else {
                    startRec();
                }
                render();
            }
        }), lp(0, dp(30), 1));
        body.addView(r5);

        sec("兼容 / 启动诊断");
        body.addView(tv(Cfg.safe ? "安全模式：开（只挂面板和弹窗过滤，其余钩子都不挂，最不容易让应用闪退）"
                : "安全模式：关（全功能）。应用一进就闪退，先开这个看能不能进，能进就说明是某个钩子跟它冲突。", 9, Cfg.safe ? WARN : SUB));
        String selfPkg = "";
        try {
            selfPkg = shortPkg();
        } catch (Throwable ts) {
            selfPkg = "";
        }
        int cc = 0;
        String cl2 = "";
        if (selfPkg.length() > 0) {
            cc = Boot.crashCount(selfPkg);
            cl2 = Boot.lastLine(selfPkg);
        }
        if (cc > 0) {
            body.addView(tv("当前宿主的注入后崩溃记录 " + cc + " 次" + (cl2.length() > 0 ? "，最后一条：" + cl2 : "")
                    + "。连续崩就会自动进安全模式，也可以手动开。", 9, WARN));
        } else if (cl2.length() > 0) {
            body.addView(tv("最后一条启动记录：" + cl2, 10, SUB));
        }
        LinearLayout r6 = row();
        r6.addView(acc(Cfg.safe ? "关掉安全模式" : "开启安全模式", new View.OnClickListener() {
            public void onClick(View v) {
                Boot.safe(!Cfg.safe);
                toast(Cfg.safe ? "已开，重启目标应用生效" : "已关，重启目标应用生效");
                render();
            }
        }), lp(0, dp(30), 1));
        r6.addView(btn("看启动日志", new View.OnClickListener() {
            public void onClick(View v) {
                ArrayList<String> ls = Boot.tail(40);
                if (ls.isEmpty()) {
                    toast("还没有日志。杀进程重进一次目标应用再看");
                    return;
                }
                StringBuilder b = new StringBuilder();
                for (int i = 0; i < ls.size(); i++) {
                    b.append(ls.get(i)).append("\n");
                }
                ask("最近 40 条启动记录", "每一步有没有挂上都在这里。哪一行是 fail，就是它跟这个应用冲突。", b.toString(), new Done() {
                    public void ok(String str) {
                        Io.copy(act, str);
                        toast("已复制");
                    }
                });
            }
        }), lp(0, dp(30), 1));
        r6.addView(btn("清空日志", new View.OnClickListener() {
            public void onClick(View v) {
                Boot.clear();
                toast("已清空");
            }
        }), lp(0, dp(30), 1));
        body.addView(r6);
    }

    static EditText netD;
    static EditText netJ;
    static EditText netL;
    static EditText netR;
    static EditText netRule;
    static EditText netQ;
    static boolean netUp;
    static int netShow = 40;

    static String kb(long b) {
        if (b < 1024) {
            return b + "B";
        }
        if (b < 1024 * 1024) {
            return (b / 1024) + "KB";
        }
        return (b / 1048576) + "MB";
    }

    static void syncNet() {
        try {
            if (netD != null) { netD.setText(String.valueOf(Net.delay)); }
            if (netJ != null) { netJ.setText(String.valueOf(Net.jitter)); }
            if (netL != null) { netL.setText(String.valueOf((int) Net.loss)); }
            if (netR != null) { netR.setText(String.valueOf(Net.rateKb)); }
        } catch (Throwable t) {
        }
    }

    static String snapName() {
        int m = Net.snapMax;
        if (m >= 32768) { return "32K"; }
        if (m >= 16384) { return "16K"; }
        if (m >= 4096) { return "4K"; }
        return "1K";
    }

    static String curlOf(Net.Hit h) {
        if (h == null || h.text == null) {
            return "";
        }
        String t = h.text;
        int sp = t.indexOf(' ');
        int nl = t.indexOf('\n');
        if (sp <= 0 || nl < 0 || sp > 12) {
            return "";
        }
        String m0 = t.substring(0, sp).trim();
        if (!m0.equals("GET") && !m0.equals("POST") && !m0.equals("PUT") && !m0.equals("DELETE") && !m0.equals("PATCH") && !m0.equals("HEAD")) {
            return "";
        }
        String path = t.substring(sp + 1, nl).trim();
        if (path.indexOf("HTTP/") < 0) {
            return "";
        }
        path = path.substring(0, path.indexOf("HTTP/")).trim();
        int e = t.indexOf("\r\n\r\n");
        int cut = 4;
        if (e < 0) {
            e = t.indexOf("\n\n");
            cut = 2;
        }
        String head = e < 0 ? t.substring(nl) : t.substring(nl, e);
        String body = e < 0 ? "" : t.substring(e + cut);
        StringBuilder b = new StringBuilder("curl -X ");
        b.append(m0).append(" '");
        if (h.host != null && h.host.length() > 0) {
            b.append("https://").append(h.host).append(path);
        } else {
            b.append(path);
        }
        b.append("'");
        String[] ls = head.split("\n");
        for (int i = 0; i < ls.length && i < 40; i++) {
            String ln = ls[i].trim();
            if (ln.length() == 0) {
                continue;
            }
            String low = ln.toLowerCase();
            if (low.startsWith("host:") || low.startsWith("content-length:") || low.startsWith("connection:")) {
                continue;
            }
            b.append(" -H '").append(ln.replace("'", "")).append("'");
        }
        if (body.trim().length() > 0) {
            b.append(" --data-raw '").append(body.replace("'", "")).append("'");
        }
        return b.toString();
    }

    static void net() {
        body.addView(tv("拦的是 Java 层 Socket：OkHttp、HttpURLConnection、自己写的 TCP 都管用。弱网、抓包、改包、重放都在这一层。WebView 的请求走 Chromium native，这里拦不到。", 10, SUB));

        LinearLayout r0 = row();
        r0.addView(btn(Net.outOn ? "发包：通" : "发包：停", new View.OnClickListener() {
            public void onClick(View v) {
                Net.setOut(!Net.outOn);
                Net.save(act);
                Rec.add("netOut(" + (Net.outOn ? 1 : 0) + ")");
                render();
            }
        }), lp(0, dp(34), 1));
        r0.addView(btn(Net.inOn ? "收包：通" : "收包：停", new View.OnClickListener() {
            public void onClick(View v) {
                Net.setIn(!Net.inOn);
                Net.save(act);
                Rec.add("netIn(" + (Net.inOn ? 1 : 0) + ")");
                render();
            }
        }), lp(0, dp(34), 1));
        r0.addView(btn(Net.udpOn ? "UDP：抓" : "UDP：关", new View.OnClickListener() {
            public void onClick(View v) {
                Net.udpOn = !Net.udpOn;
                Net.save(act);
                toast(Net.udpOn ? "UDP（DatagramSocket）也拦了" : "只拦 TCP");
                render();
            }
        }), lp(0, dp(34), 1));
        body.addView(r0);
        body.addView(tv("已丢 " + kb(Net.dropped) + " · 连接 " + Net.conns + " · 上行 " + kb(Net.bytesOut) + " · 下行 " + kb(Net.bytesIn), 10, SUB));
        body.addView(tv("UDP 只覆盖 Java 层 DatagramSocket；纯 C++ 引擎（Unity/UE 自己发包）走的是 libc，Java 拦不到，这类只能设备外抓。", 10, SUB));

        sec("弱网");
        if (netD == null) {
            netD = inp("延时 ms", String.valueOf(Net.delay), true);
            netJ = inp("抖动 ms", String.valueOf(Net.jitter), true);
            netL = inp("丢包 %", String.valueOf((int) Net.loss), true);
            netR = inp("限速 KB/s", String.valueOf(Net.rateKb), true);
        }
        LinearLayout w1 = row();
        w1.addView(netD, lp(0, dp(40), 1));
        w1.addView(netJ, lp(0, dp(40), 1));
        body.addView(w1);
        LinearLayout w2 = row();
        w2.addView(netL, lp(0, dp(40), 1));
        w2.addView(netR, lp(0, dp(40), 1));
        body.addView(w2);
        LinearLayout w3 = row();
        w3.addView(acc("应用", new View.OnClickListener() {
            public void onClick(View v) {
                Net.delay = (int) num(netD);
                Net.jitter = (int) num(netJ);
                Net.loss = num(netL);
                Net.rateKb = (int) num(netR);
                Net.weak = true;
                Net.save(act);
                toast("弱网已开：" + Net.delay + "ms +" + Net.jitter + " 丢" + (int) Net.loss + "% 限" + Net.rateKb + "KB/s");
                render();
            }
        }), lp(0, dp(32), 1));
        w3.addView(btn("关", new View.OnClickListener() {
            public void onClick(View v) {
                Net.weak = false;
                Net.save(act);
                toast("弱网已关");
                render();
            }
        }), lp(0, dp(32), 1));
        w3.addView(btn("地铁", new View.OnClickListener() {
            public void onClick(View v) {
                Net.delay = 300;
                Net.jitter = 120;
                Net.loss = 3;
                Net.rateKb = 0;
                Net.weak = true;
                Net.save(act);
                syncNet();
                render();
            }
        }), lp(0, dp(32), 1));
        w3.addView(btn("2G", new View.OnClickListener() {
            public void onClick(View v) {
                Net.delay = 800;
                Net.jitter = 400;
                Net.loss = 8;
                Net.rateKb = 8;
                Net.weak = true;
                Net.save(act);
                syncNet();
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(w3);
        body.addView(tv(Net.weak ? "当前：延时 " + Net.delay + "ms · 抖动 " + Net.jitter + "ms · 丢包 " + (int) Net.loss + "% · 限速 " + (Net.rateKb == 0 ? "无" : Net.rateKb + "KB/s") + " · 重复 " + (int) Net.dup + "%" : "当前：关（上行丢包会真的丢字节，游戏可能直接掉线）", 10, Net.weak ? ACC : SUB));

        sec("抓包");
        LinearLayout c1 = row();
        c1.addView(btn(Net.capOn ? "记录：开" : "记录：关", new View.OnClickListener() {
            public void onClick(View v) {
                Net.capOn = !Net.capOn;
                Net.save(act);
                render();
            }
        }), lp(0, dp(32), 1));
        c1.addView(btn(Net.tlsOn ? "TLS 明文：开" : "TLS 明文：关", new View.OnClickListener() {
            public void onClick(View v) {
                Net.tlsOn = !Net.tlsOn;
                Net.save(act);
                toast(Net.tlsOn ? "开：Java 层 Cipher 的明文会记进来，抓大文件会掉帧" : "已关");
                render();
            }
        }), lp(0, dp(32), 1));
        c1.addView(btn("清空", new View.OnClickListener() {
            public void onClick(View v) {
                Net.clearLog();
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(c1);
        final String[] FN = {"不分帧", "2字节大端", "4字节大端", "2字节小端", "4字节小端", "按行(\\n)"};
        LinearLayout fr = row();
        fr.addView(btn("分帧：" + FN[Math.min(Net.frame, 5)], new View.OnClickListener() {
            public void onClick(View v) {
                Net.frame = (Net.frame + 1) % 6;
                Net.save(act);
                toast(Net.frame == 0 ? "不分帧：每条 write 单独改，改长可能被对方判错" : "按「" + FN[Net.frame] + "」拼完整包再改，长度字段自动修正");
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(fr);
        LinearLayout sp = row();
        sp.addView(btn("快照 " + snapName(), new View.OnClickListener() {
            public void onClick(View v) {
                int m = Net.snapMax;
                if (m < 2048) { m = 4096; }
                else if (m < 8192) { m = 16384; }
                else if (m < 32768) { m = 32768; }
                else { m = 1024; }
                Net.snapMax = m;
                Net.save(act);
                toast("每条最多记 " + snapName() + "，越大越占内存");
                render();
            }
        }), lp(0, dp(32), 1));
        sp.addView(btn(netUp ? "只看上行：开" : "只看上行：关", new View.OnClickListener() {
            public void onClick(View v) {
                netUp = !netUp;
                render();
            }
        }), lp(0, dp(32), 1));
        sp.addView(btn("条数 " + netShow, new View.OnClickListener() {
            public void onClick(View v) {
                if (netShow < 40) { netShow = 40; }
                else if (netShow < 120) { netShow = 120; }
                else { netShow = 12; }
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(sp);
        if (netQ == null) {
            netQ = inp("只看包含这些字的包（host 或内容）", "", false);
        }
        LinearLayout qr = row();
        qr.addView(netQ, lp(0, dp(38), 1));
        qr.addView(btn("筛", new View.OnClickListener() {
            public void onClick(View v) {
                render();
            }
        }), lp(dp(44), dp(38), 0));
        body.addView(qr);
        body.addView(tv("为什么要有分帧：TCP 是字节流，一次 write 可能只是半个包。选对长度前缀（协议头里那 2/4 字节表示整包长度）后，模块会攒够一整包再改，改完把长度字段按新长度重写，改长也不会把流搞断。不知道协议就先 4字节大端 试，抓到的包里前 4 字节大致等于包长就对了。", 10, SUB));
        body.addView(tv("包 " + Net.snapshot().size() + " 条 · DNS " + Net.DNS.size() + " 条 · 上限 300 条，超出丢最旧", 10, SUB));
        body.addView(tv("上手顺序：① 上面「记录」保持开 → ② 进游戏走动/战斗/领奖 → ③ 回这里看抓到的包 → ④ 点包看文本/HEX → ⑤ 上行包点「规则」生成草稿，改好新值后应用规则。", 10, ACC));
        LinearLayout bm = row();
        bm.addView(btn("标记数值", new View.OnClickListener() {
            public void onClick(View v) {
                ask("标记关键字", "在最近的包里找这个字对应的数字先记一次；游戏里变动后再点一次看差值", "", new Done() {
                    public void ok(String s) {
                        toast(Net.markBook(s));
                    }
                });
            }
        }), lp(0, dp(32), 1));
        bm.addView(btn("看标记", new View.OnClickListener() {
            public void onClick(View v) {
                String bs = Net.bookSnapshot();
                info(bs.length() == 0 ? "还没标记" : "已标记", bs.length() == 0 ? "先点「标记数值」" : bs);
            }
        }), lp(0, dp(32), 1));
        bm.addView(btn("清标记", new View.OnClickListener() {
            public void onClick(View v) {
                Net.clearBook();
                toast("已清空标记");
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(bm);
        LinearLayout c2 = row();
        c2.addView(btn("复制全部", new View.OnClickListener() {
            public void onClick(View v) {
                Io.copy(act, Net.dump());
                toast("已复制 " + Net.snapshot().size() + " 条");
            }
        }), lp(0, dp(32), 1));
        c2.addView(btn("导出到文件", new View.OnClickListener() {
            public void onClick(View v) {
                Io.saveLocal(act, Net.dump());
            }
        }), lp(0, dp(32), 1));
        body.addView(c2);

        ArrayList<Net.Hit> hits = Net.snapshot();
        int n = hits.size();
        String q = netQ == null ? "" : netQ.getText().toString().trim().toLowerCase();
        ArrayList<Integer> show = new ArrayList<Integer>();
        for (int i = n - 1; i >= 0 && show.size() < netShow; i--) {
            Net.Hit h0 = hits.get(i);
            if (netUp && !h0.dir.startsWith("↑")) {
                continue;
            }
            if (q.length() > 0) {
                String all = (h0.host + " " + h0.text).toLowerCase();
                if (all.indexOf(q) < 0) {
                    continue;
                }
            }
            show.add(Integer.valueOf(i));
        }
        for (int j = 0; j < show.size(); j++) {
            final int idx = show.get(j).intValue();
            Net.Hit h = hits.get(idx);
            LinearLayout lr = row();
            final String sum = "#" + idx + " " + h.dir + " " + (h.host.length() == 0 ? "-" : h.host + ":" + h.port) + " " + kb(h.len)
                    + "\n—— 文本 ——\n" + (h.text.length() == 0 ? "(无可读文本)" : h.text)
                    + "\n—— HEX ——\n" + h.hex + (h.extra.length() == 0 ? "" : "\n" + h.extra);
            String preview = h.text == null ? "" : h.text.replace('\n', ' ').replace('\r', ' ');
            if (preview.length() > 48) {
                preview = preview.substring(0, 48) + "…";
            }
            LinearLayout col = col();
            TextView t1 = tv("#" + idx + " " + h.dir + " " + (h.host.length() == 0 ? "-" : h.host + ":" + h.port) + " · " + kb(h.len), 10, h.dir.startsWith("↑") ? TXT : SUB);
            TextView t2 = tv(preview.length() == 0 ? "(无可读文本，点进去看 HEX)" : preview, 9, SUB);
            col.addView(t1);
            col.addView(t2);
            col.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    ask("包 #" + idx, "长按可复制；想改这条去下面规则区点「规则」", sum, new Done() {
                        public void ok(String s) {
                            Io.copy(act, s);
                            toast("已复制");
                        }
                    });
                }
            });
            lr.addView(col, lp(1, -2, 1));
            if (h.dir.startsWith("↑")) {
                lr.addView(btn("重放", new View.OnClickListener() {
                    public void onClick(View v) {
                        int r = Net.replay(idx);
                        toast(r > 0 ? "重发 " + r + "B" : "没有可用的连接或内容");
                    }
                }), lp(dp(48), dp(28), 0));
                lr.addView(btn("规则", new View.OnClickListener() {
                    public void onClick(View v) {
                        String frag = h.text.length() > 0 ? h.text.trim() : h.hex.replace(" ", "");
                        if (frag.length() > 12) {
                            frag = frag.substring(0, 12);
                        }
                        String kind = h.text.length() > 0 ? "text" : "hex";
                        netRule.setText("out " + kind + " " + frag + "=>改成你要的值\n");
                        toast("已填规则草稿，把右边新值改掉后点「应用规则」");
                    }
                }), lp(dp(44), dp(28), 0));
                String cu = curlOf(h);
                if (cu.length() > 0) {
                    lr.addView(btn("curl", new View.OnClickListener() {
                        public void onClick(View v) {
                            Io.copy(act, curlOf(h));
                            toast("curl 已复制，粘到电脑终端就能重发");
                        }
                    }), lp(dp(44), dp(28), 0));
                }
            }
            body.addView(lr);
        }
        if (n == 0) {
            body.addView(tv("还没有记录。开着「记录」进游戏走两步，联网请求就会出现在这里。", 10, SUB));
        } else if (show.isEmpty()) {
            body.addView(tv("有 " + n + " 条，但都被筛选条件挡掉了，清一下关键字或关掉「只看上行」。", 10, SUB));
        }

        sec("改包规则");
        body.addView(tv("写法：方向 类型 原内容=>新内容 @目标。方向 out/in；类型 text/hex/re。re 是正则，能抓组：out re gems\":(\\d+) =>gems\":\"$1\"（$1 是原来那组数字）。", 10, SUB));
        body.addView(tv("目标用来只改某个服务器：@*:443 只改 443 端口，@192.168.*.*:* 只改这个网段，不写就是所有连接都改。行首加 off 这条先不生效。", 10, SUB));
        netRule = inp("out text 金币=>钻石", Net.ruleText(), false);
        netRule.setSingleLine(false);
        netRule.setMinLines(3);
        body.addView(netRule);
        LinearLayout c3 = row();
        c3.addView(acc("应用规则", new View.OnClickListener() {
            public void onClick(View v) {
                int k = Net.applyRules(netRule.getText().toString());
                toast("规则 " + k + " 条");
                render();
            }
        }), lp(0, dp(32), 1));
        c3.addView(btn("清空", new View.OnClickListener() {
            public void onClick(View v) {
                Net.clearRules();
                netRule.setText("");
                toast("已清空");
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(c3);
        LinearLayout c4 = row();
        c4.addView(btn("示例：改数字", new View.OnClickListener() {
            public void onClick(View v) {
                netRule.setText("out text 100=>99999\n");
                toast("改完点应用规则");
            }
        }), lp(0, dp(30), 1));
        c4.addView(btn("示例：改文字", new View.OnClickListener() {
            public void onClick(View v) {
                netRule.setText("out text 胜利=>失败\n");
                toast("改完点应用规则");
            }
        }), lp(0, dp(30), 1));
        c4.addView(btn("示例：改字节", new View.OnClickListener() {
            public void onClick(View v) {
                netRule.setText("in hex 0A0B=>0A0C\n");
                toast("改完点应用规则");
            }
        }), lp(0, dp(30), 1));
        body.addView(c4);
        LinearLayout c5 = row();
        c5.addView(btn("试跑", new View.OnClickListener() {
            public void onClick(View v) {
                ask("试跑规则", "填一段 hex，按上行方向跑一遍，看规则改了没有", "01 00 00 00", new Done() {
                    public void ok(String str) {
                        info("上行试跑结果", Net.testRule(str, true, null, -1));
                    }
                });
            }
        }), lp(0, dp(30), 1));
        c5.addView(btn("预设", new View.OnClickListener() {
            public void onClick(View v) {
                final String[] ps = new String[]{"Unity 长度字段长度前缀修正", "Photon 握手改协议版本", "常见 443 端口只改文字", "保留示例"};
                ASKDLG = new AlertDialog.Builder(act).setTitle("选个预设填进输入框")
                        .setItems(ps, new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface di, int w) {
                                if (w == 0) {
                                    netRule.setText("# 帧头长度字段里的数值改小两档，配合「帧头」设置用\nout hex 00 00 00 24=>00 00 00 20 @*:443\n");
                                } else if (w == 1) {
                                    netRule.setText("# Photon 握手里的协议版本，只对 5055 和 9093 生效\nout hex 01 04=>01 05 @*:5055\nout hex 01 04=>01 05 @*:9093\n");
                                } else if (w == 2) {
                                    netRule.setText("out text 金币=>钻石 @*:443\nin text 失败=>胜利 @*:443\n");
                                } else {
                                    netRule.setText("out text 100=>99999\nin hex 0A0B=>0A0C\noff out text 胜利=>失败\n");
                                }
                                toast("已填进输入框，改完点应用规则");
                            }
                        }).create();
                ASKDLG.show();
            }
        }), lp(0, dp(30), 1));
        c5.addView(btn("存文件", new View.OnClickListener() {
            public void onClick(View v) {
                Cfg.save("net_rule.txt", Net.ruleText());
                toast("已存到 " + Cfg.DIR + "/net_rule.txt");
            }
        }), lp(0, dp(30), 1));
        c5.addView(btn("命中清零", new View.OnClickListener() {
            public void onClick(View v) {
                Net.resetHits();
                toast("已清零");
                render();
            }
        }), lp(0, dp(30), 1));
        body.addView(c5);

        body.addView(tv(Net.ruleHelp(), 10, SUB));
        String rl = Net.ruleListText();
        if (rl.length() > 0) {
            body.addView(tv("当前规则（打勾看命中次数，命中的才真的在生产流量里生效）", 10, SUB));
            TextView rlv = tv(rl, 10, TXT);
            rlv.setTextIsSelectable(true);
            rlv.setBackground(box(0xFF0A1218, 8, LINE));
            rlv.setPadding(dp(8), dp(6), dp(8), dp(6));
            body.addView(rlv);
            for (int i = 0; i < Net.ruleCount(); i++) {
                final int fi = i;
                LinearLayout lr = row();
                lr.addView(btn("换" + i + "(" + Net.ruleHit(i) + ")", new View.OnClickListener() {
                    public void onClick(View v) {
                        Net.toggleRule(fi);
                        render();
                    }
                }), lp(0, dp(26), 1));
                lr.addView(btn("删" + i, new View.OnClickListener() {
                    public void onClick(View v) {
                        Net.delRule(fi);
                        render();
                    }
                }), lp(0, dp(26), 1));
                body.addView(lr);
            }
        }

        WebBox.section(body, act);

        sec("网页请求");
        body.addView(tv("WebView 里自己发的 fetch / XHR 能在页面内记下来（同源才记得到，跨域 iframe 不行）。采集的是 URL、状态、大小和文本片段。", 10, SUB));
        LinearLayout wb = row();
        wb.addView(acc("注入记录", new View.OnClickListener() {
            public void onClick(View v) {
                WebCap.injectAny();
            }
        }), lp(0, dp(30), 1));
        wb.addView(btn("拉取", new View.OnClickListener() {
            public void onClick(View v) {
                WebCap.pullAny();
            }
        }), lp(0, dp(30), 1));
        wb.addView(btn("清空", new View.OnClickListener() {
            public void onClick(View v) {
                WebCap.clear();
                render();
            }
        }), lp(0, dp(30), 1));
        body.addView(wb);

        LinearLayout wf = row();
        if (webIn == null) {
            webIn = inp("筛选：域名/关键字（留空看全部）", "", false);
        }
        add(wf, webIn, lp(0, dp(30), 1));
        wf.addView(btn("筛选", new View.OnClickListener() {
            public void onClick(View v) {
                render();
            }
        }), lp(-2, dp(30), 0));
        wf.addView(btn("导出", new View.OnClickListener() {
            public void onClick(View v) {
                StringBuilder b = new StringBuilder();
                ArrayList<String[]> ws = WebCap.snapshot();
                for (int i = 0; i < ws.size(); i++) {
                    String[] h = ws.get(i);
                    b.append(h[0]).append(' ').append(h[1]).append(' ').append(h[3]).append(" · ").append(h[4]).append(" 字节\n").append(h[2]).append("\n\n").append(h[5]).append("\n\n");
                }
                pickSave(b.toString());
            }
        }), lp(-2, dp(30), 0));
        body.addView(wf);

        ArrayList<String[]> web = WebCap.snapshot();
        String kw = webIn.getText().toString().trim().toLowerCase();
        if (kw.length() > 0) {
            ArrayList<String[]> f = new ArrayList<String[]>();
            for (int i = 0; i < web.size(); i++) {
                String[] h = web.get(i);
                if ((h[2] + " " + h[1] + " " + h[0]).toLowerCase().contains(kw)) {
                    f.add(h);
                }
            }
            web = f;
        }
        body.addView(tv("网页记录 " + web.size() + " 条" + (kw.length() > 0 ? "（已筛选）" : ""), 10, SUB));
        for (int i = web.size() - 1; i >= 0 && i >= web.size() - 12; i--) {
            final String[] h = web.get(i);
            String u = h[2];
            if (u.length() > 46) {
                u = u.substring(0, 46) + "…";
            }
            TextView t = tv(h[0] + " " + h[1] + " " + h[3] + " " + kb(Long.parseLong(h[4].length() == 0 ? "0" : h[4])) + "\n" + u, 10, TXT);
            t.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    String content = h[1] + " " + h[2] + "\n状态 " + h[3] + "  大小 " + h[4] + "\n\n" + h[5];
                    final String[] opt = {"复制", "在原页面重发一次", "复制 URL"};
                    new AlertDialog.Builder(act).setTitle(h[1] + " " + h[3]).setItems(opt, new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface di, int k) {
                            if (k == 0) {
                                ask("网页请求", "内容是截断的片段", content, new Done() {
                                    public void ok(String s2) {
                                        Io.copy(act, s2);
                                        toast("已复制");
                                    }
                                });
                            } else if (k == 2) {
                                Io.copy(act, h[2]);
                                toast("URL 已复制");
                            } else {
                                WebView wv = webView();
                                if (wv == null) {
                                    toast("找不到网页");
                                    return;
                                }
                                WebCap.replay(wv, h[1], h[2]);
                                toast("已发出去，稍后点「拉取」看结果");
                            }
                        }
                    }).show();
                }
            });
            body.addView(t);
        }

        if (!Net.DNS.isEmpty()) {
            sec("DNS");
            int dn = Net.DNS.size();
            for (int i = dn - 1; i >= Math.max(0, dn - 8); i--) {
                body.addView(tv(Net.DNS.get(i), 10, SUB));
            }
        }

        body.addView(tv("原生引擎（基岩版 RakNet、Unity/UE 的 C++ 网络层、多数枪战手游的 UDP）不经过 Java Socket，这里拦不到；TLS 抓到的明文只在 Java 层 Cipher，native TLS（BoringSSL）看不到。联机对战的位置/伤害判定在服务端，本地发包和内存都改不了结果。", 10, WARN));
    }

    static void treePage() {
        body.addView(tv("像文件管理器那样翻：目录能进、内存区能翻，翻到就地改", 10, ACC));
        LinearLayout nav = row();
        nav.addView(acc(Tree.mode == Tree.FS ? "文件" : "内存", new View.OnClickListener() {
            public void onClick(View v) {
                Tree.mode = Tree.mode == Tree.FS ? Tree.MEM : Tree.FS;
                render();
            }
        }), lp(0, dp(30), 1));
        nav.addView(btn("上级", new View.OnClickListener() {
            public void onClick(View v) {
                Tree.up();
                render();
            }
        }), lp(0, dp(30), 1));
        nav.addView(btn("根", new View.OnClickListener() {
            public void onClick(View v) {
                Tree.home(act);
                render();
            }
        }), lp(0, dp(30), 1));
        nav.addView(btn("刷新", new View.OnClickListener() {
            public void onClick(View v) {
                render();
            }
        }), lp(0, dp(30), 1));
        body.addView(nav);

        final EditText jump = inp(Tree.mode == Tree.FS ? "路径，如 /sdcard/Android/data" : "地址 0x…（跳到哪一段看 hex）", Tree.mode == Tree.FS ? Tree.dir : "", false);
        LinearLayout jr = row();
        add(jr, jump, lp(0, dp(30), 1));
        jr.addView(acc("跳到", new View.OnClickListener() {
            public void onClick(View v) {
                String s2 = jump.getText().toString().trim();
                if (s2.length() == 0) {
                    toast("先写路径");
                    return;
                }
                if (Tree.mode == Tree.FS) {
                    Tree.dir = s2;
                } else {
                    Tree.jump(s2);
                }
                render();
            }
        }), lp(-2, dp(30), 0));
        body.addView(jr);

        if (Tree.mode == Tree.FS) {
            body.addView(tv(Tree.dir.length() == 0 ? "/sdcard" : Tree.dir, 10, SUB));
            if (Tree.dir.length() == 0) {
                Tree.home(act);
            }
            LinearLayout rt = row();
            rt.addView(btn("应用数据", new View.OnClickListener() {
                public void onClick(View v) {
                    Tree.mode = Tree.FS;
                    Tree.dir = Tree.appData(act);
                    render();
                }
            }), lp(0, dp(26), 1));
            rt.addView(btn("私有目录", new View.OnClickListener() {
                public void onClick(View v) {
                    Tree.mode = Tree.FS;
                    Tree.dir = act.getFilesDir().getAbsolutePath();
                    render();
                }
            }), lp(0, dp(26), 1));
            rt.addView(btn("资源库", new View.OnClickListener() {
                public void onClick(View v) {
                    Tree.mode = Tree.FS;
                    Tree.dir = new java.io.File(act.getFilesDir(), "tyxy/res").getAbsolutePath();
                    render();
                }
            }), lp(0, dp(26), 1));
            rt.addView(btn("/sdcard", new View.OnClickListener() {
                public void onClick(View v) {
                    Tree.mode = Tree.FS;
                    Tree.dir = "/sdcard";
                    render();
                }
            }), lp(0, dp(26), 1));
            body.addView(rt);
        } else {
            body.addView(tv("进程的内存映射，按大小排；只读段写不进去是系统的硬限制", 10, SUB));
        }

        ArrayList<Tree.Row> rows = Tree.list(act);
        if (rows.isEmpty()) {
            body.addView(tv("这里是空的，或者没有读取权限。换个目录试试。", 10, WARN));
        }
        for (int i = 0; i < rows.size() && i < 200; i++) {
            final Tree.Row r = rows.get(i);
            LinearLayout lr = row();
            String tag = r.type == 1 ? "[目录] " : (r.type == 2 ? (r.canWrite ? "[可写] " : "[只读] ") : "[文件] ");
            TextView t = tv(tag + r.name + "\n" + r.detail, 10, r.type == 1 ? ACC : TXT);
            t.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (r.type == 1) {
                        Tree.dir = r.path;
                        render();
                    } else if (r.type == 2) {
                        memDialog(r);
                    } else {
                        fileDialog(r);
                    }
                }
            });
            lr.addView(t, lp(0, -2, 1));
            body.addView(lr);
        }
        if (rows.size() > 200) {
            body.addView(tv("只显示前 200 项，进子目录再看", 10, SUB));
        }
        body.addView(tv("长按文件行没有菜单，点开就有改名/删除/还原备份/文本编辑/十六进制。内存区点开可以直接改字节。", 10, SUB));
    }

    static void fileDialog(final Tree.Row r) {
        final java.io.File f = new java.io.File(r.path);
        LinearLayout l = col();
        l.setPadding(dp(14), dp(6), dp(14), 0);
        String head = r.path + "\n" + Tree.size(r.size) + (r.canWrite ? " · 可写" : " · 只读");
        l.addView(tv(head, 10, SUB));
        if (f.isFile()) {
            String body0 = Tree.isText(f) ? Tree.read(f, 1500) : Tree.hexFile(f, 0, 256);
            TextView p = tv(body0.length() == 0 ? "（空文件或读不出来）" : body0, 10, SUB);
            p.setTypeface(android.graphics.Typeface.MONOSPACE);
            p.setTextIsSelectable(true);
            l.addView(p);
        }
        ScrollView sv = new ScrollView(act);
        sv.addView(l);
        final AlertDialog dlg = new AlertDialog.Builder(act)
                .setTitle(f.getName())
                .setView(sv)
                .setNegativeButton("关闭", null)
                .create();
        dlg.setOnShowListener(new DialogInterface.OnShowListener() {
            public void onShow(DialogInterface di) {
                LinearLayout bar = row();
                if (f.isFile() && Tree.isText(f)) {
                    bar.addView(acc("文本编辑", new View.OnClickListener() {
                        public void onClick(View v) {
                            dlg.dismiss();
                            editFile(f);
                        }
                    }), lp(0, dp(28), 1));
                }
                bar.addView(btn("改名", new View.OnClickListener() {
                    public void onClick(View v) {
                        ask("改名", "只改这一层的名字", f.getName(), new Done() {
                            public void ok(String s) {
                                toast(Tree.rename(f, s.trim()) ? "已改名" : "改不了");
                                dlg.dismiss();
                                render();
                            }
                        });
                    }
                }), lp(0, dp(28), 1));
                bar.addView(btn("删除", new View.OnClickListener() {
                    public void onClick(View v) {
                        toast(Tree.del(f) ? "已删" : "删不掉（权限）");
                        dlg.dismiss();
                        render();
                    }
                }), lp(0, dp(28), 1));
                if (new java.io.File(r.path + ".tyxybak").exists()) {
                    bar.addView(btn("还原备份", new View.OnClickListener() {
                        public void onClick(View v) {
                            toast(Tree.restore(f) ? "已还原" : "还原失败");
                            dlg.dismiss();
                            render();
                        }
                    }), lp(0, dp(28), 1));
                }
                bar.addView(btn("复制路径", new View.OnClickListener() {
                    public void onClick(View v) {
                        Io.copy(act, r.path);
                        toast("已复制");
                    }
                }), lp(0, dp(28), 1));
                ((AlertDialog) di).setView(sv);
                l.addView(bar);
            }
        });
        dlg.show();
    }

    static void editFile(final java.io.File f) {
        if (f.length() > 200000) {
            toast("文件太大（" + Tree.size(f.length()) + "），文本编辑会截断，去用十六进制");
            return;
        }
        final EditText e = new EditText(act);
        e.setTextSize(11);
        e.setText(Tree.read(f, 200000));
        e.setSingleLine(false);
        e.setGravity(Gravity.TOP | Gravity.LEFT);
        ScrollView sv = new ScrollView(act);
        sv.addView(e, new LinearLayout.LayoutParams(-1, dp(320)));
        new AlertDialog.Builder(act)
                .setTitle("编辑 " + f.getName())
                .setView(sv)
                .setPositiveButton("保存", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface di, int w) {
                        toast(Tree.save(f, e.getText().toString()) ? "已保存，原文件备份为 .tyxybak" : "写不进去（只读目录）");
                        render();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    static void memDialog(final Tree.Row r) {
        final long st = r.addr;
        LinearLayout l = col();
        l.setPadding(dp(14), dp(6), dp(14), 0);
        l.addView(tv("0x" + Long.toHexString(st) + "  " + Tree.size(r.size) + (r.canWrite ? "  可写" : "  只读"), 10, SUB));
        TextView p = tv(Mem.hexDump(st, 12), 10, SUB);
        p.setTypeface(android.graphics.Typeface.MONOSPACE);
        p.setTextIsSelectable(true);
        l.addView(p);
        ScrollView sv = new ScrollView(act);
        sv.addView(l);
        final AlertDialog dlg = new AlertDialog.Builder(act)
                .setTitle(r.name)
                .setView(sv)
                .setNegativeButton("关闭", null)
                .create();
        dlg.setOnShowListener(new DialogInterface.OnShowListener() {
            public void onShow(DialogInterface di) {
                LinearLayout bar = row();
                bar.addView(acc("改字节", new View.OnClickListener() {
                    public void onClick(View v) {
                        ask("改字节", "偏移(十六进制), 字节。例 10 00 01 FF", "0 00", new Done() {
                            public void ok(String s) {
                                try {
                                    String[] q = s.trim().split("\\s+");
                                    long off = Long.parseLong(q[0].replace("0x", ""), 16);
                                    byte[] b = new byte[q.length - 1];
                                    for (int i = 1; i < q.length; i++) {
                                        b[i - 1] = (byte) Integer.parseInt(q[i].replace("0x", ""), 16);
                                    }
                                    toast(Mem.writeBytes(st + off, b) ? "已写 " + b.length + "B" : "写不进去（只读段）");
                                    dlg.dismiss();
                                    memDialog(r);
                                } catch (Throwable t) {
                                    toast("格式不对");
                                }
                            }
                        });
                    }
                }), lp(0, dp(28), 1));
                bar.addView(btn("复制地址", new View.OnClickListener() {
                    public void onClick(View v) {
                        Io.copy(act, Long.toHexString(st));
                        toast("已复制");
                    }
                }), lp(0, dp(28), 1));
                bar.addView(btn("去数据页", new View.OnClickListener() {
                    public void onClick(View v) {
                        if (brAddr == null) {
                            brAddr = inp("地址", "", false);
                        }
                        brAddr.setText(Long.toHexString(st));
                        tab = T_BROWSE;
                        hexGo();
                        dlg.dismiss();
                        render();
                    }
                }), lp(0, dp(28), 1));
                l.addView(bar);
            }
        });
        dlg.show();
    }

    static WebView webView() {
        ArrayList<WebView> ws = Dom.views(act);
        if (ws.isEmpty()) {
            toast("这个界面没有系统 WebView（X5/Crosswalk 内核请用首页「网页数据台」）");
            return null;
        }
        if (domWv == null || !ws.contains(domWv)) {
            domWv = ws.get(0);
        }
        return domWv;
    }

    static void dismissAll() {
        try {
            if (ASKDLG != null && ASKDLG.isShowing()) {
                ASKDLG.dismiss();
            }
            ASKDLG = null;
        } catch (Throwable t) {
        }
        try {
            if (TRGDLG != null && TRGDLG.isShowing()) {
                TRGDLG.dismiss();
            }
            TRGDLG = null;
        } catch (Throwable t) {
        }
        try {
            if (PACKDLG != null && PACKDLG.isShowing()) {
                PACKDLG.dismiss();
            }
            PACKDLG = null;
        } catch (Throwable t) {
        }
        try {
            if (PACKBLD != null && PACKBLD.isShowing()) {
                PACKBLD.dismiss();
            }
            PACKBLD = null;
        } catch (Throwable t) {
        }
        try {
            if (Guide.CUR != null && Guide.CUR.isShowing()) {
                Guide.CUR.dismiss();
            }
            Guide.CUR = null;
            Guide.SHOWING = false;
        } catch (Throwable t) {
        }
    }

    public static void release() {
        Activity a0 = act;
        dismissAll();
        try {
            if (wrap != null && wrap.getParent() != null) {
                ((ViewGroup) wrap.getParent()).removeView(wrap);
            }
        } catch (Throwable t) {
        }
        wrap = null;
        sheet = null;
        body = null;
        ball = null;
        tabBar = null;
        tabBar2 = null;
        head = null;
        foot = null;
        try {
            Win.releaseAll();
        } catch (Throwable t) {
        }
        act = null;
        dec = null;
        open = false;
        tickOn = false;
        scriptTickOn = false;
        try {
            Edit.stop();
        } catch (Throwable t) {
        }
        try {
            Touch.release();
        } catch (Throwable t) {
        }
        try {
            Trig.stop();
        } catch (Throwable t) {
        }
        try {
            Txt.clean();
        } catch (Throwable t) {
        }
        try {
            if (code != null && a0 != null) {
                String src = code.getText().toString();
                if (src.trim().length() > 0 && !src.equals(Cfg.scriptText)) {
                    Cfg.scriptText = src;
                    Cfg.save("main.txt", src);
                }
            }
        } catch (Throwable t) {
        }
        try {
            scroll = null; recView = null; homeLog = null; scriptLog = null; termLog = null; termIn = null; termSv = null;
            memV = null; memB = null; code = null; offX = null; offY = null; jit = null; rp = null; spd = null;
            colorIn = null; tolIn = null; stepIn = null; hkLog = null; hkText = null; memP = null; memC = null; brAddr = null;
            hexView = null; sball = null; findIn = null; bookQIn = null; clsIn = null; webIn = null; instIn = null; ocrIn = null;
            glName = null; glX = null; glY = null; glW = null; glH = null; flowIn = null; netRuleIn = null; syncIn = null;
            trgName = null; trgCond = null; trgCode = null; netD = null; netJ = null; ovHost = null;
        } catch (Throwable t) {
        }

    }

    static int bytesOf(String s) {
        try {
            return s.getBytes("UTF-8").length;
        } catch (Throwable t) {
            return s.length();
        }
    }

    static void nearbyDlg(final long p) {
        toast("在地址附近找数值…");
        Work.run(new Runnable() {
            public void run() {
                final java.util.ArrayList<long[]> ls = new java.util.ArrayList<long[]>();
                ls.addAll(Mem.nearby(p, 256, Mem.INT));
                ls.addAll(Mem.nearby(p, 256, Mem.FLOAT));
                java.util.Collections.sort(ls, new java.util.Comparator<long[]>() {
                    public int compare(long[] a, long[] b) {
                        long da = Math.abs(a[0] - p);
                        long db = Math.abs(b[0] - p);
                        return da < db ? -1 : (da > db ? 1 : 0);
                    }
                });
                H.post(new Runnable() {
                    public void run() {
                        showNear(p, ls);
                    }
                });
            }
        }, "tyxy-near");
    }

    static void showNear(final long p, final java.util.ArrayList<long[]> ls) {
        if (ls.isEmpty()) {
            toast("这个地址周边 256 字节里没有非零数值。换个地址或先搜个数字");
            return;
        }
        final int cap = Math.min(ls.size(), 60);
        String[] nm = new String[cap];
        for (int i = 0; i < cap; i++) {
            long a = ls.get(i)[0];
            double v = Double.longBitsToDouble(ls.get(i)[1]);
            long off = a - p;
            boolean isF = (v != (long) v);
            nm[i] = (off >= 0 ? "+" : "") + off + "   " + (isF ? String.valueOf(v) : String.valueOf((long) v)) + (isF ? "  [浮点]" : "  [整型]");
        }
        new AlertDialog.Builder(act).setTitle("附近数值（点一个改它）").setItems(nm, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (w < 0 || w >= cap) {
                    return;
                }
                final long a = ls.get(w)[0];
                double v = Double.longBitsToDouble(ls.get(w)[1]);
                final int t2 = (v != (long) v) ? Mem.FLOAT : Mem.INT;
                Pick.num(act, "0x" + Long.toHexString(a) + " 附近", Mem.peek(a, t2), new Pick.Done() {
                    public void ok(String s) {
                        double x = toD(s);
                        Mem.write(a, t2, x);
                        Rec.add("set(0x" + Long.toHexString(a) + ", " + x + ")");
                        toast("已写 0x" + Long.toHexString(a) + " = " + Mem.fmt(x));
                        render();
                    }
                });
            }
        }).show();
    }

    static String fsPath = "";

    static String fsRoot() {
        try {
            String p = "/sdcard/Android/data/" + shortPkg();
            if (new File(p).isDirectory()) {
                return p;
            }
        } catch (Throwable t) {
        }
        try {
            if (new File("/sdcard/Android/data").isDirectory()) {
                return "/sdcard/Android/data";
            }
        } catch (Throwable t2) {
        }
        return "/sdcard";
    }

    static void huntVip() {
        final String[] w = {"isVip", "isVIP", "vipLevel", "vipLevel", "memberLevel", "isMember",
                "premium", "isPremium", "svip", "会员", "永久会员", "VIP"};
        hunt(w, "会员");
    }

    static void huntExpire() {
        final String[] w = {"expireTime", "expireAt", "expiryTime", "expiryDate", "endTime", "endDate",
                "deadline", "validUntil", "vipEndTime", "memberExpire", "到期", "有效期"};
        hunt(w, "到期");
    }

    static void hunt(final String[] words, final String tag) {
        toast("正在全内存找" + tag + "字段，可能要十几秒…");
        Work.run(new Runnable() {
            public void run() {
                int a = Mem.strSearchMulti(words, false);
                int b = Mem.strSearchMulti(words, true);
                final int n = Math.max(a, b);
                Work.ui(new Runnable() {
                    public void run() {
                        tab = T_MEM;
                        toast("命中 " + n + " 处 · 每行点「附近」看旁边的数值");
                        render();
                    }
                });
            }
        }, "tyxy-vip");
    }

    static String timeHelp(String s) {
        try {
            String t = s.trim();
            long v;
            if (t.matches("\\d{9,13}")) {
                v = Long.parseLong(t);
                if (t.length() <= 10) {
                    v = v * 1000;
                }
                java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US);
                return "秒 " + (v / 1000) + "\n毫秒 " + v + "\n日期 " + f.format(new java.util.Date(v));
            }
            java.text.SimpleDateFormat f2;
            if (t.length() <= 10) {
                f2 = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
            } else {
                f2 = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US);
            }
            long ms = f2.parse(t).getTime();
            return "秒 " + (ms / 1000) + "\n毫秒 " + ms + "\nyyyyMMdd " + new java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(new java.util.Date(ms));
        } catch (Throwable e) {
            return "看不懂这个格式，用 2027-01-01 或 1800000000";
        }
    }

    static void writeTime(String s) {
        if (Mem.addr.isEmpty()) {
            toast("先在【内存】页搜到结果并选中一个");
            return;
        }
        long v = 0;
        boolean forever = s.trim().equals("永久");
        if (!forever) {
            try {
                String t = s.trim();
                java.text.SimpleDateFormat f;
                if (t.length() <= 10) {
                    f = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
                } else {
                    f = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US);
                }
                v = f.parse(t).getTime() / 1000;
            } catch (Throwable e) {
                toast("日期格式不对");
                return;
            }
        }
        final long sec = forever ? 4102444800L : v;
        final long ms = forever ? 4102444800000L : v * 1000;
        String[] it = {"秒 " + sec, "毫秒 " + ms, "yyyyMMdd " + (forever ? "99991231" : new java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(new java.util.Date(ms)))};
        new AlertDialog.Builder(act).setTitle("用哪种写法写到第一个结果").setItems(it, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                long p = Mem.addrAt(0);
                int tp = Mem.typeAt(0);
                if (w == 0) {
                    Mem.write(p, Mem.LONG, sec);
                    Mem.write(p, Mem.INT, sec);
                    toast("已写秒值 " + sec + "（INT 和 LONG 都写了）");
                } else if (w == 1) {
                    Mem.write(p, Mem.LONG, ms);
                    toast("已写毫秒值 " + ms);
                } else {
                    String y = forever ? "99991231" : new java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(new java.util.Date(ms));
                    Mem.write(p, Mem.INT, toD(y));
                    toast("已写 yyyyMMdd " + y);
                }
                render();
            }
        }).show();
    }

    static void fsPage() {
        if (fsPath.length() == 0) {
            fsPath = fsRoot();
        }
        final File d = new File(fsPath);
        body.addView(tv(fsPath, 10, ACC));
        LinearLayout r0 = row();
        r0.addView(btn("上级", new View.OnClickListener() {
            public void onClick(View v) {
                File p = new File(fsPath).getParentFile();
                if (p != null) {
                    fsPath = p.getAbsolutePath();
                    render();
                }
            }
        }), lp(0, dp(30), 1));
        r0.addView(btn("本应用数据", new View.OnClickListener() {
            public void onClick(View v) {
                fsPath = fsRoot();
                render();
            }
        }), lp(0, dp(30), 1));
        r0.addView(btn("Download", new View.OnClickListener() {
            public void onClick(View v) {
                fsPath = "/sdcard/Download";
                render();
            }
        }), lp(0, dp(30), 1));
        body.addView(r0);

        if (fsJump == null) {
            fsJump = inp("跳到路径", "", false);
        }
        LinearLayout r1 = row();
        add(r1, fsJump, lp(0, dp(32), 1));
        r1.addView(acc("跳", new View.OnClickListener() {
            public void onClick(View v) {
                String p = fsJump.getText().toString().trim();
                if (p.length() == 0) {
                    return;
                }
                File f = new File(p);
                if (f.isDirectory()) {
                    fsPath = f.getAbsolutePath();
                    render();
                } else if (f.isFile()) {
                    fsPath = f.getParent();
                    render();
                } else {
                    toast("这个路径不存在");
                }
            }
        }), lp(-2, dp(32), 0));
        body.addView(r1);

        if (!d.isDirectory()) {
            body.addView(tv("读不到这个目录。多半是没给存储权限，或者应用数据在私有目录里（需要 root 才能看）。", 10, WARN));
            return;
        }
        File[] fs = d.listFiles();
        if (fs == null) {
            body.addView(tv("列不出来（权限不够）", 10, WARN));
            return;
        }
        java.util.Arrays.sort(fs, new java.util.Comparator<File>() {
            public int compare(File a, File b) {
                if (a.isDirectory() != b.isDirectory()) {
                    return a.isDirectory() ? -1 : 1;
                }
                return a.getName().compareToIgnoreCase(b.getName());
            }
        });
        int nd = 0;
        int nf = 0;
        for (int i = 0; i < fs.length; i++) {
            if (fs[i].isDirectory()) {
                nd++;
            } else {
                nf++;
            }
        }
        body.addView(tv(nd + " 个文件夹 · " + nf + " 个文件", 10, SUB));
        int shown = 0;
        for (int i = 0; i < fs.length && shown < 400; i++) {
            final File f = fs[i];
            shown++;
            LinearLayout line = row();
            LinearLayout c = col();
            String nm = f.getName();
            c.addView(tv((f.isDirectory() ? "📁 " : "") + nm, 12, f.isDirectory() ? ACC : TXT));
            c.addView(tv(f.isDirectory() ? "文件夹" : sizeOf(f.length()) + " · " + timeOf(f.lastModified()), 10, SUB));
            line.addView(c, lp(0, -2, 1));
            if (f.isDirectory()) {
                line.addView(btn("进", new View.OnClickListener() {
                    public void onClick(View v) {
                        fsPath = f.getAbsolutePath();
                        render();
                    }
                }), lp(-2, dp(30), 0));
            } else {
                line.addView(btn("开", new View.OnClickListener() {
                    public void onClick(View v) {
                        openFile(f);
                    }
                }), lp(-2, dp(30), 0));
            }
            body.addView(line);
        }
        if (fs.length > 400) {
            body.addView(tv("只列了前 400 项，用上面的跳转直接进子目录", 10, SUB));
        }
        body.addView(tv("点文件「开」能看内容：文本直接改，二进制按十六进制看。改前会自动留 .tyxybak 备份。", 10, SUB));
    }

    static EditText fsJump;

    static String sizeOf(long n) {
        if (n < 1024) {
            return n + " B";
        }
        if (n < 1024 * 1024) {
            return (n / 1024) + " KB";
        }
        if (n < 1024L * 1024 * 1024) {
            return (n / 1024 / 1024) + " MB";
        }
        return (n / 1024 / 1024 / 1024) + " GB";
    }

    static String timeOf(long v) {
        try {
            return new java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.US).format(new java.util.Date(v));
        } catch (Throwable t) {
            return "?";
        }
    }

    static void openFile(final File f) {
        final long sz = f.length();
        if (sz > 2 * 1024 * 1024) {
            String[] it = {"十六进制看前 64KB", "取消"};
            new AlertDialog.Builder(act).setTitle(f.getName() + " · " + sizeOf(sz)).setItems(it, new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface d, int w) {
                    if (w == 0) {
                        showHex(f, 65536);
                    }
                }
            }).show();
            return;
        }
        String t = Cfg.read(f);
        boolean bin = isBin(t);
        String[] it = bin ? new String[]{"十六进制看", "取消"} : new String[]{"编辑文本", "十六进制看", "取消"};
        new AlertDialog.Builder(act).setTitle(f.getName() + " · " + sizeOf(sz)).setItems(it, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (bin) {
                    if (w == 0) {
                        showHex(f, 65536);
                    }
                    return;
                }
                if (w == 0) {
                    editTextFile(f);
                } else if (w == 1) {
                    showHex(f, 65536);
                }
            }
        }).show();
    }

    static boolean isBin(String t) {
        if (t == null || t.length() == 0) {
            return false;
        }
        int bad = 0;
        int n = Math.min(t.length(), 4000);
        for (int i = 0; i < n; i++) {
            char c = t.charAt(i);
            if (c == 0 || (c < 9 && c != 0) || (c > 13 && c < 32)) {
                bad++;
            }
        }
        return bad > n / 20;
    }

    static void showHex(final File f, int max) {
        java.io.FileInputStream in = null;
        try {
            in = new java.io.FileInputStream(f);
            byte[] b = new byte[max];
            int n = 0;
            int r;
            while (n < max && (r = in.read(b, n, max - n)) > 0) {
                n += r;
            }
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < n; i += 16) {
                sb.append(String.format("%08X  ", i));
                StringBuilder asc = new StringBuilder();
                for (int j = 0; j < 16; j++) {
                    if (i + j < n) {
                        int v = b[i + j] & 0xFF;
                        sb.append(String.format("%02X ", v));
                        asc.append(v >= 32 && v < 127 ? (char) v : '.');
                    } else {
                        sb.append("   ");
                    }
                }
                sb.append(' ').append(asc).append('\n');
            }
            ask(f.getName(), "十六进制 · 前 " + n + " 字节", sb.toString(), new Done() {
                public void ok(String x) {
                    Io.copy(act, x);
                    toast("已复制");
                }
            });
        } catch (Throwable t) {
            toast("读不出来 " + t.getMessage());
        } finally {
            try {
                if (in != null) {
                    in.close();
                }
            } catch (Throwable e) {
            }
        }
    }

    static void editTextFile(final File f) {
        String t = Cfg.read(f);
        ask(f.getName(), "直接改，保存会先备份成 .tyxybak", t, new Done() {
            public void ok(String x) {
                try {
                    File bak = new File(f.getAbsolutePath() + ".tyxybak");
                    if (!bak.exists()) {
                        Io.atomicWrite(bak, Io.readBytes(f));
                    }
                    Io.atomicWrite(f, x.getBytes("UTF-8"));
                    toast("已保存");
                } catch (Throwable t2) {
                    toast("写不进去：" + t2.getMessage());
                }
                render();
            }
        });
    }

    static void purify() {
        authSection();
        body.addView(tv(Purify.stat() + " · " + shortPkg(), 10, Purify.on ? ACC : WARN));
        LinearLayout po = row();
        po.addView(acc(Purify.out ? "拦所有外跳：开" : "拦所有外跳：关", new View.OnClickListener() {
            public void onClick(View v) {
                Purify.out = !Purify.out;
                Purify.save();
                toast(Purify.out ? "开：除了本应用、设置、系统安装器和分享，跳到别的应用一律挡掉" : "关：只按规则挡");
                render();
            }
        }), lp(0, dp(30), 2));
        po.addView(btn("挡了多少：" + Purify.hits, new View.OnClickListener() {
            public void onClick(View v) {
                toast("本次启动已挡 " + Purify.hits + " 次");
            }
        }), lp(0, dp(30), 1));
        body.addView(po);
        LinearLayout r1 = row();
        r1.addView(btn(Purify.on ? "净化：开" : "净化：关", new View.OnClickListener() {
            public void onClick(View v) {
                Purify.setOn(!Purify.on);
                toast(Purify.on ? "已开：命中规则时自动隐藏/拦截" : "已关");
                render();
            }
        }), lp(0, dp(32), 1));
        r1.addView(btn("扫一遍", new View.OnClickListener() {
            public void onClick(View v) {
                final Activity a = act;
                Work.run(new Runnable() {
                    public void run() {
                        final int n = a == null ? 0 : Purify.sweep(a);
                        Panel.toastUi(n > 0 ? ("这次藏了 " + n + " 个") : "没命中，先加规则");
                        Work.ui(new Runnable() {
                            public void run() {
                                render();
                            }
                        });
                    }
                }, "tyxy-pur");
            }
        }), lp(0, dp(32), 1));
        body.addView(r1);

        body.addView(btn("记住这个弹窗 / 广告（点一下选特征）", new View.OnClickListener() {
            public void onClick(View v) {
                final Activity a = act;
                Work.run(new Runnable() {
                    public void run() {
                        final java.util.ArrayList<String[]> ls = Purify.suspects(a);
                        Work.ui(new Runnable() {
                            public void run() {
                                pickSuspect(ls);
                            }
                        });
                    }
                }, "tyxy-pur2");
            }
        }));
        body.addView(tv("选中的文字会变成一条「隐藏」规则，存盘后下次进这个应用自动生效。弹窗是图片或控件名的，用下面的「按类名」。", 10, SUB));

        LinearLayout rp = row();
        rp.addView(btn("导出规则包", new View.OnClickListener() {
            public void onClick(View v) {
                String s0 = Purify.pack(shortPkg());
                if (s0.trim().length() < 20) {
                    toast("还没有规则，先加几条");
                    return;
                }
                String p1 = writeNamed("rules", "txt", s0);
                Io.copy(act, s0);
                toast(p1.length() > 0 ? ("已存 " + p1 + "，也复制了") : "已复制规则包");
            }
        }), lp(0, dp(32), 1));
        rp.addView(btn("导入规则包", new View.OnClickListener() {
            public void onClick(View v) {
                final EditText e = inp("把规则包粘进来（# 开头的行会跳过）", "", false);
                new AlertDialog.Builder(act).setTitle("导入规则包").setView(e)
                        .setPositiveButton("导入", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int w) {
                                int n = Purify.unpack(e.getText().toString());
                                toast(n == 0 ? "没有新规则（重复或格式不认）" : ("已加入 " + n + " 条通用规则"));
                                render();
                            }
                        }).setNegativeButton("取消", null).show();
            }
        }), lp(0, dp(32), 1));
        body.addView(rp);
        body.addView(tv("规则包把包名换成通配，换个应用也能用：本机调试好的广告/弹窗/校验规则，可以直接搬到别的应用。", 10, SUB));

        LinearLayout r2 = row();
        r2.addView(btn("按类名", new View.OnClickListener() {
            public void onClick(View v) {
                ask("隐藏哪个控件", "填类名的一部分，例如 AdDialog 或 PopupWindow", "", new Done() {
                    public void ok(String s) {
                        Purify.add(Purify.HIDE, s, "");
                        toast("已加，点「扫一遍」立即生效");
                        render();
                    }
                });
            }
        }), lp(0, dp(30), 1));
        r2.addView(btn("按文字", new View.OnClickListener() {
            public void onClick(View v) {
                ask("隐藏哪段文字", "填屏幕上那段字的一部分，例如 立即领取", "", new Done() {
                    public void ok(String s) {
                        Purify.add(Purify.HIDE, s, "");
                        toast("已加");
                        render();
                    }
                });
            }
        }), lp(0, dp(30), 1));
        body.addView(r2);

        LinearLayout r3 = row();
        r3.addView(btn("拦跳转", new View.OnClickListener() {
            public void onClick(View v) {
                ask("拦哪种跳转", "填链接片段或目标包名，例如 http://ads 或 com.android.browser", "", new Done() {
                    public void ok(String s) {
                        Purify.add(Purify.BLOCK, s, "");
                        toast("已加：命中就不启动");
                        render();
                    }
                });
            }
        }), lp(0, dp(30), 1));
        r3.addView(btn("拦请求", new View.OnClickListener() {
            public void onClick(View v) {
                ask("拦哪个地址", "填域名或路径片段，例如 ad. 或 /track。命中直接断掉这次请求", "", new Done() {
                    public void ok(String s) {
                        Purify.add(Purify.REQ, s, "");
                        toast("已加");
                        render();
                    }
                });
            }
        }), lp(0, dp(30), 1));
        body.addView(r3);

        body.addView(btn("加一批常用广告域名（全局）", new View.OnClickListener() {
            public void onClick(View v) {
                int n = Purify.preset();
                toast(n > 0 ? ("加了 " + n + " 条") : "都已经有了");
                render();
            }
        }));
        body.addView(tv("规则按包名分开存。当前包 " + shortPkg() + "；想对全部应用生效，在规则行点「全局」再改归属。", 10, SUB));

        body.addView(tv("规则 " + Purify.count(), 10, ACC));
        String[] ls = Purify.lines();
        if (ls.length == 0) {
            body.addView(tv("还没有规则。上面任意一种方式加一条，存盘就是永久的。", 10, SUB));
        }
        for (int i = 0; i < ls.length && i < 120; i++) {
            final int k = i;
            String[] c = ls[i].split("\t");
            String head = (c.length > 0 ? c[0] : "") + " · " + Purify.name(c.length > 1 ? Integer.parseInt(c[1]) : 0);
            String val = c.length > 2 ? c[2] : "";
            LinearLayout line = row();
            LinearLayout l2 = col();
            l2.addView(tv(val, 12, TXT));
            l2.addView(tv(head, 10, SUB));
            line.addView(l2, lp(0, -2, 1));
            line.addView(btn("全局", new View.OnClickListener() {
                public void onClick(View v) {
                    String[] cc = Purify.lines()[k].split("\t");
                    Purify.del(k);
                    Purify.addFor("*", Integer.parseInt(cc[1]), cc[2], cc.length > 3 ? cc[3] : "");
                    toast("已改成全局");
                    render();
                }
            }), lp(-2, dp(28), 0));
            line.addView(btn("删", new View.OnClickListener() {
                public void onClick(View v) {
                    Purify.del(k);
                    toast("已删");
                    render();
                }
            }), lp(-2, dp(28), 0));
            body.addView(line);
        }
        body.addView(tv("做不到的部分：服务器说了算的会员、已经下载到本地的广告图片、系统级悬浮窗（不是应用自己画的）都拦不住。前者要靠改请求/改响应，后者只能靠屏蔽来源域名。", 10, SUB));
    }

    static void pickApkEntry(final java.util.ArrayList<String> ls) {
        if (ls == null || ls.isEmpty()) {
            toast("安装包里没找到，可能资源是加密的或在 data 目录");
            return;
        }
        final int cap = Math.min(ls.size(), 300);
        String[] nm = new String[cap];
        for (int i = 0; i < cap; i++) {
            String t = ls.get(i);
            nm[i] = t.length() > 64 ? t.substring(0, 64) + "…" : t;
        }
        new AlertDialog.Builder(act).setTitle("点一条填进路径").setItems(nm, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (w < 0 || w >= cap) {
                    return;
                }
                if (resTarget == null) {
                    return;
                }
                resTarget.setText(ls.get(w));
                toast("已填，点「挂上」永久生效");
                render();
            }
        }).show();
    }


    static void authSection() {
        sec("卡密 / 授权（六种方案，都留着，哪个先用哪个）");
        Auth.load(null);
        body.addView(tv(Auth.stat() + " · 网络改写 " + (Auth.jsonOn ? "开" : "关") + " · 只动它读到的值，不改安装包。"
                + "六种方案互相不冲突，一个不灵就换下一个，全开也行。", 9, Auth.on || Auth.jsonOn ? ACC : SUB));

        LinearLayout z = row();
        z.addView(acc("一键全开（喂饭）", new View.OnClickListener() {
            public void onClick(View v) {
                toast("正在跑全部方案，十几秒…");
                Work.run(new Runnable() {
                    public void run() {
                        int a = Auth.applyAll(act);
                        int b = 0;
                        ArrayList<String[]> dbs = Auth.dbScan(act);
                        ArrayList<String> dn = new ArrayList<String>();
                        for (int i = 0; i < dbs.size(); i++) {
                            if (!dn.contains(dbs.get(i)[0])) {
                                dn.add(dbs.get(i)[0]);
                            }
                        }
                        for (int i = 0; i < dn.size(); i++) {
                            b += Auth.dbPatch(act, dn.get(i));
                        }
                        int f = 0;
                        ArrayList<String[]> fls = Auth.fileScan(act);
                        for (int i = 0; i < fls.size(); i++) {
                            f += Auth.filePatch(act, fls.get(i)[0]);
                        }
                        Auth.jsonOn = true;
                        Auth.on = true;
                        Auth.save();
                        Purify.load(shortPkg());
                        Purify.keyblock = true;
                        Purify.save();
                        final int fa = a;
                        final int fb = b;
                        final int ff = f;
                        Work.ui(new Runnable() {
                            public void run() {
                                toast("偏好 " + fa + " · 库 " + fb + " · 文件 " + ff + "，重启应用看");
                                render();
                            }
                        });
                    }
                }, "tyxy-all");
            }
        }), lp(0, dp(32), 2));
        z.addView(btn(Auth.on ? "本地直通：开" : "本地直通：关", new View.OnClickListener() {
            public void onClick(View v) {
                Auth.on = !Auth.on;
                Auth.save();
                toast(Auth.on ? "开：偏好读到的值都按已激活返回" : "关");
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(z);

        sec("① 本地偏好（最常见）");
        LinearLayout a1 = row();
        a1.addView(acc("扫描校验键", new View.OnClickListener() {
            public void onClick(View v) {
                toast("正在读它的 shared_prefs…");
                Work.run(new Runnable() {
                    public void run() {
                        final ArrayList<String[]> ls = Auth.scan(act);
                        Work.ui(new Runnable() {
                            public void run() {
                                if (ls.isEmpty()) {
                                    toast("没扫到，换 ②③④");
                                    return;
                                }
                                final int cap = Math.min(ls.size(), 60);
                                String[] nm = new String[cap];
                                for (int i = 0; i < cap; i++) {
                                    nm[i] = ls.get(i)[1] + " = " + ls.get(i)[3] + "  (" + ls.get(i)[2] + ")";
                                }
                                new AlertDialog.Builder(act).setTitle("点一条改成已激活").setItems(nm, new DialogInterface.OnClickListener() {
                                    public void onClick(DialogInterface d, int w) {
                                        if (w < 0 || w >= cap) {
                                            return;
                                        }
                                        Auth.addRule(ls.get(w)[1]);
                                        Auth.patchXml(act, ls.get(w)[0], ls.get(w)[1]);
                                        Auth.on = true;
                                        Auth.save();
                                        toast("已直通 " + ls.get(w)[1] + "，重启看效果");
                                        render();
                                    }
                                }).show();
                            }
                        });
                    }
                }, "tyxy-auth");
            }
        }), lp(0, dp(30), 1));
        a1.addView(btn("全改", new View.OnClickListener() {
            public void onClick(View v) {
                Work.run(new Runnable() {
                    public void run() {
                        final int n = Auth.applyAll(act);
                        Work.ui(new Runnable() {
                            public void run() {
                                toast("偏好在 " + n + " 个键上写了值");
                                render();
                            }
                        });
                    }
                }, "tyxy-auth2");
            }
        }), lp(0, dp(30), 1));
        body.addView(a1);

        sec("② 数据库（SQLite 里的会员字段）");
        LinearLayout a2 = row();
        a2.addView(acc("扫描库里的字段", new View.OnClickListener() {
            public void onClick(View v) {
                toast("正在翻 databases…");
                Work.run(new Runnable() {
                    public void run() {
                        final ArrayList<String[]> ls = Auth.dbScan(act);
                        Work.ui(new Runnable() {
                            public void run() {
                                if (ls.isEmpty()) {
                                    toast("库里没有像会员的列，换 ③④");
                                    return;
                                }
                                final int cap = Math.min(ls.size(), 50);
                                String[] nm = new String[cap];
                                for (int i = 0; i < cap; i++) {
                                    nm[i] = ls.get(i)[0] + " · " + ls.get(i)[1] + "." + ls.get(i)[2] + "  (" + ls.get(i)[3] + ")";
                                }
                                new AlertDialog.Builder(act).setTitle("点一下改整列").setItems(nm, new DialogInterface.OnClickListener() {
                                    public void onClick(DialogInterface d, int w) {
                                        if (w < 0 || w >= cap) {
                                            return;
                                        }
                                        final String db = ls.get(w)[0];
                                        Work.run(new Runnable() {
                                            public void run() {
                                                final int n = Auth.dbPatch(act, db);
                                                Work.ui(new Runnable() {
                                                    public void run() {
                                                        toast("改了 " + n + " 列，原库已备份 .tyxybak");
                                                        render();
                                                    }
                                                });
                                            }
                                        }, "tyxy-db");
                                    }
                                }).show();
                            }
                        });
                    }
                }, "tyxy-dbs");
            }
        }), lp(0, dp(30), 1));
        a2.addView(btn("整库改", new View.OnClickListener() {
            public void onClick(View v) {
                Work.run(new Runnable() {
                    public void run() {
                        ArrayList<String[]> ls = Auth.dbScan(act);
                        ArrayList<String> dn = new ArrayList<String>();
                        for (int i = 0; i < ls.size(); i++) {
                            if (!dn.contains(ls.get(i)[0])) {
                                dn.add(ls.get(i)[0]);
                            }
                        }
                        int n = 0;
                        for (int i = 0; i < dn.size(); i++) {
                            n += Auth.dbPatch(act, dn.get(i));
                        }
                        final int fn = n;
                        Work.ui(new Runnable() {
                            public void run() {
                                toast("共 " + fn + " 列，原库有备份");
                                render();
                            }
                        });
                    }
                }, "tyxy-db2");
            }
        }), lp(0, dp(30), 1));
        body.addView(a2);

        sec("③ 配置文件（files 下的 json/xml/cfg）");
        LinearLayout a3 = row();
        a3.addView(acc("扫含关键词的文件", new View.OnClickListener() {
            public void onClick(View v) {
                Work.run(new Runnable() {
                    public void run() {
                        final ArrayList<String[]> ls = Auth.fileScan(act);
                        Work.ui(new Runnable() {
                            public void run() {
                                if (ls.isEmpty()) {
                                    toast("没有像配置的文件，换 ②④");
                                    return;
                                }
                                final int cap = Math.min(ls.size(), 40);
                                String[] nm = new String[cap];
                                for (int i = 0; i < cap; i++) {
                                    String p = ls.get(i)[0];
                                    nm[i] = p.substring(p.lastIndexOf('/') + 1) + "   (" + ls.get(i)[1] + ")";
                                }
                                new AlertDialog.Builder(act).setTitle("点一个改成已激活").setItems(nm, new DialogInterface.OnClickListener() {
                                    public void onClick(DialogInterface d, int w) {
                                        if (w < 0 || w >= cap) {
                                            return;
                                        }
                                        int n = Auth.filePatch(act, ls.get(w)[0]);
                                        toast(n > 0 ? "已改，原文件存了 .tyxybak" : "这个文件的值本来就不是 0/false");
                                    }
                                }).show();
                            }
                        });
                    }
                }, "tyxy-fs");
            }
        }), lp(0, dp(30), 1));
        a3.addView(btn("全改", new View.OnClickListener() {
            public void onClick(View v) {
                Work.run(new Runnable() {
                    public void run() {
                        ArrayList<String[]> ls = Auth.fileScan(act);
                        int n = 0;
                        for (int i = 0; i < ls.size(); i++) {
                            n += Auth.filePatch(act, ls.get(i)[0]);
                        }
                        final int fn = n;
                        Work.ui(new Runnable() {
                            public void run() {
                                toast("改了 " + fn + " 个文件");
                                render();
                            }
                        });
                    }
                }, "tyxy-fs2");
            }
        }), lp(0, dp(30), 1));
        body.addView(a3);

        sec("④ 网络返回改写（服务器说你没买 → 改成买了）");
        LinearLayout a4 = row();
        a4.addView(acc(Auth.jsonOn ? "JSON 改写：开" : "JSON 改写：关", new View.OnClickListener() {
            public void onClick(View v) {
                Auth.jsonOn = !Auth.jsonOn;
                Auth.save();
                toast(Auth.jsonOn ? "开：接口回的 \"vip\":false / \"level\":0 会变成 true / 9。走 OkHttp 的才拦得到" : "关");
                render();
            }
        }), lp(0, dp(30), 2));
        a4.addView(btn("改了几次：" + Auth.jsonHits, new View.OnClickListener() {
            public void onClick(View v) {
                toast("已改 " + Auth.jsonHits + " 次响应");
            }
        }), lp(0, dp(30), 1));
        body.addView(a4);

        sec("⑤ 弹窗与卡密框");
        LinearLayout a5 = row();
        a5.addView(acc(Purify.keyblock ? "挡卡密弹窗：开" : "挡卡密弹窗：关", new View.OnClickListener() {
            public void onClick(View v) {
                Purify.keyblock = !Purify.keyblock;
                Purify.save();
                toast(Purify.keyblock ? "开：出现卡密/激活码/未激活就整个关掉" : "关");
                render();
            }
        }), lp(0, dp(30), 1));
        a5.addView(btn(Auth.key.length() > 0 ? "卡密已存（点改）" : "存卡密（自动填）", new View.OnClickListener() {
            public void onClick(View v) {
                ask("卡密", "存一次，弹卡密框自动填并点确认。清空=不自动填。", Auth.key, new Done() {
                    public void ok(String s) {
                        Auth.key = s.trim();
                        Auth.save();
                        toast(Auth.key.length() > 0 ? "已存" : "已清空");
                        render();
                    }
                });
            }
        }), lp(0, dp(30), 1));
        a5.addView(btn("处理 " + Purify.keyHits + " 次", new View.OnClickListener() {
            public void onClick(View v) {
                toast("卡密框共处理 " + Purify.keyHits + " 次");
            }
        }), lp(0, dp(30), 1));
        body.addView(a5);

        sec("⑥ 内存里按值找（前五个都不灵时用这个）");
        LinearLayout a6 = row();
        a6.addView(acc("找会员字段", new View.OnClickListener() {
            public void onClick(View v) {
                huntVip();
            }
        }), lp(0, dp(30), 1));
        a6.addView(btn("找到期字段", new View.OnClickListener() {
            public void onClick(View v) {
                huntExpire();
            }
        }), lp(0, dp(30), 1));
        body.addView(a6);
        body.addView(tv("顺序建议：① 先扫偏好（最快、最常见）→ ② 库 → ③ 文件 → ④ 网络 → ⑤ 弹窗 → ⑥ 内存。一个没效果不代表别的没效果，也可以「一键全开」一次都上。", 10, SUB));
    }

    static void pickSuspect(final java.util.ArrayList<String[]> ls) {
        if (ls == null || ls.isEmpty()) {
            toast("没扫到可选文字，可能这页没有弹窗");
            return;
        }
        final int cap = Math.min(ls.size(), 40);
        String[] nm = new String[cap];
        for (int i = 0; i < cap; i++) {
            nm[i] = ls.get(i)[0] + "   (" + ls.get(i)[1] + ")";
        }
        new AlertDialog.Builder(act).setTitle("点一条变成隐藏规则").setItems(nm, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (w < 0 || w >= cap) {
                    return;
                }
                Purify.add(Purify.HIDE, ls.get(w)[0], "");
                toast("已加：出现这段文字就隐藏");
                render();
            }
        }).show();
    }

    static void strGo(final boolean wide) {
        final String t = memP.getText().toString();
        if (t.length() == 0) {
            toast("先写要搜的文字");
            return;
        }
        Work.run(new Runnable() {
            public void run() {
                final int n = Mem.strSearch(t, wide);
                H.post(new Runnable() {
                    public void run() {
                        toast("字符串命中 " + n);
                        render();
                    }
                });
            }
        });
        Rec.add((wide ? "searchStr16(\"" : "searchStr(\"") + t + "\")");
        tick();
    }

    static void groupGo() {
        try {
            String[] p = memV.getText().toString().split(";");
            double[] vs = new double[p.length];
            for (int i = 0; i < p.length; i++) {
                vs[i] = Double.parseDouble(p[i].trim());
            }
            final double[] fv = vs;
            final int gap = (int) num(memB);
            Work.run(new Runnable() {
                public void run() {
                    final int n = Mem.groupSearch(Mem.type, fv, gap);
                    H.post(new Runnable() {
                        public void run() {
                            toast("组搜索剩 " + n);
                            render();
                        }
                    });
                }
            });
            tick();
        } catch (Throwable t) {
            toast("格式不对，用 100;50;20");
        }
    }

    static void vecGo() {
        try {
            String[] p = memP.getText().toString().split(",");
            final double x0 = Double.parseDouble(p[0].trim());
            final double x1 = Double.parseDouble(p[1].trim());
            final double y0 = Double.parseDouble(p[2].trim());
            final double y1 = Double.parseDouble(p[3].trim());
            final double z0 = Double.parseDouble(p[4].trim());
            final double z1 = Double.parseDouble(p[5].trim());
            Work.run(new Runnable() {
                public void run() {
                    final int n = Mem.vecSearch(x0, x1, y0, y1, z0, z1);
                    H.post(new Runnable() {
                        public void run() {
                            toast("坐标候选 " + n);
                            render();
                        }
                    });
                }
            });
            tick();
        } catch (Throwable t) {
            toast("格式不对，用 x1,x2,y1,y2,z1,z2");
        }
    }

    static String pending;
    static boolean[] pendingMask;
    static String domInfo = "";
    static String domList = "";
    static WebView domWv;
    static String built = "";
    static EditText resTarget;
    static EditText resPick;
    static EditText swDir, swGlob, swRes, swTex;
    static EditText resImg;
    static EditText bRegion;
    static EditText bYear;
    static EditText bMonth;
    static EditText bDay;
    static EditText bTail;
    static EditText bNick;

    static void domReport() {
        try {
            render();
        } catch (Throwable t) {
        }
    }

    interface MaskPick {
        void ok(boolean[] m);
    }

    static void maskDialog(String title, final MaskPick cb) {
        final boolean[] m = Io.all();
        new AlertDialog.Builder(act).setTitle(title)
                .setMultiChoiceItems(Io.SEG, m, new DialogInterface.OnMultiChoiceClickListener() {
                    public void onClick(DialogInterface d, int w, boolean c) {
                        m[w] = c;
                    }
                })
                .setPositiveButton("确定", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        cb.ok(m);
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    public static void onResult(int req, int res, android.content.Intent data) {
        if (req == 7100) {
            if (res == android.app.Activity.RESULT_OK && data != null) {
                Cap.onResult(act, res, data);
            }
            return;
        }
        if (res != android.app.Activity.RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        android.net.Uri u = data.getData();
        if (req == 7001) {
            boolean ok = Io.saveUri(act, u, pending == null ? "" : pending);
            toast(ok ? "已写入文件" : "写入失败，换「复制到剪贴板」");
        } else if (req == 7003) {
            Work.run(new Runnable() {
                public void run() {
                    final String n = Res.importUri(u);
                    Work.ui(new Runnable() {
                        public void run() {
                            toast(n.length() == 0 ? "导入失败" : ("已导入 " + n));
                            render();
                        }
                    });
                }
            });
        } else if (req == 7005) {
            try {
                Work.run(new Runnable() {
                    public void run() {
                        try {
                            java.io.InputStream in = act.getContentResolver().openInputStream(u);
                            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                            byte[] bb = new byte[16384];
                            int kk;
                            while ((kk = in.read(bb)) > 0) {
                                bo.write(bb, 0, kk);
                            }
                            in.close();
                            packIcon = bo.toByteArray();
                            Work.ui(new Runnable() {
                                public void run() {
                                    toast(packIcon == null ? "读不到图" : ("图标已载入 " + (packIcon.length / 1024) + "KB"));
                                }
                            });
                        } catch (Throwable t) {
                            toast("读图失败");
                        }
                    }
                });
            } catch (Throwable t) {
                toast("读图失败");
            }
        } else if (req == 7004) {
            final android.net.Uri zu = u;
            Work.run(new Runnable() {
                public void run() {
                    final String n = Pack.importUri(act, zu);
                    Work.ui(new Runnable() {
                        public void run() {
                            if (n.length() == 0) {
                                toast("导入失败，看是不是缺 manifest.json");
                                return;
                            }
                            int bar = n.indexOf('|');
                            String num = bar > 0 ? n.substring(0, bar) : "1";
                            final String ids = bar > 0 ? n.substring(bar + 1) : n;
                            toast("已导入 " + num + " 个脚本集：" + ids);
                            render();
                            Work.ui(new Runnable() {
                                public void run() {
                                    String r = Pack.initText(ids);
                                    if (r.length() > 0) {
                                        log("安装脚本：" + r);
                                        toast(r);
                                    }
                                }
                            }, 600);
                        }
                    });
                }
            });
        } else if (req == 7002) {
            String t = Io.readUri(act, u);
            if (t.length() == 0) {
                toast("文件是空的或读不出来");
                return;
            }
            int[] n = Io.importMerge(act, t, pendingMask);
            Diy.load(act);
            Macro.load(act);
            Pre.load(act);
            toast("合并 " + n[0] + " 脚本 / " + n[1] + " 动作 / " + n[2] + " 钩子 / " + n[3] + " 步骤 / " + n[4] + " 预设");
            render();
        }
    }

    static void pickSave(String text) {
        pending = text;
        try {
            android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_CREATE_DOCUMENT);
            i.addCategory(android.content.Intent.CATEGORY_OPENABLE);
            i.setType("text/plain");
            i.putExtra(android.content.Intent.EXTRA_TITLE, Io.name());
            act.startActivityForResult(i, 7001);
        } catch (Throwable t) {
            toast("打不开文件选择器");
        }
    }

    static void pickOpen() {
        try {
            android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(android.content.Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            act.startActivityForResult(i, 7002);
        } catch (Throwable t) {
            toast("打不开文件选择器");
        }
    }

    static volatile boolean snapBusy;

    static void snapGo(final int mode) {
        if (Mem.snapCount() <= 0) {
            toast("先点「① 建快照」");
            return;
        }
        if (snapBusy) {
            toast("还在筛，别连点");
            return;
        }
        snapBusy = true;
        toast("后台筛选中，稍等");
        Work.run(new Runnable() {
            public void run() {
                final int n = Mem.snapFilter(mode);
                Work.ui(new Runnable() {
                    public void run() {
                        snapBusy = false;
                        toast("剩 " + n + " 条");
                        tab = T_MEM;
                        render();
                    }
                });
            }
        });
    }

    static void data() {
        if (Mem.note != null && Mem.note.length() > 0) {
            body.addView(tv(Mem.note, 10, ACC));
        }
        body.addView(tv("不知道要搜什么，就从这里开始", 10, ACC));
        body.addView(tv("① 建快照  ② 回游戏里动一下（花点金币、掉点血）③ 回来点「变了」。反复几轮，剩下的就是那个数。全部是动态读写的活内存，不落任何静态值。", 10, SUB));
        LinearLayout u1 = row();
        u1.addView(acc("① 建快照", new View.OnClickListener() {
            public void onClick(View v) {
                toast("后台扫描中，稍等");
                Work.run(new Runnable() {
                    public void run() {
                        final int n = Mem.snap();
                        Work.ui(new Runnable() {
                            public void run() {
                                toast("记录了 " + n + " 个整数");
                                render();
                            }
                        });
                    }
                });
            }
        }), lp(0, dp(32), 1));
        u1.addView(btn("② 变了", new View.OnClickListener() {
            public void onClick(View v) {
                snapGo(0);
            }
        }), lp(0, dp(32), 1));
        u1.addView(btn("没变", new View.OnClickListener() {
            public void onClick(View v) {
                snapGo(1);
            }
        }), lp(0, dp(32), 1));
        body.addView(u1);
        LinearLayout u2 = row();
        u2.addView(btn("变大", new View.OnClickListener() {
            public void onClick(View v) {
                snapGo(2);
            }
        }), lp(0, dp(32), 1));
        u2.addView(btn("变小", new View.OnClickListener() {
            public void onClick(View v) {
                snapGo(3);
            }
        }), lp(0, dp(32), 1));
        u2.addView(btn("清快照", new View.OnClickListener() {
            public void onClick(View v) {
                Mem.snapClear();
                toast("已清");
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(u2);
        body.addView(tv("候选 " + Mem.snapCount() + " 个 · 结果表 " + Mem.addr.size() + " 条（超 12 万截断，多筛几轮更准）", 10, SUB));

        body.addView(tv("这块内存到底是什么", 10, ACC));
        LinearLayout n1 = row();
        n1.addView(acc("看首个结果附近", new View.OnClickListener() {
            public void onClick(View v) {
                if (Mem.addr.isEmpty()) {
                    toast("先去搜一个，或从上面筛出候选");
                    return;
                }
                long a = Mem.addrAt(0);
                nearBox = tv("区域 " + Mem.regionOf(a) + "\n" + Mem.near(a, 6), 10, SUB);
                nearBox.setTextIsSelectable(true);
                render();
            }
        }), lp(0, dp(32), 1));
        n1.addView(btn("看屏幕上是什么颜色", new View.OnClickListener() {
            public void onClick(View v) {
                tab = T_AUTO;
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(n1);
        if (nearBox != null) {
            body.addView(nearBox);
        }
        body.addView(tv("同一串字节按整数、浮点读出来完全不同，这就是为什么你要先确定类型。", 10, WARN));
        if (brAddr == null) {
            brAddr = inp("十六进制地址，如 7f3c0012a000", "", false);
        }
        LinearLayout r = row();
        add(r, brAddr, lp(0, dp(34), 1));
        r.addView(acc("查看", new View.OnClickListener() {
            public void onClick(View v) {
                hexGo();
            }
        }), lp(-2, dp(34), 0));
        r.addView(btn("取首个结果", new View.OnClickListener() {
            public void onClick(View v) {
                if (Mem.addr.isEmpty()) {
                    toast("还没有结果");
                    return;
                }
                brAddr.setText(Long.toHexString(Mem.addrAt(0)));
                hexGo();
            }
        }), lp(-2, dp(34), 0));
        body.addView(r);

        LinearLayout r2 = row();
        r2.addView(btn("改字节", new View.OnClickListener() {
            public void onClick(View v) {
                ask("改字节", "地址,空格,十六进制字节。例 7f3c0012a000 00 01 FF", "", new Done() {
                    public void ok(String s) {
                        try {
                            String[] p = s.trim().split("\\s+");
                            long a = Long.parseLong(p[0].replace("0x", ""), 16);
                            byte[] b = new byte[p.length - 1];
                            for (int i = 1; i < p.length; i++) {
                                b[i - 1] = (byte) Integer.parseInt(p[i].replace("0x", ""), 16);
                            }
                            toast(Mem.writeBytes(a, b) ? "已写入 " + b.length + " 字节" : "写不进去（可能是只读段）");
                            hexGo();
                        } catch (Throwable t) {
                            toast("格式不对");
                        }
                    }
                });
            }
        }), lp(0, dp(32), 1));
        r2.addView(btn("写字符串", new View.OnClickListener() {
            public void onClick(View v) {
                ask("写字符串", "地址,逗号,内容", "", new Done() {
                    public void ok(String s) {
                        try {
                            int c = s.indexOf(',');
                            long a = Long.parseLong(s.substring(0, c).trim().replace("0x", ""), 16);
                            byte[] b = s.substring(c + 1).getBytes("UTF-8");
                            toast(Mem.writeBytes(a, b) ? "已写入 " + b.length + " 字节" : "写不进去");
                            hexGo();
                        } catch (Throwable t) {
                            toast("格式不对");
                        }
                    }
                });
            }
        }), lp(0, dp(32), 1));
        body.addView(r2);

        body.addView(tv("只读段（r-xp，代码段）写不进去是系统的硬限制，不是模块的锅；数据段和堆都可以。", 10, SUB));
        hexView = tv("", 10, SUB);
        hexView.setTypeface(android.graphics.Typeface.MONOSPACE);
        hexView.setTextIsSelectable(true);
        body.addView(hexView);
    }

    static void dataList() {
        java.io.File d = Cfg.DIR;
        java.io.File[] fs = d.listFiles();
        if (fs == null || fs.length == 0) {
            toast("数据目录里没有文件");
            return;
        }
        final java.util.ArrayList<java.io.File> ls = new java.util.ArrayList<java.io.File>();
        long total = 0;
        for (int i = 0; i < fs.length; i++) {
            if (fs[i] != null && fs[i].isFile()) {
                ls.add(fs[i]);
                total += fs[i].length();
            }
        }
        if (ls.isEmpty()) {
            toast("数据目录里没有文件");
            return;
        }
        java.util.Collections.sort(ls, new java.util.Comparator<java.io.File>() {
            public int compare(java.io.File a, java.io.File b) {
                long x = a.length();
                long y = b.length();
                if (x == y) {
                    return a.getName().compareTo(b.getName());
                }
                return x > y ? -1 : 1;
            }
        });
        final String[] names = new String[ls.size() + 1];
        names[0] = "合计 " + ls.size() + " 个 · " + Desk.kb(total) + "（点下面的可以单独删）";
        for (int i = 0; i < ls.size(); i++) {
            java.io.File f = ls.get(i);
            names[i + 1] = f.getName() + " · " + Desk.kb(f.length()) + " · " + timeOf(f.lastModified());
        }
        new AlertDialog.Builder(act).setTitle("数据文件 · " + Cfg.DIR).setItems(names, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface ddd, final int w) {
                if (w == 0) {
                    return;
                }
                final java.io.File f = ls.get(w - 1);
                new AlertDialog.Builder(act).setTitle("删掉 " + f.getName() + "？")
                        .setMessage("删了就没了：如果它是 config / 链库 / 书签 / 脚本，对应的设置和内容一起消失。确定要删？")
                        .setPositiveButton("删", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d2, int w2) {
                                boolean ok = false;
                                try {
                                    ok = f.delete();
                                } catch (Throwable t) {
                                }
                                toast(ok ? ("已删 " + f.getName()) : "删不掉（可能被占用）");
                            }
                        }).setNegativeButton("取消", null).show();
            }
        }).setNegativeButton("关闭", null).show();
    }

    static void hexDlg(final long addr) {
        final long[] cur = new long[]{addr & ~15L};
        LinearLayout bx = col();
        final TextView tt = tv("", 10, SUB);
        final TextView hv = tv("", 10, 0xFFBFD8E8);
        hv.setTypeface(android.graphics.Typeface.MONOSPACE);
        hv.setTextIsSelectable(true);
        final ScrollView sv = new ScrollView(act);
        sv.addView(hv, new LinearLayout.LayoutParams(-1, -2));
        bx.addView(tt);
        bx.addView(sv, lp(-1, dp(300), 0));
        final Runnable rf = new Runnable() {
            public void run() {
                tt.setText("0x" + Long.toHexString(cur[0]) + " 起 256 字节 · 16 行 · 每行 16 字节");
                hv.setText(Mem.hexDump(cur[0], 16));
            }
        };
        rf.run();
        LinearLayout r1 = row();
        r1.addView(btn("上一段 256", new View.OnClickListener() {
            public void onClick(View v) {
                cur[0] -= 256;
                rf.run();
            }
        }), lp(0, dp(30), 1));
        r1.addView(btn("刷新", new View.OnClickListener() {
            public void onClick(View v) {
                rf.run();
            }
        }), lp(0, dp(30), 1));
        r1.addView(btn("下一段 256", new View.OnClickListener() {
            public void onClick(View v) {
                cur[0] += 256;
                rf.run();
            }
        }), lp(0, dp(30), 1));
        bx.addView(r1);
        LinearLayout r2 = row();
        r2.addView(btn("改这里的值…", new View.OnClickListener() {
            public void onClick(View v) {
                Pick.num(act, "相对偏移（0~255，4 的倍数）", 0, new Pick.Done() {
                    public void ok(String so) {
                        final int off;
                        try {
                            off = (int) toD(so);
                        } catch (Throwable t) {
                            toast("偏移要填数字");
                            return;
                        }
                        if (off < 0 || off > 255) {
                            toast("偏移只能 0~255");
                            return;
                        }
                        final String[] tn = {"整数 INT", "浮点 FLOAT", "双精度 DOUBLE", "长整 LONG", "短整 SHORT", "字节 BYTE"};
                        final int[] tv2 = {Mem.INT, Mem.FLOAT, Mem.DOUBLE, Mem.LONG, Mem.SHORT, Mem.BYTE};
                        new AlertDialog.Builder(act).setTitle("按什么类型读/写").setItems(tn, new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d2, int w2) {
                                final int t2 = tv2[w2];
                                final long tgt = cur[0] + off;
                                Pick.num(act, "0x" + Long.toHexString(tgt) + " 改成", Mem.peek(tgt, t2), new Pick.Done() {
                                    public void ok(String svv) {
                                        boolean ok = Mem.writeSafe(tgt, t2, toD(svv));
                                        toast(ok ? "已写入并回读确认" : "写不进去：只读段或被立刻改回");
                                        rf.run();
                                    }
                                });
                            }
                        }).setNegativeButton("取消", null).show();
                    }
                });
            }
        }), lp(0, dp(30), 1));
        r2.addView(btn("复制这段", new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    android.content.ClipboardManager cm = (android.content.ClipboardManager) act.getSystemService(android.content.Context.CLIPBOARD_SERVICE);
                    cm.setPrimaryClip(android.content.ClipData.newPlainText("hex", hv.getText().toString()));
                    toast("已复制到剪贴板");
                } catch (Throwable t) {
                    toast("复制失败：" + t.getMessage());
                }
            }
        }), lp(0, dp(30), 1));
        bx.addView(r2);
        new AlertDialog.Builder(act).setTitle("内存编辑器").setView(bx).setPositiveButton("关闭", null).show();
    }

    static void hexGo() {
        try {
            String s = brAddr.getText().toString().trim().replace("0x", "");
            long a = Long.parseLong(s, 16);
            hexView.setText(Mem.hexDump(a, 12));
        } catch (Throwable t) {
            toast("地址要先写成十六进制");
        }
    }

    static String costText() {
        try {
            java.util.ArrayList<String> ls = Boot.tail(120);
            StringBuilder all = new StringBuilder();
            for (int i = 0; i < ls.size(); i++) {
                all.append(ls.get(i)).append('\n');
            }
            String txt = all.toString();
            java.util.ArrayList<String> got = new java.util.ArrayList<String>();
            int p = 0;
            while (true) {
                int k = txt.indexOf("done ", p);
                if (k < 0 || got.size() >= 5) {
                    break;
                }
                int e = txt.indexOf("ms", k);
                if (e < 0) {
                    break;
                }
                String num = txt.substring(k + 5, e).trim();
                try {
                    got.add(String.valueOf(Integer.parseInt(num)) + " ms");
                } catch (Throwable tn) {
                }
                p = e + 2;
            }
            if (got.size() == 0) {
                return "";
            }
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < got.size(); i++) {
                if (i > 0) {
                    sb.append(" / ");
                }
                sb.append(got.get(i));
            }
            return "最近注入耗时：" + sb.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    static String bootTailText(int n) {
        StringBuilder sb = new StringBuilder();
        try {
            java.util.ArrayList<String> ls = Boot.tail(n);
            for (int i = 0; i < ls.size(); i++) {
                sb.append(ls.get(i)).append('\n');
            }
        } catch (Throwable t) {
            return "";
        }
        return sb.toString().trim();
    }

    static String diagText() {
        String pk = "?";
        try {
            pk = act.getPackageName();
        } catch (Throwable t) {
        }
        boolean ok = true;
        String w;
        try {
            ok = Scope.allowed(pk);
            w = Scope.why(pk);
        } catch (Throwable t) {
            w = "判定异常 " + t;
        }
        String en;
        String al;
        String sf;
        String ft;
        try {
            en = Cfg.enabled ? "开" : "关";
        } catch (Throwable t) {
            en = "读不到";
        }
        try {
            al = Cfg.allowPkg(pk) ? "命中" : "未命中";
        } catch (Throwable t) {
            al = "读不到";
        }
        try {
            sf = Cfg.safe ? "是（hook 全跳过）" : "否";
        } catch (Throwable t) {
            sf = "读不到";
        }
        try {
            ft = String.valueOf(Boot.fatal(pk));
        } catch (Throwable t) {
            ft = "?";
        }
        String hk;
        try {
            hk = "成功 " + HookKit.ok() + " · 失败 " + HookKit.bad();
        } catch (Throwable t) {
            hk = "读不到";
        }
        return "应用：" + pk + "\n"
                + "模块：v" + vname() + "\n"
                + "作用域：" + (ok ? "放行" : "拦下") + " · " + w + "\n"
                + "作用域表：" + Scope.where() + "\n"
                + "作用域指纹：" + Scope.fp() + "\n"
                + "总开关：" + en + " · 白名单：" + al + "\n"
                + "安全模式：" + sf + " · 失败次数：" + ft + "\n"
                + "钩子：" + hk + " · 内存：" + Perf.mem() + "\n"
                + (HookKit.bad() > 0 && HookKit.badTop().length() > 0 ? "失败点：" + HookKit.badTop() + "\n" : "")
                + "悬浮球：" + Ball.state() + "\n"
                + "线程：" + Perf.threads();
    }

    static String allowMe() {
        try {
            String pk = act.getPackageName();
            File d = new File(android.os.Environment.getExternalStorageDirectory(), "LizardBox/scope");
            if (!d.exists()) {
                d.mkdirs();
            }
            File f = new File(d, pk.replace('/', '_') + ".txt");
            java.util.ArrayList<String> ls = new java.util.ArrayList<String>();
            if (f.isFile()) {
                String[] raw = Cfg.read(f).split("\n");
                for (int i = 0; i < raw.length; i++) {
                    String t = raw[i].trim();
                    if (t.length() > 0 && !t.startsWith("#")) {
                        ls.add(t);
                    }
                }
            }
            boolean has = false;
            for (int i = 0; i < ls.size(); i++) {
                if ("com.tyxy.ga".equals(ls.get(i))) {
                    has = true;
                    break;
                }
            }
            if (!has) {
                ls.add("com.tyxy.ga");
            }
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < ls.size(); i++) {
                sb.append(ls.get(i)).append('\n');
            }
            java.io.FileOutputStream o = new java.io.FileOutputStream(f, false);
            o.write(sb.toString().getBytes("UTF-8"));
            o.close();
            return "已写好：" + f.getAbsolutePath() + "\n重启这个应用就生效（完全退出再打开）。";
        } catch (Throwable t) {
            return "写不进作用域文件：" + t + "\n可能没给存储权限，去系统设置给模块授权后重试。";
        }
    }

    static void diag() {
        body.addView(tv("注入诊断：模块到底有没有进这个应用、为什么被拦，看这里。", 10, SUB));
        final TextView box = tv(diagText(), 11, TXT);
        box.setPadding(dp(10), dp(8), dp(10), dp(8));
        box.setBackground(box(0x66000000, 12, LINE));
        body.addView(box);

        String cost = costText();
        if (cost.length() > 0) {
            body.addView(tv(cost, 10, SUB));
        }
        body.addView(tv("最近注入日志（boot.txt 尾部 22 行）", 11, ACC));
        String tl = bootTailText(22);
        if (tl == null || tl.length() == 0) {
            tl = "（还没有日志：重启一次目标应用再看）";
        }
        final TextView lg = tv(tl, 9, SUB);
        lg.setPadding(dp(10), dp(8), dp(10), dp(8));
        lg.setBackground(box(0x55000000, 12, LINE));
        lg.setTypeface(android.graphics.Typeface.MONOSPACE);
        body.addView(lg);

        boolean blocked = false;
        try {
            blocked = !Scope.allowed(act.getPackageName());
        } catch (Throwable t) {
        }
        if (blocked) {
            body.addView(acc("一键放行：把本应用写进作用域", new View.OnClickListener() {
                public void onClick(View v) {
                    String m = allowMe();
                    new android.app.AlertDialog.Builder(act).setTitle("已尝试放行").setMessage(m)
                            .setPositiveButton("知道了", null).show();
                    render();
                }
            }), new LinearLayout.LayoutParams(-1, dp(38)));
        }
        ArrayList<String> gh = new ArrayList<String>();
        try {
            gh = Scope.ghost();
        } catch (Throwable t) {
        }
        body.addView(tv("作用域里写了但本机没装的包：" + gh.size() + " 个", 11, gh.size() > 0 ? 0xFFFFC24D : SUB));
        if (gh.size() > 0) {
            StringBuilder gs = new StringBuilder();
            for (int i = 0; i < gh.size() && i < 12; i++) {
                if (gs.length() > 0) {
                    gs.append('\n');
                }
                gs.append(gh.get(i));
            }
            if (gh.size() > 12) {
                gs.append("\n…还有 ").append(gh.size() - 12).append(" 个");
            }
            TextView gt = tv(gs.toString(), 9, SUB);
            gt.setPadding(dp(10), dp(8), dp(10), dp(8));
            gt.setBackground(box(0x55000000, 12, LINE));
            gt.setTypeface(android.graphics.Typeface.MONOSPACE);
            body.addView(gt);
            body.addView(btn("清掉这些失效包名", new View.OnClickListener() {
                public void onClick(View v) {
                    String m = Scope.prune();
                    new android.app.AlertDialog.Builder(act).setTitle("清理结果").setMessage(m)
                            .setPositiveButton("知道了", null).show();
                    render();
                }
            }), new LinearLayout.LayoutParams(-1, dp(36)));
        }
        LinearLayout r = row();
        r.addView(acc("刷新", new View.OnClickListener() {
            public void onClick(View v) {
                render();
            }
        }), lp(0, dp(32), 1));
        r.addView(btn("复制全部", new View.OnClickListener() {
            public void onClick(View v) {
                copy(diagText() + "\n----\n" + bootTailText(60), "注入诊断");
            }
        }), lp(0, dp(32), 1));
        body.addView(r);
        body.addView(tv("球没出来但这里显示「放行」：说明注入成功、只是界面没挂上，去首页点一下「重挂悬浮球」。", 10, SUB));
        body.addView(tv("球出现在别的应用：这里看「应用」那一行是不是你以为的那个包名；容器里的多开副本共用同一套作用域。", 10, SUB));
    }

    static void status() {
        Lock.load(act);
        body.addView(tv("快捷锁：把搜到的地址绑成开关，开=冻结在指定值，关=写成另一个值。", 10, SUB));

        LinearLayout t1 = row();
        t1.addView(acc("锁血", new View.OnClickListener() {
            public void onClick(View v) {
                quickLock("HP", -1, 0);
            }
        }), lp(0, dp(32), 1));
        t1.addView(btn("无敌(0伤害)", new View.OnClickListener() {
            public void onClick(View v) {
                quickLock("DMG", 0, -1);
            }
        }), lp(0, dp(32), 1));
        t1.addView(btn("无CD", new View.OnClickListener() {
            public void onClick(View v) {
                quickLock("CD", 0, -1);
            }
        }), lp(0, dp(32), 1));
        body.addView(t1);

        LinearLayout t2 = row();
        t2.addView(btn("秒杀(敌血0)", new View.OnClickListener() {
            public void onClick(View v) {
                quickLock("KILL", 0, -1);
            }
        }), lp(0, dp(32), 1));
        t2.addView(btn("解锁=1", new View.OnClickListener() {
            public void onClick(View v) {
                quickLock("UNLOCK", 1, 0);
            }
        }), lp(0, dp(32), 1));
        t2.addView(btn("数量锁", new View.OnClickListener() {
            public void onClick(View v) {
                quickLock("ITEM", -1, 0);
            }
        }), lp(0, dp(32), 1));
        body.addView(t2);

        body.addView(tv("锁的是「当前结果第一条」。先用内存页把结果缩到 1~3 条，再回这里点模板。", 10, SUB));

        if (!Lock.items.isEmpty()) {
            body.addView(tv("开关", 10, ACC));
        }
        for (int i = 0; i < Lock.items.size(); i++) {
            final Lock.Item it = Lock.items.get(i);
            final long a = Lock.addrOf(it);
            LinearLayout line = row();
            LinearLayout l2 = col();
            l2.addView(tv(it.name + (it.live ? "  · 开" : ""), 12, it.live ? ACC : TXT));
            l2.addView(tv("0x" + Long.toHexString(a) + " → " + Mem.fmt(it.on), 10, SUB));
            line.addView(l2, lp(0, -2, 1));
            line.addView(btn(it.live ? "关" : "开", new View.OnClickListener() {
                public void onClick(View v) {
                    boolean want = !it.live;
                    if (!Lock.set(it, want)) {
                        it.live = false;
                        Lock.save(act);
                        toast("写不进去：地址失效了，重新搜");
                        render();
                        return;
                    }
                    Lock.save(act);
                    render();
                }
            }), lp(-2, dp(30), 0));
            line.addView(btn("删", new View.OnClickListener() {
                public void onClick(View v) {
                    Lock.items.remove(it);
                    Lock.save(act);
                    render();
                }
            }), lp(-2, dp(30), 0));
            body.addView(line);
        }

        body.addView(tv("传送（需要 X / Y / Z 三个锁）", 10, ACC));
        LinearLayout p1 = row();
        final EditText tx = inp("x", "", true);
        final EditText ty = inp("y", "", true);
        final EditText tz = inp("z", "", true);
        add(p1, tx, lp(0, dp(32), 1));
        add(p1, ty, lp(0, dp(32), 1));
        add(p1, tz, lp(0, dp(32), 1));
        p1.addView(acc("传送", new View.OnClickListener() {
            public void onClick(View v) {
                Lock.Item ix = Lock.find("X");
                Lock.Item iy = Lock.find("Y");
                Lock.Item iz = Lock.find("Z");
                if (ix == null || iy == null || iz == null) {
                    toast("先建 X/Y/Z 三个锁");
                    return;
                }
                long ax = Lock.addrOf(ix);
                long ay = Lock.addrOf(iy);
                long az = Lock.addrOf(iz);
                if (ax == 0 || ay == 0 || az == 0) {
                    toast("地址没解析出来");
                    return;
                }
                Mem.write(ax, ix.type, num(tx));
                Mem.write(ay, iy.type, num(ty));
                Mem.write(az, iz.type, num(tz));
                toast("已写入坐标");
            }
        }), lp(-2, dp(32), 0));
        body.addView(p1);

        LinearLayout p2 = row();
        p2.addView(btn("绑定第一条为 X", new View.OnClickListener() {
            public void onClick(View v) {
                bindAxis("X");
            }
        }), lp(0, dp(30), 1));
        p2.addView(btn("绑定为 Y", new View.OnClickListener() {
            public void onClick(View v) {
                bindAxis("Y");
            }
        }), lp(0, dp(30), 1));
        p2.addView(btn("绑定为 Z", new View.OnClickListener() {
            public void onClick(View v) {
                bindAxis("Z");
            }
        }), lp(0, dp(30), 1));
        body.addView(p2);

        body.addView(tv("出问题先导这个：环境、通道、注入记录、启动日志一次打包，发给别人就能定位。", 10, SUB));
        body.addView(btn("导出诊断报告（存文件 + 复制）", new View.OnClickListener() {
            public void onClick(View v) {
                diagOut();
            }
        }), lp(-1, dp(38), 0));
    }

    static void resetAll() {
        try {
            String[] rm = {"config.txt", "purify.txt", "auth.txt", "main.txt", "scripts.txt", "actions.txt",
                    "hooks.txt", "macro.txt", "presets.txt", "triggers.txt", "locks.txt", "book.txt",
                    "struct.txt", "flow.txt", "touch.txt", "ui.txt", "lock.txt", "addr.txt", "strict.txt", "boot.txt",
                    "pchain.txt", "fzgroups.txt", "snapwork.txt", "editlog.txt"};
            for (int i = 0; i < rm.length; i++) {
                try {
                    new File(Cfg.DIR, rm[i]).delete();
                } catch (Throwable t) {
                }
            }
            try {
                String[] wl = Cfg.DIR.list();
                for (int i = 0; wl != null && i < wl.length; i++) {
                    if (wl[i].startsWith("ws_")) {
                        new File(Cfg.DIR, wl[i]).delete();
                    }
                }
            } catch (Throwable tw2) {
            }
            Cfg.clear();
            Cfg.enabled = true;
            Cfg.autostart = false;
            Cfg.allow = "*";
            Cfg.deny = "";
            Cfg.safe = false;
            Cfg.delay = 0;
            Cfg.scriptText = "";
            Purify.on = false;
            Purify.out = false;
            Purify.keyblock = true;
            Purify.wipe();
            Auth.off();
            Auth.on = false;
            Auth.jsonOn = false;
            Mem.strong = false;
            Mem.spread = false;
            Mem.verifyOn = true;
            recent = "";
            Cfg.save("config.txt", "enabled=1\nautostart=0\npackages=*\ndeny=\nsafe=0\ndelay=0\n");
            saveUi();
        } catch (Throwable t) {
        }
    }

    static void diagOut() {
        Work.run(new Runnable() {
            public void run() {
                final StringBuilder b = new StringBuilder();
                String path = "";
                try {
                    b.append("田园蜥蜴辅助 诊断报告\n");
                    b.append("时间 ").append(Boot.now()).append("\n");
                    b.append("宿主包名 ").append(shortPkg().length() == 0 ? "（未取到）" : shortPkg()).append("\n");
                    b.append("本机安卓 ").append(android.os.Build.VERSION.RELEASE).append(" / SDK ").append(android.os.Build.VERSION.SDK_INT).append("\n");
                    b.append("机型 ").append(android.os.Build.MANUFACTURER).append(" ").append(android.os.Build.MODEL).append("\n");
                    b.append("目录 ").append(Cfg.DIR == null ? "空" : Cfg.DIR.getAbsolutePath()).append("\n");
                    b.append("内存通道 ").append(Mem.chan.length() == 0 ? ("无（" + Mem.chanErr + "）") : Mem.chan).append(Mem.ro ? " 只读" : " 可写").append("\n");
                    b.append("安全模式 ").append(Cfg.safe ? "开" : "关").append("\n");
                    b.append("常显 ").append(always ? "开" : "关").append("\n");
                    int v = Diag.xpVer();
                    b.append("框架版本 ").append(v > 0 ? String.valueOf(v) : (v < 0 ? "类不存在（容器或未装）" : "未连接")).append("\n");
                    b.append("探针 ").append(Probe.active(act) ? "在" : "不在").append("\n");
                    try {
                        ArrayList<String> sh = Shell.scan(act);
                        b.append("壳/引擎 ").append(sh.isEmpty() ? "未识别" : joinL(sh)).append("\n");
                    } catch (Throwable t8) {
                    }
                    b.append("\n【自检】\n");
                    String[][] r = Diag.rows(act);
                    if (r != null) {
                        for (int i = 0; i < r.length; i++) {
                            b.append(i + 1).append(". ").append(r[i][0]).append(" = ").append(r[i][1]).append("  // ").append(r[i][2]).append("\n");
                        }
                    }
                    b.append("\n【注入记录】\n");
                    ArrayList<String[]> sn = Desk.seen(act);
                    if (sn == null || sn.isEmpty()) {
                        b.append("（无）\n");
                    } else {
                        int n = Math.min(sn.size(), 12);
                        for (int i = 0; i < n; i++) {
                            String[] e = sn.get(i);
                            b.append(e[0]).append("  ").append(e.length > 1 ? e[1] : "").append("\n");
                        }
                    }
                    b.append("\n【启动日志 后 30 条】\n");
                    ArrayList<String> t = Boot.tail(30);
                    if (t == null || t.isEmpty()) {
                        b.append("（空）\n");
                    } else {
                        for (int i = 0; i < t.size(); i++) {
                            b.append(t.get(i)).append("\n");
                        }
                    }
                    try {
                        File d = new File(Cfg.DIR, "out");
                        d.mkdirs();
                        File f = new File(d, "diag-" + System.currentTimeMillis() / 1000 + ".txt");
                        java.io.FileOutputStream o = new java.io.FileOutputStream(f);
                        o.write(b.toString().getBytes("UTF-8"));
                        o.close();
                        path = f.getAbsolutePath();
                    } catch (Throwable tt) {
                    }
                } catch (Throwable t) {
                    b.append("\n生成时报错 ").append(t.toString());
                }
                final String txt = b.toString();
                final String fp = path;
                Work.ui(new Runnable() {
                    public void run() {
                        Io.copy(act, txt);
                        toast(fp.length() == 0 ? "已复制诊断（文件写入失败）" : ("已存 " + fp + "，也复制了"));
                    }
                });
            }
        }, "tyxy-diag");
    }

    static void bindAxis(String n) {
        if (Mem.addr.isEmpty()) {
            toast("先搜坐标，结果第一条就是要绑的轴");
            return;
        }
        long p = Mem.addrAt(0);
        int t = Mem.typeAt(0);
        Lock.add(n, p, Mem.chain(p), t, Mem.peek(p, t), Mem.peek(p, t));
        Lock.save(act);
        toast("已绑定 " + n);
        render();
    }

    static void quickLock(String name, double onOverride, double offOverride) {
        if (Mem.addr.isEmpty()) {
            toast("先在内存页搜到地址");
            return;
        }
        long p = Mem.addrAt(0);
        int t = Mem.typeAt(0);
        double cur = Mem.peek(p, t);
        double on = onOverride < 0 ? cur : onOverride;
        double off = offOverride < 0 ? cur : offOverride;
        Lock.add(name, p, Mem.chain(p), t, on, off);
        Lock.Item it = Lock.find(name);
        boolean ok = it != null && Lock.set(it, true);
        Lock.save(act);
        toast(ok ? name + " 已开（" + Mem.fmt(on) + "）" : name + " 写入失败，地址可能失效");
        render();
    }


    static EditText mx;
    static EditText my;
    static EditText mx2;
    static EditText my2;
    static EditText mdur;
    static EditText mwait;
    static EditText mpair;
    static EditText mrep;
    static EditText mgap;
    static EditText aimX, aimY, aimSp, aimFv, aimJt, sgX, sgY, sgZ, sgK, saX, saY, saZ;
    static TextView nearBox;

    static void espSec() {
        body.addView(tv("透视叠加", 10, ACC));
        body.addView(tv("脚本里用 espDot / espBox / espLine / espText / espHealth 往画面上画，坐标是屏幕像素。这里是总开关和准星。", 10, SUB));
        LinearLayout r1 = row();
        r1.addView(acc(Esp.enabled ? "叠加已开" : "叠加已关", new View.OnClickListener() {
            public void onClick(View v) {
                Esp.on(!Esp.enabled);
                render();
            }
        }), lp(0, dp(32), 1));
        r1.addView(acc(Esp.cross ? "准星已开" : "准星已关", new View.OnClickListener() {
            public void onClick(View v) {
                Esp.cross = !Esp.cross;
                Esp.frame();
                render();
            }
        }), lp(0, dp(32), 1));
        r1.addView(acc("清空图元", new View.OnClickListener() {
            public void onClick(View v) {
                Esp.clear();
                Esp.frame();
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(r1);

        body.addView(tv("图元 " + Esp.count() + " 个", 10, SUB));

        body.addView(tv("自瞄", 10, ACC));
        body.addView(tv("脚本算出目标屏幕坐标后调 aimAt(x,y)，开关打开会自动把准星扫过去。速度越大每步越快。", 10, SUB));
        LinearLayout r2 = row();
        r2.addView(acc(Aim.on ? "自瞄已开" : "自瞄已关", new View.OnClickListener() {
            public void onClick(View v) {
                if (Aim.on) {
                    Aim.stop();
                } else {
                    Aim.start();
                }
                render();
            }
        }), lp(0, dp(32), 1));
        r2.addView(acc("扫一次", new View.OnClickListener() {
            public void onClick(View v) {
                if (Aim.tx < 0) {
                    toast("先让脚本给个目标，或者下面填坐标");
                    return;
                }
                toast(Aim.fire() > 0 ? "扫过去了" : "在视野外或者正忙");
            }
        }), lp(0, dp(32), 1));
        r2.addView(acc("清目标", new View.OnClickListener() {
            public void onClick(View v) {
                Aim.clear();
                toast("已清");
            }
        }), lp(0, dp(32), 1));
        body.addView(r2);

        if (aimX == null) {
            aimX = inp("目X", "", true);
            aimY = inp("目Y", "", true);
            aimSp = inp("速度", String.valueOf((int) Aim.speed), true);
            aimFv = inp("视野半径", String.valueOf((int) Aim.fov), true);
            aimJt = inp("抖动", String.valueOf((int) Aim.jitter), true);
        }
        LinearLayout r3 = row();
        add(r3, aimX, lp(0, dp(32), 1));
        add(r3, aimY, lp(0, dp(32), 1));
        r3.addView(acc("填取点", new View.OnClickListener() {
            public void onClick(View v) {
                aimX.setText(String.valueOf((int) Touch.rx));
                aimY.setText(String.valueOf((int) Touch.ry));
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(r3);
        LinearLayout r4 = row();
        add(r4, aimSp, lp(0, dp(32), 1));
        add(r4, aimFv, lp(0, dp(32), 1));
        add(r4, aimJt, lp(0, dp(32), 1));
        r4.addView(acc("应用", new View.OnClickListener() {
            public void onClick(View v) {
                Aim.speed = (float) num(aimSp);
                Aim.fov = (float) num(aimFv);
                Aim.jitter = (float) num(aimJt);
                toast("速度 " + (int) Aim.speed + " 视野 " + (int) Aim.fov + " 抖动 " + (int) Aim.jitter);
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(r4);
    }

    static void sensSec() {
        body.addView(tv("传感器注入", 10, ACC));
        body.addView(tv("游戏读陀螺仪和重力感应判断你的动作。这里能改这些读数，得先打开总开关，再让游戏注册监听才生效。", 10, SUB));
        LinearLayout r1 = row();
        r1.addView(acc(Sens.on ? "注入已开" : "注入已关", new View.OnClickListener() {
            public void onClick(View v) {
                Sens.on = !Sens.on;
                if (Sens.on) {
                    Sens.install();
                }
                render();
            }
        }), lp(0, dp(32), 1));
        r1.addView(acc(Sens.freeze ? "已冻结" : "未冻结", new View.OnClickListener() {
            public void onClick(View v) {
                Sens.freeze = !Sens.freeze;
                render();
            }
        }), lp(0, dp(32), 1));
        r1.addView(acc("全部归零", new View.OnClickListener() {
            public void onClick(View v) {
                Sens.reset();
                toast("已归零");
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(r1);

        body.addView(tv("陀螺仪 改 " + fmt(Sens.gyroX) + " / " + fmt(Sens.gyroY) + " / " + fmt(Sens.gyroZ) + "，系数 " + fmt(Sens.gyroK) + "，已改 " + Sens.hits + " 次", 10, SUB));
        if (sgX == null) {
            sgX = inp("陀X", String.valueOf(Sens.gyroX), true);
            sgY = inp("陀Y", String.valueOf(Sens.gyroY), true);
            sgZ = inp("陀Z", String.valueOf(Sens.gyroZ), true);
            sgK = inp("系数", String.valueOf(Sens.gyroK), true);
        }
        LinearLayout r2 = row();
        add(r2, sgX, lp(0, dp(32), 1));
        add(r2, sgY, lp(0, dp(32), 1));
        add(r2, sgZ, lp(0, dp(32), 1));
        add(r2, sgK, lp(0, dp(32), 1));
        r2.addView(acc("应用", new View.OnClickListener() {
            public void onClick(View v) {
                Sens.gyroX = (float) num(sgX);
                Sens.gyroY = (float) num(sgY);
                Sens.gyroZ = (float) num(sgZ);
                Sens.gyroK = (float) num(sgK);
                toast("已应用");
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(r2);

        body.addView(tv("加速度 改 " + fmt(Sens.accX) + " / " + fmt(Sens.accY) + " / " + fmt(Sens.accZ), 10, SUB));
        if (saX == null) {
            saX = inp("加X", String.valueOf(Sens.accX), true);
            saY = inp("加Y", String.valueOf(Sens.accY), true);
            saZ = inp("加Z", String.valueOf(Sens.accZ), true);
        }
        LinearLayout r3 = row();
        add(r3, saX, lp(0, dp(32), 1));
        add(r3, saY, lp(0, dp(32), 1));
        add(r3, saZ, lp(0, dp(32), 1));
        r3.addView(acc("应用", new View.OnClickListener() {
            public void onClick(View v) {
                Sens.accX = (float) num(saX);
                Sens.accY = (float) num(saY);
                Sens.accZ = (float) num(saZ);
                toast("已应用");
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(r3);
    }

    static String fmt(float v) {
        String s = String.valueOf(v);
        if (s.endsWith(".0")) {
            s = s.substring(0, s.length() - 2);
        }
        return s;
    }

    static void macro() {
        Macro.load(act);
        body.addView(tv("动作编排", 10, ACC));
        body.addView(tv("坐标点一下「首页-取点」再回来填，或者直接填屏幕坐标。多点用分号：540,900;700,900", 9, SUB));

        if (mx == null) {
            mx = inp("X", "", true);
            my = inp("Y", "", true);
            mx2 = inp("X2", "", true);
            my2 = inp("Y2", "", true);
            mdur = inp("时长 ms", "60", true);
            mwait = inp("之后等 ms", "150", true);
            mpair = inp("多点 540,900;700,900", "", false);
            mrep = inp("次数 0=无限", String.valueOf(Macro.repeat), true);
            mgap = inp("每轮间隔 ms", String.valueOf(Macro.gap), true);
        }
        LinearLayout c1 = row();
        add(c1, mx, lp(0, dp(32), 1));
        add(c1, my, lp(0, dp(32), 1));
        add(c1, mx2, lp(0, dp(32), 1));
        add(c1, my2, lp(0, dp(32), 1));
        body.addView(c1);

        LinearLayout c2 = row();
        add(c2, mdur, lp(0, dp(32), 1));
        add(c2, mwait, lp(0, dp(32), 1));
        c2.addView(acc("填当前取点", new View.OnClickListener() {
            public void onClick(View v) {
                mx.setText(String.valueOf((int) Touch.rx));
                my.setText(String.valueOf((int) Touch.ry));
                toast("已填 " + (int) Touch.rx + "," + (int) Touch.ry);
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(c2);

        LinearLayout c3 = row();
        c3.addView(acc("+ 点击", new View.OnClickListener() {
            public void onClick(View v) {
                Macro.addTap((float) num(mx), (float) num(my), (int) num(mdur), (int) num(mwait));
                Macro.save(act);
                render();
            }
        }), lp(0, dp(32), 1));
        c3.addView(acc("+ 长按", new View.OnClickListener() {
            public void onClick(View v) {
                int d = (int) num(mdur);
                Macro.addLong((float) num(mx), (float) num(my), d < 300 ? 800 : d, (int) num(mwait));
                Macro.save(act);
                render();
            }
        }), lp(0, dp(32), 1));
        c3.addView(acc("+ 滑动", new View.OnClickListener() {
            public void onClick(View v) {
                int d = (int) num(mdur);
                Macro.addSwipe((float) num(mx), (float) num(my), (float) num(mx2), (float) num(my2), d < 120 ? 300 : d, (int) num(mwait));
                Macro.save(act);
                render();
            }
        }), lp(0, dp(32), 1));
        c3.addView(btn("+ 等待", new View.OnClickListener() {
            public void onClick(View v) {
                Macro.addWait((int) num(mwait));
                Macro.save(act);
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(c3);

        LinearLayout c4 = row();
        add(c4, mpair, lp(0, dp(32), 1));
        c4.addView(acc("+ 同时点", new View.OnClickListener() {
            public void onClick(View v) {
                String t = mpair.getText().toString().trim();
                if (t.length() == 0) {
                    toast("先填 540,900;700,900");
                    return;
                }
                String[] ps = t.split(";");
                int n = ps.length;
                float[] xs = new float[n];
                float[] ys = new float[n];
                for (int i = 0; i < n; i++) {
                    String[] xy = ps[i].trim().split(",");
                    if (xy.length < 2) {
                        toast("第 " + (i + 1) + " 个点格式不对");
                        return;
                    }
                    try {
                        xs[i] = Float.parseFloat(xy[0].trim());
                        ys[i] = Float.parseFloat(xy[1].trim());
                    } catch (Throwable e) {
                        toast("第 " + (i + 1) + " 个点不是数字");
                        return;
                    }
                }
                Macro.addMulti(xs, ys, (int) num(mdur), (int) num(mwait));
                Macro.save(act);
                toast("加了 " + n + " 点同时按");
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(c4);

        LinearLayout c5 = row();
        add(c5, mrep, lp(0, dp(32), 1));
        add(c5, mgap, lp(0, dp(32), 1));
        c5.addView(acc(Macro.running() ? "停止" : "开始", new View.OnClickListener() {
            public void onClick(View v) {
                Macro.repeat = (int) num(mrep);
                Macro.gap = (int) num(mgap);
                Macro.save(act);
                if (Macro.running()) {
                    Macro.stop();
                    toast("已停");
                } else {
                    if (Macro.steps.isEmpty()) {
                        toast("先加几个动作");
                        return;
                    }
                    if (!Touch.ready()) {
                        toast("点不动：这个进程拿不到界面根视图（容器限制），换成脚本或换进程试试");
                        return;
                    }
                    if (!Macro.start()) {
                        toast("上一个还在收尾，等一下再点");
                        return;
                    }
                    toast("开始，共 " + Macro.repeat + " 轮");
                }
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(c5);

        body.addView(tv("步骤 " + Macro.steps.size() + " 条", 10, ACC));
        for (int i = 0; i < Macro.steps.size(); i++) {
            final int k = i;
            LinearLayout line = row();
            line.addView(tv((i + 1) + ". " + Macro.steps.get(i).text(), 10, TXT), lp(0, -2, 1));
            line.addView(btn("↑", new View.OnClickListener() {
                public void onClick(View v) {
                    if (k > 0) {
                        Macro.Step a2 = Macro.steps.remove(k);
                        Macro.steps.add(k - 1, a2);
                        Macro.save(act);
                        render();
                    }
                }
            }), lp(-2, dp(26), 0));
            line.addView(btn("跑", new View.OnClickListener() {
                public void onClick(View v) {
                    final Macro.Step st = Macro.steps.get(k);
                    Work.run(new Runnable() {
                        public void run() {
                            Macro.one(st);
                            toastUi("这一步跑完了");
                        }
                    });
                }
            }), lp(-2, dp(26), 0));
            line.addView(btn("删", new View.OnClickListener() {
                public void onClick(View v) {
                    Macro.steps.remove(k);
                    Macro.save(act);
                    render();
                }
            }), lp(-2, dp(26), 0));
            body.addView(line);
        }

        LinearLayout c6 = row();
        c6.addView(btn("全清", new View.OnClickListener() {
            public void onClick(View v) {
                Macro.steps.clear();
                Macro.save(act);
                render();
            }
        }), lp(0, dp(30), 1));
        c6.addView(acc("转成脚本", new View.OnClickListener() {
            public void onClick(View v) {
                String t = Macro.toScript();
                if (t.trim().length() == 0) {
                    toast("还没有动作");
                    return;
                }
                Cfg.scriptText = t;
                if (code != null) {
                    code.setText(t);
                }
                tab = T_SCRIPT;
                render();
                toast("已放到脚本页");
            }
        }), lp(0, dp(30), 1));
        c6.addView(btn("存脚本库", new View.OnClickListener() {
            public void onClick(View v) {
                final String t = Macro.toScript();
                ask("存成脚本", "起个名字", "连点", new Done() {
                    public void ok(String nm) {
                        if (nm.trim().length() == 0) {
                            return;
                        }
                        Diy.put(Diy.scripts, nm.trim(), t);
                        Diy.saveScripts(act);
                        toast("已存 " + nm);
                    }
                });
            }
        }), lp(0, dp(30), 1));
        body.addView(c6);
        body.addView(tv("变速在「工具」页，改的是全局时间；动作里的等待会跟着缩放。", 10, SUB));

        body.addView(tv("模板（点一下放进脚本页，坐标自己改）", 10, ACC));
        LinearLayout tp = row();
        for (int i = 0; i < Tpl.T.length; i++) {
            final int k = i;
            tp.addView(btn(Tpl.T[i][0], new View.OnClickListener() {
                public void onClick(View v) {
                    Cfg.scriptText = Tpl.code(k);
                    if (code != null) {
                        code.setText(Cfg.scriptText);
                    }
                    toast(Tpl.T[k][1]);
                    tab = T_SCRIPT;
                    render();
                }
            }), lp(-2, dp(28), 0));
            if ((i + 1) % 2 == 0) {
                body.addView(tp);
                tp = row();
            }
        }
        body.addView(tp);

        body.addView(tv("找色点击", 10, ACC));
        if (colorIn == null) {
            colorIn = inp("颜色 FF3B30", "", false);
            tolIn = inp("容差", "16", true);
            stepIn = inp("步长", "3", true);
        }
        LinearLayout cc = row();
        add(cc, colorIn, lp(0, dp(32), 1));
        add(cc, tolIn, lp(0, dp(32), 1));
        add(cc, stepIn, lp(0, dp(32), 1));
        body.addView(cc);
        LinearLayout cd = row();
        cd.addView(acc("查一次", new View.OnClickListener() {
            public void onClick(View v) {
                int[] p = Shot.find(act, color(), tol(), step());
                if (p == null) {
                    toast("屏幕上没这个颜色");
                } else {
                    toast("在 " + p[0] + "," + p[1]);
                    Touch.setPoint(p[0], p[1]);
                }
            }
        }), lp(0, dp(32), 1));
        cd.addView(btn("找到就点", new View.OnClickListener() {
            public void onClick(View v) {
                int[] p = Shot.find(act, color(), tol(), step());
                if (p == null) {
                    toast("没找到");
                    return;
                }
                Touch.tapH(p[0], p[1]);
                toast("点了 " + p[0] + "," + p[1]);
            }
        }), lp(0, dp(32), 1));
        cd.addView(btn("数像素", new View.OnClickListener() {
            public void onClick(View v) {
                toast("命中 " + Shot.count(act, color(), tol(), step()));
            }
        }), lp(0, dp(32), 1));
        body.addView(cd);

        body.addView(tv("快捷动作（首页排成按钮）", 10, ACC));
        LinearLayout qa = row();
        qa.addView(acc("新建", new View.OnClickListener() {
            public void onClick(View v) {
                ask("动作名", "首页按钮上的字", "", new Done() {
                    public void ok(String nm) {
                        if (nm.trim().length() == 0) {
                            return;
                        }
                        Diy.put(Diy.acts, nm.trim(), Macro.toScript().length() == 0 ? "click(540, 1200)" : Macro.toScript());
                        Diy.saveActs(act);
                        toast("已加，首页可见");
                        render();
                    }
                });
            }
        }), lp(0, dp(30), 1));
        body.addView(qa);
        for (int i = 0; i < Diy.acts.size(); i++) {
            final Diy.Act a2 = Diy.acts.get(i);
            LinearLayout l = row();
            l.addView(tv(a2.name, 10, TXT), lp(0, -2, 1));
            l.addView(btn("删", new View.OnClickListener() {
                public void onClick(View v) {
                    Diy.acts.remove(a2);
                    Diy.saveActs(act);
                    render();
                }
            }), lp(-2, dp(26), 0));
            body.addView(l);
        }

        body.addView(tv("脚本库", 10, ACC));
        LinearLayout sb = row();
        sb.addView(acc("把当前脚本存入库", new View.OnClickListener() {
            public void onClick(View v) {
                ask("脚本名", "下次一键载入", "", new Done() {
                    public void ok(String nm) {
                        if (nm.trim().length() == 0) {
                            return;
                        }
                        Diy.put(Diy.scripts, nm.trim(), code == null ? Cfg.scriptText : code.getText().toString());
                        Diy.saveScripts(act);
                        toast("已存");
                        render();
                    }
                });
            }
        }), lp(0, dp(30), 1));
        body.addView(sb);
        for (int i = 0; i < Diy.scripts.size(); i++) {
            final Diy.Act sc = Diy.scripts.get(i);
            LinearLayout l = row();
            l.addView(tv(sc.name, 10, TXT), lp(0, -2, 1));
            l.addView(btn("载入", new View.OnClickListener() {
                public void onClick(View v) {
                    Cfg.scriptText = sc.code;
                    if (code != null) {
                        code.setText(sc.code);
                    }
                    tab = T_SCRIPT;
                    render();
                }
            }), lp(-2, dp(26), 0));
            l.addView(btn("跑", new View.OnClickListener() {
                public void onClick(View v) {
                    Vm.clear();
                    Vm.run(sc.code, act);
                    tab = T_SCRIPT;
                    render();
                }
            }), lp(-2, dp(26), 0));
            l.addView(btn("删", new View.OnClickListener() {
                public void onClick(View v) {
                    Diy.scripts.remove(sc);
                    Diy.saveScripts(act);
                    render();
                }
            }), lp(-2, dp(26), 0));
            body.addView(l);
        }
            espSec();
    }

    static String fzHint() {
        if (Mem.frozenCount() == 0) { return "先搜到值再锁"; }
        if (Mem.fzMiss > 0 && Mem.fzFix == 0) { return "写全失败：地址可能失效或没权限"; }
        if (Mem.fzMiss > Mem.fzFix) { return "失败偏多：试试开扩散或换类型重搜"; }
        return "正在追写";
    }

    static java.util.ArrayList<String> procs;

    static void proc() {
        body.addView(tv(Proc.state(act), 10, ACC));
        body.addView(tv("球是每个进程各自挂的：只要容器把模块加载进那个进程，那个进程的界面上就有球。绑定只用来「限定」——默认不限定，所有进程都出球。", 10, SUB));
        sec("强锁");
        body.addView(tv("普通冻结每 120ms 写一次，引擎一帧内把值扣掉就可能判定死亡。强锁改成按毫秒追：每 tick 先读回，发现被改立刻写回，失败计数。游戏把同一个数值存在多份时，可开「扩散」把相邻同值槽位一起写（有误伤风险，默认关）。", 10, SUB));
        LinearLayout lk = row();
        lk.addView(btn(Mem.strong ? "强锁：开" : "强锁：关", new View.OnClickListener() {
            public void onClick(View v) {
                Mem.setStrong(!Mem.strong, Mem.strongMs);
                saveLock();
                toast(Mem.strong ? "强锁已开，按 " + Mem.strongMs + "ms 追写" : "强锁已关，回到普通冻结");
                render();
            }
        }), lp(0, dp(32), 1));
        lk.addView(btn("间隔 " + Mem.strongMs + "ms", new View.OnClickListener() {
            public void onClick(View v) {
                int[] G = {8, 16, 24, 33, 50, 100};
                int nx = 16;
                for (int i = 0; i < G.length; i++) {
                    if (G[i] == Mem.strongMs) {
                        nx = G[(i + 1) % G.length];
                        break;
                    }
                }
                Mem.setStrong(Mem.strong, nx);
                saveLock();
                toast("间隔 " + Mem.strongMs + "ms" + (Mem.strongMs <= 16 ? "（最硬，耗电高）" : ""));
                render();
            }
        }), lp(0, dp(32), 1));
        lk.addView(btn(Mem.spread ? "扩散：开" : "扩散：关", new View.OnClickListener() {
            public void onClick(View v) {
                if (!Mem.spread) {
                    toast("扩散会连带写相邻同位数值，可能误伤别的字段，先备份");
                }
                Mem.spread = !Mem.spread;
                saveLock();
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(lk);
        body.addView(tv("追写 " + Mem.fzFix + " 次 · 写失败 " + Mem.fzMiss + " 次 · 冻结 " + Mem.frozenCount() + " 条" + (Mem.strong ? " · " + fzHint() : ""), 10, Mem.strong ? ACC : SUB));

        LinearLayout rs = row();
        rs.addView(btn(Proc.strictOn(act) ? "只在绑定进程显示：开" : "只在绑定进程显示：关", new View.OnClickListener() {
            public void onClick(View v) {
                Proc.setStrict(act, !Proc.strictOn(act));
                toast(Proc.strictOn(act) ? "已开：只在你绑定的进程里出球" : "已关：所有进程都出球");
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(rs);
        LinearLayout r = row();
        r.addView(acc("列出进程", new View.OnClickListener() {
            public void onClick(View v) {
                procs = Proc.list();
                toast("找到 " + procs.size() + " 个同 uid 进程");
                render();
            }
        }), lp(0, dp(32), 1));
        r.addView(btn("绑定全部", new View.OnClickListener() {
            public void onClick(View v) {
                Proc.bind(act, Proc.ALL);
                toast("全部进程都出球");
                render();
            }
        }), lp(0, dp(32), 1));
        r.addView(btn("解除绑定", new View.OnClickListener() {
            public void onClick(View v) {
                Proc.bind(act, "");
                toast("已解除");
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(r);

        if (procs == null) {
            procs = new ArrayList<String>();
            Work.run(new Runnable() {
                public void run() {
                    final java.util.ArrayList<String> ls = Proc.list();
                    Work.ui(new Runnable() {
                        public void run() {
                            procs = ls;
                            if (tab == T_PROC) {
                                render();
                            }
                        }
                    });
                }
            });
        }
        for (int i = 0; i < procs.size(); i++) {
            final String line = procs.get(i);
            String[] p = line.split(" ", 2);
            final String nm = p.length > 1 ? p[1] : line;
            LinearLayout l = row();
            l.addView(tv(nm, 10, TXT), lp(0, -2, 1));
            if (nm.equals(Proc.self())) {
                l.addView(tv("当前", 10, ACC), lp(-2, dp(26), 0));
            }
            l.addView(btn("绑定", new View.OnClickListener() {
                public void onClick(View v) {
                    Proc.bind(act, nm);
                    toast("已绑定 " + nm);
                    render();
                }
            }), lp(-2, dp(26), 0));
            body.addView(l);
        }
        body.addView(tv("绑到别的进程后，当前这个界面上的球会在下次切换界面时消失，去那个进程的界面看。", 10, WARN));
    }

    static int color() {
        try {
            return (int) Long.parseLong(colorIn.getText().toString().trim().replace("#", "").replace("0x", ""), 16) & 0xFFFFFF;
        } catch (Throwable t) {
            return 0;
        }
    }

    static int tol() {
        int v = (int) num(tolIn);
        return v < 0 ? 0 : v;
    }

    static int step() {
        int v = (int) num(stepIn);
        return v < 1 ? 1 : v;
    }

    static String[] domItems() {
        String t = Dom.pretty(domList);
        if (t.startsWith("[")) {
            t = t.substring(1);
        }
        if (t.endsWith("]")) {
            t = t.substring(0, t.length() - 1);
        }
        if (t.trim().length() == 0) {
            return new String[0];
        }
        String[] p = t.split("\",\"");
        for (int i = 0; i < p.length; i++) {
            String x = p[i];
            if (x.startsWith("\"")) {
                x = x.substring(1);
            }
            if (x.endsWith("\"")) {
                x = x.substring(0, x.length() - 1);
            }
            p[i] = x;
        }
        return p;
    }

    static void editPage() {
        body.addView(tv(Edit.on() ? "框已打开：在屏幕上点框选中，按住框拖动就是移动" : "打开后会在这个界面的每个控件上画框", 10, ACC));
        LinearLayout r = row();
        r.addView(acc(Edit.on() ? "关闭框" : "打开框", new View.OnClickListener() {
            public void onClick(View v) {
                if (Edit.on()) {
                    Edit.stop();
                } else {
                    Edit.start(act);
                }
                render();
            }
        }), lp(0, dp(32), 1));
        r.addView(btn("重新扫描", new View.OnClickListener() {
            public void onClick(View v) {
                Edit.rescan();
                toast("已重扫");
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(r);

        LinearLayout r0 = row();
        r0.addView(btn(Edit.deep ? "逐层：开（同一点再点往里走）" : "逐层：关（一次选最里层）", new View.OnClickListener() {
            public void onClick(View v) {
                Edit.deep = !Edit.deep;
                toast(Edit.deep ? "开：同一点再点一下切换层级" : "关：直接选最里面那个");
                render();
            }
        }), lp(0, dp(32), 1));
        r0.addView(btn(Edit.inter ? "只框可点/可读：开" : "只框可点/可读：关", new View.OnClickListener() {
            public void onClick(View v) {
                Edit.inter = !Edit.inter;
                toast(Edit.inter ? "已过滤掉纯容器" : "全部框出来");
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(r0);
        LinearLayout r1 = row();
        r1.addView(btn("网页内部勾选（DOM 逐层）", new View.OnClickListener() {
            public void onClick(View v) {
                final ArrayList<WebView> ws = Dom.views(act);
                if (ws.isEmpty()) {
                    toast("这个界面没有系统 WebView，改用首页「网页数据台」的通用入口");
                    return;
                }
                if (ws.size() == 1) {
                    Dom.pick(ws.get(0));
                    toast("在网页里点元素：第一次选外层，再点同一处往里走");
                    return;
                }
                String[] nm = new String[ws.size()];
                for (int i = 0; i < ws.size(); i++) {
                    nm[i] = "网页 " + (i + 1) + " · " + ws.get(i).getUrl();
                }
                new AlertDialog.Builder(act).setTitle("选哪个网页").setItems(nm, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface di, int k) {
                        Dom.pick(ws.get(k));
                        toast("在网页里点元素");
                    }
                }).show();
            }
        }), lp(0, dp(32), 1));
        body.addView(r1);
        body.addView(tv("框是分层的：外层容器、内层按钮、按钮里的文字都有各自的框。同一点反复点会在这些层之间循环，选到你要改的那一层。网页内容要选里面的元素，用「网页内部勾选」。", 10, SUB));

        body.addView(tv(Edit.info(), 10, SUB));
        View c = Edit.cur();
        if (c == null) {
            body.addView(tv("打开框 → 屏幕上点一下要改的控件，这里会出现它的信息。", 10, SUB));
            return;
        }
        LinearLayout r2 = row();
        r2.addView(acc("删除", new View.OnClickListener() {
            public void onClick(View v) {
                Edit.removeSel();
                toast("已从界面摘掉");
                render();
            }
        }), lp(0, dp(30), 1));
        r2.addView(btn("隐藏", new View.OnClickListener() {
            public void onClick(View v) {
                Edit.hideSel();
                toast("已隐藏");
                render();
            }
        }), lp(0, dp(30), 1));
        r2.addView(btn("还原", new View.OnClickListener() {
            public void onClick(View v) {
                Edit.restoreSel();
                toast("已还原");
                render();
            }
        }), lp(0, dp(30), 1));
        body.addView(r2);

        LinearLayout r3 = row();
        r3.addView(acc("改文字", new View.OnClickListener() {
            public void onClick(View v) {
                if (!(Edit.cur() instanceof TextView)) {
                    toast("这个控件没有文字");
                    return;
                }
                Pick.text(act, "改文字", "", new Pick.Done() {
                    public void ok(String s) {
                        Edit.textSel(s);
                        render();
                    }
                });
            }
        }), lp(0, dp(30), 1));
        r3.addView(btn("改宽高", new View.OnClickListener() {
            public void onClick(View v) {
                ask("宽 高", "例：600 200，0 表示不改", "600 200", new Done() {
                    public void ok(String s) {
                        try {
                            String[] p = s.trim().split("\\s+");
                            Edit.sizeSel(Integer.parseInt(p[0]), Integer.parseInt(p[1]));
                            render();
                        } catch (Throwable t) {
                            toast("格式不对");
                        }
                    }
                });
            }
        }), lp(0, dp(30), 1));
        r3.addView(btn("透明度", new View.OnClickListener() {
            public void onClick(View v) {
                ask("透明度", "0 到 100", "50", new Done() {
                    public void ok(String s) {
                        try {
                            Edit.alphaSel(Float.parseFloat(s.trim()) / 100f);
                            render();
                        } catch (Throwable t) {
                        }
                    }
                });
            }
        }), lp(0, dp(30), 1));
        body.addView(r3);

        LinearLayout r5 = row();
        r5.addView(acc("定位数值", new View.OnClickListener() {
            public void onClick(View v) {
                Locate.fromView(act, Edit.cur());
            }
        }), lp(0, dp(30), 1));
        r5.addView(btn("搜这段文字", new View.OnClickListener() {
            public void onClick(View v) {
                Locate.fromString(Edit.text());
            }
        }), lp(0, dp(30), 1));
        r5.addView(btn("详情", new View.OnClickListener() {
            public void onClick(View v) {
                ask("控件详情", "长按可复制，写脚本要类名时用得上", Edit.detail(), new Done() {
                    public void ok(String s) {
                        Io.copy(act, s);
                        toast("已复制");
                    }
                });
            }
        }), lp(0, dp(30), 1));
        body.addView(r5);

        LinearLayout r6 = row();
        r6.addView(acc("这里面的文字", new View.OnClickListener() {
            public void onClick(View v) {
                final ArrayList<String> ts = Edit.textsOf(Edit.cur());
                if (ts.isEmpty()) {
                    toast("这个控件里没有文字");
                    return;
                }
                String[] it = new String[ts.size()];
                for (int i = 0; i < ts.size(); i++) {
                    it[i] = ts.get(i);
                }
                new AlertDialog.Builder(act).setTitle("点一条去内存里找它的真值").setItems(it, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface di, int k) {
                        Locate.fromString(ts.get(k));
                    }
                }).show();
            }
        }), lp(0, dp(30), 1));
        r6.addView(btn("这页所有数字", new View.OnClickListener() {
            public void onClick(View v) {
                final ArrayList<String> ns = Edit.numsOf(act);
                if (ns.isEmpty()) {
                    toast("这页没扫到数字");
                    return;
                }
                String[] it = new String[ns.size()];
                for (int i = 0; i < ns.size(); i++) {
                    it[i] = ns.get(i);
                }
                new AlertDialog.Builder(act).setTitle("点一条按它的数值搜内存").setItems(it, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface di, int k) {
                        String row = ns.get(k);
                        int p = row.indexOf("⇒");
                        String num = p >= 0 ? row.substring(p + 1).trim() : row;
                        double d = parseNum(num);
                        if (Mem.state == Mem.RUN) {
                            toast("还在扫，先停一下");
                            return;
                        }
                        tab = T_MEM;
                        memPage = 0;
                        scanGo(d, 0, 0, false, "fromView(" + num + ")");
                    }
                }).show();
            }
        }), lp(0, dp(30), 1));
        body.addView(r6);

        LinearLayout r7 = row();
        r7.addView(acc("找会员/金币字眼", new View.OnClickListener() {
            public void onClick(View v) {
                final ArrayList<String> vs = Edit.vipWords(act);
                if (vs.isEmpty()) {
                    toast("这页没扫到会员/金币这类字");
                    return;
                }
                String[] it = new String[vs.size()];
                for (int i = 0; i < vs.size(); i++) {
                    it[i] = vs.get(i);
                }
                new AlertDialog.Builder(act).setTitle("点一条去内存里找它的真值").setItems(it, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface di, int k) {
                        Locate.fromString(vs.get(k));
                    }
                }).show();
            }
        }), lp(0, dp(30), 1));
        r7.addView(acc("内存里找会员值", new View.OnClickListener() {
            public void onClick(View v) {
                huntVip();
            }
        }), lp(0, dp(30), 1));
        r7.addView(btn("复制整页文字", new View.OnClickListener() {
            public void onClick(View v) {
                ArrayList<String> ts = Edit.textsOf(act.getWindow().getDecorView());
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < ts.size(); i++) {
                    sb.append(ts.get(i)).append("\n");
                }
                Io.copy(act, sb.toString());
                toast("已复制 " + ts.size() + " 条");
            }
        }), lp(0, dp(30), 1));
        body.addView(r7);

        LinearLayout r4 = row();
        r4.addView(btn("还原全部", new View.OnClickListener() {
            public void onClick(View v) {
                Edit.restoreAll();
                toast("全部还原");
                render();
            }
        }), lp(0, dp(30), 1));
        body.addView(r4);
        sec("网页内部元素");
        ArrayList<WebView> ws = Dom.views(act);
        body.addView(tv("这个界面上找到 " + ws.size() + " 个网页视图", 10, SUB));
        if (ws.isEmpty()) {
            body.addView(tv("当前界面没有 WebView。进到网页页面再回来点这个页签。", 10, WARN));
        } else {
            if (domWv == null || !ws.contains(domWv)) {
                domWv = ws.get(0);
            }
            LinearLayout w1 = row();
            w1.addView(acc("开始拾取", new View.OnClickListener() {
                public void onClick(View v) {
                    Dom.pick(domWv);
                    toast("网页里点元素，框会跟着走");
                }
            }), lp(0, dp(30), 1));
            w1.addView(btn("读取选中", new View.OnClickListener() {
                public void onClick(View v) {
                    Dom.read(domWv);
                }
            }), lp(0, dp(30), 1));
            w1.addView(btn("删除", new View.OnClickListener() {
                public void onClick(View v) {
                    Dom.remove(domWv);
                    toast("已删");
                }
            }), lp(0, dp(30), 1));
            w1.addView(btn("还原", new View.OnClickListener() {
                public void onClick(View v) {
                    Dom.restore(domWv);
                    toast("已还原");
                }
            }), lp(0, dp(30), 1));
            body.addView(w1);

            LinearLayout w2 = row();
            w2.addView(acc("改文字", new View.OnClickListener() {
                public void onClick(View v) {
                    Pick.text(act, "改显示文字", "", new Pick.Done() {
                        public void ok(String t) {
                            Dom.setText(domWv, t);
                            Dom.read(domWv);
                        }
                    });
                }
            }), lp(0, dp(30), 1));
            w2.addView(btn("改样式", new View.OnClickListener() {
                public void onClick(View v) {
                    ask("加 CSS", "例：color:red;font-size:30px;display:none", "color:red", new Done() {
                        public void ok(String t) {
                            Dom.addStyle(domWv, t);
                            Dom.read(domWv);
                        }
                    });
                }
            }), lp(0, dp(30), 1));
            w2.addView(btn("移动", new View.OnClickListener() {
                public void onClick(View v) {
                    ask("移动多少", "像素，例：20 -30", "20 -30", new Done() {
                        public void ok(String t) {
                            try {
                                String[] p = t.trim().split("\\s+");
                                Dom.move(domWv, (int) Double.parseDouble(p[0]), (int) Double.parseDouble(p[1]));
                                Dom.read(domWv);
                            } catch (Throwable e) {
                                toast("格式不对");
                            }
                        }
                    });
                }
            }), lp(0, dp(30), 1));
            w2.addView(btn("可点元素", new View.OnClickListener() {
                public void onClick(View v) {
                    Dom.list(domWv);
                }
            }), lp(0, dp(30), 1));
            body.addView(w2);

            LinearLayout w3 = row();
            w3.addView(acc("定位这个数", new View.OnClickListener() {
                public void onClick(View v) {
                    Locate.fromDom(act, domInfo);
                }
            }), lp(0, dp(30), 1));
            w3.addView(btn("这个元素改文字", new View.OnClickListener() {
                public void onClick(View v) {
                    Pick.text(act, "改显示文字", "", new Pick.Done() {
                        public void ok(String t) {
                            Dom.setText(domWv, t);
                            Dom.read(domWv);
                        }
                    });
                }
            }), lp(0, dp(30), 1));
            body.addView(w3);

            if (domInfo != null && domInfo.length() > 3) {
                TextView di = tv(Dom.pretty(domInfo), 10, SUB);
                di.setTextIsSelectable(true);
                body.addView(di);
            }
            if (domList != null && domList.length() > 3) {
                String[] items = domItems();
                body.addView(tv("页面里 " + items.length + " 个可点元素，点一下就等于点了它", 10, SUB));
                LinearLayout grid = row();
                for (int i = 0; i < items.length && i < 24; i++) {
                    final int k = i;
                    grid.addView(btn(items[i], new View.OnClickListener() {
                        public void onClick(View v) {
                            Dom.click(domWv, k);
                            toast("点了 " + k);
                        }
                    }), lp(-2, dp(26), 0));
                    if ((i + 1) % 3 == 0) {
                        body.addView(grid);
                        grid = row();
                    }
                }
                body.addView(grid);
            }
        }

        body.addView(tv("删除和隐藏只影响当前界面，切页面就没了；要长期生效用「文本」页或钩子。", 10, WARN));
    }

    static void resPage() {
        body.addView(tv("资源库：图片、模型、任何文件", 10, ACC));
        body.addView(tv("导入的文件存在应用自己的目录里，可以反复取用。", 10, SUB));
        LinearLayout r1 = row();
        r1.addView(acc("导入资源", new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);
                    i.addCategory(android.content.Intent.CATEGORY_OPENABLE);
                    i.setType("*/*");
                    act.startActivityForResult(i, 7003);
                } catch (Throwable t) {
                    toast("打不开文件选择器");
                }
            }
        }), lp(0, dp(32), 1));
        r1.addView(btn("刷新", new View.OnClickListener() {
            public void onClick(View v) {
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(r1);

        ArrayList<String> rs = Res.list();
        body.addView(tv("共 " + rs.size() + " 个资源", 10, SUB));
        for (int i = 0; i < rs.size(); i++) {
            final String line = rs.get(i);
            final String nm = Res.name(line);
            LinearLayout l = row();
            l.addView(tv(line, 10, TXT), lp(0, -2, 1));
            l.addView(btn("选用", new View.OnClickListener() {
                public void onClick(View v) {
                    if (resPick == null) {
                        resPick = inp("资源名", nm, false);
                    }
                    resPick.setText(nm);
                    toast("已选 " + nm);
                }
            }), lp(-2, dp(26), 0));
            l.addView(btn("删", new View.OnClickListener() {
                public void onClick(View v) {
                    Res.del(nm);
                    render();
                }
            }), lp(-2, dp(26), 0));
            body.addView(l);
        }

        if (resPick == null) {
            resPick = inp("资源名", "", false);
            resTarget = inp("目标绝对路径", "", false);
            resImg = inp("图片序号", "0", true);
        }
        body.addView(tv("换文件（永久生效，改前自动备份）", 10, ACC));
        LinearLayout r2 = row();
        add(r2, resTarget, lp(0, dp(32), 1));
        body.addView(r2);
        LinearLayout r3 = row();
        add(r3, resPick, lp(0, dp(32), 1));
        r3.addView(acc("替换", new View.OnClickListener() {
            public void onClick(View v) {
                final String t = resTarget.getText().toString().trim();
                final String r = resPick.getText().toString().trim();
                if (t.length() == 0 || r.length() == 0) {
                    toast("路径和资源名都要填");
                    return;
                }
                Work.run(new Runnable() {
                    public void run() {
                        final boolean ok = Res.replaceFile(t, r);
                        Work.ui(new Runnable() {
                            public void run() {
                                toast(ok ? "已替换，原文件备份成 .tyxybak" : "替换失败：路径不对或文件不存在");
                                render();
                            }
                        });
                    }
                });
            }
        }), lp(0, dp(30), 1));
        r3.addView(btn("还原", new View.OnClickListener() {
            public void onClick(View v) {
                final String t = resTarget.getText().toString().trim();
                Work.run(new Runnable() {
                    public void run() {
                        final boolean ok = Res.restoreFile(t);
                        Work.ui(new Runnable() {
                            public void run() {
                                toast(ok ? "已还原原文件" : "没有备份可还原");
                                render();
                            }
                        });
                    }
                });
            }
        }), lp(0, dp(30), 1));
        body.addView(r3);
        body.addView(tv("适用于游戏把模型/贴图放在 /sdcard/Android/data/<包名>/ 下的情况。放在 apk 里的资源用下面的 assets 方式。", 10, SUB));

        body.addView(tv("批量换同名文件", 10, ACC));
        body.addView(tv("游戏把整套贴图/模型放在一个目录里时用这个：填目录、填文件名匹配（*.png、*skin*、*）、填资源名，一次把这个目录里所有同名文件都换掉，每个都留备份。", 10, SUB));
        if (swDir == null) {
            swDir = inp("目录，如 /sdcard/Android/data/com.xx/files", "", false);
            swGlob = inp("文件名匹配", "*", false);
            swRes = inp("资源名", "", false);
        }
        body.addView(swDir);
        LinearLayout s1 = row();
        add(s1, swGlob, lp(0, dp(32), 1));
        add(s1, swRes, lp(0, dp(32), 1));
        body.addView(s1);
        LinearLayout s2 = row();
        s2.addView(acc("批量替换", new View.OnClickListener() {
            public void onClick(View v) {
                final String d = swDir.getText().toString().trim();
                final String g = swGlob.getText().toString().trim();
                final String r = swRes.getText().toString().trim();
                if (d.length() == 0 || r.length() == 0) {
                    toast("目录和资源名都要填");
                    return;
                }
                toast("正在扫目录…");
                Work.run(new Runnable() {
                    public void run() {
                        final int n = Swap.applyDir(d, g.length() == 0 ? "*" : g, r, true);
                        Work.ui(new Runnable() {
                            public void run() {
                                toast(n > 0 ? "换了 " + n + " 个文件，原文件都有备份" : "没找到可写的同名文件");
                                render();
                            }
                        });
                    }
                });
            }
        }), lp(0, dp(30), 1));
        s2.addView(btn("全部还原", new View.OnClickListener() {
            public void onClick(View v) {
                Work.run(new Runnable() {
                    public void run() {
                        final int n = Swap.restoreAll();
                        Work.ui(new Runnable() {
                            public void run() {
                                toast("还原了 " + n + " 个文件");
                                render();
                            }
                        });
                    }
                });
            }
        }), lp(0, dp(30), 1));
        body.addView(s2);

        String sl = Swap.listText();
        TextView slv = tv(sl, 10, TXT);
        slv.setTextIsSelectable(true);
        slv.setBackground(box(0xFF0A1218, 8, LINE));
        slv.setPadding(dp(8), dp(6), dp(8), dp(6));
        body.addView(slv);

        body.addView(tv("Unity 贴图热替换", 10, ACC));
        body.addView(tv("游戏用 ImageConversion.LoadImage 从字节加载贴图（热更、下载式资源）时，按贴图名换成本地图片。AssetBundle 里打包好的贴图不走这条路，那种只能整包换文件。", 10, SUB));
        if (swTex == null) {
            swTex = inp("贴图名，如 char_main_01", "", false);
        }
        body.addView(swTex);
        LinearLayout s3 = row();
        s3.addView(acc("挂上", new View.OnClickListener() {
            public void onClick(View v) {
                String n = swTex.getText().toString().trim();
                String r = resPick.getText().toString().trim();
                if (n.length() == 0 || r.length() == 0) {
                    toast("贴图名和资源名都要填");
                    return;
                }
                Swap.addTex(n, r);
                toast("已挂 " + n + " ← " + r);
                render();
            }
        }), lp(0, dp(30), 1));
        s3.addView(acc(Swap.texOn ? "替换已开" : "替换已关", new View.OnClickListener() {
            public void onClick(View v) {
                Swap.texOn = !Swap.texOn;
                render();
            }
        }), lp(0, dp(30), 1));
        body.addView(s3);
        body.addView(tv("已换 " + Swap.texHits + " 次贴图，已换 " + Swap.count() + " 个文件", 10, SUB));
        TextView txv = tv(Swap.texText(), 10, TXT);
        txv.setTextIsSelectable(true);
        txv.setBackground(box(0xFF0A1218, 8, LINE));
        txv.setPadding(dp(8), dp(6), dp(8), dp(6));
        body.addView(txv);

        body.addView(tv("挂到 assets 路径（重启应用也生效）", 10, ACC));
        LinearLayout r4 = row();
        r4.addView(acc("挂上", new View.OnClickListener() {
            public void onClick(View v) {
                String t = resTarget.getText().toString().trim();
                String r = resPick.getText().toString().trim();
                if (t.length() == 0 || r.length() == 0) {
                    toast("路径和资源名都要填");
                    return;
                }
                Res.add("A", t, r);
                toast("已挂 " + t);
                render();
            }
        }), lp(0, dp(30), 1));
        r4.addView(btn("卸下", new View.OnClickListener() {
            public void onClick(View v) {
                Res.remove("A", resTarget.getText().toString().trim());
                toast("已卸");
                render();
            }
        }), lp(0, dp(30), 1));
        body.addView(r4);

        LinearLayout r4b = row();
        r4b.addView(btn("从安装包里挑路径", new View.OnClickListener() {
            public void onClick(View v) {
                final android.content.Context c = act;
                toast("正在读安装包清单…");
                Work.run(new Runnable() {
                    public void run() {
                        final java.util.ArrayList<String> ls = Res.apkEntries(Res.apkPath(c), "", 400);
                        Work.ui(new Runnable() {
                            public void run() {
                                pickApkEntry(ls);
                            }
                        });
                    }
                }, "tyxy-apk");
            }
        }), lp(0, dp(30), 1));
        r4b.addView(btn("挑模型/贴图", new View.OnClickListener() {
            public void onClick(View v) {
                final android.content.Context c = act;
                Work.run(new Runnable() {
                    public void run() {
                        java.util.ArrayList<String> a = Res.apkEntries(Res.apkPath(c), "model", 300);
                        a.addAll(Res.apkEntries(Res.apkPath(c), "texture", 300));
                        a.addAll(Res.apkEntries(Res.apkPath(c), "skin", 200));
                        final java.util.ArrayList<String> ls = a;
                        Work.ui(new Runnable() {
                            public void run() {
                                pickApkEntry(ls);
                            }
                        });
                    }
                }, "tyxy-apk2");
            }
        }), lp(0, dp(30), 1));
        body.addView(r4b);
        body.addView(tv("挑到的路径会自动填进上面的「目标绝对路径」，再点「挂上」就是永久替换：每次启动应用都换，不用重复操作。资源得先在资源库里有同名文件。", 10, SUB));

        body.addView(tv("换网页里的图", 10, ACC));
        LinearLayout r5 = row();
        add(r5, resImg, lp(0, dp(32), 1));
        r5.addView(acc("替换这张图", new View.OnClickListener() {
            public void onClick(View v) {
                if (domWv == null) {
                    ArrayList<WebView> ws = Dom.views(act);
                    if (ws.isEmpty()) {
                        toast("当前界面没有网页");
                        return;
                    }
                    domWv = ws.get(0);
                }
                String r = resPick.getText().toString().trim();
                if (r.length() == 0) {
                    toast("先在上面「选用」一个资源");
                    return;
                }
                int i = (int) num(resImg);
                boolean ok = Res.webImg(domWv, i, r);
                toast(ok ? "换好了（刷新页面会还原）" : "资源太大或没这张图");
            }
        }), lp(0, dp(30), 1));
        body.addView(r5);

        body.addView(tv("已生效的替换", 10, ACC));
        ArrayList<String[]> ms = Res.maps();
        if (ms.isEmpty()) {
            body.addView(tv("还没有。", 10, SUB));
        }
        for (int i = 0; i < ms.size(); i++) {
            final String[] m = ms.get(i);
            LinearLayout l = row();
            l.addView(tv(("A".equals(m[0]) ? "assets " : "文件 ") + m[1] + "  ←  " + m[2], 10, TXT), lp(0, -2, 1));
            l.addView(btn("撤", new View.OnClickListener() {
                public void onClick(View v) {
                    if ("A".equals(m[0])) {
                        Res.remove("A", m[1]);
                    } else {
                        Res.restoreFile(m[1]);
                    }
                    render();
                }
            }), lp(-2, dp(26), 0));
            body.addView(l);
        }
        body.addView(tv("assets 方式靠钩 AssetManager.open，只在 Java 层读资源时生效；引擎走 native 直接 mmap 的读不到。", 10, WARN));
    }

    static void hook() {
        body.addView(tv("钩子矩阵", 10, ACC));
        body.addView(tv("共 " + Matrix.count() + " 条，成功 " + Matrix.okCount() + "，改结果型冲突 " + Matrix.conflicts() + " 处。", 10, SUB));
        TextView mv = tv(Matrix.report(), 10, TXT);
        mv.setTextIsSelectable(true);
        mv.setBackground(box(0xFF0A1218, 8, LINE));
        mv.setPadding(dp(8), dp(6), dp(8), dp(6));
        body.addView(mv);
        LinearLayout mrow = row();
        mrow.addView(btn("刷新", new View.OnClickListener() {
            public void onClick(View v) {
                render();
            }
        }), lp(0, dp(28), 1));
        mrow.addView(btn("清空登记", new View.OnClickListener() {
            public void onClick(View v) {
                Matrix.clear();
                toast("已清空，下次注入会重新登记");
                render();
            }
        }), lp(0, dp(28), 1));
        body.addView(mrow);
        ArrayList<String> ck = Matrix.keys();
        int shown = 0;
        for (int i = 0; i < ck.size() && shown < 8; i++) {
            final String k = ck.get(i);
            if (Matrix.changeUses(k) < 2) {
                continue;
            }
            shown++;
            LinearLayout cl = row();
            cl.addView(tv("冲突 " + k, 10, WARN), lp(0, -2, 1));
            cl.addView(btn("关掉一层", new View.OnClickListener() {
                public void onClick(View v) {
                    int r = Matrix.uninstallHint(k);
                    toast(r > 0 ? "已关掉这一层的开关，重启目标应用生效" : "这个来源要手动关");
                    render();
                }
            }), lp(-2, dp(26), 0));
            body.addView(cl);
        }
        body.addView(tv(Matrix.tips(), 10, SUB));

        Diy.load(act);
        body.addView(tv("自己写钩子：一行一条 类名#方法名#模式。模式 log 记参数、trace 记返回值、ret=1 改返回值、block 拦截。", 10, SUB));
        final EditText e = new EditText(act);
        hkText = e;
        e.setTextSize(10);
        e.setTextColor(TXT);
        e.setGravity(Gravity.TOP | Gravity.LEFT);
        e.setBackground(box(0xFF0A1218, 8, LINE));
        e.setPadding(dp(8), dp(6), dp(8), dp(6));
        e.setMinLines(4);
        if (hookDraft == null) {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < Diy.hooks.size(); i++) {
                b.append(Diy.hooks.get(i)).append('\n');
            }
            hookDraft = b.toString();
        }
        e.setText(hookDraft);
        body.addView(e, new LinearLayout.LayoutParams(-1, dp(110)));

        LinearLayout r = row();
        r.addView(acc("应用", new View.OnClickListener() {
            public void onClick(View v) {
                final String t = e.getText().toString();
                hookDraft = t;
                Diy.hooks.clear();
                String[] ls = t.split("\n");
                for (int i = 0; i < ls.length; i++) {
                    if (ls[i].trim().length() > 0) {
                        Diy.hooks.add(ls[i].trim());
                    }
                }
                Diy.saveHooks(act);
                toast("正在挂 " + Diy.hooks.size() + " 条");
                Work.run(new Runnable() {
                    public void run() {
                        Hook2.apply(t);
                        Work.ui(new Runnable() {
                            public void run() {
                                Panel.log("钩子完成 成功 " + Hook2.ok + " 失败 " + Hook2.bad);
                            }
                        });
                    }
                });
            }
        }), lp(0, dp(32), 1));
        r.addView(btn("日志", new View.OnClickListener() {
            public void onClick(View v) {
                render();
            }
        }), lp(0, dp(32), 1));
        r.addView(btn("清日志", new View.OnClickListener() {
            public void onClick(View v) {
                Hook2.clear();
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(r);

        body.addView(tv("常用预设", 10, ACC));
        body.addView(tv("点一条直接加进上面的规则里，再点「应用」。", 10, SUB));
        LinearLayout hp = row();
        for (int i = 0; i < Hooks.P.length; i++) {
            final int k = i;
            hp.addView(btn(Hooks.P[i][0], new View.OnClickListener() {
                public void onClick(View v) {
                    EditText t = hkText;
                    if (t == null) {
                        return;
                    }
                    String cur = t.getText().toString();
                    if (cur.length() > 0 && !cur.endsWith("\n")) {
                        cur = cur + "\n";
                    }
                    hookDraft = cur + Hooks.line(k);
                    t.setText(hookDraft);
                    t.setSelection(t.getText().length());
                    toast(Hooks.P[k][2]);
                }
            }), lp(-2, dp(28), 0));
            if ((i + 1) % 2 == 0) {
                body.addView(hp);
                hp = row();
            }
        }
        body.addView(hp);

        body.addView(tv("命中 " + Hook2.hits() + " 次 · 成功 " + Hook2.ok + " · 失败 " + Hook2.bad, 10, ACC));
        hkLog = tv(Hook2.log(), 10, SUB);
        hkLog.setTextIsSelectable(true);
        body.addView(hkLog);
        body.addView(tv("钩子按类名找类，类还没加载就失败；等游戏进到对应界面再点一次「应用」。", 10, WARN));
            sensSec();
    }

    static void tickLog() {
        if (tickOn) {
            return;
        }
        tickOn = true;
        H.postDelayed(new Runnable() {
            public void run() {
                if (!open || tab != T_HOME || homeLog == null) {
                    tickOn = false;
                    return;
                }
                try {
                    homeLog.setText(tail());
                } catch (Throwable t) {
                    Crash.note("tickLog 异常：" + t.getMessage());
                }
                H.postDelayed(this, 1500);
            }
        }, 1500);
    }

    static boolean memTick;

    static void tick() {
        if (memTick) {
            return;
        }
        memTick = true;
        H.postDelayed(new Runnable() {
            public void run() {
                try {
                    if (Mem.state == Mem.RUN) {
                        if (foot != null) {
                            foot.setText("扫描 " + Mem.progress + "%");
                        }
                        H.postDelayed(this, 400);
                    } else {
                        memTick = false;
                        if (open) {
                            render();
                        }
                    }
                } catch (Throwable t) {
                    memTick = false;
                    Crash.note("memTick 异常：" + t.getMessage());
                }
            }
        }, 400);
    }

    static void runScript() {
        if (code == null) {
            code = new EditText(act);
            code.setText(Cfg.scriptText);
        }
        String s = code.getText().toString();
        if (s.trim().length() == 0) {
            toast("脚本是空的，去脚本页写");
            tab = T_SCRIPT;
            render();
            return;
        }
        Vm.clear();
        Vm.run(s, act);
        log("运行脚本 " + s.split("\n").length + " 行");
        tab = T_SCRIPT;
        render();
    }

    static final Object[][] FN = {
            {"搜数值改值", "内存", "搜 数值 改值 结果 地址 冻结", Integer.valueOf(T_MEM)},
            {"内存搜索入门", "内存", "不会用 教程 怎么搜 未知值", Integer.valueOf(T_MEM)},
            {"锁血 无敌 秒杀", "状态", "锁血 无敌 秒杀 无cd 一键锁", Integer.valueOf(T_STATUS)},
            {"地址簿", "数据", "书签 地址簿 存档 名字", Integer.valueOf(T_BROWSE)},
            {"结构体 指针链", "数据", "结构 指针 偏移 链条", Integer.valueOf(T_TREE)},
            {"改界面文字", "编辑", "界面 控件 文字 隐藏 半透明 选中", Integer.valueOf(T_EDIT)},
            {"会员 卡密 过校验", "净化", "卡密 会员 激活 授权 校验 破解", Integer.valueOf(T_PUR)},
            {"去广告 弹窗", "净化", "广告 弹窗 关闭 弹 拦截", Integer.valueOf(T_PUR)},
            {"抓包 网络", "网络", "抓包 请求 响应 规则 弱网 断网", Integer.valueOf(T_NET)},
            {"变速 加速", "工具", "加速 变速 倍速 时间", Integer.valueOf(T_TOOL)},
            {"脚本 自动化", "脚本", "脚本 lua 自动 循环 函数", Integer.valueOf(T_SCRIPT)},
            {"录制动作 回放", "动作", "录制 回放 动作 宏", Integer.valueOf(T_AUTO)},
            {"改文件", "文件", "文件 目录 替换 读写 权限", Integer.valueOf(T_FS)},
            {"看进程", "进程", "进程 pid 线程", Integer.valueOf(T_PROC)},
            {"钩子 拦截方法", "钩子", "钩子 hook 方法 拦截 类", Integer.valueOf(T_HOOK)},
            {"预设 配置", "预设", "预设 配置 保存 一键", Integer.valueOf(T_PRE)},
            {"作用域 注入", "总览", "作用域 注入 勾选 闪退 未生效", Integer.valueOf(T_DESK)},
            {"激活 检测", "首页", "激活 框架 启动 检测 容器 root", Integer.valueOf(T_HOME)},
            {"触发 定时", "触发", "触发 条件 定时 监听", Integer.valueOf(T_TRIG)},
            {"资源 图片", "资源", "图片 素材 资源 图包", Integer.valueOf(T_RES)},
            {"文件文本编辑", "文本", "文本 txt 编辑 长文", Integer.valueOf(T_TXT)},
            {"工具 环境", "工具", "环境 root 悬浮球 常显 备份", Integer.valueOf(T_TOOL)},
            {"快照对比 找值", "内存", "快照 对比 变了 没变 存快照 第二种找法", Integer.valueOf(T_MEM)},
            {"撤销刚才改值", "内存", "撤销 撤回 改错 undo 还原", Integer.valueOf(T_MEM)},
            {"排序 去重 区间筛", "内存", "排序 去重 区间 大于 小于 引擎段 只留", Integer.valueOf(T_MEM)},
            {"读不到内存 写不进", "工具", "通道 原生 readv writev 读不到 写不进 权限", Integer.valueOf(T_TOOL)},
            {"一进就闪退", "工具", "闪退 崩溃 crash 安全模式 冲突 检测", Integer.valueOf(T_TOOL)},
            {"32 位精简库", "工具", "32位 armv7 精简 变速 不可用", Integer.valueOf(T_TOOL)},
            {"悬浮球 位置", "工具", "悬浮球 位置 常显 隐藏 拖动", Integer.valueOf(T_TOOL)},
            {"原生 自检 状态", "工具", "native so 自检 libtyxy 加载 失败", Integer.valueOf(T_TOOL)}
    };

    static void findFn() {
        final EditText e = inp("说你想干什么，比如：锁血 / 卡密 / 抓包", "", false);
        new AlertDialog.Builder(act).setTitle("找功能").setView(e)
                .setPositiveButton("找", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface di, int w) {
                        String q = e.getText().toString().trim().toLowerCase(java.util.Locale.US);
                        if (q.length() == 0) {
                            return;
                        }
                        ArrayList<String> nm = new ArrayList<String>();
                        final ArrayList<Integer> tg = new ArrayList<Integer>();
                        for (int i = 0; i < FN.length; i++) {
                            String all = (FN[i][0] + " " + FN[i][1] + " " + FN[i][2]).toLowerCase(java.util.Locale.US);
                            if (all.indexOf(q) >= 0) {
                                nm.add(FN[i][0] + "  →  " + FN[i][1]);
                                tg.add((Integer) FN[i][3]);
                            }
                        }
                        if (nm.isEmpty()) {
                            toast("没找到，换个词：内存 / 会员 / 脚本 / 弹窗");
                            return;
                        }
                        String[] arr = nm.toArray(new String[nm.size()]);
                        new AlertDialog.Builder(act).setTitle("点一个进").setItems(arr, new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d2, int k) {
                                tab = tg.get(k).intValue();
                                render();
                            }
                        }).setNegativeButton("取消", null).show();
                    }
                }).setNegativeButton("取消", null).show();
    }

    static void fnHelp() {
        final String[][] fn = {
                {"search(4, 100)", "按值搜：1字节 2短整 4整 8长整 16浮点 32双精度"},
                {"searchRange(4, 100, 200)", "搜落在区间里的值"},
                {"searchAll(100)", "六种类型一起搜，不用先猜类型"},
                {"refine(\"inc\")", "缩小范围：eq 等于 / range 区间 / inc 变大 / dec 变小 / same 没变"},
                {"count()", "当前还剩多少条结果"},
                {"get(0)", "读第 0 条现在的值"},
                {"set(0, 999)", "改第 0 条为 999"},
                {"editAll(999)", "全部改成 999"},
                {"addAll(100)", "全部加 100"},
                {"editMul(2)", "全部乘 2"},
                {"freeze(0, 999)", "把第 0 条冻结成 999"},
                {"freezeAll()", "全部冻结在当前值"},
                {"unfreeze()", "全部解冻"},
                {"addrOf(0)", "第 0 条的地址（十进制）"},
                {"hex(addrOf(0), 64)", "从那条地址开始看 64 字节"},
                {"aob(\"FF 00 ?? 12\")", "特征码搜，?? 是通配"},
                {"searchStr(\"金币\")", "搜字符串"},
                {"group(\"100;200;300\", 4, 8)", "一组值连在一起找，间距 8 字节"},
                {"vec(x, y, z, 0, 100, 1)", "坐标三件套候选，范围 0~100，步长 1"},
                {"unknown(4)", "不知道值是多少时开局"},
                {"unknownFilter(\"inc\")", "未知值筛选，跟 refine 一样"},
                {"click(540, 1200)", "点一下屏幕坐标"},
                {"swipe(500, 800, 500, 400, 300)", "滑动，最后是毫秒"},
                {"longPress(500, 800, 800)", "长按"},
                {"doubleTap(500, 800)", "双击"},
                {"multiTap(500, 800, 100, 5)", "间隔 100ms 点 5 下"},
                {"text(\"abc\")", "往焦点输入框打字"},
                {"sleep(500)", "等 500 毫秒"},
                {"sleepRand(300, 900)", "随机等 300~900 毫秒，像人"},
                {"toast(\"提示\")", "弹一句提示"},
                {"log(\"值 \" .. count())", "写进脚本日志"},
                {"uiScan(\"确定\")", "在当前界面按文字找控件"},
                {"uiClick(\"确定\")", "按文字点到那个控件"},
                {"uiList()", "把当前界面所有文字列出来"},
                {"pixel(100, 200)", "取某个点的颜色"},
                {"findColor(颜色)", "全屏找这个颜色"},
                {"capOn()", "开屏幕捕捉，找图/找色前必须先开"},
                {"imgFind(\"图名\", 24)", "在屏幕上找图，返回坐标"},
                {"imgTap(\"图名\", 24)", "找到就点"},
                {"netOut(0)", "暂停发出去的网络包"},
                {"netIn(0)", "暂停收进来的网络包"},
                {"netCap(1)", "开抓包记录"},
                {"rule(\"包名含 xxx=拒绝\")", "加一条网络规则"},
                {"weak(1)", "弱网：延迟抖动丢包"},
                {"speed(3)", "把游戏节奏加快 3 倍"},
                {"offset(10, -5)", "之后所有点击都偏这么多"},
                {"rapid(50)", "连点间隔 50ms"},
                {"macroStart()", "开始录动作"},
                {"macroStop()", "停止并保存动作"},
                {"trigRun(\"名字\")", "手动跑一条触发"},
                {"structRead(\"名字\")", "读结构体"},
                {"watch(\"类名\")", "盯住某个类的字段变化"},
                {"flowStart()", "开始画流程脚本"},
                {"budget(30)", "这个脚本最多跑 30 分钟"},
                {"stop()", "立刻结束脚本"}
        };
        String[] nm = new String[fn.length];
        for (int i = 0; i < fn.length; i++) {
            nm[i] = fn[i][0] + "   " + fn[i][1];
        }
        new AlertDialog.Builder(act).setTitle("点一条插进脚本（" + fn.length + " 个）").setItems(nm, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (code != null) {
                    code.append("\n" + fn[w][0] + "\n");
                    toast("已插入 " + fn[w][0]);
                }
            }
        }).setNegativeButton("关", null).show();
    }

    static void saveAddr() {
        try {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < Mem.count() && i < 512; i++) {
                b.append(Long.toHexString(Mem.addrAt(i))).append('@').append(Mem.typeAt(i)).append('\n');
            }
            java.io.File f = new java.io.File(Cfg.DIR, "addr.txt");
            f.getParentFile().mkdirs();
            java.io.FileOutputStream fo = new java.io.FileOutputStream(f);
            fo.write(b.toString().getBytes("UTF-8"));
            fo.close();
            toast("已存 " + Math.min(512, Mem.addr.size()) + " 个地址");
        } catch (Throwable t) {
            toast("保存失败 " + t.getMessage());
        }
    }

    static void loadAddr() {
        try {
            java.io.File f = new java.io.File(Cfg.DIR, "addr.txt");
            if (!f.exists()) {
                java.io.File old2 = new java.io.File(act.getFilesDir(), "tyxy_addr.txt");
                if (old2.exists()) {
                    f = old2;
                } else {
                    toast("还没有存档");
                    return;
                }
            }
            byte[] buf = new byte[(int) f.length()];
            java.io.FileInputStream fi = new java.io.FileInputStream(f);
            fi.read(buf);
            fi.close();
            String[] ls = new String(buf, "UTF-8").split("\n");
            Mem.addr.clear();
            Mem.vals.clear();
            Mem.typs.clear();
            for (int i = 0; i < ls.length; i++) {
                String s = ls[i].trim();
                if (s.length() == 0) {
                    continue;
                }
                int at = s.lastIndexOf('@');
                long a = Long.parseLong(s.substring(0, at), 16);
                int t = Integer.parseInt(s.substring(at + 1));
                Mem.addr.add(a);
                Mem.vals.add(Mem.peek(a, t));
                Mem.typs.add(t);
            }
            toast("载入 " + Mem.addr.size() + " 个");
            render();
        } catch (Throwable t) {
            toast("载入失败 " + t.getMessage());
        }
    }

    static void startRec() {
        if (wrap == null || act == null) {
            return;
        }
        rec = true;
        final View v = new View(act);
        v.setBackgroundColor(0x1400FF88);
        v.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View view, MotionEvent e) {
                if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                    int x = (int) e.getRawX();
                    int y = (int) e.getRawY();
                    String line = "click(" + x + ", " + y + ")";
                    Cfg.append("main.txt", line);
                    if (code != null) {
                        code.append(line + "\n");
                    }
                    if (Cfg.scriptText.length() > 0 && !Cfg.scriptText.endsWith("\n")) {
                        Cfg.scriptText = Cfg.scriptText + "\n";
                    }
                    Cfg.scriptText = Cfg.scriptText + line + "\n";
                    log("记录 " + line);
                }
                return true;
            }
        });
        wrap.addView(v, new FrameLayout.LayoutParams(-1, -1));
        recView = v;
        if (ball != null) {
            ball.bringToFront();
        }
        if (sheet != null && open) {
            sheet.bringToFront();
        }
    }

    static void stopRec() {
        rec = false;
        try {
            if (recView != null && wrap != null) {
                wrap.removeView(recView);
            }
        } catch (Throwable t) {
        }
        recView = null;
    }

    interface Done {
        void ok(String s);
    }

    static AlertDialog ASKDLG;

    static void ask(String title, String sub, String val, final Done d) {
        try {
            if (ASKDLG != null && ASKDLG.isShowing()) {
                ASKDLG.dismiss();
            }
        } catch (Throwable t0) {
        }
        LinearLayout l = col();
        l.setPadding(dp(16), dp(8), dp(16), 0);
        l.addView(tv(sub, 10, SUB));
        final EditText e = inp("", val, false);
        e.setTextSize(15);
        l.addView(e);
        try {
            ASKDLG = new AlertDialog.Builder(act)
                    .setTitle(title)
                    .setView(l)
                    .setPositiveButton("确定", new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface di, int w) {
                            d.ok(e.getText().toString());
                        }
                    })
                    .setNegativeButton("取消", null)
                    .create();
            ASKDLG.show();
        } catch (Throwable t) {
            toast("弹窗失败，改用脚本页");
        }
    }

    static double num(EditText e) {
        if (e == null) {
            return 0;
        }
        return toD(e.getText().toString());
    }

    static double toD(String s) {
        double v = parseNum(s);
        return (v != v) ? 0 : v;
    }

    static double parseNum(String s) {
        try {
            if (s == null) {
                return Double.NaN;
            }
            String t = s.trim();
            if (t.length() == 0) {
                return Double.NaN;
            }
            t = t.replace(",", "").replace("，", "").replace(" ", "").replace("＋", "+");
            t = t.replace("￥", "").replace("¥", "").replace("$", "").replace("元", "");
            if (t.toLowerCase().endsWith("k")) {
                return Double.parseDouble(t.substring(0, t.length() - 1)) * 1000;
            }
            if (t.endsWith("万") || t.endsWith("萬")) {
                return Double.parseDouble(t.substring(0, t.length() - 1)) * 10000;
            }
            if (t.endsWith("亿") || t.endsWith("億")) {
                return Double.parseDouble(t.substring(0, t.length() - 1)) * 100000000;
            }
            if (t.endsWith("%")) {
                return Double.parseDouble(t.substring(0, t.length() - 1));
            }
            if (t.startsWith("0x") || t.startsWith("0X")) {
                return (double) Long.parseLong(t.substring(2), 16);
            }
            return Double.parseDouble(t);
        } catch (Throwable t2) {
            return Double.NaN;
        }
    }

    static String httpGet(String u, String cookie) throws Throwable {
        java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(u).openConnection();
        c.setConnectTimeout(4000);
        c.setReadTimeout(6000);
        c.setRequestProperty("Accept", "application/json");
        if (cookie != null) {
            c.setRequestProperty("Cookie", cookie);
        }
        int code = c.getResponseCode();
        java.io.InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
        String body = is == null ? "" : new String(readAll(is), "UTF-8");
        String ck = c.getHeaderField("Set-Cookie");
        c.disconnect();
        return code + " " + body + (ck == null ? "" : (" [ck=" + ck.split(";")[0] + "]"));
    }

    static byte[] readAll(java.io.InputStream is) throws Throwable {
        java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
        byte[] b = new byte[8192];
        int n;
        while ((n = is.read(b)) > 0) {
            o.write(b, 0, n);
        }
        is.close();
        return o.toByteArray();
    }

    static String httpPost(String u, String body, String cookie) throws Throwable {
        java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(u).openConnection();
        c.setConnectTimeout(4000);
        c.setReadTimeout(8000);
        c.setRequestMethod("POST");
        c.setDoOutput(true);
        c.setRequestProperty("Content-Type", "application/json");
        if (cookie != null) {
            c.setRequestProperty("Cookie", cookie);
        }
        byte[] bb = body.getBytes("UTF-8");
        c.setFixedLengthStreamingMode(bb.length);
        java.io.OutputStream o = c.getOutputStream();
        o.write(bb);
        o.flush();
        o.close();
        int code = c.getResponseCode();
        java.io.InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
        String txt = is == null ? "" : new String(readAll(is), "UTF-8");
        String ck = c.getHeaderField("Set-Cookie");
        c.disconnect();
        return code + " " + txt + (ck == null ? "" : (" [ck=" + ck.split(";")[0] + "]"));
    }

    static String cut(String s, int n) {
        if (s == null) {
            return "";
        }
        return s.length() <= n ? s : s.substring(0, n) + "…";
    }

    static void aiSelfCheck() {
        if (!Bridge.on) {
            toast("先开服务再自检");
            return;
        }
        final String base = "http://127.0.0.1:" + Bridge.port();
        toast("开始自检：/ping → /login → /rpc → /status");
        Work.run(new Runnable() {
            public void run() {
                final StringBuilder sb = new StringBuilder();
                String ck = null;
                try {
                    String a = httpGet(base + "/ping", null);
                    sb.append("1. GET /ping\n").append(cut(a, 300)).append("\n\n");
                } catch (Throwable t) {
                    sb.append("1. GET /ping 失败：").append(t).append("\n\n");
                }
                try {
                    org.json.JSONObject o = new org.json.JSONObject();
                    o.put("p", Bridge.pass());
                    String b = httpPost(base + "/login", o.toString(), null);
                    int i = b.indexOf("[ck=");
                    if (i > 0) {
                        ck = b.substring(i + 4, b.indexOf(']', i));
                    }
                    sb.append("2. POST /login\n").append(cut(b, 200)).append("\n\n");
                } catch (Throwable t) {
                    sb.append("2. POST /login 失败：").append(t).append("\n\n");
                }
                try {
                    org.json.JSONObject o = new org.json.JSONObject();
                    o.put("method", "sys.info");
                    o.put("params", new org.json.JSONObject());
                    String c = httpPost(base + "/rpc", o.toString(), ck);
                    sb.append("3. POST /rpc sys.info\n").append(cut(c, 700)).append("\n\n");
                } catch (Throwable t) {
                    sb.append("3. POST /rpc 失败：").append(t).append("\n\n");
                }
                try {
                    String d = httpGet(base + "/status", ck);
                    sb.append("4. GET /status\n").append(cut(d, 700));
                } catch (Throwable t) {
                    sb.append("4. GET /status 失败：").append(t);
                }
                Work.ui(new Runnable() {
                    public void run() {
                        ask("接口自检结果", "四步全过就是通的；哪一步报错就把那段原文发我", sb.toString(), null);
                    }
                });
            }
        }, "tyxy-aichk");
    }

    static void toastUi(final String s) {
        if (act == null) {
            return;
        }
        Work.ui(new Runnable() {
            public void run() {
                toast(s);
            }
        });
    }

    public static void toast(final String s) {
        final Activity a2 = act;
        if (a2 == null) {
            return;
        }
        Work.ui(new Runnable() {
            public void run() {
                try {
                    android.widget.Toast.makeText(a2.getApplicationContext(), s, android.widget.Toast.LENGTH_SHORT).show();
                } catch (Throwable t) {
                }
            }
        });
    }

    public static void log(final String s) {
        synchronized (logs) {
            logs.append(s).append('\n');
            if (logs.length() > 4000) {
                logs.delete(0, logs.length() - 4000);
            }
        }
    }

    static String tail() {
        String s;
        synchronized (logs) {
            s = logs.toString();
        }
        String[] ls = s.split("\n");
        StringBuilder sb = new StringBuilder();
        int from = Math.max(0, ls.length - 8);
        for (int i = from; i < ls.length; i++) {
            sb.append(ls[i]).append('\n');
        }
        return sb.toString();
    }
    static boolean packTried;

    static void autoPacks() {
        if (packTried) {
            return;
        }
        packTried = true;
        if (!"1".equals(Cfg.get("packauto", "1"))) {
            return;
        }
        Work.run(new Runnable() {
            public void run() {
                try {
                    Seed.installIfNeeded();
                    Pack.seedDemo();
                    Pack.load();
                    Pack.bootAll();
                } catch (Throwable t) {
                    Crash.note("脚本集自启失败 " + t);
                }
            }
        }, "tyxy-pack");
    }

    static void packNew() {
        ask("新建脚本集", "给个英文或中文名，会建一个能跑的空白脚本集", "我的脚本集", new Done() {
            public void ok(String s) {
                String nm = s == null ? "" : s.trim();
                if (nm.length() == 0) {
                    toast("名字不能空");
                    return;
                }
                String id = Pack.newShell(nm.replace(" ", "_"));
                if (id.length() == 0) {
                    toast("建不出来，检查存储权限");
                    return;
                }
                toast("已建 " + id + "，去「文件」里改 boot.lua");
                render();
            }
        });
    }

    static void packCard(final Pack.P p) {
        LinearLayout c = col();
        c.setPadding(dp(11), dp(9), dp(11), dp(9));
        c.setBackground(box(0xFF0F1720, 12, 0x1AFFFFFF));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
        clp.bottomMargin = dp(8);

        LinearLayout h = row();
        TextView nm = tv(p.name + "  " + p.ver, 12, TXT);
        nm.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        h.addView(nm, lp(0, -2, 1));
        final boolean onNow = "1".equals(Cfg.get("pack_on_" + p.id, "0"));
        h.addView(tv(onNow ? "启用中" : "未启用", 10, onNow ? ACC : SUB), lp(-2, -2, 0));
        c.addView(h);

        c.addView(tv("作者 " + p.author + (p.desc.length() > 0 ? ("　" + p.desc) : ""), 10, SUB));

        LinearLayout b1 = row();
        b1.addView(btn("启动", new View.OnClickListener() {
            public void onClick(View v) {
                final String r = Pack.boot(p.id);
                toast(r);
            }
        }), lp(0, dp(30), 1));
        b1.addView(btn(onNow ? "停用" : "启用", new View.OnClickListener() {
            public void onClick(View v) {
                boolean b = Pack.toggle(p.id);
                toast(b ? "已启用，启动脚本已跑" : "已停用");
                render();
            }
        }), lp(0, dp(30), 1));
        b1.addView(btn("文件", new View.OnClickListener() {
            public void onClick(View v) {
                packFiles(p);
            }
        }), lp(0, dp(30), 1));
        b1.addView(btn("导出", new View.OnClickListener() {
            public void onClick(View v) {
                final ArrayList<String> one = new ArrayList<String>();
                one.add(p.id);
                Work.run(new Runnable() {
                    public void run() {
                        String path = "";
                        String err = "";
                        try {
                            path = Pack.exportPacks(p.name, one);
                        } catch (Throwable t) {
                            err = t.getMessage() == null ? t.toString() : t.getMessage();
                        }
                        final String fp = path;
                        final String fe = err;
                        Work.ui(new Runnable() {
                            public void run() {
                                if (fp.length() == 0) {
                                    info("导出失败", fe);
                                } else {
                                    Io.copy(act, fp);
                                    info("导出好了", fp + "\n\n路径已复制。把这个 zip 给别人，他导入就装好。");
                                }
                            }
                        });
                    }
                });
            }
        }), lp(0, dp(30), 1));
        c.addView(b1);

        LinearLayout b2 = row();
        b2.addView(btn("打包", new View.OnClickListener() {
            public void onClick(View v) {
                packBuild(p);
            }
        }), lp(0, dp(28), 1));
        b2.addView(btn("详情", new View.OnClickListener() {
            public void onClick(View v) {
                info(p.name, Pack.info(p.id));
            }
        }), lp(0, dp(28), 1));
        b2.addView(btn("跑 init", new View.OnClickListener() {
            public void onClick(View v) {
                toast(Pack.run(p.id, p.init));
            }
        }), lp(0, dp(28), 1));
        b2.addView(btn("删", new View.OnClickListener() {
            public void onClick(View v) {
                new AlertDialog.Builder(act)
                        .setTitle("删掉 " + p.name + "？")
                        .setMessage("整个文件夹一起删，删了找不回。")
                        .setPositiveButton("删", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int w) {
                                Pack.delete(p.id);
                                render();
                            }
                        })
                        .setNegativeButton("留着", null)
                        .show();
            }
        }), lp(0, dp(28), 1));
        c.addView(b2);
        body.addView(c, clp);
    }

    static android.widget.Switch sw(boolean on, android.widget.CompoundButton.OnCheckedChangeListener l) {
        android.widget.Switch s = new android.widget.Switch(act);
        s.setChecked(on);
        s.setTextColor(TXT);
        s.setOnCheckedChangeListener(l);
        return s;
    }

    static AlertDialog PACKDLG;

    static void packFiles(final Pack.P p) {
        LinearLayout l = col();
        l.setPadding(dp(12), dp(8), dp(12), dp(4));
        String ls = Pack.listFiles(p.id);
        if (ls.length() == 0) {
            l.addView(tv("这个脚本集是空的", 10, SUB));
        } else {
            ScrollView sv = new ScrollView(act);
            LinearLayout inn = col();
            String[] rows = ls.split("\n");
            for (int i = 0; i < rows.length; i++) {
                final String line = rows[i];
                if (!line.startsWith("    ")) {
                    inn.addView(tv(line, 10, SUB));
                    continue;
                }
                String rel = line.substring(4);
                int sp = rel.indexOf("  ");
                if (sp > 0) {
                    rel = rel.substring(0, sp);
                }
                final String fr = rel;
                boolean lua = fr.endsWith(".lua") || fr.endsWith(".json") || fr.endsWith(".txt") || fr.endsWith(".md");
                if (lua) {
                    inn.addView(btn(fr, new View.OnClickListener() {
                        public void onClick(View v) {
                            try {
                                if (PACKDLG != null) {
                                    PACKDLG.dismiss();
                                }
                            } catch (Throwable t) {
                            }
                            packEdit(p, fr);
                        }
                    }), lp(-1, dp(30), 0));
                } else {
                    inn.addView(tv("    " + fr, 10, TXT));
                }
            }
            sv.addView(inn, new LinearLayout.LayoutParams(-1, -2));
            l.addView(sv, new LinearLayout.LayoutParams(-1, dp(340)));
        }
        PACKDLG = new AlertDialog.Builder(act)
                .setTitle(p.name + " 的文件")
                .setView(l)
                .setPositiveButton("关", null)
                .setNeutralButton("复制目录", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        Io.copy(act, Pack.dirOf(p.id));
                        toast("路径已复制");
                    }
                })
                .create();
        PACKDLG.show();
    }

    static void packEdit(final Pack.P p, final String rel) {
        String abs = Pack.dirOf(p.id) + "/" + rel;
        final String old = Pack.readFile(abs);
        LinearLayout l = col();
        l.setPadding(dp(12), dp(8), dp(12), dp(4));
        l.addView(tv(rel, 10, SUB));
        final EditText e = inp("", old, false);
        e.setTextSize(11);
        e.setGravity(Gravity.TOP | Gravity.LEFT);
        e.setSingleLine(false);
        e.setMinLines(8);
        e.setMaxLines(16);
        ScrollView sv = new ScrollView(act);
        sv.addView(e, new LinearLayout.LayoutParams(-1, -2));
        l.addView(sv, new LinearLayout.LayoutParams(-1, dp(320)));
        new AlertDialog.Builder(act)
                .setTitle("编辑脚本")
                .setView(l)
                .setPositiveButton("保存", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        Pack.writeFile(Pack.dirOf(p.id) + "/" + rel, e.getText().toString());
                        toast("已保存 " + rel);
                    }
                })
                .setNeutralButton("跑一下", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        Pack.writeFile(Pack.dirOf(p.id) + "/" + rel, e.getText().toString());
                        toast(Pack.run(p.id, rel));
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }


    static byte[] packIcon;
    static boolean packBusy;
    static AlertDialog PACKBLD;

    static byte[] iconBytes(File f) {
        if (f == null || !f.isFile()) {
            return null;
        }
        try {
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            byte[] b = new byte[8192];
            int n;
            while ((n = in.read(b)) > 0) {
                bo.write(b, 0, n);
            }
            in.close();
            return bo.toByteArray();
        } catch (Throwable t) {
            return null;
        }
    }

    static byte[] packIconOf(Pack.P p) {
        if (p == null || p.dir == null) {
            return null;
        }
        byte[] b = null;
        if (p.icon != null && p.icon.length() > 0) {
            b = iconBytes(new File(p.dir, p.icon));
        }
        if (b == null) {
            b = iconBytes(new File(p.dir, "icon.png"));
        }
        if (b == null) {
            b = iconBytes(new File(p.dir, "icon.jpg"));
        }
        return b;
    }

    static void packBuild(final Pack.P p) {
        packIcon = packIconOf(p);
        LinearLayout l = col();
        l.setPadding(dp(14), dp(6), dp(14), dp(4));
        l.addView(tv("打包成一个独立应用：装上去就是它自己的图标和名字，进去直接跑这套脚本，不显示原来的球。", 10, SUB));
        l.addView(tv("图标会自动裁成方形圆角，不放就用现在的。", 10, SUB));

        l.addView(tv("应用名字", 10, TXT));
        final EditText eName = inp("名字", p.name, false);
        l.addView(eName);

        l.addView(tv("包名（每个独立应用不能重）", 10, TXT));
        final EditText ePkg = inp("包名", Packer.defaultPkg(p.id), false);
        l.addView(ePkg);

        LinearLayout rv = row();
        final EditText eVer = inp("版本名", p.ver == null || p.ver.length() == 0 ? "1.0" : p.ver, false);
        final EditText eCode = inp("版本号", "1", false);
        rv.addView(eVer, lp(0, -2, 1));
        rv.addView(eCode, lp(0, -2, 1));
        l.addView(rv);

        final boolean hideDef = "1".equals(Cfg.get("hidehost", "0"));
        final boolean[] hid = new boolean[]{hideDef};
        l.addView(btn(packIcon == null ? "选一张图标（不选就用脚本集自带的，也没有就用模块图标）" : "已用脚本集图标，点这里换一张", new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);
                    i.addCategory(android.content.Intent.CATEGORY_OPENABLE);
                    i.setType("image/*");
                    act.startActivityForResult(i, 7005);
                } catch (Throwable t) {
                    toast("打不开图库");
                }
            }
        }), lp(-1, dp(32), 0));

        final TextView hb = btn(hid[0] ? "隐藏原悬浮球：开" : "隐藏原悬浮球：关", null);
        hb.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                hid[0] = !hid[0];
                hb.setText(hid[0] ? "隐藏原悬浮球：开" : "隐藏原悬浮球：关");
            }
        });
        l.addView(hb, lp(-1, dp(30), 0));

        ScrollView sv = new ScrollView(act);
        sv.addView(l, new LinearLayout.LayoutParams(-1, -2));
        PACKBLD = new AlertDialog.Builder(act)
                .setTitle("打包 " + p.name)
                .setView(sv)
                .setPositiveButton("开始打包", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        final String nm = eName.getText().toString().trim();
                        final String pk = ePkg.getText().toString().trim();
                        final String vn = eVer.getText().toString().trim();
                        int vc = (int) toD(eCode.getText().toString());
                        if (nm.length() == 0 || pk.length() < 4) {
                            toast("名字和包名要填");
                            return;
                        }
                        if (vc <= 0) {
                            vc = 1;
                        }
                        doPack(p, nm, pk, vc, vn, hid[0]);
                    }
                })
                .setNegativeButton("取消", null)
                .create();
        PACKBLD.show();
    }

    static void doPack(final Pack.P p, final String name, final String pkg, final int vc, final String vn, final boolean hide) {
        if (packBusy) {
            toast("正在打包，等一下");
            return;
        }
        String ck = Packer.checkText(p.id, name, pkg);
        Rec.add("[打包] 自检：" + (ck.indexOf("[不行]") >= 0 ? "有项不过" : "全过"));
        if (ck.indexOf("[不行]") >= 0) {
            info("打包前自检没过", ck + "\n\n把上面标「不行」的项修好再打。想看我刚才跑过的步骤，去总览 → 运行日志。");
            return;
        }
        packBusy = true;
        toast("打包中，几十秒");
        final byte[] icon = packIcon;
        Work.run(new Runnable() {
            public void run() {
                String res;
                Throwable err = null;
                try {
                    res = Packer.build(p.id, name, pkg, vc, vn, icon, hide);
                } catch (Throwable t) {
                    res = null;
                    err = t;
                }
                final String fr = res;
                final Throwable fe = err;
                Work.ui(new Runnable() {
                    public void run() {
                        packBusy = false;
                        if (fr == null) {
                            info("打包失败", Packer.report(fe));
                        } else {
                            info("打包好了", fr + "\n\n去文件管理器点它安装。装之前先卸载同包名的旧版本，签名相同可以直接覆盖。");
                        }
                    }
                });
            }
        }, "tyxy-pack-build");
    }

    static void packPage() {
        body.addView(tv("脚本集 = 一个文件夹一套功能。里面有启动脚本，能自己开窗口、调模块全部能力，脚本之间能互相调用。", 10, SUB));
        body.addView(tv("最少两个文件：manifest.json（名称 / 版本 / 作者 / 入口）+ boot.lua。再加 init.lua、res/ 和其它 .lua 都行。", 10, SUB));
        body.addView(tv("一个 zip 里塞好几个脚本集文件夹，导入时一次全装好；每个集的 init.lua 装完自动跑一次，用来写默认配置。", 10, SUB));

        LinearLayout pr1 = row();
        pr1.addView(acc("导入 zip", new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);
                    i.addCategory(android.content.Intent.CATEGORY_OPENABLE);
                    i.setType("*/*");
                    act.startActivityForResult(i, 7004);
                } catch (Throwable t) {
                    toast("打不开文件选择器");
                }
            }
        }), lp(0, dp(32), 1));
        pr1.addView(btn("新建空白", new View.OnClickListener() {
            public void onClick(View v) {
                packNew();
            }
        }), lp(0, dp(32), 1));
        pr1.addView(btn("刷新", new View.OnClickListener() {
            public void onClick(View v) {
                Pack.load();
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(pr1);

        LinearLayout pr2 = row();
        pr2.addView(btn("全部启用", new View.OnClickListener() {
            public void onClick(View v) {
                Pack.enableAll(true);
                toast("都启用了，启动脚本已跑");
                render();
            }
        }), lp(0, dp(30), 1));
        pr2.addView(btn("全部停用", new View.OnClickListener() {
            public void onClick(View v) {
                Pack.enableAll(false);
                toast("都停用了");
                render();
            }
        }), lp(0, dp(30), 1));
        pr2.addView(btn("关所有窗口", new View.OnClickListener() {
            public void onClick(View v) {
                Win.closeAll();
                toast("脚本窗口都关了");
            }
        }), lp(0, dp(30), 1));
        body.addView(pr2);

        LinearLayout pr2b = row();
        pr2b.addView(btn("导出合集（全部）", new View.OnClickListener() {
            public void onClick(View v) {
                Work.run(new Runnable() {
                    public void run() {
                        String path = "";
                        String err = "";
                        try {
                            path = Pack.exportPacks("TYXY-合集-" + Pack.LIST.size(), null);
                        } catch (Throwable t) {
                            err = t.getMessage() == null ? t.toString() : t.getMessage();
                        }
                        final String fp = path;
                        final String fe = err;
                        Work.ui(new Runnable() {
                            public void run() {
                                if (fp.length() == 0) {
                                    info("导出失败", fe.length() == 0 ? "一个脚本集都没有" : fe);
                                } else {
                                    Io.copy(act, fp);
                                    info("合集导出好了", fp + "\n\n一个 zip 里装着全部脚本集，别人导入会一次装好，初始化脚本自动跑。路径已复制。");
                                }
                            }
                        });
                    }
                });
            }
        }), lp(0, dp(30), 1));
        pr2b.addView(btn("导出目录", new View.OnClickListener() {
            public void onClick(View v) {
                String d = Packer.outDir();
                Io.copy(act, d);
                toast("已复制：" + d);
            }
        }), lp(0, dp(30), 1));
        body.addView(pr2b);

        final boolean pa = "1".equals(Cfg.get("packauto", "1"));
        LinearLayout pr3 = row();
        pr3.addView(tv("进应用自动跑启用的脚本集", 10, TXT), lp(0, -2, 1));
        pr3.addView(btn(pa ? "开" : "关", new View.OnClickListener() {
            public void onClick(View v) {
                boolean n = !"1".equals(Cfg.get("packauto", "1"));
                Cfg.put("packauto", n ? "1" : "0");
                toast(n ? "下次进应用自动跑" : "改成手动了");
                render();
            }
        }), lp(-2, dp(28), 0));
        body.addView(pr3);

        LinearLayout dr = row();
        dr.addView(tv("目录 " + Pack.root().getAbsolutePath(), 8, SUB), lp(0, -2, 1));
        dr.addView(btn("复制", new View.OnClickListener() {
            public void onClick(View v) {
                Io.copy(act, Pack.root().getAbsolutePath());
                toast("路径已复制");
            }
        }), lp(-2, dp(26), 0));
        body.addView(dr);

        sec("装好的脚本集");
        Pack.load();
        if (Pack.LIST.isEmpty()) {
            body.addView(tv("还没有。点「导入 zip」拿现成的，或「新建空白」自己写一个。", 10, SUB));
        }
        for (int i = 0; i < Pack.LIST.size(); i++) {
            packCard(Pack.LIST.get(i));
        }

        sec("独立运行模式");
        final boolean hs = Seed.hidden();
        LinearLayout pr4 = row();
        pr4.addView(tv("在别的应用里不显示原来的球，只跑脚本自己的窗口", 10, TXT), lp(0, -2, 1));
        pr4.addView(sw(hs, new android.widget.CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(android.widget.CompoundButton b, boolean v) {
                if (v) {
                    Cfg.put("hidehost", "1");
                    toast("下次进目标应用不再显示球");
                } else {
                    Seed.showHost();
                    toast("球会正常显示");
                }
                render();
            }
        }), lp(-2, dp(32), 0));
        body.addView(pr4);

        sec("终端 · 输出与命令");
        body.addView(tv("脚本的 log / print 都在这里实时显示；下面输入一行命令点「发送」直接交给脚本解释器执行，ask() 会弹窗找你填路径或参数。", 10, SUB));

        termSv = new ScrollView(act);
        termLog = tv(Vm.log(), 9, SUB);
        termLog.setTextIsSelectable(true);
        termSv.addView(termLog, new LinearLayout.LayoutParams(-1, -2));
        termSv.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View v, MotionEvent e) {
                int a = e.getAction();
                if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_MOVE) {
                    termTouch = true;
                    termManual = true;
                } else {
                    termTouch = false;
                }
                return false;
            }
        });
        termSv.setOnScrollChangeListener(new ScrollView.OnScrollChangeListener() {
            public void onScrollChange(View v, int x, int y, int oldX, int oldY) {
                ScrollView sv = (ScrollView) v;
                if (sv.getChildCount() == 0) {
                    return;
                }
                int content = sv.getChildAt(0).getHeight();
                int gap = content - y - sv.getHeight();
                boolean atBottom = gap <= dp(24);
                termFollow = atBottom;
                if (atBottom) {
                    termManual = false;
                }
            }
        });
        body.addView(termSv, new LinearLayout.LayoutParams(-1, dp(150)));

        LinearLayout ti = row();
        termIn = inp("命令，例如 packList()", "", false);
        ti.addView(termIn, lp(0, dp(32), 1));
        ti.addView(acc("发送", new View.OnClickListener() {
            public void onClick(View v) {
                sendTerm();
            }
        }), lp(-2, dp(32), 0));
        body.addView(ti);

        LinearLayout tc = row();
        tc.addView(btn("清日志", new View.OnClickListener() {
            public void onClick(View v) {
                Vm.clear();
                if (termLog != null) {
                    termLog.setText("");
                }
            }
        }), lp(0, dp(28), 1));
        tc.addView(btn("复制日志", new View.OnClickListener() {
            public void onClick(View v) {
                Io.copy(act, Vm.log());
                toast("日志已复制");
            }
        }), lp(0, dp(28), 1));
        tc.addView(btn("停止脚本", new View.OnClickListener() {
            public void onClick(View v) {
                Vm.stop = true;
                Win.closeAll();
                toast("已停止");
            }
        }), lp(0, dp(28), 1));
        body.addView(tc);
        termTick();

        sec("脚本能用的窗口函数");
        body.addView(tv("w = win(\"标题\", 240) 建窗；winText(w, \"字\")；winBtn(w, \"按钮\", \"要执行的代码\")；winSlider(w, \"名字\", 最小, 最大, 当前, \"代码\")；winSwitch(w, \"名字\", true, \"代码\")；winShow(w) / winHide(w) / winClose(w)；winClear(w)。回调里 V 是当前值，W 是窗口号。", 10, SUB));
    }

}
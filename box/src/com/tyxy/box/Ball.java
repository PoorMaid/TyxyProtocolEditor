package com.tyxy.box;

import android.animation.ValueAnimator;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;

public class Ball extends Service {

    static final int NID = 2101;
    static final String CH = "lizard_ball";
    static volatile boolean front = false;
    static volatile boolean running = false;

    static void setFront(boolean b) {
        front = b;
    }

    SharedPreferences sp;
    WindowManager wm;
    FrameLayout ball;
    LinearLayout panel;
    WindowManager.LayoutParams blp;
    WindowManager.LayoutParams plp;
    LinearLayout listBox;
    TextView panelTitle;
    Handler h = new Handler(Looper.getMainLooper());
    HashMap<String, Drawable> icons = new HashMap<String, Drawable>();
    java.util.HashSet<Integer> exSpace = new java.util.HashSet<Integer>();
    int acc = 0xFF35D6A4;
    int acc2 = 0xFF1BA37C;
    int accl = 0xFF7FE6C4;
    int bgc = 0xFF08120F;
    int cardc = 0xFF16281F;
    int txtc = 0xFFEAF7F2;
    int subc = 0xFF87A99C;

    static int mixc(int a, int b, float k) {
        int r = (int) (android.graphics.Color.red(a) * k + android.graphics.Color.red(b) * (1 - k));
        int g = (int) (android.graphics.Color.green(a) * k + android.graphics.Color.green(b) * (1 - k));
        int bl = (int) (android.graphics.Color.blue(a) * k + android.graphics.Color.blue(b) * (1 - k));
        return android.graphics.Color.rgb(r, g, bl);
    }
    long downAt = 0;
    boolean panelOn = false;

    public IBinder onBind(Intent i) {
        return null;
    }

    public void onCreate() {
        super.onCreate();
        sp = getSharedPreferences("box", 0);
        acc = sp.getInt("ac", 0xFF35D6A4);
        acc2 = sp.getInt("ac2", 0xFF1BA37C);
        accl = sp.getInt("acl", 0);
        if (accl == 0) {
            accl = acc;
        }
        bgc = mixc(acc, 0xFF000000, 0.06f);
        cardc = mixc(acc, 0xFF000000, 0.085f);
        txtc = mixc(acc, 0xFFFFFFFF, 0.12f);
        subc = mixc(acc, 0xFFFFFFFF, 0.42f);
        if (!overlayOk()) {
            toast("没有悬浮窗权限，悬浮球开不起来");
            sp.edit().putBoolean("ball", false).commit();
            stopSelf();
            return;
        }
        try {
            foreground();
            Bb.init(getApplicationContext());
            wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
            makeBall();
            stamp();
            running = true;
            log("ball on");
        } catch (Throwable t) {
            log("ball create fail " + t);
            stopSelf();
        }
    }

    public int onStartCommand(Intent i, int f, int s) {
        return START_STICKY;
    }

    public void onDestroy() {
        try {
            if (panel != null) {
                wm.removeView(panel);
            }
        } catch (Throwable t) {
        }
        try {
            if (ball != null) {
                wm.removeView(ball);
            }
        } catch (Throwable t) {
        }
        ball = null;
        panel = null;
        running = false;
        log("ball off");
        super.onDestroy();
    }

    public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        try {
            clampBall(true);
            if (panelOn) {
                hidePanel();
            }
        } catch (Throwable t) {
        }
    }

    void foreground() {
        try {
            Intent it = new Intent(this, Box.class);
            it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            PendingIntent pi = PendingIntent.getActivity(this, 9, it, PendingIntent.FLAG_UPDATE_CURRENT);
            Notification.Builder b;
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
                NotificationChannel ch = new NotificationChannel(CH, "悬浮球", NotificationManager.IMPORTANCE_LOW);
                ch.setShowBadge(false);
                nm.createNotificationChannel(ch);
                b = new Notification.Builder(this, CH);
            } else {
                b = new Notification.Builder(this);
            }
            int id = getResources().getIdentifier("ic_launcher", "mipmap", getPackageName());
            if (id == 0) {
                id = android.R.drawable.sym_def_app_icon;
            }
            b.setSmallIcon(id).setContentTitle("蜥蜴悬浮球").setContentText("点按展开快捷面板，双击回容器")
                    .setContentIntent(pi).setOngoing(true);
            if (Build.VERSION.SDK_INT >= 16) {
                b.setPriority(Notification.PRIORITY_LOW);
            }
            startForeground(NID, b.build());
        } catch (Throwable t) {
            log("fg fail " + t);
        }
    }

    boolean overlayOk() {
        try {
            if (Build.VERSION.SDK_INT >= 23) {
                return Settings.canDrawOverlays(this);
            }
            return true;
        } catch (Throwable t) {
            return true;
        }
    }

    int dp(float v) {
        return (int) (getResources().getDisplayMetrics().density * v + 0.5f);
    }

    int[] screen() {
        int[] a = new int[2];
        try {
            DisplayMetrics dm = new DisplayMetrics();
            wm.getDefaultDisplay().getMetrics(dm);
            a[0] = dm.widthPixels;
            a[1] = dm.heightPixels;
        } catch (Throwable t) {
            a[0] = dp(360);
            a[1] = dp(640);
        }
        return a;
    }

    int type() {
        if (Build.VERSION.SDK_INT >= 26) {
            return WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        }
        return WindowManager.LayoutParams.TYPE_PHONE;
    }

    GradientDrawable gd(int c1, int c2, float r) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{c1, c2});
        d.setCornerRadius(dp(r));
        return d;
    }

    GradientDrawable solid(int c, float r) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(c);
        d.setCornerRadius(dp(r));
        return d;
    }

    Drawable rip(int c, float r) {
        return new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), solid(c, r), null);
    }

    TextView tx(String s, int c, float sz) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(c);
        t.setTextSize(sz);
        return t;
    }

    void makeBall() {
        ball = new FrameLayout(this);
        ImageView iv = new ImageView(this);
        int id = getResources().getIdentifier("ic_launcher", "mipmap", getPackageName());
        if (id != 0) {
            iv.setImageResource(id);
        }
        ball.addView(iv, new FrameLayout.LayoutParams(-1, -1));
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColors(new int[]{acc, acc2});
        bg.setGradientType(GradientDrawable.LINEAR_GRADIENT);
        bg.setOrientation(GradientDrawable.Orientation.TL_BR);
        ball.setBackground(bg);
        ball.setPadding(dp(2), dp(2), dp(2), dp(2));
        try {
            ball.setElevation(dp(6));
        } catch (Throwable t) {
        }

        int bs = sp.getInt("bsize", 46);
        int[] s = screen();
        blp = new WindowManager.LayoutParams(dp(bs), dp(bs), type(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, PixelFormat.TRANSLUCENT);
        blp.gravity = Gravity.TOP | Gravity.START;
        blp.x = sp.getInt("bx", s[0] - dp(60));
        blp.y = sp.getInt("by", s[1] / 3);
        blp.x = Math.max(0, Math.min(blp.x, s[0] - dp(46)));
        blp.y = Math.max(0, Math.min(blp.y, s[1] - dp(80)));

        ball.setOnTouchListener(new View.OnTouchListener() {
            float sx, sy;
            int ox, oy;
            boolean moved;

            public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    sx = e.getRawX();
                    sy = e.getRawY();
                    ox = blp.x;
                    oy = blp.y;
                    moved = false;
                    downAt = System.currentTimeMillis();
                    v.animate().scaleX(1.08f).scaleY(1.08f).setDuration(90).start();
                    return true;
                }
                if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    float dx = e.getRawX() - sx;
                    float dy = e.getRawY() - sy;
                    if (Math.abs(dx) > dp(6) || Math.abs(dy) > dp(6)) {
                        moved = true;
                        if (panelOn) {
                            hidePanel();
                        }
                    }
                    if (moved) {
                        int[] s2 = screen();
                        blp.x = Math.max(0, Math.min((int) (ox + dx), s2[0] - ball.getWidth()));
                        blp.y = Math.max(0, Math.min((int) (oy + dy), s2[1] - ball.getHeight()));
                        try {
                            wm.updateViewLayout(ball, blp);
                        } catch (Throwable t) {
                        }
                    }
                    return true;
                }
                v.animate().scaleX(1f).scaleY(1f).setDuration(110).start();
                if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
                    if (!moved) {
                        if (System.currentTimeMillis() - downAt > 420) {
                            hidePanel();
                            try {
                                v.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
                            } catch (Throwable t) {
                            }
                            openBox();
                        } else {
                            togglePanel();
                        }
                    } else {
                        snap();
                    }
                }
                return true;
            }
        });
        try {
            wm.addView(ball, blp);
        } catch (Throwable t) {
            log("ball add fail " + t);
            stopSelf();
        }
    }

    void stamp() {
        h.postDelayed(new Runnable() {
            public void run() {
                if (ball == null) {
                    return;
                }
                ball.setAlpha(front ? 0.45f : 1f);
                h.postDelayed(this, 500);
            }
        }, 500);
    }

    void tap() {
        togglePanel();
    }

    void snap() {
        final int[] s = screen();
        final int to = blp.x + ball.getWidth() / 2 < s[0] / 2 ? dp(6) : s[0] - ball.getWidth() - dp(6);
        ValueAnimator va = ValueAnimator.ofInt(blp.x, to);
        va.setDuration(180);
        va.setInterpolator(new DecelerateInterpolator());
        va.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator a) {
                blp.x = ((Integer) a.getAnimatedValue()).intValue();
                try {
                    wm.updateViewLayout(ball, blp);
                } catch (Throwable t) {
                }
            }
        });
        va.addListener(new android.animation.AnimatorListenerAdapter() {
            public void onAnimationEnd(android.animation.Animator a) {
                sp.edit().putInt("bx", blp.x).putInt("by", blp.y).commit();
            }
        });
        va.start();
    }

    void clampBall(boolean save) {
        if (ball == null) {
            return;
        }
        int[] s = screen();
        blp.x = Math.max(0, Math.min(blp.x, s[0] - ball.getWidth()));
        blp.y = Math.max(0, Math.min(blp.y, s[1] - dp(60)));
        try {
            wm.updateViewLayout(ball, blp);
        } catch (Throwable t) {
        }
        if (save) {
            sp.edit().putInt("bx", blp.x).putInt("by", blp.y).commit();
        }
    }

    void togglePanel() {
        if (panelOn) {
            hidePanel();
        } else {
            showPanel();
        }
    }

    void hidePanel() {
        panelOn = false;
        if (panel == null) {
            return;
        }
        final LinearLayout p = panel;
        p.animate().alpha(0f).scaleX(0.86f).scaleY(0.86f).setDuration(130)
                .setInterpolator(new DecelerateInterpolator()).withEndAction(new Runnable() {
            public void run() {
                try {
                    if (panel == p) {
                        wm.removeView(p);
                    }
                } catch (Throwable t) {
                }
                if (panel == p) {
                    panel = null;
                }
            }
        }).start();
    }

    void showPanel() {
        try {
            panel = buildPanel();
            int[] s = screen();
            plp = new WindowManager.LayoutParams(-2, -2, type(),
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                    PixelFormat.TRANSLUCENT);
            plp.gravity = Gravity.TOP | Gravity.START;
            int pw = dp(292);
            if (pw > s[0] - dp(20)) {
                pw = s[0] - dp(20);
            }
            plp.width = pw;
            boolean left = blp.x + ball.getWidth() / 2 < s[0] / 2;
            plp.x = left ? blp.x + ball.getWidth() + dp(6) : blp.x - pw - dp(6);
            plp.x = Math.max(dp(6), Math.min(plp.x, s[0] - pw - dp(6)));
            plp.y = Math.max(dp(10), Math.min(blp.y, s[1] - dp(320)));
            panel.setAlpha(0f);
            panel.setScaleX(0.86f);
            panel.setScaleY(0.86f);
            panel.setPivotX(left ? 0f : pw);
            panel.setPivotY(0f);
            wm.addView(panel, plp);
            panelOn = true;
            panel.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(170)
                    .setInterpolator(new DecelerateInterpolator()).start();
            h.post(new Runnable() {
                public void run() {
                    if (panel == null) {
                        return;
                    }
                    int[] s2 = screen();
                    int ph = panel.getHeight();
                    if (ph > 0) {
                        int ny = Math.max(dp(10), Math.min(plp.y, s2[1] - ph - dp(10)));
                        if (ny != plp.y) {
                            plp.y = ny;
                            try {
                                wm.updateViewLayout(panel, plp);
                            } catch (Throwable t) {
                            }
                        }
                    }
                }
            });
        } catch (Throwable t) {
            log("panel fail " + t);
        }
    }

    LinearLayout buildPanel() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(gd(0xF2000000 | cardc, 0xF2000000 | bgc, 20));
        root.setPadding(dp(12), dp(10), dp(12), dp(10));
        try {
            root.setElevation(dp(12));
        } catch (Throwable t) {
        }

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        panelTitle = tx("快捷面板", txtc, 13);
        head.addView(panelTitle, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView close = tx("收起", subc, 11);
        close.setPadding(dp(8), dp(4), dp(8), dp(4));
        close.setBackground(rip(cardc, 9));
        close.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                hidePanel();
            }
        });
        head.addView(close);
        root.addView(head);

        TextView cfg = tx("修改器设置 ›", accl, 11);
        cfg.setPadding(dp(6), dp(6), dp(6), dp(6));
        cfg.setBackground(rip(cardc, 10));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
        clp.setMargins(0, dp(6), 0, 0);
        cfg.setLayoutParams(clp);
        cfg.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                hidePanel();
                openBox(2);
            }
        });
        root.addView(cfg);

        TextView k32 = tx("32 位容器 ›", accl, 11);
        k32.setPadding(dp(6), dp(6), dp(6), dp(6));
        k32.setBackground(rip(cardc, 10));
        LinearLayout.LayoutParams klp = new LinearLayout.LayoutParams(-1, -2);
        klp.setMargins(0, dp(4), 0, 0);
        k32.setLayoutParams(klp);
        k32.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                hidePanel();
                try {
                    Intent i = new Intent();
                    i.setClassName("top.niunaijun.blackboxa32", "com.tyxy.box32.K32");
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                } catch (Throwable t) {
                    toast("还没装 32 位容器，回修改器里装一下");
                }
            }
        });
        root.addView(k32);

        ScrollView sc = new ScrollView(this);
        sc.setVerticalScrollBarEnabled(false);
        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        listBox.setPadding(0, dp(4), 0, dp(4));
        sc.addView(listBox);
        int[] ssm = screen();
        int maxH = Math.min(dp(380), (int) (ssm[1] * 0.56f));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, maxH);
        slp.setMargins(0, dp(6), 0, dp(6));
        root.addView(sc, slp);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        String[] names = new String[]{"容器", "桌面", "刷新", "关球"};
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            TextView b = tx(names[i], txtc, 12);
            b.setGravity(Gravity.CENTER);
            b.setPadding(0, dp(9), 0, dp(9));
            b.setBackground(rip(cardc, 12));
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(0, -2, 1f);
            bl.setMargins(dp(3), 0, dp(3), 0);
            b.setLayoutParams(bl);
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (idx == 0) {
                        hidePanel();
                        openBox();
                    } else if (idx == 1) {
                        hidePanel();
                        openHome();
                    } else if (idx == 2) {
                        icons.clear();
                        fillList();
                    } else {
                        hidePanel();
                        sp.edit().putBoolean("ball", false).commit();
                        stopSelf();
                    }
                }
            });
            if (idx == 0) {
                b.setOnLongClickListener(new View.OnLongClickListener() {
                    public boolean onLongClick(View v) {
                        hidePanel();
                        try {
                            Intent i = new Intent(Ball.this, Box.class);
                            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                            i.putExtra("tab", 2);
                            startActivity(i);
                        } catch (Throwable t) {
                        }
                        return true;
                    }
                });
            }
            bar.addView(b);
        }
        root.addView(bar);

        fillList();
        final ScrollView fsc = sc;
        listBox.post(new Runnable() {
            public void run() {
                try {
                    int max = dp(300);
                    int ch = listBox.getHeight();
                    if (ch > 0 && ch < max) {
                        ViewGroup.LayoutParams lp = fsc.getLayoutParams();
                        lp.height = ch + dp(6);
                        fsc.setLayoutParams(lp);
                    }
                } catch (Throwable t) {
                }
            }
        });
        return root;
    }

    void fillList() {
        if (listBox == null) {
            return;
        }
        listBox.removeAllViews();
        int total = 0;
        ArrayList<String[]> rec = recent();
        if (rec.size() > 0) {
            listBox.addView(groupHead("最近打开", accl));
            for (int i = 0; i < rec.size(); i++) {
                final String pkg = rec.get(i)[0];
                final String lb = rec.get(i)[1];
                final int u = Integer.parseInt(rec.get(i)[2]);
                listBox.addView(row(lb, "空间 " + spaceName(u), pkg, u));
                total++;
            }
        }
        String fav = sp.getString("fav", "");
        ArrayList<Integer> us = Bb.users();
        ArrayList<String[]> favs = new ArrayList<String[]>();
        if (fav != null && fav.length() > 2) {
            for (int i = 0; i < us.size(); i++) {
                int u = us.get(i).intValue();
                ArrayList<String[]> ap = Bb.installedApps(u);
                for (int k = 0; k < ap.size(); k++) {
                    String pk = ap.get(k)[0];
                    if (fav.indexOf("[" + pk + "]") >= 0) {
                        String lb = ap.get(k)[1];
                        favs.add(new String[]{pk, lb == null || lb.length() == 0 ? pk : lb, String.valueOf(u)});
                    }
                }
            }
        }
        if (favs.size() > 0) {
            listBox.addView(groupHead("置顶 · " + favs.size() + " 个", 0xFFFFC46B));
            for (int i = 0; i < favs.size(); i++) {
                final String pkg = favs.get(i)[0];
                final String lb = favs.get(i)[1];
                final int u = Integer.parseInt(favs.get(i)[2]);
                listBox.addView(row("★ " + lb, "空间 " + spaceName(u), pkg, u));
                total++;
            }
        }
        for (int i = 0; i < us.size(); i++) {
            final int u = us.get(i).intValue();
            ArrayList<String[]> apps = new ArrayList<String[]>();
            ArrayList<String[]> raw = Bb.installedApps(u);
            for (int q = 0; q < raw.size(); q++) {
                String pk = raw.get(q)[0];
                if ("com.tyxy.ga".equals(pk) || "com.tyxy.fx".equals(pk)) {
                    continue;
                }
                apps.add(raw.get(q));
            }
            if (apps.size() == 0) {
                continue;
            }
            boolean ex = exSpace.contains(Integer.valueOf(u));
            int lim = ex ? apps.size() : Math.min(apps.size(), 8);
            listBox.addView(groupHead(spaceName(u) + " · " + apps.size() + " 个", 0xFF87A99C));
            for (int k = 0; k < lim; k++) {
                String pkg = apps.get(k)[0];
                String lb = apps.get(k)[1];
                if (lb == null || lb.length() == 0) {
                    lb = pkg;
                }
                listBox.addView(row(lb, "空间 " + spaceName(u), pkg, u));
                total++;
            }
            if (apps.size() > 8) {
                TextView more = tx(ex ? "收起" : "展开剩下 " + (apps.size() - 8) + " 个", accl, 11);
                more.setGravity(Gravity.CENTER);
                more.setPadding(0, dp(7), 0, dp(7));
                more.setBackground(rip(0xFF13241D, 10));
                LinearLayout.LayoutParams mpl = new LinearLayout.LayoutParams(-1, -2);
                mpl.setMargins(0, dp(3), 0, dp(3));
                more.setLayoutParams(mpl);
                final int uu = u;
                more.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        if (exSpace.contains(Integer.valueOf(uu))) {
                            exSpace.remove(Integer.valueOf(uu));
                        } else {
                            exSpace.add(Integer.valueOf(uu));
                        }
                        fillList();
                    }
                });
                listBox.addView(more);
            }
        }
        if (total == 0) {
            TextView e = tx("容器里还没有应用\n先在主界面导入 APK", 0xFF87A99C, 12);
            e.setGravity(Gravity.CENTER);
            e.setPadding(0, dp(30), 0, dp(30));
            listBox.addView(e);
        }
        if (panelTitle != null) {
            panelTitle.setText("快捷面板 · " + total + " 个应用");
        }
    }

    TextView groupHead(String s, int c) {
        TextView t = tx(s, c, 10);
        t.setPadding(dp(6), dp(9), dp(6), dp(3));
        return t;
    }

    View row(String label, String sub, final String pkg, final int user) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(6), dp(7), dp(6), dp(7));
        r.setBackground(rip(0xFF13241D, 12));
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2);
        rl.setMargins(0, dp(2), 0, dp(2));
        r.setLayoutParams(rl);

        ImageView iv = new ImageView(this);
        Drawable d = icon(pkg);
        if (d != null) {
            iv.setImageDrawable(d);
        }
        LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(dp(30), dp(30));
        il.setMargins(0, 0, dp(9), 0);
        r.addView(iv, il);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView t1 = tx(label, 0xFFEAF7F2, 12);
        t1.setSingleLine(true);
        t1.setEllipsize(android.text.TextUtils.TruncateAt.END);
        TextView t2 = tx(sub, 0xFF6F8E82, 9);
        col.addView(t1);
        col.addView(t2);
        r.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView go = tx("›", 0xFF6F8E82, 18);
        go.setPadding(dp(6), 0, dp(4), 0);
        r.addView(go);

        r.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                hidePanel();
                if (Lock.hasPwd(Ball.this)) {
                    getSharedPreferences("box", 0).edit().putString("pendingOpen", pkg + "@" + user).commit();
                    try {
                        Intent i = new Intent(Ball.this, Box.class);
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                        startActivity(i);
                    } catch (Throwable t) {
                    }
                    toast("先输启动密码，输完自动打开 " + pkg);
                    return;
                }
                if (!Bb.launch(pkg, user)) {
                    toast("打不开 " + pkg);
                } else {
                    rec(pkg, user);
                }
            }
        });
        r.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View v) {
                hidePanel();
                boolean ok = Bb.stop(pkg, user);
                toast(ok ? "已结束 " + label + " （" + spaceName(user) + "）" : "结束失败，可能没在运行");
                return true;
            }
        });
        return r;
    }

    void rec(String pkg, int user) {
        try {
            String r = sp.getString("recent", "");
            String one = "[" + pkg + "|" + user + "]";
            r = r == null ? "" : r.replace(one, "");
            r = one + r;
            String[] ps = r.split("\\]\\[");
            StringBuilder sb = new StringBuilder();
            int n = 0;
            for (int i = 0; i < ps.length && n < 5; i++) {
                String v = ps[i].replace("[", "").replace("]", "");
                if (v.indexOf("|") < 0) {
                    continue;
                }
                sb.append("[").append(v).append("]");
                n++;
            }
            sp.edit().putString("recent", sb.toString()).commit();
        } catch (Throwable t) {
        }
    }

    String spaceName(int u) {
        String n = sp.getString("sn" + u, "");
        if (n == null || n.length() == 0) {
            return u == 0 ? "主空间" : "分身 " + (u < 10 ? "0" + u : String.valueOf(u));
        }
        return n;
    }

    ArrayList<String[]> recent() {
        ArrayList<String[]> out = new ArrayList<String[]>();
        try {
            String r = sp.getString("recent", "");
            if (r == null || r.length() < 5) {
                return out;
            }
            String[] ps = r.split("\\]\\[");
            for (int i = 0; i < ps.length && out.size() < 3; i++) {
                String v = ps[i].replace("[", "").replace("]", "");
                int k = v.indexOf("|");
                if (k <= 0) {
                    continue;
                }
                String pkg = v.substring(0, k);
                int u;
                try {
                    u = Integer.parseInt(v.substring(k + 1));
                } catch (Throwable t) {
                    continue;
                }
                if (!Bb.installed(pkg, u)) {
                    continue;
                }
                out.add(new String[]{pkg, labelOf(pkg), String.valueOf(u)});
            }
        } catch (Throwable t) {
        }
        return out;
    }

    String labelOf(String pkg) {
        try {
            ArrayList<String[]> l = Bb.installedApps(0);
            for (int i = 0; i < l.size(); i++) {
                if (pkg.equals(l.get(i)[0])) {
                    return l.get(i)[1] == null || l.get(i)[1].length() == 0 ? pkg : l.get(i)[1];
                }
            }
        } catch (Throwable t) {
        }
        return pkg;
    }

    Drawable icon(String pkg) {
        Drawable d = icons.get(pkg);
        if (d != null) {
            return d;
        }
        try {
            android.content.pm.PackageManager pm = Bb.guestPm();
            if (pm != null) {
                d = pm.getApplicationIcon(pkg);
            }
        } catch (Throwable t) {
        }
        if (d == null) {
            try {
                File f = new File(new File(getFilesDir(), "import"), pkg + ".apk");
                if (f.exists()) {
                    android.content.pm.PackageInfo pi = getPackageManager().getPackageArchiveInfo(f.getAbsolutePath(), 0);
                    if (pi != null && pi.applicationInfo != null) {
                        pi.applicationInfo.sourceDir = f.getAbsolutePath();
                        pi.applicationInfo.publicSourceDir = f.getAbsolutePath();
                        d = pi.applicationInfo.loadIcon(getPackageManager());
                    }
                }
            } catch (Throwable t) {
            }
        }
        if (d == null) {
            try {
                d = getPackageManager().getDefaultActivityIcon();
            } catch (Throwable t) {
            }
        }
        if (d != null) {
            icons.put(pkg, d);
        }
        return d;
    }

    void openBox() {
        openBox(-1);
    }

    void openBox(int tab) {
        try {
            Intent i = new Intent(this, Box.class);
            if (tab >= 0) {
                i.putExtra("tab", tab);
            }
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(i);
        } catch (Throwable t) {
            toast("打不开容器界面");
        }
    }

    void openHome() {
        try {
            Intent i = new Intent(Intent.ACTION_MAIN);
            i.addCategory(Intent.CATEGORY_HOME);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
        }
    }

    void toast(String s) {
        try {
            Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
        } catch (Throwable t) {
        }
    }

    void log(String s) {
        try {
            File d = new File(android.os.Environment.getExternalStorageDirectory(), "LizardBox");
            if (!d.exists()) {
                d.mkdirs();
            }
            String line = "[" + new java.text.SimpleDateFormat("MM-dd HH:mm:ss").format(new java.util.Date()) + "] ball " + s + "\n";
            Io.append(new File(d, "log.txt"), Io.u8(line));
        } catch (Throwable t) {
        }
    }
}
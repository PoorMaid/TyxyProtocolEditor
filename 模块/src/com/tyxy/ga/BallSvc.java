package com.tyxy.ga;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

public class BallSvc extends Service {

    public static volatile boolean on;

    static final int NID = 7711;

    final Handler H = new Handler(Looper.getMainLooper());

    WindowManager wm;
    FrameLayout ball;
    TextView mark;
    LinearLayout panel;
    WindowManager.LayoutParams blp;
    int lx;
    int ly;
    int downX;
    int downY;
    int startX;
    int startY;
    long t0;
    boolean moved;
    boolean hiddenByInj;

    public IBinder onBind(Intent i) {
        return null;
    }

    public int onStartCommand(Intent i, int f, int s) {
        return START_STICKY;
    }

    public void onCreate() {
        super.onCreate();
        on = true;
        try {
            Cfg.put("svcball", "1");
        } catch (Throwable t0) {
        }
        try {
            fore();
        } catch (Throwable t) {
            Boot.log("ball", "前台通知失败 " + t);
        }
        try {
            build();
            Boot.log("ball", "常驻球挂上了");
        } catch (Throwable t) {
            Boot.log("ball", "常驻球失败 " + t);
        }
        beat();
    }

    public void onDestroy() {
        on = false;
        try {
            Cfg.put("svcball", "0");
        } catch (Throwable t0) {
        }
        H.removeCallbacksAndMessages(null);
        close();
        try {
            if (ball != null && wm != null) {
                wm.removeView(ball);
            }
        } catch (Throwable t) {
        }
        ball = null;
        super.onDestroy();
    }

    int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    void fore() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm == null) {
            return;
        }
        String ch = "tyxy_ball";
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel c = new NotificationChannel(ch, "悬浮球", NotificationManager.IMPORTANCE_LOW);
            c.setShowBadge(false);
            nm.createNotificationChannel(c);
        }
        Intent i = new Intent(this, Home.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        int piFlag = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 31) {
            piFlag |= 67108864;
        }
        PendingIntent pi = PendingIntent.getActivity(this, 0, i, piFlag);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, ch) : new Notification.Builder(this);
        b.setSmallIcon(android.R.drawable.ic_menu_compass);
        b.setContentTitle("蜥蜴常驻球在跑");
        b.setContentText("点球出菜单，长按可拖");
        b.setOngoing(true);
        b.setContentIntent(pi);
        startForeground(NID, b.build());
    }

    void build() {
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        if (wm == null) {
            return;
        }
        lx = Cfg.getInt("svc_x", -1);
        ly = Cfg.getInt("svc_y", -1);
        int sw = getResources().getDisplayMetrics().widthPixels;
        int sh = getResources().getDisplayMetrics().heightPixels;
        if (lx < 0 || lx > sw - dp(52)) {
            lx = dp(8);
        }
        if (ly < dp(30) || ly > sh - dp(80)) {
            ly = (int) (sh * 0.42f);
        }
        ball = new FrameLayout(this);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(0xFF35D6A4);
        g.setStroke(dp(2), 0x66FFFFFF);
        ball.setBackground(g);
        ball.setElevation(dp(8));
        mark = new TextView(this);
        mark.setText("蜥");
        mark.setTextColor(0xFF07201A);
        mark.setTextSize(15);
        mark.setGravity(Gravity.CENTER);
        mark.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        ball.addView(mark, new FrameLayout.LayoutParams(-1, -1));
        blp = new WindowManager.LayoutParams();
        blp.type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE;
        blp.format = PixelFormat.TRANSLUCENT;
        blp.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;
        blp.gravity = Gravity.LEFT | Gravity.TOP;
        blp.width = dp(46);
        blp.height = dp(46);
        blp.x = lx;
        blp.y = ly;
        ball.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View v, MotionEvent e) {
                int ac = e.getActionMasked();
                if (ac == MotionEvent.ACTION_DOWN) {
                    downX = (int) e.getRawX();
                    downY = (int) e.getRawY();
                    startX = blp.x;
                    startY = blp.y;
                    t0 = System.currentTimeMillis();
                    moved = false;
                    ball.setAlpha(0.7f);
                    return true;
                }
                if (ac == MotionEvent.ACTION_MOVE) {
                    int dx = (int) e.getRawX() - downX;
                    int dy = (int) e.getRawY() - downY;
                    if (!moved && (Math.abs(dx) > dp(6) || Math.abs(dy) > dp(6))) {
                        moved = true;
                    }
                    if (moved) {
                        int nw = getResources().getDisplayMetrics().widthPixels;
                        int nh = getResources().getDisplayMetrics().heightPixels;
                        int nx = startX + dx;
                        int ny = startY + dy;
                        if (nx < 0) {
                            nx = 0;
                        }
                        if (ny < 0) {
                            ny = 0;
                        }
                        if (nx > nw - dp(46)) {
                            nx = nw - dp(46);
                        }
                        if (ny > nh - dp(60)) {
                            ny = nh - dp(60);
                        }
                        blp.x = nx;
                        blp.y = ny;
                        try {
                            wm.updateViewLayout(ball, blp);
                        } catch (Throwable t) {
                        }
                    }
                    return true;
                }
                if (ac == MotionEvent.ACTION_UP || ac == MotionEvent.ACTION_CANCEL) {
                    ball.setAlpha(1f);
                    if (moved) {
                        int nw = getResources().getDisplayMetrics().widthPixels;
                        if (lx + dp(23) < nw / 2) {
                            blp.x = 0;
                        } else {
                            blp.x = nw - dp(46);
                        }
                        try {
                            wm.updateViewLayout(ball, blp);
                        } catch (Throwable t) {
                        }
                        lx = blp.x;
                        ly = blp.y;
                        Cfg.put("svc_x", String.valueOf(lx));
                        Cfg.put("svc_y", String.valueOf(ly));
                        return true;
                    }
                    if (System.currentTimeMillis() - t0 < 700) {
                        toggle();
                    }
                    return true;
                }
                return false;
            }
        });
        wm.addView(ball, blp);
    }

    void beat() {
        H.postDelayed(new Runnable() {
            public void run() {
                try {
                    Cfg.reloadIfChanged();
                    long v = 0;
                    try {
                        v = Long.parseLong(Cfg.read(new java.io.File(Cfg.dir(BallSvc.this), "inj_ball.ts")).trim());
                    } catch (Throwable t) {
                        v = 0;
                    }
                    boolean hide = v > 0 && System.currentTimeMillis() - v < 6000;
                    if (hide != hiddenByInj) {
                        hiddenByInj = hide;
                        if (ball != null) {
                            ball.setVisibility(hide ? View.GONE : View.VISIBLE);
                            if (!hide) {
                                try {
                                    blob();
                                } catch (Throwable t2) {
                                }
                            }
                        }
                        if (panel != null) {
                            close();
                        }
                    }
                    if (!hide) {
                        try {
                            if (mark != null && !"蜥".equals(String.valueOf(mark.getText()))) {
                                mark.setText("蜥");
                            }
                        } catch (Throwable t3) {
                        }
                    }
                } catch (Throwable t) {
                }
                H.postDelayed(this, 1500);
            }
        }, 1500);
    }

    void blob() {
        if (wm != null && ball != null && blp != null) {
            try {
                wm.updateViewLayout(ball, blp);
            } catch (Throwable t) {
            }
        }
    }

    void toggle() {
        if (panel != null && panel.getParent() != null) {
            close();
            return;
        }
        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(10), dp(8), dp(10), dp(8));
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xF20E1A20);
        g.setCornerRadius(dp(14));
        g.setStroke(dp(1), 0x55FFFFFF);
        panel.setBackground(g);
        item(Mode.name(this) + " · " + Mode.why(this), null);
        item("打开蜥蜴面板", new View.OnClickListener() {
            public void onClick(View v) {
                Intent i = new Intent(BallSvc.this, Home.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try {
                    startActivity(i);
                } catch (Throwable t) {
                }
                close();
            }
        });
        item(Able.ready() ? "无障碍：已连上" : "无障碍：没连，点去开", new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    Intent i = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                } catch (Throwable t) {
                }
                close();
            }
        });
        item(Perm.overlay(this) ? "悬浮窗：有权限" : "悬浮窗：没权限，点去开", new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:" + getPackageName()));
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                } catch (Throwable t) {
                }
                close();
            }
        });
        item(Shk.granted() ? "Shizuku：有授权" : "Shizuku：没授权", null);
        item("这个球只给桌面/无障碍用", null);
        item("关掉常驻球", new View.OnClickListener() {
            public void onClick(View v) {
                close();
                try {
                    stopForeground(true);
                } catch (Throwable t) {
                }
                stopSelf();
            }
        });
        WindowManager.LayoutParams p = new WindowManager.LayoutParams();
        p.type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE;
        p.format = PixelFormat.TRANSLUCENT;
        p.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH;
        p.gravity = Gravity.LEFT | Gravity.TOP;
        p.width = dp(178);
        p.height = dp(276);
        int sw = getResources().getDisplayMetrics().widthPixels;
        int sh = getResources().getDisplayMetrics().heightPixels;
        p.x = Math.max(0, Math.min(blp.x - dp(66), sw - dp(178)));
        int py = blp.y + dp(52);
        if (py + dp(276) > sh - dp(8)) {
            py = Math.max(dp(8), blp.y - dp(276) - dp(8));
        }
        p.y = py;
        try {
            wm.addView(panel, p);
        } catch (Throwable t) {
            Boot.log("ball", "面板挂不上 " + t);
        }
    }

    void close() {
        try {
            if (panel != null && panel.getParent() != null) {
                wm.removeView(panel);
            }
        } catch (Throwable t) {
        }
        panel = null;
    }

    void item(String s, final View.OnClickListener l) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(12);
        t.setTextColor(l == null ? 0xFF8FB9AC : 0xFFE9F2F8);
        t.setPadding(dp(6), dp(8), dp(6), dp(8));
        t.setSingleLine(true);
        android.text.TextUtils.TruncateAt tt = android.text.TextUtils.TruncateAt.END;
        t.setEllipsize(tt);
        if (l != null) {
            t.setOnClickListener(l);
        }
        panel.addView(t);
    }
}
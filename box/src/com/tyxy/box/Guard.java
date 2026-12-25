package com.tyxy.box;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

public class Guard extends Service {

    static final String CH = "tyxy_guard";
    static final int NID = 1001;
    static final String ACT_STOP = "com.tyxy.box.GUARD_STOP";
    static final long MAX_MS = 19800000L;
    public static volatile boolean running;
    public static volatile String lastErr = "";
    public static volatile long since;

    final Handler h = new Handler(Looper.getMainLooper());
    final Runnable tick = new Runnable() {
        public void run() {
            if (!running) {
                return;
            }
            if (since > 0 && System.currentTimeMillis() - since > MAX_MS) {
                lastErr = "系统对常驻服务有时长上限，已自动停下，想继续就把开关关掉再打开";
                setOn(Guard.this, false);
                stopSelf();
                return;
            }
            foreground();
            h.postDelayed(this, 60000L);
        }
    };

    static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("box", 0);
    }

    public static boolean on(Context c) {
        if (c == null) {
            return false;
        }
        try {
            if (Share.has("keep")) {
                return Share.getBool("keep", true);
            }
            boolean v = sp(c).getBoolean("guard", true);
            Share.put("keep", v ? "1" : "0");
            return v;
        } catch (Throwable t) {
            return sp(c).getBoolean("guard", true);
        }
    }

    public static void setOn(Context c, boolean v) {
        if (c == null) {
            return;
        }
        sp(c).edit().putBoolean("guard", v).commit();
        try {
            Share.put("keep", v ? "1" : "0");
        } catch (Throwable t) {
        }
    }

    public static String why() {
        String e = lastErr;
        return e == null ? "" : e;
    }

    public static boolean sync(Context c) {
        if (c == null) {
            return false;
        }
        try {
            if (on(c)) {
                Intent i = new Intent(c, Guard.class);
                if (Build.VERSION.SDK_INT >= 26) {
                    c.startForegroundService(i);
                } else {
                    c.startService(i);
                }
            } else {
                c.stopService(new Intent(c, Guard.class));
            }
            if (lastErr.length() > 0 && lastErr.startsWith("系统没允许")) {
                lastErr = "";
            }
            return true;
        } catch (Throwable t) {
            lastErr = "系统没允许启动常驻服务（" + t.getClass().getSimpleName() + "），把本应用切到前台再点一次开关";
            return false;
        }
    }

    public static boolean notiOk(Context c) {
        try {
            if (Build.VERSION.SDK_INT >= 24) {
                NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
                return nm == null || nm.areNotificationsEnabled();
            }
            return true;
        } catch (Throwable t) {
            return true;
        }
    }

    public void onCreate() {
        super.onCreate();
        running = true;
        since = System.currentTimeMillis();
        foreground();
        h.removeCallbacks(tick);
        h.postDelayed(tick, 60000L);
    }

    public int onStartCommand(Intent i, int f, int s) {
        String a = i == null ? null : i.getAction();
        if (ACT_STOP.equals(a)) {
            setOn(this, false);
            stopSelf();
            return START_NOT_STICKY;
        }
        if (!on(this)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (since <= 0) {
            since = System.currentTimeMillis();
        }
        foreground();
        return START_STICKY;
    }

    public void onDestroy() {
        running = false;
        h.removeCallbacks(tick);
        try {
            stopForeground(true);
        } catch (Throwable t) {
        }
        super.onDestroy();
    }

    public IBinder onBind(Intent i) {
        return null;
    }

    String body() {
        long m = since <= 0 ? 0 : (System.currentTimeMillis() - since) / 60000L;
        if (m <= 0) {
            return "刚开 · 容器和球不容易被系统清掉";
        }
        if (m < 60) {
            return "已守 " + m + " 分钟 · 点一下回容器";
        }
        return "已守 " + (m / 60) + " 小时 " + (m % 60) + " 分 · 点一下回容器";
    }

    void foreground() {
        try {
            Intent it = new Intent(this, Box.class);
            it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            int fl = Build.VERSION.SDK_INT >= 23
                    ? PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                    : PendingIntent.FLAG_UPDATE_CURRENT;
            PendingIntent pi = PendingIntent.getActivity(this, 11, it, fl);
            Intent si = new Intent(this, Guard.class);
            si.setAction(ACT_STOP);
            PendingIntent ps = PendingIntent.getService(this, 12, si, fl);
            Notification.Builder b;
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
                NotificationChannel ch = new NotificationChannel(CH, "后台守护", NotificationManager.IMPORTANCE_LOW);
                ch.setShowBadge(false);
                ch.setDescription("常驻一条通知，让容器和悬浮球不容易被系统清掉");
                nm.createNotificationChannel(ch);
                b = new Notification.Builder(this, CH);
            } else {
                b = new Notification.Builder(this);
            }
            int id = getResources().getIdentifier("ic_launcher", "mipmap", getPackageName());
            if (id == 0) {
                id = android.R.drawable.sym_def_app_icon;
            }
            b.setSmallIcon(id)
                    .setContentTitle("蜥蜴容器 · 守护中")
                    .setContentText(body())
                    .setContentIntent(pi)
                    .setOngoing(true);
            if (Build.VERSION.SDK_INT >= 16) {
                b.setPriority(Notification.PRIORITY_LOW);
            }
            if (Build.VERSION.SDK_INT >= 20) {
                b.addAction(new Notification.Action.Builder(android.R.drawable.ic_menu_close_clear_cancel, "暂停守护", ps).build());
            } else {
                b.addAction(android.R.drawable.ic_menu_close_clear_cancel, "暂停守护", ps);
            }
            startForeground(NID, b.build());
        } catch (Throwable t) {
        }
    }
}
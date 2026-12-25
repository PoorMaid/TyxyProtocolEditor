package com.tyxy.ga;

import android.app.Activity;
import android.app.Instrumentation;
import android.os.Looper;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class Tap {

    public static volatile int okCount;
    public static volatile int failCount;
    public static volatile String chan = "";
    public static volatile String last = "";

    public static boolean tap(final float x, final float y) {
        if (viaView(x, y)) {
            done("进程内派发", x, y);
            return true;
        }
        if (viaRoot(x, y)) {
            done("root input", x, y);
            return true;
        }
        if (viaInstr(x, y)) {
            done("Instrumentation", x, y);
            return true;
        }
        failCount++;
        chan = "";
        last = "点不下去：进程内没拿到根视图、没有 root、也没有注入事件权限";
        return false;
    }

    public static boolean tapText(String s) {
        if (s == null) {
            return false;
        }
        String t = s.replace("，", ",").replace(" ", "");
        int i = t.indexOf(',');
        if (i <= 0) {
            return false;
        }
        try {
            float x = Float.parseFloat(t.substring(0, i));
            float y = Float.parseFloat(t.substring(i + 1));
            return tap(x, y);
        } catch (Throwable e) {
            return false;
        }
    }

    static void done(String c, float x, float y) {
        chan = c;
        okCount++;
        last = "点在 " + (int) x + "," + (int) y + " · 走" + c;
    }

    public static String text() {
        String r = okCount + " 次成功 / " + failCount + " 次失败";
        if (chan.length() > 0) {
            r = r + " · 最近走「" + chan + "」";
        }
        return r;
    }

    public static String hint() {
        return "三种通道共存，按顺序试，谁能用就用谁：① 在本进程里直接把按下抬起事件丢给界面，不越权、最稳；② 有 root 时用 input tap；③ 最后试 Instrumentation。全都不行会明确告诉你，不会假装点过。";
    }

    public static boolean viaView(final float x, final float y) {
        Activity a = Panel.act;
        if (a == null) {
            return false;
        }
        View d = null;
        try {
            d = a.getWindow() == null ? null : a.getWindow().getDecorView();
        } catch (Throwable t) {
            d = null;
        }
        if (d == null) {
            return false;
        }
        final View dv = d;
        final boolean[] r = new boolean[1];
        Runnable job = new Runnable() {
            public void run() {
                try {
                    long t0 = SystemClock.uptimeMillis();
                    MotionEvent dn = MotionEvent.obtain(t0, t0, MotionEvent.ACTION_DOWN, x, y, 0);
                    MotionEvent up = MotionEvent.obtain(t0, t0 + 36, MotionEvent.ACTION_UP, x, y, 0);
                    dv.dispatchTouchEvent(dn);
                    dv.dispatchTouchEvent(up);
                    dn.recycle();
                    up.recycle();
                    r[0] = true;
                } catch (Throwable e) {
                    r[0] = false;
                }
            }
        };
        if (Looper.myLooper() == Looper.getMainLooper()) {
            job.run();
        } else {
            final CountDownLatch l = new CountDownLatch(1);
            try {
                dv.post(new Runnable() {
                    public void run() {
                        job.run();
                        l.countDown();
                    }
                });
            } catch (Throwable e) {
                return false;
            }
            try {
                l.await(900, TimeUnit.MILLISECONDS);
            } catch (Throwable e) {
            }
        }
        return r[0];
    }

    static boolean viaRoot(float x, float y) {
        try {
            Process p = Runtime.getRuntime().exec(new String[]{"su", "-c", "input tap " + (int) x + " " + (int) y});
            return p.waitFor() == 0;
        } catch (Throwable t) {
            return false;
        }
    }

    static boolean viaInstr(float x, float y) {
        try {
            Instrumentation ins = new Instrumentation();
            long t0 = SystemClock.uptimeMillis();
            MotionEvent dn = MotionEvent.obtain(t0, t0, MotionEvent.ACTION_DOWN, x, y, 0);
            MotionEvent up = MotionEvent.obtain(t0, t0 + 36, MotionEvent.ACTION_UP, x, y, 0);
            ins.sendPointerSync(dn);
            ins.sendPointerSync(up);
            dn.recycle();
            up.recycle();
            return true;
        } catch (Throwable t) {
            return false;
        }
    }
}
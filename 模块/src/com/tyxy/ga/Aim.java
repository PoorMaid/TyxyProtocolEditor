package com.tyxy.ga;

import android.os.SystemClock;

public class Aim {

    public static volatile boolean on;
    public static volatile float tx = -1;
    public static volatile float ty = -1;
    public static volatile float speed = 26;
    public static volatile float fov = 420;
    public static volatile float jitter = 0;
    public static volatile int gapMs = 90;
    public static volatile int steps = 6;
    public static volatile boolean busy;

    static Thread th;
    static long lastShot;

    public static void target(float x, float y) {
        tx = x;
        ty = y;
        if (on && !busy && System.currentTimeMillis() - lastShot > gapMs) {
            fire();
        }
    }

    public static void clear() {
        tx = -1;
        ty = -1;
    }

    public static void start() {
        on = true;
    }

    public static void stop() {
        on = false;
        clear();
    }

    public static boolean inFov(float x, float y) {
        try {
            float cx = Touch.sw() / 2f;
            float cy = Touch.sh() / 2f;
            double d = Math.hypot(x - cx, y - cy);
            return d <= fov;
        } catch (Throwable t) {
            return false;
        }
    }

    public static int fire() {
        if (busy) {
            return 0;
        }
        final float gx = tx;
        final float gy = ty;
        if (gx < 0 || gy < 0) {
            return 0;
        }
        if (!inFov(gx, gy)) {
            return 0;
        }
        busy = true;
        lastShot = System.currentTimeMillis();
        Thread at = new Thread(new Runnable() {
            public void run() {
                try {
                    slide(gx, gy);
                } catch (Throwable t) {
                } finally {
                    busy = false;
                }
            }
        }, "tyxy-aim");
        at.setDaemon(true);
        at.start();
        return 1;
    }

    static void slide(float gx, float gy) {
        float sw = Touch.sw();
        float sh = Touch.sh();
        float sx = sw / 2f;
        float sy = sh / 2f;
        int n = steps < 2 ? 2 : steps;
        if (n > 24) {
            n = 24;
        }
        long down = SystemClock.uptimeMillis();
        Touch.send(android.view.MotionEvent.ACTION_DOWN, sx, sy, down, down);
        sleep(8);
        for (int i = 1; i <= n; i++) {
            float k = (float) i / n;
            float x = sx + (gx - sx) * k;
            float y = sy + (gy - sy) * k;
            if (jitter > 0) {
                x += (float) ((Math.random() - 0.5) * jitter * 2);
                y += (float) ((Math.random() - 0.5) * jitter * 2);
            }
            long when = SystemClock.uptimeMillis();
            Touch.send(android.view.MotionEvent.ACTION_MOVE, x, y, down, when);
            sleep(speedStep());
        }
        long up = SystemClock.uptimeMillis();
        Touch.send(android.view.MotionEvent.ACTION_UP, gx, gy, down, up);
    }

    static int speedStep() {
        float s = speed;
        if (s < 4) {
            s = 4;
        }
        int ms = (int) (1400f / s);
        if (ms < 4) {
            ms = 4;
        }
        if (ms > 40) {
            ms = 40;
        }
        return ms;
    }

    static void sleep(int ms) {
        try {
            Thread.sleep(ms);
        } catch (Throwable t) {
        }
    }
}
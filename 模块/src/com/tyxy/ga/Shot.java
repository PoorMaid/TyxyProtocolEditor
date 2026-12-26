package com.tyxy.ga;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Handler;
import android.view.View;

import java.util.concurrent.CountDownLatch;

public class Shot {

    static final Handler H = Work.H;
    static Bitmap bmp;
    static long at;
    static int w;
    static int h;
    static int[] px;
    static long pxAt;

    public static int w() {
        return w;
    }

    public static int h() {
        return h;
    }

    public static boolean grab(final Activity a) {
        if (a == null) {
            return false;
        }
        if (bmp != null && System.currentTimeMillis() - at < 250) {
            return true;
        }
        final CountDownLatch l = new CountDownLatch(1);
        final boolean[] ok = new boolean[]{false};
        H.post(new Runnable() {
            public void run() {
                try {
                    View v = a.getWindow().getDecorView();
                    int vw = v.getWidth();
                    int vh = v.getHeight();
                    if (vw <= 0 || vh <= 0) {
                        return;
                    }
                    if (bmp == null || bmp.getWidth() != vw || bmp.getHeight() != vh) {
                        if (bmp != null && !bmp.isRecycled()) {
                            bmp.recycle();
                        }
                        int max = 2048 * 2048;
                        Bitmap.Config cfg = (long) vw * vh > max ? Bitmap.Config.RGB_565 : Bitmap.Config.ARGB_8888;
                        bmp = Bitmap.createBitmap(vw, vh, cfg);
                        px = null;
                        pxAt = 0;
                    }
                    Canvas c = new Canvas(bmp);
                    bmp.eraseColor(0);
                    v.draw(c);
                    w = vw;
                    h = vh;
                    at = System.currentTimeMillis();
                    ok[0] = true;
                } catch (Throwable t) {
                } finally {
                    l.countDown();
                }
            }
        });
        try {
            l.await();
        } catch (Throwable t) {
        }
        return ok[0];
    }

    static int[] pixels() {
        if (bmp == null) {
            return null;
        }
        int wi = bmp.getWidth();
        int hi = bmp.getHeight();
        if (wi <= 0 || hi <= 0) {
            return null;
        }
        int n = wi * hi;
        if (px == null || px.length != n) {
            px = new int[n];
            pxAt = 0;
        }
        if (pxAt != at || pxAt == 0) {
            try {
                bmp.getPixels(px, 0, wi, 0, 0, wi, hi);
                pxAt = at;
            } catch (Throwable t) {
                return null;
            }
        }
        return px;
    }

    public static int pixel(Activity a, int x, int y) {
        if (!grab(a) || bmp == null) {
            return -1;
        }
        if (x < 0 || y < 0 || x >= bmp.getWidth() || y >= bmp.getHeight()) {
            return -1;
        }
        int[] p = pixels();
        if (p == null) {
            return -1;
        }
        return p[y * bmp.getWidth() + x] & 0xFFFFFF;
    }

    public static int[] find(Activity a, int rgb, int tol, int step) {
        if (!grab(a) || bmp == null) {
            return null;
        }
        if (step < 1) {
            step = 1;
        }
        int[] img = pixels();
        if (img == null) {
            return null;
        }
        int wi = bmp.getWidth();
        int hi = bmp.getHeight();
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        for (int y = 0; y < hi; y += step) {
            int row = y * wi;
            for (int x = 0; x < wi; x += step) {
                int p = img[row + x];
                int pr = (p >> 16) & 0xFF;
                if (Math.abs(pr - r) > tol) {
                    continue;
                }
                int pg = (p >> 8) & 0xFF;
                if (Math.abs(pg - g) > tol) {
                    continue;
                }
                int pb = p & 0xFF;
                if (Math.abs(pb - b) <= tol) {
                    return new int[]{x, y};
                }
            }
        }
        return null;
    }

    public static int count(Activity a, int rgb, int tol, int step) {
        if (!grab(a) || bmp == null) {
            return 0;
        }
        if (step < 1) {
            step = 1;
        }
        int[] img = pixels();
        if (img == null) {
            return 0;
        }
        int wi = bmp.getWidth();
        int hi = bmp.getHeight();
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        int n = 0;
        for (int y = 0; y < hi; y += step) {
            int row = y * wi;
            for (int x = 0; x < wi; x += step) {
                int p = img[row + x];
                int pr = (p >> 16) & 0xFF;
                int pg = (p >> 8) & 0xFF;
                int pb = p & 0xFF;
                if (Math.abs(pr - r) <= tol && Math.abs(pg - g) <= tol && Math.abs(pb - b) <= tol) {
                    n++;
                }
            }
        }
        return n;
    }

    public static void clear() {
        if (bmp != null && !bmp.isRecycled()) {
            bmp.recycle();
        }
        bmp = null;
        at = 0;
        px = null;
        pxAt = 0;
    }
}
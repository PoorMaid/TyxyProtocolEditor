package com.tyxy.ga;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.util.DisplayMetrics;

import java.nio.ByteBuffer;

public class Cap {

    static MediaProjection mp;
    static VirtualDisplay vd;
    static ImageReader reader;
    static Bitmap last;
    static int w;
    static int h;
    static volatile boolean on;

    public static boolean on() {
        return on && last != null;
    }

    public static void request(Activity a) {
        try {
            MediaProjectionManager m = (MediaProjectionManager) a.getSystemService(Context.MEDIA_PROJECTION_SERVICE);
            a.startActivityForResult(m.createScreenCaptureIntent(), 7100);
        } catch (Throwable t) {
            Panel.toast("这个系统不支持屏幕捕捉");
        }
    }

    public static void onResult(Activity a, int code, Intent data) {
        try {
            MediaProjectionManager m = (MediaProjectionManager) a.getSystemService(Context.MEDIA_PROJECTION_SERVICE);
            mp = m.getMediaProjection(code, data);
            if (Build.VERSION.SDK_INT >= 21) {
                mp.registerCallback(new MediaProjection.Callback() {
                    public void onStop() {
                        stop();
                    }
                }, null);
            }
            start(a);
        } catch (Throwable t) {
            Panel.toast("拿不到屏幕画面");
        }
    }

    static void start(Activity a) {
        DisplayMetrics dm = a.getResources().getDisplayMetrics();
        w = dm.widthPixels;
        h = dm.heightPixels;
        if (w > 1600) {
            w = 1600;
        }
        if (h > 1600) {
            h = 1600;
        }
        reader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2);
        reader.setOnImageAvailableListener(new ImageReader.OnImageAvailableListener() {
            public void onImageAvailable(ImageReader r) {
                Image img = null;
                try {
                    img = r.acquireLatestImage();
                    if (img == null) {
                        return;
                    }
                    Image.Plane plane = img.getPlanes()[0];
                    ByteBuffer buf = plane.getBuffer();
                    int rowStride = plane.getRowStride();
                    int pixelStride = plane.getPixelStride();
                    Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                    byte[] row = new byte[rowStride];
                    int[] px = new int[w];
                    for (int y = 0; y < h; y++) {
                        buf.position(y * rowStride);
                        int n = Math.min(rowStride, buf.remaining());
                        buf.get(row, 0, n);
                        for (int x = 0; x < w; x++) {
                            int o = x * pixelStride;
                            int rr = row[o] & 0xFF;
                            int gg = row[o + 1] & 0xFF;
                            int bb = row[o + 2] & 0xFF;
                            px[x] = 0xFF000000 | (rr << 16) | (gg << 8) | bb;
                        }
                        b.setPixels(px, 0, w, 0, y, w, 1);
                    }
                    synchronized (Cap.class) {
                        if (last != null && !last.isRecycled()) {
                            last.recycle();
                        }
                        last = b;
                    }
                    on = true;
                } catch (Throwable t) {
                } finally {
                    if (img != null) {
                        try {
                            img.close();
                        } catch (Throwable t2) {
                        }
                    }
                }
            }
        }, null);
        vd = mp.createVirtualDisplay("tyxy-cap", w, h, a.getResources().getDisplayMetrics().densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader.getSurface(), null, null);
        Panel.toast("捕捉已开（" + w + "×" + h + "），黑屏画面也能取色");
    }

    public static void stop() {
        on = false;
        try {
            if (vd != null) {
                vd.release();
            }
        } catch (Throwable t) {
        }
        vd = null;
        try {
            if (reader != null) {
                reader.close();
            }
        } catch (Throwable t) {
        }
        reader = null;
        try {
            if (mp != null) {
                mp.stop();
            }
        } catch (Throwable t) {
        }
        mp = null;
        synchronized (Cap.class) {
            if (last != null && !last.isRecycled()) {
                last.recycle();
            }
            last = null;
        }
    }

    public static int color(int x, int y) {
        Bitmap b = last;
        if (b == null || b.isRecycled()) {
            return -1;
        }
        int sx = (int) ((long) x * b.getWidth() / Math.max(1, screenW()));
        int sy = (int) ((long) y * b.getHeight() / Math.max(1, screenH()));
        if (sx < 0 || sy < 0 || sx >= b.getWidth() || sy >= b.getHeight()) {
            return -1;
        }
        try {
            return b.getPixel(sx, sy);
        } catch (Throwable t) {
            return -1;
        }
    }

    static int screenW() {
        try {
            return Panel.act() == null ? w : Panel.act().getResources().getDisplayMetrics().widthPixels;
        } catch (Throwable t) {
            return w;
        }
    }

    static int screenH() {
        try {
            return Panel.act() == null ? h : Panel.act().getResources().getDisplayMetrics().heightPixels;
        } catch (Throwable t) {
            return h;
        }
    }

    static int diff(int a, int b, int tol) {
        int dr = Math.abs(((a >> 16) & 0xFF) - ((b >> 16) & 0xFF));
        int dg = Math.abs(((a >> 8) & 0xFF) - ((b >> 8) & 0xFF));
        int db = Math.abs((a & 0xFF) - (b & 0xFF));
        return Math.max(dr, Math.max(dg, db)) <= tol ? 0 : Math.max(dr, Math.max(dg, db));
    }

    public static String findColor(int c, int tol) {
        Bitmap b = last;
        if (b == null || b.isRecycled()) {
            return "";
        }
        try {
            int bw = b.getWidth();
            int bh = b.getHeight();
            int[] row = new int[bw];
            for (int y = 0; y < bh; y += 2) {
                b.getPixels(row, 0, bw, 0, y, bw, 1);
                for (int x = 0; x < bw; x += 2) {
                    if (diff(row[x], c, tol) == 0) {
                        int sx = (int) ((long) x * screenW() / bw);
                        int sy = (int) ((long) y * screenH() / bh);
                        return sx + "," + sy;
                    }
                }
            }
        } catch (Throwable t) {
        }
        return "";
    }

    public static Bitmap frame() {
        return last;
    }

    public static byte[] png() {
        Bitmap b = last;
        if (b == null || b.isRecycled()) {
            return null;
        }
        try {
            java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
            b.compress(Bitmap.CompressFormat.PNG, 100, o);
            return o.toByteArray();
        } catch (Throwable t) {
            return null;
        }
    }

    public static byte[] jpg(int q) {
        Bitmap b = last;
        if (b == null || b.isRecycled()) {
            return null;
        }
        try {
            java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
            b.compress(Bitmap.CompressFormat.JPEG, q, o);
            return o.toByteArray();
        } catch (Throwable t) {
            return null;
        }
    }

    public static String findImgEx(Bitmap tpl, int tol, boolean full) {
        Bitmap b = last;
        if (b == null || tpl == null || b.isRecycled()) {
            return "";
        }
        if (!full) {
            return findImg(tpl, tol);
        }
        try {
            int bw = b.getWidth();
            int bh = b.getHeight();
            int tw = tpl.getWidth();
            int th = tpl.getHeight();
            if (tw >= bw || th >= bh || (long) bw * bh > 4000000L) {
                return findImg(tpl, tol);
            }
            int[] big = new int[bw * bh];
            b.getPixels(big, 0, bw, 0, 0, bw, bh);
            int[] sm = new int[tw * th];
            tpl.getPixels(sm, 0, tw, 0, 0, tw, th);
            int best = Integer.MAX_VALUE;
            int bx = -1;
            int by = -1;
            int cx = Math.max(1, tw / 8);
            int cy = Math.max(1, th / 8);
            for (int y = 0; y <= bh - th; y += cy) {
                for (int x = 0; x <= bw - tw; x += cx) {
                    int score = 0;
                    for (int j = 0; j < th && score < best; j += Math.max(1, th / 12)) {
                        for (int i = 0; i < tw; i += Math.max(1, tw / 12)) {
                            int d = diff(big[(y + j) * bw + x + i], sm[j * tw + i], tol);
                            if (d > 0) {
                                score += d;
                                if (score >= best) {
                                    break;
                                }
                            }
                        }
                    }
                    if (score < best) {
                        best = score;
                        bx = x;
                        by = y;
                    }
                }
            }
            if (bx < 0) {
                return "";
            }
            int sx = (int) ((long) (bx + tw / 2) * screenW() / bw);
            int sy = (int) ((long) (by + th / 2) * screenH() / bh);
            return sx + "," + sy;
        } catch (Throwable t) {
            return "";
        }
    }

    public static String findMulti(int[] colors, int[] dxs, int[] dys, int tol) {
        Bitmap b = last;
        if (b == null || b.isRecycled() || colors == null || colors.length == 0) {
            return "";
        }
        try {
            int bw = b.getWidth();
            int bh = b.getHeight();
            int[] row = new int[bw];
            int ox = dxs == null || dxs.length == 0 ? 0 : dxs[0];
            int oy = dys == null || dys.length == 0 ? 0 : dys[0];
            for (int y = 2; y < bh - 2; y += 2) {
                b.getPixels(row, 0, bw, 0, y, bw, 1);
                for (int x = 2; x < bw - 2; x += 2) {
                    if (diff(row[x], colors[0], tol) != 0) {
                        continue;
                    }
                    boolean all = true;
                    for (int k = 1; k < colors.length && all; k++) {
                        int xx = x + (dxs != null && k < dxs.length ? dxs[k] : 0);
                        int yy = y + (dys != null && k < dys.length ? dys[k] : 0);
                        if (xx < 0 || yy < 0 || xx >= bw || yy >= bh) {
                            all = false;
                            break;
                        }
                        int c2 = b.getPixel(xx, yy);
                        if (diff(c2, colors[k], tol) != 0) {
                            all = false;
                        }
                    }
                    if (all) {
                        int sx = (int) ((long) (x - ox) * screenW() / bw);
                        int sy = (int) ((long) (y - oy) * screenH() / bh);
                        return sx + "," + sy;
                    }
                }
            }
        } catch (Throwable t) {
        }
        return "";
    }

    public static String findImg(Bitmap tpl, int tol) {
        Bitmap b = last;
        if (b == null || tpl == null || b.isRecycled()) {
            return "";
        }
        try {
            int f = 4;
            int bw = Math.max(1, b.getWidth() / f);
            int bh = Math.max(1, b.getHeight() / f);
            int tw = Math.max(2, tpl.getWidth() / f);
            int th = Math.max(2, tpl.getHeight() / f);
            int[] big = new int[bw * bh];
            b.getPixels(big, 0, bw, 0, 0, bw, bh);
            int[] sm = new int[tw * th];
            Bitmap tb = Bitmap.createScaledBitmap(tpl, tw, th, false);
            tb.getPixels(sm, 0, tw, 0, 0, tw, th);
            tb.recycle();
            if (tw >= bw || th >= bh) {
                return "";
            }
            int best = Integer.MAX_VALUE;
            int bx = -1;
            int by = -1;
            for (int y = 0; y <= bh - th; y += 2) {
                for (int x = 0; x <= bw - tw; x += 2) {
                    int score = 0;
                    for (int j = 0; j < th && score < best; j += 2) {
                        for (int i = 0; i < tw; i += 2) {
                            int d = diff(big[(y + j) * bw + x + i], sm[j * tw + i], tol);
                            if (d > 0) {
                                score += d;
                                if (score >= best) {
                                    break;
                                }
                            }
                        }
                    }
                    if (score < best) {
                        best = score;
                        bx = x;
                        by = y;
                    }
                }
            }
            if (bx < 0) {
                return "";
            }
            int sx = (int) ((long) (bx + tw / 2) * screenW() / bw);
            int sy = (int) ((long) (by + th / 2) * screenH() / bh);
            return sx + "," + sy;
        } catch (Throwable t) {
            return "";
        }
    }
}
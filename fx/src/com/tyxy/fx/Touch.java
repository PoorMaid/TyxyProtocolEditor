package com.tyxy.fx;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;

import java.util.ArrayList;

public class Touch extends View {

    static final int MAXTRAIL = 26;

    final ArrayList<float[]> trail = new ArrayList<float[]>();
    final ArrayList<float[]> taps = new ArrayList<float[]>();
    final ArrayList<View> anim = new ArrayList<View>();
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    int accent = 0xFF35D6A4;
    long lastFocus;
    View lastFocused;
    boolean alive = true;
    int fx = 2;
    int vib = 0;
    int press = 1;
    int ms = 420;
    int pow = 3;
    int trailOn = 1;
    int size = 100;
    int glowOn = 0;
    int holdOn = 1;
    int lowEnd = 0;
    float gx = -1;
    float gy = -1;
    long downAt;
    long holdAt;
    android.os.Vibrator vb = null;
    long lastVib;

    int cap() {
        if (trailOn != 1) {
            return 2;
        }
        int n = fx == 1 ? 14 : (fx == 3 ? 40 : (fx == 5 ? 30 : MAXTRAIL));
        if (lowEnd == 1) {
            n = n * 2 / 3;
            if (n < 4) {
                n = 4;
            }
        }
        return n;
    }

    float sk() {
        float k = size / 100f;
        if (k < 0.5f) {
            k = 0.5f;
        }
        if (k > 1.6f) {
            k = 1.6f;
        }
        return k;
    }

    public Touch(android.content.Context c) {
        super(c);
        setClickable(false);
        setFocusable(false);
        setFocusableInTouchMode(false);
        p.setStyle(Paint.Style.STROKE);
    }

    void accent(int c) {
        accent = c;
    }

    void bindVibrator(android.content.Context c) {
        try {
            Object o = c.getSystemService("vibrator");
            if (o instanceof android.os.Vibrator) {
                vb = (android.os.Vibrator) o;
            }
        } catch (Throwable t) {
        }
    }

    void buzz(int ms) {
        if (vib != 1 || vb == null) {
            return;
        }
        long now = SystemClock.uptimeMillis();
        if (now - lastVib < 40) {
            return;
        }
        lastVib = now;
        try {
            vb.vibrate(ms);
        } catch (Throwable t) {
        }
    }

    public void feed(MotionEvent e) {
        long now = SystemClock.uptimeMillis();
        int a = e.getActionMasked();
        float x = e.getX();
        float y = e.getY();
        if (a == MotionEvent.ACTION_DOWN) {
            gx = x;
            gy = y;
            downAt = now;
            holdAt = 0;
            trail.add(new float[]{x, y, now});
            while (trail.size() > cap()) {
                trail.remove(0);
            }
            buzz(12);
            if (press == 1) {
                View hv = rootViewOf();
                if (hv != null) {
                    View h = hit(hv, x, y);
                    if (h != null && h != this) {
                        pop(h);
                    }
                }
            }
        } else if (a == MotionEvent.ACTION_MOVE) {
            gx = x;
            gy = y;
            trail.add(new float[]{x, y, now});
            while (trail.size() > cap()) {
                trail.remove(0);
            }
        } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
            if (a == MotionEvent.ACTION_UP) {
                taps.add(new float[]{x, y, now});
                while (taps.size() > (lowEnd == 1 ? 4 : 6)) {
                    taps.remove(0);
                }
            }
            gx = -1;
            gy = -1;
            downAt = 0;
            trail.clear();
        }
        postInvalidateOnAnimation();
    }

    View rootViewOf() {
        try {
            android.view.ViewParent p = getParent();
            if (p instanceof View) {
                return (View) p;
            }
        } catch (Throwable t) {
        }
        return null;
    }

    void trailAt(float x, float y) {
        trail.add(new float[]{x, y, SystemClock.uptimeMillis()});
        while (trail.size() > cap()) {
            trail.remove(0);
        }
        postInvalidateOnAnimation();
    }

    public void tapAt(float x, float y) {
        taps.add(new float[]{x, y, SystemClock.uptimeMillis()});
        while (taps.size() > 6) {
            taps.remove(0);
        }
        postInvalidateOnAnimation();
    }

    void bounce(View v, float to, int ms) {
        if (v == null || v == this) {
            return;
        }
        try {
            v.animate().cancel();
            v.animate().scaleX(to).scaleY(to).setDuration(ms).withEndAction(new Runnable() {
                public void run() {
                }
            }).start();
        } catch (Throwable t) {
        }
    }

    void pop(View v) {
        if (v == null || v == this) {
            return;
        }
        try {
            v.animate().cancel();
            v.animate().scaleX(0.94f).scaleY(0.94f).setDuration(70).withEndAction(new Runnable() {
                public void run() {
                    try {
                        v.animate().scaleX(1f).scaleY(1f).setDuration(140).start();
                    } catch (Throwable t) {
                    }
                }
            }).start();
        } catch (Throwable t) {
        }
    }

    static View hit(View v, float x, float y) {
        if (v == null || v.getVisibility() != View.VISIBLE) {
            return null;
        }
        if (!(v instanceof ViewGroup)) {
            return v;
        }
        ViewGroup g = (ViewGroup) v;
        for (int i = g.getChildCount() - 1; i >= 0; i--) {
            View c = g.getChildAt(i);
            if (c.getVisibility() != View.VISIBLE) {
                continue;
            }
            if (c instanceof Touch) {
                continue;
            }
            float cx = x - (c.getLeft() + g.getScrollX());
            float cy = y - (c.getTop() + g.getScrollY());
            if (cx >= 0 && cy >= 0 && cx <= c.getWidth() && cy <= c.getHeight()) {
                View r = hit(c, cx, cy);
                if (r != null) {
                    return r;
                }
            }
        }
        return g;
    }

    void focusBounce(View v) {
        long now = SystemClock.uptimeMillis();
        if (now - lastFocus < 60) {
            return;
        }
        lastFocus = now;
        if (v == null || v == this) {
            return;
        }
        try {
            v.animate().cancel();
            v.animate().scaleX(1.07f).scaleY(1.07f).setDuration(110).withEndAction(new Runnable() {
                public void run() {
                    try {
                        v.animate().scaleX(1f).scaleY(1f).setDuration(160).start();
                    } catch (Throwable t) {
                    }
                }
            }).start();
        } catch (Throwable t) {
        }
    }

    protected void onDraw(Canvas c) {
        long now = SystemClock.uptimeMillis();
        float pk = (0.72f + pow * 0.16f) * sk();
        if (holdOn == 1 && downAt > 0 && gx >= 0 && now - downAt > 380 && now - holdAt > 240) {
            holdAt = now;
            taps.add(new float[]{gx, gy, now});
            if (taps.size() > (lowEnd == 1 ? 4 : 6)) {
                taps.remove(0);
            }
        }
        if (glowOn == 1 && gx >= 0) {
            p.setStyle(Paint.Style.FILL);
            int ga = 42 + pow * 8;
            int gr = Color.red(accent);
            int gg = Color.green(accent);
            int gb = Color.blue(accent);
            p.setColor(Color.argb(ga / 3, gr, gg, gb));
            c.drawCircle(gx, gy, 26f * sk(), p);
            p.setColor(Color.argb(ga, gr, gg, gb));
            c.drawCircle(gx, gy, 13f * sk(), p);
            p.setColor(Color.argb(150, 255, 255, 255));
            c.drawCircle(gx, gy, 3.2f * sk(), p);
            p.setStyle(Paint.Style.STROKE);
        }
        int life = ms < 140 ? 140 : ms;
        int tn = trailOn == 1 ? trail.size() : 0;
        if (tn > 1) {
            for (int i = 1; i < tn; i++) {
                float[] a = trail.get(i - 1);
                float[] b = trail.get(i);
                float k = i / (float) tn;
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeWidth((1.6f + 11f * k) * (0.8f + pow * 0.12f) * sk());
                int al = (int) (170 * k * (0.7f + pow * 0.14f));
                if (al > 255) {
                    al = 255;
                }
                p.setColor(Color.argb(al, Color.red(accent), Color.green(accent), Color.blue(accent)));
                c.drawLine(a[0], a[1], b[0], b[1], p);
            }
        }
        p.setStyle(Paint.Style.STROKE);
        for (int i = 0; i < taps.size(); i++) {
            float[] t = taps.get(i);
            long age = now - (long) t[2];
            if (age > life) {
                continue;
            }
            float k = age / (float) life;
            float fade = 1f - k;
            float baseR = fx == 1 ? 10f : (fx == 3 ? 18f : (fx == 5 ? 8f : (fx == 6 ? 12f : 14f)));
            float growR = fx == 1 ? 34f : (fx == 3 ? 74f : (fx == 5 ? 44f : (fx == 6 ? 62f : 52f)));
            int baseA = fx == 1 ? 140 : (fx == 3 ? 230 : (fx == 5 ? 210 : 190));
            float rr = (baseR + growR * k) * pk;
            int al = (int) (baseA * fade * (0.75f + pow * 0.1f));
            if (al > 255) {
                al = 255;
            }
            int cr = Color.red(accent);
            int cg = Color.green(accent);
            int cb = Color.blue(accent);
            if (fx == 5) {
                for (int j = 0; j < 8; j++) {
                    double ang = j * Math.PI / 4 + k * 1.8;
                    float dx = (float) Math.cos(ang) * rr;
                    float dy = (float) Math.sin(ang) * rr;
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(Color.argb(al, cr, cg, cb));
                    c.drawCircle(t[0] + dx, t[1] + dy, Math.max(1.4f, 4.4f * fade * pk), p);
                }
                p.setStyle(Paint.Style.FILL);
                p.setColor(Color.argb((int) (200 * fade), 255, 255, 255));
                c.drawCircle(t[0], t[1], Math.max(1.5f, 6f * fade), p);
            } else if (fx == 6) {
                p.setStrokeWidth(2.6f);
                p.setColor(Color.argb(al, cr, cg, cb));
                c.drawCircle(t[0], t[1], rr, p);
                int al2 = (int) (al * 0.6f);
                p.setStrokeWidth(1.6f);
                p.setColor(Color.argb(al2, cr, cg, cb));
                c.drawCircle(t[0], t[1], rr * 0.58f, p);
                p.setStyle(Paint.Style.FILL);
                p.setColor(Color.argb((int) (100 * fade), 255, 255, 255));
                c.drawCircle(t[0], t[1], Math.max(1.5f, 5f * pk * fade), p);
            } else {
                p.setStrokeWidth(fx == 3 ? 2.2f + 2.2f * fade : 3.2f);
                p.setColor(Color.argb(al, cr, cg, cb));
                c.drawCircle(t[0], t[1], rr, p);
                if (fx == 4) {
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(Color.argb((int) (al * 0.55f), cr, cg, cb));
                    c.drawCircle(t[0], t[1], Math.max(1.5f, 8f * fade * pk), p);
                } else {
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(Color.argb((int) ((fx == 1 ? 80 : 110) * fade), 255, 255, 255));
                    c.drawCircle(t[0], t[1], Math.max(1.3f, (fx == 1 ? 4f : 6f) * fade), p);
                }
            }
            p.setStyle(Paint.Style.STROKE);
        }
        boolean more = false;
        for (int i = 0; i < taps.size(); i++) {
            if (now - (long) taps.get(i)[2] <= life) {
                more = true;
            }
        }
        if (!more) {
            taps.clear();
        }
        long tlife = fx == 3 ? 380 : (fx == 1 ? 160 : 260);
        for (int i = trail.size() - 1; i >= 0; i--) {
            if (now - (long) trail.get(i)[2] > tlife) {
                trail.remove(i);
            }
        }
        if (more || trail.size() > 1) {
            postInvalidateOnAnimation();
        }
    }

    static Touch attach(ViewGroup root, int hue) {
        try {
            Touch t = new Touch(root.getContext());
            t.accent(Color.HSVToColor(new float[]{hue % 360, 0.72f, 1f}));
            root.addView(t, new android.widget.FrameLayout.LayoutParams(-1, -1));
            final Touch ft = t;
            root.getViewTreeObserver().addOnGlobalFocusChangeListener(new ViewTreeObserver.OnGlobalFocusChangeListener() {
                public void onGlobalFocusChanged(View oldFocus, View newFocus) {
                    ft.focusBounce(newFocus);
                }
            });
            return t;
        } catch (Throwable x) {
            return null;
        }
    }
}

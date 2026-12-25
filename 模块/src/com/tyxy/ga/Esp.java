package com.tyxy.ga;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import java.util.ArrayList;

public class Esp {

    public static class It {
        public int t;
        public float a;
        public float b;
        public float c;
        public float d;
        public int color;
        public float size;
        public String text;
    }

    public static final ArrayList<It> ITEMS = new ArrayList<It>();

    public static volatile boolean enabled;
    public static volatile boolean cross;
    public static volatile int crossColor = 0xFF2EE6A8;
    public static volatile int crossSize = 18;
    public static volatile boolean dotCross = true;

    static V v;
    static final Paint P = new Paint(Paint.ANTI_ALIAS_FLAG);
    static final Paint T = new Paint(Paint.ANTI_ALIAS_FLAG);
    static long last;

    static int dp(float x) {
        try {
            return (int) (x * Res.ctx().getResources().getDisplayMetrics().density + 0.5f);
        } catch (Throwable t) {
            return (int) x;
        }
    }

    public static void attach(Activity a) {
        if (a == null) {
            return;
        }
        try {
            ViewGroup dec = (ViewGroup) a.getWindow().getDecorView();
            if (v != null && v.getParent() == dec) {
                v.invalidate();
                return;
            }
            if (v != null && v.getParent() != null) {
                ((ViewGroup) v.getParent()).removeView(v);
            }
        } catch (Throwable t) {
            return;
        }
        try {
            ViewGroup dec = (ViewGroup) a.getWindow().getDecorView();
            V nv = new V(a);
            nv.setClickable(false);
            nv.setFocusable(false);
            nv.setFocusableInTouchMode(false);
            nv.setLayerType(View.LAYER_TYPE_HARDWARE, null);
            dec.addView(nv, new FrameLayout.LayoutParams(-1, -1));
            v = nv;
        } catch (Throwable t) {
            v = null;
        }
    }

    public static void detach() {
        try {
            if (v != null && v.getParent() != null) {
                ((ViewGroup) v.getParent()).removeView(v);
            }
        } catch (Throwable t) {
        }
        v = null;
    }

    public static void on(boolean b) {
        enabled = b;
        if (!b) {
            clear();
        }
        frame();
    }

    public static void clear() {
        synchronized (ITEMS) {
            ITEMS.clear();
        }
    }

    public static int count() {
        synchronized (ITEMS) {
            return ITEMS.size();
        }
    }

    static It add(int t) {
        It i = new It();
        i.t = t;
        i.color = 0xFF2EE6A8;
        i.size = 12;
        synchronized (ITEMS) {
            if (ITEMS.size() > 4000) {
                ITEMS.clear();
            }
            ITEMS.add(i);
        }
        return i;
    }

    public static void dot(float x, float y, int color, float r) {
        It i = add(1);
        i.a = x;
        i.b = y;
        i.c = r <= 0 ? 4 : r;
        i.color = color;
    }

    public static void box(float x1, float y1, float x2, float y2, int color, float thick) {
        It i = add(2);
        i.a = Math.min(x1, x2);
        i.b = Math.min(y1, y2);
        i.c = Math.abs(x2 - x1);
        i.d = Math.abs(y2 - y1);
        i.color = color;
        i.size = thick <= 0 ? 2 : thick;
    }

    public static void line(float x1, float y1, float x2, float y2, int color, float thick) {
        It i = add(3);
        i.a = x1;
        i.b = y1;
        i.c = x2;
        i.d = y2;
        i.color = color;
        i.size = thick <= 0 ? 2 : thick;
    }

    public static void text(float x, float y, String s, int color, float size) {
        It i = add(4);
        i.a = x;
        i.b = y;
        i.text = s == null ? "" : s;
        i.color = color;
        i.size = size <= 0 ? 12 : size;
    }

    public static void health(float x, float y, float w, float h, float ratio, int color) {
        It i = add(5);
        i.a = x;
        i.b = y;
        i.c = w;
        i.d = h;
        i.size = ratio < 0 ? 0 : (ratio > 1 ? 1 : ratio);
        i.color = color;
    }

    public static void frame() {
        V x = v;
        if (x != null) {
            x.postInvalidateOnAnimation();
        }
    }

    public static class V extends View {
        V(Context c) {
            super(c);
            setWillNotDraw(false);
        }

        protected void onDraw(Canvas canvas) {
            try {
                long now = System.currentTimeMillis();
                if (now - last < 8) {
                    postInvalidateOnAnimation();
                    return;
                }
                last = now;
                if (cross) {
                    float cx = getWidth() / 2f;
                    float cy = getHeight() / 2f;
                    float r = dp(crossSize);
                    P.setStyle(Paint.Style.STROKE);
                    P.setStrokeWidth(dp(2));
                    P.setColor(crossColor);
                    canvas.drawCircle(cx, cy, r, P);
                    canvas.drawLine(cx - r * 1.8f, cy, cx - r * 0.4f, cy, P);
                    canvas.drawLine(cx + r * 0.4f, cy, cx + r * 1.8f, cy, P);
                    canvas.drawLine(cx, cy - r * 1.8f, cx, cy - r * 0.4f, P);
                    canvas.drawLine(cx, cy + r * 0.4f, cx, cy + r * 1.8f, P);
                    if (dotCross) {
                        P.setStyle(Paint.Style.FILL);
                        canvas.drawCircle(cx, cy, dp(1.5f), P);
                    }
                }
                if (!enabled) {
                    postInvalidateOnAnimation();
                    return;
                }
                synchronized (ITEMS) {
                    for (int k = 0; k < ITEMS.size(); k++) {
                        It i = ITEMS.get(k);
                        if (i.t == 1) {
                            P.setStyle(Paint.Style.FILL);
                            P.setColor(i.color);
                            canvas.drawCircle(i.a, i.b, i.c, P);
                        } else if (i.t == 2) {
                            P.setStyle(Paint.Style.STROKE);
                            P.setStrokeWidth(i.size);
                            P.setColor(i.color);
                            canvas.drawRect(i.a, i.b, i.a + i.c, i.b + i.d, P);
                        } else if (i.t == 3) {
                            P.setStyle(Paint.Style.STROKE);
                            P.setStrokeWidth(i.size);
                            P.setColor(i.color);
                            canvas.drawLine(i.a, i.b, i.c, i.d, P);
                        } else if (i.t == 4) {
                            T.setColor(i.color);
                            T.setTextSize(dp(i.size));
                            canvas.drawText(i.text, i.a, i.b, T);
                        } else if (i.t == 5) {
                            P.setStyle(Paint.Style.FILL);
                            P.setColor(0x66000000);
                            canvas.drawRect(i.a, i.b, i.a + i.c, i.b + i.d, P);
                            P.setColor(i.color);
                            float hh = i.d * i.size;
                            canvas.drawRect(i.a, i.b + (i.d - hh), i.a + i.c, i.b + i.d, P);
                        }
                    }
                }
                postInvalidateOnAnimation();
            } catch (Throwable t) {
            }
        }
    }
}
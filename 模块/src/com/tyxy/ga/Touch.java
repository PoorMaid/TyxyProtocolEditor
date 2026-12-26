package com.tyxy.ga;

import android.os.Handler;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import java.util.Random;

public class Touch {

    static volatile View root;
    static final Handler H = Work.H;
    static final Random RND = new Random();

    public static volatile int offX;
    public static volatile int offY;
    public static volatile int jitter;
    public static volatile int rapidMs = 60;
    public static volatile boolean rapidOn;
    public static volatile float rx = -1;
    public static volatile float ry = -1;
    static Runnable rap;

    public static void load() {
        try {
            String t = Cfg.DIR == null ? "" : Cfg.read(new java.io.File(Cfg.DIR, "touch.txt"));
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
                if (key.equals("offX")) {
                    offX = Integer.parseInt(v);
                } else if (key.equals("offY")) {
                    offY = Integer.parseInt(v);
                } else if (key.equals("jitter")) {
                    jitter = Integer.parseInt(v);
                } else if (key.equals("rapid")) {
                    rapidMs = Integer.parseInt(v);
                }
            }
        } catch (Throwable t) {
        }
    }

    public static void save() {
        try {
            Cfg.save("touch.txt", "offX=" + offX + "\noffY=" + offY + "\njitter=" + jitter + "\nrapid=" + rapidMs + "\n");
        } catch (Throwable t) {
        }
    }

    public static void bind(ViewGroup dec) {
        View t = dec;
        try {
            if (dec.getChildCount() > 0) {
                t = dec.getChildAt(0);
            }
        } catch (Throwable e) {
        }
        root = t;
    }

    public static boolean ready() {
        return root != null;
    }

    public static void release() {
        root = null;
    }

    public static int sw() {
        try {
            return root.getWidth();
        } catch (Throwable t) {
            return 0;
        }
    }

    public static int sh() {
        try {
            return root.getHeight();
        } catch (Throwable t) {
            return 0;
        }
    }

    public static void setPoint(float x, float y) {
        rx = x;
        ry = y;
    }

    static float jx(float x) {
        float v = x + offX;
        if (jitter > 0) {
            v += RND.nextInt(jitter * 2 + 1) - jitter;
        }
        return v;
    }

    static float jy(float y) {
        float v = y + offY;
        if (jitter > 0) {
            v += RND.nextInt(jitter * 2 + 1) - jitter;
        }
        return v;
    }

    public static void tap(final float x, final float y) {
        tapFor(x, y, 48);
    }

    public static void tapFor(final float x, final float y, final int ms) {
        H.post(new Runnable() {
            public void run() {
                long t = SystemClock.uptimeMillis();
                send(MotionEvent.ACTION_DOWN, jx(x), jy(y), t, t);
                send(MotionEvent.ACTION_UP, jx(x), jy(y), t, t + ms);
            }
        });
    }

    public static void swipe(final float x1, final float y1, final float x2, final float y2, final int ms) {
        final int dur = ms < 60 ? 60 : ms;
        H.post(new Runnable() {
            public void run() {
                try {
                    final long t = SystemClock.uptimeMillis();
                    final int steps = Math.max(3, dur / 16);
                    send(MotionEvent.ACTION_DOWN, jx(x1), jy(y1), t, t);
                    for (int i = 1; i <= steps; i++) {
                        final int k = i;
                        H.postDelayed(new Runnable() {
                            public void run() {
                                try {
                                    float f = k / (float) steps;
                                    float x = x1 + (x2 - x1) * f;
                                    float y = y1 + (y2 - y1) * f;
                                    if (k < steps) {
                                        send(MotionEvent.ACTION_MOVE, jx(x), jy(y), t, t + (long) (dur * f));
                                    } else {
                                        send(MotionEvent.ACTION_UP, jx(x), jy(y), t, t + dur);
                                    }
                                } catch (Throwable t0) {
                                }
                            }
                        }, (long) (dur * i / (float) steps));
                    }
                } catch (Throwable t1) {
                }
            }
        });
    }

    public static void rapid(final boolean on) {
        rapidOn = on;
        H.post(new Runnable() {
            public void run() {
                if (rap != null) {
                    H.removeCallbacks(rap);
                    rap = null;
                }
                if (!on) {
                    return;
                }
                rap = new Runnable() {
                    public void run() {
                        if (!rapidOn) {
                            return;
                        }
                        try {
                            float x = rx >= 0 ? rx : sw() / 2f;
                            float y = ry >= 0 ? ry : sh() / 2f;
                            tapFor(x, y, 30);
                        } catch (Throwable t) {
                        }
                        H.postDelayed(this, Math.max(20, rapidMs));
                    }
                };
                H.post(rap);
            }
        });
    }

    public static int rand(int a, int b) {
        if (b <= a) {
            return a;
        }
        return a + RND.nextInt(b - a + 1);
    }

    public static void multiTap(final float[] xs, final float[] ys, final int hold) {
        final int n = Math.min(xs.length, ys.length);
        if (n <= 0) {
            return;
        }
        H.post(new Runnable() {
            public void run() {
                View v = root;
                if (v == null) {
                    return;
                }
                int[] loc = new int[2];
                v.getLocationOnScreen(loc);
                long t = SystemClock.uptimeMillis();
                int dur = hold < 40 ? 40 : hold;
                MotionEvent.PointerProperties[] pp = new MotionEvent.PointerProperties[n];
                MotionEvent.PointerCoords[] pc = new MotionEvent.PointerCoords[n];
                for (int i = 0; i < n; i++) {
                    pp[i] = new MotionEvent.PointerProperties();
                    pp[i].id = i;
                    pp[i].toolType = MotionEvent.TOOL_TYPE_FINGER;
                    pc[i] = new MotionEvent.PointerCoords();
                    pc[i].x = xs[i] - loc[0];
                    pc[i].y = ys[i] - loc[1];
                    pc[i].pressure = 1f;
                    pc[i].size = 1f;
                }
                push(t, MotionEvent.ACTION_DOWN, 1, pp, pc, v, t);
                for (int i = 1; i < n; i++) {
                    push(t, MotionEvent.ACTION_POINTER_DOWN | (i << MotionEvent.ACTION_POINTER_INDEX_SHIFT), i + 1, pp, pc, v, t + 20);
                }
                for (int i = n - 1; i >= 1; i--) {
                    push(t, MotionEvent.ACTION_POINTER_UP | (i << MotionEvent.ACTION_POINTER_INDEX_SHIFT), n, pp, pc, v, t + dur);
                }
                push(t, MotionEvent.ACTION_UP, 1, pp, pc, v, t + dur + 20);
            }
        });
    }

    static void push(long down, int action, int n, MotionEvent.PointerProperties[] pp, MotionEvent.PointerCoords[] pc, View v, long when) {
        try {
            MotionEvent e = MotionEvent.obtain(down, when, action, n, pp, pc, 0, 0, 1f, 1f, 0, 0,
                    InputDevice.SOURCE_TOUCHSCREEN, 0);
            if (e != null) {
                e.setSource(InputDevice.SOURCE_TOUCHSCREEN);
                v.dispatchTouchEvent(e);
                e.recycle();
            }
        } catch (Throwable t) {
        }
    }

    public static void tapH(final float x, final float y) {
        final int dur = rand(45, 120);
        H.post(new Runnable() {
            public void run() {
                long t = SystemClock.uptimeMillis();
                float mx = x + rand(-2, 2);
                float my = y + rand(-2, 2);
                send(MotionEvent.ACTION_DOWN, jx(x), jy(y), t, t);
                send(MotionEvent.ACTION_MOVE, jx(mx), jy(my), t, t + dur / 2);
                send(MotionEvent.ACTION_UP, jx(mx), jy(my), t, t + dur);
            }
        });
    }

    public static void longPress(final float x, final float y, final int ms) {
        final int dur = ms < 300 ? 300 : ms;
        H.post(new Runnable() {
            public void run() {
                long t = SystemClock.uptimeMillis();
                send(MotionEvent.ACTION_DOWN, jx(x), jy(y), t, t);
                send(MotionEvent.ACTION_UP, jx(x), jy(y), t, t + dur);
            }
        });
    }

    public static void doubleTap(final float x, final float y) {
        H.post(new Runnable() {
            public void run() {
                long t = SystemClock.uptimeMillis();
                send(MotionEvent.ACTION_DOWN, jx(x), jy(y), t, t);
                send(MotionEvent.ACTION_UP, jx(x), jy(y), t, t + rand(40, 70));
                final long t2 = t + rand(90, 150);
                H.postDelayed(new Runnable() {
                    public void run() {
                        send(MotionEvent.ACTION_DOWN, jx(x), jy(y), t2, t2);
                        send(MotionEvent.ACTION_UP, jx(x), jy(y), t2, t2 + rand(40, 70));
                    }
                }, 130);
            }
        });
    }

    public static void swipeH(final float x1, final float y1, final float x2, final float y2, final int ms) {
        final int dur = ms < 80 ? 80 : ms;
        H.post(new Runnable() {
            public void run() {
                final long t = SystemClock.uptimeMillis();
                final int steps = Math.max(6, dur / 16);
                float dx = x2 - x1;
                float dy = y2 - y1;
                final float cx = x1 + dx / 2 + rand(-30, 30);
                final float cy = y1 + dy / 2 + rand(-30, 30);
                send(MotionEvent.ACTION_DOWN, jx(x1), jy(y1), t, t);
                for (int i = 1; i <= steps; i++) {
                    final int k = i;
                    H.postDelayed(new Runnable() {
                        public void run() {
                            float f = k / (float) steps;
                            float u = 1 - f;
                            float px = u * u * x1 + 2 * u * f * cx + f * f * x2;
                            float py = u * u * y1 + 2 * u * f * cy + f * f * y2;
                            if (k < steps) {
                                send(MotionEvent.ACTION_MOVE, jx(px), jy(py), t, t + (long) (dur * f));
                            } else {
                                send(MotionEvent.ACTION_UP, jx(px), jy(py), t, t + dur);
                            }
                        }
                    }, (long) (dur * i / (float) steps + rand(0, 8)));
                }
            }
        });
    }

    static void send(int action, float sx, float sy, long down, long when) {
        View v = root;
        if (v == null) {
            return;
        }
        try {
            int[] loc = new int[2];
            v.getLocationOnScreen(loc);
            float x = sx - loc[0];
            float y = sy - loc[1];
            MotionEvent e = MotionEvent.obtain(down, when, action, x, y, 0);
            e.setSource(InputDevice.SOURCE_TOUCHSCREEN);
            v.dispatchTouchEvent(e);
            e.recycle();
        } catch (Throwable t) {
        }
    }
}
package com.tyxy.ga;

import android.app.Activity;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;

public class Macro {

    public static final int TAP = 0;
    public static final int LONG = 1;
    public static final int SWIPE = 2;
    public static final int MULTI = 3;
    public static final int WAIT = 4;

    public static class Step {
        public int t;
        public float[] a = new float[0];
        public int dur;
        public int wait = 120;

        public String text() {
            if (t == TAP) {
                return "点 " + (int) a[0] + "," + (int) a[1] + "  按" + dur + "ms 后等" + wait + "ms";
            }
            if (t == LONG) {
                return "长按 " + (int) a[0] + "," + (int) a[1] + "  " + dur + "ms 后等" + wait + "ms";
            }
            if (t == SWIPE) {
                return "滑 " + (int) a[0] + "," + (int) a[1] + " → " + (int) a[2] + "," + (int) a[3] + "  " + dur + "ms";
            }
            if (t == MULTI) {
                return "同时点 " + pairs() + "  按" + dur + "ms";
            }
            return "等 " + dur + "ms";
        }

        public String pairs() {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i + 1 < a.length; i += 2) {
                if (i > 0) {
                    b.append(" + ");
                }
                b.append((int) a[i]).append(',').append((int) a[i + 1]);
            }
            return b.toString();
        }

        public String line() {
            StringBuilder b = new StringBuilder();
            String k = t == TAP ? "TAP" : t == LONG ? "LONG" : t == SWIPE ? "SWIPE" : t == MULTI ? "MULTI" : "WAIT";
            b.append(k).append(' ').append(dur).append(' ').append(wait);
            for (int i = 0; i < a.length; i++) {
                b.append(' ').append((int) a[i]);
            }
            return b.toString();
        }

        public static Step parse(String s) {
            String[] p = s.trim().split("\\s+");
            if (p.length < 3) {
                return null;
            }
            Step x = new Step();
            String k = p[0];
            if ("TAP".equals(k)) {
                x.t = TAP;
            } else if ("LONG".equals(k)) {
                x.t = LONG;
            } else if ("SWIPE".equals(k)) {
                x.t = SWIPE;
            } else if ("MULTI".equals(k)) {
                x.t = MULTI;
            } else if ("WAIT".equals(k)) {
                x.t = WAIT;
            } else {
                return null;
            }
            try {
                x.dur = Integer.parseInt(p[1]);
                x.wait = Integer.parseInt(p[2]);
                int n = p.length - 3;
                x.a = new float[n];
                for (int i = 0; i < n; i++) {
                    x.a[i] = Float.parseFloat(p[3 + i]);
                }
            } catch (Throwable t) {
                return null;
            }
            if (x.t != WAIT && x.a.length < 2) {
                return null;
            }
            return x;
        }
    }

    public static final ArrayList<Step> steps = new ArrayList<Step>();
    public static int repeat = 1;
    public static int gap = 300;
    static volatile boolean run;
    static volatile boolean stopFlag;

    public static boolean running() {
        return run;
    }

    static File file(Activity a) {
        File d = new File(a.getFilesDir(), "tyxy");
        if (!d.exists()) {
            d.mkdirs();
        }
        return new File(d, "macro.txt");
    }

    public static void load(Activity a) {
        steps.clear();
        repeat = 1;
        gap = 300;
        try {
            File f = file(a);
            if (!f.exists()) {
                return;
            }
            byte[] b = new byte[(int) f.length()];
            FileInputStream fi = new FileInputStream(f);
            fi.read(b);
            fi.close();
            String[] ls = new String(b, "UTF-8").split("\n");
            for (int i = 0; i < ls.length; i++) {
                String s = ls[i].trim();
                if (s.startsWith("@repeat ")) {
                    repeat = (int) Double.parseDouble(s.substring(8).trim());
                } else if (s.startsWith("@gap ")) {
                    gap = (int) Double.parseDouble(s.substring(5).trim());
                } else if (s.length() > 0) {
                    Step x = Step.parse(s);
                    if (x != null) {
                        steps.add(x);
                    }
                }
            }
        } catch (Throwable t) {
        }
    }

    public static void save(Activity a) {
        try {
            StringBuilder b = new StringBuilder();
            b.append("@repeat ").append(repeat).append('\n');
            b.append("@gap ").append(gap).append('\n');
            for (int i = 0; i < steps.size(); i++) {
                b.append(steps.get(i).line()).append('\n');
            }
            FileOutputStream fo = new FileOutputStream(file(a));
            fo.write(b.toString().getBytes("UTF-8"));
            fo.flush();
            fo.close();
        } catch (Throwable t) {
        }
    }

    public static void addTap(float x, float y, int dur, int wait) {
        Step s = new Step();
        s.t = TAP;
        s.a = new float[]{x, y};
        s.dur = dur;
        s.wait = wait;
        steps.add(s);
    }

    public static void addLong(float x, float y, int dur, int wait) {
        Step s = new Step();
        s.t = LONG;
        s.a = new float[]{x, y};
        s.dur = dur;
        s.wait = wait;
        steps.add(s);
    }

    public static void addSwipe(float x1, float y1, float x2, float y2, int dur, int wait) {
        Step s = new Step();
        s.t = SWIPE;
        s.a = new float[]{x1, y1, x2, y2};
        s.dur = dur;
        s.wait = wait;
        steps.add(s);
    }

    public static void addMulti(float[] xs, float[] ys, int dur, int wait) {
        Step s = new Step();
        s.t = MULTI;
        s.a = new float[xs.length + ys.length];
        for (int i = 0; i < xs.length; i++) {
            s.a[i * 2] = xs[i];
            s.a[i * 2 + 1] = ys[i];
        }
        s.dur = dur;
        s.wait = wait;
        steps.add(s);
    }

    public static void addWait(int ms) {
        Step s = new Step();
        s.t = WAIT;
        s.dur = ms;
        s.wait = 0;
        steps.add(s);
    }

    public static void one(Step s) {
        exec(s);
    }

    public static boolean start() {
        if (run || steps.isEmpty()) {
            return false;
        }
        stopFlag = false;
        run = true;
        Thread mc = new Thread(new Runnable() {
            public void run() {
                int rep = repeat <= 0 ? 1000000 : repeat;
                ArrayList<Step> snap;
                synchronized (steps) {
                    snap = new ArrayList<Step>(steps);
                }
                try {
                    for (int k = 0; k < rep && !stopFlag; k++) {
                        for (int i = 0; i < snap.size() && !stopFlag; i++) {
                            Step s = snap.get(i);
                            exec(s);
                            int w = s.wait;
                            if (w > 0) {
                                sleep(w);
                            }
                        }
                        if (gap > 0) {
                            sleep(gap);
                        }
                    }
                } finally {
                    run = false;
                }
            }
        }, "tyxy-macro");
        mc.setDaemon(true);
        mc.start();
        return true;
    }

    static void exec(Step s) {
        if (s.t == TAP) {
            Touch.tapH(s.a[0], s.a[1]);
            sleep(s.dur);
        } else if (s.t == LONG) {
            Touch.longPress(s.a[0], s.a[1], s.dur);
            sleep(s.dur);
        } else if (s.t == SWIPE) {
            Touch.swipeH(s.a[0], s.a[1], s.a[2], s.a[3], s.dur);
            sleep(s.dur);
        } else if (s.t == MULTI) {
            int n = s.a.length / 2;
            float[] xs = new float[n];
            float[] ys = new float[n];
            for (int i = 0; i < n; i++) {
                xs[i] = s.a[i * 2];
                ys[i] = s.a[i * 2 + 1];
            }
            Touch.multiTap(xs, ys, s.dur);
            sleep(s.dur);
        } else {
            sleep(s.dur);
        }
    }

    static void sleep(int ms) {
        if (ms <= 0) {
            return;
        }
        double sc = Speed.scale;
        boolean hooked = Speed.sleepHooked();
        long real = (!hooked && sc > 0 && sc != 1.0) ? (long) (ms / sc) : ms;
        if (real < 1) {
            real = 1;
        }
        long left = real;
        while (left > 0 && !stopFlag) {
            long c = Math.min(left, 50);
            try {
                Thread.sleep(c);
            } catch (Throwable t) {
            }
            left -= c;
        }
    }

    public static void stop() {
        stopFlag = true;
    }

    public static String toScript() {
        StringBuilder b = new StringBuilder();
        boolean loop = repeat > 1;
        if (loop) {
            b.append("for i = 1, ").append(repeat <= 0 ? 1000000 : repeat).append(" do\n");
        }
        for (int i = 0; i < steps.size(); i++) {
            Step s = steps.get(i);
            if (s.t == TAP) {
                b.append("tapH(").append((int) s.a[0]).append(", ").append((int) s.a[1]).append(")\n");
                b.append("sleep(").append(Math.max(s.dur, s.wait)).append(")\n");
            } else if (s.t == LONG) {
                b.append("longPress(").append((int) s.a[0]).append(", ").append((int) s.a[1]).append(", ").append(s.dur).append(")\n");
                b.append("sleep(").append(Math.max(s.dur, s.wait)).append(")\n");
            } else if (s.t == SWIPE) {
                b.append("swipeH(").append((int) s.a[0]).append(", ").append((int) s.a[1]).append(", ")
                        .append((int) s.a[2]).append(", ").append((int) s.a[3]).append(", ").append(s.dur).append(")\n");
                b.append("sleep(").append(Math.max(s.dur, s.wait)).append(")\n");
            } else if (s.t == MULTI) {
                b.append("multiTap(").append(s.dur);
                for (int k = 0; k < s.a.length; k++) {
                    b.append(", ").append((int) s.a[k]);
                }
                b.append(")\n");
                b.append("sleep(").append(Math.max(s.dur, s.wait)).append(")\n");
            } else {
                b.append("sleep(").append(s.dur).append(")\n");
            }
        }
        if (loop) {
            if (gap > 0) {
                b.append("sleep(").append(gap).append(")\n");
            }
            b.append("end\n");
        }
        return b.toString();
    }

    public static String dump() {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < steps.size(); i++) {
            b.append(i + 1).append(". ").append(steps.get(i).text()).append('\n');
        }
        return b.toString();
    }
}
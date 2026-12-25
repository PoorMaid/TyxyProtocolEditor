package com.tyxy.ga;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;

public class Speed {

    public static volatile double scale = 1.0;
    public static volatile boolean paused;
    static long w0;
    static long e0;
    static long n0;
    static long en0;
    static long pw;
    static long pe;
    static boolean installed;
    static volatile boolean sleepHooked;
    static volatile boolean clockHooked;
    static volatile boolean nanoHooked;
    static volatile boolean clockApi;

    static boolean ours() {
        try {
            Thread t = Thread.currentThread();
            String n = t.getName();
            if (n == null) {
                return false;
            }
            return n.startsWith("tyxy-") || n.startsWith("Finalizer") || n.startsWith("ReferenceQueue");
        } catch (Throwable e) {
            return false;
        }
    }

    static boolean skipSleep() {
        try {
            Thread t = Thread.currentThread();
            String n = t.getName();
            if (n == null) {
                return false;
            }
            return n.equals("main") || n.startsWith("tyxy-") || n.startsWith("Finalizer") || n.startsWith("ReferenceQueue");
        } catch (Throwable e) {
            return false;
        }
    }

    public static void install() {
        if (installed) {
            return;
        }
        installed = true;
        w0 = System.currentTimeMillis();
        e0 = android.os.SystemClock.elapsedRealtime();
        n0 = System.nanoTime();
        en0 = android.os.SystemClock.elapsedRealtimeNanos();
        try {
            XposedHelpers.findAndHookMethod(System.class, "currentTimeMillis", new XC_MethodHook() {
                protected void beforeHookedMethod(MethodHookParam p) {
                    if (scale == 1.0 && !paused) {
                        return;
                    }
                    if (ours()) {
                        return;
                    }
                    p.setResult(Long.valueOf(now()));
                }
            });
            clockHooked = true;
            Matrix.add("Speed", "System#currentTimeMillis", true, true, null);
        } catch (Throwable t) {
            Matrix.add("Speed", "System#currentTimeMillis", true, false, String.valueOf(t));
        }
        try {
            XposedHelpers.findAndHookMethod(System.class, "nanoTime", new XC_MethodHook() {
                protected void beforeHookedMethod(MethodHookParam p) {
                    if (scale == 1.0 && !paused) {
                        return;
                    }
                    if (ours()) {
                        return;
                    }
                    p.setResult(Long.valueOf(nano()));
                }
            });
            nanoHooked = true;
            Matrix.add("Speed", "System#nanoTime", true, true, null);
        } catch (Throwable t) {
            Matrix.add("Speed", "System#nanoTime", true, false, String.valueOf(t));
        }
        try {
            XposedHelpers.findAndHookMethod(android.os.SystemClock.class, "uptimeMillis", new XC_MethodHook() {
                protected void beforeHookedMethod(MethodHookParam p) {
                    if (scale == 1.0 && !paused) {
                        return;
                    }
                    if (ours()) {
                        return;
                    }
                    p.setResult(Long.valueOf(up()));
                }
            });
            clockApi = true;
            Matrix.add("Speed", "SystemClock#uptimeMillis", true, true, null);
        } catch (Throwable t) {
            Matrix.add("Speed", "SystemClock#uptimeMillis", true, false, String.valueOf(t));
        }
        try {
            XposedHelpers.findAndHookMethod(Thread.class, "sleep", long.class, new XC_MethodHook() {
                protected void beforeHookedMethod(MethodHookParam p) {
                    if (scale == 1.0 || paused || skipSleep()) {
                        return;
                    }
                    try {
                        long ms = ((Long) p.args[0]).longValue();
                        p.args[0] = Long.valueOf(Math.max(1L, (long) (ms / scale)));
                    } catch (Throwable t) {
                    }
                }
            });
            sleepHooked = true;
            Matrix.add("Speed", "Thread#sleep", true, true, null);
        } catch (Throwable t) {
            Matrix.add("Speed", "Thread#sleep", true, false, String.valueOf(t));
        }
        try {
            XposedHelpers.findAndHookMethod(android.os.SystemClock.class, "sleep", long.class, new XC_MethodHook() {
                protected void beforeHookedMethod(MethodHookParam p) {
                    if (scale == 1.0 || paused || skipSleep()) {
                        return;
                    }
                    try {
                        long ms = ((Long) p.args[0]).longValue();
                        p.args[0] = Long.valueOf(Math.max(1L, (long) (ms / scale)));
                    } catch (Throwable t) {
                    }
                }
            });
            Matrix.add("Speed", "SystemClock#sleep", true, true, null);
        } catch (Throwable t) {
            Matrix.add("Speed", "SystemClock#sleep", true, false, String.valueOf(t));
        }
    }

    public static boolean sleepHooked() {
        return sleepHooked;
    }

    public static long now() {
        if (paused) {
            return pw;
        }
        long el = android.os.SystemClock.elapsedRealtime();
        return w0 + (long) ((el - e0) * scale);
    }

    public static long up() {
        return now();
    }

    public static long nano() {
        if (paused) {
            return pw * 1000000L;
        }
        long el = android.os.SystemClock.elapsedRealtimeNanos();
        return n0 + (long) ((el - en0) * scale);
    }

    public static void set(double f) {
        if (f < 0.05) {
            f = 0.05;
        }
        if (f > 20) {
            f = 20;
        }
        scale = f;
        if (Native.ok && !Native.lite) {
            try {
                Native.speed((int) Math.round(f * 1000));
            } catch (Throwable t) {
            }
        }
    }

    public static void pause(boolean b) {
        if (b == paused) {
            return;
        }
        if (b) {
            pw = now();
            pe = android.os.SystemClock.elapsedRealtime();
            paused = true;
        } else {
            long el = android.os.SystemClock.elapsedRealtime();
            e0 += (el - pe);
            paused = false;
        }
    }

    public static String state() {
        if (paused) {
            return "已暂停";
        }
        if (scale == 1.0) {
            return "正常";
        }
        return "x" + (scale == Math.floor(scale) ? String.valueOf((long) scale) : String.valueOf(scale));
    }
}
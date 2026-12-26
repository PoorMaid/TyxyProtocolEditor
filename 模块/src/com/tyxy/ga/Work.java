package com.tyxy.ga;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class Work {

    public static final String[] LV = new String[]{"省电", "标准", "性能"};
    static final int[] LV_CORE = new int[]{2, 3, 6};
    public static int CORE = 3;
    static int lv = 1;
    static final int MAXQ = 96;
    static final AtomicInteger SEQ = new AtomicInteger(1);
    static ThreadPoolExecutor EX = build(3, 64);
    static ThreadPoolExecutor IOEX = build(1, 16);

    static ThreadPoolExecutor build(int core, int cap) {
        ThreadPoolExecutor ex = new ThreadPoolExecutor(core, core, 30L, TimeUnit.SECONDS,
                new LinkedBlockingQueue<Runnable>(cap), new ThreadFactory() {
                    public Thread newThread(Runnable r) {
                        Thread t = new Thread(r, "tyxy-work-" + SEQ.getAndIncrement());
                        t.setDaemon(true);
                        t.setPriority(Thread.NORM_PRIORITY - 1);
                        return t;
                    }
                }, new ThreadPoolExecutor.AbortPolicy());
        ex.allowCoreThreadTimeOut(true);
        return ex;
    }

    public static String levelName() {
        if (lv < 0 || lv >= LV.length) {
            return LV[1];
        }
        return LV[lv];
    }

    public static void loadLevel() {
        try {
            lv = Cfg.getInt("worklv", 1);
        } catch (Throwable t) {
            lv = 1;
        }
        if (lv < 0 || lv >= LV.length) {
            lv = 1;
        }
        CORE = LV_CORE[lv];
        try {
            ThreadPoolExecutor old = EX;
            EX = build(CORE, 64);
            if (old != null) {
                old.shutdown();
            }
        } catch (Throwable t) {
        }
    }

    public static void setLevel(int i) {
        if (i < 0 || i >= LV.length) {
            return;
        }
        lv = i;
        CORE = LV_CORE[lv];
        try {
            Cfg.put("worklv", String.valueOf(lv));
        } catch (Throwable t) {
        }
        try {
            ThreadPoolExecutor old = EX;
            EX = build(CORE, 64);
            old.shutdown();
        } catch (Throwable t) {
        }
    }

    public static void nextLevel() {
        setLevel((lv + 1) % LV.length);
    }
    public static final Handler H = new Handler(Looper.getMainLooper());

    public static int busy() {
        try {
            return EX.getActiveCount();
        } catch (Throwable t) {
            return -1;
        }
    }

    public static int queued() {
        try {
            return EX.getQueue().size();
        } catch (Throwable t) {
            return -1;
        }
    }

    static long warnAt;

    public static boolean full() {
        int q = queued();
        if (q > MAXQ && System.currentTimeMillis() - warnAt > 10000) {
            warnAt = System.currentTimeMillis();
            try {
                Panel.log("后台积压 " + q + " 项，活跃 " + busy() + " 线程");
            } catch (Throwable t) {
            }
        }
        return false;
    }

    public static void run(final Runnable r, final String tag) {
        full();
        try {
            EX.execute(new Runnable() {
                public void run() {
                    Thread ct = Thread.currentThread();
                    String old = ct.getName();
                    if (tag != null && tag.length() > 0) {
                        ct.setName(tag);
                    }
                    try {
                        r.run();
                    } catch (Throwable t) {
                        try {
                            Panel.log("后台出错 " + tag + " " + t);
                        } catch (Throwable t2) {
                        }
                    } finally {
                        ct.setName(old);
                    }
                }
            });
        } catch (Throwable t) {
            fallback(r, tag, "后台");
        }
    }

    static void fallback(final Runnable r, final String tag, final String who) {
        if (r == null) {
            return;
        }
        Thread t2 = new Thread(new Runnable() {
            public void run() {
                try {
                    r.run();
                } catch (Throwable x) {
                    try {
                        Panel.log(who + " 兜底出错 " + tag + " " + x);
                    } catch (Throwable x2) {
                    }
                }
            }
        }, "tyxy-work-fallback-" + SEQ.getAndIncrement());
        t2.setDaemon(true);
        t2.start();
    }

    public static void run(final Runnable r) {
        run(r, null);
    }

    public static void bg(final Runnable r) {
        run(r, null);
    }

    public static void io(final Runnable r, final String tag) {
        full();
        try {
            IOEX.execute(new Runnable() {
                public void run() {
                    Thread ct = Thread.currentThread();
                    String old = ct.getName();
                    if (tag != null && tag.length() > 0) {
                        ct.setName(tag);
                    }
                    try {
                        r.run();
                    } catch (Throwable t) {
                        try {
                            Panel.log("IO 出错 " + tag + " " + t);
                        } catch (Throwable t2) {
                        }
                    } finally {
                        ct.setName(old);
                    }
                }
            });
        } catch (Throwable t) {
            fallback(r, tag, "IO");
        }
    }

    public static void io(final Runnable r) {
        io(r, null);
    }

    public static void ui(final Runnable r) {
        try {
            H.post(new Runnable() {
                public void run() {
                    try {
                        r.run();
                    } catch (Throwable t) {
                    }
                }
            });
        } catch (Throwable t) {
        }
    }

    public static void ui(final Runnable r, int delay) {
        try {
            H.postDelayed(new Runnable() {
                public void run() {
                    try {
                        r.run();
                    } catch (Throwable t) {
                    }
                }
            }, delay);
        } catch (Throwable t) {
        }
    }
}
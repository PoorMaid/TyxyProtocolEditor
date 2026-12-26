package com.tyxy.box32;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

public class Perf {

    static final Handler H = new Handler(Looper.getMainLooper());
    static final ThreadFactory FACT = new ThreadFactory() {
        public Thread newThread(Runnable r) {
            Thread t = new Thread(r, "tyxy-box32-bg");
            t.setDaemon(true);
            return t;
        }
    };
    static final ThreadPoolExecutor BG = new ThreadPoolExecutor(3, 3, 20, TimeUnit.SECONDS, new LinkedBlockingQueue<Runnable>(64), FACT);
    static final ThreadPoolExecutor IO = new ThreadPoolExecutor(1, 1, 20, TimeUnit.SECONDS, new LinkedBlockingQueue<Runnable>(16), FACT);
    static final CopyOnWriteArrayList<Runnable> CLEAN = new CopyOnWriteArrayList<Runnable>();

    static {
        BG.allowCoreThreadTimeOut(true);
        IO.allowCoreThreadTimeOut(true);
    }

    public static void post(Runnable r) {
        if (r != null) {
            H.post(r);
        }
    }

    public static void later(Runnable r, long ms) {
        if (r != null) {
            H.postDelayed(r, ms);
        }
    }

    static Runnable wrap(final Runnable r, final String tag) {
        return new Runnable() {
            public void run() {
                try {
                    r.run();
                } catch (Throwable t) {
                    try { Audit.log("后台任务出错 " + tag + " " + t); } catch (Throwable x) {
                    }
                    try { android.util.Log.e("tyxy-box32", String.valueOf(tag), t); } catch (Throwable x) {
                    }
                }
            }
        };
    }

    public static void bg(Runnable r) {
        if (r == null) {
            return;
        }
        try {
            BG.execute(wrap(r, "bg"));
        } catch (Throwable t) {
            Thread t2 = new Thread(wrap(r, "bg"), "tyxy-box32-bg-fallback");
            t2.setDaemon(true);
            t2.start();
        }
    }

    public static void bg(Runnable r, String name) {
        if (r == null) {
            return;
        }
        final String n = name;
        bg(new Runnable() {
            public void run() {
                if (n != null) {
                    Thread.currentThread().setName(n);
                }
                r.run();
            }
        }, name);
    }

    public static void io(Runnable r, String name) {
        io(r);
    }

    public static void io(Runnable r) {
        if (r == null) {
            return;
        }
        try {
            IO.execute(wrap(r, "io"));
        } catch (Throwable t) {
            Thread t2 = new Thread(wrap(r, "io"), "tyxy-box32-io-fallback");
            t2.setDaemon(true);
            t2.start();
        }
    }

    public static void reg(Runnable r) {
        if (r != null && !CLEAN.contains(r)) {
            CLEAN.add(r);
        }
    }

    public static void trim() {
        for (int i = 0; i < CLEAN.size(); i++) {
            try {
                CLEAN.get(i).run();
            } catch (Throwable t) {
            }
        }
    }

    public static String stat() {
        return "后台 3 路 排队 " + BG.getQueue().size() + " 跑着 " + BG.getActiveCount()
                + " · 单线程 排队 " + IO.getQueue().size() + " · 清理器 " + CLEAN.size();
    }
}

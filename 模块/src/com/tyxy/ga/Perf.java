package com.tyxy.ga;

import android.os.Handler;
import android.os.Looper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

public class Perf {

    static final Handler H = new Handler(Looper.getMainLooper());
    static final ThreadPoolExecutor BG = new ThreadPoolExecutor(3, 3, 20, TimeUnit.SECONDS, new LinkedBlockingQueue<Runnable>());
    static final ThreadPoolExecutor IO = new ThreadPoolExecutor(1, 1, 20, TimeUnit.SECONDS, new LinkedBlockingQueue<Runnable>());
    static final ArrayList<Runnable> CLEAN = new ArrayList<Runnable>();

    static {
        BG.allowCoreThreadTimeOut(true);
        IO.allowCoreThreadTimeOut(true);
    }

    public static void post(Runnable r) {
        if (r == null) {
            return;
        }
        try {
            H.post(r);
        } catch (Throwable t) {
            r.run();
        }
    }

    public static void later(Runnable r, long ms) {
        if (r != null) {
            H.postDelayed(r, ms);
        }
    }

    public static void bg(Runnable r) {
        if (r == null) {
            return;
        }
        try {
            BG.execute(r);
        } catch (Throwable t) {
            new Thread(r).start();
        }
    }

    public static void io(Runnable r) {
        if (r == null) {
            return;
        }
        try {
            IO.execute(r);
        } catch (Throwable t) {
            new Thread(r).start();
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

    public static int threadCount() {
        return Thread.activeCount();
    }

    static String sysThreads() {
        try {
            java.io.File f = new java.io.File("/proc/self/status");
            java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(new java.io.FileInputStream(f), "UTF-8"));
            String line;
            while ((line = r.readLine()) != null) {
                if (line.startsWith("Threads:")) {
                    r.close();
                    return line.substring(8).trim();
                }
            }
            r.close();
        } catch (Throwable t) {
        }
        return "?";
    }

    static String tCache = "";
    static long tAt;

    public static String mem() {
        String r = "?";
        try {
            Runtime rt = Runtime.getRuntime();
            long mx = rt.maxMemory() / 1048576L;
            long us = (rt.totalMemory() - rt.freeMemory()) / 1048576L;
            r = "堆 " + us + " / " + mx + " MB";
        } catch (Throwable t) {
        }
        return r;
    }

    public static String threads() {
        if (tCache.length() > 0 && System.currentTimeMillis() - tAt < 5000) {
            return tCache;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("系统线程 ").append(sysThreads()).append(" 个 · JVM 可见 ").append(threadCount());
        try {
            Map<Thread, StackTraceElement[]> all = Thread.getAllStackTraces();
            HashMap<String, Integer> cnt = new HashMap<String, Integer>();
            java.util.Iterator<Thread> it = all.keySet().iterator();
            while (it.hasNext()) {
                Thread t = it.next();
                String nm = t.getName();
                int cut = nm.indexOf('-');
                if (cut > 0 && cut < 22) {
                    nm = nm.substring(0, cut);
                }
                Integer c = cnt.get(nm);
                cnt.put(nm, Integer.valueOf(c == null ? 1 : c.intValue() + 1));
            }
            ArrayList<String> keys = new ArrayList<String>(cnt.keySet());
            java.util.Collections.sort(keys, new java.util.Comparator<String>() {
                public int compare(String a, String b) {
                    return a.compareToIgnoreCase(b);
                }
            });
            String top = "";
            int shown = 0;
            ArrayList<String> parts = new ArrayList<String>();
            java.util.Iterator<String> ki = keys.iterator();
            while (ki.hasNext()) {
                String k = ki.next();
                int n = cnt.get(k).intValue();
                if (n < 2) {
                    continue;
                }
                parts.add(k + "×" + n);
                shown++;
                if (shown >= 6) {
                    break;
                }
            }
            for (int i = 0; i < parts.size(); i++) {
                if (i == 0) {
                    top = "同类线程 " + parts.get(i);
                } else {
                    top = top + "、" + parts.get(i);
                }
            }
            if (top.length() > 0) {
                sb.append('\n').append(top);
            }
        } catch (Throwable t) {
        }
        sb.append('\n').append("后台池 排队 ").append(BG.getQueue().size()).append(" 跑着 ").append(BG.getActiveCount());
        tCache = sb.toString();
        tAt = System.currentTimeMillis();
        return tCache;
    }
}

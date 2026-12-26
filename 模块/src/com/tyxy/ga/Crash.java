package com.tyxy.ga;

import android.content.Context;

import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;

public class Crash {

    static File FILE;
    static volatile String LAST = "";
    static boolean on;
    static String HEAD = "";
    static String PKG = "";

    public static void install(Context c) {
        if (on || c == null) {
            return;
        }
        on = true;
        try {
            File d = new File(c.getFilesDir(), "tyxy");
            if (!d.exists()) {
                d.mkdirs();
            }
            FILE = new File(d, "crash.txt");
            PKG = c.getPackageName();
            HEAD = "pkg=" + c.getPackageName()
                    + " android=" + android.os.Build.VERSION.SDK_INT
                    + " model=" + android.os.Build.MODEL
                    + " abi=" + (android.os.Build.SUPPORTED_ABIS.length > 0 ? android.os.Build.SUPPORTED_ABIS[0] : "?")
                    + " native=" + Native.ok
                    + "\n";
        } catch (Throwable t) {
            return;
        }
        final Thread.UncaughtExceptionHandler old = Thread.getDefaultUncaughtExceptionHandler();
        try {
            Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
                public void uncaughtException(Thread th, Throwable e) {
                    write(th, e);
                    if (old != null) {
                        old.uncaughtException(th, e);
                    }
                }
            });
        } catch (Throwable t) {
        }
    }

    static long lastNoteAt;
    static String lastNoteKey = "";

    public static void note(String what) {
        try {
            if (FILE == null) {
                return;
            }
            long now = System.currentTimeMillis();
            String k = what == null ? "" : what;
            if (k.length() > 10) {
                k = k.substring(0, 10);
            }
            synchronized (Crash.class) {
                if (k.equals(lastNoteKey) && now - lastNoteAt < 4000) {
                    return;
                }
                lastNoteKey = k;
                lastNoteAt = now;
            }
            StringWriter sw = new StringWriter();
            PrintWriter pw = new PrintWriter(sw);
            pw.println("== " + System.currentTimeMillis() + " note " + HEAD.trim() + " ==");
            pw.println(what);
            pw.println();
            pw.close();
            java.io.FileOutputStream o = new java.io.FileOutputStream(FILE, true);
            o.write(sw.toString().getBytes("UTF-8"));
            o.close();
            LAST = what;
        } catch (Throwable t) {
        }
    }

    public static void log(String where, Throwable e) {
        write(null, new RuntimeException(where + " :: " + e, e));
    }

    static synchronized void write(Thread th, Throwable e) {
        try {
            StringWriter sw = new StringWriter();
            PrintWriter pw = new PrintWriter(sw);
            pw.println("== " + System.currentTimeMillis() + " " + (th == null ? "?" : th.getName())
                    + " " + HEAD.trim() + " ==");
            e.printStackTrace(pw);
            pw.flush();
            String s = sw.toString();
            LAST = s;
            try {
                String one = e == null ? "?" : e.getClass().getName();
                StackTraceElement[] st = e == null ? null : e.getStackTrace();
                String at = st != null && st.length > 0 ? (" @ " + st[0].getClassName() + "." + st[0].getMethodName()) : "";
                Boot.log(PKG, "crash " + one + at);
            } catch (Throwable tb) {
            }
            if (s.length() > 6000) {
                s = s.substring(0, 6000);
            }
            if (FILE != null) {
                if (FILE.length() > 24000) {
                    File old = new File(FILE.getParentFile(), "crash.old.txt");
                    try {
                        if (old.exists()) {
                            old.delete();
                        }
                        FILE.renameTo(old);
                    } catch (Throwable t) {
                    }
                }
                FileOutputStream fo = null;
                try {
                    fo = new FileOutputStream(FILE, true);
                    fo.write(s.getBytes("UTF-8"));
                    fo.flush();
                } catch (Throwable t) {
                } finally {
                    try { if (fo != null) fo.close(); } catch (Throwable t) {
                    }
                }
            }
        } catch (Throwable t) {
        }
    }

    public static String text() {
        try {
            if (FILE == null || !FILE.exists()) {
                return LAST.length() == 0 ? "没有崩溃记录" : LAST;
            }
            long len = FILE.length();
            int want = (int) Math.min(len, 12000);
            byte[] b = new byte[want];
            java.io.RandomAccessFile raf = new java.io.RandomAccessFile(FILE, "r");
            raf.seek(len - want);
            raf.readFully(b);
            raf.close();
            return "（只显示最近 " + want + " 字节，共 " + len + "）\n" + new String(b, "UTF-8");
        } catch (Throwable t) {
            return "读不到日志：" + t;
        }
    }

    public static void clear() {
        try {
            if (FILE != null && FILE.exists()) {
                FILE.delete();
            }
            LAST = "";
        } catch (Throwable t) {
        }
    }
}
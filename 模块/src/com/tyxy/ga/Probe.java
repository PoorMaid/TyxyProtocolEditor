package com.tyxy.ga;

import android.content.Context;

import android.os.Environment;

import java.io.File;
import java.util.ArrayList;

public class Probe {

    public static final String FILE = "active.txt";

    static ArrayList<File> dirs(Context c) {
        ArrayList<File> r = new ArrayList<File>();
        try {
            r.add(new File(Environment.getExternalStorageDirectory(), "Download/TYXY/ga"));
        } catch (Throwable t) {
        }
        try {
            r.add(new File("/sdcard/Download/TYXY/ga"));
        } catch (Throwable t) {
        }
        if (c != null) {
            try {
                File e = c.getExternalFilesDir(null);
                if (e != null) {
                    r.add(new File(e, "ga"));
                }
            } catch (Throwable t) {
            }
            try {
                r.add(new File(c.getFilesDir(), "ga"));
            } catch (Throwable t) {
            }
        } else {
            try {
                r.add(new File(Environment.getExternalStorageDirectory(), "Android/data/com.tyxy.ga/files/ga"));
            } catch (Throwable t) {
            }
        }
        return r;
    }

    public static void mark(String proc) {
        try {
            String s = "pid=" + android.os.Process.myPid()
                    + "\ntime=" + System.currentTimeMillis()
                    + "\nproc=" + (proc == null ? "" : proc)
                    + "\nsdk=" + android.os.Build.VERSION.SDK_INT
                    + "\n";
            ArrayList<File> ds = dirs(null);
            for (int i = 0; i < ds.size(); i++) {
                try {
                    File d = ds.get(i);
                    if (d == null) {
                        continue;
                    }
                    d.mkdirs();
                    if (!d.isDirectory() || !d.canWrite()) {
                        continue;
                    }
                    java.io.FileOutputStream o = new java.io.FileOutputStream(new File(d, FILE));
                    o.write(s.getBytes("UTF-8"));
                    o.close();
                } catch (Throwable t) {
                }
            }
        } catch (Throwable t) {
        }
    }

    public static long[] read(Context c) {
        long[] r = new long[3];
        ArrayList<File> ds = dirs(c);
        long best = 0;
        for (int i = 0; i < ds.size(); i++) {
            try {
                File d = ds.get(i);
                if (d == null) {
                    continue;
                }
                String s = Cfg.read(new File(d, FILE));
                if (s.length() == 0) {
                    continue;
                }
                long[] one = new long[3];
                String[] ls = s.split("\n");
                for (int k = 0; k < ls.length; k++) {
                    int p = ls[k].indexOf('=');
                    if (p <= 0) {
                        continue;
                    }
                    String kk = ls[k].substring(0, p).trim();
                    String v = ls[k].substring(p + 1).trim();
                    if (kk.equals("pid")) {
                        one[0] = Long.parseLong(v);
                    } else if (kk.equals("time")) {
                        one[1] = Long.parseLong(v);
                    } else if (kk.equals("sdk")) {
                        one[2] = Long.parseLong(v);
                    }
                }
                if (one[1] > best) {
                    best = one[1];
                    r = one;
                }
            } catch (Throwable t) {
            }
        }
        return r;
    }

    public static boolean active(Context c) {
        long[] r = read(c);
        if (r[0] <= 0 || r[1] <= 0) {
            return false;
        }
        if (r[0] != android.os.Process.myPid()) {
            return false;
        }
        long dt = System.currentTimeMillis() - r[1];
        return dt > -60000 && dt < 86400000L;
    }

    public static long pid(Context c) {
        long[] r = read(c);
        return r[0];
    }

    public static String when(Context c) {
        long[] r = read(c);
        if (r[1] <= 0) {
            return "";
        }
        try {
            return new java.text.SimpleDateFormat("MM-dd HH:mm:ss", java.util.Locale.US).format(new java.util.Date(r[1]));
        } catch (Throwable t) {
            return "";
        }
    }

    public static String clear(Context c) {
        ArrayList<File> ds = dirs(c);
        for (int i = 0; i < ds.size(); i++) {
            try {
                new File(ds.get(i), FILE).delete();
            } catch (Throwable t) {
            }
        }
        return "ok";
    }
}
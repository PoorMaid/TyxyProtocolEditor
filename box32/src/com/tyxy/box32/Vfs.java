package com.tyxy.box32;

import android.content.Context;

import java.io.File;

public class Vfs {

    public static File extRoot(Context c) {
        File f = null;
        try {
            f = c.getExternalFilesDir("blackbox");
        } catch (Throwable t) {
        }
        if (f == null) {
            File e = null;
            try {
                e = c.getExternalFilesDir(null);
            } catch (Throwable t) {
            }
            f = e == null ? new File(c.getFilesDir(), "blackbox") : new File(e, "blackbox");
        }
        if (f == null) {
            f = new File(c.getFilesDir(), "blackbox");
        }
        return new File(f, "storage/emulated");
    }

    public static boolean write(File f, String s) {
        try {
            Io.writeAtomic(f, Io.u8(s));
            return f.exists();
        } catch (Throwable t) {
            return false;
        }
    }

    public static int pack(Context c, String cfg, int users) {
        int n = 0;
        try {
            File r = extRoot(c);
            for (int u = 0; u <= users; u++) {
                if (write(new File(new File(r, String.valueOf(u)), "tyxy_fx.pack"), cfg)) {
                    n++;
                }
            }
            if (write(new File(new File(r, "0"), "tyxy_fx.ini"), cfg)) {
                n++;
            }
            File v = null;
            try {
                v = c.getExternalFilesDir("virtual");
            } catch (Throwable t) {
            }
            if (v == null) {
                File e2 = null;
                try {
                    e2 = c.getExternalFilesDir(null);
                } catch (Throwable t) {
                }
                v = e2 == null ? null : new File(e2, "virtual");
            }
            if (v != null) {
            for (int u = 0; u <= users; u++) {
                if (write(new File(new File(new File(v, "storage/emulated"), String.valueOf(u)), "tyxy_fx.pack"), cfg)) {
                    n++;
                }
                }
            }
            File ext = null;
            try {
                ext = c.getExternalFilesDir(null);
            } catch (Throwable t) {
            }
            if (ext != null && write(new File(ext, "tyxy_fx.pack"), cfg)) {
                n++;
            }
            if (write(new File(c.getFilesDir(), "tyxy_fx.pack"), cfg)) {
                n++;
            }
            try {
                if (write(new File(android.os.Environment.getExternalStorageDirectory(), "tyxy_fx.pack"), cfg)) {
                    n++;
                }
            } catch (Throwable t) {
            }
        } catch (Throwable t) {
        }
        return n;
    }

    public static File guestFiles(Context c, String pkg, int user) {
        return new File(new File(new File(new File(c.getDataDir(), "blackbox"), "data/user/" + user), pkg), "files");
    }
}
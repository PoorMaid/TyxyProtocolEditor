package com.tyxy.box32;

import android.os.Environment;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;

public class Audit {

    static final long MAX = 131072L;

    public static File file() {
        File d = new File(Environment.getExternalStorageDirectory(), "LizardBox");
        if (!d.exists()) {
            d.mkdirs();
        }
        return new File(d, "change.log");
    }

    static String read(File f) {
        return Io.readTextAll(f, 524288);
    }

    public static synchronized void log(String msg) {
        if (msg == null || msg.length() == 0) {
            return;
        }
        try {
            File f = file();
            String line = new SimpleDateFormat("MM-dd HH:mm:ss").format(new Date()) + "  " + msg + "\n";
            Io.append(f, Io.u8(line));
            if (f.length() > MAX) {
                String all = read(f);
                if (all.length() > 40000) {
                    all = all.substring(all.length() - 40000);
                }
                Io.writeAtomic(f, Io.u8(all));
            }
        } catch (Throwable t) {
        }
    }

    public static ArrayList<String> tail(int n) {
        ArrayList<String> out = new ArrayList<String>();
        String s = read(file());
        if (s.length() == 0) {
            return out;
        }
        String[] ls = s.split("\n");
        int st = ls.length - n;
        if (st < 0) {
            st = 0;
        }
        for (int i = st; i < ls.length; i++) {
            String t = ls[i].trim();
            if (t.length() > 0) {
                out.add(t);
            }
        }
        return out;
    }

    public static synchronized void clear() {
        try {
            file().delete();
        } catch (Throwable t) {
        }
    }
}

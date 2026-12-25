package com.tyxy.box;

import android.content.Context;
import android.net.Uri;
import android.os.Bundle;

import java.util.ArrayList;

public class Bb32 {

    static final Uri U = Uri.parse("content://com.tyxy.box32.prov");

    static Bundle call(Context c, String m, String arg, Bundle e) {
        try {
            return c.getContentResolver().call(U, m, arg, e);
        } catch (Throwable t) {
            return null;
        }
    }

    static boolean alive(Context c) {
        Bundle b = call(c, "ping", null, null);
        return b != null && b.getInt("ver", 0) > 0;
    }

    static boolean installed(Context c, String pkg) {
        Bundle b = call(c, "installed", pkg, null);
        return b != null && b.getBoolean("r", false);
    }

    static int stopAll(Context c) {
        Bundle b = call(c, "stopall", null, null);
        if (b == null) {
            return -1;
        }
        try {
            return Integer.parseInt(String.valueOf(b.getString("v", "0")));
        } catch (Throwable t) {
            return -1;
        }
    }

    static String mods(Context c) {
        Bundle b = call(c, "mods", null, null);
        return b == null ? null : b.getString("v");
    }

    static boolean uninstall(Context c, String pkg) {
        Bundle b = call(c, "uninstall", pkg, null);
        return b != null && b.getBoolean("r", false);
    }

    static boolean wipe(Context c, String pkg) {
        Bundle b = call(c, "wipe", pkg, null);
        return b != null && b.getBoolean("r", false);
    }

    static boolean launch(Context c, String pkg) {
        Bundle b = call(c, "launch", pkg, null);
        return b != null && b.getBoolean("r", false);
    }

    static boolean stop(Context c, String pkg) {
        Bundle b = call(c, "stop", pkg, null);
        return b != null && b.getBoolean("r", false);
    }

    static long size(Context c, String pkg) {
        Bundle b = call(c, "size", pkg, null);
        return b == null ? -1 : b.getLong("size", -1);
    }

    static String backup(Context c, String pkg) {
        Bundle b = call(c, "backup", pkg, null);
        return b == null ? null : b.getString("path");
    }

    static boolean restore(Context c, String pkg, String path) {
        Bundle e = new Bundle();
        e.putString("path", path);
        Bundle b = call(c, "restore", pkg, e);
        return b != null && b.getBoolean("r", false);
    }

    static boolean setPwd(Context c, String h) {
        Bundle b = call(c, "setpwd", h == null ? "" : h, null);
        return b != null && b.getBoolean("r", false);
    }

    static boolean setWipe(Context c, String h) {
        Bundle b = call(c, "setwipe", h == null ? "" : h, null);
        return b != null && b.getBoolean("r", false);
    }

    static boolean wipeAll(Context c) {
        Bundle b = call(c, "wipeall", null, null);
        return b != null && b.getBoolean("r", false);
    }

    static String lockState(Context c) {
        Bundle b = call(c, "lockstate", null, null);
        if (b == null) {
            return "";
        }
        return (b.getBoolean("p", false) ? "1" : "0") + (b.getBoolean("w", false) ? "1" : "0");
    }

    static ArrayList<String[]> list(Context c) {
        ArrayList<String[]> out = new ArrayList<String[]>();
        Bundle b = call(c, "list", null, null);
        if (b == null) {
            return out;
        }
        String[] p = b.getStringArray("pkgs");
        String[] l = b.getStringArray("labels");
        if (p == null) {
            return out;
        }
        for (int i = 0; i < p.length; i++) {
            String lb = l != null && l.length > i && l[i] != null ? l[i] : "";
            out.add(new String[]{p[i], lb});
        }
        return out;
    }
}

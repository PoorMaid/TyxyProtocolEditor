package com.tyxy.box;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;

public class PwdProv extends ContentProvider {

    public static final String AUTH = "com.tyxy.box.pwd";

    public boolean onCreate() {
        return true;
    }

    public Bundle call(String method, String arg, Bundle ext) {
        Bundle b = new Bundle();
        try {
            Context c = getContext();
            if ("ping".equals(method)) {
                b.putInt("ver", 1);
            } else if ("state".equals(method)) {
                b.putBoolean("p", Lock.hasPwd(c));
                b.putBoolean("w", Lock.hasWipe(c));
            } else if ("get".equals(method)) {
                b.putString("p", Lock.sp(c).getString("lk_p", ""));
                b.putString("w", Lock.sp(c).getString("lk_w", ""));
            } else if ("setpwd".equals(method)) {
                Lock.sp(c).edit().putString("lk_p", arg == null ? "" : arg).commit();
                b.putBoolean("r", true);
            } else if ("setwipe".equals(method)) {
                Lock.sp(c).edit().putString("lk_w", arg == null ? "" : arg).commit();
                b.putBoolean("r", true);
            } else if ("wipe".equals(method)) {
                Lock.wipeLocal(c);
                b.putBoolean("r", true);
            }
        } catch (Throwable t) {
            b.putString("err", String.valueOf(t));
        }
        return b;
    }

    public Cursor query(Uri u, String[] p, String s, String[] a, String o) {
        return null;
    }

    public String getType(Uri u) {
        return null;
    }

    public Uri insert(Uri u, ContentValues v) {
        return null;
    }

    public int delete(Uri u, String s, String[] a) {
        return 0;
    }

    public int update(Uri u, ContentValues v, String s, String[] a) {
        return 0;
    }
}
package com.tyxy.box;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;

public class ApkProv extends ContentProvider {

    public static final String AUTH = "com.tyxy.box.apk";

    public boolean onCreate() {
        return true;
    }

    File fileOf(Uri u) {
        String n = u.getLastPathSegment();
        if (n == null || n.length() == 0) {
            n = "kernel32.apk";
        }
        return new File(getContext().getFilesDir(), n);
    }

    public Cursor query(Uri u, String[] p, String s, String[] a, String o) {
        File f = fileOf(u);
        MatrixCursor c = new MatrixCursor(new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE});
        c.addRow(new Object[]{f.getName(), Long.valueOf(f.length())});
        return c;
    }

    public String getType(Uri u) {
        return "application/vnd.android.package-archive";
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

    public ParcelFileDescriptor openFile(Uri u, String mode) {
        try {
            return ParcelFileDescriptor.open(fileOf(u), ParcelFileDescriptor.MODE_READ_ONLY);
        } catch (Throwable t) {
            return null;
        }
    }
}

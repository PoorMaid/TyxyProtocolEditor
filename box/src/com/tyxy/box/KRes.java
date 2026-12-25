package com.tyxy.box;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInstaller;

import java.io.File;

public class KRes extends BroadcastReceiver {

    public static final String ACT = "com.tyxy.box.KRES";

    static void write(Context c, String s) {
        String line = new java.text.SimpleDateFormat("MM-dd HH:mm:ss").format(new java.util.Date()) + " " + s + "\n";
        try {
            File d = new File(android.os.Environment.getExternalStorageDirectory(), "LizardBox");
            if (!d.exists()) {
                d.mkdirs();
            }
            Io.append(new File(d, "log.txt"), Io.u8(line));
        } catch (Throwable t) {
        }
        try {
            Io.append(new File(c.getFilesDir(), "log.txt"), Io.u8(line));
        } catch (Throwable t) {
        }
    }

    public void onReceive(Context c, Intent i) {
        int st = i.getIntExtra(PackageInstaller.EXTRA_STATUS, -999);
        String msg = i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
        String pkg = i.getStringExtra(PackageInstaller.EXTRA_PACKAGE_NAME);
        String r = "status=" + st + " msg=" + msg + " pkg=" + pkg;
        write(c, "installer " + r);
        SharedPreferences sp = c.getSharedPreferences("box", 0);
        sp.edit().putString("lastInstall", r).commit();
    }
}

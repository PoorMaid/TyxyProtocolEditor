package com.tyxy.box;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;

public class BootRcv extends BroadcastReceiver {

    public void onReceive(Context c, Intent i) {
        try {
            if (c == null) {
                return;
            }
            try {
                Guard.sync(c);
            } catch (Throwable t1) {
            }
            boolean on = c.getSharedPreferences("box", 0).getBoolean("ball", false);
            if (!on) {
                return;
            }
            if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(c)) {
                return;
            }
            Intent s = new Intent(c, Ball.class);
            if (Build.VERSION.SDK_INT >= 26) {
                c.startForegroundService(s);
            } else {
                c.startService(s);
            }
        } catch (Throwable t) {
        }
    }
}

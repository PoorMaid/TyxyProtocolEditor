package com.tyxy.box32;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentResolver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Process;
import android.text.InputType;
import android.text.method.PasswordTransformationMethod;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.security.MessageDigest;

public class L32 {

    static final String SP = "k32";
    static final String K_ASH = "lk_p";
    static final String K_WSH = "lk_w";
    static final Uri PEER = Uri.parse("content://com.tyxy.box.pwd");

    static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(SP, 0);
    }

    static String hash(String p, String kind) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(("tyxy.box.lock." + kind + "|" + p).getBytes("UTF-8"));
            byte[] d = md.digest();
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < d.length; i++) {
                String h = Integer.toHexString(d[i] & 0xff);
                if (h.length() == 1) {
                    sb.append('0');
                }
                sb.append(h);
            }
            return sb.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    static Bundle peer(Context c, String m, String arg) {
        try {
            return c.getContentResolver().call(PEER, m, arg, null);
        } catch (Throwable t) {
            return null;
        }
    }

    static int mixc(int a, int b, float k) {
        int r = (int) (android.graphics.Color.red(a) * k + android.graphics.Color.red(b) * (1 - k));
        int g = (int) (android.graphics.Color.green(a) * k + android.graphics.Color.green(b) * (1 - k));
        int bl = (int) (android.graphics.Color.blue(a) * k + android.graphics.Color.blue(b) * (1 - k));
        return android.graphics.Color.rgb(r, g, bl);
    }

    public static boolean hasPwd(Context c) {
        return c != null && sp(c).getString(K_ASH, "").length() > 0;
    }

    public static boolean hasWipe(Context c) {
        return c != null && sp(c).getString(K_WSH, "").length() > 0;
    }

    public static boolean check(Context c, String p) {
        String h = sp(c).getString(K_ASH, "");
        return h.length() > 0 && p != null && h.equals(hash(p, "p"));
    }

    public static boolean checkWipe(Context c, String p) {
        String h = sp(c).getString(K_WSH, "");
        return h.length() > 0 && p != null && h.equals(hash(p, "w"));
    }

    public static void putHash(Context c, String p, String w) {
        SharedPreferences.Editor e = sp(c).edit();
        e.putString(K_ASH, p == null ? "" : p);
        e.putString(K_WSH, w == null ? "" : w);
        e.commit();
    }

    public static void syncFromPeer(Context c) {
        Bundle b = peer(c, "get", null);
        if (b == null) {
            return;
        }
        String p = b.getString("p", null);
        String w = b.getString("w", null);
        if (p == null && w == null) {
            return;
        }
        putHash(c, p, w);
    }

    public static void wipeSelf(final Activity a, final boolean notifyPeer, final boolean restart) {
        if (a != null) {
            Toast.makeText(a, "正在清空 32 位容器…", Toast.LENGTH_SHORT).show();
        }
        Perf.bg(new Runnable() {
            public void run() {
                try {
                    if (notifyPeer) {
                        peer(a, "wipe", null);
                    }
                } catch (Throwable t) {
                }
                try {
                    File bb = new File(a.getFilesDir().getParentFile(), "blackbox");
                    rm(bb);
                } catch (Throwable t) {
                }
                try {
                    sp(a).edit().clear().commit();
                } catch (Throwable t) {
                }
                if (a != null) {
                    a.runOnUiThread(new Runnable() {
                        public void run() {
                            if (restart) {
                                try {
                                    Intent i = new Intent(a, K32.class);
                                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                    a.startActivity(i);
                                } catch (Throwable t) {
                                }
                            }
                            try {
                                a.finish();
                            } catch (Throwable t) {
                            }
                            Process.killProcess(Process.myPid());
                        }
                    });
                }
            }
        }, "tyxy-wipe32");
    }

    static void rm(File f) {
        if (f == null || !f.exists()) {
            return;
        }
        if (f.isDirectory()) {
            File[] fs = f.listFiles();
            if (fs != null) {
                for (int i = 0; i < fs.length; i++) {
                    rm(fs[i]);
                }
            }
        }
        f.delete();
    }

    public static void askWipe(final Activity a) {
        final EditText ed = new EditText(a);
        ed.setHint("输入销毁密码");
        ed.setSingleLine(true);
        ed.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        ed.setTransformationMethod(PasswordTransformationMethod.getInstance());
        ed.setTextSize(16);
        new AlertDialog.Builder(a).setTitle("销毁 32 位容器")
                .setMessage("输对就清空 32 位容器的全部数据，并通知主应用一起销毁。")
                .setView(ed)
                .setPositiveButton("确认销毁", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        String s = ed.getText() == null ? "" : ed.getText().toString().trim();
                        if (!checkWipe(a, s)) {
                            Toast.makeText(a, "销毁密码不对，什么都没动", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        confirm(a);
                    }
                }).setNegativeButton("算了", null).show();
    }

    public static void confirm(final Activity a) {
        new AlertDialog.Builder(a).setTitle("最后确认")
                .setMessage("32 位容器和主容器都会被清空，所有数据删掉，回到初始化。")
                .setPositiveButton("清空", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        wipeSelf(a, true, true);
                    }
                }).setNegativeButton("取消", null).show();
    }

    public static void lock(final Activity a, final Runnable ok) {
        if (!hasPwd(a)) {
            if (ok != null) {
                ok.run();
            }
            return;
        }
        int d = (int) (a.getResources().getDisplayMetrics().density + 0.5f);
        android.content.SharedPreferences ps = a.getSharedPreferences("box", 0);
        int kac = ps.getInt("ac", 0xFF35D6A4);
        int kac2 = ps.getInt("ac2", 0xFF1BA37C);
        int kbg = mixc(kac, 0xFF000000, 0.06f);
        int kcard = mixc(kac, 0xFF000000, 0.085f);
        int ktxt = mixc(kac, 0xFFFFFFFF, 0.12f);
        int ksub = mixc(kac, 0xFFFFFFFF, 0.42f);
        int kdark = mixc(kac, 0xFF000000, 0.86f);
        final FrameLayout cover = new FrameLayout(a);
        cover.setBackgroundColor(kbg);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(28 * d, 0, 28 * d, 0);
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(-1, -2);
        clp.gravity = Gravity.CENTER;
        TextView logo = new TextView(a);
        logo.setText("蜥");
        logo.setTextSize(34);
        logo.setGravity(Gravity.CENTER);
        logo.setTextColor(kdark);
        GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{kac, kac2});
        gd.setCornerRadius(22 * d);
        logo.setBackground(gd);
        col.addView(logo, new LinearLayout.LayoutParams(76 * d, 76 * d));
        TextView nm = new TextView(a);
        nm.setText("32 位容器已加密");
        nm.setTextColor(ktxt);
        nm.setTextSize(18);
        nm.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(-1, -2);
        nlp.setMargins(0, 16 * d, 0, 0);
        col.addView(nm, nlp);
        final EditText ed = new EditText(a);
        ed.setHint("启动密码");
        ed.setSingleLine(true);
        ed.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        ed.setTransformationMethod(PasswordTransformationMethod.getInstance());
        ed.setTextSize(16);
        ed.setTextColor(ktxt);
        ed.setHintTextColor(ksub);
        GradientDrawable ebg = new GradientDrawable();
        ebg.setColor(kcard);
        ebg.setCornerRadius(12 * d);
        ed.setBackground(ebg);
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(-1, -2);
        elp.setMargins(0, 18 * d, 0, 0);
        col.addView(ed, elp);
        final TextView err = new TextView(a);
        err.setTextColor(0xFFFF6B6B);
        err.setTextSize(11);
        err.setGravity(Gravity.CENTER);
        err.setPadding(0, 8 * d, 0, 0);
        col.addView(err);
        Button go = new Button(a);
        go.setText("解锁");
        go.setAllCaps(false);
        go.setTextColor(kdark);
        go.setTextSize(15);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{kac, kac2});
        bg.setCornerRadius(20 * d);
        go.setBackground(bg);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(-1, 44 * d);
        glp.setMargins(0, 12 * d, 0, 0);
        col.addView(go, glp);
        TextView wp = new TextView(a);
        wp.setText("这格直接输密码；输对了启动，输的是销毁密码就清空");
        wp.setTextColor(ksub);
        wp.setTextSize(11);
        wp.setGravity(Gravity.CENTER);
        wp.setPadding(0, 14 * d, 0, 0);
        col.addView(wp);
        cover.addView(col, clp);
        ViewGroup dec = (ViewGroup) a.getWindow().getDecorView();
        dec.addView(cover, new FrameLayout.LayoutParams(-1, -1));
        go.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String s = ed.getText() == null ? "" : ed.getText().toString().trim();
                if (check(a, s)) {
                    dec.removeView(cover);
                    if (ok != null) {
                        ok.run();
                    }
                    return;
                }
                if (checkWipe(a, s)) {
                    wipeSelf(a, true, true);
                    return;
                }
                ed.setText("");
                err.setText("密码不对");
            }
        });
        wp.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                askWipe(a);
            }
        });
    }
}
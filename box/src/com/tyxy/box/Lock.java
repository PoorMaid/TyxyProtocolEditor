package com.tyxy.box;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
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

public class Lock {

    static final String SP = "box";
    static final String K_ASH = "lk_p";
    static final String K_WSH = "lk_w";
    static final String K_ON = "lk_on";

    static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(SP, 0);
    }

    static int ac(Context c) {
        return c.getSharedPreferences(SP, 0).getInt("ac", 0xFF35D6A4);
    }

    static int ac2(Context c) {
        return c.getSharedPreferences(SP, 0).getInt("ac2", 0xFF1BA37C);
    }

    static int mix(int a, int b, float k) {
        int r = (int) (Color.red(a) * k + Color.red(b) * (1 - k));
        int g = (int) (Color.green(a) * k + Color.green(b) * (1 - k));
        int bl = (int) (Color.blue(a) * k + Color.blue(b) * (1 - k));
        return Color.rgb(r, g, bl);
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

    public static boolean hasPwd(Context c) {
        if (c == null) {
            return false;
        }
        if (sp(c).getString(K_ASH, "").length() > 0) {
            return true;
        }
        return Share.get("lk_p", "").length() > 0;
    }

    public static boolean hasWipe(Context c) {
        return c != null && sp(c).getString(K_WSH, "").length() > 0;
    }

    public static boolean on(Context c) {
        return hasPwd(c);
    }

    public static boolean check(Context c, String p) {
        String h = sp(c).getString(K_ASH, "");
        if (h.length() == 0) {
            h = Share.get("lk_p", "");
        }
        return h.length() > 0 && p != null && h.equals(hash(p, "p"));
    }

    public static boolean checkWipe(Context c, String p) {
        String h = sp(c).getString(K_WSH, "");
        return h.length() > 0 && p != null && h.equals(hash(p, "w"));
    }

    public static void putPwd(Context c, String p) {
        String h = hash(p, "p");
        sp(c).edit().putString(K_ASH, h).commit();
        Share.put("lk_p", h);
        Bb32.setPwd(c, h);
    }

    public static void putWipe(Context c, String p) {
        String h = hash(p, "w");
        sp(c).edit().putString(K_WSH, h).commit();
        Share.put("lk_w", h);
        Bb32.setWipe(c, h);
    }

    public static void off(Context c) {
        sp(c).edit().remove(K_ASH).commit();
        Share.put("lk_p", "");
        Bb32.setPwd(c, "");
    }

    public static void offWipe(Context c) {
        sp(c).edit().remove(K_WSH).commit();
        Share.put("lk_w", "");
        Bb32.setWipe(c, "");
    }

    public static void pushToK32(final Context c) {
        Perf.bg(new Runnable() {
            public void run() {
                try {
                    Bb32.setPwd(c, sp(c).getString(K_ASH, ""));
                    Bb32.setWipe(c, sp(c).getString(K_WSH, ""));
                } catch (Throwable t) {
                }
            }
        }, "tyxy-lsync");
    }

    static int dp(Context c, float v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    static GradientDrawable round(int col, int r) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(col);
        d.setCornerRadius(r);
        return d;
    }

    static GradientDrawable rgrad(int c1, int c2, int r) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{c1, c2});
        d.setCornerRadius(r);
        return d;
    }

    static EditText pw(Context c, String hint) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setSingleLine(true);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        e.setTransformationMethod(PasswordTransformationMethod.getInstance());
        e.setTextSize(16);
        e.setTextColor(0xFFEAF3EF);
        e.setHintTextColor(0xFFD7E7E1);
        e.setBackground(round(mix(ac(c), 0xFF000000, 0.085f), dp(c, 12)));
        e.setPadding(dp(c, 14), dp(c, 10), dp(c, 14), dp(c, 10));
        return e;
    }

    static boolean bad(String s) {
        if (s == null) {
            return true;
        }
        if (s.length() < 4 || s.length() > 16) {
            return true;
        }
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            boolean ok = (ch >= '0' && ch <= '9') || (ch >= 'a' && ch <= 'z') || (ch >= 'A' && ch <= 'Z');
            if (!ok) {
                return true;
            }
        }
        return false;
    }

    static LinearLayout shell(Context c, String tip, String warn, EditText ed) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(c, 20), dp(c, 16), dp(c, 20), dp(c, 6));
        TextView t1 = new TextView(c);
        t1.setText(tip);
        t1.setTextColor(mix(ac(c), 0xFFFFFFFF, 0.4f));
        t1.setTextSize(11);
        box.addView(t1);
        box.addView(ed, new LinearLayout.LayoutParams(-1, -2));
        if (warn != null) {
            TextView t2 = new TextView(c);
            t2.setText(warn);
            t2.setTextColor(0xFFFF9B9B);
            t2.setTextSize(11);
            t2.setPadding(0, dp(c, 6), 0, 0);
            box.addView(t2);
        }
        return box;
    }

    static void oneShot(Activity a, String title, String tip, String warn, final String hint, final Done cb) {
        final EditText ed = pw(a, hint);
        LinearLayout box = shell(a, tip, warn, ed);
        final TextView err = new TextView(a);
        err.setTextColor(0xFFFF6B6B);
        err.setTextSize(11);
        err.setPadding(0, dp(a, 6), 0, 0);
        box.addView(err);
        final AlertDialog[] dd = new AlertDialog[1];
        AlertDialog.Builder b = new AlertDialog.Builder(a);
        b.setTitle(title);
        b.setView(box);
        b.setPositiveButton("确定", null);
        b.setNegativeButton("取消", null);
        dd[0] = b.create();
        dd[0].setOnShowListener(new DialogInterface.OnShowListener() {
            public void onShow(DialogInterface d) {
                dd[0].getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        String s = ed.getText() == null ? "" : ed.getText().toString().trim();
                        if (s.length() == 0) {
                            err.setText("还没输");
                            return;
                        }
                        dd[0].dismiss();
                        cb.ok(s);
                    }
                });
            }
        });
        dd[0].show();
    }

    public interface Done {
        void ok(String s);
    }

    static void newPwd(final Activity a, final boolean wipe, final Runnable done) {
        final boolean[] second = new boolean[]{false};
        final String[] first = new String[]{""};
        final EditText ed = pw(a, wipe ? "销毁密码，4~16 位字母或数字" : "启动密码，4~16 位字母或数字");
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(a, 20), dp(a, 16), dp(a, 20), dp(a, 6));
        TextView tip = new TextView(a);
        tip.setText("第一次输入：");
        tip.setTextColor(mix(ac(a), 0xFFFFFFFF, 0.4f));
        tip.setTextSize(11);
        box.addView(tip);
        box.addView(ed, new LinearLayout.LayoutParams(-1, -2));
        if (wipe) {
            TextView wn = new TextView(a);
            wn.setText("销毁密码不是「清空按钮的密码」，它是启动页那格输的：输对了会立刻清空整个容器（含 32 位），并且把两个密码一起删掉，回到刚装好的状态。");
            wn.setTextColor(0xFFFF9B9B);
            wn.setTextSize(11);
            wn.setPadding(0, dp(a, 6), 0, 0);
            box.addView(wn);
        }
        final TextView err = new TextView(a);
        err.setTextColor(0xFFFF6B6B);
        err.setTextSize(11);
        err.setPadding(0, dp(a, 6), 0, 0);
        box.addView(err);
        final AlertDialog[] dd = new AlertDialog[1];
        AlertDialog.Builder b = new AlertDialog.Builder(a);
        b.setTitle(wipe ? "设置销毁密码" : "设置启动密码");
        b.setView(box);
        b.setPositiveButton("下一步", null);
        b.setNegativeButton("取消", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                d.dismiss();
            }
        });
        dd[0] = b.create();
        dd[0].setOnShowListener(new DialogInterface.OnShowListener() {
            public void onShow(DialogInterface d) {
                dd[0].getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        String s = ed.getText() == null ? "" : ed.getText().toString().trim();
                        if (bad(s)) {
                            err.setText("要 4~16 位，只能用字母和数字");
                            return;
                        }
                        if (!second[0]) {
                            first[0] = s;
                            second[0] = true;
                            ed.setText("");
                            ed.setHint("再输一次，两次要一样");
                            tip.setText("第二次输入：");
                            err.setText("");
                            return;
                        }
                        if (!s.equals(first[0])) {
                            second[0] = false;
                            first[0] = "";
                            ed.setText("");
                            ed.setHint(wipe ? "销毁密码，4~16 位字母或数字" : "启动密码，4~16 位字母或数字");
                            tip.setText("第一次输入：");
                            err.setText("两次不一样，重新来一遍");
                            return;
                        }
                        if (wipe) {
                            putWipe(a, s);
                        } else {
                            putPwd(a, s);
                        }
                        dd[0].dismiss();
                        Toast.makeText(a, wipe ? "销毁密码已设置，32 位同步完成" : "启动密码已设置，下次打开要输入", Toast.LENGTH_SHORT).show();
                        if (done != null) {
                            done.run();
                        }
                    }
                });
            }
        });
        dd[0].show();
    }

    public static void setup(final Activity a, final boolean wipe, final Runnable done) {
        if (wipe && !hasPwd(a)) {
            Toast.makeText(a, "先设启动密码，才能设销毁密码", Toast.LENGTH_SHORT).show();
            setup(a, false, done);
            return;
        }
        newPwd(a, wipe, done);
    }

    public static void changePwd(final Activity a, final boolean wipe, final Runnable done) {
        if (wipe && !hasPwd(a)) {
            Toast.makeText(a, "先设启动密码，才能设销毁密码", Toast.LENGTH_SHORT).show();
            return;
        }
        if (wipe && !hasWipe(a)) {
            setup(a, true, done);
            return;
        }
        String title = wipe ? "改销毁密码" : "改启动密码";
        oneShot(a, title, "先输原来那个" + (wipe ? "销毁" : "启动") + "密码，对了才能改", null,
                (wipe ? "原销毁密码" : "原启动密码"), new Done() {
                    public void ok(String s) {
                        boolean good = wipe ? checkWipe(a, s) : check(a, s);
                        if (!good) {
                            Toast.makeText(a, "原密码不对，没改", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        newPwd(a, wipe, done);
                    }
                });
    }

    public static void closePwd(final Activity a, final Runnable done) {
        oneShot(a, "关闭启动密码", "输对现在这个启动密码就关掉，之后打开容器不再要密码", null, "当前启动密码", new Done() {
            public void ok(String s) {
                if (!check(a, s)) {
                    Toast.makeText(a, "密码不对，没关", Toast.LENGTH_SHORT).show();
                    return;
                }
                off(a);
                Toast.makeText(a, "启动密码已关闭，32 位同步取消", Toast.LENGTH_SHORT).show();
                if (done != null) {
                    done.run();
                }
            }
        });
    }

    public static void closeWipe(final Activity a, final Runnable done) {
        oneShot(a, "取消销毁密码", "输对现在这个销毁密码就取消它", "取消后启动页那格输什么都不会清空容器了。", "当前销毁密码", new Done() {
            public void ok(String s) {
                if (!checkWipe(a, s)) {
                    Toast.makeText(a, "销毁密码不对，没取消", Toast.LENGTH_SHORT).show();
                    return;
                }
                offWipe(a);
                Toast.makeText(a, "销毁密码已取消，32 位同步取消", Toast.LENGTH_SHORT).show();
                if (done != null) {
                    done.run();
                }
            }
        });
    }

    public static void askWipe(final Activity a) {
        final EditText ed = pw(a, "输入销毁密码");
        LinearLayout box = shell(a, "输对就立刻清空整个容器：所有空间、所有应用数据（含 32 位）、备份、模块配置，两个密码一起删掉，回到刚装好的状态。清完不能恢复。", null, ed);
        new AlertDialog.Builder(a).setTitle("销毁容器").setView(box)
                .setPositiveButton("确认销毁", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        String s = ed.getText() == null ? "" : ed.getText().toString().trim();
                        if (!checkWipe(a, s)) {
                            Toast.makeText(a, "销毁密码不对，什么都没动", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        doWipe(a, true, true);
                    }
                }).setNegativeButton("算了", null).show();
    }

    public static void purge(final Activity a) {
        new AlertDialog.Builder(a).setTitle("立即清空容器")
                .setMessage("不需要密码，点下去就清：所有分身、应用数据、32 位容器数据、备份、密码，全部删掉，回到刚装好的状态。清了不能恢复。")
                .setPositiveButton("清空", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        new AlertDialog.Builder(a).setTitle("最后确认")
                                .setMessage("真的清？这一步之后什么都没有了。")
                                .setPositiveButton("清", new DialogInterface.OnClickListener() {
                                    public void onClick(DialogInterface d2, int w2) {
                                        doWipe(a, true, true);
                                    }
                                }).setNegativeButton("算了", null).show();
                    }
                }).setNegativeButton("取消", null).show();
    }

    public static void confirmWipe(final Activity a) {
        new AlertDialog.Builder(a).setTitle("最后确认")
                .setMessage("真的要清空容器吗？所有分身、应用数据、备份都会删掉，包括密码，回到初始化状态。")
                .setPositiveButton("清空", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        doWipe(a, true, true);
                    }
                }).setNegativeButton("取消", null).show();
    }

    public static void doWipe(final Activity a, final boolean notifyPeer) {
        doWipe(a, notifyPeer, true);
    }

    static void mask(final Activity a, String t) {
        try {
            FrameLayout cover = new FrameLayout(a);
            cover.setBackgroundColor(mix(ac(a), 0xFF000000, 0.06f));
            TextView tv = new TextView(a);
            tv.setText(t);
            tv.setTextColor(mix(ac(a), 0xFFFFFFFF, 0.12f));
            tv.setTextSize(15);
            tv.setGravity(Gravity.CENTER);
            cover.addView(tv, new FrameLayout.LayoutParams(-1, -1));
            ViewGroup dec = (ViewGroup) a.getWindow().getDecorView();
            dec.addView(cover, new FrameLayout.LayoutParams(-1, -1));
        } catch (Throwable t2) {
        }
    }

    public static void silentWipe(final Activity a) {
        mask(a, "正在清理…");
        doWipe(a, true, true);
    }

    public static void doWipe(final Activity a, final boolean notifyPeer, final boolean reopen) {
        Perf.bg(new Runnable() {
            public void run() {
                try {
                    if (notifyPeer) {
                        Bb32.wipeAll(a);
                    }
                } catch (Throwable t) {
                }
                wipeLocal(a);
                a.runOnUiThread(new Runnable() {
                    public void run() {
                        if (!reopen) {
                            try {
                                a.finishAffinity();
                            } catch (Throwable t) {
                            }
                            Process.killProcess(Process.myPid());
                            return;
                        }
                        try {
                            Intent i = new Intent(a, Box.class);
                            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            i.putExtra("wiped", true);
                            a.startActivity(i);
                        } catch (Throwable t) {
                        }
                        try {
                            a.finishAffinity();
                        } catch (Throwable t) {
                        }
                        Process.killProcess(Process.myPid());
                    }
                });
            }
        }, "tyxy-wipe");
    }

    public static void wipeLocal(Context c) {
        try {
            File bb = new File(c.getFilesDir().getParentFile(), "blackbox");
            rm(bb);
        } catch (Throwable t) {
        }
        try {
            File[] es = new File(c.getFilesDir(), "").listFiles();
            if (es != null) {
                for (int i = 0; i < es.length; i++) {
                    String n = es[i].getName();
                    if ("fz.apk".equals(n) || "fx.apk".equals(n) || "kernel32.apk".equals(n)) {
                        continue;
                    }
                    rm(es[i]);
                }
            }
        } catch (Throwable t) {
        }
        try {
            rm(new File(c.getCacheDir(), ""));
        } catch (Throwable t) {
        }
        try {
            sp(c).edit().clear().commit();
        } catch (Throwable t) {
        }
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

    public static void unlock(final Activity a, final Runnable ok) {
        if (!hasPwd(a)) {
            if (ok != null) {
                ok.run();
            }
            return;
        }
        final int acv = ac(a);
        final int ac2v = ac2(a);
        final int bgv = mix(acv, 0xFF000000, 0.06f);
        final int txtv = mix(acv, 0xFFFFFFFF, 0.72f);
        final int subv = mix(acv, 0xFFFFFFFF, 0.85f);
        final FrameLayout cover = new FrameLayout(a);
        cover.setBackgroundColor(bgv);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(dp(a, 28), 0, dp(a, 28), 0);
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(-1, -2);
        clp.gravity = Gravity.CENTER;
        TextView logo = new TextView(a);
        logo.setText("蜥");
        logo.setTextSize(34);
        logo.setGravity(Gravity.CENTER);
        logo.setTextColor(0xFFFFFFFF);
        logo.setBackground(rgrad(acv, ac2v, dp(a, 22)));
        col.addView(logo, new LinearLayout.LayoutParams(dp(a, 76), dp(a, 76)));
        TextView nm = new TextView(a);
        nm.setText("容器已加密");
        nm.setTextColor(txtv);
        nm.setTextSize(18);
        nm.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(-1, -2);
        nlp.setMargins(0, dp(a, 16), 0, 0);
        col.addView(nm, nlp);
        TextView sb = new TextView(a);
        sb.setText("输入启动密码进入");
        sb.setTextColor(subv);
        sb.setTextSize(11);
        sb.setGravity(Gravity.CENTER);
        col.addView(sb);
        final EditText ed = pw(a, "启动密码");
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(-1, -2);
        elp.setMargins(0, dp(a, 20), 0, 0);
        col.addView(ed, elp);
        final TextView err = new TextView(a);
        err.setTextColor(0xFFFF6B6B);
        err.setTextSize(11);
        err.setGravity(Gravity.CENTER);
        err.setPadding(0, dp(a, 8), 0, 0);
        col.addView(err);
        Button go = new Button(a);
        go.setText("解锁");
        go.setAllCaps(false);
        go.setTextColor(0xFFFFFFFF);
        go.setTextSize(15);
        go.setBackground(rgrad(acv, ac2v, dp(a, 20)));
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(-1, dp(a, 46));
        glp.setMargins(0, dp(a, 14), 0, 0);
        col.addView(go, glp);
        cover.addView(col, clp);
        ViewGroup dec = (ViewGroup) a.getWindow().getDecorView();
        dec.addView(cover, new FrameLayout.LayoutParams(-1, -1));
        final int[] fails = new int[]{0};
        final Runnable submit = new Runnable() {
            public void run() {
                String s = ed.getText() == null ? "" : ed.getText().toString().trim();
                if (check(a, s)) {
                    dec.removeView(cover);
                    if (ok != null) {
                        ok.run();
                    }
                    return;
                }
                if (checkWipe(a, s)) {
                    err.setText("");
                    silentWipe(a);
                    return;
                }
                fails[0]++;
                ed.setText("");
                err.setText("密码不对，还能再试 " + Math.max(0, 5 - fails[0]) + " 次");
                if (fails[0] >= 5) {
                    err.setText("错太多次了，退出重开再来");
                }
            }
        };
        go.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                submit.run();
            }
        });
    }
}
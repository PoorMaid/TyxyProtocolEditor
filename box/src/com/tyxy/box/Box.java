package com.tyxy.box;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.app.PendingIntent;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.text.InputType;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Icon;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.PopupWindow;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class Box extends Activity {

    static final int ACC = 0xFF35D6A4;
    static final int ACC2 = 0xFF1BA37C;
    int BG = 0xFF08120F;
    int CARD = 0xFF12211C;
    int CARD2 = 0xFF16281F;
    int TXT = 0xFFEAF7F2;
    int SUB = 0xFF87A99C;

    SharedPreferences sp;
    Handler h = new Handler(Looper.getMainLooper());

    LinearLayout headBox;
    TextView headSub;
    TextView statusText;
    TextView[] navs = new TextView[3];
    ScrollView[] pages = new ScrollView[3];
    LinearLayout[] bodies = new LinearLayout[3];
    FrameLayout stage;
    TextView fab;

    String keyword = "";
    int sortMode = 0;
    int tab = 0;
    int ac = ACC;
    int ac2 = ACC2;
    int acl = 0xFF7FE6C4;
    HashMap<String, Drawable> iconCache = new HashMap<String, Drawable>();
    HashSet<String> boxed = new HashSet<String>();
    HashSet<String> xpSet = new HashSet<String>();
    long xpStamp = 0;
    boolean batchMode = false;
    boolean refreshing = false;
    TextView refreshBtn;
    TextView banner32;
    TextView exitBtn;
    int batchUser = 0;
    HashSet<String> picked = new HashSet<String>();
    HashSet<Integer> expanded = new HashSet<Integer>();

    HashMap<Integer, ArrayList<String[]>> appCache = new HashMap<Integer, ArrayList<String[]>>();
    long appStamp = 0;
    ArrayList<String[]> localCache;
    int localGen = 0;

    protected void onCreate(Bundle b) {
        super.onCreate(b);
        sp = getSharedPreferences("box", 0);
        grpFilter = sp.getString("grpF", "");
        try {
            Share.load();
        } catch (Throwable t) {
        }
        Perf.reg(new Runnable() {
            public void run() {
                iconCache.clear();
                localIcons.clear();
                localCache = null;
                synchronized (appCache) {
                    appCache.clear();
                }
                AVC.clear();
            }
        });
        ac = sp.getInt("ac", ACC);
        ac2 = sp.getInt("ac2", ACC2);
        try {
            String sa = Share.get("ac", "");
            String sb = Share.get("ac2", "");
            if (sa.length() > 0) {
                int ta = Integer.parseInt(sa);
                int tb = sb.length() > 0 ? Integer.parseInt(sb) : ac2;
                if (ta != ac || tb != ac2) {
                    ac = ta;
                    ac2 = tb;
                    sp.edit().putInt("ac", ac).putInt("ac2", ac2).commit();
                }
            }
        } catch (Throwable t) {
        }
        acl = mix(ac, 0xFFFFFFFF, 0.45f);
        themeColors();
        final boolean cleanExit = sp.getBoolean("cleanExit", true);
        sp.edit().putBoolean("cleanExit", false).commit();
        log("---- 启动 v" + verName() + " ----" + (cleanExit ? "" : "（上次异常结束）"));
        crashGuard();
        needPerm();
        initCore();
        applySafety();
        buildUi();
        final boolean cleanExitF = cleanExit;
        h.postDelayed(new Runnable() {
            public void run() {
                Lock.unlock(Box.this, new Runnable() {
                    public void run() {
                        splashFlow();
                        startUp(cleanExitF);
                    }
                });
            }
        }, 120);
        shareWatch();
    }

    void startUp(boolean cleanExit) {
        h.postDelayed(new Runnable() {
            public void run() {
                boot();
                shortcutLaunch();
                int tb = getIntent() == null ? -1 : getIntent().getIntExtra("tab", -1);
                if (tb >= 0 && tb < 3) {
                    switchTab(tb);
                }
                ballSync();
                writeScope();
                h.postDelayed(new Runnable() {
                    public void run() {
                        autoCheck();
                    }
                }, 1600);
                Lock.pushToK32(Box.this);
                try {
                    String want = getIntent() == null ? null : getIntent().getStringExtra("tyxy_open");
                    if (want != null && want.length() > 0) {
                        getIntent().removeExtra("tyxy_open");
                        sp.edit().putString("pendingOpen", want.indexOf('@') > 0 ? want : (want + "@0")).commit();
                    }
                } catch (Throwable t) {
                }
                try {
                    String po = sp.getString("pendingOpen", "");
                    if (po != null && po.length() > 0) {
                        sp.edit().remove("pendingOpen").commit();
                        int i = po.lastIndexOf('@');
                        if (i > 0) {
                            open(po.substring(0, i), Integer.parseInt(po.substring(i + 1)));
                        }
                    }
                } catch (Throwable t) {
                }
                try {
                    if (getIntent() != null && getIntent().getBooleanExtra("wiped", false)) {
                        toast("容器已清空并初始化完成");
                    } else if (!cleanExit) {
                        toast("上次是异常结束的，日志里有记录（设置 → 看日志）");
                    }
                } catch (Throwable tx) {
                }
                try {
                    int t = getIntent() == null ? -1 : getIntent().getIntExtra("tab", -1);
                    if (t >= 0 && t < 3 && t != tab) {
                        switchTab(t);
                    }
                } catch (Throwable tx) {
                }
            }
        }, 200);
    }

    protected void onResume() {
        super.onResume();
        Ball.setFront(true);
        try {
            new android.os.Handler().postDelayed(new Runnable() {
                public void run() {
                    autoCheck();
                }
            }, 900);
        } catch (Throwable tAC) {
        }
        Guard.sync(this);
        try {
            if (pending32 != null && kernel32() && !kernel32Old()) {
                String[] pp = pending32;
                pending32 = null;
                hand32(new File(pp[0]), pp[1], pp[2]);
            }
        } catch (Throwable t) {
        }
        if (sp != null && sp.getBoolean("ball", false) && overlayOk()) {
            try {
                startService(new Intent(this, Ball.class));
            } catch (Throwable t) {
            }
        }
    }

    protected void onPause() {
        Ball.setFront(false);
        super.onPause();
    }

    protected void onDestroy() {
        try {
            h.removeCallbacksAndMessages(null);
        } catch (Throwable t) {
        }
        try {
            sp.edit().putBoolean("cleanExit", true).commit();
        } catch (Throwable t) {
        }
        super.onDestroy();
    }

    boolean overlayOk() {
        try {
            if (Build.VERSION.SDK_INT >= 23) {
                return Settings.canDrawOverlays(this);
            }
            return true;
        } catch (Throwable t) {
            return true;
        }
    }

    void askOverlay() {
        try {
            if (Build.VERSION.SDK_INT >= 23) {
                Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()));
                startActivity(i);
                toast("把「显示在其他应用上层」打开，回来会自动起球");
            } else {
                toast("这个系统不需要单独授权");
            }
        } catch (Throwable t) {
            try {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION));
            } catch (Throwable t2) {
                log("askOverlay fail " + t + " / " + t2);
                toast("请到系统设置里给本应用开悬浮窗权限");
            }
        }
    }

    void ballSync() {
        try {
            if (!sp.getBoolean("ball", false)) {
                stopService(new Intent(this, Ball.class));
                return;
            }
            if (!overlayOk()) {
                return;
            }
            startService(new Intent(this, Ball.class));
        } catch (Throwable t) {
            log("ballSync fail " + t);
        }
    }

    void ballToggle() {
        boolean on = sp.getBoolean("ball", false);
        if (!on) {
            sp.edit().putBoolean("ball", true).commit();
            if (!overlayOk()) {
                askOverlay();
                renderSettings();
                return;
            }
            ballSync();
            toast("悬浮球已开启，拖到边缘会吸住");
        } else {
            sp.edit().putBoolean("ball", false).commit();
            try {
                stopService(new Intent(this, Ball.class));
            } catch (Throwable t) {
            }
            toast("悬浮球已关闭");
        }
        renderSettings();
    }

    void crashGuard() {
        try {
            final Thread.UncaughtExceptionHandler old = Thread.getDefaultUncaughtExceptionHandler();
            Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
                public void uncaughtException(Thread t, Throwable e) {
                    try {
                        log("CRASH " + t.getName() + " " + android.util.Log.getStackTraceString(e));
                    } catch (Throwable x) {
                    }
                    if (old != null) {
                        old.uncaughtException(t, e);
                    }
                }
            });
        } catch (Throwable t) {
        }
    }

    String exportCfg() {
        try {
            StringBuilder sb = new StringBuilder();
            java.util.Map<String, ?> all = sp.getAll();
            java.util.Iterator<String> it = all.keySet().iterator();
            while (it.hasNext()) {
                String k = it.next();
                Object v = all.get(k);
                if (v == null) {
                    continue;
                }
                if (v instanceof String) {
                    sb.append(k).append('=').append(String.valueOf(v)).append('\n');
                } else if (v instanceof Boolean) {
                    sb.append(k).append('=').append(((Boolean) v).booleanValue() ? "true" : "false").append('\n');
                } else if (v instanceof Integer) {
                    sb.append(k).append('=').append(((Integer) v).intValue()).append('\n');
                }
            }
            String body = sb.toString();
            File d = new File(Environment.getExternalStorageDirectory(), "LizardBox");
            if (!d.exists()) {
                d.mkdirs();
            }
            File f = new File(d, "config.txt");
            Io.writeAtomic(f, Io.u8(body));
            Io.writeAtomic(new File(getFilesDir(), "config.txt"), Io.u8(body));
            try {
                File gf = Grp.file();
                if (gf.isFile() && gf.length() > 0) {
                    copy(gf, new File(d, "groups-backup.txt"));
                }
            } catch (Throwable gt) {
                log("export groups fail " + gt);
            }
            try {
                File td = Tpl.dir();
                File[] tfs = td.listFiles();
                if (tfs != null && tfs.length > 0) {
                    java.util.zip.ZipOutputStream tz = null;
                try {
                    tz = new java.util.zip.ZipOutputStream(new java.io.BufferedOutputStream(new java.io.FileOutputStream(new File(d, "config-tpl.zip"))));
                    zipDir(tz, td, "");
                } finally {
                    Io.close(tz);
                }
                }
            } catch (Throwable tt) {
                log("export tpl fail " + tt);
            }
            try {
                File hd = Hist.dir();
                File[] hfs = hd.listFiles();
                if (hfs != null && hfs.length > 0) {
                    java.util.zip.ZipOutputStream hz = null;
                    try {
                        hz = new java.util.zip.ZipOutputStream(new java.io.BufferedOutputStream(new java.io.FileOutputStream(new File(d, "config-hist.zip"))));
                        zipDir(hz, hd, "");
                    } finally {
                        Io.close(hz);
                    }
                }
            } catch (Throwable ht) {
                log("export hist fail " + ht);
            }
            File sd = new File(d, "scope");
            File[] sfs = sd.listFiles();
            if (sfs != null && sfs.length > 0) {
                java.util.zip.ZipOutputStream zo = null;
            try {
                zo = new java.util.zip.ZipOutputStream(new java.io.BufferedOutputStream(new java.io.FileOutputStream(new File(d, "config-scope.zip"))));
                zipDir(zo, sd, "");
            } finally {
                Io.close(zo);
            }
            }
            return f.getAbsolutePath();
        } catch (Throwable t) {
            log("exportCfg fail " + t);
            return "导出失败：" + t;
        }
    }

    int importCfg() {
        try {
            File f = new File(Environment.getExternalStorageDirectory(), "LizardBox/config.txt");
            if (!f.exists() || f.length() < 3) {
                f = new File(getFilesDir(), "config.txt");
            }
            if (!f.exists() || f.length() < 3) {
                toast("还没备份过");
                return 0;
            }
            byte[] b = Io.readAll(f, 4194304);
            String[] ls = new String(b, 0, b.length, "UTF-8").split("\n");
            SharedPreferences.Editor ed = sp.edit();
            int n = 0;
            for (int i = 0; i < ls.length; i++) {
                String line = ls[i].trim();
                int k = line.indexOf('=');
                if (k <= 0) {
                    continue;
                }
                String key = line.substring(0, k).trim();
                String val = line.substring(k + 1).trim();
                if ("true".equals(val) || "false".equals(val)) {
                    ed.putBoolean(key, "true".equals(val));
                } else if (val.matches("-?[0-9]{1,9}")) {
                    ed.putInt(key, Integer.parseInt(val));
                } else {
                    ed.putString(key, val);
                }
                n++;
            }
            ed.commit();
            ac = sp.getInt("ac", ACC);
            ac2 = sp.getInt("ac2", ACC2);
            acl = mix(ac, 0xFFFFFFFF, 0.45f);
            themeColors();
            dropApps();
            if (tab == 0) {
                renderContainer();
            } else if (tab == 1) {
                renderLocal();
            } else {
                renderSettings();
            }
            refresh();
            bootFx();
            writeScope();
            File sz = new File(Environment.getExternalStorageDirectory(), "LizardBox/config-scope.zip");
            if (sz.isFile()) {
                unzipScopes(sz, new File(Environment.getExternalStorageDirectory(), "LizardBox/scope"));
            }
            File tz = new File(Environment.getExternalStorageDirectory(), "LizardBox/config-tpl.zip");
            if (tz.isFile()) {
                try {
                    Tpl.dir().mkdirs();
                    unzipScopes(tz, Tpl.dir());
                    Audit.log("恢复模板：现有 " + Tpl.names().size() + " 个");
                } catch (Throwable te) {
                    log("import tpl fail " + te);
                }
            }
            File hz = new File(Environment.getExternalStorageDirectory(), "LizardBox/config-hist.zip");
            if (hz.isFile()) {
                try {
                    Hist.dir().mkdirs();
                    unzipScopes(hz, Hist.dir());
                    Hist.prune();
                    Audit.log("恢复历史：现 " + Hist.list().size() + " 条");
                } catch (Throwable th) {
                    log("import hist fail " + th);
                }
            }
            File gb = new File(Environment.getExternalStorageDirectory(), "LizardBox/groups-backup.txt");
            if (gb.isFile() && gb.length() > 0) {
                Grp.load(true);
                int before = Grp.list().size();
                copy(gb, Grp.file());
                Grp.load(true);
                Audit.log("恢复分组：备份 " + before + " 组 → 现有 " + Grp.list().size() + " 组");
            }
            return n;
        } catch (Throwable t) {
            log("importCfg fail " + t);
            return 0;
        }
    }

    void shortcutLaunch() {
        try {
            Intent it = getIntent();
            if (it == null) {
                return;
            }
            final String pkg = it.getStringExtra("pkg");
            final int user = it.getIntExtra("user", 0);
            if (pkg == null) {
                return;
            }
            h.postDelayed(new Runnable() {
                public void run() {
                    if (Bb.launch(pkg, user)) {
                        finish();
                    } else {
                        toast("打不开 " + pkg);
                    }
                }
            }, 500);
        } catch (Throwable t) {
        }
    }

    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        shortcutLaunch();
    }

    void needPerm() {
        try {
            if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 12);
                log("ask notify permission");
            }
        } catch (Throwable t) {
        }
        try {
            if (Build.VERSION.SDK_INT < 23 || Build.VERSION.SDK_INT >= 29) {
                return;
            }
            if (checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE") == PackageManager.PERMISSION_GRANTED) {
                return;
            }
            requestPermissions(new String[]{"android.permission.READ_EXTERNAL_STORAGE", "android.permission.WRITE_EXTERNAL_STORAGE"}, 11);
            log("ask storage permission");
        } catch (Throwable t) {
            log("perm ex " + t);
        }
    }

    public void onRequestPermissionsResult(int c, String[] p, int[] g) {
        super.onRequestPermissionsResult(c, p, g);
        if (c == 12) {
            boolean ok = g != null && g.length > 0 && g[0] == PackageManager.PERMISSION_GRANTED;
            log("notify perm result " + ok);
            Guard.sync(this);
            if (ok) {
                toast("通知已开，后台守护那条通知会一直挂着");
            } else {
                toast("没给通知权限，后台守护看不到通知，后台也更容易被清");
            }
            if (tab == 2) {
                renderSettings();
            }
        }
        if (c == 11) {
            boolean ok = g != null && g.length > 0 && g[0] == PackageManager.PERMISSION_GRANTED;
            log("perm result " + ok);
            if (!ok) {
                toast("没给存储权限，日志和导出会存到应用内部目录");
            }
            refresh();
        }
    }

    void log(String m) {
        try {
            File lf = new File(getFilesDir(), "log.txt");
            if (lf.length() > 400 * 1024) {
                byte[] all = Io.readAll(lf, 400 * 1024);
                int off = all.length;
                int keep = 200 * 1024;
                int st = Math.max(0, off - keep);
                Io.writeAtomic(lf, java.util.Arrays.copyOfRange(all, st, off));
            }
        } catch (Throwable t) {
        }
        String line = new java.text.SimpleDateFormat("MM-dd HH:mm:ss").format(new java.util.Date()) + " " + m + "\n";
        try {
            File d = new File(Environment.getExternalStorageDirectory(), "LizardBox");
            if (!d.exists()) {
                d.mkdirs();
            }
            Io.append(new File(d, "log.txt"), Io.u8(line));
        } catch (Throwable t) {
        }
        try {
            Io.append(new File(getFilesDir(), "log.txt"), Io.u8(line));
        } catch (Throwable t) {
        }
    }

    String readText(File f) {
        return Logs.read(f);
    }

    String readLog() {
        try {
            File f = new File(getFilesDir(), "log.txt");
            if (!f.exists()) {
                return "没有日志";
            }
            long len = f.length();
            int want = (int) (len > 200000 ? 200000 : len);
            java.io.RandomAccessFile ra = new java.io.RandomAccessFile(f, "r");
            ra.seek(len - want);
            byte[] b = new byte[want];
            int n = ra.read(b);
            ra.close();
            String s = new String(b, 0, n, "UTF-8");
            return s.length() > 8000 ? s.substring(s.length() - 8000) : s;
        } catch (Throwable t) {
            return "日志读不出来：" + t;
        }
    }

    void clearLog() {
        try {
            new File(getFilesDir(), "log.txt").delete();
            new File(new File(Environment.getExternalStorageDirectory(), "LizardBox"), "log.txt").delete();
            log("log cleared");
            toast("日志已清空");
        } catch (Throwable t) {
        }
    }

    String exportLog() {
        String s = readLog();
        try {
            File d = new File(Environment.getExternalStorageDirectory(), "LizardBox");
            if (!d.exists()) {
                d.mkdirs();
            }
            File f = new File(d, "日志.txt");
            Io.writeText(f, s);
            return f.getAbsolutePath();
        } catch (Throwable t) {
            try {
                File f2 = new File(getExternalFilesDir(null), "日志.txt");
                Io.writeText(f2, s);
                return f2.getAbsolutePath();
            } catch (Throwable t2) {
                return "导出失败：" + t2;
            }
        }
    }

    void err(String title, String msg) {
        log(title + " | " + msg);
        dlg(title, msg, "知道了", null, null);
    }

    void dlg(String title, String msg, String ok, String cancel, final Runnable onOk) {
        try {
            final Dialog d = new Dialog(this);
            d.requestWindowFeature(Window.FEATURE_NO_TITLE);
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setBackground(grad(CARD2, BG, 22));
            col.setPadding(dp(18), dp(18), dp(18), dp(14));
            col.addView(text(title, TXT, 16));
            TextView m = text(msg, SUB, 12);
            m.setLineSpacing(dp(3), 1.25f);
            m.setTextIsSelectable(true);
            ScrollView sv = new ScrollView(this);
            sv.addView(m);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
            slp.setMargins(0, dp(9), 0, dp(14));
            col.addView(sv, slp);
            LinearLayout bar = new LinearLayout(this);
            bar.setGravity(Gravity.END);
            if (cancel != null) {
                TextView c = text(cancel, SUB, 13);
                c.setPadding(dp(14), dp(10), dp(14), dp(10));
                c.setBackground(ripple(CARD, 14));
                c.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        d.dismiss();
                    }
                });
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-2, -2);
                clp.setMargins(0, 0, dp(8), 0);
                bar.addView(c, clp);
            }
            TextView o = text(ok, onAcc(), 13);
            o.setGravity(Gravity.CENTER);
            o.setPadding(dp(20), dp(10), dp(20), dp(10));
            o.setBackground(grad(ac, ac2, 14));
            o.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    d.dismiss();
                    if (onOk != null) {
                        onOk.run();
                    }
                }
            });
            bar.addView(o);
            col.addView(bar);
            d.setContentView(col);
            Window w = d.getWindow();
            if (w != null) {
                w.setBackgroundDrawableResource(android.R.color.transparent);
                w.setLayout(dp(300), -2);
            }
            d.show();
        } catch (Throwable t) {
            toast(title + " " + msg);
        }
    }

    boolean coreOk() {
        try {
            Class<?> k = Class.forName("top.niunaijun.blackbox.BlackBoxCore");
            Object c = k.getMethod("get").invoke(null);
            Object u = c.getClass().getMethod("getUsers").invoke(c);
            return u != null;
        } catch (Throwable t) {
            return false;
        }
    }

    Object loader() {
        try {
            Class<?> am = Class.forName("top.niunaijun.blackboxa.app.AppManager");
            return am.getMethod("getMBlackBoxLoader").invoke(null);
        } catch (Throwable t) {
            return null;
        }
    }

    boolean swGet(String name) {
        try {
            Object l = loader();
            if (l == null) {
                return false;
            }
            Object v = l.getClass().getMethod("access$getM" + name + "$p", l.getClass()).invoke(null, l);
            return Boolean.TRUE.equals(v);
        } catch (Throwable t) {
            return false;
        }
    }

    void swSet(String name, boolean on) {
        try {
            Object l = loader();
            if (l == null) {
                return;
            }
            l.getClass().getMethod("access$setM" + name + "$p", l.getClass(), boolean.class).invoke(null, l, Boolean.valueOf(on));
            log("switch " + name + "=" + on);
        } catch (Throwable t) {
            log("switch " + name + " fail " + t);
        }
    }

    void hideSwitch(String prop, boolean on) {
        boolean ok = Bb.cfgSet(prop, on);
        log("cfg " + prop + "=" + on + " ok=" + ok);
        if (!ok) {
            toast("这个内核不认这个开关，已记进日志");
        } else {
            toast((on ? "已开 " : "已关 ") + prop + " · 重启容器里的应用后生效");
        }
        renderSettings();
    }

    void gmsDo(final int u, final boolean install) {
        say(install ? "正在把 Google 服务装进空间 " + u : "正在卸载空间 " + u + " 的 Google 服务");
        Perf.bg(new Runnable() {
            public void run() {
                final String r = install ? Bb.gmsInstall(u) : Bb.gmsRemove(u);
                log("gms " + u + " install=" + install + " -> " + r);
                h.post(new Runnable() {
                    public void run() {
                        toast("ok".equals(r) ? (install ? "装好了 · 重启容器里的应用生效" : "卸载完成") : r);
                        renderSettings();
                    }
                });
            }
        }, "tyxy-gms");
    }

    void applySafety() {
        if (!sp.getBoolean("safetyInit", false)) {
            Bb.cfgSet("HideRoot", false);
            Bb.cfgSet("HideXposed", false);
            Bb.cfgSet("DaemonEnable", true);
            sp.edit().putBoolean("safetyInit", true).commit();
            log("safety switches: hideRoot off / hideXposed off / daemon on");
            return;
        }
        if (!sp.getBoolean("safetyFix3", false)) {
            if (Bb.cfgGet("HideXposed")) {
                Bb.cfgSet("HideXposed", false);
                log("safetyFix3: hideXposed -> off");
            }
            sp.edit().putBoolean("safetyFix3", true).commit();
        }
    }

    void initCore() {
        try {
            if (coreOk()) {
                return;
            }
            Class<?> k = Class.forName("top.niunaijun.blackbox.BlackBoxCore");
            Object c = k.getMethod("get").invoke(null);
            k.getMethod("doCreate").invoke(c);
            log("core doCreate done ok=" + coreOk());
        } catch (Throwable t) {
            log("core doCreate fail " + t);
        }
    }

    int dp(int v) {
        return (int) (getResources().getDisplayMetrics().density * v + 0.5f);
    }

    GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        if (radius >= 10) {
            d.setStroke(dp(1), 0x1CFFFFFF);
        }
        return d;
    }

    GradientDrawable grad(int c1, int c2, int radius) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{c1, c2});
        d.setCornerRadius(dp(radius));
        return d;
    }

    Drawable ripple(int color, int radius) {
        if (sp != null && !sp.getBoolean("uiFx", true)) {
            return round(color, radius);
        }
        return new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), round(color, radius), null);
    }

    TextView text(String s, int color, int size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(color);
        t.setTextSize(size);
        t.setPadding(0, dp(3), 0, dp(3));
        return t;
    }

    Button chip(String s, boolean on) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextSize(13);
        b.setTextColor(on ? BG : TXT);
        b.setBackground(on ? grad(ac, ac2, 14) : round(CARD2, 14));
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setPadding(dp(2), 0, dp(2), 0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(40), 1f);
        lp.setMargins(dp(3), 0, dp(3), 0);
        b.setLayoutParams(lp);
        return b;
    }

    void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);

        headBox = new LinearLayout(this);
        headBox.setOrientation(LinearLayout.VERTICAL);
        headBox.setBackground(grad(mix(ac, 0xFF123027, 0.18f), CARD, 20));
        headBox.setPadding(dp(16), dp(14), dp(16), dp(12));

        LinearLayout trow = new LinearLayout(this);
        trow.setGravity(Gravity.CENTER_VERTICAL);
        ImageView badge = new ImageView(this);
        try {
            int id = getResources().getIdentifier("ic_launcher", "mipmap", getPackageName());
            if (id != 0) {
                badge.setImageResource(id);
            }
        } catch (Throwable t) {
        }
        badge.setBackground(round(0x14FFFFFF, 12));
        badge.setPadding(dp(3), dp(3), dp(3), dp(3));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(42), dp(42));
        blp.setMargins(0, 0, dp(10), 0);
        trow.addView(badge, blp);

        LinearLayout tcol = new LinearLayout(this);
        tcol.setOrientation(LinearLayout.VERTICAL);
        tcol.addView(text("蜥蜴免root修改器", TXT, 20));
        headSub = text("双内核 · 分身隔离 · 模块内置", SUB, 10);
        tcol.addView(headSub);
        trow.addView(tcol, new LinearLayout.LayoutParams(0, -2, 1f));
        headBox.addView(trow);

        statusText = text("", SUB, 10);
        statusText.setBackground(round(0x14000000, 10));
        statusText.setPadding(dp(8), dp(3), dp(8), dp(3));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.setMargins(0, dp(8), 0, 0);
        headBox.addView(statusText, slp);

        LinearLayout rrow = new LinearLayout(this);
        rrow.setGravity(Gravity.CENTER_VERTICAL);
        refreshBtn = new TextView(this);
        refreshBtn.setText("立即刷新");
        refreshBtn.setTextSize(13);
        refreshBtn.setTextColor(onAcc());
        refreshBtn.setGravity(Gravity.CENTER);
        refreshBtn.setBackground(grad(ac, ac2, 12));
        refreshBtn.setPadding(dp(6), dp(9), dp(6), dp(9));
        refreshBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                refreshAll();
            }
        });
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(0, -2, 1f);
        rlp.setMargins(0, dp(8), dp(8), 0);
        rrow.addView(refreshBtn, rlp);
        exitBtn = new TextView(this);
        exitBtn.setText("安全退出");
        exitBtn.setTextSize(13);
        exitBtn.setTextColor(0xFFFFD9CF);
        exitBtn.setGravity(Gravity.CENTER);
        exitBtn.setBackground(grad(0xFF8C3A2E, 0xFF61241C, 12));
        exitBtn.setPadding(dp(6), dp(9), dp(6), dp(9));
        exitBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                quitAsk();
            }
        });
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(0, -2, 0.78f);
        elp.setMargins(0, dp(8), dp(8), 0);
        rrow.addView(exitBtn, elp);
        TextView rtip = text("停应用 · 覆盖最新包 · 不退容器", SUB, 10);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, -2, 1.5f);
        tlp.setMargins(0, dp(8), 0, 0);
        rrow.addView(rtip, tlp);
        headBox.addView(rrow);
        try {
            Button j32 = chip("进 32 位容器 ›", false);
            j32.setTextSize(12);
            j32.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (int32Have() < 0 || kernel32NeedUp()) {
                        installKernel();
                    } else {
                        open32();
                    }
                }
            });
            banner32 = j32;
            LinearLayout.LayoutParams jlp = new LinearLayout.LayoutParams(-1, dp(36));
            jlp.setMargins(0, dp(8), 0, 0);
            headBox.addView(j32, jlp);
            updateBanner32();
        } catch (Throwable t) {
        }
        root.addView(headBox);

        stage = new FrameLayout(this);
        stage.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1f));
        for (int i = 0; i < 3; i++) {
            ScrollView sv = new ScrollView(this);
            sv.setFillViewport(true);
            sv.setClipToPadding(false);
            LinearLayout body = new LinearLayout(this);
            body.setOrientation(LinearLayout.VERTICAL);
            body.setPadding(dp(14), dp(8), dp(14), dp(110));
            sv.addView(body);
            sv.setVisibility(i == 0 ? View.VISIBLE : View.GONE);
            pages[i] = sv;
            bodies[i] = body;
            stage.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        }

        fab = new TextView(this);
        fab.setText("＋");
        fab.setTextSize(26);
        fab.setTextColor(onAcc());
        fab.setGravity(Gravity.CENTER);
        fab.setBackground(grad(ac, ac2, 22));
        fab.setElevation(dp(8));
        FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(dp(52), dp(52));
        flp.gravity = Gravity.BOTTOM | Gravity.END;
        flp.setMargins(0, 0, dp(14), dp(18));
        fab.setLayoutParams(flp);
        fab.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                fab.animate().rotation(45f).setDuration(170).withEndAction(new Runnable() {
                    public void run() {
                        fab.animate().rotation(0f).setDuration(150).start();
                    }
                }).start();
                actions();
            }
        });
        stage.addView(fab);
        root.addView(stage);

        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setBackgroundColor(0xFF0B1712);
        nav.setPadding(dp(8), dp(6), dp(8), dp(6));
        String[] names = new String[]{"容器", "导入", "设置"};
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            TextView tv = new TextView(this);
            tv.setText(names[i]);
            tv.setGravity(Gravity.CENTER);
            tv.setTextSize(13);
            tv.setPadding(0, dp(9), 0, dp(9));
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, -2, 1f);
            nlp.setMargins(dp(4), 0, dp(4), 0);
            tv.setLayoutParams(nlp);
            tv.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    switchTab(idx);
                }
            });
            navs[i] = tv;
            nav.addView(tv);
        }
        root.addView(nav);

        setContentView(root);
        switchTab(0);
        refresh();
    }

    void switchTab(int t) {
        if (t != 0 && batchMode) {
            batchMode = false;
            picked.clear();
        }
        tab = t;
        for (int i = 0; i < 3; i++) {
            boolean on = i == t;
            navs[i].setTextColor(on ? BG : SUB);
            navs[i].setBackground(on ? grad(ac, ac2, 12) : round(0x00000000, 12));
            pages[i].setVisibility(on ? View.VISIBLE : View.GONE);
        }
        View p = pages[t];
        if (sp.getBoolean("anim", true)) {
            p.setAlpha(0f);
            p.setTranslationY(dp(12));
            p.animate().alpha(1f).translationY(0f).setDuration(220).setInterpolator(new DecelerateInterpolator()).start();
        }
        try {
            fab.setVisibility(t == 0 ? View.VISIBLE : View.GONE);
        } catch (Throwable e) {
        }
        if (t == 0) {
            renderContainer();
        } else if (t == 1) {
            renderLocal();
        } else {
            renderSettings();
        }
        refresh();
    }

    int visibleAppCount() {
        java.util.LinkedHashSet<String> seen = new java.util.LinkedHashSet<String>();
        ArrayList<Integer> us = Bb.users();
        for (int i = 0; i < us.size(); i++) {
            int uid = us.get(i).intValue();
            ArrayList<String[]> li = apps(uid);
            for (int j = 0; j < li.size(); j++) {
                String p = li.get(j)[0];
                if (!isBuiltin(p)) {
                    seen.add(uid + "@" + p);
                }
            }
        }
        return seen.size();
    }

    void refresh() {
        try {
            int n = visibleAppCount();
            statusText.setText("空间 " + Bb.users().size() + "　应用 " + n + "　" + (is64() ? "64 位" : "32 位")
                    + "　32 内核 " + (kernel32() ? "就绪" : "未装"));
        } catch (Throwable t) {
            statusText.setText("");
        }
    }

    String[] locTarget;
    ArrayList<String[]> locAll;

    void locPage() {
        tab = 2;
        bodies[2].removeAllViews();
        scrollTop(2);
        TextView h1 = text("虚拟定位", TXT, 18);
        h1.setPadding(dp(2), dp(4), 0, dp(2));
        bodies[2].addView(h1);
        bodies[2].addView(text("和 BlackBox 自带的那套共用同一份配置（fake-location.conf），设完重启应用生效。", SUB, 10));
        TextView back = text("‹  返回设置", onAcc(), 12);
        back.setGravity(Gravity.CENTER);
        back.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        back.setPadding(dp(14), dp(8), dp(14), dp(8));
        back.setBackground(round(ac, 12));
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                settingsPage = 0;
                renderSettings();
            }
        });
        bodies[2].addView(back);

        String raw = sp.getString("loc", "");
        final ArrayList<String[]> recs = Loc.parse(raw);

        LinearLayout tools = new LinearLayout(this);
        tools.setOrientation(LinearLayout.HORIZONTAL);
        TextView all = chip("全部应用统一设点", true);
        all.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                locTarget = new String[]{"*", "0"};
                openMap(0, 0, false);
            }
        });
        TextView clr = chip("清空全部", false);
        clr.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                sp.edit().putString("loc", "").commit();
                ArrayList<String[]> none = new ArrayList<String[]>();
                ArrayList<String[]> olds = Loc.parse(sp.getString("locOld", ""));
                for (int i = 0; i < olds.size(); i++) {
                    none.add(new String[]{olds.get(i)[0], olds.get(i)[1], "0,0", "0"});
                }
                Loc.apply(Box.this, none);
                toast("已全部清空");
                locPage();
            }
        });
        tools.addView(all);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-2, -2);
        tl.setMargins(dp(8), 0, 0, 0);
        tools.addView(clr, tl);
        bodies[2].addView(tools);

        LinearLayout t2 = new LinearLayout(this);
        t2.setOrientation(LinearLayout.HORIZONTAL);
        TextView dr = chip(Loc.driftOn ? ("漂移 开 ±" + (int) Loc.driftM + "m") : "漂移 关", Loc.driftOn);
        dr.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Loc.driftOn = !Loc.driftOn;
                toast(Loc.driftOn ? "已开漂移，坐标会小幅随机，看着像真的" : "已关漂移，坐标一个点不动");
                locPage();
            }
        });
        t2.addView(dr);
        TextView ac = chip("精度 " + (int) Loc.accuracy + "m", false);
        ac.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                askNum("上报精度（米）", String.valueOf((int) Loc.accuracy), 1);
            }
        });
        LinearLayout.LayoutParams t2l = new LinearLayout.LayoutParams(-2, -2);
        t2l.setMargins(dp(8), 0, 0, 0);
        t2.addView(ac, t2l);
        TextView al = chip("海拔 " + (int) Loc.altitude + "m", false);
        al.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                askNum("上报海拔（米）", String.valueOf((int) Loc.altitude), 2);
            }
        });
        LinearLayout.LayoutParams t2l2 = new LinearLayout.LayoutParams(-2, -2);
        t2l2.setMargins(dp(8), 0, 0, 0);
        t2.addView(al, t2l2);
        bodies[2].addView(t2);

        TextView st = text(Loc.status(), SUB, 10);
        st.setPadding(dp(2), dp(8), 0, 0);
        st.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                locPage();
            }
        });
        bodies[2].addView(st);
        if (Loc.routeOn) {
            TextView stop = chip("停止模拟", false);
            stop.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    Loc.stopRoute();
                    toast("已停止模拟");
                    locPage();
                }
            });
            bodies[2].addView(stop);
        }

        ArrayList<Integer> us = Bb.users();
        boolean any = false;
        for (int i = 0; i < us.size(); i++) {
            final int uid = us.get(i).intValue();
            ArrayList<String[]> li = apps(uid);
            if (li.isEmpty()) {
                continue;
            }
            any = true;
            bodies[2].addView(text("空间 " + uid + " · " + li.size() + " 个应用", SUB, 11));
            for (int j = 0; j < li.size(); j++) {
                final String pkg = li.get(j)[0];
                String label = li.get(j)[1];
                String rec = findLoc(recs, pkg, uid);
                bodies[2].addView(actRow(label, rec == null ? pkg + " · 未设位置" : pkg + " · " + rec,
                        rec == null ? "设点" : "已设", new View.OnClickListener() {
                            public void onClick(View v) {
                                locMenu(pkg, uid, label);
                            }
                        }));
            }
        }
        if (!any) {
            bodies[2].addView(text("容器里还没有应用，先导入一个再设位置。", SUB, 12));
        }
    }

    String findLoc(ArrayList<String[]> recs, String pkg, int uid) {
        for (int i = 0; i < recs.size(); i++) {
            String[] r = recs.get(i);
            if (r[0].equals(pkg) && r[1].equals(String.valueOf(uid)) && "1".equals(r[3])) {
                String[] ll = r[2].split(",");
                try {
                    return Loc.fmt(Double.parseDouble(ll[0])) + ", " + Loc.fmt(Double.parseDouble(ll[1]));
                } catch (Throwable t) {
                    return null;
                }
            }
        }
        return null;
    }

    void locMenu(final String pkg, final int uid, final String label) {
        String[] items = new String[]{"地图选点（搜索 / 定位 / 拖动）", "输入坐标", "直接重启这个应用", "清除这个应用的位置", "路线模拟（从这里走过去）", "停止路线模拟"};
        sheet(label, items, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (w == 0) {
                    locTarget = new String[]{pkg, String.valueOf(uid)};
                    String raw = sp.getString("loc", "");
                    String rec = findLoc(Loc.parse(raw), pkg, uid);
                    if (rec == null) {
                        openMap(0, 0, false);
                    } else {
                        try {
                            String[] ll = rec.split(", ");
                            if (ll.length >= 2) {
                                openMap(Double.parseDouble(ll[0]), Double.parseDouble(ll[1]), true);
                            } else {
                                openMap(0, 0, false);
                            }
                        } catch (Throwable t) {
                            openMap(0, 0, false);
                        }
                    }
                } else if (w == 1) {
                    askCoord(pkg, uid);
                } else if (w == 2) {
                    Bb.stop(pkg, uid);
                    h.postDelayed(new Runnable() {
                        public void run() {
                            Bb.launch(pkg, uid);
                        }
                    }, 400);
                    toast("已重启 " + pkg);
                } else if (w == 4) {
                    askRoute(pkg, uid);
                } else if (w == 5) {
                    Loc.stopRoute();
                    toast("已停止模拟");
                    locPage();
                } else {
                    saveLoc(new String[]{pkg, String.valueOf(uid)}, 0, 0);
                }
            }
        });
    }

    interface Tx {
        void ok(String s);
    }

    void askText(String title, String hint, String cur, final Tx cb) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), dp(8), dp(16), dp(4));
        if (hint != null && hint.length() > 0) {
            col.addView(text(hint, SUB, 11));
        }
        final EditText e = new EditText(this);
        e.setText(cur == null ? "" : cur);
        e.setTextSize(13);
        e.setSingleLine(false);
        col.addView(e);
        new android.app.AlertDialog.Builder(this).setTitle(title).setView(col)
                .setPositiveButton("保存", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        cb.ok(e.getText().toString().trim());
                    }
                }).setNegativeButton("取消", null).show();
    }

    void askNum(final String title, String def, final int kind) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), dp(8), dp(16), dp(4));
        final EditText e = new EditText(this);
        e.setText(def);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        col.addView(e);
        new android.app.AlertDialog.Builder(this).setTitle(title).setView(col)
                .setPositiveButton("确定", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        double v;
                        try {
                            v = Double.parseDouble(e.getText().toString().trim());
                        } catch (Throwable t) {
                            toast("格式不对");
                            return;
                        }
                        if (kind == 1) {
                            Loc.accuracy = (float) v;
                        } else {
                            Loc.altitude = v;
                        }
                        toast("已改，下一次上报生效");
                        locPage();
                    }
                }).setNegativeButton("取消", null).show();
    }

    void askRoute(final String pkg, final int uid) {
        String rec = findLoc(Loc.parse(sp.getString("loc", "")), pkg, uid);
        double s1 = 0;
        double o1 = 0;
        boolean hasStart = false;
        if (rec != null) {
            try {
                String[] ll = rec.split(", ");
                s1 = Double.parseDouble(ll[0]);
                o1 = Double.parseDouble(ll[1]);
                hasStart = true;
            } catch (Throwable t) {
                hasStart = false;
            }
        }
        if (!hasStart) {
            toast("先给这个应用设一个起点位置");
            return;
        }
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), dp(8), dp(16), dp(4));
        col.addView(text("起点就是现在设的 " + Loc.fmt(s1) + ", " + Loc.fmt(o1), SUB, 11));
        final EditText a = new EditText(this);
        a.setHint("终点纬度");
        a.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        final EditText b = new EditText(this);
        b.setHint("终点经度");
        b.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        final EditText c = new EditText(this);
        c.setHint("速度 km/h，走路 5、跑步 10、骑车 20、开车 60");
        c.setText("6");
        c.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        final android.widget.CheckBox lp = new android.widget.CheckBox(this);
        lp.setText("来回循环");
        col.addView(a);
        col.addView(b);
        col.addView(c);
        col.addView(lp);
        final double fs = s1;
        final double fo = o1;
        new android.app.AlertDialog.Builder(this).setTitle("路线模拟").setView(col)
                .setPositiveButton("开始走", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        try {
                            double la = Double.parseDouble(a.getText().toString().trim());
                            double ln = Double.parseDouble(b.getText().toString().trim());
                            if (Math.abs(la) > 90 || Math.abs(ln) > 180) {
                                toast("坐标超范围");
                                return;
                            }
                            double kmh;
                            try {
                                kmh = Double.parseDouble(c.getText().toString().trim());
                            } catch (Throwable t) {
                                kmh = 6;
                            }
                            if (kmh <= 0) {
                                kmh = 6;
                            }
                            String r = Loc.startRoute(Box.this, uid, pkg, fs, fo, la, ln, kmh, lp.isChecked());
                            toast("开始走：" + r + "，切回目标应用看");
                            locPage();
                        } catch (Throwable t) {
                            toast("格式不对");
                        }
                    }
                }).setNegativeButton("取消", null).show();
    }

    void askCoord(final String pkg, final int uid) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), dp(10), dp(16), dp(4));
        final EditText a = new EditText(this);
        a.setHint("纬度，如 23.6815");
        a.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        final EditText b = new EditText(this);
        b.setHint("经度，如 113.0560");
        b.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        col.addView(a);
        col.addView(b);
        new android.app.AlertDialog.Builder(this).setTitle("输入坐标").setView(col)
                .setPositiveButton("保存", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        try {
                            double la = Double.parseDouble(a.getText().toString().trim());
                            double ln = Double.parseDouble(b.getText().toString().trim());
                            if (Math.abs(la) > 90 || Math.abs(ln) > 180) {
                                toast("坐标超范围");
                                return;
                            }
                            saveLoc(new String[]{pkg, String.valueOf(uid)}, la, ln);
                        } catch (Throwable t) {
                            toast("格式不对");
                        }
                    }
                }).setNegativeButton("取消", null).show();
    }

    void openMap(double lat, double lng, boolean has) {
        try {
            Intent i = new Intent(this, MapPick.class);
            i.putExtra("lat", lat);
            i.putExtra("lng", lng);
            i.putExtra("has", has);
            startActivityForResult(i, 77);
        } catch (Throwable t) {
            err("打不开地图", String.valueOf(t));
        }
    }

    void saveLoc(String[] target, double lat, double lng) {
        String raw = sp.getString("loc", "");
        sp.edit().putString("locOld", raw).commit();
        ArrayList<String[]> recs = Loc.parse(raw);
        boolean has = !(lat == 0 && lng == 0);
        if ("*".equals(target[0])) {
            for (int i = 0; i < recs.size(); i++) {
                recs.get(i)[2] = lat + "," + lng;
                recs.get(i)[3] = has ? "1" : "0";
            }
            if (has) {
                sp.edit().putString("locAll", lat + "," + lng).commit();
            } else {
                sp.edit().remove("locAll").commit();
            }
            ArrayList<Integer> us = Bb.users();
            for (int i = 0; i < us.size(); i++) {
                ArrayList<String[]> li = apps(us.get(i).intValue());
                for (int j = 0; j < li.size(); j++) {
                    if (findIdx(recs, li.get(j)[0], us.get(i).intValue()) < 0) {
                        recs.add(new String[]{li.get(j)[0], String.valueOf(us.get(i).intValue()), lat + "," + lng, has ? "1" : "0"});
                    }
                }
            }
        } else {
            int idx = findIdx(recs, target[0], Integer.parseInt(target[1]));
            if (idx >= 0) {
                recs.get(idx)[2] = lat + "," + lng;
                recs.get(idx)[3] = has ? "1" : "0";
            } else {
                recs.add(new String[]{target[0], target[1], lat + "," + lng, has ? "1" : "0"});
            }
        }
        sp.edit().putString("loc", Loc.dump(recs)).commit();
        final String r = Loc.apply(this, recs);
        log("loc apply " + r + " n=" + recs.size());
        if (has) {
            toast("已设为 " + Loc.fmt(lat) + ", " + Loc.fmt(lng) + "，重启应用后生效");
            if (!"*".equals(target[0])) {
                locMenuByPkg(target[0], Integer.parseInt(target[1]));
            }
        } else {
            toast("已清除");
        }
        locPage();
    }

    void locMenuByPkg(final String pkg, final int uid) {
        Bb.stop(pkg, uid);
        h.postDelayed(new Runnable() {
            public void run() {
                Bb.launch(pkg, uid);
                toast("已重启应用，位置生效");
            }
        }, 500);
    }

    int findIdx(ArrayList<String[]> recs, String pkg, int uid) {
        for (int i = 0; i < recs.size(); i++) {
            if (recs.get(i)[0].equals(pkg) && recs.get(i)[1].equals(String.valueOf(uid))) {
                return i;
            }
        }
        return -1;
    }

    String instTag(String pkg) {
        boolean inst = Bb.modules().size() >= 0 && isBuiltinInstalled(pkg);
        boolean en = Bb.moduleEnabled(pkg);
        return (inst ? "1" : "0") + (en ? "1" : "0");
    }

    boolean isBuiltinInstalled(String pkg) {
        try {
            ArrayList<String[]> ms = Bb.modules();
            for (int i = 0; i < ms.size(); i++) {
                if (ms.get(i)[0].equals(pkg)) {
                    return true;
                }
            }
        } catch (Throwable t) {
        }
        return false;
    }

    String modTag(String t) {
        if (t == null || t.length() < 2) {
            return "未知";
        }
        boolean inst = t.charAt(0) == '1';
        boolean en = t.charAt(1) == '1';
        if (!inst) {
            return "未装";
        }
        return en ? "已装·注入开" : "已装·注入关";
    }

    void b32Mods() {
        String m = null;
        try {
            m = Bb32.mods(this);
        } catch (Throwable t) {
        }
        String txt;
        if (m == null || m.indexOf(',') < 0) {
            txt = "读不到 32 容器状态，可能是 32 容器没装或版本太旧。\n去设置 · 32 位应用里点一下更新。";
        } else {
            String[] a = m.split(",");
            txt = "辅助模块：" + modTag(a[0]) + "\n特效模块：" + modTag(a[1])
                    + (a.length > 2 ? "\n翻译模块：" + modTag(a[2]) : "")
                    + "\n\n模块注入在 32 容器进程里生效，和 64 位共用同一套模块文件。\n辅助模块的 native 部分（读内存）需要真 root，32 位里同样是 Java 部分可用。";
        }
        err("32 容器模块", txt);
    }

    void quitAsk() {
        new android.app.AlertDialog.Builder(this)
                .setTitle("安全退出")
                .setMessage("会按顺序做：\n1. 通知 32 容器停掉里面所有应用\n2. 停掉 64 位各空间里所有应用\n3. 写回作用域、清单等配置\n4. 退出本应用\n\n容器里的数据不会被删。")
                .setPositiveButton("继续", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        quitAsk2();
                    }
                })
                .setNegativeButton("取消", null).show();
    }

    void quitAsk2() {
        new android.app.AlertDialog.Builder(this)
                .setTitle("再确认一次")
                .setMessage("现在就退出？\n\n容器里正在跑的应用会被停掉；下次打开会重新拉起，数据都在。")
                .setPositiveButton("确定退出", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        quitAll();
                    }
                })
                .setNegativeButton("再想想", null).show();
    }

    void quitAll() {
        say("正在退出…");
        Perf.bg(new Runnable() {
            public void run() {
                int k32 = -1;
                try {
                    k32 = Bb32.stopAll(Box.this);
                } catch (Throwable t) {
                }
                log("quit: 32 stopped " + k32);
                int n = 0;
                try {
                    ArrayList<Integer> us = Bb.users();
                    for (int i = 0; i < us.size(); i++) {
                        int uid = us.get(i).intValue();
                        ArrayList<String[]> li = apps(uid);
                        for (int j = 0; j < li.size(); j++) {
                            if (Bb.stop(li.get(j)[0], uid)) {
                                n++;
                            }
                        }
                    }
                } catch (Throwable t) {
                }
                final int f64 = n;
                final int k32f = k32;
                try {
                    writeScope();
                } catch (Throwable t) {
                }
                try {
                    exportList();
                } catch (Throwable t) {
                }
                try {
                    sp.edit().putBoolean("cleanExit", true).commit();
                } catch (Throwable t) {
                }
                h.postDelayed(new Runnable() {
                    public void run() {
                        try {
                            stopService(new Intent(Box.this, Ball.class));
                        } catch (Throwable t) {
                        }
                        toast("已停 32 容器 " + (k32f < 0 ? "?" : String.valueOf(k32f)) + " 个、64 位 " + f64 + " 个，正在退出");
                        h.postDelayed(new Runnable() {
                            public void run() {
                                try {
                                    finishAffinity();
                                } catch (Throwable t) {
                                }
                                h.postDelayed(new Runnable() {
                                    public void run() {
                                        android.os.Process.killProcess(android.os.Process.myPid());
                                    }
                                }, 260);
                            }
                        }, 520);
                    }
                }, 200);
            }
        });
    }

    void openRaw() {
        try {
            Intent i = new Intent();
            i.setClassName(getPackageName(), "top.niunaijun.blackboxa.view.main.WelcomeActivity");
            startActivity(i);
        } catch (Throwable t) {
            try {
                Intent i2 = new Intent();
                i2.setClassName(getPackageName(), "top.niunaijun.blackboxa.view.main.MainActivity");
                startActivity(i2);
            } catch (Throwable t2) {
                err("进不去", "基底界面类名变了，可以反馈这个包：" + t);
            }
        }
    }

    void allStop() {
        say("正在回收内存…");
        try {
            Perf.trim();
        } catch (Throwable t) {
        }
        Perf.bg(new Runnable() {
            public void run() {
                int n = 0;
                try {
                    ArrayList<Integer> us = Bb.users();
                    for (int i = 0; i < us.size(); i++) {
                        int uid = us.get(i).intValue();
                        ArrayList<String[]> li = apps(uid);
                        for (int j = 0; j < li.size(); j++) {
                            if (Bb.stop(li.get(j)[0], uid)) {
                                n++;
                            }
                        }
                    }
                } catch (Throwable t) {
                }
                final int done = n;
                h.post(new Runnable() {
                    public void run() {
                        iconCache.clear();
                        localIcons.clear();
                        File c = new File(getCacheDir(), "ico");
                        rmDir(c);
                        say("");
                        toast("已停掉 " + done + " 个实例，缓存清掉了");
                        renderContainer();
                    }
                });
            }
        });
    }

    void rmDir(File d) {
        if (d == null || !d.exists()) {
            return;
        }
        File[] fs = d.listFiles();
        if (fs != null) {
            for (int i = 0; i < fs.length; i++) {
                if (fs[i].isDirectory()) {
                    rmDir(fs[i]);
                } else {
                    fs[i].delete();
                }
            }
        }
        d.delete();
    }

    void actions() {
        final String[] items = new String[]{"文件导入 APK", "批量导入 APK", "新建分身空间", "刷新列表", "清理导入缓存", "重装内置模块"};
        sheet("快捷操作", items, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (d != null) {
                    d.dismiss();
                }
                if (w == 0) {
                    pick(false);
                } else if (w == 1) {
                    pick(true);
                } else if (w == 2) {
                    newSpace();
                } else if (w == 3) {
                    dropApps();
                    switchTab(tab);
                } else if (w == 4) {
                    cleanCache();
                } else if (w == 5) {
                    sp.edit().putBoolean("fzDone", false).commit();
                    boot();
                    bootFx();
                    toast("已重新安装内置模块");
                }
            }
        });
    }

    void sheet(String title, String[] items, final DialogInterface.OnClickListener click) {
        try {
            final Dialog d = new Dialog(this);
            d.requestWindowFeature(Window.FEATURE_NO_TITLE);
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setBackground(grad(CARD2, BG, 20));
            col.setPadding(dp(14), dp(14), dp(14), dp(20));
            TextView t = text(title, TXT, 15);
            t.setPadding(dp(6), 0, 0, dp(8));
            col.addView(t);
            for (int i = 0; i < items.length; i++) {
                final int idx = i;
                TextView it = text(items[i], TXT, 14);
                it.setPadding(dp(14), dp(13), dp(14), dp(13));
                it.setBackground(ripple(CARD, 14));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                lp.setMargins(0, dp(5), 0, 0);
                it.setLayoutParams(lp);
                it.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        try {
                            d.dismiss();
                        } catch (Throwable t) {
                        }
                        click.onClick(null, idx);
                    }
                });
                col.addView(it);
            }
            d.setContentView(col);
            Window w = d.getWindow();
            if (w != null) {
                w.setBackgroundDrawableResource(android.R.color.transparent);
                w.setGravity(Gravity.BOTTOM);
                w.setLayout(-1, -2);
            }
            d.show();
        } catch (Throwable t) {
            new AlertDialog.Builder(this).setTitle(title).setItems(items, click).show();
        }
    }

    Drawable iconOf(String pkg) {
        Drawable c = iconCache.get(pkg);
        if (c != null) {
            return c;
        }
        Drawable d = null;
        File icoFile = new File(new File(getCacheDir(), "ico"), pkg.replace('.', '_') + ".png");
        try {
            if (icoFile.exists() && icoFile.length() > 0) {
                Bitmap bm = android.graphics.BitmapFactory.decodeFile(icoFile.getAbsolutePath());
                if (bm != null) {
                    Drawable db = new android.graphics.drawable.BitmapDrawable(getResources(), bm);
                    iconCache.put(pkg, db);
                    return db;
                }
            }
        } catch (Throwable t) {
        }
        try {
            PackageManager pm = Bb.guestPm();
            if (pm != null) {
                d = pm.getApplicationIcon(pkg);
            }
        } catch (Throwable t) {
        }
        if (d == null) {
            try {
                File f = privApk(pkg);
                if (f.exists()) {
                    PackageInfo pi = getPackageManager().getPackageArchiveInfo(f.getAbsolutePath(), 0);
                    if (pi != null && pi.applicationInfo != null) {
                        pi.applicationInfo.sourceDir = f.getAbsolutePath();
                        pi.applicationInfo.publicSourceDir = f.getAbsolutePath();
                        d = pi.applicationInfo.loadIcon(getPackageManager());
                    }
                }
            } catch (Throwable t) {
            }
        }
        if (d == null) {
            try {
                d = getPackageManager().getApplicationInfo(pkg, 0).loadIcon(getPackageManager());
            } catch (Throwable t) {
            }
        }
        if (d != null) {
            iconCache.put(pkg, d);
            saveIco(icoFile, d);
        }
        return d;
    }

    void saveIco(final File f, final Drawable d) {
        h.post(new Runnable() {
            public void run() {
                try {
                    int w = d.getIntrinsicWidth() > 0 ? d.getIntrinsicWidth() : 96;
                    int hh = d.getIntrinsicHeight() > 0 ? d.getIntrinsicHeight() : 96;
                    w = Math.min(w, 192);
                    hh = Math.min(hh, 192);
                    Bitmap bm = Bitmap.createBitmap(w, hh, Bitmap.Config.ARGB_8888);
                    Canvas cv = new Canvas(bm);
                    d.setBounds(0, 0, w, hh);
                    d.draw(cv);
                    File dir = f.getParentFile();
                    if (!dir.exists()) {
                        dir.mkdirs();
                    }
                    java.io.FileOutputStream fo = null;
                    try {
                        fo = new java.io.FileOutputStream(f);
                        bm.compress(Bitmap.CompressFormat.PNG, 92, fo);
                    } catch (Throwable t) {
                    } finally {
                        Io.close(fo);
                        bm.recycle();
                    }
                } catch (Throwable t) {
                }
            }
        });
    }

    View card(String title, String sub, Drawable icon, String action, View.OnClickListener click) {
        return card(title, sub, icon, action, click, 0);
    }

    View card(String title, String sub, Drawable icon, String action, View.OnClickListener click, int index) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setBackground(ripple(CARD, 16));
        int pad = sp.getBoolean("dense", false) ? 7 : 10;
        card.setPadding(dp(11), dp(pad), dp(9), dp(pad));
        card.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(5), 0, 0);
        card.setLayoutParams(lp);
        if (icon != null) {
            ImageView iv = new ImageView(this);
            iv.setImageDrawable(icon);
            iv.setBackground(round(0x12FFFFFF, 12));
            iv.setPadding(dp(3), dp(3), dp(3), dp(3));
            LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(dp(38), dp(38));
            ip.setMargins(0, 0, dp(10), 0);
            card.addView(iv, ip);
        }
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(text(title, TXT, 14));
        if (sub != null) {
            TextView t2 = text(sub, SUB, 9);
            t2.setMaxLines(2);
            col.addView(t2);
        }
        card.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
        if (action != null) {
            Button btn = chip(action, true);
            btn.setTextSize(12);
            btn.setLayoutParams(new LinearLayout.LayoutParams(dp(68), dp(34)));
            btn.setOnClickListener(click);
            card.addView(btn);
        } else if (click != null) {
            card.setOnClickListener(click);
        }
        card.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View v, MotionEvent e) {
                if (!sp.getBoolean("anim", true)) {
                    return false;
                }
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    v.animate().scaleX(0.98f).scaleY(0.98f).setDuration(90).start();
                } else if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
                    v.animate().scaleX(1f).scaleY(1f).setDuration(130).start();
                }
                return false;
            }
        });
        if (sp.getBoolean("anim", true)) {
            card.setAlpha(0f);
            card.setTranslationY(dp(10));
            card.animate().alpha(1f).translationY(0f).setStartDelay(Math.min(index, 9) * 26)
                    .setDuration(210).setInterpolator(new DecelerateInterpolator()).start();
        }
        return card;
    }

    View plain(String title, String sub, String action, View.OnClickListener click) {
        return card(title, sub, null, action, click, 0);
    }

    LinearLayout secBody;

    LinearLayout secTarget() {
        LinearLayout b = secBody;
        if (b == null) {
            return bodies[tab];
        }
        Object p = b.getParent();
        View t = pages[tab];
        int guard = 0;
        while (p != null && guard++ < 24) {
            if (p == t) {
                return b;
            }
            p = p instanceof View ? ((View) p).getParent() : null;
        }
        secBody = bodies[tab];
        return bodies[tab];
    }

    void section(String s) {
        TextView t = text(s, TXT, 13);
        t.setPadding(0, dp(14), 0, dp(2));
        secTarget().addView(t);
    }

    void say(final String s) {
        h.post(new Runnable() {
            public void run() {
                headSub.setText(s);
            }
        });
    }

    void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    String bk32Sum() {
        File[] fs = new File(new File(Environment.getExternalStorageDirectory(), "LizardBox"), "backup32").listFiles();
        int n = 0;
        long b = 0;
        if (fs != null) {
            for (int i = 0; i < fs.length; i++) {
                if (fs[i].isFile() && fs[i].getName().endsWith(".zip")) {
                    n++;
                    b += fs[i].length();
                }
            }
        }
        return n == 0 ? "还没有备份 · 32 位应用的数据能单独打包带走" : "共 " + n + " 份 · 占用 " + fmtSize(b) + " · 可逐份删除";
    }

    void bk32Manage() {
        final File d = new File(new File(Environment.getExternalStorageDirectory(), "LizardBox"), "backup32");
        File[] fs = d.listFiles();
        final java.util.ArrayList<File> bs = new java.util.ArrayList<File>();
        long tot = 0;
        if (fs != null) {
            java.util.Arrays.sort(fs);
            for (int i = fs.length - 1; i >= 0; i--) {
                if (fs[i].isFile() && fs[i].getName().endsWith(".zip")) {
                    bs.add(fs[i]);
                    tot += fs[i].length();
                }
            }
        }
        if (bs.size() == 0) {
            toast("还没有 32 位备份");
            return;
        }
        String[] nm = new String[bs.size()];
        for (int i = 0; i < bs.size(); i++) {
            nm[i] = bs.get(i).getName() + "  " + fmtSize(bs.get(i).length());
        }
        pickSheet("备份管理 · 共 " + bs.size() + " 份 · " + fmtSize(tot), nm, -1, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface dd, int w) {
                final File f = bs.get(w);
                dlg("删除这份备份？", f.getName() + "\n" + fmtSize(f.length()), "删除", "取消", new Runnable() {
                    public void run() {
                        toast(f.delete() ? "已删除" : "删除失败");
                        bk32Manage();
                    }
                });
            }
        });
    }

    java.util.ArrayList<File> bk32List(String pkg) {
        java.util.ArrayList<File> r = new java.util.ArrayList<File>();
        File[] fs = new File(new File(Environment.getExternalStorageDirectory(), "LizardBox"), "backup32").listFiles();
        if (fs != null) {
            java.util.Arrays.sort(fs);
            for (int i = fs.length - 1; i >= 0; i--) {
                String n = fs[i].getName();
                if (fs[i].isFile() && n.startsWith(pkg + "-") && n.endsWith(".zip")) {
                    r.add(fs[i]);
                }
            }
        }
        return r;
    }

    String bk32Txt(File f) {
        String n = f.getName();
        int k = n.indexOf('-');
        String t = k > 0 && n.length() > k + 16 ? n.substring(k + 1, k + 16) : n;
        if (t.length() == 15) {
            t = t.substring(0, 8) + " " + t.substring(9, 11) + ":" + t.substring(11, 13);
        }
        return t + " · " + fmtSize(f.length());
    }

    File pubDir() {
        File d = new File(Environment.getExternalStorageDirectory(), "LizardBox/import");
        if (!d.exists()) {
            d.mkdirs();
        }
        return d;
    }

    File privDir() {
        File d = new File(getFilesDir(), "import");
        if (!d.exists()) {
            d.mkdirs();
        }
        return d;
    }

    File privApk(String pkg) {
        return new File(privDir(), pkg + ".apk");
    }

    String spaceName(int uid) {
        String n = sp.getString("sn" + uid, "");
        if (n == null || n.length() == 0) {
            return uid == 0 ? "主空间" : "分身 " + (uid < 10 ? "0" + uid : String.valueOf(uid));
        }
        return n;
    }

    View searchRow(final boolean container) {
        LinearLayout srow = new LinearLayout(this);
        srow.setOrientation(LinearLayout.HORIZONTAL);
        srow.setGravity(Gravity.CENTER_VERTICAL);
        srow.setBackground(round(CARD2, 14));
        srow.setPadding(dp(10), 0, dp(6), 0);
        LinearLayout.LayoutParams sp2 = new LinearLayout.LayoutParams(-1, -2);
        sp2.setMargins(0, dp(8), 0, dp(2));
        srow.setLayoutParams(sp2);
        final EditText ed = new EditText(this);
        ed.setHint(container ? "搜容器里的应用" : "搜应用名或包名");
        ed.setSingleLine(true);
        ed.setText(keyword);
        ed.setTextColor(TXT);
        ed.setHintTextColor(SUB);
        ed.setTextSize(13);
        ed.setBackgroundColor(Color.TRANSPARENT);
        srow.addView(ed, new LinearLayout.LayoutParams(0, dp(42), 1f));
        final Button cl = chip("×", false);
        cl.setLayoutParams(new LinearLayout.LayoutParams(dp(38), dp(32)));
        cl.setVisibility(keyword.length() > 0 ? View.VISIBLE : View.GONE);
        cl.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                ed.setText("");
                keyword = "";
                keepFocus = true;
                if (container) {
                    renderContainer();
                } else {
                    renderLocal();
                }
            }
        });
        srow.addView(cl);
        Button go = chip("搜", true);
        go.setLayoutParams(new LinearLayout.LayoutParams(dp(50), dp(32)));
        go.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                keyword = ed.getText().toString().trim();
                pushHist(keyword);
                if (container) {
                    renderContainer();
                } else {
                    renderLocal();
                }
            }
        });
        srow.addView(go);
        ed.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            public boolean onEditorAction(TextView v, int act, android.view.KeyEvent e) {
                keyword = v.getText().toString().trim();
                pushHist(keyword);
                if (container) {
                    renderContainer();
                } else {
                    renderLocal();
                }
                return true;
            }
        });
        ed.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence cs, int i, int c, int a) {
            }

            public void onTextChanged(CharSequence cs, int i, int b, int c) {
            }

            public void afterTextChanged(android.text.Editable et) {
                cl.setVisibility(et.length() > 0 ? View.VISIBLE : View.GONE);
                final String k = et.toString().trim();
                h.removeCallbacks(searchDeb);
                if (k.equals(keyword)) {
                    return;
                }
                searchDeb = new Runnable() {
                    public void run() {
                        if (isFinishing()) {
                            return;
                        }
                        keyword = k;
                        keepFocus = true;
                        if (k.length() >= 2) {
                            pushHist(k);
                        }
                        if (container) {
                            renderContainer();
                        } else {
                            renderLocal();
                        }
                    }
                };
                h.postDelayed(searchDeb, 320);
            }
        });
        if (keepFocus) {
            ed.requestFocus();
            ed.setSelection(ed.getText().length());
            keepFocus = false;
        }
        return srow;
    }

    String[] pending32;
    Runnable searchDeb;
    boolean keepFocus;

    boolean match(String label, String pkg) {
        if (keyword.length() == 0) {
            return true;
        }
        String k = keyword.trim().toLowerCase();
        if (k.startsWith("#")) {
            String q = k.substring(1).trim();
            if (q.length() == 0) {
                return true;
            }
            return pkg != null && pkg.toLowerCase().indexOf(q) >= 0;
        }
        return label.toLowerCase().indexOf(k) >= 0 || (pkg != null && pkg.toLowerCase().indexOf(k) >= 0);
    }

    long autoAt;
    volatile boolean autoBusy;

    void autoScopeScan() {
        if (autoBusy) {
            return;
        }
        if (!Share.getBool("autoScope", sp.getBoolean("autoScope", true))) {
            return;
        }
        if (System.currentTimeMillis() - autoAt < 15000L) {
            return;
        }
        autoAt = System.currentTimeMillis();
        autoBusy = true;
        Perf.bg(new Runnable() {
            public void run() {
                try {
                    String done = sp.getString("autoDone", null);
                    java.util.HashSet<String> ds = new java.util.HashSet<String>();
                    if (done != null) {
                        String[] a = done.split(",");
                        for (int i = 0; i < a.length; i++) {
                            if (a[i].length() > 0) {
                                ds.add(a[i]);
                            }
                        }
                    }
                    boolean first = (done == null);
                    String[] mods = new String[]{"com.tyxy.ga", "com.tyxy.fx", "com.tyxy.tmod"};
                    ArrayList<String[]> en = scopeEntries();
                    StringBuilder base = new StringBuilder();
                    boolean dirty = false;
                    for (int i = 0; i < en.size(); i++) {
                        String pkg = en.get(i)[0];
                        int uid = 0;
                        try {
                            uid = Integer.parseInt(en.get(i)[1]);
                        } catch (Throwable t) {
                            continue;
                        }
                        String key = pkg + "@" + uid;
                        if (base.length() > 0) {
                            base.append(',');
                        }
                        base.append(key);
                        if (first || ds.contains(key)) {
                            continue;
                        }
                        for (int m = 0; m < mods.length; m++) {
                            String mp = mods[m];
                            String rule = tplRule(mp);
                            if (rule.length() > 0) {
                                ArrayList<String> tpk = Tpl.of(rule);
                                if (tpk.isEmpty()) {
                                    log("autoScope: 模板 " + rule + " 不见了，回退到自动勾开关");
                                    setTplRule(mp, "");
                                } else if (!tpk.contains(pkg)) {
                                    continue;
                                }
                            } else if (!autoOn(mp)) {
                                continue;
                            }
                            String raw = sp.getString("sc_" + mp, "");
                            if ("none".equals(raw)) {
                                continue;
                            }
                            if (raw == null || raw.length() == 0 || "*".equals(raw)) {
                                continue;
                            }
                            if (raw.indexOf(key) >= 0) {
                                continue;
                            }
                            sp.edit().putString("sc_" + mp, raw + "," + key).commit();
                            dirty = true;
                        }
                    }
                    sp.edit().putString("autoDone", base.toString()).commit();
                    if (dirty) {
                        writeScope();
                        log("autoScope: 新装应用已自动勾进作用域");
                    }
                } catch (Throwable t) {
                    log("autoScope fail " + t);
                }
                autoBusy = false;
            }
        });
    }

    boolean inScopeVal(String v, String pkg) {
        if (v == null || v.length() == 0 || "*".equals(v)) {
            return true;
        }
        if ("none".equals(v)) {
            return false;
        }
        String[] it = v.split(",");
        for (int i = 0; i < it.length; i++) {
            String o = it[i].trim();
            int q = o.indexOf('@');
            if (q > 0) {
                o = o.substring(0, q);
            }
            if (o.equals(pkg)) {
                return true;
            }
        }
        return false;
    }

    int scopeMissCount() {
        try {
            String v = sp.getString("sc_com.tyxy.ga", "");
            if ("*".equals(v) || v.length() == 0) {
                return 0;
            }
            ArrayList<String[]> li = apps(0);
            java.util.HashSet<String> set = new java.util.HashSet<String>();
            String[] its = v.split(",");
            for (int i = 0; i < its.length; i++) {
                String o = its[i].trim();
                int q = o.indexOf('@');
                if (q > 0) {
                    o = o.substring(0, q);
                }
                if (o.length() > 0) {
                    set.add(o);
                }
            }
            int n = 0;
            for (int i = 0; i < li.size(); i++) {
                String p = li.get(i)[0];
                if (isBuiltin(p)) {
                    continue;
                }
                if (!set.contains(p)) {
                    n++;
                }
            }
            return n;
        } catch (Throwable t) {
            return 0;
        }
    }

    int scopeFilter = 0;
    String grpFilter = "";

    boolean grpOk(String pkg) {
        if (grpFilter.length() == 0) {
            return true;
        }
        String g = Grp.of(pkg);
        if ("-".equals(grpFilter)) {
            return g.length() == 0;
        }
        return grpFilter.equals(g);
    }

    void groupStrip(final LinearLayout body) {
        ArrayList<String> chk = Grp.list();
        if (grpFilter.length() > 0 && !"-".equals(grpFilter) && !chk.contains(grpFilter)) {
            grpFilter = "";
            sp.edit().putString("grpF", "").commit();
        }
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(-1, -2);
        wlp.setMargins(0, dp(8), 0, 0);
        wrap.setLayoutParams(wlp);
        LinearLayout hd = new LinearLayout(this);
        hd.setGravity(Gravity.CENTER_VERTICAL);
        hd.addView(text("分组", TXT, 11), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView mg = text("管理 ›", acl, 11);
        mg.setPadding(dp(6), dp(2), dp(2), dp(2));
        mg.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                groupManage();
            }
        });
        hd.addView(mg);
        wrap.addView(hd);
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(4), 0, 0);
        hs.addView(row);
        ArrayList<String> gs = Grp.list();
        ArrayList<String> names = new ArrayList<String>();
        ArrayList<String> vals = new ArrayList<String>();
        java.util.LinkedHashSet<String> alls = new java.util.LinkedHashSet<String>();
        ArrayList<Integer> us = Bb.users();
        for (int i = 0; i < us.size(); i++) {
            ArrayList<String[]> li = apps(us.get(i).intValue());
            for (int j = 0; j < li.size(); j++) {
                String p = li.get(j)[0];
                if (!isBuiltin(p)) {
                    alls.add(p);
                }
            }
        }
        ArrayList<String> allp = new ArrayList<String>(alls);
        HashMap<String, Integer> cnt = Grp.stat(allp);
        Integer uu = cnt.get("");
        int un = uu == null ? 0 : uu.intValue();
        names.add("全部");
        vals.add("");
        names.add("未分组 " + un);
        vals.add("-");
        for (int i = 0; i < gs.size(); i++) {
            Integer c = cnt.get(gs.get(i));
            names.add(gs.get(i) + " " + (c == null ? 0 : c.intValue()));
            vals.add(gs.get(i));
        }
        for (int i = 0; i < names.size(); i++) {
            final String vv = vals.get(i);
            boolean on = grpFilter.equals(vv);
            Button b = chip(names.get(i), on);
            b.setTextSize(11);
            if (on && false) {
                b.setTextColor(ac);
            }
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-2, dp(32));
            blp.setMargins(0, 0, dp(6), 0);
            b.setLayoutParams(blp);
            b.setPadding(dp(12), 0, dp(12), 0);
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    grpFilter = vv;
                    sp.edit().putString("grpF", vv).commit();
                    renderContainer();
                }
            });
            b.setOnLongClickListener(new View.OnLongClickListener() {
                public boolean onLongClick(View v) {
                    groupManage();
                    return true;
                }
            });
            row.addView(b);
        }
        wrap.addView(hs);
        body.addView(wrap);
    }

    void groupPick(final String pkg, final String label) {
        final ArrayList<String> gs = Grp.list();
        final ArrayList<String> items = new ArrayList<String>();
        items.add("不分组");
        for (int i = 0; i < gs.size(); i++) {
            items.add(gs.get(i));
        }
        items.add("新建分组…");
        String cur = Grp.of(pkg);
        int ci = 0;
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).equals(cur)) {
                ci = i;
            }
        }
        pickSheet("「" + label + "」放进哪个分组", items.toArray(new String[0]), ci, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (w == 0) {
                    Grp.set(pkg, "");
                    toast("已设为不分组");
                    renderContainer();
                } else if (w == items.size() - 1) {
                    askText("新建分组", "比如：游戏、工作、测试", "", new Tx() {
                        public void ok(String s) {
                            String g = s == null ? "" : s.trim();
                            if (g.length() == 0) {
                                return;
                            }
                            Grp.addGroup(g);
                            Grp.set(pkg, g);
                            toast("已放进「" + g + "」");
                            renderContainer();
                        }
                    });
                } else {
                    String g = items.get(w);
                    Grp.set(pkg, g);
                    toast("已放进「" + g + "」");
                    renderContainer();
                }
            }
        });
    }

    void groupManage() {
        openPage("分组管理");
        final LinearLayout b = pageBody;
        b.addView(text("分组只影响这里怎么分类显示，不动应用本身；32 位容器读的是同一份 groups.txt，两边看到的一样。", SUB, 10));
        ArrayList<String> gs = Grp.list();
        ArrayList<Integer> us = Bb.users();
        java.util.LinkedHashSet<String> als = new java.util.LinkedHashSet<String>();
        for (int i = 0; i < us.size(); i++) {
            ArrayList<String[]> li = apps(us.get(i).intValue());
            for (int j = 0; j < li.size(); j++) {
                String p = li.get(j)[0];
                if (!isBuiltin(p)) {
                    als.add(p);
                }
            }
        }
        ArrayList<String> all = new ArrayList<String>(als);
        HashMap<String, Integer> st = Grp.stat(all);
        Integer z0 = st.get("");
        int un = z0 == null ? 0 : z0.intValue();
        b.addView(actRow("未分组", un + " 个应用", "查看", new View.OnClickListener() {
            public void onClick(View v) {
                grpFilter = "-";
                closePage();
                switchTab(0);
            }
        }));
        for (int i = 0; i < gs.size(); i++) {
            final String g = gs.get(i);
            Integer c0 = st.get(g);
            int n = c0 == null ? 0 : c0.intValue();
            final int cnt = n;
            View row = actRow(g, cnt + " 个应用", "管理", new View.OnClickListener() {
                public void onClick(View v) {
                    groupMenu(g, cnt);
                }
            });
            b.addView(row);
        }
        b.addView(actRow("新建分组", "只建名字，回头在应用菜单里往里放", "新建", new View.OnClickListener() {
            public void onClick(View v) {
                askText("新建分组", "比如：游戏、工作、测试", "", new Tx() {
                    public void ok(String s) {
                        String g = s == null ? "" : s.trim();
                        if (g.length() == 0) {
                            return;
                        }
                        Grp.addGroup(g);
                        toast("已建「" + g + "」");
                        groupManage();
                    }
                });
            }
        }));
        b.addView(actRow("清理失效分组", "把已经不在容器里的应用从 groups.txt 清掉", "清理", new View.OnClickListener() {
            public void onClick(View v) {
                Grp.prune(all);
                toast("已清理");
                groupManage();
            }
        }));
    }

    void groupMenu(final String g, final int cnt) {
        final String[] items = new String[]{"只看这一组", "改名", "上移（排到前一个）", "下移（排到后一个）", "诊断这一组（逐个看生效没）", "整组启动（把组里应用一起拉起）", "整组停止（把组里应用进程停掉）", "删掉这一组（组里的应用变成未分组）", "清空这一组（应用都变未分组）", "取消"};
        new AlertDialog.Builder(this).setTitle(g + " · " + cnt + " 个").setItems(items, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                d.dismiss();
                if (w == 0) {
                    grpFilter = g;
                    closePage();
                    switchTab(0);
                } else if (w == 1) {
                    askText("给分组改名", "新名字", g, new Tx() {
                        public void ok(String s) {
                            String n = s == null ? "" : s.trim();
                            if (n.length() == 0 || n.equals(g)) {
                                return;
                            }
                            Grp.rename(g, n);
                            toast("已改成「" + n + "」");
                            groupManage();
                        }
                    });
                } else if (w == 2) {
                    Grp.move(g, -1);
                    groupManage();
                } else if (w == 3) {
                    Grp.move(g, 1);
                    groupManage();
                } else if (w == 4) {
                    ArrayList<String> pk = Grp.members(g);
                    if (pk.isEmpty()) {
                        toast("这一组是空的");
                        return;
                    }
                    batchDiag(pk, "诊断 · 分组「" + g + "」");
                    return;
                } else if (w == 5) {
                    groupLaunchAll(g);
                } else if (w == 6) {
                    groupStopAll(g);
                } else if (w == 7) {
                    Grp.drop(g);
                    if (g.equals(grpFilter)) {
                        grpFilter = "";
                    }
                    toast("已删掉这一组");
                    groupManage();
                } else if (w == 8) {
                    ArrayList<Integer> us = Bb.users();
                    int n = 0;
                    for (int i = 0; i < us.size(); i++) {
                        ArrayList<String[]> li = apps(us.get(i).intValue());
                        for (int j = 0; j < li.size(); j++) {
                            String p = li.get(j)[0];
                            if (g.equals(Grp.of(p))) {
                                Grp.set(p, "");
                                n++;
                            }
                        }
                    }
                    toast("已清空 " + n + " 个");
                    groupManage();
                }
            }
        }).show();
    }

    void groupLaunchAll(final String g) {
        final ArrayList<String> members = Grp.members(g);
        if (members == null || members.isEmpty()) {
            toast("这一组是空的");
            return;
        }
        Perf.bg(new Runnable() {
            public void run() {
                final java.util.LinkedHashMap<String, ArrayList<Integer>> loc = new java.util.LinkedHashMap<String, ArrayList<Integer>>();
                ArrayList<Integer> us = Bb.users();
                for (int i = 0; i < us.size(); i++) {
                    int u = us.get(i).intValue();
                    ArrayList<String[]> li = apps(u);
                    for (int j = 0; j < li.size(); j++) {
                        String p = li.get(j)[0];
                        ArrayList<Integer> ul = loc.get(p);
                        if (ul == null) {
                            ul = new ArrayList<Integer>();
                            loc.put(p, ul);
                        }
                        if (!ul.contains(Integer.valueOf(u))) {
                            ul.add(Integer.valueOf(u));
                        }
                    }
                }
                int ok = 0, miss = 0, builtin = 0;
                int total = members.size();
                for (int i = 0; i < members.size(); i++) {
                    String p = members.get(i);
                    if (p == null || p.length() == 0) {
                        continue;
                    }
                    if (isBuiltin(p)) {
                        builtin++;
                        continue;
                    }
                    ArrayList<Integer> ul = loc.get(p);
                    if (ul == null || ul.isEmpty()) {
                        miss++;
                        continue;
                    }
                    boolean one = false;
                    for (int k = 0; k < ul.size(); k++) {
                        if (Bb.launch(p, ul.get(k).intValue())) {
                            one = true;
                        }
                    }
                    if (one) {
                        ok++;
                    } else {
                        miss++;
                    }
                    try {
                        Thread.sleep(280);
                    } catch (Throwable t) {
                    }
                }
                final int fOk = ok, fMiss = miss, fBuiltin = builtin, fTotal = total;
                h.post(new Runnable() {
                    public void run() {
                        String msg = "启动 " + fOk + " / " + fTotal;
                        if (fMiss > 0) {
                            msg += "，未在装 " + fMiss;
                        }
                        if (fBuiltin > 0) {
                            msg += "，内置 " + fBuiltin;
                        }
                        toast(msg);
                    }
                });
            }
        }, "tyxy-grp-launch");
    }

    void groupStopAll(final String g) {
        final ArrayList<String> members = Grp.members(g);
        if (members == null || members.isEmpty()) {
            toast("这一组是空的");
            return;
        }
        Perf.bg(new Runnable() {
            public void run() {
                final java.util.LinkedHashMap<String, ArrayList<Integer>> loc = new java.util.LinkedHashMap<String, ArrayList<Integer>>();
                ArrayList<Integer> us = Bb.users();
                for (int i = 0; i < us.size(); i++) {
                    int u = us.get(i).intValue();
                    ArrayList<String[]> li = apps(u);
                    for (int j = 0; j < li.size(); j++) {
                        String p = li.get(j)[0];
                        ArrayList<Integer> ul = loc.get(p);
                        if (ul == null) {
                            ul = new ArrayList<Integer>();
                            loc.put(p, ul);
                        }
                        if (!ul.contains(Integer.valueOf(u))) {
                            ul.add(Integer.valueOf(u));
                        }
                    }
                }
                int ok = 0, miss = 0;
                int total = members.size();
                for (int i = 0; i < members.size(); i++) {
                    String p = members.get(i);
                    if (p == null || p.length() == 0 || isBuiltin(p)) {
                        continue;
                    }
                    ArrayList<Integer> ul = loc.get(p);
                    if (ul == null || ul.isEmpty()) {
                        miss++;
                        continue;
                    }
                    boolean one = false;
                    for (int k = 0; k < ul.size(); k++) {
                        if (Bb.stop(p, ul.get(k).intValue())) {
                            one = true;
                        }
                    }
                    if (one) {
                        ok++;
                    } else {
                        miss++;
                    }
                    try {
                        Thread.sleep(180);
                    } catch (Throwable t) {
                    }
                }
                final int fOk = ok, fMiss = miss, fTotal = total;
                h.post(new Runnable() {
                    public void run() {
                        toast("停止 " + fOk + " / " + fTotal + (fMiss > 0 ? "，未在装 " + fMiss : ""));
                    }
                });
            }
        }, "tyxy-grp-stop");
    }

    void pushHist(String k) {
        if (k == null) {
            return;
        }
        String key = k.trim();
        if (key.length() == 0) {
            return;
        }
        String cur = sp.getString("shist", "");
        ArrayList<String> ls = new ArrayList<String>();
        String[] ps = cur.split("\\]\\[");
        for (int i = 0; i < ps.length; i++) {
            String v = ps[i].replace("[", "").replace("]", "").trim();
            if (v.length() > 0 && !v.equals(key) && ls.size() < 7) {
                ls.add(v);
            }
        }
        ls.add(0, key);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ls.size() && i < 8; i++) {
            sb.append('[').append(ls.get(i)).append(']');
        }
        sp.edit().putString("shist", sb.toString()).commit();
    }

    ArrayList<String> histList() {
        ArrayList<String> out = new ArrayList<String>();
        try {
            String cur = sp.getString("shist", "");
            String[] ps = cur.split("\\]\\[");
            for (int i = 0; i < ps.length && out.size() < 6; i++) {
                String v = ps[i].replace("[", "").replace("]", "").trim();
                if (v.length() > 0 && !out.contains(v)) {
                    out.add(v);
                }
            }
        } catch (Throwable t) {
        }
        return out;
    }

    void histStrip(final LinearLayout body, final boolean container) {
        final ArrayList<String> hs = histList();
        if (hs.size() == 0) {
            return;
        }
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(-1, -2);
        wlp.setMargins(0, dp(6), 0, 0);
        wrap.setLayoutParams(wlp);
        LinearLayout hd = new LinearLayout(this);
        hd.setGravity(Gravity.CENTER_VERTICAL);
        hd.addView(text("最近搜过", SUB, 10), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView clr = text("清空", SUB, 10);
        clr.setPadding(dp(6), 0, dp(2), 0);
        clr.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                sp.edit().putString("shist", "").commit();
                if (container) {
                    renderContainer();
                } else {
                    renderLocal();
                }
            }
        });
        hd.addView(clr);
        wrap.addView(hd);
        HorizontalScrollView hs2 = new HorizontalScrollView(this);
        hs2.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(3), 0, 0);
        hs2.addView(row);
        for (int i = 0; i < hs.size(); i++) {
            final String k = hs.get(i);
            Button b = chip(k, false);
            b.setTextSize(11);
            b.setPadding(dp(12), 0, dp(12), 0);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-2, dp(30));
            blp.setMargins(0, 0, dp(6), 0);
            b.setLayoutParams(blp);
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    keyword = k;
                    keepFocus = true;
                    if (container) {
                        renderContainer();
                    } else {
                        renderLocal();
                    }
                }
            });
            b.setOnLongClickListener(new View.OnLongClickListener() {
                public boolean onLongClick(View v) {
                    String cur = sp.getString("shist", "");
                    String nx = cur.replace("[" + k + "]", "");
                    sp.edit().putString("shist", nx).commit();
                    toast("已从历史里去掉「" + k + "」");
                    if (container) {
                        renderContainer();
                    } else {
                        renderLocal();
                    }
                    return true;
                }
            });
            row.addView(b);
        }
        wrap.addView(hs2);
        body.addView(wrap);
    }

    long lastRenderAt = 0;
    boolean renderQueued = false;

    void renderContainer() {
        long rnw = System.currentTimeMillis();
        if (rnw - lastRenderAt < 150) {
            if (!renderQueued) {
                renderQueued = true;
                h.postDelayed(new Runnable() {
                    public void run() {
                        renderQueued = false;
                        renderContainer();
                    }
                }, 170);
            }
            return;
        }
        lastRenderAt = rnw;
        try {
            autoScopeScan();
        } catch (Throwable t) {
        }
        LinearLayout body = bodies[0];
        secBody = body;
        body.removeAllViews();
        if (batchMode) {
            renderBatch(body);
            return;
        }
        body.addView(searchRow(true));
        final boolean searching = keyword.length() > 0;
        if (searching) {
            TextView hint = text("搜索「" + keyword + "」· 命中 " + countHits() + " 个，下面只留结果", acl, 11);
            hint.setPadding(0, dp(6), 0, dp(2));
            body.addView(hint);
        } else {
            histStrip(body, true);
        }
        if (!searching) {
            guideCard(body);
            builtinCard(body);
            body.addView(actRow("内置模块", "辅助 v" + modVer("fz.apk") + " · 特效 v" + modVer("fx.apk") + " · 翻译 v" + modVer("tr.apk"), "进入",
                    new View.OnClickListener() {
                        public void onClick(View v) {
                            openModPage();
                        }
                    }));
            int miss = scopeMissCount();
            if (miss > 0) {
                body.addView(actRow("作用域提示", "有 " + miss + " 个容器应用没勾进辅助作用域，那些不会注入", "去勾",
                        new View.OnClickListener() {
                            public void onClick(View v) {
                                moduleScopePick("com.tyxy.ga");
                            }
                        }));
            }
            statsStrip(body);
            groupStrip(body);
        }

        ArrayList<String[]> rec = recentList();
        if (!searching && rec.size() > 0) {
            section("最近打开");
            for (int i = 0; i < rec.size(); i++) {
                final String pkg = rec.get(i)[0];
                final String lb = rec.get(i)[1];
                final int uid = Integer.parseInt(rec.get(i)[2]);
                if (!grpOk(pkg)) {
                    continue;
                }
                View c = appCard(lb, pkg, uid, iconOf(pkg), i, isXpPkg(pkg));
                body.addView(c);
                iconAsync(pkg, findIcon(c));
            }
        }

        String fav = sp.getString("fav", "");
        ArrayList<Integer> us = Bb.users();
        int total = 0;
        ArrayList<String[]> favItems = new ArrayList<String[]>();
        for (int i = 0; i < us.size(); i++) {
            ArrayList<String[]> li = apps(us.get(i).intValue());
            for (int j = 0; j < li.size(); j++) {
                String p = li.get(j)[0];
                if (isBuiltin(p)) {
                    continue;
                }
                if (fav.indexOf("[" + p + "]") >= 0) {
                    String lb = li.get(j)[1];
                    favItems.add(new String[]{p, lb == null || lb.length() == 0 ? labelOfPkg(p) : lb,
                            String.valueOf(us.get(i).intValue())});
                }
            }
        }
        if (!searching && favItems.size() > 0) {
            section("置顶");
            for (int i = 0; i < favItems.size(); i++) {
                final String pkg = favItems.get(i)[0];
                final String lb = favItems.get(i)[1];
                final int uid = Integer.parseInt(favItems.get(i)[2]);
                if (!grpOk(pkg)) {
                    continue;
                }
                View c = appCard(lb, pkg, uid, iconOf(pkg), i, isXpPkg(pkg));
                body.addView(c);
                iconAsync(pkg, findIcon(c));
            }
        }

        b32Section(body, searching);

        for (int u = 0; u < us.size(); u++) {
            final int uid = us.get(u).intValue();
            ArrayList<String[]> apps = apps(uid);
            ArrayList<String[]> show = new ArrayList<String[]>();
            java.util.LinkedHashSet<String> shown = new java.util.LinkedHashSet<String>();
            for (int i = 0; i < apps.size(); i++) {
                String pkg = apps.get(i)[0];
                if (isBuiltin(pkg) || !shown.add(pkg)) {
                    continue;
                }
                String lb = apps.get(i)[1];
                if (lb == null || lb.length() == 0) {
                    lb = labelOfPkg(pkg);
                }
                if (match(lb, pkg) && grpOk(pkg)) {
                    show.add(new String[]{pkg, lb});
                }
            }
            if (sortMode == 0) {
                Collections.sort(show, new Comparator<String[]>() {
                    public int compare(String[] a, String[] b) {
                        return a[1].compareToIgnoreCase(b[1]);
                    }
                });
            }
            LinearLayout hd = new LinearLayout(this);
            hd.setOrientation(LinearLayout.HORIZONTAL);
            hd.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
            hp.setMargins(0, dp(14), 0, dp(2));
            hd.setLayoutParams(hp);
            final int dotC = sp.getInt("c" + uid, 0xFF87A99C);
            TextView dot = text("●", dotC, 13);
            dot.setPadding(0, 0, dp(7), 0);
            dot.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    spaceColor(uid);
                }
            });
            hd.addView(dot);
            TextView title = text(spaceName(uid) + "　" + show.size() + " 个", TXT, 13);
            title.setOnLongClickListener(new View.OnLongClickListener() {
                public boolean onLongClick(View v) {
                    spaceMenu(uid);
                    return true;
                }
            });
            hd.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
            Button mg = chip("管理", false);
            mg.setTextSize(11);
            mg.setLayoutParams(new LinearLayout.LayoutParams(dp(58), dp(30)));
            mg.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    spaceMenu(uid);
                }
            });
            hd.addView(mg);
            body.addView(hd);

            boolean ex = expanded.contains(Integer.valueOf(uid));
            int cap = 24;
            int lim = ex ? show.size() : Math.min(show.size(), cap);
            for (int i = 0; i < lim; i++) {
                final String pkg = show.get(i)[0];
                final String lb = show.get(i)[1];
                View c = appCard(lb, pkg, uid, iconOf(pkg), i, isXpPkg(pkg));
                body.addView(c);
                iconAsync(pkg, findIcon(c));
                total++;
            }
            if (show.size() > cap) {
                Button more = chip(ex ? "收起，只看前 " + cap + " 个" : "显示全部 " + show.size() + " 个", false);
                more.setTextSize(11);
                LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(-1, dp(38));
                mlp.setMargins(0, dp(6), 0, dp(2));
                more.setLayoutParams(mlp);
                more.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        if (expanded.contains(Integer.valueOf(uid))) {
                            expanded.remove(Integer.valueOf(uid));
                        } else {
                            expanded.add(Integer.valueOf(uid));
                        }
                        renderContainer();
                    }
                });
                body.addView(more);
            }
            if (show.size() == 0) {
                body.addView(text(keyword.length() > 0 ? "这个空间里没有匹配的应用" : "空的，去「本机」装一个", SUB, 11));
            }
        }
        if (total == 0 && keyword.length() > 0) {
            final int[] other = new int[]{0};
            for (int i = 0; i < us.size(); i++) {
                ArrayList<String[]> li = apps(us.get(i).intValue());
                for (int j = 0; j < li.size(); j++) {
                    String pk = li.get(j)[0];
                    String lb = li.get(j)[1];
                    if (lb == null || lb.length() == 0) {
                        lb = pk;
                    }
                    if (match(lb, pk)) {
                        other[0]++;
                    }
                }
            }
            if (other[0] > 0) {
                body.addView(text("当前空间没有，「置顶」和「最近打开」以外的其他空间里有 " + other[0] + " 个匹配。", 0xFFFFB86B, 12));
            }
        }
        if (total == 0) {
            if (grpFilter.length() > 0) {
                body.addView(text("这一组里没有应用。点上面分组条的「全部」回来看所有应用，或者在应用菜单里把它们放进这一组。", SUB, 12));
            } else {
                body.addView(text(keyword.length() > 0 ? "换个关键词，或者清掉搜索看全部。" : "还没有应用。去「本机」点一下装进来，或点右下角 ＋ 文件导入。", SUB, 12));
            }
        }
        body.addView(text("每个应用右侧「启动 / 菜单」：菜单里有打开、停止、多开、置顶、快捷方式、清数据、导出、迁移、作用域、卸载、全部卸载。长按空间标题也能进空间菜单。", SUB, 10));
    }

    public void onBackPressed() {
        try {
            if (batchMode) {
                batchExit();
                return;
            }
            if (tab == 2 && settingsPage != 0) {
                goSet(0);
                return;
            }
            if (tab != 0) {
                switchTab(0);
                return;
            }
            if (keyword != null && keyword.length() > 0) {
                keyword = "";
                renderContainer();
                return;
            }
        } catch (Throwable t) {
        }
        super.onBackPressed();
    }

    void renameSpace(final int uid) {
        final EditText ed = new EditText(this);
        ed.setText(spaceName(uid));
        ed.setTextColor(TXT);
        ed.setSingleLine(true);
        new AlertDialog.Builder(this).setTitle("给空间改名")
                .setView(ed)
                .setPositiveButton("保存", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        sp.edit().putString("sn" + uid, ed.getText().toString().trim()).commit();
                        if (tab == 0) {
                            renderContainer();
                        }
                    }
                })
                .setNegativeButton("取消", null).show();
    }

    String labelOfPkg(String pkg) {
        try {
            PackageManager pm = Bb.guestPm();
            if (pm != null) {
                CharSequence cs = pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0));
                if (cs != null && cs.length() > 0) {
                    return String.valueOf(cs);
                }
            }
        } catch (Throwable t) {
        }
        try {
            File f = privApk(pkg);
            if (f.exists()) {
                PackageInfo pi = getPackageManager().getPackageArchiveInfo(f.getAbsolutePath(), 0);
                if (pi != null && pi.applicationInfo != null) {
                    pi.applicationInfo.sourceDir = f.getAbsolutePath();
                    pi.applicationInfo.publicSourceDir = f.getAbsolutePath();
                    CharSequence cs = pi.applicationInfo.loadLabel(getPackageManager());
                    if (cs != null && cs.length() > 0) {
                        return String.valueOf(cs);
                    }
                }
            }
        } catch (Throwable t) {
        }
        return pkg;
    }

    ArrayList<String[]> localData;
    LinearLayout localBody;
    int localBuilt = 0;
    boolean localBusy = false;
    ArrayList<Object[]> localIcons = new ArrayList<Object[]>();

    ArrayList<String[]> filtList(ArrayList<String[]> src) {
        if (src == null) {
            return new ArrayList<String[]>();
        }
        if (keyword.length() == 0) {
            return src;
        }
        ArrayList<String[]> out = new ArrayList<String[]>();
        for (int i = 0; i < src.size(); i++) {
            String[] d = src.get(i);
            if (match(d[1], d[0])) {
                out.add(d);
            }
        }
        return out;
    }

    LinearLayout gridBtn(String label, String note, final Runnable run) {
        LinearLayout b = new LinearLayout(this);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setBackground(ripple(CARD, 14));
        b.setPadding(dp(11), dp(10), dp(11), dp(10));
        b.addView(text(label, TXT, 13));
        TextView nt = text(note, SUB, 9);
        nt.setSingleLine(true);
        b.addView(nt);
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                run.run();
            }
        });
        return b;
    }

    void importCard(LinearLayout body) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(round(CARD, 16));
        card.setPadding(dp(12), dp(12), dp(12), dp(12));
        card.addView(text("导入与安装", TXT, 14));
        card.addView(text("文件、批量、本机应用、空间，全部在这一页", SUB, 10));
        String[][] bts = new String[][]{
                {"文件导入 APK", "选一个 apk 装进来"},
                {"批量导入", "一次选多个"},
                {"新建分身空间", "多开一个新空间"},
                {"从本机应用装", "往下滑选应用"},
                {"刷新列表", "重读容器应用"},
                {"清导入缓存", "清图标与临时包"}};
        for (int r = 0; r < 3; r++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int c = 0; c < 2; c++) {
                final int idx = r * 2 + c;
                LinearLayout b = new LinearLayout(this);
                b.setOrientation(LinearLayout.VERTICAL);
                b.setBackground(ripple(0xFF123024, 12));
                b.setPadding(dp(10), dp(9), dp(10), dp(9));
                b.addView(text(bts[idx][0], TXT, 12));
                TextView nt = text(bts[idx][1], SUB, 9);
                nt.setSingleLine(true);
                b.addView(nt);
                b.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        if (idx == 0) {
                            pick(false);
                        } else if (idx == 1) {
                            pick(true);
                        } else if (idx == 2) {
                            newSpace();
                        } else if (idx == 3) {
                            keyword = "";
                            renderLocal();
                        } else if (idx == 4) {
                            dropApps();
                            toast("列表已刷新");
                            renderLocal();
                        } else {
                            cleanCache();
                        }
                    }
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
                lp.setMargins(c == 0 ? 0 : dp(8), dp(8), 0, 0);
                row.addView(b, lp);
            }
            card.addView(row);
        }
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
        cp.setMargins(0, 0, 0, dp(10));
        body.addView(card, cp);
    }

    void renderLocal() {
        LinearLayout body = bodies[1];
        secBody = body;
        body.removeAllViews();
        importCard(body);
        body.addView(searchRow(false));
        body.addView(text("下方是本机已装应用 · 点「装入」选空间；点「菜单」可只装主空间或复制包名。", SUB, 10));
        if (localCache == null) {
            localCache = new ArrayList<String[]>();
            startLocalScan();
        }
        if (localScanning) {
            localTip = text("正在读取本机应用… 已出 " + localCache.size() + " 个", 0xFF9ECDC0, 11);
            localTip.setPadding(0, dp(4), 0, dp(2));
            body.addView(localTip);
        }
        if (localCache.isEmpty()) {
            if (!localScanning) {
                body.addView(text("没读到本机应用，系统可能限制了应用列表。", SUB, 12));
            }
            Button fi = chip("改用文件导入", true);
            fi.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    pick(false);
                }
            });
            body.addView(fi);
            localBody = null;
            return;
        }
        final ArrayList<String[]> list = filtList(localCache);
        if (list.isEmpty()) {
            body.addView(text("本机没有匹配「" + keyword + "」的应用", SUB, 12));
            Button cl = chip("清空搜索", true);
            cl.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    keyword = "";
                    renderLocal();
                }
            });
            body.addView(cl);
            return;
        }
        loadBoxed();
        localBody = new LinearLayout(this);
        localBody.setOrientation(LinearLayout.VERTICAL);
        body.addView(localBody);
        localBuilt = 0;
        localBusy = false;
        localIcons.clear();
        localGen++;
        localData = list;
        buildLocalMore(keyword.length() > 0 ? 24 : 16);
        TextView foot = text(keyword.length() > 0 ? "命中 " + list.size() + " 个 · 图标优先给搜索结果"
                : "本机 " + list.size() + " 个可装应用 · 滑到底会自动继续加载", SUB, 10);
        foot.setGravity(Gravity.CENTER);
        body.addView(foot);
        if (Build.VERSION.SDK_INT >= 23) {
            try {
                pages[1].setOnScrollChangeListener(new View.OnScrollChangeListener() {
                    public void onScrollChange(View v, int sx, int sy, int ox, int oy) {
                        if (localBody == null) {
                            return;
                        }
                        int room = localBody.getHeight() - (pages[1].getHeight() + sy);
                        if (room < dp(700) && !localBusy && localData != null && localBuilt < localData.size()) {
                            buildLocalMore(18);
                        }
                        pumpIcons();
                    }
                });
            } catch (Throwable t) {
            }
        }
        h.postDelayed(new Runnable() {
            public void run() {
                pumpIcons();
            }
        }, 60);
    }

    ArrayList<String[]> scanLocal() {
        PackageManager pm = getPackageManager();
        ArrayList<String[]> list = new ArrayList<String[]>();
        try {
            java.util.List<ApplicationInfo> all = pm.getInstalledApplications(0);
            for (int i = 0; i < all.size(); i++) {
                ApplicationInfo ai = all.get(i);
                if (ai == null || ai.packageName == null) {
                    continue;
                }
                if (ai.packageName.equals(getPackageName())) {
                    continue;
                }
                if (ai.packageName.startsWith("top.niunaijun.blackboxa")) {
                    continue;
                }
                if (pm.getLaunchIntentForPackage(ai.packageName) == null) {
                    continue;
                }
                String lb;
                try {
                    lb = String.valueOf(pm.getApplicationLabel(ai));
                } catch (Throwable t) {
                    lb = ai.packageName;
                }
                boolean split = ai.splitSourceDirs != null && ai.splitSourceDirs.length > 0;
                boolean sys = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
                list.add(new String[]{ai.packageName, lb, ai.sourceDir, (sys ? "1" : "0") + (split ? "1" : "0")});
            }
        } catch (Throwable t) {
            log("local scan fail " + t);
        }
        Collections.sort(list, new Comparator<String[]>() {
            public int compare(String[] a, String[] b) {
                return a[1].compareToIgnoreCase(b[1]);
            }
        });
        return list;
    }

    boolean localScanning = false;
    TextView localTip;

    void startLocalScan() {
        if (localScanning) {
            return;
        }
        if (localCache == null) {
            localCache = new ArrayList<String[]>();
        }
        localScanning = true;
        Perf.bg(new Runnable() {
            public void run() {
                PackageManager pm = getPackageManager();
                java.util.List<ApplicationInfo> all = null;
                try {
                    all = pm.getInstalledApplications(0);
                } catch (Throwable t) {
                    log("scan local fail " + t);
                }
                if (all == null) {
                    h.post(new Runnable() {
                        public void run() {
                            localScanning = false;
                            if (tab == 1) {
                                renderLocal();
                            }
                        }
                    });
                    return;
                }
                ArrayList<String[]> batch = new ArrayList<String[]>();
                for (int i = 0; i < all.size(); i++) {
                    ApplicationInfo ai = all.get(i);
                    if (ai == null || ai.packageName == null) {
                        continue;
                    }
                    if (ai.packageName.equals(getPackageName()) || ai.packageName.startsWith("top.niunaijun.blackboxa")) {
                        continue;
                    }
                    try {
                        if (pm.getLaunchIntentForPackage(ai.packageName) == null) {
                            continue;
                        }
                    } catch (Throwable t2) {
                        continue;
                    }
                    String lb;
                    try {
                        lb = String.valueOf(pm.getApplicationLabel(ai));
                    } catch (Throwable t3) {
                        lb = ai.packageName;
                    }
                    if (lb == null || lb.length() == 0) {
                        lb = ai.packageName;
                    }
                    boolean split = ai.splitSourceDirs != null && ai.splitSourceDirs.length > 0;
                    boolean sys = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
                    batch.add(new String[]{ai.packageName, lb, ai.sourceDir, (sys ? "1" : "0") + (split ? "1" : "0")});
                    if (batch.size() >= 24) {
                        final ArrayList<String[]> b = batch;
                        batch = new ArrayList<String[]>();
                        h.post(new Runnable() {
                            public void run() {
                                if (localCache == null) {
                                    localCache = new ArrayList<String[]>();
                                }
                                localCache.addAll(b);
                                appendScanBatch(b);
                            }
                        });
                    }
                }
                final ArrayList<String[]> last = batch;
                h.post(new Runnable() {
                    public void run() {
                        if (localCache == null) {
                            localCache = new ArrayList<String[]>();
                        }
                        localCache.addAll(last);
                        localScanning = false;
                        if (tab == 1) {
                            renderLocal();
                        }
                    }
                });
            }
        });
    }

    void appendScanBatch(ArrayList<String[]> b) {
        if (localTip != null) {
            localTip.setText("正在读取本机应用… 已出 " + localCache.size() + " 个");
        }
        if (tab != 1 || localBody == null) {
            return;
        }
        for (int i = 0; i < b.size(); i++) {
            String[] d = b.get(i);
            if (!match(d[1], d[0])) {
                continue;
            }
            View c = localCard(d[0], d[1], d[2], d[3].startsWith("1"), d[3].endsWith("1"), localBuilt + i);
            localBody.addView(c);
            ImageView iv = findIcon(c);
            if (iv != null) {
                iv.setTag(d[0]);
                localIcons.add(new Object[]{d[0], iv, Boolean.FALSE});
            }
        }
        localBuilt += b.size();
        pumpIcons();
    }

    void buildLocalMore(final int count) {
        if (localBusy || localCache == null || localBody == null) {
            return;
        }
        if (localData == null) {
            localData = localCache;
        }
        localBusy = true;
        final int gen = localGen;
        final Runnable[] step = new Runnable[1];
        step[0] = new Runnable() {
            public void run() {
                try {
                    if (isFinishing() || gen != localGen || localBody == null) {
                        localBusy = false;
                        return;
                    }
                    int target = Math.min(localBuilt + 4, Math.min(localBuilt + count, localData.size()));
                    for (; localBuilt < target; localBuilt++) {
                        String[] d = localData.get(localBuilt);
                        View c = localCard(d[0], d[1], d[2], d[3].startsWith("1"), d[3].endsWith("1"), localBuilt);
                        localBody.addView(c);
                        ImageView iv = findIcon(c);
                        if (iv != null) {
                            iv.setTag(d[0]);
                            localIcons.add(new Object[]{d[0], iv, Boolean.FALSE});
                        }
                    }
                    if (localBuilt < Math.min(localBuilt + count, localData.size())) {
                        h.postDelayed(step[0], 8);
                    } else {
                        localBusy = false;
                        pumpIcons();
                    }
                } catch (Throwable t) {
                    localBusy = false;
                    log("local step fail " + t);
                }
            }
        };
        h.post(step[0]);
    }

    void pumpIcons() {
        if (localIcons == null || localIcons.isEmpty()) {
            return;
        }
        int done = 0;
        int cap = keyword.length() > 0 ? 20 : 8;
        for (int i = 0; i < localIcons.size() && done < cap; i++) {
            Object[] o = localIcons.get(i);
            if (((Boolean) o[2]).booleanValue()) {
                continue;
            }
            ImageView iv = (ImageView) o[1];
            if (iv == null) {
                o[2] = Boolean.TRUE;
                continue;
            }
            boolean vis = false;
            try {
                android.graphics.Rect r = new android.graphics.Rect();
                vis = iv.getGlobalVisibleRect(r);
            } catch (Throwable t) {
            }
            if (!vis) {
                continue;
            }
            o[2] = Boolean.TRUE;
            iconAsync((String) o[0], iv);
            done++;
        }
    }

    View localCard(final String pkg, final String label, final String src, boolean sys, final boolean split, int index) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(11), dp(10), dp(9), dp(10));
        row.setBackground(ripple(CARD, 16));

        ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setBackground(place());
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(42), dp(42));
        ilp.setMargins(0, 0, dp(10), 0);
        row.addView(iv, ilp);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView nm = text(label, TXT, 14);
        nm.setSingleLine(true);
        nm.setEllipsize(android.text.TextUtils.TruncateAt.END);
        col.addView(nm);
        String flag = (sys ? "系统 · " : "") + (split ? "分卷包 · " : "") + (boxed.contains(pkg) ? "已在容器" : pkg);
        TextView sub = text(flag, boxed.contains(pkg) ? acl : SUB, 10);
        sub.setSingleLine(true);
        sub.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        col.addView(sub);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, -2, 1f);
        clp.setMargins(0, 0, dp(8), 0);
        row.addView(col, clp);

        Button go = pill(boxed.contains(pkg) ? "已装" : "装入", !boxed.contains(pkg), 54);
        go.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (split) {
                    err("这个是分卷安装包", label + " 是拆成多个 apk 装进来的，只有一个 base.apk 没法在容器里跑。\n用「文件导入」挑它的完整安装包，或者找这个应用的整包版本。");
                    return;
                }
                localAction(pkg, label, src, split);
            }
        });
        row.addView(go);
        Button mu = pill("菜单", false, 54);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(dp(54), dp(32));
        mlp.setMargins(dp(6), 0, 0, 0);
        mu.setLayoutParams(mlp);
        mu.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String[] items = new String[]{"装进主空间", "选个空间装入", "复制包名", "看它装在哪个空间"};
                popupAt(v, items, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        if (split && w < 2) {
                            toast("分卷包装不进容器");
                            return;
                        }
                        if (w == 0) {
                            importLocal(new File(src), pkg, label, 0);
                        } else if (w == 1) {
                            chooseSpace(new File(src), pkg, label);
                        } else if (w == 2) {
                            copyPkg(pkg);
                        } else {
                            StringBuilder sb = new StringBuilder();
                            ArrayList<Integer> us = Bb.users();
                            for (int i = 0; i < us.size(); i++) {
                                int u = us.get(i).intValue();
                                if (Bb.installed(pkg, u)) {
                                    sb.append(spaceName(u)).append("　");
                                }
                            }
                            err(label, sb.length() == 0 ? "还没装进容器" : "已装在：" + sb);
                        }
                    }
                });
            }
        });
        row.addView(mu);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 0, 0, dp(8));
        row.setLayoutParams(lp);
        return row;
    }

    void loadBoxed() {
        boxed.clear();
        ArrayList<Integer> us = Bb.users();
        for (int i = 0; i < us.size(); i++) {
            ArrayList<String[]> li = apps(us.get(i).intValue());
            for (int j = 0; j < li.size(); j++) {
                boxed.add(li.get(j)[0]);
            }
        }
    }

    class Tg extends View {
        boolean on;
        float p;

        Tg(boolean init) {
            super(Box.this);
            on = init;
            p = init ? 1f : 0f;
            setLayoutParams(new LinearLayout.LayoutParams(dp(46), dp(26)));
        }

        void flip() {
            on = !on;
            float from = p;
            float to = on ? 1f : 0f;
            try {
                android.animation.ValueAnimator va = android.animation.ValueAnimator.ofFloat(from, to);
                va.setDuration(150);
                va.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
                    public void onAnimationUpdate(android.animation.ValueAnimator a) {
                        p = ((Float) a.getAnimatedValue()).floatValue();
                        invalidate();
                    }
                });
                va.start();
            } catch (Throwable t) {
                p = to;
                invalidate();
            }
        }

        protected void onDraw(Canvas c) {
            int w = getWidth();
            int hh = getHeight();
            float r = hh / 2f;
            Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
            pt.setColor(0xFF2A3A34);
            c.drawRoundRect(new android.graphics.RectF(0, 0, w, hh), r, r, pt);
            if (p > 0.02f) {
                pt.setColor(((int) (0x33 * p) << 24) | (ac & 0x00FFFFFF));
                c.drawRoundRect(new android.graphics.RectF(0, 0, w, hh), r, r, pt);
            }
            pt.setColor(mix(0xFF2A3A34, ac, p));
            c.drawRoundRect(new android.graphics.RectF(0, 0, w, hh), r, r, pt);
            pt.setColor(0xFFFFFFFF);
            float kx = r + (w - 2 * r) * p;
            c.drawCircle(kx, r, r - dp(3), pt);
        }
    }

    View rowBox(String title, String desc, View right, View.OnClickListener click) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(13), dp(11), dp(12), dp(11));
        row.setBackground(ripple(CARD, 16));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView t = text(title, TXT, 13);
        col.addView(t);
        if (desc != null && desc.length() > 0) {
            TextView d = text(desc, SUB, 10);
            d.setLineSpacing(0, 1.15f);
            col.addView(d);
        }
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, -2, 1f);
        clp.setMargins(0, 0, dp(10), 0);
        row.addView(col, clp);
        if (right != null) {
            row.addView(right);
        }
        if (click != null) {
            row.setOnClickListener(click);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 0, 0, dp(7));
        row.setLayoutParams(lp);
        return row;
    }

    View togRow(String title, String desc, boolean on, final View.OnClickListener cb) {
        final Tg t = new Tg(on);
        View.OnClickListener tap = new View.OnClickListener() {
            public void onClick(View v) {
                t.flip();
                if (cb != null) {
                    cb.onClick(v);
                }
            }
        };
        t.setOnClickListener(tap);
        return rowBox(title, desc, t, tap);
    }

    View actRow(String title, String desc, String value, View.OnClickListener cb) {
        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.HORIZONTAL);
        right.setGravity(Gravity.CENTER_VERTICAL);
        if (value != null && value.length() > 0) {
            TextView v = text(value, acl, 11);
            right.addView(v);
        }
        TextView ar = text("›", SUB, 16);
        ar.setPadding(dp(5), 0, 0, 0);
        right.addView(ar);
        return rowBox(title, desc, right, cb);
    }

    View choiceRow(String title, String desc, String value, View.OnClickListener cb) {
        return actRow(title, desc, value, cb);
    }

    void pickSheet(String title, final String[] items, int cur, final DialogInterface.OnClickListener cb) {
        try {
            final Dialog d = new Dialog(this);
            d.requestWindowFeature(Window.FEATURE_NO_TITLE);
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setBackground(grad(CARD2, BG, 22));
            col.setPadding(dp(14), dp(14), dp(14), dp(18));
            LinearLayout hd = new LinearLayout(this);
            hd.setGravity(Gravity.CENTER_VERTICAL);
            hd.addView(text(title, TXT, 15), new LinearLayout.LayoutParams(0, -2, 1f));
            TextView x = text("关闭", SUB, 12);
            x.setPadding(dp(10), dp(4), dp(6), dp(4));
            x.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    d.dismiss();
                }
            });
            hd.addView(x);
            col.addView(hd);
            for (int i = 0; i < items.length; i++) {
                final int idx = i;
                LinearLayout item = new LinearLayout(this);
                item.setGravity(Gravity.CENTER_VERTICAL);
                item.setPadding(dp(14), dp(13), dp(14), dp(13));
                item.setBackground(ripple(i == cur ? mix(ac, CARD, 0.16f) : CARD, 14));
                item.addView(text((i == cur ? "✓  " : "") + items[i], i == cur ? ac : TXT, 14),
                        new LinearLayout.LayoutParams(0, -2, 1f));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                lp.setMargins(0, dp(5), 0, 0);
                item.setLayoutParams(lp);
                item.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        d.dismiss();
                        if (cb != null) {
                            cb.onClick(null, idx);
                        }
                    }
                });
                col.addView(item);
            }
            d.setContentView(col);
            Window w = d.getWindow();
            if (w != null) {
                w.setBackgroundDrawableResource(android.R.color.transparent);
                w.setGravity(Gravity.BOTTOM);
                w.setLayout(-1, -2);
            }
            d.show();
        } catch (Throwable t) {
            log("pickSheet fail " + t);
        }
    }

    void applyTheme(int idx) {
        int[] vv = new int[]{0xFF35D6A4, 0xFF4EA8FF, 0xFF9B7BFF, 0xFFFFA23A, 0xFFFF6E9C};
        int[] vv2 = new int[]{0xFF1BA37C, 0xFF2B6FD6, 0xFF6A4BD6, 0xFFD97A18, 0xFFD64A78};
        if (idx < 0 || idx >= vv.length) {
            idx = 0;
        }
        ac = vv[idx];
        ac2 = vv2[idx];
        acl = mix(ac, 0xFFFFFFFF, 0.45f);
        themeColors();
        sp.edit().putInt("ac", ac).putInt("ac2", ac2).putInt("acl", acl).commit();
        Share.put("ac", String.valueOf(ac));
        Share.put("ac2", String.valueOf(ac2));
        headBox.setBackground(grad(mix(ac, 0xFF123027, 0.18f), CARD, 20));
        fab.setBackground(grad(ac, ac2, 22));
        switchTab(2);
        try {
            renderSettings();
            renderContainer();
        } catch (Throwable t) {
        }
        if (sp.getBoolean("ball", false)) {
            try {
                stopService(new Intent(Box.this, Ball.class));
            } catch (Throwable t) {
            }
            h.postDelayed(new Runnable() {
                public void run() {
                    ballSync();
                }
            }, 300);
        }
    }

    void sub(String s) {
        TextView t = text(s, 0xFF8FBFB0, 11);
        t.setPadding(dp(2), dp(9), 0, dp(3));
        secTarget().addView(t);
    }

    static String lock32;

    String lock32Text() {
        try {
            if (!kernel32()) {
                return "32 位容器未安装，设了也只在本机生效";
            }
            String s = Bb32.lockState(this);
            if (s.length() != 2) {
                return "32 位容器没响应，密码只在主应用生效";
            }
            if (s.charAt(0) == '1') {
                return s.charAt(1) == '1' ? "32 位已同步 · 启动与销毁密码都在" : "32 位已同步启动密码";
            }
            return "32 位还没设密码，改一次密码会自动同步过去";
        } catch (Throwable t) {
            return "32 位状态读不到";
        }
    }

    void devPage() {
        tab = 2;
        LinearLayout body = bodies[2];
        body.removeAllViews();
        scrollTop(2);
        body.addView(text("设备信息", TXT, 18));
        body.addView(text("改容器里应用看到的厂商、型号、Android ID。点保存才写入，重启那个应用生效。", SUB, 10));
        TextView back = text("‹  返回设置", onAcc(), 12);
        back.setGravity(Gravity.CENTER);
        back.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        back.setPadding(dp(14), dp(8), dp(14), dp(8));
        back.setBackground(round(ac, 12));
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                settingsPage = 0;
                renderSettings();
            }
        });
        body.addView(back);

        body.addView(togRow("修改设备信息", Devc.summary(this), Devc.on(this), new View.OnClickListener() {
            public void onClick(View v) {
                sp.edit().putBoolean("devOn", !Devc.on(Box.this)).commit();
                Devc.save(Box.this);
                devPage();
            }
        }));
        body.addView(actRow("厂商", "Build.BRAND 和 MANUFACTURER", Devc.get(this, "Brand", "未设"), new View.OnClickListener() {
            public void onClick(View v) {
                DevUi.input(Box.this, "设备厂商", "比如 Xiaomi、samsung", Devc.get(Box.this, "Brand", ""), new DevUi.Done() {
                    public void ok(String s) {
                        Devc.put(Box.this, "Brand", s);
                        devPage();
                    }
                });
            }
        }));
        body.addView(actRow("型号", "Build.MODEL，应用主要看这个", Devc.get(this, "Model", "未设"), new View.OnClickListener() {
            public void onClick(View v) {
                DevUi.input(Box.this, "设备型号", "比如 2211133C", Devc.get(Box.this, "Model", ""), new DevUi.Done() {
                    public void ok(String s) {
                        Devc.put(Box.this, "Model", s);
                        devPage();
                    }
                });
            }
        }));
        body.addView(actRow("Android ID", "16 位十六进制，设备和广告标识用", Devc.aid(this), new View.OnClickListener() {
            public void onClick(View v) {
                DevUi.input(Box.this, "Android ID", "16 位十六进制", Devc.aid(Box.this), new DevUi.Done() {
                    public void ok(String s) {
                        if (s.length() != 16) {
                            toast("要 16 位，重新点一次");
                            return;
                        }
                        Devc.put(Box.this, "Aid", s.toLowerCase());
                        devPage();
                    }
                });
            }
        }));
        LinearLayout bar = new LinearLayout(this);
        bar.setPadding(0, dp(6), 0, dp(2));
        TextView rd = text("一键随机", onAcc(), 13);
        rd.setGravity(Gravity.CENTER);
        rd.setPadding(dp(18), dp(10), dp(18), dp(10));
        rd.setBackground(grad(ac, ac2, 14));
        rd.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Devc.randomAll(Box.this);
                sp.edit().putBoolean("devOn", true).commit();
                Devc.save(Box.this);
                devPage();
                toast("换了一套随机的厂商、型号和 Android ID");
            }
        });
        bar.addView(rd);
        TextView pv = text("选预设机型", TXT, 13);
        pv.setGravity(Gravity.CENTER);
        pv.setPadding(dp(18), dp(10), dp(18), dp(10));
        pv.setBackground(ripple(CARD2, 14));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-2, -2);
        plp.setMargins(dp(8), 0, 0, 0);
        pv.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String[] names = new String[Devc.PRESET.length];
                int cur = -1;
                for (int i = 0; i < Devc.PRESET.length; i++) {
                    names[i] = Devc.PRESET[i][0] + " · " + Devc.PRESET[i][1] + " " + Devc.PRESET[i][2];
                    if (Devc.PRESET[i][0].equals(Devc.get(Box.this, "Preset", ""))) {
                        cur = i;
                    }
                }
                final String[] nm = names;
                pickSheet("预设机型", names, cur, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        Devc.applyPreset(Box.this, w);
                        sp.edit().putBoolean("devOn", true).commit();
                        Devc.save(Box.this);
                        devPage();
                        toast("已套用 " + nm[w]);
                    }
                });
            }
        });
        bar.addView(pv, plp);
        body.addView(bar);

        body.addView(togRow("微信平板模式", "同时伪装成平板（ro.build.characteristics=tablet），微信会按平板登录", sp.getBoolean("devTab", false), new View.OnClickListener() {
            public void onClick(View v) {
                sp.edit().putBoolean("devTab", !sp.getBoolean("devTab", false)).commit();
                Devc.save(Box.this);
                devPage();
            }
        }));

        String sc = Devc.get(this, "Scope", "all");
        String scn = "all".equals(sc) ? "全部应用" : ("allow".equals(sc) ? "只对选中的应用" : "除选中的应用");
        body.addView(actRow("生效范围", "哪些应用看到的是这套设备", scn, new View.OnClickListener() {
            public void onClick(View v) {
                final String[] items = new String[]{"全部应用", "只对选中的应用生效", "除选中的应用之外都生效"};
                String cur = Devc.get(Box.this, "Scope", "all");
                int ci = "allow".equals(cur) ? 1 : ("deny".equals(cur) ? 2 : 0);
                pickSheet("生效范围", items, ci, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        Devc.put(Box.this, "Scope", w == 1 ? "allow" : (w == 2 ? "deny" : "all"));
                        Devc.save(Box.this);
                        devPage();
                    }
                });
            }
        }));
        if (!"all".equals(sc)) {
            body.addView(actRow("选应用", "点开勾选，勾中的按上面的规则生效", countPkgs(Devc.get(this, "Pkgs", "")) + " 个", new View.OnClickListener() {
                public void onClick(View v) {
                    devScopePick();
                }
            }));
        }

        TextView save = text("保存", onAcc(), 15);
        save.setGravity(Gravity.CENTER);
        save.setPadding(0, dp(13), 0, dp(13));
        save.setBackground(grad(ac, ac2, 16));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.setMargins(0, dp(14), 0, 0);
        save.setLayoutParams(slp);
        save.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (!Devc.on(Box.this)) {
                    toast("先打开上面的「修改设备信息」开关");
                    return;
                }
                if (Devc.get(Box.this, "Brand", "").length() == 0 || Devc.get(Box.this, "Model", "").length() == 0) {
                    toast("厂商和型号都填一下，或者点「选预设机型」");
                    return;
                }
                Devc.save(Box.this);
                toast("已保存，重启容器里的应用后生效");
            }
        });
        body.addView(save);
        TextView rs = text("重置", 0xFFFF9B9B, 13);
        rs.setGravity(Gravity.CENTER);
        rs.setPadding(0, dp(11), 0, dp(11));
        rs.setBackground(ripple(CARD2, 16));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
        rlp.setMargins(0, dp(8), 0, 0);
        rs.setLayoutParams(rlp);
        rs.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                dlg("重置设备信息", "会把厂商、型号、Android ID、平板模式和生效范围全部清掉，容器恢复成手机原本的信息。", "下一步", "算了", new Runnable() {
                    public void run() {
                        dlg("再确认一次", "真的一键重置？清掉之后要重新设。", "确定重置", "取消", new Runnable() {
                            public void run() {
                                Devc.clear(Box.this);
                                devPage();
                                toast("已重置");
                            }
                        });
                    }
                });
            }
        });
        body.addView(rs);
        body.addView(text("说明：直接读 Build 静态字段的应用，模块在应用进程启动时改；读 Android ID 的走 Settings.Secure 拦截。有少数应用会自己校验，改不动是正常的。", SUB, 10));
    }

    int countPkgs(String s) {
        if (s == null || s.length() == 0) {
            return 0;
        }
        return s.split(",").length;
    }

    void devScopePick() {
        final ArrayList<String[]> en = scopeEntries();
        if (en.isEmpty()) {
            toast("容器里还没有应用");
            return;
        }
        String cur = Devc.get(this, "Pkgs", "");
        String[] items = new String[en.size()];
        final boolean[] ck = new boolean[en.size()];
        for (int i = 0; i < en.size(); i++) {
            items[i] = en.get(i)[2];
            ck[i] = cur.indexOf(en.get(i)[0]) >= 0;
        }
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("选应用");
        b.setMultiChoiceItems(items, ck, new DialogInterface.OnMultiChoiceClickListener() {
            public void onClick(DialogInterface d, int w, boolean on) {
                ck[w] = on;
            }
        });
        b.setPositiveButton("保存", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < en.size(); i++) {
                    if (!ck[i]) {
                        continue;
                    }
                    if (sb.length() > 0) {
                        sb.append(",");
                    }
                    sb.append(en.get(i)[0]);
                }
                Devc.put(Box.this, "Pkgs", sb.toString());
                Devc.save(Box.this);
                devPage();
            }
        });
        b.setNegativeButton("取消", null);
        b.show();
    }

    boolean autoOn(String pkg) {
        if (!Share.getBool("autoScope", sp.getBoolean("autoScope", true))) {
            return false;
        }
        return Share.getBool("autoScope_" + pkg, sp.getBoolean("autoScope_" + pkg, true));
    }

    void setAutoOn(String pkg, boolean on) {
        sp.edit().putBoolean("autoScope_" + pkg, on).commit();
        Share.put("autoScope_" + pkg, on ? "1" : "0");
    }

    String modVCName(String pkg) {
        try {
            int v = Bb.moduleVC(pkg);
            return v < 0 ? "未装" : (v > 0 ? "v" + v : "已装");
        } catch (Throwable t) {
            return "-";
        }
    }

    void openModPage() {
        settingsPage = 9;
        switchTab(2);
    }

    void modPage() {
        try {
            tab = 2;
            LinearLayout body = bodies[2];
            secBody = body;
            body.removeAllViews();
            settingsPage = 9;
            scrollTop(2);
            TextView bk = text("‹  返回", onAcc(), 13);
            bk.setGravity(Gravity.CENTER);
            bk.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            bk.setPadding(dp(16), dp(10), dp(16), dp(10));
            bk.setBackground(round(ac, 13));
            bk.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    settingsPage = 0;
                    renderSettings();
                }
            });
        LinearLayout bkw = new LinearLayout(this);
        LinearLayout.LayoutParams bwlp = new LinearLayout.LayoutParams(-2, -2);
        bwlp.setMargins(0, dp(4), 0, dp(10));
        bkw.setLayoutParams(bwlp);
        bkw.addView(bk, new LinearLayout.LayoutParams(dp(96), dp(38)));
        body.addView(bkw);
        body.addView(text("内置模块", TXT, 18));
        body.addView(text("三个模块都在容器里跑，各自能单独设作用域、单独开关、单独控制新装应用自动勾。", SUB, 10));
        moduleCard("com.tyxy.ga", "田园蜥蜴辅助", "v" + modVer("fz.apk") + " · 免 root · 容器内运行 · 作用域 " + scopeText("com.tyxy.ga"), false);
        moduleCard("com.tyxy.fx", "田园蜥蜴触控特效", "v" + modVer("fx.apk") + " · 触屏反馈 · 作用域 " + scopeText("com.tyxy.fx"), true);
        moduleCard("com.tyxy.tmod", "田园蜥蜴翻译模块", "v" + modVer("tr.apk") + " · 网页/画布文字翻译 · 作用域 " + scopeText("com.tyxy.tmod"), false);
        body.addView(text("容器内实装：辅助 " + modVCName("com.tyxy.ga") + " · 特效 " + modVCName("com.tyxy.fx")
                + " · 翻译 " + modVCName("com.tyxy.tmod"), SUB, 10));
        body.addView(actRow("辅助模块作用域", "哪些容器应用能注入辅助模块（面板、AI、网页数据台）", "管理", new View.OnClickListener() {
            public void onClick(View v) {
                scopePage("com.tyxy.ga");
            }
        }));
        body.addView(actRow("作用域模板", "常用应用清单存成模板，换模块或换机一键套用", "打开", new View.OnClickListener() {
            public void onClick(View v) {
                tplPage();
            }
        }));
        body.addView(actRow("作用域对齐", "三个模块的名单不一致时，一键取并集/交集或互相同步", "打开", new View.OnClickListener() {
            public void onClick(View v) {
                syncPage();
            }
        }));
        body.addView(actRow("特效模块作用域", "哪些容器应用画触屏反馈", "管理", new View.OnClickListener() {
            public void onClick(View v) {
                fxScopePick();
            }
        }));
        body.addView(actRow("翻译模块作用域", "哪些容器应用出译文（不影响模块本体）", "管理", new View.OnClickListener() {
            public void onClick(View v) {
                moduleScopePick("com.tyxy.tmod");
            }
        }));
        body.addView(actRow("一键补全作用域", "把三个模块都勾到容器里所有应用，新装漏勾时用", "补全", new View.OnClickListener() {
            public void onClick(View v) {
                dlg("补全作用域", "三个模块都会改成「全部应用」，容器里所有应用都会被注入。确定？", "确定补全", "算了", new Runnable() {
                    public void run() {
                        scopeSetAll("com.tyxy.ga", true);
                        scopeSetAll("com.tyxy.fx", true);
                        scopeSetAll("com.tyxy.tmod", true);
                        writeScope();
                        modPage();
                        toast("已补全：三个模块作用域都是全部应用");
                    }
                });
            }
        }));
        body.addView(actRow("重装三个模块", "注入不灵、版本对不上时：重新装进容器并补作用域", "重装", new View.OnClickListener() {
            public void onClick(View v) {
                reinstallModule("com.tyxy.ga");
            }
        }));
        section("新装应用自动勾作用域（每个模块各管各的）");
        body.addView(text("总闸关掉三个都不勾；总闸开着时，哪个模块开着，新装的应用就自动进哪个模块的作用域。", SUB, 10));
        body.addView(togRow("总闸", "一次控制下面三个，关掉全部不勾", sp.getBoolean("autoScope", true), new View.OnClickListener() {
            public void onClick(View v) {
                boolean nv = !Share.getBool("autoScope", sp.getBoolean("autoScope", true));
                sp.edit().putBoolean("autoScope", nv).commit();
                Share.put("autoScope", nv ? "1" : "0");
                modPage();
                toast(nv ? "总闸已开" : "总闸已关 · 三个模块都不自动勾了");
            }
        }));
        final String[][] am = new String[][]{
                {"com.tyxy.ga", "辅助模块"},
                {"com.tyxy.fx", "特效模块"},
                {"com.tyxy.tmod", "翻译模块"}
        };
        for (int i = 0; i < am.length; i++) {
            final String mp = am[i][0];
            final String mn = am[i][1];
            body.addView(togRow(mn + "自动勾", autoOn(mp) ? "新装应用自动进" + mn + "作用域" : "新装应用不进" + mn + "作用域", autoOn(mp), new View.OnClickListener() {
                public void onClick(View v) {
                    setAutoOn(mp, !autoOn(mp));
                    modPage();
                    toast(mn + (autoOn(mp) ? " 自动勾已开" : " 自动勾已关"));
                }
            }));
        }
        body.addView(text("作用域文件：files/xp_scope.txt + /sdcard/LizardBox/xp_scope.txt。改完即时写回，模块下次注入就按新范围。", SUB, 10));
        } catch (Throwable t) {
            log("modPage fail " + t);
            toast("模块页打开失败：" + t);
        }
    }

    File trConf() {
        File d = new File(Environment.getExternalStorageDirectory(), "Download/田园蜥蜴翻译");
        if (!d.exists()) {
            d.mkdirs();
        }
        return new File(d, "hz_set.conf");
    }

    String trBrief(String key) {
        String v = trConfGet(key, "");
        if (v == null || v.length() == 0) {
            return "（空）";
        }
        return v.length() > 26 ? v.substring(0, 26) + "…" : v;
    }

    String trConfGet(String key, String def) {
        try {
            File f = trConf();
            if (!f.exists()) {
                return def;
            }
            String[] ls = Io.readTextAll(f, 262144).split("\n");
            for (int i = 0; i < ls.length; i++) {
                String ln = ls[i];
                int p = ln.indexOf('=');
                if (p <= 0) {
                    continue;
                }
                if (ln.substring(0, p).trim().equals(key)) {
                    return ln.substring(p + 1).trim();
                }
            }
        } catch (Throwable t) {
        }
        return def;
    }

    boolean trConfSet(String key, String val) {
        try {
            File f = trConf();
            ArrayList<String> lines = new ArrayList<String>();
            boolean hit = false;
            if (f.exists()) {
                String[] ls = Io.readTextAll(f, 262144).split("\n");
                for (int i = 0; i < ls.length; i++) {
                    String ln = ls[i];
                    int p = ln.indexOf('=');
                    if (p > 0 && ln.substring(0, p).trim().equals(key)) {
                        lines.add(key + "=" + val);
                        hit = true;
                    } else {
                        lines.add(ln);
                    }
                }
            }
            if (!hit) {
                lines.add(key + "=" + val);
            }
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < lines.size(); i++) {
                sb.append(lines.get(i)).append('\n');
            }
            Io.writeAtomic(f, Io.u8(sb.toString()));
            return true;
        } catch (Throwable t) {
            log("trConfSet fail " + t);
            return false;
        }
    }

    void setTransl(boolean on) {
        sp.edit().putBoolean("translOn", on).commit();
        boolean w = trConfSet("on", on ? "1" : "0");
        trConfSet("run", on ? "1" : "0");
        log("transl " + on + " conf=" + w);
        bootModule("tr.apk", "com.tyxy.tmod", "trm");
        if (!on) {
            toast("翻译已关 · 模块还在，作用域里的应用不再出译文");
        }
    }

    void translPage() {
        tab = 2;
        LinearLayout body = bodies[2];
        secBody = body;
        body.removeAllViews();
        body.addView(text("翻译", TXT, 18));
        body.addView(text("内置模块 田园蜥蜴翻译 v" + modVer("tr.apk") + " · 网页和自绘文字都能译", SUB, 10));
        TextView bk = text("‹ 返回软件功能", SUB, 12);
        bk.setPadding(dp(2), dp(10), 0, dp(6));
        bk.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                goSet(2);
            }
        });
        body.addView(bk);
        body.addView(togRow("启用翻译", sp.getBoolean("translOn", false) ? "已开 · 作用域内的应用自动出译文" : "已关 · 模块已装好，打开就出译文",
                sp.getBoolean("translOn", false), new View.OnClickListener() {
                    public void onClick(View v) {
                        boolean on = !sp.getBoolean("translOn", false);
                        setTransl(on);
                        renderSettings();
                        toast(on ? "翻译已开 · 装进容器后重启应用生效" : "翻译已关");
                    }
                }));
        body.addView(choiceRow("目标语言", "译成哪种语言 · 改完即时写进模块配置", trConfGet("default", "zh-CN"), new View.OnClickListener() {
            public void onClick(View v) {
                final String[] vv = new String[]{"zh-CN", "zh-TW", "en", "ja", "ko", "ru"};
                String[] nm = new String[]{"简体中文", "繁體中文", "英语", "日语", "韩语", "俄语"};
                int cur = 0;
                for (int i = 0; i < vv.length; i++) {
                    if (vv[i].equals(trConfGet("default", "zh-CN"))) {
                        cur = i;
                    }
                }
                pickSheet("目标语言", nm, cur, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        boolean ok = trConfSet("default", vv[w]);
                        renderSettings();
                        toast(ok ? "已设为" + nm[w] : "写不进配置：检查存储权限");
                    }
                });
            }
        }));
        body.addView(actRow("忽略词 x=", "这些词不译 · 逗号分隔 · 当前：" + trBrief("x"), "编辑", new View.OnClickListener() {
            public void onClick(View v) {
                askText("忽略词（x=）", "多个用英文逗号分隔，例如 http,com,哈哈哈", trConfGet("x", ""), new Tx() {
                    public void ok(String s) {
                        boolean ok = trConfSet("x", s);
                        renderSettings();
                        toast(ok ? "已写入 x=" + (s.length() == 0 ? "（清空）" : s) : "写不进配置：检查存储权限");
                    }
                });
            }
        }));
        body.addView(actRow("词典 d=", "自定义译法 · 原文=译文 · 当前：" + trBrief("d"), "编辑", new View.OnClickListener() {
            public void onClick(View v) {
                askText("词典（d=）", "按「原文=译文」写，多条之间用英文逗号，例如 蜥蜴=Lizard,菜园=Garden", trConfGet("d", ""), new Tx() {
                    public void ok(String s) {
                        boolean ok = trConfSet("d", s);
                        renderSettings();
                        toast(ok ? "已写入 d=" : "写不进配置：检查存储权限");
                    }
                });
            }
        }));
        body.addView(actRow("按应用指定语言 p=", "单独给某个应用指定译法 · 包名|语言 · 当前：" + trBrief("p"), "编辑", new View.OnClickListener() {
            public void onClick(View v) {
                askText("按应用指定语言（p=）", "格式：包名|语言，例如 com.tencent.mm|en。多个应用的写法以模块设置页保存后的格式为准", trConfGet("p", ""), new Tx() {
                    public void ok(String s) {
                        boolean ok = trConfSet("p", s);
                        renderSettings();
                        toast(ok ? "已写入 p=" : "写不进配置：检查存储权限");
                    }
                });
            }
        }));
        body.addView(actRow("源语言→目标语言 lp=", "auto 表示自动识别 · 当前：" + (trConfGet("lp", "").length() == 0 ? "（空，用默认）" : trBrief("lp")), "设置", new View.OnClickListener() {
            public void onClick(View v) {
                final String[] src = new String[]{"auto", "zh-CN", "zh-TW", "en", "ja", "ko", "ru"};
                String[] srcN = new String[]{"自动识别", "简体中文", "繁體中文", "英语", "日语", "韩语", "俄语"};
                pickSheet("源语言（从哪种语言译）", srcN, 0, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d0, final int w0) {
                        final String[] tgt = new String[]{"zh-CN", "zh-TW", "en", "ja", "ko", "ru"};
                        String[] tgtN = new String[]{"简体中文", "繁體中文", "英语", "日语", "韩语", "俄语"};
                        pickSheet("目标语言（译成哪种）", tgtN, 0, new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d1, int w1) {
                                boolean ok = trConfSet("lp", src[w0] + ">" + tgt[w1]);
                                renderSettings();
                                toast(ok ? "已设 " + src[w0] + "→" + tgt[w1] : "写不进配置：检查存储权限");
                            }
                        });
                    }
                });
            }
        }));
        body.addView(actRow("翻译模块设置", "网页翻译、画布文字、词典、忽略词、按应用指定语言", "打开", new View.OnClickListener() {
            public void onClick(View v) {
                openModule("com.tyxy.tmod", "田园蜥蜴翻译模块");
            }
        }));
        body.addView(actRow("翻译作用域", "哪些容器应用出译文", "管理", new View.OnClickListener() {
            public void onClick(View v) {
                moduleScopePick("com.tyxy.tmod");
            }
        }));
        body.addView(actRow("重装翻译模块", "不生效时把内置的 v" + modVer("tr.apk") + " 重新装进容器", "重装", new View.OnClickListener() {
            public void onClick(View v) {
                reinstallModule("com.tyxy.tmod");
            }
        }));
        body.addView(text("配置：" + trConf().getAbsolutePath() + "\n开关写成 run=1/0，语言写成 default=，模块设置页改的是同一份。", SUB, 10));
    }

    int settingsPage = 0;

    void goSet(int p) {
        settingsPage = p;
        renderSettings();
        scrollTop(2);
    }

    void scrollTop(int t) {
        try {
            final ScrollView sv = pages[t];
            if (sv == null) {
                return;
            }
            sv.post(new Runnable() {
                public void run() {
                    sv.scrollTo(0, 0);
                }
            });
        } catch (Throwable e) {
        }
    }

    void backBar(LinearLayout body) {
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, -2);
        blp.setMargins(0, dp(10), 0, dp(4));
        bar.setLayoutParams(blp);
        TextView bk = text("‹  返回设置", onAcc(), 13);
        bk.setGravity(Gravity.CENTER);
        bk.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        bk.setPadding(dp(16), dp(10), dp(16), dp(10));
        bk.setBackground(round(ac, 13));
        bk.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                goSet(0);
            }
        });
        bk.setMinWidth(dp(112));
        bar.addView(bk, new LinearLayout.LayoutParams(-2, dp(40)));
        body.addView(bar);
    }

    void pageHead(LinearLayout body, String t, String d) {
        backBar(body);
        body.addView(text(t, TXT, 18));
        body.addView(text(d, SUB, 10));
    }

    void renderSettings() {
        tab = 2;
        if (settingsPage == 1) {
            settingsBasic();
            return;
        }
        if (settingsPage == 2) {
            settingsFeature();
            return;
        }
        if (settingsPage == 3) {
            settingsLook();
            return;
        }
        if (settingsPage == 4) {
            settingsBeauty();
            return;
        }
        if (settingsPage == 5) {
            settingsData();
            return;
        }
        if (settingsPage == 6) {
            settingsDiag();
            return;
        }
        if (settingsPage == 9) {
            modPage();
            return;
        }
        if (settingsPage == 7) {
            settingsAbout();
            return;
        }
        settingsHome();
    }

    void settingsHome() {
        LinearLayout body = bodies[2];
        secBody = body;
        body.removeAllViews();
        body.addView(text("设置", TXT, 18));
        body.addView(text("一类一页，进去改，点上面的「返回设置」按钮回来。改动即时生效。", SUB, 10));
        String lagTip = modLagText();
        if (lagTip != null) {
            body.addView(actRow("模块没刷到位", lagTip, "立即刷新", new View.OnClickListener() {
                public void onClick(View v) {
                    refreshAll();
                }
            }));
        }
        body.addView(text("", 0, 2));
        body.addView(actRow("基本设置", "隐藏 Root 与 XP · 进程守护 · 悬浮球 · 32 位 · 权限 · 启动密码", "进入", new View.OnClickListener() {
            public void onClick(View v) {
                goSet(1);
            }
        }));
        body.addView(actRow("内置模块", "辅助 · 特效 · 翻译：各自开关、各自作用域、自动勾、重装", "进入", new View.OnClickListener() {
            public void onClick(View v) {
                openModPage();
            }
        }));
        body.addView(actRow("软件功能", "虚拟定位 · 机型信息 · GMS · XP 管理 · 翻译", "进入", new View.OnClickListener() {
            public void onClick(View v) {
                goSet(2);
            }
        }));
        body.addView(actRow("外观设置", "主题色 · 动画 · 界面反馈 · 触屏特效 · 启动页", "进入", new View.OnClickListener() {
            public void onClick(View v) {
                goSet(3);
            }
        }));
        body.addView(actRow("容器内部美化", "触屏反馈模块的样式、颜色、时长、强度、范围", "进入", new View.OnClickListener() {
            public void onClick(View v) {
                goSet(4);
            }
        }));
        body.addView(actRow("数据与备份", "清空 · 占用 · 孤儿包 · 清单 · 备份恢复", "进入", new View.OnClickListener() {
            public void onClick(View v) {
                goSet(5);
            }
        }));
        body.addView(actRow("诊断与日志", "体检 · 日志 · 自检 · 帮助 · 反馈包", "进入", new View.OnClickListener() {
            public void onClick(View v) {
                goSet(6);
            }
        }));
        body.addView(actRow("关于", "版本 · 免责 · 原始界面 · 使用须知", "进入", new View.OnClickListener() {
            public void onClick(View v) {
                goSet(7);
            }
        }));
        body.addView(text("", 0, 2));
        body.addView(text("版本 " + verName() + " · 模块 " + modVer("fz.apk") + " · 内核 " + kernelVer(), SUB, 10));
    }

    void settingsBasic() {
        LinearLayout body = bodies[2];
        secBody = body;
        body.removeAllViews();
        pageHead(body, "基本设置", "密码、隐藏、守护、模块、32 位、权限");
        section("容器安全（打开容器时要输的那个密码）");
        boolean lk = Lock.hasPwd(this);
        body.addView(actRow("启动密码", lk ? "已开启 · 每次打开容器要输入，32 位同一组密码" : "没设置 · 设置了打开容器就要输密码", lk ? "修改" : "设置", new View.OnClickListener() {
            public void onClick(View v) {
                if (Lock.hasPwd(Box.this)) {
                    sheet("启动密码", new String[]{"改一个（要先输原来的）", "关掉（要先输原来的）"}, new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int w) {
                            if (w == 0) {
                                Lock.changePwd(Box.this, false, new Runnable() {
                                    public void run() {
                                        renderSettings();
                                    }
                                });
                            } else {
                                Lock.closePwd(Box.this, new Runnable() {
                                    public void run() {
                                        renderSettings();
                                    }
                                });
                            }
                        }
                    });
                } else {
                    Lock.setup(Box.this, false, new Runnable() {
                        public void run() {
                            renderSettings();
                        }
                    });
                }
            }
        }));
        body.addView(actRow("销毁密码", Lock.hasWipe(this) ? "已设置 · 启动页那格输对它，直接清空整个容器（含 32 位）并删掉两个密码" : "没设置 · 被人逼着开容器时，用它顶掉启动密码换全清", Lock.hasWipe(this) ? "修改" : "设置", new View.OnClickListener() {
            public void onClick(View v) {
                if (Lock.hasWipe(Box.this)) {
                    sheet("销毁密码", new String[]{"改一个（要先输原来的）", "取消销毁密码（要先输原来的）"}, new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int w) {
                            if (w == 0) {
                                Lock.changePwd(Box.this, true, new Runnable() {
                                    public void run() {
                                        renderSettings();
                                    }
                                });
                            } else {
                                Lock.closeWipe(Box.this, new Runnable() {
                                    public void run() {
                                        renderSettings();
                                    }
                                });
                            }
                        }
                    });
                } else {
                    Lock.setup(Box.this, true, new Runnable() {
                        public void run() {
                            renderSettings();
                        }
                    });
                }
            }
        }));
        final TextView s32v = text("双端同步：" + (lock32 == null ? "检查中…" : lock32), SUB, 10);
        body.addView(s32v);
        if (lock32 == null) {
            Perf.bg(new Runnable() {
                public void run() {
                    final String s = lock32Text();
                    h.post(new Runnable() {
                        public void run() {
                            lock32 = s;
                            s32v.setText("双端同步：" + s);
                        }
                    });
                }
            }, "tyxy-l32");
        }
        sub("隐藏与伪装（默认全开）");
        final boolean hRoot = Bb.cfgGet("HideRoot");
        final boolean hXp = Bb.cfgGet("HideXposed");
        final boolean hDm = Bb.cfgGet("DaemonEnable");
        body.addView(togRow("隐藏 Root", hRoot ? "已开 · 容器内应用看不到 root 痕迹" : "已关 · 某些应用会检测到 root 风险", hRoot, new View.OnClickListener() {
            public void onClick(View v) {
                hideSwitch("HideRoot", !Bb.cfgGet("HideRoot"));
            }
        }));
        body.addView(togRow("隐藏 XP 框架", hXp ? "已开 · 抹掉 Xposed 特征，防检测" : "已关 · 模块特征可能被目标应用发现", hXp, new View.OnClickListener() {
            public void onClick(View v) {
                hideSwitch("HideXposed", !Bb.cfgGet("HideXposed"));
            }
        }));
        body.addView(togRow("进程守护", hDm ? "已开 · 分身进程被杀后自动拉起" : "已关 · 进程被杀不会自动拉起", hDm, new View.OnClickListener() {
            public void onClick(View v) {
                hideSwitch("DaemonEnable", !Bb.cfgGet("DaemonEnable"));
            }
        }));
        body.addView(text("内核此刻实际读到：" + (Bb.realHideRoot() ? "隐藏Root 生效" : "隐藏Root 未生效") + " · "
                + (Bb.realHideXposed() ? "隐藏XP 生效" : "隐藏XP 未生效")
                + "。这一组是容器内核启动时读一次的，改完要重启容器里的应用（或退出重进本软件），新值才吃进去。", SUB, 10));

        section("内置模块");
        boolean fzOn = sp.getBoolean("fz", true);
        body.addView(togRow("田园蜥蜴辅助 v" + modVer("fz.apk"), fzOn ? "已开启 · 按各应用作用域注入" : "已关闭 · 作用域配置保留着，打开就恢复",
                fzOn, new View.OnClickListener() {
                    public void onClick(View v) {
                        boolean on = !sp.getBoolean("fz", true);
                        sp.edit().putBoolean("fz", on).commit();
                        setMod("com.tyxy.ga", on);
                        renderSettings();
                        if (on) {
                            boot();
                        }
                        toast(on ? "已开启注入，作用域按之前的设置来" : "已关闭注入，作用域没动，随时能开回来");
                    }
                }));
        boolean fxOn = sp.getBoolean("fx", true);
        body.addView(togRow("触屏特效模块 v" + modVer("fx.apk"), fxOn ? "已开启 · 只对作用域里选中的应用生效" : "已关闭 · 作用域和样式都保留着，打开就恢复",
                fxOn, new View.OnClickListener() {
                    public void onClick(View v) {
                        boolean on = !sp.getBoolean("fx", true);
                        sp.edit().putBoolean("fx", on).commit();
                        setMod("com.tyxy.fx", on);
                        renderSettings();
                        bootFx();
                        toast(on ? "已开启，样式与作用域按之前的来" : "已关闭，配置没动，随时能开回来");
                    }
                }));
        body.addView(text("当前实际状态：" + modTag(instTag("com.tyxy.ga")) + "　" + modTag(instTag("com.tyxy.fx"))
                + "（第一位=已装，第二位=注入开）", SUB, 10));
        body.addView(actRow("打开辅助模块界面", "重装、看状态、测注入", "打开", new View.OnClickListener() {
            public void onClick(View v) {
                openModule("com.tyxy.ga", "田园蜥蜴辅助");
            }
        }));
        body.addView(actRow("打开特效模块界面", "模块自带的设置页，跟下面改的是同一份配置", "打开", new View.OnClickListener() {
            public void onClick(View v) {
                openModule("com.tyxy.fx", "田园蜥蜴触控特效");
            }
        }));

        section("悬浮球");
        final boolean bon = sp.getBoolean("ball", false);
        body.addView(togRow("悬浮球", (bon ? (Ball.running ? "运行中" : "已开但没起来") : "关") + " · 点球出面板，长按回容器",
                bon, new View.OnClickListener() {
                    public void onClick(View v) {
                        ballToggle();
                    }
                }));
        body.addView(choiceRow("球体大小", "球太大挡手就换小号", sp.getInt("bsize", 46) + " dp", new View.OnClickListener() {
            public void onClick(View v) {
                final int[] vv = new int[]{40, 46, 54};
                String[] nm = new String[]{"小 40dp", "中 46dp", "大 54dp"};
                int cur = 1;
                for (int i = 0; i < vv.length; i++) {
                    if (vv[i] == sp.getInt("bsize", 46)) {
                        cur = i;
                    }
                }
                pickSheet("球体大小", nm, cur, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        sp.edit().putInt("bsize", vv[w]).commit();
                        if (sp.getBoolean("ball", false)) {
                            try {
                                stopService(new Intent(Box.this, Ball.class));
                            } catch (Throwable t) {
                            }
                            h.postDelayed(new Runnable() {
                                public void run() {
                                    ballSync();
                                }
                            }, 300);
                        }
                        renderSettings();
                    }
                });
            }
        }));
        body.addView(actRow("球里放什么", "最近 3 个 + 置顶 + 各空间应用 + 设置入口", "说明", new View.OnClickListener() {
            public void onClick(View v) {
                err("悬浮球面板", "点球出面板；长按球回容器；面板顶部可进设置。\n每个空间默认列前 8 个，超出可展开。");
            }
        }));

        section("32 位应用");
        int h32 = int32Have();
        int w32 = int32Want();
        String d32;
        String b32;
        if (h32 < 0) {
            d32 = "未装 · 32 位应用要有它才能跑，点一下直接装内置的 " + kernelVer();
            b32 = "安装";
        } else if (w32 > h32) {
            d32 = "装在机上的 " + h32 + " 不是最新的 · 包内是 " + kernelVer() + "，点一下更新";
            b32 = "更新";
        } else if (kernel32NoResp()) {
            d32 = "已装最新的 " + kernelVer() + "，但后台服务没响应 · 点一下进它一次就激活了";
            b32 = "打开";
        } else {
            d32 = "已装最新的 " + kernelVer() + "，服务正常 · 32 位应用点启动直接跑";
            b32 = "进入";
        }
        body.addView(actRow("32 位容器　" + kernelVer(), d32, b32,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        if (int32Have() < 0 || kernel32NeedUp()) {
                            installKernel();
                        } else {
                            open32();
                        }
                    }
                }));
        body.addView(actRow("进入 32 位容器", int32Have() < 0 ? "还没装，点一下装好后就能进" : "直接打开 32 位容器主界面，里面没有应用也能进", int32Have() < 0 ? "安装" : "进入",
                new View.OnClickListener() {
                    public void onClick(View v) {
                        if (int32Have() < 0) {
                            installKernel();
                        } else {
                            open32();
                        }
                    }
                }));
        body.addView(actRow("已交给 32 容器的应用", "在 64 位里点过、已送过去的：共 " + b32count() + " 个", b32count() > 0 ? "查看" : "无",
                new View.OnClickListener() {
                    public void onClick(View v) {
                        list32();
                    }
                }));
        body.addView(actRow("导出容器安装包", "系统安装器不接招时，导出到 Download/LizardBox 手动点", "导出",
                new View.OnClickListener() {
                    public void onClick(View v) {
                        err("已导出", exportKernel());
                    }
                }));

        section("权限");
        body.addView(actRow("存储权限", permText() + " · 写不进配置、读不到安装包时查这里",
                permText().equals("未授权") ? "去开" : "已开", new View.OnClickListener() {
                    public void onClick(View v) {
                        if (permText().equals("未授权")) {
                            needPerm();
                        } else {
                            toast("存储没问题");
                        }
                    }
                }));
        body.addView(actRow("悬浮窗", overlayOk() ? "已开 · 悬浮球能用" : "未开 · 悬浮球起不来",
                overlayOk() ? "已开" : "去开", new View.OnClickListener() {
                    public void onClick(View v) {
                        if (!overlayOk()) {
                            askOverlay();
                        } else {
                            toast("已经开了");
                        }
                    }
                }));
        body.addView(actRow("安装未知应用", canInstall() ? "已允许 · 内核和模块能直接装" : "未允许 · 要手动点",
                canInstall() ? "已开" : "去开", new View.OnClickListener() {
                    public void onClick(View v) {
                        if (!canInstall()) {
                            askInstall();
                        } else {
                            toast("已经允许了");
                        }
                    }
                }));
        body.addView(actRow("通知", notiOk() ? "已开 · 常驻通知和悬浮球都靠它" : "被关了 · 常驻通知不会显示，后台容易被清",
                notiOk() ? "已开" : "去开", new View.OnClickListener() {
                    public void onClick(View v) {
                        if (!notiOk()) {
                            appDetails();
                            toast("打开通知权限后回来自动常驻");
                        } else {
                            toast("通知正常");
                        }
                    }
                }));
        body.addView(togRow("后台守护", (Guard.on(this) ? (Guard.running ? "常驻中" : "已开，等下次启动") : "关")
                        + " · 一条常驻通知，容器和球不容易被系统清 · 32 位容器跟随同一开关",
                Guard.on(this), new View.OnClickListener() {
                    public void onClick(View v) {
                        boolean on = !Guard.on(Box.this);
                        Guard.setOn(Box.this, on);
                        boolean ok = Guard.sync(Box.this);
                        renderSettings();
                        if (!on) {
                            toast("已关掉常驻守护 · 32 位容器那边下次进容器就跟着停");
                        } else if (!ok) {
                            err("没能常驻", Guard.why() + "\n\n系统限制后台起服务：先把本应用留在前台再点一次。");
                        } else {
                            toast(notiOk() ? "已开始常驻守护" : "已开，但通知权限没给，看不到那条通知");
                        }
                    }
                }));
        String gw = Guard.why();
        if (gw.length() > 0) {
            TextView gwt = text("上次没起来：" + gw, SUB, 10);
            gwt.setPadding(0, dp(2), 0, dp(6));
            body.addView(gwt);
        }
        body.addView(actRow("电池白名单", battOk() ? "已在白名单 · 后台不容易被杀" : "没进白名单 · 息屏后容易被清",
                battOk() ? "已加" : "去加", new View.OnClickListener() {
                    public void onClick(View v) {
                        if (battOk()) {
                            toast("已经在白名单里");
                            return;
                        }
                        try {
                            Intent it = new Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                            it.setData(Uri.parse("package:" + getPackageName()));
                            startActivity(it);
                            toast("系统弹窗里选「允许」即可");
                        } catch (Throwable t) {
                            log("battery request fail " + t);
                            try {
                                startActivity(new Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
                                toast("在列表里找到本应用，选「不优化」");
                            } catch (Throwable t2) {
                                appDetails();
                                toast("去「电池 → 应用启动管理」里把本应用设为手动/允许后台");
                            }
                        }
                    }
                }));

    }

    void settingsFeature() {
        LinearLayout body = bodies[2];
        secBody = body;
        body.removeAllViews();
        pageHead(body, "软件功能", "分组、模板、位置、机型、GMS、XP、翻译");
        section("分组");
        body.addView(actRow("分组管理", "给容器里的应用分类 · 32 位容器读同一份", "打开", new View.OnClickListener() {
            public void onClick(View v) {
                groupManage();
            }
        }));
        body.addView(actRow("作用域模板", "把一份「要注入的应用清单」存下来，换机或换模块一键套用", "打开", new View.OnClickListener() {
            public void onClick(View v) {
                tplPage();
            }
        }));
        body.addView(actRow("作用域生效验证", "勾上到底生效没有：拿模块启动日志和总表对一遍", "核对", new View.OnClickListener() {
            public void onClick(View v) {
                verifyPage();
            }
        }));
        body.addView(actRow("一致性巡检", "模板/分组/新装规则/三模块作用域对不上时，一页列出来并一键修", "巡检", new View.OnClickListener() {
            public void onClick(View v) {
                patrolPage();
            }
        }));
        body.addView(actRow("作用域变更历史", "每次改写名单都留一条：加了谁、撤了谁，可回滚到任意一条", "打开", new View.OnClickListener() {
            public void onClick(View v) {
                histPage();
            }
        }));
        body.addView(actRow("作用域对齐", "三个模块各有一份名单，不一致时一键并集/交集/互相同步", "打开", new View.OnClickListener() {
            public void onClick(View v) {
                syncPage();
            }
        }));
        sub("位置 · 设备 · 伪装");
        sub("设备信息与伪装");
        body.addView(actRow("设备信息", Devc.summary(this), Devc.on(this) ? "进设置" : "去开启", new View.OnClickListener() {
            public void onClick(View v) {
                devPage();
            }
        }));

        sub("虚拟定位");
        body.addView(actRow("虚拟定位", "给单个应用或全部应用设定位置 · 地图选点、搜索、拖动", "打开", new View.OnClickListener() {
            public void onClick(View v) {
                locPage();
            }
        }));
        body.addView(text("改了位置要重启那个应用才生效（下面列表里可以直接重启）。", SUB, 10));

        section("翻译");
        body.addView(togRow("应用内翻译开关", sp.getBoolean("translOn", false) ? "已开 · 长按选中文字可译，网页/文本应用都认" : "已关 · 模块已装好，打开就提供 tr.* 翻译能力",
                sp.getBoolean("translOn", false), new View.OnClickListener() {
                    public void onClick(View v) {
                        boolean on = !sp.getBoolean("translOn", false);
                        sp.edit().putBoolean("translOn", on).commit();
                        setTransl(on);
                        renderSettings();
                        toast(on ? "已开翻译 · 重启容器里的应用后生效" : "已关翻译");
                    }
                }));
        body.addView(actRow("翻译设置", "目标语言、译文样式、是否只译英文", "打开", new View.OnClickListener() {
            public void onClick(View v) {
                translPage();
            }
        }));
        body.addView(text("翻译由内置辅助模块提供（tr.text / tr.page / tr.auto）。离线词表兜底，联网时效果更好。", SUB, 10));
        section("XP 框架（容器内注入）");
        final boolean xpAll = Bb.xpOn();
        body.addView(togRow("全局开启 XP", xpAll ? "已开 · 勾了作用域的模块会注入容器里的应用" : "已关 · 所有模块都不注入",
                xpAll, new View.OnClickListener() {
                    public void onClick(View v) {
                        boolean on = !Bb.xpOn();
                        Bb.xp(on);
                        log("xp all " + on);
                        renderSettings();
                        toast(on ? "已开全局 XP · 重启容器里的应用才注入" : "已关全局 XP · 重启容器里的应用才停注");
                    }
                }));
        java.util.ArrayList<String[]> mods = Bb.modules();
        if (mods.isEmpty()) {
            body.addView(text("容器里还没有 XP 模块。点下面「重装内置模块」把两个内置模块装进去。", SUB, 10));
        } else {
            body.addView(text("已装 " + mods.size() + " 个模块。关掉某个模块只停它，作用域配置留着。", SUB, 10));
            for (int i = 0; i < mods.size(); i++) {
                final String[] mo = mods.get(i);
                final String mp = mo[0];
                final boolean mon = "1".equals(mo[4]);
                String nm = mo[1] == null || mo[1].length() == 0 ? mp : mo[1];
                body.addView(togRow(nm, mp + (mon ? " · 已启用" : " · 已停用"), mon, new View.OnClickListener() {
                    public void onClick(View v) {
                        boolean nx = !Bb.moduleEnabled(mp);
                        Bb.moduleSet(mp, nx);
                        renderSettings();
                        toast(nx ? "已启用 · 重启容器里的应用后注入" : "已停用 · 重启容器里的应用后停注");
                    }
                }));
            }
        }
        body.addView(actRow("重装内置模块", "注入不灵时点这里：两个内置模块重新装进容器", "重装", new View.OnClickListener() {
            public void onClick(View v) {
                setMod("com.tyxy.ga", true);
                setMod("com.tyxy.fx", true);
                sp.edit().putBoolean("fz", true).putBoolean("fx", true).commit();
                renderSettings();
                toast("已重装 · 重启容器里的应用再试");
            }
        }));

        section("GMS 管理（Google 服务）");
        final boolean gsup = Bb.gmsSupport();
        body.addView(text(gsup ? "手机上装了 Google 服务，可以克隆进容器的每个空间。登录 Google 账号、Play 商店、部分游戏登录都要它。"
                : "手机上没装 Google 服务，克隆不了。要用就先在手机里装好 GMS 再回来点。", SUB, 10));
        if (gsup) {
            java.util.ArrayList<Integer> gus = Bb.users();
            for (int i = 0; i < gus.size(); i++) {
                final int gu = gus.get(i).intValue();
                final boolean ghas = Bb.gmsHas(gu);
                body.addView(actRow("空间 " + gu + " · " + spaceName(gu), ghas ? "已装 Google 服务" : "未装 Google 服务",
                        ghas ? "卸载" : "安装", new View.OnClickListener() {
                            public void onClick(View v) {
                                gmsDo(gu, !Bb.gmsHas(gu));
                            }
                        }));
            }
        }

    }

    void settingsLook() {
        LinearLayout body = bodies[2];
        secBody = body;
        body.removeAllViews();
        pageHead(body, "外观设置", "主题、动画、界面反馈、触屏特效、启动页");
        section("外观 · 本容器界面");
        body.addView(choiceRow("主题色", "整套界面的主色", themeName(), new View.OnClickListener() {
            public void onClick(View v) {
                int[] vv = new int[]{0xFF35D6A4, 0xFF4EA8FF, 0xFF9B7BFF, 0xFFFFA23A, 0xFFFF6E9C};
                String[] nm = new String[]{"青绿", "蓝", "紫", "橙", "粉"};
                int cur = 0;
                for (int i = 0; i < vv.length; i++) {
                    if (vv[i] == sp.getInt("ac", ACC)) {
                        cur = i;
                    }
                }
                pickSheet("主题色", nm, cur, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        applyTheme(w);
                    }
                });
            }
        }));
        sub("列表与动画");
        body.addView(togRow("页面动画", "列表进场、页面切换", sp.getBoolean("anim", true), new View.OnClickListener() {
            public void onClick(View v) {
                sp.edit().putBoolean("anim", !sp.getBoolean("anim", true)).commit();
                renderSettings();
            }
        }));
        body.addView(togRow("紧凑列表", "一屏看更多应用", sp.getBoolean("dense", false), new View.OnClickListener() {
            public void onClick(View v) {
                sp.edit().putBoolean("dense", !sp.getBoolean("dense", false)).commit();
                renderSettings();
                renderContainer();
            }
        }));
        body.addView(choiceRow("排序方式", "空间里应用怎么排", sortMode == 0 ? "按名称" : "按装入顺序", new View.OnClickListener() {
            public void onClick(View v) {
                pickSheet("排序方式", new String[]{"按名称", "按装入顺序"}, sortMode, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        sortMode = w;
                        renderSettings();
                        renderContainer();
                    }
                });
            }
        }));

        sub("界面反馈（本容器自己的，不是容器里应用的特效）");
        body.addView(togRow("界面点击反馈", "点卡片、按钮时的按下和波纹", sp.getBoolean("uiFx", true), new View.OnClickListener() {
            public void onClick(View v) {
                sp.edit().putBoolean("uiFx", !sp.getBoolean("uiFx", true)).commit();
                renderSettings();
                toast(sp.getBoolean("uiFx", true) ? "已开" : "已关（只关界面动画，不影响应用内特效）");
            }
        }));
        section("容器内触控特效（模块实现）");
        sub("下面这些是内置特效模块画在容器里的应用界面上的，跟上面「界面反馈」是两回事 · 改完重启那个应用才生效");
        body.addView(choiceRow("反馈样式", "点击时的形态", fxName(sp.getInt("fxLevel", 2)), new View.OnClickListener() {
            public void onClick(View v) {
                pickSheet("反馈样式", new String[]{"涟漪", "光晕", "拖尾", "爆点"}, sp.getInt("fxLevel", 2) - 1,
                        new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int w) {
                                sp.edit().putInt("fxLevel", w + 1).commit();
                                renderSettings();
                                bootFx();
                            }
                        });
            }
        }));
        body.addView(choiceRow("反馈颜色", "扩散圈的颜色", hueName(sp.getInt("fxHue", 152)), new View.OnClickListener() {
            public void onClick(View v) {
                final int[] vv = new int[]{152, 200, 275, 30, 330};
                String[] nm = new String[]{"青绿", "蓝", "紫", "橙", "粉"};
                int cur = 0;
                for (int i = 0; i < vv.length; i++) {
                    if (vv[i] == sp.getInt("fxHue", 152)) {
                        cur = i;
                    }
                }
                pickSheet("反馈颜色", nm, cur, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        sp.edit().putInt("fxHue", vv[w]).commit();
                        renderSettings();
                        bootFx();
                    }
                });
            }
        }));
        body.addView(togRow("点击震动", "每一下点击轻震一下", sp.getBoolean("fxVib", false), new View.OnClickListener() {
            public void onClick(View v) {
                sp.edit().putBoolean("fxVib", !sp.getBoolean("fxVib", false)).commit();
                renderSettings();
                bootFx();
            }
        }));
        body.addView(togRow("按压回弹", "按下控件时轻缩一下", sp.getBoolean("fxPress", true), new View.OnClickListener() {
            public void onClick(View v) {
                sp.edit().putBoolean("fxPress", !sp.getBoolean("fxPress", true)).commit();
                renderSettings();
                bootFx();
            }
        }));
        body.addView(actRow("生效范围", "只在这些容器应用里画特效", fxScopeText(), new View.OnClickListener() {
            public void onClick(View v) {
                fxScopePick();
            }
        }));

        section("启动页");
        body.addView(togRow("启动页 / 宝贝回家", "启动先看公益寻人页", sp.getBoolean("splashOn", true), new View.OnClickListener() {
            public void onClick(View v) {
                sp.edit().putBoolean("splashOn", !sp.getBoolean("splashOn", true)).commit();
                renderSettings();
            }
        }));
        body.addView(text("关掉后启动直接进容器；开着时启动先显示宝贝回家公益页，可跳过。", SUB, 10));
    }

    void settingsBeauty() {
        LinearLayout body = bodies[2];
        secBody = body;
        body.removeAllViews();
        pageHead(body, "容器内部美化", "触屏反馈模块：样式、颜色、时长、强度、范围");
        section("反馈样式");
        body.addView(choiceRow("形态", "点击时画什么", fxName(sp.getInt("fxLevel", 2)), new View.OnClickListener() {
            public void onClick(View v) {
                pickSheet("反馈样式", new String[]{"涟漪", "光晕", "拖尾", "爆点"}, sp.getInt("fxLevel", 2) - 1,
                        new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int w) {
                                sp.edit().putInt("fxLevel", w + 1).commit();
                                renderSettings();
                                bootFx();
                            }
                        });
            }
        }));
        body.addView(choiceRow("颜色", "扩散圈颜色", hueName(sp.getInt("fxHue", 152)), new View.OnClickListener() {
            public void onClick(View v) {
                final int[] vv = new int[]{152, 200, 275, 30, 330, 0};
                String[] nm = new String[]{"青绿", "蓝", "紫", "橙", "粉", "跟随主题"};
                int cur = 0;
                for (int i = 0; i < vv.length; i++) {
                    if (vv[i] == sp.getInt("fxHue", 152)) {
                        cur = i;
                    }
                }
                pickSheet("反馈颜色", nm, cur, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        sp.edit().putInt("fxHue", vv[w]).commit();
                        renderSettings();
                        bootFx();
                    }
                });
            }
        }));
        section("时长与强度");
        body.addView(choiceRow("持续时长", "一下反馈扩散多久", fxMsName(sp.getInt("fxMs", 420)), new View.OnClickListener() {
            public void onClick(View v) {
                final int[] vv = new int[]{260, 420, 600, 820};
                String[] nm = new String[]{"很快 260ms", "标准 420ms", "舒缓 600ms", "很慢 820ms"};
                int cur = 1;
                for (int i = 0; i < vv.length; i++) {
                    if (vv[i] == sp.getInt("fxMs", 420)) {
                        cur = i;
                    }
                }
                pickSheet("持续时长", nm, cur, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        sp.edit().putInt("fxMs", vv[w]).commit();
                        renderSettings();
                        bootFx();
                    }
                });
            }
        }));
        body.addView(choiceRow("强度", "圈的大小与不透明度", "第 " + sp.getInt("fxPow", 3) + " 档", new View.OnClickListener() {
            public void onClick(View v) {
                final String[] nm = new String[]{"1 很轻", "2 轻", "3 标准", "4 强", "5 很强"};
                int cur = Math.max(0, Math.min(4, sp.getInt("fxPow", 3) - 1));
                pickSheet("强度", nm, cur, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        sp.edit().putInt("fxPow", w + 1).commit();
                        renderSettings();
                        bootFx();
                    }
                });
            }
        }));
        section("手感");
        body.addView(togRow("点击震动", "每一下点击轻震一下", sp.getBoolean("fxVib", false), new View.OnClickListener() {
            public void onClick(View v) {
                sp.edit().putBoolean("fxVib", !sp.getBoolean("fxVib", false)).commit();
                renderSettings();
                bootFx();
            }
        }));
        body.addView(togRow("按压回弹", "按下控件时轻缩一下", sp.getBoolean("fxPress", true), new View.OnClickListener() {
            public void onClick(View v) {
                sp.edit().putBoolean("fxPress", !sp.getBoolean("fxPress", true)).commit();
                renderSettings();
                bootFx();
            }
        }));
        body.addView(togRow("滑动拖尾", "手指滑动时留一条淡尾", sp.getBoolean("fxTrail", true), new View.OnClickListener() {
            public void onClick(View v) {
                sp.edit().putBoolean("fxTrail", !sp.getBoolean("fxTrail", true)).commit();
                renderSettings();
                bootFx();
            }
        }));
        section("范围与预览");
        body.addView(actRow("生效范围", "只在这些容器应用里画特效", fxScopeText(), new View.OnClickListener() {
            public void onClick(View v) {
                fxScopePick();
            }
        }));
        body.addView(actRow("现在试一下", "把当前配置推给模块，去容器里点几下", "推送", new View.OnClickListener() {
            public void onClick(View v) {
                bootFx();
                toast("已推送 · 打开容器里的应用点几下看看");
            }
        }));
        body.addView(text("这些都是内置特效模块画的，改完重启容器里的应用才生效；改了以后「外观设置」里同一项也会跟着变。", SUB, 10));
    }

    void settingsData() {
        LinearLayout body = bodies[2];
        secBody = body;
        body.removeAllViews();
        pageHead(body, "数据与备份", "清空、占用、清单、备份");
        section("数据与备份");
        body.addView(actRow("立即清空容器", "不需要密码，点了就清：所有空间、应用数据、32 位数据、备份、密码全删", "清空", new View.OnClickListener() {
            public void onClick(View v) {
                Lock.purge(Box.this);
            }
        }));
        body.addView(actRow("存储占用", "各空间安装包与数据大小", "查看", new View.OnClickListener() {
            public void onClick(View v) {
                storagePage();
            }
        }));
        body.addView(actRow("清理孤儿包", "私有目录里已经没空间在用的 apk", "清理", new View.OnClickListener() {
            public void onClick(View v) {
                cleanOrphans();
            }
        }));
        body.addView(actRow("退出并清理", "先停 32 容器，再停所有空间实例，存好数据后退出本应用", "退出", new View.OnClickListener() {
            public void onClick(View v) {
                quitAsk();
            }
        }));
        body.addView(actRow("导出应用清单", "每个空间装了什么，记成 container_list.txt", "导出", new View.OnClickListener() {
            public void onClick(View v) {
                err("已导出清单", exportList());
            }
        }));
        body.addView(actRow("按清单补装", "比对清单，缺的从私有目录补回来", "比对", new View.OnClickListener() {
            public void onClick(View v) {
                importList();
            }
        }));
        body.addView(actRow("32 位备份", bk32Sum(), "管理", new View.OnClickListener() {
            public void onClick(View v) {
                bk32Manage();
            }
        }));
        body.addView(actRow("备份配置", "置顶 / 最近 / 空间名 / 主题 / 作用域", "备份", new View.OnClickListener() {
            public void onClick(View v) {
                err("已备份", exportCfg());
            }
        }));
        body.addView(actRow("恢复配置", "从 LizardBox/config.txt 读回，覆盖当前设置", "恢复", new View.OnClickListener() {
            public void onClick(View v) {
                int n = importCfg();
                toast(n > 0 ? "恢复了 " + n + " 项设置" : "没读到可恢复的配置");
            }
        }));

    }

    void settingsDiag() {
        LinearLayout body = bodies[2];
        secBody = body;
        body.removeAllViews();
        pageHead(body, "诊断与日志", "体检、日志、自检、帮助");
        section("诊断与日志");
        body.addView(actRow("内存优化", "停掉所有空间里在跑的实例、清图标缓存、清临时文件", "执行", new View.OnClickListener() {
            public void onClick(View v) {
                allStop();
            }
        }));
        body.addView(actRow("作用域对齐", "三个模块名单不一致时一键并集/交集/互相同步", "打开", new View.OnClickListener() {
            public void onClick(View v) {
                syncPage();
            }
        }));
        body.addView(actRow("应用诊断单", "挑一个应用，把名单、专属文件、模板、日志证据合成一页", "挑一个", new View.OnClickListener() {
            public void onClick(View v) {
                diagPick();
            }
        }));
        body.addView(actRow("批量诊断", "按分组或全部应用一起取证，问题排在前面", "按组看", new View.OnClickListener() {
            public void onClick(View v) {
                diagGroupPick();
            }
        }));
        body.addView(actRow("体检", "内核 / 空间 / 权限 / 模块 / 32 容器 一次全查", "运行", new View.OnClickListener() {
            public void onClick(View v) {
                selfCheck();
            }
        }));
        body.addView(actRow("运行日志", "可按 全部 / 错误 / 崩溃 / 失败 筛选，可复制导出", "打开", new View.OnClickListener() {
            public void onClick(View v) {
                logPage();
            }
        }));
        body.addView(actRow("最近变更", "谁在什么时候改了什么（分组、配置恢复等）", "打开", new View.OnClickListener() {
            public void onClick(View v) {
                changePage();
            }
        }));
        body.addView(actRow("应用升级", "比对容器版本和本机版本，可覆盖更新", "比对", new View.OnClickListener() {
            public void onClick(View v) {
                updatePage();
            }
        }));
        body.addView(actRow("环境自检", "查 su / Magisk / Xposed 痕迹，只诊断不改系统", "检测", new View.OnClickListener() {
            public void onClick(View v) {
                envPage();
            }
        }));
        body.addView(actRow("模块日志", "每个被注入应用各一份，球不出来 / 注入失败先看这里", "打开", new View.OnClickListener() {
            public void onClick(View v) {
                modLogPage();
            }
        }));
        body.addView(actRow("注入失败汇总", "把所有被注入应用的失败点、失败步骤汇到一起看，不用一个个进面板", "查看", new View.OnClickListener() {
            public void onClick(View v) {
                badPage();
            }
        }));
        body.addView(actRow("注入自检", "悬浮球不出现、模块像是没生效时先看这里", "检查", new View.OnClickListener() {
            public void onClick(View v) {
                injPage();
            }
        }));
        body.addView(actRow("使用帮助", "显示 0 个、32 位装不上、特效没反应、模块不显示", "打开", new View.OnClickListener() {
            public void onClick(View v) {
                helpPage();
            }
        }));
        body.addView(actRow("一键反馈包", "设备信息 + 日志 + 配置打成 zip，可直接发给作者", "打包", new View.OnClickListener() {
            public void onClick(View v) {
                String m = exportSupport();
                dlg("反馈包", m, "发给作者", "知道了", new Runnable() {
                    public void run() {
                        shareSupport();
                    }
                });
            }
        }));
        body.addView(actRow("清空日志", "日志太长时清一下", "清空", new View.OnClickListener() {
            public void onClick(View v) {
                clearLog();
                toast("已清空");
            }
        }));

    }

    static final String[] MODS = new String[]{"com.tyxy.ga", "com.tyxy.fx", "com.tyxy.tmod"};
    static final String[] MODN = new String[]{"辅助模块", "触控特效", "翻译模块"};

    ArrayList<String> scopePkgs(String mp) {
        ArrayList<String> out = new ArrayList<String>();
        String cur = sp.getString("sc_" + mp, "");
        if ("*".equals(cur)) {
            ArrayList<Integer> us = Bb.users();
            for (int i = 0; i < us.size(); i++) {
                ArrayList<String[]> li = apps(us.get(i).intValue());
                for (int j = 0; j < li.size(); j++) {
                    String p = li.get(j)[0];
                    if (!isBuiltin(p) && !out.contains(p)) {
                        out.add(p);
                    }
                }
            }
        } else if (cur.length() > 0 && !"none".equals(cur)) {
            String[] it = cur.split(",");
            for (int i = 0; i < it.length; i++) {
                String t = it[i].trim();
                if (t.length() > 0 && !out.contains(t)) {
                    out.add(t);
                }
            }
        }
        return out;
    }

    ArrayList<String> groupPkgs(String g) {
        ArrayList<String> out = new ArrayList<String>();
        ArrayList<Integer> us = Bb.users();
        for (int i = 0; i < us.size(); i++) {
            ArrayList<String[]> li = apps(us.get(i).intValue());
            for (int j = 0; j < li.size(); j++) {
                String p = li.get(j)[0];
                if (isBuiltin(p) || out.contains(p)) {
                    continue;
                }
                String pg = Grp.of(p);
                boolean hit;
                if (g.length() == 0) {
                    hit = true;
                } else if ("-".equals(g)) {
                    hit = pg.length() == 0;
                } else {
                    hit = g.equals(pg);
                }
                if (hit) {
                    out.add(p);
                }
            }
        }
        return out;
    }

    void tplPage() {
        openPage("作用域模板");
        final LinearLayout b = pageBody;
        b.addView(text("模板就是一份「哪些应用要注入」的名单：存一次，换机、新空间、换模块都能一键套上。文件在 LizardBox/tpl/，可以直接拷走给别人用。", SUB, 10));
        StringBuilder rule = new StringBuilder();
        for (int i = 0; i < MODS.length; i++) {
            if (rule.length() > 0) {
                rule.append(" · ");
            }
            String r = tplRule(MODS[i]);
            rule.append(MODN[i]).append("→").append(r.length() == 0 ? "跟随开关" : r);
        }
        b.addView(text("新装规则：" + rule, SUB, 10));
        b.addView(actRow("一致性巡检", "模板、分组、新装规则、三模块作用域对不上时，一页列出并一键修", "巡检", new View.OnClickListener() {
            public void onClick(View v) {
                patrolPage();
            }
        }));
        b.addView(actRow("作用域变更历史", "每次改写名单都留一条，能回滚到任意一条", "打开", new View.OnClickListener() {
            public void onClick(View v) {
                histPage();
            }
        }));
        String un = undoText();
        if (un.length() > 0) {
            b.addView(actRow("撤销上次套用", un, "撤销", new View.OnClickListener() {
                public void onClick(View v) {
                    tplUndo();
                }
            }));
        }
        ArrayList<String> ns = Tpl.names();
        if (ns.size() == 0) {
            b.addView(text("还没有模板。下面两个按钮可以建：从当前模块作用域存，或者把某一组应用存成模板。", SUB, 11));
        } else {
            int dyn = 0;
            for (int i = 0; i < ns.size(); i++) {
                if (Tpl.isDynamic(ns.get(i))) {
                    dyn++;
                }
            }
            b.addView(text("共 " + ns.size() + " 个模板" + (dyn > 0 ? "（动态 " + dyn + " 个，跟着分组走）" : ""), SUB, 10));
            section("已有模板");
            for (int i = 0; i < ns.size(); i++) {
                final String nm = ns.get(i);
                String g = Tpl.grpOf(nm);
                String sub;
                if (g.length() == 0) {
                    sub = Tpl.count(nm) + " 个应用";
                } else if (Grp.list().contains(g)) {
                    sub = "动态 · 跟着分组「" + g + "」· 现在 " + Tpl.count(nm) + " 个";
                } else {
                    sub = "动态 · 分组「" + g + "」已经没了 · 用存的快照 " + Tpl.count(nm) + " 个";
                }
                b.addView(actRow(nm, sub, "套用", new View.OnClickListener() {
                    public void onClick(View v) {
                        tplMenu(nm);
                    }
                }));
            }
        }
        section("新建");
        b.addView(actRow("从模块当前作用域存为模板", "把辅助 / 特效 / 翻译现在的名单整份存下来", "保存", new View.OnClickListener() {
            public void onClick(View v) {
                tplFromScope();
            }
        }));
        b.addView(actRow("把某个分组存为模板", "某一组应用直接变成一份名单", "保存", new View.OnClickListener() {
            public void onClick(View v) {
                tplFromGroup();
            }
        }));
    }

    void tplFromScope() {
        pickSheet("从哪个模块的作用域生成模板", MODN, 0, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                final String mp = MODS[w];
                final ArrayList<String> pk = scopePkgs(mp);
                if (pk.isEmpty()) {
                    toast("这个模块现在一个应用都没勾，先生成不了");
                    return;
                }
                askText("模板名字", "比如：游戏注入名单", MODN[w] + "-" + pk.size(), new Tx() {
                    public void ok(String s) {
                        String nm = s == null ? "" : s.trim();
                        if (nm.length() == 0) {
                            return;
                        }
                        Tpl.save(nm, pk);
                        Audit.log("模板：存 " + nm + "（" + pk.size() + " 个，来自" + MODN[w] + "作用域）");
                        toast("已存成模板「" + nm + "」");
                        tplPage();
                    }
                });
            }
        });
    }

    void tplFromGroup() {
        final ArrayList<String> gs = Grp.list();
        ArrayList<String> items = new ArrayList<String>();
        items.add("全部应用");
        items.add("未分组");
        for (int i = 0; i < gs.size(); i++) {
            items.add(gs.get(i));
        }
        pickSheet("把哪一组存成模板", items.toArray(new String[0]), 0, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                final String g = w == 0 ? "" : (w == 1 ? "-" : gs.get(w - 2));
                final ArrayList<String> pk = groupPkgs(g);
                if (pk.isEmpty()) {
                    toast("这一组里没有应用");
                    return;
                }
                String def = w == 0 ? "全部应用" : (w == 1 ? "未分组" : gs.get(w - 2));
                final String def2 = def;
                final boolean canDyn = g.length() > 0;
                String[] kinds = canDyn
                        ? new String[]{"存成动态模板（分组变了它跟着变）", "存成固定快照（就现在这 " + pk.size() + " 个）"}
                        : new String[]{"存成固定快照（就现在这 " + pk.size() + " 个）"};
                new AlertDialog.Builder(Box.this).setTitle("这一组怎么存")
                        .setItems(kinds, new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d2, int w2) {
                                final boolean dyn = canDyn && w2 == 0;
                                askText("模板名字", dyn ? "比如：游戏组（跟着分组走）" : "比如：游戏注入名单", def2, new Tx() {
                                    public void ok(String s) {
                                        String nm = s == null ? "" : s.trim();
                                        if (nm.length() == 0) {
                                            return;
                                        }
                                        if (dyn) {
                                            Tpl.saveGrp(nm, g, pk);
                                            Audit.log("模板：存动态 " + nm + " → 分组「" + g + "」（现在 " + pk.size() + " 个）");
                                            toast("已存成动态模板「" + nm + "」，以后分组变动自动跟上");
                                        } else {
                                            Tpl.save(nm, pk);
                                            Audit.log("模板：存 " + nm + "（" + pk.size() + " 个，来自分组 " + (g.length() == 0 ? "全部" : g) + "）");
                                            toast("已存成模板「" + nm + "」");
                                        }
                                        tplPage();
                                    }
                                });
                            }
                        }).show();
            }
        });
    }

    void allMods(String pkg, int uid, boolean on) {
        int n = 0;
        for (int i = 0; i < MODS.length; i++) {
            if (hasPkg(scopePkgs(MODS[i]), pkg) == on) {
                continue;
            }
            scopeToggle(MODS[i], pkg, uid, on);
            n++;
        }
        if (n == 0) {
            toast(on ? "三个模块本来都有它" : "三个模块本来都没有它");
            return;
        }
        Audit.log("反查：" + (on ? "三个模块都加上 " : "三个模块都撤掉 ") + pkg + "（改 " + n + " 处）");
        toast((on ? "已加进 " : "已从 ") + n + " 个模块生效 · 重启容器应用生效");
    }

    void tplOf(final String pkg) {
        final ArrayList<String> l = Trail.tpls(pkg);
        if (l.isEmpty()) {
            err("这个应用在哪", pkg + "\n\n不在任何模板里。模板页可以新建一份，把它和其它应用一起存进去。");
            return;
        }
        String[] items = new String[l.size() + 1];
        for (int i = 0; i < l.size(); i++) {
            String nm = l.get(i);
            String g = Tpl.grpOf(nm);
            items[i] = nm + " · " + Tpl.count(nm) + " 个" + (g.length() == 0 ? "" : (Grp.list().contains(g) ? "（动态·组" + g + "）" : "（组" + g + "已没）"));
        }
        items[l.size()] = "取消";
        new AlertDialog.Builder(this).setTitle("包含这个应用的模板（" + l.size() + "）")
                .setItems(items, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dd, int w) {
                        if (w < l.size()) {
                            tplMenu(l.get(w));
                        }
                    }
                }).show();
    }

    void tplMenu(final String nm) {
        final int c = Tpl.count(nm);
        final String[] items = new String[]{"追加到辅助模块作用域", "追加到触控特效作用域", "追加到翻译模块作用域",
                "三个模块都追加", "用模板替换辅助模块作用域", "查看里面的包名", "诊断这个模板（逐个看生效没）",
                "复制一份（另起名）", "清理已卸载的包", "删掉这个模板", "取消"};
        String g0 = Tpl.grpOf(nm);
        new AlertDialog.Builder(this).setTitle(nm + " · " + c + " 个" + (g0.length() == 0 ? "" : " · 动态跟分组「" + g0 + "」"))
                .setItems(items, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (w <= 2) {
                    tplApply(nm, MODS[w], false);
                } else if (w == 3) {
                    for (int i = 0; i < MODS.length; i++) {
                        tplApply(nm, MODS[i], false);
                    }
                } else if (w == 4) {
                    tplApply(nm, MODS[0], true);
                } else if (w == 5) {
                    ArrayList<String> pk = Tpl.of(nm);
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < pk.size(); i++) {
                        sb.append(pk.get(i)).append('\n');
                    }
                    copyStr(sb.length() == 0 ? "（空）" : sb.toString());
                    err(nm, sb.length() == 0 ? "这个模板是空的。" : sb.toString() + "\n\n（已复制到剪贴板）");
                } else if (w == 6) {
                    ArrayList<String> pk = Tpl.of(nm);
                    if (pk.isEmpty()) {
                        toast("这个模板是空的，没得诊断");
                        return;
                    }
                    batchDiag(pk, "诊断 · 模板「" + nm + "」");
                } else if (w == 7) {
                    tplCopy(nm);
                } else if (w == 8) {
                    tplPrune(nm);
                } else if (w == 9) {
                    Tpl.drop(nm);
                    Audit.log("模板：删 " + nm);
                    toast("已删掉模板「" + nm + "」");
                    tplPage();
                }
            }
        }).show();
    }

    void tplCopy(final String nm) {
        final EditText ed = new EditText(this);
        ed.setHint("新名字");
        ed.setText(nm + "-副本");
        new AlertDialog.Builder(this).setTitle("复制模板").setView(ed)
                .setPositiveButton("保存", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        String n2 = ed.getText().toString().trim();
                        if (n2.length() == 0) {
                            return;
                        }
                        Tpl.save(n2, Tpl.of(nm));
                        Audit.log("模板：复制 " + nm + " → " + n2);
                        toast("已复制成「" + n2 + "」");
                        tplPage();
                    }
                }).setNegativeButton("取消", null).show();
    }

    void tplPrune(final String nm) {
        final ArrayList<String> pk = Tpl.of(nm);
        if (pk.isEmpty()) {
            toast("模板是空的");
            return;
        }
        toast("正在检查已装情况");
        Perf.bg(new Runnable() {
            public void run() {
                java.util.LinkedHashSet<String> keep = new java.util.LinkedHashSet<String>();
                final ArrayList<String> gone = new ArrayList<String>();
                for (int i = 0; i < pk.size(); i++) {
                    String p = pk.get(i);
                    if (Bb.installed(p, 0)) {
                        keep.add(p);
                    } else {
                        gone.add(p);
                    }
                }
                final int gn = gone.size();
                if (gn > 0) {
                    Tpl.save(nm, new ArrayList<String>(keep));
                }
                final StringBuilder sb = new StringBuilder();
                for (int i = 0; i < gone.size() && i < 40; i++) {
                    sb.append(gone.get(i)).append('\n');
                }
                h.post(new Runnable() {
                    public void run() {
                        if (gn == 0) {
                            err(nm, "模板里 " + pk.size() + " 个包全都还装着，没东西要清。");
                            return;
                        }
                        Audit.log("模板：清已卸载 " + nm + " → 去掉 " + gn + " 个，剩 " + (pk.size() - gn));
                        err(nm, "已从模板里去掉 " + gn + " 个卸载的包，剩 " + (pk.size() - gn) + " 个。\n\n"
                                + (gn > 40 ? "（只列前 40 个）\n" : "") + sb.toString());
                        tplPage();
                    }
                });
            }
        });
    }

    String modName(String mp) {
        return mp.equals(MODS[0]) ? MODN[0] : (mp.equals(MODS[1]) ? MODN[1] : MODN[2]);
    }

    void scopeWrite(final String mp, final String val) {
        scopeWriteAct(mp, val, "");
    }

    void scopeWriteAct(final String mp, final String val, final String act) {
        String before = sp.getString("sc_" + mp, "");
        sp.edit().putString("sc_" + mp, val).commit();
        writeScope();
        try {
            Hist.rec(mp, act == null || act.length() == 0 ? "改作用域" : act, before, val);
        } catch (Throwable t) {
        }
    }

    void snapScope(final String mp) {
        String raw = sp.getString("sc_" + mp, "");
        Undo.push(mp, raw);
        Share.put("undoNm_" + mp, modName(mp));
    }

    String undoText() {
        StringBuilder sb = new StringBuilder();
        int deep = 0;
        for (int i = 0; i < MODS.length; i++) {
            int d = Undo.depth(MODS[i]);
            if (d == 0) {
                continue;
            }
            if (d > deep) {
                deep = d;
            }
            if (sb.length() > 0) {
                sb.append(" · ");
            }
            sb.append(MODN[i]).append(' ').append(Undo.age(Undo.at(MODS[i])));
        }
        return sb.length() == 0 ? "" : sb.toString() + "，可退 " + deep + " 步";
    }

    void tplUndo() {
        StringBuilder done = new StringBuilder();
        int left = 0;
        for (int i = 0; i < MODS.length; i++) {
            final String mp = MODS[i];
            String v = Undo.pop(mp);
            if (v == null) {
                continue;
            }
            if ("#".equals(v)) {
                v = "";
            }
            scopeWriteAct(mp, v, "撤销上一步");
            if (done.length() > 0) {
                done.append("、");
            }
            done.append(modName(mp));
            int d = Undo.depth(mp);
            if (d > left) {
                left = d;
            }
        }
        if (done.length() == 0) {
            toast("没有可撤销的套用");
            return;
        }
        Audit.log("模板：撤销上次套用 → " + done + (left > 0 ? "（还剩 " + left + " 步）" : ""));
        toast("已退回上一步（" + done + "）" + (left > 0 ? " · 还能再退 " + left + " 步" : " · 到头了") + " · 重启容器应用生效");
        writeScope();
        refresh();
        tplPage();
    }

    String tplRule(String mp) {
        return Share.get("tplRule_" + mp, "");
    }

    void setTplRule(String mp, String nm) {
        Share.put("tplRule_" + mp, nm == null ? "" : nm);
    }

    void tplRulePick(final String mp) {
        final ArrayList<String> ns = Tpl.names();
        ArrayList<String> it = new ArrayList<String>();
        it.add("不按模板（跟随上面的自动勾开关）");
        for (int i = 0; i < ns.size(); i++) {
            it.add("按模板：" + ns.get(i) + "（" + Tpl.count(ns.get(i)) + " 个）");
        }
        new AlertDialog.Builder(this).setTitle(modName(mp) + " · 新装应用按模板勾")
                .setItems(it.toArray(new String[0]), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        if (w == 0) {
                            setTplRule(mp, "");
                            toast("已改回：新装应用跟随自动勾开关");
                            scopePage(mp);
                            return;
                        }
                        final String nm = ns.get(w - 1);
                        setTplRule(mp, nm);
                        Audit.log("模板：新装规则 " + modName(mp) + " → " + nm);
                        new AlertDialog.Builder(Box.this).setTitle("规则已记下")
                                .setMessage("以后新装的应用，只有「" + nm + "」里的才自动进" + modName(mp) + "。\n\n要不要现在就把这份模板套用一次？")
                                .setPositiveButton("现在套用（追加）", new DialogInterface.OnClickListener() {
                                    public void onClick(DialogInterface d2, int w2) {
                                        tplApply(nm, mp, false);
                                    }
                                })
                                .setNeutralButton("替换着套用", new DialogInterface.OnClickListener() {
                                    public void onClick(DialogInterface d2, int w2) {
                                        tplApply(nm, mp, true);
                                    }
                                })
                                .setNegativeButton("先不套用", new DialogInterface.OnClickListener() {
                                    public void onClick(DialogInterface d2, int w2) {
                                        scopePage(mp);
                                    }
                                }).show();
                    }
                }).show();
    }

    static String tokensStr(java.util.Collection<String> c) {
        StringBuilder sb = new StringBuilder();
        for (java.util.Iterator<String> it = c.iterator(); it.hasNext(); ) {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(it.next());
        }
        return sb.length() == 0 ? "none" : sb.toString();
    }

    void tplApply(final String nm, final String mp, final boolean replace) {
        final ArrayList<String> pk = Tpl.of(nm);
        if (pk.isEmpty()) {
            toast("模板是空的");
            return;
        }
        ArrayList<String> cur = scopePkgs(mp);
        java.util.HashSet<String> curPk = new java.util.HashSet<String>();
        for (int i = 0; i < cur.size(); i++) {
            curPk.add(tokPkg(cur.get(i)));
        }
        ArrayList<String> add = new ArrayList<String>();
        for (int i = 0; i < pk.size(); i++) {
            String pp = tokPkg(pk.get(i));
            if (pp.length() > 0 && !curPk.contains(pp) && !add.contains(pp)) {
                add.add(pp);
            }
        }
        ArrayList<String> rem = new ArrayList<String>();
        if (replace) {
            for (int i = 0; i < cur.size(); i++) {
                String t = tokPkg(cur.get(i));
                if (t.length() > 0 && !pk.contains(t) && !rem.contains(t)) {
                    rem.add(t);
                }
            }
        }
        if (add.isEmpty() && rem.isEmpty()) {
            toast("作用域已经和模板一致，不用套");
            return;
        }
        tplPreview(nm, mp, replace, cur, add, rem);
    }

    void tplPreview(final String nm, final String mp, final boolean replace,
                    final ArrayList<String> cur, final ArrayList<String> add, final ArrayList<String> rem) {
        final int CAP = 120;
        final ArrayList<String> label = new ArrayList<String>();
        final ArrayList<String> kind = new ArrayList<String>();
        final ArrayList<String> name = new ArrayList<String>();
        final ArrayList<String> restAdd = new ArrayList<String>();
        final ArrayList<String> restRem = new ArrayList<String>();
        for (int i = 0; i < add.size(); i++) {
            if (label.size() >= CAP) {
                restAdd.add(add.get(i));
                continue;
            }
            label.add("＋ " + add.get(i));
            kind.add("a");
            name.add(add.get(i));
        }
        for (int i = 0; i < rem.size(); i++) {
            if (label.size() >= CAP) {
                restRem.add(rem.get(i));
                continue;
            }
            label.add("－ " + rem.get(i));
            kind.add("r");
            name.add(rem.get(i));
        }
        final int restN = restAdd.size() + restRem.size();
        final boolean[] ck = new boolean[label.size()];
        for (int i = 0; i < ck.length; i++) {
            ck[i] = true;
        }
        String title = (replace ? "替换前确认 · " : "套用前确认 · ") + modName(mp);
        String msg = "模板「" + nm + "」" + Tpl.count(nm) + " 个 · 当前 " + cur.size() + " 个。下面是要动的地方，不想要的可以取消勾选：";
        ScrollView sc = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14), dp(4), dp(14), dp(4));
        box.addView(text(msg, SUB, 10));
        if (restN > 0) {
            box.addView(text("下面只列前 " + CAP + " 项；还有 " + restN + " 项会照模板执行（不逐条列出）", SUB, 10));
        }
        for (int i = 0; i < label.size(); i++) {
            final int idx = i;
            final CheckBox cb = new CheckBox(this);
            cb.setText(label.get(i));
            cb.setTextSize(12);
            cb.setTextColor(TXT);
            cb.setChecked(true);
            cb.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
                public void onCheckedChanged(android.widget.CompoundButton b2, boolean on) {
                    ck[idx] = on;
                }
            });
            box.addView(cb);
        }
        sc.addView(box);
        new AlertDialog.Builder(this).setTitle(title)
                .setView(sc)
                .setPositiveButton("就这样套用", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        java.util.LinkedHashSet<String> out = new java.util.LinkedHashSet<String>();
                        java.util.HashSet<String> remSel = new java.util.HashSet<String>();
                        java.util.HashSet<String> addSel = new java.util.HashSet<String>();
                        for (int i = 0; i < ck.length; i++) {
                            if (!ck[i]) {
                                continue;
                            }
                            if ("a".equals(kind.get(i))) {
                                addSel.add(name.get(i));
                            } else {
                                remSel.add(name.get(i));
                            }
                        }
                        for (int i = 0; i < cur.size(); i++) {
                            String t = tokPkg(cur.get(i));
                            if (remSel.contains(t) || addSel.contains(t)) {
                                continue;
                            }
                            out.add(cur.get(i));
                        }
                        out.addAll(addSel);
                        out.addAll(restAdd);
                        applyTplResult(nm, mp, replace, new ArrayList<String>(out), addSel.size() + restAdd.size(), remSel.size() + restRem.size());
                    }
                })
                .setNegativeButton("取消", null).show();
    }

    void applyTplResult(final String nm, final String mp, final boolean replace,
                        final ArrayList<String> result, final int addN, final int remN) {
        snapScope(mp);
        Perf.bg(new Runnable() {
            public void run() {
                final String val = tokensStr(result);
                h.post(new Runnable() {
                    public void run() {
                        try {
                            scopeWriteAct(mp, val, "模板 " + nm);
                            String mn = modName(mp);
                            Audit.log("模板：套用 " + nm + " → " + mn + "（" + (replace ? "替换" : "追加")
                                    + "，新增 " + addN + " · 移出 " + remN + "）");
                            toast((replace ? "已用模板替换" : "已追加到") + mn + " · 加 " + addN + " 减 " + remN + " · 重启容器应用生效");
                            refresh();
                            tplPage();
                        } catch (Throwable t) {
                            toast("套用失败：" + t);
                        }
                    }
                });
            }
        });
    }

    void changePage() {
        openPage("最近变更");
        final LinearLayout b = pageBody;
        b.addView(text("记录分组、批量分组、配置恢复这些动作，出问题时先看这里刚才动了什么。文件：LizardBox/change.log", SUB, 10));
        final TextView tv = text("", TXT, 11);
        tv.setTextIsSelectable(true);
        tv.setPadding(0, dp(8), 0, dp(8));
        b.addView(tv);
        final ArrayList<String> ls = Audit.tail(200);
        final StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ls.size(); i++) {
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(ls.get(i));
        }
        tv.setText(sb.length() == 0 ? "还没有记录。改过分组、恢复过配置之后这里就会有。" : sb.toString());
        b.addView(actRow("复制全部", "把上面的记录整段复制出来", "复制", new View.OnClickListener() {
            public void onClick(View v) {
                copyStr(sb.length() == 0 ? "还没有记录" : sb.toString());
                toast("已复制");
            }
        }));
        b.addView(actRow("清空记录", "只清这个文件，不影响分组本身", "清空", new View.OnClickListener() {
            public void onClick(View v) {
                Audit.clear();
                tv.setText("已清空。");
                toast("已清空");
            }
        }));
    }

    static final String SITE = "nobady.bbroot.com";
    static final String MAIL = "tyxypoor@outlook.com";

    void openUrl(String u) {
        try {
            Intent it = new Intent(Intent.ACTION_VIEW);
            it.setData(Uri.parse(u));
            startActivity(it);
        } catch (Throwable t) {
            copyStr(u);
            toast("这台设备没有可用浏览器，地址已复制");
        }
    }

    void openMail(String m) {
        try {
            Intent it = new Intent(Intent.ACTION_SENDTO);
            it.setData(Uri.parse("mailto:" + m));
            it.putExtra(Intent.EXTRA_SUBJECT, "蜥蜴免root修改器 反馈 " + verName());
            startActivity(it);
        } catch (Throwable t) {
            copyStr(m);
            toast("没有可用邮箱应用，地址已复制");
        }
    }

    void copyStr(String s) {
        try {
            android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(android.content.ClipData.newPlainText("t", s));
        } catch (Throwable t) {
        }
    }

    void settingsAbout() {
        LinearLayout body = bodies[2];
        secBody = body;
        body.removeAllViews();
        pageHead(body, "关于", "版本、免责、原始界面、须知");
        section("关于");
        body.addView(actRow("关于本软件", "作者 田园蜥蜴 · 版本 " + verName() + " · 功能与免责", "查看", new View.OnClickListener() {
            public void onClick(View v) {
                aboutPage();
            }
        }));
        body.addView(actRow("BlackBox 原始界面", "回到基底自带的管理页（高级用户用）", "进入", new View.OnClickListener() {
            public void onClick(View v) {
                openRaw();
            }
        }));
        body.addView(actRow("使用须知", "首次进入的那份须知，可以再看一次", "查看", new View.OnClickListener() {
            public void onClick(View v) {
                showNotice();
            }
        }));
        section("找作者");
        body.addView(actRow("官方网站", SITE + " · 版本更新、使用说明、常见问题", "打开", new View.OnClickListener() {
            public void onClick(View v) {
                openUrl("http://" + SITE);
            }
        }));
        body.addView(actRow("联系邮箱", MAIL + " · 问题反馈、崩溃日志、建议", "写信", new View.OnClickListener() {
            public void onClick(View v) {
                openMail(MAIL);
            }
        }));
        body.addView(text("适配 Android 7-14；32 位应用走 32 容器（已隐藏桌面图标）；分卷包进不了容器。", SUB, 10));
    }

    String fxMsName(int v) {
        if (v <= 300) {
            return "很快 " + v + "ms";
        }
        if (v <= 480) {
            return "标准 " + v + "ms";
        }
        if (v <= 700) {
            return "舒缓 " + v + "ms";
        }
        return "很慢 " + v + "ms";
    }


    void shareWatch() {
        try {
            Share.watch(new Runnable() {
                public void run() {
                    h.post(new Runnable() {
                        public void run() {
                            try {
                                onShareChanged();
                            } catch (Throwable t) {
                            }
                        }
                    });
                }
            });
        } catch (Throwable t) {
        }
    }

    void onShareChanged() {
        try {
            String sa = Share.get("ac", "");
            if (sa.length() > 0) {
                int ta = Integer.parseInt(sa);
                int tb = ac2;
                try {
                    tb = Integer.parseInt(Share.get("ac2", String.valueOf(ac2)));
                } catch (Throwable t) {
                }
                if (ta != ac || tb != ac2) {
                    ac = ta;
                    ac2 = tb;
                    acl = mix(ac, 0xFFFFFFFF, 0.45f);
                    themeColors();
                    sp.edit().putInt("ac", ac).putInt("ac2", ac2).putInt("acl", acl).commit();
                    try {
                        headBox.setBackground(grad(mix(ac, 0xFF123027, 0.18f), CARD, 20));
                        fab.setBackground(grad(ac, ac2, 22));
                        renderSettings();
                    } catch (Throwable t) {
                    }
                }
            }
        } catch (Throwable t) {
        }
        try {
            String hp = Share.get("lk_p", "");
            String hw = Share.get("lk_w", "");
            String cur = sp.getString(Lock.K_ASH, "");
            if (!hp.equals(cur)) {
                sp.edit().putString(Lock.K_ASH, hp).putString(Lock.K_WSH, hw).commit();
                Bb32.setPwd(this, hp);
            }
        } catch (Throwable t) {
        }
        try {
            readScope();
        } catch (Throwable t) {
        }
    }

    void readScope() {
        File f = Share.scope();
        if (!f.isFile()) {
            return;
        }
        String txt = "";
        try {
            txt = Io.readTextAll(f, 262144);
        } catch (Throwable t) {
            return;
        }
        android.content.SharedPreferences.Editor e = sp.edit();
        String[] ls = txt.split("\n");
        boolean changed = false;
        for (int i = 0; i < ls.length; i++) {
            String t = ls[i].trim();
            int p = t.indexOf('=');
            if (p <= 0) {
                continue;
            }
            String mk = t.substring(0, p).trim();
            String mv = t.substring(p + 1).trim();
            String old = sp.getString("sc_" + mk, "");
            if (!mv.equals(old)) {
                e.putString("sc_" + mk, mv);
                changed = true;
            }
        }
        if (changed) {
            e.commit();
            try {
                renderSettings();
            } catch (Throwable t) {
            }
        }
    }

    void themeColors() {
        BG = mix(ac, 0xFF05090C, 0.05f);
        CARD = mix(ac, 0xFF101920, 0.11f);
        CARD2 = mix(ac, 0xFF15212A, 0.13f);
        SUB = mix(ac, 0xFFFFFFFF, 0.56f);
        TXT = mix(ac, 0xFFFFFFFF, 0.14f);
        acl = mix(ac, 0xFFFFFFFF, 0.50f);
    }

    static double lin(int c) {
        double v = c / 255.0;
        return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }

    static double lum(int c) {
        return 0.2126 * lin((c >> 16) & 255) + 0.7152 * lin((c >> 8) & 255) + 0.0722 * lin(c & 255);
    }

    static double ratio(int x, int y) {
        double la = lum(x);
        double lb = lum(y);
        double hi = la > lb ? la : lb;
        double lo = la > lb ? lb : la;
        return (hi + 0.05) / (lo + 0.05);
    }

    static int onColor(int bg) {
        return ratio(0xFFFFFFFF, bg) >= ratio(0xFF06231B, bg) ? 0xFFFFFFFF : 0xFF06231B;
    }

    int onAcc() {
        int mid = mix(ac, ac2, 0.5f);
        return onColor(mid);
    }

    int mix(int a, int b, float k) {
        int r = (int) (Color.red(a) * k + Color.red(b) * (1 - k));
        int g = (int) (Color.green(a) * k + Color.green(b) * (1 - k));
        int bl = (int) (Color.blue(a) * k + Color.blue(b) * (1 - k));
        return Color.rgb(r, g, bl);
    }

    String importSize() {
        try {
            long n = 0;
            File[] fs = privDir().listFiles();
            if (fs != null) {
                for (int i = 0; i < fs.length; i++) {
                    n += fs[i].length();
                }
            }
            return "私有目录 " + (n / 1024 / 1024) + " MB，可删掉没在用的包";
        } catch (Throwable t) {
            return "算不出来";
        }
    }

    void cleanCache() {
        Perf.bg(new Runnable() {
            public void run() {
                int del = 0;
                long freed = 0;
                try {
                    loadBoxed();
                    File[] fs = privDir().listFiles();
                    if (fs != null) {
                        for (int i = 0; i < fs.length; i++) {
                            String n = fs[i].getName();
                            if (!n.endsWith(".apk")) {
                                continue;
                            }
                            String pkg = n.substring(0, n.length() - 4);
                            if (!boxed.contains(pkg)) {
                                freed += fs[i].length();
                                if (fs[i].delete()) {
                                    del++;
                                }
                            }
                        }
                    }
                    File[] cs = getCacheDir().listFiles();
                    if (cs != null) {
                        for (int i = 0; i < cs.length; i++) {
                            if (cs[i].isFile()) {
                                cs[i].delete();
                            }
                        }
                    }
                } catch (Throwable t) {
                }
                final int d = del;
                final long f = freed;
                h.post(new Runnable() {
                    public void run() {
                        toast("清掉 " + d + " 个没用的包，" + (f / 1024 / 1024) + " MB");
                        if (tab == 2) {
                            renderSettings();
                        }
                    }
                });
            }
        });
    }

    String themeName() {
        int c = sp.getInt("ac", ACC);
        if (c == 0xFF4EA8FF) {
            return "天蓝";
        }
        if (c == 0xFF9B7BFF) {
            return "紫";
        }
        if (c == 0xFFFFA23A) {
            return "橙";
        }
        if (c == 0xFFFF6E9C) {
            return "粉";
        }
        return "青绿";
    }

    String fxName(int n) {
        if (n == 1) {
            return "涟漪（轻）";
        }
        if (n == 3) {
            return "双环（强）";
        }
        return "涟漪 + 拖尾（中）";
    }

    String hueName(int h) {
        if (h == 200) {
            return "天蓝";
        }
        if (h == 275) {
            return "紫";
        }
        if (h == 30) {
            return "橙";
        }
        if (h == 330) {
            return "粉";
        }
        return "青绿";
    }

    void selfCheck() {
        StringBuilder b = new StringBuilder();
        b.append("内核：").append(coreOk() ? "已就绪" : "没起来").append('\n');
        b.append("空间数：").append(Bb.users().size()).append('\n');
        int n0 = apps(0).size();
        b.append("主空间应用：").append(n0).append(n0 == 0 ? "（空，或安装还没落盘）" : "").append('\n');
        b.append("本进程：").append(is64() ? "64 位" : "32 位").append('\n');
        b.append("32 内核：").append(kernel32() ? "已安装" : "未安装").append('\n');
        b.append("未知来源：").append(canInstall() ? "已允许" : "未允许").append('\n');
        boolean st = false;
        try {
            st = checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE") == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
        }
        b.append("存储权限：").append(st ? "已给" : "没给").append('\n');
        File v = Vfs.extRoot(this);
        b.append("虚拟存储：").append(v.exists() ? "在" : "没建").append(' ').append(v.getAbsolutePath()).append('\n');
        b.append("fx 配置：").append(fxCfgState()).append('\n');
        b.append("辅助模块：").append(sp.getBoolean("fzDone", false) ? "已装" : "待装").append('\n');
        b.append("容器内模块：辅助 ").append(modVCName("com.tyxy.ga")).append(" / 特效 ").append(modVCName("com.tyxy.fx"))
                .append(" / 翻译 ").append(modVCName("com.tyxy.tmod")).append('\n');
        b.append("包内模块：辅助 v").append(modVer("fz.apk")).append(" / 特效 v").append(modVer("fx.apk"))
                .append(" / 翻译 v").append(modVer("tr.apk")).append('\n');
        b.append("32 容器：").append(int32Have() < 0 ? "没装" : (kernel32NeedUp() ? "要更新（机上 " + int32Have() + " / 包内 " + int32Want() + "）" : "新版正常")).append('\n');
        b.append("常驻守护：").append(Guard.on(this) ? (Guard.running ? "通知常驻中" : "已开，没跑起来") : "关").append('\n');
        b.append("三模块作用域：").append(alignText()).append('\n');
        b.append("作用域历史：").append(Hist.list().size()).append(" 条（LizardBox/hist）").append('\n');
        b.append("通知权限：").append(notiOk() ? "已给" : "没给（通知看不到）").append('\n');
        b.append("电池白名单：").append(battOk() ? "在" : "不在（息屏容易被清）").append('\n');
        String gw0 = Guard.why();
        if (gw0.length() > 0) {
            b.append("守护上次失败：").append(gw0).append('\n');
        }
        File[] gdl = modLogDirs();
        b.append("注入日志目录：").append(gdl.length).append(" 个").append('\n');
        for (int i = 0; i < gdl.length && i < 3; i++) {
            long bt = ballBeat(gdl[i]);
            b.append("  ").append(gdl[i].getName()).append(" 球心跳：")
                    .append(bt <= 0 ? "无" : ((System.currentTimeMillis() - bt) / 1000L) + " 秒前").append('\n');
        }
        b.append("隐藏Root/XP/守护：").append(swGet("HideRoot") ? "1" : "0").append(swGet("HideXposed") ? "1" : "0").append(swGet("DaemonEnable") ? "1" : "0").append('\n');
        log("selfcheck\n" + b);
        dlg("体检", b.toString(), "立即刷新", "知道了", new Runnable() {
            public void run() {
                refreshAll();
            }
        });
    }

    String alignText() {
        java.util.LinkedHashSet<String>[] ss = new java.util.LinkedHashSet[3];
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 3; i++) {
            ss[i] = scopeSet(MODS[i]);
            if (i > 0) {
                sb.append(" / ");
            }
            sb.append(MODN[i].replace("模块", "")).append(' ').append(ss[i].size());
        }
        java.util.LinkedHashSet<String> uni = new java.util.LinkedHashSet<String>();
        for (int i = 0; i < 3; i++) {
            uni.addAll(ss[i]);
        }
        int inter = 0;
        java.util.Iterator<String> it = ss[0].iterator();
        while (it.hasNext()) {
            String t = it.next();
            String p = tokPkg(t);
            boolean all = true;
            for (int i = 1; i < 3; i++) {
                if (!hasPkg(ss[i], p)) {
                    all = false;
                    break;
                }
            }
            if (all) {
                inter++;
            }
        }
        boolean same = uni.size() == inter && inter == ss[0].size() && ss[1].size() == inter && ss[2].size() == inter;
        sb.append(same ? "（一致）" : "（不一致 · 并集 " + uni.size() + " / 交集 " + inter + "，去「作用域对齐」处理）");
        return sb.toString();
    }

    String fxCfgState() {
        try {
            File f = new File(new File(Vfs.extRoot(this), "0"), "tyxy_fx.pack");
            if (f.exists() && f.length() > 2) {
                return "已写 " + f.length() + " 字节";
            }
            return "没找到 " + f.getAbsolutePath();
        } catch (Throwable t) {
            return "读不到";
        }
    }

    boolean is64() {
        try {
            if (Build.VERSION.SDK_INT >= 23) {
                return android.os.Process.is64Bit();
            }
        } catch (Throwable t) {
        }
        try {
            return System.getProperty("os.arch", "").contains("64");
        } catch (Throwable t) {
            return false;
        }
    }

    void open(String pkg, int user) {
        if (!Bb.launch(pkg, user)) {
            toast("打不开 " + pkg);
            return;
        }
        try {
            String r = sp.getString("recent", "");
            String one = "[" + pkg + "|" + user + "]";
            r = r.replace(one, "");
            r = one + r;
            String[] ps = r.split("\\]\\[");
            StringBuilder sb = new StringBuilder();
            int n = 0;
            for (int i = 0; i < ps.length && n < 5; i++) {
                String v = ps[i].replace("[", "").replace("]", "");
                if (v.indexOf("|") < 0) {
                    continue;
                }
                sb.append("[").append(v).append("]");
                n++;
            }
            sp.edit().putString("recent", sb.toString()).commit();
        } catch (Throwable t) {
        }
    }

    ArrayList<String[]> recentList() {
        ArrayList<String[]> out = new ArrayList<String[]>();
        try {
            String r = sp.getString("recent", "");
            if (r.length() < 5) {
                return out;
            }
            String[] ps = r.split("\\]\\[");
            for (int i = 0; i < ps.length && out.size() < 6; i++) {
                String v = ps[i].replace("[", "").replace("]", "");
                int k = v.indexOf("|");
                if (k <= 0) {
                    continue;
                }
                String pkg = v.substring(0, k);
                int uid;
                try {
                    uid = Integer.parseInt(v.substring(k + 1));
                } catch (Throwable t) {
                    continue;
                }
                if (!Bb.installed(pkg, uid)) {
                    continue;
                }
                if (isBuiltin(pkg)) {
                    continue;
                }
                out.add(new String[]{pkg, labelOfPkg(pkg), String.valueOf(uid)});
            }
        } catch (Throwable t) {
        }
        return out;
    }

    void menu(final String pkg, final String label, final int user) {
        final boolean fav = sp.getString("fav", "").indexOf("[" + pkg + "]") >= 0;
        final String[] items = new String[]{"打开", "多开一份到新空间", fav ? "取消置顶" : "置顶到最上面",
                "创建桌面快捷方式", "设分组", "清空这个空间的数据", "强制停止", "导出 APK", "应用信息", "卸载这个空间里的", "迁移到别的空间", "取消"};
        new AlertDialog.Builder(this).setTitle(label).setItems(items, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                d.dismiss();
                if (w == 0) {
                    open(pkg, user);
                } else if (w == 1) {
                    doFork(pkg);
                } else if (w == 2) {
                    String f = sp.getString("fav", "");
                    if (fav) {
                        f = f.replace("[" + pkg + "]", "");
                    } else {
                        f = f + "[" + pkg + "]";
                    }
                    sp.edit().putString("fav", f).commit();
                    renderContainer();
                } else if (w == 3) {
                    shortcut(pkg, label, user);
                } else if (w == 4) {
                    groupPick(pkg, label);
                } else if (w == 5) {
                    boolean ok = Bb.clear(pkg, user);
                    toast(ok ? "已清空 " + spaceName(user) + " 的数据" : "清空失败");
                    log("clear " + pkg + " u=" + user + " ok=" + ok);
                } else if (w == 6) {
                    boolean ok = Bb.stop(pkg, user);
                    toast(ok ? "已停止" : "停止失败");
                } else if (w == 7) {
                    exportApk(pkg);
                } else if (w == 8) {
                    detail(pkg, label, user);
                } else if (w == 9) {
                    Bb.uninstall(pkg, user);
                    dropApps();
                    h.postDelayed(new Runnable() {
                        public void run() {
                            renderContainer();
                            refresh();
                        }
                    }, 400);
                } else if (w == 10) {
                    migrate(pkg, label, user);
                }
            }
        }).show();
    }

    int nextUser(String pkg) {
        int n = 1;
        while (Bb.installed(pkg, n) && n < 9) {
            n++;
        }
        return n;
    }

    File apkFor(String pkg) {
        if (isBuiltin(pkg)) {
            return moduleFile(pkg);
        }
        File f = privApk(pkg);
        if (f.exists() && f.length() > 1024) {
            return f;
        }
        File bk = new File(new File(Environment.getExternalStorageDirectory(), "LizardBox/bridge"), pkg + ".apk");
        if (bk.exists() && bk.length() > 1024) {
            return bk;
        }
        try {
            File pb = new File(pubDir(), pkg + ".apk");
            if (pb.exists() && pb.length() > 1024) {
                return pb;
            }
        } catch (Throwable t) {
        }
        try {
            String vp = Bb.apkPath(pkg);
            if (vp != null && vp.length() > 0) {
                File v = new File(vp);
                if (v.exists() && v.length() > 1024) {
                    return v;
                }
            }
        } catch (Throwable t) {
        }
        try {
            android.content.pm.ApplicationInfo ai = getPackageManager().getApplicationInfo(pkg, 0);
            if (ai != null && ai.sourceDir != null) {
                File h = new File(ai.sourceDir);
                if (h.exists() && h.length() > 1024) {
                    return h;
                }
            }
        } catch (Throwable t) {
        }
        return f;
    }

    void doFork(final String pkg) {
        final File apk = apkFor(pkg);
        if (!apk.exists()) {
            err("找不到安装包", "这个应用是从旧版本直接装进容器的，本机没留安装包。\n先在「导入」里重新导一次同一个 APK，再点多开；或者先用「导出 APK」把这个应用的安装包拿出来。");
            return;
        }
        final int user = nextUser(pkg);
        if (user > 8) {
            err("空间满了", "这个应用已经多开到第 9 个空间了。");
            return;
        }
        say("正在多开 " + pkg + " → " + spaceName(user));
        Perf.bg(new Runnable() {
            public void run() {
                final String r = Bb.install(apk, user);
                log("fork " + pkg + " u=" + user + " -> " + r);
                h.post(new Runnable() {
                    public void run() {
                        toast("ok".equals(r) ? "已多开一份到 " + spaceName(user) : r);
                        if (tab == 0) {
                            renderContainer();
                        }
                        refresh();
                    }
                });
            }
        });
    }

    void shortcut(String pkg, String label, int user) {
        if (Build.VERSION.SDK_INT < 26) {
            toast("系统版本太低，不支持固定快捷方式");
            return;
        }
        try {
            ShortcutManager sm = (ShortcutManager) getSystemService(SHORTCUT_SERVICE);
            if (sm == null || !sm.isRequestPinShortcutSupported()) {
                toast("这个桌面不支持固定快捷方式");
                return;
            }
            Intent i = new Intent(this, Box.class);
            i.setAction("com.tyxy.box.OPEN");
            i.putExtra("pkg", pkg);
            i.putExtra("user", user);
            int rid = getResources().getIdentifier("ic_launcher", "mipmap", getPackageName());
            Bitmap bm = rid != 0 ? null : toBitmap(iconOf(pkg));
            Icon ic = rid != 0 ? Icon.createWithResource(this, rid) : Icon.createWithBitmap(bm);
            ShortcutInfo info = new ShortcutInfo.Builder(this, "bb_" + user + "_" + pkg.replace('.', '_'))
                    .setShortLabel(label)
                    .setLongLabel(label + " · " + spaceName(user))
                    .setIcon(ic)
                    .setIntent(i)
                    .build();
            sm.requestPinShortcut(info, null);
            toast("已请求添加到桌面");
            log("shortcut pin " + pkg);
        } catch (Throwable t) {
            log("shortcut fail " + t);
            toast("创建快捷方式失败：" + t);
        }
    }

    Bitmap toBitmap(Drawable d) {
        try {
            int s = Math.max(1, dp(108));
            Bitmap b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(b);
            d.setBounds(0, 0, s, s);
            d.draw(c);
            return b;
        } catch (Throwable t) {
            return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888);
        }
    }

    void info(String pkg, String label, int user) {
        StringBuilder b = new StringBuilder();
        b.append("包名：").append(pkg).append('\n');
        b.append("名称：").append(label).append('\n');
        b.append("空间：").append(spaceName(user)).append('\n');
        File f = privApk(pkg);
        b.append("安装包：").append(f.exists() ? f.getAbsolutePath() : "不在私有目录").append('\n');
        if (f.exists()) {
            b.append("大小：").append(f.length() / 1024 / 1024).append(" MB\n");
            int ab = abi(f);
            b.append("架构：").append(ab == 2 ? "含 64 位" : (ab == 1 ? "32 位" : "纯 Java"));
        }
        new AlertDialog.Builder(this).setTitle("应用信息").setMessage(b.toString()).setPositiveButton("知道了", null).show();
    }

    void exportApk(String pkg) {
        File src = apkFor(pkg);
        if (!src.exists()) {
            toast("找不到这个包：" + pkg + "\n内置模块用「导出内置包」；普通应用在「导入」里重新导一次同一个 APK");
            return;
        }
        File d = new File(Environment.getExternalStorageDirectory(), "LizardBox/export");
        if (!d.exists()) {
            d.mkdirs();
        }
        File dst = new File(d, pkg + ".apk");
        try {
            copy(src, dst);
            err("已导出", dst.getAbsolutePath());
        } catch (Throwable t) {
            err("导出失败", String.valueOf(t));
        }
    }

    void copy(File a, File b) throws Exception {
        if (!Io.copyFile(a, b)) {
            throw new Exception("copy fail");
        }
    }

    void newSpace() {
        final int next = Bb.users().size();
        if (next > 8) {
            err("空间满了", "最多 9 个空间。要新建先删一个不用的。");
            return;
        }
        Perf.bg(new Runnable() {
            public void run() {
                final boolean ok = Bb.mkUser(next);
                h.post(new Runnable() {
                    public void run() {
                        log("new space " + next + " ok=" + ok);
                        toast(ok ? "已建 " + spaceName(next) : "建空间失败，日志里有记录");
                        if (tab == 0) {
                            renderContainer();
                        }
                        refresh();
                    }
                });
            }
        });
    }

    void delSpace(final int uid) {
        new AlertDialog.Builder(this).setTitle("删除 " + spaceName(uid))
                .setMessage("这个空间里的应用和它们的数据会一起删掉，其它空间不受影响。")
                .setPositiveButton("删除", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        final boolean ok = Bb.delUser(uid);
                        log("del space " + uid + " ok=" + ok);
                        toast(ok ? "已删除" : "删除失败，先把里面的应用卸掉再试");
                        h.postDelayed(new Runnable() {
                            public void run() {
                                renderContainer();
                                refresh();
                            }
                        }, 400);
                    }
                })
                .setNegativeButton("取消", null).show();
    }

    void chooseSpace(final File apkFile, final String pkg, final String label) {
        final ArrayList<Integer> us = Bb.users();
        String[] items = new String[us.size()];
        for (int i = 0; i < us.size(); i++) {
            int id = us.get(i).intValue();
            items[i] = spaceName(id) + "　0" + id + (Bb.installed(pkg, id) ? "　已装" : "");
        }
        new AlertDialog.Builder(this).setTitle(Bb.installed(pkg, 0) ? "装到哪个空间（主空间已有，可多开）" : "装到哪个空间")
                .setItems(items, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        d.dismiss();
                        importLocal(apkFile, pkg, label, us.get(w).intValue());
                    }
                }).show();
    }

    void pick(boolean multi) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        if (multi) {
            i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        }
        try {
            startActivityForResult(i, multi ? 8 : 7);
            return;
        } catch (Throwable t) {
            log("OPEN_DOCUMENT fail " + t);
        }
        try {
            Intent i2 = new Intent(Intent.ACTION_GET_CONTENT);
            i2.setType("*/*");
            if (multi) {
                i2.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
            }
            startActivityForResult(i2, multi ? 8 : 7);
        } catch (Throwable t) {
            err("没有文件选择器", "系统里没有能选文件的应用，装一个文件管理器再试。");
        }
    }

    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == 77) {
            if (res == RESULT_OK && data != null && locTarget != null) {
                double la = data.getDoubleExtra("lat", 0);
                double ln = data.getDoubleExtra("lng", 0);
                saveLoc(locTarget, la, ln);
            }
            return;
        }
        if (req == 22) {
            if (res == RESULT_OK && data != null && data.getData() != null) {
                installModule(data.getData());
            }
            return;
        }
        if ((req != 7 && req != 8) || res != RESULT_OK || data == null) {
            return;
        }
        ArrayList<Uri> uris = new ArrayList<Uri>();
        try {
            if (data.getClipData() != null) {
                for (int i = 0; i < data.getClipData().getItemCount(); i++) {
                    uris.add(data.getClipData().getItemAt(i).getUri());
                }
            } else if (data.getData() != null) {
                uris.add(data.getData());
            }
        } catch (Throwable t) {
        }
        if (uris.isEmpty()) {
            toast("没选到文件");
            return;
        }
        final ArrayList<File> files = new ArrayList<File>();
        for (int i = 0; i < uris.size(); i++) {
            File tmp = new File(getCacheDir(), "in_" + i + ".apk");
            try {
                InputStream in = getContentResolver().openInputStream(uris.get(i));
                FileOutputStream o = new FileOutputStream(tmp);
                if (Io.copy(in, o)) {
                    files.add(tmp);
                }
            } catch (Throwable t) {
                log("read uri fail " + t);
            }
        }
        if (files.isEmpty()) {
            toast("读不到这些文件");
            return;
        }
        if (files.size() == 1) {
            install(files.get(0), null, null, 0);
        } else {
            batch(files);
        }
    }

    void batch(final ArrayList<File> files) {
        say("批量导入 " + files.size() + " 个包");
        Perf.bg(new Runnable() {
            public void run() {
                int ok = 0;
                for (int i = 0; i < files.size(); i++) {
                    final int ii = i;
                    h.post(new Runnable() {
                        public void run() {
                            headSub.setText("正在装 " + (ii + 1) + "/" + files.size());
                        }
                    });
                    String r = installSync(files.get(i), null, null, 0);
                    log("batch " + i + " " + r);
                    if ("ok".equals(r)) {
                        ok++;
                    }
                }
                final int o = ok;
                h.post(new Runnable() {
                    public void run() {
                        toast("批量导入完成 " + o + "/" + files.size());
                        switchTab(0);
                    }
                });
            }
        });
    }

    int abi(File f) {
        ZipFile z = null;
        try {
            if (f == null || !f.exists()) {
                return 0;
            }
            z = new ZipFile(f);
            boolean a64 = false;
            boolean a32 = false;
            java.util.Enumeration<? extends ZipEntry> en = z.entries();
            while (en.hasMoreElements()) {
                String n = en.nextElement().getName();
                if (n.startsWith("lib/arm64")) {
                    a64 = true;
                } else if (n.startsWith("lib/armeabi")) {
                    a32 = true;
                }
            }
            if (a64) {
                return 2;
            }
            return a32 ? 1 : 0;
        } catch (Throwable t) {
            return 0;
        } finally {
            try {
                if (z != null) {
                    z.close();
                }
            } catch (Throwable t) {
            }
        }
    }

    void importLocal(final File src, final String pkg, final String label, final int user) {
        say("正在复制 " + label);
        Perf.bg(new Runnable() {
            public void run() {
                final File tmp = new File(getCacheDir(), "local.apk");
                try {
                    copy(src, tmp);
                } catch (Throwable t) {
                    h.post(new Runnable() {
                        public void run() {
                            toast("读不到这个应用，可能没权限");
                        }
                    });
                    return;
                }
                h.post(new Runnable() {
                    public void run() {
                        install(tmp, pkg, label, user);
                    }
                });
            }
        });
    }

    String installSync(File tmp, String hintPkg, String hintLabel, int user) {
        PackageManager pm = getPackageManager();
        PackageInfo pi = pm.getPackageArchiveInfo(tmp.getAbsolutePath(), PackageManager.GET_ACTIVITIES);
        if (pi == null) {
            return "这个 APK 读不出来";
        }
        String pkg = hintPkg != null ? hintPkg : pi.packageName;
        if (pkg == null || pkg.length() == 0) {
            return "读不到包名";
        }
        File keep = privApk(pkg);
        try {
            copy(tmp, keep);
        } catch (Throwable t) {
            return "复制失败 " + t;
        }
        try {
            copy(keep, new File(pubDir(), pkg + ".apk"));
        } catch (Throwable t) {
        }
        int ab = abi(keep);
        if (ab == 1 && is64()) {
            return "need32";
        }
        String r = Bb.install(keep, user);
        log("install " + pkg + " u=" + user + " abi=" + ab + " -> " + r);
        return r;
    }

    void install(final File tmp, String hintPkg, String hintLabel, final int user) {
        PackageManager pm = getPackageManager();
        PackageInfo pi = pm.getPackageArchiveInfo(tmp.getAbsolutePath(), PackageManager.GET_ACTIVITIES);
        if (pi == null) {
            err("这个 APK 读不出来", "包可能不完整，或者是分卷包里的一个分片。换一个完整的安装包再试。");
            return;
        }
        final String pkg = hintPkg != null ? hintPkg : pi.packageName;
        if (pkg == null || pkg.length() == 0) {
            err("读不到包名", "这个 APK 的结构不标准，换一个再试。");
            return;
        }
        String label = hintLabel;
        if (label == null) {
            ApplicationInfo ai = pi.applicationInfo;
            try {
                if (ai != null) {
                    ai.sourceDir = tmp.getAbsolutePath();
                    ai.publicSourceDir = tmp.getAbsolutePath();
                    label = String.valueOf(ai.loadLabel(pm));
                }
            } catch (Throwable t) {
            }
            if (label == null || label.length() == 0) {
                label = pkg;
            }
        }
        final String lb = label;
        int ab = abi(tmp);
        if (ab == 1 && is64()) {
            log("warn 32bit apk " + pkg);
            toast("注意：" + lb + " 只有 32 位 so，64 位容器里可能起不来");
        }
        if (Bb.isXp(tmp)) {
            log("xp detect " + pkg);
            toast("检测到这是 XP 模块，已自动装为模块");
            Perf.bg(new Runnable() {
                public void run() {
                    String r = Bb.module(tmp, pkg);
                    log("auto module " + pkg + " -> " + r);
                    h.post(new Runnable() {
                        public void run() {
                            dropApps();
                            if (tab == 0) {
                                renderContainer();
                            } else if (tab == 2) {
                                renderSettings();
                            }
                        }
                    });
                }
            });
            return;
        }
        final File keep = privApk(pkg);
        try {
            copy(tmp, keep);
        } catch (Throwable t) {
            err("复制安装包失败", String.valueOf(t));
            return;
        }
        try {
            copy(keep, new File(pubDir(), pkg + ".apk"));
        } catch (Throwable t) {
        }
        if (ab == 1 && is64()) {
            hand32(new File(pubDir(), pkg + ".apk"), pkg, lb);
            return;
        }
        say("正在装 " + lb + " → " + spaceName(user));
        Perf.bg(new Runnable() {
            public void run() {
                final String r = Bb.install(keep, user);
                log("install " + pkg + " u=" + user + " -> " + r);
                h.post(new Runnable() {
                    public void run() {
                        if ("ok".equals(r) || Bb.installed(pkg, user)) {
                            toast(lb + " 已装入");
                            iconCache.remove(pkg);
                            switchTab(0);
                        } else {
                            say("装包失败：" + r);
                            err("装不进容器", lb + "\n" + r + "\n\n再点一次重试；还是不行就把 设置 → 看日志 的内容发我。");
                        }
                    }
                });
            }
        });
    }

    void hand32(final File apk, final String pkg, final String label) {
        mark32(pkg, label);
        File share = new File(getFilesDir(), "b_" + pkg.replace('.', '_') + ".apk");
        try {
            copy(apk, share);
        } catch (Throwable t) {
            log("bridge copy fail " + t);
        }
        final Uri u = Uri.parse("content://com.tyxy.box.apk/" + share.getName());
        if (kernel32()) {
            if (kernel32Old()) {
                pending32 = new String[]{apk.getAbsolutePath(), pkg, label};
                dlg(kernel32NeedUp() ? "32 位容器要更新" : "32 位容器没响应", "装在机上的 32 位容器是 " + int32Have() + "，包内是 " + kernelVer() + "。\n版本旧就点「更新容器」；只是服务没响应就点「打开容器」进去一次（它会激活服务），回来再点那个应用。", "打开容器", "更新容器", new Runnable() {
                    public void run() {
                        open32();
                    }
                });
                return;
            }
            try {
                Intent i = new Intent();
                i.setClassName("top.niunaijun.blackboxa32", "com.tyxy.box32.K32");
                fxPut(i);
                i.setData(u);
                i.putExtra("priv", true);
                i.putExtra("path", share.getAbsolutePath());
                i.putExtra("pkg", pkg);
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                try {
                    grantUriPermission("top.niunaijun.blackboxa32", u, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (Throwable t) {
                }
                startActivity(i);
                say(label + " 是 32 位应用，已交给 32 位容器安装");
                mark32(pkg, label);
                b32cacheAt = 0;
                if (tab == 0) {
                    h.postDelayed(new Runnable() {
                        public void run() {
                            renderContainer();
                        }
                    }, 600);
                }
                return;
            } catch (Throwable t) {
                log("hand32 fail " + t);
            }
        }
        pending32 = new String[]{apk.getAbsolutePath(), pkg, label};
        dlg("这是 32 位应用", "64 位内核跑不了 32 位应用，得用内置的「32 位容器」来跑。\n点下面装一次，装完回来会自动把「" + label + "」送过去安装并启动。", "装 32 位容器", "先不装", new Runnable() {
            public void run() {
                installKernel();
            }
        });
    }

    int countHits() {
        int n = 0;
        try {
            ArrayList<Integer> us = Bb.users();
            for (int i = 0; i < us.size(); i++) {
                ArrayList<String[]> li = apps(us.get(i).intValue());
                for (int j = 0; j < li.size(); j++) {
                    String p = li.get(j)[0];
                    if (isBuiltin(p)) {
                        continue;
                    }
                    String lb = li.get(j)[1];
                    if (lb == null || lb.length() == 0) {
                        lb = labelOfPkg(p);
                    }
                    if (match(lb, p)) {
                        n++;
                    }
                }
            }
        } catch (Throwable t) {
        }
        String s0 = sp.getString("b32", "");
        int i2 = 0;
        while (i2 < s0.length()) {
            int a = s0.indexOf('[', i2);
            int z = s0.indexOf(']', a < 0 ? i2 : a);
            if (a < 0 || z < 0) {
                break;
            }
            String inner = s0.substring(a + 1, z);
            int q = inner.indexOf('|');
            String pkg = q > 0 ? inner.substring(0, q) : inner;
            String lb = q > 0 ? inner.substring(q + 1) : inner;
            if (match(lb, pkg)) {
                n++;
            }
            i2 = z + 1;
        }
        if (match("田园蜥蜴辅助", "com.tyxy.ga")) {
            n++;
        }
        if (match("田园蜥蜴触控特效", "com.tyxy.fx")) {
            n++;
        }
        return n;
    }

    ArrayList<String[]> b32cacheList;
    long b32cacheAt;

    ArrayList<String[]> b32list() {
        if (b32cacheList != null && System.currentTimeMillis() - b32cacheAt < 3000) {
            return b32cacheList;
        }
        ArrayList<String[]> out = new ArrayList<String[]>();
        if (kernel32() && Bb32.alive(this)) {
            ArrayList<String[]> real = Bb32.list(this);
            for (int i = 0; i < real.size(); i++) {
                String pkg = real.get(i)[0];
                if (isBuiltin(pkg)) {
                    continue;
                }
                String lb = real.get(i)[1];
                out.add(new String[]{pkg, lb == null || lb.length() == 0 ? labelOfPkg(pkg) : lb});
            }
        }
        if (!out.isEmpty() && kernel32() && Bb32.alive(this)) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < out.size(); i++) {
                sb.append('[').append(out.get(i)[0]).append('|').append(out.get(i)[1]).append(']');
            }
            sp.edit().putString("b32", sb.toString()).commit();
        }
        if (out.isEmpty() && !(kernel32() && Bb32.alive(this))) {
            String s0 = sp.getString("b32", "");
            int i = 0;
            while (i < s0.length()) {
                int x = s0.indexOf('[', i);
                int z = s0.indexOf(']', x < 0 ? i : x);
                if (x < 0 || z < 0) {
                    break;
                }
                String inner = s0.substring(x + 1, z);
                int q = inner.indexOf('|');
                String pkg = q > 0 ? inner.substring(0, q) : inner;
                String lb = q > 0 ? inner.substring(q + 1) : inner;
                out.add(new String[]{pkg, lb});
                i = z + 1;
            }
        }
        b32cacheList = out;
        b32cacheAt = System.currentTimeMillis();
        return out;
    }

    void b32Section(LinearLayout body, boolean searching) {
        ArrayList<String[]> all = b32list();
        ArrayList<String[]> list = new ArrayList<String[]>();
        for (int i = 0; i < all.size(); i++) {
            if (match(all.get(i)[1], all.get(i)[0])) {
                list.add(all.get(i));
            }
        }
        if (list.size() == 0) {
            return;
        }
        section("32 位应用 · 32 容器");
        if (!searching) {
            body.addView(actRow("进 32 位容器", kernel32() ? "已就绪 · 直接进 32 容器（不挑应用）" : "没装内核也能进：点了自动准备安装", "进入",
                    new View.OnClickListener() {
                        public void onClick(View v) {
                            open32();
                        }
                    }));
            String m = null;
            try {
                m = Bb32.mods(this);
            } catch (Throwable t) {
            }
            String txt;
            if (m == null || m.indexOf(',') < 0) {
                txt = "读不到 · 点右侧进容器看";
            } else {
                String[] a = m.split(",");
                txt = "辅助 " + modTag(a[0]) + "　特效 " + modTag(a[1]);
            }
            body.addView(actRow("32 容器里的模块", txt, "检查", new View.OnClickListener() {
                public void onClick(View v) {
                    b32Mods();
                }
            }));
        }
        for (int j = 0; j < list.size(); j++) {
            final String pkg = list.get(j)[0];
            final String lb = list.get(j)[1];
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(11), dp(10), dp(9), dp(10));
            GradientDrawable g = grad(0xFF1A2413, 0xFF121A0C, 16);
            g.setStroke(dp(1), 0x33FFC46B);
            row.setBackground(g);
            ImageView iv = new ImageView(this);
            iv.setBackground(place());
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(42), dp(42));
            ilp.setMargins(0, 0, dp(10), 0);
            row.addView(iv, ilp);
            iconAsync(pkg, iv);
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.addView(text(lb, TXT, 14));
            LinearLayout tagRow = new LinearLayout(this);
            tagRow.setGravity(Gravity.CENTER_VERTICAL);
            TextView tag = text("32 位", BG, 9);
            tag.setGravity(Gravity.CENTER);
            tag.setPadding(dp(5), dp(1), dp(5), dp(1));
            tag.setBackground(round(0xFFFFC46B, 7));
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-2, -2);
            tlp.setMargins(0, 0, dp(6), 0);
            tagRow.addView(tag, tlp);
            tagRow.addView(text(pkg, SUB, 10));
            col.addView(tagRow);
            row.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
            Button go = pill("启动", true, 54);
            go.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    open32With(pkg, lb);
                }
            });
            row.addView(go);
            Button mu = pill("菜单", false, 54);
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(dp(54), dp(32));
            mlp.setMargins(dp(6), 0, 0, 0);
            mu.setLayoutParams(mlp);
            mu.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    b32Menu(v, pkg, lb);
                }
            });
            row.addView(mu);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.setMargins(0, 0, 0, dp(7));
            row.setLayoutParams(lp);
            body.addView(row);
        }
        body.addView(text("这些跑在 32 容器里，但管理都在这一页：启动、卸载、清数据、备份都由这里发指令。", SUB, 10));
    }

    void b32Menu(View anchor, final String pkg, final String lb) {
        final String[] items = new String[]{"打开", "停止", "查看数据大小", "备份数据", "恢复数据", "卸载（在 32 容器里）",
                "在 32 容器里再装一次", "复制包名", "从记录里移除"};
        popupAt(anchor, items, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (!kernel32() || !Bb32.alive(Box.this)) {
                    if (w == 6) {
                        File f0 = privApk(pkg);
                        if (f0.exists()) {
                            hand32(f0, pkg, lb);
                        } else {
                            toast("安装包不在私有目录了，重新导入一次");
                        }
                        return;
                    }
                    toast("32 容器服务没响应：先去设置 → 32 位应用 点一下「打开容器」，或装一次");
                    return;
                }
                if (w == 0) {
                    open32With(pkg, lb);
                } else if (w == 1) {
                    toast(Bb32.stop(Box.this, pkg) ? "已停止" : "没在跑或停止失败");
                } else if (w == 2) {
                    long sz = Bb32.size(Box.this, pkg);
                    dlg(lb + " 的数据", sz < 0 ? "读不到" : "占用 " + fmtSize(sz) + "\n位置：32 容器的 data/user/0/" + pkg, "知道了", null, null);
                } else if (w == 3) {
                    String p = Bb32.backup(Box.this, pkg);
                    if (p == null || p.length() == 0) {
                        toast("备份失败：这个应用还没有数据目录");
                    } else if (p.startsWith("err")) {
                        err("备份失败", p);
                    } else {
                        sp.edit().putString("bk32_" + pkg, p).commit();
                        err("已备份", p + "\n\n在手机 LizardBox/backup32 里，可以直接拷走；要恢复就点「恢复数据」。");
                    }
                } else if (w == 4) {
                    final java.util.ArrayList<File> bs = bk32List(pkg);
                    if (bs.size() == 0) {
                        toast("没有备份，先点「备份数据」");
                    } else {
                        String[] nm = new String[bs.size()];
                        for (int i = 0; i < bs.size(); i++) {
                            nm[i] = bk32Txt(bs.get(i));
                        }
                        pickSheet("选一份备份", nm, 0, new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int w2) {
                                final File f = bs.get(w2);
                                dlg("恢复 " + lb + " 的数据", "用这份备份盖回去（不删现有文件，只覆盖同名）：\n" + bk32Txt(f),
                                        "恢复", "取消", new Runnable() {
                                            public void run() {
                                                toast(Bb32.restore(Box.this, pkg, f.getAbsolutePath()) ? "已恢复，重新启动应用生效" : "恢复失败");
                                            }
                                        });
                            }
                        });
                    }
                } else if (w == 5) {
                    dlg("卸载 " + lb, "这是 32 容器里的那一份，卸载后数据一起删。", "卸载", "取消", new Runnable() {
                        public void run() {
                            Bb32.uninstall(Box.this, pkg);
                            b32cacheAt = 0;
                            String s0 = sp.getString("b32", "");
                            sp.edit().putString("b32", s0.replace("[" + pkg + "|" + lb + "]", "")).commit();
                            toast("已卸载");
                            renderContainer();
                        }
                    });
                } else if (w == 6) {
                    File f = privApk(pkg);
                    if (f.exists()) {
                        hand32(f, pkg, lb);
                    } else {
                        toast("安装包不在私有目录了，重新导入一次");
                    }
                } else if (w == 7) {
                    copyPkg(pkg);
                } else {
                    String s0 = sp.getString("b32", "");
                    sp.edit().putString("b32", s0.replace("[" + pkg + "|" + lb + "]", "")).commit();
                    toast("已从记录里移除（应用还在 32 容器里）");
                    renderContainer();
                }
            }
        });
    }

    void open32With(final String pkg, String lb) {
        if (!kernel32()) {
            dlg("还没装 32 位容器", "32 位应用要靠它跑。点下面装一次，之后就不用了。", "安装", "取消", new Runnable() {
                public void run() {
                    installKernel();
                }
            });
            return;
        }
        if (Bb32.alive(this) && Bb32.installed(this, pkg)) {
            say("启动 " + lb + "（32 容器）…");
            Perf.bg(new Runnable() {
                public void run() {
                    final boolean ok = Bb32.launch(Box.this, pkg);
                    h.post(new Runnable() {
                        public void run() {
                            say("");
                            if (!ok) {
                                toast("启动失败：" + pkg + "，去 32 容器界面点一下它试试");
                                open32Ui(pkg);
                            }
                        }
                    });
                }
            });
            return;
        }
        open32Ui(pkg);
    }

    void fxPut(Intent i) {
        i.putExtra("fxOn", sp.getBoolean("fx", true));
        i.putExtra("fzOn", sp.getBoolean("fz", true));
        i.putExtra("fxLevel", sp.getInt("fxLevel", 2));
        i.putExtra("fxHue", sp.getInt("fxHue", 152));
        i.putExtra("fxVib", sp.getBoolean("fxVib", false));
        i.putExtra("fxPress", sp.getBoolean("fxPress", true));
        String sc = sp.getString("fxScope", "all");
        i.putExtra("fxScope", sc == null || sc.length() == 0 ? "all" : sc);
    }

    void open32Ui(String pkg) {
        try {
            Intent i = new Intent();
            i.setClassName("top.niunaijun.blackboxa32", "com.tyxy.box32.K32");
                fxPut(i);
            i.putExtra("priv", true);
            i.putExtra("pkg", pkg);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            toast("32 容器打不开：" + t);
        }
    }

    void list32() {
        openPage("已交给 32 容器");
        LinearLayout b = pageBody;
        String s0 = sp.getString("b32", "");
        if (s0.length() == 0) {
            b.addView(text("还没有。在 64 位里装一个 32 位应用，它会自动送到 32 容器装好并打开。", SUB, 12));
            return;
        }
        int i = 0;
        while (i < s0.length()) {
            int a = s0.indexOf('[', i);
            int z = s0.indexOf(']', a < 0 ? i : a);
            if (a < 0 || z < 0) {
                break;
            }
            final String inner = s0.substring(a + 1, z);
            int sp2 = inner.indexOf('|');
            final String pkg = sp2 > 0 ? inner.substring(0, sp2) : inner;
            String lb = sp2 > 0 ? inner.substring(sp2 + 1) : inner;
            b.addView(actRow(lb, pkg + " · 装在 32 容器里，点这里打开它", "打开", new View.OnClickListener() {
                public void onClick(View v) {
                    try {
                        Intent i2 = new Intent();
                        i2.setClassName("top.niunaijun.blackboxa32", "com.tyxy.box32.K32");
                        fxPut(i2);
                        i2.putExtra("pkg", pkg);
                        i2.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(i2);
                    } catch (Throwable t) {
                        toast("32 容器没装，或服务没起来：打开一次 32 容器再试");
                    }
                }
            }));
            i = z + 1;
        }
        b.addView(text("提示：32 容器里点卡片启动，长按能卸载/清数据。", SUB, 10));
    }

    void mark32(String pkg, String label) {
        String s = sp.getString("b32", "");
        String item = "[" + pkg + "|" + label + "]";
        if (s.indexOf(item) >= 0) {
            return;
        }
        sp.edit().putString("b32", s + item).commit();
    }

    int b32count() {
        String s = sp.getString("b32", "");
        int n = 0;
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) == '[') {
                n++;
            }
        }
        return n;
    }

    int int32Have() {
        try {
            return getPackageManager().getPackageInfo("top.niunaijun.blackboxa32", 0).versionCode;
        } catch (Throwable t) {
            return -1;
        }
    }

    int int32Want() {
        try {
            android.content.pm.PackageInfo pi = getPackageManager().getPackageArchiveInfo(kernelFile().getAbsolutePath(), 0);
            return pi == null ? -1 : pi.versionCode;
        } catch (Throwable t) {
            return -1;
        }
    }

    void updateBanner32() {
        if (banner32 == null) {
            return;
        }
        try {
            int have = int32Have();
            if (have < 0) {
                banner32.setText("还没装 32 位容器，点这里安装 ›");
                banner32.setTextColor(0xFFFFD36E);
                banner32.setVisibility(View.VISIBLE);
                return;
            }
            boolean need = kernel32NeedUp();
            banner32.setText(need ? "32 位容器有新版本，点这里更新 ›" : "进 32 位容器 ›");
            banner32.setTextColor(need ? 0xFFFFD36E : TXT);
            banner32.setVisibility(View.VISIBLE);
        } catch (Throwable t) {
        }
    }

    boolean kernel32NeedUp() {
        int have = int32Have();
        int want = int32Want();
        return have >= 0 && want > have;
    }

    boolean kernel32NoResp() {
        return int32Have() >= 0 && !kernel32NeedUp() && !Bb32.alive(this);
    }

    boolean kernel32Old() {
        if (!kernel32()) {
            return false;
        }
        return kernel32NeedUp() || kernel32NoResp();
    }

    void open32() {
        try {
            Intent i = new Intent();
            i.setClassName("top.niunaijun.blackboxa32", "com.tyxy.box32.K32");
                fxPut(i);
            i.putExtra("priv", true);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            log("open32 fail " + t);
            toast("还没装 32 位容器，正在准备安装…");
            installKernel();
        }
    }

    boolean kernel32() {
        try {
            getPackageManager().getPackageInfo("top.niunaijun.blackboxa32", 0);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    long assetLen(String name) {
        java.io.InputStream is = null;
        try {
            is = getAssets().open(name);
            byte[] b = new byte[131072];
            long n = 0;
            int r;
            while ((r = is.read(b)) > 0) {
                n += r;
            }
            return n;
        } catch (Throwable t) {
            return -1;
        } finally {
            try {
                if (is != null) {
                    is.close();
                }
            } catch (Throwable t) {
            }
        }
    }

    File kernelFile() {
        File f = new File(getFilesDir(), "kernel32.apk");
        long want = assetLen("kernel32.apk");
        if (!f.exists() || f.length() < 1024 * 1024 || (want > 0 && f.length() != want)) {
            if (f.exists()) {
                f.delete();
            }
            copyAsset("kernel32.apk", f);
            log("kernel refresh " + f.length() + " want " + want);
        }
        return f;
    }

    String kernelVer() {
        try {
            android.content.pm.PackageInfo pi = getPackageManager().getPackageArchiveInfo(kernelFile().getAbsolutePath(), 0);
            return pi == null ? "?" : pi.versionName + " (" + pi.versionCode + ")";
        } catch (Throwable t) {
            return "?";
        }
    }

    String exportKernel() {
        File f = kernelFile();
        if (!f.exists() || f.length() < 1024 * 1024) {
            return "内核文件缺失，重装一次修改器";
        }
        try {
            File d = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "LizardBox");
            if (!d.exists()) {
                d.mkdirs();
            }
            File dst = new File(d, "kernel32.apk");
            copy(f, dst);
            return dst.getAbsolutePath();
        } catch (Throwable t) {
            try {
                File dst2 = new File(pubDir(), "kernel32.apk");
                copy(f, dst2);
                return dst2.getAbsolutePath();
            } catch (Throwable t2) {
                return "导出失败：" + t2;
            }
        }
    }

    void installKernel() {
        final File f = kernelFile();
        log("内核文件 " + f.getAbsolutePath() + " 大小 " + f.length());
        if (!f.exists() || f.length() < 1024 * 1024) {
            err("内核文件缺失", "assets 里的 kernel32.apk 没复制出来，这个包可能被改动过，重装一次修改器。");
            return;
        }
        say("正在准备安装 32 位内核…");
        if (!canInstall()) {
            toast("需要先允许本应用安装应用，正在打开设置");
            try {
                Intent st = new Intent("android.settings.MANAGE_UNKNOWN_APP_SOURCES");
                st.setData(Uri.parse("package:" + getPackageName()));
                startActivity(st);
            } catch (Throwable t) {
                try {
                    startActivity(new Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS));
                } catch (Throwable t2) {
                    err("打不开设置", "请到 设置 → 应用 → 特殊权限 → 安装未知应用 里允许本应用，然后回来再点一次。");
                }
            }
            return;
        }
        if (provInstall()) {
            watchKernel(0);
            return;
        }
        if (legacyInstall()) {
            watchKernel(0);
            return;
        }
        if (sessionInstall(f)) {
            watchKernel(0);
            return;
        }
        String p = exportKernel();
        err("系统没接住安装请求", "已经把内核导出到：\n" + p + "\n\n去文件管理器点一下这个 apk，手动装完就生效。");
    }

    boolean provInstall() {
        try {
            Uri u = Uri.parse("content://" + ApkProv.AUTH + "/kernel32.apk");
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(u, "application/vnd.android.package-archive");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            log("prov install fired");
            say("已调起系统安装器，按提示确认");
            return true;
        } catch (Throwable t) {
            log("prov install fail " + t);
            return false;
        }
    }

    boolean legacyInstall() {
        try {
            Uri u = Uri.parse("content://" + ApkProv.AUTH + "/kernel32.apk");
            Intent i = new Intent("android.intent.action.INSTALL_PACKAGE");
            i.setData(u);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            log("legacy install fired");
            say("已调起安装界面，按提示确认");
            return true;
        } catch (Throwable t) {
            log("legacy install fail " + t);
            return false;
        }
    }

    boolean canInstall() {
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                return getPackageManager().canRequestPackageInstalls();
            }
        } catch (Throwable t) {
            log("canInstall ex " + t);
        }
        return true;
    }

    boolean sessionInstall(File f) {
        try {
            PackageInstaller pi = getPackageManager().getPackageInstaller();
            PackageInstaller.SessionParams sp2 = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
            if (Build.VERSION.SDK_INT >= 31) {
                sp2.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED);
            }
            int id = pi.createSession(sp2);
            PackageInstaller.Session s = pi.openSession(id);
            java.io.OutputStream o = s.openWrite("base.apk", 0, f.length());
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            Io.copy(in, o);
            Intent r = new Intent(this, KRes.class);
            r.setAction(KRes.ACT);
            int fl = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 31) {
                fl |= 0x02000000;
            }
            PendingIntent pend = PendingIntent.getBroadcast(this, id, r, fl);
            s.commit(pend.getIntentSender());
            log("session commit id=" + id);
            say("已提交安装，等系统弹确认框");
            watchKernel(0);
            return true;
        } catch (Throwable t) {
            log("session install fail " + t);
            return false;
        }
    }

    int lastStatus() {
        try {
            String li = sp.getString("lastInstall", "");
            int k = li.indexOf("status=");
            if (k < 0) {
                return -999;
            }
            int e = li.indexOf(' ', k);
            String v = li.substring(k + 7, e < 0 ? li.length() : e);
            return Integer.parseInt(v);
        } catch (Throwable t) {
            return -999;
        }
    }

    String stText(int st) {
        if (st == 0) {
            return "成功";
        }
        if (st == 1) {
            return "安装失败（系统返回 FAILURE，常见是包校验没过或存储空间不够）";
        }
        if (st == 2) {
            return "被拦截（BLOCKED，多半是安全中心 / 儿童模式 / 应用锁拦了）";
        }
        if (st == 3) {
            return "被取消（ABORTED）";
        }
        if (st == 4) {
            return "包无效（INVALID，包不完整或被改过）";
        }
        if (st == 5) {
            return "冲突（CONFLICT，同包名已存在且签名不同，先卸掉旧的）";
        }
        if (st == 6) {
            return "存储不足（STORAGE）";
        }
        if (st == 7) {
            return "不兼容（INCOMPATIBLE，系统或架构不接受这个包）";
        }
        if (st == 8) {
            return "超时（TIMEOUT）";
        }
        return "未知（status=" + st + "）";
    }

    void watchKernel(final int n) {
        int st = lastStatus();
        if (n > 2 && st != -999 && st != 0 && !kernel32()) {
            String t = stText(st);
            log("kernel install rejected st=" + st);
            err("32 位内核没装上", "系统返回：" + t + "\n\n"
                    + "这个提示是安装器真实返回的，不是猜的。\n"
                    + (st == 2 || st == 1 ? "去 手机管家 / 安全中心 把这个应用加入信任，或关掉「安装拦截」后再点一次。\n" : "")
                    + (st == 5 ? "先去 系统设置 → 应用 里卸载掉旧的 32 位容器，再点一次。\n" : "")
                    + (st == 7 ? "这台机器的系统不接受这个 32 位包，只能跑 64 位应用。\n" : "")
                    + "内核文件已导出：" + exportKernel());
            return;
        }
        if (n > 25) {
            String last = exportKernel();
            say("还没装上，内核已导出：" + last);
            log("watchKernel timeout lastStatus=" + st);
            return;
        }
        h.postDelayed(new Runnable() {
            public void run() {
                if (kernel32()) {
                    toast("32 位内核安装完成");
                    log("kernel32 installed");
                    try {
                        updateBanner32();
                    } catch (Throwable t) {
                    }
                    try {
                        localCache = new ArrayList<String[]>();
                        localScanning = false;
                        localTip = null;
                        startLocalScan();
                    } catch (Throwable t) {
                    }
                    refresh();
                    if (tab == 2) {
                        renderSettings();
                    }
                } else {
                    watchKernel(n + 1);
                }
            }
        }, 1000);
    }

    void setMod(String pkg, boolean on) {
        boolean ok = Bb.moduleSet(pkg, on);
        log("module " + pkg + " -> " + on + " " + ok);
    }

    void boot() {
        boolean on = sp.getBoolean("fz", true);
        if (on) {
            bootModule("fz.apk", "com.tyxy.ga", "fz");
        } else {
            setMod("com.tyxy.ga", false);
        }
        bootModule("tr.apk", "com.tyxy.tmod", "trm");
        bootFx();
    }

    void copyAsset(String n, File to) {
        try {
            InputStream in = getAssets().open(n);
            FileOutputStream o = new FileOutputStream(to);
            if (!Io.copy(in, o)) {
                log("copyAsset fail " + n);
            }
        } catch (Throwable t) {
            log("copyAsset fail " + n + " " + t);
        }
    }

    void writePack(File f, String cfg) {
        boolean ok = Vfs.write(f, cfg);
        log((ok ? "pack ok " : "pack fail ") + f.getAbsolutePath());
    }

    void bootFx() {
        boolean on = sp.getBoolean("fx", true);
        final File fx = new File(getFilesDir(), "fx.apk");
        if (on) {
            bootModule("fx.apk", "com.tyxy.fx", "fxm");
        } else {
            setMod("com.tyxy.fx", false);
        }
        String sc = sp.getString("fxScope", "all");
        if (sc == null || sc.length() == 0) {
            sc = "all";
        }
        String cfg = "touch=" + (on ? 1 : 0) + "\nfx=" + sp.getInt("fxLevel", 2) + "\nhue=" + sp.getInt("fxHue", 152)
                + "\nvib=" + (sp.getBoolean("fxVib", false) ? 1 : 0)
                + "\npress=" + (sp.getBoolean("fxPress", true) ? 1 : 0)
                + "\nms=" + sp.getInt("fxMs", 420)
                + "\npow=" + sp.getInt("fxPow", 3)
                + "\ntrail=" + (sp.getBoolean("fxTrail", true) ? 1 : 0)
                + "\nscope=" + sc + "\n";
        int n = Vfs.pack(this, cfg, Bb.users().size());
        log("pack writes " + n + " users=" + Bb.users().size());
        writePack(new File(getFilesDir(), "tyxy_fx.pack"), cfg);
    }

    volatile boolean appRefreshing;
    volatile int appGen;

    ArrayList<String[]> apps(int u) {
        Integer key = Integer.valueOf(u);
        long now = System.currentTimeMillis();
        ArrayList<String[]> c;
        synchronized (appCache) {
            c = appCache.get(key);
        }
        if (c != null && now - appStamp < 12000) {
            return c;
        }
        if (c != null) {
            refreshAppsAsync();
            return c;
        }
        try {
            c = Bb.installedApps(u);
        } catch (Throwable t) {
            c = null;
        }
        if (c == null) {
            c = new ArrayList<String[]>();
        }
        synchronized (appCache) {
            appCache.put(key, c);
        }
        appStamp = now;
        return c;
    }

    void refreshAppsAsync() {
        if (appRefreshing) {
            return;
        }
        appRefreshing = true;
        final int g0 = appGen;
        Perf.bg(new Runnable() {
            public void run() {
                try {
                    ArrayList<Integer> us = Bb.users();
                    for (int i = 0; i < us.size(); i++) {
                        int u = us.get(i).intValue();
                        ArrayList<String[]> li;
                        try {
                            li = Bb.installedApps(u);
                        } catch (Throwable t) {
                            continue;
                        }
                        if (g0 != appGen) {
                            return;
                        }
                        synchronized (appCache) {
                            appCache.put(Integer.valueOf(u), li);
                        }
                    }
                    if (g0 != appGen) {
                        return;
                    }
                    appStamp = System.currentTimeMillis();
                } catch (Throwable t) {
                } finally {
                    appRefreshing = false;
                }
                h.post(new Runnable() {
                    public void run() {
                        if (isFinishing()) {
                            return;
                        }
                        try {
                            if (tab == 0 && !batchMode) {
                                renderContainer();
                            }
                        } catch (Throwable t) {
                        }
                    }
                });
            }
        });
    }

    void dropApps() {
        appGen++;
        synchronized (appCache) {
            appCache.clear();
        }
        localCache = null;
        iconCache.clear();
    }

    Drawable place() {
        GradientDrawable d = new GradientDrawable();
        d.setColor(0x1AFFFFFF);
        d.setCornerRadius(dp(9));
        return d;
    }

    ImageView findIcon(View v) {
        try {
            if (v instanceof ImageView) {
                return (ImageView) v;
            }
            if (v instanceof android.view.ViewGroup) {
                android.view.ViewGroup g = (android.view.ViewGroup) v;
                for (int i = 0; i < g.getChildCount(); i++) {
                    ImageView iv = findIcon(g.getChildAt(i));
                    if (iv != null) {
                        return iv;
                    }
                }
            }
        } catch (Throwable t) {
        }
        return null;
    }

    void iconAsync(final String pkg, final ImageView iv) {
        if (iv == null) {
            return;
        }
        iv.setTag(pkg);
        Drawable c = iconCache.get(pkg);
        if (c != null) {
            iv.setImageDrawable(c);
            return;
        }
        try {
            Perf.io(new Runnable() {
                public void run() {
                    Drawable d = null;
                    try {
                        d = iconOf(pkg);
                    } catch (Throwable t) {
                    }
                    if (d == null) {
                        return;
                    }
                    iconCache.put(pkg, d);
                    final Drawable f = d;
                    h.post(new Runnable() {
                        public void run() {
                            try {
                                if (pkg.equals(iv.getTag())) {
                                    iv.setImageDrawable(f);
                                }
                            } catch (Throwable t) {
                            }
                        }
                    });
                }
            });
        } catch (Throwable t) {
        }
    }

    int hueColor(int h) {
        return Color.HSVToColor(new float[]{h % 360, 0.72f, 1f});
    }

    ArrayList<String[]> scopeEntries() {
        ArrayList<String[]> out = new ArrayList<String[]>();
        try {
            ArrayList<Integer> us = Bb.users();
            for (int i = 0; i < us.size(); i++) {
                int u = us.get(i).intValue();
                ArrayList<String[]> li = apps(u);
                for (int k = 0; k < li.size(); k++) {
                    if (isBuiltin(li.get(k)[0])) {
                        continue;
                    }
                    String lb = li.get(k)[1];
                    if (lb == null || lb.length() == 0) {
                        lb = li.get(k)[0];
                    }
                    out.add(new String[]{li.get(k)[0], String.valueOf(u), lb + " · " + spaceName(u)});
                }
            }
        } catch (Throwable t) {
        }
        return out;
    }

    String fxScopeText() {
        String v = sp.getString("fxScope", "all");
        if (v == null || v.length() == 0 || "all".equals(v)) {
            return "全部应用";
        }
        return v.split(",").length + " 个应用";
    }

    void fxScopePick() {
        final ArrayList<String[]> en = scopeEntries();
        if (en.isEmpty()) {
            toast("容器里还没有应用");
            return;
        }
        String cur = sp.getString("fxScope", "all");
        String[] items = new String[en.size()];
        final boolean[] ck = new boolean[en.size()];
        for (int i = 0; i < en.size(); i++) {
            items[i] = en.get(i)[2];
            String key = en.get(i)[0] + "@" + en.get(i)[1];
            ck[i] = "all".equals(cur) || (cur != null && cur.indexOf(key) >= 0);
        }
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("触屏反馈作用域");
        b.setMultiChoiceItems(items, ck, new DialogInterface.OnMultiChoiceClickListener() {
            public void onClick(DialogInterface d, int w, boolean on) {
                ck[w] = on;
            }
        });
        b.setPositiveButton("保存", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < en.size(); i++) {
                    if (!ck[i]) {
                        continue;
                    }
                    if (sb.length() > 0) {
                        sb.append(",");
                    }
                    sb.append(en.get(i)[0]).append("@").append(en.get(i)[1]);
                }
                String v = sb.length() == 0 ? "all" : sb.toString();
                sp.edit().putString("fxScope", v).commit();
                bootFx();
                toast(sb.length() == 0 ? "已改为全部应用" : "已生效于 " + ck.length + " 项中的 " + countOn(ck) + " 个应用");
                if (tab == 2) {
                    renderSettings();
                }
            }
        });
        b.setNegativeButton("取消", null);
        b.show();
    }

    int countOn(boolean[] ck) {
        int n = 0;
        for (int i = 0; i < ck.length; i++) {
            if (ck[i]) {
                n++;
            }
        }
        return n;
    }

    void fxPage() {
        try {
            final Dialog d = new Dialog(this);
            d.requestWindowFeature(Window.FEATURE_NO_TITLE);
            ScrollView sc = new ScrollView(this);
            final LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setBackground(grad(CARD, BG, 18));
            col.setPadding(dp(16), dp(16), dp(16), dp(20));

            LinearLayout fxTop = new LinearLayout(this);
            fxTop.setOrientation(LinearLayout.HORIZONTAL);
            fxTop.setGravity(Gravity.CENTER_VERTICAL);
            fxTop.addView(text("触屏反馈", TXT, 17), new LinearLayout.LayoutParams(0, -2, 1f));
            Button fxBack = chip("‹ 返回", false);
            fxBack.setLayoutParams(new LinearLayout.LayoutParams(dp(72), dp(34)));
            fxBack.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    d.dismiss();
                }
            });
            fxTop.addView(fxBack);
            col.addView(fxTop);
            col.addView(text("点哪扩散一圈；改完进容器内应用生效", SUB, 10));
            Button openM = chip("进入模块自己的界面 ›", false);
            openM.setTextSize(12);
            LinearLayout.LayoutParams omlp = new LinearLayout.LayoutParams(-1, dp(38));
            omlp.setMargins(0, dp(10), 0, 0);
            openM.setLayoutParams(omlp);
            openM.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    d.dismiss();
                    openModule("com.tyxy.fx", "田园蜥蜴触控特效");
                }
            });
            col.addView(openM);

            final FxPrev pv = new FxPrev();
            pv.hue = sp.getInt("fxHue", 152);
            pv.level = sp.getInt("fxLevel", 2);
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-1, dp(150));
            plp.setMargins(0, dp(12), 0, dp(12));
            col.addView(pv, plp);

            col.addView(lab("样式"));
            final String[] fxs = new String[]{"涟漪", "光晕", "拖尾", "爆点"};
            LinearLayout frow = new LinearLayout(this);
            for (int i = 0; i < fxs.length; i++) {
                final int idx = i + 1;
                Button b = chip(fxs[i], sp.getInt("fxLevel", 2) == idx);
                b.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        sp.edit().putInt("fxLevel", idx).commit();
                        pv.level = idx;
                        d.dismiss();
                        fxPage();
                    }
                });
                frow.addView(b);
            }
            col.addView(frow);

            col.addView(lab("颜色"));
            final int[] hues = new int[]{152, 200, 275, 30, 330, 210};
            LinearLayout hrow = new LinearLayout(this);
            for (int i = 0; i < hues.length; i++) {
                final int hv = hues[i];
                View dot = new View(this);
                GradientDrawable g = new GradientDrawable();
                g.setShape(GradientDrawable.OVAL);
                g.setColor(hueColor(hv));
                g.setStroke(dp(sp.getInt("fxHue", 152) == hv ? 3 : 0), 0xFFFFFFFF);
                dot.setBackground(g);
                LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(0, dp(34), 1f);
                dl.setMargins(dp(5), dp(4), dp(5), dp(4));
                dot.setLayoutParams(dl);
                dot.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        sp.edit().putInt("fxHue", hv).commit();
                        pv.hue = hv;
                        d.dismiss();
                        fxPage();
                    }
                });
                hrow.addView(dot);
            }
            col.addView(hrow);

            col.addView(lab("手感"));
            LinearLayout trow2 = new LinearLayout(this);
            Button vib = chip("点击震动", sp.getBoolean("fxVib", false));
            vib.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    sp.edit().putBoolean("fxVib", !sp.getBoolean("fxVib", false)).commit();
                    d.dismiss();
                    fxPage();
                }
            });
            trow2.addView(vib);
            Button pr = chip("按压回弹", sp.getBoolean("fxPress", true));
            pr.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    sp.edit().putBoolean("fxPress", !sp.getBoolean("fxPress", true)).commit();
                    d.dismiss();
                    fxPage();
                }
            });
            trow2.addView(pr);
            col.addView(trow2);

            col.addView(lab("作用域"));
            col.addView(plain("只在这些应用里生效", fxScopeText(), "选择", new View.OnClickListener() {
                public void onClick(View v) {
                    fxScopePick();
                }
            }));

            Button save = chip("保存并应用", true);
            LinearLayout.LayoutParams slp2 = new LinearLayout.LayoutParams(-1, dp(46));
            slp2.setMargins(0, dp(14), 0, dp(2));
            save.setLayoutParams(slp2);
            save.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    sp.edit().putBoolean("fx", true).commit();
                    bootFx();
                    d.dismiss();
                    renderSettings();
                    toast("已保存，重启容器内应用生效");
                }
            });
            col.addView(save);

            Button reset = chip("恢复默认", false);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, dp(42));
            rlp.setMargins(0, dp(6), 0, 0);
            reset.setLayoutParams(rlp);
            reset.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    sp.edit().putInt("fxLevel", 2).putInt("fxHue", 152).putBoolean("fxVib", false)
                            .putBoolean("fxPress", true).putString("fxScope", "all").commit();
                    bootFx();
                    d.dismiss();
                    fxPage();
                }
            });
            col.addView(reset);

            sc.addView(col);
            d.setContentView(sc);
            Window w = d.getWindow();
            if (w != null) {
                w.setBackgroundDrawableResource(android.R.color.transparent);
                w.setLayout(-1, -1);
            }
            d.show();
        } catch (Throwable t) {
            log("fxPage fail " + t);
        }
    }

    TextView lab(String s) {
        TextView t = text(s, SUB, 11);
        t.setPadding(0, dp(12), 0, dp(2));
        return t;
    }

    class FxPrev extends View {
        int hue = 152;
        int level = 2;

        FxPrev() {
            super(Box.this);
            setBackground(round(0xFF0D1B16, 14));
        }

        protected void onDraw(Canvas c) {
            super.onDraw(c);
            try {
                int w = getWidth();
                int hgt = getHeight();
                int cx = w / 2;
                int cy = hgt / 2;
                long t = android.os.SystemClock.uptimeMillis();
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                int base = hueColor(hue);
                Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
                ring.setStyle(Paint.Style.STROKE);
                ring.setStrokeWidth(dp(2));
                int maxR = Math.min(w, hgt) / 2 - dp(8);
                for (int k = 0; k < 3; k++) {
                    float ph = ((t + k * 330) % 1000) / 1000f;
                    int a = (int) (170 * (1 - ph));
                    if (a < 0) {
                        a = 0;
                    }
                    ring.setColor((a << 24) | (base & 0x00FFFFFF));
                    float r = dp(4) + maxR * ph;
                    if (level == 1) {
                        c.drawCircle(cx, cy, r, ring);
                    } else if (level == 2) {
                        Paint soft = new Paint(Paint.ANTI_ALIAS_FLAG);
                        soft.setColor(((a / 2) << 24) | (base & 0x00FFFFFF));
                        c.drawCircle(cx, cy, r, soft);
                        c.drawCircle(cx, cy, r, ring);
                    } else if (level == 3) {
                        for (int j = 0; j < 5; j++) {
                            float rr = dp(6) + ph * maxR * 0.7f + j * dp(7);
                            int aa = Math.max(0, a - j * 26);
                            p.setColor((aa << 24) | (base & 0x00FFFFFF));
                            c.drawCircle(cx - j * dp(4), cy + j * dp(3), dp(5) - j, p);
                        }
                        c.drawCircle(cx, cy, r, ring);
                    } else {
                        for (int j = 0; j < 8; j++) {
                            double ang = j * Math.PI / 4 + ph * 3.14;
                            float rr = dp(6) + ph * maxR;
                            p.setColor((a << 24) | (base & 0x00FFFFFF));
                            c.drawCircle((float) (cx + Math.cos(ang) * rr), (float) (cy + Math.sin(ang) * rr), dp(3), p);
                        }
                    }
                }
                p.setColor(base);
                c.drawCircle(cx, cy, dp(5), p);
                if (isShown()) {
                    postInvalidateOnAnimation();
                }
            } catch (Throwable t) {
            }
        }
    }

    void writeScope() {
        try {
            StringBuilder sb = new StringBuilder();
            ArrayList<String[]> ms = Bb.modules();
            for (int i = 0; i < ms.size(); i++) {
                String v = sp.getString("sc_" + ms.get(i)[0], "");
                if (v != null && v.length() > 0) {
                    sb.append(ms.get(i)[0]).append('=').append(v).append('\n');
                }
            }
            String body = sb.toString();
            try {
                Io.writeAtomic(new File(getFilesDir(), "xp_scope.txt"), Io.u8(body));
            } catch (Throwable t) {
            }
            try {
                File d = new File(Environment.getExternalStorageDirectory(), "LizardBox");
                if (!d.exists()) {
                    d.mkdirs();
                }
                Io.writeAtomic(new File(d, "xp_scope.txt"), Io.u8(body));
            } catch (Throwable t) {
            }
        } catch (Throwable t) {
        }
    }

    String missText(java.util.ArrayList<String> ls, int max) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ls.size() && i < max; i++) {
            if (i > 0) {
                sb.append("、");
            }
            sb.append(ls.get(i));
        }
        if (ls.size() > max) {
            sb.append(" 等");
        }
        return sb.toString();
    }

    String scopeText(String mp) {
        String v = sp.getString("sc_" + mp, "");
        if (v == null || v.length() == 0 || "*".equals(v)) {
            return "全部应用";
        }
        return v.split(",").length + " 个应用";
    }

    boolean inScope(String mp, String pkg, int uid) {
        if (Own.has(pkg)) {
            return Own.in(pkg, mp);
        }
        String v = sp.getString("sc_" + mp, "");
        if ("none".equals(v)) {
            return false;
        }
        if (v == null || v.length() == 0 || "*".equals(v)) {
            return true;
        }
        if (v.indexOf(pkg + "@" + uid) >= 0) {
            return true;
        }
        String[] it = v.split(",");
        for (int i = 0; i < it.length; i++) {
            if (pkg.equals(tokPkg(it[i]))) {
                return true;
            }
        }
        return false;
    }

    static String tokPkg(String t) {
        if (t == null) {
            return "";
        }
        int q = t.indexOf('@');
        return (q > 0 ? t.substring(0, q) : t).trim();
    }

    static boolean hasPkg(java.util.Collection<String> c, String pkg) {
        for (java.util.Iterator<String> i = c.iterator(); i.hasNext(); ) {
            if (pkg.equals(tokPkg(i.next()))) {
                return true;
            }
        }
        return false;
    }

    static int dropPkg(java.util.Collection<String> c, String pkg) {
        int n = 0;
        for (java.util.Iterator<String> i = c.iterator(); i.hasNext(); ) {
            if (pkg.equals(tokPkg(i.next()))) {
                i.remove();
                n++;
            }
        }
        return n;
    }

    String scopeAllText(String mp) {
        String v = sp.getString("sc_" + mp, "");
        if ("none".equals(v)) {
            return "全部关闭";
        }
        if (v == null || v.length() == 0 || "*".equals(v)) {
            return "全部打开";
        }
        return "已勾 " + v.split(",").length + " 个";
    }

    void scopeSetAll(String mp, boolean on) {
        sp.edit().putString("sc_" + mp, on ? "*" : "none").commit();
        writeScope();
    }

    void scopeToggle(String mp, String pkg, int uid, boolean on) {
        if (Own.has(pkg)) {
            String before = Own.body(pkg).replace("\n", ",");
            boolean ok = Own.set(pkg, mp, on);
            String after = Own.body(pkg).replace("\n", ",");
            Audit.log("作用域：专属文件 " + pkg + (on ? " 加上 " : " 去掉 ") + modName(mp) + (ok ? "" : " 失败"));
            try {
                Hist.rec(mp, "专属文件：" + pkg + (on ? " 加上 " : " 去掉 ") + modName(mp), before, after);
            } catch (Throwable t) {
            }
            return;
        }
        String v = sp.getString("sc_" + mp, "");
        ArrayList<String> cur = new ArrayList<String>();
        if (v == null || v.length() == 0 || "*".equals(v)) {
            ArrayList<String[]> en = scopeEntries();
            for (int i = 0; i < en.size(); i++) {
                cur.add(en.get(i)[0] + "@" + en.get(i)[1]);
            }
        } else if (!"none".equals(v)) {
            String[] a = v.split(",");
            for (int i = 0; i < a.length; i++) {
                if (a[i].length() > 0) {
                    cur.add(a[i]);
                }
            }
        }
        String key = pkg + "@" + uid;
        if (on) {
            if (!hasPkg(cur, pkg)) {
                cur.add(key);
            }
        } else {
            dropPkg(cur, pkg);
        }
        if (cur.isEmpty()) {
            sp.edit().putString("sc_" + mp, "none").commit();
        } else {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < cur.size(); i++) {
                if (i > 0) {
                    sb.append(',');
                }
                sb.append(cur.get(i));
            }
            sp.edit().putString("sc_" + mp, sb.toString()).commit();
        }
        writeScope();
    }

    void scopePage(final String mp) {
        tab = 2;
        LinearLayout body = bodies[2];
        secBody = body;
        body.removeAllViews();
        scrollTop(2);
        String mn = "com.tyxy.fx".equals(mp) ? "触控特效" : ("com.tyxy.tmod".equals(mp) ? "翻译" : "辅助");
        body.addView(text("作用域 · " + mn + "模块", TXT, 18));
        body.addView(text("勾上就注入。总开关管全部，下面每个也能单独勾，两边状态一致。", SUB, 10));
        TextView bk = text("‹ 返回", SUB, 12);
        bk.setPadding(dp(2), dp(10), 0, dp(6));
        bk.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                modPage();
            }
        });
        body.addView(bk);
        body.addView(togRow("全部应用", scopeAllText(mp) + " · 总开关", !"none".equals(sp.getString("sc_" + mp, "")), new View.OnClickListener() {
            public void onClick(View v2) {
                boolean on = "none".equals(sp.getString("sc_" + mp, ""));
                scopeSetAll(mp, on);
                scopePage(mp);
                toast(on ? "已全部打开" : "已全部关闭");
            }
        }));
        body.addView(actRow("新装应用按模板勾", "当前：" + (tplRule(mp).length() == 0 ? "不按模板，跟随下面的自动勾开关" : "只有「" + tplRule(mp) + "」里的应用才进" + mn), "设模板", new View.OnClickListener() {
            public void onClick(View v) {
                tplRulePick(mp);
            }
        }));
        body.addView(togRow("新装应用自动勾上", "容器里新装的 64 位应用进来就自动勾进" + mn + "模块（每个模块分开记）",
                Share.getBool("autoScope_" + mp, sp.getBoolean("autoScope_" + mp, true)), new View.OnClickListener() {
                    public void onClick(View v2) {
                        boolean nv = !Share.getBool("autoScope_" + mp, sp.getBoolean("autoScope_" + mp, true));
                        setAutoOn(mp, nv);
                        scopePage(mp);
                        toast(nv ? "以后新装的会自动勾上" : "以后新装的不再自动勾");
                    }
                }));
        final int ownN = Own.count();
        if (ownN > 0) {
            body.addView(actRow("专属作用域文件", ownN + " 个包由 LizardBox/scope/<包名>.txt 说了算，上面的总开关对它们无效；在这里勾会直接改那个文件", "看", new View.OnClickListener() {
                public void onClick(View v) {
                    verifyPage();
                }
            }));
        }
        final ArrayList<String[]> en = scopeEntries();
        int onN = 0;
        for (int i = 0; i < en.size(); i++) {
            int uu = -1;
            try {
                uu = Integer.parseInt(en.get(i)[1]);
            } catch (Throwable t) {
            }
            if (uu >= 0 && inScope(mp, en.get(i)[0], uu)) {
                onN++;
            }
        }
        LinearLayout fr = new LinearLayout(this);
        fr.setOrientation(LinearLayout.HORIZONTAL);
        fr.setPadding(0, dp(6), 0, dp(2));
        String[] fnm = new String[]{"全部", "只已勾", "只未勾"};
        for (int i = 0; i < 3; i++) {
            final int fi = i;
            Button b = chip(fnm[i], scopeFilter == i);
            b.setTextSize(10);
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    scopeFilter = fi;
                    scopePage(mp);
                }
            });
            fr.addView(b);
        }
        body.addView(fr);
        section("逐个应用（" + en.size() + " · 已勾 " + onN + "）");
        if (en.size() == 0) {
            body.addView(text("容器里还没装应用。", SUB, 10));
        }
        for (int i = 0; i < en.size(); i++) {
            final String pkg = en.get(i)[0];
            int u0 = -1;
            try {
                u0 = Integer.parseInt(en.get(i)[1]);
            } catch (Throwable t) {
            }
            if (u0 < 0) {
                continue;
            }
            final int uid = u0;
            final boolean on0 = inScope(mp, pkg, uid);
            if (scopeFilter == 1 && !on0) {
                continue;
            }
            if (scopeFilter == 2 && on0) {
                continue;
            }
            body.addView(togRow(en.get(i)[2], pkg + (Own.has(pkg) ? " · 专属文件" : ""), on0, new View.OnClickListener() {
                public void onClick(View v2) {
                    boolean now = !inScope(mp, pkg, uid);
                    scopeToggle(mp, pkg, uid, now);
                    scopePage(mp);
                }
            }));
        }
    }

    void moduleScopePick(final String mp) {
        final ArrayList<String[]> en = scopeEntries();
        if (en.isEmpty()) {
            toast("容器里还没有应用");
            return;
        }
        String cur = sp.getString("sc_" + mp, "");
        String[] items = new String[en.size()];
        final boolean[] ck = new boolean[en.size()];
        for (int i = 0; i < en.size(); i++) {
            items[i] = en.get(i)[2];
            String key = en.get(i)[0] + "@" + en.get(i)[1];
            ck[i] = cur == null || cur.length() == 0 || "*".equals(cur) || cur.indexOf(key) >= 0;
        }
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("模块作用域");
        b.setMultiChoiceItems(items, ck, new DialogInterface.OnMultiChoiceClickListener() {
            public void onClick(DialogInterface d, int w, boolean on) {
                ck[w] = on;
            }
        });
        b.setPositiveButton("保存", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < en.size(); i++) {
                    if (!ck[i]) {
                        continue;
                    }
                    if (sb.length() > 0) {
                        sb.append(",");
                    }
                    sb.append(en.get(i)[0]).append("@").append(en.get(i)[1]);
                }
                boolean allck = sb.length() > 0;
                for (int i2 = 0; i2 < ck.length; i2++) {
                    if (!ck[i2]) {
                        allck = false;
                    }
                }
                sp.edit().putString("sc_" + mp, allck ? "*" : (sb.length() == 0 ? "none" : sb.toString())).commit();
                writeScope();
                renderSettings();
                toast(allck ? "已设为全部应用" : (sb.length() == 0 ? "已全部关闭" : "已勾 " + sb.toString().split(",").length + " 个应用"));
            }
        });
        b.setNegativeButton("取消", null);
        b.show();
    }

    void moduleMenu(final String mp, String name, String desc) {
        final boolean en = Bb.moduleOn(mp);
        String nm = name == null || name.length() == 0 ? mp : name;
        sheet(nm, new String[]{(en ? "停用这个模块" : "启用这个模块"), "作用域：" + scopeText(mp), "包名：" + mp,
                desc == null || desc.length() == 0 ? "没有写说明" : desc}, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (d != null) {
                    d.dismiss();
                }
                if (w == 0) {
                    boolean ok = Bb.moduleSet(mp, !en);
                    toast(ok ? (!en ? "已启用" : "已停用") : "改不动，内核没接这个接口");
                    renderSettings();
                } else if (w == 1) {
                    moduleScopePick(mp);
                }
            }
        });
    }

    void pickModule() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        try {
            startActivityForResult(i, 22);
            return;
        } catch (Throwable t) {
        }
        try {
            Intent i2 = new Intent(Intent.ACTION_GET_CONTENT);
            i2.setType("*/*");
            startActivityForResult(i2, 22);
        } catch (Throwable t) {
            err("没有文件选择器", "装一个文件管理器再试。");
        }
    }

    void installModule(final Uri u) {
        say("正在识别模块…");
        Perf.bg(new Runnable() {
            public void run() {
                File tmp = new File(getCacheDir(), "mod_" + System.currentTimeMillis() + ".apk");
                String pkg = null;
                boolean xp = false;
                try {
                    InputStream in = getContentResolver().openInputStream(u);
                    FileOutputStream o = new FileOutputStream(tmp);
                    Io.copy(in, o);
                    PackageInfo pi = getPackageManager().getPackageArchiveInfo(tmp.getAbsolutePath(), 0);
                    if (pi != null) {
                        pkg = pi.packageName;
                    }
                    xp = Bb.isXp(tmp);
                } catch (Throwable t) {
                    log("mod read fail " + t);
                }
                final String fp = pkg;
                final boolean fx = xp;
                final File ff = tmp;
                h.post(new Runnable() {
                    public void run() {
                        if (fp == null) {
                            toast("读不出这个 apk");
                            return;
                        }
                        if (!fx) {
                            err("不是 XP 模块", fp + " 里没有 xposed_init / xposedmodule 标记。\n"
                                    + "普通应用请用「本机」或「文件导入」装进容器。");
                            ff.delete();
                            return;
                        }
                        Perf.bg(new Runnable() {
                            public void run() {
                                final String r = Bb.module(ff, fp);
                                log("xp module " + fp + " -> " + r);
                                h.post(new Runnable() {
                                    public void run() {
                                        toast("ok".equals(r) ? "模块已导入并启用" : r);
                                        renderSettings();
                                        writeScope();
                                    }
                                });
                                ff.delete();
                            }
                        });
                    }
                });
            }
        });
    }


    void migrate(final String pkg, final String label, final int from) {
        final File apk = privApk(pkg);
        if (!apk.exists()) {
            toast("找不到安装包，重新导入一次");
            return;
        }
        final ArrayList<Integer> us = Bb.users();
        String[] items = new String[us.size()];
        for (int i = 0; i < us.size(); i++) {
            int u = us.get(i).intValue();
            items[i] = (u == from ? "（现在这里）" : "→ ") + spaceName(u);
        }
        new AlertDialog.Builder(this).setTitle("把 " + label + " 迁到").setItems(items, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                d.dismiss();
                final int to = us.get(w).intValue();
                if (to == from) {
                    toast("已经在这个空间了");
                    return;
                }
                if (Bb.installed(pkg, to)) {
                    toast(spaceName(to) + " 里已经有它了");
                    return;
                }
                say("正在迁到 " + spaceName(to) + "…");
                Perf.bg(new Runnable() {
                    public void run() {
                        final String r = Bb.install(apk, to);
                        final boolean ok = "ok".equals(r);
                        if (ok) {
                            Bb.uninstall(pkg, from);
                        }
                        log("migrate " + pkg + " " + from + "->" + to + " " + r);
                        h.post(new Runnable() {
                            public void run() {
                                dropApps();
                                toast(ok ? "已迁到 " + spaceName(to) : r);
                                if (tab == 0) {
                                    renderContainer();
                                }
                                refresh();
                            }
                        });
                    }
                });
            }
        }).show();
    }

    String permText() {
        try {
            if (Build.VERSION.SDK_INT < 23 || Build.VERSION.SDK_INT >= 29) {
                return "系统默认可用";
            }
            return checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE") == PackageManager.PERMISSION_GRANTED ? "已授权" : "未授权";
        } catch (Throwable t) {
            return "未知";
        }
    }

    boolean notiOk() {
        try {
            if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
            if (Build.VERSION.SDK_INT >= 24) {
                android.app.NotificationManager nm = (android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE);
                return nm == null || nm.areNotificationsEnabled();
            }
            return true;
        } catch (Throwable t) {
            return true;
        }
    }

    void appDetails() {
        try {
            Intent i = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()));
            startActivity(i);
        } catch (Throwable t) {
            toast("打不开应用设置");
        }
    }

    void askInstall() {
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                Intent i = new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName()));
                startActivity(i);
            } else {
                appDetails();
            }
        } catch (Throwable t) {
            appDetails();
        }
    }

    void fixAll() {
        say("正在修复…");
        dropApps();
        sp.edit().putBoolean("fzDone", false).commit();
        boot();
        bootFx();
        writeScope();
        if (sp.getBoolean("ball", false) && overlayOk()) {
            try {
                stopService(new Intent(this, Ball.class));
            } catch (Throwable t) {
            }
            h.postDelayed(new Runnable() {
                public void run() {
                    ballSync();
                }
            }, 420);
        }
        log("fixAll done");
        toast("模块已重装、配置已重写、列表已刷新");
        renderSettings();
        refresh();
    }


    long dirSize(File f) {
        try {
            if (f == null || !f.exists()) {
                return 0;
            }
            if (f.isFile()) {
                return f.length();
            }
            long n = 0;
            File[] fs = f.listFiles();
            if (fs == null) {
                return 0;
            }
            for (int i = 0; i < fs.length; i++) {
                n += dirSize(fs[i]);
                if (n > 60L * 1024 * 1024 * 1024L) {
                    break;
                }
            }
            return n;
        } catch (Throwable t) {
            return 0;
        }
    }

    String fmtSize(long b) {
        if (b < 1024) {
            return b + " B";
        }
        if (b < 1024L * 1024) {
            return (b / 1024) + " KB";
        }
        if (b < 1024L * 1024 * 1024) {
            return String.format(java.util.Locale.CHINA, "%.1f MB", b / 1048576.0);
        }
        return String.format(java.util.Locale.CHINA, "%.2f GB", b / 1073741824.0);
    }

    File dataOf(String pkg, int user) {
        try {
            File root = new File(getCacheDir().getParentFile(), "blackbox");
            return new File(root, "data/user/" + user + "/" + pkg);
        } catch (Throwable t) {
            return null;
        }
    }

    LinearLayout kv(String k, String v) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setPadding(0, dp(5), 0, dp(5));
        TextView a = text(k, SUB, 10);
        a.setLayoutParams(new LinearLayout.LayoutParams(dp(76), -2));
        r.addView(a);
        TextView b = text(v, TXT, 10);
        b.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        r.addView(b);
        return r;
    }

    Button actBtn(String s, boolean main, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextSize(12);
        b.setTextColor(main ? BG : TXT);
        b.setBackground(main ? grad(ac, ac2, 12) : ripple(CARD2, 12));
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setPadding(0, 0, 0, 0);
        b.setOnClickListener(l);
        return b;
    }

    void detail(final String pkg, final String label, final int user) {
        try {
            final Dialog d = new Dialog(this);
            d.requestWindowFeature(Window.FEATURE_NO_TITLE);
            ScrollView sc = new ScrollView(this);
            final LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setBackground(grad(CARD, BG, 18));
            col.setPadding(dp(18), dp(18), dp(18), dp(22));

            LinearLayout backBar = new LinearLayout(this);
            backBar.setOrientation(LinearLayout.HORIZONTAL);
            backBar.setGravity(Gravity.CENTER_VERTICAL);
            backBar.addView(text("应用信息", TXT, 17), new LinearLayout.LayoutParams(0, -2, 1f));
            Button back = chip("‹ 返回", false);
            back.setLayoutParams(new LinearLayout.LayoutParams(dp(72), dp(34)));
            back.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    d.dismiss();
                }
            });
            backBar.addView(back);
            col.addView(backBar);

            LinearLayout top = new LinearLayout(this);
            top.setGravity(Gravity.CENTER_VERTICAL);
            ImageView iv = new ImageView(this);
            Drawable ic = iconOf(pkg);
            if (ic != null) {
                iv.setImageDrawable(ic);
            }
            iv.setBackground(round(0x12FFFFFF, 14));
            iv.setPadding(dp(4), dp(4), dp(4), dp(4));
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(58), dp(58));
            ilp.setMargins(0, 0, dp(12), 0);
            top.addView(iv, ilp);
            LinearLayout tc = new LinearLayout(this);
            tc.setOrientation(LinearLayout.VERTICAL);
            tc.addView(text(label, TXT, 17));
            tc.addView(text(pkg, SUB, 10));
            top.addView(tc, new LinearLayout.LayoutParams(0, -2, 1f));
            col.addView(top);

            File apk = privApk(pkg);
            int ab = abi(apk);
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setBackground(round(CARD, 14));
            box.setPadding(dp(12), dp(8), dp(12), dp(8));
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, -2);
            blp.setMargins(0, dp(14), 0, dp(6));
            box.setLayoutParams(blp);
            box.addView(kv("所在空间", spaceName(user)));
            box.addView(kv("分组", Grp.of(pkg).length() == 0 ? "未分组（点下面「设分组」）" : Grp.of(pkg)));
            box.addView(kv("安装包", apk.exists() ? fmtSize(apk.length()) : "不在私有目录"));
            box.addView(kv("架构", ab == 2 ? "含 64 位库" : (ab == 1 ? "32 位库" : "纯 Java")));
            try {
                PackageInfo pi = getPackageManager().getPackageArchiveInfo(apk.getAbsolutePath(), 0);
                if (pi != null) {
                    box.addView(kv("版本", pi.versionName + " (" + pi.versionCode + ")"));
                    box.addView(kv("目标 SDK", String.valueOf(pi.applicationInfo.targetSdkVersion)));
                }
            } catch (Throwable t) {
            }
            if (apk.exists()) {
                box.addView(kv("装入时间", new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm").format(new java.util.Date(apk.lastModified()))));
            }
            final TextView sz = text("计算中…", SUB, 10);
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setPadding(0, dp(5), 0, dp(5));
            TextView a = text("数据占用", SUB, 10);
            a.setLayoutParams(new LinearLayout.LayoutParams(dp(76), -2));
            r.addView(a);
            r.addView(sz, new LinearLayout.LayoutParams(0, -2, 1f));
            box.addView(r);
            col.addView(box);

            Perf.bg(new Runnable() {
                public void run() {
                    final long n = dirSize(dataOf(pkg, user));
                    h.post(new Runnable() {
                        public void run() {
                            try {
                                sz.setText(n == 0 ? "暂无数据" : fmtSize(n));
                            } catch (Throwable t) {
                            }
                        }
                    });
                }
            });

            LinearLayout g1 = new LinearLayout(this);
            g1.setOrientation(LinearLayout.HORIZONTAL);
            g1.setPadding(0, dp(6), 0, 0);
            Button b1 = actBtn("打开", true, new View.OnClickListener() {
                public void onClick(View v) {
                    d.dismiss();
                    open(pkg, user);
                }
            });
            LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(0, dp(42), 1f);
            gp.setMargins(0, 0, dp(6), 0);
            b1.setLayoutParams(gp);
            g1.addView(b1);
            Button b2 = actBtn("停止", false, new View.OnClickListener() {
                public void onClick(View v) {
                    boolean ok = Bb.stop(pkg, user);
                    toast(ok ? "已停止" : "没在运行或停止失败");
                }
            });
            b2.setLayoutParams(new LinearLayout.LayoutParams(0, dp(42), 1f));
            g1.addView(b2);
            col.addView(g1);

            LinearLayout g2 = new LinearLayout(this);
            g2.setOrientation(LinearLayout.HORIZONTAL);
            g2.setPadding(0, dp(6), 0, 0);
            Button c1 = actBtn("清空数据", false, new View.OnClickListener() {
                public void onClick(View v) {
                    boolean ok = Bb.clear(pkg, user);
                    toast(ok ? "已清空占用的数据" : "清空失败");
                    d.dismiss();
                }
            });
            LinearLayout.LayoutParams gp2 = new LinearLayout.LayoutParams(0, dp(42), 1f);
            gp2.setMargins(0, 0, dp(6), 0);
            c1.setLayoutParams(gp2);
            g2.addView(c1);
            Button c2 = actBtn("导出 APK", false, new View.OnClickListener() {
                public void onClick(View v) {
                    d.dismiss();
                    exportApk(pkg);
                }
            });
            c2.setLayoutParams(new LinearLayout.LayoutParams(0, dp(42), 1f));
            g2.addView(c2);
            col.addView(g2);

            LinearLayout g3 = new LinearLayout(this);
            g3.setOrientation(LinearLayout.HORIZONTAL);
            g3.setPadding(0, dp(6), 0, 0);
            Button d1 = actBtn("桌面快捷方式", false, new View.OnClickListener() {
                public void onClick(View v) {
                    d.dismiss();
                    shortcut(pkg, label, user);
                }
            });
            LinearLayout.LayoutParams gp3 = new LinearLayout.LayoutParams(0, dp(42), 1f);
            gp3.setMargins(0, 0, dp(6), 0);
            d1.setLayoutParams(gp3);
            g3.addView(d1);
            Button d2 = actBtn("迁移空间", false, new View.OnClickListener() {
                public void onClick(View v) {
                    d.dismiss();
                    migrate(pkg, label, user);
                }
            });
            d2.setLayoutParams(new LinearLayout.LayoutParams(0, dp(42), 1f));
            g3.addView(d2);
            col.addView(g3);

            LinearLayout g4 = new LinearLayout(this);
            g4.setOrientation(LinearLayout.HORIZONTAL);
            g4.setPadding(0, dp(6), 0, 0);
            Button e1 = actBtn("多开一份", false, new View.OnClickListener() {
                public void onClick(View v) {
                    d.dismiss();
                    doFork(pkg);
                }
            });
            LinearLayout.LayoutParams gp4 = new LinearLayout.LayoutParams(0, dp(42), 1f);
            gp4.setMargins(0, 0, dp(6), 0);
            e1.setLayoutParams(gp4);
            g4.addView(e1);
            Button e2 = actBtn("卸载这份", false, new View.OnClickListener() {
                public void onClick(View v) {
                    d.dismiss();
                    confirmUninstall(pkg, label, user);
                }
            });
            e2.setLayoutParams(new LinearLayout.LayoutParams(0, dp(42), 1f));
            g4.addView(e2);
            col.addView(g4);

            col.addView(text("归属与反查", SUB, 11));
            final String grp0 = Grp.of(pkg);
            col.addView(actRow("分组", grp0.length() == 0 ? "未分组，首页分组条里看不到" : "组：" + grp0, "改", new View.OnClickListener() {
                public void onClick(View v) {
                    d.dismiss();
                    groupPick(pkg, label);
                }
            }));
            col.addView(actRow("诊断单", "名单、专属文件、模板、日志证据合成一页，能直接复制或存文件", "生成", new View.OnClickListener() {
                public void onClick(View v) {
                    d.dismiss();
                    diag(pkg, label, user);
                }
            }));
            col.addView(actRow("这个应用的启动日志", "模块在里面跑到哪一步、有没有被拦住", "看", new View.OnClickListener() {
                public void onClick(View v) {
                    d.dismiss();
                    openAppLog(pkg);
                }
            }));
            col.addView(actRow("在哪些模板里", Trail.text(pkg), "看", new View.OnClickListener() {
                public void onClick(View v) {
                    d.dismiss();
                    tplOf(pkg);
                }
            }));
            for (int mi = 0; mi < MODS.length; mi++) {
                final String mp = MODS[mi];
                final String mn0 = MODN[mi];
                final boolean on0 = inScope(mp, pkg, user);
                final boolean ow0 = Own.has(pkg);
                String sub0 = on0 ? (ow0 ? "专属文件里写着它，以专属文件为准" : "已在这个模块的作用域里")
                        : (ow0 ? "专属文件里没有它，总表勾了也不进" : "不在作用域，这个模块不会进这个应用");
                col.addView(actRow(mn0, sub0, on0 ? "取消" : "加上", new View.OnClickListener() {
                    public void onClick(View v) {
                        d.dismiss();
                        scopeToggle(mp, pkg, user, !on0);
                        Audit.log("反查：给 " + mn0 + (on0 ? " 取消 " : " 加上 ") + pkg);
                        toast((on0 ? "已取消" : "已加上") + " · " + mn0 + " · 重启容器应用生效");
                        detail(pkg, label, user);
                    }
                }));
            }

            col.addView(actRow("三个模块一起", "一次性把这个应用加进三个模块，或者从三个里都撤掉", "都加上", new View.OnClickListener() {
                public void onClick(View v) {
                    d.dismiss();
                    allMods(pkg, user, true);
                    detail(pkg, label, user);
                }
            }));
            col.addView(actRow("三个模块一起（撤掉）", "不想让它被任何模块注入时用这个", "都撤掉", new View.OnClickListener() {
                public void onClick(View v) {
                    d.dismiss();
                    allMods(pkg, user, false);
                    detail(pkg, label, user);
                }
            }));

            LinearLayout g5 = new LinearLayout(this);
            g5.setOrientation(LinearLayout.HORIZONTAL);
            g5.setPadding(0, dp(6), 0, 0);
            Button f1 = actBtn("备份数据", false, new View.OnClickListener() {
                public void onClick(View v) {
                    d.dismiss();
                    backupMenu(pkg, label, user);
                }
            });
            LinearLayout.LayoutParams gp5 = new LinearLayout.LayoutParams(0, dp(42), 1f);
            gp5.setMargins(0, 0, dp(6), 0);
            f1.setLayoutParams(gp5);
            g5.addView(f1);
            Button f2 = actBtn("恢复数据", false, new View.OnClickListener() {
                public void onClick(View v) {
                    d.dismiss();
                    restorePick(pkg, label, user);
                }
            });
            f2.setLayoutParams(new LinearLayout.LayoutParams(0, dp(42), 1f));
            g5.addView(f2);
            col.addView(g5);

            Button cp = actBtn("复制包名", false, new View.OnClickListener() {
                public void onClick(View v) {
                    try {
                        android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                        cm.setPrimaryClip(android.content.ClipData.newPlainText("pkg", pkg));
                        toast("已复制 " + pkg);
                    } catch (Throwable t) {
                        toast(pkg);
                    }
                }
            });
            LinearLayout.LayoutParams cpl = new LinearLayout.LayoutParams(-1, dp(40));
            cpl.setMargins(0, dp(8), 0, 0);
            cp.setLayoutParams(cpl);
            col.addView(cp);

            sc.addView(col);
            d.setContentView(sc);
            Window w = d.getWindow();
            if (w != null) {
                w.setBackgroundDrawableResource(android.R.color.transparent);
                w.setLayout(-1, -1);
            }
            d.show();
        } catch (Throwable t) {
            log("detail fail " + t);
            info(pkg, label, user);
        }
    }

    void confirmUninstall(final String pkg, final String label, final int user) {
        new AlertDialog.Builder(this).setTitle("卸载 " + label)
                .setMessage("只删 " + spaceName(user) + " 里的这份，其他空间不动。数据一起删掉。")
                .setPositiveButton("卸载", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        boolean ok = Bb.uninstall(pkg, user);
                        dropApps();
                        toast(ok ? "已卸载" : "卸载失败");
                        renderContainer();
                        refresh();
                    }
                })
                .setNegativeButton("取消", null).show();
    }

    File importDir() {
        return privDir();
    }

    ArrayList<File> orphans() {
        ArrayList<File> out = new ArrayList<File>();
        try {
            File[] fs = privDir().listFiles();
            if (fs == null) {
                return out;
            }
            for (int i = 0; i < fs.length; i++) {
                String n = fs[i].getName();
                if (!n.endsWith(".apk")) {
                    continue;
                }
                String pkg = n.substring(0, n.length() - 4);
                if (!boxed.contains(pkg)) {
                    boolean used = false;
                    ArrayList<Integer> us = Bb.users();
                    for (int k = 0; k < us.size(); k++) {
                        if (Bb.installed(pkg, us.get(k).intValue())) {
                            used = true;
                        }
                    }
                    if (!used) {
                        out.add(fs[i]);
                    }
                }
            }
        } catch (Throwable t) {
        }
        return out;
    }

    void cleanOrphans() {
        final ArrayList<File> os = orphans();
        if (os.size() == 0) {
            toast("没有可清理的孤儿包");
            return;
        }
        long n = 0;
        for (int i = 0; i < os.size(); i++) {
            n += os.get(i).length();
        }
        new AlertDialog.Builder(this).setTitle("清理孤儿包")
                .setMessage("有 " + os.size() + " 个 apk 装在私有目录里，但没有任何空间在用，占 " + fmtSize(n)
                        + "。\n删掉不影响已装应用，以后再装需要重新导入。")
                .setPositiveButton("清理", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        int c = 0;
                        for (int i = 0; i < os.size(); i++) {
                            if (os.get(i).delete()) {
                                c++;
                            }
                        }
                        dropApps();
                        toast("清掉 " + c + " 个");
                        renderSettings();
                    }
                })
                .setNegativeButton("取消", null).show();
    }

    void storagePage() {
        try {
            final Dialog d = new Dialog(this);
            d.requestWindowFeature(Window.FEATURE_NO_TITLE);
            ScrollView sc = new ScrollView(this);
            final LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setBackground(grad(CARD, BG, 18));
            col.setPadding(dp(18), dp(18), dp(18), dp(22));

            col.addView(text("存储占用", TXT, 17));
            col.addView(text("按空间算清楚，占地大的先处理", SUB, 10));

            final LinearLayout list = new LinearLayout(this);
            list.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(-1, -2);
            llp.setMargins(0, dp(12), 0, 0);
            list.setLayoutParams(llp);
            col.addView(list);
            list.addView(text("统计中…", SUB, 11));

            sc.addView(col);
            d.setContentView(sc);
            Window w = d.getWindow();
            if (w != null) {
                w.setBackgroundDrawableResource(android.R.color.transparent);
                w.setLayout(-1, -1);
            }
            d.show();

            Perf.bg(new Runnable() {
                public void run() {
                    final StringBuilder sb = new StringBuilder();
                    long allApk = 0;
                    long allData = 0;
                    try {
                        ArrayList<Integer> us = Bb.users();
                        for (int i = 0; i < us.size(); i++) {
                            final int u = us.get(i).intValue();
                            long ap = 0;
                            long dt = 0;
                            ArrayList<String[]> li = apps(u);
                            for (int k = 0; k < li.size(); k++) {
                                File a = privApk(li.get(k)[0]);
                                if (a.exists()) {
                                    ap += a.length();
                                }
                                dt += dirSize(dataOf(li.get(k)[0], u));
                            }
                            allApk += ap;
                            allData += dt;
                            sb.append(u).append('|').append(spaceName(u)).append('|').append(li.size()).append('|')
                                    .append(ap).append('|').append(dt).append('\n');
                        }
                    } catch (Throwable t) {
                    }
                    final long fa = allApk;
                    final long fd = allData;
                    final String body = sb.toString();
                    h.post(new Runnable() {
                        public void run() {
                            try {
                                list.removeAllViews();
                                list.addView(kv("安装包合计", fmtSize(fa)));
                                list.addView(kv("数据合计", fmtSize(fd)));
                                list.addView(kv("导入缓存", fmtSize(dirSize(privDir()))));
                                String[] ls = body.split("\n");
                                for (int i = 0; i < ls.length; i++) {
                                    String[] p = ls[i].split("\\|");
                                    if (p.length < 5) {
                                        continue;
                                    }
                                    LinearLayout row = new LinearLayout(Box.this);
                                    row.setOrientation(LinearLayout.VERTICAL);
                                    row.setBackground(round(CARD, 12));
                                    row.setPadding(dp(11), dp(8), dp(11), dp(8));
                                    LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2);
                                    rl.setMargins(0, dp(6), 0, 0);
                                    row.setLayoutParams(rl);
                                    row.addView(text(p[1] + " · " + p[2] + " 个应用", TXT, 12));
                                    row.addView(text("安装包 " + fmtSize(Long.parseLong(p[3])) + "　数据 " + fmtSize(Long.parseLong(p[4])), SUB, 10));
                                    list.addView(row);
                                }
                                Button cl = actBtn("清理孤儿包", true, new View.OnClickListener() {
                                    public void onClick(View v) {
                                        d.dismiss();
                                        cleanOrphans();
                                    }
                                });
                                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, dp(44));
                                clp.setMargins(0, dp(14), 0, 0);
                                cl.setLayoutParams(clp);
                                list.addView(cl);
                            } catch (Throwable t) {
                            }
                        }
                    });
                }
            });
        } catch (Throwable t) {
            log("storagePage fail " + t);
        }
    }

    String exportList() {
        try {
            StringBuilder sb = new StringBuilder();
            int n = 0;
            ArrayList<Integer> us = Bb.users();
            for (int i = 0; i < us.size(); i++) {
                int u = us.get(i).intValue();
                ArrayList<String[]> li = apps(u);
                for (int k = 0; k < li.size(); k++) {
                    String lb = li.get(k)[1];
                    if (lb == null || lb.length() == 0) {
                        lb = li.get(k)[0];
                    }
                    sb.append(li.get(k)[0]).append('|').append(u).append('|').append(lb.replace('|', ' ')).append('\n');
                    n++;
                }
            }
            File d = new File(Environment.getExternalStorageDirectory(), "LizardBox");
            if (!d.exists()) {
                d.mkdirs();
            }
            File f = new File(d, "container_list.txt");
            Io.writeText(f, sb.toString());
            Io.writeAtomic(new File(getFilesDir(), "container_list.txt"), Io.u8(sb.toString()));
            return f.getAbsolutePath() + "\n共 " + n + " 条";
        } catch (Throwable t) {
            return "导出失败：" + t;
        }
    }

    void importList() {
        try {
            File f = new File(Environment.getExternalStorageDirectory(), "LizardBox/container_list.txt");
            if (!f.exists() || f.length() < 4) {
                f = new File(getFilesDir(), "container_list.txt");
            }
            if (!f.exists() || f.length() < 4) {
                err("没有清单", "先备份一次清单：维护 → 导出应用清单。");
                return;
            }
            byte[] b = Io.readAll(f, 4194304);
            String[] ls = new String(b, 0, b.length, "UTF-8").split("\n");
            final ArrayList<String[]> miss = new ArrayList<String[]>();
            int have = 0;
            for (int i = 0; i < ls.length; i++) {
                String line = ls[i].trim();
                if (line.length() < 3) {
                    continue;
                }
                String[] p = line.split("\\|");
                if (p.length < 2) {
                    continue;
                }
                String pkg = p[0];
                int u = 0;
                try {
                    u = Integer.parseInt(p[1]);
                } catch (Throwable t) {
                }
                if (Bb.installed(pkg, u)) {
                    have++;
                } else {
                    miss.add(new String[]{pkg, p.length > 2 ? p[2] : pkg, String.valueOf(u)});
                }
            }
            if (miss.size() == 0) {
                err("清单一致", "清单里的 " + have + " 个应用都在，没有缺的。");
                return;
            }
            StringBuilder sb = new StringBuilder();
            sb.append("清单共 ").append(have + miss.size()).append(" 个，缺 ").append(miss.size()).append(" 个：\n");
            for (int i = 0; i < miss.size() && i < 12; i++) {
                sb.append("· ").append(miss.get(i)[1]).append(" → ").append(spaceName(Integer.parseInt(miss.get(i)[2]))).append('\n');
            }
            if (miss.size() > 12) {
                sb.append("…还有 ").append(miss.size() - 12).append(" 个\n");
            }
            sb.append("\n私有目录里还在的安装包可以直接补装，不在的要重新导入。");
            new AlertDialog.Builder(this).setTitle("清单比对").setMessage(sb.toString())
                    .setPositiveButton("补装", new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int w) {
                            repairFromList(miss);
                        }
                    })
                    .setNegativeButton("知道了", null).show();
        } catch (Throwable t) {
            log("importList fail " + t);
            err("清单读不了", String.valueOf(t));
        }
    }

    void repairFromList(final ArrayList<String[]> miss) {
        say("正在补装…");
        Perf.bg(new Runnable() {
            public void run() {
                int ok = 0;
                int no = 0;
                for (int i = 0; i < miss.size(); i++) {
                    final String pkg = miss.get(i)[0];
                    final int u = Integer.parseInt(miss.get(i)[2]);
                    final File apk = privApk(pkg);
                    if (!apk.exists()) {
                        no++;
                        continue;
                    }
                    String r = Bb.install(apk, u);
                    if ("ok".equals(r)) {
                        ok++;
                    } else {
                        no++;
                    }
                }
                final int fo = ok;
                final int fn = no;
                dropApps();
                h.post(new Runnable() {
                    public void run() {
                        toast("补装 " + fo + " 个，缺包 " + fn + " 个");
                        renderContainer();
                        refresh();
                    }
                });
            }
        });
    }

    int biState = 0;
    long biAt;

    void builtinCard(LinearLayout body) {
        boolean modOk;
        boolean k32;
        if (biAt > 0 && System.currentTimeMillis() - biAt < 20000) {
            modOk = (biState & 1) != 0;
            k32 = (biState & 2) != 0;
        } else {
            try {
                int fzA = assetVC("fz.apk");
                int fxA = assetVC("fx.apk");
                int trA = assetVC("tr.apk");
                int fzH = Bb.moduleVC("com.tyxy.ga");
                int fxH = Bb.moduleVC("com.tyxy.fx");
                int trH = Bb.moduleVC("com.tyxy.tmod");
                boolean fzOk = fzH != -1 && (fzH <= 0 || fzH >= fzA);
                boolean fxOk = fxH != -1 && (fxH <= 0 || fxH >= fxA);
                boolean trOk = trH != -1 && (trH <= 0 || trH >= trA);
                modOk = fzOk && fxOk && trOk;
                k32 = kernel32();
                biState = (modOk ? 1 : 0) | (k32 ? 2 : 0);
                biAt = System.currentTimeMillis();
            } catch (Throwable t) {
                return;
            }
        }
        if (modOk && k32) {
            return;
        }
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(grad(mix(ac, 0xFF102820, 0.22f), CARD, 16));
        c.setPadding(dp(14), dp(12), dp(14), dp(11));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(9), 0, dp(2));
        c.setLayoutParams(lp);
        c.addView(text("只装这一个 App 就够", TXT, 13));
        c.addView(text("辅助 / 特效 / 翻译三个模块都在本应用里，打开应用时自动装进容器，不用你另外下。"
                + "只有 32 位内核要装到手机上一次（跑 32 位应用才需要）。", SUB, 10));
        c.addView(text((modOk ? "✓ " : "① ") + "容器内模块：" + (modOk ? "已是最新" : "落后或没装，需要补一次"), modOk ? ac : 0xFFFFC46B, 10));
        c.addView(text((k32 ? "✓ " : "② ") + "32 位内核：" + (k32 ? "已在手机上" : "还没装到手机"), k32 ? ac : 0xFFFFC46B, 10));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(8), 0, 0);
        if (!modOk) {
            Button b1 = actBtn("补齐模块", true, new View.OnClickListener() {
                public void onClick(View v) {
                    refreshAll();
                }
            });
            LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(0, dp(38), 1f);
            p1.setMargins(0, 0, dp(6), 0);
            b1.setLayoutParams(p1);
            row.addView(b1);
        }
        if (!k32) {
            Button b2 = actBtn("装 32 位内核", !modOk, new View.OnClickListener() {
                public void onClick(View v) {
                    installKernel();
                }
            });
            b2.setLayoutParams(new LinearLayout.LayoutParams(0, dp(38), 1f));
            row.addView(b2);
        }
        if (row.getChildCount() > 0) {
            c.addView(row);
        }
        body.addView(c);
    }

    void guideCard(LinearLayout body) {
        if (sp.getBoolean("guideDone", false)) {
            return;
        }
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(grad(mix(ac, 0xFF123027, 0.28f), CARD, 16));
        c.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(10), 0, dp(2));
        c.setLayoutParams(lp);
        c.addView(text("开始用之前，三件事", TXT, 13));
        int apkCount = visibleAppCount();
        c.addView(text((apkCount > 0 ? "✓" : "①") + " 导入第一个应用：本机页点「装入」，或右下角 ＋ 选文件", SUB, 10));
        c.addView(text((kernel32() ? "✓" : "②") + " 装 32 位内核：设置 → 32 位内核，装一次就够", SUB, 10));
        c.addView(text((overlayOk() ? "✓" : "③") + " 开悬浮窗：设置 → 悬浮球，开了随时随地进应用", SUB, 10));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(8), 0, 0);
        Button go = actBtn("去设置", true, new View.OnClickListener() {
            public void onClick(View v) {
                switchTab(2);
            }
        });
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(0, dp(38), 1f);
        gp.setMargins(0, 0, dp(6), 0);
        go.setLayoutParams(gp);
        row.addView(go);
        Button ok = actBtn("不再提示", false, new View.OnClickListener() {
            public void onClick(View v) {
                sp.edit().putBoolean("guideDone", true).commit();
                renderContainer();
            }
        });
        ok.setLayoutParams(new LinearLayout.LayoutParams(0, dp(38), 1f));
        row.addView(ok);
        c.addView(row);
        body.addView(c);
    }

    void spaceMenu(final int uid) {
        final boolean ex = expanded.contains(Integer.valueOf(uid));
        String[] items = new String[]{"给空间改名", "批量管理应用", ex ? "收起列表" : "全部展开", "空间颜色", uid > 0 ? "删除这个空间" : "主空间不能删"};
        sheet(spaceName(uid), items, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (d != null) {
                    d.dismiss();
                }
                if (w == 0) {
                    renameSpace(uid);
                } else if (w == 1) {
                    batchEnter(uid);
                } else if (w == 2) {
                    if (ex) {
                        expanded.remove(Integer.valueOf(uid));
                    } else {
                        expanded.add(Integer.valueOf(uid));
                    }
                    renderContainer();
                } else if (w == 3) {
                    spaceColor(uid);
                } else if (w == 4) {
                    if (uid > 0) {
                        delSpace(uid);
                    } else {
                        toast("主空间删不了");
                    }
                }
            }
        });
    }

    void batchEnter(int uid) {
        batchMode = true;
        batchUser = uid;
        picked.clear();
        renderContainer();
    }

    void batchExit() {
        batchMode = false;
        picked.clear();
        renderContainer();
    }

    void batchScopePick(final boolean add) {
        if (picked.isEmpty()) {
            toast("先在下面勾选应用");
            return;
        }
        final String[] pk = new String[]{"com.tyxy.ga", "com.tyxy.fx", "com.tyxy.tmod"};
        String[] nm = new String[]{"辅助模块（勾上就注入）", "触控特效", "翻译模块"};
        pickSheet(add ? "勾进哪个模块的作用域" : "从哪个模块的作用域撤掉", nm, 0, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                batchScope(pk[w], add);
            }
        });
    }

    void batchGroupPick(final boolean clear) {
        if (picked.isEmpty()) {
            toast("先在下面勾选应用");
            return;
        }
        final ArrayList<String> gs = Grp.list();
        final ArrayList<String> items = new ArrayList<String>();
        for (int i = 0; i < gs.size(); i++) {
            items.add(gs.get(i));
        }
        items.add("新建分组…");
        pickSheet(clear ? "把选中的 " + picked.size() + " 个设为不分组" : "把选中的 " + picked.size() + " 个放进哪个分组",
                clear ? new String[]{"确认不分组", "取消"} : items.toArray(new String[0]), 0, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        if (clear) {
                            if (w != 0) {
                                return;
                            }
                            int n = 0;
                            for (java.util.Iterator<String> it = picked.iterator(); it.hasNext(); ) {
                                String pk = it.next();
                                if (Grp.of(pk).length() > 0) {
                                    Grp.set(pk, "");
                                    n++;
                                }
                            }
                            toast("已把 " + n + " 个设为不分组");
                            renderContainer();
                            return;
                        }
                        if (w == items.size() - 1) {
                            askText("新建分组", "比如：游戏、工作、测试", "", new Tx() {
                                public void ok(String s) {
                                    String g = s == null ? "" : s.trim();
                                    if (g.length() == 0) {
                                        return;
                                    }
                                    Grp.addGroup(g);
                                    batchGroup(g);
                                }
                            });
                        } else {
                            batchGroup(items.get(w));
                        }
                    }
                });
    }

    void batchGroup(String g) {
        int n = 0;
        for (java.util.Iterator<String> it = picked.iterator(); it.hasNext(); ) {
            Grp.set(it.next(), g);
            n++;
        }
        Audit.log("批量分组：" + n + " 个 → " + (g.length() == 0 ? "不分组" : g));
        toast("已把 " + n + " 个放进「" + g + "」");
        renderContainer();
    }

    void batchScope(String mp, boolean add) {
        try {
            String cur = sp.getString("sc_" + mp, "");
            java.util.LinkedHashSet<String> set = new java.util.LinkedHashSet<String>();
            if ("*".equals(cur)) {
                ArrayList<Integer> us = Bb.users();
                for (int i = 0; i < us.size(); i++) {
                    ArrayList<String[]> li = apps(us.get(i).intValue());
                    for (int j = 0; j < li.size(); j++) {
                        set.add(li.get(j)[0]);
                    }
                }
            } else if (cur.length() > 0 && !"none".equals(cur)) {
                String[] it = cur.split(",");
                for (int i = 0; i < it.length; i++) {
                    String t = it[i].trim();
                    if (t.length() > 0) {
                        set.add(t);
                    }
                }
            }
            int n = 0;
            for (java.util.Iterator<String> pi = picked.iterator(); pi.hasNext(); ) {
                String pk = pi.next();
                if (add) {
                    if (!hasPkg(set, pk) && set.add(pk)) {
                        n++;
                    }
                } else {
                    if (dropPkg(set, pk) > 0) {
                        n++;
                    }
                }
            }
            StringBuilder sb = new StringBuilder();
            int k = 0;
            for (java.util.Iterator<String> it = set.iterator(); it.hasNext(); ) {
                if (k++ > 0) {
                    sb.append(',');
                }
                sb.append(it.next());
            }
            sp.edit().putString("sc_" + mp, sb.length() == 0 ? "none" : sb.toString()).commit();
            writeScope();
            String nm = mp.equals("com.tyxy.ga") ? "辅助" : mp.equals("com.tyxy.fx") ? "特效" : "翻译";
            toast((add ? "已勾进" : "已撤出") + nm + "作用域 " + n + " 个 · 重启容器应用生效");
            renderContainer();
        } catch (Throwable t) {
            toast("批量作用域失败：" + t);
        }
    }

    void renderBatch(LinearLayout body) {
        LinearLayout hd = new LinearLayout(this);
        hd.setGravity(Gravity.CENTER_VERTICAL);
        hd.setPadding(0, dp(6), 0, dp(2));
        hd.addView(text("批量 · " + spaceName(batchUser), TXT, 15), new LinearLayout.LayoutParams(0, -2, 1f));
        Button out = chip("退出", false);
        out.setTextSize(11);
        out.setLayoutParams(new LinearLayout.LayoutParams(dp(58), dp(32)));
        out.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                batchExit();
            }
        });
        hd.addView(out);
        body.addView(hd);

        final TextView cnt = text("已选 0 个", SUB, 10);
        body.addView(cnt);

        LinearLayout r1 = new LinearLayout(this);
        r1.setOrientation(LinearLayout.HORIZONTAL);
        r1.setPadding(0, dp(8), 0, dp(4));
        Button all = chip("全选", false);
        all.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                ArrayList<String[]> li = apps(batchUser);
                for (int i = 0; i < li.size(); i++) {
                    if (isBuiltin(li.get(i)[0]) || !grpOk(li.get(i)[0])) {
                        continue;
                    }
                    picked.add(li.get(i)[0]);
                }
                renderContainer();
            }
        });
        r1.addView(all);
        Button none = chip("清空选择", false);
        none.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                picked.clear();
                renderContainer();
            }
        });
        r1.addView(none);
        body.addView(r1);

        LinearLayout r2 = new LinearLayout(this);
        r2.setOrientation(LinearLayout.HORIZONTAL);
        r2.setPadding(0, dp(2), 0, dp(6));
        Button mv = chip("迁移到", false);
        mv.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                batchMigrate();
            }
        });
        r2.addView(mv);
        Button st = chip("停止", false);
        st.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                batchRun(3);
            }
        });
        r2.addView(st);
        Button cl = chip("清数据", false);
        cl.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                batchRun(1);
            }
        });
        r2.addView(cl);
        Button un = chip("卸载", true);
        un.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                batchRun(2);
            }
        });
        r2.addView(un);

        body.addView(r2);

        LinearLayout r3 = new LinearLayout(this);
        r3.setOrientation(LinearLayout.HORIZONTAL);
        r3.setPadding(0, dp(2), 0, dp(6));
        Button sa = chip("勾作用域", false);
        sa.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                batchScopePick(true);
            }
        });
        r3.addView(sa);
        Button sr = chip("撤作用域", false);
        sr.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                batchScopePick(false);
            }
        });
        r3.addView(sr);
        Button rb = chip("重启选中的", false);
        rb.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                batchRun(4);
            }
        });
        r3.addView(rb);
        body.addView(r3);

        LinearLayout r4 = new LinearLayout(this);
        r4.setOrientation(LinearLayout.HORIZONTAL);
        r4.setPadding(0, dp(2), 0, dp(6));
        Button sg = chip("设分组", false);
        sg.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                batchGroupPick(false);
            }
        });
        r4.addView(sg);
        Button cg = chip("取消分组", false);
        cg.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                batchGroupPick(true);
            }
        });
        r4.addView(cg);
        Button al = chip("全选这一组", false);
        al.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                ArrayList<String[]> li2 = apps(batchUser);
                int n2 = 0;
                for (int i2 = 0; i2 < li2.size(); i2++) {
                    String pk2 = li2.get(i2)[0];
                    if (isBuiltin(pk2) || !grpOk(pk2)) {
                        continue;
                    }
                    if (picked.add(pk2)) {
                        n2++;
                    }
                }
                toast("这一组全选 +" + n2);
                renderContainer();
            }
        });
        r4.addView(al);
        body.addView(r4);

        LinearLayout r5 = new LinearLayout(this);
        r5.setOrientation(LinearLayout.HORIZONTAL);
        r5.setPadding(0, dp(2), 0, dp(6));
        Button ex = chip("导出 APK", false);
        ex.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                batchExport();
            }
        });
        r5.addView(ex);
        body.addView(r5);

        ArrayList<String[]> li = apps(batchUser);
        ArrayList<String[]> show = new ArrayList<String[]>();
        for (int i = 0; i < li.size(); i++) {
            if (isBuiltin(li.get(i)[0])) {
                continue;
            }
            if (!grpOk(li.get(i)[0])) {
                continue;
            }
            String lb = li.get(i)[1];
            if (lb == null || lb.length() == 0) {
                lb = labelOfPkg(li.get(i)[0]);
            }
            show.add(new String[]{li.get(i)[0], lb});
        }
        Collections.sort(show, new Comparator<String[]>() {
            public int compare(String[] a, String[] b) {
                return a[1].compareToIgnoreCase(b[1]);
            }
        });
        for (int i = 0; i < show.size(); i++) {
            final String pkg = show.get(i)[0];
            final String lb = show.get(i)[1];
            final boolean on = picked.contains(pkg);
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(ripple(on ? mix(ac, CARD, 0.22f) : CARD, 14));
            row.setPadding(dp(10), dp(9), dp(10), dp(9));
            LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2);
            rl.setMargins(0, dp(4), 0, 0);
            row.setLayoutParams(rl);
            final TextView mk = text(on ? "☑" : "☐", on ? ac : SUB, 17);
            mk.setPadding(0, 0, dp(10), 0);
            row.addView(mk);
            ImageView iv = new ImageView(this);
            Drawable dr = iconOf(pkg);
            if (dr != null) {
                iv.setImageDrawable(dr);
            }
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(32), dp(32));
            ilp.setMargins(0, 0, dp(9), 0);
            row.addView(iv, ilp);
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.addView(text(lb, TXT, 13));
            col.addView(text(pkg, SUB, 9));
            row.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
            row.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (picked.contains(pkg)) {
                        picked.remove(pkg);
                        mk.setText("☐");
                        mk.setTextColor(SUB);
                    } else {
                        picked.add(pkg);
                        mk.setText("☑");
                        mk.setTextColor(ac);
                    }
                    cnt.setText("已选 " + picked.size() + " 个");
                }
            });
            body.addView(row);
        }
        if (show.size() == 0) {
            body.addView(text("这个空间里没有应用", SUB, 11));
        }
        cnt.setText("已选 " + picked.size() + " 个");
    }

    void batchRun(final int kind) {
        if (picked.isEmpty()) {
            toast("先勾几个应用");
            return;
        }
        String what = kind == 2 ? "卸载" : (kind == 3 ? "停止" : (kind == 4 ? "重启" : "清空数据"));
        new AlertDialog.Builder(this).setTitle(what + " " + picked.size() + " 个")
                .setMessage("只影响「" + spaceName(batchUser) + "」里的这些应用，其他空间不动。")
                .setPositiveButton(what, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        final ArrayList<String> ls = new ArrayList<String>(picked);
                        say("正在处理…");
                        Perf.bg(new Runnable() {
                            public void run() {
                                int ok = 0;
                                for (int i = 0; i < ls.size(); i++) {
                                    boolean r;
                                    if (kind == 2) {
                                        r = Bb.uninstall(ls.get(i), batchUser);
                                    } else if (kind == 3) {
                                        r = Bb.stop(ls.get(i), batchUser);
                                    } else if (kind == 4) {
                                        Bb.stop(ls.get(i), batchUser);
                                        try {
                                            Thread.sleep(180);
                                        } catch (Throwable t) {
                                        }
                                        r = Bb.launch(ls.get(i), batchUser);
                                    } else {
                                        r = Bb.clear(ls.get(i), batchUser);
                                    }
                                    if (r) {
                                        ok++;
                                    }
                                }
                                final int f = ok;
                                dropApps();
                                h.post(new Runnable() {
                                    public void run() {
                                        toast("完成 " + f + " / " + ls.size());
                                        picked.clear();
                                        renderContainer();
                                        refresh();
                                    }
                                });
                            }
                        });
                    }
                })
                .setNegativeButton("取消", null).show();
    }

    void batchMigrate() {
        if (picked.isEmpty()) {
            toast("先勾几个应用");
            return;
        }
        final ArrayList<Integer> us = Bb.users();
        String[] items = new String[us.size()];
        for (int i = 0; i < us.size(); i++) {
            int u = us.get(i).intValue();
            items[i] = (u == batchUser ? "（现在这里）" : "→ ") + spaceName(u);
        }
        new AlertDialog.Builder(this).setTitle("把 " + picked.size() + " 个迁到").setItems(items, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                d.dismiss();
                final int to = us.get(w).intValue();
                if (to == batchUser) {
                    toast("已经在这个空间");
                    return;
                }
                final ArrayList<String> ls = new ArrayList<String>(picked);
                say("正在迁移…");
                Perf.bg(new Runnable() {
                    public void run() {
                        int ok = 0;
                        int miss = 0;
                        for (int i = 0; i < ls.size(); i++) {
                            String pkg = ls.get(i);
                            File apk = apkFor(pkg);
                            if (!apk.exists() || Bb.installed(pkg, to)) {
                                miss++;
                                log("migrate skip " + pkg + " apk=" + apk.exists() + " has=" + Bb.installed(pkg, to));
                                continue;
                            }
                            String r = Bb.install(apk, to);
                            if ("ok".equals(r)) {
                                Bb.uninstall(pkg, batchUser);
                                ok++;
                            } else {
                                miss++;
                                log("migrate fail " + pkg + " -> " + r);
                            }
                        }
                        final int f = ok;
                        final int fm = miss;
                        if (fm > 0) {
                            h.post(new Runnable() {
                                public void run() {
                                    toast("迁好 " + f + " 个 · 有 " + fm + " 个跳过（安装包不在本机，或目标空间已经有了）");
                                }
                            });
                        }
                        dropApps();
                        h.post(new Runnable() {
                            public void run() {
                                toast("迁到 " + spaceName(to) + " " + f + " 个");
                                picked.clear();
                                renderContainer();
                                refresh();
                            }
                        });
                    }
                });
            }
        }).show();
    }

    void batchExport() {
        if (picked.isEmpty()) {
            toast("先勾几个应用");
            return;
        }
        final ArrayList<String> ls = new ArrayList<String>(picked);
        new AlertDialog.Builder(this).setTitle("导出 APK " + ls.size() + " 个")
                .setMessage("安装包会复制到 LizardBox/export，按包名命名。")
                .setPositiveButton("导出", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        say("正在导出…");
                        Perf.bg(new Runnable() {
                            public void run() {
                                File dir = new File(Environment.getExternalStorageDirectory(), "LizardBox/export");
                                if (!dir.exists()) {
                                    dir.mkdirs();
                                }
                                int ok = 0;
                                int miss = 0;
                                for (int i = 0; i < ls.size(); i++) {
                                    String pkg = ls.get(i);
                                    File src = apkFor(pkg);
                                    try {
                                        if (src.exists() && src.length() > 1024) {
                                            copy(src, new File(dir, pkg + ".apk"));
                                            ok++;
                                        } else {
                                            miss++;
                                        }
                                    } catch (Throwable t) {
                                        miss++;
                                        log("batchExport fail " + pkg + " " + t);
                                    }
                                }
                                final int f = ok;
                                final int fm = miss;
                                h.post(new Runnable() {
                                    public void run() {
                                        toast("导出 " + f + " 个" + (fm > 0 ? " · " + fm + " 个找不到安装包" : ""));
                                    }
                                });
                            }
                        });
                    }
                })
                .setNegativeButton("取消", null).show();
    }

    Dialog pageDlg;
    LinearLayout pageBody;

    void openPage(String title) {
        openPage(title, true);
    }

    void openPage(String title, boolean withBack) {
        if (pageDlg != null && pageDlg.isShowing()) {
            pageDlg.dismiss();
        }
        pageDlg = new Dialog(this, android.R.style.Theme_DeviceDefault_Light_NoActionBar);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        LinearLayout hd = new LinearLayout(this);
        hd.setOrientation(LinearLayout.HORIZONTAL);
        hd.setGravity(Gravity.CENTER_VERTICAL);
        hd.setPadding(dp(16), dp(16), dp(12), dp(8));
        hd.addView(text(title, TXT, 19), new LinearLayout.LayoutParams(0, -2, 1f));
        Button cl = chip("‹ 返回", false);
        cl.setLayoutParams(new LinearLayout.LayoutParams(dp(72), dp(34)));
        cl.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                closePage();
            }
        });
        if (withBack) {
            hd.addView(cl);
        } else {
            hd.addView(new TextView(this), new LinearLayout.LayoutParams(dp(2), dp(2)));
        }
        root.addView(hd);
        ScrollView sc = new ScrollView(this);
        pageBody = new LinearLayout(this);
        pageBody.setOrientation(LinearLayout.VERTICAL);
        pageBody.setPadding(dp(14), 0, dp(14), dp(24));
        sc.addView(pageBody);
        root.addView(sc, new LinearLayout.LayoutParams(-1, 0, 1f));
        pageDlg.setContentView(root);
        pageDlg.show();
    }

    void closePage() {
        try {
            if (pageDlg != null) {
                pageDlg.dismiss();
            }
        } catch (Throwable t) {
        }
    }

    String verStr(PackageInfo pi) {
        if (pi == null) {
            return "?";
        }
        return pi.versionName + " (" + pi.versionCode + ")";
    }

    void updatePage() {
        openPage("应用升级");
        final LinearLayout b = pageBody;
        b.addView(text("正在比对容器版本和本机版本…", SUB, 12));
        h.postDelayed(new Runnable() {
            public void run() {
                try {
                    fillUpdates(b);
                } catch (Throwable t) {
                    log("update page fail " + t);
                }
            }
        }, 60);
    }

    void fillUpdates(LinearLayout b) {
        b.removeAllViews();
        b.addView(text("只看同一个包名：本机版本比容器里高的才会列出来。更新是覆盖安装，容器里的数据保留。", SUB, 11));
        final PackageManager pm = getPackageManager();
        final ArrayList<String[]> rows = new ArrayList<String[]>();
        ArrayList<Integer> us = Bb.users();
        for (int i = 0; i < us.size(); i++) {
            int u = us.get(i).intValue();
            ArrayList<String[]> app = Bb.installedApps(u);
            for (int k = 0; k < app.size(); k++) {
                String pkg = app.get(k)[0];
                String lb = app.get(k)[1];
                if (lb == null || lb.length() == 0) {
                    lb = pkg;
                }
                File keep = privApk(pkg);
                if (!keep.exists()) {
                    continue;
                }
                PackageInfo cp = null;
                PackageInfo lp = null;
                try {
                    cp = pm.getPackageArchiveInfo(keep.getAbsolutePath(), 0);
                } catch (Throwable t) {
                }
                try {
                    lp = pm.getPackageInfo(pkg, 0);
                } catch (Throwable t) {
                }
                if (cp == null || lp == null) {
                    continue;
                }
                if (lp.versionCode <= cp.versionCode) {
                    continue;
                }
                String src = lp.applicationInfo == null ? null : lp.applicationInfo.sourceDir;
                if (src == null) {
                    continue;
                }
                rows.add(new String[]{pkg, lb, String.valueOf(u), verStr(cp), verStr(lp), src});
            }
        }
        if (rows.size() == 0) {
            b.addView(text("没有可更新的应用。容器里的版本都不比本机旧。", TXT, 13));
            Button rf = chip("重新比对", false);
            rf.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    updatePage();
                }
            });
            b.addView(rf);
            return;
        }
        b.addView(text("共 " + rows.size() + " 个可更新", acl, 12));
        for (int i = 0; i < rows.size(); i++) {
            final String pkg = rows.get(i)[0];
            final String lb = rows.get(i)[1];
            final int u = Integer.parseInt(rows.get(i)[2]);
            final String src = rows.get(i)[5];
            View c = card(lb, "空间 " + spaceName(u) + "　" + rows.get(i)[3] + " → " + rows.get(i)[4], iconOf(pkg), "更新", new View.OnClickListener() {
                public void onClick(View v) {
                    closePage();
                    toast("正在更新 " + lb);
                    install(new File(src), pkg, lb, u);
                }
            }, i);
            b.addView(c);
        }
    }

    void localAction(final String pkg, final String label, final String src, final boolean split) {
        if (!boxed.contains(pkg)) {
            chooseSpace(new File(src), pkg, label);
            return;
        }
        final ArrayList<Integer> us = Bb.users();
        String[] items = new String[us.size() + 2];
        items[0] = "再开一份（选个空间）";
        items[1] = "更新容器里的版本";
        for (int i = 0; i < us.size(); i++) {
            int id = us.get(i).intValue();
            items[i + 2] = "打开「" + spaceName(id) + "」里的";
        }
        new AlertDialog.Builder(this).setTitle(label + "（已在容器）").setItems(items, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                d.dismiss();
                if (w == 0) {
                    chooseSpace(new File(src), pkg, label);
                } else if (w == 1) {
                    if (split) {
                        toast("分卷包装不进容器");
                        return;
                    }
                    PackageManager pm = getPackageManager();
                    for (int i = 0; i < us.size(); i++) {
                        int u = us.get(i).intValue();
                        if (Bb.installed(pkg, u)) {
                            install(new File(src), pkg, label, u);
                        }
                    }
                } else {
                    int u = us.get(w - 2).intValue();
                    if (Bb.installed(pkg, u)) {
                        open(pkg, u);
                    } else {
                        toast("这个空间里没有，先装一份");
                    }
                }
            }
        }).show();
    }

    void logPage() {
        openPage("运行日志");
        final LinearLayout b = pageBody;
        final int[] mode = new int[]{0};
        final String[] names = new String[]{"全部", "错误", "崩溃", "失败"};
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        final Button[] chips = new Button[names.length];
        for (int i = 0; i < names.length; i++) {
            final int k = i;
            Button c = chip(names[i], i == 0);
            c.setTextSize(11);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(34), 1f);
            lp.setMargins(dp(2), 0, dp(2), 0);
            c.setLayoutParams(lp);
            c.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    mode[0] = k;
                    for (int j = 0; j < chips.length; j++) {
                        chips[j].setBackground(chipBg(j == k));
                        chips[j].setTextColor(j == k ? BG : TXT);
                    }
                    fillLog(b, mode[0]);
                }
            });
            chips[i] = c;
            row.addView(c);
        }
        b.addView(row);
        LinearLayout acts = new LinearLayout(this);
        acts.setOrientation(LinearLayout.HORIZONTAL);
        String[] an = new String[]{"刷新", "复制", "导出", "清空"};
        for (int i = 0; i < an.length; i++) {
            final int k = i;
            Button c = chip(an[i], false);
            c.setTextSize(11);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(36), 1f);
            lp.setMargins(dp(2), dp(6), dp(2), dp(6));
            c.setLayoutParams(lp);
            c.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (k == 0) {
                        fillLog(b, mode[0]);
                    } else if (k == 1) {
                        copyLog(mode[0]);
                    } else if (k == 2) {
                        err("已导出", exportLog());
                    } else {
                        clearLog();
                        fillLog(b, mode[0]);
                        toast("日志已清空");
                    }
                }
            });
            acts.addView(c);
        }
        b.addView(acts);
        fillLog(b, 0);
    }

    String logText(int mode) {
        String all = readLog();
        if (mode == 0 || all == null) {
            return all == null ? "" : all;
        }
        StringBuilder sb = new StringBuilder();
        String[] lines = all.split("\n");
        for (int i = 0; i < lines.length; i++) {
            String l = lines[i];
            boolean hit;
            if (mode == 1) {
                hit = l.contains("fail") || l.contains("error") || l.contains("失败") || l.contains("异常") || l.contains("ERR");
            } else if (mode == 2) {
                hit = l.contains("CRASH") || l.contains("Exception") || l.contains("崩溃");
            } else {
                hit = l.contains("status=") || l.contains("installer") || l.contains("内核");
            }
            if (hit) {
                sb.append(l).append('\n');
            }
        }
        return sb.length() == 0 ? "（这一类没有内容）" : sb.toString();
    }

    void fillLog(LinearLayout b, int mode) {
        for (int i = b.getChildCount() - 1; i >= 0; i--) {
            View v = b.getChildAt(i);
            if (v instanceof TextView && "logview".equals(v.getTag())) {
                b.removeViewAt(i);
            }
        }
        TextView tv = new TextView(this);
        tv.setTag("logview");
        tv.setText(logText(mode));
        tv.setTextSize(10);
        tv.setTextColor(0xFFBFE3D6);
        tv.setTypeface(android.graphics.Typeface.MONOSPACE);
        tv.setTextIsSelectable(true);
        tv.setPadding(dp(10), dp(10), dp(10), dp(10));
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFF0C1714);
        g.setCornerRadius(dp(10));
        tv.setBackground(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(6), 0, 0);
        tv.setLayoutParams(lp);
        b.addView(tv);
    }

    void copyLog(int mode) {
        try {
            android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(android.content.ClipData.newPlainText("log", logText(mode)));
            toast("已复制到剪贴板");
        } catch (Throwable t) {
            toast("复制失败：" + t);
        }
    }

    String readSmall(File f) {
        try {
            if (f == null || !f.isFile()) {
                return "";
            }
            return Io.readTextAll(f, 65536);
        } catch (Throwable t) {
            return "";
        }
    }

    File scopeFile() {
        return new File(Environment.getExternalStorageDirectory(), "LizardBox/xp_scope.txt");
    }

    java.util.HashSet<String> scopeGhost() {
        java.util.HashSet<String> out = new java.util.HashSet<String>();
        try {
            java.util.HashSet<String> inst = new java.util.HashSet<String>();
            ArrayList<String[]> en = scopeEntries();
            for (int i = 0; i < en.size(); i++) {
                inst.add(en.get(i)[0]);
            }
            if (inst.size() == 0) {
                return out;
            }
            String txt = readSmall(scopeFile());
            String[] ls = txt.split("\n");
            for (int i = 0; i < ls.length; i++) {
                String line = ls[i].trim();
                int k = line.indexOf('=');
                if (k <= 0) {
                    continue;
                }
                String val = line.substring(k + 1).trim();
                if ("*".equals(val) || "none".equals(val) || val.length() == 0) {
                    continue;
                }
                String[] its = val.split(",");
                for (int j = 0; j < its.length; j++) {
                    String o = its[j].trim();
                    int q = o.indexOf('@');
                    if (q > 0) {
                        o = o.substring(0, q);
                    }
                    if (o.length() > 0 && !inst.contains(o)) {
                        out.add(o);
                    }
                }
            }
        } catch (Throwable t) {
        }
        return out;
    }

    String pruneScope() {
        File f = scopeFile();
        if (!f.isFile()) {
            return "没有作用域文件，不用清";
        }
        java.util.HashSet<String> inst = new java.util.HashSet<String>();
        try {
            ArrayList<String[]> en = scopeEntries();
            for (int i = 0; i < en.size(); i++) {
                inst.add(en.get(i)[0]);
            }
        } catch (Throwable t) {
        }
        if (inst.size() == 0) {
            return "读不到容器应用清单，先别清";
        }
        String txt = readSmall(f);
        StringBuilder sb = new StringBuilder();
        int rm = 0;
        String[] ls = txt.split("\n");
        for (int i = 0; i < ls.length; i++) {
            String line = ls[i].trim();
            if (line.length() == 0) {
                continue;
            }
            int k = line.indexOf('=');
            if (k <= 0) {
                sb.append(line).append('\n');
                continue;
            }
            String pk = line.substring(0, k).trim();
            String val = line.substring(k + 1).trim();
            if ("*".equals(val) || "none".equals(val) || val.length() == 0) {
                sb.append(pk).append('=').append(val).append('\n');
                continue;
            }
            String[] its = val.split(",");
            StringBuilder keep = new StringBuilder();
            for (int j = 0; j < its.length; j++) {
                String o = its[j].trim();
                if (o.length() == 0) {
                    continue;
                }
                String base = o;
                int q = o.indexOf('@');
                if (q > 0) {
                    base = o.substring(0, q);
                }
                if (!inst.contains(base)) {
                    rm++;
                    continue;
                }
                if (keep.length() > 0) {
                    keep.append(',');
                }
                keep.append(o);
            }
            sb.append(pk).append('=').append(keep.toString()).append('\n');
        }
        if (rm == 0) {
            return "作用域里没有失效包，不用清";
        }
        try {
            Io.writeAtomic(f, Io.u8(sb.toString()));
            writeScope();
            return "已清掉 " + rm + " 个容器里没装的包名";
        } catch (Throwable t) {
            return "清理失败：" + t;
        }
    }

    void injPage() {
        openPage("注入自检");
        final LinearLayout b = pageBody;
        b.addView(text("查的是容器内核此刻的真实状态，不是本软件的开关记录。模块注入不进来时，先看这里哪一项不对。", SUB, 11));
        final boolean xp = Bb.xpOn();
        b.addView(envRow("全局 XP", xp ? "已开" : "关着 · 模块一定不注入", xp));
        final java.util.ArrayList<String[]> ms = Bb.modules();
        b.addView(envRow("已装模块", ms.size() + " 个" + (ms.size() >= 2 ? "" : " · 少于 2 个，点下面重装"), ms.size() >= 2));
        for (int i = 0; i < ms.size(); i++) {
            String[] mo = ms.get(i);
            boolean on = "1".equals(mo[4]);
            String nm = mo[1] == null || mo[1].length() == 0 ? mo[0] : mo[1];
            b.addView(envRow(nm, (on ? "启用" : "停用") + " · 作用域 " + scopeText(mo[0]), on));
        }
        String sc = "";
        try {
            File f = new File(Environment.getExternalStorageDirectory(), "LizardBox/xp_scope.txt");
            if (f.exists()) {
                sc = Io.readTextAll(f, 262144).trim();
            }
        } catch (Throwable t) {
            sc = "读不到（存储权限或文件不存在）";
        }
        if (sc.length() > 160) {
            sc = sc.substring(0, 160) + "…";
        }
        b.addView(envRow("作用域文件", sc.length() == 0 ? "没有这份文件 · 等于全部应用都注入" : sc, sc.length() == 0));
        final java.util.HashSet<String> gh = scopeGhost();
        StringBuilder gs = new StringBuilder();
        java.util.Iterator<String> gi = gh.iterator();
        int gn = 0;
        while (gi.hasNext()) {
            if (gn >= 6) {
                gs.append(" …共 ").append(gh.size()).append(" 个");
                break;
            }
            if (gs.length() > 0) {
                gs.append("、");
            }
            gs.append(gi.next());
            gn++;
        }
        b.addView(envRow("作用域里的失效包", gh.size() == 0 ? "没有 · 写的包都还在容器里" : (gh.size() + " 个 · " + gs.toString()), gh.size() == 0));
        if (gh.size() > 0) {
            Button pg = chip("清掉这 " + gh.size() + " 个失效包名", false);
            pg.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    final String msg = pruneScope();
                    dlg("清理结果", msg, "好", null, null);
                    injPage();
                }
            });
            LinearLayout.LayoutParams pglp = new LinearLayout.LayoutParams(-1, dp(38));
            pglp.setMargins(0, dp(4), 0, dp(2));
            pg.setLayoutParams(pglp);
            b.addView(pg);
        }
        java.util.ArrayList<Integer> us = Bb.users();
        int apps = 0;
        for (int i = 0; i < us.size(); i++) {
            apps += Bb.count(us.get(i).intValue());
        }
        b.addView(envRow("容器应用总数", apps + " 个 · " + us.size() + " 个空间", apps > 0));
        b.addView(envRow("后台线程池", Perf.stat(), true));
        final java.util.ArrayList<String> miss = new java.util.ArrayList<String>();
        try {
            java.util.ArrayList<String[]> en0 = scopeEntries();
            for (int i = 0; i < en0.size(); i++) {
                int u0 = Integer.parseInt(en0.get(i)[1]);
                if (!inScope("com.tyxy.ga", en0.get(i)[0], u0)) {
                    miss.add(en0.get(i)[2]);
                }
            }
        } catch (Throwable t) {
        }
        b.addView(envRow("没勾进辅助模块的应用", miss.size() == 0 ? "没有 · 全部应用都会注入" : (miss.size() + " 个 · " + missText(miss, 6)), miss.size() == 0));
        if (miss.size() > 0) {
            Button mf = chip("去把 " + miss.size() + " 个勾上", false);
            mf.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    closePage();
                    scopePage("com.tyxy.ga");
                }
            });
            LinearLayout.LayoutParams mflp = new LinearLayout.LayoutParams(-1, dp(38));
            mflp.setMargins(0, dp(4), 0, dp(2));
            mf.setLayoutParams(mflp);
            b.addView(mf);
        }
        b.addView(text("注入的三条硬条件：全局 XP 开着、模块处于启用、目标应用在这个模块的作用域里。三条都对还看不到球，就点「一键修复注入」，再重启那个应用。", SUB, 11));
        Button fx = chip("一键修复注入", true);
        fx.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Bb.xp(true);
                setMod("com.tyxy.ga", true);
                setMod("com.tyxy.fx", true);
                Bb.moduleSet("com.tyxy.ga", true);
                Bb.moduleSet("com.tyxy.fx", true);
                sp.edit().putBoolean("fz", true).putBoolean("fx", true).commit();
                toast("已重装并全部打开 · 重启容器里的那个应用再看");
                closePage();
                injPage();
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(42));
        lp.setMargins(0, dp(10), 0, 0);
        fx.setLayoutParams(lp);
        b.addView(fx);
        Button rs = chip("重启当前空间所有应用", false);
        rs.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                int n = 0;
                java.util.ArrayList<Integer> us2 = Bb.users();
                for (int i = 0; i < us2.size(); i++) {
                    int u = us2.get(i).intValue();
                    java.util.ArrayList<String[]> li = Bb.installedApps(u);
                    for (int j = 0; j < li.size(); j++) {
                        if (Bb.stop(li.get(j)[0], u)) {
                            n++;
                        }
                    }
                }
                toast("停了 " + n + " 个 · 重新点开应用就会重新注入");
            }
        });
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(-1, dp(42));
        lp2.setMargins(0, dp(8), 0, 0);
        rs.setLayoutParams(lp2);
        b.addView(rs);
    }

    void envPage() {
        openPage("环境自检");
        LinearLayout b = pageBody;
        b.addView(text("只做检测，不动系统文件。红色项说明当前环境可能被目标应用看出来，按建议打开对应开关后再试。", SUB, 11));
        String[] suPath = new String[]{"/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su", "/system/bin/.ext/.su", "/data/local/xbin/su"};
        boolean su = false;
        for (int i = 0; i < suPath.length; i++) {
            if (new File(suPath[i]).exists()) {
                su = true;
                break;
            }
        }
        boolean magisk = new File("/data/adb/magisk").exists() || new File("/data/adb/modules").exists() || new File("/sbin/.magisk").exists();
        boolean xpJar = new File("/system/framework/XposedBridge.jar").exists();
        boolean testKeys = Build.TAGS != null && Build.TAGS.contains("test-keys");
        b.addView(envRow("su 二进制", su ? "找到 " + suPath[0] + " 一类文件" : "没有", !su));
        b.addView(envRow("Magisk / 模块目录", magisk ? "存在 magisk 痕迹" : "没有", !magisk));
        b.addView(envRow("Xposed 框架文件", xpJar ? "系统里有 XposedBridge.jar" : "没有", !xpJar));
        b.addView(envRow("系统签名", testKeys ? "test-keys（非官方签名）" : "release-keys", !testKeys));
        b.addView(envRow("隐藏 Root 开关", (Bb.cfgGet("HideRoot") ? "开（会挡 XP 模块，建议关）" : "关（建议）") + " · 内核读到：" + (Bb.realHideRoot() ? "已生效" : "未生效"), Bb.cfgGet("HideRoot")));
        b.addView(envRow("隐藏 XP 开关", (Bb.cfgGet("HideXposed") ? "开（会挡 XP 模块，建议关）" : "关（建议）") + " · 内核读到：" + (Bb.realHideXposed() ? "已生效" : "未生效"), Bb.cfgGet("HideXposed")));
        b.addView(envRow("进程守护", Bb.cfgGet("DaemonEnable") ? "开" : "关（建议开）", Bb.cfgGet("DaemonEnable")));
        int risk = 0;
        if (su) {
            risk++;
        }
        if (magisk) {
            risk++;
        }
        if (xpJar) {
            risk++;
        }
        if (!Bb.cfgGet("HideRoot")) {
            risk++;
        }
        if (!Bb.cfgGet("HideXposed")) {
            risk++;
        }
        b.addView(text("", SUB, 4));
        b.addView(text(risk == 0 ? "当前没有发现明显痕迹。" : "有 " + risk + " 项可能暴露环境。", risk == 0 ? acl : 0xFFFFB86B, 13));
        b.addView(text("提示：本机确实 root / 装了 Magisk 的话，容器只能尽量在容器内应用进程里抹掉这些路径的可见性；系统层面上的 su 文件、Magisk 目录本身无法靠这个应用删除。真要干净，得在系统侧处理。", SUB, 11));
        Button fx = chip("一键打开三个隐藏开关", true);
        fx.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Bb.cfgSet("HideRoot", true);
                Bb.cfgSet("HideXposed", true);
                Bb.cfgSet("DaemonEnable", true);
                toast("三个开关都打开了，重启容器里的应用生效");
                closePage();
                envPage();
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(42));
        lp.setMargins(0, dp(10), 0, 0);
        fx.setLayoutParams(lp);
        b.addView(fx);
    }

    View envRow(String k, String v, boolean ok) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(10), dp(12), dp(10));
        GradientDrawable g = new GradientDrawable();
        g.setColor(CARD);
        g.setCornerRadius(dp(10));
        row.setBackground(g);
        TextView dot = text(ok ? "●" : "●", ok ? ac : 0xFFFF7A6B, 12);
        row.addView(dot);
        TextView kk = text(k, TXT, 12);
        LinearLayout.LayoutParams klp = new LinearLayout.LayoutParams(0, -2, 1f);
        klp.setMargins(dp(8), 0, dp(8), 0);
        row.addView(kk, klp);
        row.addView(text(v, SUB, 11));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 0, 0, dp(6));
        row.setLayoutParams(lp);
        return row;
    }

    Drawable chipBg(boolean on) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(on ? ac : CARD2);
        g.setCornerRadius(dp(9));
        return g;
    }

    void helpPage() {
        openPage("使用帮助");
        LinearLayout b = pageBody;
        final String[][] qa = new String[][]{
                {"容器里显示 0 个应用，但确实装成功了", "先点设置 → 体检，看「主空间应用」和「虚拟存储」。如果体检里主空间应用也是 0，点「重新读一遍」；还不出来就是安装没落盘，把那个 APK 删掉重装一次。日志里出现 installer status=-999 说明系统把安装会话拒了，换「文件导入」再试。"},
                {"32 位内核装不上", "日志里反复出现 status=-999 msg=null pkg=null，是系统安装会话被拒，不是文件坏。可以在设置 → 运行日志里把这几行发我。临时办法：只跑 64 位应用，32 位应用先在容器里装，装不上就跳过。"},
                {"触屏特效没反应", "设置 → 触屏特效，先把「总开关」打开，再把「按应用作用域」设成全部应用。特效能生效的前提是那个应用是 32/64 位能和模块对上；如果应用本身没被注入，特效不会出现。改完要重启容器里的应用，不是重启修改器。"},
                {"XP 模块导入了但列表里没有", "内置的两个模块（辅助、触屏特效）是故意隐藏的，不显示才对。你自己导入的模块会显示。导入后要单独给模块勾作用域，默认只对勾了应用生效，全不勾等于都不生效。"},
                {"装应用提示签名冲突", "容器里已经装过同一个包名但签名不同的版本。先在那份应用上卸载（在这份上卸载，其他空间不受影响），再装新的。"},
                {"分卷安装包装不进去", "从本机应用列表点「装入」时，如果那个应用是拆成多个 apk 装的（split），只有一个 base.apk 是跑不起来的。找它的整包版本，用「文件导入」装。"},
                {"多开以后两个副本互相影响", "同一个包名在不同空间是完全隔离的，数据不共享。如果发现互相影响，多半是应用自己写了外部公共目录（比如 /sdcard/xxx），这种只能换空间或用它的「清除数据」重来。"},
                {"改了签名 / 改了包名会怎样", "这个工具不会改任何应用的签名和包名，装进来是什么就是什么。改了会导致应用自己校验失败，也不合规。"},
                {"分组是干什么的，会不会影响应用", "分组只是给列表分类：首页分组条点一下只看那一组，应用本身、数据、作用域都不动。给应用设分组：长按应用卡片 → 设分组；改名和删组：设置 → 软件功能 → 分组管理，或者长按分组条上任意一个分组名。分组存在 /sdcard/LizardBox/groups.txt，32 位容器读的是同一份，两边看到的一样。"},
                {"最近搜过的东西怎么清掉", "搜索框下面那排「最近搜过」，长按任意一个就把它从历史里删掉，点右边「清空」全清。它只记关键词，不记你点了什么。"},
                {"分组能排序吗、能一次给一堆应用分组吗", "能。分组管理里点某一组的「管理」，里面有「上移 / 下移」，排好的顺序就是首页分组条的顺序，32 位那边同步。批量分组：首页点「批量」勾上若干应用，第三排按钮里点「设分组」（只想取消就点「取消分组」）。"},
                {"换手机以后分组还在吗", "在。数据与备份 → 备份配置时会连分组一起写进 LizardBox/groups-backup.txt，恢复配置时自动读回来。作用域也是同样随配置走，两份都不会丢。"},
                {"改了东西以后想不起来刚才改了什么", "诊断与日志 →「最近变更」：分组、改名、删组、批量分组、恢复配置这些动作都有时间和内容，可以整段复制。"},
                {"模板和分组有什么区别，动态模板是什么", "模板是一份「要注入哪些应用」的名单，作用对象是模块；分组只是列表分类。存模板时选「动态」，模板就绑到那个分组上：往分组里加减应用，模板自动跟着变，不用重存。分组被删了模板会退回存的时候那份名单，不会变成空的把作用域清空。"},
                {"套用模板以前能不能先看看会动哪些", "能。点模板 → 替换/追加，会先弹一张清单：＋ 是要新加的应用，－ 是要移出的应用，全都默认勾着，不想要的取消勾选就不动它。清单太长时可以滚，套完还能在模板页顶部点「撤销上次套用」整份退回。"},
                {"三个模块的名单不一致怎么办", "设置 → 软件功能 → 作用域对齐（模块页里也有入口）。这一页把辅助、特效、翻译三份名单放在一起，并显示并集和交集各多少个，然后可以一键「三个都取并集」「三个都取交集」或「以某个模块为准同步给另外两个」。对齐会先存撤销快照，套错可以退回。"},
                {"怎么知道某个应用被哪些模板管着、三个模块到底勾没勾", "首页点开应用详情（长按或点卡片），最下面「归属与反查」一段：分组是哪个、在哪些模板里（点进去能直接打开那个模板的菜单）、辅助/特效/翻译各自勾没勾并且可以就地加或撤，最后一个「三个模块一起」能一次加进三个或从三个都撤掉。32 位那边的应用详情里也有「分组」和「在哪些模板里」。"},
                {"勾了作用域但功能没反应，怎么查到底进没进去", "设置 → 诊断与日志 →「作用域生效验证」。它读模块自己写的 boot.txt，和总表对一遍，直接分成四类：勾了但被拦住（日志里有 scope skip）、没勾却进去了、被专属作用域文件接管（LizardBox/scope/<包名>.txt 存在，模块只认它）、勾了但没有任何运行记录（还没打开过那个应用）。每一条都能点进对应的完整日志，报告一键复制。32 位容器的诊断页里也有同一个入口。"},
                {"模板和分组对不上了怎么办", "设置 → 诊断与日志 →「一致性巡检」（模板页顶部也有入口）。它一次扫八类：动态模板引用的分组没了、动态模板等于空、分组里有已卸载的应用、模板里有容器没装的应用、空模板、新装规则指向的模板没了、作用域里有已卸载的应用、三个模块名单不一致。每类都写着有几项，能自动处理的都有「修这一类」，底下还有「能自动修的全修了」。修之前都会写进最近变更，改完自动重扫。"},
                {"改乱了能不能翻旧账，看看每次到底动了谁", "能。设置 → 软件功能 →「作用域变更历史」（模板页顶部、诊断与日志页也有入口）。每条记着时间、哪个模块、什么动作、加了几个撤了几个；点开能看具体加了哪些包、撤了哪些包（自动复制到剪贴板），也可以「恢复到这时候的名单」直接回滚，回滚前会先存一层撤销。最多留最近 40 条，旧的自动清掉；备份配置时会连历史一起打包（config-hist.zip），换机也能带过去。"},
                {"怎么把某个应用「为什么没生效」一次性说清", "应用详情里有「诊断单」，诊断与日志里也有入口。它只读取证：这个包几份、几位、名单里三个模块各自在不在（还分总表写的和专属文件写的）、总表里它的原始写法（带不带 @uid）、界面镜像和 xp_scope.txt 对不对得上、在哪个分组哪些模板、模块自己写的 boot.txt 里最后一行和那句 why、失败点，最后给一句结论和下一步，可以一键复制或存到 LizardBox/diag/。给作者反馈时直接贴这个比贴截图有用。"},
                {"想一次看一整组应用到底生效没有", "设置 → 诊断与日志 →「批量诊断」，选分组或全部应用；分组管理里某一组的菜单、模板菜单里也各有一条。它先把所有 ga* 目录的日志一次性读进来（不是每个包读一遍），每个包给一行结论，被拦 / 没勾却进 / 没跑过的排在前面，点一行进它自己的诊断单，整份能复制。"},
                {"撤销套用能退几步", "三步。每次套模板、对齐、或者点「三个模块一起」这类会改写作用域的动作之前，都会把当时的名单压进撤销栈；连套两次还想回到最早那份，就多点两次撤销。模板页顶部会写「可退 N 步」，32 位那边显示「· 可退 N 步」。"}
        };
        for (int i = 0; i < qa.length; i++) {
            final String q = qa[i][0];
            final String a = qa[i][1];
            View c = plain(q, a.length() > 34 ? a.substring(0, 34) + "…" : a, "看", new View.OnClickListener() {
                public void onClick(View v) {
                    err(q, a);
                }
            });
            b.addView(c);
        }
        b.addView(text("还有别的问题：设置 → 运行日志 → 复制，把内容发我。", SUB, 11));
    }

    void spaceColor(final int uid) {
        final int[] cols = new int[]{ac, 0xFF7FB2FF, 0xFFFFB86B, 0xFFFF8FA3, 0xFFC08CFF, 0xFF7FE6E6};
        String[] items = new String[]{"绿", "蓝", "橙", "粉", "紫", "青"};
        new AlertDialog.Builder(this).setTitle("空间颜色").setItems(items, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                d.dismiss();
                sp.edit().putInt("c" + uid, cols[w]).commit();
                renderContainer();
            }
        }).show();
    }

    long statTime = 0;
    String statCache = "";
    int statGen = 0;

    void statsStrip(final LinearLayout body) {
        LinearLayout strip = new LinearLayout(this);
        strip.setOrientation(LinearLayout.HORIZONTAL);
        strip.setGravity(Gravity.CENTER_VERTICAL);
        strip.setPadding(dp(12), dp(9), dp(12), dp(9));
        GradientDrawable g = new GradientDrawable();
        g.setColor(CARD);
        g.setCornerRadius(dp(12));
        strip.setBackground(g);
        final TextView tv = text(statCache.length() > 0 ? statCache : "统计中…", SUB, 11);
        strip.addView(tv, new LinearLayout.LayoutParams(0, -2, 1f));
        strip.addView(text("容量 ›", acl, 11));
        strip.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                storagePage();
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(8), 0, 0);
        strip.setLayoutParams(lp);
        body.addView(strip);
        if (System.currentTimeMillis() - statTime < 30000 && statCache.length() > 0) {
            tv.setText(statCache);
            return;
        }
        final int gen = ++statGen;
        h.postDelayed(new Runnable() {
            public void run() {
                try {
                    if (isFinishing() || gen != statGen) {
                        return;
                    }
                    final int spaces = Bb.users().size();
                    final int totalApps = visibleAppCount();
                    tv.setText(spaces + " 个空间 · " + totalApps + " 个应用 · 算占用…");
                    Perf.bg(new Runnable() {
                        public void run() {
                            long sz = 0;
                            try {
                                File root = new File(getFilesDir().getParentFile(), "blackbox");
                                File du = new File(root, "data/user");
                                File[] us2 = du.listFiles();
                                if (us2 != null) {
                                    for (int i = 0; i < us2.length; i++) {
                                        sz += dirSize(us2[i]);
                                    }
                                }
                            } catch (Throwable t) {
                            }
                            final long fs = sz;
                            h.post(new Runnable() {
                                public void run() {
                                    if (isFinishing() || gen != statGen) {
                                        return;
                                    }
                                    String str = spaces + " 个空间 · " + totalApps + " 个应用 · 数据 " + fmtSize(fs);
                                    statCache = str;
                                    statTime = System.currentTimeMillis();
                                    tv.setText(str);
                                }
                            });
                        }
                    });
                } catch (Throwable t) {
                    log("stats fail " + t);
                }
            }
        }, 40);
    }

    File bkDir() {
        File d = new File(pubDir(), "backup");
        if (!d.exists()) {
            d.mkdirs();
        }
        return d;
    }

    void unzipScopes(File zf, File out) {
        java.util.zip.ZipInputStream zi = null;
        try {
            if (!out.exists()) {
                out.mkdirs();
            }
            zi = new java.util.zip.ZipInputStream(new java.io.FileInputStream(zf));
            java.util.zip.ZipEntry e;
            byte[] b = new byte[65536];
            while ((e = zi.getNextEntry()) != null) {
                String nm = e.getName();
                if (e.isDirectory() || nm.indexOf('/') >= 0 || nm.length() < 5) {
                    zi.closeEntry();
                    continue;
                }
                File t = new File(out, nm);
                java.io.FileOutputStream o = null;
                try {
                    o = new java.io.FileOutputStream(t);
                    int n;
                    while ((n = zi.read(b)) > 0) {
                        o.write(b, 0, n);
                    }
                } finally {
                    Io.close(o);
                    zi.closeEntry();
                }
            }
        } catch (Throwable t) {
            log("unzipScopes fail " + t);
        } finally {
            Io.close(zi);
        }
    }

    void zipDir(java.util.zip.ZipOutputStream zo, File dir, String base) throws Exception {
        File[] fs = dir.listFiles();
        if (fs == null) {
            return;
        }
        for (int i = 0; i < fs.length; i++) {
            File f = fs[i];
            String name = base + f.getName();
            if (f.isDirectory()) {
                zipDir(zo, f, name + "/");
            } else {
                zo.putNextEntry(new ZipEntry(name));
                java.io.FileInputStream in = null;
                try {
                    in = new java.io.FileInputStream(f);
                    byte[] b = new byte[65536];
                    int n;
                    while ((n = in.read(b)) > 0) {
                        zo.write(b, 0, n);
                    }
                } finally {
                    Io.close(in);
                    zo.closeEntry();
                }
            }
        }
    }

    void backupMenu(final String pkg, final String label, final int user) {
        final File[] all = bkDir().listFiles();
        final ArrayList<File> mine = new ArrayList<File>();
        String pre = pkg + "_" + user + "_";
        if (all != null) {
            for (int i = 0; i < all.length; i++) {
                if (all[i].getName().startsWith(pre) && all[i].getName().endsWith(".zip")) {
                    mine.add(all[i]);
                }
            }
        }
        String[] items = new String[mine.size() + 1];
        items[0] = "现在备份一份";
        for (int i = 0; i < mine.size(); i++) {
            items[i + 1] = mine.get(i).getName().replace(pre, "").replace(".zip", "") + "　" + fmtSize(mine.get(i).length());
        }
        new AlertDialog.Builder(this).setTitle("备份 " + label)
                .setItems(items, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        d.dismiss();
                        if (w == 0) {
                            doBackup(pkg, label, user);
                        } else {
                            final File f = mine.get(w - 1);
                            new AlertDialog.Builder(Box.this).setTitle("恢复 " + f.getName())
                                    .setMessage("会把这份备份写回 " + spaceName(user) + " 里的 " + label + " 数据目录，不删除现有文件。\n恢复前会自动停掉这个应用。")
                                    .setPositiveButton("恢复", new DialogInterface.OnClickListener() {
                                        public void onClick(DialogInterface dd, int ww) {
                                            dd.dismiss();
                                            doRestore(f, pkg);
                                        }
                                    })
                                    .setNegativeButton("取消", null).show();
                        }
                    }
                })
                .setNegativeButton("关闭", null).show();
    }

    void doBackup(final String pkg, final String label, final int user) {
        final File src = dataOf(pkg, user);
        if (!src.exists()) {
            err("没有可备份的数据", label + " 在这个空间里还没产生数据目录。");
            return;
        }
        toast("正在备份，别退出");
        Perf.bg(new Runnable() {
            public void run() {
                String msg;
                java.util.zip.ZipOutputStream zo = null;
                try {
                    Bb.stop(pkg, user);
                    String ts = new java.text.SimpleDateFormat("MMdd-HHmm", java.util.Locale.CHINA).format(new java.util.Date());
                    File out = new File(bkDir(), pkg + "_" + user + "_" + ts + ".zip");
                    zo = new java.util.zip.ZipOutputStream(
                            new java.io.BufferedOutputStream(new java.io.FileOutputStream(out)));
                    zipDir(zo, src, "");
                    log("backup ok " + out.getName() + " " + out.length());
                    msg = "已备份 " + fmtSize(out.length()) + "\n" + out.getAbsolutePath();
                } catch (Throwable t) {
                    log("backup fail " + t);
                    msg = "备份失败：" + t;
                } finally {
                    Io.close(zo);
                }
                final String m = msg;
                h.post(new Runnable() {
                    public void run() {
                        err("备份结果", m);
                    }
                });
            }
        });
    }

    void restorePick(final String pkg, final String label, final int user) {
        final File[] all = bkDir().listFiles();
        final ArrayList<File> mine = new ArrayList<File>();
        String pre = pkg + "_" + user + "_";
        if (all != null) {
            for (int i = 0; i < all.length; i++) {
                if (all[i].getName().startsWith(pre) && all[i].getName().endsWith(".zip")) {
                    mine.add(all[i]);
                }
            }
        }
        if (mine.size() == 0) {
            err("没有备份", label + " 在 " + spaceName(user) + " 里还没有备份过。先点「备份数据」。");
            return;
        }
        String[] items = new String[mine.size()];
        for (int i = 0; i < mine.size(); i++) {
            items[i] = mine.get(i).getName().replace(pre, "").replace(".zip", "") + "　" + fmtSize(mine.get(i).length());
        }
        new AlertDialog.Builder(this).setTitle("恢复 " + label).setItems(items, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                d.dismiss();
                doRestore(mine.get(w), pkg);
            }
        }).show();
    }

    void doRestore(final File zip, final String pkg) {
        toast("正在恢复，别退出");
        Perf.bg(new Runnable() {
            public void run() {
                String msg;
                ZipFile z = null;
                try {
                    int user = 0;
                    String nm = zip.getName();
                    String[] parts = nm.split("_");
                    if (parts.length >= 3) {
                        user = Integer.parseInt(parts[1]);
                    }
                    Bb.stop(pkg, user);
                    File dst = dataOf(pkg, user);
                    if (!dst.exists()) {
                        dst.mkdirs();
                    }
                    z = new ZipFile(zip);
                    java.util.Enumeration<? extends ZipEntry> en = z.entries();
                    int n = 0;
                    while (en.hasMoreElements()) {
                        ZipEntry e = en.nextElement();
                        File to = new File(dst, e.getName());
                        String path = to.getAbsolutePath();
                        if (!path.startsWith(dst.getAbsolutePath())) {
                            continue;
                        }
                        if (e.isDirectory()) {
                            to.mkdirs();
                        } else {
                            File pdir = to.getParentFile();
                            if (pdir != null && !pdir.exists()) {
                                pdir.mkdirs();
                            }
                            java.io.FileOutputStream fo = null;
                            java.io.InputStream in = null;
                            try {
                                fo = new java.io.FileOutputStream(to);
                                in = z.getInputStream(e);
                                Io.copy(in, fo);
                                n++;
                            } catch (Throwable t) {
                                log("restore entry fail " + t);
                            } finally {
                                Io.close(fo);
                                Io.close(in);
                            }
                        }
                    }
                    log("restore ok " + zip.getName() + " files=" + n);
                    msg = "已恢复 " + n + " 个文件到空间 " + spaceName(user) + "，重启应用生效。";
                } catch (Throwable t) {
                    log("restore fail " + t);
                    msg = "恢复失败：" + t;
                } finally {
                    Io.close(z);
                }
                final String m = msg;
                h.post(new Runnable() {
                    public void run() {
                        err("恢复结果", m);
                        renderContainer();
                    }
                });
            }
        });
    }

    boolean battOk() {
        try {
            android.os.PowerManager pm2 = (android.os.PowerManager) getSystemService(POWER_SERVICE);
            return pm2.isIgnoringBatteryOptimizations(getPackageName());
        } catch (Throwable t) {
            return false;
        }
    }

    String modLagText() {
        try {
            StringBuilder sb = new StringBuilder();
            String[][] m = new String[][]{{"辅助", "com.tyxy.ga", "fz.apk"}, {"特效", "com.tyxy.fx", "fx.apk"}, {"翻译", "com.tyxy.tmod", "tr.apk"}};
            for (int i = 0; i < m.length; i++) {
                int have = Bb.moduleVC(m[i][1]);
                int want = apkVC(new File(getFilesDir(), m[i][2]));
                if (have < 0) {
                    sb.append(m[i][0]).append(" 没装  ");
                } else if (have > 0 && want > 0 && have < want) {
                    sb.append(m[i][0]).append(" 容器内 v").append(have).append(" / 新包 v").append(want).append("  ");
                }
            }
            return sb.length() == 0 ? null : sb.toString().trim();
        } catch (Throwable t) {
            return null;
        }
    }

    long logScanAt;
    File[] logDirCache;

    File[] modLogDirs() {
        if (logDirCache != null && System.currentTimeMillis() - logScanAt < 10000L) {
            return logDirCache;
        }
        File[] r = modLogDirs0();
        logDirCache = r;
        logScanAt = System.currentTimeMillis();
        return r;
    }

    File[] modLogDirs0() {
        try {
            File base = new File(android.os.Environment.getExternalStorageDirectory(), "Download/TYXY");
            File[] all = base.listFiles();
            if (all == null) {
                return new File[0];
            }
            ArrayList<File> out = new ArrayList<File>();
            for (int i = 0; i < all.length; i++) {
                File d = all[i];
                if (d != null && d.isDirectory() && d.getName().startsWith("ga")) {
                    out.add(d);
                }
            }
            java.util.Collections.sort(out, new java.util.Comparator<File>() {
                public int compare(File a, File b) {
                    long x = a.lastModified();
                    long y = b.lastModified();
                    return x == y ? a.getName().compareTo(b.getName()) : (x > y ? -1 : 1);
                }
            });
            return out.toArray(new File[out.size()]);
        } catch (Throwable t) {
            return new File[0];
        }
    }

    long ballBeat(File d) {
        try {
            File f = new File(d, "inj_ball.ts");
            if (!f.isFile() || f.length() == 0) {
                return 0;
            }
            return Long.parseLong(readText(f).trim());
        } catch (Throwable t) {
            return 0;
        }
    }

    void modLogPage() {
        openPage("模块日志");
        final LinearLayout b = pageBody;
        final File[] ds = modLogDirs();
        b.addView(text("模块在容器里跑的时候，每个被注入的应用各有一份日志，出问题先看这里。" +
                "球不出来、面板打不开、注入失败，日志里都有对应一行。", SUB, 10));
        if (ds.length == 0) {
            b.addView(text("还没读到日志（Download/TYXY 下没有 ga 开头的目录）。多半是容器里还没跑过带辅助模块的应用，" +
                    "或者存储权限没给。", SUB, 11));
        }
        for (int i = 0; i < ds.length; i++) {
            final File d = ds[i];
            final String nm = d.getName();
            long beat = ballBeat(d);
            String tip;
            if (beat <= 0) {
                tip = "没跑过 / 球没建过";
            } else {
                long ago = (System.currentTimeMillis() - beat) / 1000L;
                tip = ago < 20 ? "球活着（" + ago + " 秒前心跳）" : "上次心跳 " + (ago / 60) + " 分前";
            }
            b.addView(actRow(nm, tip, "查看", new View.OnClickListener() {
                public void onClick(View v) {
                    showModLog(d, nm);
                }
            }));
        }
        b.addView(actRow("清空模块日志", "删掉各应用的 boot / ui 日志，配置和球心跳保留", "清空", new View.OnClickListener() {
            public void onClick(View v) {
                int n = clearModLogs();
                toast(n > 0 ? "已清 " + n + " 个文件" : "没有可清的日志");
                modLogPage();
            }
        }));
        b.addView(actRow("打包发给作者", "把上面这些日志和容器信息一起打成 zip", "打包", new View.OnClickListener() {
            public void onClick(View v) {
                String m = exportSupport();
                dlg("反馈包", m, "发给作者", "知道了", new Runnable() {
                    public void run() {
                        shareSupport();
                    }
                });
            }
        }));
    }

    java.util.LinkedHashSet<String> scopeSet(String mp) {
        ArrayList<String> li = scopePkgs(mp);
        java.util.LinkedHashSet<String> out = new java.util.LinkedHashSet<String>();
        for (int i = 0; i < li.size(); i++) {
            out.add(li.get(i));
        }
        return out;
    }

    java.util.TreeMap<Integer, java.util.ArrayList<String>> pFound;
    java.util.HashSet<String> pInst;

    static void pAdd(java.util.TreeMap<Integer, java.util.ArrayList<String>> f, int k, String key) {
        Integer kk = Integer.valueOf(k);
        java.util.ArrayList<String> l = f.get(kk);
        if (l == null) {
            l = new java.util.ArrayList<String>();
            f.put(kk, l);
        }
        if (!l.contains(key)) {
            l.add(key);
        }
    }

    String patrolName(int k) {
        if (k == 1) {
            return "动态模板的分组没了";
        }
        if (k == 2) {
            return "动态模板等于空";
        }
        if (k == 3) {
            return "分组里有已不在容器里的应用";
        }
        if (k == 4) {
            return "模板里有容器没装的应用";
        }
        if (k == 5) {
            return "空模板";
        }
        if (k == 6) {
            return "新装规则指向的模板没了";
        }
        if (k == 7) {
            return "作用域里有已卸载的应用";
        }
        if (k == 8) {
            return "三个模块的名单不一致";
        }
        if (k == 9) {
            return "专属作用域文件对应的应用已经不在容器里";
        }
        return "其他";
    }

    String patrolLine(int k, String key) {
        if (k == 1) {
            return key + " → 分组「" + Tpl.grpOf(key) + "」已经不在了，现在用存下的快照";
        }
        if (k == 2) {
            String g = Tpl.grpOf(key);
            return key + " → 分组「" + g + "」里没有一个容器里装着的应用";
        }
        if (k == 3 || k == 5) {
            return key;
        }
        if (k == 4) {
            ArrayList<String> pk = Tpl.of(key);
            int n = 0;
            for (int i = 0; i < pk.size(); i++) {
                if (!pInst.contains(tokPkg(pk.get(i)))) {
                    n++;
                }
            }
            return key + " → " + n + " 个容器里没有（共 " + pk.size() + " 个）";
        }
        if (k == 6) {
            return modName(key) + " → 规则指向「" + tplRule(key) + "」";
        }
        if (k == 7) {
            return key;
        }
        if (k == 8) {
            return alignText();
        }
        if (k == 9) {
            String bd = Own.body(key);
            return key + " → scope/" + key + ".txt 里写着 " + Dx.cut(bd.replace("\n", " / "), 60);
        }
        return key;
    }

    boolean patrolFixable(int k) {
        return k != 5 && k != 8;
    }

    java.util.TreeMap<Integer, java.util.ArrayList<String>> patrolScan() {
        java.util.TreeMap<Integer, java.util.ArrayList<String>> f = new java.util.TreeMap<Integer, java.util.ArrayList<String>>();
        java.util.HashSet<String> inst = new java.util.HashSet<String>();
        try {
            ArrayList<Integer> us = Bb.users();
            for (int i = 0; i < us.size(); i++) {
                ArrayList<String[]> as = apps(us.get(i).intValue());
                for (int j = 0; j < as.size(); j++) {
                    inst.add(as.get(j)[0]);
                }
            }
        } catch (Throwable t) {
        }
        pInst = inst;
        ArrayList<String> ns = Tpl.names();
        ArrayList<String> gs = Grp.list();
        for (int i = 0; i < ns.size(); i++) {
            String nm = ns.get(i);
            String g = Tpl.grpOf(nm);
            ArrayList<String> pk = Tpl.of(nm);
            if (g.length() > 0 && !gs.contains(g)) {
                pAdd(f, 1, nm);
            }
            if (pk.isEmpty()) {
                pAdd(f, 5, nm);
                continue;
            }
            int notInst = 0;
            for (int j = 0; j < pk.size(); j++) {
                if (!inst.contains(tokPkg(pk.get(j)))) {
                    notInst++;
                }
            }
            if (notInst > 0) {
                pAdd(f, 4, nm);
            }
            if (g.length() > 0 && gs.contains(g) && notInst >= pk.size()) {
                pAdd(f, 2, nm);
            }
        }
        for (int i = 0; i < gs.size(); i++) {
            ArrayList<String> mm = Grp.members(gs.get(i));
            int gh = 0;
            for (int j = 0; j < mm.size(); j++) {
                if (!inst.contains(mm.get(j))) {
                    gh++;
                }
            }
            if (gh > 0) {
                pAdd(f, 3, gs.get(i) + " → " + gh + " 个");
            }
        }
        for (int i = 0; i < MODS.length; i++) {
            String r = tplRule(MODS[i]);
            if (r.length() > 0 && !ns.contains(r)) {
                pAdd(f, 6, MODS[i]);
            }
        }
        java.util.HashSet<String> ghost = scopeGhost();
        for (String g2 : ghost) {
            pAdd(f, 7, g2);
        }
        java.util.HashSet<String> owns = Own.names();
        for (String op : owns) {
            if (!inst.contains(op)) {
                pAdd(f, 9, op);
            }
        }
        java.util.LinkedHashSet<String> s0 = scopeSet(MODS[0]);
        java.util.LinkedHashSet<String> s1 = scopeSet(MODS[1]);
        java.util.LinkedHashSet<String> s2 = scopeSet(MODS[2]);
        if (!(s0.size() == s1.size() && s1.size() == s2.size() && pSame(s0, s1) && pSame(s1, s2))) {
            pAdd(f, 8, "all");
        }
        return f;
    }

    static boolean pSame(java.util.Collection<String> a, java.util.Collection<String> b) {
        java.util.HashSet<String> x = new java.util.HashSet<String>();
        for (String t : a) {
            x.add(tokPkg(t));
        }
        int n = 0;
        for (String t : b) {
            if (x.contains(tokPkg(t))) {
                n++;
            }
        }
        return n == x.size() && x.size() == b.size();
    }

    void verifyPage() {
        openPage("作用域生效验证");
        final LinearLayout b = pageBody;
        b.addView(text("勾上不等于生效：模块可能因为专属文件、进程没重启、规则冲突把包拦掉。这一页拿模块自己写的启动日志和总表对一遍，只看证据，不猜。", SUB, 10));
        final TextView tip = text("正在核对…", SUB, 10);
        b.addView(tip);
        final LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        b.addView(box);
        Perf.bg(new Runnable() {
            public void run() {
                final File[] dirs = modLogDirs0();
                final HashMap<String, Verify.Pkg> m = Verify.parse();
                final java.util.HashSet<String> expect = new java.util.HashSet<String>();
                ArrayList<String> cur = scopePkgs(MODS[0]);
                for (int i = 0; i < cur.size(); i++) {
                    expect.add(tokPkg(cur.get(i)));
                }
                final java.util.HashSet<String> own = Verify.ownFiles();
                final ArrayList<Verify.Pkg> notIn = Verify.pick(m, Verify.K_NOT_IN, expect, own);
                final ArrayList<Verify.Pkg> unexp = Verify.pick(m, Verify.K_UNEXPECTED, expect, own);
                final ArrayList<String> noLog = Verify.noLog(expect, m, own);
                final ArrayList<Verify.Pkg> owns = Verify.pick(m, Verify.K_OWN_FILE, expect, own);
                h.post(new Runnable() {
                    public void run() {
                        box.removeAllViews();
                        StringBuilder head = new StringBuilder();
                        head.append("辅助模块：").append(modVCName(MODS[0]).length() == 0 ? "没读到版本" : modVCName(MODS[0])).append('\n');
                        head.append("总表：").append(expect.size()).append(" 个").append('\n');
                        int dn = 0;
                        for (int i = 0; i < dirs.length && dn < 20; i++) {
                            File bf = new File(dirs[i], "boot.txt");
                            if (bf.isFile() && bf.length() > 0) {
                                dn++;
                            }
                        }
                        head.append("启动日志：解析 ").append(dn).append(" / ").append(dirs.length).append(" 个目录（最多解析 20 个），认出 ").append(m.size()).append(" 个应用").append('\n');
                        head.append("专属作用域文件：").append(own.size()).append(" 个");
                        tip.setText(head.toString());
                        int total = notIn.size() + unexp.size();
                        if (m.isEmpty()) {
                            box.addView(text("还没读到任何启动日志（Download/TYXY 下没有带 boot.txt 的目录）。先在容器里打开一个勾过的应用一次，模块会写下第一行，再回来核对。", SUB, 11));
                        } else if (total == 0) {
                            box.addView(text("日志里没有发现「勾了被拦」或「没勾却进」的情况。", SUB, 11));
                        }
                        if (!notIn.isEmpty()) {
                            box.addView(text("【" + Verify.name(Verify.K_NOT_IN) + "】" + notIn.size() + " 个", TXT, 11));
                            box.addView(text(Verify.hint(Verify.K_NOT_IN), SUB, 10));
                            int show = notIn.size() > 8 ? 8 : notIn.size();
                            for (int i = 0; i < show; i++) {
                                final Verify.Pkg e = notIn.get(i);
                                String body = Verify.ownBody(e.pkg);
                                box.addView(text("· " + e.pkg + (body.length() > 0 ? "（专属文件：" + (body.length() > 40 ? body.substring(0, 40) + "…" : body) + "）" : ""), SUB, 10));
                                box.addView(actRow("· " + e.pkg, body.length() > 0 ? "删掉这个包的专属文件，让它回到总表" : "没有专属文件，多半是模块还没读到最新总表", body.length() > 0 ? "删文件" : "看日志", new View.OnClickListener() {
                                    public void onClick(View v) {
                                        if (Verify.ownBody(e.pkg).length() > 0) {
                                            delOwnScope(e.pkg, null, 0);
                                            verifyPage();
                                        } else {
                                            openAppLog(e.pkg);
                                        }
                                    }
                                }));
                            }
                            if (notIn.size() > show) {
                                box.addView(text("…还有 " + (notIn.size() - show) + " 个", SUB, 10));
                            }
                        }
                        if (!unexp.isEmpty()) {
                            box.addView(text("【" + Verify.name(Verify.K_UNEXPECTED) + "】" + unexp.size() + " 个", TXT, 11));
                            box.addView(text(Verify.hint(Verify.K_UNEXPECTED), SUB, 10));
                            int show = unexp.size() > 8 ? 8 : unexp.size();
                            for (int i = 0; i < show; i++) {
                                final Verify.Pkg e = unexp.get(i);
                                box.addView(actRow("· " + e.pkg, "现在不在总表里却出现了注入记录", "移出", new View.OnClickListener() {
                                    public void onClick(View v) {
                                        scopeToggle(MODS[0], e.pkg, 0, false);
                                        Audit.log("验证：把 " + e.pkg + " 从辅助模块移出（日志显示它其实被注入了）");
                                        toast("已移出 · 重启那个应用生效");
                                        verifyPage();
                                    }
                                }));
                            }
                            if (unexp.size() > show) {
                                box.addView(text("…还有 " + (unexp.size() - show) + " 个", SUB, 10));
                            }
                        }
                        if (!owns.isEmpty()) {
                            box.addView(text("【" + Verify.name(Verify.K_OWN_FILE) + "】" + owns.size() + " 个", TXT, 11));
                            box.addView(text(Verify.hint(Verify.K_OWN_FILE), SUB, 10));
                            int show = owns.size() > 6 ? 6 : owns.size();
                            for (int i = 0; i < show; i++) {
                                final Verify.Pkg e = owns.get(i);
                                String body = Verify.ownBody(e.pkg);
                                box.addView(actRow("· " + e.pkg, (body.length() == 0 ? "空文件" : (body.length() > 50 ? body.substring(0, 50) + "…" : body)), "删文件", new View.OnClickListener() {
                                    public void onClick(View v) {
                                        delOwnScope(e.pkg, null, 0);
                                        verifyPage();
                                    }
                                }));
                            }
                        }
                        if (!noLog.isEmpty()) {
                            box.addView(text("【" + Verify.name(Verify.K_NO_LOG) + "】" + noLog.size() + " 个", TXT, 11));
                            box.addView(text(Verify.hint(Verify.K_NO_LOG), SUB, 10));
                            StringBuilder sb = new StringBuilder();
                            int show = noLog.size() > 10 ? 10 : noLog.size();
                            for (int i = 0; i < show; i++) {
                                if (i > 0) {
                                    sb.append(" · ");
                                }
                                sb.append(noLog.get(i));
                            }
                            if (noLog.size() > show) {
                                sb.append(" …还有 ").append(noLog.size() - show).append(" 个");
                            }
                            box.addView(text(sb.toString(), SUB, 10));
                        }
                        pageBody.addView(actRow("复制核对报告", "把上面这些整段复制走", "复制", new View.OnClickListener() {
                            public void onClick(View v) {
                                StringBuilder sb = new StringBuilder();
                                sb.append("作用域生效验证\n");
                                sb.append("总表 ").append(expect.size()).append(" 个 · 日志认出 ").append(m.size()).append(" 个 · 专属文件 ").append(own.size()).append(" 个\n");
                                sb.append("勾了但被拦住：").append(notIn.size()).append('\n');
                                for (int i = 0; i < notIn.size(); i++) {
                                    sb.append("  ").append(notIn.get(i).pkg).append('\n');
                                }
                                sb.append("没勾却进去了：").append(unexp.size()).append('\n');
                                for (int i = 0; i < unexp.size(); i++) {
                                    sb.append("  ").append(unexp.get(i).pkg).append('\n');
                                }
                                sb.append("专属文件接管：").append(owns.size()).append('\n');
                                for (int i = 0; i < owns.size(); i++) {
                                    sb.append("  ").append(owns.get(i).pkg).append(" → ").append(Verify.ownBody(owns.get(i).pkg)).append('\n');
                                }
                                sb.append("勾了但没记录：").append(noLog.size()).append('\n');
                                for (int i = 0; i < noLog.size(); i++) {
                                    sb.append("  ").append(noLog.get(i)).append('\n');
                                }
                                copyStr(sb.toString());
                                toast("报告已复制");
                            }
                        }));
                        pageBody.addView(actRow("注入失败汇总", "看具体的失败点与完整启动日志", "打开", new View.OnClickListener() {
                            public void onClick(View v) {
                                badPage();
                            }
                        }));
                        pageBody.addView(actRow("挑一个应用出诊断单", "单个包的名单、专属文件、模板、日志证据合成一页", "挑一个", new View.OnClickListener() {
                            public void onClick(View v) {
                                diagPick();
                            }
                        }));
                        pageBody.addView(actRow("按分组批量诊断", "一组应用逐个给结论，问题排在前面", "按组看", new View.OnClickListener() {
                            public void onClick(View v) {
                                diagGroupPick();
                            }
                        }));
                    }
                });
            }
        });
    }

    void delOwnScope(final String pkg, final String label, final int user) {
        new AlertDialog.Builder(this).setTitle("删掉专属作用域文件？")
                .setMessage("LizardBox/scope/" + pkg + ".txt 删掉以后，这个包就回到总表的判断。\n\n文件内容：\n" + Own.body(pkg))
                .setPositiveButton("删掉", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        boolean ok = Own.del(pkg);
                        Audit.log("验证：删除专属作用域文件 " + pkg + (ok ? " 成功" : " 失败"));
                        toast(ok ? "已删除 · 重启那个应用生效" : "删不掉，检查存储权限");
                        if (label == null) {
                            verifyPage();
                        } else {
                            diag(pkg, label, user);
                        }
                    }
                })
                .setNegativeButton("取消", null).show();
    }

    void openAppLog(final String pkg) {
        Dx.Hit h = Dx.scan(pkg);
        if (h.found) {
            File[] ds = modLogDirs0();
            for (int i = 0; i < ds.length; i++) {
                if (ds[i].getName().equals(h.dir)) {
                    showModLog(ds[i], ds[i].getName());
                    return;
                }
            }
        }
        toast("没找到这个应用的日志目录（Download/TYXY 下的 ga* 都查过了）");
    }

    void patrolPage() {
        openPage("一致性巡检");
        final LinearLayout b = pageBody;
        b.addView(text("正在扫描…", SUB, 10));
        Perf.bg(new Runnable() {
            public void run() {
                final java.util.TreeMap<Integer, java.util.ArrayList<String>> f = patrolScan();
                h.post(new Runnable() {
                    public void run() {
                        patrolRender(f);
                    }
                });
            }
        });
    }

    void patrolRender(final java.util.TreeMap<Integer, java.util.ArrayList<String>> f) {
        pFound = f;
        openPage("一致性巡检");
        final LinearLayout b = pageBody;
        int cnt0 = 0;
        for (java.util.ArrayList<String> l : f.values()) {
            cnt0 += l.size();
        }
        final int total = cnt0;
        if (total == 0) {
            b.addView(text("没发现问题：模板、分组、新装规则、三个模块的作用域都对得上。", SUB, 11));
        } else {
            b.addView(text("发现 " + total + " 项，分 " + f.size() + " 类。带「修」的能一键处理，修完会重新扫一遍。", SUB, 10));
        }
        for (Integer kk : f.keySet()) {
            final int k = kk.intValue();
            final java.util.ArrayList<String> l = f.get(kk);
            section(patrolName(k) + " · " + l.size());
            int show = l.size() > 5 ? 5 : l.size();
            for (int i = 0; i < show; i++) {
                b.addView(text("· " + patrolLine(k, l.get(i)), SUB, 10));
            }
            if (l.size() > show) {
                b.addView(text("…还有 " + (l.size() - show) + " 项", SUB, 10));
            }
            if (patrolFixable(k)) {
                b.addView(actRow("修这一类", patrolFixHint(k), "修", new View.OnClickListener() {
                    public void onClick(View v) {
                        patrolFix(k, l);
                    }
                }));
            } else if (k == 5) {
                b.addView(actRow("去模板页处理", "空模板要不要删，由你定", "过去", new View.OnClickListener() {
                    public void onClick(View v) {
                        tplPage();
                    }
                }));
            } else if (k == 8) {
                b.addView(actRow("去作用域对齐", "并集 / 交集 / 以某个模块为准", "过去", new View.OnClickListener() {
                    public void onClick(View v) {
                        syncPage();
                    }
                }));
            }
        }
        if (total > 0) {
            b.addView(actRow("能自动修的全修了", "分组幽灵、模板未装、新装规则、作用域幽灵、动态模板失效（转固定快照）", "全修", new View.OnClickListener() {
                public void onClick(View v) {
                    patrolFixAll();
                }
            }));
        }
        b.addView(actRow("复制巡检报告", "纯文本，发人方便", "复制", new View.OnClickListener() {
            public void onClick(View v) {
                StringBuilder sb = new StringBuilder();
                sb.append("一致性巡检 · ").append(total).append(" 项\n");
                for (Integer kk : f.keySet()) {
                    sb.append('\n').append('[').append(patrolName(kk.intValue())).append("] ").append(f.get(kk).size()).append(" 项\n");
                    for (int i = 0; i < f.get(kk).size(); i++) {
                        sb.append("  ").append(patrolLine(kk.intValue(), f.get(kk).get(i))).append('\n');
                    }
                }
                copyStr(sb.toString());
                toast("报告已复制");
            }
        }));
    }

    String patrolFixHint(int k) {
        if (k == 1) {
            return "把失效的动态模板转成固定快照（按现在这份名单）";
        }
        if (k == 2) {
            return "把空掉的动态模板转成固定快照，别让它一直空着";
        }
        if (k == 3) {
            return "把分组里已卸载的应用剔掉（不动模板）";
        }
        if (k == 4) {
            return "把模板里容器没装的应用剔掉，模板变小但干净";
        }
        if (k == 6) {
            return "清掉指向不存在模板的新装规则，回到跟随开关";
        }
        if (k == 7) {
            return "把三个模块作用域里已卸载的包去掉";
        }
        if (k == 9) {
            return "删掉这些孤儿专属文件，别的应用不受影响";
        }
        return "";
    }

    void patrolFix(int k, final java.util.ArrayList<String> l) {
        if (k == 1 || k == 2) {
            int n = 0;
            for (int i = 0; i < l.size(); i++) {
                String nm = l.get(i);
                if (Tpl.save(nm, Tpl.of(nm))) {
                    n++;
                }
            }
            Audit.log("巡检：动态模板转固定 " + n + " 个");
            toast("已转成固定快照 " + n + " 个");
            patrolPage();
        } else if (k == 3) {
            Grp.prune(new ArrayList<String>(pInst));
            Grp.load(true);
            Audit.log("巡检：清掉分组里已卸载的应用");
            toast("已清理分组");
            refresh();
            patrolPage();
        } else if (k == 4) {
            int n = 0;
            for (int i = 0; i < l.size(); i++) {
                String nm = l.get(i);
                ArrayList<String> pk = Tpl.of(nm);
                ArrayList<String> keep = new ArrayList<String>();
                for (int j = 0; j < pk.size(); j++) {
                    if (pInst.contains(tokPkg(pk.get(j)))) {
                        keep.add(pk.get(j));
                    }
                }
                if (keep.size() != pk.size() && Tpl.save(nm, keep)) {
                    n++;
                }
            }
            Audit.log("巡检：模板剔掉未安装应用 " + n + " 个模板");
            toast("已清理 " + n + " 个模板");
            patrolPage();
        } else if (k == 6) {
            for (int i = 0; i < l.size(); i++) {
                setTplRule(l.get(i), "");
            }
            Audit.log("巡检：清掉失效的新装规则 " + l.size() + " 条");
            toast("已清掉 " + l.size() + " 条规则");
            patrolPage();
        } else if (k == 7) {
            String msg = pruneScope();
            Audit.log("巡检：清理作用域幽灵 → " + msg);
            toast(msg);
            refresh();
            patrolPage();
        } else if (k == 9) {
            int n = 0;
            for (int i = 0; i < l.size(); i++) {
                if (Own.del(l.get(i))) {
                    n++;
                }
            }
            Audit.log("巡检：删掉孤儿专属作用域文件 " + n + " 个");
            toast("已删掉 " + n + " 个孤儿文件");
            patrolPage();
        }
    }

    void patrolFixAll() {
        final java.util.TreeMap<Integer, java.util.ArrayList<String>> f = pFound;
        if (f == null) {
            toast("先扫一遍再说");
            return;
        }
        int[] ks = new int[]{1, 2, 3, 4, 6, 7};
        int done = 0;
        for (int i = 0; i < ks.length; i++) {
            java.util.ArrayList<String> l = f.get(Integer.valueOf(ks[i]));
            if (l == null || l.isEmpty()) {
                continue;
            }
            patrolFix(ks[i], l);
            done++;
        }
        Audit.log("巡检：一键全修，处理 " + done + " 类");
        toast(done == 0 ? "没有能自动修的项" : "已处理 " + done + " 类，重新扫一遍");
        patrolPage();
    }

    void histPage() {
        openPage("作用域变更历史");
        final LinearLayout b = pageBody;
        b.addView(text("每次改写作用域（套模板、对齐、撤销、单应用加减、恢复配置）都会在这里留一条：谁被加了、谁被撤了、什么时候。最多留最近 " + Hist.MAX + " 条，旧的自动清掉。", SUB, 10));
        ArrayList<String[]> li = Hist.list();
        if (li.isEmpty()) {
            b.addView(text("还没有记录。去套一次模板或者改一下作用域，这里就会有了。", SUB, 11));
        } else {
            section("最近 " + li.size() + " 条");
            for (int i = 0; i < li.size(); i++) {
                final String[] e = li.get(i);
                long ts = 0;
                try {
                    ts = Long.parseLong(e[0]);
                } catch (Throwable t) {
                }
                String sub = Hist.ago(ts) + " · " + e[2] + " · 加 " + e[3] + " 减 " + e[4];
                b.addView(actRow(modName(e[1]), sub, "看", new View.OnClickListener() {
                    public void onClick(View v) {
                        histMenu(e);
                    }
                }));
            }
        }
        b.addView(actRow("清空历史", "删掉全部记录（不影响现在的名单）", "清空", new View.OnClickListener() {
            public void onClick(View v) {
                new AlertDialog.Builder(Box.this).setTitle("清空历史？")
                        .setMessage("只删记录，不动任何模块现在的作用域。")
                        .setPositiveButton("清空", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int w) {
                                ArrayList<String[]> all = Hist.list();
                                for (int i = 0; i < all.size(); i++) {
                                    new File(Hist.dir(), all.get(i)[5]).delete();
                                }
                                Hist.index().delete();
                                Audit.log("作用域历史：清空 " + all.size() + " 条");
                                histPage();
                            }
                        })
                        .setNegativeButton("取消", null).show();
            }
        }));
    }

    void histMenu(final String[] e) {
        String[] items = new String[]{"看这条改了什么", "恢复到这时候的名单", "删掉这条记录", "取消"};
        new AlertDialog.Builder(this).setTitle(modName(e[1]) + " · " + Hist.stamp(Long.parseLong(e[0])) + " · " + e[2])
                .setItems(items, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        if (w == 0) {
                            histDetail(e);
                        } else if (w == 1) {
                            histRestore(e);
                        } else if (w == 2) {
                            new File(Hist.dir(), e[5]).delete();
                            Audit.log("作用域历史：删除一条 " + modName(e[1]) + " · " + e[2]);
                            histPage();
                        }
                    }
                }).show();
    }

    void histDetail(final String[] e) {
        final String[] body = Hist.body(e[5]);
        ArrayList<String> add = Hist.added(body[1], body[0]);
        ArrayList<String> rem = Hist.removed(body[1], body[0]);
        StringBuilder sb = new StringBuilder();
        sb.append("模块：").append(modName(e[1])).append('\n');
        sb.append("时间：").append(Hist.stamp(Long.parseLong(e[0]))).append("（").append(Hist.ago(Long.parseLong(e[0]))).append("）\n");
        sb.append("动作：").append(e[2]).append('\n');
        sb.append("前 ").append(Hist.count(body[1])).append(" 个 → 后 ").append(Hist.count(body[0])).append(" 个\n");
        sb.append("\n加入（").append(add.size()).append("）：\n");
        for (int i = 0; i < add.size() && i < 60; i++) {
            sb.append("  + ").append(add.get(i)).append('\n');
        }
        if (add.size() > 60) {
            sb.append("  …还有 ").append(add.size() - 60).append(" 个\n");
        }
        sb.append("\n移出（").append(rem.size()).append("）：\n");
        for (int i = 0; i < rem.size() && i < 60; i++) {
            sb.append("  - ").append(rem.get(i)).append('\n');
        }
        if (rem.size() > 60) {
            sb.append("  …还有 ").append(rem.size() - 60).append(" 个\n");
        }
        final String text0 = sb.toString();
        copyStr(text0);
        new AlertDialog.Builder(this).setTitle("这条改了什么")
                .setMessage(text0 + "\n（已复制到剪贴板）")
                .setPositiveButton("恢复到这个状态", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        histRestore(e);
                    }
                })
                .setNegativeButton("关掉", null).show();
    }

    void histRestore(final String[] e) {
        final String[] body = Hist.body(e[5]);
        if (body[0] == null) {
            toast("这条记录的名单读不出来");
            return;
        }
        new AlertDialog.Builder(this).setTitle("恢复到这时候？")
                .setMessage("把「" + modName(e[1]) + "」的作用域改回 " + Hist.stamp(Long.parseLong(e[0])) + " 那一版（"
                        + Hist.count(body[0]) + " 个）。\n\n现在的名单会先存一层撤销，改完在模板页还能退回。")
                .setPositiveButton("恢复", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        snapScope(e[1]);
                        scopeWriteAct(e[1], body[0], "回滚到 " + Hist.stamp(Long.parseLong(e[0])));
                        Audit.log("作用域历史：回滚 " + modName(e[1]) + " → " + Hist.stamp(Long.parseLong(e[0])) + " 那一版");
                        toast("已恢复 · " + Hist.count(body[0]) + " 个 · 重启容器应用生效");
                        refresh();
                        histPage();
                    }
                })
                .setNegativeButton("取消", null).show();
    }

    void syncPage() {
        openPage("作用域对齐");
        final LinearLayout b = pageBody;
        b.addView(text("三个模块各有一份作用域，时间长了容易不一致：某个应用辅助勾了、特效忘了。这一页把三份放在一起看，并且能一键对齐。", SUB, 10));
        java.util.LinkedHashSet<String>[] sets = new java.util.LinkedHashSet[3];
        for (int i = 0; i < 3; i++) {
            sets[i] = scopeSet(MODS[i]);
        }
        java.util.LinkedHashSet<String> uni = new java.util.LinkedHashSet<String>();
        java.util.LinkedHashSet<String> inter = new java.util.LinkedHashSet<String>();
        for (int i = 0; i < 3; i++) {
            uni.addAll(sets[i]);
        }
        java.util.Iterator<String> ii = sets[0].iterator();
        while (ii.hasNext()) {
            String t = ii.next();
            String p2 = tokPkg(t);
            boolean all = true;
            for (int i = 1; i < 3; i++) {
                if (!hasPkg(sets[i], p2)) {
                    all = false;
                    break;
                }
            }
            if (all) {
                inter.add(t);
            }
        }
        section("现在");
        for (int i = 0; i < 3; i++) {
            b.addView(envRow(MODN[i], sets[i].size() + " 个", false));
        }
        b.addView(envRow("并集（任一模块勾过）", uni.size() + " 个", false));
        b.addView(envRow("交集（三个都勾了）", inter.size() + " 个", false));
        section("一键对齐");
        b.addView(actRow("三个模块都取并集", "只要有任一模块勾了，就三个模块都勾上（最省事，注入最全）", "对齐", new View.OnClickListener() {
            public void onClick(View v) {
                syncApply(0, "");
            }
        }));
        b.addView(actRow("三个模块都取交集", "只保留三个模块都勾了的应用（最干净，其它全部撤掉）", "对齐", new View.OnClickListener() {
            public void onClick(View v) {
                syncApply(1, "");
            }
        }));
        for (int i = 0; i < 3; i++) {
            final String mp = MODS[i];
            b.addView(actRow("以" + MODN[i] + "为准", "把" + MODN[i] + "现在的名单原样复制给另外两个", "同步", new View.OnClickListener() {
                public void onClick(View v) {
                    syncApply(2, mp);
                }
            }));
        }
    }

    void syncApply(final int mode, final String base) {
        final StringBuilder msg = new StringBuilder();
        new AlertDialog.Builder(this).setTitle(mode == 0 ? "确认：三个都取并集" : (mode == 1 ? "确认：三个都取交集" : "确认：以" + modName(base) + "为准"))
                .setMessage(mode == 1
                        ? "交集可能很小甚至为空（三个模块都没共同勾过时，会变成「全部关闭」）。确定前请看一眼上面交集的数量。"
                        : "对齐会覆盖三个模块现在的作用域，套完可以点模板页的「撤销上次套用」退回。")
                .setPositiveButton("对齐", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        Perf.bg(new Runnable() {
                            public void run() {
                                java.util.LinkedHashSet<String> target = new java.util.LinkedHashSet<String>();
                                if (mode == 0) {
                                    for (int i = 0; i < 3; i++) {
                                        target.addAll(scopeSet(MODS[i]));
                                    }
                                } else if (mode == 1) {
                                    java.util.LinkedHashSet<String>[] ss = new java.util.LinkedHashSet[3];
                                    for (int i = 0; i < 3; i++) {
                                        ss[i] = scopeSet(MODS[i]);
                                    }
                                    java.util.Iterator<String> it = ss[0].iterator();
                                    while (it.hasNext()) {
                                        String t = it.next();
                                        String p2 = tokPkg(t);
                                        boolean all = true;
                                        for (int i = 1; i < 3; i++) {
                                            if (!hasPkg(ss[i], p2)) {
                                                all = false;
                                                break;
                                            }
                                        }
                                        if (all) {
                                            target.add(t);
                                        }
                                    }
                                } else {
                                    target.addAll(scopeSet(base));
                                }
                                final String val = tokensStr(target);
                                h.post(new Runnable() {
                                    public void run() {
                                        for (int i = 0; i < 3; i++) {
                                            snapScope(MODS[i]);
                                            scopeWriteAct(MODS[i], val, "对齐 · " + (mode == 0 ? "并集" : (mode == 1 ? "交集" : "以" + modName(base) + "为准")));
                                        }
                                        Audit.log("作用域对齐：" + (mode == 0 ? "并集" : (mode == 1 ? "交集" : "以" + modName(base) + "为准"))
                                                + " → 三个模块各 " + target.size() + " 个");
                                        toast("已对齐 · 每个模块 " + target.size() + " 个 · 重启容器应用生效");
                                        refresh();
                                        syncPage();
                                    }
                                });
                            }
                        });
                    }
                })
                .setNegativeButton("取消", null).show();
    }

    void badPage() {
        openPage("注入失败汇总");
        final LinearLayout b = pageBody;
        b.addView(text("从每个被注入应用的 boot.txt 里挑出带「失败点」「fail」「scope skip」「fatal」的行，按应用分组，最近的在最上面。看到某个类名反复失败，多半是应用更新后方法签名变了。", SUB, 10));
        final TextView tip = text("正在扫描…", SUB, 10);
        b.addView(tip);
        final LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        b.addView(box);
        Perf.bg(new Runnable() {
            public void run() {
                final ArrayList<String[]> hit = Logs.bad(modLogDirs0(), 12, 12);
                final String all = Logs.join(hit);
                h.post(new Runnable() {
                    public void run() {
                        box.removeAllViews();
                        if (hit.isEmpty()) {
                            tip.setText("没有找到失败记录。可能一切正常，也可能模块还没在这些应用里跑起来过（先打开那个应用一次再看）。");
                        } else {
                            int total = 0;
                            for (int i = 0; i < hit.size(); i++) {
                                final String dn = hit.get(i)[0];
                                String blk = hit.get(i)[1];
                                total += Logs.lines(blk);
                                box.addView(text("【" + dn + "】", TXT, 11));
                                final TextView tv = text(blk.trim(), SUB, 10);
                                tv.setTextIsSelectable(true);
                                box.addView(tv);
                                Button more = chip("看这个应用的完整启动日志", false);
                                more.setTextSize(11);
                                more.setOnClickListener(new View.OnClickListener() {
                                    public void onClick(View v) {
                                        File[] ds = modLogDirs0();
                                        for (int k = 0; k < ds.length; k++) {
                                            if (ds[k].getName().equals(dn)) {
                                                showModLog(ds[k], dn);
                                                return;
                                            }
                                        }
                                        toast("这个日志目录已经不在了");
                                    }
                                });
                                box.addView(more);
                            }
                            tip.setText("共 " + total + " 条，来自 " + hit.size() + " 个应用。");
                        }
                        pageBody.addView(actRow("复制全部", "把上面这些整段复制走，方便发给作者", "复制", new View.OnClickListener() {
                            public void onClick(View v) {
                                copyLogText(all.length() == 0 ? "（没有失败记录）" : all);
                                toast("已复制");
                            }
                        }));
                        pageBody.addView(actRow("模块日志", "要看完整启动步骤和每步耗时，去模块日志页", "打开", new View.OnClickListener() {
                            public void onClick(View v) {
                                modLogPage();
                            }
                        }));
                    }
                });
            }
        });
    }

    void showModLog(File d, String nm) {
        StringBuilder sb = new StringBuilder();
        String[] fs = new String[]{"boot.txt", "ui.txt", "config.txt", "inj_ball.ts"};
        for (int i = 0; i < fs.length; i++) {
            File f = new File(d, fs[i]);
            if (!f.isFile() || f.length() == 0) {
                continue;
            }
            String tx = readText(f);
            if (tx == null) {
                continue;
            }
            if (tx.length() > 6000) {
                tx = "…（前 " + (tx.length() - 6000) + " 字已省略）\n" + tx.substring(tx.length() - 6000);
            }
            sb.append("=== ").append(fs[i]).append(" ===\n").append(tx).append("\n\n");
        }
        if (sb.length() == 0) {
            sb.append("这个目录里没有可读的日志文件。");
        }
        copyLogText(sb.toString());
        dlg(nm, sb.toString(), "复制", "关闭", new Runnable() {
            public void run() {
                toast("已复制到剪贴板");
            }
        });
    }

    int clearModLogs() {
        int n = 0;
        File[] ds = modLogDirs0();
        for (int i = 0; i < ds.length; i++) {
            String[] fs = new String[]{"boot.txt", "ui.txt"};
            for (int k = 0; k < fs.length; k++) {
                File f = new File(ds[i], fs[k]);
                if (f.isFile() && f.delete()) {
                    n++;
                }
            }
        }
        logDirCache = null;
        return n;
    }

    void copyLogText(String s) {
        try {
            android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(android.content.ClipData.newPlainText("log", s));
        } catch (Throwable t) {
        }
    }

    File lastSupport;

    void shareSupport() {
        if (lastSupport == null || !lastSupport.exists()) {
            toast("先点一次「一键反馈包」打包");
            return;
        }
        try {
            Class<?> sc = Class.forName("android.os.StrictMode");
            sc.getMethod("disableDeathOnFileUriExposure").invoke(null);
        } catch (Throwable t0) {
        }
        try {
            Intent it = new Intent(Intent.ACTION_SEND);
            it.setType("application/zip");
            it.putExtra(Intent.EXTRA_STREAM, Uri.fromFile(lastSupport));
            it.putExtra(Intent.EXTRA_SUBJECT, "蜥蜴免root修改器 反馈包");
            it.putExtra(Intent.EXTRA_TEXT, "反馈包：" + lastSupport.getName());
            it.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(it, "把反馈包发给作者"));
        } catch (Throwable t) {
            err("分享失败", "包在这里：\n" + lastSupport.getAbsolutePath()
                    + "\n\n用文件管理器打开这个路径，手动发出去也行。");
        }
    }

    String exportSupport() {
        java.util.zip.ZipOutputStream zo = null;
        try {
            File dir = new File(pubDir(), "反馈");
            if (!dir.exists()) {
                dir.mkdirs();
            }
            String ts = new java.text.SimpleDateFormat("MMdd-HHmm", java.util.Locale.CHINA).format(new java.util.Date());
            StringBuilder info = new StringBuilder();
            info.append("蜥蜴免root修改器 ").append(verName()).append('\n');
            info.append("设备：").append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append('\n');
            info.append("系统：Android ").append(Build.VERSION.RELEASE).append(" (SDK ").append(Build.VERSION.SDK_INT).append(")\n");
            info.append("ABI：").append(Build.SUPPORTED_ABIS == null ? "?" : java.util.Arrays.toString(Build.SUPPORTED_ABIS)).append('\n');
            info.append("本进程：").append(is64() ? "64 位" : "32 位").append('\n');
            info.append("内核就绪：").append(coreOk()).append(" / 32 内核：").append(kernel32()).append('\n');
            info.append("空间：").append(Bb.users().size()).append('\n');
            ArrayList<Integer> us = Bb.users();
            for (int i = 0; i < us.size(); i++) {
                int u = us.get(i).intValue();
                info.append("  [").append(u).append("] ").append(spaceName(u)).append(" ").append(apps(u).size()).append(" 个\n");
            }
            info.append("开关：HideRoot=").append(swGet("HideRoot")).append(" HideXposed=").append(swGet("HideXposed"))
                    .append(" Daemon=").append(swGet("DaemonEnable")).append('\n');
            info.append("上次安装：").append(sp.getString("lastInstall", "-")).append('\n');
            File f = new File(dir, "反馈-" + ts + ".zip");
            zo = new java.util.zip.ZipOutputStream(new java.io.BufferedOutputStream(new java.io.FileOutputStream(f)));
            zo.putNextEntry(new ZipEntry("info.txt"));
            zo.write(info.toString().getBytes("UTF-8"));
            zo.closeEntry();
            String lg = readLog();
            if (lg != null && lg.length() > 0) {
                zo.putNextEntry(new ZipEntry("log.txt"));
                zo.write(lg.getBytes("UTF-8"));
                zo.closeEntry();
            }
            zo.putNextEntry(new ZipEntry("cfg.txt"));
            zo.write(exportCfg().getBytes("UTF-8"));
            zo.closeEntry();
            String[] g = new String[]{"LizardBox/xp_scope.txt", "LizardBox/scope", "LizardBox/groups.txt", "LizardBox/change.log"};
            for (int i = 0; i < g.length; i++) {
                try {
                    File mf = new File(android.os.Environment.getExternalStorageDirectory(), g[i]);
                    if (mf.isFile() && mf.length() > 0) {
                        zo.putNextEntry(new ZipEntry("module-logs/" + mf.getName()));
                        zo.write(readText(mf).getBytes("UTF-8"));
                        zo.closeEntry();
                    } else if (mf.isDirectory()) {
                        File[] cs = mf.listFiles();
                        if (cs == null) {
                            continue;
                        }
                        StringBuilder sb = new StringBuilder();
                        for (int k = 0; k < cs.length; k++) {
                            sb.append(cs[k].getName()).append("\n");
                            sb.append(readText(cs[k])).append("\n");
                        }
                        zo.putNextEntry(new ZipEntry("module-logs/scope.txt"));
                        zo.write(sb.toString().getBytes("UTF-8"));
                        zo.closeEntry();
                    }
                } catch (Throwable t) {
                }
            }
            try {
                File dd = new File(Share.dir(), "diag");
                File[] df = dd.listFiles();
                if (df != null && df.length > 0) {
                    java.util.Arrays.sort(df, new java.util.Comparator<File>() {
                        public int compare(File a, File b) {
                            long x = a.lastModified();
                            long y = b.lastModified();
                            return x == y ? 0 : (x > y ? -1 : 1);
                        }
                    });
                    for (int i = 0; i < df.length && i < 5; i++) {
                        if (!df[i].isFile() || df[i].length() <= 0) {
                            continue;
                        }
                        zo.putNextEntry(new ZipEntry("diag/" + df[i].getName()));
                        zo.write(readText(df[i]).getBytes("UTF-8"));
                        zo.closeEntry();
                    }
                }
            } catch (Throwable t) {
            }
            int budget = 600 * 1024;
            File[] gd = modLogDirs();
            for (int i = 0; i < gd.length && i < 12 && budget > 0; i++) {
                String[] fs = new String[]{"boot.txt", "ui.txt", "config.txt", "inj_ball.ts"};
                for (int k = 0; k < fs.length && budget > 0; k++) {
                    try {
                        File mf = new File(gd[i], fs[k]);
                        if (!mf.isFile() || mf.length() == 0) {
                            continue;
                        }
                        String tx = readText(mf);
                        if (tx == null || tx.length() == 0) {
                            continue;
                        }
                        if (tx.length() > 12000) {
                            tx = tx.substring(tx.length() - 12000);
                        }
                        byte[] by = tx.getBytes("UTF-8");
                        if (by.length > budget) {
                            continue;
                        }
                        budget -= by.length;
                        zo.putNextEntry(new ZipEntry("module-logs/" + gd[i].getName() + "-" + fs[k]));
                        zo.write(by);
                        zo.closeEntry();
                    } catch (Throwable t) {
                    }
                }
            }
            zo.close();
            log("support zip " + f.getName());
            lastSupport = f;
            return "已打包：\n" + f.getAbsolutePath()
                    + "\n\n点下面「发给作者」，可以直接发到微信 / QQ / 邮箱 / 豆包。"
                    + "\n里面只有设备信息、日志和配置，不含应用里的隐私数据。";
        } catch (Throwable t) {
            log("support fail " + t);
            return "打包失败：" + t;
        } finally {
            Io.close(zo);
        }
    }

    boolean isBuiltin(String pkg) {
        return "com.tyxy.ga".equals(pkg) || "com.tyxy.fx".equals(pkg) || "com.tyxy.tmod".equals(pkg);
    }

    boolean isFav(String pkg) {
        String f = sp.getString("fav", "");
        return f.indexOf("[" + pkg + "]") >= 0;
    }

    void toggleFav(String pkg) {
        String f = sp.getString("fav", "");
        String one = "[" + pkg + "]";
        if (f.indexOf(one) >= 0) {
            f = f.replace(one, "");
        } else {
            f = one + f;
        }
        sp.edit().putString("fav", f).commit();
        renderContainer();
    }

    GradientDrawable roundStroke(int color, int radius, int strokeColor, int sw) {
        GradientDrawable d = round(color, radius);
        d.setStroke(dp(sw), strokeColor);
        return d;
    }

    Button pill(String s, boolean main, int w) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextSize(11);
        b.setTextColor(main ? BG : TXT);
        b.setBackground(main ? grad(ac, ac2, 13) : roundStroke(0x14FFFFFF, 13, 0x33FFFFFF, 1));
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setMinimumHeight(0);
        b.setPadding(0, 0, 0, 0);
        b.setLayoutParams(new LinearLayout.LayoutParams(dp(w), dp(32)));
        return b;
    }

    void popupAt(View anchor, String[] items, final DialogInterface.OnClickListener cb) {
        android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
        final int sw = dm.widthPixels;
        final int sh = dm.heightPixels;
        int[] loc = new int[2];
        try {
            anchor.getLocationOnScreen(loc);
        } catch (Throwable t) {
        }
        final int mw = Math.min(dp(232), sw - dp(24));
        ScrollView sc = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(roundStroke(0xFF13241D, 18, 0x3DFFFFFF, 1));
        box.setPadding(dp(5), dp(5), dp(5), dp(5));
        final PopupWindow[] pws = new PopupWindow[1];
        for (int i = 0; i < items.length; i++) {
            final int k = i;
            TextView t = new TextView(this);
            t.setText(items[i]);
            t.setTextColor(TXT);
            t.setTextSize(13);
            t.setPadding(dp(14), dp(11), dp(14), dp(11));
            t.setBackground(ripple(0x00000000, 12));
            t.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    try {
                        pws[0].dismiss();
                    } catch (Throwable t) {
                    }
                    if (cb != null) {
                        cb.onClick(null, k);
                    }
                }
            });
            box.addView(t);
        }
        sc.addView(box);
        PopupWindow pw = new PopupWindow(sc, mw, WindowManager.LayoutParams.WRAP_CONTENT, true);
        pws[0] = pw;
        pw.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0x00000000));
        pw.setOutsideTouchable(true);
        pw.setFocusable(true);
        pw.setElevation(dp(12));
        int maxH = (int) (sh * 0.62f);
        try {
            sc.measure(View.MeasureSpec.makeMeasureSpec(mw, View.MeasureSpec.AT_MOST), View.MeasureSpec.UNSPECIFIED);
        } catch (Throwable t) {
        }
        int h = Math.min(sc.getMeasuredHeight() > 0 ? sc.getMeasuredHeight() : maxH, maxH);
        pw.setHeight(h);
        int x = loc[0] + anchor.getWidth() - mw;
        if (x < dp(8)) {
            x = dp(8);
        }
        if (x + mw > sw - dp(8)) {
            x = sw - dp(8) - mw;
        }
        int y = loc[1] + anchor.getHeight() + dp(4);
        if (y + h > sh - dp(28)) {
            y = Math.max(dp(28), loc[1] - h - dp(4));
        }
        try {
            pw.showAtLocation(getWindow().getDecorView(), Gravity.NO_GRAVITY, x, y);
        } catch (Throwable t) {
            log("popup fail " + t);
        }
    }

    void appMenu(View anchor, final String pkg, final String label, final int user, boolean xp) {
        ArrayList<String> it = new ArrayList<String>();
        it.add("打开");
        it.add("重新启动");
        it.add("停止");
        it.add("多开一份");
        it.add(isFav(pkg) ? "取消置顶" : "置顶");
        it.add("设分组");
        it.add("桌面快捷方式");
        it.add("清空数据");
        it.add("导出 APK");
        it.add("迁移空间");
        it.add("应用信息");
        if (xp) {
            it.add("管理作用域");
            it.add(inScope("com.tyxy.ga", pkg, user) ? "移出辅助作用域" : "加进辅助作用域");
        }
        it.add("卸载这份");
        it.add("全部卸载（含多开）");
        it.add("诊断");
        String[] items = it.toArray(new String[0]);
        popupAt(anchor, items, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                String pick = (w >= 0 && w < items.length) ? items[w] : "";
                if ("打开".equals(pick)) {
                    open(pkg, user);
                } else if ("重新启动".equals(pick)) {
                    restartApp(pkg, label, user);
                } else if ("加进辅助作用域".equals(pick) || "移出辅助作用域".equals(pick)) {
                    boolean now = "加进辅助作用域".equals(pick);
                    scopeToggle("com.tyxy.ga", pkg, user, now);
                    toast(now ? "已加进辅助作用域 · 重开应用生效" : "已移出辅助作用域 · 重开应用生效");
                    renderContainer();
                } else if ("停止".equals(pick)) {
                    toast(Bb.stop(pkg, user) ? "已停止" : "没在运行或停止失败");
                } else if ("多开一份".equals(pick)) {
                    doFork(pkg);
                } else if ("置顶".equals(pick) || "取消置顶".equals(pick)) {
                    toggleFav(pkg);
                } else if ("设分组".equals(pick)) {
                    groupPick(pkg, label);
                } else if ("桌面快捷方式".equals(pick)) {
                    shortcut(pkg, label, user);
                } else if ("清空数据".equals(pick)) {
                    new AlertDialog.Builder(Box.this).setTitle("清空 " + label + " 的数据")
                            .setMessage("只清 " + spaceName(user) + " 这一份，其他空间不动。")
                            .setPositiveButton("清空", new DialogInterface.OnClickListener() {
                                public void onClick(DialogInterface dd, int ww) {
                                    toast(Bb.clear(pkg, user) ? "已清空" : "清空失败");
                                    renderContainer();
                                }
                            }).setNegativeButton("取消", null).show();
                } else if ("导出 APK".equals(pick)) {
                    exportApk(pkg);
                } else if ("迁移空间".equals(pick)) {
                    migrate(pkg, label, user);
                } else if ("应用信息".equals(pick)) {
                    detail(pkg, label, user);
                } else if ("管理作用域".equals(pick)) {
                    moduleScopePick(pkg);
                } else if ("卸载这份".equals(pick)) {
                    confirmUninstall(pkg, label, user);
                } else if ("全部卸载（含多开）".equals(pick)) {
                    uninstallAll(pkg, label);
                } else if ("诊断".equals(pick)) {
                    diag(pkg, label, user);
                }
            }
        });
    }

    void restartApp(final String pkg, final String label, final int user) {
        say("正在重启 " + label + "…");
        Perf.bg(new Runnable() {
            public void run() {
                boolean sent = false;
                try {
                    sent = Bb.stop(pkg, user);
                } catch (Throwable t) {
                }
                try {
                    Thread.sleep(sent ? 750 : 200);
                } catch (Throwable t) {
                }
                try {
                    Bb.stop(pkg, user);
                } catch (Throwable t) {
                }
                try {
                    Thread.sleep(300);
                } catch (Throwable t) {
                }
                h.post(new Runnable() {
                    public void run() {
                        say("");
                        open(pkg, user);
                        toast("已重启 · " + label);
                    }
                });
            }
        }, "tyxy-restart");
    }

    void diagPick() {
        final ArrayList<String[]> en = scopeEntries();
        if (en.isEmpty()) {
            toast("容器里还没有装应用");
            return;
        }
        String[] items = new String[en.size()];
        for (int i = 0; i < en.size(); i++) {
            items[i] = en.get(i)[2];
        }
        pickSheet("给哪个应用出诊断单", items, 0, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (w < 0 || w >= en.size()) {
                    return;
                }
                String pkg = en.get(w)[0];
                int uid = 0;
                try {
                    uid = Integer.parseInt(en.get(w)[1]);
                } catch (Throwable t) {
                }
                diag(pkg, labelOfPkg(pkg), uid);
            }
        });
    }

    void diagGroupPick() {
        final ArrayList<String> nm = new ArrayList<String>();
        final ArrayList<String> key = new ArrayList<String>();
        nm.add("全部应用");
        key.add("");
        nm.add("未分组");
        key.add("-");
        ArrayList<String> gs = Grp.list();
        for (int i = 0; i < gs.size(); i++) {
            nm.add(gs.get(i));
            key.add(gs.get(i));
        }
        pickSheet("诊断哪一组", nm.toArray(new String[0]), 0, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (w < 0 || w >= key.size()) {
                    return;
                }
                String g = key.get(w);
                ArrayList<String> pk = groupPkgs(g);
                if (pk.isEmpty()) {
                    toast("这一组没有应用");
                    return;
                }
                batchDiag(pk, "诊断 · " + (g.length() == 0 ? "全部应用" : "-".equals(g) ? "未分组" : g));
            }
        });
    }

    Dx.Row rowOf(String pkg, String label, int user, HashMap<String, Dx.Hit> pool) {
        return rowOf(pkg, label, user, pool, false);
    }

    Dx.Row rowOf(String pkg, String label, int user, HashMap<String, Dx.Hit> pool, boolean light) {
        Dx.Row r = new Dx.Row();
        r.pkg = pkg;
        r.label = label == null || label.length() == 0 ? pkg : label;
        ArrayList<Integer> us = Bb.users();
        int n = 0;
        int firstU = -1;
        for (int i = 0; i < us.size(); i++) {
            int uu = us.get(i).intValue();
            if (Bb.installed(pkg, uu)) {
                n++;
                if (firstU < 0) {
                    firstU = uu;
                }
            }
        }
        int u0 = user;
        if (!Bb.installed(pkg, user) && firstU >= 0) {
            u0 = firstU;
        }
        r.user = u0;
        r.space = spaceName(u0);
        r.grp = Grp.of(pkg);
        r.tpls = Trail.text(pkg);
        r.ver = verName();
        r.installed = n > 0;
        r.inst = n;
        if (light) {
            r.abi = "没读";
        } else {
            int ab = abi(privApk(pkg));
            r.abi = ab == 64 ? "64 位" : ab == 32 ? "32 位（要 32 内核）" : "读不到 so";
        }
        r.modOn = Bb.moduleEnabled(MODS[0]);
        r.hasOwn = Own.has(pkg);
        r.ownGa = Own.in(pkg, MODS[0]);
        r.ownBody = Own.body(pkg);
        for (int i = 0; i < MODS.length; i++) {
            r.want[i] = inScope(MODS[i], pkg, u0);
        }
        String v = sp.getString("sc_" + MODS[0], "");
        r.raw = Dx.rawTokens(scopeRaw(MODS[0]), pkg);
        r.mirror = mirrorText(v);
        Dx.Hit h = pool == null ? null : pool.get(pkg);
        r.hit = h == null ? Dx.scan(pkg) : h;
        r.v = Dx.verdict(r);
        return r;
    }

    String scopeRaw(String mp) {
        String out = "";
        try {
            File e = scopeFile();
            if (e.isFile()) {
                String[] ls = readSmall(e).split("\n");
                for (int i = 0; i < ls.length; i++) {
                    String t = ls[i].trim();
                    int p = t.indexOf('=');
                    if (p > 0 && t.substring(0, p).trim().equals(mp)) {
                        out = t.substring(p + 1).trim();
                    }
                }
                return out;
            }
        } catch (Throwable t) {
        }
        try {
            String[] ls = Logs.read(Share.scope()).split("\n");
            for (int i = 0; i < ls.length; i++) {
                String t = ls[i].trim();
                int p = t.indexOf('=');
                if (p > 0 && t.substring(0, p).trim().equals(mp)) {
                    out = t.substring(p + 1).trim();
                }
            }
        } catch (Throwable t) {
        }
        return out;
    }

    String ownConflict(Dx.Row r) {
        if (!r.hasOwn) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < MODS.length; i++) {
            String v = scopeRaw(MODS[i]);
            if (v.length() == 0) {
                continue;
            }
            boolean tot = inScopeVal(v, r.pkg);
            boolean own = r.want[i];
            if (tot != own) {
                if (sb.length() > 0) {
                    sb.append(" / ");
                }
                sb.append(MODN[i]).append(tot ? "总表放行" : "总表拦着").append(own ? "、专属文件放行" : "、专属文件拦着");
            }
        }
        return sb.toString();
    }

    String mirrorText(String v) {
        String a = v == null ? "" : v.trim();
        String f = scopeRaw(MODS[0]);
        if (a.equals(f)) {
            return a.length() == 0 ? "界面与总表都是空（等于全部应用）" : "界面与总表一致";
        }
        return "界面 " + (a.length() == 0 ? "空" : a) + " ≠ 总表 " + (f.length() == 0 ? "空" : f);
    }

    void diag(final String pkg, final String label, final int user) {
        openPage("诊断单 · " + label);
        final LinearLayout b = pageBody;
        b.addView(text("只读取证：把名单、专属文件、模板、模块自己写的启动日志摆到一起，给一句结论和下一步。这一页不改任何东西。", SUB, 10));
        final TextView tip = text("正在取证…", SUB, 10);
        b.addView(tip);
        final LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        b.addView(box);
        Perf.bg(new Runnable() {
            public void run() {
                final Dx.Row r = rowOf(pkg, label, user, null);
                h.post(new Runnable() {
                    public void run() {
                        fillDiag(r, box, tip);
                    }
                });
            }
        });
    }

    void fillDiag(final Dx.Row r, LinearLayout box, TextView tip) {
        tip.setText("容器 " + r.ver + " · " + Dx.stamp() + " · 只读");
        box.removeAllViews();
        boolean good = r.v == Dx.OK || r.v == Dx.OWN_FORCE;
        box.addView(text(Dx.mark(r.v) + " " + Dx.name(r.v, r.want[0]), good ? acl : TXT, 15));
        box.addView(text(Dx.why(r.v), SUB, 10));

        section("应用");
        box.addView(actRow(r.label, r.pkg, r.abi, null));
        box.addView(actRow("空间与份数", r.space + "（user " + r.user + "）· 容器里共 " + r.inst + " 份 · 辅助模块" + (r.modOn ? "已开注入" : "注入开关是关的"), r.inst > 0 ? r.inst + " 份" : "没有", null));

        section("名单");
        for (int i = 0; i < MODS.length; i++) {
            final boolean on = r.want[i];
            String d0;
            if (on) {
                d0 = r.hasOwn ? "专属文件里写着它" : "在总表里";
            } else {
                d0 = r.hasOwn ? "专属文件里没有它，总表勾了也不进" : "不在名单里";
            }
            box.addView(actRow(MODN[i], d0, on ? "在" : "不在", null));
        }
        box.addView(actRow("总表原始写法", r.raw.length() == 0 ? "名单里没有这个包" : r.raw, r.raw.indexOf('@') >= 0 ? "@uid" : "", null));
        box.addView(actRow("界面镜像", Dx.cut(r.mirror, 68), null, null));

        section("专属作用域文件");
        if (r.hasOwn) {
            box.addView(actRow("scope/" + r.pkg + ".txt", r.ownBody.length() == 0 ? "空文件（等于这个包全部关掉）" : r.ownBody.replace("\n", " / "), "有", null));
            box.addView(actRow("删掉这个文件", "让它回到总表判断，删之前先把内容给你看一遍", "删", new View.OnClickListener() {
                public void onClick(View v) {
                    delOwnScope(r.pkg, r.label, r.user);
                }
            }));
        } else {
            box.addView(actRow("没有专属文件", "这个包完全按总表判断，改总表就生效", null, null));
        }
        String cf = ownConflict(r);
        if (cf.length() > 0) {
            box.addView(actRow("两处说法不一致", cf + "。模块只认专属文件，总表这条对它无效", "注意", null));
        }

        section("归属");
        box.addView(actRow("分组", r.grp.length() == 0 ? "未分组" : r.grp, null, null));
        box.addView(actRow("模板", r.tpls.length() == 0 ? "不在任何模板里" : r.tpls, null, null));

        section("注入证据");
        if (r.hit.found) {
            box.addView(actRow("日志目录", r.hit.dir + " · " + r.hit.lines + " 行 · 最后 " + Dx.ago(r.hit.ts), null, null));
            box.addView(actRow("模块原话", r.hit.why.length() == 0 ? "这一行没写判定依据" : r.hit.why, null, null));
            if (r.hit.bad.length() > 0) {
                box.addView(actRow("失败点", Dx.cut(r.hit.bad, 120), null, null));
            }
        } else {
            box.addView(text("Download/TYXY 下所有 ga* 目录都查过了，没有这个包的任何一行。", SUB, 10));
        }

        section("下一步");
        box.addView(text(Dx.act(r.v), SUB, 11));
        View fix = diagFixView(r);
        if (fix != null) {
            box.addView(fix);
        }

        LinearLayout bar = new LinearLayout(this);
        bar.setPadding(0, dp(12), 0, 0);
        Button c1 = chip("复制诊断单", true);
        c1.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                copyStr(Dx.text(r));
                toast("诊断单已复制");
            }
        });
        Button c2 = chip("存成文件", false);
        c2.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Dx.save(r, Dx.text(r));
                toast("已存到 LizardBox/diag/" + r.pkg + "-….txt");
            }
        });
        Button c3 = chip("看日志", false);
        c3.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                openAppLog(r.pkg);
            }
        });
        bar.addView(c1, new LinearLayout.LayoutParams(0, dp(40), 1f));
        LinearLayout.LayoutParams q2 = new LinearLayout.LayoutParams(0, dp(40), 1f);
        q2.setMargins(dp(8), 0, dp(8), 0);
        bar.addView(c2, q2);
        bar.addView(c3, new LinearLayout.LayoutParams(0, dp(40), 1f));
        box.addView(bar);

        box.addView(actRow("重新取证", "刚打开过应用、刚改过名单，想再看一遍就点这里", "重看", new View.OnClickListener() {
            public void onClick(View v) {
                diag(r.pkg, r.label, r.user);
            }
        }));
        box.addView(actRow("作用域生效验证", "同样的判据，一次看全部应用", "打开", new View.OnClickListener() {
            public void onClick(View v) {
                verifyPage();
            }
        }));
    }

    View diagFixView(final Dx.Row r) {
        if (r.v == Dx.NOT_INST) {
            return actRow("把这个包从三个模块的名单里清掉", "它在这个空间已经没装了，留着只会让巡检一直报", "清掉", new View.OnClickListener() {
                public void onClick(View v) {
                    for (int i = 0; i < MODS.length; i++) {
                        scopeToggle(MODS[i], r.pkg, r.user, false);
                    }
                    Audit.log("诊断单：" + r.pkg + " 已没装，从三个模块名单清掉");
                    toast("已清掉 · 重新取证");
                    diag(r.pkg, r.label, r.user);
                }
            });
        }
        if (r.v == Dx.MOD_OFF) {
            return actRow("打开辅助模块的注入开关", "现在是关的，所有应用都不会被注入", "打开", new View.OnClickListener() {
                public void onClick(View v) {
                    setMod(MODS[0], true);
                    Audit.log("诊断单：打开辅助模块注入开关");
                    toast("开关已打开 · 重启那个应用生效");
                    diag(r.pkg, r.label, r.user);
                }
            });
        }
        if (r.v == Dx.OWN_BLOCK) {
            return actRow("把辅助模块写进专属文件", "专属文件存在时它说了算，加进去这一份才会被注入", "加进去", new View.OnClickListener() {
                public void onClick(View v) {
                    boolean ok = Own.set(r.pkg, MODS[0], true);
                    Audit.log("诊断单：专属文件 " + r.pkg + " 加上辅助模块" + (ok ? "" : " 失败"));
                    toast(ok ? "已写进专属文件 · 重启应用生效" : "写入失败，检查存储权限");
                    diag(r.pkg, r.label, r.user);
                }
            });
        }
        if (r.v == Dx.UNEXPECTED) {
            return actRow("把它移出名单", "日志显示它其实被注入了，但名单里没有它", "移出", new View.OnClickListener() {
                public void onClick(View v) {
                    scopeToggle(MODS[0], r.pkg, r.user, false);
                    Audit.log("诊断单：把 " + r.pkg + " 从辅助模块移出（日志显示它其实被注入）");
                    toast("已移出 · 重启那个应用生效");
                    diag(r.pkg, r.label, r.user);
                }
            });
        }
        if (r.v == Dx.NO_LOG) {
            return actRow("启动它一次", "跑一次模块才会写下第一行，回来再看结论就准了", "启动", new View.OnClickListener() {
                public void onClick(View v) {
                    open(r.pkg, r.user);
                }
            });
        }
        if (r.v == Dx.OWN_FORCE) {
            return actRow("删掉专属文件", "现在靠它放行；删掉就回到总表，总表没勾的话就不进了", "删", new View.OnClickListener() {
                public void onClick(View v) {
                    delOwnScope(r.pkg, r.label, r.user);
                }
            });
        }
        if (r.v == Dx.NOT_IN) {
            if (r.hasOwn) {
                return actRow("删掉专属文件回到总表", "日志里写的是专属作用域拦的，删掉这个文件就按总表走", "删", new View.OnClickListener() {
                    public void onClick(View v) {
                        delOwnScope(r.pkg, r.label, r.user);
                    }
                });
            }
            return actRow("把辅助模块重新勾一次", "名单看着有却不生效，重写一遍能让模块重新读总表", "重写", new View.OnClickListener() {
                public void onClick(View v) {
                    scopeToggle(MODS[0], r.pkg, r.user, false);
                    scopeToggle(MODS[0], r.pkg, r.user, true);
                    Audit.log("诊断单：重写 " + r.pkg + " 的辅助作用域");
                    toast("已重写 · 重启那个应用生效");
                    diag(r.pkg, r.label, r.user);
                }
            });
        }
        return null;
    }

    int batchRank(int v) {
        if (v == Dx.NOT_IN || v == Dx.OWN_BLOCK) {
            return 0;
        }
        if (v == Dx.UNEXPECTED) {
            return 1;
        }
        if (v == Dx.MOD_OFF || v == Dx.NOT_INST) {
            return 2;
        }
        if (v == Dx.NO_LOG) {
            return 3;
        }
        return 4;
    }

    void batchDiag(final ArrayList<String> pkgs, final String title) {
        openPage(title);
        final LinearLayout b = pageBody;
        b.addView(text("一组应用一起取证：每个包一条结论，点进去就是它自己的诊断单。一次最多 300 个，全部只读。", SUB, 10));
        final TextView tip = text("正在取证…", SUB, 10);
        b.addView(tip);
        final LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        b.addView(box);
        final ArrayList<String> list = new ArrayList<String>(pkgs);
        Perf.bg(new Runnable() {
            public void run() {
                HashMap<String, Dx.Hit> pool = Dx.all();
                int cap = list.size() > 300 ? 300 : list.size();
                final ArrayList<Dx.Row> rs = new ArrayList<Dx.Row>();
                for (int i = 0; i < cap; i++) {
                    rs.add(rowOf(list.get(i), labelOfPkg(list.get(i)), 0, pool, true));
                }
                h.post(new Runnable() {
                    public void run() {
                        fillBatch(rs, box, tip, list.size());
                    }
                });
            }
        });
    }

    void fillBatch(final ArrayList<Dx.Row> rs, LinearLayout box, TextView tip, int total) {
        int bad = 0;
        int un = 0;
        int no = 0;
        int ok = 0;
        int other = 0;
        for (int i = 0; i < rs.size(); i++) {
            int v = rs.get(i).v;
            if (v == Dx.NOT_IN || v == Dx.OWN_BLOCK) {
                bad++;
            } else if (v == Dx.UNEXPECTED) {
                un++;
            } else if (v == Dx.NO_LOG) {
                no++;
            } else if (v == Dx.OK || v == Dx.OWN_FORCE) {
                ok++;
            } else {
                other++;
            }
        }
        tip.setText("看了 " + rs.size() + " 个（名单里共 " + total + " 个）· 生效 " + ok + " · 被拦 " + bad + " · 没跑过 " + no + " · 没勾却进 " + un + (other > 0 ? " · 其他 " + other : ""));
        java.util.Collections.sort(rs, new java.util.Comparator<Dx.Row>() {
            public int compare(Dx.Row a, Dx.Row b) {
                int x = batchRank(a.v);
                int y = batchRank(b.v);
                return x == y ? a.pkg.compareTo(b.pkg) : (x < y ? -1 : 1);
            }
        });
        box.removeAllViews();
        if (rs.isEmpty()) {
            box.addView(text("这一组里没有可诊断的应用。", SUB, 11));
            return;
        }
        int show = rs.size() > 60 ? 60 : rs.size();
        for (int i = 0; i < show; i++) {
            final Dx.Row r = rs.get(i);
            box.addView(actRow(Dx.mark(r.v) + " " + (r.label.equals(r.pkg) ? r.pkg : r.label), r.pkg + " · " + Dx.name(r.v, r.want[0]) + (r.hit.lines > 0 ? " · " + r.hit.lines + " 行 · " + Dx.ago(r.hit.ts) : ""), "诊断", new View.OnClickListener() {
                public void onClick(View v) {
                    toDiag(r);
                }
            }));
        }
        if (rs.size() > show) {
            box.addView(text("…还有 " + (rs.size() - show) + " 个，复制汇总能看到全部", SUB, 10));
        }
        final StringBuilder sb = new StringBuilder();
        sb.append("批量诊断\n");
        sb.append("看了 ").append(rs.size()).append(" 个 · 生效 ").append(ok).append(" · 被拦 ").append(bad).append(" · 没跑过 ").append(no).append(" · 没勾却进 ").append(un).append('\n');
        for (int i = 0; i < rs.size(); i++) {
            sb.append(Dx.line(rs.get(i))).append('\n');
        }
        final String body = sb.toString();
        pageBody.addView(actRow("复制汇总", "每个包一行，连统计一起", "复制", new View.OnClickListener() {
            public void onClick(View v) {
                copyStr(body);
                toast("汇总已复制");
            }
        }));
        pageBody.addView(actRow("只看有问题的", "被拦 / 没勾却进 / 没跑过 共 " + (bad + un + no) + " 个", "筛一下", new View.OnClickListener() {
            public void onClick(View v) {
                ArrayList<String> only = new ArrayList<String>();
                for (int i = 0; i < rs.size(); i++) {
                    int q = rs.get(i).v;
                    if (q == Dx.NOT_IN || q == Dx.OWN_BLOCK || q == Dx.UNEXPECTED || q == Dx.NO_LOG) {
                        only.add(rs.get(i).pkg);
                    }
                }
                if (only.isEmpty()) {
                    toast("没有要看的了");
                    return;
                }
                batchDiag(only, "诊断 · 有问题的 " + only.size() + " 个");
            }
        }));
    }

    void toDiag(final Dx.Row r) {
        diag(r.pkg, r.label, r.user);
    }

    void uninstallAll(final String pkg, final String label) {
        final ArrayList<Integer> us = Bb.users();
        int n = 0;
        for (int i = 0; i < us.size(); i++) {
            if (Bb.installed(pkg, us.get(i).intValue())) {
                n++;
            }
        }
        if (n == 0) {
            toast("已经不在了");
            return;
        }
        new AlertDialog.Builder(this).setTitle("全部卸载 " + label)
                .setMessage("会把这个应用在所有空间里的 " + n + " 份一起卸载，数据一起删。\n只留其他应用不动。")
                .setPositiveButton("全部卸载", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        int ok = 0;
                        for (int i = 0; i < us.size(); i++) {
                            int u = us.get(i).intValue();
                            if (Bb.installed(pkg, u) && Bb.uninstall(pkg, u)) {
                                ok++;
                            }
                        }
                        dropApps();
                        toast("卸载了 " + ok + " 份");
                        renderContainer();
                        refresh();
                    }
                })
                .setNegativeButton("取消", null).show();
    }

    View appCard(final String label, final String pkg, final int user, Drawable ic, int index, final boolean xp) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(11), dp(10), dp(9), dp(10));
        row.setBackground(ripple(CARD, 16));
        row.setElevation(dp(index % 2 == 0 ? 1 : 2));

        ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        if (ic != null) {
            iv.setImageDrawable(ic);
        } else {
            iv.setBackground(place());
        }
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(42), dp(42));
        ilp.setMargins(0, 0, dp(10), 0);
        row.addView(iv, ilp);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout nameRow = new LinearLayout(this);
        nameRow.setOrientation(LinearLayout.HORIZONTAL);
        nameRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView nm = text(label, TXT, 14);
        nm.setSingleLine(true);
        nm.setEllipsize(android.text.TextUtils.TruncateAt.END);
        nameRow.addView(nm, new LinearLayout.LayoutParams(0, -2, 1f));
        if (inScope("com.tyxy.ga", pkg, user)) {
            TextView tag = text("注入中", 0xFF0E1A14, 9);
            tag.setGravity(Gravity.CENTER);
            tag.setPadding(dp(6), dp(1), dp(6), dp(1));
            tag.setBackground(round(0xFF3FD68C, 7));
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-2, -2);
            tlp.setMargins(dp(6), 0, 0, 0);
            nameRow.addView(tag, tlp);
        }
        col.addView(nameRow);
        TextView sub = text(pkg, SUB, 10);
        sub.setSingleLine(true);
        sub.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        col.addView(sub);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, -2, 1f);
        clp.setMargins(0, 0, dp(8), 0);
        row.addView(col, clp);

        Button go = pill("启动", true, 54);
        go.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                open(pkg, user);
            }
        });
        row.addView(go);
        Button mu = pill("菜单", false, 54);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(dp(54), dp(32));
        mlp.setMargins(dp(6), 0, 0, 0);
        mu.setLayoutParams(mlp);
        mu.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                appMenu(v, pkg, label, user, xp);
            }
        });
        row.addView(mu);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 0, 0, dp(8));
        row.setLayoutParams(lp);
        return row;
    }

    void moduleCard(final String pkg, final String name, final String sub, final boolean fxOne) {
        LinearLayout body = secBody != null ? secBody : bodies[0];
        boolean have = Bb.installed(pkg, 0);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(12), dp(9), dp(12));
        GradientDrawable g = grad(mix(ac, 0xFF10251D, 0.22f), 0xFF101E19, 18);
        g.setStroke(dp(1), (ac & 0x00FFFFFF) | 0x66000000);
        row.setBackground(g);

        ImageView iv = new ImageView(this);
        Drawable d = iconOf(pkg);
        if (d == null) {
            try {
                File mf = moduleFile(pkg);
                if (mf.exists()) {
                    PackageInfo pi = getPackageManager().getPackageArchiveInfo(mf.getAbsolutePath(), 0);
                    if (pi != null && pi.applicationInfo != null) {
                        pi.applicationInfo.sourceDir = mf.getAbsolutePath();
                        pi.applicationInfo.publicSourceDir = mf.getAbsolutePath();
                        d = pi.applicationInfo.loadIcon(getPackageManager());
                        if (d != null) {
                            iconCache.put(pkg, d);
                        }
                    }
                }
            } catch (Throwable t) {
            }
        }
        if (d != null) {
            iv.setImageDrawable(d);
        } else {
            iv.setBackground(round(0x22FFFFFF, 12));
        }
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(44), dp(44));
        ilp.setMargins(0, 0, dp(11), 0);
        row.addView(iv, ilp);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView nm = text(name, TXT, 15);
        nm.setSingleLine(true);
        col.addView(nm);
        LinearLayout subRow = new LinearLayout(this);
        subRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView tag = text(have ? "内置模块" : "未装", BG, 9);
        tag.setGravity(Gravity.CENTER);
        tag.setSingleLine(true);
        tag.setPadding(dp(6), dp(1), dp(6), dp(1));
        tag.setBackground(round(have ? acl : 0xFFFFC46B, 7));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-2, -2);
        tlp.setMargins(0, 0, dp(7), 0);
        subRow.addView(tag, tlp);
        TextView sb = text(sub, 0xFF9ECDC0, 10);
        sb.setSingleLine(true);
        subRow.addView(sb, new LinearLayout.LayoutParams(0, -2, 1f));
        col.addView(subRow);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, -2, 1f);
        clp.setMargins(0, 0, dp(8), 0);
        row.addView(col, clp);

        Button go = pill(have ? "启动" : "安装", true, 54);
        go.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (Bb.installed(pkg, 0)) {
                    openModule(pkg, name);
                } else {
                    reinstallModule(pkg);
                }
            }
        });
        row.addView(go);
        Button mu = pill("菜单", false, 54);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(dp(54), dp(32));
        mlp.setMargins(dp(6), 0, 0, 0);
        mu.setLayoutParams(mlp);
        mu.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                moduleMenu(v, pkg, name, fxOne);
            }
        });
        row.addView(mu);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 0, 0, dp(8));
        row.setLayoutParams(lp);
        body.addView(row);
    }

    String assetOf(String pkg) {
        if ("com.tyxy.fx".equals(pkg)) {
            return "fx.apk";
        }
        if ("com.tyxy.tmod".equals(pkg)) {
            return "tr.apk";
        }
        return "fz.apk";
    }

    File moduleFile(String pkg) {
        return new File(getFilesDir(), assetOf(pkg));
    }

    void openModule(final String pkg, final String name) {
        say("正在打开 " + name + "…");
        Perf.bg(new Runnable() {
            public void run() {
                String r = "";
                try {
                    if (!Bb.installed(pkg, 0)) {
                        File f = moduleFile(pkg);
                        if (f.exists()) {
                            r = Bb.install(f, 0);
                            log("module app install " + pkg + " -> " + r);
                        }
                    }
                } catch (Throwable t) {
                    log("module app install fail " + t);
                }
                final boolean ok = Bb.launch(pkg, 0);
                h.post(new Runnable() {
                    public void run() {
                        if (ok) {
                            say("");
                        } else {
                            say("");
                            dlg("容器里打不开模块界面", "有两种办法：\n1) 把这个模块装到手机里直接打开设置页（配置写的是同一份文件，容器里照样生效）\n2) 就留在设置页里改，功能一样全", "装到手机打开", "就在这里改", new Runnable() {
                                public void run() {
                                    installModuleToPhone(pkg);
                                }
                            });
                        }
                    }
                });
            }
        });
    }

    void installModuleToPhone(final String pkg) {
        try {
            File f = moduleFile(pkg);
            forceAsset(assetOf(pkg), f);
            final File ff = f;
            if (canInstall()) {
                Intent i = new Intent(Intent.ACTION_VIEW);
                i.setDataAndType(Uri.parse("content://com.tyxy.box.apk/" + ff.getName()), "application/vnd.android.package-archive");
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
                toast("系统会让你确认安装，装完就能直接打开它的设置页");
            } else {
                dlg("先允许安装应用", "系统需要你允许本应用安装应用，装完就能打开模块设置页。", "去设置", "取消", new Runnable() {
                    public void run() {
                        askInstall();
                    }
                });
            }
        } catch (Throwable t) {
            err("装到手机失败", String.valueOf(t) + "\n可以直接导出 apk 手动装：应用菜单 → 导出 APK");
        }
    }

    void moduleMenu(View anchor, final String pkg, final String name, final boolean fxOne) {
        final boolean have = Bb.installed(pkg, 0);
        final ArrayList<String> it = new ArrayList<String>();
        it.add(have ? "打开模块界面" : "安装这个模块");
        if (fxOne) {
            it.add("触屏特效设置");
        }
        it.add("管理作用域");
        it.add("重装这个模块");
        it.add("复制包名");
        it.add("多开一份");
        it.add(isFav(pkg) ? "取消置顶" : "置顶");
        it.add("桌面快捷方式");
        it.add("清空数据");
        it.add("导出 APK");
        it.add("应用信息");
        it.add("诊断");
        it.add("卸载这个模块");
        it.add("看运行日志");
        String[] items = it.toArray(new String[0]);
        popupAt(anchor, items, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                int c = 0;
                int kOpen = c++;
                int kFx = fxOne ? c++ : -1;
                int kScope = c++;
                int kRe = c++;
                int kCopy = c++;
                int kFork = c++;
                int kFav = c++;
                int kCut = c++;
                int kWipe = c++;
                int kExp = c++;
                int kInfo = c++;
                int kDiag = c++;
                int kUn = c++;
                int kLog = c++;
                if (w == kOpen) {
                    if (have) {
                        openModule(pkg, name);
                    } else {
                        reinstallModule(pkg);
                    }
                } else if (w == kFx) {
                    fxPage();
                } else if (w == kScope) {
                    if (fxOne) {
                        fxScopePick();
                    } else {
                        moduleScopePick(pkg);
                    }
                } else if (w == kRe) {
                    reinstallModule(pkg);
                } else if (w == kCopy) {
                    copyPkg(pkg);
                } else if (w == kFork) {
                    doFork(pkg);
                } else if (w == kFav) {
                    toggleFav(pkg);
                } else if (w == kCut) {
                    shortcut(pkg, name, 0);
                } else if (w == kWipe) {
                    dlg("清空 " + name + " 的数据", "只清容器里这一份，模块本身还在。", "清空", "取消", new Runnable() {
                        public void run() {
                            toast(Bb.clear(pkg, 0) ? "已清空" : "清空失败");
                            dropApps();
                            renderContainer();
                        }
                    });
                } else if (w == kExp) {
                    exportApk(pkg);
                } else if (w == kInfo) {
                    detail(pkg, name, 0);
                } else if (w == kDiag) {
                    diag(pkg, name, 0);
                } else if (w == kUn) {
                    dlg("卸载 " + name, "卸载后这个模块在容器里就没了，想再用点「安装这个模块」或「重装」拉回来。", "卸载", "取消", new Runnable() {
                        public void run() {
                            Bb.uninstall(pkg, 0);
                            Bb.moduleSet(pkg, false);
                            sp.edit().putBoolean("com.tyxy.ga".equals(pkg) ? "fzDone" : ("com.tyxy.tmod".equals(pkg) ? "trDone" : "fxDone"), true).commit();
                            toast("已卸载 " + name);
                            dropApps();
                            renderContainer();
                        }
                    });
                } else {
                    logPage();
                }
            }
        });
    }

    void copyPkg(String pkg) {
        try {
            android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(android.content.ClipData.newPlainText("pkg", pkg));
            toast("已复制 " + pkg);
        } catch (Throwable t) {
            toast(pkg);
        }
    }

    void reinstallModule(final String pkg) {
        final File f = moduleFile(pkg);
        forceAsset(assetOf(pkg), f);
        toast("正在重装模块…");
        Perf.bg(new Runnable() {
            public void run() {
                String r = Bb.module(f, pkg);
                if (!"ok".equals(r)) {
                    Bb.unmodule(pkg);
                    r = Bb.module(f, pkg);
                }
                Bb.install(f, 0);
                sp.edit().remove("fzVC").remove("fzDone").remove("fxVC").remove("fxDone").commit();
                log("reinstall module " + pkg + " -> " + r + " vc=" + apkVC(f));
                final String rr = r;
                h.post(new Runnable() {
                    public void run() {
                        toast("ok".equals(rr) ? "模块已重装" : "重装结果：" + rr);
                        dropApps();
                        renderContainer();
                    }
                });
            }
        });
    }

    boolean isXpPkg(String pkg) {
        try {
            if (System.currentTimeMillis() - xpStamp > 8000) {
                xpSet.clear();
                ArrayList<String[]> ms = Bb.modules();
                for (int i = 0; i < ms.size(); i++) {
                    xpSet.add(ms.get(i)[0]);
                }
                xpStamp = System.currentTimeMillis();
            }
        } catch (Throwable t) {
        }
        return xpSet.contains(pkg);
    }

    int apkVC(File f) {
        try {
            PackageInfo pi = getPackageManager().getPackageArchiveInfo(f.getAbsolutePath(), 0);
            return pi == null ? -1 : pi.versionCode;
        } catch (Throwable t) {
            return -1;
        }
    }

    void forceAsset(String asset, File dst) {
        File tmp = new File(getCacheDir(), "frc_" + asset);
        try {
            copyAsset(asset, tmp);
            if (tmp.length() > 0) {
                if (dst.exists()) {
                    dst.delete();
                }
                copy(tmp, dst);
            }
        } catch (Throwable t) {
            log("forceAsset fail " + asset + " " + t);
            try {
                copyAsset(asset, dst);
            } catch (Throwable t2) {
            }
        } finally {
            tmp.delete();
        }
    }

    static final ConcurrentHashMap<String, Integer> AVC = new ConcurrentHashMap<String, Integer>();

    int assetVC(String n) {
        Integer c = AVC.get(n);
        if (c != null && c.intValue() > 0) {
            return c.intValue();
        }
        try {
            File t = new File(getCacheDir(), "_vc_" + n);
            copyAsset(n, t);
            int v = apkVC(t);
            t.delete();
            if (v > 0) {
                AVC.put(n, Integer.valueOf(v));
            }
            return v;
        } catch (Throwable e) {
            return -1;
        }
    }

    void autoCheck() {
        try {
            if (refreshing) {
                return;
            }
            int av = assetVC("fz.apk");
            File d = new File(getFilesDir(), "fz.apk");
            int cv = d.exists() ? apkVC(d) : -1;
            if (av > cv && av > 0) {
                say("发现新模块 v" + av + "（当前 " + (cv < 0 ? "未装" : "v" + cv) + "），自动刷新中，不用退容器");
                refreshAll();
                return;
            }
            int xa = assetVC("fx.apk");
            File xd = new File(getFilesDir(), "fx.apk");
            int xc = xd.exists() ? apkVC(xd) : -1;
            if (xa > xc && xa > 0) {
                say("发现新特效 v" + xa + "，自动刷新中");
                refreshAll();
            }
        } catch (Throwable t) {
        }
    }

    void refreshAll() {
        if (refreshing) {
            toast("正在刷新，稍等");
            return;
        }
        refreshing = true;
        if (refreshBtn != null) {
            refreshBtn.setText("刷新中…");
        }
        say("正在刷新：停应用、覆盖最新包、重装模块…");
        Perf.bg(new Runnable() {
            public void run() {
                StringBuilder sb = new StringBuilder();
                try {
                    int uc = Bb.userCount();
                    boolean k = Bb.killAll();
                    sb.append("1) 停止容器内应用：").append(k ? "已下发" : "接口不在，已跳过").append("\n");
                    try {
                        Thread.sleep(700);
                    } catch (Throwable t) {
                    }
                    String[] as = new String[]{"fz.apk", "fx.apk", "tr.apk", "kernel32.apk"};
                    for (int i = 0; i < as.length; i++) {
                        File d = new File(getFilesDir(), as[i]);
                        int bv = d.exists() ? apkVC(d) : -1;
                        forceAsset(as[i], d);
                        int av = apkVC(d);
                        sb.append("2.").append(i + 1).append(") ").append(as[i]).append(" 版本 ").append(bv).append(" → ").append(av).append("\n");
                    }
                    File fz = new File(getFilesDir(), "fz.apk");
                    File fx = new File(getFilesDir(), "fx.apk");
                    File ft = new File(getFilesDir(), "tr.apk");
                    String r1 = Bb.module(fz, "com.tyxy.ga");
                    String r2 = Bb.module(fx, "com.tyxy.fx");
                    String r3 = Bb.module(ft, "com.tyxy.tmod");
                    sb.append("3) 重装模块：辅助 ").append(r1).append(" / 特效 ").append(r2).append(" / 翻译 ").append(r3).append("\n");
                    int iv1 = apkVC(fz);
                    int iv2 = apkVC(fx);
                    int iv3 = apkVC(ft);
                    int mv1 = Bb.moduleVC("com.tyxy.ga");
                    int mv2 = Bb.moduleVC("com.tyxy.fx");
                    int mv3 = Bb.moduleVC("com.tyxy.tmod");
                    sb.append("   容器内模块 ").append(mv1).append(" / ").append(mv2).append(" / ").append(mv3)
                            .append("，新包 ").append(iv1).append(" / ").append(iv2).append(" / ").append(iv3).append("\n");
                    boolean lag = (mv1 > 0 && iv1 > 0 && mv1 < iv1) || (mv2 > 0 && iv2 > 0 && mv2 < iv2)
                            || (mv3 > 0 && iv3 > 0 && mv3 < iv3);
                    sb.append("   立刻核对：").append(lag ? "版本还没跟上，自动补装" : "版本已一致").append("\n");
                    String[] builtinPkgs = new String[]{"com.tyxy.ga", "com.tyxy.fx", "com.tyxy.tmod"};
                    File[] builtinApks = new File[]{fz, fx, ft};
                    int orphan = 0;
                    for (int u = 0; u < uc; u++) {
                        for (int idx = 0; idx < builtinPkgs.length; idx++) {
                            if (u == 0) {
                                if (Bb.installed(builtinPkgs[idx], u)) {
                                    Bb.install(builtinApks[idx], u);
                                }
                            } else if (Bb.installed(builtinPkgs[idx], u)) {
                                Bb.uninstall(builtinPkgs[idx], u);
                                orphan++;
                            }
                        }
                    }
                    sb.append("4) 主空间覆盖模块本体；清理分身残留模块 ").append(orphan).append(" 份\n");
                    sp.edit().remove("fzVC").remove("fzDone").remove("fxVC").remove("fxDone")
                            .remove("trVC").remove("trDone").commit();
                    if (!sp.getBoolean("fz", true)) {
                        setMod("com.tyxy.ga", false);
                    }
                    if (!sp.getBoolean("fx", true)) {
                        setMod("com.tyxy.fx", false);
                    }
                    if (!sp.getBoolean("tr", true)) {
                        setMod("com.tyxy.tmod", false);
                    }
                    sb.append("5) 版本戳已清空，下次启动按新包重走\n");
                    int try31 = 0;
                    while (lag && try31 < 3) {
                        try31++;
                        try {
                            Thread.sleep(900);
                        } catch (Throwable t3s) {
                        }
                        Bb.module(fz, "com.tyxy.ga");
                        Bb.module(fx, "com.tyxy.fx");
                        Bb.module(ft, "com.tyxy.tmod");
                        mv1 = Bb.moduleVC("com.tyxy.ga");
                        mv2 = Bb.moduleVC("com.tyxy.fx");
                        mv3 = Bb.moduleVC("com.tyxy.tmod");
                        lag = (mv1 > 0 && iv1 > 0 && mv1 < iv1) || (mv2 > 0 && iv2 > 0 && mv2 < iv2)
                                || (mv3 > 0 && iv3 > 0 && mv3 < iv3);
                        sb.append("   自动补装第 ").append(try31).append(" 次：模块 ").append(mv1).append(" / ").append(mv2).append(lag ? "（还没跟上）" : "（已一致）").append("\n");
                    }
                    if (lag) {
                        sb.append("\n模块版本仍滞后：容器管理器缓存了旧的包信息，重启一次容器即可（不用重装 App）。\n");
                    }
                    sb.append("\n现在直接打开应用就是最新版本，不用退出容器。");
                } catch (Throwable t) {
                    sb.append("\n出错：").append(t);
                    log("refreshAll fail " + t);
                }
                dropApps();
                final String msg = sb.toString();
                h.post(new Runnable() {
                    public void run() {
                        refreshing = false;
                        biAt = 0;
                        if (refreshBtn != null) {
                            refreshBtn.setText("立即刷新");
                        }
                        say("");
                        try {
                            updateBanner32();
                        } catch (Throwable t) {
                        }
                        try {
                            renderSettings();
                        } catch (Throwable t) {
                        }
                        try {
                            localCache = null;
                            startLocalScan();
                        } catch (Throwable t) {
                        }
                        try {
                            refresh();
                        } catch (Throwable t) {
                        }
                        dlg("刷新完成", msg + "\n\n6) 32 位容器："
                                + (int32Have() < 0 ? "还没装，点顶部横幅安装" : (kernel32NeedUp() ? "有新版本，点顶部横幅更新" : "已是新版"))
                                + "\n7) 已重新检测：内置模块（辅助 / 特效 / 翻译）/ 本机应用 / 各设置页", "知道了", null, null);
                    }
                });
            }
        });
    }

    void freshAsset(String asset, File dst) {
        File tmp = new File(getCacheDir(), "chk_" + asset);
        try {
            copyAsset(asset, tmp);
            int av = apkVC(tmp);
            int dv = dst.exists() ? apkVC(dst) : -1;
            if (av > 0 && av != dv) {
                copy(tmp, dst);
                log("asset refresh " + asset + " " + dv + " -> " + av);
            } else if (!dst.exists()) {
                copy(tmp, dst);
            }
        } catch (Throwable t) {
            log("asset refresh fail " + asset + " " + t);
            if (!dst.exists()) {
                copyAsset(asset, dst);
            }
        } finally {
            tmp.delete();
        }
    }

    void bootModule(final String asset, final String pkg, final String prefKey) {
        Perf.bg(new Runnable() {
            public void run() {
                File f = new File(getFilesDir(), asset);
                freshAsset(asset, f);
                int vc = apkVC(f);
                int got = sp.getInt(prefKey + "VC", -1);
                boolean need = vc != got || !sp.getBoolean(prefKey + "Done", false);
                if (!need) {
                    return;
                }
                if (!Bb.installed(pkg, 0)) {
                    String ri = Bb.install(f, 0);
                    log("module app " + pkg + " install -> " + ri);
                }
                String r = Bb.module(f, pkg);
                log("module " + pkg + " vc=" + vc + " -> " + r);
                if ("ok".equals(r)) {
                    sp.edit().putBoolean(prefKey + "Done", true).putInt(prefKey + "VC", vc).commit();
                    dropApps();
                    h.post(new Runnable() {
                        public void run() {
                            if (tab == 0) {
                                renderContainer();
                            }
                        }
                    });
                }
            }
        }, "tyxy-mod");
    }

    void splashFlow() {
        if (!sp.getBoolean("splashOn", true)) {
            if (!sp.getBoolean("notice", false)) {
                showNotice();
            }
            return;
        }
        try {
            final Dialog d = new Dialog(this, android.R.style.Theme_DeviceDefault_Light_NoActionBar);
            LinearLayout root = new LinearLayout(this);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setGravity(Gravity.CENTER);
            root.setBackground(grad(mix(ac, 0xFF06110D, 0.30f), 0xFF050D0A, 0));
            TextView logo = new TextView(this);
            logo.setText("蜥");
            logo.setTextColor(onAcc());
            logo.setTextSize(40);
            logo.setGravity(Gravity.CENTER);
            logo.setBackground(grad(ac, ac2, 30));
            root.addView(logo, new LinearLayout.LayoutParams(dp(96), dp(96)));
            TextView nm = text("蜥蜴免root修改器", TXT, 21);
            nm.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(-2, -2);
            nlp.setMargins(0, dp(18), 0, 0);
            root.addView(nm, nlp);
            TextView vb = text("双内核 · 分身隔离 · 模块内置", SUB, 11);
            vb.setGravity(Gravity.CENTER);
            root.addView(vb);
            TextView au = text("作者：田园蜥蜴", ac, 10);
            au.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(-2, -2);
            alp.setMargins(0, dp(26), 0, 0);
            root.addView(au, alp);
            TextView tip = text("正在准备容器环境…", SUB, 10);
            tip.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-2, -2);
            tlp.setMargins(0, dp(8), 0, 0);
            root.addView(tip, tlp);
            d.setContentView(root);
            Window w = d.getWindow();
            if (w != null) {
                w.setLayout(-1, -1);
                w.setBackgroundDrawableResource(android.R.color.transparent);
            }
            d.show();
            logo.setAlpha(0f);
            logo.setScaleX(0.7f);
            logo.setScaleY(0.7f);
            logo.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(420).start();
            nm.setAlpha(0f);
            nm.setTranslationY(dp(10));
            nm.animate().alpha(1f).translationY(0f).setDuration(420).setStartDelay(120).start();
            vb.setAlpha(0f);
            vb.animate().alpha(1f).setDuration(400).setStartDelay(220).start();
            h.postDelayed(new Runnable() {
                public void run() {
                    try {
                        d.dismiss();
                    } catch (Throwable t) {
                    }
                    afterSplash();
                }
            }, 1350);
        } catch (Throwable t) {
            afterSplash();
        }
    }

    void afterSplash() {
        if (!sp.getBoolean("notice", false)) {
            showNotice();
        } else {
            baobeiGate();
        }
    }

    void showNotice() {
        String msg = "1. 先把要调试的应用「导入」本软件，再在容器里启动它（直接在本机点开不算在容器里跑）。\n\n"
                + "2. 银行类、支付类、部分大型主流游戏、微信、QQ 等，大概率不可用（加固、风控、检测）。\n\n"
                + "3. 因使用本软件导致的封号、禁赛、数据异常等后果，自行负责。\n\n"
                + "4. 本软件不改任何应用的签名和包名；内置模块保持原样，不做改动。\n\n"
                + "5. 32 位应用需要 32 位内核；分卷安装包（split）进不了容器。";
        new AlertDialog.Builder(this).setTitle("使用须知")
                .setMessage(msg)
                .setCancelable(false)
                .setPositiveButton("我已知晓", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        sp.edit().putBoolean("notice", true).commit();
                        baobeiGate();
                    }
                }).show();
    }

    void baobeiGate() {
        if (sp.getBoolean("baobei", true)) {
            baobeiPage();
        }
    }

    class HeroArt extends View {
        HeroArt() {
            super(Box.this);
        }

        protected void onDraw(Canvas c) {
            int w = getWidth();
            int hh = getHeight();
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setShader(new android.graphics.LinearGradient(0, 0, 0, hh,
                    new int[]{0xFF1C1508, 0xFF4A3616, 0xFF120C05}, null, android.graphics.Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, hh, p);
            p.setShader(null);
            android.graphics.RadialGradient rg = new android.graphics.RadialGradient(w * 0.5f, hh * 0.66f, w * 0.62f,
                    new int[]{0x66FFE2A8, 0x22FFD98A, 0x00000000}, new float[]{0f, 0.45f, 1f}, android.graphics.Shader.TileMode.CLAMP);
            p.setShader(rg);
            c.drawCircle(w * 0.5f, hh * 0.66f, w * 0.62f, p);
            p.setShader(null);
            p.setColor(0x1AFFE9BE);
            for (int i = 0; i < 14; i++) {
                double a = Math.toRadians(-90 + (i - 6.5) * 9.5);
                float x2 = (float) (w * 0.5f + Math.cos(a) * w * 1.1f);
                float y2 = (float) (hh * 0.34f + Math.sin(a) * hh * 1.5f);
                android.graphics.Path pa = new android.graphics.Path();
                pa.moveTo(w * 0.5f, hh * 0.34f);
                pa.lineTo(x2 - 16, y2);
                pa.lineTo(x2 + 16, y2);
                pa.close();
                c.drawPath(pa, p);
            }
            p.setColor(0xFF0F0A03);
            android.graphics.Path roof = new android.graphics.Path();
            roof.moveTo(w * 0.06f, hh * 0.56f);
            roof.lineTo(w * 0.5f, hh * 0.14f);
            roof.lineTo(w * 0.94f, hh * 0.56f);
            roof.close();
            c.drawPath(roof, p);
            c.drawRect(w * 0.14f, hh * 0.55f, w * 0.86f, hh * 0.88f, p);
            android.graphics.Path door = new android.graphics.Path();
            door.moveTo(w * 0.36f, hh * 0.88f);
            door.lineTo(w * 0.36f, hh * 0.42f);
            door.lineTo(w * 0.64f, hh * 0.42f);
            door.lineTo(w * 0.64f, hh * 0.88f);
            door.close();
            p.setShader(new android.graphics.LinearGradient(0, hh * 0.42f, 0, hh * 0.88f,
                    new int[]{0xFFFFE9B0, 0xCCF0C56F, 0x33F0C56F}, null, android.graphics.Shader.TileMode.CLAMP));
            c.drawPath(door, p);
            p.setShader(null);
            p.setColor(0xFF0B0702);
            drawFigure(c, p, w * 0.24f, hh * 0.88f, w * 0.075f, hh * 0.30f);
            drawFigure(c, p, w * 0.76f, hh * 0.88f, w * 0.075f, hh * 0.30f);
            drawFigure(c, p, w * 0.5f, hh * 0.88f, w * 0.055f, hh * 0.22f);
            p.setColor(0x33FFE9BE);
            c.drawRect(0, hh * 0.885f, w, hh, p);
        }

        void drawFigure(Canvas c, Paint p, float cx, float base, float hw, float hgt) {
            float headR = hw * 0.62f;
            c.drawCircle(cx, base - hgt, headR, p);
            android.graphics.RectF rf = new android.graphics.RectF(cx - hw, base - hgt + headR * 0.8f, cx + hw, base);
            c.drawRoundRect(rf, hw * 0.55f, hw * 0.55f, p);
        }
    }

    void baobeiPage() {
        openPage("宝贝回家 · 公益寻人", false);
        final LinearLayout b = pageBody;
        FrameLayout wrap = new FrameLayout(this);
        HeroArt art = new HeroArt();
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(-1, dp(268));
        wrap.addView(art, new LinearLayout.LayoutParams(-1, dp(268)));
        TextView badge = text("宝贝回家志愿者协会 · 公益宣传", 0xFFF1DFB4, 10);
        badge.setPadding(dp(10), dp(4), dp(10), dp(4));
        badge.setBackground(roundStroke(0x33FFE9BE, 12, 0x55FFE9BE, 1));
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(-2, -2);
        blp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        blp.bottomMargin = dp(12);
        wrap.addView(badge, blp);
        TextView skip = text("跳过", 0xFFE8D6AC, 11);
        skip.setPadding(dp(10), dp(5), dp(10), dp(5));
        skip.setBackground(roundStroke(0x33FFFFFF, 12, 0x44FFFFFF, 1));
        FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(-2, -2);
        slp.gravity = Gravity.TOP | Gravity.RIGHT;
        slp.topMargin = dp(10);
        slp.rightMargin = dp(10);
        wrap.addView(skip, slp);
        skip.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                closePage();
            }
        });
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(-1, dp(268));
        wlp.setMargins(0, 0, 0, dp(12));
        b.addView(wrap, wlp);

        TextView head = text("关爱儿童，我们共同的责任", 0xFFF7E7C4, 19);
        head.setGravity(Gravity.CENTER);
        b.addView(head);
        TextView sub = text("寻亲帮助全部免费，宝贝回家不会以任何理由收取费用。\n下面几条是从宝贝回家寻子网公开信息里摘的，内容未做改动。", 0xFFC9B692, 11);
        sub.setGravity(Gravity.CENTER);
        sub.setLineSpacing(dp(2), 1.2f);
        b.addView(sub);

        b.addView(numsRow());

        b.addView(baobeiCase("熊建飞　家寻宝贝 · 编号 204296",
                "男，1999年5月25日生。2007年6月20日在云南省开远市十里村选矿厂附近，和妹妹熊丽琴一起失踪。\n"
                        + "特征：圆脸、双眼皮、粗眉毛、体型偏胖、左手肘有油烫伤疤痕、2个发旋、双手断掌纹。\n"
                        + "父母 DNA 已入库（2018年5月查询）。"));
        b.addView(baobeiCase("蒋帅　家寻宝贝 · 编号 61061",
                "男，2006年8月25日生。2013年2月10日在广东省深圳市龙岗坪山三洋湖龙背迪凯特工厂附近走失。\n"
                        + "特征：短发，屁股沟处有蓝色椭圆形胎记（约2-3厘米）。\n"
                        + "双亲 DNA 已于 2013年2月12日入库，深圳市龙岗坪山派出所已立案。"));
        b.addView(baobeiCase("黄女士　宝贝寻家 · 编号 738659",
                "女，约1992年出生，约2006年由福建福清家庭领养。\n"
                        + "特征：一个头旋、双眼皮、右手有烫伤疤痕、O型血。记得家在福建泉州安溪、家里姓黄、有一个姐姐一个弟弟、家里曾有很大的茶厂。"));

        b.addView(text("如果你有线索，或者身边有走失的孩子：", 0xFFFFC46B, 12));
        b.addView(text("· 孩子刚失踪，立刻拨 110 报警，并到公安机关免费采血入库（打拐 DNA 库）\n"
                + "· 宝贝回家寻子网：www.baobeihuijia.com（寻亲登记、寻人启事全免费）\n"
                + "· 办公电话：0435-3338090（工作日）、400-6666-892\n"
                + "· 志愿者接待 QQ 群：1840533　邮箱：baobeihuijia@yeah.net\n"
                + "· 公安部儿童失踪信息紧急发布平台（团圆系统）也会同步发布紧急寻人", SUB, 11));

        Button site = chip("打开宝贝回家官网", true);
        site.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.baobeihuijia.com")));
                } catch (Throwable t) {
                    toast("浏览器打不开，手动访问 www.baobeihuijia.com");
                }
            }
        });
        b.addView(site);
        Button call = chip("拨打 110", false);
        call.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:110")));
                } catch (Throwable t) {
                    toast("拨号打不开");
                }
            }
        });
        b.addView(call);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(46));
        lp.setMargins(0, dp(14), 0, 0);
        Button go = chip("继续使用", true);
        go.setLayoutParams(lp);
        go.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                closePage();
            }
        });
        b.addView(go);
    }

    View numsRow() {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER);
        row.setPadding(0, dp(12), 0, dp(4));
        LinearLayout a = new LinearLayout(this);
        a.setOrientation(LinearLayout.VERTICAL);
        a.setGravity(Gravity.CENTER);
        a.addView(text("3934 个", 0xFFF3DDAB, 17));
        a.addView(text("家庭已团圆", 0xFFB7A382, 10));
        LinearLayout c2 = new LinearLayout(this);
        c2.setOrientation(LinearLayout.VERTICAL);
        c2.setGravity(Gravity.CENTER);
        c2.addView(text("91648 名", 0xFFF3DDAB, 17));
        c2.addView(text("志愿者在行动", 0xFFB7A382, 10));
        row.addView(a, new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(c2, new LinearLayout.LayoutParams(0, -2, 1f));
        return row;
    }

    View baobeiCase(String title, String body) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(13), dp(12), dp(13), dp(12));
        box.setBackground(roundStroke(0xFF1E1709, 15, 0x33FFE0A6, 1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(12), 0, 0);
        box.setLayoutParams(lp);
        TextView t = text(title, 0xFFEFCF92, 13);
        box.addView(t);
        TextView bd = text(body, 0xFFCBBB9A, 11);
        bd.setLineSpacing(dp(2), 1.2f);
        box.addView(bd);
        return box;
    }

    String modVer(String asset) {
        try {
            File f = new File(getFilesDir(), asset);
            if (!f.isFile() || f.length() == 0) {
                copyAsset(asset, f);
            }
            PackageInfo pi = getPackageManager().getPackageArchiveInfo(f.getAbsolutePath(), 0);
            if (pi != null && pi.versionName != null) {
                return pi.versionName;
            }
        } catch (Throwable t) {
        }
        return "?";
    }

    String verName() {
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            return pi.versionName + " (" + pi.versionCode + ")";
        } catch (Throwable t) {
            return "?";
        }
    }

    void aboutPage() {
        openPage("关于");
        LinearLayout b = pageBody;
        TextView logo = text("蜥", BG, 30);
        logo.setGravity(Gravity.CENTER);
        logo.setBackground(grad(ac, ac2, 24));
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(dp(72), dp(72));
        llp.setMargins(0, dp(6), 0, dp(10));
        b.addView(logo, llp);
        b.addView(text("蜥蜴免root修改器", TXT, 19));
        b.addView(text("版本 " + verName(), acl, 12));
        b.addView(text("作者：田园蜥蜴", SUB, 12));
        b.addView(text("内置模块：田园蜥蜴辅助 v" + modVer("fz.apk") + " / 田园蜥蜴触控特效 v" + modVer("fx.apk"), SUB, 11));

        b.addView(text("这是什么", TXT, 13));
        b.addView(text("一个基于 BlackBox 的免 root 容器。把应用导进来就能在容器里独立跑一份，数据和自己隔离，多开互不影响；不需要 root，也不需要给本机装 Xposed。", SUB, 11));
        b.addView(text("能做什么", TXT, 13));
        b.addView(text("· 应用分身：同一应用装进多个空间，各自独立数据\n"
                + "· 内置模块：不用自己装框架，模块已经内置在容器里\n"
                + "· 模块可多开：自己的 XP 模块可以单独设作用域、可以多开\n"
                + "· 触屏特效：内置触屏反馈模块，样式、颜色、震动、作用域都能调\n"
                + "· 数据备份：单个应用的数据可以打包、恢复\n"
                + "· 外部悬浮球：不进修改器也能直接开容器里的应用", SUB, 11));
        b.addView(text("不能做什么", TXT, 13));
        b.addView(text("· 不改任何应用的签名和包名\n"
                + "· 银行、支付、大型网游、微信、QQ 等大概率不可用\n"
                + "· 需要真 root 才能做的事（改系统文件、宿主级 hook）做不到\n"
                + "· 分卷安装包（split）进不了容器\n"
                + "· 32 位应用要有 32 位内核，装不上就是系统不让装", SUB, 11));
        b.addView(text("免责", TXT, 13));
        b.addView(text("本软件仅供学习与技术研究使用。因使用本软件导致的封号、禁赛、数据损坏等后果由使用者自行承担。内置模块版权归原作者所有，本软件不对模块做任何改动。", SUB, 11));
        b.addView(text("致谢", TXT, 13));
        b.addView(text("BlackBox 容器内核、Xposed 框架、宝贝回家公益寻人。", SUB, 11));
        Button c = chip("知道了", true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(44));
        lp.setMargins(0, dp(16), 0, 0);
        c.setLayoutParams(lp);
        c.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                closePage();
            }
        });
        b.addView(c);
    }

}

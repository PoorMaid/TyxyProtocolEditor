package com.tyxy.box32;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.RandomAccessFile;
import java.io.InputStream;
import java.util.ArrayList;

public class K32 extends Activity {

    int BG = 0xFF0B1512;
    int CARD = 0xFF16241F;
    int TXT = 0xFFE9F7F2;
    int SUB = 0xFF7FA396;
    int AC = 0xFF35D6A4;
    int AC2 = 0xFF1BA37C;

    static int mixc(int a, int b, float k) {
        int r = (int) (android.graphics.Color.red(a) * k + android.graphics.Color.red(b) * (1 - k));
        int g = (int) (android.graphics.Color.green(a) * k + android.graphics.Color.green(b) * (1 - k));
        int bl = (int) (android.graphics.Color.blue(a) * k + android.graphics.Color.blue(b) * (1 - k));
        return android.graphics.Color.rgb(r, g, bl);
    }

    void theme() {
        android.content.SharedPreferences p = getSharedPreferences("box", 0);
        AC = p.getInt("ac", 0xFF35D6A4);
        AC2 = p.getInt("ac2", 0xFF1BA37C);
        try {
            String sa = Share.get("ac", "");
            String sb = Share.get("ac2", "");
            if (sa.length() > 0) {
                AC = Integer.parseInt(sa);
                if (sb.length() > 0) {
                    AC2 = Integer.parseInt(sb);
                }
            }
        } catch (Throwable t) {
        }
        BG = mixc(AC, 0xFF05090C, 0.05f);
        CARD = mixc(AC, 0xFF101920, 0.11f);
        SUB = mixc(AC, 0xFFFFFFFF, 0.56f);
        TXT = mixc(AC, 0xFFFFFFFF, 0.14f);
    }

    void applyTheme(int a1, int b1) {
        AC = a1;
        AC2 = b1;
        BG = mixc(AC, 0xFF05090C, 0.05f);
        CARD = mixc(AC, 0xFF101920, 0.11f);
        SUB = mixc(AC, 0xFFFFFFFF, 0.56f);
        TXT = mixc(AC, 0xFFFFFFFF, 0.14f);
        getSharedPreferences("box", 0).edit().putInt("ac", AC).putInt("ac2", AC2).commit();
        try {
            build();
            render();
            Set32.autoScan();
        } catch (Throwable t) {
        }
    }

    void applyShare() {
        try {
            Share.load();
        } catch (Throwable t) {
        }
        try {
            String p = Share.get("lk_p", "");
            String w = Share.get("lk_w", "");
            if (p.length() > 0 || w.length() > 0) {
                L32.putHash(this, p, w);
            }
        } catch (Throwable t) {
        }
        try {
            String sa = Share.get("ac", "");
            if (sa.length() > 0) {
                int a1 = Integer.parseInt(sa);
                int b1 = AC2;
                try {
                    b1 = Integer.parseInt(Share.get("ac2", String.valueOf(AC2)));
                } catch (Throwable t) {
                }
                if (a1 != AC || b1 != AC2) {
                    applyTheme(a1, b1);
                }
            }
        } catch (Throwable t) {
        }
        try {
            writeFxFromShare();
        } catch (Throwable t) {
        }
    }

    void writeFxFromShare() {
        try {
            int lv = Share.getInt("fxLevel", 2);
            int hue = Share.getInt("fxHue", 152);
            int ms = Share.getInt("fxMs", 420);
            int pow = Share.getInt("fxPow", 3);
            boolean trail = Share.getBool("fxTrail", true);
            boolean fxOn = Share.getBool("fxOn", true);
            String cfg = "touch=" + (fxOn ? 1 : 0) + "\nfx=" + lv + "\nhue=" + hue + "\nvib=" + (Share.getBool("fxVib", false) ? 1 : 0)
                    + "\npress=" + (Share.getBool("fxPress", true) ? 1 : 0)
                    + "\nms=" + ms + "\npow=" + pow + "\ntrail=" + (trail ? 1 : 0)
                    + "\nscope=all\n";
            Vfs.pack(this, cfg, 0);
            File f = new File(getFilesDir(), "tyxy_fx.pack");
            Io.writeAtomic(f, Io.u8(cfg));
        } catch (Throwable t) {
        }
    }

    String verName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Throwable t) {
            return "?";
        }
    }

    Handler h = new Handler(Looper.getMainLooper());
    LinearLayout body;
    TextView headSub;
    final ArrayList<String[]> apps = new ArrayList<String[]>();
    final ArrayList<Drawable> icons = new ArrayList<Drawable>();
    final java.util.HashMap<String, Drawable> icoCache = new java.util.HashMap<String, Drawable>();
    final java.util.HashMap<String, ImageView> iconViews = new java.util.HashMap<String, ImageView>();
    int iconGen;
    int renderCap = 16;
    String capKey = "";
    boolean onlyInj;
    String grpFilter = Share.get("grp32", "");
    boolean bmode;
    TextView bcnt;
    final java.util.HashSet<String> bpick = new java.util.HashSet<String>();
    final java.util.HashMap<String, String> scOwn = new java.util.HashMap<String, String>();
    final java.util.HashSet<String> scList = new java.util.HashSet<String>();
    String scMode = "";
    volatile boolean scanning = false;

    String readAll(File f) {
        try {
            if (f == null || !f.isFile() || f.length() <= 0 || f.length() > 262144) {
                return "";
            }
            return Io.readTextAll(f, 262144);
        } catch (Throwable t) {
            return "";
        }
    }

    void loadScopeCache() {
        scOwn.clear();
        scList.clear();
        scMode = "";
        try {
            File lb = Share.dir();
            File xf = new File(lb, "xp_scope.txt");
            if (!xf.isFile()) {
                scMode = "all";
            } else {
                String v = null;
                String[] ls = readAll(xf).split("\n");
                for (int i = 0; i < ls.length; i++) {
                    String t = ls[i].trim();
                    int p = t.indexOf('=');
                    if (p > 0 && t.substring(0, p).trim().equals("com.tyxy.ga")) {
                        v = t.substring(p + 1).trim();
                    }
                }
                if (v == null || v.length() == 0 || "*".equals(v)) {
                    scMode = "all";
                } else if ("none".equals(v)) {
                    scMode = "none";
                } else {
                    scMode = "list";
                    String[] it = v.split(",");
                    for (int i = 0; i < it.length; i++) {
                        String t = it[i].trim();
                        int q = t.indexOf('@');
                        if (q > 0) {
                            t = t.substring(0, q);
                        }
                        if (t.length() > 0) {
                            scList.add(t);
                        }
                    }
                }
            }
            File sd = new File(lb, "scope");
            File[] fs = sd.listFiles();
            if (fs != null) {
                for (int i = 0; i < fs.length; i++) {
                    String nm = fs[i].getName();
                    if (!nm.endsWith(".txt")) {
                        continue;
                    }
                    String pk = nm.substring(0, nm.length() - 4);
                    boolean on = false;
                    String[] ls = readAll(fs[i]).split("\n");
                    for (int j = 0; j < ls.length; j++) {
                        if (ls[j].trim().equals("com.tyxy.ga")) {
                            on = true;
                            break;
                        }
                    }
                    scOwn.put(pk, on ? "1" : "0");
                }
            }
        } catch (Throwable t) {
        }
    }

    boolean injGa(String pkg) {
        try {
            String o = scOwn.get(pkg);
            if (o != null) {
                return "1".equals(o);
            }
            if (scMode.length() == 0 || "all".equals(scMode)) {
                return true;
            }
            if ("none".equals(scMode)) {
                return false;
            }
            return scList.contains(pkg);
        } catch (Throwable t) {
            return false;
        }
    }

    void fillIcons(final ArrayList<String[]> list, final int gen) {
        Perf.io(new Runnable() {
            public void run() {
                for (int i = 0; i < list.size(); i++) {
                    if (gen != iconGen) {
                        return;
                    }
                    final String pk = list.get(i)[0];
                    if (icoCache.get(pk) != null) {
                        continue;
                    }
                    Drawable d = null;
                    try {
                        d = Bb.iconOf(K32.this, pk);
                    } catch (Throwable t) {
                        d = null;
                    }
                    if (d == null) {
                        continue;
                    }
                    icoCache.put(pk, d);
                    final Drawable fd = d;
                    h.post(new Runnable() {
                        public void run() {
                            if (gen != iconGen) {
                                return;
                            }
                            ImageView v = iconViews.get(pk);
                            if (v != null) {
                                v.setImageDrawable(fd);
                                v.setBackground(null);
                            }
                        }
                    });
                }
            }
        });
    }

    Drawable iconCached(String pkg) {
        Drawable d = icoCache.get(pkg);
        if (d != null) {
            return d;
        }
        try {
            d = Bb.iconOf(this, pkg);
        } catch (Throwable t) {
            d = null;
        }
        if (d != null) {
            icoCache.put(pkg, d);
        }
        return d;
    }
    int busy = 0;

    protected void onCreate(Bundle b) {
        super.onCreate(b);
        try {
            Share.load();
        } catch (Throwable t) {
        }
        Perf.reg(new Runnable() {
            public void run() {
                icoCache.clear();
                iconViews.clear();
                AVC.clear();
            }
        });
        try {
            theme();
        } catch (Throwable t) {
        }
        build();
        try {
            Share.watch(new Runnable() {
                public void run() {
                    h.post(new Runnable() {
                        public void run() {
                            try {
                                applyShare();
                            } catch (Throwable t) {
                            }
                        }
                    });
                }
            });
        } catch (Throwable t) {
        }
        bootMods();
        writeFx(getIntent());
        writeFxFromShare();
        final Intent it = getIntent();
        final boolean priv = it != null && it.getBooleanExtra("priv", false);
        L32.syncFromPeer(this);
        if (priv || !L32.hasPwd(this)) {
            unlocked = true;
            handle(it);
            refresh();
        } else {
            L32.lock(this, new Runnable() {
                public void run() {
                    unlocked = true;
                    handle(it);
                    refresh();
                }
            });
        }
    }

    boolean unlocked = false;

    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        if (unlocked || (i != null && i.getBooleanExtra("priv", false))) {
            unlocked = true;
            handle(i);
        }
    }

    int dp(float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    int wash(int base, int tint, float k) {
        int r = (int) (Color.red(base) + (Color.red(tint) - Color.red(base)) * k);
        int g = (int) (Color.green(base) + (Color.green(tint) - Color.green(base)) * k);
        int b2 = (int) (Color.blue(base) + (Color.blue(tint) - Color.blue(base)) * k);
        return Color.rgb(r, g, b2);
    }

    GradientDrawable grad(int a, int b2, int r) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{a, b2});
        d.setCornerRadius(dp(r));
        return d;
    }

    GradientDrawable round(int c, int r) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(c);
        d.setCornerRadius(dp(r));
        return d;
    }

    TextView text(String s, int c, float sz) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(c);
        t.setTextSize(sz);
        return t;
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

    Button chip(String s, boolean main) {
        Button b = new Button(this);
        b.setText(s);
        b.setTextSize(12);
        b.setTextColor(main ? onColor(AC) : TXT);
        b.setAllCaps(false);
        b.setPadding(dp(14), 0, dp(14), 0);
        b.setBackground(main ? grad(AC, AC2, 18) : round(0x14FFFFFF, 18));
        return b;
    }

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

    void groupStrip() {
        ArrayList<String> gs = Grp.list();
        if (grpFilter.length() > 0 && !"-".equals(grpFilter) && !gs.contains(grpFilter)) {
            grpFilter = "";
            Share.put("grp32", "");
        }
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(-1, -2);
        wlp.setMargins(0, dp(4), 0, dp(2));
        wrap.setLayoutParams(wlp);
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        hs.addView(row);
        ArrayList<String> names = new ArrayList<String>();
        ArrayList<String> vals = new ArrayList<String>();
        java.util.LinkedHashSet<String> alls = new java.util.LinkedHashSet<String>();
        for (int j = 0; j < apps.size(); j++) {
            alls.add(apps.get(j)[0]);
        }
        ArrayList<String> allp = new ArrayList<String>(alls);
        java.util.HashMap<String, Integer> cnt = Grp.stat(allp);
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
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-2, dp(32));
            blp.setMargins(0, 0, dp(6), 0);
            b.setLayoutParams(blp);
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    grpFilter = vv;
                    Share.put("grp32", vv);
                    render();
                }
            });
            b.setOnLongClickListener(new View.OnLongClickListener() {
                public boolean onLongClick(View v) {
                    groupManage32();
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
        final String[] arr = items.toArray(new String[0]);
        new android.app.AlertDialog.Builder(this).setTitle("「" + label + "」放进哪个分组")
                .setSingleChoiceItems(arr, ci, new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        d.dismiss();
                        if (w == 0) {
                            Grp.set(pkg, "");
                            toast("已设为不分组");
                            render();
                        } else if (w == arr.length - 1) {
                            final android.widget.EditText ed = new android.widget.EditText(K32.this);
                            ed.setHint("比如：游戏、工作、测试");
                            new android.app.AlertDialog.Builder(K32.this).setTitle("新建分组").setView(ed)
                                    .setPositiveButton("建好并放进去", new android.content.DialogInterface.OnClickListener() {
                                        public void onClick(android.content.DialogInterface d2, int w2) {
                                            String g = ed.getText().toString().trim();
                                            if (g.length() == 0) {
                                                return;
                                            }
                                            Grp.addGroup(g);
                                            Grp.set(pkg, g);
                                            toast("已放进「" + g + "」");
                                            render();
                                        }
                                    }).setNegativeButton("取消", null).show();
                        } else {
                            String g = arr[w];
                            Grp.set(pkg, g);
                            toast("已放进「" + g + "」");
                            render();
                        }
                    }
                }).show();
    }

    ArrayList<String> hist32() {
        ArrayList<String> out = new ArrayList<String>();
        try {
            String v = Share.get("shist32", "");
            if (v == null || v.length() == 0) {
                return out;
            }
            String[] a = v.split(",");
            for (int i = 0; i < a.length && out.size() < 6; i++) {
                String k = a[i].trim();
                if (k.length() > 0 && !out.contains(k)) {
                    out.add(k);
                }
            }
        } catch (Throwable t) {
        }
        return out;
    }

    void pushHist32(String k) {
        if (k == null) {
            return;
        }
        String key = k.trim();
        if (key.length() == 0) {
            return;
        }
        ArrayList<String> cur = hist32();
        cur.remove(key);
        cur.add(0, key);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cur.size() && i < 8; i++) {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(cur.get(i));
        }
        Share.put("shist32", sb.toString());
    }

    void histStrip32() {
        final ArrayList<String> hs = hist32();
        if (hs.size() == 0) {
            return;
        }
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(-1, -2);
        wlp.setMargins(0, dp(4), 0, 0);
        wrap.setLayoutParams(wlp);
        LinearLayout hd = new LinearLayout(this);
        hd.setGravity(Gravity.CENTER_VERTICAL);
        hd.addView(text("最近搜过", SUB, 10), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView clr = text("清空", SUB, 10);
        clr.setPadding(dp(6), 0, dp(2), 0);
        clr.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Share.put("shist32", "");
                render();
            }
        });
        hd.addView(clr);
        wrap.addView(hd);
        HorizontalScrollView hs2 = new HorizontalScrollView(this);
        hs2.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        hs2.addView(row);
        for (int i = 0; i < hs.size(); i++) {
            final String k = hs.get(i);
            Button b = chip(k, false);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-2, dp(30));
            blp.setMargins(0, 0, dp(6), 0);
            b.setLayoutParams(blp);
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    q32 = k;
                    if (se32 != null) {
                        se32.setText(k);
                    }
                    renderCap = 16;
                    render();
                }
            });
            row.addView(b);
        }
        wrap.addView(hs2);
        body.addView(wrap);
    }

    void build() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(BG);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.VERTICAL);
        head.setPadding(dp(18), dp(22), dp(18), dp(16));
        head.setBackground(grad(wash(AC, BG, 0.82f), BG, 0));
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        ImageView ic = new ImageView(this);
        ic.setImageResource(getApplicationInfo().icon);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(34), dp(34));
        ilp.setMargins(0, 0, dp(10), 0);
        row.addView(ic, ilp);
        LinearLayout tt = new LinearLayout(this);
        tt.setOrientation(LinearLayout.VERTICAL);
        tt.addView(text("蜥蜴 32 位容器", TXT, 19));
        headSub = text("专跑 32 位应用", SUB, 11);
        tt.addView(headSub);
        row.addView(tt, new LinearLayout.LayoutParams(0, -2, 1f));
        Button back64 = chip("回 64 位", false);
        back64.setTextSize(11);
        back64.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                backToBox();
            }
        });
        LinearLayout.LayoutParams bklp = new LinearLayout.LayoutParams(dp(72), dp(32));
        row.addView(back64, bklp);
        head.addView(row);

        LinearLayout rrow = new LinearLayout(this);
        rrow.setGravity(Gravity.CENTER_VERTICAL);
        Button rfb = chip("立即刷新", true);
        rfbRef = rfb;
        rfb.setTextSize(12);
        rfb.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                refreshAll((Button) v);
            }
        });
        rrow.addView(rfb, new LinearLayout.LayoutParams(0, dp(36), 1f));
        TextView rtip = text("停应用 · 覆盖最新安装包", SUB, 10);
        rtip.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rtlp = new LinearLayout.LayoutParams(0, -2, 1.7f);
        rtlp.setMargins(dp(9), 0, 0, 0);
        rrow.addView(rtip, rtlp);
        LinearLayout.LayoutParams r0lp = new LinearLayout.LayoutParams(-1, -2);
        r0lp.setMargins(0, dp(10), 0, 0);
        head.addView(rrow, r0lp);
        col.addView(head);

        searchWrap = new LinearLayout(this);
        searchWrap.setVisibility(View.GONE);
        searchWrap.setPadding(dp(14), dp(2), dp(14), dp(6));
        se32 = new EditText(this);
        se32.setSingleLine(true);
        se32.setTextSize(12);
        se32.setTextColor(TXT);
        se32.setHintTextColor(SUB);
        se32.setHint("搜应用名或包名（# 只搜包名）");
        se32.setBackground(round(0x14FFFFFF, 12));
        se32.setPadding(dp(12), dp(7), dp(12), dp(7));
        searchTick = new Runnable() {
            public void run() {
                String nv = se32.getText() == null ? "" : se32.getText().toString().trim();
                if (nv.equals(q32)) {
                    return;
                }
                q32 = nv;
                if (nv.length() >= 2) {
                    pushHist32(nv);
                }
                render();
            }
        };
        se32.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            public void afterTextChanged(Editable s) {
                h.removeCallbacks(searchTick);
                h.postDelayed(searchTick, 180);
            }
        });
        searchWrap.setGravity(Gravity.CENTER_VERTICAL);
        searchWrap.addView(se32, new LinearLayout.LayoutParams(0, -2, 1f));
        Button clr = chip("×", false);
        clr.setTextSize(13);
        clr.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                q32 = "";
                if (se32 != null) {
                    se32.setText("");
                }
                render();
            }
        });
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(40), dp(36));
        clp.setMargins(dp(6), 0, 0, 0);
        searchWrap.addView(clr, clp);
        col.addView(searchWrap);

        ScrollView sc = new ScrollView(this);
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(14), dp(4), dp(14), dp(24));
        sc.addView(body);
        col.addView(sc, new LinearLayout.LayoutParams(-1, 0, 1f));
        root.addView(col);

        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(14), dp(10), dp(14), dp(14));
        Button add = chip("＋ 装 32 位 APK", true);
        add.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                pickApk();
            }
        });
        bar.addView(add, new LinearLayout.LayoutParams(0, dp(44), 1f));
        Button bk = chip("回 64", false);
        bk.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                backToBox();
            }
        });
        LinearLayout.LayoutParams bklp2 = new LinearLayout.LayoutParams(dp(70), dp(44));
        bklp2.setMargins(dp(8), 0, 0, 0);
        bar.addView(bk, bklp2);
        Button rf = chip("设置", false);
        rf.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                new Set32(K32.this).show();
            }
        });
        Button rl = chip("刷新", false);
        rl.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                refresh();
            }
        });
        LinearLayout.LayoutParams rrlp = new LinearLayout.LayoutParams(dp(66), dp(44));
        rrlp.setMargins(dp(8), 0, 0, 0);
        bar.addView(rl, rrlp);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(dp(78), dp(44));
        rlp.setMargins(dp(8), 0, 0, 0);
        bar.addView(rf, rlp);
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(-1, -2);
        blp.gravity = Gravity.BOTTOM;
        root.addView(bar, blp);

        setContentView(root);
    }

    void copyAsset(String name, File dst) {
        try {
            InputStream is = getAssets().open(name);
            Io.copy(is, new FileOutputStream(dst));
        } catch (Throwable t) {
        }
    }

    int apkVC(File f) {
        try {
            android.content.pm.PackageInfo pi = getPackageManager().getPackageArchiveInfo(f.getAbsolutePath(), 0);
            return pi == null ? -1 : pi.versionCode;
        } catch (Throwable t) {
            return -1;
        }
    }

    void copy0(File a, File b) throws Exception {
        if (!Io.copyFile(a, b)) {
            throw new Exception("copy fail");
        }
    }

    void forceAsset(String asset, File dst) {
        File tmp = new File(getCacheDir(), "frc_" + asset);
        try {
            copyAsset(asset, tmp);
            if (tmp.length() >= 100000) {
                if (dst.exists()) {
                    dst.delete();
                }
                copy0(tmp, dst);
            }
        } catch (Throwable t) {
            try {
                if (dst.exists()) {
                    dst.delete();
                }
                copyAsset(asset, dst);
            } catch (Throwable t2) {
            }
        } finally {
            tmp.delete();
        }
    }

    File assetApk(String asset) {
        File f = new File(getFilesDir(), asset);
        File tmp = new File(getCacheDir(), "chk_" + asset);
        try {
            copyAsset(asset, tmp);
            int av = apkVC(tmp);
            int dv = f.exists() ? apkVC(f) : -1;
            boolean bad = !f.exists() || f.length() < 100000;
            if (bad || (av > 0 && av != dv)) {
                if (f.exists()) {
                    f.delete();
                }
                copy0(tmp, f);
            }
        } catch (Throwable t) {
            try {
                if (!f.exists()) {
                    copyAsset(asset, f);
                }
            } catch (Throwable t2) {
            }
        } finally {
            tmp.delete();
        }
        return f;
    }

    Button rfbRef;

    static final java.util.concurrent.ConcurrentHashMap<String, Integer> AVC = new java.util.concurrent.ConcurrentHashMap<String, Integer>();

    int assetVC(String n) {
        Integer c = AVC.get(n);
        if (c != null && c.intValue() > 0) {
            return c.intValue();
        }
        File t = new File(getCacheDir(), "_vc_" + n);
        try {
            copyAsset(n, t);
            int v = apkVC(t);
            if (v > 0) {
                AVC.put(n, Integer.valueOf(v));
            }
            return v;
        } catch (Throwable e) {
            return -1;
        } finally {
            t.delete();
        }
    }

    void autoCheck() {
        try {
            if (rfbRef == null || !rfbRef.isEnabled()) {
                return;
            }
            int av = assetVC("fz.apk");
            File d = new File(getFilesDir(), "fz.apk");
            int cv = d.exists() ? apkVC(d) : -1;
            if (av > cv && av > 0) {
                say("发现新模块 v" + av + "（当前 " + (cv < 0 ? "未装" : "v" + cv) + "），自动刷新中");
                refreshAll(rfbRef);
            }
        } catch (Throwable t) {
        }
    }

    protected void onResume() {
        super.onResume();
        try {
            Guard32.sync(this);
        } catch (Throwable t) {
        }
        try {
            new android.os.Handler().postDelayed(new Runnable() {
                public void run() {
                    autoCheck();
                }
            }, 900);
        } catch (Throwable t) {
        }
    }

    protected void onDestroy() {
        try {
            h.removeCallbacksAndMessages(null);
        } catch (Throwable t) {
        }
        super.onDestroy();
    }

    void refreshAll(final Button btn) {
        if (btn != null) {
            btn.setText("刷新中…");
            btn.setEnabled(false);
        }
        Perf.bg(new Runnable() {
            public void run() {
                StringBuilder sb = new StringBuilder();
                try {
                    boolean k = Bb.killAll();
                    sb.append("停止容器应用：").append(k ? "已下发" : "接口不在，已跳过").append("\n");
                    try {
                        Thread.sleep(600);
                    } catch (Throwable t) {
                    }
                    boolean[] on = modOn();
                    String[][] mods = new String[][]{{"fz.apk", "com.tyxy.ga"}, {"fx.apk", "com.tyxy.fx"}, {"tr.apk", "com.tyxy.tmod"}};
                    for (int i = 0; i < mods.length; i++) {
                        File f = new File(getFilesDir(), mods[i][0]);
                        int bv = f.exists() ? apkVC(f) : -1;
                        forceAsset(mods[i][0], f);
                        int av = apkVC(f);
                        Bb.install(f, 0);
                        String r = "off";
                        if (on[i]) {
                            r = Bb.module(f, mods[i][1]);
                        } else {
                            Bb.moduleSet(mods[i][1], false);
                        }
                        sb.append(mods[i][1]).append("：").append(bv).append(" → ").append(av).append(" ").append(r).append("\n");
                        if (on[i]) {
                            int mv = Bb.moduleVC(mods[i][1]);
                            int tr = 0;
                            while (mv > 0 && av > 0 && mv < av && tr < 3) {
                                tr++;
                                try {
                                    Thread.sleep(900);
                                } catch (Throwable t3) {
                                }
                                Bb.module(f, mods[i][1]);
                                mv = Bb.moduleVC(mods[i][1]);
                                sb.append("   自动补装第 ").append(tr).append(" 次：").append(mv).append(mv < av ? "（还没跟上）" : "（已一致）").append("\n");
                            }
                        }
                    }
                    sb.append("\n现在打开应用就是最新版本。");
                } catch (Throwable t) {
                    sb.append("\n出错：").append(t);
                }
                final String msg = sb.toString();
                runOnUiThread(new Runnable() {
                    public void run() {
                        btn.setText("立即刷新");
                        btn.setEnabled(true);
                        try {
                            render();
                        } catch (Throwable t) {
                        }
                        new AlertDialog.Builder(K32.this).setTitle("刷新完成").setMessage(msg).setPositiveButton("知道了", null).show();
                    }
                });
            }
        });
    }

    boolean[] modOn() {
        Intent it = getIntent();
        boolean fz = it == null || it.getBooleanExtra("fzOn", true);
        boolean fx = it == null || it.getBooleanExtra("fxOn", true);
        boolean tr = it == null || it.getBooleanExtra("trOn", true);
        return new boolean[]{fz, fx, tr};
    }

    void bootMods() {
        final boolean[] on = modOn();
        Perf.bg(new Runnable() {
            public void run() {
                String[][] mods = new String[][]{{"fz.apk", "com.tyxy.ga"}, {"fx.apk", "com.tyxy.fx"}, {"tr.apk", "com.tyxy.tmod"}};
                for (int i = 0; i < mods.length; i++) {
                    try {
                        File f = assetApk(mods[i][0]);
                        boolean yes = i < on.length ? on[i] : true;
                        if (f.exists() && !Bb.installed(mods[i][1], 0)) {
                            String ins = Bb.install(f, 0);
                            if (ins == null || !ins.startsWith("ok")) {
                                instErr = instErr + mods[i][1] + " 安装失败(" + ins + ") ";
                            }
                        } else if (!f.exists()) {
                            instErr = instErr + mods[i][0] + " 缺失 ";
                        }
                        if (yes) {
                            Bb.module(f, mods[i][1]);
                        } else {
                            Bb.moduleSet(mods[i][1], false);
                        }
                    } catch (Throwable t) {
                    }
                }
                h.postDelayed(new Runnable() {
                    public void run() {
                        try {
                            render();
                        } catch (Throwable t) {
                        }
                    }
                }, 1200);
            }
        });
    }

    void writeFx(Intent it) {
        try {
            int lv = it == null ? 2 : it.getIntExtra("fxLevel", 2);
            int hue = it == null ? 152 : it.getIntExtra("fxHue", 152);
            boolean vib = it != null && it.getBooleanExtra("fxVib", false);
            boolean press = it == null || it.getBooleanExtra("fxPress", true);
            String sc = it == null ? "all" : it.getStringExtra("fxScope");
            if (sc == null || sc.length() == 0) {
                sc = "all";
            }
            boolean fxOn = it == null || it.getBooleanExtra("fxOn", true);
            String cfg = "touch=" + (fxOn ? 1 : 0) + "\nfx=" + lv + "\nhue=" + hue + "\nvib=" + (vib ? 1 : 0)
                    + "\npress=" + (press ? 1 : 0) + "\nscope=" + sc + "\n";
            Vfs.pack(this, cfg, 0);
            File f = new File(getFilesDir(), "tyxy_fx.pack");
            Io.writeAtomic(f, Io.u8(cfg));
        } catch (Throwable t) {
        }
    }

    void more() {
        final String[] items = new String[]{"从本机已装应用装入", "内存优化（停掉全部）", "模块状态与版本", "模块日志", "一键体检", "重装内置模块", "备份管理", "一键诊断包", "重启已注入的应用", "作用域生效验证", "批量诊断", "分组管理", "打开 64 位修改器", "这个容器能做什么"};
        new AlertDialog.Builder(this).setTitle("更多").setItems(items, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (w == 0) {
                    pickLocal();
                } else if (w == 1) {
                    memOpt();
                } else if (w == 2) {
                    modState();
                } else if (w == 3) {
                    modLogs();
                } else if (w == 4) {
                    selfCheck();
                } else if (w == 5) {
                    reinMods();
                } else if (w == 6) {
                    bkManage();
                } else if (w == 7) {
                    diag();
                } else if (w == 8) {
                    restartInj();
                } else if (w == 9) {
                    verifyPage32();
                } else if (w == 10) {
                    batchDiag32();
                } else if (w == 11) {
                    groupManage32();
                } else if (w == 12) {
                    open64();
                } else {
                    stateCard("32 位容器", "这里只跑 32 位应用（只带 armeabi-v7a 的）。\n64 位应用请用「蜥蜴免root修改器」。\n内置三个模块（辅助 / 触控特效 / 翻译）已随本容器安装，作用与 64 位容器一致。\n数据存在本容器私有目录，桌面不显示图标，平时由主应用调起。");
                }
            }
        }).show();
    }

    void groupManage32() {
        final ArrayList<String> gs = Grp.list();
        java.util.LinkedHashSet<String> alls2 = new java.util.LinkedHashSet<String>();
        for (int j = 0; j < apps.size(); j++) {
            alls2.add(apps.get(j)[0]);
        }
        ArrayList<String> allp = new ArrayList<String>(alls2);
        java.util.HashMap<String, Integer> st = Grp.stat(allp);
        Integer z0 = st.get("");
        int un = z0 == null ? 0 : z0.intValue();
        final ArrayList<String> names = new ArrayList<String>();
        final ArrayList<String> vals = new ArrayList<String>();
        names.add("全部应用");
        vals.add("");
        names.add("未分组 · " + un + " 个");
        vals.add("-");
        for (int i = 0; i < gs.size(); i++) {
            Integer c0 = st.get(gs.get(i));
            names.add(gs.get(i) + " · " + (c0 == null ? 0 : c0.intValue()) + " 个");
            vals.add(gs.get(i));
        }
        names.add("新建一个分组…");
        vals.add("*");
        names.add("管理分组（改名 / 删除 / 排序 / 清理）…");
        vals.add("#");
        String[] arr = names.toArray(new String[0]);
        new AlertDialog.Builder(this).setTitle("分组（与 64 位共用同一份）").setItems(arr, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                String v = vals.get(w);
                if ("#".equals(v)) {
                    groupAdmin32();
                } else if ("*".equals(v)) {
                    final EditText ed = new EditText(K32.this);
                    ed.setHint("比如：游戏、工作、测试");
                    new AlertDialog.Builder(K32.this).setTitle("新建分组").setView(ed)
                            .setPositiveButton("建好", new DialogInterface.OnClickListener() {
                                public void onClick(DialogInterface d2, int w2) {
                                    String g = ed.getText().toString().trim();
                                    if (g.length() == 0) {
                                        return;
                                    }
                                    Grp.addGroup(g);
                                    grpFilter = g;
                                    Share.put("grp32", g);
                                    render();
                                    toast("已建「" + g + "」并只看这一组");
                                }
                            }).setNegativeButton("取消", null).show();
                } else {
                    grpFilter = v;
                    Share.put("grp32", v);
                    render();
                    toast("只看：" + (v.length() == 0 ? "全部" : ("-".equals(v) ? "未分组" : v)));
                }
            }
        }).show();
    }

    void verifyPage32() {
        toast("正在核对，别退出");
        Perf.bg(new Runnable() {
            public void run() {
                java.util.HashMap<String, H32> pool = all32();
                ArrayList<File> ds = logDirs();
                int dirN = 0;
                for (int i = 0; i < ds.size() && dirN < 400; i++) {
                    File f = new File(ds.get(i), "boot.txt");
                    if (f.isFile() && f.length() > 0) {
                        dirN++;
                    }
                }
                boolean modOn = Bb.moduleEnabled("com.tyxy.ga");
                java.util.ArrayList<String> all = new java.util.ArrayList<String>();
                for (int i = 0; i < apps.size(); i++) {
                    String p = apps.get(i)[0];
                    if (!isMod(p)) {
                        all.add(p);
                    }
                }
                StringBuilder sb = new StringBuilder();
                int expN = 0;
                int notInN = 0;
                int noLogN = 0;
                int unexpN = 0;
                StringBuilder notIn = new StringBuilder();
                StringBuilder unexp = new StringBuilder();
                for (int i = 0; i < all.size(); i++) {
                    String p = all.get(i);
                    H32 h = pool.get(p);
                    int v = v32(p, modOn, h);
                    if (injGa(p)) {
                        expN++;
                    }
                    if (v == 1 || v == 6) {
                        if (notInN++ < 12) {
                            notIn.append("  ").append(p).append(" · ").append(vName(v, true));
                            if (h != null && h.why.length() > 0) {
                                notIn.append(" · ").append(h.why);
                            }
                            notIn.append('\n');
                        }
                    } else if (v == 2) {
                        if (unexpN++ < 12) {
                            unexp.append("  ").append(p).append('\n');
                        }
                    } else if (v == 3) {
                        noLogN++;
                    }
                }
                sb.append("注入名单：").append(expN).append(" 个").append('\n');
                sb.append("模块：").append(modOn ? "注入开着" : "注入关着").append(" · 名单模式 ").append(scMode.length() == 0 ? "all" : scMode).append('\n');
                sb.append("启动日志：").append(dirN).append(" 个目录，认出 ").append(pool.size()).append(" 个应用").append('\n');
                sb.append("\n勾了但被拦住：").append(notInN).append('\n').append(notIn);
                sb.append("\n没勾却进去了：").append(unexpN).append('\n').append(unexp);
                sb.append("\n勾了但没记录：").append(noLogN).append(" 个（打开过应用才有记录）");
                final String out = sb.toString();
                h.post(new Runnable() {
                    public void run() {
                        new AlertDialog.Builder(K32.this).setTitle("作用域生效验证（32 位）").setMessage(out)
                                .setPositiveButton("复制", new DialogInterface.OnClickListener() {
                                    public void onClick(DialogInterface d, int w) {
                                        try {
                                            android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                                            cm.setPrimaryClip(android.content.ClipData.newPlainText("verify", out));
                                            toast("已复制");
                                        } catch (Throwable t) {
                                        }
                                    }
                                })
                                .setNeutralButton("逐个诊断", new DialogInterface.OnClickListener() {
                                    public void onClick(DialogInterface d, int w) {
                                        batchDiag32();
                                    }
                                })
                                .setNegativeButton("关闭", null).show();
                    }
                });
            }
        });
    }

    static final class H32 {
        boolean found;
        boolean skipped;
        boolean ok;
        int lines;
        long ts;
        String dir = "";
        String why = "";
        String bad = "";
    }

    void eat32(H32 h, String pkg, String line, String dn, long mt) {
        h.found = true;
        h.lines++;
        h.dir = dn;
        if (mt > h.ts) {
            h.ts = mt;
        }
        int q = line.indexOf(pkg);
        String step = q < 0 ? "" : line.substring(q + pkg.length()).trim();
        if (step.startsWith("scope skip")) {
            h.skipped = true;
            h.why = why32(step, "scope skip");
        } else if (step.startsWith("scope ok")) {
            h.ok = true;
            h.why = why32(step, "scope ok");
        } else if (step.startsWith("scope")) {
            h.ok = true;
        } else if (!isBadLine(line)) {
            h.ok = true;
        } else if (h.bad.length() == 0) {
            h.bad = line;
        }
    }

    String why32(String step, String tag) {
        int p = step.indexOf(tag);
        if (p < 0) {
            return "";
        }
        String r = step.substring(p + tag.length()).trim();
        if (r.startsWith("·")) {
            r = r.substring(1).trim();
        }
        String[] a = r.split("·");
        StringBuilder sb = new StringBuilder();
        int n = 0;
        for (int i = 0; i < a.length && n < 2; i++) {
            String t = a[i].trim();
            if (t.length() == 0) {
                continue;
            }
            if (n > 0) {
                sb.append(" ｜ ");
            }
            sb.append(t);
            n++;
        }
        return sb.toString();
    }

    H32 scan32(String pkg) {
        H32 h = new H32();
        if (pkg == null || pkg.length() == 0) {
            return h;
        }
        ArrayList<File> ds = logDirs();
        int n = 0;
        for (int i = 0; i < ds.size() && n < 400; i++) {
            File f = new File(ds.get(i), "boot.txt");
            if (!f.isFile() || f.length() == 0) {
                continue;
            }
            n++;
            String tx = tail(f, 400);
            if (tx == null || tx.length() == 0) {
                continue;
            }
            long mt = f.lastModified();
            String dn = ds.get(i).getName();
            String[] ls = tx.split("\n");
            for (int j = 0; j < ls.length; j++) {
                String line = ls[j].trim();
                if (line.length() == 0 || !pkg.equals(pkgOfLine(line))) {
                    continue;
                }
                eat32(h, pkg, line, dn, mt);
            }
        }
        return h;
    }

    java.util.HashMap<String, H32> all32() {
        java.util.HashMap<String, H32> m = new java.util.HashMap<String, H32>();
        ArrayList<File> ds = logDirs();
        int n = 0;
        for (int i = 0; i < ds.size() && n < 400; i++) {
            File f = new File(ds.get(i), "boot.txt");
            if (!f.isFile() || f.length() == 0) {
                continue;
            }
            n++;
            String tx = tail(f, 400);
            if (tx == null || tx.length() == 0) {
                continue;
            }
            long mt = f.lastModified();
            String dn = ds.get(i).getName();
            String[] ls = tx.split("\n");
            for (int j = 0; j < ls.length; j++) {
                String line = ls[j].trim();
                if (line.length() == 0) {
                    continue;
                }
                String pk = pkgOfLine(line);
                if (pk == null) {
                    continue;
                }
                H32 h = m.get(pk);
                if (h == null) {
                    h = new H32();
                    m.put(pk, h);
                }
                eat32(h, pk, line, dn, mt);
            }
        }
        return m;
    }

    int v32(String pkg, boolean modOn, H32 h) {
        if (!Bb.installed(pkg, 0)) {
            return 4;
        }
        if (!modOn) {
            return 5;
        }
        String o = scOwn.get(pkg);
        if (o != null && !"1".equals(o)) {
            return 6;
        }
        boolean want = injGa(pkg);
        if (want) {
            if (h == null || !h.found) {
                return 3;
            }
            return h.ok ? 0 : 1;
        }
        return (h != null && h.found && h.ok) ? 2 : 0;
    }

    String vName(int v, boolean want) {
        if (v == 0) {
            return want ? "生效：模块确实进去了" : "不在名单，也没进去（正常）";
        }
        if (v == 1) {
            return "勾了但被拦住";
        }
        if (v == 2) {
            return "没勾却进去了";
        }
        if (v == 3) {
            return "勾了但从没跑过";
        }
        if (v == 4) {
            return "这个容器里没有这一份";
        }
        if (v == 5) {
            return "辅助模块的注入开关是关的";
        }
        if (v == 6) {
            return "被专属作用域文件挡住";
        }
        return "看不出来";
    }

    String vMark(int v) {
        if (v == 0) {
            return "✔";
        }
        if (v == 1 || v == 6) {
            return "✕";
        }
        if (v == 2) {
            return "!";
        }
        if (v == 3) {
            return "·";
        }
        return "?";
    }

    String vWhy(int v, H32 h) {
        if (v == 0) {
            return "日志里有它、没被拦，名单也放行，这一份没问题。";
        }
        if (v == 1) {
            return "日志里写着 scope skip，模块进了进程又退出。后面那句 why 是它当时的判断依据。";
        }
        if (v == 2) {
            return "不在注入名单，但日志里有正常注入记录：多半是有专属文件放行，或者名单是全部应用。";
        }
        if (v == 3) {
            return "名单里有它，日志里一次都没有：这个容器里没打开过，或者日志被清过。";
        }
        if (v == 4) {
            return "这个容器里没装，名单里却留着它。";
        }
        if (v == 5) {
            return "辅助模块本体被关掉了，这里所有应用都不会被注入，跟名单无关。";
        }
        if (v == 6) {
            return "scope/<包名>.txt 存在但里面没有辅助模块，模块把它当明确不进，名单勾了也没用。";
        }
        return "证据不够，先打开这个应用一次再回来看。";
    }

    String vAct(int v) {
        if (v == 0) {
            return "不用动。";
        }
        if (v == 1) {
            return "看 why 那句：写专属作用域就删专属文件或把辅助模块写进去；写总表未命中就是名单里其实没它。";
        }
        if (v == 2) {
            return "不想它被注入就在菜单里点移出注入作用域。";
        }
        if (v == 3) {
            return "在这个容器里打开它一次，再回来重看。";
        }
        if (v == 4) {
            return "把这个包从名单里清掉，或者重新装回来。";
        }
        if (v == 5) {
            return "更多 → 模块状态 里把辅助模块的开关打开，再重启应用。";
        }
        if (v == 6) {
            return "把辅助模块加进这个专属文件，或者删掉文件让它回到名单。";
        }
        return "先打开应用一次拿日志。";
    }

    String ago32(long ts) {
        if (ts <= 0) {
            return "没记录";
        }
        long s2 = (System.currentTimeMillis() - ts) / 1000L;
        if (s2 < 0) {
            s2 = 0;
        }
        if (s2 < 60) {
            return s2 + " 秒前";
        }
        if (s2 < 3600) {
            return (s2 / 60) + " 分前";
        }
        if (s2 < 86400) {
            return (s2 / 3600) + " 小时前";
        }
        return (s2 / 86400) + " 天前";
    }

    String raw32(String pkg) {
        String v = null;
        try {
            File f = Scope.xpFile();
            if (f.isFile()) {
                String[] ls = readAll(f).split("\n");
                for (int i = 0; i < ls.length; i++) {
                    String t = ls[i].trim();
                    int p = t.indexOf('=');
                    if (p > 0 && t.substring(0, p).trim().equals("com.tyxy.ga")) {
                        v = t.substring(p + 1).trim();
                    }
                }
            }
        } catch (Throwable t) {
        }
        if (v == null || v.length() == 0) {
            return "空（等于全部放行）";
        }
        if ("*".equals(v)) {
            return "*（全部放行）";
        }
        if ("none".equals(v)) {
            return "none（全部关闭）";
        }
        StringBuilder sb = new StringBuilder();
        String[] it = v.split(",");
        for (int i = 0; i < it.length; i++) {
            String t = it[i].trim();
            int q = t.indexOf('@');
            String pk = q > 0 ? t.substring(0, q) : t;
            if (pkg.equals(pk)) {
                if (sb.length() > 0) {
                    sb.append("、");
                }
                sb.append(t);
            }
        }
        return sb.length() == 0 ? "名单里没有这个包" : sb.toString();
    }

    boolean tot32(String pkg) {
        if (scMode.length() == 0 || "all".equals(scMode)) {
            return true;
        }
        if ("none".equals(scMode)) {
            return false;
        }
        return scList.contains(pkg);
    }

    String diagText32(String pkg, String label) {
        H32 h = scan32(pkg);
        boolean modOn = Bb.moduleEnabled("com.tyxy.ga");
        boolean want = injGa(pkg);
        int v = v32(pkg, modOn, h);
        StringBuilder sb = new StringBuilder();
        sb.append("田园蜥蜴 32 位 · 单应用诊断单\n");
        sb.append("容器 ").append(verName()).append('\n');
        sb.append("\n【结论】").append(vMark(v)).append(' ').append(vName(v, want)).append('\n');
        sb.append(vWhy(v, h)).append('\n');
        sb.append("\n【应用】").append(label == null ? pkg : label);
        sb.append("\n包名：").append(pkg);
        sb.append("\n在这个容器里：").append(Bb.installed(pkg, 0) ? "已装" : "没装");
        sb.append("\n模块状态：").append(modOn ? "辅助模块注入开着" : "辅助模块注入关着").append(" · ").append(mvOf("com.tyxy.ga"));
        sb.append("\n注入名单：").append(want ? "在" : "不在").append("（").append(scMode.length() == 0 ? "all" : scMode).append(" 模式，名单 ").append(scList.size()).append(" 项）");
        sb.append("\n总表原始写法：").append(raw32(pkg));
        sb.append("\n专属作用域文件：").append(scOwn.get(pkg) == null ? "没有（跟名单走）" : ("有，里面" + ("1".equals(scOwn.get(pkg)) ? "有" : "没有") + "辅助模块，以它为准"));
        if (scOwn.get(pkg) != null && tot32(pkg) != want) {
            sb.append("\n两处说法不一致：").append(tot32(pkg) ? "总表放行、专属文件拦着" : "总表拦着、专属文件放行").append("，模块只认专属文件，总表这条对它无效");
        }
        sb.append("\n分组：").append(Grp.of(pkg).length() == 0 ? "未分组" : Grp.of(pkg));
        sb.append("\n模板：").append(tplText32(pkg));
        sb.append("\n\n【注入证据】");
        if (h.found) {
            sb.append("\n目录：").append(h.dir).append(" · ").append(h.lines).append(" 行 · 最后 ").append(ago32(h.ts));
            sb.append("\n模块原话：").append(h.why.length() == 0 ? "这一行没写判定依据" : h.why);
            if (h.bad.length() > 0) {
                sb.append("\n失败点：").append(h.bad.length() > 140 ? h.bad.substring(0, 140) + "…" : h.bad);
            }
        } else {
            sb.append("\nDownload/TYXY 下所有 ga* 目录里都没有这个包的行");
        }
        sb.append("\n\n【下一步】").append(vAct(v)).append('\n');
        return sb.toString();
    }

    void diagOne32(final String pkg, final String label) {
        toast("正在取证，别退出");
        Perf.bg(new Runnable() {
            public void run() {
                final String t = diagText32(pkg, label);
                h.post(new Runnable() {
                    public void run() {
                        new AlertDialog.Builder(K32.this).setTitle("诊断单 · " + (label == null ? pkg : label)).setMessage(t)
                                .setPositiveButton("复制", new DialogInterface.OnClickListener() {
                                    public void onClick(DialogInterface d, int w) {
                                        try {
                                            android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                                            cm.setPrimaryClip(android.content.ClipData.newPlainText("diag", t));
                                            toast("已复制");
                                        } catch (Throwable x) {
                                        }
                                    }
                                })
                                .setNeutralButton("看日志", new DialogInterface.OnClickListener() {
                                    public void onClick(DialogInterface d, int w) {
                                        modLogs();
                                    }
                                })
                                .setNegativeButton("关闭", null).show();
                    }
                });
            }
        });
    }

    void batchDiag32() {
        toast("正在取证，别退出");
        Perf.bg(new Runnable() {
            public void run() {
                java.util.HashMap<String, H32> pool = all32();
                boolean modOn = Bb.moduleEnabled("com.tyxy.ga");
                int ok = 0;
                int bad = 0;
                int un = 0;
                int no = 0;
                int other = 0;
                StringBuilder rowsTxt = new StringBuilder();
                StringBuilder badTxt = new StringBuilder();
                ArrayList<String[]> all = new ArrayList<String[]>();
                for (int i = 0; i < apps.size(); i++) {
                    String p = apps.get(i)[0];
                    if (isMod(p)) {
                        continue;
                    }
                    all.add(apps.get(i));
                }
                for (int i = 0; i < all.size(); i++) {
                    String p = all.get(i)[0];
                    int v = v32(p, modOn, pool.get(p));
                    if (v == 0) {
                        ok++;
                    } else if (v == 1 || v == 6) {
                        bad++;
                        if (badTxt.length() < 1200) {
                            badTxt.append("  ").append(p).append(" · ").append(vName(v, injGa(p))).append('\n');
                        }
                    } else if (v == 2) {
                        un++;
                    } else if (v == 3) {
                        no++;
                    } else {
                        other++;
                    }
                }
                int[] order = new int[]{1, 6, 2, 3, 4, 5, 0};
                java.util.ArrayList<String> seen = new java.util.ArrayList<String>();
                for (int k = 0; k < order.length; k++) {
                    int wantK = order[k];
                    for (int i = 0; i < all.size(); i++) {
                        String p = all.get(i)[0];
                        int v = v32(p, modOn, pool.get(p));
                        if (v != wantK || seen.contains(p) || rowsTxt.length() > 5000) {
                            continue;
                        }
                        seen.add(p);
                        H32 h2 = pool.get(p);
                        rowsTxt.append(vMark(v)).append(' ').append(p).append(" · ").append(vName(v, injGa(p)));
                        if (h2 != null && h2.lines > 0) {
                            rowsTxt.append(" · ").append(h2.lines).append(" 行 · ").append(ago32(h2.ts));
                        }
                        rowsTxt.append('\n');
                    }
                }
                StringBuilder sb = new StringBuilder();
                sb.append("共 ").append(all.size()).append(" 个 · 生效 ").append(ok).append(" · 被拦 ").append(bad)
                        .append(" · 没跑过 ").append(no).append(" · 没勾却进 ").append(un).append(" · 其他 ").append(other).append('\n');
                sb.append("模块：").append(modOn ? "注入开着" : "注入关着").append(" · 名单模式 ").append(scMode.length() == 0 ? "all" : scMode).append('\n');
                if (badTxt.length() > 0) {
                    sb.append("\n被拦的：\n").append(badTxt);
                }
                sb.append('\n').append(rowsTxt);
                final String out = sb.toString();
                h.post(new Runnable() {
                    public void run() {
                        new AlertDialog.Builder(K32.this).setTitle("批量诊断（32 位）").setMessage(out)
                                .setPositiveButton("复制", new DialogInterface.OnClickListener() {
                                    public void onClick(DialogInterface d, int w) {
                                        try {
                                            android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                                            cm.setPrimaryClip(android.content.ClipData.newPlainText("bdiag", out));
                                            toast("已复制");
                                        } catch (Throwable x) {
                                        }
                                    }
                                })
                                .setNegativeButton("关闭", null).show();
                    }
                });
            }
        });
    }

    String pkgOfLine(String line) {
        String[] p = line.split("\\s+");
        for (int i = 0; i < p.length && i < 6; i++) {
            String t = p[i];
            int dot = t.indexOf('.');
            if (dot <= 0 || dot >= t.length() - 2) {
                continue;
            }
            boolean ok = true;
            for (int j = 0; j < t.length(); j++) {
                char c = t.charAt(j);
                if (!((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')
                        || c == '.' || c == '_' || c == '@')) {
                    ok = false;
                    break;
                }
            }
            if (!ok) {
                continue;
            }
            int at = t.indexOf('@');
            return at > 0 ? t.substring(0, at) : t;
        }
        return null;
    }

    boolean isBadLine(String line) {
        String l = line.toLowerCase();
        return l.indexOf("失败点") >= 0 || l.indexOf(" fail ") >= 0 || l.indexOf("fatal ") >= 0 || l.indexOf("scope skip") >= 0;
    }

    void histPage32() {
        final ArrayList<String[]> li = Hist32.list();
        if (li.isEmpty()) {
            toast("还没有记录：套一次模板或撤销一次就会有了");
            return;
        }
        String[] items = new String[li.size() + 1];
        for (int i = 0; i < li.size(); i++) {
            String[] e = li.get(i);
            long ts = 0;
            try {
                ts = Long.parseLong(e[0]);
            } catch (Throwable t) {
            }
            items[i] = Hist32.stamp(ts) + " · " + ("kernel32".equals(e[1]) ? "32内核" : e[1]) + " · " + e[2]
                    + " · 加" + e[3] + " 减" + e[4];
        }
        items[li.size()] = "取消";
        new AlertDialog.Builder(this).setTitle("作用域变更历史（共 " + li.size() + " 条，与 64 位共用）")
                .setItems(items, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        if (w < li.size()) {
                            histMenu32(li.get(w));
                        }
                    }
                }).show();
    }

    void histMenu32(final String[] e) {
        String[] items = new String[]{"恢复到这时候的名单", "看这条改了什么", "取消"};
        new AlertDialog.Builder(this).setTitle(Hist32.stamp(Long.parseLong(e[0])) + " · " + e[2])
                .setItems(items, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        if (w == 0) {
                            histRestore32(e);
                        } else if (w == 1) {
                            String[] body = Hist32.body(e[5]);
                            StringBuilder sb = new StringBuilder();
                            sb.append("前 ").append(b32(body[1])).append(" 个 → 后 ").append(b32(body[0])).append(" 个\n\n");
                            ArrayList<String> add = Hist32.added(body[1], body[0]);
                            ArrayList<String> rem = Hist32.removed(body[1], body[0]);
                            sb.append("加入（").append(add.size()).append("）：\n");
                            for (int i = 0; i < add.size() && i < 50; i++) {
                                sb.append("  + ").append(add.get(i)).append('\n');
                            }
                            sb.append("\n移出（").append(rem.size()).append("）：\n");
                            for (int i = 0; i < rem.size() && i < 50; i++) {
                                sb.append("  - ").append(rem.get(i)).append('\n');
                            }
                            AlertDialog.Builder ab = new AlertDialog.Builder(K32.this);
                            ab.setTitle("这条改了什么").setMessage(sb.toString()).setPositiveButton("知道了", null).show();
                        }
                    }
                }).show();
    }

    int b32(String csv) {
        return Hist32.set(csv).size();
    }

    void histRestore32(final String[] e) {
        final String[] body = Hist32.body(e[5]);
        if (body[0] == null) {
            toast("这条记录的名单读不出来");
            return;
        }
        new AlertDialog.Builder(this).setTitle("恢复到这时候？")
                .setMessage("把 32 内核的注入名单改回 " + Hist32.stamp(Long.parseLong(e[0])) + " 那一版（" + b32(body[0])
                        + " 个）。\n\n现在这份会先存一层撤销，改完还能退。")
                .setPositiveButton("恢复", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        final java.util.HashSet<String> want = Hist32.set(body[0]);
                        final String before0 = scopeCsv32();
                        snap32();
                        toast("正在恢复，别退出");
                        Perf.bg(new Runnable() {
                            public void run() {
                                int n = 0;
                                for (int i = 0; i < apps.size(); i++) {
                                    String p = apps.get(i)[0];
                                    if (isMod(p)) {
                                        continue;
                                    }
                                    boolean w2 = want.contains(p);
                                    if (w2 != injGa(p)) {
                                        setGa(p, w2);
                                        n++;
                                    }
                                }
                                final int nn = n;
                                Hist32.rec("回滚到 " + Hist32.stamp(Long.parseLong(e[0])), before0, scopeCsv32());
                                h.post(new Runnable() {
                                    public void run() {
                                        Audit.log("作用域历史（32）：回滚 → " + Hist32.stamp(Long.parseLong(e[0])) + "，变更 " + nn + " 个");
                                        toast("已恢复 · 变更 " + nn + " 个 · 重开应用生效");
                                        render();
                                    }
                                });
                            }
                        });
                    }
                })
                .setNegativeButton("取消", null).show();
    }

    void badPage32() {
        toast("正在扫描注入日志");
        Perf.bg(new Runnable() {
            public void run() {
                final ArrayList<String> names = new ArrayList<String>();
                final ArrayList<String> blocks = new ArrayList<String>();
                ArrayList<File> ds = logDirs();
                int total = 0;
                for (int i = 0; i < ds.size() && names.size() < 12; i++) {
                    File bf = new File(ds.get(i), "boot.txt");
                    if (!bf.isFile() || bf.length() == 0) {
                        continue;
                    }
                    String tx = readAll(bf);
                    if (tx == null || tx.length() == 0) {
                        continue;
                    }
                    String[] ls = tx.split("\n");
                    ArrayList<String> hit = new ArrayList<String>();
                    for (int k = ls.length - 1; k >= 0 && hit.size() < 12; k--) {
                        String l = ls[k];
                        if (l.indexOf("失败点 ") >= 0 || l.indexOf(" fail ") >= 0
                                || l.indexOf("scope skip") >= 0 || l.indexOf("fatal ") >= 0) {
                            hit.add(l.trim());
                        }
                    }
                    if (hit.isEmpty()) {
                        continue;
                    }
                    StringBuilder sb = new StringBuilder();
                    for (int k = 0; k < hit.size(); k++) {
                        sb.append(hit.get(k)).append('\n');
                    }
                    names.add(ds.get(i).getName());
                    blocks.add(sb.toString());
                    total += hit.size();
                }
                final int tot = total;
                h.post(new Runnable() {
                    public void run() {
                        StringBuilder all = new StringBuilder();
                        for (int i = 0; i < names.size(); i++) {
                            all.append("=== ").append(names.get(i)).append(" ===\n").append(blocks.get(i)).append('\n');
                        }
                        String body;
                        if (names.isEmpty()) {
                            body = "没有找到失败记录。\n\n可能一切正常，也可能模块还没在这些应用里跑起来过——先打开那个应用一次再看。";
                        } else {
                            body = "共 " + tot + " 条，来自 " + names.size() + " 个应用。\n\n" + all;
                        }
                        final String txt = body;
                        TextView t = new TextView(K32.this);
                        t.setText(txt);
                        t.setTextSize(11);
                        t.setTextColor(TXT);
                        t.setTextIsSelectable(true);
                        t.setPadding(dp(14), dp(12), dp(14), dp(12));
                        ScrollView sc = new ScrollView(K32.this);
                        sc.addView(t);
                        new AlertDialog.Builder(K32.this).setTitle("注入失败汇总")
                                .setView(sc)
                                .setPositiveButton("复制", new DialogInterface.OnClickListener() {
                                    public void onClick(DialogInterface d2, int w2) {
                                        try {
                                            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                                            cm.setPrimaryClip(ClipData.newPlainText("log", txt));
                                            toast("已复制");
                                        } catch (Throwable e) {
                                            toast("复制失败");
                                        }
                                    }
                                })
                                .setNegativeButton("关闭", null).show();
                    }
                });
            }
        });
    }

    void tplPage32() {
        final ArrayList<String> ns = Tpl.names();
        final boolean canUndo = has32();
        ArrayList<String> items = new ArrayList<String>();
        for (int i = 0; i < ns.size(); i++) {
            String g = Tpl.grpOf(ns.get(i));
            String tag = g.length() == 0 ? "" : (Grp.list().contains(g) ? "（动态 · 组「" + g + "」）" : "（组「" + g + "」已没，用快照）");
            items.add(ns.get(i) + " · " + Tpl.count(ns.get(i)) + " 个" + tag);
        }
        if (canUndo) {
            items.add("撤销上次套用（" + undo32Ago() + "）");
        }
        final boolean hasGrp = grpFilter != null && grpFilter.length() > 0;
        if (hasGrp) {
            items.add("把当前分组存成动态模板（跟着分组走）");
        }
        items.add("从当前注入作用域存为模板");
        int dyn32 = 0;
        for (int i = 0; i < ns.size(); i++) {
            if (Tpl.isDynamic(ns.get(i))) {
                dyn32++;
            }
        }
        String ttl32 = "作用域模板 · 共 " + ns.size() + " 个" + (dyn32 > 0 ? "（动态 " + dyn32 + "）" : "");
        new AlertDialog.Builder(this).setTitle(ttl32 + "（与 64 位共用）")
                .setItems(items.toArray(new String[0]), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        if (w < ns.size()) {
                            tplMenu32(ns.get(w));
                            return;
                        }
                        int base = ns.size() + (canUndo ? 1 : 0);
                        if (canUndo && w == ns.size()) {
                            tplUndo32();
                        } else if (hasGrp && w == base) {
                            tplSaveGrp32();
                        } else {
                            tplSave32();
                        }
                    }
                }).show();
    }

    static final int UNDO_N = 3;

    void migrate32() {
        if (!Share.has("undo32At")) {
            return;
        }
        if (!Share.has("undo32At_1")) {
            Share.put("undo32_1", Share.get("undo32", "#"));
            Share.put("undo32At_1", Share.get("undo32At", "0"));
        }
        Share.put("undo32", "");
        Share.put("undo32At", "");
    }

    void push32(String raw) {
        migrate32();
        for (int i = UNDO_N; i > 1; i--) {
            Share.put("undo32_" + i, Share.get("undo32_" + (i - 1), ""));
            Share.put("undo32At_" + i, Share.get("undo32At_" + (i - 1), ""));
        }
        Share.put("undo32_1", raw == null || raw.length() == 0 ? "#" : raw);
        Share.put("undo32At_1", String.valueOf(System.currentTimeMillis()));
    }

    int depth32() {
        migrate32();
        int n = 0;
        for (int i = 1; i <= UNDO_N; i++) {
            if (Share.has("undo32At_" + i)) {
                n++;
            }
        }
        return n;
    }

    boolean has32() {
        return depth32() > 0;
    }

    String pop32() {
        migrate32();
        if (!Share.has("undo32At_1")) {
            return null;
        }
        String v = Share.get("undo32_1", "#");
        for (int i = 1; i < UNDO_N; i++) {
            Share.put("undo32_" + i, Share.get("undo32_" + (i + 1), ""));
            Share.put("undo32At_" + i, Share.get("undo32At_" + (i + 1), ""));
        }
        Share.put("undo32_" + UNDO_N, "");
        Share.put("undo32At_" + UNDO_N, "");
        return v;
    }

    String scopeCsv32() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < apps.size(); i++) {
            String p = apps.get(i)[0];
            if (isMod(p) || !injGa(p)) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(p);
        }
        return sb.toString();
    }

    void snap32() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < apps.size(); i++) {
            String p = apps.get(i)[0];
            if (isMod(p) || !injGa(p)) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(p);
        }
        push32(sb.toString());
    }

    String undo32Ago() {
        long t = 0;
        try {
            t = Long.parseLong(Share.get("undo32At_1", "0"));
        } catch (Throwable e) {
        }
        long m = (System.currentTimeMillis() - t) / 60000L;
        int d = depth32();
        return (m < 1 ? "刚刚" : (m < 60 ? m + " 分钟前" : (m / 60) + " 小时前")) + (d > 1 ? " · 可退 " + d + " 步" : "");
    }

    void tplUndo32() {
        String v = pop32();
        if (v == null) {
            toast("没有可撤销的套用");
            return;
        }
        final String before0 = scopeCsv32();
        final java.util.HashSet<String> want = new java.util.HashSet<String>();
        if (!"#".equals(v) && v.length() > 0) {
            String[] it = v.split(",");
            for (int i = 0; i < it.length; i++) {
                String t = it[i].trim();
                if (t.length() > 0) {
                    want.add(t);
                }
            }
        }
        toast("正在退回，别退出");
        Perf.bg(new Runnable() {
            public void run() {
                int n = 0;
                for (int i = 0; i < apps.size(); i++) {
                    String p = apps.get(i)[0];
                    if (isMod(p)) {
                        continue;
                    }
                    boolean w = want.contains(p);
                    if (w != injGa(p)) {
                        setGa(p, w);
                        n++;
                    }
                }
                final int nn = n;
                h.post(new Runnable() {
                    public void run() {
                        int left = depth32();
                        Hist32.rec("撤销上一步", before0, scopeCsv32());
                        Audit.log("模板：撤销上次套用（32）→ 变更 " + nn + " 个" + (left > 0 ? "（还剩 " + left + " 步）" : ""));
                        toast("已退回上一步 · 变更 " + nn + " 个" + (left > 0 ? " · 还能再退 " + left + " 步" : "") + " · 重开应用生效");
                        render();
                    }
                });
            }
        });
    }

    void tplSaveGrp32() {
        final String g = grpFilter;
        if (g == null || g.length() == 0) {
            toast("现在没有选中分组");
            return;
        }
        final ArrayList<String> pk = new ArrayList<String>();
        for (int i = 0; i < apps.size(); i++) {
            String p = apps.get(i)[0];
            if (!isMod(p) && g.equals(Grp.of(p)) && !pk.contains(p)) {
                pk.add(p);
            }
        }
        if (pk.isEmpty()) {
            toast("这一组里没有应用");
            return;
        }
        final EditText ed = new EditText(this);
        ed.setHint("比如：" + g);
        ed.setText(g);
        new AlertDialog.Builder(this).setTitle("动态模板名字（现在 " + pk.size() + " 个）").setView(ed)
                .setPositiveButton("保存", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        String nm = ed.getText().toString().trim();
                        if (nm.length() == 0) {
                            return;
                        }
                        Tpl.saveGrp(nm, g, pk);
                        Audit.log("模板：存动态 " + nm + " → 分组「" + g + "」（现在 " + pk.size() + " 个）");
                        toast("已存成动态模板「" + nm + "」");
                        tplPage32();
                    }
                })
                .setNegativeButton("取消", null).show();
    }

    void tplSave32() {
        final ArrayList<String> pk = new ArrayList<String>();
        for (int i = 0; i < apps.size(); i++) {
            String p = apps.get(i)[0];
            if (isMod(p) || !injGa(p) || pk.contains(p)) {
                continue;
            }
            pk.add(p);
        }
        if (pk.isEmpty()) {
            toast("现在没有应用在注入作用域里，先在应用菜单里勾几个");
            return;
        }
        final EditText ed = new EditText(this);
        ed.setHint("比如：游戏注入名单");
        new AlertDialog.Builder(this).setTitle("模板名字（" + pk.size() + " 个应用）").setView(ed)
                .setPositiveButton("保存", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        String nm = ed.getText().toString().trim();
                        if (nm.length() == 0) {
                            return;
                        }
                        Tpl.save(nm, pk);
                        Audit.log("模板：存 " + nm + "（" + pk.size() + " 个，来自 32 位当前作用域）");
                        toast("已存成模板「" + nm + "」");
                        tplPage32();
                    }
                }).setNegativeButton("取消", null).show();
    }

    void tplMenu32(final String nm) {
        final String[] items = new String[]{"套用到辅助模块（追加）", "套用到辅助模块（替换）", "查看里面的包名",
                "复制一份（另起名）", "清理已卸载的包", "删掉这个模板", "取消"};
        new AlertDialog.Builder(this).setTitle(nm + " · " + Tpl.count(nm) + " 个").setItems(items, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (w == 0) {
                    tplApply32(nm, false);
                } else if (w == 1) {
                    tplApply32(nm, true);
                } else if (w == 2) {
                    ArrayList<String> pk = Tpl.of(nm);
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < pk.size(); i++) {
                        sb.append(pk.get(i)).append('\n');
                    }
                    new AlertDialog.Builder(K32.this).setTitle(nm)
                            .setMessage(sb.length() == 0 ? "这个模板是空的。" : sb.toString())
                            .setPositiveButton("复制", new DialogInterface.OnClickListener() {
                                public void onClick(DialogInterface d2, int w2) {
                                    try {
                                        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                                        cm.setPrimaryClip(ClipData.newPlainText("tpl", sb.toString()));
                                        toast("已复制");
                                    } catch (Throwable t) {
                                        toast("复制失败");
                                    }
                                }
                            }).setNegativeButton("知道了", null).show();
                } else if (w == 3) {
                    final EditText ed = new EditText(K32.this);
                    ed.setHint("新名字");
                    ed.setText(nm + "-副本");
                    new AlertDialog.Builder(K32.this).setTitle("复制模板").setView(ed)
                            .setPositiveButton("保存", new DialogInterface.OnClickListener() {
                                public void onClick(DialogInterface d3, int w3) {
                                    String n2 = ed.getText().toString().trim();
                                    if (n2.length() == 0) {
                                        return;
                                    }
                                    Tpl.save(n2, Tpl.of(nm));
                                    Audit.log("模板：复制 " + nm + " → " + n2);
                                    toast("已复制成「" + n2 + "」");
                                    tplPage32();
                                }
                            }).setNegativeButton("取消", null).show();
                } else if (w == 4) {
                    tplPrune32(nm);
                } else if (w == 5) {
                    Tpl.drop(nm);
                    Audit.log("模板：删 " + nm);
                    toast("已删掉模板「" + nm + "」");
                    tplPage32();
                }
            }
        }).show();
    }

    void tplPrune32(final String nm) {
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
                h.post(new Runnable() {
                    public void run() {
                        if (gn == 0) {
                            toast("模板里 " + pk.size() + " 个包全都还装着，没东西要清");
                            return;
                        }
                        Audit.log("模板：清已卸载 " + nm + " → 去掉 " + gn + " 个，剩 " + (pk.size() - gn));
                        StringBuilder sb = new StringBuilder();
                        for (int i = 0; i < gone.size() && i < 40; i++) {
                            sb.append(gone.get(i)).append('\n');
                        }
                        new AlertDialog.Builder(K32.this).setTitle(nm)
                                .setMessage("已去掉 " + gn + " 个卸载的包，剩 " + (pk.size() - gn) + " 个。\n\n" + sb.toString())
                                .setPositiveButton("知道了", null).show();
                        tplPage32();
                    }
                });
            }
        });
    }

    void tplApply32(final String nm, final boolean replace) {
        final ArrayList<String> pk = Tpl.of(nm);
        if (pk.isEmpty()) {
            toast("模板是空的");
            return;
        }
        if (replace) {
            int inj = 0;
            int rm = 0;
            for (int i = 0; i < apps.size(); i++) {
                String p = apps.get(i)[0];
                if (isMod(p) || !injGa(p)) {
                    continue;
                }
                inj++;
                if (!pk.contains(p)) {
                    rm++;
                }
            }
            if (rm > 0) {
                new AlertDialog.Builder(this).setTitle("确定替换？")
                        .setMessage("现在注入 " + inj + " 个，模板 " + pk.size() + " 个。\n\n会把不在模板里的 " + rm
                                + " 个取消注入。\n（套用后可在模板页点「撤销上次套用」退回）")
                        .setPositiveButton("替换", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int w) {
                                doTplApply32(nm, true, pk);
                            }
                        })
                        .setNegativeButton("取消", null).show();
                return;
            }
        }
        doTplApply32(nm, replace, pk);
    }

    void doTplApply32(final String nm, final boolean replace, final ArrayList<String> pk) {
        snap32();
        final String before0 = scopeCsv32();
        toast("正在套用，别退出");
        Perf.bg(new Runnable() {
            public void run() {
                int n = 0;
                int skip = 0;
                if (replace) {
                    for (int i = 0; i < apps.size(); i++) {
                        String p = apps.get(i)[0];
                        if (isMod(p) || !injGa(p)) {
                            continue;
                        }
                        if (!pk.contains(p)) {
                            setGa(p, false);
                            n++;
                        }
                    }
                }
                for (int i = 0; i < pk.size(); i++) {
                    String p = pk.get(i);
                    if (isMod(p)) {
                        continue;
                    }
                    if (!Bb.installed(p, 0)) {
                        skip++;
                        continue;
                    }
                    if (!injGa(p)) {
                        setGa(p, true);
                        n++;
                    }
                }
                final int nn = n;
                final int ss = skip;
                final String after0 = scopeCsv32();
                Hist32.rec("模板 " + nm + (replace ? "（替换）" : "（追加）"), before0, after0);
                h.post(new Runnable() {
                    public void run() {
                        Audit.log("模板：套用 " + nm + " → 辅助模块（" + (replace ? "替换" : "追加") + "，变更 " + nn + " 个）");
                        toast("已套用「" + nm + "」 · 变更 " + nn + " 个" + (ss > 0 ? " · 跳过未安装 " + ss + " 个" : "") + " · 重开应用生效");
                        render();
                    }
                });
            }
        });
    }

    boolean isMod(String p) {
        return "com.tyxy.ga".equals(p) || "com.tyxy.fx".equals(p) || "com.tyxy.tmod".equals(p);
    }

    void groupAdmin32() {
        final ArrayList<String> gs = Grp.list();
        if (gs.size() == 0) {
            toast("还没有分组，先回上一层「新建一个分组」");
            return;
        }
        String[] arr = new String[gs.size() + 1];
        for (int i = 0; i < gs.size(); i++) {
            arr[i] = gs.get(i) + " · " + Grp.count(gs.get(i)) + " 个";
        }
        arr[gs.size()] = "清理失效分组（不在容器里的应用）";
        new AlertDialog.Builder(this).setTitle("管理分组").setItems(arr, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (w == gs.size()) {
                    ArrayList<String> listed = new ArrayList<String>();
                    for (int i = 0; i < apps.size(); i++) {
                        listed.add(apps.get(i)[0]);
                    }
                    Grp.prune(listed);
                    toast("已清掉不在容器里的应用");
                    render();
                    return;
                }
                groupAct32(gs.get(w));
            }
        }).show();
    }

    void groupAct32(final String g) {
        final String[] items = new String[]{"只看这一组", "改名", "上移", "下移", "整组启动（把组里应用一起拉起）", "整组停止（把组里应用进程停掉）", "清空这一组（应用变未分组）", "删掉这一组", "取消"};
        new AlertDialog.Builder(this).setTitle(g + " · " + Grp.count(g) + " 个").setItems(items, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (w == 0) {
                    grpFilter = g;
                    Share.put("grp32", g);
                    render();
                    toast("只看：" + g);
                } else if (w == 1) {
                    final EditText ed = new EditText(K32.this);
                    ed.setText(g);
                    new AlertDialog.Builder(K32.this).setTitle("改成分组名").setView(ed)
                            .setPositiveButton("改好", new DialogInterface.OnClickListener() {
                                public void onClick(DialogInterface d2, int w2) {
                                    String n = ed.getText().toString().trim();
                                    if (n.length() == 0 || n.equals(g)) {
                                        return;
                                    }
                                    Grp.rename(g, n);
                                    if (g.equals(grpFilter)) {
                                        grpFilter = n;
                                        Share.put("grp32", n);
                                    }
                                    render();
                                    toast("已改成「" + n + "」");
                                }
                            }).setNegativeButton("取消", null).show();
                } else if (w == 2) {
                    Grp.move(g, -1);
                    render();
                } else if (w == 3) {
                    Grp.move(g, 1);
                    render();
                } else if (w == 4) {
                    groupLaunchAll32(g);
                } else if (w == 5) {
                    groupStopAll32(g);
                } else if (w == 6) {
                    int n = 0;
                    for (int i = 0; i < apps.size(); i++) {
                        if (g.equals(Grp.of(apps.get(i)[0]))) {
                            Grp.set(apps.get(i)[0], "");
                            n++;
                        }
                    }
                    toast("已清空 " + n + " 个");
                    render();
                } else if (w == 7) {
                    Grp.drop(g);
                    if (g.equals(grpFilter)) {
                        grpFilter = "";
                        Share.put("grp32", "");
                    }
                    toast("已删掉这一组");
                    render();
                }
            }
        }).show();
    }

    static boolean internalPkg(String p) {
        return p != null && (p.startsWith("com.tyxy.ga") || p.startsWith("com.tyxy.fx") || p.startsWith("com.tyxy.tmod"));
    }

    void groupLaunchAll32(final String g) {
        final ArrayList<String> members = Grp.members(g);
        if (members == null || members.isEmpty()) {
            toast("这一组是空的");
            return;
        }
        Perf.bg(new Runnable() {
            public void run() {
                java.util.LinkedHashSet<String> have = new java.util.LinkedHashSet<String>();
                for (int i = 0; i < apps.size(); i++) {
                    have.add(apps.get(i)[0]);
                }
                int ok = 0, miss = 0;
                int total = members.size();
                for (int i = 0; i < members.size(); i++) {
                    String p = members.get(i);
                    if (p == null || p.length() == 0 || internalPkg(p)) {
                        continue;
                    }
                    if (!have.contains(p)) {
                        miss++;
                        continue;
                    }
                    if (Bb.launch(p, 0)) {
                        ok++;
                    }
                    try {
                        Thread.sleep(280);
                    } catch (Throwable t) {
                    }
                }
                final int fOk = ok, fMiss = miss, fTotal = total;
                h.post(new Runnable() {
                    public void run() {
                        toast("启动 " + fOk + " / " + fTotal + (fMiss > 0 ? "，未在装 " + fMiss : ""));
                    }
                });
            }
        });
    }

    void groupStopAll32(final String g) {
        final ArrayList<String> members = Grp.members(g);
        if (members == null || members.isEmpty()) {
            toast("这一组是空的");
            return;
        }
        Perf.bg(new Runnable() {
            public void run() {
                java.util.LinkedHashSet<String> have = new java.util.LinkedHashSet<String>();
                for (int i = 0; i < apps.size(); i++) {
                    have.add(apps.get(i)[0]);
                }
                int ok = 0, miss = 0;
                int total = members.size();
                for (int i = 0; i < members.size(); i++) {
                    String p = members.get(i);
                    if (p == null || p.length() == 0 || internalPkg(p)) {
                        continue;
                    }
                    if (!have.contains(p)) {
                        miss++;
                        continue;
                    }
                    if (Bb.stop(p)) {
                        ok++;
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
        });
    }

    void restartInj() {
        int n = 0;
        for (int i = 0; i < apps.size(); i++) {
            String pk = apps.get(i)[0];
            if (!injGa(pk)) {
                continue;
            }
            if (Bb.stop(pk)) {
                n++;
            }
        }
        toast("停了 " + n + " 个已注入的应用 · 重新点开就会按最新作用域注入");
    }

    String human(long n) {
        if (n < 1024) {
            return n + " B";
        }
        if (n < 1024L * 1024L) {
            return (n / 1024L) + " KB";
        }
        if (n < 1024L * 1024L * 1024L) {
            return String.format(java.util.Locale.US, "%.1f MB", n / 1048576.0);
        }
        return String.format(java.util.Locale.US, "%.2f GB", n / 1073741824.0);
    }

    long dirSize(File f) {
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
            if (fs[i].isDirectory()) {
                n += dirSize(fs[i]);
            } else {
                n += fs[i].length();
            }
        }
        return n;
    }

    void appInfo(String pkg, String label) {
        StringBuilder sb = new StringBuilder();
        sb.append("包名：").append(pkg).append('\n');
        sb.append("本容器状态：").append(Bb.installed(pkg, 0) ? "已装" : "没装").append('\n');
        sb.append("注入作用域：").append(injGa(pkg) ? "已在（模块会进这个应用）" : "不在（不会出球）").append('\n');
        long apkSize = 0;
        long dataSize = 0;
        try {
            File base = new File(getFilesDir(), "box32");
            File[] us = base.listFiles();
            if (us != null) {
                for (int i = 0; i < us.length; i++) {
                    if (!us[i].isDirectory()) {
                        continue;
                    }
                    File ad = new File(us[i], "data/" + pkg);
                    dataSize += dirSize(ad);
                }
            }
            apkSize = dirSize(new File(base, "apk"));
        } catch (Throwable t) {
        }
        sb.append("数据大小：").append(dataSize <= 0 ? "还没跑过" : human(dataSize)).append('\n');
        sb.append("容器内容合计：").append(human(apkSize)).append("（所有应用共用）").append('\n');
        String own = "";
        try {
            File of = new File(new File(android.os.Environment.getExternalStorageDirectory(), "LizardBox"), "scope/" + pkg + ".txt");
            if (of.isFile()) {
                own = human(of.length());
            }
        } catch (Throwable t) {
        }
        sb.append("分组：").append(Grp.of(pkg).length() == 0 ? "未分组" : Grp.of(pkg)).append("\n");
        sb.append("在哪些模板里：").append(tplText32(pkg)).append('\n');
        sb.append("专属作用域文件：").append(own.length() == 0 ? "没有（跟总表走）" : "有（" + own + "，以它为准）").append('\n');
        sb.append("模块：");
        if ("com.tyxy.ga".equals(pkg)) {
            sb.append("辅助模块本体");
        } else if ("com.tyxy.fx".equals(pkg)) {
            sb.append("触控特效模块本体");
        } else if ("com.tyxy.tmod".equals(pkg)) {
            sb.append("翻译模块本体");
        } else {
            sb.append("普通应用").append(Bb.moduleEnabled(pkg) ? "（已开注入）" : "（未开注入）");
        }
        sb.append('\n');
        sb.append("\n这一页只管 32 位这一份：启动、重新启动、清数据、卸载都在上面菜单里。");
        sb.append("\n想换 64 位版本、多开、置顶、导出 APK、迁移空间，回「蜥蜴免root修改器」点同一个应用的菜单。");
        stateCard(label == null ? pkg : label, sb.toString());
    }

    String tplText32(String pkg) {
        ArrayList<String> ns = Tpl.names();
        StringBuilder sb = new StringBuilder();
        int n = 0;
        for (int i = 0; i < ns.size(); i++) {
            ArrayList<String> l = Tpl.of(ns.get(i));
            boolean hit = false;
            for (int j = 0; j < l.size(); j++) {
                String t = l.get(j);
                if (t.equals(pkg) || t.startsWith(pkg + "@")) {
                    hit = true;
                    break;
                }
            }
            if (hit) {
                if (n > 0) {
                    sb.append(" · ");
                }
                sb.append(ns.get(i));
                n++;
            }
        }
        if (n == 0) {
            return "不在任何模板里";
        }
        if (n > 4) {
            return "等 " + n + " 个";
        }
        return sb.toString();
    }

    String mvOf(String pkg) {
        try {
            int v = Bb.moduleVC(pkg);
            return v < 0 ? "-" : (v > 0 ? "v" + v : "已装");
        } catch (Throwable t) {
            return "-";
        }
    }

    void modState() {
        StringBuilder sb = new StringBuilder();
        sb.append("辅助模块：").append(Bb.installed("com.tyxy.ga", 0) ? "已装 " : "未装 ").append(mvOf("com.tyxy.ga")).append('\n');
        sb.append("特效模块：").append(Bb.installed("com.tyxy.fx", 0) ? "已装 " : "未装 ").append(mvOf("com.tyxy.fx")).append('\n');
        sb.append("翻译模块：").append(Bb.installed("com.tyxy.tmod", 0) ? "已装 " : "未装 ").append(mvOf("com.tyxy.tmod")).append('\n');
        sb.append("注入开关：辅助 ").append(Bb.moduleEnabled("com.tyxy.ga") ? "开" : "关")
                .append(" / 特效 ").append(Bb.moduleEnabled("com.tyxy.fx") ? "开" : "关")
                .append(" / 翻译 ").append(Bb.moduleEnabled("com.tyxy.tmod") ? "开" : "关").append('\n');
        if (instErr != null && instErr.length() > 0) {
            sb.append("上次安装异常：").append(instErr).append('\n');
        }
        File p = new File(getFilesDir(), "tyxy_fx.pack");
        sb.append("特效配置：").append(p.exists() ? "已写入" : "还没写").append('\n');
        stateCard("模块状态", sb.toString());
    }

    void reinMods() {
        new AlertDialog.Builder(this).setTitle("重装内置模块")
                .setMessage("三个模块会从本容器自带的包重新装一遍，覆盖现有的。装完关掉目标应用再打开就生效，不用退出容器。")
                .setNegativeButton("取消", null)
                .setPositiveButton("重装", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        doRein();
                    }
                }).show();
    }

    void doRein() {
        say("正在重装内置模块…");
        Perf.bg(new Runnable() {
            public void run() {
                final StringBuilder sb = new StringBuilder();
                instErr = "";
                String[][] mods = new String[][]{{"fz.apk", "com.tyxy.ga", "辅助"}, {"fx.apk", "com.tyxy.fx", "特效"}, {"tr.apk", "com.tyxy.tmod", "翻译"}};
                for (int i = 0; i < mods.length; i++) {
                    try {
                        File f = assetApk(mods[i][0]);
                        if (!f.exists() || f.length() < 1024) {
                            sb.append(mods[i][2]).append("：包缺失\n");
                            instErr = instErr + mods[i][0] + " 缺失 ";
                            continue;
                        }
                        String r = Bb.install(f, 0);
                        sb.append(mods[i][2]).append("：").append(r == null ? "无返回" : r).append('\n');
                        if (r == null || !r.startsWith("ok")) {
                            instErr = instErr + mods[i][1] + "(" + r + ") ";
                        }
                        Bb.module(f, mods[i][1]);
                    } catch (Throwable t) {
                        sb.append(mods[i][2]).append("：异常 ").append(t).append('\n');
                    }
                }
                h.post(new Runnable() {
                    public void run() {
                        try {
                            render();
                        } catch (Throwable t) {
                        }
                        say("32 位容器 · 模块已重装");
                        new AlertDialog.Builder(K32.this).setTitle("重装结果").setMessage(sb.toString()).setPositiveButton("知道了", null).show();
                    }
                });
            }
        });
    }

    void open64() {
        try {
            Intent it = getPackageManager().getLaunchIntentForPackage("top.niunaijun.blackboxa64");
            if (it == null) {
                toast("本机没装 64 位修改器");
                return;
            }
            it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(it);
        } catch (Throwable t) {
            toast("打不开 64 位修改器：" + t);
        }
    }

    void memOpt() {
        final ArrayList<String[]> li = Bb.installedApps(0);
        Perf.bg(new Runnable() {
            public void run() {
                int n = 0;
                for (int i = 0; i < li.size(); i++) {
                    if (Bb.stop(li.get(i)[0])) {
                        n++;
                    }
                }
                final int c = n;
                h.post(new Runnable() {
                    public void run() {
                        icoCache.clear();
                        iconViews.clear();
                        Perf.trim();
                        toast("已停掉 " + c + " 个实例，缓存已清");
                        refresh();
                    }
                });
            }
        });
    }

    void pickLocal() {
        ArrayList<String[]> list = new ArrayList<String[]>();
        final ArrayList<String> paths = new ArrayList<String>();
        try {
            android.content.pm.PackageManager pm = getPackageManager();
            java.util.List<android.content.pm.ApplicationInfo> all = pm.getInstalledApplications(0);
            for (int i = 0; i < all.size(); i++) {
                android.content.pm.ApplicationInfo ai = all.get(i);
                if (ai == null || ai.packageName == null) {
                    continue;
                }
                if (ai.packageName.equals(getPackageName()) || ai.packageName.startsWith("top.niunaijun.blackboxa")) {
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
                list.add(new String[]{lb, ai.packageName});
                paths.add(ai.sourceDir);
            }
        } catch (Throwable t) {
        }
        if (list.isEmpty()) {
            toast("读不到本机应用列表");
            return;
        }
        final String[] items = new String[list.size()];
        for (int i = 0; i < list.size(); i++) {
            items[i] = list.get(i)[0] + "　" + list.get(i)[1];
        }
        new AlertDialog.Builder(this).setTitle("从本机装（只装 32 位的）").setItems(items, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                installFromPath(paths.get(w));
            }
        }).show();
    }

    boolean has64(File f) {
        java.util.zip.ZipFile z = null;
        try {
            z = new java.util.zip.ZipFile(f);
            java.util.Enumeration<? extends java.util.zip.ZipEntry> en = z.entries();
            while (en.hasMoreElements()) {
                if (en.nextElement().getName().startsWith("lib/arm64")) {
                    return true;
                }
            }
        } catch (Throwable t) {
        } finally {
            try {
                if (z != null) {
                    z.close();
                }
            } catch (Throwable t) {
            }
        }
        return false;
    }

    void say(String s) {
        if (headSub != null) {
            headSub.setText(s);
        }
    }

    Drawable modIcon(String asset, String pkg) {
        try {
            Drawable d = Bb.iconOf(this, pkg);
            if (d != null) {
                return d;
            }
        } catch (Throwable t) {
        }
        try {
            File f = assetApk(asset);
            android.content.pm.PackageInfo pi = getPackageManager().getPackageArchiveInfo(f.getAbsolutePath(), 0);
            if (pi != null && pi.applicationInfo != null) {
                pi.applicationInfo.sourceDir = f.getAbsolutePath();
                pi.applicationInfo.publicSourceDir = f.getAbsolutePath();
                return pi.applicationInfo.loadIcon(getPackageManager());
            }
        } catch (Throwable t) {
        }
        return null;
    }

    void modsStrip() {
        String[][] mods = new String[][]{{"com.tyxy.ga", "辅助", "田园蜥蜴辅助", "fz.apk"},
                {"com.tyxy.fx", "特效", "田园蜥蜴触控特效", "fx.apk"},
                {"com.tyxy.tmod", "翻译", "田园蜥蜴翻译模块", "tr.apk"}};
        LinearLayout entry = new LinearLayout(this);
        entry.setOrientation(LinearLayout.HORIZONTAL);
        entry.setGravity(Gravity.CENTER_VERTICAL);
        entry.setPadding(dp(12), dp(12), dp(12), dp(12));
        entry.setBackground(grad(0xFF14261E, 0xFF101C17, 14));
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(-1, -2);
        elp.setMargins(0, 0, 0, dp(8));
        entry.setLayoutParams(elp);
        LinearLayout ec = new LinearLayout(this);
        ec.setOrientation(LinearLayout.VERTICAL);
        ec.addView(text("内置模块", TXT, 14));
        ec.addView(text("辅助 · 特效 · 翻译 · 各自开关、作用域、重装", SUB, 10));
        entry.addView(ec, new LinearLayout.LayoutParams(0, -2, 1f));
        entry.addView(text("进入 ›", AC, 12));
        entry.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                new Set32(K32.this).show(4);
            }
        });
        body.addView(entry);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < mods.length; i++) {
            final String pkg = mods[i][0];
            final String label = mods[i][1];
            final String full = mods[i][2];
            LinearLayout card = new LinearLayout(this);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(dp(9), dp(9), dp(9), dp(9));
            GradientDrawable g = grad(0xFF14261E, 0xFF101C17, 14);
            g.setStroke(dp(1), 0x4D7FE6C4);
            card.setBackground(g);
            ImageView iv = new ImageView(this);
            Drawable d = modIcon(mods[i][3], pkg);
            if (d != null) {
                iv.setImageDrawable(d);
            } else {
                iv.setBackground(round(0x337FE6C4, 10));
            }
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(30), dp(30));
            ilp.setMargins(0, 0, dp(8), 0);
            card.addView(iv, ilp);
            LinearLayout tc = new LinearLayout(this);
            tc.setOrientation(LinearLayout.VERTICAL);
            TextView nm = text(label, TXT, 11);
            nm.setSingleLine(true);
            tc.addView(nm);
            boolean inst = Bb.installed(pkg, 0);
            boolean en = Bb.moduleEnabled(pkg);
            tc.addView(text(inst ? (en ? "已装·注入开" : "已装·注入关") : "未装", inst ? (en ? AC : 0xFFFFC46B) : 0xFF9ECDC0, 9));
            card.addView(tc);
            card.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (!Bb.installed(pkg, 0)) {
                        toast(full + " 还没装进 32 容器，点「立即刷新」会自动装");
                        return;
                    }
                    if (!Bb.launch(pkg, 0)) {
                        toast("模块界面起不来，可以先在主应用的设置里改");
                    }
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            lp.setMargins(i == 0 ? 0 : dp(8), 0, 0, 0);
            row.addView(card, lp);
        }
        body.addView(text("内置模块 辅助 / 特效 / 翻译 · 点一下打开它的设置页", SUB, 10));
        body.addView(row);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.setMargins(0, 0, 0, dp(6));
        body.addView(new View(this), sp);
    }

    int missGa() {
        int n = 0;
        for (int i = 0; i < apps.size(); i++) {
            if (!injGa(apps.get(i)[0])) {
                n++;
            }
        }
        return n;
    }

    String setGaAll() {
        try {
            File lb = Share.dir();
            File xf = new File(lb, "xp_scope.txt");
            String txt = xf.isFile() ? readAll(xf) : "";
            String[] lines = txt.length() == 0 ? new String[0] : txt.split("\n");
            StringBuilder out = new StringBuilder();
            boolean wrote = false;
            for (int i = 0; i < lines.length; i++) {
                String t = lines[i].trim();
                int p = t.indexOf('=');
                if (p > 0 && t.substring(0, p).trim().equals("com.tyxy.ga")) {
                    out.append("com.tyxy.ga=*").append('\n');
                    wrote = true;
                } else if (t.length() > 0) {
                    out.append(t).append('\n');
                }
            }
            if (!wrote) {
                out.append("com.tyxy.ga=*").append('\n');
            }
            File sd = new File(lb, "scope");
            File[] fs = sd.listFiles();
            if (fs != null) {
                for (int i = 0; i < fs.length; i++) {
                    String nm = fs[i].getName();
                    if (!nm.endsWith(".txt")) {
                        continue;
                    }
                    String pk = nm.substring(0, nm.length() - 4);
                    String tx = readAll(fs[i]);
                    if (tx.indexOf("com.tyxy.ga") < 0) {
                        Io.append(fs[i], Io.u8("com.tyxy.ga\n"));
                    }
                    scOwn.put(pk, "1");
                }
            }
            Io.writeAtomic(xf, Io.u8(out.toString()));
            loadScopeCache();
            return "已全部勾上 · 重开应用生效";
        } catch (Throwable t) {
            return "补全失败：" + t;
        }
    }

    void render() {
        body.removeAllViews();
        iconViews.clear();
        modsStrip();
        recentStrip();
        final int miss = missGa();
        if (miss > 0 && apps.size() > 0) {
            LinearLayout warn = new LinearLayout(this);
            warn.setGravity(Gravity.CENTER_VERTICAL);
            warn.setPadding(dp(12), dp(8), dp(10), dp(8));
            warn.setBackground(grad(CARD, 0xFF101318, 13));
            LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(-1, -2);
            wlp.setMargins(0, dp(3), 0, dp(7));
            warn.setLayoutParams(wlp);
            warn.addView(text("有 " + miss + " 个应用没进注入作用域，那些不会出球", TXT, 11),
                    new LinearLayout.LayoutParams(0, -2, 1f));
            Button fix = chip("全部勾上", true);
            fix.setTextSize(10);
            fix.setLayoutParams(new LinearLayout.LayoutParams(dp(78), dp(32)));
            fix.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    toast(setGaAll());
                    refresh();
                }
            });
            warn.addView(fix);
            body.addView(warn);
        }
        if (apps.size() == 0) {
            LinearLayout empty = new LinearLayout(this);
            empty.setOrientation(LinearLayout.VERTICAL);
            empty.setPadding(dp(18), dp(26), dp(18), dp(26));
            empty.setBackground(grad(0xFF10201A, 0xFF0C1713, 18));
            empty.addView(text("这里还没有应用", TXT, 15));
            TextView d = text("在 64 位「蜥蜴免root修改器」里点一个 32 位应用，它会自动送到这里安装并打开；也可以点下面「＋ 装 32 位 APK」自己选。", SUB, 12);
            d.setLineSpacing(dp(3), 1.2f);
            empty.addView(d);
            body.addView(empty);
            return;
        }
        if (searchWrap != null) {
            boolean showSearch = apps.size() > 3;
            searchWrap.setVisibility(showSearch ? View.VISIBLE : View.GONE);
            if (se32 != null && !q32.equals(se32.getText() == null ? "" : se32.getText().toString().trim())) {
                se32.setText(q32);
                try {
                    se32.setSelection(q32.length());
                } catch (Throwable tS) {
                }
            }
        }
        int shown = 0;
        ArrayList<String[]> vis = new ArrayList<String[]>();
        for (int i = 0; i < apps.size(); i++) {
            String pk = apps.get(i)[0];
            String lb0 = apps.get(i)[1];
            String name0 = lb0 == null || lb0.length() == 0 ? pk : lb0;
            if (q32.length() > 0) {
                String qq = q32.startsWith("#") ? q32.substring(1) : q32;
                if (qq.length() == 0) {
                    continue;
                }
                boolean pkOnly = q32.startsWith("#");
                String ql = qq.toLowerCase();
                if (!pk.toLowerCase().contains(ql) && (pkOnly || !name0.toLowerCase().contains(ql))) {
                    continue;
                }
            }
            if (onlyInj && !injGa(pk)) {
                continue;
            }
            if (!grpOk(pk)) {
                continue;
            }
            vis.add(apps.get(i));
        }
        shown = vis.size();
        if (sortMode == 0 || sortMode == 1) {
            java.util.Collections.sort(vis, new java.util.Comparator<String[]>() {
                public int compare(String[] a, String[] b) {
                    String x = a[1] == null || a[1].length() == 0 ? a[0] : a[1];
                    String y = b[1] == null || b[1].length() == 0 ? b[0] : b[1];
                    int c = x.compareToIgnoreCase(y);
                    return sortMode == 1 ? -c : c;
                }
            });
        } else if (sortMode == 2) {
            java.util.Collections.sort(vis, new java.util.Comparator<String[]>() {
                public int compare(String[] a, String[] b) {
                    boolean ia = injGa(a[0]);
                    boolean ib = injGa(b[0]);
                    if (ia != ib) {
                        return ia ? -1 : 1;
                    }
                    String x = a[1] == null || a[1].length() == 0 ? a[0] : a[1];
                    String y = b[1] == null || b[1].length() == 0 ? b[0] : b[1];
                    return x.compareToIgnoreCase(y);
                }
            });
        }
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        TextView cnt = text("已装 " + apps.size() + " 个" + (q32.length() > 0 ? " · 命中 " + shown : "")
                + " · 点一下启动，长按有菜单", SUB, 11);
        bar.addView(cnt, new LinearLayout.LayoutParams(0, -2, 1f));
        Button srt = chip(sortMode == 0 ? "名称 A-Z" : (sortMode == 1 ? "名称 Z-A" : (sortMode == 2 ? "已注入优先" : "默认")), false);
        srt.setTextSize(10);
        srt.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                sortMode = (sortMode + 1) % 4;
                render();
            }
        });
        bar.addView(srt, new LinearLayout.LayoutParams(dp(86), dp(30)));
        Button flt = chip(onlyInj ? "只看注入" : "看全部", onlyInj);
        flt.setTextSize(10);
        flt.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                onlyInj = !onlyInj;
                render();
            }
        });
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(dp(74), dp(30));
        flp.setMargins(dp(6), 0, 0, 0);
        bar.addView(flt, flp);
        Button bm = chip(bmode ? "退出批量" : "批量", bmode);
        bm.setTextSize(10);
        bm.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                bmode = !bmode;
                if (!bmode) {
                    bpick.clear();
                }
                render();
            }
        });
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(72), dp(30));
        blp.setMargins(dp(6), 0, 0, 0);
        bar.addView(bm, blp);
        body.addView(bar);
        groupStrip();
        if (q32.length() == 0) {
            histStrip32();
        }
        if (bmode) {
            batchBar();
        }
        if (shown == 0) {
            body.addView(text(grpFilter.length() > 0 && q32.length() == 0
                    ? "这一组里没有应用，点上面分组条的「全部」回来看所有应用。"
                    : (onlyInj ? "现在只显示已注入的应用，切回「看全部」能看到其它。" : "没有匹配「" + q32 + "」的应用，点上面的「×」清掉搜索词。"), SUB, 11));
            return;
        }
        String capK = q32 + "|" + onlyInj + "|" + sortMode + "|" + bmode + "|" + grpFilter;
        if (!capK.equals(capKey)) {
            capKey = capK;
            renderCap = 16;
        }
        int lim = Math.min(vis.size(), renderCap);
        for (int i = 0; i < lim; i++) {
            final String pkg = vis.get(i)[0];
            String lb = vis.get(i)[1];
            final String label = lb == null || lb.length() == 0 ? pkg : lb;
            LinearLayout card = new LinearLayout(this);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(dp(12), dp(12), dp(12), dp(12));
            card.setBackground(grad(CARD, 0xFF121E1A, 16));
            final TextView[] ckRef = new TextView[1];
            if (bmode) {
                TextView ck = text(bpick.contains(pkg) ? "✓" : "○", bpick.contains(pkg) ? AC : SUB, 16);
                ck.setGravity(Gravity.CENTER);
                LinearLayout.LayoutParams klp = new LinearLayout.LayoutParams(dp(26), dp(26));
                klp.setMargins(0, 0, dp(7), 0);
                card.addView(ck, klp);
                ckRef[0] = ck;
            }
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            Drawable d = icoCache.get(pkg);
            if (d != null) {
                iv.setImageDrawable(d);
            } else {
                iv.setBackground(round(0x1AFFFFFF, 12));
                iconViews.put(pkg, iv);
            }
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(44), dp(44));
            ilp.setMargins(0, 0, dp(12), 0);
            card.addView(iv, ilp);
            LinearLayout tc = new LinearLayout(this);
            tc.setOrientation(LinearLayout.VERTICAL);
            tc.addView(text(label, TXT, 14));
            LinearLayout sub = new LinearLayout(this);
            sub.setGravity(Gravity.CENTER_VERTICAL);
            sub.addView(text(pkg, SUB, 10));
            if (injGa(pkg)) {
                TextView tg = text("已注入", AC, 9);
                tg.setPadding(dp(5), 0, dp(5), 0);
                tg.setBackground(round(0x1A00E08A, 5));
                LinearLayout.LayoutParams tgl = new LinearLayout.LayoutParams(-2, -2);
                tgl.setMargins(dp(6), 0, 0, 0);
                sub.addView(tg, tgl);
            }
            tc.addView(sub);
            card.addView(tc, new LinearLayout.LayoutParams(0, -2, 1f));
            Button go = chip("启动", true);
            go.setLayoutParams(new LinearLayout.LayoutParams(dp(64), dp(36)));
            go.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    launchApp(pkg, label);
                }
            });
            if (bmode) {
                go.setVisibility(View.GONE);
            }
            card.addView(go);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
            clp.setMargins(0, 0, 0, dp(8));
            card.setLayoutParams(clp);
            card.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (bmode) {
                        togglePick(pkg, ckRef[0]);
                        return;
                    }
                    launchApp(pkg, label);
                }
            });
            card.setOnLongClickListener(new View.OnLongClickListener() {
                public boolean onLongClick(View v) {
                    menu(pkg, label);
                    return true;
                }
            });
            body.addView(card);
        }
        if (vis.size() > lim) {
            Button more = chip("再显示 " + Math.min(16, vis.size() - lim) + " 个（还有 " + (vis.size() - lim) + " 个）", false);
            more.setTextSize(11);
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(-1, dp(36));
            mlp.setMargins(0, dp(2), 0, dp(4));
            more.setLayoutParams(mlp);
            more.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    renderCap += 16;
                    render();
                }
            });
            body.addView(more);
        }
        body.addView(text("32 位容器只跑 32 位应用；64 位应用请用 64 位修改器。两个容器都内置同一套模块。", SUB, 10));
    }

    void restartApp(final String pkg, final String label) {
        toast("正在重启 " + label + "…");
        Perf.bg(new Runnable() {
            public void run() {
                boolean sent = false;
                try {
                    sent = Bb.stop(pkg);
                } catch (Throwable t) {
                }
                try {
                    Thread.sleep(sent ? 750 : 200);
                } catch (Throwable t) {
                }
                try {
                    Bb.stop(pkg);
                } catch (Throwable t) {
                }
                try {
                    Thread.sleep(300);
                } catch (Throwable t) {
                }
                h.post(new Runnable() {
                    public void run() {
                        launchApp(pkg, label);
                    }
                });
            }
        }, "tyxy-restart32");
    }

    String setGa(String pkg, boolean on) {
        try {
            File lb = Share.dir();
            File own = new File(new File(lb, "scope"), pkg.replace('/', '_') + ".txt");
            if (own.isFile()) {
                ArrayList<String> ls = new ArrayList<String>();
                String before = "";
                String[] raw = readAll(own).split("\n");
                for (int i = 0; i < raw.length; i++) {
                    String t = raw[i].trim();
                    if (t.length() > 0 && !t.startsWith("#") && !t.equals("com.tyxy.ga")) {
                        ls.add(t);
                    }
                }
                StringBuilder bf = new StringBuilder();
                for (int i = 0; i < ls.size(); i++) {
                    if (i > 0) {
                        bf.append(',');
                    }
                    bf.append(ls.get(i));
                }
                before = bf.toString();
                if (on) {
                    ls.add("com.tyxy.ga");
                }
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < ls.size(); i++) {
                    sb.append(ls.get(i)).append('\n');
                }
                Io.writeAtomic(own, Io.u8(sb.toString()));
                boolean ok = own.exists();
                scOwn.put(pkg, on ? "1" : "0");
                try {
                    StringBuilder af = new StringBuilder();
                for (int i = 0; i < ls.size(); i++) {
                    if (i > 0) {
                        af.append(',');
                    }
                    af.append(ls.get(i));
                }
                Hist32.rec("专属文件：" + pkg + (on ? " 加上 辅助" : " 去掉 辅助"), before, af.toString());
                } catch (Throwable h) {
                }
                return ok ? (on ? "已加进注入作用域 · 重开应用生效" : "已移出注入作用域 · 重开应用生效") : "写入失败，检查存储权限";
            }
            File xf = new File(lb, "xp_scope.txt");
            String txt = xf.isFile() ? readAll(xf) : "";
            String[] lines = txt.length() == 0 ? new String[0] : txt.split("\n");
            java.util.LinkedHashSet<String> set = new java.util.LinkedHashSet<String>();
            boolean had = false;
            for (int i = 0; i < lines.length; i++) {
                String t = lines[i].trim();
                if (t.length() == 0) {
                    continue;
                }
                int p = t.indexOf('=');
                if (p > 0 && t.substring(0, p).trim().equals("com.tyxy.ga")) {
                    had = true;
                    String v = t.substring(p + 1).trim();
                    if (!"*".equals(v) && !"none".equals(v) && v.length() > 0) {
                        String[] it = v.split(",");
                        for (int j = 0; j < it.length; j++) {
                            String one = it[j].trim();
                            int q = one.indexOf('@');
                            if (q > 0) {
                                one = one.substring(0, q);
                            }
                            if (one.length() > 0) {
                                set.add(one);
                            }
                        }
                    }
                }
            }
            if (on) {
                set.add(pkg);
            } else {
                if ("all".equals(scMode) || scMode.length() == 0) {
                    set.clear();
                    for (int i = 0; i < apps.size(); i++) {
                        set.add(apps.get(i)[0]);
                    }
                }
                set.remove(pkg);
            }
            StringBuilder val = new StringBuilder();
            int c = 0;
            for (java.util.Iterator<String> it = set.iterator(); it.hasNext(); ) {
                if (c++ > 0) {
                    val.append(',');
                }
                val.append(it.next());
            }
            StringBuilder out = new StringBuilder();
            boolean wrote = false;
            for (int i = 0; i < lines.length; i++) {
                String t = lines[i].trim();
                int p = t.indexOf('=');
                if (p > 0 && t.substring(0, p).trim().equals("com.tyxy.ga")) {
                    out.append("com.tyxy.ga=").append(val.length() == 0 ? "none" : val.toString()).append('\n');
                    wrote = true;
                } else if (t.length() > 0) {
                    out.append(t).append('\n');
                }
            }
            if (!wrote || !had) {
                out.append("com.tyxy.ga=").append(val.length() == 0 ? "none" : val.toString()).append('\n');
            }
            Io.writeAtomic(xf, Io.u8(out.toString()));
            loadScopeCache();
            return on ? "已加进注入作用域 · 重开应用生效" : "已移出注入作用域 · 重开应用生效";
        } catch (Throwable t) {
            return "改作用域失败：" + t;
        }
    }

    void togglePick(String pkg, TextView ck) {
        boolean on = !bpick.remove(pkg);
        if (on) {
            bpick.add(pkg);
        }
        if (ck != null) {
            ck.setText(on ? "✓" : "○");
            ck.setTextColor(on ? AC : SUB);
        }
        if (bcnt != null) {
            bcnt.setText("已选 " + bpick.size() + " 个");
        }
    }

    void batchBar() {
        LinearLayout w = new LinearLayout(this);
        w.setOrientation(LinearLayout.VERTICAL);
        w.setPadding(dp(12), dp(10), dp(12), dp(10));
        w.setBackground(grad(0xFF10201A, 0xFF0C1713, 14));
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(-1, -2);
        wlp.setMargins(0, dp(2), 0, dp(7));
        w.setLayoutParams(wlp);
        LinearLayout r1 = new LinearLayout(this);
        r1.setGravity(Gravity.CENTER_VERTICAL);
        bcnt = text("已选 " + bpick.size() + " 个", TXT, 12);
        r1.addView(bcnt, new LinearLayout.LayoutParams(0, -2, 1f));
        Button all = chip("全选当前", false);
        all.setTextSize(10);
        all.setLayoutParams(new LinearLayout.LayoutParams(dp(74), dp(30)));
        all.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                for (int i = 0; i < apps.size(); i++) {
                    String pk = apps.get(i)[0];
                    if (onlyInj && !injGa(pk)) {
                        continue;
                    }
                    if (!grpOk(pk)) {
                        continue;
                    }
                    if (q32.length() > 0) {
                        String qq = q32.startsWith("#") ? q32.substring(1) : q32;
                        String lb = apps.get(i)[1] == null ? "" : apps.get(i)[1];
                        String ql = qq.toLowerCase();
                        if (!pk.toLowerCase().contains(ql) && (q32.startsWith("#") || !lb.toLowerCase().contains(ql))) {
                            continue;
                        }
                    }
                    bpick.add(pk);
                }
                render();
            }
        });
        r1.addView(all);
        Button cl = chip("清空", false);
        cl.setTextSize(10);
        LinearLayout.LayoutParams cllp = new LinearLayout.LayoutParams(dp(60), dp(30));
        cllp.setMargins(dp(6), 0, 0, 0);
        cl.setLayoutParams(cllp);
        cl.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                bpick.clear();
                render();
            }
        });
        r1.addView(cl);
        w.addView(r1);
        LinearLayout r2 = new LinearLayout(this);
        r2.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams r2lp = new LinearLayout.LayoutParams(-1, -2);
        r2lp.setMargins(0, dp(8), 0, 0);
        r2.setLayoutParams(r2lp);
        Button b1 = chip("勾作用域", true);
        b1.setTextSize(10);
        b1.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                batchDo(1);
            }
        });
        r2.addView(b1, new LinearLayout.LayoutParams(0, dp(34), 1f));
        Button b2 = chip("撤作用域", false);
        b2.setTextSize(10);
        b2.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                batchDo(2);
            }
        });
        r2.addView(b2, new LinearLayout.LayoutParams(0, dp(34), 1f));
        Button b3 = chip("停止", false);
        b3.setTextSize(10);
        b3.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                batchDo(3);
            }
        });
        r2.addView(b3, new LinearLayout.LayoutParams(0, dp(34), 1f));
        Button b4 = chip("卸载", false);
        b4.setTextSize(10);
        b4.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                batchDo(4);
            }
        });
        r2.addView(b4, new LinearLayout.LayoutParams(0, dp(34), 1f));
        w.addView(r2);
        body.addView(w);
    }

    void batchDo(int what) {
        if (bpick.size() == 0) {
            toast("先勾几个应用");
            return;
        }
        ArrayList<String> list = new ArrayList<String>(bpick);
        int n = 0;
        int ok = 0;
        for (int i = 0; i < list.size(); i++) {
            String pk = list.get(i);
            n++;
            try {
                if (what == 1) {
                    if (setGa(pk, true).startsWith("已")) {
                        ok++;
                    }
                } else if (what == 2) {
                    if (setGa(pk, false).startsWith("已")) {
                        ok++;
                    }
                } else if (what == 3) {
                    if (Bb.stop(pk)) {
                        ok++;
                    }
                } else if (what == 4) {
                    if (Bb.uninstall(pk, 0)) {
                        ok++;
                    }
                }
            } catch (Throwable t) {
            }
        }
        String nm = what == 1 ? "勾作用域" : (what == 2 ? "撤作用域" : (what == 3 ? "停止" : "卸载"));
        toast(nm + "：" + ok + " / " + n + " 个成功");
        bpick.clear();
        if (what == 4) {
            refresh();
        } else {
            render();
        }
    }

    void scopeDetail(final String pkg, String label) {
        StringBuilder sb = new StringBuilder();
        sb.append("应用：").append(pkg).append('\n');
        sb.append("判定：").append(injGa(pkg) ? "已在注入作用域（模块会进这个应用）" : "不在注入作用域（模块不会进）").append('\n');
        String all = "";
        try {
            all = Share.get("xp_scope.txt", "");
        } catch (Throwable t) {
        }
        sb.append("总表：");
        if (all == null || all.trim().length() == 0) {
            sb.append("空（等于全放行）");
        } else {
            boolean hit = false;
            String[] ls = all.split("\n");
            for (int i = 0; i < ls.length; i++) {
                String line = ls[i].trim();
                int k = line.indexOf('=');
                if (k <= 0) {
                    continue;
                }
                String val = line.substring(k + 1).trim();
                if ("*".equals(val)) {
                    hit = true;
                    continue;
                }
                String[] its = val.split(",");
                for (int j = 0; j < its.length; j++) {
                    String it = its[j].trim();
                    int at = it.indexOf('@');
                    if (at > 0) {
                        it = it.substring(0, at);
                    }
                    if (it.equals(pkg)) {
                        hit = true;
                    }
                }
            }
            sb.append(hit ? "含本应用" : "不含本应用");
        }
        sb.append('\n');
        File sf = new File(new File(android.os.Environment.getExternalStorageDirectory(), "LizardBox"), "scope/" + pkg + ".txt");
        sb.append("专属文件：").append(sf.isFile() ? "有（以它为准）" : "没有").append('\n');
        if (sf.isFile()) {
            try {
                String txt = Io.readTextAll(sf, 4096).trim();
                sb.append("内容：").append(txt.length() == 0 ? "（空）" : txt).append('\n');
            } catch (Throwable t) {
            }
        }
        sb.append("提示：专属文件存在时只看它，总表对它无效。要恢复按总表走，先删这个专属文件。");
        final String txt = sb.toString();
        new AlertDialog.Builder(this).setTitle(label + " · 作用域")
                .setMessage(txt)
                .setPositiveButton("复制", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        try {
                            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                            cm.setPrimaryClip(ClipData.newPlainText("scope", txt));
                            toast("已复制");
                        } catch (Throwable t) {
                            toast("复制失败");
                        }
                    }
                })
                .setNegativeButton("关闭", null)
                .show();
    }

    void menu(final String pkg, final String label) {
        final String[] items = new String[]{"启动", "重新启动", "停止", injGa(pkg) ? "移出注入作用域" : "加进注入作用域",
                "作用域明细", "诊断单", "设分组", "数据管理", "卸载", "复制包名", "应用信息"};
        new AlertDialog.Builder(this).setTitle(label).setItems(items, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                String pick = (w >= 0 && w < items.length) ? items[w] : "";
                if ("启动".equals(pick)) {
                    launchApp(pkg, label);
                } else if ("重新启动".equals(pick)) {
                    restartApp(pkg, label);
                } else if ("停止".equals(pick)) {
                    toast(Bb.stop(pkg) ? "已停止" : "停止失败，可能没在跑");
                } else if ("加进注入作用域".equals(pick) || "移出注入作用域".equals(pick)) {
                    boolean on = !injGa(pkg);
                    String r = setGa(pkg, on);
                    toast(r);
                    if (r.startsWith("已")) {
                        render();
                    }
                } else if ("作用域明细".equals(pick)) {
                    scopeDetail(pkg, label);
                } else if ("诊断单".equals(pick)) {
                    diagOne32(pkg, label);
                } else if ("设分组".equals(pick)) {
                    groupPick(pkg, label);
                } else if ("数据管理".equals(pick)) {
                    dataMenu(pkg, label);
                } else if ("卸载".equals(pick)) {
                    if (Bb.uninstall(pkg, 0)) {
                        toast("已卸载");
                        refresh();
                    } else {
                        toast("卸载失败");
                    }
                } else if ("复制包名".equals(pick)) {
                    try {
                        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                        cm.setPrimaryClip(ClipData.newPlainText("pkg", pkg));
                        toast("已复制");
                    } catch (Throwable t) {
                        toast("复制失败");
                    }
                } else {
                    appInfo(pkg, label);
                }
            }
        }).show();
    }

    File dataDir(String pkg) {
        return new File(new File(getFilesDir().getParentFile(), "blackbox/data/user/0"), pkg);
    }

    long du(File f) {
        if (f == null || !f.exists()) {
            return 0;
        }
        if (f.isFile()) {
            return f.length();
        }
        long n = 0;
        File[] fs = f.listFiles();
        if (fs != null) {
            for (int i = 0; i < fs.length; i++) {
                n += du(fs[i]);
            }
        }
        return n;
    }

    String sz(long b) {
        if (b < 1024L) {
            return b + " B";
        }
        if (b < 1048576L) {
            return String.format(java.util.Locale.US, "%.1f KB", b / 1024.0);
        }
        if (b < 1073741824L) {
            return String.format(java.util.Locale.US, "%.1f MB", b / 1048576.0);
        }
        return String.format(java.util.Locale.US, "%.2f GB", b / 1073741824.0);
    }

    File bkDir() {
        File d = new File(Share.dir(), "backup32");
        if (!d.exists()) {
            d.mkdirs();
        }
        return d;
    }

    java.util.ArrayList<File> backups(final String pkg) {
        java.util.ArrayList<File> r = new java.util.ArrayList<File>();
        File[] fs = bkDir().listFiles();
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

    String ts() {
        return new java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US).format(new java.util.Date());
    }

    String bkTxt(File f) {
        String n = f.getName();
        int k = n.indexOf('-');
        String t = k > 0 && n.length() > k + 16 ? n.substring(k + 1, k + 16) : n;
        if (t.length() == 15) {
            t = t.substring(0, 8) + " " + t.substring(9, 11) + ":" + t.substring(11, 13);
        }
        return t + " · " + sz(f.length());
    }

    void dataMenu(final String pkg, final String label) {
        long z = du(dataDir(pkg));
        final String[] items = new String[]{"查看数据大小", "现在备份一份", "恢复备份", "清空数据"};
        new AlertDialog.Builder(this).setTitle(label == null ? pkg : label)
                .setItems(items, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        if (w == 0) {
                            File f = dataDir(pkg);
                            long z2 = du(f);
                            stateCard((label == null ? pkg : label) + " 的数据",
                                    "占用：" + (z2 > 0 ? sz(z2) : "还没有数据目录") + "\n位置：" + f.getAbsolutePath()
                                            + "\n备份：" + backups(pkg).size() + " 份（LizardBox/backup32）"
                                            + "\n\n备份是可带走的 zip，换机或改坏了能用「恢复备份」盖回来。");
                        } else if (w == 1) {
                            doBackup(pkg, label);
                        } else if (w == 2) {
                            restoreMenu(pkg, label);
                        } else {
                            final String lb = label == null ? pkg : label;
                            new AlertDialog.Builder(K32.this).setTitle("清空 " + lb + " 的数据")
                                    .setMessage("删掉这个应用在本容器里的全部数据，应用本身还在。建议先备份一份。")
                                    .setPositiveButton("清空", new DialogInterface.OnClickListener() {
                                        public void onClick(DialogInterface d2, int w2) {
                                            toast(wipe(pkg) ? "已清空数据" : "清空失败");
                                        }
                                    }).setNegativeButton("取消", null).show();
                        }
                    }
                }).show();
    }

    void doBackup(final String pkg, final String label) {
        final File src = dataDir(pkg);
        if (!src.exists() || du(src) <= 0) {
            toast("还没有数据可备份，先启动一次这个应用");
            return;
        }
        toast("正在备份，别退出");
        Perf.bg(new Runnable() {
            public void run() {
                String msg;
                File out = null;
                java.util.zip.ZipOutputStream z = null;
                try {
                    out = new File(bkDir(), pkg + "-" + ts() + ".zip");
                    z = new java.util.zip.ZipOutputStream(
                            new java.io.BufferedOutputStream(new FileOutputStream(out)));
                    int n = zp(src, src, z);
                    msg = "已备份 " + n + " 个文件 · " + sz(out.length()) + "\n" + out.getAbsolutePath();
                } catch (Throwable t) {
                    msg = "备份失败：" + t;
                } finally {
                    Io.close(z);
                }
                final String m = msg;
                final File of = out;
                h.post(new Runnable() {
                    public void run() {
                        new AlertDialog.Builder(K32.this).setTitle("备份结果").setMessage(m)
                                .setPositiveButton("知道了", null)
                                .setNeutralButton("分享", new DialogInterface.OnClickListener() {
                                    public void onClick(DialogInterface d, int w) {
                                        if (of != null) {
                                            shareFile(of, "备份文件");
                                        }
                                    }
                                }).show();
                    }
                });
            }
        });
    }

    int zp(File root, File f, java.util.zip.ZipOutputStream z) throws Exception {
        if (f.isDirectory()) {
            int n = 0;
            File[] fs = f.listFiles();
            if (fs != null) {
                for (int i = 0; i < fs.length; i++) {
                    n += zp(root, fs[i], z);
                }
            }
            return n;
        }
        String name = f.getAbsolutePath().substring(root.getAbsolutePath().length() + 1);
        z.putNextEntry(new java.util.zip.ZipEntry(name));
        java.io.FileInputStream in = null;
        try {
            in = new java.io.FileInputStream(f);
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) {
                z.write(buf, 0, n);
            }
        } finally {
            Io.close(in);
            z.closeEntry();
        }
        return 1;
    }

    void restoreMenu(final String pkg, final String label) {
        final java.util.ArrayList<File> bs = backups(pkg);
        if (bs.size() == 0) {
            toast("还没有备份，先点「现在备份一份」");
            return;
        }
        String[] nm = new String[bs.size()];
        for (int i = 0; i < bs.size(); i++) {
            nm[i] = bkTxt(bs.get(i));
        }
        new AlertDialog.Builder(this).setTitle("选一份备份").setItems(nm, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                final File f = bs.get(w);
                new AlertDialog.Builder(K32.this).setTitle("恢复 " + (label == null ? pkg : label))
                        .setMessage("用这份备份盖回去（不删现有文件，只覆盖同名的）：\n" + bkTxt(f))
                        .setPositiveButton("恢复", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d2, int w2) {
                                Bb.stop(pkg);
                                toast(doRestore(pkg, f) ? "已恢复，重新启动应用生效" : "恢复失败");
                            }
                        }).setNegativeButton("取消", null).show();
            }
        }).show();
    }

    boolean doRestore(String pkg, File zf) {
        File d = dataDir(pkg);
        if (!d.exists()) {
            d.mkdirs();
        }
        java.util.zip.ZipInputStream z = null;
        try {
            z = new java.util.zip.ZipInputStream(new java.io.FileInputStream(zf));
            java.util.zip.ZipEntry e;
            byte[] buf = new byte[65536];
            while ((e = z.getNextEntry()) != null) {
                File out = new File(d, e.getName());
                if (e.isDirectory()) {
                    out.mkdirs();
                    continue;
                }
                File p = out.getParentFile();
                if (p != null && !p.exists()) {
                    p.mkdirs();
                }
                FileOutputStream os = null;
                try {
                    os = new FileOutputStream(out);
                    int n;
                    while ((n = z.read(buf)) > 0) {
                        os.write(buf, 0, n);
                    }
                } finally {
                    Io.close(os);
                    z.closeEntry();
                }
            }
            return true;
        } catch (Throwable t) {
            return false;
        } finally {
            Io.close(z);
        }
    }

    void shareFile(File f, String what) {
        if (f == null || !f.exists()) {
            toast("文件不在，先重新生成");
            return;
        }
        try {
            Class.forName("android.os.StrictMode").getMethod("disableDeathOnFileUriExposure").invoke(null);
        } catch (Throwable t0) {
        }
        try {
            Intent it = new Intent(Intent.ACTION_SEND);
            it.setType("application/zip");
            it.putExtra(Intent.EXTRA_STREAM, Uri.fromFile(f));
            it.putExtra(Intent.EXTRA_SUBJECT, "田园蜥蜴 " + what);
            it.putExtra(Intent.EXTRA_TEXT, "田园蜥蜴 32 位容器 · " + what + "：" + f.getName());
            it.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(it, "把" + what + "发给作者"));
        } catch (Throwable t) {
            toast("没有能接收的软件，文件在：" + f.getAbsolutePath());
        }
    }

    File logRoot() {
        return new File(android.os.Environment.getExternalStorageDirectory(), "Download/TYXY");
    }

    ArrayList<File> logDirs() {
        ArrayList<File> r = new ArrayList<File>();
        File[] fs = logRoot().listFiles();
        if (fs != null) {
            java.util.Arrays.sort(fs);
            for (int i = 0; i < fs.length; i++) {
                if (fs[i].isDirectory() && fs[i].getName().startsWith("ga")) {
                    r.add(fs[i]);
                }
            }
        }
        return r;
    }

    long beat(File d) {
        File f = new File(d, "inj_ball.ts");
        return f.isFile() ? f.lastModified() : 0;
    }

    String beatTxt(File d) {
        long b = beat(d);
        if (b <= 0) {
            return "没跑过 / 球没建过";
        }
        long s2 = (System.currentTimeMillis() - b) / 1000L;
        if (s2 < 20) {
            return "球活着（" + s2 + " 秒前心跳）";
        }
        if (s2 < 3600) {
            return "上次心跳 " + (s2 / 60) + " 分前";
        }
        return "上次心跳 " + (s2 / 3600) + " 小时前";
    }

    String tail(File f, int max) {
        try {
            if (!f.isFile() || f.length() <= 0) {
                return "";
            }
            long n = f.length();
            long from = Math.max(0L, n - 12000L);
            RandomAccessFile ra = new RandomAccessFile(f, "r");
            ra.seek(from);
            byte[] b = new byte[(int) (n - from)];
            int r = 0;
            while (r < b.length) {
                int x = ra.read(b, r, b.length - r);
                if (x <= 0) {
                    break;
                }
                r += x;
            }
            ra.close();
            String s2 = new String(b, 0, r, "UTF-8");
            String[] ls = s2.split("\n");
            int st = Math.max(0, ls.length - max);
            StringBuilder sb = new StringBuilder();
            for (int i = st; i < ls.length; i++) {
                sb.append(ls[i]).append('\n');
            }
            return sb.toString();
        } catch (Throwable t) {
            return "读不到：" + t;
        }
    }

    void modLogs() {
        body.removeAllViews();
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(18), dp(16), dp(18), dp(16));
        c.setBackground(grad(CARD, 0xFF101C18, 18));
        c.addView(text("模块日志", TXT, 16));
        TextView d0 = text("每个被注入过的 32 位应用一个目录，球活没活、卡在哪一步都在这。", SUB, 11);
        d0.setLineSpacing(dp(2), 1.2f);
        c.addView(d0);
        body.addView(c);
        ArrayList<File> ds = logDirs();
        if (ds.size() == 0) {
            LinearLayout e = new LinearLayout(this);
            e.setOrientation(LinearLayout.VERTICAL);
            e.setPadding(dp(16), dp(16), dp(16), dp(16));
            e.setBackground(grad(CARD, 0xFF101C18, 14));
            LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(-1, -2);
            elp.setMargins(0, dp(10), 0, 0);
            e.addView(text("还没有日志目录", TXT, 13));
            TextView et = text("要 32 容器里的应用被注入过一次才会生成。先启动一个已勾选模块作用域的应用，再回来看。\n位置：" + logRoot().getAbsolutePath(), SUB, 11);
            et.setLineSpacing(dp(2), 1.2f);
            et.setTextIsSelectable(true);
            e.addView(et);
            body.addView(e, elp);
        } else {
            for (int i = 0; i < ds.size(); i++) {
                final File df = ds.get(i);
                String nm = df.getName();
                String app = nm.length() > 3 && nm.startsWith("ga_") ? nm.substring(3) : "模块自己";
                LinearLayout card = new LinearLayout(this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setPadding(dp(14), dp(12), dp(14), dp(12));
                card.setBackground(grad(CARD, 0xFF101C18, 14));
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
                clp.setMargins(0, dp(10), 0, 0);
                card.addView(text(app, TXT, 13));
                TextView st = text(beatTxt(df) + " · " + nm, SUB, 10);
                st.setLineSpacing(dp(1), 1.15f);
                card.addView(st);
                card.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        modLogDetail(df);
                    }
                });
                body.addView(card, clp);
            }
        }
        LinearLayout acts = new LinearLayout(this);
        acts.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(-1, -2);
        alp.setMargins(0, dp(14), 0, 0);
        Button cb = chip("回到列表", false);
        cb.setTextSize(11);
        cb.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                refresh();
            }
        });
        acts.addView(cb, new LinearLayout.LayoutParams(0, dp(38), 1f));
        Button cl = chip("清空日志", false);
        cl.setTextSize(11);
        cl.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                new AlertDialog.Builder(K32.this).setTitle("清空模块日志？")
                        .setMessage("删掉各目录下的 boot.txt 与 ui.txt，配置和球心跳保留。")
                        .setPositiveButton("清空", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d2, int w2) {
                                int n = clearLogs();
                                toast(n > 0 ? "已清 " + n + " 个文件" : "没有可清的日志");
                                modLogs();
                            }
                        }).setNegativeButton("取消", null).show();
            }
        });
        LinearLayout.LayoutParams clp2 = new LinearLayout.LayoutParams(0, dp(38), 1f);
        clp2.setMargins(dp(8), 0, 0, 0);
        acts.addView(cl, clp2);
        body.addView(acts);

        LinearLayout acts2 = new LinearLayout(this);
        acts2.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams alp2 = new LinearLayout.LayoutParams(-1, -2);
        alp2.setMargins(0, dp(8), 0, 0);
        Button dg = chip("打包发给作者", true);
        dg.setTextSize(11);
        dg.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                diag();
            }
        });
        acts2.addView(dg, new LinearLayout.LayoutParams(-1, dp(38)));
        body.addView(acts2, alp2);
        say("模块日志 · " + ds.size() + " 个目录");
    }

    int clearLogs() {
        int n = 0;
        ArrayList<File> ds = logDirs();
        for (int i = 0; i < ds.size(); i++) {
            String[] fs = new String[]{"boot.txt", "ui.txt"};
            for (int k = 0; k < fs.length; k++) {
                File f = new File(ds.get(i), fs[k]);
                if (f.isFile() && f.delete()) {
                    n++;
                }
            }
        }
        return n;
    }

    void modLogDetail(final File d) {
        final StringBuilder sb = new StringBuilder();
        String b1 = tail(new File(d, "boot.txt"), 60);
        String b2 = tail(new File(d, "ui.txt"), 40);
        sb.append("目录：").append(d.getName()).append('\n');
        sb.append("状态：").append(beatTxt(d)).append('\n');
        sb.append("\n— boot.txt 末尾 —\n");
        sb.append(b1.length() == 0 ? "（空，说明还没走到这一步）" : b1);
        if (b2.length() > 0) {
            sb.append("\n— ui.txt 末尾 —\n").append(b2);
        }
        String txt = sb.toString();
        body.removeAllViews();
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(18), dp(16), dp(18), dp(16));
        c.setBackground(grad(CARD, 0xFF101C18, 18));
        c.addView(text(d.getName(), TXT, 15));
        TextView tv2 = text(txt, SUB, 10);
        tv2.setTypeface(android.graphics.Typeface.MONOSPACE);
        tv2.setTextIsSelectable(true);
        tv2.setLineSpacing(dp(2), 1.15f);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
        tlp.setMargins(0, dp(8), 0, 0);
        c.addView(tv2, tlp);
        body.addView(c);
        LinearLayout acts = new LinearLayout(this);
        acts.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(-1, -2);
        alp.setMargins(0, dp(12), 0, 0);
        Button bk = chip("返回日志", false);
        bk.setTextSize(11);
        bk.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                modLogs();
            }
        });
        acts.addView(bk, new LinearLayout.LayoutParams(0, dp(38), 1f));
        Button cp = chip("复制全文", true);
        cp.setTextSize(11);
        cp.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    cm.setPrimaryClip(ClipData.newPlainText("log", txt));
                    toast("已复制");
                } catch (Throwable t) {
                    toast("复制失败");
                }
            }
        });
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, dp(38), 1f);
        clp.setMargins(dp(8), 0, 0, 0);
        acts.addView(cp, clp);
        body.addView(acts, alp);
        say("日志 · " + d.getName());
    }

    void selfCheck() {
        StringBuilder b = new StringBuilder();
        try {
            b.append("容器 ").append(verName()).append(" · Android ").append(android.os.Build.VERSION.RELEASE)
                    .append(" / API ").append(android.os.Build.VERSION.SDK_INT).append('\n');
            boolean coreOk = false;
            int cnt = -1;
            try {
                java.util.ArrayList<String[]> a = Bb.installedApps(0);
                coreOk = a != null;
                cnt = a == null ? -1 : a.size();
            } catch (Throwable t) {
                b.append("32 核心：读列表抛异常 ").append(t).append('\n');
            }
            b.append("32 核心：").append(coreOk ? "可用" : "没起来（重启本容器）").append(" · 已装 ").append(cnt).append(" 个\n");
            String[][] mm = new String[][]{{"辅助", "com.tyxy.ga", "fz.apk"}, {"特效", "com.tyxy.fx", "fx.apk"}, {"翻译", "com.tyxy.tmod", "tr.apk"}};
            for (int i = 0; i < mm.length; i++) {
                int have = Bb.moduleVC(mm[i][1]);
                int want = assetVC(mm[i][2]);
                String st;
                if (have < 0) {
                    st = "没装";
                } else if (have > 0 && want > 0 && have < want) {
                    st = "要更新（机上 " + have + " / 包内 " + want + "）";
                } else {
                    st = have > 0 ? "新版正常 v" + have : "已装";
                }
                b.append(mm[i][0]).append("模块：").append(st).append('\n');
            }
            boolean dw = false;
            try {
                File t = new File(dataDir("com.tyxy.selftest"), "w.txt");
                File p = t.getParentFile();
                if (p != null && !p.exists()) {
                    p.mkdirs();
                }
                dw = Vfs.write(t, "1");
                if (p != null) {
                    rm(p);
                }
            } catch (Throwable t) {
                dw = false;
            }
            b.append("数据目录可写：").append(dw ? "是" : "否（检查存储权限）").append('\n');
            File dl = new File(android.os.Environment.getExternalStorageDirectory(), "Download/TYXY");
            b.append("日志目录可写：").append(dl.exists() ? "是" : "还没有（首次注入后自动建）").append('\n');
            File bd = new File(Share.dir(), "backup32");
            File[] bks = bd.listFiles();
            int bn = 0;
            long bb = 0;
            if (bks != null) {
                for (int i = 0; i < bks.length; i++) {
                    if (bks[i].isFile() && bks[i].getName().endsWith(".zip")) {
                        bn++;
                        bb += bks[i].length();
                    }
                }
            }
            b.append("备份：").append(bn).append(" 份 · ").append(sz(bb)).append('\n');
            b.append("常驻保活：").append(Guard32.on(this) ? (Guard32.running ? "通知常驻中" : "已开，没跑起来") : "关")
                    .append(" · 通知").append(Guard32.notiOk(this) ? "已给" : "没给").append('\n');
            String gw = Guard32.why();
            if (gw.length() > 0) {
                b.append("保活上次失败：").append(gw).append('\n');
            }
            b.append("共享配置：").append(Share.file().isFile() ? "在" : "还没写过").append('\n');
            b.append("分组：").append(Grp.list().size()).append(" 组 · 文件")
                    .append(Grp.file().isFile() ? "在" : "还没写过").append('\n');
            ArrayList<String> chg = Audit.tail(3);
            if (!chg.isEmpty()) {
                b.append("最近变更：").append('\n');
                for (int i = 0; i < chg.size(); i++) {
                    b.append("  ").append(chg.get(i)).append('\n');
                }
            }
            b.append("\n红色项就是问题：核心没起来先重启；模块要更新点「重装内置模块」；数据目录不可写就是存储权限被关。");
        } catch (Throwable t) {
            b.append("\n体检本身出错：").append(t);
        }
        new AlertDialog.Builder(this).setTitle("一键体检").setMessage(b.toString())
                .setPositiveButton("重装模块", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        reinMods();
                    }
                }).setNegativeButton("知道了", null).show();
    }

    void bkManage() {
        final File d = bkDir();
        File[] fs = d.listFiles();
        final java.util.ArrayList<File> bs = new java.util.ArrayList<File>();
        long t0 = 0;
        if (fs != null) {
            java.util.Arrays.sort(fs);
            for (int i = fs.length - 1; i >= 0; i--) {
                if (fs[i].isFile() && fs[i].getName().endsWith(".zip")) {
                    bs.add(fs[i]);
                    t0 += fs[i].length();
                }
            }
        }
        final long tot = t0;
        if (bs.size() == 0) {
            toast("还没有备份");
            return;
        }
        String[] nm = new String[bs.size()];
        for (int i = 0; i < bs.size(); i++) {
            nm[i] = bs.get(i).getName() + "  " + sz(bs.get(i).length());
        }
        new AlertDialog.Builder(this).setTitle("备份管理 · 共 " + bs.size() + " 份 · " + sz(tot))
                .setItems(nm, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dd, int w) {
                        final File f = bs.get(w);
                        new AlertDialog.Builder(K32.this).setTitle("删除这份备份？")
                                .setMessage(f.getName() + "\n" + sz(f.length()))
                                .setPositiveButton("删除", new DialogInterface.OnClickListener() {
                                    public void onClick(DialogInterface d2, int w2) {
                                        toast(f.delete() ? "已删除" : "删除失败");
                                    }
                                }).setNegativeButton("取消", null).show();
                    }
                })
                .setNeutralButton("全部删除", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dd, int w) {
                        new AlertDialog.Builder(K32.this).setTitle("删掉全部 " + bs.size() + " 份备份？")
                                .setMessage("共释放 " + sz(tot) + "，删了就不能恢复了。")
                                .setPositiveButton("全删", new DialogInterface.OnClickListener() {
                                    public void onClick(DialogInterface d2, int w2) {
                                        int n = 0;
                                        for (int i = 0; i < bs.size(); i++) {
                                            if (bs.get(i).delete()) {
                                                n++;
                                            }
                                        }
                                        toast("已删 " + n + " 份");
                                    }
                                }).setNegativeButton("取消", null).show();
                    }
                }).show();
    }

    File lastDiag;

    void diag() {
        toast("正在打包诊断包");
        Perf.bg(new Runnable() {
            public void run() {
                File out = null;
                java.util.zip.ZipOutputStream z = null;
                String msg;
                try {
                    StringBuilder b = new StringBuilder();
                    b.append("田园蜥蜴 32 位容器 · 诊断包\n");
                    b.append("生成时间 ").append(new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US)
                            .format(new java.util.Date())).append('\n');
                    b.append("容器版本 ").append(verName()).append('\n');
                    b.append("厂商 ").append(android.os.Build.MANUFACTURER).append(' ').append(android.os.Build.MODEL).append('\n');
                    b.append("系统 Android ").append(android.os.Build.VERSION.RELEASE)
                            .append(" / API ").append(android.os.Build.VERSION.SDK_INT).append('\n');
                    StringBuilder ab = new StringBuilder();
                    String[] abis = android.os.Build.SUPPORTED_ABIS;
                    if (abis != null) {
                        for (int i = 0; i < abis.length; i++) {
                            if (i > 0) {
                                ab.append(',');
                            }
                            ab.append(abis[i]);
                        }
                    }
                    b.append("架构 ").append(ab).append('\n');
                    b.append("\n内置模块\n");
                    String[][] mm = new String[][]{{"辅助", "com.tyxy.ga"}, {"特效", "com.tyxy.fx"}, {"翻译", "com.tyxy.tmod"}};
                    for (int i = 0; i < mm.length; i++) {
                        b.append("  ").append(mm[i][0]).append("：").append(Bb.installed(mm[i][1], 0) ? "已装 " : "未装 ")
                                .append(mvOf(mm[i][1])).append('\n');
                    }
                    b.append("\n应用与数据\n");
                    java.util.ArrayList<String[]> apps = Bb.installedApps(0);
                    for (int i = 0; i < apps.size(); i++) {
                        String[] a = apps.get(i);
                        long dz = du(dataDir(a[0]));
                        b.append("  ").append(a[1]).append(" (").append(a[0]).append(')')
                                .append(" 数据 ").append(dz > 0 ? sz(dz) : "-")
                                .append(" 备份 ").append(backups(a[0]).size()).append(" 份\n");
                    }
                    b.append("\n配置\n");
                    b.append("  设置文件 ").append(Share.file().getAbsolutePath()).append(Share.file().isFile() ? " 有" : " 无").append('\n');
                    b.append("  作用域 ").append(Share.scope().getAbsolutePath()).append(Share.scope().isFile() ? " 有" : " 无").append('\n');
                    b.append("  内置模块缓存目录 ").append(getFilesDir().getAbsolutePath()).append('\n');
                    out = new File(Share.dir(), "诊断-32-" + ts() + ".zip");
                    z = new java.util.zip.ZipOutputStream(
                            new java.io.BufferedOutputStream(new FileOutputStream(out)));
                    z.putNextEntry(new java.util.zip.ZipEntry("diag.txt"));
                    z.write(b.toString().getBytes("UTF-8"));
                    z.closeEntry();
                    File[] extra = new File[]{Share.file(), Share.scope(), Grp.file(), Audit.file()};
                    String[] names = new String[]{"set.txt", "xp_scope.txt", "groups.txt", "change.log"};
                    for (int i = 0; i < extra.length; i++) {
                        if (extra[i].isFile() && extra[i].length() < 262144) {
                            z.putNextEntry(new java.util.zip.ZipEntry(names[i]));
                            java.io.FileInputStream in = null;
                            try {
                                in = new java.io.FileInputStream(extra[i]);
                                byte[] buf = new byte[8192];
                                int n;
                                while ((n = in.read(buf)) > 0) {
                                    z.write(buf, 0, n);
                                }
                            } finally {
                                Io.close(in);
                                z.closeEntry();
                            }
                        }
                    }
                    File[] bks = bkDir().listFiles();
                    if (bks != null) {
                        StringBuilder lb = new StringBuilder("备份列表\n");
                        for (int i = 0; i < bks.length; i++) {
                            if (bks[i].isFile()) {
                                lb.append(bks[i].getName()).append("  ").append(bks[i].length()).append('\n');
                            }
                        }
                        z.putNextEntry(new java.util.zip.ZipEntry("backup-list.txt"));
                        z.write(lb.toString().getBytes("UTF-8"));
                        z.closeEntry();
                    }
                    msg = "已生成 " + sz(out.length()) + "\n" + out.getAbsolutePath();
                } catch (Throwable t) {
                    msg = "打包失败：" + t;
                } finally {
                    Io.close(z);
                }
                final File of = out;
                final String m = msg;
                h.post(new Runnable() {
                    public void run() {
                        lastDiag = of;
                        new AlertDialog.Builder(K32.this).setTitle("诊断包").setMessage(m)
                                .setPositiveButton("发给作者", new DialogInterface.OnClickListener() {
                                    public void onClick(DialogInterface d, int w) {
                                        shareFile(of, "诊断包");
                                    }
                                }).setNegativeButton("知道了", null).show();
                    }
                });
            }
        });
    }

    boolean wipe(String pkg) {
        try {
            File d = new File(new File(getFilesDir().getParentFile(), "blackbox/data/user/0"), pkg);
            if (d.exists()) {
                rm(d);
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    void rm(File f) {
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

    void backToBox() {
        try {
            Intent i = new Intent();
            i.setClassName("top.niunaijun.blackboxa64", "com.tyxy.box.Box");
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            i.putExtra("from32", true);
            startActivity(i);
        } catch (Throwable t) {
            toast("没找到 64 位容器，可能被卸载了");
        }
    }

    void toast(String s) {
        android.widget.Toast.makeText(this, s, android.widget.Toast.LENGTH_SHORT).show();
    }

    ArrayList<String> recentPkgs() {
        ArrayList<String> out = new ArrayList<String>();
        if (recentCache != null && System.currentTimeMillis() - recentAt < 3000) {
            return new ArrayList<String>(recentCache);
        }
        try {
            String v = Share.get("recent32", "");
            if (v == null || v.length() == 0) {
                return out;
            }
            String[] a = v.split(",");
            for (int i = 0; i < a.length && out.size() < 8; i++) {
                String pk = a[i].trim();
                if (pk.length() == 0 || out.contains(pk)) {
                    continue;
                }
                if (!Bb.installed(pk, 0)) {
                    continue;
                }
                out.add(pk);
            }
        } catch (Throwable t) {
        }
        recentCache = new ArrayList<String>(out);
        recentAt = System.currentTimeMillis();
        return out;
    }

    ArrayList<String> recentCache;
    long recentAt;

    void pushRecent(String pkg) {
        recentCache = null;
        try {
            ArrayList<String> cur = new ArrayList<String>();
            String v = Share.get("recent32", "");
            if (v != null && v.length() > 0) {
                String[] a = v.split(",");
                for (int i = 0; i < a.length; i++) {
                    String pk = a[i].trim();
                    if (pk.length() > 0 && !pk.equals(pkg)) {
                        cur.add(pk);
                    }
                }
            }
            cur.add(0, pkg);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < cur.size() && i < 8; i++) {
                if (sb.length() > 0) {
                    sb.append(',');
                }
                sb.append(cur.get(i));
            }
            Share.put("recent32", sb.toString());
        } catch (Throwable t) {
        }
    }

    String labelOf(String pkg) {
        for (int i = 0; i < apps.size(); i++) {
            if (pkg.equals(apps.get(i)[0])) {
                String lb = apps.get(i)[1];
                return lb == null || lb.length() == 0 ? pkg : lb;
            }
        }
        return pkg;
    }

    void recentStrip() {
        final ArrayList<String> rl = recentPkgs();
        if (rl.size() == 0) {
            return;
        }
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, -2);
        blp.setMargins(0, dp(6), 0, dp(2));
        box.setLayoutParams(blp);
        LinearLayout hd = new LinearLayout(this);
        hd.setGravity(Gravity.CENTER_VERTICAL);
        hd.addView(text("最近打开", TXT, 12), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView clr = text("清空", SUB, 10);
        clr.setPadding(dp(6), 0, dp(2), 0);
        clr.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Share.put("recent32", "");
                recentCache = null;
                render();
            }
        });
        hd.addView(clr);
        box.addView(hd);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
        rlp.setMargins(0, dp(5), 0, 0);
        row.setLayoutParams(rlp);
        for (int i = 0; i < rl.size(); i++) {
            final String pk = rl.get(i);
            final String lb = labelOf(pk);
            LinearLayout c = new LinearLayout(this);
            c.setOrientation(LinearLayout.VERTICAL);
            c.setGravity(Gravity.CENTER_HORIZONTAL);
            c.setPadding(dp(6), dp(7), dp(6), dp(6));
            c.setBackground(grad(0xFF14261E, 0xFF101C17, 12));
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            Drawable d = icoCache.get(pk);
            if (d != null) {
                iv.setImageDrawable(d);
            } else {
                iv.setBackground(round(0x1AFFFFFF, 10));
                iconViews.put(pk, iv);
            }
            c.addView(iv, new LinearLayout.LayoutParams(dp(30), dp(30)));
            TextView nm = text(lb, TXT, 9);
            nm.setSingleLine(true);
            nm.setGravity(Gravity.CENTER);
            nm.setPadding(0, dp(3), 0, 0);
            c.addView(nm, new LinearLayout.LayoutParams(dp(46), -2));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(58), -2);
            clp.setMargins(0, 0, dp(6), 0);
            c.setLayoutParams(clp);
            c.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    launchApp(pk, lb);
                }
            });
            c.setOnLongClickListener(new View.OnLongClickListener() {
                public boolean onLongClick(View v) {
                    menu(pk, lb);
                    return true;
                }
            });
            row.addView(c);
        }
        ScrollView sc = new ScrollView(this);
        sc.setHorizontalScrollBarEnabled(false);
        sc.addView(row);
        box.addView(sc);
        body.addView(box);
    }

    void launchApp(final String pkg, final String label) {
        say("正在启动 " + label + "…");
        pushRecent(pkg);
        Perf.bg(new Runnable() {
            public void run() {
                final boolean ok = Bb.launch(pkg, 0);
                h.post(new Runnable() {
                    public void run() {
                        say(ok ? "已启动 " + label : "启动失败：" + label + "，多半不是 32 位应用，换 64 位修改器");
                    }
                });
            }
        });
    }

    void pickApk() {
        try {
            Intent i = new Intent(Intent.ACTION_GET_CONTENT);
            i.setType("*/*");
            i.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(Intent.createChooser(i, "选 32 位 APK"), 77);
        } catch (Throwable t) {
            toast("打不开选择器：" + t);
        }
    }

    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == 77 && res == RESULT_OK && data != null && data.getData() != null) {
            installUri(data.getData());
        }
    }

    void handle(Intent i) {
        if (i == null) {
            return;
        }
        Uri u = i.getData();
        String path = i.getStringExtra("path");
        final String pkg = i.getStringExtra("pkg");
        if (u != null) {
            installUri(u);
        } else if (path != null && path.length() > 0) {
            installFromPath(path);
        } else if (pkg != null && pkg.length() > 0) {
            if (Bb.installed(pkg, 0)) {
                launchApp(pkg, pkg);
            } else {
                stateCard("这里还没装 " + pkg, "可能被卸载了。回 64 位修改器再点一次这个应用，会重新送过来安装。");
            }
        }
    }

    void installUri(final Uri uri) {
        busy++;
        showState("正在接收安装包…", "从 64 位那边接过来的，读完就装。");
        Perf.bg(new Runnable() {
            public void run() {
                String err = null;
                try {
                    File dir = new File(getFilesDir(), "in");
                    if (!dir.exists()) {
                        dir.mkdirs();
                    }
                    File f = new File(dir, "incoming.apk");
                    InputStream is = getContentResolver().openInputStream(uri);
                    FileOutputStream os = new FileOutputStream(f);
                    Io.copy(is, os);
                    err = doInstall(f);
                } catch (Throwable t) {
                    err = String.valueOf(t);
                }
                final String e2 = err;
                if (e2 != null) {
                    h.post(new Runnable() {
                        public void run() {
                            busy--;
                            showState("装不上", e2);
                        }
                    });
                }
            }
        });
    }

    void installFromPath(final String path) {
        File f = new File(path);
        if (!f.exists() || f.length() < 1024) {
            File alt = new File("/sdcard/LizardBox/bridge", f.getName());
            if (alt.exists()) {
                f = alt;
            }
        }
        if (!f.exists() || f.length() < 1024) {
            showState("找不到安装包", "路径：" + path + "\n\n64 位那边可能没把文件放到公共目录 /sdcard/LizardBox/bridge/。回 64 位修改器里再点一次那个应用即可。");
            return;
        }
        final File ff = f;
        busy++;
        showState("正在用 32 位内核安装…", "文件：" + ff.getName() + "（" + (ff.length() / 1024) + " KB）");
        Perf.bg(new Runnable() {
            public void run() {
                String r = doInstall(ff);
                if (r != null) {
                    final String rr = r;
                    h.post(new Runnable() {
                        public void run() {
                            busy--;
                            showState("装不上", rr);
                        }
                    });
                }
            }
        });
    }

    String doInstall(File f) {
        if (has64(f)) {
            return "这个包里带 64 位 so，32 位容器跑不了。请回 64 位「蜥蜴免root修改器」里装。";
        }
        String pkg = "";
        try {
            android.content.pm.PackageInfo pi = getPackageManager().getPackageArchiveInfo(f.getAbsolutePath(), 0);
            if (pi != null) {
                pkg = pi.packageName;
            }
        } catch (Throwable t) {
        }
        if (pkg.length() == 0) {
            return "读不出包名，这个文件不是正常 apk（分卷包 .apks/.xapk 不支持）。";
        }
        final String p = pkg;
        h.post(new Runnable() {
            public void run() {
                showState("正在装 " + p + "…", "装到 32 位容器的空间 0。");
            }
        });
        String r = Bb.installed(p, 0) ? "ok" : Bb.install(f, 0);
        if (!"ok".equals(r) && !Bb.installed(p, 0)) {
            return r + "\n\n若提示不兼容，说明这个应用其实带了 64 位 so，请回 64 位修改器里装。";
        }
        final boolean ok = Bb.launch(p, 0);
        h.post(new Runnable() {
            public void run() {
                busy--;
                done(ok, p);
            }
        });
        return null;
    }

    void done(boolean ok, String pkg) {
        body.removeAllViews();
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(18), dp(20), dp(18), dp(18));
        c.setBackground(grad(wash(AC, CARD, 0.18f), CARD, 18));
        c.addView(text(ok ? "已装好并启动" : "已装好", TXT, 16));
        TextView d = text(ok ? "切过去就能用。回来能在这里看到它的卡片，点一下再启动。" : "启动没成功，在列表里点一下它重试。", SUB, 12);
        d.setLineSpacing(dp(3), 1.2f);
        c.addView(d);
        Button go = chip("看应用列表", true);
        go.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                refresh();
            }
        });
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, dp(40));
        blp.setMargins(0, dp(12), 0, 0);
        c.addView(go, blp);
        body.addView(c);
        h.postDelayed(new Runnable() {
            public void run() {
                if (busy == 0) {
                    refresh();
                }
            }
        }, 900);
    }

    void showState(String title, String desc) {
        stateCard(title, desc);
    }

    LinearLayout stateCard(String title, String desc) {
        body.removeAllViews();
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(18), dp(20), dp(18), dp(18));
        c.setBackground(grad(CARD, 0xFF101C18, 18));
        c.addView(text(title, TXT, 16));
        TextView d = text(desc, SUB, 12);
        d.setTextIsSelectable(true);
        d.setLineSpacing(dp(3), 1.25f);
        c.addView(d);
        Button back = chip("回到列表", false);
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                refresh();
            }
        });
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, dp(40));
        blp.setMargins(0, dp(12), 0, 0);
        c.addView(back, blp);
        body.addView(c);
        return c;
    }

    String q32 = "";
    EditText se32;
    LinearLayout searchWrap;
    Runnable searchTick;
    int sortMode = 0;
    static String instErr = "";

    void refresh() {
        if (scanning) {
            say("正在刷新，稍等一下…");
            return;
        }
        scanning = true;
        say("正在读应用列表…");
        Perf.bg(new Runnable() {
            public void run() {
                ArrayList<String[]> raw;
                try {
                    loadScopeCache();
                    raw = Bb.installedApps(0);
                } catch (Throwable t) {
                    raw = new ArrayList<String[]>();
                }
                final ArrayList<String[]> list = new ArrayList<String[]>();
                for (int i = 0; i < raw.size(); i++) {
                    String pk = raw.get(i)[0];
                    if ("com.tyxy.ga".equals(pk) || "com.tyxy.fx".equals(pk) || "com.tyxy.tmod".equals(pk)) {
                        continue;
                    }
                    list.add(raw.get(i));
                }
                h.post(new Runnable() {
                    public void run() {
                        try {
                            apps.clear();
                            apps.addAll(list);
                            icons.clear();
                            for (int i = 0; i < apps.size(); i++) {
                                icons.add(iconCached(apps.get(i)[0]));
                            }
                            render();
                            say("32 位容器 · 已装 " + apps.size() + " 个应用");
                            fillIcons(list, ++iconGen);
                        } catch (Throwable t) {
                            toast("列表画失败了：" + t);
                        } finally {
                            scanning = false;
                        }
                        try {
                            Set32.autoScan();
                            bootMods();
                        } catch (Throwable t) {
                        }
                    }
                });
            }
        });
    }
}

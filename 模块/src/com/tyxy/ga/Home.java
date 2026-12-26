package com.tyxy.ga;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.util.ArrayList;
import java.util.Locale;

public class Home extends Activity {

    void applyColors() {
        try {
            int[] c = Theme.colors();
            C_ACC = c[0];
            C_TXT = c[1];
            C_SUB = c[2];
            C_DIM = c[5];
            C_LINE = c[6];
            C_BG = c[4] | 0xFF000000;
            C_BAR = c[5];
        } catch (Throwable t) {
        }
    }

    static int C_BG = 0xFF0B1218;
    static int C_BAR = 0xFF101A22;
    static int C_ACC = 0xFF4CE0B3;
    static int C_TXT = 0xFFE9F2F8;
    static int C_SUB = 0xFF7E93A5;
    static int C_DIM = 0xFF16232E;
    static int C_LINE = 0xFF23323E;

    final Handler H = Work.H;
    LinearLayout body;
    LinearLayout bar;
    ScrollView scroll;
    int page;
    int limit = 60;
    boolean showAllApps;
    boolean showBad;
    EditText qBox;
    LinearLayout searchWrap;
    LinearLayout listBox;
    String q = "";

    protected void onCreate(Bundle b) {
        super.onCreate(b);
        try {
            Cfg.dir(this);
            Cfg.load(this);
        } catch (Throwable t) {
        }
        try {
            Theme.load();
            Theme.apply();
        } catch (Throwable t) {
        }
        applyColors();
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(C_BG);
        FrameLayout top = new FrameLayout(this);
        top.setBackgroundColor(C_BAR);
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.VERTICAL);
        head.setPadding(dp(14), dp(12), dp(14), dp(8));
        TextView t1 = t("田园蜥蜴辅助", 17, C_ACC);
        t1.setTypeface(Typeface.DEFAULT_BOLD);
        head.addView(t1);
        head.addView(t("v" + ver() + " · 作者 田园蜥蜴 · 容器内运行，不需要 root", 10, C_SUB));
        top.addView(head, new FrameLayout.LayoutParams(-1, -2));
        root.addView(top, new LinearLayout.LayoutParams(-1, -2));

        bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setPadding(dp(8), dp(6), dp(8), dp(6));
        bar.setBackgroundColor(0xFF0D1720);
        root.addView(bar, new LinearLayout.LayoutParams(-1, -2));

        searchWrap = new LinearLayout(this);
        searchWrap.setOrientation(LinearLayout.HORIZONTAL);
        searchWrap.setGravity(Gravity.CENTER_VERTICAL);
        searchWrap.setPadding(dp(10), dp(6), dp(10), dp(4));
        searchWrap.setBackgroundColor(0xFF0D1720);
        qBox = inp("搜索包名或应用名，边打边筛", "", false);
        qBox.setTextSize(12);
        qBox.setSingleLine(true);
        searchWrap.addView(qBox, new LinearLayout.LayoutParams(0, dp(36), 1f));
        TextView clr = b("清", new View.OnClickListener() {
            public void onClick(View v) {
                qBox.setText("");
            }
        });
        clr.setPadding(dp(10), dp(6), dp(10), dp(6));
        searchWrap.addView(clr, new LinearLayout.LayoutParams(-2, dp(36)));
        searchWrap.setVisibility(View.GONE);
        root.addView(searchWrap, new LinearLayout.LayoutParams(-1, -2));
        qBox.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s1, int a1, int b1, int c1) {
            }

            public void onTextChanged(CharSequence s1, int a1, int b1, int c1) {
            }

            public void afterTextChanged(android.text.Editable ed) {
                q = ed == null ? "" : ed.toString().trim();
                limit = 60;
                if (q.length() > 0 && !showAllApps) {
                    showAllApps = true;
                }
                if (listBox == null) {
                    render();
                } else {
                    refill();
                }
            }
        });

        scroll = new ScrollView(this);
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(10), dp(6), dp(10), dp(30));
        scroll.addView(body, new LinearLayout.LayoutParams(-1, -2));
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        setContentView(root);
        try {
            if (android.os.Build.VERSION.SDK_INT >= 23) {
                if (checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[]{android.Manifest.permission.READ_EXTERNAL_STORAGE, android.Manifest.permission.WRITE_EXTERNAL_STORAGE}, 9);
                }
            }
        } catch (Throwable t) {
        }
        render();
    }

    public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        super.onRequestPermissionsResult(code, p, r);
        try {
            Cfg.load(this);
        } catch (Throwable t) {
        }
        render();
    }

    protected void onActivityResult(int req, int res, android.content.Intent data) {
        super.onActivityResult(req, res, data);
        String r = Docs.onResult(this, req, res, data);
        if (r.length() > 0) {
            toast(r);
            render();
        }
    }

    protected void onResume() {
        super.onResume();
        try {
            Cfg.load(this);
        } catch (Throwable t) {
        }
        if (page == 0) {
            Desk.load(this);
        }
    }

    String ver() {
        if (Build.VER != null && Build.VER.length() > 0) {
            return Build.VER;
        }
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            return pi.versionName;
        } catch (Throwable t) {
            return "?";
        }
    }

    int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    GradientDrawable bg(int color, int r, int stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(r));
        if (stroke != 0) {
            g.setStroke(dp(1), stroke);
        }
        return g;
    }

    TextView t(String s, int sz, int c) {
        TextView v = new TextView(this);
        v.setText(s);
        v.setTextSize(sz);
        v.setTextColor(c);
        v.setLineSpacing(dp(2), 1f);
        return v;
    }

    TextView b(String s, View.OnClickListener l) {
        int sz = s == null ? 11 : (s.length() > 8 ? 9 : (s.length() > 5 ? 10 : 11));
        TextView v = t(s, sz, 0xFFA9BCCB);
        v.setGravity(Gravity.CENTER);
        v.setSingleLine(true);
        v.setEllipsize(android.text.TextUtils.TruncateAt.END);
        v.setBackground(bg(C_DIM, 8, C_LINE));
        v.setPadding(dp(8), dp(7), dp(8), dp(7));
        v.setOnClickListener(l);
        return v;
    }

    TextView acc(String s, View.OnClickListener l) {
        TextView v = b(s, l);
        v.setTextColor(0xFF06231B);
        v.setBackground(bg(C_ACC, 8, C_ACC));
        v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }

    LinearLayout row() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    LinearLayout col() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    LinearLayout.LayoutParams lp(int w, int h, float weight) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.rightMargin = dp(5);
        p.topMargin = dp(5);
        if (weight > 0) {
            p.weight = weight;
            p.width = 0;
        }
        return p;
    }

    void sec(String s) {
        LinearLayout r = row();
        View v = new View(this);
        v.setBackgroundColor(C_ACC);
        LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(dp(3), dp(12));
        vp.rightMargin = dp(6);
        r.addView(v, vp);
        TextView x = t(s, 11, Panel.TXT);
        x.setTypeface(Typeface.DEFAULT_BOLD);
        r.addView(x);
        body.addView(r, lp(-1, -2, 0));
    }

    EditText inp(String hint, String val, boolean multi) {
        EditText e = new EditText(this);
        e.setTextSize(12);
        e.setHint(hint);
        e.setText(val == null ? "" : val);
        e.setTextColor(C_TXT);
        e.setHintTextColor(0xFF4E6473);
        e.setBackground(bg(0xFF0A1218, 6, C_LINE));
        e.setPadding(dp(8), dp(6), dp(8), dp(6));
        if (multi) {
            e.setSingleLine(false);
            e.setMinLines(6);
            e.setGravity(Gravity.TOP | Gravity.LEFT);
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        } else {
            e.setSingleLine(true);
        }
        try {
            e.setBackgroundTintList(null);
        } catch (Throwable t) {
        }
        return e;
    }

    void render() {
        if (body == null || bar == null) {
            return;
        }
        body.removeAllViews();
        bar.removeAllViews();
        if (searchWrap != null) {
            searchWrap.setVisibility(page == 0 ? View.VISIBLE : View.GONE);
        }
        String[] nm = {"应用", "数据", "设置", "关于", "容器"};
        for (int i = 0; i < nm.length; i++) {
            final int k = i;
            TextView v = b(nm[i], new View.OnClickListener() {
                public void onClick(View x) {
                    page = k;
                    render();
                    if (scroll != null) {
                        scroll.scrollTo(0, 0);
                    }
                }
            });
            if (k == page) {
                v.setTextColor(0xFF06231B);
                v.setTypeface(Typeface.DEFAULT_BOLD);
                v.setBackground(bg(C_ACC, 8, C_ACC));
            }
            bar.addView(v, lp(0, -2, 1));
        }
        try {
            statusBar();
            if (page == 0) {
                pageApp();
            } else if (page == 1) {
                pageData();
            } else if (page == 2) {
                pageSet();
            } else if (page == 3) {
                pageAbout();
            } else {
                pageBox();
            }
        } catch (Throwable t) {
            body.addView(this.t("这一页出错了：" + t, 10, 0xFFFF9A8A));
        }
    }

    String labelOf(String pkg) {
        try {
            synchronized (Desk.class) {
                for (int i = 0; i < Desk.ALL.size(); i++) {
                    Desk.App ap = Desk.ALL.get(i);
                    if (ap.pkg != null && ap.pkg.equals(pkg)) {
                        return ap.label;
                    }
                }
            }
            android.content.pm.ApplicationInfo ai = getPackageManager().getApplicationInfo(pkg, 0);
            CharSequence cs = getPackageManager().getApplicationLabel(ai);
            return cs == null ? pkg : cs.toString();
        } catch (Throwable t) {
            return pkg;
        }
    }

    void statusBar() {
        boolean pa = Probe.active(this);
        int xv = Diag.xpVer();
        int rec = 0;
        try {
            rec = Desk.seen(this).size();
        } catch (Throwable t0) {
            rec = 0;
        }
        boolean on = pa || xv > 0 || rec > 0;
        String head;
        if (pa) {
            head = "模块已激活";
        } else if (xv > 0) {
            head = "框架已连接 · 本应用还没勾选";
        } else if (rec > 0) {
            head = "模块已生效 · 有注入记录";
        } else {
            head = "模块未激活";
        }
        LinearLayout card = col();
        card.setPadding(dp(11), dp(9), dp(11), dp(9));
        card.setBackground(bg(on ? 0xFF0E2A22 : 0xFF2A2416, 10, on ? 0xFF2E6A55 : 0xFF6A5526));
        TextView s1 = t(head, 12, on ? C_ACC : 0xFFFFD36E);
        s1.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(s1);
        String[][] rows = Diag.rows(this);
        for (int i = 0; i < rows.length; i++) {
            LinearLayout line = row();
            line.setPadding(0, dp(4), 0, 0);
            TextView k = t(rows[i][0], 10, C_SUB);
            line.addView(k, lp(dp(72), -2, 0));
            TextView v = t(rows[i][1], 10, "1".equals(rows[i][3]) ? C_ACC : ("2".equals(rows[i][3]) ? 0xFF8FD3FF : 0xFFFFD36E));
            v.setTypeface(Typeface.DEFAULT_BOLD);
            line.addView(v, lp(-2, -2, 0));
            card.addView(line);
            card.addView(t(rows[i][2], 9, 0xFF8FA3B0));
        }
        LinearLayout bt = row();
        bt.setPadding(0, dp(6), 0, 0);
        TextView how = b("怎么激活", new View.OnClickListener() {
            public void onClick(View v) {
                showHow();
            }
        });
        how.setTextColor(0xFF06231B);
        how.setBackground(bg(0xFFFFD36E, 8, 0xFFFFD36E));
        bt.addView(how, lp(0, dp(30), 1));
        TextView re = b("重新检测", new View.OnClickListener() {
            public void onClick(View v) {
                render();
            }
        });
        re.setTextColor(C_ACC);
        re.setBackground(bg(0x00000000, 8, 0xFF2E6A55));
        LinearLayout.LayoutParams lp2 = lp(0, dp(30), 1);
        lp2.leftMargin = dp(8);
        bt.addView(re, lp2);
        card.addView(bt);
        TextView rp = b("复制体检报告", new View.OnClickListener() {
            public void onClick(View v) {
                Io.copy(Home.this, report());
                toast("体检报告已复制，直接发给我就行");
            }
        });
        rp.setTextColor(0xFF8FD3FF);
        rp.setBackground(bg(0x00000000, 8, 0xFF2A4A5E));
        LinearLayout.LayoutParams lp3 = lp(-1, dp(30), 0);
        lp3.topMargin = dp(6);
        card.addView(rp, lp3);
        body.addView(card, lp(-1, -2, 0));
    }

    String report() {
        StringBuilder sb = new StringBuilder();
        sb.append("田园蜥蜴辅助 v").append(ver()).append(" 体检报告\n");
        sb.append("时间 ").append(new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA).format(new java.util.Date())).append("\n");
        sb.append("机型 ").append(android.os.Build.MANUFACTURER).append(' ').append(android.os.Build.MODEL)
                .append(" · Android ").append(android.os.Build.VERSION.RELEASE)
                .append(" · API ").append(android.os.Build.VERSION.SDK_INT).append("\n");
        sb.append("进程 ").append(getPackageName()).append(" · pid ").append(android.os.Process.myPid()).append("\n\n");
        try {
            String[][] rows = Diag.rows(this);
            for (int i = 0; i < rows.length; i++) {
                sb.append(rows[i][0]).append("：").append(rows[i][1]).append("\n");
                if (rows[i][2] != null && rows[i][2].length() > 0) {
                    sb.append("    ").append(rows[i][2]).append('\n');
                }
            }
        } catch (Throwable t) {
            sb.append("自检读取失败：").append(t).append('\n');
        }
        sb.append("\n");
        sb.append("运行模式：").append(Mode.name(this)).append("（").append(Mode.why(this)).append("）\n");
        sb.append("隐身加固：").append(Stealth.on ? "开" : "关").append(" · ").append(Stealth.how.length() == 0 ? "还没记录" : Stealth.how).append('\n');
        sb.append("脚本集：").append(Pack.LIST.size()).append(" 个 · 目录 ").append(Pack.root().getAbsolutePath()).append('\n');
        sb.append("AI 接口：").append(Bridge.on ? ("开 · 端口 " + Bridge.port()) : "关").append('\n');
        sb.append("容器：");
        String v64 = pkgVer("top.niunaijun.blackboxa64");
        String v32 = pkgVer("top.niunaijun.blackboxa32");
        sb.append(v64.length() == 0 ? "主应用没装" : ("主应用 v" + v64));
        sb.append(" · ").append(v32.length() == 0 ? "32 内核没装" : ("32 内核 v" + v32)).append('\n');
        String[] ls = boxList();
        sb.append("容器清单：").append(ls == null ? "没有（去容器导出一次）" : (ls.length + " 条")).append('\n');
        return sb.toString();
    }

    void showHow() {
        info("怎么激活", "1. 打开 Xposed / LSPosed 管理器，在模块列表里启用「田园蜥蜴辅助」。\n\n"
                + "2. 在作用域里把「田园蜥蜴辅助」自己勾上。它只用来检测激活，不会出现悬浮球，不会改任何东西。\n\n"
                + "3. 再把要注入的游戏或应用勾进作用域。\n\n"
                + "4. 强制停止本应用，再重新打开。顶部变绿、显示「模块已激活」就是成功了。\n\n"
                + "为什么要把自己勾进去：只有真的被框架注入，模块才能在自己进程里留下一个标记，本应用读取这个标记就知道激活是否生效。这是不 root 情况下最准的判定，比看配置文件可靠。\n\n"
                + "改完作用域记得重启目标应用，不然它还是旧状态。");
    }

    void pageApp() {
        Desk.load(this);
        listBox = null;
        ArrayList<String[]> sn = Desk.seen(this);
        sec("已生效 · 真的注入过");
        body.addView(t("这一栏不是配置，是实际记录：目标应用被注入成功时模块会自己记一笔，所以它最可信。", 9, C_SUB));
        if (sn.isEmpty()) {
            body.addView(t("还没有记录。勾好作用域、强制停止目标应用再打开，这里就会出现。", 10, C_SUB));
        }
        for (int i = 0; i < sn.size() && i < 30; i++) {
            final String pkg = sn.get(i)[0];
            String tm = sn.get(i)[1];
            LinearLayout line = row();
            LinearLayout c = col();
            c.addView(t(labelOf(pkg), 12, C_TXT));
            c.addView(t(pkg + (tm.length() > 0 ? " · " + tm : ""), 9, C_ACC));
            line.addView(c, lp(0, -2, 1));
            line.addView(b("打开", new View.OnClickListener() {
                public void onClick(View v) {
                    if (!Desk.open(Home.this, pkg)) {
                        toast("打不开，可能已卸载");
                    }
                }
            }), lp(-2, dp(30), 0));
            body.addView(line);
        }

        sec("配置中的作用域");
        body.addView(t("这一栏是本软件自己的勾选。框架里还勾了什么以框架为准，两者不一致时上面「已生效」才是真的。", 9, C_SUB));
        String cur = Cfg.get("packages", "*");
        if ("*".equals(cur) || cur.length() == 0) {
            String dn = Cfg.get("deny", "");
            body.addView(t("现在是通配：所有应用都会尝试注入，但列表里显示的那些不等于已经注入生效。"
                    + (dn.length() > 0 ? "已单独排除 " + dn.split(",").length + " 个。" : "")
                    + "耗电、也容易在系统应用里出问题，建议收敛成只勾要用的那几个。", 10, 0xFFFFD36E));
            body.addView(b("改成只勾已生效的", new View.OnClickListener() {
                public void onClick(View v) {
                    StringBuilder sb = new StringBuilder();
                    ArrayList<String[]> s2 = Desk.seen(Home.this);
                    for (int i = 0; i < s2.size(); i++) {
                        if (sb.length() > 0) {
                            sb.append(',');
                        }
                        sb.append(s2.get(i)[0]);
                    }
                    if (sb.length() == 0) {
                        toast("还没有已生效的应用，先在下面勾");
                        return;
                    }
                    Cfg.put("packages", sb.toString());
                    sync();
                    toast("已收敛到 " + s2.size() + " 个");
                }
            }), lp(-1, dp(34), 0));
        } else {
            String[] ls = cur.split(",");
            for (int i = 0; i < ls.length && i < 40; i++) {
                final String pkg = ls[i].trim();
                if (pkg.length() == 0) {
                    continue;
                }
                boolean ok = false;
                for (int k = 0; k < sn.size(); k++) {
                    if (pkg.equals(sn.get(k)[0])) {
                        ok = true;
                        break;
                    }
                }
                Desk.App f1 = Desk.find(pkg);
                boolean miss = f1 != null && !f1.real;
                LinearLayout line = row();
                LinearLayout c = col();
                c.addView(t(labelOf(pkg), 12, miss ? 0xFF8A9AA8 : C_TXT));
                String st1 = ok ? " · 已生效" : (miss ? " · 不在本系统，注入不了" : " · 还没见到注入");
                c.addView(t(pkg + st1, 9, ok ? C_ACC : 0xFFB98A4A));
                line.addView(c, lp(0, -2, 1));
                line.addView(b("移出", new View.OnClickListener() {
                    public void onClick(View v) {
                        Desk.scope(Home.this, pkg, false);
                        sync();
                        toast("已移出");
                    }
                }), lp(-2, dp(30), 0));
                body.addView(line);
            }
            if (ls.length > 40) {
                body.addView(t("只显示前 40 个", 9, C_SUB));
            }
        }

        sec("全部应用");
        if (Desk.env != null && Desk.env.length() > 0) {
            body.addView(t(Desk.env + "。列表里已经剔掉不在这个系统里的应用，剩下 " + Desk.realCount() + " 个是真的能装的。", 9, 0xFFFFD36E));
        }
        body.addView(b(showAllApps ? "收起列表" : "展开列表（勾选要注入的）", new View.OnClickListener() {
            public void onClick(View v) {
                showAllApps = !showAllApps;
                render();
            }
        }), lp(-1, dp(34), 0));
        if (!showAllApps) {
            return;
        }
        listBox = col();
        body.addView(listBox, lp(-1, -2, 0));
        fillApps(listBox);
    }

    void refill() {
        if (listBox == null) {
            return;
        }
        listBox.removeAllViews();
        fillApps(listBox);
    }

    void fillApps(LinearLayout box) {
        int real = 0;
        int realIn = 0;
        int shown = 0;
        int bad = 0;
        ArrayList<Desk.App> snap = new ArrayList<Desk.App>();
        synchronized (Desk.class) {
            snap.addAll(Desk.ALL);
        }
        for (int i = 0; i < snap.size(); i++) {
            if (snap.get(i).real) {
                real++;
                if (snap.get(i).in) {
                    realIn++;
                }
            } else {
                bad++;
            }
        }
        String head0 = "真的能装 " + real + " 个 · 已勾选 " + realIn + " 个";
        if (bad > 0 && !showBad) {
            head0 = head0 + " · 剔掉 " + bad + " 个不在本系统的";
        }
        box.addView(t(head0, 9, C_SUB));
        if (bad > 0) {
            box.addView(b(showBad ? "隐藏不在本系统的应用" : "看看被剔掉的 " + bad + " 个", new View.OnClickListener() {
                public void onClick(View v) {
                    showBad = !showBad;
                    refill();
                }
            }), lp(-1, dp(30), 0));
        }
        String k1 = q.toLowerCase(Locale.US);
        for (int i = 0; i < snap.size() && shown < limit; i++) {
            final Desk.App ap = snap.get(i);
            if (!ap.real && !showBad) {
                continue;
            }
            if (k1.length() > 0) {
                String p1 = ap.pkg == null ? "" : ap.pkg.toLowerCase(Locale.US);
                String l1 = ap.label == null ? "" : ap.label.toLowerCase(Locale.US);
                if (p1.indexOf(k1) < 0 && l1.indexOf(k1) < 0) {
                    continue;
                }
            }
            shown++;
            LinearLayout line = row();
            LinearLayout c = col();
            c.addView(t(ap.label == null ? ap.pkg : ap.label, 12, ap.real ? C_TXT : 0xFF8A9AA8));
            String sub = ap.pkg + (ap.in ? " · 已勾选" : "");
            if (!ap.real) {
                sub = ap.pkg + " · " + (ap.why == null ? "不在本系统" : ap.why);
            }
            c.addView(t(sub, 9, ap.in ? C_ACC : (ap.real ? C_SUB : 0xFFB98A4A)));
            line.addView(c, lp(0, -2, 1));
            if (ap.real) {
                line.addView(b(ap.in ? "取消" : "勾上", new View.OnClickListener() {
                    public void onClick(View v) {
                        Desk.scope(Home.this, ap.pkg, !ap.in);
                        toast(ap.in ? "已取消" : "已勾选，重启目标应用生效");
                        render();
                    }
                }), lp(-2, dp(30), 0));
            }
            box.addView(line);
        }
        if (shown == 0) {
            box.addView(t(Desk.loading ? "还在扫，稍等" : (q.length() > 0 ? "没搜到「" + q + "」" : "没有可显示的应用"), 9, C_SUB));
        } else if (shown >= limit) {
            box.addView(b("加载更多", new View.OnClickListener() {
                public void onClick(View v) {
                    limit += 60;
                    refill();
                }
            }), lp(-1, dp(36), 0));
        }
        LinearLayout r2 = row();
        r2.addView(b("刷新列表", new View.OnClickListener() {
            public void onClick(View v) {
                Desk.loaded = false;
                Desk.load(Home.this);
                render();
            }
        }), lp(0, dp(32), 1));
        r2.addView(b("看注入记录", new View.OnClickListener() {
            public void onClick(View v) {
                showSeen();
            }
        }), lp(0, dp(32), 1));
        box.addView(r2);
    }

    void sync() {
        synchronized (Desk.class) {
            for (int i = 0; i < Desk.ALL.size(); i++) {
                Desk.ALL.get(i).in = Cfg.allowPkg(Desk.ALL.get(i).pkg);
            }
        }
        render();
    }

    void search() {
        final EditText e = inp("包名或应用名关键字", q, false);
        new AlertDialog.Builder(this).setTitle("搜索应用").setView(e)
                .setPositiveButton("确定", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        q = e.getText().toString().trim();
                        render();
                    }
                }).setNegativeButton("清空", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        q = "";
                        render();
                    }
                }).show();
    }

    void showSeen() {
        String s = Cfg.read(new File(Cfg.DIR, "seen.txt"));
        if (s.length() == 0) {
            s = "还没有记录。注入到某个应用并打开过它之后，这里会出现包名。";
        }
        info("已注入过的应用", s);
    }

    void pageData() {
        File d = Cfg.dir(this);
        sec("全局配置与模板");
        body.addView(t("这个目录是模块自己的配置区，所有应用共用：" + d.getAbsolutePath(), 9, C_SUB));
        TextView p = t(d.getAbsolutePath(), 9, 0xFF4E6473);
        p.setTextIsSelectable(true);
        body.addView(p);

        LinearLayout r1 = row();
        r1.addView(acc("导出备份", new View.OnClickListener() {
            public void onClick(View v) {
                doExp();
            }
        }), lp(0, dp(34), 1));
        r1.addView(b("覆盖导入", new View.OnClickListener() {
            public void onClick(View v) {
                impPick(false);
            }
        }), lp(0, dp(34), 1));
        r1.addView(b("并存导入", new View.OnClickListener() {
            public void onClick(View v) {
                impPick(true);
            }
        }), lp(0, dp(34), 1));
        body.addView(r1);
        body.addView(t("覆盖：先写同名文件，换机恢复用。并存：文本按行合并，key=value 保留现有值只补缺的键，两份配置合并时用。", 9, C_SUB));

        sec("文件");
        File[] fs = d.listFiles();
        if (fs == null || fs.length == 0) {
            body.addView(t("这个目录还是空的，注入过一次就会有文件。", 10, C_SUB));
        } else {
            for (int i = 0; i < fs.length && i < 80; i++) {
                final File f = fs[i];
                if (f == null) {
                    continue;
                }
                LinearLayout line = row();
                LinearLayout c = col();
                c.addView(t(f.getName() + (f.isDirectory() ? "/" : ""), 12, C_TXT));
                c.addView(t(f.isDirectory() ? "目录" : Desk.kb(f.length()) + " · " + long2(f.lastModified()), 9, C_SUB));
                line.addView(c, lp(0, -2, 1));
                if (f.isFile() && f.length() < 512 * 1024) {
                    line.addView(b("编辑", new View.OnClickListener() {
                        public void onClick(View v) {
                            edit(f);
                        }
                    }), lp(-2, dp(30), 0));
                }
                body.addView(line);
            }
        }

        sec("脚本模板");
        body.addView(t("新应用第一次启动时用的默认脚本，就是下面这份。改完保存，下次注入到新应用时自动用。", 9, C_SUB));
        body.addView(b("编辑默认脚本", new View.OnClickListener() {
            public void onClick(View v) {
                File f = new File(Cfg.dir(Home.this), "main.txt");
                edit(f);
            }
        }), lp(0, dp(34), 1));
        body.addView(b("编辑默认钩子", new View.OnClickListener() {
            public void onClick(View v) {
                File f = new File(Cfg.dir(Home.this), "hook.txt");
                edit(f);
            }
        }), lp(0, dp(34), 1));
        body.addView(t("每个应用运行时的数据（搜到的结果、锁、书签、资源替换）存在那个应用自己的目录里，模块这边读不到，只能在该应用里操作或用它的备份。", 9, 0xFF4E6473));
    }

    String long2(long v) {
        try {
            return new java.text.SimpleDateFormat("MM-dd HH:mm", Locale.US).format(new java.util.Date(v));
        } catch (Throwable t) {
            return "?";
        }
    }

    void edit(final File f) {
        final EditText e = inp("", Cfg.read(f), true);
        e.setTextSize(11);
        ScrollView sv = new ScrollView(this);
        sv.addView(e, new LinearLayout.LayoutParams(-1, dp(240)));
        new AlertDialog.Builder(this).setTitle(f.getName()).setView(sv)
                .setPositiveButton("保存", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        try {
                            Io.atomicWrite(f, e.getText().toString().getBytes("UTF-8"));
                            toast("已保存 " + f.getName());
                            Cfg.load(Home.this);
                        } catch (Throwable t) {
                            toast("保存失败：" + t);
                        }
                    }
                }).setNeutralButton("复制", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        Io.copy(Home.this, e.getText().toString());
                        toast("已复制");
                    }
                }).setNegativeButton("取消", null).show();
    }

    void doExp() {
        toast("打包中…");
        Work.run(new Runnable() {
            public void run() {
                final String r = Backup.export(Home.this);
                H.post(new Runnable() {
                    public void run() {
                        if (r.startsWith("ERR")) {
                            toast("导出失败：" + r.substring(4));
                            return;
                        }
                        String[] p = r.split("\\|");
                        info("备份已生成", "文件数 " + p[1] + " · 大小 " + Desk.kb(Long.parseLong(p[2])) + "\n" + p[0]);
                    }
                });
            }
        }, "tyxy-home-exp");
    }

    void impPick(final boolean merge) {
        final ArrayList<String> ps = Backup.list(this);
        if (ps.size() == 0) {
            toast("没有备份文件。先导出一次，或把 zip 放进 Download/TYXY");
            return;
        }
        String[] nm = new String[ps.size()];
        for (int i = 0; i < ps.size(); i++) {
            String one = ps.get(i);
            int k = one.lastIndexOf('|');
            String path = k > 0 ? one.substring(0, k) : one;
            int s = path.lastIndexOf('/');
            long n = 0;
            try {
                n = Long.parseLong(k > 0 ? one.substring(k + 1) : "0");
            } catch (Throwable t) {
                n = 0;
            }
            nm[i] = (s >= 0 ? path.substring(s + 1) : path) + "  " + Desk.kb(n);
        }
        new AlertDialog.Builder(this).setTitle(merge ? "并存导入" : "覆盖导入").setItems(nm, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                String one = ps.get(w);
                int k = one.lastIndexOf('|');
                doImp(k > 0 ? one.substring(0, k) : one, merge);
            }
        }).show();
    }

    void doImp(final String path, final boolean merge) {
        toast("导入中…");
        Work.run(new Runnable() {
            public void run() {
                final String r = Backup.imp(Home.this, path, merge);
                H.post(new Runnable() {
                    public void run() {
                        if (r.startsWith("OK")) {
                            String[] p = r.split("\\|");
                            toast("导入完成：写入 " + p[1] + " 个，跳过 " + (p.length > 2 ? p[2] : "0") + " 个");
                            Cfg.load(Home.this);
                            render();
                        } else {
                            toast(r.startsWith("ERR") ? ("导入失败：" + r.substring(4)) : r);
                        }
                    }
                });
            }
        }, "tyxy-home-imp");
    }

    String uiGet(String key, String def) {
        try {
            String t = Cfg.read(new File(Cfg.dir(this), "ui.txt"));
            if (t == null) {
                return def;
            }
            String[] ls = t.split("\n");
            for (int i = 0; i < ls.length; i++) {
                int k = ls[i].indexOf('=');
                if (k > 0 && ls[i].substring(0, k).trim().equals(key)) {
                    return ls[i].substring(k + 1).trim();
                }
            }
        } catch (Throwable t2) {
        }
        return def;
    }

    void uiSet(String key, String v) {
        try {
            File f = new File(Cfg.dir(this), "ui.txt");
            String t = Cfg.read(f);
            StringBuilder b = new StringBuilder();
            boolean done = false;
            if (t != null && t.length() > 0) {
                String[] ls = t.split("\n");
                for (int i = 0; i < ls.length; i++) {
                    String ln = ls[i];
                    int k = ln.indexOf('=');
                    if (k > 0 && ln.substring(0, k).trim().equals(key)) {
                        b.append(key).append('=').append(v).append('\n');
                        done = true;
                    } else if (ln.trim().length() > 0) {
                        b.append(ln).append('\n');
                    }
                }
            }
            if (!done) {
                b.append(key).append('=').append(v).append('\n');
            }
            Cfg.save("ui.txt", b.toString());
        } catch (Throwable t3) {
        }
    }

    void pageSet() {
        sec("运行模式");
        body.addView(t(Mode.name(this) + " · " + Mode.sub(this), 11, C_ACC));
        body.addView(t("判定依据：" + Mode.why(this) + "。第一次打开自动判一次，之后不自己变，随时可以手切。三种模式不是三套软件，是同一套功能换走哪条通道。", 9, C_SUB));
        LinearLayout mrow = row();
        mrow.addView(b(Mode.isFull(this) ? "普通 ✓" : "普通", new View.OnClickListener() {
            public void onClick(View v) {
                Mode.set(Home.this, Mode.FULL);
                if (BallSvc.on) {
                    try {
                        stopService(new Intent(Home.this, BallSvc.class));
                    } catch (Throwable t) {
                    }
                    toast("已切到普通模式，顺手关掉桌面常驻球（两种球同时开会看到两颗）");
                } else {
                    toast("已切到普通模式：注入球只出现在勾选的应用里");
                }
                render();
            }
        }), lp(0, dp(32), 1));
        mrow.addView(b(Mode.isBox(this) ? "容器 ✓" : "容器", new View.OnClickListener() {
            public void onClick(View v) {
                Mode.set(Home.this, Mode.BOX);
                if (BallSvc.on) {
                    try {
                        stopService(new Intent(Home.this, BallSvc.class));
                    } catch (Throwable t) {
                    }
                    toast("已切到容器模式，顺手关掉桌面常驻球（容器里用注入球）");
                } else {
                    toast("已切到容器模式：球跟着容器里的应用走");
                }
                render();
            }
        }), lp(0, dp(32), 1));
        mrow.addView(b(Mode.isAble(this) ? "无障碍 ✓" : "无障碍", new View.OnClickListener() {
            public void onClick(View v) {
                Mode.set(Home.this, Mode.ABLE);
                if (!Perm.able(Home.this)) {
                    toast("已切到无障碍模式，还差开启无障碍服务");
                } else if (!BallSvc.on) {
                    toast("已切到无障碍模式：建议开下面的常驻球当入口");
                } else {
                    toast("已切到无障碍模式：桌面常驻球 + 无障碍点屏幕");
                }
                render();
            }
        }), lp(0, dp(32), 1));
        body.addView(mrow);
        LinearLayout mrow2 = row();
        mrow2.addView(b("重测", new View.OnClickListener() {
            public void onClick(View v) {
                Mode.set(Home.this, Mode.AUTO);
                toast("已按当前环境判断：" + Mode.name(Home.this));
                render();
            }
        }), lp(0, dp(32), 1));
        mrow2.addView(b("能用什么", new View.OnClickListener() {
            public void onClick(View v) {
                info("当前模式能做什么", Mode.name(Home.this) + "\n" + Mode.sub(Home.this) + "\n\n内存读写：" + Mode.route(Home.this, "mem") + "\n\n进程内 hook：" + Mode.route(Home.this, "hook") + "\n\n文件读写：" + Mode.route(Home.this, "fs") + "\n\nroot 通道：" + Mode.route(Home.this, "root") + "\n\nshell 通道：" + Mode.route(Home.this, "shell"));
            }
        }), lp(0, dp(32), 1));
        mrow2.addView(b("让已开的应用重读", new View.OnClickListener() {
            public void onClick(View v) {
                Cfg.put("cfg_rev", String.valueOf(System.currentTimeMillis()));
                toast("目标应用切回前台就会读到新设置，不用重装、不用重启手机");
            }
        }), lp(0, dp(32), 1));
        body.addView(mrow2);
        body.addView(t("三种模式的边界（别指望跨模式的特权）：\n· 普通：root + LSPosed，注入球只在你勾选的应用里出现，能读内存、能 hook、能直接改文件。\n· 容器：免 root，模块被容器塞进目标应用进程，hook 照用，但只能覆盖容器里装的应用，读不到别的应用私有目录。\n· 无障碍：免 root 免容器，没有注入球也没有 hook，靠桌面常驻球 + 无障碍点屏幕 + 悬浮窗 + Shizuku 干活。\n\n什么时候必须重启：容器里改「给哪个应用开模块」这类注入开关，要在容器里把那个应用关掉重开（容器机制决定的）；改球的大小透明度位置、改模式、改作用域、改注入总开关都不用重启，目标应用切回前台就读到了。", 9, C_SUB));

        sec("权限与保活");
        body.addView(t(Perm.text(this), 10, C_TXT));
        body.addView(t(Perm.hint(), 9, C_SUB));
        LinearLayout p1 = row();
        p1.addView(b(Perm.overlay(this) ? "悬浮窗 ✓" : "悬浮窗", new View.OnClickListener() {
            public void onClick(View v) {
                Perm.ask(Home.this, Perm.OVERLAY);
            }
        }), lp(0, dp(30), 1));
        p1.addView(b(Perm.able(this) ? "无障碍 ✓" : "无障碍", new View.OnClickListener() {
            public void onClick(View v) {
                Perm.ask(Home.this, Perm.ABLE);
            }
        }), lp(0, dp(30), 1));
        p1.addView(b(Perm.notify(this) ? "通知 ✓" : "通知", new View.OnClickListener() {
            public void onClick(View v) {
                Perm.ask(Home.this, Perm.NOTIFY);
            }
        }), lp(0, dp(30), 1));
        body.addView(p1);
        LinearLayout p2 = row();
        p2.addView(b(Perm.battery(this) ? "电池豁免 ✓" : "电池豁免", new View.OnClickListener() {
            public void onClick(View v) {
                Perm.ask(Home.this, Perm.BATTERY);
            }
        }), lp(0, dp(30), 1));
        p2.addView(b(Perm.storage(this) ? "文件读取 ✓" : "文件读取", new View.OnClickListener() {
            public void onClick(View v) {
                Perm.ask(Home.this, Perm.STORAGE);
            }
        }), lp(0, dp(30), 1));
        p2.addView(b("刷新状态", new View.OnClickListener() {
            public void onClick(View v) {
                render();
            }
        }), lp(-2, dp(30), 0));
        body.addView(p2);
        body.addView(t(Gate.text(this), 9, C_SUB));
        body.addView(t("三条通道互相独立：Shizuku 要装 Shizuku 应用并跑着，Dhizuku 要装好并激活成设备所有者，root 直接弹你自己的管理器。哪条通了就用哪条，都不通也不影响其他功能。下面三个按钮点一下就是申请那条通道。", 9, C_SUB));
        LinearLayout p3 = row();
        p3.addView(b("Shizuku", new View.OnClickListener() {
            public void onClick(View v) {
                if (!Shk.request(Home.this)) {
                    toast(Shk.last);
                } else {
                    toast("去 Shizuku 里点允许");
                }
                render();
            }
        }), lp(0, dp(30), 1));
        p3.addView(b(Dz.granted(this) ? "Dhizuku ✓" : "Dhizuku", new View.OnClickListener() {
            public void onClick(View v) {
                if (!Dz.request(Home.this)) {
                    toast(Dz.last);
                } else {
                    toast("去 Dhizuku 点允许");
                }
                render();
            }
        }), lp(0, dp(30), 1));
        p3.addView(b(Root.state == Root.OK ? "Root ✓" : "Root", new View.OnClickListener() {
            public void onClick(View v) {
                toast("正在叫 root，第一次请在管理器里点允许");
                Work.run(new Runnable() {
                    public void run() {
                        Root.ask();
                        Work.ui(new Runnable() {
                            public void run() {
                                toast(Root.last);
                                render();
                            }
                        });
                    }
                }, "tyxy-rootask");
            }
        }), lp(0, dp(30), 1));
        body.addView(p3);
        LinearLayout p4 = row();
        p4.addView(b("一键申请", new View.OnClickListener() {
            public void onClick(View v) {
                toast(Gate.ask(Home.this));
                render();
            }
        }), lp(0, dp(30), 1));
        p4.addView(b("通道说明", new View.OnClickListener() {
            public void onClick(View v) {
                info("三条通道", Gate.text(Home.this) + "\n\n" + Gate.hint() + "\n\n" + Shk.status(Home.this) + "\n\nShizuku 实测：" + Shk.probe() + "\nDhizuku 实测：" + (Dz.granted(Home.this) ? "可以执行" : "还没授权"));
            }
        }), lp(0, dp(30), 1));
        p4.addView(b("无障碍说明", new View.OnClickListener() {
            public void onClick(View v) {
                info("无障碍模式怎么用", Able.hint() + "\n\n" + Able.status() + "\n\n连上之后能做的事：点屏幕、按文字点控件、读界面文字、返回/回主页/最近任务/下拉通知、滚动。\n\nAI 接口：able.tap / able.click / able.find / able.text / able.key / able.scroll。\n脚本里：aTap / aClick / aFind / aText / aBack / aHome / aRecents / aScroll。");
            }
        }), lp(0, dp(30), 1));
        body.addView(p4);

        sec("诊断与作用域");
        body.addView(t("出问题先导日志：一份 txt 里带版本、机型、模式、权限、三条通道、自检、启动日志、崩溃、容器日志、作用域，直接发出来就行。", 9, C_SUB));
        LinearLayout dg1 = row();
        dg1.addView(b("导出日志", new View.OnClickListener() {
            public void onClick(View v) {
                toast(Diag2.export(Home.this));
            }
        }), lp(0, dp(30), 1));
        dg1.addView(b("看已有日志", new View.OnClickListener() {
            public void onClick(View v) {
                info("导出过的日志", Diag2.list());
            }
        }), lp(0, dp(30), 1));
        dg1.addView(b("清旧日志", new View.OnClickListener() {
            public void onClick(View v) {
                toast(Diag2.clearOld(5));
            }
        }), lp(-2, dp(30), 0));
        body.addView(dg1);
        LinearLayout dg2 = row();
        dg2.addView(b("看作用域", new View.OnClickListener() {
            public void onClick(View v) {
                info("模块作用域", Scope.dump() + "\n\n" + Scope.hint());
            }
        }), lp(0, dp(30), 1));
        dg2.addView(b("给应用开关", new View.OnClickListener() {
            public void onClick(View v) {
                input("作用域", "填包名，例如 com.tencent.tmgp.pubgmhd", "", new OnInput() {
                    public void ok(final String pkg) {
                        if (pkg.length() == 0) {
                            return;
                        }
                        String[] it = new String[]{"这个应用允许本模块注入", "这个应用不注入本模块", "取消限制（恢复全生效）"};
                        new AlertDialog.Builder(Home.this).setTitle(pkg).setItems(it, new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int w) {
                                if (w == 0) {
                                    toast(Scope.set(pkg, Scope.SELF, true) ? "已加入白名单" : "写失败");
                                } else if (w == 1) {
                                    toast(Scope.set(pkg, Scope.SELF, false) ? "已从白名单去掉" : "写失败");
                                } else {
                                    toast(Scope.clear(pkg) ? "已取消限制" : "没有这个文件");
                                }
                            }
                        }).show();
                    }
                });
            }
        }), lp(-2, dp(30), 0));
        body.addView(dg2);

        sec("文件与目录");
        body.addView(t(Fs.status(), 9, C_SUB));
        body.addView(t(Docs.status(), 9, C_SUB));
        LinearLayout f1 = row();
        f1.addView(b("授权一个目录", new View.OnClickListener() {
            public void onClick(View v) {
                Docs.ask(Home.this);
            }
        }), lp(0, dp(30), 1));
        f1.addView(b(Perm.storage(this) ? "所有文件 ✓" : "所有文件访问", new View.OnClickListener() {
            public void onClick(View v) {
                Perm.ask(Home.this, Perm.STORAGE);
            }
        }), lp(0, dp(30), 1));
        f1.addView(b("看公共目录", new View.OnClickListener() {
            public void onClick(View v) {
                info("/sdcard", Fs.ls("/sdcard"));
            }
        }), lp(-2, dp(30), 0));
        body.addView(f1);
        LinearLayout f2 = row();
        f2.addView(b("浏览目录", new View.OnClickListener() {
            public void onClick(View v) {
                input("浏览目录", "填绝对路径，例如 /sdcard/Download", "/sdcard/Download", new OnInput() {
                    public void ok(String p1) {
                        info(p1, Fs.ls(p1));
                    }
                });
            }
        }), lp(0, dp(30), 1));
        f2.addView(b("应用私有目录", new View.OnClickListener() {
            public void onClick(View v) {
                input("应用私有目录", "填包名，例如 com.tencent.tmgp.pubgmhd", "", new OnInput() {
                    public void ok(String pkg) {
                        if (pkg.length() == 0) {
                            return;
                        }
                        info("/data/data/" + pkg, Fs.status() + "\n\n" + Fs.ls("/data/data/" + pkg));
                    }
                });
            }
        }), lp(0, dp(30), 1));
        f2.addView(b("改文件", new View.OnClickListener() {
            public void onClick(View v) {
                fixDialog();
            }
        }), lp(-2, dp(30), 0));
        body.addView(f2);
        body.addView(t(Fix.hint(), 9, C_SUB));
        body.addView(t(Docs.hint(), 9, C_SUB));

        sec("功能面板");
        body.addView(t("模块自己的界面里不挂球（省一层遮挡），要看面板点下面这个，开在当前页上。目标应用里的球是另一颗，点它有同样效果。", 9, C_SUB));
        LinearLayout pnl = row();
        pnl.addView(b("打开功能面板", new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    Panel.attach(Home.this);
                    Panel.show();
                } catch (Throwable t) {
                    toast("开不了 " + t);
                }
            }
        }), lp(0, dp(30), 1));
        pnl.addView(b("面板打不开？", new View.OnClickListener() {
            public void onClick(View v) {
                info("面板打不开怎么查", "1. 面板是挂在当前界面上的，先确认没被键盘挡住：收起键盘再点。\n2. 目标应用里那颗球要出现，得在「应用」页勾上它、并且杀进程重开一次。\n3. 球出现了但点不开：设置页最下面「悬浮球」里把方式从「自动」改成「窗口内」或「系统窗」再试，两种都试一遍。\n4. 还不行就「诊断与作用域」→ 导出日志，里面带球的注入状态、位置、模式。");
            }
        }), lp(-2, dp(30), 0));
        body.addView(pnl);
        sec("AI 接口（MCP / HTTP）");
        body.addView(t("本机起一个 HTTP 接口，外部 AI 或脚本能直接调模块的全部能力（读内存、改文字、点屏幕、跑脚本）。状态：" + (Bridge.on ? ("在跑 · " + Bridge.urlLocal()) : "没开") + " · 口令 " + Bridge.pass() + " · 级别 " + Bridge.level, 9, C_SUB));
        LinearLayout ai1 = row();
        ai1.addView(b(Bridge.on ? "关掉接口" : "打开接口", new View.OnClickListener() {
            public void onClick(View v) {
                if (Bridge.on) {
                    Bridge.stop();
                    toast("接口已关");
                } else {
                    toast(Bridge.start());
                }
                recreate();
            }
        }), lp(0, dp(30), 1));
        ai1.addView(b("复制配置", new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    cm.setPrimaryClip(android.content.ClipData.newPlainText("tyxy", Bridge.confText()));
                    toast("配置已复制");
                } catch (Throwable t) {
                    toast("复制失败 " + t);
                }
            }
        }), lp(0, dp(30), 1));
        ai1.addView(b("怎么接", new View.OnClickListener() {
            public void onClick(View v) {
                info("AI 接口怎么接", "地址 " + Bridge.urlLocal() + "\n局域网 " + Bridge.urlLan() + "\n口令 " + Bridge.pass() + "\n级别 " + Bridge.level + "（0 只读 / 1 常规 / 2 全权）\n\n这是 HTTP + JSON，不是标准 MCP 协议。标准 MCP 客户端要接的话，用下面的配置起一个转发壳，把 tools/call 转成 POST /call。\n\nPOST /call\n{\"m\":\"sys.info\",\"p\":{}}\nHeader: Authorization: Bearer " + Bridge.pass() + "\n\n可用方法看 GET /methods。");
            }
        }), lp(-2, dp(30), 0));
        body.addView(ai1);
        LinearLayout ai2 = row();
        ai2.addView(b("接口日志", new View.OnClickListener() {
            public void onClick(View v) {
                info("接口日志", "命中 " + Bridge.hits + " 次 · 最近错误：" + (Bridge.lastErr.length() == 0 ? "无" : Bridge.lastErr) + "\n\nstartedAt " + Bridge.startedAt);
            }
        }), lp(0, dp(30), 1));
        ai2.addView(b("换端口", new View.OnClickListener() {
            public void onClick(View v) {
                input("端口", "1024-65535", String.valueOf(Bridge.port()), new OnInput() {
                    public void ok(String v2) {
                        try {
                            Bridge.setPort(Integer.parseInt(v2.trim()));
                            toast("端口改成 " + Bridge.port() + "，重开接口生效");
                        } catch (Throwable t) {
                            toast("端口不对");
                        }
                    }
                });
            }
        }), lp(0, dp(30), 1));
        ai2.addView(b("换口令", new View.OnClickListener() {
            public void onClick(View v) {
                input("口令", "至少 6 位", "", new OnInput() {
                    public void ok(String v2) {
                        try {
                            Bridge.setPass(v2.trim());
                            toast("口令已换");
                        } catch (Throwable t) {
                            toast("口令不对 " + t);
                        }
                    }
                });
            }
        }), lp(-2, dp(30), 0));
        body.addView(ai2);
        LinearLayout ai3 = row();
        ai3.addView(b("自测接口", new View.OnClickListener() {
            public void onClick(View v) {
                if (!Bridge.on) {
                    toast("接口没开");
                    return;
                }
                Work.run(new Runnable() {
                    public void run() {
                        String r;
                        java.net.HttpURLConnection c = null;
                        try {
                            c = (java.net.HttpURLConnection) new java.net.URL(Bridge.urlLocal() + "methods").openConnection();
                            c.setConnectTimeout(3000);
                            c.setReadTimeout(3000);
                            c.setRequestProperty("Authorization", "Bearer " + Bridge.pass());
                            int code = c.getResponseCode();
                            java.io.InputStream in = code < 400 ? c.getInputStream() : c.getErrorStream();
                            try {
                                byte[] buf = new byte[600];
                                int n = in == null ? 0 : in.read(buf);
                                r = "HTTP " + code + " · " + (n > 0 ? new String(buf, 0, n, "UTF-8") : "空");
                            } finally {
                                if (in != null) {
                                    try {
                                        in.close();
                                    } catch (Throwable e) {
                                    }
                                }
                            }
                        } catch (Throwable t) {
                            r = "连不上：" + t;
                        } finally {
                            if (c != null) {
                                c.disconnect();
                            }
                        }
                        final String rr = r;
                        Work.ui(new Runnable() {
                            public void run() {
                                info("接口自测", rr + "\n\n地址 " + Bridge.urlLocal() + "\n口令 " + Bridge.pass());
                            }
                        });
                    }
                }, "tyxy-api-self");
            }
        }), lp(0, dp(30), 1));
        ai3.addView(b("方法清单", new View.OnClickListener() {
            public void onClick(View v) {
                Work.run(new Runnable() {
                    public void run() {
                        String r;
                        java.net.HttpURLConnection c = null;
                        try {
                            c = (java.net.HttpURLConnection) new java.net.URL(Bridge.urlLocal() + "methods").openConnection();
                            c.setConnectTimeout(3000);
                            c.setReadTimeout(3000);
                            c.setRequestProperty("Authorization", "Bearer " + Bridge.pass());
                            java.io.InputStream in = c.getInputStream();
                            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                            try {
                                byte[] buf = new byte[4096];
                                int n;
                                while ((n = in.read(buf)) > 0) {
                                    bo.write(buf, 0, n);
                                }
                                r = new String(bo.toByteArray(), "UTF-8");
                            } finally {
                                try {
                                    in.close();
                                } catch (Throwable e) {
                                }
                            }
                        } catch (Throwable t) {
                            r = "拿不到：" + t;
                        } finally {
                            if (c != null) {
                                c.disconnect();
                            }
                        }
                        final String rr = r;
                        Work.ui(new Runnable() {
                            public void run() {
                                info("可用方法", rr);
                            }
                        });
                    }
                }, "tyxy-methods");
            }
        }), lp(-2, dp(30), 0));
        body.addView(ai3);
        sec("开关");
        body.addView(sw("注入总开关（关掉后所有应用都不注入，球也不出）", Cfg.enabled, "enabled"), lp(-1, -2, 0));
        body.addView(sw("开机自启脚本集", Cfg.autostart, "autostart"), lp(-1, -2, 0));
        body.addView(t("改完要重启目标应用才生效。模块关掉后所有注入都停，悬浮球也不会出现。", 9, C_SUB));

        sec("系统层 · 陀螺仪 · 值编码");
        body.addView(t("这三项在注入端的面板里能改细节，这里只给总开关。", 9, C_SUB));
        android.widget.Switch sw1 = sw("系统层：全屏接管，卡片外点一下就是点游戏一下", "1".equals(Cfg.get("syslayer", "0")), "syslayer");
        sw1.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(android.widget.CompoundButton btn, boolean v) {
                Cfg.put("syslayer", v ? "1" : "0");
                toast(v ? "已开：进目标应用后在面板设置里展开系统层" : "已关");
            }
        });
        body.addView(sw1, lp(-1, -2, 0));
        android.widget.Switch sw2 = sw("陀螺仪自瞄：往陀螺仪里叠加角速度推准星", "1".equals(Cfg.get("sensaim", "0")), "sensaim");
        sw2.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(android.widget.CompoundButton btn, boolean v) {
                Sens.aimOn = v;
                if (!v) {
                    Sens.aimDx = 0f;
                    Sens.aimDy = 0f;
                }
                Cfg.put("sensaim", v ? "1" : "0");
                toast(v ? "已开：偏移由脚本或透视交给 lock(dx,dy)" : "已关");
            }
        });
        body.addView(sw2, lp(-1, -2, 0));
        android.widget.Switch sw3 = sw("值编码：搜索和写值按 值×2+1 换算", "1".equals(Cfg.get("smi", "0")), "smi");
        sw3.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(android.widget.CompoundButton btn, boolean v) {
                Smi.set(v);
                toast(v ? ("已开：内存值 = 你填的值 × " + Smi.num(Smi.mul) + " + " + Smi.num(Smi.add)) : "已关");
            }
        });
        body.addView(sw3, lp(-1, -2, 0));
        body.addView(t("值编码的公式、陀螺仪的灵敏度和轴向互换都在注入面板 → 设置里，那里才看得到实时状态。", 9, C_SUB));

        sec("外观");
        body.addView(t("主题现在是「" + Theme.name() + "」。换一套，首页、注入面板、脚本窗口的强调色一起变；首页改完重进一次就全变。", 9, C_SUB));
        LinearLayout ap = row();
        ap.addView(b("换主题", new View.OnClickListener() {
            public void onClick(View v) {
                new AlertDialog.Builder(Home.this).setTitle("主题").setItems(Theme.NAMES, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        Theme.idx = w;
                        Theme.save();
                        Theme.apply();
                        applyColors();
                        toast("主题：" + Theme.name() + " · 重进首页生效");
                        recreate();
                    }
                }).show();
            }
        }), lp(0, dp(32), 1));
        ap.addView(b(Theme.anim ? "动画：开" : "动画：关", new View.OnClickListener() {
            public void onClick(View v) {
                Theme.anim = !Theme.anim;
                Theme.save();
                toast(Theme.anim ? "动画已开" : "动画已关");
                recreate();
            }
        }), lp(0, dp(32), 1));
        body.addView(ap);

        sec("悬浮球");
        body.addView(t("这里调的是「注入球」：注入进目标应用里的那颗。位置、大小、透明度、贴边都存在 config.txt，改完切回目标应用就读到了，不用重启应用。", 9, C_SUB));
        final boolean al = "1".equals(uiGet("always", "0"));
        body.addView(swUi("球丢了自动补挂（常显）", al, "always"), lp(-1, -2, 0));
        LinearLayout r0 = row();
        r0.addView(b("球：正常", new View.OnClickListener() {
            public void onClick(View v) {
                uiSet("ballL", "-1");
                uiSet("ballT", "-1");
                uiSet("thin", "0");
                toast("已恢复默认球");
            }
        }), lp(0, dp(32), 1));
        r0.addView(b("球：半透明小点", new View.OnClickListener() {
            public void onClick(View v) {
                uiSet("thin", "1");
                toast("下次注入用半透明小点");
            }
        }), lp(0, dp(32), 1));
        body.addView(r0);
        LinearLayout r0b = row();
        final int bsz = Cfg.getInt("ballsize", 46);
        r0b.addView(b("球大小 " + bsz, new View.OnClickListener() {
            public void onClick(View v) {
                int n = bsz >= 64 ? 40 : (bsz >= 54 ? 64 : (bsz >= 46 ? 54 : 46));
                Cfg.put("ballsize", String.valueOf(n));
                toast("球大小 " + n + "（重进目标应用生效）");
                recreate();
            }
        }), lp(0, dp(32), 1));
        final int bal = Cfg.getInt("ballalpha", 95);
        r0b.addView(b("球透明 " + bal + "%", new View.OnClickListener() {
            public void onClick(View v) {
                int n = bal >= 95 ? 78 : (bal >= 78 ? 58 : 95);
                Cfg.put("ballalpha", String.valueOf(n));
                toast("球透明度 " + n + "%");
                recreate();
            }
        }), lp(0, dp(32), 1));
        final boolean bsn = !"0".equals(Cfg.get("ballsnap", "1"));
        r0b.addView(b(bsn ? "拖完贴边" : "拖哪停哪", new View.OnClickListener() {
            public void onClick(View v) {
                Cfg.put("ballsnap", bsn ? "0" : "1");
                toast(bsn ? "松手就停在原地" : "松手自动贴到左右边");
                recreate();
            }
        }), lp(0, dp(32), 1));
        body.addView(r0b);
        body.addView(t("大球好点、小球挡视野；透明度低一点在游戏里更不碍眼。拖完贴边打开后，球松手会自动吸到左或右边缘，不会被手指挡在中间。长按球还有快捷菜单：打开面板、藏 30 秒、换大小、换透明度、回原位。", 9, C_SUB));
        final String sm = Cfg.get("sysmode", "auto");
        LinearLayout r1 = row();
        r1.addView(b("球方式：" + ("sys".equals(sm) ? "系统窗" : ("window".equals(sm) ? "窗口内" : "自动")), new View.OnClickListener() {
            public void onClick(View v) {
                String cur = Cfg.get("sysmode", "auto");
                String nx = "auto".equals(cur) ? "sys" : ("sys".equals(cur) ? "window" : "auto");
                Cfg.put("sysmode", nx);
                toast("auto".equals(nx) ? "自动：容器内和游戏里用系统悬浮窗，其它用窗口内球" : ("sys".equals(nx) ? "一律用系统悬浮窗球，最稳" : "只用窗口内球"));
                recreate();
            }
        }), lp(0, dp(32), 1));
        r1.addView(b("球去哪了", new View.OnClickListener() {
            public void onClick(View v) {
                info("球为什么看不到", Panel.ballWhy(Home.this));
            }
        }), lp(0, dp(32), 1));
        r1.addView(b("球回左上角", new View.OnClickListener() {
            public void onClick(View v) {
                Panel.resetBall();
                toast("位置已重置，重进目标应用就回来");
            }
        }), lp(0, dp(32), 1));
        body.addView(r1);
        body.addView(t("球方式：自动 = 检测到容器内或界面里有 SurfaceView（游戏、视频）就走系统悬浮窗，其它走窗口内。窗口内球被游戏画面盖住时换系统窗；系统窗球点开的面板也在系统窗里，游戏里照样能点。", 9, C_SUB));
        body.addView(t("常显：注入端每隔 1.5 秒查一次球还在不在，被别的窗口顶掉、被系统收走都会自动补挂。有些应用中途加载会盖住球，开了这个就不用等它加载完。", 9, C_SUB));
        body.addView(t("上面是注入球。下面这个是「常驻球」：靠悬浮窗权限浮在最上面，桌面、别的应用、容器界面都能看到，不注入任何应用，只用来出快捷菜单。无障碍模式靠它当入口；普通模式和容器模式里有注入球就够了，不用开常驻球 —— 两个同时开就会看到两颗球，这是两个不同的东西，不是 bug。", 9, C_SUB));
        body.addView(t("1".equals(Cfg.get("svcball", "0")) ? "常驻球：已开。目标应用里出现注入球时它会自动让位（6 秒内自动隐藏），不会两颗球叠着。"
                : "常驻球：没开。普通/容器模式建议保持关闭；只有无障碍模式才需要它。", 9, C_SUB));
        LinearLayout r9 = row();
        r9.addView(b(BallSvc.on ? "常驻球：开" : "常驻球：关", new View.OnClickListener() {
            public void onClick(View v) {
                if (BallSvc.on) {
                    try {
                        stopService(new Intent(Home.this, BallSvc.class));
                    } catch (Throwable t) {
                    }
                    toast("已关常驻球");
                } else {
                    if (!Perm.overlay(Home.this)) {
                        toast("先给悬浮窗权限");
                        try {
                            startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    android.net.Uri.parse("package:" + getPackageName())));
                        } catch (Throwable t) {
                        }
                        return;
                    }
                    try {
                        startService(new Intent(Home.this, BallSvc.class));
                        toast("常驻球已开，可拖动，点一下出菜单");
                    } catch (Throwable t) {
                        toast("起不来：" + t);
                    }
                }
                recreate();
            }
        }), lp(0, dp(32), 1));
        r9.addView(b("清掉常驻球位置", new View.OnClickListener() {
            public void onClick(View v) {
                Cfg.put("svc_ball_x", "8");
                Cfg.put("svc_ball_y", "300");
                toast("下次开球回到左上角");
            }
        }), lp(0, dp(32), 1));
        body.addView(r9);

        sec("默认值");
        body.addView(t("强锁间隔、网络快照上限这些默认值，注入端在对应页面也能改，这里改的是初始值。", 9, C_SUB));
        LinearLayout r3 = row();
        r3.addView(b("强锁 16ms", new View.OnClickListener() {
            public void onClick(View v) {
                Cfg.save("lock.txt", "strong=1\nms=16\nspread=0\n");
                toast("默认强锁 16ms");
            }
        }), lp(0, dp(32), 1));
        r3.addView(b("网络快照 4K", new View.OnClickListener() {
            public void onClick(View v) {
                Cfg.save("net.txt", "snap=4096\n");
                toast("默认快照 4K");
            }
        }), lp(0, dp(32), 1));
        body.addView(r3);

        sec("维护");
        LinearLayout r4 = row();
        r4.addView(b("清空崩溃日志", new View.OnClickListener() {
            public void onClick(View v) {
                new File(Cfg.dir(Home.this), "crash.txt").delete();
                new File(Cfg.dir(Home.this), "crash.old.txt").delete();
                toast("已清空");
            }
        }), lp(0, dp(32), 1));
        r4.addView(b("重置全部配置", new View.OnClickListener() {
            public void onClick(View v) {
                new AlertDialog.Builder(Home.this).setTitle("确认重置").setMessage("会删掉全局配置区的所有文件，包括脚本模板。各应用自己的数据不受影响。")
                        .setPositiveButton("重置", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int w) {
                                File[] fs = Cfg.dir(Home.this).listFiles();
                                if (fs != null) {
                                    for (int i = 0; i < fs.length; i++) {
                                        if (fs[i] != null && fs[i].isFile()) {
                                            fs[i].delete();
                                        }
                                    }
                                }
                                Cfg.load(Home.this);
                                toast("已重置");
                                render();
                            }
                        }).setNegativeButton("取消", null).show();
            }
        }), lp(0, dp(32), 1));
        body.addView(r4);
    }

    String pkgVer(String p) {
        try {
            return getPackageManager().getPackageInfo(p, 0).versionName;
        } catch (Throwable t) {
            return "";
        }
    }

    boolean pkgHas(String p) {
        try {
            getPackageManager().getPackageInfo(p, 0);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    void openInBox(String pkg) {
        try {
            android.content.Intent i = getPackageManager().getLaunchIntentForPackage("top.niunaijun.blackboxa64");
            if (i == null) {
                toast("没装容器，先装「蜥蜴免root修改器」");
                return;
            }
            i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
            i.putExtra("tyxy_open", pkg);
            startActivity(i);
        } catch (Throwable t) {
            toast("打不开容器：" + t.getMessage());
        }
    }

    void launchPkg(String p) {
        try {
            android.content.Intent i = getPackageManager().getLaunchIntentForPackage(p);
            if (i == null) {
                toast("没装，或者它没有桌面入口");
                return;
            }
            i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            toast("打不开：" + t.getMessage());
        }
    }

    android.widget.Switch sw(String label, boolean on, final String key) {
        android.widget.Switch s = new android.widget.Switch(this);
        s.setText(label);
        s.setTextColor(C_TXT);
        s.setTextSize(11.5f);
        s.setChecked(on);
        s.setPadding(dp(2), dp(5), dp(2), dp(5));
        s.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(android.widget.CompoundButton btn, boolean v) {
                Cfg.put(key, v ? "1" : "0");
                toast((v ? "已打开 " : "已关闭 ") + key);
            }
        });
        return s;
    }

    android.widget.Switch swUi(String label, boolean on, final String uiKey) {
        android.widget.Switch s = new android.widget.Switch(this);
        s.setText(label);
        s.setTextColor(C_TXT);
        s.setTextSize(11.5f);
        s.setChecked(on);
        s.setPadding(dp(2), dp(5), dp(2), dp(5));
        s.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(android.widget.CompoundButton btn, boolean v) {
                uiSet(uiKey, v ? "1" : "0");
                toast((v ? "已打开 " : "已关闭 ") + uiKey);
            }
        });
        return s;
    }

    String[] boxList() {
        try {
            File f = new File(android.os.Environment.getExternalStorageDirectory(), "LizardBox/container_list.txt");
            if (!f.isFile()) {
                return null;
            }
            byte[] bb = Io.readBytes(f);
            String all = new String(bb, "UTF-8");
            String[] ls = all.split("\n");
            java.util.ArrayList<String> hit = new java.util.ArrayList<String>();
            for (int i = 0; i < ls.length; i++) {
                if (ls[i].trim().length() > 0) {
                    hit.add(ls[i].trim());
                }
            }
            return hit.toArray(new String[hit.size()]);
        } catch (Throwable t) {
            return null;
        }
    }

    void pageBox() {
        boolean full = Mode.isFull(this);
        boolean h64a = pkgHas("top.niunaijun.blackboxa64");
        LinearLayout mc = col();
        mc.setPadding(dp(11), dp(9), dp(11), dp(9));
        mc.setBackground(bg(full ? 0xFF161B2A : 0xFF0E2A22, 10, full ? 0xFF2E3A5E : 0xFF2E6A55));
        TextView mt = t(full ? "普通模式 · 这一页用得上，但不是必须" : "容器模式 · 这一页就是你现在跑的东西", 11, full ? 0xFF8FD3FF : C_ACC);
        mt.setTypeface(Typeface.DEFAULT_BOLD);
        mc.addView(mt);
        mc.addView(t(full
                ? (h64a ? "你现在走普通（root）路线，注入、内存、脚本全开，不依赖容器。容器装了也能在这里看、能直接拉起，两条线互不影响，想用哪个用哪个。"
                        : "你现在走普通（root）路线，用不到容器。想多开、或者给没 root 的应用注入，自己装一个「蜥蜴免root修改器」（整合包 01-安装包 里）就行，装完这里自动出现入口和清单。")
                : "容器模式下读内存这类东西会被系统挡，模块会自动换成别的通道，功能不关。想换回完整能力：设置 → 运行模式 → 切普通。", 9, C_SUB));
        LinearLayout mr = row();
        mr.setPadding(0, dp(6), 0, 0);
        mr.addView(b("切到" + (full ? "容器" : "普通") + "模式", new View.OnClickListener() {
            public void onClick(View v) {
                Mode.set(Home.this, Mode.isFull(Home.this) ? Mode.BOX : Mode.FULL);
                toast("已切换，重新打开目标应用生效");
                render();
            }
        }), lp(0, dp(32), 1));
        LinearLayout.LayoutParams mlp = lp(0, dp(32), 1);
        mlp.leftMargin = dp(8);
        mr.addView(b("重新检测", new View.OnClickListener() {
            public void onClick(View v) {
                Mode.set(Home.this, Mode.AUTO);
                toast("已按当前环境重新判断：" + Mode.name(Home.this));
                render();
            }
        }), mlp);
        mc.addView(mr);
        body.addView(mc, lp(-1, -2, 0));

        sec("容器");
        String p64 = "top.niunaijun.blackboxa64";
        String p32 = "top.niunaijun.blackboxa32";
        boolean h64 = pkgHas(p64);
        boolean h32 = pkgHas(p32);
        String v64 = h64 ? pkgVer(p64) : "";
        String v32 = h32 ? pkgVer(p32) : "";
        body.addView(t("主应用 " + (h64 ? ("已装 v" + v64) : "没装"), 10, h64 ? C_TXT : 0xFFFF9A8A));
        body.addView(t("32 位内核 " + (h32 ? ("已装 v" + v32) : "没装（只跑 64 位应用可以不装）"), 10, h32 ? C_TXT : C_SUB));
        LinearLayout r0 = row();
        r0.addView(b("打开容器", new View.OnClickListener() {
            public void onClick(View v) {
                launchPkg("top.niunaijun.blackboxa64");
            }
        }), lp(0, dp(34), 1));
        r0.addView(b("打开 32 位", new View.OnClickListener() {
            public void onClick(View v) {
                launchPkg("top.niunaijun.blackboxa32");
            }
        }), lp(0, dp(34), 1));
        body.addView(r0);
        body.addView(t("容器里的密码、设备伪装、虚拟定位都在容器自己的设置页里，这里只做查看和跳转，不重复一套入口。", 9, C_SUB));

        sec("容器里装了什么");
        String[] ls = boxList();
        if (ls == null) {
            body.addView(t("还没有清单。去容器：维护 → 导出应用清单，导出后这里就能看到容器里每个空间装了哪些应用。", 9, C_SUB));
        } else {
            body.addView(t("共 " + ls.length + " 个条目，来自 LizardBox/container_list.txt。点一条直接让容器打开那个应用。", 9, C_SUB));
            int lim = ls.length < 30 ? ls.length : 30;
            for (int i = 0; i < lim; i++) {
                String line = ls[i];
                String[] ps = line.split("\\|");
                String pkg = ps.length > 0 ? ps[0] : line;
                String usr = ps.length > 1 ? ps[1] : "?";
                String name = ps.length > 2 ? ps[2] : pkg;
                final String fp = pkg;
                TextView row = b(name + "   空间 " + usr + "   " + pkg, new View.OnClickListener() {
                    public void onClick(View v) {
                        Io.copy(Home.this, fp);
                        openInBox(fp);
                        toast("已让容器直接打开它（容器 3.8 起支持）");
                    }
                });
                body.addView(row, lp(-1, -2, 0));
            }
            if (ls.length > lim) {
                body.addView(t("还有 " + (ls.length - lim) + " 条没显示，导出清单文件自己看全文。", 9, C_SUB));
            }
        }

        sec("设备伪装");
        String dev = "";
        try {
            File f = new File(android.os.Environment.getExternalStorageDirectory(), "Download/TYXY/device.cfg");
            if (f.isFile()) {
                java.io.FileInputStream in = new java.io.FileInputStream(f);
                byte[] bf = new byte[(int) Math.min(f.length(), 4096)];
                int n = in.read(bf);
                in.close();
                dev = n > 0 ? new String(bf, 0, n, "UTF-8") : "";
            }
        } catch (Throwable t) {
        }
        final String devTxt = dev;
        body.addView(t(devTxt.length() == 0 ? "没有配置。在容器：设置 → 设备信息 里改，改完这里同步显示。" : devTxt, 9, C_SUB));
        LinearLayout r2 = row();
        r2.addView(b("复制伪造配置", new View.OnClickListener() {
            public void onClick(View v) {
                Io.copy(Home.this, devTxt.length() == 0 ? "空" : devTxt);
                toast("已复制");
            }
        }), lp(0, dp(32), 1));
        r2.addView(b("打开容器设置", new View.OnClickListener() {
            public void onClick(View v) {
                launchPkg("top.niunaijun.blackboxa64");
                toast("进去后点底部「设置」");
            }
        }), lp(0, dp(32), 1));
        body.addView(r2);

        sec("容器日志");
        body.addView(t("容器出错时看这里，路径 LizardBox/log.txt。", 9, C_SUB));
        LinearLayout r3 = row();
        r3.addView(b("看最后 200 行", new View.OnClickListener() {
            public void onClick(View v) {
                info("容器日志（末尾）", tailBox(200));
            }
        }), lp(0, dp(32), 1));
        r3.addView(b("复制日志路径", new View.OnClickListener() {
            public void onClick(View v) {
                Io.copy(Home.this, new File(android.os.Environment.getExternalStorageDirectory(), "LizardBox/log.txt").getAbsolutePath());
                toast("已复制");
            }
        }), lp(0, dp(32), 1));
        body.addView(r3);
    }

    String tailBox(int lines) {
        try {
            File f = new File(android.os.Environment.getExternalStorageDirectory(), "LizardBox/log.txt");
            if (!f.isFile()) {
                return "还没有日志";
            }
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            long len = f.length();
            long skip = len > 200000 ? len - 200000 : 0;
            in.skip(skip);
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            byte[] bf = new byte[16384];
            int n;
            while ((n = in.read(bf)) > 0) {
                bo.write(bf, 0, n);
            }
            in.close();
            String all = new String(bo.toByteArray(), "UTF-8");
            String[] ls = all.split("\n");
            int st = ls.length > lines ? ls.length - lines : 0;
            StringBuilder sb = new StringBuilder();
            for (int i = st; i < ls.length; i++) {
                sb.append(ls[i]).append('\n');
            }
            return sb.toString();
        } catch (Throwable t) {
            return "读不到：" + t.getMessage();
        }
    }

    public void onBackPressed() {
        if (page != 0) {
            page = 0;
            render();
            if (scroll != null) {
                scroll.scrollTo(0, 0);
            }
            return;
        }
        super.onBackPressed();
    }

    void pageAbout() {
        sec("关于");
        TextView n = t("田园蜥蜴辅助", 16, C_ACC);
        n.setTypeface(Typeface.DEFAULT_BOLD);
        body.addView(n);
        body.addView(t("版本 v" + ver(), 11, C_TXT));
        body.addView(t("作者 田园蜥蜴", 11, C_TXT));
        TextView site = t("官方网站  " + SITE, 11, C_ACC);
        site.setPadding(0, dp(6), 0, 0);
        site.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                openUrl("http://" + SITE);
            }
        });
        body.addView(site);
        TextView mail = t("联系邮箱  " + MAIL, 11, C_ACC);
        mail.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                openMail(MAIL);
            }
        });
        body.addView(mail);
        body.addView(t("包名 " + getPackageName(), 9, C_SUB));
        body.addView(t("签名 " + Desk.fp(this), 9, C_SUB));
        body.addView(t("Android " + android.os.Build.VERSION.RELEASE + " · API " + android.os.Build.VERSION.SDK_INT + " · " + android.os.Build.MODEL, 9, C_SUB));
        sec("怎么用");
        body.addView(t("1. 在「应用」页勾上要注入的应用，杀掉它再打开。\n2. 目标应用里会出现一个圆形悬浮球，点开就是面板。\n3. 面板里的功能按页签排：内存、数据、文本、脚本、动作、进程、编辑、资源、钩子、预设、工具、网络、浏览、触发。\n4. 网页类应用注入后，页面右下还会多一个绿色渐变圆球（三条横线加一个点），点一下打开页面数据台，再点一下关掉，管数值、存储、Cookie、网络。按住拖动可以换位置，松手会自己贴边，位置会记住。\n5. 换手机或重装前，先在「数据」页导出备份。", 10, C_TXT));
        sec("边界");
        body.addView(t("容器内运行，不改系统、不需要 root。目标应用自己更新或加固后可能注入不上，属于正常。联机游戏的判定在服务器，本地改的值会被纠正。", 9, C_SUB));
        body.addView(t("本工具仅供学习研究，mod 他人应用可能违反其用户协议，风险自担。", 9, 0xFF4E6473));
    }

    static final String SITE = "nobady.bbroot.com";
    static final String MAIL = "tyxypoor@outlook.com";

    void openUrl(String u) {
        try {
            Intent it = new Intent(Intent.ACTION_VIEW);
            it.setData(android.net.Uri.parse(u));
            it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(it);
        } catch (Throwable t) {
            Io.copy(this, u);
            toast("没有可用浏览器，地址已复制");
        }
    }

    void openMail(String m) {
        try {
            Intent it = new Intent(Intent.ACTION_SENDTO);
            it.setData(android.net.Uri.parse("mailto:" + m));
            it.putExtra(Intent.EXTRA_SUBJECT, "田园蜥蜴辅助 v" + ver() + " 反馈");
            it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(it);
        } catch (Throwable t) {
            Io.copy(this, m);
            toast("没有可用邮箱应用，地址已复制");
        }
    }

    void info(String title, String txt) {
        TextView v = t(txt == null || txt.length() == 0 ? "（空）" : txt, 10, 0xFFC6D8E6);
        v.setTextIsSelectable(true);
        ScrollView sv = new ScrollView(this);
        sv.addView(v, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout wrap = col();
        wrap.setPadding(dp(10), dp(6), dp(10), dp(6));
        wrap.addView(sv, new LinearLayout.LayoutParams(-1, dp(300)));
        final String cp = txt;
        new AlertDialog.Builder(this).setTitle(title).setView(wrap)
                .setPositiveButton("复制", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        Io.copy(Home.this, cp);
                        toast("已复制");
                    }
                }).setNegativeButton("关闭", null).show();
    }

    interface OnInput {
        void ok(String s);
    }

    void input(String title, String hint, String def, final OnInput o) {
        final android.widget.EditText e = new android.widget.EditText(this);
        e.setHint(hint == null ? "" : hint);
        if (def != null) {
            e.setText(def);
        }
        e.setTextSize(13);
        LinearLayout w = col();
        w.setPadding(dp(12), dp(6), dp(12), dp(6));
        w.addView(e, new LinearLayout.LayoutParams(-1, -2));
        new AlertDialog.Builder(this).setTitle(title).setView(w)
                .setPositiveButton("确定", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int c) {
                        o.ok(e.getText() == null ? "" : e.getText().toString().trim());
                    }
                }).setNegativeButton("取消", null).show();
    }

    void fixDialog() {
        input("改文件", "填文件的绝对路径", "/sdcard/Download/TYXY/device.cfg", new OnInput() {
            public void ok(final String path) {
                if (path.length() == 0) {
                    return;
                }
                String[] items = new String[]{"看内容", "备份", "还原", "按 key 改值", "按文本替换"};
                new AlertDialog.Builder(Home.this).setTitle(path).setItems(items, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        if (w == 0) {
                            String s1 = Fs.read(path);
                            info(path, s1 == null ? "读不到（要特权或授权目录）" : s1);
                        } else if (w == 1) {
                            toast(Fix.bak(path));
                        } else if (w == 2) {
                            toast(Fix.restore(path));
                        } else if (w == 3) {
                            input("改值", "填 key，例如 quality", "", new OnInput() {
                                public void ok(final String k) {
                                    input("改成什么", "填新值，例如 3", "", new OnInput() {
                                        public void ok(String val) {
                                            toast(Fix.setKV(path, k, val));
                                        }
                                    });
                                }
                            });
                        } else {
                            input("找什么", "要替换掉的原文", "", new OnInput() {
                                public void ok(final String f) {
                                    input("换成什么", "替换成的新内容", "", new OnInput() {
                                        public void ok(String r) {
                                            toast(Fix.replace(path, f, r, false));
                                        }
                                    });
                                }
                            });
                        }
                    }
                }).show();
            }
        });
    }

    void toast(final String s) {
        try {
            H.post(new Runnable() {
                public void run() {
                    if (!isFinishing()) {
                        android.widget.Toast.makeText(Home.this, s, android.widget.Toast.LENGTH_SHORT).show();
                    }
                }
            });
        } catch (Throwable t) {
        }
    }
}
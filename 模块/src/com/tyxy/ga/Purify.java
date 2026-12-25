package com.tyxy.ga;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.io.File;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

public class Purify {
    public static final int HIDE = 1;
    public static final int BLOCK = 2;
    public static final int REQ = 3;
    public static final int RES = 4;

    public static volatile boolean on = true;
    public static volatile boolean out = false;
    public static volatile boolean keyblock = true;
    public static volatile int keyHits = 0;
    public static volatile int hits = 0;
    static volatile boolean done = false;
    static volatile boolean busy = false;
    static String pkg = "";
    static final java.util.ArrayList<String[]> R = new java.util.ArrayList<String[]>();

    public static String[] lines() {
        String[][] sp;
        synchronized (R) {
            sp = R.toArray(new String[R.size()][]);
        }
        String[] o = new String[sp.length];
        for (int i = 0; i < sp.length; i++) {
            String[] r = sp[i];
            if (r == null || r.length < 4) {
                o[i] = "";
                continue;
            }
            o[i] = r[0] + "\t" + r[1] + "\t" + r[2] + "\t" + r[3];
        }
        return o;
    }

    public static int count() {
        return R.size();
    }

    public static int countFor(String p) {
        int n = 0;
        synchronized (R) {
            for (int i = 0; i < R.size(); i++) {
                String[] r = R.get(i);
                if (r != null && ("*".equals(r[0]) || r[0].equals(p))) {
                    n++;
                }
            }
        }
        return n;
    }

    public static String at(int i) {
        if (i < 0 || i >= R.size()) {
            return "";
        }
        String[] r = R.get(i);
        return r[0] + " · " + name(Integer.parseInt(r[1])) + " · " + r[2];
    }

    public static String name(int t) {
        if (t == HIDE) {
            return "隐藏";
        }
        if (t == BLOCK) {
            return "拦跳转";
        }
        if (t == REQ) {
            return "拦请求";
        }
        if (t == RES) {
            return "改响应";
        }
        return "?";
    }

    public static synchronized void load(String p) {
        pkg = p == null ? "" : p;
        synchronized (R) {
            R.clear();
        }
        on = true;
        out = false;
        keyblock = true;
        try {
            if (Cfg.DIR == null) {
                return;
            }
            String t = Cfg.read(new File(Cfg.DIR, "purify.txt"));
            if (t == null || t.length() == 0) {
                return;
            }
            String[] ls = t.split("\n");
            for (int i = 0; i < ls.length; i++) {
                String ln = ls[i].replace("\r", "").trim();
                if (ln.length() == 0) {
                    continue;
                }
                if (ln.startsWith("on=")) {
                    on = "1".equals(ln.substring(3).trim());
                    continue;
                }
                if (ln.startsWith("out=")) {
                    out = "1".equals(ln.substring(4).trim());
                    continue;
                }
                if (ln.startsWith("keyblock=")) {
                    keyblock = "1".equals(ln.substring(9).trim());
                    continue;
                }
                String[] c = ln.split("\t");
                if (c.length < 3) {
                    continue;
                }
                synchronized (R) {
                    R.add(new String[]{c[0], c[1], c[2], c.length > 3 ? c[3] : ""});
                }
            }
        } catch (Throwable t2) {
        }
    }

    public static synchronized void save() {
        try {
            if (Cfg.DIR == null) {
                return;
            }
            StringBuilder b = new StringBuilder();
            b.append("on=").append(on ? "1" : "0").append("\n");
            b.append("out=").append(out ? "1" : "0").append("\n");
            b.append("keyblock=").append(keyblock ? "1" : "0").append("\n");
            for (int i = 0; i < R.size(); i++) {
                String[] r = R.get(i);
                b.append(r[0]).append("\t").append(r[1]).append("\t").append(r[2]).append("\t").append(r[3]).append("\n");
            }
            Cfg.save("purify.txt", b.toString());
        } catch (Throwable t) {
        }
    }

    public static synchronized void add(int type, String match, String extra) {
        if (match == null || match.trim().length() == 0) {
            return;
        }
        synchronized (R) {
            R.add(new String[]{pkg.length() == 0 ? "*" : pkg, String.valueOf(type), match.trim().replace("\t", " "), extra == null ? "" : extra});
        }
        save();
    }

    public static synchronized void addFor(String p, int type, String match, String extra) {
        if (match == null || match.trim().length() == 0) {
            return;
        }
        synchronized (R) {
            R.add(new String[]{p, String.valueOf(type), match.trim().replace("\t", " "), extra == null ? "" : extra});
        }
        save();
    }

    public static synchronized void del(int i) {
        if (i < 0 || i >= R.size()) {
            return;
        }
        synchronized (R) {
            if (i >= 0 && i < R.size()) {
                R.remove(i);
            }
        }
        save();
    }

    public static synchronized void setOn(boolean b) {
        on = b;
        save();
    }

    public static void wipe() {
        synchronized (R) {
            R.clear();
        }
        save();
    }

    public static String pack(String only) {
        StringBuilder b = new StringBuilder();
        b.append("# TYXY-RULES v1\n");
        for (int i = 0; i < R.size(); i++) {
            String[] r = R.get(i);
            if (!"*".equals(r[0]) && only != null && only.length() > 0 && !r[0].equals(only)) {
                continue;
            }
            b.append("*\t").append(r[1]).append('\t').append(r[2]).append('\t').append(r[3]).append('\n');
        }
        java.util.ArrayList<String> ar = Auth.rules;
        synchronized (ar) {
            for (int i = 0; i < ar.size(); i++) {
                b.append("K\t").append(ar.get(i)).append('\n');
            }
        }
        return b.toString();
    }

    public static int unpack(String text) {
        if (text == null || text.length() == 0) {
            return 0;
        }
        int n = 0;
        String[] ls = text.split("\n");
        for (int i = 0; i < ls.length; i++) {
            String ln = ls[i].trim();
            if (ln.length() == 0 || ln.startsWith("#")) {
                continue;
            }
            if (ln.startsWith("K\t")) {
                n += Auth.addRule(ln.substring(2).trim());
                continue;
            }
            String[] p = ln.split("\t");
            if (p.length < 3) {
                continue;
            }
            String ty = p[1].trim();
            String mt = p[2].trim();
            String ex = p.length > 3 ? p[3].trim() : "";
            int t;
            try {
                t = Integer.parseInt(ty);
            } catch (Throwable t1) {
                continue;
            }
            if (mt.length() == 0) {
                continue;
            }
            String ok = String.valueOf(t);
            boolean dup = false;
            for (int k = 0; k < R.size(); k++) {
                String[] r = R.get(k);
                if ("*".equals(r[0]) && r[1].equals(ok) && r[2].equals(mt)) {
                    dup = true;
                    break;
                }
            }
            if (dup) {
                continue;
            }
            synchronized (R) {
                R.add(new String[]{"*", ok, mt, ex});
            }
            n++;
        }
        if (n > 0) {
            save();
        }
        return n;
    }

    static boolean hit(int type, String s) {
        if (!on || s == null || s.length() == 0) {
            return false;
        }
        String ts = String.valueOf(type);
        boolean hitOne = false;
        synchronized (R) {
            try {
                for (int i = 0; i < R.size(); i++) {
                    String[] r = R.get(i);
                    if (r == null || r.length < 3) {
                        continue;
                    }
                    if (!"*".equals(r[0]) && !r[0].equals(pkg)) {
                        continue;
                    }
                    if (!ts.equals(r[1])) {
                        continue;
                    }
                    if (r[2].length() == 0) {
                        continue;
                    }
                    if (s.indexOf(r[2]) >= 0) {
                        hitOne = true;
                        break;
                    }
                }
            } catch (Throwable t) {
                hitOne = false;
            }
        }
        return hitOne;
    }

    public static void onShow(final Activity a) {
        if (a == null) {
            return;
        }
        if (!done) {
            done = true;
            install(a);
        }
        sweepLater(a);
    }

    static void install(final Activity a) {
        try {
            XposedBridge.hookAllMethods(Activity.class, "startActivity", new XC_MethodHook() {
                protected void beforeHookedMethod(MethodHookParam param) {
                    tryBlock(param, 0);
                }
            });
        } catch (Throwable t) {
        }
        try {
            XposedBridge.hookAllMethods(Activity.class, "startActivityForResult", new XC_MethodHook() {
                protected void beforeHookedMethod(MethodHookParam param) {
                    tryBlock(param, 0);
                }
            });
        } catch (Throwable t2) {
        }
        try {
            XposedBridge.hookAllMethods(android.content.ContextWrapper.class, "startActivity", new XC_MethodHook() {
                protected void beforeHookedMethod(MethodHookParam param) {
                    tryBlock(param, 0);
                }
            });
        } catch (Throwable t3) {
        }
        try {
            XposedBridge.hookAllMethods(java.net.URL.class, "openConnection", new XC_MethodHook() {
                protected void beforeHookedMethod(MethodHookParam param) {
                    try {
                        String u = String.valueOf(param.thisObject);
                        if (hit(REQ, u)) {
                            hits++;
                            param.setThrowable(new java.io.IOException("blocked"));
                        }
                    } catch (Throwable t) {
                    }
                }
            });
        } catch (Throwable t4) {
        }
        try {
            XposedBridge.hookAllMethods(android.app.Dialog.class, "show", new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam param) {
                    try {
                        Object o = param.thisObject;
                        if (o instanceof android.app.Dialog) {
                            final android.app.Dialog d = (android.app.Dialog) o;
                            View dv = d.getWindow() == null ? null : d.getWindow().getDecorView();
                            if (dv != null) {
                                dv.postDelayed(new Runnable() {
                                    public void run() {
                                        if (autoFill(d)) {
                                            return;
                                        }
                                        if (keyblock) {
                                            String tx = texts(d.getWindow().getDecorView(), 0);
                                            String lk = tx.toLowerCase(java.util.Locale.US);
                                            if (lk.indexOf("卡密") >= 0 || lk.indexOf("激活码") >= 0 || lk.indexOf("授权码") >= 0
                                                    || lk.indexOf("请输入激活") >= 0 || lk.indexOf("未激活") >= 0
                                                    || lk.indexOf("激活失败") >= 0 || lk.indexOf("licen") >= 0 && lk.indexOf("fail") >= 0) {
                                                keyHits++;
                                                try {
                                                    d.dismiss();
                                                } catch (Throwable tk) {
                                                }
                                                return;
                                            }
                                        }
                                        int n = scan(d.getWindow().getDecorView(), 0);
                                        if (n > 0) {
                                            try {
                                                d.dismiss();
                                            } catch (Throwable t) {
                                            }
                                        }
                                    }
                                }, 120);
                            }
                        }
                    } catch (Throwable t) {
                    }
                }
            });
        } catch (Throwable t5) {
        }
    }



    static android.widget.EditText findEdit(View v, int d) {
        if (v == null || d > 30) {
            return null;
        }
        try {
            if (v instanceof android.widget.EditText) {
                return (android.widget.EditText) v;
            }
            if (v instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) v;
                for (int i = 0; i < g.getChildCount() && i < 40; i++) {
                    android.widget.EditText e = findEdit(g.getChildAt(i), d + 1);
                    if (e != null) {
                        return e;
                    }
                }
            }
        } catch (Throwable t) {
        }
        return null;
    }

    static final String[] OKW = {"确定", "确认", "激活", "验证", "登录", "进入", "提交", "完成", "OK", "ok", "Confirm"};

    static View findOk(View v, int d) {
        if (v == null || d > 30) {
            return null;
        }
        try {
            if (v instanceof android.widget.Button || v instanceof TextView) {
                CharSequence c = ((TextView) v).getText();
                String s = c == null ? "" : c.toString().trim();
                boolean clickable = v.isClickable();
                for (int i = 0; i < OKW.length; i++) {
                    if (s.length() > 0 && s.length() < 10 && s.indexOf(OKW[i]) >= 0 && (clickable || v instanceof android.widget.Button)) {
                        return v;
                    }
                }
            }
            if (v instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) v;
                for (int i = 0; i < g.getChildCount() && i < 40; i++) {
                    View b = findOk(g.getChildAt(i), d + 1);
                    if (b != null) {
                        return b;
                    }
                }
            }
        } catch (Throwable t) {
        }
        return null;
    }

    static boolean autoFill(final android.app.Dialog d) {
        try {
            if (Auth.key == null || Auth.key.length() == 0) {
                return false;
            }
            View root = d.getWindow() == null ? null : d.getWindow().getDecorView();
            if (root == null) {
                return false;
            }
            final android.widget.EditText e = findEdit(root, 0);
            if (e == null) {
                return false;
            }
            e.setText(Auth.key);
            final View ok = findOk(root, 0);
            if (ok != null) {
                ok.postDelayed(new Runnable() {
                    public void run() {
                        try {
                            ok.performClick();
                        } catch (Throwable t) {
                        }
                    }
                }, 60);
            }
            keyHits++;
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    static String texts(View v, int d) {
        StringBuilder b = new StringBuilder();
        collect(v, d, b);
        return b.toString();
    }

    static void collect(View v, int d, StringBuilder b) {
        if (v == null || d > 30 || b.length() > 4000) {
            return;
        }
        try {
            if (v instanceof TextView) {
                CharSequence c = ((TextView) v).getText();
                if (c != null) {
                    b.append(c).append(" ");
                }
            }
            if (v instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) v;
                int n = g.getChildCount();
                if (n > 40) {
                    n = 40;
                }
                for (int i = 0; i < n; i++) {
                    collect(g.getChildAt(i), d + 1, b);
                }
            }
        } catch (Throwable t) {
        }
    }

    static void tryBlock(XC_MethodHook.MethodHookParam param, int x) {
        try {
            Intent it = null;
            for (int i = 0; i < param.args.length; i++) {
                if (param.args[i] instanceof Intent) {
                    it = (Intent) param.args[i];
                    break;
                }
            }
            if (it == null) {
                return;
            }
            String d = null;
            try {
                d = it.getDataString();
            } catch (Throwable t) {
            }
            String cp = null;
            try {
                cp = it.getComponent() == null ? null : it.getComponent().getPackageName();
            } catch (Throwable t2) {
            }
            if ((d != null && hit(BLOCK, d)) || (cp != null && hit(BLOCK, cp))) {
                hits++;
                param.setResult(null);
                return;
            }
            if (out && cp != null && cp.length() > 0 && pkg.length() > 0 && !cp.equals(pkg)) {
                boolean sys = cp.startsWith("com.android.settings") || cp.startsWith("com.android.permissioncontroller")
                        || cp.startsWith("com.google.android.packageinstaller") || cp.startsWith("com.android.packageinstaller")
                        || cp.startsWith("com.android.systemui") || cp.indexOf("chooser") >= 0;
                boolean share = false;
                try {
                    share = it.getAction() != null && it.getAction().startsWith("android.intent.action.SEND");
                } catch (Throwable ts) {
                }
                if (!sys && !share) {
                    hits++;
                    param.setResult(null);
                }
            }
        } catch (Throwable t3) {
        }
    }

    static void sweepLater(final Activity a) {
        try {
            final View root = a.getWindow().getDecorView();
            root.postDelayed(new Runnable() {
                public void run() {
                    sweep(a);
                }
            }, 400);
            root.postDelayed(new Runnable() {
                public void run() {
                    sweep(a);
                }
            }, 1400);
            root.postDelayed(new Runnable() {
                public void run() {
                    sweep(a);
                }
            }, 3200);
        } catch (Throwable t) {
        }
    }

    public static int sweep(Activity a) {
        if (!on || a == null || busy) {
            return 0;
        }
        busy = true;
        nodes = 0;
        t0 = System.currentTimeMillis();
        int n = 0;
        try {
            n = scan(a.getWindow().getDecorView(), 0);
        } catch (Throwable t) {
        }
        busy = false;
        return n;
    }

    static int nodes = 0;
    static long t0 = 0;

    static int scan(View v, int d) {
        if (v == null || d > 40) {
            return 0;
        }
        if (++nodes > 3000) {
            return 0;
        }
        if ((nodes & 31) == 0 && System.currentTimeMillis() - t0 > 90) {
            return 0;
        }
        int n = 0;
        try {
            String cn = v.getClass().getName();
            if (cn.startsWith("com.tyxy.ga")) {
                return 0;
            }
            if (hit(HIDE, cn)) {
                if (v.getVisibility() != View.GONE) {
                    v.setVisibility(View.GONE);
                    hits++;
                    n++;
                }
            } else if (v instanceof TextView) {
                CharSequence cs = ((TextView) v).getText();
                String tx = cs == null ? "" : cs.toString();
                if (tx.length() > 1 && tx.length() < 120 && hit(HIDE, tx)) {
                    if (v.getVisibility() != View.GONE) {
                        v.setVisibility(View.GONE);
                        hits++;
                        n++;
                    }
                }
            }
            if (v instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) v;
                int c = g.getChildCount();
                if (c > 200) {
                    c = 200;
                }
                for (int i = 0; i < c; i++) {
                    n += scan(g.getChildAt(i), d + 1);
                }
            }
        } catch (Throwable t) {
        }
        return n;
    }

    public static java.util.ArrayList<String[]> suspects(Activity a) {
        java.util.ArrayList<String[]> o = new java.util.ArrayList<String[]>();
        try {
            if (a == null) {
                return o;
            }
            collect(a.getWindow().getDecorView(), 0, o);
        } catch (Throwable t) {
        }
        return o;
    }

    static void collect(View v, int d, java.util.ArrayList<String[]> o) {
        if (v == null || d > 40 || o.size() >= 40) {
            return;
        }
        try {
            if (v instanceof TextView && v.getVisibility() == View.VISIBLE) {
                CharSequence cs = ((TextView) v).getText();
                String tx = cs == null ? "" : cs.toString().trim();
                if (tx.length() > 1 && tx.length() < 40) {
                    int w = v.getWidth();
                    int h = v.getHeight();
                    if (w > 0 && h > 0) {
                        o.add(new String[]{tx, v.getClass().getSimpleName()});
                    }
                }
            }
            if (v instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) v;
                int c = g.getChildCount();
                for (int i = 0; i < c && o.size() < 40; i++) {
                    collect(g.getChildAt(i), d + 1, o);
                }
            }
        } catch (Throwable t) {
        }
    }

    public static int preset() {
        String[] u = {
                "doubleclick.net", "googlesyndication.com", "adservice.google.com", "googleads.g.doubleclick.net",
                "gdt.qq.com", "e.qq.com", "pingfore.qq.com", "pgdt.gtimg.cn",
                "pangolin.snssdk.com", "pglstatp-toutiao.com", "ad.toutiao.com", "csjplatform.com",
                "api.ads.wps.cn", "cpro.baidu.com", "mobads.baidu.com", "mobads-logs.baidu.com",
                "sax.sina.com.cn", "log.mmstat.com", "umeng.com", "umengcloud.com", "umeng.co",
                "sdk.talkingdata.com", "tds.talkingdata.net", "adhoc.talkingdata.com",
                "applovin.com", "unityads.unity3d.com", "ironsrc.mobi", "vungle.com", "chartboost.com",
                "sigmob.com", "windadmob.com", "mintegral.com", "mobvista.com",
                "beizi.biz", "ksosdk.com", "zuiyou.com/ad", "admaster.com.cn", "miaozhen.com",
                "adx.", "/api/ad", "/advert", "splash-ad", "/adcfg", "/getad", "adconfig"
        };
        String[] j = {"market://details", "intent://", "taobao://", "alipays://platformapi",
                "openapp.jdmobile", "snssdk1128://", "kwai://", "tenvideo://", "youku://", "bilibili://",
                "sinaweibo://", "qqmusic://", "kugou://", "zhihu://", "douyin://"};
        int n = 0;
        int have = R.size();
        for (int i = 0; i < u.length; i++) {
            if (!exists("*", REQ, u[i])) {
                synchronized (R) {
                    R.add(new String[]{"*", String.valueOf(REQ), u[i], ""});
                }
                n++;
            }
        }
        for (int i = 0; i < j.length; i++) {
            if (!exists("*", BLOCK, j[i])) {
                synchronized (R) {
                    R.add(new String[]{"*", String.valueOf(BLOCK), j[i], ""});
                }
                n++;
            }
        }
        if (n > 0 || R.size() != have) {
            save();
        }
        return n;
    }

    static boolean exists(String p, int t, String m) {
        String ts = String.valueOf(t);
        synchronized (R) {
            for (int i = 0; i < R.size(); i++) {
                String[] r = R.get(i);
                if (r != null && r[0].equals(p) && r[1].equals(ts) && r[2].equals(m)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static String stat() {
        return "规则 " + R.size() + " 条 · 命中 " + hits + (on ? " · 开" : " · 关");
    }
}

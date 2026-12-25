package com.tyxy.ga;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import java.io.File;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

public class Desk {

    public static class App {
        public String pkg;
        public String label;
        public boolean in;
        public boolean inList;
        public boolean inWild;
        public boolean injected;
        public boolean denied;
        public String injectedAt;
        public boolean real;
        public int uid;
        public String why;

        public String state() {
            if (denied) {
                return "通配 · 已排除";
            }
            if (injected) {
                return "已注入 · 实测" + (injectedAt.length() > 0 ? " " + injectedAt : "");
            }
            if (inList) {
                return "已勾选 · 还没实测";
            }
            if (inWild) {
                return "通配 · 未确认";
            }
            return "不在作用域";
        }

        public int rank() {
            if (injected) {
                return 0;
            }
            if (inList) {
                return 1;
            }
            if (inWild) {
                return 2;
            }
            return 3;
        }
    }

    public static final ArrayList<App> ALL = new ArrayList<App>();
    public static boolean loaded;
    public static boolean loading;
    public static String err = "";
    public static int hidden = 0;
    public static String env = "";

    public static void load(final Activity a) {
        if (a == null || loading || loaded) {
            return;
        }
        loading = true;
        Thread t = new Thread(new Runnable() {
            public void run() {
                ArrayList<App> r = new ArrayList<App>();
                String e = "";
                int hh = 0;
                try {
                    PackageManager pm = a.getPackageManager();
                    Intent mi = new Intent(Intent.ACTION_MAIN);
                    mi.addCategory(Intent.CATEGORY_LAUNCHER);
                    java.util.List<ResolveInfo> rs = pm.queryIntentActivities(mi, 0);
                    String self = a.getPackageName();
                    for (int i = 0; i < rs.size(); i++) {
                        ResolveInfo ri = rs.get(i);
                        if (ri == null || ri.activityInfo == null) {
                            continue;
                        }
                        String p = ri.activityInfo.packageName;
                        if (p == null || p.equals(self) || p.equals(selfPkg())) {
                            continue;
                        }
                        boolean dup = false;
                        for (int k = 0; k < r.size(); k++) {
                            if (r.get(k).pkg.equals(p)) {
                                dup = true;
                                break;
                            }
                        }
                        if (dup) {
                            continue;
                        }
                        App ap = new App();
                        ap.pkg = p;
                        CharSequence cs = null;
                        try {
                            cs = ri.loadLabel(pm);
                        } catch (Throwable t3) {
                        }
                        ap.label = cs == null ? p : cs.toString();
                        ap.in = Cfg.allowPkg(p);
                        ap.denied = Cfg.denied(p);
                        ap.inWild = ap.in && ("*".equals(Cfg.allow) || Cfg.allow.length() == 0);
                        ap.inList = ap.in && !ap.inWild;
                        check(pm, ap);
                        if (!ap.real) {
                            hh++;
                        }
                        r.add(ap);
                    }
                    Collections.sort(r, new Comparator<App>() {
                        public int compare(App x, App y) {
                            if (x.rank() != y.rank()) {
                                return x.rank() - y.rank();
                            }
                            return x.label.compareToIgnoreCase(y.label);
                        }
                    });
                } catch (Throwable t2) {
                    e = String.valueOf(t2);
                }
                synchronized (Desk.class) {
                    ALL.clear();
                    ALL.addAll(r);
                    hidden = hh;
                    err = e;
                    loaded = true;
                    loading = false;
                }
                try {
                    env = seeEnv();
                } catch (Throwable t9) {
                    env = "";
                }
            }
        }, "tyxy-desk");
        t.setDaemon(true);
        t.start();
    }

    static void check(PackageManager pm, App ap) {
        try {
            android.content.pm.ApplicationInfo ai = pm.getApplicationInfo(ap.pkg, 0);
            ap.uid = ai.uid;
            if (ai.uid <= 0) {
                ap.why = "uid 异常";
                return;
            }
            String sd = ai.sourceDir;
            if (sd == null || sd.length() == 0) {
                ap.why = "没有安装路径";
                return;
            }
            File f = new File(sd);
            if (!f.exists()) {
                ap.why = "安装包不在这个系统里";
                return;
            }
            if (!f.canRead()) {
                ap.why = "安装包读不到";
                return;
            }
            if (f.length() < 4096) {
                ap.why = "安装包异常小";
                return;
            }
            ap.real = true;
        } catch (Throwable t) {
            ap.why = "查不到安装信息";
        }
    }

    static String seeEnv() {
        String f = String.valueOf(android.os.Build.FINGERPRINT).toLowerCase(java.util.Locale.US);
        String m = String.valueOf(android.os.Build.MODEL).toLowerCase(java.util.Locale.US);
        String all = f + " " + m;
        String[] kk = {"vmos", "lightos", "x8sandbox", "sandbox", "vmware", "virtual", "redfinger", "gvspace", "parallel", "duos"};
        for (int i = 0; i < kk.length; i++) {
            if (all.indexOf(kk[i]) >= 0) {
                return "这台机器看起来是虚拟机或多开环境（" + kk[i] + "）";
            }
        }
        return "";
    }

    public static App find(String pkg) {
        synchronized (Desk.class) {
            for (int i = 0; i < ALL.size(); i++) {
                if (ALL.get(i).pkg != null && ALL.get(i).pkg.equals(pkg)) {
                    return ALL.get(i);
                }
            }
        }
        return null;
    }

    public static int realCount() {
        int n = 0;
        synchronized (Desk.class) {
            for (int i = 0; i < ALL.size(); i++) {
                if (ALL.get(i).real) {
                    n++;
                }
            }
        }
        return n;
    }

    public static int injectedCount() {
        int n = 0;
        synchronized (Desk.class) {
            for (int i = 0; i < ALL.size(); i++) {
                if (ALL.get(i).injected) {
                    n++;
                }
            }
        }
        return n;
    }

    public static int wildCount() {
        int n = 0;
        synchronized (Desk.class) {
            for (int i = 0; i < ALL.size(); i++) {
                if (ALL.get(i).inWild) {
                    n++;
                }
            }
        }
        return n;
    }

    static long seenAt;
    static String seenKey = "";

    public static void bindSeen(Activity a) {
        long now = System.currentTimeMillis();
        String key = Cfg.allow + "|" + Cfg.deny;
        if (now - seenAt < 1200 && key.equals(seenKey)) {
            return;
        }
        seenAt = now;
        seenKey = key;
        ArrayList<String[]> sn = seen(a);
        int dum = 0;
        synchronized (Desk.class) {
            for (int i = 0; i < ALL.size(); i++) {
                App ap = ALL.get(i);
                ap.injected = false;
                ap.injectedAt = "";
                for (int k = 0; k < sn.size(); k++) {
                    if (sn.get(k)[0].equals(ap.pkg)) {
                        ap.injected = true;
                        ap.injectedAt = sn.get(k)[1];
                        break;
                    }
                }
            }
            Collections.sort(ALL, new Comparator<App>() {
                public int compare(App x, App y) {
                    if (x.rank() != y.rank()) {
                        return x.rank() - y.rank();
                    }
                    return x.label.compareToIgnoreCase(y.label);
                }
            });
        }
    }

    public static int keepInjected(Activity a) {
        ArrayList<String[]> sn = seen(a);
        StringBuilder b = new StringBuilder();
        int n = 0;
        for (int i = 0; i < sn.size(); i++) {
            String p = sn.get(i)[0];
            if (p == null || p.length() == 0 || p.equals(selfPkg())) {
                continue;
            }
            if (n > 0) {
                b.append(",");
            }
            b.append(p);
            n++;
        }
        if (n == 0) {
            return 0;
        }
        Cfg.put("packages", b.toString());
        Cfg.allow = b.toString();
        return n;
    }

    public static int scopeSize() {
        String cur = Cfg.get("packages", "*");
        if (cur == null || cur.length() == 0 || "*".equals(cur)) {
            return 0;
        }
        String[] s = cur.split(",");
        int n = 0;
        for (int i = 0; i < s.length; i++) {
            if (s[i].trim().length() > 0) {
                n++;
            }
        }
        return n;
    }

    public static boolean dirtyScope() {
        int n = scopeSize();
        if (n == 0) {
            return false;
        }
        int inj = injectedCount();
        int all = ALL.size();
        if (n > 12 && inj == 0) {
            return true;
        }
        return all > 10 && n > all / 2 && n > inj * 3;
    }

    public static int dedupe() {
        int fixed = 0;
        String cur = Cfg.get("packages", "*");
        if (cur != null && cur.length() > 0 && !"*".equals(cur)) {
            String[] s = cur.split(",");
            ArrayList<String> out = new ArrayList<String>();
            for (int i = 0; i < s.length; i++) {
                String x = s[i].trim();
                if (x.length() == 0 || out.contains(x)) {
                    fixed++;
                    continue;
                }
                out.add(x);
            }
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < out.size(); i++) {
                if (i > 0) {
                    b.append(",");
                }
                b.append(out.get(i));
            }
            Cfg.put("packages", b.toString());
            Cfg.allow = b.toString();
        }
        String dn = Cfg.get("deny", "");
        if (dn != null && dn.length() > 0) {
            String[] s = dn.split(",");
            ArrayList<String> out = new ArrayList<String>();
            for (int i = 0; i < s.length; i++) {
                String x = s[i].trim();
                if (x.length() == 0 || out.contains(x)) {
                    fixed++;
                    continue;
                }
                out.add(x);
            }
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < out.size(); i++) {
                if (i > 0) {
                    b.append(",");
                }
                b.append(out.get(i));
            }
            Cfg.put("deny", b.toString());
            Cfg.deny = b.toString();
        }
        return fixed;
    }

    public static int pruneNever(Activity a) {
        ArrayList<String[]> sn = seen(a);
        ArrayList<String> inj = new ArrayList<String>();
        for (int i = 0; i < sn.size(); i++) {
            String p = sn.get(i)[0];
            if (p != null && p.length() > 0 && !inj.contains(p)) {
                inj.add(p);
            }
        }
        String cur = Cfg.get("packages", "*");
        if (cur == null || cur.length() == 0 || "*".equals(cur)) {
            return 0;
        }
        String[] s = cur.split(",");
        ArrayList<String> keep = new ArrayList<String>();
        int cut = 0;
        for (int i = 0; i < s.length; i++) {
            String x = s[i].trim();
            if (x.length() == 0) {
                continue;
            }
            if (inj.contains(x) || x.equals(selfPkg())) {
                keep.add(x);
            } else {
                cut++;
            }
        }
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < keep.size(); i++) {
            if (i > 0) {
                b.append(",");
            }
            b.append(keep.get(i));
        }
        Cfg.put("packages", b.toString());
        Cfg.allow = b.toString();
        return cut;
    }

    public static int inCount() {
        int n = 0;
        synchronized (Desk.class) {
            for (int i = 0; i < ALL.size(); i++) {
                if (ALL.get(i).in) {
                    n++;
                }
            }
        }
        return n;
    }

    public static ArrayList<String[]> seen(Activity a) {
        ArrayList<String[]> r = new ArrayList<String[]>();
        try {
            String s = Cfg.read(new File(Cfg.dir(a), "seen.txt"));
            String[] ls = s.split("\n");
            for (int i = ls.length - 1; i >= 0; i--) {
                String line = ls[i] == null ? "" : ls[i].trim();
                if (line.length() == 0) {
                    continue;
                }
                String[] p = line.split("\\s+");
                if (p.length == 0 || p[0].length() == 0) {
                    continue;
                }
                r.add(new String[]{p[0], p.length > 1 ? p[p.length - 1] : ""});
            }
        } catch (Throwable t) {
        }
        return r;
    }

    public static void mark(String pkg) {
        try {
            File d = Cfg.DIR;
            if (d == null || pkg == null) {
                return;
            }
            File f = new File(d, "seen.txt");
            String old = Cfg.read(f);
            String[] ls = old.split("\n");
            for (int i = 0; i < ls.length; i++) {
                String l = ls[i] == null ? "" : ls[i].trim();
                if (l.length() == 0) {
                    continue;
                }
                String[] p = l.split("\\s+");
                if (p.length > 0 && p[0].equals(pkg)) {
                    return;
                }
            }
            String line = pkg + "  " + new java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.US).format(new java.util.Date());
            Cfg.append("seen.txt", line);
        } catch (Throwable t) {
        }
    }

    public static boolean open(Activity a, String pkg) {
        try {
            Intent it = a.getPackageManager().getLaunchIntentForPackage(pkg);
            if (it == null) {
                return false;
            }
            it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            a.startActivity(it);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static void scope(Activity a, String pkg, boolean on) {
        ArrayList<String> ls = new ArrayList<String>();
        String cur = Cfg.get("packages", "*");
        if (!"*".equals(cur) && cur.length() > 0) {
            String[] s = cur.split(",");
            for (int i = 0; i < s.length; i++) {
                String x = s[i].trim();
                if (x.length() > 0) {
                    ls.add(x);
                }
            }
        }
        boolean wild = "*".equals(cur) || cur.length() == 0;
        if (wild && on) {
            String dn = Cfg.get("deny", "");
            ArrayList<String> nd = new ArrayList<String>();
            if (dn.length() > 0) {
                String[] s2 = dn.split(",");
                for (int i = 0; i < s2.length; i++) {
                    String x = s2[i].trim();
                    if (x.length() > 0 && !x.equals(pkg)) {
                        nd.add(x);
                    }
                }
            }
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < nd.size(); i++) {
                if (i > 0) {
                    b.append(",");
                }
                b.append(nd.get(i));
            }
            Cfg.put("deny", b.toString());
            Cfg.deny = b.toString();
            synchronized (Desk.class) {
                for (int i = 0; i < ALL.size(); i++) {
                    App ap2 = ALL.get(i);
                    if (ap2.pkg.equals(pkg)) {
                        ap2.denied = false;
                        ap2.in = true;
                        ap2.inWild = true;
                        ap2.inList = false;
                    }
                }
            }
            return;
        }
        if (wild && !on) {
            String dn2 = Cfg.get("deny", "");
            String nd2 = dn2.length() == 0 ? pkg : (dn2 + "," + pkg);
            Cfg.put("deny", nd2);
            Cfg.deny = nd2;
            synchronized (Desk.class) {
                for (int i = 0; i < ALL.size(); i++) {
                    App ap3 = ALL.get(i);
                    if (ap3.pkg.equals(pkg)) {
                        ap3.denied = true;
                        ap3.in = false;
                        ap3.inWild = false;
                        ap3.inList = false;
                    }
                }
            }
            return;
        }
        if (false) {
            synchronized (Desk.class) {
                for (int i = 0; i < ALL.size(); i++) {
                    App ap = ALL.get(i);
                    if (ap.in) {
                        ls.add(ap.pkg);
                    }
                }
            }
            for (int i = 0; i < ls.size(); i++) {
                if (ls.get(i).equals(pkg)) {
                    ls.remove(i);
                    break;
                }
            }
        } else if (on) {
            boolean has = false;
            for (int i = 0; i < ls.size(); i++) {
                if (ls.get(i).equals(pkg)) {
                    has = true;
                    break;
                }
            }
            if (!has) {
                ls.add(pkg);
            }
        } else {
            for (int i = 0; i < ls.size(); i++) {
                if (ls.get(i).equals(pkg)) {
                    ls.remove(i);
                    break;
                }
            }
        }
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < ls.size(); i++) {
            if (b.length() > 0) {
                b.append(',');
            }
            b.append(ls.get(i));
        }
        String v = b.length() == 0 ? selfPkg() + ".none" : b.toString();
        Cfg.put("packages", v);
        synchronized (Desk.class) {
            for (int i = 0; i < ALL.size(); i++) {
                App ap = ALL.get(i);
                ap.in = Cfg.allowPkg(ap.pkg);
            }
        }
    }

    public static int lines(Activity a, String name) {
        try {
            if (a == null) {
                return 0;
            }
            String s = Cfg.read(new File(Io.dir(a), name));
            int n = 0;
            String[] ls = s.split("\n");
            for (int i = 0; i < ls.length; i++) {
                if (ls[i].trim().length() > 0) {
                    n++;
                }
            }
            return n;
        } catch (Throwable t) {
            return 0;
        }
    }

    public static long[] size(Activity a, File d) {
        long[] r = new long[2];
        try {
            File[] fs = d.listFiles();
            if (fs == null) {
                return r;
            }
            for (int i = 0; i < fs.length; i++) {
                File c = fs[i];
                if (c == null) {
                    continue;
                }
                if (c.isDirectory()) {
                    long[] sub = size(a, c);
                    r[0] += sub[0];
                    r[1] += sub[1];
                } else {
                    r[0]++;
                    r[1] += c.length();
                }
            }
        } catch (Throwable t) {
        }
        return r;
    }

    public static String kb(long n) {
        if (n < 1024) {
            return n + " B";
        }
        if (n < 1024 * 1024) {
            return (n / 1024) + " KB";
        }
        return (n / 1024 / 1024) + " MB";
    }

    static String selfPkg() {
        try {
            if (Panel.act != null) {
                return Panel.act.getPackageName();
            }
        } catch (Throwable t) {
        }
        try {
            if (Res.ctx() != null) {
                return Res.ctx().getPackageName();
            }
        } catch (Throwable t2) {
        }
        return "com.tyxy.ga";
    }

    static PackageInfo selfInfo(Activity a, int flags) {
        try {
            String p = Env.apkPath();
            if (p != null && p.length() > 0) {
                PackageInfo pi = a.getPackageManager().getPackageArchiveInfo(p, flags);
                if (pi != null) {
                    return pi;
                }
            }
        } catch (Throwable t) {
        }
        return null;
    }

    public static String ver(Activity a) {
        String v = Build.VER;
        if (v == null || v.length() == 0) {
            v = "";
        }
        int c = 0;
        PackageInfo pi = selfInfo(a, 0);
        if (pi != null) {
            c = pi.versionCode;
            if (v.length() == 0 && pi.versionName != null) {
                v = pi.versionName;
            }
        }
        if (v.length() == 0) {
            try {
                PackageInfo p2 = a.getPackageManager().getPackageInfo(a.getPackageName(), 0);
                v = p2.versionName;
                c = p2.versionCode;
            } catch (Throwable t) {
            }
        }
        if (v.length() == 0) {
            return "?";
        }
        return c > 0 ? v + " (" + c + ")" : v;
    }

    public static String fp(Activity a) {
        try {
            PackageInfo pi = selfInfo(a, PackageManager.GET_SIGNATURES);
            if (pi == null) {
                pi = a.getPackageManager().getPackageInfo(a.getPackageName(), PackageManager.GET_SIGNATURES);
            }
            if (pi.signatures == null || pi.signatures.length == 0) {
                return "?";
            }
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] h = md.digest(pi.signatures[0].toByteArray());
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < 8 && i < h.length; i++) {
                String s = Integer.toHexString(h[i] & 0xFF);
                if (s.length() == 1) {
                    b.append('0');
                }
                b.append(s);
            }
            return b.toString().toUpperCase();
        } catch (Throwable t) {
            return "?";
        }
    }

    public static String when() {
        try {
            String p = Env.apkPath();
            if (p != null && p.length() > 0) {
                long t = new java.io.File(p).lastModified();
                if (t > 0) {
                    return new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(new java.util.Date(t));
                }
            }
        } catch (Throwable t) {
        }
        return "?";
    }
}
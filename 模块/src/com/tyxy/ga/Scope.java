package com.tyxy.ga;

import android.os.Environment;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.util.ArrayList;

public class Scope {

    public static final String SELF = "com.tyxy.ga";

    public static File dir() {
        File d = new File(Environment.getExternalStorageDirectory(), "LizardBox/scope");
        return d;
    }

    static String[] boxPkgs() {
        return new String[]{"top.niunaijun.blackboxa64", "top.niunaijun.blackboxa32", "top.niunaijun.blackboxa", "com.tyxy.box"};
    }

    static ArrayList<File> roots() {
        ArrayList<File> o = new ArrayList<File>();
        try {
            File e = Environment.getExternalStorageDirectory();
            if (e != null) {
                o.add(e);
            }
        } catch (Throwable t) {
        }
        o.add(new File("/storage/emulated/0"));
        o.add(new File("/sdcard"));
        o.add(new File("/mnt/sdcard"));
        o.add(new File("/data/media/0"));
        return o;
    }

    public static ArrayList<File> cands(String rel) {
        ArrayList<File> o = new ArrayList<File>();
        ArrayList<File> rs = roots();
        for (int i = 0; i < rs.size(); i++) {
            o.add(new File(new File(rs.get(i), "LizardBox"), rel));
        }
        String[] ps = boxPkgs();
        for (int i = 0; i < ps.length; i++) {
            o.add(new File("/data/data/" + ps[i] + "/files/LizardBox/" + rel));
            o.add(new File("/data/user/0/" + ps[i] + "/files/LizardBox/" + rel));
        }
        return o;
    }

    public static String where() {
        ArrayList<File> cs = cands("xp_scope.txt");
        for (int i = 0; i < cs.size(); i++) {
            if (cs.get(i).isFile()) {
                return cs.get(i).getAbsolutePath();
            }
        }
        return "没找到";
    }

    public static File fileOf(String pkg) {
        if (pkg == null || pkg.length() == 0) {
            return null;
        }
        String nm = "scope/" + pkg.replace('/', '_') + ".txt";
        ArrayList<File> cs = cands(nm);
        for (int i = 0; i < cs.size(); i++) {
            if (cs.get(i).isFile()) {
                return cs.get(i);
            }
        }
        return new File(dir(), pkg.replace('/', '_') + ".txt");
    }

    static ArrayList<String> readLines(File f) {
        ArrayList<String> o = new ArrayList<String>();
        if (f == null || !f.isFile()) {
            return o;
        }
        try {
            FileInputStream in = new FileInputStream(f);
            byte[] b = new byte[(int) f.length()];
            int n = in.read(b);
            in.close();
            if (n <= 0) {
                return o;
            }
            String[] ls = new String(b, 0, n, "UTF-8").split("\n");
            for (int i = 0; i < ls.length; i++) {
                String t = ls[i].trim();
                if (t.length() > 0 && !t.startsWith("#")) {
                    o.add(t);
                }
            }
        } catch (Throwable t) {
        }
        return o;
    }

    public static ArrayList<String> get(String pkg) {
        if (pkg == null || pkg.length() == 0) {
            return new ArrayList<String>();
        }
        String nm = "scope/" + pkg.replace('/', '_') + ".txt";
        ArrayList<File> cs = cands(nm);
        for (int i = 0; i < cs.size(); i++) {
            if (cs.get(i).isFile()) {
                return readLines(cs.get(i));
            }
        }
        return new ArrayList<String>();
    }

    public static boolean restricted(String pkg) {
        if (pkg == null || pkg.length() == 0) {
            return false;
        }
        String nm = "scope/" + pkg.replace('/', '_') + ".txt";
        ArrayList<File> cs = cands(nm);
        for (int i = 0; i < cs.size(); i++) {
            if (cs.get(i).isFile()) {
                return true;
            }
        }
        return false;
    }

    public static java.io.File xpFile() {
        return new java.io.File(android.os.Environment.getExternalStorageDirectory(), "LizardBox/xp_scope.txt");
    }

    public static String xpValue() {
        ArrayList<File> cs = cands("xp_scope.txt");
        for (int i = 0; i < cs.size(); i++) {
            String v = xpOf(cs.get(i));
            if (v != null) {
                return v;
            }
        }
        return null;
    }

    static String xpOf(File f) {
        if (f == null || !f.isFile()) {
            return null;
        }
        ArrayList<String> ls = readLines(f);
        for (int i = 0; i < ls.size(); i++) {
            String t = ls.get(i);
            int p = t.indexOf('=');
            if (p > 0 && t.substring(0, p).trim().equals(SELF)) {
                return t.substring(p + 1).trim();
            }
        }
        return null;
    }

    static boolean inList(String v, String pkg) {
        if (v == null) {
            return true;
        }
        if ("*".equals(v)) {
            return true;
        }
        String[] it = v.split(",");
        for (int i = 0; i < it.length; i++) {
            String one = it[i].trim();
            int p = one.indexOf('@');
            if (p > 0) {
                one = one.substring(0, p);
            }
            if (one.equals(pkg)) {
                return true;
            }
        }
        return false;
    }

    public static String fp() {
        try {
            String v = xpValue();
            if (v == null) {
                return "无总表";
            }
            String t = v.trim();
            if ("*".equals(t)) {
                return "全放行";
            }
            if ("none".equals(t)) {
                return "全拦";
            }
            String[] it = t.split(",");
            int n = 0;
            for (int i = 0; i < it.length; i++) {
                if (it[i].trim().length() > 0) {
                    n++;
                }
            }
            int h = (t.hashCode() & 0xfffff);
            return n + " 项/" + Integer.toHexString(h);
        } catch (Throwable e) {
            return "读不到";
        }
    }

    public static boolean allowed(String pkg) {
        if (pkg == null || pkg.length() == 0) {
            return true;
        }
        if (!restricted(pkg)) {
            return inList(xpValue(), pkg);
        }
        ArrayList<String> ls = get(pkg);
        for (int i = 0; i < ls.size(); i++) {
            if (SELF.equals(ls.get(i))) {
                return true;
            }
        }
        return false;
    }

    public static String why(String pkg) {
        try {
            String v = xpValue();
            if (!restricted(pkg)) {
                if (v == null || v.length() == 0) {
                    return "总表空 -> 全放行";
                }
                if ("*".equals(v)) {
                    return "总表=* 全放行";
                }
                if ("none".equals(v)) {
                    return "总表=none 全拦";
                }
                boolean in = inList(v, pkg);
                String[] it = v.split(",");
                return "总表" + (in ? "命中" : "未命中") + " 共" + it.length + "项";
            }
            ArrayList<String> ls = get(pkg);
            boolean me = false;
            for (int i = 0; i < ls.size(); i++) {
                if (SELF.equals(ls.get(i))) {
                    me = true;
                    break;
                }
            }
            return "专属作用域" + ls.size() + "项" + (me ? " 含本模块" : " 不含本模块");
        } catch (Throwable t) {
            return "判定异常 " + t;
        }
    }

    public static boolean set(String pkg, String module, boolean on) {
        File d = dir();
        if (!d.exists()) {
            d.mkdirs();
        }
        File f = new File(d, pkg.replace('/', '_') + ".txt");
        ArrayList<String> ls = get(pkg);
        boolean has = false;
        for (int i = 0; i < ls.size(); i++) {
            if (ls.get(i).equals(module)) {
                has = true;
                if (!on) {
                    ls.remove(i);
                }
                break;
            }
        }
        if (on && !has) {
            ls.add(module);
        }
        try {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < ls.size(); i++) {
                sb.append(ls.get(i)).append("\n");
            }
            FileOutputStream o = new FileOutputStream(f);
            OutputStreamWriter w = new OutputStreamWriter(o, "UTF-8");
            w.write(sb.toString());
            w.flush();
            w.close();
            o.close();
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static String xpDump() {
        File f = xpFile();
        if (!f.isFile()) {
            return "";
        }
        ArrayList<String> ls = readLines(f);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ls.size(); i++) {
            sb.append(ls.get(i)).append('\n');
        }
        return sb.toString();
    }

    public static String xpState() {
        String v = xpValue();
        if (v == null || v.length() == 0) {
            return "all";
        }
        if ("*".equals(v)) {
            return "all";
        }
        if ("none".equals(v)) {
            return "none";
        }
        return "list:" + v.split(",").length;
    }

    static ArrayList<String> allPkgs(String except) {
        ArrayList<String> out = new ArrayList<String>();
        try {
            android.content.Context c = Res.ctx();
            if (c == null) {
                return out;
            }
            java.util.List<android.content.pm.ApplicationInfo> as =
                    c.getPackageManager().getInstalledApplications(0);
            for (int i = 0; i < as.size(); i++) {
                String pn = as.get(i).packageName;
                if (pn == null || pn.equals(except)) {
                    continue;
                }
                if (pn.equals("android") || pn.startsWith("com.android.")) {
                    continue;
                }
                out.add(pn + "@0");
            }
        } catch (Throwable t) {
        }
        return out;
    }

    public static java.util.HashSet<String> installed() {
        java.util.HashSet<String> out = new java.util.HashSet<String>();
        try {
            android.content.Context c = Res.ctx();
            if (c == null) {
                return out;
            }
            java.util.List<android.content.pm.ApplicationInfo> as =
                    c.getPackageManager().getInstalledApplications(0);
            for (int i = 0; i < as.size(); i++) {
                out.add(as.get(i).packageName);
            }
        } catch (Throwable t) {
        }
        return out;
    }

    public static ArrayList<String> ghost() {
        ArrayList<String> out = new ArrayList<String>();
        java.util.HashSet<String> inst = installed();
        if (inst.size() == 0) {
            return out;
        }
        String v = xpValue();
        if (v != null && v.length() > 0 && !"*".equals(v) && !"none".equals(v)) {
            String[] a = v.split(",");
            for (int i = 0; i < a.length; i++) {
                String pk = a[i].trim();
                int at = pk.indexOf('@');
                if (at > 0) {
                    pk = pk.substring(0, at);
                }
                if (pk.length() > 0 && !inst.contains(pk) && !out.contains(pk)) {
                    out.add(pk);
                }
            }
        }
        File d = dir();
        File[] fs = d == null ? null : d.listFiles();
        if (fs != null) {
            for (int i = 0; i < fs.length; i++) {
                String n = fs[i].getName();
                if (!n.endsWith(".txt") || fs[i].isDirectory()) {
                    continue;
                }
                String pk = n.substring(0, n.length() - 4);
                if (pk.length() > 0 && !inst.contains(pk) && !out.contains(pk)) {
                    out.add(pk);
                }
            }
        }
        return out;
    }

    public static String prune() {
        File f = xpFile();
        if (!f.isFile()) {
            return "没有作用域总表，不需要清理";
        }
        java.util.HashSet<String> inst = installed();
        if (inst.size() == 0) {
            return "读不到已装应用，先别清理";
        }
        ArrayList<String> ls = readLines(f);
        StringBuilder sb = new StringBuilder();
        int rm = 0;
        for (int i = 0; i < ls.size(); i++) {
            String line = ls.get(i).trim();
            int k = line.indexOf('=');
            if (k <= 0) {
                if (line.length() > 0) {
                    sb.append(line).append('\n');
                }
                continue;
            }
            String pk = line.substring(0, k).trim();
            String val = line.substring(k + 1).trim();
            if ("*".equals(val) || "none".equals(val) || val.length() == 0) {
                sb.append(pk).append('=').append(val).append('\n');
                continue;
            }
            String[] items = val.split(",");
            StringBuilder keep = new StringBuilder();
            for (int j = 0; j < items.length; j++) {
                String it = items[j].trim();
                if (it.length() == 0) {
                    continue;
                }
                String base = it;
                int at = base.indexOf('@');
                if (at > 0) {
                    base = base.substring(0, at);
                }
                if (!inst.contains(base)) {
                    rm++;
                    continue;
                }
                if (keep.length() > 0) {
                    keep.append(',');
                }
                keep.append(it);
            }
            sb.append(pk).append('=').append(keep.toString()).append('\n');
        }
        if (rm == 0) {
            return "作用域里没有失效的包，不用清";
        }
        try {
            FileOutputStream o = new FileOutputStream(f, false);
            o.write(sb.toString().getBytes("UTF-8"));
            o.close();
            return "已清掉 " + rm + " 个失效包名（这些包在本机没装）";
        } catch (Throwable t) {
            return "清理失败：" + t;
        }
    }

    static boolean writeXp(ArrayList<String> list) {
        File f = xpFile();
        try {
            File d = f.getParentFile();
            if (d != null && !d.exists()) {
                d.mkdirs();
            }
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < list.size(); i++) {
                sb.append(list.get(i)).append('\n');
            }
            FileOutputStream o = new FileOutputStream(f, false);
            o.write(sb.toString().getBytes("UTF-8"));
            o.close();
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean xpAll(boolean on) {
        ArrayList<String> list = new ArrayList<String>();
        list.add(SELF + "=" + (on ? "*" : "none"));
        return writeXp(list);
    }

    public static boolean xpSet(String pkg, boolean on) {
        if (pkg == null || pkg.length() == 0) {
            return false;
        }
        String cur = xpOf(xpFile());
        boolean all = cur == null || cur.length() == 0 || "*".equals(cur);
        ArrayList<String> list = new ArrayList<String>();
        if (!all && !"none".equals(cur)) {
            String[] it = cur.split(",");
            for (int i = 0; i < it.length; i++) {
                String one = it[i].trim();
                if (one.length() > 0) {
                    list.add(one);
                }
            }
        } else if (all && !on) {
            list.addAll(allPkgs(pkg));
        }
        String hit = null;
        for (int i = 0; i < list.size(); i++) {
            String one = list.get(i);
            String pn = one;
            int q = pn.indexOf('@');
            if (q > 0) {
                pn = pn.substring(0, q);
            }
            if (pn.equals(pkg)) {
                hit = one;
                break;
            }
        }
        if (on) {
            if (hit == null) {
                list.add(pkg + "@0");
            }
        } else {
            if (hit != null) {
                list.remove(hit);
            }
        }
        ArrayList<String> out = new ArrayList<String>();
        if (list.size() == 0) {
            out.add(SELF + "=none");
        } else {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) {
                    sb.append(',');
                }
                sb.append(list.get(i));
            }
            out.add(SELF + "=" + sb.toString());
        }
        return writeXp(out);
    }

    public static boolean clear(String pkg) {
        File f = new File(dir(), pkg.replace('/', '_') + ".txt");
        return f.exists() && f.delete();
    }

    public static String dump() {
        File d = dir();
        File[] fs = d.listFiles();
        if (fs == null || fs.length == 0) {
            return "按应用单独设的：无（" + source() + "）";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fs.length; i++) {
            String nm = fs[i].getName();
            if (!nm.endsWith(".txt")) {
                continue;
            }
            String pkg = nm.substring(0, nm.length() - 4);
            ArrayList<String> ls = get(pkg);
            sb.append(pkg).append("：");
            if (ls.size() == 0) {
                sb.append("（这个应用不注入任何模块）");
            } else {
                for (int k = 0; k < ls.size(); k++) {
                    if (k > 0) {
                        sb.append(", ");
                    }
                    sb.append(ls.get(k));
                }
            }
            sb.append("\n");
        }
        return sb.length() == 0 ? "按应用单独设的：无（" + source() + "）" : sb.toString() + "\n" + source();
    }

    public static String source() {
        String v = xpValue();
        if (v == null) {
            return "容器/设置页里没给本模块设过作用域（默认全生效）";
        }
        if ("*".equals(v)) {
            return "容器/设置页里设的是「全部应用」";
        }
        return "容器/设置页里设的限定列表：" + v;
    }

    public static String hint() {
        return "作用域 = 哪些应用让哪个模块生效，和 LSPosed 里的勾选一个意思。规则存在共享目录 LizardBox/scope/<包名>.txt，一行一个模块包名；没这个文件就是不限制。模块注入前会读它，容器里的 32 位也会读同一份，所以两边设置是同一份，不会打架。";
    }
}
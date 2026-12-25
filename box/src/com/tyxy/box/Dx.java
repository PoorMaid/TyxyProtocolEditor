package com.tyxy.box;

import android.os.Environment;

import java.io.File;
import java.util.ArrayList;

final class Dx {

    static final int OK = 0;
    static final int NOT_IN = 1;
    static final int UNEXPECTED = 2;
    static final int NO_LOG = 3;
    static final int NOT_INST = 4;
    static final int MOD_OFF = 5;
    static final int OWN_BLOCK = 6;
    static final int OWN_FORCE = 7;
    static final int UNKNOWN = 8;

    static final int DIRS = 400;

    static final class Hit {
        boolean found;
        boolean skipped;
        boolean ok;
        boolean ui;
        long ts;
        int lines;
        String dir = "";
        String last = "";
        String why = "";
        String bad = "";
    }

    static final class Row {
        String pkg = "";
        String label = "";
        String space = "";
        String grp = "";
        String tpls = "";
        String abi = "";
        String ownBody = "";
        String raw = "";
        String mirror = "";
        String ver = "";
        int user;
        int inst;
        int v = UNKNOWN;
        boolean installed;
        boolean modOn;
        boolean hasOwn;
        boolean ownGa;
        boolean[] want = new boolean[3];
        Hit hit = new Hit();
    }

    private Dx() {
    }

    static File root() {
        return new File(Environment.getExternalStorageDirectory(), "Download/TYXY");
    }

    static File[] dirs() {
        try {
            File[] all = root().listFiles();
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

    static Hit scan(String pkg) {
        Hit h = new Hit();
        if (pkg == null || pkg.length() == 0) {
            return h;
        }
        File[] ds = dirs();
        int n = 0;
        for (int i = 0; i < ds.length && n < DIRS; i++) {
            File bf = new File(ds[i], "boot.txt");
            if (!bf.isFile() || bf.length() == 0) {
                continue;
            }
            n++;
            eat(h, pkg, Logs.read(bf), ds[i], bf);
            File uf = new File(ds[i], "ui.txt");
            if (uf.isFile() && uf.length() > 0) {
                String[] ul = Logs.read(uf).split("\n");
                for (int j = 0; j < ul.length; j++) {
                    if (pkg.equals(pkgOfToken(ul[j]))) {
                        h.ui = true;
                        break;
                    }
                }
            }
        }
        return h;
    }

    static void eat(Hit h, String pkg, String tx, File d, File f) {
        if (tx == null || tx.length() == 0) {
            return;
        }
        long mt = f.lastModified();
        String[] ls = tx.split("\n");
        for (int i = 0; i < ls.length; i++) {
            String line = ls[i].trim();
            if (line.length() == 0) {
                continue;
            }
            if (!hasPkg(line, pkg)) {
                continue;
            }
            eatOne(h, pkg, line, d.getName(), mt);
        }
    }

    static boolean hasPkg(String line, String pkg) {
        int from = 0;
        int n = 0;
        while (from < line.length() && n < 5) {
            int sp = line.indexOf(' ', from);
            String t = sp < 0 ? line.substring(from) : line.substring(from, sp);
            if (pkg.equals(t)) {
                return true;
            }
            if (sp < 0) {
                break;
            }
            from = sp + 1;
            n++;
        }
        return false;
    }

    static String pkgOfToken(String line) {
        int from = 0;
        int n = 0;
        while (from < line.length() && n < 5) {
            int sp = line.indexOf(' ', from);
            String t = sp < 0 ? line.substring(from) : line.substring(from, sp);
            if (t.length() > 0) {
                int dot = t.indexOf('.');
                if (dot > 0 && dot < t.length() - 2) {
                    boolean ok = true;
                    for (int i = 0; i < t.length(); i++) {
                        char c = t.charAt(i);
                        if (!((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')
                                || c == '.' || c == '_' || c == '@')) {
                            ok = false;
                            break;
                        }
                    }
                    if (ok) {
                        int at = t.indexOf('@');
                        return at > 0 ? t.substring(0, at) : t;
                    }
                }
            }
            if (sp < 0) {
                break;
            }
            from = sp + 1;
            n++;
        }
        return null;
    }

    static void eatOne(Hit h, String pkg, String line, String dn, long mt) {
        h.found = true;
        h.lines++;
        h.dir = dn;
        if (mt > h.ts) {
            h.ts = mt;
        }
        h.last = line;
        int q = line.indexOf(pkg);
        String step = q < 0 ? "" : line.substring(q + pkg.length()).trim();
        if (step.startsWith("scope skip")) {
            h.skipped = true;
            h.why = field(step, "scope skip");
        } else if (step.startsWith("scope ok")) {
            h.ok = true;
            h.why = field(step, "scope ok");
        } else if (step.startsWith("scope")) {
            h.ok = true;
        } else if (!Logs.isBad(line)) {
            h.ok = true;
        } else if (h.bad.length() == 0) {
            h.bad = line;
        }
    }

    static java.util.HashMap<String, Hit> all() {
        return all(DIRS);
    }

    static java.util.HashMap<String, Hit> all(int maxDir) {
        java.util.HashMap<String, Hit> m = new java.util.HashMap<String, Hit>();
        File[] ds = dirs();
        int n = 0;
        for (int i = 0; i < ds.length && n < maxDir; i++) {
            File bf = new File(ds[i], "boot.txt");
            if (!bf.isFile() || bf.length() == 0) {
                continue;
            }
            n++;
            String tx = Logs.read(bf);
            if (tx.length() == 0) {
                continue;
            }
            long mt = bf.lastModified();
            String dn = ds[i].getName();
            String[] ls = tx.split("\n");
            for (int j = 0; j < ls.length; j++) {
                String line = ls[j].trim();
                if (line.length() == 0) {
                    continue;
                }
                String pk = pkgOfToken(line);
                if (pk == null) {
                    continue;
                }
                Hit h = m.get(pk);
                if (h == null) {
                    h = new Hit();
                    m.put(pk, h);
                }
                eatOne(h, pk, line, dn, mt);
            }
            File uf = new File(ds[i], "ui.txt");
            if (uf.isFile() && uf.length() > 0) {
                String ut = Logs.read(uf);
                if (ut.length() > 0) {
                    String[] ul = ut.split("\n");
                    for (int j = 0; j < ul.length; j++) {
                        String pk = pkgOfToken(ul[j]);
                        if (pk == null) {
                            continue;
                        }
                        Hit h = m.get(pk);
                        if (h != null) {
                            h.ui = true;
                        }
                    }
                }
            }
        }
        return m;
    }

    static String field(String step, String tag) {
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
        for (int i = 0; i < a.length && n < 3; i++) {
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

    static String rawTokens(String csv, String pkg) {
        if (csv == null || csv.length() == 0) {
            return "";
        }
        if ("*".equals(csv)) {
            return "*（全部放行）";
        }
        if ("none".equals(csv)) {
            return "none（全部关闭）";
        }
        StringBuilder sb = new StringBuilder();
        String[] it = csv.split(",");
        for (int i = 0; i < it.length; i++) {
            String t = it[i].trim();
            if (t.length() == 0) {
                continue;
            }
            if (pkg.equals(Box.tokPkg(t))) {
                if (sb.length() > 0) {
                    sb.append("、");
                }
                sb.append(t);
            }
        }
        return sb.toString();
    }

    static int verdict(Row r) {
        if (!r.installed) {
            return NOT_INST;
        }
        if (!r.modOn) {
            return MOD_OFF;
        }
        if (r.hasOwn) {
            if (r.ownGa) {
                if (r.hit.found && r.hit.skipped && !r.hit.ok) {
                    return NOT_IN;
                }
                return OWN_FORCE;
            }
            return OWN_BLOCK;
        }
        if (r.want[0]) {
            if (!r.hit.found) {
                return NO_LOG;
            }
            if (r.hit.ok) {
                return OK;
            }
            return NOT_IN;
        }
        if (r.hit.found && r.hit.ok) {
            return UNEXPECTED;
        }
        return OK;
    }

    static String mark(int v) {
        if (v == OK || v == OWN_FORCE) {
            return "✔";
        }
        if (v == NOT_IN || v == OWN_BLOCK) {
            return "✕";
        }
        if (v == UNEXPECTED) {
            return "!";
        }
        if (v == NO_LOG) {
            return "·";
        }
        return "?";
    }

    static String name(int v, boolean want) {
        if (v == OK) {
            return want ? "生效：模块确实进去了" : "不在名单，也没进去（正常）";
        }
        if (v == OWN_FORCE) {
            return "生效：靠专属作用域文件放行";
        }
        if (v == NOT_IN) {
            return "勾了但被拦住";
        }
        if (v == UNEXPECTED) {
            return "没勾却进去了";
        }
        if (v == NO_LOG) {
            return "勾了但从没跑过";
        }
        if (v == NOT_INST) {
            return "容器里没有这一份";
        }
        if (v == MOD_OFF) {
            return "辅助模块的注入开关是关的";
        }
        if (v == OWN_BLOCK) {
            return "被专属作用域文件挡住";
        }
        return "看不出来";
    }

    static String why(int v) {
        if (v == OK) {
            return "启动日志里有它、没有被拦，名单也是放行的，这一份没问题。";
        }
        if (v == OWN_FORCE) {
            return "scope/<包名>.txt 里写着辅助模块，模块只认这个文件，总表勾没勾都不影响。";
        }
        if (v == NOT_IN) {
            return "日志里写着 scope skip，模块进了进程又主动退出。后面那句 why 就是它当时的判断依据。";
        }
        if (v == UNEXPECTED) {
            return "总表里没有它，但日志里有正常注入记录。多半是有专属文件放行，或者名单是「全部应用」。";
        }
        if (v == NO_LOG) {
            return "名单里有，但日志目录里一次都没有它。容器里没打开过，或者这份是另一个空间、日志目录被清过。";
        }
        if (v == NOT_INST) {
            return "容器所有空间都没装，名单里却有它，属于残留在名单里的包。";
        }
        if (v == MOD_OFF) {
            return "辅助模块本体被关掉了，所有应用都不会被注入，跟名单无关。";
        }
        if (v == OWN_BLOCK) {
            return "scope/<包名>.txt 存在但里面没有辅助模块，模块把它当「明确不进」，总表勾了也没用。";
        }
        return "证据不够，先打开这个应用一次再回来看。";
    }

    static String act(int v) {
        if (v == OK) {
            return "不用动。想确认球出不出得来，去模块日志看它的 ball 步骤。";
        }
        if (v == OWN_FORCE) {
            return "要是想改成跟总表走，删掉这个专属文件即可。";
        }
        if (v == NOT_IN) {
            return "看 why 那句：写「专属作用域」就删专属文件或把辅助模块加进去；写「总表未命中」就是名单里其实没它。";
        }
        if (v == UNEXPECTED) {
            return "不想它被注入就一键移出名单；想留着就别动。";
        }
        if (v == NO_LOG) {
            return "在容器里打开它一次，再回这一页重看。多开的话注意是哪一份。";
        }
        if (v == NOT_INST) {
            return "把这个包从名单里清掉，或者重新装回来。";
        }
        if (v == MOD_OFF) {
            return "去「模块」页把辅助模块的开关打开，然后重启那个应用。";
        }
        if (v == OWN_BLOCK) {
            return "把辅助模块加进这个专属文件，或者删掉文件让它回到总表。";
        }
        return "先打开应用一次拿日志。";
    }

    static String ago(long ts) {
        if (ts <= 0) {
            return "没记录";
        }
        long s = (System.currentTimeMillis() - ts) / 1000L;
        if (s < 0) {
            s = 0;
        }
        if (s < 60) {
            return s + " 秒前";
        }
        if (s < 3600) {
            return (s / 60) + " 分前";
        }
        if (s < 86400) {
            return (s / 3600) + " 小时前";
        }
        return (s / 86400) + " 天前";
    }

    static String line(Row r) {
        StringBuilder sb = new StringBuilder();
        sb.append(mark(r.v)).append(' ');
        sb.append(r.pkg);
        if (r.label != null && r.label.length() > 0 && !r.label.equals(r.pkg)) {
            sb.append("（").append(r.label).append("）");
        }
        sb.append(" · ").append(name(r.v, r.want[0]));
        if (r.hit.lines > 0) {
            sb.append(" · ").append(r.hit.lines).append(" 行 · ").append(ago(r.hit.ts));
        }
        return sb.toString();
    }

    static String text(Row r) {
        StringBuilder sb = new StringBuilder();
        sb.append("田园蜥蜴 · 单应用诊断单\n");
        sb.append("容器 ").append(r.ver.length() == 0 ? "?" : r.ver).append(" · ").append(stamp()).append('\n');
        sb.append("\n【结论】").append(mark(r.v)).append(' ').append(name(r.v, r.want[0])).append('\n');
        sb.append(why(r.v)).append('\n');
        sb.append("\n【应用】").append(r.label);
        sb.append("\n包名：").append(r.pkg);
        sb.append("\n空间：").append(r.space).append("（user ").append(r.user).append("）");
        sb.append("\n位数：").append(r.abi).append(" · 容器里共 ").append(r.inst).append(" 份");
        sb.append("\n模块状态：").append(r.modOn ? "辅助模块已开注入" : "辅助模块注入开关是关的");
        sb.append("\n\n【名单】");
        String[] mn = new String[]{"辅助", "特效", "翻译"};
        for (int i = 0; i < 3; i++) {
            sb.append(r.want[i] ? mn[i] + " ✓  " : mn[i] + " ✗  ");
        }
        sb.append("\n总表原始写法：").append(r.raw.length() == 0 ? "名单里没有这个包" : r.raw);
        sb.append("\n界面镜像：").append(r.mirror);
        sb.append("\n\n【专属作用域文件】");
        if (r.hasOwn) {
            sb.append("有 LizardBox/scope/").append(r.pkg).append(".txt，以它为准");
            sb.append("\n里面写着：").append(r.ownBody.length() == 0 ? "（空）" : r.ownBody.replace("\n", " / "));
            sb.append("\n其中辅助模块：").append(r.ownGa ? "有" : "没有");
        } else {
            sb.append("没有，跟总表走");
        }
        sb.append("\n\n【归属】");
        sb.append("\n分组：").append(r.grp.length() == 0 ? "未分组" : r.grp);
        sb.append("\n模板：").append(r.tpls.length() == 0 ? "不在任何模板里" : r.tpls);
        sb.append("\n\n【注入证据】");
        if (r.hit.found) {
            sb.append("\n目录：").append(r.hit.dir).append(" · ").append(r.hit.lines).append(" 行 · 最后 ").append(ago(r.hit.ts));
            if (r.hit.ui) {
                sb.append("\n界面痕迹：这个目录里有 ui.txt 提到它");
            }
            sb.append("\n模块原话：").append(r.hit.why.length() == 0 ? "（这一行没有写判定依据）" : r.hit.why);
            if (r.hit.bad.length() > 0) {
                sb.append("\n失败点：").append(cut(r.hit.bad, 160));
            }
        } else {
            sb.append("\n没有这个包的启动日志（Download/TYXY 下所有 ga* 目录都查过了）");
        }
        sb.append("\n\n【下一步】").append(act(r.v)).append('\n');
        return sb.toString();
    }

    static String cut(String s, int n) {
        if (s == null) {
            return "";
        }
        return s.length() > n ? s.substring(0, n) + "…" : s;
    }

    static String stamp() {
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("MM-dd HH:mm");
        return f.format(new java.util.Date());
    }

    static void save(Row r, String body) {
        try {
            File d = new File(Share.dir(), "diag");
            if (!d.exists()) {
                d.mkdirs();
            }
            java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("MMdd-HHmmss");
            File out = new File(d, r.pkg + "-" + f.format(new java.util.Date()) + ".txt");
            Io.writeAtomic(out, Io.u8(body));
            prune();
        } catch (Throwable t) {
        }
    }

    static int prune() {
        int n = 0;
        try {
            File d = new File(Share.dir(), "diag");
            File[] fs = d.listFiles();
            if (fs == null) {
                return 0;
            }
            java.util.HashMap<String, ArrayList<File>> by = new java.util.HashMap<String, ArrayList<File>>();
            for (int i = 0; i < fs.length; i++) {
                if (!fs[i].isFile() || !fs[i].getName().endsWith(".txt")) {
                    continue;
                }
                String nm = fs[i].getName();
                int q = nm.lastIndexOf('-');
                String key = q > 0 ? nm.substring(0, q) : nm;
                ArrayList<File> g = by.get(key);
                if (g == null) {
                    g = new ArrayList<File>();
                    by.put(key, g);
                }
                g.add(fs[i]);
            }
            for (java.util.ArrayList<File> g : by.values()) {
                java.util.Collections.sort(g, new java.util.Comparator<File>() {
                    public int compare(File a, File b) {
                        long x = a.lastModified();
                        long y = b.lastModified();
                        return x == y ? 0 : (x > y ? -1 : 1);
                    }
                });
                for (int i = 20; i < g.size(); i++) {
                    if (g.get(i).delete()) {
                        n++;
                    }
                }
            }
        } catch (Throwable t) {
        }
        return n;
    }
}
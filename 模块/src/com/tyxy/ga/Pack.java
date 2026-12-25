package com.tyxy.ga;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;

public class Pack {

    public static class P {
        public String id;
        public String name;
        public String ver;
        public String author;
        public String desc;
        public String entry;
        public String init;
        public String icon;
        public File dir;
        public boolean ok;
        public String err = "";
    }

    public static final ArrayList<P> LIST = new ArrayList<P>();

    public static File root() {
        File priv = new File(Cfg.DIR, "packs");
        try {
            File sh = new File(android.os.Environment.getExternalStorageDirectory(), "Download/TYXY/packs");
            if (!sh.exists()) {
                sh.mkdirs();
            }
            if (sh.isDirectory() && sh.canWrite()) {
                merge(priv, sh);
                return sh;
            }
        } catch (Throwable t) {
        }
        return priv;
    }

    static void merge(File from, File to) {
        try {
            File[] ds = from.listFiles();
            if (ds == null) {
                return;
            }
            for (int i = 0; i < ds.length; i++) {
                File d = ds[i];
                if (!d.isDirectory()) {
                    continue;
                }
                File t = new File(to, d.getName());
                if (t.exists()) {
                    continue;
                }
                copyDir(d, t);
            }
        } catch (Throwable t) {
        }
    }

    static void copyDir(File from, File to) {
        try {
            to.mkdirs();
            File[] fs = from.listFiles();
            if (fs == null) {
                return;
            }
            for (int i = 0; i < fs.length; i++) {
                File f = fs[i];
                File t = new File(to, f.getName());
                if (f.isDirectory()) {
                    copyDir(f, t);
                } else {
                    java.io.FileInputStream in = new java.io.FileInputStream(f);
                    FileOutputStream out = new FileOutputStream(t);
                    byte[] b = new byte[8192];
                    int n;
                    while ((n = in.read(b)) > 0) {
                        out.write(b, 0, n);
                    }
                    in.close();
                    out.close();
                }
            }
        } catch (Throwable t) {
        }
    }

    static boolean on(String id) {
        return "1".equals(Cfg.get("pack_on_" + id, "0"));
    }

    static void setOn(String id, boolean b) {
        Cfg.put("pack_on_" + id, b ? "1" : "0");
    }

    public static synchronized void load() {
        LIST.clear();
        File r = root();
        if (!r.exists()) {
            r.mkdirs();
        }
        File[] ds = r.listFiles();
        if (ds == null) {
            return;
        }
        for (int i = 0; i < ds.length; i++) {
            if (!ds[i].isDirectory()) {
                continue;
            }
            P p = read(ds[i]);
            if (p != null) {
                LIST.add(p);
            }
        }
        Collections.sort(LIST, new java.util.Comparator<P>() {
            public int compare(P a, P b) {
                return a.name.compareToIgnoreCase(b.name);
            }
        });
    }

    static P read(File d) {
        P p = new P();
        p.id = d.getName();
        p.dir = d;
        p.name = p.id;
        p.ver = "?";
        p.author = "?";
        p.desc = "";
        p.entry = "boot.lua";
        p.init = "init.lua";
        File mf = new File(d, "manifest.json");
        if (!mf.isFile()) {
            p.ok = false;
            p.err = "缺 manifest.json";
            return p;
        }
        try {
            String j = readText(mf);
            JSONObject o = new JSONObject(j);
            if (o.has("name")) {
                p.name = o.optString("name", p.name);
            }
            if (o.has("ver")) {
                p.ver = o.optString("ver", p.ver);
            } else if (o.has("version")) {
                p.ver = o.optString("version", p.ver);
            }
            if (o.has("author")) {
                p.author = o.optString("author", p.author);
            }
            if (o.has("desc")) {
                p.desc = o.optString("desc", p.desc);
            }
            if (o.has("entry")) {
                p.entry = o.optString("entry", p.entry);
            }
            if (o.has("init")) {
                p.init = o.optString("init", p.init);
            }
            if (o.has("icon")) {
                p.icon = o.optString("icon", p.icon);
            }
            p.ok = true;
        } catch (Throwable t) {
            p.ok = false;
            p.err = "manifest 解析失败：" + t.getMessage();
        }
        return p;
    }

    public static P byId(String id) {
        if (id == null) {
            return null;
        }
        if (LIST.isEmpty()) {
            load();
        }
        for (int i = 0; i < LIST.size(); i++) {
            if (LIST.get(i).id.equals(id) || LIST.get(i).name.equals(id)) {
                return LIST.get(i);
            }
        }
        return null;
    }

    public static String readText(File f) throws Throwable {
        long n = f.length();
        if (n > 2097152L) {
            throw new RuntimeException("文件太大");
        }
        InputStream in = new java.io.FileInputStream(f);
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] b = new byte[8192];
        int k;
        while ((k = in.read(b)) > 0) {
            bo.write(b, 0, k);
        }
        in.close();
        return new String(bo.toByteArray(), "UTF-8");
    }

    static void writeText(File f, String s) throws Throwable {
        File p = f.getParentFile();
        if (p != null && !p.exists()) {
            p.mkdirs();
        }
        java.io.OutputStreamWriter w = new java.io.OutputStreamWriter(new FileOutputStream(f), "UTF-8");
        w.write(s);
        w.flush();
        w.close();
    }

    static String safe(String s) {
        String b = s == null ? "" : s;
        b = b.replaceAll("[^A-Za-z0-9_\\u4e00-\\u9fa5-]", "_");
        if (b.length() == 0) {
            b = "pack" + System.currentTimeMillis() % 100000;
        }
        return b;
    }

    static void delTree(File f) {
        try {
            if (f == null) {
                return;
            }
            if (f.isDirectory()) {
                File[] fs = f.listFiles();
                if (fs != null) {
                    for (int i = 0; i < fs.length; i++) {
                        delTree(fs[i]);
                    }
                }
            }
            f.delete();
        } catch (Throwable t) {
        }
    }

    static void unzipTo(File zip, File dst) throws Throwable {
        dst.mkdirs();
        String rootCanon = dst.getCanonicalPath();
        java.util.zip.ZipInputStream zin = new java.util.zip.ZipInputStream(new java.io.FileInputStream(zip));
        java.util.zip.ZipEntry e;
        while ((e = zin.getNextEntry()) != null) {
            String nm = e.getName();
            if (nm.indexOf("..") < 0) {
                File out = new File(dst, nm);
                String cp = out.getCanonicalPath();
                if (cp.equals(rootCanon) || cp.startsWith(rootCanon + File.separator)) {
                    if (e.isDirectory()) {
                        out.mkdirs();
                    } else {
                        File pp = out.getParentFile();
                        if (pp != null && !pp.exists()) {
                            pp.mkdirs();
                        }
                        FileOutputStream fo = new FileOutputStream(out);
                        byte[] b = new byte[8192];
                        int k;
                        while ((k = zin.read(b)) > 0) {
                            fo.write(b, 0, k);
                        }
                        fo.flush();
                        fo.close();
                    }
                }
            }
            zin.closeEntry();
        }
        zin.close();
    }

    static void findPacks(File dir, ArrayList<File> out, int depth) {
        if (dir == null || !dir.isDirectory()) {
            return;
        }
        if (new File(dir, "manifest.json").isFile()) {
            out.add(dir);
            return;
        }
        if (depth <= 0) {
            return;
        }
        File[] fs = dir.listFiles();
        if (fs == null) {
            return;
        }
        for (int i = 0; i < fs.length; i++) {
            String nm = fs[i].getName();
            if (fs[i].isDirectory() && !nm.startsWith(".") && !"res".equals(nm) && !"__MACOSX".equals(nm)) {
                findPacks(fs[i], out, depth - 1);
            }
        }
    }

    static File uniqueDir(File r, String name) {
        File d = new File(r, name);
        int n = 2;
        while (d.exists()) {
            d = new File(r, name + "_" + n);
            n++;
        }
        return d;
    }

    public static String importZip(File zip) throws Throwable {
        File r = root();
        if (!r.exists()) {
            r.mkdirs();
        }
        String base = zip.getName();
        int dot = base.lastIndexOf('.');
        if (dot > 0) {
            base = base.substring(0, dot);
        }
        base = safe(base);
        File tmp = new File(Cfg.DIR, "_imp_" + System.currentTimeMillis() % 1000000);
        try {
            unzipTo(zip, tmp);
            ArrayList<File> found = new ArrayList<File>();
            findPacks(tmp, found, 3);
            if (found.isEmpty()) {
                return "";
            }
            StringBuilder names = new StringBuilder();
            for (int i = 0; i < found.size(); i++) {
                File cand = found.get(i);
                String nm = cand.getCanonicalPath().equals(tmp.getCanonicalPath()) ? base : safe(cand.getName());
                File dst = uniqueDir(r, nm);
                copyDir(cand, dst);
                if (names.length() > 0) {
                    names.append("、");
                }
                names.append(dst.getName());
            }
            load();
            Rec.add("导入脚本集 " + found.size() + " 个：" + names);
            return found.size() + "|" + names;
        } finally {
            delTree(tmp);
        }
    }

    public static String runInit(String id) {
        P p = byId(id);
        if (p == null) {
            return "没有这个脚本集：" + id;
        }
        String nm = p.init == null || p.init.length() == 0 ? "init.lua" : p.init;
        File f = new File(p.dir, nm);
        if (!f.isFile()) {
            return "";
        }
        try {
            String code = readText(f);
            HashMap<String, Object> seed = new HashMap<String, Object>();
            seed.put("PACK", p.id);
            seed.put("PACKNAME", p.name);
            seed.put("PACKDIR", p.dir.getAbsolutePath());
            seed.put("PACK_INIT", "1");
            Vm.runPart(code, Panel.act(), seed);
            return "初始化脚本已执行";
        } catch (Throwable t) {
            return "初始化脚本出错：" + t.getMessage();
        }
    }

    public static String initText(String ids) {
        if (ids == null || ids.length() == 0) {
            return "";
        }
        String[] ss = ids.split("、");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ss.length; i++) {
            String t = runInit(ss[i]);
            if (t.length() > 0) {
                if (sb.length() > 0) {
                    sb.append("；");
                }
                sb.append(ss[i]).append("：").append(t);
            }
        }
        return sb.toString();
    }

    static void zipInto(java.util.zip.ZipOutputStream zo, File d, String prefix) throws Throwable {
        File[] fs = d.listFiles();
        if (fs == null) {
            return;
        }
        for (int i = 0; i < fs.length; i++) {
            File f = fs[i];
            if (f.isDirectory()) {
                zipInto(zo, f, prefix + f.getName() + "/");
            } else {
                zo.putNextEntry(new java.util.zip.ZipEntry(prefix + f.getName()));
                java.io.FileInputStream in = new java.io.FileInputStream(f);
                byte[] b = new byte[8192];
                int n;
                while ((n = in.read(b)) > 0) {
                    zo.write(b, 0, n);
                }
                in.close();
                zo.closeEntry();
            }
        }
    }

    public static String exportPacks(String label, ArrayList<String> ids) throws Throwable {
        if (LIST.isEmpty()) {
            load();
        }
        ArrayList<P> use = new ArrayList<P>();
        for (int i = 0; i < LIST.size(); i++) {
            P p = LIST.get(i);
            if (p.ok && (ids == null || ids.contains(p.id))) {
                use.add(p);
            }
        }
        if (use.isEmpty()) {
            return "";
        }
        File dir = new File(Packer.outDir());
        String nm = safe(label == null || label.length() == 0 ? ("TYXY-packs-" + use.size()) : label);
        File out = new File(dir, nm + ".zip");
        int k = 2;
        while (out.exists()) {
            out = new File(dir, nm + "-" + k + ".zip");
            k++;
        }
        java.util.zip.ZipOutputStream zo = new java.util.zip.ZipOutputStream(new java.io.FileOutputStream(out));
        try {
            for (int i = 0; i < use.size(); i++) {
                P p = use.get(i);
                zipInto(zo, p.dir, p.id + "/");
            }
        } finally {
            zo.close();
        }
        Rec.add("导出脚本集合集 " + use.size() + " 个 -> " + out.getAbsolutePath());
        return out.getAbsolutePath();
    }

    public static String info(String id) {
        P p = byId(id);
        if (p == null) {
            return "没有这个脚本集：" + id;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(p.name).append("  ").append(p.ver).append('\n');
        sb.append("作者：").append(p.author).append('\n');
        sb.append("状态：").append(on(p.id) ? "已启用" : "未启用").append('\n');
        sb.append("入口：").append(p.entry).append('\n');
        sb.append("目录：").append(p.dir.getAbsolutePath()).append('\n');
        if (p.desc.length() > 0) {
            sb.append("说明：").append(p.desc).append('\n');
        }
        if (!p.ok) {
            sb.append("问题：").append(p.err);
        }
        return sb.toString();
    }

    public static String listText() {
        if (LIST.isEmpty()) {
            load();
        }
        StringBuilder sb = new StringBuilder();
        if (LIST.isEmpty()) {
            return "一个脚本集都没有。把做好的 zip 放进 " + root().getAbsolutePath() + "，或者在面板里点导入。";
        }
        for (int i = 0; i < LIST.size(); i++) {
            P p = LIST.get(i);
            sb.append(on(p.id) ? "● " : "○ ").append(p.name).append("  ").append(p.ver).append("  by ").append(p.author);
            if (!p.ok) {
                sb.append("  [").append(p.err).append(']');
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    public static String dirOf(String id) {
        P p = byId(id);
        return p == null ? "" : p.dir.getAbsolutePath();
    }

    public static String boot(String id) {
        P p = byId(id);
        if (p == null) {
            return "没有这个脚本集";
        }
        File f = new File(p.dir, p.entry);
        if (!f.isFile()) {
            return "找不到入口脚本：" + p.entry;
        }
        try {
            String code = readText(f);
            HashMap<String, Object> seed = new HashMap<String, Object>();
            seed.put("PACK", p.id);
            seed.put("PACKNAME", p.name);
            seed.put("PACKDIR", p.dir.getAbsolutePath());
            Vm.runPart(code, Panel.act(), seed);
            return "已启动 " + p.name;
        } catch (Throwable t) {
            return "启动失败：" + t.getMessage();
        }
    }

    public static String run(String id, String script) {
        P p = byId(id);
        if (p == null) {
            return "没有这个脚本集：" + id;
        }
        String nm = script == null || script.length() == 0 ? p.entry : script;
        if (!nm.endsWith(".lua") && !nm.endsWith(".txt")) {
            nm = nm + ".lua";
        }
        File f = new File(p.dir, nm);
        if (!f.isFile()) {
            return "找不到脚本：" + nm;
        }
        try {
            String code = readText(f);
            HashMap<String, Object> seed = new HashMap<String, Object>();
            seed.put("PACK", p.id);
            seed.put("PACKNAME", p.name);
            seed.put("PACKDIR", p.dir.getAbsolutePath());
            Vm.runPart(code, Panel.act(), seed);
            return "已运行 " + p.name + " / " + nm;
        } catch (Throwable t) {
            return "运行失败：" + t.getMessage();
        }
    }

    public static void stop(String id) {
        Vm.stop = true;
        try {
            if (id == null || id.length() == 0) {
                Win.closeAll();
            }
        } catch (Throwable t) {
        }
    }

    public static void bootAll() {
        if (LIST.isEmpty()) {
            load();
        }
        int n = 0;
        for (int i = 0; i < LIST.size(); i++) {
            P p = LIST.get(i);
            if (p.ok && on(p.id)) {
                boot(p.id);
                n++;
            }
        }
        if (n > 0) {
            Rec.add("开机启动脚本集 " + n + " 个");
        }
    }

    public static boolean toggle(String id) {
        P p = byId(id);
        if (p == null) {
            return false;
        }
        boolean b = !on(p.id);
        setOn(p.id, b);
        if (b && p.ok) {
            boot(p.id);
        }
        return b;
    }

    public static boolean delete(String id) {
        P p = byId(id);
        if (p == null) {
            return false;
        }
        rmrf(p.dir);
        LIST.remove(p);
        return true;
    }

    static void rmrf(File f) {
        try {
            if (f.isDirectory()) {
                File[] fs = f.listFiles();
                if (fs != null) {
                    for (int i = 0; i < fs.length; i++) {
                        rmrf(fs[i]);
                    }
                }
            }
            f.delete();
        } catch (Throwable t) {
        }
    }

    public static String readFile(String path) {
        try {
            File f = fileOf(path);
            if (!f.isFile()) {
                return "";
            }
            return readText(f);
        } catch (Throwable t) {
            return "读失败：" + t.getMessage();
        }
    }

    public static void writeFile(String path, String data) {
        try {
            writeText(fileOf(path), data);
        } catch (Throwable t) {
            Rec.add("写脚本失败：" + t.getMessage());
        }
    }

    public static String listFiles(String id) {
        P p = byId(id);
        if (p == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        walk(p.dir, p.dir, sb);
        return sb.toString();
    }

    static void walk(File base, File d, StringBuilder sb) {
        File[] fs = d.listFiles();
        if (fs == null) {
            return;
        }
        java.util.Arrays.sort(fs);
        for (int i = 0; i < fs.length; i++) {
            String rel;
            try {
                rel = fs[i].getAbsolutePath().substring(base.getAbsolutePath().length() + 1);
            } catch (Throwable t) {
                rel = fs[i].getName();
            }
            sb.append(fs[i].isDirectory() ? "[D] " : "    ").append(rel);
            if (fs[i].isFile()) {
                sb.append("  ").append(fs[i].length()).append("B");
            }
            sb.append('\n');
            if (fs[i].isDirectory()) {
                walk(base, fs[i], sb);
            }
        }
    }

    static File fileOf(String path) throws Throwable {
        String pth = path == null ? "" : path.trim();
        File f = new File(pth);
        if (!f.isAbsolute()) {
            f = new File(root(), pth);
        }
        File r = root().getCanonicalFile();
        String cp = f.getCanonicalPath();
        String rp = r.getCanonicalPath();
        if (!cp.equals(rp) && !cp.startsWith(rp + File.separator)) {
            throw new RuntimeException("越界：只能读写脚本集目录");
        }
        return f;
    }

    public static String importUri(android.content.Context c, android.net.Uri u) {
        File tmp = new File(Cfg.DIR, "_pack_import.zip");
        try {
            java.io.InputStream in = c.getContentResolver().openInputStream(u);
            if (in == null) {
                return "";
            }
            FileOutputStream fo = new FileOutputStream(tmp);
            byte[] b = new byte[16384];
            int k;
            while ((k = in.read(b)) > 0) {
                fo.write(b, 0, k);
            }
            fo.flush();
            fo.close();
            in.close();
            String id = importZip(tmp);
            return id;
        } catch (Throwable t) {
            Rec.add("导入脚本集失败：" + t.getMessage());
            return "";
        } finally {
            try {
                tmp.delete();
            } catch (Throwable t2) {
            }
        }
    }

    public static void enableAll(boolean b) {
        if (LIST.isEmpty()) {
            load();
        }
        for (int i = 0; i < LIST.size(); i++) {
            P p = LIST.get(i);
            if (!p.ok) {
                continue;
            }
            setOn(p.id, b);
            if (b) {
                boot(p.id);
            }
        }
    }

    static void seedFile(File d, String name, String text) {
        File f = new File(d, name);
        if (f.isFile()) {
            return;
        }
        try {
            writeText(f, text);
        } catch (Throwable t) {
        }
    }

    public static void seedDemo() {
        if ("1".equals(Cfg.get("packdemo2", "0"))) {
            return;
        }
        Cfg.put("packdemo2", "1");
        Cfg.put("packdemo", "1");
        try {
            File r = root();
            r.mkdirs();

            File d1 = new File(r, "通用助手");
            d1.mkdirs();
            seedFile(d1, "manifest.json", "{\n  \"name\": \"通用助手\",\n  \"ver\": \"1.1\",\n  \"author\": \"内置示例\",\n  \"desc\": \"连点、点弹窗、取色，参数会自己记住\",\n  \"entry\": \"boot.lua\",\n  \"init\": \"init.lua\"\n}\n");
            seedFile(d1, "init.lua",
                    "fileWrite(PACKDIR .. '/gap.txt', '800')\n"
                    + "fileWrite(PACKDIR .. '/install.log', 'init ok')\n"
                    + "toast('通用助手装好了：连点间隔默认 800 毫秒，滑杆改完自己会存')\n");
            seedFile(d1, "boot.lua",
                    "local w = win('通用助手', 250)\n"
                    + "winText(w, '点按钮就跑，滑杆改的间隔会自己存下来')\n"
                    + "winBtn(w, '取一次屏幕颜色', 'toast(pixel(540, 960))')\n"
                    + "winBtn(w, '点掉「确定」', 'toast(uiClick(\"确定\"))')\n"
                    + "winSlider(w, '连点间隔（毫秒）', 200, 3000, 800, 'fileWrite(PACKDIR .. \"/gap.txt\", \"\" .. V)')\n"
                    + "winBtn(w, '开始连点屏幕中间', 'local g = fileRead(PACKDIR .. \"/gap.txt\")\nif g == \"\" then g = 800 end\nwhile true do\n  click(540, 960)\n  sleep(g)\nend')\n"
                    + "winBtn(w, '停', 'stop()')\n"
                    + "winBtn(w, '关掉这个窗口', 'winClose(W)')\n"
                    + "winShow(w)\n");

            File d2 = new File(r, "内存速查");
            d2.mkdirs();
            seedFile(d2, "manifest.json", "{\n  \"name\": \"内存速查\",\n  \"ver\": \"1.1\",\n  \"author\": \"内置示例\",\n  \"desc\": \"四步把数值找出来改掉锁住\",\n  \"entry\": \"boot.lua\",\n  \"init\": \"init.lua\"\n}\n");
            seedFile(d2, "init.lua",
                    "fileWrite(PACKDIR .. '/last.txt', 'type=4 value=100')\n"
                    + "toast('内存速查装好了：先搜 100，回游戏里改数值，再点「再筛变大」')\n");
            seedFile(d2, "boot.lua",
                    "local w = win('内存速查', 250)\n"
                    + "winText(w, '先搜一次，然后在应用里让数值变化，再点「再筛变大」')\n"
                    + "winBtn(w, '① 搜整型 100', 'search(4, 100)\nsleep(400)\ntoast(\"命中 \" .. count())')\n"
                    + "winBtn(w, '② 再筛「变大」', 'refine(\"inc\")\nsleep(300)\ntoast(\"剩 \" .. count())')\n"
                    + "winBtn(w, '③ 全改成 999', 'editAll(999)\ntoast(\"改完 \" .. count())')\n"
                    + "winBtn(w, '④ 全冻结 999', 'freezeAll(999)\ntoast(\"锁住 \" .. count())')\n"
                    + "winBtn(w, '看看第 1 条地址', 'toast(addrOf(0))')\n"
                    + "winBtn(w, '关掉这个窗口', 'winClose(W)')\n"
                    + "winShow(w)\n");

            File d3 = new File(r, "网络改包");
            d3.mkdirs();
            seedFile(d3, "manifest.json", "{\n  \"name\": \"网络改包\",\n  \"ver\": \"1.1\",\n  \"author\": \"内置示例\",\n  \"desc\": \"收发内容按规则替换，可限定目标地址\",\n  \"entry\": \"boot.lua\",\n  \"init\": \"init.lua\"\n}\n");
            seedFile(d3, "init.lua",
                    "fileWrite(PACKDIR .. '/rules.txt', 'out text hello=>world @*')\n"
                    + "toast('网络改包装好了，rules.txt 里有示例规则')\n");
            seedFile(d3, "boot.lua",
                    "local w = win('网络改包', 260)\n"
                    + "winText(w, '一行一条：out|in  hex|text|re  原文=>替换  @目标')\n"
                    + "winBtn(w, '看帮助', 'toast(ruleText())')\n"
                    + "winBtn(w, '加一条示例规则', 'local n = ruleAdd(\"out text hello=>world @*\")\ntoast(\"返回 \" .. n)')\n"
                    + "winBtn(w, '看当前规则', 'toast(ruleList())')\n"
                    + "winBtn(w, '看命中次数', 'toast(\"命中 \" .. ruleCount())')\n"
                    + "winBtn(w, '清命中计数', 'ruleReset()\ntoast(\"清了\")')\n"
                    + "winBtn(w, '关掉这个窗口', 'winClose(W)')\n"
                    + "winShow(w)\n");

            File d4 = new File(r, "资源替换");
            d4.mkdirs();
            seedFile(d4, "manifest.json", "{\n  \"name\": \"资源替换\",\n  \"ver\": \"1.1\",\n  \"author\": \"内置示例\",\n  \"desc\": \"把文件、贴图换成自己的，原件自动备份\",\n  \"entry\": \"boot.lua\",\n  \"init\": \"init.lua\"\n}\n");
            seedFile(d4, "init.lua",
                    "fileWrite(PACKDIR .. '/note.txt', '把要替换的图片放进 res/，名字和原贴图一样')\n"
                    + "toast('资源替换装好了，看 note.txt')\n");
            seedFile(d4, "boot.lua",
                    "local w = win('资源替换', 260)\n"
                    + "winText(w, '换之前原件会自动备份，点「全部还原」就回去')\n"
                    + "winBtn(w, '看当前资源列表', 'toast(resList())')\n"
                    + "winBtn(w, '看贴图替换列表', 'toast(resTexList())')\n"
                    + "winBtn(w, '贴图替换：开', 'resTexOn(1)\ntoast(\"开了\")')\n"
                    + "winBtn(w, '贴图替换：关', 'resTexOn(0)\ntoast(\"关了\")')\n"
                    + "winBtn(w, '全部还原', 'local n = resRestore()\ntoast(\"还原 \" .. n)')\n"
                    + "winBtn(w, '关掉这个窗口', 'winClose(W)')\n"
                    + "winShow(w)\n");

            File d5 = new File(r, "界面巡检");
            d5.mkdirs();
            seedFile(d5, "manifest.json", "{\n  \"name\": \"界面巡检\",\n  \"ver\": \"1.1\",\n  \"author\": \"内置示例\",\n  \"desc\": \"扫界面上的文字，认出来就点\",\n  \"entry\": \"boot.lua\",\n  \"init\": \"init.lua\"\n}\n");
            seedFile(d5, "init.lua",
                    "fileWrite(PACKDIR .. '/last.txt', '')\n"
                    + "toast('界面巡检装好了：先扫一遍，再按文字点')\n");
            seedFile(d5, "boot.lua",
                    "local w = win('界面巡检', 250)\n"
                    + "winText(w, '扫当前界面上的文字，找得到就点。点之前会自动先扫一遍。')\n"
                    + "winBtn(w, '扫一遍看看', 'local n = uiScan()\ntoast(\"扫到 \" .. n .. \" 项\")')\n"
                    + "winBtn(w, '点「确定」', 'local n = uiClick(\"确定\")\ntoast(\"结果 \" .. n)')\n"
                    + "winBtn(w, '点「开始」', 'local n = uiClick(\"开始\")\ntoast(\"结果 \" .. n)')\n"
                    + "winBtn(w, '关掉这个窗口', 'winClose(W)')\n"
                    + "winShow(w)\n");

            File rd = new File(r, "怎么自己做一个.txt");
            if (!rd.isFile()) {
                StringBuilder c = new StringBuilder();
                c.append("一个文件夹 = 一个脚本集\n\n");
                c.append("manifest.json 写名称、版本、作者、入口、初始化脚本；boot.lua 是进应用自动跑的脚本。\n");
                c.append("init.lua 是安装脚本集时自动跑一次的脚本，适合写默认配置、建目录、写默认文件。\n");
                c.append("文件夹里可以放任意 .lua 和 res/ 资源，脚本之间用 packRun(\"别的集\", \"别的.lua\") 互相调。\n");
                c.append("一个 zip 里放多个脚本集文件夹，导入时会一次全部装好；导出合集也是同样的结构。\n");
                c.append("窗口：w = win(\"标题\", 250)  winText  winBtn  winSlider  winSwitch  winShow  winClose。\n");
                c.append("回调里 V 是当前值，W 是窗口号，PACKDIR 是这个脚本集的目录。\n");
                writeText(rd, c.toString());
            }
            load();
            ArrayList<String> ids = new ArrayList<String>();
            ids.add("通用助手");
            ids.add("内存速查");
            ids.add("网络改包");
            ids.add("资源替换");
            ids.add("界面巡检");
            try {
                exportPacks("官方示例合集", ids);
            } catch (Throwable t) {
            }
        } catch (Throwable t) {
            Rec.add("内置示例脚本集生成失败：" + t.getMessage());
        }
    }

    public static String newShell(String id) {
        File d = new File(root(), id);
        d.mkdirs();
        try {
            writeText(new File(d, "manifest.json"),
                    "{\n  \"name\": \"" + id + "\",\n  \"ver\": \"1.0\",\n  \"author\": \"我\",\n  \"desc\": \"\",\n  \"entry\": \"boot.lua\",\n  \"init\": \"init.lua\"\n}\n");
            writeText(new File(d, "boot.lua"),
                    "w = win(\"" + id + "\", 240)\nwinText(w, \"脚本集已启动\")\nwinBtn(w, \"关掉\", \"winClose(W)\")\nwinShow(w)\n");
            load();
            return d.getName();
        } catch (Throwable t) {
            return "";
        }
    }
}
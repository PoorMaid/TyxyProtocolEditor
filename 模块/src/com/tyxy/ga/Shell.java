package com.tyxy.ga;

import android.content.Context;

import java.io.File;
import java.util.ArrayList;

public class Shell {

    static final String[][] LIB = {
            {"libjiagu", "360 加固", "360"},
            {"libjiagu_art", "360 加固", "360"},
            {"libjiagu_ls", "360 加固（极速版）", "360"},
            {"libDexHelper", "梆梆加固", "bangbang"},
            {"libSecShell", "梆梆企业版", "bangbang"},
            {"libshella", "梆梆", "bangbang"},
            {"libshellx", "腾讯乐固", "tencent"},
            {"libtosprotection", "腾讯乐固", "tencent"},
            {"libmobisec", "阿里聚安全", "ali"},
            {"libsgmain", "阿里安全", "ali"},
            {"libexecmain", "爱加密", "ijiami"},
            {"libexec.so", "爱加密", "ijiami"},
            {"libedog", "百度加固", "baidu"},
            {"libbaiduprotect", "百度加固", "baidu"},
            {"libnesec", "网易易盾", "netease"},
            {"libnqshield", "网秦", "nq"},
            {"libchaosvmp", "娜迦", "naga"},
            {"libddog", "顶象", "dingxiang"},
            {"libkwscmm", "几维安全", "kiwi"},
            {"libapp.so", "Flutter（不是壳，但注入点不同）", "flutter"},
            {"libhermes", "React Native（不是壳）", "rn"},
            {"libcocos", "Cocos（游戏引擎，注入正常）", "cocos"},
            {"libunity", "Unity（游戏引擎，注入正常）", "unity"},
            {"libil2cpp", "Unity IL2CPP（值在 native，内存页照样能搜）", "unity"},
            {"libUE4", "Unreal（游戏引擎）", "ue"},
            {"libegret", "Egret（H5 游戏）", "h5"},
            {"liblayaair", "LayaAir（H5 游戏）", "h5"},
            {"libmono", "Unity Mono（内存值更好改）", "unity"}
    };

    static String cachePkg = "";
    static ArrayList<String> cache;

    public static ArrayList<String> scan(Context c) {
        String pkg = "";
        try {
            pkg = c == null ? "" : c.getPackageName();
        } catch (Throwable t) {
        }
        if (cache != null && pkg.equals(cachePkg)) {
            return cache;
        }
        ArrayList<String> r = new ArrayList<String>();
        if (c == null) {
            return r;
        }
        String[] dirs = null;
        try {
            dirs = c.getApplicationInfo().nativeLibraryDir == null ? null : new String[]{c.getApplicationInfo().nativeLibraryDir};
        } catch (Throwable t) {
            dirs = null;
        }
        String alt = "/data/data/" + pkg + "/lib";
        ArrayList<File> ds = new ArrayList<File>();
        if (dirs != null) {
            for (int i = 0; i < dirs.length; i++) {
                if (dirs[i] != null) {
                    ds.add(new File(dirs[i]));
                }
            }
        }
        ds.add(new File(alt));
        for (int i = 0; i < ds.size(); i++) {
            File d = ds.get(i);
            String[] ns = null;
            try {
                ns = d.list();
            } catch (Throwable t) {
                ns = null;
            }
            if (ns == null) {
                continue;
            }
            for (int k = 0; k < ns.length; k++) {
                for (int m = 0; m < LIB.length; m++) {
                    if (ns[k].indexOf(LIB[m][0]) >= 0) {
                        String line = LIB[m][1] + "（" + ns[k] + "）";
                        if (!r.contains(line)) {
                            r.add(line);
                        }
                    }
                }
            }
        }
        ArrayList<String> pf = new ArrayList<String>();
        String[] probes = {"assets/ijiami.ajm", "assets/ijiami.dat", "assets/0OO00l111l1l", "assets/libjiagu.so",
                "assets/dexopt/baseline.prof", "assets/secData0.jar", "assets/nqdata", "assets/kwsc"};
        for (int i = 0; i < probes.length; i++) {
            try {
                if (new File("/data/data/" + pkg + "/" + probes[i]).exists()) {
                    pf.add(probes[i]);
                }
            } catch (Throwable t) {
            }
        }
        if (!pf.isEmpty()) {
            r.add("assets 特征：" + join(pf));
        }
        cache = r;
        cachePkg = pkg;
        return r;
    }

    static String join(ArrayList<String> a) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < a.size(); i++) {
            if (i > 0) {
                b.append("、");
            }
            b.append(a.get(i));
        }
        return b.toString();
    }

    public static boolean hardened(ArrayList<String> a) {
        if (a == null) {
            return false;
        }
        for (int i = 0; i < a.size(); i++) {
            String s = a.get(i);
            if (s.indexOf("加固") >= 0 || s.indexOf("爱加密") >= 0 || s.indexOf("易盾") >= 0 || s.indexOf("娜迦") >= 0 || s.indexOf("顶象") >= 0 || s.indexOf("几维") >= 0) {
                return true;
            }
        }
        return false;
    }

    public static String engine() {
        ArrayList<String> a = cache;
        if (a == null) {
            return "";
        }
        for (int i = 0; i < a.size(); i++) {
            String s = a.get(i);
            if (s.indexOf("Unity") >= 0 || s.indexOf("Unreal") >= 0 || s.indexOf("Cocos") >= 0 || s.indexOf("Egret") >= 0
                    || s.indexOf("LayaAir") >= 0 || s.indexOf("Flutter") >= 0 || s.indexOf("React Native") >= 0) {
                return s;
            }
        }
        return "";
    }

    public static String advice(ArrayList<String> a) {
        if (hardened(a)) {
            return "这个应用有壳：Java 层的注入点可能是壳解出来的，模块能挂上但一检测就重启/闪退很正常。先开工具页「安全模式」只挂面板，再去「净化」走数据库/配置/网络三条，别死磕内存。";
        }
        String e = engine();
        if (e.length() > 0) {
            return "识别到引擎：" + e + "。这类应用注入正常，值通常在 native 堆里，内存页照常用；改不到就改用「编辑」页改界面或「净化」页改配置。";
        }
        return "";
    }
}
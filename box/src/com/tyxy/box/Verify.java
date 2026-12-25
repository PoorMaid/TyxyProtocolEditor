package com.tyxy.box;

import java.util.ArrayList;
import java.util.HashMap;

final class Verify {

    static final int K_NOT_IN = 1;
    static final int K_UNEXPECTED = 2;
    static final int K_NO_LOG = 3;
    static final int K_OWN_FILE = 4;

    static final class Pkg {
        String pkg;
        boolean skipped;
        boolean entered;
        long ts;
        String sample;
    }

    private Verify() {
    }

    static String name(int k) {
        if (k == K_NOT_IN) {
            return "勾了但被拦住了";
        }
        if (k == K_UNEXPECTED) {
            return "没勾却进去了";
        }
        if (k == K_OWN_FILE) {
            return "被专属作用域文件接管";
        }
        if (k == K_NO_LOG) {
            return "勾了但没有任何运行记录";
        }
        return "其他";
    }

    static String hint(int k) {
        if (k == K_NOT_IN) {
            return "日志里写着 scope skip，说明模块进了进程但把这包判成不该进：多半是专属文件 scope/<包名>.txt 里写着 none，或总表被覆盖";
        }
        if (k == K_UNEXPECTED) {
            return "不在作用域却出现了注入日志：检查是不是点过「全部应用」，或那个包有专属文件写着放行";
        }
        if (k == K_OWN_FILE) {
            return "这个包有 scope/<包名>.txt，模块只认它，不认总表。要改就改这个文件或删掉它";
        }
        if (k == K_NO_LOG) {
            return "勾了但容器里没跑过，或模块没装进那个应用。打开那个应用一次再看";
        }
        return "";
    }

    static HashMap<String, Pkg> parse() {
        return parse(20);
    }

    static HashMap<String, Pkg> parse(int maxDir) {
        HashMap<String, Pkg> m = new HashMap<String, Pkg>();
        HashMap<String, Dx.Hit> all = Dx.all(maxDir);
        for (String k : all.keySet()) {
            Dx.Hit h = all.get(k);
            Pkg e = new Pkg();
            e.pkg = k;
            e.skipped = h.skipped;
            e.entered = h.ok;
            e.ts = h.ts;
            e.sample = h.bad.length() == 0 ? null : h.bad;
            m.put(k, e);
        }
        return m;
    }

    static java.util.HashSet<String> ownFiles() {
        return new java.util.HashSet<String>(Own.names());
    }

    static String ownBody(String pkg) {
        return Own.body(pkg);
    }

    static ArrayList<Pkg> pick(HashMap<String, Pkg> m, int k, java.util.HashSet<String> expect, java.util.HashSet<String> own) {
        ArrayList<Pkg> out = new ArrayList<Pkg>();
        if (k == K_OWN_FILE) {
            for (String p : own) {
                Pkg e = m.get(p);
                if (e == null) {
                    e = new Pkg();
                    e.pkg = p;
                }
                out.add(e);
            }
            return out;
        }
        for (Pkg e : m.values()) {
            if (own.contains(e.pkg)) {
                continue;
            }
            if (k == K_NOT_IN && expect.contains(e.pkg) && e.skipped && !e.entered) {
                out.add(e);
            } else if (k == K_UNEXPECTED && !expect.contains(e.pkg) && e.entered) {
                out.add(e);
            }
        }
        java.util.Collections.sort(out, new java.util.Comparator<Pkg>() {
            public int compare(Pkg a, Pkg b) {
                return a.pkg.compareTo(b.pkg);
            }
        });
        return out;
    }

    static ArrayList<String> noLog(java.util.HashSet<String> expect, HashMap<String, Pkg> m, java.util.HashSet<String> own) {
        ArrayList<String> out = new ArrayList<String>();
        ArrayList<String> all = new ArrayList<String>(expect);
        java.util.Collections.sort(all);
        for (int i = 0; i < all.size(); i++) {
            String p = all.get(i);
            if (own.contains(p) || m.containsKey(p)) {
                continue;
            }
            out.add(p);
        }
        return out;
    }
}
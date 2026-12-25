package com.tyxy.box;

import java.util.ArrayList;

final class Trail {

    private Trail() {
    }

    static boolean has(ArrayList<String> list, String pkg) {
        if (list == null || pkg == null || pkg.length() == 0) {
            return false;
        }
        for (int i = 0; i < list.size(); i++) {
            if (pkg.equals(Box.tokPkg(list.get(i)))) {
                return true;
            }
        }
        return false;
    }

    static ArrayList<String> tpls(String pkg) {
        ArrayList<String> out = new ArrayList<String>();
        ArrayList<String> ns = Tpl.names();
        for (int i = 0; i < ns.size(); i++) {
            String nm = ns.get(i);
            if (has(Tpl.of(nm), pkg)) {
                out.add(nm);
            }
        }
        return out;
    }

    static String text(String pkg) {
        ArrayList<String> l = tpls(pkg);
        if (l.isEmpty()) {
            return "不在任何模板里";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < l.size() && i < 4; i++) {
            if (i > 0) {
                sb.append(" · ");
            }
            sb.append(l.get(i));
        }
        if (l.size() > 4) {
            sb.append(" 等 ").append(l.size()).append(" 个");
        }
        return sb.toString();
    }

    static String mods(String pkg, boolean[] on) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < on.length; i++) {
            if (on[i]) {
                if (sb.length() > 0) {
                    sb.append(" · ");
                }
                sb.append(Box.MODN[i]);
            }
        }
        return sb.length() == 0 ? "三个模块都没勾" : sb.toString();
    }
}
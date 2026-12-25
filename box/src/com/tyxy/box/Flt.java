package com.tyxy.box;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class Flt {

    static final String[] HIDE = new String[]{"com.tyxy.ga", "com.tyxy.fx"};

    public static List xp(List in) {
        ArrayList out = new ArrayList();
        try {
            if (in == null) {
                return out;
            }
            for (int i = 0; i < in.size(); i++) {
                Object o = in.get(i);
                String p = name(o);
                boolean hide = false;
                for (int k = 0; k < HIDE.length; k++) {
                    if (HIDE[k].equals(p)) {
                        hide = true;
                    }
                }
                if (!hide) {
                    out.add(o);
                }
            }
        } catch (Throwable t) {
        }
        return out;
    }

    public static List xpScope(List in, String guest, int user) {
        try {
            if (in == null) {
                return in;
            }
            HashMap map = scopeMap();
            if (map.size() == 0) {
                return in;
            }
            ArrayList out = new ArrayList();
            for (int i = 0; i < in.size(); i++) {
                Object o = in.get(i);
                String mp = name(o);
                boolean keep = false;
                for (int k = 0; k < HIDE.length; k++) {
                    if (HIDE[k].equals(mp)) {
                        keep = true;
                    }
                }
                if (!keep) {
                    String sc = (String) map.get(mp);
                    if (sc == null || sc.length() == 0 || "*".equals(sc)) {
                        keep = true;
                    } else if (guest != null && hit(sc, guest, user)) {
                        keep = true;
                    }
                }
                if (keep) {
                    out.add(o);
                }
            }
            return out;
        } catch (Throwable t) {
            return in;
        }
    }

    static boolean hit(String sc, String guest, int user) {
        String[] ps = sc.split(",");
        for (int i = 0; i < ps.length; i++) {
            String v = ps[i].trim();
            if (v.length() == 0) {
                continue;
            }
            String p = v;
            int u = -1;
            int k = v.lastIndexOf('@');
            if (k > 0) {
                p = v.substring(0, k);
                try {
                    u = Integer.parseInt(v.substring(k + 1).trim());
                } catch (Throwable t) {
                    u = -1;
                }
            }
            if (p.equals(guest) || guest.startsWith(p + ".")) {
                if (u < 0 || u == user) {
                    return true;
                }
            }
        }
        return false;
    }

    static String name(Object o) {
        try {
            java.lang.reflect.Field f = o.getClass().getField("packageName");
            Object v = f.get(o);
            return v == null ? null : String.valueOf(v);
        } catch (Throwable t) {
            return null;
        }
    }

    static HashMap scopeMap() {
        HashMap m = new HashMap();
        try {
            File f = scopeFile();
            if (f == null || !f.exists() || f.length() < 3) {
                return m;
            }
            String s = read(f);
            String[] ls = s.split("\n");
            for (int i = 0; i < ls.length; i++) {
                String line = ls[i].trim();
                int k = line.indexOf('=');
                if (k <= 0) {
                    continue;
                }
                m.put(line.substring(0, k).trim(), line.substring(k + 1).trim());
            }
        } catch (Throwable t) {
        }
        return m;
    }

    static File scopeFile() {
        try {
            Class<?> k = Class.forName("top.niunaijun.blackbox.BlackBoxCore");
            Object core = k.getMethod("get").invoke(null);
            Object c = k.getMethod("getContext").invoke(core);
            if (c instanceof android.content.Context) {
                File f = new File(((android.content.Context) c).getFilesDir(), "xp_scope.txt");
                if (f.exists()) {
                    return f;
                }
            }
        } catch (Throwable t) {
        }
        File s = new File("/sdcard/LizardBox/xp_scope.txt");
        if (s.exists()) {
            return s;
        }
        return null;
    }

    static String read(File f) {
        return Io.readTextAll(f, 262144);
    }
}
package com.tyxy.ga;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

public class Apps {

    static JSONArray CACHE;
    static long CACHE_AT;

    public static JSONArray list(boolean withSys, String q) {
        long now = System.currentTimeMillis();
        if (CACHE != null && now - CACHE_AT < 30000L) {
            return filter(CACHE, withSys, q);
        }
        JSONArray out = new JSONArray();
        try {
            Context c = Res.ctx();
            if (c == null) {
                return out;
            }
            PackageManager pm = c.getPackageManager();
            List<ApplicationInfo> all = pm.getInstalledApplications(0);
            String self = c.getPackageName();
            for (int i = 0; i < all.size(); i++) {
                ApplicationInfo ai = all.get(i);
                if (ai == null || ai.packageName == null) {
                    continue;
                }
                if (self.equals(ai.packageName)) {
                    continue;
                }
                boolean sys = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
                boolean upd = (ai.flags & ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0;
                if (sys && !upd && !withSys) {
                    continue;
                }
                JSONObject o = new JSONObject();
                try {
                    o.put("pkg", ai.packageName);
                    o.put("name", String.valueOf(pm.getApplicationLabel(ai)));
                    o.put("sys", sys && !upd);
                    o.put("ver", ver(pm, ai.packageName));
                } catch (Throwable t) {
                }
                out.put(o);
            }
        } catch (Throwable t) {
        }
        CACHE = out;
        CACHE_AT = now;
        return filter(out, withSys, q);
    }

    static String ver(PackageManager pm, String pkg) {
        try {
            PackageInfo pi = pm.getPackageInfo(pkg, 0);
            return pi == null ? "" : pi.versionName;
        } catch (Throwable t) {
            return "";
        }
    }

    static JSONArray filter(JSONArray src, boolean withSys, String q) {
        JSONArray out = new JSONArray();
        String k = q == null ? "" : q.trim().toLowerCase();
        try {
            for (int i = 0; i < src.length(); i++) {
                JSONObject o = src.optJSONObject(i);
                if (o == null) {
                    continue;
                }
                if (!withSys && o.optBoolean("sys", false)) {
                    continue;
                }
                if (k.length() > 0) {
                    String p = o.optString("pkg", "").toLowerCase();
                    String n = o.optString("name", "").toLowerCase();
                    if (p.indexOf(k) < 0 && n.indexOf(k) < 0) {
                        continue;
                    }
                }
                out.put(o);
                if (out.length() >= 400) {
                    break;
                }
            }
        } catch (Throwable t) {
        }
        return out;
    }

    public static JSONObject open(String pkg) {
        JSONObject r = new JSONObject();
        try {
            Context c = Res.ctx();
            if (c == null) {
                r.put("ok", false);
                r.put("err", "没有上下文");
                return r;
            }
            if (pkg == null || pkg.length() == 0) {
                r.put("ok", false);
                r.put("err", "pkg 是空的，先用 app.list 找包名");
                return r;
            }
            Intent it = c.getPackageManager().getLaunchIntentForPackage(pkg);
            if (it == null) {
                r.put("ok", false);
                r.put("err", "这个包没有可启动的界面：" + pkg);
                return r;
            }
            it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            it.addFlags(Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            c.startActivity(it);
            r.put("ok", true);
            r.put("pkg", pkg);
            r.put("next", "等 2 到 4 秒，模块会在新进程里加载，然后重新调 sys.info 看 pkg 是不是它");
        } catch (Throwable t) {
            try {
                r.put("ok", false);
                r.put("err", "拉不起来：" + (t.getMessage() == null ? t.toString() : t.getMessage()));
                r.put("tip", "安卓 10 以后后台启动受限，让用户在桌面上自己点开更稳");
            } catch (Throwable t2) {
            }
        }
        return r;
    }

    public static JSONObject info(String pkg) {
        JSONObject r = new JSONObject();
        try {
            Context c = Res.ctx();
            PackageManager pm = c.getPackageManager();
            PackageInfo pi = pm.getPackageInfo(pkg, 0);
            ApplicationInfo ai = pi.applicationInfo;
            r.put("ok", true);
            r.put("pkg", pkg);
            r.put("name", String.valueOf(pm.getApplicationLabel(ai)));
            r.put("ver", pi.versionName == null ? "" : pi.versionName);
            r.put("vcode", pi.versionCode);
            r.put("system", (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0);
            r.put("apk", ai.sourceDir);
            r.put("data", ai.dataDir);
            r.put("64", new File(ai.sourceDir).exists() ? is64(pm, pkg) : false);
        } catch (Throwable t) {
            try {
                r.put("ok", false);
                r.put("err", "没装这个包：" + pkg);
            } catch (Throwable t2) {
            }
        }
        return r;
    }

    static boolean is64(PackageManager pm, String pkg) {
        try {
            PackageInfo pi = pm.getPackageInfo(pkg, 0);
            return pi.applicationInfo != null && (pi.applicationInfo.flags & (1 << 21)) != 0;
        } catch (Throwable t) {
            return false;
        }
    }

    public static JSONArray procs() {
        JSONArray out = new JSONArray();
        try {
            File d = new File("/proc");
            String[] ls = d.list();
            if (ls == null) {
                return out;
            }
            ArrayList<JSONObject> tmp = new ArrayList<JSONObject>();
            for (int i = 0; i < ls.length && tmp.size() < 260; i++) {
                String n = ls[i];
                if (n.length() == 0) {
                    continue;
                }
                boolean allNum = true;
                for (int j = 0; j < n.length(); j++) {
                    char ch = n.charAt(j);
                    if (ch < '0' || ch > '9') {
                        allNum = false;
                        break;
                    }
                }
                if (!allNum) {
                    continue;
                }
                try {
                    String cmd = read(new File("/proc/" + n + "/cmdline"), 200);
                    if (cmd == null || cmd.length() == 0) {
                        continue;
                    }
                    JSONObject o = new JSONObject();
                    o.put("pid", Integer.parseInt(n));
                    o.put("name", cmd);
                    tmp.add(o);
                } catch (Throwable t) {
                }
            }
            Collections.sort(tmp, new Comparator<JSONObject>() {
                public int compare(JSONObject a, JSONObject b) {
                    return a.optInt("pid") - b.optInt("pid");
                }
            });
            for (int i = 0; i < tmp.size(); i++) {
                out.put(tmp.get(i));
            }
        } catch (Throwable t) {
        }
        return out;
    }

    static String read(File f, int max) {
        java.io.FileInputStream fi = null;
        try {
            if (!f.exists() || !f.canRead()) {
                return "";
            }
            fi = new java.io.FileInputStream(f);
            byte[] buf = new byte[max];
            int n = fi.read(buf);
            if (n <= 0) {
                return "";
            }
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < n; i++) {
                byte c = buf[i];
                b.append(c == 0 ? ' ' : (char) c);
            }
            return b.toString().trim();
        } catch (Throwable t) {
            return "";
        } finally {
            try {
                if (fi != null) {
                    fi.close();
                }
            } catch (Throwable t) {
            }
        }
    }

    public static JSONObject self() {
        JSONObject r = new JSONObject();
        try {
            Context c = Res.ctx();
            r.put("ok", true);
            r.put("pid", android.os.Process.myPid());
            r.put("pkg", c == null ? "" : c.getPackageName());
            r.put("proc", read(new File("/proc/" + android.os.Process.myPid() + "/cmdline"), 200));
            r.put("tids", new File("/proc/" + android.os.Process.myPid() + "/task").list() == null ? 0
                    : new File("/proc/" + android.os.Process.myPid() + "/task").list().length);
            r.put("engine", String.valueOf(Mem.engine()[0]));
        } catch (Throwable t) {
            try {
                r.put("ok", false);
                r.put("err", t.toString());
            } catch (Throwable t2) {
            }
        }
        return r;
    }
}
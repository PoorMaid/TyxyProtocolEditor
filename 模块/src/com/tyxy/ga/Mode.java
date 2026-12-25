package com.tyxy.ga;

import android.content.Context;

public class Mode {

    public static final String FULL = "full";
    public static final String BOX = "box";
    public static final String ABLE = "able";
    public static final String AUTO = "auto";

    static String cur;

    public static boolean inBoxProc() {
        try {
            String cl = Env.cmdline().toLowerCase(java.util.Locale.US);
            return cl.indexOf("blackbox") >= 0 || cl.indexOf("niunaijun") >= 0;
        } catch (Throwable t) {
            return false;
        }
    }

    public static String detect(Context c) {
        if (inBoxProc()) {
            return BOX;
        }
        try {
            if (Probe.active(c)) {
                return BOX;
            }
        } catch (Throwable t) {
        }
        String fw = Env.framework();
        if (fw.indexOf("容器") >= 0 || fw.indexOf("多开") >= 0) {
            return BOX;
        }
        int v = Diag.xpVer();
        if (v > 0) {
            return FULL;
        }
        try {
            if (Able.ready() || Perm.able(c)) {
                return ABLE;
            }
        } catch (Throwable t2) {
        }
        if (Env.hasRoot()) {
            return FULL;
        }
        try {
            if (boxPkg(c)) {
                return BOX;
            }
        } catch (Throwable t3) {
        }
        return ABLE;
    }

    static boolean boxPkg(Context c) {
        if (c == null) {
            return false;
        }
        try {
            android.content.pm.PackageManager pm = c.getPackageManager();
            String[] ps = new String[]{"top.niunaijun.blackboxa64", "top.niunaijun.blackboxa32",
                    "top.niunaijun.blackboxa", "com.tyxy.box"};
            for (int i = 0; i < ps.length; i++) {
                pm.getPackageInfo(ps[i], 0);
                return true;
            }
        } catch (Throwable t) {
        }
        return false;
    }

    public static String get(Context c) {
        if (cur != null) {
            return cur;
        }
        String v = Cfg.get("runmode", "");
        if (FULL.equals(v) || BOX.equals(v) || ABLE.equals(v)) {
            cur = v;
            return cur;
        }
        String d = detect(c);
        cur = d;
        Cfg.put("runmode", d);
        Cfg.put("runmode_auto", d);
        return cur;
    }

    public static void set(Context c, String v) {
        if (AUTO.equals(v)) {
            cur = null;
            Cfg.put("runmode", "");
            cur = detect(c);
            Cfg.put("runmode", cur);
            Cfg.put("runmode_auto", cur);
            return;
        }
        cur = FULL.equals(v) ? FULL : (ABLE.equals(v) ? ABLE : BOX);
        Cfg.put("runmode", cur);
        Cfg.put("runmode_auto", cur);
    }

    public static boolean isBox(Context c) {
        return BOX.equals(get(c));
    }

    public static boolean isFull(Context c) {
        return FULL.equals(get(c));
    }

    public static boolean isAble(Context c) {
        return ABLE.equals(get(c));
    }

    public static String name(Context c) {
        if (isAble(c)) {
            return "无障碍模式";
        }
        return isBox(c) ? "容器模式" : "普通模式";
    }

    public static String sub(Context c) {
        if (isAble(c)) {
            return "免 root、免容器：靠无障碍点屏幕 + 悬浮窗 + 通知保活 + 电池豁免 + Shizuku";
        }
        return isBox(c) ? "免 root 容器（虚拟机/双开）：功能不全关，走能走的那条路" : "完整框架（root + LSPosed / Magisk）：全功能";
    }

    public static String why(Context c) {
        try {
            if (Able.ready()) {
                return "无障碍服务已连上";
            }
        } catch (Throwable t) {
        }
        int v = Diag.xpVer();
        if (v > 0) {
            return "读得到 XposedBridge v" + v;
        }
        boolean pa = false;
        try {
            pa = Probe.active(c);
        } catch (Throwable t) {
        }
        if (pa) {
            return "有注入记录、读不到框架类，这是容器注入的样子";
        }
        String cl = Env.cmdline();
        if (cl.indexOf(':') > 0) {
            return "进程名 " + cl + " 带冒号后缀，是多开/容器派生进程";
        }
        if (Env.hasRoot()) {
            return "本机有 root 但框架没连上";
        }
        return "既没 root 也读不到框架类";
    }

    public static int cap(Context c, String k) {
        boolean box = isBox(c);
        boolean able = isAble(c);
        if ("hook".equals(k)) {
            return 2;
        }
        if ("mem".equals(k)) {
            return able ? 0 : (box ? 1 : 2);
        }
        if ("fs".equals(k)) {
            return able ? 1 : (box ? 1 : 2);
        }
        if ("root".equals(k)) {
            return box || able ? 0 : 1;
        }
        if ("shell".equals(k)) {
            if (able) {
                return Shk.granted() ? 1 : 0;
            }
            return box ? 0 : 1;
        }
        return 2;
    }

    public static String route(Context c, String k) {
        boolean box = isBox(c);
        boolean able = isAble(c);
        if (able) {
            if ("mem".equals(k)) {
                return "无障碍模式不碰内存（没有 root、没有注入）。要改东西走这几条：无障碍按文字点界面、悬浮窗盖在上面操作、文件读写改存档与配置、网络规则改返回。脚本和 AI 接口一样能调。";
            }
            if ("hook".equals(k)) {
                return "无障碍模式没有进程内 hook。要 hook 就换容器模式或普通模式，这里不假装有。";
            }
            if ("fs".equals(k)) {
                return "能读公共存储和本应用目录（给了文件权限之后）；别的应用私有目录读不到，这是系统沙箱。";
            }
            if ("shell".equals(k)) {
                return Shk.granted() ? "Shizuku 已授权，可以借它的身份执行 shell。" : "装 Shizuku 并授权给本应用之后，可以借它的身份执行 shell；没授权时这条走不了。";
            }
            if ("root".equals(k)) {
                return "没有 root。要用到系统级的地方走 Shizuku。";
            }
        }
        if ("mem".equals(k)) {
            if (box) {
                return "先走 native process_vm_readv，再走 /proc/<pid>/mem；两条都不通就改走「净化」页的数据库 / 配置文件 / 网络返回，或者「编辑」页改界面——都能改到东西，只是不用内存这条。";
            }
            return "直读 /proc/self/mem，native 通道做备份路，写回前会读回比对。";
        }
        if ("hook".equals(k)) {
            if (box) {
                return "容器把模块塞进目标应用进程，hook 全部可用；作用域只覆盖容器里装的应用，外面的应用碰不到。";
            }
            return "在目标应用进程里挂 hook，作用域按包名勾选。";
        }
        if ("fs".equals(k)) {
            if (box) {
                return "能读应用自己可见的范围和 /sdcard；/data 下别人家的目录读不到，这是系统沙箱，不是模块的问题。要看别的应用数据，用「净化」页的导出或备份功能。";
            }
            return "root 下能直接浏览 /data，改文件前会自动留 .tyxybak。";
        }
        if ("root".equals(k)) {
            if (box) {
                return "容器模式没有真 root。需要 root 的事（改系统分区、跨应用私有目录）本来就不做，别在这上面耗时间。";
            }
            return "有 root，但危险动作（匿名 so 加载、抹 maps）按你的要求一律不做。";
        }
        return "";
    }
}
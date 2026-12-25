package com.tyxy.ga;

import android.app.Activity;
import android.content.Context;

public class Gate {

    public static final String NONE = "none";
    public static final String SHIZUKU = "shizuku";
    public static final String DHIZUKU = "dhizuku";
    public static final String ROOT = "root";
    public static final String ABLE = "able";

    public static String best(Context c) {
        if (c == null) {
            c = Res.ctx();
        }
        if (Shk.granted()) {
            return SHIZUKU;
        }
        if (c != null && Dz.granted(c)) {
            return DHIZUKU;
        }
        if (Root.state == Root.OK) {
            return ROOT;
        }
        if (Able.ready()) {
            return ABLE;
        }
        return NONE;
    }

    public static String shLine(Context c) {
        try {
            if (!Shk.binder()) {
                return Shk.installed(c) ? "装了，服务没跑起来" : "没装（要装 Shizuku 应用）";
            }
            if (Shk.granted()) {
                return "已授权，能跑命令";
            }
            return "服务在跑，没给本应用授权";
        } catch (Throwable t) {
            return "状态读不到";
        }
    }

    public static String dzLine(Context c) {
        try {
            if (!Dz.installed(c)) {
                return "没装（要装 Dhizuku）";
            }
            if (Dz.ownerPkg(c).length() == 0) {
                return "装了，没激活成设备所有者";
            }
            if (!Dz.granted(c)) {
                return "已激活，没给本应用授权";
            }
            return "已授权，能跑命令、能读写委托范围";
        } catch (Throwable t) {
            return "状态读不到";
        }
    }

    public static String rootLine() {
        if (Root.state == Root.OK) {
            return "已授权" + (Root.who.length() == 0 ? "" : ("（" + Root.who + "）"));
        }
        if (Root.state == Root.NO) {
            return "没拿到（没装管理器，或者拒了）";
        }
        return "还没试过";
    }

    public static String name(String k) {
        if (SHIZUKU.equals(k)) {
            return "Shizuku";
        }
        if (DHIZUKU.equals(k)) {
            return "Dhizuku";
        }
        if (ROOT.equals(k)) {
            return "root";
        }
        if (ABLE.equals(k)) {
            return "无障碍";
        }
        return "还没通任何一条";
    }

    public static String text(Context c) {
        if (c == null) {
            c = Res.ctx();
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Shizuku — ").append(shLine(c)).append("\n");
        sb.append("Dhizuku — ").append(dzLine(c)).append("\n");
        sb.append("root — ").append(rootLine()).append("\n");
        sb.append("无障碍 — ").append(Able.ready() ? "已连上，能点屏幕、读界面" : "没开（去设置页开）").append("\n");
        sb.append("优先走 — ").append(name(best(c)));
        return sb.toString();
    }

    public static String ask(Activity a) {
        Context c = a == null ? Res.ctx() : a;
        if (c == null) {
            return "没有上下文";
        }
        if (Shk.granted()) {
            return "Shizuku 已经通了：" + name(best(c));
        }
        if (Shk.binder()) {
            Shk.request(a);
            return "已向 Shizuku 申请：" + Shk.last;
        }
        if (Shk.installed(c)) {
            return "Shizuku 装了但服务没跑：先打开 Shizuku 应用让它跑起来再点";
        }
        if (Dz.installed(c) && Dz.ownerPkg(c).length() == 0) {
            return "Dhizuku 装了但没激活成设备所有者：先去 Dhizuku 里点激活";
        }
        if (Dz.installed(c) && !Dz.granted(c)) {
            Dz.request(a);
            return "已拉起 Dhizuku 授权页：" + Dz.last;
        }
        if (Root.state != Root.OK) {
            return "前两条不通，走 root：去点「申请 root」，会弹你自己的管理器";
        }
        return "已经有一条通了：" + name(best(c));
    }

    public static String hint() {
        return "无障碍 + Shizuku/Dhizuku 可以叠着用：无障碍管点屏幕、读界面、按文字点控件（不需要 root 也不需要容器），Shizuku/Dhizuku 管跑命令、读写受保护目录、装应用。两样凑一起，很多原本要 root 的活也能干。\n\n三条通道各管一段，互不替代：\n· Shizuku：手机得装 Shizuku 应用并让它跑着，授权框由 Shizuku 弹出，给的是 shell 级权限。\n· Dhizuku：手机得装 Dhizuku 并激活成设备所有者，授权框由 Dhizuku 弹出，给的是设备所有者级权限。\n· root：直接向 root 管理器（Magisk / KernelSU / APatch）申请，弹的是管理器自己的框。\n三条都不通时：界面操作走无障碍，文件走普通存储权限，功能不会整块消失。";
    }
}
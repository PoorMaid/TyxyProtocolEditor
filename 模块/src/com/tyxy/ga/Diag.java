package com.tyxy.ga;

import android.app.Activity;
import android.content.Context;

public class Diag {
    public static int xpVer() {
        try {
            Class<?> c = Class.forName("de.robv.android.xposed.XposedBridge");
            java.lang.reflect.Method m = c.getMethod("getXposedVersion");
            Object o = m.invoke(null);
            if (o == null) {
                return 0;
            }
            return ((Integer) o).intValue();
        } catch (Throwable t) {
            return -1;
        }
    }

    public static String[][] rows(Activity c) {
        java.util.ArrayList<String[]> r = new java.util.ArrayList<String[]>();
        int v = xpVer();
        boolean inC = (v < 0) && Probe.active(c);
        boolean box = Mode.isBox(c);
        r.add(new String[]{"运行模式", Mode.name(c), Mode.why(c) + " · " + Mode.sub(c)
                + "。这个模式是第一次启动自动判的，之后只在设置里手动改，不会自己变；改它只会调整提示和优先走的通道，功能不会因此被关掉。", box ? "2" : "1"});
        r.add(new String[]{"隐身加固", Stealth.on ? (box ? "跳过（容器模式）" : "开") : "关",
                box ? "容器模式下这三项本来就用不上（虚拟机里没有真 root，系统自己会挡），所以自动跳过，其它功能一个都不少。"
                        : (Stealth.how.length() == 0 ? "启动时会把 native 库改成内存加载，加载完不留文件。" : (Stealth.how + "。"))
                        + "想看细节去设置页「隐身加固」点「看状态」。", box ? "2" : "1"});
        if (v > 0) {
            r.add(new String[]{"框架接入", "已连接", "XposedBridge v" + v + "，模块类能在当前进程里找到", "1"});
        } else if (inC || box) {
            r.add(new String[]{"框架接入", "容器内运行", "免 root 容器（虚拟机/双开）通常不会把框架类放进本应用自己的进程，所以这里读不到 XposedBridge，这是正常的，不代表没注入。下面「自身注入」才是实据。", "2"});
        } else {
            r.add(new String[]{"框架接入", "未连接", "当前进程里没有 XposedBridge，也没看到注入记录。要么模块没启用，要么这个环境不支持。", "0"});
        }
        boolean pa = Probe.active(c);
        if (pa) {
            r.add(new String[]{"自身注入", "已注入", "探针 pid " + Probe.pid(c) + " · " + Probe.when(c) + " · 本应用确实被框架注入过", "1"});
        } else {
            r.add(new String[]{"自身注入", "未见注入", "把「田园蜥蜴辅助」本身勾进作用域，强制停止后再打开。这步只是检测，不会在界面加球", "0"});
        }
        int seen = 0;
        try {
            seen = Desk.seen(c).size();
        } catch (Throwable t) {
            seen = 0;
        }
        if (seen > 0) {
            r.add(new String[]{"目标注入", "有记录", "已有 " + seen + " 个应用被真正注入过（不是配置，是实际记录）", "1"});
        } else {
            r.add(new String[]{"目标注入", "还没记录", "把要改的游戏勾进作用域，强制停止它再打开，它会自己记一笔", "0"});
        }
        try {
            int pf = Native.pvmFlags();
            r.add(new String[]{"原生通道", Native.pvmText(), "process_vm_readv/writev 直接对本进程读写，不经过 /proc/self/mem。"
                    + (pf == 3 ? "现在这条是通的，容器模式就靠它当主路。" : "这条不通时用 proc 通道，两条都不通再走「净化」「编辑」。")
                    + " maps 来源 " + (Mem.mapsVia.length() > 0 ? Mem.mapsVia : "还没读过"), pf == 3 ? "1" : (pf > 0 ? "2" : "0")});
        } catch (Throwable tn) {
        }
        String rd = Mem.probeRead();
        if (rd.startsWith("OK")) {
            r.add(new String[]{"读内存", "通过", "能读本进程内存映射（" + rd + "）· 通道 " + (Mem.chan.length() > 0 ? Mem.chan : "proc/self/mem"), "1"});
        } else {
            r.add(new String[]{"读内存", "换条路", rd + "。已试过 native 直读、/proc/self/mem、/proc/<pid>/mem、task 目录几条路。"
                    + Mode.route(c, "mem"), box ? "2" : "0"});
        }
        try {
            boolean rt = Env.hasRoot();
            String fw = Env.framework();
            r.add(new String[]{"运行环境", Env.mode(), "root " + Env.rootText() + " · 框架 " + fw + " · 进程 " + Env.cmdline()
                    + (box ? "。容器环境里 root 栏是「无」属于正常。" : ""), rt ? "1" : (box ? "2" : "0")});
        } catch (Throwable t) {
        }
        try {
            String abi = android.os.Build.SUPPORTED_ABIS.length > 0 ? android.os.Build.SUPPORTED_ABIS[0] : "?";
            r.add(new String[]{"进程位数", Mem.ptrBits() + " 位", "ABI " + abi + " · 指针扫描按 " + (Mem.ptrBits() / 8) + " 字节找，32 位应用别按 8 字节找", "1"});
        } catch (Throwable t) {
        }
        try {
            int th = Tasks.live("tyxy-");
            r.add(new String[]{"后台线程", th + " 个", "tyxy- 开头的后台活。数字一直往上爬说明有线程没退干净，工具页「后台任务」能看具体是谁", th > 8 ? "0" : (th > 4 ? "2" : "1")});
        } catch (Throwable tt) {
        }
        try {
            int fz = Mem.frozenCount();
            if (Cfg.low && fz > 60) {
                r.add(new String[]{"开关组合", "互相拖", "低功耗开着，同时冻结了 " + fz + " 条：追写间隔被放慢 3 倍，条目还多，卡顿会叠在一起。冻结压到 30 条内，或者关低功耗", "0"});
            } else if (fz > 200) {
                r.add(new String[]{"冻结规模", fz + " 条", "冻结条数越多每轮追写越久。只留真正要锁的，其余用「只留这页」或冻结组按需开", "2"});
            }
        } catch (Throwable tf) {
        }
        try {
            int tot = Mem.addr.size();
            if (tot >= 120000) {
                r.add(new String[]{"结果规模", "顶到上限", "已经有 " + tot + " 条，超过上限的匹配没被记下来。再加一个条件筛一遍，或者换类型缩小范围", "2"});
            }
        } catch (Throwable tm2) {
        }
        int injOn = 0;
        try {
            injOn = Inj.onCount();
        } catch (Throwable ti2) {
        }
        if (injOn >= 8) {
            r.add(new String[]{"注入项", injOn + " 项同时开", "hook 越多，应用启动越慢、越容易被别的检测盯上。先只留当前要用的 1~2 项，其余关掉", "2"});
        }
        r.add(new String[]{"写内存", "需实测", "权限只能真写一次才知道。到目标应用的「内存」页点「自检写入」，会在可写段写回原值再读回比对，不改任何数据", "2"});
        return r.toArray(new String[r.size()][]);
    }
}

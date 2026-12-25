package com.tyxy.ga;

import android.content.Context;
import android.os.Environment;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;

public class Diag2 {

    public static File logDir() {
        File d = new File(Environment.getExternalStorageDirectory(), "Download/TYXY/logs");
        if (!d.exists()) {
            d.mkdirs();
        }
        return d;
    }

    static String tail(File f, int max) {
        if (f == null || !f.isFile()) {
            return "";
        }
        try {
            FileInputStream in = new FileInputStream(f);
            long len = f.length();
            long skip = len > max ? len - max : 0;
            if (skip > 0) {
                in.skip(skip);
            }
            byte[] b = new byte[(int) (len - skip)];
            int n = in.read(b);
            in.close();
            if (n <= 0) {
                return "";
            }
            return new String(b, 0, n, "UTF-8");
        } catch (Throwable t) {
            return "";
        }
    }

    public static String export(Context c) {
        StringBuilder sb = new StringBuilder();
        sb.append("田园蜥蜴 诊断导出\n");
        sb.append("时间：").append(new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date())).append("\n");
        try {
            android.content.pm.PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            sb.append("模块版本：").append(pi.versionName).append(" (").append(pi.versionCode).append(")\n");
        } catch (Throwable t) {
            sb.append("模块版本：读不到\n");
        }
        sb.append("机型：").append(android.os.Build.MANUFACTURER).append(" ").append(android.os.Build.MODEL).append("\n");
        sb.append("系统：Android ").append(android.os.Build.VERSION.RELEASE).append(" (API ").append(android.os.Build.VERSION.SDK_INT).append(")\n");
        sb.append("进程位：").append(android.os.Process.is64Bit() ? "64" : "32").append("\n");
        sb.append("运行模式：").append(Mode.name(c)).append("（").append(Mode.why(c)).append("）\n");
        sb.append("文件通道：").append(Fs.backend()).append("\n");
        sb.append("授权通道：").append(Gate.name(Gate.best(c))).append("\n");
        sb.append("无障碍：").append(Able.ready() ? "已连" : "没连").append("\n");
        sb.append("隐身：").append(Stealth.status()).append("\n");
        sb.append("脚本集：").append(Pack.LIST.size()).append(" 个\n");
        sb.append("注入球：").append(Ball.on ? ("在 · " + Ball.lx + "," + Ball.ly + (Ball.lifted ? " 让位中" : "")) : "没建（" + Ball.last + "）").append("\n");
        sb.append("球设置：").append("方式 ").append(Cfg.get("sysmode", "auto")).append(" · 大小 ").append(Cfg.get("ballsize", "46")).append(" · 透明 ").append(Cfg.get("ballalpha", "95")).append(" · 贴边 ").append(Cfg.get("ballsnap", "1")).append("\n");
        sb.append("常驻球：").append(BallSvc.on ? "开" : "关").append("\n");
        sb.append("AI 端口：").append(Bridge.port).append("（").append(Bridge.on ? "在跑" : "没跑").append("）\n");
        sb.append("\n===== 权限 =====\n").append(Perm.text(c)).append("\n");
        sb.append("\n===== 三通道 =====\n").append(Gate.text(c)).append("\n");
        sb.append("\n===== 自检 =====\n");
        try {
            String[][] rows = Diag.rows((android.app.Activity) null);
            for (int i = 0; i < rows.length; i++) {
                sb.append(rows[i][0]).append("：").append(rows[i][1]);
                if (rows[i][2] != null && rows[i][2].length() > 0) {
                    sb.append(" · ").append(rows[i][2]);
                }
                sb.append("\n");
            }
        } catch (Throwable t) {
            sb.append("自检读不到：").append(t).append("\n");
        }
        sb.append("\n===== 启动日志（尾部） =====\n");
        sb.append(tail(new File(Cfg.DIR, "boot.txt"), 20000));
        sb.append("\n===== 崩溃记录（尾部） =====\n");
        sb.append(tail(new File(Cfg.DIR, "crash.txt"), 20000));
        sb.append("\n===== 容器日志（尾部） =====\n");
        sb.append(tail(new File(Environment.getExternalStorageDirectory(), "LizardBox/log.txt"), 12000));
        sb.append("\n===== 作用域 =====\n");
        sb.append(Scope.dump()).append("\n");

        String nm = "tyxy-log-" + new java.text.SimpleDateFormat("yyyyMMdd-HHmmss").format(new java.util.Date()) + ".txt";
        File out = new File(logDir(), nm);
        try {
            FileOutputStream o = new FileOutputStream(out);
            OutputStreamWriter w = new OutputStreamWriter(o, "UTF-8");
            w.write(sb.toString());
            w.flush();
            w.close();
            o.close();
            return "已导出：" + out.getAbsolutePath() + "（" + out.length() + " B）";
        } catch (Throwable t) {
            return "导出失败：" + t;
        }
    }

    public static String list() {
        File d = logDir();
        File[] fs = d.listFiles();
        if (fs == null || fs.length == 0) {
            return "还没有导出过日志";
        }
        java.util.Arrays.sort(fs);
        StringBuilder sb = new StringBuilder();
        for (int i = fs.length - 1; i >= 0 && sb.length() < 4000; i--) {
            sb.append(fs[i].getName()).append("  ").append(fs[i].length()).append(" B\n");
        }
        return sb.toString();
    }

    public static String clearOld(int keep) {
        File d = logDir();
        File[] fs = d.listFiles();
        if (fs == null) {
            return "没有日志";
        }
        java.util.Arrays.sort(fs);
        int del = 0;
        for (int i = 0; i < fs.length - keep; i++) {
            if (fs[i].delete()) {
                del++;
            }
        }
        return "清了 " + del + " 个旧日志";
    }
}
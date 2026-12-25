package com.tyxy.ga;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

public class Shk {

    public static volatile String last = "";
    static boolean reg;

    public static boolean binder() {
        try {
            return rikka.shizuku.Shizuku.pingBinder();
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean granted() {
        try {
            return binder() && rikka.shizuku.Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    static void reg() {
        if (reg) {
            return;
        }
        try {
            rikka.shizuku.Shizuku.addRequestPermissionResultListener(new rikka.shizuku.Shizuku.OnRequestPermissionResultListener() {
                public void onRequestPermissionResult(int code, int r) {
                    last = r == PackageManager.PERMISSION_GRANTED ? "已授权" : ("被拒（" + r + "）");
                }
            });
            reg = true;
        } catch (Throwable t) {
        }
    }

    public static boolean request(Activity a) {
        try {
            reg();
            if (!binder()) {
                boolean op = false;
                try {
                    Context c = a == null ? Res.ctx() : a;
                    Intent i = c.getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");
                    if (i != null) {
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        c.startActivity(i);
                        op = true;
                    }
                } catch (Throwable t2) {
                }
                last = op ? "Shizuku 没在跑，已经帮你打开它，先在里面启动服务，回来再点一次" : "没连上 Shizuku：先装它并启动服务";
                return false;
            }
            rikka.shizuku.Shizuku.requestPermission(4001);
            last = "已弹授权框，去 Shizuku 里点允许";
            return true;
        } catch (Throwable t) {
            last = "申请失败：" + t;
            return false;
        }
    }

    static long probeAt;
    static String probeText = "";

    public static String probe() {
        if (System.currentTimeMillis() - probeAt < 3000) {
            return probeText;
        }
        probeAt = System.currentTimeMillis();
        String r = exec("id");
        String low = r == null ? "" : r.toLowerCase(java.util.Locale.US);
        if (low.indexOf("uid=0") >= 0 || low.indexOf("uid=2000") >= 0 || low.indexOf("shell") >= 0) {
            probeText = "实测可以执行（" + r.trim() + "）";
        } else {
            probeText = "实测执行不通：" + (r == null ? "空" : r.trim());
        }
        return probeText;
    }

    public static boolean installed(Context c) {
        try {
            c.getPackageManager().getPackageInfo("moe.shizuku.privileged.api", 0);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static String status(Context c) {
        StringBuilder sb = new StringBuilder();
        sb.append("Shizuku：");
        if (!installed(c) && !binder()) {
            sb.append("没装/没在跑");
        } else if (!binder()) {
            sb.append("装了但没连上（去打开 Shizuku 服务）");
        } else if (granted()) {
            sb.append("已授权，可以执行命令");
        } else {
            sb.append("在跑，还没授权给本应用");
        }
        sb.append(" · Dhizuku：");
        int dz = dzInstalled(c);
        if (dz == 0) {
            sb.append("没装");
        } else if (Dz.ownerPkg(c).length() == 0) {
            sb.append("装了，没激活成设备所有者");
        } else {
            sb.append(Dz.granted(c) ? "已授权，可调用" : "已激活，还没授权给本应用");
        }
        if (last.length() > 0) {
            sb.append(" · 最近：").append(last);
        }
        return sb.toString();
    }

    public static int dzInstalled(Context c) {
        try {
            c.getPackageManager().getPackageInfo("com.rosan.dhizuku", 0);
            return 1;
        } catch (Throwable t) {
            return 0;
        }
    }

    public static boolean dzOpen(Context c) {
        try {
            Intent i = c.getPackageManager().getLaunchIntentForPackage("com.rosan.dhizuku");
            if (i == null) {
                last = "没装 Dhizuku";
                return false;
            }
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static String exec(String cmd) {
        if (cmd == null || cmd.trim().length() == 0) {
            return "命令是空的";
        }
        if (!granted()) {
            return "没有 Shizuku 授权，先在设置里点「申请 Shizuku」";
        }
        Process p = null;
        try {
            java.lang.reflect.Method m = rikka.shizuku.Shizuku.class.getDeclaredMethod("newProcess", String[].class, String[].class, String.class);
            m.setAccessible(true);
            p = (Process) m.invoke(null, new String[]{"sh", "-c", cmd}, null, null);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            InputStream is = p.getInputStream();
            byte[] b = new byte[4096];
            long end = System.currentTimeMillis() + 15000;
            int n;
            while (System.currentTimeMillis() < end && (n = is.read(b)) > 0) {
                bo.write(b, 0, n);
                if (bo.size() > 262144) {
                    break;
                }
            }
            String out = bo.toString("UTF-8");
            last = "执行完：" + cmd;
            return out;
        } catch (Throwable t) {
            last = "执行失败：" + t;
            return "执行失败：" + t;
        } finally {
            try {
                if (p != null) {
                    p.destroy();
                }
            } catch (Throwable t) {
            }
        }
    }

    public static String hint() {
        return "Shizuku 是免 root 里能拿到系统级权限的一条正规路：手机上开着 Shizuku 服务、本应用被授权之后，可以用它的身份执行 shell 命令（装应用、改设置、读私有目录的部分内容）。Dhizuku 是另一套（设备所有者方向），本版本只做检测和跳转，不假装能调它的 API。";
    }
}
package com.tyxy.ga;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public class Root {

    public static volatile int state;
    public static volatile String last = "";
    public static volatile String who = "";

    public static final int UNKNOWN = 0;
    public static final int OK = 1;
    public static final int NO = 2;

    public static boolean ready() {
        if (state == OK) {
            return true;
        }
        if (state == NO) {
            return false;
        }
        return ask();
    }

    public static boolean ask() {
        String out = run("id", 25000);
        if (out != null && out.indexOf("uid=0") >= 0) {
            state = OK;
            who = mgr();
            last = "已拿到 root" + (who.length() == 0 ? "" : ("（" + who + "）"));
            return true;
        }
        state = NO;
        last = out == null ? "su 没响应（没装 root 管理器，或者弹窗被忽略）" : ("su 有回但不像 root：" + cut(out));
        return false;
    }

    public static String mgr() {
        try {
            String out = run("getprop ro.boot.verifiedbootstate; getprop ro.build.tags", 8000);
            StringBuilder sb = new StringBuilder();
            try {
                android.content.Context c = Res.ctx();
                String[] ps = new String[]{"com.topjohnwu.magisk", "me.weishu.kernelsu", "me.bmax.apatch", "io.github.vvb2060.magisk"};
                for (int i = 0; i < ps.length; i++) {
                    try {
                        c.getPackageManager().getPackageInfo(ps[i], 0);
                        if (sb.length() > 0) {
                            sb.append(" / ");
                        }
                        sb.append(ps[i]);
                    } catch (Throwable t) {
                    }
                }
            } catch (Throwable t) {
            }
            return sb.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    static String cut(String s) {
        if (s == null) {
            return "";
        }
        String t = s.replace("\n", " ").trim();
        return t.length() > 160 ? t.substring(0, 160) : t;
    }

    public static String exec(String cmd) {
        if (cmd == null || cmd.trim().length() == 0) {
            return "命令是空的";
        }
        String out = run(cmd, 20000);
        return out == null ? ("执行失败：" + last) : out;
    }

    public static String run(String cmd, int timeoutMs) {
        Process p = null;
        try {
            p = Runtime.getRuntime().exec(new String[]{"su", "-c", cmd});
        } catch (Throwable t) {
            last = "叫不起 su：" + t.getMessage();
            return null;
        }
        final Process fp = p;
        final ByteArrayOutputStream bo = new ByteArrayOutputStream();
        Thread rd = new Thread(new Runnable() {
            public void run() {
                try {
                    InputStream is = fp.getInputStream();
                    byte[] b = new byte[4096];
                    int n;
                    while ((n = is.read(b)) > 0) {
                        bo.write(b, 0, n);
                        if (bo.size() > 262144) {
                            break;
                        }
                    }
                } catch (Throwable t) {
                }
                try {
                    InputStream es = fp.getErrorStream();
                    byte[] b = new byte[2048];
                    int n;
                    while ((n = es.read(b)) > 0) {
                        bo.write(b, 0, n);
                        if (bo.size() > 262144) {
                            break;
                        }
                    }
                } catch (Throwable t) {
                }
            }
        }, "tyxy-su-read");
        rd.setDaemon(true);
        rd.start();
        try {
            OutputStream os = p.getOutputStream();
            os.write(cmd.getBytes("UTF-8"));
            os.write('\n');
            os.flush();
        } catch (Throwable t) {
        }
        try {
            long end = System.currentTimeMillis() + timeoutMs;
            while (System.currentTimeMillis() < end) {
                try {
                    int r = p.exitValue();
                    rd.join(400);
                    String out = bo.toString("UTF-8");
                    if (out.length() == 0) {
                        last = "命令跑完没输出（exit " + r + "）";
                    }
                    return out;
                } catch (IllegalThreadStateException e) {
                    Thread.sleep(120);
                }
            }
            last = "超时 " + (timeoutMs / 1000) + " 秒：可能在等你在管理器里点允许";
            try {
                p.destroy();
            } catch (Throwable t) {
            }
            String out = bo.toString("UTF-8");
            return out.length() == 0 ? null : out;
        } catch (Throwable t) {
            last = "读结果出错：" + t;
            return null;
        }
    }

    public static String status() {
        String s;
        if (state == OK) {
            s = "root 已授权" + (who.length() == 0 ? "" : (" · " + who));
        } else if (state == NO) {
            s = "root 没拿到";
        } else {
            s = "还没试过";
        }
        if (last.length() > 0) {
            s = s + " · " + last;
        }
        return s;
    }

    public static String hint() {
        return "点「申请 root」会跑一次 su，第一次会弹出你的 root 管理器（Magisk / KernelSU / APatch）的授权框，点允许就行。拿到之后可以用它的身份执行 shell，和 Shizuku 是两条独立的路，哪条通走哪条。";
    }
}
package com.tyxy.ga;

public class Native {

    public static boolean ok;
    public static boolean lite;
    public static String msg = "";

    static {
        try {
            String sh = "";
            try {
                sh = Stealth.loadLib();
            } catch (Throwable st) {
                sh = "";
            }
            if (sh.length() == 0 || sh.indexOf("系统默认加载") >= 0 || sh.indexOf("失败") >= 0) {
                System.loadLibrary("tyxy");
            }
            ok = true;
            msg = hello();
            if (sh.length() > 0) {
                msg = msg + " · " + sh;
            }
            lite = msg != null && msg.indexOf("arm32") >= 0;
        } catch (Throwable t) {
            ok = false;
            msg = t.toString() + " / " + android.os.Build.SUPPORTED_ABIS[0];
        }
    }

    static native String hello();

    static native int ok();

    public static native int protect(long addr, long len);

    public static native long sym(String lib, String name);

    public static native long base(String lib);

    public static native int patch(long target, long repl);

    public static native void speed(int perMille);

    public static native int hookClock();

    public static native int hookClockV(int vdso);

    public static native int hookNet(int dropPerMille);

    public static native long[] stats();

    public static native void reset();

    public static native int netRule(byte[] pat, byte[] rep);

    public static native int netClearRules();

    public static native long netHits();

    public static int addRule(String spec) {
        if (!ok || spec == null) {
            return -1;
        }
        String[] lines = spec.split("\n");
        int n = 0;
        for (int i = 0; i < lines.length; i++) {
            String ln = lines[i].trim();
            if (ln.length() == 0) {
                continue;
            }
            int g = ln.indexOf('>');
            if (g <= 0) {
                continue;
            }
            byte[] a = hex(ln.substring(0, g));
            byte[] b = hex(ln.substring(g + 1));
            if (a == null || b == null || a.length == 0 || b.length == 0) {
                continue;
            }
            if (netRule(a, b) > 0) {
                n++;
            }
        }
        return n;
    }

    static boolean NET_ON_FLAG = true;

    public static boolean netOnFlag() {
        return NET_ON_FLAG;
    }

    public static int netOn(int on) {
        NET_ON_FLAG = on != 0;
        if (!ok) {
            return 0;
        }
        return netOn0(on);
    }

    static native int netOn0(int on);

    static byte[] hex(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if ((c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F')) {
                sb.append(c);
            }
        }
        String h = sb.toString();
        if (h.length() % 2 != 0) {
            return null;
        }
        byte[] r = new byte[h.length() / 2];
        for (int i = 0; i < r.length; i++) {
            r[i] = (byte) Integer.parseInt(h.substring(i * 2, i * 2 + 2), 16);
        }
        return r;
    }

    public static native int restore();

    public static native int audit();

    public static native int prot(long addr);

    public static native int page();

    public static native int selftest();

    public static native int scanRange(long s, long e, int t, int mode, double a, double b, byte[] nd, long[] out);

    public static native int readMem(long addr, byte[] dst, int off, int len);

    public static native int scanPtr(long s, long e, long lo, long hi, int align, long[] out);

    public static native int readBig(long addr, byte[] dst, int off, int len);

    public static native int writeMem(long addr, byte[] src, int off, int len);

    public static native byte[] maps();

    public static native int pvm();

    public static native int scanXor(long s, long e, int t, byte[] nd, long[] out);

    public static native int writeXor(long addr, byte[] src, int len, int key);

    static int pvmCache = -1;

    public static int pvmFlags() {
        if (!ok) {
            return 0;
        }
        if (pvmCache >= 0) {
            return pvmCache;
        }
        int r = 0;
        try {
            r = pvm();
        } catch (Throwable t) {
            r = 0;
        }
        pvmCache = r;
        return r;
    }

    public static String pvmText() {
        int f = pvmFlags();
        if (f == 3) {
            return "原生读写都通（process_vm_readv / writev）";
        }
        if (f == 1) {
            return "原生能读，不能写";
        }
        if (f == 2) {
            return "原生能写，不能读";
        }
        return "原生通道不可用";
    }

    public static boolean writeMemAll(long addr, byte[] b) {
        if (!ok || b == null || b.length == 0) {
            return false;
        }
        int done = 0;
        while (done < b.length) {
            int want = Math.min(64, b.length - done);
            int n = writeMem(addr + done, b, done, want);
            if (n <= 0) {
                return false;
            }
            done += n;
        }
        return true;
    }

    public static native String selinux();

    public static String state() {
        if (!ok) {
            return "native：没加载（" + msg + "）";
        }
        String se;
        try {
            se = selinux();
        } catch (Throwable t) {
            se = "?";
        }
        return "native：" + msg + " · 页 " + pageText() + " · " + se
                + (lite ? " · 32 位精简库（只有内存读写，变速/抓包/钩子不可用）" : "");
    }

    static String pageText() {
        try {
            return page() + "B 页";
        } catch (Throwable t) {
            return "页大小未知";
        }
    }

    public static String test() {
        if (!ok) {
            return "native 没加载：" + msg;
        }
        try {
            int r = selftest();
            if (r == 0) {
                return "自检通过：能读 maps、能解析 libc 符号、能改机器码、能撤回";
            }
            String s = "自检有问题（" + r + "）：";
            if ((r & 1) != 0) {
                s += "读不到 maps；";
            }
            if ((r & 2) != 0) {
                s += "解析不到 libc 符号；";
            }
            if ((r & 4) != 0) {
                s += "mprotect/patch 失败；";
            }
            if ((r & 8) != 0) {
                s += "patch 之后没生效（可能被 SELinux 或 ROM 拦了）；";
            }
            if ((r & 16) != 0) {
                s += "撤回失败；";
            }
            if ((r & 32) != 0) {
                s += "撤回后原函数没恢复；";
            }
            return s;
        } catch (Throwable t) {
            return "自检异常：" + t;
        }
    }

    public static String wifi() {
        if (!ok) {
            return "";
        }
        long[] s = stats();
        return "原生收发 " + s[0] + " / " + s[1] + " · 丢 " + s[2];
    }
}
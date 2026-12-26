package com.tyxy.ga;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.RandomAccessFile;
import java.util.ArrayList;

public class Mem {

    public static final int BYTE = 1;
    public static final int SHORT = 2;
    public static final int INT = 4;
    public static final int LONG = 8;
    public static final int FLOAT = 16;
    public static final int DOUBLE = 32;

    public static final int IDLE = 0;
    public static final int RUN = 1;
    public static final int DONE = 2;
    public static final int FAIL = 3;
    public static final int STOP = 4;

    static final int MAX_HIT = 120000;
    public static volatile int hitCap = MAX_HIT;
    static int CHUNK = 1 << 20;

    public static final String[] LVN = new String[]{"省电", "标准", "性能"};
    static final int[] LV_CHUNK = new int[]{1 << 18, 1 << 20, 1 << 21};
    static final int[] LV_CAP = new int[]{40000, 120000, 240000};
    static int lv = 1;

    public static String levelName() {
        if (lv < 0 || lv >= LVN.length) {
            return LVN[1];
        }
        return LVN[lv];
    }

    public static int blockKb() {
        return CHUNK >> 10;
    }

    public static int resMax() {
        return LV_CAP[lv < 0 || lv >= LV_CAP.length ? 1 : lv];
    }

    public static void loadLevel() {
        try {
            lv = Cfg.getInt("memlv", 1);
        } catch (Throwable t) {
            lv = 1;
        }
        if (lv < 0 || lv >= LVN.length) {
            lv = 1;
        }
        CHUNK = LV_CHUNK[lv];
    }

    public static void setLevel(int i) {
        if (i < 0 || i >= LVN.length) {
            return;
        }
        lv = i;
        CHUNK = LV_CHUNK[lv];
        try {
            Cfg.put("memlv", String.valueOf(lv));
        } catch (Throwable t) {
        }
    }

    public static void nextLevel() {
        setLevel((lv + 1) % LVN.length);
    }

    public static volatile int state = IDLE;
    public static volatile int progress;
    public static volatile String note = "";
    public static volatile boolean cancel;
    public static volatile boolean strMode;
    public static volatile boolean strWide;

    public static int type = INT;
    public static final ArrayList<Long> addr = new ArrayList<Long>();
    public static final Doubles vals = new Doubles();
    public static final Ints typs = new Ints();
    public static final ArrayList<long[]> ptr = new ArrayList<long[]>();
    public static final ArrayList<Long> ptrOff = new ArrayList<Long>();

    static final ArrayList<long[]> regs = new ArrayList<long[]>();
    static final ArrayList<String> regName = new ArrayList<String>();
    static final ArrayList<long[]> regsAll = new ArrayList<long[]>();
    static final ArrayList<String> regNameAll = new ArrayList<String>();
    static RandomAccessFile mem;

    public static int size(int t) {
        if (t == BYTE) { return 1; }
        if (t == SHORT) { return 2; }
        if (t == LONG || t == DOUBLE) { return 8; }
        return 4;
    }

    public static String name(int t) {
        if (t == BYTE) { return "字节"; }
        if (t == SHORT) { return "短整"; }
        if (t == INT) { return "整型"; }
        if (t == LONG) { return "长整"; }
        if (t == FLOAT) { return "浮点"; }
        return "双精度";
    }

    public static volatile String chan = "";
    public static volatile String chanErr = "";
    public static volatile boolean ro;

    static long openFailAt;

    static void open() throws Exception {
        if (mem != null) {
            return;
        }
        if (System.currentTimeMillis() - openFailAt < 3000) {
            return;
        }
        String pid = String.valueOf(android.os.Process.myPid());
        String[] paths = {"/proc/self/mem", "/proc/" + pid + "/mem", "/proc/self/task/" + pid + "/mem"};
        StringBuilder err = new StringBuilder();
        for (int i = 0; i < paths.length; i++) {
            try {
                mem = new RandomAccessFile(paths[i], "rw");
                chan = paths[i] + " rw";
                ro = false;
                chanErr = "";
                return;
            } catch (Throwable t) {
                err.append(paths[i]).append(": ").append(t.getMessage()).append("; ");
            }
            try {
                mem = new RandomAccessFile(paths[i], "r");
                chan = paths[i] + " 只读";
                ro = true;
                chanErr = err.toString();
                return;
            } catch (Throwable t2) {
                err.append(paths[i]).append("(r): ").append(t2.getMessage()).append("; ");
            }
        }
        chan = "原生 process_vm_readv" + (Native.pvmFlags() == 3 ? " / writev" : "");
        chanErr = err.toString();
        mem = null;
        ro = false;
        openFailAt = System.currentTimeMillis();
    }

    static void close() {
        try {
            if (mem != null) { mem.close(); }
        } catch (Throwable t) {
        }
        mem = null;
    }

    static final Object IOL = new Object();
    static java.util.HashMap<Long, Integer> IDX;

    static void dropIdx() {
        IDX = null;
    }

    static int indexOf(long p) {
        synchronized (Mem.class) {
            if (IDX == null) {
                java.util.HashMap<Long, Integer> m = new java.util.HashMap<Long, Integer>(Math.max(16, addr.size() * 2));
                for (int i = 0; i < addr.size(); i++) {
                    m.put(addr.get(i), Integer.valueOf(i));
                }
                IDX = m;
            }
            Integer v = IDX.get(Long.valueOf(p));
            if (v != null) {
                int i = v.intValue();
                if (i < addr.size() && addr.get(i).longValue() == p) {
                    return i;
                }
                IDX = null;
            }
            return -1;
        }
    }

    static int readAt(long p, byte[] buf, int off, int len) {
        synchronized (IOL) {
            try {
                open();
                mem.seek(p);
                return mem.read(buf, off, len);
            } catch (Throwable t) {
                return -1;
            }
        }
    }

    static long loadAt;

    public static String mapsVia = "";

    static String mapsText() {
        StringBuilder sb = new StringBuilder(65536);
        boolean any = false;
        try {
            BufferedReader br = new BufferedReader(new FileReader("/proc/self/maps"));
            char[] cb = new char[8192];
            int r;
            while ((r = br.read(cb)) > 0) {
                sb.append(cb, 0, r);
                any = true;
            }
            br.close();
        } catch (Throwable t) {
            any = sb.length() > 0;
        }
        if (sb.length() > 0) {
            mapsVia = "java";
            return sb.toString();
        }
        if (Native.ok) {
            try {
                byte[] mb = Native.maps();
                if (mb != null && mb.length > 0) {
                    mapsVia = "native";
                    return new String(mb, "UTF-8");
                }
            } catch (Throwable t2) {
            }
        }
        mapsVia = "";
        return "";
    }

    public static volatile int scopeMode = 0;

    static final String[] SCOPE_TXT = {"全部可写段", "只堆", "只匿名段", "只模块"};

    public static String scopeName() {
        int m = scopeMode;
        if (m < 0 || m >= SCOPE_TXT.length) {
            return SCOPE_TXT[0];
        }
        return SCOPE_TXT[m];
    }

    public static void cycleScope() {
        scopeMode = (scopeMode + 1) % SCOPE_TXT.length;
        try {
            Cfg.put("scope", String.valueOf(scopeMode));
        } catch (Throwable t) {
        }
        resetScope();
    }

    public static void resetScope() {
        synchronized (Mem.class) {
            regs.clear();
            regName.clear();
        }
        loadAt = 0;
        load();
    }

    static boolean isHeapName(String s) {
        String l = s.toLowerCase(java.util.Locale.US);
        return l.indexOf("heap") >= 0 || l.indexOf("malloc") >= 0
                || l.indexOf("jemalloc") >= 0 || l.indexOf("scudo") >= 0;
    }

    static boolean scopeRestored;

    public static void restoreScope() {
        if (scopeRestored) {
            return;
        }
        try {
            if (Cfg.isEmpty()) {
                return;
            }
            scopeRestored = true;
            int v = Cfg.getInt("scope", 0);
            if (v >= 0 && v < SCOPE_TXT.length) {
                scopeMode = v;
            }
        } catch (Throwable t) {
        }
    }

    static void load() {
        restoreScope();
        if (!regsAll.isEmpty() && System.currentTimeMillis() - loadAt < 1500) {
            return;
        }
        loadAt = System.currentTimeMillis();
        ArrayList<long[]> nr = new ArrayList<long[]>();
        ArrayList<String> nn = new ArrayList<String>();
        String text = mapsText();
        if (text.length() == 0) {
            note = "读 maps 失败（Java 与原生两条路都被拒）";
            synchronized (Mem.class) {
                regs.clear();
                regName.clear();
                regsAll.clear();
                regNameAll.clear();
            }
            return;
        }
        long total = 0;
        String[] ls = text.split("\n");
        for (int li = 0; li < ls.length; li++) {
            String line = ls[li];
            if (line == null || line.length() == 0) { continue; }
            String[] p = line.split("\\s+");
            if (p.length < 2 || p[1].length() < 4) { continue; }
            if (p[1].charAt(0) != 'r' || p[1].charAt(1) != 'w') { continue; }
            int dash = p[0].indexOf('-');
            if (dash <= 0) { continue; }
            long st;
            long en;
            try {
                st = Long.parseLong(p[0].substring(0, dash), 16);
                en = Long.parseLong(p[0].substring(dash + 1), 16);
            } catch (Throwable t) {
                continue;
            }
            long len = en - st;
            if (len < 4096 || len > 268435456L) { continue; }
            String nm = p.length > 5 ? p[5] : "";
            if (nm.indexOf("vvar") >= 0 || nm.indexOf("vsyscall") >= 0 || nm.indexOf("vectors") >= 0) {
                continue;
            }
            if (total > 1610612736L) { break; }
            total += len;
            nr.add(new long[]{st, en});
            nn.add(nm.length() == 0 ? "[anon]" : nm);
        }
        synchronized (Mem.class) {
            regsAll.clear();
            regsAll.addAll(nr);
            regNameAll.clear();
            regNameAll.addAll(nn);
            regs.clear();
            regName.clear();
            for (int i = 0; i < nr.size(); i++) {
                if (scopeKeep(nn.get(i))) {
                    regs.add(nr.get(i));
                    regName.add(nn.get(i));
                }
            }
        }
    }

    static boolean scopeKeep(String sn) {
        int m = scopeMode;
        if (m == 1) {
            return isHeapName(sn);
        }
        if (m == 2) {
            return sn.indexOf("[anon") == 0;
        }
        if (m == 3) {
            return sn.indexOf(".so") >= 0;
        }
        return true;
    }

    public static long regionBytes() {
        long t = 0;
        for (int i = 0; i < regs.size(); i++) { t += regs.get(i)[1] - regs.get(i)[0]; }
        return t;
    }

    static byte[] needle(int t, double v) {
        byte[] b = new byte[size(t)];
        if (t == BYTE) {
            b[0] = (byte) ((long) v);
        } else if (t == SHORT) {
            short s = (short) ((long) v);
            b[0] = (byte) s;
            b[1] = (byte) (s >> 8);
        } else if (t == INT) {
            int s = (int) ((long) v);
            b[0] = (byte) s;
            b[1] = (byte) (s >> 8);
            b[2] = (byte) (s >> 16);
            b[3] = (byte) (s >> 24);
        } else if (t == LONG) {
            long s = (long) v;
            for (int i = 0; i < 8; i++) { b[i] = (byte) (s >> (8 * i)); }
        } else if (t == FLOAT) {
            int s = Float.floatToIntBits((float) v);
            b[0] = (byte) s;
            b[1] = (byte) (s >> 8);
            b[2] = (byte) (s >> 16);
            b[3] = (byte) (s >> 24);
        } else {
            long s = Double.doubleToLongBits(v);
            for (int i = 0; i < 8; i++) { b[i] = (byte) (s >> (8 * i)); }
        }
        return b;
    }

    static double read(byte[] buf, int off, int t) {
        if (t == BYTE) { return buf[off]; }
        if (t == SHORT) { return (short) ((buf[off] & 0xFF) | ((buf[off + 1] & 0xFF) << 8)); }
        if (t == INT) {
            return (buf[off] & 0xFF) | ((buf[off + 1] & 0xFF) << 8) | ((buf[off + 2] & 0xFF) << 16) | ((buf[off + 3] & 0xFF) << 24);
        }
        if (t == FLOAT) {
            int i = (buf[off] & 0xFF) | ((buf[off + 1] & 0xFF) << 8) | ((buf[off + 2] & 0xFF) << 16) | ((buf[off + 3] & 0xFF) << 24);
            return Float.intBitsToFloat(i);
        }
        long l = 0;
        for (int i = 7; i >= 0; i--) { l = (l << 8) | (buf[off + i] & 0xFF); }
        if (t == LONG) { return l; }
        return Double.longBitsToDouble(l);
    }

    public static final java.util.ArrayList<String> HIST = new java.util.ArrayList<String>();
    public static volatile int lastT = INT;
    public static volatile double lastA;
    public static volatile double lastB;
    public static volatile int lastMode;
    public static volatile boolean hasLast;

    static void pushHist(int t, double v) {
        try {
            String e = t + ":" + fmt(v, t);
            synchronized (HIST) {
                HIST.remove(e);
                HIST.add(0, e);
                while (HIST.size() > 10) {
                    HIST.remove(HIST.size() - 1);
                }
            }
        } catch (Throwable t1) {
        }
    }

    public static synchronized void start(final int t0, final double a0, final double b0, final int mode, final boolean useOld) {
        double la = a0;
        double lb = b0;
        if (Smi.on && mode == 0) {
            la = Smi.enc(la);
            lb = Smi.enc(lb);
        }
        if (mode == 0 && la == lb && !useOld && !typeAll && (t0 == FLOAT || t0 == DOUBLE)) {
            double e;
            if (t0 == FLOAT) {
                e = Math.abs(la) * 1e-4;
                if (e < 1e-4) {
                    e = 1e-4;
                }
            } else {
                e = Math.abs(la) * 1e-12;
                if (e < 1e-9) {
                    e = 1e-9;
                }
            }
            la = la - e;
            lb = lb + e;
        }
        final int t = t0;
        final double a = la;
        final double b = lb;
        if (state == RUN) {
            note = "上一次扫描还在跑（" + progress + "%），先按停止再点";
            return;
        }
        if (!useOld && mode == 0) {
            pushHist(t0, a0);
            lastT = t0;
            lastA = a0;
            lastB = b0;
            lastMode = mode;
            hasLast = true;
        }
        cancel = false;
        userStop = false;
        hitCap = resMax();
        strMode = false;
        state = RUN;
        progress = 0;
        type = t;
        Thread th = new Thread(new Runnable() {
            public void run() {
                try {
                    if (useOld) {
                        refine(t, a, b, mode);
                    } else if (typeAll) {
                        freshAll(a, b, mode);
                    } else {
                        fresh(t, a, b, mode);
                    }
                    if (state == RUN) { state = DONE; }
                } catch (Throwable e) {
                    note = "扫描异常 " + e;
                    state = FAIL;
                } finally {
                    if (frozenCount() == 0) {
                        close();
                    }
                }
            }
        }, "tyxy-mem");
        try {
            th.setDaemon(true);
            th.setPriority(Thread.NORM_PRIORITY - 1);
        } catch (Throwable e2) {
        }
        th.start();
    }

    public static void stop() {
        userStop = true;
        cancel = true;
        try {
            elogFlush();
        } catch (Throwable t) {
        }
    }

    public static ArrayList<long[]> xorScan(int t, double v, int max) throws Exception {
        load();
        if (regs.isEmpty()) {
            needSegs();
        }
        if (!Native.ok) {
            throw new Exception("没有原生库，异或搜索只能走原生通道");
        }
        if (Native.pvmFlags() < 1) {
            throw new Exception("原生读不可用，先去工具页看「原生通道」那一行");
        }
        int sz = size(t);
        if (sz < 2) {
            throw new Exception("字节类型做不了异或搜索，至少用短整");
        }
        byte[] nd = needle(t, v);
        ArrayList<long[]> res = new ArrayList<long[]>();
        long[] out = new long[2048];
        ArrayList<long[]> snap = new ArrayList<long[]>();
        synchronized (Mem.class) {
            for (int i = 0; i < regs.size(); i++) {
                long[] r = regs.get(i);
                if (r != null && r.length >= 2) {
                    snap.add(r);
                }
            }
        }
        for (int r = 0; r < snap.size(); r++) {
            long s0 = snap.get(r)[0];
            long e0 = snap.get(r)[1];
            for (long off = s0; off < e0; off += 1048576L) {
                long end = Math.min(off + 1048576L, e0);
                int n = Native.scanXor(off, end, t, nd, out);
                if (n > 0) {
                    for (int j = 0; j < n; j++) {
                        long code = out[j];
                        long a = code & 0xFFFFFFFFFFFFL;
                        int key = (int) ((code >>> 48) & 0xFF);
                        res.add(new long[]{a, key});
                        if (res.size() >= max) {
                            return res;
                        }
                    }
                }
            }
        }
        return res;
    }

    public static boolean writeXorVal(long p, int t, double v, int key) {
        if (!Native.ok) {
            return false;
        }
        byte[] b = needle(t, v);
        try {
            Native.protect(p & ~4095L, 4096);
        } catch (Throwable tp) {
        }
        try {
            return Native.writeXor(p, b, b.length, key) == b.length;
        } catch (Throwable t2) {
            return false;
        }
    }

    public static int regsCount() {
        synchronized (Mem.class) {
            return regs.size();
        }
    }

    public static String[] regNames() {
        synchronized (Mem.class) {
            String[] r = new String[regNameAll.size()];
            for (int i = 0; i < r.length; i++) {
                r[i] = regNameAll.get(i);
            }
            return r;
        }
    }

    public static long[][] regRange() {
        synchronized (Mem.class) {
            long[][] r = new long[regsAll.size()][];
            for (int i = 0; i < r.length; i++) {
                r[i] = regsAll.get(i);
            }
            return r;
        }
    }

    public static void dumpAll() {
        java.io.File f = new java.io.File(Cfg.DIR, "segs.txt");
        try {
            StringBuilder b = new StringBuilder();
            synchronized (Mem.class) {
                for (int i = 0; i < regsAll.size(); i++) {
                    long[] g = regsAll.get(i);
                    b.append("0x").append(Long.toHexString(g[0])).append("-0x").append(Long.toHexString(g[1]))
                            .append("  ").append((g[1] - g[0]) / 1024).append("K  ").append(regNameAll.get(i))
                            .append(scopeKeep(regNameAll.get(i)) ? "  [在范围]" : "").append("\n");
                }
            }
            java.io.FileOutputStream o = new java.io.FileOutputStream(f);
            o.write(b.toString().getBytes("UTF-8"));
            o.close();
        } catch (Throwable t) {
        }
    }

    public static java.util.ArrayList<double[]> valueDup(int n) {
        java.util.ArrayList<double[]> out = new java.util.ArrayList<double[]>();
        int sz;
        synchronized (Mem.class) {
            sz = addr.size();
        }
        if (sz == 0 || n <= 0) {
            return out;
        }
        int lim = Math.min(sz, 30000);
        java.util.HashMap<Double, Integer> m = new java.util.HashMap<Double, Integer>();
        for (int i = 0; i < lim; i++) {
            Double k = Double.valueOf(vals.get(i));
            Integer c = m.get(k);
            m.put(k, Integer.valueOf(c == null ? 1 : c.intValue() + 1));
        }
        java.util.ArrayList<Double> ks = new java.util.ArrayList<Double>(m.keySet());
        for (int k = 0; k < n && ks.size() > 0; k++) {
            Double best = null;
            int bc = -1;
            for (int i = 0; i < ks.size(); i++) {
                Double key = ks.get(i);
                int c = m.get(key).intValue();
                if (c > bc) {
                    bc = c;
                    best = key;
                }
            }
            if (best == null) {
                break;
            }
            out.add(new double[]{best.doubleValue(), (double) bc});
            ks.remove(best);
        }
        return out;
    }

    public static String valueTop(int n) {
        int sz;
        synchronized (Mem.class) {
            sz = addr.size();
        }
        if (sz == 0 || n <= 0) {
            return "";
        }
        int lim = Math.min(sz, 30000);
        java.util.HashMap<String, Integer> m = new java.util.HashMap<String, Integer>();
        for (int i = 0; i < lim; i++) {
            int t = i < typs.size() ? typs.get(i) : INT;
            String k = fmt(vals.get(i), t);
            Integer c = m.get(k);
            m.put(k, Integer.valueOf(c == null ? 1 : c.intValue() + 1));
        }
        java.util.ArrayList<String> ks = new java.util.ArrayList<String>(m.keySet());
        StringBuilder b = new StringBuilder();
        for (int k = 0; k < n && ks.size() > 0; k++) {
            String best = null;
            int bc = -1;
            for (int i = 0; i < ks.size(); i++) {
                String key = ks.get(i);
                int c = m.get(key).intValue();
                if (c > bc) {
                    bc = c;
                    best = key;
                }
            }
            if (best == null) {
                break;
            }
            if (b.length() > 0) {
                b.append(" · ");
            }
            b.append(best).append("×").append(bc);
            ks.remove(best);
        }
        return b.toString();
    }

    public static String regionStats(int max) {
        load();
        int n = addr.size();
        if (n == 0) {
            return "";
        }
        java.util.HashMap<String, Integer> m = new java.util.HashMap<String, Integer>();
        int step = n > 3000 ? (n / 3000) : 1;
        int sampled = 0;
        for (int i = 0; i < n; i += step) {
            long p = addrAt(i);
            if (p == 0L) {
                continue;
            }
            String nm = regionOf(p);
            String k = nm;
            if (k.length() == 0) {
                k = "?";
            }
            if (k.length() > 24) {
                k = k.substring(k.length() - 24);
            }
            Integer c = m.get(k);
            m.put(k, Integer.valueOf(c == null ? 1 : c.intValue() + 1));
            sampled++;
        }
        java.util.ArrayList<String> ks = new java.util.ArrayList<String>(m.keySet());
        java.util.Collections.sort(ks, new java.util.Comparator<String>() {
            public int compare(String a, String b) {
                int ca = 0;
                int cb = 0;
                Integer x = m.get(a);
                Integer y = m.get(b);
                if (x != null) {
                    ca = x.intValue();
                }
                if (y != null) {
                    cb = y.intValue();
                }
                return ca == cb ? a.compareTo(b) : (ca > cb ? -1 : 1);
            }
        });
        StringBuilder b = new StringBuilder();
        int lim = Math.min(max, ks.size());
        for (int i = 0; i < lim; i++) {
            String k = ks.get(i);
            Integer c = m.get(k);
            if (b.length() > 0) {
                b.append(" · ");
            }
            b.append(k).append(' ').append(c == null ? 0 : c.intValue());
        }
        if (ks.size() > lim) {
            b.append(" · 还有 ").append(ks.size() - lim).append(" 段");
        }
        if (step > 1) {
            b.append("（抽样 ").append(sampled).append(" 条）");
        }
        return b.toString();
    }

    public static String engineSegs() {
        load();
        StringBuilder b = new StringBuilder();
        synchronized (Mem.class) {
            for (int i = 0; i < regsAll.size(); i++) {
                String nm = regNameAllAt(i);
                if (nm.length() == 0) {
                    continue;
                }
                String l = nm.toLowerCase(java.util.Locale.US);
                if (!isEngineName(l)) {
                    continue;
                }
                if (b.length() > 0) {
                    b.append(",");
                }
                b.append(nm);
                if (b.length() > 400) {
                    break;
                }
            }
        }
        return b.toString();
    }

    static boolean isEngineName(String l) {
        return l.indexOf("libil2cpp") >= 0 || l.indexOf("libunity") >= 0 || l.indexOf("libmono") >= 0
                || l.indexOf("libue4") >= 0 || l.indexOf("libcocos") >= 0 || l.indexOf("libflutter") >= 0
                || l.indexOf("libapp.so") >= 0 || l.indexOf("libhermes") >= 0 || l.indexOf("libegret") >= 0
                || l.indexOf("liblayaair") >= 0;
    }

    static String regNameAllAt(int i) {
        try {
            synchronized (Mem.class) {
                return i >= 0 && i < regNameAll.size() && regNameAll.get(i) != null ? regNameAll.get(i) : "";
            }
        } catch (Throwable t) {
            return "";
        }
    }

    static String regNameAt(int i) {
        try {
            synchronized (Mem.class) {
                return i >= 0 && i < regName.size() && regName.get(i) != null ? regName.get(i) : "";
            }
        } catch (Throwable t) {
            return "";
        }
    }

    public static int filterEngine(boolean keep) {
        load();
        synchronized (Mem.class) {
            int n = addr.size();
            if (n == 0) {
                return 0;
            }
            java.util.ArrayList<Long> na = new java.util.ArrayList<Long>();
            java.util.ArrayList<Double> nv = new java.util.ArrayList<Double>();
            java.util.ArrayList<Integer> nt = new java.util.ArrayList<Integer>();
            int cut = 0;
            for (int i = 0; i < n; i++) {
                long p = addrAt(i);
                if (p == 0L) {
                    cut++;
                    continue;
                }
                String nm = regionOf(p).toLowerCase(java.util.Locale.US);
                boolean in = isEngineName(nm);
                if (in != keep) {
                    cut++;
                    continue;
                }
                na.add(Long.valueOf(p));
                nv.add(Double.valueOf(i < vals.size() ? vals.get(i) : 0));
                nt.add(Integer.valueOf(typeAt(i)));
            }
            addr.clear();
            addr.addAll(na);
            vals.clear();
            for (int i = 0; i < nv.size(); i++) {
                vals.add(nv.get(i).doubleValue());
            }
            typs.clear();
            for (int i = 0; i < nt.size(); i++) {
                typs.add(nt.get(i).intValue());
            }
            return cut;
        }
    }

    public static String regionOf(long a) {
        try {
            load();
            synchronized (Mem.class) {
                int lo = 0;
                int hi = regsAll.size() - 1;
                while (lo <= hi) {
                    int mid = (lo + hi) >>> 1;
                    long[] r = regsAll.get(mid);
                    if (r == null || r.length < 2) {
                        lo = mid + 1;
                        continue;
                    }
                    if (a < r[0]) {
                        hi = mid - 1;
                    } else if (a >= r[1]) {
                        lo = mid + 1;
                    } else {
                        return mid < regNameAll.size() ? regNameAll.get(mid) : "?";
                    }
                }
            }
        } catch (Throwable t) {
        }
        return "?";
    }

    public static String near(long a, int n) {
        StringBuilder b = new StringBuilder();
        long base = a - (a % 4);
        for (int i = -n; i <= n; i++) {
            long p = base + i * 4L;
            double iv = peek(p, INT);
            double fv = peek(p, FLOAT);
            b.append(i == 0 ? ">" : " ").append(" ").append(fmtAddr(p))
                    .append("  整 ").append((long) iv)
                    .append("   浮 ").append(fmt(fv, FLOAT)).append('\n');
        }
        return b.toString();
    }

    public static String fmt(double v, int t) {
        if (t == FLOAT) {
            return String.valueOf((float) v);
        }
        if (t == DOUBLE) {
            return String.valueOf(v);
        }
        return String.valueOf((long) v);
    }

    static String fmtAddr(long p) {
        String h = Long.toHexString(p);
        while (h.length() < 10) {
            h = "0" + h;
        }
        return "0x" + h;
    }

    static final int SNAP_MAX = 600000;
    static long[] snapA = new long[1024];
    static int[] snapV = new int[1024];
    static int snapN;
    static long snapAt;

    public static int snapCount() {
        return snapN;
    }

    public static int snap() {
        load();
        snapN = 0;
        int perRegion = 300000;
        try {
            open();
        } catch (Throwable t) {
            note = "打不开 mem";
            return 0;
        }
        byte[] buf = new byte[262144];
        for (int r = 0; r < regs.size() && !cancel && snapN < SNAP_MAX; r++) {
            long s0 = regs.get(r)[0];
            long e0 = regs.get(r)[1];
            long ints = (e0 - s0) / 4;
            int step = ints > perRegion ? (int) Math.ceil(ints / (double) perRegion) : 1;
            long p = s0;
            int taken = 0;
            while (p + 4 <= e0 && taken < perRegion && snapN < SNAP_MAX) {
                int want = (int) Math.min(buf.length, e0 - p);
                want = want - (want % 4);
                if (want <= 0) {
                    break;
                }
                try {
                    mem.seek(p);
                    mem.readFully(buf, 0, want);
                } catch (Throwable t) {
                    break;
                }
                for (int o = 0; o + 4 <= want && taken < perRegion && snapN < SNAP_MAX; o += 4 * step) {
                    int v = (buf[o] & 0xFF) | ((buf[o + 1] & 0xFF) << 8) | ((buf[o + 2] & 0xFF) << 16) | ((buf[o + 3] & 0xFF) << 24);
                    if (v == 0) {
                        continue;
                    }
                    if (snapN >= snapA.length) {
                        int nl = snapA.length + (snapA.length >> 1);
                        long[] na = new long[nl];
                        int[] nv = new int[nl];
                        System.arraycopy(snapA, 0, na, 0, snapN);
                        System.arraycopy(snapV, 0, nv, 0, snapN);
                        snapA = na;
                        snapV = nv;
                    }
                    snapA[snapN] = p + o;
                    snapV[snapN] = v;
                    snapN++;
                    taken++;
                }
                p += want;
            }
        }
        snapAt = System.currentTimeMillis();
        note = snapN >= SNAP_MAX ? ("快照拍满 " + SNAP_MAX + " 条就停了（再拍会吃太多内存），建议先按范围或引擎段缩小") : ("快照 " + snapN);
        return snapN;
    }

    public static int snapFilter(int mode) {
        addr.clear();
        vals.clear();
        typs.clear();
        type = INT;
        int w = 0;
        for (int i = 0; i < snapN; i++) {
            long p = snapA[i];
            int old = snapV[i];
            int now = (int) peek(p, INT);
            boolean keep;
            if (mode == 0) {
                keep = now != old;
            } else if (mode == 1) {
                keep = now == old;
            } else if (mode == 2) {
                keep = now > old;
            } else {
                keep = now < old;
            }
            if (keep) {
                snapA[w] = p;
                snapV[w] = now;
                w++;
                if (addr.size() < 120000) {
                    addr.add(Long.valueOf(p));
                    vals.add(Double.valueOf(now));
                    typs.add(Integer.valueOf(INT));
                }
            }
        }
        snapN = w;
        state = DONE;
        note = "未知值筛选 " + w + (w > addr.size() ? ("（界面只列前 " + addr.size() + " 条，接着筛还是按全部 " + w + " 条算）") : "");
        return snapN;
    }

    public static int snapFilterT(int mode, int t) {
        addr.clear();
        vals.clear();
        typs.clear();
        type = t;
        int w = 0;
        for (int i = 0; i < snapN; i++) {
            long p = snapA[i];
            int bits = snapV[i];
            double old = t == FLOAT ? Float.intBitsToFloat(bits) : (double) bits;
            double now = peek(p, t);
            boolean keep;
            if (t == FLOAT) {
                if (Float.isNaN((float) now) || Float.isInfinite((float) now)) {
                    continue;
                }
                keep = mode == 0 ? now != old : mode == 1 ? now == old : mode == 2 ? now > old : now < old;
            } else {
                keep = mode == 0 ? (long) now != (long) old : mode == 1 ? (long) now == (long) old : mode == 2 ? now > old : now < old;
            }
            if (keep) {
                snapA[w] = p;
                if (t == FLOAT) {
                    snapV[w] = Float.floatToIntBits((float) now);
                } else {
                    snapV[w] = (int) now;
                }
                w++;
                if (addr.size() < 120000) {
                    addr.add(Long.valueOf(p));
                    vals.add(Double.valueOf(now));
                    typs.add(Integer.valueOf(t));
                }
            }
        }
        snapN = w;
        state = DONE;
        note = "未知值筛选 " + w + " · " + name(t) + (w > addr.size() ? ("（界面只列前 " + addr.size() + " 条，接着筛按全部 " + w + " 条算）") : "");
        return snapN;
    }

    public static void snapClear() {
        snapN = 0;
    }

    static void needSegs() throws Exception {
        load();
        if (!regs.isEmpty()) {
            return;
        }
        if (!regsAll.isEmpty()) {
            throw new Exception("当前范围「" + scopeName() + "」下没有可搜的段（总共读到 " + regsAll.size()
                    + " 个可写段）。点内存页「范围」换回「全部可写段」再搜。");
        }
        throw new Exception("读不到内存映射（Java 与原生两条路都没读到 /proc/self/maps），换一个容器或降级环境再试");
    }

    public static void reset() {
        dropIdx();
        addr.clear();
        vals.clear();
        typs.clear();
        ptr.clear();
        ptrOff.clear();
        progress = 0;
        if (state != RUN) { state = IDLE; }
    }

    static String[] ENGC;

    public static String[] engine() {
        if (ENGC != null) {
            return ENGC;
        }
        StringBuilder b = new StringBuilder();
        load();
        for (int i = 0; i < regs.size(); i++) {
            String nm = regNameAt(i);
            if (nm != null) {
                b.append(nm).append('\n');
            }
            if (b.length() > 400000) {
                break;
            }
        }
        String m = b.toString();
        if (regs.isEmpty()) {
            ENGC = new String[]{"未知（读不到内存映射）", "先去「总览」看自检；映射都读不到的话，搜索本身也跑不起来"};
            return ENGC;
        }
        if (m.indexOf("libil2cpp.so") >= 0) {
            ENGC = new String[]{"Unity (IL2CPP)", "整数/浮点都可能；数值常被加密，试不出就拍快照用「变了/没变」"};
        } else if (m.indexOf("libunity.so") >= 0) {
            ENGC = new String[]{"Unity (Mono)", "整数/浮点都常见；对象会被 GC 搬走，改完就锁"};
        } else if (m.indexOf("libUE4.so") >= 0 || m.indexOf("libUnreal.so") >= 0) {
            ENGC = new String[]{"Unreal", "数值多是 4 字节浮点，先试浮点再试整数"};
        } else if (m.indexOf("libflutter.so") >= 0) {
            ENGC = new String[]{"Flutter (Dart)", "整数是 8 字节、小数双精度；搜不到换长整"};
        } else if (m.indexOf("libhermes.so") >= 0 || m.indexOf("libjsc.so") >= 0 || m.indexOf("libv8.so") >= 0 || m.indexOf("libquickjs") >= 0) {
            ENGC = new String[]{"JS 引擎 (V8/Hermes/JSC)", "小整数常按 值×2+1 存，搜原值搜不到正常；小数是双精度"};
        } else if (m.indexOf("libgodot") >= 0) {
            ENGC = new String[]{"Godot", "整数多是 8 字节，浮点 4 或 8 字节；先长整再双精度"};
        } else if (m.indexOf("libcocos") >= 0) {
            ENGC = new String[]{"Cocos2d-x", "脚本层双精度、引擎层浮点，两种都试"};
        } else if (m.indexOf("libmonochrome.so") >= 0 || m.indexOf("libwebviewchromium") >= 0) {
            ENGC = new String[]{"WebView（网页应用）", "数值在 JS 堆里，改了容易被回收冲掉；网页优先用「浏览」页数据台"};
        } else if (m.indexOf("liblua") >= 0) {
            ENGC = new String[]{"Lua", "5.3 起整数 8 字节，浮点双精度；LuaJIT 一律双精度"};
        } else if (m.indexOf("libmonosgen") >= 0 || m.indexOf("libmono.so") >= 0) {
            ENGC = new String[]{"Xamarin / .NET", "整数 4 字节、小数双精度；对象会被回收搬走，改完就锁"};
        } else if (m.indexOf("libpython") >= 0) {
            ENGC = new String[]{"Python", "数值是堆对象，先试双精度"};
        } else {
            ENGC = new String[]{"原生 Android (Java/Kotlin)", "整数 4 字节最常见；布尔是 1 字节 0/1"};
        }
        return ENGC;
    }

    public static void engineReset() {
        ENGC = null;
    }

    public static volatile boolean typeAll = false;
    public static volatile boolean userStop = false;
    public static volatile boolean appendMode = false;

    static double expLo(int t, double a) {
        if (t == FLOAT) {
            double e = Math.abs(a) * 1e-4;
            if (e < 1e-4) {
                e = 1e-4;
            }
            return a - e;
        }
        if (t == DOUBLE) {
            double e = Math.abs(a) * 1e-12;
            if (e < 1e-9) {
                e = 1e-9;
            }
            return a - e;
        }
        return a;
    }

    static double expHi(int t, double a) {
        if (t == FLOAT) {
            double e = Math.abs(a) * 1e-4;
            if (e < 1e-4) {
                e = 1e-4;
            }
            return a + e;
        }
        if (t == DOUBLE) {
            double e = Math.abs(a) * 1e-12;
            if (e < 1e-9) {
                e = 1e-9;
            }
            return a + e;
        }
        return a;
    }

    static void freshAll(final double a, final double b, final int mode) throws Exception {
        load();
        pushResults();
        if (regs.isEmpty()) {
            needSegs();
        }
        addr.clear();
        vals.clear();
        typs.clear();
        int[] tl = {INT, FLOAT, DOUBLE};
        try {
            for (int i = 0; i < tl.length; i++) {
                if (userStop) {
                    break;
                }
                cancel = false;
                hitCap = addr.size() + 40000;
                appendMode = i > 0;
                double la = a;
                double lb = b;
                if (mode == 0 && a == b) {
                    la = expLo(tl[i], a);
                    lb = expHi(tl[i], a);
                }
                int pf = Native.ok ? Native.pvmFlags() : 0;
                if (pf >= 1) {
                    freshNative(tl[i], la, lb, mode);
                } else {
                    synchronized (IOL) {
                        open();
                    }
                    if (mem == null) {
                        throw new Exception("两条读内存的路都不通：原生 process_vm_readv 被拒，/proc/self/mem 也打不开。改值请走「净化」页");
                    }
                    freshJava(tl[i], la, lb, mode);
                }
            }
        } finally {
            appendMode = false;
            hitCap = MAX_HIT;
        }
        progress = 100;
        note = "全类型扫完（整/浮/双，每种最多 4 万条），共 " + addr.size() + " 条；后面「再次 =」「变大/变小」按各条自己的类型比";
    }

    static void fresh(final int t, final double a, final double b, final int mode) throws Exception {
        load();
        pushResults();
        if (regs.isEmpty()) {
            needSegs();
        }
        int pf = Native.ok ? Native.pvmFlags() : 0;
        if (pf >= 1) {
            freshNative(t, a, b, mode);
            return;
        }
        boolean procOk = false;
        try {
            synchronized (IOL) {
                open();
                procOk = mem != null;
            }
        } catch (Throwable t0) {
            procOk = false;
        }
        if (procOk) {
            freshJava(t, a, b, mode);
            return;
        }
        throw new Exception("两条读内存的路都不通：原生 process_vm_readv 被拒，/proc/self/mem 也打不开。改值请走「净化」页的数据库/配置/网络三条，或用「编辑」页改界面");
    }

    static void freshNative(final int t, final double a, final double b, final int mode) throws Exception {
        if (!appendMode) {
            addr.clear();
            vals.clear();
            typs.clear();
        }
        load();
        if (regs.isEmpty()) {
            note = "没有可写内存区";
            state = FAIL;
            return;
        }
        final int sz = size(t);
        final byte[] nd = needle(t, a);
        final int m = mode;
        final long total = regionBytes();
        final java.util.ArrayList<long[]> ch = new java.util.ArrayList<long[]>();
        for (int r = 0; r < regs.size(); r++) {
            long st = regs.get(r)[0];
            long en = regs.get(r)[1];
            for (long off = st; off < en; off += CHUNK) {
                long len = Math.min((long) CHUNK + 16, en - off);
                if (len >= sz) {
                    ch.add(new long[]{off, off + len});
                }
            }
        }
        int coreN = Math.min(8, Runtime.getRuntime().availableProcessors());
        if (Cfg.low) {
            coreN = Math.min(2, coreN);
        }
        final int nt = Math.max(1, coreN);
        final java.util.concurrent.atomic.AtomicInteger cur = new java.util.concurrent.atomic.AtomicInteger(0);
        final java.util.concurrent.atomic.AtomicLong done = new java.util.concurrent.atomic.AtomicLong(0);
        final byte[] rb = new byte[8];
        Thread[] th = new Thread[nt];
        for (int k = 0; k < nt; k++) {
            th[k] = new Thread(new Runnable() {
                public void run() {
                    try {
                    long[] hit = new long[4096];
                    while (!cancel) {
                        int i = cur.getAndIncrement();
                        if (i >= ch.size()) {
                            break;
                        }
                        long pos = ch.get(i)[0];
                        long end = ch.get(i)[1];
                        while (pos < end && !cancel) {
                            int n = Native.scanRange(pos, end, t, m, a, b, nd, hit);
                            if (n < 0) {
                                cancel = true;
                                break;
                            }
                            for (int j = 0; j < n; j++) {
                                long ad = hit[j];
                                synchronized (Mem.class) {
                                    if (addr.size() >= hitCap) {
                                        cancel = true;
                                        break;
                                    }
                                    addr.add(ad);
                                    typs.add(t);
                                    vals.add(0.0);
                                }
                            }
                            if (n < hit.length) {
                                break;
                            }
                            pos = hit[n - 1] + sz;
                        }
                        done.addAndGet(end - ch.get(i)[0]);
                        progress = (int) (done.get() * 100 / Math.max(1, total));
                    }
                    } catch (Throwable t) {
                        cancel = true;
                        Crash.log("nscan", t);
                    }
                }
            }, "tyxy-nscan-" + k);
            try {
                th[k].setDaemon(true);
                th[k].setName("tyxy-scan-" + k);
                th[k].setPriority(Thread.NORM_PRIORITY - 1);
            } catch (Throwable t9) {
            }
            th[k].start();
        }
        for (int k = 0; k < nt; k++) {
            try {
                th[k].join();
            } catch (Throwable e) {
            }
        }
        for (int i = 0; i < addr.size() && i < typs.size(); i++) {
            int tt2 = typs.get(i);
            int sz2 = size(tt2);
            int n = Native.readMem(addr.get(i), rb, 0, sz2);
            vals.set(i, n >= sz2 ? read(rb, 0, tt2) : 0.0);
        }
        progress = 100;
        if (addr.size() >= hitCap) {
            note = "到上限了，已截断：写个范围收窄，或直接点「再次 =」缩小";
        } else {
            note = "扫完 " + name(t) + "，" + addr.size() + " 个命中（原生 " + nt + " 线程）";
        }
    }

    static void freshJava(final int t, final double a, final double b, final int mode) throws Exception {
        if (!appendMode) {
            addr.clear();
            vals.clear();
            typs.clear();
        }
        load();
        if (regs.isEmpty()) {
            note = "没有可写内存区";
            state = FAIL;
            return;
        }
        final int sz = size(t);
        final byte[] nd = needle(t, a);
        final int m = mode;
        final long total = regionBytes();
        final java.util.ArrayList<long[]> ch = new java.util.ArrayList<long[]>();
        for (int r = 0; r < regs.size(); r++) {
            long s = regs.get(r)[0];
            long e = regs.get(r)[1];
            for (long off = s; off < e; off += CHUNK) {
                long len = Math.min((long) CHUNK + 16, e - off);
                if (len >= sz) {
                    ch.add(new long[]{off, len});
                }
            }
        }
        final int nt = Math.max(1, Math.min(8, Runtime.getRuntime().availableProcessors()));
        final java.util.concurrent.atomic.AtomicInteger cur = new java.util.concurrent.atomic.AtomicInteger(0);
        final java.util.concurrent.atomic.AtomicLong done = new java.util.concurrent.atomic.AtomicLong(0);
        Thread[] th = new Thread[nt];
        for (int k = 0; k < nt; k++) {
            th[k] = new Thread(new Runnable() {
                public void run() {
                    RandomAccessFile f = null;
                    byte[] buf = new byte[CHUNK + 32];
                    try {
                        f = new RandomAccessFile("/proc/self/mem", "r");
                    } catch (Throwable e) {
                        return;
                    }
                    while (!cancel) {
                        int i = cur.getAndIncrement();
                        if (i >= ch.size()) {
                            break;
                        }
                        long off = ch.get(i)[0];
                        int len = (int) ch.get(i)[1];
                        int n;
                        try {
                            f.seek(off);
                            n = f.read(buf, 0, len);
                        } catch (Throwable ex) {
                            n = 0;
                        }
                        if (n >= sz) {
                            for (int p = 0; p <= n - sz; p++) {
                                boolean ok;
                                if (m == 0) {
                                    if (buf[p] != nd[0]) {
                                        continue;
                                    }
                                    ok = true;
                                    for (int q = 1; q < sz; q++) {
                                        if (buf[p + q] != nd[q]) {
                                            ok = false;
                                            break;
                                        }
                                    }
                                } else {
                                    double v = read(buf, p, t);
                                    ok = v >= a && v <= b;
                                }
                                if (!ok) {
                                    continue;
                                }
                                synchronized (Mem.class) {
                                    if (addr.size() >= hitCap) {
                                        cancel = true;
                                        break;
                                    }
                                    addr.add(off + p);
                                    vals.add(read(buf, p, t));
                                    typs.add(t);
                                }
                            }
                        }
                        done.addAndGet(len);
                        progress = (int) (done.get() * 100 / Math.max(1, total));
                    }
                    try {
                        f.close();
                    } catch (Throwable e) {
                    }
                }
            }, "tyxy-scan-" + k);
            try {
                th[k].setDaemon(true);
                th[k].setName("tyxy-scan-" + k);
                th[k].setPriority(Thread.NORM_PRIORITY - 1);
            } catch (Throwable t9) {
            }
            th[k].start();
        }
        for (int k = 0; k < nt; k++) {
            try {
                th[k].join();
            } catch (Throwable e) {
            }
        }
        progress = 100;
        note = "扫完 " + name(t) + "，" + addr.size() + " 个命中（" + nt + " 线程）";
    }

    static void refine(int t, double a, double b, int mode) throws Exception {
        pushResults();
        open();
        byte[] buf = new byte[8];
        ArrayList<Long> na = new ArrayList<Long>();
        Doubles nv = new Doubles();
        Ints nt = new Ints();
        int n = addr.size();
        for (int i = 0; i < n && !cancel; i++) {
            long p = addr.get(i);
            int tt = i < typs.size() ? typs.get(i) : t;
            int sz = size(tt);
            double old = vals.get(i);
            double cur;
            int k = readAt(p, buf, 0, sz);
            if (k < sz) {
                continue;
            }
            cur = read(buf, 0, tt);
            boolean keep;
            if (mode == 0) {
                keep = a == b ? Math.abs(cur - a) < 0.011 : (cur >= a && cur <= b);
            } else if (mode == 1) {
                keep = cur >= a && cur <= b;
            } else if (mode == 2) {
                keep = cur > old;
            } else if (mode == 3) {
                keep = cur < old;
            } else if (mode == 4) {
                keep = Math.abs(cur - old) < 0.0001;
            } else {
                keep = Math.abs(cur - old) > 0.0001;
            }
            if (keep) {
                na.add(p);
                nv.add(cur);
                nt.add(tt);
            }
            if ((i & 1023) == 0) { progress = (int) (i * 100L / Math.max(1, n)); }
        }
        addr.clear();
        vals.clear();
        typs.clear();
        addr.addAll(na);
        vals.addAll(nv);
        typs.addAll(nt);
        progress = 100;
        note = "筛选后剩 " + addr.size();
    }

    public static boolean write(long p, int t, double v) {
        byte[] b = needle(t, v);
        boolean ok = false;
        synchronized (IOL) {
            try {
                open();
            } catch (Throwable e) {
            }
            if (mem != null && !ro) {
                try {
                    mem.seek(p);
                    mem.write(b, 0, b.length);
                    ok = true;
                } catch (Throwable e1) {
                    ok = false;
                }
            }
            if (!ok && Native.ok) {
                try {
                    Native.protect(p & ~4095L, 4096);
                } catch (Throwable ep) {
                }
                ok = Native.writeMemAll(p, b);
            }
            if (!ok && mem != null) {
                try {
                    mem.seek(p);
                    mem.write(b, 0, b.length);
                    ok = true;
                } catch (Throwable e2) {
                    ok = false;
                }
            }
        }
        if (!ok) {
            return false;
        }
        int i = indexOf(p);
        if (i >= 0 && i < vals.size()) {
            try {
                vals.set(i, v);
            } catch (Throwable t2) {
            }
        }
        wgen++;
        return true;
    }

    public static volatile int wgen;
    public static volatile boolean batchStop;
    public static boolean verifyOn = true;

    public static ArrayList<String> snapList() {
        ArrayList<String> r = new ArrayList<String>();
        try {
            java.io.File d = Cfg.DIR;
            if (d == null) {
                return r;
            }
            java.io.File[] fs = d.listFiles();
            if (fs == null) {
                return r;
            }
            for (int i = 0; i < fs.length; i++) {
                String n = fs[i].getName();
                if (n.startsWith("snap_") && n.endsWith(".txt")) {
                    r.add(n.substring(5, n.length() - 4));
                }
            }
            java.util.Collections.sort(r);
        } catch (Throwable t) {
        }
        return r;
    }

    static java.io.File snapFile(String name) {
        java.io.File d = Cfg.DIR;
        if (d == null || name == null || name.length() == 0) {
            return null;
        }
        String n = name.replace('/', '_').replace(' ', '_');
        return new java.io.File(d, "snap_" + n + ".txt");
    }

    public static int snapSave(String name) {
        java.io.File f = snapFile(name);
        if (f == null) {
            return 0;
        }
        StringBuilder b = new StringBuilder(4096);
        int n = 0;
        synchronized (Mem.class) {
            int sz = addr.size();
            for (int i = 0; i < sz; i++) {
                long p = addrAt(i);
                if (p == 0L) {
                    continue;
                }
                int t = typeAt(i);
                double v = i < vals.size() ? vals.get(i) : 0;
                b.append(Long.toHexString(p)).append(' ').append(t).append(' ')
                        .append(Long.toHexString(Double.doubleToLongBits(v))).append('\n');
                n++;
                if (n >= 200000) {
                    break;
                }
            }
        }
        try {
            Cfg.save(f.getName(), b.toString());
        } catch (Throwable t) {
            return 0;
        }
        return n;
    }

    public static int snapCompare(String name, int mode) {
        java.io.File f = snapFile(name);
        if (f == null || !f.exists()) {
            return 0;
        }
        String s = Cfg.read(f);
        if (s.length() == 0) {
            return 0;
        }
        String[] ls = s.split("\n");
        ArrayList<Long> na = new ArrayList<Long>();
        Doubles nv = new Doubles();
        Ints nt = new Ints();
        int kept = 0;
        for (int i = 0; i < ls.length && i < 200000; i++) {
            String ln = ls[i] == null ? "" : ls[i].trim();
            if (ln.length() == 0) {
                continue;
            }
            String[] p = ln.split(" ");
            if (p.length < 3) {
                continue;
            }
            long a;
            int t;
            long bits;
            try {
                a = Long.parseLong(p[0], 16);
                t = Integer.parseInt(p[1]);
                bits = Long.parseLong(p[2], 16);
            } catch (Throwable te) {
                continue;
            }
            double old = Double.longBitsToDouble(bits);
            double now = peek(a, t);
            boolean keep;
            if (mode == 0) {
                keep = !sameVal(old, now, t);
            } else if (mode == 1) {
                keep = sameVal(old, now, t);
            } else if (mode == 2) {
                keep = now > old;
            } else {
                keep = now < old;
            }
            if (!keep) {
                continue;
            }
            na.add(Long.valueOf(a));
            nv.add(Double.valueOf(now));
            nt.add(Integer.valueOf(t));
            kept++;
        }
        synchronized (Mem.class) {
            addr.clear();
            addr.addAll(na);
            vals.clear();
            for (int i = 0; i < nv.size(); i++) {
                vals.add(nv.get(i));
            }
            typs.clear();
            for (int i = 0; i < nt.size(); i++) {
                typs.add(nt.get(i));
            }
        }
        dropIdx();
        return kept;
    }

    public static int snapLoad(String name) {
        java.io.File f = snapFile(name);
        if (f == null || !f.exists()) {
            return 0;
        }
        String s = Cfg.read(f);
        if (s.length() == 0) {
            return 0;
        }
        String[] ls = s.split("\n");
        ArrayList<Long> na = new ArrayList<Long>();
        Doubles nv = new Doubles();
        Ints nt = new Ints();
        for (int i = 0; i < ls.length && i < 200000; i++) {
            String ln = ls[i] == null ? "" : ls[i].trim();
            if (ln.length() == 0) {
                continue;
            }
            String[] p = ln.split(" ");
            if (p.length < 3) {
                continue;
            }
            try {
                long a = Long.parseLong(p[0], 16);
                int t = Integer.parseInt(p[1]);
                long bits = Long.parseLong(p[2], 16);
                na.add(Long.valueOf(a));
                nt.add(Integer.valueOf(t));
                nv.add(Double.valueOf(peek(a, t)));
            } catch (Throwable te) {
            }
        }
        synchronized (Mem.class) {
            addr.clear();
            addr.addAll(na);
            vals.clear();
            for (int i = 0; i < nv.size(); i++) {
                vals.add(nv.get(i));
            }
            typs.clear();
            for (int i = 0; i < nt.size(); i++) {
                typs.add(nt.get(i));
            }
        }
        dropIdx();
        return na.size();
    }

    public static boolean snapDrop(String name) {
        java.io.File f = snapFile(name);
        if (f == null) {
            return false;
        }
        try {
            return f.delete();
        } catch (Throwable t) {
            return false;
        }
    }

    public static int filterValue(double lo, double hi, boolean keep) {
        synchronized (Mem.class) {
            int n = addr.size();
            if (n == 0) {
                return 0;
            }
            java.util.ArrayList<Long> na = new java.util.ArrayList<Long>();
            Doubles nv = new Doubles();
            Ints nt = new Ints();
            int cut = 0;
            for (int i = 0; i < n; i++) {
                long p = addrAt(i);
                if (p == 0L) {
                    cut++;
                    continue;
                }
                double v = i < vals.size() ? vals.get(i) : 0;
                boolean in = v >= lo && v <= hi;
                if (in != keep) {
                    cut++;
                    continue;
                }
                na.add(Long.valueOf(p));
                nv.add(Double.valueOf(v));
                nt.add(Integer.valueOf(typeAt(i)));
            }
            addr.clear();
            addr.addAll(na);
            vals.clear();
            for (int i = 0; i < nv.size(); i++) {
                vals.add(nv.get(i));
            }
            typs.clear();
            for (int i = 0; i < nt.size(); i++) {
                typs.add(nt.get(i));
            }
            dropIdx();
            return cut;
        }
    }

    public static void keepOnly(long p, int t) {
        synchronized (Mem.class) {
            addr.clear();
            vals.clear();
            typs.clear();
            addr.add(Long.valueOf(p));
            typs.add(t);
            vals.add(peek(p, t));
            dropIdx();
        }
    }

    public static boolean removeAt(int i) {
        synchronized (Mem.class) {
            if (i < 0 || i >= addr.size()) {
                return false;
            }
            addr.remove(i);
            if (i < vals.size()) {
                vals.removeAt(i);
            }
            if (i < typs.size()) {
                typs.removeAt(i);
            }
            dropIdx();
            return true;
        }
    }

    public static int retypeAll(int t) {
        synchronized (Mem.class) {
            int n = addr.size();
            if (n == 0) {
                return 0;
            }
            int ok = 0;
            for (int i = 0; i < n; i++) {
                long p = addrAt(i);
                if (p == 0L) {
                    continue;
                }
                double v = peek(p, t);
                typs.set(i, t);
                vals.set(i, v);
                ok++;
            }
            dropIdx();
            return ok;
        }
    }

    static long[] PVA;
    static double[] PVV;
    static int[] PVT;
    static int PVN;

    public static void pushResults() {
        synchronized (Mem.class) {
            int n = Math.min(addr.size(), 50000);
            if (n == 0) {
                PVN = 0;
                return;
            }
            PVA = new long[n];
            PVV = new double[n];
            PVT = new int[n];
            for (int i = 0; i < n; i++) {
                PVA[i] = addrAt(i);
                PVV[i] = i < vals.size() ? vals.get(i) : 0;
                PVT[i] = typeAt(i);
            }
            PVN = n;
        }
    }

    public static int prevCount() {
        return PVN;
    }

    public static int popResults() {
        long[] a;
        double[] v;
        int[] t;
        int n;
        synchronized (Mem.class) {
            a = PVA;
            v = PVV;
            t = PVT;
            n = PVN;
        }
        if (a == null || n <= 0) {
            return 0;
        }
        addr.clear();
        vals.clear();
        typs.clear();
        for (int i = 0; i < n; i++) {
            addr.add(Long.valueOf(a[i]));
            vals.add(v[i]);
            typs.add(t[i]);
        }
        dropIdx();
        synchronized (Mem.class) {
            PVN = 0;
            PVA = null;
            PVV = null;
            PVT = null;
        }
        return n;
    }

    public static int dedupeAddr() {
        synchronized (Mem.class) {
            int n = addr.size();
            if (n < 2) {
                return 0;
            }
            java.util.HashSet<Long> seen = new java.util.HashSet<Long>();
            java.util.ArrayList<Long> na = new java.util.ArrayList<Long>();
            Doubles nv = new Doubles();
            Ints nt = new Ints();
            int cut = 0;
            for (int i = 0; i < n; i++) {
                long p = addrAt(i);
                if (p == 0L) {
                    continue;
                }
                Long k = Long.valueOf(p);
                if (seen.contains(k)) {
                    cut++;
                    continue;
                }
                seen.add(k);
                na.add(k);
                nv.add(i < vals.size() ? vals.get(i) : 0);
                nt.add(typeAt(i));
            }
            addr.clear();
            addr.addAll(na);
            vals.clear();
            for (int i = 0; i < nv.size(); i++) {
                vals.add(nv.get(i));
            }
            typs.clear();
            for (int i = 0; i < nt.size(); i++) {
                typs.add(nt.get(i));
            }
            return cut;
        }
    }

    public static void sortResults(final int mode) {
        synchronized (Mem.class) {
            int n = addr.size();
            if (n < 2) {
                return;
            }
            final double[] vv = new double[n];
            final long[] pp = new long[n];
            for (int i = 0; i < n; i++) {
                Long l = addr.get(i);
                pp[i] = l == null ? 0L : l.longValue();
                vv[i] = i < vals.size() ? vals.get(i) : 0;
            }
            Integer[] idx = new Integer[n];
            for (int i = 0; i < n; i++) {
                idx[i] = Integer.valueOf(i);
            }
            try {
                java.util.Arrays.sort(idx, new java.util.Comparator<Integer>() {
                    public int compare(Integer a, Integer b) {
                        int i = a.intValue();
                        int j = b.intValue();
                        if (mode == 2) {
                            return pp[i] < pp[j] ? -1 : (pp[i] > pp[j] ? 1 : 0);
                        }
                        if (mode == 3) {
                            return pp[i] > pp[j] ? -1 : (pp[i] < pp[j] ? 1 : 0);
                        }
                        int c = vv[i] < vv[j] ? -1 : (vv[i] > vv[j] ? 1 : 0);
                        return mode == 0 ? c : -c;
                    }
                });
            } catch (Throwable t) {
                return;
            }
            java.util.ArrayList<Long> na = new java.util.ArrayList<Long>(n);
            Doubles nv = new Doubles();
            Ints nt = new Ints();
            for (int i = 0; i < n; i++) {
                int k = idx[i].intValue();
                na.add(Long.valueOf(pp[k]));
                nv.add(vv[k]);
                nt.add(k < typs.size() ? typs.get(k) : type);
            }
            addr.clear();
            addr.addAll(na);
            vals.clear();
            for (int i = 0; i < nv.size(); i++) {
                vals.add(nv.get(i));
            }
            typs.clear();
            for (int i = 0; i < nt.size(); i++) {
                typs.add(nt.get(i));
            }
        }
    }

    public static int filterRegion(String key, boolean keep) {
        load();
        if (addr.size() == 0 || key == null || key.length() == 0) {
            return 0;
        }
        String k = key.toLowerCase(java.util.Locale.US);
        java.util.ArrayList<Long> na = new java.util.ArrayList<Long>();
        java.util.ArrayList<Double> nv = new java.util.ArrayList<Double>();
        java.util.ArrayList<Integer> nt = new java.util.ArrayList<Integer>();
        int cut = 0;
        int total = addr.size();
        for (int i = 0; i < total; i++) {
            long p = addrAt(i);
            if (p == 0L) {
                continue;
            }
            String nm = regionOf(p).toLowerCase(java.util.Locale.US);
            boolean in = nm.indexOf(k) >= 0;
            if (in != keep) {
                cut++;
                continue;
            }
            na.add(Long.valueOf(p));
            nv.add(Double.valueOf(i < vals.size() ? vals.get(i) : 0));
            nt.add(Integer.valueOf(typeAt(i)));
        }
        synchronized (Mem.class) {
            addr.clear();
            addr.addAll(na);
            vals.clear();
            for (int i = 0; i < nv.size(); i++) {
                vals.add(nv.get(i).doubleValue());
            }
            typs.clear();
            for (int i = 0; i < nt.size(); i++) {
                typs.add(nt.get(i).intValue());
            }
        }
        return cut;
    }

    public static int writeIf(int op, double cond, double v) {
        int n = 0;
        int total = addr.size();
        for (int i = 0; i < total; i++) {
            long p = addrAt(i);
            if (p == 0L) {
                continue;
            }
            int t = typeAt(i);
            double now = peek(p, t);
            boolean ok;
            if (op == 0) {
                ok = now > cond;
            } else if (op == 1) {
                ok = now < cond;
            } else if (op == 2) {
                ok = sameVal(now, cond, t);
            } else {
                ok = !sameVal(now, cond, t);
            }
            if (!ok) {
                continue;
            }
            if (write(p, t, v)) {
                n++;
            }
        }
        return n;
    }

    public static int writeRange(double lo, double hi, double v, boolean inside) {
        if (lo > hi) {
            double tmp = lo;
            lo = hi;
            hi = tmp;
        }
        int n = 0;
        int total = addr.size();
        for (int i = 0; i < total; i++) {
            long p = addrAt(i);
            if (p == 0L) {
                continue;
            }
            int t = typeAt(i);
            double now = peek(p, t);
            boolean in = now >= lo - 0.0001 && now <= hi + 0.0001;
            if (in != inside) {
                continue;
            }
            if (write(p, t, v)) {
                n++;
            }
        }
        return n;
    }

    public static int countRange(double lo, double hi, boolean inside) {
        if (lo > hi) {
            double tmp = lo;
            lo = hi;
            hi = tmp;
        }
        int n = 0;
        int total = addr.size();
        for (int i = 0; i < total; i++) {
            long p = addrAt(i);
            if (p == 0L) {
                continue;
            }
            int t = typeAt(i);
            double now = peek(p, t);
            boolean in = now >= lo - 0.0001 && now <= hi + 0.0001;
            if (in == inside) {
                n++;
            }
        }
        return n;
    }

    public static int countIf(int op, double cond) {
        int n = 0;
        int total = addr.size();
        for (int i = 0; i < total; i++) {
            long p = addrAt(i);
            if (p == 0L) {
                continue;
            }
            int t = typeAt(i);
            double now = peek(p, t);
            if (op == 0 && now > cond) {
                n++;
            } else if (op == 1 && now < cond) {
                n++;
            } else if (op == 2 && sameVal(now, cond, t)) {
                n++;
            } else if (op == 3 && !sameVal(now, cond, t)) {
                n++;
            }
        }
        return n;
    }

    public static boolean writeSafe(long p, int t, double v) {
        double ov = 0;
        try {
            ov = peek(p, t);
        } catch (Throwable t0) {
        }
        boolean res;
        if (!write(p, t, v)) {
            res = false;
        } else if (!verifyOn) {
            res = true;
        } else {
            res = sameVal(peek(p, t), v, t);
            for (int k = 0; k < 2 && !res; k++) {
                write(p, t, v);
                res = sameVal(peek(p, t), v, t);
            }
        }
        if (res && !elogMute) {
            elogAdd(p, t, ov, v);
        }
        return res;
    }

    public static class EL {
        public long addr;
        public int type;
        public double oldV;
        public double newV;
        public long ts;
        public boolean undone;
    }

    public static final ArrayList<EL> ELOG = new ArrayList<EL>();
    static final int ELOG_MAX = 600;
    static boolean elogLoaded;
    static boolean elogDirty;
    static volatile boolean elogMute;
    static long elogStamp;

    public static String elogFile() {
        try {
            return new java.io.File(Cfg.DIR, "editlog.txt").getAbsolutePath();
        } catch (Throwable t) {
            return "";
        }
    }

    public static void elogLoad() {
        if (elogLoaded) {
            return;
        }
        elogLoaded = true;
        try {
            java.io.File f = new java.io.File(Cfg.DIR, "editlog.txt");
            if (!f.exists()) {
                return;
            }
            java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(new java.io.FileInputStream(f), "UTF-8"));
            String ln;
            while ((ln = r.readLine()) != null) {
                String[] sp = ln.split("\\|", 6);
                if (sp.length < 6) {
                    continue;
                }
                try {
                    EL e = new EL();
                    e.addr = Long.parseLong(sp[0].trim());
                    e.type = Integer.parseInt(sp[1].trim());
                    e.oldV = Double.parseDouble(sp[2]);
                    e.newV = Double.parseDouble(sp[3]);
                    e.ts = Long.parseLong(sp[4].trim());
                    e.undone = "1".equals(sp[5].trim());
                    ELOG.add(e);
                } catch (Throwable t1) {
                }
            }
            r.close();
        } catch (Throwable t2) {
        }
        while (ELOG.size() > ELOG_MAX) {
            ELOG.remove(ELOG.size() - 1);
        }
    }

    public static void elogAdd(long p, int t, double ov, double nv) {
        elogLoad();
        try {
            EL e = new EL();
            e.addr = p;
            e.type = t;
            e.oldV = ov;
            e.newV = nv;
            e.ts = System.currentTimeMillis();
            ELOG.add(0, e);
            while (ELOG.size() > ELOG_MAX) {
                ELOG.remove(ELOG.size() - 1);
            }
            elogDirty = true;
            if (System.currentTimeMillis() - elogStamp > 2500L) {
                elogFlush();
            }
        } catch (Throwable t1) {
        }
    }

    public static void elogFlush() {
        if (!elogDirty) {
            return;
        }
        elogDirty = false;
        elogStamp = System.currentTimeMillis();
        synchronized (IOL) {
            try {
                java.io.File f = new java.io.File(Cfg.DIR, "editlog.txt");
                java.io.PrintWriter w = new java.io.PrintWriter(new java.io.OutputStreamWriter(new java.io.FileOutputStream(f), "UTF-8"));
                for (int i = 0; i < ELOG.size(); i++) {
                    EL e = ELOG.get(i);
                    w.println(e.addr + "|" + e.type + "|" + e.oldV + "|" + e.newV + "|" + e.ts + "|" + (e.undone ? "1" : "0"));
                }
                w.flush();
                w.close();
            } catch (Throwable t) {
            }
        }
    }

    public static boolean elogUndo(int i) {
        elogLoad();
        if (i < 0 || i >= ELOG.size()) {
            return false;
        }
        EL e = ELOG.get(i);
        if (e.undone) {
            return false;
        }
        boolean ok;
        elogMute = true;
        try {
            ok = writeSafe(e.addr, e.type, e.oldV);
        } finally {
            elogMute = false;
        }
        if (ok) {
            e.undone = true;
            elogDirty = true;
            elogFlush();
            int k = indexOf(e.addr);
            if (k >= 0 && k < vals.size()) {
                vals.set(k, Double.valueOf(e.oldV));
            }
        }
        return ok;
    }

    public static void elogClear() {
        ELOG.clear();
        elogDirty = true;
        elogFlush();
        try {
            new java.io.File(Cfg.DIR, "editlog.txt").delete();
        } catch (Throwable t) {
        }
    }

    public static int elogCount() {
        elogLoad();
        return ELOG.size();
    }

    public static boolean canRead(long p, int t) {
        int sz = size(t);
        synchronized (IOL) {
            try {
                if (Native.ok) {
                    int n = Native.readMem(p, PB, 0, sz);
                    if (n >= sz) {
                        return true;
                    }
                }
                open();
                if (mem == null) {
                    return false;
                }
                mem.seek(p);
                return mem.read(PB, 0, sz) >= sz;
            } catch (Throwable e) {
                return false;
            }
        }
    }

    public static volatile boolean pruneStop;
    public static volatile int pruneDone;
    public static volatile int pruneTotal;

    public static int pruneDead() {
        pruneStop = false;
        pruneDone = 0;
        int n = addr.size();
        pruneTotal = n;
        int dead = 0;
        int i = n - 1;
        while (i >= 0) {
            if (pruneStop) {
                break;
            }
            long p = 0;
            int t = type;
            try {
                p = addr.get(i).longValue();
                t = typeAt(i);
            } catch (Throwable e0) {
            }
            if (!canRead(p, t)) {
                try {
                    addr.remove(i);
                    vals.removeAt(i);
                    typs.removeAt(i);
                } catch (Throwable e1) {
                }
                dead++;
            }
            pruneDone++;
            i--;
        }
        wgen++;
        return dead;
    }

    public static int pageDead(int from, int to) {
        int dead = 0;
        for (int i = from; i < to && i < addr.size(); i++) {
            try {
                if (!canRead(addr.get(i).longValue(), typeAt(i))) {
                    dead++;
                }
            } catch (Throwable t) {
            }
        }
        return dead;
    }

    static boolean sameVal(double a, double b, int t) {
        if (t == FLOAT) {
            return Math.abs((float) a - (float) b) < 1e-3f;
        }
        if (t == DOUBLE) {
            return Math.abs(a - b) < 1e-6;
        }
        return (long) a == (long) b;
    }

    static final double[] TRK = new double[512];
    static final long[] TRKP = new long[512];
    static final long[] TRKT = new long[512];
    public static final boolean[] CHANGED = new boolean[512];

    public static double track(int i, long p, int t) {
        double v = peek(p, t);
        if (i < 0 || i >= TRK.length) {
            return v;
        }
        boolean ch = false;
        if (TRKP[i] == p && TRKT[i] == t) {
            ch = !sameVal(TRK[i], v, t);
        }
        TRKP[i] = p;
        TRKT[i] = t;
        TRK[i] = v;
        CHANGED[i] = ch;
        return v;
    }

    static final byte[] PB = new byte[8];

    public static double peek(long p, int t) {
        int sz = size(t);
        synchronized (IOL) {
            try {
                if (Native.ok) {
                    int n = Native.readMem(p, PB, 0, sz);
                    if (n < sz) { return 0; }
                    return read(PB, 0, t);
                }
                open();
                byte[] b = new byte[sz];
                mem.seek(p);
                int n = mem.read(b, 0, sz);
                if (n < sz) { return 0; }
                return read(b, 0, t);
            } catch (Throwable e) {
                return 0;
            }
        }
    }

    public static int count() {
        return addr.size();
    }

    public static long addrAt(int i) {
        try {
            ArrayList<Long> a = addr;
            if (i < 0 || i >= a.size()) {
                return 0L;
            }
            Long v = a.get(i);
            return v == null ? 0L : v.longValue();
        } catch (Throwable t) {
            return 0L;
        }
    }

    public static int typeAt(int i) {
        try {
            if (i < 0 || i >= typs.size()) {
                return type;
            }
            Integer v = typs.get(i);
            return v == null ? type : v.intValue();
        } catch (Throwable t) {
            return type;
        }
    }

    static final java.util.ArrayList<long[]> UAS = new java.util.ArrayList<long[]>();
    static final java.util.ArrayList<double[]> UVS = new java.util.ArrayList<double[]>();
    static final java.util.ArrayList<int[]> UTS = new java.util.ArrayList<int[]>();

    public static int markUndo() {
        synchronized (Mem.class) {
            int n = Math.min(addr.size(), 20000);
            if (n == 0) {
                return 0;
            }
            long[] a = new long[n];
            double[] v = new double[n];
            int[] t = new int[n];
            int w = 0;
            for (int i = 0; i < n; i++) {
                long p = addrAt(i);
                if (p == 0L) {
                    continue;
                }
                a[w] = p;
                v[w] = peek(p, typeAt(i));
                t[w] = typeAt(i);
                w++;
            }
            if (w == 0) {
                return 0;
            }
            long[] a2 = new long[w];
            double[] v2 = new double[w];
            int[] t2 = new int[w];
            System.arraycopy(a, 0, a2, 0, w);
            System.arraycopy(v, 0, v2, 0, w);
            System.arraycopy(t, 0, t2, 0, w);
            UAS.add(a2);
            UVS.add(v2);
            UTS.add(t2);
            while (UAS.size() > 6) {
                UAS.remove(0);
                UVS.remove(0);
                UTS.remove(0);
            }
            return w;
        }
    }

    public static int undoCount() {
        synchronized (Mem.class) {
            if (UAS.isEmpty()) {
                return 0;
            }
            return UAS.get(UAS.size() - 1).length;
        }
    }

    public static int undoDepth() {
        synchronized (Mem.class) {
            return UAS.size();
        }
    }

    public static void undoClear() {
        synchronized (Mem.class) {
            UAS.clear();
            UVS.clear();
            UTS.clear();
        }
    }

    public static int undoAll() {
        int total = 0;
        for (int k = 0; k < 8; k++) {
            int n = undoLast();
            if (n <= 0) {
                break;
            }
            total += n;
        }
        return total;
    }

    public static int undoLast() {
        long[] a;
        double[] v;
        int[] t;
        synchronized (Mem.class) {
            int sz = UAS.size();
            if (sz == 0) {
                return 0;
            }
            a = UAS.remove(sz - 1);
            v = UVS.remove(sz - 1);
            t = UTS.remove(sz - 1);
        }
        if (a == null || v == null || t == null) {
            return 0;
        }
        int ok = 0;
        for (int i = 0; i < a.length; i++) {
            if (write(a[i], t[i], v[i])) {
                ok++;
            }
        }
        return ok;
    }

    public static int editAll(double v) {
        markUndo();
        int n = addr.size();
        int ok = 0;
        for (int i = 0; i < n; i++) {
            long p = addrAt(i);
            if (p == 0L) {
                continue;
            }
            if (write(p, typeAt(i), v)) {
                ok++;
            }
        }
        return ok;
    }

    public static int editAdd(double d) {
        markUndo();
        int n = addr.size();
        int ok = 0;
        for (int i = 0; i < n; i++) {
            long p = addrAt(i);
            if (p == 0L) {
                continue;
            }
            int t = typeAt(i);
            if (write(p, t, peek(p, t) + d)) {
                ok++;
            }
        }
        return ok;
    }

    public static int editMul(double f) {
        markUndo();
        int n = addr.size();
        int ok = 0;
        for (int i = 0; i < n; i++) {
            long p = addrAt(i);
            if (p == 0L) {
                continue;
            }
            int t = typeAt(i);
            if (write(p, t, peek(p, t) * f)) {
                ok++;
            }
        }
        return ok;
    }

    public static long[] frozenAt(int i) {
        synchronized (Mem.class) {
            if (i < 0 || i >= FZ.size()) { return null; }
            return new long[]{(Long) FZ.get(i)[0], (Integer) FZ.get(i)[1]};
        }
    }

    public static String chain(long p) {
        load();
        for (int i = 0; i < regsAll.size(); i++) {
            long[] g = regsAll.get(i);
            if (p >= g[0] && p < g[1]) {
                return i + "|" + regNameAll.get(i) + "#" + Long.toHexString(p - g[0]);
            }
        }
        return "";
    }

    public static long resolve(String c) {
        if (c == null || c.length() == 0) { return 0; }
        try {
            int bar = c.indexOf('|');
            int h = c.lastIndexOf('#');
            if (h < 0) { return 0; }
            int idx = bar > 0 ? Integer.parseInt(c.substring(0, bar)) : -1;
            String nm = c.substring(bar + 1, h);
            long off = Long.parseLong(c.substring(h + 1), 16);
            load();
            for (int i = 0; i < regsAll.size(); i++) {
                if (!regNameAll.get(i).equals(nm)) { continue; }
                if (idx >= 0 && i != idx) { continue; }
                long[] g = regsAll.get(i);
                long p = g[0] + off;
                if (p >= g[0] && p < g[1]) { return p; }
            }
            for (int i = 0; i < regsAll.size(); i++) {
                if (!regNameAll.get(i).equals(nm)) { continue; }
                long[] g = regsAll.get(i);
                long p = g[0] + off;
                if (p >= g[0] && p < g[1]) { return p; }
            }
        } catch (Throwable t) {
        }
        return 0;
    }

    public static final ArrayList<ArrayList<long[]>> LV = new ArrayList<ArrayList<long[]>>();
    public static final ArrayList<String> CHAINOUT = new ArrayList<String>();
    public static final ArrayList<Long> CHAINBASE = new ArrayList<Long>();
    public static final ArrayList<long[]> CHAINOFF = new ArrayList<long[]>();
    public static volatile boolean chainRun;
    public static volatile boolean chainCancel;
    public static volatile String chainMsg = "";

    static int nearestIdx(long[] a, long v, long maxOff) {
        int lo = 0;
        int hi = a.length - 1;
        int best = -1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            if (a[mid] < v) {
                lo = mid + 1;
            } else if (a[mid] - v > maxOff) {
                hi = mid - 1;
            } else {
                best = mid;
                hi = mid - 1;
            }
        }
        return best;
    }

    static final byte[] PP = new byte[8];

    public static long readPtr(long p, int pt) {
        int sz = pt == INT ? 4 : 8;
        synchronized (IOL) {
            try {
                if (Native.ok) {
                    int n = Native.readMem(p, PP, 0, sz);
                    if (n < sz) {
                        return 0L;
                    }
                } else {
                    open();
                    mem.seek(p);
                    int n = mem.read(PP, 0, sz);
                    if (n < sz) {
                        return 0L;
                    }
                }
                long v = 0L;
                for (int i = 0; i < sz; i++) {
                    v |= ((long) (PP[i] & 0xFF)) << (8 * i);
                }
                if (pt == INT) {
                    v = v & 0xFFFFFFFFL;
                }
                return v;
            } catch (Throwable t) {
                return 0L;
            }
        }
    }

    static ArrayList<long[]> scanPtrs(long lo, long hi) {
        ArrayList<long[]> res = new ArrayList<long[]>();
        if (hi < lo) {
            return res;
        }
        if (!Native.ok) {
            chainMsg = "没有原生库（纯 Java 版），追链用不了";
            return res;
        }
        int align = ptrBits() == 64 ? 8 : 4;
        final ArrayList<long[]> ch = new ArrayList<long[]>();
        for (int q = 0; q < regs.size(); q++) {
            long st = regs.get(q)[0];
            long en = regs.get(q)[1];
            long off = st;
            while (off < en) {
                long nx = off + (1 << 20);
                if (nx > en) {
                    nx = en;
                }
                ch.add(new long[]{off, nx});
                off = nx;
            }
        }
        if (ch.isEmpty()) {
            return res;
        }
        int nt = Math.min(4, Math.max(1, Runtime.getRuntime().availableProcessors() / 2));
        if (Cfg.low) {
            nt = 1;
        }
        final int step = align;
        final long flo = lo;
        final long fhi = hi;
        final java.util.concurrent.atomic.AtomicInteger cur = new java.util.concurrent.atomic.AtomicInteger(0);
        final java.util.ArrayList<ArrayList<long[]>> bags = new java.util.ArrayList<ArrayList<long[]>>();
        for (int q = 0; q < nt; q++) {
            bags.add(new ArrayList<long[]>());
        }
        Thread[] ts = new Thread[nt];
        for (int q = 0; q < nt; q++) {
            final ArrayList<long[]> bag = bags.get(q);
            ts[q] = new Thread(new Runnable() {
                public void run() {
                    try {
                    long[] buf = new long[4096];
                    while (!chainCancel) {
                        int i = cur.getAndIncrement();
                        if (i >= ch.size()) {
                            break;
                        }
                        long s = ch.get(i)[0];
                        long e = ch.get(i)[1];
                        long pos = s;
                        while (pos < e && !chainCancel) {
                            int n = 0;
                            try {
                                n = Native.scanPtr(pos, e, flo, fhi, step, buf);
                            } catch (Throwable tx) {
                                n = -1;
                            }
                            if (n < 0) {
                                break;
                            }
                            for (int j = 0; j < n; j++) {
                                bag.add(new long[]{buf[j * 2], buf[j * 2 + 1]});
                            }
                            if (n < 2048) {
                                break;
                            }
                            pos = buf[(n - 1) * 2] + step;
                        }
                    }
                    } catch (Throwable t) {
                        chainCancel = true;
                        Crash.log("chain", t);
                    }
                }
            }, "tyxy-chain-" + q);
            ts[q].setDaemon(true);
            try {
                ts[q].setPriority(Thread.NORM_PRIORITY - 1);
            } catch (Throwable tp) {
            }
            ts[q].start();
        }
        for (int q = 0; q < nt; q++) {
            try {
                ts[q].join();
            } catch (Throwable tj) {
            }
        }
        for (int q = 0; q < bags.size(); q++) {
            res.addAll(bags.get(q));
        }
        return res;
    }

    public static int ptrChain(long target, int depth, long maxOff) {
        LV.clear();
        CHAINOUT.clear();
        CHAINBASE.clear();
        CHAINOFF.clear();
        chainMsg = "";
        chainCancel = false;
        chainRun = true;
        try {
            load();
            open();
            if (regs.isEmpty()) {
                chainMsg = "没有可写内存区，先确认目标应用已经在跑";
                chainRun = false;
                return -1;
            }
            ArrayList<Long> frontier = new ArrayList<Long>();
            frontier.add(Long.valueOf(target));
            int maxNodes = 240;
            for (int d = 0; d < depth && !chainCancel; d++) {
                int take = frontier.size() > 48 ? 48 : frontier.size();
                long mn = Long.MAX_VALUE;
                long mx = 0L;
                for (int i = 0; i < take; i++) {
                    long v = frontier.get(i).longValue();
                    if (v < mn) {
                        mn = v;
                    }
                    if (v > mx) {
                        mx = v;
                    }
                }
                if (mn == Long.MAX_VALUE) {
                    break;
                }
                long lo = mn > maxOff ? mn - maxOff : 0L;
                long hi = mx + maxOff;
                ArrayList<long[]> hits = scanPtrs(lo, hi);
                if (hits.isEmpty()) {
                    break;
                }
                long[] fs = new long[take];
                for (int i = 0; i < take; i++) {
                    fs[i] = frontier.get(i).longValue();
                }
                java.util.Arrays.sort(fs);
                ArrayList<long[]> lay = new ArrayList<long[]>();
                ArrayList<Long> next = new ArrayList<Long>();
                for (int i = 0; i < hits.size() && lay.size() < maxNodes; i++) {
                    long a = hits.get(i)[0];
                    long v = hits.get(i)[1];
                    int k = nearestIdx(fs, v, maxOff);
                    if (k < 0) {
                        continue;
                    }
                    if (v + maxOff < fs[k]) {
                        continue;
                    }
                    lay.add(new long[]{a, fs[k], fs[k] - v});
                    next.add(Long.valueOf(a));
                }
                if (lay.isEmpty()) {
                    break;
                }
                LV.add(lay);
                frontier = next;
            }
            int L = LV.size();
            if (L == 0) {
                chainMsg = "没找到指向它的指针：这个地址是算出来的（比如数组下标），不在指针链上，换个结果再试";
                chainRun = false;
                return 0;
            }
            int made = 0;
            for (int i = 0; i < LV.get(L - 1).size() && made < 24; i++) {
                long base = LV.get(L - 1).get(i)[0];
                long[] offs = new long[L];
                long want = base;
                boolean ok = true;
                for (int d = L - 1; d >= 0; d--) {
                    long[] pick = null;
                    ArrayList<long[]> lay = LV.get(d);
                    for (int j = 0; j < lay.size(); j++) {
                        if (lay.get(j)[0] == want) {
                            pick = lay.get(j);
                            break;
                        }
                    }
                    if (pick == null) {
                        ok = false;
                        break;
                    }
                    offs[d] = pick[2];
                    want = pick[1];
                }
                if (!ok || want != target) {
                    continue;
                }
                String ch = chain(base);
                StringBuilder sb = new StringBuilder();
                if (ch.length() > 0) {
                    int bar = ch.indexOf('|');
                    int hsh = ch.lastIndexOf('#');
                    String nm = bar >= 0 && hsh > bar ? ch.substring(bar + 1, hsh) : ch;
                    String of = bar >= 0 && hsh > bar ? ch.substring(hsh + 1) : "0";
                    sb.append(shortName(nm)).append("+0x").append(of);
                } else {
                    sb.append("0x").append(Long.toHexString(base));
                }
                for (int d = L - 1; d >= 0; d--) {
                    sb.append(" › +0x").append(Long.toHexString(offs[d]));
                }
                sb.append("  [").append(L).append(" 层]");
                CHAINOUT.add(sb.toString());
                CHAINBASE.add(Long.valueOf(base));
                CHAINOFF.add(offs);
                made++;
            }
            if (made == 0) {
                chainMsg = "有指针但拼不成完整链，把深度改小或范围放大再试";
            } else {
                chainMsg = "找到 " + made + " 条链，点一条试试（越靠上越稳，.so 开头的重启后还能用）";
            }
        } catch (Throwable t) {
            chainMsg = "追链失败：" + t;
        }
        chainRun = false;
        return CHAINOUT.size();
    }

    static String shortName(String nm) {
        if (nm == null) {
            return "?";
        }
        int sl = nm.lastIndexOf('/');
        if (sl >= 0) {
            return nm.substring(sl + 1);
        }
        return nm;
    }

    public static long chainResolve(long base, long[] offs) {
        long p = base;
        int pt = ptrBits() == 64 ? LONG : INT;
        for (int d = offs.length - 1; d >= 0; d--) {
            long nx = readPtr(p, pt);
            if (nx == 0L) {
                return 0L;
            }
            p = nx + offs[d];
        }
        return p;
    }

    public static String typePeek(long p) {
        StringBuilder b = new StringBuilder();
        b.append("0x").append(Long.toHexString(p)).append("\n");
        b.append("字节   ").append(fmt(peek(p, BYTE), BYTE)).append("\n");
        b.append("短整   ").append(fmt(peek(p, SHORT), SHORT)).append("\n");
        b.append("整型   ").append(fmt(peek(p, INT), INT)).append("\n");
        b.append("长整   ").append(fmt(peek(p, LONG), LONG)).append("\n");
        b.append("浮点   ").append(fmt(peek(p, FLOAT), FLOAT)).append("\n");
        b.append("双精   ").append(fmt(peek(p, DOUBLE), DOUBLE)).append("\n");
        b.append("--- 往后 4 个整型 ---\n");
        for (int i = 0; i < 4; i++) {
            long q = p + i * 4L;
            b.append("+").append(i * 4).append("   ").append(fmt(peek(q, INT), INT)).append("\n");
        }
        String rg = regionOf(p);
        if (rg.length() > 0) {
            b.append("段：").append(rg);
        }
        return b.toString();
    }

    public static final ArrayList<String> WLOG = new ArrayList<String>();
    static long pchainAt;

    static String hms(long ms) {
        long sec = (ms / 1000) % 86400L;
        int hh = (int) (sec / 3600);
        int mm = (int) ((sec % 3600) / 60);
        int ss = (int) (sec % 60);
        return (hh < 10 ? "0" : "") + hh + ":" + (mm < 10 ? "0" : "") + mm + ":" + (ss < 10 ? "0" : "") + ss;
    }

    public static final ArrayList<String[]> PCHAIN = new ArrayList<String[]>();

    static String wsTag() {
        try {
            String p = Inj.pkgn();
            if (p != null && p.length() > 0) {
                return p;
            }
        } catch (Throwable t) {
        }
        return "";
    }

    static java.io.File wsFile(String base) {
        java.io.File old = new java.io.File(Cfg.DIR, base);
        String tag = wsTag();
        if (tag.length() == 0) {
            return old;
        }
        java.io.File nf = new java.io.File(Cfg.DIR, "ws_" + tag + "_" + base);
        if (!nf.exists() && old.exists()) {
            boolean ok = false;
            try {
                ok = old.renameTo(nf);
            } catch (Throwable t) {
            }
            if (!ok) {
                try {
                    java.io.FileInputStream in = new java.io.FileInputStream(old);
                    java.io.FileOutputStream out = new java.io.FileOutputStream(nf);
                    byte[] b = new byte[8192];
                    int r;
                    while ((r = in.read(b)) > 0) {
                        out.write(b, 0, r);
                    }
                    out.flush();
                    out.close();
                    in.close();
                    ok = true;
                } catch (Throwable t2) {
                }
            }
            if (!ok && !nf.exists()) {
                return old;
            }
        }
        return nf;
    }

    static java.io.File pchainFile() {
        return wsFile("pchain.txt");
    }

    public static int pchainLoad() {
        if (PCHAIN.size() > 0 && System.currentTimeMillis() - pchainAt < 800) {
            return PCHAIN.size();
        }
        pchainAt = System.currentTimeMillis();
        PCHAIN.clear();
        try {
            java.io.File f = pchainFile();
            if (f == null || !f.exists()) {
                return 0;
            }
            java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(new java.io.FileInputStream(f), "UTF-8"));
            String ln;
            while ((ln = r.readLine()) != null) {
                if (ln.length() == 0) {
                    continue;
                }
                String[] p = ln.split("\\|", 4);
                if (p.length < 3) {
                    continue;
                }
                PCHAIN.add(new String[]{p[0], p[1], p[2], p.length > 3 ? p[3].trim() : ""});
            }
            r.close();
        } catch (Throwable t) {
        }
        return PCHAIN.size();
    }

    static void pchainWrite() {
        try {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < PCHAIN.size(); i++) {
                String[] e = PCHAIN.get(i);
                b.append(e[0]).append('|').append(e[1]).append('|').append(e[2]).append('|').append(e.length > 3 && e[3] != null ? e[3] : "").append('\n');
            }
            java.io.FileOutputStream o = new java.io.FileOutputStream(pchainFile());
            o.write(b.toString().getBytes("UTF-8"));
            o.close();
        } catch (Throwable t) {
        }
    }

    public static int pchainType(int i) {
        if (i < 0 || i >= PCHAIN.size()) {
            return 0;
        }
        String[] e = PCHAIN.get(i);
        if (e.length < 4 || e[3] == null || e[3].length() == 0) {
            return 0;
        }
        try {
            return Integer.parseInt(e[3].trim());
        } catch (Throwable t) {
            return 0;
        }
    }

    public static String pchainAdd(String name, long base, long[] offs) {
        return pchainAdd(name, base, offs, type);
    }

    public static String pchainAdd(String name, long base, long[] offs, int ty) {
        String bc = chain(base);
        if (bc.length() == 0) {
            return "这个基址不在任何内存段里，存不了";
        }
        StringBuilder o = new StringBuilder();
        for (int i = 0; i < offs.length; i++) {
            if (i > 0) {
                o.append(',');
            }
            o.append(Long.toHexString(offs[i]));
        }
        for (int i = 0; i < PCHAIN.size(); i++) {
            String[] e = PCHAIN.get(i);
            if (e[1].equals(bc) && e[2].equals(o.toString())) {
                if (e.length > 3) {
                    e[3] = String.valueOf(ty);
                } else {
                    PCHAIN.set(i, new String[]{e[0], e[1], e[2], String.valueOf(ty)});
                }
                pchainWrite();
                return "这条已经在链库里了（类型已更新）";
            }
        }
        String nm = name == null ? "" : name;
        if (nm.length() > 40) {
            nm = nm.substring(0, 40);
        }
        PCHAIN.add(new String[]{nm, bc, o.toString(), String.valueOf(ty)});
        pchainWrite();
        return "已存进链库（共 " + PCHAIN.size() + " 条）";
    }

    public static long[] offsOf(String s) {
        if (s == null || s.length() == 0) {
            return new long[0];
        }
        String[] ps = s.split(",");
        long[] r = new long[ps.length];
        for (int i = 0; i < ps.length; i++) {
            try {
                r[i] = Long.parseLong(ps[i].trim(), 16);
            } catch (Throwable t) {
                r[i] = 0L;
            }
        }
        return r;
    }

    public static long pchainResolve(int i) {
        if (i < 0 || i >= PCHAIN.size()) {
            return 0L;
        }
        String[] e = PCHAIN.get(i);
        long base = resolve(e[1]);
        if (base == 0L) {
            return 0L;
        }
        return chainResolve(base, offsOf(e[2]));
    }

    public static final ArrayList<Boolean> PCK = new ArrayList<Boolean>();
    public static final ArrayList<Long> PCA = new ArrayList<Long>();
    static long pckAt;

    public static int pchainCheck() {
        if (PCHAIN.size() == 0) {
            PCK.clear();
            PCA.clear();
            return 0;
        }
        if (PCK.size() == PCHAIN.size() && System.currentTimeMillis() - pckAt < 5000) {
            int c = 0;
            for (int i = 0; i < PCK.size(); i++) {
                if (PCK.get(i).booleanValue()) {
                    c++;
                }
            }
            return c;
        }
        pckAt = System.currentTimeMillis();
        PCK.clear();
        PCA.clear();
        int okn = 0;
        for (int i = 0; i < PCHAIN.size(); i++) {
            long ad = pchainResolve(i);
            boolean ok = ad != 0L;
            PCA.add(Long.valueOf(ad));
            PCK.add(Boolean.valueOf(ok));
            if (ok) {
                okn++;
            }
        }
        return okn;
    }

    public static boolean pchainDel(int i) {
        if (i < 0 || i >= PCHAIN.size()) {
            return false;
        }
        PCHAIN.remove(i);
        pchainWrite();
        return true;
    }

    public static int keepRange(int from, int to) {
        synchronized (Mem.class) {
            int n = addr.size();
            if (from < 0) {
                from = 0;
            }
            if (to > n) {
                to = n;
            }
            if (from >= to) {
                return -1;
            }
            ArrayList<Long> na = new ArrayList<Long>();
            Ints nt = new Ints();
            Doubles nv = new Doubles();
            for (int i = from; i < to; i++) {
                na.add(addr.get(i));
                nt.add(typs.get(i));
                nv.add(vals.get(i));
            }
            addr.clear();
            typs.clear();
            vals.clear();
            for (int i = 0; i < na.size(); i++) {
                addr.add(na.get(i));
                typs.add(nt.get(i));
                vals.add(nv.get(i));
            }
            dropIdx();
            return addr.size();
        }
    }

    public static final ArrayList<Long> SAVED = new ArrayList<Long>();
    public static volatile String savedNote = "";

    public static int saveSet() {
        synchronized (Mem.class) {
            SAVED.clear();
            SAVED.addAll(addr);
        }
        savedNote = "记下 " + SAVED.size() + " 条";
        return SAVED.size();
    }

    public static int setOp(int mode) {
        synchronized (Mem.class) {
            if (SAVED.isEmpty()) {
                return -1;
            }
            java.util.HashSet<Long> h = new java.util.HashSet<Long>(Math.max(16, SAVED.size() * 2));
            for (int i = 0; i < SAVED.size(); i++) {
                h.add(SAVED.get(i));
            }
            int w = 0;
            for (int i = 0; i < addr.size(); i++) {
                boolean in = h.contains(addr.get(i));
                boolean keep = mode == 0 ? in : !in;
                if (!keep) {
                    continue;
                }
                if (w != i) {
                    addr.set(w, addr.get(i));
                    typs.set(w, typs.get(i));
                    vals.set(w, vals.get(i));
                }
                w++;
            }
            while (addr.size() > w) {
                int last = addr.size() - 1;
                addr.remove(last);
                typs.removeAt(last);
                vals.removeAt(last);
            }
            dropIdx();
            savedNote = (mode == 0 ? "交集后 " : "差集后 ") + w + " 条";
            return w;
        }
    }

    public static void chainClear() {
        LV.clear();
        CHAINOUT.clear();
        CHAINBASE.clear();
        CHAINOFF.clear();
        chainMsg = "";
    }

    public static void startAll(final double v) {
        if (state == RUN) {
            note = "上一次扫描还在跑（" + progress + "%），先按停止";
            return;
        }
        cancel = false;
        strMode = false;
        state = RUN;
        progress = 0;
        note = "多类型搜索";
        Thread th2 = new Thread(new Runnable() {
            public void run() {
                try {
                    addr.clear();
                    vals.clear();
                    typs.clear();
                    load();
                    open();
                    java.util.ArrayList<Integer> tl = new java.util.ArrayList<Integer>();
                    if (v == (long) v) {
                        if (v >= -128 && v <= 255) { tl.add(BYTE); }
                        if (v >= -32768 && v <= 65535) { tl.add(SHORT); }
                        if (v >= Integer.MIN_VALUE && v <= Integer.MAX_VALUE) { tl.add(INT); }
                        tl.add(LONG);
                    }
                    tl.add(FLOAT);
                    tl.add(DOUBLE);
                    int[] ts = new int[tl.size()];
                    for (int i = 0; i < ts.length; i++) { ts[i] = tl.get(i); }
                    byte[][] nd = new byte[ts.length][];
                    for (int i = 0; i < ts.length; i++) { nd[i] = needle(ts[i], v); }
                    byte[] buf = new byte[CHUNK + 32];
                    long total = regionBytes();
                    long done = 0;
                    for (int r = 0; r < regs.size() && !cancel; r++) {
                        long s = regs.get(r)[0];
                        long e = regs.get(r)[1];
                        for (long off = s; off < e && !cancel; off += CHUNK) {
                            int len = (int) Math.min(CHUNK + 16, e - off);
                            int n = 0;
                            try {
                                mem.seek(off);
                                n = mem.read(buf, 0, len);
                            } catch (Throwable ex) {
                                n = 0;
                            }
                            for (int i = 0; i + 8 <= n && addr.size() < MAX_HIT; i++) {
                                for (int q = 0; q < ts.length; q++) {
                                    byte[] d = nd[q];
                                    boolean ok = true;
                                    for (int k = 0; k < d.length; k++) {
                                        if (buf[i + k] != d[k]) { ok = false; break; }
                                    }
                                    if (ok) {
                                        addr.add(off + i);
                                        vals.add(v);
                                        typs.add(ts[q]);
                                        break;
                                    }
                                }
                            }
                            done += len;
                            progress = (int) (done * 100 / Math.max(1, total));
                        }
                    }
                    if (cancel) {
                        note = "已停止";
                        state = STOP;
                    } else {
                        note = "多类型命中 " + addr.size();
                        state = DONE;
                    }
                } catch (Throwable ex) {
                    note = "异常 " + ex;
                    state = FAIL;
                } finally {
                    close();
                }
            }
        }, "tyxy-mem-all");
        try {
            th2.setDaemon(true);
            th2.setPriority(Thread.NORM_PRIORITY - 1);
        } catch (Throwable t8) {
        }
        th2.start();
    }

    public static int ptrBits() {
        try {
            if (android.os.Process.is64Bit()) {
                return 64;
            }
        } catch (Throwable t) {
        }
        return 32;
    }

    public static int ptrScan(long target, long range) {
        ptr.clear();
        ptrOff.clear();
        try {
            load();
            open();
            int pt = ptrBits() == 64 ? LONG : INT;
            int pw = size(pt);
            byte[] buf = new byte[CHUNK + 32];
            byte[] nl = needle(pt, target);
            for (int r = 0; r < regs.size() && ptr.size() < 3000; r++) {
                long s = regs.get(r)[0];
                long e = regs.get(r)[1];
                for (long off = s; off < e && ptr.size() < 3000; off += CHUNK) {
                    int len = (int) Math.min(CHUNK + 16, e - off);
                    int n = 0;
                    try {
                        mem.seek(off);
                        n = mem.read(buf, 0, len);
                    } catch (Throwable ex) {
                        n = 0;
                    }
                    for (int i = 0; i + pw <= n; i++) {
                        if (buf[i] != nl[0]) { continue; }
                        boolean ok = true;
                        for (int k = 1; k < pw; k++) {
                            if (buf[i + k] != nl[k]) { ok = false; break; }
                        }
                        if (!ok) { continue; }
                        long v = (long) read(buf, i, pt);
                        if (pt == INT) {
                            v = v & 0xFFFFFFFFL;
                        }
                        if (v >= target - range && v <= target + range) {
                            ptr.add(new long[]{off + i, v});
                            ptrOff.add(target - v);
                        }
                    }
                }
            }
        } catch (Throwable t) {
        }
        return ptr.size();
    }


    public static double[] frozenRange(int i) {
        synchronized (Mem.class) {
            if (i < 0 || i >= FZ.size()) {
                return null;
            }
            Object[] r = FZ.get(i);
            int md = r.length > 3 && r[3] != null ? ((Integer) r[3]).intValue() : 0;
            if (md != 3 || r.length < 6 || r[4] == null || r[5] == null) {
                return null;
            }
            return new double[]{((Double) r[4]).doubleValue(), ((Double) r[5]).doubleValue()};
        }
    }

    public static int frozenMode(int i) {
        synchronized (Mem.class) {
            if (i < 0 || i >= FZ.size()) {
                return 0;
            }
            Object[] r = FZ.get(i);
            if (r.length > 3 && r[3] != null) {
                return ((Integer) r[3]).intValue();
            }
            return 0;
        }
    }

    public static double frozenVal(int i) {
        synchronized (Mem.class) {
            if (i < 0 || i >= FZ.size()) {
                return 0;
            }
            Object o = FZ.get(i)[2];
            return o == null ? 0 : ((Double) o).doubleValue();
        }
    }

    static final ArrayList<Object[]> FZ = new ArrayList<Object[]>();
    static Thread FZT;

    public static volatile boolean strong;
    public static volatile int strongMs = 16;
    public static volatile boolean spread;
    public static volatile long fzFix;
    public static volatile long fzMiss;
    public static volatile long fzTry;

    public static void setStrong(boolean b, int ms) {
        if (ms >= 4 && ms <= 500) { strongMs = ms; }
        strong = b;
        if (FZT != null && FZT.isAlive()) {
            try { FZT.setPriority(b ? Thread.MAX_PRIORITY : Thread.NORM_PRIORITY); } catch (Throwable t) {}
        }
        if (b) { startFz(); }
    }

    public static String strongState() {
        if (!strong) { return "强锁：关"; }
        return "强锁：开 " + strongMs + "ms" + (spread ? " +扩散" : "");
    }

    static void spreadWrite(long p, int t, double want, double old) {
        if (!spread) { return; }
        if (Math.abs(old - want) < 0.0001) { return; }
        int w = size(t);
        if (w < 4) { return; }
        long[] offs = w >= 8 ? new long[]{-8L, 8L, -16L, 16L} : new long[]{-4L, 4L, -8L, 8L};
        for (int i = 0; i < offs.length; i++) {
            long q = p + offs[i];
            if (q <= 0) { continue; }
            try {
                double v = peek(q, t);
                if (Math.abs(v - old) < 0.0001) { write(q, t, want); }
            } catch (Throwable e) {
            }
        }
    }

    public static int frozenCount() {
        synchronized (Mem.class) {
            return FZ.size();
        }
    }

    public static boolean isFrozen(long p) {
        synchronized (Mem.class) {
            for (int i = 0; i < FZ.size(); i++) {
                if (((Long) FZ.get(i)[0]).longValue() == p) { return true; }
            }
            return false;
        }
    }

    public static final int MAX_FZ = 512;

    public static void freeze(long p, int t, double v) {
        synchronized (Mem.class) {
            for (int i = 0; i < FZ.size(); i++) {
                if (((Long) FZ.get(i)[0]).longValue() == p) {
                    FZ.get(i)[2] = Double.valueOf(v);
                    return;
                }
            }
            if (FZ.size() >= MAX_FZ) {
                note = "冻结上限 " + MAX_FZ;
                return;
            }
            doFreeze(p, t, v);
        }
    }

    public static volatile int fzMode = 0;
    public static volatile double fzLo = 1;
    public static volatile double fzHi = 100;

    public static String fzModeName() {
        if (fzMode == 1) {
            return "只往上补";
        }
        if (fzMode == 2) {
            return "只往下压";
        }
        if (fzMode == 3) {
            return "只锁区间 " + fmt(fzLo) + "~" + fmt(fzHi);
        }
        return "硬写";
    }

    static void doFreeze(long p, int t, double v) {
        doFreezeAt(p, t, v, fzMode, fzLo, fzHi);
    }

    static void doFreezeAt(long p, int t, double v, int md, double l0, double h0) {
        synchronized (Mem.class) {
            for (int i = 0; i < FZ.size(); i++) {
                if (((Long) FZ.get(i)[0]).longValue() == p) {
                    Object[] r0 = FZ.get(i);
                    r0[2] = Double.valueOf(v);
                    if (md == 3) {
                        double lo0 = l0;
                        double hi0 = h0;
                        if (lo0 > hi0) {
                            double tmp0 = lo0;
                            lo0 = hi0;
                            hi0 = tmp0;
                        }
                        if (r0.length > 5) {
                            r0[3] = Integer.valueOf(3);
                            r0[4] = Double.valueOf(lo0);
                            r0[5] = Double.valueOf(hi0);
                        } else {
                            FZ.set(i, new Object[]{Long.valueOf(p), Integer.valueOf(t), Double.valueOf(v), Integer.valueOf(3), Double.valueOf(lo0), Double.valueOf(hi0)});
                        }
                    } else if (r0.length > 3) {
                        r0[3] = Integer.valueOf(md);
                    }
                    return;
                }
            }
            if (md == 3) {
                double lo = l0;
                double hi = h0;
                if (lo > hi) {
                    double tmp = lo;
                    lo = hi;
                    hi = tmp;
                }
                FZ.add(new Object[]{Long.valueOf(p), Integer.valueOf(t), Double.valueOf(v), Integer.valueOf(3), Double.valueOf(lo), Double.valueOf(hi)});
            } else {
                FZ.add(new Object[]{Long.valueOf(p), Integer.valueOf(t), Double.valueOf(v), Integer.valueOf(md)});
            }
            startFz();
        }
    }

    public static void unfreeze(long p) {
        synchronized (Mem.class) {
            for (int i = 0; i < FZ.size(); i++) {
                if (((Long) FZ.get(i)[0]).longValue() == p) {
                    FZ.remove(i);
                    return;
                }
            }
        }
    }

    public static int editFreezeAll(double v) {
        int n = addr.size();
        editAll(v);
        int c = 0;
        for (int i = 0; i < n && c < MAX_FZ; i++) {
            doFreeze(addr.get(i).longValue(), typeAt(i), v);
            c++;
        }
        if (n > MAX_FZ) {
            note = "只锁了前 " + MAX_FZ + " 条";
        }
        return c;
    }

    public static int freezeResults() {
        int n = addr.size();
        int c = 0;
        for (int i = 0; i < n && c < MAX_FZ; i++) {
            doFreeze(addr.get(i).longValue(), typeAt(i), vals.get(i));
            c++;
        }
        return c;
    }

    public static void editFreezeRow(int i, double v) {
        if (i < 0 || i >= addr.size()) {
            return;
        }
        write(addr.get(i).longValue(), typeAt(i), v);
        vals.set(i, v);
        freeze(addr.get(i).longValue(), typeAt(i), v);
    }

    public static void unfreezeAll() {
        synchronized (Mem.class) {
            FZ.clear();
        }
    }

    static volatile long wa;
    static volatile int wt;
    static volatile double wlast;
    static volatile boolean won;
    static volatile String wname = "";
    static Thread wth;

    public static void watchStart(long p, int t, String name) {
        watchStop();
        WLOG.clear();
        wa = p;
        wt = t;
        wname = name == null ? "" : name;
        wlast = peek(p, t);
        won = true;
        wth = new Thread(new Runnable() {
            public void run() {
                while (won) {
                    try {
                        Thread.sleep(800);
                    } catch (Throwable x) {
                    }
                    if (!won) {
                        break;
                    }
                    long p2 = wa;
                    int t2 = wt;
                    if (p2 == 0L) {
                        break;
                    }
                    double v = peek(p2, t2);
                    if (Math.abs(v - wlast) > 0.000001) {
                        String msg = (wname.length() > 0 ? wname : ("0x" + Long.toHexString(p2))) + " 变了：" + fmt(wlast) + " → " + fmt(v);
                        WLOG.add(0, hms(System.currentTimeMillis()) + "  " + fmt(wlast) + " → " + fmt(v));
                        while (WLOG.size() > 40) {
                            WLOG.remove(WLOG.size() - 1);
                        }
                        wlast = v;
                        try {
                            Panel.toastUi(msg);
                        } catch (Throwable x) {
                        }
                    }
                }
            }
        }, "tyxy-watch");
        wth.setDaemon(true);
        wth.start();
    }

    public static String watchState() {
        if (!won) {
            return "";
        }
        return (wname.length() > 0 ? wname : ("0x" + Long.toHexString(wa))) + " 当前 " + fmt(wlast);
    }

    public static void watchStop() {
        won = false;
        wth = null;
    }

    static java.io.File fzFile() {
        if (Cfg.DIR == null) {
            return null;
        }
        return wsFile("fzgroups.txt");
    }

    static java.util.LinkedHashMap<String, String> fzMap() {
        java.util.LinkedHashMap<String, String> m = new java.util.LinkedHashMap<String, String>();
        java.io.File f = fzFile();
        if (f == null || !f.isFile()) {
            return m;
        }
        try {
            BufferedReader r = new BufferedReader(new java.io.InputStreamReader(new java.io.FileInputStream(f), "UTF-8"));
            String ln;
            while ((ln = r.readLine()) != null) {
                String x = ln.trim();
                int p = x.indexOf('|');
                if (p <= 0) {
                    continue;
                }
                m.put(x.substring(0, p), x.substring(p + 1));
            }
            r.close();
        } catch (Throwable t) {
        }
        return m;
    }

    static void fzWrite(java.util.LinkedHashMap<String, String> m) {
        java.io.File f = fzFile();
        if (f == null) {
            return;
        }
        try {
            StringBuilder b = new StringBuilder();
            java.util.Iterator<String> it = m.keySet().iterator();
            while (it.hasNext()) {
                String k = it.next();
                b.append(k).append('|').append(m.get(k)).append('\n');
            }
            java.io.OutputStreamWriter w = new java.io.OutputStreamWriter(new java.io.FileOutputStream(f), "UTF-8");
            w.write(b.toString());
            w.flush();
            w.close();
        } catch (Throwable t) {
        }
    }

    public static String fzSaveGroup(String name) {
        if (name == null) {
            return "ERR:名字空";
        }
        String nm = name.trim();
        if (nm.length() == 0) {
            return "ERR:名字空";
        }
        if (nm.indexOf('|') >= 0 || nm.indexOf(';') >= 0) {
            return "ERR:名字里别用竖线和分号";
        }
        StringBuilder sb = new StringBuilder();
        int n = 0;
        synchronized (Mem.class) {
            for (int i = 0; i < FZ.size(); i++) {
                Object[] r = FZ.get(i);
                if (n > 0) {
                    sb.append(';');
                }
                int md0 = r.length > 3 && r[3] != null ? ((Integer) r[3]).intValue() : 0;
                sb.append(((Long) r[0]).longValue()).append(':').append(((Integer) r[1]).intValue()).append(':').append(((Double) r[2]).doubleValue()).append(':').append(md0);
                if (md0 == 3 && r.length > 5 && r[4] != null && r[5] != null) {
                    sb.append(':').append(((Double) r[4]).doubleValue()).append(':').append(((Double) r[5]).doubleValue());
                }
                n++;
            }
        }
        if (n == 0) {
            return "ERR:现在没有冻结的地址";
        }
        java.util.LinkedHashMap<String, String> m = fzMap();
        m.put(nm, sb.toString());
        fzWrite(m);
        return "OK:" + n;
    }

    public static ArrayList<String> fzGroups() {
        ArrayList<String> r = new ArrayList<String>();
        r.addAll(fzMap().keySet());
        return r;
    }

    public static String fzGroupInfo(String name) {
        String b = fzMap().get(name);
        if (b == null) {
            return "";
        }
        int n = b.length() == 0 ? 0 : b.split(";").length;
        return n + " 条";
    }

    public static int fzApplyGroup(String name) {
        String body = fzMap().get(name);
        if (body == null) {
            return -1;
        }
        synchronized (Mem.class) {
            FZ.clear();
        }
        int n = 0;
        String[] ps = body.split(";");
        for (int i = 0; i < ps.length && n < MAX_FZ; i++) {
            String[] q = ps[i].split(":");
            if (q.length < 3) {
                continue;
            }
            try {
                long p = Long.parseLong(q[0]);
                int t = Integer.parseInt(q[1]);
                double v = Double.parseDouble(q[2]);
                if (p == 0L) {
                    continue;
                }
                int md1 = 0;
                if (q.length > 3) {
                    try {
                        md1 = Integer.parseInt(q[3].trim());
                    } catch (Throwable t9) {
                        md1 = 0;
                    }
                }
                double lo1 = fzLo;
                double hi1 = fzHi;
                if (q.length > 5) {
                    try {
                        lo1 = Double.parseDouble(q[4]);
                        hi1 = Double.parseDouble(q[5]);
                    } catch (Throwable t8) {
                    }
                }
                doFreezeAt(p, t, v, md1, lo1, hi1);
                n++;
            } catch (Throwable e) {
            }
        }
        if (n > 0) {
            startFz();
        }
        return n;
    }

    public static boolean fzDelGroup(String name) {
        java.util.LinkedHashMap<String, String> m = fzMap();
        if (m.remove(name) == null) {
            return false;
        }
        fzWrite(m);
        return true;
    }

    static int fzGap(int cnt) {
        if (!strong) {
            int g = cnt > 256 ? 180 : 120;
            return Cfg.low ? g * 3 : g;
        }
        int base = strongMs;
        if (spread) { base = base * 2; }
        if (cnt > 256) {
            return base * 3;
        }
        if (cnt > 96) {
            return base * 2;
        }
        return base;
    }

    static synchronized void startFz() {
        if (FZT != null && FZT.isAlive()) {
            return;
        }
        FZT = new Thread(new Runnable() {
            public void run() {
                int idle = 0;
                while (true) {
                    int cnt;
                    synchronized (Mem.class) {
                        cnt = FZ.size();
                    }
                    boolean st = strong;
                    try {
                        Thread.sleep(fzGap(cnt));
                    } catch (Throwable t) {
                    }
                    Object[] snap;
                    synchronized (Mem.class) {
                        if (FZ.isEmpty()) {
                            snap = null;
                        } else {
                            snap = FZ.toArray();
                        }
                    }
                    if (snap == null) {
                        idle++;
                        if (idle > 240) {
                            return;
                        }
                        continue;
                    }
                    idle = 0;
                    for (int i = 0; i < snap.length; i++) {
                        try {
                            Object[] r = (Object[]) snap[i];
                            long pp = ((Long) r[0]).longValue();
                            int tt = ((Integer) r[1]).intValue();
                            double wv = ((Double) r[2]).doubleValue();
                            int md = r.length > 3 && r[3] != null ? ((Integer) r[3]).intValue() : 0;
                            if (md != 0) {
                                fzTry++;
                                double cur2 = peek(pp, tt);
                                if (md == 1 && cur2 >= wv - 0.0001) {
                                    continue;
                                }
                                if (md == 2 && cur2 <= wv + 0.0001) {
                                    continue;
                                }
                                if (md == 3) {
                                    double lo = r.length > 4 && r[4] != null ? ((Double) r[4]).doubleValue() : -1e300;
                                    double hi = r.length > 5 && r[5] != null ? ((Double) r[5]).doubleValue() : 1e300;
                                    double nv2;
                                    if (cur2 < lo - 0.0001) {
                                        nv2 = lo;
                                    } else if (cur2 > hi + 0.0001) {
                                        nv2 = hi;
                                    } else {
                                        continue;
                                    }
                                    if (write(pp, tt, nv2)) {
                                        fzFix++;
                                    } else {
                                        fzMiss++;
                                    }
                                    continue;
                                }
                                if (write(pp, tt, wv)) {
                                    fzFix++;
                                } else {
                                    fzMiss++;
                                }
                                continue;
                            }
                            if (!st) {
                                write(pp, tt, wv);
                                continue;
                            }
                            fzTry++;
                            double cur = peek(pp, tt);
                            if (Math.abs(cur - wv) < 0.0001) {
                                continue;
                            }
                            if (write(pp, tt, wv)) {
                                fzFix++;
                            } else {
                                fzMiss++;
                            }
                            spreadWrite(pp, tt, wv, cur);
                        } catch (Throwable t) {
                        }
                    }
                }
            }
        }, "tyxy-freeze");
        FZT.setDaemon(true);
        try { FZT.setPriority(strong ? Thread.MAX_PRIORITY : Thread.NORM_PRIORITY); } catch (Throwable t) {}
        FZT.start();
    }

    public static void put(long p, int t, double v) {
        synchronized (Mem.class) {
            int i = indexOf(p);
            if (i >= 0) {
                if (i < vals.size()) { vals.set(i, v); }
                return;
            }
            addr.add(Long.valueOf(p));
            vals.add(Double.valueOf(v));
            typs.add(Integer.valueOf(t));
            IDX = null;
        }
    }

    public static int aob(final String pattern) {
        if (state == RUN) {
            note = "上一次扫描还在跑（" + progress + "%），先按停止";
            return 0;
        }
        cancel = false;
        strMode = false;
        state = RUN;
        progress = 0;
        note = "特征码扫描";
        addr.clear();
        vals.clear();
        typs.clear();
        try {
            String[] ps = pattern.trim().split("\\s+");
            int n = ps.length;
            byte[] nd = new byte[n];
            boolean[] wild = new boolean[n];
            for (int i = 0; i < n; i++) {
                String x = ps[i];
                if ("??".equals(x) || "?".equals(x) || "**".equals(x)) {
                    wild[i] = true;
                } else {
                    nd[i] = (byte) Integer.parseInt(x.replace("0x", ""), 16);
                }
            }
            load();
            open();
            byte[] buf = new byte[CHUNK + 64];
            long total = regionBytes();
            long done = 0;
            for (int r = 0; r < regs.size() && !cancel; r++) {
                long s = regs.get(r)[0];
                long e = regs.get(r)[1];
                for (long off = s; off < e && !cancel; off += CHUNK) {
                    int len = (int) Math.min(CHUNK + 32, e - off);
                    int got = 0;
                    try {
                        mem.seek(off);
                        got = mem.read(buf, 0, len);
                    } catch (Throwable ex) {
                        got = 0;
                    }
                    for (int i = 0; i + n <= got && addr.size() < MAX_HIT; i++) {
                        boolean ok = true;
                        for (int k = 0; k < n; k++) {
                            if (!wild[k] && buf[i + k] != nd[k]) { ok = false; break; }
                        }
                        if (ok) {
                            addr.add(off + i);
                            vals.add(0.0);
                            typs.add(BYTE);
                        }
                    }
                    done += len;
                    progress = (int) (done * 100 / Math.max(1, total));
                }
            }
            note = cancel ? "已停止" : ("特征码命中 " + addr.size());
            state = cancel ? STOP : DONE;
        } catch (Throwable t) {
            note = "特征码失败 " + t.getMessage();
            state = FAIL;
        } finally {
            close();
        }
        progress = 100;
        return addr.size();
    }




    public static int strSearchMulti(final String[] words, final boolean wide) {
        if (state == RUN) {
            note = "上一次扫描还在跑，先按停止";
            return 0;
        }
        if (words == null || words.length == 0) {
            return 0;
        }
        cancel = false;
        state = RUN;
        strMode = true;
        strWide = wide;
        progress = 0;
        note = (wide ? "UTF-16" : "UTF-8") + " 多词搜索 " + words.length + " 个";
        addr.clear();
        vals.clear();
        typs.clear();
        try {
            java.util.ArrayList<byte[]> nds = new java.util.ArrayList<byte[]>();
            for (int i = 0; i < words.length; i++) {
                String t = words[i];
                if (t == null || t.length() == 0) {
                    continue;
                }
                byte[] nd;
                if (wide) {
                    nd = new byte[t.length() * 2];
                    for (int k = 0; k < t.length(); k++) {
                        nd[k * 2] = (byte) t.charAt(k);
                        nd[k * 2 + 1] = (byte) (t.charAt(k) >> 8);
                    }
                } else {
                    nd = t.getBytes("UTF-8");
                }
                nds.add(nd);
            }
            if (nds.isEmpty()) {
                state = DONE;
                return 0;
            }
            load();
            open();
            byte[] buf = new byte[CHUNK + 64];
            long total = regionBytes();
            long done = 0;
            for (int r = 0; r < regs.size() && !cancel; r++) {
                long s0 = regs.get(r)[0];
                long e0 = regs.get(r)[1];
                for (long off = s0; off < e0 && !cancel; off += CHUNK) {
                    int len = (int) Math.min(CHUNK + 32, e0 - off);
                    int got = 0;
                    try {
                        mem.seek(off);
                        got = mem.read(buf, 0, len);
                    } catch (Throwable ex) {
                        got = 0;
                    }
                    for (int i = 0; i + 2 <= got && addr.size() < MAX_HIT; i++) {
                        byte b0 = buf[i];
                        for (int k = 0; k < nds.size(); k++) {
                            byte[] nd = nds.get(k);
                            if (nd[0] != b0 || i + nd.length > got) {
                                continue;
                            }
                            boolean ok = true;
                            for (int m = 1; m < nd.length; m++) {
                                if (buf[i + m] != nd[m]) {
                                    ok = false;
                                    break;
                                }
                            }
                            if (ok) {
                                addr.add(off + i);
                                vals.add(k);
                                typs.add(BYTE);
                                break;
                            }
                        }
                    }
                    done += len;
                    progress = (int) (done * 100 / Math.max(1, total));
                }
            }
            note = cancel ? "已停止" : ("多词命中 " + addr.size());
            state = cancel ? STOP : DONE;
        } catch (Throwable t) {
            note = "多词搜索失败 " + t.getMessage();
            state = FAIL;
        }
        return addr.size();
    }

    public static String probeRead() {
        try {
            load();
            if (regs.isEmpty()) {
                return "maps 为空（" + (mapsVia.length() > 0 ? mapsVia : "两条路都读不到") + "）";
            }
            long a = regs.get(0)[0];
            byte[] b = new byte[8];
            if (Native.ok) {
                int n0 = Native.readMem(a, b, 0, 8);
                if (n0 > 0) {
                    return "OK " + n0 + " 字节（原生）";
                }
            }
            synchronized (IOL) {
                open();
                if (mem == null) {
                    return "proc 通道打不开 · " + chanErr;
                }
                mem.seek(a);
                int n = mem.read(b, 0, 8);
                if (n <= 0) {
                    return "读 0 字节";
                }
                return "OK " + n + " 字节（proc）";
            }
        } catch (Throwable t) {
            return "异常 " + t.getMessage();
        }
    }

    public static String selfTest() {
        try {
            load();
            if (regs.isEmpty()) {
                return "读不到内存映射，没法自检";
            }
            int n = regs.size();
            int tried = 0;
            for (int qi = 0; qi < n && tried < 60; qi++) {
                long s0;
                long e0;
                String nm;
                synchronized (Mem.class) {
                    if (qi >= regs.size()) {
                        break;
                    }
                    long[] r = regs.get(qi);
                    s0 = r[0];
                    e0 = r[1];
                    nm = regNameAt(qi);
                }
                if (e0 - s0 < 65536) {
                    continue;
                }
                if (nm.indexOf("/dev/") >= 0 || nm.indexOf("[v") >= 0) {
                    continue;
                }
                long a = (s0 + (e0 - s0) / 2) & ~3L;
                tried++;
                byte[] b = new byte[4];
                if (Native.ok) {
                    if (Native.readMem(a, b, 0, 4) != 4) {
                        continue;
                    }
                    try {
                        Native.protect(a & ~4095L, 4096);
                    } catch (Throwable ep) {
                    }
                    if (!Native.writeMemAll(a, b)) {
                        return "原生能读不能写 · 0x" + Long.toHexString(a) + "（" + nm + "）";
                    }
                    byte[] c = new byte[4];
                    if (Native.readMem(a, c, 0, 4) == 4 && c[0] == b[0] && c[1] == b[1] && c[2] == b[2] && c[3] == b[3]) {
                        return "可读可写（原生）· 0x" + Long.toHexString(a) + " 写回原值比对一致 · " + nm;
                    }
                    return "原生能写但读回不一致 · 0x" + Long.toHexString(a);
                }
                boolean okr = false;
                synchronized (IOL) {
                    open();
                    if (mem == null) {
                        return "proc 通道打不开，也没有原生通道";
                    }
                    mem.seek(a);
                    okr = mem.read(b, 0, 4) == 4;
                }
                if (!okr) {
                    continue;
                }
                if (!writeBytes(a, b)) {
                    continue;
                }
                byte[] c2 = new byte[4];
                synchronized (IOL) {
                    if (mem == null) {
                        return "proc 通道中途断了";
                    }
                    mem.seek(a);
                    if (mem.read(c2, 0, 4) != 4) {
                        continue;
                    }
                }
                boolean same = c2[0] == b[0] && c2[1] == b[1] && c2[2] == b[2] && c2[3] == b[3];
                return same ? "可读可写（proc）· 0x" + Long.toHexString(a) + " 写回原值比对一致" : "能写但读回不一致 · 0x" + Long.toHexString(a);
            }
            return "试了 " + tried + " 段都不行，可能整段只读或被拦";
        } catch (Throwable t) {
            return "自检失败 " + t.getMessage();
        }
    }

    public static String strAt(long p, boolean wide, int max) {
        try {
            if (max <= 0) {
                return "";
            }
            byte[] b = new byte[max];
            int n = 0;
            synchronized (IOL) {
                try {
                    if (Native.ok) {
                        n = Native.readMem(p, b, 0, max);
                    } else {
                        open();
                        mem.seek(p);
                        n = mem.read(b, 0, max);
                    }
                } catch (Throwable t) {
                    n = 0;
                }
            }
            if (n <= 0) {
                return "";
            }
            if (wide) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i + 1 < n; i += 2) {
                    int c = (b[i] & 0xFF) | ((b[i + 1] & 0xFF) << 8);
                    if (c == 0) {
                        break;
                    }
                    sb.append((char) c);
                }
                return sb.toString();
            }
            int k = 0;
            while (k < n && b[k] != 0) {
                k++;
            }
            return new String(b, 0, k, "UTF-8");
        } catch (Throwable t) {
            return "";
        }
    }

    public static int writeStr(long p, String s, boolean wide, int cap) {
        try {
            if (s == null) {
                return -1;
            }
            byte[] b;
            if (wide) {
                int m = Math.min(s.length(), cap / 2);
                b = new byte[m * 2];
                for (int i = 0; i < m; i++) {
                    char c = s.charAt(i);
                    b[i * 2] = (byte) c;
                    b[i * 2 + 1] = (byte) (c >> 8);
                }
            } else {
                byte[] raw = s.getBytes("UTF-8");
                int m = Math.min(raw.length, Math.max(0, cap - 1));
                b = new byte[m];
                System.arraycopy(raw, 0, b, 0, m);
            }
            return writeBytes(p, b) ? 0 : -2;
        } catch (Throwable t) {
            return -2;
        }
    }

    public static java.util.ArrayList<long[]> nearby(long p, int radius, int t) {
        java.util.ArrayList<long[]> r = new java.util.ArrayList<long[]>();
        try {
            int sz = size(t);
            if (sz <= 0 || radius <= 0) {
                return r;
            }
            long s = p - radius;
            long e = p + radius;
            if (s < 0) {
                s = 0;
            }
            for (long a = s; a + sz <= e; a += sz) {
                double v = peek(a, t);
                if (v != v) {
                    continue;
                }
                if (v == 0) {
                    continue;
                }
                if (t == FLOAT || t == DOUBLE) {
                    if (v > 1e7 || v < -1e7) {
                        continue;
                    }
                }
                r.add(new long[]{a, Double.doubleToRawLongBits(v)});
            }
        } catch (Throwable t2) {
        }
        return r;
    }

    public static int strSearch(final String text, final boolean wide) {
        if (state == RUN) {
            note = "上一次扫描还在跑（" + progress + "%），先按停止";
            return 0;
        }
        if (text == null || text.length() == 0) {
            return 0;
        }
        cancel = false;
        state = RUN;
        strMode = true;
        strWide = wide;
        progress = 0;
        note = wide ? "UTF-16 字符串搜索" : "UTF-8 字符串搜索";
        addr.clear();
        vals.clear();
        typs.clear();
        try {
            byte[] nd;
            if (wide) {
                nd = new byte[text.length() * 2];
                for (int i = 0; i < text.length(); i++) {
                    nd[i * 2] = (byte) text.charAt(i);
                    nd[i * 2 + 1] = (byte) (text.charAt(i) >> 8);
                }
            } else {
                nd = text.getBytes("UTF-8");
            }
            int n = nd.length;
            load();
            open();
            byte[] buf = new byte[CHUNK + 64];
            long total = regionBytes();
            long done = 0;
            for (int r = 0; r < regs.size() && !cancel; r++) {
                long s = regs.get(r)[0];
                long e = regs.get(r)[1];
                for (long off = s; off < e && !cancel; off += CHUNK) {
                    int len = (int) Math.min(CHUNK + 32, e - off);
                    int got = 0;
                    try {
                        mem.seek(off);
                        got = mem.read(buf, 0, len);
                    } catch (Throwable ex) {
                        got = 0;
                    }
                    for (int i = 0; i + n <= got && addr.size() < MAX_HIT; i++) {
                        boolean ok = true;
                        for (int k = 0; k < n; k++) {
                            if (buf[i + k] != nd[k]) { ok = false; break; }
                        }
                        if (ok) {
                            addr.add(off + i);
                            vals.add(0.0);
                            typs.add(BYTE);
                        }
                    }
                    done += len;
                    progress = (int) (done * 100 / Math.max(1, total));
                }
            }
            note = cancel ? "已停止" : ("字符串命中 " + addr.size());
            state = cancel ? STOP : DONE;
        } catch (Throwable t) {
            note = "字符串搜索失败 " + t.getMessage();
            state = FAIL;
        } finally {
            close();
        }
        progress = 100;
        return addr.size();
    }

    public static int groupSearch(int t, double[] vs, int gap) {
        if (state == RUN || vs == null || vs.length == 0) { return 0; }
        start(t, vs[0], 0, 0, false);
        int guard = 0;
        while (state == RUN && guard < 600) {
            try { Thread.sleep(50); } catch (Throwable e) { }
            guard++;
        }
        ArrayList<Long> na = new ArrayList<Long>();
        Doubles nv = new Doubles();
        Ints nt = new Ints();
        try {
            open();
            for (int i = 0; i < addr.size(); i++) {
                long p = addr.get(i);
                boolean ok = true;
                for (int k = 1; k < vs.length; k++) {
                    double x = peek(p + (long) gap * k, t);
                    if (Math.abs(x - vs[k]) > 0.011) { ok = false; break; }
                }
                if (ok) {
                    na.add(p);
                    nv.add(vs[0]);
                    nt.add(t);
                }
            }
        } catch (Throwable e) {
        }
        addr.clear();
        vals.clear();
        typs.clear();
        addr.addAll(na);
        vals.addAll(nv);
        typs.addAll(nt);
        note = "组搜索剩 " + addr.size();
        state = DONE;
        return addr.size();
    }

    public static int vecSearch(double x0, double x1, double y0, double y1, double z0, double z1) {
        if (state == RUN) { return 0; }
        cancel = false;
        strMode = false;
        state = RUN;
        progress = 0;
        note = "坐标搜索";
        addr.clear();
        vals.clear();
        typs.clear();
        try {
            load();
            open();
            byte[] buf = new byte[CHUNK + 64];
            long total = regionBytes();
            long done = 0;
            for (int r = 0; r < regs.size() && !cancel; r++) {
                long s = regs.get(r)[0];
                long e = regs.get(r)[1];
                for (long off = s; off < e && !cancel; off += CHUNK) {
                    int len = (int) Math.min(CHUNK + 32, e - off);
                    int got = 0;
                    try {
                        mem.seek(off);
                        got = mem.read(buf, 0, len);
                    } catch (Throwable ex) {
                        got = 0;
                    }
                    for (int i = 0; i + 12 <= got && addr.size() < 20000; i += 4) {
                        double x = read(buf, i, FLOAT);
                        double y = read(buf, i + 4, FLOAT);
                        double z = read(buf, i + 8, FLOAT);
                        if (x >= x0 && x <= x1 && y >= y0 && y <= y1 && z >= z0 && z <= z1) {
                            addr.add(off + i);
                            vals.add(x);
                            typs.add(FLOAT);
                        }
                    }
                    done += len;
                    progress = (int) (done * 100 / Math.max(1, total));
                }
            }
            note = cancel ? "已停止" : ("坐标候选 " + addr.size());
            state = cancel ? STOP : DONE;
        } catch (Throwable t) {
            note = "坐标搜索失败 " + t.getMessage();
            state = FAIL;
        } finally {
            close();
        }
        progress = 100;
        return addr.size();
    }

    public static byte[] readBytes(long p, int len) {
        try {
            open();
            byte[] b = new byte[len];
            mem.seek(p);
            int n = mem.read(b, 0, len);
            if (n <= 0) {
                return null;
            }
            if (n < len) {
                byte[] c = new byte[n];
                System.arraycopy(b, 0, c, 0, n);
                return c;
            }
            return b;
        } catch (Throwable t) {
            return null;
        }
    }

    public static String hexDump(long p, int rows) {
        try {
            long base = p & ~15L;
            int n = rows * 16;
            byte[] b = new byte[n];
            int got = 0;
            if (Native.ok) {
                int g0 = Native.readMem(base, b, 0, n);
                if (g0 > 0) {
                    got = g0;
                }
            }
            if (got <= 0) {
                synchronized (IOL) {
                    open();
                    mem.seek(base);
                    while (got < n) {
                        int r = mem.read(b, got, n - got);
                        if (r <= 0) { break; }
                        got += r;
                    }
                }
            }
            p = base;
            StringBuilder out = new StringBuilder();
            char[] asc = new char[16];
            for (int r = 0; r < rows; r++) {
                int off0 = r * 16;
                if (off0 >= got) { break; }
                out.append(String.format("%08X  ", p + off0));
                for (int i = 0; i < 16; i++) {
                    if (off0 + i < got) {
                        int v = b[off0 + i] & 0xFF;
                        out.append(String.format("%02X ", v));
                        asc[i] = (v >= 32 && v < 127) ? (char) v : '.';
                    } else {
                        out.append("   ");
                        asc[i] = ' ';
                    }
                }
                out.append(" ");
                out.append(asc);
                out.append('\n');
            }
            return out.toString();
        } catch (Throwable t) {
            return "读不了 " + t.getMessage();
        }
    }

    public static boolean writeBytes(long p, byte[] b) {
        if (b == null || b.length == 0) {
            return false;
        }
        synchronized (IOL) {
            try {
                open();
                if (mem != null && !ro) {
                    mem.seek(p);
                    mem.write(b);
                    return true;
                }
            } catch (Throwable t) {
            }
            if (Native.ok) {
                try {
                    Native.protect(p & ~4095L, 4096);
                } catch (Throwable ep) {
                }
                if (Native.writeMemAll(p, b)) {
                    return true;
                }
            }
            if (mem != null) {
                try {
                    mem.seek(p);
                    mem.write(b);
                    return true;
                } catch (Throwable t2) {
                    return false;
                }
            }
            return false;
        }
    }

    public static String fmt(double v) {
        if (Math.abs(v - Math.rint(v)) < 0.0001) {
            return String.valueOf((long) Math.rint(v));
        }
        return String.valueOf(Math.round(v * 1000) / 1000.0);
    }

    public static int batch(int from, int to, int op, double v) {
        load();
        int n = 0;
        int nAll = addr.size();
        int end = to > nAll ? nAll : to;
        int start = from < 0 ? 0 : from;
        int total = end - start;
        for (int i = start; i < end; i++) {
            if (batchStop) {
                note = "批量写已停（" + n + "/" + total + "）";
                return n;
            }
            long p = addrAt(i);
            int t = typeAt(i);
            double cur = peek(p, t);
            double nv = op == 0 ? v : (op == 1 ? cur + v : cur - v);
            if (writeSafe(p, t, nv)) {
                n++;
            }
            if (((i - start) & 31) == 0) {
                note = "批量写 " + (i - start + 1) + "/" + total;
            }
        }
        note = "批量写完 " + n + "/" + total;
        return n;
    }
public static java.io.File snapWorkFile() {
        return new java.io.File(Cfg.DIR, "snapwork.txt");
    }

    public static int snapSaveWork() {
        int n = snapN;
        if (n > 200000) {
            n = 200000;
        }
        java.io.BufferedWriter w = null;
        try {
            w = new java.io.BufferedWriter(new java.io.OutputStreamWriter(new java.io.FileOutputStream(snapWorkFile()), "UTF-8"));
            w.write("#v1 " + type + " " + System.currentTimeMillis() + " " + n + " " + snapN);
            w.write("\n");
            for (int i = 0; i < n; i++) {
                w.write(Long.toHexString(snapA[i]));
                w.write(' ');
                w.write(Integer.toString(snapV[i]));
                w.write('\n');
            }
            w.flush();
            return n;
        } catch (Throwable t) {
            return -1;
        } finally {
            try {
                if (w != null) {
                    w.close();
                }
            } catch (Throwable t2) {
            }
        }
    }

    public static int snapLoadWork() {
        java.io.BufferedReader r = null;
        try {
            java.io.File f = snapWorkFile();
            if (!f.exists() || f.length() == 0) {
                return -1;
            }
            r = new java.io.BufferedReader(new java.io.InputStreamReader(new java.io.FileInputStream(f), "UTF-8"));
            String h = r.readLine();
            if (h == null || !h.startsWith("#v1 ")) {
                return -1;
            }
            String[] p = h.split(" ");
            if (p.length < 5) {
                return -1;
            }
            type = Integer.parseInt(p[1]);
            snapAt = Long.parseLong(p[2]);
            int n = Integer.parseInt(p[3]);
            long[] na = new long[n + 16];
            int[] nv = new int[n + 16];
            int c = 0;
            String line;
            while ((line = r.readLine()) != null && c < n) {
                int sp = line.indexOf(' ');
                if (sp <= 0) {
                    continue;
                }
                na[c] = Long.parseLong(line.substring(0, sp), 16);
                nv[c] = Integer.parseInt(line.substring(sp + 1));
                c++;
            }
            snapA = na;
            snapV = nv;
            snapN = c;
            note = "恢复线索 " + c + " 条";
            return c;
        } catch (Throwable t) {
            return -1;
        } finally {
            try {
                if (r != null) {
                    r.close();
                }
            } catch (Throwable t2) {
            }
        }
    }

    public static String snapWorkInfo() {
        try {
            java.io.File f = snapWorkFile();
            if (!f.exists() || f.length() == 0) {
                return "";
            }
            java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(new java.io.FileInputStream(f), "UTF-8"));
            String h = r.readLine();
            r.close();
            if (h == null || !h.startsWith("#v1 ")) {
                return "";
            }
            String[] p = h.split(" ");
            if (p.length < 5) {
                return "";
            }
            int t = Integer.parseInt(p[1]);
            long at = Long.parseLong(p[2]);
            int n = Integer.parseInt(p[3]);
            long mins = (System.currentTimeMillis() - at) / 60000L;
            String when = mins < 1 ? "刚刚" : (mins < 60 ? (mins + " 分钟前") : (mins / 60 + " 小时前"));
            return n + " 条 · " + name(t) + " · " + when;
        } catch (Throwable t) {
            return "";
        }
    }
}
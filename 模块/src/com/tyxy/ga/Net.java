package com.tyxy.ga;

import android.app.Activity;
import android.content.Context;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.ref.WeakReference;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import java.util.Random;

import org.json.JSONObject;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;

public class Net {

    public static volatile boolean outOn = true;
    public static volatile boolean inOn = true;
    public static volatile long dropped;
    public static volatile long bytesOut;
    public static volatile long bytesIn;
    public static volatile int conns;
    public static volatile boolean weak;
    public static volatile int delay;
    public static volatile int jitter;
    public static volatile double loss;
    public static volatile int rateKb;
    public static volatile double dup;
    public static volatile boolean capOn = true;
    public static volatile boolean tlsOn;
    public static volatile boolean installed;

    public static final int MAX_LOG = 300;
    public static volatile int snapMax = 1024;

    static int snapLen(int len) {
        int m = snapMax;
        if (m < 256) { m = 256; }
        if (m > 32768) { m = 32768; }
        return len > m ? m : len;
    }
    public static boolean udpOn = true;
    public static int frame = 0;
    static final java.util.HashMap<Object, byte[]> PEND = new java.util.HashMap<Object, byte[]>();
    static final int PEND_MAX = 64;
    static Hit lastSent;
    public static final ArrayList<Hit> HITS = new ArrayList<Hit>();
    public static final ArrayList<String> DNS = new ArrayList<String>();
    public static final ArrayList<R> RULE = new ArrayList<R>();
    public static final java.util.LinkedHashMap<String, String> BOOK = new java.util.LinkedHashMap<String, String>();
    static final int BOOK_MAX = 50;

    public static class R {
        public String dir = "out";
        public String kind = "text";
        public String from = "";
        public String to = "";
        public String target = "*";
        public boolean on = true;
        public int hits;
    }

    static WeakReference<OutputStream> lastOut;
    static Random rnd = new Random();

    public static class Hit {
        public String dir = "";
        public String host = "";
        public int port;
        public int len;
        public String hex = "";
        public String text = "";
        public long t;
        public String extra = "";
    }

    static class Drop extends IOException {
    }

    public static void install() {
        if (installed) {
            return;
        }
        installed = true;
        try {
            XposedHelpers.findAndHookMethod(java.net.Socket.class, "getOutputStream", new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam p) {
                    Object r = p.getResult();
                    if (r instanceof OutputStream && !(r instanceof Out)) {
                        lastOut = new WeakReference<OutputStream>((OutputStream) r);
                        p.setResult(new Out((OutputStream) r, p.thisObject));
                    }
                }
            });
        } catch (Throwable t) {
        }
        try {
            XposedHelpers.findAndHookMethod(java.net.Socket.class, "getInputStream", new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam p) {
                    Object r = p.getResult();
                    if (r instanceof InputStream && !(r instanceof In)) {
                        p.setResult(new In((InputStream) r, p.thisObject));
                    }
                }
            });
        } catch (Throwable t) {
        }
        try {
            de.robv.android.xposed.XposedBridge.hookAllConstructors(java.net.Socket.class, new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam p) {
                    conns++;
                }
            });
        } catch (Throwable t) {
        }
        try {
            XposedHelpers.findAndHookMethod(java.net.InetAddress.class, "getAllByName", String.class, new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam p) {
                    if (!capOn) {
                        return;
                    }
                    String h = String.valueOf(p.args[0]);
                    synchronized (DNS) {
                        DNS.add(h);
                        if (DNS.size() > 200) {
                            DNS.remove(0);
                        }
                    }
                }
            });
        } catch (Throwable t) {
        }
        try {
            XC_MethodHook ck = new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam p) {
                    if (!tlsOn || !capOn) {
                        return;
                    }
                    try {
                        int mode = XposedHelpers.getIntField(p.thisObject, "opmode");
                        byte[] d = null;
                        if (mode == 1 && p.args.length > 0 && p.args[0] instanceof byte[]) {
                            d = (byte[]) p.args[0];
                        } else if (mode == 2 && p.getResult() instanceof byte[]) {
                            d = (byte[]) p.getResult();
                        }
                        if (d != null && d.length > 0 && d.length <= 32768) {
                            hit(mode == 1 ? "T↑" : "T↓", null, d.length, d, 0);
                        }
                    } catch (Throwable t) {
                    }
                }
            };
            try {
                XposedHelpers.findAndHookMethod(javax.crypto.Cipher.class, "doFinal", byte[].class, ck);
            } catch (Throwable t) {
            }
            try {
                XposedHelpers.findAndHookMethod(javax.crypto.Cipher.class, "doFinal", byte[].class, int.class, int.class, ck);
            } catch (Throwable t) {
            }
            try {
                XposedHelpers.findAndHookMethod(javax.crypto.Cipher.class, "update", byte[].class, ck);
            } catch (Throwable t) {
            }
        } catch (Throwable t) {
        }
        try {
            XposedHelpers.findAndHookMethod(java.net.DatagramSocket.class, "send", java.net.DatagramPacket.class, new XC_MethodHook() {
                protected void beforeHookedMethod(MethodHookParam p) throws Throwable {
                    if (!udpOn) {
                        return;
                    }
                    try {
                        java.net.DatagramPacket pk = (java.net.DatagramPacket) p.args[0];
                        if (pk == null) {
                            return;
                        }
                        int len = pk.getLength();
                        byte[] d = pk.getData();
                        int off = pk.getOffset();
                        if (outOn && weak) {
                            shape(len, true);
                        }
                        if (outOn) {
                            bytesOut += len;
                            udpHit("UDP↑", pk, len, d, off);
                        }
                    } catch (Drop dr) {
                        dropped++;
                        p.setResult(null);
                    } catch (Throwable t) {
                    }
                }
            });
        } catch (Throwable t) {
        }
        try {
            XposedHelpers.findAndHookMethod(java.net.DatagramSocket.class, "receive", java.net.DatagramPacket.class, new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam p) {
                    if (!udpOn) {
                        return;
                    }
                    try {
                        java.net.DatagramPacket pk = (java.net.DatagramPacket) p.args[0];
                        if (pk == null) {
                            return;
                        }
                        int len = pk.getLength();
                        bytesIn += len;
                        if (inOn) {
                            udpHit("UDP↓", pk, len, pk.getData(), pk.getOffset());
                        }
                    } catch (Throwable t) {
                    }
                }
            });
        } catch (Throwable t) {
        }
        try {
            de.robv.android.xposed.XposedBridge.hookAllConstructors(java.net.DatagramSocket.class, new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam p) {
                    conns++;
                }
            });
        } catch (Throwable t) {
        }
        try {
            XposedHelpers.findAndHookMethod(java.nio.channels.SocketChannel.class, "write", java.nio.ByteBuffer.class, new XC_MethodHook() {
                protected void beforeHookedMethod(MethodHookParam p) {
                    if (!outOn) {
                        return;
                    }
                    try {
                        java.nio.ByteBuffer bb = (java.nio.ByteBuffer) p.args[0];
                        java.nio.ByteBuffer d = bb.duplicate();
                        int n = d.remaining();
                        byte[] b = new byte[n];
                        d.get(b);
                        bytesOut += n;
                        hit("↑NIO", p.thisObject, n, b, 0);
                    } catch (Throwable t) {
                    }
                }
            });
        } catch (Throwable t) {
        }
        try {
            XposedHelpers.findAndHookMethod(java.nio.channels.SocketChannel.class, "read", java.nio.ByteBuffer.class, new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam p) {
                    if (!inOn) {
                        return;
                    }
                    try {
                        java.nio.ByteBuffer bb = (java.nio.ByteBuffer) p.args[0];
                        java.nio.ByteBuffer d = bb.duplicate();
                        int pos = d.position();
                        int lim = d.limit();
                        int n = lim - pos;
                        if (n <= 0) {
                            return;
                        }
                        byte[] b = new byte[n];
                        d.position(0);
                        d.limit(lim);
                        d.get(b, pos, n);
                        bytesIn += n;
                        hit("↓NIO", p.thisObject, n, b, pos);
                    } catch (Throwable t) {
                    }
                }
            });
        } catch (Throwable t) {
        }
        try {
            XposedHelpers.findAndHookMethod(java.nio.channels.DatagramChannel.class, "send", java.nio.ByteBuffer.class, java.net.SocketAddress.class, new XC_MethodHook() {
                protected void beforeHookedMethod(MethodHookParam p) {
                    if (!udpOn || !outOn) {
                        return;
                    }
                    try {
                        java.nio.ByteBuffer bb = (java.nio.ByteBuffer) p.args[0];
                        java.nio.ByteBuffer d = bb.duplicate();
                        int n = d.remaining();
                        byte[] b = new byte[n];
                        d.get(b);
                        Hit h = new Hit();
                        h.dir = "UDP↑";
                        java.net.SocketAddress a = (java.net.SocketAddress) p.args[1];
                        h.host = a == null ? "?" : a.toString();
                        h.port = 0;
                        h.len = n;
                        h.hex = hex(b, 0, snapLen(n));
                        h.text = ascii(b, 0, snapLen(n));
                        h.t = System.currentTimeMillis();
                        synchronized (HITS) {
                            HITS.add(h);
                            if (HITS.size() > MAX_LOG) {
                                HITS.remove(0);
                            }
                        }
                    } catch (Throwable t) {
                    }
                }
            });
        } catch (Throwable t) {
        }
        hookSSL("com.android.org.conscrypt.ConscryptEngineSocket");
        hookSSL("com.android.org.conscrypt.OpenSSLSocketImpl");
        hookSSL("org.conscrypt.ConscryptEngineSocket");
        hookSSL("org.conscrypt.OpenSSLSocketImpl");
        Matrix.batch("Net", new String[]{
                "Socket#getOutputStream", "Socket#getInputStream",
                "InetAddress#getAllByName",
                "Cipher#doFinal", "Cipher#update",
                "DatagramSocket#send", "DatagramSocket#receive",
                "SocketChannel#read", "SocketChannel#write",
                "DatagramChannel#send"
        }, true);
    }

    static void hookSSL(String cn) {
        try {
            Class<?> c = Class.forName(cn, false, HookKit.cl);
            XposedHelpers.findAndHookMethod(c, "getInputStream", new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam p) {
                    Object r = p.getResult();
                    if (r instanceof InputStream && !(r instanceof In)) {
                        p.setResult(new In((InputStream) r, p.thisObject));
                    }
                }
            });
            XposedHelpers.findAndHookMethod(c, "getOutputStream", new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam p) {
                    Object r = p.getResult();
                    if (r instanceof OutputStream && !(r instanceof Out)) {
                        p.setResult(new Out((OutputStream) r, p.thisObject));
                    }
                }
            });
        } catch (Throwable t) {
        }
    }

    static void udpHit(String dir, java.net.DatagramPacket pk, int len, byte[] b, int off) {
        if (!capOn || len <= 0 || len > 65536) {
            return;
        }
        Hit h = new Hit();
        h.dir = dir;
        try {
            h.host = pk.getAddress() == null ? "?" : pk.getAddress().getHostAddress();
        } catch (Throwable t) {
            h.host = "?";
        }
        h.port = pk.getPort();
        h.len = len;
        h.hex = hex(b, off, snapLen(len));
        h.text = ascii(b, off, snapLen(len));
        h.t = System.currentTimeMillis();
        synchronized (HITS) {
            HITS.add(h);
            if (HITS.size() > MAX_LOG) {
                HITS.remove(0);
            }
        }
    }

    public static void setOut(boolean b) {
        outOn = b;
        if (b) {
            dropped = 0;
        }
    }

    public static void setIn(boolean b) {
        inOn = b;
    }

    public static void setWeak(boolean b) {
        weak = b;
    }

    public static void clearLog() {
        synchronized (HITS) {
            HITS.clear();
        }
        synchronized (DNS) {
            DNS.clear();
        }
    }

    public static void clearRules() {
        synchronized (RULE) {
            RULE.clear();
        }
        save(null);
    }

    public static int addRule(String line) {
        R r = parse(line, null);
        if (r == null) {
            return 0;
        }
        synchronized (RULE) {
            RULE.add(r);
        }
        save(null);
        return 1;
    }

    public static R parse(String line, String[] bad) {
        String s = line == null ? "" : line.trim();
        if (s.length() == 0 || s.startsWith("#")) {
            if (bad != null) {
                bad[0] = "空行";
            }
            return null;
        }
        R r = new R();
        if (s.startsWith("off ")) {
            r.on = false;
            s = s.substring(4).trim();
        } else if (s.startsWith("- ")) {
            r.on = false;
            s = s.substring(2).trim();
        }
        int at = s.lastIndexOf('@');
        if (at > 0) {
            String tg = s.substring(at + 1).trim();
            if (tg.length() > 0) {
                r.target = tg;
            }
            s = s.substring(0, at).trim();
        }
        String[] p = s.split("\\s+");
        if (p.length < 3) {
            if (bad != null) {
                bad[0] = "至少要有 方向 类型 内容=>内容";
            }
            return null;
        }
        String dir = p[0].toLowerCase(Locale.US);
        if (!dir.equals("out") && !dir.equals("in")) {
            if (bad != null) {
                bad[0] = "方向只能是 out 或 in";
            }
            return null;
        }
        String kind = p[1].toLowerCase(Locale.US);
        if (!kind.equals("hex") && !kind.equals("text") && !kind.equals("re")) {
            if (bad != null) {
                bad[0] = "类型只能是 hex、text 或 re";
            }
            return null;
        }
        StringBuilder rest = new StringBuilder();
        for (int i = 2; i < p.length; i++) {
            if (i > 2) {
                rest.append(' ');
            }
            rest.append(p[i]);
        }
        int k = rest.indexOf("=>");
        if (k < 0) {
            if (bad != null) {
                bad[0] = "缺少 => ";
            }
            return null;
        }
        String f = rest.substring(0, k).trim();
        String t = rest.substring(k + 2).trim();
        if (f.length() == 0) {
            if (bad != null) {
                bad[0] = "原文不能为空";
            }
            return null;
        }
        r.dir = dir;
        r.kind = kind;
        r.from = f;
        r.to = t;
        return r;
    }

    public static int ruleCount() {
        synchronized (RULE) {
            return RULE.size();
        }
    }

    public static int ruleHit(int idx) {
        synchronized (RULE) {
            if (idx < 0 || idx >= RULE.size()) {
                return 0;
            }
            return RULE.get(idx).hits;
        }
    }

    public static int delRule(int idx) {
        synchronized (RULE) {
            if (idx < 0 || idx >= RULE.size()) {
                return 0;
            }
            RULE.remove(idx);
        }
        save(null);
        return 1;
    }

    public static int toggleRule(int idx) {
        int v = 0;
        synchronized (RULE) {
            if (idx < 0 || idx >= RULE.size()) {
                return -1;
            }
            R r = RULE.get(idx);
            r.on = !r.on;
            v = r.on ? 1 : 0;
        }
        save(null);
        return v;
    }

    public static void resetHits() {
        synchronized (RULE) {
            for (int i = 0; i < RULE.size(); i++) {
                RULE.get(i).hits = 0;
            }
        }
    }

    public static String ruleHelp() {
        return "一行一条：out|in  hex|text|re  原文=>替换  @目标；行首加 off 先不生效\n"
                + "目标写 * 全匹配，也能写 *:443、1.2.3.4:80、192.168.*.*:*\n";
    }

    public static String ruleText() {
        StringBuilder b = new StringBuilder();
        synchronized (RULE) {
            for (int i = 0; i < RULE.size(); i++) {
                R r = RULE.get(i);
                if (r == null) {
                    continue;
                }
                if (!r.on) {
                    b.append("off ");
                }
                b.append(r.dir).append(' ').append(r.kind).append(' ').append(r.from).append("=>").append(r.to);
                if (r.target != null && r.target.length() > 0 && !r.target.equals("*")) {
                    b.append(" @").append(r.target);
                }
                b.append('\n');
            }
        }
        return b.toString();
    }

    public static String ruleListText() {
        StringBuilder b = new StringBuilder();
        synchronized (RULE) {
            for (int i = 0; i < RULE.size(); i++) {
                R r = RULE.get(i);
                b.append('#').append(i).append(' ').append(r.on ? "开" : "关")
                        .append(' ').append(r.dir).append(' ').append(r.kind).append(' ')
                        .append(cut(r.from, 22)).append(" => ").append(cut(r.to, 22));
                if (r.target != null && !r.target.equals("*")) {
                    b.append(" @").append(r.target);
                }
                b.append("  命中 ").append(r.hits).append('\n');
            }
        }
        return b.toString();
    }

    static String cut(String s, int n) {
        if (s == null) {
            return "";
        }
        return s.length() <= n ? s : s.substring(0, n) + "…";
    }

    public static int applyRules(String text) {
        ArrayList<R> tmp = new ArrayList<R>();
        String[] ls = text == null ? new String[0] : text.split("\n");
        for (int i = 0; i < ls.length; i++) {
            R r = parse(ls[i], null);
            if (r != null) {
                tmp.add(r);
            }
        }
        synchronized (RULE) {
            RULE.clear();
            RULE.addAll(tmp);
        }
        save(null);
        return tmp.size();
    }

    public static boolean targetHit(String tg, String host, int port) {
        if (tg == null || tg.length() == 0 || tg.equals("*")) {
            return true;
        }
        String t = tg.trim();
        String th = t;
        String tp = "*";
        int c = t.lastIndexOf(':');
        if (c > 0) {
            th = t.substring(0, c);
            tp = t.substring(c + 1).trim();
        }
        if (!tp.equals("*")) {
            try {
                if (port != Integer.parseInt(tp)) {
                    return false;
                }
            } catch (Throwable x) {
                return false;
            }
        }
        if (th.equals("*") || th.length() == 0) {
            return true;
        }
        if (host == null) {
            return false;
        }
        String[] a = th.split("\\.");
        String[] b = host.split("\\.");
        if (a.length != b.length) {
            return false;
        }
        for (int i = 0; i < a.length; i++) {
            if (a[i].equals("*")) {
                continue;
            }
            if (!a[i].equalsIgnoreCase(b[i])) {
                return false;
            }
        }
        return true;
    }

    public static String testRule(String hexLine, boolean out, String host, int port) {
        try {
            byte[] b = hex2(hexLine == null ? "" : hexLine.replace(" ", "").replace("\n", ""));
            if (b == null || b.length == 0) {
                return "输入不是合法 hex";
            }
            byte[] r = rules(b, 0, b.length, out, host, port);
            if (r == null) {
                return "没改动，输出还是：\n" + hex(b, 0, Math.min(b.length, 200));
            }
            return "改后：\n" + hex(r, 0, Math.min(r.length, 200));
        } catch (Throwable t) {
            return "试跑出错：" + t.getMessage();
        }
    }

    static String hostOf(Object s) {
        try {
            java.net.Socket so = (java.net.Socket) s;
            java.net.InetAddress a = so.getInetAddress();
            if (a == null) {
                return "";
            }
            String h = a.getHostAddress();
            return h == null ? "" : h;
        } catch (Throwable t) {
            return "";
        }
    }

    static int portOf(Object s) {
        try {
            return ((java.net.Socket) s).getPort();
        } catch (Throwable t) {
            return 0;
        }
    }

    static byte[] hex2(String s) {
        String t = s == null ? "" : s.replace(" ", "").replace(":", "").replace("...", "");
        if (t.length() % 2 != 0) {
            return new byte[0];
        }
        byte[] b = new byte[t.length() / 2];
        try {
            for (int i = 0; i < b.length; i++) {
                b[i] = (byte) Integer.parseInt(t.substring(i * 2, i * 2 + 2), 16);
            }
        } catch (Throwable x) {
            return new byte[0];
        }
        return b;
    }

    static byte[] utf(String s) {
        try {
            return s.getBytes("UTF-8");
        } catch (Throwable t) {
            return new byte[0];
        }
    }

    static byte[] repl(byte[] src, byte[] f, byte[] t) {
        if (f.length == 0 || src.length < f.length) {
            return src;
        }
        int idx = -1;
        for (int i = 0; i + f.length <= src.length; i++) {
            boolean m = true;
            for (int k = 0; k < f.length; k++) {
                if (src[i + k] != f[k]) {
                    m = false;
                    break;
                }
            }
            if (m) {
                idx = i;
                break;
            }
        }
        if (idx < 0) {
            return src;
        }
        byte[] out = new byte[src.length - f.length + t.length];
        System.arraycopy(src, 0, out, 0, idx);
        System.arraycopy(t, 0, out, idx, t.length);
        System.arraycopy(src, idx + f.length, out, idx + t.length, src.length - idx - f.length);
        return out;
    }

    static final java.util.HashMap<String, java.util.regex.Pattern> PC = new java.util.HashMap<String, java.util.regex.Pattern>();

    static java.util.regex.Pattern pat(String re) {
        if (re == null || re.length() == 0) {
            return null;
        }
        synchronized (PC) {
            java.util.regex.Pattern p = PC.get(re);
            if (p != null) {
                return p;
            }
            try {
                p = java.util.regex.Pattern.compile(re);
            } catch (Throwable t) {
                return null;
            }
            if (PC.size() > 64) {
                PC.clear();
            }
            PC.put(re, p);
            return p;
        }
    }

    static byte[] rules(byte[] b, int off, int len, boolean out) {
        return rules(b, off, len, out, null);
    }

    static byte[] rules(byte[] b, int off, int len, boolean out, Object sock) {
        String host = null;
        int port = -1;
        if (sock != null) {
            try {
                host = hostOf(sock);
                port = portOf(sock);
            } catch (Throwable t) {
                host = null;
            }
        }
        return rules(b, off, len, out, host, port);
    }

    static byte[] rules(byte[] b, int off, int len, boolean out, String host, int port) {
        int rn = 0;
        synchronized (RULE) {
            rn = RULE.size();
        }
        if (rn == 0 || len <= 0) {
            return null;
        }
        byte[] d = new byte[len];
        System.arraycopy(b, off, d, 0, len);
        boolean ch = false;
        R[] rs = null;
        synchronized (RULE) {
            rs = RULE.toArray(new R[RULE.size()]);
        }
        String txt = null;
        boolean txtBad = false;
        for (int i = 0; i < rs.length; i++) {
            R r = rs[i];
            if (r == null || !r.on) {
                continue;
            }
            if (!r.dir.equals(out ? "out" : "in")) {
                continue;
            }
            if (!targetHit(r.target, host, port)) {
                continue;
            }
            if (r.kind.equals("re")) {
                if (txtBad) {
                    continue;
                }
                try {
                    if (txt == null) {
                        txt = new String(d, "UTF-8");
                    }
                    java.util.regex.Pattern pt = pat(r.from);
                    if (pt == null) {
                        continue;
                    }
                    String nn = pt.matcher(txt).replaceAll(r.to);
                    if (!nn.equals(txt)) {
                        d = nn.getBytes("UTF-8");
                        txt = nn;
                        ch = true;
                        r.hits++;
                    }
                } catch (Throwable t) {
                    txtBad = true;
                }
                continue;
            }
            byte[] f = r.kind.equals("hex") ? hex2(r.from) : utf(r.from);
            byte[] t = r.kind.equals("hex") ? hex2(r.to) : utf(r.to);
            byte[] n = repl(d, f, t);
            if (n != d) {
                d = n;
                txt = null;
                ch = true;
                r.hits++;
            }
        }
        return ch ? d : null;
    }

    static String ascii(byte[] b, int off, int len) {
        StringBuilder s = new StringBuilder();
        int n = Math.min(len, 120);
        for (int i = 0; i < n; i++) {
            int v = b[off + i] & 0xFF;
            if (v >= 32 && v < 127) {
                s.append((char) v);
            } else if (v == 10 || v == 13 || v == 9) {
                s.append(' ');
            } else {
                s.append('.');
            }
        }
        return s.toString();
    }

    static String hex(byte[] b, int off, int len) {
        StringBuilder s = new StringBuilder();
        int n = Math.min(len, 256);
        for (int i = 0; i < n; i++) {
            int v = b[off + i] & 0xFF;
            if (v < 16) {
                s.append('0');
            }
            s.append(Integer.toHexString(v));
        }
        if (len > n) {
            s.append("...");
        }
        return s.toString();
    }

    static void hit(String dir, Object sock, int len, byte[] b, int off) {
        if (!capOn || len <= 0 || len > 65536) {
            return;
        }
        Hit h = new Hit();
        h.dir = dir;
        h.host = hostOf(sock);
        h.port = portOf(sock);
        h.len = len;
        h.hex = hex(b, off, snapLen(len));
        h.t = System.currentTimeMillis();
        if (dir.startsWith("UDP↑")) {
            lastSent = h;
        } else if ((dir.equals("↑") || dir.startsWith("UDP↓")) && lastSent != null && h.t - lastSent.t < 4000) {
            h.extra = "对上了刚才那条上行（" + (h.t - lastSent.t) + "ms）";
        }
        synchronized (HITS) {
            HITS.add(h);
            if (HITS.size() > MAX_LOG) {
                HITS.remove(0);
            }
        }
        if (dir.equals("↑")) {
            lastSent = h;
        }
    }

    static int hdr() {
        return frame == 1 || frame == 3 ? 2 : frame == 2 || frame == 4 ? 4 : 0;
    }

    static int readLen(byte[] b, int n) {
        int h = hdr();
        if (h == 2) {
            int v = frame == 1 ? (((b[0] & 0xFF) << 8) | (b[1] & 0xFF)) : ((b[0] & 0xFF) | ((b[1] & 0xFF) << 8));
            return v;
        }
        if (h == 4) {
            long v = frame == 2
                    ? (((long) (b[0] & 0xFF) << 24) | ((b[1] & 0xFF) << 16) | ((b[2] & 0xFF) << 8) | (b[3] & 0xFF))
                    : ((b[0] & 0xFF) | ((b[1] & 0xFF) << 8) | ((b[2] & 0xFF) << 16) | ((long) (b[3] & 0xFF) << 24));
            return (int) Math.min(v, Integer.MAX_VALUE);
        }
        return -1;
    }

    static void putLen(byte[] b, int v) {
        if (frame == 1) {
            b[0] = (byte) (v >> 8);
            b[1] = (byte) v;
        } else if (frame == 2) {
            b[0] = (byte) (v >> 24);
            b[1] = (byte) (v >> 16);
            b[2] = (byte) (v >> 8);
            b[3] = (byte) v;
        } else if (frame == 3) {
            b[0] = (byte) v;
            b[1] = (byte) (v >> 8);
        } else if (frame == 4) {
            b[0] = (byte) v;
            b[1] = (byte) (v >> 8);
            b[2] = (byte) (v >> 16);
            b[3] = (byte) (v >> 24);
        }
    }

    static byte[] concat(byte[] a, byte[] b, int off, int len) {
        if (a == null) {
            byte[] r = new byte[len];
            System.arraycopy(b, off, r, 0, len);
            return r;
        }
        byte[] r = new byte[a.length + len];
        System.arraycopy(a, 0, r, 0, a.length);
        System.arraycopy(b, off, r, a.length, len);
        return r;
    }

    static byte[] cut(byte[] a, int from) {
        if (from >= a.length) {
            return new byte[0];
        }
        byte[] r = new byte[a.length - from];
        System.arraycopy(a, from, r, 0, r.length);
        return r;
    }

    static void pend(Object sock, byte[] rest) {
        synchronized (PEND) {
            if (rest == null || rest.length == 0) {
                PEND.remove(sock);
                return;
            }
            if (PEND.size() > PEND_MAX) {
                PEND.clear();
            }
            PEND.put(sock, rest);
        }
    }

    static void frameOut(OutputStream o, Object sock, byte[] b, int off, int len) throws IOException {
        byte[] p = concat(PEND.get(sock), b, off, len);
        if (frame == 5) {
            int st = 0;
            for (int i = 0; i < p.length; i++) {
                if (p[i] == '\n') {
                    byte[] fr = new byte[i + 1 - st];
                    System.arraycopy(p, st, fr, 0, fr.length);
                    sendFrame(o, sock, fr);
                    st = i + 1;
                }
            }
            pend(sock, cut(p, st));
            return;
        }
        int h = hdr();
        int st = 0;
        while (p.length - st >= h) {
            int fl = readLen(p, p.length);
            byte[] tmp = new byte[h];
            System.arraycopy(p, st, tmp, 0, h);
            fl = readLen(tmp, h);
            if (fl <= h || fl > 1048576) {
                break;
            }
            if (p.length - st < fl) {
                break;
            }
            byte[] fr = new byte[fl];
            System.arraycopy(p, st, fr, 0, fl);
            sendFrame(o, sock, fr);
            st += fl;
        }
        byte[] rest = cut(p, st);
        if (rest.length > 1048576) {
            o.write(rest, 0, rest.length);
            rest = new byte[0];
        }
        pend(sock, rest);
    }

    static void sendFrame(OutputStream o, Object sock, byte[] fr) throws IOException {
        bytesOut += fr.length;
        hit("↑", sock, fr.length, fr, 0);
        byte[] r = rules(fr, 0, fr.length, true, sock);
        byte[] data = r == null ? fr : r;
        if (r != null && hdr() > 0) {
            putLen(data, data.length);
        }
        try {
            shape(data.length, true);
        } catch (Drop d) {
            dropped += data.length;
            return;
        }
        o.write(data, 0, data.length);
        if (weak && dup > 0 && rnd.nextDouble() * 100.0 < dup) {
            o.write(data, 0, data.length);
        }
    }

    static void sleep(long ms) {
        if (ms <= 0) {
            return;
        }
        try {
            Thread.sleep(ms);
        } catch (Throwable t) {
        }
    }

    static void shape(int len, boolean out) throws Drop {
        if (!weak) {
            return;
        }
        if (out && loss > 0 && rnd.nextDouble() * 100.0 < loss) {
            throw new Drop();
        }
        int d = delay + (jitter > 0 ? rnd.nextInt(jitter + 1) : 0);
        sleep(d);
        if (rateKb > 0) {
            sleep((long) len * 1000L / Math.max(1, rateKb * 1024));
        }
    }

    public static int replay(int idx) {
        try {
            Hit h = HITS.get(idx);
            if (!h.dir.startsWith("↑")) {
                return 0;
            }
            byte[] d = hex2(h.hex);
            OutputStream o = lastOut == null ? null : lastOut.get();
            if (o == null || d.length == 0) {
                return 0;
            }
            o.write(d);
            o.flush();
            return d.length;
        } catch (Throwable t) {
            return 0;
        }
    }

    public static ArrayList<Hit> snapshot() {
        ArrayList<Hit> l = new ArrayList<Hit>();
        synchronized (HITS) {
            for (int i = 0; i < HITS.size(); i++) {
                l.add(HITS.get(i));
            }
        }
        return l;
    }

    public static String dump() {
        StringBuilder b = new StringBuilder();
        SimpleDateFormat f = new SimpleDateFormat("HH:mm:ss", Locale.CHINA);
        synchronized (HITS) {
            for (int i = 0; i < HITS.size(); i++) {
                Hit h = HITS.get(i);
                b.append('#').append(i).append(' ').append(f.format(new Date(h.t)))
                        .append(' ').append(h.dir).append(' ').append(h.host).append(':').append(h.port)
                        .append(' ').append(h.len).append("B\n").append(h.hex).append('\n');
            }
        }
        synchronized (DNS) {
            if (!DNS.isEmpty()) {
                b.append("-- DNS --\n");
                for (int i = 0; i < DNS.size(); i++) {
                    b.append(DNS.get(i)).append('\n');
                }
            }
        }
        return b.toString();
    }

    public static ArrayList<String> hitsView(int limit, String dir, String q) {
        ArrayList<String> out = new ArrayList<String>();
        ArrayList<Hit> ls = snapshot();
        String ql = q == null ? "" : q.trim().toLowerCase(Locale.US);
        boolean up = dir != null && dir.startsWith("↑");
        for (int i = ls.size() - 1; i >= 0 && out.size() < limit; i--) {
            Hit h = ls.get(i);
            if (dir != null && dir.length() > 0) {
                boolean isUp = h.dir.startsWith("↑");
                if (up != isUp) {
                    continue;
                }
            }
            if (ql.length() > 0) {
                String all = (h.host + " " + h.text + " " + h.hex).toLowerCase(Locale.US);
                if (all.indexOf(ql) < 0) {
                    continue;
                }
            }
            String preview = h.text == null ? "" : h.text.replace('\n', ' ').replace('\r', ' ');
            if (preview.length() > 60) {
                preview = preview.substring(0, 60) + "…";
            }
            out.add("#" + i + " " + h.dir + " " + (h.host.length() == 0 ? "-" : h.host + ":" + h.port) + " " + h.len + "B" + (preview.length() == 0 ? "" : " · " + preview));
        }
        return out;
    }

    public static String markBook(String q) {
        String ql = q == null ? "" : q.trim();
        if (ql.length() == 0) {
            return "ERR: 关键字为空";
        }
        ArrayList<Hit> ls = snapshot();
        String val = "";
        for (int i = ls.size() - 1; i >= 0; i--) {
            Hit h = ls.get(i);
            if ((h.text + " " + h.hex).toLowerCase(Locale.US).indexOf(ql.toLowerCase(Locale.US)) >= 0) {
                val = extractNumber(h.text.length() > 0 ? h.text : h.hex);
                break;
            }
        }
        if (val.length() == 0) {
            return "没在最近的包里找到含「" + ql + "」的内容";
        }
        String prev = BOOK.get(ql);
        BOOK.put(ql, val);
        trimBook();
        if (prev == null) {
            return "已标记「" + ql + "」当前值=" + val + "；游戏内变动后再点一次可对比差值";
        }
        return "「" + ql + "」上次=" + prev + " 当前=" + val + " 差值=" + diffNum(prev, val);
    }

    static String extractNumber(String s) {
        if (s == null) {
            return "";
        }
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("-?\\d+(\\.\\d+)?").matcher(s);
        return m.find() ? m.group() : "";
    }

    static String diffNum(String a, String b) {
        try {
            double da = Double.parseDouble(a);
            double db = Double.parseDouble(b);
            double d = db - da;
            return (d > 0 ? "+" : "") + (d == Math.floor(d) ? String.valueOf((long) d) : String.valueOf(d));
        } catch (Throwable t) {
            return "?";
        }
    }

    public static String bookSnapshot() {
        StringBuilder b = new StringBuilder();
        synchronized (BOOK) {
            for (java.util.Map.Entry<String, String> e : BOOK.entrySet()) {
                b.append(e.getKey()).append(" = ").append(e.getValue()).append('\n');
            }
        }
        return b.toString();
    }

    static void trimBook() {
        synchronized (BOOK) {
            while (BOOK.size() > BOOK_MAX) {
                java.util.Iterator<String> it = BOOK.keySet().iterator();
                if (it.hasNext()) {
                    it.next();
                    it.remove();
                } else {
                    break;
                }
            }
        }
    }

    public static void clearBook() {
        synchronized (BOOK) {
            BOOK.clear();
        }
    }

    public static JSONObject hitView(int i) throws org.json.JSONException {
        ArrayList<Hit> ls = snapshot();
        JSONObject o = new JSONObject();
        if (i < 0 || i >= ls.size()) {
            o.put("ok", false);
            o.put("error", "序号 " + i + " 超出范围，共 " + ls.size() + " 条");
            return o;
        }
        Hit h = ls.get(i);
        o.put("ok", true);
        o.put("index", i);
        o.put("dir", h.dir);
        o.put("host", h.host);
        o.put("port", h.port);
        o.put("len", h.len);
        o.put("text", h.text);
        o.put("hex", h.hex);
        o.put("extra", h.extra);
        o.put("time", h.t);
        return o;
    }

    static File file() {
        try {
            Context c = Res.ctx();
            if (c == null) {
                return null;
            }
            File d = new File(c.getFilesDir(), "tyxy");
            if (!d.exists()) {
                d.mkdirs();
            }
            return new File(d, "net.txt");
        } catch (Throwable t) {
            return null;
        }
    }

    public static void save(Activity a) {
        try {
            File f = file();
            if (f == null) {
                return;
            }
            StringBuilder b = new StringBuilder();
            b.append("weak=").append(weak ? 1 : 0).append('\n');
            b.append("delay=").append(delay).append('\n');
            b.append("jitter=").append(jitter).append('\n');
            b.append("loss=").append(loss).append('\n');
            b.append("rate=").append(rateKb).append('\n');
            b.append("dup=").append(dup).append('\n');
            b.append("cap=").append(capOn ? 1 : 0).append('\n');
            b.append("udp=").append(udpOn ? 1 : 0).append('\n');
            b.append("frame=").append(frame).append('\n');
            b.append("tls=").append(tlsOn ? 1 : 0).append('\n');
            b.append("out=").append(outOn ? 1 : 0).append('\n');
            b.append("in=").append(inOn ? 1 : 0).append('\n');
            b.append("snap=").append(snapMax).append('\n');
            for (int i = 0; i < RULE.size(); i++) {
                R r = RULE.get(i);
                b.append("rule=").append(r.dir).append('|').append(r.kind).append('|').append(r.from).append('|')
                        .append(r.to).append('|').append(r.target).append('|').append(r.on ? 1 : 0).append('\n');
            }
            Io.atomicWrite(f, b.toString().getBytes("UTF-8"));
        } catch (Throwable t) {
        }
    }

    public static void load(Activity a) {
        try {
            File f = file();
            if (f == null || !f.exists()) {
                return;
            }
            byte[] d = Io.readBytes(f);
            String[] ls = new String(d, "UTF-8").split("\n");
            RULE.clear();
            for (int i = 0; i < ls.length; i++) {
                String s = ls[i].trim();
                int k = s.indexOf('=');
                if (k <= 0) {
                    continue;
                }
                String key = s.substring(0, k);
                String v = s.substring(k + 1);
                if (key.equals("rule")) {
                    String[] p = v.split("\\|", -1);
                    if (p.length >= 4) {
                        R r = new R();
                        r.dir = p[0];
                        r.kind = p[1];
                        r.from = p[2];
                        r.to = p[3];
                        if (p.length >= 5 && p[4].length() > 0) {
                            r.target = p[4];
                        }
                        if (p.length >= 6) {
                            r.on = "1".equals(p[5]);
                        }
                        RULE.add(r);
                    }
                } else if (key.equals("weak")) {
                    weak = "1".equals(v);
                } else if (key.equals("delay")) {
                    delay = (int) Double.parseDouble(v);
                } else if (key.equals("jitter")) {
                    jitter = (int) Double.parseDouble(v);
                } else if (key.equals("loss")) {
                    loss = Double.parseDouble(v);
                } else if (key.equals("rate")) {
                    rateKb = (int) Double.parseDouble(v);
                } else if (key.equals("dup")) {
                    dup = Double.parseDouble(v);
                } else if (key.equals("cap")) {
                    capOn = "1".equals(v);
                } else if (key.equals("udp")) {
                    udpOn = "1".equals(v);
                } else if (key.equals("frame")) {
                    frame = (int) Double.parseDouble(v);
                } else if (key.equals("tls")) {
                    tlsOn = "1".equals(v);
                } else if (key.equals("out")) {
                    outOn = "1".equals(v);
                } else if (key.equals("in")) {
                    inOn = "1".equals(v);
                } else if (key.equals("snap")) {
                    snapMax = (int) Double.parseDouble(v);
                }
            }
        } catch (Throwable t) {
        }
    }

    static final ThreadLocal<int[]> DEPTH = new ThreadLocal<int[]>() {
        protected int[] initialValue() {
            return new int[]{0};
        }
    };

    static class Out extends OutputStream {
        final OutputStream o;
        final Object sock;

        Out(OutputStream x, Object s) {
            o = x;
            sock = s;
        }

        public void write(int b) throws IOException {
            byte[] one = new byte[]{(byte) b};
            write(one, 0, 1);
        }

        public void write(byte[] b) throws IOException {
            write(b, 0, b.length);
        }

        public void write(byte[] b, int off, int len) throws IOException {
            int[] dp = DEPTH.get();
            if (dp[0] > 0) {
                o.write(b, off, len);
                return;
            }
            if (!outOn) {
                dropped += len;
                return;
            }
            if (frame > 0) {
                frameOut(o, sock, b, off, len);
                return;
            }
            bytesOut += len;
            hit("↑", sock, len, b, off);
            byte[] r = rules(b, off, len, true, sock);
            byte[] data = r == null ? b : r;
            int o2 = r == null ? off : 0;
            int l2 = r == null ? len : r.length;
            try {
                shape(l2, true);
            } catch (Drop d) {
                dropped += l2;
                return;
            }
            dp[0]++;
            try {
                o.write(data, o2, l2);
                if (weak && dup > 0 && rnd.nextDouble() * 100.0 < dup) {
                    o.write(data, o2, l2);
                }
            } finally {
                dp[0]--;
            }
        }

        public void flush() throws IOException {
            if (!outOn) {
                return;
            }
            o.flush();
        }

        public void close() throws IOException {
            o.close();
        }
    }

    static class In extends InputStream {
        final InputStream i;
        final Object sock;

        In(InputStream x, Object s) {
            i = x;
            sock = s;
        }

        void gate() {
            int g = 0;
            while (!inOn && g < 600) {
                sleep(20);
                g++;
            }
        }

        public int read() throws IOException {
            int[] dp = DEPTH.get();
            if (dp[0] > 0) {
                return i.read();
            }
            gate();
            int v = i.read();
            if (v >= 0) {
                bytesIn++;
                if (weak) {
                    shape(1, false);
                }
            }
            return v;
        }

        public int read(byte[] b) throws IOException {
            return read(b, 0, b.length);
        }

        public int read(byte[] b, int off, int len) throws IOException {
            int[] dp = DEPTH.get();
            if (dp[0] > 0) {
                return i.read(b, off, len);
            }
            gate();
            int n = i.read(b, off, len);
            if (n > 0) {
                bytesIn += n;
                hit("↓", sock, n, b, off);
                dp[0]++;
                try {
                    byte[] r = rules(b, off, n, false, sock);
                    if (r != null) {
                        int m = Math.min(r.length, n);
                        System.arraycopy(r, 0, b, off, m);
                        n = m;
                    }
                    if (weak) {
                        shape(n, false);
                    }
                } finally {
                    dp[0]--;
                }
            }
            return n;
        }

        public int available() throws IOException {
            return i.available();
        }

        public void close() throws IOException {
            i.close();
        }
    }
}
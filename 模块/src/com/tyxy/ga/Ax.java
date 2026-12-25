package com.tyxy.ga;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;

public class Ax {

    static int u16(byte[] b, int o) {
        return (b[o] & 0xff) | ((b[o + 1] & 0xff) << 8);
    }

    static int u32(byte[] b, int o) {
        return (b[o] & 0xff) | ((b[o + 1] & 0xff) << 8) | ((b[o + 2] & 0xff) << 16) | ((b[o + 3] & 0xff) << 24);
    }

    static void p16(byte[] b, int o, int v) {
        b[o] = (byte) v;
        b[o + 1] = (byte) (v >> 8);
    }

    static void p32(byte[] b, int o, int v) {
        b[o] = (byte) v;
        b[o + 1] = (byte) (v >> 8);
        b[o + 2] = (byte) (v >> 16);
        b[o + 3] = (byte) (v >> 24);
    }

    public static class Doc {
        public ArrayList<String> strings = new ArrayList<String>();
        public byte[] rest;
        public int resMapOff;
        public int resMapLen;
        public ArrayList<Integer> chunkOff = new ArrayList<Integer>();
        public ArrayList<Integer> chunkLen = new ArrayList<Integer>();
    }

    public static Doc parse(byte[] ax) throws Throwable {
        if (ax.length < 12 || u16(ax, 0) != 0x0003) {
            throw new RuntimeException("不是 AXML");
        }
        int poolOff = u16(ax, 2);
        if (u16(ax, poolOff) != 0x0001) {
            throw new RuntimeException("找不到字符串池");
        }
        Doc d = new Doc();
        int count = u32(ax, poolOff + 8);
        int styleCount = u32(ax, poolOff + 12);
        int flags = u32(ax, poolOff + 16);
        int stringsStart = u32(ax, poolOff + 20);
        boolean utf8 = (flags & 0x100) != 0;
        int base = poolOff + stringsStart;
        for (int i = 0; i < count; i++) {
            int off = u32(ax, poolOff + 28 + i * 4);
            int p = base + off;
            String s;
            if (utf8) {
                int n = ax[p] & 0xff;
                p++;
                if ((n & 0x80) != 0) {
                    n = ((n & 0x7f) << 8) | (ax[p] & 0xff);
                    p++;
                }
                int bl = ax[p] & 0xff;
                p++;
                if ((bl & 0x80) != 0) {
                    bl = ((bl & 0x7f) << 8) | (ax[p] & 0xff);
                    p++;
                }
                s = new String(ax, p, bl, "UTF-8");
            } else {
                int n = u16(ax, p);
                p += 2;
                if ((n & 0x8000) != 0) {
                    n = ((n & 0x7fff) << 16) | u16(ax, p);
                    p += 2;
                }
                s = new String(ax, p, n * 2, "UTF-16LE");
            }
            d.strings.add(s);
        }
        int poolSize = u32(ax, poolOff + 4);
        int pos = poolOff + poolSize;
        while (pos + 8 <= ax.length) {
            int type = u16(ax, pos);
            int size = u32(ax, pos + 4);
            if (size <= 0 || pos + size > ax.length) {
                break;
            }
            if (type == 0x0180) {
                d.resMapOff = pos;
                d.resMapLen = size;
            } else {
                d.chunkOff.add(Integer.valueOf(pos));
                d.chunkLen.add(Integer.valueOf(size));
            }
            pos += size;
        }
        d.rest = ax;
        return d;
    }

    static int idx(Doc d, String s) {
        for (int i = 0; i < d.strings.size(); i++) {
            if (d.strings.get(i).equals(s)) {
                return i;
            }
        }
        d.strings.add(s);
        return d.strings.size() - 1;
    }

    static String str(Doc d, int i) {
        if (i < 0 || i >= d.strings.size()) {
            return "";
        }
        return d.strings.get(i);
    }

    public static byte[] patch(byte[] ax, String pkg, String label, String desc) throws Throwable {
        return patch(ax, pkg, label, desc, 0, null);
    }

    public static byte[] patch(byte[] ax, String pkg, String label, String desc, int vc, String vn) throws Throwable {
        Doc d = parse(ax);
        int pkgI = pkg == null ? -1 : idx(d, pkg);
        int labI = label == null ? -1 : idx(d, label);
        int descI = desc == null ? -1 : idx(d, desc);
        int vnI = vn == null || vn.length() == 0 ? -1 : idx(d, vn);
        for (int k = 0; k < d.chunkOff.size(); k++) {
            int off = d.chunkOff.get(k).intValue();
            if (u16(ax, off) != 0x0102) {
                continue;
            }
            int nameI = u32(ax, off + 20);
            String el = str(d, nameI);
            int attrStart = off + 16 + u16(ax, off + 24);
            int attrCount = u16(ax, off + 28);
            for (int a = 0; a < attrCount; a++) {
                int ap = attrStart + a * 20;
                String an = str(d, u32(ax, ap + 4));
                if ("manifest".equals(el) && "package".equals(an) && pkgI >= 0) {
                    setStr(ax, ap, pkgI);
                } else if (("application".equals(el) || "activity".equals(el)) && "label".equals(an) && labI >= 0) {
                    setStr(ax, ap, labI);
                } else if ("meta-data".equals(el) && "xposeddescription".equals(an) && descI >= 0) {
                    setStr(ax, ap, descI);
                } else if ("manifest".equals(el) && "versionCode".equals(an) && vc > 0) {
                    setInt(ax, ap, vc);
                } else if ("manifest".equals(el) && "versionName".equals(an) && vnI >= 0) {
                    setStr(ax, ap, vnI);
                }
            }
        }
        return build(d, ax);
    }

    public static byte[] setPackage(byte[] ax, String pkg) throws Throwable {
        Doc d = parse(ax);
        int pkgI = idx(d, pkg);
        for (int k = 0; k < d.chunkOff.size(); k++) {
            int off = d.chunkOff.get(k).intValue();
            if (u16(ax, off) != 0x0102) {
                continue;
            }
            if (!"manifest".equals(str(d, u32(ax, off + 20)))) {
                continue;
            }
            int attrStart = off + 16 + u16(ax, off + 24);
            int attrCount = u16(ax, off + 28);
            for (int a = 0; a < attrCount; a++) {
                int ap = attrStart + a * 20;
                if ("package".equals(str(d, u32(ax, ap + 4)))) {
                    setStr(ax, ap, pkgI);
                }
            }
        }
        return build(d, ax);
    }

    static void setInt(byte[] b, int ap, int v) {
        p32(b, ap + 8, -1);
        p16(b, ap + 12, 8);
        b[ap + 14] = 0;
        b[ap + 15] = 0x10;
        p32(b, ap + 16, v);
    }

    static void setStr(byte[] b, int ap, int si) {
        p32(b, ap + 8, si);
        p16(b, ap + 12, 8);
        b[ap + 14] = 0;
        b[ap + 15] = 0x03;
        p32(b, ap + 16, si);
    }

    static byte[] build(Doc d, byte[] ax) throws Throwable {
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        int[] offs = new int[d.strings.size()];
        for (int i = 0; i < d.strings.size(); i++) {
            offs[i] = data.size();
            String s = d.strings.get(i);
            int len = s.length();
            if (len > 0x7ffe) {
                throw new RuntimeException("字符串太长");
            }
            if (len > 0x7f) {
                data.write(0x80 | (len >> 8));
                data.write(len & 0xff);
            } else {
                data.write(len);
            }
            byte[] b = s.getBytes("UTF-8");
            if (b.length > 0x7f) {
                data.write(0x80 | (b.length >> 8));
                data.write(b.length & 0xff);
            } else {
                data.write(b.length);
            }
            data.write(b);
            data.write(0);
        }
        byte[] blob = data.toByteArray();
        int count = d.strings.size();
        int headerSize = 28;
        int stringsStart = headerSize + count * 4;
        int pad = (4 - ((stringsStart + blob.length) % 4)) % 4;
        int poolSize = stringsStart + blob.length + pad;
        ByteArrayOutputStream pool = new ByteArrayOutputStream();
        pool.write(0x01);
        pool.write(0x00);
        pool.write(headerSize & 0xff);
        pool.write((headerSize >> 8) & 0xff);
        wr32(pool, poolSize);
        wr32(pool, count);
        wr32(pool, 0);
        wr32(pool, 0x100);
        wr32(pool, stringsStart);
        wr32(pool, 0);
        for (int i = 0; i < count; i++) {
            wr32(pool, offs[i]);
        }
        pool.write(blob);
        for (int i = 0; i < pad; i++) {
            pool.write(0);
        }
        byte[] pb = pool.toByteArray();

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(0x03);
        out.write(0x00);
        out.write(0x08);
        out.write(0x00);
        int total = 8 + pb.length;
        if (d.resMapLen > 0) {
            total += d.resMapLen;
        }
        for (int i = 0; i < d.chunkLen.size(); i++) {
            total += d.chunkLen.get(i).intValue();
        }
        wr32(out, total);
        out.write(pb);
        if (d.resMapLen > 0) {
            out.write(ax, d.resMapOff, d.resMapLen);
        }
        for (int i = 0; i < d.chunkOff.size(); i++) {
            int off = d.chunkOff.get(i).intValue();
            int ln = d.chunkLen.get(i).intValue();
            out.write(ax, off, ln);
        }
        return out.toByteArray();
    }

    static void wr32(ByteArrayOutputStream o, int v) {
        o.write(v & 0xff);
        o.write((v >> 8) & 0xff);
        o.write((v >> 16) & 0xff);
        o.write((v >> 24) & 0xff);
    }

    public static String describe(byte[] ax) throws Throwable {
        Doc d = parse(ax);
        StringBuilder sb = new StringBuilder();
        sb.append("字符串 ").append(d.strings.size()).append(" 条，节点 ").append(d.chunkOff.size()).append(" 个\n");
        for (int k = 0; k < d.chunkOff.size(); k++) {
            int off = d.chunkOff.get(k).intValue();
            int t = u16(ax, off);
            if (t == 0x0102) {
                sb.append("E ").append(str(d, u32(ax, off + 20)));
                int attrStart = off + 16 + u16(ax, off + 24);
                int attrCount = u16(ax, off + 28);
                for (int a = 0; a < attrCount; a++) {
                    int ap = attrStart + a * 20;
                    int an = u32(ax, ap + 4);
                    int raw = u32(ax, ap + 8);
                    int vt = ax[ap + 15] & 0xff;
                    int vd = u32(ax, ap + 16);
                    sb.append("  ").append(str(d, an)).append('=');
                    if (vt == 0x03) {
                        sb.append('"').append(str(d, vd)).append('"');
                    } else if (vt == 0x01) {
                        sb.append('@').append(Integer.toHexString(vd));
                    } else if (vt == 0x12) {
                        sb.append(vd == 0 ? "false" : (vd == -1 ? "true" : String.valueOf(vd)));
                    } else if (vt == 0x10) {
                        sb.append(vd);
                    } else {
                        sb.append("t").append(vt).append(':').append(vd);
                    }
                    if (raw != -1 && raw != vd) {
                        sb.append("(raw ").append(str(d, raw)).append(')');
                    }
                }
                sb.append('\n');
            }
        }
        return sb.toString();
    }
}
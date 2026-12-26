package com.tyxy.ga;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.util.ArrayList;
import java.util.HashMap;

public class Glyph {

    public static class T {
        public String name;
        public boolean[] bits = new boolean[256];
    }

    public static class Box {
        public String ch;
        public int x;
        public int y;
        public int w;
        public int h;
    }

    public static final ArrayList<T> TPL = new ArrayList<T>();
    public static final ArrayList<Box> LAST = new ArrayList<Box>();
    static boolean loaded;

    static File dir(Activity a) {
        File d = new File(new File(a.getFilesDir(), "tyxy"), "glyphs");
        d.mkdirs();
        return d;
    }

    public static void reload(Activity a) {
        loaded = false;
        load(a);
    }

    public static void load(Activity a) {
        if (loaded) {
            return;
        }
        loaded = true;
        TPL.clear();
        try {
            File[] fs = dir(a).listFiles();
            if (fs == null) {
                return;
            }
            for (int i = 0; i < fs.length; i++) {
                if (!fs[i].getName().endsWith(".png")) {
                    continue;
                }
                Bitmap b = BitmapFactory.decodeFile(fs[i].getAbsolutePath());
                if (b == null) {
                    continue;
                }
                T t = new T();
                String fn = fs[i].getName();
                fn = fn.substring(0, fn.length() - 4);
                int us = fn.lastIndexOf('_');
                t.name = us > 0 ? fn.substring(0, us) : fn;
                t.bits = norm(b);
                b.recycle();
                TPL.add(t);
            }
        } catch (Throwable t) {
        }
    }

    static boolean[] norm(Bitmap b) {
        boolean[] r = new boolean[256];
        int w = b.getWidth();
        int h = b.getHeight();
        int min = 255;
        int max = 0;
        for (int y = 0; y < h; y += 2) {
            for (int x = 0; x < w; x += 2) {
                int c = b.getPixel(x, y);
                int l = lum(c);
                if (l < min) {
                    min = l;
                }
                if (l > max) {
                    max = l;
                }
            }
        }
        int th = (min + max) / 2;
        for (int yy = 0; yy < 16; yy++) {
            for (int xx = 0; xx < 16; xx++) {
                int sx = xx * w / 16;
                int sy = yy * h / 16;
                int c = b.getPixel(Math.min(w - 1, sx), Math.min(h - 1, sy));
                r[yy * 16 + xx] = lum(c) > th;
            }
        }
        return r;
    }

    static int lum(int c) {
        return (((c >> 16) & 0xFF) * 30 + ((c >> 8) & 0xFF) * 59 + (c & 0xFF) * 11) / 100;
    }

    public static String learn(Activity a, String name, int x, int y, int w, int h) {
        Bitmap f = Cap.frame();
        if (f == null) {
            return "先开捕捉";
        }
        if (name == null || name.trim().length() == 0) {
            return "得给这个字起个名（数字就是 0-9，字母就是 A-Z）";
        }
        try {
            if (w <= 0 || h <= 0 || x < 0 || y < 0 || x + w > f.getWidth() || y + h > f.getHeight()) {
                return "框超出画面了，画面是 " + f.getWidth() + "×" + f.getHeight();
            }
            Bitmap c = Bitmap.createBitmap(f, x, y, w, h);
            String nm = name.trim().replace("/", "").replace("|", "");
            FileOutputStream o = new FileOutputStream(new File(dir(a), nm + "_" + (System.currentTimeMillis() % 100000) + ".png"));
            try {
                c.compress(Bitmap.CompressFormat.PNG, 100, o);
                o.flush();
            } finally {
                o.close();
            }
            c.recycle();
            loaded = false;
            load(a);
            return "学会了「" + name.trim() + "」，字库 " + TPL.size() + " 个字";
        } catch (Throwable t) {
            return "存不下来：" + t;
        }
    }

    static int otsu(int[] g, int n) {
        int[] hist = new int[256];
        for (int i = 0; i < n; i++) {
            hist[Math.max(0, Math.min(255, g[i]))]++;
        }
        double sum = 0;
        for (int i = 0; i < 256; i++) {
            sum += i * hist[i];
        }
        double sb = 0;
        double wb = 0;
        double best = -1;
        int th = 128;
        for (int i = 0; i < 256; i++) {
            wb += hist[i];
            if (wb == 0) {
                continue;
            }
            double wf = n - wb;
            if (wf <= 0) {
                break;
            }
            sb += i * hist[i];
            double mb = sb / wb;
            double mf = (sum - sb) / wf;
            double v = wb * wf * (mb - mf) * (mb - mf);
            if (v > best) {
                best = v;
                th = i;
            }
        }
        return th;
    }

    public static String read(int x, int y, int w, int h) {
        Bitmap f = Cap.frame();
        if (f == null) {
            return "";
        }
        LAST.clear();
        try {
            if (w <= 0 || h <= 0) {
                x = 0;
                y = 0;
                w = f.getWidth();
                h = f.getHeight();
            }
            x = Math.max(0, Math.min(f.getWidth() - 1, x));
            y = Math.max(0, Math.min(f.getHeight() - 1, y));
            w = Math.min(w, f.getWidth() - x);
            h = Math.min(h, f.getHeight() - y);
            int[] px = new int[w * h];
            f.getPixels(px, 0, w, x, y, w, h);
            int[] g = new int[px.length];
            for (int i = 0; i < px.length; i++) {
                g[i] = lum(px[i]);
            }
            int th = otsu(g, g.length);
            boolean[] bin = new boolean[g.length];
            for (int i = 0; i < g.length; i++) {
                bin[i] = g[i] > th;
            }
            ArrayList<Box> comps = comps(bin, w, h);
            merge(comps, h);
            sort(comps);
            if (TPL.isEmpty()) {
                return "";
            }
            StringBuilder out = new StringBuilder();
            int prevY = -1;
            int prevRight = -1;
            for (int i = 0; i < comps.size(); i++) {
                Box b = comps.get(i);
                boolean[] nb = crop(bin, w, h, b);
                String ch = match(nb);
                b.ch = ch;
                if (prevY >= 0 && (b.y > prevY + b.h || prevRight >= 0 && b.x - prevRight > b.h)) {
                    out.append(' ');
                }
                out.append(ch);
                prevY = b.y;
                prevRight = b.x + b.w;
                LAST.add(b);
            }
            return out.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    static ArrayList<Box> comps(boolean[] bin, int w, int h) {
        ArrayList<Box> out = new ArrayList<Box>();
        boolean[] vis = new boolean[bin.length];
        int[] qx = new int[bin.length];
        int[] qy = new int[bin.length];
        for (int sy = 0; sy < h; sy++) {
            for (int sx = 0; sx < w; sx++) {
                int si = sy * w + sx;
                if (!bin[si] || vis[si]) {
                    continue;
                }
                int head = 0;
                int tail = 0;
                qx[tail] = sx;
                qy[tail] = sy;
                tail++;
                vis[si] = true;
                int minx = sx;
                int maxx = sx;
                int miny = sy;
                int maxy = sy;
                int area = 0;
                while (head < tail) {
                    int cx = qx[head];
                    int cy = qy[head];
                    head++;
                    area++;
                    if (cx < minx) {
                        minx = cx;
                    }
                    if (cx > maxx) {
                        maxx = cx;
                    }
                    if (cy < miny) {
                        miny = cy;
                    }
                    if (cy > maxy) {
                        maxy = cy;
                    }
                    for (int dy = -1; dy <= 1; dy++) {
                        for (int dx = -1; dx <= 1; dx++) {
                            int nx = cx + dx;
                            int ny = cy + dy;
                            if (nx < 0 || ny < 0 || nx >= w || ny >= h) {
                                continue;
                            }
                            int ni = ny * w + nx;
                            if (bin[ni] && !vis[ni]) {
                                vis[ni] = true;
                                qx[tail] = nx;
                                qy[tail] = ny;
                                tail++;
                                if (tail >= qx.length) {
                                    dy = 2;
                                    break;
                                }
                            }
                        }
                    }
                }
                if (area < 12) {
                    continue;
                }
                Box b = new Box();
                b.x = minx;
                b.y = miny;
                b.w = maxx - minx + 1;
                b.h = maxy - miny + 1;
                out.add(b);
            }
        }
        return out;
    }

    static void merge(ArrayList<Box> cs, int h) {
        for (int i = 0; i < cs.size(); i++) {
            for (int j = i + 1; j < cs.size(); j++) {
                Box a = cs.get(i);
                Box b = cs.get(j);
                int ov = Math.min(a.y + a.h, b.y + b.h) - Math.max(a.y, b.y);
                int gap = b.x - (a.x + a.w);
                if (ov > Math.min(a.h, b.h) / 2 && gap >= 0 && gap < Math.max(2, a.h / 4) && Math.abs(a.h - b.h) < h / 3) {
                    int rx = Math.max(a.x + a.w, b.x + b.w);
                    int by = Math.max(a.y + a.h, b.y + b.h);
                    a.x = Math.min(a.x, b.x);
                    a.y = Math.min(a.y, b.y);
                    a.w = rx - a.x;
                    a.h = by - a.y;
                    cs.remove(j);
                    j--;
                }
            }
        }
    }

    static void sort(ArrayList<Box> cs) {
        for (int i = 0; i < cs.size(); i++) {
            for (int j = i + 1; j < cs.size(); j++) {
                if (cs.get(j).x < cs.get(i).x) {
                    Box t = cs.get(i);
                    cs.set(i, cs.get(j));
                    cs.set(j, t);
                }
            }
        }
    }

    static boolean[] crop(boolean[] bin, int w, int h, Box b) {
        boolean[] r = new boolean[256];
        for (int yy = 0; yy < 16; yy++) {
            for (int xx = 0; xx < 16; xx++) {
                int sx = b.x + xx * b.w / 16;
                int sy = b.y + yy * b.h / 16;
                if (sx >= 0 && sy >= 0 && sx < w && sy < h) {
                    r[yy * 16 + xx] = bin[sy * w + sx];
                }
            }
        }
        return r;
    }

    static String match(boolean[] b) {
        String best = "?";
        double bs = 0;
        for (int i = 0; i < TPL.size(); i++) {
            T t = TPL.get(i);
            int same = 0;
            int uni = 0;
            for (int k = 0; k < 256; k++) {
                if (b[k] && t.bits[k]) {
                    same++;
                }
                if (b[k] || t.bits[k]) {
                    uni++;
                }
            }
            double s = uni == 0 ? 0 : same / (double) uni;
            String nm = t.name;
            if (nm.length() > 1) {
                nm = nm.substring(nm.length() - 1);
            }
            if (s > bs) {
                bs = s;
                best = nm;
            }
        }
        return bs >= 0.5 ? best : "?";
    }

    public static String tapText(String text) {
        if (text == null || text.length() == 0 || LAST.isEmpty()) {
            return "";
        }
        StringBuilder all = new StringBuilder();
        for (int i = 0; i < LAST.size(); i++) {
            all.append(LAST.get(i).ch);
        }
        String s = all.toString();
        int at = s.indexOf(text);
        if (at < 0) {
            return "";
        }
        int end = Math.min(LAST.size(), at + text.length());
        int x1 = LAST.get(at).x;
        int y1 = LAST.get(at).y;
        int x2 = LAST.get(end - 1).x + LAST.get(end - 1).w;
        int y2 = LAST.get(end - 1).y + LAST.get(end - 1).h;
        Bitmap f = Cap.frame();
        int sw = f == null ? 1 : f.getWidth();
        int sh = f == null ? 1 : f.getHeight();
        int cx = (x1 + x2) / 2 * Cap.screenW() / Math.max(1, sw);
        int cy = (y1 + y2) / 2 * Cap.screenH() / Math.max(1, sh);
        Touch.tap(cx, cy);
        return cx + "," + cy;
    }

    public static String list() {
        StringBuilder b = new StringBuilder();
        ArrayList<String> seen = new ArrayList<String>();
        for (int i = 0; i < TPL.size(); i++) {
            String n = TPL.get(i).name;
            if (seen.contains(n)) {
                continue;
            }
            seen.add(n);
            b.append(n).append(' ');
        }
        return b.toString();
    }

    public static int count(String name) {
        int n = 0;
        for (int i = 0; i < TPL.size(); i++) {
            if (TPL.get(i).name.equals(name)) {
                n++;
            }
        }
        return n;
    }
}
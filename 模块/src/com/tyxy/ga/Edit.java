package com.tyxy.ga;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashMap;

public class Edit {

    static View layer;
    static Activity act;
    static final ArrayList<View> nodes = new ArrayList<View>();
    static final ArrayList<Rect> rects = new ArrayList<Rect>();
    static final HashMap<View, String> orig = new HashMap<View, String>();
    static int sel = -1;
    static boolean on;
    static int lastX;
    static int lastY;
    static boolean moved;
    static boolean deep = true;
    static boolean inter = false;
    static int tapX = -99999;
    static int tapY = -99999;

    public static boolean on() {
        return on;
    }

    public static View cur() {
        return sel >= 0 && sel < nodes.size() ? nodes.get(sel) : null;
    }

    public static void start(final Activity a) {
        if (on && layer != null && layer.getParent() != null) {
            rescan();
            return;
        }
        act = a;
        on = true;
        layer = new View(a) {
            final Paint p = new Paint();
            final Paint f = new Paint();

            protected void onDraw(Canvas c) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2f);
                p.setColor(0x88FF3B30);
                f.setColor(0x3300E5A0);
                int[] lo = new int[2];
                getLocationOnScreen(lo);
                for (int i = 0; i < rects.size(); i++) {
                    Rect r = rects.get(i);
                    if (i == sel) {
                        c.drawRect(r.left - lo[0], r.top - lo[1], r.right - lo[0], r.bottom - lo[1], f);
                        p.setColor(0xFF00E5A0);
                        p.setStrokeWidth(3f);
                        c.drawRect(r.left - lo[0], r.top - lo[1], r.right - lo[0], r.bottom - lo[1], p);
                        p.setColor(0x88FF3B30);
                        p.setStrokeWidth(2f);
                    } else {
                        c.drawRect(r.left - lo[0], r.top - lo[1], r.right - lo[0], r.bottom - lo[1], p);
                    }
                }
            }

            public boolean onTouchEvent(MotionEvent e) {
                return touch(e);
            }
        };
        try {
            layer.setBackgroundColor(Color.TRANSPARENT);
            layer.setClickable(true);
            ViewGroup d = (ViewGroup) a.getWindow().getDecorView();
            int idx = d.getChildCount();
            if (Panel.wrap != null && Panel.wrap.getParent() == d) {
                idx = d.indexOfChild(Panel.wrap);
            }
            d.addView(layer, idx, new ViewGroup.LayoutParams(-1, -1));
        } catch (Throwable t) {
            on = false;
            return;
        }
        rescan();
    }

    public static void stop() {
        on = false;
        sel = -1;
        try {
            if (layer != null && layer.getParent() != null) {
                ((ViewGroup) layer.getParent()).removeView(layer);
            }
        } catch (Throwable t) {
        }
        layer = null;
        nodes.clear();
        rects.clear();
        orig.clear();
        act = null;
    }

    static void walk(View v, int d, int[] lo) {
        if (v == null || v == layer || d > 40 || nodes.size() > 600) {
            return;
        }
        if (v == Panel.wrap) {
            return;
        }
        try {
            if (v.getVisibility() != View.VISIBLE) {
                return;
            }
            int w = v.getWidth();
            int h = v.getHeight();
            if (w > 0 && h > 0) {
                int[] l = new int[2];
                v.getLocationOnScreen(l);
                Rect r = new Rect(l[0] - lo[0], l[1] - lo[1], l[0] - lo[0] + w, l[1] - lo[1] + h);
                if (r.right > 0 && r.bottom > 0 && r.left < lo[0] + 10000) {
                    nodes.add(v);
                    rects.add(r);
                }
            }
        } catch (Throwable t) {
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                walk(g.getChildAt(i), d + 1, lo);
            }
        }
    }

    public static void rescan() {
        View keep = cur();
        nodes.clear();
        rects.clear();
        sel = -1;
        if (layer == null || act == null) {
            return;
        }
        int[] lo = new int[2];
        layer.getLocationOnScreen(lo);
        try {
            walk(act.getWindow().getDecorView(), 0, lo);
        } catch (Throwable t) {
        }
        if (keep != null) {
            sel = nodes.indexOf(keep);
        }
        try {
            layer.invalidate();
        } catch (Throwable t) {
        }
    }

    static ArrayList<Integer> cands(int x, int y) {
        ArrayList<Integer> r = new ArrayList<Integer>();
        for (int i = 0; i < rects.size(); i++) {
            Rect b = rects.get(i);
            if (!b.contains(x, y)) {
                continue;
            }
            View v = nodes.get(i);
            if (inter) {
                boolean ok = v.isClickable() || v.isLongClickable() || v.isFocusable() || v instanceof android.widget.EditText || v instanceof android.widget.TextView || v instanceof android.widget.ImageView;
                if (!ok) {
                    continue;
                }
            }
            int a = b.width() * b.height();
            int k = 0;
            while (k < r.size()) {
                Rect q = rects.get(r.get(k));
                if (a > q.width() * q.height()) {
                    break;
                }
                k++;
            }
            r.add(k, i);
        }
        return r;
    }

    static int hit(int x, int y) {
        int best = -1;
        int area = Integer.MAX_VALUE;
        for (int i = 0; i < rects.size(); i++) {
            Rect r = rects.get(i);
            if (r.contains(x, y)) {
                int a = r.width() * r.height();
                if (a < area) {
                    area = a;
                    best = i;
                }
            }
        }
        return best;
    }

    static boolean touch(MotionEvent e) {
        int x = (int) e.getX();
        int y = (int) e.getY();
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            ArrayList<Integer> cd = cands(x, y);
            int i;
            if (deep && cd.size() > 1 && Math.abs(x - tapX) < 10 && Math.abs(y - tapY) < 10) {
                int at = cd.indexOf(sel);
                i = cd.get(at < 0 ? cd.size() - 1 : (at + 1) % cd.size());
            } else {
                i = cd.isEmpty() ? -1 : cd.get(cd.size() - 1);
            }
            tapX = x;
            tapY = y;
            if (i < 0) {
                return false;
            }
            {
                sel = i;
                lastX = x;
                lastY = y;
                moved = false;
                try {
                    layer.invalidate();
                } catch (Throwable t) {
                }
                Panel.render();
            }
            return true;
        }
        if (e.getActionMasked() == MotionEvent.ACTION_MOVE) {
            View v = cur();
            if (v != null) {
                int ddx = x - lastX;
                int ddy = y - lastY;
                if (Math.abs(ddx) > 3 || Math.abs(ddy) > 3) {
                    moved = true;
                    v.setTranslationX(v.getTranslationX() + ddx);
                    v.setTranslationY(v.getTranslationY() + ddy);
                    lastX = x;
                    lastY = y;
                    Rect r = rects.get(sel);
                    r.offset(ddx, ddy);
                    try {
                        layer.invalidate();
                    } catch (Throwable t) {
                    }
                }
            }
            return true;
        }
        if (e.getActionMasked() == MotionEvent.ACTION_UP) {
            if (moved) {
                Panel.toast("已移动，点「还原」可复位");
                Panel.render();
            }
            return true;
        }
        return true;
    }


    public static ArrayList<String> textsOf(View v) {
        ArrayList<String> o = new ArrayList<String>();
        collectText(v, 0, o);
        return o;
    }

    static void collectText(View v, int d, ArrayList<String> o) {
        if (v == null || d > 24 || o.size() >= 80) {
            return;
        }
        try {
            if (v instanceof android.widget.TextView) {
                CharSequence cs = ((android.widget.TextView) v).getText();
                String t = cs == null ? "" : cs.toString().trim();
                if (t.length() > 0 && t.length() < 60) {
                    o.add(t);
                }
            }
            if (v instanceof android.view.ViewGroup) {
                android.view.ViewGroup g = (android.view.ViewGroup) v;
                int c = g.getChildCount();
                if (c > 80) {
                    c = 80;
                }
                for (int i = 0; i < c; i++) {
                    collectText(g.getChildAt(i), d + 1, o);
                }
            }
        } catch (Throwable t2) {
        }
    }

    public static ArrayList<String> numsOf(Activity a) {
        ArrayList<String> o = new ArrayList<String>();
        try {
            if (a == null) {
                return o;
            }
            collectNums(a.getWindow().getDecorView(), 0, o);
        } catch (Throwable t) {
        }
        return o;
    }

    static void collectNums(View v, int d, ArrayList<String> o) {
        if (v == null || d > 30 || o.size() >= 120) {
            return;
        }
        try {
            if (v instanceof android.widget.TextView) {
                CharSequence cs = ((android.widget.TextView) v).getText();
                String t = cs == null ? "" : cs.toString().trim();
                if (t.length() > 0 && t.length() < 40) {
                    java.util.regex.Matcher m = java.util.regex.Pattern.compile("-?\\d[\\d,]*(?:\\.\\d+)?").matcher(t);
                    if (m.find()) {
                        String num = m.group().replace(",", "");
                        o.add(t + "  ⇒  " + num);
                    }
                }
            }
            if (v instanceof android.view.ViewGroup) {
                android.view.ViewGroup g = (android.view.ViewGroup) v;
                int c = g.getChildCount();
                if (c > 120) {
                    c = 120;
                }
                for (int i = 0; i < c; i++) {
                    collectNums(g.getChildAt(i), d + 1, o);
                }
            }
        } catch (Throwable t2) {
        }
    }

    public static ArrayList<String> vipWords(Activity a) {
        ArrayList<String> o = new ArrayList<String>();
        String[] kw = {"vip", "VIP", "Vip", "会员", "到期", "有效期", "永久", "premium", "member", "解锁", "购买", "金币", "钻石", "皮肤"};
        ArrayList<String> all = textsOf(a == null ? null : a.getWindow().getDecorView());
        for (int i = 0; i < all.size(); i++) {
            String t = all.get(i);
            for (int k = 0; k < kw.length; k++) {
                if (t.indexOf(kw[k]) >= 0) {
                    o.add(t);
                    break;
                }
            }
        }
        return o;
    }

    static void save(View v) {
        if (v == null || orig.containsKey(v)) {
            return;
        }
        String t = "";
        if (v instanceof TextView) {
            CharSequence cs = ((TextView) v).getText();
            t = cs == null ? "" : cs.toString();
        }
        String s = v.getTranslationX() + "|" + v.getTranslationY() + "|" + v.getAlpha() + "|"
                + v.getVisibility() + "|" + v.getLayoutParams().width + "|" + v.getLayoutParams().height + "|" + t;
        orig.put(v, s);
    }

    public static void removeSel() {
        View v = cur();
        if (v == null || !(v.getParent() instanceof ViewGroup)) {
            return;
        }
        save(v);
        try {
            ((ViewGroup) v.getParent()).removeView(v);
        } catch (Throwable t) {
        }
        rescan();
    }

    public static void hideSel() {
        View v = cur();
        if (v == null) {
            return;
        }
        save(v);
        v.setVisibility(View.INVISIBLE);
        rescan();
    }

    public static void textSel(String s) {
        View v = cur();
        if (!(v instanceof TextView)) {
            return;
        }
        save(v);
        ((TextView) v).setText(s);
        rescan();
    }

    public static void sizeSel(int w, int h) {
        View v = cur();
        if (v == null) {
            return;
        }
        save(v);
        ViewGroup.LayoutParams p = v.getLayoutParams();
        if (p != null) {
            if (w > 0) {
                p.width = w;
            }
            if (h > 0) {
                p.height = h;
            }
            v.requestLayout();
        }
        rescan();
    }

    public static void alphaSel(float f) {
        View v = cur();
        if (v == null) {
            return;
        }
        save(v);
        v.setAlpha(f);
        rescan();
    }

    public static void restoreSel() {
        View v = cur();
        if (v == null) {
            return;
        }
        String s = orig.get(v);
        if (s == null) {
            return;
        }
        apply(v, s);
        rescan();
    }

    public static void restoreAll() {
        for (java.util.Map.Entry<View, String> en : orig.entrySet()) {
            apply(en.getKey(), en.getValue());
        }
        rescan();
    }

    static void apply(View v, String s) {
        try {
            String[] p = s.split("\\|", -1);
            v.setTranslationX(Float.parseFloat(p[0]));
            v.setTranslationY(Float.parseFloat(p[1]));
            v.setAlpha(Float.parseFloat(p[2]));
            v.setVisibility(Integer.parseInt(p[3]));
            ViewGroup.LayoutParams lp = v.getLayoutParams();
            if (lp != null) {
                lp.width = Integer.parseInt(p[4]);
                lp.height = Integer.parseInt(p[5]);
                v.requestLayout();
            }
            if (v instanceof TextView) {
                ((TextView) v).setText(p[6]);
            }
        } catch (Throwable t) {
        }
    }

    public static String text() {
        View v = cur();
        if (v instanceof TextView) {
            CharSequence c = ((TextView) v).getText();
            return c == null ? "" : c.toString();
        }
        return "";
    }

    public static String detailOf(View v) {
        if (v == null) {
            return "没选中";
        }
        StringBuilder b = new StringBuilder();
        b.append("类 ").append(v.getClass().getName()).append('\n');
        try {
            if (v.getId() != View.NO_ID) {
                b.append("id ").append(act.getResources().getResourceEntryName(v.getId())).append('\n');
            }
        } catch (Throwable t) {
        }
        int[] lo = new int[2];
        v.getLocationOnScreen(lo);
        b.append("屏幕位置 ").append(lo[0]).append(',').append(lo[1]).append('\n');
        b.append("大小 ").append(v.getWidth()).append('x').append(v.getHeight()).append('\n');
        b.append("可点 ").append(v.isClickable()).append(" 可见 ").append(v.getVisibility()).append(" 透明 ").append(v.getAlpha()).append('\n');
        b.append("父 ").append(v.getParent() == null ? "-" : v.getParent().getClass().getSimpleName()).append('\n');
        if (v instanceof TextView) {
            CharSequence c = ((TextView) v).getText();
            b.append("文字 ").append(c == null ? "" : c.toString()).append('\n');
        }
        Object tag = v.getTag();
        if (tag != null) {
            b.append("tag ").append(tag).append('\n');
        }
        return b.toString();
    }

    public static String detail() {
        return detailOf(cur());
    }

    static int all(ViewGroup g) {
        int n = 0;
        for (int i = 0; i < g.getChildCount(); i++) {
            n++;
            View c = g.getChildAt(i);
            if (c instanceof ViewGroup) {
                n += all((ViewGroup) c);
            }
        }
        return n;
    }

    public static String info() {
        View v = cur();
        if (v == null) {
            return "没选中。打开框后在屏幕上点一下控件。";
        }
        StringBuilder b = new StringBuilder();
        b.append(v.getClass().getName());
        b.append("\n位置 ").append(v.getLeft()).append(',').append(v.getTop());
        b.append("  大小 ").append(v.getWidth()).append('x').append(v.getHeight());
        b.append("\n可点 ").append(v.isClickable()).append("  透明 ").append(v.getAlpha());
        CharSequence id = null;
        try {
            if (v.getId() != View.NO_ID) {
                id = act.getResources().getResourceEntryName(v.getId());
            }
        } catch (Throwable t) {
        }
        if (id != null) {
            b.append("\nid ").append(id);
        }
        if (v instanceof TextView) {
            CharSequence cs = ((TextView) v).getText();
            b.append("\n文字 ").append(cs == null ? "" : cs);
        }
        int vis = v.getVisibility();
        b.append("\n").append(vis == 0 ? "在显示" : (vis == 4 ? "占位不可见" : "已隐藏"));
        if (v instanceof ViewGroup) {
            b.append("  子控件 ").append(all((ViewGroup) v));
        }
        try {
            Object tg = v.getTag();
            if (tg != null) {
                b.append("\ntag ").append(tg.toString());
            }
        } catch (Throwable t) {
        }
        return b.toString();
    }
}
package com.tyxy.ga;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashMap;

public class Win {

    public static class W {
        public int id;
        public String pack = "";
        public String packDir = "";
        public String title;
        public int wdp;
        public int x = 14;
        public int y = 150;
        public boolean open;
        public ArrayList<Object[]> items = new ArrayList<Object[]>();
        public FrameLayout holder;
        public ViewGroup host;
    }

    static final ArrayList<W> WS = new ArrayList<W>();
    static int seq = 1;

    static int dp(float v) {
        try {
            return (int) (v * Res.ctx().getResources().getDisplayMetrics().density + 0.5f);
        } catch (Throwable t) {
            return (int) v;
        }
    }

    static W get(int id) {
        synchronized (WS) {
            for (int i = 0; i < WS.size(); i++) {
                if (WS.get(i).id == id) {
                    return WS.get(i);
                }
            }
        }
        return null;
    }

    public static synchronized int create(String title, int wdp) {
        return create(title, wdp, "", "");
    }

    public static synchronized int create(String title, int wdp, String pack, String packDir) {
        W w = new W();
        w.id = seq++;
        w.pack = pack == null ? "" : pack;
        w.packDir = packDir == null ? "" : packDir;
        w.title = title == null ? "窗口" : title;
        w.wdp = wdp < 150 ? 150 : (wdp > 460 ? 460 : wdp);
        w.y = 150 + (WS.size() % 5) * 24;
        synchronized (WS) {
            WS.add(w);
        }
        return w.id;
    }

    public static void clear(int id) {
        W w = get(id);
        if (w == null) {
            return;
        }
        synchronized (w.items) {
            w.items.clear();
        }
        if (w.open) {
            rebuild(w);
        }
    }

    public static void text(int id, String s) {
        W w = get(id);
        if (w == null) {
            return;
        }
        synchronized (w.items) {
            w.items.add(new Object[]{"text", s});
        }
        if (w.open) {
            rebuild(w);
        }
    }

    public static void btn(int id, String label, String code) {
        W w = get(id);
        if (w == null) {
            return;
        }
        synchronized (w.items) {
            w.items.add(new Object[]{"btn", label, code == null ? "" : code});
        }
        if (w.open) {
            rebuild(w);
        }
    }

    public static void slider(int id, String label, double min, double max, double cur, String code) {
        W w = get(id);
        if (w == null) {
            return;
        }
        if (max <= min) {
            max = min + 1;
        }
        if (cur < min) {
            cur = min;
        }
        if (cur > max) {
            cur = max;
        }
        synchronized (w.items) {
            w.items.add(new Object[]{"slider", label, Double.valueOf(min), Double.valueOf(max), Double.valueOf(cur), code == null ? "" : code});
        }
        if (w.open) {
            rebuild(w);
        }
    }

    public static void sw(int id, String label, boolean on, String code) {
        W w = get(id);
        if (w == null) {
            return;
        }
        synchronized (w.items) {
            w.items.add(new Object[]{"sw", label, Boolean.valueOf(on), code == null ? "" : code});
        }
        if (w.open) {
            rebuild(w);
        }
    }

    public static void input(int id, String label, String def, String code) {
        W w = get(id);
        if (w == null) {
            return;
        }
        synchronized (w.items) {
            w.items.add(new Object[]{"input", label, def == null ? "" : def, code == null ? "" : code});
        }
        if (w.open) {
            rebuild(w);
        }
    }

    public static void setTitle(int id, String t) {
        W w = get(id);
        if (w == null) {
            return;
        }
        w.title = t;
        if (w.open) {
            rebuild(w);
        }
    }

    public static void show(int id) {
        W w = get(id);
        if (w == null) {
            return;
        }
        w.open = true;
        rebuild(w);
    }

    public static void hide(int id) {
        W w = get(id);
        if (w == null) {
            return;
        }
        w.open = false;
        detach(w);
    }

    public static void close(int id) {
        W w = get(id);
        if (w == null) {
            return;
        }
        w.open = false;
        detach(w);
        synchronized (WS) {
            WS.remove(w);
        }
    }

    public static void closeAll() {
        ArrayList<W> cp;
        synchronized (WS) {
            cp = new ArrayList<W>(WS);
            WS.clear();
        }
        for (int i = 0; i < cp.size(); i++) {
            cp.get(i).open = false;
            detach(cp.get(i));
        }
    }

    public static int openCount() {
        int n = 0;
        synchronized (WS) {
            for (int i = 0; i < WS.size(); i++) {
                if (WS.get(i).open) {
                    n++;
                }
            }
        }
        return n;
    }

    static void detach(W w) {
        try {
            if (w.holder != null && w.holder.getParent() != null) {
                ((ViewGroup) w.holder.getParent()).removeView(w.holder);
            }
        } catch (Throwable t) {
        }
        w.holder = null;
    }

    static GradientDrawable bg(int fill, int stroke, int radius, int strokeW) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radius));
        if (stroke != 0) {
            g.setStroke(dp(strokeW <= 0 ? 1 : strokeW), stroke);
        }
        return g;
    }

    static void fire(W w, String code, double v) {
        if (code == null || code.length() == 0) {
            return;
        }
        HashMap<String, Object> seed = new HashMap<String, Object>();
        seed.put("V", Double.valueOf(v));
        seed.put("W", Double.valueOf(w.id));
        if (w.pack.length() > 0) {
            seed.put("PACK", w.pack);
            seed.put("PACKDIR", w.packDir);
        }
        Vm.runPart(code, Panel.act(), seed);
    }

    static void fireStr(W w, String code, String val) {
        if (code == null || code.length() == 0) {
            return;
        }
        HashMap<String, Object> seed = new HashMap<String, Object>();
        seed.put("V", val == null ? "" : val);
        seed.put("W", Double.valueOf(w.id));
        if (w.pack.length() > 0) {
            seed.put("PACK", w.pack);
            seed.put("PACKDIR", w.packDir);
        }
        Vm.runPart(code, Panel.act(), seed);
    }

    public static void remountAll() {
        Work.ui(new Runnable() {
            public void run() {
                ArrayList<W> cp;
                synchronized (WS) {
                    cp = new ArrayList<W>(WS);
                }
                for (int i = 0; i < cp.size(); i++) {
                    W w = cp.get(i);
                    if (w.open) {
                        detach(w);
                        rebuildNow(w);
                    }
                }
            }
        });
    }

    public static void releaseAll() {
        ArrayList<W> cp;
        synchronized (WS) {
            cp = new ArrayList<W>(WS);
        }
        for (int i = 0; i < cp.size(); i++) {
            detach(cp.get(i));
        }
    }

    static void rebuild(final W w) {
        Work.ui(new Runnable() {
            public void run() {
                rebuildNow(w);
            }
        });
    }

    static void rebuildNow(final W w) {
        Activity a = Panel.act();
        if (a == null) {
            return;
        }
        try {
            ViewGroup dec = (ViewGroup) a.getWindow().getDecorView();
            detach(w);
            final FrameLayout hold = new FrameLayout(a);
            hold.setClipChildren(false);
            LinearLayout box = new LinearLayout(a);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setBackgroundDrawable(bg(0xF2121720, 0x33FFFFFF, 18, 1));
            box.setPadding(dp(12), dp(9), dp(12), dp(11));
            try {
                box.setElevation(dp(10));
            } catch (Throwable te) {
            }

            LinearLayout bar = new LinearLayout(a);
            bar.setOrientation(LinearLayout.HORIZONTAL);
            bar.setGravity(Gravity.CENTER_VERTICAL);
            TextView tt = new TextView(a);
            tt.setText(w.title);
            tt.setTextSize(13);
            tt.setTextColor(0xFFE6EEF7);
            tt.setSingleLine(true);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, -2, 1);
            bar.addView(tt, tlp);
            TextView xb = new TextView(a);
            xb.setText("✕");
            xb.setTextSize(14);
            xb.setTextColor(0xFF8EA0B6);
            xb.setPadding(dp(8), dp(2), dp(2), dp(2));
            xb.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    w.open = false;
                    detach(w);
                }
            });
            bar.addView(xb, new LinearLayout.LayoutParams(-2, -2));
            box.addView(bar, new LinearLayout.LayoutParams(-1, -2));

            View line = new View(a);
            line.setBackgroundColor(0x22FFFFFF);
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(-1, dp(1));
            llp.topMargin = dp(6);
            llp.bottomMargin = dp(4);
            box.addView(line, llp);

            synchronized (w.items) {
                for (int i = 0; i < w.items.size(); i++) {
                    Object[] it = w.items.get(i);
                    String kind = (String) it[0];
                    if ("text".equals(kind)) {
                        TextView tv = new TextView(a);
                        tv.setText(String.valueOf(it[1]));
                        tv.setTextSize(12);
                        tv.setTextColor(0xFFB9C8DA);
                        tv.setPadding(0, dp(3), 0, dp(3));
                        box.addView(tv, new LinearLayout.LayoutParams(-1, -2));
                    } else if ("btn".equals(kind)) {
                        final String code = String.valueOf(it[2]);
                        TextView bt = new TextView(a);
                        bt.setText(String.valueOf(it[1]));
                        bt.setTextSize(13);
                        bt.setTextColor(0xFF04120C);
                        bt.setGravity(Gravity.CENTER);
                        bt.setPadding(dp(10), dp(7), dp(10), dp(7));
                        bt.setBackgroundDrawable(bg(0xFF2EE6A8, 0, 11, 0));
                        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, -2);
                        blp.topMargin = dp(5);
                        bt.setOnClickListener(new View.OnClickListener() {
                            public void onClick(View v) {
                                fire(w, code, 1);
                            }
                        });
                        box.addView(bt, blp);
                    } else if ("slider".equals(kind)) {
                        final String lab = String.valueOf(it[1]);
                        final double mn = ((Double) it[2]).doubleValue();
                        final double mx = ((Double) it[3]).doubleValue();
                        final double cu = ((Double) it[4]).doubleValue();
                        final String code = String.valueOf(it[5]);
                        LinearLayout hr = new LinearLayout(a);
                        hr.setOrientation(LinearLayout.HORIZONTAL);
                        hr.setGravity(Gravity.CENTER_VERTICAL);
                        TextView lt = new TextView(a);
                        lt.setText(lab);
                        lt.setTextSize(12);
                        lt.setTextColor(0xFFB9C8DA);
                        hr.addView(lt, new LinearLayout.LayoutParams(0, -2, 1));
                        final TextView vt = new TextView(a);
                        vt.setText(trim(cu));
                        vt.setTextSize(12);
                        vt.setTextColor(0xFF2EE6A8);
                        hr.addView(vt, new LinearLayout.LayoutParams(-2, -2));
                        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-1, -2);
                        hlp.topMargin = dp(6);
                        box.addView(hr, hlp);
                        SeekBar sb = new SeekBar(a);
                        sb.setMax(1000);
                        sb.setProgress((int) Math.round((cu - mn) / (mx - mn) * 1000.0));
                        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                            public void onProgressChanged(SeekBar bar, int p, boolean fromUser) {
                                double v = mn + (mx - mn) * (p / 1000.0);
                                vt.setText(trim(v));
                            }

                            public void onStartTrackingTouch(SeekBar bar) {
                            }

                            public void onStopTrackingTouch(SeekBar bar) {
                                double v = mn + (mx - mn) * (bar.getProgress() / 1000.0);
                                fire(w, code, v);
                            }
                        });
                        box.addView(sb, new LinearLayout.LayoutParams(-1, -2));
                    } else if ("sw".equals(kind)) {
                        final String lab = String.valueOf(it[1]);
                        final boolean on = ((Boolean) it[2]).booleanValue();
                        final String code = String.valueOf(it[3]);
                        LinearLayout hr = new LinearLayout(a);
                        hr.setOrientation(LinearLayout.HORIZONTAL);
                        hr.setGravity(Gravity.CENTER_VERTICAL);
                        TextView lt = new TextView(a);
                        lt.setText(lab);
                        lt.setTextSize(12);
                        lt.setTextColor(0xFFB9C8DA);
                        hr.addView(lt, new LinearLayout.LayoutParams(0, -2, 1));
                        final TextView st = new TextView(a);
                        st.setText(on ? "开" : "关");
                        st.setTextSize(12);
                        st.setTextColor(on ? 0xFF04120C : 0xFF8EA0B6);
                        st.setGravity(Gravity.CENTER);
                        st.setPadding(dp(11), dp(4), dp(11), dp(4));
                        st.setBackgroundDrawable(bg(on ? 0xFF2EE6A8 : 0x33FFFFFF, 0x22FFFFFF, 10, 1));
                        st.setOnClickListener(new View.OnClickListener() {
                            public void onClick(View v) {
                                boolean nw = !"开".equals(st.getText().toString());
                                st.setText(nw ? "开" : "关");
                                st.setTextColor(nw ? 0xFF04120C : 0xFF8EA0B6);
                                st.setBackgroundDrawable(bg(nw ? 0xFF2EE6A8 : 0x33FFFFFF, 0x22FFFFFF, 10, 1));
                                fire(w, code, nw ? 1 : 0);
                            }
                        });
                        hr.addView(st, new LinearLayout.LayoutParams(-2, -2));
                        LinearLayout.LayoutParams hlp2 = new LinearLayout.LayoutParams(-1, -2);
                        hlp2.topMargin = dp(6);
                        box.addView(hr, hlp2);
                    } else if ("input".equals(kind)) {
                        final String lab = String.valueOf(it[1]);
                        final String def = String.valueOf(it[2]);
                        final String code = String.valueOf(it[3]);
                        TextView lt = new TextView(a);
                        lt.setText(lab);
                        lt.setTextSize(12);
                        lt.setTextColor(0xFFB9C8DA);
                        box.addView(lt, new LinearLayout.LayoutParams(-1, -2));
                        LinearLayout ir = new LinearLayout(a);
                        ir.setOrientation(LinearLayout.HORIZONTAL);
                        ir.setGravity(Gravity.CENTER_VERTICAL);
                        final EditText e = new EditText(a);
                        e.setText(def);
                        e.setTextSize(12);
                        e.setSingleLine(true);
                        ir.addView(e, new LinearLayout.LayoutParams(0, dp(34), 1));
                        TextView ok = new TextView(a);
                        ok.setText("确定");
                        ok.setTextSize(12);
                        ok.setTextColor(0xFF04120C);
                        ok.setGravity(Gravity.CENTER);
                        ok.setPadding(dp(10), dp(6), dp(10), dp(6));
                        ok.setBackgroundDrawable(bg(0xFF2EE6A8, 0, 10, 0));
                        ok.setOnClickListener(new View.OnClickListener() {
                            public void onClick(View v) {
                                fireStr(w, code, e.getText().toString());
                            }
                        });
                        ir.addView(ok, new LinearLayout.LayoutParams(-2, -2));
                        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(-1, -2);
                        ilp.topMargin = dp(5);
                        box.addView(ir, ilp);
                    }
                }
            }

            FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(dp(w.wdp), -2);
            flp.leftMargin = dp(w.x);
            flp.topMargin = dp(w.y);
            hold.addView(box, new FrameLayout.LayoutParams(-1, -2));

            final FrameLayout.LayoutParams dragLp = flp;
            bar.setOnTouchListener(new View.OnTouchListener() {
                float dx;
                float dy;

                public boolean onTouch(View v, MotionEvent e) {
                    if (e.getAction() == MotionEvent.ACTION_DOWN) {
                        dx = e.getRawX() - dragLp.leftMargin;
                        dy = e.getRawY() - dragLp.topMargin;
                        return true;
                    }
                    if (e.getAction() == MotionEvent.ACTION_MOVE) {
                        dragLp.leftMargin = (int) (e.getRawX() - dx);
                        dragLp.topMargin = (int) (e.getRawY() - dy);
                        if (dragLp.leftMargin < 0) {
                            dragLp.leftMargin = 0;
                        }
                        if (dragLp.topMargin < 0) {
                            dragLp.topMargin = 0;
                        }
                        hold.setLayoutParams(dragLp);
                        w.x = (int) (dragLp.leftMargin / dp(1));
                        w.y = (int) (dragLp.topMargin / dp(1));
                        return true;
                    }
                    return false;
                }
            });
            w.holder = hold;
            w.host = dec;
            dec.addView(hold, flp);
        } catch (Throwable t) {
            Rec.add("脚本窗口建不起来：" + t.getMessage());
        }
    }

    static String trim(double v) {
        if (Math.abs(v - Math.round(v)) < 0.0001) {
            return String.valueOf((long) Math.round(v));
        }
        String s = String.format(java.util.Locale.US, "%.2f", Double.valueOf(v));
        while (s.endsWith("0")) {
            s = s.substring(0, s.length() - 1);
        }
        if (s.endsWith(".")) {
            s = s.substring(0, s.length() - 1);
        }
        return s;
    }

    public static String dump() {
        StringBuilder sb = new StringBuilder();
        synchronized (WS) {
            for (int i = 0; i < WS.size(); i++) {
                W w = WS.get(i);
                sb.append(w.id).append(' ').append(w.title).append(w.open ? " 显示中" : " 已隐藏").append('\n');
            }
        }
        return sb.toString();
    }
}
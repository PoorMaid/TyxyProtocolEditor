package com.tyxy.ga;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Locate {

    static final Pattern NUM = Pattern.compile("(-?\\d+(?:\\.\\d+)?)");
    static final Pattern TEXT = Pattern.compile("\"text\"\\s*:\\s*\"([^\"]*)\"");

    public static double parse(String s) {
        if (s == null) {
            return Double.NaN;
        }
        String t = s.replace(",", "").replace("，", "").replace(" ", "").replace("+", "");
        Matcher m = NUM.matcher(t);
        if (!m.find()) {
            return Double.NaN;
        }
        double v;
        try {
            v = Double.parseDouble(m.group(1));
        } catch (Throwable x) {
            return Double.NaN;
        }
        int e = m.end();
        if (e < t.length()) {
            char c = t.charAt(e);
            if (c == '万') {
                v *= 10000;
            } else if (c == '亿') {
                v *= 100000000;
            } else if (c == 'k' || c == 'K' || c == '千') {
                v *= 1000;
            } else if (c == 'm' || c == 'M') {
                v *= 1000000;
            } else if (c == '%') {
                v = v / 100.0;
            }
        }
        return v;
    }

    static TextView chip(Activity a, String s, View.OnClickListener l) {
        TextView t = new TextView(a);
        t.setText(s);
        t.setTextSize(12);
        t.setTextColor(0xFF06231B);
        t.setGravity(Gravity.CENTER);
        t.setPadding((int) (a.getResources().getDisplayMetrics().density * 12), (int) (a.getResources().getDisplayMetrics().density * 8), (int) (a.getResources().getDisplayMetrics().density * 12), (int) (a.getResources().getDisplayMetrics().density * 8));
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(0xFF4CE0B3);
        g.setCornerRadius((int) (a.getResources().getDisplayMetrics().density * 9));
        t.setBackground(g);
        t.setOnClickListener(l);
        return t;
    }

    public static void fromView(Activity a, View v) {
        if (v == null) {
            Panel.toast("先选中一个控件");
            return;
        }
        if (v instanceof ImageView) {
            image(a, (ImageView) v);
            return;
        }
        String s = "";
        if (v instanceof TextView) {
            CharSequence cs = ((TextView) v).getText();
            s = cs == null ? "" : cs.toString();
        }
        if (s.trim().length() == 0) {
            generic(a, v);
            return;
        }
        fromText(a, s);
    }

    public static void fromDom(Activity a, String json) {
        if (json == null) {
            Panel.toast("先在网页里拾取一个元素");
            return;
        }
        Matcher m = TEXT.matcher(json);
        String s = m.find() ? m.group(1) : json;
        fromText(a, s);
    }

    public static void fromText(final Activity a, final String raw) {
        String s = raw == null ? "" : raw.trim();
        if (s.length() == 0) {
            Panel.toast("这段里没有内容");
            return;
        }
        final double v = parse(s);
        boolean num = !Double.isNaN(v);
        boolean txt = s.length() >= 2 && !s.matches("^[-+\\d.,\\s]*[万亿kKmM%]?$");
        if (num && txt) {
            LinearLayout l = new LinearLayout(a);
            l.setOrientation(LinearLayout.VERTICAL);
            int p = (int) (a.getResources().getDisplayMetrics().density * 14);
            l.setPadding(p, p / 2, p, 0);
            TextView t = new TextView(a);
            t.setText("这段文字里既有数字也有文字：" + (s.length() > 40 ? s.substring(0, 40) + "…" : s));
            t.setTextColor(0xFFE9F2F8);
            t.setTextSize(12);
            l.addView(t);
            LinearLayout r = new LinearLayout(a);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.addView(chip(a, "找数字 " + Mem.fmt(v), new View.OnClickListener() {
                public void onClick(View x) {
                    numeric(a, v);
                }
            }));
            r.addView(chip(a, "找整段文字", new View.OnClickListener() {
                public void onClick(View x) {
                    text(a, s);
                }
            }));
            l.addView(r);
            AlertDialog d = new AlertDialog.Builder(a).setTitle("定位什么").setView(l).setNegativeButton("取消", null).create();
            d.show();
            return;
        }
        if (num) {
            numeric(a, v);
        } else {
            text(a, s);
        }
    }

    static void numeric(final Activity a, final double v) {
        Panel.toast("按 " + Mem.fmt(v) + " 找存放它的地址…");
        Work.run(new Runnable() {
            public void run() {
                final int t = search(v);
                Panel.H.post(new Runnable() {
                    public void run() {
                        show(a, v, t);
                    }
                });
            }
        }, "tyxy-locate-num");
    }

    static void text(final Activity a, final String txt) {
        Panel.toast("在内存里找这段文字…");
        Work.run(new Runnable() {
            public void run() {
                int n = Mem.strSearch(txt, false);
                boolean wide = false;
                if (n == 0) {
                    n = Mem.strSearch(txt, true);
                    wide = n > 0;
                }
                final int c = n;
                final boolean w = wide;
                Panel.H.post(new Runnable() {
                    public void run() {
                        showText(a, txt, c, w);
                    }
                });
            }
        }, "tyxy-locate-text");
    }

    static void showText(final Activity a, final String txt, final int n, final boolean wide) {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        int p = (int) (a.getResources().getDisplayMetrics().density * 14);
        l.setPadding(p, p / 2, p, 0);
        TextView info = new TextView(a);
        info.setText(n == 0
                ? "没找到这段文字。可能是网络下发的、或者被压缩/加密过。\n换个思路：改这个字符串本身（文本页），或者用「编辑」页直接改控件文字。"
                : "找到 " + n + " 处" + (wide ? "（UTF-16）" : "（UTF-8）") + "，点一行改它。\n注意：新文字的长度不能超过原文字，超了会截断。");
        info.setTextSize(12);
        info.setTextColor(0xFFE9F2F8);
        l.addView(info);

        for (int i = 0; i < n && i < 24; i++) {
            final long ad = Mem.addr.get(i);
            TextView row = new TextView(a);
            row.setText("0x" + Long.toHexString(ad) + "   " + firstBytes(ad, wide ? txt.length() * 2 : txt.length()));
            row.setTextSize(10);
            row.setTextColor(0xFFB9CBD8);
            row.setPadding(0, p / 4, 0, p / 4);
            row.setOnClickListener(new View.OnClickListener() {
                public void onClick(View x) {
                    rewrite(a, ad, txt, wide);
                }
            });
            l.addView(row);
        }
        ScrollView sv = new ScrollView(a);
        sv.addView(l);
        AlertDialog d = new AlertDialog.Builder(a).setTitle("文字定位").setView(sv).setNegativeButton("关闭", null).create();
        d.show();
    }

    static String firstBytes(long ad, int len) {
        try {
            byte[] b = Mem.readBytes(ad, Math.min(Math.max(len, 1), 48));
            if (b == null) {
                return "";
            }
            StringBuilder s = new StringBuilder();
            for (int i = 0; i < b.length; i++) {
                int v = b[i] & 0xFF;
                if (v >= 32 && v < 127) {
                    s.append((char) v);
                } else if (v == 0) {
                    continue;
                } else {
                    s.append('.');
                }
            }
            return s.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    static void rewrite(final Activity a, final long ad, final String old, final boolean wide) {
        Pick.text(a, "改成什么", old, new Pick.Done() {
            public void ok(String s) {
                try {
                    byte[] nb = wide ? wide(s) : s.getBytes("UTF-8");
                    int cap = wide ? old.length() * 2 : old.getBytes("UTF-8").length;
                    if (nb.length > cap) {
                        Panel.toast("太长，最多 " + cap + " 字节，会被截断");
                    }
                    byte[] out = new byte[Math.min(nb.length, cap)];
                    System.arraycopy(nb, 0, out, 0, out.length);
                    Panel.toast(Mem.writeBytes(ad, out) ? "已写入 " + out.length + " 字节" : "写不进去（只读）");
                } catch (Throwable t) {
                    Panel.toast("写失败");
                }
            }
        });
    }

    static byte[] wide(String s) {
        byte[] b = new byte[s.length() * 2];
        for (int i = 0; i < s.length(); i++) {
            b[i * 2] = (byte) s.charAt(i);
            b[i * 2 + 1] = (byte) (s.charAt(i) >> 8);
        }
        return b;
    }

    static final java.util.HashMap<String, android.graphics.drawable.Drawable> ORIG = new java.util.HashMap<String, android.graphics.drawable.Drawable>();

    static void image(final Activity a, final ImageView v) {
        android.graphics.drawable.Drawable d = v.getDrawable();
        int w = d == null ? v.getWidth() : d.getIntrinsicWidth();
        int h = d == null ? v.getHeight() : d.getIntrinsicHeight();
        String key = Integer.toHexString(System.identityHashCode(v));
        if (!ORIG.containsKey(key)) {
            ORIG.put(key, d);
        }
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        int p = (int) (a.getResources().getDisplayMetrics().density * 14);
        l.setPadding(p, p / 2, p, 0);
        TextView t = new TextView(a);
        t.setText("图片控件 " + w + "×" + h + "\n类 " + v.getClass().getSimpleName() + "\n\n这一层只能换显示；要让重启后也生效，用「从资源库换」后再「永久挂 assets」——前提是这张图来自 apk 里的 assets/res，且是 Java 层读的。");
        t.setTextSize(12);
        t.setTextColor(0xFFE9F2F8);
        l.addView(t);

        LinearLayout r = new LinearLayout(a);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.addView(chip(a, "从资源库换", new View.OnClickListener() {
            public void onClick(View x) {
                pickRes(a, v, key);
            }
        }));
        r.addView(chip(a, "还原原图", new View.OnClickListener() {
            public void onClick(View x) {
                android.graphics.drawable.Drawable o = ORIG.get(key);
                if (o != null) {
                    v.setImageDrawable(o);
                    Panel.toast("已还原");
                }
            }
        }));
        l.addView(r);
        LinearLayout r2 = new LinearLayout(a);
        r2.setOrientation(LinearLayout.HORIZONTAL);
        r2.addView(chip(a, "复制控件信息", new View.OnClickListener() {
            public void onClick(View x) {
                Io.copy(a, Edit.detailOf(v));
                Panel.toast("已复制");
            }
        }));
        l.addView(r2);

        ScrollView sv = new ScrollView(a);
        sv.addView(l);
        new AlertDialog.Builder(a).setTitle("图片定位").setView(sv).setNegativeButton("关闭", null).show();
    }

    static void pickRes(final Activity a, final ImageView v, final String key) {
        final java.util.ArrayList<String> ls = Res.list();
        if (ls.isEmpty()) {
            Panel.toast("资源库是空的，先去「资源」页导入");
            return;
        }
        String[] names = new String[ls.size()];
        for (int i = 0; i < ls.size(); i++) {
            names[i] = ls.get(i);
        }
        new AlertDialog.Builder(a)
                .setTitle("选一张图")
                .setItems(names, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface di, int w) {
                        String nm = names[w];
                        String path = Res.name(nm);
                        try {
                            android.graphics.Bitmap bm = android.graphics.BitmapFactory.decodeFile(Res.file(path).getAbsolutePath());
                            if (bm == null) {
                                Panel.toast("不是图片，或者解不出来");
                                return;
                            }
                            ORIG.put(key, v.getDrawable());
                            v.setImageBitmap(bm);
                            Panel.toast("已换，重启会恢复原图");
                        } catch (Throwable t) {
                            Panel.toast("换图失败");
                        }
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    static void generic(final Activity a, final View v) {
        String info = Edit.detailOf(v);
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        int p = (int) (a.getResources().getDisplayMetrics().density * 14);
        l.setPadding(p, p / 2, p, 0);
        TextView t = new TextView(a);
        t.setText(info);
        t.setTextSize(11);
        t.setTextColor(0xFFD6E4EF);
        t.setTextIsSelectable(true);
        l.addView(t);
        LinearLayout r = new LinearLayout(a);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.addView(chip(a, "复制信息", new View.OnClickListener() {
            public void onClick(View x) {
                Io.copy(a, Edit.detailOf(v));
                Panel.toast("已复制");
            }
        }));
        l.addView(r);
        ScrollView sv = new ScrollView(a);
        sv.addView(l);
        new AlertDialog.Builder(a).setTitle("控件信息").setView(sv).setNegativeButton("关闭", null).show();
    }

    static final int[] TS = {Mem.INT, Mem.FLOAT, Mem.DOUBLE};
    static final int[] HITS = new int[3];

    static int search(double v) {
        for (int i = 0; i < 3; i++) {
            HITS[i] = 0;
        }
        int bestT = Mem.INT;
        int bestN = -1;
        int lastT = Mem.INT;
        int lastIdx = -1;
        for (int i = 0; i < TS.length; i++) {
            Mem.start(TS[i], v, 0, 0, false);
            waitDone();
            int n = Mem.addr.size();
            HITS[i] = n;
            lastT = TS[i];
            lastIdx = i;
            if (n > 0 && (bestN < 0 || n < bestN)) {
                bestN = n;
                bestT = TS[i];
                if (n <= 40) {
                    break;
                }
            }
        }
        int bi = 0;
        for (int i = 0; i < TS.length; i++) {
            if (TS[i] == bestT) {
                bi = i;
            }
        }
        if (bi != lastIdx && HITS[bi] > 0) {
            Mem.start(bestT, v, 0, 0, false);
            waitDone();
        }
        return bestT;
    }

    static String distText() {
        String r = "";
        for (int i = 0; i < TS.length; i++) {
            r = r + (i == 0 ? "" : " · ") + Mem.name(TS[i]) + " " + HITS[i];
        }
        return r;
    }

    static void rescan(final Activity a, final double v, final int t) {
        Panel.toast("按 " + Mem.name(t) + " 重搜…");
        Work.run(new Runnable() {
            public void run() {
                Mem.start(t, v, 0, 0, false);
                waitDone();
                final int n = Mem.addr.size();
                Panel.H.post(new Runnable() {
                    public void run() {
                        if (n == 0) {
                            Panel.toast(Mem.name(t) + " 下没找到");
                            return;
                        }
                        show(a, v, t);
                    }
                });
            }
        }, "tyxy-loc-rescan");
    }

    static void probe(final Activity a, final double v, final int type, final int idx) {
        final int n = Mem.addr.size();
        if (n == 0) {
            Panel.toast("没有候选地址");
            return;
        }
        if (idx >= n) {
            Panel.toast("试完 " + n + " 条都不对：可能是服务器值、或加密过。试「异或加密值搜索」或未知值路线");
            return;
        }
        final long ad = Mem.addr.get(idx);
        final double old = Mem.peek(ad, type);
        final double nv = v + 137;
        if (!Mem.write(ad, type, nv)) {
            new AlertDialog.Builder(a)
                    .setTitle("第 " + (idx + 1) + " / " + n + " 条")
                    .setMessage("0x" + Long.toHexString(ad) + " 写不进去（只读页），跳过。")
                    .setPositiveButton("下一条", new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int w) {
                            probe(a, v, type, idx + 1);
                        }
                    })
                    .setNegativeButton("停", null)
                    .show();
            return;
        }
        Mem.freeze(ad, type, nv);
        new AlertDialog.Builder(a)
                .setTitle("第 " + (idx + 1) + " / " + n + " 条 · 已临时改成 " + Mem.fmt(nv))
                .setMessage("0x" + Long.toHexString(ad)
                        + "\n原值 " + Mem.fmt(old) + " → 临时 " + Mem.fmt(nv) + "（已临时锁住，游戏抢不回去）"
                        + "\n\n现在回游戏看一眼：屏幕上那个数字跟着变了吗？\n变了=就是它（我改回原值、锁住、存进地址簿）；没变=我立刻改回去换下一条。")
                .setPositiveButton("变了，就是它", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        Mem.unfreeze(ad);
                        Mem.write(ad, type, old);
                        Mem.keepOnly(ad, type);
                        Mem.freezeResults();
                        Book.add(a, "定位 " + Mem.fmt(v), ad, type);
                        Panel.toast("锁定 0x" + Long.toHexString(ad) + "，已存地址簿");
                        Panel.tab = Panel.T_MEM;
                        Panel.render();
                    }
                })
                .setNeutralButton("没变，下一条", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        Mem.unfreeze(ad);
                        Mem.write(ad, type, old);
                        probe(a, v, type, idx + 1);
                    }
                })
                .setNegativeButton("先停", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        Mem.unfreeze(ad);
                        Mem.write(ad, type, old);
                        Panel.toast("已解锁并改回原值");
                    }
                })
                .show();
    }

    static void waitDone() {
        int g = 0;
        while (Mem.state == Mem.RUN && g < 1200) {
            try {
                Thread.sleep(50);
            } catch (Throwable t) {
            }
            g++;
        }
        if (Mem.state == Mem.RUN) {
            Mem.stop();
            int k = 0;
            while (Mem.state == Mem.RUN && k < 200) {
                try {
                    Thread.sleep(50);
                } catch (Throwable t) {
                }
                k++;
            }
        }
    }

    static void show(final Activity a, final double v, final int type) {
        final int n = Mem.addr.size();
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        int p = (int) (a.getResources().getDisplayMetrics().density * 14);
        l.setPadding(p, p / 2, p, 0);

        TextView info = new TextView(a);
        info.setText(n == 0
                ? "没找到。数值可能在服务器、或者不是按整数/浮点存在，也可能被压缩过。\n换个思路：用「数据」页建快照，花一次金币再点「变了」，或者用内存页的「异或加密值搜索」。"
                : ("找到 " + n + " 条候选（现在按 " + Mem.name(type) + "）。\n三种类型的命中：" + distText()
                        + "\n命中最少的那个类型，往往才是游戏真实用的类型。\n\n最快的路是「逐条试探」：我临时改一条，你看屏幕变没变，变了就锁定，没变我改回去换下一条。比反复「再筛」快得多，也不会写坏无关数据。"));
        info.setTextSize(12);
        info.setTextColor(0xFFE9F2F8);
        info.setLineSpacing(p / 8, 1f);
        l.addView(info);

        LinearLayout r1 = new LinearLayout(a);
        r1.setOrientation(LinearLayout.HORIZONTAL);
        if (n > 0) {
            r1.addView(chip(a, "逐条试探", new View.OnClickListener() {
                public void onClick(View x) {
                    probe(a, v, type, 0);
                }
            }));
            r1.addView(chip(a, "我改过了，再筛", new View.OnClickListener() {
                public void onClick(View x) {
                    refine(a, v, type, 5);
                }
            }));
        }
        l.addView(r1);

        LinearLayout r2 = new LinearLayout(a);
        r2.setOrientation(LinearLayout.HORIZONTAL);
        if (n > 0) {
            r2.addView(chip(a, "没变", new View.OnClickListener() {
                public void onClick(View x) {
                    refine(a, v, type, 4);
                }
            }));
            r2.addView(chip(a, "改+锁", new View.OnClickListener() {
                public void onClick(final View x) {
                    if (n > 30) {
                        new AlertDialog.Builder(a)
                                .setTitle("候选还有 " + n + " 条")
                                .setMessage("一次写 " + n + " 个地址，很可能把无关数据一起改掉（界面错乱、存档坏）。\n建议先用「逐条试探」或「改了再筛」缩到 30 条以内。")
                                .setPositiveButton("仍然全改", new DialogInterface.OnClickListener() {
                                    public void onClick(DialogInterface d, int w) {
                                        allWrite(a, v);
                                    }
                                })
                                .setNegativeButton("先缩范围", null)
                                .show();
                        return;
                    }
                    allWrite(a, v);
                }
            }));
            r2.addView(chip(a, "锁定原值", new View.OnClickListener() {
                public void onClick(View x) {
                    int k = Mem.freezeResults();
                    Panel.toast("已锁 " + k + " 条");
                }
            }));
        }
        l.addView(r2);

        LinearLayout r3 = new LinearLayout(a);
        r3.setOrientation(LinearLayout.HORIZONTAL);
        r3.addView(chip(a, "去内存页", new View.OnClickListener() {
            public void onClick(View x) {
                Panel.tab = Panel.T_MEM;
                Panel.render();
            }
        }));
        r3.addView(chip(a, "异或搜索", new View.OnClickListener() {
            public void onClick(View x) {
                Panel.xorDlg();
            }
        }));
        l.addView(r3);

        ScrollView sv = new ScrollView(a);
        sv.addView(l);
        try {
            new AlertDialog.Builder(a)
                    .setTitle("定位原始数值")
                    .setView(sv)
                    .setNegativeButton("关闭", null)
                    .show();
        } catch (Throwable t) {
        }
    }

    static void allWrite(Activity a, double v) {
        Pick.num(a, "改成并锁住", Mem.vals.size() == 0 ? v : Mem.vals.get(0), new Pick.Done() {
            public void ok(String s) {
                Mem.editFreezeAll(Locate.parse(s));
                Panel.toast("已写并锁 " + Mem.frozenCount() + " 条");
            }
        });
    }

    static void refine(final Activity a, final double v, final int type, final int mode) {
        Panel.toast("筛选中…");
        Work.run(new Runnable() {
            public void run() {
                Mem.start(type, 0, 0, mode, true);
                waitDone();
                Panel.H.post(new Runnable() {
                    public void run() {
                        show(a, v, type);
                    }
                });
            }
        }, "tyxy-loc-refine");
    }

    public static void fromString(final String raw) {
        if (raw == null || raw.trim().length() == 0) {
            Panel.toast("先选中带文字的控件");
            return;
        }
        Work.run(new Runnable() {
            public void run() {
                final int n = Mem.strSearch(raw.trim(), false);
                Panel.H.post(new Runnable() {
                    public void run() {
                        Panel.toast("字符串命中 " + n + " 处，去「内存」页看");
                        Panel.tab = Panel.T_MEM;
                        Panel.render();
                    }
                });
            }
        }, "tyxy-loc-str");
    }
}
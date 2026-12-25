package com.tyxy.ga;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class Pick {

    public interface Done {
        void ok(String v);
    }

    public static final ArrayList<String> WORDS = new ArrayList<String>();

    static int dp(Activity a, int v) {
        return (int) (a.getResources().getDisplayMetrics().density * v + 0.5f);
    }

    static TextView chip(Activity a, String s, View.OnClickListener l) {
        TextView t = new TextView(a);
        t.setText(s);
        t.setTextSize(12);
        t.setTextColor(0xFFE9F2F8);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(a, 10), dp(a, 6), dp(a, 10), dp(a, 6));
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(0xFF1B2A36);
        g.setCornerRadius(dp(a, 8));
        g.setStroke(dp(a, 1), 0xFF2C4356);
        t.setBackground(g);
        t.setOnClickListener(l);
        return t;
    }

    static LinearLayout wrap(Activity a) {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(a, 14), dp(a, 8), dp(a, 14), 0);
        return l;
    }

    static LinearLayout line(Activity a) {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.HORIZONTAL);
        return l;
    }

    static HorizontalScrollView scroller(Activity a, LinearLayout in) {
        HorizontalScrollView h = new HorizontalScrollView(a);
        h.setHorizontalScrollBarEnabled(false);
        h.addView(in);
        return h;
    }

    static EditText box(Activity a, String v, boolean num) {
        EditText e = new EditText(a);
        e.setText(v);
        e.setTextSize(16);
        e.setSingleLine(true);
        if (num) {
            e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        }
        return e;
    }

    static String clean(double v) {
        if (v == (long) v) {
            return String.valueOf((long) v);
        }
        return String.valueOf(v);
    }

    static File file(Activity a) {
        File d = new File(a.getFilesDir(), "tyxy");
        if (!d.exists()) {
            d.mkdirs();
        }
        return new File(d, "words.txt");
    }

    public static void loadWords(Activity a) {
        WORDS.clear();
        try {
            File f = file(a);
            if (!f.exists()) {
                WORDS.add("欢迎回来");
                WORDS.add("管理员");
                WORDS.add("无限金币");
                return;
            }
            byte[] d = new byte[(int) f.length()];
            FileInputStream fi = new FileInputStream(f);
            fi.read(d);
            fi.close();
            String[] ls = new String(d, "UTF-8").split("\n");
            for (int i = 0; i < ls.length; i++) {
                if (ls[i].trim().length() > 0) {
                    WORDS.add(ls[i].trim());
                }
            }
        } catch (Throwable t) {
        }
    }

    public static void saveWords(Activity a) {
        try {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < WORDS.size(); i++) {
                b.append(WORDS.get(i)).append('\n');
            }
            FileOutputStream fo = new FileOutputStream(file(a));
            fo.write(b.toString().getBytes("UTF-8"));
            fo.flush();
            fo.close();
        } catch (Throwable t) {
        }
    }

    public static void addWord(Activity a, String w) {
        if (w == null || w.trim().length() == 0) {
            return;
        }
        for (int i = 0; i < WORDS.size(); i++) {
            if (WORDS.get(i).equals(w.trim())) {
                return;
            }
        }
        WORDS.add(w.trim());
        saveWords(a);
    }

    static void show(Activity a, String title, LinearLayout body, final EditText e, final Done d, final String tip) {
        ScrollView s = new ScrollView(a);
        s.addView(body);
        body.addView(e);
        if (tip != null && tip.length() > 0) {
            TextView t = new TextView(a);
            t.setText(tip);
            t.setTextSize(10);
            t.setTextColor(0xFF7E93A5);
            t.setPadding(0, dp(a, 6), 0, 0);
            body.addView(t);
        }
        try {
            new AlertDialog.Builder(a)
                    .setTitle(title)
                    .setView(s)
                    .setPositiveButton("确定", new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface di, int w) {
                            d.ok(e.getText().toString());
                        }
                    })
                    .setNegativeButton("取消", null)
                    .show();
        } catch (Throwable t) {
        }
    }

    public static void num(Activity a, String title, double cur, final Done d) {
        final EditText e = box(a, clean(cur), true);
        LinearLayout body = wrap(a);
        LinearLayout r1 = line(a);
        int[] step = {-1000, -100, -10, -1, 1, 10, 100, 1000};
        for (int i = 0; i < step.length; i++) {
            final int s = step[i];
            TextView c = chip(a, (s > 0 ? "+" : "") + s, new View.OnClickListener() {
                public void onClick(View v) {
                    e.setText(clean(parse(e.getText().toString()) + s));
                }
            });
            r1.addView(c);
            LinearLayout.LayoutParams p = (LinearLayout.LayoutParams) c.getLayoutParams();
            p.setMargins(0, 0, dp(a, 6), 0);
            c.setLayoutParams(p);
        }
        body.addView(scroller(a, r1));

        LinearLayout r2 = line(a);
        r2.addView(chip(a, "×2", new View.OnClickListener() {
            public void onClick(View v) {
                e.setText(clean(parse(e.getText().toString()) * 2));
            }
        }));
        r2.addView(chip(a, "÷2", new View.OnClickListener() {
            public void onClick(View v) {
                e.setText(clean(parse(e.getText().toString()) / 2));
            }
        }));
        r2.addView(chip(a, "×10", new View.OnClickListener() {
            public void onClick(View v) {
                e.setText(clean(parse(e.getText().toString()) * 10));
            }
        }));
        r2.addView(chip(a, "满值", new View.OnClickListener() {
            public void onClick(View v) {
                double m = 999999;
                for (int i = 0; i < Mem.vals.size(); i++) {
                    double x = Mem.vals.get(i);
                    if (x > m) {
                        m = x;
                    }
                }
                e.setText(clean(m));
            }
        }));
        r2.addView(chip(a, "当前值", new View.OnClickListener() {
            public void onClick(View v) {
                if (!Mem.vals.isEmpty()) {
                    e.setText(clean(Mem.vals.get(0)));
                }
            }
        }));
        r2.addView(chip(a, "随机", new View.OnClickListener() {
            public void onClick(View v) {
                e.setText(String.valueOf(Touch.rand(1000, 999999)));
            }
        }));
        r2.addView(chip(a, "清零", new View.OnClickListener() {
            public void onClick(View v) {
                e.setText("0");
            }
        }));
        body.addView(scroller(a, r2));
        show(a, title, body, e, d, "改完点「确定」；要改完直接锁住，用页面上的「改+锁」。");
    }

    public static void text(Activity a, String title, String cur, final Done d) {
        loadWords(a);
        final EditText e = box(a, cur == null ? "" : cur, false);
        LinearLayout body = wrap(a);
        LinearLayout r1 = line(a);
        r1.addView(chip(a, "剪贴板", new View.OnClickListener() {
            public void onClick(View v) {
                String s = Io.paste(a);
                if (s != null && s.length() > 0) {
                    e.setText(s);
                }
            }
        }));
        r1.addView(chip(a, "现在", new View.OnClickListener() {
            public void onClick(View v) {
                e.setText(new SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(new Date()));
            }
        }));
        r1.addView(chip(a, "今天", new View.OnClickListener() {
            public void onClick(View v) {
                e.setText(new SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(new Date()));
            }
        }));
        r1.addView(chip(a, "明天", new View.OnClickListener() {
            public void onClick(View v) {
                e.setText(new SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(new Date(System.currentTimeMillis() + 86400000L)));
            }
        }));
        r1.addView(chip(a, "昨天", new View.OnClickListener() {
            public void onClick(View v) {
                e.setText(new SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(new Date(System.currentTimeMillis() - 86400000L)));
            }
        }));
        body.addView(scroller(a, r1));

        if (!WORDS.isEmpty()) {
            LinearLayout r2 = line(a);
            for (int i = 0; i < WORDS.size(); i++) {
                final String w = WORDS.get(i);
                r2.addView(chip(a, w, new View.OnClickListener() {
                    public void onClick(View v) {
                        e.setText(w);
                    }
                }));
            }
            body.addView(scroller(a, r2));
        }
        LinearLayout r3 = line(a);
        r3.addView(chip(a, "+ 存为词条", new View.OnClickListener() {
            public void onClick(View v) {
                addWord(a, e.getText().toString());
                e.setText(e.getText().toString());
            }
        }));
        r3.addView(chip(a, "清空", new View.OnClickListener() {
            public void onClick(View v) {
                e.setText("");
            }
        }));
        body.addView(r3);
        show(a, title, body, e, d, "存成词条的会一直留着，下次点一下就填进去。");
    }

    public static void color(Activity a, String title, String cur, final Done d) {
        final EditText e = box(a, cur == null ? "#FFFFFF" : cur, false);
        LinearLayout body = wrap(a);
        final String[] cs = {"#FFFFFF", "#000000", "#FF3B30", "#FF9500", "#FFCC00", "#34C759", "#00C7BE", "#32ADE6", "#007AFF", "#5856D6", "#AF52DE", "#FF2D55", "#4CE0B3", "#7E93A5"};
        LinearLayout r1 = line(a);
        LinearLayout r2 = line(a);
        for (int i = 0; i < cs.length; i++) {
            final String c = cs[i];
            TextView t = new TextView(a);
            t.setText("  ");
            t.setBackgroundColor(Color.parseColor(c));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(a, 34), dp(a, 34));
            p.setMargins(0, 0, dp(a, 6), dp(a, 6));
            t.setLayoutParams(p);
            t.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    e.setText(c);
                }
            });
            if (i < 7) {
                r1.addView(t);
            } else {
                r2.addView(t);
            }
        }
        body.addView(r1);
        body.addView(r2);
        show(a, title, body, e, d, "取色不一定要填色板值，十六进制 ARGB 也行。");
    }

    static double parse(String s) {
        try {
            return Double.parseDouble(s.trim());
        } catch (Throwable t) {
            return 0;
        }
    }
}
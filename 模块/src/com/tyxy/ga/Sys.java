package com.tyxy.ga;

import android.app.Activity;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

public class Sys {

    static View layer;
    static TextView info;
    static LinearLayout card;
    public static volatile boolean on;
    public static volatile boolean pass = true;
    public static volatile float alpha = 1f;

    public static boolean isOn() {
        return on && layer != null;
    }

    static int dp(float d) {
        try {
            return (int) (d * Panel.act.getResources().getDisplayMetrics().density + 0.5f);
        } catch (Throwable t) {
            return (int) d;
        }
    }

    public static String status() {
        if (!isOn()) {
            return "没开";
        }
        return "全屏层接管中 · " + (pass ? "卡片外点击转给游戏" : "卡片外点击被吞") + " · 卡片" + (alpha < 0.6f ? "半透明" : "不透明");
    }

    public static String hint() {
        return "这一层直接挂在当前应用的窗口上，不申请悬浮窗权限，所以你打字、点按钮都是真的生效，不是假的覆盖层。卡片以外的地方，你点一下就等于点游戏一下（按下抬起整组派发，走的是 Tap 的三条通道）。玩的时候想让它别挡视线就点半透明。";
    }

    public static boolean toggle() {
        if (isOn()) {
            hide();
            return false;
        }
        return show();
    }

    public static boolean show() {
        Activity a = Panel.act;
        if (a == null) {
            return false;
        }
        ViewGroup d = null;
        try {
            d = a.getWindow() == null ? null : (ViewGroup) a.getWindow().getDecorView();
        } catch (Throwable t) {
            d = null;
        }
        if (d == null) {
            return false;
        }
        hide();
        final LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0x00000000);
        root.setClickable(true);
        root.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View v, MotionEvent e) {
                if (!pass) {
                    return true;
                }
                if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                    boolean r = Tap.tap(e.getRawX(), e.getRawY());
                    say((r ? "已点 " : "没点成 ") + (int) e.getRawX() + "," + (int) e.getRawY());
                }
                return true;
            }
        });

        card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(10), dp(8), dp(10), dp(8));
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xE60B1116);
        g.setCornerRadius(dp(10));
        g.setStroke(dp(1), 0xFF2E6A55);
        card.setBackground(g);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
        clp.leftMargin = dp(8);
        clp.rightMargin = dp(8);
        clp.topMargin = dp(54);
        root.addView(card, clp);

        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView tt = new TextView(a);
        tt.setText("系统层");
        tt.setTextColor(0xFF3FE0B0);
        tt.setTextSize(13f);
        head.addView(tt, new LinearLayout.LayoutParams(0, -2, 1));
        TextView close = new TextView(a);
        close.setText("关闭");
        close.setTextColor(0xFFFF9A8A);
        close.setTextSize(11f);
        close.setPadding(dp(8), dp(4), dp(4), dp(4));
        close.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                hide();
            }
        });
        head.addView(close);
        card.addView(head);

        TextView sub = new TextView(a);
        sub.setText("卡片外点一下 = 点游戏一下；输入框能直接打字");
        sub.setTextColor(0xFF8FA3B0);
        sub.setTextSize(9f);
        sub.setPadding(0, dp(2), 0, dp(4));
        card.addView(sub);

        final EditText in = new EditText(a);
        in.setHint("x,y 或 一段脚本");
        in.setTextColor(0xFFE6F1F5);
        in.setHintTextColor(0xFF5F7280);
        in.setTextSize(11f);
        in.setSingleLine(true);
        in.setInputType(InputType.TYPE_CLASS_TEXT);
        in.setBackgroundColor(0x33000000);
        in.setPadding(dp(6), dp(2), dp(6), dp(2));
        card.addView(in, new LinearLayout.LayoutParams(-1, dp(34)));

        LinearLayout r1 = new LinearLayout(a);
        r1.setOrientation(LinearLayout.HORIZONTAL);
        r1.setPadding(0, dp(5), 0, 0);
        r1.addView(mk("点", new View.OnClickListener() {
            public void onClick(View v) {
                String s = in.getText().toString();
                boolean r = Tap.tapText(s);
                say(r ? "点了 " + s : "点不下去，看看 Tap 那行的原因");
            }
        }), lp(1));
        r1.addView(mk("跑", new View.OnClickListener() {
            public void onClick(View v) {
                String s = in.getText().toString();
                try {
                    Vm.run(s, Panel.act);
                    say("脚本已交给引擎执行");
                } catch (Throwable t) {
                    say("脚本出错：" + t.getMessage());
                }
            }
        }), lp(1));
        card.addView(r1);

        LinearLayout r2 = new LinearLayout(a);
        r2.setOrientation(LinearLayout.HORIZONTAL);
        r2.setPadding(0, dp(5), 0, 0);
        r2.addView(mk("转发/吞掉", new View.OnClickListener() {
            public void onClick(View v) {
                pass = !pass;
                say(pass ? "卡片外点击转给游戏" : "卡片外点击被吞掉");
            }
        }), lp(1));
        r2.addView(mk("透明度", new View.OnClickListener() {
            public void onClick(View v) {
                alpha = alpha > 0.6f ? 0.45f : 1f;
                try {
                    card.setAlpha(alpha);
                } catch (Throwable t) {
                }
                say(alpha < 0.6f ? "卡片半透明" : "卡片不透明");
            }
        }), lp(1));
        card.addView(r2);

        info = new TextView(a);
        info.setText(Tap.text());
        info.setTextColor(0xFF8FD3FF);
        info.setTextSize(9f);
        info.setPadding(0, dp(5), 0, 0);
        card.addView(info);

        try {
            d.addView(root, new ViewGroup.LayoutParams(-1, -1));
            layer = root;
            on = true;
            Cfg.put("syslayer", "1");
            return true;
        } catch (Throwable t) {
            layer = null;
            on = false;
            return false;
        }
    }

    static LinearLayout.LayoutParams lp(int w) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(30), w);
        p.rightMargin = dp(4);
        return p;
    }

    static TextView mk(String s, View.OnClickListener l) {
        TextView v = new TextView(Panel.act);
        v.setText(s);
        v.setTextColor(0xFF06231B);
        v.setTextSize(11f);
        v.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFF3FE0B0);
        g.setCornerRadius(dp(7));
        v.setBackground(g);
        v.setOnClickListener(l);
        return v;
    }

    static void say(String s) {
        try {
            if (info != null) {
                info.setText(s);
            }
        } catch (Throwable t) {
        }
    }

    public static void hide() {
        try {
            if (layer != null && layer.getParent() instanceof ViewGroup) {
                ((ViewGroup) layer.getParent()).removeView(layer);
            }
        } catch (Throwable t) {
        }
        layer = null;
        on = false;
        info = null;
        card = null;
        Cfg.put("syslayer", "0");
    }
}
package com.tyxy.box;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

public class DevUi {

    public interface Done {
        void ok(String s);
    }

    public static void input(final Activity a, String title, String hint, String cur, final Done done) {
        final Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        int pad = (int) (16 * a.getResources().getDisplayMetrics().density + 0.5f);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF16281F, 0xFF0C1A15});
        bg.setCornerRadius(pad + 6);
        col.setBackground(bg);
        col.setPadding(pad, pad, pad, pad);
        TextView t = new TextView(a);
        t.setText(title);
        t.setTextColor(0xFFEAF7F2);
        t.setTextSize(15);
        col.addView(t);
        final EditText ed = new EditText(a);
        ed.setHint(hint);
        ed.setSingleLine(true);
        ed.setInputType(InputType.TYPE_CLASS_TEXT);
        ed.setText(cur == null ? "" : cur);
        ed.setTextSize(15);
        ed.setTextColor(0xFFEAF7F2);
        ed.setHintTextColor(0xFF6E8F82);
        GradientDrawable eb = new GradientDrawable();
        eb.setColor(0xFF0E2019);
        eb.setCornerRadius(pad - 2);
        ed.setBackground(eb);
        ed.setPadding(pad - 4, pad - 6, pad - 4, pad - 6);
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(-1, -2);
        elp.setMargins(0, pad - 4, 0, pad - 2);
        col.addView(ed, elp);
        LinearLayout bar = new LinearLayout(a);
        bar.setGravity(Gravity.END);
        TextView c = new TextView(a);
        c.setText("取消");
        c.setTextColor(0xFF87A99C);
        c.setTextSize(13);
        c.setPadding(pad, pad - 6, pad, pad - 6);
        c.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                d.dismiss();
            }
        });
        bar.addView(c);
        TextView o = new TextView(a);
        o.setText("确定");
        o.setTextColor(a.getSharedPreferences("box", 0).getInt("ac", 0xFF35D6A4) & 0xFF000000 | 0x00101010);
        o.setTextSize(13);
        o.setPadding(pad + 10, pad - 6, pad + 10, pad - 6);
        int kac = a.getSharedPreferences("box", 0).getInt("ac", 0xFF35D6A4);
        int kac2 = a.getSharedPreferences("box", 0).getInt("ac2", 0xFF1BA37C);
        GradientDrawable ob = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{kac, kac2});
        ob.setCornerRadius(pad - 2);
        o.setBackground(ob);
        o.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String s = ed.getText() == null ? "" : ed.getText().toString().trim();
                d.dismiss();
                if (done != null) {
                    done.ok(s);
                }
            }
        });
        bar.addView(o);
        col.addView(bar);
        d.setContentView(col);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawableResource(android.R.color.transparent);
            w.setLayout((int) (300 * a.getResources().getDisplayMetrics().density), -2);
        }
        d.show();
    }
}
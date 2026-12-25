package com.tyxy.ga;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.ArrayList;

public class Txt {

    static final android.os.Handler H = new android.os.Handler(android.os.Looper.getMainLooper());
    static volatile boolean lockOn;
    static String lockText = "";
    static final Runnable LOCK = new Runnable() {
        public void run() {
            if (!lockOn) {
                return;
            }
            try {
                for (int i = 0; i < VS.size(); i++) {
                    TextView t = VS.get(i);
                    if (t != null && !lockText.equals(String.valueOf(t.getText()))) {
                        t.setText(lockText);
                    }
                }
            } catch (Throwable t) {
            }
            H.postDelayed(this, 400);
        }
    };

    public static void lockAll(String s) {
        lockText = s;
        if (!lockOn) {
            lockOn = true;
            H.post(LOCK);
        }
    }

    public static void unlock() {
        lockOn = false;
    }

    public static boolean locked() {
        return lockOn;
    }

    public static final ArrayList<TextView> VS = new ArrayList<TextView>();
    public static final ArrayList<String> OLD = new ArrayList<String>();

    public static void clean() {
        VS.clear();
        OLD.clear();
        lockOn = false;
    }

    public static int scan(Activity a) {
        VS.clear();
        OLD.clear();
        if (a == null) {
            return 0;
        }
        try {
            android.view.View root = a.findViewById(android.R.id.content);
            walk(root == null ? a.getWindow().getDecorView() : root, 0);
        } catch (Throwable t) {
        }
        return VS.size();
    }

    static void walk(View v, int d) {
        if (v == null || d > 40 || VS.size() > 400) {
            return;
        }
        if (Panel.wrap != null && v == Panel.wrap) {
            return;
        }
        if (v instanceof TextView) {
            CharSequence cs;
            try {
                cs = ((TextView) v).getText();
            } catch (Throwable t) {
                cs = null;
            }
            String s = cs == null ? "" : cs.toString();
            if (s.length() > 0) {
                VS.add((TextView) v);
                OLD.add(s);
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                walk(g.getChildAt(i), d + 1);
            }
        }
    }

    public static void set(int i, String s) {
        if (i < 0 || i >= VS.size()) {
            return;
        }
        try {
            VS.get(i).setText(s);
        } catch (Throwable t) {
        }
    }

    public static void setAll(String s) {
        for (int i = 0; i < VS.size(); i++) {
            set(i, s);
        }
    }

    public static String at(int i) {
        if (i < 0 || i >= VS.size()) {
            return "";
        }
        try {
            CharSequence cs = VS.get(i).getText();
            return cs == null ? "" : cs.toString();
        } catch (Throwable t) {
            return "";
        }
    }
}
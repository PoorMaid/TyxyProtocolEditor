package com.tyxy.ga;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;

public class Ui {

    static final Handler H = new Handler(Looper.getMainLooper());

    public static final ArrayList<View> CLICK = new ArrayList<View>();
    public static final ArrayList<String> TEXTS = new ArrayList<String>();

    public static int scan(Activity a) {
        CLICK.clear();
        TEXTS.clear();
        if (a == null) {
            return 0;
        }
        View root = null;
        try {
            root = a.findViewById(android.R.id.content);
        } catch (Throwable t) {
        }
        if (root == null) {
            try {
                root = a.getWindow().getDecorView();
            } catch (Throwable t) {
                return 0;
            }
        }
        walk(root, 0);
        return TEXTS.size();
    }

    static void walk(View v, int d) {
        if (v == null || d > 40 || TEXTS.size() > 500) {
            return;
        }
        if (v instanceof TextView) {
            CharSequence cs = null;
            try {
                cs = ((TextView) v).getText();
            } catch (Throwable t) {
            }
            String s = cs == null ? "" : cs.toString().trim();
            if (s.length() > 0 && s.length() < 60) {
                TEXTS.add(s);
                CLICK.add(v);
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                walk(g.getChildAt(i), d + 1);
            }
        }
    }

    public static boolean clickText(String s) {
        if (s == null || s.length() == 0) {
            return false;
        }
        for (int i = 0; i < TEXTS.size(); i++) {
            String t = TEXTS.get(i);
            if (t.equals(s) || t.contains(s)) {
                View v = CLICK.get(i);
                if (fire(v)) {
                    return true;
                }
            }
        }
        return false;
    }

    static boolean fire(final View v) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            return fire0(v);
        }
        final boolean[] r = new boolean[]{false};
        final CountDownLatch l = new CountDownLatch(1);
        H.post(new Runnable() {
            public void run() {
                try {
                    r[0] = fire0(v);
                } catch (Throwable t) {
                } finally {
                    l.countDown();
                }
            }
        });
        try {
            l.await();
        } catch (Throwable t) {
        }
        return r[0];
    }

    static boolean fire0(View v) {
        View c = v;
        for (int i = 0; i < 8 && c != null; i++) {
            try {
                if (c.isClickable() && c.performClick()) {
                    return true;
                }
            } catch (Throwable t) {
            }
            if (c.getParent() instanceof View) {
                c = (View) c.getParent();
            } else {
                break;
            }
        }
        try {
            return v.performClick();
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean type(Activity a, String text) {
        if (a == null) {
            return false;
        }
        ArrayList<android.widget.EditText> es = new ArrayList<android.widget.EditText>();
        try {
            find(a.getWindow().getDecorView(), es, 0);
        } catch (Throwable t) {
            return false;
        }
        if (es.isEmpty()) {
            return false;
        }
        for (int i = 0; i < es.size(); i++) {
            android.widget.EditText e = es.get(i);
            if (e.isFocused()) {
                return fill(e, text);
            }
        }
        return fill(es.get(0), text);
    }

    static void find(View v, ArrayList<android.widget.EditText> out, int d) {
        if (v == null || d > 40 || out.size() > 8) {
            return;
        }
        if (v instanceof android.widget.EditText) {
            out.add((android.widget.EditText) v);
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                find(g.getChildAt(i), out, d + 1);
            }
        }
    }

    static boolean fill(final android.widget.EditText e, final String text) {
        final boolean[] ok = new boolean[]{false};
        Runnable r = new Runnable() {
            public void run() {
                try {
                    e.requestFocus();
                    e.setText(text);
                    e.setSelection(e.getText().length());
                    e.dispatchKeyEvent(new android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_ENTER));
                    e.dispatchKeyEvent(new android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_ENTER));
                    ok[0] = true;
                } catch (Throwable t) {
                }
            }
        };
        if (Looper.myLooper() == Looper.getMainLooper()) {
            r.run();
        } else {
            final CountDownLatch l = new CountDownLatch(1);
            H.post(new Runnable() {
                public void run() {
                    try {
                        r.run();
                    } finally {
                        l.countDown();
                    }
                }
            });
            try {
                l.await();
            } catch (Throwable t) {
            }
        }
        return ok[0];
    }

    public static int indexOf(String s) {
        for (int i = 0; i < TEXTS.size(); i++) {
            if (TEXTS.get(i).contains(s)) {
                return i;
            }
        }
        return -1;
    }

    public static String dump(int max) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < TEXTS.size() && i < max; i++) {
            b.append(i).append("  ").append(TEXTS.get(i)).append('\n');
        }
        return b.toString();
    }
}
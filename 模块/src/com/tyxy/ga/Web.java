package com.tyxy.ga;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebView;

public class Web {

    static final Handler H = new Handler(Looper.getMainLooper());
    static String last = "";
    static boolean on;

    public static void watch() {
        if (on) {
            return;
        }
        on = true;
        H.postDelayed(tick, 900);
    }

    static final Runnable tick = new Runnable() {
        public void run() {
            try {
                scan();
            } catch (Throwable t) {
            }
            H.postDelayed(tick, 700);
        }
    };

    static void scan() {
        Activity a = Panel.act();
        if (a == null) {
            return;
        }
        View root;
        try {
            root = a.getWindow().getDecorView();
        } catch (Throwable t) {
            return;
        }
        WebView w = find(root, 0);
        if (w == null) {
            return;
        }
        String u;
        try {
            u = w.getUrl();
        } catch (Throwable t) {
            return;
        }
        if (u == null || u.length() == 0 || "about:blank".equals(u)) {
            return;
        }
        int p;
        try {
            p = w.getProgress();
        } catch (Throwable t) {
            p = 100;
        }
        if (p < 85) {
            return;
        }
        if (u.equals(last)) {
            return;
        }
        last = u;
        if (!Cfg.webInj) {
            return;
        }
        try {
            w.evaluateJavascript("try{window.__tyxyJsBall=" + (Cfg.jsBall ? "1" : "0") + ";}catch(e){}", null);
            w.evaluateJavascript(Js.BOOT, null);
            Runner.log("网页注入 " + shortUrl(u));
        } catch (Throwable t) {
            last = "";
        }
    }

    static WebView find(View v, int depth) {
        if (v == null || depth > 16) {
            return null;
        }
        if (v instanceof WebView) {
            return (WebView) v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                WebView w = find(g.getChildAt(i), depth + 1);
                if (w != null) {
                    return w;
                }
            }
        }
        return null;
    }

    static String shortUrl(String u) {
        int i = u.lastIndexOf('/');
        return i >= 0 && i < u.length() - 1 ? u.substring(i + 1) : u;
    }
}
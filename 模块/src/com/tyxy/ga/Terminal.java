package com.tyxy.ga;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class Terminal {

    static final Object LOCK = new Object();
    static CountDownLatch latch;
    static volatile String answer;

    public static String ask(String prompt, String def) {
        if (prompt == null) {
            prompt = "";
        }
        if (def == null) {
            def = "";
        }
        if (Panel.act() == null) {
            return def;
        }
        final CountDownLatch l = new CountDownLatch(1);
        synchronized (LOCK) {
            latch = l;
            answer = null;
        }
        final String text = prompt;
        final String fallback = def;
        Work.ui(new Runnable() {
            public void run() {
                try {
                    Panel.ask("脚本需要输入", text, fallback, new Panel.Done() {
                        public void ok(String s) {
                            answer = s == null ? fallback : s;
                            l.countDown();
                        }
                    });
                } catch (Throwable t) {
                    answer = fallback;
                    l.countDown();
                }
            }
        });
        try {
            boolean ok = l.await(30, TimeUnit.SECONDS);
            if (!ok) {
                return fallback;
            }
        } catch (Throwable t) {
            return fallback;
        }
        return answer == null ? fallback : answer;
    }
}

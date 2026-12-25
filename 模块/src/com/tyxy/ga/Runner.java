package com.tyxy.ga;

public class Runner {

    public interface Listener {
        void onState(String s);

        void onLog(String s);
    }

    static class StopRun extends Exception {
    }

    static volatile boolean stop;
    static volatile boolean pause;
    static volatile boolean running;
    static volatile String status = "待机";
    static volatile int step;
    static volatile int total;
    static Thread th;
    static Listener li;

    public static boolean running() {
        return running;
    }

    public static boolean paused() {
        return pause;
    }

    public static String status() {
        return status;
    }

    public static String progress() {
        return step + "/" + total;
    }

    public static void listener(Listener l) {
        li = l;
    }

    static void log(String s) {
        Listener l = li;
        if (l != null) {
            l.onLog(s);
        }
    }

    static void state(String s) {
        status = s;
        Listener l = li;
        if (l != null) {
            l.onState(s);
        }
    }

    public static void start(String text) {
        halt();
        stop = false;
        pause = false;
        final Script.Block b = Script.parse(text);
        total = Script.count(b);
        step = 0;
        running = true;
        state("运行中");
        th = new Thread(new Runnable() {
            public void run() {
                try {
                    exec(b);
                    if (!stop) {
                        state("完成");
                    }
                } catch (StopRun s) {
                    state("已停止");
                } catch (Throwable t) {
                    log("异常 " + t);
                    state("异常");
                } finally {
                    running = false;
                }
            }
        });
        th.setDaemon(true);
        th.setName("tyxy-runner");
        th.start();
    }

    public static void toggle() {
        if (!running) {
            return;
        }
        pause = !pause;
        state(pause ? "已暂停" : "运行中");
    }

    public static void halt() {
        stop = true;
        pause = false;
    }

    static void exec(Script.Block b) throws Exception {
        for (int i = 0; i < b.items.size(); i++) {
            if (stop) {
                throw new StopRun();
            }
            while (pause) {
                sleep(60);
                if (stop) {
                    throw new StopRun();
                }
            }
            Object o = b.items.get(i);
            if (o instanceof Script.Loop) {
                Script.Loop l = (Script.Loop) o;
                for (int k = 0; k < l.n; k++) {
                    exec(l.body);
                }
            } else {
                step++;
                run((Script.Cmd) o);
            }
        }
    }

    static void run(Script.Cmd c) throws Exception {
        if ("click".equals(c.op)) {
            Touch.tap(f(c, 0, 0), f(c, 1, 0));
            sleep(i(c, 2, 120));
        } else if ("long".equals(c.op)) {
            int ms = i(c, 2, 800);
            Touch.tapFor(f(c, 0, 0), f(c, 1, 0), ms);
            sleep(ms + 80);
        } else if ("swipe".equals(c.op)) {
            int ms = i(c, 4, 300);
            Touch.swipe(f(c, 0, 0), f(c, 1, 0), f(c, 2, 0), f(c, 3, 0), ms);
            sleep(ms + 100);
        } else if ("wait".equals(c.op)) {
            sleep(i(c, 0, 500));
        } else if ("log".equals(c.op)) {
            log(text(c));
        } else if ("stop".equals(c.op)) {
            throw new StopRun();
        } else if ("sleep".equals(c.op)) {
            sleep(i(c, 0, 500));
        } else if ("toast".equals(c.op)) {
            final String mg = text(c);
            try {
                Panel.H.post(new Runnable() {
                    public void run() {
                        try {
                            Panel.toast(mg);
                        } catch (Throwable t) {
                        }
                    }
                });
            } catch (Throwable t) {
            }
            log("toast " + mg);
        } else if ("key".equals(c.op)) {
            String kk = text(c).trim();
            if ("back".equals(kk)) {
                Able.back();
            } else if ("home".equals(kk)) {
                Able.home();
            } else if ("recents".equals(kk)) {
                Able.recents();
            }
            sleep(260);
        } else if ("scroll".equals(c.op)) {
            String dir = text(c).trim();
            int n = c.args.length > 1 ? i(c, 1, 1) : 1;
            for (int q = 0; q < n; q++) {
                Able.scroll(!"up".equals(dir));
                sleep(320);
            }
        } else if ("find".equals(c.op)) {
            String tt = text(c).trim();
            if (tt.length() > 0) {
                boolean ok = Able.click(tt);
                log("find " + tt + " → " + (ok ? "点到" : "没找到"));
                sleep(320);
            }
        } else if ("waitfind".equals(c.op)) {
            String tt = text(c).trim();
            int ms = c.args.length > 1 ? i(c, 1, 3000) : 3000;
            long end = System.currentTimeMillis() + ms;
            boolean hit = false;
            while (System.currentTimeMillis() < end) {
                if (stop) {
                    throw new StopRun();
                }
                if (Able.click(tt)) {
                    hit = true;
                    break;
                }
                sleep(200);
            }
            log("waitfind " + tt + " → " + (hit ? "出现并点到" : "超时没找到"));
            if (hit) {
                sleep(260);
            }
        } else if ("open".equals(c.op)) {
            String pk = text(c).trim();
            if (pk.length() > 0) {
                org.json.JSONObject oj = Apps.open(pk);
                log("open " + pk + " → " + (oj != null && oj.optBoolean("ok", false) ? "已拉起" : "拉不起来"));
                sleep(600);
            }
        } else if ("shot".equals(c.op)) {
            String r = Api.call("able.text", new org.json.JSONObject());
            log("shot 先看屏幕文字 → " + (r != null && r.length() > 200 ? r.substring(0, 200) + "…" : r));
        } else if ("call".equals(c.op)) {
            String mm = c.args.length > 0 ? c.args[0] : "";
            StringBuilder jb = new StringBuilder();
            for (int q = 1; q < c.args.length; q++) {
                if (jb.length() > 0) {
                    jb.append(' ');
                }
                jb.append(c.args[q]);
            }
            String js = jb.toString().trim();
            if (mm.length() == 0) {
                log("call 少了方法名");
            } else {
                if (js.length() == 0) {
                    js = "{}";
                }
                String rr = Api.call(mm, new org.json.JSONObject(js));
                log("call " + mm + " → " + (rr == null ? "无返回" : (rr.length() > 400 ? rr.substring(0, 400) + "…" : rr)));
                sleep(120);
            }
        } else if ("set".equals(c.op)) {
            String k1 = c.args.length > 0 ? c.args[0] : "";
            StringBuilder vb = new StringBuilder();
            for (int q = 1; q < c.args.length; q++) {
                if (vb.length() > 0) {
                    vb.append(' ');
                }
                vb.append(c.args[q]);
            }
            if (k1.length() > 0) {
                vars.put(k1, vb.toString());
            }
        } else if ("use".equals(c.op)) {
            String k1 = c.args.length > 0 ? c.args[0] : "";
            String d1 = vars.get(k1);
            if (d1 == null) {
                log("变量 " + k1 + " 还没设");
            } else {
                Script.Cmd c2 = new Script.Cmd();
                c2.op = c.args.length > 1 ? c.args[1] : "log";
                String[] rest = new String[Math.max(0, c.args.length - 2)];
                for (int q = 0; q < rest.length; q++) {
                    rest[q] = c.args[q + 2];
                }
                c2.args = rest.length == 0 ? new String[]{d1} : rest;
                run(c2);
            }
        }
    }

    static final java.util.HashMap<String, String> vars = new java.util.HashMap<String, String>();

    static void sleep(int ms) throws Exception {
        long end = System.currentTimeMillis() + ms;
        while (System.currentTimeMillis() < end) {
            if (stop) {
                throw new StopRun();
            }
            if (pause) {
                return;
            }
            Thread.sleep(30);
        }
    }

    static float f(Script.Cmd c, int idx, float def) {
        try {
            return Float.parseFloat(c.args[idx]);
        } catch (Throwable t) {
            return def;
        }
    }

    static int i(Script.Cmd c, int idx, int def) {
        try {
            return Integer.parseInt(c.args[idx]);
        } catch (Throwable t) {
            return def;
        }
    }

    static String text(Script.Cmd c) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < c.args.length; i++) {
            if (i > 0) {
                sb.append(' ');
            }
            sb.append(c.args[i]);
        }
        return sb.toString();
    }
}
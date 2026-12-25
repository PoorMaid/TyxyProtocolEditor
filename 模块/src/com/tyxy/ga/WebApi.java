package com.tyxy.ga;

import android.app.Activity;
import org.json.JSONArray;
import org.json.JSONObject;

public class WebApi {

    static final String[] OPS = {"ping", "scan", "nums", "text", "dom", "store", "global", "vue", "react",
            "find", "get", "set", "lock", "unlock", "frozen", "net", "netrule", "diag", "go",
            "deep", "key", "val", "path", "pathSet",
            "sel", "attr", "attrSet", "css", "rule", "click", "input", "html", "txt", "img", "eval", "wait", "frames",
            "reload", "nav", "scroll", "cookie"};

    static boolean okOp(String op) {
        for (int i = 0; i < OPS.length; i++) {
            if (OPS[i].equals(op)) {
                return true;
            }
        }
        return "views".equals(op) || "inject".equals(op) || "attach".equals(op);
    }

    public static String call(String op, JSONObject a) {
        if (!okOp(op)) {
            return "{\"ok\":false,\"err\":\"不认识的 op：" + esc(op) + "\",\"hint\":\"网页动作有 ping/scan/nums/find/get/set/lock/deep/key/val/path/pathSet/sel/attr/attrSet/css/rule/click/input/html/txt/img/eval/wait/frames/reload/nav/scroll/cookie/views/inject/attach\"}";
        }
        JSONObject args = a == null ? new JSONObject() : a;
        if ("views".equals(op)) {
            return views();
        }
        if ("inject".equals(op)) {
            return forceInject(args);
        }
        if ("attach".equals(op)) {
            return attach(args);
        }
        String r = exec(op, args);
        if (needFix(r)) {
            String f = forceInject(args);
            try {
                JSONObject fj = new JSONObject(f);
                if (fj.optBoolean("ok", false)) {
                    r = exec(op, args);
                }
            } catch (Throwable t) {
            }
        }
        return r;
    }

    static boolean needFix(String r) {
        if (r == null) {
            return false;
        }
        return r.indexOf("还没注入数据台") >= 0 || r.indexOf("旧版脚本") >= 0
                || r.indexOf("没有可用的网页视图") >= 0 || r.indexOf("没返回内容") >= 0;
    }

    static void revive() {
        final Object lk = new Object();
        try {
            WebKit.H.post(new Runnable() {
                public void run() {
                    try {
                        java.util.ArrayList<WebKit.Inst> ls = WebKit.live();
                        for (int i = 0; i < ls.size(); i++) {
                            try {
                                WebKit.inject(ls.get(i), true);
                            } catch (Throwable t) {
                            }
                        }
                    } catch (Throwable t) {
                    }
                    synchronized (lk) {
                        lk.notifyAll();
                    }
                }
            });
        } catch (Throwable t) {
            return;
        }
        synchronized (lk) {
            try {
                lk.wait(1500);
            } catch (Throwable t) {
            }
        }
    }

    static String execOnce(String op, JSONObject args) {
        String js = "(function(){try{var b=window.__tyxyBox;if(!b){return JSON.stringify({ok:false,err:'这个网页里还没注入数据台',why:(window.__tyxyBoxErr||''),ui:(window.__tyxyBoxUi?1:0),url:String(location.href)});}"
                + "if(!b.api){return JSON.stringify({ok:false,err:'注入的是旧版脚本','ver':'old'});}"
                + "return b.api('" + op + "'," + args.toString() + ");}catch(e){return JSON.stringify({ok:false,err:String(e)})}})()";
        return run(js, 3500);
    }

    static String exec(String op, JSONObject args) {
        String r = execOnce(op, args);
        boolean bad = r == null || r.indexOf("\"ok\":false") >= 0;
        if (!bad) {
            return r;
        }
        boolean need = r == null || r.indexOf("还没注入数据台") >= 0 || r.indexOf("旧版脚本") >= 0;
        if (!need) {
            return r;
        }
        revive();
        String r2 = execOnce(op, args);
        if (r2 != null && r2.indexOf("\"ok\":false") < 0) {
            return r2;
        }
        try {
            JSONObject o = new JSONObject();
            o.put("ok", false);
            o.put("err", "自动重装一次后这个网页还是没接上数据台");
            o.put("first", r == null ? "" : r);
            o.put("again", r2 == null ? "" : r2);
            o.put("views", new JSONObject(views()).optInt("count", 0));
            o.put("next", "用 web.views 看抓到几个网页；多个就 web.attach {i:n} 换一个；要整页重载就 web.reload");
            return o.toString();
        } catch (Throwable t) {
            return r2 == null ? r : r2;
        }
    }

    public static String views() {
        final JSONArray arr = new JSONArray();
        java.util.ArrayList<WebKit.Inst> ls = WebKit.live();
        for (int i = 0; i < ls.size(); i++) {
            WebKit.Inst in = ls.get(i);
            JSONObject o = new JSONObject();
            try {
                o.put("i", i);
                o.put("kind", in.kind == null ? "?" : in.kind);
                o.put("url", WebKit.url(in));
                o.put("ok", in.ok);
                o.put("fails", in.fails);
                o.put("attached", WebKit.attached(in));
                o.put("ready", WebKit.ready(in));
                arr.put(o);
            } catch (Throwable t) {
            }
        }
        JSONObject o = new JSONObject();
        try {
            o.put("ok", true);
            o.put("count", arr.length());
            o.put("items", arr);
            o.put("hint", "要指定某一个就 web.attach {i:n}，之后所有网页动作都走它；要马上重新注入就 web.inject {i:n}");
            if (arr.length() == 0) {
                o.put("why", "进程里没抓到任何 WebView。可能目标应用用独立渲染进程（这时模块注入不到那个进程里的网页），或页面还没开始加载。先在目标应用里打开一个网页，再调 web.views");
            }
        } catch (Throwable t) {
        }
        return o.toString();
    }

    public static String forceInject(JSONObject a) {
        final int want = a == null ? -1 : a.optInt("i", -1);
        final String[] out = new String[1];
        final Object lk = new Object();
        try {
            WebKit.H.post(new Runnable() {
                public void run() {
                    try {
                        Activity act = null;
                        try {
                            act = Panel.act();
                        } catch (Throwable t) {
                        }
                        if (a != null && a.optBoolean("all", false)) {
                            java.util.ArrayList<WebKit.Inst> al = WebKit.live();
                            int cn = 0;
                            for (int q = 0; q < al.size(); q++) {
                                String uu = WebKit.url(al.get(q));
                                if (uu.length() == 0 || uu.startsWith("about:")) {
                                    continue;
                                }
                                WebKit.inject(al.get(q), true);
                                cn++;
                            }
                            JSONObject ao = new JSONObject();
                            ao.put("ok", true);
                            ao.put("injected", cn);
                            ao.put("total", al.size());
                            ao.put("note", "已给所有网页各装一份，稍后 web.views 看 ready");
                            out[0] = ao.toString();
                            synchronized (lk) {
                                lk.notifyAll();
                            }
                            return;
                        }
                        WebKit.Inst in = null;
                        if (want >= 0) {
                            java.util.ArrayList<WebKit.Inst> ls = WebKit.live();
                            if (want < ls.size()) {
                                in = ls.get(want);
                            }
                        }
                        if (in == null) {
                            in = WebKit.pick(act);
                        }
                        JSONObject o = new JSONObject();
                        if (in == null) {
                            o.put("ok", false);
                            o.put("err", "进程里没有可注入的网页视图");
                            o.put("hint", "先在目标应用打开网页并等加载，再 web.views 看有没有；列表空说明那个网页在别的进程，模块注入不到");
                        } else {
                            WebKit.inject(in, true);
                            o.put("ok", true);
                            o.put("kind", in.kind);
                            o.put("url", WebKit.url(in));
                            o.put("i", WebKit.live().indexOf(in));
                        }
                        out[0] = o.toString();
                    } catch (Throwable t) {
                        out[0] = "{\"ok\":false,\"err\":\"" + esc(String.valueOf(t)) + "\"}";
                    }
                    synchronized (lk) {
                        lk.notifyAll();
                    }
                }
            });
        } catch (Throwable t) {
            return "{\"ok\":false,\"err\":\"派不进主线程\"}";
        }
        synchronized (lk) {
            long end = System.currentTimeMillis() + 4000;
            while (out[0] == null) {
                long d = end - System.currentTimeMillis();
                if (d <= 0) {
                    break;
                }
                try {
                    lk.wait(d > 400 ? 400 : d);
                } catch (Throwable t) {
                    break;
                }
            }
        }
        if (out[0] == null) {
            return "{\"ok\":false,\"err\":\"注入超时：主线程 4 秒没回来\",\"hint\":\"页面可能卡住或正在切页，稍后再 web.inject；也可以用 web.views 看状态\"}";
        }
        final String base = out[0];
        try {
            JSONObject o = new JSONObject(base);
            if (!o.optBoolean("ok", false)) {
                return base;
            }
            String chk = run("(typeof window.__tyxyBox)", 2500);
            String v = chk == null ? "" : chk;
            if (v.indexOf("object") >= 0) {
                o.put("has", 1);
            } else {
                o.put("has", 0);
                o.put("err", "脚本注入下去了但页面里还是没装上，可能是页面 CSP 或还没加载完");
                o.put("hint", "等页面加载完再 web.inject 一次；还不行就 web.views 换个 i 试，或 web.eval 检查 document.readyState");
            }
            return o.toString();
        } catch (Throwable t) {
            return base;
        }
    }

    public static String attach(JSONObject a) {
        java.util.ArrayList<WebKit.Inst> ls = WebKit.live();
        if (ls.isEmpty()) {
            return "{\"ok\":false,\"err\":\"还没有网页视图，先打开目标网页\",\"hint\":\"web.views 可以确认当前抓到几个\"}";
        }
        int i = a == null ? 0 : a.optInt("i", 0);
        if (i < 0 || i >= ls.size()) {
            return "{\"ok\":false,\"err\":\"i 超出范围，当前只有 " + ls.size() + " 个\",\"hint\":\"先 web.views 看列表\"}";
        }
        WebKit.bind = ls.get(i);
        WebKit.inject(WebKit.bind, true);
        JSONObject o = new JSONObject();
        try {
            o.put("ok", true);
            o.put("i", i);
            o.put("url", WebKit.url(WebKit.bind));
            o.put("kind", WebKit.bind.kind);
            o.put("note", "已钉住这个网页，之后所有 web.* 都走它，直到它被销毁或重新 attach");
        } catch (Throwable t) {
        }
        return o.toString();
    }

    public static String run(final String js, final int ms) {
        final Object lk = new Object();
        final String[] box = new String[1];
        final boolean[] done = new boolean[1];
        final String[] err = new String[1];
        try {
            WebKit.H.post(new Runnable() {
                public void run() {
                    try {
                        Activity act = null;
                        try {
                            act = Panel.act();
                        } catch (Throwable t) {
                        }
                        WebKit.Inst in = WebKit.pick(act);
                        if (in == null) {
                            synchronized (lk) {
                                err[0] = "没有可用的网页视图：先把目标网页打开并等加载完，再调 web.status 或 web.views";
                                done[0] = true;
                                lk.notifyAll();
                            }
                            return;
                        }
                        WebKit.eval(in, js, new WebKit.Val() {
                            public void onValue(String s) {
                                synchronized (lk) {
                                    box[0] = s;
                                    done[0] = true;
                                    lk.notifyAll();
                                }
                            }
                        });
                    } catch (Throwable t) {
                        synchronized (lk) {
                            err[0] = t.getMessage() == null ? String.valueOf(t) : t.getMessage();
                            done[0] = true;
                            lk.notifyAll();
                        }
                    }
                }
            });
        } catch (Throwable t) {
            return "{\"ok\":false,\"err\":\"派不进主线程\"}";
        }
        synchronized (lk) {
            long end = System.currentTimeMillis() + ms;
            while (!done[0]) {
                long d = end - System.currentTimeMillis();
                if (d <= 0) {
                    break;
                }
                try {
                    lk.wait(d);
                } catch (Throwable t) {
                    break;
                }
            }
        }
        if (!done[0]) {
            return "{\"ok\":false,\"err\":\"网页 " + (ms / 1000) + " 秒没回应：页面可能卡住了，或者已经切走\"}";
        }
        if (err[0] != null) {
            return "{\"ok\":false,\"err\":\"" + esc(err[0]) + "\"}";
        }
        String t = WebBox.pretty(box[0]);
        if (t == null || t.length() == 0) {
            return "{\"ok\":false,\"err\":\"网页没返回内容\"}";
        }
        return t;
    }

    static String esc(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"') {
                b.append("\\\"");
            } else if (c == '\\') {
                b.append("\\\\");
            } else if (c == '\n') {
                b.append("\\n");
            } else if (c == '\r') {
                b.append("");
            } else if (c < ' ') {
                b.append(' ');
            } else {
                b.append(c);
            }
        }
        return b.toString();
    }
}

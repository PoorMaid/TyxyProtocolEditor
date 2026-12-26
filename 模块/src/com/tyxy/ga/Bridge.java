package com.tyxy.ga;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Random;

import org.json.JSONArray;
import org.json.JSONObject;

public class Bridge {

    public static volatile boolean on;
    public static volatile boolean lan;
    public static volatile int level = 1;
    static volatile int port = 47830;
    static volatile int basePort = 47830;
    static ServerSocket ss;
    static final ArrayList<Socket> LIVE = new ArrayList<Socket>();
    static final LinkedHashMap<String, Long> SESS = new LinkedHashMap<String, Long>();
    static int bad;
    static long lockUntil;
    public static volatile int hits;
    public static long startedAt;
    public static volatile String lastErr = "";
    static int busy;
    static final Random RND = new Random();
    static String htmlCache;

    public static String pass() {
        String p = Cfg.get("webpass", "");
        if (p == null || p.length() < 4) {
            return "69696969";
        }
        return p;
    }

    public static void setPass(String p) throws Throwable {
        String t = p == null ? "" : p.trim();
        if (t.length() < 4) {
            throw new RuntimeException("密码至少 4 位");
        }
        if (t.length() > 32) {
            throw new RuntimeException("密码最长 32 位");
        }
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (c < '0' || c > '9') {
                throw new RuntimeException("只能数字");
            }
        }
        Cfg.put("webpass", t);
        synchronized (SESS) {
            SESS.clear();
        }
    }

    public static void setPort(int p) {
        basePort = p < 1024 || p > 65530 ? 47830 : p;
    }

    public static int port() {
        return port;
    }

    public static String lanIp() {
        try {
            ArrayList<String> all = new ArrayList<String>();
            java.util.Enumeration<NetworkInterface> en = NetworkInterface.getNetworkInterfaces();
            while (en != null && en.hasMoreElements()) {
                NetworkInterface ni = en.nextElement();
                if (ni == null || !ni.isUp() || ni.isLoopback()) {
                    continue;
                }
                java.util.Enumeration<InetAddress> a = ni.getInetAddresses();
                while (a.hasMoreElements()) {
                    InetAddress ad = a.nextElement();
                    if (ad == null || ad.isLoopbackAddress()) {
                        continue;
                    }
                    String h = ad.getHostAddress();
                    if (h == null) {
                        continue;
                    }
                    if (h.indexOf(':') >= 0) {
                        continue;
                    }
                    if (h.startsWith("169.254.")) {
                        continue;
                    }
                    all.add(h);
                }
            }
            Collections.sort(all);
            for (int i = 0; i < all.size(); i++) {
                if (all.get(i).startsWith("192.168.")) {
                    return all.get(i);
                }
            }
            for (int i = 0; i < all.size(); i++) {
                if (all.get(i).startsWith("10.")) {
                    return all.get(i);
                }
            }
            if (all.size() > 0) {
                return all.get(0);
            }
        } catch (Throwable t) {
        }
        return "";
    }

    public static String urlLocal() {
        return "http://127.0.0.1:" + port + "/";
    }

    public static String urlLan() {
        String ip = lanIp();
        return ip.length() == 0 ? "" : ("http://" + ip + ":" + port + "/");
    }

    public static String confText() {
        StringBuilder b = new StringBuilder();
        String p = pass() == null ? "" : pass();
        b.append("【一、Claude Desktop / Cursor 这类：直接粘这段到配置文件】\n");
        b.append("{\"mcpServers\":{\"tyxy\":{\"type\":\"http\",\"url\":\"").append(urlLocal()).append("mcp\"");
        if (p.length() > 0) {
            b.append(",\"headers\":{\"Authorization\":\"Bearer ").append(p).append("\"}");
        }
        b.append("}}}\n\n");
        b.append("【二、客户端不支持自定义请求头：把口令写进地址】\n");
        b.append(urlLocal()).append("mcp");
        if (p.length() > 0) {
            b.append("/").append(p);
        }
        b.append("\n（口令放在 ?k= 后面也认：").append(urlLocal()).append("mcp?k=").append(p).append("）\n\n");
        b.append("【三、普通程序 POST】\n");
        b.append(urlLocal()).append("call\n");
        b.append("{\"m\":\"sys.info\",\"p\":{}}\n\n");
        b.append("【四、只支持老式 SSE 的客户端】\n");
        b.append("GET ").append(urlLocal()).append("sse");
        if (p.length() > 0) {
            b.append("/").append(p);
        }
        b.append("\n\n");
        b.append("【五、想彻底不认证】\n");
        b.append("面板 MCP 页点「换口令」，留空保存。之后任何客户端只填 ").append(urlLocal()).append("mcp 就能连（只在 127.0.0.1 上开放时这样最省事）。\n\n");
        b.append("【参数】级别 ").append(level).append("（0 只读 / 1 常规 / 2 全权）· 局域网 ").append(lan ? "开" : "关");
        return b.toString();
    }

    public static synchronized String start() {
        if (on) {
            return "已经在跑：" + urlLocal();
        }
        Throwable last = null;
        for (int i = 0; i < 10; i++) {
            int p = basePort + i;
            try {
                InetSocketAddress ad = lan ? new InetSocketAddress(p) : new InetSocketAddress(InetAddress.getByName("127.0.0.1"), p);
                ss = new ServerSocket();
                ss.setReuseAddress(true);
                ss.bind(ad, 40);
                port = p;
                on = true;
                startedAt = System.currentTimeMillis();
                lastErr = "";
                Thread br = new Thread(new Runnable() {
                    public void run() {
                        acceptLoop();
                    }
                }, "tyxy-bridge");
                br.setDaemon(true);
                br.start();
                Rec.add("AI 服务起来了：" + urlLocal() + (lan ? (" · 局域网 " + urlLan()) : ""));
                try {
                    Peers.start();
                    Peers.touch();
                } catch (Throwable tP) {
                }
                return "已启动：" + urlLocal();
            } catch (Throwable t) {
                last = t;
                try {
                    if (ss != null) {
                        ss.close();
                    }
                } catch (Throwable t2) {
                }
                ss = null;
            }
        }
        on = false;
        lastErr = last == null ? "未知错误" : (last.getMessage() == null ? last.toString() : last.getMessage());
        return "起不来：" + lastErr;
    }

    public static synchronized void stop() {
        on = false;
        startedAt = 0;
        try {
            if (ss != null) {
                ss.close();
            }
        } catch (Throwable t) {
        }
        ss = null;
        synchronized (LIVE) {
            for (int i = 0; i < LIVE.size(); i++) {
                try {
                    LIVE.get(i).close();
                } catch (Throwable t) {
                }
            }
            LIVE.clear();
        }
        synchronized (SESS) {
            SESS.clear();
        }
        Rec.add("AI 服务已停");
    }

    static void acceptLoop() {
        while (on) {
            Socket s = null;
            try {
                s = ss.accept();
            } catch (Throwable t) {
                if (!on) {
                    return;
                }
                try {
                    Thread.sleep(200);
                } catch (Throwable t2) {
                }
                continue;
            }
            synchronized (LIVE) {
                if (LIVE.size() > 16) {
                    try {
                        LIVE.remove(0).close();
                    } catch (Throwable t) {
                    }
                }
                LIVE.add(s);
            }
            final Socket fs = s;
            Thread w1 = new Thread(null, new Runnable() {
                public void run() {
                    try {
                        handle(fs);
                    } catch (Throwable t) {
                        try {
                            String m = t.getMessage() == null ? String.valueOf(t) : t.getMessage();
                            send(fs, 500, "text/plain; charset=utf-8", ("服务端出错：" + m).getBytes("UTF-8"), null);
                        } catch (Throwable t2) {
                        }
                    } finally {
                        boolean held = false;
                        synchronized (HOLD) {
                            held = HOLD.remove(fs);
                        }
                        if (!held) {
                            try {
                                fs.close();
                            } catch (Throwable t) {
                            }
                        }
                        synchronized (LIVE) {
                            LIVE.remove(fs);
                        }
                    }
                }
            }, "tyxy-http-" + (hits % 97), 262144L);
            w1.setDaemon(true);
            w1.start();
        }
    }

    static void handle(Socket s) throws Throwable {
        s.setSoTimeout(20000);
        InputStream in = s.getInputStream();
        ByteArrayOutputStream hb = new ByteArrayOutputStream();
        int b;
        int st = 0;
        while ((b = in.read()) >= 0) {
            hb.write(b);
            if (b == '\r') {
                st = (st == 0 || st == 2) ? st + 1 : 0;
            } else if (b == '\n') {
                st = (st == 1 || st == 3) ? st + 1 : 0;
            } else {
                st = 0;
            }
            if (st == 4) {
                break;
            }
            if (hb.size() > 16384) {
                break;
            }
        }
        String head = new String(hb.toByteArray(), "UTF-8");
        String[] lines = head.split("\r\n");
        if (lines.length < 1 || lines[0].length() == 0) {
            return;
        }
        String[] rl = lines[0].split(" ");
        if (rl.length < 2) {
            send(s, 400, "text/plain; charset=utf-8", "bad request".getBytes("UTF-8"), null);
            return;
        }
        String method = rl[0].toUpperCase(Locale.US);
        String target = rl[1];
        String query = "";
        int qi = target.indexOf('?');
        if (qi >= 0) {
            query = target.substring(qi + 1);
            target = target.substring(0, qi);
        }
        HashMap<String, String> hd = new HashMap<String, String>();
        for (int i = 1; i < lines.length; i++) {
            int c = lines[i].indexOf(':');
            if (c > 0) {
                hd.put(lines[i].substring(0, c).trim().toLowerCase(Locale.US), lines[i].substring(c + 1).trim());
            }
        }
        int clen = 0;
        try {
            String cl = hd.get("content-length");
            if (cl != null) {
                clen = Integer.parseInt(cl.trim());
            }
        } catch (Throwable t) {
            clen = 0;
        }
        if (clen > 33554432) {
            send(s, 413, "text/plain; charset=utf-8", "too large".getBytes("UTF-8"), null);
            return;
        }
        byte[] body = new byte[clen];
        int rd = 0;
        while (rd < clen) {
            int k = in.read(body, rd, clen - rd);
            if (k <= 0) {
                break;
            }
            rd += k;
        }
        HashMap<String, String> q = urlDecode(query);
        String token = cookieToken(hd.get("cookie"));
        hits++;
        if (target.startsWith("/api/") || target.startsWith("/v1/")) {
            target = target.substring(4);
        } else if ("/openapi.json".equals(target)) {
            target = "/openapi.json";
        }
        while (target.length() > 1 && target.endsWith("/")) {
            target = target.substring(0, target.length() - 1);
        }
        if (target.startsWith("/mcp/") && target.length() > 5) {
            q.put("k", target.substring(5));
            target = "/mcp";
        } else if (target.startsWith("/sse/") && target.length() > 5) {
            q.put("k", target.substring(5));
            target = "/sse";
        } else if (target.startsWith("/call/") && target.length() > 6) {
            q.put("k", target.substring(6));
            target = "/call";
        } else if (target.startsWith("/message/") && target.length() > 9) {
            q.put("k", target.substring(9));
            target = "/message";
        }

        if ("OPTIONS".equals(method)) {
            sendH(s, 204, "text/plain; charset=utf-8", new byte[0], null);
            return;
        }
        if ("/health".equals(target) || "/ping".equals(target)) {
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("data", healthObj());
            o.put("server", "tyxy");
            o.put("ver", ver());
            o.put("pid", android.os.Process.myPid());
            o.put("pkg", pkgName());
            o.put("level", level);
            o.put("needAuth", pass() != null && pass().length() > 0);
            o.put("protocolVersion", "2025-06-18");
            JSONArray tr = new JSONArray();
            tr.put("streamable-http");
            tr.put("sse");
            tr.put("json-http");
            o.put("transports", tr);
            o.put("mcp", urlLocal() + "mcp");
            o.put("sse", urlLocal() + "sse");
            o.put("http", urlLocal() + "call");
            o.put("methods", urlLocal() + "methods");
            o.put("openapi", urlLocal() + "openapi.json");
            o.put("hint", "带 Authorization: Bearer <口令> 访问 /mcp 与 /methods；口令为空时不需要认证");
            send(s, 200, "application/json; charset=utf-8", o.toString().getBytes("UTF-8"), null);
            return;
        }
        boolean apiPath = "/methods".equals(target) || "/map".equals(target) || "/call".equals(target) || "/mcp".equals(target)
                || "/tools.json".equals(target) || "/skill.md".equals(target) || "/selftest".equals(target)
                || "/rpc".equals(target) || "/api".equals(target) || "/status".equals(target)
                || "/openapi.json".equals(target) || "/sse".equals(target) || "/message".equals(target);
        boolean authed = authOK(hd, q, token);
        if (apiPath && !authed) {
            JSONObject o = new JSONObject();
            String msg = "没授权。任选一种带上口令：Authorization: Bearer <口令> / X-Api-Key: <口令> / ?k=<口令>";
            o.put("ok", false);
            o.put("err", msg);
            o.put("error", msg);
            o.put("code", "E_UNAUTHORIZED");
            o.put("scheme", "Bearer");
            o.put("where", "口令在面板 MCP 页看；口令为空时不需要认证");
            String eh = "WWW-Authenticate: Bearer realm=\"tyxy\", charset=\"UTF-8\"";
            sendH(s, 401, "application/json; charset=utf-8", o.toString().getBytes("UTF-8"), eh);
            return;
        }
        if ("/map".equals(target)) {
            JSONArray arr = Api.tools().optJSONArray("tools");
            JSONObject secs = new JSONObject();
            for (int i = 0; arr != null && i < arr.length(); i++) {
                JSONObject t = arr.optJSONObject(i);
                if (t == null) {
                    continue;
                }
                String nm = t.optString("name", "");
                String id = Help.secOf(nm);
                JSONArray g = secs.optJSONArray(id);
                if (g == null) {
                    g = new JSONArray();
                    secs.put(id, g);
                }
                g.put(nm + (t.optInt("level", 0) > 0 ? ":" + t.optInt("level", 0) : ""));
            }
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("ver", Bridge.ver());
            o.put("count", arr == null ? 0 : arr.length());
            o.put("how", "这是全部方法名的紧凑索引，冒号后是级别。要参数就 help 方法名");
            o.put("boards", secs);
            send(s, 200, "application/json; charset=utf-8", o.toString().getBytes("UTF-8"), null);
            return;
        }
        if ("/methods".equals(target)) {
            JSONArray arr = Api.tools().optJSONArray("tools");
            JSONArray out = new JSONArray();
            for (int i = 0; arr != null && i < arr.length(); i++) {
                JSONObject t = arr.optJSONObject(i);
                if (t == null) {
                    continue;
                }
                try {
                    JSONObject o1 = new JSONObject();
                    String nm = t.optString("name", "");
                    o1.put("name", nm);
                    o1.put("desc", t.optString("desc", ""));
                    o1.put("level", t.optInt("level", 0));
                    o1.put("sample", t.optJSONObject("sample") == null ? new JSONObject() : t.optJSONObject("sample"));
                    o1.put("params", Api.schemaOf(nm));
                    out.put(o1);
                } catch (Throwable t2) {
                }
            }
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("server", "tyxy");
            o.put("ver", ver());
            o.put("level", level);
            o.put("count", out.length());
            o.put("data", out);
            o.put("tools", out);
            o.put("mcp", "标准 MCP 客户端用 POST " + urlLocal() + "mcp（JSON-RPC 2.0）");
            o.put("openapi", urlLocal() + "openapi.json");
            o.put("note", "params 是可直接用的 JSON Schema，照着传就行");
            send(s, 200, "application/json; charset=utf-8", o.toString().getBytes("UTF-8"), null);
            return;
        }
        if ("/openapi.json".equals(target)) {
            send(s, 200, "application/json; charset=utf-8", openapi().toString().getBytes("UTF-8"), null);
            return;
        }
        if ("/call".equals(target) || "/rpc".equals(target) || "/api".equals(target)) {
            String bs = rd > 0 ? new String(body, 0, rd, "UTF-8") : "{}";
            if ((bs.length() == 0 || "{}".equals(bs)) && q.get("m") != null) {
                JSONObject g = new JSONObject();
                g.put("m", q.get("m"));
                g.put("p", q.get("p"));
                bs = g.toString();
            }
            long t0 = System.currentTimeMillis();
            String out;
            try {
                Object root = new org.json.JSONTokener(bs).nextValue();
                if (root instanceof JSONArray) {
                    JSONArray rs = new JSONArray();
                    JSONArray calls = (JSONArray) root;
                    for (int i = 0; i < calls.length() && i < 50; i++) {
                        JSONObject it = calls.optJSONObject(i);
                        String mm = it == null ? "" : pickName(it);
                        JSONObject pp2 = pickArgs(it);
                        String rr = oneCall(mm, pp2);
                        audit(mm, pp2, t0);
                        try {
                            rs.put(new JSONObject(rr));
                        } catch (Throwable t) {
                            rs.put(rr);
                        }
                    }
                    JSONObject wrap = new JSONObject();
                    wrap.put("ok", true);
                    wrap.put("count", rs.length());
                    wrap.put("results", rs);
                    out = wrap.toString();
                } else {
                    JSONObject req = (JSONObject) root;
                    JSONArray calls = req.optJSONArray("calls");
                    if (calls != null) {
                        JSONArray rs = new JSONArray();
                        for (int i = 0; i < calls.length() && i < 50; i++) {
                            JSONObject it = calls.optJSONObject(i);
                            String mm = it == null ? "" : pickName(it);
                            JSONObject pp2 = pickArgs(it);
                            String rr = oneCall(mm, pp2);
                            audit(mm, pp2, t0);
                            try {
                                rs.put(new JSONObject(rr));
                            } catch (Throwable t) {
                                rs.put(rr);
                            }
                        }
                        JSONObject wrap = new JSONObject();
                        wrap.put("ok", true);
                        wrap.put("count", rs.length());
                        wrap.put("results", rs);
                        out = wrap.toString();
                    } else {
                        String mm = pickName(req);
                        JSONObject pp2 = pickArgs(req);
                        out = oneCall(mm, pp2);
                        audit(mm, pp2, t0);
                    }
                }
            } catch (Throwable t) {
                JSONObject e = new JSONObject();
                e.put("ok", false);
                e.put("error", "请求解析失败：" + (t.getMessage() == null ? t.toString() : t.getMessage()));
                out = e.toString();
            }
            int code = 200;
            try {
                JSONObject oj = new JSONObject(out);
                if (!oj.optBoolean("ok", true)) {
                    String cd = oj.optString("code", "");
                    if ("E_LEVEL".equals(cd)) {
                        code = 403;
                    } else if ("E_UNKNOWN_METHOD".equals(cd)) {
                        code = 404;
                    } else if ("E_ARGS".equals(cd)) {
                        code = 400;
                    }
                }
            } catch (Throwable t) {
            }
            send(s, code, "application/json; charset=utf-8", out.getBytes("UTF-8"), null);
            return;
        }
        if ("/sse".equals(target)) {
            if (!authed) {
                send(s, 401, "application/json; charset=utf-8", errJson("没授权。用 ?k=口令 或 Authorization: Bearer 口令").getBytes("UTF-8"), null);
                return;
            }
            sseOpen(s);
            return;
        }
        if ("/message".equals(target)) {
            if (!authed) {
                send(s, 401, "application/json; charset=utf-8", errJson("没授权").getBytes("UTF-8"), null);
                return;
            }
            String sid = q.get("sessionId");
            if (sid == null) {
                sid = q.get("sessionid");
            }
            String bs = rd > 0 ? new String(body, 0, rd, "UTF-8") : "";
            String out = mcp(bs);
            if (sid != null && out != null) {
                sseWrite(sid, out);
            }
            sendH(s, 202, "text/plain; charset=utf-8", new byte[0], null);
            return;
        }
        if ("/mcp".equals(target)) {
            if ("GET".equals(method) || "HEAD".equals(method)) {
                JSONObject o = new JSONObject();
                o.put("ok", true);
                o.put("hint", "Streamable HTTP 用 POST。老式 SSE 传输用 GET /sse。");
                send(s, 405, "application/json; charset=utf-8", o.toString().getBytes("UTF-8"), null);
                return;
            }
            if ("DELETE".equals(method)) {
                sendH(s, 204, "text/plain; charset=utf-8", new byte[0], null);
                return;
            }
            String bs = rd > 0 ? new String(body, 0, rd, "UTF-8") : "";
            String out = mcp(bs);
            String sid = null;
            if (bs.indexOf("initialize") >= 0) {
                sid = newToken();
                synchronized (MCP_SESS) {
                    MCP_SESS.put(sid, Long.valueOf(System.currentTimeMillis()));
                    while (MCP_SESS.size() > 32) {
                        String first = null;
                        java.util.Iterator<String> it = MCP_SESS.keySet().iterator();
                        if (it.hasNext()) {
                            first = it.next();
                        }
                        if (first == null) {
                            break;
                        }
                        MCP_SESS.remove(first);
                    }
                }
            }
            if (out == null) {
                sendH(s, 202, "text/plain; charset=utf-8", new byte[0], sid == null ? null : ("Mcp-Session-Id: " + sid));
                return;
            }
            String acc = hd.get("accept");
            boolean wantSse = acc != null && acc.indexOf("text/event-stream") >= 0 && acc.indexOf("application/json") < 0;
            if (wantSse) {
                String ev = "event: message\ndata: " + out + "\n\n";
                sendH(s, 200, "text/event-stream", ev.getBytes("UTF-8"), sid == null ? null : ("Mcp-Session-Id: " + sid));
            } else {
                sendH(s, 200, "application/json; charset=utf-8", out.getBytes("UTF-8"), sid == null ? null : ("Mcp-Session-Id: " + sid));
            }
            return;
        }
        if ("/ping".equals(target)) {
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("app", "蜥蜴 AI 接口");
            o.put("ver", ver());
            o.put("port", port());
            o.put("lan", lan);
            o.put("mode", Mode.get(Res.ctx()));
            o.put("modeName", Mode.name(Res.ctx()));
            o.put("needLogin", true);
            o.put("hint", "能收到这个就说明端口通了。接着 POST /login 拿 Cookie，再 POST /rpc。");
            send(s, 200, "application/json; charset=utf-8", o.toString().getBytes("UTF-8"), null);
            return;
        }
        if ("/status".equals(target)) {
            String info = Api.call("sys.info", new JSONObject());
            JSONObject o;
            try {
                o = new JSONObject(info);
            } catch (Throwable t) {
                o = new JSONObject();
                o.put("ok", true);
            }
            o.put("uptimeMs", System.currentTimeMillis() - startedAt);
            o.put("hits", hits);
            o.put("sessions", SESS.size());
            o.put("threads", Thread.activeCount());
            o.put("routeMem", Mode.route(Res.ctx(), "mem"));
            o.put("routeFs", Mode.route(Res.ctx(), "fs"));
            o.put("routeRoot", Mode.route(Res.ctx(), "root"));
            send(s, 200, "application/json; charset=utf-8", o.toString().getBytes("UTF-8"), null);
            return;
        }
        if ("/".equals(target) || "/index.html".equals(target)) {
            if (ok(token) || authed) {
                sendHtml(s, page(), token);
            } else {
                sendHtml(s, login(), null);
            }
            return;
        }
        if ("/favicon.ico".equals(target)) {
            send(s, 204, "text/plain", new byte[0], null);
            return;
        }
        if ("/login".equals(target)) {
            if (System.currentTimeMillis() < lockUntil) {
                sendText(s, 429, "错太多次了，等 " + ((lockUntil - System.currentTimeMillis()) / 1000 + 1) + " 秒再试");
                return;
            }
            String p = q.get("p");
            if (p == null && rd > 0) {
                String bs = new String(body, 0, rd, "UTF-8");
                if (bs.startsWith("{")) {
                    try {
                        p = new JSONObject(bs).optString("p", null);
                    } catch (Throwable t) {
                        p = null;
                    }
                } else {
                    HashMap<String, String> f = urlDecode(bs);
                    p = f.get("p");
                }
            }
            if (p != null && same(p, pass())) {
                bad = 0;
                String tk = newToken();
                JSONObject lo = new JSONObject();
                lo.put("ok", true);
                lo.put("token", tk);
                lo.put("token_type", "Bearer");
                lo.put("expires_in", 43200);
                lo.put("use", "Authorization: Bearer <token> 或 Cookie: tk=<token>，两者等效");
                lo.put("note", "口令本身长期有效；token 只是口令换来的临时凭证，过期后重新 GET /login?p=口令 即可");
                send(s, 200, "application/json; charset=utf-8", lo.toString().getBytes("UTF-8"),
                        "tk=" + tk + "; Path=/; HttpOnly; SameSite=Lax; Max-Age=43200");
                return;
            }
            bad++;
            if (bad >= 5) {
                bad = 0;
                lockUntil = System.currentTimeMillis() + 60000L;
            }
            sendText(s, 401, "密码不对");
            return;
        }
        if (!authed) {
            if ("/rpc".equals(target) || target.startsWith("/api")) {
                send(s, 401, "application/json; charset=utf-8", errJson("未登录或口令不对").getBytes("UTF-8"), null);
            } else {
                sendHtml(s, login(), null);
            }
            return;
        }
        if ("/logout".equals(target)) {
            synchronized (SESS) {
                SESS.remove(token);
            }
            send(s, 200, "application/json; charset=utf-8", "{\"ok\":true}".getBytes("UTF-8"),
                    "tk=; Path=/; HttpOnly; Max-Age=0");
            return;
        }
        if ("/skill.md".equals(target)) {
            send(s, 200, "text/markdown; charset=utf-8", skillMd().getBytes("UTF-8"), null);
            return;
        }
        if ("/tools.json".equals(target)) {
            send(s, 200, "application/json; charset=utf-8", Api.tools().toString().getBytes("UTF-8"), null);
            return;
        }
        if ("/selftest".equals(target)) {
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("level", level);
            o.put("fs", Fs.backend());
            o.put("auth", Gate.best(null));
            o.put("able", Able.ready());
            o.put("tools", Api.tools().optJSONArray("tools") == null ? 0 : Api.tools().optJSONArray("tools").length());
            o.put("hint", "能用就返回这个；fs=文件通道，auth=当前优先授权通道，able=无障碍是否连上");
            send(s, 200, "application/json; charset=utf-8", o.toString().getBytes("UTF-8"), null);
            return;
        }
        if ("/rpc".equals(target) || "/api".equals(target)) {
            String bs = rd > 0 ? new String(body, 0, rd, "UTF-8") : "{}";
            if ((bs.length() == 0 || "{}".equals(bs)) && q.get("method") != null) {
                JSONObject g = new JSONObject();
                g.put("method", q.get("method"));
                String pj = q.get("params");
                if (pj != null && pj.length() > 0) {
                    try {
                        g.put("params", new JSONObject(pj));
                    } catch (Throwable t) {
                        g.put("params", new JSONObject());
                    }
                }
                bs = g.toString();
            }
            String out;
            try {
                JSONObject req = new JSONObject(bs);
                String m = req.optString("method", "");
                JSONObject ps = req.optJSONObject("params");
                if (ps == null) {
                    ps = new JSONObject();
                }
                Object root = new org.json.JSONTokener(bs).nextValue();
                org.json.JSONArray calls = null;
                if (root instanceof org.json.JSONArray) {
                    calls = (org.json.JSONArray) root;
                } else if (root instanceof JSONObject) {
                    calls = ((JSONObject) root).optJSONArray("calls");
                }
                if (calls != null) {
                    org.json.JSONArray rs = new org.json.JSONArray();
                    for (int i = 0; i < calls.length() && i < 50; i++) {
                        JSONObject it = calls.optJSONObject(i);
                        String mm = it == null ? "" : it.optString("method", "");
                        JSONObject pp = it == null ? null : it.optJSONObject("params");
                        String rr = oneCall(mm, pp == null ? new JSONObject() : pp);
                        try {
                            rs.put(new JSONObject(rr));
                        } catch (Throwable t) {
                            rs.put(rr);
                        }
                    }
                    JSONObject wrap = new JSONObject();
                    wrap.put("ok", true);
                    wrap.put("count", rs.length());
                    wrap.put("results", rs);
                    out = wrap.toString();
                } else {
                    out = oneCall(m, ps);
                }
            } catch (Throwable t) {
                JSONObject e = new JSONObject();
                e.put("ok", false);
                e.put("error", "请求解析失败：" + (t.getMessage() == null ? t.toString() : t.getMessage()));
                out = e.toString();
            }
            send(s, 200, "application/json; charset=utf-8", out.getBytes("UTF-8"), null);
            return;
        }
        if ("/fs".equals(target)) {
            JSONObject ps = new JSONObject();
            ps.put("path", q.get("path") == null ? "" : q.get("path"));
            send(s, 200, "application/json; charset=utf-8", Api.call("file.ls", ps).getBytes("UTF-8"), null);
            return;
        }
        if ("/dl".equals(target)) {
            File f;
            try {
                f = Api.resolve(q.get("path") == null ? "" : q.get("path"));
            } catch (Throwable t) {
                sendText(s, 403, "不给下：" + t.getMessage());
                return;
            }
            if (!f.isFile()) {
                sendText(s, 404, "没有这个文件");
                return;
            }
            if (f.length() > 268435456L) {
                sendText(s, 413, "文件太大，用电脑直接拷吧");
                return;
            }
            sendFile(s, f);
            return;
        }
        if ("/up".equals(target)) {
            String nm = q.get("path");
            if (nm == null) {
                nm = q.get("name");
            }
            try {
                File f = Api.resolve(nm == null ? "upload.bin" : nm);
                File p0 = f.getParentFile();
                if (p0 != null && !p0.exists()) {
                    p0.mkdirs();
                }
                java.io.FileOutputStream fo = new java.io.FileOutputStream(f);
                fo.write(body, 0, rd);
                fo.flush();
                fo.close();
                JSONObject o = new JSONObject();
                o.put("ok", true);
                o.put("name", f.getName());
                o.put("size", f.length());
                send(s, 200, "application/json; charset=utf-8", o.toString().getBytes("UTF-8"), null);
            } catch (Throwable t) {
                sendText(s, 403, "不给写：" + t.getMessage());
            }
            return;
        }
        if ("/log".equals(target)) {
            JSONObject ps = new JSONObject();
            int nn = 80;
            try {
                nn = Integer.parseInt(q.get("n") == null ? "80" : q.get("n"));
            } catch (Throwable t) {
                nn = 80;
            }
            if (nn < 1) {
                nn = 1;
            }
            if (nn > 2000) {
                nn = 2000;
            }
            ps.put("n", nn);
            send(s, 200, "application/json; charset=utf-8", Api.call("log.tail", ps).getBytes("UTF-8"), null);
            return;
        }
        sendText(s, 404, "没有这个地址");
    }

    static String encName(String n) {
        try {
            return java.net.URLEncoder.encode(n, "UTF-8").replace("+", "%20");
        } catch (Throwable t) {
            return "file";
        }
    }

    static String newToken() {
        return Long.toHexString(RND.nextLong()) + Long.toHexString(RND.nextLong());
    }

    public static String ver() {
        if (Build.VER != null && Build.VER.length() > 0) {
            return Build.VER;
        }
        try {
            android.content.Context c = Res.ctx();
            if (c == null) {
                return Cfg.get("__ver", "12.x");
            }
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
        } catch (Throwable t) {
            return Cfg.get("__ver", "12.x");
        }
    }

    static boolean ok(String token) {
        if (token == null) {
            return false;
        }
        synchronized (SESS) {
            Long exp = SESS.get(token);
            if (exp == null) {
                return false;
            }
            if (exp.longValue() < System.currentTimeMillis()) {
                SESS.remove(token);
                return false;
            }
            long now = System.currentTimeMillis();
            java.util.Iterator<java.util.Map.Entry<String, Long>> it = SESS.entrySet().iterator();
            while (it.hasNext()) {
                java.util.Map.Entry<String, Long> e = it.next();
                if (e.getValue() == null || e.getValue().longValue() < now) {
                    it.remove();
                }
            }
            SESS.put(token, Long.valueOf(now + 43200000L));
            while (SESS.size() > 32) {
                java.util.Iterator<String> old = SESS.keySet().iterator();
                if (old.hasNext()) {
                    SESS.remove(old.next());
                } else {
                    break;
                }
            }
            return true;
        }
    }

    static String cookieToken(String cookie) {
        if (cookie == null) {
            return null;
        }
        String[] ps = cookie.split(";");
        for (int i = 0; i < ps.length; i++) {
            String s = ps[i].trim();
            if (s.startsWith("tk=")) {
                return s.substring(3);
            }
        }
        return null;
    }

    static boolean same(String a, String b) {
        if (a == null || b == null) {
            return false;
        }
        int d = a.length() ^ b.length();
        int n = Math.min(a.length(), b.length());
        for (int i = 0; i < n; i++) {
            d |= a.charAt(i) ^ b.charAt(i);
        }
        return d == 0;
    }

    static HashMap<String, String> urlDecode(String s) {
        HashMap<String, String> m = new HashMap<String, String>();
        if (s == null || s.length() == 0) {
            return m;
        }
        String[] ps = s.split("&");
        for (int i = 0; i < ps.length; i++) {
            if (ps[i].length() == 0) {
                continue;
            }
            int e = ps[i].indexOf('=');
            String k = e < 0 ? ps[i] : ps[i].substring(0, e);
            String v = e < 0 ? "" : ps[i].substring(e + 1);
            try {
                m.put(java.net.URLDecoder.decode(k, "UTF-8"), java.net.URLDecoder.decode(v, "UTF-8"));
            } catch (Throwable t) {
            }
        }
        return m;
    }

    static void sendText(Socket s, int code, String t) throws Throwable {
        send(s, code, "text/plain; charset=utf-8", t.getBytes("UTF-8"), null);
    }

    static void sendHtml(Socket s, String h, String token) throws Throwable {
        String ck = null;
        if (token != null) {
            ck = "tk=" + token + "; Path=/; HttpOnly; SameSite=Lax; Max-Age=43200";
        }
        send(s, 200, "text/html; charset=utf-8", h.getBytes("UTF-8"), ck);
    }

    static void sendFile(Socket s, File f) throws Throwable {
        StringBuilder h = new StringBuilder();
        h.append("HTTP/1.1 200 OK\r\n");
        h.append("Content-Type: application/octet-stream\r\n");
        h.append("Content-Length: ").append(f.length()).append("\r\n");
        h.append("Cache-Control: no-store\r\n");
        h.append("Connection: close\r\n");
        h.append("Content-Disposition: attachment; filename=\"").append(encName(f.getName())).append("\"\r\n");
        h.append("\r\n");
        OutputStream o = s.getOutputStream();
        o.write(h.toString().getBytes("UTF-8"));
        java.io.FileInputStream fi = new java.io.FileInputStream(f);
        byte[] buf = new byte[32768];
        int n;
        while ((n = fi.read(buf)) > 0) {
            o.write(buf, 0, n);
        }
        fi.close();
        o.flush();
    }

    static String oneCall(String m, JSONObject ps) {
        try {
            String mm = Api.resolveName(m);
            if (mm == null) {
                return errJson("没有这个方法：" + m + "（相近的有：" + Api.suggest(m) + "；完整清单见 GET /methods）");
            }
            m = mm;
            int lv = Api.levelOf(m);
            if (lv > level) {
                return errJson("这个方法需要 L" + lv + " 授权，当前只开到 L" + level);
            }
            return Api.call(m, ps);
        } catch (Throwable t) {
            return errJson(t.getMessage() == null ? t.toString() : t.getMessage());
        }
    }

    public static final java.util.ArrayList<String> recent = new java.util.ArrayList<String>();

    static void audit(String m, JSONObject ps, long t0) {
        String pj = ps == null ? "{}" : ps.toString();
        if (pj.length() > 220) {
            pj = pj.substring(0, 220) + "…";
        }
        String line = m + " " + pj + " · " + (System.currentTimeMillis() - t0) + "ms";
        synchronized (recent) {
            recent.add(line);
            while (recent.size() > 80) {
                recent.remove(0);
            }
        }
        Rec.add("[AI 调用] " + line);
    }

    public static String brief() {
        int n = 0;
        try {
            JSONArray a = Api.tools().optJSONArray("tools");
            n = a == null ? 0 : a.length();
        } catch (Throwable t) {
        }
        StringBuilder b = new StringBuilder();
        b.append("这是一个跑在安卓手机上的能力服务（田园蜥蜴模块），共 ").append(n).append(" 个方法。\n");
        b.append("地址：").append(urlLocal()).append("\n");
        b.append("局域网：").append(urlLan()).append("\n");
        b.append("口令：").append(pass() == null || pass().length() == 0 ? "（无，不需要认证）" : pass()).append("\n");
        b.append("级别：").append(level).append("（0 只读 / 1 常规 / 2 全权）\n\n");
        b.append("免认证探针：GET ").append(urlLocal()).append("health\n");
        b.append("完整描述：GET ").append(urlLocal()).append("openapi.json（OpenAPI 3.1，带每个工具的参数 schema）\n\n");
        b.append("接法一（标准 MCP，Streamable HTTP）：\n");
        b.append("  端点 ").append(urlLocal()).append("mcp\n");
        b.append("  头   Authorization: Bearer ").append(pass()).append("\n");
        b.append("  头   Accept: application/json, text/event-stream\n");
        b.append("  流程 initialize → notifications/initialized → tools/list → tools/call\n");
        b.append("  返回 JSON-RPC 2.0；initialize 会回 Mcp-Session-Id\n\n");
        b.append("接法一之二（老式 SSE 传输）：\n");
        b.append("  GET  ").append(urlLocal()).append("sse?k=").append(pass()).append("  先收到 event: endpoint\n");
        b.append("  然后 POST 到它给的 /message?sessionId=...，结果从流里回来\n\n");
        b.append("接法二（简单 HTTP）：\n");
        b.append("  POST ").append(urlLocal()).append("call\n");
        b.append("  头   Authorization: Bearer ").append(pass()).append("\n");
        b.append("  body {\"m\":\"sys.info\",\"p\":{}}\n\n");
        b.append("接法三（方法清单）：\n");
        b.append("  GET  ").append(urlLocal()).append("methods?k=").append(pass()).append("\n\n");
        b.append("注意：接口路径只回 JSON，不会返回登录页；口令错会回 401 JSON。");
        return b.toString();
    }

    public static String howTo() {
        StringBuilder b = new StringBuilder();
        b.append("标准 MCP 客户端（Claude Desktop / Cursor / 自己写的 SDK）\n");
        b.append("  传输选 Streamable HTTP，URL ").append(urlLocal()).append("mcp\n");
        b.append("  头 Authorization: Bearer ").append(pass()).append("\n");
        b.append("  支持 initialize / notifications/initialized / ping / tools/list / tools/call，\n");
        b.append("  批量用 JSON 数组，响应是 JSON-RPC 2.0，id 原样回。\n");
        b.append("  initialize 返回 Mcp-Session-Id，后续请求带上或丢掉都不影响。\n\n");
        b.append("只支持老式 SSE 的客户端\n");
        b.append("  GET ").append(urlLocal()).append("sse?k=").append(pass()).append("\n");
        b.append("  收到 event: endpoint，data 是回话地址；POST 过去，结果从同一路流回来。\n\n");
        b.append("普通程序 / 自研 Agent\n");
        b.append("  POST ").append(urlLocal()).append("call，body {\"m\":方法名,\"p\":{参数}}\n");
        b.append("  一次性跑多步：body 传数组，或 {\"calls\":[...]}\n\n");
        b.append("只想看有什么能力\n");
        b.append("  GET ").append(urlLocal()).append("methods?k=").append(pass()).append("\n\n");
        b.append("认证\n");
        b.append("  Authorization: Bearer 口令 / X-Api-Key: 口令 / ?k=口令 / 先 POST /login 拿 cookie\n");
        b.append("  四种任选一种，都对。口令错统一回 401 JSON，不会给登录页。\n\n");
        b.append("试一下\n");
        b.append("  curl -H \"Authorization: Bearer ").append(pass()).append("\" ").append(urlLocal()).append("methods");
        return b.toString();
    }

    public static String skillText() {
        try {
            String s1 = skillMd();
            if (s1 != null && s1.length() > 1200) {
                s1 = s1.substring(0, 1200) + "…";
            }
            return s1 == null ? "" : s1;
        } catch (Throwable t) {
            return "";
        }
    }

    public static String recentText(int n) {
        synchronized (recent) {
            int st = recent.size() > n ? recent.size() - n : 0;
            StringBuilder b = new StringBuilder();
            for (int i = st; i < recent.size(); i++) {
                b.append(i + 1).append(". ").append(recent.get(i)).append('\n');
            }
            return b.length() == 0 ? "还没有 AI 调过接口" : b.toString();
        }
    }

    public static String saveRecent() {
        try {
            File d = Cfg.DIR;
            if (d == null) {
                return "没有数据目录";
            }
            d.mkdirs();
            File f = new File(d, "ai-" + System.currentTimeMillis() + ".txt");
            FileOutputStream o = null;
            try {
                o = new FileOutputStream(f);
                o.write(recentText(200).getBytes("UTF-8"));
                o.flush();
            } catch (Throwable t) {
                return "写不出去：" + t;
            } finally {
                try { if (o != null) o.close(); } catch (Throwable t) {
                }
            }
            return f.getAbsolutePath();
        } catch (Throwable t) {
            return "写不出去：" + t;
        }
    }

    static String pickName(JSONObject o) {
        if (o == null) {
            return "";
        }
        String v = o.optString("m", "");
        if (v.length() == 0) {
            v = o.optString("method", "");
        }
        if (v.length() == 0) {
            v = o.optString("name", "");
        }
        if (v.length() == 0) {
            v = o.optString("tool", "");
        }
        return v;
    }

    static JSONObject pickArgs(JSONObject o) {
        if (o == null) {
            return new JSONObject();
        }
        JSONObject p1 = o.optJSONObject("p");
        if (p1 == null) {
            p1 = o.optJSONObject("params");
        }
        if (p1 == null) {
            p1 = o.optJSONObject("arguments");
        }
        if (p1 == null) {
            p1 = o.optJSONObject("args");
        }
        return p1 == null ? new JSONObject() : p1;
    }

    static boolean authOK(HashMap<String, String> hd, HashMap<String, String> q, String token) {
        String p = pass();
        if (p == null || p.length() == 0) {
            return true;
        }
        String b = hd.get("authorization");
        if (b != null) {
            String v = b.trim();
            if (v.toLowerCase(Locale.US).startsWith("bearer ")) {
                v = v.substring(7).trim();
            }
            if (same(v, p)) {
                return true;
            }
        }
        String ak = hd.get("x-api-key");
        if (ak != null && same(ak.trim(), p)) {
            return true;
        }
        String[] ks = {"k", "pass", "p", "token", "key"};
        for (int i = 0; i < ks.length; i++) {
            String v = q.get(ks[i]);
            if (v != null && same(v.trim(), p)) {
                return true;
            }
        }
        return ok(token);
    }

    static String idJson(Object id) {
        if (id == null) {
            return "null";
        }
        if (id instanceof Number || id instanceof Boolean) {
            return id.toString();
        }
        String t = id.toString();
        if ("null".equals(t) || "true".equals(t) || "false".equals(t)) {
            return t;
        }
        if (t.length() > 0 && (t.charAt(0) == '-' || (t.charAt(0) >= '0' && t.charAt(0) <= '9'))) {
            try {
                Double.parseDouble(t);
                return t;
            } catch (Throwable e) {
            }
        }
        return "\"" + esc(t) + "\"";
    }

    static String rpcResult(Object id, String resultJson) {
        return "{\"jsonrpc\":\"2.0\",\"id\":" + idJson(id) + ",\"result\":" + resultJson + "}";
    }

    static String rpcError(Object id, int code, String msg) {
        return "{\"jsonrpc\":\"2.0\",\"id\":" + idJson(id)
                + ",\"error\":{\"code\":" + code + ",\"message\":\"" + esc(msg) + "\"}}";
    }

    static JSONArray mcpTools() {
        JSONArray out = new JSONArray();
        JSONArray arr = Api.tools().optJSONArray("tools");
        if (arr == null) {
            return out;
        }
        for (int i = 0; i < arr.length(); i++) {
            JSONObject t = arr.optJSONObject(i);
            if (t == null) {
                continue;
            }
            try {
                String nm = t.optString("name", "");
                JSONObject o = new JSONObject();
                o.put("name", nm);
                JSONObject sm = t.optJSONObject("sample");
                String d = t.optString("desc", "");
                if (sm != null && sm.length() > 0) {
                    o.put("description", d + " 示例参数：" + sm.toString());
                } else {
                    o.put("description", d);
                }
                o.put("inputSchema", Api.schemaOf(nm));
                JSONObject ann = new JSONObject();
                ann.put("level", t.optInt("level", 0));
                ann.put("readOnlyHint", t.optInt("level", 0) == 0);
                ann.put("destructiveHint", t.optInt("level", 0) == 2);
                o.put("annotations", ann);
                out.put(o);
            } catch (Throwable t2) {
            }
        }
        return out;
    }

    static String pkgName() {
        try {
            String p = Able.pkg();
            return p == null ? "" : p;
        } catch (Throwable t) {
            return "";
        }
    }

    static JSONObject healthObj() {
        JSONObject o = new JSONObject();
        try {
            int n = 0;
            JSONArray a = Api.tools().optJSONArray("tools");
            n = a == null ? 0 : a.length();
            o.put("app", pkgName());
            o.put("level", level);
            o.put("tools", n);
            o.put("auth", pass() != null && pass().length() > 0 ? "bearer" : "none");
            o.put("sessions", MCP_SESS.size());
            o.put("sse", SSES.size());
            o.put("time", System.currentTimeMillis());
        } catch (Throwable t) {
        }
        return o;
    }

    static JSONObject openapi() {
        JSONObject d = new JSONObject();
        try {
            d.put("openapi", "3.1.0");
            JSONObject info = new JSONObject();
            info.put("title", "田园蜥蜴 本机能力服务");
            info.put("version", ver());
            info.put("description", "安卓注入模块的本机 HTTP 服务。两种用法：① 标准 MCP 客户端直接连 /mcp（Streamable HTTP，JSON-RPC 2.0）；② 普通程序 POST /call，body 是 {m:方法名, p:参数对象}。所有工具的参数 schema 在 x-tools 里，与 /methods 的 params 一致。");
            d.put("info", info);
            JSONObject paths = new JSONObject();

            JSONObject health = new JSONObject();
            JSONObject hg = new JSONObject();
            hg.put("summary", "存活探针，不需要认证");
            hg.put("operationId", "health");
            hg.put("security", new JSONArray());
            JSONObject hr = new JSONObject();
            hr.put("description", "服务概况");
            hg.put("responses", new JSONObject().put("200", hr));
            health.put("get", hg);
            paths.put("/health", health);

            JSONObject methods = new JSONObject();
            JSONObject mg = new JSONObject();
            mg.put("summary", "全部方法清单，每项带 params JSON Schema");
            mg.put("operationId", "listMethods");
            JSONObject mr = new JSONObject();
            mr.put("description", "方法数组");
            mg.put("responses", new JSONObject().put("200", mr));
            methods.put("get", mg);
            paths.put("/methods", methods);

            JSONObject call = new JSONObject();
            JSONObject cp = new JSONObject();
            cp.put("summary", "按方法名直接调用");
            cp.put("operationId", "call");
            JSONObject rb = new JSONObject();
            rb.put("required", true);
            JSONObject ct = new JSONObject();
            JSONObject cj = new JSONObject();
            cj.put("type", "object");
            JSONObject pr = new JSONObject();
            pr.put("type", "string");
            pr.put("description", "方法名，见 /methods");
            cj.put("m", pr);
            JSONObject pp = new JSONObject();
            pp.put("type", "object");
            pp.put("description", "参数对象");
            pp.put("additionalProperties", true);
            cj.put("p", pp);
            cj.put("required", new JSONArray().put("m"));
            ct.put("application/json", new JSONObject().put("schema", cj));
            rb.put("content", ct);
            cp.put("requestBody", rb);
            JSONObject ok1 = new JSONObject();
            ok1.put("description", "ok=true 时 data 是结果；ok=false 时 err 是原因、code 是机器码");
            cp.put("responses", new JSONObject().put("200", ok1).put("401", new JSONObject().put("description", "口令不对")));
            call.put("post", cp);
            paths.put("/call", call);

            JSONObject mcpp = new JSONObject();
            JSONObject mp = new JSONObject();
            mp.put("summary", "标准 MCP 端点（JSON-RPC 2.0）");
            mp.put("operationId", "mcp");
            mp.put("description", "支持 initialize / notifications/initialized / ping / tools/list / tools/call，可批量（JSON 数组）。Accept 只写 text/event-stream 时按 SSE 回。");
            mcpp.put("post", mp);
            paths.put("/mcp", mcpp);

            d.put("paths", paths);

            JSONObject comps = new JSONObject();
            JSONObject ss = new JSONObject();
            JSONObject bearer = new JSONObject();
            bearer.put("type", "http");
            bearer.put("scheme", "bearer");
            bearer.put("description", "口令，在模块面板 MCP 页看");
            JSONObject keyq = new JSONObject();
            keyq.put("type", "apiKey");
            keyq.put("in", "query");
            keyq.put("name", "k");
            ss.put("bearerAuth", bearer);
            ss.put("keyQuery", keyq);
            comps.put("securitySchemes", ss);
            d.put("components", comps);

            JSONArray sec = new JSONArray();
            sec.put(new JSONObject().put("bearerAuth", new JSONArray()));
            sec.put(new JSONObject().put("keyQuery", new JSONArray()));
            d.put("security", sec);

            JSONArray xt = new JSONArray();
            JSONArray arr = Api.tools().optJSONArray("tools");
            for (int i = 0; arr != null && i < arr.length(); i++) {
                JSONObject t = arr.optJSONObject(i);
                if (t == null) {
                    continue;
                }
                JSONObject o = new JSONObject();
                o.put("name", t.optString("name", ""));
                o.put("description", t.optString("desc", ""));
                o.put("level", t.optInt("level", 0));
                o.put("inputSchema", Api.schemaOf(t.optString("name", "")));
                xt.put(o);
            }
            d.put("x-tools", xt);
            d.put("x-endpoints", new JSONObject().put("mcp", urlLocal() + "mcp").put("sse", urlLocal() + "sse").put("call", urlLocal() + "call"));
        } catch (Throwable t) {
            try {
                d.put("ok", false);
                d.put("err", t.toString());
            } catch (Throwable t2) {
            }
        }
        return d;
    }

    static String mcp(String bs) {
        if (bs == null || bs.trim().length() == 0) {
            return null;
        }
        try {
            Object root = new org.json.JSONTokener(bs).nextValue();
            if (root instanceof JSONArray) {
                JSONArray in = (JSONArray) root;
                StringBuilder sb = new StringBuilder();
                sb.append('[');
                int n = 0;
                for (int i = 0; i < in.length(); i++) {
                    String r = mcpOne(in.optJSONObject(i));
                    if (r == null) {
                        continue;
                    }
                    if (n > 0) {
                        sb.append(',');
                    }
                    sb.append(r);
                    n++;
                }
                sb.append(']');
                return n == 0 ? null : sb.toString();
            }
            if (!(root instanceof JSONObject)) {
                return rpcError(null, -32700, "要 JSON 对象或数组");
            }
            return mcpOne((JSONObject) root);
        } catch (Throwable t) {
            return rpcError(null, -32700, "解析失败：" + t);
        }
    }

    static String mcpOne(JSONObject req) {
        if (req == null) {
            return null;
        }
        String method = req.optString("method", "");
        Object id = req.opt("id");
        JSONObject params = req.optJSONObject("params");
        if (params == null) {
            params = new JSONObject();
        }
        if (method.startsWith("notifications/")) {
            return null;
        }
        try {
            if ("initialize".equals(method)) {
                String pv = params.optString("protocolVersion", "");
                if (pv.length() == 0) {
                    pv = "2025-06-18";
                }
                JSONObject r = new JSONObject();
                r.put("protocolVersion", pv);
                JSONObject caps = new JSONObject();
                JSONObject tk = new JSONObject();
                tk.put("listChanged", false);
                caps.put("tools", tk);
                r.put("capabilities", caps);
                JSONObject si = new JSONObject();
                si.put("name", "tyxy");
                si.put("version", ver());
                r.put("serverInfo", si);
                r.put("instructions", "一、边界（先看这条）\n"
                        + "本服务只跑在一个被注入的应用进程里，sys.info 的 pkg 就是它能操作的那个应用，别的应用一律改不到。\n"
                        + "要换目标：app.list 找包名 → app.open 拉起 → 等 2~4 秒 → 再 sys.info 确认 pkg 变了。\n"
                        + "engine 是 WebView 说明是网页/H5，数值在 JS 堆里，别用 mem.*，改用 script.run 或页面数据台；Unity/UE 才用内存搜索。\n\n"
                        + "二、怎么调\n"
                        + "不知道有什么方法、参数怎么填：先调 help（不带参数）看板块，再 help 板块id 看功能名，再 help 方法名 看参数和示例。三层说明书，全程不用问人。\n"
                        + "JSON-RPC 2.0，POST /mcp。工具名放 tools/call 的 name，参数放 arguments（必须是对象）。\n"
                        + "成功 {ok:true,data:...}；失败 {ok:false,err,code}。code：E_LEVEL 级别不够 / E_ARGS 参数不对 / E_NOT_FOUND / E_UNKNOWN_METHOD。\n"
                        + "工具名写成 sys_info、sysinfo 也会自动归一；实在认不出来会回相近的名字，照着改就行。\n\n"
                        + "三、常用链路\n"
                        + "找数值：mem.search → mem.refine → mem.list → mem.write\n"
                        + "确认目标：proc.self 看自己在哪个进程，proc.list 看还有谁，app.list 找包名\n"
                        + "写逻辑：script.fn 查脚本函数清单 → script.run 跑\n"
                        + "界面：win.* 建窗口；透视：esp.*\n\n"
                        + "四、网页和 H5 应用（engine 是 WebView 时走这条，42 个方法）\n"
                        + "所有网页动作你都能自己做，不需要用户点任何按钮。按这个顺序：\n"
                        + "  1) web.peers 看这个应用在几个进程里跑：web 字段大于 0 的那个进程才抓得到网页。目标网页在别的进程时，后面每次调用都带 pid。\n"
                        + "  2) web.views 列网页实例（i、内核、网址、ready）。空列表说明那个网页在独立渲染进程，模块还没进去 → 用 pid 换进程，或 app.open 重新拉起让模块注入。\n"
                        + "  3) web.inject {i} 强制装一次数据台并自检；web.attach {i} 钉住它。返回 has=1 才算能用。\n"
                        + "  4) web.status 复核 has；不是 1 就看返回的 hint，别猜。\n"
                        + "改数值是核心：\n"
                        + "  页面上的数字：web.nums → web.find 缩范围 → web.set {i,v,lock:true}\n"
                        + "  canvas / 游戏里的数值：web.deep（挖层级）、web.key（按名字 hp/gold/score）、web.val（按当前值反查 near 误差）拿到 p → web.path 读 → web.pathSet 写（op 支持 set/add/sub/mul/div）\n"
                        + "改界面：web.sel 拿元素 → web.css / web.attrSet / web.img 改单个，web.rule 整页改；web.click 点、web.input 填（React/Vue 受控输入也认）、web.wait 等元素；web.html / web.txt 改内容。\n"
                        + "兜底：web.eval {js} 直接跑任意 JS（L1，级别 1 就能用）。\n"
                        + "导航：web.reload 刷新页面、web.nav {to:back/forward/网址} 跳转、web.scroll {q 或 to:bottom/top} 滚动加载更多、web.cookie 读写 cookie（登录态常在这里，name+v 写，单给 name 读）。\n"
                        + "看数据：web.text / web.dom / web.store / web.global / web.net / web.diag。\n\n"
                        + "五、省事的约定\n"
                        + "不要一次拉全部工具，需要哪个直接调。级别 0 只读 / 1 常规 / 2 全权，超了回 E_LEVEL，让用户去面板提级别。");
                return rpcResult(id, r.toString());
            }
            if ("ping".equals(method)) {
                return rpcResult(id, "{}");
            }
            if ("tools/list".equals(method)) {
                JSONObject r = new JSONObject();
                r.put("tools", mcpTools());
                return rpcResult(id, r.toString());
            }
            if ("tools/call".equals(method)) {
                String name = params.optString("name", "");
                JSONObject args = params.optJSONObject("arguments");
                if (args == null) {
                    args = new JSONObject();
                }
                long t0 = System.currentTimeMillis();
                String rr = oneCall(name, args);
                audit(name, args, t0);
                boolean bad = false;
                try {
                    bad = !new JSONObject(rr).optBoolean("ok", true);
                } catch (Throwable t) {
                    bad = false;
                }
                JSONObject content = new JSONObject();
                content.put("type", "text");
                content.put("text", rr);
                JSONArray arr = new JSONArray();
                arr.put(content);
                JSONObject r = new JSONObject();
                r.put("content", arr);
                r.put("isError", bad);
                try {
                    r.put("structuredContent", new JSONObject(rr));
                } catch (Throwable t) {
                }
                return rpcResult(id, r.toString());
            }
            if ("resources/list".equals(method) || "prompts/list".equals(method)) {
                return rpcResult(id, "{\"resources\":[],\"prompts\":[]}");
            }
            return rpcError(id, -32601, "不支持的方法：" + method);
        } catch (Throwable t) {
            return rpcError(id, -32603, "内部错误：" + t);
        }
    }

    static String errJson(String msg) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"ok\":false,\"err\":\"").append(esc(msg)).append("\",\"error\":\"").append(esc(msg))
                .append("\",\"code\":\"").append(Api.codeOf(msg)).append("\"}");
        return sb.toString();
    }

    static String esc(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"' || c == '\\') {
                sb.append('\\').append(c);
            } else if (c == '\n') {
                sb.append("\\n");
            } else if (c == '\r') {
                sb.append("\\r");
            } else if (c == '\t') {
                sb.append("\\t");
            } else if (c < ' ') {
                sb.append(' ');
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    static final java.util.HashMap<String, Long> MCP_SESS = new java.util.HashMap<String, Long>();
    static final java.util.HashSet<Socket> HOLD = new java.util.HashSet<Socket>();

    static class Sse {
        Socket s;
        OutputStream o;
        String id;
        volatile boolean closed;
    }

    static final java.util.HashMap<String, Sse> SSES = new java.util.HashMap<String, Sse>();

    static void sseOpen(final Socket s) throws Throwable {
        final Sse e = new Sse();
        e.id = newToken();
        e.s = s;
        e.o = s.getOutputStream();
        String h = "HTTP/1.1 200 OK\r\n"
                + "Content-Type: text/event-stream; charset=utf-8\r\n"
                + "Cache-Control: no-store\r\n"
                + "Connection: keep-alive\r\n"
                + "Access-Control-Allow-Origin: *\r\n"
                + "X-Accel-Buffering: no\r\n\r\n"
                + "event: endpoint\ndata: /message?sessionId=" + e.id + "\n\n";
        e.o.write(h.getBytes("UTF-8"));
        e.o.flush();
        synchronized (SSES) {
            SSES.put(e.id, e);
            while (SSES.size() > 8) {
                String first = null;
                java.util.Iterator<String> it = SSES.keySet().iterator();
                if (it.hasNext()) {
                    first = it.next();
                }
                if (first == null) {
                    break;
                }
                Sse old = SSES.remove(first);
                if (old != null) {
                    old.closed = true;
                }
            }
        }
        synchronized (HOLD) {
            HOLD.add(s);
        }
        Rec.add("MCP SSE 连上 " + e.id);
        Thread th = new Thread(new Runnable() {
            public void run() {
                while (!e.closed) {
                    try {
                        Thread.sleep(15000);
                    } catch (Throwable t) {
                    }
                    try {
                        e.o.write(": ping\n\n".getBytes("UTF-8"));
                        e.o.flush();
                    } catch (Throwable t) {
                        e.closed = true;
                    }
                }
                synchronized (SSES) {
                    SSES.remove(e.id);
                }
                try {
                    e.s.close();
                } catch (Throwable t) {
                }
            }
        }, "tyxy-sse");
        th.setDaemon(true);
        th.start();
    }

    static void sseWrite(String id, String json) {
        Sse e;
        synchronized (SSES) {
            e = SSES.get(id);
        }
        if (e == null || e.closed) {
            return;
        }
        try {
            e.o.write(("event: message\ndata: " + json + "\n\n").getBytes("UTF-8"));
            e.o.flush();
        } catch (Throwable t) {
            e.closed = true;
        }
    }

    static void sendH(Socket s, int code, String ctype, byte[] body, String extra) throws Throwable {
        StringBuilder h = new StringBuilder();
        h.append("HTTP/1.1 ").append(code).append(' ').append(code == 204 ? "No Content" : (code == 200 ? "OK" : (code == 202 ? "Accepted" : (code == 401 ? "Unauthorized" : (code == 405 ? "Method Not Allowed" : "OK"))))).append("\r\n");
        h.append("Content-Type: ").append(ctype).append("\r\n");
        h.append("Content-Length: ").append(body.length).append("\r\n");
        h.append("Cache-Control: no-store\r\n");
        h.append("Connection: close\r\n");
        h.append("Access-Control-Allow-Origin: *\r\n");
        h.append("Access-Control-Allow-Headers: *\r\n");
        h.append("Access-Control-Allow-Methods: GET, POST, DELETE, OPTIONS\r\n");
        h.append("Access-Control-Expose-Headers: Mcp-Session-Id, MCP-Protocol-Version\r\n");
        if (extra != null && extra.length() > 0) {
            h.append(extra).append("\r\n");
        }
        h.append("\r\n");
        OutputStream o = s.getOutputStream();
        o.write(h.toString().getBytes("UTF-8"));
        o.write(body);
        o.flush();
    }

    static void send(Socket s, int code, String ctype, byte[] body, String cookie) throws Throwable {
        send(s, code, ctype, body, cookie, null);
    }

    static void send(Socket s, int code, String ctype, byte[] body, String cookie, String dispo) throws Throwable {
        StringBuilder h = new StringBuilder();
        h.append("HTTP/1.1 ").append(code).append(' ').append(code == 200 ? "OK" : (code == 401 ? "Unauthorized" : (code == 404 ? "Not Found" : (code == 403 ? "Forbidden" : (code == 429 ? "Too Many" : "Err"))))).append("\r\n");
        h.append("Content-Type: ").append(ctype).append("\r\n");
        h.append("Content-Length: ").append(body.length).append("\r\n");
        h.append("Cache-Control: no-store\r\n");
        h.append("Connection: close\r\n");
        h.append("Access-Control-Allow-Origin: *\r\n");
        h.append("Access-Control-Allow-Headers: *\r\n");
        h.append("Access-Control-Allow-Methods: GET, POST, DELETE, OPTIONS\r\n");
        h.append("Access-Control-Expose-Headers: Mcp-Session-Id, MCP-Protocol-Version\r\n");
        if (cookie != null) {
            h.append("Set-Cookie: ").append(cookie).append("\r\n");
        }
        if (dispo != null) {
            h.append("Content-Disposition: ").append(dispo).append("\r\n");
        }
        h.append("\r\n");
        OutputStream o = s.getOutputStream();
        o.write(h.toString().getBytes("UTF-8"));
        o.write(body);
        o.flush();
    }

    static String asset(String name) {
        try {
            if (Res.ctx() == null) {
                return null;
            }
            InputStream in = Res.ctx().getAssets().open(name);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] b = new byte[8192];
            int n;
            while ((n = in.read(b)) > 0) {
                bo.write(b, 0, n);
            }
            in.close();
            return new String(bo.toByteArray(), "UTF-8");
        } catch (Throwable t) {
            return null;
        }
    }

    static String login() {
        String h = asset("login.html");
        if (h != null) {
            return h;
        }
        return "<!doctype html><meta charset=utf-8><title>蜥蜴</title><body style=background:#0b0f14;color:#dbe6f2;font-family:sans-serif><h3>蜥蜴 AI 服务</h3><form method=get action=/login>密码 <input name=p type=password> <button>进入</button></form>";
    }

    static String page() {
        if (htmlCache != null) {
            return htmlCache;
        }
        String h = asset("admin.html");
        if (h == null) {
            h = "<!doctype html><meta charset=utf-8><body style=background:#0b0f14;color:#dbe6f2><h3>管理台缺失</h3><p>assets/admin.html 没打进包。</p>";
        }
        htmlCache = h;
        return h;
    }

    static String skillMd() {
        StringBuilder sb = new StringBuilder();
        sb.append("# 蜥蜴 AI 接口（skill.md）\n");
        sb.append("\n");
        sb.append("## 一页速查（先看这段，后面是完整方法表）\n");
        sb.append("\n");
        sb.append("不确定用哪个方法就 `help`：不带参看板块 → `help web` 看这个板块的全部方法名 → `help web.pathSet` 看参数、示例、级别、易错点。别凭印象编方法名。\n");
        sb.append("\n");
        sb.append("全部方法名的紧凑索引一次取完：`GET /map`（返回 15 个板块各自的方法名，冒号后是级别）。\n");
        sb.append("\n");
        sb.append("板块与方法（只列入口，全量靠 help）：\n");
        sb.append("\n");
        sb.append("- start：help、sys.info、sys.ping、sys.layer、mode.info、task.list、cfg.get、cfg.set、log.tail、log.list、log.export\n");
        sb.append("- mem：mem.setType、mem.search、mem.searchRange、mem.refine、mem.count、mem.list、mem.read、mem.write、mem.freeze、mem.unfreeze、mem.hex、mem.engine\n");
        sb.append("- **web（网页/H5 全量，42 个，改数值是核心）**：\n");
        sb.append("  - 数值：web.status、web.nums、web.scan、web.find、web.get、web.set、web.setByLabel、web.lock、web.unlock、web.frozen、web.deep、web.key、web.val、web.path、web.pathSet\n");
        sb.append("  - 结构：web.sel、web.attr、web.attrSet\n");
        sb.append("  - 外观：web.css、web.rule、web.img\n");
        sb.append("  - 操作：web.click、web.input、web.wait、web.frames\n");
        sb.append("  - 内容：web.html、web.txt、web.text、web.dom\n");
        sb.append("  - 数据：web.store、web.global、web.net、web.diag\n");
        sb.append("  - 万能：web.eval（跑任意 JS，L1）\n");
        sb.append("  - 导航：web.reload、web.nav、web.scroll、web.cookie\n");
        sb.append("  - 接入：web.peers、web.views、web.inject、web.attach\n");
        sb.append("- app：app.list、app.info、app.open、proc.list、proc.self\n");
        sb.append("- hook：hook.matrix、hook.off、inj.list、inj.set\n");
        sb.append("- win：win.create、win.text、win.btn、win.slider、win.switch、win.show、win.hide、win.close、win.list、ui.toast、ball.svc、ball.why、ball.reset、ball.mode\n");
        sb.append("- tap：tap.at、tap.stat、able.status、able.tap、able.click、able.text、able.find、able.swipe、able.key、able.scroll、perm.status、perm.ask\n");
        sb.append("- net：net.rule.list、net.rule.add、net.rule.del、net.rule.toggle、net.rule.test、net.rule.apply、net.rule.reset\n");
        sb.append("- res：res.list、res.applyDir、res.restore、res.tex.add、res.tex.list、res.tex.on\n");
        sb.append("- fx：esp.on、esp.box、esp.dot、esp.health、aim.on、aim.at、aim.fire、aim.set、sens.aim、sens.set、smi.set\n");
        sb.append("- pack：pack.list、pack.info、pack.files、pack.read、pack.write、pack.run、pack.enable、pack.new、pack.delete、pack.build、pack.check、pack.stop、pack.import、pack.export\n");
        sb.append("- file：file.ls、file.read、file.write、file.rm、file.stat、fs.ls、fs.read、fs.write、fs.rm、fs.copy、doc.read、doc.write、fix.replace、fix.setKV\n");
        sb.append("- auth：auth.status、auth.ask、shizuku.status、shizuku.ask、shizuku.exec、dhizuku.status、dhizuku.ask、dhizuku.exec、dhizuku.scopes、dhizuku.setScopes、root.status、root.ask、root.exec、scope.dump、scope.set\n");
        sb.append("- stealth：stealth.status、stealth.traces、stealth.set\n");
        sb.append("\n");
        sb.append("网页/H5 的标准打法（engine 是 WebView 时，全程自己动手，不要让用户点按钮）：\n");
        sb.append("1. `web.peers` 看哪个进程的 web 大于 0；目标在别的进程就每次调用带 pid。`web.views` 列实例，`web.inject {i}` 强制装一次并自检，`web.attach {i}` 钉住，最后 `web.status` 看到 has=1 才算通。\n");
        sb.append("2. 要改数字：`web.nums` 列页面上能改的数字 → `web.set {i,v,lock}`；canvas 游戏数值不在 DOM，走 `web.deep`/`web.key`（按关键词）/`web.val`（按当前值）找路径 p → `web.path` 读 → `web.pathSet` 写。\n");
        sb.append("3. 要改界面：`web.sel` 拿元素 → `web.css`/`web.attrSet`/`web.img` 改单个，`web.rule` 整页改；`web.click` 点、`web.input` 填。\n");
        sb.append("4. 实在没有现成方法：`web.eval {\"js\":\"...\"}` 直接跑 JS。\n");
        sb.append("\n");

        sb.append("这是一个跑在安卓设备里的内存与脚本工具，你现在通过 HTTP 调它。\n\n");
        sb.append("## 怎么调\n\n");
        sb.append("POST `/rpc`，body 是 JSON：`{\"method\":\"方法名\",\"params\":{...}}`，返回 `{\"ok\":true,\"data\":...}`。\n\n");
        sb.append("所有请求都要带登录后的 Cookie（`tk=...`）。没登录先 `POST /login`，body `{\"p\":\"密码\"}`。\n\n");
        sb.append("也可以用 `POST /mcp` 走标准 JSON-RPC 2.0，或 `POST /call` 走最简单的 `{\"method\":\"sys.info\",\"params\":{}}`。\n\n");
        sb.append("## 先读说明书（三层，推荐第一步就调）\n\n");
        sb.append("- `help`：不带参数，返回板块清单（板块 id、中文名、一句话、方法数）\n");
        sb.append("- `help 板块id`（如 `help mem`、`help web`）：这个板块下所有功能名和一句说明\n");
        sb.append("- `help 方法名`（如 `help web.set`）：参数逐个解释、可直接照抄的示例、级别要求、易错点、同类方法\n\n");
        sb.append("不知道用什么就 help，不要凭印象编方法名。\n\n");
        sb.append("## 先确认连得上\n\n");
        sb.append("- `GET /ping`：不用登录，返回应用名、版本、端口、当前模式。能收到就说明端口通了。\n");
        sb.append("- `GET /status`：登录后，返回 `sys.info` 的全部字段加上运行时长、请求数、会话数、各能力走的通道。开局先调它。\n");
        sb.append("- `GET /tools.json`：完整方法表（含级别与示例），比这份文档更细。\n");
        sb.append("- 也支持 `GET /rpc?method=mem.count&params={}`，浏览器里能直接点，方便排查。\n");
        sb.append("- **批量调用**：`POST /rpc` body 传 `{\"calls\":[{\"method\":\"sys.info\"},{\"method\":\"fs.ls\",\"params\":{\"path\":\"/sdcard\"}}]}`，一次返回 `{\"ok\":true,\"count\":N,\"results\":[...]}`，最多 50 条。省事也省来回。\n");
        sb.append("- **可用性自检**：`GET /selftest` 返回 `{ok, level, fs, auth, able, tools, hint}`，一眼看出端口通不通、文件通道走哪条、授权通道当前优先哪个、无障碍连上没。先调它再干活，少走弯路。\n\n");
        sb.append("## 两种运行模式\n\n");
        sb.append("`sys.info` 的 `mode` 是 `full`（普通模式：root + LSPosed，全功能）或 `box`（容器模式：免 root 容器/虚拟机）。模式是第一次启动自动判的，用户可以在面板里随时切。\n\n");
        sb.append("容器模式下**功能没有被关掉**，只是换了条路：\n\n");
        sb.append("- 内存：先走 native `process_vm_readv`，不通再走 `/proc/<pid>/mem`；两条都不通就换路——`file.read`/`file.write` 改它的配置和存档、`net.rule.add` 改网络返回、`script.run` 跑 `uiScan`/`uiClick` 改界面、`res.tex.add` 换贴图。别直接告诉用户「用不了」。\n");
        sb.append("- hook：容器把模块塞进目标进程，注入项、改包、资源替换、ESP/自瞄/传感器全部照常可用，只是只对容器里装的应用生效。\n");
        sb.append("- 文件：能看应用自己可见的范围和 /sdcard，别家应用的私有目录读不到，这是系统沙箱。\n\n");
        sb.append("遇到某个方法回 `{\"ok\":false}`，先看 `error` 再决定换路，不要据此判定整个服务不可用。\n\n");
        sb.append("## 授权级别\n\n");
        sb.append("每个方法有级别，L0 只读、L1 普通、L2 高危。当前开到的级别见 `sys.info` 的 `level`。超级别会返回错误，不会偷偷执行。\n\n");
        sb.append("## 典型流程\n\n");
        sb.append("1. `sys.info` 看包名、引擎、内存通道能不能用。\n");
        sb.append("2. `mem.setType` + `mem.search` 搜一个已知数值。\n");
        sb.append("3. 让用户在应用里改变这个值，再 `mem.refine {\"op\":\"changed\"}`，几轮后 `mem.count` 变小。\n");
        sb.append("4. `mem.list` 看候选，`mem.write` 改成目标值，必要时 `mem.freeze` 锁住。\n\n");
        sb.append("## 方法表\n\n");
        try {
            JSONArray arr = Api.tools().getJSONArray("tools");
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                sb.append("- **").append(o.optString("name")).append("** (L").append(o.optInt("level")).append(")：");
                sb.append(o.optString("desc")).append("　示例 `").append(o.optString("sample")).append("`\n");
            }
        } catch (Throwable t) {
        }
        sb.append("\n## 脚本语言\n\n");
        sb.append("是 Lua 的一个子集：有 local / if / while / for / break / return / 字符串拼接 .. 和算术比较，没有 function 定义和闭包。\n\n");
        sb.append("确认可用的内置（参数就是常见那种）：\n\n");
        sb.append("- 内存：`search(type, v)` 搜（type 4=整型 16=浮点）、`searchRange(lo, hi, type)`、`searchAll(v)`、`refine(\"eq\"/\"inc\"/\"dec\"/\"changed\"/\"range\", v)`、`count()`、`get(i)`、`set(i, v)`、`editAll(v)`、`addAll(v)`、`freeze(i, v)`、`freezeAll(v)`、`unfreeze(i)`、`hex(addr, rows)`、`unknown(type)`、`unknownFilter(\"inc\")`、`near(addr, range)`。\n");
        sb.append("- 操作屏幕：`click(x, y)`、`swipe(x1, y1, x2, y2, ms)`、`longPress(x, y, ms)`、`doubleTap(x, y)`、`multiTap(x, y, n, gap)`、`uiScan(\"文字\")` 找控件、`uiClick(\"文字\")` 点控件、`uiList()` 列出当前界面文字、`pixel(x, y)` 取色、`findColor(颜色, tol)`、`tapColor(颜色, tol)`、`imgTap(\"图名\", 阈值)`。\n");
        sb.append("- 时间与输出：`sleep(ms)`、`sleepRand(a, b)`、`wait(ms)`、`toast(s)`、`log(s)`、`print(s)`。\n");
        sb.append("- 文件：`fileRead(路径)`、`fileWrite(路径, 内容)`、`fileList(脚本集id)`，路径必须在模块数据目录或脚本集目录里。\n");
        sb.append("- 脚本集：`packList()`、`packInfo(id)`、`packRun(id, 脚本)`、`packBoot(id)`、`packStop(id)`、`packDir(id)`。\n\n");
        sb.append("还有 100 多个（hook、抓包、弱网、OCR、变速、宏、触发器等），名字和用法在面板「脚本」页的函数列表里，按需查。\n\n");
        sb.append("## 脚本窗口\n\n");
        sb.append("脚本能自己在手机上弹出小窗口，用来做开关面板、数值滑杆，用户点一下就跑你写的代码。\n\n");
        sb.append("```\nw = win(\"自瞄设置\", 250)\nwinText(w, \"当前状态：开\")\nwinSwitch(w, \"锁头\", true, \"cfgSet('aim', V)\")   // V 是 1 或 0\nwinSlider(w, \"平滑\", 1, 10, 5, \"cfgSet('smooth', V)\")  // V 是滑到的数\nwinBtn(w, \"应用\", \"toast('已应用')\")\nwinShow(w)\n```\n\n");
        sb.append("回调里能拿到两个变量：`V` 当前值（开关 1/0、滑杆是数、按钮固定 1），`W` 是窗口号。回调也只是一段脚本，能给 winText 改字、能再开窗口、能调任何接口。\n\n");
        sb.append("关闭：`winHide(w)` 只是收起来还能 winShow，`winClose(w)` 彻底销毁，`winClear(w)` 清空里面的控件重新加。\n\n");
        sb.append("## 系统层、点屏幕、陀螺仪、值编码\n\n");
        sb.append("这四样是给「FPS 这类要准星和点击」的游戏准备的，全部有开关，也都能用 API 或脚本驱动。\n\n");
        sb.append("- **点屏幕**：`tap.at {\"xy\":\"360,640\"}`。三条通道自动挑：进程内把按下抬起派发给窗口（最稳，不越权）→ 有 root 用 `input tap` → 最后试 Instrumentation。返回里 `chan` 说明这次走的哪条，`tap.stat` 看累计成败。别假定一定成功，先看返回。\n");
        sb.append("- **系统层**：`sys.layer {\"op\":\"on\"}`。把一层界面直接挂到当前应用窗口上（不要悬浮窗权限），里面有输入框和按钮，卡片外点一下就是点游戏一下，`pass` 控制转发还是吞掉。适合人在手机上操作；纯脚本用 `click` 就够了。\n");
        sb.append("- **陀螺仪自瞄**：`sens.aim {\"op\":\"lock\",\"dx\":40,\"dy\":-12}` 把「屏幕还差多少像素」交给它，它每帧往陀螺仪里加一点角速度并自动衰减，推到位就停。`k` 灵敏度、`decay` 衰减、`swap`/`flip` 对轴。脚本里对应 `gyroOn(v)`、`aimLock(dx,dy)`、`aimK(k)`、`aimDecay(d)`、`aimAxis(swap,fx,fy)`、`aimHits()`。\n");
        sb.append("- **值编码**：`smi.set {\"op\":\"k\",\"mul\":2,\"add\":1}`。有些游戏内存里存的是 值×2+1，开了之后 `mem.search` 和写值都自动换算，你照游戏里看到的数字填就行。脚本里 `smiOn(v)`、`smiK(mul,add)`、`smiEnc(v)`、`smiDec(v)`。\n\n");
        sb.append("## 授权通道：Shizuku / Dhizuku / root\n\n");
        sb.append("三条独立的路，谁的方便走谁，全都能在界面上点、也能用 API 和脚本调。\n\n");
        sb.append("- **Shizuku**：`shizuku.ask` 拉授权页（手机得先装 Shizuku 并跑起来），点允许就行；`shizuku.status` 看授权；`shizuku.exec {\"cmd\":\"...\"}` 用它的身份跑 shell。脚本里 `shState()`、`shGranted()`、`shExec(cmd)`。\n");
        sb.append("- **Dhizuku**：`dhizuku.ask` 直接弹它自己的授权页，点允许即生效；`dhizuku.status` 看设备所有者是谁、给没给授权；`dhizuku.exec {\"cmd\":\"...\"}` 在授权后用它的身份跑命令；`dhizuku.ver` 看服务端版本。前提是手机里装了 Dhizuku 并激活成设备所有者。脚本里 `dzState()`、`dzAsk()`、`dzOk()`、`dzVer()`、`dzExec(cmd)`。\n");
        sb.append("- **root**：`root.ask` 跑一次 su，弹的是你 root 管理器（Magisk / KernelSU / APatch）的框，点允许就拿到；`root.exec {\"cmd\":\"...\"}` 执行；`root.status` 看当前状态。脚本里 `rootState()`、`rootAsk()`、`rootOk()`、`su(cmd)`。\n\n");
        sb.append("拿不到某一条不影响别的：三条都不通时，界面操作走无障碍、文件走普通存储权限。别假设一定成功，调完先看返回里的 granted / state。\n\n");
        sb.append("**先看整体再动手**：`auth.status` 一次返回三条通道各自状态、`best` 当前优先通道、`bestName` 中文名、`text` 一段人话、`hint` 用法。要做特权操作先查它，别一条条试。`auth.ask` 会按 Shizuku → Dhizuku → root 的顺序挑一条能弹的去申请（必须在界面线程，后台拉不起授权页）。脚本里 `authState()`、`authBest()`、`authAsk()`。\n\n");
        sb.append("**三种激活方式的差别**（和 InstallerX-Revived 同一套判断）：Shizuku 靠它自己的服务进程，授权框由 Shizuku 弹，给 shell 级；Dhizuku 靠设备所有者（DeviceOwner），授权框由 Dhizuku 弹，给的是系统管理级；root 靠 su，框由 Magisk/KernelSU/APatch 弹。三者都不需要重启应用。\n\n");
        sb.append("## 文件与目录\n\n");
        sb.append("一套接口，四个后端自动挑：`direct`（普通存储权限）→ `root` → `shizuku` → `dhizuku`。`fs.backend` 告诉你现在走的是哪个。\n\n");
        sb.append("- `fs.ls {\"path\":\"/data/data/com.x\"}` 列目录；有 root 或 Shizuku 就能读别的应用私有目录。\n");
        sb.append("- `fs.read` / `fs.write` / `fs.rm` / `fs.copy` / `fs.stat` / `fs.find`。特权通道写文件走 base64 传输，中文、引号、换行都不会坏。\n");
        sb.append("- SAF 目录授权：`doc.status` / `doc.list` / `doc.read` / `doc.write` / `doc.rm`。授权动作要在界面点（系统文件选择器），授权一次长期有效，不用特权就能读写那个目录。\n");
        sb.append("- 改文件：`fix.bak` 备份成 `.tyxybak` → `fix.setKV`（JSON 的 \"key\": 值、`key=值`、xml 的 name/value 三种写法都认）或 `fix.replace`（文本或正则）→ 不满意 `fix.restore` 还原。\n\n");
        sb.append("权限分工（记这个就不会乱试）：\n\n");
        sb.append("- **只有普通权限**：公共存储（/sdcard 下自己的目录）、SAF 授权过的目录。\n");
        sb.append("- **Shizuku**：shell 身份。能 `exec` 跑命令、能读大部分受保护目录、能改系统设置里 shell 能改的部分；读 `/data/data` 下个别应用仍可能被拒。\n");
        sb.append("- **Dhizuku**：设备所有者身份。能 `exec`、能读写被委托的设备管理范围（`dhizuku.scopes` / `setScopes`），适合装应用、改应用权限这类系统管理动作，不是拿来读文件的。\n");
        sb.append("- **root**：最全。全盘读写（含 /data/data）、能改任何配置文件、能注入进程。改游戏配置文件这类需求走这条最稳。\n\n");
        sb.append("改文件的标准姿势：先 `fix.bak`，再 `fix.setKV` / `fix.replace`，跑起来不对就 `fix.restore`。别直接写，写了没备份就只能重下。\n\n");
        sb.append("## 日志导出与作用域\n\n");
        sb.append("- **出问题先导日志**：`log.export` 打一份 txt 到 `Download/TYXY/logs/`，里面有版本、机型、系统、位数、运行模式、文件通道、授权通道、无障碍、隐身方式、脚本集数、AI 端口、权限明细、三通道状态、自检每项、启动日志尾部、崩溃记录、容器日志尾部、作用域配置。让用户把这份发回来，比问十句有用。`log.list` 看导过哪些，`log.clear {\"keep\":5}` 只留最近几份。\n");
        sb.append("- **作用域**：`scope.dump` 看哪些应用被单独设过；`scope.set {\"pkg\":\"com.x\",\"on\":true}` 让本模块只对这个应用生效；`scope.clear` 取消限制。规则落在共享目录 `LizardBox/scope/<包名>.txt`，模块注入前会读（`Main` 里 `Scope.allowed`），容器里的 32 位读的是同一份文件，两边不会打架。没这个文件就是不限制。\n\n");
        sb.append("## 脚本集\n\n");
        sb.append("脚本集 = 模块数据目录下 `packs/<id>/` 的一个文件夹，一套功能打成一包，能启用、能互相调用、能导出。\n\n");
        sb.append("最少两个文件：\n\n");
        sb.append("```\nmanifest.json\nboot.lua\n```\n\n");
        sb.append("manifest.json 字段：`name` 显示名、`ver` 版本、`author` 作者、`desc` 一句说明、`entry` 入口脚本（默认 boot.lua）、`init` 初始化脚本（默认 init.lua）、`icon` 图标（可选，相对路径）。\n\n");
        sb.append("目录里可以放任意 `.lua` 和 `res/` 资源，脚本用 `packRun(\"别的集\", \"别的脚本.lua\")` 互相调，`packDir(\"自己的id\")` 拿到自己目录路径去读 res 里的图。\n\n");
        sb.append("上线流程（全部能用 API 做）：`pack.new` 建空壳 → `pack.write` 写 manifest 和脚本 → `pack.run` 试跑 → `pack.enable {on:true}` 设为开机自启。\n\n");
        sb.append("`init.lua` 是安装时跑一次的脚本：别人导入你这个集的 zip，它就自动执行，适合写默认配置、建数据文件、检查环境。用 `PACK_INIT` 判断自己是不是在初始化阶段。\n\n");
        sb.append("分发：`pack.export` 打成一个合集 zip（多个集装在一个 zip 里），别人 `pack.import` 一次全装，每个集的 init 自动跑。面板「脚本集」页也有「导出合集」按钮，生成的 zip 在 Download。\n\n");
        sb.append("用户侧：面板「脚本集」页能导入 zip、新建、改脚本、启停、删除；启用后每次进应用自动跑 boot.lua（可以在那页关掉这个自动行为）。\n\n");
        sb.append("## 外观与档位\n\n");
        sb.append("- `ui.theme {index}` 或 `{next:true}` 换主题，四套：墨绿夜景、深海蓝夜、浅色白昼、琥珀夜。换完整面板配色立刻生效。\n");
        sb.append("- `ui.anim {on}` 面板弹起与切页动画开关，机器卡就关掉。\n");
        sb.append("- `ui.workLevel {index}` 后台线程档：0 省电 2 条、1 标准 3 条、2 性能 6 条。切档会重建线程池，正在排队的任务会被清掉。\n");
        sb.append("- `ui.memLevel {index}` 内存档：影响搜索块大小（256KB / 1MB / 2MB）和结果上限（4 万 / 12 万 / 24 万）。省电档搜得慢但不容易被系统和内存压力干掉。\n\n");
        sb.append("## 钩子矩阵\n\n");
        sb.append("`hook.matrix` 返回所有已挂的钩子：来源、方法、成功与否、失败原因。\n\n");
        sb.append("两层概念要分清：\n\n");
        sb.append("- **共 N 层**是正常的，Xposed 允许多个模块挂同一个方法，链式执行各干各的。\n");
        sb.append("- **冲突**是同一个方法上有多层都在改结果（setResult 或整体替换），后设的会盖掉先设的，功能就莫名其妙不生效。矩阵会把这种标出来并给层数，`hook.off {key}` 关掉一层。\n\n");
        sb.append("改了 `Inj.*` 的开关要重启目标应用才生效，热关不掉已经挂上的钩子。\n\n");
        sb.append("## 改包规则\n\n");
        sb.append("一行一条：`out|in  hex|text|re  原文=>替换  @目标`，行首加 `off` 先不生效。\n\n");
        sb.append("目标限定只改某个服务器，支持 `*`、`*:443`、`1.2.3.4:80`、`192.168.*.*:*`，不写就是所有连接都改。这条很关键：全局改一个握手字节会命中所有连接，加上目标就只动你想动的那条。\n\n");
        sb.append("- `net.rule.list` 看全表、命中次数和写法；`net.rule.add {line}` 加一条；`net.rule.del {index}`、`net.rule.toggle {index}` 按序号处理；`net.rule.apply {text}` 整表替换。\n");
        sb.append("- `net.rule.test {hex, out, host, port}` 拿一段字节离线试跑，不下发真实流量，改规则前先用它验。\n");
        sb.append("- 命中次数只有真在生产流量里改成功了才加一，看到 0 就是这条没生效，多半是目标写错或者字节不对。\n\n");
        sb.append("## 资源与模型替换\n\n");
        sb.append("三层能力，按资源放在哪选：\n\n");
        sb.append("1. **可写目录里的文件**：游戏把模型贴图放 `/sdcard/Android/data/<包名>/files` 时，`res.applyDir {dir, glob, res}` 一次把目录下所有匹配文件换成资源库里的那份（递归、每个都留 `.tyxybak` 备份）。UE 的 `.pak`、Cocos 的 `.plist` 同理由此整包换。`res.restore` 一键全还原，`res.list` 看换过哪些。\n");
        sb.append("2. **apk 里的 assets**：`Res.add(\"A\", 路径, 资源名)` 挂载后每次启动都生效，不用改 apk。\n");
        sb.append("3. **Unity 运行时贴图**：`res.tex.add {name, res}` 按贴图名挂钩子，游戏用 `ImageConversion.LoadImage` 从字节加载贴图时替换掉（热更、下载式资源走这条）。`res.tex.list` 看映射与命中，`res.tex.on` 开关。AssetBundle 里打包好的贴图不走这条路，那种只能整包换文件。\n\n");
        sb.append("**边界**：pk 内的 AssetBundle/UE pak 内部资源不能在内存里单独换一个，需要重打包资源包；本模块不做重打包。模型（mesh）没有通用的运行时替换入口，能换的是贴图、音频、配置和整个资源包文件。\n\n");
        sb.append("## 画面绘制（透视叠加）\n\n");
        sb.append("叠加层是一块全屏透明 View，画在宿主界面最上层，不挡触摸。脚本里直接调：\n\n");
        sb.append("- `espOn(1)` 总开关，`espClear()` 清空。\n");
        sb.append("- `espDot(x, y, 颜色, 半径)`、`espBox(x1, y1, x2, y2, 颜色, 线宽)`、`espLine(x1, y1, x2, y2, 颜色, 线宽)`、`espText(x, y, 文字, 颜色, 字号)`、`espHealth(x, y, 宽, 高, 比例, 颜色)`。\n");
        sb.append("- `espCross(开关, 大小)` 屏幕准星，`espCount()` 看数量。\n");
        sb.append("坐标都是屏幕像素，左上角原点。颜色是 ARGB 整数，比如 `0xFF2EE6A8` 是品牌绿。每帧刷新，脚本只负责往里塞图元。\n\n");
        sb.append("## 自瞄\n\n");
        sb.append("- `aimOn()` / `aimOff()` 开关，`aimAt(x, y)` 给目标屏幕坐标，`aimFire()` 立刻扫一次。\n");
        sb.append("- `aimSet(速度, 视野半径, 抖动, 间隔毫秒, 分段数)`。速度越大每段位移越快；目标超出视野半径不动；抖动是给终点加的随机像素偏移，看着更自然。\n");
        sb.append("实现是往宿主 DecorView 注入 DOWN→MOVE×N→UP，不是模拟无障碍点击，也不需要额外权限。\n\n");
        sb.append("## 传感器注入\n\n");
        sb.append("- `sensOn(1)` 总开关（挂 `SensorManager.registerListener`，把回调换成包装层）。\n");
        sb.append("- `sensGyro(偏移X, 偏移Y, 偏移Z, 缩放)` 陀螺仪，`sensAcc(偏移X, 偏移Y, 偏移Z)` 加速度，`sensFreeze(1)` 冻结成零，`sensHits()` 看改过多少次。\n");
        sb.append("开关要在游戏注册监听之前打开才有效，所以先开注入再进游戏。\n\n");
        sb.append("\n## 限制\n\n");
        sb.append("- 文件只能读写模块自己的数据目录，越界返回 403。\n");
        sb.append("- 无 root 时读内存走 procmem 通道；通道不通 `mem.search` 会直接报错。\n");
        sb.append("- 32 位容器里 native 通道不可用，只能跑 Java 部分。\n");
        return sb.toString();
    }
}
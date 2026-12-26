package com.tyxy.ga;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;

import org.json.JSONArray;
import org.json.JSONObject;

public class Ai {

    public static final class Msg {
        public String role;
        public String content;
        public String reasoning;

        public Msg(String r, String c, String rs) {
            role = r;
            content = c;
            reasoning = rs;
        }
    }

    public interface Cb {
        void onDelta(String content, String reasoning);

        void onDone(boolean ok, String err, String model);
    }

    static final ArrayList<Msg> hist = new ArrayList<Msg>();
    static volatile boolean busy;
    static volatile boolean cancelled;
    static volatile String model = "";
    static volatile String lastContent = "";

    static final int HARD_CAP = 16000;
    static final int MSG_BUDGET = 12000;

    public static JSONArray trimMessages(JSONArray msgs) {
        if (msgs == null) {
            return new JSONArray();
        }
        if (msgs.length() <= 2) {
            return msgs;
        }
        int total = 0;
        for (int i = 0; i < msgs.length(); i++) {
            JSONObject m = msgs.optJSONObject(i);
            if (m != null) {
                total += m.optString("content", "").length();
            }
        }
        if (total <= MSG_BUDGET) {
            return msgs;
        }
        JSONArray out = new JSONArray();
        out.put(msgs.optJSONObject(0));
        int keepTail = 4;
        int start = msgs.length() - keepTail;
        for (int i = start; i < msgs.length(); i++) {
            out.put(msgs.optJSONObject(i));
        }
        return out;
    }

    static String endpoint() {
        String e = Cfg.get("aiurl", "https://chagpt.ai");
        return e == null ? "" : e.trim().replaceAll("/+$", "");
    }

    static boolean showReasoning() {
        return "1".equals(Cfg.get("aireason", "0"));
    }

    static int histLimit() {
        int n = Cfg.getInt("aihist", 12);
        if (n < 2) {
            return 2;
        }
        return n > 60 ? 60 : n;
    }

    public static synchronized ArrayList<Msg> snapshot() {
        ArrayList<Msg> out = new ArrayList<Msg>();
        for (int i = 0; i < hist.size(); i++) {
            Msg m = hist.get(i);
            out.add(new Msg(m.role, m.content, m.reasoning));
        }
        return out;
    }

    public static synchronized void reset() {
        hist.clear();
        lastContent = "";
    }

    public static synchronized void append(String role, String content) {
        if (content == null || content.length() == 0) {
            return;
        }
        hist.add(new Msg(role, content, ""));
        trimHist();
    }

    public static boolean busy() {
        return busy;
    }

    public static boolean isCancelled() {
        return cancelled;
    }

    public static void stop() {
        cancelled = true;
    }

    public static void ask(String prompt, Cb cb) {
        if (prompt == null || prompt.trim().length() == 0) {
            if (cb != null) {
                cb.onDone(false, "空内容", "");
            }
            return;
        }
        if (busy) {
            if (cb != null) {
                cb.onDone(false, "正在回答上一条，先停止再发", "");
            }
            return;
        }
        busy = true;
        cancelled = false;
        model = "";
        lastContent = "";
        final String q = prompt.trim();
        Work.io(new Runnable() {
            public void run() {
                doAsk(q, cb);
            }
        }, "tyxy-ai");
    }

    static void doAsk(String q, Cb cb) {
        String content = "";
        String reasoning = "";
        HttpURLConnection c = null;
        String err = null;
        try {
            JSONArray msgs = new JSONArray();
            synchronized (Ai.class) {
                int lim = histLimit();
                int from = hist.size() > lim ? hist.size() - lim : 0;
                for (int i = from; i < hist.size(); i++) {
                    Msg m = hist.get(i);
                    if (m.content == null || m.content.length() == 0) {
                        continue;
                    }
                    JSONObject o = new JSONObject();
                    o.put("role", m.role);
                    o.put("content", m.content);
                    msgs.put(o);
                }
            }
            JSONObject um = new JSONObject();
            um.put("role", "user");
            um.put("content", q);
            msgs.put(um);
            msgs = trimMessages(msgs);
            JSONObject body = new JSONObject();
            body.put("messages", msgs);

            URL u = new URL(endpoint() + "/api/chat");
            c = (HttpURLConnection) u.openConnection();
            c.setConnectTimeout(8000);
            c.setReadTimeout(25000);
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            OutputStream o = c.getOutputStream();
            o.write(body.toString().getBytes("UTF-8"));
            o.flush();
            o.close();

            int code = c.getResponseCode();
            if (code == 429) {
                drainError(c);
                err = "请求太频繁被限流，稍后再试";
            } else if (code >= 400) {
                drainError(c);
                err = "服务返回 HTTP " + code;
            } else {
                InputStream in = c.getInputStream();
                BufferedReader br = new BufferedReader(new InputStreamReader(in, "UTF-8"));
                String line;
                while ((line = br.readLine()) != null) {
                    if (cancelled) {
                        err = "已停止";
                        break;
                    }
                    if (line.length() == 0 || line.charAt(0) == ':') {
                        continue;
                    }
                    if (!line.startsWith("data:")) {
                        continue;
                    }
                    String data = line.substring(5).trim();
                    if (data.length() == 0 || "[DONE]".equals(data)) {
                        continue;
                    }
                    JSONObject j;
                    try {
                        j = new JSONObject(data);
                    } catch (Throwable t) {
                        continue;
                    }
                    String mdl = j.optString("model", "");
                    if (mdl.length() > 0) {
                        model = mdl;
                    }
                    JSONArray ch = j.optJSONArray("choices");
                    if (ch == null || ch.length() == 0) {
                        continue;
                    }
                    JSONObject first = ch.optJSONObject(0);
                    if (first == null) {
                        continue;
                    }
                    JSONObject d = first.optJSONObject("delta");
                    if (d == null) {
                        continue;
                    }
                    String dc = d.optString("content", "");
                    String dr = d.optString("reasoning", "");
                    if (dc.length() > 0) {
                        content = appendCap(content, dc);
                        if (cb != null) {
                            cb.onDelta(content, reasoning);
                        }
                    }
                    if (dr.length() > 0) {
                        reasoning = appendCap(reasoning, dr);
                        if (cb != null) {
                            cb.onDelta(content, reasoning);
                        }
                    }
                }
                try {
                    br.close();
                } catch (Throwable t) {
                }
            }
        } catch (Throwable t) {
            err = "网络或读取失败：" + shortMsg(t);
        } finally {
            if (c != null) {
                try {
                    c.disconnect();
                } catch (Throwable t) {
                }
            }
            final boolean ok = err == null && content.trim().length() > 0;
            final String fe = err == null ? "" : err;
            final String fm = model;
            if (ok) {
                lastContent = content;
                synchronized (Ai.class) {
                    hist.add(new Msg("user", q, ""));
                    hist.add(new Msg("assistant", content, showReasoning() ? reasoning : ""));
                    trimHist();
                }
            } else {
                lastContent = "";
            }
            busy = false;
            Work.ui(new Runnable() {
                public void run() {
                    if (cb != null) {
                        cb.onDone(ok, fe, fm);
                    }
                }
            });
        }
    }

    static void drainError(HttpURLConnection c) {
        try {
            InputStream es = c == null ? null : c.getErrorStream();
            if (es != null) {
                byte[] b = new byte[4096];
                while (es.read(b) > 0) {
                }
                es.close();
            }
        } catch (Throwable t) {
        }
    }

    static String appendCap(String base, String add) {
        if (base == null) {
            base = "";
        }
        if (add == null) {
            return base;
        }
        int left = HARD_CAP - base.length();
        if (left <= 0) {
            return base;
        }
        if (add.length() > left) {
            add = add.substring(0, left);
        }
        return base + add;
    }

    static void trimHist() {
        int lim = histLimit();
        while (hist.size() > lim) {
            hist.remove(0);
        }
    }

    static String shortMsg(Throwable t) {
        String s = t.getMessage();
        if (s == null) {
            s = t.getClass().getSimpleName();
        }
        s = s.replace('\n', ' ').replace('\r', ' ');
        if (s.length() > 80) {
            s = s.substring(0, 80);
        }
        return s;
    }

    public static String requestOnce(JSONArray msgs, StringBuilder reasoningOut) {
        HttpURLConnection c = null;
        StringBuilder content = new StringBuilder();
        StringBuilder reasoning = new StringBuilder();
        try {
            msgs = trimMessages(msgs);
            JSONObject body = new JSONObject();
            body.put("messages", msgs);
            URL u = new URL(endpoint() + "/api/chat");
            c = (HttpURLConnection) u.openConnection();
            c.setConnectTimeout(8000);
            c.setReadTimeout(25000);
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            OutputStream o = c.getOutputStream();
            o.write(body.toString().getBytes("UTF-8"));
            o.flush();
            o.close();
            int code = c.getResponseCode();
            if (code == 429) {
                drainError(c);
                throw new RuntimeException("请求太频繁被限流，稍后再试");
            }
            if (code >= 400) {
                drainError(c);
                throw new RuntimeException("服务返回 HTTP " + code);
            }
            InputStream in = c.getInputStream();
            BufferedReader br = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            String line;
            while ((line = br.readLine()) != null) {
                if (cancelled) {
                    throw new RuntimeException("已停止");
                }
                if (line.length() == 0 || line.charAt(0) == ':') {
                    continue;
                }
                if (!line.startsWith("data:")) {
                    continue;
                }
                String data = line.substring(5).trim();
                if (data.length() == 0 || "[DONE]".equals(data)) {
                    continue;
                }
                JSONObject j;
                try {
                    j = new JSONObject(data);
                } catch (Throwable t) {
                    continue;
                }
                JSONArray ch = j.optJSONArray("choices");
                if (ch == null || ch.length() == 0) {
                    continue;
                }
                JSONObject first = ch.optJSONObject(0);
                if (first == null) {
                    continue;
                }
                JSONObject d = first.optJSONObject("delta");
                if (d == null) {
                    continue;
                }
                String dc = d.optString("content", "");
                String dr = d.optString("reasoning", "");
                if (dc.length() > 0) {
                    content.append(dc);
                }
                if (dr.length() > 0) {
                    reasoning.append(dr);
                }
            }
            try {
                br.close();
            } catch (Throwable t) {
            }
            if (reasoningOut != null) {
                reasoningOut.append(reasoning.toString());
            }
            return content.toString();
        } catch (RuntimeException re) {
            throw re;
        } catch (Throwable t) {
            throw new RuntimeException("网络或读取失败：" + shortMsg(t));
        } finally {
            if (c != null) {
                try {
                    c.disconnect();
                } catch (Throwable t) {
                }
            }
        }
    }

    public static String chat(String prompt) {
        if (busy) {
            return "ERR: 正在回答上一条";
        }
        ask(prompt, null);
        long end = System.currentTimeMillis() + 30000;
        while (busy && System.currentTimeMillis() < end) {
            try {
                Thread.sleep(60);
            } catch (Throwable t) {
                break;
            }
        }
        return lastContent.length() > 0 ? lastContent : "ERR: 没拿到回答";
    }
}

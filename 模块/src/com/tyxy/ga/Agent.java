package com.tyxy.ga;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;

public class Agent {

    public interface Cb {
        void onAction(String name, String args, String result);

        void onDone(boolean ok, String err, String answer);
    }

    static final int MAX_ROUNDS = 6;
    static final int RESULT_CAP = 800;
    static final ArrayList<String> actions = new ArrayList<String>();
    static volatile boolean busy;

    public static boolean busy() {
        return busy;
    }

    public static void stop() {
        Ai.stop();
    }

    public static String chatSync(String prompt) {
        if (busy) {
            return "ERR: 正在执行上一条";
        }
        final String[] out = {""};
        final Object latch = new Object();
        run(prompt, new Cb() {
            public void onAction(String name, String args, String result) {
            }

            public void onDone(boolean ok, String e, String ans) {
                out[0] = ok ? ans : "ERR: " + e;
                synchronized (latch) {
                    latch.notify();
                }
            }
        });
        long end = System.currentTimeMillis() + 30000;
        synchronized (latch) {
            while (out[0].length() == 0 && System.currentTimeMillis() < end) {
                try {
                    latch.wait(80);
                } catch (Throwable t) {
                    break;
                }
            }
        }
        return out[0].length() > 0 ? out[0] : "ERR: 超时";
    }

    public static ArrayList<String> actions() {
        synchronized (actions) {
            return new ArrayList<String>(actions);
        }
    }

    public static void clearActions() {
        synchronized (actions) {
            actions.clear();
        }
    }

    public static void run(String question, Cb cb) {
        if (question == null || question.trim().length() == 0) {
            if (cb != null) {
                cb.onDone(false, "空内容", "");
            }
            return;
        }
        if (busy) {
            if (cb != null) {
                cb.onDone(false, "正在执行上一条", "");
            }
            return;
        }
        busy = true;
        Work.io(new Runnable() {
            public void run() {
                loop(question.trim(), cb);
            }
        }, "tyxy-agent");
    }

    static void loop(String q, Cb cb) {
        Ai.cancelled = false;
        String answer = "";
        String err = null;
        JSONArray msgs = new JSONArray();
        try {
            JSONObject sys = new JSONObject();
            sys.put("role", "system");
            sys.put("content", systemPrompt());
            msgs.put(sys);
            JSONObject um = new JSONObject();
            um.put("role", "user");
            um.put("content", q);
            msgs.put(um);

            String lastFailTool = "";
            int failStreak = 0;
            for (int round = 0; round < MAX_ROUNDS; round++) {
                if (Ai.isCancelled()) {
                    err = "已停止";
                    break;
                }
                msgs = Ai.trimMessages(msgs);
                String ans = Ai.requestOnce(msgs, null);
                ToolBlock tb = parseTool(ans);
                if (tb == null) {
                    answer = ans == null ? "" : ans.trim();
                    break;
                }
                JSONObject assistant = new JSONObject();
                assistant.put("role", "assistant");
                assistant.put("content", ans);
                msgs.put(assistant);

                String result = exec(tb);
                String line = tb.name + " " + tb.args.toString() + " → " + truncate(result);
                synchronized (actions) {
                    actions.add(line);
                }
                if (cb != null) {
                    cb.onAction(tb.name, tb.args.toString(), truncate(result));
                }

                JSONObject toolMsg = new JSONObject();
                toolMsg.put("role", "tool");
                toolMsg.put("name", tb.name);
                toolMsg.put("content", truncate(result));
                msgs.put(toolMsg);

                boolean hardFail = result.startsWith("拒绝：") || result.startsWith("失败：") || result.startsWith("ERR:");
                if (hardFail) {
                    if (tb.name.equals(lastFailTool)) {
                        failStreak++;
                    } else {
                        lastFailTool = tb.name;
                        failStreak = 1;
                    }
                    if (failStreak >= 2) {
                        err = "工具「" + tb.name + "」连续失败，已停止重试：" + truncate(result);
                        break;
                    }
                } else {
                    lastFailTool = "";
                    failStreak = 0;
                }
            }
            if (answer.length() == 0 && err == null) {
                err = "达到最大轮次还没给出结论";
            }
        } catch (Throwable t) {
            err = t.getMessage() == null ? t.toString() : t.getMessage();
            answer = "";
        } finally {
            busy = false;
        }
        final boolean ok = err == null && answer.length() > 0;
        final String fe = err == null ? "" : err;
        final String fm = answer;
        Work.ui(new Runnable() {
            public void run() {
                if (cb != null) {
                    cb.onDone(ok, fe, fm);
                }
            }
        });
    }

    static String exec(ToolBlock tb) {
        int lv = Api.levelOf(tb.name);
        if (lv > Bridge.level) {
            return "拒绝：该方法需要 L" + lv + " 授权，当前只开到 L" + Bridge.level;
        }
        String r = Api.call(tb.name, tb.args);
        try {
            JSONObject o = new JSONObject(r);
            if (o.optBoolean("ok", true)) {
                Object d = o.opt("data");
                return d == null ? "ok" : String.valueOf(d);
            }
            return "失败：" + o.optString("error", o.optString("err", "未知错误"));
        } catch (Throwable t) {
            return r;
        }
    }

    static String systemPrompt() {
        StringBuilder b = new StringBuilder();
        b.append("你是这个安卓修改工具内置的助手，可以直接调用本机工具完成用户要求的操作。\n");
        b.append("可用工具清单（name / 用途 / 参数示例 / 级别 0只读 1常规 2全权）：\n");
        try {
            JSONObject t = Api.tools();
            JSONArray arr = t.optJSONArray("tools");
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o == null) {
                        continue;
                    }
                    JSONObject sample = o.optJSONObject("sample");
                    String desc = o.optString("desc", "");
                    if (desc.length() > 40) {
                        desc = desc.substring(0, 40);
                    }
                    String smp = sample == null ? "{}" : sample.toString();
                    if (smp.length() > 80) {
                        smp = smp.substring(0, 80);
                    }
                    b.append("- ").append(o.optString("name")).append("：").append(desc)
                            .append("；示例 ").append(smp)
                            .append("；L").append(o.optInt("level")).append("\n");
                }
            }
        } catch (Throwable t) {
        }
        b.append("\n当前状态快照：\n");
        b.append(snapshot());
        b.append("\n调用协议：需要执行动作时，在回答里输出一个工具块，格式为 JSON：\n");
        b.append("{\"name\":\"方法名\",\"args\":{参数}}\n");
        b.append("工具结果会回填给你，你可以继续调下一个工具；全部做完后用自然语言告诉用户结果。不要编造工具结果里没有的数值。工具返回授权不够或失败时如实说明，不要反复重试。\n");
        return b.toString();
    }

    static String snapshot() {
        StringBuilder b = new StringBuilder();
        b.append("sys.info: ").append(safeCall("sys.info")).append("\n");
        b.append("web.status: ").append(safeCall("web.status")).append("\n");
        ArrayList<String> hits = Net.hitsView(15, "", "");
        b.append("最近抓包(").append(hits.size()).append("条): ");
        for (String h : hits) {
            b.append(trunc60(h)).append(" | ");
        }
        b.append("\n");
        b.append("inj.list: ").append(safeCall("inj.list")).append("\n");
        return b.toString();
    }

    static String safeCall(String m) {
        try {
            return Api.call(m, new JSONObject());
        } catch (Throwable t) {
            return t.getMessage() == null ? m : t.getMessage();
        }
    }

    static String truncate(String s) {
        if (s == null) {
            return "";
        }
        return s.length() > RESULT_CAP ? s.substring(0, RESULT_CAP) + "…" : s;
    }

    static String trunc60(String s) {
        if (s == null) {
            return "";
        }
        return s.length() > 60 ? s.substring(0, 60) : s;
    }

    static ToolBlock parseTool(String text) {
        if (text == null || text.length() == 0) {
            return null;
        }
        String json = firstJsonObject(text);
        if (json == null) {
            return null;
        }
        try {
            JSONObject o = new JSONObject(json);
            String name = o.optString("name", o.optString("tool", ""));
            name = name == null ? "" : name.trim();
            if (name.length() == 0) {
                return null;
            }
            ToolBlock tb = new ToolBlock();
            tb.name = name;
            Object args = o.opt("args");
            if (args instanceof JSONObject) {
                tb.args = (JSONObject) args;
            } else if (args instanceof String) {
                String as = ((String) args).trim();
                if (as.length() > 0) {
                    try {
                        tb.args = new JSONObject(as);
                    } catch (Throwable x2) {
                        tb.args = new JSONObject();
                    }
                } else {
                    tb.args = new JSONObject();
                }
            } else {
                tb.args = new JSONObject();
            }
            return tb;
        } catch (Throwable x) {
            return null;
        }
    }

    static String firstJsonObject(String text) {
        int start = text.indexOf('{');
        if (start < 0) {
            return null;
        }
        int depth = 0;
        boolean inStr = false;
        char esc = 0;
        for (int i = start; i < text.length(); i++) {
            char c = text.charAt(i);
            if (inStr) {
                if (esc != 0) {
                    esc = 0;
                } else if (c == '\\') {
                    esc = '\\';
                } else if (c == '"') {
                    inStr = false;
                }
                continue;
            }
            if (c == '"') {
                inStr = true;
            } else if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0) {
                    return text.substring(start, i + 1);
                }
            }
        }
        return null;
    }

    static class ToolBlock {
        String name = "";
        JSONObject args = new JSONObject();
    }
}

package com.tyxy.ga;

import android.content.Context;

import java.util.ArrayList;
import java.util.HashMap;

public class Vm {

    public static volatile boolean stop;
    public static volatile boolean running;
    static final StringBuilder LOG = new StringBuilder();

    public static String log() {
        synchronized (LOG) {
            return LOG.toString();
        }
    }

    public static void logln(String s) {
        synchronized (LOG) {
            if (LOG.length() > 20000) {
                LOG.delete(0, 12000);
            }
            LOG.append(s).append('\n');
        }
    }

    public static void clear() {
        synchronized (LOG) {
            LOG.setLength(0);
        }
    }

    public static volatile long deadline;
    static int budgetMin = 30;

    public static void setBudget(int min) {
        budgetMin = min < 1 ? 1 : min;
    }

    static void tick() {
        if (deadline > 0 && System.currentTimeMillis() > deadline) {
            deadline = 0;
            throw new RuntimeException("脚本超过 " + budgetMin + " 分钟，已强制结束（可在严格模式里调）");
        }
    }

    static int cbBusy;

    public static void runPart(final String code, final android.app.Activity act, final HashMap<String, Object> seed) {
        if (cbBusy >= 8) {
            logln("回调太多，跳过一条");
            return;
        }
        cbBusy++;
        stop = false;
        deadline = budgetMin > 0 ? System.currentTimeMillis() + budgetMin * 60000L : 0;
        Work.run(new Runnable() {
            public void run() {
                try {
                    Object[] ast = parse(lex(code));
                    HashMap<String, Object> env = new HashMap<String, Object>();
                    env.put("act", act);
                    if (seed != null) {
                        env.putAll(seed);
                    }
                    exec(ast, env);
                } catch (Throwable t) {
                    logln("回调错误：" + (t.getMessage() == null ? t.toString() : t.getMessage()));
                } finally {
                    cbBusy--;
                }
            }
        }, "tyxy-cb");
    }

    public static void runLine(String code) {
        if (code == null || code.trim().length() == 0) {
            return;
        }
        final String src = code;
        Work.run(new Runnable() {
            public void run() {
                try {
                    Object[] ast = parse(lex(src));
                    HashMap<String, Object> env = new HashMap<String, Object>();
                    env.put("act", Panel.act());
                    exec(ast, env);
                } catch (Throwable t) {
                    logln("终端错误：" + (t.getMessage() == null ? t.toString() : t.getMessage()));
                }
            }
        }, "tyxy-term");
    }

    public static String ask(String prompt, String def) {
        return Terminal.ask(prompt, def == null ? "" : def);
    }

    public static void run(final String code, final android.app.Activity act) {
        if (running) {
            return;
        }
        stop = false;
        deadline = budgetMin > 0 ? System.currentTimeMillis() + budgetMin * 60000L : 0;
        running = true;
        Work.run(new Runnable() {
            public void run() {
                long t0 = System.currentTimeMillis();
                logln("开始 " + t0 % 100000);
                try {
                    Object[] ast = parse(lex(code));
                    HashMap<String, Object> env = new HashMap<String, Object>();
                    env.put("act", act);
                    exec(ast, env);
                    logln("脚本结束，用时 " + ((System.currentTimeMillis() - t0) / 1000) + " 秒");
                } catch (Throwable t) {
                    logln("错误：" + (t.getMessage() == null ? t.toString() : t.getMessage()));
                } finally {
                    running = false;
                    stop = false;
                    deadline = 0;
                }
            }
        }, "tyxy-script");
    }

    static final String[] KW = {"if", "then", "else", "elseif", "end", "while", "do", "for", "local", "break", "and", "or", "not", "true", "false", "nil", "return"};

    static boolean isKw(String s) {
        for (int i = 0; i < KW.length; i++) {
            if (KW[i].equals(s)) { return true; }
        }
        return false;
    }

    static ArrayList<String> lex(String s) {
        ArrayList<String> t = new ArrayList<String>();
        int i = 0;
        int n = s.length();
        while (i < n) {
            char c = s.charAt(i);
            if (c == ' ' || c == '\t' || c == '\r') { i++; continue; }
            if (c == '\n') { t.add("\n"); i++; continue; }
            if (c == '-' && i + 1 < n && s.charAt(i + 1) == '-') {
                while (i < n && s.charAt(i) != '\n') { i++; }
                continue;
            }
            if (c == '"' || c == '\'') {
                char q = c;
                i++;
                StringBuilder b = new StringBuilder();
                while (i < n && s.charAt(i) != q) {
                    if (s.charAt(i) == '\\' && i + 1 < n) {
                        i++;
                        char e = s.charAt(i);
                        if (e == 'n') { b.append('\n'); }
                        else if (e == 't') { b.append('\t'); }
                        else { b.append(e); }
                    } else {
                        b.append(s.charAt(i));
                    }
                    i++;
                }
                i++;
                t.add("\"" + b.toString().replace("\\", "\\\\").replace("\"", "\\\"") + "\"");
                continue;
            }
            if (Character.isDigit(c) || (c == '.' && i + 1 < n && Character.isDigit(s.charAt(i + 1)))) {
                int j = i;
                while (j < n && (Character.isDigit(s.charAt(j)) || s.charAt(j) == '.')) { j++; }
                t.add(s.substring(i, j));
                i = j;
                continue;
            }
            if (Character.isLetter(c) || c == '_') {
                int j = i;
                while (j < n && (Character.isLetterOrDigit(s.charAt(j)) || s.charAt(j) == '_')) { j++; }
                t.add(s.substring(i, j));
                i = j;
                continue;
            }
            if (i + 1 < n) {
                String two = s.substring(i, i + 2);
                if ("==".equals(two) || "~=".equals(two) || "<=".equals(two) || ">=".equals(two) || "..".equals(two)) {
                    t.add(two);
                    i += 2;
                    continue;
                }
            }
            t.add(String.valueOf(c));
            i++;
        }
        return t;
    }

    static int P;
    static ArrayList<String> T;

    static String peek() {
        while (P < T.size() && "\n".equals(T.get(P))) { P++; }
        return P < T.size() ? T.get(P) : "";
    }

    static String next() {
        String s = peek();
        P++;
        return s;
    }

    static void need(String s) {
        String g = next();
        if (!s.equals(g)) {
            throw new RuntimeException("需要 " + s + "，实际 " + g + " @" + P);
        }
    }

    static Object[] parse(ArrayList<String> tk) {
        T = tk;
        P = 0;
        Object[] body = block(new String[]{"end", "else", "elseif"});
        return body;
    }

    static Object[] block(String[] stop) {
        ArrayList<Object> out = new ArrayList<Object>();
        while (true) {
            String s = peek();
            if (s.length() == 0) { break; }
            boolean end = false;
            for (int i = 0; i < stop.length; i++) {
                if (stop[i].equals(s)) { end = true; }
            }
            if (end) { break; }
            int before = P;
            out.add(stmt());
            if (P == before) {
                throw new RuntimeException("解析卡在第 " + P + " 个词附近：" + peek());
            }
        }
        return out.toArray();
    }

    static Object[] stmt() {
        String s = peek();
        if ("if".equals(s)) {
            next();
            Object cond = expr();
            need("then");
            Object[] a = block(new String[]{"end", "else", "elseif"});
            Object[] b = new Object[0];
            String t = peek();
            if ("elseif".equals(t)) {
                Object[] sub = stmt();
                b = new Object[]{sub};
            } else if ("else".equals(t)) {
                next();
                b = block(new String[]{"end"});
                need("end");
            } else {
                need("end");
            }
            return new Object[]{"if", cond, a, b};
        }
        if ("while".equals(s)) {
            next();
            Object cond = expr();
            need("do");
            Object[] a = block(new String[]{"end"});
            need("end");
            return new Object[]{"while", cond, a};
        }
        if ("for".equals(s)) {
            next();
            String v = next();
            need("=");
            Object a = expr();
            need(",");
            Object b = expr();
            Object c = new Object[]{"num", 1.0};
            if (",".equals(peek())) {
                next();
                c = expr();
            }
            need("do");
            Object[] body = block(new String[]{"end"});
            need("end");
            return new Object[]{"for", v, a, b, c, body};
        }
        if ("local".equals(s)) {
            next();
            String v = next();
            Object e = new Object[]{"num", 0.0};
            if ("=".equals(peek())) {
                next();
                e = expr();
            }
            return new Object[]{"local", v, e};
        }
        if ("break".equals(s)) {
            next();
            return new Object[]{"break"};
        }
        if ("return".equals(s)) {
            next();
            if (!"\n".equals(peek()) && peek().length() > 0) { expr(); }
            return new Object[]{"break"};
        }
        if (Character.isLetter(s.charAt(0)) && !isKw(s) && P + 1 < T.size() && "=".equals(T.get(P + 1))) {
            String v = next();
            next();
            Object e = expr();
            return new Object[]{"set", v, e};
        }
        Object e = expr();
        return new Object[]{"expr", e};
    }

    static Object expr() {
        return orExpr();
    }

    static Object orExpr() {
        Object l = andExpr();
        while ("or".equals(peek())) {
            next();
            l = new Object[]{"bin", "or", l, andExpr()};
        }
        return l;
    }

    static Object andExpr() {
        Object l = cmpExpr();
        while ("and".equals(peek())) {
            next();
            l = new Object[]{"bin", "and", l, cmpExpr()};
        }
        return l;
    }

    static Object cmpExpr() {
        Object l = addExpr();
        while (true) {
            String o = peek();
            if ("==".equals(o) || "~=".equals(o) || "<".equals(o) || ">".equals(o) || "<=".equals(o) || ">=".equals(o)) {
                next();
                l = new Object[]{"bin", o, l, addExpr()};
            } else {
                return l;
            }
        }
    }

    static Object addExpr() {
        Object l = mulExpr();
        while (true) {
            String o = peek();
            if ("+".equals(o) || "-".equals(o) || "..".equals(o)) {
                next();
                l = new Object[]{"bin", o, l, mulExpr()};
            } else {
                return l;
            }
        }
    }

    static Object mulExpr() {
        Object l = powExpr();
        while (true) {
            String o = peek();
            if ("*".equals(o) || "/".equals(o) || "%".equals(o)) {
                next();
                l = new Object[]{"bin", o, l, powExpr()};
            } else {
                return l;
            }
        }
    }

    static Object powExpr() {
        Object l = unary();
        while ("^".equals(peek())) {
            next();
            l = new Object[]{"bin", "^", l, unary()};
        }
        return l;
    }

    static Object unary() {
        String s = peek();
        if ("-".equals(s)) {
            next();
            return new Object[]{"neg", unary()};
        }
        if ("not".equals(s)) {
            next();
            return new Object[]{"not", unary()};
        }
        return primary();
    }

    static Object primary() {
        String s = next();
        if (s.length() == 0) {
            return new Object[]{"num", 0.0};
        }
        if ("(".equals(s)) {
            Object e = expr();
            need(")");
            return e;
        }
        if ("true".equals(s)) { return new Object[]{"num", 1.0}; }
        if ("false".equals(s)) { return new Object[]{"num", 0.0}; }
        if ("nil".equals(s)) { return new Object[]{"num", 0.0}; }
        if (s.charAt(0) == '"') {
            return new Object[]{"str", s.substring(1, s.length() - 1).replace("\\\"", "\"").replace("\\\\", "\\")};
        }
        if (Character.isDigit(s.charAt(0))) {
            return new Object[]{"num", Double.parseDouble(s)};
        }
        if ("(".equals(peek())) {
            next();
            ArrayList<Object> args = new ArrayList<Object>();
            if (!")".equals(peek())) {
                args.add(expr());
                while (",".equals(peek())) {
                    next();
                    args.add(expr());
                }
            }
            need(")");
            return new Object[]{"call", s, args.toArray()};
        }
        return new Object[]{"var", s};
    }

    static boolean truth(Object v) {
        if (v == null) { return false; }
        if (v instanceof Double) { return ((Double) v) != 0; }
        if (v instanceof String) { return ((String) v).length() > 0; }
        return true;
    }

    public static String help() {
        return "【内存】\n"
                + "search(type, value) 按值搜，返回条数\n"
                + "searchRange(type, lo, hi) 范围搜\n"
                + "searchAll(value) 整数/浮点/双精度各搜一遍\n"
                + "searchStr(text) 搜字符串，searchStr16 搜宽字符\n"
                + "refine(op, value) 二次筛，op=eq/gt/lt/range/inc/dec/same\n"
                + "count() 结果条数  get(i) 第 i 条的地址  set(i, v) 写第 i 条\n"
                + "editAll(v) 全部改成 v  addAll(v) 全部加 v\n"
                + "freeze(addr, type, v) 冻结  unfreeze(addr) 解冻  freezeAll(v) 全部冻结\n"
                + "clear() 清空结果  aob(hex) 按字节特征搜\n"
                + "group() 结果按值分组  vec(type, addr) 读写向量  hex(addr, rows) 看十六进制\n"
                + "addrOf(值) 找值所在地址  chainOf(addr) 找指针链\n"
                + "【网络】\n"
                + "netOut(on) 出站改写开关  netIn(on) 入站改写开关  netCap(on) 抓包开关\n"
                + "rule(text) 整表设规则  ruleAdd(line) 追加  ruleList() 看清单\n"
                + "ruleText(i) 看某条  ruleDel(i) 删  ruleToggle(i) 开关  ruleTest(hex, out) 试跑\n"
                + "http(url, body, headers) 发请求，body 为空就是 GET，返回响应文本\n"
                + "ai(prompt) 问内置 AI，返回回答文本，免登录直连\n"
                + "aiAgent(prompt) 让 AI 自主调工具完成任务，多轮执行后返回结论，受当前授权级别约束\n"
                + "jsonGet(text, path) 从 JSON 取字段，path 写 a.b[0].c\n"
                + "【画面与识别】\n"
                + "ocr(x, y, w, h) 识别文字  ocrRaw() 原始结果  ocrOff() 关掉\n"
                + "imgFind(图, 阈值) 找图  imgTap(图) 找到就点  capOn(on) 截屏开关  capColor(x, y) 取色\n"
                + "tapGlyph(文字) 点到某个字上\n"
                + "【点击】\n"
                + "tap(x, y) 点  flowStart(点列表, 间隔) 连点  flowStop() 停  syncSend(文本) 同步发送\n"
                + "【加速与注入】\n"
                + "speed(v) 倍速  offset(ms) 时间偏移  rapid(on) 连点加速  budget(min) 脚本时限\n"
                + "nativeOk() 看 native 层通不通  nativeClock(v) 时钟  nativeSpeed(v) 速度\n"
                + "【窗口】\n"
                + "win(title, w) 建窗口  winText(id, 文字) 加字  winBtn(id, 名, 代码) 加按钮\n"
                + "winSlider(id, 名, min, max, 值, 代码) 滑杆  winSwitch(id, 名, on, 代码) 开关\n"
                + "winShow(id) 显示  winHide(id) 隐藏  winClose(id) 关闭  winClear(id) 清空  winTitle(id, 标题)\n"
                + "【脚本集】\n"
                + "packList() 列全部  packInfo(id) 详情  packRun(id, 脚本) 跑  packStop() 停\n"
                + "packBoot(id) 跑入口  packDir(id) 目录路径\n"
                + "【文件】\n"
                + "fileRead(path) 读  fileWrite(path, 内容) 写  fileList(dir) 列目录\n"
                + "【界面与系统】\n"
                + "toast(文字) 弹提示  log(内容) 写日志  sleep(毫秒) 等一会儿\n"
                + "clip() 读剪贴板  clip(文字) 写剪贴板\n"
                + "cfgGet(key, 默认) 读配置  cfgSet(key, 值) 写配置\n"
                + "theme(i) 换主题  anim(on) 动画开关  workLevel(i) 线程档位  memLevel(i) 内存档位\n"
                + "ballWhy() 球为什么看不到  ballReset() 球归位  ballMode(mode) 球方式\n"
                + "【透视】\n"
                + "espOn(on) 开关  espClear() 清屏  espDot(x, y, r) 点  espBox(x1, y1, x2, y2) 框\n"
                + "espLine(x1, y1, x2, y2) 线  espText(x, y, 文字) 字  espHealth(x, y, w, 比例) 血条\n"
                + "espCross(x, y) 准星  espCount() 图元数\n"
                + "【资源】\n"
                + "resApply(dir, glob, 资源) 批量替换  resRestore() 还原  resList() 看换过什么\n"
                + "resTex(名, 图) 挂贴图  resTexList() 看映射  resTexOn(on) 开关\n"
                + "hooks() 看钩子  hookConflicts() 看冲突";
    }

    static String httpReq(Object[] a) {
        java.net.HttpURLConnection c = null;
        try {
            String u = str(a.length > 0 ? a[0] : "");
            if (u.length() == 0) { return "ERR 地址是空的"; }
            String body = a.length > 1 ? str(a[1]) : "";
            String hs = a.length > 2 ? str(a[2]) : "";
            c = (java.net.HttpURLConnection) new java.net.URL(u).openConnection();
            c.setConnectTimeout(6000);
            c.setReadTimeout(9000);
            c.setInstanceFollowRedirects(true);
            c.setRequestProperty("User-Agent", "tyxy-vm/1.0");
            if (hs != null && hs.length() > 0 && !"nil".equals(hs)) {
                String[] lines = hs.split("\n");
                for (int i = 0; i < lines.length; i++) {
                    int p1 = lines[i].indexOf(':');
                    if (p1 > 0) {
                        c.setRequestProperty(lines[i].substring(0, p1).trim(), lines[i].substring(p1 + 1).trim());
                    }
                }
            }
            boolean post = body != null && body.length() > 0 && !"nil".equals(body);
            if (post) {
                c.setRequestMethod("POST");
                c.setDoOutput(true);
                if (c.getRequestProperty("Content-Type") == null) {
                    c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                }
                java.io.OutputStream o = c.getOutputStream();
                o.write(body.getBytes("UTF-8"));
                o.flush();
                o.close();
            }
            int code = c.getResponseCode();
            java.io.InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
            try {
                java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n1;
                while (is != null && (n1 = is.read(buf)) > 0 && bo.size() < 524288) {
                    bo.write(buf, 0, n1);
                }
                String r = new String(bo.toByteArray(), "UTF-8");
                return code >= 400 ? ("ERR " + code + " " + r) : r;
            } finally {
                try {
                    if (is != null) {
                        is.close();
                    }
                } catch (Throwable e) {
                }
            }
        } catch (Throwable t) {
            return "ERR " + (t.getMessage() == null ? t.toString() : t.getMessage());
        } finally {
            if (c != null) {
                try {
                    c.disconnect();
                } catch (Throwable e) {
                }
            }
        }
    }

    static String jsonGet(String s, String path) {
        try {
            if (s == null || s.length() == 0) { return ""; }
            Object cur = new org.json.JSONTokener(s).nextValue();
            String p1 = path == null ? "" : path.trim();
            if (p1.length() == 0) { return cur.toString(); }
            String[] parts = p1.split("\\.");
            for (int i = 0; i < parts.length; i++) {
                String k = parts[i];
                while (k.length() > 0 && k.charAt(0) == '[') {
                    int e = k.indexOf(']');
                    if (e < 0) { break; }
                    int idx = Integer.parseInt(k.substring(1, e).trim());
                    if (!(cur instanceof org.json.JSONArray)) { return ""; }
                    cur = ((org.json.JSONArray) cur).opt(idx);
                    k = k.substring(e + 1);
                }
                if (k.length() == 0) { continue; }
                if (!(cur instanceof org.json.JSONObject)) { return ""; }
                cur = ((org.json.JSONObject) cur).opt(k);
                if (cur == null) { return ""; }
            }
            if (cur == null) { return ""; }
            if (cur instanceof String) { return (String) cur; }
            return cur.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    static double d(Object v) {
        if (v instanceof Double) { return (Double) v; }
        if (v instanceof String) {
            try { return Double.parseDouble((String) v); } catch (Throwable t) { return 0; }
        }
        return 0;
    }

    static String str(Object v) {
        if (v == null) { return "nil"; }
        if (v instanceof Double) { return Mem.fmt((Double) v); }
        return String.valueOf(v);
    }

    static void exec(Object[] body, HashMap<String, Object> env) {
        for (int i = 0; i < body.length; i++) {
            if (stop) { throw new RuntimeException("已停止"); }
            run1((Object[]) body[i], env);
        }
    }

    static void run1(Object[] s, HashMap<String, Object> env) {
        String k = (String) s[0];
        if ("expr".equals(k)) {
            ev((Object[]) s[1], env);
        } else if ("set".equals(k)) {
            env.put((String) s[1], ev((Object[]) s[2], env));
        } else if ("local".equals(k)) {
            env.put((String) s[1], ev((Object[]) s[2], env));
        } else if ("if".equals(k)) {
            if (truth(ev((Object[]) s[1], env))) {
                exec((Object[]) s[2], env);
            } else {
                exec((Object[]) s[3], env);
            }
        } else if ("while".equals(k)) {
            int guard = 0;
            tick();
            while (truth(ev((Object[]) s[1], env))) {
                if (stop) { throw new RuntimeException("已停止"); }
                tick();
                exec((Object[]) s[2], env);
                if (++guard > 1000000) { throw new RuntimeException("死循环保护，已跑 100 万次"); }
            }
        } else if ("for".equals(k)) {
            String v = (String) s[1];
            double a = d(ev((Object[]) s[2], env));
            double b = d(ev((Object[]) s[3], env));
            double step = d(ev((Object[]) s[4], env));
            if (step == 0) { step = 1; }
            int guard = 0;
            for (double x = a; step > 0 ? x <= b : x >= b; x += step) {
                if (stop) { throw new RuntimeException("已停止"); }
                tick();
                env.put(v, x);
                exec((Object[]) s[5], env);
                if (++guard > 1000000) { throw new RuntimeException("死循环保护，已跑 100 万次"); }
            }
        }
    }

    static Object ev(Object[] e, HashMap<String, Object> env) {
        String k = (String) e[0];
        if ("num".equals(k) || "str".equals(k)) { return e[1]; }
        if ("var".equals(k)) { return env.get(e[1]); }
        if ("neg".equals(k)) { return -d(ev((Object[]) e[1], env)); }
        if ("not".equals(k)) { return truth(ev((Object[]) e[1], env)) ? 0.0 : 1.0; }
        if ("call".equals(k)) {
            String n = (String) e[1];
            Object[] as = (Object[]) e[2];
            Object[] av = new Object[as.length];
            for (int i = 0; i < as.length; i++) { av[i] = ev((Object[]) as[i], env); }
            return call(n, av, env);
        }
        if ("bin".equals(k)) {
            String op = (String) e[1];
            Object l = ev((Object[]) e[2], env);
            if ("and".equals(op)) {
                return truth(l) ? ev((Object[]) e[3], env) : 0.0;
            }
            if ("or".equals(op)) {
                return truth(l) ? l : ev((Object[]) e[3], env);
            }
            Object r = ev((Object[]) e[3], env);
            if ("..".equals(op)) { return str(l) + str(r); }
            if ("==".equals(op)) { return Math.abs(d(l) - d(r)) < 0.0001 ? 1.0 : 0.0; }
            if ("~=".equals(op)) { return Math.abs(d(l) - d(r)) < 0.0001 ? 0.0 : 1.0; }
            if ("<".equals(op)) { return d(l) < d(r) ? 1.0 : 0.0; }
            if (">".equals(op)) { return d(l) > d(r) ? 1.0 : 0.0; }
            if ("<=".equals(op)) { return d(l) <= d(r) ? 1.0 : 0.0; }
            if (">=".equals(op)) { return d(l) >= d(r) ? 1.0 : 0.0; }
            double x = d(l);
            double y = d(r);
            if ("+".equals(op)) { return x + y; }
            if ("-".equals(op)) { return x - y; }
            if ("*".equals(op)) { return x * y; }
            if ("/".equals(op)) { return y == 0 ? 0.0 : x / y; }
            if ("%".equals(op)) { return y == 0 ? 0.0 : x % y; }
            return Math.pow(x, y);
        }
        return 0.0;
    }

    static Object call(String n, Object[] a, HashMap<String, Object> env) {
        android.app.Activity act = env == null ? null : (android.app.Activity) env.get("act");
        if ("search".equals(n)) {
            int t = (int) d(a.length > 0 ? a[0] : 4.0);
            double v = d(a.length > 1 ? a[1] : 0.0);
            Mem.start(t, v, 0, 0, false);
            waitMem();
            logln("搜索 " + Mem.name(t) + " " + Mem.fmt(v) + " → " + Mem.addr.size());
            return (double) Mem.addr.size();
        }
        if ("searchRange".equals(n)) {
            int t = (int) d(a[0]);
            Mem.start(t, d(a[1]), d(a[2]), 1, false);
            waitMem();
            logln("范围搜索 " + Mem.addr.size());
            return (double) Mem.addr.size();
        }
        if ("refine".equals(n)) {
            String op = str(a[0]);
            int m;
            double x = 0;
            double y = 0;
            if ("eq".equals(op)) { m = 0; x = d(a[1]); }
            else if ("range".equals(op)) { m = 1; x = d(a[1]); y = d(a[2]); }
            else if ("inc".equals(op)) { m = 2; }
            else if ("dec".equals(op)) { m = 3; }
            else if ("same".equals(op)) { m = 4; }
            else { m = 5; }
            Mem.start(Mem.type, x, y, m, true);
            waitMem();
            logln("筛选 " + op + " → " + Mem.addr.size());
            return (double) Mem.addr.size();
        }
        if ("count".equals(n)) { return (double) Mem.addr.size(); }
        if ("get".equals(n)) {
            int i = (int) d(a[0]);
            if (i < 0 || i >= Mem.addr.size()) { return 0.0; }
            return Mem.peek(Mem.addr.get(i), Mem.type);
        }
        if ("set".equals(n)) {
            int i = (int) d(a[0]);
            if (i < 0 || i >= Mem.addr.size()) { return 0.0; }
            return Mem.write(Mem.addr.get(i), Mem.type, d(a[1])) ? 1.0 : 0.0;
        }
        if ("editAll".equals(n)) {
            Mem.editAll(d(a[0]));
            logln("全部写入 " + Mem.fmt(d(a[0])));
            return (double) Mem.addr.size();
        }
        if ("addAll".equals(n)) {
            Mem.editAdd(d(a[0]));
            return (double) Mem.addr.size();
        }
        if ("freeze".equals(n)) {
            int i = (int) d(a[0]);
            if (i >= 0 && i < Mem.addr.size()) {
                Mem.freeze(Mem.addr.get(i), Mem.type, d(a.length > 1 ? a[1] : Mem.peek(Mem.addr.get(i), Mem.type)));
            }
            return 1.0;
        }
        if ("freezeAll".equals(n)) {
            for (int i = 0; i < Mem.addr.size() && i < 200; i++) {
                Mem.freeze(Mem.addr.get(i), Mem.type, Mem.peek(Mem.addr.get(i), Mem.type));
            }
            return 1.0;
        }
        if ("unfreeze".equals(n)) { Mem.unfreezeAll(); return 1.0; }
        if ("clear".equals(n)) { Mem.reset(); return 0.0; }
        if ("aob".equals(n)) {
            int c = Mem.aob(str(a[0]));
            logln("特征码命中 " + c);
            return (double) c;
        }
        if ("searchStr".equals(n)) {
            int c = Mem.strSearch(str(a[0]), false);
            logln("字符串命中 " + c);
            return (double) c;
        }
        if ("searchStr16".equals(n)) {
            int c = Mem.strSearch(str(a[0]), true);
            logln("字符串命中 " + c);
            return (double) c;
        }
        if ("group".equals(n)) {
            String[] p = str(a[0]).split(";");
            double[] vs = new double[p.length];
            for (int i = 0; i < p.length; i++) {
                vs[i] = d(p[i]);
            }
            int c = Mem.groupSearch((int) d(a[1]), vs, (int) d(a[2]));
            logln("组搜索 " + c);
            return (double) c;
        }
        if ("vec".equals(n)) {
            String[] p = str(a[0]).split(",");
            int c = Mem.vecSearch(d(p[0]), d(p[1]), d(p[2]), d(p[3]), d(p[4]), d(p[5]));
            logln("坐标候选 " + c);
            return (double) c;
        }
        if ("hex".equals(n)) {
            logln(Mem.hexDump((long) d(a[0]), (int) d(a[1])));
            return 0.0;
        }
        if ("searchAll".equals(n)) {
            Mem.startAll(d(a[0]));
            waitMem();
            logln("多类型命中 " + (Mem.addr.size()));
            return (double) Mem.addr.size();
        }
        if ("editMul".equals(n)) {
            Mem.editMul(d(a[0]));
            return 1.0;
        }
        if ("addrOf".equals(n)) {
            int i = (int) d(a[0]);
            return i >= 0 && i < Mem.addr.size() ? (double) Mem.addr.get(i) : 0.0;
        }
        if ("chainOf".equals(n)) {
            int i = (int) d(a[0]);
            return i >= 0 && i < Mem.addr.size() ? Mem.chain(Mem.addr.get(i)) : "";
        }
        if ("netOut".equals(n)) {
            Net.setOut(truth(a[0]));
            return 1.0;
        }
        if ("netIn".equals(n)) {
            Net.setIn(truth(a[0]));
            return 1.0;
        }
        if ("nativeOk".equals(n)) {
            return Native.ok ? 1.0 : 0.0;
        }
        if ("nativeClock".equals(n)) {
            return Native.ok ? Native.hookClock() : -1.0;
        }
        if ("nativeSpeed".equals(n)) {
            if (Native.ok && a.length > 0) {
                Native.speed((int) d(a[0]));
            }
            return Native.ok ? 1.0 : 0.0;
        }
        if ("nativeNet".equals(n)) {
            return Native.ok ? Native.hookNet(a.length > 0 ? (int) d(a[0]) : 0) : -1.0;
        }
        if ("ocrOff".equals(n)) {
            if (a.length >= 4) {
                return Glyph.read((int) d(a[0]), (int) d(a[1]), (int) d(a[2]), (int) d(a[3]));
            }
            return Glyph.read(0, 0, 0, 0);
        }
        if ("tapGlyph".equals(n)) {
            String xy = Glyph.tapText(str(a[0]));
            return xy;
        }
        if ("glyphLearn".equals(n) && a.length >= 5) {
            return Glyph.learn(act, str(a[0]), (int) d(a[1]), (int) d(a[2]), (int) d(a[3]), (int) d(a[4]));
        }
        if ("flowStart".equals(n)) {
            Flow.start();
            return 1.0;
        }
        if ("flowStop".equals(n)) {
            Flow.stop();
            return 1.0;
        }
        if ("syncSend".equals(n)) {
            Sync.send(str(a[0]));
            return 1.0;
        }
        if ("ocr".equals(n)) {
            String r = Ocr.read();
            return Ocr.pickText(r);
        }
        if ("ocrRaw".equals(n)) {
            return Ocr.read();
        }
        if ("structRead".equals(n)) {
            for (int i = 0; i < Struct.list.size(); i++) {
                if (Struct.list.get(i).name.equals(str(a[0]))) {
                    return Struct.read(Struct.list.get(i));
                }
            }
            return "";
        }
        if ("watch".equals(n)) {
            return Inst.watch(str(a[0]));
        }
        if ("instSet".equals(n) && a.length >= 3) {
            return Inst.setFirst(str(a[0]), str(a[1]), d(a[2]));
        }
        if ("capOn".equals(n)) {
            return Cap.on() ? 1.0 : 0.0;
        }
        if ("capColor".equals(n)) {
            return Cap.color((int) d(a[0]), (int) d(a[1]));
        }
        if ("imgFind".equals(n)) {
            try {
                android.graphics.Bitmap bm = android.graphics.BitmapFactory.decodeFile(Res.file(Res.name(str(a[0]))).getAbsolutePath());
                if (bm == null) {
                    return "";
                }
                String xy = Cap.findImg(bm, a.length > 1 ? (int) d(a[1]) : 24);
                bm.recycle();
                return xy;
            } catch (Throwable t) {
                return "";
            }
        }
        if ("imgTap".equals(n)) {
            try {
                android.graphics.Bitmap bm = android.graphics.BitmapFactory.decodeFile(Res.file(Res.name(str(a[0]))).getAbsolutePath());
                if (bm == null) {
                    return 0.0;
                }
                String xy = Cap.findImg(bm, a.length > 1 ? (int) d(a[1]) : 24);
                bm.recycle();
                if (xy.length() == 0) {
                    return 0.0;
                }
                String[] p = xy.split(",");
                Touch.tap((int) Double.parseDouble(p[0]), (int) Double.parseDouble(p[1]));
                return 1.0;
            } catch (Throwable t) {
                return 0.0;
            }
        }
        if ("weak".equals(n)) {
            Net.delay = (int) d(a[0]);
            Net.jitter = a.length > 1 ? (int) d(a[1]) : 0;
            Net.loss = a.length > 2 ? d(a[2]) : 0;
            Net.rateKb = a.length > 3 ? (int) d(a[3]) : 0;
            Net.weak = true;
            Net.save(null);
            return 1.0;
        }
        if ("weakOff".equals(n)) {
            Net.weak = false;
            Net.save(null);
            return 1.0;
        }
        if ("netCap".equals(n)) {
            Net.capOn = truth(a[0]);
            return 1.0;
        }
        if ("rule".equals(n)) {
            Net.applyRules(str(a[0]));
            return Net.ruleCount();
        }
        if ("ruleAdd".equals(n)) {
            return (double) Net.addRule(str(a[0]));
        }
        if ("ruleList".equals(n)) {
            return Net.ruleListText();
        }
        if ("ruleText".equals(n)) {
            return Net.ruleText();
        }
        if ("ruleDel".equals(n)) {
            return (double) Net.delRule((int) d(a[0]));
        }
        if ("ruleToggle".equals(n)) {
            return (double) Net.toggleRule((int) d(a[0]));
        }
        if ("ruleCount".equals(n)) {
            return (double) Net.ruleCount();
        }
        if ("ruleTest".equals(n)) {
            return Net.testRule(str(a[0]), a.length > 1 ? truth(a[1]) : true,
                    a.length > 2 ? str(a[2]) : null, a.length > 3 ? (int) d(a[3]) : -1);
        }
        if ("ruleReset".equals(n)) {
            Net.resetHits();
            return 1.0;
        }
        if ("speed".equals(n)) {
            Speed.set(d(a[0]));
            return 1.0;
        }
        if ("offset".equals(n)) {
            Touch.offX = (int) d(a[0]);
            Touch.offY = (int) d(a.length > 1 ? a[1] : 0.0);
            return 1.0;
        }
        if ("rapid".equals(n)) {
            Touch.rapidMs = (int) d(a[0]);
            Touch.rapid(true);
            return 1.0;
        }
        if ("budget".equals(n)) {
            setBudget((int) d(a[0]));
            if (running) {
                deadline = System.currentTimeMillis() + budgetMin * 60000L;
            }
            return (double) budgetMin;
        }
        if ("wait".equals(n) || "sleep".equals(n)) {
            pause((long) d(a[0]));
            return 0.0;
        }
        if ("log".equals(n) || "print".equals(n)) {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < a.length; i++) {
                if (i > 0) { b.append(' '); }
                b.append(str(a[i]));
            }
            logln(b.toString());
            return 0.0;
        }
        if ("ask".equals(n) || "input".equals(n) || "prompt".equals(n)) {
            return Vm.ask(str(a[0]), a.length > 1 ? str(a[1]) : "");
        }
        if ("toast".equals(n)) { Panel.toast(String.valueOf(str(a[0]))); return 0.0; }
        if ("sleep".equals(n)) {
            long ms = (long) d(a.length > 0 ? a[0] : 100.0);
            long t0 = System.currentTimeMillis();
            if (ms < 1) { return 1.0; }
            while (System.currentTimeMillis() - t0 < ms) {
                if (stop) { throw new RuntimeException("已停止"); }
                tick();
                try { Thread.sleep(Math.min(60, Math.max(1, ms))); } catch (Throwable tt) {}
            }
            return 1.0;
        }
        if ("clip".equals(n)) {
            try {
                android.content.ClipboardManager cm = (android.content.ClipboardManager) Res.ctx().getSystemService(android.content.Context.CLIPBOARD_SERVICE);
                if (a.length == 0 || "nil".equals(str(a[0]))) {
                    if (cm == null || !cm.hasPrimaryClip() || cm.getPrimaryClip().getItemCount() == 0) { return ""; }
                    CharSequence cs = cm.getPrimaryClip().getItemAt(0).coerceToText(Res.ctx());
                    return cs == null ? "" : cs.toString();
                }
                if (cm != null) { cm.setPrimaryClip(android.content.ClipData.newPlainText("tyxy", str(a[0]))); }
                return 1.0;
            } catch (Throwable tt) { return ""; }
        }
        if ("http".equals(n)) { return httpReq(a); }
        if ("ai".equals(n)) {
            return Ai.chat(a.length > 0 ? str(a[0]) : "");
        }
        if ("aiAgent".equals(n)) {
            return Agent.chatSync(a.length > 0 ? str(a[0]) : "");
        }
        if ("jsonGet".equals(n)) {
            return jsonGet(a.length > 0 ? str(a[0]) : "", a.length > 1 ? str(a[1]) : "");
        }
        if ("cfgGet".equals(n)) { return Cfg.get(str(a.length > 0 ? a[0] : ""), a.length > 1 ? str(a[1]) : ""); }
        if ("cfgSet".equals(n)) {
            Cfg.put(str(a.length > 0 ? a[0] : ""), str(a.length > 1 ? a[1] : ""));
            return 1.0;
        }
        if ("ballWhy".equals(n)) { logln(Panel.ballWhy(Res.ctx())); Panel.toast("诊断已写进运行日志"); return 1.0; }
        if ("ballReset".equals(n)) { Panel.resetBall(); return 1.0; }
        if ("ballMode".equals(n)) {
            String v = a.length > 0 ? str(a[0]) : "auto";
            Cfg.put("sysmode", v);
            return 1.0;
        }
        if ("win".equals(n)) {
            String pk = env == null ? "" : str(env.get("PACK"));
            String pd = env == null ? "" : str(env.get("PACKDIR"));
            if ("nil".equals(pk)) { pk = ""; }
            if ("nil".equals(pd)) { pd = ""; }
            return (double) Win.create(a.length > 0 ? str(a[0]) : "窗口", (int) d(a.length > 1 ? a[1] : 240.0), pk, pd);
        }
        if ("winText".equals(n)) {
            Win.text((int) d(a[0]), str(a[1]));
            return 1.0;
        }
        if ("winBtn".equals(n)) {
            Win.btn((int) d(a[0]), str(a[1]), a.length > 2 ? str(a[2]) : "");
            return 1.0;
        }
        if ("winSlider".equals(n)) {
            Win.slider((int) d(a[0]), str(a[1]), d(a.length > 2 ? a[2] : 0.0), d(a.length > 3 ? a[3] : 100.0), d(a.length > 4 ? a[4] : 50.0), a.length > 5 ? str(a[5]) : "");
            return 1.0;
        }
        if ("winSwitch".equals(n)) {
            Win.sw((int) d(a[0]), str(a[1]), d(a.length > 2 ? a[2] : 0.0) != 0, a.length > 3 ? str(a[3]) : "");
            return 1.0;
        }
        if ("winInput".equals(n)) {
            Win.input((int) d(a[0]), str(a[1]), a.length > 2 ? str(a[2]) : "", a.length > 3 ? str(a[3]) : "");
            return 1.0;
        }
        if ("winShow".equals(n)) {
            Win.show((int) d(a[0]));
            return 1.0;
        }
        if ("winHide".equals(n)) {
            Win.hide((int) d(a[0]));
            return 1.0;
        }
        if ("winClose".equals(n)) {
            Win.close((int) d(a[0]));
            return 1.0;
        }
        if ("winClear".equals(n)) {
            Win.clear((int) d(a[0]));
            return 1.0;
        }
        if ("winTitle".equals(n)) {
            Win.setTitle((int) d(a[0]), str(a[1]));
            return 1.0;
        }
        if ("packList".equals(n)) {
            return Pack.listText();
        }
        if ("packInfo".equals(n)) {
            return Pack.info(str(a[0]));
        }
        if ("packRun".equals(n)) {
            String r = Pack.run(str(a[0]), a.length > 1 ? str(a[1]) : "");
            logln(r);
            return r;
        }
        if ("packStop".equals(n)) {
            Pack.stop(str(a[0]));
            return 1.0;
        }
        if ("packBoot".equals(n)) {
            String r = Pack.boot(str(a[0]));
            logln(r);
            return r;
        }
        if ("packDir".equals(n)) {
            return Pack.dirOf(str(a[0]));
        }
        if ("fileRead".equals(n)) {
            return Pack.readFile(str(a[0]));
        }
        if ("fileWrite".equals(n)) {
            Pack.writeFile(str(a[0]), str(a[1]));
            return 1.0;
        }
        if ("fileList".equals(n)) {
            return Pack.listFiles(str(a[0]));
        }
        if ("theme".equals(n)) {
            if (a.length > 0) {
                Theme.set((int) d(a[0]));
            } else {
                Theme.next();
            }
            return Theme.name();
        }
        if ("anim".equals(n)) {
            Theme.setAnim(truth(a.length > 0 ? a[0] : 1.0));
            return Theme.anim ? 1.0 : 0.0;
        }
        if ("workLevel".equals(n)) {
            if (a.length > 0) {
                Work.setLevel((int) d(a[0]));
            } else {
                Work.nextLevel();
            }
            return Work.levelName();
        }
        if ("memLevel".equals(n)) {
            if (a.length > 0) {
                Mem.setLevel((int) d(a[0]));
            } else {
                Mem.nextLevel();
            }
            return Mem.levelName();
        }
        if ("hooks".equals(n)) {
            return Matrix.report();
        }
        if ("hookConflicts".equals(n)) {
            return (double) Matrix.conflicts();
        }
        if ("resApply".equals(n)) {
            return (double) Swap.applyDir(str(a[0]), str(a[1]), str(a[2]), true);
        }
        if ("resRestore".equals(n)) {
            return (double) Swap.restoreAll();
        }
        if ("resList".equals(n)) {
            return Swap.listText();
        }
        if ("resTex".equals(n)) {
            return (double) Swap.addTex(str(a[0]), str(a[1]));
        }
        if ("resTexList".equals(n)) {
            return Swap.texText();
        }
        if ("resTexOn".equals(n)) {
            Swap.texOn = truth(a.length > 0 ? a[0] : 1.0);
            return 1.0;
        }
        if ("espOn".equals(n)) {
            Esp.on(d(a.length > 0 ? a[0] : 1.0) != 0);
            return 1.0;
        }
        if ("espClear".equals(n)) {
            Esp.clear();
            Esp.frame();
            return 1.0;
        }
        if ("espDot".equals(n)) {
            Esp.dot((float) d(a[0]), (float) d(a[1]), a.length > 2 ? (int) d(a[2]) : 0xFF2EE6A8, a.length > 3 ? (float) d(a[3]) : 0);
            return 1.0;
        }
        if ("espBox".equals(n)) {
            Esp.box((float) d(a[0]), (float) d(a[1]), (float) d(a[2]), (float) d(a[3]), a.length > 4 ? (int) d(a[4]) : 0xFF2EE6A8, a.length > 5 ? (float) d(a[5]) : 0);
            return 1.0;
        }
        if ("espLine".equals(n)) {
            Esp.line((float) d(a[0]), (float) d(a[1]), (float) d(a[2]), (float) d(a[3]), a.length > 4 ? (int) d(a[4]) : 0xFF2EE6A8, a.length > 5 ? (float) d(a[5]) : 0);
            return 1.0;
        }
        if ("espText".equals(n)) {
            Esp.text((float) d(a[0]), (float) d(a[1]), str(a[2]), a.length > 3 ? (int) d(a[3]) : 0xFFFFFFFF, a.length > 4 ? (float) d(a[4]) : 0);
            return 1.0;
        }
        if ("espHealth".equals(n)) {
            Esp.health((float) d(a[0]), (float) d(a[1]), (float) d(a[2]), (float) d(a[3]), (float) d(a[4]), a.length > 5 ? (int) d(a[5]) : 0xFF2EE6A8);
            return 1.0;
        }
        if ("espCross".equals(n)) {
            Esp.cross = d(a.length > 0 ? a[0] : 1.0) != 0;
            if (a.length > 1) {
                Esp.crossSize = (int) d(a[1]);
            }
            Esp.frame();
            return 1.0;
        }
        if ("espCount".equals(n)) {
            return (double) Esp.count();
        }
        if ("aimOn".equals(n)) {
            Aim.start();
            return 1.0;
        }
        if ("aimOff".equals(n)) {
            Aim.stop();
            return 1.0;
        }
        if ("aimAt".equals(n)) {
            Aim.target((float) d(a[0]), (float) d(a[1]));
            return 1.0;
        }
        if ("aimFire".equals(n)) {
            return (double) Aim.fire();
        }
        if ("aimSet".equals(n)) {
            Aim.speed = (float) d(a.length > 0 ? a[0] : 26.0);
            Aim.fov = (float) d(a.length > 1 ? a[1] : 420.0);
            Aim.jitter = (float) d(a.length > 2 ? a[2] : 0.0);
            Aim.gapMs = (int) d(a.length > 3 ? a[3] : 90.0);
            Aim.steps = (int) d(a.length > 4 ? a[4] : 6.0);
            return 1.0;
        }
        if ("sensOn".equals(n)) {
            Sens.on = d(a.length > 0 ? a[0] : 1.0) != 0;
            if (Sens.on) {
                Sens.install();
            }
            return 1.0;
        }
        if ("sensGyro".equals(n)) {
            Sens.gyroX = (float) d(a.length > 0 ? a[0] : 0.0);
            Sens.gyroY = (float) d(a.length > 1 ? a[1] : 0.0);
            Sens.gyroZ = (float) d(a.length > 2 ? a[2] : 0.0);
            Sens.gyroK = (float) d(a.length > 3 ? a[3] : 1.0);
            return 1.0;
        }
        if ("sensAcc".equals(n)) {
            Sens.accX = (float) d(a.length > 0 ? a[0] : 0.0);
            Sens.accY = (float) d(a.length > 1 ? a[1] : 0.0);
            Sens.accZ = (float) d(a.length > 2 ? a[2] : 0.0);
            return 1.0;
        }
        if ("sensFreeze".equals(n)) {
            Sens.freeze = d(a.length > 0 ? a[0] : 1.0) != 0;
            return 1.0;
        }
        if ("sensHits".equals(n)) {
            return (double) Sens.hits;
        }
        if ("gyroOn".equals(n)) {
            Sens.setAim(d(a.length > 0 ? a[0] : 1.0) != 0);
            return Sens.aimOn ? 1.0 : 0.0;
        }
        if ("aimLock".equals(n)) {
            Sens.aimOn = true;
            Sens.lock((float) d(a.length > 0 ? a[0] : 0.0), (float) d(a.length > 1 ? a[1] : 0.0));
            return 1.0;
        }
        if ("aimK".equals(n)) {
            float k = (float) d(a.length > 0 ? a[0] : 0.0016);
            if (k > 0) {
                Sens.aimK = k;
            }
            return (double) Sens.aimK;
        }
        if ("aimDecay".equals(n)) {
            float dc = (float) d(a.length > 0 ? a[0] : 0.45);
            if (dc >= 0.05f && dc <= 0.95f) {
                Sens.aimDecay = dc;
            }
            return (double) Sens.aimDecay;
        }
        if ("aimAxis".equals(n)) {
            if (a.length > 0) {
                Sens.aimSwap = d(a[0]) != 0;
            }
            if (a.length > 1) {
                Sens.aimFlipX = d(a[1]) != 0;
            }
            if (a.length > 2) {
                Sens.aimFlipY = d(a[2]) != 0;
            }
            return 1.0;
        }
        if ("aimHits".equals(n)) {
            return (double) Sens.aimHits;
        }
        if ("tap".equals(n)) {
            if (stop) { throw new RuntimeException("已停止"); }
            return Tap.tap((float) d(a.length > 0 ? a[0] : 0.0), (float) d(a.length > 1 ? a[1] : 0.0)) ? 1.0 : 0.0;
        }
        if ("sysLayer".equals(n)) {
            if (a.length == 0) {
                return Sys.isOn() ? 1.0 : 0.0;
            }
            if (d(a[0]) != 0) {
                Sys.show();
            } else {
                Sys.hide();
            }
            return Sys.isOn() ? 1.0 : 0.0;
        }
        if ("smiOn".equals(n)) {
            Smi.set(d(a.length > 0 ? a[0] : 1.0) != 0);
            return Smi.on ? 1.0 : 0.0;
        }
        if ("smiK".equals(n)) {
            Smi.setK(d(a.length > 0 ? a[0] : 2.0), d(a.length > 1 ? a[1] : 1.0));
            return Smi.mul;
        }
        if ("aTap".equals(n)) {
            if (stop) { throw new RuntimeException("已停止"); }
            return Able.tap((float) d(a.length > 0 ? a[0] : 0.0), (float) d(a.length > 1 ? a[1] : 0.0)) ? 1.0 : 0.0;
        }
        if ("aSwipe".equals(n)) {
            if (stop) { throw new RuntimeException("已停止"); }
            return Able.swipe((float) d(a.length > 0 ? a[0] : 0.0), (float) d(a.length > 1 ? a[1] : 0.0),
                    (float) d(a.length > 2 ? a[2] : 0.0), (float) d(a.length > 3 ? a[3] : 0.0),
                    (int) d(a.length > 4 ? a[4] : 300.0)) ? 1.0 : 0.0;
        }
        if ("aClick".equals(n)) {
            if (stop) { throw new RuntimeException("已停止"); }
            return Able.click(a.length > 0 ? String.valueOf(a[0]) : "") ? 1.0 : 0.0;
        }
        if ("aFind".equals(n)) {
            return Able.find(a.length > 0 ? String.valueOf(a[0]) : "");
        }
        if ("aText".equals(n)) {
            return Able.text();
        }
        if ("aBack".equals(n)) {
            return Able.back() ? 1.0 : 0.0;
        }
        if ("aHome".equals(n)) {
            return Able.home() ? 1.0 : 0.0;
        }
        if ("aRecents".equals(n)) {
            return Able.recents() ? 1.0 : 0.0;
        }
        if ("aScroll".equals(n)) {
            return Able.scroll(d(a.length > 0 ? a[0] : 1.0) != 0) ? 1.0 : 0.0;
        }
        if ("aReady".equals(n)) {
            return Able.ready() ? 1.0 : 0.0;
        }
        if ("permState".equals(n)) {
            Context vc = Res.ctx();
            return Perm.text(vc);
        }
        if ("permAsk".equals(n)) {
            return Perm.ask(Panel.act, a.length > 0 ? String.valueOf(a[0]) : "") ? 1.0 : 0.0;
        }
        if ("shState".equals(n)) {
            return Shk.status(Res.ctx());
        }
        if ("shExec".equals(n)) {
            return Shk.exec(a.length > 0 ? String.valueOf(a[0]) : "");
        }
        if ("shGranted".equals(n)) {
            return Shk.granted() ? 1.0 : 0.0;
        }
        if ("dzState".equals(n)) {
            return Dz.status(Res.ctx());
        }
        if ("dzAsk".equals(n)) {
            return Dz.request(Panel.act) ? 1.0 : 0.0;
        }
        if ("dzOk".equals(n)) {
            return Dz.granted(Res.ctx()) ? 1.0 : 0.0;
        }
        if ("dzVer".equals(n)) {
            return Dz.version(Res.ctx());
        }
        if ("dzExec".equals(n)) {
            return Dz.exec(a.length > 0 ? String.valueOf(a[0]) : "");
        }
        if ("logExport".equals(n)) {
            Context vc = Res.ctx();
            return vc == null ? "" : Diag2.export(vc);
        }
        if ("logList".equals(n)) {
            return Diag2.list();
        }
        if ("scopeDump".equals(n)) {
            return Scope.dump();
        }
        if ("scopeSet".equals(n)) {
            return Scope.set(a.length > 0 ? String.valueOf(a[0]) : "", Scope.SELF,
                    a.length > 1 ? d(a[1]) != 0 : true) ? 1.0 : 0.0;
        }
        if ("scopeClear".equals(n)) {
            return Scope.clear(a.length > 0 ? String.valueOf(a[0]) : "") ? 1.0 : 0.0;
        }
        if ("fsLs".equals(n)) {
            return Fs.ls(a.length > 0 ? String.valueOf(a[0]) : "/sdcard");
        }
        if ("fsRead".equals(n)) {
            String s1 = Fs.read(a.length > 0 ? String.valueOf(a[0]) : "");
            return s1 == null ? "" : s1;
        }
        if ("fsWrite".equals(n)) {
            return Fs.write(a.length > 0 ? String.valueOf(a[0]) : "", a.length > 1 ? String.valueOf(a[1]) : "") ? 1.0 : 0.0;
        }
        if ("fsRm".equals(n)) {
            return Fs.rm(a.length > 0 ? String.valueOf(a[0]) : "") ? 1.0 : 0.0;
        }
        if ("fsBackend".equals(n)) {
            return Fs.backend();
        }
        if ("fsFind".equals(n)) {
            return Fs.find(a.length > 0 ? String.valueOf(a[0]) : "/sdcard", a.length > 1 ? String.valueOf(a[1]) : "");
        }
        if ("docList".equals(n)) {
            return Docs.list();
        }
        if ("docRead".equals(n)) {
            String s2 = Docs.read(a.length > 0 ? String.valueOf(a[0]) : "");
            return s2 == null ? "" : s2;
        }
        if ("docWrite".equals(n)) {
            return Docs.write(a.length > 0 ? String.valueOf(a[0]) : "", a.length > 1 ? String.valueOf(a[1]) : "") ? 1.0 : 0.0;
        }
        if ("fixSet".equals(n)) {
            return Fix.setKV(a.length > 0 ? String.valueOf(a[0]) : "", a.length > 1 ? String.valueOf(a[1]) : "",
                    a.length > 2 ? String.valueOf(a[2]) : "");
        }
        if ("fixRep".equals(n)) {
            return Fix.replace(a.length > 0 ? String.valueOf(a[0]) : "", a.length > 1 ? String.valueOf(a[1]) : "",
                    a.length > 2 ? String.valueOf(a[2]) : "", false);
        }
        if ("fixBak".equals(n)) {
            return Fix.bak(a.length > 0 ? String.valueOf(a[0]) : "");
        }
        if ("fixRestore".equals(n)) {
            return Fix.restore(a.length > 0 ? String.valueOf(a[0]) : "");
        }
        if ("authState".equals(n)) {
            return Gate.text(Res.ctx());
        }
        if ("authBest".equals(n)) {
            return Gate.name(Gate.best(Res.ctx()));
        }
        if ("authAsk".equals(n)) {
            return Gate.ask(Panel.act);
        }
        if ("dzScopes".equals(n)) {
            return Dz.scopes(Res.ctx(), a.length > 0 ? String.valueOf(a[0]) : "");
        }
        if ("dzSetScopes".equals(n)) {
            String sc = a.length > 1 ? String.valueOf(a[1]) : "";
            return Dz.setScopes(Res.ctx(), a.length > 0 ? String.valueOf(a[0]) : "", sc.length() == 0 ? new String[0] : sc.split(",")) ? 1.0 : 0.0;
        }
        if ("rootState".equals(n)) {
            return Root.status();
        }
        if ("rootAsk".equals(n)) {
            return Root.ask() ? 1.0 : 0.0;
        }
        if ("rootOk".equals(n)) {
            return Root.ready() ? 1.0 : 0.0;
        }
        if ("su".equals(n)) {
            return Root.exec(a.length > 0 ? String.valueOf(a[0]) : "");
        }
        if ("smiEnc".equals(n)) {
            return Smi.enc(d(a.length > 0 ? a[0] : 0.0));
        }
        if ("smiDec".equals(n)) {
            return Smi.dec(d(a.length > 0 ? a[0] : 0.0));
        }
        if ("click".equals(n)) {
            if (stop) { throw new RuntimeException("已停止"); }
            Touch.tap((int) d(a[0]), (int) d(a[1]));
            return 0.0;
        }
        if ("swipe".equals(n)) {
            if (stop) { throw new RuntimeException("已停止"); }
            Touch.swipe((int) d(a[0]), (int) d(a[1]), (int) d(a[2]), (int) d(a[3]), (int) d(a.length > 4 ? a[4] : 300));
            return 0.0;
        }
        if ("text".equals(n)) {
            Txt.setAll(String.valueOf(str(a[0])));
            return 0.0;
        }
        if ("stop".equals(n)) { stop = true; return 0.0; }
        if ("uiScan".equals(n)) {
            return act == null ? 0 : Ui.scan(act);
        }
        if ("uiClick".equals(n)) {
            if (act == null) {
                return 0.0;
            }
            Ui.scan(act);
            return Ui.clickText(str(a[0])) ? 1.0 : 0.0;
        }
        if ("uiList".equals(n)) {
            if (act == null) {
                return 0.0;
            }
            Ui.scan(act);
            Panel.log(Ui.dump(40));
            return Ui.TEXTS.size();
        }
        if ("pixel".equals(n)) {
            if (act == null) {
                return -1.0;
            }
            return Shot.pixel(act, (int) d(a[0]), (int) d(a[1]));
        }
        if ("findColor".equals(n)) {
            if (act == null) {
                return 0.0;
            }
            int[] p = Shot.find(act, (int) d(a[0]), a.length > 1 ? (int) d(a[1]) : 16, a.length > 2 ? (int) d(a[2]) : 3);
            if (p == null) {
                return 0.0;
            }
            Touch.setPoint(p[0], p[1]);
            return 1.0;
        }
        if ("colorCount".equals(n)) {
            if (act == null) {
                return 0.0;
            }
            return Shot.count(act, (int) d(a[0]), a.length > 1 ? (int) d(a[1]) : 16, a.length > 2 ? (int) d(a[2]) : 3);
        }
        if ("tapColor".equals(n)) {
            if (act == null) {
                return 0.0;
            }
            int[] p = Shot.find(act, (int) d(a[0]), a.length > 1 ? (int) d(a[1]) : 16, a.length > 2 ? (int) d(a[2]) : 3);
            if (p == null) {
                return 0.0;
            }
            Touch.tapH(p[0], p[1]);
            return 1.0;
        }
        if ("tapH".equals(n)) {
            Touch.tapH((float) d(a[0]), (float) d(a[1]));
            return 0.0;
        }
        if ("swipeH".equals(n)) {
            Touch.swipeH((float) d(a[0]), (float) d(a[1]), (float) d(a[2]), (float) d(a[3]), a.length > 4 ? (int) d(a[4]) : 300);
            return 0.0;
        }
        if ("longPress".equals(n)) {
            Touch.longPress((float) d(a[0]), (float) d(a[1]), a.length > 2 ? (int) d(a[2]) : 600);
            return 0.0;
        }
        if ("doubleTap".equals(n)) {
            Touch.doubleTap((float) d(a[0]), (float) d(a[1]));
            return 0.0;
        }
        if ("sleepRand".equals(n)) {
            int lo = (int) d(a[0]);
            int hi = a.length > 1 ? (int) d(a[1]) : lo + 200;
            int ms = Touch.rand(lo, hi);
            try {
                Thread.sleep(ms);
            } catch (Throwable t) {
            }
            return ms;
        }
        if ("multiTap".equals(n)) {
            int hold = (int) d(a[0]);
            int np = (a.length - 1) / 2;
            float[] xs = new float[np];
            float[] ys = new float[np];
            for (int i = 0; i < np; i++) {
                xs[i] = (float) d(a[1 + i * 2]);
                ys[i] = (float) d(a[2 + i * 2]);
            }
            Touch.multiTap(xs, ys, hold);
            return np;
        }
        if ("macroStart".equals(n)) {
            Macro.start();
            return Macro.steps.size();
        }
        if ("macroStop".equals(n)) {
            Macro.stop();
            return 0.0;
        }
        if ("unknown".equals(n)) {
            if (a.length > 0) {
                String t2 = str(a[0]);
                if ("float".equals(t2)) {
                    Mem.type = Mem.FLOAT;
                } else if ("double".equals(t2)) {
                    Mem.type = Mem.DOUBLE;
                } else if ("long".equals(t2)) {
                    Mem.type = Mem.LONG;
                } else if ("short".equals(t2)) {
                    Mem.type = Mem.SHORT;
                } else if ("byte".equals(t2)) {
                    Mem.type = Mem.BYTE;
                } else {
                    Mem.type = Mem.INT;
                }
            }
            int n2 = Mem.snap();
            logln("快照 " + n2);
            return n2;
        }
        if ("unknownFilter".equals(n)) {
            int m2 = 0;
            if (a.length > 0) {
                String t2 = str(a[0]).toLowerCase();
                if (t2.startsWith("same") || t2.equals("没变")) {
                    m2 = 1;
                } else if (t2.startsWith("inc") || t2.equals("变大") || t2.startsWith("up")) {
                    m2 = 2;
                } else if (t2.startsWith("dec") || t2.equals("变小") || t2.startsWith("down")) {
                    m2 = 3;
                } else {
                    m2 = (int) d(a[0]);
                }
            }
            int n2 = Mem.snapFilterT(m2, Mem.type);
            logln("筛后 " + n2);
            return n2;
        }
        if ("near".equals(n)) {
            logln(Mem.near((long) d(a[0]), a.length > 1 ? (int) d(a[1]) : 6));
            return 0.0;
        }
        if ("type".equals(n)) {
            return Ui.type(act, str(a[0])) ? 1.0 : 0.0;
        }
        if ("enter".equals(n)) {
            return Ui.type(act, "") ? 1.0 : 0.0;
        }
        if ("trigRun".equals(n)) {
            String r = Trig.run(str(a[0]));
            logln("触发 " + str(a[0]) + "：" + r);
            return "已开始".equals(r) ? 1.0 : 0.0;
        }
        if ("trigOn".equals(n)) {
            Trig.R r = Trig.find(str(a[0]));
            if (r == null) { return 0.0; }
            r.on = true;
            Trig.save(act);
            if (!Trig.running()) { Trig.start(); }
            return 1.0;
        }
        if ("trigOff".equals(n)) {
            Trig.R r = Trig.find(str(a[0]));
            if (r == null) { return 0.0; }
            r.on = false;
            Trig.save(act);
            return 1.0;
        }
        if ("trigOnAll".equals(n)) {
            ArrayList<Trig.R> ls = Trig.snapshot();
            for (int i = 0; i < ls.size(); i++) { ls.get(i).on = truth(a[0]); }
            Trig.save(act);
            if (!Trig.running()) { Trig.start(); }
            return (double) ls.size();
        }
        if ("trigList".equals(n)) {
            ArrayList<Trig.R> ls = Trig.snapshot();
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < ls.size(); i++) {
                Trig.R r = ls.get(i);
                b.append(r.on ? "[开] " : "[关] ").append(r.name).append("  ").append(r.cond).append('\n');
            }
            logln(b.toString());
            return (double) ls.size();
        }
        if ("math.floor".equals(n)) { return Math.floor(d(a[0])); }
        throw new RuntimeException("未知函数 " + n);
    }

    static void pause(long ms) {
        if (ms > 600000) {
            logln("单次等待 " + (ms / 1000) + " 秒过长，已按 600 秒执行");
            ms = 600000;
        }
        long left = ms;
        long last = System.currentTimeMillis();
        while (left > 0) {
            if (stop) {
                throw new RuntimeException("已停止");
            }
            tick();
            if (System.currentTimeMillis() - last > 1000) {
                last = System.currentTimeMillis();
            }
            long c = Math.min(left, 50);
            try {
                Thread.sleep(c);
            } catch (Throwable t) {
            }
            left -= c;
        }
    }

    static void waitMem() {
        int guard = 0;
        while (Mem.state == Mem.RUN && !stop) {
            try { Thread.sleep(40); } catch (Throwable t) { }
            if (++guard > 3000) { Mem.stop(); }
        }
    }
}
package com.tyxy.ga;

import org.json.JSONArray;
import org.json.JSONObject;

public class Help {

    static final String[][] SEC = {
        {"start", "开工必看", "先看模块跑在哪、有没有权限、该走哪条路"},
        {"mem", "内存改数值", "原生应用和游戏的数值：搜索、筛选、改写、冻结"},
        {"web", "网页修改器", "改数值是核心，另外能改文字、改样式、换图、点按、填表、滚动跳转、读写 cookie、跑 JS、锁值、看请求；全部由 AI 自己调，不需要用户动手"},
        {"app", "应用与进程", "列应用、看详情、拉起、看进程和自身信息"},
        {"hook", "函数 Hook", "挂 Java 方法、看调用、批量关掉、看可挂的类"},
        {"win", "窗口与悬浮", "自绘窗口、悬浮球、皮肤、工作量级别"},
        {"ui", "界面与面板", "开关面板、切页、toast、主题、动画、线程与内存档位、看面板当前状态；面板上能点的，这里都有对应方法"},
        {"tap", "点击与无障碍", "坐标点击、滑动、按键、按文字找控件"},
        {"net", "网络改包", "请求和回包的规则表，按网址改内容"},
        {"res", "资源替换", "换贴图、换模型、批量替换、还原"},
        {"fx", "视觉与瞄准", "透视、自瞄、传感器、触控特效"},
        {"pack", "脚本集与打包", "脚本集增删改、打包成独立 APK、跑脚本"},
        {"file", "文件与日志", "模块目录读写、配置项、日志导出、文档"},
        {"auth", "权限通道", "Shizuku、Dhizuku、root 的状态与执行"},
        {"stealth", "隐藏与反检测", "痕迹、伪装、降频"},
        {"tr", "翻译", "应用内翻译开关、目标语言、翻一段文字、OCR 认字再翻；外服界面和英文网页看不懂时用"},
        {"box", "容器联动", "换主题、改作用域、设密码、看模块、把容器拉到前台；全都落在两份容器共用的 LizardBox 配置上，改完两边实时同步"},
        {"mcp", "接口自身", "认证、级别、传输、错误码、怎么接"},
        {"ai", "内置 AI", "对话即可自主操作：AI 自己调工具完成搜索/改值/冻结/抓包/规则/注入等，多轮执行后汇报结果"},
    };

    static final String[][] ARG = {
        {"to", "目标语言，如 zh-CN / en / ja / ko / ru，默认 zh-CN"},
        {"i", "序号：web.nums 或 web.scan 返回的 i"},
        {"p", "点路径，形如 game.player.hp"},
        {"q", "关键词，用来筛或找"},
        {"v", "新值，数字或文字看目标项"},
        {"limit", "返回条数上限"},
        {"pkg", "应用包名"},
        {"addr", "内存地址，十六进制字符串"},
        {"type", "数值类型：1 字节 / 2 短整 / 4 整型 / 8 长整 / 16 浮点 / 32 双精度"},
        {"lock", "true 表示改完持续锁住，被改回去会立刻追写"},
        {"path", "文件路径，或点路径"},
        {"code", "脚本源码"},
        {"msg", "要显示的文本"},
        {"prompt", "问内置 AI 的问题文本"},
        {"on", "开关，true 或 false"},
        {"id", "脚本集 id"},
        {"url", "网址"},
        {"cls", "类名，全名或简名都行"},
        {"mtd", "方法名"},
        {"data", "要写入的内容"},
        {"name", "名字，脚本集名或窗口名"},
        {"x", "横坐标"},
        {"y", "纵坐标"},
        {"k", "口令，接口认证用"},
        {"depth", "搜几层，默认 2，最大 4"},
        {"near", "允许的误差范围，配合 v 找接近的值"},
        {"n", "同一个选择器命中多个时，取第几个，从 0 开始"},
        {"sel", "同 q，CSS 选择器"},
        {"src", "图片地址"},
        {"js", "要执行的 JS 源码"},
        {"css", "CSS 声明或整段规则"},
        {"ms", "最多等多少毫秒"},
        {"gone", "true 表示等元素消失"},
        {"attr", "按哪个属性筛或读，如 src、href"},
        {"append", "true 表示追加，不覆盖"},
        {"del", "true 表示删掉这个属性"},
        {"get", "true 表示只读不写"},
        {"important", "true 表示加 !important"},
        {"off", "true 表示撤掉注入的规则"}
    };

    static final String TIPS_MEM = "先 mem.setType 定类型，再 mem.search；结果太多用 mem.refine 收窄；改游戏数值建议 mem.freeze，不然会被程序刷回去";
    static final String TIPS_WEB = "改数值是核心：能看文字数字就 web.nums 拿 i 再 web.set，重渲染就加 lock=true；canvas 游戏数值不在页面文字里，用 web.deep（挖层级）、web.key（按名字，如 hp/gold）、web.val（按当前值反查）拿到路径 p，再 web.path 读、web.pathSet 写。改界面走 web.sel 拿元素再 web.css/web.attrSet/web.img/web.rule，点按用 web.click、填表用 web.input，都没有就用 web.eval 直接跑 JS。web.status 的 has=0 不是没有能力，是当前没选中 WebView";
    static final String TIPS_HOOK = "hook 只在目标应用进程里生效，先 app.open 拉起来，等两秒再挂";
    static final String TIPS_AUTH = "三条通道任选一条能用的就行，auth.ask 会按 Shizuku 到 Dhizuku 到 root 的顺序弹";
    static final String TIPS_PACK = "脚本里能用的函数清单先查 script.fn，写完用 script.run 试，脚本不需要 root";
    static final String TIPS_APP = "拉起应用后要在几秒内再 sys.info 看引擎，晚了进程可能还没起来";

    static String secOf(String m) {
        if (m == null || m.length() == 0) {
            return "start";
        }
        int d = m.indexOf('.');
        String p = d > 0 ? m.substring(0, d) : m;
        if (p.equals("ai")) {
            return "ai";
        }
        if (p.equals("sys") || p.equals("mode") || p.equals("task") || p.equals("help")) {
            return "start";
        }
        if (p.equals("mem")) {
            return "mem";
        }
        if (p.equals("web")) {
            return "web";
        }
        if (p.equals("app") || p.equals("proc")) {
            return "app";
        }
        if (p.equals("hook") || p.equals("inj")) {
            return "hook";
        }
        if (p.equals("win") || p.equals("ui") || p.equals("ball")) {
            return "win";
        }
        if (p.equals("tap") || p.equals("able")) {
            return "tap";
        }
        if (p.equals("net") || p.startsWith("net.")) {
            return "net";
        }
        if (p.equals("res") || p.equals("fix")) {
            return "res";
        }
        if (p.equals("esp") || p.equals("aim") || p.equals("sens") || p.equals("fx")) {
            return "fx";
        }
        if (p.equals("pack") || p.equals("script")) {
            return "pack";
        }
        if (p.equals("file") || p.equals("fs") || p.equals("cfg") || p.equals("log") || p.equals("doc")) {
            return "file";
        }
        if (p.equals("auth") || p.equals("shizuku") || p.equals("dhizuku") || p.equals("root")
                || p.equals("perm") || p.equals("scope")) {
            return "auth";
        }
        if (p.equals("stealth") || p.equals("smi")) {
            return "stealth";
        }
        if (p.equals("box") || p.equals("lock") || p.equals("mod")) {
            return "box";
        }
        return "start";
    }

    static String boardName(String id) {
        for (int i = 0; i < SEC.length; i++) {
            if (SEC[i][0].equals(id)) {
                return SEC[i][1];
            }
        }
        return id;
    }

    static String brief(String desc) {
        if (desc == null) {
            return "";
        }
        String s = desc;
        int a = s.indexOf('：');
        if (a > 6 && a < 26) {
            s = s.substring(0, a);
        }
        int b = s.indexOf('；');
        if (b > 0) {
            s = s.substring(0, b);
        }
        if (s.length() > 30) {
            s = s.substring(0, 30);
        }
        return s;
    }

    static JSONArray tools() {
        JSONArray a = Api.tools().optJSONArray("tools");
        return a == null ? new JSONArray() : a;
    }

    static JSONObject find(String name) {
        JSONArray all = tools();
        for (int i = 0; i < all.length(); i++) {
            JSONObject t = all.optJSONObject(i);
            if (t != null && name.equals(t.optString("name"))) {
                return t;
            }
        }
        return null;
    }

    public static JSONObject index() {
        JSONObject r = new JSONObject();
        try {
            JSONArray boards = new JSONArray();
            JSONArray all = tools();
            for (int i = 0; i < SEC.length; i++) {
                String id = SEC[i][0];
                int n = 0;
                for (int j = 0; j < all.length(); j++) {
                    JSONObject t = all.optJSONObject(j);
                    if (t != null && id.equals(secOf(t.optString("name")))) {
                        n++;
                    }
                }
                JSONObject o = new JSONObject();
                o.put("id", id);
                o.put("name", SEC[i][1]);
                o.put("about", SEC[i][2]);
                o.put("count", n);
                boards.put(o);
            }
            r.put("ok", true);
            r.put("ver", Api.ver());
            r.put("total", all.length());
            r.put("how", "三层说明书：help 看板块，help 板块id 看功能名，help 功能名 看参数和示例");
            r.put("boards", boards);
            r.put("flow", new JSONArray()
                    .put("改网页数值：help web → web.status → web.nums → web.set（canvas 走 web.deep/web.key → web.pathSet）")
                    .put("改原生游戏数值：help mem → mem.setType → mem.search → mem.refine → mem.write")
                    .put("写自动化脚本：help pack → script.fn → script.run")
                    .put("网页改样式点按：help web → web.sel → web.css/web.attrSet/web.click/web.input")
                    .put("给容器加作用域：help box → scope.xp → scope.xpSet / scope.xpAll（64 与 32 同时生效）")
                    .put("改容器主题或密码：help box → box.theme / lock.set，容器切回前台就变")
                    .put("写脚本集：help pack 看 guide，一条指令一行，call 能把任意接口方法写进脚本"));
            r.put("next", "help web（网页）或 help mem（内存）或 help pack（脚本）；找不到能力就 cap.find {\"q\":\"一句话需求\"}");
        } catch (Throwable t) {
        }
        return r;
    }

    public static JSONObject sec(String id) {
        JSONObject r = new JSONObject();
        try {
            String about = "";
            for (int i = 0; i < SEC.length; i++) {
                if (SEC[i][0].equals(id)) {
                    about = SEC[i][2];
                }
            }
            JSONArray items = new JSONArray();
            JSONArray all = tools();
            for (int i = 0; i < all.length(); i++) {
                JSONObject t = all.optJSONObject(i);
                if (t == null) {
                    continue;
                }
                String m = t.optString("name");
                if (!id.equals(secOf(m))) {
                    continue;
                }
                JSONObject o = new JSONObject();
                o.put("m", m);
                o.put("what", brief(t.optString("desc")));
                o.put("lv", t.optInt("level", 1));
                items.put(o);
            }
            r.put("ok", true);
            r.put("board", id);
            r.put("name", boardName(id));
            r.put("about", about);
            r.put("count", items.length());
            r.put("items", items);
            r.put("next", "help " + (items.length() > 0 ? items.optJSONObject(0).optString("m") : id) + " 看某一个的详情和示例");
            if (id.equals("web")) {
                r.put("quick", "改数值：web.nums 拿 i，web.set 写；不知道路径就 web.key 或 web.val");
            }
            if (id.equals("mem")) {
                r.put("quick", "改数值：mem.setType 定类型，mem.search 搜，mem.refine 筛，mem.write 写");
            }
            if (id.equals("ai")) {
                r.put("quick", "直接说需求，AI 自己选工具多轮执行；动作和结果列在对话里，越权操作会被拒绝");
                r.put("how", new JSONArray()
                        .put("两种入口：ai.chat 只问答不动手；ai.agent（脚本 aiAgent(prompt)）会自主调工具完成任务")
                        .put("授权边界：AI 能调的工具不超过当前接口级别（0 只读 / 1 常规 / 2 全权），L2 工具在 L0/L1 下直接拒绝")
                        .put("可用动作覆盖：内存搜索/读写/冻结、网页取值/改值/锁定、抓包看包 net.hits/net.hit、改包规则 net.rule.*、注入开关 inj.*、点按 tap.*、文件 fs.*、资源 res.*、脚本 pack.* 等")
                        .put("结果可见：每步「工具名 参数 → 结果」作为动作气泡列出；工具结果回填给模型后继续下一步，最多 6 轮")
                        .put("提示：让 AI 动手前先把授权级别开到对应档位；只读档下它只能看不能改，失败会如实说明"));
            }
            if (id.equals("pack")) {
                r.put("quick", "先 script.fn 看有哪些内置函数，再 script.run 跑；要长期用的就用 pack.new 存成脚本集，pack.run 一键跑");
                r.put("guide", new JSONArray()
                        .put("脚本集是什么：一串按行写的指令，一行一条，从上往下跑，# 或 // 开头是注释，空行忽略")
                        .put("点击：click 540 1200 —— 点坐标（单位像素，可以用 tap.at 先量）")
                        .put("长按：long 540 1200 800 —— 在坐标按住 800 毫秒")
                        .put("滑动：swipe 540 1600 540 600 300 —— 从 (540,1600) 滑到 (540,600)，用 300 毫秒")
                        .put("等待：wait 500 或 sleep 500 —— 等 500 毫秒，滑动点击之后建议补一段")
                        .put("提示：toast 正在签到 —— 在屏幕上弹一句，方便看跑到哪")
                        .put("日志：log 第 3 步完成 —— 写进脚本日志，script.log 能取回来")
                        .put("按键：key back / key home / key recents —— 返回、回桌面、任务键")
                        .put("滚动：scroll down 3 —— 往下滚 3 次；scroll up 2 往上滚 2 次")
                        .put("按文字点：find 立即签到 —— 在当前界面按文字找控件并点，找不到不报错只记日志")
                        .put("等出现再点：waitfind 跳过 3000 —— 最多等 3 秒，等到能点就点，等到就继续往下走")
                        .put("拉起应用：open com.tencent.mm —— 把应用拉到前台，再配合 wait 和 find")
                        .put("调接口：call web.set {\"i\":0,\"v\":100} —— 把任意接口方法写进脚本，等于脚本里能改网页数值、改内存、换资源")
                        .put("变量：set 次数 3 → 之后 use 次数 click 540 800 会把 3 当第一个参数；变量就是省得反复抄同一个值")
                        .put("循环：loop 3 … end —— 中间包起来的指令重复 3 次，可以嵌套")
                        .put("停下来：stop —— 立即结束整个脚本，常用在判断失败后收尾")
                        .put("最小可用例子：open com.x ／ wait 2000 ／ waitfind 签到 5000 ／ click 540 1200 ／ toast 好了")
                        .put("保存与运行：pack.new {\"name\":\"每日签到\",\"code\":\"...\"} 存起来 → pack.list 看 id → pack.run {\"id\":\"...\"} 跑；pack.build 能把它打成独立 APK 发给别人")
                        .put("注意：坐标是当前屏幕像素，换机型要重测；找文字比写死坐标稳，能用 find 就别写坐标")
                        .put("出错怎么查：script.log 看最后一行停在哪；跑不动先看 able.status，无障碍没开的话 click / find 全都不动"));
            }
            if (id.equals("box")) {
                r.put("quick", "改作用域用 scope.xpSet 或 scope.xpAll，改主题用 box.theme，改密码用 lock.set，容器切回前台就生效");
                r.put("how", new JSONArray()
                        .put("配置落在哪：/sdcard/LizardBox/set.txt 放开关与主题，xp_scope.txt 放模块作用域；64 位容器与 32 位容器读的是同一份")
                        .put("看现状：box.cfg 一次拿到全部键值，diag.full 连 hook 冲突和端口一起给")
                        .put("改任意一项：box.set {\"key\":\"autoScope\",\"val\":\"1\"} —— 容器用 FileObserver 盯着这个文件，写下去就刷新界面")
                        .put("换主题：box.theme {\"index\":1} 用内置 5 套，或 box.theme {\"ac\":-14594268,\"ac2\":-14913310} 直接给 ARGB")
                        .put("作用域全开/全关：scope.xpAll {\"on\":true/false}；只动一个应用：scope.xpSet {\"pkg\":\"com.x\",\"on\":false}")
                        .put("作用域格式：xp_scope.txt 一行一个模块，形如 com.tyxy.ga=包名@uid,包名@uid；* 是全部，none 是全不生效")
                        .put("密码：lock.set 写的是和容器同一份哈希，64 和 32 下次进入都要输同一个密码；lock.off 取消")
                        .put("模块：mod.list 看三个模块装没装、什么版本、启用没启用；mod.open 直接进它的设置页")
                        .put("把容器叫到前台：box.launch，带 pkg 就顺手让容器打开那个应用")
                        .put("一致性：同一个开关在面板、64 容器设置页、32 容器设置页三处都显示同一个值，因为是同一份数据，不存在两处打架"));
            }
        } catch (Throwable t) {
        }
        return r;
    }

    public static JSONObject mcpCard() {
        JSONObject r = new JSONObject();
        try {
            r.put("ok", true);
            r.put("board", "mcp");
            r.put("name", "接口自身");
            r.put("transports", new JSONArray().put("POST /mcp 走 JSON-RPC").put("GET /sse 加 POST /message 走老式 SSE").put("POST /call 走简单 HTTP"));
            r.put("auth", "三种任一：Authorization: Bearer 口令 / X-Api-Key 口令 / 网址加 ?k=口令；口令为空就是全开");
            r.put("level", "0 只读 1 常规 2 全权；改数值和写文件要 1 或 2");
            r.put("errors", "E_UNAUTHORIZED 没带对口令；E_LEVEL 级别不够；E_ARGS 参数不对；E_UNKNOWN_METHOD 方法名不对，先 help");
            r.put("first", "先 GET /health 确认活着，再 help 看板块，再按板块调");
            r.put("other", "GET /methods 全量清单，GET /openapi.json 给支持函数调用的客户端，GET /skill.md 给模型看的说明");
        } catch (Throwable t) {
        }
        return r;
    }

    public static JSONObject one(String name) {
        String m = Api.resolveName(name);
        if (m == null) {
            return null;
        }
        JSONObject t = find(m);
        if (t == null) {
            return null;
        }
        JSONObject r = new JSONObject();
        try {
            JSONObject sample = t.optJSONObject("sample");
            int lv = t.optInt("level", 1);
            r.put("ok", true);
            r.put("m", m);
            r.put("board", secOf(m));
            r.put("boardName", boardName(secOf(m)));
            r.put("what", t.optString("desc"));
            JSONArray ps = new JSONArray();
            if (sample != null) {
                java.util.Iterator<String> it = sample.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    JSONObject p = new JSONObject();
                    p.put("k", k);
                    p.put("eg", String.valueOf(sample.opt(k)));
                    p.put("about", argAbout(k));
                    ps.put(p);
                }
            }
            r.put("params", ps);
            r.put("sample", sample == null ? new JSONObject() : sample);
            r.put("lv", lv);
            r.put("need", lv == 0 ? "只读，任何级别都能调" : (lv == 1 ? "会改东西，级别 1 就够" : "重操作，级别要 2"));
            JSONObject call = new JSONObject();
            JSONObject body = new JSONObject();
            body.put("method", m);
            body.put("params", sample == null ? new JSONObject() : sample);
            call.put("http", "POST /call");
            call.put("body", body);
            call.put("mcp", "{\"name\":\"" + m + "\",\"arguments\":" + (sample == null ? "{}" : sample.toString()) + "}");
            r.put("call", call);
            r.put("tips", tipsOf(secOf(m)));
            r.put("fail", failsOf(secOf(m)));
            r.put("see", near(m, secOf(m)));
        } catch (Throwable e) {
        }
        return r;
    }

    static JSONArray failsOf(String sec) {
        JSONArray a = new JSONArray();
        try {
            if (sec.equals("web")) {
                a.put("has=0：脚本没装进这个网页。先 web.inject 强制装一次，还不行就 web.views 换一个网页。");
                a.put("没找到元素：选择器不对。用 web.sel 同一个 q 先看命中几个，再决定 n。");
                a.put("改了又变回去：加 lock=true，或 web.lock i；重渲染页面会重建元素，改完再 scroll/click 会重新扫。");
                a.put("数值改不动：canvas 游戏的真值不在页面文字里，改用 web.deep / web.key / web.val 拿路径再 web.pathSet。");
            } else if (sec.equals("mem")) {
                a.put("搜不到：先 mem.setType 选对类型，未知类型四种都试一遍；值变化过后要 mem.refine 重新缩小。");
                a.put("改了没用：可能读的是副本，用 mem.freeze 持续追写，或者搜第二次确认地址唯一。");
            } else if (sec.equals("hook")) {
                a.put("挂不上：hook 只在目标应用进程里生效，先 app.open 拉起来再挂；类名不对先用 hook.find 搜。");
            } else if (sec.equals("auth")) {
                a.put("没权限：auth.ask 会按 Shizuku 到 Dhizuku 到 root 依次试，status 看哪条是活的。");
            } else if (sec.equals("app")) {
                a.put("拉起后 sys.info 还是旧进程：等两秒再看；容器里的应用要容器内启动。");
            } else {
                a.put("参数不对会回 E_ARGS，照着 sample 给；方法名不对先 help 板块看清单。");
            }
        } catch (Throwable t) {
        }
        return a;
    }

    static String argAbout(String k) {
        for (int i = 0; i < ARG.length; i++) {
            if (ARG[i][0].equals(k)) {
                return ARG[i][1];
            }
        }
        return "按名字含义给值";
    }

    static String tipsOf(String sec) {
        if (sec.equals("mem")) {
            return TIPS_MEM;
        }
        if (sec.equals("web")) {
            return TIPS_WEB;
        }
        if (sec.equals("hook")) {
            return TIPS_HOOK;
        }
        if (sec.equals("auth")) {
            return TIPS_AUTH;
        }
        if (sec.equals("pack")) {
            return TIPS_PACK;
        }
        if (sec.equals("app")) {
            return TIPS_APP;
        }
        return "先 help 看同板块还有哪些方法，组合起来更省事";
    }

    static JSONArray near(String m, String sec) {
        JSONArray out = new JSONArray();
        JSONArray all = tools();
        for (int i = 0; i < all.length() && out.length() < 5; i++) {
            JSONObject t = all.optJSONObject(i);
            if (t == null) {
                continue;
            }
            String n = t.optString("name");
            if (n.equals(m) || !sec.equals(secOf(n))) {
                continue;
            }
            out.put(n);
        }
        return out;
    }

    public static Object route(JSONObject p) {
        String q = "";
        if (p != null) {
            q = p.optString("q", "");
            if (q.length() == 0) {
                q = p.optString("topic", "");
            }
            if (q.length() == 0) {
                q = p.optString("id", "");
            }
            if (q.length() == 0) {
                q = p.optString("board", "");
            }
            if (q.length() == 0) {
                q = p.optString("m", "");
            }
        }
        q = q == null ? "" : q.trim();
        if (q.length() == 0) {
            return index();
        }
        if (q.equals("mcp") || q.equals("接口") || q.equals("接入")) {
            return mcpCard();
        }
        JSONObject d = one(q);
        if (d != null) {
            return d;
        }
        for (int i = 0; i < SEC.length; i++) {
            if (SEC[i][0].equalsIgnoreCase(q) || SEC[i][1].equals(q) || SEC[i][1].indexOf(q) >= 0) {
                return sec(SEC[i][0]);
            }
        }
        JSONObject r = new JSONObject();
        try {
            JSONArray hit = new JSONArray();
            JSONArray all = tools();
            String low = q.toLowerCase();
            for (int i = 0; i < all.length() && hit.length() < 12; i++) {
                JSONObject t = all.optJSONObject(i);
                if (t == null) {
                    continue;
                }
                String n = t.optString("name", "");
                String ds = t.optString("desc", "");
                if (n.toLowerCase().indexOf(low) >= 0 || ds.indexOf(q) >= 0) {
                    hit.put(n);
                }
            }
            r.put("ok", false);
            r.put("err", "没找到「" + q + "」。help 不带参数看板块，带板块 id 看清单，带方法名看详情");
            r.put("near", hit);
            r.put("boards", boardIds());
        } catch (Throwable t) {
        }
        return r;
    }

    static JSONArray boardIds() {
        JSONArray a = new JSONArray();
        for (int i = 0; i < SEC.length; i++) {
            a.put(SEC[i][0] + " " + SEC[i][1]);
        }
        return a;
    }
}
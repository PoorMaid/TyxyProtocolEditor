package com.tyxy.ga;

import android.content.Context;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;

import org.json.JSONArray;
import org.json.JSONObject;

public class Api {

    public static final String VER = "12.64";

    public static String ver() {
        try {
            String v = Bridge.ver();
            if (v != null && v.length() > 0) {
                return v;
            }
        } catch (Throwable t) {
        }
        return VER;
    }

    public static int levelOf(String m) {
        if (m == null) {
            return 2;
        }
        if (m.startsWith("pack.write") || m.startsWith("pack.delete")) {
            return 2;
        }
        if (m.equals("help")) {
            return 0;
        }
        if (m.startsWith("win.")) {
            return 1;
        }
        if (m.startsWith("mem.write") || m.startsWith("mem.freeze") || m.startsWith("mem.unfreeze") || m.startsWith("mem.setType")
                || m.startsWith("file.write") || m.startsWith("file.rm") || m.startsWith("cfg.set")
                || m.startsWith("shell.") || m.startsWith("inj.set") || m.startsWith("pack.build")
                || m.startsWith("log.clear") || m.startsWith("sens.set")
                || m.startsWith("hook.off") || m.startsWith("net.rule.apply") || m.startsWith("net.rule.add") || m.startsWith("net.rule.del")
                || m.startsWith("net.rule.toggle") || m.startsWith("net.rule.reset")
                || m.startsWith("res.applyDir") || m.startsWith("res.restore") || m.startsWith("res.tex.add")
                || m.startsWith("pack.import") || m.startsWith("pack.export") || m.startsWith("pack.enable")
                || m.startsWith("pack.new") || m.startsWith("pack.write")
                || m.startsWith("stealth.set") || m.startsWith("tap.at") || m.startsWith("sys.layer")
                || m.startsWith("sens.aim") || m.startsWith("smi.set") || m.startsWith("able.tap")
                || m.startsWith("able.swipe") || m.startsWith("able.click") || m.startsWith("able.key")
                || m.startsWith("able.scroll") || m.startsWith("shizuku.exec")
                || m.startsWith("dhizuku.exec") || m.startsWith("root.exec")
                || m.startsWith("dhizuku.setScopes")
                || m.startsWith("fs.write") || m.startsWith("fs.rm") || m.startsWith("fs.copy")
                || m.startsWith("doc.write") || m.startsWith("doc.rm") || m.startsWith("fix.")
                || m.startsWith("scope.set") || m.startsWith("scope.clear")
                || m.startsWith("scope.xpSet") || m.startsWith("scope.xpAll") || m.startsWith("ball.svc")) {
            return 2;
        }
        if (m.startsWith("ui.tab") || m.startsWith("lock.") || m.startsWith("box.")
                || m.startsWith("mod.") || "scope.xp".equals(m) || m.startsWith("diag.")) {
            return 1;
        }
        if (m.startsWith("tap.stat") || m.startsWith("able.status") || m.startsWith("able.text")
                || m.startsWith("able.find") || m.startsWith("perm.status") || m.startsWith("shizuku.status")
                || m.startsWith("dhizuku.status") || m.startsWith("root.status")
                || m.startsWith("auth.status") || m.startsWith("fs.ls") || m.startsWith("fs.read")
                || m.startsWith("fs.stat") || m.startsWith("fs.find") || m.startsWith("fs.backend")
                || m.startsWith("doc.status") || m.startsWith("doc.list") || m.startsWith("doc.read")
                || m.startsWith("scope.dump")
                || ((m.startsWith("web.") || m.startsWith("app.") || m.startsWith("proc."))
                && !m.startsWith("web.set") && !m.startsWith("web.lock") && !m.startsWith("web.unlock")
                && !m.startsWith("web.pathSet") && !m.startsWith("app.open")
                && !m.startsWith("web.attr") && !m.startsWith("web.css") && !m.startsWith("web.rule")
                && !m.startsWith("web.click") && !m.startsWith("web.input") && !m.startsWith("web.html")
                && !m.startsWith("web.txt") && !m.startsWith("web.img") && !m.startsWith("web.frames")
                && !m.startsWith("web.eval") && !m.startsWith("web.reload") && !m.startsWith("web.nav")
                && !m.startsWith("web.scroll") && !m.startsWith("web.cookie"))) {
            return 0;
        }
        if (m.startsWith("net.hits") || m.startsWith("net.hit") || m.startsWith("net.dns")) {
            return 0;
        }
        if (m.startsWith("ai.")) {
            return 0;
        }
        if (m.startsWith("sys.") || m.startsWith("mem.read") || m.startsWith("mem.list")
                || m.startsWith("mem.count") || m.startsWith("mem.hex") || m.startsWith("mem.engine")
                || m.startsWith("file.ls")
                || m.startsWith("file.read") || m.startsWith("file.stat") || m.startsWith("cfg.get")
                || m.startsWith("log.tail") || m.startsWith("task.")
                || m.startsWith("pack.read") || m.startsWith("pack.files")
                || m.startsWith("pack.list") || m.startsWith("pack.info")
                || m.equals("script.fn") || m.equals("script.log") || m.equals("mode.info")
                || m.equals("hook.matrix") || m.equals("res.list") || m.equals("res.tex.list")
                || m.equals("esp.count") || m.equals("cap.find")
                || m.equals("tr.status") || m.equals("tr.live")
                || m.equals("ball.state") || m.equals("ball.why")) {
            return 0;
        }
        return 1;
    }

    static JSONObject TCACHE;
    static java.util.ArrayList<String> NAMES;
    static java.util.HashMap<String, JSONObject> SCACHE;

    public static JSONObject tools() {
        if (TCACHE != null) {
            return TCACHE;
        }
        JSONArray arr = new JSONArray();
        add(arr, "help", "【先看这个】三层说明书：不填看板块，填板块 id 看功能名，填功能名看参数和示例", "{\"q\":\"web\"}", 0);
        add(arr, "sys.info", "模块与进程概况：包名、版本、pid、引擎、内存通道、授权级别", "{}", 0);
        add(arr, "sys.ping", "连通性测试", "{}", 0);
        add(arr, "mem.setType", "设置搜索类型：1字节 2短整 4整型 8长整 16浮点 32双精度", "{\"type\":4}", 2);
        add(arr, "mem.search", "按值搜索。type 省略则用当前类型；all=true 用全类型一次搜整/浮/双", "{\"value\":100,\"type\":4}", 1);
        add(arr, "mem.searchRange", "范围搜索 lo..hi", "{\"lo\":1,\"hi\":99,\"type\":4}", 1);
        add(arr, "mem.refine", "二次筛选：op=eq/range/inc/dec/same", "{\"op\":\"eq\",\"value\":100}", 1);
        add(arr, "mem.count", "当前结果条数", "{}", 0);
        add(arr, "mem.list", "取结果的一段：from/count", "{\"from\":0,\"count\":20}", 0);
        add(arr, "mem.read", "读一个地址的值", "{\"addr\":\"7f1234000\",\"type\":4}", 0);
        add(arr, "mem.write", "写一个地址的值（写后回读校验）", "{\"addr\":\"7f1234000\",\"type\":4,\"value\":999}", 2);
        add(arr, "mem.freeze", "冻结地址，不让它变", "{\"addr\":\"7f1234000\",\"type\":4,\"value\":999}", 2);
        add(arr, "mem.unfreeze", "解冻地址", "{\"addr\":\"7f1234000\"}", 2);
        add(arr, "mem.hex", "看一段内存的十六进制", "{\"addr\":\"7f1234000\",\"rows\":8}", 0);
        add(arr, "mem.engine", "识别当前应用引擎并给建议", "{}", 0);
        add(arr, "script.fn", "脚本能用的全部内置函数清单（名字 + 参数 + 一句说明），写脚本前先查这个", "{\"q\":\"http\"}", 0);
        add(arr, "ai.chat", "向内建 AI 提问并返回回答文本，免登录直连；不写本机数据", "{\"prompt\":\"这个数值一般该怎么找\"}", 0);
        add(arr, "ai.agent", "让 AI 自主完成任务：它会自己调工具（搜索/改值/冻结/抓包/规则/注入等），多轮执行后返回结论；受当前授权级别约束", "{\"prompt\":\"把当前页面金币改成 99999 并锁住\"}", 0);
        add(arr, "script.run", "运行一段脚本（脚本可用模块全部函数）", "{\"code\":\"toast(1)\"}", 1);
        add(arr, "script.stop", "停止正在跑的脚本", "{}", 1);
        add(arr, "script.log", "脚本运行日志", "{}", 0);
        add(arr, "file.ls", "列出目录（限模块数据目录内）", "{\"path\":\"\"}", 0);
        add(arr, "file.read", "读文件内容（文本，最多 256KB）", "{\"path\":\"config.txt\"}", 0);
        add(arr, "file.write", "写文件（覆盖）", "{\"path\":\"a.txt\",\"data\":\"hi\"}", 2);
        add(arr, "file.rm", "删除文件或空目录", "{\"path\":\"a.txt\"}", 2);
        add(arr, "file.stat", "文件大小与修改时间", "{\"path\":\"config.txt\"}", 0);
        add(arr, "cfg.get", "读模块配置项", "{\"key\":\"lean\"}", 0);
        add(arr, "cfg.set", "写模块配置项", "{\"key\":\"lean\",\"value\":\"1\"}", 2);
        add(arr, "log.tail", "最近 n 行运行日志", "{\"n\":50}", 0);
        add(arr, "log.clear", "清空运行日志", "{}", 2);
        add(arr, "cap.find", "找不到某个能力时先问这个：给一句话需求（中文英文都行），返回最接近的方法和怎么调。AI 别再凭猜测说没有这个能力", "{\"q\":\"改网页文字\"}", 0);
        add(arr, "tr.status", "翻译全部键的状态：on/default/src/skip/web/cv/log、按应用条数、生效文件路径", "{}", 0);
        add(arr, "tr.on", "打开应用内翻译（写 hz_set.conf 的 on=1，两个路径都写；目标应用下次启动生效）", "{}", 1);
        add(arr, "tr.off", "关闭应用内翻译", "{}", 1);
        add(arr, "tr.lang", "设置译文目标语言，例 zh-CN / en / ja / ko / ru", "{\"to\":\"zh-CN\"}", 1);
        add(arr, "tr.text", "翻译一段文字。三个引擎依次试：谷歌、MyMemory、离线词表；全失败会明确说为什么", "{\"q\":\"Start Game\",\"to\":\"zh-CN\"}", 1);
        add(arr, "tr.ocr", "先截图 OCR 认字，再把认到的文字翻译过来（外服游戏界面看不懂时用）", "{\"to\":\"zh-CN\"}", 1);
        add(arr, "tr.flag", "翻译分项开关：key 取 web（网页）/ cv（自绘文字）/ skip（同语言跳过）/ log（调试日志），on 是开关", "{\"key\":\"web\",\"on\":true}", 1);
        add(arr, "tr.app", "按应用指定译文语言，lang 传 off 表示这个应用不翻译，传空表示跟随全局", "{\"pkg\":\"com.tencent.tmgp.sgame\",\"lang\":\"zh-CN\"}", 1);
        add(arr, "tr.live", "翻译配置文件到底在哪个路径生效（模块按 ext→Download→TYXY→data 顺序取第一个存在的）", "{}", 0);
        add(arr, "ui.toast", "在手机上弹一条 toast", "{\"msg\":\"hi\"}", 1);
        add(arr, "ui.tab", "只切面板页：0 首页 1 内存 2 浏览 3 文本 4 状态 5 脚本集 6 自动化 7 进程", "{\"tab\":3}", 1);
        add(arr, "lock.status", "看容器启动密码与销毁密码设没设（和容器的 lk_p/lk_w 同一份）", "{}", 1);
        add(arr, "lock.set", "设或改容器密码：pwd 启动密码，wipe 销毁密码，留空表示取消", "{\"pwd\":\"1234\",\"wipe\":\"9999\"}", 1);
        add(arr, "lock.off", "清掉启动密码（wipe=true 连销毁密码一起清）", "{\"wipe\":true}", 1);
        add(arr, "box.cfg", "看容器共用配置：主题、作用域、密码、特效、开关都在这里", "{}", 1);
        add(arr, "box.set", "改容器共用配置里的任意一项，容器那边实时跟着变", "{\"key\":\"autoScope\",\"val\":\"1\"}", 1);
        add(arr, "box.theme", "换容器的主题色：给 index 0-4，或直接给 ac/ac2 的 ARGB", "{\"index\":1}", 1);
        add(arr, "box.launch", "把容器拉到前台；给 pkg 就顺带让容器打开这个应用", "{\"pkg\":\"com.x\"}", 1);
        add(arr, "box.info", "容器的安装状态、版本、32 位内核在不在", "{}", 1);
        add(arr, "mod.list", "三个内置模块装没装、版本、启用状态", "{}", 1);
        add(arr, "mod.open", "打开某个模块自己的设置页", "{\"pkg\":\"com.tyxy.tmod\"}", 1);
        add(arr, "scope.xp", "看共享作用域文件：哪个模块对哪些应用生效", "{}", 1);
        add(arr, "scope.xpSet", "在共享作用域里给某个应用开/关本模块，容器双端同步生效", "{\"pkg\":\"com.x\",\"on\":false}", 2);
        add(arr, "scope.xpAll", "共享作用域一键全开或全关", "{\"on\":false}", 2);
        add(arr, "diag.full", "一次看全：版本、端口、hook 冲突、作用域、容器、密码、模块", "{}", 1);
        add(arr, "ball.svc", "本机常驻悬浮球开关（不注入应用，靠悬浮窗权限浮在桌面）", "{\"on\":true}", 2);
        add(arr, "ball.state", "常驻球与注入球的状态", "{}", 0);
        add(arr, "ball.why", "诊断球为什么看不到（模式、注入、权限、坐标、日志）", "{}", 0);
        add(arr, "ball.reset", "把球挪回左上角（清掉坏坐标）", "{}", 1);
        add(arr, "ball.mode", "球方式：auto 自动 / sys 系统悬浮窗 / window 窗口内", "{\"v\":\"auto\"}", 1);
        add(arr, "mode.info", "当前运行模式与三条路的能力", "{}", 0);
        add(arr, "app.list", "列手机上的应用（包名 + 名称 + 版本）。sys=true 连系统应用一起列，q 按包名或名称过滤", "{\"sys\":false,\"q\":\"\"}", 0);
        add(arr, "app.info", "看一个应用的详情：版本、装在哪、是不是 64 位", "{\"pkg\":\"com.tencent.tmgp.sgame\"}", 0);
        add(arr, "app.open", "拉起一个应用（模块会随后在它的进程里注入，等几秒再 sys.info 确认）", "{\"pkg\":\"com.tencent.tmgp.sgame\"}", 1);
        add(arr, "proc.list", "列当前设备上读得到的进程（没 root 只能看到一部分）", "{}", 0);
        add(arr, "proc.self", "当前这条服务跑在哪个进程里：pid、包名、引擎、线程数", "{}", 0);
        add(arr, "web.deep", "【找数值】按层挖全局 JS 对象里的数字，返回点路径 p 和当前值 v，再交给 web.pathSet", "{\"q\":\"\",\"depth\":2,\"limit\":80}", 0);
        add(arr, "web.key", "【找数值】按路径关键词找，比如 hp、gold、score，直接给出可写的路径", "{\"q\":\"hp\",\"depth\":3,\"limit\":40}", 0);
        add(arr, "web.val", "【找数值】按当前值找，比如我知道金币是 999，反查路径；near 给误差", "{\"v\":999,\"near\":0,\"depth\":3,\"limit\":40}", 0);
        add(arr, "web.path", "按路径读一个值，路径形如 game.player.hp", "{\"p\":\"game.player.hp\"}", 0);
        add(arr, "web.pathSet", "【改数值】按路径写值，op 可 set/add/sub/mul/div，不用管序号", "{\"p\":\"game.player.hp\",\"v\":9999,\"op\":\"set\"}", 1);
        add(arr, "web.status", "网页数据台状态：注入了没、版本、URL、扫到多少可改项", "{}", 0);
        add(arr, "web.nums", "【改数值主入口】扫页面所有能改的数字，返回序号 i、标签 l、当前值 v", "{\"q\":\"\",\"limit\":40}", 0);
        add(arr, "web.scan", "扫全部可改项（数字、文字、全局对象、本地存储、Vue/React）", "{\"q\":\"\",\"limit\":60}", 0);
        add(arr, "web.find", "按标签关键词或当前值找项，给 web.set 用", "{\"q\":\"分\",\"numOnly\":true}", 0);
        add(arr, "web.get", "看第 i 项现在是多少", "{\"i\":0}", 0);
        add(arr, "web.set", "【改数值】把第 i 项改成 v；op 可 set/add/sub；lock=true 改完持续锁住不让页面改回去", "{\"i\":0,\"v\":999,\"lock\":true}", 1);
        add(arr, "web.setByLabel", "按标签关键词改值（不知道序号时用这个）：q 匹配标签，v 是新值", "{\"q\":\"分\",\"v\":999,\"lock\":true}", 1);
        add(arr, "web.lock", "把第 i 项锁住，页面试图改回去会被立刻追写", "{\"i\":0}", 1);
        add(arr, "web.unlock", "解开第 i 项的锁", "{\"i\":0}", 1);
        add(arr, "web.frozen", "现在锁着哪些项", "{}", 0);
        add(arr, "web.text", "只看文字类可改项", "{\"q\":\"\",\"limit\":40}", 0);
        add(arr, "web.dom", "只看页面元素上的项（按钮文字、输入框值等）", "{\"limit\":40}", 0);
        add(arr, "web.store", "看本地存储（cookie/localStorage/sessionStorage）可改项", "{\"limit\":40}", 0);
        add(arr, "web.global", "看全局 JS 对象上的数值", "{\"limit\":40}", 0);
        add(arr, "web.net", "网页请求记录：fetch/XHR/WebSocket 的 URL、方法、状态", "{\"limit\":30}", 0);
        add(arr, "web.diag", "网页诊断：引擎、框架、可改项统计、注入状态", "{}", 0);
        add(arr, "web.sel", "【看页面结构】按 CSS 选择器列元素：序号 i、标签、id、class、文字、坐标。所有按元素改的方法都用同一套 q + n", "{\"q\":\".btn\",\"limit\":20}", 0);
        add(arr, "web.attr", "读元素属性；给 name 只读这一个，不给就返回全部属性", "{\"q\":\"#logo\",\"name\":\"src\"}", 1);
        add(arr, "web.attrSet", "改元素属性：src、href、class、disabled 都行，del=true 删掉这个属性", "{\"q\":\"#logo\",\"name\":\"src\",\"v\":\"https://x/a.png\"}", 1);
        add(arr, "web.css", "改单个元素的样式；给 name+v 改，给 name 和 get=true 读", "{\"q\":\"#ad\",\"name\":\"display\",\"v\":\"none\"}", 1);
        add(arr, "web.rule", "【改整页外观】注入 CSS 规则：隐藏广告、改字号配色、去水印。q+css 一条，或 css 整段；off=true 撤掉", "{\"q\":\".ad\",\"css\":\"display:none !important\"}", 1);
        add(arr, "web.click", "点页面元素（q 选择器 + n 序号），自动滚到可见再点", "{\"q\":\".buy\"}", 1);
        add(arr, "web.input", "读写输入框：不给 v 读当前值，给 v 就填并派发 input/change，React 和 Vue 的受控输入也认", "{\"q\":\"input[name=user]\",\"v\":\"abc\"}", 1);
        add(arr, "web.html", "读元素 innerHTML；给 v 整体替换，append=true 追加", "{\"q\":\"#box\",\"v\":\"<b>hi</b>\"}", 1);
        add(arr, "web.txt", "读元素文字；给 v 只换文字不动子结构", "{\"q\":\".price\",\"v\":\"0.01\"}", 1);
        add(arr, "web.img", "读或换图片地址，q 不填就取页面第一张图", "{\"q\":\"img.banner\",\"src\":\"https://x/a.png\"}", 1);
        add(arr, "web.eval", "在网页里直接跑一段 JS 并拿返回值（网页里最灵活的一招，什么都能改）", "{\"js\":\"location.href\"}", 1);
        add(arr, "web.wait", "等元素出现（gone=true 等它消失），最多 15 秒，配合 web.click 防点空", "{\"q\":\".ready\",\"ms\":3000}", 0);
        add(arr, "web.frames", "把数据台注入页面里所有 iframe，返回注入了几个", "{}", 1);
        add(arr, "web.reload", "刷新当前网页（改坏了就重来，数据台会自动重装）", "{\"keep\":true}", 1);
        add(arr, "web.nav", "网页跳转：to=back/forward/reload 或直接给网址；不给就返回当前网址", "{\"to\":\"back\"}", 1);
        add(arr, "web.scroll", "滚动页面：给 q 滚到那个元素，to=bottom/top 到底/到顶，y 指定位置，by 相对滚动（列表加载更多用）", "{\"to\":\"bottom\"}", 1);
        add(arr, "web.cookie", "读全部 cookie（name 读单个），给 name+v 就写入；登录态、地区、试玩标记常在这里", "{\"name\":\"token\"}", 1);
        add(arr, "web.views", "【先看这个】列出进程里抓到的所有 WebView：序号 i、内核、网址、是否已装数据台、是否在前台", "{}", 0);
        add(arr, "web.inject", "【不用用户动手】立刻给网页重新装一次数据台并校验，成功返回 has=1；i 不填就选当前最佳网页", "{\"i\":0}", 1);
        add(arr, "web.attach", "钉住第 i 个网页，之后所有 web.* 都操作它（同时会立刻重装数据台）", "{\"i\":0}", 1);
        add(arr, "web.peers", "列出同一个应用在哪些进程里都起了服务（pid、端口、包名、抓到几个网页），跨进程干活先看这个", "{}", 0);
        add(arr, "inj.list", "启动注入的 14 项开关状态", "{}", 0);
        add(arr, "inj.set", "开关某一项注入（要重开目标应用才生效）", "{\"key\":\"hide\",\"on\":true}", 2);
        add(arr, "task.list", "后台任务概况", "{}", 0);
        add(arr, "pack.list", "列出所有脚本集（id 名称 版本 作者 是否启用）", "{}", 0);
        add(arr, "pack.info", "看一个脚本集的详情", "{\"id\":\"demo\"}", 0);
        add(arr, "pack.files", "列一个脚本集里的所有文件", "{\"id\":\"demo\"}", 0);
        add(arr, "pack.read", "读脚本集里的文件", "{\"id\":\"demo\",\"path\":\"boot.lua\"}", 0);
        add(arr, "pack.write", "写脚本集里的文件（覆盖，父目录自动建）", "{\"id\":\"demo\",\"path\":\"boot.lua\",\"data\":\"winShow(1)\"}", 2);
        add(arr, "pack.run", "跑脚本集里的某个脚本（不给 script 就跑入口）", "{\"id\":\"demo\",\"script\":\"boot.lua\"}", 1);
        add(arr, "pack.enable", "启用/停用一个脚本集（启用会立即跑入口）", "{\"id\":\"demo\",\"on\":true}", 2);
        add(arr, "pack.new", "新建一个能跑的空白脚本集", "{\"id\":\"我的助手\"}", 2);
        add(arr, "pack.delete", "删掉一个脚本集（整个目录）", "{\"id\":\"demo\"}", 2);
        add(arr, "win.create", "在手机上建一个脚本窗口，返回窗口号", "{\"title\":\"控制台\",\"w\":240}", 1);
        add(arr, "win.text", "往窗口里加一行字", "{\"id\":1,\"text\":\"你好\"}", 1);
        add(arr, "win.btn", "往窗口里加按钮，点击执行一段脚本", "{\"id\":1,\"label\":\"锁血\",\"code\":\"toast(1)\"}", 1);
        add(arr, "win.slider", "往窗口里加滑杆", "{\"id\":1,\"label\":\"速度\",\"min\":1,\"max\":10,\"value\":5,\"code\":\"log(V)\"}", 1);
        add(arr, "win.switch", "往窗口里加开关", "{\"id\":1,\"label\":\"自瞄\",\"on\":true,\"code\":\"log(V)\"}", 1);
        add(arr, "win.show", "显示窗口", "{\"id\":1}", 1);
        add(arr, "win.hide", "隐藏窗口", "{\"id\":1}", 1);
        add(arr, "win.close", "关掉并销毁窗口", "{\"id\":1}", 1);
        add(arr, "win.list", "现在有哪些脚本窗口", "{}", 0);
        add(arr, "ui.theme", "换主题：index 0-3，或 next=true 轮换一套", "{\"next\":true}", 1);
        add(arr, "ui.anim", "面板开合与切页的动画开关", "{\"on\":false}", 1);
        add(arr, "ui.workLevel", "后台线程档位：0 省电 1 标准 2 性能", "{\"index\":2}", 1);
        add(arr, "ui.memLevel", "内存档位：影响搜索块大小和结果上限", "{\"index\":0}", 1);
        add(arr, "ui.state", "看面板现在是什么状态：开没开、在第几页、主题、动画、内存与线程档位", "{}", 1);
        add(arr, "ui.panel", "开关面板或切页：open/close/toggle，tab 0-4", "{\"act\":\"open\",\"tab\":0}", 1);
        add(arr, "hook.matrix", "看所有已挂钩子、成败和改结果型冲突", "{}", 0);
        add(arr, "hook.off", "按矩阵里的 key 关掉一层钩子", "{\"key\":\"Inj.notoast#Toast#show\"}", 2);
        add(arr, "net.hits", "非浏览器抓包记录：最近 N 条请求/回包，可按方向(↑/↓)和关键字筛，看抓到了什么", "{\"limit\":30,\"dir\":\"\",\"q\":\"\"}", 0);
        add(arr, "net.hit", "按序号看单条抓包完整内容：方向/主机端口/长度/文本/HEX/附加信息/时间", "{\"index\":0}", 0);
        add(arr, "net.dns", "抓到的 DNS 域名解析记录", "{}", 0);
        add(arr, "net.mark", "定位对比：标记关键字当前出现的数值；游戏内变动后再调一次返回上次/当前/差值", "{\"q\":\"金币\"}", 1);
        add(arr, "net.book.clear", "清空全部已标记的对比书签", "{}", 1);
        add(arr, "net.clear", "清空已抓包记录与 DNS 记录，不改动已应用规则", "{}", 1);
        add(arr, "net.clearRules", "清空全部改包规则", "{}", 1);
        add(arr, "net.rule.list", "看当前改包规则、命中次数和写法说明", "{}", 0);
        add(arr, "net.rule.apply", "整表替换规则，一行一条", "{\"text\":\"out text 100=>99999\"}", 2);
        add(arr, "net.rule.add", "追加一条规则，可在末尾 @主机:端口 限定目标", "{\"line\":\"out hex 01=>02 @*:443\"}", 2);
        add(arr, "net.rule.del", "按序号删一条", "{\"index\":0}", 2);
        add(arr, "net.rule.toggle", "按序号开关一条", "{\"index\":0}", 2);
        add(arr, "net.rule.test", "拿一段 hex 试跑规则，不下发真流量", "{\"hex\":\"01000000\",\"out\":true}", 1);
        add(arr, "res.applyDir", "把资源库里某个文件批量覆盖到目录下所有匹配的文件，带备份", "{\"dir\":\"/sdcard/Android/data/com.x/files\",\"glob\":\"*.png\",\"res\":\"a.png\"}", 2);
        add(arr, "res.restore", "把换过的文件全部还原", "{}", 2);
        add(arr, "res.list", "看换过哪些文件、还能不能还原", "{}", 0);
        add(arr, "res.tex.add", "按贴图名挂一张本地图片（走 ImageConversion.LoadImage）", "{\"name\":\"char_main\",\"res\":\"a.png\"}", 2);
        add(arr, "res.tex.list", "看贴图映射和命中次数", "{}", 0);
        add(arr, "res.tex.on", "贴图替换开关", "{\"on\":true}", 1);
        add(arr, "esp.on", "打开或关闭透视叠加层（脚本用 esp.* 往画面画图元）", "{\"on\":true}", 1);
        add(arr, "esp.box", "画一个矩形框，坐标是屏幕像素", "{\"x1\":100,\"y1\":200,\"x2\":160,\"y2\":340,\"color\":-13110360}", 1);
        add(arr, "esp.dot", "画一个圆点，r 省略按屏幕密度自适应", "{\"x\":540,\"y\":900,\"r\":6}", 1);
        add(arr, "esp.line", "画一条线，可以做射线或方框骨架", "{\"x1\":100,\"y1\":200,\"x2\":160,\"y2\":340}", 1);
        add(arr, "esp.text", "在指定位置写字", "{\"x\":100,\"y\":180,\"text\":\"敌人 32m\"}", 1);
        add(arr, "esp.health", "画一根血条，ratio 是 0 到 1", "{\"x\":100,\"y\":200,\"w\":6,\"h\":140,\"ratio\":0.6}", 1);
        add(arr, "esp.cross", "准星开关和大小", "{\"on\":true,\"size\":18}", 1);
        add(arr, "esp.clear", "清空所有图元", "{}", 1);
        add(arr, "esp.count", "看当前图元数量和叠加层开关", "{}", 0);
        add(arr, "aim.on", "自瞄总开关", "{\"on\":true}", 1);
        add(arr, "aim.at", "给一个目标屏幕坐标，开关开着会自动扫过去", "{\"x\":700,\"y\":800}", 1);
        add(arr, "aim.fire", "立即按当前目标扫一次", "{}", 1);
        add(arr, "aim.set", "调自瞄速度、视野半径、抖动、间隔、分段数", "{\"speed\":30,\"fov\":400,\"jitter\":2}", 1);
        add(arr, "sens.on", "传感器注入开关（改陀螺仪与加速度读数）", "{\"on\":true}", 1);
        add(arr, "sens.set", "设陀螺仪偏移/缩放、加速度偏移、冻结或归零", "{\"gyroX\":0.2,\"gyroK\":1.5}", 1);
        add(arr, "pack.build", "把一个脚本集打包成独立 APK（自定名字和包名），输出在 Download", "{\"id\":\"demo\",\"name\":\"我的助手\",\"pkg\":\"com.tyxy.ga.px\"}", 2);
        add(arr, "pack.check", "打包前置自检：上下文 / 自身包 / 脚本集目录 / 输出目录 / 工作目录 / 签名 / 包名 / 环境，返回每一项过没过", "{\"id\":\"demo\",\"name\":\"我的助手\",\"pkg\":\"com.tyxy.ga.px\"}", 0);
        add(arr, "pack.stop", "停掉某个脚本集正在跑的脚本", "{\"id\":\"demo\"}", 1);
        add(arr, "log.export", "把运行日志导出成文件，返回绝对路径", "{\"n\":2000}", 1);
        add(arr, "stealth.status", "隐身加固做了什么、这次怎么加载的、maps 里还能不能看到自己", "{}", 0);
        add(arr, "stealth.traces", "列出当前进程 maps 里能被扫到的痕迹（模块、框架、magisk 等）", "{}", 0);
        add(arr, "stealth.set", "开关隐身加固（只在普通模式生效，重启模块后按新设置加载）", "{\"on\":true}", 2);
        add(arr, "tap.at", "点屏幕：传 xy=\"360,640\" 或 x/y，三种通道自动挑能用的", "{\"xy\":\"360,640\"}", 2);
        add(arr, "tap.stat", "看点屏幕的记录：成功失败次数、最近走的通道", "{}", 0);
        add(arr, "sys.layer", "系统层全屏接管：on / off / toggle / status", "{\"op\":\"on\"}", 2);
        add(arr, "sens.aim", "陀螺仪自瞄：on / off / lock(dx,dy) / k / decay / swap / flip / status", "{\"op\":\"lock\",\"dx\":40,\"dy\":-12}", 2);
        add(arr, "smi.set", "值编码：op=on/off/k，k 传 mul 与 add", "{\"op\":\"k\",\"mul\":2,\"add\":1}", 2);
        add(arr, "able.status", "无障碍模式状态：连没连上、当前界面包名、点了多少次", "{}", 0);
        add(arr, "able.tap", "无障碍点屏幕（不需要 root）", "{\"x\":540,\"y\":960}", 2);
        add(arr, "able.swipe", "无障碍滑动", "{\"x1\":540,\"y1\":1400,\"x2\":540,\"y2\":600,\"ms\":300}", 2);
        add(arr, "able.click", "按界面文字点控件", "{\"text\":\"开始\"}", 2);
        add(arr, "able.find", "按文字找控件，返回坐标", "{\"text\":\"确定\"}", 0);
        add(arr, "able.text", "读当前界面的所有文字与位置", "{}", 0);
        add(arr, "able.key", "按系统键：back / home / recents / notify", "{\"k\":\"back\"}", 2);
        add(arr, "able.scroll", "滚动当前界面", "{\"down\":true}", 2);
        add(arr, "perm.status", "五项权限状态：悬浮窗/无障碍/通知/电池豁免/文件读取", "{}", 0);
        add(arr, "perm.ask", "跳去申请某项权限，kind=overlay/able/notify/battery/storage/shizuku", "{\"kind\":\"battery\"}", 1);
        add(arr, "shizuku.status", "Shizuku 与 Dhizuku 的状态", "{}", 0);
        add(arr, "shizuku.ask", "申请 Shizuku 授权", "{}", 1);
        add(arr, "shizuku.exec", "用 Shizuku 身份执行 shell 命令", "{\"cmd\":\"pm list packages -3\"}", 2);
        add(arr, "dhizuku.status", "Dhizuku 安装/激活/授权状态", "{}", 0);
        add(arr, "dhizuku.open", "打开 Dhizuku", "{}", 1);
        add(arr, "dhizuku.ask", "直接拉起 Dhizuku 授权页，点允许即生效", "{}", 1);
        add(arr, "dhizuku.ver", "Dhizuku 服务端版本号", "{}", 0);
        add(arr, "dhizuku.exec", "用 Dhizuku 身份执行 shell 命令（要已授权）", "{\"cmd\":\"pm list packages -3\"}", 2);
        add(arr, "dhizuku.scopes", "读某包被委托的设备管理范围", "{\"pkg\":\"com.tencent.mm\"}", 0);
        add(arr, "dhizuku.setScopes", "写某包的委托范围，scopes 逗号分隔", "{\"pkg\":\"com.x\",\"scopes\":\"INSTALL_PACKAGES\"}", 2);
        add(arr, "net.rule.reset", "清空网络规则表", "{}", 2);
        add(arr, "log.export", "把版本/机型/模式/权限/自检/启动日志/崩溃/容器日志/作用域打包成一个 txt 存到 Download/TYXY/logs", "{}", 1);
        add(arr, "log.list", "看导出过的日志文件", "{}", 0);
        add(arr, "scope.dump", "看按应用设的模块作用域", "{}", 0);
        add(arr, "scope.set", "给某个应用开/关本模块（写共享作用域文件）", "{\"pkg\":\"com.x\",\"on\":true}", 2);
        add(arr, "scope.clear", "取消某应用的作用域限制（恢复全生效）", "{\"pkg\":\"com.x\"}", 2);
        add(arr, "fs.backend", "当前文件通道（direct/root/shizuku/dhizuku）", "{}", 0);
        add(arr, "fs.ls", "列目录，特权通道能读别的应用私有目录", "{\"path\":\"/data/data/com.x\"}", 0);
        add(arr, "fs.read", "读文件内容（文本，超 8MB 截断）", "{\"path\":\"/sdcard/a.txt\"}", 0);
        add(arr, "fs.stat", "看路径属性", "{\"path\":\"/sdcard\"}", 0);
        add(arr, "fs.find", "在目录里按名字模糊找", "{\"dir\":\"/sdcard\",\"name\":\"cfg\"}", 0);
        add(arr, "fs.write", "写文件（覆盖；特权通道用 base64 传输，中文安全）", "{\"path\":\"/sdcard/a.txt\",\"text\":\"hi\"}", 2);
        add(arr, "fs.rm", "删文件或目录", "{\"path\":\"/sdcard/a.txt\"}", 2);
        add(arr, "fs.copy", "复制文件", "{\"from\":\"/a\",\"to\":\"/b\"}", 2);
        add(arr, "doc.status", "SAF 授权目录状态", "{}", 0);
        add(arr, "doc.list", "列 SAF 授权目录里的文件", "{}", 0);
        add(arr, "doc.read", "读 SAF 目录里的文件", "{\"name\":\"a.txt\"}", 0);
        add(arr, "doc.write", "写 SAF 目录里的文件（不存在就新建）", "{\"name\":\"a.txt\",\"text\":\"hi\"}", 2);
        add(arr, "doc.rm", "删 SAF 目录里的文件", "{\"name\":\"a.txt\"}", 2);
        add(arr, "fix.bak", "备份文件成 .tyxybak", "{\"path\":\"/sdcard/a.txt\"}", 2);
        add(arr, "fix.restore", "从 .tyxybak 还原", "{\"path\":\"/sdcard/a.txt\"}", 2);
        add(arr, "fix.replace", "按文本或正则替换文件内容", "{\"path\":\"/sdcard/a.txt\",\"find\":\"1\",\"repl\":\"2\"}", 2);
        add(arr, "fix.setKV", "按 key 改值（json/k=v/xml 三种写法）", "{\"path\":\"/sdcard/a.json\",\"key\":\"quality\",\"value\":\"3\"}", 2);
        add(arr, "auth.status", "三条授权通道（Shizuku/Dhizuku/root）加无障碍的整体状态与优先通道", "{}", 0);
        add(arr, "auth.ask", "按顺序申请：Shizuku → Dhizuku → root，哪条能弹就弹哪条", "{}", 1);
        add(arr, "root.status", "root 授权状态", "{}", 0);
        add(arr, "root.ask", "跑一次 su，弹 root 管理器授权框，点允许即生效", "{}", 1);
        add(arr, "root.exec", "用 root 身份执行 shell 命令", "{\"cmd\":\"id\"}", 2);
        add(arr, "pack.import", "导入一个脚本集 zip（里面可以有多个集，一次全装，init 自动跑）；path 是手机上的 zip 路径", "{\"path\":\"/sdcard/Download/合集.zip\"}", 2);
        add(arr, "pack.export", "把脚本集导出成一个合集 zip；给 ids 只导这几个，不给导全部", "{\"ids\":[\"demo\"],\"name\":\"合集\"}", 2);
        add(arr, "pack.init", "跑某个脚本集的初始化脚本（init.lua）", "{\"id\":\"demo\"}", 1);
        JSONObject o = new JSONObject();
        try {
            o.put("tools", order(arr));
            o.put("count", arr.length());
            o.put("note", "顺序是 help → web 网页 → 其它。清单可能被客户端截断，缺什么先 help 看板块，再 help 方法名看参数");
            TCACHE = o;
        } catch (Throwable t) {
        }
        return o;
    }

    static JSONArray order(JSONArray arr) {
        JSONArray out = new JSONArray();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject t = arr.optJSONObject(i);
            if (t != null && "help".equals(t.optString("name"))) {
                out.put(t);
            }
        }
        for (int i = 0; i < arr.length(); i++) {
            JSONObject t = arr.optJSONObject(i);
            if (t != null && t.optString("name").startsWith("web.")) {
                out.put(t);
            }
        }
        for (int i = 0; i < arr.length(); i++) {
            JSONObject t = arr.optJSONObject(i);
            if (t == null) {
                continue;
            }
            String nm = t.optString("name");
            if ("help".equals(nm) || nm.startsWith("web.")) {
                continue;
            }
            out.put(t);
        }
        return out;
    }

    static String norm(String s) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; s != null && i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '.' || ch == '_' || ch == '-' || ch == ' ' || ch == '/' || ch == '\t') {
                continue;
            }
            b.append(Character.toLowerCase(ch));
        }
        return b.toString();
    }

    public static synchronized java.util.ArrayList<String> names() {
        if (NAMES != null) {
            return NAMES;
        }
        java.util.ArrayList<String> out = new java.util.ArrayList<String>();
        JSONArray arr = tools().optJSONArray("tools");
        for (int i = 0; arr != null && i < arr.length(); i++) {
            JSONObject t = arr.optJSONObject(i);
            if (t != null) {
                out.add(t.optString("name", ""));
            }
        }
        NAMES = out;
        return out;
    }

    public static String resolveName(String m) {
        if (m == null) {
            return null;
        }
        String t = m.trim();
        if (t.length() == 0) {
            return null;
        }
        java.util.ArrayList<String> ns = names();
        for (int i = 0; i < ns.size(); i++) {
            if (ns.get(i).equals(t)) {
                return t;
            }
        }
        String n = norm(t);
        String hit = null;
        int c = 0;
        for (int i = 0; i < ns.size(); i++) {
            if (norm(ns.get(i)).equals(n)) {
                hit = ns.get(i);
                c++;
            }
        }
        if (c == 1) {
            return hit;
        }
        if (t.indexOf('.') < 0) {
            hit = null;
            c = 0;
            for (int i = 0; i < ns.size(); i++) {
                String x = ns.get(i);
                int d = x.lastIndexOf('.');
                if (d > 0 && x.substring(d + 1).equalsIgnoreCase(t)) {
                    hit = x;
                    c++;
                }
            }
            if (c == 1) {
                return hit;
            }
        }
        return null;
    }

    public static String suggest(String m) {
        StringBuilder b = new StringBuilder();
        try {
            String n = norm(m);
            java.util.ArrayList<String> ns = names();
            int c = 0;
            for (int pass = 0; pass < 2 && c < 3; pass++) {
                for (int i = 0; i < ns.size() && c < 3; i++) {
                    String x = ns.get(i);
                    String xn = norm(x);
                    boolean ok = pass == 0 ? (xn.indexOf(n) >= 0 || n.indexOf(xn) >= 0)
                            : (x.length() > 0 && n.length() > 0 && x.charAt(0) == n.charAt(0));
                    if (!ok || n.length() == 0) {
                        continue;
                    }
                    if (b.length() > 0) {
                        b.append("、");
                    }
                    b.append(x);
                    c++;
                }
            }
        } catch (Throwable t) {
        }
        return b.toString();
    }

    static String hintOf(String msg) {
        if (msg == null) {
            return "";
        }
        if (msg.indexOf("没有可用的网页视图") >= 0) {
            return "网页能力是齐的，这一步只是没选中 WebView。先把目标网页打开、等它加载完，再调 web.status 看 has=1；之后 web.sel 看结构、web.nums 看数字、web.deep/web.key/web.val 找数值路径、web.pathSet 改数值。";
        }
        if (msg.indexOf("还没注入数据台") >= 0) {
            return "页面里还没有数据台脚本：已经自动重装过一次还不行，就 web.views 看这个进程抓到几个网页、换一个（web.attach i），或者 web.reload 刷新页面后自动会重装。全程不用用户动手。";
        }
        if (msg.indexOf("旧版脚本") >= 0) {
            return "页面里还是旧注入：调 web.inject 强制重装一次就会升到当前版本，不用刷页面。";
        }
        if (msg.indexOf("没找到元素") >= 0) {
            return "先用 web.sel 用同一个 q 看返回的 items，确认选择器命中，再用 n 指定第几个。";
        }
        return "";
    }

    static Object wj(String s) {
        try {
            Object o = new org.json.JSONTokener(s).nextValue();
            if (o instanceof JSONObject) {
                JSONObject j = (JSONObject) o;
                if (!j.optBoolean("ok", true)) {
                    throw new RuntimeException(j.optString("err", "网页侧执行失败"));
                }
                return j;
            }
            return s;
        } catch (RuntimeException e) {
            throw e;
        } catch (Throwable t) {
            JSONObject r = new JSONObject();
            try {
                r.put("raw", s);
            } catch (Throwable t2) {
            }
            return r;
        }
    }

    public static String codeOf(String msg) {
        String m = msg == null ? "" : msg;
        if (m.indexOf("没有这个方法") >= 0 || m.indexOf("不认识") >= 0) {
            return "E_UNKNOWN_METHOD";
        }
        if (m.indexOf("级别") >= 0 || m.indexOf("授权") >= 0 || m.indexOf("L2") >= 0 || m.indexOf("L1") >= 0) {
            return "E_LEVEL";
        }
        if (m.indexOf("没有这个脚本集") >= 0 || m.indexOf("找不到") >= 0 || m.indexOf("未找到") >= 0
                || m.indexOf("不存在") >= 0) {
            return "E_NOT_FOUND";
        }
        if (m.indexOf("参数") >= 0 || m.indexOf("缺少") >= 0 || m.indexOf("格式") >= 0) {
            return "E_ARGS";
        }
        return "E_RUNTIME";
    }

    public static JSONObject schemaOf(String method) {
        if (SCACHE == null) {
            SCACHE = new java.util.HashMap<String, JSONObject>();
        }
        JSONObject cc;
        synchronized (SCACHE) {
            cc = SCACHE.get(method);
        }
        if (cc != null) {
            return cc;
        }
        JSONObject sc = new JSONObject();
        JSONObject props = new JSONObject();
        try {
            JSONArray arr = tools().optJSONArray("tools");
            JSONObject found = null;
            for (int i = 0; arr != null && i < arr.length(); i++) {
                JSONObject t = arr.optJSONObject(i);
                if (t != null && method.equals(t.optString("name"))) {
                    found = t;
                    break;
                }
            }
            sc.put("type", "object");
            if (found != null) {
                JSONObject sm = found.optJSONObject("sample");
                if (sm != null) {
                    java.util.Iterator<String> it = sm.keys();
                    while (it.hasNext()) {
                        String k = it.next();
                        Object v = sm.opt(k);
                        JSONObject pr = new JSONObject();
                        if (v instanceof Boolean) {
                            pr.put("type", "boolean");
                        } else if (v instanceof Integer || v instanceof Long) {
                            pr.put("type", "integer");
                        } else if (v instanceof Number) {
                            pr.put("type", "number");
                        } else if (v instanceof JSONObject) {
                            pr.put("type", "object");
                        } else if (v instanceof JSONArray) {
                            pr.put("type", "array");
                        } else {
                            pr.put("type", "string");
                        }
                        props.put(k, pr);
                    }
                }
            }
            sc.put("properties", props);
            sc.put("required", new JSONArray());
            sc.put("additionalProperties", true);
        } catch (Throwable t) {
        }
        synchronized (SCACHE) {
            if (SCACHE.size() > 64) {
                SCACHE.clear();
            }
            SCACHE.put(method, sc);
        }
        return sc;
    }

    static void add(JSONArray arr, String name, String desc, String sample, int lv) {
        try {
            JSONObject o = new JSONObject();
            o.put("name", name);
            o.put("desc", desc);
            o.put("sample", new JSONObject(sample));
            o.put("level", lv);
            arr.put(o);
        } catch (Throwable t) {
        }
    }

    static final String[][] SYN = {
            {"网页", "web"}, {"页面", "web"}, {"dom", "web"}, {"js", "web"}, {"javascript", "web"}, {"html", "web"},
            {"内存", "mem"}, {"数值", "mem"}, {"搜索", "mem"}, {"修改数值", "mem"}, {"金币", "mem"}, {"血量", "mem"},
            {"点击", "tap"}, {"滑动", "tap"}, {"坐标", "tap"}, {"按键", "tap"}, {"无障碍", "able"}, {"控件", "able"},
            {"脚本", "pack"}, {"脚本集", "pack"}, {"打包", "pack"}, {"apk", "pack"}, {"lua", "pack"},
            {"hook", "hook"}, {"挂", "hook"}, {"函数", "hook"}, {"方法", "hook"},
            {"窗口", "win"}, {"悬浮", "win"}, {"自绘", "win"},
            {"网络", "net"}, {"改包", "net"}, {"抓包", "net"}, {"请求", "net"},
            {"贴图", "res"}, {"模型", "res"}, {"资源", "res"}, {"换图", "res"},
            {"透视", "esp"}, {"自瞄", "aim"}, {"瞄准", "aim"}, {"传感器", "sens"}, {"陀螺", "sens"},
            {"权限", "auth"}, {"shizuku", "shizuku"}, {"dhizuku", "dhizuku"}, {"root", "root"}, {"授权", "auth"},
            {"隐藏", "stealth"}, {"反检测", "stealth"}, {"进程", "proc"}, {"应用", "app"}, {"拉起", "app"},
            {"文件", "fs"}, {"目录", "fs"}, {"日志", "log"}, {"截图", "ocr"}, {"识字", "ocr"}, {"识别文字", "ocr"},
            {"翻译", "tr"}, {"语言", "tr"}, {"作用域", "scope"}, {"配置", "cfg"}, {"球", "ball"}, {"悬浮球", "ball"},
            {"文档", "doc"}, {"修复", "fix"}, {"任务", "task"}, {"模式", "mode"}, {"接口", "mcp"}
    };

    public static JSONArray find(String q) {
        JSONArray out = new JSONArray();
        String qs = q == null ? "" : q.toLowerCase(Locale.US).trim();
        if (qs.length() == 0) {
            return out;
        }
        java.util.HashSet<String> pre = new java.util.HashSet<String>();
        for (int i = 0; i + 1 < SYN.length; i += 2) {
            if (qs.indexOf(SYN[i][0]) >= 0 || SYN[i][0].indexOf(qs) >= 0) {
                pre.add(SYN[i][1]);
            }
        }
        JSONObject t = tools();
        JSONArray arr = t.optJSONArray("tools");
        if (arr == null) {
            return out;
        }
        for (int i = 0; i < arr.length() && out.length() < 24; i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) {
                continue;
            }
            String nm = o.optString("name", "");
            String ds = o.optString("desc", "");
            String pre1 = nm.indexOf('.') > 0 ? nm.substring(0, nm.indexOf('.')) : nm;
            boolean hit = nm.toLowerCase(Locale.US).indexOf(qs) >= 0
                    || ds.toLowerCase(Locale.US).indexOf(qs) >= 0
                    || pre.contains(pre1);
            if (!hit) {
                continue;
            }
            JSONObject r = new JSONObject();
            try {
                r.put("name", nm);
                r.put("desc", ds);
                r.put("sample", o.opt("sample"));
                r.put("level", o.optInt("level", 1));
                out.put(r);
            } catch (Throwable e) {
            }
        }
        return out;
    }

    public static String call(String method, JSONObject p) {
        JSONObject r = new JSONObject();
        String mm = resolveName(method);
        try {
            if (mm == null) {
                throw new RuntimeException("没有这个方法：" + method + "（相近的有：" + suggest(method) + "；完整清单见 GET /methods）");
            }
            Object data = run(mm, p);
            r.put("ok", true);
            r.put("method", mm);
            if (data instanceof JSONObject) {
                r.put("data", (JSONObject) data);
            } else if (data instanceof JSONArray) {
                r.put("data", (JSONArray) data);
            } else {
                r.put("data", data);
            }
        } catch (Throwable t) {
            String msg = t.getMessage() == null ? t.toString() : t.getMessage();
            try {
                r.put("ok", false);
                r.put("method", method);
                r.put("error", msg);
                r.put("err", msg);
                r.put("code", codeOf(msg));
                String hint = hintOf(msg);
                if (hint.length() > 0) {
                    r.put("hint", hint);
                }
            } catch (Throwable t2) {
            }
        }
        return r.toString();
    }

    static Object run(String m, JSONObject p) throws Throwable {
        if (!"web.peers".equals(m) && p != null) {
            int tp = p.optInt("pid", -1);
            if (tp > 0 && tp != android.os.Process.myPid()) {
                String rr = Peers.call(tp, m, p);
                if (rr == null) {
                    throw new RuntimeException("进程 " + tp + " 没有回话：可能已退出，或者那个进程里没起服务。用 web.peers 看还活着的有哪些");
                }
                JSONObject oj = new JSONObject(rr);
                if (!oj.optBoolean("ok", true)) {
                    throw new RuntimeException(oj.optString("error", oj.optString("err", "对端执行失败")));
                }
                if (oj.has("data")) {
                    return oj.opt("data");
                }
                return oj;
            }
        }
        if ("ai.chat".equals(m)) {
            String q = p == null ? "" : p.optString("prompt", "");
            String r = Ai.chat(q);
            if (r.startsWith("ERR:")) {
                throw new RuntimeException(r.substring(4));
            }
            return r;
        }
        if ("ai.agent".equals(m)) {
            String q = p == null ? "" : p.optString("prompt", "");
            String r = Agent.chatSync(q);
            if (r.startsWith("ERR:")) {
                throw new RuntimeException(r.substring(4));
            }
            return r;
        }
        if ("sys.ping".equals(m)) {
            return "pong";
        }
        if ("help".equals(m)) {
            return Help.route(p);
        }
        if ("sys.info".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("pkg", Res.ctx() == null ? "?" : Res.ctx().getPackageName());
            o.put("ver", Bridge.ver());
            o.put("pid", android.os.Process.myPid());
            o.put("level", Bridge.level);
            o.put("port", Bridge.port());
            o.put("lan", Bridge.lan);
            o.put("memChan", Mem.chan);
            o.put("type", Mem.type);
            o.put("typeAll", Mem.typeAll);
            o.put("results", Mem.addr.size());
            String[] eng = Mem.engine();
            o.put("engine", eng[0]);
            o.put("engineTip", eng[1]);
            o.put("scriptRunning", Vm.running);
            o.put("dir", Cfg.DIR == null ? "" : Cfg.DIR.getAbsolutePath());
            o.put("mode", Mode.get(Res.ctx()));
            o.put("modeName", Mode.name(Res.ctx()));
            o.put("modeWhy", Mode.why(Res.ctx()));
            o.put("capMem", Mode.cap(Res.ctx(), "mem"));
            o.put("capHook", Mode.cap(Res.ctx(), "hook"));
            o.put("capFs", Mode.cap(Res.ctx(), "fs"));
            o.put("capRoot", Mode.cap(Res.ctx(), "root"));
            o.put("routeMem", Mode.route(Res.ctx(), "mem"));
            o.put("routeHook", Mode.route(Res.ctx(), "hook"));
            o.put("stealthOn", Stealth.on);
            o.put("stealthHow", Stealth.how);
            o.put("sysLayer", Sys.isOn());
            o.put("tapOk", Tap.okCount);
            o.put("tapFail", Tap.failCount);
            o.put("tapChan", Tap.chan);
            o.put("aimOn", Sens.aimOn);
            o.put("aimK", Sens.aimK);
            o.put("aimHits", Sens.aimHits);
            o.put("smiOn", Smi.on);
            o.put("smiMul", Smi.mul);
            o.put("smiAdd", Smi.add);
            return o;
        }
        if ("mem.setType".equals(m)) {
            int t = p.optInt("type", 4);
            Mem.type = t;
            Mem.typeAll = p.optBoolean("all", false);
            JSONObject o = new JSONObject();
            o.put("type", Mem.type);
            o.put("all", Mem.typeAll);
            return o;
        }
        if ("mem.search".equals(m)) {
            int t = p.has("type") ? p.optInt("type", Mem.type) : Mem.type;
            boolean all = p.optBoolean("all", false);
            if (p.has("type")) {
                Mem.type = t;
            }
            Mem.typeAll = all;
            double v = p.optDouble("value", 0);
            Mem.start(Mem.typeAll ? t : t, v, 0, 0, false);
            waitMem(120000);
            JSONObject o = new JSONObject();
            o.put("count", Mem.addr.size());
            o.put("type", Mem.type);
            o.put("all", Mem.typeAll);
            o.put("state", Mem.state);
            o.put("note", Mem.note);
            return o;
        }
        if ("mem.searchRange".equals(m)) {
            int t = p.optInt("type", Mem.type);
            Mem.type = t;
            Mem.start(t, p.optDouble("lo", 0), p.optDouble("hi", 0), 1, false);
            waitMem(120000);
            JSONObject o = new JSONObject();
            o.put("count", Mem.addr.size());
            o.put("state", Mem.state);
            return o;
        }
        if ("mem.refine".equals(m)) {
            String op = p.optString("op", "eq");
            int md = 0;
            if ("range".equals(op)) {
                md = 1;
            } else if ("inc".equals(op)) {
                md = 2;
            } else if ("dec".equals(op)) {
                md = 3;
            } else if ("same".equals(op)) {
                md = 4;
            } else if ("changed".equals(op)) {
                md = 5;
            }
            Mem.start(Mem.type, p.optDouble("value", 0), p.optDouble("value2", 0), md, true);
            waitMem(120000);
            JSONObject o = new JSONObject();
            o.put("count", Mem.addr.size());
            o.put("state", Mem.state);
            return o;
        }
        if ("mem.count".equals(m)) {
            return Double.valueOf(Mem.addr.size());
        }
        if ("mem.list".equals(m)) {
            int from = p.optInt("from", 0);
            int cnt = p.optInt("count", 20);
            if (from < 0) {
                from = 0;
            }
            if (cnt < 1) {
                cnt = 1;
            }
            if (cnt > 200) {
                cnt = 200;
            }
            JSONArray arr = new JSONArray();
            int n = Mem.addr.size();
            for (int i = from; i < n && i < from + cnt; i++) {
                JSONObject o = new JSONObject();
                long a = Mem.addr.get(i).longValue();
                int t = Mem.typeAt(i);
                o.put("i", i);
                o.put("addr", Long.toHexString(a));
                o.put("type", t);
                o.put("typeName", Mem.name(t));
                o.put("value", Mem.peek(a, t));
                o.put("frozen", Mem.isFrozen(a));
                arr.put(o);
            }
            JSONObject wrap = new JSONObject();
            wrap.put("total", n);
            wrap.put("items", arr);
            return wrap;
        }
        if ("mem.read".equals(m)) {
            long a = addr(p.optString("addr", "0"));
            int t = p.optInt("type", Mem.type);
            JSONObject o = new JSONObject();
            o.put("addr", Long.toHexString(a));
            o.put("type", t);
            o.put("value", Mem.peek(a, t));
            return o;
        }
        if ("mem.write".equals(m)) {
            long a = addr(p.optString("addr", "0"));
            int t = p.optInt("type", Mem.type);
            double v = p.optDouble("value", 0);
            boolean ok = Mem.writeSafe(a, t, v);
            JSONObject o = new JSONObject();
            o.put("ok", ok);
            o.put("now", Mem.peek(a, t));
            return o;
        }
        if ("mem.freeze".equals(m)) {
            long a = addr(p.optString("addr", "0"));
            int t = p.optInt("type", Mem.type);
            double v = p.has("value") ? p.optDouble("value", 0) : Mem.peek(a, t);
            Mem.freeze(a, t, v);
            JSONObject o = new JSONObject();
            o.put("frozen", Mem.frozenCount());
            return o;
        }
        if ("mem.unfreeze".equals(m)) {
            long a = addr(p.optString("addr", "0"));
            Mem.unfreeze(a);
            JSONObject o = new JSONObject();
            o.put("frozen", Mem.frozenCount());
            return o;
        }
        if ("mem.hex".equals(m)) {
            long a = addr(p.optString("addr", "0"));
            int rows = p.optInt("rows", 8);
            if (rows < 1) {
                rows = 1;
            }
            if (rows > 64) {
                rows = 64;
            }
            return Mem.hexDump(a, rows);
        }
        if ("mem.engine".equals(m)) {
            String[] e = Mem.engine();
            JSONObject o = new JSONObject();
            o.put("name", e[0]);
            o.put("tip", e[1]);
            return o;
        }
        if ("script.fn".equals(m)) {
            String q = p.optString("q", "");
            String all = com.tyxy.ga.Vm.help();
            JSONObject o = new JSONObject();
            if (q == null || q.length() == 0) {
                o.put("text", all);
            } else {
                String[] ls = all.split("\n");
                StringBuilder b = new StringBuilder();
                for (int i = 0; i < ls.length; i++) {
                    if (ls[i].indexOf(q) >= 0) {
                        b.append(ls[i]).append('\n');
                    }
                }
                o.put("text", b.length() == 0 ? ("没有包含「" + q + "」的函数，去掉 q 参数可以看全部") : b.toString());
            }
            o.put("more", "返回值直接用；点、改内存、开开关都在这张表里");
            return o;
        }
        if ("script.run".equals(m)) {
            String code = p.optString("code", "");
            if (code.length() == 0) {
                throw new RuntimeException("脚本是空的");
            }
            if (Vm.running) {
                throw new RuntimeException("上一个脚本还在跑");
            }
            Vm.run(code, Panel.act());
            JSONObject o = new JSONObject();
            o.put("started", true);
            return o;
        }
        if ("script.stop".equals(m)) {
            Vm.stop = true;
            JSONObject o = new JSONObject();
            o.put("stopping", true);
            return o;
        }
        if ("script.log".equals(m)) {
            return Vm.log();
        }
        if ("file.ls".equals(m)) {
            File d = resolve(p.optString("path", ""));
            if (!d.exists()) {
                throw new RuntimeException("不存在：" + d.getName());
            }
            if (!d.isDirectory()) {
                throw new RuntimeException("不是目录");
            }
            File[] fs = d.listFiles();
            JSONArray arr = new JSONArray();
            if (fs != null) {
                for (int i = 0; i < fs.length; i++) {
                    JSONObject o = new JSONObject();
                    o.put("name", fs[i].getName());
                    o.put("dir", fs[i].isDirectory());
                    o.put("size", fs[i].length());
                    o.put("mtime", fs[i].lastModified());
                    arr.put(o);
                }
            }
            JSONObject wrap = new JSONObject();
            wrap.put("path", d.getAbsolutePath());
            wrap.put("items", arr);
            return wrap;
        }
        if ("file.read".equals(m)) {
            File f = resolve(p.optString("path", ""));
            if (!f.isFile()) {
                throw new RuntimeException("不是文件");
            }
            long sz = f.length();
            if (sz > 262144L) {
                throw new RuntimeException("文件太大（" + sz + "），只给读 256KB 以内的文本");
            }
            byte[] b = new byte[(int) sz];
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            int rd = 0;
            while (rd < b.length) {
                int k = in.read(b, rd, b.length - rd);
                if (k <= 0) {
                    break;
                }
                rd += k;
            }
            in.close();
            JSONObject o = new JSONObject();
            o.put("path", f.getName());
            o.put("size", sz);
            o.put("text", new String(b, 0, rd, "UTF-8"));
            return o;
        }
        if ("file.write".equals(m)) {
            File f = resolve(p.optString("path", ""));
            String data = p.optString("data", "");
            File p0 = f.getParentFile();
            if (p0 != null && !p0.exists()) {
                p0.mkdirs();
            }
            java.io.OutputStreamWriter w = new java.io.OutputStreamWriter(new java.io.FileOutputStream(f), "UTF-8");
            w.write(data);
            w.flush();
            w.close();
            JSONObject o = new JSONObject();
            o.put("path", f.getName());
            o.put("size", f.length());
            return o;
        }
        if ("file.rm".equals(m)) {
            File f = resolve(p.optString("path", ""));
            if (f.getAbsolutePath().equals(Cfg.DIR.getAbsolutePath())) {
                throw new RuntimeException("不能删数据根目录");
            }
            boolean ok = f.delete();
            JSONObject o = new JSONObject();
            o.put("ok", ok);
            return o;
        }
        if ("file.stat".equals(m)) {
            File f = resolve(p.optString("path", ""));
            JSONObject o = new JSONObject();
            o.put("exists", f.exists());
            o.put("dir", f.isDirectory());
            o.put("size", f.length());
            o.put("mtime", f.lastModified());
            return o;
        }
        if ("cfg.get".equals(m)) {
            String k = p.optString("key", "");
            JSONObject o = new JSONObject();
            o.put("key", k);
            o.put("value", Cfg.get(k, ""));
            return o;
        }
        if ("cfg.set".equals(m)) {
            String k = p.optString("key", "");
            String v = p.optString("value", "");
            Cfg.put(k, v);
            JSONObject o = new JSONObject();
            o.put("key", k);
            o.put("value", Cfg.get(k, ""));
            return o;
        }
        if ("log.tail".equals(m)) {
            int n = p.optInt("n", 60);
            if (n < 1) {
                n = 1;
            }
            if (n > 400) {
                n = 400;
            }
            String all = Rec.dump();
            String[] ls = all.split("\n");
            int st = ls.length > n ? ls.length - n : 0;
            StringBuilder sb = new StringBuilder();
            for (int i = st; i < ls.length; i++) {
                sb.append(ls[i]).append('\n');
            }
            return sb.toString();
        }
        if ("log.clear".equals(m)) {
            if (p.has("keep")) {
                return Diag2.clearOld(p.optInt("keep", 5));
            }
            Rec.clear();
            return "cleared";
        }
        if ("ui.toast".equals(m)) {
            Panel.toast(p.optString("msg", ""));
            return "ok";
        }
        if ("ball.svc".equals(m)) {
            boolean on = p.optBoolean("on", true);
            Context bc = Res.ctx();
            android.content.Intent i = new android.content.Intent(bc, BallSvc.class);
            try {
                if (on) {
                    bc.startService(i);
                } else {
                    bc.stopService(i);
                }
                return on ? "已开" : "已关";
            } catch (Throwable t) {
                return "失败：" + t;
            }
        }
        if ("ball.state".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("svc", BallSvc.on);
            o.put("overlay", Perm.overlay(Res.ctx()));
            o.put("attached", Panel.act() != null);
            o.put("hidden", Seed.hidden());
            return o;
        }
        if ("ball.why".equals(m)) {
            return Panel.ballWhy(Res.ctx());
        }
        if ("ball.reset".equals(m)) {
            Panel.resetBall();
            return "已重置";
        }
        if ("ball.mode".equals(m)) {
            String v = p.optString("v", "");
            if (!"sys".equals(v) && !"window".equals(v) && !"auto".equals(v)) {
                return "要 auto / sys / window";
            }
            Cfg.put("sysmode", v);
            return "球方式：" + v + "（重开目标应用生效）";
        }
        if ("mode.info".equals(m)) {
            JSONObject o = new JSONObject();
            Context mc = Res.ctx();
            o.put("mode", Mode.get(mc));
            o.put("name", Mode.name(mc));
            o.put("sub", Mode.sub(mc));
            o.put("why", Mode.why(mc));
            o.put("mem", Mode.cap(mc, "mem"));
            o.put("hook", Mode.cap(mc, "hook"));
            o.put("fs", Mode.cap(mc, "fs"));
            o.put("shell", Mode.cap(mc, "shell"));
            o.put("root", Mode.cap(mc, "root"));
            return o;
        }
        if ("inj.list".equals(m)) {
            JSONArray arr = new JSONArray();
            for (int i = 0; i < Inj.KEYS.length; i++) {
                JSONObject o = new JSONObject();
                o.put("key", Inj.KEYS[i]);
                o.put("name", Inj.NAMES[i]);
                o.put("on", Inj.on(Inj.KEYS[i]));
                arr.put(o);
            }
            JSONObject wrap = new JSONObject();
            wrap.put("scope", Inj.scope());
            wrap.put("mounted", Inj.mounted);
            wrap.put("items", arr);
            return wrap;
        }
        if ("inj.set".equals(m)) {
            String k = p.optString("key", "");
            boolean b = p.optBoolean("on", false);
            Inj.set(k, b);
            JSONObject o = new JSONObject();
            o.put("key", k);
            o.put("on", Inj.on(k));
            o.put("mounted", Inj.mounted);
            return o;
        }
        if ("app.list".equals(m)) {
            JSONObject o = new JSONObject();
            JSONArray a = Apps.list(p.optBoolean("sys", false), p.optString("q", ""));
            o.put("count", a.length());
            o.put("apps", a);
            o.put("tip", "要改的应用不在这个进程里跑不动：先 app.open 把它拉到前台，模块注入过去之后再 sys.info");
            return o;
        }
        if ("app.info".equals(m)) {
            return Apps.info(p.optString("pkg", ""));
        }
        if ("app.open".equals(m)) {
            return Apps.open(p.optString("pkg", ""));
        }
        if ("proc.list".equals(m)) {
            JSONObject o = new JSONObject();
            JSONArray a = Apps.procs();
            o.put("count", a.length());
            o.put("procs", a);
            o.put("note", "没 root 或 Android 高版本上有读不到的进程，这是系统限制，不是失败");
            return o;
        }
        if ("proc.self".equals(m)) {
            return Apps.self();
        }
        if ("web.status".equals(m)) {
            JSONObject o = new JSONObject();
            try {
                o = new JSONObject(WebApi.call("ping", p == null ? new JSONObject() : p));
            } catch (Throwable t) {
                o.put("ok", false);
                o.put("err", t.getMessage() == null ? String.valueOf(t) : t.getMessage());
            }
            try {
                o.put("views", new JSONObject(WebApi.views()).optInt("count", 0));
                o.put("hint", "has=1 就是装好了，可以 web.nums / web.deep / web.pathSet 改数值；has=0 说明脚本没装上，用 web.inject 强制重装或 web.views 换个网页");
            } catch (Throwable t2) {
            }
            return o;
        }
        if ("web.peers".equals(m)) {
            JSONArray arr = new JSONArray();
            java.util.ArrayList<JSONObject> ls = Peers.list();
            for (int i = 0; i < ls.size(); i++) {
                JSONObject o = ls.get(i);
                try {
                    o.put("url", "http://127.0.0.1:" + o.optInt("port", 0) + "/call");
                    arr.put(o);
                } catch (Throwable t) {
                }
            }
            JSONObject o = new JSONObject();
            o.put("count", arr.length());
            o.put("selfPid", android.os.Process.myPid());
            o.put("items", arr);
            o.put("hint", "同一个包在多个进程里各起了一份服务，这里全列出来。要给某个进程下命令就在参数里加 pid；它自己会转过去，返回的也是那边真实结果。web 字段是那个进程抓到的 WebView 数量");
            return o;
        }
        if ("web.views".equals(m)) {
            return new JSONObject(WebApi.views());
        }
        if ("web.inject".equals(m)) {
            return new JSONObject(WebApi.forceInject(p));
        }
        if ("web.attach".equals(m)) {
            return new JSONObject(WebApi.attach(p));
        }
        if ("web.nums".equals(m) || "web.dom".equals(m) || "web.text".equals(m) || "web.store".equals(m)
                || "web.global".equals(m) || "web.scan".equals(m)) {
            String op = m.substring(4);
            return wj(WebApi.call(op, p));
        }
        if ("web.find".equals(m)) {
            return wj(WebApi.call("find", p));
        }
        if ("web.get".equals(m)) {
            return wj(WebApi.call("get", p));
        }
        if ("web.set".equals(m)) {
            return wj(WebApi.call("set", p));
        }
        if ("web.deep".equals(m) || "web.key".equals(m) || "web.val".equals(m)
                || "web.path".equals(m) || "web.pathSet".equals(m)) {
            return wj(WebApi.call(m.substring(4), p));
        }
        if ("web.setByLabel".equals(m)) {
            JSONObject q = new JSONObject();
            try {
                q.put("q", p.optString("q", ""));
                q.put("v", p.opt("v"));
                q.put("lock", p.optBoolean("lock", false));
                q.put("op", p.optString("op", "set"));
                q.put("refresh", p.optBoolean("refresh", true));
            } catch (Throwable t) {
            }
            return wj(WebApi.call("set", q));
        }
        if ("web.lock".equals(m) || "web.unlock".equals(m)) {
            return wj(WebApi.call(m.substring(4), p));
        }
        if ("web.frozen".equals(m)) {
            return wj(WebApi.call("frozen", p));
        }
        if ("web.net".equals(m)) {
            return wj(WebApi.call("net", p));
        }
        if ("web.diag".equals(m)) {
            return wj(WebApi.call("diag", p));
        }
        if (m.startsWith("web.") && !"web.status".equals(m) && !"web.setByLabel".equals(m)) {
            String op = m.substring(4);
            if (!WebApi.okOp(op)) {
                throw new RuntimeException("网页侧没有这个动作：" + op + "（模块版本可能旧了，装最新模块再试）");
            }
            return wj(WebApi.call(op, p));
        }
        if ("task.list".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("core", Tasks.coreState());
            o.put("summary", Tasks.summary());
            o.put("scanLeft", Tasks.scanLeft());
            return o;
        }
        if ("pack.list".equals(m)) {
            Pack.load();
            JSONArray arr = new JSONArray();
            for (int i = 0; i < Pack.LIST.size(); i++) {
                Pack.P pp = Pack.LIST.get(i);
                JSONObject o = new JSONObject();
                o.put("id", pp.id);
                o.put("name", pp.name);
                o.put("ver", pp.ver);
                o.put("author", pp.author);
                o.put("desc", pp.desc);
                o.put("on", "1".equals(Cfg.get("pack_on_" + pp.id, "0")));
                o.put("ok", pp.ok);
                o.put("err", pp.err);
                o.put("dir", pp.dir.getAbsolutePath());
                arr.put(o);
            }
            JSONObject wrap = new JSONObject();
            wrap.put("root", Pack.root().getAbsolutePath());
            wrap.put("items", arr);
            return wrap;
        }
        if ("pack.info".equals(m)) {
            String id = p.optString("id", "");
            JSONObject o = new JSONObject();
            o.put("text", Pack.info(id));
            return o;
        }
        if ("pack.files".equals(m)) {
            String id = p.optString("id", "");
            JSONObject o = new JSONObject();
            o.put("text", Pack.listFiles(id));
            return o;
        }
        if ("pack.read".equals(m)) {
            String id = p.optString("id", "");
            String rel = p.optString("path", "");
            String dir = Pack.dirOf(id);
            if (dir.length() == 0) {
                throw new RuntimeException("没有这个脚本集：" + id);
            }
            File f = new File(dir, rel);
            String cp = f.getCanonicalPath();
            String dp = new File(dir).getCanonicalPath();
            if (!cp.startsWith(dp + File.separator)) {
                throw new RuntimeException("越界：只能读这个脚本集里的文件");
            }
            if (!f.isFile()) {
                throw new RuntimeException("不是文件：" + rel);
            }
            JSONObject o = new JSONObject();
            o.put("path", rel);
            o.put("size", f.length());
            o.put("text", Pack.readText(f));
            return o;
        }
        if ("pack.write".equals(m)) {
            String id = p.optString("id", "");
            String rel = p.optString("path", "");
            String dir = Pack.dirOf(id);
            if (dir.length() == 0) {
                throw new RuntimeException("没有这个脚本集：" + id);
            }
            File f = new File(dir, rel);
            String cp = f.getCanonicalPath();
            String dp = new File(dir).getCanonicalPath();
            if (!cp.startsWith(dp + File.separator)) {
                throw new RuntimeException("越界：只能写这个脚本集里的文件");
            }
            Pack.writeFile(cp, p.optString("data", ""));
            JSONObject o = new JSONObject();
            o.put("path", rel);
            o.put("size", f.length());
            return o;
        }
        if ("pack.run".equals(m)) {
            String id = p.optString("id", "");
            String sc = p.optString("script", "");
            JSONObject o = new JSONObject();
            o.put("result", Pack.run(id, sc));
            return o;
        }
        if ("pack.enable".equals(m)) {
            String id = p.optString("id", "");
            Pack.P pp = Pack.byId(id);
            if (pp == null) {
                throw new RuntimeException("没有这个脚本集：" + id);
            }
            boolean b = p.optBoolean("on", true);
            Cfg.put("pack_on_" + pp.id, b ? "1" : "0");
            if (b) {
                Pack.boot(pp.id);
            }
            JSONObject o = new JSONObject();
            o.put("id", pp.id);
            o.put("on", b);
            return o;
        }
        if ("pack.new".equals(m)) {
            String id = p.optString("id", "");
            String made = Pack.newShell(id);
            if (made.length() == 0) {
                throw new RuntimeException("建不出来");
            }
            JSONObject o = new JSONObject();
            o.put("id", made);
            o.put("dir", Pack.dirOf(made));
            return o;
        }
        if ("pack.check".equals(m)) {
            String id = p.optString("id", "");
            String nm = p.optString("name", "x");
            String pk = p.optString("pkg", "");
            java.util.ArrayList<String[]> rs = Packer.check(id, nm, pk);
            JSONArray ja = new JSONArray();
            boolean all = true;
            for (int i = 0; i < rs.size(); i++) {
                JSONObject e = new JSONObject();
                e.put("item", rs.get(i)[0]);
                e.put("ok", "OK".equals(rs.get(i)[1]));
                e.put("detail", rs.get(i)[2]);
                if (!"OK".equals(rs.get(i)[1])) {
                    all = false;
                }
                ja.put(e);
            }
            JSONObject o = new JSONObject();
            o.put("ok", all);
            o.put("items", ja);
            return o;
        }
        if ("pack.stop".equals(m)) {
            Pack.stop(p.optString("id", ""));
            return "ok";
        }
        if ("log.export".equals(m)) {
            String f = Rec.save(p.optInt("n", 2000));
            JSONObject o = new JSONObject();
            o.put("ok", f.startsWith("/"));
            o.put("path", f);
            return o;
        }
        if ("pack.delete".equals(m)) {
            String id = p.optString("id", "");
            boolean b = Pack.delete(id);
            JSONObject o = new JSONObject();
            o.put("deleted", b);
            return o;
        }
        if ("win.create".equals(m)) {
            int id = Win.create(p.optString("title", "窗口"), p.optInt("w", 240));
            JSONObject o = new JSONObject();
            o.put("id", id);
            return o;
        }
        if ("win.text".equals(m)) {
            Win.text(p.optInt("id", 0), p.optString("text", ""));
            return "ok";
        }
        if ("win.btn".equals(m)) {
            Win.btn(p.optInt("id", 0), p.optString("label", "按钮"), p.optString("code", ""));
            return "ok";
        }
        if ("win.slider".equals(m)) {
            Win.slider(p.optInt("id", 0), p.optString("label", "值"), p.optDouble("min", 0), p.optDouble("max", 100), p.optDouble("value", 0), p.optString("code", ""));
            return "ok";
        }
        if ("win.switch".equals(m)) {
            Win.sw(p.optInt("id", 0), p.optString("label", "开关"), p.optBoolean("on", false), p.optString("code", ""));
            return "ok";
        }
        if ("win.show".equals(m)) {
            Win.show(p.optInt("id", 0));
            return "ok";
        }
        if ("win.hide".equals(m)) {
            Win.hide(p.optInt("id", 0));
            return "ok";
        }
        if ("win.close".equals(m)) {
            Win.close(p.optInt("id", 0));
            return "ok";
        }
        if ("stealth.status".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("on", Stealth.on);
            o.put("how", Stealth.how);
            o.put("memfd", Stealth.usedMemfd);
            o.put("unlink", Stealth.usedUnlink);
            o.put("text", Stealth.status());
            return o;
        }
        if ("stealth.traces".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("text", Stealth.traces());
            return o;
        }
        if ("stealth.set".equals(m)) {
            boolean b = p.optBoolean("on", true);
            Stealth.setOn(b);
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("on", b);
            o.put("note", "重启模块进程后按新设置加载");
            return o;
        }
        if ("pack.import".equals(m)) {
            String path = p.optString("path", "");
            JSONObject o = new JSONObject();
            if (path.length() == 0) {
                o.put("ok", false);
                o.put("error", "要给 zip 路径");
                return o;
            }
            File zf = new File(path);
            if (!zf.isFile()) {
                o.put("ok", false);
                o.put("error", "找不到这个文件：" + path);
                return o;
            }
            final File fz = zf;
            final String[] res = new String[1];
            final String[] err = new String[1];
            Thread th = new Thread(new Runnable() {
                public void run() {
                    try {
                        res[0] = Pack.importZip(fz);
                    } catch (Throwable t) {
                        err[0] = t.getMessage() == null ? t.toString() : t.getMessage();
                    }
                }
            }, "tyxy-api-import");
            th.setDaemon(true);
            th.start();
            try {
                th.join(20000);
            } catch (Throwable t) {
            }
            if (err[0] != null) {
                o.put("ok", false);
                o.put("error", err[0]);
                return o;
            }
            if (res[0] == null || res[0].length() == 0) {
                o.put("ok", false);
                o.put("error", "zip 里没找到 manifest.json");
                return o;
            }
            int bar = res[0].indexOf('|');
            o.put("ok", true);
            o.put("count", bar > 0 ? res[0].substring(0, bar) : "1");
            o.put("ids", bar > 0 ? res[0].substring(bar + 1) : res[0]);
            return o;
        }
        if ("pack.export".equals(m)) {
            JSONArray ja = p.optJSONArray("ids");
            ArrayList<String> ids = null;
            if (ja != null && ja.length() > 0) {
                ids = new ArrayList<String>();
                for (int i = 0; i < ja.length(); i++) {
                    ids.add(ja.optString(i, ""));
                }
            }
            JSONObject o = new JSONObject();
            String path = "";
            try {
                path = Pack.exportPacks(p.optString("name", ""), ids);
            } catch (Throwable t) {
                o.put("ok", false);
                o.put("error", t.getMessage() == null ? t.toString() : t.getMessage());
                return o;
            }
            if (path.length() == 0) {
                o.put("ok", false);
                o.put("error", "没有可导出的脚本集");
                return o;
            }
            o.put("ok", true);
            o.put("path", path);
            o.put("size", new File(path).length());
            return o;
        }
        if ("pack.init".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("result", Pack.runInit(p.optString("id", "")));
            return o;
        }
        if ("pack.build".equals(m)) {
            String id = p.optString("id", "");
            String nm = p.optString("name", "");
            String pk = p.optString("pkg", "");
            if (nm.length() == 0) {
                nm = id;
            }
            if (pk.length() == 0) {
                pk = Packer.defaultPkg(id);
            }
            final String fid = id;
            final String fname = nm;
            final String fpkg = pk;
            final int fvc = p.optInt("ver", 1);
            final String fvn = p.optString("verName", "1.0");
            final boolean fhide = p.optBoolean("hide", true);
            final String[] out = new String[1];
            final String[] err = new String[1];
            Thread th = new Thread(new Runnable() {
                public void run() {
                    try {
                        out[0] = Packer.build(fid, fname, fpkg, fvc, fvn, null, fhide);
                    } catch (Throwable t) {
                        err[0] = t.getMessage() == null ? t.toString() : t.getMessage();
                    }
                }
            }, "tyxy-api-build");
            th.setDaemon(true);
            th.start();
            th.join(180000);
            if (out[0] == null) {
                throw new RuntimeException("打包失败：" + (err[0] == null ? "超时" : err[0]));
            }
            JSONObject o = new JSONObject();
            o.put("path", out[0]);
            o.put("pkg", fpkg);
            o.put("size", new File(out[0]).length());
            return o;
        }
        if ("ui.theme".equals(m)) {
            if (p.has("index")) {
                Theme.set(p.optInt("index", 0));
            } else if (p.optBoolean("next", false)) {
                Theme.next();
            }
            JSONObject o = new JSONObject();
            o.put("index", Theme.idx);
            o.put("name", Theme.name());
            o.put("names", new JSONArray(java.util.Arrays.asList(Theme.NAMES)));
            return o;
        }
        if ("ui.anim".equals(m)) {
            Theme.setAnim(p.optBoolean("on", true));
            JSONObject o = new JSONObject();
            o.put("anim", Theme.anim);
            return o;
        }
        if ("ui.workLevel".equals(m)) {
            if (p.has("index")) {
                Work.setLevel(p.optInt("index", 1));
            }
            JSONObject o = new JSONObject();
            o.put("level", Work.levelName());
            o.put("core", Work.CORE);
            o.put("busy", Work.busy());
            o.put("queued", Work.queued());
            return o;
        }
        if ("ui.memLevel".equals(m)) {
            if (p.has("index")) {
                Mem.setLevel(p.optInt("index", 1));
            }
            JSONObject o = new JSONObject();
            o.put("level", Mem.levelName());
            o.put("blockKb", Mem.blockKb());
            o.put("resMax", Mem.resMax());
            return o;
        }
        if ("ui.state".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("open", Panel.open);
            o.put("tab", Panel.tab);
            o.put("theme", Theme.idx);
            o.put("themeName", Theme.name());
            o.put("anim", Theme.anim);
            o.put("work", Work.levelName());
            o.put("mem", Mem.levelName());
            o.put("sysOn", Overlay.on);
            o.put("ball", Ball.on);
            o.put("tick", WebKit.lastTick);
            o.put("web", WebKit.count());
            return o;
        }
        if ("ui.tab".equals(m)) {
            int ti = p.optInt("tab", 0);
            if (ti < 0) {
                ti = 0;
            }
            if (ti > 7) {
                ti = 7;
            }
            Panel.tab = ti;
            Panel.show();
            try {
                Work.ui(new Runnable() {
                    public void run() {
                        try {
                            Panel.render();
                        } catch (Throwable t) {
                        }
                    }
                });
            } catch (Throwable t) {
            }
            JSONObject o = new JSONObject();
            o.put("open", Panel.open);
            o.put("tab", Panel.tab);
            return o;
        }
        if ("lock.status".equals(m)) {
            JSONObject o = new JSONObject();
            String hp = Sc.get("lk_p", "");
            String hw = Sc.get("lk_w", "");
            o.put("pwd", hp.length() > 0);
            o.put("wipe", hw.length() > 0);
            o.put("file", Sc.file().getAbsolutePath());
            o.put("hint", hp.length() == 0 ? "还没设密码，容器直接进" : "已设密码，进容器要输");
            return o;
        }
        if ("lock.set".equals(m)) {
            JSONObject o = new JSONObject();
            String pw = p.optString("pwd", "");
            String wp = p.optString("wipe", "");
            if (pw.length() > 0) {
                Sc.put("lk_p", Sc.lkHash(pw, "p"));
            }
            if (wp.length() > 0) {
                Sc.put("lk_w", Sc.lkHash(wp, "w"));
            }
            o.put("pwd", Sc.get("lk_p", "").length() > 0);
            o.put("wipe", Sc.get("lk_w", "").length() > 0);
            o.put("hint", "已写入共用配置，两个容器下次进入生效");
            return o;
        }
        if ("lock.off".equals(m)) {
            JSONObject o = new JSONObject();
            Sc.put("lk_p", "");
            if (p.optBoolean("wipe", false)) {
                Sc.put("lk_w", "");
            }
            o.put("pwd", false);
            o.put("wipe", Sc.get("lk_w", "").length() > 0);
            return o;
        }
        if ("box.cfg".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("text", Sc.all());
            o.put("dir", Sc.dir().getAbsolutePath());
            o.put("scope", Scope.xpState());
            o.put("theme", Sc.get("ac", ""));
            return o;
        }
        if ("box.set".equals(m)) {
            JSONObject o = new JSONObject();
            String k1 = p.optString("key", "");
            if (k1.length() == 0) {
                o.put("ok", false);
                o.put("hint", "key 不能空");
                return o;
            }
            o.put("ok", Sc.put(k1, p.optString("val", "")));
            o.put("key", k1);
            o.put("val", Sc.get(k1, ""));
            return o;
        }
        if ("box.theme".equals(m)) {
            int[] vv = new int[]{0xFF35D6A4, 0xFF4EA8FF, 0xFF9B7BFF, 0xFFFFA23A, 0xFFFF6E9C};
            int[] vv2 = new int[]{0xFF1BA37C, 0xFF2B6FD6, 0xFF6A4BD6, 0xFFD97A18, 0xFFD64A78};
            int ac = p.optInt("ac", 0);
            int ac2 = p.optInt("ac2", 0);
            if (ac == 0) {
                int i = p.optInt("index", 0);
                if (i < 0 || i >= vv.length) {
                    i = 0;
                }
                ac = vv[i];
                ac2 = vv2[i];
            }
            Sc.put("ac", String.valueOf(ac));
            Sc.put("ac2", String.valueOf(ac2));
            JSONObject o = new JSONObject();
            o.put("ac", ac);
            o.put("ac2", ac2);
            o.put("hint", "已写共用主题，容器切回前台即变");
            return o;
        }
        if ("box.launch".equals(m)) {
            JSONObject o = new JSONObject();
            String pkg = p.optString("pkg", "");
            String[] cand = new String[]{"top.niunaijun.blackboxa64", "top.niunaijun.blackboxa32"};
            boolean done = false;
            try {
                android.content.Context c = Res.ctx();
                android.content.Intent it = null;
                for (int i = 0; i < cand.length; i++) {
                    it = c.getPackageManager().getLaunchIntentForPackage(cand[i]);
                    if (it != null) {
                        break;
                    }
                }
                if (it != null) {
                    it.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
                    if (pkg.length() > 0) {
                        it.putExtra("pkg", pkg);
                    }
                    c.startActivity(it);
                    done = true;
                }
            } catch (Throwable t) {
            }
            o.put("ok", done);
            o.put("pkg", pkg);
            if (!done) {
                o.put("hint", "容器没装或没有启动入口");
            }
            return o;
        }
        if ("box.info".equals(m)) {
            JSONObject o = new JSONObject();
            android.content.Context c = Res.ctx();
            String[] cand = new String[]{"top.niunaijun.blackboxa64", "top.niunaijun.blackboxa32"};
            JSONArray arr2 = new JSONArray();
            for (int i = 0; i < cand.length; i++) {
                JSONObject one = new JSONObject();
                one.put("pkg", cand[i]);
                boolean inst = false;
                String ver = "";
                try {
                    android.content.pm.PackageInfo pi = c.getPackageManager().getPackageInfo(cand[i], 0);
                    inst = true;
                    ver = pi.versionName;
                } catch (Throwable t) {
                }
                one.put("installed", inst);
                one.put("ver", ver);
                arr2.put(one);
            }
            o.put("list", arr2);
            o.put("share", Sc.dir().getAbsolutePath());
            return o;
        }
        if ("mod.list".equals(m)) {
            JSONObject o = new JSONObject();
            String[] cand = new String[]{"com.tyxy.ga", "com.tyxy.fx", "com.tyxy.tmod"};
            String[] nm = new String[]{"辅助", "触控特效", "翻译"};
            JSONArray arr2 = new JSONArray();
            android.content.Context c = Res.ctx();
            for (int i = 0; i < cand.length; i++) {
                JSONObject one = new JSONObject();
                one.put("pkg", cand[i]);
                one.put("name", nm[i]);
                boolean inst = false;
                String ver = "";
                boolean en = false;
                try {
                    android.content.pm.PackageInfo pi = c.getPackageManager().getPackageInfo(cand[i], 0);
                    inst = true;
                    ver = pi.versionName;
                    android.content.pm.ApplicationInfo ai = pi.applicationInfo;
                    en = ai != null && ai.enabled;
                } catch (Throwable t) {
                }
                one.put("installed", inst);
                one.put("ver", ver);
                one.put("enabled", en);
                arr2.put(one);
            }
            o.put("list", arr2);
            return o;
        }
        if ("mod.open".equals(m)) {
            JSONObject o = new JSONObject();
            String pkg = p.optString("pkg", "com.tyxy.tmod");
            boolean done = false;
            try {
                android.content.Context c = Res.ctx();
                android.content.Intent it = c.getPackageManager().getLaunchIntentForPackage(pkg);
                if (it != null) {
                    it.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
                    c.startActivity(it);
                    done = true;
                }
            } catch (Throwable t) {
            }
            o.put("ok", done);
            o.put("pkg", pkg);
            return o;
        }
        if ("scope.xp".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("state", Scope.xpState());
            o.put("text", Scope.xpDump());
            o.put("file", Scope.xpFile().getAbsolutePath());
            return o;
        }
        if ("scope.xpSet".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("ok", Scope.xpSet(p.optString("pkg", ""), p.optBoolean("on", true)));
            o.put("state", Scope.xpState());
            o.put("text", Scope.xpDump());
            return o;
        }
        if ("scope.xpAll".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("ok", Scope.xpAll(p.optBoolean("on", true)));
            o.put("state", Scope.xpState());
            o.put("text", Scope.xpDump());
            return o;
        }
        if ("diag.full".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("ver", Build.VER);
            o.put("sys", Build.VER);
            o.put("hooks", Matrix.report());
            o.put("conflicts", Matrix.conflicts());
            o.put("scope", Scope.xpState());
            o.put("scopeFile", Scope.xpFile().getAbsolutePath());
            o.put("box", Sc.all());
            o.put("pwd", Sc.get("lk_p", "").length() > 0);
            o.put("port", Bridge.port());
            o.put("methods", tools().optJSONArray("tools").length());
            return o;
        }
        if ("ui.panel".equals(m)) {
            String a = p.optString("act", "toggle");
            if ("open".equals(a)) {
                Panel.show();
            } else if ("close".equals(a)) {
                Panel.close();
            } else if ("toggle".equals(a)) {
                Panel.toggle();
            }
            if (p.has("tab")) {
                Panel.tab = p.optInt("tab", 0);
                try {
                    Work.ui(new Runnable() {
                        public void run() {
                            try {
                                Panel.render();
                            } catch (Throwable t) {
                            }
                        }
                    });
                } catch (Throwable t) {
                }
            }
            JSONObject o = new JSONObject();
            o.put("open", Panel.open);
            o.put("tab", Panel.tab);
            o.put("theme", Theme.idx);
            o.put("themeName", Theme.name());
            return o;
        }
        if ("hook.matrix".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("count", Matrix.count());
            o.put("ok", Matrix.okCount());
            o.put("conflicts", Matrix.conflicts());
            o.put("text", Matrix.report());
            o.put("tips", Matrix.tips());
            return o;
        }
        if ("hook.off".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("result", Matrix.uninstallHint(p.optString("key", "")));
            return o;
        }
        if ("net.hits".equals(m)) {
            JSONObject o = new JSONObject();
            int limit = p == null ? 30 : Math.min(200, Math.max(1, p.optInt("limit", 30)));
            JSONArray arr = new JSONArray();
            for (String line : Net.hitsView(limit, p == null ? "" : p.optString("dir", ""), p == null ? "" : p.optString("q", ""))) {
                arr.put(line);
            }
            o.put("count", arr.length());
            o.put("hits", arr);
            return o;
        }
        if ("net.dns".equals(m)) {
            JSONObject o = new JSONObject();
            JSONArray arr = new JSONArray();
            synchronized (Net.DNS) {
                for (String d : Net.DNS) {
                    arr.put(d);
                }
            }
            o.put("count", arr.length());
            o.put("dns", arr);
            return o;
        }
        if ("net.mark".equals(m)) {
            JSONObject o = new JSONObject();
            String r = Net.markBook(p == null ? "" : p.optString("q", ""));
            if (r.startsWith("ERR:")) {
                throw new RuntimeException(r.substring(4));
            }
            o.put("result", r);
            o.put("book", Net.bookSnapshot());
            return o;
        }
        if ("net.hit".equals(m)) {
            int i = p == null ? 0 : Math.max(0, p.optInt("index", 0));
            JSONObject hit = Net.hitView(i);
            if (!hit.optBoolean("ok", true)) {
                throw new RuntimeException(hit.optString("error", "取不到这条包"));
            }
            return hit;
        }
        if ("net.book.clear".equals(m)) {
            Net.clearBook();
            JSONObject o = new JSONObject();
            o.put("cleared", true);
            return o;
        }
        if ("net.clear".equals(m)) {
            Net.clearLog();
            JSONObject o = new JSONObject();
            o.put("cleared", true);
            return o;
        }
        if ("net.clearRules".equals(m)) {
            Net.clearRules();
            JSONObject o = new JSONObject();
            o.put("cleared", true);
            return o;
        }
        if ("net.rule.list".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("count", Net.ruleCount());
            o.put("text", Net.ruleText());
            o.put("table", Net.ruleListText());
            o.put("help", Net.ruleHelp());
            return o;
        }
        if ("net.rule.apply".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("count", Net.applyRules(p.optString("text", "")));
            return o;
        }
        if ("net.rule.add".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("added", Net.addRule(p.optString("line", "")));
            o.put("count", Net.ruleCount());
            return o;
        }
        if ("net.rule.del".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("deleted", Net.delRule(p.optInt("index", -1)));
            o.put("count", Net.ruleCount());
            return o;
        }
        if ("net.rule.toggle".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("on", Net.toggleRule(p.optInt("index", -1)));
            return o;
        }
        if ("net.rule.test".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("result", Net.testRule(p.optString("hex", ""), p.optBoolean("out", true),
                    p.optString("host", null), p.optInt("port", -1)));
            return o;
        }
        if ("net.rule.reset".equals(m)) {
            Net.resetHits();
            return new JSONObject();
        }
        if ("res.applyDir".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("done", Swap.applyDir(p.optString("dir", ""), p.optString("glob", "*"),
                    p.optString("res", ""), p.optBoolean("deep", true)));
            o.put("total", Swap.count());
            return o;
        }
        if ("res.restore".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("restored", Swap.restoreAll());
            o.put("left", Swap.count());
            return o;
        }
        if ("res.list".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("count", Swap.count());
            o.put("text", Swap.listText());
            o.put("dirHits", Swap.dirHits);
            o.put("restoreHits", Swap.restoreHits);
            return o;
        }
        if ("res.tex.add".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("ok", Swap.addTex(p.optString("name", ""), p.optString("res", "")));
            o.put("text", Swap.texText());
            return o;
        }
        if ("res.tex.list".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("text", Swap.texText());
            o.put("on", Swap.texOn);
            o.put("hits", Swap.texHits);
            return o;
        }
        if ("res.tex.on".equals(m)) {
            Swap.texOn = p.optBoolean("on", true);
            JSONObject o = new JSONObject();
            o.put("on", Swap.texOn);
            return o;
        }
        if ("esp.on".equals(m)) {
            Esp.on(p.optBoolean("on", true));
            JSONObject o = new JSONObject();
            o.put("on", Esp.enabled);
            return o;
        }
        if ("esp.dot".equals(m)) {
            Esp.dot((float) p.optDouble("x"), (float) p.optDouble("y"), p.optInt("color", 0xFF2EE6A8), (float) p.optDouble("r", 0));
            return new JSONObject();
        }
        if ("esp.box".equals(m)) {
            Esp.box((float) p.optDouble("x1"), (float) p.optDouble("y1"), (float) p.optDouble("x2"), (float) p.optDouble("y2"), p.optInt("color", 0xFF2EE6A8), (float) p.optDouble("thick", 0));
            return new JSONObject();
        }
        if ("esp.line".equals(m)) {
            Esp.line((float) p.optDouble("x1"), (float) p.optDouble("y1"), (float) p.optDouble("x2"), (float) p.optDouble("y2"), p.optInt("color", 0xFF2EE6A8), (float) p.optDouble("thick", 0));
            return new JSONObject();
        }
        if ("esp.text".equals(m)) {
            Esp.text((float) p.optDouble("x"), (float) p.optDouble("y"), p.optString("text", ""), p.optInt("color", 0xFFFFFFFF), (float) p.optDouble("size", 0));
            return new JSONObject();
        }
        if ("esp.health".equals(m)) {
            Esp.health((float) p.optDouble("x"), (float) p.optDouble("y"), (float) p.optDouble("w"), (float) p.optDouble("h"), (float) p.optDouble("ratio", 1), p.optInt("color", 0xFF2EE6A8));
            return new JSONObject();
        }
        if ("esp.cross".equals(m)) {
            Esp.cross = p.optBoolean("on", true);
            if (p.has("size")) {
                Esp.crossSize = p.optInt("size", 18);
            }
            Esp.frame();
            return new JSONObject();
        }
        if ("esp.clear".equals(m)) {
            Esp.clear();
            Esp.frame();
            return new JSONObject();
        }
        if ("esp.count".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("count", Esp.count());
            o.put("on", Esp.enabled);
            return o;
        }
        if ("aim.on".equals(m)) {
            if (p.optBoolean("on", true)) {
                Aim.start();
            } else {
                Aim.stop();
            }
            JSONObject o = new JSONObject();
            o.put("on", Aim.on);
            return o;
        }
        if ("aim.at".equals(m)) {
            Aim.target((float) p.optDouble("x"), (float) p.optDouble("y"));
            JSONObject o = new JSONObject();
            o.put("tx", Aim.tx);
            o.put("ty", Aim.ty);
            return o;
        }
        if ("aim.fire".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("fired", Aim.fire());
            return o;
        }
        if ("aim.set".equals(m)) {
            Aim.speed = (float) p.optDouble("speed", Aim.speed);
            Aim.fov = (float) p.optDouble("fov", Aim.fov);
            Aim.jitter = (float) p.optDouble("jitter", Aim.jitter);
            Aim.gapMs = p.optInt("gapMs", Aim.gapMs);
            Aim.steps = p.optInt("steps", Aim.steps);
            JSONObject o = new JSONObject();
            o.put("speed", Aim.speed);
            o.put("fov", Aim.fov);
            o.put("jitter", Aim.jitter);
            return o;
        }
        if ("sens.on".equals(m)) {
            Sens.on = p.optBoolean("on", true);
            if (Sens.on) {
                Sens.install();
            }
            JSONObject o = new JSONObject();
            o.put("on", Sens.on);
            return o;
        }
        if ("sens.set".equals(m)) {
            if (p.has("gyroX")) {
                Sens.gyroX = (float) p.optDouble("gyroX", 0);
            }
            if (p.has("gyroY")) {
                Sens.gyroY = (float) p.optDouble("gyroY", 0);
            }
            if (p.has("gyroZ")) {
                Sens.gyroZ = (float) p.optDouble("gyroZ", 0);
            }
            if (p.has("gyroK")) {
                Sens.gyroK = (float) p.optDouble("gyroK", 1);
            }
            if (p.has("accX")) {
                Sens.accX = (float) p.optDouble("accX", 0);
            }
            if (p.has("accY")) {
                Sens.accY = (float) p.optDouble("accY", 0);
            }
            if (p.has("accZ")) {
                Sens.accZ = (float) p.optDouble("accZ", 0);
            }
            if (p.has("freeze")) {
                Sens.freeze = p.optBoolean("freeze", false);
            }
            if (p.has("reset") && p.optBoolean("reset", false)) {
                Sens.reset();
            }
            JSONObject o = new JSONObject();
            o.put("gyroX", Sens.gyroX);
            o.put("gyroY", Sens.gyroY);
            o.put("gyroZ", Sens.gyroZ);
            o.put("gyroK", Sens.gyroK);
            o.put("freeze", Sens.freeze);
            o.put("hits", Sens.hits);
            return o;
        }
        if ("tap.at".equals(m)) {
            String xy = p.optString("xy", "");
            float x = (float) p.optDouble("x", -1);
            float y = (float) p.optDouble("y", -1);
            boolean okTap;
            if (x >= 0 && y >= 0) {
                okTap = Tap.tap(x, y);
            } else {
                okTap = Tap.tapText(xy);
            }
            JSONObject o = new JSONObject();
            o.put("ok", okTap);
            o.put("chan", Tap.chan);
            o.put("last", Tap.last);
            o.put("stat", Tap.text());
            return o;
        }
        if ("tap.stat".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("stat", Tap.text());
            o.put("last", Tap.last);
            o.put("hint", Tap.hint());
            return o;
        }
        if ("sys.layer".equals(m)) {
            String op = p.optString("op", "status");
            JSONObject o = new JSONObject();
            if ("on".equals(op)) {
                o.put("ok", Sys.show());
            } else if ("off".equals(op)) {
                Sys.hide();
                o.put("ok", true);
            } else if ("toggle".equals(op)) {
                o.put("ok", Sys.toggle());
            }
            o.put("on", Sys.isOn());
            o.put("status", Sys.status());
            o.put("pass", Sys.pass);
            return o;
        }
        if ("sens.aim".equals(m)) {
            String op = p.optString("op", "status");
            if ("on".equals(op)) {
                Sens.setAim(true);
            } else if ("off".equals(op)) {
                Sens.setAim(false);
            } else if ("lock".equals(op)) {
                Sens.lock((float) p.optDouble("dx", 0), (float) p.optDouble("dy", 0));
            } else if ("k".equals(op)) {
                float k = (float) p.optDouble("k", Sens.aimK);
                if (k > 0) {
                    Sens.aimK = k;
                    Cfg.put("sensaim_k", String.valueOf(k));
                }
            } else if ("decay".equals(op)) {
                float d = (float) p.optDouble("d", Sens.aimDecay);
                if (d >= 0.05f && d <= 0.95f) {
                    Sens.aimDecay = d;
                    Cfg.put("sensaim_d", String.valueOf(d));
                }
            } else if ("swap".equals(op)) {
                Sens.aimSwap = p.optBoolean("v", !Sens.aimSwap);
                Cfg.put("sensaim_swap", Sens.aimSwap ? "1" : "0");
            } else if ("flip".equals(op)) {
                if (p.has("x")) {
                    Sens.aimFlipX = p.optBoolean("x", false);
                    Cfg.put("sensaim_fx", Sens.aimFlipX ? "1" : "0");
                }
                if (p.has("y")) {
                    Sens.aimFlipY = p.optBoolean("y", false);
                    Cfg.put("sensaim_fy", Sens.aimFlipY ? "1" : "0");
                }
            }
            JSONObject o = new JSONObject();
            o.put("on", Sens.aimOn);
            o.put("k", Sens.aimK);
            o.put("decay", Sens.aimDecay);
            o.put("dx", Sens.aimDx);
            o.put("dy", Sens.aimDy);
            o.put("hits", Sens.aimHits);
            o.put("text", Sens.aimText());
            return o;
        }
        if ("smi.set".equals(m)) {
            String op = p.optString("op", "status");
            if ("on".equals(op)) {
                Smi.set(true);
            } else if ("off".equals(op)) {
                Smi.set(false);
            } else if ("k".equals(op)) {
                Smi.setK(p.optDouble("mul", Smi.mul), p.optDouble("add", Smi.add));
            }
            JSONObject o = new JSONObject();
            o.put("on", Smi.on);
            o.put("mul", Smi.mul);
            o.put("add", Smi.add);
            o.put("text", Smi.text());
            return o;
        }
        if ("able.status".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("ready", Able.ready());
            o.put("status", Able.status());
            o.put("pkg", Able.pkg());
            o.put("tapCount", Able.tapCount);
            o.put("clickCount", Able.clickCount);
            o.put("last", Able.last);
            o.put("hint", Able.hint());
            return o;
        }
        if ("able.tap".equals(m)) {
            float x = (float) p.optDouble("x", -1);
            float y = (float) p.optDouble("y", -1);
            boolean okTap = (x >= 0 && y >= 0) && Able.tap(x, y);
            JSONObject o = new JSONObject();
            o.put("ok", okTap);
            o.put("ready", Able.ready());
            o.put("last", Able.last);
            if (!okTap && !Able.ready()) {
                o.put("hint", "无障碍服务没连上：perm.ask {\"kind\":\"able\"} 跳过去打开");
            }
            return o;
        }
        if ("able.swipe".equals(m)) {
            boolean okS = Able.swipe((float) p.optDouble("x1", 0), (float) p.optDouble("y1", 0),
                    (float) p.optDouble("x2", 0), (float) p.optDouble("y2", 0), p.optInt("ms", 300));
            JSONObject o = new JSONObject();
            o.put("ok", okS);
            o.put("last", Able.last);
            return o;
        }
        if ("able.click".equals(m)) {
            String w = p.optString("text", "");
            boolean okC = Able.click(w);
            JSONObject o = new JSONObject();
            o.put("ok", okC);
            o.put("last", Able.last);
            if (!okC) {
                o.put("text", Able.text());
            }
            return o;
        }
        if ("able.find".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("result", Able.find(p.optString("text", "")));
            return o;
        }
        if ("able.text".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("text", Able.text());
            o.put("pkg", Able.pkg());
            return o;
        }
        if ("able.key".equals(m)) {
            String k = p.optString("k", "back");
            boolean okK;
            if ("home".equals(k)) {
                okK = Able.home();
            } else if ("recents".equals(k)) {
                okK = Able.recents();
            } else if ("notify".equals(k)) {
                okK = Able.notifyDown();
            } else {
                okK = Able.back();
            }
            JSONObject o = new JSONObject();
            o.put("ok", okK);
            o.put("k", k);
            o.put("last", Able.last);
            return o;
        }
        if ("able.scroll".equals(m)) {
            boolean okSc = Able.scroll(p.optBoolean("down", true));
            JSONObject o = new JSONObject();
            o.put("ok", okSc);
            return o;
        }
        if ("perm.status".equals(m)) {
            JSONObject o = new JSONObject();
            Context pc = Res.ctx();
            o.put("text", Perm.text(pc));
            o.put("missing", Perm.missing(pc));
            o.put("overlay", Perm.overlay(pc));
            o.put("able", Perm.able(pc));
            o.put("notify", Perm.notify(pc));
            o.put("battery", Perm.battery(pc));
            o.put("storage", Perm.storage(pc));
            o.put("hint", Perm.hint());
            return o;
        }
        if ("perm.ask".equals(m)) {
            JSONObject o = new JSONObject();
            boolean okA = Perm.ask(Panel.act, p.optString("kind", ""));
            o.put("ok", okA);
            o.put("kind", p.optString("kind", ""));
            if (!okA) {
                o.put("hint", "跳不过去：这条要在手机界面上点（后台线程没有界面）。用面板或首页的按钮点。");
            }
            return o;
        }
        if ("shizuku.status".equals(m)) {
            JSONObject o = new JSONObject();
            Context sc = Res.ctx();
            o.put("installed", Shk.installed(sc));
            o.put("binder", Shk.binder());
            o.put("granted", Shk.granted());
            o.put("text", Shk.status(sc));
            o.put("dhizuku", Shk.dzInstalled(sc) == 1);
            o.put("last", Shk.last);
            o.put("hint", Shk.hint());
            return o;
        }
        if ("shizuku.ask".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("ok", Shk.request(Panel.act));
            o.put("granted", Shk.granted());
            o.put("last", Shk.last);
            return o;
        }
        if ("shizuku.exec".equals(m)) {
            String cmd = p.optString("cmd", "");
            JSONObject o = new JSONObject();
            o.put("out", Shk.exec(cmd));
            o.put("granted", Shk.granted());
            o.put("last", Shk.last);
            return o;
        }
        if ("dhizuku.status".equals(m)) {
            JSONObject o = new JSONObject();
            Context dc = Res.ctx();
            o.put("installed", Dz.installed(dc));
            o.put("owner", Dz.ownerPkg(dc));
            o.put("granted", Dz.granted(dc));
            o.put("ver", Dz.serverVer);
            o.put("text", Dz.status(dc));
            o.put("hint", Dz.hint());
            return o;
        }
        if ("dhizuku.open".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("ok", Shk.dzOpen(Res.ctx()));
            return o;
        }
        if ("dhizuku.ask".equals(m)) {
            JSONObject o = new JSONObject();
            Context dc = Res.ctx();
            boolean ok = Dz.request(Panel.act);
            o.put("ok", ok);
            o.put("granted", Dz.granted(dc));
            o.put("last", Dz.last);
            if (Panel.act == null) {
                o.put("hint", "这条要在手机界面上点，后台线程拉不起授权页。用面板或首页的按钮。");
            }
            return o;
        }
        if ("dhizuku.ver".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("ver", Dz.version(Res.ctx()));
            return o;
        }
        if ("dhizuku.exec".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("out", Dz.exec(p.optString("cmd", "")));
            o.put("granted", Dz.granted(Res.ctx()));
            return o;
        }
        if ("dhizuku.scopes".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("scopes", Dz.scopes(Res.ctx(), p.optString("pkg", "")));
            return o;
        }
        if ("dhizuku.setScopes".equals(m)) {
            JSONObject o = new JSONObject();
            String sc = p.optString("scopes", "");
            o.put("ok", Dz.setScopes(Res.ctx(), p.optString("pkg", ""), sc.length() == 0 ? new String[0] : sc.split(",")));
            o.put("last", Dz.last);
            return o;
        }
        if ("log.export".equals(m)) {
            JSONObject o = new JSONObject();
            Context lc = Res.ctx();
            o.put("msg", lc == null ? "没有上下文" : Diag2.export(lc));
            return o;
        }
        if ("log.list".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("out", Diag2.list());
            return o;
        }
        if ("scope.dump".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("out", Scope.dump());
            o.put("hint", Scope.hint());
            return o;
        }
        if ("scope.set".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("ok", Scope.set(p.optString("pkg", ""), Scope.SELF, p.optBoolean("on", true)));
            o.put("out", Scope.dump());
            return o;
        }
        if ("scope.clear".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("ok", Scope.clear(p.optString("pkg", "")));
            return o;
        }
        if ("fs.backend".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("backend", Fs.backend());
            o.put("shell", Fs.canShell());
            o.put("text", Fs.status());
            o.put("hint", Fs.hint());
            return o;
        }
        if ("fs.ls".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("out", Fs.ls(p.optString("path", "")));
            o.put("backend", Fs.backend());
            return o;
        }
        if ("fs.read".equals(m)) {
            JSONObject o = new JSONObject();
            String s1 = Fs.read(p.optString("path", ""));
            o.put("text", s1 == null ? "" : s1);
            o.put("ok", s1 != null);
            o.put("backend", Fs.backend());
            return o;
        }
        if ("fs.stat".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("text", Fs.stat(p.optString("path", "")));
            return o;
        }
        if ("fs.find".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("out", Fs.find(p.optString("dir", ""), p.optString("name", "")));
            return o;
        }
        if ("fs.write".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("ok", Fs.write(p.optString("path", ""), p.optString("text", "")));
            o.put("backend", Fs.backend());
            return o;
        }
        if ("fs.rm".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("ok", Fs.rm(p.optString("path", "")));
            return o;
        }
        if ("fs.copy".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("ok", Fs.copy(p.optString("from", ""), p.optString("to", "")));
            return o;
        }
        if ("doc.status".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("ok", Docs.ok());
            o.put("name", Docs.name());
            o.put("tree", Docs.tree());
            o.put("text", Docs.status());
            o.put("hint", Docs.hint());
            return o;
        }
        if ("doc.list".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("out", Docs.list());
            return o;
        }
        if ("doc.read".equals(m)) {
            JSONObject o = new JSONObject();
            String s2 = Docs.read(p.optString("name", ""));
            o.put("text", s2 == null ? "" : s2);
            o.put("ok", s2 != null);
            return o;
        }
        if ("doc.write".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("ok", Docs.write(p.optString("name", ""), p.optString("text", "")));
            return o;
        }
        if ("doc.rm".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("ok", Docs.rm(p.optString("name", "")));
            return o;
        }
        if ("fix.bak".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("msg", Fix.bak(p.optString("path", "")));
            return o;
        }
        if ("fix.restore".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("msg", Fix.restore(p.optString("path", "")));
            return o;
        }
        if ("fix.replace".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("msg", Fix.replace(p.optString("path", ""), p.optString("find", ""), p.optString("repl", ""),
                    p.optBoolean("regex", false)));
            return o;
        }
        if ("fix.setKV".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("msg", Fix.setKV(p.optString("path", ""), p.optString("key", ""), p.optString("value", "")));
            return o;
        }
        if ("auth.status".equals(m)) {
            JSONObject o = new JSONObject();
            Context ac = Res.ctx();
            o.put("best", Gate.best(ac));
            o.put("bestName", Gate.name(Gate.best(ac)));
            o.put("shizuku", Gate.shLine(ac));
            o.put("dhizuku", Gate.dzLine(ac));
            o.put("root", Gate.rootLine());
            o.put("able", Able.ready());
            o.put("text", Gate.text(ac));
            o.put("hint", Gate.hint());
            return o;
        }
        if ("auth.ask".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("msg", Gate.ask(Panel.act));
            o.put("best", Gate.best(Res.ctx()));
            if (Panel.act == null) {
                o.put("hint", "这条要在手机界面上点：后台线程拉不起授权页。");
            }
            return o;
        }
        if ("cap.find".equals(m)) {
            JSONObject o = new JSONObject();
            String q = p.optString("q", p.optString("need", ""));
            JSONArray hit = find(q);
            o.put("q", q);
            o.put("n", hit.length());
            o.put("methods", hit);
            if (hit.length() == 0) {
                o.put("hint", "这个词没对上。先 help 看 15 个板块，再 help 板块 id 看功能名；或者换个说法，例：网页、内存、点击、脚本、翻译");
            }
            return o;
        }
        if ("tr.flag".equals(m)) {
            JSONObject o = new JSONObject();
            String k = p.optString("key", "web");
            boolean on = p.optBoolean("on", true);
            Tr.setFlag(Res.ctx(), k, on);
            o.put("key", k);
            o.put("on", on);
            o.put("text", Tr.status(Res.ctx()));
            return o;
        }
        if ("tr.app".equals(m)) {
            JSONObject o = new JSONObject();
            String pkg = p.optString("pkg", "");
            String lang = p.optString("lang", "");
            Tr.setAppLang(Res.ctx(), pkg, lang);
            o.put("pkg", pkg);
            o.put("lang", Tr.appLang(Res.ctx(), pkg));
            o.put("text", Tr.status(Res.ctx()));
            return o;
        }
        if ("tr.live".equals(m)) {
            JSONObject o = new JSONObject();
            Context tc = Res.ctx();
            o.put("live", Tr.live(tc) == null ? "" : Tr.live(tc).getAbsolutePath());
            o.put("ext", Tr.ext(tc) == null ? "" : Tr.ext(tc).getAbsolutePath());
            o.put("download", Tr.file(tc) == null ? "" : Tr.file(tc).getAbsolutePath());
            o.put("text", Tr.status(tc));
            return o;
        }
        if ("tr.status".equals(m)) {
            JSONObject o = new JSONObject();
            Context tc = Res.ctx();
            o.put("on", Tr.on(tc));
            o.put("to", Tr.target(tc));
            o.put("file", Tr.live(tc) == null ? "" : Tr.live(tc).getAbsolutePath());
            o.put("ver", Tr.VER);
            o.put("text", Tr.status(tc));
            return o;
        }
        if ("tr.on".equals(m)) {
            JSONObject o = new JSONObject();
            Tr.setOn(Res.ctx(), true);
            o.put("on", true);
            o.put("text", Tr.status(Res.ctx()));
            return o;
        }
        if ("tr.off".equals(m)) {
            JSONObject o = new JSONObject();
            Tr.setOn(Res.ctx(), false);
            o.put("on", false);
            o.put("text", Tr.status(Res.ctx()));
            return o;
        }
        if ("tr.lang".equals(m)) {
            JSONObject o = new JSONObject();
            String to = p.optString("to", p.optString("lang", "zh-CN"));
            Tr.setTarget(Res.ctx(), to);
            o.put("to", Tr.target(Res.ctx()));
            o.put("text", Tr.status(Res.ctx()));
            return o;
        }
        if ("tr.text".equals(m)) {
            JSONObject o = new JSONObject();
            String q = p.optString("q", p.optString("text", ""));
            String to = p.optString("to", "");
            if (to.length() == 0) {
                to = Tr.target(Res.ctx());
            }
            o.put("q", q);
            o.put("to", to);
            o.put("out", Tr.text(Res.ctx(), q, to));
            return o;
        }
        if ("tr.ocr".equals(m)) {
            JSONObject o = new JSONObject();
            String to = p.optString("to", "");
            if (to.length() == 0) {
                to = Tr.target(Res.ctx());
            }
            String raw = Ocr.read();
            String src = Ocr.pickText(raw);
            o.put("from", src);
            o.put("to", to);
            if (src == null || src.trim().length() == 0) {
                o.put("out", "");
                o.put("hint", "截图里没认到字：OCR 接口没配或画面太暗");
                return o;
            }
            o.put("out", Tr.text(Res.ctx(), src, to));
            return o;
        }
        if ("root.status".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("state", Root.state);
            o.put("ok", Root.state == Root.OK);
            o.put("text", Root.status());
            o.put("hint", Root.hint());
            return o;
        }
        if ("root.ask".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("ok", Root.ask());
            o.put("state", Root.state);
            o.put("text", Root.status());
            o.put("last", Root.last);
            return o;
        }
        if ("root.exec".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("out", Root.exec(p.optString("cmd", "")));
            o.put("state", Root.state);
            return o;
        }
        if ("win.list".equals(m)) {
            JSONObject o = new JSONObject();
            o.put("open", Win.openCount());
            o.put("text", Win.dump());
            return o;
        }
        throw new RuntimeException("没有这个方法：" + m);
    }

    static File resolve(String rel) throws Throwable {
        if (Cfg.DIR == null) {
            throw new RuntimeException("数据目录还没准备好");
        }
        String r = rel == null ? "" : rel.trim();
        while (r.startsWith("/")) {
            r = r.substring(1);
        }
        File root = Cfg.DIR.getCanonicalFile();
        File f = r.length() == 0 ? root : new File(root, r);
        String cp = f.getCanonicalPath();
        String rp = root.getCanonicalPath();
        if (!cp.equals(rp) && !cp.startsWith(rp + File.separator)) {
            throw new RuntimeException("越界：只能访问模块自己的数据目录");
        }
        return f;
    }

    static long addr(String s) {
        String t = s == null ? "" : s.trim().toLowerCase(Locale.US).replace("0x", "");
        if (t.length() == 0) {
            throw new RuntimeException("地址为空");
        }
        return Long.parseLong(t, 16);
    }

    static void waitMem(long ms) {
        long t0 = System.currentTimeMillis();
        while (Mem.state == Mem.RUN) {
            if (System.currentTimeMillis() - t0 > ms) {
                break;
            }
            try {
                Thread.sleep(60);
            } catch (Throwable t) {
            }
        }
        try {
            Thread.sleep(80);
        } catch (Throwable t) {
        }
    }

    public static HashMap<String, String> summary() {
        HashMap<String, String> m = new HashMap<String, String>();
        m.put("pkg", Res.ctx() == null ? "?" : Res.ctx().getPackageName());
        m.put("results", String.valueOf(Mem.addr.size()));
        m.put("frozen", String.valueOf(Mem.frozenCount()));
        m.put("script", Vm.running ? "跑着" : "空闲");
        return m;
    }
}
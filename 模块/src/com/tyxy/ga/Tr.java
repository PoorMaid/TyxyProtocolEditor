package com.tyxy.ga;

import android.content.Context;
import android.os.Environment;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.Locale;

public class Tr {

    public static final String VER = "1.0";

    static String[] WORDS = new String[]{
            "score", "分数", "best", "最好成绩", "coins", "金币", "gold", "金币", "money", "金钱",
            "level", "等级", "exp", "经验", "health", "生命", "hp", "生命", "mana", "法力", "energy", "能量",
            "damage", "伤害", "attack", "攻击", "defense", "防御", "armor", "护甲", "shield", "护盾",
            "speed", "速度", "power", "威力", "critical", "暴击", "dodge", "闪避", "accuracy", "命中",
            "start", "开始", "continue", "继续", "resume", "继续", "pause", "暂停", "quit", "退出",
            "exit", "退出", "close", "关闭", "back", "返回", "next", "下一步", "skip", "跳过",
            "settings", "设置", "option", "选项", "options", "选项", "sound", "音效", "music", "音乐",
            "vibration", "震动", "language", "语言", "account", "账号", "login", "登录", "logout", "登出",
            "sign in", "登录", "sign up", "注册", "register", "注册", "password", "密码", "email", "邮箱",
            "username", "用户名", "profile", "个人资料", "avatar", "头像", "shop", "商店", "store", "商店",
            "buy", "购买", "sell", "出售", "price", "价格", "free", "免费", "reward", "奖励", "claim", "领取",
            "daily", "每日", "mission", "任务", "quest", "任务", "achievement", "成就", "reward", "奖励",
            "inventory", "背包", "bag", "背包", "item", "物品", "items", "物品", "weapon", "武器",
            "sword", "剑", "gun", "枪", "rifle", "步枪", "pistol", "手枪", "ammo", "弹药", "bullet", "子弹",
            "grenade", "手雷", "bomb", "炸弹", "knife", "刀", "bow", "弓", "arrow", "箭", "magic", "魔法",
            "skill", "技能", "spell", "法术", "ability", "能力", "talent", "天赋", "upgrade", "升级",
            "unlock", "解锁", "open", "打开", "upgrade", "升级", "craft", "合成", "build", "建造",
            "map", "地图", "world", "世界", "zone", "区域", "area", "区域", "stage", "关卡", "chapter", "章节",
            "wave", "波次", "round", "回合", "turn", "回合", "enemy", "敌人", "enemies", "敌人", "boss", "首领",
            "monster", "怪物", "npc", "角色", "player", "玩家", "team", "队伍", "party", "队伍", "squad", "小队",
            "win", "胜利", "victory", "胜利", "lose", "失败", "defeat", "失败", "game over", "游戏结束",
            "retry", "重试", "restart", "重新开始", "loading", "加载中", "please wait", "请稍候",
            "error", "错误", "warning", "警告", "failed", "失败", "success", "成功", "confirm", "确认",
            "cancel", "取消", "yes", "是", "no", "否", "ok", "好", "save", "保存", "load", "读取",
            "delete", "删除", "remove", "移除", "add", "添加", "edit", "编辑", "copy", "复制", "paste", "粘贴",
            "search", "搜索", "filter", "筛选", "sort", "排序", "refresh", "刷新", "reload", "重新加载",
            "download", "下载", "upload", "上传", "install", "安装", "update", "更新", "version", "版本",
            "connect", "连接", "disconnect", "断开", "online", "在线", "offline", "离线", "server", "服务器",
            "network", "网络", "wifi", "无线网络", "internet", "互联网", "connection", "连接", "ping", "延迟",
            "time", "时间", "date", "日期", "today", "今天", "yesterday", "昨天", "tomorrow", "明天",
            "hour", "小时", "minute", "分钟", "second", "秒", "day", "天", "week", "周", "month", "月",
            "year", "年", "total", "总计", "average", "平均", "max", "最大", "min", "最小", "count", "数量",
            "amount", "数量", "quantity", "数量", "distance", "距离", "height", "高度", "width", "宽度",
            "size", "大小", "weight", "重量", "capacity", "容量", "durability", "耐久", "quality", "品质",
            "rare", "稀有", "common", "普通", "epic", "史诗", "legendary", "传说", "mythic", "神话",
            "new", "新", "locked", "未解锁", "unlocked", "已解锁", "available", "可用", "owned", "已拥有",
            "equipped", "已装备", "equip", "装备", "use", "使用", "select", "选择", "selected", "已选择",
            "all", "全部", "none", "无", "more", "更多", "less", "更少", "show", "显示", "hide", "隐藏",
            "help", "帮助", "tutorial", "教程", "guide", "指南", "about", "关于", "thanks", "谢谢",
            "welcome", "欢迎", "hello", "你好", "good luck", "祝你好运", "well done", "干得好",
            "you win", "你赢了", "try again", "再试一次", "not enough", "不足", "insufficient", "不足",
            "required", "需要", "requirement", "要求", "available now", "现在可用", "coming soon", "即将推出"
    };

    public static File dir(Context c) {
        File d = null;
        try {
            d = new File(Environment.getExternalStorageDirectory(), "Download/田园蜥蜴翻译");
            if (!d.exists()) {
                d.mkdirs();
            }
            if (!d.isDirectory()) {
                d = null;
            }
        } catch (Throwable t) {
            d = null;
        }
        if (d == null && c != null) {
            try {
                d = new File(c.getFilesDir(), "tr");
                d.mkdirs();
            } catch (Throwable t) {
                d = null;
            }
        }
        return d;
    }

    public static File file(Context c) {
        File d = dir(c);
        return d == null ? null : new File(d, "hz_set.conf");
    }

    static String readAll(File f) {
        try {
            FileInputStream in = new FileInputStream(f);
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] b = new byte[8192];
            int n;
            while ((n = in.read(b)) > 0) {
                o.write(b, 0, n);
            }
            in.close();
            return new String(o.toByteArray(), "UTF-8");
        } catch (Throwable t) {
            return "";
        }
    }

    static final String TP = "com.tyxy.tmod";

    public static File ext(Context c) {
        try {
            File d = new File(Environment.getExternalStorageDirectory(), "Android/data/" + TP + "/files");
            if (!d.exists()) {
                d.mkdirs();
            }
            return new File(d, "hz_set.conf");
        } catch (Throwable t) {
            return null;
        }
    }

    static File[] targets(Context c) {
        File a = ext(c);
        File b = file(c);
        if (a == null) {
            return b == null ? new File[0] : new File[]{b};
        }
        if (b == null) {
            return new File[]{a};
        }
        if (a.getAbsolutePath().equals(b.getAbsolutePath())) {
            return new File[]{a};
        }
        return new File[]{a, b};
    }

    public static File live(Context c) {
        File[] fs = targets(c);
        for (int i = 0; i < fs.length; i++) {
            if (fs[i] != null && fs[i].exists() && fs[i].length() > 0) {
                return fs[i];
            }
        }
        return fs.length == 0 ? null : fs[0];
    }

    static String get(Context c, String key) {
        File f = live(c);
        if (f == null || !f.exists()) {
            return null;
        }
        String all = readAll(f);
        String[] ls = all.split("\n");
        for (int i = 0; i < ls.length; i++) {
            String ln = ls[i].trim();
            int p = ln.indexOf('=');
            if (p <= 0) {
                continue;
            }
            if (ln.substring(0, p).trim().equals(key)) {
                return ln.substring(p + 1).trim();
            }
        }
        return null;
    }

    public static boolean set(Context c, String key, String val) {
        File[] fs = targets(c);
        boolean ok = false;
        for (int i = 0; i < fs.length; i++) {
            if (one(fs[i], key, val)) {
                ok = true;
            }
        }
        return ok;
    }

    static boolean one(File f, String key, String val) {
        if (f == null) {
            return false;
        }
        try {
            File pd = f.getParentFile();
            if (pd != null && !pd.exists()) {
                pd.mkdirs();
            }
            StringBuilder sb = new StringBuilder();
            boolean hit = false;
            if (f.exists()) {
                String all = readAll(f);
                String[] ls = all.split("\n", -1);
                for (int i = 0; i < ls.length; i++) {
                    String ln = ls[i];
                    int p = ln.indexOf('=');
                    if (p > 0 && ln.substring(0, p).trim().equals(key)) {
                        if (!hit) {
                            sb.append(key).append('=').append(val).append('\n');
                            hit = true;
                        }
                        continue;
                    }
                    if (ln.length() == 0 && i == ls.length - 1) {
                        continue;
                    }
                    sb.append(ln).append('\n');
                }
            }
            if (!hit) {
                sb.append(key).append('=').append(val).append('\n');
            }
            FileOutputStream o = new FileOutputStream(f, false);
            o.write(sb.toString().getBytes("UTF-8"));
            o.close();
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean on(Context c) {
        String v = get(c, "on");
        if (v == null || v.length() == 0) {
            v = get(c, "run");
        }
        if (v == null || v.length() == 0) {
            return true;
        }
        return !("0".equals(v) || "false".equals(v));
    }

    public static void setOn(Context c, boolean v) {
        set(c, "on", v ? "1" : "0");
    }

    public static boolean flag(Context c, String key, boolean def) {
        String v = get(c, key);
        if (v == null || v.length() == 0) {
            return def;
        }
        return !("0".equals(v) || "false".equals(v));
    }

    public static void setFlag(Context c, String key, boolean v) {
        set(c, key, v ? "1" : "0");
    }

    public static String appLang(Context c, String pkg) {
        if (pkg == null || pkg.length() == 0) {
            return "";
        }
        File f = live(c);
        if (f == null || !f.exists()) {
            return "";
        }
        String[] ls = readAll(f).split("\n");
        for (int i = 0; i < ls.length; i++) {
            String ln = ls[i].trim();
            if (!ln.startsWith("p=")) {
                continue;
            }
            String v = ln.substring(2).trim();
            int b = v.indexOf('|');
            if (b <= 0) {
                continue;
            }
            if (v.substring(0, b).trim().equals(pkg)) {
                return v.substring(b + 1).trim();
            }
        }
        return "";
    }

    public static void setAppLang(Context c, String pkg, String lang) {
        if (pkg == null || pkg.length() == 0) {
            return;
        }
        if (lang == null || lang.length() == 0) {
            delP(c, pkg);
            return;
        }
        File[] fs = targets(c);
        for (int i = 0; i < fs.length; i++) {
            File f = fs[i];
            if (f == null) {
                continue;
            }
            try {
                StringBuilder sb = new StringBuilder();
                boolean hit = false;
                if (f.exists()) {
                    String[] ls = readAll(f).split("\n", -1);
                    for (int k = 0; k < ls.length; k++) {
                        String ln = ls[k];
                        if (ln.startsWith("p=")) {
                            String v = ln.substring(2).trim();
                            int b = v.indexOf('|');
                            if (b > 0 && v.substring(0, b).trim().equals(pkg)) {
                                if (!hit) {
                                    sb.append("p=").append(pkg).append('|').append(lang).append('\n');
                                    hit = true;
                                }
                                continue;
                            }
                        }
                        if (ln.length() == 0 && k == ls.length - 1) {
                            continue;
                        }
                        sb.append(ln).append('\n');
                    }
                }
                if (!hit) {
                    sb.append("p=").append(pkg).append('|').append(lang).append('\n');
                }
                File pd = f.getParentFile();
                if (pd != null && !pd.exists()) {
                    pd.mkdirs();
                }
                FileOutputStream o = new FileOutputStream(f, false);
                o.write(sb.toString().getBytes("UTF-8"));
                o.close();
            } catch (Throwable t) {
            }
        }
    }

    static void delP(Context c, String pkg) {
        File[] fs = targets(c);
        for (int i = 0; i < fs.length; i++) {
            File f = fs[i];
            if (f == null || !f.exists()) {
                continue;
            }
            try {
                StringBuilder sb = new StringBuilder();
                String[] ls = readAll(f).split("\n", -1);
                for (int k = 0; k < ls.length; k++) {
                    String ln = ls[k];
                    if (ln.startsWith("p=")) {
                        String v = ln.substring(2).trim();
                        int b = v.indexOf('|');
                        if (b > 0 && v.substring(0, b).trim().equals(pkg)) {
                            continue;
                        }
                    }
                    if (ln.length() == 0 && k == ls.length - 1) {
                        continue;
                    }
                    sb.append(ln).append('\n');
                }
                FileOutputStream o = new FileOutputStream(f, false);
                o.write(sb.toString().getBytes("UTF-8"));
                o.close();
            } catch (Throwable t) {
            }
        }
    }

    public static String target(Context c) {
        String v = get(c, "default");
        if (v == null || v.length() == 0) {
            return "zh-CN";
        }
        return v;
    }

    public static void setTarget(Context c, String to) {
        set(c, "default", to);
    }

    static String shortLang(String to) {
        if (to == null || to.length() == 0) {
            return "zh-CN";
        }
        String t = to.trim();
        if (t.length() == 2) {
            if ("zh".equals(t)) {
                return "zh-CN";
            }
            return t;
        }
        return t;
    }

    static String http(String u, int timeout) {
        HttpURLConnection c = null;
        try {
            URL url = new URL(u);
            c = (HttpURLConnection) url.openConnection();
            c.setConnectTimeout(timeout);
            c.setReadTimeout(timeout);
            c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 11) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36");
            c.setRequestProperty("Accept", "*/*");
            int code = c.getResponseCode();
            if (code < 200 || code >= 300) {
                return null;
            }
            InputStream in = c.getInputStream();
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] b = new byte[8192];
            int n;
            while ((n = in.read(b)) > 0) {
                o.write(b, 0, n);
            }
            in.close();
            return new String(o.toByteArray(), "UTF-8");
        } catch (Throwable t) {
            return null;
        } finally {
            if (c != null) {
                try {
                    c.disconnect();
                } catch (Throwable t) {
                }
            }
        }
    }

    static String gtx(String q, String to) {
        try {
            String u = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl="
                    + URLEncoder.encode(to, "UTF-8") + "&dt=t&q=" + URLEncoder.encode(q, "UTF-8");
            String s = http(u, 9000);
            if (s == null || s.length() == 0) {
                return null;
            }
            JSONArray a = new JSONArray(s);
            if (a.length() == 0) {
                return null;
            }
            JSONArray seg = a.optJSONArray(0);
            if (seg == null) {
                return null;
            }
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < seg.length(); i++) {
                JSONArray one = seg.optJSONArray(i);
                if (one != null) {
                    sb.append(one.optString(0, ""));
                }
            }
            String out = sb.toString().trim();
            return out.length() == 0 ? null : out;
        } catch (Throwable t) {
            return null;
        }
    }

    static String mm(String q, String to) {
        try {
            String lang = "en|" + to;
            String u = "https://api.mymemory.translated.net/get?q=" + URLEncoder.encode(q, "UTF-8")
                    + "&langpair=" + URLEncoder.encode(lang, "UTF-8");
            String s = http(u, 9000);
            if (s == null || s.length() == 0) {
                return null;
            }
            JSONObject o = new JSONObject(s);
            JSONObject d = o.optJSONObject("responseData");
            if (d == null) {
                return null;
            }
            String t = d.optString("translatedText", "");
            if (t == null) {
                return null;
            }
            t = t.trim();
            if (t.length() == 0) {
                return null;
            }
            String up = t.toUpperCase(Locale.US);
            if (up.indexOf("MYMEMORY WARNING") >= 0 || up.indexOf("QUERY LENGTH LIMIT") >= 0
                    || up.indexOf("INVALID LANGUAGE") >= 0) {
                return null;
            }
            return t;
        } catch (Throwable t2) {
            return null;
        }
    }

    static String dict(String q) {
        if (q == null) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        int hit = 0;
        int word = 0;
        StringBuilder cur = new StringBuilder();
        for (int i = 0; i < q.length(); i++) {
            char ch = q.charAt(i);
            boolean alpha = (ch >= 'a' && ch <= 'z') || (ch >= 'A' && ch <= 'Z') || ch == '\'' || ch == '-';
            if (alpha) {
                cur.append(ch);
                continue;
            }
            if (cur.length() > 0) {
                word++;
                String w = cur.toString().toLowerCase(Locale.US);
                String z = look(w);
                if (z != null) {
                    hit++;
                    sb.append(z);
                } else {
                    sb.append(cur.toString());
                }
                cur.setLength(0);
            }
            sb.append(ch);
        }
        if (cur.length() > 0) {
            word++;
            String w = cur.toString().toLowerCase(Locale.US);
            String z = look(w);
            if (z != null) {
                hit++;
                sb.append(z);
            } else {
                sb.append(cur.toString());
            }
        }
        if (word == 0 || hit * 100 / word < 55) {
            return null;
        }
        return sb.toString().trim();
    }

    static String look(String w) {
        for (int i = 0; i + 1 < WORDS.length; i += 2) {
            if (WORDS[i].equals(w)) {
                return WORDS[i + 1];
            }
        }
        if (w.length() > 3 && w.endsWith("s")) {
            String b = w.substring(0, w.length() - 1);
            for (int i = 0; i + 1 < WORDS.length; i += 2) {
                if (WORDS[i].equals(b)) {
                    return WORDS[i + 1];
                }
            }
        }
        return null;
    }

    public static String text(Context c, String q, String to) {
        if (q == null) {
            return "";
        }
        String s = q.trim();
        if (s.length() == 0) {
            return "";
        }
        String tg = shortLang(to);
        if (s.length() > 1200) {
            StringBuilder out = new StringBuilder();
            int p = 0;
            while (p < s.length()) {
                int e = Math.min(s.length(), p + 1200);
                if (e < s.length()) {
                    int cut = s.lastIndexOf('\n', e);
                    if (cut > p + 300) {
                        e = cut;
                    }
                }
                String part = s.substring(p, e);
                out.append(text(c, part, tg));
                p = e;
            }
            return out.toString();
        }
        String r = gtx(s, tg);
        if (r != null) {
            return r;
        }
        r = mm(s, tg);
        if (r != null) {
            return r;
        }
        r = dict(s);
        if (r != null) {
            return r + "\n（离线词表直译，仅供参考）";
        }
        throw new RuntimeException("翻译没成：在线两个引擎都没回（网络不通或被墙），离线词表也覆盖不到这句。"
                + "换个短句或多试一次；外网不通时先用离线词表模式看界面词。");
    }

    public static String status(Context c) {
        File f = live(c);
        int lines = 0;
        String apps = "";
        int an = 0;
        if (f != null && f.exists()) {
            String all = readAll(f);
            String[] ls = all.split("\n");
            lines = ls.length;
            for (int i = 0; i < ls.length; i++) {
                if (ls[i].startsWith("p=")) {
                    an++;
                }
            }
        }
        if (an > 0) {
            apps = " apps=" + an;
        }
        return "on=" + (on(c) ? 1 : 0)
                + " default=" + target(c)
                + " src=" + dv(get(c, "src"), "auto")
                + " skip=" + (flag(c, "skip", true) ? 1 : 0)
                + " web=" + (flag(c, "web", true) ? 1 : 0)
                + " cv=" + (flag(c, "cv", true) ? 1 : 0)
                + " log=" + (flag(c, "log", true) ? 1 : 0)
                + apps
                + " file=" + (f == null ? "?" : f.getAbsolutePath())
                + " exists=" + (f != null && f.exists()) + " lines=" + lines + " ver=" + VER;
    }

    static String dv(String v, String d) {
        return v == null || v.length() == 0 ? d : v;
    }
}

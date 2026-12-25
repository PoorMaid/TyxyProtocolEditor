package com.tyxy.ga;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Fix {

    public static final String BAK = ".tyxybak";

    public static String bak(String path) {
        if (path == null || path.length() == 0) {
            return "路径是空的";
        }
        byte[] b = Fs.readBytes(path);
        if (b == null) {
            return "读不到：" + path;
        }
        if (Fs.writeBytes(path + BAK, b)) {
            return "已备份 " + path + BAK;
        }
        return "备份失败";
    }

    public static String restore(String path) {
        if (path == null || path.length() == 0) {
            return "路径是空的";
        }
        byte[] b = Fs.readBytes(path + BAK);
        if (b == null) {
            return "没有备份：" + path + BAK;
        }
        return Fs.writeBytes(path, b) ? "已还原" : "还原失败";
    }

    public static String replace(String path, String find, String repl, boolean regex) {
        if (path == null || find == null) {
            return "参数不全";
        }
        String s = Fs.read(path);
        if (s == null) {
            return "读不到：" + path;
        }
        String o;
        int n = 0;
        try {
            if (regex) {
                Pattern p = Pattern.compile(find);
                Matcher m = p.matcher(s);
                n = 0;
                while (m.find()) {
                    n++;
                }
                o = m.replaceAll(repl == null ? "" : repl);
            } else {
                int i = 0;
                StringBuilder sb = new StringBuilder();
                int from = 0;
                while (true) {
                    int k = s.indexOf(find, from);
                    if (k < 0) {
                        sb.append(s.substring(from));
                        break;
                    }
                    sb.append(s.substring(from, k)).append(repl == null ? "" : repl);
                    from = k + find.length();
                    i++;
                }
                n = i;
                o = sb.toString();
            }
        } catch (Throwable t) {
            return "替换失败：" + t;
        }
        if (o.equals(s)) {
            return "没命中：" + find;
        }
        bak(path);
        if (!Fs.write(path, o)) {
            return "写回失败";
        }
        return "改了 " + n + " 处，原文件已备份";
    }

    public static String setKV(String path, String key, String value) {
        if (path == null || key == null || key.length() == 0) {
            return "参数不全";
        }
        String s = Fs.read(path);
        if (s == null) {
            return "读不到：" + path;
        }
        if (value == null) {
            value = "";
        }
        String k = Pattern.quote(key);
        String o = s;
        boolean hit = false;
        try {
            Pattern jb = Pattern.compile("(\"" + k + "\"\\s*:\\s*)(true|false)(\\s*[,}\\]])");
            if (jb.matcher(o).find()) {
                o = jb.matcher(o).replaceAll("$1" + value + "$3");
                hit = true;
                if (!o.equals(s)) {
                    s = o;
                }
            }
            Pattern jn = Pattern.compile("(\"" + k + "\"\\s*:\\s*)(-?\\d+(?:\\.\\d+)?)(\\s*[,}\\]])");
            if (jn.matcher(s).find()) {
                o = jn.matcher(s).replaceAll("$1" + value + "$3");
                hit = true;
                s = o;
            }
            Pattern js = Pattern.compile("(\"" + k + "\"\\s*:\\s*)\"([^\"]*)\"");
            if (js.matcher(s).find()) {
                o = js.matcher(s).replaceAll("$1\"" + value + "\"");
                hit = true;
                s = o;
            }
            Pattern kv = Pattern.compile("(?m)^(\\s*" + k + "\\s*=\\s*)(.*)$");
            if (kv.matcher(s).find()) {
                o = kv.matcher(s).replaceAll("$1" + Matcher.quoteReplacement(value));
                hit = true;
                s = o;
            }
            Pattern xv = Pattern.compile("(<[^>]*\\bname=\"" + k + "\"[^>]*\\bvalue=\")([^\"]*)(\")");
            if (xv.matcher(s).find()) {
                o = xv.matcher(s).replaceAll("$1" + Matcher.quoteReplacement(value) + "$3");
                hit = true;
                s = o;
            }
        } catch (Throwable t) {
            return "改写失败：" + t;
        }
        if (!hit) {
            return "文件里没找到这个键：" + key;
        }
        if (o.equals(s)) {
            return "值已经是这个了";
        }
        bak(path);
        if (!Fs.write(path, o)) {
            return "写回失败";
        }
        return "已把 " + key + " 改成 " + value + "，原文件已备份";
    }

    public static String rules(String path) {
        String s = Fs.read(path);
        if (s == null) {
            return "读不到：" + path;
        }
        String[] ls = s.split("\n");
        StringBuilder sb = new StringBuilder();
        int n = 0;
        for (int i = 0; i < ls.length && n < 60; i++) {
            String t = ls[i].trim();
            if (t.length() == 0 || t.startsWith("#")) {
                continue;
            }
            sb.append(t).append("\n");
            n++;
        }
        return n == 0 ? "（没有可改的行）" : sb.toString();
    }

    public static String hint() {
        return "改文件三步：先「备份」再改，改坏了「还原」就回去。支持按文本/正则替换，也支持按 key 改值（JSON 的 \"key\": 值、配置的 key=值、SharedPreferences 的 name=\"key\" value= 三种写法都认）。走的是文件通道：有 root 或 Shizuku 就能直接改别的应用私有目录里的配置。";
    }
}
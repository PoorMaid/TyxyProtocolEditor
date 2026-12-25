package com.tyxy.ga;

import android.app.Activity;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class Ocr {

    public static String url = "";
    static boolean loaded;

    static File file(Activity a) {
        File d = new File(a.getFilesDir(), "tyxy");
        d.mkdirs();
        return new File(d, "ocr.txt");
    }

    public static void load(Activity a) {
        if (loaded) {
            return;
        }
        loaded = true;
        try {
            File f = file(a);
            byte[] b = new byte[(int) f.length()];
            FileInputStream in = new FileInputStream(f);
            int r = in.read(b);
            in.close();
            if (r > 0) {
                url = new String(b, 0, r, "UTF-8").trim();
            }
        } catch (Throwable t) {
        }
    }

    public static void save(Activity a, String u) {
        url = u == null ? "" : u.trim();
        try {
            FileOutputStream o = new FileOutputStream(file(a));
            o.write(url.getBytes("UTF-8"));
            o.flush();
            o.close();
        } catch (Throwable t) {
        }
    }

    public static String post(byte[] img, String mime) {
        if (url.length() == 0) {
            return "还没设置地址";
        }
        if (img == null || img.length == 0) {
            return "没有画面，先开捕捉";
        }
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setConnectTimeout(4000);
            c.setReadTimeout(12000);
            c.setRequestProperty("Content-Type", mime == null ? "image/png" : mime);
            OutputStream o = c.getOutputStream();
            o.write(img);
            o.flush();
            o.close();
            int code = c.getResponseCode();
            InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int r;
            while ((r = in.read(buf)) > 0) {
                bo.write(buf, 0, r);
            }
            in.close();
            String s = new String(bo.toByteArray(), "UTF-8");
            if (code >= 400) {
                return "HTTP " + code + "：" + s;
            }
            return s;
        } catch (Throwable t) {
            return "连不上 " + url + "（" + t.getMessage() + "）";
        } finally {
            if (c != null) {
                c.disconnect();
            }
        }
    }

    public static String read() {
        return post(Cap.jpg(80), "image/jpeg");
    }

    public static String pickText(String json) {
        if (json == null) {
            return "";
        }
        int i = json.indexOf("\"text\"");
        if (i < 0) {
            return json.trim();
        }
        int q = json.indexOf('"', i + 6);
        if (q < 0) {
            return json.trim();
        }
        StringBuilder b = new StringBuilder();
        for (int k = q + 1; k < json.length(); k++) {
            char ch = json.charAt(k);
            if (ch == '"') {
                break;
            }
            if (ch == '\\' && k + 1 < json.length()) {
                char n = json.charAt(k + 1);
                if (n == 'n') {
                    b.append('\n');
                } else if (n == 't') {
                    b.append('\t');
                } else {
                    b.append(n);
                }
                k++;
            } else {
                b.append(ch);
            }
        }
        return b.toString();
    }

    public static String tapText(String json, String word) {
        String t = pickText(json);
        return t.contains(word) ? "有「" + word + "」" : "没看到「" + word + "」";
    }
}
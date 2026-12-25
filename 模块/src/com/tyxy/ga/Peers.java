package com.tyxy.ga;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;

public class Peers {

    static volatile boolean started;
    static int myPid = -1;

    public static File dir() {
        File d = new File(Cfg.DIR, "peers");
        if (!d.isDirectory()) {
            d.mkdirs();
        }
        return d;
    }

    public static int pid() {
        if (myPid <= 0) {
            try {
                myPid = android.os.Process.myPid();
            } catch (Throwable t) {
                myPid = 1;
            }
        }
        return myPid;
    }

    static String pkg() {
        try {
            if (Res.ctx() != null) {
                return Res.ctx().getPackageName();
            }
        } catch (Throwable t) {
        }
        return "?";
    }

    public static void touch() {
        try {
            JSONObject o = new JSONObject();
            o.put("pid", pid());
            o.put("port", Bridge.port());
            o.put("pkg", pkg());
            o.put("ver", Bridge.ver());
            o.put("ts", System.currentTimeMillis());
            o.put("web", WebKit.count());
            File f = new File(dir(), pid() + ".json");
            FileOutputStream fo = new FileOutputStream(f);
            fo.write(o.toString().getBytes("UTF-8"));
            fo.flush();
            fo.close();
        } catch (Throwable t) {
        }
    }

    public static void start() {
        if (started) {
            return;
        }
        started = true;
        Thread th = new Thread(new Runnable() {
            public void run() {
                while (true) {
                    try {
                        touch();
                    } catch (Throwable t) {
                    }
                    try {
                        Thread.sleep(8000);
                    } catch (Throwable t) {
                        break;
                    }
                }
            }
        }, "tyxy-peers");
        th.setDaemon(true);
        th.start();
    }

    static boolean alive(int pid) {
        if (pid <= 0) {
            return false;
        }
        return new File("/proc/" + pid).exists();
    }

    public static ArrayList<JSONObject> list() {
        ArrayList<JSONObject> out = new ArrayList<JSONObject>();
        File d = dir();
        File[] fs = d.listFiles();
        long now = System.currentTimeMillis();
        if (fs != null) {
            for (int i = 0; i < fs.length; i++) {
                String nm = fs[i].getName();
                if (!nm.endsWith(".json")) {
                    continue;
                }
                try {
                    byte[] b = read(fs[i]);
                    JSONObject o = new JSONObject(new String(b, "UTF-8"));
                    int p = o.optInt("pid", 0);
                    long ts = o.optLong("ts", 0);
                    if (!alive(p) || now - ts > 40000) {
                        fs[i].delete();
                        continue;
                    }
                    o.put("self", p == pid());
                    out.add(o);
                } catch (Throwable t) {
                }
            }
        }
        return out;
    }

    static byte[] read(File f) throws Throwable {
        FileInputStream in = new FileInputStream(f);
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] b = new byte[4096];
        int k;
        while ((k = in.read(b)) > 0) {
            bo.write(b, 0, k);
        }
        in.close();
        return bo.toByteArray();
    }

    public static int portOf(int pid) {
        ArrayList<JSONObject> ls = list();
        for (int i = 0; i < ls.size(); i++) {
            if (ls.get(i).optInt("pid", 0) == pid) {
                return ls.get(i).optInt("port", 0);
            }
        }
        return 0;
    }

    public static String call(int pid, String method, JSONObject params) {
        int port = portOf(pid);
        if (port <= 0) {
            return null;
        }
        try {
            JSONObject body = new JSONObject();
            body.put("method", method);
            JSONObject ps = params == null ? new JSONObject() : new JSONObject(params.toString());
            ps.remove("pid");
            body.put("params", ps);
            return post(port, "/call", body.toString());
        } catch (Throwable t) {
            return null;
        }
    }

    public static String get(int port, String path, int ms) {
        HttpURLConnection c = null;
        try {
            URL u = new URL("http://127.0.0.1:" + port + path);
            c = (HttpURLConnection) u.openConnection();
            c.setConnectTimeout(ms);
            c.setReadTimeout(ms);
            c.setRequestMethod("GET");
            String k = Bridge.pass();
            if (k != null && k.length() > 0) {
                c.setRequestProperty("Authorization", "Bearer " + k);
            }
            if (c.getResponseCode() >= 400) {
                return null;
            }
            return text(c.getInputStream());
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

    public static String post(int port, String path, String body) {
        HttpURLConnection c = null;
        try {
            URL u = new URL("http://127.0.0.1:" + port + path);
            c = (HttpURLConnection) u.openConnection();
            c.setConnectTimeout(2500);
            c.setReadTimeout(8000);
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            String k = Bridge.pass();
            if (k != null && k.length() > 0) {
                c.setRequestProperty("Authorization", "Bearer " + k);
            }
            OutputStream o = c.getOutputStream();
            o.write(body.getBytes("UTF-8"));
            o.flush();
            o.close();
            if (c.getResponseCode() >= 400) {
                return null;
            }
            return text(c.getInputStream());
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

    static String text(InputStream in) throws Throwable {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] b = new byte[4096];
        int k;
        while ((k = in.read(b)) > 0) {
            bo.write(b, 0, k);
        }
        in.close();
        return new String(bo.toByteArray(), "UTF-8");
    }
}

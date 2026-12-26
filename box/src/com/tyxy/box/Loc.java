package com.tyxy.box;

import android.content.Context;
import android.os.Parcel;

import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class Loc {
    static final double PI = 3.1415926535897932384626;
    static final double A = 6378245.0;
    static final double EE = 0.00669342162296594323;

    static boolean outOfChina(double lat, double lng) {
        return lng < 72.004 || lng > 137.8347 || lat < 0.8293 || lat > 55.8271;
    }

    static double tLat(double x, double y) {
        double r = -100.0 + 2.0 * x + 3.0 * y + 0.2 * y * y + 0.1 * x * y + 0.2 * Math.sqrt(Math.abs(x));
        r += (20.0 * Math.sin(6.0 * x * PI) + 20.0 * Math.sin(2.0 * x * PI)) * 2.0 / 3.0;
        r += (20.0 * Math.sin(y * PI) + 40.0 * Math.sin(y / 3.0 * PI)) * 2.0 / 3.0;
        r += (160.0 * Math.sin(y / 12.0 * PI) + 320 * Math.sin(y * PI / 30.0)) * 2.0 / 3.0;
        return r;
    }

    static double tLng(double x, double y) {
        double r = 300.0 + x + 2.0 * y + 0.1 * x * x + 0.1 * x * y + 0.1 * Math.sqrt(Math.abs(x));
        r += (20.0 * Math.sin(6.0 * x * PI) + 20.0 * Math.sin(2.0 * x * PI)) * 2.0 / 3.0;
        r += (20.0 * Math.sin(x * PI) + 40.0 * Math.sin(x / 3.0 * PI)) * 2.0 / 3.0;
        r += (150.0 * Math.sin(x / 12.0 * PI) + 300.0 * Math.sin(x / 30.0 * PI)) * 2.0 / 3.0;
        return r;
    }

    public static double[] wgs2gcj(double lat, double lng) {
        if (outOfChina(lat, lng)) {
            return new double[]{lat, lng};
        }
        double dLat = tLat(lng - 105.0, lat - 35.0);
        double dLng = tLng(lng - 105.0, lat - 35.0);
        double radLat = lat / 180.0 * PI;
        double magic = Math.sin(radLat);
        magic = 1 - EE * magic * magic;
        double sqrtMagic = Math.sqrt(magic);
        dLat = (dLat * 180.0) / ((A * (1 - EE)) / (magic * sqrtMagic) * PI);
        dLng = (dLng * 180.0) / (A / sqrtMagic * Math.cos(radLat) * PI);
        return new double[]{lat + dLat, lng + dLng};
    }

    public static double[] gcj2wgs(double lat, double lng) {
        if (outOfChina(lat, lng)) {
            return new double[]{lat, lng};
        }
        double[] g = wgs2gcj(lat, lng);
        return new double[]{lat * 2 - g[0], lng * 2 - g[1]};
    }

    public static volatile boolean routeOn;
    public static volatile boolean routeLoop;
    public static volatile boolean driftOn;
    public static volatile double driftM = 3.0;
    public static volatile float accuracy = 6f;
    public static volatile float speedMps;
    public static volatile float bearing;
    public static volatile double altitude;
    public static volatile int refreshMs = 700;
    public static volatile double lastLat;
    public static volatile double lastLng;
    public static volatile long ticks;

    static Thread rt;
    static final double[] LOCK = new double[0];

    public static double meters(double a1, double o1, double a2, double o2) {
        double r = 6371000.0;
        double dLat = (a2 - a1) * PI / 180.0;
        double dLng = (o2 - o1) * PI / 180.0;
        double s1 = Math.sin(dLat / 2.0);
        double s2 = Math.sin(dLng / 2.0);
        double q = s1 * s1 + Math.cos(a1 * PI / 180.0) * Math.cos(a2 * PI / 180.0) * s2 * s2;
        return 2.0 * r * Math.asin(Math.min(1.0, Math.sqrt(q)));
    }

    static void set(Object o, String f, Object v) {
        try {
            java.lang.reflect.Field fd = o.getClass().getDeclaredField(f);
            fd.setAccessible(true);
            fd.set(o, v);
        } catch (Throwable t) {
        }
    }

    public static Object makeLoc(double lat, double lng) throws Exception {
        Class<?> blC = Class.forName("top.niunaijun.blackbox.entity.location.BLocation");
        Constructor<?> ctor = blC.getConstructor(double.class, double.class);
        Object loc = ctor.newInstance(lat, lng);
        set(loc, "mAccuracy", Float.valueOf(accuracy));
        set(loc, "mAltitude", Double.valueOf(altitude));
        set(loc, "mSpeed", Float.valueOf(speedMps));
        set(loc, "mBearing", Float.valueOf(bearing));
        return loc;
    }

    public static double[] drift(double lat, double lng, double m) {
        if (m <= 0) {
            return new double[]{lat, lng};
        }
        double ang = Math.random() * 2.0 * PI;
        double rad = Math.random() * m;
        double dLat = rad * Math.cos(ang) / 111320.0;
        double dLng = rad * Math.sin(ang) / (111320.0 * Math.cos(lat * PI / 180.0) + 1e-9);
        return new double[]{lat + dLat, lng + dLng};
    }

    public static String push(Context c, int uid, String pkg, double lat, double lng) {
        try {
            Class<?> svcC = Class.forName("top.niunaijun.blackbox.core.system.location.BLocationManagerService");
            Object svc = svcC.getMethod("get").invoke(null);
            Method set = svcC.getMethod("setLocation", int.class, String.class,
                    Class.forName("top.niunaijun.blackbox.entity.location.BLocation"));
            set.invoke(svc, uid, pkg, makeLoc(lat, lng));
            lastLat = lat;
            lastLng = lng;
            ticks++;
            return "ok";
        } catch (Throwable t) {
            return "fail:" + t;
        }
    }

    public static String save() {
        try {
            Class<?> svcC = Class.forName("top.niunaijun.blackbox.core.system.location.BLocationManagerService");
            Object svc = svcC.getMethod("get").invoke(null);
            svcC.getMethod("save").invoke(svc);
            return "ok";
        } catch (Throwable t) {
            return "fail:" + t;
        }
    }

    public static String startRoute(final Context c, final int uid, final String pkg,
                                    final double a1, final double o1, final double a2, final double o2,
                                    double kmh, final boolean lp) {
        stopRoute();
        double dist = meters(a1, o1, a2, o2);
        double v = kmh * 1000.0 / 3600.0;
        if (v <= 0.2) {
            v = 1.2;
        }
        final double spd = v;
        final long dur = dist <= 0.001 ? 0 : (long) (dist / v * 1000.0);
        synchronized (LOCK) {
            routeOn = true;
            routeLoop = lp;
            rt = new Thread(new Runnable() {
                public void run() {
                    long t0 = System.currentTimeMillis();
                    boolean back = false;
                    try {
                    while (routeOn) {
                        try {
                        long el = System.currentTimeMillis() - t0;
                        double k = dur <= 0 ? 1.0 : Math.min(1.0, (double) el / (double) dur);
                        if (back) {
                            k = 1.0 - k;
                        }
                        double lat = a1 + (a2 - a1) * k;
                        double lng = o1 + (o2 - o1) * k;
                        double[] p = driftOn ? drift(lat, lng, driftM) : new double[]{lat, lng};
                        speedMps = (float) spd;
                        bearing = (float) (Math.atan2((o2 - o1) * Math.cos(lat * PI / 180.0), a2 - a1) * 180.0 / PI);
                        if (bearing < 0) {
                            bearing += 360f;
                        }
                        push(c, uid, pkg, p[0], p[1]);
                        save();
                        if (k >= 1.0 && !back) {
                            if (!routeLoop) {
                                break;
                            }
                            back = true;
                            t0 = System.currentTimeMillis();
                        } else if (k <= 0.0 && back) {
                            back = false;
                            t0 = System.currentTimeMillis();
                        }
                        sleep(refreshMs);
                        } catch (Throwable t) {
                            sleep(refreshMs);
                        }
                    }
                    } finally {
                        routeOn = false;
                        speedMps = 0;
                    }
                }
            }, "tyxy-route");
            rt.setDaemon(true);
            rt.start();
        }
        return "ok:" + (long) dist + "m/" + (dur / 1000L) + "s";
    }

    public static void stopRoute() {
        routeOn = false;
        Thread t = rt;
        rt = null;
        if (t != null) {
            try {
                t.interrupt();
            } catch (Throwable x) {
            }
        }
        speedMps = 0;
    }

    static void sleep(long ms) {
        try {
            Thread.sleep(ms < 200 ? 200 : ms);
        } catch (Throwable t) {
        }
    }

    public static String status() {
        if (!routeOn) {
            return "没在走，最后一跳 " + fmt(lastLat) + ", " + fmt(lastLng) + " 共 " + ticks + " 次";
        }
        return "在走 " + fmt(lastLat) + ", " + fmt(lastLng) + " 速度 " + String.format(java.util.Locale.US, "%.1f", speedMps * 3.6)
                + "km/h 方向 " + (int) bearing + "° 已 " + ticks + " 次";
    }

    public static String fmt(double v) {

        return String.format(java.util.Locale.US, "%.6f", v);
    }

    static File confFile(Context c) {
        return new File(new File(c.getDataDir(), "blackbox"), "system/fake-location.conf");
    }

    public static String apply(Context c, List<String[]> all) {
        try {
            Class<?> svcC = Class.forName("top.niunaijun.blackbox.core.system.location.BLocationManagerService");
            Object svc = svcC.getMethod("get").invoke(null);
            Class<?> blC = Class.forName("top.niunaijun.blackbox.entity.location.BLocation");
            Constructor<?> ctor = blC.getConstructor(double.class, double.class);
            Method set = svcC.getMethod("setLocation", int.class, String.class, blC);
            Method save = svcC.getMethod("save");
            int n = 0;
            for (int i = 0; i < all.size(); i++) {
                String[] r = all.get(i);
                int uid = Integer.parseInt(r[1]);
                Object loc = null;
                if (r.length > 3 && "1".equals(r[3])) {
                    loc = makeLoc(Double.parseDouble(r[2].split(",")[0]), Double.parseDouble(r[2].split(",")[1]));
                }
                set.invoke(svc, uid, r[0], loc);
                n++;
            }
            save.invoke(svc);
            return "ok:" + n;
        } catch (Throwable t) {
            try {
                return "file:" + writeFile(c, all);
            } catch (Throwable t2) {
                return "fail:" + t + "/" + t2;
            }
        }
    }

    static int writeFile(Context c, List<String[]> all) throws Exception {
        Class<?> cfgC = Class.forName("top.niunaijun.blackbox.entity.location.BLocationConfig");
        Class<?> blC = Class.forName("top.niunaijun.blackbox.entity.location.BLocation");
        Constructor<?> ctor = blC.getConstructor(double.class, double.class);
        Method wr = cfgC.getMethod("writeToParcel", Parcel.class, int.class);
        Parcel p = Parcel.obtain();
        Object g = cfgC.newInstance();
        wr.invoke(g, p, 0);
        HashMap<Integer, HashMap<String, Object>> byUser = new HashMap<Integer, HashMap<String, Object>>();
        for (int i = 0; i < all.size(); i++) {
            String[] r = all.get(i);
            if (r.length <= 3 || !"1".equals(r[3])) {
                continue;
            }
            int uid = Integer.parseInt(r[1]);
            HashMap<String, Object> m = byUser.get(uid);
            if (m == null) {
                m = new HashMap<String, Object>();
                byUser.put(uid, m);
            }
            Object cfg = cfgC.newInstance();
            String[] ll = r[2].split(",");
            cfg.getClass().getField("location").set(cfg, makeLoc(Double.parseDouble(ll[0]), Double.parseDouble(ll[1])));
            m.put(r[0], cfg);
        }
        p.writeInt(byUser.size());
        for (Integer uid : byUser.keySet()) {
            p.writeInt(uid.intValue());
            p.writeMap(byUser.get(uid));
        }
        p.setDataPosition(0);
        byte[] b = p.marshall();
        p.recycle();
        File f = confFile(c);
        File d = f.getParentFile();
        if (d != null && !d.exists()) {
            d.mkdirs();
        }
        Io.writeAtomic(f, b);
        return byUser.size();
    }

    public static ArrayList<String[]> parse(String raw) {
        ArrayList<String[]> out = new ArrayList<String[]>();
        if (raw == null) {
            return out;
        }
        String[] ls = raw.split("\n");
        for (int i = 0; i < ls.length; i++) {
            String s = ls[i].trim();
            if (s.length() == 0) {
                continue;
            }
            String[] f = s.split("\\|");
            if (f.length >= 4) {
                out.add(new String[]{f[0], f[1], f[2], f[3]});
            }
        }
        return out;
    }

    public static String dump(List<String[]> list) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            String[] r = list.get(i);
            sb.append(r[0]).append('|').append(r[1]).append('|').append(r[2]).append('|').append(r[3]).append('\n');
        }
        return sb.toString();
    }
}

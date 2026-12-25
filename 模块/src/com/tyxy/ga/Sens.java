package com.tyxy.ga;

import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

public class Sens {

    public static volatile boolean on;
    public static volatile float gyroX;
    public static volatile float gyroY;
    public static volatile float gyroZ;
    public static volatile float gyroK = 1f;
    public static volatile float accX;
    public static volatile float accY;
    public static volatile float accZ;
    public static volatile boolean freeze;
    public static volatile int hits;

    public static volatile boolean aimOn;
    public static volatile float aimDx;
    public static volatile float aimDy;
    public static volatile float aimK = 0.0016f;
    public static volatile float aimDecay = 0.45f;
    public static volatile boolean aimSwap;
    public static volatile boolean aimFlipX;
    public static volatile boolean aimFlipY;
    public static volatile int aimHits;

    static boolean installed;

    public static void install() {
        if (installed) {
            return;
        }
        installed = true;
        try {
            XposedBridge.hookAllMethods(SensorManager.class, "registerListener", new XC_MethodHook() {
                protected void beforeHookedMethod(MethodHookParam p) {
                    if (!on) {
                        return;
                    }
                    try {
                        Object[] a = p.args;
                        for (int i = 0; i < a.length; i++) {
                            if (a[i] instanceof SensorEventListener) {
                                SensorEventListener d = (SensorEventListener) a[i];
                                if (d instanceof Proxy) {
                                    return;
                                }
                                int type = 0;
                                for (int k = 0; k < a.length; k++) {
                                    if (a[k] instanceof Sensor) {
                                        type = ((Sensor) a[k]).getType();
                                    }
                                }
                                a[i] = new Proxy(d, type);
                                return;
                            }
                        }
                    } catch (Throwable t) {
                    }
                }
            });
            Matrix.add("Sens", "SensorManager#registerListener", true, true, null);
        } catch (Throwable t) {
            Matrix.add("Sens", "SensorManager#registerListener", true, false, String.valueOf(t));
            Rec.add("传感器注入挂不上：" + t.getMessage());
        }
    }

    static void mod(SensorEvent e, int type) {
        if (e == null || e.values == null || e.values.length < 3) {
            return;
        }
        hits++;
        float[] v = e.values;
        if (freeze) {
            if (v[0] != 0 || v[1] != 0 || v[2] != 0) {
                v[0] = 0;
                v[1] = 0;
                v[2] = 0;
            }
            return;
        }
        if (type == Sensor.TYPE_GYROSCOPE || type == Sensor.TYPE_GYROSCOPE_UNCALIBRATED) {
            v[0] = v[0] * gyroK + gyroX;
            v[1] = v[1] * gyroK + gyroY;
            v[2] = v[2] * gyroK + gyroZ;
            if (aimOn && (aimDx != 0f || aimDy != 0f)) {
                float dx = aimDx;
                float dy = aimDy;
                if (aimFlipX) {
                    dx = -dx;
                }
                if (aimFlipY) {
                    dy = -dy;
                }
                if (aimSwap) {
                    float t0 = dx;
                    dx = dy;
                    dy = t0;
                }
                v[0] = v[0] + dx * aimK;
                v[1] = v[1] + dy * aimK;
                aimDx = aimDx - dx * aimDecay;
                aimDy = aimDy - dy * aimDecay;
                if (Math.abs(aimDx) < 1f) {
                    aimDx = 0f;
                }
                if (Math.abs(aimDy) < 1f) {
                    aimDy = 0f;
                }
                aimHits++;
            }
        } else if (type == Sensor.TYPE_ACCELEROMETER || type == Sensor.TYPE_ACCELEROMETER_UNCALIBRATED) {
            v[0] = v[0] + accX;
            v[1] = v[1] + accY;
            v[2] = v[2] + accZ;
        }
    }

    public static void lock(float dx, float dy) {
        aimDx = dx;
        aimDy = dy;
    }

    public static String aimText() {
        if (!aimOn) {
            return "关";
        }
        return "开 · 灵敏度 " + aimK + " · 衰减 " + aimDecay + (aimSwap ? " · XY 互换" : "") + (aimFlipX ? " · X 反向" : "") + (aimFlipY ? " · Y 反向" : "") + " · 已注入 " + aimHits + " 帧";
    }

    public static String aimHint() {
        return "陀螺仪游戏里视角是靠陀螺仪转的，模块在这一层加一点角速度，就能把准星往你要的方向推。屏幕上差多少像素就用脚本或透视那边把偏移交给 lock(dx,dy)，每帧注入一点并自动衰减，推到位就停。不同游戏的轴和方向不一样，下面的互换、反向四个开关就是给你对轴用的。";
    }

    public static void setAim(boolean b) {
        aimOn = b;
        if (!b) {
            aimDx = 0f;
            aimDy = 0f;
        }
        Cfg.put("sensaim", b ? "1" : "0");
    }

    public static void load() {
        aimOn = "1".equals(Cfg.get("sensaim", "0"));
        aimSwap = "1".equals(Cfg.get("sensaim_swap", "0"));
        aimFlipX = "1".equals(Cfg.get("sensaim_fx", "0"));
        aimFlipY = "1".equals(Cfg.get("sensaim_fy", "0"));
        try {
            aimK = Float.parseFloat(Cfg.get("sensaim_k", "0.0016"));
        } catch (Throwable t) {
            aimK = 0.0016f;
        }
        try {
            aimDecay = Float.parseFloat(Cfg.get("sensaim_d", "0.45"));
        } catch (Throwable t) {
            aimDecay = 0.45f;
        }
        if (aimK <= 0) {
            aimK = 0.0016f;
        }
        if (aimDecay < 0.05f || aimDecay > 0.95f) {
            aimDecay = 0.45f;
        }
    }

    public static void reset() {
        gyroX = 0;
        gyroY = 0;
        gyroZ = 0;
        gyroK = 1;
        accX = 0;
        accY = 0;
        accZ = 0;
        freeze = false;
    }

    public static class Proxy implements SensorEventListener {
        final SensorEventListener d;
        final int type;

        public Proxy(SensorEventListener d, int type) {
            this.d = d;
            this.type = type;
        }

        public void onSensorChanged(SensorEvent e) {
            try {
                mod(e, type);
            } catch (Throwable t) {
            }
            try {
                d.onSensorChanged(e);
            } catch (Throwable t) {
            }
        }

        public void onAccuracyChanged(Sensor s, int a) {
            try {
                d.onAccuracyChanged(s, a);
            } catch (Throwable t) {
            }
        }
    }
}
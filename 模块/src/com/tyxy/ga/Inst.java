package com.tyxy.ga;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

public class Inst {

    public static class T {
        public Class<?> c;
        public final ArrayList<WeakReference<Object>> refs = new ArrayList<WeakReference<Object>>();
    }

    static final HashMap<String, T> MAP = new HashMap<String, T>();

    public static String watch(String name) {
        if (MAP.containsKey(name)) {
            return "已经在盯着了，共 " + alive(name) + " 个活实例";
        }
        Class<?> c = Cls.find(name);
        if (c == null) {
            return "找不到这个类";
        }
        final T t = new T();
        t.c = c;
        try {
            XposedBridge.hookAllConstructors(c, new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam p) {
                    try {
                        if (p.thisObject == null) {
                            return;
                        }
                        synchronized (t.refs) {
                            if (t.refs.size() > 3000) {
                                t.refs.remove(0);
                            }
                            t.refs.add(new WeakReference<Object>(p.thisObject));
                        }
                    } catch (Throwable e) {
                    }
                }
            });
        } catch (Throwable e) {
            return "挂构造函数失败：" + e;
        }
        MAP.put(name, t);
        return "开始盯 " + name + "：之后新建的实例都会被记下来（之前已经存在的抓不到）";
    }

    public static int alive(String name) {
        T t = MAP.get(name);
        if (t == null) {
            return 0;
        }
        int n = 0;
        synchronized (t.refs) {
            for (int i = t.refs.size() - 1; i >= 0; i--) {
                if (t.refs.get(i).get() == null) {
                    t.refs.remove(i);
                } else {
                    n++;
                }
            }
        }
        return n;
    }

    public static String list(String name) {
        T t = MAP.get(name);
        if (t == null) {
            return "还没盯这个类";
        }
        alive(name);
        StringBuilder b = new StringBuilder();
        int shown = 0;
        synchronized (t.refs) {
            for (int i = t.refs.size() - 1; i >= 0 && shown < 20; i--) {
                Object o = t.refs.get(i).get();
                if (o == null) {
                    continue;
                }
                shown++;
                b.append('#').append(shown).append("  ").append(o.getClass().getName()).append('@').append(Integer.toHexString(System.identityHashCode(o))).append('\n');
                Field[] fs = t.c.getDeclaredFields();
                int k = 0;
                for (int q = 0; q < fs.length && k < 14; q++) {
                    try {
                        fs[q].setAccessible(true);
                        Object v = fs[q].get(o);
                        if (v == null || v instanceof Number || v instanceof Boolean || v instanceof String) {
                            b.append("   ").append(fs[q].getName()).append(" = ").append(v).append('\n');
                            k++;
                        }
                    } catch (Throwable e) {
                    }
                }
                b.append('\n');
            }
        }
        return b.length() == 0 ? "还没有活实例。先去游戏里触发它的创建（进战斗、开背包），再回来刷新。" : b.toString();
    }

    public static String setFirst(String name, String field, double v) {
        T t = MAP.get(name);
        if (t == null) {
            return "还没盯这个类";
        }
        synchronized (t.refs) {
            for (int i = t.refs.size() - 1; i >= 0; i--) {
                Object o = t.refs.get(i).get();
                if (o == null) {
                    continue;
                }
                try {
                    Field f = t.c.getDeclaredField(field);
                    f.setAccessible(true);
                    Class<?> ty = f.getType();
                    if (ty == int.class) {
                        f.setInt(o, (int) v);
                    } else if (ty == long.class) {
                        f.setLong(o, (long) v);
                    } else if (ty == float.class) {
                        f.setFloat(o, (float) v);
                    } else if (ty == double.class) {
                        f.setDouble(o, v);
                    } else if (ty == short.class) {
                        f.setShort(o, (short) v);
                    } else if (ty == byte.class) {
                        f.setByte(o, (byte) v);
                    } else if (ty == boolean.class) {
                        f.setBoolean(o, v != 0);
                    } else {
                        return "字段 " + field + " 是 " + ty.getName() + "，不是数字/布尔";
                    }
                    return "已改最新那个实例的 " + field + " = " + v;
                } catch (Throwable e) {
                    return "改失败：" + e;
                }
            }
        }
        return "没有活实例";
    }

    public static String keys() {
        StringBuilder b = new StringBuilder();
        for (String k : MAP.keySet()) {
            b.append(k).append('\n');
        }
        return b.toString();
    }
}
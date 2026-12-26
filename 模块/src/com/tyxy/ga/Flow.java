package com.tyxy.ga;

import android.app.Activity;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.util.ArrayList;

public class Flow {

    public static final ArrayList<String> RULES = new ArrayList<String>();
    public static volatile boolean run;
    public static volatile int interval = 500;
    static boolean loaded;
    static volatile String lastMsg = "";
    static final java.util.HashMap<Integer, Long> LAST = new java.util.HashMap<Integer, Long>();

    static File file(Activity a) {
        File d = new File(a.getFilesDir(), "tyxy");
        d.mkdirs();
        return new File(d, "flow.txt");
    }

    public static void reload(Activity a) {
        loaded = false;
        load(a);
    }

    public static void load(Activity a) {
        if (loaded) {
            return;
        }
        loaded = true;
        RULES.clear();
        FileInputStream in = null;
        try {
            File f = file(a);
            byte[] b = new byte[(int) f.length()];
            in = new FileInputStream(f);
            int r = in.read(b);
            if (r <= 0) {
                return;
            }
            String[] ls = new String(b, 0, r, "UTF-8").split("\n");
            for (int i = 0; i < ls.length; i++) {
                String s = ls[i].trim();
                if (s.length() > 0 && !s.startsWith("#")) {
                    RULES.add(s);
                }
            }
        } catch (Throwable t) {
        } finally {
            try {
                if (in != null) {
                    in.close();
                }
            } catch (Throwable t) {
            }
        }
    }

    public static void save(Activity a) {
        try {
            FileOutputStream o = new FileOutputStream(file(a));
            OutputStreamWriter w = new OutputStreamWriter(o, "UTF-8");
            for (int i = 0; i < RULES.size(); i++) {
                w.write(RULES.get(i));
                w.write("\n");
            }
            w.flush();
            w.close();
        } catch (Throwable t) {
        }
    }

    static int typeOf(String t) {
        String s = t.trim().toLowerCase();
        if (s.startsWith("float")) {
            return Mem.FLOAT;
        }
        if (s.startsWith("double")) {
            return Mem.DOUBLE;
        }
        if (s.startsWith("long")) {
            return Mem.LONG;
        }
        if (s.startsWith("short")) {
            return Mem.SHORT;
        }
        if (s.startsWith("byte")) {
            return Mem.BYTE;
        }
        return Mem.INT;
    }

    static long addrOf(String s) {
        String t = s.trim();
        if (t.startsWith("0x") || t.startsWith("0X")) {
            return Long.parseLong(t.substring(2), 16);
        }
        return Long.parseLong(t);
    }

    static boolean cmp(double v, String op, double x) {
        if (op.equals(">")) {
            return v > x;
        }
        if (op.equals("<")) {
            return v < x;
        }
        if (op.equals(">=")) {
            return v >= x;
        }
        if (op.equals("<=")) {
            return v <= x;
        }
        if (op.equals("!=")) {
            return v != x;
        }
        return v == x;
    }

    static boolean cond(String c) {
        return cond(c, -1);
    }

    static boolean cond(String c, int pc) {
        String s = c.trim();
        boolean neg = false;
        if (s.startsWith("!")) {
            neg = true;
            s = s.substring(1).trim();
        }
        boolean r;
        if (s.startsWith("time ") && pc >= 0) {
            try {
                int n = Integer.parseInt(s.substring(5).trim());
                long now = System.currentTimeMillis();
                Long last = LAST.get(Integer.valueOf(pc));
                if (n <= 0) {
                    r = false;
                } else if (last == null || now - last.longValue() >= n * 1000L) {
                    LAST.put(Integer.valueOf(pc), Long.valueOf(now));
                    r = true;
                } else {
                    r = false;
                }
            } catch (Throwable t) {
                r = false;
            }
        } else {
            r = cond1(s);
        }
        return neg ? !r : r;
    }

    static boolean cond1(String c) {
        try {
            String[] p = c.split("\\s+");
            if (p.length == 0) {
                return false;
            }
            if (p[0].equals("mem") && p.length >= 5) {
                return cmp(Mem.peek(addrOf(p[1]), typeOf(p[2])), p[3], Double.parseDouble(p[4]));
            }
            if (p[0].equals("state") && p.length >= 4) {
                Double v = Sync.state(p[1]);
                return v != null && cmp(v.doubleValue(), p[2], Double.parseDouble(p[3]));
            }
            if (p[0].equals("color") && p.length >= 2) {
                String[] a = p[1].split(",");
                if (a.length < 2) {
                    return false;
                }
                int x = Integer.parseInt(a[0].trim());
                int y = Integer.parseInt(a[1].trim());
                int got = Cap.color(x, y);
                if (got < 0) {
                    return false;
                }
                if (a.length >= 3) {
                    int want = (int) Long.parseLong(a[2].replace("#", "").trim(), 16);
                    int tol = a.length > 3 ? Integer.parseInt(a[3].trim()) : 24;
                    int dr = Math.abs(((got >> 16) & 0xFF) - ((want >> 16) & 0xFF));
                    int dg = Math.abs(((got >> 8) & 0xFF) - ((want >> 8) & 0xFF));
                    int db = Math.abs((got & 0xFF) - (want & 0xFF));
                    return Math.max(dr, Math.max(dg, db)) <= tol;
                }
                return true;
            }
            if (p[0].equals("glyph") && p.length >= 4) {
                String[] a = p[1].split(",");
                if (a.length < 4) {
                    return false;
                }
                String txt = Glyph.read(Integer.parseInt(a[0]), Integer.parseInt(a[1]), Integer.parseInt(a[2]), Integer.parseInt(a[3]));
                return txt.contains(p[3]);
            }
            if (p[0].equals("hint") && p.length >= 2) {
                int i = Integer.parseInt(p[1]);
                return i >= 0 && i < Mem.addr.size();
            }
            if (p[0].equals("time") && p.length >= 2) {
                return (System.currentTimeMillis() / 1000) % Integer.parseInt(p[1]) == 0;
            }
        } catch (Throwable t) {
        }
        return false;
    }

    static int label(String name) {
        for (int i = 0; i < RULES.size(); i++) {
            String s = RULES.get(i).trim();
            if (s.startsWith("label ") && s.substring(6).trim().equals(name)) {
                return i;
            }
        }
        return -1;
    }

    static Integer act(String s) {
        try {
            String[] p = s.trim().split("\\s+");
            if (p.length == 0) {
                return null;
            }
            if (p[0].equals("tap") && p.length >= 2) {
                String[] a = p[1].split(",");
                if (a.length >= 2) {
                    Touch.tap(Integer.parseInt(a[0]), Integer.parseInt(a[1]));
                }
            } else if (p[0].equals("swipe") && p.length >= 2) {
                String[] a = p[1].split(",");
                if (a.length >= 4) {
                    Touch.swipe(Integer.parseInt(a[0]), Integer.parseInt(a[1]), Integer.parseInt(a[2]), Integer.parseInt(a[3]), a.length > 4 ? Integer.parseInt(a[4]) : 300);
                }
            } else if (p[0].equals("set") && p.length >= 4) {
                Mem.write(addrOf(p[1]), typeOf(p[2]), Double.parseDouble(p[3]));
            } else if (p[0].equals("toast")) {
                String m = s.substring(s.indexOf("toast") + 5).trim();
                Panel.toastUi(m);
                lastMsg = m;
            } else if (p[0].equals("log")) {
                Panel.log(s.substring(3).trim());
            } else if (p[0].equals("wait") && p.length >= 2) {
                long left = Long.parseLong(p[1]);
                while (left > 0 && run) {
                    long c = Math.min(left, 50);
                    Thread.sleep(c);
                    left -= c;
                }
            } else if (p[0].equals("goto") && p.length >= 2) {
                int i = label(p[1]);
                return i < 0 ? null : Integer.valueOf(i);
            } else if (p[0].equals("state") && p.length >= 3) {
                Sync.setState(p[1], Double.parseDouble(p[2]), true);
            } else if (p[0].equals("stop")) {
                run = false;
            }
        } catch (Throwable t) {
        }
        return null;
    }

    public static String fire() {
        int pc = 0;
        int steps = 0;
        StringBuilder logb = new StringBuilder();
        while (pc >= 0 && pc < RULES.size() && steps < 400) {
            steps++;
            String line = RULES.get(pc).trim();
            if (line.length() == 0 || line.startsWith("#") || line.startsWith("label ")) {
                pc++;
                continue;
            }
            int k = line.indexOf("=>");
            if (k < 0) {
                pc++;
                continue;
            }
            String conds = line.substring(0, k).trim();
            String rest = line.substring(k + 2).trim();
            String[] cs = conds.split("&&");
            boolean all = true;
            for (int j = 0; j < cs.length; j++) {
                if (!cond(cs[j], pc)) {
                    all = false;
                    break;
                }
            }
            int bar = rest.indexOf('|');
            String acts;
            if (bar >= 0) {
                acts = all ? rest.substring(0, bar).trim() : rest.substring(bar + 1).trim();
            } else {
                acts = all ? rest : null;
            }
            if (acts == null || acts.length() == 0) {
                pc++;
                continue;
            }
            logb.append("第 ").append(pc + 1).append(" 条 ");
            Integer jump = null;
            String[] as = acts.split(";");
            for (int j = 0; j < as.length; j++) {
                Integer g = act(as[j]);
                if (g != null) {
                    jump = g;
                    break;
                }
            }
            pc = jump != null ? jump.intValue() : pc + 1;
        }
        return logb.toString();
    }

    public static void start() {
        if (run) {
            return;
        }
        run = true;
        Thread fl = new Thread(new Runnable() {
            public void run() {
                while (run) {
                    try {
                        String r = fire();
                        if (r.length() > 0 && !r.equals(lastMsg)) {
                            Panel.log("流程 " + r);
                            lastMsg = r;
                        }
                        Thread.sleep(Math.max(50, interval));
                    } catch (Throwable t) {
                        try {
                            Thread.sleep(300);
                        } catch (Throwable e) {
                        }
                    }
                }
            }
        }, "tyxy-flow");
        fl.setDaemon(true);
        fl.start();
    }

    public static void stop() {
        run = false;
        LAST.clear();
    }
}
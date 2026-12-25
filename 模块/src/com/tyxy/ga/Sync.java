package com.tyxy.ga;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;

public class Sync {

    public static final int PORT = 47821;
    static ServerSocket ss;
    static Socket up;
    static volatile boolean server;
    static volatile boolean linked;
    static volatile boolean on;
    static final ArrayList<Socket> peers = new ArrayList<Socket>();
    static final ArrayList<String> GOT = new ArrayList<String>();
    static final java.util.HashMap<String, Double> STATE = new java.util.HashMap<String, Double>();

    public static void startServer() {
        if (on) {
            return;
        }
        on = true;
        server = true;
        Thread srv = new Thread(new Runnable() {
            public void run() {
                try {
                    ss = new ServerSocket(PORT);
                    while (on) {
                        final Socket s = ss.accept();
                        synchronized (peers) {
                            for (int i = 0; i < peers.size(); i++) {
                                try {
                                    peers.get(i).close();
                                } catch (Throwable t0) {
                                }
                            }
                            peers.clear();
                            peers.add(s);
                        }
                        s.setSoTimeout(0);
                        linked = true;
                        Panel.log("同步：接上一个实例（旧连接已清理）");
                        Thread rr = new Thread(new Runnable() {
                            public void run() {
                                readLoop(s);
                            }
                        }, "tyxy-sync-r");
                        rr.setDaemon(true);
                        rr.start();
                    }
                } catch (Throwable t) {
                    Panel.log("同步总线起不来：" + t.getMessage() + "（端口 " + PORT + " 被别的实例占了？改成「连主」）");
                    on = false;
                    linked = false;
                }
            }
        }, "tyxy-sync-s");
        srv.setDaemon(true);
        srv.start();
    }

    public static void connect() {
        if (on) {
            return;
        }
        on = true;
        server = false;
        linked = false;
        Thread cli = new Thread(new Runnable() {
            public void run() {
                int tries = 0;
                while (on && !server && !linked) {
                    try {
                        up = new Socket("127.0.0.1", PORT);
                        up.setSoTimeout(0);
                        linked = true;
                        tries = 0;
                        Panel.log("同步：连上了主实例");
                        readLoop(up);
                        linked = false;
                        if (!on) {
                            break;
                        }
                        Panel.log("同步：和主实例断了，2 秒后重连");
                    } catch (Throwable t) {
                        tries++;
                        if (tries == 1 || tries % 5 == 0) {
                            Panel.log("同步：连不上（第 " + tries + " 次），另一个实例还没开总线？");
                        }
                    }
                    try {
                        Thread.sleep(2000);
                    } catch (Throwable t) {
                    }
                }
                linked = false;
            }
        }, "tyxy-sync-c");
        cli.setDaemon(true);
        cli.start();
    }

    static void readLoop(Socket s) {
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(s.getInputStream(), "UTF-8"));
            String line;
            while ((line = r.readLine()) != null) {
                final String cmd = line;
                synchronized (GOT) {
                    GOT.add(cmd);
                    if (GOT.size() > 100) {
                        GOT.remove(0);
                    }
                }
                Panel.log("同步收到：" + cmd);
                Work.run(new Runnable() {
                    public void run() {
                        exec(cmd);
                    }
                });
            }
        } catch (Throwable t) {
        } finally {
            synchronized (peers) {
                peers.remove(s);
                if (peers.isEmpty()) {
                    linked = false;
                }
            }
            try {
                s.close();
            } catch (Throwable t2) {
            }
            if (!server) {
                linked = false;
            }
        }
    }

    public static void send(String cmd) {
        if (!on) {
            Panel.toastUi("先开总线（工具页）");
            return;
        }
        if (server) {
            boolean any = false;
            synchronized (peers) {
                any = !peers.isEmpty();
                for (int i = peers.size() - 1; i >= 0; i--) {
                    try {
                        OutputStreamWriter w = new OutputStreamWriter(peers.get(i).getOutputStream(), "UTF-8");
                        w.write(cmd + "\n");
                        w.flush();
                    } catch (Throwable t) {
                        peers.remove(i);
                    }
                }
                if (peers.isEmpty()) {
                    linked = false;
                }
            }
            if (!any) {
                Panel.toastUi("还没实例连上来");
            }
        } else if (up != null && linked) {
            try {
                OutputStreamWriter w = new OutputStreamWriter(up.getOutputStream(), "UTF-8");
                w.write(cmd + "\n");
                w.flush();
            } catch (Throwable t) {
                linked = false;
                Panel.log("同步：发不出去，等重连");
            }
        } else {
            Panel.toastUi("还没连上主实例");
        }
    }

    public static void exec(String cmd) {
        try {
            String[] p = cmd.trim().split("\\s+");
            if (p.length == 0) {
                return;
            }
            if (p[0].equals("tap") && p.length >= 2) {
                String[] a = p[1].split(",");
                Touch.tap(Integer.parseInt(a[0]), Integer.parseInt(a[1]));
            } else if (p[0].equals("swipe") && p.length >= 2) {
                String[] a = p[1].split(",");
                Touch.swipe(Integer.parseInt(a[0]), Integer.parseInt(a[1]), Integer.parseInt(a[2]), Integer.parseInt(a[3]), a.length > 4 ? Integer.parseInt(a[4]) : 300);
            } else if (p[0].equals("set") && p.length >= 4) {
                long addr = p[1].startsWith("0x") ? Long.parseLong(p[1].substring(2), 16) : Long.parseLong(p[1]);
                Mem.write(addr, Mem.INT, Double.parseDouble(p[3]));
            } else if (p[0].equals("script")) {
                String code = cmd.substring(cmd.indexOf("script") + 6).trim();
                if (Panel.act() != null) {
                    Vm.run(code, Panel.act());
                }
            } else if (p[0].equals("toast")) {
                Panel.toastUi(cmd.substring(5).trim());
            } else if (p[0].equals("state") && p.length >= 3) {
                synchronized (STATE) {
                    STATE.put(p[1], Double.valueOf(Double.parseDouble(p[2])));
                }
            }
        } catch (Throwable t) {
        }
    }

    public static Double state(String name) {
        synchronized (STATE) {
            return STATE.get(name);
        }
    }

    public static void setState(String name, double v, boolean send) {
        synchronized (STATE) {
            STATE.put(name, Double.valueOf(v));
        }
        if (send) {
            send("state " + name + " " + (long) v);
        }
    }

    public static String states() {
        StringBuilder b = new StringBuilder();
        synchronized (STATE) {
            for (String k : STATE.keySet()) {
                b.append(k).append('=').append(STATE.get(k)).append("  ");
            }
        }
        return b.toString();
    }

    public static void stop() {
        on = false;
        linked = false;
        try {
            if (ss != null) {
                ss.close();
            }
        } catch (Throwable t) {
        }
        synchronized (peers) {
            for (int i = 0; i < peers.size(); i++) {
                try {
                    peers.get(i).close();
                } catch (Throwable t) {
                }
            }
            peers.clear();
        }
        try {
            if (up != null) {
                up.close();
            }
        } catch (Throwable t) {
        }
    }

    public static String state() {
        if (!on) {
            return "总线：关";
        }
        if (server) {
            return "总线：主（" + peers.size() + " 个跟随）";
        }
        return linked ? "总线：从（已连上）" : "总线：从（还没连上，正在重试）";
    }
}
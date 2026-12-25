package com.tyxy.ga;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.Build;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.ArrayList;
import java.util.List;

public class Able extends AccessibilityService {

    public static volatile Able inst;
    public static volatile long since;
    public static volatile int tapCount;
    public static volatile int clickCount;
    public static volatile String last = "";

    static final int MAXN = 900;

    public static boolean ready() {
        return inst != null;
    }

    public void onServiceConnected() {
        super.onServiceConnected();
        inst = this;
        since = System.currentTimeMillis();
        try {
            Cfg.put("able_on", "1");
        } catch (Throwable t) {
        }
    }

    public void onDestroy() {
        inst = null;
        try {
            Cfg.put("able_on", "0");
        } catch (Throwable t) {
        }
        super.onDestroy();
    }

    public void onInterrupt() {
    }

    public void onAccessibilityEvent(AccessibilityEvent e) {
    }

    public static String status() {
        if (!ready()) {
            return "没连上（去设置里打开「田园蜥蜴辅助」的无障碍开关）";
        }
        long s = (System.currentTimeMillis() - since) / 1000L;
        return "已连上 · 用了 " + (s / 60) + " 分 " + (s % 60) + " 秒 · 点 " + tapCount + " 次 · 按文字点 " + clickCount + " 次";
    }

    public static String hint() {
        return "这是第三条路：不 root、不用容器，靠系统给的无障碍能力点屏幕、读界面文字。开关在系统设置里，模块只能帮你跳过去，不能替你打开。连上之后，点屏幕、按文字点控件、返回、回主页这些都能用，AI 接口和脚本里同名的方法也一起通了。";
    }

    public static boolean tap(float x, float y) {
        if (inst == null || Build.VERSION.SDK_INT < 24) {
            return false;
        }
        try {
            Path p = new Path();
            p.moveTo(x, y);
            GestureDescription.StrokeDescription st = new GestureDescription.StrokeDescription(p, 0, 40);
            GestureDescription g = new GestureDescription.Builder().addStroke(st).build();
            boolean r = inst.dispatchGesture(g, null, null);
            if (r) {
                tapCount++;
                last = "点在 " + (int) x + "," + (int) y;
            }
            return r;
        } catch (Throwable t) {
            last = "手势被拒：" + t.getMessage();
            return false;
        }
    }

    public static boolean swipe(float x1, float y1, float x2, float y2, int ms) {
        if (inst == null || Build.VERSION.SDK_INT < 24) {
            return false;
        }
        try {
            Path p = new Path();
            p.moveTo(x1, y1);
            p.lineTo(x2, y2);
            int d = ms < 60 ? 60 : ms;
            GestureDescription.StrokeDescription st = new GestureDescription.StrokeDescription(p, 0, d);
            GestureDescription g = new GestureDescription.Builder().addStroke(st).build();
            boolean r = inst.dispatchGesture(g, null, null);
            if (r) {
                last = "划了 " + (int) x1 + "," + (int) y1 + " → " + (int) x2 + "," + (int) y2;
            }
            return r;
        } catch (Throwable t) {
            last = "滑动被拒：" + t.getMessage();
            return false;
        }
    }

    public static boolean back() {
        return global(AccessibilityService.GLOBAL_ACTION_BACK, "返回");
    }

    public static boolean home() {
        return global(AccessibilityService.GLOBAL_ACTION_HOME, "回主页");
    }

    public static boolean recents() {
        return global(AccessibilityService.GLOBAL_ACTION_RECENTS, "最近任务");
    }

    public static boolean notifyDown() {
        if (Build.VERSION.SDK_INT >= 31) {
            return global(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS, "下拉通知");
        }
        return global(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS, "下拉通知");
    }

    static boolean global(int what, String nm) {
        if (inst == null) {
            return false;
        }
        try {
            boolean r = inst.performGlobalAction(what);
            if (r) {
                last = nm;
            }
            return r;
        } catch (Throwable t) {
            return false;
        }
    }

    static AccessibilityNodeInfo root() {
        if (inst == null) {
            return null;
        }
        try {
            return inst.getRootInActiveWindow();
        } catch (Throwable t) {
            return null;
        }
    }

    public static String text() {
        AccessibilityNodeInfo r = root();
        if (r == null) {
            return "读不到当前界面（可能刚切换，或者这个界面不让读）";
        }
        ArrayList<String> out = new ArrayList<String>();
        try {
            walk(r, out, 0);
        } catch (Throwable t) {
        }
        if (out.size() == 0) {
            return "当前界面没有可读文字";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < out.size(); i++) {
            if (i > 0) {
                sb.append('\n');
            }
            sb.append(out.get(i));
        }
        return sb.toString();
    }

    static void walk(AccessibilityNodeInfo n, ArrayList<String> out, int d) {
        if (n == null || d > 40 || out.size() > 300) {
            return;
        }
        try {
            CharSequence tx = n.getText();
            CharSequence ds = n.getContentDescription();
            String s = tx == null ? "" : tx.toString().trim();
            if (s.length() == 0 && ds != null) {
                s = ds.toString().trim();
            }
            if (s.length() > 0) {
                Rect rc = new Rect();
                n.getBoundsInScreen(rc);
                out.add(s + "  [" + rc.left + "," + rc.top + "," + rc.right + "," + rc.bottom + "]");
            }
            int c = n.getChildCount();
            for (int i = 0; i < c; i++) {
                walk(n.getChild(i), out, d + 1);
            }
        } catch (Throwable t) {
        }
    }

    public static String find(String want) {
        if (want == null || want.length() == 0) {
            return "要找什么？";
        }
        AccessibilityNodeInfo r = root();
        if (r == null) {
            return "读不到当前界面";
        }
        List<AccessibilityNodeInfo> hit = new ArrayList<AccessibilityNodeInfo>();
        try {
            List<AccessibilityNodeInfo> a = r.findAccessibilityNodeInfosByText(want);
            if (a != null) {
                hit.addAll(a);
            }
        } catch (Throwable t) {
        }
        if (hit.size() == 0) {
            return "没找到「" + want + "」";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < hit.size() && i < 8; i++) {
            Rect rc = new Rect();
            try {
                hit.get(i).getBoundsInScreen(rc);
            } catch (Throwable t) {
            }
            sb.append(i > 0 ? "\n" : "").append("命中 ").append(i + 1).append("：")
                    .append("[").append(rc.left).append(",").append(rc.top).append(",")
                    .append(rc.right).append(",").append(rc.bottom).append("]")
                    .append(" 中心 ").append((rc.left + rc.right) / 2).append(",").append((rc.top + rc.bottom) / 2);
        }
        return sb.toString();
    }

    public static boolean click(String want) {
        if (want == null || want.length() == 0) {
            return false;
        }
        AccessibilityNodeInfo r = root();
        if (r == null) {
            return false;
        }
        try {
            List<AccessibilityNodeInfo> a = r.findAccessibilityNodeInfosByText(want);
            if (a == null || a.size() == 0) {
                last = "界面里没有「" + want + "」";
                return false;
            }
            for (int i = 0; i < a.size(); i++) {
                AccessibilityNodeInfo n = a.get(i);
                AccessibilityNodeInfo cur = n;
                for (int k = 0; k < 6 && cur != null; k++) {
                    if (cur.isClickable()) {
                        boolean ok = cur.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                        if (ok) {
                            clickCount++;
                            last = "点了「" + want + "」";
                        }
                        return ok;
                    }
                    cur = cur.getParent();
                }
                Rect rc = new Rect();
                n.getBoundsInScreen(rc);
                if (rc.width() > 0) {
                    boolean ok = tap((rc.left + rc.right) / 2f, (rc.top + rc.bottom) / 2f);
                    if (ok) {
                        clickCount++;
                        last = "按坐标点了「" + want + "」";
                    }
                    return ok;
                }
            }
        } catch (Throwable t) {
            last = "点不动：" + t.getMessage();
        }
        return false;
    }

    public static boolean scroll(boolean down) {
        AccessibilityNodeInfo r = root();
        if (r == null) {
            return false;
        }
        try {
            List<AccessibilityNodeInfo> s = r.findAccessibilityNodeInfosByViewId("");
            ArrayList<AccessibilityNodeInfo> all = new ArrayList<AccessibilityNodeInfo>();
            collect(r, all, 0);
            for (int i = 0; i < all.size(); i++) {
                AccessibilityNodeInfo n = all.get(i);
                if (n.isScrollable()) {
                    int act = down ? AccessibilityNodeInfo.ACTION_SCROLL_FORWARD : AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD;
                    return n.performAction(act);
                }
            }
        } catch (Throwable t) {
        }
        return false;
    }

    static void collect(AccessibilityNodeInfo n, ArrayList<AccessibilityNodeInfo> out, int d) {
        if (n == null || d > 30 || out.size() > MAXN) {
            return;
        }
        out.add(n);
        try {
            int c = n.getChildCount();
            for (int i = 0; i < c; i++) {
                collect(n.getChild(i), out, d + 1);
            }
        } catch (Throwable t) {
        }
    }

    public static String pkg() {
        AccessibilityNodeInfo r = root();
        if (r == null) {
            return "";
        }
        try {
            CharSequence c = r.getPackageName();
            return c == null ? "" : c.toString();
        } catch (Throwable t) {
            return "";
        }
    }
}
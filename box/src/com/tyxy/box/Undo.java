package com.tyxy.box;

final class Undo {

    static final int DEPTH = 3;

    private Undo() {
    }

    static String key(String mp, int i) {
        return "undo_" + mp + "_" + i;
    }

    static String timeKey(String mp, int i) {
        return "undoAt_" + mp + "_" + i;
    }

    static void migrate(String mp) {
        if (!Share.has("undoAt_" + mp)) {
            return;
        }
        if (!Share.has(timeKey(mp, 1))) {
            Share.put(key(mp, 1), Share.get("undo_" + mp, "#"));
            Share.put(timeKey(mp, 1), Share.get("undoAt_" + mp, "0"));
        }
        Share.put("undo_" + mp, "");
        Share.put("undoAt_" + mp, "");
    }

    static void push(String mp, String raw) {
        migrate(mp);
        for (int i = DEPTH; i > 1; i--) {
            Share.put(key(mp, i), Share.get(key(mp, i - 1), ""));
            Share.put(timeKey(mp, i), Share.get(timeKey(mp, i - 1), ""));
        }
        Share.put(key(mp, 1), raw == null || raw.length() == 0 ? "#" : raw);
        Share.put(timeKey(mp, 1), String.valueOf(System.currentTimeMillis()));
    }

    static int depth(String mp) {
        migrate(mp);
        int n = 0;
        for (int i = 1; i <= DEPTH; i++) {
            if (Share.has(timeKey(mp, i))) {
                n++;
            }
        }
        return n;
    }

    static boolean has(String mp) {
        return depth(mp) > 0;
    }

    static long at(String mp) {
        migrate(mp);
        try {
            return Long.parseLong(Share.get(timeKey(mp, 1), "0"));
        } catch (Throwable t) {
            return 0;
        }
    }

    static String pop(String mp) {
        migrate(mp);
        if (!Share.has(timeKey(mp, 1))) {
            return null;
        }
        String v = Share.get(key(mp, 1), "#");
        for (int i = 1; i < DEPTH; i++) {
            Share.put(key(mp, i), Share.get(key(mp, i + 1), ""));
            Share.put(timeKey(mp, i), Share.get(timeKey(mp, i + 1), ""));
        }
        Share.put(key(mp, DEPTH), "");
        Share.put(timeKey(mp, DEPTH), "");
        return v;
    }

    static String age(long t) {
        if (t <= 0) {
            return "";
        }
        long m = (System.currentTimeMillis() - t) / 60000L;
        return m < 1 ? "刚刚" : (m < 60 ? m + " 分钟前" : (m / 60) + " 小时前");
    }
}
package com.tyxy.box;

import java.io.File;
import java.util.ArrayList;

public class Logs {

    static final int MAXBYTES = 200000;

    public static String read(File f) {
        return Io.readText(f, MAXBYTES);
    }

    public static boolean isBad(String line) {
        if (line == null || line.length() == 0) {
            return false;
        }
        return line.indexOf("失败点 ") >= 0 || line.indexOf(" fail ") >= 0
                || line.indexOf("scope skip") >= 0 || line.indexOf("fatal ") >= 0;
    }

    public static ArrayList<String[]> bad(File[] dirs, int maxDir, int maxPer) {
        ArrayList<String[]> out = new ArrayList<String[]>();
        if (dirs == null) {
            return out;
        }
        for (int i = 0; i < dirs.length && out.size() < maxDir; i++) {
            File bf = new File(dirs[i], "boot.txt");
            if (!bf.isFile() || bf.length() == 0) {
                continue;
            }
            String tx = read(bf);
            if (tx.length() == 0) {
                continue;
            }
            ArrayList<String> hit = new ArrayList<String>();
            String[] ls = tx.split("\n");
            for (int k = ls.length - 1; k >= 0 && hit.size() < maxPer; k--) {
                if (isBad(ls[k])) {
                    hit.add(ls[k].trim());
                }
            }
            if (hit.isEmpty()) {
                continue;
            }
            StringBuilder sb = new StringBuilder();
            for (int k = 0; k < hit.size(); k++) {
                sb.append(hit.get(k)).append('\n');
            }
            out.add(new String[]{dirs[i].getName(), sb.toString()});
        }
        return out;
    }

    public static String join(ArrayList<String[]> blocks) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < blocks.size(); i++) {
            sb.append("=== ").append(blocks.get(i)[0]).append(" ===\n").append(blocks.get(i)[1]).append('\n');
        }
        return sb.toString();
    }

    public static int lines(String block) {
        if (block == null || block.length() == 0) {
            return 0;
        }
        int n = 0;
        for (int i = 0; i < block.length(); i++) {
            if (block.charAt(i) == '\n') {
                n++;
            }
        }
        return n;
    }
}
package com.tyxy.ga;

import java.util.ArrayList;
import java.util.List;

public class Script {

    public static class Cmd {
        public String op;
        public String[] args;
    }

    public static class Loop {
        public int n = 1;
        public Block body = new Block();
    }

    public static class Block {
        public List<Object> items = new ArrayList<Object>();
    }

    public static Block parse(String text) {
        Block root = new Block();
        ArrayList<Block> stack = new ArrayList<Block>();
        stack.add(root);
        String[] ls = text.split("\n");
        for (int i = 0; i < ls.length; i++) {
            String s = ls[i].trim();
            if (s.length() == 0 || s.startsWith("#") || s.startsWith("//")) {
                continue;
            }
            Block cur = stack.get(stack.size() - 1);
            String[] p = s.split("\\s+");
            String op = p[0].toLowerCase();
            if ("loop".equals(op)) {
                Loop l = new Loop();
                l.n = p.length > 1 ? num(p[1], 1) : 1;
                cur.items.add(l);
                stack.add(l.body);
            } else if ("end".equals(op)) {
                if (stack.size() > 1) {
                    stack.remove(stack.size() - 1);
                }
            } else {
                Cmd c = new Cmd();
                c.op = op;
                c.args = new String[p.length - 1];
                System.arraycopy(p, 1, c.args, 0, c.args.length);
                cur.items.add(c);
            }
        }
        return root;
    }

    public static int count(Block b) {
        int n = 0;
        for (int i = 0; i < b.items.size(); i++) {
            Object o = b.items.get(i);
            if (o instanceof Loop) {
                Loop l = (Loop) o;
                n += count(l.body) * Math.max(1, l.n);
            } else {
                n++;
            }
        }
        return n;
    }

    static int num(String s, int def) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Throwable t) {
            return def;
        }
    }
}
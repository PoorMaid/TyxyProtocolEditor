package com.tyxy.ga;

public class Ints {

    int[] a = new int[16];
    int n;

    public int size() {
        return n;
    }

    public boolean isEmpty() {
        return n == 0;
    }

    public void clear() {
        n = 0;
    }

    public int get(int i) {
        return a[i];
    }

    public void set(int i, int v) {
        a[i] = v;
    }

    public void removeAt(int i) {
        if (i < 0 || i >= n) {
            return;
        }
        for (int k = i; k < n - 1; k++) {
            a[k] = a[k + 1];
        }
        n--;
    }

    public void add(int v) {
        if (n == a.length) {
            int nl = a.length + (a.length >> 1) + 8;
            int[] b = new int[nl];
            System.arraycopy(a, 0, b, 0, n);
            a = b;
        }
        a[n++] = v;
    }

    public void addAll(Ints o) {
        for (int i = 0; i < o.n; i++) {
            add(o.a[i]);
        }
    }
}

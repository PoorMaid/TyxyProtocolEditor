package com.tyxy.ga;

public class Doubles {

    double[] a = new double[16];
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

    public double get(int i) {
        return a[i];
    }

    public void set(int i, double v) {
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

    public void add(double v) {
        if (n == a.length) {
            int nl = a.length + (a.length >> 1) + 8;
            double[] b = new double[nl];
            System.arraycopy(a, 0, b, 0, n);
            a = b;
        }
        a[n++] = v;
    }

    public void addAll(Doubles o) {
        for (int i = 0; i < o.n; i++) {
            add(o.a[i]);
        }
    }
}

package com.tyxy.box32;

import java.io.Closeable;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public final class Io {

    private Io() {
    }

    static void close(Closeable c) {
        if (c != null) {
            try {
                c.close();
            } catch (Throwable t) {
            }
        }
    }

    public static byte[] readTail(File f, long max) {
        if (f == null || !f.isFile()) {
            return new byte[0];
        }
        long len = f.length();
        if (len <= 0) {
            return new byte[0];
        }
        long want = len > max ? max : len;
        FileInputStream in = null;
        try {
            in = new FileInputStream(f);
            long skip = len - want;
            if (skip > 0) {
                in.getChannel().position(skip);
            }
            byte[] b = new byte[(int) want];
            int n = 0;
            while (n < b.length) {
                int r = in.read(b, n, b.length - n);
                if (r <= 0) {
                    break;
                }
                n += r;
            }
            if (n == b.length) {
                return b;
            }
            byte[] out = new byte[n];
            System.arraycopy(b, 0, out, 0, n);
            return out;
        } catch (Throwable t) {
            return new byte[0];
        } finally {
            close(in);
        }
    }

    public static String readText(File f, long max) {
        try {
            byte[] b = readTail(f, max);
            return b.length == 0 ? "" : new String(b, "UTF-8");
        } catch (Throwable t) {
            return "";
        }
    }

    public static byte[] readAll(File f, long cap) {
        if (f == null || !f.isFile() || f.length() <= 0) {
            return new byte[0];
        }
        long want = f.length() > cap ? cap : f.length();
        FileInputStream in = null;
        try {
            in = new FileInputStream(f);
            byte[] b = new byte[(int) want];
            int n = 0;
            while (n < b.length) {
                int r = in.read(b, n, b.length - n);
                if (r <= 0) {
                    break;
                }
                n += r;
            }
            if (n == b.length) {
                return b;
            }
            byte[] out = new byte[n];
            System.arraycopy(b, 0, out, 0, n);
            return out;
        } catch (Throwable t) {
            return new byte[0];
        } finally {
            close(in);
        }
    }

    public static String readTextAll(File f, long cap) {
        try {
            byte[] b = readAll(f, cap);
            return b.length == 0 ? "" : new String(b, "UTF-8");
        } catch (Throwable t) {
            return "";
        }
    }

    public static void writeAtomic(File f, byte[] b) {
        File d = f.getParentFile();
        if (d != null && !d.exists()) {
            d.mkdirs();
        }
        File tmp = new File(f.getParentFile(), f.getName() + ".tmp");
        FileOutputStream o = null;
        try {
            o = new FileOutputStream(tmp);
            o.write(b);
            o.flush();
            o.close();
            o = null;
            if (f.exists()) {
                f.delete();
            }
            if (!tmp.renameTo(f) && f.exists()) {
                f.delete();
                tmp.renameTo(f);
            }
        } catch (Throwable t) {
            if (tmp.exists()) {
                tmp.delete();
            }
        } finally {
            close(o);
        }
    }

    public static void writeText(File f, String s) {
        writeAtomic(f, u8(s));
    }

    public static byte[] u8(String s) {
        try {
            return s.getBytes("UTF-8");
        } catch (Throwable t) {
            return s.getBytes();
        }
    }

    public static void append(File f, byte[] b) {
        FileOutputStream o = null;
        try {
            o = new FileOutputStream(f, true);
            o.write(b);
            o.flush();
        } catch (Throwable t) {
        } finally {
            close(o);
        }
    }

    public static void delete(File f) {
        if (f != null) {
            try {
                f.delete();
            } catch (Throwable t) {
            }
        }
    }

    public static boolean copy(InputStream in, OutputStream out) {
        if (in == null || out == null) {
            return false;
        }
        try {
            byte[] buf = new byte[131072];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            out.flush();
            return true;
        } catch (Throwable t) {
            return false;
        } finally {
            close(out);
            close(in);
        }
    }

    public static boolean copyFile(File a, File b) {
        if (a == null || b == null || !a.isFile()) {
            return false;
        }
        FileInputStream in = null;
        FileOutputStream o = null;
        try {
            in = new FileInputStream(a);
            o = new FileOutputStream(b);
            return copy(in, o);
        } catch (Throwable t) {
            return false;
        } finally {
            close(o);
            close(in);
        }
    }
}

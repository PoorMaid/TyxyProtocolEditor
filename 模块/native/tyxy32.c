#include <jni.h>

typedef unsigned char u8;
typedef unsigned int u32;
typedef unsigned long long u64;
typedef long long i64;

#define SYS_read 3
#define SYS_close 6
#define SYS_munmap 91
#define SYS_mprotect 125
#define SYS_mmap2 192
#define SYS_openat 322
#define SYS_pvm_readv 364
#define SYS_pvm_writev 365

static long sys6(long n, long a, long b, long c, long d, long e, long f) {
    register long r0 __asm__("r0") = a;
    register long r1 __asm__("r1") = b;
    register long r2 __asm__("r2") = c;
    register long r3 __asm__("r3") = d;
    register long r4 __asm__("r4") = e;
    register long r5 __asm__("r5") = f;
    register long r7 __asm__("r7") = n;
    __asm__ volatile ("svc 0" : "+r"(r0) : "r"(r1), "r"(r2), "r"(r3), "r"(r4), "r"(r5), "r"(r7) : "memory");
    return r0;
}

static long sys3(long n, long a, long b, long c) {
    return sys6(n, a, b, c, 0, 0, 0);
}

static void bcopy8(void* d, const void* s, unsigned long n) {
    u8* dd = (u8*) d;
    const u8* ss = (const u8*) s;
    while (n > 0) {
        *dd = *ss;
        dd++;
        ss++;
        n--;
    }
}

struct iov32 {
    void* base;
    unsigned long len;
};

static long vm_read(u64 addr, void* buf, unsigned long len) {
    if (!addr || !buf || !len) {
        return -1;
    }
    struct iov32 l;
    struct iov32 r;
    l.base = buf;
    l.len = len;
    r.base = (void*) (unsigned long) addr;
    r.len = len;
    return sys6(SYS_pvm_readv, 0, (long) &l, 1, (long) &r, 1, 0);
}

static long vm_write(u64 addr, const void* buf, unsigned long len) {
    if (!addr || !buf || !len) {
        return -1;
    }
    struct iov32 l;
    struct iov32 r;
    l.base = (void*) buf;
    l.len = len;
    r.base = (void*) (unsigned long) addr;
    r.len = len;
    return sys6(SYS_pvm_writev, 0, (long) &l, 1, (long) &r, 1, 0);
}

static int load_maps(char* buf, int cap) {
    long fd = sys3(SYS_openat, -100, (long) "/proc/self/maps", 0);
    if (fd < 0) {
        return 0;
    }
    long n = sys3(SYS_read, fd, (long) buf, cap - 1);
    sys3(SYS_close, fd, 0, 0);
    if (n <= 0) {
        return 0;
    }
    buf[n] = 0;
    return (int) n;
}

long native_scan(u64 start, u64 end, int t, int mode, double a, double b, const u8* nd, u64* out, long cap) {
    if (end <= start || !out || cap <= 0) {
        return 0;
    }
    int sz = t == 1 ? 1 : t == 2 ? 2 : t == 4 ? 4 : t == 8 ? 8 : t == 16 ? 4 : 8;
    unsigned long bufsz = 262144;
    long mr = sys6(SYS_mmap2, 0, (long) bufsz, 3, 0x22, -1, 0);
    if (mr < 0 && mr > -4096) {
        return -2;
    }
    u8* buf = (u8*) mr;
    long found = 0;
    u64 off = start;
    while (off < end && found < cap) {
        unsigned long want = (unsigned long) (end - off);
        if (want > bufsz) {
            want = bufsz;
        }
        long n = vm_read(off, buf, want);
        if (n <= 0) {
            off += want;
            continue;
        }
        for (long i = 0; i + sz <= n && found < cap; i++) {
            int hit = 0;
            if (mode == 0) {
                if (!nd) {
                    continue;
                }
                hit = 1;
                for (int k = 0; k < sz; k++) {
                    if (buf[i + k] != nd[k]) {
                        hit = 0;
                        break;
                    }
                }
                if (!hit) {
                    continue;
                }
            } else if (t == 1) {
                double v = (double) (signed char) buf[i];
                hit = v >= a && v <= b;
            } else if (t == 2) {
                double v = (double) (short) (buf[i] | (buf[i + 1] << 8));
                hit = v >= a && v <= b;
            } else if (t == 4) {
                int iv = (int) (buf[i] | (buf[i + 1] << 8) | (buf[i + 2] << 16) | (buf[i + 3] << 24));
                double v = (double) iv;
                hit = v >= a && v <= b;
            } else if (t == 16) {
                u32 iv = (u32) buf[i] | ((u32) buf[i + 1] << 8) | ((u32) buf[i + 2] << 16) | ((u32) buf[i + 3] << 24);
                float f;
                bcopy8(&f, &iv, 4);
                hit = (double) f >= a && (double) f <= b;
            } else if (t == 8) {
                u64 lv = 0;
                for (int k = 7; k >= 0; k--) {
                    lv = (lv << 8) | buf[i + k];
                }
                hit = (double) (i64) lv >= a && (double) (i64) lv <= b;
            } else {
                u64 lv = 0;
                for (int k = 7; k >= 0; k--) {
                    lv = (lv << 8) | buf[i + k];
                }
                double dv;
                bcopy8(&dv, &lv, 8);
                hit = dv >= a && dv <= b;
            }
            if (hit) {
                out[found++] = off + (u64) i;
            }
        }
        off += (u64) n;
    }
    sys3(SYS_munmap, (long) buf, bufsz, 0);
    return found;
}

jstring Java_com_tyxy_ga_Native_hello(JNIEnv* env, jclass c) {
    return (*env)->NewStringUTF(env, "tyxy-arm32-min 只做内存读写，变速/抓包在 32 位库里没有");
}

jint Java_com_tyxy_ga_Native_ok(JNIEnv* env, jclass c) {
    return 1;
}

jint Java_com_tyxy_ga_Native_page(JNIEnv* env, jclass c) {
    return 4096;
}

jstring Java_com_tyxy_ga_Native_selinux(JNIEnv* env, jclass c) {
    char b[256];
    long fd = sys3(SYS_openat, -100, (long) "/proc/self/attr/current", 0);
    if (fd < 0) {
        return (*env)->NewStringUTF(env, "?");
    }
    long n = sys3(SYS_read, fd, (long) b, 255);
    sys3(SYS_close, fd, 0, 0);
    if (n <= 0) {
        return (*env)->NewStringUTF(env, "?");
    }
    b[n] = 0;
    return (*env)->NewStringUTF(env, b);
}

jint Java_com_tyxy_ga_Native_readMem(JNIEnv* env, jclass c, jlong addr, jbyteArray dst, jint off, jint len) {
    if (!dst || len <= 0) {
        return -1;
    }
    jbyte tmp[64];
    if (len > 64) {
        len = 64;
    }
    long n = vm_read((u64) addr, tmp, (unsigned long) len);
    if (n <= 0) {
        return -2;
    }
    (*env)->SetByteArrayRegion(env, dst, off, (jsize) n, tmp);
    return (jint) n;
}

jint Java_com_tyxy_ga_Native_writeMem(JNIEnv* env, jclass c, jlong addr, jbyteArray src, jint off, jint len) {
    if (!src || len <= 0) {
        return -1;
    }
    jbyte tmp[64];
    if (len > 64) {
        len = 64;
    }
    (*env)->GetByteArrayRegion(env, src, off, len, tmp);
    long n = vm_write((u64) addr, tmp, (unsigned long) len);
    return (jint) n;
}

jbyteArray Java_com_tyxy_ga_Native_maps(JNIEnv* env, jclass c) {
    long cap = 2097152L;
    long mr = sys6(SYS_mmap2, 0, cap, 3, 0x22, -1, 0);
    if (mr < 0 && mr > -4096) {
        return 0;
    }
    char* buf = (char*) mr;
    int n = load_maps(buf, (int) cap);
    if (n <= 0) {
        sys3(SYS_munmap, mr, cap, 0);
        return 0;
    }
    jbyteArray out = (*env)->NewByteArray(env, (jsize) n);
    if (out) {
        (*env)->SetByteArrayRegion(env, out, 0, (jsize) n, (const jbyte*) buf);
    }
    sys3(SYS_munmap, mr, cap, 0);
    return out;
}

jint Java_com_tyxy_ga_Native_pvm(JNIEnv* env, jclass c) {
    jint r = 0;
    u8 a[8];
    u8 b[8];
    int i;
    for (i = 0; i < 8; i++) {
        a[i] = (u8) (i + 1);
        b[i] = 0;
    }
    long n = vm_read((u64) (unsigned long) a, b, 8);
    if (n == 8 && b[0] == 1 && b[7] == 8) {
        r |= 1;
    }
    u8 w[8];
    for (i = 0; i < 8; i++) {
        w[i] = (u8) (0xA0 + i);
    }
    long m = vm_write((u64) (unsigned long) b, w, 8);
    if (m == 8 && b[0] == (u8) 0xA0 && b[7] == (u8) 0xA7) {
        r |= 2;
    }
    return r;
}

long native_scan_ptr(u64 start, u64 end, u64 lo, u64 hi, int align, u64* out, long cap) {
    if (end <= start || !out || cap <= 0 || (align != 4 && align != 8)) {
        return 0;
    }
    unsigned long bufsz = 262144;
    long mr = sys6(SYS_mmap2, 0, (long) bufsz, 3, 0x22, -1, 0);
    if (mr < 0 && mr > -4096) {
        return -2;
    }
    u8* buf = (u8*) mr;
    long found = 0;
    u64 off = start;
    while (off < end && found < cap) {
        unsigned long want = (unsigned long) (end - off);
        if (want > bufsz) {
            want = bufsz;
        }
        long n = vm_read(off, buf, want);
        if (n <= 0) {
            off += want;
            continue;
        }
        long i = 0;
        for (; i + align <= n && found < cap; i += align) {
            u64 v = 0;
            int k;
            for (k = 0; k < align; k++) {
                v |= ((u64) buf[i + k]) << (8 * k);
            }
            if (v >= lo && v <= hi) {
                out[found * 2] = off + i;
                out[found * 2 + 1] = v;
                found++;
            }
        }
        off += (u64) n;
    }
    sys3(SYS_munmap, (long) buf, (long) bufsz, 0);
    return found;
}

jint Java_com_tyxy_ga_Native_scanPtr(JNIEnv* env, jclass c, jlong s, jlong e, jlong lo, jlong hi, jint align, jlongArray out) {
    if (!out) {
        return -1;
    }
    int cap = (int) (*env)->GetArrayLength(env, out);
    if (cap < 4) {
        return 0;
    }
    long pairs = cap / 2;
    long mr = sys6(SYS_mmap2, 0, (long) (pairs * 16), 3, 0x22, -1, 0);
    if (mr < 0 && mr > -4096) {
        return -2;
    }
    u64* buf = (u64*) mr;
    long n = native_scan_ptr((u64) s, (u64) e, (u64) lo, (u64) hi, (int) align, buf, pairs);
    if (n > 0) {
        (*env)->SetLongArrayRegion(env, out, 0, (jsize) (n * 2), (jlong*) buf);
    }
    sys3(SYS_munmap, (long) buf, (long) (pairs * 16), 0);
    return (jint) n;
}

jint Java_com_tyxy_ga_Native_readBig(JNIEnv* env, jclass c, jlong addr, jbyteArray dst, jint off, jint len) {
    if (!dst || len <= 0) {
        return -1;
    }
    if (len > 1048576) {
        len = 1048576;
    }
    int cap = (int) (*env)->GetArrayLength(env, dst);
    if (off < 0 || off + len > cap) {
        return -1;
    }
    long mr = sys6(SYS_mmap2, 0, (long) len, 3, 0x22, -1, 0);
    if (mr < 0 && mr > -4096) {
        return -2;
    }
    u8* buf = (u8*) mr;
    long n = vm_read((u64) addr, buf, (unsigned long) len);
    jint r = -3;
    if (n > 0) {
        (*env)->SetByteArrayRegion(env, dst, off, (jsize) n, (jbyte*) buf);
        r = (jint) n;
    }
    sys3(SYS_munmap, (long) buf, (long) len, 0);
    return r;
}

jint Java_com_tyxy_ga_Native_scanRange(JNIEnv* env, jclass c, jlong s, jlong e, jint t, jint mode, jdouble a, jdouble b, jbyteArray nd, jlongArray out) {
    if (!out) {
        return -1;
    }
    int cap = (*env)->GetArrayLength(env, out);
    if (cap <= 0) {
        return 0;
    }
    long mr = sys6(SYS_mmap2, 0, (long) (cap * 8), 3, 0x22, -1, 0);
    if (mr < 0 && mr > -4096) {
        return -1;
    }
    u64* buf = (u64*) mr;
    u8 nbuf[32];
    const u8* np = 0;
    if (nd) {
        int nl = (*env)->GetArrayLength(env, nd);
        if (nl > 0 && nl <= 32) {
            (*env)->GetByteArrayRegion(env, nd, 0, nl, (jbyte*) nbuf);
            np = nbuf;
        }
    }
    long n = native_scan((u64) s, (u64) e, t, mode, a, b, np, buf, cap);
    if (n > 0) {
        (*env)->SetLongArrayRegion(env, out, 0, (jsize) n, (jlong*) buf);
    }
    sys3(SYS_munmap, (long) buf, (long) (cap * 8), 0);
    return (jint) n;
}

jint Java_com_tyxy_ga_Native_protect(JNIEnv* env, jclass c, jlong addr, jlong len) {
    long page = 4096;
    long start = (long) addr & ~(page - 1);
    long end = ((long) addr + (long) len + page - 1) & ~(page - 1);
    return (jint) sys3(SYS_mprotect, start, end - start, 7);
}

jint Java_com_tyxy_ga_Native_prot(JNIEnv* env, jclass c, jlong addr) {
    return Java_com_tyxy_ga_Native_protect(env, c, addr, 4096);
}

long native_scan_xor(u64 start, u64 end, int t, const u8* nd, u64* out, long cap) {
    if (end <= start || !out || cap <= 0 || !nd) {
        return 0;
    }
    int sz = t == 1 ? 1 : t == 2 ? 2 : t == 4 ? 4 : t == 8 ? 8 : t == 16 ? 4 : 8;
    unsigned long bufsz = 262144;
    long mr = sys6(SYS_mmap2, 0, (long) bufsz, 3, 0x22, -1, 0);
    if (mr < 0 && mr > -4096) {
        return -2;
    }
    u8* buf = (u8*) mr;
    long found = 0;
    u64 off = start;
    while (off < end && found < cap) {
        unsigned long want = (unsigned long) (end - off);
        if (want > bufsz) {
            want = bufsz;
        }
        long n = vm_read(off, buf, want);
        if (n <= 0) {
            off += want;
            continue;
        }
        for (long i = 0; i + sz <= n && found < cap; i++) {
            if (sz < 2) {
                continue;
            }
            int key = (int) ((u8) buf[i] ^ nd[0]);
            if (key == 0) {
                continue;
            }
            int hit = 1;
            for (int j = 1; j < sz; j++) {
                if ((u8) ((u8) buf[i + j] ^ (u8) key) != nd[j]) {
                    hit = 0;
                    break;
                }
            }
            if (hit) {
                out[found++] = ((off + (u64) i) & 0x0000FFFFFFFFFFFFULL) | ((u64) key << 48);
            }
        }
        off += (u64) n;
    }
    sys3(SYS_munmap, (long) buf, bufsz, 0);
    return found;
}

jint Java_com_tyxy_ga_Native_scanXor(JNIEnv* env, jclass c, jlong s, jlong e, jint t, jbyteArray nd, jlongArray out) {
    if (!out || !nd) {
        return -1;
    }
    int cap = (*env)->GetArrayLength(env, out);
    int nl = (*env)->GetArrayLength(env, nd);
    if (cap <= 0 || nl <= 0 || nl > 32) {
        return 0;
    }
    u8 nbuf[32];
    (*env)->GetByteArrayRegion(env, nd, 0, nl, (jbyte*) nbuf);
    long mr = sys6(SYS_mmap2, 0, (long) (cap * 8), 3, 0x22, -1, 0);
    if (mr < 0 && mr > -4096) {
        return -1;
    }
    u64* buf = (u64*) mr;
    long n = native_scan_xor((u64) s, (u64) e, t, nbuf, buf, cap);
    if (n > 0) {
        (*env)->SetLongArrayRegion(env, out, 0, (jsize) n, (jlong*) buf);
    }
    sys3(SYS_munmap, (long) buf, (long) (cap * 8), 0);
    return (jint) n;
}

jint Java_com_tyxy_ga_Native_writeXor(JNIEnv* env, jclass c, jlong addr, jbyteArray src, jint len, jint key) {
    if (!src || len <= 0 || len > 32) {
        return -1;
    }
    u8 tmp[32];
    (*env)->GetByteArrayRegion(env, src, 0, len, (jbyte*) tmp);
    for (int i = 0; i < len; i++) {
        tmp[i] = (u8) (tmp[i] ^ (u8) key);
    }
    long n = vm_write((u64) addr, tmp, (unsigned long) len);
    return (jint) n;
}

jint Java_com_tyxy_ga_Native_selftest(JNIEnv* env, jclass c) {
    char* buf = 0;
    long mr = sys6(SYS_mmap2, 0, 65536, 3, 0x22, -1, 0);
    if (mr < 0 && mr > -4096) {
        return 1;
    }
    buf = (char*) mr;
    if (load_maps(buf, 65536) <= 0) {
        sys3(SYS_munmap, mr, 65536, 0);
        return 1;
    }
    sys3(SYS_munmap, mr, 65536, 0);
    return 0;
}

jlong Java_com_tyxy_ga_Native_sym(JNIEnv* env, jclass c, jstring lib, jstring name) {
    return 0;
}

jlong Java_com_tyxy_ga_Native_base(JNIEnv* env, jclass c, jstring lib) {
    return 0;
}

jint Java_com_tyxy_ga_Native_patch(JNIEnv* env, jclass c, jlong target, jlong repl) {
    return -1;
}

void Java_com_tyxy_ga_Native_speed(JNIEnv* env, jclass c, jint pm) {
}

jint Java_com_tyxy_ga_Native_hookClock(JNIEnv* env, jclass c) {
    return -1;
}

jint Java_com_tyxy_ga_Native_hookClockV(JNIEnv* env, jclass c, jint vdso) {
    return -1;
}

jint Java_com_tyxy_ga_Native_hookNet(JNIEnv* env, jclass c, jint pm) {
    return -1;
}

jint Java_com_tyxy_ga_Native_netOn0(JNIEnv* env, jclass c, jint on) {
    return 0;
}

jint Java_com_tyxy_ga_Native_netRule(JNIEnv* env, jclass c, jbyteArray pat, jbyteArray rep) {
    return -1;
}

jint Java_com_tyxy_ga_Native_netClearRules(JNIEnv* env, jclass c) {
    return 0;
}

jlong Java_com_tyxy_ga_Native_netHits(JNIEnv* env, jclass c) {
    return 0;
}

jlongArray Java_com_tyxy_ga_Native_stats(JNIEnv* env, jclass c) {
    jlongArray a = (*env)->NewLongArray(env, 3);
    if (a) {
        jlong v[3];
        v[0] = 0;
        v[1] = 0;
        v[2] = 0;
        (*env)->SetLongArrayRegion(env, a, 0, 3, v);
    }
    return a;
}

void Java_com_tyxy_ga_Native_reset(JNIEnv* env, jclass c) {
}

jint Java_com_tyxy_ga_Native_restore(JNIEnv* env, jclass c) {
    return 0;
}

jint Java_com_tyxy_ga_Native_audit(JNIEnv* env, jclass c) {
    return 0;
}
typedef unsigned char u8;
typedef unsigned short u16;
typedef unsigned int u32;
typedef unsigned long u64;
typedef long i64;

void* memcpy(void* d, const void* s, unsigned long n) {
    unsigned char* a = (unsigned char*) d;
    const unsigned char* b = (const unsigned char*) s;
    for (unsigned long i = 0; i < n; i++) {
        a[i] = b[i];
    }
    return d;
}

void* memset(void* d, int c, unsigned long n) {
    unsigned char* a = (unsigned char*) d;
    for (unsigned long i = 0; i < n; i++) {
        a[i] = (unsigned char) c;
    }
    return d;
}

#define SYS_openat 56
#define SYS_close 57
#define SYS_read 63
#define SYS_write 64
#define SYS_clock_gettime 113
#define SYS_gettimeofday 169
#define SYS_sendto 206
#define SYS_recvfrom 207
#define SYS_mprotect 226
#define SYS_send 211
#define SYS_recv 212

static long sys6(long n, long a, long b, long c, long d, long e, long f) {
    register long x8 asm("x8") = n;
    register long x0 asm("x0") = a;
    register long x1 asm("x1") = b;
    register long x2 asm("x2") = c;
    register long x3 asm("x3") = d;
    register long x4 asm("x4") = e;
    register long x5 asm("x5") = f;
    asm volatile("svc #0" : "+r"(x0) : "r"(x8), "r"(x1), "r"(x2), "r"(x3), "r"(x4), "r"(x5) : "memory");
    return x0;
}

static long sys3(long n, long a, long b, long c) {
    return sys6(n, a, b, c, 0, 0, 0);
}

static int slen(const char* s) {
    int n = 0;
    while (s[n]) {
        n++;
    }
    return n;
}

static int seq(const char* a, const char* b, int n) {
    for (int i = 0; i < n; i++) {
        if (a[i] != b[i]) {
            return 0;
        }
    }
    return 1;
}

static const char* sfind(const char* h, const char* n) {
    int ln = slen(n);
    for (int i = 0; h[i]; i++) {
        if (seq(h + i, n, ln)) {
            return h + i;
        }
    }
    return 0;
}

static void scpy(char* d, const char* s, int max) {
    int i = 0;
    while (s[i] && i < max - 1) {
        d[i] = s[i];
        i++;
    }
    d[i] = 0;
}

static void bcopy8(void* d, const void* s, unsigned long n) {
    u8* a = (u8*) d;
    const u8* b = (const u8*) s;
    for (unsigned long i = 0; i < n; i++) {
        a[i] = b[i];
    }
}

static u64 gnu_hash(const char* s) {
    u32 h = 5381;
    while (*s) {
        h = h * 33 + (u8) (*s);
        s++;
    }
    return h;
}

static u64 g_bias;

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

static u64 hexnum(const char* p, const char** end) {
    u64 v = 0;
    while (1) {
        char c = *p;
        int d = -1;
        if (c >= '0' && c <= '9') {
            d = c - '0';
        } else if (c >= 'a' && c <= 'f') {
            d = c - 'a' + 10;
        } else if (c >= 'A' && c <= 'F') {
            d = c - 'A' + 10;
        } else {
            break;
        }
        v = v * 16 + d;
        p++;
    }
    if (end) {
        *end = p;
    }
    return v;
}

static u64 lib_base(const char* name) {
    static char buf[262144];
    if (!load_maps(buf, sizeof(buf))) {
        return 0;
    }
    char* p = buf;
    u64 best = 0;
    while (*p) {
        char* nl = p;
        while (*nl && *nl != '\n') {
            nl++;
        }
        char save = *nl;
        *nl = 0;
        if (sfind(p, name)) {
            const char* dash;
            u64 st = hexnum(p, &dash);
            if (st && (best == 0 || st < best)) {
                best = st;
            }
        }
        *nl = save;
        if (!save) {
            break;
        }
        p = nl + 1;
    }
    return best;
}

static u64 sym_in(u64 base, const char* name) {
    if (!base) {
        return 0;
    }
    u8* eh = (u8*) base;
    if (eh[0] != 0x7f || eh[1] != 'E') {
        return 0;
    }
    u64 phoff = *(u64*) (eh + 32);
    u16 phentsize = *(u16*) (eh + 54);
    u16 phnum = *(u16*) (eh + 56);
    u64 minva = ~0UL;
    u64 dyn = 0;
    for (int i = 0; i < phnum; i++) {
        u8* ph = eh + phoff + (u64) i * phentsize;
        u32 type = *(u32*) ph;
        u64 va = *(u64*) (ph + 16);
        if (type == 1 && va < minva) {
            minva = va;
        }
        if (type == 2) {
            dyn = va;
        }
    }
    if (!dyn) {
        return 0;
    }
    g_bias = base - minva;
    u64 d = g_bias + dyn;
    u64 symtab = 0, strtab = 0, hash = 0, gnu = 0, strsz = 0;
    for (int i = 0; i < 128; i++) {
        i64 tag = *(i64*) (d + i * 16);
        u64 val = *(u64*) (d + i * 16 + 8);
        if (tag == 0) {
            break;
        }
        if (tag == 6) {
            symtab = val;
        } else if (tag == 5) {
            strtab = val;
        } else if (tag == 4) {
            hash = val;
        } else if (tag == 10) {
            strsz = val;
        } else if (tag == 0x6ffffef5L) {
            gnu = val;
        }
    }
    if (!symtab || !strtab) {
        return 0;
    }
    symtab += g_bias;
    strtab += g_bias;
    if (gnu) {
        u32* g = (u32*) (gnu + g_bias);
        u32 nbuckets = g[0];
        u32 symoff = g[1];
        u32 bloom_size = g[2];
        u32 shift = g[3];
        u64* bloom = (u64*) (g + 4);
        u32* buckets = (u32*) (bloom + bloom_size);
        u64 h = gnu_hash(name);
        u64 w = bloom[(h / 64) % bloom_size];
        if ((w & (1UL << (h % 64))) == 0 && (w & (1UL << ((h >> shift) % 64))) == 0) {
            return 0;
        }
        u32 idx = buckets[h % nbuckets];
        if (idx < symoff) {
            return 0;
        }
        u32* chain = buckets + nbuckets + (idx - symoff);
        u32 i = idx;
        u32 k = 0;
        while (1) {
            u32 hv = chain[k];
            if ((hv | 1) == ((u32) h | 1)) {
                u8* sym = (u8*) (symtab + (u64) i * 24);
                u32 noff = *(u32*) sym;
                if (noff < strsz && seq((char*) (strtab + noff), name, slen(name) + 1)) {
                    return g_bias + *(u64*) (sym + 8);
                }
            }
            if (hv & 1) {
                break;
            }
            i++;
            k++;
        }
        return 0;
    }
    if (hash) {
        u32* hh = (u32*) (hash + g_bias);
        u32 nbucket = hh[0];
        u32 nchain = hh[1];
        u32* bucket = hh + 2;
        u32* chain = bucket + nbucket;
        u32 i = bucket[gnu_hash(name) % nbucket];
        u32 guard = 0;
        while (i != 0 && i < nchain && guard++ < 4096) {
            u8* sym = (u8*) (symtab + (u64) i * 24);
            u32 noff = *(u32*) sym;
            if (noff < strsz && seq((char*) (strtab + noff), name, slen(name) + 1)) {
                return g_bias + *(u64*) (sym + 8);
            }
            i = chain[i];
        }
    }
    return 0;
}

static u64 SCALE = 1000;
static volatile u64 NET_OUT;
static volatile u64 NET_IN;
static volatile u64 NET_DROP;
static volatile int DROP_PM;

static void scale_ts(u64* sec, u64* nsec) {
    if (SCALE == 1000) {
        return;
    }
    u64 total = *sec * 1000000000UL + *nsec;
    total = total / 1000 * SCALE;
    *sec = total / 1000000000UL;
    *nsec = total % 1000000000UL;
}

static int my_clock_gettime(int id, void* tp) {
    long r = sys6(SYS_clock_gettime, id, (long) tp, 0, 0, 0, 0);
    if (r == 0 && tp) {
        u64* p = (u64*) tp;
        scale_ts(&p[0], &p[1]);
    }
    return (int) r;
}

static int my_gettimeofday(void* tv, void* tz) {
    u64 ts[2];
    long r = sys6(SYS_clock_gettime, 0, (long) ts, 0, 0, 0, 0);
    if (r != 0) {
        return (int) r;
    }
    scale_ts(&ts[0], &ts[1]);
    if (tv) {
        u64* p = (u64*) tv;
        p[0] = ts[0];
        p[1] = ts[1] / 1000;
    }
    return 0;
}

static int my_sendto(int fd, const void* buf, unsigned long len, unsigned int flags, const void* addr, int alen) {
    if (DROP_PM > 0) {
        u64 r = NET_OUT * 1103515245UL + 12345UL;
        if ((int) ((r >> 16) % 1000) < DROP_PM) {
            NET_DROP++;
            return (int) len;
        }
    }
    long n = sys6(SYS_sendto, fd, (long) buf, (long) len, flags, (long) addr, alen);
    if (n > 0) {
        NET_OUT += (u64) n;
    }
    return (int) n;
}

static int my_recvfrom(int fd, void* buf, unsigned long len, unsigned int flags, void* addr, int* alen) {
    long n = sys6(SYS_recvfrom, fd, (long) buf, (long) len, flags, (long) addr, (long) alen);
    if (n > 0) {
        NET_IN += (u64) n;
    }
    return (int) n;
}

static int my_send(int fd, const void* buf, unsigned long len, unsigned int flags) {
    return my_sendto(fd, buf, len, flags, 0, 0);
}

static int my_recv(int fd, void* buf, unsigned long len, unsigned int flags) {
    return my_recvfrom(fd, buf, len, flags, 0, 0);
}

static void cache_flush(void* start, void* end) {
    u64 ctr;
    asm volatile("mrs %0, ctr_el0" : "=r"(ctr));
    u64 line = 4UL << ((ctr >> 16) & 15);
    u64 p = (u64) start & ~(line - 1);
    for (; p < (u64) end; p += line) {
        asm volatile("dc cvau, %0" : : "r"(p) : "memory");
    }
    asm volatile("dsb ish" : : : "memory");
    for (p = (u64) start & ~(line - 1); p < (u64) end; p += line) {
        asm volatile("ic ivau, %0" : : "r"(p) : "memory");
    }
    asm volatile("dsb ish" : : : "memory");
    asm volatile("isb" : : : "memory");
}


#define MAXSLOT 24
static u64 SLOT_ADDR[MAXSLOT];
static u8 SLOT_OLD[MAXSLOT][16];
static int SLOT_PROT[MAXSLOT];
static int SLOT_N;

static u64 g_pagesz;
static u64 g_symcache_lib[8];
static char g_symcache_name[8][32];
static u64 g_symcache_val[8];
static int g_symcache_n;

static u64 page_size(void) {
    if (g_pagesz) {
        return g_pagesz;
    }
    g_pagesz = 4096;
    char buf[512];
    long fd = sys3(SYS_openat, -100, (long) "/proc/self/auxv", 0);
    if (fd >= 0) {
        long n = sys3(SYS_read, fd, (long) buf, sizeof(buf));
        sys3(SYS_close, fd, 0, 0);
        for (long i = 0; i + 16 <= n; i += 16) {
            u64 t = *(u64*) (buf + i);
            u64 v = *(u64*) (buf + i + 8);
            if (t == 0) {
                break;
            }
            if (t == 6 && v >= 4096 && v <= 65536) {
                g_pagesz = v;
                break;
            }
        }
    }
    return g_pagesz;
}

static int prot_of(u64 addr) {
    static char buf[262144];
    if (!load_maps(buf, sizeof(buf))) {
        return -1;
    }
    char* p = buf;
    while (*p) {
        char* nl = p;
        while (*nl && *nl != '\n') {
            nl++;
        }
        char save = *nl;
        *nl = 0;
        const char* dash;
        u64 st = hexnum(p, &dash);
        u64 en = 0;
        if (*dash == '-') {
            en = hexnum(dash + 1, 0);
        }
        if (st && addr >= st && addr < en) {
            int pr = 0;
            const char* q = dash + 1;
            while (*q && *q != ' ') {
                q++;
            }
            if (*q == ' ') {
                q++;
            }
            if (q[0] == 'r') {
                pr |= 4;
            }
            if (q[1] == 'w') {
                pr |= 2;
            }
            if (q[2] == 'x') {
                pr |= 1;
            }
            *nl = save;
            return pr;
        }
        *nl = save;
        if (!save) {
            break;
        }
        p = nl + 1;
    }
    return -1;
}

static int slot_save(u64 target, const u8* bytes, int prot) {
    for (int i = 0; i < SLOT_N; i++) {
        if (SLOT_ADDR[i] == target) {
            return i;
        }
    }
    if (SLOT_N >= MAXSLOT) {
        return -1;
    }
    int i = SLOT_N++;
    SLOT_ADDR[i] = target;
    bcopy8(SLOT_OLD[i], bytes, 16);
    SLOT_PROT[i] = prot;
    return i;
}

static int page_writable(u64 start, u64 end, int prot) {
    long r = sys3(SYS_mprotect, start, end - start, prot | 2);
    return r == 0 ? 0 : -1;
}

static volatile int GLOCK;

static void glock(void) {
    for (;;) {
        int cur = 0;
        int st = 1;
        asm volatile("ldaxr %w0, [%2]\n\tstxr %w1, %w3, [%2]" : "=&r"(cur), "=&r"(st) : "r"(&GLOCK), "r"(1) : "memory");
        if (st == 0 && cur == 0) {
            return;
        }
        while (GLOCK) {
        }
    }
}

static void gunlock(void) {
    asm volatile("stlr wzr, [%0]" : : "r"(&GLOCK) : "memory");
}

static int patch16(u64 target, u64 repl) {
    if (!target) {
        return -1;
    }
    glock();
    u64 pg = page_size();
    u64 page = target & ~(pg - 1);
    u64 end = (target + 16 + pg - 1) & ~(pg - 1);
    int prot = prot_of(target);
    if (prot < 0) {
        prot = 5;
    }
    if (page_writable(page, end, prot) != 0) {
        gunlock();
        return -2;
    }
    int slot = slot_save(target, (const u8*) target, prot);
    u32* p = (u32*) target;
    p[0] = 0x58000050;
    p[1] = 0xD61F0200;
    *(u64*) (p + 2) = repl;
    cache_flush((void*) target, (void*) (target + 16));
    sys3(SYS_mprotect, page, end - page, prot);
    gunlock();
    if (slot < 0) {
        return 0;
    }
    return 0;
}

static int restore_all(void) {
    glock();
    int done = 0;
    u64 pg = page_size();
    for (int i = 0; i < SLOT_N; i++) {
        u64 t = SLOT_ADDR[i];
        u64 page = t & ~(pg - 1);
        u64 end = (t + 16 + pg - 1) & ~(pg - 1);
        int prot = SLOT_PROT[i] >= 0 ? SLOT_PROT[i] : 5;
        if (page_writable(page, end, prot) == 0) {
            bcopy8((void*) t, SLOT_OLD[i], 16);
            cache_flush((void*) t, (void*) (t + 16));
            sys3(SYS_mprotect, page, end - page, prot);
            done++;
        }
        SLOT_ADDR[i] = 0;
    }
    SLOT_N = 0;
    gunlock();
    return done;
}

static int audit_writable(void) {
    int bad = 0;
    for (int i = 0; i < SLOT_N; i++) {
        if (!SLOT_ADDR[i]) {
            continue;
        }
        int pr = prot_of(SLOT_ADDR[i]);
        if (pr >= 0 && (pr & 2)) {
            bad++;
        }
    }
    return bad;
}

static int cached_sym(const char* lib, const char* name) {
    for (int i = 0; i < g_symcache_n; i++) {
        if (g_symcache_lib[i] == (u64) lib && sfind(g_symcache_name[i], name) && slen(name) == slen(g_symcache_name[i])) {
            if (g_symcache_val[i] == 0) {
                return 0;
            }
        }
    }
    u64 b = lib_base(lib);
    u64 v = sym_in(b, name);
    if (g_symcache_n < 8) {
        int i = g_symcache_n++;
        g_symcache_lib[i] = (u64) lib;
        scpy(g_symcache_name[i], name, 32);
        g_symcache_val[i] = v;
    }
    return (int) (v != 0);
}

static u64 vsym(const char* name) {
    u64 vd = lib_base("[vdso]");
    if (!vd) {
        return 0;
    }
    return sym_in(vd, name);
}

int native_available(void) {
    return 1;
}

u64 native_base(const char* lib) {
    return lib_base(lib);
}

u64 native_sym(const char* lib, const char* name) {
    return sym_in(lib_base(lib), name);
}

int native_protect(u64 addr, u64 len) {
    u64 pg = page_size();
    u64 page = addr & ~(pg - 1);
    u64 end = (addr + len + pg - 1) & ~(pg - 1);
    return (int) sys3(SYS_mprotect, page, end - page, 7);
}

int native_patch(u64 target, u64 repl) {
    return patch16(target, repl);
}

void native_speed(int per_mille) {
    SCALE = per_mille <= 0 ? 1000 : (u64) per_mille;
}

static int dummy_a(void) {
    return 1;
}

static int dummy_b(void) {
    return 2;
}

int native_selftest(void) {
    int r = 0;
    if (!lib_base("libc.so")) {
        r |= 1;
    }
    if (!native_sym("libc.so", "malloc")) {
        r |= 2;
    }
    if (patch16((u64) dummy_a, (u64) dummy_b) != 0) {
        r |= 4;
    } else if (dummy_a() != 2) {
        r |= 8;
    }
    if (restore_all() <= 0) {
        r |= 16;
    } else if (dummy_a() != 1) {
        r |= 32;
    }
    return r;
}


#define SYS_mmap 222
#define SYS_munmap 215
#define SYS_pvm_readv 270
#define SYS_pvm_writev 271
#define MAXR 8
#define RLEN 32

static u8* TRAMP;
static u64 TRAMP_USED;
static u8 RPAT[MAXR][RLEN];
static u8 RREP[MAXR][RLEN];
static int RL[MAXR];
static int RLL[MAXR];
static int RNUM;
static volatile int NET_ON = 1;
static volatile u64 HITS;
static u64 O_ST, O_RF, O_S, O_R;

typedef long (*fn6)(int, const void*, unsigned long, unsigned int, const void*, void*);

static void* xpage(void) {
    if (!TRAMP) {
        long r = sys6(SYS_mmap, 0, 4096, 7, 0x22, -1, 0);
        if (r < 0 && r > -4096) {
            return 0;
        }
        TRAMP = (u8*) r;
    }
    return TRAMP;
}

static void emit_mov64(u32* o, int rd, u64 v) {
    o[0] = 0xD2800000u | ((u32) (v & 0xFFFF) << 5) | (u32) rd;
    o[1] = 0xF2800000u | (1u << 21) | ((u32) ((v >> 16) & 0xFFFF) << 5) | (u32) rd;
    o[2] = 0xF2800000u | (2u << 21) | ((u32) ((v >> 32) & 0xFFFF) << 5) | (u32) rd;
    o[3] = 0xF2800000u | (3u << 21) | ((u32) ((v >> 48) & 0xFFFF) << 5) | (u32) rd;
}


static int rel_ldr_lit(u32 in, u32* out, u64 src, int* olen) {
    int rt = (int) (in & 31);
    i64 imm = (i64) ((in >> 5) & 0x7FFFF);
    if (imm & (1LL << 18)) {
        imm |= ~((1LL << 19) - 1);
    }
    u64 addr = src + (u64) (imm << 2);
    emit_mov64(out, 16, addr);
    u32 base = ((in >> 30) & 1) ? 0xF9400000u : 0xB9400000u;
    out[4] = base | ((u32) rt << 0) | (16u << 5);
    *olen = 5;
    return 0;
}

static int rel_cond(u32 in, u32* out, u64 src, u64 dst, int* olen) {
    int cond = (int) (in & 15);
    i64 imm = (i64) ((in >> 5) & 0x7FFFF);
    if (imm & (1LL << 18)) {
        imm |= ~((1LL << 19) - 1);
    }
    u64 tgt = src + (u64) (imm << 2);
    out[0] = 0x54000000u | (u32) (cond ^ 1) | (3u << 5);
    out[1] = 0x58000050u;
    out[2] = 0xD61F0200u;
    *(u64*) (out + 3) = tgt;
    *olen = 5;
    (void) dst;
    return 0;
}

static int rel_cbz(u32 in, u32* out, u64 src, int* olen) {
    int rt = (int) (in & 31);
    int nz = (in & 0x01000000u) != 0;
    i64 imm = (i64) ((in >> 5) & 0x7FFFF);
    if (imm & (1LL << 18)) {
        imm |= ~((1LL << 19) - 1);
    }
    u64 tgt = src + (u64) (imm << 2);
    u32 op = nz ? 0x34000000u : 0x35000000u;
    out[0] = op | ((u32) rt) | (3u << 5);
    out[1] = 0x58000050u;
    out[2] = 0xD61F0200u;
    *(u64*) (out + 3) = tgt;
    *olen = 5;
    return 0;
}

static int rel_tbz(u32 in, u32* out, u64 src, int* olen) {
    int rt = (int) (in & 31);
    int nz = (in & 0x01000000u) != 0;
    int bit = (int) (((in >> 19) & 0x1F) | ((in >> 26) & 0x20));
    i64 imm = (i64) ((in >> 5) & 0x3FFF);
    if (imm & (1LL << 13)) {
        imm |= ~((1LL << 14) - 1);
    }
    u64 tgt = src + (u64) (imm << 2);
    u32 op = nz ? 0x36000000u : 0x37000000u;
    out[0] = op | ((u32) (bit & 0x1F) << 19) | ((u32) (bit & 0x20) << 26) | ((u32) rt) | (3u << 5);
    out[1] = 0x58000050u;
    out[2] = 0xD61F0200u;
    *(u64*) (out + 3) = tgt;
    *olen = 5;
    return 0;
}

static int is_ldr_lit(u32 in) {
    u32 m = in & 0x3B000000u;
    if (m != 0x18000000u && m != 0x19000000u) {
        return 0;
    }
    int opc = (int) ((in >> 30) & 3);
    int v = (int) ((in >> 26) & 1);
    return opc != 3 && v == 0;
}

static int is_b(u32 in) {
    return (in & 0xFC000000u) == 0x14000000u;
}

static int is_bl(u32 in) {
    return (in & 0xFC000000u) == 0x94000000u;
}

static int reloc1(u32 in, u32* out, u64 src, u64 dst, int* olen) {
    if (is_bl(in)) {
        return -1;
    }
    if (is_b(in)) {
        i64 imm = (i64) (in & 0x03FFFFFFu);
        if (imm & (1LL << 25)) {
            imm |= ~((1LL << 26) - 1);
        }
        u64 tgt = src + (u64) (imm << 2);
        out[0] = 0x58000050u;
        out[1] = 0xD61F0200u;
        *(u64*) (out + 2) = tgt;
        *olen = 4;
        return 0;
    }
    if ((in & 0xFF000010u) == 0x54000000u) {
        return rel_cond(in, out, src, dst, olen);
    }
    if ((in & 0x7E000000u) == 0x34000000u) {
        return rel_cbz(in, out, src, olen);
    }
    if ((in & 0x7E000000u) == 0x36000000u) {
        return rel_tbz(in, out, src, olen);
    }
    if (is_ldr_lit(in)) {
        return rel_ldr_lit(in, out, src, olen);
    }
    if ((in & 0x1F000000u) == 0x10000000u) {
        int rd = (int) (in & 31);
        int isadrp = (in & 0x80000000u) != 0;
        i64 imm = ((i64) ((in >> 5) & 0x7FFFF) << 2) | ((in >> 29) & 3);
        if (imm & (1LL << 20)) {
            imm |= ~((1LL << 21) - 1);
        }
        u64 val = isadrp ? ((src & ~4095UL) + (u64) (imm << 12)) : (src + (u64) imm);
        emit_mov64(out, rd, val);
        *olen = 4;
        return 0;
    }
    (void) dst;
    out[0] = in;
    *olen = 1;
    return 0;
}

static u64 hook_install(u64 target, u64 repl) {
    if (!target) {
        return 0;
    }
    u8* pg = (u8*) xpage();
    if (!pg || TRAMP_USED + 256 > 4096) {
        return 0;
    }
    u64 tramp = (u64) (pg + TRAMP_USED);
    u32* src = (u32*) target;
    u32* out = (u32*) tramp;
    int oi = 0;
    for (int i = 0; i < 4; i++) {
        int olen = 0;
        if (reloc1(src[i], out + oi, target + (u64) i * 4, tramp + (u64) oi * 4, &olen) != 0 || olen <= 0) {
            TRAMP_USED += 256;
            return 0;
        }
        oi += olen;
    }
    out[oi++] = 0x58000050u;
    out[oi++] = 0xD61F0200u;
    *(u64*) (out + oi) = target + 16;
    oi += 2;
    cache_flush((void*) tramp, (void*) (tramp + (u64) oi * 4));
    TRAMP_USED += 256;
    if (patch16(target, repl) != 0) {
        return 0;
    }
    return tramp;
}

static long rule_apply(u8* p, long n) {
    if (RNUM <= 0 || n <= 0) {
        return 0;
    }
    int hits = 0;
    long i = 0;
    while (i < n) {
        int matched = 0;
        for (int r = 0; r < RNUM; r++) {
            int pl = RL[r];
            int rl = RLL[r];
            if (pl <= 0 || i + pl > n) {
                continue;
            }
            int m = 1;
            for (int k = 0; k < pl; k++) {
                if (p[i + k] != RPAT[r][k]) {
                    m = 0;
                    break;
                }
            }
            if (!m) {
                continue;
            }
            if (rl <= pl) {
                for (int k = 0; k < rl; k++) {
                    p[i + k] = RREP[r][k];
                }
                if (rl < pl) {
                    for (long j = i + pl; j < n; j++) {
                        p[j - (pl - rl)] = p[j];
                    }
                    n -= (pl - rl);
                }
                hits++;
                i += rl > 0 ? rl : 1;
                matched = 1;
                break;
            }
        }
        if (!matched) {
            i++;
        }
    }
    HITS += (u64) hits;
    return n;
}

static int rule_expand(u8* dst, long cap, const u8* src, long n, long* outLen) {
    long o = 0;
    long i = 0;
    int hits = 0;
    while (i < n) {
        int matched = 0;
        for (int r = 0; r < RNUM; r++) {
            int pl = RL[r];
            int rl = RLL[r];
            if (pl <= 0 || i + pl > n) {
                continue;
            }
            int m = 1;
            for (int k = 0; k < pl; k++) {
                if (src[i + k] != RPAT[r][k]) {
                    m = 0;
                    break;
                }
            }
            if (!m) {
                continue;
            }
            if (o + rl > cap) {
                return -1;
            }
            bcopy8(dst + o, RREP[r], (unsigned long) rl);
            o += rl;
            i += pl;
            hits++;
            matched = 1;
            break;
        }
        if (!matched) {
            if (o + 1 > cap) {
                return -1;
            }
            dst[o++] = src[i++];
        }
    }
    *outLen = o;
    HITS += (u64) hits;
    return hits;
}

struct iov2 {
    void* base;
    unsigned long len;
};

static long vm_read(u64 addr, void* buf, unsigned long len) {
    if (!addr || !buf || !len) {
        return -1;
    }
    struct iov2 l;
    struct iov2 r;
    l.base = buf;
    l.len = len;
    r.base = (void*) addr;
    r.len = len;
    return sys6(SYS_pvm_readv, 0, (long) &l, 1, (long) &r, 1, 0);
}

long native_scan(u64 start, u64 end, int t, int mode, double a, double b, const u8* nd, u64* out, long cap) {
    if (end <= start || !out || cap <= 0) {
        return 0;
    }
    int sz = t == 1 ? 1 : t == 2 ? 2 : t == 4 ? 4 : t == 8 ? 8 : t == 16 ? 4 : 8;
    unsigned long bufsz = 262144;
    long mr = sys6(SYS_mmap, 0, (long) bufsz, 3, 0x22, -1, 0);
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
                float f;
                int iv = (int) (buf[i] | (buf[i + 1] << 8) | (buf[i + 2] << 16) | (buf[i + 3] << 24));
                memcpy(&f, &iv, 4);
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
                memcpy(&dv, &lv, 8);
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

static long h_sendto(int fd, const void* buf, unsigned long len, unsigned int flags, const void* addr, int alen) {
    if (!O_ST) {
        return -1;
    }
    if (NET_ON && DROP_PM > 0) {
        u64 r = NET_OUT * 1103515245UL + 12345UL;
        if ((int) ((r >> 16) % 1000) < DROP_PM) {
            NET_DROP++;
            return (long) len;
        }
    }
    const void* use = buf;
    unsigned long useLen = len;
    static u8 scratch[16384];
    if (NET_ON && RNUM > 0 && buf && len > 0 && len < 8192) {
        long outLen = 0;
        static u8 tmpIn[8192];
        bcopy8(tmpIn, buf, len);
        if (rule_expand(scratch, sizeof(scratch), tmpIn, (long) len, &outLen) > 0 && outLen > 0) {
            use = scratch;
            useLen = (unsigned long) outLen;
        }
    }
    long n = ((fn6) O_ST)(fd, use, useLen, flags, addr, (void*) alen);
    if (n > 0) {
        NET_OUT += (u64) n;
    }
    return n;
}

static long h_recvfrom(int fd, void* buf, unsigned long len, unsigned int flags, void* addr, int* alen) {
    if (!O_RF) {
        return -1;
    }
    long n = ((fn6) O_RF)(fd, buf, len, flags, addr, (void*) alen);
    if (n > 0) {
        NET_IN += (u64) n;
        if (NET_ON && RNUM > 0 && buf) {
            long n2 = rule_apply((u8*) buf, n);
            if (n2 > 0 && n2 != n) {
                n = n2;
            }
        }
    }
    return n;
}

static long h_send(int fd, const void* buf, unsigned long len, unsigned int flags) {
    return h_sendto(fd, buf, len, flags, 0, 0);
}

static long h_recv(int fd, void* buf, unsigned long len, unsigned int flags) {
    return h_recvfrom(fd, buf, len, flags, 0, 0);
}

static int hook_net_adv(void) {
    if (!O_ST) {
        u64 t = native_sym("libc.so", "sendto");
        if (t) {
            O_ST = hook_install(t, (u64) h_sendto);
        }
    }
    if (!O_RF) {
        u64 t = native_sym("libc.so", "recvfrom");
        if (t) {
            O_RF = hook_install(t, (u64) h_recvfrom);
        }
    }
    if (!O_S) {
        u64 t = native_sym("libc.so", "send");
        if (t) {
            O_S = hook_install(t, (u64) h_send);
        }
    }
    if (!O_R) {
        u64 t = native_sym("libc.so", "recv");
        if (t) {
            O_R = hook_install(t, (u64) h_recv);
        }
    }
    return (O_ST ? 1 : 0) + (O_RF ? 1 : 0) + (O_S ? 1 : 0) + (O_R ? 1 : 0);
}

static int hook_clock_common(int vdso) {
    u64 cg = native_sym("libc.so", "clock_gettime");
    u64 gt = native_sym("libc.so", "gettimeofday");
    int a = cg ? patch16(cg, (u64) my_clock_gettime) : -2;
    int b = gt ? patch16(gt, (u64) my_gettimeofday) : -2;
    if (vdso) {
        u64 vc = vsym("__vdso_clock_gettime");
        u64 vg = vsym("__vdso_gettimeofday");
        int c1 = vc ? patch16(vc, (u64) my_clock_gettime) : -2;
        int d = vg ? patch16(vg, (u64) my_gettimeofday) : -2;
        return (a == 0 || b == 0 || c1 == 0 || d == 0) ? 0 : -1;
    }
    return (a == 0 || b == 0) ? 0 : -1;
}

#include <jni.h>

static JavaVM* JAVA_VM;

jint JNI_OnLoad(JavaVM* vm, void* reserved) {
    JAVA_VM = vm;
    return JNI_VERSION_1_6;
}

jstring Java_com_tyxy_ga_Native_hello(JNIEnv* env, jclass c) {
    return (*env)->NewStringUTF(env, "arm64 native ok");
}

jint Java_com_tyxy_ga_Native_ok(JNIEnv* env, jclass c) {
    return 1;
}

jint Java_com_tyxy_ga_Native_protect(JNIEnv* env, jclass c, jlong addr, jlong len) {
    u64 pg = page_size();
    u64 page = (u64) addr & ~(pg - 1);
    u64 end = ((u64) addr + (u64) len + pg - 1) & ~(pg - 1);
    return (jint) sys3(SYS_mprotect, page, end - page, 7);
}

jlong Java_com_tyxy_ga_Native_sym(JNIEnv* env, jclass c, jstring lib, jstring name) {
    const char* l = (*env)->GetStringUTFChars(env, lib, 0);
    const char* n = (*env)->GetStringUTFChars(env, name, 0);
    u64 v = native_sym(l, n);
    (*env)->ReleaseStringUTFChars(env, lib, l);
    (*env)->ReleaseStringUTFChars(env, name, n);
    return (jlong) v;
}

jlong Java_com_tyxy_ga_Native_base(JNIEnv* env, jclass c, jstring lib) {
    const char* l = (*env)->GetStringUTFChars(env, lib, 0);
    u64 v = lib_base(l);
    (*env)->ReleaseStringUTFChars(env, lib, l);
    return (jlong) v;
}

jint Java_com_tyxy_ga_Native_patch(JNIEnv* env, jclass c, jlong target, jlong repl) {
    return (jint) patch16((u64) target, (u64) repl);
}

void Java_com_tyxy_ga_Native_speed(JNIEnv* env, jclass c, jint pm) {
    SCALE = pm <= 0 ? 1000 : (u64) pm;
}

jint Java_com_tyxy_ga_Native_hookClock(JNIEnv* env, jclass c) {
    return (jint) hook_clock_common(0);
}

jint Java_com_tyxy_ga_Native_hookClockV(JNIEnv* env, jclass c, jint vdso) {
    return (jint) hook_clock_common(vdso);
}

jint Java_com_tyxy_ga_Native_hookNet(JNIEnv* env, jclass c, jint pm) {
    DROP_PM = pm;
    return (jint) hook_net_adv();
}

jint Java_com_tyxy_ga_Native_netOn0(JNIEnv* env, jclass c, jint on) {
    NET_ON = on;
    return NET_ON;
}

jint Java_com_tyxy_ga_Native_netRule(JNIEnv* env, jclass c, jbyteArray pat, jbyteArray rep) {
    if (RNUM >= MAXR || !pat || !rep) {
        return -1;
    }
    int pl = (*env)->GetArrayLength(env, pat);
    int rl = (*env)->GetArrayLength(env, rep);
    if (pl <= 0 || pl != rl || pl > RLEN) {
        return -2;
    }
    (*env)->GetByteArrayRegion(env, pat, 0, pl, (jbyte*) RPAT[RNUM]);
    (*env)->GetByteArrayRegion(env, rep, 0, pl, (jbyte*) RREP[RNUM]);
    RL[RNUM] = pl;
    RNUM++;
    return RNUM;
}

jint Java_com_tyxy_ga_Native_netClearRules(JNIEnv* env, jclass c) {
    int n = RNUM;
    RNUM = 0;
    HITS = 0;
    return n;
}

jlong Java_com_tyxy_ga_Native_netHits(JNIEnv* env, jclass c) {
    return (jlong) HITS;
}

jlongArray Java_com_tyxy_ga_Native_stats(JNIEnv* env, jclass c) {
    jlong v[3];
    v[0] = (jlong) NET_OUT;
    v[1] = (jlong) NET_IN;
    v[2] = (jlong) NET_DROP;
    jlongArray a = (*env)->NewLongArray(env, 3);
    if (a) {
        (*env)->SetLongArrayRegion(env, a, 0, 3, v);
    }
    return a;
}

void Java_com_tyxy_ga_Native_reset(JNIEnv* env, jclass c) {
    NET_OUT = 0;
    NET_IN = 0;
    NET_DROP = 0;
}

jint Java_com_tyxy_ga_Native_restore(JNIEnv* env, jclass c) {
    return (jint) restore_all();
}

jint Java_com_tyxy_ga_Native_audit(JNIEnv* env, jclass c) {
    return (jint) audit_writable();
}

jint Java_com_tyxy_ga_Native_page(JNIEnv* env, jclass c) {
    return (jint) page_size();
}

jint Java_com_tyxy_ga_Native_prot(JNIEnv* env, jclass c, jlong addr) {
    return (jint) prot_of((u64) addr);
}

jstring Java_com_tyxy_ga_Native_selinux(JNIEnv* env, jclass c) {
    static char b[256];
    long fd = sys3(SYS_openat, -100, (long) "/proc/self/attr/current", 0);
    if (fd < 0) {
        return (*env)->NewStringUTF(env, "unknown");
    }
    long n = sys3(SYS_read, fd, (long) b, 255);
    sys3(SYS_close, fd, 0, 0);
    if (n <= 0) {
        return (*env)->NewStringUTF(env, "unknown");
    }
    b[n] = 0;
    return (*env)->NewStringUTF(env, b);
}

long native_scan_ptr(u64 start, u64 end, u64 lo, u64 hi, int align, u64* out, long cap) {
    if (end <= start || !out || cap <= 0 || (align != 4 && align != 8)) {
        return 0;
    }
    unsigned long bufsz = 262144;
    long mr = sys6(SYS_mmap, 0, (long) bufsz, 3, 0x22, -1, 0);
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
    long mr = sys6(SYS_mmap, 0, (long) (pairs * 16), 3, 0x22, -1, 0);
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
    long mr = sys6(SYS_mmap, 0, (long) len, 3, 0x22, -1, 0);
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
    int cap = (int) (*env)->GetArrayLength(env, out);
    if (cap <= 0) {
        return 0;
    }
    long mr = sys6(SYS_mmap, 0, (long) (cap * 8), 3, 0x22, -1, 0);
    if (mr < 0 && mr > -4096) {
        return -2;
    }
    u64* buf = (u64*) mr;
    jbyte nbuf[32];
    const u8* np = 0;
    if (nd) {
        int nl = (*env)->GetArrayLength(env, nd);
        if (nl > 0 && nl <= 32) {
            (*env)->GetByteArrayRegion(env, nd, 0, nl, nbuf);
            np = (const u8*) nbuf;
        }
    }
    long n = native_scan((u64) s, (u64) e, t, mode, a, b, np, buf, cap);
    if (n > 0) {
        (*env)->SetLongArrayRegion(env, out, 0, (jsize) n, (jlong*) buf);
    }
    sys3(SYS_munmap, (long) buf, (long) (cap * 8), 0);
    return (jint) n;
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

static long vm_write(u64 addr, const void* buf, unsigned long len) {
    if (!addr || !buf || !len) {
        return -1;
    }
    struct iov2 l;
    struct iov2 r;
    l.base = (void*) buf;
    l.len = len;
    r.base = (void*) addr;
    r.len = len;
    return sys6(SYS_pvm_writev, 0, (long) &l, 1, (long) &r, 1, 0);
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
    long cap = 4194304L;
    long mr = sys6(SYS_mmap, 0, cap, 3, 0x22, -1, 0);
    if (mr < 0 && mr > -4096) {
        return 0;
    }
    char* buf = (char*) mr;
    long fd = sys3(SYS_openat, -100, (long) "/proc/self/maps", 0);
    if (fd < 0) {
        sys3(SYS_munmap, mr, cap, 0);
        return 0;
    }
    long tot = 0;
    while (tot < cap - 8192) {
        long n = sys3(SYS_read, fd, (long) (buf + tot), cap - 1 - tot);
        if (n <= 0) {
            break;
        }
        tot += n;
    }
    sys3(SYS_close, fd, 0, 0);
    buf[tot] = 0;
    jbyteArray out = (*env)->NewByteArray(env, (jsize) tot);
    if (out) {
        (*env)->SetByteArrayRegion(env, out, 0, (jsize) tot, (const jbyte*) buf);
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

long native_scan_xor(u64 start, u64 end, int t, const u8* nd, u64* out, long cap) {
    if (end <= start || !out || cap <= 0 || !nd) {
        return 0;
    }
    int sz = t == 1 ? 1 : t == 2 ? 2 : t == 4 ? 4 : t == 8 ? 8 : t == 16 ? 4 : 8;
    unsigned long bufsz = 262144;
    long mr = sys6(SYS_mmap, 0, (long) bufsz, 3, 0x22, -1, 0);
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
    long mr = sys6(SYS_mmap, 0, (long) (cap * 8), 3, 0x22, -1, 0);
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
    return (jint) native_selftest();
}

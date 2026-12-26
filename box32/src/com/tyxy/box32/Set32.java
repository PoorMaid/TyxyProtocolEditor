package com.tyxy.box32;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;

public class Set32 {

    static final String[] MODS = new String[]{"com.tyxy.ga", "com.tyxy.fx", "com.tyxy.tmod"};
    static final String[] MODN = new String[]{"辅助模块", "触控特效", "翻译模块"};

    Activity a;
    K32 k;
    Dialog d;
    LinearLayout body;
    int page;

    int BG;
    int CARD;
    int CARD2;
    int TXT;
    int SUB;
    int AC;
    int AC2;
    int ACL;

    Set32(K32 host) {
        this.a = host;
        this.k = host;
    }

    void colors() {
        AC = Share.getInt("ac", k.AC);
        AC2 = Share.getInt("ac2", k.AC2);
        if (Share.get("ac", "").length() == 0) {
            AC = k.AC;
            AC2 = k.AC2;
        }
        BG = mix(k.BG, 0xFF05090C, 0.5f);
        CARD = mix(AC, 0xFF101920, 0.11f);
        CARD2 = mix(AC, 0xFF15212A, 0.13f);
        TXT = mix(AC, 0xFFFFFFFF, 0.14f);
        SUB = mix(AC, 0xFFFFFFFF, 0.56f);
        ACL = mix(AC, 0xFFFFFFFF, 0.5f);
    }

    static int mix(int a, int b, float kk) {
        int r = (int) (Color.red(a) * kk + Color.red(b) * (1 - kk));
        int g = (int) (Color.green(a) * kk + Color.green(b) * (1 - kk));
        int bl = (int) (Color.blue(a) * kk + Color.blue(b) * (1 - kk));
        return Color.rgb(r, g, bl);
    }

    int dp(float v) {
        return (int) (v * a.getResources().getDisplayMetrics().density + 0.5f);
    }

    GradientDrawable round(int c, int r) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(c);
        g.setCornerRadius(dp(r));
        if (r >= 10) {
            g.setStroke(dp(1), 0x1CFFFFFF);
        }
        return g;
    }

    GradientDrawable grad(int c1, int c2, int r) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{c1, c2});
        g.setCornerRadius(dp(r));
        return g;
    }

    TextView tv(String s, int c, float sz) {
        TextView t = new TextView(a);
        t.setText(s);
        t.setTextColor(c);
        t.setTextSize(sz);
        return t;
    }

    TextView onAc(String s, float sz) {
        TextView t = tv(s, onColor(AC), sz);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(14), dp(10), dp(14), dp(10));
        t.setBackground(grad(AC, AC2, 12));
        return t;
    }

    static int onColor(int bg) {
        double w = ratio(0xFFFFFFFF, bg);
        double d = ratio(0xFF06231B, bg);
        return d >= w ? 0xFF06231B : 0xFFFFFFFF;
    }

    static double lin(int c) {
        double v = c / 255.0;
        return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }

    static double lum(int c) {
        return 0.2126 * lin((c >> 16) & 255) + 0.7152 * lin((c >> 8) & 255) + 0.0722 * lin(c & 255);
    }

    static double ratio(int x, int y) {
        double la = lum(x);
        double lb = lum(y);
        double hi = la > lb ? la : lb;
        double lo = la > lb ? lb : la;
        return (hi + 0.05) / (lo + 0.05);
    }

    LinearLayout rowBox(String title, String desc, View right, View.OnClickListener cb) {
        LinearLayout r = new LinearLayout(a);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(14), dp(11), dp(12), dp(11));
        r.setBackground(round(CARD, 14));
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView t = tv(title, TXT, 14);
        col.addView(t);
        if (desc != null && desc.length() > 0) {
            TextView s = tv(desc, SUB, 11);
            s.setPadding(0, dp(3), 0, 0);
            col.addView(s);
        }
        r.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
        if (right != null) {
            r.addView(right);
        }
        if (cb != null) {
            r.setOnClickListener(cb);
        }
        LinearLayout wrap = new LinearLayout(a);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(0, 0, 0, dp(8));
        wrap.addView(r, new LinearLayout.LayoutParams(-1, -2));
        return wrap;
    }

    LinearLayout wrap(View v) {
        LinearLayout w = new LinearLayout(a);
        w.setOrientation(LinearLayout.VERTICAL);
        w.setPadding(0, 0, 0, dp(8));
        w.addView(v, new LinearLayout.LayoutParams(-1, -2));
        return w;
    }

    void actRow(LinearLayout p, String title, String desc, String val, View.OnClickListener cb) {
        TextView v = tv(val == null ? "" : val, ACL, 12);
        v.setPadding(0, 0, dp(4), 0);
        p.addView(rowBox(title, desc, v, cb));
    }

    void togRow(LinearLayout p, String title, String desc, boolean on, View.OnClickListener cb) {
        TextView v = tv(on ? "已开" : "已关", on ? onColor(AC) : SUB, 11);
        v.setGravity(Gravity.CENTER);
        v.setPadding(dp(10), dp(4), dp(10), dp(4));
        v.setBackground(on ? round(AC, 9) : round(mix(SUB, 0xFF000000, 0.15f), 9));
        p.addView(rowBox(title, desc, v, cb));
    }

    void head(LinearLayout p, String t, String s) {
        TextView a1 = tv(t, TXT, 17);
        a1.setPadding(dp(2), dp(12), 0, 0);
        p.addView(a1);
        if (s != null && s.length() > 0) {
            TextView a2 = tv(s, SUB, 11);
            a2.setPadding(dp(2), dp(4), 0, dp(8));
            p.addView(a2);
        }
    }

    void sec(LinearLayout p, String t) {
        TextView a1 = tv(t, ACL, 12);
        a1.setPadding(dp(2), dp(12), 0, dp(6));
        p.addView(a1);
    }

    void show() {
        show(0);
    }

    void show(int startPage) {
        colors();
        d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setBackgroundColor(BG);
        LinearLayout bar = new LinearLayout(a);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(14), dp(14), dp(14), dp(8));
        TextView back = tv("‹ 返回", onColor(AC), 13);
        back.setPadding(dp(10), dp(6), dp(10), dp(6));
        back.setBackground(round(AC, 12));
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (page == 0) {
                    d.dismiss();
                } else {
                    render(0);
                }
            }
        });
        bar.addView(back);
        TextView ti = tv("设置", TXT, 16);
        ti.setPadding(dp(12), 0, 0, 0);
        bar.addView(ti);
        col.addView(bar);
        ScrollView sc = new ScrollView(a);
        body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(14), 0, dp(14), dp(20));
        sc.addView(body);
        col.addView(sc, new LinearLayout.LayoutParams(-1, 0, 1f));
        d.setContentView(col);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawableResource(android.R.color.transparent);
            w.setLayout(-1, -1);
        }
        d.show();
        render(startPage);
    }

    void render(int p) {
        page = p;
        colors();
        body.removeAllViews();
        if (p == 0) {
            head(body, "设置", "64 位与 32 位共用同一份配置，改哪边另一边都会跟着变");
            actRow(body, "基本设置", "隐藏 Root / XP、进程守护、悬浮球、模块、权限", "进入", new View.OnClickListener() {
                public void onClick(View v) {
                    render(1);
                }
            });
            actRow(body, "软件功能", "虚拟定位、机型信息、GMS、XP、翻译", "进入", new View.OnClickListener() {
                public void onClick(View v) {
                    render(2);
                }
            });
            actRow(body, "外观设置", "主题色、动画、触控特效、时长强度", "进入", new View.OnClickListener() {
                public void onClick(View v) {
                    render(3);
                }
            });
            actRow(body, "内置模块", "辅助 / 特效 / 翻译，重装与版本", "进入", new View.OnClickListener() {
                public void onClick(View v) {
                    render(4);
                }
            });
            actRow(body, "模块作用域", "哪些应用加载哪个模块，和 64 位共用同一份", "进入", new View.OnClickListener() {
                public void onClick(View v) {
                    render(5);
                }
            });
            actRow(body, "数据与备份", "清缓存、导出配置、看占用", "进入", new View.OnClickListener() {
                public void onClick(View v) {
                    render(6);
                }
            });
            actRow(body, "诊断与日志", "自检、日志、当前状态", "进入", new View.OnClickListener() {
                public void onClick(View v) {
                    render(7);
                }
            });
            actRow(body, "关于", "版本、签名、说明", "进入", new View.OnClickListener() {
                public void onClick(View v) {
                    render(8);
                }
            });
            return;
        }
        if (p == 1) {
            head(body, "基本设置", "这些开关作用于 32 位容器本身");
            sec(body, "隐藏与伪装");
            togRow(body, "隐藏 Xposed", "关闭后不再对目标应用隐藏模块痕迹", !Share.getBool("hideXp", true), new View.OnClickListener() {
                public void onClick(View v) {
                    Share.put("hideXp", Share.getBool("hideXp", true) ? "0" : "1");
                    render(1);
                }
            });
            togRow(body, "隐藏 Root", "把 su 路径与常见检测点挡掉", Share.getBool("hideRoot", true), new View.OnClickListener() {
                public void onClick(View v) {
                    Share.put("hideRoot", Share.getBool("hideRoot", true) ? "0" : "1");
                    render(1);
                }
            });
            sec(body, "运行");
            togRow(body, "常驻保活", (Guard32.on(a) ? (Guard32.running ? "通知常驻中" : "已开，等下次进容器") : "关")
                            + " · 一条通知，32 位容器和球不容易被系统清（和 64 位共用这个开关）",
                    Guard32.on(a), new View.OnClickListener() {
                        public void onClick(View v) {
                            boolean on = !Guard32.on(a);
                            Guard32.setOn(a, on);
                            boolean ok = Guard32.sync(a);
                            render(1);
                            k.toast(!on ? "已关掉常驻保活" : (ok ? (Guard32.notiOk(a) ? "已开始常驻保活" : "已开，但通知权限没给，看不到那条通知")
                                    : Guard32.why()));
                        }
                    });
            String w32 = Guard32.why();
            if (w32.length() > 0) {
                TextView wr = tv("上次没起来：" + w32, SUB, 10);
                wr.setPadding(0, dp(4), 0, dp(4));
                body.addView(wr);
            }
            togRow(body, "进程守护", "目标应用被杀后自动拉回（和上面的常驻保活是两件事）", Share.getBool("guard", false), new View.OnClickListener() {
                public void onClick(View v) {
                    Share.put("guard", Share.getBool("guard", false) ? "0" : "1");
                    render(1);
                }
            });
            togRow(body, "悬浮球", "32 位容器内的悬浮球入口", Share.getBool("ball32", true), new View.OnClickListener() {
                public void onClick(View v) {
                    Share.put("ball32", Share.getBool("ball32", true) ? "0" : "1");
                    render(1);
                }
            });
            togRow(body, "启动密码", "和 64 位共用一个密码，改一边两边都变", L32.hasPwd(a), new View.OnClickListener() {
                public void onClick(View v) {
                    pwdUi();
                }
            });
            sec(body, "模块与内核");
            actRow(body, "立即刷新", "停应用、覆盖最新模块、重装", "执行", new View.OnClickListener() {
                public void onClick(View v) {
                    d.dismiss();
                    k.refreshAll(null);
                }
            });
            actRow(body, "内存优化", "停掉容器里所有跑着的应用，释放内存", "执行", new View.OnClickListener() {
                public void onClick(View v) {
                    boolean ok = Bb.killAll();
                    k.toast(ok ? "已停掉全部应用" : "接口没回话，可能本来就没在跑");
                }
            });
            actRow(body, "安全退出", "停掉所有 32 位应用再退出", "退出", new View.OnClickListener() {
                public void onClick(View v) {
                    quit();
                }
            });
            return;
        }
        if (p == 2) {
            head(body, "软件功能", "这些值和 64 位共用");
            sec(body, "分组");
            actRow(body, "分组管理", "给应用分类，与 64 位共用同一份 groups.txt", "打开", new View.OnClickListener() {
                public void onClick(View v) {
                    d.dismiss();
                    k.groupManage32();
                }
            });
            actRow(body, "作用域模板", "把一份「要注入的应用清单」存下来，换机或换模块一键套用", "打开", new View.OnClickListener() {
                public void onClick(View v) {
                    d.dismiss();
                    k.tplPage32();
                }
            });
            sec(body, "设备与位置");
            actRow(body, "虚拟定位", "当前：" + (Share.get("loc", "").length() == 0 ? "未设置" : Share.get("loc", "")), "改", new View.OnClickListener() {
                public void onClick(View v) {
                    k.toast("定位在 64 位容器的「软件功能 → 虚拟定位」里统一设，这里读写同一份");
                }
            });
            actRow(body, "机型信息", "厂商 / 型号 / Android ID，与 64 位同步", Share.get("dev", "").length() == 0 ? "未改" : "已改", new View.OnClickListener() {
                public void onClick(View v) {
                    k.toast("机型信息在 64 位容器的「软件功能」里设，32 位自动跟随");
                }
            });
            sec(body, "开关");
            togRow(body, "GMS 支持", "给目标应用提供谷歌服务环境", Share.getBool("gms", false), new View.OnClickListener() {
                public void onClick(View v) {
                    boolean n = !Share.getBool("gms", false);
                    Share.put("gms", n ? "1" : "0");
                    k.toast(n ? "已开 · 下次启动目标应用生效" : "已关");
                    render(2);
                }
            });
            togRow(body, "XP 框架", "总开关，关掉后所有模块都不加载", Share.getBool("xpOn", true), new View.OnClickListener() {
                public void onClick(View v) {
                    boolean n = !Share.getBool("xpOn", true);
                    Share.put("xpOn", n ? "1" : "0");
                    Bb.xp(n);
                    render(2);
                }
            });
            sec(body, "翻译");
            togRow(body, "应用内翻译", "翻译模块总开关（写 hz_set.conf 的 on=）", transOn(), new View.OnClickListener() {
                public void onClick(View v) {
                    setTrans(!transOn());
                    render(2);
                }
            });
            actRow(body, "目标语言", "译文语言", transLang(), new View.OnClickListener() {
                public void onClick(View v) {
                    langPick();
                }
            });
            actRow(body, "翻网页 / 自绘文字", "两个分项开关", (trFlag("web") ? "网页开" : "网页关") + " · " + (trFlag("cv") ? "文字开" : "文字关"), new View.OnClickListener() {
                public void onClick(View v) {
                    trToggle();
                }
            });
            return;
        }
        if (p == 3) {
            head(body, "外观设置", "主题色与 64 位共用，改完两边一起变");
            sec(body, "主题色");
            final int[] vv = new int[]{0xFF35D6A4, 0xFF4EA8FF, 0xFF9B7BFF, 0xFFFFA23A, 0xFFFF6E9C};
            final int[] vv2 = new int[]{0xFF1BA37C, 0xFF2B6FD6, 0xFF6A4BD6, 0xFFD97A18, 0xFFD64A78};
            String[] nm = new String[]{"青绿", "蓝", "紫", "橙", "粉"};
            for (int i = 0; i < vv.length; i++) {
                final int idx = i;
                boolean cur = Share.getInt("ac", k.AC) == vv[i];
                TextView sw = tv("", cur ? onColor(vv[i]) : vv[i], 12);
                sw.setText(cur ? "当前" : "");
                sw.setGravity(Gravity.CENTER);
                sw.setPadding(dp(14), dp(6), dp(14), dp(6));
                sw.setBackground(grad(vv[i], vv2[i], 10));
                body.addView(rowBox(nm[i], cur ? "现在用的就是这个" : "点一下整套界面换色", sw, new View.OnClickListener() {
                    public void onClick(View v) {
                        Share.put("ac", String.valueOf(vv[idx]));
                        Share.put("ac2", String.valueOf(vv2[idx]));
                        k.applyTheme(vv[idx], vv2[idx]);
                        render(3);
                    }
                }));
            }
            sec(body, "动画与反馈");
            togRow(body, "页面动画", "列表进场、页面切换", Share.getBool("anim", true), new View.OnClickListener() {
                public void onClick(View v) {
                    Share.put("anim", Share.getBool("anim", true) ? "0" : "1");
                    render(3);
                }
            });
            actRow(body, "触控特效", "样式 / 时长 / 强度，和 64 位同一份配置", "调节", new View.OnClickListener() {
                public void onClick(View v) {
                    fxPick();
                }
            });
            return;
        }
        if (p == 4) {
            head(body, "内置模块", "32 位容器里内嵌的三个模块");
            for (int i = 0; i < MODS.length; i++) {
                final String mp = MODS[i];
                int vv = Bb.moduleVC(mp);
                String ver = vv < 0 ? "未装" : (vv > 0 ? "v" + vv : "已装");
                boolean on = Bb.moduleEnabled(mp);
                togRow(body, MODN[i], mp + " · " + ver, on, new View.OnClickListener() {
                    public void onClick(View v) {
                        Bb.moduleSet(mp, !Bb.moduleEnabled(mp));
                        render(4);
                    }
                });
            }
            sec(body, "操作");
            actRow(body, "重装全部模块", "强制覆盖安装到容器", "重装", new View.OnClickListener() {
                public void onClick(View v) {
                    d.dismiss();
                    k.refreshAll(null);
                }
            });
            actRow(body, "打开辅助模块设置", "进模块自己的界面", "打开", new View.OnClickListener() {
                public void onClick(View v) {
                    Bb.launch("com.tyxy.ga", 0);
                }
            });
            actRow(body, "打开翻译模块设置", "语言、词典、按应用规则", "打开", new View.OnClickListener() {
                public void onClick(View v) {
                    Bb.launch("com.tyxy.tmod", 0);
                }
            });
            return;
        }
        if (p == 5) {
            scopePage();
            return;
        }
        if (p == 6) {
            head(body, "数据与备份", "作用域和设置都在 /sdcard/LizardBox");
            actRow(body, "配置目录", "/sdcard/LizardBox", "看", new View.OnClickListener() {
                public void onClick(View v) {
                    k.toast("set.txt 是共用设置，xp_scope.txt 是模块作用域");
                }
            });
            actRow(body, "清空 32 位应用缓存", "只清本容器产生的临时文件", "清理", new View.OnClickListener() {
                public void onClick(View v) {
                    long n = clean();
                    k.toast(n <= 0 ? "没有可清的东西" : ("清了 " + (n / 1024) + " KB"));
                }
            });
            actRow(body, "导出应用清单", "每个应用 + 是否注入 + 有无数据，写成 txt", "导出", new View.OnClickListener() {
                public void onClick(View v) {
                    String r = expList();
                    k.toast(r);
                }
            });
            actRow(body, "导出配置", "把当前设置抄一份到 LizardBox/backup", "导出", new View.OnClickListener() {
                public void onClick(View v) {
                    k.toast(export() ? "已导出到 LizardBox/backup" : "导出失败，检查存储权限");
                }
            });
            return;
        }
        if (p == 7) {
            head(body, "诊断与日志", "先看这里再判断哪里不对");
            StringBuilder b = new StringBuilder();
            b.append("32 容器应用数：").append(apps().size()).append('\n');
            b.append("模块开关：辅助 ").append(Bb.moduleEnabled("com.tyxy.ga")).append("，特效 ").append(Bb.moduleEnabled("com.tyxy.fx")).append("，翻译 ").append(Bb.moduleEnabled("com.tyxy.tmod")).append('\n');
            b.append("翻译：").append(transOn() ? "开" : "关").append("，目标 ").append(transLang()).append('\n');
            int injN = 0;
            for (int i = 0; i < k.apps.size(); i++) {
                if (k.injGa(k.apps.get(i)[0])) {
                    injN++;
                }
            }
            b.append("注入作用域：").append(injN).append(" / ").append(k.apps.size()).append(" 个应用").append('\n');
            b.append("线程池：").append(Perf.stat()).append('\n');
            b.append("作用域文件：").append(Share.scope().exists() ? "在" : "还没生成").append('\n');
            b.append("共享设置：").append(Share.file().exists() ? "在" : "还没生成").append('\n');
            b.append("启动密码：").append(L32.hasPwd(a) ? "已设" : "没设");
            LinearLayout box = new LinearLayout(a);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(dp(14), dp(12), dp(14), dp(12));
            box.setBackground(round(CARD, 14));
            TextView t = tv(b.toString(), TXT, 12);
            t.setLineSpacing(dp(3), 1f);
            box.addView(t);
            body.addView(wrap(box));
            actRow(body, "注入失败汇总", "把所有被注入应用的失败点汇到一起，找哪个钩子反复挂", "查看", new View.OnClickListener() {
                public void onClick(View v) {
                    d.dismiss();
                    k.badPage32();
                }
            });
            actRow(body, "作用域生效验证", "拿启动日志和注入名单对一遍：勾了到底生效没有", "核对", new View.OnClickListener() {
                public void onClick(View v) {
                    d.dismiss();
                    k.verifyPage32();
                }
            });
            actRow(body, "作用域变更历史", "套模板、撤销都留一条，可回滚到任意一条", "查看", new View.OnClickListener() {
                public void onClick(View v) {
                    d.dismiss();
                    k.histPage32();
                }
            });
            actRow(body, "重载共享配置", "从 set.txt 重新读一遍", "重载", new View.OnClickListener() {
                public void onClick(View v) {
                    Share.load();
                    k.applyShare();
                    d.dismiss();
                    k.toast("已重载");
                }
            });
            return;
        }
        if (p == 8) {
            head(body, "关于", "蜥蜴 32 位容器");
            StringBuilder b = new StringBuilder();
            b.append("版本 ").append(k.verName()).append('\n');
            b.append("包名 top.niunaijun.blackboxa32\n");
            b.append("内核 BlackBox 2.1.0\n");
            b.append("内嵌：辅助 / 特效 / 翻译\n");
            b.append("与 64 位共用 /sdcard/LizardBox/set.txt\n");
            b.append("签名与 64 位同证书，可覆盖升级");
            LinearLayout box = new LinearLayout(a);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(dp(14), dp(12), dp(14), dp(12));
            box.setBackground(round(CARD, 14));
            TextView t = tv(b.toString(), TXT, 12);
            t.setLineSpacing(dp(3), 1f);
            box.addView(t);
            body.addView(wrap(box));
            actRow(body, "官方网站", SITE + " · 版本更新与说明", "打开", new View.OnClickListener() {
                public void onClick(View v) {
                    openUrl("http://" + SITE);
                }
            });
            actRow(body, "联系邮箱", MAIL + " · 问题反馈、崩溃日志", "写信", new View.OnClickListener() {
                public void onClick(View v) {
                    openMail(MAIL);
                }
            });
        }
    }

    static final String SITE = "nobady.bbroot.com";
    static final String MAIL = "tyxypoor@outlook.com";

    void openUrl(String u) {
        try {
            Intent it = new Intent(Intent.ACTION_VIEW);
            it.setData(android.net.Uri.parse(u));
            a.startActivity(it);
        } catch (Throwable t) {
            copyStr(u);
            k.toast("没有可用浏览器，地址已复制");
        }
    }

    void openMail(String m) {
        try {
            Intent it = new Intent(Intent.ACTION_SENDTO);
            it.setData(android.net.Uri.parse("mailto:" + m));
            it.putExtra(Intent.EXTRA_SUBJECT, "蜥蜴 32 位容器 反馈");
            a.startActivity(it);
        } catch (Throwable t) {
            copyStr(m);
            k.toast("没有可用邮箱应用，地址已复制");
        }
    }

    void copyStr(String s2) {
        try {
            android.content.ClipboardManager cm = (android.content.ClipboardManager) a.getSystemService(android.content.Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(android.content.ClipData.newPlainText("t", s2));
        } catch (Throwable t) {
        }
    }

    void pwdUi() {
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(18), dp(14), dp(18), dp(6));
        final android.widget.EditText e1 = new android.widget.EditText(a);
        e1.setHint("启动密码，留空表示取消密码");
        e1.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        e1.setTextColor(TXT);
        e1.setHintTextColor(SUB);
        col.addView(e1);
        final android.widget.EditText e2 = new android.widget.EditText(a);
        e2.setHint("销毁密码，可留空");
        e2.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        e2.setTextColor(TXT);
        e2.setHintTextColor(SUB);
        col.addView(e2);
        TextView tip = tv("两个容器共用一个密码：这里改，64 位那边跟着变", SUB, 11);
        tip.setPadding(0, dp(8), 0, 0);
        col.addView(tip);
        new android.app.AlertDialog.Builder(a)
                .setTitle("启动密码")
                .setView(col)
                .setPositiveButton("保存", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface dd, int w) {
                        String p1 = e1.getText().toString().trim();
                        String p2 = e2.getText().toString().trim();
                        String hp = p1.length() == 0 ? "" : L32.hash(p1, "p");
                        String hw = p2.length() == 0 ? "" : L32.hash(p2, "w");
                        L32.putHash(a, hp, hw);
                        Share.put("lk_p", hp);
                        Share.put("lk_w", hw);
                        k.toast(p1.length() == 0 ? "已取消密码" : "密码已保存，两个容器都生效");
                        render(1);
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    static boolean autoOn(String mp) {
        if (!Share.getBool("autoScope", true)) {
            return false;
        }
        return Share.getBool("autoScope_" + mp, true);
    }

    static void autoScan() {
        if (!Share.getBool("autoScope", true)) {
            return;
        }
        Perf.bg(new Runnable() {
            public void run() {
                try {
                    ArrayList<String[]> as = Bb.installedApps(0);
                    ArrayList<String> now = new ArrayList<String>();
                    for (int i = 0; i < as.size(); i++) {
                        now.add(as.get(i)[0]);
                    }
                    String base = Share.get("autoBase32", "");
                    if (base.length() == 0) {
                        Share.put("autoBase32", join(now));
                        return;
                    }
                    ArrayList<String> was = split(base);
                    ArrayList<String> add = new ArrayList<String>();
                    for (int i = 0; i < now.size(); i++) {
                        if (!was.contains(now.get(i))) {
                            add.add(now.get(i));
                        }
                    }
                    for (int i = 0; i < add.size(); i++) {
                        String pkg = add.get(i);
                        for (int m = 0; m < MODS.length; m++) {
                            if (!autoOn(MODS[m])) {
                                continue;
                            }
                            String v = readScope(MODS[m]);
                            if ("none".equals(v)) {
                                continue;
                            }
                            if (v == null || v.length() == 0 || "*".equals(v)) {
                                continue;
                            }
                            if (!contains(v, pkg)) {
                                putScope(MODS[m], v + "," + pkg + "@0");
                            }
                        }
                    }
                    for (int i = 0; i < add.size(); i++) {
                        if (!was.contains(add.get(i))) {
                            was.add(add.get(i));
                        }
                    }
                    Share.put("autoBase32", join(was));
                } catch (Throwable t) {
                }
            }
        }, "tyxy-autoscope32");
    }

    static boolean contains(String list, String pkg) {
        String[] it = list.split(",");
        for (int i = 0; i < it.length; i++) {
            String one = it[i].trim();
            int p = one.indexOf('@');
            if (p > 0) {
                one = one.substring(0, p);
            }
            if (one.equals(pkg)) {
                return true;
            }
        }
        return false;
    }

    static String join(ArrayList<String> ls) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ls.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(ls.get(i));
        }
        return sb.toString();
    }

    static ArrayList<String> split(String s) {
        ArrayList<String> out = new ArrayList<String>();
        if (s == null || s.length() == 0) {
            return out;
        }
        String[] it = s.split(",");
        for (int i = 0; i < it.length; i++) {
            String one = it[i].trim();
            if (one.length() > 0) {
                out.add(one);
            }
        }
        return out;
    }

    void quit() {
        d.dismiss();
        Perf.bg(new Runnable() {
            public void run() {
                try {
                    Bb.killAll();
                } catch (Throwable t) {
                }
                a.runOnUiThread(new Runnable() {
                    public void run() {
                        a.finish();
                        System.exit(0);
                    }
                });
            }
        }, "tyxy-quit");
    }

    ArrayList<String[]> apps() {
        ArrayList<String[]> out = new ArrayList<String[]>();
        try {
            out = Bb.installedApps(0);
        } catch (Throwable t) {
        }
        return out;
    }

    void scopePage() {
        head(body, "模块作用域", "和 64 位共用 LizardBox/xp_scope.txt；一个应用可以不勾，勾了就生效");
        for (int i = 0; i < MODS.length; i++) {
            final String mp = MODS[i];
            String st = scopeText(mp);
            actRow(body, MODN[i], "现在：" + st, "全开 / 全关", new View.OnClickListener() {
                public void onClick(View v) {
                    if (scopeAll(mp)) {
                        scopeSet(mp, false);
                    } else {
                        scopeSet(mp, true);
                    }
                    render(5);
                }
            });
        }
        sec(body, "新装应用自动勾（每个模块各管各的）");
        togRow(body, "总闸", "关掉下面三个都不勾", Share.getBool("autoScope", true), new View.OnClickListener() {
            public void onClick(View v) {
                boolean n = !Share.getBool("autoScope", true);
                Share.put("autoScope", n ? "1" : "0");
                render(5);
            }
        });
        for (int i = 0; i < MODS.length; i++) {
            final String mp = MODS[i];
            togRow(body, MODN[i] + "自动勾", autoOn(mp) ? "新装应用自动进" + MODN[i] + "作用域" : "新装应用不进" + MODN[i] + "作用域", autoOn(mp), new View.OnClickListener() {
                public void onClick(View v) {
                    boolean n = !Share.getBool("autoScope_" + mp, true);
                    Share.put("autoScope_" + mp, n ? "1" : "0");
                    render(5);
                    k.toast(MODN[0] + (n ? " 已开" : " 已关"));
                }
            });
        }
        sec(body, "逐个应用（点一下切换）");
        ArrayList<String[]> as = apps();
        if (as.isEmpty()) {
            TextView e = tv("32 位容器里还没有装应用，先去装一个", SUB, 12);
            e.setPadding(dp(4), dp(10), 0, 0);
            body.addView(e);
            return;
        }
        for (int i = 0; i < as.size(); i++) {
            final String pkg = as.get(i)[0];
            String label = as.get(i).length > 1 && as.get(i)[1] != null ? as.get(i)[1] : pkg;
            StringBuilder on = new StringBuilder();
            for (int m = 0; m < MODS.length; m++) {
                if (inScope(MODS[m], pkg)) {
                    on.append(MODN[m].charAt(0));
                }
            }
            String mark = on.length() == 0 ? "不加载" : on.toString();
            togRow(body, label, pkg, on.length() > 0, new View.OnClickListener() {
                public void onClick(View v) {
                    boolean any = inScope(MODS[0], pkg) || inScope(MODS[1], pkg) || inScope(MODS[2], pkg);
                    for (int m = 0; m < MODS.length; m++) {
                        addOne(MODS[m], pkg, !any);
                    }
                    render(5);
                }
            });
            if (i > 60) {
                TextView more = tv("还有更多应用，先在主界面装好再来", SUB, 11);
                more.setPadding(dp(4), dp(8), 0, 0);
                body.addView(more);
                break;
            }
        }
    }

    static boolean isNone(String v) {
        return "none".equals(v);
    }

    static boolean isAll(String v) {
        return v == null || v.length() == 0 || "*".equals(v);
    }

    String scopeText(String mp) {
        String v = readScope(mp);
        if (isNone(v)) {
            return "全部关闭";
        }
        if (isAll(v)) {
            return "全部打开";
        }
        return v.split(",").length + " 个应用";
    }

    boolean scopeAll(String mp) {
        return !isNone(readScope(mp));
    }

    boolean inScope(String mp, String pkg) {
        String v = readScope(mp);
        if (isNone(v)) {
            return false;
        }
        if (isAll(v)) {
            return true;
        }
        String[] it = v.split(",");
        for (int i = 0; i < it.length; i++) {
            String one = it[i].trim();
            int p = one.indexOf('@');
            if (p > 0) {
                one = one.substring(0, p);
            }
            if (one.equals(pkg)) {
                return true;
            }
        }
        return false;
    }

    void scopeSet(String mp, boolean all) {
        putScope(mp, all ? "*" : "none");
    }

    void addOne(String mp, String pkg, boolean on) {
        String v = readScope(mp);
        ArrayList<String> cur = new ArrayList<String>();
        if (isAll(v)) {
            for (int i = 0; i < MODS.length; i++) {
            }
            ArrayList<String[]> as = apps();
            for (int i = 0; i < as.size(); i++) {
                cur.add(as.get(i)[0] + "@0");
            }
        } else if (!isNone(v)) {
            String[] it = v.split(",");
            for (int i = 0; i < it.length; i++) {
                if (it[i].length() > 0) {
                    cur.add(it[i]);
                }
            }
        }
        String key = pkg + "@0";
        if (on) {
            if (!cur.contains(key)) {
                cur.add(key);
            }
        } else {
            cur.remove(key);
            if (cur.size() == 0) {
                putScope(mp, "none");
                return;
            }
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cur.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(cur.get(i));
        }
        putScope(mp, sb.toString());
    }

    static synchronized String readScope(String mp) {
        File f = Share.scope();
        if (!f.isFile()) {
            return "";
        }
        try {
            String raw = Io.readTextAll(f, 262144);
            if (raw.length() <= 0) {
                return "";
            }
            String[] ls = raw.split("\n");
            for (int i = 0; i < ls.length; i++) {
                String t = ls[i].trim();
                int p = t.indexOf('=');
                if (p > 0 && t.substring(0, p).trim().equals(mp)) {
                    return t.substring(p + 1).trim();
                }
            }
        } catch (Throwable t) {
        }
        return "";
    }

    static synchronized void putScope(String mp, String val) {
        File f = Share.scope();
        StringBuilder sb = new StringBuilder();
        boolean hit = false;
        try {
            if (f.isFile()) {
                String raw = Io.readTextAll(f, 262144);
                String[] ls = raw.split("\n", -1);
                for (int i = 0; i < ls.length; i++) {
                    String t = ls[i];
                    int p = t.indexOf('=');
                    if (p > 0 && t.substring(0, p).trim().equals(mp)) {
                        if (!hit) {
                            sb.append(mp).append('=').append(val).append('\n');
                            hit = true;
                        }
                        continue;
                    }
                    if (t.length() == 0) {
                        continue;
                    }
                    sb.append(t).append('\n');
                }
            }
            if (!hit) {
                sb.append(mp).append('=').append(val).append('\n');
            }
            Io.writeAtomic(f, Io.u8(sb.toString()));
        } catch (Throwable t) {
        }
    }

    static File trConf(String name) {
        File d = new File(android.os.Environment.getExternalStorageDirectory(), "Download/田园蜥蜴翻译");
        if (name == null) {
            return new File(d, "hz_set.conf");
        }
        return new File(d, name);
    }

    static String trGet(String key) {
        File a = new File(android.os.Environment.getExternalStorageDirectory(), "Android/data/com.tyxy.tmod/files/hz_set.conf");
        File b = trConf(null);
        File f = a.isFile() && a.length() > 0 ? a : b;
        if (!f.isFile()) {
            return "";
        }
        try {
            String raw = Io.readTextAll(f, 262144);
            String[] ls = raw.split("\n");
            for (int i = 0; i < ls.length; i++) {
                String t = ls[i].trim();
                int p = t.indexOf('=');
                if (p > 0 && t.substring(0, p).trim().equals(key)) {
                    return t.substring(p + 1).trim();
                }
            }
        } catch (Throwable t) {
        }
        return "";
    }

    static void trPut(String key, String val) {
        File[] fs = new File[]{
                new File(android.os.Environment.getExternalStorageDirectory(), "Android/data/com.tyxy.tmod/files/hz_set.conf"),
                trConf(null)
        };
        for (int k = 0; k < fs.length; k++) {
            File f = fs[k];
            try {
                File pd = f.getParentFile();
                if (pd != null && !pd.exists()) {
                    pd.mkdirs();
                }
                StringBuilder sb = new StringBuilder();
                boolean hit = false;
                if (f.isFile()) {
                    String[] ls = Io.readTextAll(f, 262144).split("\n", -1);
                    for (int i = 0; i < ls.length; i++) {
                        String t = ls[i];
                        int p = t.indexOf('=');
                        if (p > 0 && t.substring(0, p).trim().equals(key)) {
                            if (!hit) {
                                sb.append(key).append('=').append(val).append('\n');
                                hit = true;
                            }
                            continue;
                        }
                        if (t.length() == 0 && i == ls.length - 1) {
                            continue;
                        }
                        sb.append(t).append('\n');
                    }
                }
                if (!hit) {
                    sb.append(key).append('=').append(val).append('\n');
                }
                Io.writeAtomic(f, Io.u8(sb.toString()));
            } catch (Throwable t) {
            }
        }
    }

    boolean transOn() {
        String v = trGet("on");
        if (v.length() == 0) {
            v = trGet("run");
        }
        return !("0".equals(v) || "false".equals(v));
    }

    void setTrans(boolean on) {
        trPut("on", on ? "1" : "0");
        Share.put("translOn", on ? "1" : "0");
        k.toast(on ? "翻译已开 · 目标应用重启后生效" : "翻译已关 · 目标应用重启后生效");
    }

    String transLang() {
        String v = trGet("default");
        return v.length() == 0 ? "zh-CN" : v;
    }

    boolean trFlag(String key) {
        String v = trGet(key);
        return !("0".equals(v) || "false".equals(v));
    }

    void trToggle() {
        boolean w = trFlag("web");
        boolean c = trFlag("cv");
        if (w) {
            trPut("web", "0");
            trPut("cv", "0");
            k.toast("网页与自绘文字翻译都关了");
        } else {
            trPut("web", "1");
            trPut("cv", "1");
            k.toast("网页与自绘文字翻译都开了");
        }
        render(2);
    }

    void langPick() {
        final String[] nm = new String[]{"简体中文", "繁體中文", "English", "日本語", "한국어", "Русский", "不翻译"};
        final String[] vv = new String[]{"zh-CN", "zh-TW", "en", "ja", "ko", "ru", "off"};
        android.app.AlertDialog.Builder b = new android.app.AlertDialog.Builder(a);
        b.setTitle("译文语言");
        b.setItems(nm, new android.content.DialogInterface.OnClickListener() {
            public void onClick(android.content.DialogInterface dd, int w) {
                if ("off".equals(vv[w])) {
                    trPut("on", "0");
                } else {
                    trPut("on", "1");
                    trPut("default", vv[w]);
                }
                render(2);
            }
        });
        b.show();
    }

    void fxPick() {
        final String[] nm = new String[]{"涟漪", "光晕", "拖尾", "爆点", "星火", "双波", "时长 260", "时长 420", "时长 600", "时长 820", "强度 1", "强度 2", "强度 3", "强度 4", "强度 5"};
        android.app.AlertDialog.Builder b = new android.app.AlertDialog.Builder(a);
        b.setTitle("触控特效");
        b.setItems(nm, new android.content.DialogInterface.OnClickListener() {
            public void onClick(android.content.DialogInterface dd, int w) {
                if (w < 6) {
                    Share.put("fxLevel", String.valueOf(w));
                } else if (w < 10) {
                    int[] ms = new int[]{260, 420, 600, 820};
                    Share.put("fxMs", String.valueOf(ms[w - 6]));
                } else {
                    Share.put("fxPow", String.valueOf(w - 9));
                }
                k.writeFxFromShare();
                k.toast("已保存，切回目标应用看效果");
            }
        });
        b.show();
    }

    long clean() {
        long n = 0;
        try {
            File c = a.getCacheDir();
            n += del(c);
        } catch (Throwable t) {
        }
        return n;
    }

    long del(File f) {
        long n = 0;
        if (f == null || !f.exists()) {
            return 0;
        }
        if (f.isDirectory()) {
            File[] ls = f.listFiles();
            if (ls != null) {
                for (int i = 0; i < ls.length; i++) {
                    n += del(ls[i]);
                }
            }
        }
        long sz = f.length();
        if (f.delete()) {
            n += sz;
        }
        return n;
    }

    String expList() {
        try {
            StringBuilder sb = new StringBuilder();
            sb.append("田园蜥蜴 32 位容器 应用清单\n");
            sb.append("时间：").append(new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.CHINA)
                    .format(new java.util.Date())).append('\n');
            sb.append("作用域：").append(k.scMode.length() == 0 ? "all" : k.scMode);
            if ("list".equals(k.scMode)) {
                sb.append(" 共").append(k.scList.size()).append("项");
            }
            sb.append('\n');
            sb.append("应用数：").append(k.apps.size()).append('\n');
            sb.append("----\n");
            java.io.File base = new java.io.File(k.getFilesDir().getParentFile(), "blackbox/data/user/0");
            for (int i = 0; i < k.apps.size(); i++) {
                String pk = k.apps.get(i)[0];
                String lb = k.apps.get(i)[1];
                java.io.File dd = new java.io.File(base, pk);
                long sz = dd.isDirectory() ? dirSize(dd) : 0L;
                sb.append(pk).append(" | ").append(lb == null ? "" : lb)
                        .append(" | 注入=").append(k.injGa(pk) ? "是" : "否")
                        .append(" | 数据=").append(dd.isDirectory() ? (sz / 1024 + "KB") : "无")
                        .append('\n');
            }
            java.io.File out = new java.io.File(Share.dir(), "清单-32.txt");
            Io.writeText(out, sb.toString());
            return "已导出 " + out.getAbsolutePath();
        } catch (Throwable t) {
            return "导出失败：" + t;
        }
    }

    long dirSize(java.io.File d) {
        long n = 0;
        try {
            java.io.File[] fs = d.listFiles();
            if (fs == null) {
                return 0;
            }
            for (int i = 0; i < fs.length; i++) {
                n += fs[i].isDirectory() ? dirSize(fs[i]) : fs[i].length();
            }
        } catch (Throwable t) {
        }
        return n;
    }

    boolean export() {
        try {
            File d = new File(Share.dir(), "backup");
            if (!d.exists()) {
                d.mkdirs();
            }
            String stamp = new java.text.SimpleDateFormat("MMdd_HHmmss", java.util.Locale.US).format(new java.util.Date());
            File out = new File(d, "set_" + stamp + ".txt");
            StringBuilder sb = new StringBuilder();
            File f = Share.file();
            if (f.isFile()) {
                sb.append(Io.readTextAll(f, 262144));
            }
            Io.writeAtomic(out, Io.u8(sb.toString()));
            return true;
        } catch (Throwable t) {
            return false;
        }
    }
}
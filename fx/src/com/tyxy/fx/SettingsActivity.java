package com.tyxy.fx;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Environment;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;

public class SettingsActivity extends Activity {

    static final int BG = 0xFF08120F;
    static final int CARD = 0xFF12211C;
    static final int TXT = 0xFFEAF7F2;
    static final int SUB = 0xFF87A99C;
    static final int ACC = 0xFF35D6A4;
    static final int ACC2 = 0xFF1BA37C;

    int level = 2;
    int hue = 152;
    boolean vib = false;
    boolean press = true;
    int ms = 420;
    int pow = 3;
    boolean trail = true;
    int size = 100;
    boolean glow = false;
    boolean hold = true;
    String skip = "";
    Preview pv;

    protected void onCreate(Bundle b) {
        super.onCreate(b);
        level = getSharedPreferences("fx", 0).getInt("level", 2);
        hue = getSharedPreferences("fx", 0).getInt("hue", 152);
        vib = getSharedPreferences("fx", 0).getBoolean("vib", false);
        press = getSharedPreferences("fx", 0).getBoolean("press", true);
        ms = getSharedPreferences("fx", 0).getInt("ms", 420);
        pow = getSharedPreferences("fx", 0).getInt("pow", 3);
        trail = getSharedPreferences("fx", 0).getBoolean("trail", true);
        size = getSharedPreferences("fx", 0).getInt("size", 100);
        glow = getSharedPreferences("fx", 0).getBoolean("glow", false);
        hold = getSharedPreferences("fx", 0).getBoolean("hold", true);
        skip = getSharedPreferences("fx", 0).getString("skip", "");
        build();
    }

    int dp(float v) {
        return (int) (getResources().getDisplayMetrics().density * v + 0.5f);
    }

    GradientDrawable gd(int c1, int c2, float r) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{c1, c2});
        d.setCornerRadius(dp(r));
        return d;
    }

    GradientDrawable solid(int c, float r) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(c);
        d.setCornerRadius(dp(r));
        return d;
    }

    TextView tx(String s, int c, float sz) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(c);
        t.setTextSize(sz);
        t.setPadding(0, dp(3), 0, dp(3));
        return t;
    }

    Button chip(String s, boolean on) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextSize(13);
        b.setTextColor(on ? BG : TXT);
        b.setBackground(on ? gd(ACC, ACC2, 13) : solid(CARD, 13));
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(40), 1f);
        lp.setMargins(dp(3), 0, dp(3), 0);
        b.setLayoutParams(lp);
        return b;
    }

    void build() {
        ScrollView sc = new ScrollView(this);
        sc.setBackgroundColor(BG);
        final LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(18), dp(22), dp(18), dp(24));

        col.addView(tx("田园蜥蜴触控特效", TXT, 20));
        col.addView(tx("容器内所有应用通用 · 改动后重启容器内应用生效", SUB, 10));

        pv = new Preview();
        pv.level = level;
        pv.hue = hue;
        pv.ms = ms;
        pv.pow = pow;
        pv.size = size;
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-1, dp(170));
        plp.setMargins(0, dp(14), 0, dp(14));
        col.addView(pv, plp);

        col.addView(tx("样式", SUB, 11));
        final String[] names = new String[]{"涟漪", "光晕", "拖尾", "爆点", "星火", "双波"};
        LinearLayout r1 = new LinearLayout(this);
        for (int i = 0; i < names.length; i++) {
            final int idx = i + 1;
            Button b = chip(names[i], level == idx);
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    level = idx;
                    save();
                    rebuild();
                }
            });
            r1.addView(b);
            if (i == 2) {
                col.addView(r1);
                r1 = new LinearLayout(this);
            }
        }
        col.addView(r1);

        col.addView(tx("时长", SUB, 11));
        LinearLayout r1b = new LinearLayout(this);
        final int[] mss = new int[]{260, 420, 600, 820};
        final String[] msn = new String[]{"很快", "标准", "舒缓", "很慢"};
        for (int i = 0; i < mss.length; i++) {
            final int mv = mss[i];
            Button b = chip(msn[i], ms == mv);
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    ms = mv;
                    save();
                    rebuild();
                }
            });
            r1b.addView(b);
        }
        col.addView(r1b);

        col.addView(tx("强度", SUB, 11));
        LinearLayout r1c = new LinearLayout(this);
        final int[] pws = new int[]{1, 2, 3, 4, 5};
        for (int i = 0; i < pws.length; i++) {
            final int pv2 = pws[i];
            Button b = chip("第 " + pv2 + " 档", pow == pv2);
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    pow = pv2;
                    save();
                    rebuild();
                }
            });
            r1c.addView(b);
        }
        col.addView(r1c);

        col.addView(tx("大小", SUB, 11));
        LinearLayout r1d = new LinearLayout(this);
        final int[] szs = new int[]{85, 100, 120};
        final String[] szn = new String[]{"小一点", "标准", "大一点"};
        for (int i = 0; i < szs.length; i++) {
            final int sv = szs[i];
            Button b = chip(szn[i], size == sv);
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    size = sv;
                    save();
                    rebuild();
                }
            });
            r1d.addView(b);
        }
        col.addView(r1d);

        col.addView(tx("颜色", SUB, 11));
        final int[] hs = new int[]{152, 200, 275, 30, 330, 210};
        LinearLayout r2 = new LinearLayout(this);
        for (int i = 0; i < hs.length; i++) {
            final int hv = hs[i];
            View dot = new View(this);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(Color.HSVToColor(new float[]{hv % 360, 0.72f, 1f}));
            g.setStroke(hue == hv ? dp(3) : 0, 0xFFFFFFFF);
            dot.setBackground(g);
            LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(0, dp(36), 1f);
            dl.setMargins(dp(5), dp(5), dp(5), dp(5));
            dot.setLayoutParams(dl);
            dot.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    hue = hv;
                    save();
                    rebuild();
                }
            });
            r2.addView(dot);
        }
        col.addView(r2);

        col.addView(tx("手感", SUB, 11));
        LinearLayout r3 = new LinearLayout(this);
        Button bv = chip("点击震动", vib);
        bv.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                vib = !vib;
                save();
                rebuild();
            }
        });
        r3.addView(bv);
        Button bp = chip("按压回弹", press);
        bp.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                press = !press;
                save();
                rebuild();
            }
        });
        r3.addView(bp);
        col.addView(r3);
        LinearLayout r4 = new LinearLayout(this);
        Button bt = chip("滑动拖尾", trail);
        bt.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                trail = !trail;
                save();
                rebuild();
            }
        });
        r4.addView(bt);
        Button bg2 = chip("手指光点", glow);
        bg2.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                glow = !glow;
                save();
                rebuild();
            }
        });
        r4.addView(bg2);
        Button bh = chip("长按蓄力", hold);
        bh.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                hold = !hold;
                save();
                rebuild();
            }
        });
        r4.addView(bh);
        col.addView(r4);

        Button bs = chip(skip.length() == 0 ? "不生效的应用：全部生效" : "不生效的应用：" + skip.split(",").length + " 个", false);
        LinearLayout.LayoutParams blp2 = new LinearLayout.LayoutParams(-1, dp(40));
        blp2.setMargins(0, dp(6), 0, 0);
        bs.setLayoutParams(blp2);
        bs.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                editSkip();
            }
        });
        col.addView(bs);
        if (skip.length() > 0) {
            Button bpr = chip("清理排除名单里已卸载的", false);
            LinearLayout.LayoutParams blp3 = new LinearLayout.LayoutParams(-1, dp(36));
            blp3.setMargins(0, dp(6), 0, 0);
            bpr.setLayoutParams(blp3);
            bpr.setTextSize(11);
            bpr.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    pruneSkip();
                }
            });
            col.addView(bpr);
        }

        Button saveBtn = chip("保存并应用", true);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, dp(46));
        slp.setMargins(0, dp(16), 0, dp(6));
        saveBtn.setLayoutParams(slp);
        saveBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                save();
                toast("已保存到 " + writeAll(level, hue, vib, press));
                finish();
            }
        });
        col.addView(saveBtn);

        Button reset = chip("恢复默认", false);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, dp(42));
        reset.setLayoutParams(rlp);
        reset.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                level = 2;
                hue = 152;
                vib = false;
                press = true;
                ms = 420;
                pow = 3;
                trail = true;
                size = 100;
                glow = false;
                hold = true;
                skip = "";
                save();
                writeAll(level, hue, vib, press);
                rebuild();
            }
        });
        col.addView(reset);

        col.addView(tx("说明", SUB, 11));
        col.addView(tx("· 这个页面只改外观，不影响被改的应用本身\n"
                + "· 作用域在「蜥蜴免root修改器 → 设置 → 外观设置 / 容器内部美化」里按应用选\n"
                + "· 保存后要重开容器里的应用才生效，已经在跑的不会热更", SUB, 10));

        sc.addView(col);
        setContentView(sc);
    }

    void rebuild() {
        build();
    }

    void editSkip() {
        final EditText ed = new EditText(this);
        ed.setHint("包名，逗号分隔，比如 com.tencent.tmgp.sgame,com.miui.home");
        ed.setText(skip);
        ed.setTextSize(12);
        new AlertDialog.Builder(this).setTitle("这些应用不画触控特效")
                .setMessage("填包名（逗号分隔）。留空表示全部应用都生效。改完要重启那些应用才生效。")
                .setView(ed)
                .setPositiveButton("保存", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        String t = ed.getText().toString().replace(" ", "").replace("，", ",").trim();
                        String[] ps = t.split(",");
                        StringBuilder sb = new StringBuilder();
                        for (int i = 0; i < ps.length; i++) {
                            String p = ps[i].trim();
                            if (p.length() == 0) {
                                continue;
                            }
                            if (sb.length() > 0) {
                                sb.append(',');
                            }
                            sb.append(p);
                        }
                        skip = sb.toString();
                        save();
                        writeAll(level, hue, vib, press);
                        rebuild();
                        toast(skip.length() == 0 ? "已设为全部生效" : "已保存 " + skip.split(",").length + " 个应用");
                    }
                }).setNeutralButton("从已装应用挑", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        pickSkipApps();
                    }
                }).setNegativeButton("取消", null).show();
    }

    void pruneSkip() {
        String[] cs = skip.split(",");
        StringBuilder keep = new StringBuilder();
        StringBuilder gone = new StringBuilder();
        int gn = 0;
        for (int i = 0; i < cs.length; i++) {
            String p = cs[i].trim();
            if (p.length() == 0) {
                continue;
            }
            if (installed(p)) {
                if (keep.length() > 0) {
                    keep.append(',');
                }
                keep.append(p);
            } else {
                if (gone.length() > 0) {
                    gone.append('\n');
                }
                gone.append(p);
                gn++;
            }
        }
        if (gn == 0) {
            toast("名单里 " + cs.length + " 个都还装着，没东西要清");
            return;
        }
        skip = keep.toString();
        save();
        writeAll(level, hue, vib, press);
        rebuild();
        new AlertDialog.Builder(this).setTitle("已清理 " + gn + " 个")
                .setMessage(gone.toString())
                .setPositiveButton("知道了", null).show();
    }

    boolean installed(String p) {
        try {
            getPackageManager().getPackageInfo(p, 0);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    void pickSkipApps() {
        java.util.List<android.content.pm.PackageInfo> ps;
        try {
            ps = getPackageManager().getInstalledPackages(0);
        } catch (Throwable t) {
            ps = null;
        }
        if (ps == null || ps.isEmpty()) {
            toast("读不到已装应用，可能没有权限");
            return;
        }
        final ArrayList<String> pk = new ArrayList<String>();
        java.util.HashSet<String> cur = new java.util.HashSet<String>();
        if (skip.length() > 0) {
            String[] cs = skip.split(",");
            for (int i = 0; i < cs.length; i++) {
                String t = cs[i].trim();
                if (t.length() > 0) {
                    cur.add(t);
                }
            }
        }
        for (int i = 0; i < ps.size() && pk.size() < 300; i++) {
            String p = ps.get(i).packageName;
            if (p == null || p.length() == 0) {
                continue;
            }
            if (p.equals(getPackageName()) || p.startsWith("com.tyxy.") || "android".equals(p)) {
                continue;
            }
            pk.add(p);
        }
        if (pk.isEmpty()) {
            toast("没有可选的应用");
            return;
        }
        final boolean[] ck = new boolean[pk.size()];
        for (int i = 0; i < pk.size(); i++) {
            ck[i] = cur.contains(pk.get(i));
        }
        new AlertDialog.Builder(this).setTitle("不画特效的应用（可多选）")
                .setMultiChoiceItems(pk.toArray(new String[0]), ck, new DialogInterface.OnMultiChoiceClickListener() {
                    public void onClick(DialogInterface d, int w, boolean on) {
                        ck[w] = on;
                    }
                })
                .setPositiveButton("保存", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        StringBuilder sb = new StringBuilder();
                        for (int i = 0; i < pk.size(); i++) {
                            if (!ck[i]) {
                                continue;
                            }
                            if (sb.length() > 0) {
                                sb.append(',');
                            }
                            sb.append(pk.get(i));
                        }
                        skip = sb.toString();
                        save();
                        writeAll(level, hue, vib, press);
                        rebuild();
                        toast(skip.length() == 0 ? "已设为全部生效" : "已保存 " + skip.split(",").length + " 个应用");
                    }
                }).setNegativeButton("取消", null).show();
    }

    void save() {
        getSharedPreferences("fx", 0).edit().putInt("level", level).putInt("hue", hue)
                .putBoolean("vib", vib).putBoolean("press", press)
                .putInt("ms", ms).putInt("pow", pow).putBoolean("trail", trail)
                .putInt("size", size).putBoolean("glow", glow).putBoolean("hold", hold)
                .putString("skip", skip).commit();
    }

    String readScope() {
        try {
            String[] paths = new String[]{new File(Environment.getExternalStorageDirectory(), "tyxy_fx.pack").getAbsolutePath(),
                    new File(getFilesDir(), "tyxy_fx.pack").getAbsolutePath()};
            for (int i = 0; i < paths.length; i++) {
                File f = new File(paths[i]);
                if (!f.exists() || f.length() < 5) {
                    continue;
                }
                byte[] b = new byte[(int) f.length()];
                java.io.FileInputStream in = new java.io.FileInputStream(f);
                int off = 0;
                int r;
                while (off < b.length && (r = in.read(b, off, b.length - off)) > 0) {
                    off += r;
                }
                in.close();
                String[] ls = new String(b, 0, off, "UTF-8").split("\n");
                for (int k = 0; k < ls.length; k++) {
                    String s = ls[k].trim();
                    if (s.startsWith("scope=") && s.length() > 6) {
                        return s.substring(6).trim();
                    }
                }
            }
        } catch (Throwable t) {
        }
        return "all";
    }

    String writeAll(int lv, int hu, boolean vb, boolean pr) {
        String cfg = "touch=1\nfx=" + lv + "\nhue=" + hu + "\nvib=" + (vb ? 1 : 0)
                + "\npress=" + (pr ? 1 : 0) + "\nms=" + ms + "\npow=" + pow
                + "\ntrail=" + (trail ? 1 : 0)
                + "\nsize=" + size + "\nglow=" + (glow ? 1 : 0) + "\nhold=" + (hold ? 1 : 0)
                + "\nscope=" + readScope() + "\nskip=" + skip + "\n";
        int n = 0;
        try {
            File s = new File(Environment.getExternalStorageDirectory(), "tyxy_fx.pack");
            FileOutputStream o = new FileOutputStream(s);
            o.write(cfg.getBytes("UTF-8"));
            o.close();
            n++;
        } catch (Throwable t) {
        }
        try {
            File s2 = new File(getFilesDir(), "tyxy_fx.pack");
            FileOutputStream o2 = new FileOutputStream(s2);
            o2.write(cfg.getBytes("UTF-8"));
            o2.close();
            n++;
        } catch (Throwable t) {
        }
        try {
            File d = getExternalFilesDir(null);
            if (d != null) {
                FileOutputStream o3 = new FileOutputStream(new File(d, "tyxy_fx.pack"));
                o3.write(cfg.getBytes("UTF-8"));
                o3.close();
                n++;
            }
        } catch (Throwable t) {
        }
        return n + " 个位置";
    }

    void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    class Preview extends View {
        int level = 2;
        int hue = 152;
        int ms = 420;
        int pow = 3;
        int size = 100;

        float sk() {
            return size / 100f;
        }

        Preview() {
            super(SettingsActivity.this);
            setBackground(solid(0xFF0D1B16, 14));
        }

        protected void onDraw(Canvas c) {
            super.onDraw(c);
            try {
                int w = getWidth();
                int h = getHeight();
                int cx = w / 2;
                int cy = h / 2;
                long t = android.os.SystemClock.uptimeMillis();
                int base = Color.HSVToColor(new float[]{hue % 360, 0.72f, 1f});
                Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
                ring.setStyle(Paint.Style.STROKE);
                ring.setStrokeWidth(dp(2));
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                int maxR = (int) ((Math.min(w, h) / 2 - dp(8)) * sk());
                for (int k = 0; k < 3; k++) {
                    float ph = ((t + k * 330) % 1000) / 1000f;
                    int a = (int) (170 * (1 - ph));
                    if (a < 0) {
                        a = 0;
                    }
                    ring.setColor((a << 24) | (base & 0x00FFFFFF));
                    float r = dp(4) + maxR * ph;
                    if (level == 2) {
                        Paint soft = new Paint(Paint.ANTI_ALIAS_FLAG);
                        soft.setColor(((a / 2) << 24) | (base & 0x00FFFFFF));
                        c.drawCircle(cx, cy, r, soft);
                        c.drawCircle(cx, cy, r, ring);
                    } else if (level == 3) {
                        for (int j = 0; j < 5; j++) {
                            int aa = Math.max(0, a - j * 26);
                            p.setColor((aa << 24) | (base & 0x00FFFFFF));
                            c.drawCircle(cx - j * dp(4), cy + j * dp(3), Math.max(1, dp(5) - j), p);
                        }
                        c.drawCircle(cx, cy, r, ring);
                    } else if (level == 4) {
                        for (int j = 0; j < 8; j++) {
                            double ang = j * Math.PI / 4 + ph * 3.14;
                            float rr = dp(6) + ph * maxR;
                            p.setColor((a << 24) | (base & 0x00FFFFFF));
                            c.drawCircle((float) (cx + Math.cos(ang) * rr), (float) (cy + Math.sin(ang) * rr), dp(3), p);
                        }
                    } else if (level == 5) {
                        for (int j = 0; j < 8; j++) {
                            double ang = j * Math.PI / 4 + ph * 1.8;
                            float rr = (dp(6) + ph * maxR * 0.8f);
                            p.setColor((a << 24) | (base & 0x00FFFFFF));
                            c.drawCircle((float) (cx + Math.cos(ang) * rr), (float) (cy + Math.sin(ang) * rr), dp(2.6f), p);
                        }
                    } else if (level == 6) {
                        c.drawCircle(cx, cy, r, ring);
                        Paint r2 = new Paint(Paint.ANTI_ALIAS_FLAG);
                        r2.setStyle(Paint.Style.STROKE);
                        r2.setStrokeWidth(dp(1.4f));
                        r2.setColor(((a * 6 / 10) << 24) | (base & 0x00FFFFFF));
                        c.drawCircle(cx, cy, r * 0.58f, r2);
                    } else {
                        c.drawCircle(cx, cy, r, ring);
                    }
                }
                p.setColor(base);
                c.drawCircle(cx, cy, dp(5), p);
                if (isShown()) {
                    postInvalidateOnAnimation();
                }
            } catch (Throwable t) {
            }
        }
    }
}
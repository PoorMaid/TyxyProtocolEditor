package com.tyxy.box;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.util.LruCache;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MapPick extends Activity {
    int BG = 0xFF0B1712;
    int CARD = 0xFF16281F;
    int TXT = 0xFFEAF7F1;
    int SUB = 0xFF9ECDC0;
    int AC = 0xFF35D6A4;
    int AC2 = 0xFF1F9E86;

    static int mixc(int a, int b, float k) {
        int r = (int) (android.graphics.Color.red(a) * k + android.graphics.Color.red(b) * (1 - k));
        int g = (int) (android.graphics.Color.green(a) * k + android.graphics.Color.green(b) * (1 - k));
        int bl = (int) (android.graphics.Color.blue(a) * k + android.graphics.Color.blue(b) * (1 - k));
        return android.graphics.Color.rgb(r, g, bl);
    }

    void theme() {
        android.content.SharedPreferences p = getSharedPreferences("box", 0);
        AC = p.getInt("ac", 0xFF35D6A4);
        AC2 = p.getInt("ac2", 0xFF1F9E86);
        BG = mixc(AC, 0xFF000000, 0.06f);
        CARD = mixc(AC, 0xFF000000, 0.085f);
        SUB = mixc(AC, 0xFFFFFFFF, 0.42f);
        TXT = mixc(AC, 0xFFFFFFFF, 0.12f);
    }

    double clat;
    double clng;
    int zoom = 16;
    MapView mv;
    TextView info;
    EditText et;
    final Handler h = new Handler(Looper.getMainLooper());
    final ExecutorService pool = Executors.newFixedThreadPool(3);

    int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        theme();
        double la = getIntent().getDoubleExtra("lat", 39.9087);
        double ln = getIntent().getDoubleExtra("lng", 116.3975);
        boolean has = getIntent().getBooleanExtra("has", false);
        double[] g = Loc.wgs2gcj(la, ln);
        clat = has ? g[0] : 39.9087;
        clng = has ? g[1] : 116.3975;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);

        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(10), dp(10), dp(10), dp(6));
        TextView back = new TextView(this);
        back.setText("‹ 返回");
        back.setTextColor(SUB);
        back.setTextSize(14);
        back.setPadding(dp(4), dp(8), dp(12), dp(8));
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                finish();
            }
        });
        bar.addView(back);
        TextView title = new TextView(this);
        title.setText("选一个位置");
        title.setTextColor(TXT);
        title.setTextSize(15);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        bar.addView(title);
        TextView ok = new TextView(this);
        ok.setText("确定");
        ok.setTextColor(BG);
        ok.setTextSize(13);
        ok.setGravity(Gravity.CENTER);
        ok.setPadding(dp(14), dp(7), dp(14), dp(7));
        ok.setBackground(new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT, new int[]{AC, AC2}));
        ((android.graphics.drawable.GradientDrawable) ok.getBackground()).setCornerRadius(dp(10));
        ok.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                double[] w = Loc.gcj2wgs(clat, clng);
                Intent r = new Intent();
                r.putExtra("lat", w[0]);
                r.putExtra("lng", w[1]);
                setResult(RESULT_OK, r);
                finish();
            }
        });
        bar.addView(ok);
        root.addView(bar);

        LinearLayout sr = new LinearLayout(this);
        sr.setGravity(Gravity.CENTER_VERTICAL);
        sr.setPadding(dp(10), dp(2), dp(10), dp(8));
        et = new EditText(this);
        et.setHint("搜索地点，如：清远 城市广场");
        et.setHintTextColor(0xFF6E958A);
        et.setTextColor(TXT);
        et.setTextSize(13);
        et.setSingleLine(true);
        et.setBackgroundColor(0xFF13251D);
        et.setPadding(dp(10), dp(8), dp(10), dp(8));
        et.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        sr.addView(et);
        TextView find = new TextView(this);
        find.setText("搜索");
        find.setTextColor(BG);
        find.setTextSize(13);
        find.setGravity(Gravity.CENTER);
        find.setPadding(dp(12), dp(8), dp(12), dp(8));
        find.setBackgroundColor(AC);
        find.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                search(et.getText().toString());
            }
        });
        LinearLayout.LayoutParams fl = new LinearLayout.LayoutParams(-2, -2);
        fl.setMargins(dp(6), 0, 0, 0);
        sr.addView(find, fl);
        TextView me = new TextView(this);
        me.setText("定位");
        me.setTextColor(TXT);
        me.setTextSize(13);
        me.setGravity(Gravity.CENTER);
        me.setPadding(dp(12), dp(8), dp(12), dp(8));
        me.setBackgroundColor(0xFF1E3A2E);
        me.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                locateMe();
            }
        });
        LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(-2, -2);
        ml.setMargins(dp(6), 0, 0, 0);
        sr.addView(me, ml);
        root.addView(sr);

        FrameLayout holder = new FrameLayout(this);
        holder.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1f));
        mv = new MapView(this);
        holder.addView(mv, new FrameLayout.LayoutParams(-1, -1));
        FrameLayout.LayoutParams zlp = new FrameLayout.LayoutParams(dp(38), dp(38));
        zlp.gravity = Gravity.END | Gravity.BOTTOM;
        zlp.setMargins(0, 0, dp(10), dp(60));
        TextView zin = new TextView(this);
        zin.setText("＋");
        zin.setTextColor(TXT);
        zin.setTextSize(18);
        zin.setGravity(Gravity.CENTER);
        zin.setBackgroundColor(0xCC16281F);
        zin.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (zoom < 19) {
                    zoom++;
                    mv.invalidate();
                    upInfo();
                }
            }
        });
        holder.addView(zin, zlp);
        FrameLayout.LayoutParams zlp2 = new FrameLayout.LayoutParams(dp(38), dp(38));
        zlp2.gravity = Gravity.END | Gravity.BOTTOM;
        zlp2.setMargins(0, 0, dp(10), dp(16));
        TextView zout = new TextView(this);
        zout.setText("－");
        zout.setTextColor(TXT);
        zout.setTextSize(18);
        zout.setGravity(Gravity.CENTER);
        zout.setBackgroundColor(0xCC16281F);
        zout.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (zoom > 3) {
                    zoom--;
                    mv.invalidate();
                    upInfo();
                }
            }
        });
        holder.addView(zout, zlp2);
        root.addView(holder);

        info = new TextView(this);
        info.setTextColor(SUB);
        info.setTextSize(11);
        info.setPadding(dp(14), dp(8), dp(14), dp(12));
        root.addView(info);
        upInfo();

        setContentView(root);
        try {
            if (checkSelfPermission("android.permission.ACCESS_FINE_LOCATION") != 0) {
                requestPermissions(new String[]{"android.permission.ACCESS_FINE_LOCATION", "android.permission.ACCESS_COARSE_LOCATION"}, 5);
            }
        } catch (Throwable t) {
        }
    }

    void upInfo() {
        double[] w = Loc.gcj2wgs(clat, clng);
        info.setText("中心点 " + Loc.fmt(w[0]) + ", " + Loc.fmt(w[1]) + "　级别 " + zoom
                + "\n拖动地图把中心十字对准要定位的地方，然后点「确定」");
    }

    void fail(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    void search(final String q) {
        if (q == null || q.trim().length() == 0) {
            fail("先输入地点");
            return;
        }
        fail("搜索中…");
        pool.execute(new Runnable() {
            public void run() {
                final ArrayList<String[]> out = new ArrayList<String[]>();
                String enc = "";
                try {
                    enc = URLEncoder.encode(q, "UTF-8");
                } catch (Throwable t) {
                }
                String j = http("https://photon.komoot.io/api/?limit=8&lang=zh&q=" + enc, true);
                try {
                    JSONArray fs = new JSONObject(j).getJSONArray("features");
                    for (int i = 0; i < fs.length(); i++) {
                        JSONObject f = fs.getJSONObject(i);
                        JSONArray c = f.getJSONObject("geometry").getJSONArray("coordinates");
                        JSONObject p = f.getJSONObject("properties");
                        StringBuilder nm = new StringBuilder();
                        String n = p.optString("name", "");
                        String city = p.optString("city", "");
                        String st = p.optString("state", "");
                        String co = p.optString("country", "");
                        if (n.length() > 0) {
                            nm.append(n);
                        }
                        if (city.length() > 0 && !city.equals(n)) {
                            nm.append(" · ").append(city);
                        }
                        if (st.length() > 0) {
                            nm.append(" · ").append(st);
                        }
                        if (co.length() > 0) {
                            nm.append(" · ").append(co);
                        }
                        out.add(new String[]{nm.toString(), String.valueOf(c.getDouble(1)), String.valueOf(c.getDouble(0))});
                    }
                } catch (Throwable t) {
                }
                if (out.isEmpty()) {
                    String j2 = http("https://nominatim.openstreetmap.org/search?format=json&limit=8&q=" + enc, true);
                    try {
                        JSONArray arr = new JSONArray(j2);
                        for (int i = 0; i < arr.length(); i++) {
                            JSONObject o = arr.getJSONObject(i);
                            out.add(new String[]{o.optString("display_name"), o.getString("lat"), o.getString("lon")});
                        }
                    } catch (Throwable t) {
                    }
                }
                h.post(new Runnable() {
                    public void run() {
                        if (out.isEmpty()) {
                            fail("没搜到，换个说法或检查网络");
                            return;
                        }
                        String[] items = new String[out.size()];
                        for (int i = 0; i < out.size(); i++) {
                            items[i] = out.get(i)[0];
                        }
                        new AlertDialog.Builder(MapPick.this).setTitle("选一个结果").setItems(items, new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int w) {
                                try {
                                    double la = Double.parseDouble(out.get(w)[1]);
                                    double ln = Double.parseDouble(out.get(w)[2]);
                                    double[] g = Loc.wgs2gcj(la, ln);
                                    clat = g[0];
                                    clng = g[1];
                                    zoom = 17;
                                    mv.invalidate();
                                    upInfo();
                                } catch (Throwable t) {
                                }
                            }
                        }).show();
                    }
                });
            }
        });
    }

    void locateMe() {
        try {
            LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
            Location best = null;
            String[] ps = new String[]{"gps", "network", "passive"};
            for (int i = 0; i < ps.length; i++) {
                try {
                    Location l = lm.getLastKnownLocation(ps[i]);
                    if (l != null && (best == null || l.getTime() > best.getTime())) {
                        best = l;
                    }
                } catch (Throwable t) {
                }
            }
            if (best != null) {
                double[] g = Loc.wgs2gcj(best.getLatitude(), best.getLongitude());
                clat = g[0];
                clng = g[1];
                zoom = 17;
                mv.invalidate();
                upInfo();
                fail("已定位到当前地点");
                return;
            }
            fail("没拿到定位，请在系统里打开定位或手动搜索");
        } catch (Throwable t) {
            fail("定位不可用：" + t);
        }
    }

    static String http(String u, boolean ua) {
        HttpURLConnection c = null;
        InputStream in = null;
        try {
            c = (HttpURLConnection) new URL(u).openConnection();
            c.setConnectTimeout(8000);
            c.setReadTimeout(10000);
            c.setRequestProperty("User-Agent", "LizardBox/3.2 (Android)");
            c.setRequestProperty("Accept", "application/json");
            in = c.getInputStream();
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            byte[] b = new byte[8192];
            int n;
            while ((n = in.read(b)) > 0) {
                bo.write(b, 0, n);
            }
            return new String(bo.toByteArray(), "UTF-8");
        } catch (Throwable t) {
            return "";
        } finally {
            Io.close(in);
            try {
                if (c != null) {
                    c.disconnect();
                }
            } catch (Throwable t) {
            }
        }
    }

    class MapView extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint cross = new Paint(Paint.ANTI_ALIAS_FLAG);
        final LruCache<String, Bitmap> cache = new LruCache<String, Bitmap>(80) {
            protected int sizeOf(String k, Bitmap v) {
                return 1;
            }
        };
        float lastX;
        float lastY;
        long lastTap;
        float downX;
        float downY;
        boolean moved;

        MapView(Context c) {
            super(c);
            p.setFilterBitmap(true);
            cross.setColor(0xFFFF5C5C);
            cross.setStrokeWidth(dp(2));
            cross.setStyle(Paint.Style.STROKE);
            setBackgroundColor(0xFF0E1F18);
        }

        double tileX(double lng, int z) {
            return (lng + 180.0) / 360.0 * (1 << z);
        }

        double tileY(double lat, int z) {
            double r = Math.toRadians(lat);
            return (1 - Math.log(Math.tan(r) + 1 / Math.cos(r)) / Math.PI) / 2 * (1 << z);
        }

        double lngOf(double tx, int z) {
            return tx / (double) (1 << z) * 360.0 - 180.0;
        }

        double latOf(double ty, int z) {
            double n = Math.PI - 2.0 * Math.PI * ty / (1 << z);
            return Math.toDegrees(Math.atan(0.5 * (Math.exp(n) - Math.exp(-n))));
        }

        @Override
        protected void onDraw(Canvas cv) {
            super.onDraw(cv);
            int w = getWidth();
            int h = getHeight();
            if (w == 0 || h == 0) {
                return;
            }
            double txc = tileX(clng, zoom);
            double tyc = tileY(clat, zoom);
            int x0 = (int) Math.floor(txc - w / 2.0 / 256);
            int x1 = (int) Math.floor(txc + w / 2.0 / 256);
            int y0 = (int) Math.floor(tyc - h / 2.0 / 256);
            int y1 = (int) Math.floor(tyc + h / 2.0 / 256);
            int max = (1 << zoom) - 1;
            for (int tx = x0; tx <= x1; tx++) {
                for (int ty = y0; ty <= y1; ty++) {
                    if (ty < 0 || ty > max) {
                        continue;
                    }
                    int xx = ((tx % (max + 1)) + (max + 1)) % (max + 1);
                    float left = (float) ((tx - txc) * 256 + w / 2.0);
                    float top = (float) ((ty - tyc) * 256 + h / 2.0);
                    String key = zoom + "/" + xx + "/" + ty;
                    Bitmap bm = cache.get(key);
                    if (bm != null) {
                        cv.drawBitmap(bm, null, new android.graphics.RectF(left, top, left + 256, top + 256), p);
                    } else {
                        p.setColor(0xFF14261E);
                        cv.drawRect(left, top, left + 256, top + 256, p);
                        p.setColor(0xFF1B3128);
                        cv.drawRect(left + 1, top + 1, left + 255, top + 255, p);
                        fetch(key, xx, ty, zoom);
                    }
                }
            }
            int cx = w / 2;
            int cy = h / 2;
            cv.drawCircle(cx, cy, dp(9), cross);
            cv.drawLine(cx - dp(15), cy, cx - dp(4), cy, cross);
            cv.drawLine(cx + dp(4), cy, cx + dp(15), cy, cross);
            cv.drawLine(cx, cy - dp(15), cx, cy - dp(4), cross);
            cv.drawLine(cx, cy + dp(4), cx, cy + dp(15), cross);
        }

        void fetch(final String key, final int x, final int y, final int z) {
            if (fetching.contains(key)) {
                return;
            }
            fetching.add(key);
            pool.execute(new Runnable() {
                public void run() {
                    Bitmap bm = fromDisk(key);
                    if (bm == null) {
                        int s = (x + y) % 4 + 1;
                        String u = "https://wprd0" + s + ".is.autonavi.com/appmaptile?lang=zh_cn&size=1&scl=1&style=7&x=" + x + "&y=" + y + "&z=" + z;
                        bm = decode(u);
                        if (bm == null) {
                            bm = decode("https://tile.openstreetmap.org/" + z + "/" + x + "/" + y + ".png");
                        } else {
                            toDisk(key, bm);
                        }
                    }
                    final Bitmap ok = bm;
                    fetching.remove(key);
                    if (ok != null) {
                        h.post(new Runnable() {
                            public void run() {
                                cache.put(key, ok);
                                invalidate();
                            }
                        });
                    }
                }
            });
        }

        final java.util.HashSet<String> fetching = new java.util.HashSet<String>();

        Bitmap decode(String u) {
            HttpURLConnection c = null;
            InputStream in = null;
            try {
                c = (HttpURLConnection) new URL(u).openConnection();
                c.setConnectTimeout(7000);
                c.setReadTimeout(7000);
                c.setRequestProperty("User-Agent", "LizardBox/3.2 (Android) Mozilla/5.0");
                in = c.getInputStream();
                final Bitmap bm = BitmapFactory.decodeStream(in);
                return bm;
            } catch (Throwable t) {
                return null;
            } finally {
                Io.close(in);
                try {
                    if (c != null) {
                        c.disconnect();
                    }
                } catch (Throwable t) {
                }
            }
        }

        File tileFile(String key) {
            return new File(new File(getCacheDir(), "map"), key.replace('/', '_') + ".png");
        }

        Bitmap fromDisk(String key) {
            try {
                File f = tileFile(key);
                if (f.exists() && f.length() > 100) {
                    return BitmapFactory.decodeFile(f.getAbsolutePath());
                }
            } catch (Throwable t) {
            }
            return null;
        }

        void toDisk(String key, Bitmap bm) {
            FileOutputStream o = null;
            try {
                File f = tileFile(key);
                File d = f.getParentFile();
                if (d != null && !d.exists()) {
                    d.mkdirs();
                }
                o = new FileOutputStream(f);
                bm.compress(Bitmap.CompressFormat.PNG, 90, o);
                o.flush();
            } catch (Throwable t) {
            } finally {
                Io.close(o);
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            switch (e.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    lastX = e.getX();
                    lastY = e.getY();
                    downX = lastX;
                    downY = lastY;
                    moved = false;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dx = e.getX() - lastX;
                    float dy = e.getY() - lastY;
                    if (Math.abs(e.getX() - downX) + Math.abs(e.getY() - downY) > dp(6)) {
                        moved = true;
                    }
                    double txc = tileX(clng, zoom) - dx / 256.0;
                    double tyc = tileY(clat, zoom) - dy / 256.0;
                    int max = (1 << zoom);
                    txc = ((txc % max) + max) % max;
                    if (tyc < 0) {
                        tyc = 0;
                    }
                    if (tyc > max) {
                        tyc = max;
                    }
                    clng = lngOf(txc, zoom);
                    clat = latOf(tyc, zoom);
                    lastX = e.getX();
                    lastY = e.getY();
                    invalidate();
                    upInfo();
                    return true;
                case MotionEvent.ACTION_UP:
                    if (!moved) {
                        long now = System.currentTimeMillis();
                        if (now - lastTap < 320) {
                            if (zoom < 19) {
                                zoom++;
                                invalidate();
                                upInfo();
                            }
                        }
                        lastTap = now;
                    }
                    return true;
            }
            return true;
        }
    }
}

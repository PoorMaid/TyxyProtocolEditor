package com.tyxy.ga;

import android.webkit.WebView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

public class WebCap {

    public static final ArrayList<String[]> WEB = new ArrayList<String[]>();
    public static final int MAX = 200;
    static volatile boolean installed;

    static final String JS =
            "(function(){" +
                    "if(window.__tyxyHooked){return 'already'}" +
                    "window.__tyxyHooked=1;" +
                    "window.__tyxyNet=[];" +
                    "function push(o){try{var a=window.__tyxyNet;if(a.length>300){a.shift()}a.push(o)}catch(e){}}" +
                    "function cut(s){try{if(s==null){return ''}s=String(s);return s.length>4000?s.substring(0,4000):s}catch(e){return ''}}" +
                    "var of=window.fetch;" +
                    "if(of){window.fetch=function(u,o){var m=(o&&o.method)||'GET';var t0=Date.now();return of.apply(this,arguments).then(function(r){" +
                    "var c=r.clone();var ct='';try{ct=(r.headers.get('content-type')||'')}catch(e){}" +
                    "if(ct.indexOf('json')>=0||ct.indexOf('text')>=0||ct.indexOf('javascript')>=0){c.text().then(function(b){push({k:'fetch',m:m,u:String(u),s:r.status,n:(b||'').length,b:cut(b),t:Date.now()-t0})}).catch(function(){push({k:'fetch',m:m,u:String(u),s:r.status,n:0,b:'',t:Date.now()-t0})})}" +
                    "else{push({k:'fetch',m:m,u:String(u),s:r.status,n:0,b:'',t:Date.now()-t0})}" +
                    "return r}).catch(function(e){push({k:'fetch',m:m,u:String(u),s:0,n:0,b:'ERR '+e,t:Date.now()-t0});throw e})}}" +
                    "var ox=window.XMLHttpRequest;" +
                    "if(ox){var X=function(){var x=new ox();var m='GET',u='';var os=x.open;x.open=function(mm,uu){m=mm;u=uu;return os.apply(x,arguments)};" +
                    "var ss=x.send;x.send=function(){var t0=Date.now();x.addEventListener('load',function(){try{push({k:'xhr',m:m,u:String(u),s:x.status,n:(x.responseText||'').length,b:cut(x.responseText),t:Date.now()-t0})}catch(e){}});return ss.apply(x,arguments)};return x};window.XMLHttpRequest=X}" +
                    "try{setTimeout(function(){var es=performance.getEntriesByType('resource')||[];for(var i=0;i<es.length;i++){var e=es[i];if(e.initiatorType==='img'||e.initiatorType==='script'||e.initiatorType==='link'||e.initiatorType==='css'||e.initiatorType==='xmlhttprequest'||e.initiatorType==='fetch'){push({k:'res',m:e.initiatorType,u:e.name,s:200,n:e.transferSize||0,b:'',t:Math.round(e.duration||0)})}}},1200)}catch(e){}" +
                    "return 'ok'})();";

    public static void install() {
        if (installed) {
            return;
        }
        installed = true;
        try {
            XposedBridge.hookAllMethods(WebView.class, "loadUrl", new XC_MethodHook() {
                protected void afterHookedMethod(MethodHookParam p) {
                    final Object o = p.thisObject;
                    if (!(o instanceof WebView) || p.args.length == 0) {
                        return;
                    }
                    String u = String.valueOf(p.args[0]);
                    add("load", "GET", u, 0, 0, "");
                    final WebView w = (WebView) o;
                    try {
                        Panel.H.postDelayed(new Runnable() {
                            public void run() {
                                try {
                                    w.evaluateJavascript(JS, null);
                                } catch (Throwable t) {
                                }
                            }
                        }, 1400);
                    } catch (Throwable t) {
                    }
                }
            });
        } catch (Throwable t) {
        }
    }

    public static void inject(WebView w) {
        try {
            w.evaluateJavascript(JS, null);
            Panel.toast("已注入记录脚本，刷新页面后更完整");
        } catch (Throwable t) {
            Panel.toast("注入失败");
        }
    }

    public static void pull(final WebView w) {
        try {
            w.evaluateJavascript("JSON.stringify(window.__tyxyNet||[])", new android.webkit.ValueCallback<String>() {
                public void onReceiveValue(String v) {
                    parse(v);
                }
            });
        } catch (Throwable t) {
            Panel.toast("拉取失败");
        }
    }


    public static void injectAny() {
        WebKit.Inst i = WebKit.pick(Panel.act());
        if (i == null) {
            Panel.toast("没有网页视图：先切到目标应用的网页界面");
            return;
        }
        WebKit.eval(i, JS, new WebKit.Val() {
            public void onValue(String v) {
                Panel.toast("已注入记录脚本，操作页面后再拉取");
            }
        });
    }

    public static void pullAny() {
        WebKit.Inst i = WebKit.pick(Panel.act());
        if (i == null) {
            Panel.toast("没有网页视图：先切到目标应用的网页界面");
            return;
        }
        WebKit.eval(i, "JSON.stringify(window.__tyxyNet||[])", new WebKit.Val() {
            public void onValue(String v) {
                parse(v);
            }
        });
    }

    static void parse(String raw) {
        if (raw == null || raw.length() < 3) {
            Panel.toast("页面里还没有记录，先注入再操作页面");
            return;
        }
        String s = raw;
        if (s.startsWith("\"") && s.endsWith("\"")) {
            s = s.substring(1, s.length() - 1).replace("\\\"", "\"").replace("\\\\", "\\");
        }
        int n = 0;
        try {
            JSONArray a = new JSONArray(s);
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                add(o.optString("k"), o.optString("m"), o.optString("u"), o.optInt("s"), o.optInt("n"), o.optString("b"));
                n++;
            }
        } catch (Throwable t) {
            Panel.toast("解析失败");
            return;
        }
        Panel.toast("拉到 " + n + " 条");
        Panel.render();
    }

    static void add(String k, String m, String u, int s, int n, String b) {
        String[] r = new String[]{k, m, u, String.valueOf(s), String.valueOf(n), b == null ? "" : b};
        synchronized (WEB) {
            WEB.add(r);
            if (WEB.size() > MAX) {
                WEB.remove(0);
            }
        }
    }

    public static void replay(WebView w, String method, String url) {
        if (w == null) {
            return;
        }
        String m = method == null || method.length() == 0 ? "GET" : method.toUpperCase();
        String code = "(function(){try{var o={method:'" + m.replace("'", "") + "',credentials:'include'};"
                + (m.equals("GET") || m.equals("HEAD") ? "" : "o.body='';")
                + "fetch('" + url.replace("'", "%27") + "',o).then(function(r){return r.text().then(function(t){window.__tyxyRp='状态 '+r.status+' 长度 '+t.length+'\\n'+t.slice(0,300);});}).catch(function(e){window.__tyxyRp='失败 '+e;});return 'ok';}catch(e){return 'err';}})()";
        w.evaluateJavascript(code, null);
    }

    public static void clear() {
        synchronized (WEB) {
            WEB.clear();
        }
    }

    public static ArrayList<String[]> snapshot() {
        ArrayList<String[]> l = new ArrayList<String[]>();
        synchronized (WEB) {
            for (int i = 0; i < WEB.size(); i++) {
                l.add(WEB.get(i));
            }
        }
        return l;
    }
}
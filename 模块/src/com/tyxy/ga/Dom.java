package com.tyxy.ga;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebView;

import java.util.ArrayList;

public class Dom {

    public static final String PICKER = "(function(){"
            + "if(window.__tyxyOn)return 'ok';window.__tyxyOn=1;"
            + "var box=document.createElement('div');"
            + "box.style.cssText='position:fixed;border:2px solid #00e5a0;background:rgba(0,229,160,.12);z-index:2147483647;pointer-events:none;display:none;box-sizing:border-box';"
            + "document.documentElement.appendChild(box);"
            + "function show(el){var r=el.getBoundingClientRect();box.style.display='block';box.style.left=r.left+'px';box.style.top=r.top+'px';box.style.width=r.width+'px';box.style.height=r.height+'px';}"
            + "document.addEventListener('mouseover',function(e){show(e.target);},true);"
            + "document.addEventListener('click',function(e){"
            + "e.preventDefault();e.stopPropagation();var t=e.target;"
            + "var ch=[];var n=t;while(n&&n.nodeType===1){ch.push(n);n=n.parentNode;}ch.reverse();"
            + "var idx=ch.length-1;"
            + "if(window.__tyxyLx&&Math.abs(e.clientX-window.__tyxyLx)<12&&Math.abs(e.clientY-window.__tyxyLy)<12&&window.__tyxyCh&&window.__tyxyCh.length===ch.length){idx=(window.__tyxyI+1)%ch.length;}"
            + "window.__tyxyLx=e.clientX;window.__tyxyLy=e.clientY;window.__tyxyCh=ch;window.__tyxyI=idx;"
            + "var el=ch[idx];var r=el.getBoundingClientRect();"
            + "window.__tyxySel=el;"
            + "window.__tyxyBak={style:el.getAttribute('style')||'',text:el.innerText||'',next:el.nextSibling};"
            + "window.__tyxyPick={tag:el.tagName.toLowerCase(),id:el.id||'',cls:(el.className&&el.className.toString)?el.className.toString():'',"
            + "text:(el.innerText||el.value||'').slice(0,80),x:Math.round(r.left),y:Math.round(r.top),w:Math.round(r.width),h:Math.round(r.height),kids:el.children.length,lv:(idx+1)+'/'+ch.length};"
            + "show(el);},true);return 'ok';})()";

    static final String LIST_JS = "(function(){var a=document.querySelectorAll('a,button,input[type=button],input[type=submit],[onclick],[role=button],.btn,.button');"
            + "window.__tyxyList=[];var out=[];"
            + "for(var i=0;i<a.length&&i<200;i++){var el=a[i];var r=el.getBoundingClientRect();"
            + "if(r.width<2||r.height<2)continue;window.__tyxyList.push(el);"
            + "var t=(el.innerText||el.value||el.getAttribute('aria-label')||el.tagName).replace(/\\s+/g,' ').slice(0,24);"
            + "out.push(t+' @'+Math.round(r.left)+','+Math.round(r.top));}"
            + "return JSON.stringify(out);})()";

    public static ArrayList<WebView> views(Activity a) {
        ArrayList<WebView> out = new ArrayList<WebView>();
        if (a == null) {
            return out;
        }
        try {
            collect(a.getWindow().getDecorView(), out, 0);
        } catch (Throwable t) {
        }
        return out;
    }

    static void collect(View v, ArrayList<WebView> out, int d) {
        if (v == null || d > 40 || out.size() > 8) {
            return;
        }
        if (v instanceof WebView) {
            out.add((WebView) v);
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                collect(g.getChildAt(i), out, d + 1);
            }
        }
    }

    public static void js(WebView w, String code) {
        if (w == null) {
            return;
        }
        try {
            w.evaluateJavascript(code, null);
        } catch (Throwable t) {
            Panel.log("网页注入失败 " + t);
        }
    }

    public static void pick(WebView w) {
        js(w, PICKER);
    }

    public static void read(final WebView w) {
        if (w == null) {
            return;
        }
        try {
            w.evaluateJavascript("JSON.stringify(window.__tyxyPick||{})", new android.webkit.ValueCallback<String>() {
                public void onReceiveValue(String v) {
                    Panel.domInfo = v == null ? "" : v;
                    Panel.domReport();
                }
            });
        } catch (Throwable t) {
        }
    }

    static String s(String v) {
        if (v == null) {
            return "";
        }
        return v.replace("\\", "\\\\").replace("'", "\\'").replace("\n", "\\n").replace("\r", "");
    }

    public static void remove(WebView w) {
        js(w, "(function(){var e=window.__tyxySel;if(!e||!e.parentNode)return '0';e.parentNode.removeChild(e);return '1';})()");
    }

    public static void setText(WebView w, String t) {
        js(w, "(function(){var e=window.__tyxySel;if(!e)return '0';e.innerText='" + s(t) + "';return '1';})()");
    }

    public static void addStyle(WebView w, String css) {
        js(w, "(function(){var e=window.__tyxySel;if(!e)return '0';e.style.cssText+=';" + s(css) + "';return '1';})()");
    }

    public static void move(WebView w, int dx, int dy) {
        js(w, "(function(){var e=window.__tyxySel;if(!e)return '0';e.style.transform='translate(" + dx + "px," + dy + "px)';return '1';})()");
    }

    public static void restore(WebView w) {
        js(w, "(function(){var e=window.__tyxySel;if(!e||!window.__tyxyBak)return '0';var b=window.__tyxyBak;"
                + "e.setAttribute('style',b.style);if(b.text)e.innerText=b.text;return '1';})()");
    }

    public static void list(WebView w) {
        if (w == null) {
            return;
        }
        try {
            w.evaluateJavascript(LIST_JS, new android.webkit.ValueCallback<String>() {
                public void onReceiveValue(String v) {
                    Panel.domList = v == null ? "" : v;
                    Panel.domReport();
                }
            });
        } catch (Throwable t) {
        }
    }

    public static void click(WebView w, int i) {
        js(w, "(function(){if(!window.__tyxyList||!window.__tyxyList[" + i + "])return '0';window.__tyxyList[" + i + "].click();return '1';})()");
    }

    public static String pretty(String json) {
        if (json == null || json.length() < 4) {
            return "还没选中网页元素";
        }
        String t = json;
        if (t.startsWith("\"") && t.endsWith("\"")) {
            t = t.substring(1, t.length() - 1);
        }
        t = t.replace("\\\"", "\"").replace("\\\\", "\\");
        return t;
    }
}
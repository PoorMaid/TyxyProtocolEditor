package com.tyxy.ga;

public class Hooks {

    public static final String[][] P = {
            {"去掉所有 Toast 提示", "android.widget.Toast#show#block", "拦截弹提示，不改变逻辑"},
            {"WebView 允许读本地文件", "android.webkit.WebSettings#setAllowFileAccess#log", "先看它被设成什么，再决定改"},
            {"看哪个 WebViewClient 在管跳转", "android.webkit.WebViewClient#shouldOverrideUrlLoading#log", "先看清返回值再决定，别直接 ret=true 否则可能整页打不开"},
            {"对话调试：谁在弹框", "android.app.Dialog#show#log", "记下每次弹框的类名，方便下一步定位"},
            {"调试：所有 sleep", "java.lang.Thread#sleep#log", "看它在哪儿卡住，配合变速判断"},
            {"调试：所有随机数", "java.util.Random#nextInt#log", "抽卡、掉落走这里的话能看到参数"},
            {"随机数固定成 1", "java.util.Random#nextInt#ret=1", "谨慎：所有 nextInt 都变 1，可能让界面错乱"},
            {"关掉调试检测", "android.os.Debug#isDebuggerConnected#ret=false", "有的应用用它判断是否被调试"},
            {"调试：音量写入", "android.media.AudioManager#setStreamVolume#log", "看它在什么时候改音量"},
            {"调试：加载了哪个网址", "android.webkit.WebView#loadUrl#log", "网页套壳应用最有用的一条"},
            {"屏蔽 console 噪音", "android.webkit.ConsoleMessage#messageLevel#ret=0", "只压日志等级，不改页面"},
            {"调试：剪贴板读取", "android.content.ClipboardManager#getPrimaryClip#log", "看谁在读你的剪贴板"}
    };

    public static String line(int i) {
        return P[i][1];
    }
}
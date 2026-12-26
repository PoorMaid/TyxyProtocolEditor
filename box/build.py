import os
import re, shutil, subprocess, zipfile, re

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
PROJ = os.path.join(ROOT, "box")
SHARE = os.path.join(ROOT, "共享")
AJ = os.environ.get("ANDROID_JAR") or (os.path.join(ROOT, "build/android.jar") if os.path.exists(os.path.join(ROOT, "build/android.jar")) else "/home/user/sdk/plat34/android-34/android.jar")
TOOLS = os.path.join(ROOT, "build/tools")
T = os.path.join(TOOLS, "bt/android-9")
ECJ = os.path.join(TOOLS, "ecj.jar")
APKTOOL = os.path.join(TOOLS, "apktool.jar")
KS = os.path.join(ROOT, "hz/ks.jks")

BASE = os.path.join(SHARE, "base64.apk")
OUT = "蜥蜴免root修改器-v3.91.apk"


def sh(cmd):
    r = subprocess.run(cmd, shell=True, capture_output=True, text=True)
    if r.returncode != 0:
        print(r.stdout[-4000:])
        print(r.stderr[-4000:])
        raise SystemExit("FAIL: " + cmd)
    return r.stdout


def main():
    wd = os.path.join(PROJ, "build")
    if os.path.exists(wd):
        shutil.rmtree(wd)
    os.makedirs(wd)
    dec = os.path.join(wd, "bb")
    sh(f'java -jar {APKTOOL} d -f -o {dec} {BASE}')

    xr = os.path.join(dec, "smali_classes2/top/niunaijun/blackboxa/data/XpRepository.smali")
    if os.path.exists(xr):
        t = open(xr, encoding="utf-8").read()
        key = "invoke-virtual {v0}, Ltop/niunaijun/blackbox/BlackBoxCore;->getInstalledXPModules()Ljava/util/List;\n\n    move-result-object v0"
        if key in t and "com/tyxy/box/Flt" not in t:
            t = t.replace(key, key + "\n\n    invoke-static {v0}, Lcom/tyxy/box/Flt;->xp(Ljava/util/List;)Ljava/util/List;\n\n    move-result-object v0", 1)
            open(xr, "w", encoding="utf-8").write(t)

    at = os.path.join(dec, "smali_classes2/top/niunaijun/blackbox/app/BActivityThread.smali")
    if os.path.exists(at):
        t = open(at, encoding="utf-8").read()
        anchor = "invoke-virtual {v3}, Ltop/niunaijun/blackbox/fake/frameworks/BXposedManager;->getInstalledModules()Ljava/util/List;\n\n    move-result-object v3"
        if anchor in t and "com/tyxy/box/Flt;->xpScope" not in t:
            t = t.replace(".method public loadXposed(Landroid/content/Context;)V\n    .locals 6",
                          ".method public loadXposed(Landroid/content/Context;)V\n    .locals 7", 1)
            t = t.replace(anchor, anchor + "\n\n    invoke-static {}, Ltop/niunaijun/blackbox/app/BActivityThread;->getUserId()I\n\n    move-result v6\n\n    invoke-static {v3, v0, v6}, Lcom/tyxy/box/Flt;->xpScope(Ljava/util/List;Ljava/lang/String;I)Ljava/util/List;\n\n    move-result-object v3", 1)
            open(at, "w", encoding="utf-8").write(t)
            print("patched BActivityThread scope")

    man = os.path.join(dec, "AndroidManifest.xml")
    s = open(man, encoding="utf-8").read()
    old = '''        <activity android:launchMode="singleTop" android:name="top.niunaijun.blackboxa.view.main.WelcomeActivity" android:theme="@style/WelcomeTheme">
            <intent-filter>
                <action android:name="android.intent.action.MAIN"/>
                <category android:name="android.intent.category.LAUNCHER"/>
            </intent-filter>
        </activity>'''
    new = '''        <activity android:launchMode="singleTop" android:name="top.niunaijun.blackboxa.view.main.WelcomeActivity" android:theme="@style/WelcomeTheme"/>
        <activity android:name="com.tyxy.box.MapPick" android:exported="false" android:label="选择位置" android:theme="@android:style/Theme.NoTitleBar"/>
        <activity android:name="com.tyxy.box.Box" android:exported="true" android:launchMode="singleTop" android:label="蜥蜴免root修改器" android:configChanges="orientation|screenSize|keyboardHidden|navigation" android:theme="@style/Theme.BlackBox">
            <intent-filter>
                <action android:name="android.intent.action.MAIN"/>
                <category android:name="android.intent.category.LAUNCHER"/>
            </intent-filter>
        </activity>'''
    assert old in s
    s = s.replace(old, new, 1)
    if "com.tyxy.box.KRes" not in s:
        s = s.replace('<activity android:name="com.tyxy.box.Box"',
                      '<receiver android:name="com.tyxy.box.KRes" android:exported="false"/>\n        <receiver android:name="com.tyxy.box.BootRcv" android:exported="true">\n            <intent-filter>\n                <action android:name="android.intent.action.BOOT_COMPLETED"/>\n                <action android:name="android.intent.action.QUICKBOOT_POWERON"/>\n            </intent-filter>\n        </receiver>\n        <service android:name="com.tyxy.box.Ball" android:exported="false"/>\n        <service android:name="com.tyxy.box.Guard" android:exported="false"/>\n        <provider android:name="com.tyxy.box.ApkProv" android:authorities="com.tyxy.box.apk" android:exported="false" android:grantUriPermissions="true"/>\n        <activity android:name="com.tyxy.box.Box"', 1)
    s = s.replace('<manifest xmlns:android="http://schemas.android.com/apk/res/android" android:compileSdkVersion="29"',
                  '<manifest xmlns:android="http://schemas.android.com/apk/res/android" android:versionCode="154" android:versionName="3.91" android:compileSdkVersion="29"', 1)
    if "REQUEST_IGNORE_BATTERY_OPTIMIZATIONS" not in s:
        s = s.replace('<uses-permission android:name="android.permission.QUERY_ALL_PACKAGES"/>',
                      '<uses-permission android:name="android.permission.QUERY_ALL_PACKAGES"/>\n'
                      '    <uses-permission android:name="android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS"/>\n'
                      '    <uses-permission android:name="android.permission.ACCESS_FINE_LOCATION"/>\n'
                      '    <uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION"/>', 1)
    if "android.permission.READ_EXTERNAL_STORAGE" not in s:
        s = s.replace('<uses-permission android:name="android.permission.QUERY_ALL_PACKAGES"/>',
                      '<uses-permission android:name="android.permission.QUERY_ALL_PACKAGES"/>\n'
                      '    <uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE"/>\n'
                      '    <uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE"/>\n'
                      '    <uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES"/>\n'
                      '    <uses-permission android:name="com.tyxy.box32.CMD"/>\n'
                      '    <uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW"/>\n'
                      '    <uses-permission android:name="android.permission.FOREGROUND_SERVICE"/>\n'
                      '    <uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED"/>', 1)
    for pn in ["android.permission.FOREGROUND_SERVICE", "android.permission.POST_NOTIFICATIONS",
               "android.permission.FOREGROUND_SERVICE_DATA_SYNC"]:
        if pn not in s:
            s = s.replace('<uses-permission android:name="android.permission.QUERY_ALL_PACKAGES"/>',
                          '<uses-permission android:name="android.permission.QUERY_ALL_PACKAGES"/>\n'
                          '    <uses-permission android:name="' + pn + '"/>', 1)
    s = s.replace('<service android:name="com.tyxy.box.Guard" android:exported="false"/>',
                  '<service android:name="com.tyxy.box.Guard" android:exported="false" android:foregroundServiceType="dataSync"/>', 1)
    s = s.replace('<service android:name="com.tyxy.box.Ball" android:exported="false"/>',
                  '<service android:name="com.tyxy.box.Ball" android:exported="false" android:foregroundServiceType="dataSync"/>', 1)
    s = s.replace('<application ', '<application android:requestLegacyExternalStorage="true" ', 1)
    if "com.tyxy.box32.CMD" not in s:
        s = s.replace('<uses-permission android:name="android.permission.QUERY_ALL_PACKAGES"/>',
                      '<uses-permission android:name="android.permission.QUERY_ALL_PACKAGES"/>\n'
                      '    <uses-permission android:name="com.tyxy.box32.CMD"/>', 1)
    if "com.tyxy.box.PWD" not in s:
        s = s.replace('<uses-permission android:name="android.permission.QUERY_ALL_PACKAGES"/>',
                      '<permission android:name="com.tyxy.box.PWD" android:protectionLevel="signature"/>\n'
                      '    <uses-permission android:name="com.tyxy.box.PWD"/>\n'
                      '    <uses-permission android:name="android.permission.QUERY_ALL_PACKAGES"/>', 1)
    if "com.tyxy.box.PwdProv" not in s:
        s = s.replace('<provider android:name="com.tyxy.box.ApkProv"',
                      '<provider android:name="com.tyxy.box.PwdProv" android:authorities="com.tyxy.box.pwd" android:exported="true" android:permission="com.tyxy.box.PWD"/>\n        <provider android:name="com.tyxy.box.ApkProv"', 1)
    open(man, "w", encoding="utf-8").write(s)

    st = os.path.join(dec, "res/values/strings.xml")
    t = open(st, encoding="utf-8").read()
    t = re.sub(r'<string name="app_name">.*?</string>', '<string name="app_name">蜥蜴免root修改器</string>', t)
    open(st, "w", encoding="utf-8").write(t)

    ym = os.path.join(dec, "apktool.yml")
    y = open(ym, encoding="utf-8").read()
    y = y.replace("versionCode: 12", "versionCode: 63").replace("versionName: 2.1.0", "versionName: 1.0")
    open(ym, "w", encoding="utf-8").write(y)

    ico = os.path.join(PROJ, "icon")
    for d in ["ldpi", "mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"]:
        src = os.path.join(ico, "ic_%s.png" % d)
        dst = os.path.join(dec, "res/mipmap-%s" % d)
        if os.path.isdir(dst) and os.path.exists(src):
            for n in ["ic_launcher.png", "ic_launcher_round.png", "ic_launcher_beta.png", "ic_launcher_round_beta.png"]:
                if os.path.exists(os.path.join(dst, n)):
                    shutil.copy(src, os.path.join(dst, n))

    def newest(prefix):
        best = None
        bestv = None
        for d in [ROOT, os.path.join(ROOT, "共享"),
                  os.path.join(ROOT, "..", "01-应用"), os.path.join(ROOT, "..", "..", "01-应用")]:
            if not os.path.isdir(d):
                continue
            for n in sorted(os.listdir(d)):
                if not (n.startswith(prefix) and n.endswith(".apk")):
                    continue
                m = re.search(r"-v(\d+)\.(\d+)(?:\.(\d+))?\.apk$", n)
                if not m:
                    continue
                v = tuple(int(x) if x else 0 for x in m.groups())
                if bestv is None or v > bestv:
                    bestv = v
                    best = os.path.join(d, n)
        if best is None:
            raise SystemExit("找不到 " + prefix + "*.apk（放在源码根目录 / 共享 / 01-应用 均可）")
        print("  内嵌 " + os.path.basename(best))
        return best

    for n, src in (("fz.apk", newest("田园蜥蜴辅助-v")),
                   ("fx.apk", newest("田园蜥蜴触控特效-v")),
                   ("tr.apk", newest("田园蜥蜴翻译模块-v")),
                   ("kernel32.apk", newest("田园蜥蜴容器32内核-v"))):
        shutil.copy(src, os.path.join(dec, "assets", n))

    cls = os.path.join(wd, "cls")
    sh(f'java -jar {ECJ} -source 1.8 -target 1.8 -cp {AJ} -nowarn -d {cls} $(find {PROJ}/src -name "*.java")')
    dex = os.path.join(wd, "classes3.dex")
    sh(f'{T}/dx --dex --min-sdk-version=21 --output={dex} {cls}')

    raw = os.path.join(wd, "raw.apk")
    sh(f'java -jar {APKTOOL} b -f {dec} -o {raw}')
    full = os.path.join(wd, "full.apk")
    shutil.copy(raw, full)
    z = zipfile.ZipFile(full, "a")
    z.write(dex, "classes3.dex")
    z.close()
    al = os.path.join(wd, "al.apk")
    subprocess.run(f'{T}/zipalign -f -p 4 {full} {al}', shell=True)
    out = os.path.join(wd, OUT)
    sh(f'{T}/apksigner sign --ks {KS} --ks-pass pass:123456 --ks-key-alias k --key-pass pass:123456'
       f' --v1-signing-enabled true --v2-signing-enabled true --out {out} {al}')
    dst = os.path.join(ROOT, OUT)
    shutil.copy(out, dst)
    print("container", os.path.getsize(dst), "bytes ->", dst)


main()
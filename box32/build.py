import os, shutil, subprocess, zipfile, re

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
PROJ = os.path.join(ROOT, "box32")
SHARE = os.path.join(ROOT, "共享")
AJ = os.environ.get("ANDROID_JAR") or (os.path.join(ROOT, "build/android.jar") if os.path.exists(os.path.join(ROOT, "build/android.jar")) else "/home/user/sdk/plat34/android-34/android.jar")
TOOLS = os.path.join(ROOT, "build/tools")
T = os.path.join(TOOLS, "bt/android-9")
ECJ = os.path.join(TOOLS, "ecj.jar")
APKTOOL = os.path.join(TOOLS, "apktool.jar")
KS = os.path.join(ROOT, "hz/ks.jks")

BASE = os.path.join(SHARE, "base32.apk")
OUT = "田园蜥蜴容器32内核-v2.49.apk"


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
            v = (int(m.group(1)), int(m.group(2)), int(m.group(3) or 0))
            if bestv is None or v > bestv:
                bestv = v
                best = os.path.join(d, n)
    return best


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

    man = os.path.join(dec, "AndroidManifest.xml")
    s = open(man, encoding="utf-8").read()
    old = '''        <activity android:launchMode="singleTop" android:name="top.niunaijun.blackboxa.view.main.WelcomeActivity" android:theme="@style/WelcomeTheme">
            <intent-filter>
                <action android:name="android.intent.action.MAIN"/>
                <category android:name="android.intent.category.LAUNCHER"/>
            </intent-filter>
        </activity>'''
    new = '''        <activity android:launchMode="singleTop" android:name="top.niunaijun.blackboxa.view.main.WelcomeActivity" android:theme="@style/WelcomeTheme"/>
        <provider android:name="com.tyxy.box32.K32Pro" android:authorities="com.tyxy.box32.prov" android:exported="true" android:permission="com.tyxy.box32.CMD"/>
        <activity android:name="com.tyxy.box32.K32" android:exported="true" android:label="蜥蜴32位容器" android:configChanges="orientation|screenSize|keyboardHidden|navigation" android:theme="@style/Theme.BlackBox" android:excludeFromRecents="false">
            <intent-filter>
                <action android:name="android.intent.action.MAIN"/>
                <category android:name="android.intent.category.LAUNCHER"/>
            </intent-filter>
        </activity>'''
    assert old in s
    s = s.replace(old, new, 1)
    s = s.replace('<manifest xmlns:android="http://schemas.android.com/apk/res/android" android:compileSdkVersion="29"',
                  '<manifest xmlns:android="http://schemas.android.com/apk/res/android" android:versionCode="102" android:versionName="2.49" android:compileSdkVersion="29"', 1)
    if "android.permission.READ_EXTERNAL_STORAGE" not in s:
        s = s.replace('<uses-permission android:name="android.permission.QUERY_ALL_PACKAGES"/>',
                      '<uses-permission android:name="android.permission.QUERY_ALL_PACKAGES"/>\n'
                      '    <uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE"/>\n'
                      '    <uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE"/>\n'
                      '    <uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES"/>', 1)
    if "com.tyxy.box.PWD" not in s:
        s = s.replace('<uses-permission android:name="android.permission.QUERY_ALL_PACKAGES"/>',
                      '<uses-permission android:name="android.permission.QUERY_ALL_PACKAGES"/>\n'
                      '    <uses-permission android:name="com.tyxy.box.PWD"/>', 1)
    for pn in ["android.permission.FOREGROUND_SERVICE", "android.permission.POST_NOTIFICATIONS",
               "android.permission.FOREGROUND_SERVICE_DATA_SYNC"]:
        if pn not in s:
            s = s.replace('<uses-permission android:name="android.permission.QUERY_ALL_PACKAGES"/>',
                          '<uses-permission android:name="android.permission.QUERY_ALL_PACKAGES"/>\n'
                          '    <uses-permission android:name="' + pn + '"/>', 1)
    if "com.tyxy.box32.Guard32" not in s:
        s = s.replace('<provider android:name="com.tyxy.box32.K32Pro"',
                      '<service android:name="com.tyxy.box32.Guard32" android:exported="false" android:foregroundServiceType="dataSync"/>\n        <provider android:name="com.tyxy.box32.K32Pro"', 1)
    if '<permission android:name="com.tyxy.box32.CMD"' not in s:
        s = s.replace('<application ', '<permission android:name="com.tyxy.box32.CMD" android:protectionLevel="signature"/>\n    <application ', 1)
    s = s.replace('<application ', '<application android:requestLegacyExternalStorage="true" ', 1)
    open(man, "w", encoding="utf-8").write(s)

    st = os.path.join(dec, "res/values/strings.xml")
    t = open(st, encoding="utf-8").read()
    t = re.sub(r'<string name="app_name">.*?</string>', '<string name="app_name">蜥蜴32位容器</string>', t)
    open(st, "w", encoding="utf-8").write(t)

    ym = os.path.join(dec, "apktool.yml")
    y = open(ym, encoding="utf-8").read()
    y = y.replace("versionCode: 12", "versionCode: 48").replace("versionName: 2.1.0", "versionName: 1.0")
    open(ym, "w", encoding="utf-8").write(y)

    ico = os.path.join(PROJ, "icon")
    for d in ["ldpi", "mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"]:
        src = os.path.join(ico, "ic_%s.png" % d)
        dst = os.path.join(dec, "res/mipmap-%s" % d)
        if os.path.isdir(dst) and os.path.exists(src):
            for n in ["ic_launcher.png", "ic_launcher_round.png", "ic_launcher_beta.png", "ic_launcher_round_beta.png"]:
                if os.path.exists(os.path.join(dst, n)):
                    shutil.copy(src, os.path.join(dst, n))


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
    for a, prefix in (("fz.apk", "田园蜥蜴辅助-v"), ("fx.apk", "田园蜥蜴触控特效-v"), ("tr.apk", "田园蜥蜴翻译模块-v")):
        pick = newest(prefix)
        if pick is None:
            raise SystemExit("找不到模块 apk: " + prefix + "（放在源码根目录或 共享/ 下）")
        print("  内嵌", os.path.basename(pick))
        z.write(pick, "assets/" + a)
    z.close()
    al = os.path.join(wd, "al.apk")
    subprocess.run(f'{T}/zipalign -f -p 4 {full} {al}', shell=True)
    out = os.path.join(wd, OUT)
    sh(f'{T}/apksigner sign --ks {KS} --ks-pass pass:123456 --ks-key-alias k --key-pass pass:123456'
       f' --v1-signing-enabled true --v2-signing-enabled true --out {out} {al}')
    dst = os.path.join(ROOT, OUT)
    shutil.copy(out, dst)
    print("kernel32", os.path.getsize(dst), "bytes ->", dst)


main()
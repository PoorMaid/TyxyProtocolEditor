import os, shutil, subprocess, zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
PROJ = os.path.join(ROOT, "fx")
AJ = os.environ.get("ANDROID_JAR") or (os.path.join(ROOT, "build/android.jar") if os.path.exists(os.path.join(ROOT, "build/android.jar")) else "/home/user/sdk/plat34/android-34/android.jar")
T = os.path.join(ROOT, "build/tools/bt/android-9")
ECJ = os.path.join(ROOT, "build/tools/ecj.jar")
KS = os.path.join(ROOT, "hz/ks.jks")
STUB = os.path.join(ROOT, "mod/stub")

PKG = "com.tyxy.fx"
LABEL = "田园蜥蜴触控特效"
VER = "1.8"
VC = "9"
OUT = "田园蜥蜴触控特效-v1.8.apk"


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
    root = os.path.join(wd, "tree")
    for d in os.listdir(os.path.join(PROJ, "res")):
        p = os.path.join(PROJ, "res", d)
        if os.path.isdir(p):
            shutil.copytree(p, os.path.join(root, "res", d), dirs_exist_ok=True)
    os.makedirs(os.path.join(root, "res", "values"), exist_ok=True)
    open(os.path.join(root, "res/values/strings.xml"), "w", encoding="utf-8").write(
        '<?xml version="1.0" encoding="utf-8"?>\n<resources>\n    <string name="app_name">%s</string>\n</resources>\n' % LABEL)
    os.makedirs(os.path.join(root, "assets"))
    open(os.path.join(root, "assets/xposed_init"), "w", encoding="utf-8").write(PKG + ".Main\n")
    desc = "田园蜥蜴触控特效：容器内给触摸加涟漪与拖尾，自带走动设置页"
    man = f'''<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="{PKG}"
    android:versionCode="{VC}"
    android:versionName="{VER}">
    <uses-sdk android:minSdkVersion="21" android:targetSdkVersion="28" />
    <uses-permission android:name="android.permission.VIBRATE" />
    <uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" />
    <uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" />
    <application android:label="{LABEL}" android:icon="@mipmap/ic_launcher" android:allowBackup="false">
        <meta-data android:name="xposedmodule" android:value="true" />
        <meta-data android:name="xposeddescription" android:value="{desc}" />
        <meta-data android:name="xposedminversion" android:value="82" />
        <activity android:name="com.tyxy.fx.SettingsActivity" android:exported="true" android:label="{LABEL}设置">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
'''
    open(os.path.join(root, "AndroidManifest.xml"), "w", encoding="utf-8").write(man)
    stubout = os.path.join(wd, "stubout")
    cls = os.path.join(wd, "cls")
    sh(f'java -jar {ECJ} -source 1.8 -target 1.8 -cp {AJ} -nowarn -d {stubout} $(find {STUB} -name "*.java")')
    sh(f'java -jar {ECJ} -source 1.8 -target 1.8 -cp {AJ}:{stubout} -nowarn -d {cls} $(find {PROJ}/src -name "*.java")')
    dex = os.path.join(wd, "classes.dex")
    sh(f'{T}/dx --dex --min-sdk-version=21 --output={dex} {cls}')
    raw = os.path.join(wd, "raw.apk")
    sh(f'{T}/aapt package -f -M {root}/AndroidManifest.xml -S {root}/res -A {root}/assets -I {AJ} -F {raw}')
    full = os.path.join(wd, "full.apk")
    shutil.copy(raw, full)
    z = zipfile.ZipFile(full, "a")
    z.write(dex, "classes.dex")
    z.close()
    al = os.path.join(wd, "al.apk")
    subprocess.run(f'{T}/zipalign -f -p 4 {full} {al}', shell=True)
    out = os.path.join(wd, OUT)
    sh(f'{T}/apksigner sign --ks {KS} --ks-pass pass:123456 --ks-key-alias k --key-pass pass:123456'
       f' --v1-signing-enabled true --v2-signing-enabled true --out {out} {al}')
    dst = os.path.join(ROOT, OUT)
    shutil.copy(out, dst)
    print(LABEL, VER, os.path.getsize(dst), "bytes ->", dst)


main()
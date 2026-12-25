#!/bin/sh
set -e
ROOT=$(cd "$(dirname "$0")" && pwd)
VER=${VER:-12.65}
NAME="田园蜥蜴辅助-v$VER.apk"

if [ -n "$ANDBASE" ]; then
  BASE=$ANDBASE
elif [ -d "$ROOT/../buildenv" ]; then
  BASE=$(cd "$ROOT/../buildenv" && pwd)
elif [ -d "$ROOT/buildenv" ]; then
  BASE=$(cd "$ROOT/buildenv" && pwd)
else
  BASE=""
fi

if [ -z "$BASE" ] || [ ! -d "$BASE/bt/android-9" ]; then
  echo "缺少工具链：把 android-9（aapt2/d8/zipalign/apksigner/aapt）、android-11/android.jar、ecj.jar 放成"
  echo "  <项目>/../buildenv/bt/android-9  和  <项目>/../buildenv/pf/android-11/android.jar"
  echo "或者设环境变量 ANDBASE 指向这个目录再跑。"
  exit 2
fi

BT=$BASE/bt/android-9
AJ=$BASE/pf/android-11/android.jar
ECJ=$BASE/ecj.jar
OUT=$ROOT/build

for f in "$BT/aapt2" "$BT/d8" "$BT/zipalign" "$BT/apksigner" "$BT/aapt" "$AJ" "$ECJ"; do
  if [ ! -e "$f" ]; then
    echo "工具缺失：$f"
    exit 2
  fi
done

NDK=${ANDROID_NDK:-}
if [ -z "$NDK" ]; then
  for c in "$ROOT/../android-ndk-r25c" "$ROOT/../android-ndk" "$HOME/android-ndk-r25c"; do
    if [ -d "$c" ]; then NDK=$c; break; fi
  done
fi
NM=""
if [ -n "$NDK" ] && [ -x "$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-nm" ]; then
  NM=$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-nm
fi

rm -rf "$OUT" "$ROOT/cls"
mkdir -p "$OUT" "$ROOT/cls"

"$BT/aapt2" compile --dir "$ROOT/res" -o "$OUT/res.zip"
"$BT/aapt2" link -o "$OUT/raw.apk" -I "$AJ" --manifest "$ROOT/AndroidManifest.xml" -R "$OUT/res.zip" --auto-add-overlay

python3 - "$ROOT/assist.js" "$ROOT/src/com/tyxy/ga/Js.java" <<'PY2'
import json, sys
src, dst = sys.argv[1], sys.argv[2]
js = open(src, encoding="utf-8").read()
open(dst, "w", encoding="utf-8").write(
    "package com.tyxy.ga;\n\npublic class Js {\n    public static final String BOOT = "
    + json.dumps(js, ensure_ascii=False) + ";\n}\n")
PY2

CP="$AJ"
for j in "$ROOT"/libs/*.jar; do
  if [ -f "$j" ]; then CP="$CP:$j"; fi
done

python3 - "$VER" "$ROOT/src/com/tyxy/ga/Build.java" <<'PYB'
import sys
ver, out = sys.argv[1], sys.argv[2]
open(out, "w", encoding="utf-8").write(
    "package com.tyxy.ga;\n\npublic class Build {\n    public static final String VER = \"" + ver + "\";\n}\n")
PYB

java -jar "$ECJ" -source 1.8 -target 1.8 -cp "$CP" -nowarn -d "$ROOT/cls" \
  "$ROOT"/src/com/tyxy/ga/*.java \
  "$ROOT"/stubs/de/robv/android/xposed/*.java \
  "$ROOT"/stubs/de/robv/android/xposed/callbacks/*.java

python3 - "$ROOT/cls" "$OUT/cls.jar" <<'PY'
import os, sys, zipfile
src, dst = sys.argv[1], sys.argv[2]
with zipfile.ZipFile(dst, "w", zipfile.ZIP_DEFLATED) as z:
    for root, dirs, files in os.walk(src):
        for f in files:
            p = os.path.join(root, f)
            rel = os.path.relpath(p, src)
            if rel.startswith("de" + os.sep + "robv"):
                continue
            z.write(p, rel)
PY

mkdir -p "$OUT/dex"
LIBJ=""
for j in "$ROOT"/libs/*.jar; do
  if [ -f "$j" ]; then LIBJ="$LIBJ $j"; fi
done
"$BT/d8" --lib "$AJ" --min-api 23 --output "$OUT/dex" "$OUT/cls.jar" $LIBJ

mkdir -p "$OUT/stage/assets"
cp "$OUT/dex/classes.dex" "$OUT/stage/classes.dex"
cp "$ROOT/ks.p12" "$OUT/stage/assets/ga.p12"
cp -r "$ROOT/assets/." "$OUT/stage/assets/"
if [ -f "$ROOT/jniLibs/arm64-v8a/libtyxy.so" ]; then
  mkdir -p "$OUT/stage/lib/arm64-v8a"
  cp "$ROOT/jniLibs/arm64-v8a/libtyxy.so" "$OUT/stage/lib/arm64-v8a/"
fi
if [ -f "$ROOT/jniLibs/armeabi-v7a/libtyxy.so" ]; then
  mkdir -p "$OUT/stage/lib/armeabi-v7a"
  cp "$ROOT/jniLibs/armeabi-v7a/libtyxy.so" "$OUT/stage/lib/armeabi-v7a/"
fi
cp "$OUT/raw.apk" "$OUT/step.apk"
(cd "$OUT/stage" && zip -q -r "$OUT/step.apk" classes.dex assets $( [ -d lib ] && echo lib ))

"$BT/zipalign" -f -p 4 "$OUT/step.apk" "$OUT/aligned.apk"

if [ ! -f "$ROOT/ks.p12" ]; then
  keytool -genkeypair -keystore "$ROOT/ks.p12" -storetype PKCS12 -alias ga \
    -storepass gapass -keypass gapass -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=xy, OU=TYXY, O=TYXY, L=GD, ST=GD, C=CN" >/dev/null 2>&1
fi

"$BT/apksigner" sign --ks "$ROOT/ks.p12" --ks-pass pass:gapass --key-pass pass:gapass \
  --ks-key-alias ga --min-sdk-version 23 --out "$OUT/$NAME" "$OUT/aligned.apk"

if [ -f "$ROOT/jniLibs/arm64-v8a/libtyxy.so" ]; then
  if [ -n "$NM" ]; then
    python3 - "$ROOT/src/com/tyxy/ga/Native.java" "$ROOT/jniLibs/arm64-v8a/libtyxy.so" "$NM" <<'PYEOF'
import re, subprocess, sys
src, so, nm = sys.argv[1], sys.argv[2], sys.argv[3]
decl = re.findall(r'static native\s+[\w\[\]]+\s+(\w+)\s*\(', open(src, encoding='utf-8').read())
out = subprocess.run([nm, '-D', '--defined-only', so], capture_output=True, text=True).stdout
missing = [d for d in decl if ('Java_com_tyxy_ga_Native_' + d) not in out]
if missing:
    print('JNI_MISSING ' + ','.join(missing))
    sys.exit(3)
print('JNI_OK %d exports (llvm-nm)' % len(decl))
PYEOF
  else
    python3 - "$ROOT/src/com/tyxy/ga/Native.java" "$ROOT/jniLibs/arm64-v8a/libtyxy.so" <<'PYEOF'
import re, struct, sys
src, so = sys.argv[1], sys.argv[2]
decl = re.findall(r'static native\s+[\w\[\]]+\s+(\w+)\s*\(', open(src, encoding='utf-8').read())
d = open(so, 'rb').read()
if d[:4] != b'\x7fELF' or d[4] != 2:
    print('JNI_MISSING 不是 ELF64 的 .so')
    sys.exit(3)
shoff = struct.unpack_from('<Q', d, 0x28)[0]
shentsize = struct.unpack_from('<H', d, 0x3a)[0]
shnum = struct.unpack_from('<H', d, 0x3c)[0]
secs = []
for i in range(shnum):
    off = shoff + i * shentsize
    f = struct.unpack_from('<IIQQQQIIQQ', d, off)
    secs.append(f)
syms = []
for f in secs:
    typ, offset, size, link, entsize = f[1], f[4], f[5], f[6], f[9]
    if typ != 11:
        continue
    stroff = secs[link][4]
    step = entsize or 24
    for i in range(size // step):
        o = offset + i * step
        st_name, st_info, st_other, st_shndx = struct.unpack_from('<IBBH', d, o)
        if st_shndx == 0:
            continue
        p = stroff + st_name
        e = d.index(b'\x00', p)
        syms.append(d[p:e].decode('utf-8', 'replace'))
missing = [x for x in decl if ('Java_com_tyxy_ga_Native_' + x) not in syms]
if missing:
    print('JNI_MISSING ' + ','.join(missing))
    sys.exit(3)
print('JNI_OK %d exports (内置 ELF 解析，无 NDK 也能对账)' % len(decl))
PYEOF
  fi
else
  echo "JNI_SKIP 没有 jniLibs/arm64-v8a/libtyxy.so，打出来的是纯 Java 版"
fi

echo BUILD_OK
"$BT/apksigner" verify --min-sdk-version 23 "$OUT/$NAME" && echo SIGN_OK
"$BT/aapt" dump badging "$OUT/$NAME" | head -6
ls -l "$OUT/$NAME"
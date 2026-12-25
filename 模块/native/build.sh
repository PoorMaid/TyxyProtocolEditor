#!/bin/sh
set -e
HERE=$(cd "$(dirname "$0")" && pwd)
ROOT=$(cd "$HERE/.." && pwd)
NDK=${ANDROID_NDK:-}
if [ -z "$NDK" ]; then
  for c in "$ROOT/../android-ndk-r25c" "$ROOT/../android-ndk" "$HOME/android-ndk-r25c" "$HOME/ndk/android-ndk-r26d" "$HOME/ndk/android-ndk-r25c" "/opt/android-ndk"; do
    if [ -d "$c" ]; then NDK=$c; break; fi
  done
fi
if [ -z "$NDK" ] || [ ! -x "$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin/clang" ]; then
  echo "没找到 NDK：设 ANDROID_NDK 指向 ndk 目录（含 toolchains/llvm）再跑"
  exit 2
fi
CLANG=$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin/clang
SYS=$NDK/toolchains/llvm/prebuilt/linux-x86_64/sysroot
mkdir -p "$ROOT/jniLibs/arm64-v8a"
"$CLANG" --target=aarch64-linux-android21 -nostdlib -shared -fPIC -O2 \
  -I"$SYS/usr/include" -I"$SYS/usr/include/aarch64-linux-android" \
  -o "$ROOT/jniLibs/arm64-v8a/libtyxy.so" "$HERE/tyxy.c" \
  -Wl,-soname,libtyxy.so -Wl,--build-id=none
ls -l "$ROOT/jniLibs/arm64-v8a/libtyxy.so"
file "$ROOT/jniLibs/arm64-v8a/libtyxy.so" 2>/dev/null || true

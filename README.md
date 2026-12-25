# 田园协议修改器

一个免 root 的安卓应用：自带 XP 框架环境容器，装进来就能给别的应用开模块作用域，不用刷机、不用 Magisk。容器里是真正的 Xposed 环境，不是模拟；修改模块随主程序内置，装一个 APK 就有完整的「容器 + 模块」闭环。

主程序是 64 位宿主（`top.niunaijun.blackboxa64`），32 位应用那一侧是另一个宿主（`top.niunaijun.blackboxa32`）。同一个项目、两个宿主，因为一个 APK 只能是一种位数的进程。

## 这个项目里有什么

| 组成 | 版本 | 是什么 |
| --- | --- | --- |
| 主程序（64 位宿主） | 3.63 (126) | 全部界面与功能：应用列表、作用域、设置、模块管理 |
| 32 位内核（独立宿主） | 2.44 (97) | 跑 32 位应用的那一半，桌面有独立图标，也能被主程序远程管理 |
| 内置修改模块 | 12.64 (154) | Xposed 模块，内嵌在两个宿主里，主程序「内置模块」页可一键刷新进容器 |
| 触控特效 | 1.8 (9) | 内嵌资源模块 |
| 翻译模块 | 2.4 | 内嵌资源模块（另有独立项目 TyxyModule） |

主程序、32 位内核、修改模块是同一个项目的三个部件；翻译模块、触控特效、打包器、翻译注入器是各自独立的小项目，仓库见文末。

## 本版 v12.57

### 一、官网地址改正

主程序、32 内核、修改模块三处「关于」的官网地址统一改正，三个包都重新编译，旧地址在 dex 里已无残留。修改模块的关于页新增「官方网站」「联系邮箱」两行，可直接点开；设备上没有对应应用时复制到剪贴板并提示。

### 二、悬浮球：切走不撤球、旧球点不开

根因是球走了系统悬浮窗（`TYPE_APPLICATION_OVERLAY`），不跟随 Activity 生命周期：每个被注入过的进程各留一个球，进程一被冻结就成了点不动的僵尸。

改法：

1. 默认挂到当前 Activity 的窗口上，跟页面一起出现、一起消失；只有全屏游戏、SurfaceView 遮挡这类挂不住的场景才回退系统窗；
2. 注入层加 `onStop` / `onDestroy` 监听，宿主不可见或销毁即刻撤球，回到应用 `onResume` 重建，位置保持；
3. 球在时每 3 秒心跳核对宿主是否存活、是否在前台，系统窗模式下发现前台已不是宿主就直接收起；
4. 点球前先验活，宿主不存在就先撤掉废球，再按当前页面重建。

结果：同一时刻屏幕上只有一个球，且一定属于你正在看的那个应用。

### 三、版本联动

模块升到 12.55，两个宿主重新内嵌并核对一致；容器内「立即刷新」会把 12.55 覆盖到所有空间；32 内核 2.20、主程序 3.36 同步递增，装完顶部横幅提示更新 32 内核。

## 仓库结构与云端构建

```
box/        主程序（64 位宿主）源码、图标、build.py
box32/      32 位内核源码、图标、build.py
fx/         触控特效模块源码与 build.py
模块/       修改模块（辅助）源码存档，本轮用共享目录内的预构建包内嵌
共享/       构建底座 base64/base32、当前内嵌的辅助/特效/翻译/32 内核 apk
hz/         主程序与 32 内核签名 ks.jks
mod/stub/   Xposed API 桩，编译特效/模块时引用
build/tools/ 自带构建工具链（ecj、apktool、dx/aapt/aapt2/zipalign/apksigner）
build/android.jar  编译用 android.jar
.github/workflows/build.yml  云端构建并自动发布 Release
```

云端流水线：推送 `v*` 标签或在 Actions 手动触发 `build-release`，runner 依次构建触控特效 → 32 位内核 → 主容器（64 位），产物与 SHA256SUMS 一并上传到本次 Release。主容器是体积最大的那个 64 位 APK。

## 下载

[Releases](https://github.com/PoorMaid/TyxyProtocolEditor/releases) 里体积最大的 APK 即主程序（64 位）；同目录另有 32 位内核、触控特效、内嵌模块与 `SHA256SUMS.txt`。

## 装机顺序

1. 覆盖安装 `01-应用/蜥蜴免root修改器-v3.36.apk`；
2. 进主程序点顶部横幅，把 32 内核更到 2.20；
3. 设置 → 内置模块 → 「立即刷新」，把模块更到 12.55；三张卡都该在，「容器内实装」不该出现「未装」；
4. 随便开一个勾了作用域的应用，切出去再切回来：球跟着走，且只有一个。

## 独立项目

- [TyxyKernel32](https://github.com/PoorMaid/TyxyKernel32)：32 位内核容器，源码与 APK 同版发布
- [TyxyModule](https://github.com/PoorMaid/TyxyModule)：翻译模块（联网 2.4 / 离线 2.6）
- [TyxyTranslator](https://github.com/PoorMaid/TyxyTranslator)：翻译注入器
- [TyxyPackerXP](https://github.com/PoorMaid/TyxyPackerXP)：打包器 XP
- [TyxyPacker](https://github.com/PoorMaid/TyxyPacker)：打包器

## 说明

个人自用工具，容器内核基于 BlackBox 二次开发，仅在自己的设备上给自己的应用使用。源码随包分发，保证每一版的 APK 与源码严格对应；APK 与源码不重复进 git。

# 田园蜥蜴 整合包

免 root 的安卓容器套件：一个 64 位主容器 + 一个 32 位内核容器，配套辅助模块、触控特效、翻译模块。每个版本发布一个整合 zip，装完即用。

## 版本 v12.57

| 组件 | 版本 | 说明 |
| --- | --- | --- |
| 蜥蜴免root修改器（主容器） | 3.36 (99) | 64 位宿主，全部界面与功能 |
| 田园蜥蜴容器32内核 | 2.20 (73) | 32 位宿主，`top.niunaijun.blackboxa32` |
| 田园蜥蜴辅助 | 12.55 (145) | Xposed 模块，内嵌在两个容器里 |
| 田园蜥蜴触控特效 | 1.4 | 内嵌资源 |
| 田园蜥蜴翻译模块 | 2.4 原版 | 内嵌资源 |

本轮更新见 [文档/总-本轮更新-v12.57.md](文档/总-本轮更新-v12.57.md)，重点是把注入式悬浮球改成跟随宿主窗口、切走立即撤球，解决多球残留与「点了没反应」。

## 下载

在 [Releases](https://github.com/PoorMaid/TyxyLizard/releases) 里取最新一版的 `田园蜥蜴整合包-v12.57.zip`，同目录附 `SHA256SUMS.txt` 供校验。

包内结构：

```
田园蜥蜴-v12.57/
  01-应用/   5 个 APK（主容器、32 内核、辅助、触控特效、翻译模块）
  02-源码/   容器 / 容器32位 / 模块 / 特效 源码与 build.py，构建底座与签名
  03-文档/   本轮更新、功能说明与使用教程、签名与校验、交接说明
```

## 升级顺序

1. 覆盖安装 `01-应用/蜥蜴免root修改器-v3.36.apk`；
2. 进主容器点顶部横幅，把 32 容器更到 2.20；
3. 设置 → 内置模块 → 「立即刷新」，把辅助模块更到 12.55；
4. 任选一个已勾作用域的应用，切出去再切回来验证：悬浮球跟着走，且只此一个。

## 仓库内容

- `文档/`：各版更新说明、功能说明与使用教程、签名与校验信息、给接手者的架构交接文档。
- APK 与源码不重复进 git，统一放在每个 Release 的整合 zip 里，源码随包分发，保证某一版的 APK 与源码严格对应。

## 相关仓库

- [TyxyKernel32](https://github.com/PoorMaid/TyxyKernel32)：32 内核容器独立仓库，源码与 APK 同版发布。
- [TyxyModule](https://github.com/PoorMaid/TyxyModule)：翻译模块（联网 2.4 / 离线 2.6）。
- [TyxyTranslator](https://github.com/PoorMaid/TyxyTranslator)：翻译注入器。
- [TyxyPackerXP](https://github.com/PoorMaid/TyxyPackerXP)：打包器 XP。
- [TyxyPacker](https://github.com/PoorMaid/TyxyPacker)：打包器。

## 说明

本项目为个人自用工具，涉及的容器内核基于 BlackBox 二次开发。仅在自己的设备与自己的应用上使用。

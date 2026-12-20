# 交接：蜥蜴免root修改器（v3.36 / 32 容器 v2.20 / 模块 v12.55）

## 0.-5 本轮（v3.36 / 2.20 / 12.55）

1. **官网域名纠正**：`SITE` 由 `nobody.bbroot.com` 改为 `nobady.bbroot.com`（`Box.java` / `Set32.java`），并新增到辅助模块 `Home.pageAbout()`；三包重新编译，dex 内无旧串。
2. **辅助模块关于页**：`Home` 新增 `SITE`/`MAIL` 常量与 `openUrl()`/`openMail()`（`FLAG_ACTIVITY_NEW_TASK`），关于页在包名前加两行可点入口，失败复制到剪贴板。
3. **僵尸球修复（`Ball.java`）**：
   - `preferOverlay()` 收紧为「仅 `sysmode=sys` 或 `Mode.isFull()` 用系统窗」，其余一律 deco；
   - `hook()` 末尾新增 `onStop` / `onDestroy` 监听（`leave` 回调），宿主不可见或销毁即 `hide()`；
   - `keep()` 心跳加宿主校验：`host.get()==null || isFinishing()` 直接撤，overlay 模式前台非宿主也撤；
   - `tap()` 点球前验活，宿主已死则 `hide()` + 按当前页重建。
4. 模块 12.54 → 12.55（vc 145）；32 容器 2.19 → 2.20（vc 73）；主容器 3.35 → 3.36（vc 99）。

## 0.-4 本轮（v3.35 / 2.19）

1. **闪退根因**：`refreshAll()` 收尾 `localCache = null` 后异步扫描线程 `localCache.addAll(b)` 撞空 → NPE（用户诊断包 `Box.java:2655`）。修：`startLocalScan()` 开头补建列表、两处 `addAll` 判空、收尾改为 `new ArrayList + localScanning=false`。
2. **刷新漏翻译模块**：64 `refreshAll()` 资源表补 `tr.apk`（含用户空间覆盖、版本滞后重试、`trDone` 戳、开关复位）；32 `refreshAll()` 模块表补 `tr.apk`。
3. **32 顶部模块条**只有 fz/fx → `modsStrip()` 改三张（辅助/特效/翻译），图标取 `mods[i][3]`，未装提示去点立即刷新。
4. **内置模块隐藏不一致**：`isBuiltin()` 只认 ga/fx，翻译模块漏在主空间列表出现。已加 `com.tyxy.tmod`，三处过滤统一；32 `refresh()` 也过滤三个模块本体。
5. **32 三态横幅**：未装/版本低/已最新分文案分色，`updateBanner32()` 不再在未装时 GONE（以前等于没入口）。
6. **进入 32 容器按钮**：设置 → 32 位容器 新增独立行（未装→安装、已装→进入）；`open32()` 失败自动转安装。
7. **反馈包**：`exportSupport()` 版本读真实包版本、zip 条目改 `module-logs/`（中文名乱码）、成功记 `lastSupport`；新增 `shareSupport()`（ACTION_SEND + 反射 `disableDeathOnFileUriExposure`），入口弹窗「发给作者 / 知道了」。
8. **关于页找作者**：64 `SITE`/`MAIL` + `openUrl`/`openMail`/`copyStr`；32 `Set32` p==8 同款两行。
9. **版本串真实化**：`log("---- 启动 v…")`、`exportSupport` 的 `2.5`、`verName()` 兜底 `2.6` 全部改读 `PackageInfo`。
10. **32 更多菜单**：加「打开 64 位修改器」、`modState()` 显示模块版本与三个注入开关、新增 `mvOf()`。
11. **卸载标记**：`com.tyxy.tmod` 以前误写 `fxDone`，改按模块分别写 `fzDone/fxDone/trDone`。
12. `modPage()` 顶部加「容器内实装：辅助/特效/翻译」一行（`modVCName()`）；`backBar()` 返回按钮宽度改自适应。

## 0.-3 本轮（v3.34 / 2.18）

1. `mix()` 参数顺序笔误（`mix(CARD2, 白, 0.07)` = 93% 白）导致返回按钮白底白字。全部改成强调色底 + `onAcc()`/`onColor(AC)` 字，共三处（`backBar`、`modPage`、32 `Set32`）。
2. `pageHead()` 里 `backBar` 提到标题之前；`modPage` 的返回也移到标题之前。
3. `modPage` 记 `settingsPage=9`，`renderSettings()` 加 case 9，刷新后停在原页。
4. 32 `K32.render()` 加搜索框（`q32`，超 3 个应用才出现，图标按原索引取）。
5. 32 `bootMods()` 记录安装失败原因到 `instErr`，`modState()` 显示「上次安装异常」。

## 0.-2 上一轮（v3.33 / 2.17）

1. `K32Pro.mods` 返回 `ga,fx,tr` 三段（原来只有两段，64 弹窗看不到翻译状态）。
2. 32 `K32.appInfo(pkg,label)` 新方法，替换菜单里「应用信息」落到兜底分支显示「只有 32 位 so 才装得进来」的老 bug。
3. 64 `modPage()` 增加「翻译模块作用域」入口 → `moduleScopePick("com.tyxy.tmod")`。
4. 32 `modState()` 增加翻译模块行；`modOn()` 扩到三项并认 `trOn` extra。

## 0.-1 上一轮（v3.32 / 2.16 / 12.53）

1. 模块 `WebKit` 注入自愈：`Inst` 加 `seen`/`probeAt`，`tick()` 每 3.5 秒探活 `typeof window.__tyxyBox`，探不到立即强制重装；URL 一变直接清零重装。这是「换站/刷新后必须重启」的根因修复。
2. 64 `appMenu()` 加「重新启动」`restartApp()`，菜单分支改为按文字匹配（`pick`），不再依赖序号。
3. 32 `K32.menu()` 同样加「重新启动」并按文字匹配；`bootMods()` 加入 `tr.apk`。
4. 每模块独立自动勾：`autoOn(pkg)/setAutoOn(pkg,on)`，键 `autoScope` + `autoScope_<模块包名>`，64 `autoScopeScan` 与 32 `Set32.autoScan` 都按模块过滤。
5. 设置首页第 1 项改「基本设置」，第 2 项「内置模块」→ `modPage()`；`modPage` 双入口（从设置进就回设置）。
6. `refreshAll()` 收尾全量重检：`updateBanner32()` + `renderSettings()` + 清本机缓存重扫 + `refresh()`。
7. 面板视觉：`backBar()` 改 118×40dp 有框按钮；`Panel` 玻璃化（22dp 圆角、把手条、强调色圆点、底部胶囊、`DIM`/`LINE` 替代两处硬编码深色）；`WebBox` 玻璃底 `.34` → `.92/.80` 渐变 + 文字阴影 + 页签提亮。
8. `dlg()` 按钮字色 `mix(ac,黑,.86)` → `onAcc()`，绿底绿字根除。


## 0.0 最新一轮（v3.30 / 2.14 / 模块 12.51 / 特效 1.4）

模块侧：
1. **翻译按源码对齐**：真实总开关是 `on=`（上一版写的 `run=` 是错的）。`Tr.get()` 走 `live()` 按源码优先级找第一个存在的文件：`Android/data/com.tyxy.tmod/files/hz_set.conf` → `Download/田园蜥蜴翻译/hz_set.conf` → `Download/TYXY/hz_set.conf` → 内部 `files/`；`Tr.set()` 对所有目标逐个写并保留其它行。新增 `Tr.flag/setFlag`（web/cv/skip/log）、`Tr.appLang/setAppLang`（`p=包名|语言`，lang 空则删行）、`Tr.delP`、`Tr.status` 输出全键。
2. **MCP 新增 15 个方法**：`ui.tab`、`lock.status/lock.set/lock.off`、`box.cfg/box.set/box.theme/box.launch/box.info`、`mod.list/mod.open`、`scope.xp/scope.xpSet/scope.xpAll`、`diag.full`。全部落 1 级（`levelOf` 里新增一条前缀分支）。方法总数 211 → 226。
3. **新增 `Sc.java`**：模块侧对 `LizardBox/set.txt` 的读写 + `lkHash(pw,kind)`（与容器 `Lock.hash` 同一 salt `tyxy.box.lock.<kind>|<pw>` 的 SHA-256），密码与容器同源。
4. **`Scope` 增加共享作用域写入**：`xpDump/xpState/xpAll/xpSet/xpAllPkgs`。`xpSet` 的逻辑是——当前为 `*`/未设且要关某个应用时，先枚举已装应用展开成明确列表再剔除该应用；结果为空写 `none`。格式与容器完全一致（`模块包名=pkg@uid,...`）。
5. **`Runner` 指令集 6 → 18 条**：新增 `sleep/toast/key/scroll/find/waitfind/open/call/set/use`。`call 方法名 {json}` 走 `Api.call`，等于脚本能调全部 226 个方法；`find/waitfind` 走 `Able.click`（`Able.find` 返回的是描述串，不能当布尔用，这是本轮踩过的坑）；`open` 走 `Apps.open` 返回 JSONObject。
6. **主题对比度**：四套主题重配；新增 `Theme.lum/ratio/onAcc/onColor`，`onColor(bg)` 比较白字与 `#06231B` 深字取大者（实测 5.28–9.98）。`Panel` 11 处 `0xFF06231B` → `Theme.onAcc()`，17 处硬编码浅色 → `SUB`/`TXT`。
7. **help**：新增 `box` 板块（`lock`/`box`/`mod` 都路由到它），`help pack` 增加 20 条 `guide`（脚本集编写完整教程），`help box` 增加 `how` 9 条；`index().flow` 加 3 条。

32 容器侧：
1. **新增 `Set32.java`（约 1000 行）**：`Dialog` 全屏承载，8 个分类页 —— 基本设置 / 软件功能 / 外观设置 / 内置模块 / 模块作用域 / 数据与备份 / 诊断与日志 / 关于；每页 `head()` +「‹ 返回」回首页，首页返回关弹窗。样式复用 64 的 `mix/round/grad` 口径，`onColor()` 自动取字色。
2. **作用域页**：`readScope/putScope` 直接读写 `LizardBox/xp_scope.txt`（与 64、与模块同一份），`addOne` 在 `*` 状态下先展开为全部已装应用再剔除；`scopeAll` 用 `none`/`*` 两态。
3. **`K32` 改动**：`onCreate` 先 `Share.load()`，再 `theme()`（主题优先读 `Share.ac/ac2`），`build()` 之后 `Share.watch()`；`theme()` 的底色口径与 64 对齐（BG 5% / CARD 11% / SUB 56% / TXT 14%）；`refreshAll(Button)` 加 null 判空（Set32 会传 null）；底栏「更多」改成「设置」→ `new Set32(this).show()`；新增 `applyTheme/applyShare/writeFxFromShare/verName`；`chip()` 文字色改 `onColor(AC)`。
4. **内置模块页**：三模块开关（`Bb.moduleSet`）、重装（`refreshAll`）、打开模块设置页（`Bb.launch`）。
5. **诊断页**：应用数、三模块开关、翻译状态、两个文件在不在、密码设没设；`重载共享配置` 直接 `Share.load() + applyShare()`。

主容器侧：
1. `onCreate` 先 `Share.load()`，`ac/ac2` 优先取 Share（不一致时回写 sp），`themeColors()` 之后 `shareWatch()`。
2. `shareWatch()` → `onShareChanged()`：主题变了就重算并刷设置页；`lk_p/lk_w` 变了就回写 sp 并 `Bb32.setPwd`；每次都 `readScope()` 把文件读回 sp（`sc_*`），避免 32 位写文件后被 64 位覆盖。
3. `applyTheme()` 末尾双写 `Share.ac/ac2`。
4. `Lock`：`hasPwd/check` 在 sp 为空时回退读 `Share.lk_p`；`putPwd/putWipe/off/offWipe` 都同步写 Share。

## 0.0.1 上一轮（v3.29 / 2.13 / 模块 12.50 / 特效 1.4）

模块侧：
1. `WebApi.exec()` 拆成 `execOnce` + `revive`：命中「还没注入数据台」或「旧版脚本」时，自己在主线程把全部 WebView 重注入一次，等 1.5s 再执行第二次；仍失败才回报，并附 `web.views` 计数与下一步建议。注入口径从此不再依赖用户点按钮或刷新页面。
2. 新增 `cap.find {"q":"..."}`：一句话反查能力，命中板块与方法（名称/描述模糊 + `SYN` 中英同义词表），最多 24 条。
3. 新增 `tr.status / tr.on / tr.off / tr.lang / tr.text / tr.ocr`：读写翻译模块真实配置 `Download/田园蜥蜴翻译/hz_set.conf`（`run=`、`default=`）；`Tr.text` 三引擎回退，全失败抛异常；`Tr.ocr` = `Ocr.read` + `Ocr.pickText` + 翻译。
4. 新增 `ui.state`（面板开没开、tab、主题、动画、线程/内存档位、WebView 计数）与 `ui.panel`（open/close/toggle + tab 切页，`Panel.H.post` 回主线程渲染）。
5. 数据台对比度重做：`BG rgba(7,11,15,.975)`、`SUB #C3D5E2`、说明 `#ADC2D0`、标签 `#CFE0EB`、计数 `#BACDDB`、关闭行 `#C6D8E4`、小字 10px→11px、卡片底 `.075/.06`；注入脚本版本号 `7.6`→`7.7`（旧版会被自动替换）。
6. help 新增 `ui`、`tr` 板块，`next` 指向 `cap.find`。

容器侧（Box.java，约 9.8k 行）：
1. 顶部「安全退出」（红棕渐变，权重 .78）在「立即刷新」右侧，`quitAsk()` → `quitAsk2()` → `quitAll()` 两级确认。
2. 设置改为 `int settingsPage`（0 首页 / 1..7 分类）+ `goSet(int)`，`renderSettings()` 按页分发到 `settingsBasic/settingsFeature/settingsLook/settingsBeauty/settingsData/settingsDiag/settingsAbout`；原块内所有 `renderSettings()` 调用自动停留在当前分类页，这是降低改动风险的关键。辅助 `backBar/pageHead`。
3. 主界面内置模块改一行入口 → `modPage()`（三张 `moduleCard` + 作用域 + 重装 + `autoScope` 开关）。
4. 作用域统一读写：`inScope/scopeSetAll/scopeToggle/scopePage/scopeAllText`，语义 `"*"`|空=全开、`"none"`=全关、其余=列表；`moduleScopePick` 修掉「全不选存成 `*`」的 bug。
5. `autoScopeScan()` 接线：`renderContainer()` 开头节流调用，后台 `scopeEntries()` 枚举全部空间；首跑只建基线（写 `autoDone`），之后只补新出现的应用，且跳过 `"*"`（已含）与 `"none"`（尊重关闭）。
6. `renderLocal()` 改渐进：`localCache` 空表 + `startLocalScan()` 后台扫描，每 24 个 `h.post` 追加（`appendScanBatch`），`localTip` 实时计数；空列表时只留「改用文件导入」。
7. `openPage(String,boolean withBack)` 重载，`baobeiPage()` 传 `false`，该页只剩「跳过 / 继续使用」。
8. 翻译：`trConf()`=`/sdcard/Download/田园蜥蜴翻译/hz_set.conf`，`trConfGet/trConfSet/setTransl/translPage`；`assetOf(pkg)` 统一三模块资产映射；`boot()` 按 `translOn` 装/停 `tr.apk`。
9. `bootFx()` 下发 `ms/pow/trail`；`themeColors()` 重做层次（BG 5% / CARD 11% / CARD2 13% / SUB 56% 混白 / TXT 14% / acl 50%），`round()` 半径 ≥10 自动加 1px `0x1CFFFFFF` 描边。

## 0.0.2 更早（v3.26 / 2.10 / 模块 12.47）

1. **`assetVC` 加内存缓存**（`static HashMap AVC`）：原来每次 `onResume` 都把 8.6MB 资产复制到 cache 再读版本号，纯 IO 浪费。assets 在一次进程生命周期内不变，缓存安全。
2. **冷启动也查版本**：`startUp()` 里 `h.postDelayed(autoCheck, 1600)`，装完模块直接打开容器就能刷到最新，不用切后台再回来。
3. **自动补装**：`refreshAll()` 重装后核对 `Bb.moduleVC`，滞后就自动再装，最多 3 次（间隔 900ms），把原来「再点一次立即刷新」的手工步骤消掉。仍滞后才提示重启一次容器（容器管理器缓存包信息的边界）。
4. `K32.refreshAll` 同样加自动补装（每个模块最多 3 次）。
5. 内嵌更新：主容器 3.26 内嵌模块 12.47 / 特效 1.3 / 32 容器 2.10；32 容器 2.10 内嵌模块 12.47 / 特效 1.3，已逐字节比对。

## 0.1 上一轮（v3.24 / 2.8）改了什么

1. **自动检测新模块**：`Box.autoCheck()` 在 `onResume` 后 900ms 比对 `assets/fz.apk`、`assets/fx.apk` 的 versionCode 与 `files/` 里已缓存版本，发现更新就自动 `refreshAll()`，状态栏写「发现新模块 v135，自动刷新中」。用户装完新模块只要回到容器界面就生效，不用点按钮、不用退容器。`K32.autoCheck()` 同逻辑（32 容器）。
2. 内嵌更新：主容器 3.24 内嵌模块 12.45 / 特效 1.3 / 32 容器 2.8；32 容器 2.8 内嵌模块 12.45 / 特效 1.3。已逐字节比对一致。
3. 手动「立即刷新」按钮保留，与自动刷新走同一套 `refreshAll()`。

## 0. 上一轮（v3.23）改了什么

1. **容器顶部新增「立即刷新」**（`Box.refreshAll()`）：停所有应用 → `forceAsset` 强制覆盖 `fz.apk`/`fx.apk`/`kernel32.apk` → 重装模块 → 覆盖每个用户空间 → 清 `fzVC`/`fzDone`/`fxVC`/`fxDone`。目的是让用户更新模块后不用退出容器。
2. **旧包根因去掉**：`installModuleToPhone` / `reinstallModule` 以前 `if (!f.exists()) copyAsset(...)`，现在统一走 `forceAsset`。
3. `Bb.java` 新增通用反射调用器 `ask/fire`（按方法名 + 参数个数匹配，自动转 int/long/boolean/String），以及 `killAll()` / `killPkg()` / `unmodule()` / `moduleVC()`。这样不同版本的 BlackBox 底座都能命中，不会因为签名差异失败。
4. `reinstallModule` 不再 `Bb.uninstall(pkg,0)`（那会清掉模块自己的 SharedPreferences），改为先 `unmodule` 再装。
5. 32 容器（v2.7）同步：`assetApk()` 由「不存在才复制」改为按 versionCode 覆盖，顶部也加了「立即刷新」（`K32.refreshAll`）。

**构建顺序不能反**：先 `box32`，再 `box`。主容器第 160 行用 `newest("田园蜥蜴容器32内核-v")` 挑最高版本打进 `assets/kernel32.apk`，先建主容器会内嵌旧内核（本轮就踩了一次，重建解决）。

## 1. 这是什么

基于 BlackBox 2.1.0 基底（包名 `top.niunaijun.blackboxa64`）反编译后注入自制 UI 的免 root 安卓容器 / 多开 App。内置两个用户提供的 Xposed 模块：辅助 `com.tyxy.ga` v12.47、触控特效 `com.tyxy.fx` v1.3。

铁律：**模块 apk 一字节不动，只改容器侧**。

32 位应用由另一个宿主 `top.niunaijun.blackboxa32`（label「蜥蜴32位容器」）执行，它有自己的桌面图标，也可以被主应用远程管理。

## 2. 目录与构建

```
02-源码/
  box/        src/com/tyxy/box/*.java  主应用全部界面与逻辑（Box.java 约 7500 行，几乎是全部 UI）
              build.py                 反编译 base64.apk → 注入 Manifest/strings/apktool.yml/图标 → 编 src → dx → 打包签名
              icon/                    各密度图标
  box32/      src/com/tyxy/box32/{K32,K32Pro,Bb,Vfs}.java  32 容器界面 / 对外 provider / 反射桥 / 配置写入
              build.py                 同上，基底 base32.apk；额外把两个模块 apk 打进 assets
  fx/         特效模块源码（已有成品，一般不用改）
  mod/stub/   Xposed 编译桩
  共享/       base64.apk（只含 arm64 so）、base32.apk（只含 armeabi-v7a so）
  build/      android.jar + tools（apktool.jar、ecj.jar、bt/android-9 的 aapt/dx/zipalign/apksigner/dexdump）
  hz/ks.jks   签名
  build-all.sh
```

顺序：`box32` → `fx` → `box`。**主应用会读取源码根目录下的 `田园蜥蜴容器32内核-vX.Y.apk` 打进 assets**，所以必须先出 32 容器，否则主应用里的 32 内核是旧的（这是历史上反复踩的坑）。

脚本用 `ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))` 定位根目录，靠包内工具链构建，不需联网；`ANDROID_JAR` 环境变量可覆盖 android.jar 路径。

## 3. 32 / 64 的边界（别再试图绕过）

- 一个 APK 只能是一种位数进程；宿主位数决定能 fork 的 guest 位数。所以 32 与 64 必须是两个宿主，无 root 做不到同一个 App 内同时跑。
- 两个宿主是不同 uid，私有目录互不可读。数据只能「搬家」：32 侧 `K32Pro.backup` 出 zip，64 侧 restore，反之亦然。
- 跨进程管理用 `ContentProvider.call`：authority `com.tyxy.box32.prov`，权限 `com.tyxy.box32.CMD`（signature，必须声明在 `<manifest>` 下、`<application>` 之外，否则 provider 调用会被拒，表现为「32 容器版本太旧」这类误报）。
- 主应用侧客户端是 `Bb32.java`；32 侧服务端是 `K32Pro.java`。方法：ping / list / installed / install / uninstall / launch / stop / stopall / wipe / size / backup / restore / mods。

## 4. BlackBox API（已从 smali 核对）

`top.niunaijun.blackbox.BlackBoxCore`：clearPackage、stopPackage、deleteUser、createUser、getInstalledPackages(int,int)、getInstalledApplications(int,int)、installPackageAsUser(File,int)、uninstallPackageAsUser(String,int)、installXPModule(File)、setModuleEnable(String,boolean)、isModuleEnable(String)、setXPEnable(boolean)、isXPEnable、getInstalledXPModules、isXposedModule(File)、getUsers、isInstalled(String,int)、launchApk(String,int)、getPackageManager。

- 没有 setHideRoot / setHideXposed / setDaemonEnable 的公开方法，走反射 `app.AppManager.getMBlackBoxLoader()` 的 `access$setMHideRoot$p` 等。
- 没有应用冻结 / 禁用能力，所以别做。
- 虚拟定位走 `core.system.location.BLocationManagerService`：`get()` → `setLocation(int,String,BLocation)` → `save()`，配置落 `blackbox/system/fake-location.conf`（Parcel 格式：globalConfig.writeToParcel → int users → 每用户 writeInt(uid)+writeMap(HashMap<String,BLocationConfig>)）。`Loc.java` 两条路都实现了。

## 5. 关键路径

- 虚拟根：`/data/data/<宿主>/blackbox`；用户目录 `blackbox/data/user/<uid>`；包数据 `blackbox/data/user/<uid>/<pkg>`
- 外置虚拟根：`getExternalFilesDir("blackbox")/storage/emulated/<uid>/`
- 图标缓存：`cache/ico/<pkg 点换下划线>.png`；地图瓦片：`cache/map/`
- 备份：`LizardBox/backup/...`（64）、`LizardBox/backup32/...`（32）；清单 `LizardBox/container_list.txt`；日志 `/sdcard/LizardBox/log.txt` + `filesDir/log.txt`
- 模块作用域：`files/xp_scope.txt`（兜底 `/sdcard/LizardBox/xp_scope.txt`），每行 `模块包名=guestPkg@uid,...`
- 触屏配置 `tyxy_fx.pack`：`touch=0|1 / fx=1..4 / hue=0-360 / vib=0|1 / press=0|1 / scope=all 或 pkg@uid,...`，由 `Vfs.pack` 写到每个空间的外置虚拟根 + virtual 目录 + 外部目录 + filesDir + 真实 /sdcard

## 6. pref 键（SharedPreferences "box"）

`ac/ac2` 主题、`fz`/`fx` 模块总开关、`fxLevel`/`fxHue`/`fxVib`/`fxPress`/`fxScope` 特效、`fav`、`recent`、`sn<uid>`/`c<uid>` 空间名与色、`anim`、`dense`、`uiFx`、`ball`/`bsize`/`bx`/`by`、`guideDone`、`cleanExit`、`safetyInit`、`notice`、`splashOn`、`baobei`、`fzVC`/`fzDone`、`fxmVC`/`fxmDone`、`sc_<模块包名>` 每个模块的作用域、`lastInstall`、`b32`（`[pkg|label]`）、`bk32_<pkg>`、`loc`（`pkg|uid|lat,lng|0|1`）、`locOld`、`locAll`。

## 7. 历史坑（都真实发生过）

1. 版本不更新：`kernelFile()` 曾只要文件存在就复用，assets 换了也不覆盖 → 现在按 assets 真实字节数比对重写，并显示读出来的真实版本。
2. 32 provider 调不通被误判「版本太旧」：`<permission>` 写进了 `<application>` 里 → 必须放 manifest 层。
3. 32 侧列表永远空：只试了 `getInstalledPackages(int)`，真实签名是 `(int,int)`，四级兜底才对。
4. 内置模块多开 / 导出报「找不到这个包」：模块 apk 在 `files/fz.apk`，而代码走私有包路径 → 统一 `apkFor(pkg)`。
5. 模块开关关不掉：只 skip 安装不等于停注入 → 必须 `setModuleEnable(false)`，且**不能**清 `sc_*` 与 `xp_scope.txt`，否则用户设好的作用域会被刷没。
6. 特效总开关关不掉：只 return 不写配置，旧 pack 还在 → 关闭时写 `touch=0`，其余字段与 scope 原样保留。
7. 32 位传包失败 `getPackageArchiveInfo error`：跨 uid 读不到对方私有目录 → 复制到自己的 files + `content://com.tyxy.box.apk/...` + 临时授权。
8. 自定义方法别叫 `setTheme(int)`（与 Activity 继承方法冲突）。
9. dex 里中文是 MUTF-8，`strings` 搜不到；验证用 `dexdump -d | grep 方法名`。APK 字节数常因 zipalign padding 不变，判断是否真变要比 `classes3.dex` 的 md5。
10. `box32/build` 删除偶发 "Directory not empty"：`chmod -R u+w` 后删或重试。

## 8. 已知限制（不要承诺做不到的）

- 真 root 能力：读 `/proc/self/mem`、memfd 匿名加载、抹 maps、伪装权限 —— 都做不到，不要摆假开关（历史上摆过，被要求删掉）。
- 32 容器里的辅助模块只有 Java 部分可用，native 读内存需要真 root。
- 虚拟定位改完要重启目标应用才生效（配置在进程启动时读）。
- 32 与 64 的数据不共享，只能备份/恢复搬家。

## 9. 版本史（要点）

v1.5 模块只装一份 → v1.8 修容器显示 0 应用、特效不生效 → v1.9 UI 重写（三页 + 底部导航 + 悬浮球）→ v2.0 悬浮球 → v2.1 特效独立页 → v2.2 自启/缓存/日志/崩溃兜底 → v2.3 应用档案/批量/容量 → v2.4 升级中心/日志页/自检/帮助 → v2.5 32 内核安装 -999 修复/数据备份 → v2.6 辅助 v12.1 + 内置模块区 → v2.7 设置页真开关 + 诊断 → v2.8 32 权限传包 + 本机页搜索修 + 公益首屏 → v2.9 内置模块可卸载 + 32 区块 → v3.0 32 容器 provider 全量管理 + 设置十段 → v3.1 内核覆盖修复 + 模块进 32 + 导入页融合 → v3.2 虚拟定位（地图选点/搜索/定位/拖动）→ v3.3 模块总开关真生效且不丢作用域 + 删假开关 → v3.4 退出并清理 + 32 模块状态 → v3.5 32 容器恢复桌面图标 + 内置模块卡片带图标 + 32/64 列表与卸载同步 + 版本误报修复。

## 10. 交付前自检

```
unzip -p 主应用.apk assets/kernel32.apk | md5sum   # == 32 容器 apk 的 md5
aapt dump badging 主应用.apk | head -1
aapt dump badging 32容器.apk | head -1
apksigner verify 主应用.apk && apksigner verify 32容器.apk
unzip -t 交付.zip
```

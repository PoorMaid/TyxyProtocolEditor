# 交接：蜥蜴免root修改器（v3.50 / 32 容器 v2.34 / 模块 v12.64 / 特效 v1.8）

## 0.-19 本轮（v3.50 / 2.34 / 12.64 / 1.8）——动态模板、Logs 层、失败汇总双端、指纹与清理

**动态模板（模板引用分组）**
- 文件第一行决定类型：`# 作用域模板 名` = 快照，`# 作用域模板 名 @grp=组` = 动态。
- `Tpl.of()` 是唯一解析入口：动态且分组在 → `Grp.members(g)`；分组没了 → 退回文件里的快照（存动态时会同时写一份当时的快照，就是为了这个兜底）。
- 缓存键 = `路径|组名@groups.txt mtime`。**凡是动态数据，缓存键都必须带数据源 mtime**，否则分组改了模板不跟。
- `Grp.members(g)` 是分组与模板之间唯一连接点；不要在界面里用 `apps()` + `Grp.of(p)` 现算（那是「容器内可见应用」的语义，和「名单」不同，混用会导致动态模板漏掉未安装的包）。
- 32 侧只在 `grpFilter` 非空时提供「存成动态模板”，因为它没有独立的分组管理页。

**日志层 Logs（64）**
- `Logs.read` 上限 200KB；`Box.readText` 已转发过去，别再写第二份读文件。
- `Logs.bad(dirs,maxDir,maxPer)` 命中四类：`失败点 `、` fail `、`scope skip`、`fatal `。
- badPage 已改为 `Perf.bg` 扫 + `h.post` 上屏，并给每个应用挂「看完整启动日志」（`showModLog(dir,name)`）。32 的对应页是 `badPage32()`，用可滚动对话框呈现（32 没有页面栈）。

**模块 12.64**
- `Scope.fp()`：条数 + `hashCode & 0xfffff`，用于和容器侧名单对照同不同源。`*`/`none`/空 直接返回中文。

**特效 1.8**
- `pruneSkip()` 逐个 `getPackageInfo` 判在装；注意这会在主线程做包管理查询，名单量级通常几十个，可接受；若要支持上千条，改走 `Perf.bg`（特效里没有 Perf，需要自己起线程）。

**踩坑**
- 32 的 K32 没有 `openPage/pageBody/actRow` 那套页面框架（它只有一个 `body` + `render()`），新增「页」要用对话框 + `ScrollView`，别照抄 64。
- fx 的 SettingsActivity 里 `bp` 变量名已被占用，新增按钮别重名（本轮踩过）。



## 0.-18 本轮（v3.48→3.49 / 2.32→2.33）——作用域键统一、模板自动规则、撤销、失败汇总

**最重要的一条：作用域里一条记录有两种写法**
- `包名@用户id` = 只对某一空间生效（容器手动勾选的写法）。
- 纯 `包名` = 对所有空间生效（模板套用、外部导入的写法；模块 `Scope.inList` 会剥 `@` 再比）。
- 所有判定/增删只许走 `tokPkg` / `hasPkg` / `dropPkg`（`Box.java` 静态方法）。上一版 `inScope` 只认 `包名@uid` 子串，导致模板套用后列表显示未勾、再点一次就两种写法并存——已修，别改回去。

**模板自动规则**
- `tplRule_<模块包名>` 存 `set.txt`；空串 = 跟随 `autoScope_<mp>`。
- 新装扫描线程顺序：有规则 → 模板存在且含该包才放行；模板丢了 → `setTplRule(mp,"")` 回退并写日志。
- 选完规则会问「现在套用吗（追加/替换）」，这是 `tplRulePick` 里的三段按钮，不是新函数。

**撤销**
- `snapScope(mp)` 在**每次** `tplApply` 开头调用（包括会被替换确认拦下的那次之前，所以确认取消后快照仍在，不影响）。
- 快照值空串用 `#` 占位，因为 `Share.get` 对空值返回默认值，无法区分「空」与「没有」。
- 只保留最近一次，不做历史栈。

**替换确认**：`tplApply` 只算差异并弹窗，真正干活的是 `doTplApply`。往后再加「套用前检查」都加在 `tplApply` 里，别塞进 `doTplApply`。

**注入失败汇总**：`badPage()` 扫 `modLogDirs0()`（按最后修改时间倒序的 `Download/TYXY/ga*` 目录），每目录最多 12 条、最多 12 个目录。行格式来自模块 `Boot.log`：`时间 包名 步骤`。

**32 侧**：`snap32()` 抓的是「当前被注入的包名集合」，撤销时把每个应用对齐到这份集合（不是改 sp，是逐个 `setGa`）。

**Tpl 缓存**：`Tpl.C` 用「文件 mtime」做键，超过 12 条整表清空；写模板后无需手动失效（`save` 改名会换 mtime）。若哪天改成追加写而不改名，记得手动清缓存。



## 0.-17 本轮（v3.48 / 2.32 / 12.63 / 1.7）——作用域模板、两处去重、特效点选排除、日志带失败点

**新板块：作用域模板（`Tpl`，两端各一份）**
- 目录 `LizardBox/tpl/`，一个模板一个 `.txt`，一行一个包名，首行 `# 作用域模板 名字`。**64 与 32 读同一个目录**，写也只经 `Tpl.save/drop`，别在别处拼路径。
- `Tpl.save` 是 `.tmp` 写完再 rename；`clean` 会剔掉 `/ \ : * ? " < > |` 之类并截 40 字。加模板相关功能时沿用这两个，不要直接 `FileOutputStream` 写正文件。
- 模板**只存包名**，不记「属于哪个模块」。套用必须给目标模块：64 `tplApply(nm, mp, replace)`（`mp` 取 `MODS` 里的包名），32 `tplApply32(nm, replace)` 固定改辅助那条注入清单。
- 64 入口两个：`settingsFeature()` 里「分组」小节下的 actRow，和内置模块页三张 `moduleCard` 之后（**不要插到两张卡中间**，会打断卡片组）。32 入口在 `Set32` 的软件功能页，故意不放 `more()`——`more()` 是 12 项索引式分发，插项要整体顺移，不值当。
- `tplMenu` 现在是 9 项（0/1/2 追加到三个模块、3 三个都追加、4 替换辅助、5 查看、6 复制、7 清已卸载、8 删除）；`tplMenu32` 是 6 项。加项记得同步索引。
- 模板跟着配置走：`exportCfg` 打 `config-tpl.zip`，`importCfg` 用 `unzipScopes(zip, Tpl.dir())` 解回来。`unzipScopes` 原本是给 `scope/` 用的，这里复用即可。

**修**
- 32「全选当前」原来只过滤 `onlyInj` 与搜索词，漏 `grpOk`，在分组里点全选会跨组误选 → 已补。
- 32 `tplMenu32` 的「复制」不要调不存在的 `copy()`，直接用 `ClipboardManager`（32 里没有统一封装的 `copy`）。

**性能**
- 分组统计前的去重：两端 `groupStrip` / `groupManage(32)` 里 `ArrayList.contains` 全换 `LinkedHashSet`。以后凡是「先拿到不重复的包名列表再统计」的地方都这么写，不要再 n²。

**特效 1.7**
- `pickSkipApps()`：`getInstalledPackages(0)` 最多取 300 个，跳过 `com.tyxy.*`、自身与 `android`；保存走 `skip = 逗号拼接` → `save()` → `writeAll(level,hue,vib,press)` → `rebuild()`。手输入口保留，两种并存。

**模块 12.63**
- `Main.run` 的 `done` 行拼 `HookKit.badTop()`（没有失败时为空串，不输出）。`badTop` 最多 3 个带 `×N`，上限 24 个标签，别把整串失败点全塞进去。



## 0.-16 本轮（v3.47 / 2.31 / 12.62 / 1.6）——分组闭环、变更记录、统计去重、特效跳过

**分组这条线做成了闭环，改动都在 `Grp` 里，别在别处再写一遍**
- `Grp.stat(ArrayList<String> pkgs)`：一次遍历返回 `组名→数量`，未分组用键 `""`。首页分组条、分组管理页的计数**必须**用它，不许双层循环。
- `Grp.move(g, dir)`：`dir<0` 上移、其余下移，越界直接返回（不报错、不 toast，UI 侧不用判断边界）。
- `Grp` 内部 `set/addGroup/rename/drop/move` 都会 `Audit.log(...)`，新增分组类动作时记得跟着记，否则「最近变更」会缺行。

**Audit（新文件，两端各一份）**
- 路径 `LizardBox/change.log`；`log()` 追加、超过 128KB 保留末 40KB；`tail(n)` 取末尾 n 行；`clear()` 删文件。
- 只记「人做的事」，不要拿它当运行日志用（运行日志是 `log.txt` / 模块 `boot.txt`）。

**64 容器**
1. `batchGroupPick(clear)` + `batchGroup(g)`；批量第四排三个按钮（设分组 / 取消分组 / 全选这一组）。
2. `groupMenu` 项数 7：0 只看 / 1 改名 / 2 上移 / 3 下移 / 4 删组 / 5 清空 / 6 取消。**再加项必须整体重排索引。**
3. `exportCfg` 末尾把 `Grp.file()` 复制成 `groups-backup.txt`；`importCfg` 末尾读回并 `Grp.load(true)`。
4. `changePage()`：诊断与日志里的「最近变更」，200 条 + 复制 + 清空。
5. `exportSupport` 的 `g[]` 加了 `groups.txt`、`change.log`。

**32 容器**
1. `groupManage32` 列表末尾多了「管理分组（改名 / 删除 / 排序 / 清理）…」，值 `#`，进 `groupAdmin32()`；每组的动作在 `groupAct32(g)`（7 项：只看/改名/上移/下移/清空/删掉/取消）。
2. 体检尾部三行：分组组数 + 文件在不在 + 最近 3 条变更。
3. `diag()` 打包额外带 `groups.txt`、`change.log`（`extra[]` 与 `names[]` 必须等长）。

**特效**
- `skip=` 写在 `tyxy_fx.pack` 里，`Main.handleLoadPackage` 解析后命中就 `return`（在 scope 判定之后、`hooked=true` 之前）。
- 设置页 `editSkip()` 会把中文逗号与空格规范化成英文逗号；`writeAll` 会重写整份 pack，所以 `skip` 必须一起写，否则保存样式时会把排除项冲掉。

**模块**
- `HookKit.badTags`（上限 24）+ `mark()` + `badTop()`（最多 3 个，重复带 `×N`）；`Panel.diagText()` 在 `bad>0` 时多一行「失败点：…」。

## 0.-15 本轮（v3.46 / 2.30 / 12.61 / 1.5）——分组板块、搜索历史、缓存层、特效手感

**新增一层数据：分组（不要另存）**
- `Grp.java` 在 64 与 32 各一份（同语义，只差 package），统一读写 `/sdcard/LizardBox/groups.txt`：
  `list=游戏,工具,社交,影音` + 每行 `包名=组名`。读缓存 2 秒，写临时文件再 `renameTo`（失败才删旧再改名）。
- API：`list() / of(pkg) / set(pkg,g) / addGroup(g) / rename(a,b) / drop(g) / prune(installed) / unCount(list)`。
- **禁止**再在 sp 或 `set.txt` 里存分组，否则两端会不一致（这条已写进《架构与分类》冲突表）。

64 容器：
1. `groupStrip(body)` 加在 `statsStrip` 之后，只有非搜索态显示；内容 `全部 / 未分组 N / 各组 N`，横向可滑；长按任意 chip 进 `groupManage()`；选中值存 sp `grpF`，失效自动回落「全部」（校验在 `groupStrip` 开头）。
2. `groupPick(pkg,label)` 挂在 `menu()`（索引 4「设分组」）和 `appMenu()`（字符串分发「设分组」）。`menu()` 是按下标分发的，插入新项必须同步改下面所有 `w == n` 的编号——这次已经整体重排过。
3. `groupManage()` / `groupMenu(g,cnt)`：设置 → 软件功能 →「分组管理」进入；支持只看 / 改名 / 删组 / 清空组 / 清理失效 / 新建。
4. `pushHist/histList/histStrip`：sp `shist`，`[a][b]` 格式；搜索框「搜」按钮、回车、以及防抖生效且长度≥2 时记录；长按单条删除。
5. `renderBatch` 的全选与列表都过 `grpOk`。
6. 性能：`builtinCard` 改走 `biState/biAt` 缓存 20 秒（`refreshAll` 末尾 `biAt=0` 失效）；`statsStrip` 的裸线程改 `Perf.bg`。
7. `recentList()` 上限 4 → 6。

32 容器：
1. `grpFilter` 初值取 `Share.get("grp32","")`；`groupStrip()` 放在底部控制条之后；`grpOk` 参与过滤；`capK` 加入 `grpFilter`（换组重置分批）。
2. `groupPick` 用 `AlertDialog.setSingleChoiceItems` 的写法（32 没有 `pickSheet`）；`menu()` 是字符串分发，插入安全。
3. `groupManage32()` 进 `more()` 第 10 项；`Set32` 软件功能页也有入口。注意 `more()` 是按下标分发，这次把后面两项顺移了。
4. `hist32/pushHist32/histStrip32` 走 `set.txt` 的 `shist32`。
5. `recentPkgs()` 加 `recentCache/recentAt` 3 秒缓存；`pushRecent` 与「清空」都会把 `recentCache=null`。

模块：
1. `diagText()` 多一行 `钩子：成功 N · 失败 M · 内存：堆 用/上限 MB`（用 `HookKit.ok()/bad()` 与 `Perf.mem()`）。
2. `Perf.threads()` 加 5 秒快照缓存（`tCache/tAt`），避免反复抓全量栈。

特效：
1. 新增 `size`(85/100/120) / `glow`(手指光点) / `hold`(长按蓄力) 三组参数，`tyxy_fx.pack` 里写 `size=/glow=/hold=`；`Main` 解析后传给 `Touch`。
2. `Touch.sk()` 统一缩放；`holdOn` 用 `downAt/holdAt` 每 240ms 补一个环；`glowOn` 在指尖画三层光点。
3. `Main.detectLow()`：`isLowRamDevice` / 总内存 < 2.5G / 密度 ≤ 240dpi 判低配，`Touch.cap()` 砍到 2/3、同屏特效收窄。

## 0.-14 本轮（v3.45 / 2.29 / 12.60）——只装一个、模块线程进框架、32 最近打开与分批

**安装形态（重要，别搞反）**：整合包不是五个都装。只装主容器；辅助/特效/翻译在主应用 assets 里，启动时自动释放安装进容器；模块版本落后时 `checkModFresh()` 触发 `refreshAll()` 自动覆盖。32 内核是唯一需要装到手机的一次性动作（`installKernel()`）。

64 容器：
1. 新增 `builtinCard(body)`：首页 guideCard 之后，仅在「容器内模块落后/没装」或「32 内核没装」时出现；模块落后给「补齐模块」→`refreshAll()`，内核缺失给「装 32 位内核」→`installKernel()`；两样就绪自动不显示。判据：`assetVC("fz|fx|tr.apk")` 与 `Bb.moduleVC(...)` 比较 + `kernel32()`。`moduleVC` 返回值：`-1` 没装、`0` 已装但版本未知、`>0` 已装版本号；判落后只在 `>0 且 < 内置版本` 时成立，`0` 不报落后。
2. `iconAsync` 内部由 `iconPool.execute` 改为 `Perf.io(...)`（单线程取图），`iconPool` 字段保留不再使用。

32 容器：
3. 最近打开：`recentPkgs()` / `pushRecent(pkg)` / `labelOf(pkg)` / `recentStrip()`；`launchApp` 里 `pushRecent(pkg)`；数据键 `recent32`（`Share.get/put`，逗号分隔，最多 8，自动过滤已卸载）。`render()` 里 `modsStrip()` 后调用 `recentStrip()`。
4. 应用详情增强：`appInfo()` 增「注入作用域 / 数据大小 / 容器内容合计 / 专属作用域文件」；新增 `human(long)`、`dirSize(File)`。
5. 分批渲染：`renderCap`(默认 16) + `capKey`（`q32|onlyInj|sortMode|bmode` 变则重置）+ 底部「再显示 16 个（还有 N 个）」。循环条件由 `vis.size()` 改为 `lim`。

模块：
6. 新增 `Perf.java`（bg/io/post/later/reg/trim/threads/threadCount，3 路池 + 1 路 IO + 20 秒回收）。
7. `Perf.threads()`：读 `/proc/self/status` 的 `Threads:` + `Thread.activeCount()` + `getAllStackTraces()` 按线程名前缀聚类（≥2 个才列，最多 6 组）+ 后台池排队/在跑。接在 `Panel.diagText()` 末尾「线程：」一行。
8. 注入耗时：`Main.run()` 里 `tStart` 记录，收尾写 `Boot.log(pkg,"done Nms")`（变量名不能用 t0，会与已有 catch 参数冲突）。面板 `costText()` 从 boot 尾部 120 行抓最多 5 个 `done Nms`，显示「最近注入耗时」。
9. 注意 `diagText()` 里 `Ball.state()` 只出现一次，拼接用 `+ "\n"` 续行。

## 0.-13 本轮（v3.44 / 2.28 / 12.59）——僵尸球自愈、32 列表手感、作用下可体检可备份、线程统一

**先看 `架构与分类.md`**：四件套分层、状态单一来源、线程模型、冲突对照、本轮改动落点索引都在那份。

模块（12.59）：
1. `Ball.tap()` 开头自检 `view.isAttachedToWindow()`，为假判定僵尸态：`hide()` → `show(cur(), pkg)`，一次点击即恢复开面板（`last` 记「球是僵尸态，已重建」）。
2. `Ball.keep()` 每轮检查 attached，连续 2 轮不在就静默重建（`ghostN` 计数），不产生视觉跳动。
3. `Ball.hide()`：`wm.removeView` 失败时把 view 置 `GONE` 并记 `last`；deco 分支改判 `getParent() instanceof ViewGroup`，移除后 `postInvalidate()`，失则置 `GONE`。`wm` 置空。
4. `Scope.installed()` / `Scope.ghost()`（总表+专属文件里写了但整机没装的包）/ `Scope.prune()`（只删失效项，`*`/`none` 原样保留，重写总表）。
5. `Panel.diag()` 新增「作用域里写了但本机没装的包：N 个」+ 前 12 个包名 + 「清掉这些失效包名」。

64 容器（3.44）：
6. `apps(u)`：12 秒 TTL；有旧值就**先返旧值** + `refreshAppsAsync()` 后台刷，刷完 `post` 重绘；无缓存才同步取一次。`appCache` 读写加 `synchronized`。
7. `appGen` 代际：`dropApps()` 自增并在同步块里 clear；后台刷新 put 前校验代际，不符即丢弃。
8. `exportCfg()` 追加把 `LizardBox/scope/*.txt` 打成 `LizardBox/config-scope.zip`；`importCfg()` 恢复后调 `unzipScopes()` 解压回 `scope/`。
9. `scopeGhost()` / `pruneScope()` / `readSmall()` / `scopeFile()`；`injPage()` 新增「作用域里的失效包」+ 清理按钮 + 「后台线程池」状态行。
10. `onCreate` 里 `Perf.reg(...)` 注册清理器（iconCache/localIcons/localCache/appCache）；`allStop()` 开头 `Perf.trim()`。
11. 新增 `Perf.java`（3 路 bg + 1 路 io + post + reg/trim + stat，20 秒空闲回收）。

32 容器（2.28）：
12. 搜索框常驻 `searchWrap`（`build` 里建，`render` 只切可见性），180ms 防抖，右侧「×」清空；
13. 图标懒加载：`icoCache` + `iconViews`（按包名注册）+ `int iconGen` + `fillIcons(list,gen)`（走 `Perf.io`）；
14. 搜索 `#` 前缀只搜包名；排序 4 档（名称 A-Z / Z-A / 已注入优先 / 默认）；筛选「只看注入」；
15. 批量管理：`bmode` / `bpick` / `bcnt` / `batchBar()` / `batchDo(what)` / `togglePick(pkg, ck)`（局部更新，不重建整页）；动作 = 勾作用域/撤作用域/停止/卸载；
16. 长按「作用域明细」`scopeDetail()`：判定 + 总表是否含 + 专属文件是否存在及内容 + 可复制；
17. 15 处裸 `new Thread` 全部改 `Perf.bg`（Perf 提供 `bg(..,String)` 重载兼容带名字的线程）；`memOpt()` 收尾清 `icoCache`/`iconViews` 并 `Perf.trim()`；`onCreate` 注册清理器；`Set32` 诊断页加「线程池」行。

构建顺序（不变）：模块 → 32 内核 → 主容器；主容器构建会把最新 kernel32 与 fz 打进 assets，已 md5 逐个核验。

## 0.-12 本轮（v3.43 / 2.27 / 12.58）——僵尸球空闲撤、一键放行、真实注入标签

模块：
1. `Ball.keep()` 新增空闲撤球：`topResumed()` 连续 8 次（≈24s，每 3s 一次）为 null 且 `resProven` 为真 → `hide()`；`resProven` 只在 topResumed 成功返回过时置真，防某些 ROM 反射失效误撤。`hide()` 置 `on=false` → guard 转回 probe，`onResume` hook 会重建球，不会永久消失。
2. 面板「注入」页：判定被拦时出现「一键放行」→ `allowMe()` 写 `LizardBox/scope/<pkg>.txt`（保留原内容，只补 `com.tyxy.ga`），失败回报原因（多为存储权限）。
3. `diagText()` 末尾追加 `悬浮球：` + `Ball.state()`（已有方法，输出 `on/deco/x/y/last`）。注意 `Ball.state()` 原本就存在，别再新增同名方法。

64 容器：
4. `appCard()` 标签由"是否已装模块"（`isXpPkg`）改为"是否在该应用的作用域"（`inScope("com.tyxy.ga",pkg,user)`），亮绿「注入中」；`xp` 形参保留但不再决定标签。
5. `injPage()` 新增「没勾进辅助模块的应用」行（`missText()` 拼前 6 个名）+ 「去把 N 个勾上」→ `scopePage("com.tyxy.ga")`。
6. 内置模块页三张卡副标题追加 `作用域 N 个`（复用 `scopeText(mp)`）。
7. 批量页新增「重启选中的」→ `batchRun(3)`（kind=3 走 `Bb.stop` 并计成功）。

32 容器：
8. `more()` 扩到 11 项，第 9 项「重启已注入的应用」`restartInj()`（遍历 `apps` + `injGa` 过滤 + `Bb.stop`）；原「打开 64 位修改器」/「这个容器能做什么」顺延到 9/10。
9. 诊断页（`p==7`）新增 `注入作用域：N / M 个应用`。


## 0.-11 本轮（v3.42 / 2.26 / 12.57）——注入取证、作用域一键补齐、性能

模块：
1. `Scope.why(pkg)` 返回人话原因（总表空/`*`/`none`/命中/未命中/专属作用域含不含本模块）。
2. `Main.run()` 每进程写 `包名 scope ok|skip · 原因 · 作用域表路径 · uid=`，球不出现先看这行。被拦时不再静默 return。
3. `Boot.log()` 同 key 3 秒去重、超 200 条清空；`Ball.keep()` 心跳写盘 3s→12s（判活阈值 20s 不变）。
4. 面板新标签「注入」（`T_DIAG` + `TN` 追加 + `main[]` 加入 + `render0` 分支 + `diag()`）：显示包名/版本/作用域判定与原因/表路径/总开关/白名单/安全模式/失败次数 + `boot.txt` 尾部 22 行，按钮「刷新」「复制全部」；`FIND` 加 4 条索引。注意 `Boot.tail(n)` 返回 `ArrayList<String>`（新增 `bootTailText(n)` 拼字符串），`copy(txt,what)` 是两参数。

64 容器：
5. `match()` 支持 `#` 前缀只搜包名；`renderContainer()` 150ms 合并节流（`lastRenderAt`/`renderQueued`）。
6. 批量页新增「勾作用域/撤作用域」→ `batchScopePick()` → `batchScope(mp,add)`（`picked` 是 `HashSet<String>`，用 iterator，不能 get(i)）。
7. 首页 `scopeMissCount()` 提示行（`inScopeVal()` 判 `pkg@uid` 与纯包名都算命中）+ 内置模块页「一键补全作用域」（三模块 `scopeSetAll(mp,true)`）。
8. 应用长按菜单（`xp` 为真时）多「加进/移出辅助作用域」，走 `scopeToggle()`。
9. 作用域页三态筛选 `scopeFilter`（全部/只已勾/只未勾），标题显示已勾数。
10. 翻译页新增忽略词 `x=`、词典 `d=`、按应用指定语言 `p=`、源→目标 `lp=` 四项，全部直接 `trConfSet` 写同一份 `hz_set.conf`；新增 `trBrief(key)` 摘要。

11-1. 首页 32 区块（`b32Section`）新增「进 32 位容器」actRow → `open32()`；`recentList()`/置顶列表/`b32list()`/`scopeEntries()`/批量列表与全选 五处补 `isBuiltin()` 过滤（翻译模块此前会漏到最近打开里）。

32 容器：
11. 顶部「有 N 个应用没进注入作用域」提示 + 「全部勾上」`setGaAll()`（写 `com.tyxy.ga=*`，并给每个专属作用域文件补本模块）。
12. 卡片显示「已注入」标记：`loadScopeCache()` 在刷新线程里读 `xp_scope.txt` + `scope/` 目录一次，`injGa(pkg)` 内存判定（专属文件优先）。
13. 长按菜单「加进/移出注入作用域」→ `setGa(pkg,on)`，专属文件优先、否则改总表（从 all 转 list 时先用 `apps` 全量铺底）。
14. 性能：`icoCache` 按包名缓存图标、`scanning` 并发保护、绘制异常 `try/finally` 复位；`readAll(File)` 统一读文件。
15. 设置→数据与备份新增「导出应用清单」`expList()` + `dirSize()`，产出 `LizardBox/清单-32.txt`。


## 0.-10 本轮（v3.41 / 2.25 / 12.56）——32 模块日志 + 串页根因
1. 32 新增「模块日志」：`logRoot()`/`logDirs()`（扫 `Download/TYXY/ga*`）、`beat()`/`beatTxt()`（`inj_ball.ts` mtime 判球活）、`tail(File,int)`（RandomAccessFile 取尾部 12KB 再截行）、`modLogs()` 列表页、`modLogDetail()` 详情页（boot 60 行 + ui 40 行 + 复制）、`clearLogs()`。入口在 `more()` 第 4 项；菜单已扩到 10 项（索引 0-9，`open64`/`stateCard` 顺延到 8/9）。
2. **串页根因（重要）**：`scopePage()` 原来写死 `tab = 0` + `bodies[0]`，从设置页（tab=2）进作用域时内容被画进容器页 body，切回容器页就看到设置页标题。已改为 `bodies[tab == 2 ? 2 : 0]` 且不再改 tab。
3. **兜底**：`secTarget()` 增加父链校验——`secBody` 必须能沿 `getParent()` 走到 `pages[tab]`，否则回退 `bodies[tab]` 并把 `secBody` 置回。任何异步/新子页都写不串 tab。
4. 作用域页标题按模块显示（辅助/触控特效/翻译），不再固定「辅助模块」。
5. 作用域页「新装应用自动勾上」由全局 `autoScope`（且只写 sp）改为 per-module `autoScope_<包名>` + 同时写 Share，复用已有 `autoOn()/setAutoOn()` 语义。
6. 版本：32 容器 2.24→2.25(78)、主容器 3.40→3.41(104)。

## 0.-9 本轮（v3.40 / 2.24 / 12.56）——常驻守护落地
1. **键位拆分（重要）**：`keep` = 常驻保活通知，两端共用；`guard` = 32 容器「进程守护」（目标应用被杀后拉回），语义独立。以前两者同键且默认值相反，会导致在一边改、另一边跟着变。64 `Guard.on()` 首次读时会用私有 SP 的旧值迁移写回 `keep`。
2. 64 `Guard.java` 整文件重写：`since`/`running`/`lastErr` 静态可见；`sync()` 返回 boolean，失败写 `lastErr`；`onStartCommand` 处理 `ACT_STOP`（通知上的「暂停守护」）；`tick` 每 60s 刷通知 + 超 `MAX_MS`(5.5h) 自停并置 `lastErr`；`notiOk(Context)` 提为静态；通知 `addAction` 用 `ic_menu_close_clear_cancel` 图标兜底。
3. 新增 32 `Guard32.java`（结构同 Guard，通知渠道 `tyxy_guard32`、NID 2001、点击回 `K32`）；`K32.onResume` 调 `Guard32.sync(this)` 保证两端开关自动对齐。
4. `Share.has(String)` 64/32 各新增一个。
5. 32 `build.py`：权限与 service 声明改为「逐个权限判断」，否则 base 里已有 `POST_NOTIFICATIONS` 时整段跳过、`FOREGROUND_SERVICE_DATA_SYNC` 永远加不上（本轮实际踩到并修掉）。
6. 32 `Set32` 基本设置「运行」段新增「常驻保活」开关 + 失败原因行；「进程守护」文案改为"和上面的常驻保活是两件事"。
7. 两端体检各加守护状态 / 通知权限 / 电池白名单（32 还多保活失败原因），64 多「守护上次失败」。
8. 版本：32 容器 2.23→2.24(77)、主容器 3.39→3.40(103)。

## 0.-8 本轮（v3.39 / 2.23 / 12.56）
模块未改，补的是 32 容器被 64 代管的那段能力：
1. 32 `K32.menu()` 的「清空数据」升级为「数据管理」→ `dataMenu()`：查看大小 / 现在备份 / 恢复备份 / 清空数据。新增 `dataDir(pkg)`（`getFilesDir().getParentFile()/blackbox/data/user/0/<pkg>`）、`du()`、`sz()`、`bkDir()`（`LizardBox/backup32`）、`backups(pkg)`、`bkTxt()`、`doBackup()`（后台线程 + `zp()` 打包）、`restoreMenu()`/`doRestore()`（ZIP 解压覆盖，恢复前 `Bb.stop`）、`shareFile()`（StrictMode 反射 + ACTION_SEND）。
2. 32「更多」新增「一键体检」`selfCheck()`：实调 `Bb.installedApps(0)` 验核心、三模块 `Bb.moduleVC` vs `assetVC`、`Vfs.write` 试写数据目录、日志/备份/配置状态，主按钮跳 `reinMods()`。
3. 32「更多」新增「备份管理」`bkManage()`：列 `backup32` 全部 zip，逐份删 / 全部删。
4. 32「更多」新增「一键诊断包」`diag()`：`诊断-32-<ts>.zip` 含 `diag.txt`（版本/机型/架构/模块/每应用数据与备份数）、`set.txt`、`xp_scope.txt`、`backup-list.txt`，弹窗「发给作者」。
5. 64 `ContainerDataPage`（数据与备份）新增「32 位备份」`bk32Sum()`/`bk32Manage()`；64 管 32 应用的「恢复数据」改为 `bk32List(pkg)` + `pickSheet` 多份选择（原只认 `bk32_` 单条），两端共用 `LizardBox/backup32` 同一批文件。
6. 版本：32 容器 2.22→2.23(76)、主容器 3.38→3.39(102)。

## 0.-7 本轮（v3.38 / 2.22 / 12.56）
模块未改，只补两端缺口：
1. 主容器设置页顶部新增「模块没刷到位」行：`modLagText()` 对比 `Bb.moduleVC(pkg)` 与 `apkVC(filesDir/{fz,fx,tr}.apk)`，落后或没装即列出，点「立即刷新」走 `refreshAll()`；三者齐则整行不出现。
2. 模块日志页新增「清空模块日志」：`clearModLogs()` 删各 `ga*` 目录下 `boot.txt`/`ui.txt`（保留 config 与 `inj_ball.ts`），清完重绘并报数量；`modLogDirs()` 加 10 秒缓存，原同步遍历改名 `modLogDirs0()`，清空后缓存置空。
3. 体检 `selfCheck()` 弹窗由只读 AlertDialog 改为 `dlg("体检", txt, "立即刷新", "知道了", → refreshAll())`。
4. 32 容器 `K32` 新增 `int sortMode`（0 名称升 / 1 名称降 / 2 默认），`render()` 里对 `vis` 按 label 不区分大小写排序，标题行右侧加三态循环按钮；图标仍走 `apps.indexOf`，不受排序影响。
5. 版本：32 容器 2.21→2.22(75)、主容器 3.37→3.38(101)；md5 见「签名与校验.txt」v12.59 段。

## 0.-6 本轮（v3.37 / 2.21 / 12.56）

1. **探活只认前台**：`Ball.topResumed()` 新增（遍历 `ActivityThread.mActivities`，跳过 `paused`），`probe()` 改用它，避免撤球后守护线程又把球建回后台页面。
2. **宿主离开关面板**：`Ball` 的 `onStop/onDestroy` 回调里，若 `Panel.isOpen() && Panel.act()==宿主` 则 `Panel.close()`。
3. **诊断包补全注入进程日志**：`exportSupport()` 原只读 `Download/TYXY/ga`，改为遍历所有 `ga*` 目录（`modLogDirs()`），每目录收 boot/ui/config/inj_ball.ts，单文件截尾 12000 字、总量 600KB、最多 12 目录，条目名 `<目录>-<文件>`。
4. **新功能「模块日志」页**：`modLogPage()` / `showModLog()` / `copyLogText()` / `ballBeat()`，诊断页加入口；每行显示球心跳状态，点开看尾部日志，底部打包分享。
5. **体检增强**：`selfCheck()` 加容器内模块 vs 包内模块版本、32 容器三态、注入日志目录数与前三个应用球心跳。
6. **32 新功能「重装内置模块」**：`K32.reinMods()` / `doRein()`，更多菜单第 4 项，强制三模块重装并逐条回报，失败写 `instErr`。
7. 版本：模块 12.55→12.56(146)、32 容器 2.20→2.21(74)、主容器 3.36→3.37(100)。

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

### 0.-20 v12.72 的结论（套用模板三段式 / 对齐 / 大清单）

1. 套用模板现在是 `tplApply`（算差异）→ `tplPreview`（勾选清单）→ `applyTplResult`（写）。要改交互只动 `tplPreview`，要改写入语义只动 `applyTplResult`，不要再把三者合成一个方法。
2. 差异清单上限 `CAP=120`，超出的进 `restAdd/restRem` 默认执行。若要改成"全列"，必须同时换成 RecyclerView 或分页，否则几百个 CheckBox 会卡。
3. 三模块对齐只在 64 位有（32 位只有一个模块，不对齐）。`syncApply` 的 mode：0 并集、1 交集、2 以 base 为准；对齐前对三个模块各 `snapScope`，撤销可整份退回。
4. `tokensStr` 是集合转 token 串的唯一实现，新代码不要再自己拼 StringBuilder。
5. 32 位模板页统计放在对话框标题里，因为 `K32` 没有页面框架，只有 `body`+`render()`。
6. 本轮模块与特效源码未改，版本号不动（12.64 / 1.8），容器内嵌的仍是原文件。

### 0.-21 v12.73 的结论（反查 / 三层撤销）

1. 应用详情底部「归属与反查」只在 `detail()` 里拼视图，数据来自 `Trail` 与 `hasPkg(scopePkgs(mp), pkg)`；不要在这里再写一套作用域读写。
2. 三层撤销的唯一入口是 `snapScope(mp)`（内部 `Undo.push`）。32 位是 `snap32()`（内部 `push32`）。新增任何"批量改作用域"的功能，动手前必须调它们。
3. 旧单层撤销键 `undo_<mp>` / `undo32` 只在 `migrate/migrate32` 里读一次，读完清空。不要往旧键写，否则迁移逻辑会被重新触发。
4. `Undo.DEPTH` 与 32 的 `UNDO_N` 必须保持一致（现在都是 3）。
5. `Trail` 放 64 位包内（`com.tyxy.box`），32 位不复用它，因为 32 只有一份作用域；32 用 `tplText32` 就地算。
6. 详情页循环里的监听器要先把循环变量拷成 final 局部变量，否则全部指向最后一个模块（v12.73 踩过）。

### 0.-22 v12.74 的结论（作用域变更历史）

1. 作用域写入已收敛到 `scopeWriteAct(mp, val, act)`：先取 `sp` 旧值当 before，commit，`writeScope()`，再 `Hist.rec`。`scopeWrite` 只是它的转发。**任何新功能直接用它，不要自己 commit**。
2. `Hist`（64）与 `Hist32`（32）文件格式一致，共用 `LizardBox/hist/index.txt`；`mp` 字段在 32 侧写死 `kernel32`，`modName` 显示不出名字时按这个判。
3. `Hist.MAX = 40`，`prune()` 删老记录时连文件一起删；`list()` 只读 index，`body()` 才读文件，所以列表页不会因为记录多而卡。
4. 回滚 = `snapScope` + `scopeWriteAct(..., "回滚到 时间")`，所以回滚本身也会产生一条新历史，这是预期行为。
5. 备份多了 `config-hist.zip`；`importCfg` 里靠 `unzipScopes`（只认扁平的、名字长度≥5 的文件），新加文件命名要遵守。
6. 32 侧历史页在 `Set32` 的 p==7 诊断页，没有页面栈，用 AlertDialog 列表 + 二级菜单。

### 0.-23 v12.75 的结论（一致性巡检）

1. `patrolScan()` 返回 `TreeMap<Integer, ArrayList<String>>`：key 是类别号，value 存"主键"（模板名/分组名/包名/模块包名），**不要存已经拼好的展示字符串**，否则修复时还要反解析。
2. 展示一律走 `patrolLine(k, key)`，修复合一的走 `patrolFix(k, list)`；修复只调 `Tpl.save` / `Grp.prune` / `setTplRule` / `pruneScope` 这些已有入口。
3. 类别 5（空模板）与 8（三模块不一致）故意不自动修：前者要人决定删不删，后者一键修可能把某个模块清空。
4. 扫描要枚举所有空间的应用，必须放 `Perf.bg`，结果 `h.post` 回主线程渲染；`pInst` 存字段供渲染/修复复用。
5. 分组幽灵那条的 key 里带计数（`组名 → N 个`），修复时忽略 key 直接 `Grp.prune` 全量清；要改的话记得同步 `patrolLine`。
6. 新增类别：往后加号、补 `patrolName/patrolLine/patrolFixHint` 三处、必要时补 `patrolFix` 分支。

### 0.-24 v12.76 的结论（作用域生效验证）

1. `Verify` 只解析与判定，不写配置；页面 `verifyPage()` 在 `Perf.bg` 里读盘（最多 20 个 `ga*` 目录、单文件 200KB 上限），`h.post` 回主线程渲染。
2. 四类判据写在《架构与分类》第 19 节表里，改判定先改那张表再改代码。专属文件（`LizardBox/scope/<pkg>.txt`）优先级最高，前两类都跳过它。
3. `Verify.pkgOf` 是启发式提取包名（第一个含 `.` 且只含字母数字点下划线 `@` 的 token）。如果模块日后改了 `boot.txt` 行格式，只改这一个函数。
4. 不做的事：不自动改/删专属文件（只提供"看内容 + 删文件"确认流）、不自动踢"勾了但没记录"的包、不做跨 32/64 汇总（两端名单不同源）。
5. 32 位是 `K32.verifyPage32()` 内联精简版（`tail(f, 400)` 读最近 400 行），判据与 64 一致，不要试图让 32 依赖 `Verify`（不同包）。
6. 应用详情的「这个应用的启动日志」= `openAppLog(pkg)`，按目录内 `boot.txt` 是否含该包名定位，找不到就提示。

### 0.-25 v12.77 的结论（诊断单、批量诊断、专属文件读写层）

1. **日志解析只有一个入口**：`Dx.scan/all`。`Verify.parse()` 已改成消费 `Dx.all()`，`K32` 用自己那套 `all32`。以后加"看日志"的页面，直接调 `Dx`，别再写第三份正则。
2. **专属文件读写只有一个入口**：`Own`（64）。`Verify.ownFiles/ownBody` 只是转发；`scopeToggle` 遇到有专属文件的包直接 `Own.set`，不写总表。
3. **判定优先级固定**：专属文件 > 总表 > 默认全放行。模块 `Scope.allowed()`、`Box.inScope()`、`K32.injGa()` 三处必须一致，改一处要同步另外两处。
4. **`Dx.Row` 是纯数据**：取证与判定分开，`Dx` 不改任何配置；要改走 `Box` 的既有入口。`Row` 里 `want[]/raw/mirror/hasOwn/ownBody/hit.{found,dir,lines,ts,why,bad}` 都是给渲染用的，别在渲染里再读盘。
5. **行内包名解析是个坑**：`MM-dd HH:mm:ss 包名 步骤…`，时间戳带空格，取 `token[1]` 会拿到时间。`pkgOfToken` 在前 5 个 token 里挑带 `.` 的，`Dx.hasPkg` 负责 `pkg@uid` 匹配。
6. **批量必须一次解析**：`Dx.all()` 把目录建索引后逐包判定；循环里调 `scan(pkg)` 会把读盘放大到 N×目录数。
7. **多空间**：`rowOf` 若传入 user 没装，会退到第一个装了它的空间再算 `want`（否则空间 2 的应用被误判 NOT_INST）；单应用诊断单仍显示传入空间。
8. **`batchDiag` 的截断**：超过 60 条只列前面这些，顶部写清总数，别默默截断。
9. **巡检第 9 类（专属文件指向已卸载的包）故意不进 `ks = {1,2,3,4,6,7}`**：删用户文件必须人点。加第 10 类时记得同步 `patrolName/patrolLine/patrolFixHint`。
10. **32 侧不依赖 64 的类**（包不同），`K32` 里并存一份精简判定；`tot32(pkg)` 负责把"总表怎么说"和 `scOwn` 对齐比较。
11. **坑**：一次 python 切片替换（`verifyPage32` → `pkgOfLine`）把中间刚插入的 32 诊断块整段删了。改大文件用精确串替换或先备份，切片前确认区间里没有新代码。

### 0.-26 v12.78 的结论（口径收口、写入链路补齐）

1. `Dx.scan()` 与 `Dx.all()` 必须填同一套 `Hit` 字段；这轮补的是 `ui`（ui.txt）。以后加证据字段，两条路径一起加。
2. `r.raw` 用文件真值（`scopeRaw`），`r.mirror` 用镜像比对；别再把 sp 镜像值塞进 raw。
3. `Dx.prune()` 按文件名前缀（去掉末尾 `-时间戳`）分组各留 20 份；包名本身不含 `-`，前缀切分安全。
4. 专属文件改动走 `Hist.rec`：before/after 是 `Own.body` 把换行换成逗号的串；`Hist.rec` 里 added/removed 按 CSV 集合算。
5. 32 `setGa` 专属分支是 `.tmp`+rename 原子写；rename 失败要删 tmp。旧的直接 `new FileOutputStream(own, false)` 写法不要回退。
6. `Verify.pkgOf` 已删，包名提取只认 `Dx.pkgOfToken`；32 侧是自己的 `pkgOfLine`。
7. 裸线程本轮没动（历史遗留）；新后台任务一律 `Perf.bg` / `Perf.io`，别再加 `new Thread`。

### 0.-27 v12.79 的结论（落盘原子化、线程收口）

1. 写配置文件统一走 `Io.writeAtomic(file, bytes)`；文本用 `Io.u8(str)` 取字节。不要再写裸 `FileOutputStream` 覆盖配置。流式归档（zip/清单导出/解压拷贝）除外。
2. `Io.readTail(file, max)` 读尾部；`Io.append(file, bytes)` 追加。64/32 各一份，别跨包引用。
3. 历史记录顺序：先 `writeAtomic` 正文，再 `append` 索引；索引失败要回删正文。`prune()` 里带孤儿清理（索引没引用的正文删掉）。
4. 后台任务默认 `Perf.bg`；要线程名用 `Perf.bg(r, "name")`。定位路线那种 `while` 常驻循环才允许裸线程。
5. 这轮发现并修了 `allStop()` 回收线程只建没 `start` 的休眠 bug；以后迁线程先确认原线程确实被启动过，别把漏启动当成正常流程。
6. `Logs.read` 改尾部优先；如果某份日志必须看头部，别直接改回满读，加参数区分。
7. 64/32 配置类是成对副本（Share/Grp/Tpl/Scope/Own↔Scope/Set32），改写入方式两端同步。

### 0.-28 v12.80 的结论（IO 流收口、并发加固）

1. 读配置文本统一 `Io.readTextAll(f, 上限)`；不要在业务类里手写 `FileInputStream` 满读循环，异常路径靠 Io 关流。`Io.readAll` 给二进制/日志截断用。
2. `Io.copy / Io.copyFile` 拷贝流 finally 双关流并返回成败；导出/清单/备份的 zip 流同样 try/finally 关，别依赖 JVM 收尾。
3. 多线程可达的共享集合用并发集合：`Perf.CLEAN` 是 `CopyOnWriteArrayList`、`Share.M` 是 `ConcurrentHashMap`；`Grp` 读遍历与 `load()` 同一把锁。
4. 配置/快照写走 `Io.writeAtomic` 或 `Io.writeText`；特效 `.pack` 多位置写入也先收进 Io，去掉直接 `FileOutputStream + getFD().sync`。
5. 本轮模块 `src/`、特效 `fx/` 未动；定位路线常驻 `while` 循环线程仍不进线程池。
6. 64/32 的 `Io`、并发集合、流加固要两端成对改，别只改一侧。

### 0.-29 v12.81 的结论（并发补漏、读取与编码收口）

1. `Grp.unCount/stat` 也要 `synchronized`；`Own.lines` 缓存读同步。判断一个读方法要不要加锁：它遍历的集合是否被别的线程 clear/reload/put。
2. `AVC`（内置包版本缓存）是 `ConcurrentHashMap`，且要在 `Perf.trim` 清理器里 `clear()`，别让版本缓存常驻吃内存。
3. 残留的内联满读循环一律换 `Io.readTextAll/readAll`；安装会话/资产拷贝用 `Io.copy`，不要手写 128KB 缓冲循环。
4. 配置写编码用 `Io.u8`，追加用 `Io.append`；不要再出现裸 `getBytes("UTF-8")`。
5. 备份/打包 zip 条目流必须 finally 关闭；32 `copyAsset` 已走 `Io.copy`。
6. 本轮模块 `src/`、特效 `fx/` 未动；定位常驻线程不进池。

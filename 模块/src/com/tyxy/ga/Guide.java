package com.tyxy.ga;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.text.method.ScrollingMovementMethod;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;

public class Guide {

    public static final String[][] STEPS = {
            {"球在哪", "右上角那颗薄荷绿的「蜥」就是入口，按住可以拖着走。\n\n点一下展开面板，面板左上角「−」收起。所有功能都在这个面板里，不用退出游戏。"},
            {"先绑进程", "很多软件有多个进程（主进程、推送、WebView 沙盒）。\n\n进「进程」页 → 列出进程 → 在你要操作的那个进程上点「绑定」。之后球只在这个进程的界面里出现，不会乱跳。\n\n不确定就点「绑定全部」。"},
            {"我不知道数据是什么", "进「数据」页：\n① 点「建快照」\n② 切回游戏，花掉一点金币 / 掉一点血 / 打一下怪\n③ 回来点「变了」\n\n反复三四轮，剩下的几条就是那个数。点进去可以改、可以锁。"},
            {"精确搜索", "知道数值就更快：进「内存」页，选整数或浮点，输入数字，点搜索。\n\n搜索结果会变少再变少：改一下游戏里的数，回来点「变了」或「没变」继续筛。\n\n筛到只剩几条，点某一条就能改值 / 冻结。"},
            {"连点、滑动、同时点", "进「动作」页，这是你真正能指挥它点哪里的地方：\n· 填 X Y，点「+ 点击」，可设按住多久、之后等多久\n· 「+ 长按」按住 800ms\n· 「+ 滑动」填 X Y X2 Y2，从一个点滑到另一个点\n· 多点写 540,900;700,900，点「+ 同时点」\n\n加完步骤，填次数（0 是无限）和每轮间隔，点「开始」。"},
            {"坐标怎么来", "「首页 → 取点录制」，在屏幕上点一下就把坐标记下来（会写进脚本）。\n\n也可以直接填：手机屏幕左上角是 0,0，右下角是屏幕宽高。"},
            {"脚本", "「动作」页点「转成脚本」，整套动作就变成脚本了，在「脚本」页可以改、可以跑。\n\n脚本能写循环、判断、找色、点击、改内存，比动作页更自由。"},
            {"改界面（MT 那种）", "进「编辑」页 → 点「打开框」。\n\n屏幕上每个控件都会出现红框，点框选中它，然后：\n· 删除：把这块直接从界面上摘掉\n· 隐藏：留着但看不见\n· 按住框拖动：挪位置\n· 改文字 / 改宽高 / 改透明度\n\n弄坏了点「还原此控件」或「还原全部」。"},
            {"改返回值", "「钩子」页，一行一条：\n类名#方法名#ret=1  → 让这个方法永远返回 1\n类名#方法名#log   → 只打印参数，看它被谁调用\n类名#方法名#block → 直接拦掉\n\n点「应用」，下面能看到命中次数和日志。"},
            {"备份与教程", "所有东西（脚本、动作、钩子、预设、进程绑定）都在「工具」页能导出成一个文件，换机或重装前先导一份。\n\n忘了怎么做：首页「教程」里每件事都有一篇，随时重看。"},
            {"不会填就点按钮", "文本页最上面「填值助手」：数字带 ±1 ±10 ±100 ×2 满值 随机，文字带剪贴板/今天/明天/存下来的词条，颜色是色板。\n\n内存页每条的「改」「改+锁」、单段改文字、编辑页改文字，弹出来的都是这套按钮，不用背格式。"},
            {"像文件管理器一样翻", "「浏览」页：\n· 文件：进目录、点文件看内容，文本能直接编辑保存（原文件备份成 .tyxybak，可还原），改名删除、复制路径\n· 内存：列出这个进程的内存映射，点一块就看到十六进制，能直接改字节\n\n快捷入口：应用数据、私有目录、资源库、/sdcard。手机里那些 .json、.txt 配置多半就在应用数据里。"},
            {"球什么时候出现", "球是每个进程各自挂的：容器把模块加载进哪个进程，哪个进程的界面上就有球。不是只对某个游戏生效，也不是专门给网页用的。\n\n如果在某个应用里没球：先看「进程」页是不是开了「只在绑定进程显示」，再确认容器有没有给那个应用勾模块。\n\n弹窗上也能点球（会挂到弹窗那一层）。"},
            {"网速和包", "网络页能接管 Java 层的所有 Socket：\n· 弱网：延时、抖动、丢包、限速，一键「地铁」「2G」\n· 停发包：上行字节直接丢，用来卡住上传（我的世界这类走 native 的没用）\n· 抓包：记录最近 300 条，点一条看十六进制，上行还能「重放」\n· 改包：一行一条规则，把请求里的数字、文字换掉\n\n看不到明文就先开「TLS 明文」（Java 层 Cipher）。"},
            {"写进去和锁住，一步做完", "内存页结果每条都有「改+锁」：填个值，它先把值写进去，再立刻冻结，每 120ms 拉回来一次。\n\n为什么要一步：值变得快的游戏，你点完「改」再去点「冻」，中间那一下它已经变回去了，你锁的是新值。\n\n常用值那一排按钮也一样，是「写+锁」，不是只写。文本页的「改并锁定」同理，每 400ms 把文字拉回来。"},
            {"换图、换模型（资源）", "资源页：\n1. 「导入资源」选一个 png / obj / 任意文件进来\n2. 填目标绝对路径，点「替换」——会先把原文件备份成 .tyxybak，再覆盖\n3. 想还原就点「还原」\n\n模型/贴图放在 /sdcard/Android/data/<包名>/ 下的用这个方式最稳。放在 apk 里的用「挂到 assets 路径」，靠钩 AssetManager.open 生效，重启也在。\n\n网页里的图：在「编辑」页拾取到网页后，资源页填图片序号（第 0 张、第 1 张…），点「替换这张图」。"}
    };

    public static final String[][] DOCS = {
            {"底层 native：真变速、真 UDP、改指令", "工具页最上面「底层 native（实验，仅 arm64）」。\n\n它是一段 C 编出来的 .so，不依赖 libc，直接：\n· mprotect 把代码段改成 rwx（「代码段可写」按钮，填地址和长度）\n· inline patch：把 libc 的函数开头 16 字节换成跳转（ldr x16,#8 / br x16）\n· 挂 clock_gettime / gettimeofday：C++ 引擎读时间也按你的倍速走（「挂时钟」+「变速」）\n· 挂 sendto/recvfrom/send/recv：native 层 UDP/TCP 的收发量能统计，也能按比例丢包\n\n要注意的：\n1. 改了机器码不能撤回，只能重启应用恢复\n2. 只有 arm64 设备有库；armv7/x86 会显示「没加载」，其它功能不受影响\n3. 不同 ROM 的 libc 可能内联或改了实现，挂不上就是挂不上（会明确提示失败）\n4. 权限会还原：写入前只给那一页临时加写位，写完按 maps 里的原始权限改回去，所以不会留 rwx 段；被改的地址留了原字节，「撤回补丁」可还原，不用重启\n5. 「native 自检」会真的做一次 patch 再撤回，验证整条链路通不通，坏了会告诉你坏在哪一步\n6. 这不是 Dobby/SandHook 那种完整框架：只能替换函数入口，不能「调原函数」（没有 trampoline），所以适合做变速、丢包、统计，不适合需要原逻辑的精细 Hook"},
            {"流程能跳转、能写否则", "流程规则支持三件事：\n\n1. 否则：cond => 动作A | 动作B（条件不成立时做 B）\n2. 取反：!color … 或 !mem …\n3. 跳转：label 名字 定义标签，goto 名字 跳过去\n\n例：\nmem 0x7f00 int < 10 => toast 血少; goto 补血\ncolor 100,200,#FF0000,30 => tap 540,1200\nlabel 补血\ntime 1 => tap 540,1300\n\n所有规则每 500ms 从第一条开始跑，goto 可以往回跳做循环，但一轮最多 400 步，防死循环。"},
            {"字库要多教几个样本", "同一个字可以学多次（不同位置、不同底色、不同缩放），匹配时取最像的那个，误判会明显下降。\n\n分辨率变了怎么办：重新学一遍最快；捕获分辨率在「工具」页开启时会显示，缩放后坐标也要按比例改。\n\n还是认不准时：把「认这一块」的框收小到只有数字本身，别把图标和背景带进去。"},
            {"两个窗口同步状态", "多开同步除了发指令，也能发状态：\n\nstate hp 120\n\n另一边会记下来，流程里可以写：\nstate hp < 30 => tap 540,1200; toast 血少了\n\n这解决的是「A 窗口改了内存，B 窗口的流程不知道」的问题——状态是显式广播的，不是共享内存（共享内存要 native/Binder，跨实例拿不到）。"},
            {"离线认数字：教它认你这套字体", "工具页「离线字库」。不联网、不带 OCR 库，原理是模板比对：\n\n1. 开捕捉，进到有数字的界面\n2. 看清一个数字在画面里的位置（画面像素，不是屏幕像素；捕获分辨率在开启时的提示里会写）\n3. 填 x/y/w/h 和字（0-9），点「学这个字」\n4. 把 0-9 都学一遍（每个字符一次，十次就够）\n5. 之后「认这一块」或「认全屏」，得到纯文字\n\n脚本：ocrOff(x,y,w,h) 返回字符串；tapGlyph(\"开始\") 会认全屏并点中这几个字的中心。\n\n适用：游戏自己的数字字体（伤害、金币、倒计时）。不适用：花体、竖排、强描边特效字、图片里混在一起的场景——那种还是得靠电脑 OCR 网桥。"},
            {"流程/状态机：条件满足就动手", "工具页「流程 / 状态机」。一行一条：条件 => 动作。\n\n条件能 && 连：\n  mem 0x7f000000 int < 10\n  color 540,900,#FF0000,30\n  glyph 100,200,300,60 contains 开始\n  time 5（每 5 秒触发一次）\n\n动作能 ; 连：tap / swipe / set / toast / wait / stop。\n\n例：mem 0x7f00 int < 10 && color 540,900,#FF0000,30 => tap 540,1200; toast 血少了\n\n点「开始跑」，每 500ms 判一次。这就是可视化不够、文本够用的折中：不用记编程语法，但能做「A 且 B 则 C」。"},
            {"两个窗口怎么同步", "工具页「多开同步」。\n\n窗口 A：点「开总线(主)」，它监听 127.0.0.1:47821。\n窗口 B：点「连主」。\n之后在任意一边发一条指令（tap 540,1200 / swipe … / script 脚本 / set …），另一边会立刻执行。\n\n原理就是本机回环 TCP，不经过外网，容器里也能用（同设备网络命名空间）。\n注意：两个进程的内存地址不一样，set 只在同布局单机里碰巧有效；跨窗口同步点击、同步脚本才靠谱。"},
            {"改包改长了会断线？先分帧", "网络页「抓包」下面有个「分帧」按钮，按协议选：2字节大端 / 4字节大端 / 2字节小端 / 4字节小端 / 按行。\n\n它干的事：TCP 一次 write 可能只有半个包，模块会按长度前缀攒够一整包再改，改完把长度字段按新长度重写。这样改长/改短都不会让对端解析错位。\n\n判断协议：开着记录随便点一下，看抓到的包前 2 或 4 字节是不是约等于整包长度；是就选对应的大端/小端。不知道就从 4字节大端 试起。\n\n注意：分帧只作用于上行（改包最常用的方向），下行还是按块替换、不能变长。"},
            {"改完不知道服务端认不认：看配对", "抓包列表里，下行条目如果和刚才那条上行对上了（4 秒内），会显示「对上了刚才那条上行」。\n\n用法：改一条上行 → 立刻看紧接着回来的下行（状态码/前几十字节）→ 变了说明服务端吃这套，没变或直接断说明被校验/拒绝。\n\n这就是「不盲改」：不猜，用回来的包判断。真正的服务器权威（伤害、扣费）还是服务器说了算，改本地只影响你自己的画面。"},
            {"结构体：一个对象一次读完", "「工具」页 → 结构体向导。\n\n基址两种写法：0x7f3a0000（绝对地址）、libil2cpp.so+0x1a2b（模块基址+偏移，模块基址自动从 /proc/self/maps 找）。\n\n字段写法：hp:0x10:float;x:0x20:float;name:0x30:int，分号隔开，类型 int/float/double/long/short/byte。\n\n存好后点「读」，一次把整个对象的值列出来；和 Cheat Engine 的地址表是一个意思，但这里能存多套、导出带走。\n\n指针链：先用「数据」页的 chain 找到稳定基址，再把它填成基址。"},
            {"活实例：盯住类的新对象", "「工具」页 → 实例跟踪：填类名点「盯住」。\n\n之后这个类每 new 一个对象都会被记下来（弱引用，不阻止回收），点「看实例」能看到每个实例的字段值，「改最新那个」直接改字段。\n\n这是纯 Java 能做到的 Frida-lite：抓不到盯住之前就存在的对象，也抓不到 native 里 new 出来的 C++ 对象。所以进游戏后再盯，然后触发它创建（进战斗、开背包）。"},
            {"电脑帮忙认字（OCR 网桥）", "手机里塞不下 OCR 库，所以改成：电脑算，手机传图收字。\n\n1. 电脑装 Python，pip install rapidocr_onnxruntime pillow numpy\n2. 源码包里有 gameassist/tools/ocr_server.py，运行它\n3. 手机和电脑连同一个 Wi-Fi，在「工具」页填 http://电脑IP:8765/ocr，点保存\n4. 开捕捉 → 点「识别屏幕」，返回整屏文字（JSON 里也有每个词的坐标，脚本用 ocr() 拿纯文本）\n\n脚本：local t = ocr() 之后用 string 操作找关键字。连不上会明确告诉你连不上，不会假装有结果。"},
            {"UDP 也能抓了（Java 层）", "网络页多了「UDP：抓」开关：拦 DatagramSocket 的 send/receive，弱网（延迟/丢包/限速）对 UDP 同样生效，抓包列表里方向显示 UDP↑ / UDP↓。\n\n还是那句实话：纯 C++ 引擎自己调 libc 发包的（Unity/UE、基岩版 RakNet），Java 层拦不到，那种只能设备外抓。能拦到的是 Java 写的 UDP 客户端和部分中间层。"},
            {"不知道功能在哪：首页搜一下", "首页最上面有个输入框，写「冻结」「改文字」「抓包」「找图」「跳地址」这类词，点「找」会列出在哪个页，点一条直接跳过去。\n\n功能多不等于好用，所以做了这个入口；找不到就换个更短的词（比如「点」「图」「包」）。"},
            {"不知道值是多少：未知值路线", "内存页有一排：拍快照 / 变了 / 没变 / 变大 / 变小。\n\n1. 先选类型：整数选 INT，带小数选 FLOAT，实在不知道就 INT 试一次、FLOAT 再试一次\n2. 点「拍快照」（会扫一遍内存，慢一点）\n3. 回游戏玩一下（掉血、花钱）\n4. 回来点「变了」（或变大/变小）\n5. 再玩一下再点，两三轮就剩几个\n\n脚本写法一样：unknown(\"float\") → unknownFilter(\"inc\")。"},
            {"地址簿：改过的地址别丢", "结果行点「书」，起个名字（金币/血量/子弹），就进地址簿了。\n\n地址簿在内存页最下面，也能在「数据」页看：每条显示当前真值，可以「改」「写+锁」「删」，还能一键全部解锁。\n\n重要：地址只在这次运行有效，App 重启后失效，要重新搜再存。这是内存地址的性质，不是 bug。"},
            {"动作可以单步试", "动作页每条步骤右边有个「跑」，只执行这一条，方便调坐标和时长，不用整段跑一遍。\n\n顺序不对用「↑」往上挪，不要了用「删」。"},
            {"浏览页可以直接跳", "浏览页多了一个输入框：\n· 文件模式填路径，如 /sdcard/Android/data，点「跳到」\n· 内存模式填地址 0x7f3a…，点「跳到」，包含这个地址的段会排到第一行\n\n翻到文件就能看/改（自动 .tyxybak 备份），翻到内存段能看 hex 和 ASCII。"},
            {"黑屏画面也能取色找图", "「工具」页 → 免黑屏截屏：点「开启捕捉」，系统弹授权，允许。\n\n它拿的是系统合成后的画面（MediaProjection），所以 SurfaceView、Unity、UE 这些以前截出来是黑的画面，现在能取到颜色。\n\n用法：\n· 取色：点「取色(屏幕中心)」得到 #RRGGBB\n· 找图：资源库导入一张按钮/图标截图 → 「找图（从资源库）」→ 返回屏幕坐标 → 用动作页点它，或脚本 imgTap(\"图名\",24)\n\n限制：找图是把两边都缩到 1/4 再比，适合图标、按钮这类有辨识度的图，不适合整屏相似画面；没 OCR，读不了字。"},
            {"文字、图片、控件都能定位", "「编辑」页选中后：\n\n· 数字 → 定位数值：按 int/float/double 搜，改一次再筛，收敛到真地址\n· 中文/英文 → 找整段文字：UTF-8 和 UTF-16 都搜，列出地址，点一行直接改写（新文字不能更长）\n· 图片控件 → 从资源库换图（只改显示），或复制控件信息去找它的资源路径\n· 其他控件 → 控件信息（类名、id、坐标、父容器、tag）\n\n一段文字里既有数字又有字，会弹窗让你选找哪个。",},
            {"网页里的请求也能记", "「网络」页最下面「网页请求」：\n\n1. 进到有网页的界面\n2. 点「注入记录」（模块也会在页面加载后自动注入）\n3. 在网页里点几下，让它发请求\n4. 回来点「拉取」\n\n能看到 fetch/XHR 的 URL、方法、状态、大小和文本片段，还有图片/脚本等资源的加载记录。点一条可复制。\n\n限制：同源才记得到，跨域 iframe 不行；只记 URL 和文本片段，不是完整报文；页面刷新后记录清空。"},
            {"类查询：写钩子前先看清结构", "「工具」页 → 类查询：填完整类名（如 com.xxx.MainActivity）点「查」。\n\n会列出：继承链、字段（static 常量会带值）、方法签名、构造签名。复制下来就能写进「钩子」页的规则。\n\n看不到对象实例的字段值——无 root 的 JVM 里没法枚举「活着的对象」，那需要 agent 注入，这套没做。"},
            {"从屏幕上的数字，找到真正的内存地址", "以前你只能直接改界面上的文字，那个是显示层的。现在：\n\n1. 「编辑」页打开框，点一下显示金币/血量的那个控件\n2. 点「定位数值」：它会读控件上的文字，抠出数字（支持 1,234、12万、8.5% 这种格式）\n3. 自动按整数、浮点、双精度依次精确搜索，找到就停\n4. 回游戏让这个数变一下，回来点「我改过了，再筛」；反复两三次，剩下的就是真正存它的地址\n5. 「改+锁」直接写进去并冻结，「去内存页」看完整结果\n\n网页里的数字同理：「编辑」页拾取网页元素后点「定位这个数」。\n\n找不到通常意味着：数在服务器、或者被加密/压缩过、或者显示的是取整后的值（真的值可能是 12345 而显示 1.2万）。",},
            {"触发器：条件、动作、别踩的坑", "触发页的一行规则 = 条件 + 脚本 + 冷却。\n\n条件能 && 串联，全成立才跑：\n· time 3：每 3 秒\n· mem r0 < 10：第 0 条搜索结果小于 10（r3 就是第 3 条）\n· mem 0x7f3a0000 float > 100：绝对地址，第 4 个词指定类型\n· text 包含 开始 / text 等于 继续 / text 不含 广告：看当前界面文字\n· always：每次成立，靠冷却控频\n\n脚本就是脚本页那套，内存搜索改写冻结、点击、找色、改文字、变速、网络开关都能用。\n\n要知道的：\n1. 脚本是单线程的。上一条还没跑完，新的触发会被跳过（日志写一行跳过）。连点请在脚本里写循环，别靠高频触发。\n2. text 条件是把界面文字整个拼起来再匹配，所以「包含」最好写短词。\n3. mem 用 r0 这种写法时，类型跟着结果走；结果被清空后条件会一直不成立，去内存页重搜。\n4. 有启用的规则时，进进程就会自动开始侦听；不想跑就点「全关」或首页「停触发」。\n5. 规则存在 files/tyxy/triggers.txt，备份里是第 7 段，导入是合并、同名自动加 (2)。"},
            {"弹窗挡住悬浮球", "球原本挂在当前界面的窗口上，弹窗是另一个窗口，会盖在球上面。\n\n现在每次弹窗出现，球会挂到弹窗那一层；弹窗关掉，球回到界面。所以：弹窗上面也能点球、也能翻面板。\n\n注意：系统级的弹窗（下拉通知、系统权限框）不在应用进程里，模块管不到。",},
            {"为什么到处都是按钮，不是输入框", "要改的东西大多有规律：数值是加减乘除、日期是今天明天、颜色是那十几个、文字来回就那几句。让你从零敲一遍，慢还容易错。\n\n所以凡是填值的地方，先给能点的：\n· 数字：±1 ±10 ±100 ±1000、×2、×10、满值（取搜索结果最大值）、当前值、随机、清零\n· 文字：剪贴板、现在、今天、明天、昨天、我的词条（点「+ 存为词条」存下来，下次一键填）\n· 颜色：14 个常用色的色块\n\n「满值」是给改金币/血量用的：搜索结果里最大的那个数再往上一点，不容易被判定成异常小值。\n\n按钮只是帮你把串拼好，最后仍然可以自己改文字，改完点确定才生效。",},
            {"弱网、抓包、改包、重放", "网络页从上到下四块：\n\n① 开关：停发包（上行全丢，用来卡上传）、停收包（读挂住，最多 12 秒）\n② 弱网：延时 ms + 抖动 ms + 丢包 % + 限速 KB/s，填完点「应用」。丢包只作用于上行，下行丢包会让 TCP 直接乱序报错，所以没做。「地铁」「2G」是两组现成参数。\n③ 抓包：记录开 / TLS 明文开，最近 300 条，点一条复制十六进制；↑ 的条目可以「重放」到最近那个连接。\n④ 改包：out|in text|hex 查找=>替换，一行一条，多条同时生效。out 改上行，in 改下行。\n\n脚本里也能用：weak(300,120,3,0) 开弱网、weakOff() 关、netCap(1) 开记录、rule(\"out text 500=>99999\") 加改包规则。\n\n限制：只覆盖 Java 层 Socket。WebView 的请求、Unity/UE/基岩版的 C++ 网络层、游戏自己的 UDP，这里都看不到；TLS 明文只对 Java 层 Cipher 有效，native TLS（BoringSSL/Conscrypt native 路径）看不到。抓包是「看和改字节」，不是证书中间人，所以 HTTPS 报文默认是密文。"},
            {"写进去和锁住，为什么必须一起做", "值变得快的游戏，改完再点冻结，中间那一下已经被写回去了。\n\n现在所有入口都是原子的：\n· 内存页每条结果 →「改+锁」\n· 内存页常用值那一排 → 点了就是写+锁\n· 文本页「改并锁定」→ 每 400ms 拉回文字\n· 状态页快捷锁 → 写值并冻结\n\n冻结是每 120ms 回写一次，不是真的把内存设成只读。"},
            {"资源库：换图片、换模型、换任何文件", "1. 资源页「导入资源」，选文件（png、jpg、obj、fbx、json 都行，单个上限 64MB）\n2. 资源存在应用自己的 files/tyxy/res 下，随时取用\n3. 换文件：填目标绝对路径（比如 /sdcard/Android/data/com.mojang.minecraftpe/files/xxx.png），点「替换」\n4. 原文件会自动备份成 xxx.png.tyxybak，点「还原」就回来\n5. apk 里的资源用「挂到 assets 路径」，靠钩 AssetManager.open，重启也生效\n6. 网页里的图：编辑页拾取后，填图片序号点「替换这张图」\n\n限制：native 引擎自己 mmap 读的资源绕不过去；跨域 iframe 里的图也换不了。"},
            {"模板：杀戮光环、自动搭路、发命令", "动作页底部「模板」：\n· 我的世界·杀戮光环：连点攻击 + 左右扫视角，先改 atk 和 swe 坐标\n· 我的世界·自动搭路：按住前进 + 放方块 + 跳，按你的键位改\n· 我的世界·发命令：点聊天框 → type(\"/tp 100 64 100\") → enter()\n· 通用连点、找色点广告、按文字点按钮、改值并锁死、未知值三轮筛\n\n点一下放到脚本页，改坐标就能跑。杀戮光环不知道敌人在哪，它只是盲砍 + 扫视角，站怪堆里才有用。"},
            {"什么能永久生效，什么只是这一次", "永久（重启还在）：\n· assets 替换、文件替换（有备份）\n· 预设、脚本库、动作编排、钩子规则、进程绑定\n· 状态页快捷锁（按包名存）\n\n只管这一次：\n· 编辑页删控件/移动/改文字（视图是运行时的）\n· 网页里改的元素（刷新页面就没了）\n· 内存冻结（进程重启就没了，除非用快捷锁）"},
            {"改金币 / 钻石（不知道数值）", "1. 进「数据」页，点「建快照」。\n2. 回游戏，买一个便宜的东西，让金币变少。\n3. 回面板，点「变了」。\n4. 再买一次，再点「变了」。\n5. 结果只剩几条时，进「内存」页点某一条，改成 999999，再点「冻结」防止被游戏写回去。\n\n注意：数值如果存在服务器上，本地改了会被服务器覆盖，这是正常的。",
            },
            {"改血量 / 攻击（知道大概数值）", "1. 「内存」页选「整数」或「浮点」，输入当前血量，搜索。\n2. 挨一下打，血量变了，回来点「变了」。\n3. 剩几条时，全部改成一个大数：点「批量改」。\n4. 想一直满血：选中那条点「冻结」，或者用「状态」页的「锁血」。\n\n浮点要选「浮点」，选错类型永远搜不到。"},
            {"改界面上的文字", "方法一：「编辑」页开框，选中文字控件，点「改文字」。\n方法二：「文本」页会列出当前界面上所有文字，点一条直接改。\n\n只改显示，不改逻辑；有的界面会自己刷新回去。"},
            {"自动连点 / 挂机", "1. 「动作」页填坐标，点「+ 点击」，之后等 200ms。\n2. 次数填 0（无限），每轮间隔 500。\n3. 点「开始」。\n\n想点好几个按钮：多点写 540,900;700,900 再「+ 同时点」。\n想省电：把间隔调大，或者用「工具」页的变速。"},
            {"自动点广告 / 找色点击", "1. 「动作」页下方有找色（颜色、容差、步长）。\n2. 点「查一次」看能不能找到，找到会告诉你坐标。\n3. 点「找到就点」直接点过去。\n\n脚本写法：if findColor(16711680, 20, 3) == 1 then tapColor(16711680, 20, 3) end\n\n注意：画面是 SurfaceView 的游戏截出来是黑的，取不到色。"},
            {"停止发包（单机断网）", "「网络」页：\n· 「停止发包」：Java 层的 TCP 写操作全部丢掉\n· 「停止收包」：读操作挂住，最多 12 秒\n\n只对走 Java Socket 的流量有效（OkHttp、HttpURLConnection 等）。基岩版 Minecraft 的 UDP、Unity 的原生网络拦不到。"},
            {"用钩子改一个判断", "1. 先「钩子」页写 类名#方法名#log，点应用。\n2. 操作游戏触发一次，看日志里的类名方法名对不对。\n3. 改成 类名#方法名#ret=true 再应用。\n\n常见用法：广告判断、VIP 判断、冷却判断。类没加载会失败，进到那个界面再点一次「应用」。"},
            {"脚本怎么写", "支持 Lua 的一个子集：\nlocal v = 100\nsearch(4, v)\nsleep(400)\nrefine(\"inc\")\neditAll(999999)\nfreezeAll()\n\n循环：for i = 1, 10 do ... end\n判断：if count() > 0 then ... end\n点击：tapH(540, 1200) / longPress(x, y, 800) / swipeH(x1, y1, x2, y2, 300) / multiTap(100, 540,900, 700,900)\n找色：findColor(颜色, 容差, 步长) / tapColor(...) / colorCount(...)\n界面：uiScan() / uiClick(\"开始\") / uiList()\n内存：unknown() / unknownFilter(0) / near(地址, 6)\n暂停：sleep(ms) / sleepRand(200, 500)"},
            {"换手机 / 备份数据", "「工具」页 → 导出：\n· 「导出到文件」会弹系统保存框，选个位置就行（这是修好的写法，不会再出现空文件）\n· 「复制到剪贴板」最稳，粘到备忘录里存着\n· 「存到本机」不需要任何权限，路径会打在下面\n\n导入：「从文件导入」或「从剪贴板导入」。\n\n文件是纯文本 + Base64，可以直接看、直接改。"},
            {"让它自己动手：触发", "新加的「触发」页：条件成立就跑一段脚本，不用你一直点。\n\n1. 点「+ 定时 / + 内存 / + 文字」，起个名字\n2. 条件写一行：time 3 / mem r0 < 10 / text 包含 开始\n3. 脚本写要干的事：click(540,1200)\n4. 回到页面点「开始侦听」\n\n之后就是它自己在跑。命中一次日志多一行，血少了自动喝药、弹窗一出现自动点掉，都是这么写。"}
    };

    static AlertDialog CUR;
    static boolean SHOWING;
    static boolean ADVANCING;
    static boolean AUTO_TRIED;

    static File[] doneFiles(Activity a) {
        java.util.ArrayList<File> v = new java.util.ArrayList<File>();
        try {
            File d = new File(a.getFilesDir(), "tyxy");
            if (!d.exists()) {
                d.mkdirs();
            }
            v.add(new File(d, "guide_done.txt"));
        } catch (Throwable t) {
        }
        try {
            File e = a.getExternalFilesDir(null);
            if (e != null) {
                File d = new File(e, "tyxy");
                if (!d.exists()) {
                    d.mkdirs();
                }
                v.add(new File(d, "guide_done.txt"));
            }
        } catch (Throwable t) {
        }
        v.add(new File("/sdcard/Android/data/com.tyxy.ga/files/tyxy/guide_done.txt"));
        v.add(new File("/sdcard/.tyxy/guide_done.txt"));
        return v.toArray(new File[0]);
    }

    static File doneFile(Activity a) {
        File[] f = doneFiles(a);
        return f.length > 0 ? f[0] : new File(a.getFilesDir(), "guide_done.txt");
    }

    static File global() {
        try {
            File g = new File("/sdcard/tyxy_guide.mk");
            if (g.exists()) {
                return g;
            }
            File g2 = new File(android.os.Environment.getExternalStorageDirectory(), "tyxy_guide.mk");
            if (g2.exists()) {
                return g2;
            }
        } catch (Throwable t) {
        }
        return null;
    }

    public static boolean done(Activity a) {
        if (global() != null) {
            return true;
        }
        try {
            File[] f = doneFiles(a);
            for (int i = 0; i < f.length; i++) {
                if (f[i] != null && f[i].exists()) {
                    return true;
                }
            }
            File d = new File(a.getFilesDir(), "tyxy");
            String[] used = {"book.txt", "struct.txt", "net.txt", "flow.txt", "scripts.txt", "glyphs"};
            for (int i = 0; i < used.length; i++) {
                if (new File(d, used[i]).exists()) {
                    return true;
                }
            }
            return false;
        } catch (Throwable t) {
            return true;
        }
    }

    public static boolean shouldAuto(Activity a) {
        if (AUTO_TRIED) {
            return false;
        }
        AUTO_TRIED = true;
        return !done(a);
    }

    public static void mark(Activity a) {
        java.io.FileOutputStream gf = null;
        try {
            gf = new FileOutputStream("/sdcard/tyxy_guide.mk", false);
            gf.write("1".getBytes("UTF-8"));
            gf.flush();
        } catch (Throwable t) {
        } finally {
            try {
                if (gf != null) {
                    gf.close();
                }
            } catch (Throwable e) {
            }
        }
        File[] f = doneFiles(a);
        for (int i = 0; i < f.length; i++) {
            File x = f[i];
            if (x == null) {
                continue;
            }
            File d = x.getParentFile();
            if (d != null && !d.exists()) {
                d.mkdirs();
            }
            java.io.FileOutputStream fo = null;
            try {
                fo = new FileOutputStream(x);
                fo.write("1".getBytes("UTF-8"));
                fo.flush();
            } catch (Throwable t) {
            } finally {
                try {
                    if (fo != null) {
                        fo.close();
                    }
                } catch (Throwable e) {
                }
            }
        }
    }

    static int dp(Activity a, int v) {
        return (int) (a.getResources().getDisplayMetrics().density * v + 0.5f);
    }

    static TextView pill(Activity a, String s, int bg, int fg, View.OnClickListener l) {
        TextView t = new TextView(a);
        t.setText(s);
        t.setTextSize(13);
        t.setTextColor(fg);
        t.setGravity(android.view.Gravity.CENTER);
        t.setPadding(dp(a, 16), dp(a, 9), dp(a, 16), dp(a, 9));
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(bg);
        g.setCornerRadius(dp(a, 12));
        t.setBackground(g);
        if (l != null) {
            t.setOnClickListener(l);
        }
        return t;
    }

    static void card(Activity a, String kicker, String title, String text, String[] names, Runnable[] acts) {
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(a, 18), dp(a, 16), dp(a, 18), dp(a, 12));
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(0xFF0C1620);
        bg.setCornerRadius(dp(a, 18));
        bg.setStroke(dp(a, 1), 0xFF20384A);
        root.setBackground(bg);

        if (kicker != null && kicker.length() > 0) {
            TextView k = new TextView(a);
            k.setText(kicker);
            k.setTextSize(10);
            k.setTextColor(0xFF4CE0B3);
            k.setLetterSpacing(0.12f);
            root.addView(k);
        }

        TextView t = new TextView(a);
        t.setText(title);
        t.setTextSize(19);
        t.setTextColor(0xFFFFFFFF);
        t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        t.setPadding(0, dp(a, 6), 0, dp(a, 8));
        root.addView(t);

        TextView b = new TextView(a);
        b.setText(text);
        b.setTextSize(13);
        b.setTextColor(0xFFD6E4EF);
        b.setLineSpacing(dp(a, 6), 1f);
        b.setTextIsSelectable(true);
        b.setMovementMethod(new ScrollingMovementMethod());
        ScrollView sv = new ScrollView(a);
        sv.addView(b);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout bar = new LinearLayout(a);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(android.view.Gravity.END);
        bar.setPadding(0, dp(a, 12), 0, 0);
        for (int i = 0; i < names.length; i++) {
            final Runnable r = acts[i];
            boolean main = i == names.length - 1;
            TextView p = pill(a, names[i], main ? 0xFF4CE0B3 : 0x1AFFFFFF, main ? 0xFF06231B : 0xFFCFE0EC, new View.OnClickListener() {
                public void onClick(View v) {
                    if (r != null) {
                        r.run();
                    }
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.leftMargin = dp(a, 8);
            bar.addView(p, lp);
        }
        root.addView(bar);

        try {
            if (CUR != null && CUR.isShowing()) {
                CUR.dismiss();
            }
        } catch (Throwable t0) {
        }
        final AlertDialog d = new AlertDialog.Builder(a).setView(root).create();
        CUR = d;
        d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            public void onDismiss(android.content.DialogInterface di) {
                boolean next = ADVANCING;
                ADVANCING = false;
                if (CUR == d) {
                    CUR = null;
                    if (!next) {
                        SHOWING = false;
                    }
                }
            }
        });
        try {
            if (d.getWindow() != null) {
                d.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0x00000000));
            }
        } catch (Throwable t2) {
        }
        d.show();
        SHOWING = true;
        final AlertDialog fd = d;
        for (int i = 0; i < acts.length; i++) {
            if (acts[i] == null) {
                continue;
            }
            final Runnable orig = acts[i];
            acts[i] = new Runnable() {
                public void run() {
                    ADVANCING = true;
                    try {
                        fd.dismiss();
                    } catch (Throwable t3) {
                    }
                    orig.run();
                    ADVANCING = false;
                }
            };
        }
        for (int i = 0; i < bar.getChildCount(); i++) {
            final int idx = i;
            bar.getChildAt(i).setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    Runnable r = acts[idx];
                    if (r != null) {
                        r.run();
                    }
                }
            });
        }
    }

    public static void show(final Activity a) {
        if (a == null || a.isFinishing()) {
            return;
        }
        if (SHOWING) {
            return;
        }
        SHOWING = true;
        step(a, 0);
    }

    static void step(final Activity a, final int i) {
        if (i >= STEPS.length) {
            mark(a);
            return;
        }
        final boolean last = i == STEPS.length - 1;
        String[] names;
        Runnable[] acts;
        if (i == 0) {
            names = new String[]{"跳过", "下一步"};
            acts = new Runnable[]{new Runnable() {
                public void run() {
                    mark(a);
                }
            }, new Runnable() {
                public void run() {
                    step(a, i + 1);
                }
            }};
        } else if (last) {
            names = new String[]{"上一步", "开始用"};
            acts = new Runnable[]{new Runnable() {
                public void run() {
                    step(a, i - 1);
                }
            }, new Runnable() {
                public void run() {
                    mark(a);
                }
            }};
        } else {
            names = new String[]{"跳过", "上一步", "下一步"};
            acts = new Runnable[]{new Runnable() {
                public void run() {
                    mark(a);
                }
            }, new Runnable() {
                public void run() {
                    step(a, i - 1);
                }
            }, new Runnable() {
                public void run() {
                    step(a, i + 1);
                }
            }};
        }
        StringBuilder k = new StringBuilder();
        k.append("新手导航  ").append(i + 1).append(" / ").append(STEPS.length);
        for (int x = 0; x < STEPS.length && x < 20; x++) {
            k.append(x == i ? "  ●" : "  ○");
        }
        card(a, k.toString(), STEPS[i][0], STEPS[i][1], names, acts);
    }

    public static void doc(final Activity a, final int i) {
        if (i < 0 || i >= DOCS.length) {
            return;
        }
        card(a, "教程 " + (i + 1) + " / " + DOCS.length, DOCS[i][0], DOCS[i][1], new String[]{"知道了"}, new Runnable[]{new Runnable() {
            public void run() {
            }
        }});
    }

    public static String titles() {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < DOCS.length; i++) {
            b.append(i + 1).append(". ").append(DOCS[i][0]).append('\n');
        }
        return b.toString();
    }
}
package com.tyxy.ga;

public class Tpl {

    public static final String[][] T = {
            {"我的世界·杀戮光环", "连点攻击 + 来回扫视角。它不知道敌人在哪，靠的是你站在怪堆里一直砍，角度自己调。先改 atk 和 swe 两个坐标。",
                    "local atk = {x=1900, y=980}\nlocal swe = {x1=1650, x2=2000, y=760}\nfor i = 1, 100000 do\n  tapH(atk.x, atk.y)\n  swipeH(swe.x1, swe.y, swe.x2, swe.y, 260)\n  swipeH(swe.x2, swe.y, swe.x1, swe.y, 260)\n  sleep(40)\nend"},
            {"我的世界·自动搭路", "按住前进 + 定时跳/放方块。place 是放置键，jump 是跳跃键，按你自己的键位改。",
                    "local fwd = {x=1500, y=900}\nlocal place = {x=1900, y=1100}\nlocal jump = {x=1850, y=1250}\nfor i = 1, 2000 do\n  longPress(fwd.x, fwd.y, 900)\n  tapH(place.x, place.y)\n  sleep(100)\n  tapH(jump.x, jump.y)\n  sleep(120)\nend"},
            {"我的世界·发命令", "点聊天框 → 填入 /tp 100 64 100 → 回车。命令可以用 type() 直接打进输入框。",
                    "local chat = {x=760, y=160}\ntapH(chat.x, chat.y)\nsleep(500)\ntype(\"/tp 100 64 100\")\nsleep(400)\nenter()\nsleep(800)"},
            {"通用·连点挂机", "固定点一下、等一会儿，跑一万轮。坐标换成你的「领取」「再来一次」。",
                    "for i = 1, 10000 do\n  tapH(540, 1500)\n  sleepRand(800, 1400)\nend"},
            {"通用·找色点广告", "屏幕上出现指定颜色就点它，没有就等着。颜色先用「动作页-找色」试出来。",
                    "for i = 1, 200 do\n  if findColor(16776960, 24, 3) == 1 then\n    tapColor(16776960, 24, 3)\n    sleep(1500)\n  end\n  sleep(300)\nend"},
            {"通用·识别文字点按钮", "按界面上的文字点，不依赖坐标，改分辨率也能用。",
                    "for i = 1, 50 do\n  if uiClick(\"领取\") == 1 then\n    sleep(1000)\n  end\n  if uiClick(\"确定\") == 1 then\n    sleep(400)\n  end\n  sleep(500)\nend"},
            {"通用·改值并锁死", "搜到之后一次写值并冻结，值被游戏改写也会被拉回来。",
                    "search(4, 100)\nsleep(400)\nrefine(\"inc\")\neditAll(999999)\nfreezeAll()\nlog(\"锁住 \")\nlog(count())"},
            {"通用·未知值三轮筛", "完全不知道数值时用：建快照 → 回游戏动一下 → 筛变化，重复三轮。",
                    "unknown()\nsleep(1000)\nlog(\"回去动一下，再执行下一行\")\nsleep(5000)\nunknownFilter(0)\nunknownFilter(1)\nlog(count())"}
    };

    public static String code(int i) {
        return T[i][2];
    }
}
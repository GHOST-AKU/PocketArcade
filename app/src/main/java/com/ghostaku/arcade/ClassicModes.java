package com.ghostaku.arcade;

/** Shared by both orientations so rules, records and mode ordering stay in sync. */
final class ClassicModes {
  final String title, summary, tip, label;

  private ClassicModes(String title, String summary, String tip, String label) {
    this.title = title;
    this.summary = summary;
    this.tip = tip;
    this.label = label;
  }

  private static final ClassicModes[] PONG = {
    new ClassicModes("七分对决", "人机对打，先得 7 分获胜", "甩拍或用拍边击球，打出弧线。", "FIRST TO 7"),
    new ClassicModes("回墙训练", "接回 30 球过关，漏掉 3 球结束", "反弹墙会改变球路，连续回球会加速。", "RALLY 30"),
    new ClassicModes("金门双分", "穿过移动金门直接得分，计 2 分", "双方都能拿双分，先得 7 分获胜。", "GATE X2")
  };
  private static final ClassicModes[] SNAKE = {
    new ClassicModes("环游果园", "四边互通，吃得越多跑得越快", "可连续输入两次转向，避开自己的身体。", "WRAP"),
    new ClassicModes("黄金时刻", "75 秒抢分，每 3 颗出现一颗金苹果", "5 秒内吃到金苹果，得 3 分并加时 3 秒。", "GOLD"),
    new ClassicModes("换头接力", "吃完苹果首尾互换，集齐 15 颗过关", "蓝色箭头标出下一次领跑的方向。", "RELAY")
  };
  private static final ClassicModes[] BREAKER = {
    new ClassicModes("经典清场", "3 条命，击碎全部 48 块砖", "用挡板边缘接球可以改变反弹角度。", "BREAK OUT"),
    new ClassicModes("连锁爆破", "引爆炸弹砖，连续清空 3 关", "炸弹会引爆相邻八格，过关补 1 球。", "BLAST"),
    new ClassicModes("核心攻坚", "击破全部星核即可过关，共 3 关", "白条代表护甲。星核需要 3 击，过关补 1 球。", "CORE")
  };

  static boolean supports(int game) { return game == 3 || game == 5 || game == 6; }

  static ClassicModes get(int game, int mode) {
    switch (game) {
      case 3: return PONG[mode];
      case 5: return SNAKE[mode];
      case 6: return BREAKER[mode];
      default: throw new IllegalArgumentException("No classic selector for " + game);
    }
  }

  static String key(int game, int mode) {
    return "best" + game + (mode == 0 ? "" : "_" + mode);
  }

  static void select(MainActivity.Arcade v) {
    int game = v.setup, accent = v.colors[game];
    boolean wide = v.wide;
    float x = wide ? 220 : 24, y = wide ? 93 : 176;
    v.marquee.banner(v, game, x, y, 352, 105);
    for (int i = 0; i < 3; i++) {
      ClassicModes item = get(game, i);
      if (!wide) {
        v.modeCard(i, 302 + i * 92, item.title, item.summary);
        continue;
      }
      int id = i, top = 93 + i * 108;
      int tint = i == v.mode ? accent : v.edge;
      v.frame(-170, top, 354, 94, tint);
      if (i == v.mode) v.rect(-169, top+1, 5, 92, tint);
      v.text(item.title, -151, top+38, 21, i == v.mode ? accent : v.ink);
      v.led.label(v.c, "0" + (i+1), 137, top+22, 2, i == v.mode ? accent : v.muted);
      v.text(item.summary, -151, top+69, 14, v.muted);
      v.hits.add(v.new Hit(-170, top, 354, 94, () -> { v.mode = id; v.fx(Feedback.SELECT); }));
    }
    ClassicModes choice = get(game, v.mode);
    float top = wide ? 229 : 586;
    v.text(choice.tip, x+2, top+20, 14, v.ink);
    v.led.label(v.c, choice.label, x+2, top+50, 2.2f, accent);
    v.mono("BEST  " + v.prefs.getInt(key(game, v.mode), 0), x+213, top+65, 16, accent);
    if (wide) {
      v.text(game == 5 ? "四边互通，撞到自己结束。" : "按住方向键移动，滑动微调。", x+2, top+120, 15, v.muted);
      v.button("开始游戏  ▶", x, 409, 352, 72, v.lime, () -> { v.fx(Feedback.SELECT); v.start(game); });
    }
  }
}

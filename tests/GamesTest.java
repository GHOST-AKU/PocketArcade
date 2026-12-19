package com.ghostaku.arcade;

import java.util.*;

public final class GamesTest {
  static int checks;

  static void check(boolean value, String name) {
    checks++;
    if (!value) throw new AssertionError(name);
  }

  static void snakeModes() {
    // Direction order is up, right, down, left. Check both seams in every mode.
    int[] from = {5, 31, 276, 16}, to = {277, 16, 4, 31};
    for (int mode = 0; mode < 3; mode++) {
      for (int d = 0; d < 4; d++) {
        Games.Snake snake = new Games.Snake(mode);
        snake.begin(d);
        snake.body.clear();
        snake.body.add(from[d]);
        snake.food = 0;
        snake.tick();
        check(snake.wrapped && !snake.over && snake.body.getFirst() == to[d],
            "all four edges wrap without changing lane");
      }
    }
    Games.Snake s = new Games.Snake();
    s.body.clear();
    s.body.addAll(Arrays.asList(31, 15, 0, 16, 17));
    s.food = 35;
    s.tick();
    check(s.over && !s.won, "wrapped head collides with body");
    s = new Games.Snake();
    s.body.clear();
    s.body.addAll(Arrays.asList(31, 15, 0, 16));
    s.food = 35;
    s.tick();
    check(!s.over && s.body.getFirst() == 16, "wrapped move onto vacated tail is legal");

    s = new Games.Snake(Games.Snake.GOLD);
    s.body.clear();
    s.body.addAll(Arrays.asList(29, 28, 27));
    s.food = 30;
    s.tick();
    s.food = 31;
    s.tick();
    check(s.goldTime == 5 && s.score == 2, "third fruit is gold");
    s.elapse(2);
    s.food = 16;
    s.tick();
    check(s.wrapped && s.score == 5 && s.seconds == 76 && s.body.size() == 6,
        "golden fruit across seam grows once and adds three seconds");
    s.goldTime = 5;
    s.elapse(5);
    s.food = 17;
    s.tick();
    check(s.score == 6 && s.seconds == 71, "gold expires into regular apple");
    s.elapse(71);
    check(s.timedOut && s.over && !s.won, "time attack ends at zero");
    s = new Games.Snake(Games.Snake.RELAY);
    s.body.clear();
    s.body.addAll(Arrays.asList(17, 16, 31));
    s.food = 18;
    s.tick();
    check(s.body.getFirst() == 31 && s.heading() == 3, "relay reads tail heading across seam");
    s.food = 30;
    s.tick();
    check(s.body.getFirst() == 18 && s.heading() == 1, "relay switches back");
    Games.Snake vertical = new Games.Snake(Games.Snake.RELAY);
    vertical.body.clear();
    vertical.body.addAll(Arrays.asList(24, 8, 280));
    vertical.food = 25;
    vertical.tick();
    check(vertical.body.getFirst() == 280 && vertical.heading() == 0, "relay crosses vertical seam");
    s.eaten = 14;
    s.food = 19;
    s.tick();
    check(s.over && s.won && s.food == -1, "fifteenth relay apple wins");
  }

  static void pongModes() {
    Games.Pong p = new Games.Pong(Games.Pong.GATE);
    p.serve = 0;
    p.y = 281;
    p.vy = -200;
    p.tick(.01f);
    check(p.doubled, "gate arms a two-point shot");
    p.y = 75;
    p.tick(.01f);
    check(!p.doubled && p.vy > 0, "a return cancels double points");
    p.score = 6;
    p.y = 281;
    p.vy = -200;
    p.tick(.01f);
    p.y = 1;
    p.tick(.01f);
    check(p.score == 8 && p.over && p.won(), "double shot can win past seven");
    p = new Games.Pong(Games.Pong.GATE);
    p.serve = 0;
    p.y = 279;
    p.tick(.01f);
    p.y = 559;
    p.tick(.01f);
    check(p.enemy == 2 && !p.doubled, "both players can score double");
    p = new Games.Pong(Games.Pong.RALLY);
    p.serve = 0;
    p.x = 34;
    p.vy = -190;
    p.y = 75;
    p.tick(.01f);
    check(p.vy > 0 && p.score == 0, "full wall returns off-center ball");
    p.x = 180;
    p.y = 485;
    p.score = 29;
    p.tick(.01f);
    check(p.score == 30 && p.over && p.won(), "thirty returns win");
    p = new Games.Pong(Games.Pong.RALLY);
    for (int i = 1; i <= 3; i++) {
      p.serve = 0;
      p.y = 559;
      p.tick(.01f);
      check(p.enemy == i && p.over == (i == 3) && !p.won(), "three misses end rally");
    }
  }

  // Aim a real collision at the center of the chosen brick.
  static void strike(Games.Breaker b, int r, int c) {
    b.x = 28 + c * 43;
    b.y = 43 + r * 27;
    b.vx = 0;
    b.vy = -260;
    b.tick(.001f);
  }

  static void breakerModes() {
    for (int mode = 1; mode <= 2; mode++) {
      Games.Breaker b = new Games.Breaker(mode);
      for (int stage = 1; stage <= 3; stage++) {
        check(b.stage == stage && b.ready && b.lives == 2 + stage && b.launch(), "new stage serve");
        int targets = b.remaining, before = b.score;
        if (mode == Games.Breaker.BLAST) {
          boolean exploded = false;
          for (int r = 0; r < 6 && !exploded; r++)
            for (int c = 0; c < 8; c++) if (b.special[r][c]) {
              strike(b, r, c);
              exploded = true;
              break;
            }
          check(exploded && b.remaining < targets - 1 && b.score - before == 10 * (targets - b.remaining),
              "blast destroys neighbors and counts each brick once");
        } else {
          int col = stage - 1;
          strike(b, 1, col);
          strike(b, 1, col);
          check(b.bricks[1][col] && b.remaining == targets && b.score - before == 10,
              "armor absorbs first two hits");
        }
        for (int r = 0; r < 6; r++) for (int c = 0; c < 8; c++) {
          if (mode == Games.Breaker.CORE && !b.special[r][c]) continue;
          for (int k = 0; k < 3 && b.bricks[r][c] && !b.over && !b.ready; k++) strike(b, r, c);
        }
        check(stage == 3 ? b.won && b.over : b.stage == stage + 1 && !b.over, "three-stage progression");
      }
      if (mode == Games.Breaker.CORE) check(b.bricks[2][2], "can leave non-core bricks intact");
    }
  }

  static int filled(int[][] board) {
    int n = 0;
    for (int[] row : board) for (int v : row) if (v > 0) n++;
    return n;
  }

  public static void main(String[] args) {
    Games.Blocks b = new Games.Blocks();
    Set<Integer> types = new HashSet<>();
    for (int i = 0; i < 7; i++) {
      types.add(b.type);
      b.spawn();
    }
    check(types.size() == 7, "seven bag");
    b.type = 0;
    b.piece = new int[][] {{0, 0}, {1, 0}, {2, 0}, {3, 0}};
    b.x = 0;
    b.y = 19;
    Arrays.fill(b.board[19], 1);
    Arrays.fill(b.board[19], 0, 4, 0);
    b.lock();
    check(b.lines == 1 && b.score == 100 && filled(b.board) == 0, "line and score");
    Games.Blocks free = new Games.Blocks(true);
    for (int i = 0; i < 7; i++) {
      free.choose(i);
      check(free.type == i, "selected piece");
    }
    free.tick();
    check(free.y == 1, "custom gravity");
    for (int i = 1; i < 19; i++) free.tick();
    check(filled(free.board) == 4 && free.type == 6 && free.y == 0, "auto lock and respawn");
    check(free.undo() && filled(free.board) == 0, "undo automatic lock");
    free.choose(1);
    free.move(-1, 0);
    check(free.drop() && filled(free.board) == 4 && free.type == 1, "manual drop and sticky piece");
    int placed = free.score;
    check(
        placed > 0 && free.undo() && filled(free.board) == 0 && free.score == 0 && free.x == 2,
        "sandbox undo restores board, score and piece");
    free.board[0][5] = 1;
    free.choose(1);
    free.tick();
    check(filled(free.board) == 1, "blocked spawn cannot overwrite the board");
    check(free.blocked && !free.over && !free.drop(), "sandbox blocked spawn is recoverable");
    check(free.move(-1, 0) && !free.blocked, "sandbox can move around blockage");
    for (int mode = 0; mode < 3; mode++) {
      Games.Match m = new Games.Match(mode, true);
      check(!m.any() && m.hasMove(), "stable legal starting board");
      int[] h = m.hint();
      check(h != null && m.items[0] == 2 && m.moves == 30, "hint cost");
      check(
          m.play(h[0], h[1], h[2], h[3]) && m.score >= 30 && !m.any(),
          "hint identifies legal swap");
      check(m.moves == (mode == 0 ? 29 : 30), "mode-specific move consumption");
      int before = m.score, moves = m.moves;
      check(
          m.bomb(0, 0) && m.score >= before + 40 && m.items[1] == 1 && m.moves == moves,
          "edge bomb and tool consumption");
      check(
          m.shuffleTool() && m.items[2] == 1 && m.hasMove() && !m.any() && m.moves == moves,
          "shuffle stable board");
      m.tick(90.1);
      check(m.over == (mode == 1), "only timer mode expires");
    }
    Games.Match steps = new Games.Match(0, false);
    check(
        steps.hint() == null && !steps.bomb(3, 4) && !steps.shuffleTool(), "tools can be disabled");
    steps.moves = 1;
    int[] legal = steps.findMove();
    check(
        steps.play(legal[0], legal[1], legal[2], legal[3]) && steps.over && steps.moves == 0,
        "last valid move resolves before end");
    for (int[] config : new int[][] {{9, 9, 10}, {16, 6, 87}, {6, 16, 32}, {16, 16, 247}}) {
      Games.Mines m = new Games.Mines(config[0], config[1], config[2]);
      m.flag(0, 0);
      check(!m.reveal(0, 0) && !m.placed, "flag protects untouched board");
      m.reveal(2, 3);
      check(m.count(2, 3) == 0 && m.open[3][2] && (!m.over || m.won), "protected center halo");
      int n = 0;
      for (boolean[] row : m.mines) for (boolean mine : row) if (mine) n++;
      check(n == config[2], "exact custom mine count");
      m.flag(0, 0);
      for (int y = 0; y < m.height; y++)
        for (int x = 0; x < m.width; x++) if (!m.mines[y][x]) m.reveal(x, y);
      check(m.won && m.revealed == m.safeCount(), "custom board win");
    }
    Games.Mines m = new Games.Mines(6, 6, 1);
    m.placed = true;
    m.mines[1][1] = true;
    m.open[2][2] = true;
    m.revealed = 1;
    m.flag(1, 1);
    check(
        m.reveal(2, 2) && m.open[3][3] && m.open[1][2] && (!m.over || m.won),
        "chord reveals correct neighbors");
    Games.Mines wrong = new Games.Mines(6, 6, 1);
    wrong.placed = true;
    wrong.mines[1][1] = true;
    wrong.open[2][2] = true;
    wrong.revealed = 1;
    wrong.flag(2, 1);
    wrong.reveal(2, 2);
    check(wrong.over && !wrong.won, "incorrect chord can hit a mine");
    Games.Pong p = new Games.Pong();
    p.serve = 0;
    p.x = 208;
    p.y = 485;
    p.vx = 0;
    p.vy = 200;
    p.tick(.02f);
    check(p.bounces == 1 && p.vy < 0 && p.spin > 1, "edge impact generates spin");
    float oldSpin = p.spin, oldAngle = p.angle, oldVx = p.vx;
    p.tick(.15f);
    check(
        p.spin < oldSpin && p.angle != oldAngle && p.vx > oldVx,
        "spin decays, animates and curves trajectory");
    Games.Pong left = new Games.Pong();
    left.serve = 0;
    left.x = 152;
    left.y = 485;
    left.vx = 0;
    left.vy = 200;
    left.tick(.02f);
    check(left.spin < 0, "opposite edge produces opposite spin");
    Games.Pong moving = new Games.Pong();
    moving.serve = 0;
    moving.aim(260);
    moving.y = 485;
    moving.vx = 0;
    moving.vy = 200;
    moving.tick(.008f);
    check(moving.spin > 12, "moving paddle imparts side spin");
    p.score = 6;
    p.y = -2;
    p.vy = -200;
    p.tick(.01f);
    check(p.over && p.score == 7 && p.spin == 0, "seven-point scoring resets spin");
    Games.Snake s = new Games.Snake();
    int head = s.body.peekFirst();
    s.turn(3);
    s.food = head + 1;
    s.tick();
    check(
        s.body.peekFirst() == head + 1 && s.body.size() == 4 && s.score == 1,
        "snake eats and rejects reversal");
    s.food = 0;
    for (int i = 0; i < 20; i++) s.tick();
    check(!s.over && s.body.getFirst() == head + 5, "snake survives a complete lap");
    snakeModes();
    pongModes();
    breakerModes();
    s = new Games.Snake();
    s.food = 0;
    s.begin(0);
    s.turn(2);
    s.turn(3);
    s.tick();
    check(s.body.peekFirst() == head - Games.Snake.WIDTH, "first turn survives rapid input");
    s.tick();
    check(s.body.peekFirst() == head - Games.Snake.WIDTH - 1, "second turn follows next tick");
    s = new Games.Snake();
    int tail = s.body.peekLast();
    s.begin(3);
    s.tick();
    check(!s.over && s.body.peekFirst() == tail - 1, "start left without reversing into body");
    Games.Breaker k = new Games.Breaker();
    k.aim(110);
    check(k.x == 110 && k.launch() && !k.ready, "aim and launch");
    k.x = 18;
    k.y = 198;
    k.vx = 0;
    k.vy = -260;
    k.tick(.03f);
    check(!k.bricks[5][0] && k.score == 10 && k.vy > 0, "brick collision and score");
    k.x = 200;
    k.y = 511;
    k.vx = 0;
    k.vy = 200;
    k.tick(.01f);
    check(k.lives == 2 && k.ready && !k.over, "miss loses life and resets serve");
    for (boolean[] row : k.bricks) Arrays.fill(row, false);
    k.bricks[0][0] = true;
    k.remaining = 1;
    k.score = 470;
    k.launch();
    k.x = 18;
    k.y = 63;
    k.vx = 0;
    k.vy = -260;
    k.tick(.03f);
    check(k.over && k.won && k.score == 480, "last brick wins");
    System.out.println("PASS: " + checks + " checks");
  }
}

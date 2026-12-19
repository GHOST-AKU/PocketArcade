package com.ghostaku.arcade;

import java.util.ArrayDeque;

/** Record each collapse before the next chain mutates the board. All times in seconds. */
final class MatchPlayback implements Games.Match.Waves {
  static final float SWAP = .15f, POP = .24f, DROP = .25f;
  static final class Wave {
    final int[][] before = new int[8][8], after = new int[8][8];
    final int[][] distance = new int[8][8];
    final boolean[][] hit;
    final int chain, target, charge, completed, score;
    final boolean discharge;
    int points;
    boolean burst;

    Wave(Games.Match game, boolean[][] hit, boolean discharge) {
      this.hit = hit;
      this.discharge = discharge;
      chain = game.lastChain;
      target = game.target;
      charge = Math.min(game.charge, Games.Match.CAPACITY);
      completed = game.completed;
      score = game.score;
      copy(game.board, before);
      for (int x = 0; x < 8; x++) {
        int dest = 7;
        for (int y = 7; y >= 0; y--)
          if (!hit[y][x]) {
            distance[dest][x] = dest - y;
            dest--;
          }
        // New gems enter the board in order, one cell apart.
        for (int y = 0; y <= dest; y++) distance[y][x] = dest + 1;
      }
    }
  }

  private final ArrayDeque<Wave> waves = new ArrayDeque<>();
  private final int[][] original = new int[8][8];
  int fromX, fromY, toX, toY, initialCharge;
  boolean swapping, rejected;
  float time;

  static void copy(int[][] src, int[][] dst) {
    for (int y = 0; y < 8; y++) System.arraycopy(src[y], 0, dst[y], 0, 8);
  }

  void swap(Games.Match game, int x, int y, int a, int b) {
    copy(game.board, original);
    initialCharge = game.charge;
    fromX = x;
    fromY = y;
    toX = a;
    toY = b;
    swapping = true;
    rejected = false;
    time = 0;
  }

  public void clearing(Games.Match game, boolean[][] hit, boolean discharge) {
    waves.addLast(new Wave(game, hit, discharge));
  }

  public void filled(Games.Match game) {
    Wave wave = waves.getLast();
    copy(game.board, wave.after);
    wave.points = game.score - wave.score;
  }

  boolean busy() { return swapping || !waves.isEmpty(); }
  Wave current() { return waves.peekFirst(); }

  int[][] board(Games.Match game) {
    if (swapping) return original;
    Wave wave = current();
    return wave == null ? game.board : time < POP ? wave.before : wave.after;
  }

  float swapProgress() {
    float t = time / SWAP;
    if (t > 1) t = 2 - t;
    return t * t * (3 - 2 * t);
  }

  void advance(float dt) {
    if (!busy()) return;
    time += dt;
    if (swapping) {
      if (time >= (rejected ? 2 * SWAP : SWAP)) {
        swapping = false;
        time = 0;
      }
    } else if (time >= POP + DROP) {
      waves.removeFirst();
      time = 0;
    }
  }
}

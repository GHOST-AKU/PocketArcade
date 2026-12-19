package com.ghostaku.arcade;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import java.util.*;

public class MainActivity extends Activity {
  private Arcade view;

  @Override
  public void onCreate(Bundle state) {
    super.onCreate(state);
    setVolumeControlStream(android.media.AudioManager.STREAM_MUSIC);
    getWindow().setStatusBarColor(0xff101425);
    getWindow().setNavigationBarColor(0xff101425);
    if (android.os.Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
    else
      getWindow()
          .getDecorView()
          .setSystemUiVisibility(
              View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                  | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                  | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    view = new Arcade(this);
    setContentView(view);
  }

  @Override
  protected void onPause() {
    super.onPause();
    view.active = false;
    view.pause();
    view.save();
    view.feedback.stop();
  }

  @Override
  protected void onResume() {
    super.onResume();
    view.active = true;
    view.effects.setEnabled(view.motion);
    view.last = 0;
    view.invalidate();
  }

  @Override
  protected void onDestroy() {
    view.feedback.release();
    super.onDestroy();
  }

  @Override
  public void onBackPressed() {
    if (view.confirmation != null) view.cancelConfirmation();
    else if (view.setup != 0) {
      view.effects.clear();
      view.setup = 0;
      view.invalidate();
    } else if (view.game != 0) view.askHome();
    else super.onBackPressed();
  }

  final class Arcade extends View {
    final int bg = 0xff101425,
        panel = 0xff1c2237,
        deep = 0xff0b101e,
        edge = 0xff373e5b,
        ink = 0xfffff2d4,
        muted = 0xffaebad0,
        lime = 0xffddf678;
    final int[] colors = {
      0, 0xff71dfec, 0xffffcf6f, 0xffc2a6fa, 0xffc9ec6c, 0xfffb91aa, 0xff8bafff, 0xffffa474, FoxFestival.RED
    };
    final String[] names = {"", "俄罗斯方块", "宝石三消", "乒乓对决", "扫雷", "贪吃蛇", "打砖块", "星鲸邮差", "街机弹球"};
    final String[] en = {"", "BLOCKS", "MATCH", "PONG", "MINES", "SNAKE", "BREAKER", "MAIL", "PINBALL"};
    final String[] subs = {
      "", "经典 / 自定义", "限步 / 限时 / 接力 / 无限", "七分 / 回墙 / 金门", "经典 / 自定义", "环游 / 黄金 / 接力", "清场 / 爆破 / 星核", "十站远征 / 分支航线", "星环围城 / 狐火灯市"
    };
    final Typeface bold = Typeface.create("sans-serif", Typeface.BOLD);
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    Canvas c;
    float scale, offsetX, offsetY;
    boolean wide;
    final ClassicDeck deck = new ClassicDeck(this);
    float halfWidth;

    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH) {
      super.onSizeChanged(w,h,oldW,oldH);
      hits.clear();
      deck.release();
      deck.beginFrame();
      boardTouch=false;
      last=0;
      effects.clear();
      if(festival!=null) festival.release();
    }
    void dimScreen() {
      rect(-offsetX/scale,-offsetY/scale,getWidth()/scale,getHeight()/scale,0xe80b101e);
    }
    int game, setup, sx = -1, sy = -1, mode, cols = 9, rows = 9, mineCount = 10;
    boolean paused, active = true, flagMode, resultSaved, powers = true, sound, haptic;
    int[] hint;
    float downX, downY, fall, elapsed, messageTime;
    long last;
    String message = "";
    final ArrayList<Hit> hits = new ArrayList<>();
    Games.Blocks blocks;
    Games.Match match;
    MatchPlayback playback;
    int armed = -1, aimX = -1, aimY = -1;
    Games.Mines mines;
    Games.Pong pong;
    Games.Snake snake;
    Games.Breaker breaker;
    StarPost post;
    FoxFestival festival;
    final SharedPreferences prefs;
    final Feedback feedback;
    final ArcadeEffects effects = new ArcadeEffects();
    boolean motion;

    class Hit {
      final float x, y, w, h;
      final Runnable run;

      Hit(float x, float y, float w, float h, Runnable run) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
        this.run = run;
      }

      boolean contains(float a, float b) {
        return a >= x && a < x + w && b >= y && b < y + h;
      }
    }

    Arcade(Context context) {
      super(context);
      prefs = context.getSharedPreferences("records", 0);
      sound = prefs.getBoolean("sound", true);
      haptic = prefs.getBoolean("haptic", true);
      cols = prefs.getInt("cols", 9);
      rows = prefs.getInt("rows", 9);
      mineCount = prefs.getInt("mines", 10);
      powers = prefs.getBoolean("powers", true);
      feedback = new Feedback(context);
      motion = prefs.getBoolean("motion", true);
      effects.setEnabled(motion);
      setFocusable(true);
      setContentDescription("口袋街机，八款离线游戏");
      setOnApplyWindowInsetsListener(
          (v, insets) -> {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
              android.graphics.Insets i =
                  insets.getInsets(
                      WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
              setPadding(i.left, i.top, i.right, i.bottom);
            } else
              setPadding(
                  insets.getSystemWindowInsetLeft(),
                  insets.getSystemWindowInsetTop(),
                  insets.getSystemWindowInsetRight(),
                  insets.getSystemWindowInsetBottom());
            return insets;
          });
    }

    void fx(int type) {
      if (active) feedback.play(this, type, sound, haptic);
    }

    void pause() {
      deck.release();
      if (festival != null) festival.release();
      aimX = aimY = -1;
      boardTouch = false;
      effects.clear();
      if (game != 0 && !over()) {
        paused = true;
        if (active) effects.sweep(55, 268, 290, 4, colors[game]);
      }
    }

    Runnable confirmation;
    String question, detail, accept;
    boolean wasPaused;

    void confirm(String title, String note, String action, Runnable run) {
      wasPaused = paused;
      pause();
      boardTouch = false;
      hits.clear();
      question = title;
      detail = note;
      accept = action;
      confirmation = run;
      invalidate();
    }

    void cancelConfirmation() {
      confirmation = null;
      hits.clear();
      resume(wasPaused);
    }

    void drawConfirmation() {
      dimScreen();
      hits.clear();
      frame(33, 267, 334, 280, colors[game]);
      text(question, 55, 329, 26, ink);
      text(detail, 55, 377, 14, muted);
      button("取消", 55, 420, 290, 50, lime, this::cancelConfirmation);
      button(accept, 55, 483, 290, 50, panel, () -> {
        Runnable run = confirmation;
        confirmation = null;
        hits.clear();
        run.run();
      });
    }

    void askHome() {
      if (over()) leave();
      else confirm("返回大厅？", "本局会结束，已获得的纪录会保留。", "返回大厅", this::leave);
    }

    void resume(boolean isPaused) {
      effects.clear();
      paused = isPaused;
      last = 0;
      invalidate();
    }

    void leave() {
      hits.clear();
      deck.release();
      deck.beginFrame();
      effects.clear();
      save();
      game = 0;
      setup = 0;
      paused = false;
      invalidate();
    }

    void restart() {
      confirm("从头来一局？", "本局会结束，已获得的纪录会保留。", "重开", () -> {
        save();
        start(game);
      });
    }

    void select(int g) {
      effects.clear();
      fx(Feedback.SELECT);
      mode = 0;
      if (g != 7) {
        setup = g;
        effects.sweep(24, 158, 352, 4, colors[g]);
        invalidate();
      } else start(g);
    }

    void start(int g) {
      hits.clear();
      deck.beginFrame();
      deck.release();
      effects.clear();
      game = g;
      effects.sweep(20, 121, 360, 5, colors[g]);
      setup = 0;
      paused = resultSaved = flagMode = false;
      armed = aimX = aimY = -1;
      sx = sy = -1;
      hint = null;
      fall = elapsed = messageTime = 0;
      last = 0;
      blocks = g == 1 ? new Games.Blocks(mode == 1) : null;
      match = g == 2 ? new Games.Match(mode, powers) : null;
      pong = g == 3 ? new Games.Pong(mode) : null;
      mines =
          g == 4 ? (mode == 0 ? new Games.Mines() : new Games.Mines(cols, rows, mineCount)) : null;
      snake = g == 5 ? new Games.Snake(mode) : null;
      snakeReady = g == 5;
      breaker = g == 6 ? new Games.Breaker(mode) : null;
      post = g == 7 ? new StarPost() : null;
      festival = g == 8 ? new FoxFestival(mode==0) : null;
      boardTouch = false;
      if (blocks != null) {
        blocks.onLock = (x, y, tint) ->
            effects.burst(blockX()+10.5f + x * 21, 200.5f + y * 21, colors[tint], 2);
        blocks.onLine = row -> effects.sweep(blockX(), 200.5f + row * 21, 210, 18, lime);
      }
      playback = match == null ? null : new MatchPlayback();
      if (match != null && effects.enabled()) match.waves = playback;
      if (breaker != null) breaker.onBreak = (x, y, tint) -> {
        float cx = 48 + x * 43, cy = 237.5f + y * 27;
        effects.burst(cx, cy, colors[tint], 10);
        effects.label(cx, cy, "+10", ink);
      };
      prefs
          .edit()
          .putInt("cols", cols)
          .putInt("rows", rows)
          .putInt("mines", mineCount)
          .putBoolean("powers", powers)
          .apply();
      invalidate();
    }

    boolean over() {
      switch (game) {
        case 1:
          return blocks.over;
        case 2:
          return match.over && !playback.busy();
        case 3:
          return pong.over;
        case 4:
          return mines.over;
        case 5:
          return snake.over;
        case 6:
          return breaker.over;
        case 7:
          return post.over;
        case 8:
          return festival.over;
        default:
          return false;
      }
    }

    boolean won() {
      if (game == 7) return post.won;
      if (game == 8) return festival.won;
      if (game == 2 && match.mode == Games.Match.RELAY) return match.relayWon();
      return game == 4
          ? mines.won
          : game == 3
              ? pong.won()
              : game == 6 ? breaker.won : game == 5 ? snake.won : game == 2;
    }

    int score() {
      switch (game) {
        case 1:
          return blocks.score;
        case 2:
          return match.score;
        case 3:
          return pong.score;
        case 4:
          return mines.revealed;
        case 5:
          return snake.score;
        case 6:
          return breaker.score;
        case 7:
          return post.score;
        case 8:
          return festival.score;
        default:
          return 0;
      }
    }

    String key() {
      if (ClassicModes.supports(game)) return ClassicModes.key(game, mode);
      if (game == 8 && festival.space) return "best8_orbit";
      if (game == 7) return post.arcade ? "best7_arcade" : "best7";
      return "best" + game + (game == 2 ? "_" + mode + (powers ? "_tools" : "_plain") : "");
    }

    void save() {
      if (game == 0 || (game == 1 && mode == 1)) return;
      if (game == 4) {
        if (mines.won) {
          String k = mode == 0 ? "minesTime" : "mines_" + cols + "_" + rows + "_" + mineCount;
          int t = Math.max(1, (int) elapsed);
          if (t < prefs.getInt(k, Integer.MAX_VALUE)) prefs.edit().putInt(k, t).apply();
        }
        return;
      }
      if (game==7 || game==8) {
        int cleared=game==7?post.leg+(post.docking || post.won?1:0):
            festival.night-1+(festival.won?1:0);
        String record=key()+"_clear";
        if(cleared>prefs.getInt(record,0)) prefs.edit().putInt(record,cleared).apply();
      }
      int n = score();
      if (n > prefs.getInt(key(), 0)) prefs.edit().putInt(key(), n).apply();
    }

    void text(String s, float x, float y, float size, int color) {
      p.setColor(color);
      p.setTextSize(size);
      p.setTypeface(bold);
      c.drawText(s, x, y, p);
    }

    void mono(String s, float x, float y, float size, int color) {
      p.setColor(color);
      p.setTextSize(size);
      p.setTypeface(Typeface.MONOSPACE);
      c.drawText(s, x, y, p);
    }

    void rect(float x, float y, float w, float h, int color) {
      p.setColor(color);
      c.drawRect(x, y, x + w, y + h, p);
    }

    void outline(float x, float y, float w, float h, int color) {
      p.setColor(color);
      p.setStyle(Paint.Style.STROKE);
      p.setStrokeWidth(1.5f);
      c.drawRect(x, y, x + w, y + h, p);
      p.setStyle(Paint.Style.FILL);
    }

    void dotField(float x, float y, float w, float h, int step, int color) {
      for (float a = x; a < x + w; a += step)
        for (float b = y; b < y + h; b += step) rect(a, b, 2, 2, color);
    }

    void frame(float x, float y, float w, float h, int accent) {
      rect(x, y + 4, w, h, deep);
      rect(x, y, w, h, panel);
      outline(x, y, w, h, edge);
      rect(x, y, 12, 2, accent);
      rect(x, y, 2, 12, accent);
      rect(x + w - 12, y + h - 2, 12, 2, accent);
      rect(x + w - 2, y + h - 12, 2, 12, accent);
    }

    void button(String title, float x, float y, float w, float h, int color, Runnable action) {
      rect(x + 2, y + 4, w, h, deep);
      rect(x, y, w, h, color);
      rect(x + 2, y + 2, w - 4, 2, color == lime ? 0x55ffffff : 0xff424a67);
      rect(x + 2, y + h - 3, w - 4, 2, 0x66000000);
      p.setTextSize(15);
      p.setTypeface(bold);
      text(title, x + (w - p.measureText(title)) / 2, y + h / 2 + 5, 15, color == lime ? bg : ink);
      if (action != null) hits.add(new Hit(x, y, w, h, action));
    }

    void tile(float x, float y, float size, int col) {
      rect(x + 1, y + 1, size - 2, size - 2, col);
      if (size < 8) return;
      rect(x + 2, y + 2, size - 4, 2, 0x55ffffff);
      rect(x + 2, y + 2, 2, size - 4, 0x33ffffff);
      rect(x + 3, y + size - 4, size - 5, 2, 0x55000000);
      rect(x + size - 4, y + 4, 2, size - 6, 0x33000000);
    }

    void stamp(String pattern, float x, float y, int size, int color) {
      String[] lines = pattern.split("/");
      for (int row = 0; row < lines.length; row++)
        for (int col = 0; col < lines[row].length(); col++)
          if (lines[row].charAt(col) == '#')
            rect(x + col * size, y + row * size, size, size, color);
    }

    final LightBoard led=new LightBoard();
    final Marquee marquee=new Marquee();

    @Override
    protected void onDraw(Canvas canvas) {
      super.onDraw(canvas);
      c = canvas;
      c.drawColor(bg);
      float w = getWidth() - getPaddingLeft() - getPaddingRight(),
          h = getHeight() - getPaddingTop() - getPaddingBottom();
      boolean shrine = game == 8;
      // Preserve physics coordinates. A wide display frames the playfield itself,
      // leaving the space on either side for controls and status.
      wide=w>=h*1.1f;
      float logicalW=shrine?376:400, logicalH=shrine?752:800;
      float centerY=logicalH/2;
      if(wide) {
        logicalW=800;
        logicalH=shrine?584:game==7?564:468;
        centerY=shrine?371:game==7?460:234;
        if(game>=1 && game<=6) {
          logicalW=game==1?658:730;
          logicalH=deck.height()+24;
          centerY=deck.top()+deck.height()/2;
        }
        if(game==0 && setup!=0 && setup!=8) { logicalH=520; centerY=260; }
      }
      scale=Math.min(w/logicalW,h/logicalH);
      if(scale<=0) return;
      halfWidth=w/(2*scale);
      offsetX=getPaddingLeft()+w/2-200*scale;
      offsetY=getPaddingTop()+h/2-centerY*scale;
      c.save();
      c.translate(offsetX, offsetY);
      c.scale(scale, scale);
      deck.beginFrame();
      hits.clear();
      if (game != 0 && active && !paused && !over()) advance();
      if (game == 0) {
        if (setup == 0) home();
        else config();
      } else {
        if (!shrine && !wide) header();
        switch (game) {
          case 1:
            drawBlocks();
            break;
          case 2:
            drawMatch();
            break;
          case 3:
            drawPong();
            break;
          case 4:
            drawMines();
            break;
          case 5:
            drawSnake();
            break;
          case 6:
            drawBreaker();
            break;
          case 7:
            post.draw(this);
            break;
          case 8:
            festival.draw(this);
            break;
          default:
            break;
        }
        if(wide && game>=1 && game<=6) deck.draw();
        if (over()) {
          if (!resultSaved) {
            save();
            resultSaved = true;
            effects.clear();
            if (won()) effects.celebrate(colors[game], lime);
            else effects.sweep(55, 370, 290, 4, colors[5]);
            fx(won() ? Feedback.WIN : Feedback.FAIL);
          }
          overlay(true);
        } else if (confirmation != null) drawConfirmation();
        else if (paused) overlay(false);
      }
      boolean animating = active && effects.draw(c);
      c.restore();
      if (animating || (active
          && game != 0
          && !paused
          && !over()
          && (game != 1 || !blocks.blocked || messageTime > 0)
          && (game != 7 || !post.waiting() || messageTime > 0)
          && (game != 8 || !festival.ready || festival.charging || messageTime > 0)
          && (game != 5 || !snakeReady))) postInvalidateOnAnimation();
    }

    void advance() {
      long now = System.nanoTime();
      float dt = last == 0 ? 0 : (now - last) / 1e9f;
      last = now;
      float step = Math.min(.05f, dt);
      if (game != 4 || mines.placed) elapsed += dt;
      deck.advance(step);
      if (game == 1 && !blocks.blocked) {
        fall += step;
        if (fall >= (blocks.free ? .68f : Math.max(.09f, .68f - blocks.lines / 10 * .055f))) {
          fall = 0;
          int lines = blocks.lines, score = blocks.score;
          int row = blocks.y;
          blocks.tick();
          if(blocks.y<=row) deck.release();
          if (!blocks.over && (blocks.y <= row || blocks.score != score)) blockCue(lines);
        }
      }
      if (game == 2) {
        // Input is locked during playback, so the timed round only charges playable time.
        if (playback.busy()) playback.advance(step);
        else match.tick(dt);
      }
      if (game == 3) {
        int b = pong.bounces, s = pong.score + pong.enemy, player = pong.score;
        boolean wasDouble = pong.doubled;
        pong.tick(step);
        if (!wasDouble && pong.doubled) {
          effects.ring(29 + .95f * pong.x, 453, 27, colors[2]);
          fx(Feedback.POWER);
        }
        if (!pong.over) {
          if (s != pong.score + pong.enemy) {
            boolean point = player != pong.score;
            String points = !point && mode == Games.Pong.RALLY ? "-1" : "+" + (pong.score + pong.enemy - s);
            effects.label(point ? 53 : 198, 222, points, point ? lime : colors[3]);
            fx(Feedback.CLEAR);
          } else if (b != pong.bounces) {
            effects.ring(29 + .95f * pong.x, 194 + .925f * pong.y, 17, colors[3]);
            fx(Feedback.BOUNCE);
          }
        }
      }
      if (game == 5 && !snakeReady) {
        snake.elapse(dt);
        fall += step;
        if (!snake.over && fall >= snake.interval()) {
          fall -= snake.interval();
          int s = snake.score, food = snake.food, from = snake.body.getFirst();
          snake.tick();
          if (snake.wrapped && !snake.over) {
            int to = snake.score != s ? food : snake.body.getFirst();
            effects.ring(35 + from % 16 * 22, 205 + from / 16 * 22, 15, colors[1]);
            effects.ring(35 + to % 16 * 22, 205 + to / 16 * 22, 15, colors[1]);
          }
          if (!snake.over && s != snake.score) {
            float x = 35 + food % Games.Snake.WIDTH * 22;
            float y = 205 + food / Games.Snake.WIDTH * 22;
            effects.burst(x, y, colors[2], 9);
            if (mode == Games.Snake.RELAY) {
              fall = -.36f;
              int lead = snake.body.getFirst();
              effects.ring(35 + lead % 16 * 22, 205 + lead / 16 * 22, 20, lime);
            }
            effects.label(x, y, snake.score - s == 3 ? "+3  +3s" : "+1", lime);
            fx(snake.score - s == 3 ? Feedback.POWER : Feedback.EAT);
          }
        }
      }
      if (game == 6) {
        int b = breaker.hits, s = breaker.score, l = breaker.lives;
        breaker.tick(step);
        if (!breaker.over) {
          if (l < breaker.lives) {
            effects.label(200, 420, "第 " + breaker.stage + " 关   余球 +1", lime);
            fx(Feedback.CLEAR);
          } else if (l != breaker.lives) {
            effects.label(195, 222, "-1", colors[5]);
            fx(Feedback.FAIL);
          } else if (s != breaker.score) {
            if (breaker.score - s == 5) {
              effects.ring(20 + breaker.x, 194 + breaker.y, 16, colors[2]);
              effects.label(20 + breaker.x, 194 + breaker.y, "+5", colors[2]);
            }
            fx(breaker.score - s > 10 ? Feedback.POWER : Feedback.DROP);
          }
          else if (b != breaker.hits) {
            effects.ring(20 + breaker.x, 194 + breaker.y, 15, lime);
            fx(Feedback.BOUNCE);
          }
        }
      }
      if (game == 7) post.tick(step, this);
      if (game == 8) festival.tick(step, this);
      messageTime -= step;
    }

    void home() {
      marquee.header(this);
      for(int i=1;i<names.length;i++) {
        final int g=i;
        int columns=wide?4:2;
        float x=(wide?-180:16)+(i-1)%columns*(wide?194:189);
        float y=(wide?144:204)+(i-1)/columns*(wide?116:113);
        marquee.card(this,g,x,y);
        hits.add(new Hit(x,y,179,103,()->select(g)));
      }
      float bar=wide?393:668;
      marquee.toggle(this,"音效",wide?-180:16,bar,sound,()->{
        sound=!sound;
        prefs.edit().putBoolean("sound",sound).apply();
        fx(Feedback.SELECT);
      });
      marquee.toggle(this,"触感",wide?-49:142,bar,haptic,()->{
        haptic=!haptic;
        prefs.edit().putBoolean("haptic",haptic).apply();
        fx(Feedback.SELECT);
      });
      marquee.toggle(this,"动效",wide?82:268,bar,motion,()->{
        motion=!motion;
        effects.setEnabled(motion);
        prefs.edit().putBoolean("motion",motion).apply();
        fx(Feedback.SELECT);
      });
      float start=wide?237:16, y=wide?409:748;
      led.label(c,wide?"SELECT GAME":"FREE PLAY",start,y,2,lime);
      mono("VOL.02   /   OFFLINE",wide?411:226,y+13,12,muted);
      if(active && effects.enabled()) postInvalidateDelayed(100);
    }

    void chooseTable() {
      button("‹ 大厅",-178,18,88,44,panel,()->{setup=0;effects.clear();});
      text("街机弹球",-66,51,26,ink);
      mono("PINBALL  /  06 STAGES",367,49,14,muted);
      for(int i=0;i<2;i++) {
        final int id=i;
        boolean orbit=i==0;
        float x=-178+i*392;
        int tint=orbit?FoxFestival.FIRE:FoxFestival.GOLD;
        String best=orbit?"best8_orbit":"best8";
        frame(x,84,364,302,tint);
        c.save();
        c.translate(x-18,-290);
        FoxFestival.banner(this,orbit);
        c.restore();
        text(orbit?"星环围城":"狐火灯市",x+18,250,22,tint);
        mono("BEST "+prefs.getInt(best,0),x+195,248,13,ink);
        text(orbit?"引力涡流  ·  移动行星  ·  舰队破盾":"六夜巡灯  ·  穿门追灯  ·  祈愿金铃",x+18,279,15,ink);
        text("最多通过 "+prefs.getInt(best+"_clear",0)+" 关",x+18,305,13,muted);
        button("开始挑战  ▶",x+14,319,336,50,orbit?lime:panel,()->{mode=id;fx(Feedback.SELECT);start(8);});
      }
      text("六关连战，保留余球。按住蓄力，松手发球。左右挥拍，横滑晃台。",-175,430,16,muted);
    }

    void config() {
      if(wide && setup==8) { chooseTable(); return; }
      if(wide) {deck.config();return;}
      int a = colors[setup];
      dotField(16, 16, 368, 768, 9, 0xff20263b);
      button(
          "‹ 大厅",
          20,
          20,
          96,
          46,
          panel,
          () -> {
            effects.clear();
            setup = 0;
            fx(Feedback.SELECT);
          });
      mono("SETUP / 0" + setup, 250, 49, 13, a);
      text(names[setup], 24, 116, 31, ink);
      mono(en[setup] + "  /  MODE SELECT", 25, 145, 12, a);
      if (ClassicModes.supports(setup)) {
        ClassicModes.select(this);
      } else if (setup == 8) {
        modeCard(0,181,"星环围城","引力涡流  ·  移动行星  ·  舰队破盾");
        modeCard(1,274,"狐火灯市","六夜巡灯  ·  穿门追灯  ·  祈愿金铃");
        boolean orbit=mode==0;
        int tone=orbit?FoxFestival.FIRE:FoxFestival.GOLD;
        frame(24,382,352,264,tone);
        FoxFestival.banner(this,orbit);
        mono("BEST   "+prefs.getInt(orbit?"best8_orbit":"best8",0),44,530,13,tone);
        text("最多通过 "+prefs.getInt((orbit?"best8_orbit":"best8")+"_clear",0)+" 关",235,530,13,ink);
        text(orbit?"外环  /  反引力带  /  黑洞核心":"灯市初夜  /  巡灯夜  /  花火夜",44,565,18,ink);
        text("六关连战，保留余球。八连击开启追星。",44,598,14,muted);
        text("按住蓄力，松手发球。左右挥拍，横滑晃台。",44,623,14,muted);
      } else if (setup == 1) {
        modeCard(0, 181, "经典模式", "自动下落 · 七袋随机 · 每十行加速");
        modeCard(1, 274, "自定义模式", "随选 7 种方块，自动下落，支持撤销");
        text("自定义模式不计入经典纪录。", 26, 407, 15, muted);
      } else if (setup == 2) {
        modeCard(0, 181, "限步模式", "30 次有效交换，连击能叠加分数");
        modeCard(1, 274, "限时模式", "90 秒内尽量多消除，交换不限");
        modeCard(2, 367, "无限模式", "没有步数与时间限制");
        modeCard(3, 460, "充能接力", "20 步内集满 3 轮目标宝石，满能清同色");
        button(powers ? "道具：开" : "道具：关", 24, 556, 135, 46, powers ? lime : panel,
            () -> {
              powers = !powers;
              fx(Feedback.SELECT);
            });
        text("道具不占交换步数", 178, 585, 14, muted);
        text("提示 ×3    炸弹 ×2    洗牌 ×2", 25, 635, 14, muted);
        text("单格锤 ×3    十字 ×1    同色 ×1", 25, 662, 14, muted);
      } else {
        modeCard(0, 181, "经典雷区", "9 × 9　/　10 颗地雷");
        modeCard(1, 274, "自定义雷区", "调整宽、高和地雷数");
        if (mode == 1) {
          dial(
              "宽度",
              cols,
              391,
              () -> {
                cols = Math.max(6, cols - 1);
                limitMines();
              },
              () -> {
                cols = Math.min(16, cols + 1);
                limitMines();
              });
          dial(
              "高度",
              rows,
              452,
              () -> {
                rows = Math.max(6, rows - 1);
                limitMines();
              },
              () -> {
                rows = Math.min(16, rows + 1);
                limitMines();
              });
          dial("地雷", mineCount, 513, () -> limitMineChange(-1), () -> limitMineChange(1));
          button("−10", 193, 579, 81, 45, panel, () -> limitMineChange(-10));
          button("+10", 284, 579, 81, 45, panel, () -> limitMineChange(10));
          text("地雷上限 " + (cols * rows - 9) + "，首点周围保留安全区。", 24, 656, 13, muted);
        } else text("点击已翻开的数字，可按旗数快速挖开邻格。", 24, 407, 14, muted);
      }
      button(
          "开始游戏  ▶",
          24,
          702,
          352,
          61,
          lime,
          () -> {
            fx(Feedback.SELECT);
            start(setup);
          });
    }

    void modeCard(int id, int y, String name, String details) {
      int a = mode == id ? colors[setup] : edge;
      frame(24, y, 352, 77, a);
      if (mode == id) rect(25, y + 1, 5, 75, a);
      text(name, 44, y + 32, 20, ink);
      text(details, 44, y + 57, 13, muted);
      outline(331, y + 23, 18, 18, a);
      if (mode == id) rect(335, y + 27, 10, 10, a);
      hits.add(
          new Hit(
              24,
              y,
              352,
              77,
              () -> {
                mode = id;
                fx(Feedback.SELECT);
              }));
    }

    void dial(String label, int value, int y, Runnable minus, Runnable plus) {
      text(label, 24, y + 31, 16, ink);
      button(
          "−",
          140,
          y,
          57,
          46,
          panel,
          () -> {
            minus.run();
            fx(Feedback.SELECT);
          });
      mono("" + value, 219, y + 30, 20, lime);
      button(
          "+",
          310,
          y,
          57,
          46,
          panel,
          () -> {
            plus.run();
            fx(Feedback.SELECT);
          });
    }

    void limitMineChange(int n) {
      mineCount += n;
      limitMines();
      fx(Feedback.SELECT);
    }

    void limitMines() {
      mineCount = Math.max(1, Math.min(cols * rows - 9, mineCount));
    }

    void header() {
      button("‹ 大厅", 20, 17, 82, 42, panel, () -> askHome());
      if (ClassicModes.supports(game)) text(ClassicModes.get(game, mode).title, 309, 43, 15, colors[game]);
      else mono("P1  /  " + en[game], 218, 42, 12, colors[game]);
      text(names[game], 24, 101, 27, ink);
      button(
          "暂停",
          224,
          68,
          72,
          42,
          panel,
          () -> {
            fx(Feedback.SELECT);
            pause();
          });
      button("重开", 307, 68, 72, 42, panel, () -> restart());
      rect(20, 120, 360, 2, edge);
    }

    void scoreBoard(int value) {
      if(wide)return;
      mono("SCORE",24,143,10,muted);
      led.score(c,value,24,150,115,21,colors[game]);
    }

    void stat(String key, String value, int x) {
      if(wide)return;
      mono(key, x, 143, 10, muted);
      mono(value, x, 169, 23, colors[game]);
    }

    void footer(String s) {
      if(wide)return;
      rect(20, 750, 360, 2, edge);
      text(s, 24, 775, 12, muted);
    }

    void toast(String s) {
      message = s;
      messageTime = 2.2f;
    }

    void blockCue(int before) {
      if (blocks.lines != before) {
        effects.label(blockX()+105, 270, "消除 " + (blocks.lines - before) + " 行", lime);
        fx(Feedback.CLEAR);
      } else fx(Feedback.DROP);
    }

    int blockX() { return wide?95:22; }

    void drawBlocks() {
      scoreBoard(blocks.score);
      stat("LINES", "" + blocks.lines, 162);
      stat("MODE", blocks.free ? "FREE" : "LV " + (1 + blocks.lines / 10), 283);
      int ox = blockX(), oy = 190, s = 21;
      frame(ox - 2, oy - 2, 214, 424, colors[1]);
      for (int y = 0; y < 20; y++)
        for (int x = 0; x < 10; x++) {
          rect(ox + x * s, oy + y * s, s - 1, s - 1, 0xff111b2b);
          rect(ox + x * s + 9, oy + y * s + 9, 2, 2, 0xff273148);
          if (blocks.board[y][x] > 0) tile(ox + x * s, oy + y * s, s, colors[blocks.board[y][x]]);
        }
      if (!blocks.over && !blocks.blocked) {
        int ghost = blocks.ghost();
        for (int[] a : blocks.piece)
          outline(
              ox + (blocks.x + a[0]) * s + 3,
              oy + (ghost + a[1]) * s + 3,
              s - 6,
              s - 6,
              0xff64869b);
        for (int[] a : blocks.piece)
          tile(ox + (blocks.x + a[0]) * s, oy + (blocks.y + a[1]) * s, s, colors[blocks.type + 1]);
      }
      if(!wide) deck.portraitBlocks();
    }

    final String[] jewels = {
      "..###../.#####./#######/#######/#######/.#####./..###..",
      "#######/#######/##...##/##...##/##...##/#######/#######",
      "...#.../..###../..###../.#####./.#####./#######/#######",
      "...#.../..###../.#####./#######/.#####./..###../...#...",
      "...#.../#..#..#/.#####./..###../.#####./.#...#./#.....#",
      "..###../.#...#./#.....#/#.....#/#.....#/.#...#./..###.."
    };

    void gem(float x, float y, int i) {
      stamp(jewels[i - 1], x + 1, y + 2, 4, 0xff101827);
      stamp(jewels[i - 1], x, y, 4, colors[i]);
    }

    final String[] toolNames = {"提示", "炸弹", "洗牌", "单格锤", "十字", "同色"};
    final String[] toolTips = {"", "点一格，炸开周围 3 × 3 格。", "",
        "敲掉一颗宝石，让上方宝石下落。", "点一格，清除整行和整列。", "点一颗，清除场上所有同色宝石。"};

    void drawMatch() {
      MatchPlayback.Wave wave = playback.current();
      boolean relay = match.mode == Games.Match.RELAY;
      int shownScore = wave == null ? match.score : wave.score
          + (!playback.swapping && playback.time >= MatchPlayback.POP ? wave.points : 0);
      scoreBoard(shownScore);
      boolean limited = match.mode == Games.Match.STEPS || relay;
      stat(limited ? "MOVES" : match.mode == Games.Match.TIMED ? "TIME" : "MODE",
          limited ? "" + match.moves
              : match.mode == Games.Match.TIMED ? (int) Math.ceil(match.seconds) + "s" : "FREE", 153);
      if (wide) { deck.matchScore=shownScore; } else if (relay) {
        int done = wave == null ? match.completed : wave.completed;
        mono("RELAY", 285, 143, 10, muted);
        mono(Math.min(3, done + 1) + "/3", 285, 169, 22, lime);
      } else stat("HI", "" + prefs.getInt(key(), 0), 285);
      frame(18, 191, 364, 364, colors[2]);
      c.save();
      c.clipRect(20, 193, 380, 553);
      for (int y = 0; y < 8; y++)
        for (int x = 0; x < 8; x++)
          rect(21 + x * 45, 194 + y * 45, 43, 43, (x + y) % 2 == 0 ? 0xff252e46 : 0xff20283e);

      int[][] board = playback.board(match);
      float t = playback.time;
      boolean pop = wave != null && !playback.swapping && t < MatchPlayback.POP;
      boolean burst = pop && !wave.burst && t >= .125f && !paused;
      if (burst) {
        wave.burst = true;
        fx(wave.discharge ? Feedback.POWER : Feedback.CLEAR);
        effects.label(200, 220, "+" + wave.points, lime);
      }
      for (int y = 0; y < 8; y++)
        for (int x = 0; x < 8; x++) {
          float a = 20 + x * 45, b = 193 + y * 45;
          int tint = board[y][x];
          if (playback.swapping) {
            int dir = x == playback.fromX && y == playback.fromY ? 1
                : x == playback.toX && y == playback.toY ? -1 : 0;
            float offset = dir * 45 * playback.swapProgress();
            a += offset * (playback.toX - playback.fromX);
            b += offset * (playback.toY - playback.fromY);
            if (dir != 0) outline(a + 2, b + 2, 41, 41, playback.rejected ? colors[5] : lime);
          } else if (pop && wave.hit[y][x]) {
            float u = t / MatchPlayback.POP;
            float size = u < .4f ? 1 + .55f * u : Math.max(0, 1.22f * (.85f - u) / .45f);
            int color = colors[tint];
            rect(a + 1, b + 1, 43, 43, ((int) (150 * (1 - u)) << 24) | (color & 0xffffff));
            if (u < .72f) outline(a + 2, b + 2, 41, 41, ink);
            if (burst) effects.burst(a + 22, b + 22, color, 6);
            if (size > 0) {
              c.save();
              c.scale(size, size, a + 22, b + 22);
              gem(a + 8, b + 8, tint);
              c.restore();
            }
            continue;
          } else if (wave != null && !pop && wave.distance[y][x] > 0) {
            float u = (t - MatchPlayback.POP) / MatchPlayback.DROP;
            float fall = Math.min(1, u / .82f);
            b -= 45 * wave.distance[y][x] * (1 - fall * fall);
            if (u > .82f) b -= 3 * (float) Math.sin(Math.PI * (u - .82f) / .18f);
          }
          gem(a + 8, b + 8, tint);
          if (aimX >= 0 && match.affects(armed, aimX, aimY, x, y)) {
            rect(a + 1, b + 1, 43, 43, 0x44ffe289);
            outline(a + 2, b + 2, 41, 41, colors[2]);
          }
          if ((sx == x && sy == y) || (hint != null
              && ((hint[0] == x && hint[1] == y) || (hint[2] == x && hint[3] == y))))
            outline(a + 2, b + 2, 41, 41, lime);
        }
      c.restore();

      if (relay) {
        int target = wave == null ? match.target : wave.target;
        int charge = wave == null ? match.charge : playback.swapping ? playback.initialCharge : wave.charge;
        gem(22, 564, target);
        for (int i = 0; i < Games.Match.CAPACITY; i++)
          rect(61 + i * 16, 572, 13, 12, i < charge ? colors[target] : edge);
        mono(charge + "/8", 196, 584, 13, ink);
      }
      if (wave != null && !playback.swapping)
        text((wave.discharge ? "满能！ " : "") + wave.chain + " 连锁  +" + wave.points,
            relay ? 238 : 22, 584, 14, lime);
      else if (!relay && !wide) text(powers ? "道具" : "相邻交换", 22, 584, 15, ink);

      if (powers && !wide) {
        for (int i = 0; i < toolNames.length; i++) {
          final int tool = i;
          boolean available = match.items[i] > 0 && !playback.busy();
          button(toolNames[i] + " ×" + match.items[i], 20 + i % 3 * 123, 596 + i / 3 * 56,
              113, 49, armed == i ? lime : available ? panel : deep,
              available ? () -> selectTool(tool) : null);
        }
      }
      String help = playback.swapping ? (playback.rejected ? "未连成三颗，交换退回。" : "交换中…")
          : wave != null ? (pop ? "消除中…" : "宝石下落中…")
          : armed >= 0 ? toolTips[armed] : messageTime > 0 ? message
          : wide ? "点按或滑动交换宝石。" : "点按或滑动交换相邻宝石。";
      if(wide) { deck.matchHelp=help;return; }
      text(help, 22, 725, 14, armed >= 0 ? colors[2] : ink);
      footer(armed >= 0 ? "按住预览范围，松手使用，移出棋盘取消。"
          : relay ? "消除目标宝石，集满 8 颗清同色，完成 3 轮获胜。"
          : powers ? "道具不扣步数，再点一次取消选中。" : "没有可用交换时自动重排。");
    }

    void selectTool(int tool) {
      if (playback.busy() || match.items[tool] == 0) return;
      sx = sy = -1;
      hint = null;
      messageTime = 0;
      if (tool == Games.Match.HINT) {
        armed = -1;
        hint = match.hint();
        toast("方框标出一组可以交换的宝石。");
      } else if (tool == Games.Match.SHUFFLE) {
        armed = -1;
        if (match.shuffleTool()) {
          effects.sweep(20, 373, 360, 30, colors[2]);
          toast("已重新排列棋盘。");
        }
      } else armed = armed == tool ? -1 : tool;
      fx(Feedback.SELECT);
    }

    void matchCell(int x, int y) {
      if (armed >= 0) {
        if (match.use(armed, x, y)) {
          armed = -1;
          fx(Feedback.POWER);
          toast(match.lastChain + " 段连锁");
        }
      } else if (sx == x && sy == y) {
        sx = sy = -1;
      } else if (sx >= 0 && Math.abs(sx - x) + Math.abs(sy - y) == 1) {
        matchSwap(sx, sy, x, y);
      } else {
        sx = x;
        sy = y;
        hint = null;
        fx(Feedback.SELECT);
      }
    }

    void matchSwap(int x, int y, int a, int b) {
      if (a < 0 || a >= 8 || b < 0 || b >= 8) return;
      if (match.waves != null) playback.swap(match, x, y, a, b);
      boolean ok = match.play(x, y, a, b);
      playback.rejected = !ok;
      sx = sy = -1;
      hint = null;
      if (ok) {
        if (match.waves == null && !match.over) fx(Feedback.CLEAR);
        toast(match.lastChain > 1 ? match.lastChain + " 段连锁！" : "消除成功。");
      } else toast("至少连成三颗，这次不扣步数。");
    }

    float mineSize() {
      return Math.min(360f / mines.width, 440f / mines.height);
    }

    float mineX() {
      return (400 - mines.width * mineSize()) / 2;
    }

    float mineY() {return wide?410-mines.height*mineSize()/2:190;}

    void drawMines() {
      stat("MINES", "" + (mines.quantity - mines.flagCount()), 24);
      stat("TIME", (int) elapsed + "s", 160);
      stat("CLEAR", mines.revealed + "/" + mines.safeCount(), 280);
      float s = mineSize(), ox = mineX(), oy = mineY();
      frame(ox - 2, oy - 2, s * mines.width + 4, s * mines.height + 4, colors[4]);
      for (int y = 0; y < mines.height; y++)
        for (int x = 0; x < mines.width; x++) {
          float a = ox + x * s, b = oy + y * s;
          if (mines.over && mines.mines[y][x] && !mines.won) {
            tile(a, b, s, x == mines.explodedX && y == mines.explodedY ? 0xff984351 : 0xff655064);
            stamp(
                ".###./#####/##.##/#####/.###.",
                a + s * .25f,
                b + s * .25f,
                Math.max(2, (int) (s * .10f)),
                ink);
          } else if (mines.open[y][x]) {
            rect(a + 1, b + 1, s - 2, s - 2, 0xff172336);
            int n = mines.count(x, y);
            if (n > 0) mono("" + n, a + s * .31f, b + s * .70f, s * .55f, colors[1 + (n - 1) % 7]);
          } else {
            tile(a, b, s, 0xff394866);
            if (mines.flags[y][x] || (mines.won && mines.mines[y][x])) {
              rect(a + s * .31f, b + s * .20f, s * .09f, s * .59f, ink);
              rect(a + s * .40f, b + s * .20f, s * .29f, s * .24f, colors[5]);
            }
          }
        }
      if(wide)return;
      button(
          "挖开",
          20,
          648,
          175,
          50,
          flagMode ? panel : lime,
          () -> {
            flagMode = false;
            fx(Feedback.SELECT);
          });
      button(
          "插旗",
          205,
          648,
          175,
          50,
          flagMode ? lime : panel,
          () -> {
            flagMode = true;
            fx(Feedback.SELECT);
          });
      int record =
          prefs.getInt(mode == 0 ? "minesTime" : "mines_" + cols + "_" + rows + "_" + mineCount, 0);
      text(
          mines.width + " × " + mines.height + "   /   " + mines.quantity + " 颗地雷",
          24,
          728,
          14,
          ink);
      if (record > 0) text("最快 " + record + " 秒", 257, 728, 13, colors[4]);
      footer("首点周围安全；旗数匹配时可点数字展开。");
    }

    void mineCell(int x, int y, boolean mark) {
      float size = mineSize(), cx = mineX() + (x + .5f) * size, cy = mineY() + (y + .5f) * size;
      if (mark) {
        if (mines.flag(x, y)) {
          effects.ring(cx, cy, size * .54f, mines.flags[y][x] ? colors[5] : muted);
          fx(Feedback.FLAG);
        }
      } else if (mines.reveal(x, y) && !mines.over) {
        effects.ring(cx, cy, size * .68f, colors[4]);
        fx(Feedback.DROP);
      }
    }

    void drawPong() {
      boolean rally = mode == Games.Pong.RALLY;
      stat(rally ? "RETURNS" : "YOU", pong.score + (rally ? "/30" : ""), 24);
      stat(rally ? "LIVES" : "CPU", "" + (rally ? Games.Pong.MISSES - pong.enemy : pong.enemy), 175);
      stat("SPIN", String.format(Locale.ROOT, "%+.1f", pong.spin), 280);
      frame(18, 186, 364, 536, colors[3]);
      c.save();
      c.translate(29, 194);
      c.scale(.95f, .925f);
      rect(0, 0, 360, 560, deep);
      dotField(9, 9, 344, 540, 14, 0xff263048);
      for (int x = 10; x < 355; x += 16) rect(x, 279, 8, 2, 0xff495575);
      rect(5, 7, 2, 546, edge);
      rect(353, 7, 2, 546, edge);
      if (rally) {
        rect(6, 57, 348, 10, colors[3]);
        for (int i = 0; i < 30; i++) rect(16 + i*11, 36, 8, 6, i < pong.score ? lime : edge);
      } else paddle(pong.ai, 57, 84, colors[3]);
      if (mode == Games.Pong.GATE) {
        float left = pong.gateX - Games.Pong.GATE_HALF;
        int gold = colors[2];
        rect(left, 273, 2*Games.Pong.GATE_HALF, 14, 0x44ffbf40);
        rect(left-3, 266, 5, 28, gold);
        rect(left+2*Games.Pong.GATE_HALF-2, 266, 5, 28, gold);
        led.label(c, "X2", pong.gateX-10, 254, 1.7f, gold);
        if (pong.doubled) outline(pong.x-13, pong.y-13, 26, 26, gold);
      }
      paddle(pong.player, 493, 84, lime);
      drawSpinningBall(pong.x, pong.y, pong.angle);
      if (pong.serve > 0) {
        rect(121, 218, 118, 37, panel);
        mono("READY", 150, 242, 18, lime);
      }
      c.restore();
      if (!wide) deck.portraitTrack();
      footer(mode == 0 ? "横滑底部控制条移动球拍，甩拍可打出弧线。" : ClassicModes.get(3, mode).summary);
    }

    void paddle(float x, float y, int width, int tint) {
      rect(x - width / 2f, y, width, 10, tint);
      rect(x - width / 2f + 2, y + 1, width - 4, 2, 0x55ffffff);
    }

    void drawSpinningBall(float x, float y, float angle) {
      stamp(".####./######/######/######/######/.####.", x - 9, y - 9, 3, ink);
      // Project surface markers from a rotating sphere, hiding those on its far side.
      for (int lane = -1; lane <= 1; lane++)
        for (int j = 0; j < 5; j++) {
          double theta = j * (2 * Math.PI / 5) + angle + lane * .45;
          if (Math.cos(theta) > 0) {
            float px = (float) (Math.sin(theta) * (lane == 0 ? 7 : 5.6)), py = lane * 5;
            rect(
                x + Math.round(px / 2) * 2 - 1,
                y + py - 1,
                3,
                3,
                lane == 0 ? 0xff6c537e : 0xffa58aad);
          }
        }
    }

    void drawSnake() {
      stat(mode == Games.Snake.GOLD ? "SCORE" : "APPLES", "" + snake.score, 24);
      stat("HI", "" + prefs.getInt(key(), 0), 161);
      if (mode == Games.Snake.GOLD) stat("TIME", (int)Math.ceil(snake.seconds) + "s", 280);
      else if (mode == Games.Snake.RELAY) stat("GOAL", "15", 280);
      else stat("SPEED", "" + Math.round(1 / snake.interval()) + "/s", 280);
      int ox = 24, oy = 194, s = 22;
      for (int y = 0; y < Games.Snake.HEIGHT; y++)
        for (int x = 0; x < Games.Snake.WIDTH; x++) {
          rect(ox + x * s, oy + y * s, s - 1, s - 1, (x + y) % 2 == 0 ? deep : 0xff161d31);
          rect(ox + x * s + 10, oy + y * s + 10, 2, 2, edge);
        }
      // Paired lights follow the head's row and column through the open edges.
      int lead = snake.body.getFirst();
      int row = oy + (lead / 16) * s, col = ox + (lead % 16) * s;
      for (int i = 0; i < 3; i++) {
        rect(16, row+3+i*6, 4, 4, colors[1]);
        rect(380, row+3+i*6, 4, 4, colors[1]);
        rect(col+3+i*6, 186, 4, 4, colors[1]);
        rect(col+3+i*6, 594, 4, 4, colors[1]);
      }
      if (snake.food >= 0) {
        int x = ox + (snake.food % 16) * s, y = oy + (snake.food / 16) * s;
        stamp(".##.##./#######/#######/#######/.#####./..#.#..",x+4,y+6,2,snake.goldTime > 0 ? colors[2] : colors[5]);
        if (snake.goldTime > 0) rect(x, y+19, s*snake.goldTime/5, 2, colors[2]);
        rect(x+10,y+3,3,4,lime);rect(x+13,y+2,4,2,lime);rect(x+6,y+8,3,3,ink);
      }
      boolean head = true;
      for (int q : snake.body) {
        int x = ox + (q % 16) * s, y = oy + (q / 16) * s;
        tile(x, y, s, head ? lime : colors[4]);
        if (head) {
          c.save();
          c.rotate(90*snake.heading(),x+11,y+11);
          rect(x+5,y+5,4,5,deep);
          rect(x+13,y+5,4,5,deep);
          rect(x+9,y+2,4,2,colors[5]);
          c.restore();
        }
        if (mode == Games.Snake.RELAY && q == snake.body.getLast()) {
          tile(x, y, s, colors[1]);
          c.save();
          c.rotate(90*snake.tailHeading(), x+11, y+11);
          stamp("..#../.###./#####/..#../..#..", x+4, y+4, 3, deep);
          c.restore();
        }
        head = false;
      }
      if(!wide) deck.portraitSnake();
    }

    boolean snakeReady;

    void turnSnake(int direction) {
      if (snakeReady) {
        snake.begin(direction);
        snakeReady = false;
        fall = 0;
        last = 0;
      } else snake.turn(direction);
    }

    void drawBreaker() {
      scoreBoard(breaker.score);
      stat("LIVES", "" + breaker.lives, 161);
      stat("HI", "" + prefs.getInt(key(), 0), 280);
      frame(18, 186, 364, 536, colors[6]);
      c.save();
      c.translate(20, 194);
      rect(0, 0, 360, 510, deep);
      dotField(9, 9, 344, 492, 12, 0xff263048);
      for (int y = 0; y < Games.Breaker.ROWS; y++)
        for (int x = 0; x < Games.Breaker.COLS; x++)
          if (breaker.bricks[y][x]) {
            int a = 8 + x * 43, b = 32 + y * 27;
            rect(a, b, 40, 23, colors[y + 1]);
            rect(a + 2, b + 2, 36, 3, 0x55ffffff);
            rect(a + 2, b + 18, 36, 3, 0x55000000);
            if (breaker.special[y][x]) {
              rect(a+1, b+1, 38, 21, deep);
              if (mode == Games.Breaker.CORE) led.star(this, a+20, b+10, 1.85f);
              else {
                stamp("....#./...#../.###../#####./#####./.###..", a+13, b+3, 3, colors[5]);
                rect(a+26,b+2,4,4,colors[2]);
              }
            }
            for (int i = 0; i < breaker.armor[y][x]; i++)
              rect(a+3, b+5+i*8, 7, 4, ink);
          }
      if (mode != 0) {
        String target = mode == Games.Breaker.CORE ? "CORE " : "LEFT ";
        led.label(c, target + breaker.remaining, 9, 9, 2, colors[2]);
        led.label(c, "STAGE " + breaker.stage + "/3", 240, 9, 1.9f, colors[6]);
      }
      paddle(breaker.paddle, 468, 78, lime);
      tile(breaker.x - 6, breaker.y - 6, 12, ink);
      c.restore();
      if (!wide && breaker.ready && !breaker.over)
        button(
            "发球  ▶",
            122,
            521,
            156,
            58,
            lime,
            () -> {
              if (breaker.launch()) fx(Feedback.DROP);
            });
      if (!wide) deck.portraitTrack();
      footer(mode == 0 ? "横滑底部控制条移动挡板，清空砖块通关。" : ClassicModes.get(6, mode).tip);
    }

    void advanceTable(boolean reserve) {
      festival.continueRun(reserve);
      resultSaved=false;
      effects.clear();
      messageTime=0;
      last=0;
      hits.clear();
      fx(Feedback.POWER);
    }

    void overlay(boolean end) {
      if(wide) dimScreen(); else rect(0, 115, 400, 685, 0xe80b101e);
      hits.clear();
      frame(33, 267, 334, 280, colors[game]);
      mono(game == 7 ? "PORT "+(post.leg+1)+"   /   MAIL "+post.delivered+"   /   TASK "+post.completed+"/5"
          : game == 8 ? (festival.space?"SECTOR ":"NIGHT ") + festival.night + "   /   BEST CHAIN " + festival.bestCombo
          : end ? "ROUND COMPLETE" : "P1  /  PAUSED", 56, 303, 12, colors[game]);
      String title =
          !end
              ? "已暂停"
              : game == 7 ? (won() ? "星鲸到家了" : "邮航中断")
              : game == 8 ? (festival.intermission() ? "第 "+(festival.round()+1)+" 关完成" :
                won() ? (festival.space?"围城解除":"六夜祈愿成真") : (festival.space?"舰队撤离":"狐火熄灭"))
              : game == 2 && match.mode == Games.Match.RELAY
                  ? (match.relayWon() ? "接力成功" : "接力未完成")
              : game == 4
                  ? (mines.won ? "扫雷成功" : "踩到地雷")
                  : game == 3 && mode == Games.Pong.RALLY ? (won() ? "回墙挑战成功" : "训练结束")
                  : game == 5 && snake.timedOut ? "时间到"
                  : game == 5 && won() && mode == Games.Snake.RELAY ? "接力成功"
                  : game == 6 && won() && mode != 0 ? "三关全破"
                  : game == 3
                      ? (won() ? "你赢了" : "电脑获胜")
                      : game == 6 && won() ? "砖块清空" : game == 5 && won() ? "填满全场" : "本局结束";
      text(title, 56, 354, 31, ink);
      if(game>=7 && (!end || (game==8 && festival.intermission()))) {
        int stars=game==7?post.chase.wins:festival.chase.wins;
        led.star(this,265,342,2.6f);
        led.label(c,"X"+stars,284,335,1.95f,StarPost.GOLD);
      }
      text(
          end
              ? (game == 4
                  ? "用时 " + (int) elapsed + " 秒 · 安全格 " + mines.revealed + "/" + mines.safeCount()
                  : "本局得分  " + score()
                      + (game >= 7 ? "    最高  " + prefs.getInt(key(), 0) : ""))
              : game == 8 ? "穿门 " + festival.gates + " 次    大奖 " + festival.jackpots + " 次" : "准备好了，再接着玩。",
          56,
          392,
          15,
          muted);
      if (game == 8 && end && festival.won) {
        if(festival.intermission()) {
          text("下关  /  "+festival.nextTitle(),56,427,16,ink);
          button("余球 +1",55,454,140,51,lime,()->advanceTable(true));
          if(festival.chargeBonus<3) button("蓄能 +1 秒",205,454,140,51,panel,()->advanceTable(false));
          else button("得分 +5000",205,454,140,51,panel,()->{festival.score+=5000;advanceTable(false);});
        } else {
          button("再战一轮  ·  保留余球和得分",55,420,290,50,lime,()->advanceTable(true));
          button("更换球台",55,483,140,42,panel,()->{leave();select(8);});
          button("返回大厅",205,483,140,42,panel,this::leave);
        }
        return;
      }
      button(
          end ? "再来一局" : "继续游戏",
          55,
          420,
          290,
          50,
          lime,
          () -> {
            fx(Feedback.SELECT);
            if (end) start(game);
            else resume(false);
          });
      button(
          "返回大厅",
          55,
          483,
          290,
          50,
          panel,
          () -> {
            fx(Feedback.SELECT);
            leave();
          });
    }

    @Override
    public boolean performClick() {
      super.performClick();
      return true;
    }

    boolean boardTouch, nudgeUsed;
    long touchStart;

    @Override
    public boolean onTouchEvent(android.view.MotionEvent event) {
      if (scale <= 0) return true;
      float x = (event.getX() - offsetX) / scale, y = (event.getY() - offsetY) / scale;
      int action = event.getActionMasked();
      if (game == 8 && !paused && !over() && festival.ready &&
          (festival.charging || (action == MotionEvent.ACTION_DOWN && festival.onLauncher(this,x,y)))) {
        boardTouch = false;
        if (action == MotionEvent.ACTION_DOWN) {
          festival.charging = true;
          last = 0;
        } else if (action == MotionEvent.ACTION_UP) {
          performClick();
          festival.launch();
          fx(Feedback.DROP);
        } else if (action == MotionEvent.ACTION_CANCEL) festival.release();
        invalidate();
        return true;
      }
      if (game >= 1 && game <= 6 && !paused && !over()) {
        if (deck.touch(event)) return true;
        // A finger on a held key must never inherit a lifted finger's board drag.
        if (action == MotionEvent.ACTION_POINTER_UP && event.getActionIndex() == 0) {
          boardTouch = false;
          aimX = aimY = -1;
          invalidate();
          return true;
        }
      }
      if (action == MotionEvent.ACTION_DOWN) {
        downX = x;
        downY = y;
        touchStart = event.getEventTime();
        nudgeUsed = false;
        boardTouch = false;
        for (Hit h : hits)
          if (h.contains(x, y)) {
            if (game == 2 && playback.busy() && !paused && y >= (wide?deck.top()+50:120)) return true;
            performClick();
            int oldGame = game, oldSetup = setup;
            boolean oldPause = paused;
            Runnable oldDialog = confirmation;
            h.run.run();
            if (game == oldGame && setup == oldSetup && paused == oldPause && confirmation == oldDialog)
              effects.press(h.x, h.y, h.w, h.h, game == 0 ? lime : colors[game]);
            invalidate();
            return true;
          }
        if (game == 0 || paused || over() || (game == 2 && playback.busy())) return true;
        boardTouch = true;
      }
      if (!boardTouch || game == 0 || paused || over() || (game == 2 && playback.busy())) return true;
      if (game == 8 && !festival.ready) {
        if (event.getPointerCount() > 1) nudgeUsed = true;
        if (!nudgeUsed && action == MotionEvent.ACTION_MOVE && event.getEventTime() - touchStart < 320
            && Math.abs(x-downX) > 46 && Math.abs(y-downY) < 38) {
          festival.nudge(x > downX ? 1 : -1);
          nudgeUsed = true;
        }
        // Recompute both paddles on every pointer transition, excluding the lifted finger.
        festival.release();
        if (action != MotionEvent.ACTION_CANCEL && action != MotionEvent.ACTION_UP) {
          for (int i = 0; i < event.getPointerCount(); i++) {
            if (action == MotionEvent.ACTION_POINTER_UP && event.getActionIndex() == i) continue;
            if ((event.getY(i) - offsetY) / scale < 53) continue;
            if ((event.getX(i) - offsetX) / scale < 200) festival.left = true;
            else festival.right = true;
          }
        } else boardTouch = false;
        invalidate();
        return true;
      }
      if (game == 7 && !post.waiting()) {
        if (action == MotionEvent.ACTION_POINTER_DOWN && event.getPointerCount() == 2) post.pulse();
        if (action == MotionEvent.ACTION_POINTER_UP && event.getActionIndex() == 0) {
          downX = (event.getX(1) - offsetX) / scale;
          downY = (event.getY(1) - offsetY) / scale;
        }
      }
      if (game == 7 && !post.waiting() && action == MotionEvent.ACTION_MOVE) {
        post.pilot(x - downX, y - downY);
        downX = x;
        downY = y;
      }
      if (game == 2 && armed >= 0) {
        boolean inside = x >= 20 && x < 380 && y >= 193 && y < 553;
        if (action == MotionEvent.ACTION_CANCEL || action == MotionEvent.ACTION_UP) {
          boardTouch = false;
          aimX = aimY = -1;
          if (action == MotionEvent.ACTION_UP && inside) {
            performClick();
            matchCell((int) ((x - 20) / 45), (int) ((y - 193) / 45));
          }
        } else {
          aimX = inside ? (int) ((x - 20) / 45) : -1;
          aimY = inside ? (int) ((y - 193) / 45) : -1;
        }
        invalidate();
        return true;
      }
      if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
        if ((game==3 || game==6) && downY>=186 && downY<=725)
          deck.dragPaddle(x,action==MotionEvent.ACTION_DOWN);
      }
      if (game == 5 && (wide || downY >= 189 && downY <= 595)
          && (action == MotionEvent.ACTION_MOVE || action == MotionEvent.ACTION_UP)) {
          float dx = x - downX, dy = y - downY;
          if (Math.max(Math.abs(dx), Math.abs(dy)) > 12) {
            turnSnake(Math.abs(dx) > Math.abs(dy) ? dx > 0 ? 1 : 3 : dy > 0 ? 2 : 0);
            downX = x;
            downY = y;
          }
      }
      if (action == MotionEvent.ACTION_UP) {
        performClick();
        boardTouch = false;
        if (game == 2 && downX >= 20 && downX < 380 && downY >= 193 && downY < 553) {
          int a = (int) ((downX - 20) / 45), b = (int) ((downY - 193) / 45);
          float dx = x - downX, dy = y - downY;
          if (armed < 0 && Math.max(Math.abs(dx), Math.abs(dy)) >= 18) {
            int tx = a, ty = b;
            if (Math.abs(dx) >= Math.abs(dy)) tx += dx > 0 ? 1 : -1;
            else ty += dy > 0 ? 1 : -1;
            matchSwap(a, b, tx, ty);
          } else matchCell(a, b);
        }
        if (game == 4) {
          float sz = mineSize(), left = mineX();
          if (downX >= left
              && downX < left + mines.width * sz
              && downY >= mineY()
              && downY < mineY() + mines.height * sz
              && Math.hypot(x - downX, y - downY) < sz*.55f) {
            mineCell(
                (int) ((downX - left) / sz),
                (int) ((downY - mineY()) / sz),
                flagMode || event.getEventTime() - event.getDownTime() >= 450);
          }
        }
      }
      if (action == MotionEvent.ACTION_CANCEL) boardTouch = false;
      invalidate();
      return true;
    }
  }
}

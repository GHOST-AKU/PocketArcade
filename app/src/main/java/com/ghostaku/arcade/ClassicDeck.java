package com.ghostaku.arcade;

import android.view.MotionEvent;
import java.util.Arrays;

/** Input and side panels for the six original games. Board space is shared with portrait. */
final class ClassicDeck {
  private final MainActivity.Arcade v;
  private static final int UP=0, RIGHT=1, DOWN=2, LEFT=3, ROTATE=4, DROP=5, LAUNCH=6;
  private final float[] x=new float[7], y=new float[7], width=new float[7], height=new float[7];
  private final int[] finger=new int[7];
  private final float[] delay=new float[7];
  // Android pointer IDs fit in 32 bits. Keep direction drags alive across the gaps between keys.
  private int directionTouches;
  private float paddleTarget, dragOrigin;
  private boolean relative;
  int matchScore;
  String matchHelp="";
  private float l,r,w,t,b;

  ClassicDeck(MainActivity.Arcade v) {
    this.v=v;
    release();
  }

  float top() {
    switch(v.game) {
      case 1: return 188;
      case 3: case 6: return 186;
      default:return 191;
    }
  }

  float height() {
    switch(v.game) {
      case 1:return 424;
      case 2:return 406;
      case 3: case 6:return 536;
      case 4:return 440;
      default:return 402;
    }
  }

  void beginFrame() { Arrays.fill(width,0); }
  void release() {
    Arrays.fill(finger,-1);
    directionTouches=0;
  }

  private int at(float px,float py) {
    for(int i=0;i<width.length;i++)
      if(px>=x[i] && px<x[i]+width[i] && py>=y[i] && py<y[i]+height[i])return i;
    return -1;
  }

  private void key(int id,String name,float a,float z,float size,float h,boolean primary) {
    x[id]=a; y[id]=z; width[id]=size; height[id]=h;
    boolean pressed=finger[id]>=0;
    int accent=v.colors[v.game];
    int fill=pressed?v.lime:primary?accent:v.panel;
    float top=z+(pressed?4:0);
    v.rect(a,z+5,size,h,pressed||primary?v.deep:0xff060a16);
    v.rect(a,top,size,h,fill);
    v.rect(a+2,top+1,size-4,2,0x38ffffff);
    v.rect(a+2,top+h-4,size-4,3,0x37000000);
    int color=pressed||primary?v.deep:v.ink;
    if(id<=LEFT) {
      float cx=a+size/2,cy=top+h/2;
      float unit=Math.min(5,Math.min(size,h)/13);
      v.c.save();
      v.c.rotate(90*id,cx,cy);
      for(int j=0;j<4;j++) v.rect(cx-(j+.5f)*unit,cy+(j-3.5f)*unit,(j*2+1)*unit,unit+.2f,color);
      v.rect(cx-1.5f*unit,cy,3*unit,3.5f*unit,color);
      v.c.restore();
    } else {
      float font=Math.min(20,size/6);
      v.p.setTypeface(v.bold);
      v.p.setTextSize(font);
      v.text(name,a+(size-v.p.measureText(name))/2,top+h/2+font*.36f,font,color);
    }
  }

  private void press(int id,int pointer) {
    finger[id]=pointer;
    delay[id]=id==DOWN?.115f:.175f;
    if(v.game==5) v.turnSnake(id);
    else if(v.game==1) {
      if(id==ROTATE) v.blocks.rotate();
      else if(id==DROP) {
        int before=v.blocks.lines;
        if(v.blocks.drop()) {
          release();
          v.fall=0;
          v.blockCue(before);
        } else v.toast("换个方块，或撤销上一次放置。");
        return;
      } else move(id);
    } else if(id==LAUNCH) {
      if(v.breaker.launch()) v.fx(Feedback.DROP);
      return;
    } else {
      paddleTarget=paddle();
      aim(paddleTarget+(id==LEFT?-20:20));
    }
    v.fx(Feedback.SELECT);
  }

  // Track pointer IDs so a second thumb can rotate or launch without cancelling a hold.
  boolean touch(MotionEvent event) {
    int action=event.getActionMasked(),i=event.getActionIndex();
    if(action==MotionEvent.ACTION_CANCEL) {
      release();
      v.invalidate();
      return false;
    }
    if(action==MotionEvent.ACTION_DOWN) release();
    boolean handled=false;
    if(action==MotionEvent.ACTION_DOWN || action==MotionEvent.ACTION_POINTER_DOWN) {
      int id=at((event.getX(i)-v.offsetX)/v.scale,(event.getY(i)-v.offsetY)/v.scale);
      if(id<0) return false;
      if(action==MotionEvent.ACTION_DOWN) v.boardTouch=false;
      int pointer=event.getPointerId(i);
      if(id<=LEFT) directionTouches |= 1 << pointer;
      if(finger[id]<0) press(id,pointer);
      v.performClick();
      handled=true;
    } else if(action==MotionEvent.ACTION_MOVE) {
      for(int index=0;index<event.getPointerCount();index++) {
        int pointer=event.getPointerId(index);
        int now=at((event.getX(index)-v.offsetX)/v.scale,(event.getY(index)-v.offsetY)/v.scale);
        for(int key=0;key<finger.length;key++) {
          if(finger[key]!=pointer) continue;
          if(now!=key) finger[key]=-1;
          handled=true;
        }
        if((directionTouches & (1 << pointer))!=0 && now>=0 && now<=LEFT && finger[now]<0) {
          press(now,pointer);
          handled=true;
        }
      }
    } else if(action==MotionEvent.ACTION_UP || action==MotionEvent.ACTION_POINTER_UP) {
      directionTouches &= ~(1 << event.getPointerId(i));
      for(int key=0;key<finger.length;key++) if(finger[key]==event.getPointerId(i)) {
        finger[key]=-1;
        handled=true;
      }
    }
    if(handled) v.invalidate();
    return handled && !v.boardTouch;
  }

  private void move(int id) {
    if(v.blocks.move(id==LEFT?-1:id==RIGHT?1:0,id==DOWN?1:0) && id==DOWN && !v.blocks.free)
      v.blocks.score++;
  }

  void advance(float dt) {
    if(v.game==1) {
      for(int id=RIGHT;id<=LEFT;id++) if(finger[id]>=0 && (delay[id]-=dt)<=0) {
        move(id);
        delay[id]+=id==DOWN?.05f:.072f;
      }
    } else if(v.game==3 || v.game==6) {
      int dir=(finger[RIGHT]>=0?1:0)-(finger[LEFT]>=0?1:0);
      if(dir!=0) aim(paddleTarget+dir*405*dt);
    }
  }

  private float paddle() { return v.game==3?v.pong.player:v.breaker.paddle; }
  private void aim(float pos) {
    float bound=v.game==3?48:42;
    paddleTarget=Math.max(bound,Math.min(360-bound,pos));
    if(v.game==3)v.pong.aim(paddleTarget);
    else v.breaker.aim(paddleTarget);
  }
  void dragPaddle(float px,boolean start) {
    if(start) {
      relative=px<18 || px>382 || (!v.wide && v.downY>=678);
      dragOrigin=px;
      paddleTarget=paddle();
    }
    if(relative) {
      aim(paddleTarget+(px-dragOrigin)*1.65f);
      dragOrigin=px;
    } else aim(v.game==3?(px-29)/.95f:px-20);
  }

  void portraitTrack() {
    v.rect(20,678,360,42,v.panel);
    for(int i=0;i<3;i++) v.rect(193+i*6,689,3,20,v.muted);
    v.rect(42,698,134,2,v.edge);
    v.rect(224,698,134,2,v.edge);
    v.stamp("..#./.##./####/.##./..#.",30,692,3,v.ink);
    v.stamp(".#../.##./####/.##./.#..",358,692,3,v.ink);
  }

  private void split(float yy,float h) {
    float half=(w-9)/2;
    key(LEFT,"",l,yy,half,h,false);
    key(RIGHT,"",l+half+9,yy,half,h,false);
  }

  private void info(float px,float py,String title,String value) {
    v.rect(px,py,w,44,v.deep);
    v.text(title,px+9,py+28,14,v.muted);
    v.p.setTypeface(android.graphics.Typeface.MONOSPACE);
    v.p.setTextSize(16);
    v.mono(value,px+w-10-v.p.measureText(value),py+28,16,v.ink);
  }

  private void tip(String s,float px,float py) {
    v.p.setTypeface(v.bold); v.p.setTextSize(13);
    for(int k=0,from=0;k<3 && from<s.length();k++) {
      int n=v.p.breakText(s,from,s.length(),true,w-8,null);
      v.text(s.substring(from,from+n),px+3,py+19*k,13,v.muted);
      from+=n;
    }
  }

  void draw() {
    t=top(); b=t+height();
    l=212-v.halfWidth;
    r=v.game==1?322:394;
    w=400-r-l;
    int tint=v.colors[v.game];
    v.button("‹ 大厅",l,t,86,44,v.panel,v::askHome);
    float half=(w-8)/2;
    v.button("暂停",r,t,half,44,v.panel,v::pause);
    v.button("重开",r+half+8,t,half,44,v.panel,v::restart);
    v.rect(l,t+61,w,110,v.deep);
    v.rect(l,t+61,w,3,tint);
    v.led.label(v.c,"0"+v.game+" / "+v.en[v.game],l+10,t+74,1.55f,tint);
    v.text(v.names[v.game],l+10,t+115,21,v.ink);
    int points=v.game==2?matchScore:v.score();
    v.led.score(v.c,points,l+10,t+130,w-20,26,tint);
    switch(v.game) {
      case 1: blocks();break;
      case 2: match();break;
      case 4: mines();break;
      case 5: snake();break;
      default: paddles();
    }
  }

  private void snake() {
    info(l,t+182,"最高分",""+v.prefs.getInt(v.key(),0));
    if(v.mode==Games.Snake.GOLD) info(l,t+230,"剩余时间",(int)Math.ceil(v.snake.seconds)+" s");
    else if(v.mode==Games.Snake.RELAY) info(l,t+230,"接力",v.snake.eaten+" / 15");
    else info(l,t+230,"每秒移动",Math.round(1/v.snake.interval())+" 格");
    v.text(ClassicModes.get(5,v.mode).title,l+3,b-106,14,v.muted);
    split(b-92,88);
    v.led.label(v.c,v.snakeReady?"READY":"PLAY",r+2,t+81,3,v.snakeReady?v.lime:v.colors[5]);
    tip(v.snakeReady?"四边互通，按方向键或滑动开始。":ClassicModes.get(5,v.mode).tip,r,t+132);
    key(UP,"",r,b-196,w,91,false);
    key(DOWN,"",r,b-95,w,91,false);
  }

  void portraitSnake() {
    key(UP,"",147,604,106,61,false);
    key(LEFT,"",31,674,106,61,false);
    key(DOWN,"",147,674,106,61,false);
    key(RIGHT,"",263,674,106,61,false);
    v.footer(v.snakeReady?"四边互通，滑动或按方向键开始。":ClassicModes.get(5,v.mode).tip);
  }

  private void paddles() {
    boolean pong=v.game==3;
    ClassicModes choice=ClassicModes.get(v.game,v.mode);
    if(pong && v.mode==Games.Pong.RALLY) {
      info(l,t+184,"余球",""+(Games.Pong.MISSES-v.pong.enemy));
      info(l,t+234,"回球",v.pong.score+" / 30");
    } else {
      info(l,t+184,pong?"对手":"余球",pong?""+v.pong.enemy:""+v.breaker.lives);
      info(l,t+234,pong?"旋转":"最高分",pong?String.format(java.util.Locale.ROOT,"%+.1f",v.pong.spin):""+v.prefs.getInt(v.key(),0));
    }
    v.led.label(v.c,choice.label,r+3,t+85,2.45f,v.colors[v.game]);
    v.text(choice.title,r+3,t+128,17,v.ink);
    tip(choice.tip,r,t+157);
    tip("直接拖动球拍，或在两侧横滑微调。",l,t+321);
    tip("按住连续移动，松手停止。",r,t+321);
    if(!pong && v.breaker.ready) key(LAUNCH,"发球  ▶",r,t+212,w,68,true);
    key(LEFT,"",l,b-119,w,115,false);
    key(RIGHT,"",r,b-119,w,115,false);
  }

  private void mines() {
    Games.Mines m=v.mines;
    info(l,t+182,"用时",(int)v.elapsed+" s");
    info(l,t+231,"剩余雷",""+(m.quantity-m.flagCount()));
    info(l,t+280,"已挖开",m.revealed+"/"+m.safeCount());
    int best=v.prefs.getInt(v.mode==0?"minesTime":"mines_"+v.cols+"_"+v.rows+"_"+v.mineCount,0);
    info(l,t+329,"最快",best>0?best+" s":"--");
    v.text(m.width+" × "+m.height+"   /   "+m.quantity+" 颗雷",l+2,b-24,14,v.ink);
    v.led.label(v.c,v.flagMode?"FLAG":"DIG",r+2,t+85,3,v.colors[4]);
    tip("长按格子可以插旗。旗数匹配时，点数字展开周围。",r,t+142);
    v.button("挖开",r,b-192,w,87,v.flagMode?v.panel:v.lime,()->flag(false));
    v.button("插旗",r,b-95,w,87,v.flagMode?v.lime:v.panel,()->flag(true));
  }

  private void flag(boolean on) { v.flagMode=on;v.fx(Feedback.SELECT); }

  private void match() {
    Games.Match m=v.match;
    boolean timed=m.mode==Games.Match.TIMED;
    info(l,t+182,timed?"剩余时间":m.mode==Games.Match.ENDLESS?"模式":"剩余步数",
        timed?(int)Math.ceil(m.seconds)+" s":m.mode==Games.Match.ENDLESS?"无限":""+m.moves);
    info(l,t+231,"最高分",""+v.prefs.getInt(v.key(),0));
    if(m.mode==Games.Match.RELAY) info(l,t+280,"接力",Math.min(3,m.completed+1)+" / 3");
    tip(matchHelp,l,b-54);
    if(!v.powers) {
      v.text("相邻交换",r,t+99,20,v.ink);
      tip("点按两颗相邻宝石或直接滑动。连成三颗消除，没有可用组合时自动重排。",r,t+142);
      return;
    }
    float half=(w-9)/2;
    v.text("道具",r,t+92,18,v.ink);
    for(int i=0;i<v.toolNames.length;i++) {
      final int id=i;
      boolean available=m.items[i]>0 && !v.playback.busy();
      float a=r+i%2*(half+9), z=t+113+i/2*74;
      v.button(v.toolNames[i],a,z,half,62,v.armed==i?v.lime:available?v.panel:v.deep,
          available?()->v.selectTool(id):null);
      v.mono(""+m.items[i],a+half-15,z+15,11,v.armed==i?v.deep:v.muted);
    }
    if(v.armed>=0) v.button("取消选择",r,b-57,w,51,v.panel,()->v.selectTool(v.armed));
    else tip("使用道具不扣步数。",r,b-31);
  }

  private void preview(float a,float z) {
    v.mono(v.blocks.free?"PIECE":"NEXT",a,z,13,v.muted);
    int type=v.blocks.free?v.blocks.type:v.blocks.next;
    for(int[] q:Games.Blocks.SHAPES[type])
      v.tile(a+q[0]*22,z+14+q[1]*22,22,v.colors[type+1]);
  }

  private void shapes(float a,float z,float span,int cols) {
    float step=(span+5)/cols;
    for(int i=0;i<7;i++) {
      int type=i;
      float px=a+i%cols*step, py=z+i/cols*53;
      v.rect(px,py,step-5,48,v.blocks.type==i?v.edge:v.panel);
      if(v.blocks.type==i)v.outline(px,py,step-5,48,v.lime);
      float unit=Math.min(10,(step-10)/4);
      for(int[] q:Games.Blocks.SHAPES[i])
        v.tile(px+(step-5-4*unit)/2+q[0]*unit,py+10+q[1]*unit,unit,v.colors[i+1]);
      v.hits.add(v.new Hit(px,py,step-5,48,()->{
        release();v.blocks.choose(type);v.fall=0;v.fx(Feedback.SELECT);
      }));
    }
  }

  private void manage(float a,float z,float span) {
    float half=(span-8)/2;
    v.button("撤销",a,z,half,46,v.panel,()->{
      release();
      if(v.blocks.undo()) {v.fall=0;v.fx(Feedback.POWER);}
      else v.toast("还没有可撤销的放置。");
    });
    v.button("清空",a+half+8,z,half,46,v.panel,()->
        v.confirm("清空棋盘？","方块和本局得分都会清空。","清空",()->v.start(1)));
  }

  private void blocks() {
    info(l,t+180,"消行",""+v.blocks.lines);
    if(v.blocks.free) manage(l,t+235,w);
    else info(l,t+231,"等级",""+(1+v.blocks.lines/10));
    split(b-131,60);
    key(DOWN,"",l,b-63,w,59,false);
    if(v.blocks.free) shapes(r,t+63,w,4);
    else preview(r,t+90);
    tip(v.messageTime>0?v.message:v.blocks.blocked?"顶部被挡住，换一块试试。":"按住方向键连续移动。",r,t+199);
    key(ROTATE,"旋转 ↻",r,b-168,w,76,false);
    key(DROP,"直落 ↓↓",r,b-81,w,77,true);
  }

  void portraitBlocks() {
    preview(254,212);
    if(v.blocks.free) {
      manage(246,305,135);
      shapes(20,688,360,7);
    } else {
      v.text("最高 "+v.prefs.getInt(v.key(),0),249,332,15,v.muted);
    }
    if(v.blocks.blocked)v.text("顶部被挡住了",246,388,14,v.colors[5]);
    key(ROTATE,"旋转 ↻",246,434,134,80,false);
    key(DROP,"直落 ↓↓",246,528,134,80,true);
    key(LEFT,"",20,622,114,57,false);
    key(DOWN,"",143,622,114,57,false);
    key(RIGHT,"",266,622,114,57,false);
    v.footer(v.messageTime>0?v.message:"按住方向键连续移动，直落立即锁定。");
  }

  void config() {
    int game=v.setup, tint=v.colors[game];
    v.button("‹ 大厅",-171,18,92,46,v.panel,()->{v.setup=0;v.effects.clear();});
    v.text(v.names[game],-57,53,26,v.ink);
    v.led.label(v.c,v.en[game],435,29,3,tint);
    if(ClassicModes.supports(game)) { ClassicModes.select(v); return; }
    String[] modes=game==1?new String[]{"经典模式","自定义模式"}:game==2?
        new String[]{"限步模式","限时模式","无限模式","充能接力"}:new String[]{"经典雷区","自定义雷区"};
    String[] notes=game==1?new String[]{"七袋随机，每消除十行提速","七种方块任选，自动下落，可撤销"}:game==2?
        new String[]{"30 次有效交换","90 秒内挑战高分","没有步数和时间限制","20 步内集满三轮目标宝石"}:
        new String[]{"9 × 9   /   10 颗地雷","自选棋盘大小和地雷数量"};
    for(int i=0;i<modes.length;i++) {
      int id=i, z=93+i*102;
      boolean selected=i==v.mode;
      v.frame(-170,z,354,88,selected?tint:v.edge);
      if(selected)v.rect(-169,z+1,5,86,tint);
      v.text(modes[i],-152,z+35,20,selected?tint:v.ink);
      v.text(notes[i],-152,z+64,14,v.muted);
      v.hits.add(v.new Hit(-170,z,354,88,()->{v.mode=id;v.fx(Feedback.SELECT);}));
    }
    if(game==4 && v.mode==1) {
      adjust("宽度",v.cols,93,()->{v.cols=Math.max(6,v.cols-1);v.limitMines();},
          ()->{v.cols=Math.min(16,v.cols+1);v.limitMines();});
      adjust("高度",v.rows,161,()->{v.rows=Math.max(6,v.rows-1);v.limitMines();},
          ()->{v.rows=Math.min(16,v.rows+1);v.limitMines();});
      adjust("地雷",v.mineCount,229,()->v.limitMineChange(-1),()->v.limitMineChange(1));
      v.button("−10",339,301,100,48,v.panel,()->v.limitMineChange(-10));
      v.button("+10",461,301,100,48,v.panel,()->v.limitMineChange(10));
      v.text("地雷上限 "+(v.cols*v.rows-9)+" 颗",222,384,15,v.muted);
    } else {
      v.marquee.banner(v,game,222,94,344,108);
      v.text(game==1?"长按连续移动，双手控制方向和旋转。":
          game==2?"点按或滑动交换，道具不扣步数。":"长按插旗，点击数字展开相邻格。",222,244,16,v.ink);
      if(game==2) {
        v.button(v.powers?"道具已开启":"道具已关闭",222,281,344,57,v.powers?v.lime:v.panel,
            ()->{v.powers=!v.powers;v.fx(Feedback.SELECT);});
        v.text("提示、单格锤 ×3    炸弹、洗牌 ×2    十字、同色 ×1",222,373,15,v.muted);
      }
    }
    v.button("开始游戏  ▶",222,409,344,72,v.lime,()->{v.fx(Feedback.SELECT);v.start(game);});
  }

  private void adjust(String title,int value,int py,Runnable minus,Runnable plus) {
    v.text(title,222,py+35,18,v.ink);
    v.button("−",339,py,58,52,v.panel,minus);
    v.mono(""+value,431,py+34,18,v.lime);
    v.button("+",503,py,58,52,v.panel,plus);
  }
}

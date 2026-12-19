package com.ghostaku.arcade;

import android.graphics.Paint;

/** A single shrine table. Lengths are in logical pixels and velocities in pixels/second. */
final class FoxFestival extends FoxTable {
  static final int RED = 0xfffd604c, GOLD = 0xffffcc6d, FIRE = 0xff81f9dd;
  static final String MASK = "#.......#/##.....##/###...###/#########/.#######./..#####../...###...";
  private MainActivity.Arcade view;

  void tick(float dt, MainActivity.Arcade v) {
    view = v;
    advance(dt);
  }

  FoxFestival(boolean orbit) { super(orbit); }

  String nextTitle() {
    if(round()==2) return "飞越赛 · 回环或穿门三次";
    if(round()==3) return "破阵赛 · 落三靶并锁球";
    if(round()==4) return space?"超新星 · 十点追击":"百鬼夜行 · 十点追击";
    if(space) return contract()==0?"反引力带 · 击靶或转风车":"黑洞核心 · 回环或双锁球";
    return contract()==0?"巡灯夜 · 左中右点灯":"花火夜 · 穿门赢大奖";
  }

  static void banner(MainActivity.Arcade v,boolean orbit) {
    v.c.save();
    v.c.clipRect(28,386,372,505);
    v.rect(28,386,344,119,orbit?0xff101838:0xff321b39);
    for(int j=0;j<100;j++) {
      v.rect(30+j*89%339,388+j*j*13%114,j%3+1,2,j%7==0?GOLD:0x888599c4);
    }
    if(orbit) {
      planet(v,289,465,57,0xff45e1fa);
      v.stamp(StarPost.SHIP,64,417,6,FIRE);
      for(int j=0;j<3;j++) v.rect(81+j*8,466,4,13+j%2*15,GOLD);
      v.mono("ORBIT  /  01",143,446,12,FIRE);
    } else {
      disk(v,275,463,56,0xffffbb74);
      v.stamp(MASK,56,412,8,GOLD);
      for(int side=-1;side<=1;side+=2) v.rect(270+side*36,435,10,76,0xff501f39);
      v.rect(211,423,128,10,0xff501f39);
      v.rect(220,442,110,5,0xff501f39);
      v.rect(205,420,140,4,RED);
      v.mono("MATSURI",141,446,12,GOLD);
    }
    v.c.restore();
  }

  private static void planet(MainActivity.Arcade v,float x,float y,float radius,int tint) {
    disk(v,x,y,radius+5,(tint&0xffffff)|0x30000000);
    disk(v,x,y,radius+1,tint);
    disk(v,x,y,radius-2,0xff132849);
    v.c.save();
    v.c.rotate(-23,x,y);
    v.p.setStyle(Paint.Style.STROKE);
    v.p.setColor(tint);
    v.p.setStrokeWidth(2);
    float w=radius*1.49f, h=radius*.32f;
    v.c.drawArc(x-w,y-h,x+w,y+h,148,126,false,v.p);
    v.p.setStrokeWidth(4);
    v.c.drawArc(x-radius+5,y-radius+5,x+radius-5,y+radius-5,188,94,false,v.p);
    v.p.setStyle(Paint.Style.FILL);
    disk(v,x-radius*.38f,y-radius*.39f,radius*.16f,v.ink);
    v.c.restore();
  }

  private void nightMarket(MainActivity.Arcade v) {
    v.rect(0,0,360,560,0xff1b132d);
    for(int j=0;j<24;j++) {
      int band=stage==DUEL?0xff201433:0xff1b132d;
      v.rect(8,15+j*14,313,14,band+0x030100*j);
    }
    for(int j=0;j<91;j++) v.rect(13+(j*67)%304,20+(j*j*23)%287,2,2,0x77ffce88);
    disk(v,165,74,61,0x22ff9757);
    disk(v,165,74,51,0x55ff9757);
    disk(v,165,74,43,0xffffbc71);
    for(int side=-1;side<=1;side+=2) {
      v.c.save();
      if(side==1) v.c.scale(-1,1,165,0);
      for(int j=0;j<6;j++) {
        int x=8+j*27, y=242+(j*47)%66;
        v.rect(x,y,31,345-y,0xff26182f);
        for(int k=0;k<4;k++) v.rect(x-3*k,y-k*4,31+6*k,4,0xff26182f);
        for(int k=0;k<3;k++) v.rect(x+5+k*8,y+6,4,8,0xffac5445);
        v.rect(x-9,y-14,49,2,0xff91414c);
      }
      for(int j=0;j<14;j++) {
        float t=j*.449f, r=v.effects.enabled()?22+(fieldTime*16)%22:29;
        float x=80+(float)Math.cos(t)*r,y=68+(float)Math.sin(t)*r;
        v.rect(x,y,3,3,0xfffcb475);
        v.rect(x+(x-80)*.24f,y+(y-68)*.24f,2,2,RED);
      }
      v.c.restore();
    }
    v.rect(10,345,308,205,0xff1c1429);
    for(int j=0;j<13;j++) {
      v.rect(35+j*21,346,9,2,0xff944754);
      v.rect(40+j*21,351,7,2,0xff623048);
      v.rect(38+j*21,356,12,2,0xff4e2741);
    }
    for(int j=0;j<6;j++) {
      int width=66+j*17;
      v.rect(165-width/2f,397+j*14,width,3,0xff3a2339);
    }
  }

  private void galaxy(MainActivity.Arcade v) {
    v.rect(0,0,360,560,0xff080e24);
    for(int j=0;j<185;j++) {
      float x=12+(137*j)%302, y=18+(j*j*13)%477;
      v.rect(x,y,j%4==0?2:1,j%4==0?2:1,j%13==0?0xffa3c6ff:0xff464776);
    }
    int tint=contract()==0?0xff55dbff:contract()==1?0xffda94ff:0xffff8d60;
    for(int j=0;j<12;j++) {
      float radius=83-j*5;
      v.p.setStyle(Paint.Style.STROKE);
      v.p.setColor((tint&0xffffff)|((35+8*j)<<24));
      v.p.setStrokeWidth(3);
      float angle=j*22+(v.effects.enabled()?fieldTime*68:0);
      v.c.drawArc(165-radius,307-radius,165+radius,307+radius,angle,131,false,v.p);
      v.c.drawArc(165-radius,307-radius,165+radius,307+radius,angle+180,131,false,v.p);
    }
    v.p.setStyle(Paint.Style.FILL);
    disk(v,165,307,24,0xff05081c);
    v.mono(contract()==0?"PULL":contract()==1?"PUSH":"SPIN",151,311,11,tint);
    for(int j=0;j<6;j++) {
      v.rect(119+j*17,402+Math.abs(j-2)*4,7,3,0xff4b6290);
    }
    v.stamp(StarPost.SHIP,138,392,6,shield?GOLD:0xff6488ca);
    v.rect(162,405,6,12,FIRE);
    v.rect(154,440,5,10,tint);
    v.rect(171,440,5,10,tint);
    for(int i=0;i<2;i++) {
      int d=i==0?1:-1;
      for(int j=0;j<5;j++) {
        v.rect(165+d*(39+j*8)-3,59-j*3,6,22+j*3,0xff416290);
        v.rect(165+d*(39+j*8)-3,59-j*3,6,3,tint);
      }
    }
  }

  private void stations(MainActivity.Arcade v) {
    for(int i=0;i<6;i++) {
      float x=centers[i], y=Y[i];
      boolean target=stage==DUEL?false:stage==FINALE?weakPoint()==i:stage==DRUMS?i>=4&&!lit[i]:
          (i<3&&!lit[i]) || (i==3&&bellOpen());
      int tint=glow[i]>0?v.ink:lit[i]?GOLD:i==3?0xffff6596:i>=4?0xffb492ff:FIRE;
      if(target || huntTarget==i) {
        int col=huntTarget==i?0xffd498ff:stage==FINALE?GOLD:FIRE;
        float r=i>=4?23:29;
        v.p.setColor(col);
        v.p.setStrokeWidth(2);
        v.p.setStyle(Paint.Style.STROKE);
        for(int k=0;k<4;k++) {
          float angle=k*90+(v.effects.enabled()?fieldTime*55:0);
          v.c.drawArc(x-r,y-r,x+r,y+r,angle,49,false,v.p);
        }
        v.p.setStyle(Paint.Style.FILL);
        if(huntTarget==i)v.rect(x-25,y+r,50*huntTime/12,3,col);
      }
      if(i<3) planet(v,x,y,21,tint);
      else {
        disk(v,x,y,i==3?21:17,tint);
        disk(v,x,y,i==3?17:14,0xff150e30);
        v.stamp(i==3?"..#../.###./##.##/.###./..#..":"#####/#...#/..#../#...#/#####",
            x-10,y-10,4,tint);
      }
    }
  }

  @Override void cue(Cue event, float x, float y, int points) {
    MainActivity.Arcade v = view;
    if (v == null) return;
    x += 20;
    y += 91;
    switch (event) {
      case CHASE:
        v.fx(Feedback.CHASE);
        v.effects.ring(x,y,32,GOLD);
        return;
      case PRIZE:
        v.fx(Feedback.PRIZE);
        v.effects.burst(x,y,GOLD,32);
        v.effects.label(x,y-49,"+5000",GOLD);
        return;
      case RAIL: v.fx(Feedback.BOUNCE); return;
      case FLIP:
        v.fx(Feedback.BOUNCE);
        v.effects.ring(x,y,14,stage == FINALE ? GOLD : FIRE);
        return;
      case DUEL: v.toast(space?"超新星  /  追击十个标记":"百鬼夜行  /  追击十个标记"); break;
      case WELL: v.toast("磁锁弹射  +500"); break;
      case BANK: v.toast("靶组击破  /  15 秒双倍碰撞分"); break;
      case WIND: v.toast("风车五转  /  自动救球"); break;
      case RAMP: v.toast("轨道回环  +" + points); break;
      case SPIN: case KICK: case DROP: v.fx(Feedback.CLEAR);
        v.effects.ring(x,y,19,FIRE); return;
      case GATE: v.toast("穿门  /  追击紫色标记"); break;
      case HUNT: v.toast("追击  /  击中顶部目标"); break;
      case JACKPOT: v.toast("连锁大奖  +" + points); break;
      case TILT: v.toast("晃台过热！挡板暂时锁定"); v.fx(Feedback.FAIL); return;
      case NUDGE: v.fx(Feedback.BOUNCE); return;
      case SKILL: v.toast("精准发球  +400"); break;
      case MULTI: v.toast("多球启动  /  三球同场"); break;
      case FINALE: v.toast("挥拍蓄能  /  击中金色目标"); break;
      case SHIELD: v.toast("连击  /  自动救球一次"); break;
      case SAVE: v.toast("自动回场"); break;
      case DRAIN:
        v.fx(Feedback.FAIL);
        v.toast("失球  /  进度保留");
        return;
      default: break;
    }
    if(event==Cue.HIT) v.feedback.note(v,combo,v.sound,v.haptic);
    else v.fx(event==Cue.JACKPOT?Feedback.PRIZE:Feedback.POWER);
    int tint = event == Cue.HIT ? FIRE : GOLD;
    v.effects.burst(x,y,tint,event == Cue.HIT ? 5 : 14);
    v.effects.ring(x,y,31,tint);
    if (points > 0) v.effects.label(x,y-15,"+" + points,tint);
  }

  private String objective() {
    if (tilt > 0) return "过热！挡板将在 " + (int)Math.ceil(tilt) + " 秒内恢复";
    if(huntTarget>=0) return "追击 "+(int)Math.ceil(huntTime)+" 秒  /  "+(huntTarget==2?(space?"撞移动行星，再击核心":"击中中央灯笼，再敲铃"):(space?"击中顶部核心领奖":"敲响金铃领奖"));
    if(stage!=FINALE && chase.remaining>0) return "追星 "+(int)Math.ceil(chase.remaining)+" 秒   ·   挥拍进"+(chase.side==0?"左":"右")+(space?"回环":"云桥")+"   +5000";
    if(stage==DUEL) return "决战  ·  追击金色标记   "+duelHits+"/10   ·   最后一击 +10000";
    if(stage==LANTERNS && round()>=3 && !unlocked()) {
      if(round()==3) return "飞越赛  /  挥拍进回环或穿紫门  "+routes()+"/3";
      if(round()==4) return "破阵赛  /  "+(bankCleared?"三靶已落":"击落三靶")+"   ·   挥拍入锁球孔 "+Math.min(2,locks())+"/2";
      return "穿门或回环 "+Math.min(2,routes())+"/2   入孔 "+Math.min(2,locks())+"/2   转风车 "+Math.min(5,turns())+"/5";
    }
    if(space) {
      if(stage==FINALE) return "挥拍蓄能，金球击中"+(weakPoint()==0?"左行星":weakPoint()==1?"右行星":"顶部核心")+"  ·  "+chargeDuration()+" 秒";
      if(stage==DRUMS) return "三球突袭  /  击破两侧紫色护盾";
      if(lights<3) return "点亮三颗行星  ·  横滑晃台  ·  紫门触发追击";
      if(!unlocked()) return contract()==1?"打落三靶或转风车 "+(spins-startSpins)+"/3":"完成一次回环或入磁锁 "+(captures-startCaptures)+"/2";
      return "击中顶部红色核心，释放多球";
    }
    if (nextLamp() >= 0) return "巡灯夜  /  按左、中、右顺序点亮灯笼，再敲铃";
    if (stage == LANTERNS && round()==2 && !extraBall)
      return "花火夜  /  挥拍穿紫门赢大奖，点亮三灯再敲铃";
    if (stage == LANTERNS) return lights < 3 ? "点亮三盏灯笼，再击中顶部金铃" : "击中顶部金铃，召唤三球";
    if (stage == DRUMS) return "击中左右祭鼓  ·  多球在场时得分翻倍";
    return "挥拍击球变金  ·  " + chargeDuration() + " 秒内用金球敲铃";
  }

  private void flame(MainActivity.Arcade v, float x, float y, float vx, float vy, boolean gold) {
    int color = gold ? GOLD : FIRE;
    if (v.effects.enabled()) {
      for (int j=4;j>0;j--) disk(v,x-vx*j*.009f,y-vy*j*.009f,9-j,
          gold ? 0x66ffb53c : 0x447affed);
      disk(v,x,y,13,gold ? 0x66ffb53c : 0x4481f9dd);
    }
    disk(v,x,y,10,v.deep);
    disk(v,x,y,8.6f,color);
    disk(v,x+.4f,y+.7f,7.5f,gold?0xff884620:0xff195084);
    disk(v,x-1,y-1.6f,6.2f,color);
    disk(v,x-2.5f,y-3,3.4f,0xffffffff);
    disk(v,x+3.5f,y+4,1.6f,0xffffffff);
  }

  private static void disk(MainActivity.Arcade v, float a, float b, float r, int color) {
    v.p.setColor(color);
    v.c.drawCircle(a,b,r,v.p);
  }

  private void rail(MainActivity.Arcade v, float a,float b,float endX,float endY,float width,int color) {
    v.p.setStrokeCap(Paint.Cap.ROUND);
    v.p.setStrokeWidth(width+3);
    v.p.setColor(0xc008091a);
    v.c.drawLine(a,b+2,endX,endY+2,v.p);
    v.p.setStrokeWidth(width);
    v.p.setColor(color);
    v.c.drawLine(a,b,endX,endY,v.p);
    v.p.setStrokeWidth(2);
    v.p.setColor(space?FIRE:GOLD);
    v.c.drawLine(a,b-1,endX,endY-1,v.p);
    v.p.setStrokeCap(Paint.Cap.BUTT);
  }

  private void panel(MainActivity.Arcade v,float x,float w,boolean west) {
    int tint=west?GOLD:FIRE;
    v.rect(x,91,w,560,0xff21192d);
    v.rect(x,91,w,3,tint);
    String[] titles=west?new String[]{"三符","风车","云桥"}:new String[]{"穿门","花火","连击"};
    if(space) titles=west?new String[]{"靶组","风车","回环"}:new String[]{"星门","追击","连击"};
    String[] counts=west?new String[]{Integer.bitCount(drops)+"/3",spins%5+"/5",""+loops}:
        new String[]{""+gates,""+jackpots,""+bestCombo};
    String[] hints=west?new String[]{"碰撞翻倍","护符救球","对侧回球"}:new String[]{"开启追灯","首奖加球","最高纪录"};
    for(int j=0;j<3;j++) {
      float y=130+180*j;
      v.text(titles[j],x+6,y,15,tint);
      v.mono(counts[j],x+6,y+36,19,v.ink);
      v.text(hints[j],x+6,y+66,12,v.muted);
      v.rect(x+6,y+108,w-12,2,v.edge);
    }
  }

  private void mechanisms(MainActivity.Arcade v) {
    for(int side=0;side<2;side++) {
      v.c.save();
      if(side==1) v.c.scale(-1,1,165,0);
      for(int j=1;j<TRACK.length;j++) {
        if(side==1 && j>2 && j<15) continue;
      int[] a=TRACK[j-1], b=TRACK[j];
      v.p.setStrokeCap(Paint.Cap.ROUND);
      v.p.setStrokeWidth(16);
      v.p.setColor(space?0xff25505a:0xff92384c);
      v.c.drawLine(a[0],a[1],b[0],b[1],v.p);
      v.p.setStrokeWidth(11);
      v.p.setColor(0xff172538);
      v.c.drawLine(a[0],a[1],b[0],b[1],v.p);
      v.p.setStrokeCap(Paint.Cap.BUTT);
      int lamp=space?FIRE:GOLD;
      if(v.effects.enabled() && (int)(fieldTime*10)%TRACK.length==j) disk(v,a[0],a[1],5,lamp);
      else disk(v,a[0],a[1],2,lamp);
      }
      v.c.restore();
    }
    for(int i=0;i<2;i++) {
      int x=i==0?61:269;
      v.c.save();
      if(i==1) v.c.scale(-1,1,165,0);
      // Return channel, spring kicker and illuminated arrow inserts.
      for(int j=0;j<4;j++) {
        v.rect(54+j*6,384+j*9,3,8,kick[i]>0?FIRE:RED);
        v.rect(25+j*9,399+j*9,5,3,GOLD);
      }
      for(int j=0;j<3;j++) {
        v.stamp("..#../.###./##.##",54+j*5,291+j*16,3,j==0?FIRE:0xff438da0);
        v.stamp("..#../.###./##.##",108+j*5,259+j*15,2,0xffb85d56);
      }
      v.c.restore();
      v.rect(x-21,304,42,19,0xff13444e);
      v.rect(x-21,304,42,2,FIRE);
      if(chase.remaining<=0 || chase.side!=i) v.text(space?"回环":"云桥",x-13,319,13,FIRE);
      int well=i==0?99:231;
      disk(v,well,350,21,0xff592940);
      disk(v,well,350,17,GOLD);
      disk(v,well,350,14,0xff100e20);
      for(int j=0;j<8;j++) {
        v.c.save();
        v.c.rotate(j*45,well,350);
        v.rect(well-2,330,4,4,RED);
        v.c.restore();
      }
      v.text(space?"锁":"井",well-7,355,14,GOLD);
      for(Ball ball:field) if(ball.hold>0 && ball.x==well)
        v.rect(well-18,373,36*ball.hold/.48f,3,FIRE);
      int cx=i==0?91:239;
      disk(v,cx,196,19,0xff522a45);
      v.c.save();
      v.c.rotate(720*wind[i]+22,cx,196);
      for(int k=0;k<4;k++) {
        v.rect(cx-3,180,7,14,k%2==0?FIRE:0xffce98ff);
        v.rect(cx+4,180,4,7,k%2==0?FIRE:0xffce98ff);
        v.c.rotate(90,cx,196);
      }
      v.c.restore();
      disk(v,cx,196,4,GOLD);
      for(int j=0;j<5;j++) disk(v,cx-14+j*7,220,2,j<spins%5?FIRE:0xff795778);
    }
    for(int j=0;j<3;j++) {
      int x=131+j*34;
      boolean down=(drops&(1<<j))!=0;
      v.rect(x-13,138,26,22,0xff101326);
      v.rect(x-11,139,22,down?3:18,down?FIRE:GOLD);
      if(!down)v.text(space?""+(j+1):j==0?"风":j==1?"火":"月",x-7,154,14,0xff732038);
      disk(v,x,166,3,down?FIRE:0xff955254);
    }
    v.text(frenzy>0?"双倍 "+(int)Math.ceil(frenzy)+" 秒":space?"三靶 · 双倍":"落三符 · 双倍",127,186,12,GOLD);
    if(space) return;
    v.rect(109,291,112,45,0xdd1c1429);
    v.mono("LOOP  "+loops,133,305,12,FIRE);
    v.text("风车五转送护符",120,329,12,0xffdfbdff);
    v.rect(149,104,32,17,0xff481a33);
    v.text(huntTarget<0?"金铃":"追灯",151,117,12,0xffdcafff);
    if(stage!=DUEL && v.messageTime<=0) v.text("入井蓄力",141,373,12,GOLD);
  }

  boolean onLauncher(MainActivity.Arcade v,float x,float y) {
    return v.wide?WideCabinet.launcher(v,x,y):y>=660 && y<=717 && x>=20 && x<=380;
  }

  void draw(MainActivity.Arcade v) {
    String task = stage == LANTERNS ? "灯祭  " + lights + "/3"
        : stage == DRUMS ? "鼓祭  " + drums + "/2" : "终祭  " + bells + "/3";
    if(space) task=stage==LANTERNS?"行星  "+lights+"/3":stage==DRUMS?"破盾  "+drums+"/2":"突袭  "+bells+"/3";
    if(stage==DUEL) task="决战  "+duelHits+"/10";
    if(v.wide) new WideCabinet(v,88,space?FIRE:GOLD).pinball(this,task,objective());
    else {
      v.button("‹ 大厅",20,5,68,43,v.panel,v::askHome);
      v.text(space?"星环围城":"狐火灯市",99,33,19,GOLD);
      v.button("暂停",239,5,66,43,v.panel,v::pause);
      v.button("重开",313,5,67,43,v.panel,v::restart);
      v.led.score(v.c,score,21,60,115,20,space?FIRE:GOLD);
      v.text(task,145,77,17,v.ink);
      v.text((space?"区 ":"夜 ")+(round()+1)+"/6  球 "+balls,260,77,15,GOLD);
      float room=(v.getWidth()-v.getPaddingLeft()-v.getPaddingRight())/v.scale/2-191;
      if(room>=67) {
        panel(v,10-room,room-6,true);
        panel(v,396,room-6,false);
      }
    }
    v.frame(17,88,366,566,space?FIRE:RED);
    v.c.save();
    v.c.translate(20,91);
    v.c.clipRect(0,0,360,560);
    if(space) galaxy(v);
    else nightMarket(v);
    mechanisms(v);
    // Paper wards on either side of the moving lantern's path.
    if(!space) for (int side=-1; side<=1; side+=2) {
      float a = 165 + side * 125;
      for (int j=0; j<3; j++) {
        v.rect(a-6,89+j*30,12,21,0xff803b45);
        v.rect(a-2,93+j*30,4,5,GOLD);
        v.rect(a-3,101+j*30,6,2,RED);
      }
    }
    for (int gate=0;gate<2;gate++) {
      int a=gate==0?40:290;
      v.rect(a-19,177,38,3,0xffbf95ff);
      v.stamp("..#../.###./##.##/..#..",a-7,164,3,0xffcdadff);
    }
    if(!space) {
    // Vermilion torii, braided rope, and the summit bell.
    v.rect(106,36,118,12,0xff521d35);
    v.rect(116,40,14,78,0xff521d35);
    v.rect(200,40,14,78,0xff521d35);
    v.rect(119,39,8,76,RED);
    v.rect(203,39,8,76,RED);
    v.rect(106,50,118,5,RED);
    v.rect(100,31,130,9,RED);
    for(int j=0;j<4;j++) v.rect(119-j*7,19+j*3,92+j*14,4,0xff35203b);
    v.rect(96,28,138,4,GOLD);
    for (int j=0;j<13;j++) v.rect(104+j*10,64-Math.abs(j-6)*2,7,3,GOLD);
    // The mask lights up as a rescue charm is earned.
    v.c.save(); v.c.translate(0,80);
    v.stamp(MASK,138,310,6,shield ? GOLD : 0xffa95559);
    v.rect(162,316,6,12,RED);
    v.rect(161,339,8,4,v.deep);
    v.rect(142,325,5,8,RED);
    v.rect(183,325,5,8,RED);
    for (int j=0; j<3; j++) {
      float d = 51 + j*10;
      v.rect(165-d,334-j*6,6,3,0xffb45752);
      v.rect(159+d,334-j*6,6,3,0xffb45752);
    }
    v.rect(149,330,8,4,shield ? v.deep : GOLD);
    v.rect(173,330,8,4,shield ? v.deep : GOLD);
    v.c.restore();
    }
    for (float[] r : RAILS) rail(v,r[0],r[1],r[2],r[3],8,space?0xff34548d:0xffa14454);
    for (int j=0;j<3;j++) v.rect(325+j*8,84,5,2,FIRE);
    for (int j=0;j<8;j++) v.rect(327,537+j*3,16,2,GOLD);
    if (ready) {
      v.rect(325,270,20,230,0xff171124);
      v.rect(325,311,20,30,GOLD);
      v.rect(329,500-230*power,12,230*power,FIRE);
      v.rect(325,498-230*power,20,3,v.ink);
    }
    if(space) stations(v);
    else {
    if (stage != LANTERNS) {
      for (int j=0;j<13;j++) v.rect(115+j*8,231,4,2,0xffa14454);
    }
    for (int i=4;i<=5;i++) {
      float a=centers[i];
      int tint = lit[i] ? GOLD : stage == DRUMS ? FIRE : 0xffb96960;
      if (stage == DRUMS && !lit[i]) disk(v,a,225,24,0x3881f9dd);
      disk(v,a,225,18,tint);
      disk(v,a,225,14,glow[i] > 0 ? v.ink : 0xff721e37);
      v.text("鼓",a-8,231,16,tint);
    }
    for (int i=0;i<4;i++) {
      float a=centers[i], b=Y[i];
      boolean active = i == 3 ? bellOpen() : lit[i];
      int tint = active ? GOLD : i == 3 ? 0xff9b7980 : RED;
      disk(v,a,b,32,active?0x55ffc85b:0x30ff583d);
      disk(v,a,b,27,0x44ff6e42);
      if (i == nextLamp()) v.outline(a-27,b-27,54,54,FIRE);
      if (i == huntTarget) {
        v.outline(a-30,b-30,60,60,0xffce9bff);
        v.rect(a-30,b+30,60*huntTime/12,3,0xffce9bff);
      }
      disk(v,a,b,i==3?20:23,glow[i]>0?v.ink:tint);
      if (i == 3) {
        if (stage == FINALE || (bellOpen() && stage == LANTERNS)) {
          for (int j=0;j<3;j++) {
            v.rect(a-35+j*3,b-10+j*9,6,3,GOLD);
            v.rect(a+29-j*3,b-10+j*9,6,3,GOLD);
          }
        }
        v.rect(a-17,b+7,34,4,v.deep);
        disk(v,a,b+15,4,v.deep);
        v.rect(a-2,b,4,8,v.deep);
      } else {
        v.rect(a-12,b-15,4,28,0x66ffed99);
        v.rect(a+13,b-13,4,23,0x55861c33);
        v.rect(a-10,b-25,20,5,v.deep);
        v.rect(a-10,b+20,20,5,v.deep);
        v.rect(a-2,b+25,4,10,tint);
        for (int j=-1;j<=1;j++) v.rect(a-20,b+12*j,40,2,0x55812c30);
        v.text(active ? "福" : "灯",a-9,b+6,18,v.deep);
      }
    }
    }
    if(chase.remaining>0) {
      float target=chase.side==0?61:269;
      v.led.star(v,target,309,3.4f);
      for(int j=0;j<5;j++) {
        float x=target+(chase.side==0?-1:1)*(j+1)*5;
        disk(v,x,282-j*9,3,j==(int)(fieldTime*10)%5&&v.effects.enabled()?v.ink:GOLD);
      }
    }
    if(!v.wide && stage!=DUEL) v.led.meter(v,chase,combo,119,452,95,true);
    if(stage==DUEL) {
      float x=centers[mark()], y=Y[mark()];
      v.p.setColor(GOLD);
      v.p.setStrokeWidth(4);
      v.p.setStyle(Paint.Style.STROKE);
      v.c.drawCircle(x,y,29,v.p);
      v.p.setStyle(Paint.Style.FILL);
      for(int j=0;j<10;j++) v.rect(108+j*12,370,9,4,j<duelHits?GOLD:0xff645477);
    }
    v.c.save(); v.c.translate(0,80);
    rail(v,80,405,80+70*(float)Math.cos(leftAngle),405+70*(float)Math.sin(leftAngle),14,space?0xff7562da:RED);
    rail(v,250,405,250-70*(float)Math.cos(rightAngle),405+70*(float)Math.sin(rightAngle),14,space?0xff7562da:RED);
    disk(v,80,405,5,GOLD);
    disk(v,250,405,5,GOLD);
    v.mono(tilt>0 ? "TILT" : "NUDGE",255,460,10,heat>.62f ? RED : v.muted);
    v.rect(255,466,49,3,0xff633544);
    v.rect(255,466,49*Math.min(heat,1),3,heat>.62f ? RED : FIRE);
    if (shield || grace > 0) {
      int tint = shield ? GOLD : FIRE;
      v.rect(121,450,88,3,tint);
      v.text(shield ? "护符" : "保护 " + (int)Math.ceil(grace),144,469,12,tint);
    }
    if (combo > 0) {
      v.led.label(v.c,combo + " HIT",19,430,1.65f,GOLD);
      v.rect(26,449,59*comboTime/2.6f,3,GOLD);
      v.mono("x" + Math.min(combo,5) * (activeCount()>1 ? 2 : 1) * (frenzy>0?2:1),266,442,14,FIRE);
    }
    v.c.restore();
    if (ready) {
      flame(v,335,524,0,0,false);
    } else {
      if (v.messageTime > 0) {
        v.p.setTextSize(12);
        v.p.setTypeface(v.bold);
        v.text(v.message,165-v.p.measureText(v.message)/2,384,12,GOLD);
      }
      for (Ball ball : field) if (ball.active) {
        flame(v,ball.x,ball.y,ball.vx,ball.vy,ball.charged > 0);
        if (ball.charged > 0) v.rect(ball.x-10,ball.y+12,20*ball.charged/chargeDuration(),2,GOLD);
      }
    }
    v.c.restore();
    if(v.wide) return;
    if (ready) {
      v.button(charging ? "松手发球" : "按住蓄力  ·  金区松手 +400",20,663,360,51,v.lime,null);
      if (charging) v.rect(20,708,360*power,6,RED);
    } else {
      v.button("左翼  ◀",20,663,174,51,tilt>0 ? RED : left ? v.lime : v.panel,null);
      v.button("▶  右翼",206,663,174,51,tilt>0 ? RED : right ? v.lime : v.panel,null);
    }
    v.text(objective(),21,740,13,v.ink);
  }
}

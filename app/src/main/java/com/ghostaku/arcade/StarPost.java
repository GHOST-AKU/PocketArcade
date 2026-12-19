package com.ghostaku.arcade;


/** The midnight mail route. Coordinates are local to the 360 x 540 sky. */
final class StarPost extends StarRoute {
  static final int AQUA = 0xff6eece3, GOLD = 0xffffcf76, PINK = 0xffff7799;
  static final String SHIP = "....#..../...###.../...###.../.#.###.#./.#######./#########/##.###.##/...#.#...";
  static final String MOTH = "##.....##/###.#.###/.#######./..#####../.###.###./##.....##";
  static final String MAIL = "#########/##.....##/#.#...#.#/#..#.#..#/#...#...#/#.......#/#########";
  static final String WHALE = ".......................##...##/.......#########........#####./....################....####../..####################..###.../.#########################..../#########################...../#######################......./.####################........./...###############............/......######..####............/...............###............";
  static final int[] SKY={0xff10172f,0xff291625,0xff092134,0xff181437,0xff09152b,0xff331426,0xff071f2e,0xff101e3f,0xff201136,0xff08132c,0xff092b36,0xff1b1243};
  static final int[] EDGE={0xff69def5,0xffffa965,0xff69efd7,0xffc494ff,0xffffcf76,0xffff7855,0xff6cffe1,0xff8adfff,0xffe3a2ff,0xffffd058,0xff69eeff,0xffb8a0ff};
  static final String[] FLEET={MOTH,"#.....#/##...##/#######/.#####./..###../...#...",
      "..#######../###########/##..###..##/###########/..##...##..",
      "...#.../.#####./.##.##./##...##/.##.##./.#####./...#...",
      "....#..../...###.../.#######./###...###/.##...##./..#####../...#.#...",
      "...###.../.###.###./###...###/##.###.##/.###.###./...###...",
      "#.......#/##..#..##/.#######./..#####../..##.##../....#...."};
  private MainActivity.Arcade ui;
  private float blast;
  private final PixelGallery scenery=new PixelGallery();

  void tick(float dt, MainActivity.Arcade v) {
    ui=v;
    blast-=dt;
    advance(dt);
  }

  @Override void cue(Cue type,float a,float b,int points) {
    if(ui==null)return;
    float px=a+20, py=b+190;
    switch(type) {
      case CHASE:
        ui.fx(Feedback.CHASE);
        ui.effects.ring(px,py,34,GOLD);
        break;
      case PRIZE:
        ui.fx(Feedback.PRIZE);
        ui.effects.burst(px,py,GOLD,32);
        ui.effects.label(px,py-35,"+5000",GOLD);
        break;
      case BLAST:
        blast=.4f;
        ui.fx(Feedback.POWER);
        ui.effects.ring(px,py,110,AQUA);
        break;
      case HIT:
        ui.effects.burst(px,py,EDGE[stage],7);
        ui.feedback.note(ui,chain,ui.sound,ui.haptic);
        break;
      case HURT:
        ui.effects.burst(px,py,PINK,16);
        ui.fx(Feedback.FAIL);
        break;
      case BOSS:
        ui.fx(Feedback.POWER);
        ui.toast("首领出现  /  "+BOSS[stage]);
        break;
      case CLEAR: case SEAL:
        ui.effects.burst(px,py,GOLD,21);
        ui.fx(Feedback.CLEAR);
        break;
      case MAIL: case ARMOR:
        ui.effects.label(px,py-18,type==Cue.MAIL?"+150":"补给",GOLD);
        ui.fx(Feedback.EAT);
        break;
    }
  }

  private void sky(MainActivity.Arcade v) {
    v.rect(0,0,360,540,SKY[stage]);
    int accent=EDGE[stage];
    if(stage>=5) {
      v.c.save();
      v.c.translate(180,160);
      v.c.rotate(stage*31+time*1.5f);
      v.p.setStyle(android.graphics.Paint.Style.STROKE);
      v.p.setColor(0x35000000|(accent&0xffffff));
      for(int i=0;i<5;i++) {
        float r=85+i*17;
        v.p.setStrokeWidth(i==1?9:2);
        for(int j=0;j<4;j++) v.c.drawArc(-r,-r,r,r,i*30+j*90,68,false,v.p);
      }
      v.p.setStyle(android.graphics.Paint.Style.FILL);
      v.c.drawCircle(0,0,72,v.p);
      v.p.setColor(SKY[stage]);
      v.c.drawCircle(-11,6,67,v.p);
      v.c.restore();
    } else if(stage==0) {
      scenery.draw(v.c,10,0,0,360,540);
    } else if(stage==4) {
      v.p.setColor(0xff163957);
      v.c.drawCircle(280,97,59,v.p);
      v.p.setColor(0xff09152b);
      v.c.drawCircle(299,82,53,v.p);
      for(int j=0;j<11;j++) v.rect(189+j*15,125-j*5,23,3,0xff586699);
    } else if(stage==1) {
      for(int j=0;j<12;j++) {
        float a=(j*137)%352-15,b=(time*41+j*81)%640-65;
        v.stamp("..####../.######./########/########/.######./...###..",a,b,4+j%5,0xff502a31);
        v.rect(a+13,b+7,14,4,0xff81433a);
      }
    } else if(stage==2) {
      for(int j=0;j<25;j++) {
        float b=(time*29+j*25)%625-45;
        int w=(int)(34+24*Math.sin(j*.65+time*.6));
        v.rect(0,b,w,20,0xff134058);
        v.rect(360-w,b,w,20,0xff134058);
        v.rect(w,b,3,20,0xff236075);
        v.rect(357-w,b,3,20,0xff236075);
      }
    } else {
      for(int i=0;i<24;i++){
        float b=(time*32+i*25)%600-42;
        float a=170+108*(float)Math.sin(i*.37+time*.3);
        v.rect(a,b,60,27,0xff302459);
        v.rect(a+52,b,2,23,0xff624b86);
      }
    }
    for(int i=0;i<76;i++){
      float a=i*113%359,b=(i*79+time*(12+i%4*14))%540;
      v.rect(a,b,2,i%4==0?5:2,i%5==0?0x889ca7cb:0x664e5b95);
    }
    if(!boss && !waiting() && age<2.4f) {
      v.led.label(v.c,(leg==9?"ROUTE ":"ROUTE 0")+(leg+1),120,237,2.55f,accent);
      v.text(PORT[stage],122,282,21,v.ink);
    }
  }

  private void guardian(MainActivity.Arcade v) {
    int accent=EDGE[stage];
    if(stage>=5) {
      v.c.save();
      v.c.translate(bossX,bossY);
      int count=stage==5?2:stage==6?8:stage==7?6:stage==8?4:stage==9?12:stage==10?3:5;
      v.c.rotate(bossTime*(stage%2==0?22:-32));
      for(int k=0;k<count;k++) {
        v.c.rotate(360f/count);
        v.rect(-9,-54,18,45,0xff384577);
        v.rect(-6,-54,12,23,accent);
        v.rect(-3,-60,6,8,v.ink);
        if(stage==5 || stage==10) v.stamp(FLEET[RAIDER],-36,-68,8,accent);
      }
      v.c.restore();
      v.rect(coreX(0)-8,bossY-6,coreX(coreCount()-1)-coreX(0)+16,12,accent);
    } else if(stage==4) {
      v.stamp(WHALE,bossX-90,bossY-59,6,0xff669ae0);
      v.rect(bossX-62,bossY-25,88,6,AQUA);
      v.rect(bossX-56,bossY-33,6,6,v.ink);
    } else if(stage==0) {
      v.stamp(MOTH,bossX-63,bossY-45,14,0xff906fce);
      v.stamp(MOTH,bossX-45,bossY-30,10,accent);
    } else if(stage==1) {
      v.stamp(FLEET[BARGE],bossX-55,bossY-25,10,0xffba573c);
      for(int j=-2;j<=2;j++)v.rect(bossX+j*19-4,bossY-31,8,16,GOLD);
    } else if(stage==2) {
      v.rect(bossX-54,bossY-4,108,8,0xff339daa);
      for(int i=0;i<2;i++)if(cores[i]>0)v.stamp(FLEET[WISP],coreX(i)-36,bossY-28,8,accent);
    } else {
      for(int j=-3;j<=3;j++){
        float h=31+16*(float)Math.sin(bossTime*3+j);
        v.rect(bossX+j*17-5,bossY-h,10,h*2,accent);
      }
    }
    for(int i=0;i<coreCount();i++) if(cores[i]>0){
      float a=coreX(i);
      v.tile(a-17,bossY-17,34,flash>0?v.ink:PINK);
      v.rect(a-9,bossY-9,18,18,v.deep);
      v.rect(a-4,bossY-4,8,8,GOLD);
      v.rect(a-19,bossY+22,38,4,v.deep);
      v.rect(a-19,bossY+22,38f*cores[i]/CORE[stage],4,PINK);
    }
  }

  void draw(MainActivity.Arcade v) {
    if(v.wide) new WideCabinet(v,187,EDGE[stage]).flight(this);
    else {
    v.mono("SCORE",22,143,10,v.muted);
    v.led.score(v.c,score,22,151,111,19,AQUA);
    v.mono("ROUTE "+(leg+1)+" / 10",145,143,10,GOLD);
    v.text(boss?BOSS[stage]:PORT[stage],145,168,16,v.ink);
    v.mono("HULL",292,143,10,v.muted);
    v.mono(lives+"/"+maxHull,292,168,18,lives<3?PINK:AQUA);
    }
    v.frame(17,187,366,546,EDGE[stage]);
    v.c.save();
    v.c.translate(20,190);
    v.c.clipRect(0,0,360,540);
    sky(v);
    if(leg>=5 && !boss && !waiting()) {
      v.stamp(WHALE,60+48*(float)Math.sin(age*.32),339+14*(float)Math.cos(age),6,0x443879b3);
    }
    if(warning>0) {
      v.rect(beamX-25,0,50,540,warning>.38f?0x55ff4466:0xccff325c);
      v.rect(beamX-25,0,2,540,PINK);
      v.rect(beamX+23,0,2,540,PINK);
      if(warning>.38f) v.text("!",beamX-5,390,24,v.ink);
      else v.rect(beamX-10,0,20,540,v.ink);
    }
    if(boss && !docking)guardian(v);
    for(Dot d:pods) {
      v.outline(d.x-13,d.y-13,26,26,AQUA);
      v.rect(d.x-8,d.y-2,16,4,AQUA);
      v.rect(d.x-2,d.y-8,4,16,AQUA);
    }
    for(Enemy e:foes) {
      int unit=e.kind==BARGE?4:e.kind==DART?4:3;
      float w=e.kind==BARGE?44:e.kind==DART?28:e.kind==MINE?21:27;
      v.stamp(FLEET[e.kind],e.x-w/2,e.y-10,unit,e.flash>0?v.ink:
          e.kind==SPLITTER?0xff91ffc0:e.kind==RAIDER?0xfffc9865:e.kind==StarRoute.MOTH?0xffbf91ff:e.kind==MINE?GOLD:e.kind==WISP?0xff81b1ff:PINK);
      v.rect(e.x-4,e.y-3,8,8,0xff24203d);
      v.rect(e.x-2,e.y-2,4,4,v.ink);
      if(e.kind==StarRoute.MOTH) {
        v.rect(e.x-12,e.y-8,6,3,0xffff91bb);
        v.rect(e.x+6,e.y-8,6,3,0xffff91bb);
        v.rect(e.x-2,e.y+5,4,3,PINK);
      }
    }
    for(Dot d:mail){
      v.rect(d.x-10,d.y-8,20,16,v.deep);
      v.stamp(MAIL,d.x-9,d.y-7,2,GOLD);
    }
    for(Dot d:shots) {
      v.rect(d.x-2.5f,d.y-6,5,18,boost>0?0x55ffce70:0x445feaff);
      v.rect(d.x-1.5f,d.y-6,3,12,boost>0?GOLD:AQUA);
      v.rect(d.x-1,d.y-6,2,5,v.ink);
    }
    for(Dot d:ink){
      v.p.setColor(0xffb81c46);v.c.drawCircle(d.x,d.y,6,v.p);
      v.p.setColor(0xfffff1cf);v.c.drawCircle(d.x,d.y,3.6f,v.p);
      v.p.setColor(0xffff4262);v.c.drawCircle(d.x,d.y,2,v.p);
    }
    if(chase.remaining>0 && !waiting()) v.led.star(v,chase.starX(),chase.starY(),3.6f);
    if(!docking){
      for(int side=-1;side<=1;side+=2) {
        float a=x+side*7;
        v.rect(a-3,y+8,6,9+(int)(time*30)%7,0x66fd4c70);
        v.rect(a-1.5f,y+8,3,7+(int)(time*30)%5,GOLD);
      }
      v.stamp(SHIP,x-13.5f,y-10,3,0xff1e4c80);
      v.stamp(SHIP,x-13.5f,y-12,3,AQUA);
      v.rect(x-1.5f,y-12,3,9,v.ink);
      v.rect(x-12,y+4,4,3,PINK);
      v.rect(x+8,y+4,4,3,PINK);
      v.rect(x-3,y-3,6,6,v.deep);
      v.rect(x-2,y-2,4,4,v.ink);
      if(immune>0)v.outline(x-17,y-17,34,34,AQUA);
      if(blast>0 && v.effects.enabled()){
        v.p.setStyle(android.graphics.Paint.Style.STROKE);
        v.p.setStrokeWidth(3);
        v.p.setColor(AQUA);
        v.c.drawCircle(x,y,560*(1-blast/.4f),v.p);
        v.p.setStyle(android.graphics.Paint.Style.FILL);
      }
    }
    if(!waiting()) {
      v.mono(boss?"BOSS":"WAVE "+wave+"/"+waveCount(),10,18,11,v.ink);
      v.mono(rescueZone()?"SOS "+rescues+"/3":"MAIL "+gathered+(laserZone()?"/8":""),133,18,11,GOLD);
      if(chain>1)v.led.label(v.c,chain+" HIT",271,7,1.7f,AQUA);
      if(!v.wide) v.led.meter(v,chase,chain,268,24,82,false);
      if(boost>0)v.rect(0,536,Math.min(360,90*boost),4,GOLD);
      if(v.messageTime>0) v.text(v.message,85,154,15,GOLD);
    }
    v.c.restore();
    if(ready || docking || stranded) card(v);
    else if(!over && !v.wide) {
      v.text(chase.remaining>0?"追星 "+(int)Math.ceil(chase.remaining)+" 秒 · 接住金星 +5000":boss?"瞄准红色核心  ·  双指清弹":laserZone()?"躲开红色光束 · 接 8 封信领奖":rescueZone()?"接住 3 个绿色救生舱领奖":"滑动驾驶 · 双指触屏释放脉冲",21,771,12,v.muted);
      v.button("脉冲 ×"+pulses,246,745,134,45,pulses>0?v.lime:v.panel,this::pulse);
    }
  }

  private void card(MainActivity.Arcade v) {
    v.frame(42,283,316,docking?435:339,GOLD);
    v.mono(ready?"NIGHT MAIL   /   10 PORTS":stranded?"DISTRESS  /  SOS":"POST OFFICE   /   "+(leg+1),
        62,317,13,GOLD);
    if(ready){
      v.text("最后一班星际邮船",62,360,23,v.ink);
      v.text("十站远征，救出星鲸后护送它回家。",62,395,15,v.ink);
      v.text("滑动驾驶，接信散射。八连击开启追星。",62,425,14,v.muted);
      v.text("双指触屏清除墨滴，危急时可续航两次。",62,449,14,v.muted);
      v.button("观光  ·  8 格船体     最远 "+v.prefs.getInt("best7_clear",0)+"/10",62,475,276,52,v.lime,()->start(v,false));
      v.button("街机  ·  高速弹幕     最远 "+v.prefs.getInt("best7_arcade_clear",0)+"/10",62,543,276,52,v.panel,()->start(v,true));
    }else if(stranded){
      v.text("邮船失去动力",62,366,24,v.ink);
      v.text("保留敌阵与首领进度，满血返回。",62,410,15,v.muted);
      v.button("继续航行   ×"+credits,62,472,276,52,v.lime,()->{retry();v.last=0;});
      v.button("结束本局",62,540,276,52,v.panel,()->{stranded=false;over=true;});
    }else{
      v.text(stage==4?"星鲸获救  ·  护送回家":PORT[stage]+"  ·  已送达",62,355,21,v.ink);
      v.text("金信 "+gathered+" 封    航段奖励 +"+bonus,62,384,15,GOLD);
      if(fork()) {
        v.text("选择航线，再选改装出发",62,412,14,v.ink);
        v.button(PORT[stage+1],62,427,133,46,alternate?v.panel:v.lime,()->alternate=false);
        v.button(PORT[stage==4?10:11],205,427,133,46,alternate?v.lime:v.panel,()->alternate=true);
      } else v.text("下一站   /   "+PORT[destination()],62,450,19,v.ink);
      int dest=destination();
      v.text(dest<=4?"修复船体并补充一次脉冲":dest==6 || dest==7 || dest==10?
          "救援 3 个绿舱  ·  奖 5000 分并修复 2 格":"躲避光束，收 8 封信  ·  奖分并修复 2 格",62,504,13,AQUA);
      String[] choices={wings>=4?"脉冲强化  /  延长无敌与散射":"侧翼  "+(wings==0?"常驻散射":wings==1?"收束弹道":wings==2?"五路齐射":"双芯齐射"),
          "引擎   /   提升射速","装甲  /  上限 +2，每两级对核心 +1"};
      for(int j=0;j<3;j++){
        final int pick=j;
        v.button(choices[j],62,524+j*59,276,48,v.panel,()->{
          upgrade(pick); v.last=0; v.fx(Feedback.POWER);
        });
      }
    }
    if(!v.wide) v.footer(ready?"每 4 封金信补充脉冲，观光每 4 封、街机每 12 封修复。":
        stranded?"耗尽续航次数后，本局结束。":success()?"委托完成  +5000 分  ·  已修复船体":"选一项改装后出发。每站补给一次脉冲。");
  }

  private void start(MainActivity.Arcade v,boolean hard) {
    begin(hard);
    v.last=0;
    v.fx(Feedback.SELECT);
  }
}

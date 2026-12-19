package com.ghostaku.arcade;

import java.util.ArrayList;

/** Night post campaign. A wave is a formation, not a quota of drops. */
class StarRoute {
  static final int MOTH=0, DART=1, BARGE=2, MINE=3, WISP=4, SPLITTER=5, RAIDER=6;
  static final int[] HEALTH={2,2,7,3,4,6,4};
  static final String[] PORT={"月港","琥珀矿带","镜潮海","极光中继站","鲸落深渊","日珥峡谷","遗迹星环","霜核前哨","暗物质港","银河之心","漂流群岛","雷暴云城"};
  static final String[] BOSS={"引灯蛾后","陨石熔炉","双生潮眼","极光织机","缚鲸阵列","赤焰翼","星环哨兵","冰晶母舰","暗星双子","蚀日之眼","猎鲸舰","雷暴棱镜"};
  // V, crossing, escort, mine curtain, diving pair, weave, convoy, pincer
  static final String[] ROUTES={
    "001204012052","232130263213","451547501457","260735617625","743652176375",
    "833798654982673", "619875398247965", "948373698495872",
    "597483698746598", "98476395869783498", "797429584167925", "352986476958729"
  };
  static final int[] CORE={45,62,78,92,38,208,128,235,158,129,182,117};
  static final float BEAT=4.8f;
  final StarBonus chase=new StarBonus();
  enum Cue { CHASE, PRIZE, HIT, MAIL, BLAST, HURT, BOSS, CLEAR, ARMOR, SEAL }
  void cue(Cue type,float x,float y,int value) {}

  static class Dot {
    float x,y,vx,vy;
    Dot(float x,float y,float vx,float vy) {
      this.x=x; this.y=y; this.vx=vx; this.vy=vy;
    }
    void move(float dt) { x+=dt*vx; y+=dt*vy; }
    boolean outside() { return x < -25 || x > 385 || y < -36 || y > 561; }
  }
  static final class Enemy extends Dot {
    final int kind;
    float age, fire, phase, flash;
    int hp;
    Enemy(int kind,float x,float y,float vx,float vy,float phase) {
      super(x,y,vx,vy);
      this.kind=kind;
      this.phase=phase;
      hp=HEALTH[kind];
      fire=.9f + Math.abs(phase)*.24f;
    }
  }
  final ArrayList<Enemy> foes=new ArrayList<>();
  final ArrayList<Dot> ink=new ArrayList<>(), shots=new ArrayList<>(), mail=new ArrayList<>();
  final int[] cores=new int[3];
  int stage, wave, score, lives=8, maxHull=8, pulses=2, credits=2;
  int gathered, delivered, chain, longest, kills, wings, engine, volley, bonus;
  float x=180,y=443,aimX=x,aimY=y,time,age,next,fire,immune,chainTime,boost;
  float bossTime,bossX,bossY,bossFire,flash;
  boolean arcade;
  boolean ready=true, docking, boss, stranded, over, won;
  boolean waiting() { return ready || docking || stranded || over; }
  int coreCount() { return stage==4 || stage==9 ? 3 : stage==2 || stage==6 || stage==8 || stage==11 ? 2 : 1; }
  float coreX(int j) { return bossX + (j-(coreCount()-1)*.5f)*(stage==2 ? 112 : 66); }
  int health() { return cores[0]+cores[1]+cores[2]; }
  int waveCount() { return ROUTES[stage].length(); }

  // Stage IDs 10 and 11 are alternative destinations, not extra steps.
  static final int FINAL=9;
  int leg, rescues, completed, capacitors;
  int coreDamage() { return 1+(maxHull-(arcade?6:8))/4; }
  boolean alternate;
  float warning, beamX, beamClock;
  final ArrayList<Dot> pods=new ArrayList<>();
  boolean fork() { return stage==4 || stage==6; }
  int destination() {
    if (fork() && alternate) return stage==4?10:11;
    return stage==10?6:stage==11?8:stage+1;
  }
  boolean laserZone() { return stage==5 || stage==8 || stage==9 || stage==11; }
  boolean rescueZone() { return stage==6 || stage==7 || stage==10; }
  int quota() { return rescueZone()?3:laserZone()?8:0; }
  int progress() { return rescueZone()?rescues:gathered; }
  boolean success() { return quota()>0 && progress()>=quota(); }

  void pilot(float dx,float dy) {
    if (waiting()) return;
    aimX=Math.max(16,Math.min(344,aimX+dx*1.22f));
    aimY=Math.max(165,Math.min(509,aimY+dy*1.22f));
  }

  void begin(boolean arcade) {
    this.arcade=arcade;
    lives=maxHull=arcade?6:8;
    depart();
  }

  void depart() {
    ready=docking=stranded=false;
    x=aimX=180; y=aimY=443;
    immune=2.5f; fire=0;
  }

  void upgrade(int choice) {
    if (!docking) return;
    if (choice==0) { if(wings<4) wings++; else capacitors++; }
    if (choice==1) engine++;
    if (choice==2) { maxHull+=2; lives+=3; }
    lives=Math.min(maxHull,lives+(arcade?1:2));
    pulses=Math.min(3,pulses+1);
    chase.reset();
    stage=destination();
    leg++;
    alternate=false;
    warning=rescues=0;
    beamClock=5;
    wave=gathered=volley=0;
    boss=false;
    age=next=boost=bossTime=flash=0;
    depart();
  }

  void retry() {
    if (!stranded) return;
    credits--;
    lives=maxHull;
    pulses=2;
    ink.clear();
    for (int j=foes.size()-1;j>=0;j--) if(foes.get(j).y>300) foes.remove(j);
    depart();
    immune=4;
  }

  void pulse() {
    if (waiting() || pulses==0) return;
    pulses--;
    ink.clear();
    warning=0;
    immune=Math.max(immune,2+capacitors*.55f);
    boost=Math.max(boost,3+capacitors);
    for (Enemy e:foes) if(e.y>=0) e.hp-=5;
    cue(Cue.BLAST,x,y,0);
  }

  private void hurt() {
    if (immune>0 || waiting()) return;
    immune=arcade?1.65f:2.4f;
    chain=0;
    lives--;
    cue(Cue.HURT,x,y,0);
    if (lives==0) {
      stranded=credits>0;
      over=!stranded;
    }
  }

  private void formation(int pattern) {
    boolean mirror=(wave+stage)%2==1;
    switch(pattern) {
      case 0:
        for(int i=-2;i<=2;i++) add(MOTH,180+58*i,-12-35*Math.abs(i),0,83,i);
        break;
      case 1:
        for(int i=0;i<6;i++) add(DART,i%2==0?18:342,-12-i*39,i%2==0?82:-82,105,i%3);
        break;
      case 2:
        add(BARGE,mirror?105:255,-20,0,48,0);
        for(int i=0;i<4;i++) add(MOTH,mirror?263:97,-10-i*52,0,110,i);
        break;
      case 3:
        int gap=(wave*3+stage)%5;
        for(int j=0;j<5;j++) if(j!=gap) add(MINE,40+j*70,-20-38*(j%2),0,71,j);
        break;
      case 4:
        for(int i=0;i<4;i++) add(WISP,i%2==0?80:280,-20-i*64,0,90,i);
        break;
      case 5:
        for(int i=0;i<7;i++) add(MOTH,180,-10-i*43,0,114,0);
        break;
      case 6:
        add(BARGE,78,-25,0,58,1);
        add(BARGE,282,-25,0,58,2);
        for(int j=0;j<3;j++) add(MINE,180,-20-85*j,0,90,j);
        break;
      case 8:
        for(int i=0;i<3;i++) add(SPLITTER,65+i*115,-18-55*(i%2),0,74,i);
        break;
      case 9:
        for(int i=0;i<6;i++) add(RAIDER,mirror?320:40,-18-i*43,mirror?-106:106,92,i);
        break;
      case 7:
        for(int i=0;i<3;i++) for(int side=-1;side<=1;side+=2)
          add(i==2?WISP:DART,180+side*148,-12-i*65,-side*57,115,i);
        break;
    }
  }

  private void add(int kind,float a,float b,float u,float v,int phase) {
    foes.add(new Enemy(kind,a,b,u,v+leg*5,phase));
  }
  private void shot(float a,float b,double angle,float speed) {
    ink.add(new Dot(a,b,speed*(float)Math.sin(angle),speed*(float)Math.cos(angle)));
  }
  private void fan(float a,float b,int n,double angle,double step,float speed) {
    for(int j=0;j<n;j++) shot(a,b,angle+(j-(n-1)*.5)*step,speed);
  }

  private void startBoss() {
    pods.clear();
    boss=true; bossTime=0; bossFire=1.55f;
    for(int i=0;i<3;i++) cores[i]=i<coreCount()?CORE[stage]:0;
    ink.clear(); foes.clear();
    cue(Cue.BOSS,180,90,0);
  }
  private void bossStep(float dt) {
    bossTime+=dt;
    bossX=180+(coreCount()==3?79:coreCount()==2?88:115)*(float)Math.sin(bossTime*(.62+leg*.073));
    bossY=89+18*(float)Math.sin(bossTime*1.85);
    boolean rage=2*health()<=CORE[stage]*coreCount();
    if((bossFire-=dt)>0)return;
    volley++;
    bossFire=(rage?.88f:1.16f)*(arcade?.81f:1);
    for(int i=0;i<coreCount();i++) if(cores[i]>0) {
      float a=coreX(i);
      double target=Math.atan2(x-a,y-bossY);
      switch(stage) {
        case 5:
          fan(a,bossY,7,.8*Math.sin(volley),.24,179);
          if(volley%3==0) fan(a,bossY,3,target,.19,228);
          break;
        case 6:
          fan(a,bossY,8,volley*(i==0?.21:-.21),Math.PI/4,149);
          if(i==0 && volley%4==0) add(SPLITTER,180,-10,0,70,0);
          break;
        case 7:
          if(volley%2==0) for(int k=0;k<8;k++) shot(20+45*k,20,k%2==0?.23:-.23,152);
          else fan(a,bossY,5,target,.21,192);
          break;
        case 8:
          fan(a,bossY,4,target+(volley%2==i?.32:-.32),.19,163);
          if(volley%3==i) add(WISP,a,55,0,85,i);
          break;
        case 9:
          if(volley%3==0) fan(a,bossY,8,volley*.25+i,Math.PI/4,155);
          else fan(a,bossY,3,target,.26,165+i*17);
          if(rage && volley%4==0 && i==0) add(RAIDER,40,20,90,75,0);
          break;
        case 10:
          fan(a,bossY,5,target,.26,164);
          if(volley%2==0) add(RAIDER,330,-10,-118,91,1);
          break;
        case 11:
          fan(a,bossY,5,(i==0?1:-1)*.55*Math.cos(volley*.47),.19,191);
          break;
        case 0: fan(a,bossY,3,target,.38,141); break;
        case 1:
          fan(a,bossY,9,volley*.27,.698,136);
          if(volley%3==0) add(MINE,volley%2==0?80:280,-15,0,84,1);
          break;
        case 2: fan(a,bossY,3,i==0?.38:-.38,.32,156);
          if(volley%2==i) shot(a,bossY,target,189);
          break;
        case 3:
          int gap=1+(volley*3)%7;
          for(int k=0;k<9;k++) if(Math.abs(k-gap)>1) shot(20+k*40,35,0,144);
          fan(a,bossY,3,target,.24,170);
          break;
        case 4:
          fan(a,bossY,3,target+(i-1)*.35,.29,163);
          if(health()<=CORE[stage]) fan(a,bossY,6,volley*.43,1.047,139);
          break;
      }
    }
  }

  private void finishStage() {
    bonus=1000*(leg+1)+gathered*120+lives*100;
    if(success()) {
      completed++;
      bonus+=5000;
      lives=Math.min(maxHull,lives+2);
    }
    warning=0;
    chase.reset();
    score+=bonus;
    ink.clear(); foes.clear(); shots.clear(); mail.clear();
    chain=0; chainTime=0;
    if(stage==FINAL) won=over=true;
    else docking=true;
    cue(Cue.CLEAR,180,100,bonus);
  }

  void advance(float seconds) {
    // Keep fast bolts from crossing a small target between rendered frames.
    while(seconds>0 && !waiting()) {
      float dt=Math.min(1/90f,seconds);
      step(dt);
      seconds-=dt;
    }
  }

  private void step(float dt) {
    time+=dt; age+=dt;
    chase.tick(dt);
    if(chase.remaining>0 && Math.hypot(chase.starX()-x,chase.starY()-y)<31 && chase.collect()) {
      score+=StarBonus.PRIZE;
      cue(Cue.PRIZE,x,y,StarBonus.PRIZE);
    }
    immune-=dt; boost-=dt; flash-=dt;
    if((chainTime-=dt)<=0) chain=0;
    x+=(aimX-x)*dt*24;
    y+=(aimY-y)*dt*24;
    if(laserZone()) {
      if ((beamClock-=dt)<=0) {
        beamClock=boss?4.5f:6;
        warning=1.6f;
        beamX=x;
      }
      if(warning>0 && (warning-=dt)>0 && warning<.38f && Math.abs(x-beamX)<25) {
        hurt();
        if(waiting()) return;
      }
    }
    for(int i=pods.size()-1;i>=0;i--) {
      Dot p=pods.get(i);
      p.move(dt);
      if(Math.hypot(p.x-x,p.y-y)<45) {
        rescues++;
        score+=500;
        immune=Math.max(immune,1.8f);
        pods.remove(i);
        cue(Cue.ARMOR,x,y,500);
      } else if(p.outside()) pods.remove(i);
    }
    if(!boss && age>=next) {
      if(wave==waveCount()) startBoss();
      else {
        formation(ROUTES[stage].charAt(wave)-'0');
        if(rescueZone() && wave%2==0) pods.add(new Dot(50+(wave*73)%260,0,0,88));
        wave++;
        next+=BEAT;
      }
    }
    if(boss) bossStep(dt);
    if((fire-=dt)<=0) {
      fire+=.138f/(1+.18f*engine);
      shots.add(new Dot(x,y-15,0,-560));
      if(boost>0 || wings>0) for(int side=-1;side<=1;side+=2)
        shots.add(new Dot(x+side*7,y-9,side*(wings>=2?42:86),-525));
      if(wings>=3 || (wings>0 && boost>0)) for(int side=-1;side<=1;side+=2)
        shots.add(new Dot(x+side*10,y-6,side*169,-480));
      if(wings==4) shots.add(new Dot(x+6,y-15,0,-560));
    }
    for(int j=shots.size()-1;j>=0;j--) {
      Dot s=shots.get(j);
      s.move(dt);
      boolean hit=false;
      for(Enemy e:foes) if(e.hp>0 && e.y>0 && Math.abs(e.x-s.x)<(e.kind==BARGE?23:15)
          && Math.abs(e.y-s.y)<15) {
        e.hp--; e.flash=.08f; hit=true; break;
      }
      if(!hit && boss && Math.abs(s.y-bossY)<20) {
        for(int i=0;i<coreCount();i++) if(cores[i]>0 && Math.abs(s.x-coreX(i))<22) {
          hit=true;
          flash=.065f;
          score+=12;
          cores[i]=Math.max(0,cores[i]-coreDamage());
          if(cores[i]==0) cue(Cue.SEAL,coreX(i),bossY,0);
          if(health()==0) { finishStage(); return; }
          break;
        }
      }
      if(hit || s.outside()) shots.remove(j);
    }
    for(int j=foes.size()-1;j>=0;j--) {
      Enemy e=foes.get(j);
      if(e.hp<=0) {
        foes.remove(j);
        if(e.kind==SPLITTER && e.y>0) for(int side=-1;side<=1;side+=2)
          add(DART,e.x,e.y,side*84,119,side);
        kills++;
        longest=Math.max(longest,++chain);
        chainTime=3.2f;
        if(chase.hit(chain)) cue(Cue.CHASE,chase.starX(),chase.starY(),0);
        int points=(e.kind==BARGE?180:60)*Math.min(5,1+chain/4);
        score+=points;
        if(kills%3==0 || e.kind==BARGE) mail.add(new Dot(e.x,e.y,0,112));
        cue(Cue.HIT,e.x,e.y,points);
        continue;
      }
      e.move(dt);
      e.flash-=dt;
      if(e.y<0)continue;
      e.age+=dt;
      if(e.kind==RAIDER && (e.x<15 || e.x>345)) e.vx=-e.vx;
      if(e.kind==MOTH) e.x+=dt*105*(float)Math.cos(e.age*2.5+e.phase);
      if(e.kind==WISP) e.x+=dt*Math.max(-95,Math.min(95,x-e.x));
      if(e.kind==BARGE) e.x+=dt*55*(float)Math.cos(e.age*1.7);
      e.x=Math.max(14,Math.min(346,e.x));
      if(e.y<315 && (e.fire-=dt)<=0) {
        double dir=Math.atan2(x-e.x,y-e.y);
        if(e.kind==RAIDER) fan(e.x,e.y,2,dir,.4,156);
        else if(e.kind==MINE) fan(e.x,e.y,6,.1,Math.PI/3,108);
        else if(e.kind==BARGE) fan(e.x,e.y,3,dir,.33,122+leg*8);
        else if(e.kind!=DART || j%2==0) shot(e.x,e.y,dir,118+leg*10);
        if (arcade && stage>0 && e.kind==WISP) fan(e.x,e.y,2,dir,.56,166);
        e.fire=e.kind==BARGE?1.85f:10;
      }
      if(Math.hypot(e.x-x,e.y-y)<18) { foes.remove(j); hurt(); if(waiting())return; }
      else if(e.y>560) foes.remove(j);
    }
    for(int i=ink.size()-1;i>=0;i--) {
      Dot d=ink.get(i);
      d.move(dt*(arcade?1.17f:1));
      if(Math.hypot(d.x-x,d.y-y)<(arcade?11:9)) { ink.remove(i); hurt(); if(waiting())return; }
      else if(d.outside()) ink.remove(i);
    }
    for(int i=mail.size()-1;i>=0;i--) {
      Dot d=mail.get(i);
      d.move(dt);
      if(Math.hypot(d.x-x,d.y-y)<49) {
        mail.remove(i);
        score+=150;
        gathered++; delivered++; boost=4;
        if(delivered%4==0) {
          pulses=Math.min(3,pulses+1);
          if (!arcade || delivered%12==0) lives=Math.min(maxHull,lives+1);
          cue(Cue.ARMOR,x,y,0);
        } else cue(Cue.MAIL,x,y,150);
      } else if(d.outside()) mail.remove(i);
    }
  }
}

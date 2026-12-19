package com.ghostaku.arcade;

/** Fixed-step shrine table. Positions in table pixels, velocities per second. */
class FoxTable {
  static final float[][] RAILS = {
    {9,560,9,68}, {9,68,60,14}, {60,14,290,14}, {290,14,349,73},
    {349,73,349,550}, {321,85,321,550},
    {9,418,80,485}, {321,418,250,485},
    {47,362,95,427}, {283,362,235,427},
    {47,362,47,391}, {283,362,283,391},
    {47,391,95,427}, {283,391,235,427}
  };
  final int[] Y;
  final boolean space;
  static final int DUEL=3;
  private static final int[] ORBIT_ORDER={4,0,2,1,5,3,1,2,0,3};
  private static final int[] SHRINE_ORDER={0,4,1,5,2,3,4,5,2,3};
  int startLoops, startSpins, startCaptures, startGates, duelHits;
  int round() { return (night-1)%6; }
  int mark() { return (space?ORBIT_ORDER:SHRINE_ORDER)[duelHits%10]; }
  int routes() { return loops-startLoops+gates-startGates; }
  int locks() { return captures-startCaptures; }
  int turns() { return spins-startSpins; }
  boolean bankCleared;
  float fieldTime, chargeBonus;
  FoxTable() { this(false); }
  FoxTable(boolean space) {
    this.space=space;
    Y=space?new int[]{99,99,245,61,265,265}:new int[]{142,142,232,74,225,225};
    if(space) {
      centers[0]=86; centers[1]=244;
      centers[4]=62; centers[5]=268;
    }
  }

  int weakPoint() {
    if(!space || bells>=3) return 3;
    if(bells==2) return 3;
    return contract()==1?1-bells:bells;
  }

  boolean unlocked() {
    if(round()==3) return routes()>=3;
    if(round()==4) return bankCleared && locks()>=2;
    if(round()==5) return routes()>=2 && locks()>=2 && turns()>=5;
    if(!space) return contract()!=2 || extraBall;
    switch(contract()) {
      case 1: return bankCleared || spins-startSpins>=3;
      case 2: return loops>startLoops || captures-startCaptures>=2;
      default: return true;
    }
  }

  // Each orbit or festival is one leg of a six-leg run.
  boolean intermission() { return won && round()!=5; }
  void continueRun(boolean reserve) {
    if(!won) return;
    if(reserve) balls++;
    else chargeBonus=Math.min(3,chargeBonus+1);
    nextNight();
  }

  private void gravity(Ball b) {
    float dx=165-b.x, dy=307-b.y, distance=(float)Math.hypot(dx,dy);
    if(distance>84 || distance<1) return;
    float strength=(1-distance/84)*STEP/distance;
    float radial=contract()==1?-460:350;
    float twist=contract()==2?690:290;
    b.vx+=(radial*dx-twist*dy)*strength;
    b.vy+=(radial*dy+twist*dx)*strength;
  }
  final float[] centers = {80,250,165,165,43,287};
  final boolean[] lit = new boolean[6];
  final float[] glow = new float[6];
  static final float STEP = 1f / 240;
  static final int LANTERNS = 0, DRUMS = 1, FINALE = 2;
  final StarBonus chase=new StarBonus();
  enum Cue { CHASE, PRIZE, RAIL, FLIP, HIT, LIGHT, MULTI, FINALE, SAVE, DRAIN, SKILL, SHIELD, GATE, JACKPOT, TILT, NUDGE, HUNT, RAMP, DROP, BANK, SPIN, KICK, WIND, WELL, DUEL }
  void cue(Cue event, float x, float y, int points) {}

  static final class Ball {
    float x, y, vx, vy, slow, charged, gateWindow, ride, kickDelay, hold;
    int side, successiveKicks;
    boolean active;
    void reset(float a, float b, float u, float v) {
      active = true;
      successiveKicks=0;
      x = a;
      y = b;
      vx = u;
      vy = v;
      hold = ride = kickDelay = slow = charged = gateWindow = 0;
    }
  }

  final Ball[] field = {new Ball(),new Ball(),new Ball()};
  float leftAngle = .36f, rightAngle = .36f, power, comboTime, grace;
  private float remainder, cooldown, clock;
  int night = 1, score, balls = 3, lights, stage, drums, bells, combo, bestCombo;
  boolean ready = true, over, won, left, right, charging, shield;
  private boolean shieldEarned;
  float huntTime, heat, tilt, nudgeDelay;
  int huntTarget = -1, jackpots, gates;
  boolean extraBall;

  // A raised wireform carries the ball clear of the bumpers to the opposite inlane.
  static final int[][] TRACK = {{61,309},{43,287},{22,257},{22,201},{25,142},
      {29,76},{63,41},{113,23},{165,23},{217,23},{267,41},{301,76},
      {305,142},{308,201},{308,257},{308,316},{304,375},{297,414},{266,447}};
  int drops, loops, spins, captures;
  float frenzy;
  final float[] wind = new float[2], kick = new float[2];

  private void travel(Ball b) {
    b.ride += STEP*19;
    int last=TRACK.length-1;
    int i=Math.min(last-1,(int)b.ride);
    float t=Math.min(1,b.ride-i);
    int[] a=TRACK[i], z=TRACK[i+1];
    float x=a[0]+(z[0]-a[0])*t;
    b.x=b.side==1?x:330-x;
    b.y=a[1]+(z[1]-a[1])*t;
    b.vx=b.side*(z[0]-a[0])*19;
    b.vy=(z[1]-a[1])*19;
    if (b.ride>=last) {
      b.ride=0;
      b.vx=-b.side*(170+loops%5*26);
      b.vy=130+loops%4*20;
    }
  }

  private void devices(Ball b) {
    // Catch only an aimed, ascending flipper shot. Free falls stay on the main deck.
    if (b.gateWindow>0 && b.vy<0 && Math.abs(b.y-350)<12 &&
        Math.abs(Math.abs(b.x-165)-66)<12) {
      b.side=b.x<165?1:-1;
      b.x=165-66*b.side;
      b.y=350;
      b.vx=b.vy=b.gateWindow=0;
      b.hold=.48f;
      captures++;
      score+=500;
      cue(Cue.WELL,b.x,b.y,500);
      return;
    }
    float prev=b.y-b.vy*STEP;
    if (b.gateWindow>0 && b.vy < -140 && prev>309 && b.y<=309 &&
        Math.abs(Math.abs(b.x-165)-104)<22) {
      b.gateWindow=0;
      b.side=b.x<165?1:-1;
      loops++;
      int award=frenzy>0?2400:800;
      score+=award;
      cue(Cue.RAMP,b.x,309,award);
      if(chase.side==(b.x<165?0:1) && chase.collect()) {
        score+=StarBonus.PRIZE;
        cue(Cue.PRIZE,b.x,309,StarBonus.PRIZE);
      }
      travel(b);
      return;
    }
    for (int i=0;i<2;i++) {
      float x=i==0?91:239;
      if ((prev>196)!=(b.y>196) && Math.abs(b.x-x)<20 && wind[i]<.6f) {
        wind[i]=1;
        b.vx+=i==0?80:-80;
        spins++;
        score+=150;
        cue(Cue.SPIN,x,196,150);
        if (spins%5==0 && (round()<3 || !shieldEarned)) {
          if(round()>=3) shieldEarned=true;
          shield=true;
          cue(Cue.WIND,x,196,0);
        }
      }
    }
    if (frenzy>0) return;
    for (int j=0;j<3;j++) {
      int x=131+j*34;
      if ((drops & (1<<j))!=0 || Math.abs(b.x-x)>19 || Math.abs(b.y-149)>13) continue;
      float vx=b.vx, vy=b.vy;
      segment(b,x-9,149,x+9,149,4,0,.91f);
      if (vx==b.vx && vy==b.vy) continue;
      drops|=1<<j;
      if (drops==7) { frenzy=15; bankCleared=true; }
      int award=drops==7?1200:200;
      score+=award;
      cue(drops==7?Cue.BANK:Cue.DROP,x,149,award);
      break;
    }
  }

  void nudge(int direction) {
    if (ready || over || tilt > 0 || nudgeDelay > 0) return;
    nudgeDelay = .35f;
    heat += .4f;
    if (heat > 1) {
      tilt = 1.6f;
      combo = 0;
      comboTime = 0;
      cue(Cue.TILT,165,478,0);
      return;
    }
    for (Ball b : field) if (b.active && b.hold==0 && b.ride==0) {
      b.vx += direction * 192;
      b.vy -= 105;
    }
    cue(Cue.NUDGE,165,478,0);
  }

  // Ascending through either paper gate feeds the opposite side of the table.
  private void passage(Ball b) {
    boolean west = b.x >= 20 && b.x <= 61;
    if (!west && (b.x < 269 || b.x > 310)) return;
    if (b.gateWindow <= 0 || b.vy >= 0 || b.y > 179 || b.y - b.vy * STEP <= 179) return;
    gates++;
    score += 250;
    if (huntTarget < 0 && stage!=DUEL) {
      huntTarget = 2;
      huntTime = 12;
    }
    cue(Cue.GATE,b.x,179,250);
    b.x = west ? 280 : 50;
    b.y = 69;
    b.vx = west ? -310 : 310;
    b.vy = 320;
    b.gateWindow = 0;
  }

  int activeCount() {
    int count = 0;
    for (Ball b : field) if (b.active) count++;
    return count;
  }

  void release() {
    left = right = charging = false;
    power = 0;
  }

  void nextNight() {
    if (!won) return;
    night++;
    chase.reset();
    duelHits=0;
    startGates=gates;
    startLoops=loops;
    startCaptures=captures;
    startSpins=spins;
    fieldTime=0;
    bankCleared=false;
    drops=0;
    frenzy=wind[0]=wind[1]=kick[0]=kick[1]=0;
    huntTarget = -1;
    heat = tilt = nudgeDelay = huntTime = 0;
    extraBall = false;
    ready = true;
    won = over = shield = false;
    release();
    for (Ball b : field) b.active = false;
    java.util.Arrays.fill(lit,false);
    java.util.Arrays.fill(glow,0);
    centers[2] = 165;
    comboTime = grace = clock = remainder = cooldown = 0;
    stage = LANTERNS;
    lights = drums = bells = combo = 0;
    leftAngle = rightAngle = .36f;
  }

  // Three alternating contracts on the same table: free order, procession, firework.
  int contract() { return (night-1)%3; }
  int nextLamp() {
    if (space || contract()!=1 || stage!=LANTERNS || lights>=3) return -1;
    return lights==0 ? 0 : lights==1 ? 2 : 1;
  }
  boolean bellOpen() { return lights==3 && unlocked(); }

  int difficulty() { return Math.min(night-1,5); }
  float chargeDuration() { return 3.5f + chargeBonus - difficulty() * .25f; }

  void launch() {
    if (!ready || over) return;
    ready = false;
    field[0].reset(335,524,0,-830 - 215 * power - 26 * difficulty());
    grace = 5;
    shieldEarned = false;
    if (power >= .69f && power <= .82f) {
      score += 400;
      cue(Cue.SKILL, 280, 325, 400);
    }
    release();
  }

  void advance(float dt) {
    if (charging) power = Math.min(1, power + dt * 1.2f);
    if (ready || over) return;
    remainder += dt;
    while (remainder >= STEP && !ready && !over) {
      remainder -= STEP;
      step();
    }
  }

  private void step() {
    clock += STEP;
    chase.tick(STEP);
    fieldTime += STEP;
    if (frenzy>0 && (frenzy-=STEP)<=0) drops=0;
    for(int i=0;i<2;i++) {
      wind[i]=Math.max(0,wind[i]-STEP);
      kick[i]=Math.max(0,kick[i]-STEP);
    }
    nudgeDelay -= STEP;
    heat = Math.max(0,heat - .10f * STEP);
    if (tilt > 0 && (tilt -= STEP) <= 0) heat = 0;
    if (huntTarget >= 0 && (huntTime -= STEP) <= 0) huntTarget = -1;
    cooldown -= STEP;
    grace = Math.max(0, grace - STEP);
    comboTime = Math.max(0, comboTime - STEP);
    if (comboTime == 0) combo = 0;
    for (int i = 0; i < glow.length; i++) glow[i] -= STEP;
    float oldX = centers[2];
    if (space) centers[2]=165+42*(float)Math.sin(fieldTime*(1.8f+.3f*contract()));
    else if (stage != LANTERNS) centers[2] = 165 + 49 * (float)Math.sin(clock * (2.2f + difficulty() * .23f));
    float oldLeft = leftAngle, oldRight = rightAngle;
    leftAngle = swing(leftAngle,left && tilt <= 0);
    rightAngle = swing(rightAngle,right && tilt <= 0);
    for (Ball b : field) {
      if (!b.active || over) continue;
      b.charged = Math.max(0,b.charged-STEP);
      if (b.hold>0) {
        b.hold=Math.max(0,b.hold-STEP);
        if (b.hold==0) {
          b.vx=b.side*(captures%3==0?265:captures%3==1?-62:98);
          b.vy=-716;
          if (stage==FINALE) b.charged=chargeDuration();
        }
        continue;
      }
      if (b.ride>0) { travel(b); continue; }
      b.kickDelay-=STEP;
      if(space) gravity(b);
      b.vy += (720 + 52 * difficulty()) * STEP;
      b.x += b.vx * STEP;
      b.y += b.vy * STEP;
      b.gateWindow -= STEP;
      devices(b);
      if (b.ride>0 || b.hold>0) continue;
      passage(b);
      for (float[] r : RAILS) segment(b,r[0],r[1],r[2],r[3],4,0,.87f);
      if (b.vy > 0 && b.x > 320 && b.y < 85) segment(b,321,85,349,85,2,0,.8f);
      flipper(b,80,1,leftAngle,oldLeft);
      flipper(b,250,-1,rightAngle,oldRight);
      for (int i = 0; i < centers.length; i++)
        bumper(b,i,i == 2 ? (centers[2] - oldX)/STEP : 0);
      float speed = (float)Math.hypot(b.vx,b.vy);
      float limit = 1050 + 26 * difficulty();
      if (speed > limit) { b.vx *= limit/speed; b.vy *= limit/speed; }
      b.slow = speed < 38 ? b.slow + STEP : 0;
      if (b.slow > .65f) {
        b.vx = b.x > 165 ? -170 : 170;
        b.vy = -350;
        b.slow = 0;
      }
      if (!over && (b.y > 537 || (b.y > 489 && (b.x < 70 || (b.x > 260 && b.x < 321))))) drain(b);
    }
    for (int i=0; i<field.length; i++)
      for (int j=i+1; j<field.length; j++)
        if (field[i].active && field[j].active && field[i].ride==0 && field[j].ride==0 && field[i].hold==0 && field[j].hold==0) collide(field[i],field[j]);
  }

  private void drain(Ball b) {
    b.active = false;
    if (activeCount() > 0) return;
    if (grace > 0 || shield) {
      if (grace > 0) grace = 0;
      else shield = false;
      b.reset(165,531,0,-790);
      cue(Cue.SAVE,165,525,0);
      return;
    }
    combo = 0;
    comboTime = 0;
    huntTarget = -1;
    heat = tilt = nudgeDelay = 0;
    release();
    chase.reset();
    if (--balls == 0) { over = true; return; }
    ready = true;
    leftAngle = rightAngle = .36f;
    remainder = 0;
    cue(Cue.DRAIN,165,525,0);
  }

  private static void collide(Ball a, Ball b) {
    float dx = b.x-a.x, dy = b.y-a.y;
    float d = (float)Math.hypot(dx,dy);
    if (d >= 16) return;
    float nx = d == 0 ? 1 : dx/d, ny = d == 0 ? 0 : dy/d;
    float correction = (16-d)*.5f;
    a.x -= nx*correction; a.y -= ny*correction;
    b.x += nx*correction; b.y += ny*correction;
    float speed = (a.vx-b.vx)*nx + (a.vy-b.vy)*ny;
    if (speed <= 0) return;
    float kick = speed*.96f;
    a.vx -= nx*kick; a.vy -= ny*kick;
    b.vx += nx*kick; b.vy += ny*kick;
  }

  private void bumper(Ball b, int i, float drift) {
    float dx = b.x-centers[i], dy = b.y-Y[i];
    float radius = i >= 4 ? 25 : i == 3 ? 28 : 31;
    float d = (float)Math.hypot(dx,dy);
    if (d >= radius || d < .001f) return;
    float nx = dx/d, ny = dy/d;
    b.x = centers[i] + nx*radius;
    b.y = Y[i] + ny*radius;
    float incoming = (b.vx-drift)*nx + b.vy*ny;
    if (incoming >= 0) return;
    float impulse = Math.max(i >= 4 ? 480 : 390, -incoming*.93f + 72) - incoming;
    b.vx += nx*impulse;
    b.vy += ny*impulse;
    if (glow[i] > 0) return;
    b.successiveKicks=0;
    glow[i] = .16f;
    hit(i,b);
  }

  void hit(int i, Ball b) {
    int multi = activeCount() > 1 ? 2 : 1;
    comboTime = 2.6f;
    bestCombo = Math.max(bestCombo, ++combo);
    if (stage!=DUEL && chase.hit(combo)) cue(Cue.CHASE,chase.side==0?61:269,309,0);
    if (combo >= (round()<3?5:9) && !shieldEarned) {
      shield = shieldEarned = true;
      cue(Cue.SHIELD,165,525,0);
    }
    int points = (frenzy>0?2:1) * (50 + 10 * difficulty()) * Math.min(combo,5) * multi;
    Cue event = Cue.HIT;
    if (stage==DUEL && i==mark()) {
      points+=1500*multi;
      event=Cue.LIGHT;
      if(++duelHits==10) {
        points+=10000;
        won=over=true;
      }
    } else if (stage == LANTERNS && i < 3 && !lit[i] && (nextLamp()<0 || nextLamp()==i)) {
      lit[i] = true;
      lights++;
      points += 250;
      event = Cue.LIGHT;
    } else if (stage == LANTERNS && bellOpen() && i == 3) {
      stage = DRUMS;
      clock = 0;
      field[1].reset(space?102:60,268,260,-410);
      field[2].reset(space?228:270,268,-260,-410);
      points += 1000;
      event = Cue.MULTI;
    } else if (stage == DRUMS && i >= 4 && !lit[i]) {
      lit[i] = true;
      points += 500 * multi;
      event = Cue.LIGHT;
      if (++drums == 2) {
        stage = FINALE;
        event = Cue.FINALE;
      }
    } else if (stage == FINALE && i == weakPoint() && b.charged > 0) {
      b.charged = 0;
      points += 1000 * multi;
      event = Cue.LIGHT;
      if (++bells == 3) {
        points += 500 * (balls - 1);
        if(round()!=5) won=over=true;
        else {
          stage=DUEL;
          chase.reset();
          event=Cue.DUEL;
          huntTarget=-1;
          for(int j=0;j<field.length;j++) {
            field[j].charged=0;
            if(!field[j].active) field[j].reset(95+j*70,310,(1-j)*130,-430);
          }
        }
      }
    }
    score += points;
    cue(event,centers[i],Y[i],points);
    if (i == huntTarget) {
      if (i == 2) {
        huntTarget = 3;
        cue(Cue.HUNT,165,230,0);
      } else {
        huntTarget = -1;
        jackpots++;
        int prize = 3000 * multi;
        score += prize;
        if (!extraBall) {
          balls++;
          extraBall = true;
        }
        cue(Cue.JACKPOT,165,74,prize);
      }
    }
  }

  private static float swing(float a, boolean held) {
    return held ? Math.max(-.56f,a-14*STEP) : Math.min(.36f,a+8*STEP);
  }

  private void flipper(Ball b, float px, int side, float angle, float previous) {
    segment(b,px,485,px+side*70*(float)Math.cos(angle),485+70*(float)Math.sin(angle),
        7,side*(angle-previous)/STEP,.66f);
  }

  // Bounce relative to the moving contact point, so the tip hits harder than the pivot.
  private void segment(Ball b, float ax, float ay, float bx, float by, float width,
      float omega, float bounce) {
    float dx = bx-ax, dy = by-ay;
    float t = Math.max(0,Math.min(1,((b.x-ax)*dx+(b.y-ay)*dy)/(dx*dx+dy*dy)));
    float nx = b.x-ax-t*dx, ny = b.y-ay-t*dy;
    float d2 = nx*nx+ny*ny, radius = 8+width;
    if (d2 >= radius*radius || d2 < .00001f) return;
    float d = (float)Math.sqrt(d2);
    nx /= d; ny /= d;
    b.x += nx*(radius-d);
    b.y += ny*(radius-d);
    float approach = (b.vx+omega*t*dy)*nx+(b.vy-omega*t*dx)*ny;
    if (approach >= 0) return;
    b.vx -= (1+bounce)*approach*nx;
    b.vy -= (1+bounce)*approach*ny;
    if (omega!=0) b.successiveKicks=0;
    if (b.successiveKicks<2 && ay==362 && by==427 && ny<0 && approach < -75 && b.kickDelay<=0) {
      b.successiveKicks++;
      b.kickDelay=1.2f;
      int side=ax<165?0:1;
      kick[side]=.2f;
      b.vx=(side==0?1:-1)*Math.max(340,Math.abs(b.vx));
      b.vy=Math.min(-275,b.vy);
      score+=100;
      cue(Cue.KICK,b.x,b.y,100);
    }
    if (omega*dx < 0 && ny < -.2f) {
      b.gateWindow = 2.5f;
      if (stage == FINALE) b.charged = chargeDuration();
    }
    if (approach < -180 && cooldown <= 0) {
      cooldown = .085f;
      cue(omega != 0 ? Cue.FLIP : Cue.RAIL,b.x,b.y,0);
    }
  }
}

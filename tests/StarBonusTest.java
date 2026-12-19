package com.ghostaku.arcade;

public final class StarBonusTest {
  static void check(boolean valid,String reason) {
    if(!valid) throw new AssertionError(reason);
  }

  public static void main(String[] args) {
    StarBonus bonus=new StarBonus();
    for(int i=0;i<8;i++)check(!bonus.hit(i),"premature activation");
    check(bonus.hit(8),"start");
    bonus.tick(3);
    check(!bonus.hit(16) && bonus.remaining==5,"active timer overwritten");
    bonus.tick(5);
    check(!bonus.collect(),"expired reward");
    check(bonus.hit(24) && bonus.collect() && !bonus.collect(),"single reward");
    for(boolean orbit:new boolean[]{true,false}) {
      FoxTable t=new FoxTable(orbit);
      t.launch();
      FoxTable.Ball b=t.field[0];
      for(int i=0;i<8;i++)t.hit(0,b);
      check(t.chase.remaining==8,"no table chase");
      b.reset(61,310,0,-500); b.gateWindow=1;
      t.advance(.01f);
      check(t.loops==1 && t.chase.wins==0,"wrong ramp");
      int before=t.score;
      b.reset(269,310,0,-500); b.gateWindow=1;
      t.advance(.01f);
      check(t.loops==2 && t.score-before==5800 && t.chase.wins==1,"ramp prize");
    }
    StarRoute s=new StarRoute();
    s.begin(false);
    s.chain=7;
    s.chainTime=3;
    StarRoute.Enemy e=new StarRoute.Enemy(0,20,100,0,0,0);
    e.hp=0;
    s.foes.add(e);
    s.advance(.01f);
    check(s.chase.remaining==8,"no flight chase");
    int score=s.score;
    s.aimX=s.x=s.chase.starX();
    s.aimY=s.y=s.chase.starY();
    s.advance(.05f);
    check(s.chase.wins==1 && s.score==score+5000,"star prize");
    System.out.println("PASS: chase activation, timeout, scoring and both ramps");
  }
}

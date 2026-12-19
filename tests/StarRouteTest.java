package com.ghostaku.arcade;

import java.util.Random;

/** Drives the same relative controls as the touch surface, without injecting damage or score. */
public final class StarRouteTest {
  static void check(boolean ok, String message) {
    if (!ok) throw new AssertionError(message);
  }

  static StarRoute fly(boolean hard, int seed, boolean armor) {
    Random random = new Random(seed);
    StarRoute s = new StarRoute();
    s.begin(hard);
    int next = 0;
    for (int f=0; f<60*1800 && !s.over; f++) {
      if (s.stranded) s.retry();
      if (s.docking) s.alternate=(seed/(s.stage==4?2:4))%2==1;
      if (s.docking) s.upgrade(armor ? 2 : s.wings < 1 ? 0 : 1);
      if (f >= next) {
        next = f+5+random.nextInt(9);
        float target = 180;
        if (s.boss) {
          for (int i=0;i<s.coreCount();i++)
            if (s.cores[i]>0) { target=s.coreX(i); break; }
        } else if (!s.foes.isEmpty()) target=s.foes.get(0).x;
        for (StarRoute.Dot letter:s.mail) if (letter.y>295) target=letter.x;
        for (StarRoute.Dot d:s.ink) if (Math.hypot(d.x-s.x,d.y-s.y)<59) {
          target=s.x+(d.x>s.x ? -78 : 78);
          if (s.pulses>0 && s.immune<=0) s.pulse();
          break;
        }
        for(StarRoute.Dot pod:s.pods) if(pod.y>300) target=pod.x;
        if(s.warning>0 && Math.abs(target-s.beamX)<40) target=s.beamX>180?s.beamX-75:s.beamX+75;
        s.pilot((target-s.aimX)*.81f,(440-s.aimY)*.81f);
      }
      s.advance(1/60f);
      check(s.lives<=s.maxHull && s.pulses<=3 && s.credits>=0,"resources");
    }
    check(s.over,"route stalled");
    if (s.won) check(s.time>600 && s.stage==9 && s.leg==9 && s.health()==0,"short circuit");
    return s;
  }

  public static void main(String[] args) {
    StarRoute s=new StarRoute();
    s.advance(8);
    check(s.time==0,"waiting to depart");
    s.begin(false);
    s.advance(30);
    check(!s.over && s.stage==0 && !s.boss,"opening length");
    for (boolean hard:new boolean[]{false,true}) {
      float min=1800, max=0, sum=0;
      int wins=0;
      for (int seed=0;seed<24;seed++) {
        StarRoute result=fly(hard,seed,seed%2==1);
        if (result.won) {
          min=Math.min(min,result.time);
          max=Math.max(max,result.time);
          sum+=result.time;
          wins++;
        }
      }
      check(wins>0,"route unreachable");
      System.out.printf("PASS: %s %d/24 wins, active seconds %.1f-%.1f mean %.1f%n",
          hard?"arcade":"tour",wins,min,max,sum/wins);
    }
  }
}

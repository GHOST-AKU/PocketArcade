package com.ghostaku.arcade;

import java.util.Random;

/** Exercise the full campaign using only the two flippers and the launch plunger. */
public final class CircuitTest {
  public static void main(String[] args) {
    for(boolean orbit:new boolean[]{true,false}) {
      float total=0, shortest=Float.MAX_VALUE, longest=0;
      int wins=0;
      for(int seed=0;seed<60;seed++) {
        FoxTable t=new FoxTable(orbit);
        Random random=new Random(seed);
        int frame=0;
        for(;frame<54000;frame++) {
          if(t.over) {
            if(!t.intermission()) break;
            int oldNight=t.night, oldScore=t.score;
            t.continueRun(seed%2==0);
            if(t.night!=oldNight+1 || t.score!=oldScore || !t.ready || t.over)
              throw new AssertionError("campaign progression");
          }
          if(t.ready) {
            t.power=random.nextFloat();
            t.launch();
          }
          if(frame%3==0) {
            t.left=t.right=false;
            for(FoxTable.Ball b:t.field) if(b.active && b.y>447 && b.vy>0) {
              if(b.x<165) t.left=true;
              else t.right=true;
            }
          }
          t.advance(1f/60);
        }
        if(frame==54000) throw new AssertionError("stalled campaign "+orbit+" seed "+seed);
        if(t.won) {
          if(t.night!=6 || t.duelHits!=10) throw new AssertionError("early victory");
          wins++;
          total+=frame/60f;
          shortest=Math.min(shortest,frame/60f);
          longest=Math.max(longest,frame/60f);
        }
      }
      if(wins==0) throw new AssertionError("unreachable circuit");
      System.out.printf("PASS: %s %d/60 wins %.1f-%.1f mean %.1fs%n",
          orbit?"orbit":"shrine",wins,shortest,longest,total/wins);
    }
  }
}

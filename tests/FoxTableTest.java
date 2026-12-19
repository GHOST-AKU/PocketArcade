package com.ghostaku.arcade;

import java.util.Random;

public class FoxTableTest {
  static void check(boolean ok, String message) {
    if (!ok) throw new AssertionError(message);
  }

  public static void main(String[] args) {
    FoxTable t = new FoxTable();
    t.charging = true;
    t.advance(.625f);
    t.launch();
    check(t.score == 400 && t.activeCount() == 1, "skill launch");
    FoxTable.Ball b = t.field[0];
    t.hit(3,b);
    check(t.stage == 0, "bell locked");
    for (int j = 0; j < 4; j++) t.hit(j,b);
    check(t.activeCount() == 3 && t.shield, "multiball and five-hit rescue");
    for (int j = 1; j < 3; j++) t.field[j].reset(165,540,0,10);
    t.advance(.01f);
    check(t.activeCount() == 1 && t.balls == 3, "bonus balls drain first");
    b.reset(165,540,0,10);
    t.advance(.01f);
    check(t.grace == 0 && t.shield && t.balls == 3, "opening protection");
    b.reset(165,540,0,10);
    t.advance(.01f);
    check(!t.shield && t.balls == 3, "shield spent");
    t.hit(4,b);
    t.hit(4,b);
    check(t.drums == 1, "distinct drums");
    t.hit(5,b);
    t.hit(3,b);
    check(t.bells == 0, "no passive win");
    for (int i = 0; i < 3; i++) {
      b.charged = 1;
      t.hit(3,b);
      check(b.charged == 0, "one bell per charge");
    }
    check(t.won && t.over, "festival complete");
    int score = t.score;
    t.nextNight();
    check(t.night == 2 && t.ready && !t.over && t.score == score && t.lights == 0,
        "carry score and reset objectives");

    check(t.nextLamp()==0,"procession order");
    t.launch();
    t.hit(1,t.field[0]);
    check(t.lights==0,"out of order lamp");
    t.nudge(1);
    t.advance(.4f);
    t.nudge(-1);
    t.advance(.4f);
    t.nudge(1);
    check(t.tilt>0,"tilt penalty");
    FoxTable gate = new FoxTable();
    gate.launch();
    FoxTable.Ball runner=gate.field[0];
    runner.reset(40,180,0,-340);
    runner.gateWindow=1;
    gate.advance(.01f);
    check(gate.gates==1 && runner.x>240 && gate.huntTarget==2,"portal and target");
    gate.hit(2,runner);
    gate.hit(3,runner);
    check(gate.jackpots==1 && gate.balls==4 && gate.huntTarget<0,"extra ball");
    FoxTable machine=new FoxTable();
    machine.launch();
    FoxTable.Ball probe=machine.field[0];
    for(int side : new int[]{-1,1}) {
      probe.reset(165+104*side,310,0,-550);
      probe.gateWindow=1;
      machine.advance(.01f);
      check(probe.ride>0,"ramp entry");
      machine.advance(.95f);
      check(probe.ride==0 && (probe.x-165)*side<0,"opposite return");
      probe.reset(165+66*side,355,0,-400);
      probe.gateWindow=1;
      machine.advance(.02f);
      check(probe.hold>0 && probe.vy==0,"capture");
      machine.advance(.48f);
      check(probe.hold==0 && probe.vy<-600,"eject");
    }
    for(int i=0;i<3;i++) {
      probe.reset(131+i*34,162,0,-320);
      machine.advance(.01f);
      check(probe.vy>0,"target rebounds");
    }
    check(machine.drops==7 && machine.frenzy>14,"bonus");
    machine.spins=4;
    probe.reset(91,197,0,-300);
    machine.advance(.015f);
    check(machine.shield && machine.spins==5,"spinner rescue");
    probe.reset(71,373,0,440);
    machine.advance(.03f);
    check(machine.kick[0]>0 && probe.vx>300 && probe.vy<0,"sling");
    Random random = new Random(915);
    int wins = 0;
    for (int run = 0; run < 360; run++) {
      FoxTable table = new FoxTable();
      table.night = 1 + run % 6;
      for (int frame = 0; frame < 10800 && !table.over; frame++) {
        if (table.ready) {
          table.power = random.nextFloat();
          table.launch();
        }
        if (run >= 180 && frame % 3 == 0) {
          table.left = table.right = false;
          for (FoxTable.Ball ball : table.field)
            if (ball.active && ball.y > 447 && ball.vy > 0) {
              if (ball.x < 165) table.left = true;
              else table.right = true;
            }
        }
        table.advance(1/60f);
        for (FoxTable.Ball ball : table.field) if (ball.active)
          check(ball.x >= 0 && ball.x <= 360 && ball.y >= 0 && ball.y < 560, "table bounds");
      }
      check(table.over, "stalled table");
      if (run < 180) check(!table.won, "no unattended victory");
      if (table.won) wins++;
    }
    check(wins > 0, "reachable victory via real physics");
    System.out.println("PASS: FoxTable rules and 360 simulated games");
  }
}

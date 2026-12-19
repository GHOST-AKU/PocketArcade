package com.ghostaku.arcade;

/** The eight bulbs count the uninterrupted chain. The chase survives a broken chain. */
final class StarBonus {
  static final int PRIZE=5000;
  float remaining, victory;
  int wins, side;
  boolean hit(int chain) {
    if(chain<=0 || chain%8!=0 || remaining>0 || victory>0) return false;
    side=1-side;
    remaining=8;
    return true;
  }
  boolean collect() {
    if(remaining<=0) return false;
    wins++;
    remaining=0;
    victory=1.6f;
    return true;
  }
  void tick(float seconds) {
    remaining=Math.max(0,remaining-seconds);
    victory=Math.max(0,victory-seconds);
  }
  void reset() { remaining=victory=0; }
  float starX() { return 180+(side==1?1:-1)*121*(float)Math.cos(remaining*1.34); }
  float starY() { return 456-remaining*34; }
}

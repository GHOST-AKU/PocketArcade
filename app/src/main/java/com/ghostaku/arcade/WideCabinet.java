package com.ghostaku.arcade;

/** Side decks in the existing table/flight coordinate system. */
final class WideCabinet {
  private final MainActivity.Arcade v;
  private final float left, width, top;
  private static final float RIGHT=398;
  private final int accent;

  WideCabinet(MainActivity.Arcade v, float top, int accent) {
    this.v=v;
    this.top=top;
    this.accent=accent;
    width=v.halfWidth-212;
    left=2-width;
  }

  private void navigation() {
    v.button("‹ 大厅",left,top,86,45,v.panel,v::askHome);
    float half=(width-10)/2;
    v.button("暂停",RIGHT,top,half,45,v.panel,v::pause);
    v.button("重开",RIGHT+half+10,top,half,45,v.panel,v::restart);
  }

  private void score(String title,String series,int points,int record) {
    v.rect(left,top+64,width,146,v.deep);
    v.rect(left,top+64,width,3,accent);
    v.led.label(v.c,series,left+12,top+77,1.45f,accent);
    v.rect(left+12,top+134,width-24,38,0xff060914);
    v.text(title,left+12,top+124,24,v.ink);
    v.led.score(v.c,points,left+16,top+138,width-32,30,accent);
    v.mono("BEST  "+Math.max(record,points),left+12,top+192,13,v.muted);
  }

  private void mission(String title,int level,int total,String detail) {
    float x=left+12, y=top+226;
    v.rect(left,y,width,186,v.panel);
    v.led.label(v.c,"STAGE "+level+"/"+total,x,y+14,1.8f,accent);
    float step=(width-20)/total;
    for(int i=0;i<total;i++) v.rect(x+i*step,y+40,step-4,5,i<level?accent:v.edge);
    v.text(title,x,y+82,20,v.ink);
    v.p.setTypeface(v.bold);
    v.p.setTextSize(14);
    for(int i=0,start=0;i<3 && start<detail.length();i++) {
      int count=v.p.breakText(detail,start,detail.length(),true,width-25,null);
      v.text(detail.substring(start,start+count),x,y+105+i*19,14,v.muted);
      start+=count;
    }
  }

  private void row(int index,String label,String value,int tint) {
    float y=top+64+index*58;
    v.rect(RIGHT,y,width,55,v.deep);
    boolean icon=width>=220;
    if(icon) v.led.symbol(v,index+(v.game==7?6:0),RIGHT+26,y+27,2.35f,tint);
    v.text(label,RIGHT+(icon?51:12),y+34,15,v.ink);
    float pitch=Math.min(2.2f,(width-94)/(6*value.length()));
    v.led.label(v.c,value.replace('×','X'),RIGHT+width-12-value.length()*pitch*6,y+27-pitch*3.5f,pitch,tint);
  }

  static boolean launcher(MainActivity.Arcade v,float x,float y) {
    float radius=Math.abs(x-200);
    return y>=557 && y<=653 && radius>=198 && radius<=v.halfWidth-14;
  }

  void pinball(FoxTable t,String task,String objective) {
    navigation();
    score(t.space?"星环围城":"狐火灯市",t.space?"ORBIT  /  PINBALL":"MATSURI  /  PINBALL",
        t.score,v.prefs.getInt(v.key(),0));
    mission(task,t.round()+1,6,objective);
    v.led.meter(v,t.chase,t.combo,left+12,top+378,width-21,true);
    row(0,"余球","× "+t.balls,v.lime);
    row(1,t.space?"靶组":"符牌",Integer.bitCount(t.drops)+" / 3",accent);
    row(2,"风车",t.spins%5+" / 5",accent);
    row(3,t.space?"轨道回环":"云桥回环",""+t.loops,accent);
    row(4,t.space?"星门追击":"穿门追灯",""+t.gates,accent);
    row(5,"最高连击",""+t.bestCombo,accent);
    v.text(t.ready?"任一侧按住蓄力":"横滑晃台",left+3,top+449,14,v.muted);
    v.text(t.ready?"金区松手  +400":"大奖  × "+t.jackpots,RIGHT+3,top+449,14,v.muted);
    for(int i=0;i<2;i++) {
      float x=i==0?left:RIGHT;
      boolean pressed=i==0?t.left:t.right;
      String text=t.ready?(t.charging?"松手发球":"按住发球"):(i==0?"◀   左挡板":"右挡板   ▶");
      int tint=t.tilt>0?FoxFestival.RED:t.ready||pressed?accent:v.panel;
      v.rect(x,566,width,90,v.deep);
      v.rect(x,t.charging||pressed?564:557,width,89,tint);
      v.rect(x+2,t.charging||pressed?564:557,width-4,3,0x60ffffff);
      v.rect(x+2,643,width-4,3,0x40000000);
      v.p.setTextSize(20);
      v.p.setTypeface(v.bold);
      v.text(text,x+(width-v.p.measureText(text))/2,608,20,tint==v.panel?v.ink:v.deep);
      if(!t.ready) {
        for(int j=0;j<8;j++)v.rect(x+width/2-30+8*j,623,5,4,pressed?v.deep:accent);
      }
      if(t.ready) {
        v.rect(x+10,634,width-20,9,v.edge);
        v.rect(x+10+.69f*(width-20),634,.13f*(width-20),9,0xffed792c);
        v.rect(x+10+t.power*(width-24),631,4,15,v.deep);
      }
    }
  }

  void flight(StarPost s) {
    navigation();
    score("星鲸邮差","NIGHT  /  MAIL",s.score,v.prefs.getInt(v.key(),0));
    String tip=s.ready?"选择难度出发，途中收集金信恢复脉冲。":s.docking?"选择改装后启航。每站补充一次脉冲。":
        s.stranded?"续航可以保留当前进度。":s.boss?"瞄准红色核心，双指触屏释放脉冲。":
        s.laserZone()?"躲开红色光束，接住八封金信。":s.rescueZone()?"接住三个绿色救生舱。":"接住金信获得散射，双指触屏清弹。";
    if(!s.waiting() && s.chase.remaining>0) tip="追星 "+(int)Math.ceil(s.chase.remaining)+" 秒 · 接住金星 +5000";
    mission(s.boss && !s.docking?StarRoute.BOSS[s.stage]:StarRoute.PORT[s.stage],s.leg+1,10,tip);
    v.led.meter(v,s.chase,s.chain,left+12,top+378,width-21,false);
    row(0,"船体",s.lives+" / "+s.maxHull,accent);
    row(1,"敌阵",s.wave+" / "+s.waveCount(),accent);
    row(2,"金信",""+s.delivered,accent);
    row(3,"委托",s.completed+" / 5",accent);
    row(4,"最高连击",""+s.longest,accent);
    row(5,"续航","× "+s.credits,accent);
    if(!s.waiting()) {
      v.button("滑动驾驶",left,641,width,88,v.panel,null);
      v.button("脉冲  × "+s.pulses,RIGHT,641,width,88,s.pulses>0?v.lime:v.panel,s::pulse);
    }
  }
}

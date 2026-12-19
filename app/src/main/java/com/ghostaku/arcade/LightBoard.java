package com.ghostaku.arcade;

import android.graphics.Canvas;
import android.graphics.Paint;

/** A fixed-pitch 5 by 7 LED face. Each byte describes a column from top to bottom. */
final class LightBoard {
  private static final String CHARS="0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ+-. /";
  private static final int[][] GLYPHS={
    {62,81,73,69,62},{0,66,127,64,0},{98,81,73,73,70},{34,65,73,73,54},
    {24,20,18,127,16},{39,69,69,69,57},{60,74,73,73,48},{1,113,9,5,3},
    {54,73,73,73,54},{6,73,73,41,30},
    {126,9,9,9,126},{127,73,73,73,54},{62,65,65,65,34},{127,65,65,34,28},
    {127,73,73,73,65},{127,9,9,9,1},{62,65,73,73,122},{127,8,8,8,127},
    {0,65,127,65,0},{32,64,65,63,1},{127,8,20,34,65},{127,64,64,64,64},
    {127,2,12,2,127},{127,4,8,16,127},{62,65,65,65,62},{127,9,9,9,6},
    {62,65,81,33,94},{127,9,25,41,70},{38,73,73,73,50},{1,1,127,1,1},
    {63,64,64,64,63},{31,32,64,32,31},{127,32,24,32,127},{99,20,8,20,99},
    {3,4,120,4,3},{97,81,73,69,67},{8,8,62,8,8},{8,8,8,8,8},
    {0,96,96,0,0},{0,0,0,0,0},{32,16,8,4,2}
  };
  private static final int[][] SYMBOLS={
    {124,130,313,337,385,257,313,130,124},
    {124,130,313,325,341,325,313,130,124},
    {14,22,148,376,511,62,85,208,224},
    {0,56,68,130,257,257,198,68,0},
    {16,146,84,56,455,56,84,146,16},
    {0,102,255,255,126,60,24,0,0},
    {16,16,56,56,186,254,511,40,68},
    {0,0,273,186,124,56,16,0,0},
    {0,511,387,325,297,273,257,511,0},
    {124,238,198,130,146,186,238,130,124},
    {56,68,68,238,186,146,130,68,56},
    {16,56,84,146,16,56,16,56,16},
    {16,16,56,511,254,124,108,198,130}
  };
  private final Paint bulb=new Paint(Paint.ANTI_ALIAS_FLAG);
  private final float[] on=new float[2400], off=new float[2400];
  LightBoard() { bulb.setStrokeCap(Paint.Cap.ROUND); }

  private void print(Canvas canvas,String text,float x,float y,float pitch,int tint,int pad) {
    int lit=0,dark=0;
    for(int i=0;i<text.length()+pad;i++) {
      int glyph=i<pad?0:CHARS.indexOf(text.charAt(i-pad));
      if(glyph<0) continue;
      for(int k=0;k<5;k++) for(int j=0;j<7;j++) {
        float a=x+(i*6+k+.5f)*pitch, b=y+(j+.5f)*pitch;
        if((GLYPHS[glyph][k]&(1<<j))==0) continue;
        if(i<pad){ off[dark++]=a; off[dark++]=b; }
        else {on[lit++]=a;on[lit++]=b;}
      }
    }
    bulb.setStrokeWidth(pitch*1.55f);
    bulb.setColor((tint&0xffffff)|0x25000000);
    canvas.drawPoints(on,0,lit,bulb);
    bulb.setStrokeWidth(pitch*.79f);
    bulb.setColor(tint);
    canvas.drawPoints(on,0,lit,bulb);
    bulb.setColor((tint&0xffffff)|0x37000000);
    canvas.drawPoints(off,0,dark,bulb);
  }

  void label(Canvas c,String text,float x,float y,float pitch,int tint) {
    print(c,text,x,y,pitch,tint,0);
  }

  void meter(MainActivity.Arcade v,StarBonus chase,int chain,float x,float y,float width,boolean table) {
    float step=width/8;
    int count=chase.remaining>0?(int)Math.ceil(chase.remaining):chase.victory>0?8:chain%8;
    int tint=chase.remaining>0?0xffffcc69:chase.victory>0?v.lime:0xff61edff;
    for(int i=0;i<8;i++) {
      float at=x+i*step;
      v.rect(at,y,step-3,3,i<count?tint:0xff343d55);
      if(i<count && v.effects.enabled()) v.rect(at,y-1,step-3,5,0x38ffffff);
    }
    if(width>140 && chase.remaining<=0 && chase.victory<=0) {
      v.text(chain>0?"连击  "+chain:"八连击开启追星",x,y+22,12,v.muted);
    }
    if(chase.remaining>0 || chase.victory>0) {
      String title=chase.victory>0?"+5000":table?(chase.side==0?"LEFT":"RIGHT"):"STAR";
      float pitch=Math.min(2.4f,width/(title.length()*6));
      float w=pitch*title.length()*6;
      v.rect(x+(width-w)/2-3,y+6,w+6,pitch*7+6,0xed080d1e);
      label(v.c,title,x+(width-w)/2,y+9,pitch,tint);
    }
  }

  void star(MainActivity.Arcade v,float x,float y,float pitch) {
    symbol(v,12,x,y,pitch,0xffffde67);
  }

  void symbol(MainActivity.Arcade v,int id,float x,float y,float pitch,int tint) {
    int[] rows=SYMBOLS[id];
    int n=0;
    for(int j=0;j<9;j++)for(int i=0;i<9;i++)if((rows[j]&(1<<i))!=0) {
      on[n++]=x+(i-4)*pitch;
      on[n++]=y+(j-4)*pitch;
    }
    bulb.setColor(id==12?0xff6b3c13:(tint&0xffffff)|0x1d000000);bulb.setStrokeWidth(2*pitch);v.c.drawPoints(on,0,n,bulb);
    bulb.setColor(tint);bulb.setStrokeWidth(.9f*pitch);v.c.drawPoints(on,0,n,bulb);
  }

  void score(Canvas c,int points,float x,float y,float w,float h,int tint) {
    String digits=Integer.toString(points);
    int count=Math.max(7,digits.length());
    print(c,digits,x,y,Math.min(h/7,w/(count*6-1)),tint,count-digits.length());
  }
}

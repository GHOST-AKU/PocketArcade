package com.ghostaku.arcade;

import android.graphics.Paint;
import android.os.SystemClock;

/** Shared marquee for the wide and upright cabinets. Art is cached; only lights move. */
final class Marquee {
  private final PixelGallery art=new PixelGallery();
  private static final String ALPHABET="POCKETARD";
  private static final int[][] LETTERS={
    {126,127,99,99,127,126,96,96,96},
    {62,127,99,99,99,99,99,127,62},
    {63,127,96,96,96,96,96,127,63},
    {99,103,110,124,120,124,110,103,99},
    {127,127,96,96,124,96,96,127,127},
    {127,127,12,12,12,12,12,12,12},
    {62,127,99,99,127,127,99,99,99},
    {126,127,99,99,126,124,110,103,99},
    {124,126,103,99,99,99,103,126,124}
  };
  private static final int[] CYAN={0xff165380,0xff298697,0xffc8fff7,0xffa3fff7,0xff94fcff,0xff7ff6ff,0xff67efff,0xff62e5fd,0xff56d9fa,0xff4ccff3,0xff37bced};
  private static final int[] AMBER={0xff82324b,0xffc35942,0xfffff8c9,0xffffeca7,0xffffe18a,0xffffd370,0xffffc366,0xffffb25b,0xffffa259,0xffff8952,0xffff7748};

  private void word(MainActivity.Arcade v,String word,float x,float y,float unit,int[] tint) {
    for(int layer=0;layer<4;layer++) {
      float d=layer==0?1.45f:layer==1?1.05f:layer==2?.58f:0;
      for(int i=0;i<word.length();i++) {
        int[] letter=LETTERS[ALPHABET.indexOf(word.charAt(i))];
        for(int row=0;row<9;row++) {
          int bits=letter[row];
          for(int col=0;col<7;col++) {
            if((bits&(64>>col))==0)continue;
            int start=col;
            while(col<6 && (bits&(32>>col))!=0)col++;
            float a=x+(i*8+start+d)*unit,b=y+(row+d)*unit;
            float w=(col-start+1)*unit;
            v.rect(a,b,w+.2f,unit+.25f,layer==0?0xff09091b:layer<3?tint[layer-1]:tint[row+2]);
            if(layer==3 && (row==0 || (letter[row-1]&(64>>start))==0))
              v.rect(a,b,w,.75f,0xbaffffff);
          }
        }
      }
    }
  }

  void header(MainActivity.Arcade v) {
    boolean wide=v.wide;
    float x=wide?-180:16,y=wide?12:14,w=wide?760:368,h=wide?119:176;
    v.rect(x,y+3,w,h,0xff050916);
    art.draw(v.c,wide?9:0,x,y,w,h);
    v.outline(x,y,w,h,0xff38375a);
    int time=v.motion&&v.effects.enabled()?(int)(SystemClock.uptimeMillis()/100):0;
    v.c.save();
    v.c.clipRect(x,y,x+w,y+h);
    for(int j=0;j<14;j++) {
      int phase=(time+j*9)%38;
      float sx=x+w*(.09f+(j*37%84)*.01f), sy=y+6+(j*23)%39;
      int color=phase<6?0xfff4e9bc:0xff8082b6;
      v.rect(sx,sy,2,2,color);
      if(phase<6){v.rect(sx+.5f,sy-2,1,6,color);v.rect(sx-2,sy+.5f,6,1,color);}
    }
    float meteor=(time%64)*5;
    if(meteor<80 && v.motion && v.effects.enabled()) {
      for(int j=0;j<9;j++)v.rect(x+w-14-meteor+j*3,y+6+meteor*.45f-j,3,1,(0xff-j*27)<<24|0xffb792);
    }
    v.c.restore();
    if(wide){
      word(v,"POCKET",x+20,y+19,5.5f,CYAN);
      word(v,"ARCADE",x+304,y+19,5.5f,AMBER);
    }else{
      word(v,"POCKET",x+16,y+15,4.7f,CYAN);
      word(v,"ARCADE",x+16,y+69,4.7f,AMBER);
    }
    v.text("口袋街机",x+18,y+h-16,16,v.ink);
    v.rect(x+96,y+h-29,1,14,0xff746486);
    v.led.label(v.c,"8 IN 1",x+111,y+h-27,1.55f,v.ink);
    if(wide) v.led.label(v.c,"FREE PLAY",x+210,y+h-27,1.55f,v.lime);
  }

  void banner(MainActivity.Arcade v,int game,float x,float y,float w,float h) {
    art.draw(v.c,game,x,y,w,h);
  }

  void card(MainActivity.Arcade v,int game,float x,float y) {
    int accent=v.colors[game];
    v.rect(x,y+3,179,104,0xff060912);
    v.rect(x,y,179,103,0xff1a2237);
    art.draw(v.c,game,x+1,y+1,177,54);
    v.outline(x,y,179,103,0xff313954);
    v.rect(x+1,y+55,177,1,accent);
    v.text(v.names[game],x+10,y+77,17,v.ink);
    v.text(v.subs[game],x+10,y+94,11,v.muted);
    v.led.label(v.c,"0"+game,x+146,y+65,1.95f,accent);
  }

  void toggle(MainActivity.Arcade v,String name,float x,float y,boolean on,Runnable action) {
    v.rect(x,y+3,116,46,v.deep);
    v.rect(x,y,116,46,0xff191f32);
    v.outline(x,y,116,46,0xff353c53);
    v.text(name,x+12,y+29,15,on?v.ink:v.muted);
    v.led.label(v.c,on?"ON":"OFF",x+54,y+17,1.65f,on?v.lime:v.muted);
    v.p.setColor(on?0x36caff7d:0x22242b40);
    v.c.drawCircle(x+97,y+23,8,v.p);
    v.p.setColor(on?v.lime:0xff525973);
    v.c.drawCircle(x+97,y+23,4,v.p);
    v.hits.add(v.new Hit(x,y,116,46,action));
  }
}

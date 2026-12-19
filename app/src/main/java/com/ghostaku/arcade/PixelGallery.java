package com.ghostaku.arcade;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import java.util.Random;

/** Draw the miniature marquees on an integer grid once, then scale without filtering. */
final class PixelGallery {
  private final Bitmap[] cache=new Bitmap[11];
  private final RectF dst=new RectF();
  private final Paint pixel=new Paint();
  private final Random rng=new Random();
  private Bitmap surface;
  private int w,h;
  static final int ICE=0x83faff, SNOW=0xfffce5, SUN=0xffca58, RED=0xff546e, ROSE=0xff7ba5,
      MINT=0x65ffbc, JADE=0x1fafa1, LILAC=0xc196ff, INK=0x080d21, BLUE=0x3874f8;

  void draw(Canvas canvas,int id,float x,float y,float width,float height) {
    if(cache[id]==null) {
      rng.setSeed(937+id);
      w=id==10?120:id==0?184:id==9?380:88;
      h=id==10?180:id==0?88:id==9?59:28;
      surface=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
      switch(id) {
        case 0: case 9: skyline();break;
        case 1: blocks();break;
        case 2: jewels();break;
        case 3: tennis();break;
        case 4: mines();break;
        case 5: jungle();break;
        case 6: breaker();break;
        case 7: space();break;
        case 8: pinball();break;
        case 10: harbor();break;

      }
      // On Android 10+ the compositor can force bilinear filtering. Duplicate texels
      // before upload so a magnified LED or star still has a crisp, square edge.
      int[] expanded=new int[w*h*16];
      for(int j=0;j<h;j++) {
        int pos=j*16*w;
        for(int i=0;i<w;i++)java.util.Arrays.fill(expanded,pos+4*i,pos+4*i+4,surface.getPixel(i,j));
        for(int n=1;n<=3;n++)System.arraycopy(expanded,pos,expanded,pos+4*w*n,4*w);
      }
      cache[id]=Bitmap.createBitmap(expanded,w*4,h*4,Bitmap.Config.ARGB_8888);
      surface=null;
    }
    dst.set(x,y,x+width,y+height);
    canvas.drawBitmap(cache[id],null,dst,pixel);
  }

  private void dot(int x,int y,int col) {
    if(x>=0 && y>=0 && x<w && y<h) surface.setPixel(x,y,0xff000000|col);
  }
  private void box(int x,int y,int width,int height,int col) {
    for(int j=y;j<y+height;j++) for(int i=x;i<x+width;i++)dot(i,j,col);
  }
  private void disc(int x,int y,int r,int col) {
    for(int j=-r;j<=r;j++) {
      int d=(int)Math.sqrt(r*r-j*j);
      box(x-d,y+j,2*d+1,1,col);
    }
  }
  private int mix(int a,int b,float t) {
    return Color.rgb((int)(Color.red(a)*(1-t)+Color.red(b)*t),
        (int)(Color.green(a)*(1-t)+Color.green(b)*t),(int)(Color.blue(a)*(1-t)+Color.blue(b)*t));
  }
  private void sky(int a,int b) {
    for(int j=0;j<h;j++)box(0,j,w,1,mix(a,b,j/(float)h));
  }
  private void star(int x,int y,int col) {
    box(x-1,y,3,1,col);box(x,y-1,1,3,col);dot(x,y,SNOW);
  }
  private void stars(int n) {
    for(int i=0;i<n;i++)dot(rng.nextInt(w),rng.nextInt(h),i%5==0?0xbacfff:0x516399);
  }
  private void skyline() {
    int cx=w-(h>60?36:56), cy=h*43/100, r=h>60?22:19;
    sky(0x080c26,0x7c326a);
    for(int y=0;y<h;y++)for(int x=0;x<w;x++) {
      double d=Math.hypot((x-cx)*.65,y-cy);
      if(d<r*2.3)dot(x,y,mix(surface.getPixel(x,y),0xff525e,(float)(.56*(1-d/(r*2.3)))));
    }
    stars(w/2);
    for(int j=-r;j<r;j++) {
      if(j>0 && (j%4==0 || j>10 && j%4==1))continue;
      int dx=(int)Math.sqrt(r*r-j*j);
      box(cx-dx,cy+j,2*dx+1,1,mix(0xfff39b,0xff366c,(j+r)/(2f*r)));
    }
    for(int j=0;j<16;j++)box(cx-45+rng.nextInt(90),cy-11+rng.nextInt(25),rng.nextInt(17)+3,1,0xff897f);
    int horizon=h-9;
    for(int layer=0;layer<3;layer++) {
      for(int x=0;x<w;) {
        int width=3+rng.nextInt(6+layer*2);
        int y=horizon-3-rng.nextInt(15-layer*4)-(layer==0?5:0);
        if(Math.abs(x-cx)<14)y+=7;
        int col=layer==0?0x513061:layer==1?0x241d48:0x0a122a;
        box(x,y,width,horizon-y,col);
        if(width>5)box(x+1,y-2,width-3,2,col);
        if(rng.nextInt(4)==0) {
          box(x+2,y-6,1,6,col);dot(x+2,y-6,RED);
        }
        for(int k=x+1;k<x+width-1;k+=2)for(int l=y+1;l<horizon;l+=3)
          if(rng.nextInt(4)==0) dot(k,l,layer==0?0xbc638e:rng.nextBoolean()?0x489bb4:0xe06086);
        x+=width;
      }
    }
    for(int n=0;n<2;n++) {
      int x=cx+(n==0?-29:25), y=cy-2+n*6;
      box(x,y,8,horizon-y,0x131536);
      box(x+2,y-5,4,6,0x131536);box(x+4,y-13,1,10,0x271a47);
      dot(x+4,y-13,RED);
      box(x,y,1,horizon-y,0x784781);
      for(int j=y+1;j<horizon-2;j+=3)box(x+2,j,4,1,j%2==0?0x24cacb:0x39477c);
    }
    box(0,horizon,w,9,0x0c1028);
    for(int j=0;j<w;j++) {
      int x=rng.nextInt(w);
      box(x,horizon+rng.nextInt(9),1+rng.nextInt(7),1,Math.abs(x-cx)<17?
          (j%3==0?0xff8474:0x8e416c):j%4==0?0x23587a:0x211d45);
    }
    // The dark left half preserves the contrast of the title.
    for(int j=0;j<h;j++)for(int x=0;x<cx-20;x++) {
      float opacity=Math.min(.88f,(cx-20-x)*.016f);
      dot(x,j,mix(surface.getPixel(x,j),0x090f21,opacity));
    }
  }

  private void harbor() {
    sky(0x09132f,0x33284d);
    for(int j=0;j<85;j++) {
      int x=rng.nextInt(w), y=rng.nextInt(h);
      disc(x,y,rng.nextInt(12)+3,mix(surface.getPixel(x,y),0x623063,.08f));
    }
    for(int j=0;j<360;j++) {
      int x=rng.nextInt(w),y=rng.nextInt(h);
      dot(x,y,j%9==0?0x4f639a:0x303661);
    }
    for(int y=-29;y<=29;y++)for(int x=-29;x<=29;x++) {
      double d=Math.hypot(x,y);
      if(d>29)continue;
      int col=d>23?mix(0x433768,0x5996c2,(float)(d-23)/6):0x363464;
      if(Math.hypot(x-6,y+7)<27) col=0x1e2550;
      dot(88+x,42+y,col);
    }
    for(int i=-16;i<=16;i++) {
      box(87+3*i,46-i,4,1,0x5b6191);
      box(87+3*i,48-i,4,1,0x454771);
    }
    for(int j=0;j<20;j++) {
      int x=rng.nextInt(w),y=118+rng.nextInt(50);
      box(x,y,3+rng.nextInt(12),1,0x514269);
    }
    for(int layer=0;layer<3;layer++) {
      for(int x=0;x<w;) {
        int height=3+rng.nextInt(13)+(2-layer)*7;
        if(x<13 || x>104)height+=rng.nextInt(22);
        int y=h-height;
        int width=3+rng.nextInt(7);
        int col=layer==0?0x483665:layer==1?0x29234a:0x10192e;
        box(x,y,width,height,col);
        if(width>4) box(x+2,y-2,width-4,2,col);
        if(x%4==1) {box(x+2,y-7,1,7,col);dot(x+2,y-7,0xb3688a);}
        for(int u=1;u<width-1;u+=2) for(int j=1;j<height;j+=3)
          if(rng.nextInt(3)==0)dot(x+u,y+j,rng.nextBoolean()?0x427093:0x895477);
        x+=width;
      }
    }
  }

  private void brick(int x,int y,int width,int height,int tint) {
    box(x,y,width,height,INK);
    box(x,y,width-1,height-1,mix(tint,INK,.45f));
    box(x,y,width-2,height-2,tint);
    box(x,y,width-2,1,mix(tint,SNOW,.54f));dot(x,y,SNOW);
  }
  private void blocks() {
    sky(0x0a1631,0x20526e);
    for(int i=0;i<w;i+=5)for(int j=2;j<h;j+=5)dot(i,j,0x3a6f83);
    int[] palette={ICE,BLUE,RED,SUN,LILAC,MINT};
    int[] heights={4,2,3,1,2,1,0,0,0,1,2,1,3,2,4,4,3};
    for(int i=0;i<heights.length;i++)
      for(int j=0;j<heights[i];j++)brick(2+i*5,23-5*j,6,6,palette[(i/2+j*2)%6]);
    for(int i=0;i<3;i++)brick(32+5*i,9,6,6,ICE);
    brick(37,4,6,6,ICE);
    for(int i=0;i<3;i++)for(int j=0;j<3;j++)dot(32+5*i+2*j,23,ICE);
    star(50,8,SNOW);
  }
  private void gem(int x,int y,int r,int col) {
    for(int j=-r;j<=r;j++) {
      int d=j<0?Math.min(r,2*r+2*j):r-j;
      for(int i=-d;i<=d;i++) {
        int tint=j<-r/2?SNOW:j<0?(i<-r/3?SNOW:i>r/3?mix(col,INK,.3f):col):
          Math.abs(i)<d*.46?mix(col,INK,.16f):i<0?col:mix(col,INK,.57f);
        dot(x+i,y+j,tint);
      }
    }
    box(x-r,y,2*r+1,1,mix(col,SNOW,.42f));
  }
  private void jewels() {
    sky(0x2b123e,0x69265c);stars(46);
    for(int i=0;i<8;i++)disc(43,14,17-i,mix(0x512054,0x9e325c,i/8f));
    gem(20,15,7,ICE);gem(44,13,11,0xff679c);gem(68,15,7,SUN);
    star(27,5,SNOW);star(57,9,SUN);star(34,21,ICE);
  }
  private void tennis() {
    sky(0x141230,0x402068);stars(29);
    for(int i=-5;i<=5;i++)for(int j=0;j<14;j++)dot(44+i*(11+j)/2,14+j,0x71449b);
    for(int j:new int[]{14,17,21,27})box(0,j,w,1,0x7c4798);
    for(int j=1;j<28;j+=4)box(43,j,1,2,0xd3a6fa);
    brick(10,11,5,14,ICE);brick(74,4,5,14,ROSE);
    for(int i=0;i<11;i++)disc(32+i*2,15-i/2,i/5,mix(0x382053,ICE,i/11f));
    disc(54,9,3,SNOW);star(63,16,LILAC);
  }
  private void mines() {
    sky(0x162a2a,0x405332);
    for(int i=1;i<w;i+=9)for(int j=1;j<h;j+=9)brick(i,j,9,9,0x314947);
    for(int j=0;j<13;j++) {
      box(39+j,7+j,2,2,SUN);box(39+j,19-j,2,2,SUN);
    }
    box(44,3,3,21,SUN);box(35,12,21,3,SUN);
    disc(45,13,8,SUN);disc(45,13,7,INK);disc(43,11,3,0x455583);box(41,9,3,2,SNOW);
    for(int x:new int[]{19,66}) {
      box(x,6,2,15,SNOW);box(x-3,21,8,2,INK);
      for(int j=0;j<9;j++)box(x+2+j,6+j/2,1,9-j,RED);
    }
  }
  private void jungle() {
    sky(0x092622,0x123537);stars(25);
    for(int i=0;i<33;i++) {
      int x=rng.nextInt(w),y=i%2==0?0:23;
      box(x,y,3,6,0x145449);box(x+1,y,1,4,0x25876a);
    }
    for(int i=0;i<14;i++) {
      int x=7+(i<3?i*4:i<6?8:i<10?8+4*(i-5):24+4*(i-9));
      int y=i<3?9:i<6?9+4*(i-2):i<10?21:Math.max(11,21-4*(i-9));
      brick(x,y-3,7,7,i%2==0?MINT:0xb8fa70);
    }
    box(49,6,11,10,MINT);box(58,9,5,7,MINT);box(54,7,4,4,INK);dot(56,7,SNOW);
    box(61,13,6,1,RED);dot(67,12,RED);dot(67,14,RED);
    disc(75,14,4,RED);box(75,8,3,2,MINT);box(73,12,2,2,SNOW);
  }
  private void breaker() {
    sky(0x171734,0x12204a);stars(30);
    for(int i=0;i<8;i++)for(int j=0;j<3;j++)if(i<3 || i>4 || j==0)
      brick(4+i*10,1+j*5,10,5,j==0?RED:j==1?SUN:ICE);
    brick(31,23,27,5,ICE);brick(31,23,6,5,RED);brick(52,23,6,5,RED);
    for(int j=0;j<7;j++)box(37+j,8+j,2,2,mix(INK,SNOW,j/7f));
    disc(45,16,2,SNOW);star(51,10,SUN);dot(42,7,RED);
  }
  private void space() {
    sky(0x100f30,0x262751);stars(100);
    disc(69,15,10,0xd48760);disc(72,17,9,0x633558);
    for(int i=-16;i<=16;i++)box(69+i,16-i/3,1,2,SUN);
    for(int j=0;j<5;j++)box(13+j*3,24-j,15,1,j%2==0?0x34548c:BLUE);
    for(int j=0;j<16;j++) {
      int d=Math.min(j,15-j);
      box(22+d*2,6+j,7+d,1,j<8?ICE:JADE);
    }
    box(29,12,21,4,ICE);box(35,12,7,2,SNOW);box(42,13,4,2,BLUE);
    box(12,13,17,2,RED);box(19,13,10,1,SUN);
    star(54,5,ICE);
  }
  private void pinball() {
    sky(0x280e2a,0x6b203e);
    for(int x:new int[]{14,74}) {
      disc(x,10,9,0xaa3550);disc(x,10,7,SUN);disc(x,10,6,0xb52e48);
      disc(x,10,4,RED);box(x-2,9,5,2,SNOW);
    }
    for(int j=0;j<15;j++) {
      box(23+j,17+j/2,2,4,RED);box(63-j,17+j/2,2,4,RED);
      dot(23+j,17+j/2,SUN);dot(63-j,17+j/2,SUN);
    }
    disc(44,11,8,0x36132f);disc(44,10,7,0x55c6e9);disc(45,11,6,0x293c71);
    disc(42,8,4,ICE);box(40,6,4,3,SNOW);box(46,14,3,1,SNOW);
    star(33,4,SNOW);star(54,16,ROSE);
  }
}

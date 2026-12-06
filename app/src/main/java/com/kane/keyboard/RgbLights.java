package com.kane.keyboard;
import android.graphics.*;
import java.util.ArrayList;
import java.util.List;

/** Rendering only. No keyboard input state, history, or network access. */
final class RgbLights {
 final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);final RectF rect=new RectF();
 final float[] hsv={0f,.83f,1f};
 static final class Pulse {final float x,y;final long time;Pulse(float x,float y,long t){this.x=x;this.y=y;this.time=t;}}
 final ArrayList<Pulse> pulses=new ArrayList<>();
 void strike(float x,float y,long time){if(pulses.size()>=12)pulses.remove(0);pulses.add(new Pulse(x,y,time));}
 void prune(long now){for(int i=pulses.size()-1;i>=0;i--)if(now-pulses.get(i).time>1200)pulses.remove(i);}
 void clear(){pulses.clear();}
 boolean hasPulses(){return !pulses.isEmpty();}
 int color(float hue,float saturation,float value,float alpha){
  hsv[0]=((hue%360)+360)%360;hsv[1]=Math.max(0,Math.min(1,saturation));hsv[2]=Math.max(0,Math.min(1,value));
  return Color.HSVToColor(Math.max(0,Math.min(255,(int)(alpha*255))),hsv);
 }
 float hue(float x,long now,float speed,int mode,int base,int w){return mode==1||mode==2||mode==3?base+360*x/Math.max(1,w)-((now%600000L)/1000f)*38*speed:base;}
 float energy(Keys.Key k,int mode,long now,float speed,int width,float density){
  if(mode==1||mode==5)return .75f;
  if(mode==4)return .2f+.65f*(.5f+.5f*(float)Math.sin((now%120000L)/1000f*speed*2.2f));
  float value=.08f;
  for(Pulse a:pulses){
   float age=(now-a.time)/1000f;float dist=(float)Math.hypot(k.b.centerX()-a.x,k.b.centerY()-a.y);
   float fade=Math.max(0,1-age/1.1f);
   if(mode==2){float radius=age*width*.95f*speed;float band=Math.max(15*density,width*.085f);float q=Math.max(0,1-Math.abs(dist-radius)/band);value=Math.max(value,q*fade);}
   else if(mode==3){float q=Math.max(0,1-dist/(36*density));value=Math.max(value,q*fade);}
  }
  return value;
 }
 void backlight(Canvas c,List<Keys.Key> keys,int mode,long now,float intensity,float speed,int base,int width,float density){
  p.setStyle(Paint.Style.FILL);
  for(Keys.Key k:keys){if(k.tool)continue;float e=energy(k,mode,now,speed,width,density)*intensity;
   if(e<.018f)continue;
   float h=hue(k.b.centerX(),now,speed,mode,base,width);float r=5*density;
   // Soft under-key illumination from layered translucent rounded rectangles.
   for(int n=3;n>=1;n--){rect.set(k.b);rect.inset(-n*1.7f*density,-n*1.7f*density);p.setColor(color(h,.93f,1,e*(n==1?.22f:.065f)));c.drawRoundRect(rect,r+n*density,r+n*density,p);}
  }
 }
 void cap(Canvas c,Keys.Key k,int mode,long now,float intensity,float speed,int base,int width,float density,boolean pressed){
  float e=energy(k,mode,now,speed,width,density)*intensity;float h=hue(k.b.centerX(),now,speed,mode,base,width);
  if(pressed)e=Math.max(e,.8f*intensity);
  float r=5*density;
  p.setStyle(Paint.Style.FILL);
  p.setColor(color(h,.5f,.12f+.22f*e,1));c.drawRoundRect(k.b,r,r,p);
  rect.set(k.b);rect.inset(density,density);rect.bottom-=density*1.4f;
  p.setColor(color(h,.55f,.13f+.24f*e,1));c.drawRoundRect(rect,r,r,p);
  p.setColor(color(h,.75f,1,.12f+e*.63f));p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(density,.8f));
  rect.set(k.b);rect.inset(density*.6f,density*.6f);c.drawRoundRect(rect,r,r,p);
  p.setStyle(Paint.Style.FILL);p.setColor(color(h,.6f,1,.22f+e*.58f));
  c.drawRoundRect(k.b.left+r,k.b.bottom-2*density,k.b.right-r,k.b.bottom-.7f*density,density,density,p);
 }
}

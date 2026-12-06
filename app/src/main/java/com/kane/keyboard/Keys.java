package com.kane.keyboard;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.view.*;
import java.util.*;

final class Keys extends View {
 interface Tap{void on(String s);}
 final Tap tap; final Paint p=new Paint(3); final SharedPreferences pref;
 final ArrayList<Key> list=new ArrayList<>(); boolean ko=true,shift=false,sym=false; Key down; float unit; float startX,startY; boolean light;
 final Runnable repeater=new Runnable(){public void run(){if(down!=null&&down.s.equals("⌫")){tap.on("⌫");postDelayed(this,75);}}};
 static class Key {String s;RectF b;Key(String s,RectF b){this.s=s;this.b=b;}}
 Keys(Context c,Tap t){super(c);tap=t;pref=c.getSharedPreferences("kane",0);setLayerType(View.LAYER_TYPE_SOFTWARE,null);setFocusable(true);reload();}
 String profile(){android.content.res.Configuration c=getResources().getConfiguration();return (c.smallestScreenWidthDp>=600?"tablet":"phone")+(c.orientation==2?"_land_":"_port_");}
 int setting(String k,int def){return pref.getInt(profile()+k,def);}
 float dp(float n){return n*getResources().getDisplayMetrics().density;}
 void reload(){light=pref.getBoolean("light",false);requestLayout();invalidate();}
 void update(boolean k,boolean sh,boolean sy){ko=k;shift=sh;sym=sy;layoutKeys(getWidth(),getHeight());invalidate();}
 @Override protected void onMeasure(int w,int h){int width=MeasureSpec.getSize(w);int height=(int)dp(setting("height",getResources().getConfiguration().orientation==2?250:280));setMeasuredDimension(width,height);}
 @Override protected void onSizeChanged(int w,int h,int ow,int oh){layoutKeys(w,h);}
 String[][] rows(){
  String[] nums="1 2 3 4 5 6 7 8 9 0".split(" ");
  if(sym)return new String[][]{nums,"! @ # $ % ^ & * ( )".split(" "),"- _ = + [ ] { } /".split(" "),"⇧ : ; ' \" ? \\ , . ⌫".split(" "),"!? 한/영 ⌨ , SPACE . ⚙ ↵".split(" ")};
  if(ko)return new String[][]{nums,(shift?"ㅃ ㅉ ㄸ ㄲ ㅆ ㅛ ㅕ ㅑ ㅒ ㅖ":"ㅂ ㅈ ㄷ ㄱ ㅅ ㅛ ㅕ ㅑ ㅐ ㅔ").split(" "),"ㅁ ㄴ ㅇ ㄹ ㅎ ㅗ ㅓ ㅏ ㅣ".split(" "),"⇧ ㅋ ㅌ ㅊ ㅍ ㅠ ㅜ ㅡ ⌫".split(" "),"!? 한/영 ⌨ , SPACE . ⚙ ↵".split(" ")};
  return new String[][]{nums,(shift?"Q W E R T Y U I O P":"q w e r t y u i o p").split(" "),(shift?"A S D F G H J K L":"a s d f g h j k l").split(" "),(shift?"⇧ Z X C V B N M ⌫":"⇧ z x c v b n m ⌫").split(" "),"!? 한/영 ⌨ , SPACE . ⚙ ↵".split(" ")};
 }
 boolean special(String s){return s.equals("SPACE")||s.equals("⇧")||s.equals("⌫")||s.equals("↵")||s.equals("!?")||s.equals("한/영")||s.equals("⚙")||s.equals("⌨");}
 boolean adjustable(String s){return s.equals("ㅁ")||s.equals("ㄴ")||s.equals("ㅜ")||s.equals("ㅡ")||s.equals("SPACE");}
 float weight(String s){float base=s.equals("SPACE")?3.9f:(s.equals("한/영")||s.equals("⌫")||s.equals("⇧")||s.equals("↵")?1.25f:1f);return base*(adjustable(s)?setting("w_"+s,100)/100f:1f);}
 void layoutKeys(int w,int h){list.clear();if(w==0||h==0)return;String[][] r=rows();float margin=dp(5),gap=dp(4),height=(h-margin*2-gap*4)/5f;unit=(w-margin*2-gap*9)/10f;float y=margin;
  for(String[] row:r){float sum=0;for(String s:row)sum+=weight(s);float avail=w-margin*2-gap*(row.length-1),x=margin;for(String s:row){float kw=avail*weight(s)/sum;list.add(new Key(s,new RectF(x,y,x+kw,y+height)));x+=kw+gap;}y+=height+gap;}
 }
 @Override protected void onDraw(Canvas c){super.onDraw(c);c.drawColor(light?0xffe4e9e9:0xff171b20);for(Key k:list){p.setColor(k==down?(light?0xffb5d9ce:0xff42756b):special(k.s)?(light?0xffcbd6d8:0xff303b43):(light?0xffffffff:0xff272f36));c.drawRoundRect(k.b,dp(7),dp(7),p);p.setColor(light?0xff1b353a:0xffecf1f1);p.setTypeface(Typeface.create("sans-serif-medium",0));p.setTextAlign(Paint.Align.CENTER);p.setTextSize(dp(k.s.length()>2?13:22));String label=k.s.equals("SPACE")?(ko?"한국어":"English"):k.s;Paint.FontMetrics fm=p.getFontMetrics();c.drawText(label,k.b.centerX(),k.b.centerY()-(fm.ascent+fm.descent)/2,p);}}
 Key hit(float x,float y){Key best=null;float score=Float.MAX_VALUE;for(Key k:list){float dx=Math.abs(x-k.b.centerX())/(k.b.width()/2+dp(3)),dy=Math.abs(y-k.b.centerY())/(k.b.height()/2+dp(3));if(dy>1.25f)continue;float a=adjustable(k.s)?setting("hit_"+k.s,100)/100f:1f;float q=dx*dx/(a*a)+dy*dy;if(q<score){score=q;best=k;}}return best;}
 @Override public boolean onTouchEvent(android.view.MotionEvent e){switch(e.getActionMasked()){case MotionEvent.ACTION_DOWN:down=hit(e.getX(),e.getY());startX=e.getX();startY=e.getY();if(down!=null&&down.s.equals("⌫")){tap.on("⌫");postDelayed(repeater,420);}invalidate();return true;case MotionEvent.ACTION_MOVE:if(down!=null&&!down.s.equals("⌫"))down=hit(e.getX(),e.getY());invalidate();return true;case MotionEvent.ACTION_UP:removeCallbacks(repeater);Key k=down;down=null;invalidate();if(k!=null&&!k.s.equals("⌫")){performClick();tap.on(k.s);}return true;case MotionEvent.ACTION_CANCEL:removeCallbacks(repeater);down=null;invalidate();return true;default:return true;}}
 @Override public boolean performClick(){super.performClick();return true;}
}

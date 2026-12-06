package com.kane.keyboard;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.view.*;
import android.os.Vibrator;
import android.os.VibrationEffect;
import android.os.Build;
import android.os.SystemClock;
import android.media.AudioManager;
import android.util.SparseArray;
import java.util.*;

final class Keys extends View {
 interface Tap{void on(String s);}
 final Tap tap; final Paint p=new Paint(3); final SharedPreferences pref;
 final ArrayList<Key> list=new ArrayList<>(); boolean ko=true,shift=false,sym=false,topSymbols=false; boolean light;
 final SparseArray<String> active=new SparseArray<>(); int deleteId=-1; long lastTime=0; String lastKey="";
 String calibrationTarget=null; interface Calibration {void sample(float x,float y);} Calibration calibration;
 final Runnable repeater=new Runnable(){public void run(){if(deleteId>=0&&"⌫".equals(active.get(deleteId))){emit("⌫",true);postDelayed(this,75);}}};
 static class Key {String s;RectF b;boolean tool;Key(String s,RectF b){this(s,b,false);}Key(String s,RectF b,boolean tool){this.s=s;this.b=b;this.tool=tool;}}
 Keys(Context c,Tap t){super(c);tap=t;pref=c.getSharedPreferences("kane",0);setFocusable(true);reload();}
 String profile(){android.content.res.Configuration c=getResources().getConfiguration();return (c.smallestScreenWidthDp>=600?"tablet":"phone")+(c.orientation==2?"_land_":"_port_");}
 int setting(String k,int def){return pref.getInt(profile()+k,def);}
 float dp(float n){return n*getResources().getDisplayMetrics().density;}
 void reload(){light=pref.getBoolean("light",false);layoutKeys(getWidth(),getHeight());requestLayout();invalidate();}
 void update(boolean k,boolean sh,boolean sy){if(ko==k&&shift==sh&&sym==sy)return;ko=k;shift=sh;sym=sy;layoutKeys(getWidth(),getHeight());invalidate();}
 @Override protected void onMeasure(int w,int h){int width=MeasureSpec.getSize(w);int height=(int)dp(setting("height",getResources().getConfiguration().orientation==2?250:280));setMeasuredDimension(width,height+(int)dp(30));}
 @Override protected void onSizeChanged(int w,int h,int ow,int oh){layoutKeys(w,h);}
 String[][] rows(){
  String[] nums=(topSymbols?"% ? ! @ # & * ( ) / TOP":"1 2 3 4 5 6 7 8 9 0 TOP").split(" ");
  if(sym)return new String[][]{nums,"! @ # $ % ^ & * ( )".split(" "),"- _ = + [ ] { } /".split(" "),"⇧ : ; ' \" ? \\ , . ⌫".split(" "),"!? 한/영 , SPACE . ? ↵".split(" ")};
  if(ko)return new String[][]{nums,(shift?"ㅃ ㅉ ㄸ ㄲ ㅆ ㅛ ㅕ ㅑ ㅒ ㅖ":"ㅂ ㅈ ㄷ ㄱ ㅅ ㅛ ㅕ ㅑ ㅐ ㅔ").split(" "),"ㅁ ㄴ ㅇ ㄹ ㅎ ㅗ ㅓ ㅏ ㅣ".split(" "),"⇧ ㅋ ㅌ ㅊ ㅍ ㅠ ㅜ ㅡ ⌫".split(" "),"!? 한/영 , SPACE . ? ↵".split(" ")};
  return new String[][]{nums,(shift?"Q W E R T Y U I O P":"q w e r t y u i o p").split(" "),(shift?"A S D F G H J K L":"a s d f g h j k l").split(" "),(shift?"⇧ Z X C V B N M ⌫":"⇧ z x c v b n m ⌫").split(" "),"!? 한/영 , SPACE . ? ↵".split(" ")};
 }
 boolean special(String s){return s.equals("TOP")||s.equals("SPACE")||s.equals("⇧")||s.equals("⌫")||s.equals("↵")||s.equals("!?")||s.equals("한/영")||s.equals("⚙")||s.equals("⌨");}
 static final String[] TARGETS={"ㅂ","ㅁ","ㄴ","ㅔ","ㅣ","ㅜ","ㅡ","SPACE"};
 boolean adjustable(String s){for(String k:TARGETS)if(k.equals(s))return true;return false;}
 float weight(String s){float base=s.equals("SPACE")?3.9f:(s.equals("한/영")||s.equals("⌫")||s.equals("⇧")||s.equals("↵")?1.25f:s.equals("TOP")?1.1f:1f);return base*(adjustable(s)?setting("w_"+s,100)/100f:1f);}
 void layoutKeys(int w,int h){
  list.clear();if(w==0||h==0)return;
  String[][] rows=rows();float margin=dp(5),gap=dp(4),toolbar=dp(30),height=(h-toolbar-margin*2-gap*4)/5f;
  if(height<=0)return;
  String[] tools={"⚙","PASTE","UNDO","REDO","LEFT","RIGHT","⌨","HIDE"};
  float tw=(w-2*margin)/tools.length;
  for(int i=0;i<tools.length;i++)list.add(new Key(tools[i],new RectF(margin+i*tw,dp(1),margin+(i+1)*tw,toolbar-dp(2)),true));
  float y=toolbar+margin;
  float edge=(w-margin*2)*setting("edge_inset",2)/100f;
  float home=(w-margin*2)*setting("home_inset",5)/100f;
  for(int i=0;i<rows.length;i++){
   String[] row=rows[i];float inset=(i==1?edge:i==2?edge+home:0);
   float sum=0;for(String s:row)sum+=weight(s);
   float avail=w-2*(margin+inset)-gap*(row.length-1),x=margin+inset;
   for(String s:row){float kw=avail*weight(s)/sum;list.add(new Key(s,new RectF(x,y,x+kw,y+height)));x+=kw+gap;}
   y+=height+gap;
  }
 }
 String display(Key k){
  switch(k.s){case "TOP":return topSymbols?"123":"#+=";case "PASTE":return "붙여넣기";case "UNDO":return "↶";case "REDO":return "↷";case "LEFT":return "←";case "RIGHT":return "→";case "HIDE":return "⌄";case "SPACE":return ko?"한국어":"English";default:return k.s;}
 }
 void pasteIcon(Canvas c,Key k){
  float x=k.b.centerX(),y=k.b.centerY();p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(1.6f));c.drawRoundRect(x-dp(6),y-dp(7),x+dp(6),y+dp(8),dp(1.5f),dp(1.5f),p);c.drawRoundRect(x-dp(3),y-dp(9),x+dp(3),y-dp(5),dp(1),dp(1),p);p.setStyle(Paint.Style.FILL);
 }
 @Override protected void onDraw(Canvas c){super.onDraw(c);c.drawColor(light?0xffe4e9e9:0xff171b20);for(Key k:list){p.setColor((active.indexOfValue(k.s)>=0||k.s.equals(calibrationTarget))?(light?0xffb5d9ce:0xff42756b):special(k.s)?(light?0xffcbd6d8:0xff303b43):(light?0xffffffff:0xff272f36));if(!k.tool||active.indexOfValue(k.s)>=0)c.drawRoundRect(k.b,dp(5),dp(5),p);p.setColor(light?0xff1b353a:0xffecf1f1);p.setTypeface(Typeface.create("sans-serif-medium",0));p.setTextAlign(Paint.Align.CENTER);if(k.tool&&k.s.equals("PASTE")){pasteIcon(c,k);continue;}String label=display(k);p.setTextSize(dp(k.tool?19:label.length()>2?13:22));Paint.FontMetrics fm=p.getFontMetrics();c.drawText(label,k.b.centerX(),k.b.centerY()-(fm.ascent+fm.descent)/2,p);}}
 Key hit(float x,float y){
  if(list.isEmpty())return null;
  int tol=setting("tolerance",12);
  if(x< -dp(tol)||x>getWidth()+dp(tol)||y< -dp(tol)||y>getHeight()+dp(tol))return null;
  // Select a physical row first; avoid a large space bar stealing taps from the letter row.
  float rowY=0,bestRow=Float.MAX_VALUE;
  for(Key k:list){float d=Math.abs(y-k.b.centerY());if(d<bestRow){bestRow=d;rowY=k.b.centerY();}}
  // Respect direct hits in the central portion of each key; apply compensation near boundaries.
  Key best=null;float bestScore=Float.MAX_VALUE;
  for(Key k:list){if(Math.abs(k.b.centerY()-rowY)>0.1f)continue;
   if(x<k.b.left-dp(tol)-k.b.width()/2||x>k.b.right+dp(tol)+k.b.width()/2)continue;
   float ox=adjustable(k.s)?k.b.width()*setting("dx_"+k.s,0)/100f:0;
   float oy=adjustable(k.s)?k.b.height()*setting("dy_"+k.s,0)/100f:0;
   float w=k.b.width(),h=k.b.height();
   float dx=x-k.b.centerX()-ox,dy=y-k.b.centerY()-oy;
   float weight=adjustable(k.s)?Math.max(.8f,Math.min(1.25f,setting("hit_"+k.s,100)/100f)):1f;
   float score=(dx*dx)/(w*w*weight*weight)+0.14f*dy*dy/(h*h);
   if(score<bestScore){bestScore=score;best=k;}
  }
  if(best!=null&&(x<best.b.left-dp(tol)||x>best.b.right+dp(tol)))return null;
  return best;
 }
 void emit(String s,boolean repeating){
  long now=SystemClock.uptimeMillis();int debounce=setting("debounce",0);
  if(!repeating&&debounce>0&&s.equals(lastKey)&&now-lastTime<debounce)return;
  lastTime=now;lastKey=s;if(s.equals("TOP")){topSymbols=!topSymbols;layoutKeys(getWidth(),getHeight());invalidate();}else tap.on(s);
  vibrateKey();
  if(setting("sound",0)==1){AudioManager a=(AudioManager)getContext().getSystemService(Context.AUDIO_SERVICE);if(a!=null)a.playSoundEffect(AudioManager.FX_KEY_CLICK,0.35f);}
 }
 void vibrateKey(){
  if(setting("vibration",1)!=1)return;
  if(setting("system_haptic",0)==1){performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP,HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING);return;}
  Vibrator v=(Vibrator)getContext().getSystemService(Context.VIBRATOR_SERVICE);
  if(v==null||!v.hasVibrator())return;
  int ms=Math.max(5,Math.min(150,setting("vib_ms",65))),strength=Math.max(1,Math.min(255,setting("vib_amp",255)));
  try{if(Build.VERSION.SDK_INT>=26)v.vibrate(VibrationEffect.createOneShot(ms,v.hasAmplitudeControl()?strength:VibrationEffect.DEFAULT_AMPLITUDE));else v.vibrate(ms);}catch(SecurityException ignored){}
 }
 void calibrationSample(float x,float y){
  if(calibration==null||calibrationTarget==null)return;
  for(Key k:list)if(k.s.equals(calibrationTarget)){calibration.sample(100*(x-k.b.centerX())/k.b.width(),100*(y-k.b.centerY())/k.b.height());return;}
 }
 @Override public boolean onTouchEvent(MotionEvent e){
  int action=e.getActionMasked(),index=e.getActionIndex(),id=e.getPointerId(index);
  switch(action){
   case MotionEvent.ACTION_DOWN:case MotionEvent.ACTION_POINTER_DOWN:{
    if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(true);
    if(calibrationTarget!=null){calibrationSample(e.getX(index),e.getY(index));return true;}
    Key k=hit(e.getX(index),e.getY(index));if(k==null)return true;
    active.put(id,k.s);invalidate();
    if("⌫".equals(k.s)){emit(k.s,false);if(deleteId<0){deleteId=id;postDelayed(repeater,420);}}
    else if(setting("input_on_down",1)==1){emit(k.s,false);}
    return true;
   }
   case MotionEvent.ACTION_MOVE:return true;
   case MotionEvent.ACTION_UP:case MotionEvent.ACTION_POINTER_UP:{
    if(action==MotionEvent.ACTION_UP&&getParent()!=null)getParent().requestDisallowInterceptTouchEvent(false);
    String s=active.get(id);active.remove(id);
    if(id==deleteId){removeCallbacks(repeater);deleteId=-1;}
    if(s!=null&&!"⌫".equals(s)&&setting("input_on_down",1)==0){performClick();emit(s,false);}
    invalidate();return true;
   }
   case MotionEvent.ACTION_CANCEL:if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(false);active.clear();deleteId=-1;removeCallbacks(repeater);invalidate();return true;
   default:return true;
  }
 }
 @Override protected void onDetachedFromWindow(){removeCallbacks(repeater);deleteId=-1;active.clear();super.onDetachedFromWindow();}
 @Override public boolean performClick(){super.performClick();return true;}
}

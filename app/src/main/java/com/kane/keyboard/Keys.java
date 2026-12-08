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
 final Tap tap; final Paint p=new Paint(3); final SharedPreferences pref; final boolean allowThumb; boolean thumb=false;
 final ArrayList<Key> list=new ArrayList<>(); boolean ko=true,shift=false,sym=false,topSymbols=false; boolean light,extraSymbols=false; String[] candidates=new String[0]; boolean candidateBar=true; final RgbLights rgb=new RgbLights();
 final SparseArray<Runnable> longPresses=new SparseArray<>();final SparseArray<String> pending=new SparseArray<>();
 final SparseArray<String> active=new SparseArray<>(); int deleteId=-1; long lastTime=0; String lastKey="";
 String calibrationTarget=null; interface Calibration {void sample(float x,float y);} Calibration calibration;
 final Runnable repeater=new Runnable(){public void run(){if(deleteId>=0&&"⌫".equals(active.get(deleteId))){emit("⌫",true);postDelayed(this,75);}}};
 static class Key {String s;RectF b;boolean tool;Key(String s,RectF b){this(s,b,false);}Key(String s,RectF b,boolean tool){this.s=s;this.b=b;this.tool=tool;}}
 Keys(Context c,Tap t){this(c,t,false);}
 Keys(Context c,Tap t,boolean allowThumb){super(c);tap=t;this.allowThumb=allowThumb;pref=c.getSharedPreferences("kane",0);setFocusable(true);reload();}
 String profile(){android.content.res.Configuration c=getResources().getConfiguration();return (c.smallestScreenWidthDp>=600?"tablet":"phone")+(c.orientation==2?"_land_":"_port_");}
 int setting(String k,int def){return pref.getInt(profile()+k,def);}
 float dp(float n){return n*getResources().getDisplayMetrics().density;}
 void reload(){thumb=allowThumb&&setting("thumb_mode",0)==1;candidateBar=setting("candidate_bar",1)==1;light=pref.getBoolean("light",false);layoutKeys(getWidth(),getHeight());requestLayout();invalidate();}
 void update(boolean k,boolean sh,boolean sy){if(ko==k&&shift==sh&&sym==sy)return;ko=k;shift=sh;if(sym!=sy)extraSymbols=false;sym=sy;layoutKeys(getWidth(),getHeight());invalidate();}
 @Override protected void onMeasure(int w,int h){int width=MeasureSpec.getSize(w);int height=(int)dp(setting("height",getResources().getConfiguration().orientation==2?250:280));setMeasuredDimension(width,height+(int)dp(candidateBar?60:30)+(thumb?(int)thumbBottom():0));}
 @Override protected void onSizeChanged(int w,int h,int ow,int oh){layoutKeys(w,h);}
 String[][] rows(){
  String[] nums=(topSymbols?"% ? ! @ # & * ( ) / TOP":"1 2 3 4 5 6 7 8 9 0 TOP").split(" ");
  if(sym)return new String[][]{nums,(extraSymbols?"~ ` | \\ [ ] { } € ¥":"% ₩ = & · * - + < >").split(" "),(extraSymbols?"§ © ® ™ ° ± × ÷ [ ]":"@ # : ; ^ ♡ _ / ( )").split(" "),(extraSymbols?"MORE … \\ ` [ ] { } ⌫":"MORE ' \" ~ . , ! ? ⌫").split(" "),"!? 한/영 , SPACE . ↵".split(" ")};
  if(ko)return new String[][]{nums,(shift?"ㅃ ㅉ ㄸ ㄲ ㅆ ㅛ ㅕ ㅑ ㅒ ㅖ":"ㅂ ㅈ ㄷ ㄱ ㅅ ㅛ ㅕ ㅑ ㅐ ㅔ").split(" "),"ㅁ ㄴ ㅇ ㄹ ㅎ ㅗ ㅓ ㅏ ㅣ".split(" "),"⇧ ㅋ ㅌ ㅊ ㅍ ㅠ ㅜ ㅡ ⌫".split(" "),"!? 한/영 , SPACE . ↵".split(" ")};
  return new String[][]{nums,(shift?"Q W E R T Y U I O P":"q w e r t y u i o p").split(" "),(shift?"A S D F G H J K L":"a s d f g h j k l").split(" "),(shift?"⇧ Z X C V B N M ⌫":"⇧ z x c v b n m ⌫").split(" "),"!? 한/영 , SPACE . ↵".split(" ")};
 }
 boolean special(String s){return s.equals("MORE")||s.equals("TOP")||s.equals("SPACE")||s.equals("⇧")||s.equals("⌫")||s.equals("↵")||s.equals("!?")||s.equals("한/영")||s.equals("⚙")||s.equals("⌨");}
 static final String[] TARGETS={"ㅂ","ㅁ","ㄴ","ㅔ","ㅣ","ㅜ","ㅡ","SPACE"};
 boolean adjustable(String s){for(String k:TARGETS)if(k.equals(s))return true;return false;}
 float weight(String s){float base=s.equals("SPACE")?4.9f:(s.equals("한/영")||s.equals("⌫")||s.equals("⇧")||s.equals("↵")?1.25f:s.equals("TOP")?1.1f:1f);return base*(adjustable(s)?setting("w_"+s,100)/100f:1f);}
 void layoutKeys(int w,int h){
  list.clear();if(w==0||h==0)return;
  String[][] rows=rows();float margin=dp(5),gap=dp(4),toolbar=dp(30),candidateHeight=candidateBar?dp(30):0,height=(h-toolbar-candidateHeight-margin*2-gap*4)/5f;
  if(height<=0)return;
  String[] tools={"⚙","PASTE","SNIP","AI","TRANSLATE","UNDO","REDO","LEFT","RIGHT",allowThumb?"ONE_HAND":"⌨","HIDE"};
  float tw=(w-2*margin)/tools.length;
  for(int i=0;i<tools.length;i++)list.add(new Key(tools[i],new RectF(margin+i*tw,dp(1),margin+(i+1)*tw,toolbar-dp(2)),true));
  if(candidateBar){float cw=(w-2*margin)/3;for(int i=0;i<3;i++)list.add(new Key("CAND"+i,new RectF(margin+i*cw,toolbar,margin+(i+1)*cw,toolbar+candidateHeight-dp(1)),true));}
  if(thumb){layoutThumb(w,h,toolbar+candidateHeight);return;}
  float y=toolbar+candidateHeight+margin;
  float edge=(w-margin*2)*setting("edge_inset",2)/100f;
  float home=(w-margin*2)*setting("home_inset",5)/100f;
  for(int i=0;i<rows.length;i++){
   String[] row=rows[i];float inset=sym?0:(i==1?edge:i==2?edge+home:0);
   float sum=0;for(String s:row)sum+=weight(s);
   float avail=w-2*(margin+inset)-gap*(row.length-1),x=margin+inset;
   for(String s:row){float kw=avail*weight(s)/sum;list.add(new Key(s,new RectF(x,y,x+kw,y+height)));x+=kw+gap;}
   y+=height+gap;
  }
 }
 // T1: keep the existing two-set QWERTY order; bend rows into the measured right-thumb envelope.
 float thumbBottom(){android.content.res.Configuration c=getResources().getConfiguration();return c.orientation==2?dp(10):dp(Math.min(84,c.screenHeightDp*0.105f));}
 void layoutThumb(int w,int h,float top){
  String[][] r=rows();
  // Move delete above enter on the right edge, leaving the lower-right corner clear.
  r[1]=Arrays.copyOf(r[1],r[1].length+1);r[1][r[1].length-1]="⌫";
  r[2]=Arrays.copyOf(r[2],r[2].length+1);r[2][r[2].length-1]="↵";
  r[3]=Arrays.copyOf(r[3],r[3].length-1);
  r[4]=Arrays.copyOf(r[4],r[4].length-1);
  float left=w*.275f,right=w*.955f,span=right-left;
  float gap=dp(3),margin=dp(5),arc=Math.min(dp(38),span*.17f);
  float kh=(h-top-2*margin-thumbBottom()-arc-4*gap)/5f;
  if(kh<=0)return;
  // Same curve function for every row prevents neighboring rows overlapping.
  float[] starts={.12f,0f,.025f,.065f,.10f};
  float[] ends={1f,1f,1f,.94f,.86f};
  for(int i=0;i<r.length;i++){
   float a=left+span*starts[i],b=left+span*ends[i];
   float total=0;for(String s:r[i])total+=s.equals("SPACE")?3.5f:s.equals("⌫")||s.equals("↵")?1.2f:1f;
   float available=b-a-gap*(r[i].length-1),x=a;
   if(available<=0)continue;
   for(String s:r[i]){
    float weight=s.equals("SPACE")?3.5f:s.equals("⌫")||s.equals("↵")?1.2f:1f;
    float kw=available*weight/total,cx=x+kw*.5f;
    float t=Math.max(0,Math.min(1,(cx-left)/span));
    float y=top+margin+i*(kh+gap)+arc*(1-t)*(1-t);
    list.add(new Key(s,new RectF(x,y,x+kw,y+kh)));x+=kw+gap;
   }
  }
 }
 Key hitThumb(float x,float y){
  // Direct hit first; blank areas must not generate accidental characters.
  for(Key k:list)if(k.b.contains(x,y))return k;
  Key best=null;float bestDist=Float.MAX_VALUE;
  for(Key k:list){
   if(k.tool)continue;
   float dx=Math.max(0,Math.max(k.b.left-x,x-k.b.right));
   float dy=Math.max(0,Math.max(k.b.top-y,y-k.b.bottom));
   float d=dx*dx+dy*dy;
   if(d<=dp(2)*dp(2)&&d<bestDist){best=k;bestDist=d;}
  }
  return best;
 }
 String display(Key k){
  if(k.s.startsWith("CAND")){int i=k.s.charAt(4)-48;return i<candidates.length?candidates[i]:"";}
  switch(k.s){case "ONE_HAND":return thumb?"2H":"1H";case "TRANSLATE":return "한↔EN";case "AI":return "AI";case "SNIP":return "✦";case "MORE":return extraSymbols?"1/2":"2/2";case "!?":return sym?"가나다":"!?";case "TOP":return topSymbols?"123":"#+=";case "PASTE":return "붙여넣기";case "UNDO":return "↶";case "REDO":return "↷";case "LEFT":return "←";case "RIGHT":return "→";case "HIDE":return "⌄";case "SPACE":return ko?"한국어":"English";default:return k.s;}
 }
 void pasteIcon(Canvas c,Key k){
  float x=k.b.centerX(),y=k.b.centerY();p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(1.6f));c.drawRoundRect(x-dp(6),y-dp(7),x+dp(6),y+dp(8),dp(1.5f),dp(1.5f),p);c.drawRoundRect(x-dp(3),y-dp(9),x+dp(3),y-dp(5),dp(1),dp(1),p);p.setStyle(Paint.Style.FILL);
 }
 String secondary(String s){
  if(sym||!ko||!s.matches("[ㄱ-ㅎㅏ-ㅣ]"))return null;
  String primary="ㅂㅈㄷㄱㅅㅛㅕㅑㅐㅔㅁㄴㅇㄹㅎㅗㅓㅏㅣㅋㅌㅊㅍㅠㅜㅡ";
  String extras="%₩=&·*-+<>@#:;^♡/()'\"~.,!?";
  String shifted="ㅃㅉㄸㄲㅆㅒㅖ";String unshifted="ㅂㅈㄷㄱㅅㅐㅔ";int z=shifted.indexOf(s);
  if(z>=0)s=String.valueOf(unshifted.charAt(z));
  int i=primary.indexOf(s);return i>=0?String.valueOf(extras.charAt(i)):null;
 }
 @Override protected void onDraw(Canvas c){
  super.onDraw(c);int mode=setting("rgb_mode",0);long now=SystemClock.uptimeMillis();
  float intensity=setting("rgb_brightness",65)/100f,speed=setting("rgb_speed",50)/50f;
  int hue=setting("rgb_hue",195);
  rgb.prune(now);c.drawColor(mode>0?0xff0b101a:light?0xffe4e9e9:0xff171b20);
  if(mode>0)rgb.backlight(c,list,mode,now,intensity,speed,hue,getWidth(),dp(1));
  for(Key k:list){
   boolean pressed=active.indexOfValue(k.s)>=0||k.s.equals(calibrationTarget);
   p.setColor(pressed?(light?0xffb5d9ce:0xff42756b):special(k.s)?(light?0xffcbd6d8:0xff303b43):(light?0xffffffff:0xff272f36));
   if(k.s.equals("ONE_HAND")&&thumb)p.setColor(light?0xff9acfc4:0xff42756b);
   if(!k.tool||pressed||k.s.startsWith("CAND")||(k.s.equals("ONE_HAND")&&thumb)){
    if(mode>0&&!k.tool)rgb.cap(c,k,mode,now,intensity,speed,hue,getWidth(),dp(1),pressed);
    else c.drawRoundRect(k.b,dp(5),dp(5),p);
   }
   p.setColor(mode>0?0xfff3f7ff:light?0xff1b353a:0xffecf1f1);p.setTypeface(Typeface.create("sans-serif-medium",0));p.setTextAlign(Paint.Align.CENTER);
   if(k.tool&&k.s.equals("PASTE")){pasteIcon(c,k);continue;}
   String label=display(k);p.setTextSize(dp(k.s.startsWith("CAND")?13:k.s.equals("TRANSLATE")?12:k.s.equals("ONE_HAND")?13:k.tool?19:label.length()>2?13:22));if(thumb&&!k.tool){while(p.getTextSize()>dp(9)&&p.measureText(label)>k.b.width()-dp(4))p.setTextSize(p.getTextSize()-dp(1));}if(k.s.startsWith("CAND")){while(label.length()>1&&p.measureText(label)>k.b.width()-dp(12))label=label.substring(0,label.length()-1);if(!label.equals(display(k)))label+="…";}Paint.FontMetrics fm=p.getFontMetrics();c.drawText(label,k.b.centerX(),k.b.centerY()-(fm.ascent+fm.descent)/2,p);
   String sec=setting("secondary_labels",1)==1?secondary(k.s):null;
   if(sec!=null){p.setTextSize(dp(10));p.setTextAlign(Paint.Align.RIGHT);p.setColor(mode>0?0xff9eaec7:light?0xff708080:0xffa1aab0);c.drawText(sec,k.b.right-dp(4),k.b.top+dp(11),p);}
  }
  if(mode>0&&isShown()&&getWindowVisibility()==VISIBLE&&(mode==1||mode==4||rgb.hasPulses()))postInvalidateDelayed(33);
 }
 Key hit(float x,float y){
  if(list.isEmpty())return null;
  if(thumb)return hitThumb(x,y);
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
  lastTime=now;lastKey=s;if(s.equals("ONE_HAND")){thumb=!thumb;pref.edit().putInt(profile()+"thumb_mode",thumb?1:0).apply();layoutKeys(getWidth(),getHeight());requestLayout();invalidate();}else if(s.equals("MORE")){extraSymbols=!extraSymbols;layoutKeys(getWidth(),getHeight());invalidate();}else if(s.equals("TOP")){topSymbols=!topSymbols;layoutKeys(getWidth(),getHeight());invalidate();}else tap.on(s);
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
 void showCandidates(String[] values){candidates=values;invalidate();}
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
    active.put(id,k.s);if(setting("rgb_mode",0)>0&&!k.tool)rgb.strike(k.b.centerX(),k.b.centerY(),SystemClock.uptimeMillis());invalidate();
    if("ONE_HAND".equals(k.s)){
     finishPendingExcept(id);pending.put(id,k.s);
     Runnable hold=()->{if("ONE_HAND".equals(pending.get(id))){pending.remove(id);longPresses.remove(id);emit("⌨",false);invalidate();}};
     longPresses.put(id,hold);postDelayed(hold,550);
    }else if("⌫".equals(k.s)){finishPendingExcept(id);emit(k.s,false);if(deleteId<0){deleteId=id;postDelayed(repeater,420);}}
    else {
     String sec=secondary(k.s);
     // Long press is optional: preserve immediate input when disabled.
     if(sec!=null&&setting("long_symbols",1)==1){
      // Complete earlier pending keys in down order before a new pointer is processed.
      finishPendingExcept(id);
      pending.put(id,k.s);
      Runnable hold=()->{if(pending.get(id)!=null){pending.remove(id);longPresses.remove(id);emit(sec,false);invalidate();}};
      longPresses.put(id,hold);postDelayed(hold,setting("long_ms",420));
     }else{finishPendingExcept(id);if(setting("input_on_down",1)==1)emit(k.s,false);else pending.put(id,k.s);}
    }
    return true;
   }
   case MotionEvent.ACTION_MOVE:return true;
   case MotionEvent.ACTION_UP:case MotionEvent.ACTION_POINTER_UP:{
    if(action==MotionEvent.ACTION_UP&&getParent()!=null)getParent().requestDisallowInterceptTouchEvent(false);
    String s=active.get(id);active.remove(id);
    if(id==deleteId){removeCallbacks(repeater);deleteId=-1;}
    finishPending(id);
    invalidate();return true;
   }
   case MotionEvent.ACTION_CANCEL:clearPending();if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(false);active.clear();deleteId=-1;removeCallbacks(repeater);invalidate();return true;
   default:return true;
  }
 }
 void finishPending(int id){Runnable r=longPresses.get(id);if(r!=null)removeCallbacks(r);longPresses.remove(id);String s=pending.get(id);pending.remove(id);if(s!=null){performClick();emit(s,false);}}
 void finishPendingExcept(int id){while(pending.size()>0){int other=pending.keyAt(0);if(other==id)break;finishPending(other);}}
 void clearPending(){for(int i=0;i<longPresses.size();i++)removeCallbacks(longPresses.valueAt(i));longPresses.clear();pending.clear();}
 @Override protected void onDetachedFromWindow(){clearPending();rgb.clear();removeCallbacks(repeater);deleteId=-1;active.clear();super.onDetachedFromWindow();}
 @Override public boolean performClick(){super.performClick();return true;}
}

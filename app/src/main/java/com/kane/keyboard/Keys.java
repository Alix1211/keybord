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
 final Tap tap; final Paint p=new Paint(3); final Paint fanPaint=new Paint(Paint.ANTI_ALIAS_FLAG); ThumbLayout fan; final ArrayList<Key> fanKeys=new ArrayList<>(); final Region cachedFanRegion=new Region(); int fanW=-1,fanH=-1; boolean fanCandidates,fanLight; final Typeface fanTypeface=Typeface.create("sans-serif-medium",0); final Paint bitmapPaint=new Paint(Paint.FILTER_BITMAP_FLAG); float fanScale,fanOx,fanOy; final RectF fanDest=new RectF(); final SharedPreferences pref; final boolean allowThumb; boolean thumb=false;
 final ArrayList<Key> list=new ArrayList<>(); boolean ko=true,shift=false,sym=false,topSymbols=false; boolean light,extraSymbols=false; String[] candidates=new String[0]; boolean candidateBar=true; boolean voiceListening=false; final RgbLights rgb=new RgbLights();
 final SparseArray<Runnable> longPresses=new SparseArray<>();final SparseArray<String> pending=new SparseArray<>();
 final SparseArray<String> active=new SparseArray<>(); int deleteId=-1; long lastTime=0; String lastKey="";
 String calibrationTarget=null; interface Calibration {void sample(float x,float y);} Calibration calibration;
 final Runnable repeater=new Runnable(){public void run(){if(deleteId>=0&&"⌫".equals(active.get(deleteId))){emit("⌫",true);postDelayed(this,75);}}};
 static class Key {String s;RectF b;boolean tool;Path path;Region region;float labelX,labelY,fontSize;boolean fanFunction; int fanRow,fanIndex,shapeIndex=-1;Key(String s,RectF b){this(s,b,false);}Key(String s,RectF b,boolean tool){this.s=s;this.b=b;this.tool=tool;}}
 Keys(Context c,Tap t){this(c,t,false);}
 Keys(Context c,Tap t,boolean allowThumb){super(c);tap=t;this.allowThumb=allowThumb;pref=c.getSharedPreferences("kane",0);setFocusable(true);reload();}
 String profile(){android.content.res.Configuration c=getResources().getConfiguration();return (c.smallestScreenWidthDp>=600?"tablet":"phone")+(c.orientation==2?"_land_":"_port_");}
 int setting(String k,int def){return pref.getInt(profile()+k,def);}
 float dp(float n){return n*getResources().getDisplayMetrics().density;}
 void reload(){boolean oldThumb=thumb;thumb=allowThumb&&setting("thumb_mode",0)==1;candidateBar=setting("candidate_bar",1)==1;light=pref.getBoolean("light",false);if(oldThumb==thumb){layoutKeys(getWidth(),getHeight());}else{list.clear();}requestLayout();invalidate();}
 void update(boolean k,boolean sh,boolean sy){if(ko==k&&shift==sh&&sym==sy)return;ko=k;shift=sh;if(sym!=sy)extraSymbols=false;sym=sy;layoutKeys(getWidth(),getHeight());invalidate();}
 @Override protected void onMeasure(int w,int h){int width=MeasureSpec.getSize(w);int height=(int)dp(setting("height",getResources().getConfiguration().orientation==2?250:280));if(thumb){setMeasuredDimension(width,Math.round(fanHeight(width))+(int)(candidateBar?dp(30):0));}else setMeasuredDimension(width,height+(int)dp(candidateBar?60:30));}
 @Override protected void onSizeChanged(int w,int h,int ow,int oh){layoutKeys(w,h);}
 @Override protected void onLayout(boolean changed,int l,int t,int r,int b){super.onLayout(changed,l,t,r,b);if(thumb&&list.isEmpty()&&getWidth()>0&&getHeight()>0)layoutFan(getWidth(),getHeight());else if(!thumb&&list.isEmpty())layoutKeys(getWidth(),getHeight());}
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
  if(thumb){layoutFan(w,h);return;}
  String[][] rows=rows();float margin=dp(5),gap=dp(4),toolbar=dp(30),candidateHeight=candidateBar?dp(30):0,height=(h-toolbar-candidateHeight-margin*2-gap*4)/5f;
  if(height<=0)return;
  String[] tools={"⚙","PASTE","SNIP","AI","TRANSLATE","UNDO","REDO","LEFT","RIGHT",allowThumb?"ONE_HAND":"⌨","HIDE"};
  float tw=(w-2*margin)/tools.length;
  for(int i=0;i<tools.length;i++)list.add(new Key(tools[i],new RectF(margin+i*tw,dp(1),margin+(i+1)*tw,toolbar-dp(2)),true));
  if(candidateBar){float cw=(w-2*margin)/3;for(int i=0;i<3;i++)list.add(new Key("CAND"+i,new RectF(margin+i*cw,toolbar,margin+(i+1)*cw,toolbar+candidateHeight-dp(1)),true));}
  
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
 // R13.3: clean concentric fan paths, uniformly scaled and anchored to the right.
 float fanHeight(int w){
  float scale=Math.min(1f,setting("height",getResources().getConfiguration().orientation==2?250:280)/(getResources().getConfiguration().orientation==2?250f:280f));
  return Math.min(w*321f/375f*scale,dp(getResources().getConfiguration().screenHeightDp*.64f)-(candidateBar?dp(30):0));
 }
 void layoutFan(int w,int h){
  if(fan==null)fan=ThumbLayout.get(getContext());
  if(fanW==w&&fanH==h&&fanCandidates==candidateBar&&!fanKeys.isEmpty()){
   updateFanLabels();list.addAll(fanKeys);return;
  }
  fanKeys.clear();cachedFanRegion.setEmpty();fanW=w;fanH=h;fanCandidates=candidateBar;
  float top=candidateBar?dp(30):0;
  if(candidateBar){float cw=(w-dp(10))/3;for(int i=0;i<3;i++){Key key=new Key("CAND"+i,new RectF(dp(5)+(2-i)*cw,0,dp(5)+(3-i)*cw,top-dp(1)),true);fanKeys.add(key);}}
  fanScale=Math.min(w/375f,(h-top)/321f);if(fanScale<=0)return;
  fanOx=w-375f*fanScale;fanOy=h-321f*fanScale;fanDest.set(fanOx,fanOy,w,h);
  Matrix m=new Matrix();m.setScale(fanScale,fanScale);m.postTranslate(fanOx,fanOy);
  Path outline=new Path();outline.addPath(fan.outline,m);
  cachedFanRegion.setPath(outline,new Region(0,0,w,h));
  for(int i=0;i<fan.shapes.size();i++){
   ThumbLayout.Shape shape=fan.shapes.get(i);int row=shape.row,index=shape.index;
   RectF bounds=new RectF(shape.bounds);m.mapRect(bounds);
   Key key=new Key("",bounds,row>=5);key.path=shape.path;key.labelX=fanOx+shape.x*fanScale;key.labelY=fanOy+shape.y*fanScale;
   key.fontSize=(row==0?15:row==4?(index==0?9:index==1?11:index==3?15:19):row==5?(index==0?19:14):19)*fanScale;
   key.fanFunction=row>=4;key.fanRow=row;key.fanIndex=index;key.shapeIndex=i;fanKeys.add(key);
  }
  updateFanLabels();list.addAll(fanKeys);
 }
 void updateFanLabels(){
  String[][] r=rows();String[] bottom={"한/영","!?",",","SPACE",".","↵"};
  for(Key key:fanKeys){if(key.path==null)continue;int row=key.fanRow,index=key.fanIndex;key.s=row==6?"VOICE":row==5?(index==0?"FAN_MENU":"ONE_HAND"):row==4?bottom[index]:r[row][index];}
 }
 boolean candidateVisible(Key key){int i=key.s.charAt(4)-48;return i>=0&&i<candidates.length&&!candidates[i].isEmpty();}
 Key hitThumb(float x,float y){
  for(Key key:list)if(key.path==null&&candidateVisible(key)&&key.b.contains(x,y))return key;
  if(fan==null||fanScale<=0)return null;
  int id=fan.hit((x-fanOx)/fanScale,(y-fanOy)/fanScale);
  if(id<0)return null;for(Key key:list)if(key.shapeIndex==id)return key;return null;
 }
 Region fanTouchable(){
  Region r=list.isEmpty()?new Region():new Region(cachedFanRegion);
  for(Key key:list)if(key.path==null&&candidateVisible(key))r.op((int)key.b.left,(int)key.b.top,(int)Math.ceil(key.b.right),(int)Math.ceil(key.b.bottom),Region.Op.UNION);
  return r;
 }
 void showFanMenu(){
  android.widget.PopupMenu menu=new android.widget.PopupMenu(getContext(),this);
  String[] ids={"⚙","PASTE","SNIP","AI","TRANSLATE","UNDO","REDO","LEFT","RIGHT","TOP","⌨","HIDE"};
  String[] names={"설정","붙여넣기","단축 문구","AI 교정","번역","실행 취소","다시 실행","왼쪽","오른쪽","숫자 / 상단 기호","키보드 선택","키보드 숨기기"};
  for(int i=0;i<ids.length;i++)menu.getMenu().add(0,i+1,i,names[i]);
  String extra=sym?rows()[2][9]:null;if(extra!=null)menu.getMenu().add(0,99,99,extra);
  menu.setOnMenuItemClickListener(item->{int id=item.getItemId();if(id==99){emit(extra,false);return true;}if(id>0&&id<=ids.length){emit(ids[id-1],false);return true;}return false;});
  menu.show();
 }
 void drawFan(Canvas c){
  if(fan==null||list.isEmpty()||fanScale<=0)return;
  c.drawBitmap(light?fan.light:fan.dark,null,fanDest,bitmapPaint);
  fanPaint.setTypeface(fanTypeface);fanPaint.setTextAlign(Paint.Align.CENTER);fanPaint.setStyle(Paint.Style.FILL);
  for(Key key:list){
   if(key.path==null&&!candidateVisible(key))continue;
   boolean pressed=active.indexOfValue(key.s)>=0;
   if(key.path==null){fanPaint.setColor(light?0xffcbd6d8:0xff303b43);c.drawRoundRect(key.b,dp(4),dp(4),fanPaint);}
   else if(pressed){c.save();c.translate(fanOx,fanOy);c.scale(fanScale,fanScale);fanPaint.setColor(0x557961a1);c.drawPath(key.path,fanPaint);c.restore();}
   if(key.s.equals("VOICE")){drawVoiceIcon(c,key);continue;}
   String label=key.s.equals("FAN_MENU")?"☰":key.s.equals("SPACE")?"SPACE":key.s.equals("!?")?(sym?"가나다":"기호"):display(key);
   fanPaint.setTextSize(key.path==null?dp(13):key.fontSize);fanPaint.setColor(light?0xff1b353a:Color.WHITE);
   while(fanPaint.getTextSize()>dp(8)&&fanPaint.measureText(label)>key.b.width()-dp(3))fanPaint.setTextSize(fanPaint.getTextSize()-1);
   Paint.FontMetrics fm=fanPaint.getFontMetrics();float x=key.path==null?key.b.centerX():key.labelX,y=key.path==null?key.b.centerY():key.labelY;
   c.drawText(label,x,y-(fm.ascent+fm.descent)/2,fanPaint);
  }
 }
 void setVoiceListening(boolean listening){if(voiceListening!=listening){voiceListening=listening;invalidate();}}
 void drawVoiceIcon(Canvas c,Key key){
  float x=key.b.centerX(),y=key.b.centerY(),u=Math.min(key.b.height()/40f,key.b.width()/46f);
  fanPaint.setColor(voiceListening?0xffee849d:light?0xff1b353a:Color.WHITE);
  if(voiceListening){c.drawRoundRect(x-8*u,y-8*u,x+8*u,y+8*u,2*u,2*u,fanPaint);return;}
  c.drawRoundRect(x-5*u,y-12*u,x+5*u,y+3*u,5*u,5*u,fanPaint);
  fanPaint.setStyle(Paint.Style.STROKE);fanPaint.setStrokeWidth(2*u);fanPaint.setStrokeCap(Paint.Cap.ROUND);
  c.drawArc(x-10*u,y-8*u,x+10*u,y+10*u,0,180,false,fanPaint);
  c.drawLine(x,y+10*u,x,y+14*u,fanPaint);c.drawLine(x-5*u,y+14*u,x+5*u,y+14*u,fanPaint);
  fanPaint.setStyle(Paint.Style.FILL);fanPaint.setStrokeCap(Paint.Cap.BUTT);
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
  super.onDraw(c);if(thumb){drawFan(c);return;}int mode=setting("rgb_mode",0);long now=SystemClock.uptimeMillis();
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
  lastTime=now;lastKey=s;if(s.equals("FAN_MENU")){showFanMenu();}else if(s.equals("ONE_HAND")){thumb=!thumb;list.clear();pref.edit().putInt(profile()+"thumb_mode",thumb?1:0).apply();requestLayout();invalidate();}else if(s.equals("MORE")){extraSymbols=!extraSymbols;layoutKeys(getWidth(),getHeight());invalidate();}else if(s.equals("TOP")){topSymbols=!topSymbols;layoutKeys(getWidth(),getHeight());invalidate();}else tap.on(s);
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
 int visibleCandidateMask(String[] a){int mask=0;for(int i=0;i<Math.min(3,a.length);i++)if(!a[i].isEmpty())mask|=1<<i;return mask;}
 void showCandidates(String[] values){if(Arrays.equals(candidates,values))return;boolean changed=visibleCandidateMask(candidates)!=visibleCandidateMask(values);candidates=values;if(thumb&&candidateBar&&changed)requestLayout();invalidate();}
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
    active.put(id,k.s);if(!thumb&&setting("rgb_mode",0)>0&&!k.tool)rgb.strike(k.b.centerX(),k.b.centerY(),SystemClock.uptimeMillis());invalidate();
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

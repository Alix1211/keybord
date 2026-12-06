package com.kane.keyboard;
import android.inputmethodservice.InputMethodService;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputMethodManager;
import android.content.Intent;
import android.view.KeyEvent;
import android.text.InputType;
import android.os.Handler;
import android.os.Looper;
import java.util.*;
import android.app.AlertDialog;
import android.view.WindowManager;

public class KaneIME extends InputMethodService {
 final Hangul h=new Hangul();
 boolean korean=true,shift=false,symbol=false; Keys keys;
 CorrectionEngine engine; boolean sensitive=true; final Handler handler=new Handler(Looper.getMainLooper()); List<CorrectionEngine.Candidate> candidates=new ArrayList<>(); CorrectionEngine.Candidate lastFix; String lastTail=""; final Runnable refreshTask=()->refresh();
 @Override public View onCreateInputView(){engine=new CorrectionEngine(this);keys=new Keys(this,k->press(k));scheduleRefresh();return keys;}
 @Override public void onStartInput(EditorInfo info,boolean restarting){super.onStartInput(info,restarting);h.clear();shift=false;symbol=false;sensitive=isSensitive(info);lastFix=null;lastTail="";if(keys!=null)keys.showCandidates(new String[0]);if(keys!=null)keys.update(korean,shift,symbol);}
 @Override public void onStartInputView(EditorInfo info,boolean restarting){super.onStartInputView(info,restarting);if(keys!=null){keys.update(korean,shift,symbol);keys.reload();}scheduleRefresh();}
 @Override public void onFinishInput(){handler.removeCallbacks(refreshTask);flush();candidates.clear();lastFix=null;if(keys!=null)keys.showCandidates(new String[0]);super.onFinishInput();}
 @Override public boolean onEvaluateFullscreenMode(){return false;}
 void flush(){InputConnection c=getCurrentInputConnection();if(c!=null)c.finishComposingText();h.clear();}
 @Override public void onUpdateSelection(int a,int b,int ns,int ne,int cs,int ce){super.onUpdateSelection(a,b,ns,ne,cs,ce);if(!h.show().isEmpty()&&ce>=0&&ne!=ce){flush();}scheduleRefresh();}
 void moveCursor(InputConnection c,int key){c.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN,key));c.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP,key));}
 boolean isSensitive(EditorInfo info){if(info==null)return true;int cls=info.inputType&InputType.TYPE_MASK_CLASS,v=info.inputType&InputType.TYPE_MASK_VARIATION;return cls==InputType.TYPE_CLASS_NUMBER||cls==InputType.TYPE_CLASS_PHONE||cls==InputType.TYPE_CLASS_DATETIME||cls==InputType.TYPE_NULL||v==InputType.TYPE_TEXT_VARIATION_PASSWORD||v==InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD||v==InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD||v==InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS||v==InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS||v==InputType.TYPE_TEXT_VARIATION_URI||(info.imeOptions&EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING)!=0;}
 boolean enabled(String key,int def){return keys!=null&&keys.setting(key,def)==1;}
 void scheduleRefresh(){handler.removeCallbacks(refreshTask);handler.postDelayed(refreshTask,90);}
 String before(InputConnection c){if(c==null)return "";try{CharSequence s=c.getTextBeforeCursor(180,0);return s==null?"":s.toString();}catch(Exception e){return "";}}
 List<CorrectionEngine.Candidate> current(InputConnection c){
  if(engine==null||sensitive)return new ArrayList<>();
  return engine.suggestions(before(c),enabled("typo",1),enabled("spacing",1),enabled("recommend",1),enabled("general_dictionary",1));
 }
 void refresh(){
  if(keys==null||engine==null)return;
  candidates=current(getCurrentInputConnection());String[] labels=new String[candidates.size()];for(int i=0;i<labels.length;i++)labels[i]=candidates.get(i).to;keys.showCandidates(labels);
 }
 boolean replace(InputConnection c,CorrectionEngine.Candidate a,boolean learn){
  if(c==null||sensitive||a==null||!CorrectionEngine.suffix(before(c),a.from))return false;
  flush();if(!CorrectionEngine.suffix(before(c),a.from))return false;
  c.beginBatchEdit();boolean ok=false;
  try{if(c.deleteSurroundingText(a.from.length(),0)){ok=c.commitText(a.to,1);if(!ok)c.commitText(a.from,1);}}finally{c.endBatchEdit();}
  if(ok){lastFix=a;lastTail=a.to;if(learn&&enabled("learning",1))engine.accepted(a);}return ok;
 }
 boolean undoFix(InputConnection c){
  if(lastFix==null||sensitive||!before(c).endsWith(lastTail))return false;CorrectionEngine.Candidate a=lastFix;
  flush();if(!before(c).endsWith(lastTail))return false;
  String ending=lastTail.substring(a.to.length());c.beginBatchEdit();boolean ok=false;try{if(c.deleteSurroundingText(lastTail.length(),0))ok=c.commitText(a.from+ending,1);}finally{c.endBatchEdit();}
  if(ok&&enabled("learning",1))engine.rejected(a);lastFix=null;lastTail="";return ok;
 }
 void showSnippets(InputConnection c){
  if(sensitive||engine==null||keys==null)return;List<CorrectionEngine.Candidate> a=engine.snippets();
  if(a.isEmpty()){startActivity(new Intent(this,SettingsActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));return;}
  String[] labels=new String[a.size()];for(int i=0;i<labels.length;i++)labels[i]=a.get(i).to;
  android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(this).setTitle("개인 단축 문구").setItems(labels,(d,i)->{InputConnection now=getCurrentInputConnection();if(now!=null&&!sensitive){flush();now.commitText(labels[i],1);scheduleRefresh();}}).create();
  android.view.Window w=dialog.getWindow();if(w!=null){WindowManager.LayoutParams lp=w.getAttributes();lp.token=keys.getWindowToken();lp.type=WindowManager.LayoutParams.TYPE_APPLICATION_ATTACHED_DIALOG;w.setAttributes(lp);}
  try{dialog.show();}catch(Exception e){startActivity(new Intent(this,SettingsActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}
 }
 void press(String k){
  InputConnection c=getCurrentInputConnection();if(c==null)return;
  if(k.startsWith("CAND")){int i=k.charAt(4)-48;if(i>=0&&i<candidates.size())replace(c,candidates.get(i),true);scheduleRefresh();return;}
  switch(k){
  case "⇧":shift=!shift;break;
  case "한/영":flush();korean=!korean;symbol=false;shift=false;break;
  case "!?":flush();symbol=!symbol;shift=false;break;
  case "PASTE":flush();c.performContextMenuAction(android.R.id.paste);break;
  case "SNIP":showSnippets(c);break;
  case "UNDO":if(!undoFix(c)){flush();c.performContextMenuAction(android.R.id.undo);}break;
  case "REDO":flush();c.performContextMenuAction(android.R.id.redo);break;
  case "LEFT":flush();moveCursor(c,KeyEvent.KEYCODE_DPAD_LEFT);break;
  case "RIGHT":flush();moveCursor(c,KeyEvent.KEYCODE_DPAD_RIGHT);break;
  case "HIDE":flush();requestHideSelf(0);break;
  case "⚙":flush();startActivity(new Intent(this,SettingsActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));break;
  case "⌨":flush();((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker();break;
  case "⌫":if(h.back())c.setComposingText(h.show(),1);else{CharSequence s=c.getSelectedText(0);if(s!=null&&s.length()>0)c.commitText("",1);else if(!c.deleteSurroundingTextInCodePoints(1,0)){c.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_DEL));c.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP,KeyEvent.KEYCODE_DEL));}}break;
  case "↵":flush();if(!sendDefaultEditorAction(true))c.commitText("\n",1);break;
  case "SPACE":boolean applied=false;if(enabled("auto_confirmed",0)&&!sensitive){for(CorrectionEngine.Candidate a:current(c)){if(a.automatic){applied=replace(c,a,false);break;}}}flush();c.commitText(" ",1);if(applied)lastTail+=" ";break;
  default:
   if(korean&&!symbol&&k.length()==1&&(Hangul.L.indexOf(k.charAt(0))>=0||Hangul.V.indexOf(k.charAt(0))>=0)){
    String done=h.add(k.charAt(0));c.beginBatchEdit();if(!done.isEmpty())c.commitText(done,1);c.setComposingText(h.show(),1);c.endBatchEdit();
   }else{flush();c.commitText(k,1);}
   if(shift)shift=false;
  }
  if(keys!=null)keys.update(korean,shift,symbol);scheduleRefresh();
 }
}

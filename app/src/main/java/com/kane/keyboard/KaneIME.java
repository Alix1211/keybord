package com.kane.keyboard;
import android.inputmethodservice.InputMethodService;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputMethodManager;
import android.content.Intent;
import android.view.KeyEvent;

public class KaneIME extends InputMethodService {
 final Hangul h=new Hangul();
 boolean korean=true,shift=false,symbol=false; Keys keys;
 @Override public View onCreateInputView(){keys=new Keys(this,k->press(k));return keys;}
 @Override public void onStartInput(EditorInfo info,boolean restarting){super.onStartInput(info,restarting);h.clear();shift=false;symbol=false;if(keys!=null)keys.update(korean,shift,symbol);}
 @Override public void onStartInputView(EditorInfo info,boolean restarting){super.onStartInputView(info,restarting);if(keys!=null){keys.update(korean,shift,symbol);keys.reload();}}
 @Override public void onFinishInput(){flush();super.onFinishInput();}
 @Override public boolean onEvaluateFullscreenMode(){return false;}
 void flush(){InputConnection c=getCurrentInputConnection();if(c!=null)c.finishComposingText();h.clear();}
 @Override public void onUpdateSelection(int a,int b,int ns,int ne,int cs,int ce){super.onUpdateSelection(a,b,ns,ne,cs,ce);if(!h.show().isEmpty()&&ce>=0&&ne!=ce){flush();}}
 void moveCursor(InputConnection c,int key){c.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN,key));c.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP,key));}
 void press(String k){
  InputConnection c=getCurrentInputConnection();if(c==null)return;
  switch(k){
  case "⇧":shift=!shift;break;
  case "한/영":flush();korean=!korean;symbol=false;shift=false;break;
  case "!?":flush();symbol=!symbol;shift=false;break;
  case "PASTE":flush();c.performContextMenuAction(android.R.id.paste);break;
  case "UNDO":flush();c.performContextMenuAction(android.R.id.undo);break;
  case "REDO":flush();c.performContextMenuAction(android.R.id.redo);break;
  case "LEFT":flush();moveCursor(c,KeyEvent.KEYCODE_DPAD_LEFT);break;
  case "RIGHT":flush();moveCursor(c,KeyEvent.KEYCODE_DPAD_RIGHT);break;
  case "HIDE":flush();requestHideSelf(0);break;
  case "⚙":flush();startActivity(new Intent(this,SettingsActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));break;
  case "⌨":flush();((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker();break;
  case "⌫":if(h.back())c.setComposingText(h.show(),1);else{CharSequence s=c.getSelectedText(0);if(s!=null&&s.length()>0)c.commitText("",1);else if(!c.deleteSurroundingTextInCodePoints(1,0)){c.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_DEL));c.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP,KeyEvent.KEYCODE_DEL));}}break;
  case "↵":flush();if(!sendDefaultEditorAction(true))c.commitText("\n",1);break;
  case "SPACE":flush();c.commitText(" ",1);break;
  default:
   if(korean&&!symbol&&k.length()==1&&(Hangul.L.indexOf(k.charAt(0))>=0||Hangul.V.indexOf(k.charAt(0))>=0)){
    String done=h.add(k.charAt(0));c.beginBatchEdit();if(!done.isEmpty())c.commitText(done,1);c.setComposingText(h.show(),1);c.endBatchEdit();
   }else{flush();c.commitText(k,1);}
   if(shift)shift=false;
  }
  if(keys!=null)keys.update(korean,shift,symbol);
 }
}

package com.kane.keyboard;
import android.app.Activity;import android.os.Bundle;import android.content.*;import android.provider.Settings;import android.view.*;import android.view.inputmethod.InputMethodManager;import android.widget.*;import android.graphics.Color;

public class SettingsActivity extends Activity{
 android.content.SharedPreferences p;LinearLayout root;Keys preview;String profile;
 int dp(int n){return (int)(n*getResources().getDisplayMetrics().density);}
 @Override public void onCreate(Bundle b){super.onCreate(b);p=getSharedPreferences("kane",0);android.content.res.Configuration c=getResources().getConfiguration();profile=(c.smallestScreenWidthDp>=600?"tablet":"phone")+(c.orientation==2?"_land_":"_port_");render();}
 void render(){ScrollView scroll=new ScrollView(this);root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(18),dp(16),dp(18),dp(24));root.setBackgroundColor(0xfff2f5f4);scroll.addView(root);setContentView(scroll);
 label("KANE KEYBOARD",26);label("R01 · 개인 맞춤 두벌식 / English",15);label("1. 키보드 활성화  2. 기본 키보드 선택",15);
 button("키보드 활성화",()->startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
 button("기본 키보드 선택",()->((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker());
 Switch theme=new Switch(this);theme.setText("밝은 키보드");theme.setChecked(p.getBoolean("light",false));theme.setOnCheckedChangeListener((v,on)->{p.edit().putBoolean("light",on).apply();preview.reload();});root.addView(theme);
 label("현재 화면별 설정: "+profile,14);
 preview=new Keys(this,k->{ });root.addView(preview,new LinearLayout.LayoutParams(-1,-2));
 slider("키보드 높이","height",200,360,getResources().getConfiguration().orientation==2?250:280);
 for(String s:new String[]{"ㅁ","ㄴ","ㅜ","ㅡ","SPACE"}){String name=s.equals("SPACE")?"스페이스바":s;slider(name+" 키 너비 (%)","w_"+s,75,150,100);slider(name+" 터치 가중치 (%)","hit_"+s,80,160,100);}
 button("현재 화면 설정 초기화",()->{android.content.SharedPreferences.Editor e=p.edit();for(String k:p.getAll().keySet())if(k.startsWith(profile))e.remove(k);e.apply();render();});
 label("입력 테스트",20);EditText edit=new EditText(this);edit.setHint("여기에 입력해 보세요");edit.setMinLines(2);root.addView(edit);label("R01은 수동 보정 버전입니다. 오타 자동 학습 및 사전 기능은 아직 없습니다. 인터넷 권한 없이 동작합니다.",14);
 }
 void label(String s,int size){TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(0xff203438);v.setPadding(0,dp(7),0,dp(3));root.addView(v);}
 void button(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setOnClickListener(v->r.run());root.addView(b);}
 void slider(String s,String k,int min,int max,int def){TextView v=new TextView(this);int current=p.getInt(profile+k,def);v.setText(s+" : "+current);v.setTextColor(0xff203438);root.addView(v);SeekBar bar=new SeekBar(this);bar.setMax(max-min);bar.setProgress(current-min);root.addView(bar);bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar b){} public void onStopTrackingTouch(SeekBar b){} public void onProgressChanged(SeekBar b,int value,boolean from){if(from){int val=value+min;p.edit().putInt(profile+k,val).apply();v.setText(s+" : "+val);preview.reload();preview.update(true,false,false);}}});}
}

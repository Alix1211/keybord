package com.kane.keyboard;
import android.app.Activity;import android.os.Bundle;import android.content.*;import android.provider.Settings;import android.view.*;import android.view.inputmethod.InputMethodManager;import android.widget.*;import android.graphics.Color;

public class SettingsActivity extends Activity{
 android.content.SharedPreferences p;LinearLayout root;Keys preview;String profile; TextView calibrationLabel; int calibrationIndex=0, samples=0; float sumX=0,sumY=0;
 int dp(int n){return (int)(n*getResources().getDisplayMetrics().density);}
 @Override public void onCreate(Bundle b){super.onCreate(b);p=getSharedPreferences("kane",0);android.content.res.Configuration c=getResources().getConfiguration();profile=(c.smallestScreenWidthDp>=600?"tablet":"phone")+(c.orientation==2?"_land_":"_port_");render();}
 void render(){ScrollView scroll=new ScrollView(this);root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(18),dp(16),dp(18),dp(24));root.setBackgroundColor(0xfff2f5f4);scroll.addView(root);setContentView(scroll);
 label("KANE KEYBOARD",26);label("R04 · 양손 엄지 입력 최적화",15);label("1. 키보드 활성화  2. 기본 키보드 선택",15);
 button("키보드 활성화",()->startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
 button("기본 키보드 선택",()->((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker());
 Switch theme=new Switch(this);theme.setText("밝은 키보드");theme.setChecked(p.getBoolean("light",false));theme.setOnCheckedChangeListener((v,on)->{p.edit().putBoolean("light",on).apply();preview.reload();});root.addView(theme);
 label("현재 화면별 설정: "+profile,14);
 preview=new Keys(this,k->{ });root.addView(preview,new LinearLayout.LayoutParams(-1,-2));
 label("RGB 조명",20);
 choice("조명 효과","rgb_mode",new String[]{"끄기","RGB 웨이브","터치 리플","타건 잔광","숨쉬기","단색 네온"},0);
 slider("조명 밝기 (%)","rgb_brightness",0,100,65);
 slider("조명 속도 (%)","rgb_speed",25,150,50);
 slider("기본 색상 (색상환)","rgb_hue",0,359,195);
 toggle("보조 특수문자 표시","secondary_labels",1);
 toggle("길게 눌러 특수문자 입력 (선택 시 글쇠 입력 판정 변경)","long_symbols",0);
 slider("길게 누르기 시간 (ms)","long_ms",250,800,420);
 slider("자판 높이 (상단 기능바 제외)","height",180,360,getResources().getConfiguration().orientation==2?250:280);
 toggle("누르는 순간 입력 (끄면 손을 뗄 때)","input_on_down",1);
 toggle("키 입력 진동","vibration",1);
 slider("진동 강도","vib_amp",1,255,255);
 slider("진동 길이 (ms)","vib_ms",5,150,65);
 toggle("시스템 키보드 진동 사용 (끄면 직접 진동)","system_haptic",0);
 button("진동 테스트",()->preview.vibrateKey());
 slider("첫 글자줄 양쪽 여백 (%)","edge_inset",0,5,2);
 slider("ㅁ·ㅣ 줄 추가 들여쓰기 (%)","home_inset",0,8,5);
 toggle("키 입력 효과음","sound",0);
 slider("터치 허용 범위 (dp)","tolerance",0,28,12);
 slider("같은 키 중복 방지 (ms, 0=사용 안 함)","debounce",0,90,0);
 label("터치 보정 · 안내된 키를 5회씩 누르세요",20);
 calibrationLabel=new TextView(this);calibrationLabel.setText("측정 전");calibrationLabel.setTextColor(0xff203438);root.addView(calibrationLabel);
 button("터치 위치 측정 시작 / 다시 시작",()->{calibrationIndex=0;samples=0;sumX=0;sumY=0;nextTarget();});
 button("측정 중지",()->{preview.calibrationTarget=null;preview.calibration=null;preview.invalidate();calibrationLabel.setText("측정 중지");});
 for(String s:Keys.TARGETS){String name=s.equals("SPACE")?"스페이스바":s;slider(name+" 키 너비 (%)","w_"+s,75,150,100);slider(name+" 터치 가중치 (%)","hit_"+s,80,125,100);slider(name+" 터치 중심 좌우 (%)","dx_"+s,-30,30,0);slider(name+" 터치 중심 상하 (%)","dy_"+s,-30,30,0);}
 button("현재 화면 설정 초기화",()->{android.content.SharedPreferences.Editor e=p.edit();for(String k:p.getAll().keySet())if(k.startsWith(profile))e.remove(k);e.apply();render();});
 label("입력 테스트",20);EditText edit=new EditText(this);edit.setHint("여기에 입력해 보세요");edit.setMinLines(2);root.addView(edit);label("R04은 숫자/기호열 전환, 상단 기능바 및 줄별 들여쓰기를 지원합니다. 실행 취소·다시 실행은 입력 앱 지원에 따라 동작합니다. 일반 입력 내용을 수집하지 않습니다. 자동 문장 교정과 사전 기능은 아직 없습니다.",14);
 }
 void nextTarget(){
  if(calibrationIndex>=Keys.TARGETS.length){preview.calibrationTarget=null;preview.calibration=null;preview.invalidate();calibrationLabel.setText("측정 완료. 보정값을 저장했습니다.");return;}
  String target=Keys.TARGETS[calibrationIndex];preview.calibrationTarget=target;
  calibrationLabel.setText((target.equals("SPACE")?"스페이스바":target)+" 키를 누르세요 · "+samples+"/5");
  preview.calibration=(x,y)->{sumX+=x;sumY+=y;samples++;if(samples>=5){int dx=Math.max(-30,Math.min(30,Math.round(sumX/5))),dy=Math.max(-30,Math.min(30,Math.round(sumY/5)));p.edit().putInt(profile+"dx_"+target,dx).putInt(profile+"dy_"+target,dy).apply();calibrationIndex++;samples=0;sumX=0;sumY=0;}nextTarget();};
  preview.invalidate();
 }
 void toggle(String label,String key,int def){Switch sw=new Switch(this);sw.setText(label);sw.setChecked(p.getInt(profile+key,def)==1);sw.setOnCheckedChangeListener((v,on)->{p.edit().putInt(profile+key,on?1:0).apply();preview.reload();});root.addView(sw);}
 void choice(String title,String key,String[] values,int def){
  label(title,15);Spinner sp=new Spinner(this);ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,values);sp.setAdapter(a);sp.setSelection(Math.max(0,Math.min(values.length-1,p.getInt(profile+key,def))));root.addView(sp);
  sp.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> parent){}public void onItemSelected(android.widget.AdapterView<?> parent,View v,int pos,long id){p.edit().putInt(profile+key,pos).apply();preview.reload();}});
 }
 void label(String s,int size){TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(0xff203438);v.setPadding(0,dp(7),0,dp(3));root.addView(v);}
 void button(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setOnClickListener(v->r.run());root.addView(b);}
 void slider(String s,String k,int min,int max,int def){TextView v=new TextView(this);int current=Math.max(min,Math.min(max,p.getInt(profile+k,def)));v.setText(s+" : "+current);v.setTextColor(0xff203438);root.addView(v);SeekBar bar=new SeekBar(this);bar.setMax(max-min);bar.setProgress(current-min);root.addView(bar);bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar b){} public void onStopTrackingTouch(SeekBar b){} public void onProgressChanged(SeekBar b,int value,boolean from){if(from){int val=value+min;p.edit().putInt(profile+k,val).apply();v.setText(s+" : "+val);preview.reload();preview.update(true,false,false);}}});}
}

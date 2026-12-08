package com.kane.keyboard;
import android.app.Activity;import android.os.Bundle;import android.content.*;import android.provider.Settings;import android.view.*;import android.view.inputmethod.InputMethodManager;import android.widget.*;import android.graphics.Color;
import org.json.*;import java.io.*;import java.nio.charset.StandardCharsets;import android.app.AlertDialog;

public class SettingsActivity extends Activity{
 android.content.SharedPreferences p;LinearLayout root;Keys preview;String profile; CorrectionEngine engine; TextView calibrationLabel; int calibrationIndex=0, samples=0; float sumX=0,sumY=0;
 int dp(int n){return (int)(n*getResources().getDisplayMetrics().density);}
 @Override public void onCreate(Bundle b){super.onCreate(b);p=getSharedPreferences("kane",0);engine=new CorrectionEngine(this);android.content.res.Configuration c=getResources().getConfiguration();profile=(c.smallestScreenWidthDp>=600?"tablet":"phone")+(c.orientation==2?"_land_":"_port_");render();}
 int tab=0,selectedTarget=0; LinearLayout frame,tabBar,keyControls; ScrollView scroll; EditText test; Button[] tabButtons=new Button[4]; boolean previewOpen=false;
 void render(){
  String saved=test==null?"":test.getText().toString();
  int cursor=test==null?0:Math.max(0,test.getSelectionEnd());
  frame=new LinearLayout(this);frame.setOrientation(1);frame.setBackgroundColor(0xfff2f5f4);
  frame.setFocusableInTouchMode(true);
  // The test editor and tab navigation are outside the scroll view.
  LinearLayout fixed=new LinearLayout(this);fixed.setOrientation(1);fixed.setPadding(dp(10),dp(3),dp(10),dp(3));
  LinearLayout line=new LinearLayout(this);line.setGravity(Gravity.CENTER_VERTICAL);
  test=new EditText(this);test.setTextSize(16);test.setSingleLine(true);
  test.setInputType(android.text.InputType.TYPE_CLASS_TEXT);test.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI|android.view.inputmethod.EditorInfo.IME_FLAG_NO_FULLSCREEN|android.view.inputmethod.EditorInfo.IME_ACTION_NONE);
  test.setHint("자판·교정 입력 테스트");test.setText(saved);test.setSelection(Math.min(cursor,saved.length()));
  line.addView(test,new LinearLayout.LayoutParams(0,dp(44),1));
  Button clear=new Button(this);clear.setText("지우기");clear.setAllCaps(false);clear.setTextSize(12);clear.setMinWidth(0);clear.setMinimumWidth(0);clear.setPadding(dp(6),0,dp(6),0);clear.setOnClickListener(v->test.setText(""));line.addView(clear,new LinearLayout.LayoutParams(dp(64),dp(44)));
  fixed.addView(line);
  tabBar=new LinearLayout(this);String[] names={"자판 조절","교정","부가기능","개인 사전"};
  for(int i=0;i<names.length;i++){final int index=i;Button b=new Button(this);b.setAllCaps(false);b.setText(names[i]);b.setTextSize(12);b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(0);b.setMinimumHeight(0);b.setPadding(0,0,0,0);b.setOnClickListener(v->showTab(index));tabBar.addView(b,new LinearLayout.LayoutParams(0,dp(40),1));tabButtons[i]=b;}
  fixed.addView(tabBar);frame.addView(fixed);
  scroll=new ScrollView(this);scroll.setFillViewport(true);frame.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  setContentView(frame);frame.requestFocus();showTab(tab);
 }
 void showTab(int index){
  if(preview!=null){preview.calibration=null;preview.calibrationTarget=null;}
  tab=index;for(int i=0;i<tabButtons.length;i++){tabButtons[i].setBackgroundTintList(android.content.res.ColorStateList.valueOf(i==tab?0xff324c50:0xffe0e7e5));tabButtons[i].setTextColor(i==tab?Color.WHITE:0xff203438);}
  root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(12),dp(3),dp(12),dp(12));
  scroll.removeAllViews();scroll.addView(root);scroll.scrollTo(0,0);
  // Keep a preview object for existing controls, attach only on the layout page.
  preview=new Keys(this,k->{ });preview.setFocusable(false);preview.setFocusableInTouchMode(false);
  if(tab==0)layoutPage();else if(tab==1)correctionPage();else if(tab==2)extrasPage();else dataPage();
 }
 void layoutPage(){
  label("현재 화면별 설정: "+profile,13);
  slider("자판 높이 (상단 기능바 제외)","height",180,360,getResources().getConfiguration().orientation==2?250:280);
  slider("첫 글자줄 양쪽 여백 (%)","edge_inset",0,5,2);
  slider("ㅁ·ㅣ 줄 추가 들여쓰기 (%)","home_inset",0,8,5);
  slider("터치 허용 범위 (dp)","tolerance",0,28,12);
  slider("같은 키 중복 방지 (ms, 0=사용 안 함)","debounce",0,90,0);
  label("키별 크기 및 터치 중심",17);
  Spinner targets=new Spinner(this);String[] names=Keys.TARGETS.clone();for(int i=0;i<names.length;i++)if(names[i].equals("SPACE"))names[i]="스페이스바";
  targets.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,names));selectedTarget=Math.max(0,Math.min(selectedTarget,names.length-1));targets.setSelection(selectedTarget);root.addView(targets);
  keyControls=new LinearLayout(this);keyControls.setOrientation(1);root.addView(keyControls);showTarget(selectedTarget);
  targets.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> p){}public void onItemSelected(android.widget.AdapterView<?> p,View v,int pos,long id){selectedTarget=pos;showTarget(pos);}});
  toggle("누르는 순간 입력 (끄면 손을 뗄 때)","input_on_down",1);
  toggle("보조 특수문자 표시","secondary_labels",1);
  toggle("길게 눌러 특수문자 입력 (선택 시 글쇠 입력 판정 변경)","long_symbols",1);
  slider("길게 누르기 시간 (ms)","long_ms",250,800,420);
  label("터치 위치 측정",17);
  calibrationLabel=new TextView(this);calibrationLabel.setText("측정 전 · 안내된 키를 5회씩 누르세요");calibrationLabel.setTextColor(0xff203438);root.addView(calibrationLabel);
  button("자판 미리보기 열기 / 닫기",()->{if(preview.getVisibility()==View.VISIBLE){previewOpen=false;stopCalibration();preview.setVisibility(View.GONE);}else{previewOpen=true;revealPreview();}});
  button("터치 위치 측정 시작 / 다시 시작",()->{revealPreview();calibrationIndex=0;samples=0;sumX=0;sumY=0;nextTarget();});
  button("측정 중지",()->stopCalibration());
  root.addView(preview,new LinearLayout.LayoutParams(-1,-2));preview.setVisibility(previewOpen?View.VISIBLE:View.GONE);
  button("현재 화면 설정 초기화",()->new AlertDialog.Builder(this).setTitle("현재 화면 설정 초기화").setMessage("이 화면 방향의 자판 설정을 초기화합니다. 개인 사전은 유지됩니다.").setPositiveButton("초기화",(d,w)->{android.content.SharedPreferences.Editor e=p.edit();for(String k:p.getAll().keySet())if(k.startsWith(profile))e.remove(k);e.apply();showTab(0);}).setNegativeButton("취소",null).show());
 }
 void showTarget(int index){
  LinearLayout savedRoot=root;root=keyControls;root.removeAllViews();String s=Keys.TARGETS[index];String name=s.equals("SPACE")?"스페이스바":s;
  slider(name+" 키 너비 (%)","w_"+s,75,150,100);slider(name+" 터치 가중치 (%)","hit_"+s,80,125,100);slider(name+" 터치 중심 좌우 (%)","dx_"+s,-30,30,0);slider(name+" 터치 중심 상하 (%)","dy_"+s,-30,30,0);root=savedRoot;
 }
 void stopCalibration(){preview.calibrationTarget=null;preview.calibration=null;preview.invalidate();if(calibrationLabel!=null)calibrationLabel.setText("측정 중지");}
 void revealPreview(){
  ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(test.getWindowToken(),0);
  previewOpen=true;preview.setVisibility(View.VISIBLE);preview.reload();
  preview.post(()->{if(tab==0){scroll.smoothScrollTo(0,Math.max(0,preview.getTop()-dp(100)));}});
 }
 void correctionPage(){
 label("개인 교정 엔진",20);
 toggle("추천 단어바","candidate_bar",1);
 toggle("개인 오타 교정 후보","typo",1);
 toggle("띄어쓰기 교정 후보","spacing",1);
 toggle("단어 및 문장 추천","recommend",1);
 toggle("기본 단어 사전 및 띄어쓰기 규칙","general_dictionary",1);
 toggle("교정 선택 학습","learning",1);
 toggle("직접 지우고 다시 쓴 오타 학습 (반복 시 후보 등록)","passive_learning",0);
 toggle("온디바이스 통계 추천·띄어쓰기","statistical",1);
 toggle("오프라인 신경망 띄어쓰기","neural",1);
 toggle("고신뢰 신경망 자동 띄어쓰기 (스페이스 입력 시)","neural_auto",0);
 label("신경망 모델: 한국어 CNN · 인터넷 불필요",14);
 toggle("사용 단어 및 앞뒤 조합 학습","statistical_learning",1);
 label("학습 단어: "+new HybridEngine(this).count()+"개",14);
 button("통계 학습 초기화",()->new AlertDialog.Builder(this).setTitle("통계 학습 초기화").setMessage("개인 교정 사전은 유지합니다.").setPositiveButton("초기화",(d,w)->{p.edit().remove("hybrid_stats").apply();render();}).setNegativeButton("취소",null).show());
 toggle("두 번 이상 확인한 오타 자동 교정 (스페이스 입력 시)","auto_confirmed",0);
 }
 void extrasPage(){
 label("키보드 및 부가기능 · R11-T1",18);
 button("키보드 활성화",()->startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
 button("기본 키보드 선택",()->((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker());
 Switch theme=new Switch(this);theme.setText("밝은 키보드");theme.setChecked(p.getBoolean("light",false));theme.setOnCheckedChangeListener((v,on)->{p.edit().putBoolean("light",on).apply();preview.reload();});root.addView(theme);
 label("RGB 조명",20);
 choice("조명 효과","rgb_mode",new String[]{"끄기","RGB 웨이브","터치 리플","타건 잔광","숨쉬기","단색 네온"},0);
 slider("조명 밝기 (%)","rgb_brightness",0,100,65);
 slider("조명 속도 (%)","rgb_speed",25,150,50);
 slider("기본 색상 (색상환)","rgb_hue",0,359,195);
 toggle("키 입력 진동","vibration",1);
 slider("진동 강도","vib_amp",1,255,255);
 slider("진동 길이 (ms)","vib_ms",5,150,65);
 toggle("시스템 키보드 진동 사용 (끄면 직접 진동)","system_haptic",0);
 button("진동 테스트",()->preview.vibrateKey());
 toggle("키 입력 효과음","sound",0);
 toggle("오프라인 한영·영한 사전","translation",1);
 label("단어 입력 후 한↔EN 버튼을 누르면 바로 변환됩니다. 긴 용어는 선택 후 실행하세요. 되돌리기 버튼으로 복원할 수 있습니다.",14);
 toggle("외부 AI 정밀 교정 (명시적 전송만)","cloud",0);
 button("외부 AI HTTPS 서버 설정",()->{EditText e=new EditText(this);e.setSingleLine(true);e.setText(p.getString("cloud_endpoint",""));e.setHint("https://서버/ correct".replace(" ",""));new AlertDialog.Builder(this).setTitle("외부 AI 서버").setMessage("사용자가 운영하는 HTTPS 교정 서버 주소를 입력하세요. API 키는 서버에만 저장합니다.").setView(e).setPositiveButton("저장",(d,w)->{String s=e.getText().toString().trim();if(s.isEmpty()||s.startsWith("https://"))p.edit().putString("cloud_endpoint",s).apply();else Toast.makeText(this,"HTTPS 주소만 지원합니다.",0).show();}).setNegativeButton("취소",null).show();});
 }
 void dataPage(){
 toggle("이메일·단축 문구 자동 추천","snippet_suggest",1);
 label("개인 사전: "+CorrectionEngine.array(engine.data(),"corrections").length()+"개 · 단축 문구: "+CorrectionEngine.array(engine.data(),"snippets").length()+"개",15);
 button("개인 사전 JSON 가져오기",()->openJson());
 button("개인 사전 및 설정 백업 내보내기",()->exportJson());
 button("개인 교정 규칙 추가",()->editRule());
 button("개인 교정 규칙 삭제",()->removeEntry("corrections","교정 규칙 삭제"));
 button("개인 단축 문구 추가",()->editSnippet());
 button("개인 단축 문구 삭제",()->removeEntry("snippets","단축 문구 삭제"));
 button("학습·개인 사전 초기화",()->new AlertDialog.Builder(this).setTitle("개인 사전 초기화").setMessage("개인 교정 규칙, 추천 단어와 단축 문구를 삭제합니다. 키보드 설정은 유지됩니다.").setPositiveButton("삭제",(d,w)->{engine.save(new JSONObject());p.edit().remove("hybrid_stats").apply();render();}).setNegativeButton("취소",null).show());
 }
 void openJson(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,501);}
 void exportJson(){Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("application/json");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_TITLE,"KANE_KEYBOARD_BACKUP.json");startActivityForResult(i,502);}
 @Override protected void onActivityResult(int req,int result,Intent data){
  super.onActivityResult(req,result,data);if(result!=RESULT_OK||data==null||data.getData()==null)return;
  try{if(req==501){ByteArrayOutputStream b=new ByteArrayOutputStream();try(InputStream in=getContentResolver().openInputStream(data.getData())){if(in==null)throw new IOException();byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1){if(b.size()+n>4000000)throw new IOException("파일이 너무 큽니다");b.write(buf,0,n);}}JSONObject j=new JSONObject(b.toString("UTF-8"));if(!j.has("corrections")&&!j.has("dictionary")&&!j.has("word_suggestions")&&!j.has("phrase_suggestions")&&!j.has("ambiguous_candidates")&&!j.has("snippets"))throw new JSONException("지원하지 않는 사전 형식");int count=engine.importJson(j);if(j.has("settings"))engine.restoreSettings(j);Toast.makeText(this,"가져오기 완료: 교정 규칙 "+count+"개",Toast.LENGTH_LONG).show();render();}
  else if(req==502){try(OutputStream out=getContentResolver().openOutputStream(data.getData())){if(out==null)throw new IOException();out.write(engine.backup().toString(2).getBytes(StandardCharsets.UTF_8));}Toast.makeText(this,"백업 완료",Toast.LENGTH_SHORT).show();}}
  catch(Exception e){Toast.makeText(this,"파일 처리 실패: "+e.getMessage(),Toast.LENGTH_LONG).show();}
 }
 void editRule(){LinearLayout fields=new LinearLayout(this);fields.setOrientation(1);EditText a=new EditText(this),b=new EditText(this);a.setHint("오타 (2글자 이상)");b.setHint("교정할 표현");fields.addView(a);fields.addView(b);new AlertDialog.Builder(this).setTitle("개인 교정 규칙").setView(fields).setPositiveButton("추가",(d,w)->{try{engine.addRule(a.getText().toString(),b.getText().toString());render();}catch(Exception e){Toast.makeText(this,"추가 실패",0).show();}}).setNegativeButton("취소",null).show();}
 void editSnippet(){EditText a=new EditText(this);a.setHint("개인 메일 또는 자주 쓰는 문구");new AlertDialog.Builder(this).setTitle("단축 문구").setView(a).setPositiveButton("추가",(d,w)->{try{engine.addSnippet(a.getText().toString());render();}catch(Exception e){Toast.makeText(this,"추가 실패",0).show();}}).setNegativeButton("취소",null).show();}
 void removeEntry(String key,String title){JSONArray a=CorrectionEngine.array(engine.data(),key);if(a.length()==0){Toast.makeText(this,"저장된 항목 없음",0).show();return;}String[] labels=new String[a.length()];for(int i=0;i<labels.length;i++){JSONObject x=a.optJSONObject(i);labels[i]=x==null?a.optString(i):x.optString("from")+" → "+x.optString("to")+" ("+x.optInt("accepted")+")";}new AlertDialog.Builder(this).setTitle(title).setItems(labels,(d,i)->new AlertDialog.Builder(this).setMessage(labels[i]+" 삭제?").setPositiveButton("삭제",(q,w)->{try{engine.remove(key,i);render();}catch(Exception ignored){}}).setNegativeButton("취소",null).show()).show();}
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

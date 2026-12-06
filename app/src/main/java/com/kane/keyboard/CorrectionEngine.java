package com.kane.keyboard;
import android.content.Context;
import android.content.SharedPreferences;
import org.json.*;
import java.util.*;

final class CorrectionEngine {
 static final class Candidate {
  final String from,to,kind; final boolean automatic;
  Candidate(String a,String b,String c,boolean d){from=a;to=b;kind=c;automatic=d;}
 }
 final SharedPreferences p;
 CorrectionEngine(Context c){p=c.getSharedPreferences("kane",0);}
 JSONObject data(){try{return new JSONObject(p.getString("private_dictionary","{}"));}catch(Exception e){return new JSONObject();}}
 void save(JSONObject d){p.edit().putString("private_dictionary",d.toString()).apply();}
 static JSONArray array(JSONObject d,String key){JSONArray a=d.optJSONArray(key);return a==null?new JSONArray():a;}
 static String clean(String s){return s==null?"":s.trim();}
 static boolean safe(String s){return !s.isEmpty()&&s.length()<=180&&!s.contains("\n")&&!s.contains("\r");}
 static boolean letter(char c){return Character.isLetterOrDigit(c)||c=='_'||c=='@';}
 static boolean suffix(String text,String from){if(from.isEmpty()||!text.endsWith(from))return false;int i=text.length()-from.length();return i==0||!letter(text.charAt(i-1));}
 static boolean protectedText(String s){return s.contains("@")||s.contains("://")||s.contains("www.")||s.matches(".*[0-9].*")||s.matches("[ㅋㅎㅠㅜ]+");}
 static String token(String s){int i=s.length();while(i>0&&letter(s.charAt(i-1)))i--;return s.substring(i);}
 static String category(String a,String b){return a.replace(" ","").equals(b.replace(" ",""))?"spacing":"typo";}
 static final String[] COMMON={"안녕하세요","감사합니다","확인했습니다","알겠습니다","수정","설정","기능","키보드","오타","입력","자동","개인","학습","추천","문장","단어","다시","일단","지금","오늘","내일","이미지","개발","디자인","파일","작업","테스트","보정","검토","자료","보고서","업데이트","가능","완료","필요","내용","시간","문제","사용","확인","해주세요","해줘","할게요","할까요","만들어","수정해","정리해","검토해","보자","다시","한번","조금","먼저","이것","그것","이렇게","그래서"};
 static final String[][] SPACING={{"할수있어","할 수 있어"},{"할수있다","할 수 있다"},{"할수있을까","할 수 있을까"},{"알수있어","알 수 있어"},{"그럴수있어","그럴 수 있어"},{"할수없어","할 수 없어"},{"할수없다","할 수 없다"},{"한번더","한 번 더"},{"다시한번","다시 한 번"},{"다시해줘","다시 해 줘"},{"정리해줘","정리해 줘"},{"수정해줘","수정해 줘"},{"확인해줘","확인해 줘"},{"만들어줘","만들어 줘"},{"해볼까","해 볼까"},{"다시해보자","다시 해 보자"}};
 static final String[] PHRASES={"확인해 주세요","다시 확인해 주세요","다시 만들어 줘","일단 정리해 줘","수정해 줘","테스트해 보자","검토해 주세요","감사합니다"};
 void mergeEntry(JSONArray out,String from,String to,String kind,int accepted,boolean confirmed)throws JSONException{
  from=clean(from);to=clean(to);
  if(!safe(from)||!safe(to)||from.equals(to)||from.length()<2)return;
  for(int i=0;i<out.length();i++){JSONObject x=out.optJSONObject(i);if(x!=null&&from.equals(x.optString("from"))&&to.equals(x.optString("to"))){x.put("accepted",Math.max(x.optInt("accepted"),accepted));if(confirmed)x.put("confirmed",true);return;}}
  JSONObject x=new JSONObject();x.put("from",from);x.put("to",to);x.put("category",kind);x.put("accepted",accepted);x.put("confirmed",confirmed);out.put(x);
 }
 void mergeString(JSONArray a,String s){s=clean(s);if(!safe(s))return;for(int i=0;i<a.length();i++)if(s.equals(a.optString(i)))return;a.put(s);}
 synchronized int importJson(JSONObject src)throws JSONException{
  JSONObject d=data();JSONArray corrections=array(d,"corrections"),words=array(d,"word_suggestions"),phrases=array(d,"phrase_suggestions"),snips=array(d,"snippets");
  JSONObject incoming=src.optJSONObject("dictionary");if(incoming==null)incoming=src;
  JSONArray ca=array(incoming,"corrections");
  for(int i=0;i<Math.min(ca.length(),10000);i++){JSONObject x=ca.optJSONObject(i);if(x!=null){String a=x.optString("from"),b=x.optString("to");mergeEntry(corrections,a,b,category(a,b),x.optInt("accepted",0),x.optBoolean("confirmed",false));}}
  JSONArray ambiguous=array(incoming,"ambiguous_candidates");
  for(int i=0;i<Math.min(ambiguous.length(),10000);i++){JSONObject x=ambiguous.optJSONObject(i);if(x==null)continue;JSONArray a=array(x,"candidates");for(int j=0;j<Math.min(a.length(),10);j++){String from=x.optString("from"),to=a.optString(j);mergeEntry(corrections,from,to,category(from,to),0,false);}}
  for(String key:new String[]{"word_suggestions","phrase_suggestions","snippets"}){
   JSONArray target=key.equals("word_suggestions")?words:key.equals("phrase_suggestions")?phrases:snips, in=array(incoming,key);
   for(int i=0;i<Math.min(in.length(),10000);i++){Object x=in.opt(i);mergeString(target,x instanceof JSONObject?((JSONObject)x).optString("text"):in.optString(i));}
  }
  d.put("corrections",corrections);d.put("word_suggestions",words);d.put("phrase_suggestions",phrases);d.put("snippets",snips);save(d);return corrections.length();
 }
 synchronized void addRule(String a,String b)throws JSONException{JSONObject d=data();JSONArray x=array(d,"corrections");mergeEntry(x,a,b,category(a,b),0,false);d.put("corrections",x);save(d);}
 synchronized void addSnippet(String s)throws JSONException{JSONObject d=data();JSONArray a=array(d,"snippets");mergeString(a,s);d.put("snippets",a);save(d);}
 synchronized void remove(String key,int i)throws JSONException{JSONObject d=data();JSONArray a=array(d,key);a.remove(i);d.put(key,a);save(d);}
 synchronized void accepted(Candidate c){
  if(c.from.isEmpty()||c.kind.equals("snippet")||c.kind.equals("word")||c.kind.equals("phrase"))return;
  try{JSONObject d=data();JSONArray a=array(d,"corrections");mergeEntry(a,c.from,c.to,category(c.from,c.to),0,false);
   for(int i=0;i<a.length();i++){JSONObject x=a.optJSONObject(i);if(x!=null&&c.from.equals(x.optString("from"))&&c.to.equals(x.optString("to"))){int n=x.optInt("accepted")+1;x.put("accepted",n);x.put("confirmed",n>=2);break;}}
   d.put("corrections",a);save(d);
  }catch(Exception ignored){}
 }
 synchronized void rejected(Candidate c){try{JSONObject d=data();JSONArray a=array(d,"corrections");for(int i=0;i<a.length();i++){JSONObject x=a.optJSONObject(i);if(x!=null&&c.from.equals(x.optString("from"))&&c.to.equals(x.optString("to"))){x.put("accepted",0);x.put("confirmed",false);}}d.put("corrections",a);save(d);}catch(Exception ignored){}}
 void add(List<Candidate> out,Candidate c){for(Candidate x:out)if(x.to.equals(c.to))return;out.add(c);}
 List<Candidate> suggestions(String text,boolean typo,boolean spacing,boolean recommend,boolean general){
  ArrayList<Candidate> out=new ArrayList<>();if(text.isEmpty())return out;
  JSONObject d=data();JSONArray a=array(d,"corrections");
  for(int i=0;i<a.length();i++){JSONObject x=a.optJSONObject(i);if(x==null)continue;String from=x.optString("from"),to=x.optString("to"),kind=category(from,to);if(!safe(from)||!safe(to)||!(kind.equals("spacing")?spacing:typo)||!suffix(text,from)||protectedText(from))continue;add(out,new Candidate(from,to,kind,x.optBoolean("confirmed")&&x.optInt("accepted")>=2));}
  if(spacing&&general)for(String[] pair:SPACING)if(suffix(text,pair[0]))add(out,new Candidate(pair[0],pair[1],"spacing",false));
  out.sort((x,y)->{int c=Boolean.compare(y.automatic,x.automatic);return c!=0?c:Integer.compare(y.from.length(),x.from.length());});
  String word=token(text);
  if(recommend&&word.length()>=2&&!protectedText(word)){
   for(String key:new String[]{"phrase_suggestions","word_suggestions"}){
    JSONArray arr=array(d,key);for(int i=0;i<arr.length()&&out.size()<3;i++){String s=arr.optString(i);if(s.startsWith(word)&&!s.equals(word))add(out,new Candidate(word,s,key.startsWith("phrase")?"phrase":"word",false));}
   }
   if(general){for(String s:PHRASES)if(out.size()<3&&s.startsWith(word)&&!s.equals(word))add(out,new Candidate(word,s,"phrase",false));for(String s:COMMON)if(out.size()<3&&s.startsWith(word)&&!s.equals(word))add(out,new Candidate(word,s,"word",false));}
  }
  return out.subList(0,Math.min(3,out.size()));
 }
 static boolean snippetChar(char c){return Character.isLetterOrDigit(c)||"@._+-".indexOf(c)>=0;}
 static String snippetToken(String text){int i=text.length();while(i>0&&snippetChar(text.charAt(i-1)))i--;return text.substring(i);}
 List<Candidate> snippetSuggestions(String text,boolean emailOnly){
  ArrayList<Candidate> out=new ArrayList<>();String prefix=snippetToken(text);if(prefix.length()<2)return out;
  JSONArray a=array(data(),"snippets");for(int i=0;i<a.length();i++){String s=a.optString(i);boolean email=s.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+");if(emailOnly&&!email)continue;
   if(s.length()>prefix.length()&&s.regionMatches(true,0,prefix,0,prefix.length()))add(out,new Candidate(prefix,s,"snippet",false));
   if(out.size()>=3)break;
  }return out;
 }
 List<Candidate> snippets(){ArrayList<Candidate> out=new ArrayList<>();JSONArray a=array(data(),"snippets");for(int i=0;i<a.length();i++)out.add(new Candidate("",a.optString(i),"snippet",false));return out;}
 JSONObject backup()throws JSONException{JSONObject b=new JSONObject(),settings=new JSONObject();b.put("schema","kane.keyboard.backup.v1");b.put("dictionary",data());for(Map.Entry<String,?> e:p.getAll().entrySet()){Object v=e.getValue();if(!e.getKey().equals("private_dictionary")&&(v instanceof Integer||v instanceof Boolean||v instanceof String))settings.put(e.getKey(),v);}b.put("settings",settings);return b;}
 void restoreSettings(JSONObject b){JSONObject a=b.optJSONObject("settings");if(a==null)return;SharedPreferences.Editor e=p.edit();Iterator<String> it=a.keys();while(it.hasNext()){String k=it.next();if(k.equals("private_dictionary"))continue;Object v=a.opt(k);if(v instanceof Boolean)e.putBoolean(k,(Boolean)v);else if(v instanceof Integer)e.putInt(k,(Integer)v);else if(v instanceof String)e.putString(k,(String)v);}e.apply();}
}

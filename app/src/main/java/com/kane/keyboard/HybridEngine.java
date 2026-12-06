package com.kane.keyboard;
import android.content.Context;
import android.content.SharedPreferences;
import org.json.*;
import java.util.*;

final class HybridEngine {
 final SharedPreferences p;
 HybridEngine(Context c){p=c.getSharedPreferences("kane",0);}
 static boolean word(String s){return s!=null&&s.matches("[가-힣]{2,16}");}
 JSONObject read(){try{return new JSONObject(p.getString("hybrid_stats","{}"));}catch(Exception e){return new JSONObject();}}
 JSONObject section(JSONObject d,String k){JSONObject x=d.optJSONObject(k);return x==null?new JSONObject():x;}
 void bump(JSONObject j,String k,int limit)throws JSONException{
  if(!j.has(k)&&j.length()>=limit){String least=null;int low=Integer.MAX_VALUE;Iterator<String> it=j.keys();while(it.hasNext()){String x=it.next();int n=j.optInt(x);if(n<low){least=x;low=n;}}if(least!=null)j.remove(least);}
  j.put(k,Math.min(10000,j.optInt(k)+1));
 }
 synchronized void observe(String text){
  if(text==null||text.length()>180||text.matches("(?s).*[@:/0-9].*"))return;
  String[] w=text.trim().split("\\s+");if(w.length==0)return;String last=w[w.length-1];if(!word(last))return;
  try{JSONObject d=read(),u=section(d,"words"),b=section(d,"pairs");bump(u,last,1200);
   if(w.length>1&&word(w[w.length-2]))bump(b,w[w.length-2]+" "+last,1800);
   d.put("words",u);d.put("pairs",b);p.edit().putString("hybrid_stats",d.toString()).apply();
  }catch(Exception ignored){}
 }
 String previous(String text,String token){int end=text.length()-token.length();if(end<=0)return "";String before=text.substring(0,end).trim();int i=before.lastIndexOf(' ');return before.substring(i+1);}
 List<CorrectionEngine.Candidate> suggest(String text,boolean spacing,boolean recommend){
  ArrayList<CorrectionEngine.Candidate> out=new ArrayList<>();String token=CorrectionEngine.token(text);if(!word(token))return out;
  JSONObject d=read(),u=section(d,"words"),b=section(d,"pairs");String prev=previous(text,token);
  if(spacing){String split=segment(token,u,b);if(!split.equals(token))out.add(new CorrectionEngine.Candidate(token,split,"spacing",false));}
  if(recommend){ArrayList<String> found=new ArrayList<>();Iterator<String> it=u.keys();while(it.hasNext()){String s=it.next();if(word(s)&&s.startsWith(token)&&!s.equals(token)&&u.optInt(s)>=2)found.add(s);}
   found.sort((x,y)->Integer.compare(u.optInt(y)+3*b.optInt(prev+" "+y),u.optInt(x)+3*b.optInt(prev+" "+x)));
   for(String s:found){out.add(new CorrectionEngine.Candidate(token,s,"word",false));if(out.size()>=3)break;}}
  return out;
 }
 static final Set<String> BASE=new HashSet<>(Arrays.asList(CorrectionEngine.COMMON));
 static double score(String s,JSONObject u){int n=u.optInt(s);return BASE.contains(s)||n>=2?Math.log(2+Math.max(n,BASE.contains(s)?4:0)):Double.NEGATIVE_INFINITY;}
 String segment(String s,JSONObject u,JSONObject b){
  if(s.length()<4||s.length()>16||score(s,u)>0)return s;
  // Viterbi-style segmentation with a bounded beam of previous-word states.
  @SuppressWarnings("unchecked") Map<String,State>[] dp=new Map[s.length()+1];for(int i=0;i<dp.length;i++)dp[i]=new HashMap<>();dp[0].put("",new State("",0,0));
  for(int i=0;i<s.length();i++)for(Map.Entry<String,State> old:dp[i].entrySet())for(int j=i+2;j<=Math.min(s.length(),i+16);j++){
   String w=s.substring(i,j);double v=score(w,u);if(Double.isInfinite(v))continue;
   State q=old.getValue();double value=q.value+v-1.5+0.8*Math.log(1+b.optInt(old.getKey()+" "+w));State prev=dp[j].get(w);
   if(prev==null||value>prev.value)dp[j].put(w,new State(q.text.isEmpty()?w:q.text+" "+w,value,q.count+1));
  }
  State best=null;for(State q:dp[s.length()].values())if(q.count>1&&(best==null||q.value>best.value))best=q;
  return best!=null&&best.value>0.3?best.text:s;
 }
 static final class State{final String text;final double value;final int count;State(String t,double v,int n){text=t;value=v;count=n;}}
 String local(String text,boolean spacing,boolean typo,CorrectionEngine engine){
  if(text==null||text.isEmpty())return "";JSONObject d=read(),u=section(d,"words"),b=section(d,"pairs");
  java.util.regex.Matcher matcher=java.util.regex.Pattern.compile("[가-힣ㄱ-ㅎㅏ-ㅣ]+").matcher(text);StringBuffer out=new StringBuffer();
  while(matcher.find()){String w=matcher.group(),v=w;int a=matcher.start(),z=matcher.end();boolean guarded=(a>0&&CorrectionEngine.letter(text.charAt(a-1)))||(z<text.length()&&CorrectionEngine.letter(text.charAt(z)));
   if(!guarded){for(CorrectionEngine.Candidate c:engine.suggestions(w,typo,spacing,false,true)){if(c.from.equals(w)&&(c.kind.equals("spacing")||c.automatic)){v=c.to;break;}}
    if(spacing&&v.equals(w)&&word(w))v=segment(w,u,b);}
   matcher.appendReplacement(out,java.util.regex.Matcher.quoteReplacement(v));}
  matcher.appendTail(out);return out.toString();
 }
 int count(){return section(read(),"words").length();}
}

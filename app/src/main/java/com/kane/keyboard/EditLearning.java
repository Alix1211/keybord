package com.kane.keyboard;
import android.content.*;
import org.json.*;
final class EditLearning {
 final SharedPreferences p;
 EditLearning(Context c){p=c.getSharedPreferences("kane",0);}
 static boolean word(String s){return s!=null&&s.matches("[가-힣ㄱ-ㅎㅏ-ㅣ]{2,16}");}
 static int distance(String a,String b){int[] prev=new int[b.length()+1];for(int j=0;j<prev.length;j++)prev[j]=j;for(int i=1;i<=a.length();i++){int[] now=new int[prev.length];now[0]=i;for(int j=1;j<now.length;j++)now[j]=Math.min(Math.min(now[j-1]+1,prev[j]+1),prev[j-1]+(a.charAt(i-1)==b.charAt(j-1)?0:1));prev=now;}return prev[b.length()];}
 synchronized void observe(String a,String b,CorrectionEngine engine){
  if(!word(a)||!word(b)||a.equals(b)||distance(a,b)>2)return;
  try{JSONObject d=engine.data(),v=d.optJSONObject("observed_edits");if(v==null)v=new JSONObject();String k=a+"→"+b;if(!v.has(k)&&v.length()>=500){java.util.Iterator<String> i=v.keys();if(i.hasNext())v.remove(i.next());}
   int n=Math.min(10,v.optInt(k)+1);v.put(k,n);d.put("observed_edits",v);engine.save(d);
   if(n>=2){JSONObject current=engine.data();JSONArray rules=CorrectionEngine.array(current,"corrections");engine.mergeEntry(rules,a,b,CorrectionEngine.category(a,b),0,false);current.put("corrections",rules);engine.save(current);}
  }catch(Exception ignored){}
 }
}

package com.kane.keyboard;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.io.*;
import java.util.*;
final class Bilingual {
 final Context context; SQLiteDatabase db;
 Bilingual(Context c){context=c;}
 synchronized SQLiteDatabase open()throws IOException{
  if(db!=null&&db.isOpen())return db;
  File f=new File(context.getFilesDir(),"bilingual-r09.db");
  if(!f.exists()){File tmp=new File(f.getPath()+".tmp");try(InputStream in=context.getAssets().open("dictionary/words.db");OutputStream out=new FileOutputStream(tmp)){byte[] buf=new byte[32768];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);}if(!tmp.renameTo(f))throw new IOException("dictionary copy");}
  db=SQLiteDatabase.openDatabase(f.getPath(),null,SQLiteDatabase.OPEN_READONLY);return db;
 }
 synchronized List<String> lookup(String word)throws Exception{
  boolean korean=word.matches("[가-힣 ]+");String query=korean?"select en from words where replace(ko,' ','')=? order by rank,case when ko=? then 0 else 1 end,en limit 1":"select ko from words where en=? collate nocase order by rank,length(ko),ko limit 1";
  LinkedHashSet<String> values=new LinkedHashSet<>();
  try(Cursor c=open().rawQuery(query,korean?new String[]{word.replace(" ",""),word}:new String[]{word})){while(c.moveToNext())values.add(c.getString(0));}
  return new ArrayList<>(values);
 }
 synchronized void close(){if(db!=null){db.close();db=null;}}
 static String tail(String s){int i=s.length();while(i>0){char c=s.charAt(i-1);if(!Character.isLetter(c)&&c!='-'&&c!='\'')break;i--;}return s.substring(i);}
}

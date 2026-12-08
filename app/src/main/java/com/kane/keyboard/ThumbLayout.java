package com.kane.keyboard;
import android.content.Context;
import android.graphics.Path;
import java.io.*;
import java.util.*;
import java.util.regex.*;
import org.json.*;
/** Exact SVG polygon coordinates and label positions from approved R12M. */
final class ThumbLayout {
 private static ThumbLayout cached;
 static synchronized ThumbLayout get(Context context){if(cached==null)cached=new ThumbLayout(context.getApplicationContext());return cached;}
 private static final Pattern COORD=Pattern.compile("(-?\\d+(?:\\.\\d+)?),(-?\\d+(?:\\.\\d+)?)");
 static final class Shape {
  final int row,index; final float x,y; final Path path;
  Shape(JSONObject o)throws JSONException {
   String[] id=o.getString("id").split("-");row=Integer.parseInt(id[0]);index=Integer.parseInt(id[1]);
   x=(float)o.getDouble("x");y=(float)o.getDouble("y")-238f;
   path=new Path();Matcher m=COORD.matcher(o.getString("path"));
   boolean first=true;while(m.find()){float px=Float.parseFloat(m.group(1)),py=Float.parseFloat(m.group(2))-238f;if(first){path.moveTo(px,py);first=false;}else path.lineTo(px,py);}path.close();
  }
 }
 final ArrayList<Shape> shapes=new ArrayList<>();
 ThumbLayout(Context c){
  try(InputStream in=c.getAssets().open("thumb_r13.json");ByteArrayOutputStream out=new ByteArrayOutputStream()){
   byte[] bytes=new byte[8192];int n;while((n=in.read(bytes))!=-1)out.write(bytes,0,n);
   JSONArray data=new JSONArray(out.toString("UTF-8"));for(int i=0;i<data.length();i++)shapes.add(new Shape(data.getJSONObject(i)));
   if(shapes.size()!=46)throw new IOException("R13 geometry count");
  }catch(Exception e){throw new IllegalStateException("Cannot load packaged R13 geometry",e);}
 }
}

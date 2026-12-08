package com.kane.keyboard;
import android.content.Context;
import android.graphics.*;
import java.io.*;
import java.util.*;
import org.json.*;
/** Pre-rendered fan caps and exact per-pixel hit map, generated from the R13 geometry at build time. */
final class ThumbLayout {
 static final int W=750,H=642;
 private static ThumbLayout cached;
 static synchronized ThumbLayout get(Context context){if(cached==null)cached=new ThumbLayout(context.getApplicationContext());return cached;}
 static final class Shape {
  final int row,index;final float x,y;final Path path=new Path();final RectF bounds=new RectF();
  Shape(JSONObject o)throws JSONException {
   String[] id=o.getString("id").split("-");row=Integer.parseInt(id[0]);index=Integer.parseInt(id[1]);
   x=(float)o.getDouble("x");y=(float)o.getDouble("y");
   JSONArray points=o.getJSONArray("points");
   for(int i=0;i<points.length();i++){JSONArray p=points.getJSONArray(i);float px=(float)p.getDouble(0),py=(float)p.getDouble(1);if(i==0)path.moveTo(px,py);else path.lineTo(px,py);}path.close();path.computeBounds(bounds,true);
  }
 }
 final ArrayList<Shape> shapes=new ArrayList<>();final Bitmap dark,light;final byte[] hits;final Path outline=new Path();
 ThumbLayout(Context c){
  try{
   JSONArray data=new JSONArray(new String(load(c,"fan_r132_shapes.json"),"UTF-8"));for(int i=0;i<data.length();i++)shapes.add(new Shape(data.getJSONObject(i)));
   hits=load(c,"fan_r132_hit.bin");if(hits.length!=W*H||shapes.size()!=46)throw new IOException("R13 geometry size");
   dark=bitmap(c,"fan_r132_dark.png");light=bitmap(c,"fan_r132_light.png");
   JSONArray bands=new JSONArray(new String(load(c,"fan_r132_outline.json"),"UTF-8"));for(int i=0;i<bands.length();i++){JSONArray a=bands.getJSONArray(i);outline.addRect((float)a.getDouble(0),(float)a.getDouble(1),(float)a.getDouble(2),(float)a.getDouble(3),Path.Direction.CW);}
  }catch(Exception e){throw new IllegalStateException("Cannot load R13 fan assets",e);}
 }
 static byte[] load(Context c,String name)throws IOException{try(InputStream in=c.getAssets().open(name);ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[32768];int n;while((n=in.read(b))!=-1)out.write(b,0,n);return out.toByteArray();}}
 static Bitmap bitmap(Context c,String name)throws IOException{try(InputStream in=c.getAssets().open(name)){BitmapFactory.Options o=new BitmapFactory.Options();o.inScaled=false;Bitmap b=BitmapFactory.decodeStream(in,null,o);if(b==null)throw new IOException(name);return b;}}
 int hit(float x,float y){int a=(int)Math.floor(x*2),b=(int)Math.floor(y*2);if(a<0||a>=W||b<0||b>=H)return -1;return (hits[b*W+a]&255)-1;}
}

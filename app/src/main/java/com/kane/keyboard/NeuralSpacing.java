package com.kane.keyboard;
import java.io.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

// Native Java inference of jeongukjae/korean-spacing-model (MIT), pinned upstream weights.
// Embedding -> nine SAME Conv1D/ReLU/channel-max branches -> dense/ReLU -> 3 logits.
final class NeuralSpacing {
 final HashMap<Integer,Integer> vocab=new HashMap<>();
 final float[] embedding,dense1,bias1,dense2,bias2;
 final float[][] conv=new float[9][],bias=new float[9][];
 static byte[] bytes(InputStream in)throws IOException{
  try(InputStream x=in;ByteArrayOutputStream b=new ByteArrayOutputStream()){byte[] tmp=new byte[8192];int n;while((n=x.read(tmp))!=-1)b.write(tmp,0,n);return b.toByteArray();}
 }
 static float[] read(ByteBuffer b,int n){float[] v=new float[n];for(int i=0;i<n;i++)v[i]=b.getFloat();return v;}
 NeuralSpacing(InputStream chars,InputStream weights)throws IOException{
  String s=new String(bytes(chars),StandardCharsets.UTF_8);int id=4;for(int i=0;i<s.length();){int cp=s.codePointAt(i);if(id<5000)vocab.put(cp,id);id++;i+=Character.charCount(cp);}
  ByteBuffer b=ByteBuffer.wrap(bytes(weights)).order(ByteOrder.LITTLE_ENDIAN);
  if(b.get()!='K'||b.get()!='N'||b.get()!='N'||b.get()!='1')throw new IOException("invalid model");
  embedding=read(b,5000*48);
  for(int i=0;i<9;i++){int f=i<3?8:16;conv[i]=read(b,(i+2)*48*f);bias[i]=read(b,f);}
  dense1=read(b,9*48);bias1=read(b,48);dense2=read(b,48*3);bias2=read(b,3);
  if(b.hasRemaining())throw new IOException("unexpected weights");
 }
 float[][] logits(int[] ids){
  int n=ids.length;float[][] out=new float[n][3];
  float[] feature=new float[9],hidden=new float[48],acc=new float[16];
  for(int t=0;t<n;t++){
   for(int b=0;b<9;b++){
    int k=b+2,f=b<3?8:16,pad=(k-1)/2;
    System.arraycopy(bias[b],0,acc,0,f);
    float[] w=conv[b];
    for(int q=0;q<k;q++){int pos=t+q-pad;if(pos<0||pos>=n)continue;int e=ids[pos]*48,off=q*48*f;
     for(int j=0;j<48;j++){float x=embedding[e+j];int o=off+j*f;for(int z=0;z<f;z++)acc[z]+=x*w[o+z];}}
    float max=0;for(int z=0;z<f;z++)max=Math.max(max,acc[z]);feature[b]=max;
   }
   for(int j=0;j<48;j++){float x=bias1[j];for(int k=0;k<9;k++)x+=feature[k]*dense1[k*48+j];hidden[j]=Math.max(0,x);}
   for(int j=0;j<3;j++){float x=bias2[j];for(int k=0;k<48;k++)x+=hidden[k]*dense2[k*3+j];out[t][j]=x;}
  }return out;
 }
 static boolean ko(int cp){return cp>=0xac00&&cp<=0xd7a3;}
 String correct(String input,float margin){
  if(input==null||input.length()<3||input.length()>180)return input;
  // Preserve punctuation, Latin, digits, emoji, standalone jamo and whitespace next to them.
  // Never edit mixed tokens or URLs; only contiguous Korean/space runs are eligible.
  if(input.matches("(?s).*(@|://|www\\.).*"))return input;
  int[] cp=input.codePoints().toArray(), ids=new int[cp.length+2];ids[0]=1;ids[ids.length-1]=2;
  for(int i=0;i<cp.length;i++)ids[i+1]=vocab.getOrDefault(cp[i],3);
  float[][] p=logits(ids);StringBuilder o=new StringBuilder();
  for(int i=0;i<cp.length;i++){
   int c=cp[i],prev=i>0?cp[i-1]:-1,next=i+1<cp.length?cp[i+1]:-1;float[] q=p[i+1];
   if(c==' '&&ko(prev)&&ko(next)&&q[2]>Math.max(q[0],q[1])+margin)continue;
   o.appendCodePoint(c);
   if(ko(c)&&ko(next)&&q[1]>Math.max(q[0],q[2])+margin)o.append(' ');
  }
  return o.toString();
 }
 public static void main(String[] args)throws Exception{
  NeuralSpacing n=new NeuralSpacing(new FileInputStream(args[0]),new FileInputStream(args[1]));
  String[] cases={"오늘은날씨가좋습니다","아버지가방에들어가신다","일단이미지만들고다시검토해보자..ㅋㅋㅋ","한글 ABC 123 😄","감사합니다!","test@example.com"};
  boolean changed=false;
  for(String s:cases){String o=n.correct(s,0.4f);if(!s.replace(" ","").equals(o.replace(" ","")))throw new AssertionError("non-space character changed");if(!s.equals(o))changed=true;System.out.println(s+" => "+o);}
  if(!changed)throw new AssertionError("model produced no corrections");
  if(!n.correct(cases[5],0.4f).equals(cases[5]))throw new AssertionError("email changed");
 }
}

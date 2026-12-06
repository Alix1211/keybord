package com.kane.keyboard;

/** Unicode modern Hangul composition, no dictionary or network. */
final class Hangul {
 static final String L="ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ", V="ㅏㅐㅑㅒㅓㅔㅕㅖㅗㅘㅙㅚㅛㅜㅝㅞㅟㅠㅡㅢㅣ", T=" ㄱㄲㄳㄴㄵㄶㄷㄹㄺㄻㄼㄽㄾㄿㅀㅁㅂㅄㅅㅆㅇㅈㅊㅋㅌㅍㅎ";
 int l=-1,v=-1,t=0;
 String show(){if(l<0)return v<0?"":""+V.charAt(v);if(v<0)return ""+L.charAt(l);return ""+(char)(0xAC00+(l*21+v)*28+t);}
 void clear(){l=-1;v=-1;t=0;}
 static int mergeV(int a,int b){String pair=""+V.charAt(a)+V.charAt(b);switch(pair){case "ㅗㅏ":return 9;case "ㅗㅐ":return 10;case "ㅗㅣ":return 11;case "ㅜㅓ":return 14;case "ㅜㅔ":return 15;case "ㅜㅣ":return 16;case "ㅡㅣ":return 19;default:return -1;}}
 static int baseV(int a){switch(a){case 9:case 10:case 11:return 8;case 14:case 15:case 16:return 13;case 19:return 18;default:return -1;}}
 static final String[] PAIRS={"ㄱㅅ","ㄴㅈ","ㄴㅎ","ㄹㄱ","ㄹㅁ","ㄹㅂ","ㄹㅅ","ㄹㅌ","ㄹㅍ","ㄹㅎ","ㅂㅅ"};
 static final String COMPOUND="ㄳㄵㄶㄺㄻㄼㄽㄾㄿㅀㅄ";
 static int mergeT(int a,int b){String p=""+T.charAt(a)+T.charAt(b);for(int i=0;i<PAIRS.length;i++)if(PAIRS[i].equals(p))return T.indexOf(COMPOUND.charAt(i));return -1;}
 static String splitT(int a){int i=COMPOUND.indexOf(T.charAt(a));return i<0?null:PAIRS[i];}
 /** Return finalized prefix; show() is new editable suffix. */
 String add(char c){
  int cv=V.indexOf(c),cl=L.indexOf(c),ct=T.indexOf(c);
  if(cv>=0){
   if(l<0){if(v<0){v=cv;return "";}int m=mergeV(v,cv);if(m>=0){v=m;return "";}String old=show();v=cv;return old;}
   if(v<0){v=cv;return "";}
   if(t==0){int m=mergeV(v,cv);if(m>=0){v=m;return "";}String old=show();clear();v=cv;return old;}
   String p=splitT(t);char carry=p==null?T.charAt(t):p.charAt(1);t=p==null?0:T.indexOf(p.charAt(0));String old=show();l=L.indexOf(carry);v=cv;t=0;return old;
  }
  if(cl<0){String old=show();clear();return old+c;}
  if(l<0){String old=show();clear();l=cl;return old;}
  if(v<0){String old=show();l=cl;return old;}
  if(t==0 && ct>0){t=ct;return "";}
  if(t>0 && ct>0){int m=mergeT(t,ct);if(m>=0){t=m;return "";}}
  String old=show();clear();l=cl;return old;
 }
 boolean back(){if(t>0){String p=splitT(t);t=p==null?0:T.indexOf(p.charAt(0));return true;}if(v>=0){v=baseV(v);return true;}if(l>=0){l=-1;return true;}return false;}
}

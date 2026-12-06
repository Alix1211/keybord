package com.kane.keyboard;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import org.json.*;

final class CloudCorrection {
 // HTTPS endpoint owned by the user; server keeps the provider API key.
 static String request(String endpoint,String token,String text,boolean typo,boolean spacing)throws Exception{
  URL url=new URL(endpoint);if(!"https".equalsIgnoreCase(url.getProtocol())||url.getUserInfo()!=null)throw new IOException("HTTPS 서버 주소가 필요합니다.");
  HttpURLConnection c=(HttpURLConnection)url.openConnection();
  try{c.setInstanceFollowRedirects(false);c.setConnectTimeout(10000);c.setReadTimeout(25000);c.setRequestMethod("POST");c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json; charset=utf-8");
   if(token!=null&&!token.isEmpty())c.setRequestProperty("Authorization","Bearer "+token);
   JSONObject j=new JSONObject();j.put("text",text);j.put("typo",typo);j.put("spacing",spacing);
   byte[] body=j.toString().getBytes(StandardCharsets.UTF_8);c.setFixedLengthStreamingMode(body.length);
   try(OutputStream out=c.getOutputStream()){out.write(body);}
   int code=c.getResponseCode();if(code!=200)throw new IOException("서버 응답 "+code);
   ByteArrayOutputStream out=new ByteArrayOutputStream();try(InputStream in=c.getInputStream()){byte[] buf=new byte[2048];int n;while((n=in.read(buf))!=-1){if(out.size()+n>16384)throw new IOException("응답이 너무 큽니다.");out.write(buf,0,n);}}
   String result=new JSONObject(out.toString("UTF-8")).getString("corrected");if(result.trim().isEmpty()||result.length()>500||result.contains("\n")||result.contains("\r"))throw new IOException("교정 결과 형식 오류");return result;
  }finally{c.disconnect();}
 }
}

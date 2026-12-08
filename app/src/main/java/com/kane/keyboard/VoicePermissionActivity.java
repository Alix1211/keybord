package com.kane.keyboard;
import android.Manifest;
import android.app.Activity;
import android.os.Bundle;
import android.content.pm.PackageManager;
import android.widget.Toast;
/** Only requests the microphone permission when the user taps the voice key. */
public final class VoicePermissionActivity extends Activity {
 @Override public void onCreate(Bundle b){super.onCreate(b);if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED){finish();return;}if(b==null)requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},1);}
 @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){super.onRequestPermissionsResult(request,permissions,results);if(request!=1)return;boolean granted=results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED;Toast.makeText(this,granted?"마이크 버튼을 다시 눌러 음성 입력을 시작하세요.":"마이크 권한이 필요합니다.",Toast.LENGTH_SHORT).show();finish();}
}

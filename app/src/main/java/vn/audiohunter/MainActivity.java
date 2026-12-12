package vn.audiohunter;
import android.app.*;import android.os.*;import android.content.*;import android.net.Uri;import android.provider.Settings;import android.media.projection.MediaProjectionManager;import android.widget.*;import android.Manifest;import android.content.pm.PackageManager;
public class MainActivity extends Activity {
 EditText token; boolean mic;
 public void onCreate(Bundle b){super.onCreate(b);LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(32,40,32,32);l.setOnApplyWindowInsetsListener((v,w)->{v.setPadding(32,w.getSystemWindowInsetTop()+24,32,w.getSystemWindowInsetBottom()+24);return w;});setContentView(l);
 TextView t=new TextView(this);t.setText("Audio Hunter AI\nChuyển lời nói TikTok thành văn bản");t.setTextSize(26);l.addView(t);
 token=new EditText(this);token.setHint("AudD API token (hạn mức tùy tài khoản)");token.setInputType(129);token.setText(getPreferences(0).getString("token",""));l.addView(token);token.setVisibility(android.view.View.GONE);
 Button a=new Button(this);a.setText("Bật thanh nổi • âm thanh nội bộ");l.addView(a);a.setOnClickListener(v->prepare(false));
 Button m=new Button(this);m.setText("Bật thanh nổi • micro");l.addView(m);m.setOnClickListener(v->prepare(true));
 Button s=new Button(this);s.setText("Tắt thanh nổi");l.addView(s);s.setOnClickListener(v->stopService(new Intent(this,HunterService.class)));
 TextView note=new TextView(this);note.setText("Chỉ thu khi bấm Nghe. Bấm Dừng để nhận diện tiếng Việt trên máy. Lần đầu cần tải mô hình miễn phí qua Wi-Fi. Android có thể chặn thu nội bộ.");l.addView(note);}
 void prepare(boolean m){mic=m;getPreferences(0).edit().putString("token",token.getText().toString()).apply();if(!Settings.canDrawOverlays(this)){startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));return;}if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},1);return;}if(mic)launch(0,null);else startActivityForResult(getSystemService(MediaProjectionManager.class).createScreenCaptureIntent(),2);}
 public void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==2&&c==RESULT_OK&&d!=null)launch(c,d);}
 void launch(int c,Intent d){stopService(new Intent(this,HunterService.class));Intent i=new Intent(this,HunterService.class);i.putExtra("mic",mic);i.putExtra("code",c);i.putExtra("data",d);i.putExtra("token",token.getText().toString());startForegroundService(i);moveTaskToBack(true);}
}
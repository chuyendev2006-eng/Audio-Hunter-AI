package vn.audiohunter;
import android.app.*;import android.os.*;import android.content.*;import android.content.pm.ServiceInfo;import android.graphics.PixelFormat;import android.media.*;import android.media.projection.*;import android.view.*;import android.widget.*;import java.io.*;import java.net.*;import org.json.*;
public class HunterService extends Service {
 WindowManager wm; LinearLayout panel; TextView status; Button toggle; volatile boolean closed, cancelled, decoding;
 long started;
 final Runnable timer = new Runnable() {
     public void run() {
         if (closed || !decoding || cancelled) return;
         long seconds = (SystemClock.elapsedRealtime() - started) / 1000;
         status.setText("Nhận diện tiếng Việt • " + seconds + " giây");
         ui.postDelayed(this, 1000);
     }
 };
 void cancelDecode() {
     cancelled = true;
     WhisperSpeech.cancel(this);
     toggle.setEnabled(false);
     status.setText("Đang hủy…");
 }
  String last=""; MediaProjection projection; volatile boolean recording; volatile boolean busy; AudioRecord recorder; boolean mic; String token; Handler ui=new Handler(Looper.getMainLooper());
 public IBinder onBind(Intent i){return null;}
 public int onStartCommand(Intent i,int flags,int id){if(i==null){stopSelf();return START_NOT_STICKY;}if(panel!=null)return START_NOT_STICKY;mic=i.getBooleanExtra("mic",false);token=i.getStringExtra("token");NotificationManager nm=getSystemService(NotificationManager.class);nm.createNotificationChannel(new NotificationChannel("hunter","Audio Hunter",NotificationManager.IMPORTANCE_LOW));Notification n=new Notification.Builder(this,"hunter").setContentTitle("Audio Hunter AI").setContentText("Thanh nổi đang hoạt động").setSmallIcon(android.R.drawable.ic_btn_speak_now).build();startForeground(1,n,mic?ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE:ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
 try{if(!mic){Intent d=i.getParcelableExtra("data");projection=getSystemService(MediaProjectionManager.class).getMediaProjection(i.getIntExtra("code",0),d);projection.registerCallback(new MediaProjection.Callback(){public void onStop(){stopSelf();}},ui);}show();}catch(Exception e){stopSelf();}return START_NOT_STICKY;}
 void show(){wm=getSystemService(WindowManager.class);panel=new LinearLayout(this);panel.setOrientation(1);panel.setPadding(12,8,12,8);panel.setBackgroundColor(0xff20242c);TextView grip=new TextView(this);grip.setText("☰  Kéo thanh nổi tại đây");grip.setTextColor(-1);grip.setPadding(16,20,16,20);panel.addView(grip);status=new TextView(this);status.setTextColor(-1);status.setText("Audio Hunter • Chờ");panel.addView(status);LinearLayout row=new LinearLayout(this);panel.addView(row);status.setMaxWidth((int)(getResources().getDisplayMetrics().widthPixels*0.85));Button copy=new Button(this);copy.setText("Sao chép");panel.addView(copy);copy.setOnClickListener(v->{if(!last.isEmpty()){getSystemService(android.content.ClipboardManager.class).setPrimaryClip(android.content.ClipData.newPlainText("Văn bản",last));Toast.makeText(this,"Đã sao chép",Toast.LENGTH_SHORT).show();}});toggle=new Button(this);toggle.setText("Nghe");row.addView(toggle);Button close=new Button(this);close.setText("×");row.addView(close);Button mini=new Button(this);mini.setText("−");row.addView(mini);mini.setOnClickListener(v->{for(int j=1;j<panel.getChildCount();j++)panel.getChildAt(j).setVisibility(View.GONE);grip.setText("🎙 Hunter • Mở");});grip.setOnClickListener(v->{for(int j=1;j<panel.getChildCount();j++)panel.getChildAt(j).setVisibility(View.VISIBLE);grip.setText("☰ Kéo thanh nổi tại đây");});close.setOnClickListener(v->stopSelf());toggle.setOnClickListener(v->{if(recording){recording=false;toggle.setEnabled(false);}else if(decoding) cancelDecode(); else if(!busy)capture();});
 WindowManager.LayoutParams p=new WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);p.gravity=Gravity.TOP|Gravity.LEFT;p.x=20;p.y=200;wm.addView(panel,p);grip.setOnTouchListener(new View.OnTouchListener(){float x,y;int a,b;public boolean onTouch(View v,android.view.MotionEvent e){if(e.getAction()==0){x=e.getRawX();y=e.getRawY();a=p.x;b=p.y;return true;}if(e.getAction()==1&&Math.abs(e.getRawX()-x)<12&&Math.abs(e.getRawY()-y)<12){v.performClick();return true;}if(e.getAction()==2){p.x=Math.max(0,Math.min(getResources().getDisplayMetrics().widthPixels-panel.getWidth(),a+(int)(e.getRawX()-x)));p.y=Math.max(0,Math.min(getResources().getDisplayMetrics().heightPixels-panel.getHeight(),b+(int)(e.getRawY()-y)));wm.updateViewLayout(panel,p);return true;}return true;}});}
 void progress(String s){ui.post(()->{if(panel!=null)status.setText(s);});}
 void capture(){cancelled=false;busy=true;recording=true;last="";toggle.setText("Dừng");progress("Chuẩn bị Whisper…");new Thread(()->{try{
 if(!recording||closed){finish("Đã dừng");return;}
 int rate=mic?16000:48000;int channels=mic?1:2;int mask=mic?AudioFormat.CHANNEL_IN_MONO:AudioFormat.CHANNEL_IN_STEREO;int size=Math.max(16384,AudioRecord.getMinBufferSize(rate,mask,AudioFormat.ENCODING_PCM_16BIT));
 AudioRecord.Builder b=new AudioRecord.Builder().setAudioFormat(new AudioFormat.Builder().setSampleRate(rate).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(mask).build()).setBufferSizeInBytes(size);
 if(mic)b.setAudioSource(MediaRecorder.AudioSource.MIC);else b.setAudioPlaybackCaptureConfig(new AudioPlaybackCaptureConfiguration.Builder(projection).addMatchingUsage(AudioAttributes.USAGE_MEDIA).addMatchingUsage(AudioAttributes.USAGE_GAME).build());
 recorder=b.build();short[] buf=new short[rate*channels/10];short[] audio=new short[rate*channels*60];int count=0,peak=0;recorder.startRecording();
 while(recording&&!closed&&count<audio.length){int k=recorder.read(buf,0,Math.min(buf.length,audio.length-count));if(k<=0)throw new IOException("AudioRecord "+k);System.arraycopy(buf,0,audio,count,k);count+=k;for(int j=0;j<k;j++)peak=Math.max(peak,Math.abs((int)buf[j]));progress("Đang nghe "+count/(rate*channels)+"s • Âm "+peak*100/32768+"%");}
 recorder.stop();recorder.release();recorder=null;recording=false;if(closed)return;if(count<rate*channels||peak<100){finish("Âm thanh quá ngắn hoặc không có tín hiệu");return;}
 WhisperSpeech.load(this,this::progress);if(closed)return;short[] pcm = AudioFilter.prepare(audio,count,rate,channels);
 started = SystemClock.elapsedRealtime();
 decoding = true;
 ui.post(() -> {
     if (closed || !decoding) return;
     toggle.setText("Hủy");
     toggle.setEnabled(true);
     timer.run();
 });
 last = WhisperSpeech.transcribe(pcm, this);
 if (cancelled) {
     finish("Đã hủy nhận diện");
     return;
 }
 if(!closed){if(!last.isEmpty())getSharedPreferences("history",0).edit().putString("latest",last).apply();finish(last.isEmpty()?"Không nhận diện được lời nói":last);}
 } catch (java.util.concurrent.TimeoutException timeout) {
     finish("Quá 120 giây. Thử thu đoạn 10–15 giây.");
 }catch(Exception|LinkageError e){finish("Lỗi: "+e.getMessage());}finally{if(recorder!=null){try{recorder.stop();}catch(Exception ignored){}recorder.release();recorder=null;}}}).start();}
 void finish(String s){recording=false;decoding=false;ui.post(()->{ui.removeCallbacks(timer);busy=false;if(panel!=null){status.setText(s);toggle.setText("Nghe");toggle.setEnabled(true);}});}
 public void onDestroy(){closed=true;recording=false;if(decoding) cancelDecode();ui.removeCallbacks(timer);if(panel!=null){wm.removeView(panel);panel=null;}if(projection!=null){projection.stop();projection=null;}super.onDestroy();}
}
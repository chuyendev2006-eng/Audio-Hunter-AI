package vn.audiohunter;
import android.content.Context;
import java.io.*;import java.net.*;import java.util.function.Consumer;
public class WhisperSpeech {
 static {System.loadLibrary("hunter_whisper");}
 static native boolean init(String path);
 private static volatile HunterService active;
 static void cancel(HunterService owner) {
     if (active == owner) setCancelled(true);
 }
 private static native void setCancelled(boolean value);
 static native byte[] decode(short[] pcm);
 static synchronized void load(Context c,Consumer<String> progress)throws Exception{
 File f=new File(c.getFilesDir(),"ggml-small-q5_1.bin");
 if(!f.exists()){File tmp=new File(f.getPath()+".part");HttpURLConnection conn=(HttpURLConnection)new URL("https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-small-q5_1.bin").openConnection();conn.setConnectTimeout(30000);conn.setReadTimeout(60000);
 try(InputStream in=conn.getInputStream();FileOutputStream out=new FileOutputStream(tmp)){long total=0,last=0;byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1){out.write(b,0,n);total+=n;if(total-last>1048576){last=total;progress.accept("Đang tải Whisper: "+total/1048576+" MB");}}if(total<100000000)throw new IOException("Model incomplete");}finally{conn.disconnect();}if(!tmp.renameTo(f))throw new IOException("Cannot save model");}
 progress.accept("Đang nạp Whisper…");if(!init(f.getAbsolutePath())){f.delete();throw new IOException("Model invalid");}
 }
 static synchronized String transcribe(short[] pcm, HunterService owner) throws Exception {
     setCancelled(false);
     active = owner;
     byte[] bytes;
     try {
         if (owner.closed || owner.cancelled) return "";
         bytes = decode(pcm);
     } finally {
         active = null;
     }
     if (owner.cancelled || owner.closed) return "";
     if (bytes == null) throw new IOException("Whisper decode failed");
     return new String(bytes, java.nio.charset.StandardCharsets.UTF_8).trim();
 }
}
package vn.audiohunter;
import android.content.Context;
import java.io.*;import java.net.*;import java.util.zip.*;import org.vosk.*;import org.json.*;
public class OfflineSpeech {
 static final String NAME="vosk-model-small-vn-0.4";
 static Model cachedModel;
 static synchronized Model load(Context c,java.util.function.Consumer<String> progress)throws Exception{
 File root=new File(c.getFilesDir(),"speech");File model=new File(root,NAME);File ready=new File(root,"ready");
 if(!ready.exists()){root.mkdirs();HttpURLConnection conn=(HttpURLConnection)new URL("https://alphacephei.com/vosk/models/"+NAME+".zip").openConnection();conn.setConnectTimeout(20000);conn.setReadTimeout(60000);
 try(ZipInputStream z=new ZipInputStream(new BufferedInputStream(conn.getInputStream()))){ZipEntry e;byte[] b=new byte[32768];long total=0;while((e=z.getNextEntry())!=null){File f=new File(root,e.getName());if(!f.getCanonicalPath().startsWith(root.getCanonicalPath()+File.separator))throw new IOException("Invalid model path");if(e.isDirectory()){f.mkdirs();continue;}f.getParentFile().mkdirs();try(FileOutputStream o=new FileOutputStream(f)){int n;while((n=z.read(b))!=-1){o.write(b,0,n);total+=n;}progress.accept("Đang giải nén mô hình: "+(total/1048576)+" MB");}}}finally{conn.disconnect();}if(!model.isDirectory())throw new IOException("Model missing");ready.createNewFile();}
 if(cachedModel==null){progress.accept("Đang nạp AI…");cachedModel=new Model(model.getAbsolutePath());}return cachedModel;
 }
}
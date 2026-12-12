package vn.audiohunter;
import android.content.Context;
import java.io.*;import java.net.*;import java.util.zip.*;import org.vosk.*;import org.json.*;
public class OfflineSpeech {
 static final String NAME="vosk-model-small-vn-0.4";
 static Model cachedModel;
 static synchronized String transcribe(Context c,byte[] pcm,int rate)throws Exception{
 File root=new File(c.getFilesDir(),"speech");File model=new File(root,NAME);File ready=new File(root,"ready");
 if(!ready.exists()){root.mkdirs();HttpURLConnection conn=(HttpURLConnection)new URL("https://alphacephei.com/vosk/models/"+NAME+".zip").openConnection();conn.setConnectTimeout(20000);conn.setReadTimeout(60000);
 try(ZipInputStream z=new ZipInputStream(new BufferedInputStream(conn.getInputStream()))){ZipEntry e;byte[] b=new byte[32768];while((e=z.getNextEntry())!=null){File f=new File(root,e.getName());if(!f.getCanonicalPath().startsWith(root.getCanonicalPath()+File.separator))throw new IOException("Invalid model path");if(e.isDirectory()){f.mkdirs();continue;}f.getParentFile().mkdirs();try(FileOutputStream o=new FileOutputStream(f)){int n;while((n=z.read(b))!=-1)o.write(b,0,n);}}}finally{conn.disconnect();}if(!model.isDirectory())throw new IOException("Model missing");ready.createNewFile();}
 int count=pcm.length/2;int len=(int)((long)count*16000/rate);byte[] data=new byte[len*2];for(int i=0;i<len;i++){int a=(int)((long)i*rate/16000)*2;data[i*2]=pcm[a];data[i*2+1]=pcm[a+1];}
 StringBuilder out=new StringBuilder();if(cachedModel==null)cachedModel=new Model(model.getAbsolutePath());try(Recognizer rec=new Recognizer(cachedModel,16000)){for(int i=0;i<data.length;i+=6400){int n=Math.min(6400,data.length-i);byte[] part=java.util.Arrays.copyOfRange(data,i,i+n);if(rec.acceptWaveForm(part,n))out.append(new JSONObject(rec.getResult()).optString("text")).append(' ');}out.append(new JSONObject(rec.getFinalResult()).optString("text"));}return out.toString().trim();
 }
}
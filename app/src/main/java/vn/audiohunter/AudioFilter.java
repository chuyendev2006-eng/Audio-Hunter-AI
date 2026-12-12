package vn.audiohunter;
public final class AudioFilter {
 public static short[] prepare(short[] input,int count,int rate,int channels){
 int frames=count/channels, n=(int)((long)frames*16000/rate);short[] out=new short[n];
 double low=0, high=0, sideEnergy=0, midEnergy=0;
 double a=1-Math.exp(-2*Math.PI*6800/rate), b=1-Math.exp(-2*Math.PI*100/rate);
 double[] filtered=new double[frames];
 for(int i=0;i<frames;i++){double l=input[i*channels],r=channels==2?input[i*channels+1]:l;
 double mid=(l+r)*0.5,side=(l-r)*0.5;
 midEnergy=.999*midEnergy+.001*mid*mid;sideEnergy=.999*sideEnergy+.001*side*side;
 double gain=channels==2?Math.max(.45,Math.sqrt((midEnergy+1)/(midEnergy+sideEnergy+1))):1;
 low+=b*(mid-low);high+=a*(mid-low-high);filtered[i]=high*gain;
 }
 for(int i=0;i<n;i++){int start=(int)((long)i*rate/16000),end=Math.min(frames,(int)((long)(i+1)*rate/16000));double sum=0;for(int j=start;j<end;j++)sum+=filtered[j];out[i]=(short)Math.max(-32768,Math.min(32767,Math.round(sum/Math.max(1,end-start))));}
 return out;
 }
}
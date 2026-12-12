#include <jni.h>
#include <atomic>
#include <chrono>

static std::atomic<bool> cancelled{false};

extern "C" JNIEXPORT void JNICALL
Java_vn_audiohunter_WhisperSpeech_setCancelled(JNIEnv*, jclass, jboolean value) {
    cancelled.store(value == JNI_TRUE);
}

using Clock = std::chrono::steady_clock;
static bool shouldAbort(void *data) {
    return cancelled.load() || Clock::now() >= *static_cast<Clock::time_point *>(data);
}

#include <whisper.h>
#include <vector>
#include <string>
#include <algorithm>
#include <cmath>
static whisper_context *ctx=nullptr;
extern "C" JNIEXPORT jboolean JNICALL Java_vn_audiohunter_WhisperSpeech_init(JNIEnv* env,jclass,jstring path){
 if(ctx)return JNI_TRUE;
 const char* p=env->GetStringUTFChars(path,nullptr);
 auto params=whisper_context_default_params();params.use_gpu=false;
 ctx=whisper_init_from_file_with_params(p,params);
 env->ReleaseStringUTFChars(path,p);return ctx?JNI_TRUE:JNI_FALSE;
}
extern "C" JNIEXPORT jbyteArray JNICALL Java_vn_audiohunter_WhisperSpeech_decode(JNIEnv* env,jclass,jshortArray pcm){
 if(!ctx)return nullptr;
 int n=env->GetArrayLength(pcm);std::vector<jshort> raw(n);env->GetShortArrayRegion(pcm,0,n,raw.data());
 std::vector<float> audio(n);float mean=0,peak=0;for(int i=0;i<n;i++){float x=raw[i]/32768.f;mean=0.995f*mean+0.005f*x;audio[i]=x-mean;peak=std::max(peak,std::abs(audio[i]));}
 std::string result;
 if(peak>0.003f){float gain=std::min(4.f,0.85f/peak);for(auto &x:audio)x*=gain;
 auto p=whisper_full_default_params(WHISPER_SAMPLING_GREEDY);p.language="vi";p.n_threads=4;p.translate=false;p.no_context=true;p.print_progress=false;p.print_realtime=false;p.print_timestamps=false;p.print_special=false;
 p.greedy.best_of = 1;
 p.temperature_inc = 0.0f;
 auto deadline = Clock::now() + std::chrono::seconds(120);
 p.abort_callback = shouldAbort;
 p.abort_callback_user_data = &deadline;
 int code = whisper_full(ctx, p, audio.data(), n);
 if (shouldAbort(&deadline)) {
     if (!cancelled.load()) {
         env->ThrowNew(env->FindClass("java/util/concurrent/TimeoutException"), "120s");
     }
     return nullptr;
 }
 if (code != 0) return nullptr;
 for(int i=0;i<whisper_full_n_segments(ctx);i++)result+=whisper_full_get_segment_text(ctx,i);}
 auto out=env->NewByteArray(result.size());env->SetByteArrayRegion(out,0,result.size(),reinterpret_cast<const jbyte*>(result.data()));return out;
}

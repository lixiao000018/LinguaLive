#include <jni.h>
#include <android/log.h>
#include <string>
#include "piper_wrapper.h"

#define TAG "LinguaLive_TTS"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

static std::string jstringToString(JNIEnv* env, jstring jstr) {
    if (!jstr) return "";
    const char* chars = env->GetStringUTFChars(jstr, nullptr);
    std::string result(chars);
    env->ReleaseStringUTFChars(jstr, chars);
    return result;
}

extern "C" {

JNIEXPORT jlong JNICALL
Java_com_lingualive_engine_tts_PiperTTS_nativeInit(
    JNIEnv* env, jobject thiz, jstring model_path) {

    std::string path = jstringToString(env, model_path);
    LOGI("Initializing Piper TTS from: %s", path.c_str());

    auto* wrapper = new lingualive::PiperWrapper();

    lingualive::PiperConfig config;
    config.model_path = path;

    // Derive espeak data path from model directory
    size_t last_slash = path.rfind('/');
    if (last_slash != std::string::npos) {
        config.espeak_data_path = path.substr(0, last_slash) + "/espeak-ng-data";
    }

    if (!wrapper->initialize(config)) {
        LOGE("Failed to initialize Piper TTS");
        delete wrapper;
        return 0;
    }

    LOGI("Piper TTS initialized successfully");
    return reinterpret_cast<jlong>(wrapper);
}

JNIEXPORT jbyteArray JNICALL
Java_com_lingualive_engine_tts_PiperTTS_nativeSynthesize(
    JNIEnv* env, jobject thiz, jlong context, jstring text) {

    auto* wrapper = reinterpret_cast<lingualive::PiperWrapper*>(context);
    if (!wrapper || !wrapper->isReady()) {
        LOGE("TTS not ready");
        return env->NewByteArray(0);
    }

    std::string input = jstringToString(env, text);
    if (input.empty()) {
        return env->NewByteArray(0);
    }

    // Synthesize audio (returns int16 PCM samples)
    std::vector<int16_t> audio = wrapper->synthesize(input);
    if (audio.empty()) {
        return env->NewByteArray(0);
    }

    // Convert int16 samples to byte array
    size_t byte_count = audio.size() * sizeof(int16_t);
    jbyteArray result = env->NewByteArray(static_cast<jsize>(byte_count));
    env->SetByteArrayRegion(result, 0, static_cast<jsize>(byte_count),
                           reinterpret_cast<const jbyte*>(audio.data()));

    LOGI("Synthesized %zu bytes of audio", byte_count);
    return result;
}

JNIEXPORT void JNICALL
Java_com_lingualive_engine_tts_PiperTTS_nativeRelease(
    JNIEnv* env, jobject thiz, jlong context) {

    auto* wrapper = reinterpret_cast<lingualive::PiperWrapper*>(context);
    if (wrapper) {
        wrapper->release();
        delete wrapper;
        LOGI("Piper TTS released");
    }
}

} // extern "C"

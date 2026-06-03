#include <jni.h>
#include <android/log.h>
#include <string>
#include <vector>
#include "audio_utils.h"

#define TAG "LinguaLive_ASR"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

#ifdef HAS_WHISPER
#include "whisper.h"
#endif

struct WhisperContext {
#ifdef HAS_WHISPER
    struct whisper_context* ctx = nullptr;
#endif
    int n_threads = 3; // 3 threads leaves room for translation + TTS running in parallel
};

static std::string jstringToString(JNIEnv* env, jstring jstr) {
    if (!jstr) return "";
    const char* chars = env->GetStringUTFChars(jstr, nullptr);
    std::string result(chars);
    env->ReleaseStringUTFChars(jstr, chars);
    return result;
}

extern "C" {

JNIEXPORT jlong JNICALL
Java_com_lingualive_engine_asr_WhisperASR_nativeInit(
    JNIEnv* env, jobject thiz, jstring model_path) {

    std::string path = jstringToString(env, model_path);
    LOGI("Initializing Whisper ASR from: %s", path.c_str());

    auto* wctx = new WhisperContext();

#ifdef HAS_WHISPER
    struct whisper_context_params cparams = whisper_context_default_params();
    cparams.use_gpu = false;

    wctx->ctx = whisper_init_from_file_with_params(path.c_str(), cparams);
    if (!wctx->ctx) {
        LOGE("Failed to load Whisper model from: %s", path.c_str());
        delete wctx;
        return 0;
    }
    LOGI("Whisper model loaded successfully");
#else
    LOGE("Whisper not available - built without HAS_WHISPER");
    delete wctx;
    return 0;
#endif

    return reinterpret_cast<jlong>(wctx);
}

JNIEXPORT jstring JNICALL
Java_com_lingualive_engine_asr_WhisperASR_nativeTranscribe(
    JNIEnv* env, jobject thiz, jlong context, jfloatArray audio_data, jstring language_code) {

    auto* wctx = reinterpret_cast<WhisperContext*>(context);
    if (!wctx) {
        return env->NewStringUTF("");
    }

#ifdef HAS_WHISPER
    std::string language = jstringToString(env, language_code);
    if (language.empty()) {
        language = "auto";
    }

    // Get audio samples from Java array
    jsize length = env->GetArrayLength(audio_data);
    jfloat* samples = env->GetFloatArrayElements(audio_data, nullptr);

    if (!samples || length == 0) {
        if (samples) env->ReleaseFloatArrayElements(audio_data, samples, JNI_ABORT);
        return env->NewStringUTF("");
    }

    // Apply high-pass filter to remove DC offset
    std::vector<float> audio(samples, samples + length);
    env->ReleaseFloatArrayElements(audio_data, samples, JNI_ABORT);

    lingualive::AudioUtils::applyHighPassFilter(audio.data(), audio.size());

    // Check if audio is silence
    if (lingualive::AudioUtils::isSilence(audio.data(), audio.size())) {
        return env->NewStringUTF("");
    }

    // Configure whisper parameters
    struct whisper_full_params params = whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
    params.n_threads = wctx->n_threads;
    params.language = language.c_str();
    params.translate = false;
    params.no_timestamps = true;
    params.single_segment = true; // Required for streaming: forces single-pass output
    params.print_special = false;
    params.print_progress = false;
    params.print_realtime = false;
    params.print_timestamps = false;
    params.audio_ctx = 0; // Reduce context window for faster partial inference

    // Run inference
    int ret = whisper_full(wctx->ctx, params, audio.data(), static_cast<int>(audio.size()));
    if (ret != 0) {
        LOGE("Whisper inference failed with code: %d", ret);
        return env->NewStringUTF("");
    }

    // Collect results from all segments
    std::string result;
    int n_segments = whisper_full_n_segments(wctx->ctx);
    for (int i = 0; i < n_segments; i++) {
        const char* text = whisper_full_get_segment_text(wctx->ctx, i);
        if (text) {
            result += text;
        }
    }

    LOGI("Transcribed %d segments: %.50s...", n_segments, result.c_str());
    return env->NewStringUTF(result.c_str());
#else
    return env->NewStringUTF("");
#endif
}

JNIEXPORT void JNICALL
Java_com_lingualive_engine_asr_WhisperASR_nativeRelease(
    JNIEnv* env, jobject thiz, jlong context) {

    auto* wctx = reinterpret_cast<WhisperContext*>(context);
    if (wctx) {
#ifdef HAS_WHISPER
        if (wctx->ctx) {
            whisper_free(wctx->ctx);
        }
#endif
        delete wctx;
        LOGI("Whisper ASR released");
    }
}

} // extern "C"

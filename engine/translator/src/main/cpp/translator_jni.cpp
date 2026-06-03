#include <jni.h>
#include <android/log.h>
#include <string>
#include <mutex>
#include "nllb_wrapper.h"

#define TAG "LinguaLive_Translator"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

static lingualive::NLLBWrapper* getWrapper(jlong context) {
    return reinterpret_cast<lingualive::NLLBWrapper*>(context);
}

static std::string jstringToString(JNIEnv* env, jstring jstr) {
    if (!jstr) return "";
    const char* chars = env->GetStringUTFChars(jstr, nullptr);
    std::string result(chars);
    env->ReleaseStringUTFChars(jstr, chars);
    return result;
}

// Singleton wrapper for NLLBBridge (Kotlin object)
static lingualive::NLLBWrapper g_bridge_wrapper;
static std::mutex g_bridge_mutex;
static std::string g_bridge_model_dir;

static lingualive::NLLBWrapper* getBridgeWrapper(const std::string& model_dir) {
    std::lock_guard<std::mutex> lock(g_bridge_mutex);
    if (!g_bridge_wrapper.isReady() || g_bridge_model_dir != model_dir) {
        if (g_bridge_wrapper.isReady()) g_bridge_wrapper.release();
        g_bridge_wrapper.initialize(model_dir);
        g_bridge_model_dir = model_dir;
    }
    return &g_bridge_wrapper;
}

extern "C" {

JNIEXPORT jlong JNICALL
Java_com_lingualive_engine_translator_NLLBTranslator_nativeInit(
    JNIEnv* env, jobject thiz, jstring model_path) {

    std::string path = jstringToString(env, model_path);
    LOGI("Initializing NLLB translator from: %s", path.c_str());

    auto* wrapper = new lingualive::NLLBWrapper();
    if (!wrapper->initialize(path)) {
        LOGE("Failed to initialize NLLB translator");
        delete wrapper;
        return 0;
    }

    LOGI("NLLB translator initialized successfully");
    return reinterpret_cast<jlong>(wrapper);
}

JNIEXPORT jstring JNICALL
Java_com_lingualive_engine_translator_NLLBTranslator_nativeTranslate(
    JNIEnv* env, jobject thiz, jlong context,
    jstring text, jstring source_lang, jstring target_lang) {

    auto* wrapper = getWrapper(context);
    if (!wrapper || !wrapper->isReady()) {
        LOGE("Translator not ready");
        return env->NewStringUTF("");
    }

    std::string input = jstringToString(env, text);
    std::string src = jstringToString(env, source_lang);
    std::string tgt = jstringToString(env, target_lang);

    std::string result = wrapper->translate(input, src, tgt);
    return env->NewStringUTF(result.c_str());
}

JNIEXPORT void JNICALL
Java_com_lingualive_engine_translator_NLLBTranslator_nativeRelease(
    JNIEnv* env, jobject thiz, jlong context) {

    auto* wrapper = getWrapper(context);
    if (wrapper) {
        wrapper->release();
        delete wrapper;
        LOGI("NLLB translator released");
    }
}

// NLLBBridge JNI functions (Kotlin object singleton)
JNIEXPORT jstring JNICALL
Java_com_lingualive_engine_translator_NLLBBridge_nativeTranslate(
    JNIEnv* env, jobject thiz,
    jstring model_dir, jstring text, jstring source_lang, jstring target_lang) {

    std::string dir = jstringToString(env, model_dir);
    std::string input = jstringToString(env, text);
    std::string src = jstringToString(env, source_lang);
    std::string tgt = jstringToString(env, target_lang);

    auto* wrapper = getBridgeWrapper(dir);
    if (!wrapper || !wrapper->isReady()) {
        return env->NewStringUTF("");
    }

    std::string result = wrapper->translate(input, src, tgt);
    return env->NewStringUTF(result.c_str());
}

JNIEXPORT jstring JNICALL
Java_com_lingualive_engine_translator_NLLBBridge_nativeTranslateFast(
    JNIEnv* env, jobject thiz,
    jstring model_dir, jstring text, jstring source_lang, jstring target_lang) {

    std::string dir = jstringToString(env, model_dir);
    std::string input = jstringToString(env, text);
    std::string src = jstringToString(env, source_lang);
    std::string tgt = jstringToString(env, target_lang);

    auto* wrapper = getBridgeWrapper(dir);
    if (!wrapper || !wrapper->isReady()) {
        return env->NewStringUTF("");
    }

    std::string result = wrapper->translateFast(input, src, tgt);
    return env->NewStringUTF(result.c_str());
}

} // extern "C"

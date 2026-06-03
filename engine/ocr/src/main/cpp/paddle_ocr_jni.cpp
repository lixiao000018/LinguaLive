#include <jni.h>
#include <android/log.h>
#include <string>
#include <sstream>
#include "ocr_wrapper.h"

#define TAG "LinguaLive_OCR"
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
Java_com_lingualive_engine_ocr_PaddleOCR_nativeInit(
    JNIEnv* env, jobject thiz, jstring model_path) {

    std::string path = jstringToString(env, model_path);
    LOGI("Initializing PaddleOCR from: %s", path.c_str());

    auto* wrapper = new lingualive::OCRWrapper();
    if (!wrapper->initialize(path)) {
        LOGE("Failed to initialize PaddleOCR");
        delete wrapper;
        return 0;
    }

    LOGI("PaddleOCR initialized successfully");
    return reinterpret_cast<jlong>(wrapper);
}

JNIEXPORT jobjectArray JNICALL
Java_com_lingualive_engine_ocr_PaddleOCR_nativeRecognize(
    JNIEnv* env, jobject thiz, jlong context,
    jbyteArray image_data, jint width, jint height) {

    auto* wrapper = reinterpret_cast<lingualive::OCRWrapper*>(context);
    if (!wrapper || !wrapper->isReady()) {
        LOGE("OCR not ready");
        return nullptr;
    }

    // Get image bytes
    jsize data_len = env->GetArrayLength(image_data);
    jbyte* data = env->GetByteArrayElements(image_data, nullptr);
    if (!data) return nullptr;

    int channels = data_len / (width * height);
    if (channels < 1) channels = 3;

    // Run OCR
    auto results = wrapper->recognize(
        reinterpret_cast<const uint8_t*>(data),
        width, height, channels
    );
    env->ReleaseByteArrayElements(image_data, data, JNI_ABORT);

    if (results.empty()) return nullptr;

    // Convert results to String array: "text|confidence|x1,y1,x2,y2,x3,y3,x4,y4"
    jclass stringClass = env->FindClass("java/lang/String");
    jobjectArray resultArray = env->NewObjectArray(
        static_cast<jsize>(results.size()), stringClass, nullptr
    );

    for (size_t i = 0; i < results.size(); i++) {
        const auto& r = results[i];
        std::ostringstream oss;
        oss << r.text << "|" << r.confidence << "|";
        for (int j = 0; j < 8; j++) {
            if (j > 0) oss << ",";
            oss << r.box[j];
        }
        jstring jstr = env->NewStringUTF(oss.str().c_str());
        env->SetObjectArrayElement(resultArray, static_cast<jsize>(i), jstr);
        env->DeleteLocalRef(jstr);
    }

    LOGI("OCR returned %zu results", results.size());
    return resultArray;
}

JNIEXPORT void JNICALL
Java_com_lingualive_engine_ocr_PaddleOCR_nativeRelease(
    JNIEnv* env, jobject thiz, jlong context) {

    auto* wrapper = reinterpret_cast<lingualive::OCRWrapper*>(context);
    if (wrapper) {
        wrapper->release();
        delete wrapper;
        LOGI("PaddleOCR released");
    }
}

} // extern "C"

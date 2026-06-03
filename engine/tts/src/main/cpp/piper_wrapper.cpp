#include "piper_wrapper.h"
#include <android/log.h>
#include <fstream>
#include <sstream>
#include <cmath>

#define TAG "LinguaLive_Piper"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

#ifdef HAS_ONNXRUNTIME
#include "onnxruntime_cxx_api.h"
#endif

#ifdef HAS_PIPER_PHONEMIZE
#include "phonemize.h"
#include "phoneme_ids.h"
#endif

namespace lingualive {

struct PiperWrapper::Impl {
#ifdef HAS_ONNXRUNTIME
    Ort::Env env{ORT_LOGGING_LEVEL_WARNING, "piper"};
    Ort::SessionOptions session_options;
    std::unique_ptr<Ort::Session> session;
#endif
    int sample_rate = 22050;
};

PiperWrapper::PiperWrapper() : impl_(std::make_unique<Impl>()) {}

PiperWrapper::~PiperWrapper() {
    release();
}

bool PiperWrapper::initialize(const PiperConfig& config) {
    if (initialized_) return true;

    config_ = config;
    LOGI("Initializing Piper TTS from: %s", config.model_path.c_str());

#ifdef HAS_ONNXRUNTIME
    try {
        impl_->session_options.SetIntraOpNumThreads(2);
        impl_->session_options.SetGraphOptimizationLevel(
            GraphOptimizationLevel::ORT_ENABLE_ALL
        );

        impl_->session = std::make_unique<Ort::Session>(
            impl_->env,
            config.model_path.c_str(),
            impl_->session_options
        );

        impl_->sample_rate = config.sample_rate;
        initialized_ = true;
        LOGI("Piper TTS initialized, sample_rate=%d", impl_->sample_rate);
        return true;
    } catch (const Ort::Exception& e) {
        LOGE("ONNX Runtime error: %s", e.what());
        return false;
    }
#else
    LOGE("ONNX Runtime not available");
    return false;
#endif
}

std::vector<int16_t> PiperWrapper::synthesize(const std::string& text) {
    std::vector<int16_t> audio_output;
    if (!initialized_ || text.empty()) return audio_output;

#ifdef HAS_ONNXRUNTIME
    try {
        // Convert text to phoneme IDs
        std::vector<int64_t> phoneme_ids = textToPhonemeIds(text);
        if (phoneme_ids.empty()) return audio_output;

        auto memory_info = Ort::MemoryInfo::CreateCpu(
            OrtArenaAllocator, OrtMemTypeDefault
        );

        // Input tensor: phoneme IDs [1, phoneme_count]
        std::vector<int64_t> input_shape = {1, static_cast<int64_t>(phoneme_ids.size())};
        auto input_tensor = Ort::Value::CreateTensor<int64_t>(
            memory_info, phoneme_ids.data(), phoneme_ids.size(),
            input_shape.data(), input_shape.size()
        );

        // Input lengths [1]
        std::vector<int64_t> input_lengths = {static_cast<int64_t>(phoneme_ids.size())};
        std::vector<int64_t> lengths_shape = {1};
        auto lengths_tensor = Ort::Value::CreateTensor<int64_t>(
            memory_info, input_lengths.data(), input_lengths.size(),
            lengths_shape.data(), lengths_shape.size()
        );

        // Scales [3]: noise_scale, length_scale, noise_w
        std::vector<float> scales = {
            config_.noise_scale,
            config_.length_scale,
            config_.noise_w
        };
        std::vector<int64_t> scales_shape = {3};
        auto scales_tensor = Ort::Value::CreateTensor<float>(
            memory_info, scales.data(), scales.size(),
            scales_shape.data(), scales_shape.size()
        );

        // Run inference
        const char* input_names[] = {"input", "input_lengths", "scales"};
        const char* output_names[] = {"output"};

        std::vector<Ort::Value> input_tensors;
        input_tensors.push_back(std::move(input_tensor));
        input_tensors.push_back(std::move(lengths_tensor));
        input_tensors.push_back(std::move(scales_tensor));

        auto output_tensors = impl_->session->Run(
            Ort::RunOptions{nullptr},
            input_names, input_tensors.data(), input_tensors.size(),
            output_names, 1
        );

        // Get output audio (float PCM)
        auto& output_tensor = output_tensors[0];
        auto output_info = output_tensor.GetTensorTypeAndShapeInfo();
        size_t output_count = output_info.GetElementCount();
        const float* audio_data = output_tensor.GetTensorData<float>();

        // Convert float to int16
        audio_output.resize(output_count);
        for (size_t i = 0; i < output_count; i++) {
            float sample = audio_data[i];
            sample = std::max(-1.0f, std::min(1.0f, sample));
            audio_output[i] = static_cast<int16_t>(sample * 32767.0f);
        }

        LOGI("Synthesized %zu samples", output_count);
    } catch (const Ort::Exception& e) {
        LOGE("TTS inference failed: %s", e.what());
    }
#endif

    return audio_output;
}

std::vector<int64_t> PiperWrapper::textToPhonemeIds(const std::string& text) {
    std::vector<int64_t> ids;

#ifdef HAS_PIPER_PHONEMIZE
    // Use piper-phonemize to convert text to phoneme IDs
    piper::eSpeakConfig espeak_config;
    espeak_config.data_path = config_.espeak_data_path;

    piper::PhonemeConfig phoneme_config;
    std::vector<std::vector<piper::Phoneme>> sentences;

    piper::phonemize(text, espeak_config, phoneme_config, sentences);

    // Convert phonemes to IDs with padding
    ids.push_back(0); // BOS / pad
    for (auto& sentence : sentences) {
        for (auto& phoneme : sentence) {
            ids.push_back(static_cast<int64_t>(phoneme));
            ids.push_back(0); // inter-phoneme pad
        }
    }
    ids.push_back(0); // EOS / pad
#else
    // Fallback: simple character-to-id mapping for basic operation
    ids.push_back(0);
    for (char c : text) {
        ids.push_back(static_cast<int64_t>(c));
        ids.push_back(0);
    }
    ids.push_back(0);
#endif

    return ids;
}

int PiperWrapper::getSampleRate() const {
    return config_.sample_rate;
}

void PiperWrapper::release() {
    if (!initialized_) return;
#ifdef HAS_ONNXRUNTIME
    impl_->session.reset();
#endif
    initialized_ = false;
    LOGI("Piper TTS released");
}

bool PiperWrapper::isReady() const {
    return initialized_;
}

} // namespace lingualive

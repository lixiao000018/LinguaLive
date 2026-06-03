#pragma once

#include <string>
#include <vector>
#include <memory>
#include <cstdint>

namespace lingualive {

struct PiperConfig {
    std::string model_path;
    std::string espeak_data_path;
    int sample_rate = 22050;
    int speaker_id = 0;
    float length_scale = 1.0f;   // speed: lower = faster
    float noise_scale = 0.667f;
    float noise_w = 0.8f;
};

class PiperWrapper {
public:
    PiperWrapper();
    ~PiperWrapper();

    bool initialize(const PiperConfig& config);
    std::vector<int16_t> synthesize(const std::string& text);
    int getSampleRate() const;
    void release();
    bool isReady() const;

private:
    std::vector<int64_t> textToPhonemeIds(const std::string& text);

    struct Impl;
    std::unique_ptr<Impl> impl_;
    bool initialized_ = false;
    PiperConfig config_;
};

} // namespace lingualive

#pragma once

#include <string>
#include <vector>
#include <memory>

namespace lingualive {

struct OCRResult {
    std::string text;
    float confidence;
    // Bounding box: x1,y1, x2,y2, x3,y3, x4,y4 (4 corners)
    float box[8];
};

class OCRWrapper {
public:
    OCRWrapper();
    ~OCRWrapper();

    bool initialize(const std::string& model_dir);
    std::vector<OCRResult> recognize(const uint8_t* image_data,
                                     int width, int height, int channels);
    void release();
    bool isReady() const;

private:
    struct Impl;
    std::unique_ptr<Impl> impl_;
    bool initialized_ = false;

    std::vector<std::vector<float>> detectText(const uint8_t* data, int w, int h, int c);
    std::string recognizeText(const uint8_t* data, int w, int h, int c,
                             const std::vector<float>& box, float& confidence);
    std::vector<uint8_t> cropAndResize(const uint8_t* data, int w, int h, int c,
                                       const std::vector<float>& box,
                                       int target_h, int target_w);
    void normalizeImage(const uint8_t* data, int size, std::vector<float>& output);
};

} // namespace lingualive

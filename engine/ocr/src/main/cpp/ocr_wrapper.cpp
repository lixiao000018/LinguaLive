#include "ocr_wrapper.h"
#include <android/log.h>
#include <fstream>
#include <algorithm>
#include <cmath>
#include <numeric>

#define TAG "LinguaLive_OCR"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

#ifdef HAS_PADDLE_LITE
#include "paddle_api.h"
#include "paddle_use_ops.h"
#include "paddle_use_kernels.h"
#endif

namespace lingualive {

struct OCRWrapper::Impl {
#ifdef HAS_PADDLE_LITE
    std::shared_ptr<paddle::lite_api::PaddlePredictor> det_predictor;
    std::shared_ptr<paddle::lite_api::PaddlePredictor> cls_predictor;
    std::shared_ptr<paddle::lite_api::PaddlePredictor> rec_predictor;
#endif
    std::vector<std::string> label_list;
    std::string model_dir;
};

OCRWrapper::OCRWrapper() : impl_(std::make_unique<Impl>()) {}

OCRWrapper::~OCRWrapper() {
    release();
}

bool OCRWrapper::initialize(const std::string& model_dir) {
    if (initialized_) return true;

    impl_->model_dir = model_dir;
    LOGI("Initializing PaddleOCR from: %s", model_dir.c_str());

#ifdef HAS_PADDLE_LITE
    try {
        // Load detection model
        paddle::lite_api::MobileConfig det_config;
        det_config.set_model_from_file(model_dir + "/det_model.nb");
        det_config.set_threads(4);
        det_config.set_power_mode(paddle::lite_api::PowerMode::LITE_POWER_HIGH);
        impl_->det_predictor = paddle::lite_api::CreatePaddlePredictor(det_config);

        // Load classification model
        paddle::lite_api::MobileConfig cls_config;
        cls_config.set_model_from_file(model_dir + "/cls_model.nb");
        cls_config.set_threads(4);
        impl_->cls_predictor = paddle::lite_api::CreatePaddlePredictor(cls_config);

        // Load recognition model
        paddle::lite_api::MobileConfig rec_config;
        rec_config.set_model_from_file(model_dir + "/rec_model.nb");
        rec_config.set_threads(4);
        impl_->rec_predictor = paddle::lite_api::CreatePaddlePredictor(rec_config);

        // Load label dictionary
        std::string dict_path = model_dir + "/ppocr_keys_v1.txt";
        std::ifstream dict_file(dict_path);
        if (dict_file.is_open()) {
            std::string line;
            impl_->label_list.push_back("#"); // blank token
            while (std::getline(dict_file, line)) {
                impl_->label_list.push_back(line);
            }
            impl_->label_list.push_back(" "); // space token
            LOGI("Loaded %zu labels", impl_->label_list.size());
        } else {
            LOGE("Failed to load dictionary: %s", dict_path.c_str());
            return false;
        }

        initialized_ = true;
        LOGI("PaddleOCR initialized successfully");
        return true;
    } catch (const std::exception& e) {
        LOGE("Failed to initialize PaddleOCR: %s", e.what());
        return false;
    }
#else
    LOGE("Paddle-Lite not available");
    return false;
#endif
}

std::vector<OCRResult> OCRWrapper::recognize(const uint8_t* image_data,
                                              int width, int height, int channels) {
    std::vector<OCRResult> results;
    if (!initialized_) return results;

#ifdef HAS_PADDLE_LITE
    // Step 1: Text detection
    auto boxes = detectText(image_data, width, height, channels);
    if (boxes.empty()) return results;

    LOGI("Detected %zu text regions", boxes.size());

    // Step 2: For each detected box, recognize text
    for (auto& box : boxes) {
        float confidence = 0.0f;
        std::string text = recognizeText(image_data, width, height, channels,
                                         box, confidence);
        if (!text.empty() && confidence > 0.5f) {
            OCRResult result;
            result.text = text;
            result.confidence = confidence;
            for (int i = 0; i < 8 && i < static_cast<int>(box.size()); i++) {
                result.box[i] = box[i];
            }
            results.push_back(result);
        }
    }
#endif

    return results;
}

std::vector<std::vector<float>> OCRWrapper::detectText(
    const uint8_t* data, int w, int h, int c) {

    std::vector<std::vector<float>> boxes;

#ifdef HAS_PADDLE_LITE
    // Resize to detection input size
    int det_h = 960;
    int det_w = static_cast<int>(static_cast<float>(w) / h * det_h);
    det_w = (det_w / 32) * 32; // align to 32

    // Prepare input tensor
    auto input = impl_->det_predictor->GetInput(0);
    input->Resize({1, 3, det_h, det_w});
    auto* input_data = input->mutable_data<float>();

    // Normalize and fill input (mean=[0.485,0.456,0.406], std=[0.229,0.224,0.225])
    float mean[] = {0.485f, 0.456f, 0.406f};
    float std_val[] = {0.229f, 0.224f, 0.225f};
    float scale_h = static_cast<float>(det_h) / h;
    float scale_w = static_cast<float>(det_w) / w;

    for (int ch = 0; ch < 3; ch++) {
        for (int y = 0; y < det_h; y++) {
            for (int x = 0; x < det_w; x++) {
                int src_y = std::min(static_cast<int>(y / scale_h), h - 1);
                int src_x = std::min(static_cast<int>(x / scale_w), w - 1);
                int src_idx = (src_y * w + src_x) * c + ch;
                float pixel = data[src_idx] / 255.0f;
                input_data[ch * det_h * det_w + y * det_w + x] =
                    (pixel - mean[ch]) / std_val[ch];
            }
        }
    }

    // Run detection
    impl_->det_predictor->Run();

    // Parse output (probability map)
    auto output = impl_->det_predictor->GetOutput(0);
    auto output_shape = output->shape();
    int out_h = output_shape[2];
    int out_w = output_shape[3];
    const float* output_data = output->data<float>();

    // Threshold and find contours (simplified)
    float threshold = 0.3f;
    for (int y = 0; y < out_h - 1; y += 16) {
        for (int x = 0; x < out_w - 1; x += 16) {
            // Check if region has text
            float max_val = 0;
            int region_size = std::min(16, out_h - y);
            int region_w = std::min(16, out_w - x);

            for (int dy = 0; dy < region_size; dy++) {
                for (int dx = 0; dx < region_w; dx++) {
                    float val = output_data[(y + dy) * out_w + (x + dx)];
                    max_val = std::max(max_val, val);
                }
            }

            if (max_val > threshold) {
                // Convert back to original image coordinates
                float x1 = x / scale_w;
                float y1 = y / scale_h;
                float x2 = (x + region_w) / scale_w;
                float y2 = (y + region_size) / scale_h;

                std::vector<float> box = {
                    x1, y1, x2, y1, x2, y2, x1, y2
                };
                boxes.push_back(box);
            }
        }
    }
#endif

    return boxes;
}

std::string OCRWrapper::recognizeText(const uint8_t* data, int w, int h, int c,
                                      const std::vector<float>& box,
                                      float& confidence) {
    std::string result;

#ifdef HAS_PADDLE_LITE
    // Crop text region
    int target_h = 48;
    int target_w = 320;
    auto cropped = cropAndResize(data, w, h, c, box, target_h, target_w);
    if (cropped.empty()) return result;

    // Prepare recognition input
    auto input = impl_->rec_predictor->GetInput(0);
    input->Resize({1, 3, target_h, target_w});
    auto* input_data = input->mutable_data<float>();

    float mean[] = {0.5f, 0.5f, 0.5f};
    float std_val[] = {0.5f, 0.5f, 0.5f};

    for (int ch = 0; ch < 3; ch++) {
        for (int y = 0; y < target_h; y++) {
            for (int x = 0; x < target_w; x++) {
                int idx = (y * target_w + x) * 3 + ch;
                float pixel = cropped[idx] / 255.0f;
                input_data[ch * target_h * target_w + y * target_w + x] =
                    (pixel - mean[ch]) / std_val[ch];
            }
        }
    }

    // Run recognition
    impl_->rec_predictor->Run();

    // Parse CTC output
    auto output = impl_->rec_predictor->GetOutput(0);
    auto shape = output->shape();
    int seq_len = shape[1];
    int class_num = shape[2];
    const float* output_data = output->data<float>();

    // CTC decode (greedy)
    int prev_idx = 0;
    float total_conf = 0;
    int char_count = 0;

    for (int t = 0; t < seq_len; t++) {
        // Find max class at this timestep
        int max_idx = 0;
        float max_val = output_data[t * class_num];
        for (int j = 1; j < class_num; j++) {
            float val = output_data[t * class_num + j];
            if (val > max_val) {
                max_val = val;
                max_idx = j;
            }
        }

        // CTC: skip blank and repeated
        if (max_idx != 0 && max_idx != prev_idx) {
            if (max_idx < static_cast<int>(impl_->label_list.size())) {
                result += impl_->label_list[max_idx];
                total_conf += max_val;
                char_count++;
            }
        }
        prev_idx = max_idx;
    }

    confidence = char_count > 0 ? total_conf / char_count : 0.0f;
#endif

    return result;
}

std::vector<uint8_t> OCRWrapper::cropAndResize(const uint8_t* data, int w, int h, int c,
                                                const std::vector<float>& box,
                                                int target_h, int target_w) {
    std::vector<uint8_t> output(target_h * target_w * 3, 0);

    if (box.size() < 8) return output;

    // Simple crop using bounding rect of the 4-point box
    float min_x = std::min({box[0], box[2], box[4], box[6]});
    float max_x = std::max({box[0], box[2], box[4], box[6]});
    float min_y = std::min({box[1], box[3], box[5], box[7]});
    float max_y = std::max({box[1], box[3], box[5], box[7]});

    int crop_x = std::max(0, static_cast<int>(min_x));
    int crop_y = std::max(0, static_cast<int>(min_y));
    int crop_w = std::min(w - crop_x, static_cast<int>(max_x - min_x));
    int crop_h = std::min(h - crop_y, static_cast<int>(max_y - min_y));

    if (crop_w <= 0 || crop_h <= 0) return output;

    // Bilinear resize from crop to target
    float scale_x = static_cast<float>(crop_w) / target_w;
    float scale_y = static_cast<float>(crop_h) / target_h;

    for (int y = 0; y < target_h; y++) {
        for (int x = 0; x < target_w; x++) {
            int src_x = std::min(crop_x + static_cast<int>(x * scale_x), w - 1);
            int src_y = std::min(crop_y + static_cast<int>(y * scale_y), h - 1);
            int src_idx = (src_y * w + src_x) * c;
            int dst_idx = (y * target_w + x) * 3;

            for (int ch = 0; ch < std::min(c, 3); ch++) {
                output[dst_idx + ch] = data[src_idx + ch];
            }
        }
    }

    return output;
}

void OCRWrapper::normalizeImage(const uint8_t* data, int size, std::vector<float>& output) {
    output.resize(size);
    for (int i = 0; i < size; i++) {
        output[i] = (data[i] / 255.0f - 0.5f) / 0.5f;
    }
}

void OCRWrapper::release() {
    if (!initialized_) return;
#ifdef HAS_PADDLE_LITE
    impl_->det_predictor.reset();
    impl_->cls_predictor.reset();
    impl_->rec_predictor.reset();
#endif
    impl_->label_list.clear();
    initialized_ = false;
    LOGI("PaddleOCR released");
}

bool OCRWrapper::isReady() const {
    return initialized_;
}

} // namespace lingualive

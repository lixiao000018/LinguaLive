#pragma once

#include <vector>
#include <cstdint>
#include <cmath>
#include <algorithm>

namespace lingualive {

class AudioUtils {
public:
    static std::vector<float> pcm16ToFloat(const int16_t* data, size_t count) {
        std::vector<float> result(count);
        for (size_t i = 0; i < count; i++) {
            result[i] = static_cast<float>(data[i]) / 32768.0f;
        }
        return result;
    }

    static std::vector<float> resample(const std::vector<float>& input,
                                       int input_rate, int output_rate) {
        if (input_rate == output_rate) return input;

        double ratio = static_cast<double>(output_rate) / input_rate;
        size_t output_size = static_cast<size_t>(input.size() * ratio);
        std::vector<float> output(output_size);

        for (size_t i = 0; i < output_size; i++) {
            double src_idx = i / ratio;
            size_t idx0 = static_cast<size_t>(src_idx);
            size_t idx1 = std::min(idx0 + 1, input.size() - 1);
            double frac = src_idx - idx0;
            output[i] = static_cast<float>(
                input[idx0] * (1.0 - frac) + input[idx1] * frac
            );
        }
        return output;
    }

    static float computeRMS(const float* data, size_t count) {
        if (count == 0) return 0.0f;
        float sum = 0.0f;
        for (size_t i = 0; i < count; i++) {
            sum += data[i] * data[i];
        }
        return std::sqrt(sum / count);
    }

    static bool isSilence(const float* data, size_t count, float threshold = 0.01f) {
        return computeRMS(data, count) < threshold;
    }

    static void applyHighPassFilter(float* data, size_t count, float cutoff = 80.0f,
                                    float sample_rate = 16000.0f) {
        float rc = 1.0f / (2.0f * M_PI * cutoff);
        float dt = 1.0f / sample_rate;
        float alpha = rc / (rc + dt);

        float prev_input = data[0];
        float prev_output = data[0];

        for (size_t i = 1; i < count; i++) {
            float output = alpha * (prev_output + data[i] - prev_input);
            prev_input = data[i];
            prev_output = output;
            data[i] = output;
        }
    }
};

} // namespace lingualive

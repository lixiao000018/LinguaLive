#include "nllb_wrapper.h"
#include <android/log.h>

#define TAG "LinguaLive_NLLB"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

#ifdef HAS_CTRANSLATE2
#include <ctranslate2/translator.h>
#include <sentencepiece_processor.h>
#endif

namespace lingualive {

struct NLLBWrapper::Impl {
#ifdef HAS_CTRANSLATE2
    std::unique_ptr<ctranslate2::Translator> translator;
    std::unique_ptr<sentencepiece::SentencePieceProcessor> sp_processor;
#endif
    std::string model_dir;
};

NLLBWrapper::NLLBWrapper() : impl_(std::make_unique<Impl>()) {}

NLLBWrapper::~NLLBWrapper() {
    release();
}

bool NLLBWrapper::initialize(const std::string& model_dir) {
    if (initialized_) return true;

    impl_->model_dir = model_dir;
    LOGI("Initializing NLLB from: %s", model_dir.c_str());

#ifdef HAS_CTRANSLATE2
    try {
        // Load CTranslate2 model
        ctranslate2::ReplicaPoolConfig pool_config;
        pool_config.num_threads_per_replica = 3;

        impl_->translator = std::make_unique<ctranslate2::Translator>(
            model_dir,
            ctranslate2::Device::CPU,
            ctranslate2::ComputeType::DEFAULT,
            std::vector<int>{0},
            false,
            pool_config
        );

        // Load SentencePiece tokenizer
        std::string sp_path = model_dir + "/sentencepiece.model";
        impl_->sp_processor = std::make_unique<sentencepiece::SentencePieceProcessor>();
        auto status = impl_->sp_processor->Load(sp_path);
        if (!status.ok()) {
            LOGE("Failed to load SentencePiece model: %s", status.ToString().c_str());
            return false;
        }

        initialized_ = true;
        LOGI("NLLB initialized successfully");
        return true;
    } catch (const std::exception& e) {
        LOGE("Failed to initialize NLLB: %s", e.what());
        return false;
    }
#else
    LOGE("CTranslate2 not available - built without HAS_CTRANSLATE2");
    return false;
#endif
}

std::string NLLBWrapper::translate(const std::string& text,
                                   const std::string& source_lang,
                                   const std::string& target_lang) {
    return translateInternal(text, source_lang, target_lang, false);
}

std::string NLLBWrapper::translateFast(const std::string& text,
                                       const std::string& source_lang,
                                       const std::string& target_lang) {
    return translateInternal(text, source_lang, target_lang, true);
}

std::string NLLBWrapper::translateInternal(const std::string& text,
                                           const std::string& source_lang,
                                           const std::string& target_lang,
                                           bool fast_mode) {
    if (!initialized_ || text.empty()) return "";

#ifdef HAS_CTRANSLATE2
    try {
        // Tokenize input
        std::vector<std::string> tokens = tokenize(text);

        // Match the NLLB tokenizer format expected by CTranslate2:
        // sentence pieces followed by EOS and the source language code.
        tokens.push_back("</s>");
        tokens.push_back(source_lang);

        // NLLB uses the raw target language code as the decoder prefix.
        std::vector<std::string> target_prefix = {target_lang};

        // Translate
        ctranslate2::TranslationOptions options;
        options.beam_size = fast_mode ? 1 : 2;
        options.max_decoding_length = fast_mode ? 100 : 200;
        options.repetition_penalty = 1.2f;
        options.no_repeat_ngram_size = 3;
        options.length_penalty = fast_mode ? 0.7f : 0.8f;

        std::vector<std::vector<std::string>> batch_input = {tokens};
        std::vector<std::vector<std::string>> batch_prefix = {target_prefix};

        auto results = impl_->translator->translate_batch(
            batch_input, batch_prefix, options
        );

        if (results.empty() || results[0].hypotheses.empty()) {
            return "";
        }

        // Get best hypothesis and detokenize
        auto& output_tokens = results[0].hypotheses[0];

        // Remove decoder prefix and control tokens before detokenizing.
        std::vector<std::string> clean_tokens;
        for (const auto& token : output_tokens) {
            if (token == target_lang || token == source_lang || token == "</s>" || token == "<s>") {
                continue;
            }
            clean_tokens.push_back(token);
        }

        std::string result = detokenize(clean_tokens);
        LOGI("Translation complete: %zu input chars -> %zu output chars", text.size(), result.size());
        return result;
    } catch (const std::exception& e) {
        LOGE("Translation failed: %s", e.what());
        return "";
    }
#else
    return "";
#endif
}

std::vector<std::string> NLLBWrapper::tokenize(const std::string& text) {
    std::vector<std::string> tokens;
#ifdef HAS_CTRANSLATE2
    if (impl_->sp_processor) {
        impl_->sp_processor->Encode(text, &tokens);
    }
#endif
    return tokens;
}

std::string NLLBWrapper::detokenize(const std::vector<std::string>& tokens) {
    std::string result;
#ifdef HAS_CTRANSLATE2
    if (impl_->sp_processor) {
        impl_->sp_processor->Decode(tokens, &result);
    }
#endif
    return result;
}

void NLLBWrapper::release() {
    if (!initialized_) return;
#ifdef HAS_CTRANSLATE2
    impl_->translator.reset();
    impl_->sp_processor.reset();
#endif
    initialized_ = false;
    LOGI("NLLB released");
}

bool NLLBWrapper::isReady() const {
    return initialized_;
}

} // namespace lingualive

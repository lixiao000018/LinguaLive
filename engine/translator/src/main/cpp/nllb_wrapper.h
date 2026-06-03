#pragma once

#include <string>
#include <vector>
#include <memory>

namespace lingualive {

class NLLBWrapper {
public:
    NLLBWrapper();
    ~NLLBWrapper();

    bool initialize(const std::string& model_dir);
    std::string translate(const std::string& text,
                         const std::string& source_lang,
                         const std::string& target_lang);
    // Fast path for partial/incomplete text: greedy decoding, shorter output
    std::string translateFast(const std::string& text,
                             const std::string& source_lang,
                             const std::string& target_lang);
    void release();
    bool isReady() const;

private:
    std::string translateInternal(const std::string& text,
                                  const std::string& source_lang,
                                  const std::string& target_lang,
                                  bool fast_mode);
    std::vector<std::string> tokenize(const std::string& text);
    std::string detokenize(const std::vector<std::string>& tokens);

    struct Impl;
    std::unique_ptr<Impl> impl_;
    bool initialized_ = false;
};

} // namespace lingualive

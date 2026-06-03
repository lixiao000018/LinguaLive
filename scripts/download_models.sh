#!/bin/bash
# LinguaLive - Download pre-converted models directly via curl
# Avoids Python proxy issues by using curl for all downloads

set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(dirname "$SCRIPT_DIR")"
MODELS_DIR="$PROJECT_DIR/models"

# Unset proxy for this script to avoid local proxy issues
unset http_proxy https_proxy HTTP_PROXY HTTPS_PROXY ALL_PROXY all_proxy

echo "============================================"
echo "  LinguaLive Model Downloader (Direct)"
echo "============================================"
echo ""

mkdir -p "$MODELS_DIR"

# ============================================
# 1. NLLB-200-distilled-600M (pre-converted CT2 INT8)
# ============================================
echo "[1/5] NLLB-200 Distilled 600M (CT2 INT8)..."
NLLB_DIR="$MODELS_DIR/nllb"
mkdir -p "$NLLB_DIR"
NLLB_REPO="https://huggingface.co/JustFrederik/nllb-200-distilled-600M-ct2-int8/resolve/main"

if [ ! -f "$NLLB_DIR/model.bin" ]; then
    echo "  Downloading pre-converted model from HuggingFace..."

    for f in model.bin config.json; do
        if [ ! -f "$NLLB_DIR/$f" ]; then
            echo "    $f..."
            curl -L --progress-bar -o "$NLLB_DIR/$f" "$NLLB_REPO/$f"
        fi
    done

    echo "  NLLB model ready!"
else
    echo "  Already exists, skipping."
fi

# shared vocabulary (sentencepiece). CTranslate2 falls back to .txt when .json is absent.
if [ ! -f "$NLLB_DIR/shared_vocabulary.txt" ]; then
    echo "  Downloading shared vocabulary..."
    curl -L -s -o "$NLLB_DIR/shared_vocabulary.txt" "$NLLB_REPO/shared_vocabulary.txt" 2>/dev/null || true
fi

for stale_json in vocabulary.json shared_vocabulary.json; do
    if [ -f "$NLLB_DIR/$stale_json" ] && grep -qx "Entry not found" "$NLLB_DIR/$stale_json"; then
        echo "  Removing invalid $stale_json placeholder."
        rm -f "$NLLB_DIR/$stale_json"
    fi
done

# Also need sentencepiece model for tokenization
if [ ! -f "$NLLB_DIR/sentencepiece.model" ]; then
    echo "  Downloading sentencepiece tokenizer..."
    curl -L -s -o "$NLLB_DIR/sentencepiece.model" \
        "https://huggingface.co/facebook/nllb-200-distilled-600M/resolve/main/sentencepiece.bpe.model" || true
fi

# ============================================
# 2. SenseVoiceSmall (sherpa-onnx INT8)
# ============================================
echo ""
echo "[2/5] SenseVoiceSmall (sherpa-onnx INT8)..."
SENSEVOICE_DIR="$MODELS_DIR/sensevoice"
SENSEVOICE_URL="https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-sense-voice-zh-en-ja-ko-yue-int8-2025-09-09.tar.bz2"
mkdir -p "$SENSEVOICE_DIR"

if [ ! -f "$SENSEVOICE_DIR/model.int8.onnx" ] || [ ! -f "$SENSEVOICE_DIR/tokens.txt" ]; then
    echo "  Downloading SenseVoiceSmall int8 (~260MB)..."
    curl -L --progress-bar -o /tmp/sensevoice-int8.tar.bz2 "$SENSEVOICE_URL"
    rm -rf /tmp/sensevoice-int8
    mkdir -p /tmp/sensevoice-int8
    tar -xjf /tmp/sensevoice-int8.tar.bz2 -C /tmp/sensevoice-int8 --strip-components=1
    cp -R /tmp/sensevoice-int8/. "$SENSEVOICE_DIR/"
    rm -rf /tmp/sensevoice-int8 /tmp/sensevoice-int8.tar.bz2
    echo "  SenseVoice model ready!"
else
    echo "  Already exists, skipping."
fi

# ============================================
# 3. Whisper Base (GGML, ~142MB)
# ============================================
echo ""
echo "[3/5] Whisper Base (ggml fallback)..."
WHISPER_DIR="$MODELS_DIR/whisper"
mkdir -p "$WHISPER_DIR"

if [ ! -f "$WHISPER_DIR/ggml-base.bin" ]; then
    echo "  Downloading ggml-base.bin (~142MB)..."
    curl -L --progress-bar -o "$WHISPER_DIR/ggml-base.bin" \
        "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-base.bin"
    echo "  Whisper model ready!"
else
    echo "  Already exists, skipping."
fi

# ============================================
# 4. Piper TTS (ONNX voices)
# ============================================
echo ""
echo "[4/5] Piper TTS voices..."
PIPER_DIR="$MODELS_DIR/piper"
mkdir -p "$PIPER_DIR"

PIPER_BASE="https://huggingface.co/rhasspy/piper-voices/resolve/main"

if [ ! -f "$PIPER_DIR/en_US-lessac-medium.onnx" ]; then
    echo "  Downloading English voice..."
    curl -L --progress-bar -o "$PIPER_DIR/en_US-lessac-medium.onnx" \
        "$PIPER_BASE/en/en_US/lessac/medium/en_US-lessac-medium.onnx"
    curl -L -s -o "$PIPER_DIR/en_US-lessac-medium.onnx.json" \
        "$PIPER_BASE/en/en_US/lessac/medium/en_US-lessac-medium.onnx.json"
fi

if [ ! -f "$PIPER_DIR/zh_CN-huayan-medium.onnx" ]; then
    echo "  Downloading Chinese voice..."
    curl -L --progress-bar -o "$PIPER_DIR/zh_CN-huayan-medium.onnx" \
        "$PIPER_BASE/zh/zh_CN/huayan/medium/zh_CN-huayan-medium.onnx"
    curl -L -s -o "$PIPER_DIR/zh_CN-huayan-medium.onnx.json" \
        "$PIPER_BASE/zh/zh_CN/huayan/medium/zh_CN-huayan-medium.onnx.json"
fi

if [ ! -d "$PIPER_DIR/espeak-ng-data/lang" ]; then
    echo "  Downloading espeak-ng data..."
    curl -L --progress-bar -o /tmp/espeak-ng-data.tar.gz \
        "https://github.com/rhasspy/piper/releases/download/2023.11.14-2/espeak-ng-data.tar.gz"
    tar -xzf /tmp/espeak-ng-data.tar.gz -C "$PIPER_DIR/"
    rm -f /tmp/espeak-ng-data.tar.gz
fi
echo "  Piper TTS ready!"

# ============================================
# 5. PaddleOCR v4 Mobile
# ============================================
echo ""
echo "[5/5] PaddleOCR v4 models..."
OCR_DIR="$MODELS_DIR/paddleocr"
mkdir -p "$OCR_DIR"

PADDLE_BASE="https://paddleocr.bj.bcebos.com/PP-OCRv4/chinese"

if [ ! -d "$OCR_DIR/ch_PP-OCRv4_det_slim_infer" ]; then
    echo "  Downloading detection model..."
    curl -L --progress-bar -o /tmp/ocr_det.tar "${PADDLE_BASE}/ch_PP-OCRv4_det_slim_infer.tar"
    tar -xf /tmp/ocr_det.tar -C "$OCR_DIR/"
    rm -f /tmp/ocr_det.tar
fi

if [ ! -d "$OCR_DIR/ch_PP-OCRv4_rec_slim_infer" ]; then
    echo "  Downloading recognition model..."
    curl -L --progress-bar -o /tmp/ocr_rec.tar "${PADDLE_BASE}/ch_PP-OCRv4_rec_slim_infer.tar"
    tar -xf /tmp/ocr_rec.tar -C "$OCR_DIR/"
    rm -f /tmp/ocr_rec.tar
fi

if [ ! -d "$OCR_DIR/ch_ppocr_mobile_v2.0_cls_slim_infer" ]; then
    echo "  Downloading classification model..."
    curl -L --progress-bar -o /tmp/ocr_cls.tar \
        "https://paddleocr.bj.bcebos.com/dygraph_v2.0/ch/ch_ppocr_mobile_v2.0_cls_slim_infer.tar"
    tar -xf /tmp/ocr_cls.tar -C "$OCR_DIR/"
    rm -f /tmp/ocr_cls.tar
fi

if [ ! -f "$OCR_DIR/ppocr_keys_v1.txt" ]; then
    echo "  Downloading character dictionary..."
    curl -L -s -o "$OCR_DIR/ppocr_keys_v1.txt" \
        "https://raw.githubusercontent.com/PaddlePaddle/PaddleOCR/release/2.7/ppocr/utils/ppocr_keys_v1.txt"
fi
echo "  PaddleOCR ready!"

# ============================================
# Summary
# ============================================
echo ""
echo "============================================"
echo "  Download complete!"
echo "============================================"
echo ""
du -sh "$MODELS_DIR"/*/
echo ""
echo "Total:"
du -sh "$MODELS_DIR"
echo ""
echo "Next: ./scripts/push_models.sh"

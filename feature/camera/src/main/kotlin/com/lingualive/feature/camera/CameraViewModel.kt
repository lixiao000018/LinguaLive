package com.lingualive.feature.camera

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lingualive.core.model.Language
import com.lingualive.engine.ocr.OCREngine
import com.lingualive.engine.ocr.TextRegion
import com.lingualive.engine.translator.TranslatorEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TranslatedRegion(
    val originalText: String,
    val translatedText: String,
    val boundingBox: FloatArray,
    val confidence: Float
)

data class CameraTranslationState(
    val isProcessing: Boolean = false,
    val regions: List<TranslatedRegion> = emptyList(),
    val sourceLanguage: Language = Language.English,
    val targetLanguage: Language = Language.Chinese,
    val isFlashOn: Boolean = false,
    val capturedImagePath: String? = null,
    val error: String? = null,
    val fps: Int = 0
)

class CameraViewModel(
    private val ocrEngine: OCREngine,
    private val translatorEngine: TranslatorEngine
) : ViewModel() {

    private val _state = MutableStateFlow(CameraTranslationState())
    val state: StateFlow<CameraTranslationState> = _state.asStateFlow()

    private var frameJob: Job? = null
    private var lastFrameTime = 0L
    private var frameCount = 0

    fun processFrame(
        imageData: ByteArray,
        width: Int,
        height: Int,
        rotation: Int
    ) {
        if (_state.value.isProcessing) return

        frameJob?.cancel()
        frameJob = viewModelScope.launch {
            _state.update { it.copy(isProcessing = true) }

            try {
                if (!ocrEngine.isReady()) {
                    _state.update { it.copy(isProcessing = false, error = "OCR model not loaded") }
                    return@launch
                }

                val textRegions = ocrEngine.recognize(imageData, width, height)

                if (textRegions.isEmpty()) {
                    _state.update { it.copy(isProcessing = false, regions = emptyList()) }
                    return@launch
                }

                if (!translatorEngine.isReady()) {
                    _state.update { it.copy(isProcessing = false, error = "Translation model not loaded") }
                    return@launch
                }

                val translatedRegions = textRegions
                    .filter { it.confidence > 0.5f }
                    .map { region ->
                        val translated = translatorEngine.translate(
                            text = region.text,
                            source = _state.value.sourceLanguage,
                            target = _state.value.targetLanguage
                        )
                        TranslatedRegion(
                            originalText = region.text,
                            translatedText = translated,
                            boundingBox = region.boundingBox,
                            confidence = region.confidence
                        )
                    }

                updateFps()
                _state.update {
                    it.copy(isProcessing = false, regions = translatedRegions, error = null)
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(isProcessing = false, error = e.message)
                }
            }
        }
    }

    fun processImage(imageData: ByteArray, width: Int, height: Int) {
        viewModelScope.launch {
            _state.update { it.copy(isProcessing = true) }
            try {
                val textRegions = ocrEngine.recognize(imageData, width, height)
                val translatedRegions = textRegions.map { region ->
                    val translated = translatorEngine.translate(
                        text = region.text,
                        source = _state.value.sourceLanguage,
                        target = _state.value.targetLanguage
                    )
                    TranslatedRegion(
                        originalText = region.text,
                        translatedText = translated,
                        boundingBox = region.boundingBox,
                        confidence = region.confidence
                    )
                }
                _state.update { it.copy(isProcessing = false, regions = translatedRegions) }
            } catch (e: Exception) {
                _state.update { it.copy(isProcessing = false, error = e.message) }
            }
        }
    }

    fun toggleFlash() {
        _state.update { it.copy(isFlashOn = !it.isFlashOn) }
    }

    fun setLanguages(source: Language, target: Language) {
        _state.update { it.copy(sourceLanguage = source, targetLanguage = target) }
    }

    private fun updateFps() {
        val now = System.currentTimeMillis()
        frameCount++
        if (now - lastFrameTime >= 1000) {
            _state.update { it.copy(fps = frameCount) }
            frameCount = 0
            lastFrameTime = now
        }
    }

    override fun onCleared() {
        super.onCleared()
        frameJob?.cancel()
    }
}

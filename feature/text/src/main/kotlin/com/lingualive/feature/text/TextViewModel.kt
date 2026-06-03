package com.lingualive.feature.text

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lingualive.core.model.Language
import com.lingualive.core.model.Translation
import com.lingualive.core.model.TranslationMode
import com.lingualive.engine.translator.TranslatorEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TextTranslationState(
    val inputText: String = "",
    val translatedText: String = "",
    val isTranslating: Boolean = false,
    val sourceLanguage: Language = Language.Chinese,
    val targetLanguage: Language = Language.English,
    val error: String? = null,
    val characterCount: Int = 0
)

class TextViewModel(
    private val translatorEngine: TranslatorEngine
) : ViewModel() {

    private val _state = MutableStateFlow(TextTranslationState())
    val state: StateFlow<TextTranslationState> = _state.asStateFlow()

    private var translateJob: Job? = null
    private val debounceMs = 500L

    fun onInputChanged(text: String) {
        _state.update { it.copy(inputText = text, characterCount = text.length) }
        debounceTranslate(text)
    }

    fun onClearInput() {
        _state.update {
            it.copy(inputText = "", translatedText = "", characterCount = 0, error = null)
        }
        translateJob?.cancel()
    }

    fun onSwapLanguages() {
        _state.update {
            val newSource = it.targetLanguage
            val newTarget = it.sourceLanguage
            it.copy(
                sourceLanguage = newSource,
                targetLanguage = newTarget,
                inputText = it.translatedText,
                translatedText = it.inputText
            )
        }
    }

    fun setSourceLanguage(language: Language) {
        _state.update { it.copy(sourceLanguage = language) }
        retranslate()
    }

    fun setTargetLanguage(language: Language) {
        _state.update { it.copy(targetLanguage = language) }
        retranslate()
    }

    fun translateClipboard(text: String) {
        _state.update { it.copy(inputText = text, characterCount = text.length) }
        performTranslation(text)
    }

    private fun debounceTranslate(text: String) {
        translateJob?.cancel()
        if (text.isBlank()) {
            _state.update { it.copy(translatedText = "", isTranslating = false) }
            return
        }
        translateJob = viewModelScope.launch {
            delay(debounceMs)
            performTranslation(text)
        }
    }

    private fun retranslate() {
        val text = _state.value.inputText
        if (text.isNotBlank()) {
            performTranslation(text)
        }
    }

    private fun performTranslation(text: String) {
        translateJob?.cancel()
        translateJob = viewModelScope.launch {
            _state.update { it.copy(isTranslating = true, error = null) }
            try {
                if (!translatorEngine.isReady()) {
                    _state.update {
                        it.copy(isTranslating = false, error = "Translation model not loaded yet")
                    }
                    return@launch
                }
                val result = translatorEngine.translate(
                    text = text,
                    source = _state.value.sourceLanguage,
                    target = _state.value.targetLanguage
                )
                _state.update { it.copy(translatedText = result, isTranslating = false) }
            } catch (e: Exception) {
                _state.update {
                    it.copy(isTranslating = false, error = e.message ?: "Translation failed")
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        translateJob?.cancel()
    }
}

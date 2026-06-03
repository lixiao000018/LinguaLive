package com.lingualive.feature.voice

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lingualive.core.model.Language
import com.lingualive.engine.asr.ASREngine
import com.lingualive.engine.translator.TranslatorEngine
import com.lingualive.engine.tts.TTSEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class VoiceMode { SINGLE, CONVERSATION }

data class VoiceTranslationState(
    val isRecording: Boolean = false,
    val isProcessing: Boolean = false,
    val isLiveTranslating: Boolean = false,
    val isPlaying: Boolean = false,
    val recognizedText: String = "",
    val translatedText: String = "",
    val partialTranslation: String = "",
    val sourceLanguage: Language = Language.Chinese,
    val targetLanguage: Language = Language.English,
    val voiceMode: VoiceMode = VoiceMode.SINGLE,
    val conversationHistory: List<ConversationEntry> = emptyList(),
    val error: String? = null
)

data class ConversationEntry(
    val originalText: String,
    val translatedText: String,
    val language: Language,
    val isSource: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

class VoiceViewModel(
    private val asrEngine: ASREngine,
    private val translatorEngine: TranslatorEngine,
    private val ttsEngine: TTSEngine
) : ViewModel() {

    private val _state = MutableStateFlow(VoiceTranslationState())
    val state: StateFlow<VoiceTranslationState> = _state.asStateFlow()

    private val translationLock = Any()
    private var liveTranslationJob: Job? = null
    private val pendingTranslationSegments = ArrayDeque<String>()
    private var lastTranslatedSource: String = ""
    private var finalizedTranslationSource: String = ""
    private var translationGeneration: Int = 0

    companion object {
        private const val TAG = "LinguaLive_Voice"
    }

    fun startRecording(): Boolean {
        if (!asrEngine.isReady()) {
            _state.update {
                it.copy(
                    isRecording = false,
                    isProcessing = false,
                    error = "Speech model not loaded yet"
                )
            }
            return false
        }

        Log.i(TAG, "Voice recording started")
        resetTranslationPipeline()
        _state.update {
            it.copy(
                isRecording = true,
                isProcessing = false,
                isLiveTranslating = false,
                error = null,
                recognizedText = "",
                translatedText = "",
                partialTranslation = ""
            )
        }

        asrEngine.startStreaming(_state.value.sourceLanguage.code) { segmentText ->
            val segment = segmentText.trim()
            if (segment.isBlank()) return@startStreaming

            Log.i(TAG, "STT segment received: ${segment.take(80)}")
            _state.update {
                it.copy(
                    recognizedText = appendText(it.recognizedText, segment),
                    error = null
                )
            }
            requestLiveTranslation(segment)
        }
        return true
    }

    fun stopRecording() {
        Log.i(TAG, "Voice recording stopped")
        _state.update {
            it.copy(
                isRecording = false,
                isProcessing = false,
                translatedText = appendText(it.translatedText, it.partialTranslation),
                partialTranslation = ""
            )
        }

        viewModelScope.launch {
            try {
                val finalText = asrEngine.finishStreaming().trim()
                if (finalText.isNotBlank()) {
                    Log.i(TAG, "STT final received: ${finalText.take(80)}")
                    val finalSegment = extractNewSegment(_state.value.recognizedText, finalText)
                    if (finalSegment.isNotBlank()) {
                        _state.update {
                            it.copy(
                                recognizedText = appendText(it.recognizedText, finalSegment),
                                error = null
                            )
                        }
                        requestLiveTranslation(finalSegment)
                    } else {
                        finalizeStoppedSessionIfReady()
                    }
                } else {
                    finalizeStoppedSessionIfReady()
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(error = e.message ?: "Speech recognition failed")
                }
            }
        }
    }

    fun cancelRecording(message: String? = null) {
        resetTranslationPipeline()
        asrEngine.stopStreaming()
        _state.update {
            it.copy(
                isRecording = false,
                isProcessing = false,
                isLiveTranslating = false,
                partialTranslation = "",
                error = message
            )
        }
    }

    fun toggleRecording() {
        if (_state.value.isRecording) stopRecording() else startRecording()
    }

    fun setVoiceMode(mode: VoiceMode) {
        _state.update { it.copy(voiceMode = mode) }
    }

    fun setLanguages(source: Language, target: Language) {
        if (_state.value.sourceLanguage == source && _state.value.targetLanguage == target) return
        resetTranslationPipeline()
        _state.update {
            it.copy(
                sourceLanguage = source,
                targetLanguage = target,
                translatedText = "",
                partialTranslation = "",
                isLiveTranslating = false,
                error = null
            )
        }
        val text = _state.value.recognizedText
        if (text.isNotBlank()) requestLiveTranslation(text)
    }

    fun onAudioData(samples: FloatArray) {
        asrEngine.feedAudio(samples)
    }

    private fun requestLiveTranslation(text: String) {
        val normalized = text.trim()
        if (normalized.isBlank()) return

        synchronized(translationLock) {
            pendingTranslationSegments.addLast(normalized)
        }
        ensureLiveTranslationWorker()
    }

    private fun ensureLiveTranslationWorker() {
        synchronized(translationLock) {
            if (liveTranslationJob?.isActive == true) return
            val generation = translationGeneration
            liveTranslationJob = viewModelScope.launch {
                Log.i(TAG, "Live translation worker started")
                runLiveTranslationLoop(generation)
            }
        }
    }

    private suspend fun runLiveTranslationLoop(generation: Int) {
        var allowRestart = true
        try {
            _state.update { it.copy(isLiveTranslating = true, error = null) }
            while (true) {
                val textToTranslate = synchronized(translationLock) {
                    if (pendingTranslationSegments.isEmpty()) null else pendingTranslationSegments.removeFirst()
                } ?: break

                if (!translatorEngine.isReady()) {
                    _state.update {
                        it.copy(
                            isLiveTranslating = false,
                            error = "Translation model not loaded"
                        )
                    }
                    allowRestart = false
                    break
                }

                val source = _state.value.sourceLanguage
                val target = _state.value.targetLanguage
                Log.i(TAG, "Live translation request: ${textToTranslate.take(80)}")
                val translated = translatorEngine.translateFast(
                    text = textToTranslate,
                    source = source,
                    target = target
                )

                if (generation != translationGeneration) return

                synchronized(translationLock) {
                    lastTranslatedSource = textToTranslate
                }
                Log.i(TAG, "Live translation result: ${translated.take(80)}")
                publishLiveTranslation(textToTranslate, translated, source, target)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            allowRestart = false
            _state.update {
                it.copy(
                    isLiveTranslating = false,
                    error = e.message ?: "Translation failed"
                )
            }
        } finally {
            _state.update { it.copy(isLiveTranslating = false) }
            var shouldRestart = false
            synchronized(translationLock) {
                liveTranslationJob = null
                shouldRestart = allowRestart &&
                    pendingTranslationSegments.isNotEmpty() &&
                    generation == translationGeneration
            }
            if (shouldRestart) {
                ensureLiveTranslationWorker()
            } else {
                finalizeStoppedSessionIfReady()
            }
        }
    }

    private fun publishLiveTranslation(
        sourceText: String,
        translatedText: String,
        source: Language,
        target: Language
    ) {
        val shouldFinalize = !_state.value.isRecording
        _state.update {
            if (shouldFinalize) {
                it.copy(
                    translatedText = appendText(
                        appendText(it.translatedText, it.partialTranslation),
                        translatedText
                    ),
                    partialTranslation = "",
                    isProcessing = false,
                    error = null
                )
            } else {
                it.copy(
                    partialTranslation = appendText(it.partialTranslation, translatedText),
                    isProcessing = false,
                    error = null
                )
            }
        }
    }

    private fun resetTranslationPipeline() {
        synchronized(translationLock) {
            translationGeneration += 1
            pendingTranslationSegments.clear()
            lastTranslatedSource = ""
            finalizedTranslationSource = ""
        }
        liveTranslationJob?.cancel()
        liveTranslationJob = null
    }

    private fun finalizeStoppedSessionIfReady() {
        val hasPendingTranslation = synchronized(translationLock) {
            pendingTranslationSegments.isNotEmpty() || liveTranslationJob?.isActive == true
        }
        val current = _state.value
        if (
            current.isRecording ||
            hasPendingTranslation ||
            current.recognizedText.isBlank() ||
            current.translatedText.isBlank() ||
            finalizedTranslationSource == current.recognizedText
        ) return

        finalizedTranslationSource = current.recognizedText
        if (current.voiceMode == VoiceMode.CONVERSATION) {
            val entry = ConversationEntry(
                originalText = current.recognizedText,
                translatedText = current.translatedText,
                language = current.sourceLanguage,
                isSource = true
            )
            _state.update {
                it.copy(conversationHistory = it.conversationHistory + entry)
            }
        }
        playTranslation(current.translatedText, current.targetLanguage.code)
    }

    private fun appendText(existing: String, addition: String): String {
        val current = existing.trim()
        val next = addition.trim()
        if (next.isBlank()) return current
        if (current.isBlank()) return next
        if (current.endsWith(next)) return current

        return if (shouldJoinWithoutSpace(current.last(), next.first())) {
            current + next
        } else {
            "$current $next"
        }
    }

    private fun extractNewSegment(existing: String, candidate: String): String {
        val current = existing.trim()
        val next = candidate.trim()
        if (next.isBlank() || next == current) return ""
        if (current.isBlank()) return next
        if (next.startsWith(current, ignoreCase = true)) {
            return next.drop(current.length).trim()
        }

        val maxOverlap = minOf(current.length, next.length)
        for (length in maxOverlap downTo 1) {
            val currentSuffix = current.substring(current.length - length)
            val nextPrefix = next.substring(0, length)
            if (currentSuffix.equals(nextPrefix, ignoreCase = true)) {
                return next.drop(length).trim()
            }
        }

        return next
    }

    private fun shouldJoinWithoutSpace(left: Char, right: Char): Boolean {
        return isCjk(left) || isCjk(right) || left.isWhitespace() || right.isWhitespace()
    }

    private fun isCjk(char: Char): Boolean {
        val block = Character.UnicodeBlock.of(char)
        return block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS ||
            block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A ||
            block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_B ||
            block == Character.UnicodeBlock.CJK_COMPATIBILITY_IDEOGRAPHS ||
            block == Character.UnicodeBlock.HIRAGANA ||
            block == Character.UnicodeBlock.KATAKANA ||
            block == Character.UnicodeBlock.HANGUL_SYLLABLES
    }

    private fun finalizeTranslation() {
        viewModelScope.launch {
            try {
                val currentState = _state.value
                var finalText = currentState.recognizedText

                if (finalText.isBlank()) {
                    _state.update { it.copy(isProcessing = false) }
                    return@launch
                }

                if (!translatorEngine.isReady()) {
                    _state.update {
                        it.copy(isProcessing = false, error = "Translation model not loaded")
                    }
                    return@launch
                }

                val translated = translatorEngine.translate(
                    text = finalText,
                    source = currentState.sourceLanguage,
                    target = currentState.targetLanguage
                )
                _state.update {
                    it.copy(
                        translatedText = translated,
                        partialTranslation = "",
                        isProcessing = false
                    )
                }

                if (currentState.voiceMode == VoiceMode.CONVERSATION) {
                    val entry = ConversationEntry(
                        originalText = finalText,
                        translatedText = translated,
                        language = currentState.sourceLanguage,
                        isSource = true
                    )
                    _state.update {
                        it.copy(conversationHistory = it.conversationHistory + entry)
                    }
                }

                playTranslation(translated, currentState.targetLanguage.code)
            } catch (e: Exception) {
                _state.update {
                    it.copy(isProcessing = false, error = e.message ?: "Processing failed")
                }
            }
        }
    }

    private fun playTranslation(text: String, languageCode: String) {
        viewModelScope.launch {
            try {
                _state.update { it.copy(isPlaying = true) }
                ttsEngine.synthesize(text, languageCode)
                _state.update { it.copy(isPlaying = false) }
            } catch (_: Exception) {
                _state.update { it.copy(isPlaying = false) }
            }
        }
    }

    fun swapLanguagesForConversation() {
        _state.update {
            it.copy(
                sourceLanguage = it.targetLanguage,
                targetLanguage = it.sourceLanguage
            )
        }
    }

    fun clearConversation() {
        _state.update { it.copy(conversationHistory = emptyList()) }
    }

    override fun onCleared() {
        super.onCleared()
        resetTranslationPipeline()
        asrEngine.stopStreaming()
        asrEngine.release()
        ttsEngine.release()
    }
}

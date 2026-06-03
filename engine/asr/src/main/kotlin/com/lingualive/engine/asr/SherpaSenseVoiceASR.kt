package com.lingualive.engine.asr

import android.util.Log
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineSenseVoiceModelConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class SherpaSenseVoiceASR : ASREngine {

    private var recognizer: OfflineRecognizer? = null
    private var isInitialized = false

    private val recognizerLock = Any()
    private val streamScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var streamJob: Job? = null
    private val streamBuffer = FloatRingBuffer(RING_BUFFER_CAPACITY)
    private var streamCallback: ((String) -> Unit)? = null
    private var streamAudio = FloatArray(0)
    private var lastWindowTranscript = ""
    private var emittedTranscript = ""
    private val streamLock = Any()

    companion object {
        private const val TAG = "LinguaLive_ASR"
        private const val SAMPLE_RATE = 16000
        private const val PROCESS_INTERVAL_MS = 900L
        private const val RING_BUFFER_CAPACITY = SAMPLE_RATE * 30
        private const val MIN_LIVE_SAMPLES = SAMPLE_RATE
        private const val MAX_LIVE_WINDOW_SAMPLES = SAMPLE_RATE * 10
        private const val MAX_SESSION_SAMPLES = SAMPLE_RATE * 90
    }

    override suspend fun initialize(modelPath: String) = withContext(Dispatchers.IO) {
        if (isInitialized) return@withContext

        val modelDir = File(modelPath)
        val modelFile = File(modelDir, "model.int8.onnx")
        val tokensFile = File(modelDir, "tokens.txt")
        if (!modelFile.exists() || !tokensFile.exists()) {
            Log.w(TAG, "SenseVoice model files missing at $modelPath")
            return@withContext
        }

        try {
            val config = OfflineRecognizerConfig(
                featConfig = FeatureConfig(sampleRate = SAMPLE_RATE, featureDim = 80),
                modelConfig = OfflineModelConfig(
                    senseVoice = OfflineSenseVoiceModelConfig(
                        model = modelFile.absolutePath,
                        language = "auto",
                        useInverseTextNormalization = true
                    ),
                    tokens = tokensFile.absolutePath,
                    numThreads = 3,
                    provider = "cpu",
                    modelingUnit = "cjkchar"
                )
            )
            synchronized(recognizerLock) {
                recognizer = OfflineRecognizer(config = config)
                isInitialized = true
            }
            Log.i(TAG, "SenseVoice model loaded successfully")
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to load SenseVoice model", e)
            synchronized(recognizerLock) {
                recognizer?.release()
                recognizer = null
                isInitialized = false
            }
        }
    }

    override suspend fun transcribe(
        audioData: FloatArray,
        languageCode: String
    ): String = withContext(Dispatchers.IO) {
        if (!isInitialized) throw IllegalStateException("ASR not initialized")
        if (audioData.isEmpty()) return@withContext ""

        decodeSamples(audioData, languageCode)
    }

    override fun feedAudio(samples: FloatArray) {
        streamBuffer.add(samples)
    }

    override fun startStreaming(languageCode: String, onResult: (String) -> Unit) {
        if (!isInitialized) return

        stopStreaming()
        streamCallback = onResult
        synchronized(streamLock) {
            streamAudio = FloatArray(0)
            lastWindowTranscript = ""
            emittedTranscript = ""
            streamBuffer.clear()
        }

        streamJob = streamScope.launch {
            Log.i(TAG, "Live ASR streaming started with SenseVoice")
            while (isActive) {
                delay(PROCESS_INTERVAL_MS)

                appendQueuedAudio()
                val samples = liveWindow() ?: continue
                val result = decodeSamples(samples, languageCode).trim()
                val newSegment = synchronized(streamLock) {
                    val segment = extractNewSegment(emittedTranscript, result)
                    if (result.isNotEmpty()) {
                        lastWindowTranscript = result
                    }
                    if (segment.isNotEmpty()) {
                        emittedTranscript = appendText(emittedTranscript, segment)
                    }
                    segment
                }

                if (newSegment.isNotEmpty()) {
                    Log.i(TAG, "Live ASR segment: ${newSegment.take(80)}")
                    streamCallback?.invoke(newSegment)
                }
            }
        }
    }

    override suspend fun finishStreaming(): String = withContext(Dispatchers.IO) {
        if (!isInitialized) return@withContext ""

        val job = streamJob
        streamJob = null
        streamCallback = null
        job?.cancelAndJoin()

        appendQueuedAudio()
        val finalSamples = synchronized(streamLock) { streamAudio.copyOf() }
        val fallback = synchronized(streamLock) {
            emittedTranscript.ifBlank { lastWindowTranscript }
        }
        val finalText = if (finalSamples.size >= MIN_LIVE_SAMPLES) {
            decodeSamples(finalSamples, "auto").trim()
        } else {
            fallback
        }

        clearStreamingState()
        val result = finalText.ifBlank { fallback }
        Log.i(TAG, "Live ASR final: ${result.take(80)}")
        result
    }

    override fun stopStreaming() {
        streamJob?.cancel()
        streamJob = null
        streamCallback = null
        clearStreamingState()
    }

    override fun isReady(): Boolean = isInitialized

    override fun release() {
        stopStreaming()
        synchronized(recognizerLock) {
            recognizer?.release()
            recognizer = null
            isInitialized = false
        }
    }

    private fun decodeSamples(audioData: FloatArray, languageCode: String): String {
        val language = senseVoiceLanguageCode(languageCode)
        return synchronized(recognizerLock) {
            val engine = recognizer ?: throw IllegalStateException("ASR not initialized")
            val stream = engine.createStream()
            try {
                stream.setOption("language", language)
                stream.acceptWaveform(audioData, SAMPLE_RATE)
                engine.decode(stream)
                engine.getResult(stream).text.trim()
            } finally {
                stream.release()
            }
        }
    }

    private fun appendQueuedAudio() {
        val samples = streamBuffer.drainAll() ?: return
        synchronized(streamLock) {
            streamAudio = appendBounded(streamAudio, samples, MAX_SESSION_SAMPLES)
        }
    }

    private fun liveWindow(): FloatArray? {
        return synchronized(streamLock) {
            if (streamAudio.size < MIN_LIVE_SAMPLES) {
                null
            } else {
                streamAudio.takeLastSamples(MAX_LIVE_WINDOW_SAMPLES)
            }
        }
    }

    private fun clearStreamingState() {
        synchronized(streamLock) {
            streamBuffer.clear()
            streamAudio = FloatArray(0)
            lastWindowTranscript = ""
            emittedTranscript = ""
        }
    }

    private fun extractNewSegment(previous: String, current: String): String {
        val prev = previous.trim()
        val next = current.trim()
        if (next.isEmpty() || next == prev) return ""
        if (prev.isEmpty()) return next
        if (prev.contains(next, ignoreCase = true) || prev.endsWith(next, ignoreCase = true)) {
            return ""
        }
        if (next.startsWith(prev, ignoreCase = true)) {
            return next.drop(prev.length).trim()
        }

        val maxOverlap = minOf(prev.length, next.length)
        for (length in maxOverlap downTo 1) {
            val prevSuffix = prev.substring(prev.length - length)
            val nextPrefix = next.substring(0, length)
            if (prevSuffix.equals(nextPrefix, ignoreCase = true)) {
                return next.drop(length).trim()
            }
        }

        val fuzzyOverlap = longestCommonSubstring(prev.takeLast(500), next)
        if (fuzzyOverlap.length >= minimumReliableOverlap(next)) {
            return next.drop(fuzzyOverlap.candidateIndex + fuzzyOverlap.length).trim()
        }

        return next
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

    private data class TextOverlap(
        val existingIndex: Int,
        val candidateIndex: Int,
        val length: Int
    )

    private fun longestCommonSubstring(existing: String, candidate: String): TextOverlap {
        if (existing.isEmpty() || candidate.isEmpty()) return TextOverlap(0, 0, 0)

        val previousRow = IntArray(candidate.length + 1)
        val currentRow = IntArray(candidate.length + 1)
        var bestLength = 0
        var bestExistingEnd = 0
        var bestCandidateEnd = 0

        for (i in existing.indices) {
            for (j in candidate.indices) {
                currentRow[j + 1] = if (existing[i].equals(candidate[j], ignoreCase = true)) {
                    previousRow[j] + 1
                } else {
                    0
                }

                if (currentRow[j + 1] > bestLength) {
                    bestLength = currentRow[j + 1]
                    bestExistingEnd = i + 1
                    bestCandidateEnd = j + 1
                }
            }

            java.util.Arrays.fill(previousRow, 0)
            for (j in currentRow.indices) {
                previousRow[j] = currentRow[j]
                currentRow[j] = 0
            }
        }

        return TextOverlap(
            existingIndex = bestExistingEnd - bestLength,
            candidateIndex = bestCandidateEnd - bestLength,
            length = bestLength
        )
    }

    private fun minimumReliableOverlap(text: String): Int {
        return if (text.any(::isCjk)) 4 else 10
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

    private fun appendBounded(current: FloatArray, next: FloatArray, maxSamples: Int): FloatArray {
        val combinedSize = current.size + next.size
        if (combinedSize <= maxSamples) {
            return current + next
        }

        val keepFromCurrent = (maxSamples - next.size).coerceAtLeast(0)
        return if (keepFromCurrent == 0) {
            next.takeLastSamples(maxSamples)
        } else {
            current.copyOfRange(current.size - keepFromCurrent, current.size) + next
        }
    }

    private fun FloatArray.takeLastSamples(maxSamples: Int): FloatArray {
        if (size <= maxSamples) return copyOf()
        return copyOfRange(size - maxSamples, size)
    }

    private fun senseVoiceLanguageCode(languageCode: String): String {
        return when (languageCode.substringBefore("-")) {
            "zh" -> "zh"
            "en" -> "en"
            "ja" -> "ja"
            "ko" -> "ko"
            "yue" -> "yue"
            else -> "auto"
        }
    }
}

package com.lingualive.engine.asr

import android.util.Log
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

class WhisperASR : ASREngine {

    private var nativeContext: Long = 0L
    private var isInitialized = false
    private val audioProcessor = AudioProcessor()

    private val streamScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var streamJob: Job? = null
    private val streamBuffer = FloatRingBuffer(RING_BUFFER_CAPACITY)
    private var streamCallback: ((String) -> Unit)? = null
    private var streamLanguageCode: String = "auto"
    private var streamAudio = FloatArray(0)
    private var lastWindowTranscript = ""
    private val streamLock = Any()

    companion object {
        private const val TAG = "LinguaLive_ASR"
        private var nativeAvailable = false
        private const val PROCESS_INTERVAL_MS = 1200L
        private const val RING_BUFFER_CAPACITY = 320000 // 20 seconds of queued audio
        private const val MIN_LIVE_SAMPLES = 16000 // 1 second gives Whisper enough context
        private const val MAX_LIVE_WINDOW_SAMPLES = 16000 * 12
        private const val MAX_SESSION_SAMPLES = 16000 * 60

        init {
            try {
                System.loadLibrary("lingualive_asr")
                nativeAvailable = true
            } catch (_: UnsatisfiedLinkError) {
                nativeAvailable = false
            }
        }
    }

    override suspend fun initialize(modelPath: String) = withContext(Dispatchers.IO) {
        if (isInitialized) return@withContext
        if (!nativeAvailable) return@withContext

        val modelFile = File(modelPath, "ggml-base.bin")
        if (!modelFile.exists()) return@withContext

        nativeContext = nativeInit(modelFile.absolutePath)
        isInitialized = nativeContext != 0L
    }

    override suspend fun transcribe(
        audioData: FloatArray,
        languageCode: String
    ): String = withContext(Dispatchers.IO) {
        if (!isInitialized) throw IllegalStateException("ASR not initialized")

        val chunks = audioProcessor.splitIntoChunks(audioData)
        chunks.joinToString(" ") { chunk ->
            transcribeSamples(chunk, whisperLanguageCode(languageCode))
        }.trim()
    }

    override fun feedAudio(samples: FloatArray) {
        streamBuffer.add(samples)
    }

    override fun startStreaming(languageCode: String, onResult: (String) -> Unit) {
        if (!isInitialized) return

        stopStreaming()
        streamCallback = onResult
        streamLanguageCode = whisperLanguageCode(languageCode)
        synchronized(streamLock) {
            streamAudio = FloatArray(0)
            lastWindowTranscript = ""
            streamBuffer.clear()
        }

        streamJob = streamScope.launch {
            Log.i(TAG, "Live ASR streaming started")
            while (isActive) {
                delay(PROCESS_INTERVAL_MS)

                appendQueuedAudio()
                val samples = liveWindow()
                if (samples == null) continue

                val result = transcribeSamples(samples, streamLanguageCode).trim()
                val newSegment = synchronized(streamLock) {
                    val segment = extractNewSegment(lastWindowTranscript, result)
                    if (result.isNotEmpty()) {
                        lastWindowTranscript = result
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

    private fun extractNewSegment(previous: String, current: String): String {
        val prev = previous.trim()
        val next = current.trim()
        if (next.isEmpty() || next == prev) return ""
        if (prev.isEmpty()) return next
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

        return next
    }

    override suspend fun finishStreaming(): String = withContext(Dispatchers.IO) {
        if (!isInitialized) return@withContext ""

        val job = streamJob
        streamJob = null
        streamCallback = null
        job?.cancelAndJoin()

        appendQueuedAudio()
        val finalSamples = synchronized(streamLock) { streamAudio.copyOf() }
        val fallback = synchronized(streamLock) { lastWindowTranscript }
        val finalText = if (finalSamples.size >= MIN_LIVE_SAMPLES) {
            transcribe(finalSamples, streamLanguageCode).trim()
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
        if (isInitialized && nativeAvailable) {
            nativeRelease(nativeContext)
            nativeContext = 0L
            isInitialized = false
        }
    }

    private external fun nativeInit(modelPath: String): Long
    private fun whisperLanguageCode(languageCode: String): String {
        return when (languageCode) {
            "zh", "zh-TW" -> "zh"
            else -> languageCode.substringBefore("-").ifBlank { "auto" }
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
        }
    }

    private fun transcribeSamples(audioData: FloatArray, languageCode: String): String {
        return nativeTranscribe(nativeContext, audioData, whisperLanguageCode(languageCode))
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

    private external fun nativeTranscribe(
        context: Long,
        audioData: FloatArray,
        languageCode: String
    ): String
    private external fun nativeRelease(context: Long)
}

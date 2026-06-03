package com.lingualive.engine.asr

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

class MockASR : ASREngine {

    private var isInitialized = false

    override suspend fun initialize(modelPath: String) = withContext(Dispatchers.IO) {
        val modelDir = File(modelPath)
        isInitialized = modelDir.exists() && modelDir.list()?.isNotEmpty() == true
    }

    override suspend fun transcribe(
        audioData: FloatArray,
        languageCode: String
    ): String = withContext(Dispatchers.IO) {
        if (!isInitialized) throw IllegalStateException("ASR not initialized")
        delay(300)
        if (audioData.size < 1600) "" else "This is a mock transcription result."
    }

    override fun feedAudio(samples: FloatArray) {}

    override fun startStreaming(languageCode: String, onResult: (String) -> Unit) {}

    override suspend fun finishStreaming(): String = ""

    override fun stopStreaming() {}

    override fun isReady(): Boolean = isInitialized

    override fun release() {
        isInitialized = false
    }
}

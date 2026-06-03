package com.lingualive.engine.tts

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

class MockTTS : TTSEngine {

    private var isInitialized = false

    override suspend fun initialize(modelPath: String) = withContext(Dispatchers.IO) {
        val modelDir = File(modelPath)
        isInitialized = modelDir.exists() && modelDir.list()?.isNotEmpty() == true
    }

    override suspend fun synthesize(
        text: String,
        languageCode: String
    ): ByteArray = withContext(Dispatchers.IO) {
        if (!isInitialized) throw IllegalStateException("TTS not initialized")
        if (text.isBlank()) return@withContext ByteArray(0)
        delay(100)
        // Return silent PCM audio (16kHz, 16-bit, 0.5s)
        ByteArray(16000)
    }

    override fun isReady(): Boolean = isInitialized

    override fun release() {
        isInitialized = false
    }
}

package com.lingualive.engine.tts

interface TTSEngine {
    suspend fun initialize(modelPath: String)
    suspend fun synthesize(text: String, languageCode: String): ByteArray
    fun isReady(): Boolean
    fun release()
}

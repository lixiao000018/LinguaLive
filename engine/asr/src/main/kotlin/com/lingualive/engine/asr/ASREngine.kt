package com.lingualive.engine.asr

interface ASREngine {
    suspend fun initialize(modelPath: String)
    suspend fun transcribe(audioData: FloatArray, languageCode: String): String
    fun feedAudio(samples: FloatArray)
    fun startStreaming(languageCode: String, onResult: (String) -> Unit)
    suspend fun finishStreaming(): String
    fun stopStreaming()
    fun isReady(): Boolean
    fun release()
}

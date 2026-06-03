package com.lingualive.engine.tts

data class VoiceConfig(
    val languageCode: String,
    val modelPath: String,
    val sampleRate: Int = 22050,
    val speakerId: Int = 0,
    val speed: Float = 1.0f,
    val pitch: Float = 1.0f
) {
    companion object {
        val supportedLanguages = mapOf(
            "zh" to "Chinese",
            "en" to "English",
            "fr" to "French",
            "de" to "German",
            "it" to "Italian",
            "pt" to "Portuguese",
            "ja" to "Japanese",
            "ko" to "Korean"
        )
    }
}

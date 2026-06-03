package com.lingualive.core.model

data class Translation(
    val id: Long = 0,
    val sourceText: String,
    val translatedText: String,
    val sourceLanguage: Language,
    val targetLanguage: Language,
    val mode: TranslationMode,
    val timestamp: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false
)

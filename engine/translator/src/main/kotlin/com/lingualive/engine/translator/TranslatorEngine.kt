package com.lingualive.engine.translator

import com.lingualive.core.model.Language

interface TranslatorEngine {
    suspend fun initialize(modelPath: String)
    suspend fun translate(text: String, source: Language, target: Language): String
    suspend fun translateFast(text: String, source: Language, target: Language): String
    fun isReady(): Boolean
    fun release()
}

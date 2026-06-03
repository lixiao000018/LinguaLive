package com.lingualive.engine.translator

import com.lingualive.core.model.Language
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

class MockTranslator : TranslatorEngine {

    private var isInitialized = false

    override suspend fun initialize(modelPath: String) = withContext(Dispatchers.IO) {
        val modelDir = File(modelPath)
        isInitialized = modelDir.exists() && modelDir.list()?.isNotEmpty() == true
    }

    override suspend fun translate(
        text: String,
        source: Language,
        target: Language
    ): String = withContext(Dispatchers.IO) {
        if (!isInitialized) throw IllegalStateException("Translator not initialized")
        if (text.isBlank()) return@withContext ""
        delay(200)
        "[${target.code}] $text"
    }

    override suspend fun translateFast(
        text: String,
        source: Language,
        target: Language
    ): String = withContext(Dispatchers.IO) {
        if (!isInitialized) throw IllegalStateException("Translator not initialized")
        if (text.isBlank()) return@withContext ""
        "[${target.code}] $text"
    }

    override fun isReady(): Boolean = isInitialized

    override fun release() {
        isInitialized = false
    }
}

package com.lingualive.engine.translator

import com.lingualive.core.model.Language
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class NLLBTranslator : TranslatorEngine {

    private var isInitialized = false
    private var tokenizer: SentencePieceTokenizer? = null
    private var modelDir: String = ""

    override suspend fun initialize(modelPath: String) = withContext(Dispatchers.IO) {
        if (isInitialized) return@withContext

        modelDir = modelPath
        if (!NLLBBridge.isNativeAvailable()) {
            isInitialized = false
            return@withContext
        }

        val dir = File(modelPath)
        if (!dir.exists()) return@withContext

        val modelBin = File(dir, "model.bin")
        val sentencePieceModel = File(dir, "sentencepiece.model")
        val sharedVocabularyTxt = File(dir, "shared_vocabulary.txt")
        val sharedVocabularyJson = File(dir, "shared_vocabulary.json")
        val hasSharedVocabulary = sharedVocabularyTxt.exists() || sharedVocabularyJson.isUsableJson()

        if (modelBin.exists() && sentencePieceModel.exists() && hasSharedVocabulary) {
            try {
                tokenizer = SentencePieceTokenizer(
                    sentencePieceModel.absolutePath
                )
                isInitialized = true
            } catch (e: Exception) {
                isInitialized = false
            }
        }
    }

    override suspend fun translate(
        text: String,
        source: Language,
        target: Language
    ): String = withContext(Dispatchers.IO) {
        if (!isInitialized) throw IllegalStateException("Translator not initialized")
        if (text.isBlank()) return@withContext ""

        nativeTranslate(text, source.nllbCode, target.nllbCode)
    }

    override suspend fun translateFast(
        text: String,
        source: Language,
        target: Language
    ): String = withContext(Dispatchers.IO) {
        if (!isInitialized) throw IllegalStateException("Translator not initialized")
        if (text.isBlank()) return@withContext ""

        nativeTranslateFast(text, source.nllbCode, target.nllbCode)
    }

    private fun nativeTranslate(text: String, srcLang: String, tgtLang: String): String {
        return try {
            val result = NLLBBridge.translate(modelDir, text, srcLang, tgtLang)
            if (result.isBlank()) throw IllegalStateException("Translation engine unavailable")
            result
        } catch (e: Throwable) {
            throw IllegalStateException("Translation failed", e)
        }
    }

    private fun nativeTranslateFast(text: String, srcLang: String, tgtLang: String): String {
        return try {
            val result = NLLBBridge.translateFast(modelDir, text, srcLang, tgtLang)
            if (result.isBlank()) throw IllegalStateException("Translation engine unavailable")
            result
        } catch (e: Throwable) {
            throw IllegalStateException("Translation failed", e)
        }
    }

    override fun isReady(): Boolean = isInitialized

    override fun release() {
        tokenizer = null
        isInitialized = false
    }

    private fun File.isUsableJson(): Boolean {
        if (!exists()) return false
        return readText().trim().let { it.isNotBlank() && it != "Entry not found" }
    }
}

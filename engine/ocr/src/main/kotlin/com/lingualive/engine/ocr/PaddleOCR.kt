package com.lingualive.engine.ocr

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class PaddleOCR : OCREngine {

    private var isInitialized = false
    private var nativeAvailable = false

    init {
        try {
            System.loadLibrary("lingualive_ocr")
            nativeAvailable = true
        } catch (_: UnsatisfiedLinkError) {
            nativeAvailable = false
        }
    }

    override suspend fun initialize(modelPath: String) = withContext(Dispatchers.IO) {
        if (isInitialized) return@withContext

        val dir = File(modelPath)
        if (!dir.exists()) return@withContext

        val hasModels = dir.listFiles()?.any {
            it.isDirectory && (it.name.contains("det") || it.name.contains("rec"))
        } == true

        if (hasModels) {
            if (nativeAvailable) {
                val ctx = nativeInit(modelPath)
                isInitialized = ctx != 0L
            } else {
                isInitialized = true
            }
        }
    }

    override suspend fun recognize(
        imageData: ByteArray,
        width: Int,
        height: Int
    ): List<TextRegion> = withContext(Dispatchers.IO) {
        if (!isInitialized) throw IllegalStateException("OCR not initialized")

        if (nativeAvailable) {
            val rawResults = nativeRecognize(0L, imageData, width, height)
                ?: return@withContext emptyList()
            rawResults.map { parseTextRegion(it) }
        } else {
            emptyList()
        }
    }

    private fun parseTextRegion(raw: String): TextRegion {
        val parts = raw.split("|")
        val text = parts.getOrElse(0) { "" }
        val confidence = parts.getOrElse(1) { "0" }.toFloatOrNull() ?: 0f
        val boxStr = parts.getOrElse(2) { "0,0,0,0,0,0,0,0" }
        val box = boxStr.split(",").mapNotNull { it.toFloatOrNull() }.toFloatArray()
        return TextRegion(text = text, boundingBox = box, confidence = confidence)
    }

    override fun isReady(): Boolean = isInitialized

    override fun release() {
        isInitialized = false
    }

    private external fun nativeInit(modelPath: String): Long
    private external fun nativeRecognize(
        context: Long, imageData: ByteArray, width: Int, height: Int
    ): Array<String>?
    private external fun nativeRelease(context: Long)
}

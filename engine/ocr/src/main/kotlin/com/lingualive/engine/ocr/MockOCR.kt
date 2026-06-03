package com.lingualive.engine.ocr

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

class MockOCR : OCREngine {

    private var isInitialized = false

    override suspend fun initialize(modelPath: String) = withContext(Dispatchers.IO) {
        val modelDir = File(modelPath)
        isInitialized = modelDir.exists() && modelDir.list()?.isNotEmpty() == true
    }

    override suspend fun recognize(
        imageData: ByteArray,
        width: Int,
        height: Int
    ): List<TextRegion> = withContext(Dispatchers.IO) {
        if (!isInitialized) throw IllegalStateException("OCR not initialized")
        delay(150)
        listOf(
            TextRegion(
                text = "Sample detected text",
                boundingBox = floatArrayOf(
                    0.1f * width, 0.1f * height,
                    0.9f * width, 0.1f * height,
                    0.9f * width, 0.2f * height,
                    0.1f * width, 0.2f * height
                ),
                confidence = 0.95f
            )
        )
    }

    override fun isReady(): Boolean = isInitialized

    override fun release() {
        isInitialized = false
    }
}

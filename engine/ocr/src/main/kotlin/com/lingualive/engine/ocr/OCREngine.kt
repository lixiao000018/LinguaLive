package com.lingualive.engine.ocr

data class TextRegion(
    val text: String,
    val boundingBox: FloatArray,
    val confidence: Float
)

interface OCREngine {
    suspend fun initialize(modelPath: String)
    suspend fun recognize(imageData: ByteArray, width: Int, height: Int): List<TextRegion>
    fun isReady(): Boolean
    fun release()
}

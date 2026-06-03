package com.lingualive.engine.asr

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AudioProcessor {

    companion object {
        const val SAMPLE_RATE = 16000
        const val CHANNEL_COUNT = 1
        const val BITS_PER_SAMPLE = 16
        const val CHUNK_DURATION_MS = 30000 // 30s chunks for Whisper
    }

    fun convertPcmToFloat(pcmData: ByteArray): FloatArray {
        val shortCount = pcmData.size / 2
        val floatData = FloatArray(shortCount)
        for (i in 0 until shortCount) {
            val low = pcmData[i * 2].toInt() and 0xFF
            val high = pcmData[i * 2 + 1].toInt()
            val sample = (high shl 8 or low).toShort()
            floatData[i] = sample.toFloat() / Short.MAX_VALUE
        }
        return floatData
    }

    fun applyVAD(audioData: FloatArray, threshold: Float = 0.01f): List<IntRange> {
        val frameSize = SAMPLE_RATE / 100 // 10ms frames
        val regions = mutableListOf<IntRange>()
        var start = -1

        for (i in audioData.indices step frameSize) {
            val end = minOf(i + frameSize, audioData.size)
            val energy = audioData.slice(i until end).map { it * it }.average().toFloat()

            if (energy > threshold) {
                if (start == -1) start = i
            } else {
                if (start != -1) {
                    regions.add(start until i)
                    start = -1
                }
            }
        }
        if (start != -1) {
            regions.add(start until audioData.size)
        }
        return regions
    }

    fun splitIntoChunks(audioData: FloatArray, chunkSamples: Int = SAMPLE_RATE * 30): List<FloatArray> {
        val chunks = mutableListOf<FloatArray>()
        var offset = 0
        while (offset < audioData.size) {
            val end = minOf(offset + chunkSamples, audioData.size)
            chunks.add(audioData.copyOfRange(offset, end))
            offset = end
        }
        return chunks
    }
}

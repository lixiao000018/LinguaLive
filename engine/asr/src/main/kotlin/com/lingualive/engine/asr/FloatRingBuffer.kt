package com.lingualive.engine.asr

class FloatRingBuffer(capacity: Int) {
    private val buffer = FloatArray(capacity)
    private var writePos = 0
    private var readPos = 0
    private var count = 0

    @Synchronized
    fun add(samples: FloatArray) {
        for (sample in samples) {
            if (count == buffer.size) {
                readPos = (readPos + 1) % buffer.size
                count -= 1
            }
            buffer[writePos] = sample
            writePos = (writePos + 1) % buffer.size
            count += 1
        }
    }

    @Synchronized
    fun drain(): FloatArray? {
        val c = count
        if (c < MIN_CHUNK) return null
        return drainLocked(c)
    }

    @Synchronized
    fun drainAll(): FloatArray? {
        val c = count
        if (c <= 0) return null
        return drainLocked(c)
    }

    private fun drainLocked(c: Int): FloatArray {
        val result = FloatArray(c)
        for (i in result.indices) {
            result[i] = buffer[(readPos + i) % buffer.size]
        }
        readPos = (readPos + c) % buffer.size
        count = 0
        return result
    }

    @Synchronized
    fun size(): Int = count

    @Synchronized
    fun clear() {
        writePos = 0
        readPos = 0
        count = 0
    }

    companion object {
        const val MIN_CHUNK = 3200 // 0.2 seconds minimum for transcription
    }
}

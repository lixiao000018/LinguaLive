package com.lingualive.engine.tts

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.LongBuffer

class PiperTTS : TTSEngine {

    private var ortEnv: OrtEnvironment? = null
    private var session: OrtSession? = null
    private var isInitialized = false
    private var modelDir: String = ""

    override suspend fun initialize(modelPath: String) = withContext(Dispatchers.IO) {
        if (isInitialized) return@withContext

        modelDir = modelPath
        val dir = File(modelPath)
        if (!dir.exists()) return@withContext

        try {
            ortEnv = OrtEnvironment.getEnvironment()

            val enModel = File(dir, "en_US-lessac-medium.onnx")
            val zhModel = File(dir, "zh_CN-huayan-medium.onnx")
            val modelFile = when {
                enModel.exists() -> enModel
                zhModel.exists() -> zhModel
                else -> return@withContext
            }

            val opts = OrtSession.SessionOptions().apply {
                setIntraOpNumThreads(2)
                setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
            }
            session = ortEnv!!.createSession(modelFile.absolutePath, opts)
            isInitialized = true
        } catch (e: Throwable) {
            isInitialized = false
        }
    }

    override suspend fun synthesize(
        text: String,
        languageCode: String
    ): ByteArray = withContext(Dispatchers.IO) {
        if (!isInitialized) throw IllegalStateException("TTS not initialized")
        if (text.isBlank()) return@withContext ByteArray(0)

        try {
            val env = ortEnv ?: return@withContext ByteArray(0)
            val sess = session ?: return@withContext ByteArray(0)

            val phonemeIds = textToPhonemeIds(text)
            val inputLength = phonemeIds.size.toLong()

            val inputTensor = OnnxTensor.createTensor(
                env, LongBuffer.wrap(phonemeIds), longArrayOf(1, inputLength)
            )
            val inputLengths = OnnxTensor.createTensor(
                env, LongBuffer.wrap(longArrayOf(inputLength)), longArrayOf(1)
            )
            val scales = OnnxTensor.createTensor(
                env, FloatBuffer.wrap(floatArrayOf(0.667f, 1.0f, 0.8f)), longArrayOf(3)
            )

            val inputs = mapOf<String, OnnxTensor>(
                "input" to inputTensor,
                "input_lengths" to inputLengths,
                "scales" to scales
            )

            @Suppress("UNCHECKED_CAST")
            val output = sess.run(inputs as Map<String, OnnxTensor>)
            val audioData = output[0].value

            val audioArray = when (audioData) {
                is Array<*> -> {
                    @Suppress("UNCHECKED_CAST")
                    val nested = audioData as Array<Array<FloatArray>>
                    nested[0][0]
                }
                is FloatArray -> audioData
                else -> FloatArray(0)
            }

            val pcmBytes = floatToPcm16(audioArray)

            inputTensor.close()
            inputLengths.close()
            scales.close()
            output.close()

            pcmBytes
        } catch (e: Throwable) {
            ByteArray(0)
        }
    }

    private fun textToPhonemeIds(text: String): LongArray {
        val ids = mutableListOf<Long>()
        ids.add(0L)
        for (ch in text) {
            val id = ch.code.toLong()
            if (id in 1..127) {
                ids.add(id)
                ids.add(0L)
            }
        }
        ids.add(0L)
        return ids.toLongArray()
    }

    private fun floatToPcm16(audio: FloatArray): ByteArray {
        val buffer = ByteBuffer.allocate(audio.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (sample in audio) {
            val clamped = sample.coerceIn(-1.0f, 1.0f)
            val pcm = (clamped * 32767).toInt().toShort()
            buffer.putShort(pcm)
        }
        return buffer.array()
    }

    override fun isReady(): Boolean = isInitialized

    override fun release() {
        session?.close()
        session = null
        ortEnv?.close()
        ortEnv = null
        isInitialized = false
    }
}

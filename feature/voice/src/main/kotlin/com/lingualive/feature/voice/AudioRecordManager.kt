package com.lingualive.feature.voice

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.MicrophoneDirection
import android.media.audiofx.NoiseSuppressor
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AudioRecordManager(
    private val sampleRate: Int = 16000,
    private val onAudioData: (FloatArray) -> Unit
) {
    private var audioRecord: AudioRecord? = null
    private var noiseSuppressor: NoiseSuppressor? = null
    private var recordingJob: Job? = null
    private var isRecording = false

    companion object {
        private const val TAG = "LinguaLive_Audio"
    }

    private val bufferSize = AudioRecord.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_IN_MONO,
        AudioFormat.ENCODING_PCM_16BIT
    ).coerceAtLeast(sampleRate)

    @SuppressLint("MissingPermission")
    fun start(scope: CoroutineScope): Boolean {
        if (isRecording) return true

        audioRecord = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize * 2
            )
        } catch (_: Exception) {
            null
        }

        if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
            audioRecord?.release()
            audioRecord = null
            return false
        }

        configureVoiceCapture(audioRecord ?: return false)

        try {
            audioRecord?.startRecording()
        } catch (_: Exception) {
            releaseRecorder()
            return false
        }

        isRecording = true

        recordingJob = scope.launch(Dispatchers.IO) {
            val buffer = ShortArray(bufferSize / 2)
            while (isActive && isRecording) {
                val read = audioRecord?.read(buffer, 0, buffer.size, AudioRecord.READ_BLOCKING) ?: -1
                if (read > 0) {
                    val samples = FloatArray(read) { index ->
                        buffer[index].toFloat() / Short.MAX_VALUE
                    }
                    onAudioData(samples)
                }
            }
        }

        return true
    }

    fun stop() {
        isRecording = false
        recordingJob?.cancel()
        recordingJob = null
        try {
            audioRecord?.stop()
        } catch (_: Exception) {
        }
        releaseRecorder()
    }

    private fun configureVoiceCapture(record: AudioRecord) {
        Log.i(TAG, "System noise suppression requested")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val directionSet = runCatching {
                record.setPreferredMicrophoneDirection(
                    MicrophoneDirection.MIC_DIRECTION_TOWARDS_USER
                )
            }.getOrDefault(false)
            val fieldSet = runCatching {
                record.setPreferredMicrophoneFieldDimension(1.0f)
            }.getOrDefault(false)
            Log.i(TAG, "Mic focus requested: direction=$directionSet field=$fieldSet")
        }

        if (!NoiseSuppressor.isAvailable()) {
            Log.i(TAG, "NoiseSuppressor unavailable on this device")
            return
        }

        noiseSuppressor = runCatching {
            NoiseSuppressor.create(record.audioSessionId)?.apply {
                enabled = true
            }
        }.onFailure { error ->
            Log.w(TAG, "Failed to enable NoiseSuppressor", error)
        }.getOrNull()

        Log.i(TAG, "NoiseSuppressor enabled=${noiseSuppressor?.enabled == true}")
    }

    private fun releaseRecorder() {
        noiseSuppressor?.release()
        noiseSuppressor = null
        audioRecord?.release()
        audioRecord = null
    }
}

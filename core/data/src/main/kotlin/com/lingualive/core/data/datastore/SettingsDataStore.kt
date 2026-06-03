package com.lingualive.core.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsDataStore(private val context: Context) {

    companion object {
        val SOURCE_LANGUAGE = stringPreferencesKey("source_language")
        val TARGET_LANGUAGE = stringPreferencesKey("target_language")
        val TTS_SPEED = floatPreferencesKey("tts_speed")
        val TTS_PITCH = floatPreferencesKey("tts_pitch")
        val AUTO_DETECT_LANGUAGE = booleanPreferencesKey("auto_detect_language")
        val CAMERA_RESOLUTION = stringPreferencesKey("camera_resolution")
        val OVERLAY_STYLE = stringPreferencesKey("overlay_style")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
    }

    val sourceLanguage: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[SOURCE_LANGUAGE] ?: "zh"
    }

    val targetLanguage: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[TARGET_LANGUAGE] ?: "en"
    }

    val ttsSpeed: Flow<Float> = context.dataStore.data.map { prefs ->
        prefs[TTS_SPEED] ?: 1.0f
    }

    val ttsPitch: Flow<Float> = context.dataStore.data.map { prefs ->
        prefs[TTS_PITCH] ?: 1.0f
    }

    val autoDetectLanguage: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[AUTO_DETECT_LANGUAGE] ?: true
    }

    suspend fun setSourceLanguage(code: String) {
        context.dataStore.edit { it[SOURCE_LANGUAGE] = code }
    }

    suspend fun setTargetLanguage(code: String) {
        context.dataStore.edit { it[TARGET_LANGUAGE] = code }
    }

    suspend fun setTtsSpeed(speed: Float) {
        context.dataStore.edit { it[TTS_SPEED] = speed }
    }

    suspend fun setTtsPitch(pitch: Float) {
        context.dataStore.edit { it[TTS_PITCH] = pitch }
    }

    suspend fun setAutoDetectLanguage(enabled: Boolean) {
        context.dataStore.edit { it[AUTO_DETECT_LANGUAGE] = enabled }
    }

    suspend fun setCameraResolution(resolution: String) {
        context.dataStore.edit { it[CAMERA_RESOLUTION] = resolution }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.dataStore.edit { it[HAPTIC_FEEDBACK] = enabled }
    }
}

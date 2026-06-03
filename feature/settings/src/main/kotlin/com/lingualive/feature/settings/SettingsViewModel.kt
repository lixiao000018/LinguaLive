package com.lingualive.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lingualive.core.data.datastore.SettingsDataStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsState(
    val ttsSpeed: Float = 1.0f,
    val ttsPitch: Float = 1.0f,
    val autoDetectLanguage: Boolean = true,
    val cameraResolution: String = "1080p",
    val hapticFeedback: Boolean = true,
    val storageUsedMb: Long = 0L,
    val modelCount: Int = 0
)

class SettingsViewModel(
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    init {
        observeSettings()
    }

    private fun observeSettings() {
        viewModelScope.launch {
            settingsDataStore.ttsSpeed.collect { speed ->
                _state.update { it.copy(ttsSpeed = speed) }
            }
        }
        viewModelScope.launch {
            settingsDataStore.ttsPitch.collect { pitch ->
                _state.update { it.copy(ttsPitch = pitch) }
            }
        }
        viewModelScope.launch {
            settingsDataStore.autoDetectLanguage.collect { enabled ->
                _state.update { it.copy(autoDetectLanguage = enabled) }
            }
        }
    }

    fun setTtsSpeed(speed: Float) {
        viewModelScope.launch { settingsDataStore.setTtsSpeed(speed) }
    }

    fun setTtsPitch(pitch: Float) {
        viewModelScope.launch { settingsDataStore.setTtsPitch(pitch) }
    }

    fun setAutoDetectLanguage(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setAutoDetectLanguage(enabled) }
    }

    fun setCameraResolution(resolution: String) {
        _state.update { it.copy(cameraResolution = resolution) }
        viewModelScope.launch { settingsDataStore.setCameraResolution(resolution) }
    }

    fun setHapticFeedback(enabled: Boolean) {
        _state.update { it.copy(hapticFeedback = enabled) }
        viewModelScope.launch { settingsDataStore.setHapticFeedback(enabled) }
    }
}

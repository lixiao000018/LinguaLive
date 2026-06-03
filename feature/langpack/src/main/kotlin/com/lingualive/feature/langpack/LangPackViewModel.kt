package com.lingualive.feature.langpack

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LanguagePack(
    val code: String,
    val name: String,
    val nativeName: String,
    val sizeMb: Int,
    val status: PackStatus = PackStatus.NOT_INSTALLED,
    val downloadProgress: Float = 0f
)

enum class PackStatus {
    NOT_INSTALLED,
    DOWNLOADING,
    INSTALLED,
    UPDATE_AVAILABLE
}

data class LangPackState(
    val installedPacks: List<LanguagePack> = emptyList(),
    val availablePacks: List<LanguagePack> = emptyList(),
    val totalStorageMb: Long = 0L
)

class LangPackViewModel : ViewModel() {

    private val _state = MutableStateFlow(LangPackState())
    val state: StateFlow<LangPackState> = _state.asStateFlow()

    init {
        loadPacks()
    }

    private fun loadPacks() {
        val allPacks = listOf(
            LanguagePack("zh", "Chinese", "中文", 380, PackStatus.INSTALLED),
            LanguagePack("en", "English", "English", 350, PackStatus.INSTALLED),
            LanguagePack("fr", "French", "Français", 320),
            LanguagePack("de", "German", "Deutsch", 310),
            LanguagePack("it", "Italian", "Italiano", 300),
            LanguagePack("pt", "Portuguese", "Português", 310),
            LanguagePack("ja", "Japanese", "日本語", 360),
            LanguagePack("ko", "Korean", "한국어", 340)
        )

        val installed = allPacks.filter { it.status == PackStatus.INSTALLED }
        val available = allPacks.filter { it.status != PackStatus.INSTALLED }

        _state.update {
            it.copy(
                installedPacks = installed,
                availablePacks = available,
                totalStorageMb = installed.sumOf { p -> p.sizeMb.toLong() }
            )
        }
    }

    fun downloadPack(pack: LanguagePack) {
        viewModelScope.launch {
            _state.update { state ->
                state.copy(
                    availablePacks = state.availablePacks.map {
                        if (it.code == pack.code) it.copy(status = PackStatus.DOWNLOADING) else it
                    }
                )
            }

            // Simulate download progress
            for (progress in 1..10) {
                delay(500)
                _state.update { state ->
                    state.copy(
                        availablePacks = state.availablePacks.map {
                            if (it.code == pack.code) it.copy(downloadProgress = progress / 10f) else it
                        }
                    )
                }
            }

            _state.update { state ->
                val downloaded = state.availablePacks.find { it.code == pack.code }
                    ?.copy(status = PackStatus.INSTALLED, downloadProgress = 1f)

                state.copy(
                    installedPacks = state.installedPacks + listOfNotNull(downloaded),
                    availablePacks = state.availablePacks.filter { it.code != pack.code },
                    totalStorageMb = state.totalStorageMb + (downloaded?.sizeMb ?: 0)
                )
            }
        }
    }

    fun deletePack(pack: LanguagePack) {
        _state.update { state ->
            state.copy(
                installedPacks = state.installedPacks.filter { it.code != pack.code },
                availablePacks = state.availablePacks + pack.copy(
                    status = PackStatus.NOT_INSTALLED,
                    downloadProgress = 0f
                ),
                totalStorageMb = state.totalStorageMb - pack.sizeMb
            )
        }
    }
}

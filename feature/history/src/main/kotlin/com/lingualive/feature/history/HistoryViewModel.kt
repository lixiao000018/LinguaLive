package com.lingualive.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lingualive.core.data.repository.TranslationRepository
import com.lingualive.core.model.Translation
import com.lingualive.core.model.TranslationMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class HistoryFilter { ALL, VOICE, TEXT, CAMERA, FAVORITES }

data class HistoryState(
    val translations: List<Translation> = emptyList(),
    val filter: HistoryFilter = HistoryFilter.ALL,
    val searchQuery: String = "",
    val isSearching: Boolean = false
)

class HistoryViewModel(
    private val repository: TranslationRepository
) : ViewModel() {

    private val _state = MutableStateFlow(HistoryState())
    val state: StateFlow<HistoryState> = _state.asStateFlow()

    init {
        loadTranslations()
    }

    fun setFilter(filter: HistoryFilter) {
        _state.update { it.copy(filter = filter) }
        loadTranslations()
    }

    fun search(query: String) {
        _state.update { it.copy(searchQuery = query, isSearching = query.isNotBlank()) }
        if (query.isBlank()) {
            loadTranslations()
        } else {
            viewModelScope.launch {
                repository.search(query).collect { results ->
                    _state.update { it.copy(translations = results) }
                }
            }
        }
    }

    fun toggleFavorite(translation: Translation) {
        viewModelScope.launch {
            repository.toggleFavorite(translation.id, !translation.isFavorite)
        }
    }

    fun delete(translation: Translation) {
        viewModelScope.launch {
            repository.delete(translation)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    private fun loadTranslations() {
        viewModelScope.launch {
            val flow = when (_state.value.filter) {
                HistoryFilter.ALL -> repository.getAllTranslations()
                HistoryFilter.VOICE -> repository.getByMode(TranslationMode.VOICE)
                HistoryFilter.TEXT -> repository.getByMode(TranslationMode.TEXT)
                HistoryFilter.CAMERA -> repository.getByMode(TranslationMode.CAMERA)
                HistoryFilter.FAVORITES -> repository.getFavorites()
            }
            flow.collect { translations ->
                _state.update { it.copy(translations = translations) }
            }
        }
    }
}

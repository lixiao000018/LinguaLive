package com.lingualive.core.data.repository

import com.lingualive.core.data.database.dao.TranslationDao
import com.lingualive.core.data.database.entity.TranslationEntity
import com.lingualive.core.model.Language
import com.lingualive.core.model.Translation
import com.lingualive.core.model.TranslationMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TranslationRepository(private val dao: TranslationDao) {

    fun getAllTranslations(): Flow<List<Translation>> =
        dao.getAllTranslations().map { entities -> entities.map { it.toDomain() } }

    fun getFavorites(): Flow<List<Translation>> =
        dao.getFavorites().map { entities -> entities.map { it.toDomain() } }

    fun getByMode(mode: TranslationMode): Flow<List<Translation>> =
        dao.getByMode(mode.name).map { entities -> entities.map { it.toDomain() } }

    fun search(query: String): Flow<List<Translation>> =
        dao.search(query).map { entities -> entities.map { it.toDomain() } }

    suspend fun saveTranslation(translation: Translation): Long {
        val entity = translation.toEntity()
        return dao.insert(entity)
    }

    suspend fun toggleFavorite(id: Long, isFavorite: Boolean) {
        dao.setFavorite(id, isFavorite)
    }

    suspend fun delete(translation: Translation) {
        dao.delete(translation.toEntity())
    }

    suspend fun clearHistory() {
        dao.clearNonFavorites()
    }

    suspend fun getCount(): Int = dao.getCount()

    private fun TranslationEntity.toDomain(): Translation {
        val sourceLang = Language.coreLanguages.find { it.code == sourceLanguageCode }
            ?: Language.English
        val targetLang = Language.coreLanguages.find { it.code == targetLanguageCode }
            ?: Language.Chinese

        return Translation(
            id = id,
            sourceText = sourceText,
            translatedText = translatedText,
            sourceLanguage = sourceLang,
            targetLanguage = targetLang,
            mode = TranslationMode.valueOf(mode),
            timestamp = timestamp,
            isFavorite = isFavorite
        )
    }

    private fun Translation.toEntity(): TranslationEntity = TranslationEntity(
        id = id,
        sourceText = sourceText,
        translatedText = translatedText,
        sourceLanguageCode = sourceLanguage.code,
        targetLanguageCode = targetLanguage.code,
        mode = mode.name,
        timestamp = timestamp,
        isFavorite = isFavorite
    )
}

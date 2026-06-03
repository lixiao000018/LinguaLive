package com.lingualive.core.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.lingualive.core.data.database.dao.TranslationDao
import com.lingualive.core.data.database.entity.TranslationEntity

@Database(
    entities = [TranslationEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun translationDao(): TranslationDao
}

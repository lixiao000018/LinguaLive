package com.lingualive.di

import androidx.room.Room
import com.lingualive.core.data.database.AppDatabase
import com.lingualive.core.data.datastore.SettingsDataStore
import com.lingualive.core.data.repository.TranslationRepository
import com.lingualive.engine.asr.ASREngine
import com.lingualive.engine.asr.SherpaSenseVoiceASR
import com.lingualive.engine.ocr.OCREngine
import com.lingualive.engine.ocr.PaddleOCR
import com.lingualive.engine.translator.NLLBTranslator
import com.lingualive.engine.translator.TranslatorEngine
import com.lingualive.engine.tts.PiperTTS
import com.lingualive.engine.tts.TTSEngine
import com.lingualive.feature.camera.CameraViewModel
import com.lingualive.feature.history.HistoryViewModel
import com.lingualive.feature.langpack.LangPackViewModel
import com.lingualive.feature.settings.SettingsViewModel
import com.lingualive.feature.text.TextViewModel
import com.lingualive.feature.voice.VoiceViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val appModule = module {

    // Database
    single {
        Room.databaseBuilder(
            androidContext(),
            AppDatabase::class.java,
            "lingualive.db"
        ).build()
    }
    single { get<AppDatabase>().translationDao() }

    // DataStore
    single { SettingsDataStore(androidContext()) }

    // Repository
    single { TranslationRepository(get()) }

    // Engines
    single<TranslatorEngine> { NLLBTranslator() }
    single<ASREngine> { SherpaSenseVoiceASR() }
    single<TTSEngine> { PiperTTS() }
    single<OCREngine> { PaddleOCR() }

    // ViewModels
    viewModel { TextViewModel(get()) }
    viewModel { VoiceViewModel(get(), get(), get()) }
    viewModel { CameraViewModel(get(), get()) }
    viewModel { HistoryViewModel(get()) }
    viewModel { SettingsViewModel(get()) }
    viewModel { LangPackViewModel() }
}

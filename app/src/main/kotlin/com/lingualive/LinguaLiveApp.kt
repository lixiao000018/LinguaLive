package com.lingualive

import android.app.Application
import com.lingualive.di.appModule
import com.lingualive.engine.asr.ASREngine
import com.lingualive.engine.ocr.OCREngine
import com.lingualive.engine.translator.TranslatorEngine
import com.lingualive.engine.tts.TTSEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class LinguaLiveApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@LinguaLiveApp)
            modules(appModule)
        }
        initializeEngines()
    }

    private fun initializeEngines() {
        val modelDir = filesDir.resolve("models").absolutePath

        val translator: TranslatorEngine by inject()
        val asr: ASREngine by inject()
        val tts: TTSEngine by inject()
        val ocr: OCREngine by inject()

        appScope.launch {
            try { translator.initialize("$modelDir/nllb") } catch (_: Throwable) {}
        }
        appScope.launch {
            try { asr.initialize("$modelDir/sensevoice") } catch (_: Throwable) {}
        }
        appScope.launch {
            try { tts.initialize("$modelDir/piper") } catch (_: Throwable) {}
        }
        appScope.launch {
            try { ocr.initialize("$modelDir/paddleocr") } catch (_: Throwable) {}
        }
    }
}

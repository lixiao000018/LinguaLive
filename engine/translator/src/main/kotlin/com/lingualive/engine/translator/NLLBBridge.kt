package com.lingualive.engine.translator

object NLLBBridge {
    private var loaded = false

    init {
        try {
            System.loadLibrary("lingualive_translator")
            loaded = true
        } catch (_: UnsatisfiedLinkError) {
            loaded = false
        }
    }

    fun translate(modelDir: String, text: String, srcLang: String, tgtLang: String): String {
        if (!loaded) return ""
        return nativeTranslate(modelDir, text, srcLang, tgtLang)
    }

    fun translateFast(modelDir: String, text: String, srcLang: String, tgtLang: String): String {
        if (!loaded) return ""
        return nativeTranslateFast(modelDir, text, srcLang, tgtLang)
    }

    fun isNativeAvailable(): Boolean = loaded

    private external fun nativeTranslate(
        modelDir: String, text: String, srcLang: String, tgtLang: String
    ): String

    private external fun nativeTranslateFast(
        modelDir: String, text: String, srcLang: String, tgtLang: String
    ): String
}

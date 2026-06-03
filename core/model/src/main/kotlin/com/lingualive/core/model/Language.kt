package com.lingualive.core.model

data class Language(
    val code: String,
    val name: String,
    val nativeName: String,
    val nllbCode: String
) {
    companion object {
        val Chinese = Language("zh", "Chinese", "中文", "zho_Hans")
        val ChineseTraditional = Language("zh-TW", "Chinese (Traditional)", "繁體中文", "zho_Hant")
        val English = Language("en", "English", "English", "eng_Latn")
        val French = Language("fr", "French", "Français", "fra_Latn")
        val German = Language("de", "German", "Deutsch", "deu_Latn")
        val Italian = Language("it", "Italian", "Italiano", "ita_Latn")
        val Portuguese = Language("pt", "Portuguese", "Português", "por_Latn")
        val Japanese = Language("ja", "Japanese", "日本語", "jpn_Jpan")
        val Korean = Language("ko", "Korean", "한국어", "kor_Hang")

        val coreLanguages = listOf(
            Chinese, ChineseTraditional, English, French, German,
            Italian, Portuguese, Japanese, Korean
        )
    }
}

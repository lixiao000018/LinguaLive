package com.lingualive.engine.translator

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

class SentencePieceTokenizer(modelPath: String) {

    private val pieces: List<String>
    private val pieceToId: Map<String, Int>
    val eosId: Long = 2L
    private val padId: Long = 1L
    private val bosId: Long = 0L

    private val langCodeToId: Map<String, Long>

    init {
        val vocabFile = File(modelPath).parentFile?.resolve("vocabulary.json")
        if (vocabFile != null && vocabFile.exists()) {
            val content = vocabFile.readText()
            pieces = parseVocabJson(content)
        } else {
            pieces = listOf("<s>", "<pad>", "</s>")
        }
        pieceToId = pieces.mapIndexed { index, piece -> piece to index }.toMap()

        langCodeToId = pieceToId.entries
            .filter { it.key.startsWith("__") && it.key.endsWith("__") }
            .associate { it.key.removePrefix("__").removeSuffix("__") to it.value.toLong() }
    }

    fun encode(text: String, sourceLang: String): LongArray {
        val langId = langCodeToId[sourceLang] ?: bosId
        val tokens = simpleTokenize(text)
        val ids = mutableListOf<Long>()
        ids.add(langId)
        for (token in tokens) {
            val id = pieceToId[token]?.toLong()
            if (id != null) {
                ids.add(id)
            } else {
                for (ch in token) {
                    val charId = pieceToId["▁$ch"] ?: pieceToId[ch.toString()]
                    if (charId != null) ids.add(charId.toLong())
                }
            }
        }
        ids.add(eosId)
        return ids.toLongArray()
    }

    fun getDecoderStartIds(targetLang: String): LongArray {
        val langId = langCodeToId[targetLang] ?: eosId
        return longArrayOf(eosId, langId)
    }

    fun decode(ids: LongArray): String {
        val sb = StringBuilder()
        for (id in ids) {
            if (id == eosId || id == bosId || id == padId) continue
            val idx = id.toInt()
            if (idx in pieces.indices) {
                val piece = pieces[idx]
                if (piece.startsWith("__") && piece.endsWith("__")) continue
                sb.append(piece.replace("▁", " "))
            }
        }
        return sb.toString().trim()
    }

    private fun simpleTokenize(text: String): List<String> {
        val result = mutableListOf<String>()
        val words = text.split(Regex("\\s+"))
        for ((i, word) in words.withIndex()) {
            val prefix = if (i == 0) "" else "▁"
            result.add("$prefix$word")
        }
        return result
    }

    private fun parseVocabJson(content: String): List<String> {
        val result = mutableListOf<String>()
        val cleaned = content.trim().removePrefix("{").removeSuffix("}")
        val entries = cleaned.split(",")
        val map = mutableMapOf<Int, String>()
        for (entry in entries) {
            val parts = entry.split(":")
            if (parts.size == 2) {
                val key = parts[0].trim().removeSurrounding("\"")
                val value = parts[1].trim().removeSurrounding("\"").toIntOrNull()
                if (value != null) {
                    map[value] = key
                }
            }
        }
        val maxId = map.keys.maxOrNull() ?: 0
        for (i in 0..maxId) {
            result.add(map[i] ?: "<unk>")
        }
        return result
    }
}

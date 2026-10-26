package com.usaginoyami.calc

import java.util.Base64

data class HistoryItem(val expression: String, val result: String)

/** Histórico em texto: uma conta por linha, expressão e resultado em Base64 separados por tab. Só Kotlin/Java puro (testável). */
object HistoryCodec {
    const val MAX_ITEMS = 100

    fun encode(items: List<HistoryItem>): String = items.take(MAX_ITEMS).joinToString("\n") {
        b64(it.expression) + "\t" + b64(it.result)
    }

    fun decode(text: String): List<HistoryItem> = text.lineSequence().mapNotNull { line ->
        val parts = line.split('\t')
        if (parts.size != 2) return@mapNotNull null
        try {
            HistoryItem(unb64(parts[0]), unb64(parts[1]))
        } catch (e: IllegalArgumentException) {
            null
        }
    }.take(MAX_ITEMS).toList()

    private fun b64(s: String) = Base64.getEncoder().encodeToString(s.toByteArray(Charsets.UTF_8))
    private fun unb64(s: String) = String(Base64.getDecoder().decode(s), Charsets.UTF_8)
}

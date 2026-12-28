package com.bibliatraduzida.reader

import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import org.json.JSONObject

internal data class LiturgyReading(
    val book: String,
    val reference: String,
    val refrain: String,
    val notices: List<String>,
    val chapters: Map<Int, Int?>,
    val lines: List<LiturgyLine>,
)

internal data class LiturgyLine(
    val chapter: Int,
    val number: Int,
    val jump: Boolean,
    val stanza: Boolean,
    val newChapter: Boolean,
    val verse: Verse?,
    val accessError: Boolean,
    val notes: Map<String, Note>,
)

// Os limites do índice são posições UTF-16 no JSON, antes de remover a
// marcação. Uma atualização do acervo pode invalidá-los para um só versículo.
private fun JSONObject.excerpt(raw: String): String? {
    if (isNull("parte") && isNull("inicio") && isNull("fim")) return raw
    val start = opt("inicio") as? Int ?: return null
    val end = opt("fim") as? Int ?: return null
    if (start < 0 || start >= end || end > raw.length) return null
    val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
    if (digest.toHexString() != optString("revisao")) return null
    return raw.substring(start, end)
}

private class ReadingChapter(json: String) {
    private val parser = ChapterParser(JSONObject(json))
    private val items = mutableMapOf<Int, Pair<Verse, JSONObject>>()
    val notes = parser.parse { verse, item -> items[verse.number] = verse to item }.notes

    fun select(number: Int, part: JSONObject, last: Boolean): Verse? {
        val (verse, item) = items[number] ?: return null
        val full = item.getString("texto")
        val text = part.excerpt(full) ?: return null
        if (last && text == full && verse.heading.text.isEmpty()) return verse
        // Títulos de seção e estrofe não entram no recorte. Quando o mesmo
        // versículo aparece em duas partes, a nota legada fica só na última.
        return parser.verse(item, number, text, verse.occurrence, section = verse.section, includeEndnotes = last)
    }
}

internal fun liturgyReadings(
    blocks: List<JSONObject>,
    load: (book: String, chapter: Int) -> String,
): List<LiturgyReading> {
    // A Vigília pode usar o mesmo capítulo em leituras diferentes. Uma falha
    // só afeta as linhas daquele capítulo e uma nova consulta tenta de novo.
    val cache = mutableMapOf<Pair<String, Int>, ReadingChapter?>()
    fun chapter(book: String, number: Int): ReadingChapter? {
        val key = book to number
        if (key !in cache) cache[key] = try {
            ReadingChapter(load(book, number))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
        return cache[key]
    }

    return blocks.map { block ->
        val book = block.getString("livro")
        val refrain = block.optString("refrao")
        val reference = block.getString("referencia").removeSuffix(refrain).trim()
        val psalm = block.getString("tipo") == "Salmo"
        val chapters = linkedMapOf<Int, Int?>()
        val parts = block.getJSONArray("versiculos")
        val lines = List(parts.length()) { i ->
            val part = parts.getJSONObject(i)
            val previous = parts.optJSONObject(i - 1)
            val next = parts.optJSONObject(i + 1)
            val n = part.getInt("capitulo")
            val number = part.getInt("versiculo")
            val last = next?.getInt("capitulo") != n || next.getInt("versiculo") != number
            if (n !in chapters) chapters[n] = number
            val data = chapter(book, n)
            LiturgyLine(
                n, number, jump = part.optBoolean("saltoAntes"),
                stanza = psalm && part.opt("grupo") != previous?.opt("grupo"),
                newChapter = n != previous?.getInt("capitulo"),
                verse = data?.select(number, part, last),
                accessError = data == null,
                notes = data?.notes.orEmpty(),
            )
        }
        val notices = buildList {
            val status = block.optString("estado")
            when (status) {
                "pendente" -> add("Correspondência em revisão")
                "ampliado" -> add("Trecho ampliado em 1950")
                "parcial" -> add("Trecho com lacuna em 1950")
            }
            val gaps = block.optJSONArray("lacunas")
            if (gaps != null) for (i in 0 until gaps.length()) {
                val gap = gaps.getJSONObject(i)
                val context = gap.getString("contexto1950")
                add("${gap.getString("origem")} — ${gap.getString("problema")}\nEm 1950 · $context")
                // O contexto de Ester 4, por exemplo, é o capítulo 14 de 1950.
                // A remissão não autoriza preencher o trecho com o capítulo.
                if (status == "pendente") {
                    val n = context.substringBefore(',').toIntOrNull()
                    if (n != null && n > 0) chapters[n] = null
                }
            }
            val messages = block.optJSONArray("avisos")
            if (messages != null) for (i in 0 until messages.length()) add(messages.getString(i))
        }
        LiturgyReading(book, reference, refrain, notices, chapters, lines)
    }
}

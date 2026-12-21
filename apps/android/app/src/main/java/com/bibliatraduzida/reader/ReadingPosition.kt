package com.bibliatraduzida.reader

import org.json.JSONException
import org.json.JSONObject

/** A largura e a escala mudam as quebras. O tamanho vertical só limita o fim da lista. */
data class ReadingWidth(val pixels: Int, val density: Float, val fontScale: Float)

data class LineAnchor(val character: Int, val textHash: Int, val fraction: Float)

internal fun Chapter.readingText(item: Int): RichText? = when {
    item == 0 -> summary
    item <= verses.size -> verses.getOrNull(item - 1)?.text
    else -> bios.getOrNull(item - verses.size - 1)
}

/** Só o ponto de leitura mais recente. Nenhum texto ou lista de visitas é persistido. */
data class ReadingPosition(
    val location: Location,
    val item: Int,
    val offset: Int,
    val barOffset: Float,
    val verse: VerseAnchor?,
    val width: ReadingWidth? = null,
    val line: LineAnchor? = null,
    val atEnd: Boolean = false,
    val compared: List<String> = emptyList(),
) {
    // A âncora acompanha o versículo se a edição ganhar linhas. Para o título,
    // biografias e rodapé, que não têm número de versículo, usar o item da lista.
    fun index(chapter: Chapter) = verse?.listIndex(chapter)
        ?: item.coerceIn(0, chapter.verses.size + chapter.bios.size + 1)

    fun sameVerse(chapter: Chapter): Boolean {
        val original = verse ?: return line == null || line.textHash == chapter.readingText(item)?.text?.hashCode()
        val match = chapter.verses.getOrNull(index(chapter) - 1) ?: return false
        return original.number == match.number && original.occurrence == match.occurrence &&
            (line == null || line.textHash == match.text.text.hashCode())
    }

    fun encode(): String = JSONObject()
        .put("edition", location.editionId).put("book", location.bookId).put("chapter", location.number)
        .put("item", item).put("offset", offset).put("bar", barOffset.toDouble())
        .put("verse", verse?.number).put("occurrence", verse?.occurrence)
        .put("width", width?.pixels).put("density", width?.density).put("font", width?.fontScale)
        .put("character", line?.character).put("textHash", line?.textHash).put("fraction", line?.fraction)
        .put("compare", compared.joinToString(",")).put("end", atEnd).toString()

    companion object {
        fun decode(raw: String?, editions: List<Edition>): ReadingPosition? {
            if (raw == null) return null
            return try {
                val data = JSONObject(raw)
                val edition = editions.find { it.id == data.getString("edition") } ?: return null
                val book = edition.books.find { it.id == data.getString("book") } ?: return null
                fun int(key: String) = data.get(key) as? Int ?: throw JSONException(key)
                fun float(key: String): Float = (data.get(key) as? Number)?.toFloat()
                    ?.takeIf { it.isFinite() } ?: throw JSONException(key)
                val number = int("chapter")
                if (number !in book.chapters) return null
                val verse = if (data.has("verse")) {
                    VerseAnchor(int("verse"), int("occurrence")).takeIf { it.number >= 0 && it.occurrence > 0 }
                        ?: return null
                } else null
                // As posições da versão 0.2.2 não têm metadados de composição.
                val width = if (data.has("width")) {
                    ReadingWidth(int("width"), float("density"), float("font"))
                        .takeIf { it.pixels > 0 && it.density > 0 && it.fontScale > 0 } ?: return null
                } else null
                val line = if (data.has("character")) {
                    LineAnchor(int("character"), int("textHash"), float("fraction"))
                        .takeIf { it.character >= 0 && it.fraction in 0f..1f } ?: return null
                } else null
                val offset = int("offset")
                val item = int("item")
                if (offset !in 0..1_000_000 || item < 0) return null
                ReadingPosition(
                    Location(edition.id, book.id, number), item, offset, float("bar").coerceAtMost(0f),
                    verse, width, line, data.optBoolean("end"),
                    editions.comparisonIds(edition.id, data.optString("compare").split(',')),
                )
            } catch (_: JSONException) {
                null
            }
        }
    }
}

package com.bibliatraduzida.reader

import org.json.JSONException
import org.json.JSONObject

/** Só o ponto de leitura mais recente. Nenhum texto ou lista de visitas é persistido. */
data class ReadingPosition(
    val location: Location,
    val item: Int,
    val offset: Int,
    val barOffset: Float,
    val verse: VerseAnchor?,
) {
    // A âncora acompanha o versículo se a edição ganhar linhas. Para o título,
    // biografias e rodapé, que não têm número de versículo, usar o item da lista.
    fun index(chapter: Chapter) = verse?.listIndex(chapter)
        ?: item.coerceIn(0, chapter.verses.size + chapter.bios.size + 1)

    fun encode(): String = JSONObject()
        .put("edition", location.editionId).put("book", location.bookId).put("chapter", location.number)
        .put("item", item).put("offset", offset).put("bar", barOffset.toDouble())
        .put("verse", verse?.number).put("occurrence", verse?.occurrence).toString()

    companion object {
        fun decode(raw: String?, editions: List<Edition>): ReadingPosition? {
            if (raw == null) return null
            return try {
                val data = JSONObject(raw)
                val edition = editions.find { it.id == data.getString("edition") } ?: return null
                val book = edition.books.find { it.id == data.getString("book") } ?: return null
                val number = data.getInt("chapter")
                if (number !in book.chapters) return null
                val verse = if (data.has("verse")) VerseAnchor(data.getInt("verse"), data.getInt("occurrence")) else null
                ReadingPosition(
                    Location(edition.id, book.id, number), data.getInt("item").coerceAtLeast(0),
                    data.getInt("offset").coerceAtLeast(0), data.getDouble("bar").toFloat().coerceAtMost(0f), verse,
                )
            } catch (_: JSONException) {
                null
            }
        }
    }
}

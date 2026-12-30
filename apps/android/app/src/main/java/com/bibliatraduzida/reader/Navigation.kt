package com.bibliatraduzida.reader

import org.json.JSONArray

data class Location(val editionId: String, val bookId: String, val number: Int) {
    val path get() = "edicoes/$editionId/$bookId/$number.json"
}

data class Book(
    val id: String,
    val title: String,
    val shortTitle: String,
    val group: String,
    val testament: String,
    val chapters: List<Int>,
    val indexTitle: String = shortTitle,
    val hasIntroduction: Boolean = false,
    val introductionPdf: String = "",
)

data class Edition(val id: String, val name: String, val language: String, val books: List<Book>) {
    fun book(id: String): Book = books.first { it.id == id }

    fun neighbor(current: Location, direction: Int): Location? {
        require(direction == -1 || direction == 1)
        val book = book(current.bookId)
        val next = book.chapters.indexOf(current.number) + direction
        book.chapters.getOrNull(next)?.let { return current.copy(number = it) }
        val other = books.getOrNull(books.indexOf(book) + direction) ?: return null
        return Location(id, other.id, if (direction > 0) other.chapters.first() else other.chapters.last())
    }
}

fun parseNavigation(json: String): List<Edition> {
    val catalog = JSONArray(json)
    return List(catalog.length()) { i ->
        val edition = catalog.getJSONObject(i)
        val books = edition.getJSONArray("livros")
        val id = edition.getString("id")
        Edition(id, edition.getString("edicao"), edition.getString("idioma"), List(books.length()) { j ->
            val book = books.getJSONObject(j)
            val chapters = book.getJSONArray("capitulos")
            val title = book.getString("titulo")
            val shortTitle = when {
                id == "figueiredo" && title.length <= 14 -> title
                else -> book.optString("tituloIndice", book.getString("abreviacao"))
            }
            Book(
                book.getString("id"), title, shortTitle, book.getString("grupo"), book.getString("testamento"),
                List(chapters.length()) { chapters.getInt(it) },
                indexTitle = book.optString("nomeIndice", shortTitle),
                hasIntroduction = book.optBoolean("temIntroducao"),
                introductionPdf = publicPdfPath(book.optString("pdfIntroducao")),
            )
        })
    }
}

// A posição na lista inclui o título no item zero. A numeração lógica incorpora a seção bis.
data class VerseAnchor(val number: Int, val occurrence: Int) {
    fun listIndex(chapter: Chapter): Int {
        val verses = chapter.verses
        val exact = verses.indexOfFirst { it.number == number && it.occurrence == occurrence }
        if (exact >= 0) return exact + 1
        return verses.indexOfFirst { it.number >= number }.let { if (it < 0) verses.size else it + 1 }
    }
}

package com.bibliatraduzida.reader

import org.json.JSONObject

data class BookIndex(
    val introduction: List<IntroParagraph>,
    val entries: List<IndexEntry>,
) {
    val hasSummaries = entries.any {
        it.summary.text.isNotEmpty() || it.sectionTitle.text.isNotEmpty() || it.sectionSummary.text.isNotEmpty()
    }
}

data class IndexEntry(
    val number: Int,
    val summary: RichText = RichText(""),
    val caps: Boolean = false,
    val sectionTitle: RichText = RichText(""),
    val sectionSummary: RichText = RichText(""),
    val notes: Map<String, Note> = emptyMap(),
)

/** Nas introduções, cada chamada conserva o href original, inclusive a âncora. */
data class IntroParagraph(
    val text: RichText,
    val heading: Boolean,
    val footnote: Boolean,
    val id: String?,
)

fun parseBookIndex(bookJson: String, summariesJson: String): BookIndex {
    val book = JSONObject(bookJson)
    val chapters = book.getJSONArray("capitulos")
    // O arquivo de sumários é esparso. Só o índice editorial determina a ordem.
    val summaries = JSONObject(summariesJson)
    val entries = List(chapters.length()) { i ->
        val number = chapters.getInt(i)
        val data = summaries.optJSONObject(number.toString())
        if (data == null) IndexEntry(number) else ChapterParser(data).indexEntry(number)
    }
    return BookIndex(parseIntroduction(book.optString("introducao")), entries)
}

private val block = Regex("""<(p|h[1-4])(?: id="[^"]+")?>(.*?)</\1>""", RegexOption.DOT_MATCHES_ALL)
private val anchor = Regex(""" id="([^"]+)"""")
private const val FOOTNOTE = """<em class="footnote">"""

// Um parágrafo por item da lista. As notas aparecem no próprio fluxo, como no impresso.
private fun parseIntroduction(source: String): List<IntroParagraph> = buildList {
    var cursor = 0
    for (match in block.findAll(source)) {
        require(source.substring(cursor, match.range.first).isBlank()) { "Texto fora de um parágrafo da introdução" }
        cursor = match.range.last + 1
        val (tag, body) = match.destructured
        val id = anchor.find(match.value)?.groupValues?.get(1)
        val footnote = id != null || "<small" in body || FOOTNOTE in body
        val markup = body.replace(anchor, "").replace(FOOTNOTE, "<em>")
        val text = parseText(markup, introduction = true)
        val heading = tag != "p" || text.bold.singleOrNull() == text.text.indices ||
            (isEmpty() && '<' !in body && body == body.uppercase())
        add(IntroParagraph(text, heading, footnote, id))
    }
    require(source.substring(cursor).isBlank()) { "Fim de introdução não reconhecido" }
}

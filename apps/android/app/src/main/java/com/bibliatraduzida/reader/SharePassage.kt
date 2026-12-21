package com.bibliatraduzida.reader

import java.net.URLEncoder

/** Índices de Chapter.verses e limites UTF-16 do texto visível, com fim exclusivo. */
internal data class PassageRange(val first: Int, val start: Int, val last: Int, val end: Int)

internal data class SharePart(val number: String, val text: RichText, val heading: RichText)

internal data class SharedPassage(
    val reference: String,
    val edition: String,
    val link: String,
    val parts: List<SharePart>,
    val wholeChapter: Boolean,
) {
    // O comando Copiar das alças mantém a seleção literal. A mensagem cita
    // cada linha com sua numeração impressa, inclusive nas extremidades cortadas.
    val text: String get() = body(wholeChapter)
    private fun body(numbered: Boolean) = buildString {
        parts.forEachIndexed { index, part ->
            if (index > 0) append('\n')
            if (part.heading.text.isNotEmpty()) appendLine(part.heading.text)
            if (numbered && part.number.isNotEmpty()) append(part.number).append(' ')
            append(part.text.text)
        }
    }
    val citation get() = "${body(true)}\n\n$reference\n$edition"
    val message get() = "$citation\n\n$link"
}

internal fun Chapter.fullVerseRange(first: Int, last: Int = first): PassageRange {
    val end = maxOf(first, last)
    return PassageRange(minOf(first, last), 0, end, verses[end].text.text.length)
}

internal fun Verse.printedReference(chapter: String, last: Verse? = null): String = buildString {
    append(chapter)
    if (section.isNotEmpty()) append(" ($section)")
    if (printedNumber.isNotEmpty()) append(", $printedNumber")
    else if (last != null) append(", epígrafe")
    if (last != null) {
        if (section != last.section) append(" – ${last.section}, ") else append('–')
        append(last.printedNumber)
    }
}

internal fun Chapter.toSharedPassage(
    edition: Edition,
    location: Location,
    range: PassageRange? = null,
    primary: Location = location,
    compared: List<String> = emptyList(),
): SharedPassage? {
    if (location.editionId != edition.id || location.number != number || verses.isEmpty()) return null
    if (primary.bookId != location.bookId || primary.number != location.number) return null
    if (edition.id != primary.editionId && edition.id !in compared) return null
    val book = edition.books.firstOrNull { it.id == location.bookId } ?: return null
    val (first, start, last, end) = when {
        range == null -> fullVerseRange(0, verses.lastIndex)
        range.first > range.last || (range.first == range.last && range.start > range.end) ->
            PassageRange(range.last, range.end, range.first, range.start)
        else -> range
    }
    if (first !in verses.indices || last !in verses.indices ||
        start !in 0..verses[first].text.text.length || end !in 0..verses[last].text.text.length) return null

    val selected = (first..last).mapNotNull { index ->
        val verse = verses[index]
        val from = if (index == first) start else 0
        val to = if (index == last) end else verse.text.text.length
        val body = verse.text.sliceForSharing(from, to) ?: return@mapNotNull null
        val heading = if (range == null) verse.heading else RichText("")
        verse to SharePart(verse.printedNumber, body, heading)
    }
    val initial = selected.firstOrNull()?.first ?: return null
    val chapter = "${book.title} $number"
    val finalVerse = if (selected.size == 1) null else selected.last().first
    val reference = if (range == null) chapter else initial.printedReference(chapter, finalVerse)
    // A citação é da célula escolhida. O link reabre a comparação na edição
    // principal e usa o número lógico, inclusive na segunda seção dos Salmos.
    val link = buildString {
        append(primary.chapterUrl)
        if (compared.isNotEmpty()) append("?compare=").append(URLEncoder.encode(compared.joinToString(","), "UTF-8"))
        if (range != null && initial.number > 0) append(if (compared.isEmpty()) "?v=" else "&v=").append(initial.number)
    }
    return SharedPassage(reference, edition.name, link, selected.map { it.second }, range == null)
}

private fun RichText.sliceForSharing(start: Int, end: Int): RichText? {
    // As chamadas geradas pelo leitor são anexadas ao fim pelo ChapterParser.
    val limit = minOf(end, calls.firstOrNull { it.synthetic }?.start ?: text.length)
    return if (start >= limit) null else slice(start, limit)
}

/** Conserva a formatação e os vínculos entre os limites do trecho visível. */
internal fun RichText.slice(start: Int, limit: Int): RichText {
    if (start == 0 && limit == text.length) return this

    fun clip(spans: List<IntRange>) = spans.mapNotNull {
        val left = maxOf(start, it.first)
        val right = minOf(limit, it.last + 1)
        if (left < right) (left - start) until (right - start) else null
    }
    val visibleCalls = calls.mapNotNull {
        val left = maxOf(start, it.start)
        val right = minOf(limit, it.end)
        if (left < right) it.copy(start = left - start, end = right - start) else null
    }
    return RichText(text.substring(start, limit), visibleCalls, clip(italics), clip(bold), clip(superscript))
}

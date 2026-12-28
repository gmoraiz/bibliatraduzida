package com.bibliatraduzida.reader

import java.net.URI
import java.net.URISyntaxException
import java.net.URLDecoder

private const val DOMAIN = "bibliatraduzida.com"

internal val Location.chapterUrl get() = "https://$DOMAIN/$editionId/$bookId/$number/"

/** Um endereço público só pode apontar para identificadores do catálogo instalado. */
internal sealed interface ReadingLink {
    data object Resume : ReadingLink
    data class Index(val screen: Screen) : ReadingLink
    data class Passage(
        val location: Location,
        val verse: VerseAnchor?,
        val compared: List<String> = emptyList(),
    ) : ReadingLink
}

private fun String.positiveNumber() = takeIf { it.all { digit -> digit in '0'..'9' } }
    ?.toIntOrNull()?.takeIf { it > 0 }

internal fun List<Edition>.readingLink(url: String): ReadingLink? {
    val uri = try {
        URI(url)
    } catch (_: URISyntaxException) {
        return null
    }
    if (uri.scheme !in listOf("https", "http") || !uri.rawAuthority.equals(DOMAIN, ignoreCase = true)) return null
    val path = uri.rawPath.orEmpty()
    if (path.isEmpty() || path == "/") return ReadingLink.Resume
    // Separar os parâmetros antes de decodificar uma vírgula ou um & no valor.
    val query = uri.rawQuery?.split('&').orEmpty()
    fun parameter(name: String) = query.firstOrNull { it.startsWith("$name=") }
        ?.let { URLDecoder.decode(it.substringAfter('='), "UTF-8") }
    if (path == "/liturgia/" || path == "/liturgia") {
        val section = uri.rawFragment?.takeIf { it.startsWith("leitura-") }?.removePrefix("leitura-")
        return ReadingLink.Index(Screen.Liturgy(parameter("data"), parameter("celebracao"), section?.positiveNumber()))
    }
    val parts = path.removePrefix("/").removeSuffix("/").split('/', limit = 4)
    val edition = find { it.id == parts[0] } ?: return null
    val book = edition.books.find { it.id == parts.getOrNull(1) }
        ?: return ReadingLink.Index(Screen.Catalog(edition.id))
    val chapter = parts.getOrNull(2)?.positiveNumber()
    if (parts.size != 3 || chapter == null || chapter !in book.chapters) {
        return ReadingLink.Index(Screen.Contents(edition.id, book.id, expand = false))
    }
    val compare = parameter("compare")
    val requested = if (compare == "all") map { it.id } else compare.orEmpty().split(',')
    // A web compartilha ?v=22. As introduções também usam #v-22.
    val number = parameter("v") ?: uri.rawFragment?.let { fragment ->
        when {
            fragment.startsWith("v-") -> fragment.drop(2)
            fragment.startsWith('v') -> fragment.drop(1)
            else -> null
        }
    }
    return ReadingLink.Passage(
        Location(edition.id, book.id, chapter),
        number?.positiveNumber()?.let { VerseAnchor(it, 1) },
        comparisonIds(edition.id, requested),
    )
}

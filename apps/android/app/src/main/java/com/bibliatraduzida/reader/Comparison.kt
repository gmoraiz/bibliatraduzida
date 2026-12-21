package com.bibliatraduzida.reader

/** A ordem vem do catálogo, inclusive ao receber uma lista de IDs de um link. */
internal fun List<Edition>.comparisonIds(primary: String, requested: List<String>): List<String> =
    map { it.id }.filter { it != primary && it in requested }

data class ComparisonRow(val anchor: VerseAnchor, val verses: Map<String, Verse>)

/**
 * A principal vem primeiro. Uma edição ausente em chapters falhou ao abrir;
 * uma edição carregada pode ter lacunas em uma ou mais linhas.
 */
class Comparison(val editions: List<Edition>, val chapters: Map<String, Chapter>) {
    val bioCount = chapters.values.maxOfOrNull { it.bios.size } ?: 0
    // Usar a posição lógica (inclusive no bis), nunca o algarismo impresso.
    // Cada célula conserva o versículo da própria edição para notas e compartilhamento.
    val rows: List<ComparisonRow> = run {
        val lines = sortedMapOf<VerseAnchor, MutableMap<String, Verse>>(
            compareBy(VerseAnchor::number, VerseAnchor::occurrence),
        )
        for (edition in editions) {
            val chapter = chapters[edition.id] ?: continue
            for (verse in chapter.verses) {
                val anchor = VerseAnchor(verse.number, verse.occurrence)
                lines.getOrPut(anchor) { mutableMapOf() }[edition.id] = verse
            }
        }
        lines.map { (anchor, verses) -> ComparisonRow(anchor, verses) }
    }
}

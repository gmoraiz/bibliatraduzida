package com.bibliatraduzida.reader

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bibliatraduzida.R

internal class ParallelReading(
    val grid: Comparison,
    val location: Location,
    val selection: PassageSelection,
    val marked: VerseAnchor?,
    val showNote: (String, String) -> Unit,
    val share: (String, Int) -> Unit,
    val toggle: (VerseAnchor) -> Unit,
    val remove: (String) -> Unit,
    val retry: () -> Unit,
)

@Composable
private fun EditionCells(
    editions: List<Edition>, columns: Boolean, content: @Composable (Edition) -> Unit,
) {
    if (columns) {
        Row(Modifier.fillMaxWidth().testTag("comparison-columns"), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            for (edition in editions) Box(Modifier.weight(1f)) { content(edition) }
        }
    } else {
        Column(Modifier.fillMaxWidth().testTag("comparison-stack"), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            for (edition in editions) content(edition)
        }
    }
}

@Composable
internal fun ComparisonHeading(reading: ParallelReading, columns: Boolean) {
    val grid = reading.grid
    val colors = MaterialTheme.colorScheme
    var expanded by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        for (edition in grid.editions) {
            if (edition.id !in grid.chapters) {
                Text(stringResource(R.string.compare_error, edition.name), style = MaterialTheme.typography.bodyMedium,
                    color = colors.error, textAlign = TextAlign.Center)
                TextButton(reading.retry, Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.retry), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        if (!columns) {
            val description = stringResource(if (expanded) R.string.expanded else R.string.collapsed)
            TextButton({
                expanded = !expanded
                Usage.action("sumarios", if (expanded) "abrir" else "fechar", "comparacao")
            }, Modifier.heightIn(min = 48.dp).testTag("comparison-details")
                .semantics { stateDescription = description }) {
                Text(stringResource(R.string.compare_details), style = MaterialTheme.typography.labelLarge)
                Icon(painterResource(R.drawable.ic_chevron), null, Modifier.padding(start = 8.dp)
                    .rotate(if (expanded) 180f else 0f))
            }
        }
        if (columns || expanded) {
            EditionCells(grid.editions, columns) { edition ->
                val chapter = grid.chapters[edition.id]
                val main = edition.id == reading.location.editionId
                val open = remember(edition.id, reading.showNote) { { key: String -> reading.showNote(edition.id, key) } }
                Column(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(edition.name, Modifier.weight(1f).semantics { heading() },
                            style = MaterialTheme.typography.titleMedium, color = colors.primary)
                        if (!main) {
                            IconButton({ reading.remove(edition.id) }, Modifier.testTag("remove-${edition.id}")) {
                                Icon(painterResource(R.drawable.ic_close), stringResource(R.string.compare_remove, edition.name),
                                    Modifier.size(18.dp), tint = colors.secondary)
                            }
                        }
                    }
                    if (chapter != null) {
                        if (columns || !main) {
                            if (chapter.titleNote.text.isNotEmpty()) {
                                ReadingText(chapter.titleNote, MaterialTheme.typography.bodyLarge, open,
                                    Modifier.testTag("comparison-title-${edition.id}"))
                            }
                            if (chapter.summary.text.isNotBlank()) {
                                ReadingText(chapter.summary, MaterialTheme.typography.bodyMedium.copy(
                                    fontStyle = FontStyle.Italic, color = colors.secondary), open,
                                    Modifier.testTag("comparison-summary-${edition.id}"))
                            }
                        }
                        ChapterSource(edition, chapter, reading.location)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChapterSource(edition: Edition, chapter: Chapter, location: Location) {
    val pdf = edition.id in printedEditions
    val url = if (pdf) location.chapterPdf(edition.id) else chapter.sourceLink ?: return
    val open = openSource()
    val label = if (pdf) stringResource(pdfTitle(url)) else stringResource(R.string.source_wiki, edition.name)
    TextButton({ open(url) }, Modifier.heightIn(min = 48.dp).testTag("source-${edition.id}")
        .semantics { contentDescription = label }) {
        Text(stringResource(if (pdf) R.string.compare_pdf else R.string.compare_wiki),
            style = MaterialTheme.typography.labelLarge)
        Icon(painterResource(if (pdf) R.drawable.ic_document else R.drawable.ic_external), null,
            Modifier.padding(start = 6.dp).size(17.dp))
    }
}

// Observar apenas o toque curto ainda livre. Consumir a pressão inicial com
// clickable impediria a virada de página, a seleção e as chamadas em linha.
private fun Modifier.markOnTap(anchor: VerseAnchor, toggle: (VerseAnchor) -> Unit) =
    pointerInput(anchor, toggle) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            while (true) {
                val change = awaitPointerEvent().changes.singleOrNull() ?: break
                if (change.isConsumed || change.id != down.id ||
                    change.uptimeMillis - down.uptimeMillis >= viewConfiguration.longPressTimeoutMillis ||
                    (change.position - down.position).getDistance() > viewConfiguration.touchSlop) break
                if (!change.pressed) {
                    change.consume()
                    toggle(anchor)
                    break
                }
            }
        }
    }

internal fun LazyListScope.comparisonRows(reading: ParallelReading, columns: Boolean, body: TextStyle, gutter: Dp) {
    val grid = reading.grid
    items(grid.rows, key = { "${it.anchor.number}/${it.anchor.occurrence}" }, contentType = { "parallel" }) { row ->
        val colors = MaterialTheme.colorScheme
        val type = MaterialTheme.typography
        val marked = reading.marked == row.anchor
        val key = "${row.anchor.number}/${row.anchor.occurrence}"
        val action = stringResource(if (marked) R.string.compare_unmark else R.string.compare_mark)
        Column(Modifier.fillMaxWidth().testTag("comparison-$key").markOnTap(row.anchor, reading.toggle)) {
            HorizontalDivider(Modifier.padding(top = 6.dp, bottom = 12.dp), color = colors.outlineVariant)
            // Se apenas uma tradução começa outra seção ou estrofe, reservar
            // a mesma altura nas outras colunas antes de iniciar o texto.
            if (columns && row.verses.values.any { it.heading.text.isNotBlank() }) {
                EditionCells(grid.editions, true) { edition ->
                    val heading = row.verses[edition.id]?.heading ?: return@EditionCells
                    if (heading.text.isNotBlank()) {
                        ReadingText(heading, type.bodyMedium.copy(color = colors.onSurfaceVariant),
                            { reading.showNote(edition.id, it) },
                            Modifier.semantics { heading() }.padding(start = gutter + 10.dp, bottom = 8.dp))
                    }
                }
            }
            EditionCells(grid.editions, columns) { edition ->
                val id = edition.id
                val verse = row.verses[id] ?: return@EditionCells
                val primary = id == reading.location.editionId
                val index = remember(verse, grid) { grid.chapters.getValue(id).verses.indexOfFirst { it === verse } }
                val open = remember(id, reading.showNote) { { target: String -> reading.showNote(id, target) } }
                val lines = remember(verse) { ReadingLines() }
                Column(Modifier.fillMaxWidth().semantics { isTraversalGroup = true }) {
                    Text(edition.name, Modifier.padding(start = gutter + 10.dp, bottom = 5.dp).semantics {
                        onClick(action) { reading.toggle(row.anchor); true }
                    }, style = type.labelLarge, color = if (primary) colors.primary else colors.secondary)
                    VerseRow(verse, body, open, reading.selection.turn, gutter, lines, marked,
                        { reading.share(id, index) }, reading.selection, index, edition, if (primary) "" else "$id-",
                        showHeading = !columns)
                }
            }
        }
    }
    items(grid.bioCount, key = { "bio-$it" }) { index ->
        EditionCells(grid.editions, columns) { edition ->
            val bio = grid.chapters[edition.id]?.bios?.getOrNull(index) ?: return@EditionCells
            Column {
                Text(edition.name, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                SelectablePassage(bio, MaterialTheme.typography.bodyMedium,
                    { reading.showNote(edition.id, it) }, reading.selection.turn)
            }
        }
    }
}

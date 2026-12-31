package com.bibliatraduzida.reader

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.bibliatraduzida.R
import kotlinx.coroutines.launch

@Composable
internal fun BookScreen(
    editions: List<Edition>, edition: Edition, book: Book, index: BookIndex, expand: Boolean,
    dark: Boolean, toggleTheme: () -> Unit, reader: () -> Unit, back: () -> Unit, openEditions: () -> Unit,
    catalog: () -> Unit, alternative: (String) -> Unit, read: (Location, VerseAnchor?) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val scope = rememberCoroutineScope()
    val list = rememberLazyGridState()
    val single = index.entries.size == 1
    val intro = index.introduction
    var expanded by rememberSaveable { mutableStateOf(expand && intro.isNotEmpty()) }
    if (expanded) PanelView("introducao", "indice_livro")
    var summaries by rememberSaveable { mutableStateOf(index.hasSummaries) }
    // O cálculo de colunas e o conteúdo devem usar a mesma versão do modo.
    val showSummaries = summaries
    var noteChapter by rememberSaveable { mutableIntStateOf(0) }
    var noteKey by rememberSaveable { mutableStateOf<String?>(null) }
    var highlight by rememberSaveable { mutableStateOf<String?>(null) }
    // Título, controle da introdução, atalho, parágrafos e ações finais.
    val controls = 1 + (if (intro.isEmpty()) 0 else 1) + (if (expanded) intro.size + 2 else 0)
    fun jump(position: Int) { scope.launch { list.animateScrollToItem(position) } }
    fun choose(number: Int) = read(Location(edition.id, book.id, number), null)
    val source = openSource()
    val follow: (String) -> Unit = { link ->
        when {
            link.startsWith("#") -> {
                val id = link.drop(1)
                val i = intro.indexOfFirst { it.id == id }
                if (i >= 0) {
                    highlight = id
                    jump(3 + i)
                }
            }
            link.startsWith("/pdfs/") -> source("https://bibliatraduzida.com$link")
            else -> {
                val target = editions.readingLink("https://bibliatraduzida.com$link")
                if (target is ReadingLink.Passage) read(target.location, target.verse)
            }
        }
    }
    val pane = stringResource(R.string.book_pane, book.indexTitle, edition.name)
    Column(Modifier.widthIn(max = 730.dp).fillMaxSize().semantics { paneTitle = pane },
        horizontalAlignment = Alignment.CenterHorizontally) {
        IndexBar(edition.name, dark, toggleTheme, reader, back, openEditions, if (list.canScrollBackward) ({ jump(0) }) else null, catalog)
        LazyVerticalGrid(
            columns = GridCells.Adaptive(chapterCellSize()), state = list,
            modifier = Modifier.fillMaxSize().testTag("book-index"),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            item("heading", span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.padding(top = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    SectionLabel(book.group)
                    Text(book.title, Modifier.padding(top = 8.dp).semantics { heading() },
                        style = type.headlineLarge.copy(lineBreak = LineBreak.Heading), textAlign = TextAlign.Center)
                    Ornament()
                }
            }
            if (intro.isNotEmpty()) {
                item("introduction", span = { GridItemSpan(maxLineSpan) }) {
                    val state = stringResource(if (expanded) R.string.expanded else R.string.collapsed)
                    val angle by animateFloatAsState(if (expanded) 180f else 0f, label = "Introdução")
                    Column {
                        HorizontalDivider(color = colors.outlineVariant)
                        Row(
                            Modifier.fillMaxWidth().testTag("introduction").semantics { stateDescription = state }
                                .clickable(role = Role.Button) { expanded = !expanded; highlight = null }
                                .heightIn(min = 58.dp).padding(horizontal = 4.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(stringResource(R.string.introduction), Modifier.weight(1f),
                                style = type.bodyLarge, fontStyle = FontStyle.Italic, color = colors.primary)
                            Icon(painterResource(R.drawable.ic_chevron), null, Modifier.size(24.dp).rotate(angle), colors.primary)
                        }
                        HorizontalDivider(color = colors.outlineVariant)
                    }
                }
                if (expanded) {
                    item("jump", span = { GridItemSpan(maxLineSpan) }) {
                        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement =
                            if (book.introductionPdf.isEmpty()) Arrangement.End else Arrangement.SpaceBetween) {
                            if (book.introductionPdf.isNotEmpty()) {
                                TextButton({ follow(book.introductionPdf) }, Modifier.testTag("intro-pdf").heightIn(min = 48.dp)) {
                                    Icon(painterResource(R.drawable.ic_document), null, Modifier.size(18.dp))
                                    Text(stringResource(R.string.compare_pdf), Modifier.padding(start = 6.dp), style = type.labelLarge)
                                }
                            }
                            TextButton({ jump(controls) }, Modifier.testTag("intro-jump").heightIn(min = 48.dp)) {
                                Text(stringResource(R.string.to_chapters), style = type.labelLarge)
                                Icon(painterResource(R.drawable.ic_up), null,
                                    Modifier.padding(start = 6.dp).size(17.dp).rotate(180f))
                            }
                        }
                    }
                    itemsIndexed(intro, key = { i, _ -> "intro-$i" }, contentType = { _, _ -> "intro" },
                        span = { _, _ -> GridItemSpan(maxLineSpan) }) { i, p ->
                        IntroText(
                            p, i, i > 0 && !intro[i - 1].heading, highlight != null && p.id == highlight,
                            follow, Modifier.animateItem(placementSpec = null),
                        )
                    }
                    item("collapse", span = { GridItemSpan(maxLineSpan) }) {
                        FlowRow(Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween) {
                            TextButton({ jump(1) }, Modifier.heightIn(min = 48.dp)) {
                                Text(stringResource(R.string.to_intro), style = type.labelLarge)
                            }
                            TextButton({ expanded = false; highlight = null; list.requestScrollToItem(1) },
                                Modifier.heightIn(min = 48.dp)) {
                                Text(stringResource(R.string.collapse), style = type.labelLarge)
                            }
                        }
                    }
                }
            }
            item("controls", span = { GridItemSpan(maxLineSpan) }) {
                if (!single) {
                    Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        ChapterCount(book)
                        if (index.hasSummaries) Box(Modifier.widthIn(max = 420.dp).padding(top = 14.dp)) {
                            Segments(listOf(stringResource(R.string.summaries), stringResource(R.string.numbers)),
                                listOf("summaries", "numbers"), if (summaries) 0 else 1,
                                icons = listOf(R.drawable.ic_list, R.drawable.ic_grid)) {
                                summaries = it == 0
                                Usage.action("indice_livro", if (summaries) "sumarios" else "numeros", "abas")
                            }
                        }
                    }
                }
            }
            items(
                index.entries, key = { it.number },
                contentType = { if (single || showSummaries && it.hasText) "summary" else "number" },
                span = { entry -> GridItemSpan(if (single || (showSummaries && entry.hasText)) maxLineSpan else 1) },
            ) { entry ->
                val number = entry.number
                if (single || showSummaries && entry.hasText) {
                    SummaryRow(book, entry, single, { choose(number) }, { key ->
                        noteChapter = number
                        noteKey = key
                    })
                } else {
                    Box(Modifier.padding(vertical = 3.dp)) {
                        ChapterNumber(book, number) { choose(number) }
                    }
                }
            }
            item("alternatives", span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Ornament()
                    IndexHeading(stringResource(R.string.alternative_editions, book.indexTitle),
                        Modifier.padding(bottom = 12.dp))
                    for (other in editions) {
                        if (other.id == edition.id || other.books.none { it.id == book.id }) continue
                        Row(
                            Modifier.fillMaxWidth().testTag("alternative-${other.id}")
                                .clickable(role = Role.Button) { alternative(other.id) }
                                .heightIn(min = 54.dp).padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(other.name, Modifier.weight(1f), style = type.bodyMedium, color = colors.primary)
                            Icon(painterResource(R.drawable.ic_chevron), null, Modifier.rotate(-90f), colors.primary)
                        }
                        HorizontalDivider(color = colors.outlineVariant)
                    }
                    Spacer(Modifier.height(14.dp))
                    BackToTop { jump(0) }
                }
            }
        }
    }
    noteKey?.let { key ->
        val entry = index.entries.first { it.number == noteChapter }
        entry.notes.resolveNote(key)?.let { NoteSheet(it) { noteKey = null } }
    }
}

private val IndexEntry.hasText: Boolean
    get() = summary.text.isNotEmpty() || sectionTitle.text.isNotEmpty() || sectionSummary.text.isNotEmpty()

@Composable
private fun IntroText(
    p: IntroParagraph, position: Int, indent: Boolean, highlighted: Boolean, follow: (String) -> Unit, modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val style = when {
        p.heading -> type.bodyLarge.copy(textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold,
            lineBreak = LineBreak.Heading, letterSpacing = if (position == 0) .8.sp else 0.sp)
        p.footnote || p.text.calls.any { it.key.startsWith("/pdfs/") } ->
            type.bodyMedium.copy(color = colors.onSurfaceVariant)
        else -> type.bodyLarge.copy(textIndent = if (indent) TextIndent(firstLine = 1.35.em) else TextIndent.None)
    }
    SelectionContainer(modifier.padding(vertical = if (p.heading) 12.dp else 5.dp)) {
        ReadingText(p.text, style, follow,
            Modifier.fillMaxWidth().testTag("intro-text-$position")
                .then(if (p.heading) Modifier.semantics { heading() } else Modifier)
                .then(if (highlighted) Modifier.background(colors.primaryContainer) else Modifier),
            introduction = true)
    }
}

@Composable
private fun SummaryRow(book: Book, entry: IndexEntry, single: Boolean, choose: () -> Unit, note: (String) -> Unit) {
    val type = MaterialTheme.typography
    val colors = MaterialTheme.colorScheme
    val n = entry.number
    val label = stringResource(if (book.id == "salmos") R.string.psalm else R.string.chapter, n)
    Column(
        Modifier.fillMaxWidth().testTag("chapter-$n")
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.read_start, book.indexTitle, n),
                onClick = choose).heightIn(min = 48.dp),
    ) {
        if (single) Text(stringResource(R.string.single_chapter),
            Modifier.fillMaxWidth().padding(vertical = 14.dp), color = colors.primary,
            style = type.titleMedium, textAlign = TextAlign.Center)
        else HorizontalDivider(color = colors.outlineVariant)
        if (!entry.hasText) return@Column
        Row(Modifier.heightIn(min = 48.dp).padding(vertical = 14.dp)) {
            // A escala não linear do Android amplia os algarismos mais que uma medida de 40 sp.
            // Manter o rótulo no texto combinado para o leitor de tela também anunciar o sumário.
            if (!single) Text(n.toString(),
                Modifier.widthIn(min = with(LocalDensity.current) {
                    type.titleMedium.fontSize.toDp() * if (book.chapters.size >= 100 || n >= 100) 2.5f else 1.75f
                }).clearAndSetSemantics { text = AnnotatedString(label) },
                style = type.titleMedium.copy(fontFeatureSettings = "lnum, tnum", lineHeight = 27.sp),
                color = colors.primary, textAlign = TextAlign.End)
            Column(Modifier.weight(1f).padding(start = if (single) 0.dp else 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val body = type.bodyMedium.copy(fontSize = 17.sp, lineHeight = 27.sp)
                if (entry.summary.text.isNotBlank()) {
                    val style = if (entry.caps) body.copy(fontSize = 15.sp, letterSpacing = .35.sp, lineHeight = 25.sp) else body
                    ReadingText(entry.summary, style, note, Modifier.testTag("summary-$n"))
                }
                if (entry.sectionTitle.text.isNotEmpty()) ReadingText(entry.sectionTitle, body, note)
                if (entry.sectionSummary.text.isNotEmpty()) {
                    ReadingText(entry.sectionSummary, body, note, Modifier.testTag("section-$n"))
                }
            }
        }
    }
}

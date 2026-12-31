package com.bibliatraduzida.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bibliatraduzida.R
import kotlinx.coroutines.launch

@Composable
internal fun CatalogScreen(
    edition: Edition, testament: String, dark: Boolean, toggleTheme: () -> Unit,
    reader: () -> Unit, back: () -> Unit, editions: () -> Unit, index: (Book) -> Unit, read: (Location) -> Unit,
    compare: (Location, String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val list = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val testaments = remember(edition) { edition.books.groupBy { it.testament } }
    val names = remember(testaments) { testaments.keys.toList() }
    var selected by rememberSaveable {
        mutableIntStateOf(names.indexOf(testament).coerceAtLeast(0))
    }
    val groups = remember(edition, selected) { testaments.getValue(names[selected]).groupBy { it.group } }
    val top: () -> Unit = { scope.launch { list.animateScrollToItem(0) } }
    val first = edition.books.first()
    val details = remember(edition) { detailsFor(edition.id) }
    val scrolled by remember { derivedStateOf { list.firstVisibleItemIndex > 0 } }

    val pane = stringResource(R.string.edition_pane, edition.name)
    Column(Modifier.widthIn(max = 900.dp).fillMaxSize().semantics { paneTitle = pane },
        horizontalAlignment = Alignment.CenterHorizontally) {
        IndexBar(if (scrolled) edition.name else stringResource(R.string.edition_index),
            dark, toggleTheme, reader, back, editions, top.takeIf { scrolled })
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val margin = if (maxWidth > 600.dp) 32.dp else 20.dp
            // O Android amplia letras pequenas mais do que títulos. Medir o corpo,
            // não converter a largura inteira da coluna como se fosse uma fonte.
            val width = with(LocalDensity.current) { 16.sp.toDp() * 10.1f }
            val columns = ((maxWidth - margin * 2 + 18.dp) / (width + 18.dp)).toInt().coerceIn(1, 4)
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns), state = list,
                modifier = Modifier.fillMaxSize().testTag("edition-list"),
                contentPadding = PaddingValues(start = margin, end = margin, bottom = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                item("title", span = { GridItemSpan(maxLineSpan) }) {
                    val start = Location(edition.id, first.id, first.chapters.first())
                    EditionHeading(edition, details, first, { read(start) }, { compare(start, it) })
                }
                stickyHeader(key = "tabs") {
                    Box(Modifier.fillMaxWidth().background(colors.background).padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center) {
                        Box(Modifier.widthIn(max = 530.dp)) {
                            Segments(names, listOf("testament-old", "testament-new"), selected,
                                listOf(stringResource(R.string.picker_old), stringResource(R.string.picker_new))) {
                                if (scrolled) list.requestScrollToItem(1)
                                Usage.action("testamento", "trocar", "indice_edicao")
                                selected = it
                            }
                        }
                    }
                }
                groups.forEach { (group, books) ->
                    item(group, contentType = "group", span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 21.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SectionLabel(group)
                            HorizontalDivider(Modifier.weight(1f), color = colors.outline)
                        }
                    }
                    items(books, key = { it.id }, contentType = { "book" }) { book ->
                        BookLink(book, Modifier.animateItem(placementSpec = null)) {
                            Usage.navigate("indice_livro", "escolher", "indice_edicao")
                            index(book)
                        }
                    }
                }
                item("source", span = { GridItemSpan(maxLineSpan) }) { EditionSource(edition, first, details, top) }
            }
        }
    }
}

@Composable
private fun BookLink(book: Book, modifier: Modifier, choose: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val description = book.accessibleTitle()
    Row(
        modifier.fillMaxWidth().testTag("edition-book-${book.id}")
            .semantics { contentDescription = description }
            .clickable(role = Role.Button, onClick = choose).heightIn(min = 48.dp).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            Spacer(Modifier.fillMaxWidth().padding(end = 6.dp).height(12.dp).drawWithCache {
                val stroke = 1.dp.toPx()
                val dots = PathEffect.dashPathEffect(floatArrayOf(stroke, 3 * stroke))
                onDrawBehind {
                    drawLine(colors.outline, Offset(0f, size.height), Offset(size.width, size.height), stroke,
                        pathEffect = dots)
                }
            })
            Text(book.indexTitle, Modifier.background(colors.background).padding(end = 5.dp),
                style = MaterialTheme.typography.bodyMedium)
        }
        ChapterCount(book, short = true)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditionSheet(editions: List<Edition>, dismiss: () -> Unit, open: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val title = stringResource(R.string.all_editions)
    ModalBottomSheet(
        modifier = Modifier.semantics { paneTitle = title }.onEscape(dismiss),
        onDismissRequest = dismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.background, contentColor = colors.onBackground, tonalElevation = 0.dp,
        sheetMaxWidth = 600.dp,
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_frontispiece), null, Modifier.size(42.dp, 32.dp), colors.primary)
            Text(title, Modifier.weight(1f).padding(horizontal = 12.dp).semantics { heading() },
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, lineHeight = 26.sp))
            IconButton(dismiss) { Icon(painterResource(R.drawable.ic_close), stringResource(R.string.picker_close)) }
        }
        val width = with(LocalDensity.current) { 16.sp.toDp() * 9f }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(width), modifier = Modifier.testTag("edition-cards"),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 24.dp),
        ) {
            items(editions, key = { it.id }) { edition ->
                EditionCard(edition) { open(edition.id) }
            }
        }
    }
}

@Composable
private fun EditionCard(edition: Edition, open: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val shape = RoundedCornerShape(12.dp)
    Column(
        Modifier.padding(vertical = 6.dp).fillMaxWidth().clip(shape).background(colors.surface)
            .border(1.dp, colors.outlineVariant, shape).testTag("card-${edition.id}")
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.edition_index), onClick = open)
            .heightIn(min = 114.dp).padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(edition.name, style = type.titleMedium)
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            val language = when (edition.language) {
                "la" -> R.string.latin
                "en" -> R.string.english
                else -> R.string.portuguese
            }
            Text(stringResource(language), Modifier.weight(1f), color = colors.secondary, style = type.bodySmall)
            Icon(painterResource(R.drawable.ic_up), null, Modifier.rotate(90f).size(18.dp), colors.primary)
        }
    }
}

private data class Details(val heading: Int?, val caption: Int, val about: Int, val source: Int, val url: String)

// Apresentações nativas. A descrição não anuncia os fac-símiles como parte do APK.
private fun detailsFor(id: String) = when (id) {
    "figueiredo" -> Details(R.string.title_figueiredo, R.string.caption_1950, R.string.about_1950,
        R.string.source_1950, "https://alexandriacatolica.blogspot.com/2021/01/colecao-biblia-vulgata-pe-figueiredo.html")
    "figueiredo-original" -> Details(R.string.title_figueiredo, R.string.caption_original, R.string.about_original,
        R.string.source_original, "https://drive.google.com/drive/folders/1mvO_FCFjprnPMe1lRw9zQQ5FbRCMVkFC")
    "vulgata" -> Details(null, R.string.latin, R.string.about_vulgata,
        R.string.source_vulgata, "https://la.wikisource.org/wiki/Vulgata_Clementina")
    "douay-rheims" -> Details(R.string.title_douay, R.string.english, R.string.about_douay,
        R.string.source_douay, "https://en.wikisource.org/wiki/Bible_(Douay-Rheims,_Challoner)")
    else -> error("Edição sem apresentação: $id")
}

@Composable
private fun EditionHeading(edition: Edition, details: Details, first: Book, start: () -> Unit, compare: (String) -> Unit) {
    val type = MaterialTheme.typography
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(top = 26.dp, bottom = 15.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        SectionLabel(stringResource(details.caption))
        Text(details.heading?.let { stringResource(it) } ?: edition.name,
            Modifier.padding(top = 9.dp).semantics { heading() },
            style = type.headlineLarge.copy(fontSize = 29.sp, lineHeight = 39.sp, lineBreak = LineBreak.Heading),
            textAlign = TextAlign.Center)
        Text(stringResource(details.about), Modifier.widthIn(max = 540.dp).padding(vertical = 14.dp),
            style = type.bodyMedium.copy(fontStyle = FontStyle.Italic), color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center)
        Row(
            Modifier.testTag("start-reading").clip(RoundedCornerShape(24.dp)).background(colors.primary)
                .clickable(role = Role.Button, onClick = start).heightIn(min = 48.dp)
                .padding(horizontal = 22.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.read_start, first.indexTitle, first.chapters.first()),
                Modifier.weight(1f, fill = false), textAlign = TextAlign.Center,
                style = type.titleMedium, color = colors.background)
            Icon(painterResource(R.drawable.ic_up), null, Modifier.rotate(90f).size(19.dp), colors.background)
        }
        val (other, label) = when (edition.id) {
            "figueiredo" -> "figueiredo-original" to R.string.compare_original
            "douay-rheims" -> "vulgata" to R.string.compare_vulgata
            else -> "figueiredo" to R.string.compare_1950
        }
        TextButton({ compare(other) }, Modifier.heightIn(min = 48.dp).testTag("start-comparison")) {
            Icon(painterResource(R.drawable.ic_compare), null, Modifier.size(20.dp))
            Text(stringResource(label), Modifier.padding(start = 8.dp), style = type.labelLarge, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun EditionSource(edition: Edition, first: Book, details: Details, top: () -> Unit) {
    val open = openSource()
    val type = MaterialTheme.typography
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(top = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Ornament()
        IndexHeading(stringResource(R.string.reference))
        val external = stringResource(R.string.web_source)
        TextButton({ open(details.url) }, Modifier.heightIn(min = 48.dp).testTag("source")
            .semantics { onClick(label = external, action = null) }) {
            Text(stringResource(details.source), Modifier.weight(1f, fill = false), style = type.bodyMedium,
                textAlign = TextAlign.Center)
            Icon(painterResource(R.drawable.ic_external), null,
                Modifier.padding(start = 6.dp).size(18.dp))
        }
        Text(stringResource(R.string.citation), Modifier.padding(top = 12.dp, bottom = 6.dp),
            style = type.bodyMedium, fontStyle = FontStyle.Italic, color = colors.secondary)
        Text(stringResource(R.string.example, first.indexTitle, first.chapters.first(), edition.name),
            Modifier.padding(bottom = 20.dp), style = type.bodyMedium, textAlign = TextAlign.Center)
        BackToTop(top)
    }
}

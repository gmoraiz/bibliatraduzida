package com.bibliatraduzida.reader

import androidx.activity.addCallback
import androidx.activity.findViewTreeOnBackPressedDispatcherOwner
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bibliatraduzida.R
import kotlinx.coroutines.launch

enum class Picker { Editions, Books, Chapters }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PickerSheet(
    initial: Picker,
    editions: List<Edition>,
    current: Location,
    onChoose: (Location) -> Unit,
    onDismiss: () -> Unit,
    onIndex: (Book, Boolean) -> Unit,
    onCompare: () -> Unit,
) {
    val edition = editions.first { it.id == current.editionId }
    val currentBook = edition.book(current.bookId)
    var gridId by rememberSaveable { mutableStateOf(current.bookId.takeIf { initial == Picker.Chapters }) }
    var fromList by rememberSaveable { mutableStateOf(false) }
    val gridBook = edition.books.firstOrNull { it.id == gridId }
    val title = when {
        initial == Picker.Editions -> stringResource(R.string.picker_editions)
        gridBook != null -> gridBook.indexTitle
        else -> stringResource(R.string.picker_books)
    }

    val colors = MaterialTheme.colorScheme
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val window = LocalWindowInfo.current.containerDpSize
    val height = window.height
    val close: () -> Unit = {
        scope.launch {
            sheet.hide()
            if (!sheet.isVisible) onDismiss()
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet,
        containerColor = colors.surface,
        contentColor = colors.onSurface,
        tonalElevation = 0.dp,
        sheetMaxWidth = 640.dp,
        modifier = Modifier.semantics { paneTitle = title }.onEscape {
            if (gridBook != null && fromList) gridId = null else close()
        },
    ) {
        if (gridBook != null && fromList) {
            // Registrar na janela da folha, que recebe Voltar antes da atividade.
            val dispatcher = LocalView.current.findViewTreeOnBackPressedDispatcherOwner()?.onBackPressedDispatcher
            DisposableEffect(dispatcher) {
                val back = dispatcher?.addCallback { gridId = null }
                onDispose { back?.remove() }
            }
        }
        Column(Modifier.fillMaxWidth().heightIn(max = height * if (height < 500.dp) .9f else .76f)) {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                if (gridBook != null) {
                    TextButton(onClick = { gridId = null }, modifier = Modifier.testTag("picker-books").heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.picker_all_books), style = MaterialTheme.typography.labelLarge)
                    }
                }
                IconButton(onClick = close, modifier = Modifier.testTag("picker-close")) {
                    Icon(painterResource(R.drawable.ic_close), stringResource(R.string.picker_close))
                }
            }
            HorizontalDivider(color = colors.outlineVariant)
            if (initial == Picker.Editions) {
                EditionList(editions, current, onChoose, onCompare)
            } else {
                // A lista permanece no mesmo grupo ao voltar da grade, inclusive após rotação.
                val testaments = remember(edition) { edition.books.groupBy { it.testament } }
                var testament by rememberSaveable { mutableStateOf(currentBook.testament) }
                val groups = remember(edition, testament) { testaments.getValue(testament).groupBy { it.group } }
                val list = key(testament) {
                    val start = remember(groups, currentBook) {
                        val index = testaments.getValue(testament).indexOf(currentBook)
                        val groupIndex = groups.keys.indexOf(currentBook.group)
                        (index + groupIndex).coerceAtLeast(0)
                    }
                    rememberLazyListState(initialFirstVisibleItemIndex = start)
                }
                if (gridBook == null) {
                    TestamentTabs(testaments.keys, testament) { testament = it }
                    BookList(groups, list, currentBook) { book ->
                        if (book.chapters.size == 1) {
                            onChoose(Location(edition.id, book.id, book.chapters.single()))
                        } else {
                            fromList = true
                            gridId = book.id
                        }
                    }
                } else {
                    val fullLabel = stringResource(R.string.book_index)
                    val compact = gridBook.hasIntroduction &&
                        window.width < with(LocalDensity.current) { 14.sp.toDp() * 13.5f + 52.dp }
                    Row(Modifier.fillMaxWidth().focusGroup(), horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically) {
                        TextButton({ onIndex(gridBook, false) }, Modifier.testTag("picker-index")
                            .heightIn(min = 48.dp).semantics { contentDescription = fullLabel }) {
                            Text(if (compact) stringResource(R.string.picker_index) else fullLabel,
                                textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge)
                        }
                        if (gridBook.hasIntroduction) {
                            TextButton({ onIndex(gridBook, true) }, Modifier.testTag("picker-intro").heightIn(min = 48.dp)) {
                                Text(stringResource(R.string.introduction), textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                    ChapterGrid(gridBook, current) { number ->
                        onChoose(Location(edition.id, gridBook.id, number))
                    }
                }
            }
        }
    }
}

@Composable
private fun EditionList(editions: List<Edition>, current: Location, onChoose: (Location) -> Unit, compare: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    LazyColumn(Modifier.selectableGroup(), contentPadding = PaddingValues(vertical = 12.dp)) {
        items(editions, key = { it.id }) { edition ->
            val active = current.editionId == edition.id
            Row(
                Modifier.fillMaxWidth().testTag("edition-${edition.id}")
                    .selectable(active, role = Role.RadioButton) {
                        val book = edition.books.find { it.id == current.bookId } ?: edition.books.first()
                        val number = current.number.takeIf { book.id == current.bookId && it in book.chapters }
                        onChoose(Location(edition.id, book.id, number ?: book.chapters.first()))
                    }
                    .heightIn(min = 56.dp).padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                RadioButton(
                    selected = active, onClick = null,
                    colors = RadioButtonDefaults.colors(selectedColor = colors.primary, unselectedColor = colors.secondary),
                )
                Text(
                    edition.name, color = if (active) colors.primary else colors.onSurface,
                    style = if (active) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                )
            }
        }
        item {
            HorizontalDivider(color = colors.outlineVariant)
            TextButton(compare, Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("picker-compare")) {
                Icon(painterResource(R.drawable.ic_compare), null)
                Text(stringResource(R.string.compare), Modifier.padding(start = 10.dp),
                    style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun TestamentTabs(testaments: Set<String>, active: String, select: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val compact = LocalDensity.current.fontScale > 1.1f || LocalWindowInfo.current.containerDpSize.width < 360.dp
    Row(Modifier.fillMaxWidth().selectableGroup().focusGroup().padding(horizontal = 12.dp, vertical = 6.dp)) {
        testaments.forEachIndexed { index, name ->
            val selected = active == name
            val old = index == 0
            Box(
                Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                    .background(if (selected) colors.primaryContainer else colors.surface)
                    .selectable(selected, role = Role.Tab) { select(name) }
                    .semantics { contentDescription = name }
                    .testTag(if (old) "testament-old" else "testament-new"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (compact) stringResource(if (old) R.string.picker_old else R.string.picker_new) else name,
                    color = if (selected) colors.primary else colors.onSurfaceVariant,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun BookList(groups: Map<String, List<Book>>, state: LazyListState, current: Book, choose: (Book) -> Unit) {
    val colors = MaterialTheme.colorScheme
    LazyColumn(Modifier.testTag("book-list"), state = state, contentPadding = PaddingValues(bottom = 16.dp)) {
        groups.forEach { (group, books) ->
            item(key = group, contentType = "group") {
                Text(
                    group, color = colors.secondary, style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.fillMaxWidth().background(colors.background)
                        .padding(horizontal = 20.dp, vertical = 8.dp).semantics { heading() },
                )
            }
            items(books, key = { it.id }, contentType = { "book" }) { book ->
                val active = book.id == current.id
                val description = book.accessibleTitle()
                Row(
                    Modifier.fillMaxWidth().testTag("book-${book.id}")
                        .semantics { contentDescription = description }
                        .selectable(active, role = Role.Button) { choose(book) }
                        .heightIn(min = 48.dp).padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        book.shortTitle, Modifier.weight(1f),
                        color = if (active) colors.primary else colors.onSurface,
                        style = if (active) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                    )
                    ChapterCount(book, Modifier.padding(start = 12.dp), short = true)
                }
            }
        }
    }
}

@Composable
internal fun chapterCellSize() = maxOf(48.dp, with(LocalDensity.current) { 16.sp.toDp() * 2.25f } + 12.dp)

@Composable
private fun ChapterGrid(book: Book, current: Location, choose: (Int) -> Unit) {
    val active = current.number.takeIf { book.id == current.bookId }
    val position = active?.let { book.chapters.indexOf(it) } ?: 0
    val state = rememberLazyGridState(initialFirstVisibleItemIndex = position.coerceAtLeast(0))
    val label = if (book.id == "salmos") book.indexTitle else stringResource(R.string.picker_chapters, book.indexTitle)
    val cell = chapterCellSize()
    LazyVerticalGrid(
        columns = GridCells.Adaptive(cell),
        state = state,
        modifier = Modifier.fillMaxWidth().testTag("chapter-grid").semantics { contentDescription = label },
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(book.chapters, key = { it }) { number ->
            ChapterNumber(book, number, active == number, inSheet = true) { choose(number) }
        }
    }
}

@Composable
internal fun ChapterNumber(book: Book, number: Int, selected: Boolean = false, inSheet: Boolean = false, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val chapter = stringResource(if (book.id == "salmos") R.string.psalm else R.string.chapter, number)
    Box(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp))
            .background(if (selected) colors.primary else if (inSheet) colors.background else colors.surface)
            .testTag("chapter-$number").semantics { contentDescription = chapter }
            .then(if (inSheet) Modifier.selectable(selected, role = Role.Button, onClick = onClick)
                else Modifier.clickable(role = Role.Button, onClick = onClick)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            number.toString(), color = if (selected) colors.background else colors.onSurface,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "lnum, tnum"),
        )
    }
}

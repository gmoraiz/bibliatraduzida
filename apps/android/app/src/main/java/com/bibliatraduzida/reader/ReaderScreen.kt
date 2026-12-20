package com.bibliatraduzida.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.bibliatraduzida.R
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChapterReader(
    state: ReaderState,
    chapter: Chapter,
    navigate: (Location, VerseAnchor?) -> Unit,
    savePosition: (ReadingPosition) -> Unit,
    hintShown: () -> Unit,
    openIndex: (Book, Boolean) -> Unit,
    menu: @Composable () -> Unit,
) {
    val location = state.location
    val edition = state.editions.first { it.id == location.editionId }
    val previous = edition.neighbor(location, -1)
    val next = edition.neighbor(location, 1)
    val list = rememberLazyListState(
        initialFirstVisibleItemIndex = state.resume?.index(chapter) ?: state.anchor?.listIndex(chapter) ?: 0,
        initialFirstVisibleItemScrollOffset = state.resume?.offset ?: 0,
    )
    val bar = rememberTopAppBarState(initialHeightOffset = state.resume?.barOffset ?: 0f)
    fun position(): ReadingPosition? {
        if (list.layoutInfo.totalItemsCount == 0) return null
        val item = list.firstVisibleItemIndex
        val verse = chapter.verses.getOrNull(item - 1)?.let { VerseAnchor(it.number, it.occurrence) }
        return ReadingPosition(location, item, list.firstVisibleItemScrollOffset, bar.heightOffset, verse)
    }
    // Gravar ao parar a rolagem e ao sair do app, nunca durante a animação da prévia.
    LaunchedEffect(list) {
        snapshotFlow { if (list.isScrollInProgress) null else position() }.filterNotNull().collect(savePosition)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { position()?.let(savePosition) }
    val scope = rememberCoroutineScope()
    val turn = remember {
        PageTurn(scope) { direction ->
            (if (direction > 0) next else previous)?.let { navigate(it, null) }
        }
    }
    var picker by rememberSaveable { mutableStateOf<Picker?>(null) }
    var note by rememberSaveable { mutableStateOf<String?>(null) }
    val openNote = remember { { key: String -> note = key } }
    var hint by rememberSaveable { mutableStateOf(state.showBooksHint) }
    val openPicker = remember { { panel: Picker -> hint = false; picker = panel } }

    val behavior = TopAppBarDefaults.enterAlwaysScrollBehavior(bar)
    // No topo, os controles são comuns às duas páginas. Durante a leitura, cada
    // folha leva a própria referência e o estado recolhido da barra.
    val sharedBar = !list.canScrollBackward && behavior.state.heightOffset == 0f
    if (hint) LaunchedEffect(sharedBar) {
        if (!sharedBar) hint = false else hintShown()
    }
    Column(Modifier.fillMaxSize()) {
        if (sharedBar) {
            ReaderBar(edition, location, false, behavior, menu, openPicker)
            if (hint) BooksHint { hint = false }
        }
        Box(Modifier.fillMaxSize().clipToBounds().pageGestures(turn, LocalFocusManager.current, previous != null, next != null)) {
            val target = when (turn.direction) {
                -1 -> previous
                1 -> next
                else -> null
            }
            if (target != null && turn.motionEnabled) {
                val preview = state.pages[target]
                Box(Modifier.fillMaxSize().pageLayer(turn, true, Color.Black).clearAndSetSemantics { }) {
                    if (preview != null) {
                        ChapterPage(edition, target, preview, rememberLazyListState(),
                            TopAppBarDefaults.enterAlwaysScrollBehavior(), sharedBar, menu, {}, {})
                    } else {
                        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), Alignment.Center) {
                            Text(edition.reference(target), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
            Box(Modifier.fillMaxSize().pageLayer(turn, false, Color.Black)) {
                ChapterPage(edition, location, chapter, list, behavior, sharedBar, menu, openPicker, openNote, turn)
            }
        }
    }
    // Nenhum painel participa da rolagem nem da virada do capítulo.
    note?.let { key -> NoteSheet(chapter.notes.getValue(key), onDismiss = { note = null }) }
    picker?.let { panel ->
        PickerSheet(panel, state.editions, location, onChoose = { destination ->
            picker = null
            if (location != destination) {
                val anchor = if (destination.bookId == location.bookId && destination.number == location.number) {
                    chapter.verses.getOrNull(list.firstVisibleItemIndex - 1)?.let { VerseAnchor(it.number, it.occurrence) }
                } else null
                navigate(destination, anchor)
            }
        }, onDismiss = { picker = null }, onIndex = { book, expand ->
            picker = null
            openIndex(book, expand)
        })
    }
}

@Composable
private fun BooksHint(dismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    Box(Modifier.padding(start = 10.dp, end = 10.dp, bottom = 6.dp).widthIn(max = 510.dp).testTag("books-hint")) {
        Box(Modifier.padding(start = 13.dp).size(13.dp).rotate(45f).background(colors.primaryContainer))
        Column(Modifier.padding(top = 5.dp).background(colors.primaryContainer, RoundedCornerShape(14.dp))
            .padding(start = 16.dp, end = 16.dp, top = 13.dp)) {
            Text(stringResource(R.string.hint_title), style = type.titleMedium, color = colors.primary,
                modifier = Modifier.semantics { heading() })
            Text(stringResource(R.string.hint_body), Modifier.padding(top = 4.dp),
                style = type.bodyMedium, color = colors.onSurfaceVariant)
            TextButton(dismiss, Modifier.align(Alignment.End).testTag("dismiss-hint").heightIn(min = 48.dp)) {
                Text(stringResource(R.string.got_it), style = type.titleMedium)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChapterPage(
    edition: Edition,
    location: Location,
    chapter: Chapter,
    list: LazyListState,
    behavior: TopAppBarScrollBehavior,
    sharedBar: Boolean,
    menu: @Composable () -> Unit,
    pick: (Picker) -> Unit,
    showNote: (String) -> Unit,
    turn: PageTurn? = null,
) {
    val book = edition.book(location.bookId)
    val scope = rememberCoroutineScope()
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (!sharedBar) ReaderBar(edition, location, list.canScrollBackward, behavior, menu, pick)
        BoxWithConstraints(Modifier.widthIn(max = 712.dp).fillMaxWidth()) {
            val wide = maxWidth > 600.dp
            val body = if (wide) MaterialTheme.typography.bodyLarge.copy(fontSize = 19.sp, lineHeight = 31.sp)
                else MaterialTheme.typography.bodyLarge
            LazyColumn(
                state = list,
                modifier = Modifier.fillMaxSize().testTag("chapter").nestedScroll(behavior.nestedScrollConnection),
                contentPadding = PaddingValues(horizontal = if (wide) 24.dp else 16.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "title") { ChapterHeading(book, chapter, pick, showNote) }
                items(chapter.verses, key = { "${it.number}/${it.occurrence}" }) { verse ->
                    VerseRow(verse, body, showNote, turn)
                }
                items(chapter.bios) { bio ->
                    SelectablePassage(bio, MaterialTheme.typography.bodyMedium, showNote, turn, Modifier.padding(top = 12.dp))
                }
                item(key = "end") {
                    Ornament()
                    Footer(edition, location, { turn?.step(it) }) {
                        scope.launch {
                            list.animateScrollToItem(0)
                            behavior.state.heightOffset = 0f
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectablePassage(
    text: RichText,
    style: TextStyle,
    showNote: (String) -> Unit,
    turn: PageTurn?,
    modifier: Modifier = Modifier,
) {
    SelectionContainer(Modifier.onFocusChanged { if (it.isFocused) turn?.textSelected = true }) {
        ReadingText(text, style, showNote, modifier)
    }
}

@Composable
private fun VerseRow(verse: Verse, body: TextStyle, showNote: (String) -> Unit, turn: PageTurn?) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val gutter = with(LocalDensity.current) { (if (verse.printedNumber.length < 3) 22.sp else 32.sp).toDp() }
    Column(Modifier.fillMaxWidth()) {
        if (verse.heading.text.isNotBlank()) {
            ReadingText(verse.heading, type.bodyMedium.copy(color = colors.onSurfaceVariant), showNote,
                Modifier.padding(start = gutter + 10.dp, top = 12.dp, bottom = 6.dp))
        }
        Row(Modifier.fillMaxWidth()) {
            if (verse.printedNumber.isNotEmpty()) {
                val label = stringResource(R.string.verse, verse.printedNumber)
                Text(
                    text = verse.printedNumber,
                    style = type.labelLarge.copy(fontFeatureSettings = "lnum, tnum"),
                    textAlign = TextAlign.End, color = colors.primary,
                    modifier = Modifier.alignByBaseline().width(gutter).clearAndSetSemantics { contentDescription = label },
                )
            }
            Box(Modifier.alignByBaseline().padding(start = if (verse.printedNumber.isEmpty()) gutter + 10.dp else 10.dp)) {
                SelectablePassage(verse.text, body, showNote, turn, Modifier.testTag("verse-${verse.number}"))
            }
        }
        if (verse.margin.text.isNotBlank()) {
            Column(Modifier.padding(start = gutter + 10.dp, top = 6.dp)) {
                Text(stringResource(R.string.margin), style = type.labelLarge, color = colors.secondary)
                ReadingText(verse.margin, type.bodyMedium.copy(color = colors.onSurfaceVariant), showNote)
            }
        }
    }
}

private fun Edition.reference(location: Location) = "${book(location.bookId).shortTitle} ${location.number}"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReaderBar(
    edition: Edition,
    location: Location,
    pastTitle: Boolean,
    behavior: TopAppBarScrollBehavior,
    menu: @Composable () -> Unit,
    pick: (Picker) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    TopAppBar(
        title = {
            Row(
                Modifier.testTag("open-editions")
                    .clickable(onClickLabel = stringResource(R.string.picker_editions)) { pick(Picker.Editions) }
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f, fill = false)) {
                    if (pastTitle) {
                        Text(edition.reference(location), style = type.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(
                        edition.name, maxLines = if (pastTitle) 1 else 2, overflow = TextOverflow.Ellipsis,
                        style = if (pastTitle) type.bodySmall else type.titleMedium,
                        color = if (pastTitle) colors.secondary else colors.onSurfaceVariant,
                    )
                }
                Icon(painterResource(R.drawable.ic_chevron), null, Modifier.padding(start = 4.dp), tint = colors.primary)
            }
        },
        navigationIcon = {
            IconButton(onClick = { pick(Picker.Books) }, modifier = Modifier.testTag("open-books")) {
                Icon(painterResource(R.drawable.ic_book), stringResource(R.string.picker_books), tint = colors.primary)
            }
        },
        actions = {
            IconButton(onClick = { pick(Picker.Chapters) }, modifier = Modifier.testTag("open-chapters")) {
                Icon(
                    painterResource(R.drawable.ic_grid),
                    stringResource(R.string.picker_chapters, edition.book(location.bookId).shortTitle),
                    tint = colors.primary,
                )
            }
            menu()
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = colors.background, scrolledContainerColor = colors.background,
        ),
        windowInsets = WindowInsets(0, 0, 0, 0),
        expandedHeight = maxOf(64.dp, with(LocalDensity.current) { 46.sp.toDp() } + 12.dp),
        scrollBehavior = behavior,
    )
}

@Composable
private fun ChapterHeading(book: Book, chapter: Chapter, pick: (Picker) -> Unit, showNote: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.clickable(onClickLabel = stringResource(R.string.picker_books)) { pick(Picker.Books) }
                .padding(horizontal = 8.dp).heightIn(min = 48.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                book.title.uppercase(), color = colors.primary, letterSpacing = 2.sp,
                textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            val title = if (book.id == "salmos") R.string.psalm else R.string.chapter
            Text(
                stringResource(title, chapter.number), style = MaterialTheme.typography.headlineLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f, fill = false).semantics { heading() }
                    .clickable(onClickLabel = stringResource(R.string.picker_chapters, book.shortTitle)) { pick(Picker.Chapters) }
                    .heightIn(min = 48.dp),
            )
            if (chapter.titleNote.text.isNotEmpty()) {
                ReadingText(chapter.titleNote, MaterialTheme.typography.bodyLarge, showNote, Modifier.padding(start = 6.dp))
            }
        }
        Ornament()
        if (chapter.summary.text.isNotBlank()) {
            ReadingText(
                chapter.summary,
                MaterialTheme.typography.bodyMedium.copy(
                    fontStyle = FontStyle.Italic, textAlign = TextAlign.Center, color = colors.secondary,
                ),
                showNote, Modifier.widthIn(max = 540.dp).padding(horizontal = 6.dp),
            )
            HorizontalDivider(Modifier.padding(top = 21.dp, bottom = 12.dp).width(48.dp), color = colors.outline)
        }
    }
}

@Composable
private fun Footer(edition: Edition, location: Location, step: (Int) -> Unit, top: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        for (delta in listOf(-1, 1)) {
            if (delta == 1) {
                IconButton(onClick = top, modifier = Modifier.testTag("to-top")) {
                    Icon(painterResource(R.drawable.ic_up), stringResource(R.string.top), tint = MaterialTheme.colorScheme.primary)
                }
            }
            val destination = edition.neighbor(location, delta)
            val forward = delta == 1
            Box(Modifier.weight(1f), contentAlignment = if (forward) Alignment.CenterEnd else Alignment.CenterStart) {
                if (destination != null) {
                    Column(
                        Modifier.testTag(if (forward) "next" else "previous").clickable { step(delta) }
                            .heightIn(min = 48.dp).padding(6.dp),
                        horizontalAlignment = if (forward) Alignment.End else Alignment.Start,
                    ) {
                        Text(
                            stringResource(if (forward) R.string.next else R.string.previous),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary,
                        )
                        Text(edition.reference(destination), style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary, textAlign = if (forward) TextAlign.End else TextAlign.Start)
                    }
                }
            }
        }
    }
}

@Composable
internal fun Ornament() {
    val accent = MaterialTheme.colorScheme.primary
    Row(
        Modifier.fillMaxWidth().padding(vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        HorizontalDivider(Modifier.width(24.dp), color = accent)
        Box(Modifier.size(5.dp).rotate(45f).background(accent))
        HorizontalDivider(Modifier.width(24.dp), color = accent)
    }
}

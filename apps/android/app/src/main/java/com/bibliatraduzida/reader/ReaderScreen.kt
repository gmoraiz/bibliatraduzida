package com.bibliatraduzida.reader

import androidx.activity.compose.ReportDrawn
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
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
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.material3.TopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bibliatraduzida.R
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChapterReader(
    state: ReaderState,
    chapter: Chapter,
    availableWidth: Int,
    availableHeight: Int,
    navigate: (Location, VerseAnchor?) -> Unit,
    saved: () -> ReadingPosition?,
    savePosition: (ReadingPosition) -> Unit,
    hintShown: () -> Unit,
    clearMark: () -> Unit,
    mark: (VerseAnchor) -> Unit,
    changeComparison: (List<String>) -> Unit,
    retryComparison: () -> Unit,
    compare: () -> Unit,
    openIndex: (Book, Boolean) -> Unit,
    menuContent: @Composable (() -> Unit, () -> Unit) -> Unit,
) {
    // Informar o primeiro quadro com a leitura pronta, após o carregamento da edição e da comparação.
    ReportDrawn()
    val location = state.location
    val edition = state.editions.first { it.id == location.editionId }
    val comparison = state.comparison
    fun source(id: String) = state.pages.getValue(location.copy(editionId = id))
    var sharing by rememberSaveable { mutableStateOf<String?>(null) }
    var selected by rememberSaveable { mutableStateOf<IntArray?>(null) }
    fun openShare(id: String, range: PassageRange?) {
        if (sharing == null) Usage.action("compartilhar", "iniciar", if (range == null) "capitulo" else "versiculo")
        clearMark()
        selected = range?.let { intArrayOf(it.first, it.start, it.last, it.end) }
        sharing = id
    }
    val previous = edition.neighbor(location, -1)
    val next = edition.neighbor(location, 1)
    // Um link inexistente não deve marcar o vizinho da lacuna. A troca de edição
    // continua a aceitar o versículo mais próximo como ponto de leitura.
    val markedVerse = state.marked
    val anchor = remember(chapter, comparison, state.anchor, markedVerse) {
        val target = state.anchor
        if (target == null || markedVerse != target ||
            comparison?.rows?.any { it.anchor == target } == true ||
            chapter.verses.any { it.number == target.number && it.occurrence == target.occurrence }) target else null
    }
    val scroll = rememberReadingScroll(chapter, saved, anchor, availableWidth, availableHeight, comparison)
    val context = LocalContext.current
    val share: (Verse) -> Unit = remember(chapter, location, clearMark) {
        { verse -> openShare(edition.id, chapter.fullVerseRange(chapter.verses.indexOf(verse))) }
    }
    val list = scroll.list
    val height = with(LocalDensity.current) { barHeight().roundToPx().toFloat() }
    val bar = remember(scroll) {
        val offset = if (scroll.resized && scroll.barOffset < 0) -height else scroll.barOffset.coerceIn(-height, 0f)
        TopAppBarState(-height, offset, 0f)
    }
    scroll.Track(location, { bar.heightOffset }, { bar.collapsedFraction in 0.001f..0.999f }, savePosition)
    val scope = rememberCoroutineScope()
    val turn = remember {
        PageTurn(scope, "leitura") { direction ->
            (if (direction > 0) next else previous)?.let { navigate(it, null) }
        }
    }
    val selection = remember(scroll) { PassageSelection(list, turn) }
    SelectionActions(selection, copy = { range, withReference ->
        val id = selection.editionId ?: edition.id
        val chosen = state.editions.first { it.id == id }
        source(id).toSharedPassage(chosen, location.copy(editionId = id), range, location, state.compared)?.let {
            context.copyPassage(it.reference, if (withReference) it.citation else it.text)
            Usage.success("compartilhar", "selecao", "copiar")
        }
    }, share = { openShare(selection.editionId ?: edition.id, it) })
    var picker by rememberSaveable { mutableStateOf<Picker?>(null) }
    var note by rememberSaveable { mutableStateOf<String?>(null) }
    var noteEdition by rememberSaveable { mutableStateOf(edition.id) }
    val showNote = remember { { id: String, key: String -> noteEdition = id; note = key } }
    val openNote = remember { { key: String -> showNote(edition.id, key) } }
    var hint by rememberSaveable { mutableStateOf(state.showBooksHint && comparison == null) }
    val openPicker = remember { { panel: Picker -> hint = false; picker = panel } }
    val menu: @Composable () -> Unit = {
        menuContent({ openShare(edition.id, null) }, { hint = false; compare() })
    }
    val parallel = comparison?.let { grid ->
        ParallelReading(grid, location, selection, markedVerse, showNote,
            share = { id, index -> openShare(id, source(id).fullVerseRange(index)) },
            toggle = {
                Usage.action("comparacao", if (it == markedVerse) "desmarcar" else "marcar", "linha")
                if (it == markedVerse) clearMark() else mark(it)
            },
            remove = { changeComparison(state.compared - it) }, retry = retryComparison)
    }

    val behavior = TopAppBarDefaults.enterAlwaysScrollBehavior(bar)
    // No topo, os controles são comuns às duas páginas. Durante a leitura, cada
    // folha leva a própria referência e o estado recolhido da barra.
    val sharedBar by remember(list, bar) {
        derivedStateOf { !list.canScrollBackward && bar.heightOffset == 0f }
    }
    if (hint) LaunchedEffect(sharedBar) {
        if (!sharedBar) hint = false else hintShown()
    }
    Column(Modifier.fillMaxSize().onPreviewKeyEvent { event ->
        if (event.type != KeyEventType.KeyDown || note != null || picker != null) return@onPreviewKeyEvent false
        when (event.key) {
            Key.PageDown, Key.PageUp -> scope.launch {
                list.animateScrollBy(list.layoutInfo.viewportSize.height * if (event.key == Key.PageDown) .85f else -.85f)
            }
            Key.MoveHome -> scope.launch { list.scrollToItem(0); bar.heightOffset = 0f }
            Key.MoveEnd -> scope.launch { list.scrollToItem(list.layoutInfo.totalItemsCount - 1) }
            else -> return@onPreviewKeyEvent false
        }
        true
    }) {
        if (sharedBar) {
            ReaderBar(edition, location, false, behavior, menu, openPicker)
            if (hint) BooksHint(Modifier.align(Alignment.CenterHorizontally)) {
                Usage.action("dica", "dispensar", "leitura")
                hint = false
            }
        }
        Box(Modifier.fillMaxSize().clipToBounds()
            .pageGestures(turn, LocalFocusManager.current, previous != null, next != null, clearMark)) {
            val target = when (turn.direction) {
                -1 -> previous
                1 -> next
                else -> null
            }
            if (target != null && turn.motionEnabled) {
                val preview = state.pages[target]
                Box(Modifier.fillMaxSize().pageLayer(turn, true, Color.Black).clearAndSetSemantics { }) {
                    if (preview != null) CompositionLocalProvider(LocalFeatureViews provides null) {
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
                // Cada nova geometria precisa de seus próprios resultados de medida do texto.
                key(scroll) {
                    ChapterPage(edition, location, chapter, list, behavior, sharedBar, menu, openPicker, openNote,
                        turn, scroll, markedVerse, share, selection, parallel)
                }
            }
        }
    }
    // Nenhum painel participa da rolagem nem da virada do capítulo.
    sharing?.let { id ->
        val range = selected?.let { PassageRange(it[0], it[1], it[2], it[3]) }
        val chosen = state.editions.first { it.id == id }
        ShareSheet(source(id), chosen, location.copy(editionId = id), range, location, state.compared,
            { openShare(id, it) }) { sharing = null }
    }
    note?.let { source(noteEdition).notes.resolveNote(it) }?.let {
        val name = comparison?.editions?.firstOrNull { e -> e.id == noteEdition }?.name
        NoteSheet(it, name) { note = null }
    }
    picker?.let { panel ->
        PickerSheet(panel, state.editions, location, onChoose = { destination ->
            picker = null
            if (location != destination) {
                if (location.editionId != destination.editionId) Usage.navigate("leitura", "trocar_edicao", "edicao")
                else Usage.navigate("leitura", "escolher", "capitulos")
                val anchor = if (destination.bookId == location.bookId && destination.number == location.number) {
                    scroll.verseAt(list.firstVisibleItemIndex)
                } else null
                navigate(destination, anchor)
            }
        }, onDismiss = { picker = null }, onIndex = { book, expand ->
            Usage.navigate(if (expand) "introducao" else "indice_livro", "abrir", "capitulos")
            picker = null
            openIndex(book, expand)
        }, onCompare = {
            Usage.action("comparacao", "abrir", "edicao")
            picker = null
            compare()
        })
    }
}

@Composable
private fun BooksHint(modifier: Modifier, dismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    Box(modifier.padding(start = 10.dp, end = 10.dp, bottom = 6.dp).widthIn(max = 510.dp).testTag("books-hint")) {
        Box(Modifier.align(Alignment.BottomCenter).size(13.dp).rotate(45f).background(colors.primaryContainer))
        Column(Modifier.padding(bottom = 5.dp).background(colors.primaryContainer, RoundedCornerShape(14.dp))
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
    scroll: ReadingScroll? = null,
    marked: VerseAnchor? = null,
    share: ((Verse) -> Unit)? = null,
    selection: PassageSelection? = null,
    parallel: ParallelReading? = null,
) {
    val book = edition.book(location.bookId)
    val scope = rememberCoroutineScope()
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (!sharedBar) ReaderBar(edition, location, list.canScrollBackward, behavior, menu, pick)
        val columns = parallel?.grid?.editions?.size ?: 1
        BoxWithConstraints(Modifier.widthIn(max = 712.dp * columns).fillMaxWidth()) {
            val sideBySide = columns > 1 && maxWidth / columns >= with(LocalDensity.current) { 18.sp.toDp() * 15 + 32.dp }
            val wide = maxWidth > 600.dp
            val body = if (wide) MaterialTheme.typography.bodyLarge.copy(fontSize = 19.sp, lineHeight = 31.sp)
                else MaterialTheme.typography.bodyLarge
            val digits = remember(chapter) { chapter.verses.maxOf { it.printedNumber.length.coerceAtMost(3) } }
            val gutter = with(LocalDensity.current) { 14.sp.toDp() * (if (digits < 3) 1.56f else 2.14f) }
            val before = stringResource(R.string.previous_chapter)
            val after = stringResource(R.string.next_chapter)
            val turns = remember(turn, before, after) {
                buildList {
                    if (turn != null && edition.neighbor(location, -1) != null)
                        add(CustomAccessibilityAction(before) { turn.step(-1); true })
                    if (turn != null && edition.neighbor(location, 1) != null)
                        add(CustomAccessibilityAction(after) { turn.step(1); true })
                }
            }
            Box(Modifier.widthIn(max = if (sideBySide) maxWidth else 712.dp)
                .fillMaxSize().align(Alignment.TopCenter).selectionViewport(selection)) {
                LazyColumn(
                    state = list,
                    modifier = Modifier.fillMaxSize().testTag("chapter").nestedScroll(behavior.nestedScrollConnection)
                        .semantics { customActions = turns },
                    contentPadding = PaddingValues(horizontal = if (wide) 24.dp else 16.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "title") {
                        ChapterHeading(book, chapter, pick, showNote, scroll?.lines(0),
                            showSummary = !sideBySide, divider = parallel == null)
                        if (parallel != null) ComparisonHeading(parallel, sideBySide)
                    }
                    if (parallel != null) {
                        comparisonRows(parallel, sideBySide, body, gutter)
                    } else {
                        itemsIndexed(chapter.verses, key = { _, v -> v.key },
                            contentType = { _, _ -> "verse" }) { i, verse ->
                            VerseRow(verse, body, showNote, turn, gutter, scroll?.lines(i + 1),
                                marked = marked?.number == verse.number && marked.occurrence == verse.occurrence, share = share,
                                selection = selection, index = i)
                        }
                        itemsIndexed(chapter.bios) { i, bio ->
                            val lines = scroll?.lines(chapter.verses.size + 1 + i)
                            lines?.headingHeight = with(LocalDensity.current) { 12.dp.roundToPx() }
                            SelectablePassage(bio, MaterialTheme.typography.bodyMedium, showNote, turn,
                                Modifier.padding(top = 12.dp), lines)
                        }
                    }
                    item(key = "end") {
                        Ornament()
                        Footer(edition, location, { turn?.step(it, "rodape") }) {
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
}

@Composable
internal fun SelectablePassage(
    text: RichText,
    style: TextStyle,
    showNote: (String) -> Unit,
    turn: PageTurn?,
    modifier: Modifier = Modifier,
    lines: ReadingLines? = null,
) {
    if (turn == null) {
        ReadingText(text, style, showNote, modifier, preview = true)
        return
    }
    SelectionContainer(Modifier.onFocusChanged { if (it.isFocused) turn.textSelected = true }) {
        ReadingText(text, style, showNote, modifier, lines = lines)
    }
}

private val Verse.key get() = "$number/$occurrence"

@Composable
internal fun VerseRow(
    verse: Verse, body: TextStyle, showNote: (String) -> Unit, turn: PageTurn?, column: Dp, lines: ReadingLines?,
    marked: Boolean, share: ((Verse) -> Unit)?, selection: PassageSelection?, index: Int,
    edition: Edition? = null, prefix: String = "", showHeading: Boolean = true,
    preview: Boolean = selection == null,
) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val gutter = if (verse.printedNumber.length <= 3) column else
        with(LocalDensity.current) { 14.sp.toDp() * (.65f * verse.printedNumber.length) }
    Column(Modifier.fillMaxWidth()) {
        if (showHeading && verse.heading.text.isNotBlank()) {
            ReadingText(verse.heading, type.bodyMedium.copy(color = colors.onSurfaceVariant), showNote,
                Modifier.onSizeChanged { lines?.headingHeight = it.height }.semantics { heading() }
                    .padding(start = gutter + 10.dp, top = 12.dp, bottom = 6.dp))
        }
        val highlight = if (!marked) Modifier else Modifier.drawBehind {
            if (selection?.range != null) return@drawBehind
            // Pintar no espaço entre linhas sem alterar a medida ou a posição salva.
            val x = 6.dp.toPx()
            val y = 3.dp.toPx()
            drawRoundRect(colors.tertiaryContainer, Offset(-x, -y),
                Size(size.width + 2 * x, size.height + 2 * y), CornerRadius(x))
        }
        Row(Modifier.fillMaxWidth().then(highlight)) {
            if (verse.printedNumber.isNotEmpty()) {
                val number = stringResource(R.string.verse, verse.printedNumber)
                val label = if (edition == null) number else stringResource(R.string.compare_verse, edition.name, number)
                val action = if (share == null || verse.number <= 0) Modifier else Modifier
                    .testTag("${prefix}number-${verse.key}")
                    .clickable(role = Role.Button, onClickLabel = stringResource(R.string.share_verse)) { share(verse) }
                Text(
                    text = verse.printedNumber,
                    style = type.labelLarge.copy(fontFeatureSettings = "lnum, tnum"),
                    textAlign = TextAlign.End, color = colors.primary,
                    modifier = Modifier.alignByBaseline().width(gutter).then(action).clearAndSetSemantics {
                        contentDescription = label
                        if (marked) selected = true
                    },
                )
            }
            Box(Modifier.alignByBaseline().padding(start = if (verse.printedNumber.isEmpty()) gutter + 10.dp else 10.dp)) {
                val modifier = Modifier.testTag("${prefix}verse-${verse.number}")
                if (selection != null && lines != null) {
                    ReadingText(verse.text, body, showNote, with(selection) { modifier.row(index, lines, edition?.id) }, lines = lines)
                } else {
                    ReadingText(verse.text, body, showNote, modifier, preview = preview)
                }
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

@Composable
internal fun barHeight() = maxOf(64.dp, with(LocalDensity.current) { 46.sp.toDp() } + 12.dp)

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
    val compactName = if (pastTitle && LocalDensity.current.fontScale >= 1.5f) {
        when (edition.id) {
            "figueiredo" -> "Ed. de 1950"
            "figueiredo-original" -> "Ed. original"
            "vulgata" -> "Vulgata"
            "douay-rheims" -> "Douay-Rheims"
            else -> edition.name
        }
    } else edition.name
    TopAppBar(
        title = {
            Row(
                Modifier.testTag("open-editions").featureView("edicao", "barra")
                    .clickable(role = Role.Button, onClickLabel = stringResource(R.string.picker_editions)) { pick(Picker.Editions) }
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f, fill = false)) {
                    if (pastTitle) {
                        Text(edition.reference(location), style = type.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(
                        compactName, modifier = if (compactName == edition.name) Modifier else
                            Modifier.clearAndSetSemantics { contentDescription = edition.name },
                        maxLines = if (pastTitle) 1 else 2, overflow = TextOverflow.Ellipsis,
                        style = if (pastTitle) type.bodySmall else type.titleMedium,
                        color = if (pastTitle) colors.secondary else colors.onSurfaceVariant,
                    )
                }
                Icon(painterResource(R.drawable.ic_chevron), null, Modifier.padding(start = 4.dp), tint = colors.primary)
            }
        },
        actions = {
            IconButton(onClick = { pick(Picker.Chapters) },
                modifier = Modifier.testTag("open-chapters").featureView("capitulos", "barra")) {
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
        expandedHeight = barHeight(),
        scrollBehavior = behavior,
    )
}

@Composable
private fun ChapterHeading(
    book: Book, chapter: Chapter, pick: (Picker) -> Unit, showNote: (String) -> Unit, lines: ReadingLines?,
    showSummary: Boolean, divider: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            Modifier.testTag("open-books").featureView("livros", "titulo")
                .clickable(role = Role.Button, onClickLabel = stringResource(R.string.picker_books)) { pick(Picker.Books) }
                .padding(horizontal = 8.dp).heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                book.title.uppercase(), Modifier.weight(1f, fill = false), color = colors.primary, letterSpacing = 2.sp,
                textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge,
            )
            Icon(painterResource(R.drawable.ic_chevron), null, Modifier.padding(start = 4.dp), tint = colors.primary)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            val title = if (book.id == "salmos") R.string.psalm else R.string.chapter
            Text(
                stringResource(title, chapter.number), style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f, fill = false).semantics { heading() }.featureView("capitulos", "titulo")
                    .clickable(role = Role.Button, onClickLabel = stringResource(R.string.picker_chapters, book.shortTitle)) { pick(Picker.Chapters) }
                    .heightIn(min = 48.dp),
            )
            if (showSummary && chapter.titleNote.text.isNotEmpty()) {
                ReadingText(chapter.titleNote, MaterialTheme.typography.bodyLarge, showNote, Modifier.padding(start = 6.dp))
            }
        }
        Ornament()
        if (showSummary && chapter.summary.text.isNotBlank()) {
            ReadingText(
                chapter.summary,
                MaterialTheme.typography.bodyMedium.copy(
                    fontStyle = FontStyle.Italic, textAlign = TextAlign.Center, color = colors.secondary,
                ),
                showNote, Modifier.onPlaced { lines?.headingHeight = it.positionInParent().y.roundToInt() }
                    .widthIn(max = 540.dp).padding(horizontal = 6.dp), lines = lines,
            )
            if (divider) HorizontalDivider(Modifier.padding(top = 21.dp, bottom = 12.dp).width(48.dp), color = colors.outline)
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
                        Modifier.testTag(if (forward) "next" else "previous")
                            .featureView(if (forward) "proximo" else "anterior", "rodape")
                            .clickable(role = Role.Button) { step(delta) }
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

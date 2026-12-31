package com.bibliatraduzida.reader

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.bibliatraduzida.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
private fun currentDate(): String {
    val context = LocalContext.current
    var today by remember { mutableStateOf(liturgyToday()) }
    LifecycleResumeEffect(context) {
        today = liturgyToday()
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) { today = liturgyToday() }
        }
        val changes = IntentFilter(Intent.ACTION_DATE_CHANGED).apply {
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, changes, ContextCompat.RECEIVER_NOT_EXPORTED)
        onPauseOrDispose { context.unregisterReceiver(receiver) }
    }
    return today
}

private data class LiturgyPage(val date: String, val celebration: String? = null, val mass: String = "dia")

private data class LiturgyContent(val day: LiturgyDay, val mass: String, val readings: List<LiturgyReading>) {
    val titles = day.forms.getValue(mass).map(day::blockTitle)
    // Cabeçalho e atalhos. Cada bloco tem título, um item por linha e divisor.
    val starts = readings.runningFold(2) { start, reading -> start + reading.lines.size + 2 }.dropLast(1)
}

@Composable
private fun rememberReadings(reader: ReaderViewModel, page: LiturgyPage, attempts: Int): Result<LiturgyContent>? {
    val result by produceState<Result<LiturgyContent>?>(null, attempts) {
        if (value?.isFailure == true) value = null
        try {
            val day = withContext(Dispatchers.IO) { reader.liturgy.day(page.date, page.celebration) }
            val selected = page.mass.takeIf { it in day.forms } ?: "dia"
            value = Result.success(LiturgyContent(day, selected, reader.liturgyReadingsFor(day, selected)))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            Log.e("Liturgy", "Falha ao abrir as leituras de ${page.date}", failure)
            value = Result.failure(failure)
        }
    }
    return result
}

@Composable
internal fun LiturgyScreen(
    request: Screen.Liturgy, reader: ReaderViewModel, edition: Edition, dark: Boolean, toggle: () -> Unit,
    editions: () -> Unit, toReader: () -> Unit, back: () -> Unit, read: (Location, VerseAnchor?) -> Unit,
) {
    val today = currentDate()
    val invalid = remember(request.date) { request.date != null && !validLiturgyDate(request.date) }
    var date by rememberSaveable { mutableStateOf(request.date?.takeUnless { invalid } ?: today) }
    var followToday by rememberSaveable { mutableStateOf(request.date == null || invalid) }
    var celebration by rememberSaveable { mutableStateOf(request.celebration?.takeUnless { invalid }) }
    var mass by rememberSaveable { mutableStateOf("dia") }
    var section by rememberSaveable { mutableStateOf(request.section) }
    var dateError by rememberSaveable { mutableStateOf(invalid) }
    var panel by rememberSaveable { mutableStateOf<LiturgyPanel?>(null) }
    var attempts by remember { mutableIntStateOf(0) }
    var history by rememberSaveable { mutableStateOf<List<Bundle>>(emptyList()) }
    val list = rememberLazyListState()
    fun change(newDate: String, choice: String? = null) {
        panel = null
        if (date == newDate && choice == null && !dateError) return
        // Limitar o tamanho salvo na recriação da atividade, inclusive ao percorrer muitos dias.
        history = history.takeLast(49) + bundleOf("date" to date, "today" to followToday,
            "choice" to celebration, "mass" to mass, "item" to list.firstVisibleItemIndex,
            "offset" to list.firstVisibleItemScrollOffset)
        date = newDate
        followToday = date == today
        celebration = choice
        dateError = false
        section = null
        mass = "dia"
        list.requestScrollToItem(0)
    }
    fun previous() {
        val last = history.lastOrNull() ?: return back()
        Usage.navigate("liturgia", "voltar", "historico")
        history = history.dropLast(1)
        date = last.getString("date")!!
        followToday = last.getBoolean("today")
        celebration = last.getString("choice")
        mass = last.getString("mass")!!
        dateError = false
        section = null
        list.requestScrollToItem(last.getInt("item"), last.getInt("offset"))
    }
    BackHandler(history.isNotEmpty(), ::previous)
    val current = LiturgyPage(date, celebration, mass)
    val before = remember(date) { liturgyOffset(date, -1) }
    val after = remember(date) { liturgyOffset(date, 1) }
    val turn = key(current) {
        val scope = rememberCoroutineScope()
        val commit by rememberUpdatedState<(Int) -> Unit> { step ->
            (if (step < 0) before else after)?.let { change(it) }
        }
        remember { PageTurn(scope, "liturgia") { commit(it) } }
    }
    val target = when (turn.direction) {
        -1 -> before
        1 -> after
        else -> null
    }
    // A prévia passa a ser a página atual sem reler o acervo. Cancelar o gesto
    // descarta a consulta sem alterar a posição, a celebração nem o histórico.
    val preview = if (turn.motionEnabled && target != null) LiturgyPage(target) else null
    val pages = listOfNotNull(current, preview).associateWith { page ->
        key(page) { rememberReadings(reader, page, attempts) }
    }
    val loaded = pages[current]?.getOrNull()
    // As páginas vizinhas carregam durante o gesto, mesmo que o leitor o cancele.
    val ready = pages[current]?.isSuccess
    var measured by rememberSaveable(current, attempts) { mutableStateOf(false) }
    LaunchedEffect(current, attempts, ready) {
        if (ready != null && !measured) {
            measured = true
            if (ready) Usage.success("liturgia", "acervo") else Usage.error("liturgia", "acervo")
        }
    }
    val day = loaded?.day
    val notice = when {
        dateError && (request.date?.take(4)?.toIntOrNull() ?: 1970) < 1970 -> R.string.liturgy_error_minimum
        dateError -> R.string.liturgy_error_date
        celebration != null && day != null && day.options.none { it.id == celebration } -> R.string.liturgy_error_choice
        else -> null
    }
    val close = { panel = null }
    val retry: () -> Unit = {
        Usage.action("liturgia", "tentar_novamente", "leituras")
        attempts++
    }
    panel?.let {
        PanelView(when (it) {
            LiturgyPanel.DATE -> "calendario"
            LiturgyPanel.CELEBRATIONS -> "celebracao"
            LiturgyPanel.MASSES -> "missa"
            LiturgyPanel.SECTIONS -> "leituras"
        }, "liturgia")
    }
    if (panel == LiturgyPanel.DATE) LiturgyDatePicker(date, today, close) {
        Usage.navigate("liturgia", if (it == today) "hoje" else "escolher", "calendario")
        change(it)
    }
    if (loaded != null) {
        when (panel) {
            LiturgyPanel.CELEBRATIONS -> LiturgyChoices(stringResource(R.string.liturgy_celebrations),
                loaded.day.options, loaded.day.celebration, close) {
                close()
                if (it != loaded.day.celebration) {
                    Usage.action("celebracao", "escolher", "liturgia")
                    change(date, it)
                }
            }
            LiturgyPanel.MASSES -> {
                val label = if ("procissao" in loaded.day.masses) R.string.liturgy_ceremonies else R.string.liturgy_masses
                LiturgyChoices(stringResource(label), loaded.day.masses.map { LiturgyChoice(it.key, it.value, "") },
                    loaded.mass, close) {
                    close()
                    if (it != loaded.mass) {
                        Usage.action("missa", "escolher", "liturgia")
                        mass = it
                        list.requestScrollToItem(0)
                    }
                }
            }
            else -> Unit
        }
    }
    val previousLabel = stringResource(R.string.liturgy_previous)
    val nextLabel = stringResource(R.string.liturgy_next)
    val actions = remember(turn, previousLabel, nextLabel) {
        buildList {
            if (before != null) add(CustomAccessibilityAction(previousLabel) { turn.step(-1); true })
            if (after != null) add(CustomAccessibilityAction(nextLabel) { turn.step(1); true })
        }
    }
    val paper = MaterialTheme.colorScheme.background
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds().background(paper)
        .pageGestures(turn, LocalFocusManager.current, before != null, after != null) {}) {
        val wide = maxWidth >= 600.dp
        for ((page, result) in pages) key(page, page == current) {
            val peek = page != current
            val data = result?.getOrNull()
            val layer = Modifier.fillMaxSize().pageLayer(turn, peek, Color.Black).background(paper)
                .then(if (!peek) Modifier else Modifier.clearAndSetSemantics { }.focusProperties { canFocus = false }
                    .pointerInput(Unit) {
                        // Um segundo dedo pode alcançar a prévia enquanto a virada é cancelada.
                        awaitPointerEventScope {
                            while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                        }
                    })
            val column = Modifier.widthIn(max = 712.dp).fillMaxSize()
                .then(if (peek) Modifier else Modifier.semantics { customActions = actions })
            val heading = @Composable {
                Column {
                    LiturgyBar(page.date, data?.day, edition, dark, toggle, editions, toReader)
                    LiturgyHeading(page.date, data?.day, data?.mass ?: "dia", wide,
                        !peek && followToday && date != today, notice.takeUnless { peek },
                        {
                            Usage.navigate("liturgia", if (it > date) "proximo" else "anterior", "barra")
                            change(it)
                        }, {
                            Usage.navigate("liturgia", "hoje", "barra")
                            change(today)
                        }) { panel = it }
                }
            }
            Box(layer, contentAlignment = Alignment.TopCenter) {
                val features = if (peek) null else LocalFeatureViews.current
                CompositionLocalProvider(LocalFeatureViews provides features) {
                    if (data != null) {
                        LiturgyBody(data, if (peek) rememberLazyListState() else list, edition, wide, column, heading,
                            read, retry, section.takeUnless { peek }, { section = null },
                            !peek && panel == LiturgyPanel.SECTIONS, { panel = LiturgyPanel.SECTIONS }, close,
                            turn.takeUnless { peek })
                    } else if (result?.isFailure == true) LazyColumn(column) {
                        item { heading() }
                        item { LiturgyNotice(stringResource(R.string.liturgy_error_readings), retry) }
                    } else CircularProgressIndicator(Modifier.align(Alignment.Center))
                }
            }
        }
    }
}

@Composable
private fun LiturgyReference(title: String, modifier: Modifier) {
    Text(title, modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge,
        textAlign = TextAlign.Center)
}

@Composable
private fun ChapterLink(title: String, action: String, tag: String, open: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.testTag(tag).featureView("leitura", "liturgia").semantics { heading() }
            .clickable(role = Role.Button, onClickLabel = action, onClick = open)
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LiturgyReference(title, Modifier.weight(1f, fill = false))
        Icon(painterResource(R.drawable.ic_up), null, Modifier.size(28.dp)
            .background(colors.primaryContainer, CircleShape).padding(4.dp).rotate(90f), tint = colors.primary)
    }
}

@Composable
private fun LiturgyBody(
    data: LiturgyContent, list: LazyListState, edition: Edition, wide: Boolean, modifier: Modifier,
    heading: @Composable () -> Unit, read: (Location, VerseAnchor?) -> Unit, retry: () -> Unit,
    section: Int?, consumed: () -> Unit, choosing: Boolean, choose: () -> Unit, close: () -> Unit,
    turn: PageTurn?,
) {
    var note by rememberSaveable { mutableStateOf<String?>(null) }
    var barHeight by remember { mutableIntStateOf(0) }
    var hidden by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val measuring = turn != null && LocalFeatureViews.current != null && com.bibliatraduzida.Estatisticas.ativas
    val seen = rememberSaveable(data.mass, measuring) { arrayListOf<String>() }
    val usage = remember(data, measuring) { if (measuring) LiturgyUsage(data.titles, seen) else null }
    val connection = remember(list, usage) {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (usage != null && source == NestedScrollSource.UserInput && consumed.y != 0f) {
                    val index = data.starts.indexOfLast { it <= list.firstVisibleItemIndex }
                    usage.scroll(index.coerceAtLeast(0), consumed.y)
                }
                return Offset.Zero
            }

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y != 0f) hidden = available.y < 0f
                return Offset.Zero
            }
        }
    }
    val collapse by remember { derivedStateOf { hidden && list.firstVisibleItemIndex > 0 } }
    val offset by animateFloatAsState(if (collapse) 1f else 0f, label = "Atalhos das leituras")
    val active by remember(data) {
        derivedStateOf {
            val layout = list.layoutInfo
            val first = layout.visibleItemsInfo.lastOrNull {
                it.offset <= (if (collapse) 0 else barHeight) + 1 && it.index > 1
            }?.index ?: list.firstVisibleItemIndex
            if (!list.canScrollForward && list.canScrollBackward) data.starts.lastIndex
            else data.starts.indexOfLast { it <= first }.coerceAtLeast(0)
        }
    }
    fun jump(i: Int) {
        val source = if (choosing) "lista" else "abas"
        Usage.action("leituras", "escolher", source)
        usage?.action(i, "selecionar", source)
        hidden = false
        scope.launch {
            if (coroutineContext[MotionDurationScale]?.scaleFactor == 0f) list.scrollToItem(data.starts[i], -barHeight)
            else list.animateScrollToItem(data.starts[i], -barHeight)
        }
    }
    LaunchedEffect(section, barHeight) {
        if (section != null) {
            val start = data.starts.getOrNull(section - 1)
            if (start != null) list.scrollToItem(start, -barHeight)
            if (start == null || barHeight > 0) consumed()
        }
    }
    // Só computar linhas que ficaram na tela ao parar. O cabeçalho fixo
    // pode cobrir parte do texto e a animação de salto cruza outras seções.
    if (usage != null) LaunchedEffect(usage, list, section) {
        snapshotFlow {
            if (list.isScrollInProgress || section != null || barHeight == 0) null
            else list.layoutInfo to if (collapse) 0 else barHeight
        }.collect { frame ->
            if (frame == null) return@collect
            val (layout, top) = frame
            for (item in layout.visibleItemsInfo) {
                val index = data.starts.indexOfLast { it < item.index }
                if (index < 0) continue
                val line = item.index - data.starts[index]
                val lines = data.readings[index].lines
                if (lines.getOrNull(line - 1)?.verse == null) continue
                val bottom = item.offset + item.size
                val visible = minOf(bottom, layout.viewportEndOffset) - maxOf(top, item.offset)
                if (visible > 0 && visible * 2 >= minOf(item.size, layout.viewportEndOffset - top)) {
                    usage.visible(index, line, lines.size, bottom <= layout.viewportEndOffset)
                }
            }
        }
    }
    // Ao saltar, o LazyColumn salva o fim do item anterior sob a faixa fixa.
    // Se esse item mudar de altura ao girar, restaurar pelo título alinhado.
    var aligned by rememberSaveable { mutableStateOf<Int?>(null) }
    LaunchedEffect(barHeight) {
        if (barHeight == 0) return@LaunchedEffect
        aligned?.let { list.scrollToItem(it, -barHeight) }
        snapshotFlow {
            if (collapse || list.isScrollInProgress) null
            else list.layoutInfo.visibleItemsInfo.firstOrNull {
                it.offset == barHeight && it.index in data.starts
            }?.index
        }.collect { aligned = it }
    }
    if (choosing) {
        val choices = data.readings.mapIndexed { i, reading ->
            LiturgyChoice(i.toString(), data.titles[i], reading.reference)
        }
        LiturgyChoices(pluralStringResource(R.plurals.liturgy_sections, choices.size, choices.size), choices,
            active.toString(), close) { close(); jump(it.toInt()) }
    }
    note?.let { target ->
        val parts = target.split('/', limit = 3)
        val line = data.readings[parts[0].toInt()].lines[parts[1].toInt()]
        line.notes.resolveNote(parts[2])?.let { NoteSheet(it) { note = null } }
    }
    val body = if (wide) MaterialTheme.typography.bodyLarge.copy(fontSize = 19.sp, lineHeight = 31.sp)
        else MaterialTheme.typography.bodyLarge
    val gutter = with(LocalDensity.current) { 14.sp.toDp() * 1.56f }
    val inset = if (wide) 24.dp else 16.dp
    LazyColumn(modifier.testTag("liturgy").nestedScroll(connection), state = list) {
        item { heading() }
        stickyHeader {
            Box(Modifier.onSizeChanged { barHeight = it.height }.graphicsLayer { translationY = -size.height * offset }
                .then(if (collapse) Modifier.clearAndSetSemantics { } else Modifier)) {
                ReadingShortcuts(data.titles, active, choose, ::jump)
            }
        }
        data.readings.forEachIndexed { index, reading ->
            val book = edition.books.find { it.id == reading.book }
            val name = book?.indexTitle ?: reading.book
            val single = reading.chapters.keys.singleOrNull()?.takeIf { reading.lines.isNotEmpty() }
            @Composable
            fun chapterHeading(title: String, chapter: Int?) {
                if (chapter == null || book == null || chapter !in book.chapters) {
                    LiturgyReference(title, Modifier.padding(top = 4.dp))
                    return
                }
                ChapterLink(title, stringResource(R.string.liturgy_chapter, name, chapter),
                    "liturgy-open-$index-$chapter") {
                    usage?.action(index, "abrir_capitulo", "referencia")
                    val anchor = reading.chapters[chapter]?.let { VerseAnchor(it, 1) }
                    read(Location(edition.id, reading.book, chapter), anchor)
                }
            }
            item {
                Column(Modifier.padding(start = inset, end = inset, top = 20.dp, bottom = if (single == null) 12.dp else 4.dp)) {
                    SectionLabel(data.titles[index], Modifier.testTag("liturgy-heading-$index"))
                    chapterHeading(reading.reference, single)
                    if (reading.refrain.isNotBlank()) Text(reading.refrain, style = MaterialTheme.typography.bodyMedium,
                        fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (reading.notices.isNotEmpty()) LiturgyNotice(reading.notices.joinToString("\n\n"))
                // Uma correspondência pendente pode remeter a outro capítulo em 1950, sem versículos.
                for ((chapter, verse) in reading.chapters) {
                    if (verse == null) Box(Modifier.padding(horizontal = inset)) {
                        chapterHeading("$name $chapter", chapter)
                    }
                }
            }
            itemsIndexed(reading.lines) { i, line ->
                if (line.newChapter && reading.chapters.size > 1) {
                    Box(Modifier.padding(horizontal = inset)) {
                        chapterHeading("$name ${line.chapter}", line.chapter)
                    }
                }
                if (line.accessError) {
                    if (line.newChapter) LiturgyNotice(stringResource(R.string.liturgy_error_chapter), retry)
                } else {
                    if (line.jump) {
                        val omitted = stringResource(R.string.liturgy_jump)
                        Text("…", Modifier.padding(start = inset + gutter + 10.dp).clearAndSetSemantics {
                            contentDescription = omitted
                        }, style = body, color = MaterialTheme.colorScheme.secondary)
                    }
                    if (line.verse == null) {
                        LiturgyNotice(stringResource(R.string.liturgy_error_excerpt, name, line.chapter, line.number))
                    } else SelectionContainer(Modifier.padding(start = inset, end = inset, bottom = 6.dp,
                        top = if (line.stanza && i > 0) 14.dp else 0.dp)
                        .onFocusChanged { if (it.isFocused) turn?.textSelected = true }) {
                        VerseRow(line.verse, body, {
                            usage?.action(index, "abrir_nota", "nota")
                            note = "$index/$i/$it"
                        }, turn, gutter, null,
                            marked = false, share = null, selection = null, index = i,
                            prefix = "lit-$index-$i-", showHeading = false, preview = turn == null)
                    }
                }
            }
            item {
                HorizontalDivider(Modifier.padding(horizontal = inset).padding(top = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
        item {
            Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                BackToTop {
                    Usage.action("topo", "voltar", "liturgia")
                    hidden = false
                    scope.launch { list.animateScrollToItem(0) }
                }
                Text(stringResource(R.string.liturgy_footer), style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary, textAlign = TextAlign.Center)
                LiturgySource(stringResource(R.string.liturgy_cnbb))
            }
        }
    }
}

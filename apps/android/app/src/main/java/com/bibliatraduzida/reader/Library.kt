package com.bibliatraduzida.reader

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bibliatraduzida.R
import com.bibliatraduzida.Estatisticas
import com.bibliatraduzida.LocalConsentimento
import kotlinx.coroutines.CancellationException

// Apenas o caminho desta atividade. Uma virada de página nunca cria outra tela.
internal sealed interface Screen {
    data class Catalog(val edition: String) : Screen
    data class Contents(val edition: String, val book: String, val expand: Boolean) : Screen
    data class Liturgy(val date: String? = null, val celebration: String? = null, val section: Int? = null) : Screen
    data object Reading : Screen
}

internal data class Visit(val id: Long, val screen: Screen)
internal val reading = Visit(0L, Screen.Reading)
internal val LocalOpenLiturgy = compositionLocalOf<(() -> Unit)?> { null }

@Composable
internal fun Library(reader: ReaderViewModel, state: ReaderState, dark: Boolean) {
    val visit = reader.path.last()
    val screen = visit.screen.usageName(state.compared.isNotEmpty())
    val enabled = Estatisticas.ativas
    val visible = rememberSaveable(visit.id, state.location, enabled) { arrayListOf<String>() }
    // Observar o destino uma vez, fora de AnimatedContent e das prévias de virada.
    LaunchedEffect(enabled, visit, screen, state.linkId, state.location, state.editions.isNotEmpty(),
        state.location in state.pages, state.comparison != null, state.failed) {
        reader.visits.observe(enabled, visit, state)
    }
    var updates by rememberSaveable { mutableStateOf(false) }
    val progress by TextUpdates.progress.collectAsStateWithLifecycle()
    val installed = progress.status?.installed
    val changed = installed != null && installed.revision != state.revision
    val pending = progress.action == TextAction.INSTALL || progress.status?.pending != null || changed
    LaunchedEffect(installed?.revision, state.revision) {
        if (installed != null && !installed.updated && changed && state.editions.isNotEmpty()) {
            reader.applyTexts(installed)
        }
    }
    if (updates) TextPanel(state.revision, progress, reader::applyTexts) {
        updates = false
        TextUpdates.dismissResult()
    }
    val menu = remember(pending) { TextMenu(pending) { updates = true } }
    Surface(color = MaterialTheme.colorScheme.background) {
        CompositionLocalProvider(LocalTextMenu provides menu, LocalUsageScreen provides screen,
            LocalFeatureViews provides visible) {
            LibraryContent(reader, state, dark)
        }
    }
}

@Composable
private fun LibraryContent(reader: ReaderViewModel, state: ReaderState, dark: Boolean) {
    val path = reader.path
    val source = LocalUsageScreen.current
    val holder = rememberSaveableStateHolder()
    var showEditions by rememberSaveable { mutableStateOf(false) }
    val editions = { showEditions = true }
    fun replace(next: List<Visit>) {
        if (next.last() != reading) reader.dismissInvitation(forToday = false)
        for (visit in reader.path) if (visit != reading && visit !in next) holder.removeState(visit.id)
        reader.path = next
    }
    fun open(target: Screen) {
        // Uma só instância de cada destino. Voltar de um índice aberto pelo leitor
        // restaura a própria leitura, inclusive o deslocamento dentro do versículo.
        // O menu é compartilhado entre as telas. Ler o caminho no momento do toque.
        val remaining = reader.path.filterNot {
            it.screen == target || (target is Screen.Liturgy && it.screen is Screen.Liturgy)
        }
        replace(remaining + Visit(++reader.serial, target))
    }
    fun liturgy() = open(Screen.Liturgy())
    fun toReader() = replace(listOf(reading))
    fun back() {
        val target = path.getOrNull(path.lastIndex - 1) ?: reading
        Usage.navigate(target.screen.usageName(state.compared.isNotEmpty()), "voltar", source)
        if (path.size > 1) replace(path.dropLast(1)) else toReader()
    }
    fun catalog(edition: String) {
        val previous = path.indexOfFirst { it.screen == Screen.Catalog(edition) }
        if (previous >= 0) replace(path.take(previous + 1)) else open(Screen.Catalog(edition))
    }
    fun contents(edition: String, book: String, expand: Boolean) = open(Screen.Contents(edition, book, expand))
    fun read(location: Location, anchor: VerseAnchor? = null) {
        Usage.navigate("leitura", "escolher", source)
        holder.removeState(reading.id)
        val comparisons = if (path.last().screen is Screen.Liturgy) emptyList() else state.compared
        reader.navigate(location, anchor, highlight = anchor != null, compared = comparisons)
        replace(path.filterNot { it == reading } + reading)
    }
    fun compareFromIndex(location: Location, other: String) {
        Usage.navigate("comparacao", "abrir", "indice_edicao")
        holder.removeState(reading.id)
        reader.navigate(location, null, compared = listOf(other))
        replace(path.filterNot { it == reading } + reading)
    }

    BackHandler(enabled = path.size > 1 || path.last() != reading, onBack = ::back)
    CompositionLocalProvider(LocalOpenLiturgy provides { liturgy() }) {
        SourceLayout(path.last().id, state.location) {
            if (state.editions.isEmpty()) {
                Loading(state.failed, reader::load)
                return@SourceLayout
            }
            if (showEditions) {
                PanelView("edicoes", "menu")
                EditionSheet(state.editions, { showEditions = false }) {
                    showEditions = false
                    catalog(it)
                }
            }
            AnimatedContent(
                targetState = path.last(),
                transitionSpec = {
                    val sign = if (targetState.id > initialState.id) 1 else -1
                    (slideInHorizontally(tween(260)) { sign * it / 10 } + fadeIn(tween(210, 45)))
                        .togetherWith(slideOutHorizontally(tween(185)) { -sign * it / 16 } + fadeOut(tween(130)))
                },
                label = "Navegação",
            ) { visit ->
                holder.VisitContent(visit, visit == path.last()) {
                    val toggle = { reader.setDark(!dark) }
                    when (val screen = visit.screen) {
                        is Screen.Liturgy -> LiturgyScreen(
                            screen, reader, state.editions.first { it.id == "figueiredo" },
                            dark, toggle, editions, ::toReader, ::back, ::read,
                        )
                        is Screen.Catalog -> {
                            val edition = state.editions.first { it.id == screen.edition }
                            val testament = edition.books.find { it.id == state.location.bookId }?.testament
                                ?: edition.books.first().testament
                            CatalogScreen(
                                edition, testament, dark, toggle, ::toReader, ::back, editions,
                                { book -> contents(edition.id, book.id, false) }, { read(it) },
                                ::compareFromIndex,
                            )
                        }
                        is Screen.Contents -> {
                            val edition = state.editions.first { it.id == screen.edition }
                            val book = edition.book(screen.book)
                            LoadBookIndex(reader, edition, book) { index ->
                                BookScreen(
                                    state.editions, edition, book, index, screen.expand, dark, toggle,
                                    ::toReader, ::back, editions, { catalog(edition.id) }, { contents(it, book.id, false) }, ::read,
                                )
                            }
                        }
                        Screen.Reading -> {
                            val location = state.location
                            val chapter = state.pages[location]
                            key(location.path) {
                                // A folha continua na tela enquanto a nova combinação é lida.
                                var comparing by rememberSaveable { mutableStateOf(false) }
                                fun change(ids: List<String>) {
                                    val position = reader.saved
                                    val anchor = when {
                                        position == null -> state.anchor
                                        position.item == 0 -> null
                                        position.verse != null -> position.verse
                                        // Biografias e rodapé seguem o último versículo.
                                        else -> state.comparison?.rows?.lastOrNull()?.anchor
                                            ?: chapter?.verses?.lastOrNull()?.let { VerseAnchor(it.number, it.occurrence) }
                                    }
                                    reader.compare(ids, anchor)
                                }
                                if (comparing) {
                                    PanelView("comparacao")
                                    ComparisonPicker(state, ::change) { comparing = false }
                                }
                                val edition = state.editions.first { it.id == location.editionId }
                                if (state.failed && chapter == null) {
                                    MissingChapter(location, edition, reader::load) {
                                        contents(edition.id, location.bookId, false)
                                    }
                                } else if (chapter == null || (state.compared.isNotEmpty() && state.comparison == null)) {
                                    Loading(state.failed, reader::load)
                                } else BoxWithConstraints(Modifier.fillMaxSize()) {
                                    val sources = chapterSources(state)
                                    ChapterReader(
                                        state, chapter, constraints.maxWidth, constraints.maxHeight,
                                        reader::navigate, reader::saved, reader::savePosition, reader::hintShown, reader::clearMark,
                                        reader::mark, ::change, reader::retryComparison, { comparing = true },
                                        { book, expand -> contents(edition.id, book.id, expand) },
                                    ) { shareChapter, compare ->
                                        LibraryMenu(dark, toggle, editions, edition = { catalog(edition.id) },
                                            book = { contents(edition.id, location.bookId, false) }, shareChapter = shareChapter,
                                            compare = compare, extras = state.compared.size, sources = sources)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            // O prazo do convite só começa quando o leitor puder vê-lo.
            if (path.last() == reading && state.pages[state.location] != null && LocalConsentimento.current?.aberta != true) {
                reader.invitation?.let { invitation ->
                    key(invitation) {
                        LiturgyInvitation(invitation.date, reader.liturgy, ::liturgy) { forToday ->
                            if (reader.invitation === invitation) reader.dismissInvitation(forToday)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadBookIndex(reader: ReaderViewModel, edition: Edition, book: Book, content: @Composable (BookIndex) -> Unit) {
    var attempt by remember { mutableIntStateOf(0) }
    var index by remember { mutableStateOf<BookIndex?>(null) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(attempt) {
        failed = false
        try {
            index = reader.bookIndex(edition.id, book.id)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            Log.e("Reader", "Falha ao abrir ${edition.id}/${book.id}", failure)
            Usage.error("indice_livro", "acervo")
            failed = true
        }
    }
    val data = index
    if (data != null) content(data) else Loading(failed) { attempt++ }
}

@Composable
private fun Loading(failed: Boolean, retry: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (failed) Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.read_error), style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = retry) { Text(stringResource(R.string.retry)) }
        } else CircularProgressIndicator()
    }
}

package com.bibliatraduzida.reader

import android.app.Application
import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.core.os.bundleOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ReaderState(
    val editions: List<Edition> = emptyList(),
    val location: Location = Location("figueiredo", "genesis", 1),
    val pages: Map<Location, Chapter> = emptyMap(),
    val compared: List<String> = emptyList(),
    val comparison: Comparison? = null,
    val anchor: VerseAnchor? = null,
    val marked: VerseAnchor? = null,
    val linkId: Long = 0,
    val showBooksHint: Boolean = false,
    val dark: Boolean? = null,
    val failed: Boolean = false,
)

class ReaderViewModel(application: Application, savedState: SavedStateHandle) : AndroidViewModel(application) {
    private val preferences = application.getSharedPreferences("reader", Context.MODE_PRIVATE)
    private val current = MutableStateFlow(ReaderState())
    val state = current.asStateFlow()
    private var loading: Job? = null
    private var pendingLink: String? = null
    internal var saved: ReadingPosition? = null
        private set
    internal var path by mutableStateOf(listOf(reading))
    internal var serial = 0L
    private val session = savedState.get<Bundle>("session")

    init {
        // Somente para a tarefa nos Recentes. Uma abertura nova continua a ler
        // apenas a posição das preferências, sem repetir o link ou compartilhar.
        savedState.setSavedStateProvider("session") {
            val state = current.value
            val visit = path.last()
            val index = when (val screen = visit.screen) {
                is Screen.Catalog -> screen.edition
                is Screen.Contents -> "${screen.edition}/${screen.book}"
                Screen.Reading -> null
            }
            bundleOf(
                "path" to state.location.path, "verse" to state.marked?.number,
                "occurrence" to state.marked?.occurrence, "linkId" to state.linkId,
                "index" to index, "visit" to visit.id, "serial" to serial,
            )
        }
        load()
    }

    private fun restoreSession(catalog: ReaderState): ReaderState {
        val data = session ?: return catalog
        val index = data.getString("index")?.let { catalog.editions.readingLink("https://bibliatraduzida.com/$it/") }
        serial = data.getLong("serial")
        if (index is ReadingLink.Index) path = listOf(reading, Visit(data.getLong("visit"), index.screen))
        val marked = if (data.getString("path") == catalog.location.path && data.getInt("occurrence") > 0)
            VerseAnchor(data.getInt("verse"), data.getInt("occurrence")) else null
        return catalog.copy(marked = marked, linkId = data.getLong("linkId"))
    }

    private fun read(path: String) = getApplication<Application>().assets
        .open(path).bufferedReader().use { it.readText() }

    fun load() {
        if (current.value.editions.isNotEmpty()) {
            reload()
            return
        }
        loading?.cancel()
        loading = viewModelScope.launch {
            current.update { it.copy(failed = false) }
            try {
                val (catalog, start) = withContext(Dispatchers.IO) {
                    val editions = parseNavigation(read("navegacao.json"))
                    val stored = preferences.all
                    val position = ReadingPosition.decode(stored["lastReading"] as? String, editions)
                    ReaderState(
                        editions = editions,
                        location = position?.location ?: Location("figueiredo", "genesis", 1),
                        compared = position?.compared.orEmpty(),
                        showBooksHint = stored["booksHintSeen"] != true,
                        dark = stored["dark"] as? Boolean,
                    ) to position
                }
                saved = start
                current.value = restoreSession(catalog)
                val link = pendingLink?.let { catalog.editions.readingLink(it) }
                pendingLink = null
                if (link != null) enter(link)
                preload()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Log.e("Reader", "Falha ao abrir o catálogo", failure)
                current.update { it.copy(failed = true) }
            }
        }
    }

    suspend fun bookIndex(edition: String, book: String): BookIndex = withContext(Dispatchers.IO) {
        parseBookIndex(read("edicoes/$edition/$book/index.json"), read("sumarios/$edition/$book.json"))
    }

    internal fun openLink(url: String) {
        val catalog = current.value.editions
        if (catalog.isEmpty()) {
            pendingLink = url
            return
        }
        val link = catalog.readingLink(url) ?: return
        enter(link)
        if (link is ReadingLink.Passage) reload()
    }

    private fun enter(link: ReadingLink) {
        // Descartar seletores e notas da visita anterior inclusive no mesmo capítulo.
        path = if (link is ReadingLink.Index) listOf(reading, Visit(++serial, link.screen)) else listOf(reading)
        if (link is ReadingLink.Passage) {
            saved = null
            current.update { it.copy(location = link.location, anchor = link.verse, marked = link.verse,
                compared = link.compared, comparison = null, failed = false, linkId = it.linkId + 1) }
        } else current.update { it.copy(linkId = it.linkId + 1) }
    }

    fun navigate(
        destination: Location,
        anchor: VerseAnchor?,
        highlight: Boolean = false,
        compared: List<String> = current.value.compared,
    ) {
        saved = null
        current.update {
            it.copy(location = destination, anchor = anchor, marked = if (highlight) anchor else null,
                compared = it.editions.comparisonIds(destination.editionId, compared), comparison = null)
        }
        reload()
    }

    fun compare(ids: List<String>, anchor: VerseAnchor?) {
        val state = current.value
        val compared = state.editions.comparisonIds(state.location.editionId, ids)
        if (compared == state.compared) return
        // A última célula da linha pode sair junto com uma edição (Dt 21,20).
        // Manter a âncora para retomar no vizinho sem destacar outro versículo.
        val marked = state.marked?.takeIf { target ->
            (compared + state.location.editionId).any { id ->
                val chapter = state.pages[state.location.copy(editionId = id)]
                chapter == null || chapter.verses.any { it.number == target.number && it.occurrence == target.occurrence }
            }
        }
        saved = null
        current.update { it.copy(compared = compared, comparison = null, anchor = anchor, marked = marked) }
        reload()
    }

    fun retryComparison() {
        current.update { it.copy(comparison = null) }
        reload()
    }

    private fun reload() {
        loading?.cancel()
        loading = viewModelScope.launch { preload() }
    }

    private fun readChapter(page: Location): Chapter? = try {
        parseChapter(read(page.path))
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: Exception) {
        Log.e("Reader", "Falha ao carregar a leitura de ${page.path}", failure)
        null
    }

    private suspend fun preload() {
        val state = current.value
        val destination = state.location
        val primary = state.editions.first { it.id == destination.editionId }
        val editions = listOf(primary) + state.editions.filter { it.id in state.compared }
        val targets = editions.map { destination.copy(editionId = it.id) }
        val neighbors = listOfNotNull(primary.neighbor(destination, -1), primary.neighbor(destination, 1))
        val cache = state.pages.filterKeys { it in targets || it in neighbors }
        current.update { it.copy(failed = false, pages = cache) }

        // Publicar a grade inteira de uma vez. Uma nova navegação cancela
        // também o retorno de withContext e impede publicar a seleção antiga.
        if (targets.size > 1 || destination !in cache) {
            val (pages, comparison) = withContext(Dispatchers.IO) {
                val loaded = targets.map { page ->
                    async { (cache[page] ?: readChapter(page))?.let { page to it } }
                }.awaitAll().filterNotNull().toMap()
                val grid = if (editions.size > 1 && destination in loaded)
                    Comparison(editions, loaded.mapKeys { it.key.editionId }) else null
                loaded to grid
            }
            current.update {
                it.copy(pages = cache + pages, comparison = comparison, failed = destination !in pages)
            }
            if (destination !in pages) return
        }
        // As prévias durante o gesto continuam usando apenas a edição principal.
        for (page in neighbors) {
            if (page in cache) continue
            val chapter = withContext(Dispatchers.IO) { readChapter(page) } ?: continue
            current.update { it.copy(pages = it.pages + (page to chapter)) }
        }
    }

    fun savePosition(position: ReadingPosition) {
        val state = current.value
        if (position.location != state.location || position.compared != state.compared || saved == position) return
        saved = position
        preferences.edit { putString("lastReading", position.encode()) }
    }

    internal fun mark(verse: VerseAnchor) {
        current.update { it.copy(marked = verse) }
    }

    internal fun clearMark() {
        current.update { if (it.marked == null) it else it.copy(marked = null) }
    }

    fun hintShown() {
        current.update { it.copy(showBooksHint = false) }
        preferences.edit { putBoolean("booksHintSeen", true) }
    }

    fun setDark(dark: Boolean) {
        current.update { it.copy(dark = dark) }
        preferences.edit { putBoolean("dark", dark) }
    }
}

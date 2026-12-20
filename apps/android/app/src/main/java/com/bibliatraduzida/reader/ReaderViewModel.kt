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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ReaderState(
    val editions: List<Edition> = emptyList(),
    val location: Location = Location("figueiredo", "genesis", 1),
    val pages: Map<Location, Chapter> = emptyMap(),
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
        val marked = if (data.getString("path") == catalog.location.path && data.getInt("verse") > 0)
            VerseAnchor(data.getInt("verse"), data.getInt("occurrence")) else null
        return catalog.copy(marked = marked, linkId = data.getLong("linkId"))
    }

    private fun read(path: String) = getApplication<Application>().assets
        .open(path).bufferedReader().use { it.readText() }

    fun load() {
        if (current.value.editions.isNotEmpty()) {
            val state = current.value
            navigate(state.location, state.anchor, state.marked != null)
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
                        showBooksHint = stored["booksHintSeen"] != true,
                        dark = stored["dark"] as? Boolean,
                    ) to position
                }
                saved = start
                current.value = restoreSession(catalog)
                val link = pendingLink?.let { catalog.editions.readingLink(it) }
                pendingLink = null
                if (link != null) enter(link)
                preload(current.value.location)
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
        if (link is ReadingLink.Passage) {
            loading?.cancel()
            loading = viewModelScope.launch { preload(link.location) }
        }
    }

    private fun enter(link: ReadingLink) {
        // Descartar seletores e notas da visita anterior inclusive no mesmo capítulo.
        path = if (link is ReadingLink.Index) listOf(reading, Visit(++serial, link.screen)) else listOf(reading)
        if (link is ReadingLink.Passage) {
            saved = null
            current.update { it.copy(location = link.location, anchor = link.verse, marked = link.verse,
                failed = false, linkId = it.linkId + 1) }
        } else current.update { it.copy(linkId = it.linkId + 1) }
    }

    fun navigate(destination: Location, anchor: VerseAnchor?, highlight: Boolean = false) {
        loading?.cancel()
        saved = null
        current.update { it.copy(location = destination, anchor = anchor, marked = if (highlight) anchor else null) }
        loading = viewModelScope.launch { preload(destination) }
    }

    private suspend fun preload(destination: Location) {
        try {
            val edition = current.value.editions.first { it.id == destination.editionId }
            val neighbors = listOfNotNull(edition.neighbor(destination, -1), edition.neighbor(destination, 1))
            // Reaproveitar a prévia ao virar e descartar as páginas que saíram da janela.
            current.update { old ->
                old.copy(
                    failed = false,
                    pages = old.pages.filterKeys { it == destination || it in neighbors },
                )
            }
            for (page in listOf(destination) + neighbors) {
                if (page in current.value.pages) continue
                val chapter = withContext(Dispatchers.IO) { parseChapter(read(page.path)) }
                current.update { it.copy(pages = it.pages + (page to chapter)) }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            Log.e("Reader", "Falha ao carregar a leitura de ${destination.path}", failure)
            current.update { it.copy(failed = destination !in it.pages) }
        }
    }

    fun savePosition(position: ReadingPosition) {
        if (position.location != current.value.location || saved == position) return
        saved = position
        preferences.edit { putString("lastReading", position.encode()) }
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

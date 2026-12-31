package com.bibliatraduzida.reader

import org.junit.Assert.assertEquals
import org.junit.Test

class ReaderUsageTest {
    private val visits = ScreenVisits()
    private val events = mutableListOf<Pair<String, String>>()
    private val chapter = Chapter(1, RichText("texto privado"), emptyList(), emptyMap())
    private val edition = Edition("edicao_teste", "nome", "pt", emptyList())
    private val page = Location(edition.id, "livro_teste", 1)
    private val initial = ReaderState(
        editions = listOf(edition), location = page, pages = mapOf(page to chapter),
    )

    private fun show(state: ReaderState, visit: Visit = reading, enabled: Boolean = true) {
        visits.observe(enabled, visit, state) { screen, source -> events += screen to source }
    }

    @Test
    fun waitForCurrentPageAndIgnorePreviewRecompositionAndRotation() {
        val next = page.copy(number = 2)
        show(ReaderState())
        show(initial.copy(pages = emptyMap()))
        show(initial)
        show(initial.copy(dark = true))
        val preview = initial.copy(pages = initial.pages + (next to chapter))
        show(preview)
        show(preview.copy(location = next))
        show(preview.copy(location = next, marked = VerseAnchor(1, 1)))
        assertEquals(listOf("leitura" to "direto", "leitura" to "leitura"), events)
    }

    @Test
    fun countRealScreenChangesWithoutContentsReferencesDatesOrUrls() {
        show(initial)
        val loading = initial.copy(compared = listOf("outra"))
        show(loading)
        val comparison = Comparison(listOf(edition), mapOf(edition.id to chapter))
        show(loading.copy(comparison = comparison))
        show(loading.copy(comparison = comparison, compared = listOf("outra", "terceira")))
        show(initial, Visit(1, Screen.Catalog(edition.id)))
        show(initial, Visit(2, Screen.Contents(edition.id, page.bookId, false)))
        show(initial, Visit(3, Screen.Liturgy("2026-10-01", "escolha")))
        show(initial)
        show(initial.copy(linkId = 1))
        assertEquals(listOf(
            "leitura" to "direto", "comparacao" to "leitura", "indice_edicao" to "comparacao",
            "indice_livro" to "indice_edicao", "liturgia" to "indice_livro",
            "leitura" to "liturgia", "leitura" to "leitura",
        ), events)
    }

    @Test
    fun missingChapterAndSuccessfulRetryAreDistinctFromLoading() {
        val loading = initial.copy(pages = emptyMap())
        show(loading)
        show(loading.copy(failed = true))
        show(loading)
        show(initial)
        assertEquals(listOf(
            "leitura_indisponivel" to "direto", "leitura" to "leitura_indisponivel",
        ), events)
    }

    @Test
    fun consentStartsAtCurrentScreenAndRevocationForgetsPreviousScreen() {
        show(initial, enabled = false)
        val liturgy = Visit(1, Screen.Liturgy())
        show(initial, liturgy)
        show(initial, liturgy, enabled = false)
        show(initial, enabled = false)
        show(initial)
        assertEquals(listOf("liturgia" to "direto", "leitura" to "direto"), events)
    }
}

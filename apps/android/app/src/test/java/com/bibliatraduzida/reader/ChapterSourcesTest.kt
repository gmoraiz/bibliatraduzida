package com.bibliatraduzida.reader

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class ChapterSourcesTest {
    private val assets = File(requireNotNull(System.getProperty("reader.assets")))
    private val editions = parseNavigation(File(assets, "navegacao.json").readText())
    private val location = Location("figueiredo-original", "genesis", 1)

    @Test
    fun bothPrintingsUseTheSameChapterAndOnlyAvailableExternalLinksAppear() {
        val ids = listOf("vulgata", "figueiredo", "douay-rheims")
        val pages = (ids + location.editionId).associate { id ->
            val target = location.copy(editionId = id)
            target to parseChapter(File(assets, target.path).readText())
        }
        val state = ReaderState(editions, location, pages, ids)
        val links = state.sourceLinks()
        assertEquals(printedEditions.reversed() + listOf("vulgata", "douay-rheims"), links.keys.toList())
        assertEquals("https://bibliatraduzida.com/pdfs/figueiredo-original/genesis/1.pdf", links[location.editionId])
        assertEquals("https://bibliatraduzida.com/pdfs/figueiredo/genesis/1.pdf", links["figueiredo"])
        for (id in listOf("vulgata", "douay-rheims")) {
            val source = pages.getValue(location.copy(editionId = id)).sourceLink
            assertTrue(source!!.contains(".wikisource.org/"))
            assertEquals(source, links[id])
        }
        val james = Location("vulgata", "tiago", 1)
        assertTrue(state.copy(location = james, compared = emptyList(),
            pages = mapOf(james to parseChapter(File(assets, james.path).readText()))).sourceLinks().isEmpty())
    }

    @Test
    fun introductionShortcutsReferToExistingDocuments() {
        val chapter = File(requireNotNull(System.getProperty("chapter.file")))
        val root = requireNotNull(chapter.parentFile?.parentFile?.parentFile)
        val original = editions.first { it.id == "figueiredo-original" }
        val recent = editions.first { it.id == "figueiredo" }
        // A introdução breve de 1950 já termina com o vínculo. Não duplicar a ação.
        assertEquals("", recent.book("genesis").introductionPdf)
        assertEquals("/pdfs/figueiredo-original/genesis/introducao.pdf", original.book("genesis").introductionPdf)
        for (edition in editions) for (book in edition.books) {
            val pdf = book.introductionPdf
            if (pdf.isEmpty()) continue
            assertTrue(pdf, book.hasIntroduction && edition.id in printedEditions)
            assertTrue(pdf, File(root, pdf.removePrefix("/pdfs/")).isFile)
        }
    }

    @Test
    fun legacyLinksKeepThePageAndDoNotMovePhotosOrOtherSites() {
        val pdf = "/pdfs/figueiredo-original/romanos/6.pdf#page=6"
        assertEquals(pdf, publicPdfPath("/edicoes/figueiredo-original/romanos/6.pdf#page=6"))
        assertTrue(isSourcePdf("https://bibliatraduzida.com" + pdf))
        for (link in listOf(pdf, "/edicoes/figueiredo/lucas/mapa.png", "#nota", "https://example.org/edicoes/1.pdf"))
            assertEquals(link, publicPdfPath(link))
    }

    @Test
    fun printedPageFragmentsAreOneBasedAndBounded() {
        val url = location.chapterPdf("figueiredo-original")
        assertEquals(0, sourcePage(url, 9))
        assertEquals(4, sourcePage("$url#page=5", 9))
        assertEquals(8, sourcePage("$url#page=12", 9))
        assertEquals(0, sourcePage("$url#page=-1", 9))
        assertEquals(0, sourcePage("$url#page=x", 9))
    }

    @Test
    fun pinchPreservesThePointBetweenFingersAndPanStopsAtEdges() {
        val after = pageFocus(.5f, 400f, 400, 300f, 0f, 2f)
        assertEquals(.625f, after, .0001f)
        assertEquals(.75f, after + 100f / 800f, .0001f)
        assertEquals(.25f, pageFocus(after, 800f, 400, 200f, 999f, 1f), .0001f)
        assertEquals(.75f, pageFocus(after, 800f, 400, 200f, -999f, 1f), .0001f)
        assertEquals(.5f, pageCenter(.75f, 300f, 400), .0001f)
    }
}

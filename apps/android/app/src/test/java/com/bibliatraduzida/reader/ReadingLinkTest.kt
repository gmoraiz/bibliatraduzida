package com.bibliatraduzida.reader

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadingLinkTest {
    private val assets = File(requireNotNull(System.getProperty("reader.assets")))
    private val catalog = parseNavigation(File(assets, "navegacao.json").readText())
    private val site = "https://bibliatraduzida.com"

    private fun quote(edition: String, book: String, chapter: Int, number: Int): SharedPassage {
        val location = Location(edition, book, chapter)
        val source = parseChapter(File(assets, location.path).readText())
        val index = source.verses.indexOfFirst { it.number == number }
        return requireNotNull(source.toSharedPassage(catalog.single { it.id == edition },
            location, source.fullVerseRange(index)))
    }

    @Test
    fun linksAreResolvedAgainstTheInstalledCatalog() {
        assertEquals(ReadingLink.Resume, catalog.readingLink("$site/"))
        for (edition in catalog) {
            val base = "$site/${edition.id}"
            val index = ReadingLink.Index(Screen.Catalog(edition.id))
            assertEquals(index, catalog.readingLink(base))
            assertEquals(index, catalog.readingLink("$base/desconhecido/1/"))
            val book = ReadingLink.Index(Screen.Contents(edition.id, "genesis", false))
            assertEquals(book, catalog.readingLink("$base/genesis/"))
            assertEquals(book, catalog.readingLink("$base/genesis/51"))
            assertEquals(book, catalog.readingLink("$base/genesis/1/extra"))
            assertEquals(book, catalog.readingLink("$base/genesis//1"))
            assertEquals(index, catalog.readingLink("$base//1"))
            for (suffix in listOf("?v=12", "#v-12", "#v12")) {
                assertEquals(ReadingLink.Passage(Location(edition.id, "genesis", 1), VerseAnchor(12, 1)),
                    catalog.readingLink("$base/genesis/1/$suffix"))
            }
            assertEquals(
                ReadingLink.Passage(Location(edition.id, "genesis", 1), VerseAnchor(12, 1),
                    catalog.map { it.id } - edition.id),
                catalog.readingLink("$base/genesis/1/?compare=all&v=12"),
            )
        }
    }

    @Test
    fun liturgyKeepsTheDateCelebrationAndReadingWithoutClaimingTheIndexFile() {
        assertEquals(ReadingLink.Index(Screen.Liturgy()), catalog.readingLink("$site/liturgia/"))
        assertEquals(ReadingLink.Index(Screen.Liturgy("2026-06-13", "santos.06-13", 3)),
            catalog.readingLink("$site/liturgia?data=2026-06-13&celebracao=santos.06-13#leitura-3"))
        assertNull(catalog.readingLink("$site/liturgia/indice.json"))
    }

    @Test
    fun comparisonRestoresOnlyOtherEditionsInCatalogOrder() {
        val path = "$site/figueiredo/salmos/9/"
        val passage = ReadingLink.Passage(Location("figueiredo", "salmos", 9), VerseAnchor(22, 1))
        val selected = passage.copy(compared = listOf("figueiredo-original", "douay-rheims"))
        assertEquals(selected, catalog.readingLink(
            "$path?v=22&compare=douay-rheims,figueiredo,nao-existe,figueiredo-original,douay-rheims",
        ))
        assertEquals(selected, catalog.readingLink(
            "$path?compare=douay-rheims%2Cfigueiredo%2cfigueiredo-original#v-22",
        ))
        assertEquals(passage, catalog.readingLink("$path?compare=figueiredo,all,&v=22"))
        assertEquals(passage, catalog.readingLink("$path?outro=%26compare=all&v=22"))
        assertEquals(selected.copy(verse = null), catalog.readingLink(
            "$path?compare=douay-rheims,figueiredo-original",
        ))
    }

    @Test
    fun invalidRoutesCannotAddressArbitraryFiles() {
        for (url in listOf(
            "$site/pdfs/figueiredo/genesis/1.pdf", "$site/edicoes/figueiredo/genesis/1.pdf", "$site/edicoes/figueiredo/romanos/6-versiculo-1.png",
            "$site/inexistente/",
            "https://bibliatraduzida.com.exemplo.org/figueiredo/", "https://user@bibliatraduzida.com/",
            "file:///figueiredo/genesis/1/", "https:foo", "$site/%xx",
        )) assertNull(url, catalog.readingLink(url))
        for (number in listOf("-1", "0", "3abc", "2147483648", "")) {
            assertEquals(ReadingLink.Passage(Location("figueiredo", "genesis", 1), null),
                catalog.readingLink("$site/figueiredo/genesis/1/?v=$number"))
        }
    }

    @Test
    fun sharesPrintedNumbersAndLinksToTheLogicalVerse() {
        val psalm = quote("figueiredo", "salmos", 9, 22)
        assertEquals("Livro dos Salmos 9 (Salmo 10), 1", psalm.reference)
        assertEquals("$site/figueiredo/salmos/9/?v=22", psalm.link)
        assertEquals("1 ${psalm.text}\n\n${psalm.reference}\n${psalm.edition}\n\n${psalm.link}", psalm.message)
        val repeated = quote("figueiredo-original", "genesis", 13, 5)
        assertTrue(repeated.reference.endsWith(" 13, 4"))
        assertTrue(repeated.link.endsWith("/13/?v=5"))
        assertTrue(quote("figueiredo-original", "eclesiastico", 29, 16).reference.endsWith(", 16 17 18"))
        val epigraph = quote("figueiredo-original", "salmos", 118, 0)
        assertEquals("$site/figueiredo-original/salmos/118/", epigraph.link)
        assertFalse(epigraph.message.startsWith("0 "))
    }

    @Test
    fun onlyPrintedCallsAreIncludedAndMarkupDoesNotLeakIntoQuotes() {
        val samuel = quote("figueiredo-original", "1-samuel", 13, 1).text
        assertTrue("(a)" in samuel && "(b)" in samuel)
        assertFalse("Anno" in samuel || "<sup" in samuel || "<em" in samuel)
        assertTrue(quote("figueiredo", "genesis", 1, 1).text.endsWith("(1)"))
        assertTrue(quote("vulgata", "cantico-dos-canticos", 1, 1).text.startsWith("<Sponsa>"))
        assertFalse("[" in quote("douay-rheims", "genesis", 2, 9).text)
        assertTrue("[que abunde]" in quote("figueiredo-original", "romanos", 6, 1).text)
        assertTrue('\n' in quote("figueiredo", "salmos", 9, 7).text)
    }
}

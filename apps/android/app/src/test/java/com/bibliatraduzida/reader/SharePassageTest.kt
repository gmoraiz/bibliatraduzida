package com.bibliatraduzida.reader

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SharePassageTest {
    private val assets = File(requireNotNull(System.getProperty("reader.assets")))
    private val catalog = parseNavigation(File(assets, "navegacao.json").readText())
    private fun load(location: Location) = parseChapter(File(assets, location.path).readText())
    private fun Chapter.share(location: Location, range: PassageRange? = null) =
        toSharedPassage(catalog.single { it.id == location.editionId }, location, range)

    @Test
    fun selectionAcrossVersesKeepsTheExactEndsInEitherDirection() {
        val location = Location("figueiredo", "genesis", 1)
        val chapter = load(location)
        val verses = chapter.verses
        val start = verses[3].text.text.indexOf("Deus")
        val end = verses[5].text.text.indexOf(" o firmamento")
        val selected = requireNotNull(chapter.share(location, PassageRange(3, start, 5, end)))
        assertEquals(selected, chapter.share(location, PassageRange(5, end, 3, start)))
        val text = verses[3].text.text.substring(start) + "\n" + verses[4].text.text +
            "\n" + verses[5].text.text.take(end)
        assertEquals(text, selected.text)
        assertEquals("Gênesis 1, 4–6", selected.reference)
        assertEquals("https://bibliatraduzida.com/figueiredo/genesis/1/?v=4", selected.link)
        val numbered = "4 " + verses[3].text.text.substring(start) + "\n5 " + verses[4].text.text +
            "\n6 " + verses[5].text.text.take(end)
        assertEquals("$numbered\n\nGênesis 1, 4–6\nPe. Figueiredo (1950)", selected.citation)
        assertEquals("${selected.citation}\n\n${selected.link}", selected.message)
        assertFalse(selected.wholeChapter)
        assertEquals(listOf("4", "5", "6"), selected.parts.map { it.number })
        assertEquals(chapter.fullVerseRange(3, 5), chapter.fullVerseRange(5, 3))
    }

    @Test
    fun croppingRebasesEditorialSpansAndOnlyRemovesGeneratedNotes() {
        val location = Location("figueiredo", "genesis", 1)
        val text = RichText(
            "XXab(c)deY[1]",
            calls = listOf(NoteCall("c", 4, 7), NoteCall("end", 10, 13, synthetic = true)),
            italics = listOf(0..3), bold = listOf(6..9), superscript = listOf(4..6, 10..12),
        )
        val chapter = Chapter(1, RichText(""), listOf(Verse(1, text, 1)), emptyMap())
        val selected = requireNotNull(chapter.share(location, PassageRange(0, 3, 0, 9)))
        assertEquals(RichText("b(c)de", listOf(NoteCall("c", 1, 4)), listOf(0..0), listOf(3..5),
            listOf(1..3)), selected.parts.single().text)
        assertEquals("XXab(c)deY", chapter.share(location, chapter.fullVerseRange(0))?.text)
        assertNull(chapter.share(location, PassageRange(0, 10, 0, 13)))
        assertNull(chapter.share(location, PassageRange(0, 4, 0, 4)))
        assertNull(chapter.share(location, PassageRange(0, 0, 1, 8)))
        assertNull(chapter.share(location, PassageRange(0, 0, 0, 14)))
    }

    @Test
    fun referencesKeepRepeatedAndGroupedNumbersWhileLinksUseLogicalPositions() {
        val location = Location("figueiredo-original", "genesis", 13)
        val chapter = load(location)
        val selected = requireNotNull(chapter.share(location, chapter.fullVerseRange(4)))
        assertTrue(selected.reference.endsWith(" 13, 4"))
        assertEquals(chapter.verses[4].text.text, selected.text)
        assertEquals(ReadingLink.Passage(location, VerseAnchor(5, 1)), catalog.readingLink(selected.link))

        val other = Location("figueiredo-original", "eclesiastico", 29)
        val grouped = load(other)
        val single = requireNotNull(grouped.share(other, grouped.fullVerseRange(15)))
        assertTrue(single.reference.endsWith(", 16 17 18"))
        assertTrue(single.message.startsWith("16 17 18 "))
        assertTrue(single.link.endsWith("?v=16"))
    }

    @Test
    fun anIntervalCanStartInOrCrossIntoTheSecondPsalm() {
        val location = Location("figueiredo", "salmos", 9)
        val chapter = load(location)
        val second = requireNotNull(chapter.share(location, chapter.fullVerseRange(21, 22)))
        assertEquals("Livro dos Salmos 9 (Salmo 10), 1–2", second.reference)
        assertTrue(second.link.endsWith("?v=22"))
        assertTrue(second.parts.first().heading.text.isEmpty())
        val cross = requireNotNull(chapter.share(location, chapter.fullVerseRange(20, 22)))
        assertEquals("Livro dos Salmos 9, 21 – Salmo 10, 2", cross.reference)
        assertEquals(listOf("21", "1", "2"), cross.parts.map { it.number })
        assertTrue(cross.link.endsWith("?v=21"))
    }

    @Test
    fun aComparedVerseCitesItsOwnEditionAndReopensTheSameRowInAllEditions() {
        val url = "https://bibliatraduzida.com/figueiredo/salmos/9/"
        val link = catalog.readingLink("${url}?compare=all&v=22") as ReadingLink.Passage
        val chapters = catalog.associate { it.id to load(link.location.copy(editionId = it.id)) }
        val row = Comparison(catalog, chapters).rows.single { it.anchor == link.verse }
        fun share(id: String): SharedPassage {
            val edition = catalog.single { it.id == id }
            val location = link.location.copy(editionId = id)
            val chapter = chapters.getValue(id)
            val range = chapter.fullVerseRange(chapter.verses.indexOf(row.verses.getValue(id)))
            return requireNotNull(chapter.toSharedPassage(edition, location, range, link.location, link.compared))
        }
        val original = share("figueiredo-original")
        assertEquals("Livro dos Salmos 9 (Salmo X. segundo os Hebreos.), 1", original.reference)
        assertEquals("Pe. Figueiredo (original)", original.edition)
        assertTrue(original.citation.startsWith("1 (f) Porque te apartaste tu, Senhor"))
        val latin = share("vulgata")
        assertEquals("Liber Psalmorum 9, 22", latin.reference)
        assertTrue(latin.citation.startsWith("22 Ut quid, Domine"))
        assertEquals("${url}?compare=figueiredo-original%2Cvulgata%2Cdouay-rheims&v=22", original.link)
        assertEquals(original.link, latin.link)
        assertEquals(original.link, share("figueiredo").link)
        assertEquals(link, catalog.readingLink(original.link))
    }

    @Test
    fun comparisonLinksRequireTheSamePassageAndASelectedEdition() {
        val primary = Location("figueiredo", "salmos", 118)
        val edition = catalog.single { it.id == "figueiredo-original" }
        val location = primary.copy(editionId = edition.id)
        val chapter = load(location)
        val ids = listOf(edition.id)
        val link = "https://bibliatraduzida.com/figueiredo/salmos/118/?compare=figueiredo-original"
        assertEquals(link, chapter.toSharedPassage(edition, location, null, primary, ids)?.link)
        assertEquals(link, chapter.toSharedPassage(edition, location, chapter.fullVerseRange(0), primary, ids)?.link)
        assertNull(chapter.toSharedPassage(edition, location, null, primary, listOf("vulgata")))
        assertNull(chapter.toSharedPassage(edition, location, null, primary.copy(number = 119), ids))
        assertNull(chapter.toSharedPassage(edition, location, null, primary.copy(bookId = "genesis"), ids))
    }

    @Test
    fun sharingTheChapterKeepsAllStanzasAndItsUnnumberedEpigraph() {
        val location = Location("figueiredo-original", "salmos", 118)
        val chapter = load(location)
        val complete = requireNotNull(chapter.share(location))
        assertTrue(complete.wholeChapter)
        assertEquals("Livro dos Salmos 118", complete.reference)
        assertEquals("https://bibliatraduzida.com/figueiredo-original/salmos/118/", complete.link)
        assertEquals(177, complete.parts.size)
        assertEquals(22, complete.parts.count { it.heading.text.isNotEmpty() })
        assertEquals("", complete.parts.first().number)
        assertEquals(chapter.verses[1].heading, complete.parts[1].heading)
        assertTrue(complete.text.startsWith("(a) Alleluia.\n(b) ALEPH.\n1 "))
        assertTrue(complete.text.endsWith("176 " + chapter.verses.last().text.text))
    }

    @Test
    fun endOfOneVerseAndGeneratedCallsDoNotShiftTheReference() {
        val location = Location("douay-rheims", "genesis", 2)
        val chapter = load(location)
        val ninth = chapter.verses[8].text
        val start = ninth.calls.first { it.synthetic }.start
        val tenth = chapter.verses[9].text.text
        val selected = requireNotNull(chapter.share(location, PassageRange(8, start, 9, 7)))
        assertEquals(tenth.take(7), selected.text)
        assertEquals("Genesis 2, 10", selected.reference)
        assertTrue(selected.link.endsWith("?v=10"))
    }
}

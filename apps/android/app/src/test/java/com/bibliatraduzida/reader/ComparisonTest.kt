package com.bibliatraduzida.reader

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ComparisonTest {
    private val assets = File(requireNotNull(System.getProperty("reader.assets")))
    private val editions = parseNavigation(File(assets, "navegacao.json").readText())

    private fun compare(book: String, chapter: Int) = Comparison(
        editions, editions.associate { it.id to parseChapter(File(assets, Location(it.id, book, chapter).path).readText()) },
    )

    @Test
    fun repeatedNumbersUseOccurrencesAndMissingChaptersAreDistinctFromGaps() {
        val first = parseChapter(
            """{"num":1,"versiculos":[{"n":1,"texto":"A"},{"n":1,"texto":"B"},{"n":3,"texto":"C"}]}""",
        )
        val second = parseChapter(
            """{"num":1,"versiculos":[{"n":1,"texto":"D"},{"n":2,"texto":"E"},{"n":3,"texto":"F"}]}""",
        )
        val grid = Comparison(editions.take(3), mapOf("figueiredo" to first, "figueiredo-original" to second))
        assertEquals(listOf("figueiredo", "figueiredo-original", "vulgata"), grid.editions.map { it.id })
        assertNull(grid.chapters["vulgata"])
        assertEquals(
            listOf(VerseAnchor(1, 1), VerseAnchor(1, 2), VerseAnchor(2, 1), VerseAnchor(3, 1)),
            grid.rows.map { it.anchor },
        )
        assertEquals(mapOf("figueiredo" to first.verses[1]), grid.rows[1].verses)
        assertEquals(mapOf("figueiredo-original" to second.verses[1]), grid.rows[2].verses)
        assertSame(second.verses.last(), grid.rows.last().verses["figueiredo-original"])
    }

    @Test
    fun alignmentUsesLogicalNumbersAcrossSectionsAndPrintedVariations() {
        val second = compare("salmos", 9).rows.single { it.anchor == VerseAnchor(22, 1) }.verses
        assertEquals("1", second.getValue("figueiredo").printedNumber)
        assertEquals("Salmo 10", second.getValue("figueiredo").section)
        assertEquals("22", second.getValue("vulgata").printedNumber)
        val repeated = compare("genesis", 13).rows.single { it.anchor == VerseAnchor(5, 1) }.verses
        assertEquals("4", repeated.getValue("figueiredo-original").printedNumber)
        assertEquals("5", repeated.getValue("douay-rheims").printedNumber)
        val gap = compare("deuteronomio", 21).rows
        assertEquals(3, gap[19].verses.size)
        assertNull(gap[19].verses["figueiredo-original"])
        assertEquals(21, gap[20].verses.getValue("figueiredo-original").number)
    }

    @Test
    fun largePsalmRetainsEveryCellAndBiographiesStayOutsideTheRows() {
        val psalm = compare("salmos", 118)
        assertEquals((0..176).toList(), psalm.rows.map { it.anchor.number })
        assertEquals(706, psalm.rows.sumOf { it.verses.size })
        assertEquals(setOf("figueiredo", "figueiredo-original"), psalm.rows.first().verses.keys)
        for ((id, chapter) in psalm.chapters) {
            assertEquals(chapter.verses, psalm.rows.mapNotNull { it.verses[id] })
        }
        val matthew = compare("mateus", 1)
        assertEquals(25, matthew.rows.size)
        assertEquals(2, matthew.chapters.getValue("figueiredo").bios.size)
        assertTrue(matthew.chapters.getValue("vulgata").bios.isEmpty())
    }

    @Test
    fun restoredSelectionFollowsTheSameRulesAsSwitchingThePrimaryEdition() {
        val requested = listOf("douay-rheims", "vulgata", "douay-rheims", "x", "figueiredo")
        val expected = listOf("figueiredo", "douay-rheims")
        assertEquals(expected, editions.comparisonIds("vulgata", requested))
        val position = ReadingPosition(Location("vulgata", "salmos", 118), 101, 64, -23f,
            VerseAnchor(100, 1), compared = requested)
        assertEquals(position.copy(compared = expected), ReadingPosition.decode(position.encode(), editions))
    }
}

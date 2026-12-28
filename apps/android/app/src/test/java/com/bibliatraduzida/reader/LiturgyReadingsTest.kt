package com.bibliatraduzida.reader

import java.io.File
import java.io.IOException
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LiturgyReadingsTest {
    private val assets = File(requireNotNull(System.getProperty("reader.assets")))
    private val liturgy = File(requireNotNull(System.getProperty("liturgy.assets")))
    private val calendar = LiturgyCalendar { liturgy.resolve(it).inputStream() }
    private fun blocks(date: String) = calendar.day(date).forms.getValue("dia")
    private fun load(book: String, chapter: Int) = assets.resolve("edicoes/figueiredo/$book/$chapter.json").readText()

    @Test fun everyBundledReadingHasItsChaptersAndOnlyPendingReferencesOmitTheText() {
        val blocks = mutableListOf<JSONObject>()
        for (file in liturgy.resolve("liturgia/leituras").listFiles().orEmpty()) {
            file.forEachLine { line ->
                val forms = JSONObject(line)
                for (id in forms.keys()) {
                    val entries = forms.getJSONArray(id)
                    for (i in 0 until entries.length()) blocks.add(entries.getJSONObject(i))
                }
            }
        }
        val readings = liturgyReadings(blocks, ::load)
        assertEquals(5, readings.filter { it.lines.isEmpty() }.map { it.reference }.distinct().size)
        for ((index, reading) in readings.withIndex()) {
            assertTrue(reading.reference, reading.chapters.isNotEmpty())
            val pending = blocks[index].getString("estado") == "pendente"
            assertEquals(reading.reference, pending, reading.lines.isEmpty())
            assertTrue(reading.reference, reading.lines.all { !it.verse?.text?.text.isNullOrBlank() })
        }
    }

    @Test fun holyFamilyKeepsJumpsBoundariesStanzasAndSelectedFootnotes() {
        val readings = liturgyReadings(blocks("2026-12-27"), ::load)
        assertEquals(4, readings.size)
        val first = readings.first()
        assertEquals(mapOf(3 to 3), first.chapters)
        assertEquals(listOf(3, 4, 5, 6, 7, 14, 15, 16, 17), first.lines.map { it.number })
        assertEquals(14, first.lines.single { it.jump }.number)
        assertTrue(first.lines.last().verse!!.text.text.endsWith("te será edificada a tua casa,"))
        val psalm = readings[1]
        assertEquals("Sl 127,1-2.3.4-5", psalm.reference)
        assertEquals("(R. cf. 1)", psalm.refrain)
        assertEquals(listOf(1, 3, 4), psalm.lines.filter { it.stanza }.map { it.number })
        assertTrue(psalm.lines.first().verse!!.text.text.startsWith("Bem-aventurados"))
        assertTrue(psalm.lines.first().verse!!.text.calls.isEmpty())
        val line = psalm.lines[2]
        assertEquals(listOf("(2) NO RETIRO DE TUA CASA", "(3) COMO REBENTOS"),
            line.verse!!.text.calls.map { line.notes.getValue(it.key).label.text })
    }

    @Test fun changedTextInvalidatesOnlyThatExcerpt() {
        val first = blocks("2026-12-27").first()
        val reading = liturgyReadings(listOf(first)) { book, chapter ->
            load(book, chapter).replace("te será edificada", "te será  edificada")
        }.single()
        assertTrue(reading.lines.dropLast(1).all { it.verse != null })
        assertNull(reading.lines.last().verse)
        assertFalse(reading.lines.last().accessError)
    }

    @Test fun cutsKeepOriginalLegacyNoteNumbersOnlyOnLastPart() {
        val first = JSONObject(blocks("2026-01-16").first().toString())
        val parts = first.getJSONArray("versiculos")
        val last = parts.getJSONObject(parts.length() - 1)
        // Duas partes da mesma linha de 1Sm 8,22a, sem perder a nota [2].
        val end = last.getInt("fim")
        parts.put(JSONObject(last.toString()).put("inicio", 1))
        last.put("fim", 1)
        val (a, b) = liturgyReadings(listOf(first), ::load).single().lines.takeLast(2)
        assertTrue(a.verse!!.text.calls.isEmpty())
        val text = b.verse!!.text
        assertEquals(end - 1 + 3, text.text.length)
        assertTrue(text.text.endsWith("[2]"))
        assertEquals("E O SENHOR DISSE", b.notes.getValue(text.calls.single().key).label.text)
    }

    @Test fun missingChapterLoadsOnlyOnceAndPreservesTheRestOfTheReading() {
        val gospel = blocks("2026-04-03").last()
        val loads = mutableListOf<Int>()
        val readings = liturgyReadings(listOf(gospel, gospel)) { book, chapter ->
            loads.add(chapter)
            if (chapter == 18) throw IOException()
            load(book, chapter)
        }
        assertEquals(listOf(18, 19), loads)
        for (reading in readings) {
            assertEquals(mapOf(18 to 1, 19 to 1), reading.chapters)
            assertEquals(listOf(18, 19), reading.lines.filter { it.newChapter }.map { it.chapter })
            assertTrue(reading.lines.first().accessError)
            assertTrue(reading.lines.last().verse != null)
        }
    }

    @Test fun pendingEstherHasAContextLinkButNoExcerpt() {
        val first = blocks("2050-03-03").first()
        val reading = liturgyReadings(listOf(first)) { _, _ -> error("Acesso indevido") }.single()
        assertEquals("ester", reading.book)
        assertEquals(mapOf(14 to null), reading.chapters)
        assertTrue(reading.lines.isEmpty())
        assertEquals("Correspondência em revisão", reading.notices.first())
        assertTrue(reading.notices.any { "14,1-3" in it })
    }

    @Test fun logicalAnchorInBisDoesNotIncludeTheHeading() {
        val block = JSONObject(
            """{"tipo":"Salmo","livro":"salmos","referencia":"Sl 9","versiculos":[{"capitulo":9,"versiculo":22}]}""",
        )
        val reading = liturgyReadings(listOf(block), ::load).single()
        assertEquals(mapOf(9 to 22), reading.chapters)
        val verse = reading.lines.single().verse!!
        assertEquals(22, verse.number)
        assertEquals("1", verse.printedNumber)
        assertTrue(verse.heading.text.isEmpty())
    }
}

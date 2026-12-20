package com.bibliatraduzida.reader

import java.io.File
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ChapterTest {
    private val genesis = File(requireNotNull(System.getProperty("chapter.file")))
    private val editions = requireNotNull(genesis.parentFile?.parentFile?.parentFile)
    private fun read(path: String) = parseChapter(File(editions, "$path.json").readText())

    @Test
    fun allCatalogChaptersRetainEveryVerseAndReachEveryNote() {
        val catalog = JSONArray(File(editions, "index.json").readText())
        var count = 0
        var verses = 0
        for (i in 0 until catalog.length()) {
            val books = catalog.getJSONObject(i).getJSONArray("livros")
            for (j in 0 until books.length()) {
                val index = File(editions.parentFile, books.getString(j))
                val chapters = JSONObject(index.readText()).getJSONArray("capitulos")
                for (k in 0 until chapters.length()) {
                    val n = chapters.getInt(k)
                    val file = File(index.parentFile, "$n.json")
                    val chapter = try {
                        parseChapter(file.readText())
                    } catch (e: Exception) {
                        throw AssertionError("Falha ao abrir $file", e)
                    }
                    assertEquals(file.path, n, chapter.number)
                    val parts = listOf(chapter.titleNote, chapter.summary) + chapter.bios +
                        chapter.verses.flatMap { listOf(it.heading, it.text, it.margin) }
                    val calls = parts.flatMap { it.calls }
                    assertEquals(file.path, chapter.notes.keys, calls.map { it.key }.toSet())
                    assertTrue(file.path, chapter.verses.all { it.text.text.isNotEmpty() })
                    count++
                    verses += chapter.verses.size
                }
            }
        }
        assertEquals(4, catalog.length())
        assertEquals(5336, count)
        assertEquals(143351, verses) // Inclui as epígrafes, não as estrofes e biografias.
    }

    @Test
    fun genesisPreservesEveryVerseAndNoteFromTheBundledSource() {
        val json = genesis.readText()
        val source = JSONObject(json)
        val chapter = parseChapter(json)

        assertEquals(1, chapter.number)
        assertEquals(source.getString("sumario"), chapter.summary.text)
        assertEquals((1..31).toList(), chapter.verses.map { it.number })
        assertEquals(9, chapter.notes.size)
        assertEquals(
            listOf(1, 3, 5, 6, 11, 12, 16, 20, 24),
            chapter.verses.filter { it.text.calls.isNotEmpty() }.map { it.number },
        )
        val verses = source.getJSONArray("versiculos")
        chapter.verses.forEachIndexed { index, verse ->
            val rich = verse.text
            val restored = rich.calls.asReversed().fold(rich.text) { text, call ->
                val sign = text.substring(call.start, call.end)
                text.replaceRange(call.start, call.end, """<sup data-nota="${call.key}">$sign</sup>""")
            }
            assertEquals(verses.getJSONObject(index).getString("texto"), restored)
        }

        val calls = chapter.verses.flatMap { it.text.calls }
        assertEquals((1..9).map { "fn1_$it" }, calls.map { it.key })
        for (call in calls) {
            val entry = source.getJSONObject("notas").getJSONObject(call.key)
            val note = chapter.notes.getValue(call.key)
            assertEquals(entry.getString("rotulo"), note.label.text)
            assertEquals(entry.getString("texto").replace("<br>", "\n"), note.text.text)
        }
    }

    @Test
    fun preservesInlineCallsAndNestedEmphasisIndependentlyFromNoteLabels() {
        val chapter = parseChapter(
            """
            {
              "num": 2,
              "versiculos": [{
                "n": 7,
                "texto": "<sup data-nota=\"a\"><em>(x)</em></sup> <strong>céu</strong><br>e <sup data-nota=\"b\">(y)</sup> terra"
              }],
              "notas": {
                "a": {"rotulo":"(1)", "texto":"<i>um</i>"},
                "b": {"rotulo":"<b>(2)</b>", "texto":"dois"}
              }
            }
            """.trimIndent(),
        )
        val verse = chapter.verses.single()
        assertEquals(7, verse.number)
        assertEquals("(x) céu\ne (y) terra", verse.text.text)
        assertEquals(listOf(NoteCall("a", 0, 3), NoteCall("b", 10, 13)), verse.text.calls)
        assertEquals(listOf(0..2), verse.text.italics)
        assertEquals(listOf(4..6), verse.text.bold)
        assertEquals(RichText("um", italics = listOf(0..1)), chapter.notes.getValue("a").text)
        assertEquals(RichText("(2)", bold = listOf(0..2)), chapter.notes.getValue("b").label)
    }

    @Test
    fun repeatedVerseNumbersHaveSeparateOccurrences() {
        val chapter = parseChapter(
            """{"num":1,"versiculos":[{"n":1,"texto":"a"},{"n":1,"texto":"b"},{"n":3,"texto":"c"}]}""",
        )
        assertEquals(listOf(1 to 1, 1 to 2, 3 to 1), chapter.verses.map { it.number to it.occurrence })
    }

    @Test
    fun printedNumbersAndHeadingsDoNotChangeLogicalPositions() {
        val psalm = read("figueiredo/salmos/9").verses
        val second = psalm.single { it.number == 22 }
        assertEquals("1", second.printedNumber)
        assertTrue(psalm.filter { it.number < 22 }.all { it.section.isEmpty() })
        assertTrue(psalm.filter { it.number >= 22 }.all { it.section == "Salmo 10" })
        assertEquals("Salmo 10\nSegundo os hebreus(1)", second.heading.text)
        assertEquals("fn9_22", second.heading.calls.single().key)
        val original = read("figueiredo-original/salmos/118")
        assertEquals("", original.verses.first().printedNumber)
        assertEquals("(b) ALEPH.", original.verses[1].heading.text)
        assertEquals("fn118_b", original.verses[1].heading.calls.single().key)
        val repeated = read("figueiredo-original/genesis/13").verses.single { it.number == 5 }
        assertEquals("4", repeated.printedNumber)
        val grouped = read("figueiredo-original/eclesiastico/29").verses.single { it.number == 16 }
        assertEquals("16 17 18", grouped.printedNumber)
    }

    @Test
    fun notesReachTitlesSummariesMarginsAndEditorialPassages() {
        val title = read("figueiredo-original/jeremias/52").titleNote
        assertEquals("(a)", title.text)
        assertEquals(listOf(0..2), title.italics)
        assertEquals("fn52_a", title.calls.single().key)
        assertEquals("fn4_1", read("figueiredo/levitico/4").summary.calls.single().key)
        val first = read("figueiredo-original/1-samuel/13").verses.first()
        assertEquals(listOf("fn13_1", "fn13_1_2"), first.text.calls.map { it.key })
        assertEquals("Anno do M. 2911. antes de J. C. 1093.", first.margin.text)
        val romans = read("figueiredo-original/romanos/6")
        assertTrue(romans.summary.calls.any { it.key == "ed6sum" && it.correction })
        assertEquals(List(3) { "ed6_1" }, romans.verses.first().text.calls.map { it.key })
    }

    @Test
    fun legacyListsAreNumberedInOrderWithoutDuplicatingInlineCalls() {
        val second = read("douay-rheims/genesis/2").verses.single { it.number == 9 }.text
        assertTrue(second.text.endsWith("[2][3]"))
        assertEquals(listOf("fn2_6", "fn2_7"), second.calls.map { it.key })
        assertEquals(listOf("[2]", "[3]"), second.superscript.map { second.text.substring(it) })
        assertTrue(second.calls.all { it.synthetic })
        val chapter = parseChapter(
            """
            {
              "num":1,
              "versiculos":[{"n":1,"texto":"<sup data-nota=\"x\">(a)</sup> texto","notas":"x, y"}],
              "notas":{"x":{"rotulo":"x","texto":"A"},"y":{"rotulo":"y","texto":"B"}}
            }
            """.trimIndent(),
        )
        assertEquals("(a) texto[2]", chapter.verses.single().text.text)
        assertEquals(listOf(false, true), chapter.verses.single().text.calls.map { it.synthetic })
    }

    @Test
    fun preservesLiteralVoicesEmphasisEntitiesBiosAndImageDescriptions() {
        assertTrue(read("vulgata/cantico-dos-canticos/1").verses.first().text.text.startsWith("<Sponsa>"))
        assertTrue("<Aleph>" in read("vulgata/salmos/118").verses.first().text.text)
        val prophecy = read("figueiredo/marcos/1").verses.single { it.number == 3 }.text
        assertEquals(prophecy.text.indices, prophecy.italics.single())
        val measurement = read("figueiredo/exodo/27").notes.getValue("fn27_1").text
        assertEquals("m", measurement.text.substring(measurement.superscript.single()))
        assertEquals(2, read("figueiredo/mateus/1").bios.size)
        val diagrams = read("figueiredo/lucas/3").notes.getValue("fn3_5").text.text
        assertTrue("Primeiro esquema" in diagrams && "Segundo esquema" in diagrams)
    }

    @Test
    fun rejectsEmptyChapterMissingNoteAndBrokenMarkup() {
        assertThrows(IllegalArgumentException::class.java) {
            parseChapter("""{"num":1,"versiculos":[]}""")
        }
        val invalid = listOf("""<sup data-nota="x">(1)</sup>""", "<em>x</b>", "<i>x", "<iframe>")
        for (text in invalid) {
            assertThrows(IllegalArgumentException::class.java) {
                parseChapter("""{"num":1,"versiculos":[{"n":1,"texto":${JSONObject.quote(text)}}]}""")
            }
        }
    }
}

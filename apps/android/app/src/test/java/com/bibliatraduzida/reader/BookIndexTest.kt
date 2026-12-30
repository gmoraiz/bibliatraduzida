package com.bibliatraduzida.reader

import java.io.File
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BookIndexTest {
    private val assets = File(requireNotNull(System.getProperty("reader.assets")))
    private val genesis = File(requireNotNull(System.getProperty("chapter.file")))
    private val editions = requireNotNull(genesis.parentFile?.parentFile?.parentFile)

    private fun read(path: String) = parseBookIndex(
        File(editions, "$path/index.json").readText(),
        File(assets, "sumarios/$path.json").readText(),
    )

    @Test
    fun generatedIndexesPreserveEveryChapterAndOnlyTheNotesUsedByHeadings() {
        val catalog = parseNavigation(File(assets, "navegacao.json").readText())
        assertEquals(4, catalog.size)
        var count = 0
        for (edition in catalog) {
            assertEquals(46, edition.books.count { it.testament == "Antigo Testamento" })
            assertEquals(27, edition.books.count { it.testament == "Novo Testamento" })
            assertEquals("1 João", edition.book("1-joao").indexTitle)
            assertEquals(catalog.first().books.map { it.indexTitle }, edition.books.map { it.indexTitle })
            for (book in edition.books) {
                val path = "${edition.id}/${book.id}"
                val index = read(path)
                assertEquals(path, book.chapters, index.entries.map { it.number })
                assertEquals(path, book.hasIntroduction, index.introduction.isNotEmpty())
                val compact = File(assets, "sumarios/$path.json").readText()
                assertFalse(path, "\"versiculos\"" in compact)
                for (entry in index.entries) {
                    val file = File(editions, "$path/${entry.number}.json")
                    val source = JSONObject(file.readText())
                    val chapter = ChapterParser(source).indexEntry(entry.number)
                    val calls = listOf(chapter.summary, chapter.sectionTitle, chapter.sectionSummary)
                        .flatMap { it.calls }.map { it.key }.toSet()
                    val expected = chapter.copy(notes = chapter.notes.filterKeys { it in calls })
                    assertEquals(file.path, expected, entry)
                    count++
                }
            }
        }
        assertEquals(5336, count)
    }

    @Test
    fun introductionTextLinksAndAnchorsSurviveAcrossTheWholeCatalog() {
        val tags = Regex("<[^>]+>")
        val links = Regex("""href="([^"]+)"""")
        for (edition in parseNavigation(File(assets, "navegacao.json").readText())) {
            for (book in edition.books) {
                val path = "${edition.id}/${book.id}"
                val html = JSONObject(File(editions, "$path/index.json").readText()).optString("introducao")
                val blocks = read(path).introduction
                val visible = html.replace("\n", "").replace("\r", "").replace("<br>", "\n")
                    .replace(tags, "").replace("&amp;", "&").replace("&nbsp;", "\u00a0")
                assertEquals(path, visible, blocks.joinToString("") { it.text.text })
                val hrefs = blocks.flatMap { it.text.calls }.map { it.key }
                assertEquals(path, links.findAll(html).map {
                    val href = it.groupValues[1]
                    if (href.substringBefore("#").endsWith(".pdf")) href.replaceFirst("/edicoes/", "/pdfs/") else href
                }.toList(), hrefs)
                for (href in hrefs.filter { it.startsWith("#") }) {
                    assertEquals(path, 1, blocks.count { it.id == href.drop(1) && it.footnote })
                }
            }
        }
        val genesis = read("figueiredo/genesis").introduction
        assertTrue(genesis.first().heading)
        assertTrue(genesis[1].text.italics.isNotEmpty())
        val joel = read("figueiredo-original/joel").introduction.flatMap { it.text.calls }
        assertTrue(joel.single { it.key.endsWith("prefacao.png") }.correction)
        assertTrue(joel.any { it.key.startsWith("/pdfs/") && it.key.endsWith("introducao.pdf#page=1") })
        val psalms = read("figueiredo-original/salmos").introduction
        assertTrue(psalms.first().heading)
        assertTrue(psalms.first().text.bold.isNotEmpty())
        assertThrows(IllegalArgumentException::class.java) {
            parseBookIndex("""{"capitulos":[1],"introducao":"<p>Início</p>fim"}""", "{}")
        }
    }

    @Test
    fun psalmsKeepTheirSectionsAndNotesAndGapsStayEmpty() {
        val psalms = read("figueiredo/salmos")
        assertTrue(psalms.hasSummaries)
        assertTrue(psalms.entries.first().caps)
        val ninth = psalms.entries.single { it.number == 9 }
        assertEquals("Salmo 10", ninth.sectionTitle.text)
        assertEquals(listOf(0..7), ninth.sectionTitle.bold)
        assertEquals("Segundo os hebreus(1)", ninth.sectionSummary.text)
        assertEquals("fn9_22", ninth.sectionSummary.calls.single().key)
        assertTrue("fn9_22" in ninth.notes)
        val old = read("figueiredo-original/salmos").entries.single { it.number == 9 }
        assertEquals(old.sectionTitle.text.indices, old.sectionTitle.italics.single())
        assertEquals(old.summary.text.indices, old.summary.italics.single())
        assertEquals(IndexEntry(21), read("vulgata/genesis").entries.single { it.number == 21 })
        val corrected = read("figueiredo-original/romanos").entries.single { it.number == 6 }
        assertTrue(corrected.summary.calls.any { it.key == "ed6sum" && it.correction })
        val chapter = parseChapter(File(editions, "figueiredo-original/romanos/6.json").readText())
        assertEquals(chapter.summary, corrected.summary)
        assertEquals(10, corrected.summary.calls.size)
        for ((i, call) in corrected.summary.calls.withIndex()) {
            val note = requireNotNull(corrected.notes.resolveNote(call.target))
            assertEquals(i, note.initialCorrection)
            assertEquals(corrected.summary.text.substring(call.start, call.end), note.corrections[i].marker)
            assertEquals(chapter.notes.resolveNote(call.target), note)
        }
        val leviticus = read("figueiredo/levitico").entries.single { it.number == 4 }
        assertEquals("fn4_1", leviticus.summary.calls.single().key)
        assertEquals("(1)", leviticus.summary.text.substring(leviticus.summary.superscript.single()))
    }

    @Test
    fun sparseNumbersAndInlineCallsKeepTheirOwnOrderAndLabels() {
        val book = """{"capitulos":[2,7,5]}"""
        assertFalse(parseBookIndex(book, "{}").hasSummaries)
        val index = parseBookIndex(book, """
            {"7":{"sumario":"<em>Texto <sup data-nota=\"a\">(b)</sup> final.</em>","sumarioNota":"a",
                  "notas":{"a":{"rotulo":"(a)","texto":"Rodapé"}}}}
        """)
        assertEquals(listOf(2, 7, 5), index.entries.map { it.number })
        val entry = index.entries[1]
        assertEquals("Texto (b) final.", entry.summary.text)
        assertEquals(NoteCall("a", 6, 9), entry.summary.calls.single())
        assertEquals("(a)", entry.notes.getValue("a").label.text)
    }
}

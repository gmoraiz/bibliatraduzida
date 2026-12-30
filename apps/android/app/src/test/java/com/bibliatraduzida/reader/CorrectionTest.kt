package com.bibliatraduzida.reader

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CorrectionTest {
    private val genesis = File(requireNotNull(System.getProperty("chapter.file")))
    private val editions = requireNotNull(genesis.parentFile?.parentFile?.parentFile)
    private fun read(path: String) = parseChapter(File(editions, "$path.json").readText())

    @Test
    fun eachDirectMarkerOpensItsOwnDescriptionEvenWhenThePhotoIsShared() {
        val chapter = read("figueiredo-original/romanos/6")
        val text = chapter.verses.first().text
        assertEquals(3, text.calls.map { it.target }.distinct().size)
        assertFalse("[ed.]" in text.text)
        for ((index, call) in text.calls.withIndex()) {
            val note = requireNotNull(chapter.notes.resolveNote(call.target))
            assertEquals(index, note.initialCorrection)
            assertTrue(note.text.calls.isEmpty())
            val detail = note.corrections[index]
            assertEquals(text.text.substring(call.start, call.end), detail.marker)
            assertTrue(detail.suggestion in detail.description)
            assertTrue("Rm 6:1" in detail.location)
            assertTrue(detail.sourceTitle.isNotEmpty() && detail.sourceUrl.startsWith("https://archive.org/"))
            assertEquals("https://bibliatraduzida.com/edicoes/figueiredo-original/romanos/6-versiculo-1.png", detail.image)
            assertTrue(detail.pdf.contains("/pdfs/") && detail.pdf.endsWith("6.pdf#page=1"))
        }
        assertNull(chapter.notes.resolveNote("ed6_1:3"))
        assertNull(chapter.notes.resolveNote("ed6_1:-1"))
        assertNull(chapter.notes.resolveNote("ed6_1:"))
        assertNull(chapter.notes.resolveNote("ausente"))
    }

    @Test
    fun correctionsCanBeNestedInTheLabelOrBodyAndAlsoReachedFromTheMargin() {
        val corinthians = read("figueiredo-original/1-corintios/11")
        val label = corinthians.notes.getValue("fn11_m").label
        assertEquals("0", label.calls.single().target)
        assertEquals("[e]", label.text.substring(label.calls.single().start, label.calls.single().end))
        assertEquals(label.text.indices, label.italics.single())

        val romans = read("figueiredo-original/romanos/6")
        val note = requireNotNull(romans.notes.resolveNote("fn6_f"))
        assertNull(note.initialCorrection)
        assertEquals("0", note.text.calls.single().target)
        assertEquals("[o]", note.corrections.single().marker)
        assertTrue(note.corrections.single().sourceUrl.endsWith("/pdfs/figueiredo-original/romanos/6.pdf#page=6"))

        val chronicles = read("figueiredo-original/1-cronicas/27")
        val verse = chronicles.verses.single { it.number == 24 }
        val direct = requireNotNull(chronicles.notes.resolveNote(verse.margin.calls.single().target))
        val nested = requireNotNull(chronicles.notes.resolveNote(verse.text.calls.single().target))
        assertEquals(0, direct.initialCorrection)
        assertEquals("[7]", direct.corrections.single().marker)
        assertNull(nested.initialCorrection)
        assertEquals("0", nested.text.calls.single().target)
        assertEquals(direct.corrections, nested.corrections)
    }

    @Test
    fun identicalBracketsReferToDistinctOccurrences() {
        val chapter = read("figueiredo/1-macabeus/6")
        val verse = chapter.verses.single { it.number == 62 }
        val occurrences = verse.text.calls.map { call ->
            val note = requireNotNull(chapter.notes.resolveNote(call.target))
            note.corrections[requireNotNull(note.initialCorrection)]
        }
        assertEquals(listOf("u", "u", "r"), occurrences.map { it.suggestion })
        assertTrue("quebro[u]" in occurrences[0].description)
        assertTrue("mando[u]" in occurrences[1].description)
    }

    @Test
    fun legacyEditorialCallRemainsWhenOnePhotographHasNoMarker() {
        fun chapter(margin: String) = parseChapter(
            """
            {
              "num":1,
              "versiculos":[{"n":1,"texto":"[x]<sup data-nota=\"ed\">[ed.]</sup> <sup data-nota=\"a\">(a)</sup>",
                              "margem":"$margin"}],
              "notas":{
                "ed":{"rotulo":"Nota","texto":"Contexto","correcoes":[{"sugestao":"x"},{"sugestao":"x"}]},
                "a":{"rotulo":"(a)","texto":"[trecho apagado]","correcoes":[{"descricao":"Lacuna"}]}
              }
            }
            """.trimIndent(),
        )
        val incomplete = chapter("")
        assertEquals("[x][ed.] (a)", incomplete.verses.single().text.text)
        val note = requireNotNull(incomplete.notes.resolveNote("ed"))
        assertEquals("Contexto [x] [x]", note.text.text)
        assertEquals(listOf("0", "1"), note.text.calls.map { it.target })
        val full = chapter("[x]")
        val verse = full.verses.single()
        assertEquals("[x] (a)", verse.text.text)
        assertEquals(0, verse.text.calls.first().correctionIndex)
        assertEquals(1, verse.margin.calls.single().correctionIndex)
        val erased = requireNotNull(full.notes.resolveNote(verse.text.calls.last().target))
        assertEquals("[trecho apagado]", erased.corrections.single().marker)
        assertEquals("0", erased.text.calls.single().target)
        assertEquals("", erased.corrections.single().sourceUrl)
    }
}

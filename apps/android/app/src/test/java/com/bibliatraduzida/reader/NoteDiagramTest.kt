package com.bibliatraduzida.reader

import java.io.File
import org.json.JSONObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteDiagramTest {
    @Test
    fun onlyCanonicalDiagramsAreBundledAndTheirDescriptionsStayInOrder() {
        val assets = File(requireNotNull(System.getProperty("reader.assets")))
        val genesis = File(requireNotNull(System.getProperty("chapter.file")))
        val repository = requireNotNull(genesis.parentFile?.parentFile?.parentFile?.parentFile)
        val paths = listOf(312, 313).map { "edicoes/figueiredo/lucas/3-nota-5-p$it.png" }
        val media = File(assets, "edicoes").walkTopDown()
            .filter { it.isFile && it.extension != "json" }.map { it.relativeTo(assets).invariantSeparatorsPath }
        assertEquals(paths, media.sorted().toList())
        for (path in paths) assertArrayEquals(File(repository, path).readBytes(), File(assets, path).readBytes())

        val chapter = parseChapter(File(assets, "edicoes/figueiredo/lucas/3.json").readText())
        val key = chapter.verses.single { it.number == 23 }.text.calls.single().key
        val note = chapter.notes.getValue(key)
        assertEquals(paths, note.diagrams.map { it.asset })
        val descriptions = note.diagrams.map { note.text.text.substring(it.start, it.end) }
        assertTrue(descriptions.first().startsWith("Primeiro esquema"))
        assertTrue(descriptions.last().startsWith("Segundo esquema"))
        assertTrue(note.text.text.endsWith(descriptions.joinToString("\n")))
        assertEquals("DE JOSÉ", note.text.text.substring(note.text.bold.single()))
    }

    @Test
    fun imageSpansPreserveSurroundingStylesAndIgnoreExternalImages() {
        val data = JSONObject().put("rotulo", "(1)").put("texto",
            """<b>Antes</b><img src="/edicoes/figueiredo/lucas/3-nota-5-p312.png" alt="Imagem"><em>Depois</em>""" +
                """<img src="https://example.org/foto.png" alt="Descrição">""")
        val note = parseNote(data)
        val diagram = note.diagrams.single()
        val body = note.text
        assertEquals(listOf(0..4), body.slice(0, diagram.start).bold)
        val remaining = body.slice(diagram.end, body.text.length)
        assertEquals("DepoisDescrição", remaining.text)
        assertEquals(listOf(0..5), remaining.italics)
    }
}

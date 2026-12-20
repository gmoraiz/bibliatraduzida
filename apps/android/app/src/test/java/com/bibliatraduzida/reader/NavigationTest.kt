package com.bibliatraduzida.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class NavigationTest {
    private val editions = parseNavigation(
        """
        [
          {"id":"figueiredo","edicao":"Pe. Figueiredo (1950)","idioma":"pt-BR","livros":[
            {"id":"genesis","titulo":"Gênesis","abreviacao":"Gn","tituloIndice":"Gên.",
             "grupo":"Pentateuco","testamento":"Antigo Testamento","capitulos":[2,5,4]},
            {"id":"cantico","titulo":"Cântico dos Cânticos","abreviacao":"Ct","tituloIndice":"Cântico",
             "grupo":"Sapienciais","testamento":"Antigo Testamento","capitulos":[1]},
            {"id":"1-corintios","titulo":"Primeira Carta aos Coríntios","abreviacao":"1 Cor",
             "grupo":"Epístolas","testamento":"Novo Testamento","capitulos":[3,7]}
          ]},
          {"id":"vulgata","edicao":"Vulgata Clementina","idioma":"la","livros":[
            {"id":"genesis","titulo":"Genesis","abreviacao":"Gen",
             "grupo":"Pentateuchus","testamento":"Vetus Testamentum","capitulos":[1]}
          ]}
        ]
        """.trimIndent(),
    )

    @Test
    fun catalogPreservesOrderMetadataAndCompactTitles() {
        assertEquals(listOf("figueiredo", "vulgata"), editions.map { it.id })
        val edition = editions.first()
        assertEquals("Pe. Figueiredo (1950)", edition.name)
        assertEquals("pt-BR", edition.language)
        assertEquals(
            Book("genesis", "Gênesis", "Gênesis", "Pentateuco", "Antigo Testamento", listOf(2, 5, 4)),
            edition.books.first(),
        )
        assertEquals(listOf("Gênesis", "Cântico", "1 Cor"), edition.books.map { it.shortTitle })
        assertEquals("Gen", editions.last().book("genesis").shortTitle)
    }

    @Test
    fun readingPositionRestoresTheOccurrenceAndBothScrollOffsets() {
        val saved = ReadingPosition(Location("figueiredo", "genesis", 5), 2, 137, -156.5f, VerseAnchor(2, 2))
        val position = requireNotNull(ReadingPosition.decode(saved.encode(), editions))
        assertEquals(saved, position)
        val chapter = parseChapter(
            """{"num":5,"versiculos":[{"n":1,"texto":"A"},{"n":2,"texto":"B"},{"n":2,"texto":"C"}]}""",
        )
        assertEquals(3, position.index(chapter))
        val title = saved.copy(verse = null, item = 0)
        assertEquals(title, ReadingPosition.decode(title.encode(), editions))
        assertEquals(0, title.index(chapter))
        assertEquals(4, title.copy(item = 900).index(chapter))
    }

    @Test
    fun invalidOrMissingPositionsFallBackToTheOpeningPassage() {
        assertNull(ReadingPosition.decode(null, editions))
        assertNull(ReadingPosition.decode("corrompido", editions))
        for (location in listOf(Location("x", "genesis", 2), Location("figueiredo", "x", 2), Location("figueiredo", "genesis", 9))) {
            val invalid = ReadingPosition(location, 1, 0, 0f, null)
            assertNull(ReadingPosition.decode(invalid.encode(), editions))
        }
    }

    @Test
    fun neighborsFollowIndexInBothDirectionsWithoutWrapping() {
        val edition = editions.first()
        val route = listOf(
            Location(edition.id, "genesis", 2),
            Location(edition.id, "genesis", 5),
            Location(edition.id, "genesis", 4),
            Location(edition.id, "cantico", 1),
            Location(edition.id, "1-corintios", 3),
            Location(edition.id, "1-corintios", 7),
        )
        for ((from, to) in route.zipWithNext()) {
            assertEquals(to, edition.neighbor(from, 1))
            assertEquals(from, edition.neighbor(to, -1))
        }
        assertNull(edition.neighbor(route.first(), -1))
        assertNull(edition.neighbor(route.last(), 1))
        assertThrows(IllegalArgumentException::class.java) { edition.neighbor(route.first(), 0) }
        assertEquals("edicoes/figueiredo/1-corintios/7.json", route.last().path)
    }

    @Test
    fun anchorsUseLogicalNumberAndOccurrenceWithTheTitleAtIndexZero() {
        val chapter = parseChapter(
            """
            {
              "num":9,
              "versiculos":[
                {"n":0,"tipo":"epigrafe","texto":"A"},
                {"n":2,"texto":"B"},
                {"n":2,"texto":"C"},
                {"n":5,"texto":"D"}
              ],
              "bis":{"titulo":"Segunda parte","versiculos":[{"n":1,"texto":"E"}]}
            }
            """.trimIndent(),
        )
        assertEquals(1, VerseAnchor(0, 1).listIndex(chapter))
        assertEquals(2, VerseAnchor(2, 1).listIndex(chapter))
        assertEquals(3, VerseAnchor(2, 2).listIndex(chapter))
        assertEquals(5, VerseAnchor(6, 1).listIndex(chapter))

        // Se faltar a ocorrência, usar a primeira. Se faltar o número, avançar até o próximo ou o fim.
        assertEquals(2, VerseAnchor(2, 3).listIndex(chapter))
        assertEquals(2, VerseAnchor(1, 1).listIndex(chapter))
        assertEquals(4, VerseAnchor(3, 1).listIndex(chapter))
        assertEquals(5, VerseAnchor(20, 1).listIndex(chapter))
    }
}

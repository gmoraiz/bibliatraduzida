package com.bibliatraduzida.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LiturgyCalendarTest {
    private val opened = mutableListOf<String>()
    private val calendar = LiturgyCalendar {
        opened += it
        File(System.getProperty("liturgy.assets"), it).inputStream()
    }

    private fun LiturgyDay.references(mass: String = "dia") =
        forms.getValue(mass).map { it.getString("referencia") }

    @Test
    fun startupOnlyReadsTheCalendarAndMatchesTheSelectedDay() {
        val title = calendar.title("2026-12-27")
        assertEquals("Sagrada Família de Jesus, Maria e José", title)
        assertTrue(opened.none { "/leituras/" in it })
        val family = calendar.day("2026-12-27")
        assertEquals(title, family.title)
        assertEquals("B", family.year)
        assertEquals(4, family.references().size)
        assertEquals("Lc 2,22-40", family.references().last())
        assertEquals(3, calendar.day("2022-12-30").references().size)
        assertEquals("Hb 2,14-18", calendar.day("2025-02-02").references()[2])
    }

    @Test
    fun datesRespectCalendarBoundsAndLeapYears() {
        assertEquals("Nm 6,22-27", calendar.day("1970-01-01").references().first())
        assertEquals("Mc 10,28-31", calendar.day("2028-02-29").references().last())
        assertEquals("Jo 1,1-18", calendar.day("9999-12-31").references().last())
        for (date in listOf("1969-12-31", "2100-02-29", "2026-2-12", "10000-01-01")) {
            assertThrows(IllegalArgumentException::class.java) { calendar.day(date) }
        }
    }

    @Test
    fun optionalMemorialAndLocalSolemnityHaveDifferentReadings() {
        val saturday = calendar.day("2026-06-13", "invalid")
        assertEquals("imaculado-coracao", saturday.celebration)
        assertEquals(listOf("imaculado-coracao", "santos.06-13", "dia"), saturday.options.map { it.id })
        assertEquals("Lc 2,41-51", saturday.references().last())
        assertEquals("Mt 5,33-37", calendar.day("2026-06-13", "dia").references().last())
        val memorial = calendar.day("2026-06-13", "santos.06-13")
        assertTrue(memorial.detail.startsWith("Memória facultativa"))
        assertEquals("Lc 10,1-9", memorial.references().last())
        val sunday = calendar.day("2027-06-13")
        assertEquals("11º Domingo do Tempo Comum", sunday.title)
        assertEquals("Mc 4,26-34", sunday.references().last())
        val local = calendar.day("2027-06-13", "santos.06-13")
        assertTrue(local.detail.startsWith("Para consulta"))
        assertTrue(local.source.orEmpty().contains("arquidioceseolindarecife.org"))
        assertEquals("1Cor 2,1-10a", local.references()[2])
    }

    @Test
    fun exceptionalTransferDoesNotRepeatInOtherYears() {
        assertTrue(calendar.day("2022-06-23").title.contains("São João Batista"))
        assertTrue(calendar.day("2022-06-24").options.any { it.detail.contains("padroeiro") })
        assertTrue(calendar.day("2033-06-25").notices.single().contains("Sagrado Coração"))
        assertTrue(calendar.day("2050-06-26").notices.single().contains("provisórias"))
    }

    @Test
    fun massChoicesFollowEachCelebrationAndKeepEasterVigilSectionsInOrder() {
        val peter = calendar.day("2026-06-28")
        assertEquals("At 12,1-11", peter.references().first())
        assertEquals("At 3,1-10", peter.references("vigilia").first())
        assertEquals(listOf("dia"), calendar.day("2026-06-28", "santos.06-28").masses.keys.toList())
        assertEquals(listOf("dia", "vigilia", "noite", "aurora"), calendar.day("2026-12-25").masses.keys.toList())
        val thursday = calendar.day("2026-04-02")
        assertEquals("Quinta-feira Santa", thursday.title)
        assertEquals("Missa da Ceia do Senhor", thursday.masses.getValue("dia"))
        val vigil = calendar.day("2026-04-04")
        val blocks = vigil.forms.getValue("dia")
        assertEquals((1..17).toList(), blocks.map { it.getInt("ordem") })
        assertEquals("Cântico", vigil.blockTitle(blocks[5]))
        assertEquals("7ª leitura", vigil.blockTitle(blocks[12]))
        assertEquals("Epístola", vigil.blockTitle(blocks[14]))
        assertEquals("Evangelho", vigil.blockTitle(blocks.last()))
    }
}

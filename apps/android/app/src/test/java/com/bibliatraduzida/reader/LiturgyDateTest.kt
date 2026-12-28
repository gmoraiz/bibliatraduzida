package com.bibliatraduzida.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LiturgyDateTest {
    @Test
    fun acceptsOnlyRealDatesInTheWebCalendar() {
        for (date in listOf("1970-01-01", "2000-02-29", "2028-02-29", "9999-12-31")) {
            assertTrue(date, validLiturgyDate(date))
        }
        for (date in listOf("1969-12-31", "2100-02-29", "2026-02-29", "2026-04-31", "2026-00-01",
            "2026-13-01", "2026-1-1", "2026-10-00", "10000-01-01", "2026-01-01T00:00Z", "")) {
            assertFalse(date, validLiturgyDate(date))
            assertNull(liturgyOffset(date, 1))
        }
    }

    @Test
    fun movesByCivilDayAndStopsAtBothEnds() {
        assertNull(liturgyOffset("1970-01-01", -1))
        assertNull(liturgyOffset("9999-12-31", 1))
        assertEquals("2028-03-01", liturgyOffset("2028-02-29", 1))
        assertEquals("2027-12-31", liturgyOffset("2028-01-01", -1))
        assertEquals("2018-11-04", liturgyOffset("2018-11-05", -1))
        assertEquals("2027-01-03", liturgyOffset("2026-12-27", 7))
    }

    @Test
    fun labelsMatchTheWebInPortuguese() {
        assertEquals("Domingo, 27 de dezembro de 2026", liturgyDateLabel("2026-12-27"))
        assertEquals("Terça, 29 de fevereiro de 2028", liturgyDateLabel("2028-02-29"))
        assertEquals("Quinta, 1 de janeiro de 1970", liturgyDateLabel("1970-01-01"))
    }
}

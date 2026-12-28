package com.bibliatraduzida.reader

import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class LiturgyAlarmTest {
    @Test fun beforeAndAfterChosenMinute() {
        val now = GregorianCalendar(2026, 11, 31, 6, 59, 59)
        val due = nextReminder(now, 420)
        assertEquals(1000L, due.timeInMillis - now.timeInMillis)
        assertEquals(GregorianCalendar(2027, 0, 1, 7, 0), nextReminder(due, 420))
    }

    @Test fun springForwardKeepsWallTime() {
        val now = GregorianCalendar(TimeZone.getTimeZone("America/New_York")).apply {
            clear()
            set(2026, Calendar.MARCH, 7, 7, 0)
        }
        val due = nextReminder(now, 420)
        assertEquals(7, due.get(Calendar.HOUR_OF_DAY))
        assertEquals(23 * 3600000L, due.timeInMillis - now.timeInMillis)
    }
}

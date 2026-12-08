package com.real3rr0r303yt.nothingcalendar.data

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IcsExportTest {

    private val now = Instant.parse("2026-12-08T10:00:00Z")

    @Test fun `timed event is written in local floating time`() {
        val ics = IcsExport.build(
            listOf(CalendarEvent("a", "Standup", LocalDate.of(2026, 12, 9), LocalTime.of(9, 30), LocalTime.of(10, 0))), now,
        )
        assertTrue(ics.startsWith("BEGIN:VCALENDAR\r\n"))
        assertTrue(ics.contains("UID:a@nothingcalendar\r\n"))
        assertTrue(ics.contains("DTSTAMP:20261208T100000Z\r\n"))
        assertTrue(ics.contains("DTSTART:20261209T093000\r\nDTEND:20261209T100000\r\n"))
        assertTrue(ics.endsWith("END:VCALENDAR\r\n"))
    }

    @Test fun `all-day event ends on the next day`() {
        val ics = IcsExport.build(listOf(CalendarEvent("b", "Trip", LocalDate.of(2026, 12, 31))), now)
        assertTrue(ics.contains("DTSTART;VALUE=DATE:20261231\r\nDTEND;VALUE=DATE:20270101\r\n"))
    }

    @Test fun `event ending at midnight ends at 00 00 next day`() {
        val e = CalendarEvent("c", "Late", LocalDate.of(2026, 12, 9), LocalTime.of(23, 0), LocalTime.MIDNIGHT)
        assertTrue(IcsExport.build(listOf(e), now).contains("DTEND:20261210T000000\r\n"))
    }

    @Test fun `special characters are escaped`() {
        assertEquals("a\\, b\\; c\\\\ d\\ne", IcsExport.escape("a, b; c\\ d\ne"))
    }

    @Test fun `long lines are folded at 75 octets`() {
        val folded = IcsExport.fold("SUMMARY:" + "x".repeat(100))
        val parts = folded.split("\r\n")
        assertEquals(75, parts[0].length)
        assertTrue(parts[1].startsWith(" "))
        assertEquals("SUMMARY:" + "x".repeat(100), folded.replace("\r\n ", ""))
    }
}

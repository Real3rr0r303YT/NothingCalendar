package com.real3rr0r303yt.nothingcalendar.data

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class IcsImportTest {

    private val berlin = ZoneId.of("Europe/Berlin")

    @Test fun `round trip with own export keeps id, times and escaped text`() {
        val events = listOf(
            CalendarEvent("a", "Standup; daily, team", LocalDate.of(2026, 12, 9), LocalTime.of(9, 30), LocalTime.of(10, 0), "line1\nline2"),
            CalendarEvent("b", "Trip", LocalDate.of(2026, 12, 31)),
        )
        val back = IcsImport.parse(IcsExport.build(events, Instant.parse("2026-12-08T10:00:00Z")), berlin)
        assertEquals(events, back)
    }

    @Test fun `utc time is converted and folded lines are joined`() {
        val ics = "BEGIN:VCALENDAR\r\nBEGIN:VEVENT\r\nDTSTART:20261209T080000Z\r\nDTEND:20261209T090000Z\r\n" +
            "SUMMARY:Very long\r\n  title\r\nEND:VEVENT\r\nEND:VCALENDAR\r\n"
        val e = IcsImport.parse(ics, berlin).single()
        assertEquals("Very long title", e.title)
        assertEquals(LocalTime.of(9, 0), e.start)
        assertEquals(LocalTime.of(10, 0), e.end)
    }

    @Test fun `event without start is skipped`() {
        val ics = "BEGIN:VEVENT\nSUMMARY:x\nEND:VEVENT\nBEGIN:VEVENT\nDTSTART;VALUE=DATE:20270101\nEND:VEVENT\n"
        val e = IcsImport.parse(ics, berlin).single()
        assertEquals(LocalDate.of(2027, 1, 1), e.date)
        assertEquals(true, e.isAllDay)
    }
}

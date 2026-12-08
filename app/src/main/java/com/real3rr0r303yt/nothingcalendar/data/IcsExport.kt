package com.real3rr0r303yt.nothingcalendar.data

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * Writes events as an iCalendar (RFC 5545) file that Google Calendar, Apple Calendar,
 * Outlook and Thunderbird can import. Timed events use floating local time, like the app.
 */
object IcsExport {

    private val DATE = DateTimeFormatter.ofPattern("yyyyMMdd")
    private val DATE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")

    fun build(events: List<CalendarEvent>, now: Instant = Instant.now()): String {
        val stamp = DATE_TIME.format(now.atOffset(ZoneOffset.UTC)) + "Z"
        val lines = mutableListOf(
            "BEGIN:VCALENDAR",
            "VERSION:2.0",
            "PRODID:-//Real3rr0r303YT//NothingCalendar//EN",
            "CALSCALE:GREGORIAN",
        )
        events.sortedWith(compareBy<CalendarEvent> { it.date }.then(CalendarEvent.ORDER)).forEach { e ->
            lines += "BEGIN:VEVENT"
            lines += "UID:${e.id}@nothingcalendar"
            lines += "DTSTAMP:$stamp"
            if (e.isAllDay) {
                lines += "DTSTART;VALUE=DATE:${DATE.format(e.date)}"
                lines += "DTEND;VALUE=DATE:${DATE.format(e.date.plusDays(1))}"
            } else {
                lines += "DTSTART:${dateTime(e.date, e.startMinute)}"
                lines += "DTEND:${dateTime(e.date, e.endMinute)}"
            }
            lines += "SUMMARY:${escape(e.title)}"
            if (e.note.isNotBlank()) lines += "DESCRIPTION:${escape(e.note)}"
            lines += "END:VEVENT"
        }
        lines += "END:VCALENDAR"
        return lines.joinToString("") { fold(it) + "\r\n" }
    }

    /** endMinute can be 1440 (midnight), which is 00:00 of the next day. */
    private fun dateTime(date: LocalDate, minute: Int): String =
        DATE_TIME.format(date.plusDays((minute / CalendarEvent.MINUTES_PER_DAY).toLong())
            .atTime(LocalTime.ofSecondOfDay((minute % CalendarEvent.MINUTES_PER_DAY) * 60L)))

    internal fun escape(text: String): String = text
        .replace("\\", "\\\\")
        .replace(";", "\\;")
        .replace(",", "\\,")
        .replace("\r\n", "\\n")
        .replace("\n", "\\n")

    /** RFC 5545 §3.1: lines longer than 75 octets continue on the next line after a space. */
    internal fun fold(line: String): String {
        val bytes = line.toByteArray(Charsets.UTF_8)
        if (bytes.size <= 75) return line
        val out = StringBuilder()
        var count = 0
        for (ch in line) {
            val size = ch.toString().toByteArray(Charsets.UTF_8).size
            if (count + size > 75) {
                out.append("\r\n ")
                count = 1
            }
            out.append(ch)
            count += size
        }
        return out.toString()
    }
}

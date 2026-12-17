package com.real3rr0r303yt.nothingcalendar.data

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * Reads VEVENTs from an iCalendar (RFC 5545) file, e.g. one exported by Google Calendar,
 * Apple Calendar, Outlook or this app. Events re-imported from this app keep their id,
 * so importing the same file twice does not create duplicates.
 */
object IcsImport {

    private val DATE = DateTimeFormatter.ofPattern("yyyyMMdd")
    private val DATE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")

    // shortcut: TZID times are read as local floating time and RRULE repeats are ignored; add a tz/rrule parser if users ask.
    fun parse(text: String, zone: ZoneId = ZoneId.systemDefault()): List<CalendarEvent> {
        val lines = text.replace("\r\n", "\n").replace("\n ", "").replace("\n\t", "").split('\n')
        val events = mutableListOf<CalendarEvent>()
        var props: MutableMap<String, Pair<String, String>>? = null
        for (line in lines) {
            when {
                line == "BEGIN:VEVENT" -> props = mutableMapOf()
                line == "END:VEVENT" -> props?.let { toEvent(it, zone) }?.let(events::add).also { props = null }
                props != null -> {
                    val colon = line.indexOf(':').takeIf { it > 0 } ?: continue
                    val head = line.substring(0, colon)
                    val name = head.substringBefore(';').uppercase()
                    props!![name] = head to line.substring(colon + 1)
                }
            }
        }
        return events
    }

    private fun toEvent(p: Map<String, Pair<String, String>>, zone: ZoneId): CalendarEvent? = runCatching {
        val (startHead, startValue) = p["DTSTART"] ?: return null
        val title = unescape(p["SUMMARY"]?.second.orEmpty()).ifBlank { "(no title)" }
        val note = unescape(p["DESCRIPTION"]?.second.orEmpty())
        val id = p["UID"]?.second?.removeSuffix("@nothingcalendar")?.takeIf { it.isNotBlank() }
        val allDay = startHead.contains("VALUE=DATE", ignoreCase = true) && !startHead.contains("DATE-TIME", ignoreCase = true) ||
            startValue.length == 8
        val base = if (allDay) {
            CalendarEvent(title = title, date = LocalDate.parse(startValue, DATE), note = note)
        } else {
            val start = dateTime(startValue, zone)
            // The app stores single-day events, so an end on a later day is clamped to the start day.
            val end = p["DTEND"]?.second?.let { dateTime(it, zone) }?.takeIf { it.toLocalDate() == start.toLocalDate() }
            CalendarEvent(title = title, date = start.toLocalDate(), start = start.toLocalTime().withSecond(0),
                end = end?.toLocalTime()?.withSecond(0), note = note)
        }
        if (id != null) base.copy(id = id) else base
    }.getOrNull()

    /** UTC times (ending in Z) are converted to [zone]; everything else is floating local time. */
    private fun dateTime(value: String, zone: ZoneId): LocalDateTime =
        if (value.endsWith("Z")) {
            LocalDateTime.parse(value.dropLast(1), DATE_TIME).atOffset(ZoneOffset.UTC).atZoneSameInstant(zone).toLocalDateTime()
        } else {
            LocalDateTime.parse(value.take(15), DATE_TIME)
        }

    internal fun unescape(text: String): String {
        val out = StringBuilder()
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (c == '\\' && i + 1 < text.length) {
                out.append(when (val n = text[i + 1]) { 'n', 'N' -> '\n'; else -> n })
                i += 2
            } else {
                out.append(c); i++
            }
        }
        return out.toString()
    }
}

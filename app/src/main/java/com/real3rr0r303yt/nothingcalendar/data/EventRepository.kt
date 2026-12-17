package com.real3rr0r303yt.nothingcalendar.data

import android.content.Context
import com.real3rr0r303yt.nothingcalendar.widget.CalendarWidget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime

/** Stores events locally on the device as JSON in SharedPreferences. */
class EventRepository(context: Context) {

    private val appContext = context.applicationContext

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _events = MutableStateFlow(load())
    val events: StateFlow<List<CalendarEvent>> = _events.asStateFlow()

    fun upsert(event: CalendarEvent) {
        _events.update { list -> list.filterNot { it.id == event.id } + event }
        persist()
    }

    /** Adds or replaces many events at once (one save, one widget refresh). */
    fun upsertAll(events: List<CalendarEvent>) {
        val ids = events.mapTo(HashSet()) { it.id }
        _events.update { list -> list.filterNot { it.id in ids } + events }
        persist()
    }

    fun delete(id: String) {
        _events.update { list -> list.filterNot { it.id == id } }
        persist()
    }

    private fun load(): List<CalendarEvent> {
        val raw = prefs.getString(KEY_EVENTS, null) ?: return emptyList()
        val array = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        // Skip only unreadable entries; one bad event must not wipe all others on the next persist().
        return (0 until array.length()).mapNotNull { i -> runCatching { array.getJSONObject(i).toEvent() }.getOrNull() }
    }

    private fun persist() {
        val array = JSONArray()
        _events.value.forEach { array.put(it.toJson()) }
        prefs.edit().putString(KEY_EVENTS, array.toString()).apply()
        CalendarWidget.updateAll(appContext)
    }

    private fun CalendarEvent.toJson() = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("date", date.toString())
        start?.let { put("start", it.toString()) }
        end?.let { put("end", it.toString()) }
        put("note", note)
    }

    private fun JSONObject.toEvent() = CalendarEvent(
        id = getString("id"),
        title = getString("title"),
        date = LocalDate.parse(getString("date")),
        start = optString("start").takeIf { it.isNotEmpty() }?.let(LocalTime::parse),
        end = optString("end").takeIf { it.isNotEmpty() }?.let(LocalTime::parse),
        note = optString("note"),
    )

    private companion object {
        const val PREFS_NAME = "nothing_calendar_events"
        const val KEY_EVENTS = "events"
    }
}

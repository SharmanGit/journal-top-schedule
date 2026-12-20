package ru.topacademy.journal.data.calendar

import android.content.ContentValues
import android.content.Context
import android.provider.CalendarContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.topacademy.journal.domain.model.CalendarOption
import ru.topacademy.journal.domain.model.StudentLesson
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

class DeviceCalendarSyncManager(private val context: Context) {
    private val prefs = context.getSharedPreferences("journal_calendar_sync", Context.MODE_PRIVATE)
    private val dateFmt = DateTimeFormatter.ISO_LOCAL_DATE
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")

    fun getWritableCalendars(): List<CalendarOption> {
        val result = mutableListOf<CalendarOption>()
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL
        )
        runCatching {
            context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                "${CalendarContract.Calendars.VISIBLE} = 1",
                null,
                null
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val access = cursor.getInt(3)
                    if (access >= CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR) {
                        result += CalendarOption(
                            id = cursor.getLong(0),
                            displayName = cursor.getString(1) ?: "Календарь",
                            accountName = cursor.getString(2) ?: ""
                        )
                    }
                }
            }
        }
        return result
    }

    suspend fun syncLessons(calendarId: Long, lessons: List<StudentLesson>) = withContext(Dispatchers.IO) {
        clearSyncedEvents()
        val insertedIds = mutableSetOf<String>()
        for (lesson in lessons) {
            val zone = runCatching { ZoneId.of(lesson.timeZoneId) }.getOrElse { ZoneId.systemDefault() }
            val date = runCatching { LocalDate.parse(lesson.date, dateFmt) }.getOrNull() ?: continue
            val start = runCatching { LocalTime.parse(lesson.startTime, timeFmt) }.getOrNull() ?: continue
            val end = runCatching { LocalTime.parse(lesson.endTime, timeFmt) }.getOrNull() ?: continue
            val startMs = ZonedDateTime.of(date, start, zone).toInstant().toEpochMilli()
            val endMs = ZonedDateTime.of(date, end, zone).toInstant().toEpochMilli()

            val values = ContentValues().apply {
                put(CalendarContract.Events.CALENDAR_ID, calendarId)
                put(CalendarContract.Events.TITLE, lesson.subject)
                put(CalendarContract.Events.DESCRIPTION, buildString {
                    append(SYNC_MARKER)
                    if (lesson.topic.isNotBlank()) append("\nТема: ").append(lesson.topic)
                    append("\nПреподаватель: ").append(lesson.teacherName)
                    lesson.onlineUrl?.let { append("\nОнлайн: ").append(it) }
                })
                put(CalendarContract.Events.EVENT_LOCATION, lesson.room)
                put(CalendarContract.Events.DTSTART, startMs)
                put(CalendarContract.Events.DTEND, endMs)
                put(CalendarContract.Events.EVENT_TIMEZONE, zone.id)
            }
            val uri = runCatching {
                context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
            }.getOrNull()
            uri?.lastPathSegment?.let { insertedIds += it }
        }
        prefs.edit().putStringSet(KEY_EVENT_IDS, insertedIds).apply()
    }

    suspend fun clearSyncedEvents() = withContext(Dispatchers.IO) {
        val ids = prefs.getStringSet(KEY_EVENT_IDS, emptySet()).orEmpty()
        for (id in ids) {
            runCatching {
                context.contentResolver.delete(
                    CalendarContract.Events.CONTENT_URI,
                    "${CalendarContract.Events._ID} = ?",
                    arrayOf(id)
                )
            }
        }
        prefs.edit().remove(KEY_EVENT_IDS).apply()
    }

    companion object {
        private const val KEY_EVENT_IDS = "synced_event_ids"
        private const val SYNC_MARKER = "[Journal TOP]"
    }
}

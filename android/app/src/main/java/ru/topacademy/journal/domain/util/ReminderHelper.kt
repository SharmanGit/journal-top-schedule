package ru.topacademy.journal.domain.util

import ru.topacademy.journal.domain.model.HomeworkItem
import ru.topacademy.journal.domain.model.HomeworkStatus
import ru.topacademy.journal.domain.model.StudentLesson
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

object ReminderHelper {
    private val dateFmt = DateTimeFormatter.ISO_LOCAL_DATE
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")

    /**
     * Returns homework items that are still not submitted/checked and due in 0..3 days.
     */
    fun findDueSoonHomework(
        items: List<HomeworkItem>,
        today: LocalDate = LocalDate.now(),
        maxDaysAhead: Long = 3L
    ): List<Pair<HomeworkItem, Long>> {
        return items.mapNotNull { item ->
            if (item.status == HomeworkStatus.SUBMITTED || item.status == HomeworkStatus.CHECKED) {
                return@mapNotNull null
            }
            val due = runCatching { LocalDate.parse(item.dueDate, dateFmt) }.getOrNull()
                ?: return@mapNotNull null
            val daysLeft = ChronoUnit.DAYS.between(today, due)
            if (daysLeft in 0L..maxDaysAhead) item to daysLeft else null
        }.sortedBy { it.second }
    }

    /**
     * Returns lessons starting within [minMinutesAhead, maxMinutesAhead] from now in their branch timezone.
     */
    fun findStartingSoonLessons(
        lessons: List<StudentLesson>,
        minMinutesAhead: Long = 10L,
        maxMinutesAhead: Long = 35L,
        nowProvider: (ZoneId) -> ZonedDateTime = { ZonedDateTime.now(it) }
    ): List<Pair<StudentLesson, Long>> {
        return lessons.mapNotNull { lesson ->
            val zone = runCatching { ZoneId.of(lesson.timeZoneId) }.getOrElse { ZoneId.systemDefault() }
            val date = runCatching { LocalDate.parse(lesson.date, dateFmt) }.getOrNull() ?: return@mapNotNull null
            val start = runCatching { LocalTime.parse(lesson.startTime, timeFmt) }.getOrNull() ?: return@mapNotNull null
            val now = nowProvider(zone)
            val startDt = ZonedDateTime.of(date, start, zone)
            val minutes = Duration.between(now, startDt).toMinutes()
            if (minutes in minMinutesAhead..maxMinutesAhead) lesson to minutes else null
        }.sortedBy { it.second }
    }
}

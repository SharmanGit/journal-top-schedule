package ru.topacademy.journal.domain.util

import ru.topacademy.journal.domain.model.LessonStatus
import ru.topacademy.journal.domain.model.StudentLesson
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

object LessonStateCalculator {
    private val dateFmt = DateTimeFormatter.ISO_LOCAL_DATE
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")

    fun computeStatuses(
        lessons: List<StudentLesson>,
        nowProvider: (ZoneId) -> ZonedDateTime = { ZonedDateTime.now(it) }
    ): Map<String, LessonStatus> {
        val result = mutableMapOf<String, LessonStatus>()
        val upcomingByDate = mutableListOf<Pair<StudentLesson, Long>>()

        for (lesson in lessons) {
            val zone = runCatching { ZoneId.of(lesson.timeZoneId) }.getOrElse { ZoneId.systemDefault() }
            val now = nowProvider(zone)
            val lessonDate = runCatching { LocalDate.parse(lesson.date, dateFmt) }.getOrNull() ?: continue
            val start = runCatching { LocalTime.parse(lesson.startTime, timeFmt) }.getOrNull() ?: continue
            val end = runCatching { LocalTime.parse(lesson.endTime, timeFmt) }.getOrNull() ?: continue

            val startDt = ZonedDateTime.of(lessonDate, start, zone)
            val endDt = ZonedDateTime.of(lessonDate, end, zone)

            when {
                now.isAfter(endDt) || now.isEqual(endDt) -> result[lesson.id] = LessonStatus.DONE
                !now.isBefore(startDt) && now.isBefore(endDt) -> result[lesson.id] = LessonStatus.LIVE
                else -> {
                    result[lesson.id] = LessonStatus.UPCOMING
                    upcomingByDate += lesson to startDt.toEpochSecond()
                }
            }
        }

        val nextLesson = upcomingByDate.minByOrNull { it.second }?.first
        if (nextLesson != null) {
            result[nextLesson.id] = LessonStatus.NEXT
        }
        return result
    }
}

package ru.topacademy.journal.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.topacademy.journal.domain.model.HomeworkItem
import ru.topacademy.journal.domain.model.HomeworkStatus
import ru.topacademy.journal.domain.model.LessonStatus
import ru.topacademy.journal.domain.model.StudentLesson
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class DomainUtilsTest {

    private val zone = ZoneId.of("Europe/Moscow")

    private fun sampleLesson(id: String, date: String, start: String, end: String) = StudentLesson(
        id = id,
        date = date,
        number = 1,
        startTime = start,
        endTime = end,
        subject = "Kotlin",
        topic = "Compose",
        teacherName = "Иванов Д.А.",
        room = "304",
        branchId = "main",
        branchName = "Центр",
        timeZoneId = "Europe/Moscow"
    )

    @Test
    fun `lesson statuses mark done live next and upcoming`() {
        val date = "2026-12-20"
        val lessons = listOf(
            sampleLesson("1", date, "09:00", "10:20"),
            sampleLesson("2", date, "10:30", "11:50"),
            sampleLesson("3", date, "12:00", "13:20"),
            sampleLesson("4", date, "13:30", "14:50")
        )
        val now = ZonedDateTime.of(LocalDate.parse(date), LocalTime.of(11, 0), zone)
        val statuses = LessonStateCalculator.computeStatuses(lessons) { now }

        assertEquals(LessonStatus.DONE, statuses["1"])
        assertEquals(LessonStatus.LIVE, statuses["2"])
        assertEquals(LessonStatus.NEXT, statuses["3"])
        assertEquals(LessonStatus.UPCOMING, statuses["4"])
    }

    @Test
    fun `homework reminders return only pending items due in 0 to 3 days`() {
        val today = LocalDate.of(2026, 12, 20)
        val items = listOf(
            HomeworkItem("1", "SQL", "A", "", "2026-12-15", "2026-12-21", HomeworkStatus.ASSIGNED, teacherName = "T"),
            HomeworkItem("2", "SQL", "B", "", "2026-12-15", "2026-12-23", HomeworkStatus.ASSIGNED, teacherName = "T"),
            HomeworkItem("3", "SQL", "C", "", "2026-12-15", "2026-12-25", HomeworkStatus.ASSIGNED, teacherName = "T"),
            HomeworkItem("4", "SQL", "D", "", "2026-12-15", "2026-12-21", HomeworkStatus.SUBMITTED, teacherName = "T"),
            HomeworkItem("5", "SQL", "E", "", "2026-12-15", "2026-12-21", HomeworkStatus.CHECKED, teacherName = "T")
        )
        val due = ReminderHelper.findDueSoonHomework(items, today = today)
        assertEquals(listOf("1" to 1L, "2" to 3L), due.map { it.first.id to it.second })
    }

    @Test
    fun `upcoming lesson reminders respect 10 to 35 minute window`() {
        val date = "2026-12-20"
        val lessons = listOf(
            sampleLesson("tooSoon", date, "10:05", "11:25"),
            sampleLesson("justRight", date, "10:20", "11:40"),
            sampleLesson("tooLate", date, "11:00", "12:20")
        )
        val now = ZonedDateTime.of(LocalDate.parse(date), LocalTime.of(10, 0), zone)
        val found = ReminderHelper.findStartingSoonLessons(lessons) { now }
        assertEquals(listOf("justRight" to 20L), found.map { it.first.id to it.second })
    }

    @Test
    fun `version comparison works correctly`() {
        assertTrue(AppUpdateChecker.isNewerVersion("1.1.0", "1.0.0"))
        assertTrue(AppUpdateChecker.isNewerVersion("2.0.0", "1.9.9"))
        assertFalse(AppUpdateChecker.isNewerVersion("1.0.0", "1.0.0"))
        assertFalse(AppUpdateChecker.isNewerVersion("1.0.0", "1.2.0"))
    }
}

package ru.topacademy.journal.data.network

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.topacademy.journal.domain.model.HomeworkStatus

class MsApiParserTest {

    @Test
    fun `parseProfile maps groups coins diamonds and name`() {
        val json = JSONObject(
            """
            {
              "student_id": 42,
              "current_group_id": 7,
              "full_name": "Иван Петров",
              "stream_name": "РПО 2026",
              "achieves_count": 5,
              "groups": [
                {"id": 7, "name": "П-23-1", "group_status": 1, "is_primary": true},
                {"id": 8, "name": "Англ-1", "group_status": 1, "is_primary": false}
              ],
              "gaming_points": [
                {"new_gaming_point_types__id": 1, "points": 30},
                {"new_gaming_point_types__id": 2, "points": 900}
              ]
            }
            """.trimIndent()
        )
        val profile = MsApiParser.parseProfile(json)
        assertEquals("42", profile.id)
        assertEquals("Иван Петров", profile.fullName)
        assertEquals("П-23-1", profile.groupName)
        assertEquals(30, profile.diamonds)
        assertEquals(900, profile.topCoins)
        assertEquals(2, profile.branches.size)
    }

    @Test
    fun `parseSchedule sorts lessons and maps times`() {
        val arr = JSONArray(
            """
            [
              {"date":"2026-12-21","lesson":2,"started_at":"11:05:00","finished_at":"12:25:00","teacher_name":"Петрова","subject_name":"SQL","room_name":"211"},
              {"date":"2026-12-21","lesson":1,"started_at":"09:30:00","finished_at":"10:50:00","teacher_name":"Иванов","subject_name":"Kotlin","room_name":"Онлайн"}
            ]
            """.trimIndent()
        )
        val lessons = MsApiParser.parseSchedule(arr)
        assertEquals(2, lessons.size)
        assertEquals("09:30", lessons[0].startTime)
        assertEquals("Kotlin", lessons[0].subject)
        assertEquals("SQL", lessons[1].subject)
    }

    @Test
    fun `parseHomeworkList extracts grade attachment and status`() {
        val arr = JSONArray(
            """
            [
              {
                "id": 100,
                "name_spec": "Kotlin",
                "theme": "Экран списка задач",
                "fio_teach": "Винокуров А.А.",
                "comment": "Сделать экран",
                "completion_time": "2026-12-25 23:59:00",
                "filename": null,
                "file_path": "https://journal.top-academy.ru/files/hw_task_1.pdf",
                "status": 1,
                "homework_stud": {"id": 1, "mark": 11}
              }
            ]
            """.trimIndent()
        )
        val items = MsApiParser.parseHomeworkList(arr, fallbackStatus = null)
        assertEquals(1, items.size)
        assertEquals("Экран списка задач", items[0].title)
        assertEquals("Винокуров А.А.", items[0].teacherName)
        assertEquals(HomeworkStatus.CHECKED, items[0].status)
        assertEquals(11, items[0].grade)
        assertEquals("hw_task_1.pdf", items[0].attachments.first().name)
    }

    @Test
    fun `parseGrades and attendance read student visits`() {
        val arr = JSONArray(
            """
            [
              {"date_visit":"2026-12-19","spec_name":"Kotlin","teacher_name":"Иванов","status_was":1,"class_work_mark":12,"home_work_mark":null},
              {"date_visit":"2026-12-18","spec_name":"SQL","teacher_name":"Петрова","status_was":2,"home_work_mark":10},
              {"date_visit":"2026-12-17","spec_name":"SQL","teacher_name":"Петрова","status_was":0}
            ]
            """.trimIndent()
        )
        val grades = MsApiParser.parseGrades(arr)
        assertEquals(2, grades.size)
        assertEquals(12, grades[0].value)

        val stats = MsApiParser.parseAttendanceFromVisits(arr)
        assertEquals(3, stats.totalLessons)
        assertEquals(1, stats.present)
        assertEquals(1, stats.late)
        assertEquals(1, stats.absent)
    }

    @Test
    fun `parseGamification highlights current student`() {
        val lb = JSONArray(
            """
            [
              {"id": 10, "full_name": "Аня", "position": 1, "amount": 1500},
              {"id": 42, "full_name": "Иван", "position": 2, "amount": 1200}
            ]
            """.trimIndent()
        )
        val pts = JSONObject("""{"totalCount": 18, "studentPosition": 2}""")
        val achieves = JSONArray("""[{"id": 1, "translate_key": "best_student", "is_active": true, "achieve_points": [{}]}]""")
        val summary = MsApiParser.parseGamification(lb, pts, "42", 900, 30, 5, achieves)
        assertEquals(2, summary.rankInGroup)
        assertEquals(18, summary.groupSize)
        assertEquals(1200, summary.totalPoints)
        assertTrue(summary.leaderboard[1].isCurrentUser)
        assertEquals("Best student", summary.achievements.first().title)
    }
}

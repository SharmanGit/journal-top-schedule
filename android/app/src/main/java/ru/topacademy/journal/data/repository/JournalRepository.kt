package ru.topacademy.journal.data.repository

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import ru.topacademy.journal.data.db.HomeworkEntity
import ru.topacademy.journal.data.db.JournalDatabase
import ru.topacademy.journal.data.db.LessonEntity
import ru.topacademy.journal.data.network.JournalApiClient
import ru.topacademy.journal.data.network.JournalSessionManager
import ru.topacademy.journal.data.network.MockJournalApiClient
import ru.topacademy.journal.data.network.MsApiJournalClient
import ru.topacademy.journal.domain.model.AttendanceStats
import ru.topacademy.journal.domain.model.GamificationSummary
import ru.topacademy.journal.domain.model.GradeRecord
import ru.topacademy.journal.domain.model.HomeworkAttachment
import ru.topacademy.journal.domain.model.HomeworkItem
import ru.topacademy.journal.domain.model.HomeworkStatus
import ru.topacademy.journal.domain.model.StudentLesson
import ru.topacademy.journal.domain.model.StudentProfile

class JournalRepository(context: Context) {
    private val session = JournalSessionManager(context)
    private val db = JournalDatabase.getInstance(context)
    private val gson = Gson()
    private val mockClient = MockJournalApiClient()
    private val liveClient = MsApiJournalClient()

    private fun activeClient(): JournalApiClient =
        if (session.isDemoMode) mockClient else liveClient

    suspend fun loginDemo(): Result<StudentProfile> {
        val auth = mockClient.login("demo", "demo").getOrElse { return Result.failure(it) }
        session.isDemoMode = true
        session.accessToken = auth.accessToken
        session.username = "demo"
        return auth.profile?.let { Result.success(it) } ?: mockClient.getProfile(auth.accessToken)
    }

    suspend fun loginLive(username: String, password: String): Result<StudentProfile> {
        val auth = liveClient.login(username, password).getOrElse { return Result.failure(it) }
        session.isDemoMode = false
        session.accessToken = auth.accessToken
        session.username = username
        return liveClient.getProfile(auth.accessToken)
    }

    suspend fun getProfile(): Result<StudentProfile> {
        val token = session.accessToken ?: return Result.failure(IllegalStateException("Не авторизован"))
        return activeClient().getProfile(token)
    }

    suspend fun getSchedule(dateStart: String, dateEnd: String): Result<List<StudentLesson>> {
        val token = session.accessToken
        if (token != null) {
            val remote = activeClient().getSchedule(token, dateStart, dateEnd)
            if (remote.isSuccess) {
                val lessons = remote.getOrThrow()
                db.lessonDao().deleteRange(dateStart, dateEnd)
                db.lessonDao().upsertAll(lessons.map { it.toEntity() })
                return Result.success(lessons)
            }
        }
        val cached = db.lessonDao().getByDateRange(dateStart, dateEnd).map { it.toDomain() }
        return if (cached.isNotEmpty()) {
            Result.success(cached)
        } else {
            Result.failure(IllegalStateException("Нет данных о расписании (офлайн-кэш пуст)"))
        }
    }

    suspend fun getCachedSchedule(dateStart: String, dateEnd: String): List<StudentLesson> {
        return db.lessonDao().getByDateRange(dateStart, dateEnd).map { it.toDomain() }
    }

    suspend fun getHomework(): Result<List<HomeworkItem>> {
        val token = session.accessToken
        if (token != null) {
            val remote = activeClient().getHomework(token)
            if (remote.isSuccess) {
                val items = remote.getOrThrow()
                db.homeworkDao().clearAll()
                db.homeworkDao().upsertAll(items.map { it.toEntity(gson) })
                return Result.success(items)
            }
        }
        val cached = db.homeworkDao().getAll().map { it.toDomain(gson) }
        return if (cached.isNotEmpty()) Result.success(cached)
        else Result.failure(IllegalStateException("Нет данных о ДЗ"))
    }

    suspend fun getGrades(): Result<List<GradeRecord>> {
        val token = session.accessToken ?: return Result.failure(IllegalStateException("Не авторизован"))
        return activeClient().getGrades(token)
    }

    suspend fun getAttendance(): Result<AttendanceStats> {
        val token = session.accessToken ?: return Result.failure(IllegalStateException("Не авторизован"))
        return activeClient().getAttendance(token)
    }

    suspend fun getGamification(): Result<GamificationSummary> {
        val token = session.accessToken ?: return Result.failure(IllegalStateException("Не авторизован"))
        return activeClient().getGamification(token)
    }

    suspend fun changeCurrentGroup(groupId: String): Result<Unit> {
        val token = session.accessToken ?: return Result.failure(IllegalStateException("Не авторизован"))
        return activeClient().changeCurrentGroup(token, groupId)
    }

    fun markSyncedNow() {
        session.lastSyncMillis = System.currentTimeMillis()
    }

    fun getLastSyncMillis(): Long = session.lastSyncMillis

    suspend fun logout() {
        session.clearSession()
        db.lessonDao().clearAll()
        db.homeworkDao().clearAll()
    }

    private fun StudentLesson.toEntity() = LessonEntity(
        id, date, number, startTime, endTime, subject, topic, teacherName, room,
        branchId, branchName, timeZoneId, onlineUrl, classworkGrade, homeworkGrade, attendanceMark
    )

    private fun LessonEntity.toDomain() = StudentLesson(
        id, date, number, startTime, endTime, subject, topic, teacherName, room,
        branchId, branchName, timeZoneId, onlineUrl, classworkGrade, homeworkGrade, attendanceMark
    )

    private fun HomeworkItem.toEntity(gson: Gson) = HomeworkEntity(
        id = id,
        subject = subject,
        title = title,
        description = description,
        assignedDate = assignedDate,
        dueDate = dueDate,
        status = status.name,
        grade = grade,
        maxGrade = maxGrade,
        teacherComment = teacherComment,
        teacherName = teacherName,
        attachmentsJson = gson.toJson(attachments)
    )

    private fun HomeworkEntity.toDomain(gson: Gson): HomeworkItem {
        val listType = object : TypeToken<List<HomeworkAttachment>>() {}.type
        val parsedAttachments: List<HomeworkAttachment> =
            runCatching { gson.fromJson<List<HomeworkAttachment>>(attachmentsJson, listType) }
                .getOrNull() ?: emptyList()
        return HomeworkItem(
            id = id,
            subject = subject,
            title = title,
            description = description,
            assignedDate = assignedDate,
            dueDate = dueDate,
            status = runCatching { HomeworkStatus.valueOf(status) }.getOrDefault(HomeworkStatus.ASSIGNED),
            grade = grade,
            maxGrade = maxGrade,
            teacherComment = teacherComment,
            teacherName = teacherName,
            attachments = parsedAttachments
        )
    }
}

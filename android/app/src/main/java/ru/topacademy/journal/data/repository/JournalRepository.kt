package ru.topacademy.journal.data.repository

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.topacademy.journal.data.db.HomeworkEntity
import ru.topacademy.journal.data.db.JournalDatabase
import ru.topacademy.journal.data.db.LessonEntity
import ru.topacademy.journal.data.network.JournalApiClient
import ru.topacademy.journal.data.network.JournalSessionManager
import ru.topacademy.journal.data.network.MsApiJournalClient
import ru.topacademy.journal.data.network.UnauthorizedException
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
    private val liveClient = MsApiJournalClient()

    private fun activeClient(): JournalApiClient = liveClient

    suspend fun loginLive(username: String, password: String): Result<StudentProfile> {
        val auth = liveClient.login(username, password).getOrElse { return Result.failure(it) }
        session.accessToken = auth.accessToken
        session.refreshToken = auth.refreshToken
        session.username = username
        session.password = password
        return liveClient.getProfile(auth.accessToken)
    }

    private suspend fun tryRefreshSession(failedToken: String): String? = refreshMutex.withLock {
        val currentToken = session.accessToken
        if (!currentToken.isNullOrBlank() && currentToken != failedToken) {
            return@withLock currentToken
        }

        val savedRefresh = session.refreshToken
        if (!savedRefresh.isNullOrBlank()) {
            val refreshed = activeClient().refreshToken(savedRefresh)
            if (refreshed.isSuccess) {
                val auth = refreshed.getOrThrow()
                session.accessToken = auth.accessToken
                session.refreshToken = auth.refreshToken ?: savedRefresh
                return@withLock auth.accessToken
            }
        }

        val savedUser = session.username
        val savedPass = session.password
        if (!savedUser.isNullOrBlank() && !savedPass.isNullOrBlank()) {
            val relogin = activeClient().login(savedUser, savedPass)
            if (relogin.isSuccess) {
                val auth = relogin.getOrThrow()
                session.accessToken = auth.accessToken
                session.refreshToken = auth.refreshToken
                return@withLock auth.accessToken
            }
        }

        null
    }

    private suspend fun <T> withAuthRetry(call: suspend (String) -> Result<T>): Result<T> {
        val token = session.accessToken ?: return Result.failure(UnauthorizedException())
        val first = call(token)
        if (first.exceptionOrNull() !is UnauthorizedException) {
            return first
        }
        val newToken = tryRefreshSession(token) ?: return first
        return call(newToken)
    }

    suspend fun getProfile(): Result<StudentProfile> =
        withAuthRetry { token -> activeClient().getProfile(token) }

    suspend fun getSchedule(dateStart: String, dateEnd: String): Result<List<StudentLesson>> {
        if (session.accessToken != null) {
            val remote = withAuthRetry { token -> activeClient().getSchedule(token, dateStart, dateEnd) }
            if (remote.isSuccess) {
                val lessons = remote.getOrThrow()
                db.lessonDao().deleteRange(dateStart, dateEnd)
                db.lessonDao().upsertAll(lessons.map { it.toEntity() })
                return Result.success(lessons)
            }
            if (remote.exceptionOrNull() is UnauthorizedException) {
                return remote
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
        if (session.accessToken != null) {
            val remote = withAuthRetry { token -> activeClient().getHomework(token) }
            if (remote.isSuccess) {
                val items = remote.getOrThrow()
                db.homeworkDao().clearAll()
                db.homeworkDao().upsertAll(items.map { it.toEntity(gson) })
                return Result.success(items)
            }
            if (remote.exceptionOrNull() is UnauthorizedException) {
                return remote
            }
        }
        val cached = db.homeworkDao().getAll().map { it.toDomain(gson) }
        return if (cached.isNotEmpty()) Result.success(cached)
        else Result.failure(IllegalStateException("Нет данных о ДЗ"))
    }

    suspend fun getGrades(): Result<List<GradeRecord>> =
        withAuthRetry { token -> activeClient().getGrades(token) }

    suspend fun getAttendance(): Result<AttendanceStats> =
        withAuthRetry { token -> activeClient().getAttendance(token) }

    suspend fun getGamification(): Result<GamificationSummary> =
        withAuthRetry { token -> activeClient().getGamification(token) }

    suspend fun changeCurrentGroup(groupId: String): Result<Unit> =
        withAuthRetry { token -> activeClient().changeCurrentGroup(token, groupId) }

    companion object {
        private val refreshMutex = Mutex()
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

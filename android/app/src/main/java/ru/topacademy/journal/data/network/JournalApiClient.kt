package ru.topacademy.journal.data.network

import ru.topacademy.journal.domain.model.AttendanceStats
import ru.topacademy.journal.domain.model.GamificationSummary
import ru.topacademy.journal.domain.model.GradeRecord
import ru.topacademy.journal.domain.model.HomeworkItem
import ru.topacademy.journal.domain.model.StudentLesson
import ru.topacademy.journal.domain.model.StudentProfile

class UnauthorizedException(message: String = "Сессия истекла. Войдите снова.") : Exception(message)

data class AuthResult(
    val accessToken: String,
    val refreshToken: String? = null,
    val profile: StudentProfile? = null
)

interface JournalApiClient {
    suspend fun login(username: String, password: String): Result<AuthResult>
    suspend fun refreshToken(refreshToken: String): Result<AuthResult> =
        Result.failure(UnsupportedOperationException("Refresh not supported"))
    suspend fun getProfile(token: String): Result<StudentProfile>
    suspend fun getSchedule(token: String, dateStart: String, dateEnd: String): Result<List<StudentLesson>>
    suspend fun getHomework(token: String): Result<List<HomeworkItem>>
    suspend fun getGrades(token: String): Result<List<GradeRecord>>
    suspend fun getAttendance(token: String): Result<AttendanceStats>
    suspend fun getGamification(token: String): Result<GamificationSummary>
    suspend fun changeCurrentGroup(token: String, groupId: String): Result<Unit> = Result.success(Unit)
}

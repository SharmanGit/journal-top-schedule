package ru.topacademy.journal.data.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import ru.topacademy.journal.domain.model.AttendanceStats
import ru.topacademy.journal.domain.model.GamificationSummary
import ru.topacademy.journal.domain.model.GradeRecord
import ru.topacademy.journal.domain.model.HomeworkItem
import ru.topacademy.journal.domain.model.StudentLesson
import ru.topacademy.journal.domain.model.StudentProfile
import java.util.concurrent.TimeUnit

/**
 * Scaffold for the live Top Academy student API (https://msapi.top-academy.ru).
 *
 * Before enabling live mode in production, verify the current `application_key`
 * and JSON response field names from browser DevTools on https://journal.top-academy.ru
 * (F12 -> Network).
 */
class MsApiJournalClient(
    private val baseUrl: String = "https://msapi.top-academy.ru",
    private val applicationKey: String = ""
) : JournalApiClient {

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    override suspend fun login(username: String, password: String): Result<AuthResult> =
        withContext(Dispatchers.IO) {
            if (applicationKey.isBlank()) {
                return@withContext Result.failure(
                    IllegalStateException(
                        "application_key не задан. Снимите его из DevTools на journal.top-academy.ru или используйте демо-режим."
                    )
                )
            }
            try {
                val payload = JSONObject().apply {
                    put("username", username)
                    put("password", password)
                    put("application_key", applicationKey)
                    put("id_city", JSONObject.NULL)
                }
                val request = Request.Builder()
                    .url("$baseUrl/api/v2/auth/login")
                    .header("Accept", "application/json, text/plain, */*")
                    .header("Origin", "https://journal.top-academy.ru")
                    .header("Referer", "https://journal.top-academy.ru/")
                    .post(payload.toString().toRequestBody(jsonMedia))
                    .build()

                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("Ошибка входа (${response.code}). Проверьте логин и пароль.")
                        )
                    }
                    val json = JSONObject(body)
                    val token = json.optString("access_token").ifBlank {
                        return@withContext Result.failure(
                            IllegalStateException("Сервер не вернул access_token.")
                        )
                    }
                    val refresh = json.optString("refresh_token").takeIf { it.isNotBlank() }
                    Result.success(AuthResult(accessToken = token, refreshToken = refresh))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    override suspend fun getProfile(token: String): Result<StudentProfile> =
        Result.failure(NotImplementedError("Ожидает сверки JSON-ответа /api/v2/settings/user-info"))

    override suspend fun getSchedule(
        token: String,
        dateStart: String,
        dateEnd: String
    ): Result<List<StudentLesson>> =
        Result.failure(NotImplementedError("Ожидает сверки JSON-ответа /api/v2/schedule/operations/get-by-date"))

    override suspend fun getHomework(token: String): Result<List<HomeworkItem>> =
        Result.failure(NotImplementedError("Ожидает сверки JSON-ответа /api/v2/homework/operations/list"))

    override suspend fun getGrades(token: String): Result<List<GradeRecord>> =
        Result.failure(NotImplementedError("Ожидает сверки JSON-ответа /api/v2/progress/operations/student-visits"))

    override suspend fun getAttendance(token: String): Result<AttendanceStats> =
        Result.failure(NotImplementedError("Ожидает сверки JSON-ответа /api/v2/dashboard/chart/attendance"))

    override suspend fun getGamification(token: String): Result<GamificationSummary> =
        Result.failure(NotImplementedError("Ожидает сверки JSON-ответа /api/v2/dashboard/info/leader-group"))
}

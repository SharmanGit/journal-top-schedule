package ru.topacademy.journal.data.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import ru.topacademy.journal.domain.model.AchievementItem
import ru.topacademy.journal.domain.model.AttendanceStats
import ru.topacademy.journal.domain.model.BranchInfo
import ru.topacademy.journal.domain.model.GamificationSummary
import ru.topacademy.journal.domain.model.GradeRecord
import ru.topacademy.journal.domain.model.HomeworkAttachment
import ru.topacademy.journal.domain.model.HomeworkItem
import ru.topacademy.journal.domain.model.HomeworkStatus
import ru.topacademy.journal.domain.model.LeaderboardEntry
import ru.topacademy.journal.domain.model.StudentLesson
import ru.topacademy.journal.domain.model.StudentProfile
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * Live client for the Top Academy student API (https://msapi.top-academy.ru/api/v2).
 * Endpoints and JSON fields are verified against the public https://journal.top-academy.ru web client.
 */
class MsApiJournalClient(
    private val baseUrl: String = "https://msapi.top-academy.ru/api/v2",
    private val applicationKey: String = DEFAULT_APPLICATION_KEY
) : JournalApiClient {

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    @Volatile private var cachedStudentId: String? = null
    @Volatile private var cachedDiamonds: Int = 0
    @Volatile private var cachedCoins: Int = 0
    @Volatile private var cachedAchievesCount: Int = 0
    @Volatile private var cachedGroupSize: Int = 0
    @Volatile private var cachedRankInGroup: Int = 0
    @Volatile private var cachedAverageGrade: Double = 0.0
    @Volatile private var cachedAttendancePercent: Int = 100

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    override suspend fun login(username: String, password: String): Result<AuthResult> =
        withContext(Dispatchers.IO) {
            try {
                val payload = JSONObject().apply {
                    put("username", username)
                    put("password", password)
                    put("application_key", applicationKey)
                    put("id_city", JSONObject.NULL)
                }
                val request = Request.Builder()
                    .url("$baseUrl/auth/login")
                    .header("Accept", "application/json, text/plain, */*")
                    .header("Origin", "https://journal.top-academy.ru")
                    .header("Referer", "https://journal.top-academy.ru/")
                    .header("User-Agent", USER_AGENT)
                    .post(payload.toString().toRequestBody(jsonMedia))
                    .build()

                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val serverMsg = runCatching { JSONObject(body).optString("message") }
                            .getOrNull().orEmpty()
                        val msg = serverMsg.ifBlank {
                            "Ошибка входа (${response.code}). Проверьте логин и пароль."
                        }
                        return@withContext Result.failure(IllegalStateException(msg))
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

    override suspend fun refreshToken(refreshToken: String): Result<AuthResult> =
        withContext(Dispatchers.IO) {
            try {
                val payload = JSONObject().put("refresh_token", refreshToken)
                val request = Request.Builder()
                    .url("$baseUrl/auth/refresh")
                    .header("Accept", "application/json, text/plain, */*")
                    .header("Origin", "https://journal.top-academy.ru")
                    .header("Referer", "https://journal.top-academy.ru/")
                    .header("User-Agent", USER_AGENT)
                    .post(payload.toString().toRequestBody(jsonMedia))
                    .build()

                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(
                            UnauthorizedException("Не удалось обновить сессию (${response.code}).")
                        )
                    }
                    val json = JSONObject(body)
                    val newAccess = json.optString("access_token").ifBlank {
                        return@withContext Result.failure(
                            UnauthorizedException("Сервер не вернул новый access_token.")
                        )
                    }
                    val newRefresh = json.optString("refresh_token")
                        .takeIf { it.isNotBlank() } ?: refreshToken
                    Result.success(AuthResult(accessToken = newAccess, refreshToken = newRefresh))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun authedGet(path: String, token: String): Result<String> {
        return try {
            val request = Request.Builder()
                .url("$baseUrl$path")
                .header("Accept", "application/json, text/plain, */*")
                .header("Authorization", "Bearer $token")
                .header("Origin", "https://journal.top-academy.ru")
                .header("Referer", "https://journal.top-academy.ru/")
                .header("User-Agent", USER_AGENT)
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (response.code == 401) {
                    return Result.failure(UnauthorizedException())
                }
                if (!response.isSuccessful) {
                    return Result.failure(IllegalStateException("API error ${response.code} on $path"))
                }
                Result.success(body)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getProfile(token: String): Result<StudentProfile> =
        withContext(Dispatchers.IO) {
            val body = authedGet("/settings/user-info", token).getOrElse { return@withContext Result.failure(it) }
            runCatching {
                val profile = MsApiParser.parseProfile(
                    json = JSONObject(body),
                    averageGrade = cachedAverageGrade,
                    attendancePercent = cachedAttendancePercent,
                    rankInGroup = cachedRankInGroup,
                    groupSize = cachedGroupSize
                )
                cachedStudentId = profile.id
                cachedCoins = profile.topCoins
                cachedDiamonds = profile.diamonds
                cachedAchievesCount = JSONObject(body).optInt("achieves_count", 0)
                profile
            }
        }

    override suspend fun getSchedule(
        token: String,
        dateStart: String,
        dateEnd: String
    ): Result<List<StudentLesson>> = withContext(Dispatchers.IO) {
        val body = authedGet(
            "/schedule/operations/get-by-date-range?date_start=$dateStart&date_end=$dateEnd",
            token
        ).getOrElse { return@withContext Result.failure(it) }
        runCatching { MsApiParser.parseSchedule(JSONArray(body)) }
    }

    override suspend fun getHomework(token: String): Result<List<HomeworkItem>> =
        withContext(Dispatchers.IO) {
            // Collect homework across active, overdue, submitted, and checked buckets.
            val all = linkedMapOf<String, HomeworkItem>()
            val statuses = listOf(1, 2, 3, 0, 4)
            var anySuccess = false
            for (st in statuses) {
                val res = authedGet("/homework/operations/list?page=1&status=$st&type=0", token)
                if (res.isSuccess) {
                    anySuccess = true
                    runCatching {
                        val parsed = MsApiParser.parseHomeworkList(JSONArray(res.getOrThrow()), fallbackStatus = st)
                        parsed.forEach { all[it.id] = it }
                    }
                }
            }
            if (!anySuccess) {
                // Fallback without query parameters
                val fallback = authedGet("/homework/operations/list", token)
                    .getOrElse { return@withContext Result.failure(it) }
                return@withContext runCatching { MsApiParser.parseHomeworkList(JSONArray(fallback), fallbackStatus = null) }
            }
            Result.success(all.values.toList())
        }

    override suspend fun getGrades(token: String): Result<List<GradeRecord>> =
        withContext(Dispatchers.IO) {
            val body = authedGet("/progress/operations/student-visits", token)
                .getOrElse { return@withContext Result.failure(it) }
            runCatching {
                val records = MsApiParser.parseGrades(JSONArray(body))
                if (records.isNotEmpty()) {
                    cachedAverageGrade = records.map { it.value }.average()
                }
                records
            }
        }

    override suspend fun getAttendance(token: String): Result<AttendanceStats> =
        withContext(Dispatchers.IO) {
            val statJson = authedGet("/dashboard/progress/attendance-statistic", token)
                .getOrNull()?.let { runCatching { JSONObject(it) }.getOrNull() }
            val monthPct = statJson?.takeIf { !it.isNull("statMonth") }?.optInt("statMonth")?.coerceIn(0, 100)

            val visitsBody = authedGet("/progress/operations/student-visits", token)
            if (visitsBody.isSuccess) {
                val stats = runCatching { MsApiParser.parseAttendanceFromVisits(JSONArray(visitsBody.getOrThrow())) }
                    .getOrNull()
                if (stats != null && stats.totalLessons > 0) {
                    cachedAttendancePercent = stats.percent
                    return@withContext Result.success(stats.copy(monthPercent = monthPct))
                }
            }
            if (statJson != null) {
                val pct = statJson.optInt("statTotal", 100).coerceIn(0, 100)
                cachedAttendancePercent = pct
                return@withContext Result.success(
                    AttendanceStats(totalLessons = 100, present = pct, late = 0, absent = 100 - pct, monthPercent = monthPct)
                )
            }
            Result.failure(IllegalStateException("Не удалось загрузить посещаемость"))
        }

    override suspend fun getGamification(token: String): Result<GamificationSummary> =
        withContext(Dispatchers.IO) {
            val leaderBody = authedGet("/dashboard/progress/leader-group", token)
                .getOrElse { return@withContext Result.failure(it) }
            val pointsBody = authedGet("/dashboard/progress/leader-group-points", token).getOrNull()
            val achievesBody = authedGet("/profile/statistic/student-achievements", token).getOrNull()
            runCatching {
                val summary = MsApiParser.parseGamification(
                    leaderboardJson = JSONArray(leaderBody),
                    pointsJson = pointsBody?.let { JSONObject(it) },
                    currentStudentId = cachedStudentId,
                    topCoins = cachedCoins,
                    diamonds = cachedDiamonds,
                    achievesCount = cachedAchievesCount,
                    achievementsJson = achievesBody?.let { runCatching { JSONArray(it) }.getOrNull() }
                )
                cachedRankInGroup = summary.rankInGroup
                cachedGroupSize = summary.groupSize
                summary
            }
        }

    override suspend fun changeCurrentGroup(token: String, groupId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val gid = groupId.toIntOrNull()
                ?: return@withContext Result.failure(IllegalArgumentException("Некорректный id группы"))
            try {
                val payload = JSONObject().put("id_tgroups", gid)
                val request = Request.Builder()
                    .url("$baseUrl/settings/change-current-group")
                    .header("Accept", "application/json, text/plain, */*")
                    .header("Authorization", "Bearer $token")
                    .header("Origin", "https://journal.top-academy.ru")
                    .header("Referer", "https://journal.top-academy.ru/")
                    .header("User-Agent", USER_AGENT)
                    .post(payload.toString().toRequestBody(jsonMedia))
                    .build()
                client.newCall(request).execute().use { response ->
                    if (response.code == 401) return@withContext Result.failure(UnauthorizedException())
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("Не удалось сменить группу (${response.code})")
                        )
                    }
                    Result.success(Unit)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    companion object {
        // Public web client application_key from https://journal.top-academy.ru
        const val DEFAULT_APPLICATION_KEY =
            "6a56a5df2667e65aab73ce76d1dd737f7d1faef9c52e8b8c55ac75f565d8e8a6"
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36"
    }
}

object MsApiParser {
    private const val POINT_TYPE_DIAMOND = 1
    private const val POINT_TYPE_COIN = 2

    fun parseProfile(
        json: JSONObject,
        averageGrade: Double = 0.0,
        attendancePercent: Int = 100,
        rankInGroup: Int = 0,
        groupSize: Int = 0
    ): StudentProfile {
        val currentGroupId = json.optInt("current_group_id", -1)
        val groupsArr = json.optJSONArray("groups") ?: JSONArray()
        val branches = mutableListOf<BranchInfo>()
        var currentGroupName = ""
        for (i in 0 until groupsArr.length()) {
            val g = groupsArr.optJSONObject(i) ?: continue
            val gId = g.optInt("id", i).toString()
            val gName = g.optString("name", "Группа")
            if (g.optInt("id", -2) == currentGroupId || g.optBoolean("is_primary", false)) {
                currentGroupName = gName
            }
            branches += BranchInfo(id = gId, name = gName, groupName = gName)
        }
        if (currentGroupName.isBlank()) {
            currentGroupName = branches.firstOrNull()?.groupName ?: "Группа"
        }

        var coins = 0
        var diamonds = 0
        val pointsArr = json.optJSONArray("gaming_points") ?: JSONArray()
        for (i in 0 until pointsArr.length()) {
            val p = pointsArr.optJSONObject(i) ?: continue
            when (p.optInt("new_gaming_point_types__id", -1)) {
                POINT_TYPE_DIAMOND -> diamonds += p.optInt("points", 0)
                POINT_TYPE_COIN -> coins += p.optInt("points", 0)
            }
        }

        val photoRaw = json.optString("photo").takeIf { it.isNotBlank() && it != "null" }

        return StudentProfile(
            id = json.optInt("student_id", 0).toString(),
            fullName = json.optString("full_name", "Ученик"),
            groupName = currentGroupName,
            streamName = json.optString("stream_name", ""),
            branches = branches,
            activeBranchId = if (currentGroupId > 0) currentGroupId.toString() else "all",
            averageGrade = averageGrade,
            attendancePercent = attendancePercent,
            topCoins = coins,
            diamonds = diamonds,
            rankInGroup = rankInGroup,
            groupSize = groupSize,
            photoUrl = photoRaw
        )
    }

    fun parseSchedule(arr: JSONArray): List<StudentLesson> {
        val result = mutableListOf<StudentLesson>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val date = o.optString("date").take(10)
            val start = o.optString("started_at").take(5)
            val end = o.optString("finished_at").take(5)
            val num = o.optInt("lesson", i + 1)
            val subject = o.optString("subject_name", "Занятие")
            val teacher = o.optString("teacher_name", "")
            val room = o.optString("room_name", "")
            val isOnline = room.contains("онлайн", ignoreCase = true) || room.contains("online", ignoreCase = true)
            result += StudentLesson(
                id = "${date}_${num}_${subject.hashCode()}",
                date = date,
                number = num,
                startTime = start,
                endTime = end,
                subject = subject,
                topic = o.optString("comment", ""),
                teacherName = teacher,
                room = room.ifBlank { if (isOnline) "Онлайн" else "—" },
                branchId = "main",
                branchName = "Академия TOP"
            )
        }
        return result.sortedWith(compareBy({ it.date }, { it.startTime }))
    }

    fun parseHomeworkList(arr: JSONArray, fallbackStatus: Int?): List<HomeworkItem> {
        val items = mutableListOf<HomeworkItem>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optInt("id", i).toString()
            val stud = o.optJSONObject("homework_stud")
            val mark = stud?.takeIf { !it.isNull("mark") }?.optInt("mark")
            val rawStatus = if (o.has("status") && !o.isNull("status")) o.optInt("status") else (fallbackStatus ?: 3)
            val due = o.optString("completion_time").ifBlank { o.optString("overdue_time") }.take(10)
            val isPastDue = runCatching {
                due.length == 10 && LocalDate.parse(due).isBefore(LocalDate.now())
            }.getOrDefault(false)
            val status = when {
                mark != null && mark > 0 -> HomeworkStatus.CHECKED
                rawStatus == 1 -> HomeworkStatus.CHECKED
                rawStatus == 2 -> HomeworkStatus.SUBMITTED
                rawStatus == 0 -> HomeworkStatus.OVERDUE
                stud != null -> HomeworkStatus.SUBMITTED
                isPastDue -> HomeworkStatus.OVERDUE
                else -> HomeworkStatus.ASSIGNED
            }
            val filePath = o.optString("file_path").takeIf { it.isNotBlank() && it != "null" }
            val rawFileName = o.optString("filename").takeIf { it.isNotBlank() && it != "null" }
            val derivedFileName = rawFileName ?: filePath?.let { path ->
                runCatching {
                    java.net.URLDecoder.decode(path.substringBefore("?").substringAfterLast("/"), "UTF-8")
                }.getOrNull()?.takeIf { it.isNotBlank() }
            }
            val attachments = if (filePath != null) {
                listOf(HomeworkAttachment(name = derivedFileName ?: "Файл задания", url = filePath))
            } else {
                emptyList()
            }
            val teacherComment = o.optJSONObject("homework_comment")?.optString("text_comment")
                ?.takeIf { it.isNotBlank() && it != "null" }
            val theme = o.optString("theme", "").takeIf { it.isNotBlank() && it != "null" }.orEmpty()
            val description = o.optString("comment", "").takeIf { it.isNotBlank() && it != "null" }.orEmpty()
            val title = theme.ifBlank { description.take(80) }.ifBlank { "Домашнее задание" }
            val teacher = o.optString("fio_teach", "").takeIf { it.isNotBlank() && it != "null" }
                ?: o.optString("name_teach", "").takeIf { it.isNotBlank() && it != "null" }.orEmpty()

            items += HomeworkItem(
                id = id,
                subject = o.optString("name_spec", "Предмет"),
                title = title,
                description = description,
                assignedDate = o.optString("creation_time", due).take(10),
                dueDate = due,
                status = status,
                grade = mark,
                maxGrade = 12,
                teacherComment = teacherComment,
                teacherName = teacher,
                attachments = attachments
            )
        }
        return items
    }

    fun parseGrades(arr: JSONArray): List<GradeRecord> {
        val markFields = listOf(
            "class_work_mark" to "На паре",
            "home_work_mark" to "ДЗ",
            "control_work_mark" to "Контрольная",
            "lab_work_mark" to "Лаб. работа",
            "practical_work_mark" to "Практика",
            "final_work_mark" to "Итоговая"
        )
        // Detect whether the student's group uses a 5-point or 12-point scale.
        var maxObserved = 0
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            for ((field, _) in markFields) {
                if (!o.isNull(field)) {
                    val v = o.optInt(field, -1)
                    if (v > maxObserved) maxObserved = v
                }
            }
        }
        val detectedMaxScale = if (maxObserved in 1..5) 5 else 12

        val result = mutableListOf<GradeRecord>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val date = o.optString("date_visit").take(10)
            val subject = o.optString("spec_name", "Предмет")
            val teacher = o.optString("teacher_name", "")
            val theme = o.optString("lesson_theme").takeIf { it.isNotBlank() && it != "null" }

            for ((field, label) in markFields) {
                if (!o.isNull(field)) {
                    val v = o.optInt(field, -1)
                    if (v > 0) {
                        result += GradeRecord(
                            id = "${date}_${i}_$field",
                            date = date,
                            subject = subject,
                            type = label,
                            value = v,
                            maxValue = detectedMaxScale,
                            teacherName = teacher,
                            comment = theme
                        )
                    }
                }
            }
        }
        return result.sortedByDescending { it.date }
    }

    fun parseAttendanceFromVisits(arr: JSONArray): AttendanceStats {
        var total = 0
        var present = 0
        var late = 0
        var absent = 0
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.isNull("status_was")) continue
            total++
            when (o.optInt("status_was", -1)) {
                1 -> present++
                2 -> late++
                0 -> absent++
                else -> present++
            }
        }
        return AttendanceStats(totalLessons = total, present = present, late = late, absent = absent)
    }

    fun parseGamification(
        leaderboardJson: JSONArray,
        pointsJson: JSONObject?,
        currentStudentId: String?,
        topCoins: Int,
        diamonds: Int,
        achievesCount: Int,
        achievementsJson: JSONArray? = null
    ): GamificationSummary {
        val entries = mutableListOf<LeaderboardEntry>()
        var myPoints = 0
        var myRank = pointsJson?.optInt("studentPosition", 0) ?: 0
        for (i in 0 until leaderboardJson.length()) {
            val o = leaderboardJson.optJSONObject(i) ?: continue
            val id = o.optInt("id", -1).toString()
            val pos = o.optInt("position", i + 1)
            val amt = o.optInt("amount", 0)
            val isMe = currentStudentId != null && id == currentStudentId
            if (isMe) {
                myPoints = amt
                if (myRank <= 0) myRank = pos
            }
            entries += LeaderboardEntry(
                rank = pos,
                studentName = o.optString("full_name", "Ученик"),
                points = amt,
                isCurrentUser = isMe
            )
        }
        val groupSize = pointsJson?.optInt("totalCount", entries.size) ?: entries.size
        val achievements = mutableListOf<AchievementItem>()
        if (achievementsJson != null && achievementsJson.length() > 0) {
            for (i in 0 until achievementsJson.length()) {
                val a = achievementsJson.optJSONObject(i) ?: continue
                val key = a.optString("translate_key", "ach_${i + 1}")
                val isActive = a.optBoolean("is_active", false)
                val pts = a.optJSONArray("achieve_points")
                val niceTitle = key.replace("_", " ").replace("-", " ")
                    .replaceFirstChar { it.uppercase() }
                achievements += AchievementItem(
                    id = a.optInt("id", i).toString(),
                    title = niceTitle,
                    description = if (isActive) "Достижение получено" else "В процессе",
                    unlocked = isActive,
                    progressText = if (pts != null && pts.length() > 0) "${pts.length()} ур." else if (isActive) "✓" else "—"
                )
            }
        } else if (achievesCount > 0) {
            achievements += AchievementItem(
                id = "achieves-total",
                title = "Получено достижений",
                description = "Данные синхронизированы из journal.top-academy.ru",
                unlocked = true,
                progressText = "$achievesCount шт."
            )
        }
        return GamificationSummary(
            topCoins = topCoins,
            diamonds = diamonds,
            totalPoints = myPoints,
            rankInGroup = myRank,
            groupSize = groupSize,
            leaderboard = entries.sortedBy { it.rank },
            achievements = achievements.sortedByDescending { it.unlocked }
        )
    }
}

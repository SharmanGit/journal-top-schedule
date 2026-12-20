package ru.topacademy.journal.data.network

import kotlinx.coroutines.delay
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
import java.time.format.DateTimeFormatter

/**
 * Built-in mock implementation with realistic Russian student data so every screen
 * can be previewed and tested before real msapi.top-academy.ru HAR captures are wired in.
 */
class MockJournalApiClient : JournalApiClient {
    private val fmt = DateTimeFormatter.ISO_LOCAL_DATE

    private val branches = listOf(
        BranchInfo("main", "Академия TOP (Центр)", "П-23-1", "Europe/Moscow"),
        BranchInfo("online", "Онлайн-кампус", "П-23-1 ОНЛ", "Europe/Moscow")
    )

    private val demoProfile = StudentProfile(
        id = "student-101",
        fullName = "Алексей Соколов",
        groupName = "П-23-1",
        streamName = "Разработка ПО (2025–2026)",
        branches = branches,
        activeBranchId = "main",
        averageGrade = 10.6,
        attendancePercent = 94,
        topCoins = 1280,
        diamonds = 47,
        rankInGroup = 3,
        groupSize = 18
    )

    override suspend fun login(username: String, password: String): Result<AuthResult> {
        delay(350)
        return Result.success(
            AuthResult(
                accessToken = "mock-token-${username.ifBlank { "student" }}",
                profile = demoProfile
            )
        )
    }

    override suspend fun getProfile(token: String): Result<StudentProfile> {
        delay(150)
        return Result.success(demoProfile)
    }

    override suspend fun getSchedule(
        token: String,
        dateStart: String,
        dateEnd: String
    ): Result<List<StudentLesson>> {
        delay(200)
        val start = runCatching { LocalDate.parse(dateStart, fmt) }.getOrElse { LocalDate.now() }
        val end = runCatching { LocalDate.parse(dateEnd, fmt) }.getOrElse { start.plusDays(6) }
        val lessons = mutableListOf<StudentLesson>()
        val today = LocalDate.now()

        var cursor = start
        while (!cursor.isAfter(end)) {
            val d = cursor.format(fmt)
            val isPast = cursor.isBefore(today)
            when (cursor.dayOfWeek.value) {
                1, 3, 5 -> {
                    lessons += StudentLesson(
                        id = "l-$d-1",
                        date = d,
                        number = 1,
                        startTime = "09:30",
                        endTime = "10:50",
                        subject = "Разработка на Kotlin и Android",
                        topic = "Jetpack Compose: состояния и навигация",
                        teacherName = "Иванов Д.А.",
                        room = "Ауд. 304",
                        branchId = "main",
                        branchName = "Академия TOP (Центр)",
                        classworkGrade = if (isPast) 11 else null,
                        attendanceMark = if (isPast) "П" else null
                    )
                    lessons += StudentLesson(
                        id = "l-$d-2",
                        date = d,
                        number = 2,
                        startTime = "11:05",
                        endTime = "12:25",
                        subject = "Базы данных (SQL)",
                        topic = "Индексы, JOIN и оптимизация запросов",
                        teacherName = "Петрова Е.В.",
                        room = "Ауд. 211",
                        branchId = "main",
                        branchName = "Академия TOP (Центр)",
                        classworkGrade = if (isPast) 10 else null,
                        homeworkGrade = if (isPast) 12 else null,
                        attendanceMark = if (isPast) "П" else null
                    )
                    lessons += StudentLesson(
                        id = "l-$d-3",
                        date = d,
                        number = 3,
                        startTime = "13:00",
                        endTime = "14:20",
                        subject = "Английский для IT",
                        topic = "Code Review Vocabulary",
                        teacherName = "Смирнова О.И.",
                        room = "Онлайн",
                        branchId = "online",
                        branchName = "Онлайн-кампус",
                        onlineUrl = "https://meet.top-academy.ru/room/p23-eng",
                        attendanceMark = if (isPast) "П" else null
                    )
                }
                2, 4 -> {
                    lessons += StudentLesson(
                        id = "l-$d-1",
                        date = d,
                        number = 1,
                        startTime = "10:00",
                        endTime = "11:20",
                        subject = "UI/UX и Figma",
                        topic = "Компоненты, автолейаут и дизайн-токены",
                        teacherName = "Козлова А.Н.",
                        room = "Ауд. 108",
                        branchId = "main",
                        branchName = "Академия TOP (Центр)",
                        classworkGrade = if (isPast) 12 else null,
                        attendanceMark = if (isPast) "П" else null
                    )
                    lessons += StudentLesson(
                        id = "l-$d-2",
                        date = d,
                        number = 2,
                        startTime = "11:35",
                        endTime = "12:55",
                        subject = "Алгоритмы и структуры данных",
                        topic = "Графы: обход в ширину и глубину",
                        teacherName = "Морозов С.К.",
                        room = "Ауд. 304",
                        branchId = "main",
                        branchName = "Академия TOP (Центр)",
                        classworkGrade = if (isPast) 9 else null,
                        attendanceMark = if (isPast) "О" else null
                    )
                }
                6 -> {
                    lessons += StudentLesson(
                        id = "l-$d-1",
                        date = d,
                        number = 1,
                        startTime = "12:00",
                        endTime = "13:20",
                        subject = "Проектный практикум",
                        topic = "Демо-спринт командного приложения",
                        teacherName = "Иванов Д.А.",
                        room = "Онлайн",
                        branchId = "online",
                        branchName = "Онлайн-кампус",
                        onlineUrl = "https://meet.top-academy.ru/room/p23-demo"
                    )
                }
            }
            cursor = cursor.plusDays(1)
        }
        return Result.success(lessons)
    }

    override suspend fun getHomework(token: String): Result<List<HomeworkItem>> {
        delay(150)
        val today = LocalDate.now()
        return Result.success(
            listOf(
                HomeworkItem(
                    id = "hw-1",
                    subject = "Разработка на Kotlin и Android",
                    title = "Экран списка задач с LazyColumn",
                    description = "Сделать экран с фильтрацией по статусу, сохранением в Room и пустым состоянием.",
                    assignedDate = today.minusDays(4).format(fmt),
                    dueDate = today.plusDays(1).format(fmt),
                    status = HomeworkStatus.ASSIGNED,
                    teacherName = "Иванов Д.А.",
                    attachments = listOf(
                        HomeworkAttachment("ТЗ_LazyColumn.pdf", "https://journal.top-academy.ru/files/tz-lazycolumn.pdf"),
                        HomeworkAttachment("Макет_Figma.txt", "https://journal.top-academy.ru/files/figma-link.txt")
                    )
                ),
                HomeworkItem(
                    id = "hw-2",
                    subject = "Базы данных (SQL)",
                    title = "Запросы с JOIN и подзапросами",
                    description = "Выполнить 8 запросов к учебной схеме магазина и приложить SQL-скрипт.",
                    assignedDate = today.minusDays(6).format(fmt),
                    dueDate = today.minusDays(1).format(fmt),
                    status = HomeworkStatus.OVERDUE,
                    teacherName = "Петрова Е.В.",
                    attachments = listOf(
                        HomeworkAttachment("schema.sql", "https://journal.top-academy.ru/files/schema.sql")
                    )
                ),
                HomeworkItem(
                    id = "hw-3",
                    subject = "UI/UX и Figma",
                    title = "Прототип карточки курса",
                    description = "Собрать светлый и тёмный вариант карточки с использованием Variables.",
                    assignedDate = today.minusDays(5).format(fmt),
                    dueDate = today.plusDays(2).format(fmt),
                    status = HomeworkStatus.SUBMITTED,
                    teacherName = "Козлова А.Н."
                ),
                HomeworkItem(
                    id = "hw-4",
                    subject = "Алгоритмы и структуры данных",
                    title = "BFS на матрице лабиринта",
                    description = "Найти кратчайший путь между точками S и E.",
                    assignedDate = today.minusDays(10).format(fmt),
                    dueDate = today.minusDays(3).format(fmt),
                    status = HomeworkStatus.CHECKED,
                    grade = 11,
                    maxGrade = 12,
                    teacherComment = "Отличное решение! Небольшое замечание: вынеси проверку границ в отдельную функцию.",
                    teacherName = "Морозов С.К."
                )
            )
        )
    }

    override suspend fun getGrades(token: String): Result<List<GradeRecord>> {
        delay(120)
        val today = LocalDate.now()
        return Result.success(
            listOf(
                GradeRecord("g-1", today.minusDays(1).format(fmt), "Разработка на Kotlin и Android", "На паре", 11, 12, "Иванов Д.А.", "Активная работа"),
                GradeRecord("g-2", today.minusDays(2).format(fmt), "Базы данных (SQL)", "ДЗ", 12, 12, "Петрова Е.В.", "Без ошибок"),
                GradeRecord("g-3", today.minusDays(3).format(fmt), "Алгоритмы и структуры данных", "ДЗ", 11, 12, "Морозов С.К."),
                GradeRecord("g-4", today.minusDays(4).format(fmt), "UI/UX и Figma", "Контрольная", 12, 12, "Козлова А.Н.", "Чистая сетка и иерархия"),
                GradeRecord("g-5", today.minusDays(6).format(fmt), "Английский для IT", "На паре", 9, 12, "Смирнова О.И."),
                GradeRecord("g-6", today.minusDays(8).format(fmt), "Разработка на Kotlin и Android", "Контрольная", 10, 12, "Иванов Д.А.")
            )
        )
    }

    override suspend fun getAttendance(token: String): Result<AttendanceStats> {
        delay(100)
        return Result.success(
            AttendanceStats(totalLessons = 48, present = 42, late = 3, absent = 3, monthPercent = 96)
        )
    }

    override suspend fun getGamification(token: String): Result<GamificationSummary> {
        delay(120)
        return Result.success(
            GamificationSummary(
                topCoins = 1280,
                diamonds = 47,
                totalPoints = 3420,
                rankInGroup = 3,
                groupSize = 18,
                leaderboard = listOf(
                    LeaderboardEntry(1, "Мария Волкова", 3890),
                    LeaderboardEntry(2, "Дмитрий Орлов", 3610),
                    LeaderboardEntry(3, "Алексей Соколов", 3420, isCurrentUser = true),
                    LeaderboardEntry(4, "Екатерина Новикова", 3180),
                    LeaderboardEntry(5, "Никита Фёдоров", 2950)
                ),
                achievements = listOf(
                    AchievementItem("a-1", "Без опозданий", "10 пар подряд вовремя", unlocked = true, progressText = "10/10"),
                    AchievementItem("a-2", "Мастер ДЗ", "Сдать 15 домашек на 10+", unlocked = true, progressText = "15/15"),
                    AchievementItem("a-3", "Топ-3 группы", "Войти в тройку лидеров потока", unlocked = true, progressText = "3 место"),
                    AchievementItem("a-4", "Марафонец", "30 дней активности в журнале", unlocked = false, progressText = "21/30")
                )
            )
        )
    }
}

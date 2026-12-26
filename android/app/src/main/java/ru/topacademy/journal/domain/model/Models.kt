package ru.topacademy.journal.domain.model

import java.time.ZoneId

data class BranchInfo(
    val id: String,
    val name: String,
    val groupName: String,
    val timeZoneId: String = ZoneId.systemDefault().id
)

enum class ThemeMode {
    SYSTEM,
    DARK,
    LIGHT
}

data class StudentProfile(
    val id: String,
    val fullName: String,
    val groupName: String,
    val streamName: String,
    val branches: List<BranchInfo>,
    val activeBranchId: String,
    val averageGrade: Double,
    val attendancePercent: Int,
    val topCoins: Int,
    val diamonds: Int,
    val rankInGroup: Int,
    val groupSize: Int,
    val photoUrl: String? = null
)

enum class LessonStatus {
    DONE,
    LIVE,
    NEXT,
    UPCOMING
}

data class StudentLesson(
    val id: String,
    val date: String, // YYYY-MM-DD
    val number: Int,
    val startTime: String, // HH:mm
    val endTime: String, // HH:mm
    val subject: String,
    val topic: String,
    val teacherName: String,
    val room: String,
    val branchId: String,
    val branchName: String,
    val timeZoneId: String = ZoneId.systemDefault().id,
    val onlineUrl: String? = null,
    val classworkGrade: Int? = null,
    val homeworkGrade: Int? = null,
    val attendanceMark: String? = null // "П" / "Н" / "О" / null
)

enum class HomeworkStatus {
    ASSIGNED,
    SUBMITTED,
    CHECKED,
    OVERDUE
}

data class HomeworkAttachment(
    val name: String,
    val url: String
)

data class HomeworkItem(
    val id: String,
    val subject: String,
    val title: String,
    val description: String,
    val assignedDate: String, // YYYY-MM-DD
    val dueDate: String, // YYYY-MM-DD
    val status: HomeworkStatus,
    val grade: Int? = null,
    val maxGrade: Int = 12,
    val teacherComment: String? = null,
    val teacherName: String,
    val attachments: List<HomeworkAttachment> = emptyList()
)

data class GradeRecord(
    val id: String,
    val date: String, // YYYY-MM-DD
    val subject: String,
    val type: String, // "На паре" / "ДЗ" / "Контрольная" / "Экзамен"
    val value: Int,
    val maxValue: Int = 12,
    val teacherName: String,
    val comment: String? = null
)

data class AttendanceStats(
    val totalLessons: Int,
    val present: Int,
    val late: Int,
    val absent: Int,
    val monthPercent: Int? = null
) {
    val percent: Int
        get() = if (totalLessons == 0) 100 else ((present + late) * 100) / totalLessons
}

data class LeaderboardEntry(
    val rank: Int,
    val studentName: String,
    val points: Int,
    val isCurrentUser: Boolean = false
)

data class AchievementItem(
    val id: String,
    val title: String,
    val description: String,
    val unlocked: Boolean,
    val progressText: String
)

data class GamificationSummary(
    val topCoins: Int,
    val diamonds: Int,
    val totalPoints: Int,
    val rankInGroup: Int,
    val groupSize: Int,
    val leaderboard: List<LeaderboardEntry>,
    val achievements: List<AchievementItem>
)

data class CalendarOption(
    val id: Long,
    val displayName: String,
    val accountName: String
)

data class AppUpdateInfo(
    val latestVersion: String,
    val releaseUrl: String,
    val notes: String
)

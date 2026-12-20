package ru.topacademy.journal.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import ru.topacademy.journal.data.network.JournalSessionManager
import ru.topacademy.journal.data.repository.JournalRepository
import ru.topacademy.journal.domain.util.ReminderHelper
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class UpcomingLessonWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val session = JournalSessionManager(applicationContext)
        if (!session.isLoggedIn || !session.lessonRemindersEnabled) return Result.success()

        val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val lessons = JournalRepository(applicationContext).getSchedule(today, today).getOrNull()
            ?: return Result.success()

        val soon = ReminderHelper.findStartingSoonLessons(lessons)
        soon.forEach { (lesson, mins) ->
            NotificationHelper.show(
                context = applicationContext,
                channelId = NotificationHelper.CHANNEL_LESSONS,
                channelName = "Напоминания о парах",
                notificationId = ("lesson_" + lesson.id).hashCode(),
                title = "Через $mins мин: ${lesson.subject}",
                body = "${lesson.startTime}–${lesson.endTime} • ${lesson.room} • ${lesson.teacherName}"
            )
        }
        return Result.success()
    }
}

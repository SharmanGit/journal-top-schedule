package ru.topacademy.journal.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import ru.topacademy.journal.data.network.JournalSessionManager
import ru.topacademy.journal.data.repository.JournalRepository
import ru.topacademy.journal.domain.util.ReminderHelper

class HomeworkDeadlineWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val session = JournalSessionManager(applicationContext)
        if (!session.isLoggedIn || !session.hwRemindersEnabled) return Result.success()

        val items = JournalRepository(applicationContext).getHomework().getOrNull()
            ?: return Result.retry()

        val dueSoon = ReminderHelper.findDueSoonHomework(items)
        dueSoon.forEach { (hw, daysLeft) ->
            val whenText = when (daysLeft) {
                0L -> "сегодня"
                1L -> "завтра"
                else -> "через $daysLeft дн."
            }
            NotificationHelper.show(
                context = applicationContext,
                channelId = NotificationHelper.CHANNEL_HW,
                channelName = "Дедлайны ДЗ",
                notificationId = hw.id.hashCode(),
                title = "Скоро дедлайн ДЗ ($whenText)",
                body = "${hw.subject}: ${hw.title}",
                targetTab = 1
            )
        }
        return Result.success()
    }
}

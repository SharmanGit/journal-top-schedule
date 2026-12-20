package ru.topacademy.journal.worker

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import ru.topacademy.journal.data.network.JournalSessionManager
import java.util.concurrent.TimeUnit

object ReminderScheduler {
    private const val WORK_HW = "journal_hw_deadline_check"
    private const val WORK_LESSONS = "journal_upcoming_lesson_check"

    fun scheduleAll(context: Context) {
        val session = JournalSessionManager(context)
        val wm = WorkManager.getInstance(context)

        if (session.hwRemindersEnabled) {
            val req = PeriodicWorkRequestBuilder<HomeworkDeadlineWorker>(6, TimeUnit.HOURS).build()
            wm.enqueueUniquePeriodicWork(WORK_HW, ExistingPeriodicWorkPolicy.KEEP, req)
        } else {
            wm.cancelUniqueWork(WORK_HW)
        }

        if (session.lessonRemindersEnabled) {
            val req = PeriodicWorkRequestBuilder<UpcomingLessonWorker>(15, TimeUnit.MINUTES).build()
            wm.enqueueUniquePeriodicWork(WORK_LESSONS, ExistingPeriodicWorkPolicy.KEEP, req)
        } else {
            wm.cancelUniqueWork(WORK_LESSONS)
        }
    }

    fun cancelAll(context: Context) {
        val wm = WorkManager.getInstance(context)
        wm.cancelUniqueWork(WORK_HW)
        wm.cancelUniqueWork(WORK_LESSONS)
    }
}

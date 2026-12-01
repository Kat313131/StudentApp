package com.student.scheduler.reminders

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/**
 * Schedules / cancels the single deadline-reminder WorkManager job for a task.
 * Each task has its own uniquely-named job ("reminder_<id>") so re-saving a
 * task (new due date, marking done, deleting) simply replaces or removes it —
 * this is the "изюминка" (unique feature) required by the assignment.
 */
object ReminderScheduler {

    /** How long before the deadline the reminder should fire. */
    private val LEAD_TIME_MILLIS = TimeUnit.HOURS.toMillis(2)

    fun schedule(context: Context, taskId: Long, dueDateMillis: Long) {
        val fireAt = dueDateMillis - LEAD_TIME_MILLIS
        val delay = fireAt - System.currentTimeMillis()
        if (delay <= 0) {
            // Deadline is already less than 2 hours away (or in the past): don't schedule a stale reminder.
            cancel(context, taskId)
            return
        }

        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(Data.Builder().putLong(ReminderWorker.KEY_TASK_ID, taskId).build())
            .build()

        WorkManager.getInstance(context)
            .enqueueUniqueWork(workName(taskId), ExistingWorkPolicy.REPLACE, request)
    }

    fun cancel(context: Context, taskId: Long) {
        WorkManager.getInstance(context).cancelUniqueWork(workName(taskId))
    }

    private fun workName(taskId: Long) = "reminder_$taskId"
}

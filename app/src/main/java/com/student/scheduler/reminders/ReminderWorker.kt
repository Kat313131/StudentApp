package com.student.scheduler.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.student.scheduler.StudentApplication
import com.student.scheduler.utils.DateFormatting
import com.student.scheduler.utils.NotificationHelper

/**
 * Runs once, at the scheduled reminder time, and posts a notification for a
 * single task — unless the task was completed or deleted in the meantime,
 * in which case it silently does nothing.
 */
class ReminderWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val taskId = inputData.getLong(KEY_TASK_ID, -1L)
        if (taskId <= 0) return Result.failure()

        val app = applicationContext as StudentApplication
        val prefs = app.preferences
        if (!prefs.remindTasks) return Result.success()

        val details = app.taskRepository.getAllTasksOnce().firstOrNull { it.task.id == taskId } ?: return Result.success()
        if (details.task.isDone) return Result.success()

        NotificationHelper.showTaskReminder(
            context = applicationContext,
            taskId = taskId,
            title = details.task.title,
            dueLabel = DateFormatting.dueLabel(details.task.dueDateMillis),
            soundEnabled = prefs.notificationSound
        )
        return Result.success()
    }

    companion object {
        const val KEY_TASK_ID = "task_id"
    }
}

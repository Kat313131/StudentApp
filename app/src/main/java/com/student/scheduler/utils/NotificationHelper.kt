package com.student.scheduler.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

/** Creates the reminders notification channel and posts individual deadline reminders. */
object NotificationHelper {

    const val CHANNEL_ID = "task_reminders"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Напоминания о заданиях",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Уведомления о приближающихся сроках сдачи заданий"
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun showTaskReminder(context: Context, taskId: Long, title: String, dueLabel: String, soundEnabled: Boolean) {
        ensureChannel(context)
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("Дедлайн приближается")
            .setContentText("«$title» — $dueLabel")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
        if (!soundEnabled) {
            builder.setSilent(true)
        }
        NotificationManagerCompat.from(context).notify(taskId.toInt(), builder.build())
    }
}

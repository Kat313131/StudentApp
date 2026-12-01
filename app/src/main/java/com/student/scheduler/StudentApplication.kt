package com.student.scheduler

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.student.scheduler.data.database.AppDatabase
import com.student.scheduler.data.repository.AuthRepository
import com.student.scheduler.data.repository.ScheduleRepository
import com.student.scheduler.data.repository.TaskRepository
import com.student.scheduler.utils.PreferencesManager
import com.student.scheduler.utils.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Application-wide singletons: a long-lived coroutine scope for background
 * database work (seeding, writes) plus the Room database and repositories,
 * built lazily so they are only created once, on first access.
 */
class StudentApplication : Application() {

    val applicationScope = CoroutineScope(SupervisorJob())

    private val database by lazy { AppDatabase.getInstance(this, applicationScope) }

    val scheduleRepository by lazy { ScheduleRepository(database.subjectDao(), database.lessonDao()) }
    val session by lazy { SessionManager(this) }
    val authRepository by lazy { AuthRepository(database.userDao(), database.taskDao()) }
    val taskRepository by lazy { TaskRepository(database.taskDao(), database.tagDao()) { session.userId } }
    val preferences by lazy { PreferencesManager(this) }

    override fun onCreate() {
        super.onCreate()
        // Apply the saved theme before any Activity is created, so there's no visible flash/flicker.
        AppCompatDelegate.setDefaultNightMode(
            if (preferences.darkTheme) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        // Re-schedule reminders for every pending task of the signed-in user (nobody signed in -> nothing), in case WorkManager's jobs were
        // cleared (device reboot without a boot receiver, app data restore, etc.).
        applicationScope.launch {
            if (!preferences.remindTasks) return@launch
            taskRepository.getAllTasksOnce()
                .filter { !it.task.isDone }
                .forEach {
                    com.student.scheduler.reminders.ReminderScheduler.schedule(this@StudentApplication, it.task.id, it.task.dueDateMillis)
                }
        }
    }
}

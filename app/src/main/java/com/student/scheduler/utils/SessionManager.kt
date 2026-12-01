package com.student.scheduler.utils

import android.content.Context
import android.content.SharedPreferences
import com.student.scheduler.data.database.UserEntity
import com.student.scheduler.data.database.UserRole

/**
 * Кто сейчас вошёл в приложение. Сессия переживает перезапуск приложения
 * (пока пользователь сам не нажмёт «Выйти»), пароль здесь не хранится — только id/имя/роль.
 */
class SessionManager(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** id текущего пользователя или [NO_USER], если никто не вошёл. */
    val userId: Long
        get() = prefs.getLong(KEY_USER_ID, NO_USER)

    val isLoggedIn: Boolean
        get() = userId != NO_USER

    val displayName: String
        get() = prefs.getString(KEY_NAME, "").orEmpty()

    val login: String
        get() = prefs.getString(KEY_LOGIN, "").orEmpty()

    val role: UserRole
        get() = UserRole.values().firstOrNull { it.name == prefs.getString(KEY_ROLE, null) } ?: UserRole.USER

    val isAdmin: Boolean
        get() = role == UserRole.ADMIN

    fun start(user: UserEntity) {
        prefs.edit()
            .putLong(KEY_USER_ID, user.id)
            .putString(KEY_NAME, user.displayName)
            .putString(KEY_LOGIN, user.login)
            .putString(KEY_ROLE, user.role)
            .apply()
    }

    fun end() {
        prefs.edit().clear().apply()
    }

    companion object {
        const val NO_USER = -1L
        private const val PREFS_NAME = "student_session"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_NAME = "display_name"
        private const val KEY_LOGIN = "login"
        private const val KEY_ROLE = "role"
    }
}

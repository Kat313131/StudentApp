package com.student.scheduler.data.repository

import androidx.lifecycle.LiveData
import com.student.scheduler.data.database.TaskDao
import com.student.scheduler.data.database.UserDao
import com.student.scheduler.data.database.UserEntity
import com.student.scheduler.data.database.UserRole
import com.student.scheduler.data.database.isAdmin
import com.student.scheduler.utils.PasswordHasher

sealed class AuthResult {
    data class Success(val user: UserEntity) : AuthResult()
    data class Failure(val message: String) : AuthResult()
}

/**
 * Регистрация, вход и управление пользователями (локально, через Room).
 *
 * Правила ролей:
 *  - первый зарегистрированный пользователь становится АДМИНИСТРАТОРОМ (и забирает демо-задания);
 *  - остальные получают роль «Пользователь»;
 *  - администратор может менять роли и удалять других пользователей, но не себя —
 *    поэтому в системе всегда остаётся хотя бы один администратор.
 */
class AuthRepository(
    private val userDao: UserDao,
    private val taskDao: TaskDao
) {

    suspend fun hasUsers(): Boolean = userDao.count() > 0

    suspend fun getUser(id: Long): UserEntity? = userDao.findById(id)

    fun observeUsers(): LiveData<List<UserEntity>> = userDao.observeAll()

    suspend fun register(login: String, displayName: String, password: String): AuthResult {
        val normalizedLogin = normalize(login)
        if (userDao.findByLogin(normalizedLogin) != null) {
            return AuthResult.Failure("Этот логин уже занят")
        }
        val isFirstUser = userDao.count() == 0
        val salt = PasswordHasher.newSalt()
        val id = userDao.insert(
            UserEntity(
                login = normalizedLogin,
                displayName = displayName.trim(),
                passwordHash = PasswordHasher.hash(password, salt),
                salt = salt,
                role = (if (isFirstUser) UserRole.ADMIN else UserRole.USER).name
            )
        )
        if (isFirstUser) taskDao.claimOrphanTasks(id)
        val created = userDao.findById(id) ?: return AuthResult.Failure("Не удалось создать аккаунт")
        return AuthResult.Success(created)
    }

    suspend fun login(login: String, password: String): AuthResult {
        val user = userDao.findByLogin(normalize(login))
        if (user == null) {
            PasswordHasher.hash(password, PasswordHasher.DUMMY_SALT)
            return AuthResult.Failure(INVALID_CREDENTIALS)
        }
        if (!PasswordHasher.verify(password, user.salt, user.passwordHash)) {
            return AuthResult.Failure(INVALID_CREDENTIALS)
        }
        return AuthResult.Success(user)
    }

    /** @return текст ошибки или null, если роль изменена. */
    suspend fun setRole(actorId: Long, targetId: Long, role: UserRole): String? {
        checkAdminAction(actorId, targetId)?.let { return it }
        userDao.setRole(targetId, role.name)
        return null
    }

    /** Удаляет пользователя вместе с его заданиями. @return текст ошибки или null. */
    suspend fun deleteUser(actorId: Long, targetId: Long): String? {
        checkAdminAction(actorId, targetId)?.let { return it }
        taskDao.deleteAllForUser(targetId)
        userDao.deleteById(targetId)
        return null
    }

    /** Права проверяются по БД, а не по закэшированной сессии. */
    private suspend fun checkAdminAction(actorId: Long, targetId: Long): String? {
        val actor = userDao.findById(actorId)
        if (actor == null || !actor.isAdmin()) return "Недостаточно прав"
        if (actorId == targetId) return "Нельзя изменить собственную учётную запись"
        if (userDao.findById(targetId) == null) return "Пользователь не найден"
        return null
    }

    private fun normalize(login: String) = login.trim().lowercase()

    private companion object {
        const val INVALID_CREDENTIALS = "Неверный логин или пароль"
    }
}

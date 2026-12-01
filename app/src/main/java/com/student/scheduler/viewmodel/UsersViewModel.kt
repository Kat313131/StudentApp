package com.student.scheduler.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.viewModelScope
import com.student.scheduler.StudentApplication
import com.student.scheduler.data.database.UserEntity
import com.student.scheduler.data.database.UserRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Backs the admin-only "Пользователи" screen. Права дополнительно проверяются в AuthRepository. */
class UsersViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as StudentApplication
    private val authRepository = app.authRepository

    val currentUserId: Long = app.session.userId
    val users: LiveData<List<UserEntity>> = authRepository.observeUsers()

    /** [onDone] получает текст ошибки или null при успехе. */
    fun setRole(targetId: Long, role: UserRole, onDone: (String?) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val error = authRepository.setRole(currentUserId, targetId, role)
            withContext(Dispatchers.Main) { onDone(error) }
        }
    }

    fun deleteUser(targetId: Long, onDone: (String?) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val error = authRepository.deleteUser(currentUserId, targetId)
            withContext(Dispatchers.Main) { onDone(error) }
        }
    }
}

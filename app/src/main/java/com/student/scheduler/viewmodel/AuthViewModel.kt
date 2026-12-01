package com.student.scheduler.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.student.scheduler.StudentApplication
import com.student.scheduler.data.repository.AuthResult
import com.student.scheduler.reminders.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Backs the login / registration screen: validation, calling AuthRepository, starting the session. */
class AuthViewModel(application: Application) : AndroidViewModel(application) {

    /** Ошибки по полям (null = поле в порядке) + общая ошибка под формой. */
    data class Errors(
        val name: String? = null,
        val login: String? = null,
        val password: String? = null,
        val confirm: String? = null,
        val general: String? = null
    )

    private val app = application as StudentApplication
    private val authRepository = app.authRepository

    private val _registerMode = MutableLiveData(false)
    val registerMode: LiveData<Boolean> = _registerMode

    private val _errors = MutableLiveData(Errors())
    val errors: LiveData<Errors> = _errors

    private val _loading = MutableLiveData(false)
    val loading: LiveData<Boolean> = _loading

    private val _success = MutableLiveData(false)
    val success: LiveData<Boolean> = _success

    /** true — в базе ещё нет ни одного пользователя (первый запуск): остаётся только регистрация. */
    private val _noUsersYet = MutableLiveData(false)
    val noUsersYet: LiveData<Boolean> = _noUsersYet

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val none = !authRepository.hasUsers()
            _noUsersYet.postValue(none)
            if (none) _registerMode.postValue(true)
        }
    }

    fun toggleMode() {
        _registerMode.value = !(_registerMode.value ?: false)
        _errors.value = Errors()
    }

    fun login(login: String, password: String) {
        if (_loading.value == true) return
        val loginError = if (login.isBlank()) "Введите логин" else null
        val passwordError = if (password.isEmpty()) "Введите пароль" else null
        if (loginError != null || passwordError != null) {
            _errors.value = Errors(login = loginError, password = passwordError)
            return
        }
        launchAuth { authRepository.login(login, password) }
    }

    fun register(name: String, login: String, password: String, confirm: String) {
        if (_loading.value == true) return
        val errors = Errors(
            name = if (name.trim().length < 2) "Введите имя (минимум 2 символа)" else null,
            login = if (!LOGIN_REGEX.matches(login.trim())) "3–32 символа: буквы, цифры, точка, _ и -" else null,
            password = if (password.length < MIN_PASSWORD) "Минимум $MIN_PASSWORD символов" else null,
            confirm = if (password != confirm) "Пароли не совпадают" else null
        )
        if (errors.name != null || errors.login != null || errors.password != null || errors.confirm != null) {
            _errors.value = errors
            return
        }
        launchAuth { authRepository.register(login, name, password) }
    }

    private fun launchAuth(action: suspend () -> AuthResult) {
        _loading.value = true
        _errors.value = Errors()
        viewModelScope.launch(Dispatchers.IO) {
            when (val result = action()) {
                is AuthResult.Failure -> {
                    _errors.postValue(Errors(general = result.message))
                    _loading.postValue(false)
                }
                is AuthResult.Success -> {
                    // Сначала сессия — репозиторий заданий берёт userId из неё.
                    app.session.start(result.user)
                    if (app.preferences.remindTasks) {
                        app.taskRepository.getAllTasksOnce()
                            .filter { !it.task.isDone }
                            .forEach { ReminderScheduler.schedule(app, it.task.id, it.task.dueDateMillis) }
                    }
                    _success.postValue(true)
                }
            }
        }
    }

    private companion object {
        const val MIN_PASSWORD = 6
        val LOGIN_REGEX = Regex("^[\\p{L}\\p{N}._-]{3,32}$")
    }
}

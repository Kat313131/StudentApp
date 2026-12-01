package com.student.scheduler

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.student.scheduler.viewmodel.AuthViewModel

/**
 * Стартовый экран: вход или регистрация. Если пользователь уже входил
 * (и не нажимал «Выйти»), сразу открывает главный экран.
 */
class LoginActivity : AppCompatActivity() {

    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if ((application as StudentApplication).session.isLoggedIn) {
            openMain()
            return
        }
        setContentView(R.layout.activity_login)

        val textSubtitle = findViewById<TextView>(R.id.text_subtitle)
        val textFirstUserHint = findViewById<TextView>(R.id.text_first_user_hint)
        val layoutName = findViewById<TextInputLayout>(R.id.layout_name)
        val layoutLogin = findViewById<TextInputLayout>(R.id.layout_login)
        val layoutPassword = findViewById<TextInputLayout>(R.id.layout_password)
        val layoutConfirm = findViewById<TextInputLayout>(R.id.layout_confirm)
        val inputName = findViewById<TextInputEditText>(R.id.input_name)
        val inputLogin = findViewById<TextInputEditText>(R.id.input_login)
        val inputPassword = findViewById<TextInputEditText>(R.id.input_password)
        val inputConfirm = findViewById<TextInputEditText>(R.id.input_confirm)
        val textGeneralError = findViewById<TextView>(R.id.text_general_error)
        val buttonSubmit = findViewById<Button>(R.id.button_submit)
        val buttonToggle = findViewById<Button>(R.id.button_toggle_mode)
        val progress = findViewById<ProgressBar>(R.id.progress)

        fun submit() {
            if (viewModel.registerMode.value == true) {
                viewModel.register(
                    name = inputName.text?.toString().orEmpty(),
                    login = inputLogin.text?.toString().orEmpty(),
                    password = inputPassword.text?.toString().orEmpty(),
                    confirm = inputConfirm.text?.toString().orEmpty()
                )
            } else {
                viewModel.login(
                    login = inputLogin.text?.toString().orEmpty(),
                    password = inputPassword.text?.toString().orEmpty()
                )
            }
        }

        buttonSubmit.setOnClickListener { submit() }
        buttonToggle.setOnClickListener { viewModel.toggleMode() }

        // «Готово» на клавиатуре: в режиме входа отправляет форму, при регистрации переходит к подтверждению.
        inputPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId != EditorInfo.IME_ACTION_DONE) return@setOnEditorActionListener false
            if (viewModel.registerMode.value == true) inputConfirm.requestFocus() else submit()
            true
        }
        inputConfirm.setOnEditorActionListener { _, actionId, _ ->
            if (actionId != EditorInfo.IME_ACTION_DONE) return@setOnEditorActionListener false
            submit()
            true
        }

        viewModel.registerMode.observe(this) { register ->
            val visibility = if (register) View.VISIBLE else View.GONE
            layoutName.visibility = visibility
            layoutConfirm.visibility = visibility
            textSubtitle.text = if (register) "Создайте аккаунт, чтобы вести свои задания" else "Войдите, чтобы увидеть свои задания"
            buttonSubmit.text = if (register) "Создать аккаунт" else "Войти"
            buttonToggle.text = if (register) "Уже есть аккаунт? Войти" else "Нет аккаунта? Зарегистрироваться"
        }

        viewModel.noUsersYet.observe(this) { none ->
            textFirstUserHint.visibility = if (none) View.VISIBLE else View.GONE
            // Входить пока не в кого — переключатель режима не нужен.
            buttonToggle.visibility = if (none) View.GONE else View.VISIBLE
        }

        viewModel.errors.observe(this) { e ->
            layoutName.error = e.name
            layoutLogin.error = e.login
            layoutPassword.error = e.password
            layoutConfirm.error = e.confirm
            textGeneralError.text = e.general
            textGeneralError.visibility = if (e.general == null) View.GONE else View.VISIBLE
        }

        viewModel.loading.observe(this) { loading ->
            buttonSubmit.isEnabled = !loading
            progress.visibility = if (loading) View.VISIBLE else View.GONE
        }

        viewModel.success.observe(this) { ok -> if (ok) openMain() }
    }

    private fun openMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}

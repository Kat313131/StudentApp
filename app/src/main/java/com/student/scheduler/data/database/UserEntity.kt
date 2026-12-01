package com.student.scheduler.data.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Роли пользователей. В БД хранится имя константы (строка), поэтому TypeConverter не нужен. */
enum class UserRole(val label: String) {
    USER("Пользователь"),
    ADMIN("Администратор")
}

/**
 * Учётная запись. Пароль в открытом виде не хранится: только соль и PBKDF2-хэш
 * (см. PasswordHasher). Логин всегда хранится в нижнем регистре и уникален.
 */
@Entity(
    tableName = "users",
    indices = [Index(value = ["login"], unique = true)]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val login: String,
    val displayName: String,
    val passwordHash: String,
    val salt: String,
    val role: String = UserRole.USER.name,
    val createdAtMillis: Long = System.currentTimeMillis()
)

fun UserEntity.isAdmin(): Boolean = role == UserRole.ADMIN.name

fun UserEntity.roleLabel(): String = UserRole.values().firstOrNull { it.name == role }?.label ?: UserRole.USER.label

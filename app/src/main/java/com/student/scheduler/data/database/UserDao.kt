package com.student.scheduler.data.database

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface UserDao {

    @Query("SELECT * FROM users WHERE login = :login LIMIT 1")
    suspend fun findByLogin(login: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): UserEntity?

    @Query("SELECT COUNT(*) FROM users")
    suspend fun count(): Int

    /** Администраторы идут первыми ('ADMIN' < 'USER'), дальше по логину. */
    @Query("SELECT * FROM users ORDER BY role ASC, login ASC")
    fun observeAll(): LiveData<List<UserEntity>>

    @Insert
    suspend fun insert(user: UserEntity): Long

    @Query("UPDATE users SET role = :role WHERE id = :id")
    suspend fun setRole(id: Long, role: String)

    @Query("DELETE FROM users WHERE id = :id")
    suspend fun deleteById(id: Long)
}

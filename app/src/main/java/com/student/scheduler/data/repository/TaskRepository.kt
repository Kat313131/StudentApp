package com.student.scheduler.data.repository

import androidx.lifecycle.LiveData
import com.student.scheduler.data.database.TagDao
import com.student.scheduler.data.database.TagEntity
import com.student.scheduler.data.database.TaskDao
import com.student.scheduler.data.database.TaskEntity
import com.student.scheduler.data.database.TaskTagCrossRef
import com.student.scheduler.data.database.TaskWithDetails

/**
 * Single access point for tasks and tags. Implements full CRUD plus the
 * search / filter / sort query used by the Tasks screen (week 8) and the
 * "due soon" query used by Home (week 4) and the reminder worker (week 11).
 */
class TaskRepository(
    private val taskDao: TaskDao,
    private val tagDao: TagDao,
    /** Id вошедшего пользователя; читается в момент обращения, поэтому после смены аккаунта данные не «залипают». */
    private val currentUserId: () -> Long
) {
    fun observeTasks(
        query: String = "",
        subjectId: Long? = null,
        onlyPending: Boolean = false,
        sortMode: Int = 0
    ): LiveData<List<TaskWithDetails>> =
        taskDao.observeFiltered(currentUserId(), query, subjectId, onlyPending, sortMode)

    fun observeTask(taskId: Long): LiveData<TaskWithDetails?> = taskDao.observeById(currentUserId(), taskId)

    fun observeDueBetween(startMillis: Long, endMillis: Long): LiveData<List<TaskWithDetails>> =
        taskDao.observeDueBetween(currentUserId(), startMillis, endMillis)

    fun observeTags(): LiveData<List<TagEntity>> = tagDao.observeAll()

    suspend fun getAllTasksOnce(): List<TaskWithDetails> = taskDao.getAllOnce(currentUserId())

    suspend fun getTags(): List<TagEntity> = tagDao.getAll()

    /** Creates or updates a task, and rewrites its tag links atomically. */
    suspend fun saveTask(task: TaskEntity, tagIds: List<Long>): Long {
        // Владелец всегда — текущий пользователь, что бы ни пришло из формы.
        val owned = task.copy(userId = currentUserId())
        val id = taskDao.insert(owned)
        val effectiveId = if (task.id != 0L) task.id else id
        tagDao.clearTagsForTask(effectiveId)
        if (tagIds.isNotEmpty()) {
            tagDao.addTagsToTask(tagIds.map { TaskTagCrossRef(effectiveId, it) })
        }
        return effectiveId
    }

    suspend fun deleteTask(task: TaskEntity) = taskDao.delete(task)

    suspend fun setDone(taskId: Long, isDone: Boolean) = taskDao.setDone(taskId, isDone)

    suspend fun createTag(name: String, colorIndex: Int): Long =
        tagDao.insert(TagEntity(name = name, colorIndex = colorIndex))
}

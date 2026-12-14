package com.dayglass.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.dayglass.app.data.local.entity.TaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query(
        """
        SELECT * FROM tasks 
        WHERE scheduledDateEpochDay = :epochDay 
        ORDER BY isCompleted ASC, 
                 CASE WHEN scheduledTimeMinutes IS NULL THEN 1 ELSE 0 END ASC, 
                 scheduledTimeMinutes ASC, 
                 sortOrder ASC, 
                 id ASC
        """
    )
    fun observeTasksForDate(epochDay: Long): Flow<List<TaskEntity>>

    @Query(
        """
        SELECT * FROM tasks 
        WHERE scheduledDateEpochDay BETWEEN :startEpochDay AND :endEpochDay 
        ORDER BY scheduledDateEpochDay ASC, 
                 CASE WHEN scheduledTimeMinutes IS NULL THEN 1 ELSE 0 END ASC, 
                 scheduledTimeMinutes ASC, 
                 sortOrder ASC
        """
    )
    fun observeTasksInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<TaskEntity>>

    @Query(
        """
        SELECT * FROM tasks 
        WHERE scheduledDateEpochDay >= :fromEpochDay AND isCompleted = 0
        ORDER BY scheduledDateEpochDay ASC,
                 CASE WHEN scheduledTimeMinutes IS NULL THEN 1 ELSE 0 END ASC,
                 scheduledTimeMinutes ASC
        """
    )
    fun observeUpcomingIncompleteTasks(fromEpochDay: Long): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY scheduledDateEpochDay DESC, createdAtMillis DESC")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY id ASC")
    suspend fun getAllTasks(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTaskById(id: Long): TaskEntity?

    @Query("SELECT * FROM tasks WHERE goalId = :goalId ORDER BY isCompleted ASC, scheduledDateEpochDay ASC")
    suspend fun getTasksForGoal(goalId: Long): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%'")
    suspend fun searchTasks(query: String): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(tasks: List<TaskEntity>)

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Delete
    suspend fun deleteTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTaskById(taskId: Long)

    @Query("DELETE FROM tasks")
    suspend fun deleteAllTasks()
}

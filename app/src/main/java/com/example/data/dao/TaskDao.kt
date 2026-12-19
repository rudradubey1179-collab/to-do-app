package com.example.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.Task
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {

  @Query("SELECT * FROM tasks WHERE targetDate = :date ORDER BY isStarred DESC, isCompleted ASC, priority DESC, id DESC")
  fun getTasksForDate(date: String): Flow<List<Task>>

  @Query("SELECT * FROM tasks WHERE targetDate >= :today ORDER BY targetDate ASC, isStarred DESC, isCompleted ASC, priority DESC")
  fun getFutureTasks(today: String): Flow<List<Task>>

  @Query("SELECT * FROM tasks ORDER BY targetDate DESC, isStarred DESC, isCompleted ASC")
  fun getAllTasks(): Flow<List<Task>>

  @Query("SELECT * FROM tasks ORDER BY id ASC")
  suspend fun getAllTasksList(): List<Task>

  @Query("SELECT * FROM tasks WHERE isStarred = 1 AND isCompleted = 0 ORDER BY targetDate ASC")
  fun getActiveStarredTasks(): Flow<List<Task>>

  @Query("SELECT * FROM tasks WHERE targetDate < :today AND isCompleted = 0 ORDER BY targetDate ASC, priority DESC")
  fun getOverdueTasks(today: String): Flow<List<Task>>

  @Query("UPDATE tasks SET targetDate = :newDate WHERE id IN (:ids)")
  suspend fun rescheduleTasks(ids: List<Long>, newDate: String)

  @Query("SELECT DISTINCT targetDate FROM tasks ORDER BY targetDate DESC")
  fun getAllDistinctDates(): Flow<List<String>>

  @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
  suspend fun getTaskById(id: Long): Task?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTask(task: Task): Long

  @Update
  suspend fun updateTask(task: Task)

  @Query("UPDATE tasks SET isCompleted = :isCompleted, completedAt = :completedAt WHERE id = :id")
  suspend fun updateTaskCompletion(id: Long, isCompleted: Boolean, completedAt: Long?)

  @Query("UPDATE tasks SET isStarred = :isStarred WHERE id = :id")
  suspend fun updateTaskStarred(id: Long, isStarred: Boolean)

  @Query("UPDATE tasks SET focusRemainingSeconds = :remaining, focusTotalSeconds = :total WHERE id = :id")
  suspend fun updateFocusTime(id: Long, remaining: Int, total: Int)

  @Delete
  suspend fun deleteTask(task: Task)

  @Query("DELETE FROM tasks WHERE id = :id")
  suspend fun deleteTaskById(id: Long)
}

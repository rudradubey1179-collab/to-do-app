package com.example.data.repository

import com.example.data.dao.DailyNoteDao
import com.example.data.dao.TaskDao
import com.example.data.model.DailyNote
import com.example.data.model.DailyRecord
import com.example.data.model.MonthlyRecord
import com.example.data.model.ProductivitySummary
import com.example.data.model.SubtaskItem
import com.example.data.model.Task
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

class TaskRepository(
  private val taskDao: TaskDao,
  private val dailyNoteDao: DailyNoteDao
) {
  constructor(
    taskDao: TaskDao,
    dailyNoteDao: DailyNoteDao,
    chapterDao: com.example.data.dao.MasteryNodeDao? = null
  ) : this(taskDao, dailyNoteDao)

  fun getTasksForDate(date: String): Flow<List<Task>> = taskDao.getTasksForDate(date)

  fun getFutureTasks(today: String): Flow<List<Task>> = taskDao.getFutureTasks(today)

  fun getAllTasks(): Flow<List<Task>> = taskDao.getAllTasks()

  fun getActiveStarredTasks(): Flow<List<Task>> = taskDao.getActiveStarredTasks()
 
  fun getOverdueTasks(today: String): Flow<List<Task>> = taskDao.getOverdueTasks(today)

  suspend fun rescheduleTasks(ids: List<Long>, newDate: String) = taskDao.rescheduleTasks(ids, newDate)

  fun getAllDistinctDates(): Flow<List<String>> = taskDao.getAllDistinctDates()

  fun getDailyNote(date: String): Flow<DailyNote?> = dailyNoteDao.getNoteForDate(date)

  suspend fun saveDailyNote(date: String, note: String) {
    dailyNoteDao.saveNote(DailyNote(date = date, note = note.trim()))
  }

  fun getDailyRecords(): Flow<List<DailyRecord>> {
    return taskDao.getAllTasks().map { allTasks ->
      allTasks.groupBy { it.targetDate }
        .map { (date, tasks) ->
          val total = tasks.size
          val completed = tasks.count { it.isCompleted }
          val remaining = total - completed
          val rate = if (total > 0) ((completed.toDouble() / total) * 100).toInt() else 0
          val remainingMins = tasks.filter { !it.isCompleted }.sumOf { it.estimatedMinutes ?: 0 }
          val totalMins = tasks.sumOf { it.estimatedMinutes ?: 0 }

          DailyRecord(
            date = date,
            totalTasks = total,
            completedTasks = completed,
            remainingTasks = remaining,
            completionRate = rate,
            estimatedRemainingMinutes = remainingMins,
            totalEstimatedMinutes = totalMins
          )
        }
        .sortedByDescending { it.date }
    }
  }

  fun getMonthlyRecords(): Flow<List<MonthlyRecord>> {
    return taskDao.getAllTasks().map { allTasks ->
      val currentMonthKey = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"))
      val monthFormatter = DateTimeFormatter.ofPattern("yyyy-MM")
      val displayFormatter = DateTimeFormatter.ofPattern("MMMM yyyy")

      val tasksByMonth = allTasks.groupBy { task ->
        try {
          LocalDate.parse(task.targetDate).format(monthFormatter)
        } catch (e: Exception) {
          currentMonthKey
        }
      }

      val allMonthKeys = (tasksByMonth.keys + currentMonthKey).distinct().sortedDescending()

      allMonthKeys.map { monthKey ->
        val monthTasks = tasksByMonth[monthKey] ?: emptyList()
        val total = monthTasks.size
        val completed = monthTasks.count { it.isCompleted }
        val remaining = total - completed
        val rate = if (total > 0) ((completed.toDouble() / total) * 100).toInt() else 0
        val totalFocusMins = monthTasks.sumOf { it.estimatedMinutes ?: 0 }

        val displayMonth = try {
          val yearMonth = YearMonth.parse(monthKey)
          yearMonth.format(displayFormatter)
        } catch (e: Exception) {
          monthKey
        }

        val dailyRecordsForMonth = monthTasks.groupBy { it.targetDate }
          .map { (date, dTasks) ->
            val dTotal = dTasks.size
            val dCompleted = dTasks.count { it.isCompleted }
            val dRemaining = dTotal - dCompleted
            val dRate = if (dTotal > 0) ((dCompleted.toDouble() / dTotal) * 100).toInt() else 0
            val dEstRemaining = dTasks.filter { !it.isCompleted }.sumOf { it.estimatedMinutes ?: 0 }
            val dEstTotal = dTasks.sumOf { it.estimatedMinutes ?: 0 }

            DailyRecord(
              date = date,
              totalTasks = dTotal,
              completedTasks = dCompleted,
              remainingTasks = dRemaining,
              completionRate = dRate,
              estimatedRemainingMinutes = dEstRemaining,
              totalEstimatedMinutes = dEstTotal
            )
          }
          .sortedByDescending { it.date }

        MonthlyRecord(
          monthKey = monthKey,
          displayMonth = displayMonth,
          isCurrentMonth = monthKey == currentMonthKey,
          totalTasks = total,
          completedTasks = completed,
          remainingTasks = remaining,
          completionRate = rate,
          totalFocusMinutes = totalFocusMins,
          dailyRecords = dailyRecordsForMonth
        )
      }
    }
  }

  fun getProductivitySummary(): Flow<ProductivitySummary> {
    return taskDao.getAllTasks().map { allTasks ->
      val total = allTasks.size
      val completed = allTasks.count { it.isCompleted }
      val remaining = total - completed
      val rate = if (total > 0) ((completed.toDouble() / total) * 100).toInt() else 0
      val totalFocusMins = allTasks.filter { it.isCompleted }.sumOf { it.estimatedMinutes ?: 0 }

      // Calculate streak: consecutive days user has completed their daily task target
      val tasksByDate = allTasks.groupBy { it.targetDate }

      fun isTargetMet(dateStr: String): Boolean {
        val tasks = tasksByDate[dateStr] ?: return false
        return tasks.isNotEmpty() && tasks.all { it.isCompleted }
      }

      val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
      val today = LocalDate.now()
      val todayStr = today.format(formatter)
      val isTodayTargetCompleted = isTargetMet(todayStr)

      var streak = 0
      var checkDate = today

      if (isTodayTargetCompleted) {
        streak++
        checkDate = checkDate.minusDays(1)
      } else {
        // If today's target is in progress, check from yesterday to keep streak active
        checkDate = checkDate.minusDays(1)
      }

      while (isTargetMet(checkDate.format(formatter))) {
        streak++
        checkDate = checkDate.minusDays(1)
      }

      ProductivitySummary(
        totalTasksTracked = total,
        totalCompleted = completed,
        totalRemaining = remaining,
        overallCompletionRate = rate,
        activeDaysStreak = streak,
        totalFocusMinutesSaved = totalFocusMins,
        isTodayTargetCompleted = isTodayTargetCompleted
      )
    }
  }

  suspend fun insertTask(task: Task): Long = taskDao.insertTask(task)

  suspend fun insertTasks(tasks: List<Task>) {
    tasks.forEach { taskDao.insertTask(it) }
  }

  suspend fun updateTask(task: Task) = taskDao.updateTask(task)

  suspend fun toggleTaskCompletion(task: Task) {
    val newStatus = !task.isCompleted
    val completedAt = if (newStatus) System.currentTimeMillis() else null
    taskDao.updateTaskCompletion(task.id, newStatus, completedAt)
  }

  suspend fun toggleTaskStarred(task: Task) {
    val newStarred = !task.isStarred
    taskDao.updateTaskStarred(task.id, newStarred)
  }

  suspend fun rescheduleTask(taskId: Long, newDate: String) {
    val task = taskDao.getTaskById(taskId) ?: return
    taskDao.updateTask(task.copy(targetDate = newDate))
  }

  suspend fun updateSubtasks(taskId: Long, subtasks: List<SubtaskItem>) {
    val task = taskDao.getTaskById(taskId) ?: return
    taskDao.updateTask(task.withUpdatedSubtasks(subtasks))
  }

  suspend fun updateFocusTime(taskId: Long, remaining: Int, total: Int) {
    taskDao.updateFocusTime(taskId, remaining, total)
  }

  suspend fun deleteTask(id: Long) = taskDao.deleteTaskById(id)
}

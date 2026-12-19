package com.example.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class DailyRecord(
  val date: String,
  val totalTasks: Int,
  val completedTasks: Int,
  val remainingTasks: Int,
  val completionRate: Int, // Percentage from 0 to 100
  val estimatedRemainingMinutes: Int = 0,
  val totalEstimatedMinutes: Int = 0
)

@Immutable
data class MonthlyRecord(
  val monthKey: String, // e.g. "2026-10"
  val displayMonth: String, // e.g. "October 2026"
  val isCurrentMonth: Boolean,
  val totalTasks: Int,
  val completedTasks: Int,
  val remainingTasks: Int,
  val completionRate: Int, // Percentage from 0 to 100
  val totalFocusMinutes: Int = 0,
  val dailyRecords: List<DailyRecord> = emptyList()
)

@Immutable
data class ProductivitySummary(
  val totalTasksTracked: Int,
  val totalCompleted: Int,
  val totalRemaining: Int,
  val overallCompletionRate: Int,
  val activeDaysStreak: Int,
  val totalFocusMinutesSaved: Int = 0,
  val isTodayTargetCompleted: Boolean = false
)

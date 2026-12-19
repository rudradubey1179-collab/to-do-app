package com.example.ui.screens

import androidx.compose.runtime.Immutable
import com.example.data.model.Task
import com.example.data.model.TaskCategory
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

enum class DonutTaskMode(val label: String) {
  COMPLETED("Completed Tasks"),
  PENDING("Pending Tasks")
}

enum class DonutTimeRange(val label: String, val days: Long?) {
  DAYS_7("In 7 days", 7L),
  DAYS_30("In 30 days", 30L),
  DAYS_90("In 90 days", 90L),
  ALL_TIME("All time", null)
}

@Immutable
data class ParsedAnalyticsTask(
  val task: Task,
  val targetDate: LocalDate?,
  val completedDate: LocalDate?,
  val focusedMinutes: Int
)

@Immutable
data class IndexedAnalyticsSnapshot(
  val today: LocalDate = LocalDate.now(),
  val totalCompleted: Int = 0,
  val totalPending: Int = 0,
  val completionRatePercent: Int = 0,
  val totalFocusMinutes: Int = 0,
  val planDays: Int = 0,
  val availableYears: List<Int> = listOf(LocalDate.now().year),
  val completedByDate: Map<LocalDate, Int> = emptyMap(),
  val scheduledByDate: Map<LocalDate, Int> = emptyMap(),
  val focusMinutesByDate: Map<LocalDate, Int> = emptyMap(),
  val parsedTasks: List<ParsedAnalyticsTask> = emptyList(),
  val upcomingNext7Days: List<Task> = emptyList()
)

@Immutable
data class HeatmapDayCell(
  val date: LocalDate,
  val inSelectedYear: Boolean,
  val completedCount: Int
)

@Immutable
data class HeatmapMonthMarker(
  val weekIndex: Int,
  val label: String
)

@Immutable
data class AnnualHeatmapData(
  val year: Int,
  val weeks: List<List<HeatmapDayCell>>, // Each week has 7 cells: Sun(0)..Sat(6)
  val monthMarkers: List<HeatmapMonthMarker>,
  val totalCompletedInYear: Int,
  val availableYears: List<Int>
)

@Immutable
data class CategorySlice(
  val category: TaskCategory,
  val count: Int,
  val fraction: Float
)

@Immutable
data class DonutBreakdownData(
  val totalCount: Int,
  val slices: List<CategorySlice>
)

@Immutable
data class WeeklyCompletedData(
  val weekStart: LocalDate, // Sunday
  val weekEnd: LocalDate,   // Saturday
  val rangeLabel: String,   // e.g., "29/11-5/12"
  val dailyCounts: List<Int>, // 7 elements: Sun..Sat
  val dailyDates: List<LocalDate>,
  val totalCompleted: Int,
  val totalScheduled: Int,
  val completionRatePercent: Int?, // null if totalScheduled == 0
  val mostProductiveDayLabel: String? // e.g., "Wed (5)", null if totalCompleted == 0
)

@Immutable
data class WeeklyFocusData(
  val weekStart: LocalDate,
  val weekEnd: LocalDate,
  val rangeLabel: String,
  val dailyMinutes: List<Int>, // 7 elements: Sun..Sat
  val dailyDates: List<LocalDate>,
  val totalMinutes: Int
)

object AnalyticsCalculator {

  private val isoDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
  private val dayMonthFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("d/M")
  private val monthShortLabels = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sept", "Oct", "Nov", "Dec"
  )
  private val dayFullNames = listOf(
    "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"
  )

  fun parseIsoDate(raw: String): LocalDate? {
    return try {
      LocalDate.parse(raw, isoDateFormatter)
    } catch (_: Exception) {
      null
    }
  }

  fun parseTaskDate(task: Task): LocalDate? = parseIsoDate(task.targetDate)

  fun resolveCompletedDate(task: Task, parsedTarget: LocalDate? = parseTaskDate(task)): LocalDate? {
    val completedAt = task.completedAt
    if (completedAt != null && completedAt > 0L) {
      return try {
        Instant.ofEpochMilli(completedAt).atZone(ZoneId.systemDefault()).toLocalDate()
      } catch (_: Exception) {
        parsedTarget
      }
    }
    return parsedTarget
  }

  fun computeFocusedMinutes(task: Task): Int {
    val elapsedSecs = (task.focusTotalSeconds - task.focusRemainingSeconds).coerceAtLeast(0)
    if (elapsedSecs > 0) {
      return ((elapsedSecs + 30) / 60).coerceAtLeast(1)
    }
    return 0
  }

  /**
   * Builds a pre-indexed snapshot ONCE off the main thread whenever tasks change.
   * Subsequent year/mode/range/week switches perform zero date parsing.
   */
  fun buildIndexedSnapshot(
    tasks: List<Task>,
    today: LocalDate = LocalDate.now()
  ): IndexedAnalyticsSnapshot {
    if (tasks.isEmpty()) {
      return IndexedAnalyticsSnapshot(
        today = today,
        availableYears = listOf(today.year)
      )
    }

    val completedByDate = HashMap<LocalDate, Int>(64)
    val scheduledByDate = HashMap<LocalDate, Int>(64)
    val focusMinutesByDate = HashMap<LocalDate, Int>(64)
    val yearsSet = HashSet<Int>(4).apply { add(today.year) }
    val parsedTasks = ArrayList<ParsedAnalyticsTask>(tasks.size)
    val upcomingEnd = today.plusDays(7)
    val upcoming = ArrayList<Task>()

    var totalCompleted = 0
    var totalPending = 0
    var totalFocusMinutes = 0

    for (task in tasks) {
      val target = parseIsoDate(task.targetDate)
      if (target != null) {
        yearsSet.add(target.year)
        scheduledByDate[target] = (scheduledByDate[target] ?: 0) + 1
      }

      val completedDate = if (task.isCompleted) {
        totalCompleted++
        resolveCompletedDate(task, target)?.also { d ->
          yearsSet.add(d.year)
          completedByDate[d] = (completedByDate[d] ?: 0) + 1
        }
      } else {
        totalPending++
        if (target != null && !target.isBefore(today) && !target.isAfter(upcomingEnd)) {
          upcoming.add(task)
        }
        null
      }

      val focusMins = computeFocusedMinutes(task)
      if (focusMins > 0) {
        totalFocusMinutes += focusMins
        val refDate = if (task.isCompleted) completedDate else target
        if (refDate != null) {
          focusMinutesByDate[refDate] = (focusMinutesByDate[refDate] ?: 0) + focusMins
        }
      }

      parsedTasks.add(
        ParsedAnalyticsTask(
          task = task,
          targetDate = target,
          completedDate = completedDate,
          focusedMinutes = focusMins
        )
      )
    }

    upcoming.sortWith(compareBy<Task> { it.targetDate }.thenByDescending { it.isStarred })

    var streak = 0
    var cursor = if (completedByDate.containsKey(today)) today else today.minusDays(1)
    while (completedByDate.containsKey(cursor)) {
      streak++
      cursor = cursor.minusDays(1)
    }
    val planDays = if (streak > 0) streak else completedByDate.size
    val totalAll = totalCompleted + totalPending
    val completionRatePercent = if (totalAll > 0) {
      ((totalCompleted.toDouble() / totalAll.toDouble()) * 100.0).toInt().coerceIn(0, 100)
    } else {
      0
    }

    return IndexedAnalyticsSnapshot(
      today = today,
      totalCompleted = totalCompleted,
      totalPending = totalPending,
      completionRatePercent = completionRatePercent,
      totalFocusMinutes = totalFocusMinutes,
      planDays = planDays,
      availableYears = yearsSet.sortedDescending(),
      completedByDate = completedByDate,
      scheduledByDate = scheduledByDate,
      focusMinutesByDate = focusMinutesByDate,
      parsedTasks = parsedTasks,
      upcomingNext7Days = upcoming
    )
  }

  fun buildAnnualHeatmap(
    snapshot: IndexedAnalyticsSnapshot,
    selectedYear: Int
  ): AnnualHeatmapData {
    val jan1 = LocalDate.of(selectedYear, 1, 1)
    val dec31 = LocalDate.of(selectedYear, 12, 31)
    val gridStart = jan1.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
    val gridEnd = dec31.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY))

    val weeks = ArrayList<List<HeatmapDayCell>>(54)
    val monthMarkers = ArrayList<HeatmapMonthMarker>(12)
    val seenMonths = BooleanArray(13)

    var totalCompletedInYear = 0
    var weekCursor = gridStart
    var weekIdx = 0

    while (!weekCursor.isAfter(gridEnd)) {
      val cells = ArrayList<HeatmapDayCell>(7)
      for (offset in 0..6) {
        val day = weekCursor.plusDays(offset.toLong())
        val inYear = day.year == selectedYear
        if (inYear && day.dayOfMonth <= 7 && !seenMonths[day.monthValue]) {
          seenMonths[day.monthValue] = true
          monthMarkers.add(
            HeatmapMonthMarker(
              weekIndex = weekIdx,
              label = monthShortLabels[day.monthValue - 1]
            )
          )
        }
        val count = if (inYear) (snapshot.completedByDate[day] ?: 0) else 0
        totalCompletedInYear += count
        cells.add(
          HeatmapDayCell(
            date = day,
            inSelectedYear = inYear,
            completedCount = count
          )
        )
      }
      weeks.add(cells)
      weekCursor = weekCursor.plusWeeks(1)
      weekIdx++
    }

    val availableYears = if (selectedYear in snapshot.availableYears) {
      snapshot.availableYears
    } else {
      (snapshot.availableYears + selectedYear).sortedDescending()
    }

    return AnnualHeatmapData(
      year = selectedYear,
      weeks = weeks,
      monthMarkers = monthMarkers,
      totalCompletedInYear = totalCompletedInYear,
      availableYears = availableYears
    )
  }

  fun buildDonutBreakdown(
    snapshot: IndexedAnalyticsSnapshot,
    mode: DonutTaskMode,
    range: DonutTimeRange
  ): DonutBreakdownData {
    val today = snapshot.today
    val cutoffDate = range.days?.let { today.minusDays(it - 1) }
    val upperPendingBound = range.days?.let { today.plusDays(it) }

    val countsByCategory = HashMap<TaskCategory, Int>(8)
    var total = 0

    for (item in snapshot.parsedTasks) {
      val isCompleted = item.task.isCompleted
      if (mode == DonutTaskMode.COMPLETED && !isCompleted) continue
      if (mode == DonutTaskMode.PENDING && isCompleted) continue

      if (cutoffDate != null) {
        val refDate = if (mode == DonutTaskMode.COMPLETED) item.completedDate else item.targetDate
        if (refDate == null) continue
        if (refDate.isBefore(cutoffDate)) continue
        val upper = if (mode == DonutTaskMode.COMPLETED) today else upperPendingBound!!
        if (refDate.isAfter(upper)) continue
      }

      val cat = item.task.resolvedCategory
      countsByCategory[cat] = (countsByCategory[cat] ?: 0) + 1
      total++
    }

    if (total == 0) {
      return DonutBreakdownData(totalCount = 0, slices = emptyList())
    }

    val slices = countsByCategory.entries
      .map { (category, count) ->
        CategorySlice(
          category = category,
          count = count,
          fraction = count.toFloat() / total.toFloat()
        )
      }
      .sortedByDescending { it.count }

    return DonutBreakdownData(totalCount = total, slices = slices)
  }

  fun buildWeeklyCompleted(
    snapshot: IndexedAnalyticsSnapshot,
    weekOffset: Int
  ): WeeklyCompletedData {
    val currentSunday = snapshot.today.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
    val weekStart = currentSunday.plusWeeks(weekOffset.toLong())
    val weekEnd = weekStart.plusDays(6)

    val dailyDates = ArrayList<LocalDate>(7)
    val dailyCounts = ArrayList<Int>(7)
    var totalCompleted = 0
    var totalScheduled = 0
    var maxCount = 0
    var bestIdx = 0

    for (i in 0..6) {
      val d = weekStart.plusDays(i.toLong())
      dailyDates.add(d)
      val c = snapshot.completedByDate[d] ?: 0
      dailyCounts.add(c)
      totalCompleted += c
      totalScheduled += (snapshot.scheduledByDate[d] ?: 0)
      if (c > maxCount) {
        maxCount = c
        bestIdx = i
      }
    }

    val denominator = maxOf(totalScheduled, totalCompleted)
    val completionRate = if (denominator > 0) {
      ((totalCompleted.toDouble() / denominator.toDouble()) * 100.0).toInt().coerceIn(0, 100)
    } else {
      null
    }

    val mostProductiveLabel = if (maxCount > 0) {
      "${dayFullNames[bestIdx]} ($maxCount)"
    } else {
      null
    }

    val rangeLabel = "${weekStart.format(dayMonthFormatter)}-${weekEnd.format(dayMonthFormatter)}"

    return WeeklyCompletedData(
      weekStart = weekStart,
      weekEnd = weekEnd,
      rangeLabel = rangeLabel,
      dailyCounts = dailyCounts,
      dailyDates = dailyDates,
      totalCompleted = totalCompleted,
      totalScheduled = totalScheduled,
      completionRatePercent = completionRate,
      mostProductiveDayLabel = mostProductiveLabel
    )
  }

  fun buildWeeklyFocus(
    snapshot: IndexedAnalyticsSnapshot,
    weekOffset: Int
  ): WeeklyFocusData {
    val currentSunday = snapshot.today.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
    val weekStart = currentSunday.plusWeeks(weekOffset.toLong())
    val weekEnd = weekStart.plusDays(6)

    val dailyDates = ArrayList<LocalDate>(7)
    val dailyMins = ArrayList<Int>(7)
    var totalMinutes = 0

    for (i in 0..6) {
      val d = weekStart.plusDays(i.toLong())
      dailyDates.add(d)
      val m = snapshot.focusMinutesByDate[d] ?: 0
      dailyMins.add(m)
      totalMinutes += m
    }

    val rangeLabel = "${weekStart.format(dayMonthFormatter)}-${weekEnd.format(dayMonthFormatter)}"

    return WeeklyFocusData(
      weekStart = weekStart,
      weekEnd = weekEnd,
      rangeLabel = rangeLabel,
      dailyMinutes = dailyMins,
      dailyDates = dailyDates,
      totalMinutes = totalMinutes
    )
  }

  fun formatMinutesCompact(totalMinutes: Int): String {
    if (totalMinutes <= 0) return "0 min"
    val hours = totalMinutes / 60
    val mins = totalMinutes % 60
    return when {
      hours > 0 && mins > 0 -> "${hours}h ${mins}m"
      hours > 0 -> "${hours}h"
      else -> "$mins min"
    }
  }
}

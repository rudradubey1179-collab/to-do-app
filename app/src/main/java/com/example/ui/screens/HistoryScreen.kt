package com.example.ui.screens

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.BottomDissolveScrim
import com.example.ui.viewmodel.TaskViewModel

private enum class ActiveAnalyticsDialog {
  PENDING_INFO,
  HEATMAP_INFO
}

@Composable
fun HistoryScreen(
  viewModel: TaskViewModel,
  modifier: Modifier = Modifier
) {
  val isDark = isSystemInDarkTheme()
  val palette = rememberAnalyticsPalette(isDark = isDark)
  val snapshot by viewModel.analyticsSnapshot.collectAsState()
  val listState = rememberLazyListState()

  var selectedYear by rememberSaveable { mutableIntStateOf(snapshot.today.year) }
  var donutMode by rememberSaveable { mutableStateOf(DonutTaskMode.COMPLETED) }
  var donutRange by rememberSaveable { mutableStateOf(DonutTimeRange.DAYS_30) }
  var dailyWeekOffset by rememberSaveable { mutableIntStateOf(0) }
  var focusWeekOffset by rememberSaveable { mutableIntStateOf(0) }
  var activeDialog by remember { mutableStateOf<ActiveAnalyticsDialog?>(null) }

  // Sub-millisecond map lookups using the pre-indexed background snapshot
  val heatmapData = remember(snapshot, selectedYear) {
    AnalyticsCalculator.buildAnnualHeatmap(snapshot, selectedYear)
  }

  val donutData = remember(snapshot, donutMode, donutRange) {
    AnalyticsCalculator.buildDonutBreakdown(snapshot, donutMode, donutRange)
  }

  val weeklyCompletedData = remember(snapshot, dailyWeekOffset) {
    AnalyticsCalculator.buildWeeklyCompleted(snapshot, dailyWeekOffset)
  }

  val weeklyFocusData = remember(snapshot, focusWeekOffset) {
    AnalyticsCalculator.buildWeeklyFocus(snapshot, focusWeekOffset)
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .testTag("analytics_screen_root"),
    contentAlignment = Alignment.TopCenter
  ) {
    LazyColumn(
      state = listState,
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 620.dp),
      contentPadding = PaddingValues(
        start = 16.dp,
        end = 16.dp,
        top = 14.dp,
        bottom = 112.dp
      ),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      // 1. Profile & Streak Header
      item(key = "profile_header", contentType = "header") {
        AnalyticsProfileHeader(
          planDays = snapshot.planDays,
          palette = palette,
          onClickProfile = { viewModel.openBackupSheet() }
        )
      }

      // 2. Blue Gradient AI Planner Action Banner
      item(key = "ai_banner", contentType = "banner") {
        AnalyticsAiPlannerBanner(
          onClick = { viewModel.openAiPlanner() }
        )
      }

      // 3. Completed Tasks & Pending Tasks Summary Cards
      item(key = "top_metrics", contentType = "metrics") {
        AnalyticsTopMetricsRow(
          completedCount = snapshot.totalCompleted,
          pendingCount = snapshot.totalPending,
          palette = palette,
          onShowPendingInfo = { activeDialog = ActiveAnalyticsDialog.PENDING_INFO },
          completionRatePercent = snapshot.completionRatePercent,
          totalFocusMinutes = snapshot.totalFocusMinutes
        )
      }

      // 4. Annual Heatmap Card
      item(key = "annual_heatmap", contentType = "heatmap") {
        AnnualHeatmapCard(
          heatmap = heatmapData,
          palette = palette,
          onSelectYear = { selectedYear = it },
          onShowHeatmapInfo = { activeDialog = ActiveAnalyticsDialog.HEATMAP_INFO }
        )
      }

      // 5. Completed / Pending Tasks Donut Breakdown Card
      item(key = "donut_breakdown", contentType = "donut") {
        CategoryDonutCard(
          mode = donutMode,
          range = donutRange,
          breakdown = donutData,
          palette = palette,
          onSelectMode = { donutMode = it },
          onSelectRange = { donutRange = it }
        )
      }

      // 6. Daily Completed Weekly Bar Chart Card
      item(key = "daily_completed", contentType = "bar_chart") {
        DailyCompletedBarCard(
          data = weeklyCompletedData,
          palette = palette,
          onPrevWeek = { dailyWeekOffset -= 1 },
          onNextWeek = { dailyWeekOffset += 1 },
          weekOffset = dailyWeekOffset,
          onResetWeek = { dailyWeekOffset = 0 }
        )
      }

      // 7. Weekly Focus Time Chart Card
      item(key = "weekly_focus", contentType = "line_chart") {
        WeeklyFocusChartCard(
          data = weeklyFocusData,
          palette = palette,
          onPrevWeek = { focusWeekOffset -= 1 },
          onNextWeek = { focusWeekOffset += 1 },
          weekOffset = focusWeekOffset,
          onResetWeek = { focusWeekOffset = 0 }
        )
      }

      // 8. Tasks in Next 7 Days Card
      item(key = "next_7_days", contentType = "upcoming") {
        UpcomingNext7DaysCard(
          upcomingTasks = snapshot.upcomingNext7Days,
          palette = palette,
          onToggleTask = { viewModel.toggleTaskCompletion(it) },
          onOpenTask = { viewModel.openTaskDetail(it) },
          onAddTask = { viewModel.openAddTask(viewModel.todayDateString) },
          today = snapshot.today
        )
      }
    }

    BottomDissolveScrim(
      modifier = Modifier.align(Alignment.BottomCenter)
    )
  }

  when (activeDialog) {
    ActiveAnalyticsDialog.PENDING_INFO -> {
      AnalyticsInfoDialog(
        title = stringResource(R.string.analytics_pending_info_title),
        message = stringResource(R.string.analytics_pending_info_body),
        showHeatmapLegend = false,
        palette = palette,
        onDismiss = { activeDialog = null }
      )
    }

    ActiveAnalyticsDialog.HEATMAP_INFO -> {
      AnalyticsInfoDialog(
        title = stringResource(R.string.analytics_heatmap_info_title),
        message = stringResource(R.string.analytics_heatmap_info_body),
        showHeatmapLegend = true,
        palette = palette,
        onDismiss = { activeDialog = null }
      )
    }

    null -> Unit
  }
}

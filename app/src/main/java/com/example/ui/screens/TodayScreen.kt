package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DailyRecord
import com.example.data.model.Task
import com.example.data.model.TaskCategory
import com.example.ui.components.GlassBox
import com.example.ui.components.GlassCircularProgress
import com.example.ui.components.GlassHeaderBar
import com.example.ui.components.OverdueAlertBanner
import com.example.ui.components.TaskGlassCard
import com.example.ui.components.WaterSegmentedFilter
import com.example.ui.components.BottomDissolveScrim
import com.example.ui.components.tactilePress
import com.example.ui.components.tactileGlassPress
import com.example.ui.glass.ContinuousSquircleShape
import com.example.ui.glass.GlassShapes
import com.example.ui.glass.LiquidGlassRole
import com.example.ui.glass.LiquidGlassSurface
import com.example.ui.theme.AccentBlue
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.DarkTextPrimary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun TodayScreen(
  viewModel: com.example.ui.viewmodel.TaskViewModel,
  onOpenAdd: () -> Unit,
  modifier: Modifier = Modifier
) {
  val isDark = isSystemInDarkTheme()
  val todayRecord by viewModel.todayRecord.collectAsState()
  val productivitySummary by viewModel.productivitySummary.collectAsState()
  val filteredTasks by viewModel.filteredTodayTasks.collectAsState()
  val rawTasks by viewModel.rawTodayTasks.collectAsState()
  val currentFilter by viewModel.todayFilter.collectAsState()
  val selectedCategory by viewModel.selectedCategoryFilter.collectAsState()
  val onlyStarred by viewModel.onlyStarredFilter.collectAsState()
  val searchQuery by viewModel.searchQuery.collectAsState()

  val formattedDate = remember {
    LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM d, yyyy"))
  }

  // Format estimated time string (e.g., "45m", "1h 15m", or "0m")
  val estTimeText = remember(todayRecord.estimatedRemainingMinutes) {
    val totalMins = todayRecord.estimatedRemainingMinutes
    when {
      totalMins <= 0 -> "0m"
      totalMins < 60 -> "${totalMins}m"
      else -> {
        val hrs = totalMins / 60
        val mins = totalMins % 60
        if (mins > 0) "${hrs}h ${mins}m" else "${hrs}h"
      }
    }
  }

  // Motivational message
  val motivationalMessage = when {
    todayRecord.totalTasks > 0 && todayRecord.remainingTasks == 0 ->
      "All tasks completed for today. Outstanding work!"
    todayRecord.totalTasks > 0 ->
      "${todayRecord.remainingTasks} task${if (todayRecord.remainingTasks > 1) "s" else ""} left for today. Keep pushing!"
    else ->
      "Ready for a productive day"
  }

  val listState = rememberLazyListState()

  Box(modifier = modifier.fillMaxSize()) {
    LazyColumn(
      state = listState,
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 16.dp),
      contentPadding = PaddingValues(top = 12.dp, bottom = 104.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
    // Top Optical Glass Header Bar with scroll-linked Dynamic Island compression
    item {
      GlassHeaderBar(
        listState = listState,
        modifier = Modifier.padding(top = 4.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          // App identity badge: Circle emblem + "AuraTask"
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(
              modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(
                  Brush.linearGradient(
                    listOf(Color(0xFF3B82F6), Color(0xFF6366F1))
                  )
                ),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = "AuraTask Logo",
                tint = Color.White,
                modifier = Modifier.size(17.dp)
              )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
              text = "AuraTask",
              fontSize = 17.sp,
              fontWeight = FontWeight.Bold,
              color = if (isDark) DarkTextPrimary else TextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }

          Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            // Compact AI Planner pill
            LiquidGlassSurface(
              shape = CircleShape,
              role = LiquidGlassRole.ACCENT_LENS,
              backgroundColor = Color(0xFF4F46E5).copy(alpha = 0.85f),
              borderColor = Color.White.copy(alpha = 0.65f),
              shadowElevation = 4.dp,
              modifier = Modifier
                .height(36.dp)
                .testTag("top_btn_ai_planner")
                .tactilePress { viewModel.openAiPlanner() }
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
              ) {
                Icon(
                  imageVector = Icons.Filled.AutoAwesome,
                  contentDescription = "AI Planner",
                  tint = Color.White,
                  modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                  text = "AI Plan",
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = Color.White,
                  maxLines = 1
                )
              }
            }

            // Compact circular "+ New Task" shortcut button
            LiquidGlassSurface(
              shape = CircleShape,
              role = LiquidGlassRole.ACCENT_LENS,
              backgroundColor = Color(0xFF2563EB),
              borderColor = Color.White.copy(alpha = 0.72f),
              waterGlowColor = Color(0xFF38BDF8).copy(alpha = 0.45f),
              shadowElevation = 6.dp,
              modifier = Modifier
                .size(36.dp)
                .testTag("top_btn_new_task")
                .tactilePress(scaleDown = 0.88f, onClick = onOpenAdd)
            ) {
              Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Filled.Add,
                  contentDescription = "New Task",
                  tint = Color.White,
                  modifier = Modifier.size(18.dp)
                )
              }
            }

            // Minimal Apple x One UI Profile trigger
            val localProfile by viewModel.localProfile.collectAsState()
            val syncConnState by viewModel.syncConnectionState.collectAsState()
            val isPeerConnected = syncConnState is com.example.data.sync.SyncConnectionState.Connected
            val profileSurface = if (isDark) Color(0xFF1C1C21) else Color.White
            val profileBorder = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)
            val systemBlue = if (isDark) Color(0xFF0A84FF) else Color(0xFF007AFF)

            Box(
              modifier = Modifier
                .size(48.dp)
                .testTag("top_btn_profile")
                .tactilePress(scaleDown = 0.92f, onClick = { viewModel.openProfileSheet() }),
              contentAlignment = Alignment.Center
            ) {
              Box(
                modifier = Modifier
                  .size(36.dp)
                  .clip(CircleShape)
                  .background(profileSurface)
                  .border(1.dp, profileBorder, CircleShape),
                contentAlignment = Alignment.Center
              ) {
                if (localProfile.displayName.isNotBlank()) {
                  Text(
                    text = localProfile.avatarInitial,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = systemBlue
                  )
                } else {
                  Icon(
                    imageVector = Icons.Outlined.Person,
                    contentDescription = "Profile",
                    tint = if (isDark) Color(0xFFF5F5F7) else Color(0xFF111114),
                    modifier = Modifier.size(17.dp)
                  )
                }
              }

              if (isPeerConnected) {
                Box(
                  modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 5.dp, end = 5.dp)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF30D158))
                    .border(1.5.dp, profileSurface, CircleShape)
                )
              }
            }
          }
        }
      }
    }

    // Overdue Neglected Tasks Alert Banner
    item {
      val overdueTasks by viewModel.overdueTasks.collectAsState()
      OverdueAlertBanner(
        overdueTasks = overdueTasks,
        onRescheduleAllToToday = { viewModel.rescheduleAllOverdueToToday() },
        onNotifyMe = { viewModel.triggerOverdueNotification() },
        onToggleTaskCompletion = { viewModel.toggleTaskCompletion(it) }
      )
    }

    // Daily Focus header matching reference picture
    item {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 6.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "DAILY FOCUS",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDark) Color(0xFF94A3B8) else TextSecondary,
            letterSpacing = 1.sp
          )

          if (productivitySummary.activeDaysStreak > 0) {
            Box(
              modifier = Modifier
                .clip(CircleShape)
                .background(
                  if (productivitySummary.isTodayTargetCompleted) AccentGreen.copy(alpha = 0.16f)
                  else Color(0xFFFF9100).copy(alpha = 0.16f)
                )
                .clickable { viewModel.triggerCelebration() }
                .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Filled.LocalFireDepartment,
                  contentDescription = null,
                  tint = if (productivitySummary.isTodayTargetCompleted) AccentGreen else Color(0xFFFF9100),
                  modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                  text = "${productivitySummary.activeDaysStreak}d Streak",
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  color = if (productivitySummary.isTodayTargetCompleted) AccentGreen else Color(0xFFFF9100)
                )
              }
            }
          }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = formattedDate,
          fontSize = 28.sp,
          fontWeight = FontWeight.Bold,
          color = if (isDark) DarkTextPrimary else TextPrimary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = motivationalMessage,
          fontSize = 14.sp,
          color = if (todayRecord.totalTasks > 0 && todayRecord.remainingTasks == 0) {
            AccentGreen
          } else {
            if (isDark) Color(0xFF94A3B8) else TextSecondary
          }
        )
      }
    }

    // VISUAL STREAK COUNTER GLASSMORPHISM BADGE (Dashboard feature)
    item {
      VisualStreakGlassBadge(
        streakDays = productivitySummary.activeDaysStreak,
        isTodayTargetMet = productivitySummary.isTodayTargetCompleted,
        isDark = isDark,
        onCelebrate = {
          if (productivitySummary.activeDaysStreak > 0) {
            viewModel.triggerCelebration()
          }
        }
      )
    }

    // TODAY'S PERFORMANCE Glass Card (Exact layout & styling from image.png)
    item {
      TodayPerformanceGlassCard(
        record = todayRecord,
        estTimeText = estTimeText,
        motivationalMessage = motivationalMessage,
        isDark = isDark,
        onReplayCelebration = { viewModel.triggerCelebration() }
      )
    }

    // Search Bar (Clean Pill)
    item {
      LiquidGlassSurface(
        shape = CircleShape,
        role = LiquidGlassRole.CONTENT_CARD,
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
        androidx.compose.material3.Icon(
          imageVector = androidx.compose.material.icons.Icons.Filled.Search,
          contentDescription = "Search",
          tint = if (isDark) Color(0xFF94A3B8) else TextSecondary,
          modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        androidx.compose.foundation.text.BasicTextField(
          value = searchQuery,
          onValueChange = { viewModel.setSearchQuery(it) },
          singleLine = true,
          modifier = Modifier
            .weight(1f)
            .padding(vertical = 10.dp),
          textStyle = MaterialTheme.typography.bodyMedium.copy(
            color = if (isDark) DarkTextPrimary else TextPrimary
          ),
          decorationBox = { innerTextField ->
            if (searchQuery.isEmpty()) {
              Text(
                text = "Search tasks...",
                style = MaterialTheme.typography.bodyMedium,
                color = if (isDark) Color(0xFF64748B) else TextTertiary
              )
            }
            innerTextField()
          }
        )
        if (searchQuery.isNotEmpty()) {
          androidx.compose.material3.IconButton(
            onClick = { viewModel.setSearchQuery("") },
            modifier = Modifier.size(24.dp)
          ) {
            androidx.compose.material3.Icon(
              imageVector = androidx.compose.material.icons.Icons.Filled.Close,
              contentDescription = "Clear search",
              tint = if (isDark) Color(0xFF94A3B8) else TextSecondary,
              modifier = Modifier.size(16.dp)
            )
          }
        }
        }
      }
    }

    // Section Header + Full-width Segmented Filter (clean aligned rows)
    item {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Work Tasks",
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isDark) DarkTextPrimary else TextPrimary
          )
          Text(
            text = "${filteredTasks.size} shown",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = if (isDark) Color(0xFF94A3B8) else TextSecondary
          )
        }

        Spacer(modifier = Modifier.height(10.dp))

        WaterSegmentedFilter(
          items = com.example.ui.viewmodel.TaskFilter.values().toList(),
          selectedItem = currentFilter,
          onItemSelected = { viewModel.setTodayFilter(it) },
          itemLabel = { it.label },
          modifier = Modifier.fillMaxWidth(),
          badgeText = { filter ->
            when (filter) {
              com.example.ui.viewmodel.TaskFilter.ALL -> rawTasks.size.toString()
              com.example.ui.viewmodel.TaskFilter.PENDING -> todayRecord.remainingTasks.toString()
              com.example.ui.viewmodel.TaskFilter.COMPLETED -> todayRecord.completedTasks.toString()
            }
          }
        )
      }
    }

    // Category Filter Chips & Starred Filter
    item {
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        // Starred Toggle Chip
        item {
          val starredBg by animateColorAsState(
            targetValue = if (onlyStarred) {
              if (isDark) Color(0xFFF59E0B).copy(alpha = 0.28f) else Color(0xFFFEF3C7).copy(alpha = 0.88f)
            } else {
              if (isDark) Color(0xFF131E33).copy(alpha = 0.58f) else Color.White.copy(alpha = 0.68f)
            },
            label = "starredBg"
          )
          LiquidGlassSurface(
            shape = GlassShapes.Chip,
            role = LiquidGlassRole.CONTENT_CARD,
            backgroundColor = starredBg,
            borderColor = if (onlyStarred) Color(0xFFF59E0B).copy(alpha = 0.65f) else null,
            shadowElevation = if (onlyStarred) 5.dp else 2.dp,
            modifier = Modifier.tactilePress { viewModel.toggleOnlyStarredFilter() }
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
              Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                tint = if (onlyStarred) Color(0xFFF59E0B) else (if (isDark) Color(0xFF94A3B8) else TextSecondary),
                modifier = Modifier.size(14.dp)
              )
              Spacer(modifier = Modifier.width(5.dp))
              Text(
                text = "Starred",
                fontSize = 12.sp,
                fontWeight = if (onlyStarred) FontWeight.Bold else FontWeight.Medium,
                color = if (onlyStarred) (if (isDark) Color(0xFFFDE68A) else Color(0xFFB45309)) else (if (isDark) Color(0xFFCBD5E1) else TextSecondary)
              )
            }
          }
        }

        item {
          val isAllSelected = selectedCategory == null
          LiquidGlassSurface(
            shape = GlassShapes.Chip,
            role = if (isAllSelected) LiquidGlassRole.ACCENT_LENS else LiquidGlassRole.CONTENT_CARD,
            backgroundColor = if (isAllSelected) {
              Color(0xFF38BDF8).copy(alpha = if (isDark) 0.24f else 0.16f)
            } else {
              if (isDark) Color(0xFF131E33).copy(alpha = 0.55f) else Color.White.copy(alpha = 0.65f)
            },
            borderColor = if (isAllSelected) Color(0xFF38BDF8).copy(alpha = 0.62f) else null,
            shadowElevation = if (isAllSelected) 4.dp else 1.dp,
            modifier = Modifier.tactileGlassPress { viewModel.setCategoryFilter(null) }
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(5.dp)
                  .clip(CircleShape)
                  .background(Color(0xFF38BDF8))
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "All",
                fontSize = 11.sp,
                fontWeight = if (isAllSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isAllSelected) {
                  if (isDark) Color(0xFFF8FAFC) else TextPrimary
                } else {
                  if (isDark) Color(0xFFCBD5E1) else TextSecondary
                }
              )
            }
          }
        }

        items(TaskCategory.values()) { cat ->
          val isSelected = selectedCategory == cat.name
          val dotColor = Color(cat.dotColorHex)
          LiquidGlassSurface(
            shape = GlassShapes.Chip,
            role = if (isSelected) LiquidGlassRole.ACCENT_LENS else LiquidGlassRole.CONTENT_CARD,
            backgroundColor = if (isSelected) {
              dotColor.copy(alpha = if (isDark) 0.24f else 0.16f)
            } else {
              if (isDark) Color(0xFF131E33).copy(alpha = 0.55f) else Color.White.copy(alpha = 0.65f)
            },
            borderColor = if (isSelected) dotColor.copy(alpha = 0.62f) else null,
            shadowElevation = if (isSelected) 4.dp else 1.dp,
            modifier = Modifier.tactileGlassPress { viewModel.setCategoryFilter(cat.name) }
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(5.dp)
                  .clip(CircleShape)
                  .background(dotColor)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = cat.label,
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) {
                  if (isDark) Color(0xFFF8FAFC) else TextPrimary
                } else {
                  if (isDark) Color(0xFFCBD5E1) else TextSecondary
                }
              )
            }
          }
        }
      }
    }

    // Tasks list or Empty State (No fake/mock data)
    if (filteredTasks.isEmpty()) {
      item {
        EmptyTodayState(
          hasAnyTasks = rawTasks.isNotEmpty(),
          currentFilter = currentFilter,
          onAddTask = onOpenAdd,
          isDark = isDark
        )
      }
    } else {
      items(
        items = filteredTasks,
        key = { it.id },
        contentType = { "task_card" }
      ) { task ->
        TaskGlassCard(
          task = task,
          onToggleComplete = { viewModel.toggleTaskCompletion(task) },
          onDelete = { viewModel.deleteTask(task.id) },
          onClick = { viewModel.openFocusSession(task) },
          onToggleStar = { viewModel.toggleTaskStarred(task) },
          onOpenDetail = { viewModel.openTaskDetail(task) }
        )
      }
    }
  }

  // 56.dp bottom vertical dissolve scrim behind floating dock
  BottomDissolveScrim(modifier = Modifier.align(Alignment.BottomCenter))
}
}


/**
 * TODAY'S PERFORMANCE Glass Card faithfully styled after image.png:
 * - "TODAY'S PERFORMANCE" label
 * - "0% completion" big bold metric
 * - Motivational status message
 * - 3 inner frosted stat cards: "WORK DONE", "WORK LEFT", "EST. TIME"
 * - Bottom circular glowing progress arc
 */
@Composable
private fun TodayPerformanceGlassCard(
  record: DailyRecord,
  estTimeText: String,
  motivationalMessage: String,
  isDark: Boolean,
  onReplayCelebration: () -> Unit,
  modifier: Modifier = Modifier
) {
  GlassBox(
    modifier = modifier.fillMaxWidth(),
    shape = GlassShapes.CardLarge
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(22.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      // Header: "TODAY'S PERFORMANCE"
      Text(
        text = "TODAY'S PERFORMANCE",
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = if (isDark) Color(0xFF94A3B8) else TextSecondary,
        letterSpacing = 1.sp
      )

      Spacer(modifier = Modifier.height(10.dp))

      // Big completion rate: "0% completion"
      Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.Center
      ) {
        Text(
          text = "${record.completionRate}%",
          fontSize = 38.sp,
          fontWeight = FontWeight.ExtraBold,
          color = if (isDark) DarkTextPrimary else TextPrimary,
          letterSpacing = (-1).sp
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "completion",
          fontSize = 18.sp,
          fontWeight = FontWeight.Medium,
          color = if (isDark) Color(0xFF94A3B8) else TextSecondary,
          modifier = Modifier.padding(bottom = 4.dp)
        )
      }

      Spacer(modifier = Modifier.height(6.dp))

      // Motivational banner text
      Text(
        text = motivationalMessage,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = if (record.totalTasks > 0 && record.remainingTasks == 0) {
          AccentGreen
        } else if (record.remainingTasks > 0) {
          AccentCyan
        } else {
          if (isDark) Color(0xFF94A3B8) else TextSecondary
        },
        textAlign = TextAlign.Center
      )

      Spacer(modifier = Modifier.height(20.dp))

      // 3 Inner frosted stat cards: WORK DONE | WORK LEFT | EST. TIME
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        // Card 1: WORK DONE
        InnerStatCard(
          label = "WORK DONE",
          value = "${record.completedTasks}",
          valueColor = if (isDark) DarkTextPrimary else TextPrimary,
          isDark = isDark,
          modifier = Modifier.weight(1f)
        )

        // Card 2: WORK LEFT (in vibrant blue like the picture)
        InnerStatCard(
          label = "WORK LEFT",
          value = "${record.remainingTasks}",
          valueColor = AccentBlue,
          isDark = isDark,
          modifier = Modifier.weight(1f)
        )

        // Card 3: EST. TIME
        InnerStatCard(
          label = "EST. TIME",
          value = estTimeText,
          valueColor = if (isDark) DarkTextPrimary else TextPrimary,
          isDark = isDark,
          modifier = Modifier.weight(1f)
        )
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Bottom glowing completion arc from the reference picture
      GlassCircularProgress(
        progress = if (record.totalTasks > 0) record.completionRate / 100f else 0f,
        strokeWidth = 10.dp,
        modifier = Modifier.size(70.dp)
      ) {
        Icon(
          imageVector = if (record.completionRate == 100) Icons.Filled.CheckCircle else Icons.Filled.TrackChanges,
          contentDescription = null,
          tint = if (record.completionRate == 100) AccentGreen else AccentCyan,
          modifier = Modifier.size(24.dp)
        )
      }

      if (record.totalTasks > 0 && record.remainingTasks == 0) {
        Spacer(modifier = Modifier.height(14.dp))
        Box(
          modifier = Modifier
            .clip(CircleShape)
            .background(AccentGreen.copy(alpha = 0.15f))
            .border(
              width = 1.dp,
              color = AccentGreen.copy(alpha = 0.45f),
              shape = CircleShape
            )
            .clickable(onClick = onReplayCelebration)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("btn_replay_confetti")
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.AutoAwesome,
              contentDescription = null,
              tint = AccentGreen,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Target Achieved! Replay Confetti 🎉",
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              color = AccentGreen
            )
          }
        }
      }
    }
  }
}

/**
 * Inner stat card for WORK DONE, WORK LEFT, EST. TIME.
 */
@Composable
private fun InnerStatCard(
  label: String,
  value: String,
  valueColor: Color,
  isDark: Boolean,
  modifier: Modifier = Modifier
) {
  LiquidGlassSurface(
    shape = GlassShapes.CardSmall,
    role = LiquidGlassRole.CONTENT_CARD,
    backgroundColor = if (isDark) Color(0xFF182438).copy(alpha = 0.48f) else Color.White.copy(alpha = 0.56f),
    shadowElevation = 2.dp,
    modifier = modifier
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 14.dp, horizontal = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Text(
        text = label,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = if (isDark) Color(0xFF94A3B8) else TextSecondary,
        letterSpacing = 0.5.sp
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = value,
        fontSize = 19.sp,
        fontWeight = FontWeight.ExtraBold,
        color = valueColor
      )
    }
  }
}

/**
 * Minimalist empty state when no tasks are present.
 */
@Composable
private fun EmptyTodayState(
  hasAnyTasks: Boolean,
  currentFilter: com.example.ui.viewmodel.TaskFilter,
  onAddTask: () -> Unit,
  isDark: Boolean,
  modifier: Modifier = Modifier
) {
  GlassBox(
    modifier = modifier
      .fillMaxWidth()
      .padding(vertical = 12.dp),
    shape = GlassShapes.CardLarge
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(32.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      Box(
        modifier = Modifier
          .size(54.dp)
          .clip(CircleShape)
          .background(
            if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFF1F5F9)
          ),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = when {
            !hasAnyTasks -> Icons.Outlined.CheckCircleOutline
            currentFilter == com.example.ui.viewmodel.TaskFilter.PENDING -> Icons.Filled.CheckCircle
            else -> Icons.Filled.TrackChanges
          },
          contentDescription = null,
          tint = AccentCyan,
          modifier = Modifier.size(28.dp)
        )
      }

      Spacer(modifier = Modifier.height(16.dp))

      Text(
        text = when {
          !hasAnyTasks -> "No tasks logged for today"
          currentFilter == com.example.ui.viewmodel.TaskFilter.PENDING -> "All work finished!"
          currentFilter == com.example.ui.viewmodel.TaskFilter.COMPLETED -> "No completed tasks yet"
          else -> "No tasks found"
        },
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        color = if (isDark) DarkTextPrimary else TextPrimary,
        textAlign = TextAlign.Center
      )

      Spacer(modifier = Modifier.height(6.dp))

      Text(
        text = when {
          !hasAnyTasks -> "Add your first task for today to begin recording your work and completion rate."
          currentFilter == com.example.ui.viewmodel.TaskFilter.PENDING -> "Great job! You have cleared all pending tasks for today."
          else -> "Complete tasks to see your completion rate climb."
        },
        fontSize = 13.sp,
        color = if (isDark) Color(0xFF94A3B8) else TextSecondary,
        textAlign = TextAlign.Center,
        lineHeight = 18.sp
      )

      if (!hasAnyTasks) {
        Spacer(modifier = Modifier.height(20.dp))

        Button(
          onClick = onAddTask,
          shape = GlassShapes.Pill,
          colors = ButtonDefaults.buttonColors(
            containerColor = AccentBlue
          ),
          modifier = Modifier.testTag("btn_empty_add_task")
        ) {
          Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Add First Task",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
          )
        }
      }
    }
  }
}

/**
 * Visual Streak Counter Glassmorphism Badge:
 * Tracks consecutive days the user has completed their daily task target.
 */
@Composable
fun VisualStreakGlassBadge(
  streakDays: Int,
  isTodayTargetMet: Boolean,
  isDark: Boolean,
  onCelebrate: () -> Unit,
  modifier: Modifier = Modifier
) {
  val pulseState = if (streakDays > 0) {
    val infiniteTransition = rememberInfiniteTransition(label = "streakFlamePulse")
    infiniteTransition.animateFloat(
      initialValue = 0.94f,
      targetValue = 1.14f,
      animationSpec = infiniteRepeatable(
        animation = tween(900),
        repeatMode = RepeatMode.Reverse
      ),
      label = "pulse"
    )
  } else {
    null
  }
  val flameOrbBrush = remember {
    Brush.radialGradient(
      listOf(
        Color(0xFFFF9100),
        Color(0xFFFF3D00)
      )
    )
  }

  GlassBox(
    modifier = modifier
      .fillMaxWidth()
      .clickable(onClick = onCelebrate)
      .testTag("dashboard_streak_badge"),
    shape = GlassShapes.CardLarge
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f)
      ) {
        // Glowing Flame Avatar Orb: Fixed bounds container
        Box(
          modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(flameOrbBrush),
          contentAlignment = Alignment.Center
        ) {
          // Flame icon image resource specifically animated in GPU draw phase via graphicsLayer
          Icon(
            imageVector = Icons.Filled.LocalFireDepartment,
            contentDescription = "Streak Flame",
            tint = Color.White,
            modifier = Modifier
              .size(26.dp)
              .graphicsLayer {
                val p = pulseState?.value ?: 1f
                scaleX = p
                scaleY = p
              }
          )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = "TARGET STREAK",
              fontSize = 11.sp,
              fontWeight = FontWeight.ExtraBold,
              color = Color(0xFFFF9100),
              letterSpacing = 1.sp
            )
            if (isTodayTargetMet) {
              Spacer(modifier = Modifier.width(6.dp))
              Box(
                modifier = Modifier
                  .clip(GlassShapes.MicroBadge)
                  .background(AccentGreen.copy(alpha = 0.2f))
                  .padding(horizontal = 6.dp, vertical = 1.dp)
              ) {
                Text(
                  text = "COMPLETED TODAY",
                  fontSize = 9.sp,
                  fontWeight = FontWeight.Bold,
                  color = AccentGreen
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(2.dp))

          Text(
            text = if (streakDays > 0) "$streakDays Day Consecutive Streak!" else "0 Days • Start Streak Today",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDark) DarkTextPrimary else TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )

          Text(
            text = when {
              isTodayTargetMet -> "🎯 Daily target achieved today! Streak extended."
              streakDays > 0 -> "Finish today's tasks to reach ${streakDays + 1} days!"
              else -> "Complete all scheduled tasks today to ignite your streak."
            },
            fontSize = 11.sp,
            color = if (isDark) Color(0xFF94A3B8) else TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      Spacer(modifier = Modifier.width(10.dp))

      // Compact right pill
      val rightPillBg = if (streakDays > 0) {
        Brush.horizontalGradient(
          listOf(
            Color(0xFFFF3D00).copy(alpha = 0.15f),
            Color(0xFFFF9100).copy(alpha = 0.28f)
          )
        )
      } else {
        val fallbackColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFF1F5F9)
        Brush.linearGradient(listOf(fallbackColor, fallbackColor))
      }

      Box(
        modifier = Modifier
          .clip(GlassShapes.Chip)
          .background(rightPillBg)
          .border(
            width = 1.dp,
            color = if (streakDays > 0) Color(0xFFFF9100).copy(alpha = 0.4f) else Color.Transparent,
            shape = GlassShapes.Chip
          )
          .padding(horizontal = 12.dp, vertical = 8.dp)
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = "🔥 ${streakDays}d",
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (streakDays > 0) Color(0xFFFF6D00) else (if (isDark) Color(0xFF94A3B8) else TextSecondary)
          )
        }
      }
    }
  }
}

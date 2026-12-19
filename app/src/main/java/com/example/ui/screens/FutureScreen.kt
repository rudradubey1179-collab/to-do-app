package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.BottomDissolveScrim
import com.example.ui.components.GlassBox
import com.example.ui.components.TaskGlassCard
import com.example.ui.components.tactilePress
import com.example.ui.glass.GlassShapes
import com.example.ui.glass.LiquidGlassRole
import com.example.ui.glass.LiquidGlassSurface
import com.example.util.rememberHapticFeedbackHelper
import com.example.ui.theme.AccentBlue
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.DarkTextPrimary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.TaskViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun FutureScreen(
  viewModel: TaskViewModel,
  onOpenAddForDate: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val isDark = isSystemInDarkTheme()
  val context = LocalContext.current
  val hapticHelper = rememberHapticFeedbackHelper()
  val futureTasks by viewModel.futureTasks.collectAsState()
  val selectedFutureDate by viewModel.selectedFutureDate.collectAsState()

  val dateFormatter = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd") }
  val displayDateFormatter = remember { DateTimeFormatter.ofPattern("EEEE, MMM d") }

  // Next 7 days including current date (Today)
  val upcomingDates = remember {
    (0..6).map { dayOffset ->
      LocalDate.now().plusDays(dayOffset.toLong())
    }
  }

  val dayOfWeekFormatter = remember { DateTimeFormatter.ofPattern("EEE") }
  val dayNumberFormatter = remember { DateTimeFormatter.ofPattern("d") }
  val monthDayFormatter = remember { DateTimeFormatter.ofPattern("MMM d") }

  // Filter tasks for the currently selected future date (memoized)
  val tasksForSelectedDate = remember(futureTasks, selectedFutureDate) {
    futureTasks.filter { it.targetDate == selectedFutureDate }
  }

  val listState = rememberLazyListState()

  Box(modifier = modifier.fillMaxSize()) {
    LazyColumn(
      state = listState,
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 16.dp),
      contentPadding = PaddingValues(top = 14.dp, bottom = 104.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
    // Header
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column {
          Text(
            text = "Upcoming Plan",
            style = MaterialTheme.typography.labelMedium,
            color = if (isDark) Color(0xFF94A3B8) else TextSecondary,
            letterSpacing = 0.5.sp
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "Future Tasks",
            style = MaterialTheme.typography.headlineMedium.copy(
              fontWeight = FontWeight.Bold
            ),
            color = if (isDark) DarkTextPrimary else TextPrimary
          )
        }

        // Circular calendar picker glass button
        GlassBox(
          shape = CircleShape
        ) {
          IconButton(
            onClick = {
              hapticHelper.click()
              val current = try {
                LocalDate.parse(selectedFutureDate, dateFormatter)
              } catch (e: Exception) {
                LocalDate.now().plusDays(1)
              }
              DatePickerDialog(
                context,
                { _, year, month, dayOfMonth ->
                  val picked = LocalDate.of(year, month + 1, dayOfMonth)
                  viewModel.setSelectedFutureDate(picked.format(dateFormatter))
                },
                current.year,
                current.monthValue - 1,
                current.dayOfMonth
              ).show()
            },
            modifier = Modifier.size(44.dp)
          ) {
            Icon(
              imageVector = Icons.Filled.CalendarMonth,
              contentDescription = "Pick Date",
              tint = AccentBlue,
              modifier = Modifier.size(20.dp)
            )
          }
        }
      }
    }

    // Future overview card
    item {
      GlassBox(
        modifier = Modifier.fillMaxWidth(),
        shape = GlassShapes.CardMedium
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(18.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Column {
            Text(
              text = "Total Scheduled",
              fontSize = 13.sp,
              fontWeight = FontWeight.Medium,
              color = if (isDark) Color(0xFF94A3B8) else TextSecondary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "${futureTasks.size} Tasks",
              fontSize = 24.sp,
              fontWeight = FontWeight.Bold,
              color = if (isDark) DarkTextPrimary else TextPrimary
            )
          }

          Button(
            onClick = {
              hapticHelper.click()
              onOpenAddForDate(selectedFutureDate)
            },
            shape = GlassShapes.Pill,
            colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
            modifier = Modifier.testTag("btn_plan_future_task")
          ) {
            Icon(
              imageVector = Icons.Filled.Add,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Schedule",
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
              color = Color.White
            )
          }
        }
      }
    }

    // Horizontal interactive date strip
    item {
      Column(modifier = Modifier.fillMaxWidth()) {
        Text(
          text = "Select Date Horizon",
          fontSize = 15.sp,
          fontWeight = FontWeight.SemiBold,
          color = if (isDark) DarkTextPrimary else TextPrimary
        )
        Spacer(modifier = Modifier.height(10.dp))

        LaunchedEffect(selectedFutureDate) {
          kotlinx.coroutines.delay(160)
          hapticHelper.tick()
        }

        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          items(upcomingDates) { date ->
            val dateStr = date.format(dateFormatter)
            val isSelected = dateStr == selectedFutureDate
            val tasksOnThisDate = futureTasks.count { it.targetDate == dateStr }

            val isToday = date == upcomingDates.firstOrNull()
            val dayLabel = if (isToday) "Today" else date.format(dayOfWeekFormatter)

            LiquidGlassSurface(
              shape = GlassShapes.CardSmall,
              role = if (isSelected) LiquidGlassRole.ACCENT_LENS else LiquidGlassRole.CONTENT_CARD,
              backgroundColor = if (isSelected) {
                Color(0xFF2563EB).copy(alpha = 0.88f)
              } else {
                null
              },
              borderColor = if (isSelected) Color.White.copy(alpha = 0.78f) else null,
              waterGlowColor = if (isSelected) Color(0xFF38BDF8).copy(alpha = 0.50f) else null,
              shadowElevation = if (isSelected) 6.dp else 3.dp,
              modifier = Modifier.tactilePress { viewModel.setSelectedFutureDate(dateStr) }
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                  .width(56.dp)
                  .padding(vertical = 10.dp)
              ) {
                Text(
                  text = dayLabel,
                  fontSize = 11.sp,
                  fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                  color = if (isSelected) {
                    Color.White
                  } else {
                    if (isToday) AccentBlue else (if (isDark) Color(0xFF94A3B8) else TextSecondary)
                  }
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = date.format(dayNumberFormatter),
                  fontSize = 16.sp,
                  fontWeight = FontWeight.Bold,
                  color = if (isSelected) {
                    Color.White
                  } else {
                    if (isDark) DarkTextPrimary else TextPrimary
                  }
                )
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                  modifier = Modifier.height(6.dp),
                  contentAlignment = Alignment.Center
                ) {
                  if (tasksOnThisDate > 0) {
                    Box(
                      modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) AccentCyan else AccentBlue)
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    // Selected Date heading
    item {
      val parsedSelected = try {
        val parsed = LocalDate.parse(selectedFutureDate, dateFormatter)
        val today = LocalDate.now()
        when (parsed) {
          today -> "Today, ${parsed.format(monthDayFormatter)}"
          today.plusDays(1) -> "Tomorrow, ${parsed.format(monthDayFormatter)}"
          else -> parsed.format(displayDateFormatter)
        }
      } catch (e: Exception) {
        selectedFutureDate
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = parsedSelected,
          fontSize = 17.sp,
          fontWeight = FontWeight.SemiBold,
          color = if (isDark) DarkTextPrimary else TextPrimary
        )

        Text(
          text = "${tasksForSelectedDate.size} scheduled",
          fontSize = 12.sp,
          color = if (isDark) Color(0xFF94A3B8) else TextSecondary
        )
      }
    }

    // Task items for the selected future date or empty state
    if (tasksForSelectedDate.isEmpty()) {
      item {
        GlassBox(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
          shape = GlassShapes.CardMedium
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Box(
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(
                  if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFF1F5F9)
                ),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.EventNote,
                contentDescription = null,
                tint = AccentBlue,
                modifier = Modifier.size(24.dp)
              )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
              text = "No tasks planned for this date",
              fontSize = 15.sp,
              fontWeight = FontWeight.SemiBold,
              color = if (isDark) DarkTextPrimary else TextPrimary,
              textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
              text = "Prepare ahead by scheduling future commitments and maintain your daily record.",
              fontSize = 12.sp,
              color = if (isDark) Color(0xFF94A3B8) else TextSecondary,
              textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
              onClick = { onOpenAddForDate(selectedFutureDate) },
              shape = GlassShapes.Pill,
              colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
            ) {
              Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(15.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Add Task for This Date",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
              )
            }
          }
        }
      }
    } else {
      items(
        items = tasksForSelectedDate,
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

    BottomDissolveScrim(modifier = Modifier.align(Alignment.BottomCenter))
  }
}

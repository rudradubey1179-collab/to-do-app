package com.example.ui.dialogs

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SubtaskItem
import com.example.data.model.Task
import com.example.data.model.TaskPriority
import com.example.ui.components.GlassBox
import com.example.ui.components.tactilePress
import com.example.ui.glass.ContinuousSquircleShape
import com.example.ui.glass.GlassShapes
import com.example.util.rememberHapticFeedbackHelper
import com.example.ui.theme.AccentBlue
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.DarkTextPrimary
import com.example.ui.theme.PriorityHigh
import com.example.ui.theme.PriorityLow
import com.example.ui.theme.PriorityMedium
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailSheet(
  sheetState: SheetState,
  task: Task?,
  onDismiss: () -> Unit,
  onToggleComplete: () -> Unit,
  onToggleStar: () -> Unit,
  onRescheduleToTomorrow: () -> Unit,
  onRescheduleToDate: (String) -> Unit,
  onUpdateSubtasks: (List<SubtaskItem>) -> Unit,
  onStartFocus: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit
) {
  if (task == null) return
  val isDark = isSystemInDarkTheme()
  val context = LocalContext.current
  val hapticHelper = rememberHapticFeedbackHelper()
  val dateFormatter = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd") }
  val displayFormatter = remember { DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy") }

  var subtaskInput by remember { mutableStateOf("") }
  var subtasks by remember(task.subtasksRaw) { mutableStateOf<List<SubtaskItem>>(task.subtaskList) }

  val formattedTargetDate = remember(task.targetDate) {
    try {
      LocalDate.parse(task.targetDate, dateFormatter).format(displayFormatter)
    } catch (e: Exception) {
      task.targetDate
    }
  }

  val priorityColor = when (task.priority) {
    TaskPriority.HIGH.name -> PriorityHigh
    TaskPriority.MEDIUM.name -> PriorityMedium
    else -> PriorityLow
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = if (isDark) Color(0xFF131B2E) else Color(0xFFFAFBFD),
    shape = GlassShapes.SheetTop,
    dragHandle = {
      Box(
        modifier = Modifier
          .padding(top = 12.dp, bottom = 8.dp)
          .size(width = 36.dp, height = 4.dp)
          .clip(CircleShape)
          .background(if (isDark) Color.White.copy(alpha = 0.2f) else Color(0xFFCBD5E1))
      )
    }
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp)
        .padding(bottom = 36.dp)
        .verticalScroll(rememberScrollState())
    ) {
      // Top actions row: Category, Priority, Star, Edit, Close
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          // Category micro-dot chip
          val cat = task.resolvedCategory
          val dotColor = Color(cat.dotColorHex)
          Box(
            modifier = Modifier
              .clip(GlassShapes.Badge)
              .background(dotColor.copy(alpha = if (isDark) 0.18f else 0.12f))
              .border(0.5.dp, dotColor.copy(alpha = 0.4f), GlassShapes.Badge)
              .padding(horizontal = 8.dp, vertical = 4.dp)
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier
                  .size(5.dp)
                  .clip(CircleShape)
                  .background(dotColor)
              )
              Spacer(modifier = Modifier.width(5.dp))
              Text(
                text = cat.label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isDark) Color(0xFFF8FAFC) else TextPrimary
              )
            }
          }

          // Priority badge
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .clip(GlassShapes.Badge)
              .background(priorityColor.copy(alpha = 0.15f))
              .padding(horizontal = 8.dp, vertical = 4.dp)
          ) {
            Box(
              modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(priorityColor)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = task.priority.lowercase().replaceFirstChar { it.uppercase() },
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold,
              color = priorityColor
            )
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = {
              hapticHelper.click()
              onToggleStar()
            },
            modifier = Modifier.size(36.dp)
          ) {
            Icon(
              imageVector = if (task.isStarred) Icons.Filled.Star else Icons.Outlined.StarBorder,
              contentDescription = "Star",
              tint = if (task.isStarred) Color(0xFFF59E0B) else (if (isDark) Color(0xFF94A3B8) else TextTertiary)
            )
          }

          IconButton(
            onClick = {
              hapticHelper.click()
              onEdit()
            },
            modifier = Modifier.size(36.dp)
          ) {
            Icon(
              imageVector = Icons.Filled.Edit,
              contentDescription = "Edit",
              tint = if (isDark) Color(0xFF94A3B8) else TextTertiary,
              modifier = Modifier.size(18.dp)
            )
          }

          IconButton(
            onClick = {
              hapticHelper.click()
              onDismiss()
            },
            modifier = Modifier.size(36.dp)
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Close",
              tint = if (isDark) Color(0xFF94A3B8) else TextTertiary,
              modifier = Modifier.size(20.dp)
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Main Title with completion toggle
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
      ) {
        Box(
          modifier = Modifier
            .padding(top = 2.dp)
            .size(28.dp)
            .clip(CircleShape)
            .background(if (task.isCompleted) AccentGreen else Color.Transparent)
            .border(
              width = 2.dp,
              color = if (task.isCompleted) AccentGreen else (if (isDark) Color(0xFF64748B) else Color(0xFFCBD5E1)),
              shape = CircleShape
            )
            .tactilePress(scaleDown = 0.88f) {
              hapticHelper.click()
              onToggleComplete()
            },
          contentAlignment = Alignment.Center
        ) {
          if (task.isCompleted) {
            Icon(
              imageVector = Icons.Filled.Check,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(16.dp)
            )
          }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = task.title,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = if (task.isCompleted) {
              if (isDark) Color(0xFF64748B) else TextTertiary
            } else {
              if (isDark) DarkTextPrimary else TextPrimary
            },
            style = if (task.isCompleted) MaterialTheme.typography.titleLarge.copy(textDecoration = TextDecoration.LineThrough) else MaterialTheme.typography.titleLarge
          )

          if (task.description.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = task.description,
              fontSize = 14.sp,
              color = if (isDark) Color(0xFF94A3B8) else TextSecondary,
              lineHeight = 20.sp
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      // Date & Estimated Focus time row
      GlassBox(
        modifier = Modifier.fillMaxWidth(),
        shape = GlassShapes.CardSmall,
        backgroundColor = if (isDark) Color(0xFF1E293B).copy(alpha = 0.5f) else Color.White
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column {
            Text(
              text = "Scheduled Date",
              fontSize = 11.sp,
              color = if (isDark) Color(0xFF94A3B8) else TextSecondary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = formattedTargetDate,
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
              color = if (isDark) DarkTextPrimary else TextPrimary
            )
          }

          if (task.estimatedMinutes != null && task.estimatedMinutes > 0) {
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = "Estimated Time",
                fontSize = 11.sp,
                color = if (isDark) Color(0xFF94A3B8) else TextSecondary
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = "${task.estimatedMinutes} minutes",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = AccentCyan
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      // Feature: Quick Reschedule Actions
      Text(
        text = "Quick Reschedule",
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = if (isDark) Color(0xFF94A3B8) else TextSecondary
      )
      Spacer(modifier = Modifier.height(8.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        // Move to Tomorrow
        Box(
          modifier = Modifier
            .weight(1f)
            .clip(ContinuousSquircleShape(12.dp))
            .background(if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9))
            .tactilePress(onClick = onRescheduleToTomorrow)
            .padding(vertical = 10.dp),
          contentAlignment = Alignment.Center
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.FastForward,
              contentDescription = null,
              tint = AccentBlue,
              modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Tomorrow",
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              color = if (isDark) DarkTextPrimary else TextPrimary
            )
          }
        }

        // Custom Date Picker
        Box(
          modifier = Modifier
            .weight(1f)
            .clip(ContinuousSquircleShape(12.dp))
            .background(if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9))
            .tactilePress {
              val current = try {
                LocalDate.parse(task.targetDate, dateFormatter)
              } catch (e: Exception) {
                LocalDate.now()
              }
              DatePickerDialog(
                context,
                { _, year, month, dayOfMonth ->
                  val chosen = LocalDate.of(year, month + 1, dayOfMonth).format(dateFormatter)
                  onRescheduleToDate(chosen)
                },
                current.year,
                current.monthValue - 1,
                current.dayOfMonth
              ).show()
            }
            .padding(vertical = 10.dp),
          contentAlignment = Alignment.Center
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.CalendarMonth,
              contentDescription = null,
              tint = AccentCyan,
              modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Pick Date",
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              color = if (isDark) DarkTextPrimary else TextPrimary
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(20.dp))

      // Feature: Subtasks Checklist
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Checklist Subtasks",
          fontSize = 13.sp,
          fontWeight = FontWeight.SemiBold,
          color = if (isDark) Color(0xFF94A3B8) else TextSecondary
        )
        if (subtasks.isNotEmpty()) {
          Text(
            text = "${subtasks.count { it.isCompleted }}/${subtasks.size} done",
            fontSize = 12.sp,
            color = AccentCyan
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      // Subtask input
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        OutlinedTextField(
          value = subtaskInput,
          onValueChange = { subtaskInput = it },
          placeholder = { Text("Add a step or subtask...") },
          modifier = Modifier.weight(1f),
          singleLine = true,
          shape = ContinuousSquircleShape(12.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = if (isDark) Color(0xFF1E293B) else Color.White,
            unfocusedContainerColor = if (isDark) Color(0xFF1E293B).copy(alpha = 0.5f) else Color.White.copy(alpha = 0.7f),
            focusedBorderColor = AccentBlue,
            unfocusedBorderColor = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
          )
        )

        Spacer(modifier = Modifier.width(8.dp))

        Box(
          modifier = Modifier
            .size(48.dp)
            .clip(ContinuousSquircleShape(12.dp))
            .background(if (subtaskInput.isNotBlank()) AccentBlue else Color(0xFF94A3B8).copy(alpha = 0.3f))
            .clickable(enabled = subtaskInput.isNotBlank()) {
              hapticHelper.click()
              val newSub = SubtaskItem(title = subtaskInput.trim(), isCompleted = false)
              val updated = subtasks + newSub
              subtasks = updated
              subtaskInput = ""
              onUpdateSubtasks(updated)
            },
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = "Add subtask",
            tint = Color.White,
            modifier = Modifier.size(20.dp)
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Subtasks List
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        subtasks.forEachIndexed { index, sub ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(ContinuousSquircleShape(10.dp))
              .background(if (isDark) Color.White.copy(alpha = 0.05f) else Color(0xFFF8FAFC))
              .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(
              modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(if (sub.isCompleted) AccentGreen else Color.Transparent)
                .border(
                  width = 1.5.dp,
                  color = if (sub.isCompleted) AccentGreen else (if (isDark) Color(0xFF64748B) else Color(0xFFCBD5E1)),
                  shape = CircleShape
                )
                .tactilePress(scaleDown = 0.88f) {
                  val updated = subtasks.toMutableList()
                  updated[index] = sub.copy(isCompleted = !sub.isCompleted)
                  subtasks = updated
                  onUpdateSubtasks(updated)
                },
              contentAlignment = Alignment.Center
            ) {
              if (sub.isCompleted) {
                Icon(
                  imageVector = Icons.Filled.Check,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(12.dp)
                )
              }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Text(
              text = sub.title,
              fontSize = 13.sp,
              textDecoration = if (sub.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
              color = if (sub.isCompleted) {
                if (isDark) Color(0xFF64748B) else TextTertiary
              } else {
                if (isDark) DarkTextPrimary else TextPrimary
              },
              modifier = Modifier.weight(1f)
            )

            IconButton(
              onClick = {
                hapticHelper.click()
                val updated = subtasks.filterIndexed { i, _ -> i != index }
                subtasks = updated
                onUpdateSubtasks(updated)
              },
              modifier = Modifier.size(28.dp)
            ) {
              Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Remove subtask",
                tint = if (isDark) Color(0xFF64748B) else TextTertiary,
                modifier = Modifier.size(14.dp)
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(26.dp))

      // Bottom Action: Start Focus Timer or Delete
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        if (!task.isCompleted) {
          Button(
            onClick = {
              hapticHelper.click()
              onDismiss()
              onStartFocus()
            },
            modifier = Modifier
              .weight(1.5f)
              .height(50.dp),
            shape = GlassShapes.Pill,
            colors = ButtonDefaults.buttonColors(containerColor = AccentCyan)
          ) {
            Icon(
              imageVector = Icons.Filled.Timer,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Start Focus Timer",
              fontSize = 14.sp,
              fontWeight = FontWeight.SemiBold,
              color = Color.White
            )
          }
        }

        Button(
          onClick = {
            hapticHelper.heavyClick()
            onDelete()
            onDismiss()
          },
          modifier = Modifier
            .weight(1f)
            .height(50.dp),
          shape = GlassShapes.Pill,
          colors = ButtonDefaults.buttonColors(
            containerColor = if (isDark) Color(0xFF331818) else Color(0xFFFEE2E2)
          )
        ) {
          Icon(
            imageVector = Icons.Filled.DeleteOutline,
            contentDescription = null,
            tint = Color(0xFFEF4444),
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Delete",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFFEF4444)
          )
        }
      }
    }
  }
}

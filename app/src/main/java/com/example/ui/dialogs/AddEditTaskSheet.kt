package com.example.ui.dialogs

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Task
import com.example.data.model.TaskCategory
import com.example.data.model.TaskPriority
import com.example.ui.theme.AccentBlue
import com.example.ui.theme.DarkTextPrimary
import com.example.ui.theme.PriorityHigh
import com.example.ui.theme.PriorityLow
import com.example.ui.theme.PriorityMedium
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.components.tactilePress
import com.example.ui.glass.ContinuousSquircleShape
import com.example.ui.glass.GlassShapes
import com.example.util.rememberHapticFeedbackHelper
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditTaskSheet(
  sheetState: SheetState,
  editingTask: Task?,
  initialDate: String,
  onDismiss: () -> Unit,
  onSave: (
    title: String,
    description: String,
    category: String,
    priority: String,
    targetDate: String,
    estimatedMinutes: Int?,
    isStarred: Boolean
  ) -> Unit
) {
  val isDark = isSystemInDarkTheme()
  val context = LocalContext.current
  val hapticHelper = rememberHapticFeedbackHelper()
  val dateFormatter = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd") }

  var title by remember(editingTask) { mutableStateOf(editingTask?.title ?: "") }
  var description by remember(editingTask) { mutableStateOf(editingTask?.description ?: "") }
  var selectedCategory by remember(editingTask) {
    mutableStateOf(editingTask?.category ?: TaskCategory.GENERAL.name)
  }
  var selectedPriority by remember(editingTask) {
    mutableStateOf(editingTask?.priority ?: TaskPriority.MEDIUM.name)
  }
  var selectedDate by remember(editingTask, initialDate) {
    mutableStateOf(editingTask?.targetDate ?: initialDate)
  }
  var selectedMinutes by remember(editingTask) {
    mutableStateOf(editingTask?.estimatedMinutes)
  }
  var isStarred by remember(editingTask) {
    mutableStateOf(editingTask?.isStarred ?: false)
  }

  val today = remember { LocalDate.now().format(dateFormatter) }
  val tomorrow = remember { LocalDate.now().plusDays(1).format(dateFormatter) }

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
      // Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = if (editingTask != null) "Edit Task" else "New Task",
          fontSize = 20.sp,
          fontWeight = FontWeight.Bold,
          color = if (isDark) DarkTextPrimary else TextPrimary
        )

        IconButton(
          onClick = {
            hapticHelper.click()
            onDismiss()
          },
          modifier = Modifier.size(32.dp)
        ) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "Close",
            tint = if (isDark) Color(0xFF94A3B8) else Color(0xFF94A3B8)
          )
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      // Title input
      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text("What needs to be done?") },
        placeholder = { Text("e.g., Finalize quarterly design report") },
        modifier = Modifier
          .fillMaxWidth()
          .testTag("input_task_title"),
        singleLine = true,
        shape = GlassShapes.CardSmall,
        colors = OutlinedTextFieldDefaults.colors(
          focusedContainerColor = if (isDark) Color(0xFF1E293B) else Color.White,
          unfocusedContainerColor = if (isDark) Color(0xFF1E293B).copy(alpha = 0.5f) else Color.White.copy(alpha = 0.7f),
          focusedBorderColor = AccentBlue,
          unfocusedBorderColor = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
        )
      )

      Spacer(modifier = Modifier.height(14.dp))

      // Description input
      OutlinedTextField(
        value = description,
        onValueChange = { description = it },
        label = { Text("Notes / Details (Optional)") },
        modifier = Modifier
          .fillMaxWidth()
          .testTag("input_task_description"),
        maxLines = 3,
        shape = GlassShapes.CardSmall,
        colors = OutlinedTextFieldDefaults.colors(
          focusedContainerColor = if (isDark) Color(0xFF1E293B) else Color.White,
          unfocusedContainerColor = if (isDark) Color(0xFF1E293B).copy(alpha = 0.5f) else Color.White.copy(alpha = 0.7f),
          focusedBorderColor = AccentBlue,
          unfocusedBorderColor = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
        )
      )

      Spacer(modifier = Modifier.height(18.dp))

      // Starred / High Focus priority toggle
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(ContinuousSquircleShape(14.dp))
          .background(
            if (isStarred) {
              if (isDark) Color(0xFFF59E0B).copy(alpha = 0.15f) else Color(0xFFFEF3C7)
            } else {
              if (isDark) Color(0xFF1E293B).copy(alpha = 0.5f) else Color(0xFFF8FAFC)
            }
          )
          .border(
            width = 1.dp,
            color = if (isStarred) Color(0xFFF59E0B).copy(alpha = 0.4f) else (if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)),
            shape = ContinuousSquircleShape(14.dp)
          )
          .tactilePress { isStarred = !isStarred }
          .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = if (isStarred) Icons.Filled.Star else Icons.Outlined.StarBorder,
            contentDescription = null,
            tint = if (isStarred) Color(0xFFF59E0B) else (if (isDark) Color(0xFF94A3B8) else TextSecondary),
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = "Star as High Focus Task",
            fontSize = 13.sp,
            fontWeight = if (isStarred) FontWeight.SemiBold else FontWeight.Medium,
            color = if (isStarred) {
              if (isDark) Color(0xFFFDE68A) else Color(0xFF92400E)
            } else {
              if (isDark) DarkTextPrimary else TextPrimary
            }
          )
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      // Target Date Selection
      Text(
        text = "Schedule For",
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = if (isDark) Color(0xFF94A3B8) else TextSecondary
      )
      Spacer(modifier = Modifier.height(8.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        val isToday = selectedDate == today
        val isTomorrow = selectedDate == tomorrow
        val isCustom = !isToday && !isTomorrow

        // Today pill
        GlassDatePill(
          label = "Today",
          isSelected = isToday,
          onClick = { selectedDate = today },
          modifier = Modifier.weight(1f)
        )

        // Tomorrow pill
        GlassDatePill(
          label = "Tomorrow",
          isSelected = isTomorrow,
          onClick = { selectedDate = tomorrow },
          modifier = Modifier.weight(1f)
        )

        // Custom Date Picker
        GlassDatePill(
          label = if (isCustom) selectedDate else "Pick Date",
          isSelected = isCustom,
          icon = Icons.Filled.CalendarMonth,
          onClick = {
            val parsed = try {
              LocalDate.parse(selectedDate, dateFormatter)
            } catch (e: Exception) {
              LocalDate.now()
            }

            DatePickerDialog(
              context,
              { _, year, month, dayOfMonth ->
                val chosen = LocalDate.of(year, month + 1, dayOfMonth)
                selectedDate = chosen.format(dateFormatter)
              },
              parsed.year,
              parsed.monthValue - 1,
              parsed.dayOfMonth
            ).show()
          },
          modifier = Modifier.weight(1.2f)
        )
      }

      Spacer(modifier = Modifier.height(18.dp))

      // Category Selection
      Text(
        text = "Category",
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = if (isDark) Color(0xFF94A3B8) else TextSecondary
      )
      Spacer(modifier = Modifier.height(8.dp))

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        TaskCategory.values().forEach { category ->
          val isSelected = selectedCategory == category.name
          val dotColor = Color(category.dotColorHex)
          Box(
            modifier = Modifier
              .clip(ContinuousSquircleShape(12.dp))
              .background(
                if (isSelected) {
                  dotColor.copy(alpha = if (isDark) 0.25f else 0.15f)
                } else {
                  if (isDark) Color(0xFF1E293B) else Color.White
                }
              )
              .border(
                width = if (isSelected) 1.dp else 0.5.dp,
                color = if (isSelected) dotColor else (if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)),
                shape = ContinuousSquircleShape(12.dp)
              )
              .tactilePress { selectedCategory = category.name }
              .padding(horizontal = 12.dp, vertical = 8.dp)
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier
                  .size(5.dp)
                  .clip(CircleShape)
                  .background(dotColor)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = category.label,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isSelected) (if (isDark) Color(0xFFF8FAFC) else TextPrimary) else (if (isDark) Color(0xFFCBD5E1) else TextSecondary)
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      // Priority Selection
      Text(
        text = "Priority Level",
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = if (isDark) Color(0xFF94A3B8) else TextSecondary
      )
      Spacer(modifier = Modifier.height(8.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        TaskPriority.values().forEach { priority ->
          val isSelected = selectedPriority == priority.name
          val color = when (priority) {
            TaskPriority.HIGH -> PriorityHigh
            TaskPriority.MEDIUM -> PriorityMedium
            TaskPriority.LOW -> PriorityLow
          }

          Box(
            modifier = Modifier
              .weight(1f)
              .clip(ContinuousSquircleShape(12.dp))
              .background(
                if (isSelected) color.copy(alpha = 0.15f) else (if (isDark) Color(0xFF1E293B) else Color.White)
              )
              .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) color else (if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)),
                shape = ContinuousSquircleShape(12.dp)
              )
              .tactilePress { selectedPriority = priority.name }
              .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically
            ) {
              Box(
                modifier = Modifier
                  .size(8.dp)
                  .clip(CircleShape)
                  .background(color)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = priority.label,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isSelected) color else (if (isDark) Color(0xFFCBD5E1) else TextPrimary)
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      // Estimated Time chips
      Text(
        text = "Estimated Focus Time",
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = if (isDark) Color(0xFF94A3B8) else TextSecondary
      )
      Spacer(modifier = Modifier.height(8.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        listOf(null, 15, 30, 45, 60).forEach { mins ->
          val isSelected = selectedMinutes == mins
          Box(
            modifier = Modifier
              .weight(1f)
              .clip(ContinuousSquircleShape(10.dp))
              .background(
                if (isSelected) {
                  if (isDark) Color.White.copy(alpha = 0.2f) else Color(0xFF0F172A)
                } else {
                  if (isDark) Color(0xFF1E293B) else Color.White
                }
              )
              .border(
                width = 1.dp,
                color = if (isSelected) Color.Transparent else (if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)),
                shape = ContinuousSquircleShape(10.dp)
              )
              .tactilePress { selectedMinutes = mins }
              .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = if (mins == null) "None" else "${mins}m",
              fontSize = 12.sp,
              fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
              color = if (isSelected) Color.White else (if (isDark) Color(0xFFCBD5E1) else TextPrimary)
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(28.dp))

      // Save Button
      Button(
        onClick = {
          hapticHelper.click()
          onSave(
            title,
            description,
            selectedCategory,
            selectedPriority,
            selectedDate,
            selectedMinutes,
            isStarred
          )
        },
        enabled = title.isNotBlank(),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("btn_save_task"),
        shape = GlassShapes.Pill,
        colors = ButtonDefaults.buttonColors(
          containerColor = AccentBlue,
          disabledContainerColor = AccentBlue.copy(alpha = 0.4f)
        )
      ) {
        Text(
          text = if (editingTask != null) "Update Task" else "Create Task",
          fontSize = 15.sp,
          fontWeight = FontWeight.SemiBold,
          color = Color.White
        )
      }
    }
  }
}

@Composable
private fun GlassDatePill(
  label: String,
  isSelected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
  val isDark = isSystemInDarkTheme()

  Box(
    modifier = modifier
      .clip(ContinuousSquircleShape(12.dp))
      .background(
        if (isSelected) {
          if (isDark) Color.White.copy(alpha = 0.2f) else Color(0xFF0F172A)
        } else {
          if (isDark) Color(0xFF1E293B) else Color.White
        }
      )
      .border(
        width = 1.dp,
        color = if (isSelected) Color.Transparent else (if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)),
        shape = ContinuousSquircleShape(12.dp)
      )
      .tactilePress(onClick = onClick)
      .padding(vertical = 10.dp, horizontal = 8.dp),
    contentAlignment = Alignment.Center
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = if (isSelected) Color.White else (if (isDark) Color(0xFF94A3B8) else TextSecondary),
          modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
      }
      Text(
        text = label,
        fontSize = 12.sp,
        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
        color = if (isSelected) Color.White else (if (isDark) Color(0xFFCBD5E1) else TextPrimary)
      )
    }
  }
}

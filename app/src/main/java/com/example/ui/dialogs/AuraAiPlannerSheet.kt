package com.example.ui.dialogs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ai.AiGeneratedTask
import com.example.data.ai.AiPlanResult
import com.example.data.ai.GeminiTaskPlannerService
import com.example.ui.theme.AccentBlue
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.DarkTextPrimary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.components.tactilePress
import com.example.ui.glass.ContinuousSquircleShape
import com.example.ui.glass.GlassShapes
import com.example.ui.glass.LiquidGlassRole
import com.example.ui.glass.LiquidGlassSurface
import com.example.util.rememberHapticFeedbackHelper

/**
 * Aura AI Planner Sheet:
 * Automatically breaks down natural language descriptions, schedules tasks for Today
 * and future dates, estimates durations, and generates actionable subtasks
 * with multi-model rate-limit failover protection.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AuraAiPlannerSheet(
  sheetState: SheetState,
  isGenerating: Boolean,
  aiPlanResult: AiPlanResult?,
  onDismiss: () -> Unit,
  onGeneratePlan: (description: String, availableTime: String?, modelId: String?) -> Unit,
  onApplyTasks: (List<AiGeneratedTask>) -> Unit
) {
  val isDark = isSystemInDarkTheme()
  val hapticHelper = rememberHapticFeedbackHelper()
  var descriptionInput by remember { mutableStateOf("") }
  var availableTimeInput by remember { mutableStateOf("") }

  val editableTasks = remember(aiPlanResult) {
    mutableStateListOf<AiGeneratedTask>().apply {
      if (aiPlanResult != null) {
        addAll(aiPlanResult.tasks)
      }
    }
  }

  val promptPresets = remember {
    listOf(
      "🎓 2h chemistry review today, 45m workout, 1h math homework tomorrow",
      "💼 45m client presentation prep today, 30m code review, 2h app release build tomorrow",
      "🧘 30m morning workout today, 15m mindfulness, 1h Sunday deep cleaning"
    )
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFFAFBFD),
    shape = GlassShapes.SheetTop,
    dragHandle = {
      Box(
        modifier = Modifier
          .padding(top = 12.dp, bottom = 8.dp)
          .size(width = 38.dp, height = 4.dp)
          .clip(CircleShape)
          .background(if (isDark) Color.White.copy(alpha = 0.2f) else Color(0xFFCBD5E1))
      )
    }
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 22.dp)
        .padding(bottom = 36.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      // Header
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(38.dp)
                .clip(ContinuousSquircleShape(12.dp))
                .background(
                  Brush.linearGradient(
                    listOf(Color(0xFF6366F1), Color(0xFF38BDF8))
                  )
                ),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = "SCHEDULE ASSISTANT",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = AccentCyan,
                letterSpacing = 1.sp
              )
              Text(
                text = "Smart Task Planner",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = if (isDark) DarkTextPrimary else TextPrimary
              )
            }
          }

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
              tint = if (isDark) Color(0xFF94A3B8) else TextTertiary
            )
          }
        }
      }

      // Input Section
      item {
        Column {
          Text(
            text = "Tell AI your plan, tasks, and estimated times:",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = if (isDark) Color(0xFFCBD5E1) else TextSecondary
          )
          Spacer(modifier = Modifier.height(8.dp))

          OutlinedTextField(
            value = descriptionInput,
            onValueChange = { descriptionInput = it },
            placeholder = {
              Text(
                text = "e.g. I need to study for 2 hours today, complete a 45m workout, do laundry tomorrow, and write a report on Monday...",
                fontSize = 13.sp,
                color = if (isDark) Color(0xFF64748B) else Color(0xFF94A3B8)
              )
            },
            modifier = Modifier
              .fillMaxWidth()
              .height(110.dp)
              .testTag("input_ai_description"),
            shape = GlassShapes.CardSmall,
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = AccentCyan,
              unfocusedBorderColor = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0),
              focusedContainerColor = if (isDark) Color(0xFF1E293B).copy(alpha = 0.6f) else Color.White,
              unfocusedContainerColor = if (isDark) Color(0xFF1E293B).copy(alpha = 0.4f) else Color.White
            )
          )

          Spacer(modifier = Modifier.height(10.dp))

          // Quick preset inspiration chips
          Text(
            text = "Quick Presets:",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isDark) Color(0xFF94A3B8) else TextTertiary
          )
          Spacer(modifier = Modifier.height(6.dp))

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            promptPresets.forEach { preset ->
              Box(
                modifier = Modifier
                  .clip(ContinuousSquircleShape(12.dp))
                  .background(if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9))
                  .border(
                    width = 1.dp,
                    color = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0),
                    shape = ContinuousSquircleShape(12.dp)
                  )
                  .tactilePress { descriptionInput = preset }
                  .padding(horizontal = 10.dp, vertical = 6.dp)
              ) {
                Text(
                  text = preset.take(35) + "...",
                  fontSize = 11.sp,
                  color = if (isDark) Color(0xFFCBD5E1) else TextPrimary
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Generate Button
          Button(
            onClick = {
              hapticHelper.click()
              if (descriptionInput.isNotBlank()) {
                onGeneratePlan(
                  descriptionInput,
                  availableTimeInput.ifBlank { null },
                  null
                )
              }
            },
            enabled = descriptionInput.isNotBlank() && !isGenerating,
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("btn_generate_ai_schedule"),
            shape = GlassShapes.Pill,
            colors = ButtonDefaults.buttonColors(
              containerColor = Color(0xFF6366F1),
              disabledContainerColor = Color(0xFF6366F1).copy(alpha = 0.4f)
            )
          ) {
            if (isGenerating) {
              CircularProgressIndicator(
                color = Color.White,
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(text = "Generating schedule...", color = Color.White)
            } else {
              Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Generate Schedule",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
              )
            }
          }
        }
      }

      // Generated Plan Result Preview
      if (editableTasks.isNotEmpty()) {
        item {
          Column(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "GENERATED SCHEDULE (${editableTasks.count { it.isSelected }} selected)",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = AccentCyan,
                letterSpacing = 1.sp
              )
            }
          }
        }

        itemsIndexed(editableTasks) { index, task ->
          AiTaskPreviewCard(
            task = task,
            isDark = isDark,
            onToggleSelect = {
              hapticHelper.click()
              val current = editableTasks[index]
              editableTasks[index] = current.copy(isSelected = !current.isSelected)
            }
          )
        }

        item {
          Spacer(modifier = Modifier.height(10.dp))
          Button(
            onClick = {
              hapticHelper.doubleClick()
              val selected = editableTasks.filter { it.isSelected }
              if (selected.isNotEmpty()) {
                onApplyTasks(selected)
              }
            },
            enabled = editableTasks.any { it.isSelected },
            modifier = Modifier
              .fillMaxWidth()
              .height(54.dp)
              .testTag("btn_apply_ai_tasks"),
            shape = GlassShapes.Pill,
            colors = ButtonDefaults.buttonColors(
              containerColor = AccentGreen
            )
          ) {
            Icon(
              imageVector = Icons.Filled.Check,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Add ${editableTasks.count { it.isSelected }} Tasks to Schedule",
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold,
              color = Color.White
            )
          }
        }
      }
    }
  }
}


@Composable
private fun AiTaskPreviewCard(
  task: AiGeneratedTask,
  isDark: Boolean,
  onToggleSelect: () -> Unit
) {
  LiquidGlassSurface(
    modifier = Modifier.fillMaxWidth(),
    shape = GlassShapes.CardMedium,
    role = if (task.isSelected) LiquidGlassRole.ACCENT_LENS else LiquidGlassRole.CONTENT_CARD,
    backgroundColor = if (isDark) Color(0xFF1E293B).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.90f),
    borderColor = if (task.isSelected) AccentCyan.copy(alpha = 0.75f) else null,
    shadowElevation = if (task.isSelected) 8.dp else 4.dp
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clickable(onClick = onToggleSelect)
        .padding(14.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f)
        ) {
          Checkbox(
            checked = task.isSelected,
            onCheckedChange = { onToggleSelect() },
            colors = CheckboxDefaults.colors(
              checkedColor = AccentCyan,
              uncheckedColor = if (isDark) Color(0xFF64748B) else Color(0xFF94A3B8)
            )
          )
          Spacer(modifier = Modifier.width(4.dp))
          Column {
            Text(
              text = task.title,
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold,
              color = if (isDark) DarkTextPrimary else TextPrimary
            )
            if (task.description.isNotBlank()) {
              Text(
                text = task.description,
                fontSize = 12.sp,
                color = if (isDark) Color(0xFF94A3B8) else TextSecondary,
                maxLines = 1
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      // Badges: Target Date | Estimated Duration | Category
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        // Date badge
        Box(
          modifier = Modifier
            .clip(GlassShapes.Badge)
            .background(AccentBlue.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.CalendarMonth,
              contentDescription = null,
              tint = AccentBlue,
              modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = task.targetDate,
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold,
              color = AccentBlue
            )
          }
        }

        // Estimated minutes badge
        Box(
          modifier = Modifier
            .clip(GlassShapes.Badge)
            .background(Color(0xFF8B5CF6).copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.Timer,
              contentDescription = null,
              tint = Color(0xFF8B5CF6),
              modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "${task.estimatedMinutes} min",
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold,
              color = Color(0xFF8B5CF6)
            )
          }
        }

        // Category pill
        Box(
          modifier = Modifier
            .clip(GlassShapes.Badge)
            .background(if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFF1F5F9))
            .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
          Text(
            text = task.category,
            fontSize = 11.sp,
            color = if (isDark) DarkTextPrimary else TextPrimary
          )
        }
      }

      // Subtasks checklist preview
      if (task.subtasks.isNotEmpty()) {
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          task.subtasks.forEach { sub ->
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(start = 6.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(4.dp)
                  .clip(CircleShape)
                  .background(AccentCyan)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = sub,
                fontSize = 11.sp,
                color = if (isDark) Color(0xFF94A3B8) else TextSecondary
              )
            }
          }
        }
      }
    }
  }
}

package com.example.ui.dialogs

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MasteryNode
import com.example.service.FocusTimerService
import com.example.ui.components.WaterBox
import com.example.ui.components.tactileGlassPress
import com.example.ui.glass.ContinuousSquircleShape
import com.example.ui.glass.GlassShapes
import com.example.ui.theme.DarkTextPrimary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.rememberHapticFeedbackHelper

private data class StudyCheckpointItem(
  val index: Int,
  val shortName: String,
  val fullTitle: String,
  val subtitle: String,
  val isDone: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MasteryNodeDetailSheet(
  node: MasteryNode,
  sheetState: SheetState,
  onDismiss: () -> Unit,
  onToggleLectures: () -> Unit,
  onToggleNotes: () -> Unit,
  onToggleLab: () -> Unit,
  onToggleAdvanced: () -> Unit,
  onTogglePriority: () -> Unit,
  onAdjustQuestions: (delta: Int) -> Unit = {},
  onAddWeightedUnits: (easy: Int, medium: Int, hard: Int) -> Unit = { _, _, _ -> },
  onUpdateDifficultyCounts: (easy: Int, medium: Int, hard: Int) -> Unit = { _, _, _ -> },
  onUpdateBugCounters: (tle: Int, edgeCase: Int, pointer: Int, logic: Int) -> Unit = { _, _, _, _ -> },
  onSaveNotesText: (String) -> Unit,
  onScheduleSprint: (MasteryNode) -> Unit = {},
  onDeleteNode: (MasteryNode) -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val hapticHelper = rememberHapticFeedbackHelper()
  val isDark = isSystemInDarkTheme()
  val trackColor = Color(node.track.colorHex)

  var notesContent by remember(node.notesText) { mutableStateOf(node.notesText) }

  val checkpoints = remember(node.lecturesDone, node.notesDone, node.labDone, node.advancedDone) {
    listOf(
      StudyCheckpointItem(
        index = 0,
        shortName = "Lectures",
        fullTitle = "Lectures & Theory",
        subtitle = "Class lectures and NCERT concepts cleared",
        isDone = node.lecturesDone
      ),
      StudyCheckpointItem(
        index = 1,
        shortName = "Notes",
        fullTitle = "Short Notes & Formulas",
        subtitle = "Key formulas and summary notes written",
        isDone = node.notesDone
      ),
      StudyCheckpointItem(
        index = 2,
        shortName = "DPP",
        fullTitle = "Practice Problems (DPP)",
        subtitle = "Daily practice sheets and module exercises done",
        isDone = node.labDone
      ),
      StudyCheckpointItem(
        index = 3,
        shortName = "PYQs",
        fullTitle = "Past Year Questions (PYQs)",
        subtitle = "JEE Main & Advanced past questions practiced",
        isDone = node.advancedDone
      )
    )
  }

  val serviceState by FocusTimerService.serviceState.collectAsState()
  val isThisChapterTimerActive = serviceState.chapterId == node.id &&
    (serviceState.isRunning || serviceState.isPaused || serviceState.remainingSeconds > 0)

  val defaultCheckpointIdx = remember(node.id, node.lecturesDone, node.notesDone, node.labDone, node.advancedDone) {
    when {
      !node.lecturesDone -> 0
      !node.notesDone -> 1
      !node.labDone -> 2
      !node.advancedDone -> 3
      else -> 0
    }
  }

  var selectedCheckpointIndex by remember(node.id) {
    mutableIntStateOf(
      if (isThisChapterTimerActive && serviceState.checkpointIndex in 0..3) {
        serviceState.checkpointIndex
      } else {
        defaultCheckpointIdx
      }
    )
  }

  var selectedPresetMinutes by remember(node.id) { mutableIntStateOf(25) }

  val activeCheckpoint = checkpoints.getOrElse(
    if (isThisChapterTimerActive && serviceState.checkpointIndex in 0..3) {
      serviceState.checkpointIndex
    } else {
      selectedCheckpointIndex.coerceIn(0, 3)
    }
  ) { checkpoints.first() }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = if (isDark) Color(0xFF0F172A).copy(alpha = 0.96f) else Color(0xFFFFFFFF).copy(alpha = 0.98f),
    scrimColor = Color.Black.copy(alpha = 0.60f),
    shape = GlassShapes.SheetTop,
    modifier = modifier.testTag("mastery_node_detail_sheet")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 32.dp)
    ) {
      // 1. Minimal Header Bar: Subject Pill + Important Toggle + Close Button
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Box(
            modifier = Modifier
              .clip(ContinuousSquircleShape(10.dp))
              .background(trackColor.copy(alpha = if (isDark) 0.18f else 0.12f))
              .border(0.5.dp, trackColor.copy(alpha = 0.35f), ContinuousSquircleShape(10.dp))
              .padding(horizontal = 10.dp, vertical = 5.dp)
          ) {
            Text(
              text = node.track.displayName.uppercase(),
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold,
              color = trackColor,
              letterSpacing = 0.8.sp
            )
          }

          // Important Star Toggle Pill
          Row(
            modifier = Modifier
              .clip(ContinuousSquircleShape(10.dp))
              .background(
                if (node.isPriority) Color(0xFFF59E0B).copy(alpha = 0.16f)
                else if (isDark) Color(0xFF1E293B).copy(alpha = 0.6f) else Color(0xFFF1F5F9)
              )
              .border(
                0.5.dp,
                if (node.isPriority) Color(0xFFF59E0B).copy(alpha = 0.4f)
                else if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0),
                ContinuousSquircleShape(10.dp)
              )
              .tactileGlassPress {
                hapticHelper.click()
                onTogglePriority()
              }
              .padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = if (node.isPriority) Icons.Filled.Star else Icons.Filled.BookmarkBorder,
              contentDescription = null,
              tint = if (node.isPriority) Color(0xFFF59E0B) else (if (isDark) Color(0xFF94A3B8) else TextSecondary),
              modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = if (node.isPriority) "Important" else "Mark Important",
              fontSize = 10.sp,
              fontWeight = FontWeight.SemiBold,
              color = if (node.isPriority) Color(0xFFF59E0B) else (if (isDark) Color(0xFF94A3B8) else TextSecondary)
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
            tint = if (isDark) Color(0xFF94A3B8) else TextSecondary
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Chapter Title & Simple Status
      Text(
        text = node.title,
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        color = if (isDark) DarkTextPrimary else TextPrimary,
        lineHeight = 28.sp
      )

      Spacer(modifier = Modifier.height(4.dp))

      Text(
        text = "${node.completedMilestonesCount}/4 Checkpoints Done  •  ${node.questionsSolved} Questions Solved",
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = if (isDark) Color(0xFF94A3B8) else TextSecondary
      )

      Spacer(modifier = Modifier.height(18.dp))

      // 2. Embedded Pomodoro Focus Timer linked to the 4 Study Checkpoints
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "CHECKPOINT FOCUS TIMER",
          fontSize = 10.sp,
          fontWeight = FontWeight.SemiBold,
          color = if (isDark) Color(0xFF94A3B8) else TextSecondary,
          letterSpacing = 1.4.sp
        )
        if (isThisChapterTimerActive) {
          Text(
            text = if (serviceState.isRunning && !serviceState.isPaused) "LIVE IN NOTIFICATION" else "PAUSED",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = trackColor
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      WaterBox(
        shape = GlassShapes.Pill,
        modifier = Modifier.testTag("chapter_pomodoro_timer_card")
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
        ) {
          // Checkpoint Target Selector Row (4 Study Checkpoints)
          Text(
            text = "Focus Target: ${activeCheckpoint.fullTitle}",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isDark) DarkTextPrimary else TextPrimary
          )

          Spacer(modifier = Modifier.height(8.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            checkpoints.forEach { cp ->
              val isSelected = cp.index == activeCheckpoint.index
              Box(
                modifier = Modifier
                  .weight(1f)
                  .clip(ContinuousSquircleShape(10.dp))
                  .background(
                    if (isSelected) trackColor.copy(alpha = if (isDark) 0.24f else 0.14f)
                    else if (isDark) Color(0xFF1E293B).copy(alpha = 0.65f) else Color(0xFFF1F5F9)
                  )
                  .border(
                    width = 0.8.dp,
                    color = if (isSelected) trackColor else Color.Transparent,
                    shape = ContinuousSquircleShape(10.dp)
                  )
                  .tactileGlassPress {
                    hapticHelper.click()
                    selectedCheckpointIndex = cp.index
                  }
                  .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.Center
                ) {
                  if (cp.isDone) {
                    Icon(
                      imageVector = Icons.Filled.Check,
                      contentDescription = null,
                      tint = trackColor,
                      modifier = Modifier.size(11.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                  }
                  Text(
                    text = cp.shortName,
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) trackColor else (if (isDark) Color(0xFF94A3B8) else TextSecondary)
                  )
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Timer Display + Duration Presets / Active Controls
          val displaySeconds = if (isThisChapterTimerActive) {
            serviceState.remainingSeconds
          } else {
            selectedPresetMinutes * 60
          }
          val totalSeconds = if (isThisChapterTimerActive) {
            serviceState.totalSeconds.coerceAtLeast(1)
          } else {
            (selectedPresetMinutes * 60).coerceAtLeast(1)
          }
          val mins = displaySeconds / 60
          val secs = displaySeconds % 60
          val formattedClock = String.format("%02d:%02d", mins, secs)

          val progressFraction = if (isThisChapterTimerActive) {
            ((totalSeconds - displaySeconds).toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
          } else {
            0f
          }
          val animatedTimerProgress by animateFloatAsState(
            targetValue = progressFraction,
            animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
            label = "chapterPomodoroProgress"
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier
                  .size(38.dp)
                  .clip(CircleShape)
                  .background(trackColor.copy(alpha = if (isDark) 0.20f else 0.12f)),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Filled.Timer,
                  contentDescription = "Pomodoro Timer",
                  tint = trackColor,
                  modifier = Modifier.size(20.dp)
                )
              }
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(
                  text = formattedClock,
                  fontSize = 28.sp,
                  fontWeight = FontWeight.Bold,
                  fontFamily = FontFamily.Monospace,
                  color = if (isDark) DarkTextPrimary else TextPrimary
                )
                Text(
                  text = if (isThisChapterTimerActive) {
                    "Studying ${activeCheckpoint.shortName}"
                  } else {
                    "Pomodoro Focus Session"
                  },
                  fontSize = 11.sp,
                  color = if (isDark) Color(0xFF94A3B8) else TextSecondary
                )
              }
            }

            if (!isThisChapterTimerActive) {
              // Duration Presets: 25m, 45m, 60m
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(25, 45, 60).forEach { preset ->
                  val isPresetSelected = selectedPresetMinutes == preset
                  Box(
                    modifier = Modifier
                      .clip(ContinuousSquircleShape(10.dp))
                      .background(
                        if (isPresetSelected) trackColor.copy(alpha = if (isDark) 0.22f else 0.14f)
                        else if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9)
                      )
                      .border(
                        0.5.dp,
                        if (isPresetSelected) trackColor else (if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)),
                        ContinuousSquircleShape(10.dp)
                      )
                      .tactileGlassPress {
                        hapticHelper.click()
                        selectedPresetMinutes = preset
                      }
                      .padding(horizontal = 10.dp, vertical = 6.dp)
                  ) {
                    Text(
                      text = "${preset}m",
                      fontSize = 11.sp,
                      fontWeight = if (isPresetSelected) FontWeight.Bold else FontWeight.Medium,
                      color = if (isPresetSelected) trackColor else (if (isDark) Color(0xFF94A3B8) else TextSecondary)
                    )
                  }
                }
              }
            } else {
              // +5m Quick Button while running
              Box(
                modifier = Modifier
                  .clip(ContinuousSquircleShape(10.dp))
                  .background(trackColor.copy(alpha = if (isDark) 0.18f else 0.12f))
                  .border(0.5.dp, trackColor.copy(alpha = 0.4f), ContinuousSquircleShape(10.dp))
                  .tactileGlassPress {
                    hapticHelper.click()
                    FocusTimerService.adjustTime(context, 5)
                  }
                  .padding(horizontal = 10.dp, vertical = 6.dp)
              ) {
                Text(
                  text = "+5 min",
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  color = trackColor
                )
              }
            }
          }

          if (isThisChapterTimerActive) {
            Spacer(modifier = Modifier.height(12.dp))
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(ContinuousSquircleShape(3.dp))
                .background(if (isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0))
            ) {
              if (animatedTimerProgress > 0f) {
                Box(
                  modifier = Modifier
                    .fillMaxWidth(animatedTimerProgress.coerceIn(0.02f, 1f))
                    .fillMaxHeight()
                    .clip(ContinuousSquircleShape(3.dp))
                    .background(
                      Brush.horizontalGradient(
                        listOf(trackColor, Color(0xFF34D399))
                      )
                    )
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          // Action Row: Start Focus OR Pause/Resume + Done Checkpoint + Stop
          if (!isThisChapterTimerActive) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(ContinuousSquircleShape(12.dp))
                .background(trackColor)
                .tactileGlassPress {
                  hapticHelper.heavyClick()
                  FocusTimerService.startChapterTimer(
                    context = context,
                    chapterId = node.id,
                    chapterTitle = node.title,
                    subjectName = node.track.displayName,
                    checkpointIndex = activeCheckpoint.index,
                    checkpointLabel = activeCheckpoint.fullTitle,
                    accentColorHex = node.track.colorHex,
                    durationSeconds = selectedPresetMinutes * 60
                  )
                }
                .padding(vertical = 11.dp)
                .testTag("start_chapter_focus_button"),
              contentAlignment = Alignment.Center
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Filled.PlayArrow,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Start ${selectedPresetMinutes}m Focus • ${activeCheckpoint.shortName}",
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Bold,
                  color = Color.White
                )
              }
            }
          } else {
            val isRunningNow = serviceState.isRunning && !serviceState.isPaused
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              // Pause / Resume
              Box(
                modifier = Modifier
                  .weight(1f)
                  .clip(ContinuousSquircleShape(12.dp))
                  .background(if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9))
                  .border(0.5.dp, trackColor.copy(alpha = 0.4f), ContinuousSquircleShape(12.dp))
                  .tactileGlassPress {
                    hapticHelper.click()
                    if (isRunningNow) {
                      FocusTimerService.pauseTimer(context)
                    } else {
                      FocusTimerService.resumeTimer(context)
                    }
                  }
                  .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = if (isRunningNow) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = trackColor,
                    modifier = Modifier.size(15.dp)
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = if (isRunningNow) "Pause" else "Resume",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = trackColor
                  )
                }
              }

              // Done Checkpoint
              Box(
                modifier = Modifier
                  .weight(1.3f)
                  .clip(ContinuousSquircleShape(12.dp))
                  .background(Color(0xFF10B981))
                  .tactileGlassPress {
                    hapticHelper.heavyClick()
                    FocusTimerService.completeTask(context)
                  }
                  .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = "Done ${activeCheckpoint.shortName}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                  )
                }
              }

              // Stop Button
              Box(
                modifier = Modifier
                  .clip(ContinuousSquircleShape(12.dp))
                  .background(Color(0xFFEF4444).copy(alpha = 0.14f))
                  .border(0.5.dp, Color(0xFFEF4444).copy(alpha = 0.35f), ContinuousSquircleShape(12.dp))
                  .tactileGlassPress {
                    hapticHelper.click()
                    FocusTimerService.stopTimer(context)
                  }
                  .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Filled.Stop,
                  contentDescription = "Stop Focus",
                  tint = Color(0xFFEF4444),
                  modifier = Modifier.size(16.dp)
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      // 3. Simple Question Counter Card (No points, no multipliers)
      Text(
        text = "QUESTIONS PRACTICED",
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        color = if (isDark) Color(0xFF94A3B8) else TextSecondary,
        letterSpacing = 1.4.sp
      )

      Spacer(modifier = Modifier.height(8.dp))

      WaterBox(shape = GlassShapes.Pill) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column {
            Text(
              text = "${node.questionsSolved}",
              fontSize = 32.sp,
              fontWeight = FontWeight.Bold,
              color = trackColor
            )
            Text(
              text = "Total Questions Solved",
              fontSize = 12.sp,
              color = if (isDark) Color(0xFF94A3B8) else TextSecondary
            )
          }

          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            // -1 Button
            Box(
              modifier = Modifier
                .clip(ContinuousSquircleShape(10.dp))
                .background(if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9))
                .border(0.5.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0), ContinuousSquircleShape(10.dp))
                .tactileGlassPress {
                  hapticHelper.click()
                  onAdjustQuestions(-1)
                }
                .padding(horizontal = 11.dp, vertical = 8.dp)
            ) {
              Text(
                text = "-1",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (isDark) Color(0xFFCBD5E1) else TextSecondary
              )
            }

            // +1, +5, +10 Quick Increment Buttons
            listOf(1, 5, 10).forEach { amount ->
              Box(
                modifier = Modifier
                  .clip(ContinuousSquircleShape(10.dp))
                  .background(trackColor.copy(alpha = if (isDark) 0.20f else 0.12f))
                  .border(0.5.dp, trackColor.copy(alpha = 0.4f), ContinuousSquircleShape(10.dp))
                  .tactileGlassPress {
                    hapticHelper.click()
                    onAdjustQuestions(amount)
                  }
                  .padding(horizontal = 11.dp, vertical = 8.dp)
              ) {
                Text(
                  text = "+$amount",
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                  color = trackColor
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      // 4. 4 Study Checkpoints (with direct Pomodoro trigger on each row)
      Text(
        text = "4 STUDY CHECKPOINTS",
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        color = if (isDark) Color(0xFF94A3B8) else TextSecondary,
        letterSpacing = 1.4.sp
      )

      Spacer(modifier = Modifier.height(8.dp))

      WaterBox(shape = GlassShapes.Pill) {
        Column(modifier = Modifier.padding(14.dp)) {
          MilestoneRow(
            title = "Lectures & Theory",
            subtitle = "Class lectures and NCERT concepts cleared",
            isDone = node.lecturesDone,
            isFocusing = isThisChapterTimerActive && serviceState.checkpointIndex == 0,
            color = trackColor,
            isDark = isDark,
            onToggle = onToggleLectures,
            onStartFocus = {
              selectedCheckpointIndex = 0
              FocusTimerService.startChapterTimer(
                context = context,
                chapterId = node.id,
                chapterTitle = node.title,
                subjectName = node.track.displayName,
                checkpointIndex = 0,
                checkpointLabel = "Lectures & Theory",
                accentColorHex = node.track.colorHex,
                durationSeconds = selectedPresetMinutes * 60
              )
            }
          )
          Spacer(modifier = Modifier.height(8.dp))
          MilestoneRow(
            title = "Short Notes & Formulas",
            subtitle = "Key formulas and summary notes written",
            isDone = node.notesDone,
            isFocusing = isThisChapterTimerActive && serviceState.checkpointIndex == 1,
            color = trackColor,
            isDark = isDark,
            onToggle = onToggleNotes,
            onStartFocus = {
              selectedCheckpointIndex = 1
              FocusTimerService.startChapterTimer(
                context = context,
                chapterId = node.id,
                chapterTitle = node.title,
                subjectName = node.track.displayName,
                checkpointIndex = 1,
                checkpointLabel = "Short Notes & Formulas",
                accentColorHex = node.track.colorHex,
                durationSeconds = selectedPresetMinutes * 60
              )
            }
          )
          Spacer(modifier = Modifier.height(8.dp))
          MilestoneRow(
            title = "Practice Problems (DPP)",
            subtitle = "Daily practice sheets and module exercises done",
            isDone = node.labDone,
            isFocusing = isThisChapterTimerActive && serviceState.checkpointIndex == 2,
            color = trackColor,
            isDark = isDark,
            onToggle = onToggleLab,
            onStartFocus = {
              selectedCheckpointIndex = 2
              FocusTimerService.startChapterTimer(
                context = context,
                chapterId = node.id,
                chapterTitle = node.title,
                subjectName = node.track.displayName,
                checkpointIndex = 2,
                checkpointLabel = "Practice Problems (DPP)",
                accentColorHex = node.track.colorHex,
                durationSeconds = selectedPresetMinutes * 60
              )
            }
          )
          Spacer(modifier = Modifier.height(8.dp))
          MilestoneRow(
            title = "Past Year Questions (PYQs)",
            subtitle = "JEE Main & Advanced past questions practiced",
            isDone = node.advancedDone,
            isFocusing = isThisChapterTimerActive && serviceState.checkpointIndex == 3,
            color = trackColor,
            isDark = isDark,
            onToggle = onToggleAdvanced,
            onStartFocus = {
              selectedCheckpointIndex = 3
              FocusTimerService.startChapterTimer(
                context = context,
                chapterId = node.id,
                chapterTitle = node.title,
                subjectName = node.track.displayName,
                checkpointIndex = 3,
                checkpointLabel = "Past Year Questions (PYQs)",
                accentColorHex = node.track.colorHex,
                durationSeconds = selectedPresetMinutes * 60
              )
            }
          )
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      // 5. Simple Chapter Notes
      Text(
        text = "CHAPTER NOTES",
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        color = if (isDark) Color(0xFF94A3B8) else TextSecondary,
        letterSpacing = 1.4.sp
      )

      Spacer(modifier = Modifier.height(8.dp))

      OutlinedTextField(
        value = notesContent,
        onValueChange = { notesContent = it },
        modifier = Modifier
          .fillMaxWidth()
          .height(120.dp),
        placeholder = {
          Text(
            text = "Write important formulas, concepts, or reminders for this chapter...",
            fontSize = 13.sp,
            color = if (isDark) Color(0xFF64748B) else Color(0xFF94A3B8)
          )
        },
        shape = GlassShapes.CardSmall,
        colors = OutlinedTextFieldDefaults.colors(
          focusedContainerColor = if (isDark) Color(0xFF1E293B).copy(alpha = 0.5f) else Color.White,
          unfocusedContainerColor = if (isDark) Color(0xFF1E293B).copy(alpha = 0.3f) else Color(0xFFF8FAFC),
          focusedBorderColor = trackColor,
          unfocusedBorderColor = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
        )
      )

      Spacer(modifier = Modifier.height(12.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        // Delete Chapter Option
        Row(
          modifier = Modifier
            .tactileGlassPress {
              hapticHelper.heavyClick()
              onDeleteNode(node)
            }
            .padding(vertical = 8.dp, horizontal = 4.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = Icons.Filled.DeleteOutline,
            contentDescription = "Delete Chapter",
            tint = Color(0xFFEF4444),
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "Delete Chapter",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFFEF4444)
          )
        }

        // Save Notes Button
        Box(
          modifier = Modifier
            .clip(ContinuousSquircleShape(12.dp))
            .background(trackColor)
            .tactileGlassPress {
              hapticHelper.click()
              onSaveNotesText(notesContent)
            }
            .padding(horizontal = 16.dp, vertical = 9.dp)
        ) {
          Text(
            text = "Save Notes",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
          )
        }
      }
    }
  }
}

@Composable
private fun MilestoneRow(
  title: String,
  subtitle: String,
  isDone: Boolean,
  isFocusing: Boolean,
  color: Color,
  isDark: Boolean,
  onToggle: () -> Unit,
  onStartFocus: () -> Unit
) {
  val hapticHelper = rememberHapticFeedbackHelper()
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(ContinuousSquircleShape(12.dp))
      .background(
        when {
          isFocusing -> color.copy(alpha = if (isDark) 0.18f else 0.12f)
          isDone -> color.copy(alpha = if (isDark) 0.12f else 0.08f)
          else -> Color.Transparent
        }
      )
      .tactileGlassPress {
        if (!isDone) hapticHelper.heavyClick() else hapticHelper.click()
        onToggle()
      }
      .padding(horizontal = 8.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Box(
      modifier = Modifier
        .size(22.dp)
        .clip(CircleShape)
        .background(if (isDone) color else Color.Transparent)
        .border(
          1.2.dp,
          if (isDone) color else (if (isDark) Color(0xFF475569) else Color(0xFFCBD5E1)),
          CircleShape
        ),
      contentAlignment = Alignment.Center
    ) {
      if (isDone) {
        Icon(
          imageVector = Icons.Filled.Check,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(14.dp)
        )
      }
    }

    Spacer(modifier = Modifier.width(10.dp))

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        fontSize = 13.sp,
        fontWeight = if (isDone || isFocusing) FontWeight.Bold else FontWeight.Medium,
        color = if (isDark) DarkTextPrimary else TextPrimary
      )
      Text(
        text = subtitle,
        fontSize = 11.sp,
        color = if (isDark) Color(0xFF94A3B8) else TextSecondary
      )
    }

    Spacer(modifier = Modifier.width(8.dp))

    // Quick Focus Trigger Button for this specific checkpoint
    Box(
      modifier = Modifier
        .clip(GlassShapes.Badge)
        .background(
          if (isFocusing) color
          else color.copy(alpha = if (isDark) 0.18f else 0.12f)
        )
        .tactileGlassPress {
          hapticHelper.click()
          onStartFocus()
        }
        .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Filled.Timer,
          contentDescription = "Focus on $title",
          tint = if (isFocusing) Color.White else color,
          modifier = Modifier.size(12.dp)
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
          text = if (isFocusing) "Active" else "Focus",
          fontSize = 10.sp,
          fontWeight = FontWeight.Bold,
          color = if (isFocusing) Color.White else color
        )
      }
    }
  }
}

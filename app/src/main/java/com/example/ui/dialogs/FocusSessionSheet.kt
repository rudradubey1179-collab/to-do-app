package com.example.ui.dialogs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import com.example.ui.components.tactilePress
import com.example.util.rememberHapticFeedbackHelper
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Task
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
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

data class FocusRhythm(
  val title: String,
  val durationMinutes: Int,
  val subtitle: String,
  val icon: ImageVector,
  val accentColor: Color
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusSessionSheet(
  sheetState: SheetState,
  task: Task?,
  totalSeconds: Int,
  remainingSeconds: Int,
  isRunning: Boolean,
  onToggleTimer: () -> Unit,
  onAdjustMinutes: (Int) -> Unit,
  onSetPresetMinutes: (Int) -> Unit,
  onResetToDefault: () -> Unit,
  onComplete: () -> Unit,
  onDismiss: () -> Unit
) {
  if (task == null) return
  val isDark = isSystemInDarkTheme()
  val hapticHelper = rememberHapticFeedbackHelper()

  val minutes = remainingSeconds / 60
  val seconds = remainingSeconds % 60
  val formattedTime = String.format("%02d:%02d", minutes, seconds)
  val targetMinutes = (totalSeconds / 60).coerceAtLeast(1)

  // Curated Focus Rhythms (Premium conceptual archetypes)
  val rhythms = remember {
    listOf(
      FocusRhythm(
        title = "Sprint",
        durationMinutes = 15,
        subtitle = "Quick tactical burst",
        icon = Icons.Filled.Bolt,
        accentColor = Color(0xFFF59E0B)
      ),
      FocusRhythm(
        title = "Flow",
        durationMinutes = 24,
        subtitle = "Aura optimal rhythm",
        icon = Icons.Filled.AutoAwesome,
        accentColor = AccentCyan
      ),
      FocusRhythm(
        title = "Deep Work",
        durationMinutes = 45,
        subtitle = "Complex solving",
        icon = Icons.Filled.Psychology,
        accentColor = AccentBlue
      ),
      FocusRhythm(
        title = "Zen Mode",
        durationMinutes = 60,
        subtitle = "Uninterrupted mastery",
        icon = Icons.Filled.DarkMode,
        accentColor = Color(0xFF8B5CF6)
      )
    )
  }

  val activeRhythm = rhythms.firstOrNull { it.durationMinutes == targetMinutes }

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
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp)
        .padding(bottom = 36.dp)
        .verticalScroll(rememberScrollState()),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      // Top header bar
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = "FOCUS RHYTHM",
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              color = AccentCyan,
              letterSpacing = 1.2.sp
            )
            Spacer(modifier = Modifier.width(8.dp))
            // Auto-saved persistent indicator
            Box(
              modifier = Modifier
                .clip(GlassShapes.MicroBadge)
                .background(AccentGreen.copy(alpha = 0.15f))
                .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
              Text(
                text = "Auto-Persisted",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = AccentGreen
              )
            }
          }
          Spacer(modifier = Modifier.height(3.dp))
          Text(
            text = task.title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDark) DarkTextPrimary else TextPrimary,
            maxLines = 1
          )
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

      Spacer(modifier = Modifier.height(16.dp))

      // Interactive Rotary Glass Dial with touch tracking
      InteractiveGlassRotaryDial(
        remainingSeconds = remainingSeconds,
        totalSeconds = totalSeconds,
        formattedTime = formattedTime,
        isRunning = isRunning,
        activeRhythmName = activeRhythm?.title ?: "${targetMinutes}m Focus",
        isDark = isDark,
        onDurationScattered = { newMinutes ->
          onSetPresetMinutes(newMinutes)
        }
      )

      Spacer(modifier = Modifier.height(12.dp))

      // Tactile Micro-adjustment Row (-1m, Reset 24m, +1m)
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFF1F5F9))
            .tactilePress { onAdjustMinutes(-1) },
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Filled.Remove,
            contentDescription = "Minus 1 min",
            tint = if (isDark) DarkTextPrimary else TextPrimary,
            modifier = Modifier.size(16.dp)
          )
        }

        // Reset to Aura Default 24m pill
        Box(
          modifier = Modifier
            .clip(ContinuousSquircleShape(12.dp))
            .background(
              if (targetMinutes == 24) AccentCyan.copy(alpha = 0.15f)
              else (if (isDark) Color.White.copy(alpha = 0.06f) else Color(0xFFF1F5F9))
            )
            .border(
              width = 1.dp,
              color = if (targetMinutes == 24) AccentCyan.copy(alpha = 0.5f) else Color.Transparent,
              shape = ContinuousSquircleShape(12.dp)
            )
            .tactilePress(onClick = onResetToDefault)
            .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.RestartAlt,
              contentDescription = null,
              tint = AccentCyan,
              modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "Reset 24m Flow",
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold,
              color = AccentCyan
            )
          }
        }

        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFF1F5F9))
            .tactilePress { onAdjustMinutes(1) },
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = "Plus 1 min",
            tint = if (isDark) DarkTextPrimary else TextPrimary,
            modifier = Modifier.size(16.dp)
          )
        }
      }

      Spacer(modifier = Modifier.height(24.dp))

      // Section: Curated Focus Rhythms (Premium interactive cards)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "FOCUS RHYTHMS",
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          color = if (isDark) Color(0xFF94A3B8) else TextSecondary,
          letterSpacing = 1.sp
        )
        Text(
          text = "Tap to tune dial",
          fontSize = 11.sp,
          color = if (isDark) Color(0xFF64748B) else TextTertiary
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        items(rhythms) { rhythm ->
          val isSelected = targetMinutes == rhythm.durationMinutes
          FocusRhythmCard(
            rhythm = rhythm,
            isSelected = isSelected,
            isDark = isDark,
            onClick = { onSetPresetMinutes(rhythm.durationMinutes) }
          )
        }
      }

      Spacer(modifier = Modifier.height(26.dp))

      // Main Session Controls (Play/Pause, Complete)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        // Toggle play/pause
        Button(
          onClick = {
            hapticHelper.click()
            onToggleTimer()
          },
          modifier = Modifier
            .weight(1f)
            .height(54.dp)
            .testTag("btn_toggle_focus_timer"),
          shape = GlassShapes.Pill,
          colors = ButtonDefaults.buttonColors(
            containerColor = if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9)
          )
        ) {
          Icon(
            imageVector = if (isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            contentDescription = if (isRunning) "Pause" else "Play",
            tint = if (isDark) DarkTextPrimary else TextPrimary,
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = if (isRunning) "Pause" else "Start Focus",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isDark) DarkTextPrimary else TextPrimary
          )
        }

        // Complete Task button
        Button(
          onClick = {
            hapticHelper.heavyClick()
            onComplete()
          },
          modifier = Modifier
            .weight(1.2f)
            .height(54.dp)
            .testTag("btn_complete_focus_task"),
          shape = GlassShapes.Pill,
          colors = ButtonDefaults.buttonColors(
            containerColor = AccentGreen
          )
        ) {
          Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = "Complete Task",
            tint = Color.White,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Complete Task",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      Text(
        text = "• Session progress is remembered per task even if the app closes.",
        fontSize = 11.sp,
        color = if (isDark) Color(0xFF64748B) else TextTertiary
      )
    }
  }
}

/**
 * Interactive Rotary Glass Dial with touch gesture tracking,
 * luminous outer tick marks, draggable thumb knob, and dynamic center readout.
 */
@Composable
private fun InteractiveGlassRotaryDial(
  remainingSeconds: Int,
  totalSeconds: Int,
  formattedTime: String,
  isRunning: Boolean,
  activeRhythmName: String,
  isDark: Boolean,
  onDurationScattered: (Int) -> Unit
) {
  var sizeState by remember { mutableStateOf(IntSize.Zero) }

  val progress = if (totalSeconds > 0) {
    (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
  } else 0f

  val animatedSweepState = animateFloatAsState(
    targetValue = progress * 360f,
    label = "dialSweep"
  )

  val trackColor = if (isDark) Color(0xFF1E293B).copy(alpha = 0.6f) else Color(0xFFE2E8F0).copy(alpha = 0.7f)
  val tickColor = if (isDark) Color.White.copy(alpha = 0.25f) else Color(0xFF94A3B8).copy(alpha = 0.5f)

  val hapticHelper = rememberHapticFeedbackHelper()
  var lastMins by remember { mutableIntStateOf(0) }

  Box(
    modifier = Modifier
      .size(230.dp)
      .onSizeChanged { sizeState = it }
      .pointerInput(isRunning) {
        if (!isRunning) {
          detectTapGestures { offset ->
            hapticHelper.click()
            val center = Offset(sizeState.width / 2f, sizeState.height / 2f)
            val dx = offset.x - center.x
            val dy = offset.y - center.y
            var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
            if (angle < 0) angle += 360f
            val calculatedMins = ((angle / 360f) * 60f).toInt().coerceIn(5, 60)
            lastMins = calculatedMins
            onDurationScattered(calculatedMins)
          }
        }
      }
      .pointerInput(isRunning) {
        if (!isRunning) {
          detectDragGestures(
            onDragStart = { offset ->
              hapticHelper.click()
              val center = Offset(sizeState.width / 2f, sizeState.height / 2f)
              val dx = offset.x - center.x
              val dy = offset.y - center.y
              var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
              if (angle < 0) angle += 360f
              val calculatedMins = ((angle / 360f) * 60f).toInt().coerceIn(5, 60)
              if (calculatedMins != lastMins) {
                lastMins = calculatedMins
                onDurationScattered(calculatedMins)
              }
            },
            onDragEnd = {
              hapticHelper.tick()
            },
            onDragCancel = {
              hapticHelper.tick()
            },
            onDrag = { change, _ ->
              change.consume()
              val center = Offset(sizeState.width / 2f, sizeState.height / 2f)
              val touch = change.position
              val dx = touch.x - center.x
              val dy = touch.y - center.y

              var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
              if (angle < 0) angle += 360f

              val calculatedMins = ((angle / 360f) * 60f).toInt().coerceIn(5, 60)
              if (calculatedMins != lastMins) {
                hapticHelper.tick()
                lastMins = calculatedMins
                onDurationScattered(calculatedMins)
              }
            }
          )
        }
      },
    contentAlignment = Alignment.Center
  ) {
    Spacer(
      modifier = Modifier
        .size(220.dp)
        .drawWithCache {
          val strokeWidthPx = 14.dp.toPx()
          val arcSize = size.width - strokeWidthPx
          val radius = arcSize / 2f
          val center = Offset(size.width / 2f, size.height / 2f)
          val trackStroke = Stroke(width = strokeWidthPx)
          val arcStroke = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
          val arcTopLeft = Offset(strokeWidthPx / 2f, strokeWidthPx / 2f)
          val arcBoxSize = Size(arcSize, arcSize)
          val activeGlowBrush = Brush.sweepGradient(
            listOf(
              Color(0xFF38BDF8),
              Color(0xFF3B82F6),
              Color(0xFF6366F1),
              Color(0xFF38BDF8)
            )
          )

          // Precompute 24 static Swiss dial tick mark coordinates once per layout size
          val tickCount = 24
          val tickStarts = Array(tickCount) { Offset.Zero }
          val tickEnds = Array(tickCount) { Offset.Zero }
          val tickIsMajor = BooleanArray(tickCount)
          val majorLen = 7.dp.toPx()
          val minorLen = 4.dp.toPx()
          val outerOffset = 1.dp.toPx()
          val majorStroke = 2.dp.toPx()
          val minorStroke = 1.dp.toPx()
          val majorTickColor = AccentCyan.copy(alpha = 0.8f)

          for (i in 0 until tickCount) {
            val angleDeg = (i * (360f / tickCount)) - 90f
            val rad = angleDeg * (PI.toFloat() / 180f)
            val isMajor = i % 6 == 0 || i == (24 * tickCount / 60)
            tickIsMajor[i] = isMajor
            val innerR = radius - strokeWidthPx / 2f - (if (isMajor) majorLen else minorLen)
            val outerR = radius - strokeWidthPx / 2f - outerOffset
            val cosR = cos(rad)
            val sinR = sin(rad)
            tickStarts[i] = Offset(center.x + innerR * cosR, center.y + innerR * sinR)
            tickEnds[i] = Offset(center.x + outerR * cosR, center.y + outerR * sinR)
          }

          val thumbOuterGlowR = 16.dp.toPx()
          val thumbRingR = 10.dp.toPx()
          val thumbCoreR = 4.dp.toPx()
          val thumbGlowColor = AccentCyan.copy(alpha = 0.35f)
          val thumbCoreColor = Color(0xFF0F172A)

          onDrawBehind {
            val sweep = animatedSweepState.value

            // 1. Frosted Glass Background Track
            drawCircle(
              color = trackColor,
              radius = radius,
              center = center,
              style = trackStroke
            )

            // 2. Concentric Swiss Dial Tick Marks (cached coordinates)
            for (i in 0 until tickCount) {
              val isMajor = tickIsMajor[i]
              drawLine(
                color = if (isMajor) majorTickColor else tickColor,
                start = tickStarts[i],
                end = tickEnds[i],
                strokeWidth = if (isMajor) majorStroke else minorStroke,
                cap = StrokeCap.Round
              )
            }

            // 3. Active Luminous Progress Arc
            if (sweep > 0f) {
              drawArc(
                brush = activeGlowBrush,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcBoxSize,
                style = arcStroke
              )
            }

            // 4. Draggable Thumb Knob at head of the arc
            val thumbAngleDeg = sweep - 90f
            val thumbRad = thumbAngleDeg * (PI.toFloat() / 180f)
            val thumbCenter = Offset(
              center.x + radius * cos(thumbRad),
              center.y + radius * sin(thumbRad)
            )

            drawCircle(
              color = thumbGlowColor,
              radius = thumbOuterGlowR,
              center = thumbCenter
            )
            drawCircle(
              color = Color.White,
              radius = thumbRingR,
              center = thumbCenter
            )
            drawCircle(
              color = thumbCoreColor,
              radius = thumbCoreR,
              center = thumbCenter
            )
          }
        }
    )

    // Floating Center Display
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      // Focus Rhythm Badge
      Box(
        modifier = Modifier
          .clip(GlassShapes.Badge)
          .background(if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFF1F5F9))
          .padding(horizontal = 8.dp, vertical = 2.dp)
      ) {
        Text(
          text = activeRhythmName,
          fontSize = 11.sp,
          fontWeight = FontWeight.SemiBold,
          color = AccentCyan
        )
      }

      Spacer(modifier = Modifier.height(4.dp))

      Text(
        text = formattedTime,
        fontSize = 42.sp,
        fontWeight = FontWeight.ExtraBold,
        color = if (isDark) DarkTextPrimary else TextPrimary,
        letterSpacing = (-1.5).sp
      )

      Spacer(modifier = Modifier.height(2.dp))

      Text(
        text = if (isRunning) "Focusing" else "Drag ring to sculpt",
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        color = if (isRunning) AccentGreen else (if (isDark) Color(0xFF94A3B8) else TextSecondary)
      )
    }
  }
}

/**
 * Premium Focus Rhythm Card:
 * Frosted glass container with glowing aura icon, rhythm name, and subtitle.
 */
@Composable
private fun FocusRhythmCard(
  rhythm: FocusRhythm,
  isSelected: Boolean,
  isDark: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val bgColor = if (isSelected) {
    if (isDark) rhythm.accentColor.copy(alpha = 0.22f) else rhythm.accentColor.copy(alpha = 0.14f)
  } else {
    if (isDark) Color(0xFF1E293B).copy(alpha = 0.62f) else Color.White.copy(alpha = 0.85f)
  }

  LiquidGlassSurface(
    modifier = modifier.width(135.dp),
    shape = GlassShapes.CardMedium,
    role = if (isSelected) LiquidGlassRole.ACCENT_LENS else LiquidGlassRole.CONTENT_CARD,
    backgroundColor = bgColor,
    borderColor = if (isSelected) rhythm.accentColor.copy(alpha = 0.80f) else null,
    waterGlowColor = if (isSelected) rhythm.accentColor.copy(alpha = 0.35f) else null,
    shadowElevation = if (isSelected) 8.dp else 3.dp
  ) {
    Column(
      modifier = Modifier
        .tactilePress(onClick = onClick)
        .padding(14.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(rhythm.accentColor.copy(alpha = 0.2f)),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = rhythm.icon,
            contentDescription = null,
            tint = rhythm.accentColor,
            modifier = Modifier.size(18.dp)
          )
        }

        if (isSelected) {
          Box(
            modifier = Modifier
              .size(18.dp)
              .clip(CircleShape)
              .background(rhythm.accentColor),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Filled.Check,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(12.dp)
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = rhythm.title,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        color = if (isDark) DarkTextPrimary else TextPrimary
      )

      Text(
        text = "${rhythm.durationMinutes} min",
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = rhythm.accentColor
      )

      Spacer(modifier = Modifier.height(2.dp))

      Text(
        text = rhythm.subtitle,
        fontSize = 10.sp,
        color = if (isDark) Color(0xFF94A3B8) else TextSecondary,
        maxLines = 1
      )
    }
  }
}

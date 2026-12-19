package com.example.ui.components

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
import androidx.compose.foundation.shape.CircleShape
import com.example.ui.glass.ContinuousSquircleShape
import com.example.ui.glass.GlassShapes
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MasteryReadinessTier
import com.example.ui.theme.DarkTextPrimary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MasteryTierProgressBar(
  currentScore: Int = 0,
  readinessTier: MasteryReadinessTier = MasteryReadinessTier.FOUNDATION,
  totalMasteredNodes: Int,
  totalNodes: Int,
  overallPercent: Float? = null,
  totalQuestionsSolved: Int = 0,
  completedMilestones: Int = totalMasteredNodes * 4,
  totalMilestones: Int = (totalNodes * 4).coerceAtLeast(1),
  jeeMainsReadinessPercent: Float? = null,
  jeeAdvancedReadinessPercent: Float? = null,
  mainsTargetQuestions: Int = (totalNodes * 30).coerceAtLeast(30),
  advancedTargetQuestions: Int = (totalNodes * 60).coerceAtLeast(60),
  pyqChaptersCompleted: Int = totalMasteredNodes,
  modifier: Modifier = Modifier
) {
  val isDark = isSystemInDarkTheme()

  val fallbackFrac = overallPercent ?: if (totalNodes > 0) {
    totalMasteredNodes.toFloat() / totalNodes.toFloat()
  } else {
    0f
  }

  val mainsFrac = (jeeMainsReadinessPercent ?: fallbackFrac).coerceIn(0f, 1f)
  val advancedFrac = (jeeAdvancedReadinessPercent ?: (fallbackFrac * 0.75f)).coerceIn(0f, 1f)
  val combinedFrac = (overallPercent ?: (mainsFrac * 0.6f + advancedFrac * 0.4f)).coerceIn(0f, 1f)

  val animatedMainsState = animateFloatAsState(
    targetValue = mainsFrac,
    animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
    label = "jeeMainsProgressAnim"
  )

  val animatedAdvancedState = animateFloatAsState(
    targetValue = advancedFrac,
    animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
    label = "jeeAdvancedProgressAnim"
  )

  val combinedPercentInt = (combinedFrac * 100).toInt()
  val mainsPercentInt = (mainsFrac * 100).toInt()
  val advancedPercentInt = (advancedFrac * 100).toInt()

  val mainsAccent = Color(0xFF38BDF8)
  val advancedAccent = Color(0xFFA855F7)
  val emeraldAccent = Color(0xFF10B981)

  WaterBox(
    shape = GlassShapes.CardMedium,
    modifier = modifier
      .fillMaxWidth()
      .testTag("mastery_tier_progress_card")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(18.dp)
    ) {
      // 1. Header Row: JEE Mains & Advanced Readiness Title + Combined Badge
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "JEE MAINS & ADVANCED PROGRESS",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = mainsAccent,
            letterSpacing = 1.3.sp
          )
          Spacer(modifier = Modifier.height(3.dp))
          Text(
            text = "Syllabus Checkpoints + Questions Solved",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDark) DarkTextPrimary else TextPrimary
          )
        }

        Box(
          modifier = Modifier
            .clip(GlassShapes.Chip)
            .background(mainsAccent.copy(alpha = if (isDark) 0.18f else 0.12f))
            .border(
              width = 0.5.dp,
              color = mainsAccent.copy(alpha = 0.4f),
              shape = GlassShapes.Chip
            )
            .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
          Text(
            text = "$combinedPercentInt% Ready",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = mainsAccent
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      // 2. JEE Mains Readiness Bar (Foundation Checkpoints + Mains Question Benchmark)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(7.dp)
              .clip(CircleShape)
              .background(mainsAccent)
          )
          Spacer(modifier = Modifier.width(7.dp))
          Text(
            text = "JEE MAINS READINESS",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDark) Color(0xFFE2E8F0) else TextPrimary,
            letterSpacing = 0.6.sp
          )
        }
        Text(
          text = "$mainsPercentInt%",
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
          color = mainsAccent
        )
      }

      Spacer(modifier = Modifier.height(6.dp))

      Spacer(
        modifier = Modifier
          .fillMaxWidth()
          .height(8.dp)
          .clip(CircleShape)
          .drawWithCache {
            val trackColor = if (isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0)
            val fillBrush = Brush.horizontalGradient(
              listOf(
                Color(0xFF0EA5E9),
                Color(0xFF38BDF8),
                Color(0xFF34D399)
              )
            )
            val cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            onDrawBehind {
              drawRoundRect(color = trackColor, cornerRadius = cornerRadius)
              val frac = animatedMainsState.value
              if (frac > 0f) {
                val fillW = size.width * frac.coerceIn(0.02f, 1f)
                drawRoundRect(
                  brush = fillBrush,
                  size = Size(fillW, size.height),
                  cornerRadius = cornerRadius
                )
              }
            }
          }
      )

      Spacer(modifier = Modifier.height(5.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text(
          text = "Checkpoints: $completedMilestones/$totalMilestones",
          fontSize = 11.sp,
          color = if (isDark) Color(0xFF94A3B8) else TextSecondary
        )
        Text(
          text = "Questions: $totalQuestionsSolved / $mainsTargetQuestions Mains Target",
          fontSize = 11.sp,
          fontWeight = FontWeight.Medium,
          color = if (isDark) Color(0xFFCBD5E1) else TextSecondary
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

      // 3. JEE Advanced Readiness Bar (All 4 Checkpoints + PYQs + Advanced Question Benchmark)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(7.dp)
              .clip(CircleShape)
              .background(advancedAccent)
          )
          Spacer(modifier = Modifier.width(7.dp))
          Text(
            text = "JEE ADVANCED READINESS",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDark) Color(0xFFE2E8F0) else TextPrimary,
            letterSpacing = 0.6.sp
          )
        }
        Text(
          text = "$advancedPercentInt%",
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
          color = advancedAccent
        )
      }

      Spacer(modifier = Modifier.height(6.dp))

      Spacer(
        modifier = Modifier
          .fillMaxWidth()
          .height(8.dp)
          .clip(CircleShape)
          .drawWithCache {
            val trackColor = if (isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0)
            val fillBrush = Brush.horizontalGradient(
              listOf(
                Color(0xFF6366F1),
                Color(0xFFA855F7),
                Color(0xFFF59E0B)
              )
            )
            val cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            onDrawBehind {
              drawRoundRect(color = trackColor, cornerRadius = cornerRadius)
              val frac = animatedAdvancedState.value
              if (frac > 0f) {
                val fillW = size.width * frac.coerceIn(0.02f, 1f)
                drawRoundRect(
                  brush = fillBrush,
                  size = Size(fillW, size.height),
                  cornerRadius = cornerRadius
                )
              }
            }
          }
      )

      Spacer(modifier = Modifier.height(5.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text(
          text = "PYQs Cleared: $pyqChaptersCompleted/$totalNodes Chapters",
          fontSize = 11.sp,
          color = if (isDark) Color(0xFF94A3B8) else TextSecondary
        )
        Text(
          text = "Questions: $totalQuestionsSolved / $advancedTargetQuestions Adv Target",
          fontSize = 11.sp,
          fontWeight = FontWeight.Medium,
          color = if (isDark) Color(0xFFCBD5E1) else TextSecondary
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      HorizontalDivider(
        thickness = 0.5.dp,
        color = if (isDark) Color(0xFF334155).copy(alpha = 0.6f) else Color(0xFFE2E8F0)
      )

      Spacer(modifier = Modifier.height(10.dp))

      // 4. Bottom Summary Strip: Chapters Completed & Questions Solved
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "$totalMasteredNodes / $totalNodes Chapters Completed",
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
          color = if (isDark) Color(0xFFCBD5E1) else TextPrimary
        )
        Text(
          text = "$totalQuestionsSolved Questions Solved",
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
          color = emeraldAccent
        )
      }
    }
  }
}

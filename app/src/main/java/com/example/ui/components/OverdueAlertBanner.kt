package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import com.example.ui.glass.LiquidGlassRole
import com.example.ui.glass.LiquidGlassSurface
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowDropUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Update
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Task
import com.example.ui.theme.DarkTextPrimary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * Executive Minimalist Overdue Notification Banner.
 * Designed with obsidian slate surfaces, micro-borders, clean typography,
 * and zero emojis for a refined, professional desktop/mobile experience.
 */
@Composable
fun OverdueAlertBanner(
  overdueTasks: List<Task>,
  onRescheduleAllToToday: () -> Unit,
  onNotifyMe: () -> Unit,
  onToggleTaskCompletion: (Task) -> Unit = {},
  modifier: Modifier = Modifier
) {
  val isDark = isSystemInDarkTheme()
  var isExpanded by remember { mutableStateOf(false) }

  AnimatedVisibility(
    visible = overdueTasks.isNotEmpty(),
    enter = fadeIn(tween(300)) + expandVertically(tween(300)),
    exit = fadeOut(tween(200)) + shrinkVertically(tween(200))
  ) {
    val count = overdueTasks.size
    val firstTask = overdueTasks.firstOrNull()

    // Days overdue calculation
    val today = remember { LocalDate.now() }
    val daysOverdue = remember(firstTask?.targetDate) {
      if (firstTask?.targetDate.isNullOrBlank()) 1L
      else {
        try {
          val date = LocalDate.parse(firstTask!!.targetDate, DateTimeFormatter.ofPattern("yyyy-MM-dd"))
          ChronoUnit.DAYS.between(date, today).coerceAtLeast(1)
        } catch (_: Exception) {
          1L
        }
      }
    }

    val accentIndicator = Color(0xFFD97706)
    val headerColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

    LiquidGlassSurface(
      shape = GlassShapes.CardSmall,
      role = LiquidGlassRole.CONTENT_CARD,
      borderColor = if (isDark) Color(0xFF334155).copy(alpha = 0.7f) else Color.White.copy(alpha = 0.85f),
      shadowElevation = 6.dp,
      modifier = modifier
        .fillMaxWidth()
        .animateContentSize()
        .testTag("banner_overdue_tasks")
    ) {
      // Left vertical accent strip
      Box(
        modifier = Modifier
          .align(Alignment.CenterStart)
          .width(4.dp)
          .height(56.dp)
          .clip(ContinuousSquircleShape(topStart = 0.dp, topEnd = 3.dp, bottomEnd = 3.dp, bottomStart = 0.dp))
          .background(accentIndicator)
      )

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(start = 18.dp, end = 16.dp, top = 14.dp, bottom = 14.dp)
      ) {
        // Top row: Notification icon, Category tag, Count badge, and Expand toggle
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(
              modifier = Modifier
                .size(32.dp)
                .clip(GlassShapes.Badge)
                .background(accentIndicator.copy(alpha = 0.14f)),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Filled.NotificationsActive,
                contentDescription = "Notification",
                tint = accentIndicator,
                modifier = Modifier.size(16.dp)
              )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = "SCHEDULE ATTENTION",
                  fontSize = 10.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = headerColor,
                  letterSpacing = 1.1.sp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                  modifier = Modifier
                    .clip(GlassShapes.MicroBadge)
                    .background(if (isDark) Color(0xFF222B3A) else Color(0xFFEDF2F7))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                  Text(
                    text = "$count PENDING",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569)
                  )
                }
              }

              Spacer(modifier = Modifier.height(2.dp))

              Text(
                text = if (firstTask != null) {
                  "\"${firstTask.title}\" • $daysOverdue day${if (daysOverdue > 1L) "s" else ""} overdue${if (count > 1) " (+${count - 1} more)" else ""}"
                } else {
                  "$count scheduled tasks require review"
                },
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (isDark) DarkTextPrimary else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }

          // Expand / Collapse details icon
          IconButton(
            onClick = { isExpanded = !isExpanded },
            modifier = Modifier.size(32.dp)
          ) {
            Icon(
              imageVector = if (isExpanded) Icons.Filled.ArrowDropUp else Icons.Filled.ArrowDropDown,
              contentDescription = if (isExpanded) "Collapse" else "Expand",
              tint = if (isDark) Color(0xFF94A3B8) else TextSecondary
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Action Buttons Row: Professional Slate & Clean Outline
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Button(
            onClick = onRescheduleAllToToday,
            modifier = Modifier
              .weight(1f)
              .testTag("btn_reschedule_overdue_today"),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
              containerColor = if (isDark) Color(0xFF222B3B) else Color(0xFF0F172A),
              contentColor = Color.White
            ),
            border = BorderStroke(1.dp, if (isDark) Color(0xFF38455C) else Color(0xFF0F172A))
          ) {
            Icon(
              imageVector = Icons.Filled.Update,
              contentDescription = null,
              modifier = Modifier.size(15.dp),
              tint = Color.White
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Move All to Today",
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold,
              color = Color.White
            )
          }

          OutlinedButton(
            onClick = onNotifyMe,
            shape = CircleShape,
            border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1))
          ) {
            Icon(
              imageVector = Icons.Filled.NotificationsActive,
              contentDescription = null,
              modifier = Modifier.size(14.dp),
              tint = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "Remind",
              fontSize = 11.sp,
              fontWeight = FontWeight.Medium,
              color = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569)
            )
          }
        }

        // Expanded list of pending items
        if (isExpanded) {
          Spacer(modifier = Modifier.height(12.dp))
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Text(
              text = "Overdue Queue:",
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold,
              color = headerColor
            )

            overdueTasks.take(5).forEach { task ->
              val itemShape = GlassShapes.Badge
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(itemShape)
                  .background(if (isDark) Color(0xFF181F2C).copy(alpha = 0.72f) else Color(0xFFF8FAFC).copy(alpha = 0.85f))
                  .border(0.8.dp, Color.White.copy(alpha = if (isDark) 0.14f else 0.75f), itemShape)
                  .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = task.title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDark) DarkTextPrimary else TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = "Due: ${task.targetDate} • ${task.priority.lowercase().replaceFirstChar { it.uppercase() }} priority",
                    fontSize = 10.sp,
                    color = if (isDark) Color(0xFF64748B) else Color(0xFF94A3B8)
                  )
                }

                // Quick complete button
                Box(
                  modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color(0xFF263245) else Color(0xFFE2E8F0))
                    .clickable { onToggleTaskCompletion(task) },
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Mark done",
                    tint = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569),
                    modifier = Modifier.size(14.dp)
                  )
                }
              }
            }

            if (overdueTasks.size > 5) {
              Text(
                text = "+ ${overdueTasks.size - 5} more overdue tasks",
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = headerColor
              )
            }
          }
        }
      }
    }
  }
}

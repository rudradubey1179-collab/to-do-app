package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import com.example.ui.glass.ContinuousSquircleShape
import com.example.ui.glass.LiquidGlassRole
import com.example.ui.glass.LiquidGlassSurface
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Live Status Bar Timer Pill matching the user's uploaded image:
 * Displays the current device time (e.g. 7:52) alongside the purple rounded capsule pill
 * with stopwatch icon and live countdown (e.g. [ ⏱ 09:12 ]).
 * Tapping this capsule expands the full Focus Session Sheet!
 */
@Composable
fun LiveStatusBarTimerBar(
  remainingSeconds: Int,
  taskTitle: String,
  isVisible: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  AnimatedVisibility(
    visible = isVisible,
    enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
    exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
    modifier = modifier
  ) {
    val minutes = remainingSeconds / 60
    val seconds = remainingSeconds % 60
    val formattedTimer = String.format("%02d:%02d", minutes, seconds)

    val currentTimeString = remember {
      LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm"))
    }

    // Exact purple/indigo pill color from the uploaded image (#5856D6)
    val pillBgColor = Color(0xFF5856D6)

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Start
    ) {
      // System time representation
      Text(
        text = currentTimeString,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        color = Color.White.copy(alpha = 0.9f),
        letterSpacing = (-0.5).sp
      )

      Spacer(modifier = Modifier.width(8.dp))

      // The exact live pill from the user's image
      LiquidGlassSurface(
        shape = androidx.compose.foundation.shape.CircleShape,
        role = LiquidGlassRole.ACCENT_LENS,
        backgroundColor = pillBgColor.copy(alpha = 0.88f),
        borderColor = Color.White.copy(alpha = 0.72f),
        waterGlowColor = pillBgColor.copy(alpha = 0.55f),
        shadowElevation = 6.dp,
        modifier = Modifier.tactilePress(scaleDown = 0.94f, onClick = onClick)
      ) {
        Box(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          contentAlignment = Alignment.Center
        ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center
        ) {
          Icon(
            imageVector = Icons.Filled.Timer,
            contentDescription = "Active Timer",
            tint = Color.White,
            modifier = Modifier.size(14.dp)
          )
          Spacer(modifier = Modifier.width(5.dp))
          Text(
            text = formattedTimer,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 0.5.sp
          )
        }
        }
      }

      if (taskTitle.isNotBlank()) {
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text = taskTitle,
          fontSize = 12.sp,
          fontWeight = FontWeight.Medium,
          color = Color.White.copy(alpha = 0.75f),
          maxLines = 1
        )
      }
    }
  }
}

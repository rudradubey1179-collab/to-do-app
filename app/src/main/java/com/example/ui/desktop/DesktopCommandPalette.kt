package com.example.ui.desktop

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.NavTab
import com.example.ui.glass.ContinuousSquircleShape
import com.example.ui.glass.GlassShapes
import com.example.ui.glass.LiquidGlassRole
import com.example.ui.glass.LiquidGlassSurface
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.DarkTextPrimary
import com.example.ui.theme.TextSecondary

data class CommandPaletteAction(
  val id: String,
  val title: String,
  val subtitle: String,
  val icon: ImageVector,
  val shortcut: String? = null,
  val onExecute: () -> Unit
)

/**
 * Global Desktop Command Palette (Ctrl + K) overlay with fuzzy search.
 */
@Composable
fun DesktopCommandPalette(
  isOpen: Boolean,
  onDismiss: () -> Unit,
  onSelectTab: (NavTab) -> Unit,
  onStartFocus: () -> Unit,
  onOpenNewTask: () -> Unit,
  onOpenPairingQr: () -> Unit,
  modifier: Modifier = Modifier
) {
  if (!isOpen) return

  var searchQuery by remember { mutableStateOf("") }
  val focusRequester = remember { FocusRequester() }

  LaunchedEffect(isOpen) {
    focusRequester.requestFocus()
  }

  val baseActions = remember {
    listOf(
      CommandPaletteAction(
        id = "new_task",
        title = "Create New Workload Task",
        subtitle = "Schedule priority or study task",
        icon = Icons.Filled.Add,
        shortcut = "Ctrl + N",
        onExecute = { onOpenNewTask(); onDismiss() }
      ),
      CommandPaletteAction(
        id = "start_focus",
        title = "Start 24m Flow Timer",
        subtitle = "Broadcast live session to Android status bar capsule",
        icon = Icons.Filled.PlayArrow,
        shortcut = "Space",
        onExecute = { onStartFocus(); onDismiss() }
      ),
      CommandPaletteAction(
        id = "nav_today",
        title = "Jump to Today Sprint",
        subtitle = "01. Daily Focus, target metrics, task backlog",
        icon = Icons.Filled.Today,
        shortcut = "Ctrl + 1",
        onExecute = { onSelectTab(NavTab.TODAY); onDismiss() }
      ),
      CommandPaletteAction(
        id = "nav_mastery",
        title = "Open Mastery Hub",
        subtitle = "03. JEE Physics, Chem, Math curriculum & chronometer",
        icon = Icons.Filled.School,
        shortcut = "Ctrl + 3",
        onExecute = { onSelectTab(NavTab.JEE_TRACKER); onDismiss() }
      ),
      CommandPaletteAction(
        id = "nav_history",
        title = "View Telemetry & Archive",
        subtitle = "04. Monthly completion rates and logs",
        icon = Icons.Filled.History,
        shortcut = "Ctrl + 4",
        onExecute = { onSelectTab(NavTab.HISTORY); onDismiss() }
      ),
      CommandPaletteAction(
        id = "pair_device",
        title = "Pair with Android Mobile",
        subtitle = "Show encrypted local Wi-Fi pairing QR Code",
        icon = Icons.Filled.QrCode,
        onExecute = { onOpenPairingQr(); onDismiss() }
      )
    )
  }

  val filteredActions = remember(searchQuery) {
    if (searchQuery.isBlank()) {
      baseActions
    } else {
      baseActions.filter {
        it.title.contains(searchQuery, ignoreCase = true) ||
          it.subtitle.contains(searchQuery, ignoreCase = true)
      }
    }
  }

  // Scrim Background
  Box(
    modifier = modifier
      .fillMaxSize()
      .background(Color.Black.copy(alpha = 0.65f))
      .clickable { onDismiss() },
    contentAlignment = Alignment.TopCenter
  ) {
    // Floating Liquid Glass Command Card
    LiquidGlassSurface(
      modifier = Modifier
        .padding(top = 90.dp)
        .width(560.dp),
      shape = GlassShapes.CardMedium,
      role = LiquidGlassRole.ELEVATED_SHEET,
      backgroundColor = Color(0xFF0F172A).copy(alpha = 0.90f),
      shadowElevation = 24.dp
    ) {
      Column(
        modifier = Modifier
          .clickable(enabled = false) {}
          .padding(16.dp)
      ) {
        // Search Input Row
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(ContinuousSquircleShape(12.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(0.5.dp, Color.White.copy(alpha = 0.12f), ContinuousSquircleShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = Icons.Filled.Search,
            contentDescription = null,
            tint = AccentCyan,
            modifier = Modifier.size(18.dp)
          )

          Spacer(modifier = Modifier.width(10.dp))

          BasicTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier
              .weight(1f)
              .focusRequester(focusRequester),
            singleLine = true,
            cursorBrush = SolidColor(AccentCyan),
            textStyle = TextStyle(
              color = DarkTextPrimary,
              fontSize = 14.sp,
              fontWeight = FontWeight.Medium
            ),
            decorationBox = { innerTextField ->
              if (searchQuery.isEmpty()) {
                Text(
                  text = "Search command, task, or curriculum chapter...",
                  color = TextSecondary,
                  fontSize = 14.sp
                )
              }
              innerTextField()
            }
          )

          if (searchQuery.isNotEmpty()) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Clear",
              tint = TextSecondary,
              modifier = Modifier
                .size(16.dp)
                .clickable { searchQuery = "" }
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Action List
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .height(300.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          items(filteredActions, key = { it.id }) { action ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(ContinuousSquircleShape(10.dp))
                .clickable { action.onExecute() }
                .padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
              ) {
                Box(
                  modifier = Modifier
                    .size(34.dp)
                    .clip(GlassShapes.Badge)
                    .background(Color.White.copy(alpha = 0.08f)),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = action.icon,
                    contentDescription = null,
                    tint = AccentCyan,
                    modifier = Modifier.size(18.dp)
                  )
                }

                Column {
                  Text(
                    text = action.title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DarkTextPrimary
                  )
                  Text(
                    text = action.subtitle,
                    fontSize = 11.sp,
                    color = TextSecondary
                  )
                }
              }

              if (action.shortcut != null) {
                Box(
                  modifier = Modifier
                    .clip(GlassShapes.MicroBadge)
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                  Text(
                    text = action.shortcut,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFCBD5E1)
                  )
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Footer Hint
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "ESC to dismiss  •  ENTER to execute",
            fontSize = 10.sp,
            color = Color(0xFF64748B)
          )
          Text(
            text = "${filteredActions.size} actions available",
            fontSize = 10.sp,
            color = Color(0xFF64748B)
          )
        }
      }
    }
  }
}

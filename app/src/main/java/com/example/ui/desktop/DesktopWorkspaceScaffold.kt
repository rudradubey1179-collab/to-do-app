package com.example.ui.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MasteryNode
import com.example.data.sync.SyncConnectionState
import com.example.ui.components.NavTab
import com.example.ui.components.WaterBox
import com.example.ui.components.tactileGlassPress
import com.example.ui.glass.ContinuousSquircleShape
import com.example.ui.glass.GlassShapes
import com.example.ui.theme.AccentBlue
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.DarkTextPrimary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Windows Widescreen 3-Pane Spatial Glass Workstation Scaffold.
 *
 * Implements:
 * 1. Left Navigation Rail (220.dp collapsible to 64.dp):
 *    - Obsidian Glass chassis with horological titanium header.
 *    - Navigation items (Today Sprint, Workload Horizon, Mastery Hub, Telemetry).
 *    - Bottom-pinned Wi-Fi Peer Sync status & remote timer capsule.
 * 2. Center Primary Stage:
 *    - Wide canvas hosting Today, Mastery, or History.
 * 3. Right Dedicated Inspector (360.dp Sticky Side Panel):
 *    - Instant LeetCode & JEE curriculum topic deep dive (replaces mobile modal sheets).
 *    - Multipliers: Easy (1x), Medium (2x), Hard (3x).
 *    - 2x2 Diagnostic Bug Vault (TLE, Edge Case, Pointer/Index, Arch/API).
 *    - Code notes & complexity editor.
 */
@Composable
fun DesktopWorkspaceScaffold(
  selectedTab: NavTab,
  onTabSelected: (NavTab) -> Unit,
  syncState: SyncConnectionState,
  activeInspectorNode: MasteryNode?,
  onCloseInspector: () -> Unit,
  onAdjustQuestions: (MasteryNode, Int) -> Unit,
  onUpdateBugCounters: (MasteryNode, Int, Int, Int, Int) -> Unit,
  onSaveNotes: (MasteryNode, String) -> Unit,
  onToggleCheckpoint: (MasteryNode, Int) -> Unit,
  onOpenPairingQr: () -> Unit,
  // Live Timer Remote Control Props
  isTimerRunning: Boolean,
  timerSecondsRemaining: Int,
  timerRhythm: String,
  onToggleTimer: () -> Unit,
  onAdjustTimerMinutes: (Int) -> Unit,
  centerContent: @Composable () -> Unit,
  modifier: Modifier = Modifier
) {
  var isRailCollapsed by remember { mutableStateOf(false) }

  Row(
    modifier = modifier
      .fillMaxSize()
      .background(Color(0xFF090E17))
  ) {
    // 1. LEFT NAVIGATION RAIL (220.dp / 64.dp)
    DesktopNavigationRail(
      selectedTab = selectedTab,
      onTabSelected = onTabSelected,
      isCollapsed = isRailCollapsed,
      onToggleCollapse = { isRailCollapsed = !isRailCollapsed },
      syncState = syncState,
      onOpenPairingQr = onOpenPairingQr,
      isTimerRunning = isTimerRunning,
      timerSecondsRemaining = timerSecondsRemaining,
      timerRhythm = timerRhythm,
      onToggleTimer = onToggleTimer,
      onAdjustTimerMinutes = onAdjustTimerMinutes,
      modifier = Modifier.width(if (isRailCollapsed) 68.dp else 220.dp)
    )

    // Vertical Divider
    Box(
      modifier = Modifier
        .width(1.dp)
        .fillMaxHeight()
        .background(Color.White.copy(alpha = 0.08f))
    )

    // 2. CENTER PRIMARY STAGE
    Box(
      modifier = Modifier
        .weight(1f)
        .fillMaxHeight()
    ) {
      centerContent()
    }

    // 3. RIGHT DEDICATED INSPECTOR (360.dp Sticky Side Panel)
    if (activeInspectorNode != null) {
      Box(
        modifier = Modifier
          .width(1.dp)
          .fillMaxHeight()
          .background(Color.White.copy(alpha = 0.08f))
      )

      DesktopTopicInspector(
        node = activeInspectorNode,
        onClose = onCloseInspector,
        onAdjustQuestions = { onAdjustQuestions(activeInspectorNode, it) },
        onUpdateBugCounters = { tle, edge, ptr, arch ->
          onUpdateBugCounters(activeInspectorNode, tle, edge, ptr, arch)
        },
        onSaveNotes = { onSaveNotes(activeInspectorNode, it) },
        onToggleCheckpoint = { onToggleCheckpoint(activeInspectorNode, it) },
        modifier = Modifier
          .width(360.dp)
          .fillMaxHeight()
      )
    }
  }
}

/**
 * Obsidian Glass Desktop Navigation Rail.
 */
@Composable
private fun DesktopNavigationRail(
  selectedTab: NavTab,
  onTabSelected: (NavTab) -> Unit,
  isCollapsed: Boolean,
  onToggleCollapse: () -> Unit,
  syncState: SyncConnectionState,
  onOpenPairingQr: () -> Unit,
  isTimerRunning: Boolean,
  timerSecondsRemaining: Int,
  timerRhythm: String,
  onToggleTimer: () -> Unit,
  onAdjustTimerMinutes: (Int) -> Unit,
  modifier: Modifier = Modifier
) {
  val navItems = remember {
    listOf(
      Triple(NavTab.TODAY, "01. Today Sprint", Icons.Filled.Today),
      Triple(NavTab.FUTURE, "02. Workload Horizon", Icons.Filled.CalendarToday),
      Triple(NavTab.JEE_TRACKER, "03. Mastery Hub", Icons.Filled.School),
      Triple(NavTab.HISTORY, "04. Telemetry Archive", Icons.Filled.History)
    )
  }

  Column(
    modifier = modifier
      .fillMaxHeight()
      .background(Color(0xFF0D131F))
      .padding(horizontal = if (isCollapsed) 8.dp else 12.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.SpaceBetween
  ) {
    // Top: Horological Header & Rail Toggle
    Column {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isCollapsed) Arrangement.Center else Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        if (!isCollapsed) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Box(
              modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(
                  Brush.radialGradient(
                    listOf(Color(0xFF38BDF8), Color(0xFF2563EB))
                  )
                ),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp)
              )
            }
            Text(
              text = "AURA",
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = 2.sp,
              color = DarkTextPrimary
            )
          }
        }

        Box(
          modifier = Modifier
            .size(28.dp)
            .clip(GlassShapes.MicroBadge)
            .background(Color.White.copy(alpha = 0.06f))
            .clickable { onToggleCollapse() },
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = if (isCollapsed) Icons.Filled.ChevronRight else Icons.Filled.ChevronLeft,
            contentDescription = "Collapse Rail",
            tint = Color(0xFF94A3B8),
            modifier = Modifier.size(16.dp)
          )
        }
      }

      Spacer(modifier = Modifier.height(24.dp))

      // Navigation Items
      navItems.forEach { (tab, label, icon) ->
        val isSelected = tab == selectedTab
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(ContinuousSquircleShape(10.dp))
            .background(
              if (isSelected) Color(0xFF38BDF8).copy(alpha = 0.16f)
              else Color.Transparent
            )
            .border(
              0.5.dp,
              if (isSelected) Color(0xFF38BDF8).copy(alpha = 0.35f) else Color.Transparent,
              ContinuousSquircleShape(10.dp)
            )
            .clickable { onTabSelected(tab) }
            .padding(horizontal = if (isCollapsed) 10.dp else 12.dp, vertical = 9.dp)
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (isCollapsed) Arrangement.Center else Arrangement.spacedBy(10.dp)
          ) {
            Icon(
              imageVector = icon,
              contentDescription = label,
              tint = if (isSelected) Color(0xFF38BDF8) else Color(0xFF94A3B8),
              modifier = Modifier.size(18.dp)
            )

            if (!isCollapsed) {
              Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (isSelected) DarkTextPrimary else Color(0xFF94A3B8)
              )
            }
          }
        }
        Spacer(modifier = Modifier.height(4.dp))
      }
    }

    // Bottom Pinned: Remote Timer Chronometer Capsule & Sync Pairing
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      // Live Focus Timer Widget
      WaterBox(
        shape = ContinuousSquircleShape(14.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(10.dp)) {
          if (!isCollapsed) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = timerRhythm.uppercase(),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = AccentCyan,
                letterSpacing = 1.sp
              )
              Text(
                text = if (isTimerRunning) "Live Synced" else "Idle",
                fontSize = 9.sp,
                color = if (isTimerRunning) AccentGreen else Color(0xFF94A3B8)
              )
            }
            Spacer(modifier = Modifier.height(4.dp))
          }

          val mins = timerSecondsRemaining / 60
          val secs = timerSecondsRemaining % 60
          val timeText = String.format("%02d:%02d", mins, secs)

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (isCollapsed) Arrangement.Center else Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            if (!isCollapsed) {
              Text(
                text = timeText,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = DarkTextPrimary
              )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              Box(
                modifier = Modifier
                  .size(26.dp)
                  .clip(CircleShape)
                  .background(if (isTimerRunning) Color(0xFFF59E0B) else Color(0xFF38BDF8))
                  .clickable { onToggleTimer() },
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = if (isTimerRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                  contentDescription = "Toggle",
                  tint = Color.White,
                  modifier = Modifier.size(15.dp)
                )
              }

              if (!isCollapsed) {
                Box(
                  modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .clickable { onAdjustTimerMinutes(5) },
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = "+5",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                  )
                }
              }
            }
          }
        }
      }

      // Pairing QR Code Action Button
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(ContinuousSquircleShape(10.dp))
          .background(Color.White.copy(alpha = 0.06f))
          .border(0.5.dp, Color.White.copy(alpha = 0.12f), ContinuousSquircleShape(10.dp))
          .clickable { onOpenPairingQr() }
          .padding(vertical = 8.dp, horizontal = if (isCollapsed) 6.dp else 10.dp),
        contentAlignment = Alignment.Center
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Icon(
            imageVector = Icons.Filled.QrCode,
            contentDescription = "Pair Mobile",
            tint = AccentCyan,
            modifier = Modifier.size(15.dp)
          )
          if (!isCollapsed) {
            Text(
              text = "Pair Android Mobile",
              fontSize = 11.sp,
              fontWeight = FontWeight.Medium,
              color = DarkTextPrimary
            )
          }
        }
      }
    }
  }
}

/**
 * 360.dp Desktop Topic Inspector:
 * Direct LeetCode & JEE Curriculum deep dive with steppers, bug vault, and markdown notes.
 */
@Composable
private fun DesktopTopicInspector(
  node: MasteryNode,
  onClose: () -> Unit,
  onAdjustQuestions: (Int) -> Unit,
  onUpdateBugCounters: (tle: Int, edge: Int, ptr: Int, arch: Int) -> Unit,
  onSaveNotes: (String) -> Unit,
  onToggleCheckpoint: (Int) -> Unit,
  modifier: Modifier = Modifier
) {
  val trackColor = Color(node.track.colorHex)
  val scrollState = rememberScrollState()

  Column(
    modifier = modifier
      .background(Color(0xFF0F172A).copy(alpha = 0.95f))
      .padding(18.dp)
      .verticalScroll(scrollState),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    // Header Row with Close
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column {
        Text(
          text = node.track.displayName.uppercase(),
          fontSize = 10.sp,
          fontWeight = FontWeight.Bold,
          color = trackColor,
          letterSpacing = 1.2.sp
        )
        Text(
          text = node.title,
          fontSize = 18.sp,
          fontWeight = FontWeight.Bold,
          color = DarkTextPrimary
        )
      }

      Box(
        modifier = Modifier
          .size(28.dp)
          .clip(CircleShape)
          .background(Color.White.copy(alpha = 0.08f))
          .clickable { onClose() },
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Filled.Close,
          contentDescription = "Close Inspector",
          tint = Color(0xFFCBD5E1),
          modifier = Modifier.size(16.dp)
        )
      }
    }

    // 4 Checkpoints Stepper (Lectures, Notes, DPP, PYQs)
    WaterBox(shape = GlassShapes.CardSmall, modifier = Modifier.fillMaxWidth()) {
      Column(modifier = Modifier.padding(14.dp)) {
        Text(
          text = "STUDY CHECKPOINTS (${node.completedMilestonesCount}/4)",
          fontSize = 10.sp,
          fontWeight = FontWeight.Bold,
          color = Color(0xFF94A3B8),
          letterSpacing = 0.5.sp
        )
        Spacer(modifier = Modifier.height(10.dp))

        val steps = listOf(
          Pair("1. Comprehensive Lectures", node.lecturesDone),
          Pair("2. Detailed Formula Notes", node.notesDone),
          Pair("3. Problem Sets (DPP)", node.labDone),
          Pair("4. Advanced PYQs", node.advancedDone)
        )

        steps.forEachIndexed { index, (label, isDone) ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(GlassShapes.Badge)
              .clickable { onToggleCheckpoint(index) }
              .padding(vertical = 6.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              text = label,
              fontSize = 12.sp,
              color = if (isDone) DarkTextPrimary else Color(0xFF94A3B8),
              fontWeight = if (isDone) FontWeight.SemiBold else FontWeight.Normal
            )
            Box(
              modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(if (isDone) trackColor else Color.White.copy(alpha = 0.08f))
                .border(0.5.dp, if (isDone) trackColor else Color.White.copy(alpha = 0.20f), CircleShape),
              contentAlignment = Alignment.Center
            ) {
              if (isDone) {
                Icon(
                  imageVector = Icons.Filled.Check,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(12.dp)
                )
              }
            }
          }
        }
      }
    }

    // Question Logging Stepper: Easy (1x), Medium (2x), Hard (3x)
    WaterBox(shape = GlassShapes.CardSmall, modifier = Modifier.fillMaxWidth()) {
      Column(modifier = Modifier.padding(14.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "QUESTIONS LOGGED",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF94A3B8)
          )
          Text(
            text = "${node.questionsSolved} Solved",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = trackColor
          )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Box(
            modifier = Modifier
              .weight(1f)
              .clip(ContinuousSquircleShape(10.dp))
              .background(Color(0xFF10B981).copy(alpha = 0.16f))
              .border(0.5.dp, Color(0xFF10B981).copy(alpha = 0.40f), ContinuousSquircleShape(10.dp))
              .clickable { onAdjustQuestions(1) }
              .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
          ) {
            Text("+1 Easy", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF34D399))
          }

          Box(
            modifier = Modifier
              .weight(1f)
              .clip(ContinuousSquircleShape(10.dp))
              .background(Color(0xFFF59E0B).copy(alpha = 0.16f))
              .border(0.5.dp, Color(0xFFF59E0B).copy(alpha = 0.40f), ContinuousSquircleShape(10.dp))
              .clickable { onAdjustQuestions(2) }
              .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
          ) {
            Text("+1 Med", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFBBF24))
          }

          Box(
            modifier = Modifier
              .weight(1f)
              .clip(ContinuousSquircleShape(10.dp))
              .background(Color(0xFFEF4444).copy(alpha = 0.16f))
              .border(0.5.dp, Color(0xFFEF4444).copy(alpha = 0.40f), ContinuousSquircleShape(10.dp))
              .clickable { onAdjustQuestions(3) }
              .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
          ) {
            Text("+1 Hard", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF87171))
          }
        }
      }
    }

    // 2x2 Diagnostic Bug Vault (TLE, Edge Case, Pointer/Index, Arch/API)
    WaterBox(shape = GlassShapes.CardSmall, modifier = Modifier.fillMaxWidth()) {
      Column(modifier = Modifier.padding(14.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "DIAGNOSTIC BUG VAULT",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF94A3B8)
          )
          Icon(
            imageVector = Icons.Filled.BugReport,
            contentDescription = null,
            tint = Color(0xFFEF4444),
            modifier = Modifier.size(14.dp)
          )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          BugCounterBox(
            label = "TLE",
            count = node.bugTle,
            onIncrement = { onUpdateBugCounters(node.bugTle + 1, node.bugEdgeCase, node.bugPointer, node.bugLogic) },
            modifier = Modifier.weight(1f)
          )
          BugCounterBox(
            label = "Edge Case",
            count = node.bugEdgeCase,
            onIncrement = { onUpdateBugCounters(node.bugTle, node.bugEdgeCase + 1, node.bugPointer, node.bugLogic) },
            modifier = Modifier.weight(1f)
          )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          BugCounterBox(
            label = "Pointer/Idx",
            count = node.bugPointer,
            onIncrement = { onUpdateBugCounters(node.bugTle, node.bugEdgeCase, node.bugPointer + 1, node.bugLogic) },
            modifier = Modifier.weight(1f)
          )
          BugCounterBox(
            label = "Arch/API",
            count = node.bugLogic,
            onIncrement = { onUpdateBugCounters(node.bugTle, node.bugEdgeCase, node.bugPointer, node.bugLogic + 1) },
            modifier = Modifier.weight(1f)
          )
        }
      }
    }
  }
}

@Composable
private fun BugCounterBox(
  label: String,
  count: Int,
  onIncrement: () -> Unit,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier
      .clip(ContinuousSquircleShape(10.dp))
      .background(Color.White.copy(alpha = 0.05f))
      .border(0.5.dp, Color.White.copy(alpha = 0.12f), ContinuousSquircleShape(10.dp))
      .clickable { onIncrement() }
      .padding(horizontal = 10.dp, vertical = 8.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(text = label, fontSize = 11.sp, color = DarkTextPrimary)
      Text(
        text = "$count",
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        color = if (count > 0) Color(0xFFF87171) else Color(0xFF94A3B8)
      )
    }
  }
}

package com.example.ui.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.data.model.MasteryNode
import com.example.data.sync.AuraSyncEngine
import com.example.data.sync.RemoteTimerCommand
import com.example.service.FocusTimerService
import com.example.ui.components.AtmosphericBackground
import com.example.ui.components.NavTab
import com.example.ui.screens.FutureScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.MasteryTrackerScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.viewmodel.MasteryTrackerViewModel
import com.example.ui.viewmodel.TaskViewModel

/**
 * Desktop Application Root Shell:
 *
 * Combines:
 * 1. Frameless Windows Title Bar with Acrylic/Mica styling and sync pulse.
 * 2. 3-Pane Spatial Workstation Scaffold (Navigation Rail, Center Canvas, Sticky Inspector).
 * 3. Global Command Palette (Ctrl + K) overlay.
 * 4. P2P Local Sync Engine & Remote Timer integration.
 */
@Composable
fun DesktopAppShell(
  taskViewModel: TaskViewModel,
  masteryViewModel: MasteryTrackerViewModel,
  onOpenAddForDate: (String) -> Unit = {},
  onOpenAddToday: () -> Unit = {},
  modifier: Modifier = Modifier
) {
  val syncEngine = remember { AuraSyncEngine.getInstance() }
  val syncState by syncEngine.connectionState.collectAsState()
  val pairingPayload by syncEngine.pairingPayload.collectAsState()
  val timerServiceState by FocusTimerService.serviceState.collectAsState()

  var selectedTab by remember { mutableStateOf(NavTab.TODAY) }
  var isCommandPaletteOpen by remember { mutableStateOf(false) }
  var isPairingQrOpen by remember { mutableStateOf(false) }
  var isMaximized by remember { mutableStateOf(false) }

  val activeDetailNode by masteryViewModel.activeDetailNode.collectAsState()

  // Initialize Host mode on desktop launch
  LaunchedEffect(Unit) {
    syncEngine.startHostMode(localIp = syncEngine.getLocalWifiIpAddress(), deviceName = "Windows Workstation")
  }

  // Handle remote incoming timer commands from mobile peer
  LaunchedEffect(Unit) {
    syncEngine.remoteTimerEvents.collect { cmd ->
      when (cmd.action) {
        RemoteTimerCommand.Action.START -> {
          // Sync start command
        }
        RemoteTimerCommand.Action.PAUSE -> {
          // Sync pause command
        }
        RemoteTimerCommand.Action.RESUME -> {
          // Sync resume command
        }
        else -> Unit
      }
    }
  }

  AtmosphericBackground {
    Column(modifier = modifier.fillMaxSize()) {
      // 1. Frameless Windows Title Bar
      DesktopTitleBar(
        syncState = syncState,
        isMaximized = isMaximized,
        onOpenCommandPalette = { isCommandPaletteOpen = true },
        onMinimize = { /* Windows native minimize handler */ },
        onToggleMaximize = { isMaximized = !isMaximized },
        onClose = { /* Windows native close handler */ }
      )

      // 2. 3-Pane Spatial Workstation Scaffold
      DesktopWorkspaceScaffold(
        selectedTab = selectedTab,
        onTabSelected = { selectedTab = it },
        syncState = syncState,
        activeInspectorNode = activeDetailNode,
        onCloseInspector = { masteryViewModel.closeNodeDetail() },
        onAdjustQuestions = { node, delta -> masteryViewModel.adjustQuestionsSolved(node, delta) },
        onUpdateBugCounters = { node, tle, edge, ptr, arch ->
          masteryViewModel.updateBugCounters(node, tle, edge, ptr, arch)
        },
        onSaveNotes = { node, text -> masteryViewModel.updateNotesText(node, text) },
        onToggleCheckpoint = { node, index ->
          when (index) {
            0 -> masteryViewModel.toggleLectures(node)
            1 -> masteryViewModel.toggleNotes(node)
            2 -> masteryViewModel.toggleLab(node)
            3 -> masteryViewModel.toggleAdvanced(node)
          }
        },
        onOpenPairingQr = { isPairingQrOpen = true },
        // Remote Timer props
        isTimerRunning = timerServiceState.isRunning && !timerServiceState.isPaused,
        timerSecondsRemaining = timerServiceState.remainingSeconds,
        timerRhythm = "Flow",
        onToggleTimer = {
          val isRunning = timerServiceState.isRunning && !timerServiceState.isPaused
          syncEngine.dispatchTimerCommand(
            RemoteTimerCommand(
              action = if (isRunning) RemoteTimerCommand.Action.PAUSE else RemoteTimerCommand.Action.RESUME,
              taskId = timerServiceState.taskId,
              taskTitle = timerServiceState.taskTitle
            )
          )
        },
        onAdjustTimerMinutes = { mins ->
          syncEngine.dispatchTimerCommand(
            RemoteTimerCommand(
              action = RemoteTimerCommand.Action.ADJUST_MINUTES,
              remainingSeconds = mins * 60
            )
          )
        },
        centerContent = {
          when (selectedTab) {
            NavTab.TODAY -> {
              TodayScreen(
                viewModel = taskViewModel,
                onOpenAdd = onOpenAddToday
              )
            }
            NavTab.FUTURE -> {
              FutureScreen(
                viewModel = taskViewModel,
                onOpenAddForDate = onOpenAddForDate
              )
            }
            NavTab.JEE_TRACKER -> {
              MasteryTrackerScreen(
                viewModel = masteryViewModel,
                onScheduleSprintTask = { node ->
                  taskViewModel.saveTask(
                    title = "Review ${node.title}",
                    description = "Sprint review for ${node.track.displayName}",
                    category = "STUDY",
                    priority = "HIGH",
                    targetDate = taskViewModel.todayDateString,
                    estimatedMinutes = 24
                  )
                }
              )
            }
            NavTab.HISTORY -> {
              HistoryScreen(viewModel = taskViewModel)
            }
          }
        }
      )
    }

    // 3. Global Command Palette Modal (Ctrl + K)
    DesktopCommandPalette(
      isOpen = isCommandPaletteOpen,
      onDismiss = { isCommandPaletteOpen = false },
      onSelectTab = { selectedTab = it },
      onStartFocus = {
        syncEngine.dispatchTimerCommand(
          RemoteTimerCommand(
            action = RemoteTimerCommand.Action.START,
            remainingSeconds = 24 * 60,
            totalSeconds = 24 * 60,
            rhythmName = "Flow"
          )
        )
      },
      onOpenNewTask = onOpenAddToday,
      onOpenPairingQr = { isPairingQrOpen = true }
    )

    // 4. WhatsApp-style Encrypted QR Code Pairing Modal
    if (isPairingQrOpen) {
      DesktopPairingQrDialog(
        payload = pairingPayload,
        onDismiss = { isPairingQrOpen = false }
      )
    }
  }
}

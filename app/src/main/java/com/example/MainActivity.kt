package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.AtmosphericBackground
import com.example.ui.components.ConfettiAnimationOverlay
import com.example.ui.components.FloatingGlassNavBar
import com.example.ui.components.LiveStatusBarTimerBar
import com.example.ui.components.NavTab
import com.example.ui.dialogs.AddEditTaskSheet
import com.example.ui.dialogs.AuraAiPlannerSheet
import com.example.ui.dialogs.DataBackupSheet
import com.example.ui.dialogs.FocusSessionSheet
import com.example.ui.dialogs.ProfileSheet
import com.example.ui.dialogs.TaskDetailSheet
import com.example.ui.screens.FutureScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.JeeTrackerScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.viewmodel.MasteryTrackerViewModel
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.TaskViewModel

class MainActivity : ComponentActivity() {

  private var openFocusFromIntent = false

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    window.decorView.isSoundEffectsEnabled = false
    openFocusFromIntent = intent?.getBooleanExtra("OPEN_FOCUS_SESSION", false) == true

    setContent {
      MyApplicationTheme {
        AuraApp(
          initialOpenFocus = openFocusFromIntent
        )
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    if (intent.getBooleanExtra("OPEN_FOCUS_SESSION", false)) {
      openFocusFromIntent = true
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuraApp(
  viewModel: TaskViewModel = viewModel(),
  trackerViewModel: MasteryTrackerViewModel = viewModel(),
  initialOpenFocus: Boolean = false
) {
  val view = androidx.compose.ui.platform.LocalView.current
  androidx.compose.runtime.DisposableEffect(view) {
    view.isSoundEffectsEnabled = false
    onDispose {}
  }

  var currentTab by remember { mutableStateOf(NavTab.TODAY) }

  // Runtime notification permission launcher for Android 13+ (POST_NOTIFICATIONS)
  val context = androidx.compose.ui.platform.LocalContext.current
  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
    onResult = { /* Notification permission result handled */ }
  )

  LaunchedEffect(Unit) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      }
    }
    if (initialOpenFocus) {
      viewModel.openCurrentActiveSession()
    }
  }

  val isAddSheetOpen by viewModel.isAddSheetOpen.collectAsState()
  val activeDetailTask by viewModel.activeDetailTask.collectAsState()
  val isAiPlannerOpen by viewModel.isAiPlannerOpen.collectAsState()
  val isBackupSheetOpen by viewModel.isBackupSheetOpen.collectAsState()
  val isProfileSheetOpen by viewModel.isProfileSheetOpen.collectAsState()

  val addSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val focusSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val detailSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val aiPlannerSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val backupSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val profileSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  val onTabSelectedLambda = remember { { tab: NavTab -> currentTab = tab } }
  val onAddClickLambda = remember(viewModel) {
    {
      when (currentTab) {
        NavTab.FUTURE -> viewModel.openAddTask(viewModel.selectedFutureDate.value)
        else -> viewModel.openAddTask(viewModel.todayDateString)
      }
    }
  }

  // Handle hardware / gesture back button to return to TODAY tab if on another screen
  BackHandler(enabled = currentTab != NavTab.TODAY) {
    currentTab = NavTab.TODAY
  }

  var forceDesktopMode by remember { mutableStateOf(false) }

  androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isWidescreen = maxWidth >= 600.dp || forceDesktopMode

    if (isWidescreen) {
      com.example.ui.desktop.DesktopAppShell(
        taskViewModel = viewModel,
        masteryViewModel = trackerViewModel,
        onOpenAddToday = { viewModel.openAddTask(viewModel.todayDateString) },
        onOpenAddForDate = { date -> viewModel.openAddTask(date) }
      )
    } else {
      Box(modifier = Modifier.fillMaxSize()) {
        AtmosphericBackground {
          Column(
            modifier = Modifier
              .fillMaxSize()
              .statusBarsPadding()
          ) {
            // Isolated Live Status Bar Timer Pill
            IsolatedStatusBarTimerHost(
              viewModel = viewModel,
              onOpenChapterTimer = { chapterId ->
                currentTab = NavTab.JEE_TRACKER
                trackerViewModel.openNodeDetailById(chapterId)
              }
            )

            val saveableStateHolder = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
            Box(
              modifier = Modifier
                .weight(1f)
                .fillMaxSize(),
              contentAlignment = Alignment.TopCenter
            ) {
              saveableStateHolder.SaveableStateProvider(key = currentTab.name) {
                when (currentTab) {
                  NavTab.TODAY -> TodayScreen(
                    viewModel = viewModel,
                    onOpenAdd = { viewModel.openAddTask(viewModel.todayDateString) }
                  )
                  NavTab.FUTURE -> FutureScreen(
                    viewModel = viewModel,
                    onOpenAddForDate = { date -> viewModel.openAddTask(date) }
                  )
                  NavTab.JEE_TRACKER -> JeeTrackerScreen(
                    viewModel = trackerViewModel,
                    onScheduleSprintTask = { _ ->
                      viewModel.openAddTask(viewModel.todayDateString)
                    },
                    onOpenBackup = { viewModel.openBackupSheet() }
                  )
                  NavTab.HISTORY -> HistoryScreen(
                    viewModel = viewModel
                  )
                }
              }
            }
          }
        }

        // Floating Bottom Navigation Dock + FAB
        FloatingGlassNavBar(
          selectedTab = currentTab,
          onTabSelected = onTabSelectedLambda,
          onAddClick = onAddClickLambda,
          modifier = Modifier.align(Alignment.BottomCenter)
        )
      }
    }

    // Glassmorphism Add / Edit Task Modal Bottom Sheet
    if (isAddSheetOpen) {
      val editingTask by viewModel.editingTask.collectAsState()
      val targetDateForNewTask by viewModel.targetDateForNewTask.collectAsState()
      AddEditTaskSheet(
        sheetState = addSheetState,
        editingTask = editingTask,
        initialDate = targetDateForNewTask,
        onDismiss = { viewModel.closeAddSheet() },
        onSave = { title, desc, category, priority, targetDate, minutes, isStarred ->
          viewModel.saveTask(
            title = title,
            description = desc,
            category = category,
            priority = priority,
            targetDate = targetDate,
            estimatedMinutes = minutes,
            isStarred = isStarred
          )
        }
      )
    }

    // Isolated Focus Mode Session Sheet Host (prevents 1s timer ticks from recomposing AuraApp)
    IsolatedFocusSessionSheetHost(
      viewModel = viewModel,
      focusSheetState = focusSheetState
    )

    // Glassmorphic Task Detail & Subtasks / Reschedule Sheet
    if (activeDetailTask != null) {
      TaskDetailSheet(
        sheetState = detailSheetState,
        task = activeDetailTask,
        onDismiss = { viewModel.closeTaskDetail() },
        onToggleComplete = { viewModel.toggleTaskCompletion(activeDetailTask!!) },
        onToggleStar = { viewModel.toggleTaskStarred(activeDetailTask!!) },
        onRescheduleToTomorrow = { viewModel.rescheduleToTomorrow(activeDetailTask!!.id) },
        onRescheduleToDate = { date -> viewModel.rescheduleTask(activeDetailTask!!.id, date) },
        onUpdateSubtasks = { subtasks -> viewModel.updateSubtasks(activeDetailTask!!.id, subtasks) },
        onStartFocus = { viewModel.openFocusSession(activeDetailTask!!) },
        onEdit = {
          val t = activeDetailTask!!
          viewModel.closeTaskDetail()
          viewModel.openEditTask(t)
        },
        onDelete = { viewModel.deleteTask(activeDetailTask!!.id) }
      )
    }

    // Delightful smooth confetti animation overlay triggered upon daily target completion
    val showCelebrationConfetti by viewModel.showCelebrationConfetti.collectAsState()
    ConfettiAnimationOverlay(
      isVisible = showCelebrationConfetti,
      onDismiss = { viewModel.dismissCelebration() }
    )

    // AI Schedule Architect Sheet
    if (isAiPlannerOpen) {
      val isAiGenerating by viewModel.isAiGenerating.collectAsState()
      val aiPlanResult by viewModel.aiPlanResult.collectAsState()
      AuraAiPlannerSheet(
        sheetState = aiPlannerSheetState,
        isGenerating = isAiGenerating,
        aiPlanResult = aiPlanResult,
        onDismiss = { viewModel.closeAiPlanner() },
        onGeneratePlan = { desc, time, model -> viewModel.generateAiSchedule(desc, time, model) },
        onApplyTasks = { tasks -> viewModel.applyAiGeneratedTasks(tasks) }
      )
    }

      // Data Backup & Phone Update Transfer Sheet
      if (isBackupSheetOpen) {
        val backupStatusMessage by viewModel.backupStatusMessage.collectAsState()
        val allTasks by viewModel.allTasks.collectAsState()
        val trackerStats by trackerViewModel.overallStats.collectAsState()
        DataBackupSheet(
          sheetState = backupSheetState,
          totalTasksCount = allTasks.size,
          progressedChaptersCount = trackerStats.masteredNodes + trackerStats.inProgressNodes,
          totalQuestionsSolved = trackerStats.totalQuestionsSolved,
          backupStatusMessage = backupStatusMessage,
          isLegacyPackageDetected = viewModel.isLegacyPackageDetected,
          onExportBackup = { uri -> viewModel.exportBackupToUri(uri) },
          onExportToDownloads = { viewModel.exportBackupToDownloads() },
          onImportBackup = { uri -> viewModel.importBackupFromUri(uri) },
          onCopyBackup = { cb -> viewModel.copyBackupToClipboard(cb) },
          onPasteBackup = { raw -> viewModel.importBackupFromClipboard(raw) },
          onScanUsbBackup = { viewModel.scanAndRestoreUsbBackup() },
          onDismiss = { viewModel.closeBackupSheet() }
        )
      }

      // Apple x One UI Minimal Profile & Same-Wi-Fi Windows Connection Sheet
      if (isProfileSheetOpen) {
        val localProfile by viewModel.localProfile.collectAsState()
        val syncConnState by viewModel.syncConnectionState.collectAsState()
        val discoveredPeers by viewModel.discoveredPeers.collectAsState()
        val lastHostIp by viewModel.lastHostIp.collectAsState()
        ProfileSheet(
          sheetState = profileSheetState,
          profile = localProfile,
          connectionState = syncConnState,
          discoveredPeers = discoveredPeers,
          lastHostIp = lastHostIp,
          onUpdateDisplayName = { viewModel.updateProfileName(it) },
          onConnectPeer = { ip, port, code -> viewModel.connectToWindowsPeer(ip, port, code) },
          onDisconnectPeer = { viewModel.disconnectWindowsPeer() },
          onDismiss = { viewModel.closeProfileSheet() }
        )
      }
  }
}

@Composable
private fun IsolatedStatusBarTimerHost(
  viewModel: TaskViewModel,
  onOpenChapterTimer: (Long) -> Unit
) {
  val serviceState by viewModel.serviceState.collectAsState()
  val isFocusSheetOpen by viewModel.isFocusSheetOpen.collectAsState()
  val isTimerActive = serviceState.isRunning || serviceState.isPaused

  LiveStatusBarTimerBar(
    remainingSeconds = serviceState.remainingSeconds,
    taskTitle = serviceState.taskTitle,
    isVisible = isTimerActive && !isFocusSheetOpen,
    onClick = {
      if (serviceState.chapterId > 0L) {
        onOpenChapterTimer(serviceState.chapterId)
      } else {
        viewModel.openCurrentActiveSession()
      }
    }
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IsolatedFocusSessionSheetHost(
  viewModel: TaskViewModel,
  focusSheetState: androidx.compose.material3.SheetState
) {
  val isFocusSheetOpen by viewModel.isFocusSheetOpen.collectAsState()
  if (!isFocusSheetOpen) return

  val focusTask by viewModel.focusTask.collectAsState()
  val serviceState by viewModel.serviceState.collectAsState()
  if (focusTask == null && serviceState.taskId <= 0L) return

  val focusTotalSeconds by viewModel.focusTotalSeconds.collectAsState()
  val focusRemainingSeconds by viewModel.focusRemainingSeconds.collectAsState()
  val isFocusRunning by viewModel.isFocusRunning.collectAsState()

  FocusSessionSheet(
    sheetState = focusSheetState,
    task = focusTask,
    totalSeconds = focusTotalSeconds,
    remainingSeconds = focusRemainingSeconds,
    isRunning = isFocusRunning,
    onToggleTimer = { viewModel.toggleFocusTimer() },
    onAdjustMinutes = { delta -> viewModel.adjustFocusMinutes(delta) },
    onSetPresetMinutes = { mins -> viewModel.setFocusPresetMinutes(mins) },
    onResetToDefault = { viewModel.resetFocusToDefault() },
    onComplete = { viewModel.completeCurrentFocusTask() },
    onDismiss = {
      viewModel.dismissFocusSheet()
    }
  )
}

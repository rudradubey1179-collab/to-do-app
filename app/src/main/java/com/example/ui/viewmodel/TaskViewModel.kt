package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import android.net.Uri
import com.example.data.ai.AiGeneratedTask
import com.example.data.ai.AiPlanResult
import com.example.data.ai.GeminiTaskPlannerService
import com.example.data.backup.DataBackupManager
import com.example.data.database.AppDatabase
import com.example.data.model.DailyNote
import com.example.data.model.DailyRecord
import com.example.data.model.MonthlyRecord
import com.example.data.model.ProductivitySummary
import com.example.data.model.SubtaskItem
import com.example.data.model.Task
import com.example.data.repository.TaskRepository
import com.example.data.sync.AuraSyncEngine
import com.example.data.sync.DiscoveredPeer
import com.example.data.sync.LocalProfile
import com.example.data.sync.SyncConnectionState
import com.example.data.sync.SyncDatabaseBridge
import com.example.service.FocusServiceState
import com.example.service.FocusTimerService
import com.example.service.TaskNotificationHelper
import com.example.ui.screens.AnalyticsCalculator
import com.example.ui.screens.IndexedAnalyticsSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

enum class TaskFilter(val label: String) {
  ALL("All"),
  PENDING("Left"),
  COMPLETED("Done")
}

class TaskViewModel(application: Application) : AndroidViewModel(application) {

  private val database: AppDatabase = AppDatabase.getDatabase(application)
  private val repository: TaskRepository = TaskRepository(
    database.taskDao(),
    database.dailyNoteDao(),
    database.masteryNodeDao()
  )

  private val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
  val todayDateString: String = LocalDate.now().format(dateFormatter)
  val tomorrowDateString: String = LocalDate.now().plusDays(1).format(dateFormatter)

  private val _todayFilter = MutableStateFlow(TaskFilter.ALL)
  val todayFilter: StateFlow<TaskFilter> = _todayFilter.asStateFlow()

  private val _selectedCategoryFilter = MutableStateFlow<String?>(null)
  val selectedCategoryFilter: StateFlow<String?> = _selectedCategoryFilter.asStateFlow()

  private val _onlyStarredFilter = MutableStateFlow(false)
  val onlyStarredFilter: StateFlow<Boolean> = _onlyStarredFilter.asStateFlow()

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _selectedFutureDate = MutableStateFlow(LocalDate.now().format(dateFormatter))
  val selectedFutureDate: StateFlow<String> = _selectedFutureDate.asStateFlow()

  private val _isAddSheetOpen = MutableStateFlow(false)
  val isAddSheetOpen: StateFlow<Boolean> = _isAddSheetOpen.asStateFlow()

  private val _editingTask = MutableStateFlow<Task?>(null)
  val editingTask: StateFlow<Task?> = _editingTask.asStateFlow()

  private val _activeDetailTask = MutableStateFlow<Task?>(null)
  val activeDetailTask: StateFlow<Task?> = _activeDetailTask.asStateFlow()

  private val _targetDateForNewTask = MutableStateFlow(todayDateString)
  val targetDateForNewTask: StateFlow<String> = _targetDateForNewTask.asStateFlow()

  // Focus Session State (Backed by Foreground Service & persistent in Room)
  val serviceState: StateFlow<FocusServiceState> = FocusTimerService.serviceState

  private val _focusTask = MutableStateFlow<Task?>(null)
  val focusTask: StateFlow<Task?> = _focusTask.asStateFlow()

  private val _focusTotalSeconds = MutableStateFlow(24 * 60)
  val focusTotalSeconds: StateFlow<Int> = _focusTotalSeconds.asStateFlow()

  private val _focusRemainingSeconds = MutableStateFlow(24 * 60)
  val focusRemainingSeconds: StateFlow<Int> = _focusRemainingSeconds.asStateFlow()

  private val _isFocusRunning = MutableStateFlow(false)
  val isFocusRunning: StateFlow<Boolean> = _isFocusRunning.asStateFlow()

  private val _isFocusSheetOpen = MutableStateFlow(false)
  val isFocusSheetOpen: StateFlow<Boolean> = _isFocusSheetOpen.asStateFlow()

  // AI Planner State (Gemini 3.5 Flash)
  private val _isAiPlannerOpen = MutableStateFlow(false)
  val isAiPlannerOpen: StateFlow<Boolean> = _isAiPlannerOpen.asStateFlow()

  private val _isAiGenerating = MutableStateFlow(false)
  val isAiGenerating: StateFlow<Boolean> = _isAiGenerating.asStateFlow()

  private val _aiPlanResult = MutableStateFlow<AiPlanResult?>(null)
  val aiPlanResult: StateFlow<AiPlanResult?> = _aiPlanResult.asStateFlow()

  private var aiScheduleJob: Job? = null

  // Confetti Celebration Overlay State
  private val _showCelebrationConfetti = MutableStateFlow(false)
  val showCelebrationConfetti: StateFlow<Boolean> = _showCelebrationConfetti.asStateFlow()

  // Data Backup & Phone Update Sync Sheet State
  private val _isBackupSheetOpen = MutableStateFlow(false)
  val isBackupSheetOpen: StateFlow<Boolean> = _isBackupSheetOpen.asStateFlow()

  private val _backupStatusMessage = MutableStateFlow<String?>(null)
  val backupStatusMessage: StateFlow<String?> = _backupStatusMessage.asStateFlow()

  // Apple x One UI Profile & Same-Wi-Fi Device Pairing State
  private val syncEngine = AuraSyncEngine.getInstance()
  private val _isProfileSheetOpen = MutableStateFlow(false)
  val isProfileSheetOpen: StateFlow<Boolean> = _isProfileSheetOpen.asStateFlow()
  val syncConnectionState: StateFlow<SyncConnectionState> = syncEngine.connectionState
  val localProfile: StateFlow<LocalProfile> = syncEngine.localProfile
  val discoveredPeers: StateFlow<List<DiscoveredPeer>> = syncEngine.discoveredPeers
  val lastHostIp: StateFlow<String> = syncEngine.lastHostIp

  private var hasCelebratedToday = false

  // Raw today tasks stream from Room
  val rawTodayTasks: StateFlow<List<Task>> = repository.getTasksForDate(todayDateString)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  // Filtered today tasks based on Status, Category, Starred, and Search Query
  val filteredTodayTasks: StateFlow<List<Task>> = combine(
    rawTodayTasks,
    _todayFilter,
    _selectedCategoryFilter,
    _onlyStarredFilter,
    _searchQuery
  ) { tasks, filter, category, onlyStarred, query ->
    val q = query.trim().lowercase()
    tasks.filter { task ->
      val matchesStatus = when (filter) {
        TaskFilter.ALL -> true
        TaskFilter.PENDING -> !task.isCompleted
        TaskFilter.COMPLETED -> task.isCompleted
      }
      val matchesCategory = category == null || task.category == category
      val matchesStarred = !onlyStarred || task.isStarred
      val matchesQuery = q.isEmpty() || task.title.lowercase().contains(q) || task.description.lowercase().contains(q)

      matchesStatus && matchesCategory && matchesStarred && matchesQuery
    }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  // Today's work metrics (done, left, completion rate, estimated time)
  val todayRecord: StateFlow<DailyRecord> = rawTodayTasks.combine(_todayFilter) { tasks, _ ->
    val total = tasks.size
    val completed = tasks.count { it.isCompleted }
    val remaining = total - completed
    val rate = if (total > 0) ((completed.toDouble() / total) * 100).toInt() else 0
    val estRemainingMins = tasks.filter { !it.isCompleted }.sumOf { it.estimatedMinutes ?: 0 }
    val totalEstMins = tasks.sumOf { it.estimatedMinutes ?: 0 }

    DailyRecord(
      date = todayDateString,
      totalTasks = total,
      completedTasks = completed,
      remainingTasks = remaining,
      completionRate = rate,
      estimatedRemainingMinutes = estRemainingMins,
      totalEstimatedMinutes = totalEstMins
    )
  }.stateIn(
    viewModelScope,
    SharingStarted.WhileSubscribed(5000),
    DailyRecord(todayDateString, 0, 0, 0, 0, 0, 0)
  )

  // Future tasks stream (scheduled after today)
  val futureTasks: StateFlow<List<Task>> = repository.getFutureTasks(todayDateString)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  // Overdue tasks stream (scheduled before today and not completed)
  val overdueTasks: StateFlow<List<Task>> = repository.getOverdueTasks(todayDateString)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  // All tasks stream for day-by-day task inspections in history
  val allTasks: StateFlow<List<Task>> = repository.getAllTasks()
    .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

  // Pre-indexed analytics snapshot computed on background thread so Analytics tab opens instantaneously
  val analyticsSnapshot: StateFlow<IndexedAnalyticsSnapshot> = repository.getAllTasks()
    .map { tasks -> AnalyticsCalculator.buildIndexedSnapshot(tasks) }
    .flowOn(Dispatchers.Default)
    .stateIn(
      viewModelScope,
      SharingStarted.Eagerly,
      IndexedAnalyticsSnapshot()
    )

  // History records stream: record of work done and left per day, with completion rates
  val historyDailyRecords: StateFlow<List<DailyRecord>> = repository.getDailyRecords()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  // Overall productivity summary & streak
  val productivitySummary: StateFlow<ProductivitySummary> = repository.getProductivitySummary()
    .stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      ProductivitySummary(0, 0, 0, 0, 0, 0)
    )

  // Monthly Records & Month-wise Progress State
  val currentMonthKey: String = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"))

  private val _selectedMonthKey = MutableStateFlow(currentMonthKey)
  val selectedMonthKey: StateFlow<String> = _selectedMonthKey.asStateFlow()

  val monthlyRecords: StateFlow<List<MonthlyRecord>> = repository.getMonthlyRecords()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  fun selectMonth(monthKey: String) {
    _selectedMonthKey.value = monthKey
  }

  init {
    syncEngine.initialize(application, database)
    viewModelScope.launch {
      TaskNotificationHelper.createNotificationChannel(application)
      DataBackupManager.autoRestoreIfDatabaseReset(application, database)
    }

    viewModelScope.launch {
      allTasks.collect { tasks ->
        if (tasks.isNotEmpty()) {
          DataBackupManager.saveAutoSnapshot(getApplication(), database)
        }
      }
    }

    // Observe foreground service state changes live
    viewModelScope.launch {
      FocusTimerService.serviceState.collect { s ->
        if (s.isRunning || s.isPaused) {
          _focusRemainingSeconds.value = s.remainingSeconds
          _focusTotalSeconds.value = s.totalSeconds
          _isFocusRunning.value = s.isRunning && !s.isPaused

          if (_focusTask.value == null && s.taskId > 0) {
            val all = repository.getAllTasks().firstOrNull() ?: emptyList()
            _focusTask.value = all.firstOrNull { it.id == s.taskId }
          }
        } else {
          if (_isFocusRunning.value) {
            _isFocusRunning.value = false
          }
        }
      }
    }

    // Auto-trigger confetti when user completes their daily target of tasks
    viewModelScope.launch {
      todayRecord.collect { record ->
        if (record.totalTasks > 0 && record.remainingTasks == 0) {
          if (!hasCelebratedToday) {
            hasCelebratedToday = true
            _showCelebrationConfetti.value = true
          }
        } else if (record.remainingTasks > 0) {
          hasCelebratedToday = false
        }
      }
    }
  }

  fun triggerCelebration() {
    _showCelebrationConfetti.value = true
  }

  fun dismissCelebration() {
    _showCelebrationConfetti.value = false
  }

  fun setTodayFilter(filter: TaskFilter) {
    _todayFilter.value = filter
  }

  fun setCategoryFilter(category: String?) {
    _selectedCategoryFilter.value = if (_selectedCategoryFilter.value == category) null else category
  }

  fun toggleOnlyStarredFilter() {
    _onlyStarredFilter.value = !_onlyStarredFilter.value
  }

  fun setSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun setSelectedFutureDate(date: String) {
    _selectedFutureDate.value = date
  }

  fun openAddTask(prefilledDate: String? = null) {
    _editingTask.value = null
    _targetDateForNewTask.value = prefilledDate ?: todayDateString
    _isAddSheetOpen.value = true
  }

  fun openEditTask(task: Task) {
    _editingTask.value = task
    _targetDateForNewTask.value = task.targetDate
    _isAddSheetOpen.value = true
  }

  fun closeAddSheet() {
    _isAddSheetOpen.value = false
    _editingTask.value = null
  }

  fun openAiPlanner() {
    _isAiPlannerOpen.value = true
    GeminiTaskPlannerService.warmupConnection()
  }

  fun closeAiPlanner() {
    aiScheduleJob?.cancel()
    aiScheduleJob = null
    _isAiGenerating.value = false
    _isAiPlannerOpen.value = false
  }

  fun generateAiSchedule(
    description: String,
    availableTime: String?,
    preferredModelId: String? = null
  ) {
    aiScheduleJob?.cancel()
    aiScheduleJob = viewModelScope.launch {
      _isAiGenerating.value = true
      try {
        val result = GeminiTaskPlannerService.generateSchedule(
          userDescription = description,
          todayDate = todayDateString,
          availableHours = availableTime,
          preferredModelId = preferredModelId
        )
        _aiPlanResult.value = result
      } finally {
        _isAiGenerating.value = false
      }
    }
  }

  fun applyAiGeneratedTasks(tasks: List<AiGeneratedTask>) {
    viewModelScope.launch {
      val existingKeys = database.taskDao().getAllTasksList()
        .map { SyncDatabaseBridge.taskSyncKey(it.title, it.targetDate) }
        .toMutableSet()
      val uniqueNew = mutableListOf<Task>()
      for (gen in tasks) {
        val candidate = gen.toTask()
        val normalizedTitle = SyncDatabaseBridge.normalizeText(candidate.title)
        if (normalizedTitle.isBlank()) continue
        val key = SyncDatabaseBridge.taskSyncKey(normalizedTitle, candidate.targetDate)
        if (existingKeys.add(key)) {
          uniqueNew.add(candidate.copy(title = normalizedTitle))
          SyncDatabaseBridge.touchTask(normalizedTitle, candidate.targetDate)
        }
      }
      if (uniqueNew.isNotEmpty()) {
        repository.insertTasks(uniqueNew)
        syncEngine.notifyLocalDataChanged()
      }
      closeAiPlanner()
      _aiPlanResult.value = null
    }
  }

  fun openTaskDetail(task: Task) {
    _activeDetailTask.value = task
  }

  fun closeTaskDetail() {
    _activeDetailTask.value = null
  }

  fun saveTask(
    title: String,
    description: String,
    category: String,
    priority: String,
    targetDate: String,
    estimatedMinutes: Int?,
    isStarred: Boolean = false
  ) {
    val trimmedTitle = SyncDatabaseBridge.normalizeText(title)
    if (trimmedTitle.isBlank()) return

    val existing = _editingTask.value
    closeAddSheet()

    viewModelScope.launch {
      val newKey = SyncDatabaseBridge.taskSyncKey(trimmedTitle, targetDate)
      if (existing != null) {
        val oldKey = SyncDatabaseBridge.taskSyncKey(existing.title, existing.targetDate)
        if (oldKey != newKey) {
          SyncDatabaseBridge.recordDeletedTask(existing.title, existing.targetDate)
        }
        val duplicateTarget = database.taskDao().getAllTasksList()
          .firstOrNull { it.id != existing.id && SyncDatabaseBridge.taskSyncKey(it.title, it.targetDate) == newKey }
        if (duplicateTarget != null) {
          database.taskDao().deleteTaskById(duplicateTarget.id)
        }
        repository.updateTask(
          existing.copy(
            title = trimmedTitle,
            description = description.trim(),
            category = category,
            priority = priority,
            targetDate = targetDate,
            estimatedMinutes = estimatedMinutes,
            isStarred = isStarred
          )
        )
      } else {
        val alreadyExists = database.taskDao().getAllTasksList()
          .firstOrNull { SyncDatabaseBridge.taskSyncKey(it.title, it.targetDate) == newKey }
        if (alreadyExists != null) {
          repository.updateTask(
            alreadyExists.copy(
              title = trimmedTitle,
              description = description.trim().ifBlank { alreadyExists.description },
              category = category,
              priority = priority,
              targetDate = targetDate,
              estimatedMinutes = estimatedMinutes ?: alreadyExists.estimatedMinutes,
              isStarred = isStarred || alreadyExists.isStarred
            )
          )
        } else {
          repository.insertTask(
            Task(
              title = trimmedTitle,
              description = description.trim(),
              category = category,
              priority = priority,
              targetDate = targetDate,
              estimatedMinutes = estimatedMinutes,
              isStarred = isStarred,
              focusTotalSeconds = (estimatedMinutes ?: 24) * 60,
              focusRemainingSeconds = (estimatedMinutes ?: 24) * 60
            )
          )
        }
      }
      SyncDatabaseBridge.touchTask(trimmedTitle, targetDate)
      syncEngine.notifyLocalDataChanged()
    }
  }

  fun toggleTaskCompletion(task: Task) {
    if (_focusTask.value?.id == task.id && !task.isCompleted) {
      if (_activeDetailTask.value?.id == task.id) {
        _activeDetailTask.value = _activeDetailTask.value?.copy(isCompleted = true)
      }
      completeCurrentFocusTask()
      return
    }
    viewModelScope.launch {
      SyncDatabaseBridge.touchTask(task.title, task.targetDate)
      repository.toggleTaskCompletion(task)
      syncEngine.notifyLocalDataChanged()
      if (_activeDetailTask.value?.id == task.id) {
        _activeDetailTask.value = _activeDetailTask.value?.copy(isCompleted = !task.isCompleted)
      }
    }
  }

  fun toggleTaskStarred(task: Task) {
    viewModelScope.launch {
      SyncDatabaseBridge.touchTask(task.title, task.targetDate)
      repository.toggleTaskStarred(task)
      syncEngine.notifyLocalDataChanged()
      if (_activeDetailTask.value?.id == task.id) {
        _activeDetailTask.value = _activeDetailTask.value?.copy(isStarred = !task.isStarred)
      }
    }
  }

  fun rescheduleToTomorrow(taskId: Long) {
    rescheduleTask(taskId, tomorrowDateString)
  }

  fun rescheduleTask(taskId: Long, newDate: String) {
    viewModelScope.launch {
      val before = database.taskDao().getTaskById(taskId) ?: return@launch
      if (before.targetDate != newDate) {
        SyncDatabaseBridge.recordDeletedTask(before.title, before.targetDate)
        repository.rescheduleTask(taskId, newDate)
        SyncDatabaseBridge.touchTask(before.title, newDate)
        syncEngine.notifyLocalDataChanged()
      }
      if (_activeDetailTask.value?.id == taskId) {
        _activeDetailTask.value = _activeDetailTask.value?.copy(targetDate = newDate)
      }
    }
  }

  fun rescheduleAllOverdueToToday() {
    viewModelScope.launch {
      val overdue = overdueTasks.value
      val ids = overdue.map { it.id }
      if (ids.isNotEmpty()) {
        for (task in overdue) {
          if (task.targetDate != todayDateString) {
            SyncDatabaseBridge.recordDeletedTask(task.title, task.targetDate)
            SyncDatabaseBridge.touchTask(task.title, todayDateString)
          }
        }
        repository.rescheduleTasks(ids, todayDateString)
        syncEngine.notifyLocalDataChanged()
        TaskNotificationHelper.cancelOverdueNotification(getApplication())
      }
    }
  }

  fun triggerOverdueNotification() {
    val tasks = overdueTasks.value
    if (tasks.isNotEmpty()) {
      TaskNotificationHelper.notifyOverdueTasks(getApplication(), tasks)
    }
  }

  fun updateSubtasks(taskId: Long, subtasks: List<SubtaskItem>) {
    viewModelScope.launch {
      repository.updateSubtasks(taskId, subtasks)
      database.taskDao().getTaskById(taskId)?.let {
        SyncDatabaseBridge.touchTask(it.title, it.targetDate)
      }
      syncEngine.notifyLocalDataChanged()
      if (_activeDetailTask.value?.id == taskId) {
        _activeDetailTask.value = _activeDetailTask.value?.withUpdatedSubtasks(subtasks)
      }
    }
  }

  fun deleteTask(id: Long) {
    viewModelScope.launch {
      val toDelete = database.taskDao().getTaskById(id)
      if (_focusTask.value?.id == id) {
        FocusTimerService.stopTimer(getApplication())
        _isFocusSheetOpen.value = false
        _focusTask.value = null
      }
      repository.deleteTask(id)
      if (toDelete != null) {
        syncEngine.recordTaskDeletion(toDelete.title, toDelete.targetDate)
      } else {
        syncEngine.notifyLocalDataChanged()
      }
      if (_activeDetailTask.value?.id == id) {
        closeTaskDetail()
      }
    }
  }

  // --- Daily Reflection Note ---
  fun getDailyNote(date: String): Flow<DailyNote?> = repository.getDailyNote(date)

  fun saveDailyNote(date: String, note: String) {
    viewModelScope.launch {
      repository.saveDailyNote(date, note)
      DataBackupManager.saveAutoSnapshot(getApplication(), database)
      syncEngine.notifyLocalDataChanged()
    }
  }

  // --- Profile & Wi-Fi Connection Actions ---
  fun openProfileSheet() {
    syncEngine.startDiscovery()
    _isProfileSheetOpen.value = true
  }

  fun closeProfileSheet() {
    syncEngine.stopDiscovery()
    _isProfileSheetOpen.value = false
  }

  fun updateProfileName(name: String) {
    syncEngine.updateDisplayName(name)
  }

  fun connectToWindowsPeer(hostIp: String, port: Int, pairingCode: String) {
    syncEngine.connectWithPairingCode(hostIp = hostIp, port = port, pairingCode = pairingCode)
  }

  fun disconnectWindowsPeer() {
    syncEngine.disconnectPeer()
  }

  // --- Focus Session Methods with Background Foreground Service & Status Bar Notification ---
  fun openFocusSession(task: Task) {
    _focusTask.value = task

    val currentSvc = FocusTimerService.serviceState.value
    if (currentSvc.taskId == task.id && (currentSvc.isRunning || currentSvc.isPaused)) {
      // Re-opening the sheet for an already active background task
      _focusTotalSeconds.value = currentSvc.totalSeconds
      _focusRemainingSeconds.value = currentSvc.remainingSeconds
      _isFocusRunning.value = currentSvc.isRunning && !currentSvc.isPaused
      _isFocusSheetOpen.value = true
      return
    }

    // Persisted time: default to 24 min if unset or 0
    val totalSecs = if (task.focusTotalSeconds > 0) task.focusTotalSeconds else 24 * 60
    val remainingSecs = if (task.focusRemainingSeconds > 0) task.focusRemainingSeconds else totalSecs

    _focusTotalSeconds.value = totalSecs
    _focusRemainingSeconds.value = remainingSecs
    _isFocusRunning.value = true
    _isFocusSheetOpen.value = true

    // Launch background Foreground Service with live notification!
    FocusTimerService.startTimer(
      context = getApplication(),
      taskId = task.id,
      taskTitle = task.title,
      remainingSeconds = remainingSecs,
      totalSeconds = totalSecs
    )
  }

  fun openCurrentActiveSession() {
    _isFocusSheetOpen.value = true
  }

  fun adjustFocusMinutes(deltaMinutes: Int) {
    val currentRem = _focusRemainingSeconds.value
    val currentTot = _focusTotalSeconds.value

    val newRem = (currentRem + deltaMinutes * 60).coerceAtLeast(60)
    val newTot = (currentTot + deltaMinutes * 60).coerceAtLeast(newRem)

    _focusRemainingSeconds.value = newRem
    _focusTotalSeconds.value = newTot

    val task = _focusTask.value ?: return
    viewModelScope.launch {
      repository.updateFocusTime(task.id, newRem, newTot)
    }

    // Signal foreground service
    FocusTimerService.adjustTime(getApplication(), deltaMinutes)
  }

  fun setFocusPresetMinutes(minutes: Int) {
    val seconds = minutes * 60
    _focusTotalSeconds.value = seconds
    _focusRemainingSeconds.value = seconds

    val task = _focusTask.value ?: return
    viewModelScope.launch {
      repository.updateFocusTime(task.id, seconds, seconds)
    }

    // Restart timer with the newly chosen duration
    FocusTimerService.startTimer(
      context = getApplication(),
      taskId = task.id,
      taskTitle = task.title,
      remainingSeconds = seconds,
      totalSeconds = seconds
    )
  }

  fun resetFocusToDefault() {
    setFocusPresetMinutes(24)
  }

  /**
   * Called when user dismisses the focus sheet.
   * NOTE: The timer REMAINS ACTIVE in the background Foreground Service and status bar!
   */
  fun dismissFocusSheet() {
    _isFocusSheetOpen.value = false
  }

  fun toggleFocusTimer() {
    if (_isFocusRunning.value) {
      _isFocusRunning.value = false
      FocusTimerService.pauseTimer(getApplication())
    } else {
      _isFocusRunning.value = true
      FocusTimerService.resumeTimer(getApplication())
    }
  }

  fun completeCurrentFocusTask() {
    val task = _focusTask.value ?: return
    _isFocusSheetOpen.value = false
    _focusTask.value = null
    viewModelScope.launch {
      val latest = database.taskDao().getTaskById(task.id) ?: task
      if (!latest.isCompleted) {
        SyncDatabaseBridge.touchTask(latest.title, latest.targetDate)
        repository.toggleTaskCompletion(latest)
      }
      repository.updateFocusTime(latest.id, 0, _focusTotalSeconds.value)
      FocusTimerService.completeTask(getApplication())
      syncEngine.notifyLocalDataChanged()
    }
  }

  fun openBackupSheet() {
    _backupStatusMessage.value = null
    _isBackupSheetOpen.value = true
  }

  fun closeBackupSheet() {
    _isBackupSheetOpen.value = false
    _backupStatusMessage.value = null
  }

  fun exportBackupToUri(uri: Uri) {
    viewModelScope.launch {
      try {
        val summary = DataBackupManager.exportToUri(getApplication(), database, uri)
        _backupStatusMessage.value =
          "Backup exported (${summary.tasksCount} tasks, ${summary.chaptersWithProgressCount} active chapters, ${summary.totalQuestionsSolved} Qs)"
      } catch (e: Exception) {
        _backupStatusMessage.value = "Export failed: ${e.localizedMessage ?: "Unknown error"}"
      }
    }
  }

  fun exportBackupToDownloads() {
    viewModelScope.launch {
      try {
        val stamp = java.time.LocalDateTime.now()
          .format(DateTimeFormatter.ofPattern("yyyy_MM_dd_HHmm"))
        val fileName = "Todoery_Backup_$stamp.json"
        val (savedPath, summary) = DataBackupManager.exportToDownloads(
          getApplication(),
          database,
          fileName
        )
        _backupStatusMessage.value =
          "Saved to $savedPath (${summary.tasksCount} tasks, ${summary.chaptersWithProgressCount} chapters, ${summary.totalQuestionsSolved} Qs)"
      } catch (e: Exception) {
        _backupStatusMessage.value = "Save failed: ${e.localizedMessage ?: "Unknown error"}"
      }
    }
  }

  fun copyBackupToClipboard(onCopied: (String) -> Unit) {
    viewModelScope.launch {
      try {
        val json = DataBackupManager.createBackupTextForClipboard(getApplication(), database)
        onCopied(json)
        _backupStatusMessage.value = "Full backup copied to clipboard! Paste it in the new version to restore."
      } catch (e: Exception) {
        _backupStatusMessage.value = "Copy failed: ${e.localizedMessage ?: "Unknown error"}"
      }
    }
  }

  fun importBackupFromClipboard(rawJson: String) {
    viewModelScope.launch {
      try {
        val summary = DataBackupManager.importFromRawJson(getApplication(), database, rawJson)
        _backupStatusMessage.value =
          "Restored ${summary.tasksCount} tasks, ${summary.chaptersWithProgressCount} chapters & ${summary.totalQuestionsSolved} Qs from clipboard!"
      } catch (e: Exception) {
        _backupStatusMessage.value = "Clipboard restore failed: Copy a valid backup first."
      }
    }
  }

  val isLegacyPackageDetected: Boolean
    get() = DataBackupManager.isLegacyPackageInstalled(getApplication())

  fun scanAndRestoreUsbBackup() {
    viewModelScope.launch {
      try {
        val summary = DataBackupManager.restoreFromUsbBackupFolder(getApplication(), database)
        _backupStatusMessage.value = if (summary != null) {
          "Restored ${summary.tasksCount} tasks, ${summary.chaptersWithProgressCount} chapters & ${summary.totalQuestionsSolved} Qs from USB backup!"
        } else {
          "No backup file found in Android/data/${getApplication<Application>().packageName}/files/backups/. Use Restore File to pick a JSON backup."
        }
      } catch (e: Exception) {
        _backupStatusMessage.value = "USB restore failed: ${e.localizedMessage ?: "Unknown error"}"
      }
    }
  }

  fun importBackupFromUri(uri: Uri) {
    viewModelScope.launch {
      try {
        val summary = DataBackupManager.importFromUri(getApplication(), database, uri)
        _backupStatusMessage.value =
          "Restored ${summary.tasksCount} tasks, ${summary.chaptersWithProgressCount} chapters & ${summary.totalQuestionsSolved} Qs!"
      } catch (e: Exception) {
        _backupStatusMessage.value = "Restore failed: Please select a valid Todoery / AuraTask JSON backup file."
      }
    }
  }
}

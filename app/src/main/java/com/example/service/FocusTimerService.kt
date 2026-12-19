package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.compose.runtime.Immutable
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.data.dao.MasteryNodeDao
import com.example.data.database.AppDatabase
import com.example.data.repository.TaskRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@Immutable
data class FocusServiceState(
  val isRunning: Boolean = false,
  val isPaused: Boolean = false,
  val taskId: Long = 0L,
  val taskTitle: String = "",
  val remainingSeconds: Int = 0,
  val totalSeconds: Int = 0,
  val chapterId: Long = 0L,
  val chapterTitle: String = "",
  val subjectName: String = "",
  val checkpointIndex: Int = -1,
  val checkpointLabel: String = "",
  val accentColorHex: Long = 0xFF38BDF8L
)

/**
 * Foreground Focus Service delivering a rich Android Timer notification
 * for both Daily Tasks and JEE Chapter Study Checkpoints (Pomodoro sessions).
 */
class FocusTimerService : Service() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
  private var timerJob: Job? = null
  private lateinit var notificationManager: NotificationManager
  private lateinit var repository: TaskRepository
  private lateinit var masteryNodeDao: MasteryNodeDao

  companion object {
    const val CHANNEL_ID = "aura_focus_timer_channel"
    const val ALERT_CHANNEL_ID = "aura_focus_complete_channel"
    const val NOTIFICATION_ID = 1001
    const val COMPLETION_NOTIFICATION_ID = 1002

    const val ACTION_START = "com.example.service.ACTION_START"
    const val ACTION_PAUSE = "com.example.service.ACTION_PAUSE"
    const val ACTION_RESUME = "com.example.service.ACTION_RESUME"
    const val ACTION_STOP = "com.example.service.ACTION_STOP"
    const val ACTION_COMPLETE = "com.example.service.ACTION_COMPLETE"
    const val ACTION_ADJUST_TIME = "com.example.service.ACTION_ADJUST_TIME"

    const val EXTRA_TASK_ID = "extra_task_id"
    const val EXTRA_TASK_TITLE = "extra_task_title"
    const val EXTRA_REMAINING_SECS = "extra_remaining_secs"
    const val EXTRA_TOTAL_SECS = "extra_total_secs"
    const val EXTRA_DELTA_MINUTES = "extra_delta_minutes"

    const val EXTRA_CHAPTER_ID = "extra_chapter_id"
    const val EXTRA_CHAPTER_TITLE = "extra_chapter_title"
    const val EXTRA_SUBJECT_NAME = "extra_subject_name"
    const val EXTRA_CHECKPOINT_INDEX = "extra_checkpoint_index"
    const val EXTRA_CHECKPOINT_LABEL = "extra_checkpoint_label"
    const val EXTRA_ACCENT_COLOR = "extra_accent_color"

    private val _serviceState = MutableStateFlow(FocusServiceState())
    val serviceState: StateFlow<FocusServiceState> = _serviceState.asStateFlow()

    fun startTimer(
      context: Context,
      taskId: Long,
      taskTitle: String,
      remainingSeconds: Int,
      totalSeconds: Int
    ) {
      val intent = Intent(context, FocusTimerService::class.java).apply {
        action = ACTION_START
        putExtra(EXTRA_TASK_ID, taskId)
        putExtra(EXTRA_TASK_TITLE, taskTitle)
        putExtra(EXTRA_REMAINING_SECS, remainingSeconds)
        putExtra(EXTRA_TOTAL_SECS, totalSeconds)
        putExtra(EXTRA_CHAPTER_ID, 0L)
        putExtra(EXTRA_CHECKPOINT_INDEX, -1)
        putExtra(EXTRA_ACCENT_COLOR, 0xFF38BDF8L)
      }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.startForegroundService(intent)
      } else {
        context.startService(intent)
      }
    }

    fun startChapterTimer(
      context: Context,
      chapterId: Long,
      chapterTitle: String,
      subjectName: String,
      checkpointIndex: Int,
      checkpointLabel: String,
      accentColorHex: Long,
      durationSeconds: Int
    ) {
      val formattedTaskTitle = "$chapterTitle • $checkpointLabel"
      val intent = Intent(context, FocusTimerService::class.java).apply {
        action = ACTION_START
        putExtra(EXTRA_TASK_ID, 0L)
        putExtra(EXTRA_TASK_TITLE, formattedTaskTitle)
        putExtra(EXTRA_REMAINING_SECS, durationSeconds)
        putExtra(EXTRA_TOTAL_SECS, durationSeconds)
        putExtra(EXTRA_CHAPTER_ID, chapterId)
        putExtra(EXTRA_CHAPTER_TITLE, chapterTitle)
        putExtra(EXTRA_SUBJECT_NAME, subjectName)
        putExtra(EXTRA_CHECKPOINT_INDEX, checkpointIndex)
        putExtra(EXTRA_CHECKPOINT_LABEL, checkpointLabel)
        putExtra(EXTRA_ACCENT_COLOR, accentColorHex)
      }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.startForegroundService(intent)
      } else {
        context.startService(intent)
      }
    }

    fun pauseTimer(context: Context) {
      val intent = Intent(context, FocusTimerService::class.java).apply {
        action = ACTION_PAUSE
      }
      context.startService(intent)
    }

    fun resumeTimer(context: Context) {
      val intent = Intent(context, FocusTimerService::class.java).apply {
        action = ACTION_RESUME
      }
      context.startService(intent)
    }

    fun stopTimer(context: Context) {
      val intent = Intent(context, FocusTimerService::class.java).apply {
        action = ACTION_STOP
      }
      context.startService(intent)
    }

    fun completeTask(context: Context) {
      val intent = Intent(context, FocusTimerService::class.java).apply {
        action = ACTION_COMPLETE
      }
      context.startService(intent)
    }

    fun adjustTime(context: Context, deltaMinutes: Int) {
      val intent = Intent(context, FocusTimerService::class.java).apply {
        action = ACTION_ADJUST_TIME
        putExtra(EXTRA_DELTA_MINUTES, deltaMinutes)
      }
      context.startService(intent)
    }
  }

  override fun onCreate() {
    super.onCreate()
    notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    createNotificationChannels()
    val db = AppDatabase.getDatabase(applicationContext)
    repository = TaskRepository(db.taskDao(), db.dailyNoteDao())
    masteryNodeDao = db.masteryNodeDao()
  }

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_START -> {
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, 0L)
        val title = intent.getStringExtra(EXTRA_TASK_TITLE) ?: "Focus Session"
        val remaining = intent.getIntExtra(EXTRA_REMAINING_SECS, 25 * 60)
        val total = intent.getIntExtra(EXTRA_TOTAL_SECS, 25 * 60)
        val chapterId = intent.getLongExtra(EXTRA_CHAPTER_ID, 0L)
        val chapterTitle = intent.getStringExtra(EXTRA_CHAPTER_TITLE) ?: ""
        val subjectName = intent.getStringExtra(EXTRA_SUBJECT_NAME) ?: ""
        val checkpointIndex = intent.getIntExtra(EXTRA_CHECKPOINT_INDEX, -1)
        val checkpointLabel = intent.getStringExtra(EXTRA_CHECKPOINT_LABEL) ?: ""
        val accentColorHex = intent.getLongExtra(EXTRA_ACCENT_COLOR, 0xFF38BDF8L)

        _serviceState.value = FocusServiceState(
          isRunning = true,
          isPaused = false,
          taskId = taskId,
          taskTitle = title,
          remainingSeconds = remaining,
          totalSeconds = total,
          chapterId = chapterId,
          chapterTitle = chapterTitle,
          subjectName = subjectName,
          checkpointIndex = checkpointIndex,
          checkpointLabel = checkpointLabel,
          accentColorHex = accentColorHex
        )

        val notification = buildTimerNotification(_serviceState.value, isRunning = true)
        startForeground(NOTIFICATION_ID, notification)
        startCountdown()
      }

      ACTION_PAUSE -> {
        pauseCountdown()
      }

      ACTION_RESUME -> {
        resumeCountdown()
      }

      ACTION_ADJUST_TIME -> {
        val deltaMins = intent.getIntExtra(EXTRA_DELTA_MINUTES, 0)
        adjustRemainingMinutes(deltaMins)
      }

      ACTION_COMPLETE -> {
        val current = _serviceState.value
        timerJob?.cancel()
        serviceScope.launch(Dispatchers.IO) {
          if (current.taskId > 0L) {
            repository.updateFocusTime(current.taskId, 0, current.totalSeconds)
          }
          if (current.chapterId > 0L && current.checkpointIndex in 0..3) {
            markChapterCheckpointComplete(current.chapterId, current.checkpointIndex)
          }
        }
        postSessionCompletedNotification(current)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        _serviceState.value = FocusServiceState()
      }

      ACTION_STOP -> {
        stopTimerInternal()
      }
    }

    return START_NOT_STICKY
  }

  private suspend fun markChapterCheckpointComplete(chapterId: Long, checkpointIndex: Int) {
    when (checkpointIndex) {
      0 -> masteryNodeDao.updateLecturesDone(chapterId, true)
      1 -> masteryNodeDao.updateNotesDone(chapterId, true)
      2 -> masteryNodeDao.updateLabDone(chapterId, true)
      3 -> masteryNodeDao.updateAdvancedDone(chapterId, true)
    }
    masteryNodeDao.touchRetentionTimestamp(chapterId, System.currentTimeMillis())
  }

  private fun adjustRemainingMinutes(deltaMins: Int) {
    val current = _serviceState.value
    val newRem = (current.remainingSeconds + deltaMins * 60).coerceAtLeast(60)
    val newTot = (current.totalSeconds + deltaMins * 60).coerceAtLeast(newRem)

    _serviceState.value = current.copy(remainingSeconds = newRem, totalSeconds = newTot)
    persistTimeToDb(current.taskId, newRem, newTot)
    updateNotification()
  }

  private fun startCountdown() {
    timerJob?.cancel()
    timerJob = serviceScope.launch {
      var tick = 0
      while (_serviceState.value.remainingSeconds > 0 && _serviceState.value.isRunning && !_serviceState.value.isPaused) {
        delay(1000L)
        val current = _serviceState.value
        if (current.isRunning && !current.isPaused && current.remainingSeconds > 0) {
          val next = current.remainingSeconds - 1
          _serviceState.value = current.copy(remainingSeconds = next)
          tick++

          // Update live countdown timer notification
          updateNotification()

          // Persist to Room every 3 seconds
          if (tick % 3 == 0) {
            persistTimeToDb(current.taskId, next, current.totalSeconds)
          }
        }
      }

      val finalState = _serviceState.value
      if (finalState.remainingSeconds <= 0 && (finalState.taskId > 0L || finalState.chapterId > 0L)) {
        _serviceState.value = finalState.copy(isRunning = false, isPaused = false)
        persistTimeToDb(finalState.taskId, 0, finalState.totalSeconds)
        if (finalState.chapterId > 0L && finalState.checkpointIndex in 0..3) {
          serviceScope.launch(Dispatchers.IO) {
            markChapterCheckpointComplete(finalState.chapterId, finalState.checkpointIndex)
          }
        }
        postSessionCompletedNotification(finalState)
        updateNotification()
      }
    }
  }

  private fun pauseCountdown() {
    timerJob?.cancel()
    val current = _serviceState.value
    _serviceState.value = current.copy(isPaused = true)
    persistTimeToDb(current.taskId, current.remainingSeconds, current.totalSeconds)
    updateNotification()
  }

  private fun resumeCountdown() {
    val current = _serviceState.value
    if (current.remainingSeconds > 0) {
      _serviceState.value = current.copy(isPaused = false, isRunning = true)
      startCountdown()
    }
  }

  private fun stopTimerInternal() {
    val current = _serviceState.value
    persistTimeToDb(current.taskId, current.remainingSeconds, current.totalSeconds)
    timerJob?.cancel()
    stopForeground(STOP_FOREGROUND_REMOVE)
    stopSelf()
    _serviceState.value = FocusServiceState()
  }

  private fun persistTimeToDb(taskId: Long, remaining: Int, total: Int) {
    if (taskId <= 0) return
    serviceScope.launch(Dispatchers.IO) {
      repository.updateFocusTime(taskId, remaining, total)
    }
  }

  private fun updateNotification() {
    val state = _serviceState.value
    val notification = buildTimerNotification(
      state = state,
      isRunning = state.isRunning && !state.isPaused
    )
    notificationManager.notify(NOTIFICATION_ID, notification)
  }

  /**
   * Builds a rich, structured Android Live Timer Notification with subject badge,
   * determinate progress bar, checkpoint metadata, and quick action buttons.
   */
  private fun buildTimerNotification(
    state: FocusServiceState,
    isRunning: Boolean
  ): Notification {
    val remainingSecs = state.remainingSeconds
    val totalSecs = state.totalSeconds.coerceAtLeast(1)
    val minutes = remainingSecs / 60
    val seconds = remainingSecs % 60
    val formattedTime = String.format("%02d:%02d", minutes, seconds)
    val targetMins = (totalSecs / 60).coerceAtLeast(1)
    val elapsedSeconds = (totalSecs - remainingSecs).coerceIn(0, totalSecs)
    val progressPercent = ((elapsedSeconds.toFloat() / totalSecs.toFloat()) * 100).toInt().coerceIn(0, 100)

    val isChapterSession = state.chapterId > 0L
    val openIntent = Intent(this, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      putExtra("OPEN_FOCUS_SESSION", true)
    }
    val contentPendingIntent = PendingIntent.getActivity(
      this,
      0,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    // Action 1: Pause / Resume toggle
    val toggleIntent = Intent(this, FocusTimerService::class.java).apply {
      action = if (isRunning) ACTION_PAUSE else ACTION_RESUME
    }
    val togglePendingIntent = PendingIntent.getService(
      this,
      11,
      toggleIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    // Action 2: Add +5m
    val addTimeIntent = Intent(this, FocusTimerService::class.java).apply {
      action = ACTION_ADJUST_TIME
      putExtra(EXTRA_DELTA_MINUTES, 5)
    }
    val addTimePendingIntent = PendingIntent.getService(
      this,
      12,
      addTimeIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    // Action 3: Complete Checkpoint / Task
    val completeIntent = Intent(this, FocusTimerService::class.java).apply {
      action = ACTION_COMPLETE
    }
    val completePendingIntent = PendingIntent.getService(
      this,
      13,
      completeIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    // Action 4: Stop timer
    val stopIntent = Intent(this, FocusTimerService::class.java).apply {
      action = ACTION_STOP
    }
    val stopPendingIntent = PendingIntent.getService(
      this,
      14,
      stopIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val statusBadge = if (isRunning) "LIVE FOCUS" else "PAUSED"
    val subTextLabel = if (isChapterSession && state.subjectName.isNotBlank()) {
      "${state.subjectName.uppercase()} • $progressPercent% DONE"
    } else {
      "POMODORO • $progressPercent% DONE"
    }

    val displayTitle = if (isChapterSession && state.chapterTitle.isNotBlank()) {
      state.chapterTitle
    } else if (state.taskTitle.isNotBlank()) {
      state.taskTitle
    } else {
      "Focus Session"
    }

    val compactContent = if (isChapterSession && state.checkpointLabel.isNotBlank()) {
      "⏱ $formattedTime left • ${state.checkpointLabel}"
    } else {
      "⏱ $formattedTime remaining • $statusBadge"
    }

    val expandedLines = buildString {
      if (isChapterSession && state.checkpointLabel.isNotBlank()) {
        val cpNum = (state.checkpointIndex + 1).coerceIn(1, 4)
        append("Checkpoint $cpNum/4: ${state.checkpointLabel}\n")
      }
      append("⏱ $formattedTime remaining of $targetMins min session ($progressPercent% complete)\n")
      append("Status: $statusBadge • Tap actions below to control session")
    }

    val completeButtonTitle = if (isChapterSession) "Done Checkpoint" else "Complete"
    val accentColorInt = state.accentColorHex.toInt()

    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setContentTitle(displayTitle)
      .setContentText(compactContent)
      .setSubText(subTextLabel)
      .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
      .setColor(accentColorInt)
      .setColorized(false)
      .setContentIntent(contentPendingIntent)
      .setOngoing(isRunning)
      .setOnlyAlertOnce(true)
      .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .setProgress(totalSecs, elapsedSeconds, false)
      .setStyle(
        NotificationCompat.BigTextStyle()
          .setBigContentTitle(
            if (isChapterSession && state.subjectName.isNotBlank()) {
              "[${state.subjectName.uppercase()}] $displayTitle"
            } else {
              displayTitle
            }
          )
          .bigText(expandedLines)
          .setSummaryText(subTextLabel)
      )
      .addAction(
        if (isRunning) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
        if (isRunning) "Pause" else "Resume",
        togglePendingIntent
      )
      .addAction(
        android.R.drawable.ic_input_add,
        "+5 min",
        addTimePendingIntent
      )
      .addAction(
        android.R.drawable.checkbox_on_background,
        completeButtonTitle,
        completePendingIntent
      )
      .addAction(
        android.R.drawable.ic_menu_close_clear_cancel,
        "Stop",
        stopPendingIntent
      )
      .build()
  }

  private fun postSessionCompletedNotification(state: FocusServiceState) {
    val isChapterSession = state.chapterId > 0L
    val openIntent = Intent(this, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val pendingIntent = PendingIntent.getActivity(
      this,
      20,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val title = if (isChapterSession) {
      "Checkpoint Completed • ${state.chapterTitle}"
    } else {
      "Focus Session Completed!"
    }

    val message = if (isChapterSession && state.checkpointLabel.isNotBlank()) {
      "\"${state.checkpointLabel}\" has been marked done in ${state.subjectName}. Great consistency on your JEE prep!"
    } else {
      "Completed ${(state.totalSeconds / 60).coerceAtLeast(1)} min focus session for \"${state.taskTitle}\"."
    }

    val notification = NotificationCompat.Builder(this, ALERT_CHANNEL_ID)
      .setSmallIcon(android.R.drawable.checkbox_on_background)
      .setColor(state.accentColorHex.toInt())
      .setSubText(if (isChapterSession) "${state.subjectName.uppercase()} MILESTONE" else "FOCUS COMPLETE")
      .setContentTitle(title)
      .setContentText(message)
      .setStyle(
        NotificationCompat.BigTextStyle()
          .setBigContentTitle(title)
          .bigText(message)
      )
      .setContentIntent(pendingIntent)
      .setAutoCancel(true)
      .setPriority(NotificationCompat.PRIORITY_DEFAULT)
      .build()

    notificationManager.notify(COMPLETION_NOTIFICATION_ID, notification)
  }

  private fun createNotificationChannels() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val liveChannel = NotificationChannel(
        CHANNEL_ID,
        "Live Focus & Pomodoro Timer",
        NotificationManager.IMPORTANCE_LOW
      ).apply {
        description = "Live progress bar and quick controls for active task and JEE chapter focus sessions"
        setShowBadge(true)
        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
      }

      val alertChannel = NotificationChannel(
        ALERT_CHANNEL_ID,
        "Study Checkpoint & Session Alerts",
        NotificationManager.IMPORTANCE_DEFAULT
      ).apply {
        description = "Completion alerts when a Pomodoro study checkpoint or focus session finishes"
        enableVibration(true)
        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
      }

      notificationManager.createNotificationChannel(liveChannel)
      notificationManager.createNotificationChannel(alertChannel)
    }
  }

  override fun onDestroy() {
    super.onDestroy()
    serviceScope.cancel()
  }
}

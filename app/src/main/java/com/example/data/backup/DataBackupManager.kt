package com.example.data.backup

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.example.data.database.AppDatabase
import com.example.data.model.DailyNote
import com.example.data.model.MasteryNode
import com.example.data.model.SkillTrack
import com.example.data.model.Task
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class BackupSummary(
  val tasksCount: Int,
  val chaptersWithProgressCount: Int,
  val totalQuestionsSolved: Int,
  val dailyNotesCount: Int,
  val timestamp: Long
)

object DataBackupManager {

  private const val LEGACY_AUTO_BACKUP_FILENAME = "aura_auto_backup.json"
  private const val AUTO_BACKUP_FILENAME = "todoery_auto_backup.json"
  private const val AUTO_BACKUP_PREV_FILENAME = "todoery_auto_backup.bak.json"
  private const val EXTERNAL_BACKUP_DIR = "backups"
  private const val LEGACY_PACKAGE_NAME = "com.aistudio.auratask.zkpqrv"
  private const val BACKUP_SCHEMA_VERSION = 3

  private val backupMutex = Mutex()
  @Volatile
  private var hasCompletedInitialRestoreCheck = false

  /**
   * Returns true if the older AuraTask package (com.aistudio.auratask.zkpqrv) is installed
   * alongside the current package on the device.
   */
  fun isLegacyPackageInstalled(context: Context): Boolean {
    if (context.packageName == LEGACY_PACKAGE_NAME) return false
    return try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.packageManager.getPackageInfo(
          LEGACY_PACKAGE_NAME,
          PackageManager.PackageInfoFlags.of(0)
        )
      } else {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(LEGACY_PACKAGE_NAME, 0)
      }
      true
    } catch (_: Exception) {
      false
    }
  }

  /**
   * Returns the USB-visible app external backup file path (no storage permission required):
   * Internal Storage/Android/data/<packageName>/files/backups/todoery_auto_backup.json
   */
  fun getExternalBackupFile(context: Context): File? {
    val dir = context.getExternalFilesDir(EXTERNAL_BACKUP_DIR) ?: return null
    if (!dir.exists()) {
      dir.mkdirs()
    }
    return File(dir, AUTO_BACKUP_FILENAME)
  }

  /**
   * Serializes the entire user database (Tasks, DailyNotes, and JEE Chapters / MasteryNodes)
   * into a portable JSON string compatible with all past and future app versions.
   */
  suspend fun createBackupJson(
    database: AppDatabase,
    appId: String = "aura.com"
  ): String = withContext(Dispatchers.IO) {
    val tasks = database.taskDao().getAllTasksList()
    val notes = database.dailyNoteDao().getAllNotesList()
    val chapters = database.masteryNodeDao().getAllNodesList()

    val root = JSONObject()
    root.put("backupSchemaVersion", BACKUP_SCHEMA_VERSION)
    root.put("exportedAt", System.currentTimeMillis())
    root.put("appId", appId)

    val tasksArray = JSONArray()
    for (task in tasks) {
      val obj = JSONObject()
      obj.put("id", task.id)
      obj.put("title", task.title)
      obj.put("description", task.description)
      obj.put("isCompleted", task.isCompleted)
      obj.put("createdAt", task.createdAt)
      obj.put("targetDate", task.targetDate)
      obj.put("category", task.category)
      obj.put("priority", task.priority)
      if (task.estimatedMinutes != null) obj.put("estimatedMinutes", task.estimatedMinutes)
      obj.put("isStarred", task.isStarred)
      if (task.completedAt != null) obj.put("completedAt", task.completedAt)
      obj.put("subtasksRaw", task.subtasksRaw)
      obj.put("focusTotalSeconds", task.focusTotalSeconds)
      obj.put("focusRemainingSeconds", task.focusRemainingSeconds)
      obj.put("extractedQuestions", task.extractedQuestions)
      obj.put("extractedNotes", task.extractedNotes)
      if (task.attributedChapterId != null) obj.put("attributedChapterId", task.attributedChapterId)
      tasksArray.put(obj)
    }
    root.put("tasks", tasksArray)

    val notesArray = JSONArray()
    for (note in notes) {
      val obj = JSONObject()
      obj.put("date", note.date)
      obj.put("note", note.note)
      obj.put("updatedAt", note.updatedAt)
      notesArray.put(obj)
    }
    root.put("dailyNotes", notesArray)

    val chaptersArray = JSONArray()
    for (ch in chapters) {
      val obj = JSONObject()
      obj.put("id", ch.id)
      obj.put("subject", ch.track.name)
      obj.put("title", ch.title)
      obj.put("gradeLevel", ch.categoryLevel)
      obj.put("displayOrder", ch.displayOrder)
      obj.put("lecturesDone", ch.lecturesDone)
      obj.put("notesDone", ch.notesDone)
      obj.put("dppDone", ch.labDone)
      obj.put("extraQuestionsDone", ch.advancedDone)
      obj.put("notesText", ch.notesText)
      obj.put("isPriority", ch.isPriority)
      obj.put("questionsSolved", ch.easyCount)
      obj.put("mediumCount", ch.mediumCount)
      obj.put("hardCount", ch.hardCount)
      obj.put("isOngoing", ch.isOngoing)
      obj.put("lastPracticedTimestamp", ch.lastPracticedTimestamp)
      obj.put("bugTle", ch.bugTle)
      obj.put("bugEdgeCase", ch.bugEdgeCase)
      obj.put("bugPointer", ch.bugPointer)
      obj.put("bugLogic", ch.bugLogic)
      chaptersArray.put(obj)
    }
    root.put("jeeChapters", chaptersArray)

    root.toString(2)
  }

  /**
   * Non-destructively merges a backup JSON string into the current Room database.
   * Existing progress is preserved and combined with imported data so nothing is lost.
   */
  suspend fun restoreFromBackupJson(
    database: AppDatabase,
    jsonString: String
  ): BackupSummary = withContext(Dispatchers.IO) {
    val root = JSONObject(jsonString)
    val taskDao = database.taskDao()
    val noteDao = database.dailyNoteDao()
    val chapterDao = database.masteryNodeDao()

    var restoredTasksCount = 0
    var restoredNotesCount = 0
    var restoredChaptersWithProgress = 0
    var totalQuestionsRestored = 0

    // 1. Restore / Merge Tasks
    val existingTasks = taskDao.getAllTasksList()
    val existingTaskSignatures = existingTasks.associateBy {
      "${it.title.trim().lowercase()}|${it.targetDate}"
    }

    val tasksArray = root.optJSONArray("tasks")
    if (tasksArray != null) {
      for (i in 0 until tasksArray.length()) {
        val obj = tasksArray.optJSONObject(i) ?: continue
        val title = obj.optString("title", "").trim()
        if (title.isEmpty()) continue
        val targetDate = obj.optString("targetDate", "2025-01-01")
        val sig = "${title.lowercase()}|$targetDate"
        val existing = existingTaskSignatures[sig]

        val importedFocusTotal = obj.optInt("focusTotalSeconds", existing?.focusTotalSeconds ?: 1500)
        val importedFocusRem = obj.optInt("focusRemainingSeconds", existing?.focusRemainingSeconds ?: 1500)
        val resolvedFocusTotal = maxOf(importedFocusTotal, existing?.focusTotalSeconds ?: 0).coerceAtLeast(60)
        val resolvedFocusRem = if (existing != null) {
          minOf(importedFocusRem, existing.focusRemainingSeconds).coerceIn(0, resolvedFocusTotal)
        } else {
          importedFocusRem.coerceIn(0, resolvedFocusTotal)
        }

        val importedTask = Task(
          id = existing?.id ?: 0L,
          title = title,
          description = obj.optString("description", existing?.description ?: ""),
          isCompleted = obj.optBoolean("isCompleted", false) || (existing?.isCompleted == true),
          createdAt = obj.optLong("createdAt", existing?.createdAt ?: System.currentTimeMillis()),
          targetDate = targetDate,
          category = obj.optString("category", existing?.category ?: "GENERAL"),
          priority = obj.optString("priority", existing?.priority ?: "MEDIUM"),
          estimatedMinutes = if (obj.has("estimatedMinutes") && !obj.isNull("estimatedMinutes")) {
            obj.optInt("estimatedMinutes")
          } else existing?.estimatedMinutes,
          isStarred = obj.optBoolean("isStarred", false) || (existing?.isStarred == true),
          completedAt = if (obj.has("completedAt") && !obj.isNull("completedAt")) {
            obj.optLong("completedAt")
          } else existing?.completedAt,
          subtasksRaw = obj.optString("subtasksRaw", existing?.subtasksRaw ?: ""),
          focusTotalSeconds = resolvedFocusTotal,
          focusRemainingSeconds = resolvedFocusRem,
          extractedQuestions = maxOf(obj.optInt("extractedQuestions", 0), existing?.extractedQuestions ?: 0),
          extractedNotes = obj.optBoolean("extractedNotes", false) || (existing?.extractedNotes == true),
          attributedChapterId = if (obj.has("attributedChapterId") && !obj.isNull("attributedChapterId")) {
            obj.optLong("attributedChapterId")
          } else existing?.attributedChapterId
        )
        taskDao.insertTask(importedTask)
        restoredTasksCount++
      }
    }

    // 2. Restore / Merge Daily Notes
    val notesArray = root.optJSONArray("dailyNotes")
    if (notesArray != null) {
      for (i in 0 until notesArray.length()) {
        val obj = notesArray.optJSONObject(i) ?: continue
        val date = obj.optString("date", "").trim()
        val noteText = obj.optString("note", "").trim()
        if (date.isEmpty() || noteText.isEmpty()) continue
        val existingNote = noteDao.getNoteForDateSync(date)
        val mergedText = when {
          existingNote == null || existingNote.note.isBlank() -> noteText
          existingNote.note.contains(noteText) -> existingNote.note
          noteText.contains(existingNote.note) -> noteText
          else -> "${existingNote.note}\n\n$noteText"
        }
        noteDao.saveNote(
          DailyNote(
            date = date,
            note = mergedText,
            updatedAt = maxOf(obj.optLong("updatedAt", 0L), existingNote?.updatedAt ?: 0L)
          )
        )
        restoredNotesCount++
      }
    }

    // 3. Restore / Merge JEE Chapters (MasteryNode)
    val existingChapters = chapterDao.getAllNodesList()
    val existingByTitle = existingChapters.associateBy { it.title.trim().lowercase() }

    val chaptersArray = root.optJSONArray("jeeChapters")
    if (chaptersArray != null) {
      for (i in 0 until chaptersArray.length()) {
        val obj = chaptersArray.optJSONObject(i) ?: continue
        val title = obj.optString("title", "").trim()
        if (title.isEmpty()) continue

        val track = SkillTrack.fromLegacy(obj.optString("subject", "PHYSICS"))
        val existing = existingByTitle[title.lowercase()]

        val lecturesDone = obj.optBoolean("lecturesDone", false) || (existing?.lecturesDone == true)
        val notesDone = obj.optBoolean("notesDone", false) || (existing?.notesDone == true)
        val dppDone = obj.optBoolean("dppDone", false) || (existing?.labDone == true)
        val extraDone = obj.optBoolean("extraQuestionsDone", false) || (existing?.advancedDone == true)

        val easyCount = maxOf(obj.optInt("questionsSolved", 0), existing?.easyCount ?: 0)
        val mediumCount = maxOf(obj.optInt("mediumCount", 0), existing?.mediumCount ?: 0)
        val hardCount = maxOf(obj.optInt("hardCount", 0), existing?.hardCount ?: 0)

        val importedNotes = obj.optString("notesText", "")
        val existingNotes = existing?.notesText ?: ""
        val resolvedNotes = when {
          importedNotes.length > existingNotes.length -> importedNotes
          existingNotes.isNotBlank() -> existingNotes
          else -> importedNotes
        }

        val mergedNode = MasteryNode(
          id = existing?.id ?: 0L,
          track = existing?.track ?: track,
          title = existing?.title ?: title,
          categoryLevel = existing?.categoryLevel ?: obj.optInt("gradeLevel", 11),
          displayOrder = existing?.displayOrder ?: obj.optInt("displayOrder", i),
          lecturesDone = lecturesDone,
          notesDone = notesDone,
          labDone = dppDone,
          advancedDone = extraDone,
          notesText = resolvedNotes,
          isPriority = obj.optBoolean("isPriority", existing?.isPriority ?: false),
          easyCount = easyCount,
          mediumCount = mediumCount,
          hardCount = hardCount,
          isOngoing = obj.optBoolean("isOngoing", false) || (existing?.isOngoing == true),
          lastPracticedTimestamp = maxOf(
            obj.optLong("lastPracticedTimestamp", System.currentTimeMillis()),
            existing?.lastPracticedTimestamp ?: 0L
          ),
          bugTle = maxOf(obj.optInt("bugTle", 0), existing?.bugTle ?: 0),
          bugEdgeCase = maxOf(obj.optInt("bugEdgeCase", 0), existing?.bugEdgeCase ?: 0),
          bugPointer = maxOf(obj.optInt("bugPointer", 0), existing?.bugPointer ?: 0),
          bugLogic = maxOf(obj.optInt("bugLogic", 0), existing?.bugLogic ?: 0)
        )

        chapterDao.insertNode(mergedNode)
        if (lecturesDone || notesDone || dppDone || extraDone || (easyCount + mediumCount + hardCount) > 0) {
          restoredChaptersWithProgress++
        }
        totalQuestionsRestored += (easyCount + mediumCount + hardCount)
      }
    }

    BackupSummary(
      tasksCount = restoredTasksCount,
      chaptersWithProgressCount = restoredChaptersWithProgress,
      totalQuestionsSolved = totalQuestionsRestored,
      dailyNotesCount = restoredNotesCount,
      timestamp = root.optLong("exportedAt", System.currentTimeMillis())
    )
  }

  private fun writeFileAtomically(target: File, content: String, previousBackup: File? = null) {
    target.parentFile?.mkdirs()
    if (previousBackup != null && target.exists() && target.length() > 16L) {
      try {
        target.copyTo(previousBackup, overwrite = true)
      } catch (_: Exception) {
      }
    }
    val tmp = File(target.parentFile, "${target.name}.tmp")
    tmp.writeText(content, Charsets.UTF_8)
    if (!tmp.renameTo(target)) {
      target.writeText(content, Charsets.UTF_8)
      tmp.delete()
    }
  }

  /**
   * Saves crash-safe atomic snapshots in both internal storage (filesDir) and USB-visible
   * app external storage (Android/data/<package>/files/backups/) so data survives every
   * USB update and can also be copied across devices via USB cable.
   */
  suspend fun saveAutoSnapshot(context: Context, database: AppDatabase) = withContext(Dispatchers.IO) {
    if (!hasCompletedInitialRestoreCheck) return@withContext
    backupMutex.withLock {
      saveAutoSnapshotLocked(context, database)
    }
  }

  private suspend fun saveAutoSnapshotLocked(context: Context, database: AppDatabase) {
    try {
      val tasks = database.taskDao().getAllTasksList()
      val notes = database.dailyNoteDao().getAllNotesList()
      val chapters = database.masteryNodeDao().getAllNodesList()
      val hasAnyUserData = tasks.isNotEmpty() ||
        notes.any { it.note.isNotBlank() } ||
        chapters.any { it.completedMilestonesCount > 0 || it.questionsSolved > 0 || it.notesText.isNotBlank() }
      if (!hasAnyUserData) return

      // Flush SQLite WAL journal so the main database file is always cleanly checkpointed for USB updates
      try {
        database.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").use { }
      } catch (_: Exception) {
      }

      val json = createBackupJson(database, context.packageName)

      // 1. Primary internal snapshot (atomic write + rolling .bak copy)
      val primaryFile = File(context.filesDir, AUTO_BACKUP_FILENAME)
      val rollingBakFile = File(context.filesDir, AUTO_BACKUP_PREV_FILENAME)
      writeFileAtomically(primaryFile, json, rollingBakFile)

      // 2. Keep legacy filename synced for backward compatibility with older versions
      val legacyFile = File(context.filesDir, LEGACY_AUTO_BACKUP_FILENAME)
      writeFileAtomically(legacyFile, json)

      // 3. Mirror to USB-accessible app external storage (Android/data/<pkg>/files/backups/)
      getExternalBackupFile(context)?.let { extFile ->
        writeFileAtomically(extFile, json)
      }
    } catch (_: Exception) {
    }
  }

  /**
   * Serialized startup recovery: checks internal snapshots, legacy snapshot, and USB external
   * backup folder in priority order. If the Room database is empty after an app update or
   * reinstall, automatically merges and restores all previous user data.
   */
  suspend fun autoRestoreIfDatabaseReset(
    context: Context,
    database: AppDatabase
  ): Boolean = withContext(Dispatchers.IO) {
    backupMutex.withLock {
      try {
        val tasks = database.taskDao().getAllTasksList()
        val notes = database.dailyNoteDao().getAllNotesList()
        val chapters = database.masteryNodeDao().getAllNodesList()
        val hasAnyProgress = tasks.isNotEmpty() ||
          notes.any { it.note.isNotBlank() } ||
          chapters.any { it.completedMilestonesCount > 0 || it.questionsSolved > 0 || it.notesText.isNotBlank() }

        if (hasAnyProgress) {
          hasCompletedInitialRestoreCheck = true
          // Immediately refresh snapshots so existing pre-update data is protected
          saveAutoSnapshotLocked(context, database)
          return@withLock false
        }

        val candidateFiles = buildList {
          add(File(context.filesDir, AUTO_BACKUP_FILENAME))
          add(File(context.filesDir, LEGACY_AUTO_BACKUP_FILENAME))
          add(File(context.filesDir, AUTO_BACKUP_PREV_FILENAME))
          getExternalBackupFile(context)?.let { add(it) }
          context.getExternalFilesDir(EXTERNAL_BACKUP_DIR)?.let { dir ->
            add(File(dir, LEGACY_AUTO_BACKUP_FILENAME))
          }
        }.filter { it.exists() && it.length() > 16L }
          .sortedByDescending { it.lastModified() }

        for (file in candidateFiles) {
          try {
            val json = file.readText(Charsets.UTF_8)
            if (json.isNotBlank()) {
              val summary = restoreFromBackupJson(database, json)
              if (summary.tasksCount > 0 || summary.chaptersWithProgressCount > 0 || summary.dailyNotesCount > 0) {
                hasCompletedInitialRestoreCheck = true
                saveAutoSnapshotLocked(context, database)
                return@withLock true
              }
            }
          } catch (_: Exception) {
            // Try next candidate backup if a file was corrupted
          }
        }

        hasCompletedInitialRestoreCheck = true
        false
      } catch (_: Exception) {
        hasCompletedInitialRestoreCheck = true
        false
      }
    }
  }

  /**
   * Explicitly scans the USB external backup folder and internal snapshots and merges
   * any found backup data into the current database without overwriting newer progress.
   */
  suspend fun restoreFromUsbBackupFolder(
    context: Context,
    database: AppDatabase
  ): BackupSummary? = withContext(Dispatchers.IO) {
    backupMutex.withLock {
      val candidates = buildList {
        getExternalBackupFile(context)?.let { add(it) }
        context.getExternalFilesDir(EXTERNAL_BACKUP_DIR)?.let { dir ->
          dir.listFiles { f -> f.isFile && f.name.endsWith(".json", ignoreCase = true) }
            ?.forEach { add(it) }
        }
        add(File(context.filesDir, AUTO_BACKUP_FILENAME))
        add(File(context.filesDir, LEGACY_AUTO_BACKUP_FILENAME))
      }.distinctBy { it.absolutePath }
        .filter { it.exists() && it.length() > 16L }
        .sortedByDescending { it.lastModified() }

      for (file in candidates) {
        try {
          val json = file.readText(Charsets.UTF_8)
          if (json.isNotBlank()) {
            val summary = restoreFromBackupJson(database, json)
            hasCompletedInitialRestoreCheck = true
            saveAutoSnapshotLocked(context, database)
            return@withLock summary
          }
        } catch (_: Exception) {
        }
      }
      null
    }
  }

  suspend fun exportToUri(context: Context, database: AppDatabase, uri: Uri): BackupSummary = withContext(Dispatchers.IO) {
    val json = createBackupJson(database, context.packageName)
    val stream = context.contentResolver.openOutputStream(uri, "wt")
      ?: context.contentResolver.openOutputStream(uri)
      ?: throw IllegalStateException("Could not open file for writing")
    stream.use { out ->
      out.write(json.toByteArray(Charsets.UTF_8))
      out.flush()
    }
    hasCompletedInitialRestoreCheck = true
    saveAutoSnapshot(context, database)

    val tasks = database.taskDao().getAllTasksList()
    val notes = database.dailyNoteDao().getAllNotesList()
    val chapters = database.masteryNodeDao().getAllNodesList()
    BackupSummary(
      tasksCount = tasks.size,
      chaptersWithProgressCount = chapters.count { it.completedMilestonesCount > 0 || it.questionsSolved > 0 },
      totalQuestionsSolved = chapters.sumOf { it.questionsSolved },
      dailyNotesCount = notes.size,
      timestamp = System.currentTimeMillis()
    )
  }

  /**
   * 1-tap zero-permission export directly into the phone's Downloads folder (Android 10+)
   * or app external backups folder (Android 7-9), avoiding OEM file picker issues.
   */
  suspend fun exportToDownloads(
    context: Context,
    database: AppDatabase,
    fileName: String
  ): Pair<String, BackupSummary> = withContext(Dispatchers.IO) {
    val json = createBackupJson(database, context.packageName)
    val bytes = json.toByteArray(Charsets.UTF_8)

    val savedLocation: String = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val values = android.content.ContentValues().apply {
        put(android.provider.MediaStore.Downloads.DISPLAY_NAME, fileName)
        put(android.provider.MediaStore.Downloads.MIME_TYPE, "application/json")
        put(android.provider.MediaStore.Downloads.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS)
        put(android.provider.MediaStore.Downloads.IS_PENDING, 1)
      }
      val resolver = context.contentResolver
      val uri = resolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
        ?: throw IllegalStateException("Could not create file in Downloads")
      resolver.openOutputStream(uri)?.use { out ->
        out.write(bytes)
        out.flush()
      } ?: throw IllegalStateException("Could not write to Downloads")
      values.clear()
      values.put(android.provider.MediaStore.Downloads.IS_PENDING, 0)
      resolver.update(uri, values, null, null)
      "Downloads/$fileName"
    } else {
      val extDir = context.getExternalFilesDir(EXTERNAL_BACKUP_DIR) ?: context.filesDir
      if (!extDir.exists()) extDir.mkdirs()
      val target = File(extDir, fileName)
      writeFileAtomically(target, json)
      "Android/data/${context.packageName}/files/backups/$fileName"
    }

    hasCompletedInitialRestoreCheck = true
    saveAutoSnapshot(context, database)

    val tasks = database.taskDao().getAllTasksList()
    val notes = database.dailyNoteDao().getAllNotesList()
    val chapters = database.masteryNodeDao().getAllNodesList()
    val summary = BackupSummary(
      tasksCount = tasks.size,
      chaptersWithProgressCount = chapters.count { it.completedMilestonesCount > 0 || it.questionsSolved > 0 },
      totalQuestionsSolved = chapters.sumOf { it.questionsSolved },
      dailyNotesCount = notes.size,
      timestamp = System.currentTimeMillis()
    )
    savedLocation to summary
  }

  suspend fun createBackupTextForClipboard(context: Context, database: AppDatabase): String =
    createBackupJson(database, context.packageName)

  suspend fun importFromRawJson(
    context: Context,
    database: AppDatabase,
    rawJson: String
  ): BackupSummary = withContext(Dispatchers.IO) {
    val trimmed = rawJson.trim()
    if (!trimmed.startsWith("{")) {
      throw IllegalArgumentException("Clipboard does not contain a valid backup JSON")
    }
    val summary = restoreFromBackupJson(database, trimmed)
    hasCompletedInitialRestoreCheck = true
    saveAutoSnapshot(context, database)
    summary
  }

  suspend fun importFromUri(context: Context, database: AppDatabase, uri: Uri): BackupSummary = withContext(Dispatchers.IO) {
    val json = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
      it.readText()
    } ?: throw IllegalArgumentException("Could not read backup file")
    val summary = restoreFromBackupJson(database, json)
    hasCompletedInitialRestoreCheck = true
    saveAutoSnapshot(context, database)
    summary
  }
}

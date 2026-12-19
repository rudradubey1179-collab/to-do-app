package com.example.data.sync

import android.content.Context
import com.example.data.database.AppDatabase
import com.example.data.model.DailyNote
import com.example.data.model.MasteryNode
import com.example.data.model.SkillTrack
import com.example.data.model.Task
import com.example.service.FocusTimerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/**
 * Bridges Room entities and FocusTimerService with local Wi-Fi TCP packets.
 * Uses deterministic entity keys and Last-Write-Wins timestamps so edits and deletes
 * stay consistent across Android and Windows without cloud storage or duplication.
 */
object SyncDatabaseBridge {

  private const val MAX_TASKS = 5000
  private const val MAX_DELETED = 5000
  private const val MAX_NOTES = 2000
  private const val MAX_NODES = 1000
  private const val MAX_KEY_LEN = 360
  private const val MAX_TITLE_LEN = 300
  private const val MAX_DESC_LEN = 4000
  private const val MAX_CATEGORY_LEN = 40
  private const val MAX_NOTE_LEN = 12000
  private const val MAX_SUBTASKS_LEN = 8000
  private const val MAX_COUNT = 100_000
  private const val MAX_FOCUS_SECONDS = 86_400

  private val ISO_DATE_RE = Regex("^\\d{4}-\\d{2}-\\d{2}$")
  private val WHITESPACE_RE = Regex("\\s+")
  private val ALLOWED_PRIORITIES = setOf("LOW", "MEDIUM", "HIGH")

  private val mergeMutex = Mutex()
  private val deletedTaskTimestamps = ConcurrentHashMap<String, Long>()
  private val localTaskEditTimestamps = ConcurrentHashMap<String, Long>()
  private var lastBroadcastTimerAction: String = ""
  private var lastBroadcastRemaining: Int = -1

  fun normalizeText(raw: String, maxLen: Int = MAX_TITLE_LEN): String =
    raw.trim().replace(WHITESPACE_RE, " ").take(maxLen)

  fun taskSyncKey(title: String, targetDate: String): String =
    "${normalizeText(title, MAX_TITLE_LEN).lowercase()}|${targetDate.trim()}"

  fun nodeSyncKey(trackName: String, title: String): String =
    "${trackName.trim().uppercase()}|${normalizeText(title, MAX_TITLE_LEN).lowercase()}"

  private fun sanitizeDate(raw: String, fallback: String = "2026-01-01"): String {
    val trimmed = raw.trim()
    return if (ISO_DATE_RE.matches(trimmed)) trimmed else fallback
  }

  private fun normalizeIncomingDeletedKey(raw: String): String? {
    val sep = raw.lastIndexOf('|')
    if (sep <= 0 || sep >= raw.length - 1) return null
    val titlePart = normalizeText(raw.substring(0, sep), MAX_TITLE_LEN).lowercase()
    val datePart = raw.substring(sep + 1).trim()
    if (titlePart.isBlank() || !ISO_DATE_RE.matches(datePart)) return null
    return "$titlePart|$datePart".takeIf { it.length <= MAX_KEY_LEN }
  }

  private fun pruneTimestampMap(map: ConcurrentHashMap<String, Long>, maxEntries: Int) {
    if (map.size <= maxEntries) return
    val overflow = map.entries
      .sortedBy { it.value }
      .take(map.size - maxEntries)
    for (entry in overflow) {
      map.remove(entry.key)
    }
  }

  private fun effectiveTaskTimestamp(task: Task): Long {
    val key = taskSyncKey(task.title, task.targetDate)
    return maxOf(
      task.createdAt.coerceAtLeast(0L),
      (task.completedAt ?: 0L).coerceAtLeast(0L),
      localTaskEditTimestamps[key] ?: 0L
    )
  }

  private fun pickCanonicalTask(a: Task, b: Task): Task {
    val tsA = effectiveTaskTimestamp(a)
    val tsB = effectiveTaskTimestamp(b)
    if (tsB > tsA) return b
    if (tsA > tsB) return a
    // On exact timestamp tie, prefer completed, then starred, then richer metadata, then lower id.
    val scoreA = (if (a.isCompleted) 4 else 0) +
      (if (a.isStarred) 2 else 0) +
      (if (a.description.isNotBlank()) 1 else 0) +
      (if (a.subtasksRaw.isNotBlank()) 1 else 0)
    val scoreB = (if (b.isCompleted) 4 else 0) +
      (if (b.isStarred) 2 else 0) +
      (if (b.description.isNotBlank()) 1 else 0) +
      (if (b.subtasksRaw.isNotBlank()) 1 else 0)
    if (scoreB > scoreA) return b
    if (scoreA > scoreB) return a
    return if (a.id <= b.id) a else b
  }

  private fun nodeProgressScore(n: MasteryNode): Int =
    (if (n.lecturesDone) 1 else 0) +
      (if (n.notesDone) 1 else 0) +
      (if (n.labDone) 1 else 0) +
      (if (n.advancedDone) 1 else 0) +
      n.easyCount + n.mediumCount + n.hardCount +
      n.bugTle + n.bugEdgeCase + n.bugPointer + n.bugLogic +
      (if (n.notesText.isNotBlank()) 2 else 0)

  private fun pickCanonicalNode(a: MasteryNode, b: MasteryNode): MasteryNode {
    if (b.lastPracticedTimestamp > a.lastPracticedTimestamp) return b
    if (a.lastPracticedTimestamp > b.lastPracticedTimestamp) return a
    val sA = nodeProgressScore(a)
    val sB = nodeProgressScore(b)
    if (sB > sA) return b
    if (sA > sB) return a
    return if (a.id <= b.id) a else b
  }

  private fun tasksContentEqual(a: Task, b: Task): Boolean =
    a.title == b.title &&
      a.description == b.description &&
      a.isCompleted == b.isCompleted &&
      a.targetDate == b.targetDate &&
      a.category == b.category &&
      a.priority == b.priority &&
      a.estimatedMinutes == b.estimatedMinutes &&
      a.isStarred == b.isStarred &&
      a.completedAt == b.completedAt &&
      a.subtasksRaw == b.subtasksRaw &&
      a.focusTotalSeconds == b.focusTotalSeconds &&
      a.focusRemainingSeconds == b.focusRemainingSeconds

  fun touchTask(title: String, targetDate: String) {
    val cleanTitle = normalizeText(title, MAX_TITLE_LEN)
    if (cleanTitle.isBlank()) return
    val key = taskSyncKey(cleanTitle, sanitizeDate(targetDate))
    localTaskEditTimestamps[key] = System.currentTimeMillis()
    pruneTimestampMap(localTaskEditTimestamps, MAX_TASKS)
  }

  fun recordDeletedTask(title: String, targetDate: String) {
    val cleanTitle = normalizeText(title, MAX_TITLE_LEN)
    if (cleanTitle.isBlank()) return
    val key = taskSyncKey(cleanTitle, sanitizeDate(targetDate))
    deletedTaskTimestamps[key] = System.currentTimeMillis()
    localTaskEditTimestamps.remove(key)
    pruneTimestampMap(deletedTaskTimestamps, MAX_DELETED)
  }

  fun attachTimerObserver(
    context: Context,
    engine: AuraSyncEngine,
    scope: CoroutineScope
  ) {
    scope.launch {
      FocusTimerService.serviceState
        .collect { s ->
          val action = when {
            s.isRunning && !s.isPaused -> RemoteTimerCommand.Action.STATE_UPDATE
            s.isPaused -> RemoteTimerCommand.Action.PAUSE
            else -> RemoteTimerCommand.Action.STOP
          }
          val sig = "${action.name}:${s.taskId}:${s.isRunning}:${s.isPaused}"
          val secondsDiff = kotlin.math.abs(s.remainingSeconds - lastBroadcastRemaining)
          if (sig != lastBroadcastTimerAction || secondsDiff >= 3) {
            lastBroadcastTimerAction = sig
            lastBroadcastRemaining = s.remainingSeconds
            if (engine.connectionState.value is SyncConnectionState.Connected && s.totalSeconds > 0) {
              engine.dispatchTimerCommand(
                RemoteTimerCommand(
                  action = action,
                  taskId = s.taskId,
                  taskTitle = s.taskTitle,
                  remainingSeconds = s.remainingSeconds,
                  totalSeconds = s.totalSeconds
                )
              )
            }
          }
        }
    }
  }

  fun applyRemoteTimerCommand(context: Context, cmd: RemoteTimerCommand) {
    when (cmd.action) {
      RemoteTimerCommand.Action.START, RemoteTimerCommand.Action.RESUME -> {
        val total = cmd.totalSeconds.coerceIn(60, MAX_FOCUS_SECONDS)
        val rem = cmd.remainingSeconds.coerceIn(1, total)
        FocusTimerService.startTimer(
          context = context,
          taskId = cmd.taskId,
          taskTitle = normalizeText(cmd.taskTitle, MAX_TITLE_LEN).ifBlank { "Focus Session" },
          remainingSeconds = rem,
          totalSeconds = total
        )
      }
      RemoteTimerCommand.Action.PAUSE -> FocusTimerService.pauseTimer(context)
      RemoteTimerCommand.Action.STOP -> FocusTimerService.stopTimer(context)
      RemoteTimerCommand.Action.COMPLETE -> FocusTimerService.completeTask(context)
      RemoteTimerCommand.Action.ADJUST_MINUTES -> {
        val deltaMins = (cmd.remainingSeconds / 60).coerceIn(-120, 120)
        if (deltaMins != 0) FocusTimerService.adjustTime(context, deltaMins)
      }
      else -> Unit
    }
  }

  suspend fun buildSnapshotPacket(
    database: AppDatabase,
    profile: LocalProfile,
    requestReply: Boolean = true,
    isInitialSync: Boolean = false
  ): String = withContext(Dispatchers.IO) {
    val rawTasks = database.taskDao().getAllTasksList()
    val rawNotes = database.dailyNoteDao().getAllNotesList()
    val rawNodes = database.masteryNodeDao().getAllNodesList()

    // Deduplicate outgoing snapshots so duplicates are never transmitted across devices
    val dedupedTasks = LinkedHashMap<String, Task>()
    for (t in rawTasks) {
      val cleanTitle = normalizeText(t.title, MAX_TITLE_LEN)
      if (cleanTitle.isBlank()) continue
      val key = taskSyncKey(cleanTitle, sanitizeDate(t.targetDate))
      val prev = dedupedTasks[key]
      dedupedTasks[key] = if (prev == null) t else pickCanonicalTask(prev, t)
    }

    val dedupedNotes = LinkedHashMap<String, DailyNote>()
    for (n in rawNotes) {
      if (!ISO_DATE_RE.matches(n.date.trim())) continue
      val key = n.date.trim()
      val prev = dedupedNotes[key]
      if (prev == null || n.updatedAt >= prev.updatedAt) {
        dedupedNotes[key] = n
      }
    }

    val dedupedNodes = LinkedHashMap<String, MasteryNode>()
    for (ch in rawNodes) {
      val cleanTitle = normalizeText(ch.title, MAX_TITLE_LEN)
      if (cleanTitle.isBlank()) continue
      val key = nodeSyncKey(ch.track.name, cleanTitle)
      val prev = dedupedNodes[key]
      dedupedNodes[key] = if (prev == null) ch else pickCanonicalNode(prev, ch)
    }

    val root = JSONObject().apply {
      put("type", "SNAPSHOT")
      put("platform", "android")
      put("isInitialSync", isInitialSync)
      put("requestReply", requestReply)
      put("timestamp", System.currentTimeMillis())
      put(
        "profile",
        JSONObject().apply {
          put("displayName", profile.displayName.take(60))
          put("deviceId", profile.deviceId.take(64))
          put("deviceName", profile.deviceName.take(60))
        }
      )
    }

    val tasksArr = JSONArray()
    for ((key, t) in dedupedTasks) {
      val cleanTitle = normalizeText(t.title, MAX_TITLE_LEN)
      val cleanDate = sanitizeDate(t.targetDate)
      val effectiveUpdated = effectiveTaskTimestamp(t)
      tasksArr.put(
        JSONObject().apply {
          put("id", t.id)
          put("syncKey", key)
          put("title", cleanTitle)
          put("description", t.description.take(MAX_DESC_LEN))
          put("isCompleted", t.isCompleted)
          put("createdAt", t.createdAt.coerceAtLeast(0L))
          put("updatedAt", effectiveUpdated)
          put("targetDate", cleanDate)
          put("category", t.category.trim().take(MAX_CATEGORY_LEN).ifBlank { "GENERAL" })
          put("priority", t.priority.trim().uppercase().takeIf { it in ALLOWED_PRIORITIES } ?: "MEDIUM")
          if (t.estimatedMinutes != null) put("estimatedMinutes", t.estimatedMinutes.coerceIn(1, 1440))
          put("isStarred", t.isStarred)
          if (t.completedAt != null) put("completedAt", t.completedAt.coerceAtLeast(0L))
          put("subtasksRaw", t.subtasksRaw.take(MAX_SUBTASKS_LEN))
          put("focusTotalSeconds", t.focusTotalSeconds.coerceIn(60, MAX_FOCUS_SECONDS))
          put("focusRemainingSeconds", t.focusRemainingSeconds.coerceIn(0, t.focusTotalSeconds.coerceIn(60, MAX_FOCUS_SECONDS)))
          put("extractedQuestions", t.extractedQuestions.coerceIn(0, MAX_COUNT))
          put("extractedNotes", t.extractedNotes)
          if (t.attributedChapterId != null) put("attributedChapterId", t.attributedChapterId)
        }
      )
    }
    root.put("tasks", tasksArr)

    val deletedArr = JSONArray()
    for ((key, ts) in deletedTaskTimestamps) {
      if (key.length <= MAX_KEY_LEN && ts > 0L) {
        deletedArr.put(JSONObject().put("syncKey", key).put("deletedAt", ts))
      }
    }
    root.put("deletedTasks", deletedArr)

    val notesArr = JSONArray()
    for ((date, n) in dedupedNotes) {
      notesArr.put(
        JSONObject().apply {
          put("date", date)
          put("note", n.note.take(MAX_NOTE_LEN))
          put("updatedAt", n.updatedAt.coerceAtLeast(0L))
        }
      )
    }
    root.put("dailyNotes", notesArr)

    val nodesArr = JSONArray()
    for (ch in dedupedNodes.values) {
      val cleanTitle = normalizeText(ch.title, MAX_TITLE_LEN)
      nodesArr.put(
        JSONObject().apply {
          put("id", ch.id)
          put("subject", ch.track.name)
          put("title", cleanTitle)
          put("gradeLevel", ch.categoryLevel.coerceIn(0, 10))
          put("displayOrder", ch.displayOrder.coerceIn(0, 10000))
          put("lecturesDone", ch.lecturesDone)
          put("notesDone", ch.notesDone)
          put("dppDone", ch.labDone)
          put("extraQuestionsDone", ch.advancedDone)
          put("notesText", ch.notesText.take(MAX_NOTE_LEN))
          put("isPriority", ch.isPriority)
          put("questionsSolved", ch.easyCount.coerceIn(0, MAX_COUNT))
          put("mediumCount", ch.mediumCount.coerceIn(0, MAX_COUNT))
          put("hardCount", ch.hardCount.coerceIn(0, MAX_COUNT))
          put("isOngoing", ch.isOngoing)
          put("lastPracticedTimestamp", ch.lastPracticedTimestamp.coerceAtLeast(0L))
          put("bugTle", ch.bugTle.coerceIn(0, MAX_COUNT))
          put("bugEdgeCase", ch.bugEdgeCase.coerceIn(0, MAX_COUNT))
          put("bugPointer", ch.bugPointer.coerceIn(0, MAX_COUNT))
          put("bugLogic", ch.bugLogic.coerceIn(0, MAX_COUNT))
        }
      )
    }
    root.put("masteryNodes", nodesArr)

    root.toString()
  }

  suspend fun applyIncomingSnapshot(
    database: AppDatabase,
    root: JSONObject
  ): Boolean = mergeMutex.withLock {
    withContext(Dispatchers.IO) {
      val taskDao = database.taskDao()
      val noteDao = database.dailyNoteDao()
      val nodeDao = database.masteryNodeDao()
      var anyLocalGapToReply = false

      // 1. Track remote deletes (bounded and normalized)
      val deletedArr = root.optJSONArray("deletedTasks")
      if (deletedArr != null) {
        val count = deletedArr.length().coerceAtMost(MAX_DELETED)
        for (i in 0 until count) {
          val obj = deletedArr.optJSONObject(i) ?: continue
          val key = normalizeIncomingDeletedKey(obj.optString("syncKey", "")) ?: continue
          val delAt = obj.optLong("deletedAt", 0L).coerceAtLeast(0L)
          if (delAt > 0L) {
            val prev = deletedTaskTimestamps[key] ?: 0L
            if (delAt > prev) deletedTaskTimestamps[key] = delAt
          }
        }
        pruneTimestampMap(deletedTaskTimestamps, MAX_DELETED)
      }

      // 2. Deduplicate existing Room tasks in-place and apply remote deletions
      val allLocalTasks = taskDao.getAllTasksList()
      val groupedLocal = LinkedHashMap<String, MutableList<Task>>()
      for (local in allLocalTasks) {
        val key = taskSyncKey(local.title, sanitizeDate(local.targetDate))
        groupedLocal.getOrPut(key) { mutableListOf() }.add(local)
      }

      val existingByKey = LinkedHashMap<String, Task>()
      for ((key, group) in groupedLocal) {
        var winner = group.first()
        for (i in 1 until group.size) {
          winner = pickCanonicalTask(winner, group[i])
        }
        // Delete any duplicate Room rows sharing the same canonical key
        for (row in group) {
          if (row.id != winner.id) {
            taskDao.deleteTaskById(row.id)
          }
        }
        val delTs = deletedTaskTimestamps[key] ?: 0L
        val localTs = effectiveTaskTimestamp(winner)
        if (delTs > localTs + 1500L) {
          taskDao.deleteTaskById(winner.id)
        } else {
          existingByKey[key] = winner
        }
      }

      // 3. Deduplicate incoming tasks within the same packet BEFORE touching Room
      val tasksArr = root.optJSONArray("tasks")
      val incomingByKey = LinkedHashMap<String, Pair<JSONObject, Long>>()
      if (tasksArr != null) {
        val count = tasksArr.length().coerceAtMost(MAX_TASKS)
        for (i in 0 until count) {
          val obj = tasksArr.optJSONObject(i) ?: continue
          val title = normalizeText(obj.optString("title", ""), MAX_TITLE_LEN)
          if (title.isBlank()) continue
          val targetDate = sanitizeDate(obj.optString("targetDate", ""))
          val key = taskSyncKey(title, targetDate)
          val remoteUpdated = obj.optLong("updatedAt", obj.optLong("createdAt", 0L)).coerceAtLeast(0L)
          val prev = incomingByKey[key]
          if (prev == null || remoteUpdated > prev.second ||
            (remoteUpdated == prev.second && obj.optBoolean("isCompleted", false) && !prev.first.optBoolean("isCompleted", false))
          ) {
            incomingByKey[key] = obj to remoteUpdated
          }
        }
      }

      // 4. Merge deduplicated Tasks (Phone wins on ties and near-equal timestamps)
      for ((key, entry) in incomingByKey) {
        val (obj, remoteUpdated) = entry
        val title = normalizeText(obj.optString("title", ""), MAX_TITLE_LEN)
        val targetDate = sanitizeDate(obj.optString("targetDate", ""))
        val localDeletedAt = deletedTaskTimestamps[key] ?: 0L
        if (localDeletedAt >= remoteUpdated) {
          anyLocalGapToReply = true
          continue
        }

        val existing = existingByKey[key]
        val localUpdated = if (existing != null) effectiveTaskTimestamp(existing) else -1L

        if (existing == null || remoteUpdated > localUpdated + 1500L) {
          val focusTot = obj.optInt("focusTotalSeconds", existing?.focusTotalSeconds ?: 1500)
            .coerceIn(60, MAX_FOCUS_SECONDS)
          val focusRem = obj.optInt("focusRemainingSeconds", existing?.focusRemainingSeconds ?: focusTot)
            .coerceIn(0, focusTot)
          val estMins = if (obj.has("estimatedMinutes") && !obj.isNull("estimatedMinutes")) {
            obj.optInt("estimatedMinutes", 0).takeIf { it > 0 }?.coerceIn(1, 1440)
          } else {
            existing?.estimatedMinutes
          }
          val completed = obj.optBoolean("isCompleted", existing?.isCompleted ?: false)
          val completedAtVal = if (completed && obj.has("completedAt") && !obj.isNull("completedAt")) {
            obj.optLong("completedAt", 0L).takeIf { it > 0L }
          } else if (completed) {
            existing?.completedAt ?: remoteUpdated.takeIf { it > 0L }
          } else {
            null
          }
          val category = obj.optString("category", existing?.category ?: "GENERAL")
            .trim().take(MAX_CATEGORY_LEN).ifBlank { "GENERAL" }
          val priority = obj.optString("priority", existing?.priority ?: "MEDIUM")
            .trim().uppercase().takeIf { it in ALLOWED_PRIORITIES } ?: "MEDIUM"
          val merged = Task(
            id = existing?.id ?: 0L,
            title = title,
            description = obj.optString("description", existing?.description ?: "").take(MAX_DESC_LEN),
            isCompleted = completed,
            createdAt = obj.optLong("createdAt", existing?.createdAt ?: System.currentTimeMillis()).coerceAtLeast(0L),
            targetDate = targetDate,
            category = category,
            priority = priority,
            estimatedMinutes = estMins,
            isStarred = obj.optBoolean("isStarred", existing?.isStarred ?: false),
            completedAt = completedAtVal,
            subtasksRaw = obj.optString("subtasksRaw", existing?.subtasksRaw ?: "").take(MAX_SUBTASKS_LEN),
            focusTotalSeconds = focusTot,
            focusRemainingSeconds = focusRem,
            extractedQuestions = existing?.extractedQuestions ?: obj.optInt("extractedQuestions", 0).coerceIn(0, MAX_COUNT),
            extractedNotes = existing?.extractedNotes ?: obj.optBoolean("extractedNotes", false),
            attributedChapterId = existing?.attributedChapterId
          )
          if (existing == null) {
            val insertedId = taskDao.insertTask(merged)
            existingByKey[key] = merged.copy(id = insertedId)
            localTaskEditTimestamps[key] = remoteUpdated.coerceAtLeast(1L)
          } else if (!tasksContentEqual(existing, merged)) {
            taskDao.updateTask(merged)
            existingByKey[key] = merged
            localTaskEditTimestamps[key] = remoteUpdated.coerceAtLeast(1L)
          }
        } else if (localUpdated > remoteUpdated + 1500L) {
          anyLocalGapToReply = true
        }
      }
      if (existingByKey.keys.any { it !in incomingByKey.keys }) {
        anyLocalGapToReply = true
      }

      // 5. Merge Daily Notes (deduplicated per date, Phone wins on ties)
      val notesArr = root.optJSONArray("dailyNotes")
      if (notesArr != null) {
        val incomingNotes = LinkedHashMap<String, Pair<String, Long>>()
        val count = notesArr.length().coerceAtMost(MAX_NOTES)
        for (i in 0 until count) {
          val obj = notesArr.optJSONObject(i) ?: continue
          val date = obj.optString("date", "").trim()
          if (!ISO_DATE_RE.matches(date)) continue
          val noteText = obj.optString("note", "").take(MAX_NOTE_LEN)
          val remoteUpdated = obj.optLong("updatedAt", 0L).coerceAtLeast(0L)
          val prev = incomingNotes[date]
          if (prev == null || remoteUpdated > prev.second) {
            incomingNotes[date] = noteText to remoteUpdated
          }
        }
        for ((date, entry) in incomingNotes) {
          val (noteText, remoteUpdated) = entry
          val existing = noteDao.getNoteForDateSync(date)
          if (existing == null || remoteUpdated > existing.updatedAt + 1500L) {
            if (existing == null || existing.note != noteText || existing.updatedAt != remoteUpdated) {
              noteDao.saveNote(DailyNote(date = date, note = noteText, updatedAt = remoteUpdated))
            }
          } else if (existing.updatedAt > remoteUpdated + 1500L) {
            anyLocalGapToReply = true
          }
        }
      }

      // 6. Deduplicate existing Mastery Nodes and merge incoming nodes (Phone wins on ties)
      val nodesArr = root.optJSONArray("masteryNodes")
      if (nodesArr != null) {
        val allNodes = nodeDao.getAllNodesList()
        val groupedNodes = LinkedHashMap<String, MutableList<MasteryNode>>()
        for (node in allNodes) {
          val key = nodeSyncKey(node.track.name, node.title)
          groupedNodes.getOrPut(key) { mutableListOf() }.add(node)
        }
        val existingNodeMap = LinkedHashMap<String, MasteryNode>()
        for ((key, group) in groupedNodes) {
          var winner = group.first()
          for (i in 1 until group.size) {
            winner = pickCanonicalNode(winner, group[i])
          }
          for (row in group) {
            if (row.id != winner.id) {
              nodeDao.deleteNode(row)
            }
          }
          existingNodeMap[key] = winner
        }

        val incomingNodes = LinkedHashMap<String, Pair<JSONObject, Long>>()
        val count = nodesArr.length().coerceAtMost(MAX_NODES)
        for (i in 0 until count) {
          val obj = nodesArr.optJSONObject(i) ?: continue
          val title = normalizeText(obj.optString("title", ""), MAX_TITLE_LEN)
          if (title.isBlank()) continue
          val track = SkillTrack.fromLegacy(obj.optString("subject", "PHYSICS"))
          val key = nodeSyncKey(track.name, title)
          val remotePracticed = obj.optLong("lastPracticedTimestamp", 0L).coerceAtLeast(0L)
          val prev = incomingNodes[key]
          if (prev == null || remotePracticed > prev.second) {
            incomingNodes[key] = obj to remotePracticed
          }
        }

        var nextOrder = existingNodeMap.size
        for ((key, entry) in incomingNodes) {
          val (obj, remotePracticed) = entry
          val title = normalizeText(obj.optString("title", ""), MAX_TITLE_LEN)
          val track = SkillTrack.fromLegacy(obj.optString("subject", "PHYSICS"))
          val existing = existingNodeMap[key]

          if (existing == null) {
            val created = MasteryNode(
              track = track,
              title = title,
              categoryLevel = obj.optInt("gradeLevel", 1).coerceIn(0, 10),
              displayOrder = obj.optInt("displayOrder", nextOrder++).coerceIn(0, 10000),
              lecturesDone = obj.optBoolean("lecturesDone", false),
              notesDone = obj.optBoolean("notesDone", false),
              labDone = obj.optBoolean("dppDone", false),
              advancedDone = obj.optBoolean("extraQuestionsDone", false),
              notesText = obj.optString("notesText", "").take(MAX_NOTE_LEN),
              isPriority = obj.optBoolean("isPriority", false),
              easyCount = obj.optInt("questionsSolved", 0).coerceIn(0, MAX_COUNT),
              mediumCount = obj.optInt("mediumCount", 0).coerceIn(0, MAX_COUNT),
              hardCount = obj.optInt("hardCount", 0).coerceIn(0, MAX_COUNT),
              isOngoing = obj.optBoolean("isOngoing", false),
              lastPracticedTimestamp = if (remotePracticed > 0L) remotePracticed else System.currentTimeMillis(),
              bugTle = obj.optInt("bugTle", 0).coerceIn(0, MAX_COUNT),
              bugEdgeCase = obj.optInt("bugEdgeCase", 0).coerceIn(0, MAX_COUNT),
              bugPointer = obj.optInt("bugPointer", 0).coerceIn(0, MAX_COUNT),
              bugLogic = obj.optInt("bugLogic", 0).coerceIn(0, MAX_COUNT)
            )
            val newId = nodeDao.insertNode(created)
            existingNodeMap[key] = created.copy(id = newId)
            continue
          }

          val remoteWins = remotePracticed > existing.lastPracticedTimestamp + 1500L
          if (!remoteWins) {
            if (existing.lastPracticedTimestamp > remotePracticed + 1500L) {
              anyLocalGapToReply = true
            }
            continue
          }

          val updated = existing.copy(
            lecturesDone = obj.optBoolean("lecturesDone", existing.lecturesDone),
            notesDone = obj.optBoolean("notesDone", existing.notesDone),
            labDone = obj.optBoolean("dppDone", existing.labDone),
            advancedDone = obj.optBoolean("extraQuestionsDone", existing.advancedDone),
            notesText = if (obj.has("notesText")) obj.optString("notesText", existing.notesText).take(MAX_NOTE_LEN) else existing.notesText,
            isPriority = obj.optBoolean("isPriority", existing.isPriority),
            easyCount = obj.optInt("questionsSolved", existing.easyCount).coerceIn(0, MAX_COUNT),
            mediumCount = obj.optInt("mediumCount", existing.mediumCount).coerceIn(0, MAX_COUNT),
            hardCount = obj.optInt("hardCount", existing.hardCount).coerceIn(0, MAX_COUNT),
            isOngoing = obj.optBoolean("isOngoing", existing.isOngoing),
            lastPracticedTimestamp = maxOf(existing.lastPracticedTimestamp, remotePracticed),
            bugTle = obj.optInt("bugTle", existing.bugTle).coerceIn(0, MAX_COUNT),
            bugEdgeCase = obj.optInt("bugEdgeCase", existing.bugEdgeCase).coerceIn(0, MAX_COUNT),
            bugPointer = obj.optInt("bugPointer", existing.bugPointer).coerceIn(0, MAX_COUNT),
            bugLogic = obj.optInt("bugLogic", existing.bugLogic).coerceIn(0, MAX_COUNT)
          )
          if (updated != existing) {
            nodeDao.updateNode(updated)
            existingNodeMap[key] = updated
          }
        }
      }

      anyLocalGapToReply
    }
  }
}

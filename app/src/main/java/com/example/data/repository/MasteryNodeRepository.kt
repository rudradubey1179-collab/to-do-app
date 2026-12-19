package com.example.data.repository

import com.example.data.dao.MasteryNodeDao
import com.example.data.database.MasterySyllabusDefaults
import com.example.data.model.MasteryNode
import com.example.data.model.SkillTrack
import kotlinx.coroutines.flow.Flow

class MasteryNodeRepository(
  private val nodeDao: MasteryNodeDao
) {
  fun getAllNodes(): Flow<List<MasteryNode>> = nodeDao.getAllNodes()

  fun getNodesByTrack(track: SkillTrack): Flow<List<MasteryNode>> =
    nodeDao.getNodesByTrack(track)

  suspend fun getNodeById(id: Long): MasteryNode? = nodeDao.getNodeById(id)

  suspend fun initializeDefaultNodesIfEmpty() {
    val count = nodeDao.getNodeCount()
    if (count == 0) {
      val defaults = MasterySyllabusDefaults.getDefaultNodes()
      nodeDao.insertAll(defaults)
    } else {
      val all = nodeDao.getAllNodesList()
      val hasCodingTopics = all.any {
        val title = it.title.lowercase()
        title.contains("blind-75") || title.contains("leetcode") || title.contains("pytorch") ||
          title.contains("next.js") || title.contains("docker") || title.contains("concurrency, threads")
      }
      if (hasCodingTopics) {
        all.filter {
          val t = it.title.lowercase()
          t.contains("blind-75") || t.contains("leetcode") || t.contains("pytorch") ||
            t.contains("next.js") || t.contains("docker") || t.contains("concurrency, threads")
        }.forEach { nodeDao.deleteNode(it) }
      }

      val remainingNodes = nodeDao.getAllNodesList()
      if (remainingNodes.size < 20) {
        val existingTitles = remainingNodes.map { it.title.trim().lowercase() }.toSet()
        val missingDefaults = MasterySyllabusDefaults.getDefaultNodes().filter {
          it.title.trim().lowercase() !in existingTitles
        }
        if (missingDefaults.isNotEmpty()) {
          nodeDao.insertAll(missingDefaults)
        }
      }
    }
  }

  suspend fun toggleLectures(id: Long, current: Boolean) {
    nodeDao.updateLecturesDone(id, !current)
    nodeDao.touchRetentionTimestamp(id, System.currentTimeMillis())
  }

  suspend fun toggleNotes(id: Long, current: Boolean) {
    nodeDao.updateNotesDone(id, !current)
    nodeDao.touchRetentionTimestamp(id, System.currentTimeMillis())
  }

  suspend fun toggleLab(id: Long, current: Boolean) {
    nodeDao.updateLabDone(id, !current)
    nodeDao.touchRetentionTimestamp(id, System.currentTimeMillis())
  }

  suspend fun toggleAdvanced(id: Long, current: Boolean) {
    nodeDao.updateAdvancedDone(id, !current)
    nodeDao.touchRetentionTimestamp(id, System.currentTimeMillis())
  }

  suspend fun togglePriority(id: Long, current: Boolean) {
    nodeDao.updatePriority(id, !current)
    nodeDao.touchRetentionTimestamp(id, System.currentTimeMillis())
  }

  suspend fun updateNotes(id: Long, notes: String) {
    nodeDao.updateNotes(id, notes)
    nodeDao.touchRetentionTimestamp(id, System.currentTimeMillis())
  }

  suspend fun setAllMilestones(id: Long, allDone: Boolean) {
    nodeDao.updateAllMilestones(id, allDone)
    nodeDao.touchRetentionTimestamp(id, System.currentTimeMillis())
  }

  suspend fun resetAllProgress() {
    nodeDao.resetAllProgress()
  }

  suspend fun setOngoingNode(track: SkillTrack, id: Long) {
    nodeDao.clearOngoingForTrack(track)
    nodeDao.setOngoing(id)
    nodeDao.touchRetentionTimestamp(id, System.currentTimeMillis())
  }

  suspend fun clearOngoing(track: SkillTrack) {
    nodeDao.clearOngoingForTrack(track)
  }

  suspend fun getOngoingForTrack(track: SkillTrack): MasteryNode? {
    return nodeDao.getOngoingForTrack(track)
  }

  suspend fun addWeightedUnits(id: Long, easy: Int, medium: Int, hard: Int) {
    nodeDao.addWeightedUnits(id, easy, medium, hard, System.currentTimeMillis())
  }

  suspend fun updateDifficultyCounts(id: Long, easy: Int, medium: Int, hard: Int) {
    nodeDao.updateDifficultyCounts(id, easy, medium, hard, System.currentTimeMillis())
  }

  suspend fun updateBugCounters(id: Long, tle: Int, edgeCase: Int, pointer: Int, logic: Int) {
    nodeDao.updateBugCounters(id, tle, edgeCase, pointer, logic)
    nodeDao.touchRetentionTimestamp(id, System.currentTimeMillis())
  }

  suspend fun addCustomNode(title: String, track: SkillTrack, isCore: Boolean) {
    val existing = nodeDao.getAllNodesList()
    val order = existing.filter { it.track == track }.maxOfOrNull { it.displayOrder }?.plus(1) ?: 0
    val node = MasteryNode(
      track = track,
      title = title.trim(),
      categoryLevel = if (isCore) 1 else 2,
      displayOrder = order,
      isPriority = isCore,
      lastPracticedTimestamp = System.currentTimeMillis()
    )
    nodeDao.insertNode(node)
  }

  suspend fun deleteNode(node: MasteryNode) {
    nodeDao.deleteNode(node)
  }

  suspend fun ensureSyllabusLoaded() {
    initializeDefaultNodesIfEmpty()
  }
}



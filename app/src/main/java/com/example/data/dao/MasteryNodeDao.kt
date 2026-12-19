package com.example.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.MasteryNode
import com.example.data.model.SkillTrack
import kotlinx.coroutines.flow.Flow

@Dao
interface MasteryNodeDao {
  @Query("SELECT * FROM jee_chapters ORDER BY subject ASC, gradeLevel ASC, displayOrder ASC, id ASC")
  fun getAllNodes(): Flow<List<MasteryNode>>

  @Query("SELECT * FROM jee_chapters WHERE subject = :track ORDER BY gradeLevel ASC, displayOrder ASC, id ASC")
  fun getNodesByTrack(track: SkillTrack): Flow<List<MasteryNode>>

  @Query("SELECT * FROM jee_chapters WHERE id = :id LIMIT 1")
  suspend fun getNodeById(id: Long): MasteryNode?

  @Query("SELECT COUNT(*) FROM jee_chapters")
  suspend fun getNodeCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertNode(node: MasteryNode): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(nodes: List<MasteryNode>)

  @Update
  suspend fun updateNode(node: MasteryNode)

  @Delete
  suspend fun deleteNode(node: MasteryNode)

  @Query("UPDATE jee_chapters SET lecturesDone = :done WHERE id = :id")
  suspend fun updateLecturesDone(id: Long, done: Boolean)

  @Query("UPDATE jee_chapters SET notesDone = :done WHERE id = :id")
  suspend fun updateNotesDone(id: Long, done: Boolean)

  @Query("UPDATE jee_chapters SET dppDone = :done WHERE id = :id")
  suspend fun updateLabDone(id: Long, done: Boolean)

  @Query("UPDATE jee_chapters SET extraQuestionsDone = :done WHERE id = :id")
  suspend fun updateAdvancedDone(id: Long, done: Boolean)

  @Query("UPDATE jee_chapters SET isPriority = :isPriority WHERE id = :id")
  suspend fun updatePriority(id: Long, isPriority: Boolean)

  @Query("UPDATE jee_chapters SET notesText = :notes WHERE id = :id")
  suspend fun updateNotes(id: Long, notes: String)

  @Query("UPDATE jee_chapters SET lecturesDone = :all, notesDone = :all, dppDone = :all, extraQuestionsDone = :all WHERE id = :id")
  suspend fun updateAllMilestones(id: Long, all: Boolean)

  @Query("UPDATE jee_chapters SET lecturesDone = 0, notesDone = 0, dppDone = 0, extraQuestionsDone = 0, questionsSolved = 0, mediumCount = 0, hardCount = 0, bugTle = 0, bugEdgeCase = 0, bugPointer = 0, bugLogic = 0")
  suspend fun resetAllProgress()

  @Query("SELECT * FROM jee_chapters")
  suspend fun getAllNodesList(): List<MasteryNode>

  @Query("UPDATE jee_chapters SET isOngoing = 0 WHERE subject = :track")
  suspend fun clearOngoingForTrack(track: SkillTrack)

  @Query("UPDATE jee_chapters SET isOngoing = 1 WHERE id = :id")
  suspend fun setOngoing(id: Long)

  @Query("SELECT * FROM jee_chapters WHERE subject = :track AND isOngoing = 1 LIMIT 1")
  suspend fun getOngoingForTrack(track: SkillTrack): MasteryNode?

  // Logging weighted difficulties
  @Query("UPDATE jee_chapters SET questionsSolved = questionsSolved + :easyDelta, mediumCount = mediumCount + :mediumDelta, hardCount = hardCount + :hardDelta, lastPracticedTimestamp = :timestamp WHERE id = :id")
  suspend fun addWeightedUnits(id: Long, easyDelta: Int, mediumDelta: Int, hardDelta: Int, timestamp: Long)

  // Quick unit logger: sets exact values
  @Query("UPDATE jee_chapters SET questionsSolved = :easy, mediumCount = :medium, hardCount = :hard, lastPracticedTimestamp = :timestamp WHERE id = :id")
  suspend fun updateDifficultyCounts(id: Long, easy: Int, medium: Int, hard: Int, timestamp: Long)

  // Diagnostic Bug Steppers
  @Query("UPDATE jee_chapters SET bugTle = :tle, bugEdgeCase = :edgeCase, bugPointer = :pointer, bugLogic = :logic WHERE id = :id")
  suspend fun updateBugCounters(id: Long, tle: Int, edgeCase: Int, pointer: Int, logic: Int)

  @Query("UPDATE jee_chapters SET lastPracticedTimestamp = :timestamp WHERE id = :id")
  suspend fun touchRetentionTimestamp(id: Long, timestamp: Long)

  // Backward compatibility aliases
  suspend fun insertChapter(chapter: MasteryNode): Long = insertNode(chapter)

  suspend fun getChapterCount(): Int = getNodeCount()
}

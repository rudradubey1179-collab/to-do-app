package com.example.data.model

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.PrimaryKey
import java.util.UUID

enum class TaskPriority(val label: String, val level: Int) {
  LOW("Low", 1),
  MEDIUM("Medium", 2),
  HIGH("High", 3)
}

/**
 * JEE Mains & Advanced categories for tasks:
 * - Physics: Cyan #38BDF8
 * - Chemistry: Indigo #818CF8
 * - Mathematics: Emerald #34D399
 * - Mock Test: Amber #F59E0B
 * - Revision: Purple #A855F7
 * - General: Silver #94A3B8
 */
enum class TaskCategory(
  val label: String,
  val dotColorHex: Long,
  val iconName: String
) {
  PHYSICS("Physics", 0xFF38BDF8, "science"),
  CHEMISTRY("Chemistry", 0xFF818CF8, "biotech"),
  MATHEMATICS("Mathematics", 0xFF34D399, "calculate"),
  MOCK_TEST("Mock Test", 0xFFF59E0B, "quiz"),
  REVISION("Revision", 0xFFA855F7, "auto_stories"),
  GENERAL("General", 0xFF94A3B8, "task_alt");

  companion object {
    val DSA: TaskCategory get() = PHYSICS
    val AI_ML: TaskCategory get() = CHEMISTRY
    val PROJECT: TaskCategory get() = MATHEMATICS
    val CORE_CS: TaskCategory get() = REVISION

    fun fromString(name: String?): TaskCategory {
      if (name.isNullOrBlank()) return GENERAL
      return when (name.trim().uppercase()) {
        "PHYSICS", "PHY" -> PHYSICS
        "CHEMISTRY", "CHEM" -> CHEMISTRY
        "MATHEMATICS", "MATH", "MATHS" -> MATHEMATICS
        "MOCK_TEST", "TEST", "MOCK" -> MOCK_TEST
        "REVISION", "NOTES", "REVIEW" -> REVISION
        "DSA", "LEETCODE", "DSA / LEETCODE" -> PHYSICS
        "AI_ML", "AI", "ML", "AI & ML", "LEARNING" -> CHEMISTRY
        "PROJECT", "PROJECT BUILD", "DEV", "WORK" -> MATHEMATICS
        "CORE_CS", "CORE CS / UNI", "UNI", "COLLEGE", "FOCUS" -> REVISION
        else -> GENERAL
      }
    }
  }
}

@Immutable
data class SubtaskItem(
  val id: String = UUID.randomUUID().toString(),
  val title: String,
  val isCompleted: Boolean = false
)

/**
 * Foundational Room database Entity called 'Task'.
 * Contains id, title, description, isCompleted, createdAt timestamp,
 * targetDate, category, priority, estimatedMinutes, isStarred, completedAt,
 * subtasksRaw, and persistent focus timer state.
 */
@Immutable
@Entity(tableName = "tasks")
data class Task(
  @PrimaryKey(autoGenerate = true)
  val id: Long = 0,
  val title: String,
  val description: String = "",
  val isCompleted: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),

  // Extended options & features
  val targetDate: String, // "yyyy-MM-dd"
  val category: String = TaskCategory.GENERAL.name,
  val priority: String = TaskPriority.MEDIUM.name,
  val estimatedMinutes: Int? = null,
  val isStarred: Boolean = false,
  val completedAt: Long? = null,
  val subtasksRaw: String = "",

  // Persistent Focus Session State (Persisted across app close & reopen)
  val focusTotalSeconds: Int = 25 * 60,
  val focusRemainingSeconds: Int = 25 * 60,

  // Automated developer telemetry tracking attribution & rollback
  val extractedQuestions: Int = 0,
  val extractedNotes: Boolean = false,
  val attributedChapterId: Long? = null
) {
  @delegate:Ignore
  val subtaskList: List<SubtaskItem> by lazy(LazyThreadSafetyMode.PUBLICATION) {
    Companion.parseSubtasks(subtasksRaw)
  }

  @delegate:Ignore
  val completedSubtasksCount: Int by lazy(LazyThreadSafetyMode.PUBLICATION) {
    subtaskList.count { it.isCompleted }
  }

  @get:Ignore
  val totalSubtasksCount: Int
    get() = subtaskList.size

  @get:Ignore
  val subtaskProgressPercent: Float
    get() = if (totalSubtasksCount > 0) completedSubtasksCount.toFloat() / totalSubtasksCount.toFloat() else 0f

  @delegate:Ignore
  val resolvedCategory: TaskCategory by lazy(LazyThreadSafetyMode.PUBLICATION) {
    TaskCategory.fromString(category)
  }

  fun parseSubtasks(): List<SubtaskItem> = Companion.parseSubtasks(subtasksRaw)

  fun withUpdatedSubtasks(subtasks: List<SubtaskItem>): Task {
    val raw = subtasks.joinToString("###") { "${it.id};;;${it.title};;;${it.isCompleted}" }
    return copy(subtasksRaw = raw)
  }

  companion object {
    fun parseSubtasks(raw: String?): List<SubtaskItem> {
      if (raw.isNullOrBlank()) return emptyList()
      return raw.split("###").mapNotNull { entry ->
        val parts = entry.split(";;;")
        if (parts.size >= 3) {
          SubtaskItem(
            id = parts[0],
            title = parts[1],
            isCompleted = parts[2].toBooleanStrictOrNull() ?: false
          )
        } else if (parts.size == 2) {
          SubtaskItem(
            id = parts[0],
            title = parts[1],
            isCompleted = false
          )
        } else null
      }
    }

    fun serializeSubtasks(list: List<SubtaskItem>): String {
      return list.joinToString("###") { "${it.id};;;${it.title};;;${it.isCompleted}" }
    }
  }
}

typealias TaskEntity = Task

fun parseSubtasks(raw: String?): List<SubtaskItem> = Task.parseSubtasks(raw)
fun serializeSubtasks(list: List<SubtaskItem>): String = Task.serializeSubtasks(list)


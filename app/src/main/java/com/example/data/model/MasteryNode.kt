package com.example.data.model

import androidx.compose.runtime.Immutable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.PrimaryKey

/**
 * JEE Mains & Advanced Subjects:
 * 01. Physics (Mechanics, Thermodynamics, Electromagnetism, Optics & Modern Physics)
 * 02. Chemistry (Physical, Inorganic & Organic Reaction Mechanisms)
 * 03. Mathematics (Calculus, Coordinate Geometry, Algebra, Vectors & 3D)
 */
enum class SkillTrack(
  val displayName: String,
  val shortName: String,
  val description: String,
  val colorHex: Long
) {
  PHYSICS(
    displayName = "Physics",
    shortName = "PHY",
    description = "Mechanics, Thermodynamics, Electromagnetism, Optics & Modern",
    colorHex = 0xFF38BDF8
  ),
  CHEMISTRY(
    displayName = "Chemistry",
    shortName = "CHEM",
    description = "Physical, Inorganic & Organic Reaction Mechanisms",
    colorHex = 0xFF818CF8
  ),
  MATHEMATICS(
    displayName = "Mathematics",
    shortName = "MATH",
    description = "Calculus, Coordinate Geometry, Algebra, Vectors & 3D",
    colorHex = 0xFF34D399
  );

  companion object {
    val DSA: SkillTrack get() = PHYSICS
    val AI_ML: SkillTrack get() = CHEMISTRY
    val SYSTEMS_PROJECTS: SkillTrack get() = MATHEMATICS
    val CORE_CS: SkillTrack get() = MATHEMATICS

    fun fromLegacy(subjectName: String): SkillTrack = when (subjectName.uppercase()) {
      "PHYSICS", "PHY" -> PHYSICS
      "CHEMISTRY", "CHEM" -> CHEMISTRY
      "MATHEMATICS", "MATH", "MATHS" -> MATHEMATICS
      "DSA" -> PHYSICS
      "AI_ML" -> CHEMISTRY
      "SYSTEMS_PROJECTS" -> MATHEMATICS
      "CORE_CS" -> MATHEMATICS
      else -> PHYSICS
    }
  }
}

/**
 * Mastery readiness tiers calibrated for college computer science, LeetCode, and engineering topics:
 * - Foundation: < 15 pts
 * - Practitioner: 15–34 pts
 * - Proficient: 35–59 pts
 * - Master: 60+ pts (Interview / Production Ready)
 */
enum class MasteryReadinessTier(
  val title: String,
  val threshold: Int,
  val targetScore: Int,
  val badgeLabel: String,
  val description: String
) {
  FOUNDATION(
    title = "Foundation",
    threshold = 0,
    targetScore = 15,
    badgeLabel = "FOUNDATION (< 15 PTS)",
    description = "Acquiring theoretical mechanics, time/space complexity models, and base concepts."
  ),
  PRACTITIONER(
    title = "Practitioner",
    threshold = 15,
    targetScore = 35,
    badgeLabel = "PRACTITIONER (15+ PTS)",
    description = "Solid pattern grasp! Solving applied Medium problems and implementing prototypes."
  ),
  PROFICIENT(
    title = "Proficient",
    threshold = 35,
    targetScore = 60,
    badgeLabel = "PROFICIENT (35+ PTS)",
    description = "High technical velocity! Solving multi-concept challenges and optimizing edge cases."
  ),
  MASTER(
    title = "Master",
    threshold = 60,
    targetScore = 100,
    badgeLabel = "INTERVIEW / SHIP READY (60+ PTS)",
    description = "Complete mastery across Hard drills, system edge cases, and production benchmarks!"
  );

  companion object {
    fun fromScore(score: Int): MasteryReadinessTier = when {
      score >= MASTER.threshold -> MASTER
      score >= PROFICIENT.threshold -> PROFICIENT
      score >= PRACTITIONER.threshold -> PRACTITIONER
      else -> FOUNDATION
    }
  }
}

/**
 * Spaced pattern retention states:
 * - Active: Touched within 20 days
 * - Cooling: 21–44 days untouched (Frost Cooling)
 * - Risk: 45+ days untouched (Retention Risk)
 */
enum class RetentionState(val label: String, val isWarning: Boolean) {
  ACTIVE("Active Pattern", false),
  COOLING("21d+ Idle", true),
  RISK("Revision Due", true)
}

/**
 * Room Entity mapping directly to table 'jee_chapters' to preserve existing SQLite
 * database file compatibility during adb install -r updates without data loss.
 */
@Immutable
@Entity(tableName = "jee_chapters")
data class MasteryNode(
  @PrimaryKey(autoGenerate = true)
  val id: Long = 0,

  @ColumnInfo(name = "subject")
  val track: SkillTrack,

  val title: String,

  @ColumnInfo(name = "gradeLevel")
  val categoryLevel: Int = 1, // 1 = Core / Blind-75, 2 = Advanced / Elective

  val displayOrder: Int = 0,

  // 4 Checkpoint Milestones
  val lecturesDone: Boolean = false, // Milestone 1: Lectures & Theory
  val notesDone: Boolean = false,    // Milestone 2: Notes & Complexity Sheet

  @ColumnInfo(name = "dppDone")
  val labDone: Boolean = false,      // Milestone 3: Core Implementation / Lab

  @ColumnInfo(name = "extraQuestionsDone")
  val advancedDone: Boolean = false, // Milestone 4: Hard Drills / Production Polish

  val notesText: String = "",        // Markdown Code & Complexity Notes

  val isPriority: Boolean = false,   // Blind-75 / NeetCode-150 / High-Priority flag

  // Weighted Difficulty Telemetry
  @ColumnInfo(name = "questionsSolved")
  val easyCount: Int = 0,            // Easy / Basic (1x)

  val mediumCount: Int = 0,          // Medium / Applied (2x)
  val hardCount: Int = 0,            // Hard / Shipped (3x)

  val isOngoing: Boolean = false,

  val lastPracticedTimestamp: Long = System.currentTimeMillis(),

  // Diagnostic & Algorithmic Bug Vault
  val bugTle: Int = 0,               // TLE / Complexity Suboptimal
  val bugEdgeCase: Int = 0,          // Edge-case Miss
  val bugPointer: Int = 0,           // Pointer / Off-by-one / Indexing
  val bugLogic: Int = 0              // Arch / API / Logic Flaw
) {
  @Ignore
  constructor(
    id: Long = 0,
    subject: SkillTrack = SkillTrack.DSA,
    title: String,
    gradeLevel: Int = 1,
    displayOrder: Int = 0,
    lecturesDone: Boolean = false,
    notesDone: Boolean = false,
    dppDone: Boolean = false,
    extraQuestionsDone: Boolean = false,
    notesText: String = "",
    isPriority: Boolean = false,
    questionsSolved: Int = 0,
    isOngoing: Boolean = false
  ) : this(
    id = id,
    track = subject,
    title = title,
    categoryLevel = gradeLevel,
    displayOrder = displayOrder,
    lecturesDone = lecturesDone,
    notesDone = notesDone,
    labDone = dppDone,
    advancedDone = extraQuestionsDone,
    notesText = notesText,
    isPriority = isPriority,
    easyCount = questionsSolved,
    mediumCount = 0,
    hardCount = 0,
    isOngoing = isOngoing,
    lastPracticedTimestamp = System.currentTimeMillis()
  )

  fun copy(
    dppDone: Boolean = this.labDone,
    extraQuestionsDone: Boolean = this.advancedDone
  ): MasteryNode = copy(
    id = this.id,
    track = this.track,
    title = this.title,
    categoryLevel = this.categoryLevel,
    displayOrder = this.displayOrder,
    lecturesDone = this.lecturesDone,
    notesDone = this.notesDone,
    labDone = dppDone,
    advancedDone = extraQuestionsDone,
    notesText = this.notesText,
    isPriority = this.isPriority,
    easyCount = this.easyCount,
    mediumCount = this.mediumCount,
    hardCount = this.hardCount,
    isOngoing = this.isOngoing,
    lastPracticedTimestamp = this.lastPracticedTimestamp,
    bugTle = this.bugTle,
    bugEdgeCase = this.bugEdgeCase,
    bugPointer = this.bugPointer,
    bugLogic = this.bugLogic
  )

  // Total raw problem count
  @get:Ignore
  val questionsSolved: Int
    get() = easyCount + mediumCount + hardCount

  // Weighted Effective Mastery Score: Easy (1x) + Medium (2x) + Hard (3x)
  @get:Ignore
  val effectiveMasteryScore: Int
    get() = easyCount + (mediumCount * 2) + (hardCount * 3)

  // Backward compatibility aliases
  @get:Ignore
  val dppDone: Boolean get() = labDone
  @get:Ignore
  val extraQuestionsDone: Boolean get() = advancedDone
  @get:Ignore
  val subject: SkillTrack get() = track
  @get:Ignore
  val gradeLevel: Int get() = categoryLevel

  @get:Ignore
  val completedMilestonesCount: Int
    get() = (if (lecturesDone) 1 else 0) +
            (if (notesDone) 1 else 0) +
            (if (labDone) 1 else 0) +
            (if (advancedDone) 1 else 0)

  @get:Ignore
  val progressPercent: Float
    get() = completedMilestonesCount / 4.0f

  @get:Ignore
  val readinessTier: MasteryReadinessTier
    get() = MasteryReadinessTier.fromScore(effectiveMasteryScore)

  @get:Ignore
  val isMastered: Boolean
    get() = completedMilestonesCount == 4

  @get:Ignore
  val questionProgressFraction: Float
    get() = progressPercent

  @get:Ignore
  val retentionState: RetentionState
    get() {
      val daysSince = (System.currentTimeMillis() - lastPracticedTimestamp) / (1000L * 60 * 60 * 24)
      return when {
        daysSince >= 45 -> RetentionState.RISK
        daysSince >= 21 -> RetentionState.COOLING
        else -> RetentionState.ACTIVE
      }
    }

  @get:Ignore
  val daysSincePracticed: Long
    get() = ((System.currentTimeMillis() - lastPracticedTimestamp) / (1000L * 60 * 60 * 24)).coerceAtLeast(0)
}

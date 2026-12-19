package com.example.util

import com.example.data.model.MasteryNode
import com.example.data.model.SkillTrack

data class ExtractedTaskData(
  val easyCount: Int,
  val mediumCount: Int,
  val hardCount: Int,
  val notesCompleted: Boolean,
  val lecturesCompleted: Boolean,
  val labCompleted: Boolean,
  val matchedNode: MasteryNode?,
  val matchedTrack: SkillTrack?
) {
  val totalQuestions: Int
    get() = easyCount + mediumCount + hardCount

  val questionsSolved: Int
    get() = totalQuestions

  val matchedChapter: MasteryNode?
    get() = matchedNode

  val matchedSubject: SkillTrack?
    get() = matchedTrack
}

object TaskStudyExtractor {

  // Regexes for specific difficulty tiers in developer tasks:
  // e.g. "3 LeetCode Mediums", "2 Hard DP problems", "5 Easy questions", "1 medium", "2 hards"
  private val EASY_REGEX = Regex(
    """(?i)\b(?:(\d{1,3})\s*(?:easy|basic)(?:\s*(?:problems?|qs?|questions?|leetcode))?|(?:solve|do|practice|attempt)\s+(\d{1,3})\s+(?:easy|basic))\b"""
  )

  private val MEDIUM_REGEX = Regex(
    """(?i)\b(?:(\d{1,3})\s*(?:mediums?|applied)(?:\s*(?:problems?|qs?|questions?|leetcode))?|(?:solve|do|practice|attempt)\s+(\d{1,3})\s+(?:mediums?|applied))\b"""
  )

  private val HARD_REGEX = Regex(
    """(?i)\b(?:(\d{1,3})\s*(?:hards?|advanced)(?:\s*(?:problems?|qs?|questions?|leetcode))?|(?:solve|do|practice|attempt)\s+(\d{1,3})\s+(?:hards?|advanced))\b"""
  )

  // Generic problem counts: "10 problems", "5 Qs", "30 questions"
  private val GENERIC_QUESTION_REGEX = Regex(
    """(?i)\b(?:(\d{1,4})\s*(?:questions?|qs?|problems?|leetcode|drills?)|(?:solve|practice|attempt|do)\s+(\d{1,4})\s+(?:questions?|qs?|problems?|leetcode))\b"""
  )

  // Milestones: Notes, Lectures, Labs
  private val NOTES_REGEX = Regex(
    """(?i)\b(?:notes|cheatsheet|complexity\s*sheet|summary|formula|rfc|doc)\b"""
  )

  private val LECTURES_REGEX = Regex(
    """(?i)\b(?:lecture|video|tutorial|course|module|paper|reading)\b"""
  )

  private val LAB_REGEX = Regex(
    """(?i)\b(?:lab|prototype|core\s*implementation|build|repo|code|project)\b"""
  )

  // Subject & Track identifiers
  private val PHYSICS_REGEX = Regex("""(?i)\b(?:physics|phy|mechanics|kinematics|optics|electrostatics|hc\s*verma|irodov)\b""")
  private val CHEMISTRY_REGEX = Regex("""(?i)\b(?:chemistry|chem|organic|inorganic|physical\s*chem|equilibrium|thermo|ncert)\b""")
  private val MATH_REGEX = Regex("""(?i)\b(?:mathematics|maths?|calculus|algebra|vectors?|coordinate|geometry|integrals?|cengage)\b""")
  private val DSA_REGEX = Regex("""(?i)\b(?:dsa|leetcode|neetcode|algorithm|algorithms?|data\s*structure)\b""")
  private val AI_REGEX = Regex("""(?i)\b(?:ai|ml|machine\s*learning|deep\s*learning|pytorch|tensor|transformer|llm|rag|neural)\b""")
  private val DEV_REGEX = Regex("""(?i)\b(?:web|next\.?js|react|full-?stack|backend|api|frontend|docker|cloud|aws|sql|database)\b""")
  private val CORE_CS_REGEX = Regex("""(?i)\b(?:os|operating\s*system|networks?|tcp|dbms|oops?|discrete|automata|semester|exam)\b""")

  fun extract(
    taskTitle: String,
    taskDescription: String,
    allChapters: List<MasteryNode>,
    ongoingChapters: Map<SkillTrack, MasteryNode?>,
    legacyOverload: Boolean = true
  ): ExtractedTaskData = extract(
    taskTitle = taskTitle,
    taskDescription = taskDescription,
    allNodes = allChapters,
    ongoingNodes = ongoingChapters
  )

  fun extract(
    taskTitle: String,
    taskDescription: String,
    allNodes: List<MasteryNode>,
    ongoingNodes: Map<SkillTrack, MasteryNode?> = emptyMap()
  ): ExtractedTaskData {
    val fullText = "$taskTitle $taskDescription"

    // 1. Extract Difficulty Tiers
    var easy = 0
    EASY_REGEX.findAll(fullText).forEach { m ->
      val count = m.groups[1]?.value?.toIntOrNull() ?: m.groups[2]?.value?.toIntOrNull() ?: 0
      easy += count
    }

    var medium = 0
    MEDIUM_REGEX.findAll(fullText).forEach { m ->
      val count = m.groups[1]?.value?.toIntOrNull() ?: m.groups[2]?.value?.toIntOrNull() ?: 0
      medium += count
    }

    var hard = 0
    HARD_REGEX.findAll(fullText).forEach { m ->
      val count = m.groups[1]?.value?.toIntOrNull() ?: m.groups[2]?.value?.toIntOrNull() ?: 0
      hard += count
    }

    // If no specific tier was mentioned but a generic problem count was found:
    if (easy == 0 && medium == 0 && hard == 0) {
      GENERIC_QUESTION_REGEX.findAll(fullText).forEach { m ->
        val count = m.groups[1]?.value?.toIntOrNull() ?: m.groups[2]?.value?.toIntOrNull() ?: 0
        // Default to Medium tier (standard LeetCode focus)
        medium += count
      }
    }

    // 2. Extract Milestones
    val notesFound = NOTES_REGEX.containsMatchIn(fullText)
    val lecturesFound = LECTURES_REGEX.containsMatchIn(fullText)
    val labFound = LAB_REGEX.containsMatchIn(fullText)

    // 3. Match specific Mastery Node by title or tokens
    var matchedNode: MasteryNode? = null
    val sortedNodes = allNodes.sortedByDescending { it.title.length }

    for (node in sortedNodes) {
      val cleanTitle = node.title.replace(Regex("""\([^)]*\)"""), "").trim()
      if (cleanTitle.length >= 4 && Regex("""(?i)\b${Regex.escape(cleanTitle)}\b""").containsMatchIn(fullText)) {
        matchedNode = node
        break
      }

      val keyTokens = cleanTitle.split(Regex("""[,/&]|\band\b"""))
        .map { it.trim() }
        .filter { it.length >= 4 }

      val tokenMatched = keyTokens.any { token ->
        Regex("""(?i)\b${Regex.escape(token)}\b""").containsMatchIn(fullText)
      }

      if (tokenMatched) {
        matchedNode = node
        break
      }
    }

    // 4. Detect Track if no specific node matched
    val detectedTrack = when {
      matchedNode != null -> matchedNode.track
      PHYSICS_REGEX.containsMatchIn(fullText) -> SkillTrack.PHYSICS
      CHEMISTRY_REGEX.containsMatchIn(fullText) -> SkillTrack.CHEMISTRY
      MATH_REGEX.containsMatchIn(fullText) -> SkillTrack.MATHEMATICS
      DSA_REGEX.containsMatchIn(fullText) -> SkillTrack.DSA
      AI_REGEX.containsMatchIn(fullText) -> SkillTrack.AI_ML
      DEV_REGEX.containsMatchIn(fullText) -> SkillTrack.SYSTEMS_PROJECTS
      CORE_CS_REGEX.containsMatchIn(fullText) -> SkillTrack.CORE_CS
      else -> null
    }

    // 5. Fallback to ongoing active node in track if available
    val finalNode = matchedNode ?: detectedTrack?.let { ongoingNodes[it] }

    return ExtractedTaskData(
      easyCount = easy,
      mediumCount = medium,
      hardCount = hard,
      notesCompleted = notesFound,
      lecturesCompleted = lecturesFound,
      labCompleted = labFound,
      matchedNode = finalNode,
      matchedTrack = detectedTrack ?: finalNode?.track
    )
  }
}

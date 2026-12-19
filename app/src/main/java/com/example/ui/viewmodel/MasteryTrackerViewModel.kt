package com.example.ui.viewmodel

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.DataBackupManager
import com.example.data.database.AppDatabase
import com.example.data.model.MasteryNode
import com.example.data.model.MasteryReadinessTier
import com.example.data.model.RetentionState
import com.example.data.model.SkillTrack
import com.example.data.repository.MasteryNodeRepository
import com.example.data.sync.AuraSyncEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class MasteryFilterOption(val label: String) {
  ALL("All"),
  IN_PROGRESS("In Progress"),
  MASTERED("Completed"),
  HIGH_YIELD("Important"),
  NEEDS_REVISION("Revision");

  companion object {
    val CORE_BLIND75: MasteryFilterOption get() = HIGH_YIELD
  }
}

@Immutable
data class TrackStat(
  val track: SkillTrack,
  val totalNodes: Int,
  val masteredNodes: Int,
  val completedMilestones: Int,
  val totalMilestones: Int,
  val progressPercent: Float,
  val effectiveScore: Int = 0,
  val totalProblems: Int = 0,
  val ongoingNode: MasteryNode? = null
)

@Immutable
data class MasteryOverallStats(
  val totalNodes: Int = 0,
  val masteredNodes: Int = 0,
  val inProgressNodes: Int = 0,
  val coolingRiskNodes: Int = 0,
  val completedMilestones: Int = 0,
  val totalMilestones: Int = 0,
  val totalQuestionsSolved: Int = 0,
  val mainsTargetQuestions: Int = 0,
  val advancedTargetQuestions: Int = 0,
  val jeeMainsReadinessPercent: Float = 0f,
  val jeeAdvancedReadinessPercent: Float = 0f,
  val pyqChaptersCompleted: Int = 0,
  val totalEffectivePoints: Int = 0,
  val totalEasyCount: Int = 0,
  val totalMediumCount: Int = 0,
  val totalHardCount: Int = 0,
  val overallPercent: Float = 0f,
  val readinessTier: MasteryReadinessTier = MasteryReadinessTier.FOUNDATION,
  val physics: TrackStat = TrackStat(SkillTrack.PHYSICS, 0, 0, 0, 0, 0f),
  val chemistry: TrackStat = TrackStat(SkillTrack.CHEMISTRY, 0, 0, 0, 0, 0f),
  val mathematics: TrackStat = TrackStat(SkillTrack.MATHEMATICS, 0, 0, 0, 0, 0f),
  val dsa: TrackStat = physics,
  val aiMl: TrackStat = chemistry,
  val projects: TrackStat = mathematics,
  val coreCs: TrackStat = mathematics
)

class MasteryTrackerViewModel(application: Application) : AndroidViewModel(application) {

  private val database: AppDatabase = AppDatabase.getDatabase(application)
  private val repository: MasteryNodeRepository = MasteryNodeRepository(database.masteryNodeDao())

  val allNodes: StateFlow<List<MasteryNode>> = repository.getAllNodes().stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = emptyList()
  )

  // Backward compatibility alias for any existing reference
  val allChapters: StateFlow<List<MasteryNode>> get() = allNodes

  private val _selectedTrack = MutableStateFlow<SkillTrack?>(null)
  val selectedTrack: StateFlow<SkillTrack?> = _selectedTrack.asStateFlow()
  val selectedSubject: StateFlow<SkillTrack?> get() = selectedTrack

  private val _filterOption = MutableStateFlow(MasteryFilterOption.ALL)
  val filterOption: StateFlow<MasteryFilterOption> = _filterOption.asStateFlow()

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _activeDetailNode = MutableStateFlow<MasteryNode?>(null)
  val activeDetailNode: StateFlow<MasteryNode?> = _activeDetailNode.asStateFlow()
  val activeDetailChapter: StateFlow<MasteryNode?> get() = activeDetailNode

  private val _isAddCustomDialogOpen = MutableStateFlow(false)
  val isAddCustomDialogOpen: StateFlow<Boolean> = _isAddCustomDialogOpen.asStateFlow()

  init {
    viewModelScope.launch {
      DataBackupManager.autoRestoreIfDatabaseReset(application, database)
      repository.initializeDefaultNodesIfEmpty()
    }
    viewModelScope.launch {
      allNodes.collect { nodes ->
        val current = _activeDetailNode.value
        if (current != null) {
          val updated = nodes.firstOrNull { it.id == current.id }
          if (updated != null && updated != current) {
            _activeDetailNode.value = updated
          }
        }
        if (nodes.any { it.completedMilestonesCount > 0 || it.questionsSolved > 0 || it.notesText.isNotBlank() }) {
          DataBackupManager.saveAutoSnapshot(getApplication(), database)
        }
      }
    }
  }

  // Filtered nodes reactive pipeline
  val filteredNodes: StateFlow<List<MasteryNode>> = combine(
    allNodes,
    _selectedTrack,
    _filterOption,
    _searchQuery
  ) { list, track, filter, query ->
    list.filter { node ->
      val matchesTrack = track == null || node.track == track
      val matchesFilter = when (filter) {
        MasteryFilterOption.ALL -> true
        MasteryFilterOption.HIGH_YIELD -> node.isPriority
        MasteryFilterOption.NEEDS_REVISION -> node.retentionState != RetentionState.ACTIVE
        MasteryFilterOption.IN_PROGRESS -> (node.completedMilestonesCount in 1..3) || (node.questionsSolved > 0 && !node.isMastered)
        MasteryFilterOption.MASTERED -> node.isMastered
      }
      val matchesSearch = query.isBlank() ||
        node.title.contains(query, ignoreCase = true) ||
        node.track.displayName.contains(query, ignoreCase = true) ||
        node.notesText.contains(query, ignoreCase = true)

      matchesTrack && matchesFilter && matchesSearch
    }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val filteredChapters: StateFlow<List<MasteryNode>> get() = filteredNodes

  // Overall syllabus stats + JEE Mains & Advanced combined readiness
  val overallStats: StateFlow<MasteryOverallStats> = allNodes.map { list ->
    if (list.isEmpty()) return@map MasteryOverallStats()

    val totalNodes = list.size
    val mastered = list.count { it.isMastered }
    val inProgress = list.count { (it.completedMilestonesCount in 1..3) || (it.questionsSolved > 0 && !it.isMastered) }
    val coolingRisk = list.count { it.retentionState != RetentionState.ACTIVE }

    val totalEasy = list.sumOf { it.easyCount }
    val totalMedium = list.sumOf { it.mediumCount }
    val totalHard = list.sumOf { it.hardCount }
    val totalQuestions = list.sumOf { it.questionsSolved }
    val totalEffectiveScore = list.sumOf { it.effectiveMasteryScore }

    val completedMilestones = list.sumOf { it.completedMilestonesCount }
    val totalMilestones = totalNodes * 4
    val syllabusFraction = if (totalMilestones > 0) completedMilestones.toFloat() / totalMilestones.toFloat() else 0f

    // JEE Mains Readiness:
    // - Foundation Checkpoints (Lectures, Notes, DPP -> 3 per chapter, 60% weight)
    // - Mains Question Target (30 questions per chapter benchmark, 40% weight)
    val mainsCheckpointsDone = list.sumOf {
      (if (it.lecturesDone) 1 else 0) + (if (it.notesDone) 1 else 0) + (if (it.labDone) 1 else 0)
    }
    val mainsTotalCheckpoints = (totalNodes * 3).coerceAtLeast(1)
    val mainsSyllabusFrac = (mainsCheckpointsDone.toFloat() / mainsTotalCheckpoints.toFloat()).coerceIn(0f, 1f)

    val mainsTargetQuestions = (totalNodes * 30).coerceAtLeast(1)
    val mainsQuestionCredit = list.sumOf { it.questionsSolved.coerceAtMost(45) }
    val mainsQuestionsFrac = (mainsQuestionCredit.toFloat() / mainsTargetQuestions.toFloat()).coerceIn(0f, 1f)
    val jeeMainsReadiness = (mainsSyllabusFrac * 0.60f + mainsQuestionsFrac * 0.40f).coerceIn(0f, 1f)

    // JEE Advanced Readiness:
    // - All 4 Checkpoints including PYQs (50% weight)
    // - Advanced Question Target (60 questions per chapter benchmark, 50% weight)
    val advancedTargetQuestions = (totalNodes * 60).coerceAtLeast(1)
    val advQuestionCredit = list.sumOf { it.questionsSolved.coerceAtMost(90) }
    val advQuestionsFrac = (advQuestionCredit.toFloat() / advancedTargetQuestions.toFloat()).coerceIn(0f, 1f)
    val jeeAdvancedReadiness = (syllabusFraction * 0.50f + advQuestionsFrac * 0.50f).coerceIn(0f, 1f)

    val pyqChaptersCompleted = list.count { it.advancedDone }
    // Combined overall percentage reflects both syllabus checkpoints and questions solved
    val overallPercent = (syllabusFraction * 0.65f + mainsQuestionsFrac * 0.35f).coerceIn(0f, 1f)

    fun computeTrackStat(track: SkillTrack): TrackStat {
      val trackNodes = list.filter { it.track == track }
      val total = trackNodes.size
      val trackMastered = trackNodes.count { it.isMastered }
      val trackMilestones = trackNodes.sumOf { it.completedMilestonesCount }
      val maxMilestones = total * 4
      val trackSyllabusPct = if (maxMilestones > 0) trackMilestones.toFloat() / maxMilestones.toFloat() else 0f
      val eff = trackNodes.sumOf { it.effectiveMasteryScore }
      val totalProblems = trackNodes.sumOf { it.questionsSolved }
      val trackQuestionTarget = (total * 30).coerceAtLeast(1)
      val trackQFrac = (trackNodes.sumOf { it.questionsSolved.coerceAtMost(45) }.toFloat() / trackQuestionTarget.toFloat()).coerceIn(0f, 1f)
      val combinedTrackPct = (trackSyllabusPct * 0.65f + trackQFrac * 0.35f).coerceIn(0f, 1f)
      val ongoing = trackNodes.firstOrNull { it.isOngoing }
      return TrackStat(
        track = track,
        totalNodes = total,
        masteredNodes = trackMastered,
        completedMilestones = trackMilestones,
        totalMilestones = maxMilestones,
        progressPercent = combinedTrackPct,
        effectiveScore = eff,
        totalProblems = totalProblems,
        ongoingNode = ongoing
      )
    }

    val phy = computeTrackStat(SkillTrack.PHYSICS)
    val chem = computeTrackStat(SkillTrack.CHEMISTRY)
    val math = computeTrackStat(SkillTrack.MATHEMATICS)

    MasteryOverallStats(
      totalNodes = totalNodes,
      masteredNodes = mastered,
      inProgressNodes = inProgress,
      coolingRiskNodes = coolingRisk,
      completedMilestones = completedMilestones,
      totalMilestones = totalMilestones,
      totalQuestionsSolved = totalQuestions,
      mainsTargetQuestions = mainsTargetQuestions,
      advancedTargetQuestions = advancedTargetQuestions,
      jeeMainsReadinessPercent = jeeMainsReadiness,
      jeeAdvancedReadinessPercent = jeeAdvancedReadiness,
      pyqChaptersCompleted = pyqChaptersCompleted,
      totalEffectivePoints = totalEffectiveScore,
      totalEasyCount = totalEasy,
      totalMediumCount = totalMedium,
      totalHardCount = totalHard,
      overallPercent = overallPercent,
      readinessTier = MasteryReadinessTier.fromScore(if (totalNodes > 0) totalEffectiveScore / totalNodes else 0),
      physics = phy,
      chemistry = chem,
      mathematics = math,
      dsa = phy,
      aiMl = chem,
      projects = math,
      coreCs = math
    )
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MasteryOverallStats())

  fun selectTrack(track: SkillTrack?) {
    _selectedTrack.value = track
  }

  fun selectSubject(subject: SkillTrack?) = selectTrack(subject)

  fun setFilterOption(option: MasteryFilterOption) {
    _filterOption.value = option
  }

  fun setSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun openNodeDetail(node: MasteryNode) {
    _activeDetailNode.value = node
  }

  fun openChapterDetail(chapter: MasteryNode) = openNodeDetail(chapter)

  fun closeNodeDetail() {
    _activeDetailNode.value = null
  }

  fun toggleLectures(node: MasteryNode) {
    viewModelScope.launch {
      repository.toggleLectures(node.id, node.lecturesDone)
      refreshActiveDetail(node.id)
    }
  }

  fun toggleNotes(node: MasteryNode) {
    viewModelScope.launch {
      repository.toggleNotes(node.id, node.notesDone)
      refreshActiveDetail(node.id)
    }
  }

  fun toggleLab(node: MasteryNode) {
    viewModelScope.launch {
      repository.toggleLab(node.id, node.labDone)
      refreshActiveDetail(node.id)
    }
  }

  fun toggleDpp(chapter: MasteryNode) = toggleLab(chapter)

  fun toggleAdvanced(node: MasteryNode) {
    viewModelScope.launch {
      repository.toggleAdvanced(node.id, node.advancedDone)
      refreshActiveDetail(node.id)
    }
  }

  fun toggleExtraQuestions(chapter: MasteryNode) = toggleAdvanced(chapter)

  fun togglePriority(node: MasteryNode) {
    viewModelScope.launch {
      repository.togglePriority(node.id, node.isPriority)
      refreshActiveDetail(node.id)
    }
  }

  fun markAllMilestones(node: MasteryNode, allDone: Boolean) {
    viewModelScope.launch {
      repository.setAllMilestones(node.id, allDone)
      refreshActiveDetail(node.id)
    }
  }

  fun updateNotesText(node: MasteryNode, notes: String) {
    viewModelScope.launch {
      repository.updateNotes(node.id, notes)
      refreshActiveDetail(node.id)
    }
  }

  fun adjustQuestionsSolved(node: MasteryNode, delta: Int) {
    viewModelScope.launch {
      val newTotal = (node.questionsSolved + delta).coerceAtLeast(0)
      repository.updateDifficultyCounts(node.id, easy = newTotal, medium = 0, hard = 0)
      refreshActiveDetail(node.id)
    }
  }

  fun addWeightedUnits(node: MasteryNode, easy: Int, medium: Int, hard: Int) {
    viewModelScope.launch {
      repository.addWeightedUnits(node.id, easy, medium, hard)
      refreshActiveDetail(node.id)
    }
  }

  fun updateDifficultyCounts(node: MasteryNode, easy: Int, medium: Int, hard: Int) {
    viewModelScope.launch {
      repository.updateDifficultyCounts(node.id, easy, medium, hard)
      refreshActiveDetail(node.id)
    }
  }

  fun updateBugCounters(node: MasteryNode, tle: Int, edgeCase: Int, pointer: Int, logic: Int) {
    viewModelScope.launch {
      repository.updateBugCounters(node.id, tle, edgeCase, pointer, logic)
      refreshActiveDetail(node.id)
    }
  }

  fun setOngoingNode(node: MasteryNode) {
    viewModelScope.launch {
      repository.setOngoingNode(node.track, node.id)
      refreshActiveDetail(node.id)
    }
  }

  fun openAddCustomDialog() {
    _isAddCustomDialogOpen.value = true
  }

  fun closeAddCustomDialog() {
    _isAddCustomDialogOpen.value = false
  }

  fun addCustomNode(title: String, track: SkillTrack, isCore: Boolean) {
    if (title.isBlank()) return
    viewModelScope.launch {
      repository.addCustomNode(title, track, isCore)
      closeAddCustomDialog()
      AuraSyncEngine.getInstance().notifyLocalDataChanged()
    }
  }

  fun deleteNode(node: MasteryNode) {
    viewModelScope.launch {
      repository.deleteNode(node)
      if (_activeDetailNode.value?.id == node.id) {
        closeNodeDetail()
      }
      AuraSyncEngine.getInstance().notifyLocalDataChanged()
    }
  }

  fun deleteChapter(chapter: MasteryNode) = deleteNode(chapter)

  fun resetAllProgress() {
    viewModelScope.launch {
      repository.resetAllProgress()
      AuraSyncEngine.getInstance().notifyLocalDataChanged()
    }
  }

  fun openNodeDetailById(nodeId: Long) {
    viewModelScope.launch {
      val node = repository.getNodeById(nodeId)
      if (node != null) {
        _selectedTrack.value = node.track
        _activeDetailNode.value = node
      }
    }
  }

  private suspend fun refreshActiveDetail(nodeId: Long) {
    if (_activeDetailNode.value?.id == nodeId) {
      _activeDetailNode.value = repository.getNodeById(nodeId)
    }
    AuraSyncEngine.getInstance().notifyLocalDataChanged()
  }
}

// Backward compatibility alias for any component still importing JeeTrackerViewModel
typealias JeeTrackerViewModel = MasteryTrackerViewModel

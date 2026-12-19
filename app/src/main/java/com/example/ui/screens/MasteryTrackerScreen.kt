package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import com.example.util.rememberHapticFeedbackHelper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MasteryNode
import com.example.data.model.RetentionState
import com.example.data.model.SkillTrack
import com.example.ui.components.BottomDissolveScrim
import com.example.ui.components.MasteryTierProgressBar
import com.example.ui.components.WaterBox
import com.example.ui.components.tactileGlassPress
import com.example.ui.dialogs.MasteryNodeDetailSheet
import com.example.ui.glass.ContinuousSquircleShape
import com.example.ui.glass.GlassShapes
import com.example.ui.glass.LiquidGlassRole
import com.example.ui.glass.LiquidGlassSurface
import com.example.ui.theme.DarkTextPrimary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.MasteryFilterOption
import com.example.ui.viewmodel.MasteryOverallStats
import com.example.ui.viewmodel.MasteryTrackerViewModel
import com.example.ui.viewmodel.TrackStat
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MasteryTrackerScreen(
  viewModel: MasteryTrackerViewModel,
  onScheduleSprintTask: (MasteryNode) -> Unit = {},
  onOpenBackup: () -> Unit = {},
  modifier: Modifier = Modifier
) {
  val isDark = isSystemInDarkTheme()
  val hapticHelper = rememberHapticFeedbackHelper()
  val overallStats by viewModel.overallStats.collectAsState()
  val filteredNodes by viewModel.filteredNodes.collectAsState()
  val selectedTrack by viewModel.selectedTrack.collectAsState()
  val filterOption by viewModel.filterOption.collectAsState()
  val searchQuery by viewModel.searchQuery.collectAsState()
  val activeDetailNode by viewModel.activeDetailNode.collectAsState()
  val isAddCustomOpen by viewModel.isAddCustomDialogOpen.collectAsState()

  val detailSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  // Back handler: Smoothly returns from inside a subject back to the front face
  BackHandler(enabled = selectedTrack != null) {
    viewModel.selectTrack(null)
  }

  // Note: Root MainActivity already renders AtmosphericBackground underneath all screens.
  // Avoiding a second full-screen AtmosphericBackground here halves full-screen shader overdraw.
  Scaffold(
    containerColor = Color.Transparent,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    modifier = modifier
      .fillMaxSize()
      .testTag("mastery_tracker_screen")
  ) { innerPadding ->
    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
          targetState = selectedTrack,
          transitionSpec = {
            if (initialState == null && targetState != null) {
              // Navigating into a Subject: smooth slide-in from right + fade
              (slideInHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { it / 3 } + fadeIn(tween(260)))
                .togetherWith(slideOutHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { -it / 5 } + fadeOut(tween(180)))
            } else if (initialState != null && targetState == null) {
              // Navigating back to Front Face: smooth slide-in from left + fade
              (slideInHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { -it / 3 } + fadeIn(tween(260)))
                .togetherWith(slideOutHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { it / 5 } + fadeOut(tween(180)))
            } else {
              // Switching between subjects (Physics <-> Chemistry <-> Math)
              (fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 6 })
                .togetherWith(fadeOut(tween(160)))
            }
          },
          label = "jeeSubjectTransition",
          modifier = Modifier.fillMaxSize()
        ) { currentTrack ->
          if (currentTrack == null) {
            val overviewListState = rememberLazyListState()
            // =========================================================
            // FRONT FACE: Minimalist executive overview with rotating wheel
            // and the 3 JEE Subject Cards (No chapters cluttering front face)
            // =========================================================
            LazyColumn(
              state = overviewListState,
              modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
              contentPadding = PaddingValues(bottom = 120.dp)
            ) {
              // 1. Status Bar Inset & Main Header
              item {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Column {
                      Text(
                        text = "AURA JEE PREP",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF38BDF8),
                        letterSpacing = 1.6.sp
                      )
                      Spacer(modifier = Modifier.height(2.dp))
                      Text(
                        text = "Physics, Chemistry & Math",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) DarkTextPrimary else TextPrimary
                      )
                    }

                    // Reset Progress Action
                    var showResetConfirm by remember { mutableStateOf(false) }
                    IconButton(
                      onClick = {
                        hapticHelper.click()
                        showResetConfirm = true
                      },
                      modifier = Modifier.size(36.dp)
                    ) {
                      Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = "Reset Progress",
                        tint = if (isDark) Color(0xFF94A3B8) else TextSecondary
                      )
                    }

                    if (showResetConfirm) {
                      AlertDialog(
                        onDismissRequest = {
                          hapticHelper.click()
                          showResetConfirm = false
                        },
                        title = { Text("Reset JEE Progress?") },
                        text = { Text("This will clear problem counts and milestone checks across Physics, Chemistry, and Mathematics. Pre-loaded curriculum chapters will be preserved.") },
                        confirmButton = {
                          TextButton(
                            onClick = {
                              hapticHelper.heavyClick()
                              viewModel.resetAllProgress()
                              showResetConfirm = false
                            }
                          ) {
                            Text("Reset All", color = Color(0xFFEF4444))
                          }
                        },
                        dismissButton = {
                          TextButton(onClick = {
                            hapticHelper.click()
                            showResetConfirm = false
                          }) {
                            Text("Cancel")
                          }
                        }
                      )
                    }
                  }
                }
              }

              // 2. Interactive Mechanical Chronograph Halo Gauge (Rotating Wheel)
              item {
                InteractiveHaloYieldMeter(
                  stats = overallStats,
                  isDark = isDark,
                  modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
              }

              // 3. Dual JEE Mains & Advanced Progress Bar Card (Checkpoints + Questions Solved)
              item {
                MasteryTierProgressBar(
                  totalMasteredNodes = overallStats.masteredNodes,
                  totalNodes = overallStats.totalNodes,
                  overallPercent = overallStats.overallPercent,
                  totalQuestionsSolved = overallStats.totalQuestionsSolved,
                  completedMilestones = overallStats.completedMilestones,
                  totalMilestones = overallStats.totalMilestones,
                  jeeMainsReadinessPercent = overallStats.jeeMainsReadinessPercent,
                  jeeAdvancedReadinessPercent = overallStats.jeeAdvancedReadinessPercent,
                  mainsTargetQuestions = overallStats.mainsTargetQuestions,
                  advancedTargetQuestions = overallStats.advancedTargetQuestions,
                  pyqChaptersCompleted = overallStats.pyqChaptersCompleted,
                  modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
              }

              // 4. JEE Subjects Section Header
              item {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 8.dp)
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Column {
                      Text(
                        text = "JEE SUBJECTS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF38BDF8),
                        letterSpacing = 1.6.sp
                      )
                      Spacer(modifier = Modifier.height(2.dp))
                      Text(
                        text = "Select a subject to view chapters",
                        fontSize = 13.sp,
                        color = if (isDark) Color(0xFF94A3B8) else TextSecondary
                      )
                    }
                    Text(
                      text = "3 Subjects",
                      fontSize = 12.sp,
                      fontWeight = FontWeight.Medium,
                      color = if (isDark) Color(0xFF64748B) else Color(0xFF94A3B8)
                    )
                  }
                }
              }

              // 5. Subject Cards (Physics, Chemistry, Mathematics)
              listOf(SkillTrack.PHYSICS, SkillTrack.CHEMISTRY, SkillTrack.MATHEMATICS).forEach { track ->
                val stat = when (track) {
                  SkillTrack.PHYSICS -> overallStats.physics
                  SkillTrack.CHEMISTRY -> overallStats.chemistry
                  SkillTrack.MATHEMATICS -> overallStats.mathematics
                }
                item(key = "subject_${track.name}") {
                  SubjectOverviewCard(
                    track = track,
                    stat = stat,
                    isDark = isDark,
                    onClick = {
                      hapticHelper.click()
                      viewModel.selectTrack(track)
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                  )
                }
              }
            }
          } else {
            // =========================================================
            // INSIDE SUBJECT: Chapters arranged inside the selected subject
            // Clean minimal layout with back button, breadcrumb, search & filters
            // =========================================================
            val currentStat = when (currentTrack) {
              SkillTrack.PHYSICS -> overallStats.physics
              SkillTrack.CHEMISTRY -> overallStats.chemistry
              SkillTrack.MATHEMATICS -> overallStats.mathematics
            }
            val detailListState = rememberLazyListState()

            LazyColumn(
              state = detailListState,
              modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
              contentPadding = PaddingValues(bottom = 120.dp)
            ) {
              // 1. Top Breadcrumb & Switcher Bar
              item {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                  // "← All Subjects" back button & quick subject tabs
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    // Clean Back to All Subjects glass pill button
                    LiquidGlassSurface(
                      shape = CircleShape,
                      role = LiquidGlassRole.CONTENT_CARD,
                      shadowElevation = 4.dp,
                      modifier = Modifier
                        .tactileGlassPress {
                          hapticHelper.click()
                          viewModel.selectTrack(null)
                        }
                        .testTag("btn_back_to_subjects")
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                      ) {
                        Icon(
                          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                          contentDescription = "Back to All Subjects",
                          tint = if (isDark) Color(0xFFF8FAFC) else TextPrimary,
                          modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                          text = "All Subjects",
                          fontSize = 12.sp,
                          fontWeight = FontWeight.SemiBold,
                          color = if (isDark) Color(0xFFF8FAFC) else TextPrimary
                        )
                      }
                    }

                    // Quick-switch tabs between Physics, Chemistry, Math
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                      listOf(SkillTrack.PHYSICS, SkillTrack.CHEMISTRY, SkillTrack.MATHEMATICS).forEach { tr ->
                        val isSelected = tr == currentTrack
                        val trColor = Color(tr.colorHex)
                        LiquidGlassSurface(
                          shape = CircleShape,
                          role = if (isSelected) LiquidGlassRole.ACCENT_LENS else LiquidGlassRole.CONTENT_CARD,
                          backgroundColor = if (isSelected) {
                            trColor.copy(alpha = if (isDark) 0.28f else 0.18f)
                          } else {
                            if (isDark) Color(0xFF131E33).copy(alpha = 0.50f) else Color.White.copy(alpha = 0.65f)
                          },
                          borderColor = if (isSelected) trColor.copy(alpha = 0.72f) else null,
                          shadowElevation = if (isSelected) 3.dp else 1.dp,
                          modifier = Modifier.tactileGlassPress {
                            hapticHelper.click()
                            viewModel.selectTrack(tr)
                          }
                        ) {
                          Text(
                            text = tr.shortName,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) trColor else (if (isDark) Color(0xFF94A3B8) else TextSecondary),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                          )
                        }
                      }
                    }
                  }

                  Spacer(modifier = Modifier.height(14.dp))

                  // Subject Banner Header Card
                  SubjectDetailHeaderCard(
                    track = currentTrack,
                    stat = currentStat,
                    isDark = isDark
                  )
                }
              }

              // 2. Search & Filter Bar for this Subject
              item {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                  // Search input within this subject
                  OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                      Text(
                        text = "Search chapters in ${currentTrack.displayName}...",
                        fontSize = 13.sp,
                        color = if (isDark) Color(0xFF64748B) else Color(0xFF94A3B8)
                      )
                    },
                    leadingIcon = {
                      Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search",
                        tint = if (isDark) Color(0xFF94A3B8) else TextSecondary,
                        modifier = Modifier.size(18.dp)
                      )
                    },
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                      focusedContainerColor = if (isDark) Color(0xFF131E33).copy(alpha = 0.65f) else Color.White.copy(alpha = 0.85f),
                      unfocusedContainerColor = if (isDark) Color(0xFF131E33).copy(alpha = 0.45f) else Color.White.copy(alpha = 0.68f),
                      focusedBorderColor = Color(currentTrack.colorHex),
                      unfocusedBorderColor = if (isDark) Color.White.copy(alpha = 0.16f) else Color(0xFFCBD5E1)
                    ),
                    singleLine = true
                  )

                  Spacer(modifier = Modifier.height(10.dp))

                  // Filter row + "+ Chapter"
                  val mainFilters = listOf(
                    MasteryFilterOption.ALL,
                    MasteryFilterOption.IN_PROGRESS,
                    MasteryFilterOption.MASTERED,
                    MasteryFilterOption.HIGH_YIELD
                  )
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    LazyRow(
                      modifier = Modifier.weight(1f),
                      horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                      mainFilters.forEach { option ->
                        val isSelected = filterOption == option
                        item {
                          LiquidGlassSurface(
                            shape = CircleShape,
                            role = if (isSelected) LiquidGlassRole.ACCENT_LENS else LiquidGlassRole.CONTENT_CARD,
                            backgroundColor = if (isSelected) {
                              Color(currentTrack.colorHex).copy(alpha = 0.86f)
                            } else {
                              if (isDark) Color(0xFF131E33).copy(alpha = 0.55f) else Color.White.copy(alpha = 0.68f)
                            },
                            borderColor = if (isSelected) Color.White.copy(alpha = 0.7f) else null,
                            shadowElevation = if (isSelected) 4.dp else 1.dp,
                            modifier = Modifier.tactileGlassPress {
                              hapticHelper.click()
                              viewModel.setFilterOption(option)
                            }
                          ) {
                            Text(
                              text = option.label,
                              fontSize = 11.sp,
                              fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                              color = if (isSelected) Color.White else (if (isDark) Color(0xFFCBD5E1) else TextSecondary),
                              modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                          }
                        }
                      }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // + Custom Chapter circular pill button
                    LiquidGlassSurface(
                      shape = CircleShape,
                      role = LiquidGlassRole.ACCENT_LENS,
                      backgroundColor = Color(currentTrack.colorHex).copy(alpha = if (isDark) 0.24f else 0.14f),
                      borderColor = Color(currentTrack.colorHex).copy(alpha = 0.50f),
                      shadowElevation = 3.dp,
                      modifier = Modifier.tactileGlassPress {
                        hapticHelper.click()
                        viewModel.openAddCustomDialog()
                      }
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                      ) {
                        Icon(
                          imageVector = Icons.Filled.Add,
                          contentDescription = "Add Chapter",
                          tint = Color(currentTrack.colorHex),
                          modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                          text = "Chapter",
                          fontSize = 11.sp,
                          fontWeight = FontWeight.Bold,
                          color = Color(currentTrack.colorHex)
                        )
                      }
                    }
                  }
                }
              }

              // 3. Chapters inside this Subject
              if (filteredNodes.isEmpty()) {
                item {
                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(40.dp),
                    contentAlignment = Alignment.Center
                  ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                      Icon(
                        imageVector = Icons.Filled.School,
                        contentDescription = null,
                        tint = if (isDark) Color(0xFF475569) else Color(0xFF94A3B8),
                        modifier = Modifier.size(48.dp)
                      )
                      Spacer(modifier = Modifier.height(12.dp))
                      Text(
                        text = "No chapters found matching filter in ${currentTrack.displayName}",
                        fontSize = 14.sp,
                        color = if (isDark) Color(0xFF94A3B8) else TextSecondary
                      )
                    }
                  }
                }
              } else {
                items(
                  items = filteredNodes,
                  key = { it.id },
                  contentType = { "chapter_card" }
                ) { node ->
                  MinimalMasteryNodeCard(
                    node = node,
                    isDark = isDark,
                    onClick = {
                      hapticHelper.click()
                      viewModel.openNodeDetail(node)
                    },
                    onAddQuickQuestion = {
                      hapticHelper.click()
                      viewModel.adjustQuestionsSolved(node, 1)
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                  )
                }
              }
            }
          }
        }

        // Bottom Edge Dissolve Scrim behind Floating Glass Dock
        BottomDissolveScrim(modifier = Modifier.align(Alignment.BottomCenter))
      }
    }

  // Node Detail Sheet
  if (activeDetailNode != null) {
    MasteryNodeDetailSheet(
      node = activeDetailNode!!,
      sheetState = detailSheetState,
      onDismiss = { viewModel.closeNodeDetail() },
      onToggleLectures = { viewModel.toggleLectures(activeDetailNode!!) },
      onToggleNotes = { viewModel.toggleNotes(activeDetailNode!!) },
      onToggleLab = { viewModel.toggleLab(activeDetailNode!!) },
      onToggleAdvanced = { viewModel.toggleAdvanced(activeDetailNode!!) },
      onTogglePriority = { viewModel.togglePriority(activeDetailNode!!) },
      onAdjustQuestions = { delta -> viewModel.adjustQuestionsSolved(activeDetailNode!!, delta) },
      onAddWeightedUnits = { e, m, h -> viewModel.addWeightedUnits(activeDetailNode!!, e, m, h) },
      onUpdateDifficultyCounts = { e, m, h -> viewModel.updateDifficultyCounts(activeDetailNode!!, e, m, h) },
      onUpdateBugCounters = { tle, edge, ptr, log -> viewModel.updateBugCounters(activeDetailNode!!, tle, edge, ptr, log) },
      onSaveNotesText = { text -> viewModel.updateNotesText(activeDetailNode!!, text) },
      onScheduleSprint = { node ->
        viewModel.closeNodeDetail()
        onScheduleSprintTask(node)
      },
      onDeleteNode = { node -> viewModel.deleteNode(node) }
    )
  }

  // Add Custom Topic Dialog
  if (isAddCustomOpen) {
    AddCustomTopicDialog(
      onDismiss = { viewModel.closeAddCustomDialog() },
      onConfirm = { title, track, isCore ->
        viewModel.addCustomNode(title, track, isCore)
      }
    )
  }
}

/**
 * 48-Graduation Mechanical Chronograph Halo Meter
 * Direct manipulation gesture tracking with 7.5° haptic ticks and momentum spring reset.
 */
@Composable
private fun InteractiveHaloYieldMeter(
  stats: MasteryOverallStats,
  isDark: Boolean,
  modifier: Modifier = Modifier
) {
  val hapticHelper = rememberHapticFeedbackHelper()
  val coroutineScope = rememberCoroutineScope()

  // Spring-based mechanical entrance animation states for the rotation circle
  val entranceScale = remember { Animatable(0.70f) }
  val entranceRotation = remember { Animatable(-120f) } // Initial mechanical rotary offset
  val entranceAlpha = remember { Animatable(0f) }
  val entranceArcProgress = remember { Animatable(0f) }

  // Chronograph Bezel Drag Rotation with spring snap-back
  val dragAngleAnim = remember { Animatable(0f) }
  var lastTickIndex by remember { mutableIntStateOf(0) }

  // Choreographed Entrance Spring Sequence triggered on navigation to this screen
  LaunchedEffect(Unit) {
    // 1. Fluid alpha fade-in
    launch {
      entranceAlpha.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 350, easing = LinearOutSlowInEasing)
      )
    }

    // 2. High-precision mechanical scale spring expansion
    launch {
      entranceScale.animateTo(
        targetValue = 1f,
        animationSpec = spring(
          dampingRatio = Spring.DampingRatioMediumBouncy,
          stiffness = Spring.StiffnessLow
        )
      )
    }

    // 3. Mechanical dial rotary sweep with spring settling into resting 12 o'clock calibration
    launch {
      entranceRotation.animateTo(
        targetValue = 0f,
        animationSpec = spring(
          dampingRatio = Spring.DampingRatioMediumBouncy,
          stiffness = Spring.StiffnessLow
        )
      )
      // Solid tactile settlement snap when the spring locks the bezel into place
      hapticHelper.heavyClick()
    }

    // 4. Synchronized progress arc build-up in tandem with dial rotary sweep
    launch {
      entranceArcProgress.animateTo(
        targetValue = stats.overallPercent,
        animationSpec = tween(durationMillis = 1100, delayMillis = 80, easing = FastOutSlowInEasing)
      )
    }
  }

  // Reactive update for progress changes after initial entrance
  LaunchedEffect(stats.overallPercent) {
    if (entranceScale.value >= 0.95f) {
      entranceArcProgress.animateTo(
        targetValue = stats.overallPercent,
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing)
      )
    }
  }

  // Micro-tactile feedback while rotating past 7.5° graduations
  LaunchedEffect(Unit) {
    snapshotFlow {
      kotlin.math.floor((dragAngleAnim.value + entranceRotation.value) / 7.5f).toInt()
    }.collect { currentTick ->
      if (currentTick != lastTickIndex) {
        lastTickIndex = currentTick
        hapticHelper.tick()
      }
    }
  }

  // Infinite pulsing beacon (deferred to draw phase so 0 recompositions happen at 120Hz)
  val infiniteTransition = rememberInfiniteTransition(label = "beaconPulse")
  val beaconGlowState = infiniteTransition.animateFloat(
    initialValue = 0.4f,
    targetValue = 1.0f,
    animationSpec = infiniteRepeatable(
      animation = tween(1400, easing = LinearEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "beaconPulseAlpha"
  )

  Column(
    modifier = modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    Box(
      modifier = Modifier
        .size(240.dp)
        .graphicsLayer {
          val s = entranceScale.value
          scaleX = s
          scaleY = s
          alpha = entranceAlpha.value
        }
        .pointerInput(Unit) {
          awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            hapticHelper.click()
            val center = Offset(size.width / 2f, size.height / 2f)
            var isDragging = false
            var prevPos = down.position

            do {
              val event = awaitPointerEvent()
              val dragEvent = event.changes.firstOrNull { it.id == down.id } ?: break
              if (dragEvent.pressed) {
                val currentPos = dragEvent.position
                val distance = (currentPos - down.position).getDistance()
                if (distance > 10f) {
                  isDragging = true
                  dragEvent.consume()
                  val angle1 = atan2(prevPos.y - center.y, prevPos.x - center.x)
                  val angle2 = atan2(currentPos.y - center.y, currentPos.x - center.x)
                  val deltaDeg = (angle2 - angle1) * 180f / PI.toFloat()
                  prevPos = currentPos

                  val newAngle = dragAngleAnim.value + deltaDeg
                  coroutineScope.launch {
                    dragAngleAnim.snapTo(newAngle)

                    // Pure tactile physical tick on the dialer graduation marks
                    val currentTick = kotlin.math.floor(newAngle / 7.5f).toInt()
                    if (currentTick != lastTickIndex) {
                      lastTickIndex = currentTick
                      hapticHelper.tick()
                    }
                  }
                }
              } else {
                // Pointer up / released
                if (isDragging) {
                  hapticHelper.click()
                  coroutineScope.launch {
                    dragAngleAnim.animateTo(
                      targetValue = 0f,
                      animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                      )
                    )
                    hapticHelper.heavyClick()
                  }
                } else {
                  // Direct touch / tap on the rotating circle dial (silent spring bounce, no touch sound)
                  coroutineScope.launch {
                    val tapAngle = atan2(down.position.y - center.y, down.position.x - center.x) * 180f / PI.toFloat()
                    val targetImpulse = if (tapAngle >= 0) 36f else -36f
                    dragAngleAnim.animateTo(
                      targetValue = targetImpulse,
                      animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium)
                    )
                    hapticHelper.tick()
                    dragAngleAnim.animateTo(
                      targetValue = 0f,
                      animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
                    )
                    hapticHelper.heavyClick()
                  }
                }
                break
              }
            } while (event.changes.any { it.pressed })
          }
        },
      contentAlignment = Alignment.Center
    ) {
      Spacer(
        modifier = Modifier
          .fillMaxSize()
          .drawWithCache {
            val w = size.width
            val h = size.height
            val center = Offset(w / 2f, h / 2f)
            val outerRadius = w / 2f - 16.dp.toPx()
            val arcStrokeWidth = 12.dp.toPx()
            val tickStartRadius = outerRadius + 4.dp.toPx()
            val cardinalLen = 9.dp.toPx()
            val semiMajorLen = 6.5.dp.toPx()
            val minorLen = 4.dp.toPx()
            val cardinalStroke = 2.dp.toPx()
            val minorStroke = 1.2.dp.toPx()
            val cardinalColor = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
            val semiMajorColor = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569)
            val minorColor = if (isDark) Color(0xFF64748B).copy(alpha = 0.5f) else Color(0xFF94A3B8).copy(alpha = 0.6f)
            val trackBgColor = if (isDark) Color(0xFF1E293B).copy(alpha = 0.65f) else Color(0xFFE2E8F0)
            val arcStroke = Stroke(width = arcStrokeWidth, cap = StrokeCap.Round)
            val arcTopLeft = Offset(center.x - outerRadius, center.y - outerRadius)
            val arcDiameterSize = Size(outerRadius * 2f, outerRadius * 2f)
            val sweepBrush = Brush.sweepGradient(
              listOf(
                Color(0xFF38BDF8),
                Color(0xFF818CF8),
                Color(0xFF34D399),
                Color(0xFF38BDF8)
              ),
              center = center
            )

            onDrawBehind {
              // 1. 48-Tick Chronograph Mechanical Bezel Graduations
              val totalTicks = 48
              val baseAngle = dragAngleAnim.value + entranceRotation.value

              for (i in 0 until totalTicks) {
                val tickAngleDeg = (i * (360f / totalTicks) + baseAngle - 90f)
                val rad = tickAngleDeg * PI.toFloat() / 180f
                val cosR = cos(rad)
                val sinR = sin(rad)

                val isCardinal = i % 12 == 0 // 12, 3, 6, 9 o'clock marks
                val isSemiMajor = i % 4 == 0  // Hourly graduation marks

                val tickLen = when {
                  isCardinal -> cardinalLen
                  isSemiMajor -> semiMajorLen
                  else -> minorLen
                }

                val tickColor = when {
                  isCardinal -> cardinalColor
                  isSemiMajor -> semiMajorColor
                  else -> minorColor
                }

                val startX = center.x + tickStartRadius * cosR
                val startY = center.y + tickStartRadius * sinR
                val endX = center.x + (tickStartRadius + tickLen) * cosR
                val endY = center.y + (tickStartRadius + tickLen) * sinR

                drawLine(
                  color = tickColor,
                  start = Offset(startX, startY),
                  end = Offset(endX, endY),
                  strokeWidth = if (isCardinal) cardinalStroke else minorStroke,
                  cap = StrokeCap.Round
                )
              }

              // 2. Background Track Arc
              drawCircle(
                color = trackBgColor,
                radius = outerRadius,
                center = center,
                style = arcStroke
              )

              // 3. Swept Progress Arc
              val sweepAngle = (360f * entranceArcProgress.value).coerceIn(0f, 360f)
              if (sweepAngle > 0f) {
                drawArc(
                  brush = sweepBrush,
                  startAngle = -90f + baseAngle,
                  sweepAngle = sweepAngle,
                  useCenter = false,
                  topLeft = arcTopLeft,
                  size = arcDiameterSize,
                  style = arcStroke
                )

                // 4. Bioluminescent Glowing Beacon at Tip
                val tipAngleRad = (sweepAngle - 90f + baseAngle) * PI.toFloat() / 180f
                val tipX = center.x + outerRadius * cos(tipAngleRad)
                val tipY = center.y + outerRadius * sin(tipAngleRad)

                drawCircle(
                  color = Color(0xFF38BDF8),
                  alpha = 0.35f * beaconGlowState.value,
                  radius = arcStrokeWidth * 1.4f,
                  center = Offset(tipX, tipY)
                )
                drawCircle(
                  color = Color.White,
                  radius = arcStrokeWidth * 0.45f,
                  center = Offset(tipX, tipY)
                )
              }
            }
          }
      )

      // Frosted Center Hub with interactive tactile spring compression & rotation impulse
      Box(
        modifier = Modifier
          .size(140.dp)
          .shadow(12.dp, CircleShape, spotColor = Color(0x350284C7))
          .clip(CircleShape)
          .background(if (isDark) Color(0xFF0F172A).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.90f))
          .border(0.5.dp, Color.White.copy(alpha = if (isDark) 0.25f else 0.8f), CircleShape)
          .tactileGlassPress {
            hapticHelper.click()
            coroutineScope.launch {
              dragAngleAnim.animateTo(
                targetValue = dragAngleAnim.value + 45f,
                animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium)
              )
              hapticHelper.tick()
              dragAngleAnim.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
              )
              hapticHelper.heavyClick()
            }
          },
        contentAlignment = Alignment.Center
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = "OVERALL PROGRESS",
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDark) Color(0xFF94A3B8) else TextSecondary,
            letterSpacing = 1.2.sp
          )
          ChronographPercentReadout(
            entranceArcProgress = entranceArcProgress,
            isDark = isDark
          )
          Text(
            text = "${stats.masteredNodes}/${stats.totalNodes} Chapters",
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = if (isDark) Color(0xFFCBD5E1) else TextSecondary
          )
        }
      }
    }
  }
}

@Composable
private fun ChronographPercentReadout(
  entranceArcProgress: Animatable<Float, *>,
  isDark: Boolean
) {
  val percentInt by remember {
    derivedStateOf { (entranceArcProgress.value * 100).toInt() }
  }
  Row(verticalAlignment = Alignment.Bottom) {
    Text(
      text = "$percentInt",
      fontSize = 38.sp,
      fontWeight = FontWeight.Light,
      color = if (isDark) Color(0xFFF8FAFC) else TextPrimary,
      letterSpacing = (-1).sp
    )
    Text(
      text = "%",
      fontSize = 18.sp,
      fontWeight = FontWeight.SemiBold,
      color = Color(0xFF38BDF8),
      modifier = Modifier.padding(bottom = 6.dp)
    )
  }
}

@Composable
private fun SubjectOverviewCard(
  track: SkillTrack,
  stat: TrackStat,
  isDark: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val trackColor = Color(track.colorHex)
  val pctInt = (stat.progressPercent * 100).toInt()
  val icon = when (track) {
    SkillTrack.PHYSICS -> Icons.Filled.Science
    SkillTrack.CHEMISTRY -> Icons.Filled.Biotech
    SkillTrack.MATHEMATICS -> Icons.Filled.Calculate
  }

  WaterBox(
    shape = GlassShapes.CardMedium,
    modifier = modifier
      .fillMaxWidth()
      .tactileGlassPress { onClick() }
      .testTag("subject_card_${track.name.lowercase()}")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(18.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f)
        ) {
          // Circular Subject Icon Badge
          Box(
            modifier = Modifier
              .size(46.dp)
              .clip(CircleShape)
              .background(trackColor.copy(alpha = if (isDark) 0.22f else 0.14f))
              .border(0.8.dp, trackColor.copy(alpha = 0.5f), CircleShape),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = icon,
              contentDescription = null,
              tint = trackColor,
              modifier = Modifier.size(24.dp)
            )
          }

          Spacer(modifier = Modifier.width(14.dp))

          Column {
            Text(
              text = track.displayName,
              fontSize = 18.sp,
              fontWeight = FontWeight.Bold,
              color = if (isDark) DarkTextPrimary else TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = track.description,
              fontSize = 11.sp,
              color = if (isDark) Color(0xFF94A3B8) else TextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        // Percentage Badge
        Box(
          modifier = Modifier
            .clip(CircleShape)
            .background(trackColor.copy(alpha = if (isDark) 0.20f else 0.12f))
            .border(0.5.dp, trackColor.copy(alpha = 0.40f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
          Text(
            text = "$pctInt%",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = trackColor
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Simple Linear Progress Bar
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(6.dp)
          .clip(CircleShape)
          .background(if (isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0))
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth(stat.progressPercent.coerceIn(0.01f, 1f))
            .fillMaxHeight()
            .clip(CircleShape)
            .background(trackColor)
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Bottom Row: Simple Chapter & Question Stats (No points)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = "${stat.masteredNodes}/${stat.totalNodes} Chapters Done",
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = if (isDark) Color(0xFF94A3B8) else TextSecondary
          )
          Text(
            text = "•",
            fontSize = 11.sp,
            color = if (isDark) Color(0xFF475569) else Color(0xFFCBD5E1)
          )
          Text(
            text = "${stat.totalProblems} Questions",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = trackColor
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = "Open",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = trackColor
          )
          Spacer(modifier = Modifier.width(3.dp))
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = trackColor,
            modifier = Modifier.size(12.dp)
          )
        }
      }
    }
  }
}

@Composable
private fun SubjectDetailHeaderCard(
  track: SkillTrack,
  stat: TrackStat,
  isDark: Boolean,
  modifier: Modifier = Modifier
) {
  val trackColor = Color(track.colorHex)
  val pctInt = (stat.progressPercent * 100).toInt()
  val icon = when (track) {
    SkillTrack.PHYSICS -> Icons.Filled.Science
    SkillTrack.CHEMISTRY -> Icons.Filled.Biotech
    SkillTrack.MATHEMATICS -> Icons.Filled.Calculate
  }

  WaterBox(
    shape = GlassShapes.CardMedium,
    modifier = modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(18.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f)
        ) {
          Box(
            modifier = Modifier
              .size(44.dp)
              .clip(CircleShape)
              .background(trackColor.copy(alpha = if (isDark) 0.25f else 0.15f))
              .border(0.8.dp, trackColor.copy(alpha = 0.5f), CircleShape),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = icon,
              contentDescription = null,
              tint = trackColor,
              modifier = Modifier.size(22.dp)
            )
          }
          Spacer(modifier = Modifier.width(14.dp))
          Column {
            Text(
              text = "${track.displayName} Chapters",
              fontSize = 18.sp,
              fontWeight = FontWeight.Bold,
              color = if (isDark) DarkTextPrimary else TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "${stat.masteredNodes}/${stat.totalNodes} Completed  •  ${stat.totalProblems} Questions",
              fontSize = 12.sp,
              color = if (isDark) Color(0xFF94A3B8) else TextSecondary
            )
          }
        }

        Box(
          modifier = Modifier
            .clip(CircleShape)
            .background(trackColor.copy(alpha = if (isDark) 0.22f else 0.14f))
            .border(0.5.dp, trackColor.copy(alpha = 0.45f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
          Text(
            text = "$pctInt%",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = trackColor
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Linear progress bar
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(6.dp)
          .clip(CircleShape)
          .background(if (isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0))
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth(stat.progressPercent.coerceIn(0.01f, 1f))
            .fillMaxHeight()
            .clip(CircleShape)
            .background(trackColor)
        )
      }
    }
  }
}

@Composable
private fun MinimalMasteryNodeCard(
  node: MasteryNode,
  isDark: Boolean,
  onClick: () -> Unit,
  onAddQuickQuestion: () -> Unit,
  modifier: Modifier = Modifier
) {
  val trackColor = Color(node.track.colorHex)

  WaterBox(
    shape = GlassShapes.CardMedium,
    modifier = modifier
      .fillMaxWidth()
      .tactileGlassPress { onClick() }
      .testTag("node_card_${node.id}")
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      // Left: Subject Color Indicator Bar
      Box(
        modifier = Modifier
          .width(4.dp)
          .height(40.dp)
          .clip(GlassShapes.MicroBadge)
          .background(trackColor)
      )

      Spacer(modifier = Modifier.width(12.dp))

      // Center: Chapter Title, Checkpoints, and Questions Solved
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = node.title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDark) DarkTextPrimary else TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
          )

          if (node.isPriority) {
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
              imageVector = Icons.Filled.Star,
              contentDescription = "Important",
              tint = Color(0xFFF59E0B),
              modifier = Modifier.size(14.dp)
            )
          }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Clean Subtitle: 4 Study Checkpoints + Questions Solved
        Row(verticalAlignment = Alignment.CenterVertically) {
          // 4 Checkpoint Dots: Theory, Notes, DPP, PYQs
          listOf(node.lecturesDone, node.notesDone, node.labDone, node.advancedDone).forEach { isDone ->
            Box(
              modifier = Modifier
                .padding(end = 4.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(if (isDone) trackColor else (if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1)))
            )
          }

          Text(
            text = "${node.completedMilestonesCount}/4 Steps",
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = if (isDark) Color(0xFF94A3B8) else TextSecondary
          )

          Text(
            text = "  •  ",
            fontSize = 11.sp,
            color = if (isDark) Color(0xFF64748B) else Color(0xFFCBD5E1)
          )

          Text(
            text = "${node.questionsSolved} Questions",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = trackColor
          )
        }
      }

      Spacer(modifier = Modifier.width(10.dp))

      // Right: Simple +1 Question optical pill
      Box(
        modifier = Modifier
          .clip(GlassShapes.Badge)
          .background(trackColor.copy(alpha = if (isDark) 0.18f else 0.12f))
          .border(0.5.dp, trackColor.copy(alpha = 0.35f), GlassShapes.Badge)
          .tactileGlassPress { onAddQuickQuestion() }
          .padding(horizontal = 10.dp, vertical = 6.dp)
      ) {
        Text(
          text = "+1 Q",
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          color = trackColor
        )
      }
    }
  }
}

@Composable
private fun AddCustomTopicDialog(
  onDismiss: () -> Unit,
  onConfirm: (title: String, track: SkillTrack, isCore: Boolean) -> Unit
) {
  val hapticHelper = rememberHapticFeedbackHelper()
  var title by remember { mutableStateOf("") }
  var selectedTrack by remember { mutableStateOf(SkillTrack.PHYSICS) }
  var isCore by remember { mutableStateOf(true) }

  AlertDialog(
    onDismissRequest = {
      hapticHelper.click()
      onDismiss()
    },
    title = { Text("Add Custom JEE Chapter") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Chapter Title") },
          placeholder = { Text("e.g., Optical Instruments, Coordination Compounds") },
          modifier = Modifier.fillMaxWidth()
        )

        Text("Select Subject:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf(SkillTrack.PHYSICS, SkillTrack.CHEMISTRY, SkillTrack.MATHEMATICS).forEach { track ->
            item {
              val isSelected = selectedTrack == track
              Box(
                modifier = Modifier
                  .clip(GlassShapes.Badge)
                  .background(if (isSelected) Color(track.colorHex) else Color.Transparent)
                  .border(1.dp, Color(track.colorHex), GlassShapes.Badge)
                  .tactileGlassPress { selectedTrack = track }
                  .padding(horizontal = 10.dp, vertical = 6.dp)
              ) {
                Text(
                  text = track.displayName,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  color = if (isSelected) Color.White else Color(track.colorHex)
                )
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text("Pin as High-Yield / Priority", fontSize = 13.sp)
          Switch(
            checked = isCore,
            onCheckedChange = {
              hapticHelper.click()
              isCore = it
            },
            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF38BDF8))
          )
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = {
          hapticHelper.heavyClick()
          if (title.isNotBlank()) {
            onConfirm(title, selectedTrack, isCore)
          }
        }
      ) {
        Text("Add Chapter")
      }
    },
    dismissButton = {
      TextButton(onClick = {
        hapticHelper.click()
        onDismiss()
      }) {
        Text("Cancel")
      }
    }
  )
}

// Backward compatibility wrapper for any existing reference
@Composable
fun JeeTrackerScreen(
  viewModel: MasteryTrackerViewModel,
  onScheduleSprintTask: (MasteryNode) -> Unit = {},
  onOpenBackup: () -> Unit = {},
  modifier: Modifier = Modifier
) {
  MasteryTrackerScreen(
    viewModel = viewModel,
    onScheduleSprintTask = onScheduleSprintTask,
    onOpenBackup = onOpenBackup,
    modifier = modifier
  )
}



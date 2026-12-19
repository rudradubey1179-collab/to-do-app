package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.TaskPriority
import com.example.ui.glass.GlassShapes
import com.example.ui.glass.LiquidAtmosphericBackground
import com.example.ui.glass.LiquidGlassRole
import com.example.ui.glass.LiquidGlassSurface
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentPurple
import com.example.ui.theme.DarkTextPrimary
import com.example.ui.theme.PriorityHigh
import com.example.ui.theme.PriorityLow
import com.example.ui.theme.PriorityMedium
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.util.rememberHapticFeedbackHelper
import kotlinx.coroutines.launch

private val TactilePressSpringSpec = spring<Float>(
  dampingRatio = 0.80f,
  stiffness = Spring.StiffnessMedium
)

private val TactileGlassSpringSpec = spring<Float>(
  dampingRatio = 0.78f,
  stiffness = Spring.StiffnessMedium
)

/**
 * Spring-driven tactile press modifier with deferred GPU RenderNode transforms.
 */
fun Modifier.tactilePress(
  scaleDown: Float = 0.97f,
  enableHaptics: Boolean = false,
  onClick: (() -> Unit)? = null
): Modifier = composed {
  val hapticHelper = rememberHapticFeedbackHelper()
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()

  if (enableHaptics) {
    LaunchedEffect(isPressed) {
      if (isPressed) {
        hapticHelper.click()
      }
    }
  }

  val scaleState = animateFloatAsState(
    targetValue = if (isPressed) scaleDown else 1f,
    animationSpec = TactilePressSpringSpec,
    label = "tactilePressScale"
  )

  this
    .graphicsLayer {
      val s = scaleState.value
      scaleX = s
      scaleY = s
    }
    .then(
      if (onClick != null) {
        Modifier.clickable(
          interactionSource = interactionSource,
          indication = null,
          onClick = onClick
        )
      } else {
        Modifier
      }
    )
}

/**
 * Scale-only tactile press modifier for components with internal clickable handlers.
 */
fun Modifier.tactilePressScale(
  interactionSource: MutableInteractionSource,
  scaleDown: Float = 0.97f,
  enableHaptics: Boolean = false
): Modifier = composed {
  val hapticHelper = rememberHapticFeedbackHelper()
  val isPressed by interactionSource.collectIsPressedAsState()

  if (enableHaptics) {
    LaunchedEffect(isPressed) {
      if (isPressed) {
        hapticHelper.click()
      }
    }
  }

  val scaleState = animateFloatAsState(
    targetValue = if (isPressed) scaleDown else 1f,
    animationSpec = TactilePressSpringSpec,
    label = "tactilePressScaleOnly"
  )

  this.graphicsLayer {
    val s = scaleState.value
    scaleX = s
    scaleY = s
  }
}

/**
 * Optical Liquid Glass tactile spring press modifier.
 */
fun Modifier.tactileGlassPress(
  scaleDown: Float = 0.97f,
  enableHaptics: Boolean = false,
  onClick: (() -> Unit)? = null
): Modifier = composed {
  val hapticHelper = rememberHapticFeedbackHelper()
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()

  if (enableHaptics) {
    LaunchedEffect(isPressed) {
      if (isPressed) {
        hapticHelper.click()
      }
    }
  }

  val scaleState = animateFloatAsState(
    targetValue = if (isPressed) scaleDown else 1f,
    animationSpec = TactileGlassSpringSpec,
    label = "tactileGlassPressScale"
  )

  this
    .graphicsLayer {
      val s = scaleState.value
      scaleX = s
      scaleY = s
    }
    .then(
      if (onClick != null) {
        Modifier.clickable(
          interactionSource = interactionSource,
          indication = null,
          onClick = onClick
        )
      } else {
        Modifier
      }
    )
}

/**
 * Atmospheric background delegating to [LiquidAtmosphericBackground] for scroll-coupled
 * optical depth and clean separated atmosphere-layer caching.
 */
@Composable
fun AtmosphericBackground(
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit
) {
  LiquidAtmosphericBackground(
    modifier = modifier,
    content = content
  )
}

/**
 * Optical Liquid Glass container featuring continuous G2 superellipse curvature,
 * curvature-dependent rim refraction on API 33+, and directional Fresnel catchlights.
 */
@Composable
fun WaterBox(
  modifier: Modifier = Modifier,
  shape: Shape = GlassShapes.CardMedium,
  role: LiquidGlassRole = LiquidGlassRole.CONTENT_CARD,
  backgroundColor: Color? = null,
  borderColor: Color? = null,
  waterGlowColor: Color? = null,
  shadowElevation: Dp = 6.dp,
  content: @Composable BoxScope.() -> Unit
) {
  LiquidGlassSurface(
    modifier = modifier,
    shape = shape,
    role = role,
    backgroundColor = backgroundColor,
    borderColor = borderColor,
    waterGlowColor = waterGlowColor,
    shadowElevation = shadowElevation,
    content = content
  )
}

/**
 * Alias for [WaterBox] preserving clean minimal glassmorphic styling everywhere.
 */
@Composable
fun GlassBox(
  modifier: Modifier = Modifier,
  shape: Shape = GlassShapes.CardLarge,
  role: LiquidGlassRole = LiquidGlassRole.CONTENT_CARD,
  backgroundColor: Color? = null,
  borderColor: Color? = null,
  content: @Composable BoxScope.() -> Unit
) {
  WaterBox(
    modifier = modifier,
    shape = shape,
    role = role,
    backgroundColor = backgroundColor,
    borderColor = borderColor,
    content = content
  )
}

/**
 * Circular optical completion ring rendered on GPU canvas with cached brushes.
 */
@Composable
fun GlassCircularProgress(
  progress: Float,
  modifier: Modifier = Modifier,
  strokeWidth: Dp = 10.dp,
  centerContent: @Composable () -> Unit = {}
) {
  val isDark = isSystemInDarkTheme()
  val animatedProgressState = animateFloatAsState(
    targetValue = progress.coerceIn(0f, 1f),
    animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
    label = "progressAnim"
  )

  Box(
    modifier = modifier,
    contentAlignment = Alignment.Center
  ) {
    Spacer(
      modifier = Modifier
        .fillMaxSize()
        .drawWithCache {
          val strokePx = strokeWidth.toPx()
          val arcSize = (size.minDimension - strokePx).coerceAtLeast(1f)
          val topLeft = Offset(
            (size.width - arcSize) / 2f,
            (size.height - arcSize) / 2f
          )
          val arcRectSize = Size(arcSize, arcSize)
          val strokeStyle = Stroke(width = strokePx, cap = StrokeCap.Round)
          val trackColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE2E8F0).copy(alpha = 0.7f)
          val sweepBrush = Brush.linearGradient(
            colors = listOf(AccentCyan, AccentPurple),
            start = topLeft,
            end = Offset(topLeft.x + arcSize, topLeft.y + arcSize)
          )

          onDrawBehind {
            drawArc(
              color = trackColor,
              startAngle = -90f,
              sweepAngle = 360f,
              useCenter = false,
              topLeft = topLeft,
              size = arcRectSize,
              style = strokeStyle
            )

            val currentProgress = animatedProgressState.value
            if (currentProgress > 0f) {
              drawArc(
                brush = sweepBrush,
                startAngle = -90f,
                sweepAngle = 360f * currentProgress,
                useCenter = false,
                topLeft = topLeft,
                size = arcRectSize,
                style = strokeStyle
              )
            }
          }
        }
    )

    centerContent()
  }
}

/**
 * Subtle edge dissolve gradient under the floating Liquid Glass dock.
 */
@Composable
fun BottomDissolveScrim(
  modifier: Modifier = Modifier
) {
  val isDark = isSystemInDarkTheme()
  val baseColor = if (isDark) Color(0xFF070C16) else Color(0xFFEEF4FC)
  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(52.dp)
      .drawWithCache {
        val brush = Brush.verticalGradient(
          colors = listOf(
            Color.Transparent,
            baseColor.copy(alpha = 0.38f),
            baseColor.copy(alpha = 0.78f)
          )
        )
        onDrawBehind {
          drawRect(brush = brush)
        }
      }
  )
}

/**
 * Continuous-curvature Liquid Glass header bar with scroll-linked Dynamic Island compression
 * and live optical motion light coupling.
 */
@Composable
fun GlassHeaderBar(
  modifier: Modifier = Modifier,
  listState: LazyListState? = null,
  content: @Composable BoxScope.() -> Unit
) {
  LiquidGlassSurface(
    shape = GlassShapes.HeaderCapsule,
    role = LiquidGlassRole.HEADER_CAPSULE,
    shadowElevation = 12.dp,
    modifier = modifier
      .fillMaxWidth()
      .graphicsLayer {
        if (listState != null) {
          val maxScrollPx = 80.dp.toPx().coerceAtLeast(1f)
          val rawScrollPx = if (listState.firstVisibleItemIndex > 0) {
            maxScrollPx
          } else {
            listState.firstVisibleItemScrollOffset.toFloat().coerceIn(0f, maxScrollPx)
          }
          val fraction = (rawScrollPx / maxScrollPx).coerceIn(0f, 1f)
          val compressedScale = 1f - (0.03f * fraction)
          scaleX = compressedScale
          scaleY = compressedScale
          translationY = -4.dp.toPx() * fraction
        }
      }
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 10.dp),
      content = content
    )
  }
}

enum class NavTab(val title: String, val activeIcon: ImageVector, val inactiveIcon: ImageVector) {
  TODAY("Today", Icons.Filled.Today, Icons.Outlined.Today),
  FUTURE("Future", Icons.Filled.CalendarToday, Icons.Outlined.CalendarToday),
  JEE_TRACKER("JEE", Icons.Filled.School, Icons.Outlined.School),
  HISTORY("History", Icons.Filled.History, Icons.Outlined.History)
}

private val LiquidNavSpringSpec = spring<Float>(
  dampingRatio = 0.78f,
  stiffness = 380f
)

private val TabPressSpringSpec = spring<Float>(
  dampingRatio = 0.72f,
  stiffness = 500f
)

private val TabIconSpringSpec = spring<Float>(
  dampingRatio = 0.78f,
  stiffness = 400f
)

private val FabBumpySpringSpec = spring<Float>(
  dampingRatio = 0.36f,
  stiffness = 420f
)

private val CheckmarkBounceSpringSpec = spring<Float>(
  dampingRatio = Spring.DampingRatioMediumBouncy,
  stiffness = Spring.StiffnessMedium
)

/**
 * Floating minimal frosted glass pill dock + pure circular bumpy `+` Add button.
 */
@Composable
fun FloatingWaterNavBar(
  selectedTab: NavTab,
  onTabSelected: (NavTab) -> Unit,
  onAddClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val isDark = isSystemInDarkTheme()
  val tabs = remember { NavTab.values() }
  val targetIndex = selectedTab.ordinal
  val density = LocalDensity.current
  val coroutineScope = rememberCoroutineScope()

  val hapticHelper = rememberHapticFeedbackHelper()

  LaunchedEffect(targetIndex) {
    kotlinx.coroutines.delay(180)
    hapticHelper.tick()
  }

  val animatedIndexState = animateFloatAsState(
    targetValue = targetIndex.toFloat(),
    animationSpec = LiquidNavSpringSpec,
    label = "liquidTabOffset"
  )

  val fabInteractionSource = remember { MutableInteractionSource() }
  val isFabPressed by fabInteractionSource.collectIsPressedAsState()

  LaunchedEffect(isFabPressed) {
    if (isFabPressed) {
      hapticHelper.click()
    }
  }

  val fabPressScaleState = animateFloatAsState(
    targetValue = if (isFabPressed) 0.85f else 1f,
    animationSpec = FabBumpySpringSpec,
    label = "fabPressScale"
  )
  val fabClickBump = remember { Animatable(1f) }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .windowInsetsPadding(WindowInsets.navigationBars)
      .padding(horizontal = 16.dp, vertical = 10.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      // 1. Floating Translucent Frosted Glass Pill Dock (CircleShape ends, zero distortion)
      LiquidGlassSurface(
        shape = CircleShape,
        role = LiquidGlassRole.FLOATING_DOCK,
        shadowElevation = 10.dp,
        modifier = Modifier
          .weight(1f)
          .height(60.dp)
      ) {
        BoxWithConstraints(
          modifier = Modifier
            .fillMaxSize()
            .padding(5.dp)
        ) {
          val totalWidth = maxWidth
          val tabWidth = totalWidth / tabs.size
          val pillHeight = maxHeight
          val tabWidthPx = with(density) { tabWidth.toPx() }

          // 2. Smooth Spring Sliding Active Tab Pill (CircleShape)
          LiquidGlassSurface(
            shape = CircleShape,
            role = LiquidGlassRole.ACTIVE_LENS,
            shadowElevation = 2.dp,
            modifier = Modifier
              .width(tabWidth)
              .height(pillHeight)
              .padding(horizontal = 2.dp)
              .graphicsLayer {
                translationX = tabWidthPx * animatedIndexState.value
              }
          ) {}

          // 3. Tab Items Layer
          Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
          ) {
            tabs.forEach { tab ->
              val isSelected = tab == selectedTab
              val interactionSource = remember { MutableInteractionSource() }
              val isPressed by interactionSource.collectIsPressedAsState()

              LaunchedEffect(isPressed) {
                if (isPressed) {
                  hapticHelper.click()
                }
              }

              val pressScaleState = animateFloatAsState(
                targetValue = if (isPressed) 0.94f else 1f,
                animationSpec = TabPressSpringSpec,
                label = "tabPressScale"
              )

              val iconScaleState = animateFloatAsState(
                targetValue = if (isSelected) 1.06f else 1f,
                animationSpec = TabIconSpringSpec,
                label = "iconScale"
              )

              Box(
                modifier = Modifier
                  .weight(1f)
                  .fillMaxHeight()
                  .testTag("nav_tab_${tab.name.lowercase()}")
                  .clip(CircleShape)
                  .graphicsLayer {
                    val ps = pressScaleState.value
                    scaleX = ps
                    scaleY = ps
                  }
                  .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = { onTabSelected(tab) }
                  ),
                contentAlignment = Alignment.Center
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.Center
                ) {
                  Icon(
                    imageVector = if (isSelected) tab.activeIcon else tab.inactiveIcon,
                    contentDescription = tab.title,
                    tint = when {
                      isSelected -> if (isDark) Color.White else Color(0xFF0F172A)
                      isDark -> Color(0xFFCBD5E1)
                      else -> Color(0xFF475569)
                    },
                    modifier = Modifier
                      .size(20.dp)
                      .graphicsLayer {
                        val isc = iconScaleState.value
                        scaleX = isc
                        scaleY = isc
                      }
                  )

                  AnimatedVisibility(
                    visible = isSelected,
                    enter = fadeIn(tween(140)) + expandHorizontally(spring(0.82f, 400f)),
                    exit = fadeOut(tween(110)) + shrinkHorizontally(spring(0.82f, 400f))
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Spacer(modifier = Modifier.width(6.dp))
                      Text(
                        text = tab.title,
                        color = if (isDark) Color.White else Color(0xFF0F172A),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        style = TextStyle(
                          shadow = if (isDark) {
                            Shadow(
                              color = Color(0x45000000),
                              offset = Offset(0f, 1.5f),
                              blurRadius = 3f
                            )
                          } else null
                        )
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.width(12.dp))

      // 4. Bumpy Circular Blue Add Button (+)
      LiquidGlassSurface(
        shape = CircleShape,
        role = LiquidGlassRole.FLOATING_DOCK,
        backgroundColor = Color(0xFF2563EB),
        borderColor = Color.White.copy(alpha = 0.68f),
        waterGlowColor = Color(0xFF38BDF8).copy(alpha = 0.65f),
        shadowElevation = 12.dp,
        modifier = Modifier
          .testTag("fab_add_task")
          .size(60.dp)
          .graphicsLayer {
            val fs = fabPressScaleState.value * fabClickBump.value
            scaleX = fs
            scaleY = fs
          }
          .clickable(
            interactionSource = fabInteractionSource,
            indication = null,
            onClick = {
              hapticHelper.click()
              coroutineScope.launch {
                fabClickBump.snapTo(1.14f)
                fabClickBump.animateTo(
                  targetValue = 1f,
                  animationSpec = spring(
                    dampingRatio = 0.34f,
                    stiffness = 380f
                  )
                )
              }
              onAddClick()
            }
          )
      ) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(
                  Color(0xFF3B82F6),
                  Color(0xFF2563EB)
                )
              )
            ),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = "Add Task",
            tint = Color.White,
            modifier = Modifier.size(28.dp)
          )
        }
      }
    }
  }
}

@Composable
fun FloatingGlassNavBar(
  selectedTab: NavTab,
  onTabSelected: (NavTab) -> Unit,
  onAddClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  FloatingWaterNavBar(
    selectedTab = selectedTab,
    onTabSelected = onTabSelected,
    onAddClick = onAddClick,
    modifier = modifier
  )
}

/**
 * Continuous-curvature optical segmented filter with elastic spring-sliding glass lens.
 */
@Composable
fun <T : Enum<T>> WaterSegmentedFilter(
  items: List<T>,
  selectedItem: T,
  onItemSelected: (T) -> Unit,
  itemLabel: (T) -> String,
  modifier: Modifier = Modifier,
  badgeText: ((T) -> String)? = null
) {
  val isDark = isSystemInDarkTheme()
  val targetIndex = items.indexOf(selectedItem).coerceAtLeast(0)
  val density = LocalDensity.current

  val hapticHelper = rememberHapticFeedbackHelper()

  LaunchedEffect(targetIndex) {
    kotlinx.coroutines.delay(180)
    hapticHelper.tick()
  }

  val animatedIndexState = animateFloatAsState(
    targetValue = targetIndex.toFloat(),
    animationSpec = LiquidNavSpringSpec,
    label = "waterSegmentSlide"
  )

  WaterBox(
    modifier = modifier.height(38.dp),
    shape = CircleShape,
    role = LiquidGlassRole.CONTENT_CARD,
    shadowElevation = 4.dp
  ) {
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .padding(3.dp)
    ) {
      val segmentWidth = maxWidth / items.size
      val segmentWidthPx = with(density) { segmentWidth.toPx() }

      LiquidGlassSurface(
        shape = CircleShape,
        role = LiquidGlassRole.ACCENT_LENS,
        backgroundColor = if (isDark) Color(0xFF0284C7).copy(alpha = 0.88f) else Color(0xFF0F172A).copy(alpha = 0.90f),
        borderColor = Color.White.copy(alpha = 0.55f),
        shadowElevation = 2.dp,
        modifier = Modifier
          .width(segmentWidth)
          .fillMaxHeight()
          .graphicsLayer {
            translationX = segmentWidthPx * animatedIndexState.value
          }
      ) {}

      Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        items.forEach { item ->
          val isSelected = item == selectedItem
          val label = itemLabel(item)
          val badge = badgeText?.invoke(item)
          val fullText = if (badge != null) "$label ($badge)" else label

          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight()
              .testTag("filter_${item.name.lowercase()}")
              .clip(CircleShape)
              .tactilePress { onItemSelected(item) }
              .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = fullText,
              fontSize = 12.sp,
              fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
              color = if (isSelected) Color.White else (if (isDark) Color(0xFFCBD5E1) else TextSecondary),
              maxLines = 1,
              softWrap = false
            )
          }
        }
      }
    }
  }
}

/**
 * Optical Liquid Glass task card with continuous squircle curvature, spring feedback, and crisp contrast.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun TaskGlassCard(
  task: com.example.data.model.Task,
  onToggleComplete: () -> Unit,
  onDelete: () -> Unit,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  onToggleStar: (() -> Unit)? = null,
  onStartFocus: (() -> Unit)? = null,
  onOpenDetail: (() -> Unit)? = null
) {
  val isDark = isSystemInDarkTheme()
  val subtasks = task.subtaskList
  val hapticHelper = rememberHapticFeedbackHelper()

  val priorityColor = when (task.priority) {
    TaskPriority.HIGH.name -> PriorityHigh
    TaskPriority.MEDIUM.name -> PriorityMedium
    else -> PriorityLow
  }

  val cardBg = if (task.isCompleted) {
    if (isDark) Color(0xFF152033).copy(alpha = 0.44f) else Color.White.copy(alpha = 0.48f)
  } else {
    null
  }

  val checkmarkSpringScaleState = animateFloatAsState(
    targetValue = if (task.isCompleted) 1f else 0.85f,
    animationSpec = CheckmarkBounceSpringSpec,
    label = "checkmarkSpring"
  )

  val borderColor = if (task.isStarred) Color(0xFFF59E0B).copy(alpha = 0.72f) else null

  val formattedCategory = remember(task.category) {
    task.category.lowercase().replaceFirstChar { it.uppercase() }
  }

  LiquidGlassSurface(
    shape = GlassShapes.CardMedium,
    role = LiquidGlassRole.CONTENT_CARD,
    backgroundColor = cardBg,
    borderColor = borderColor,
    shadowElevation = 5.dp,
    modifier = modifier
      .testTag("task_card_${task.id}")
      .fillMaxWidth()
      .tactileGlassPress(onClick = onClick)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Box(
        modifier = Modifier
          .testTag("task_check_${task.id}")
          .size(26.dp)
          .clip(CircleShape)
          .background(if (task.isCompleted) AccentGreen else Color.Transparent)
          .border(
            width = 1.8.dp,
            color = if (task.isCompleted) AccentGreen else (if (isDark) Color(0xFF64748B) else Color(0xFF94A3B8)),
            shape = CircleShape
          )
          .tactilePress(scaleDown = 0.88f, onClick = onToggleComplete),
        contentAlignment = Alignment.Center
      ) {
        if (task.isCompleted) {
          Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = "Completed",
            tint = Color.White,
            modifier = Modifier
              .size(15.dp)
              .graphicsLayer {
                val cs = checkmarkSpringScaleState.value
                scaleX = cs
                scaleY = cs
              }
          )
        }
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(7.dp)
              .clip(CircleShape)
              .background(priorityColor)
          )
          Spacer(modifier = Modifier.width(7.dp))

          Text(
            text = task.title,
            style = MaterialTheme.typography.bodyLarge.copy(
              fontWeight = FontWeight.SemiBold,
              textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
            ),
            color = if (task.isCompleted) {
              if (isDark) Color(0xFF64748B) else TextTertiary
            } else {
              if (isDark) DarkTextPrimary else TextPrimary
            },
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
          )
        }

        if (task.description.isNotBlank()) {
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = task.description,
            style = MaterialTheme.typography.bodySmall,
            color = if (isDark) Color(0xFF94A3B8) else TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }

        Spacer(modifier = Modifier.height(8.dp))

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Box(
            modifier = Modifier
              .clip(CircleShape)
              .background(
                if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFFF1F5F9).copy(alpha = 0.90f)
              )
              .padding(horizontal = 9.dp, vertical = 3.dp)
          ) {
            Text(
              text = formattedCategory,
              fontSize = 11.sp,
              fontWeight = FontWeight.Medium,
              color = if (isDark) Color(0xFFE2E8F0) else Color(0xFF334155),
              maxLines = 1,
              softWrap = false
            )
          }

          if (!task.isCompleted) {
            val remMins = (task.focusRemainingSeconds + 59) / 60
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .clip(CircleShape)
                .background(
                  if (isDark) AccentCyan.copy(alpha = 0.18f) else Color(0xFFE0F2FE).copy(alpha = 0.92f)
                )
                .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
              Icon(
                imageVector = Icons.Filled.Timer,
                contentDescription = null,
                tint = if (isDark) AccentCyan else Color(0xFF0369A1),
                modifier = Modifier.size(11.dp)
              )
              Spacer(modifier = Modifier.width(3.dp))
              Text(
                text = "${remMins}m",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isDark) AccentCyan else Color(0xFF0369A1),
                maxLines = 1,
                softWrap = false
              )
            }
          }

          if (subtasks.isNotEmpty()) {
            val doneCount = task.completedSubtasksCount
            Box(
              modifier = Modifier
                .clip(CircleShape)
                .background(if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFFF1F5F9).copy(alpha = 0.90f))
                .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
              Text(
                text = "$doneCount/${subtasks.size}",
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = if (isDark) Color(0xFFCBD5E1) else TextSecondary,
                maxLines = 1,
                softWrap = false
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.width(6.dp))

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
      ) {
        if (onToggleStar != null) {
          IconButton(
            onClick = {
              hapticHelper.click()
              onToggleStar()
            },
            modifier = Modifier.size(30.dp)
          ) {
            Icon(
              imageVector = if (task.isStarred) Icons.Filled.Star else Icons.Outlined.StarBorder,
              contentDescription = "Toggle Star",
              tint = if (task.isStarred) Color(0xFFF59E0B) else (if (isDark) Color(0xFF64748B) else Color(0xFF94A3B8)),
              modifier = Modifier.size(17.dp)
            )
          }
        }

        if (onOpenDetail != null) {
          IconButton(
            onClick = {
              hapticHelper.click()
              onOpenDetail()
            },
            modifier = Modifier.size(30.dp)
          ) {
            Icon(
              imageVector = Icons.Outlined.Info,
              contentDescription = "Task Details",
              tint = if (isDark) Color(0xFF94A3B8) else TextTertiary,
              modifier = Modifier.size(17.dp)
            )
          }
        }

        IconButton(
          onClick = {
            hapticHelper.heavyClick()
            onDelete()
          },
          modifier = Modifier.size(30.dp)
        ) {
          Icon(
            imageVector = Icons.Filled.DeleteOutline,
            contentDescription = "Delete Task",
            tint = if (isDark) Color(0xFF64748B) else Color(0xFF94A3B8),
            modifier = Modifier.size(17.dp)
          )
        }
      }
    }
  }
}

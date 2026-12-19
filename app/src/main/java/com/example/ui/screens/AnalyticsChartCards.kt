package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.Task
import com.example.data.model.TaskCategory
import com.example.ui.glass.GlassShapes
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.roundToInt

private val WeekdayShortLabels = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

@Composable
fun CategoryDonutCard(
  mode: DonutTaskMode,
  range: DonutTimeRange,
  breakdown: DonutBreakdownData,
  palette: AnalyticsPalette,
  onSelectMode: (DonutTaskMode) -> Unit,
  onSelectRange: (DonutTimeRange) -> Unit,
  modifier: Modifier = Modifier
) {
  var modeMenuOpen by remember { mutableStateOf(false) }
  var rangeMenuOpen by remember { mutableStateOf(false) }
  var selectedCategory by remember(mode, range) { mutableStateOf<TaskCategory?>(null) }
  val activeSlice = remember(breakdown, selectedCategory) {
    selectedCategory?.let { sel -> breakdown.slices.find { it.category == sel } }
  }

  // Animatable read only inside draw phase -> zero Compose recompositions per animation frame
  val animProgress = remember { Animatable(if (breakdown.totalCount > 0) 1f else 0f) }
  LaunchedEffect(mode, range, breakdown.totalCount) {
    if (breakdown.totalCount > 0) {
      animProgress.snapTo(0.15f)
      animProgress.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing))
    } else {
      animProgress.snapTo(0f)
    }
  }

  AnalyticsCardSurface(
    palette = palette,
    modifier = modifier.testTag("analytics_donut_card")
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Box {
        Row(
          modifier = Modifier
            .clip(CircleShape)
            .background(palette.iceTrack.copy(alpha = 0.65f))
            .clickable { modeMenuOpen = true }
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("analytics_donut_mode_selector"),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = mode.label,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary
          )
          Spacer(modifier = Modifier.width(4.dp))
          Icon(
            imageVector = Icons.Filled.KeyboardArrowDown,
            contentDescription = stringResource(R.string.analytics_select_task_mode_desc),
            tint = palette.textSecondary,
            modifier = Modifier.size(18.dp)
          )
        }
        DropdownMenu(
          expanded = modeMenuOpen,
          onDismissRequest = { modeMenuOpen = false }
        ) {
          DonutTaskMode.entries.forEach { option ->
            DropdownMenuItem(
              text = {
                Text(
                  text = option.label,
                  fontWeight = if (option == mode) FontWeight.Bold else FontWeight.Normal,
                  color = if (option == mode) palette.accentBlue else palette.textPrimary
                )
              },
              onClick = {
                modeMenuOpen = false
                onSelectMode(option)
              }
            )
          }
        }
      }

      Box {
        Row(
          modifier = Modifier
            .clip(CircleShape)
            .background(palette.iceTrack.copy(alpha = 0.65f))
            .clickable { rangeMenuOpen = true }
            .padding(horizontal = 11.dp, vertical = 6.dp)
            .testTag("analytics_donut_range_selector"),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = range.label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = palette.textPrimary
          )
          Spacer(modifier = Modifier.width(2.dp))
          Icon(
            imageVector = Icons.Filled.KeyboardArrowDown,
            contentDescription = stringResource(R.string.analytics_select_time_range_desc),
            tint = palette.textSecondary,
            modifier = Modifier.size(16.dp)
          )
        }
        DropdownMenu(
          expanded = rangeMenuOpen,
          onDismissRequest = { rangeMenuOpen = false }
        ) {
          DonutTimeRange.entries.forEach { option ->
            DropdownMenuItem(
              text = {
                Text(
                  text = option.label,
                  fontWeight = if (option == range) FontWeight.Bold else FontWeight.Normal,
                  color = if (option == range) palette.accentBlue else palette.textPrimary
                )
              },
              onClick = {
                rangeMenuOpen = false
                onSelectRange(option)
              }
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(16.dp))

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Box(
        modifier = Modifier
          .padding(start = 6.dp)
          .size(120.dp)
          .pointerInput(breakdown.slices) {
            detectTapGestures { offset ->
              if (breakdown.totalCount <= 0 || breakdown.slices.isEmpty()) return@detectTapGestures
              val cx = size.width / 2f
              val cy = size.height / 2f
              val dx = offset.x - cx
              val dy = offset.y - cy
              val dist = hypot(dx, dy)
              val outerR = size.width / 2f
              val strokePx = 22.dp.toPx()
              val innerR = (outerR - strokePx * 1.35f).coerceAtLeast(0f)
              if (dist < innerR || dist > outerR) {
                selectedCategory = null
                return@detectTapGestures
              }
              var deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
              if (deg < 0f) deg += 360f
              var acc = 0f
              var hit: TaskCategory? = null
              for (slice in breakdown.slices) {
                val sweep = slice.fraction * 360f
                if (deg >= acc && deg <= acc + sweep) {
                  hit = slice.category
                  break
                }
                acc += sweep
              }
              selectedCategory = if (hit != null && selectedCategory == hit) null else hit
            }
          }
          .drawWithCache {
            val strokePx = 21.dp.toPx()
            val selStrokePx = 25.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val topLeft = Offset(inset, inset)
            val baseStroke = Stroke(width = strokePx)
            val sliceStroke = Stroke(width = strokePx, cap = StrokeCap.Butt)
            val selectedStroke = Stroke(width = selStrokePx, cap = StrokeCap.Butt)
            onDrawBehind {
              drawArc(
                color = palette.emptyRing,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = baseStroke
              )

              val progress = animProgress.value
              val activeCat = activeSlice?.category
              if (breakdown.totalCount > 0 && breakdown.slices.isNotEmpty() && progress > 0f) {
                val gapDeg = if (breakdown.slices.size > 1) 2.5f else 0f
                var startAngle = -90f
                for (slice in breakdown.slices) {
                  val rawSweep = (slice.fraction * 360f) * progress
                  val sweep = (rawSweep - gapDeg).coerceAtLeast(if (rawSweep > 0f) 2f else 0f)
                  val isSelected = activeCat == slice.category
                  val sliceAlpha = if (activeCat == null || isSelected) 1f else 0.28f
                  drawArc(
                    color = Color(slice.category.dotColorHex).copy(alpha = sliceAlpha),
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = if (isSelected) selectedStroke else sliceStroke
                  )
                  startAngle += rawSweep
                }
              }
            }
          },
        contentAlignment = Alignment.Center
      ) {
        if (breakdown.totalCount > 0) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (activeSlice != null) {
              val pct = (activeSlice.fraction * 100f).roundToInt()
              Text(
                text = "${activeSlice.count}",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
              )
              Text(
                text = "$pct%",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(activeSlice.category.dotColorHex)
              )
            } else {
              Text(
                text = breakdown.totalCount.toString(),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
              )
              Text(
                text = if (breakdown.totalCount == 1) "task" else "tasks",
                fontSize = 11.sp,
                color = palette.textSecondary
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.width(18.dp))

      Box(
        modifier = Modifier.weight(1f),
        contentAlignment = Alignment.Center
      ) {
        if (breakdown.totalCount == 0) {
          Text(
            text = if (mode == DonutTaskMode.COMPLETED) {
              stringResource(R.string.analytics_no_completed_tasks)
            } else {
              stringResource(R.string.analytics_no_pending_tasks)
            },
            fontSize = 14.sp,
            color = palette.textSecondary,
            textAlign = TextAlign.Center
          )
        } else {
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            breakdown.slices.forEach { slice ->
              val pct = (slice.fraction * 100f).roundToInt()
              val isSelected = activeSlice?.category == slice.category
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(GlassShapes.Badge)
                  .background(if (isSelected) palette.icePillBg.copy(alpha = 0.72f) else Color.Transparent)
                  .clickable {
                    selectedCategory = if (isSelected) null else slice.category
                  }
                  .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.weight(1f)
                ) {
                  Box(
                    modifier = Modifier
                      .size(9.dp)
                      .clip(CircleShape)
                      .background(Color(slice.category.dotColorHex))
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = slice.category.label,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "${slice.count} ($pct%)",
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = if (isSelected) palette.accentBlue else palette.textSecondary
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun DailyCompletedBarCard(
  data: WeeklyCompletedData,
  palette: AnalyticsPalette,
  onPrevWeek: () -> Unit,
  onNextWeek: () -> Unit,
  modifier: Modifier = Modifier,
  weekOffset: Int = 0,
  onResetWeek: (() -> Unit)? = null
) {
  var selectedDayIdx by remember(data.weekStart) { mutableStateOf<Int?>(null) }
  val selectedDateFormatter = remember { DateTimeFormatter.ofPattern("EEE, d MMM") }

  val maxCount = remember(data.dailyCounts) { data.dailyCounts.maxOrNull() ?: 0 }
  val yMax = remember(maxCount) {
    if (maxCount <= 16) 16 else (ceil(maxCount / 4.0).toInt() * 4)
  }
  val yTicks = remember(yMax) {
    listOf(yMax, (yMax * 3) / 4, yMax / 2, yMax / 4, 0)
  }

  val barAnim = remember { Animatable(1f) }
  LaunchedEffect(data.weekStart, data.totalCompleted) {
    barAnim.snapTo(0.2f)
    barAnim.animateTo(1f, animationSpec = tween(360, easing = FastOutSlowInEasing))
  }

  AnalyticsCardSurface(
    palette = palette,
    modifier = modifier.testTag("analytics_daily_completed_card")
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Text(
        text = stringResource(R.string.analytics_daily_completed),
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        color = palette.textPrimary
      )

      WeekRangeStepper(
        rangeLabel = data.rangeLabel,
        palette = palette,
        onPrev = onPrevWeek,
        onNext = onNextWeek,
        testTagPrefix = "daily_completed",
        isCurrentWeek = weekOffset == 0,
        onResetToday = onResetWeek
      )
    }

    Spacer(modifier = Modifier.height(6.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Text(
        text = if (data.totalCompleted == 0) {
          stringResource(R.string.analytics_quiet_schedule)
        } else {
          "Completed ${data.totalCompleted} ${if (data.totalCompleted == 1) "task" else "tasks"} this week."
        },
        fontSize = 13.sp,
        color = palette.textSecondary,
        modifier = Modifier.weight(1f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )

      selectedDayIdx?.let { idx ->
        val dayCount = data.dailyCounts.getOrElse(idx) { 0 }
        val dayLabel = data.dailyDates.getOrNull(idx)?.format(selectedDateFormatter)
          ?: WeekdayShortLabels[idx]
        Box(
          modifier = Modifier
            .padding(start = 8.dp)
            .clip(CircleShape)
            .background(palette.icePillBg)
            .clickable { selectedDayIdx = null }
            .padding(horizontal = 9.dp, vertical = 3.dp)
        ) {
          Text(
            text = "$dayLabel • $dayCount",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.accentBlue,
            maxLines = 1
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(14.dp))

    // Single GPU Canvas replaces 14+ nested Box nodes & 7 individual animators
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(194.dp)
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
          verticalAlignment = Alignment.Bottom
        ) {
          Column(
            modifier = Modifier
              .fillMaxHeight()
              .width(26.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.Start
          ) {
            yTicks.forEach { tick ->
              Text(
                text = tick.toString(),
                fontSize = 12.sp,
                color = palette.textSecondary
              )
            }
          }

          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight()
          ) {
            Spacer(
              modifier = Modifier
                .fillMaxSize()
                .pointerInput(data.weekStart) {
                  detectTapGestures { offset ->
                    val slotW = size.width / 7f
                    if (slotW > 0f) {
                      val idx = (offset.x / slotW).toInt().coerceIn(0, 6)
                      selectedDayIdx = if (selectedDayIdx == idx) null else idx
                    }
                  }
                }
                .drawWithCache {
                  val slotW = size.width / 7f
                  val barW = 14.dp.toPx().coerceAtMost(slotW * 0.52f)
                  val radius = CornerRadius(barW / 2f, barW / 2f)
                  val gridStrokePx = 1.dp.toPx()
                  val gridCount = 5
                  val fillBrush = Brush.verticalGradient(
                    colors = listOf(palette.accentBlue, palette.accentBlueDeep),
                    startY = 0f,
                    endY = size.height
                  )
                  val dimBrush = Brush.verticalGradient(
                    colors = listOf(
                      palette.accentBlue.copy(alpha = 0.36f),
                      palette.accentBlueDeep.copy(alpha = 0.36f)
                    ),
                    startY = 0f,
                    endY = size.height
                  )
                  onDrawBehind {
                    for (i in 0 until gridCount) {
                      val y = size.height * i / (gridCount - 1)
                      drawLine(
                        color = palette.gridLine,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = gridStrokePx
                      )
                    }

                    val progress = barAnim.value
                    val selIdx = selectedDayIdx
                    for (idx in 0..6) {
                      val left = slotW * idx + (slotW - barW) / 2f
                      val isSel = selIdx == idx
                      drawRoundRect(
                        color = if (isSel) palette.icePillBg else palette.iceTrack.copy(alpha = 0.72f),
                        topLeft = Offset(left, 0f),
                        size = Size(barW, size.height),
                        cornerRadius = radius
                      )

                      val count = data.dailyCounts.getOrElse(idx) { 0 }
                      if (count > 0 && progress > 0f) {
                        val ratio = ((count.toFloat() / yMax.toFloat()) * progress).coerceIn(0.05f, 1f)
                        val fillH = size.height * ratio
                        drawRoundRect(
                          brush = if (selIdx == null || isSel) fillBrush else dimBrush,
                          topLeft = Offset(left, size.height - fillH),
                          size = Size(barW, fillH),
                          cornerRadius = radius
                        )
                      }
                    }
                  }
                }
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 26.dp),
          horizontalArrangement = Arrangement.SpaceEvenly
        ) {
          WeekdayShortLabels.forEachIndexed { idx, dayLabel ->
            val isSelected = selectedDayIdx == idx
            Text(
              text = dayLabel,
              fontSize = 12.sp,
              fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
              color = if (isSelected) palette.accentBlue else palette.textSecondary,
              textAlign = TextAlign.Center,
              modifier = Modifier.weight(1f)
            )
          }
        }
      }

      if (data.totalCompleted == 0) {
        EmptyDataPill(
          text = stringResource(R.string.analytics_no_task_data),
          palette = palette,
          modifier = Modifier
            .align(Alignment.Center)
            .padding(start = 18.dp, bottom = 18.dp)
        )
      }
    }

    Spacer(modifier = Modifier.height(14.dp))

    Row(verticalAlignment = Alignment.CenterVertically) {
      Text(
        text = stringResource(R.string.analytics_completion_rate),
        fontSize = 13.sp,
        color = palette.textPrimary
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = data.completionRatePercent?.let { "$it%" } ?: "--",
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = palette.accentBlue
      )
    }

    Spacer(modifier = Modifier.height(6.dp))

    Row(verticalAlignment = Alignment.CenterVertically) {
      Text(
        text = stringResource(R.string.analytics_most_productive_day),
        fontSize = 13.sp,
        color = palette.textPrimary
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = data.mostProductiveDayLabel ?: "--",
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = palette.accentBlue
      )
    }
  }
}

@Composable
fun WeeklyFocusChartCard(
  data: WeeklyFocusData,
  palette: AnalyticsPalette,
  onPrevWeek: () -> Unit,
  onNextWeek: () -> Unit,
  modifier: Modifier = Modifier,
  weekOffset: Int = 0,
  onResetWeek: (() -> Unit)? = null
) {
  var selectedDayIdx by remember(data.weekStart) { mutableStateOf<Int?>(null) }
  val selectedDateFormatter = remember { DateTimeFormatter.ofPattern("EEE, d MMM") }

  val maxMins = remember(data.dailyMinutes) { data.dailyMinutes.maxOrNull() ?: 0 }
  val yMax = remember(maxMins) {
    when {
      maxMins <= 0 -> 12
      maxMins <= 12 -> 12
      maxMins <= 60 -> (ceil(maxMins / 12.0).toInt() * 12)
      else -> (ceil(maxMins / 40.0).toInt() * 40)
    }
  }
  val yTicks = remember(yMax) {
    listOf(yMax, (yMax * 3) / 4, yMax / 2, yMax / 4, 0)
  }

  val focusAnim = remember { Animatable(if (data.totalMinutes > 0) 1f else 0f) }
  LaunchedEffect(data.weekStart, data.totalMinutes) {
    if (data.totalMinutes > 0) {
      focusAnim.snapTo(0.2f)
      focusAnim.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing))
    } else {
      focusAnim.snapTo(0f)
    }
  }

  AnalyticsCardSurface(
    palette = palette,
    modifier = modifier.testTag("analytics_focus_card")
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Text(
        text = stringResource(R.string.analytics_focus_title),
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        color = palette.textPrimary
      )

      WeekRangeStepper(
        rangeLabel = data.rangeLabel,
        palette = palette,
        onPrev = onPrevWeek,
        onNext = onNextWeek,
        testTagPrefix = "focus_week",
        isCurrentWeek = weekOffset == 0,
        onResetToday = onResetWeek
      )
    }

    Spacer(modifier = Modifier.height(6.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Text(
        text = buildAnnotatedString {
          withStyle(SpanStyle(color = palette.textSecondary)) {
            append("Total focus time this week  ")
          }
          withStyle(SpanStyle(color = palette.accentBlue, fontWeight = FontWeight.SemiBold)) {
            append(AnalyticsCalculator.formatMinutesCompact(data.totalMinutes))
          }
        },
        fontSize = 13.sp,
        modifier = Modifier.weight(1f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )

      selectedDayIdx?.let { idx ->
        if (data.totalMinutes > 0) {
          val mins = data.dailyMinutes.getOrElse(idx) { 0 }
          val dayLabel = data.dailyDates.getOrNull(idx)?.format(selectedDateFormatter)
            ?: WeekdayShortLabels[idx]
          Box(
            modifier = Modifier
              .padding(start = 8.dp)
              .clip(CircleShape)
              .background(palette.icePillBg)
              .clickable { selectedDayIdx = null }
              .padding(horizontal = 9.dp, vertical = 3.dp)
          ) {
            Text(
              text = "$dayLabel • ${AnalyticsCalculator.formatMinutesCompact(mins)}",
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold,
              color = palette.accentBlue,
              maxLines = 1
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(14.dp))

    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(190.dp)
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
          verticalAlignment = Alignment.Bottom
        ) {
          Column(
            modifier = Modifier
              .fillMaxHeight()
              .width(28.dp),
            verticalArrangement = Arrangement.SpaceBetween
          ) {
            yTicks.forEach { tick ->
              Text(
                text = tick.toString(),
                fontSize = 12.sp,
                color = palette.textSecondary
              )
            }
          }

          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight()
          ) {
            Spacer(
              modifier = Modifier
                .fillMaxSize()
                .pointerInput(data.weekStart, data.totalMinutes) {
                  detectTapGestures { offset ->
                    if (data.totalMinutes > 0) {
                      val slotW = size.width / 7f
                      if (slotW > 0f) {
                        val idx = (offset.x / slotW).toInt().coerceIn(0, 6)
                        selectedDayIdx = if (selectedDayIdx == idx) null else idx
                      }
                    }
                  }
                }
                .drawWithCache {
                  val gridCount = 5
                  val topPad = 8.dp.toPx()
                  val bottomPad = 6.dp.toPx()
                  val usableHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                  val gridStrokePx = 1.dp.toPx()
                  val baselineY = topPad + usableHeight
                  val areaBrush = Brush.verticalGradient(
                    colors = listOf(
                      palette.accentBlue.copy(alpha = 0.28f),
                      palette.accentBlue.copy(alpha = 0.02f)
                    ),
                    startY = topPad,
                    endY = baselineY
                  )
                  val lineStroke = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                  val selGuideStrokePx = 1.2.dp.toPx()
                  val rOuter = 4.5.dp.toPx()
                  val rInner = 3.dp.toPx()
                  val rHaloSel = 10.dp.toPx()
                  val rOuterSel = 6.dp.toPx()
                  val rInnerSel = 4.5.dp.toPx()
                  val xs = FloatArray(7)
                  val ys = FloatArray(7)
                  val areaPath = Path()
                  val linePath = Path()

                  onDrawBehind {
                    for (i in 0 until gridCount) {
                      val y = topPad + (usableHeight * i / (gridCount - 1))
                      drawLine(
                        color = palette.gridLine,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = gridStrokePx
                      )
                    }

                    val progress = focusAnim.value
                    if (data.totalMinutes > 0 && progress > 0f) {
                      val slotWidth = size.width / 7f
                      areaPath.reset()
                      linePath.reset()

                      for (idx in 0..6) {
                        val mins = data.dailyMinutes.getOrElse(idx) { 0 }
                        val ratio = (mins.toFloat() / yMax.toFloat()).coerceIn(0f, 1f) * progress
                        xs[idx] = slotWidth * idx + slotWidth / 2f
                        ys[idx] = topPad + usableHeight * (1f - ratio)
                      }

                      // Clamped horizontal-tangent cubic Bézier spline for organic curves without overshoot
                      areaPath.moveTo(xs[0], baselineY)
                      areaPath.lineTo(xs[0], ys[0])
                      linePath.moveTo(xs[0], ys[0])
                      for (idx in 1..6) {
                        val midX = (xs[idx - 1] + xs[idx]) * 0.5f
                        areaPath.cubicTo(midX, ys[idx - 1], midX, ys[idx], xs[idx], ys[idx])
                        linePath.cubicTo(midX, ys[idx - 1], midX, ys[idx], xs[idx], ys[idx])
                      }
                      areaPath.lineTo(xs[6], baselineY)
                      areaPath.close()

                      drawPath(path = areaPath, brush = areaBrush)
                      drawPath(path = linePath, color = palette.accentBlue, style = lineStroke)

                      val selIdx = selectedDayIdx
                      if (selIdx != null) {
                        val selX = xs[selIdx]
                        drawLine(
                          color = palette.accentBlue.copy(alpha = 0.28f),
                          start = Offset(selX, topPad),
                          end = Offset(selX, baselineY),
                          strokeWidth = selGuideStrokePx
                        )
                      }

                      for (idx in 0..6) {
                        val pt = Offset(xs[idx], ys[idx])
                        val isSel = selIdx == idx
                        if (isSel) {
                          drawCircle(
                            color = palette.accentBlue.copy(alpha = 0.20f),
                            radius = rHaloSel,
                            center = pt
                          )
                        }
                        drawCircle(
                          color = palette.cardBg.copy(alpha = 1f),
                          radius = if (isSel) rOuterSel else rOuter,
                          center = pt
                        )
                        drawCircle(
                          color = palette.accentBlue,
                          radius = if (isSel) rInnerSel else rInner,
                          center = pt
                        )
                      }
                    }
                  }
                }
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 28.dp),
          horizontalArrangement = Arrangement.SpaceEvenly
        ) {
          WeekdayShortLabels.forEachIndexed { idx, label ->
            val isSel = selectedDayIdx == idx
            Text(
              text = label,
              fontSize = 12.sp,
              fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal,
              color = if (isSel) palette.accentBlue else palette.textSecondary,
              textAlign = TextAlign.Center,
              modifier = Modifier.weight(1f)
            )
          }
        }
      }

      if (data.totalMinutes == 0) {
        EmptyDataPill(
          text = stringResource(R.string.analytics_no_focus_data),
          palette = palette,
          modifier = Modifier
            .align(Alignment.Center)
            .padding(start = 18.dp, bottom = 12.dp)
        )
      }
    }
  }
}

@Composable
private fun WeekRangeStepper(
  rangeLabel: String,
  palette: AnalyticsPalette,
  onPrev: () -> Unit,
  onNext: () -> Unit,
  testTagPrefix: String,
  isCurrentWeek: Boolean = true,
  onResetToday: (() -> Unit)? = null
) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    if (!isCurrentWeek && onResetToday != null) {
      Box(
        modifier = Modifier
          .clip(CircleShape)
          .background(palette.icePillBg)
          .clickable(onClick = onResetToday)
          .padding(horizontal = 8.dp, vertical = 3.dp)
      ) {
        Text(
          text = "Today",
          fontSize = 11.sp,
          fontWeight = FontWeight.SemiBold,
          color = palette.accentBlue
        )
      }
      Spacer(modifier = Modifier.width(4.dp))
    }

    Box(
      modifier = Modifier
        .size(34.dp)
        .clip(CircleShape)
        .clickable(onClick = onPrev)
        .testTag("${testTagPrefix}_prev_week"),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
        contentDescription = stringResource(R.string.analytics_prev_week_desc),
        tint = palette.textSecondary,
        modifier = Modifier.size(20.dp)
      )
    }

    Text(
      text = rangeLabel,
      fontSize = 13.sp,
      fontWeight = FontWeight.Medium,
      color = palette.textPrimary,
      modifier = Modifier.padding(horizontal = 2.dp)
    )

    Box(
      modifier = Modifier
        .size(34.dp)
        .clip(CircleShape)
        .clickable(onClick = onNext)
        .testTag("${testTagPrefix}_next_week"),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = stringResource(R.string.analytics_next_week_desc),
        tint = palette.textSecondary,
        modifier = Modifier.size(20.dp)
      )
    }
  }
}

@Composable
fun UpcomingNext7DaysCard(
  upcomingTasks: List<Task>,
  palette: AnalyticsPalette,
  onToggleTask: (Task) -> Unit,
  onOpenTask: (Task) -> Unit,
  onAddTask: () -> Unit,
  modifier: Modifier = Modifier,
  today: LocalDate = LocalDate.now()
) {
  var isExpanded by rememberSaveable {
    mutableStateOf(upcomingTasks.isNotEmpty())
  }
  var showAllUpcoming by rememberSaveable { mutableStateOf(false) }
  val displayFormatter = remember { DateTimeFormatter.ofPattern("MMM d") }

  AnalyticsCardSurface(
    palette = palette,
    modifier = modifier.testTag("analytics_next_7_days_card")
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(GlassShapes.CardSmall)
        .clickable { isExpanded = !isExpanded }
        .padding(vertical = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Text(
        text = stringResource(R.string.analytics_next_7_days),
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        color = palette.textPrimary
      )

      Row(verticalAlignment = Alignment.CenterVertically) {
        if (upcomingTasks.isNotEmpty()) {
          Box(
            modifier = Modifier
              .size(28.dp)
              .clip(CircleShape)
              .background(palette.iceTrack.copy(alpha = 0.85f))
              .clickable(onClick = onAddTask),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Filled.Add,
              contentDescription = stringResource(R.string.analytics_add_task),
              tint = palette.accentBlue,
              modifier = Modifier.size(16.dp)
            )
          }
          Spacer(modifier = Modifier.width(6.dp))
          Box(
            modifier = Modifier
              .clip(CircleShape)
              .background(palette.icePillBg)
              .padding(horizontal = 9.dp, vertical = 2.dp)
          ) {
            Text(
              text = upcomingTasks.size.toString(),
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              color = palette.accentBlue
            )
          }
          Spacer(modifier = Modifier.width(6.dp))
        }
        Icon(
          imageVector = if (isExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
          contentDescription = stringResource(R.string.analytics_toggle_upcoming_desc),
          tint = palette.textMuted,
          modifier = Modifier.size(20.dp)
        )
      }
    }

    AnimatedVisibility(visible = isExpanded) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        if (upcomingTasks.isEmpty()) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(GlassShapes.CardSmall)
              .background(palette.iceTrack.copy(alpha = 0.55f))
              .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              text = stringResource(R.string.analytics_no_upcoming_tasks),
              fontSize = 13.sp,
              color = palette.textSecondary,
              modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Row(
              modifier = Modifier
                .clip(CircleShape)
                .background(palette.accentBlue)
                .clickable(onClick = onAddTask)
                .padding(horizontal = 12.dp, vertical = 7.dp)
                .testTag("analytics_quick_add_task_button"),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = stringResource(R.string.analytics_add_task),
                tint = Color.White,
                modifier = Modifier.size(14.dp)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = stringResource(R.string.analytics_add_task),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
              )
            }
          }
        } else {
          val visibleTasks = remember(upcomingTasks, showAllUpcoming) {
            if (showAllUpcoming || upcomingTasks.size <= 8) upcomingTasks else upcomingTasks.take(8)
          }

          visibleTasks.forEach { task ->
            val parsedDate = remember(task.targetDate) { AnalyticsCalculator.parseIsoDate(task.targetDate) }
            val dateLabel = when (parsedDate) {
              today -> "Today"
              today.plusDays(1) -> "Tomorrow"
              null -> task.targetDate
              else -> parsedDate.format(displayFormatter)
            }

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(GlassShapes.CardSmall)
                .background(palette.iceTrack.copy(alpha = 0.45f))
                .clickable { onOpenTask(task) }
                .padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Box(
                modifier = Modifier
                  .size(36.dp)
                  .clip(CircleShape)
                  .clickable { onToggleTask(task) },
                contentAlignment = Alignment.Center
              ) {
                Box(
                  modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .border(
                      width = 1.8.dp,
                      color = if (task.isCompleted) palette.accentBlue else palette.textMuted,
                      shape = CircleShape
                    )
                    .background(if (task.isCompleted) palette.accentBlue else Color.Transparent),
                  contentAlignment = Alignment.Center
                ) {
                  if (task.isCompleted) {
                    Icon(
                      imageVector = Icons.Filled.Check,
                      contentDescription = stringResource(R.string.analytics_mark_done_desc),
                      tint = Color.White,
                      modifier = Modifier.size(14.dp)
                    )
                  }
                }
              }

              Spacer(modifier = Modifier.width(6.dp))

              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = task.title,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Medium,
                  color = palette.textPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Box(
                    modifier = Modifier
                      .size(7.dp)
                      .clip(CircleShape)
                      .background(Color(task.resolvedCategory.dotColorHex))
                  )
                  Spacer(modifier = Modifier.width(5.dp))
                  Text(
                    text = task.resolvedCategory.label,
                    fontSize = 11.sp,
                    color = palette.textSecondary
                  )
                }
              }

              Spacer(modifier = Modifier.width(8.dp))

              Box(
                modifier = Modifier
                  .clip(CircleShape)
                  .background(palette.cardBg)
                  .padding(horizontal = 9.dp, vertical = 4.dp)
              ) {
                Text(
                  text = dateLabel,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Medium,
                  color = palette.accentBlue
                )
              }
            }
          }

          if (upcomingTasks.size > 8) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(GlassShapes.Badge)
                .clickable { showAllUpcoming = !showAllUpcoming }
                .padding(vertical = 8.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = if (showAllUpcoming) "Show less" else "Show all ${upcomingTasks.size} tasks",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.accentBlue
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun AnalyticsInfoDialog(
  title: String,
  message: String,
  showHeatmapLegend: Boolean,
  palette: AnalyticsPalette,
  onDismiss: () -> Unit
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    shape = GlassShapes.CardLarge,
    containerColor = palette.cardBg,
    title = {
      Text(
        text = title,
        fontSize = 17.sp,
        fontWeight = FontWeight.Bold,
        color = palette.textPrimary
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text = message,
          fontSize = 13.sp,
          lineHeight = 19.sp,
          color = palette.textSecondary
        )
        if (showHeatmapLegend) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Text(text = "Less", fontSize = 11.sp, color = palette.textSecondary)
            listOf(
              palette.heatLevel0,
              palette.heatLevel1,
              palette.heatLevel2,
              palette.heatLevel3,
              palette.heatLevel4
            ).forEach { color ->
              Box(
                modifier = Modifier
                  .size(14.dp)
                  .clip(GlassShapes.MicroBadge)
                  .background(color)
              )
            }
            Text(text = "More", fontSize = 11.sp, color = palette.textSecondary)
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text(
          text = stringResource(R.string.analytics_got_it),
          color = palette.accentBlue,
          fontWeight = FontWeight.SemiBold
        )
      }
    }
  )
}

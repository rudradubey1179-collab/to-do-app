package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.tactilePress
import com.example.ui.glass.GlassShapes
import com.example.ui.glass.LiquidGlassRole
import com.example.ui.glass.LiquidGlassSurface
import kotlinx.coroutines.flow.first
import java.time.format.DateTimeFormatter

@Immutable
data class AnalyticsPalette(
  val isDark: Boolean,
  val screenBg: Color,
  val cardBg: Color,
  val cardBorder: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val textMuted: Color,
  val accentBlue: Color,
  val accentBlueDeep: Color,
  val icePillBg: Color,
  val iceTrack: Color,
  val emptyRing: Color,
  val gridLine: Color,
  val avatarBg: Color,
  val avatarIcon: Color,
  val heatLevel0: Color,
  val heatLevel1: Color,
  val heatLevel2: Color,
  val heatLevel3: Color,
  val heatLevel4: Color
)

@Composable
fun rememberAnalyticsPalette(isDark: Boolean): AnalyticsPalette {
  return remember(isDark) {
    if (isDark) {
      AnalyticsPalette(
        isDark = true,
        screenBg = Color(0xFF0B1120),
        cardBg = Color(0xFF141E30),
        cardBorder = Color(0xFF22304A),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFF94A3B8),
        textMuted = Color(0xFF64748B),
        accentBlue = Color(0xFF389BFF),
        accentBlueDeep = Color(0xFF2563EB),
        icePillBg = Color(0xFF173152),
        iceTrack = Color(0xFF1A2A42),
        emptyRing = Color(0xFF1E324D),
        gridLine = Color(0xFF202E45),
        avatarBg = Color(0xFF1E2D45),
        avatarIcon = Color(0xFF647D9E),
        heatLevel0 = Color(0xFF1A263A),
        heatLevel1 = Color(0xFF1D4D82),
        heatLevel2 = Color(0xFF2172C4),
        heatLevel3 = Color(0xFF3596FF),
        heatLevel4 = Color(0xFF70BAFF)
      )
    } else {
      AnalyticsPalette(
        isDark = false,
        screenBg = Color(0xFFF3F6FA),
        cardBg = Color(0xFFFFFFFF),
        cardBorder = Color(0xFFE9EFF6),
        textPrimary = Color(0xFF151C2C),
        textSecondary = Color(0xFF8390A2),
        textMuted = Color(0xFF9AA5B4),
        accentBlue = Color(0xFF2F9BFF),
        accentBlueDeep = Color(0xFF1E7BF5),
        icePillBg = Color(0xFFDFF0FF),
        iceTrack = Color(0xFFE3F2FD),
        emptyRing = Color(0xFFDFEEFB),
        gridLine = Color(0xFFF1F5F9),
        avatarBg = Color(0xFFDAE6F1),
        avatarIcon = Color(0xFFB5C7D8),
        heatLevel0 = Color(0xFFEEF6FD),
        heatLevel1 = Color(0xFFBBE0FF),
        heatLevel2 = Color(0xFF75BFFF),
        heatLevel3 = Color(0xFF3399FF),
        heatLevel4 = Color(0xFF1565C0)
      )
    }
  }
}

private val CardShape = GlassShapes.AnalyticsCard

@Composable
fun AnalyticsCardSurface(
  palette: AnalyticsPalette,
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit
) {
  LiquidGlassSurface(
    modifier = modifier.fillMaxWidth(),
    shape = CardShape,
    role = LiquidGlassRole.ANALYTICS_CARD,
    shadowElevation = 6.dp
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      content = content
    )
  }
}

@Composable
fun EmptyDataPill(
  text: String,
  palette: AnalyticsPalette,
  modifier: Modifier = Modifier
) {
  LiquidGlassSurface(
    modifier = modifier,
    shape = GlassShapes.Pill,
    role = LiquidGlassRole.ACCENT_LENS,
    backgroundColor = palette.icePillBg.copy(alpha = 0.88f),
    shadowElevation = 4.dp
  ) {
    Box(
      modifier = Modifier.padding(horizontal = 24.dp, vertical = 9.dp),
      contentAlignment = Alignment.Center
    ) {
      Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = palette.accentBlue,
        maxLines = 1
      )
    }
  }
}

@Composable
fun AnalyticsProfileHeader(
  planDays: Int,
  palette: AnalyticsPalette,
  onClickProfile: () -> Unit,
  modifier: Modifier = Modifier
) {
  val headlineText = when {
    planDays <= 0 -> "Start your daily streak today!"
    planDays == 1 -> "Kept to your plan for 1 day!"
    else -> "Kept to your plan for $planDays days!"
  }

  Row(
    modifier = modifier
      .fillMaxWidth()
      .clip(GlassShapes.CardMedium)
      .tactilePress(scaleDown = 0.985f, onClick = onClickProfile)
      .padding(vertical = 6.dp, horizontal = 2.dp)
      .testTag("analytics_profile_header"),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Box(
      modifier = Modifier
        .size(58.dp)
        .clip(CircleShape)
        .background(palette.avatarBg),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = Icons.Filled.Person,
        contentDescription = stringResource(R.string.analytics_profile_avatar_desc),
        tint = palette.avatarIcon,
        modifier = Modifier.size(36.dp)
      )
    }

    Spacer(modifier = Modifier.width(14.dp))

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = headlineText,
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold,
        color = palette.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Spacer(modifier = Modifier.height(3.dp))
      Text(
        text = stringResource(R.string.analytics_backup_subtitle),
        fontSize = 13.sp,
        fontWeight = FontWeight.Normal,
        color = palette.textSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }

    Spacer(modifier = Modifier.width(8.dp))

    Box(
      modifier = Modifier
        .size(32.dp)
        .clip(CircleShape)
        .background(palette.icePillBg.copy(alpha = 0.72f)),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = stringResource(R.string.analytics_backup_subtitle),
        tint = palette.accentBlue,
        modifier = Modifier.size(20.dp)
      )
    }
  }
}

@Composable
fun AnalyticsAiPlannerBanner(
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val shape = GlassShapes.AnalyticsCard
  val bannerGradient = remember {
    Brush.horizontalGradient(
      colors = listOf(
        Color(0xFF4BA7FF).copy(alpha = 0.80f),
        Color(0xFF3396FF).copy(alpha = 0.84f),
        Color(0xFF288AF8).copy(alpha = 0.90f)
      )
    )
  }

  LiquidGlassSurface(
    modifier = modifier
      .fillMaxWidth()
      .height(82.dp)
      .tactilePress(scaleDown = 0.98f, onClick = onClick)
      .testTag("analytics_ai_banner"),
    shape = shape,
    role = LiquidGlassRole.ACCENT_LENS,
    backgroundColor = Color(0xFF288AF8).copy(alpha = 0.78f),
    borderColor = Color.White.copy(alpha = 0.72f),
    shadowElevation = 8.dp
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(bannerGradient)
    ) {
      Spacer(
        modifier = Modifier
          .fillMaxSize()
          .drawWithCache {
            val w = size.width
            val h = size.height
            val crownColor = Color.White.copy(alpha = 0.12f)
            val crownPath = Path().apply {
              moveTo(w * 0.56f, h * 1.05f)
              lineTo(w * 0.50f, h * 0.25f)
              lineTo(w * 0.62f, h * 0.56f)
              lineTo(w * 0.72f, h * 0.14f)
              lineTo(w * 0.80f, h * 0.58f)
              lineTo(w * 0.90f, h * 0.30f)
              lineTo(w * 0.85f, h * 1.05f)
              close()
            }
            val jewelCenter = Offset(w * 0.72f, h * 0.10f)
            onDrawBehind {
              drawPath(path = crownPath, color = crownColor)
              drawCircle(color = crownColor, radius = 10f, center = jewelCenter)
            }
          }
      )

      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = stringResource(R.string.analytics_banner_title),
              fontSize = 21.sp,
              fontWeight = FontWeight.ExtraBold,
              color = Color.White
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
              modifier = Modifier
                .clip(CircleShape)
                .background(Color(0xFFF2C894))
                .padding(horizontal = 9.dp, vertical = 2.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = stringResource(R.string.analytics_banner_badge),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF42290D)
              )
            }
          }
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = stringResource(R.string.analytics_banner_subtitle),
            fontSize = 13.sp,
            color = Color.White.copy(alpha = 0.92f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }

        Box(
          modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color.White),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = stringResource(R.string.analytics_banner_action_desc),
            tint = Color(0xFF2C90FF),
            modifier = Modifier.size(22.dp)
          )
        }
      }
    }
  }
}

@Composable
fun AnalyticsTopMetricsRow(
  completedCount: Int,
  pendingCount: Int,
  palette: AnalyticsPalette,
  onShowPendingInfo: () -> Unit,
  modifier: Modifier = Modifier,
  completionRatePercent: Int = 0,
  totalFocusMinutes: Int = 0
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    LiquidGlassSurface(
      modifier = Modifier
        .weight(1f)
        .height(114.dp)
        .testTag("analytics_completed_stat_card"),
      shape = CardShape,
      role = LiquidGlassRole.ANALYTICS_CARD,
      shadowElevation = 6.dp
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
      ) {
        Text(
          text = completedCount.toString(),
          fontSize = 27.sp,
          fontWeight = FontWeight.Bold,
          color = palette.textPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = stringResource(R.string.analytics_completed_tasks),
          fontSize = 13.sp,
          fontWeight = FontWeight.Medium,
          color = palette.textSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
          modifier = Modifier
            .clip(CircleShape)
            .background(palette.icePillBg.copy(alpha = 0.72f))
            .padding(horizontal = 10.dp, vertical = 2.dp)
        ) {
          Text(
            text = "$completionRatePercent% completion",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.accentBlue,
            maxLines = 1
          )
        }
      }
    }

    LiquidGlassSurface(
      modifier = Modifier
        .weight(1f)
        .height(114.dp)
        .testTag("analytics_pending_stat_card"),
      shape = CardShape,
      role = LiquidGlassRole.ANALYTICS_CARD,
      shadowElevation = 6.dp
    ) {
      Box(modifier = Modifier.fillMaxSize()) {
        Box(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .size(44.dp)
            .clip(CircleShape)
            .clickable(onClick = onShowPendingInfo)
            .testTag("analytics_pending_info_button"),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
            contentDescription = stringResource(R.string.analytics_pending_info_desc),
            tint = palette.textMuted,
            modifier = Modifier.size(18.dp)
          )
        }

        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center
        ) {
          Text(
            text = pendingCount.toString(),
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = stringResource(R.string.analytics_pending_tasks),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = palette.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Spacer(modifier = Modifier.height(6.dp))
          Box(
            modifier = Modifier
              .clip(CircleShape)
              .background(palette.iceTrack.copy(alpha = 0.78f))
              .padding(horizontal = 10.dp, vertical = 2.dp)
          ) {
            Text(
              text = if (totalFocusMinutes > 0) {
                "${AnalyticsCalculator.formatMinutesCompact(totalFocusMinutes)} focus"
              } else {
                "Active queue"
              },
              fontSize = 11.sp,
              fontWeight = FontWeight.Medium,
              color = palette.textSecondary,
              maxLines = 1
            )
          }
        }
      }
    }
  }
}

@Composable
fun AnnualHeatmapCard(
  heatmap: AnnualHeatmapData,
  palette: AnalyticsPalette,
  onSelectYear: (Int) -> Unit,
  onShowHeatmapInfo: () -> Unit,
  modifier: Modifier = Modifier
) {
  var yearMenuExpanded by remember { mutableStateOf(false) }
  var selectedCell by remember(heatmap.year) { mutableStateOf<HeatmapDayCell?>(null) }
  val scrollState = rememberScrollState()
  val cellDateFormatter = remember { DateTimeFormatter.ofPattern("MMM d, yyyy") }
  val textMeasurer = rememberTextMeasurer()
  val density = LocalDensity.current

  // Auto-scroll once to latest months whenever the year changes without fighting user drag
  LaunchedEffect(heatmap.year) {
    val targetScroll = snapshotFlow { scrollState.maxValue }.first { it > 0 }
    scrollState.scrollTo(targetScroll)
  }

  val dayLabels = remember { listOf("S", "M", "T", "W", "T", "F", "S") }
  val cellSizeDp = 13.dp
  val cellGapDp = 3.dp
  val colWidthDp = cellSizeDp + cellGapDp
  val gridHeightDp = cellSizeDp * 7 + cellGapDp * 6
  val labelTopGapDp = 8.dp
  val monthLabelHeightDp = 18.dp
  val totalCanvasWidthDp = remember(heatmap.weeks.size) {
    (colWidthDp * heatmap.weeks.size.coerceAtLeast(1))
  }
  val totalCanvasHeightDp = gridHeightDp + labelTopGapDp + monthLabelHeightDp

  // Pre-measure month labels once per heatmap/palette change so Canvas draws with zero layout overhead
  val measuredMonthLabels = remember(heatmap.monthMarkers, palette.textSecondary) {
    val style = TextStyle(color = palette.textSecondary, fontSize = 11.sp)
    heatmap.monthMarkers.map { marker ->
      marker.weekIndex to textMeasurer.measure(marker.label, style = style)
    }
  }

  val cellSizePx = with(density) { cellSizeDp.toPx() }
  val cellGapPx = with(density) { cellGapDp.toPx() }
  val stepPx = cellSizePx + cellGapPx
  val cornerRadiusPx = with(density) { 3.dp.toPx() }
  val gridHeightPx = with(density) { gridHeightDp.toPx() }
  val monthLabelTopPx = with(density) { (gridHeightDp + labelTopGapDp).toPx() }
  val selectionStrokePx = with(density) { 1.5.dp.toPx() }

  AnalyticsCardSurface(
    palette = palette,
    modifier = modifier.testTag("analytics_annual_heatmap_card")
  ) {
    // Header Row
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = stringResource(R.string.analytics_annual_heatmap),
          fontSize = 16.sp,
          fontWeight = FontWeight.SemiBold,
          color = palette.textPrimary
        )
        Spacer(modifier = Modifier.width(2.dp))
        Box(
          modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClick = onShowHeatmapInfo)
            .testTag("analytics_heatmap_info_button"),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
            contentDescription = stringResource(R.string.analytics_heatmap_info_desc),
            tint = palette.textMuted,
            modifier = Modifier.size(18.dp)
          )
        }
      }

      Box {
        Row(
          modifier = Modifier
            .clip(CircleShape)
            .background(palette.iceTrack.copy(alpha = 0.72f))
            .clickable { yearMenuExpanded = true }
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("analytics_heatmap_year_selector"),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = heatmap.year.toString(),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary
          )
          Spacer(modifier = Modifier.width(3.dp))
          Icon(
            imageVector = Icons.Filled.KeyboardArrowDown,
            contentDescription = stringResource(R.string.analytics_select_year_desc),
            tint = palette.textSecondary,
            modifier = Modifier.size(16.dp)
          )
        }

        DropdownMenu(
          expanded = yearMenuExpanded,
          onDismissRequest = { yearMenuExpanded = false }
        ) {
          heatmap.availableYears.forEach { yr ->
            DropdownMenuItem(
              text = {
                Text(
                  text = yr.toString(),
                  fontWeight = if (yr == heatmap.year) FontWeight.Bold else FontWeight.Normal,
                  color = if (yr == heatmap.year) palette.accentBlue else palette.textPrimary
                )
              },
              onClick = {
                yearMenuExpanded = false
                onSelectYear(yr)
              }
            )
          }
        }
      }
    }

    // Subtle yearly summary + inline compact legend
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 2.dp, bottom = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      val countWord = if (heatmap.totalCompletedInYear == 1) "task" else "tasks"
      Text(
        text = "${heatmap.totalCompletedInYear} $countWord completed in ${heatmap.year}",
        fontSize = 12.sp,
        color = palette.textSecondary
      )

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
      ) {
        Text(text = "Less", fontSize = 10.sp, color = palette.textMuted)
        listOf(
          palette.heatLevel0,
          palette.heatLevel1,
          palette.heatLevel2,
          palette.heatLevel3,
          palette.heatLevel4
        ).forEach { levelColor ->
          Box(
            modifier = Modifier
              .size(9.dp)
              .clip(GlassShapes.MicroBadge)
              .background(levelColor)
          )
        }
        Text(text = "More", fontSize = 10.sp, color = palette.textMuted)
      }
    }

    // Heatmap Grid (Single GPU Canvas replacing ~385 individual Composable nodes)
    Box(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
      ) {
        // Fixed Y-axis day labels (S M T W T F S)
        Column(
          verticalArrangement = Arrangement.spacedBy(cellGapDp),
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.width(18.dp)
        ) {
          dayLabels.forEach { label ->
            Box(
              modifier = Modifier.height(cellSizeDp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = label,
                fontSize = 10.sp,
                color = palette.textSecondary
              )
            }
          }
        }

        Spacer(modifier = Modifier.width(6.dp))

        Box(
          modifier = Modifier
            .weight(1f)
            .horizontalScroll(scrollState)
        ) {
          val cornerRadius = remember(cornerRadiusPx) { CornerRadius(cornerRadiusPx, cornerRadiusPx) }
          val squareSize = remember(cellSizePx) { Size(cellSizePx, cellSizePx) }
          val selectionStroke = remember(selectionStrokePx) { Stroke(width = selectionStrokePx) }

          Canvas(
            modifier = Modifier
              .width(totalCanvasWidthDp)
              .height(totalCanvasHeightDp)
              .pointerInput(heatmap) {
                detectTapGestures { offset ->
                  if (offset.y <= gridHeightPx) {
                    val weekIdx = (offset.x / stepPx).toInt()
                    val dayIdx = (offset.y / stepPx).toInt()
                    val cell = heatmap.weeks.getOrNull(weekIdx)?.getOrNull(dayIdx)
                    if (cell != null && cell.inSelectedYear) {
                      selectedCell = if (selectedCell?.date == cell.date) null else cell
                    }
                  }
                }
              }
          ) {
            val activeSelectionDate = selectedCell?.date
            val weeks = heatmap.weeks
            for (wIdx in weeks.indices) {
              val x = wIdx * stepPx
              val weekCells = weeks[wIdx]
              for (dIdx in weekCells.indices) {
                val cell = weekCells[dIdx]
                if (!cell.inSelectedYear) continue
                val y = dIdx * stepPx
                val fill = when {
                  cell.completedCount <= 0 -> palette.heatLevel0
                  cell.completedCount == 1 -> palette.heatLevel1
                  cell.completedCount <= 3 -> palette.heatLevel2
                  cell.completedCount <= 5 -> palette.heatLevel3
                  else -> palette.heatLevel4
                }
                val topLeft = Offset(x, y)
                drawRoundRect(
                  color = fill,
                  topLeft = topLeft,
                  size = squareSize,
                  cornerRadius = cornerRadius
                )
                if (activeSelectionDate == cell.date) {
                  drawRoundRect(
                    color = palette.textPrimary,
                    topLeft = topLeft,
                    size = squareSize,
                    cornerRadius = cornerRadius,
                    style = selectionStroke
                  )
                }
              }
            }

            // Draw pre-measured month labels cleanly aligned to week columns
            for ((weekIdx, layoutResult) in measuredMonthLabels) {
              drawText(
                textLayoutResult = layoutResult,
                topLeft = Offset(weekIdx * stepPx, monthLabelTopPx)
              )
            }
          }
        }
      }

      if (heatmap.totalCompletedInYear == 0) {
        EmptyDataPill(
          text = stringResource(R.string.analytics_no_task_data),
          palette = palette,
          modifier = Modifier
            .align(Alignment.Center)
            .offset(y = (-8).dp)
        )
      }
    }

    AnimatedVisibility(visible = selectedCell != null) {
      selectedCell?.let { cell ->
        val dateText = cell.date.format(cellDateFormatter)
        val countText = when (cell.completedCount) {
          0 -> "No tasks completed"
          1 -> "1 task completed"
          else -> "${cell.completedCount} tasks completed"
        }
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .clip(GlassShapes.CardSmall)
            .background(palette.iceTrack.copy(alpha = 0.68f))
            .clickable { selectedCell = null }
            .padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            text = dateText,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary
          )
          Text(
            text = countText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = palette.accentBlue,
            textAlign = TextAlign.End
          )
        }
      }
    }
  }
}

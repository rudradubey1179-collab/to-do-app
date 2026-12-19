package com.example

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.Task
import com.example.ui.glass.ContinuousSquircleShape
import com.example.ui.glass.GlassShapes
import com.example.ui.glass.LiquidGlassRole
import com.example.ui.glass.LiquidGlassSpecs
import com.example.ui.screens.AnalyticsCalculator
import com.example.ui.screens.DonutTaskMode
import com.example.ui.screens.DonutTimeRange
import com.example.ui.theme.DarkTextPrimary
import com.example.ui.theme.DarkTextSecondary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LiquidGlassValidationTest {

  @Test
  fun `validate distortion-free circular and rounded shape outlines across GlassShapes`() {
    assertEquals(CircleShape, GlassShapes.FabLens)
    assertEquals(CircleShape, GlassShapes.Dock)
    assertEquals(CircleShape, GlassShapes.NavLens)
    assertEquals(CircleShape, GlassShapes.Pill)
    assertEquals(CircleShape, GlassShapes.Chip)

    val density = Density(2f)
    val cardOutline = GlassShapes.CardLarge.createOutline(
      size = Size(320f, 180f),
      layoutDirection = LayoutDirection.Ltr,
      density = density
    )
    assertTrue("Cards must use hardware Outline.Rounded with zero Generic path distortion", cardOutline is Outline.Rounded)

    val fabOutline = GlassShapes.FabLens.createOutline(
      size = Size(120f, 120f),
      layoutDirection = LayoutDirection.Ltr,
      density = density
    )
    assertTrue("Add FAB must use pure circular Outline.Rounded", fabOutline is Outline.Rounded)
    val fabRoundRect = (fabOutline as Outline.Rounded).roundRect
    assertEquals(60f, fabRoundRect.topLeftCornerRadius.x, 0.01f)
    assertEquals(60f, fabRoundRect.topLeftCornerRadius.y, 0.01f)

    val compatShape = ContinuousSquircleShape(16.dp)
    val compatOutline = compatShape.createOutline(
      size = Size(200f, 100f),
      layoutDirection = LayoutDirection.Ltr,
      density = density
    )
    assertTrue("Legacy wrapper must emit native Outline.Rounded", compatOutline is Outline.Rounded)

    val zeroClamped = ContinuousSquircleShape(10.dp).concentric(20.dp)
    assertEquals(0.dp, zeroClamped.topStart)
  }

  @Test
  fun `validate WCAG contrast across atmospheric backdrop Light and Dark glass surfaces`() {
    val lightCanvas = Color(0xFFEEF4FC)
    val darkCanvas = Color(0xFF070C16)
    val lightSkyOrb = compositeOver(Color(0xFF7DD3FC).copy(alpha = 0.46f), lightCanvas)
    val darkCyanOrb = compositeOver(Color(0xFF0284C7).copy(alpha = 0.30f), darkCanvas)

    val lightBackdrops = listOf(lightCanvas, lightSkyOrb)
    val darkBackdrops = listOf(darkCanvas, darkCyanOrb)

    val roles = listOf(
      LiquidGlassRole.FLOATING_DOCK,
      LiquidGlassRole.CONTENT_CARD,
      LiquidGlassRole.ANALYTICS_CARD,
      LiquidGlassRole.HEADER_CAPSULE,
      LiquidGlassRole.ELEVATED_SHEET
    )

    for (role in roles) {
      val spec = LiquidGlassSpecs.forRole(role)
      for (backdrop in lightBackdrops) {
        val lightSurface = compositeOver(spec.tintLight, backdrop)
        val lightPrimaryRatio = wcagContrastRatio(TextPrimary, lightSurface)
        assertTrue(
          "Light primary text contrast too low on $role: ratio=$lightPrimaryRatio",
          lightPrimaryRatio >= 7.0f
        )
      }
      for (backdrop in darkBackdrops) {
        val darkSurface = compositeOver(spec.tintDark, backdrop)
        val darkPrimaryRatio = wcagContrastRatio(DarkTextPrimary, darkSurface)
        assertTrue(
          "Dark primary text contrast too low on $role: ratio=$darkPrimaryRatio",
          darkPrimaryRatio >= 7.0f
        )
      }
    }

    val contentLightBg = compositeOver(LiquidGlassSpecs.forRole(LiquidGlassRole.CONTENT_CARD).tintLight, lightSkyOrb)
    val contentDarkBg = compositeOver(LiquidGlassSpecs.forRole(LiquidGlassRole.CONTENT_CARD).tintDark, darkCyanOrb)
    val analyticsLightBg = compositeOver(LiquidGlassSpecs.forRole(LiquidGlassRole.ANALYTICS_CARD).tintLight, lightSkyOrb)
    val analyticsDarkBg = compositeOver(LiquidGlassSpecs.forRole(LiquidGlassRole.ANALYTICS_CARD).tintDark, darkCyanOrb)

    assertTrue(
      "Today/Future light secondary contrast: ${wcagContrastRatio(TextSecondary, contentLightBg)}",
      wcagContrastRatio(TextSecondary, contentLightBg) >= 4.5f
    )
    assertTrue(
      "Today/Future dark secondary contrast: ${wcagContrastRatio(DarkTextSecondary, contentDarkBg)}",
      wcagContrastRatio(DarkTextSecondary, contentDarkBg) >= 4.5f
    )
    assertTrue(
      "Analytics light primary metric contrast",
      wcagContrastRatio(Color(0xFF151C2C), analyticsLightBg) >= 10.0f
    )
    assertTrue(
      "Analytics dark secondary label contrast",
      wcagContrastRatio(Color(0xFF94A3B8), analyticsDarkBg) >= 5.0f
    )
  }

  @Test
  fun `validate AnalyticsCalculator produces accurate telemetry under real tasks`() {
    val today = LocalDate.of(2026, 12, 3)
    val tasks = listOf(
      Task(
        id = 1L,
        title = "Electrodynamics Review",
        category = "STUDY",
        targetDate = "2026-12-03",
        isCompleted = true,
        estimatedMinutes = 45,
        focusTotalSeconds = 45 * 60,
        focusRemainingSeconds = 0
      ),
      Task(
        id = 2L,
        title = "Mock Paper Analysis",
        category = "EXAM",
        targetDate = "2026-12-04",
        isCompleted = false,
        estimatedMinutes = 30
      ),
      Task(
        id = 3L,
        title = "Organic Chemistry Notes",
        category = "STUDY",
        targetDate = "2026-12-02",
        isCompleted = true,
        estimatedMinutes = 25,
        focusTotalSeconds = 25 * 60,
        focusRemainingSeconds = 0
      )
    )

    val snapshot = AnalyticsCalculator.buildIndexedSnapshot(tasks, today)
    assertEquals(2, snapshot.totalCompleted)
    assertEquals(1, snapshot.totalPending)
    assertEquals(1, snapshot.upcomingNext7Days.size)

    val heatmap = AnalyticsCalculator.buildAnnualHeatmap(snapshot, 2026)
    assertEquals(2, heatmap.totalCompletedInYear)

    val donut = AnalyticsCalculator.buildDonutBreakdown(snapshot, DonutTaskMode.COMPLETED, DonutTimeRange.DAYS_30)
    assertEquals(2, donut.totalCount)
    assertEquals(2, snapshot.planDays)
    assertEquals(66, snapshot.completionRatePercent)
    assertEquals(70, snapshot.totalFocusMinutes)

    val weekly = AnalyticsCalculator.buildWeeklyCompleted(snapshot, weekOffset = 0)
    assertEquals(2, weekly.totalCompleted)

    val focus = AnalyticsCalculator.buildWeeklyFocus(snapshot, weekOffset = 0)
    assertEquals(70, focus.totalMinutes)
  }

  @Test
  fun `validate empty snapshot planDays is zero and donut preserves all six TaskCategories`() {
    val today = LocalDate.of(2026, 12, 3)
    val emptySnapshot = AnalyticsCalculator.buildIndexedSnapshot(emptyList(), today)
    assertEquals(0, emptySnapshot.planDays)
    assertEquals(0, emptySnapshot.completionRatePercent)
    assertEquals(0, emptySnapshot.totalFocusMinutes)

    val allCategoryTasks = com.example.data.model.TaskCategory.entries.mapIndexed { idx, cat ->
      Task(
        id = (idx + 1).toLong(),
        title = "Task ${cat.label}",
        category = cat.name,
        targetDate = "2026-12-03",
        isCompleted = true,
        estimatedMinutes = 15,
        focusTotalSeconds = 15 * 60,
        focusRemainingSeconds = 0
      )
    }

    val fullSnapshot = AnalyticsCalculator.buildIndexedSnapshot(allCategoryTasks, today)
    assertEquals(100, fullSnapshot.completionRatePercent)
    assertEquals(90, fullSnapshot.totalFocusMinutes)
    val donut = AnalyticsCalculator.buildDonutBreakdown(
      fullSnapshot,
      DonutTaskMode.COMPLETED,
      DonutTimeRange.DAYS_30
    )
    assertEquals(com.example.data.model.TaskCategory.entries.size, donut.slices.size)
    assertEquals(6, donut.totalCount)
  }

  private fun compositeOver(fg: Color, bg: Color): Color {
    val a = fg.alpha
    val inv = 1f - a
    return Color(
      red = fg.red * a + bg.red * inv,
      green = fg.green * a + bg.green * inv,
      blue = fg.blue * a + bg.blue * inv,
      alpha = 1f
    )
  }

  private fun relativeLuminance(color: Color): Float {
    fun linearize(c: Float): Float {
      return if (c <= 0.03928f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)
    }
    return 0.2126f * linearize(color.red) +
      0.7152f * linearize(color.green) +
      0.0722f * linearize(color.blue)
  }

  private fun wcagContrastRatio(fg: Color, bg: Color): Float {
    val l1 = relativeLuminance(fg)
    val l2 = relativeLuminance(bg)
    val lighter = max(l1, l2)
    val darker = min(l1, l2)
    return (lighter + 0.05f) / (darker + 0.05f)
  }
}

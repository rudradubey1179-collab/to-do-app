package com.example.ui.glass

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Clean, minimal rounded corner shape that delegates directly to Compose's
 * hardware-accelerated [RoundedCornerShape] (`Outline.Rounded`) for crisp,
 * distortion-free circular arcs and smooth elevation shadows.
 */
@Immutable
data class ContinuousSquircleShape(
  val topStart: Dp,
  val topEnd: Dp = topStart,
  val bottomEnd: Dp = topStart,
  val bottomStart: Dp = topStart,
  val cornerSmoothing: Float = 0f
) : Shape {

  constructor(
    cornerRadius: Dp,
    cornerSmoothing: Float = 0f
  ) : this(
    topStart = cornerRadius,
    topEnd = cornerRadius,
    bottomEnd = cornerRadius,
    bottomStart = cornerRadius,
    cornerSmoothing = cornerSmoothing
  )

  private val delegate: RoundedCornerShape
    get() = RoundedCornerShape(
      topStart = topStart,
      topEnd = topEnd,
      bottomEnd = bottomEnd,
      bottomStart = bottomStart
    )

  override fun createOutline(
    size: Size,
    layoutDirection: LayoutDirection,
    density: Density
  ): Outline {
    if (size.width <= 0f || size.height <= 0f) {
      return Outline.Rectangle(Rect(Offset.Zero, size))
    }
    return delegate.createOutline(size, layoutDirection, density)
  }

  fun concentric(inset: Dp): ContinuousSquircleShape = ContinuousSquircleShape(
    topStart = (topStart - inset).coerceAtLeast(0.dp),
    topEnd = (topEnd - inset).coerceAtLeast(0.dp),
    bottomEnd = (bottomEnd - inset).coerceAtLeast(0.dp),
    bottomStart = (bottomStart - inset).coerceAtLeast(0.dp),
    cornerSmoothing = cornerSmoothing
  )

  companion object {
    const val DEFAULT_CORNER_SMOOTHING = 0f

    fun lerp(
      start: ContinuousSquircleShape,
      stop: ContinuousSquircleShape,
      fraction: Float
    ): ContinuousSquircleShape {
      val t = fraction.coerceIn(0f, 1f)
      return ContinuousSquircleShape(
        topStart = start.topStart + (stop.topStart - start.topStart) * t,
        topEnd = start.topEnd + (stop.topEnd - start.topEnd) * t,
        bottomEnd = start.bottomEnd + (stop.bottomEnd - start.bottomEnd) * t,
        bottomStart = start.bottomStart + (stop.bottomStart - start.bottomStart) * t
      )
    }
  }
}

/**
 * Minimal, clean circular & soft-rounded shape tokens used across Todoery.
 * Uses native [CircleShape] for pills/dock/FAB and smooth [RoundedCornerShape]
 * for cards and sheets—zero corner pinch, zero square distortion.
 */
object GlassShapes {
  val Dock: Shape = CircleShape
  val NavLens: Shape = CircleShape
  val HeaderCapsule: Shape = RoundedCornerShape(24.dp)
  val CardLarge: Shape = RoundedCornerShape(24.dp)
  val CardMedium: Shape = RoundedCornerShape(20.dp)
  val CardSmall: Shape = RoundedCornerShape(14.dp)
  val AnalyticsCard: Shape = RoundedCornerShape(20.dp)
  val SegmentTrack: Shape = CircleShape
  val SegmentPill: Shape = CircleShape
  val Pill: Shape = CircleShape
  val Chip: Shape = CircleShape
  val Badge: Shape = RoundedCornerShape(10.dp)
  val MicroBadge: Shape = RoundedCornerShape(6.dp)
  val FabLens: Shape = CircleShape
  val SheetTop: Shape = RoundedCornerShape(
    topStart = 28.dp,
    topEnd = 28.dp,
    bottomEnd = 0.dp,
    bottomStart = 0.dp
  )
}

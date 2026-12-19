package com.example.ui.glass

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Glassmorphic surface roles calibrating translucent clarity, luminous rim borders,
 * and diagonal glass sheen while preserving sharp readability and minimal GPU overdraw.
 */
enum class LiquidGlassRole {
  FLOATING_DOCK,
  ACTIVE_LENS,
  HEADER_CAPSULE,
  CONTENT_CARD,
  ANALYTICS_CARD,
  ACCENT_LENS,
  ELEVATED_SHEET
}

@Immutable
data class LiquidGlassSpec(
  val tintLight: Color,
  val tintDark: Color,
  val sheenAlphaLight: Float,
  val sheenAlphaDark: Float
)

object LiquidGlassSpecs {
  fun forRole(role: LiquidGlassRole): LiquidGlassSpec = when (role) {
    LiquidGlassRole.FLOATING_DOCK -> LiquidGlassSpec(
      tintLight = Color.White.copy(alpha = 0.72f),
      tintDark = Color(0xFF111A2E).copy(alpha = 0.78f),
      sheenAlphaLight = 0.34f,
      sheenAlphaDark = 0.11f
    )
    LiquidGlassRole.ACTIVE_LENS -> LiquidGlassSpec(
      tintLight = Color(0xFFF0F9FF).copy(alpha = 0.88f),
      tintDark = Color(0xFF1E3A5F).copy(alpha = 0.78f),
      sheenAlphaLight = 0.42f,
      sheenAlphaDark = 0.16f
    )
    LiquidGlassRole.HEADER_CAPSULE -> LiquidGlassSpec(
      tintLight = Color.White.copy(alpha = 0.76f),
      tintDark = Color(0xFF111B2F).copy(alpha = 0.76f),
      sheenAlphaLight = 0.32f,
      sheenAlphaDark = 0.10f
    )
    LiquidGlassRole.CONTENT_CARD -> LiquidGlassSpec(
      tintLight = Color.White.copy(alpha = 0.82f),
      tintDark = Color(0xFF131D32).copy(alpha = 0.72f),
      sheenAlphaLight = 0.28f,
      sheenAlphaDark = 0.09f
    )
    LiquidGlassRole.ANALYTICS_CARD -> LiquidGlassSpec(
      tintLight = Color.White.copy(alpha = 0.82f),
      tintDark = Color(0xFF131E34).copy(alpha = 0.74f),
      sheenAlphaLight = 0.26f,
      sheenAlphaDark = 0.08f
    )
    LiquidGlassRole.ACCENT_LENS -> LiquidGlassSpec(
      tintLight = Color(0xFF38BDF8).copy(alpha = 0.20f),
      tintDark = Color(0xFF0284C7).copy(alpha = 0.32f),
      sheenAlphaLight = 0.26f,
      sheenAlphaDark = 0.14f
    )
    LiquidGlassRole.ELEVATED_SHEET -> LiquidGlassSpec(
      tintLight = Color(0xFFF8FAFC).copy(alpha = 0.92f),
      tintDark = Color(0xFF0F172A).copy(alpha = 0.92f),
      sheenAlphaLight = 0.22f,
      sheenAlphaDark = 0.07f
    )
  }
}

private val LightBackdropBase = Brush.verticalGradient(
  colors = listOf(Color(0xFFEEF4FC), Color(0xFFF8FAFC))
)

private val DarkBackdropBase = Brush.verticalGradient(
  colors = listOf(Color(0xFF070C16), Color(0xFF0D1526))
)

/**
 * Elegant ambient atmospheric background with pre-cached radial aurora orbs.
 * Allocates brushes strictly once per layout size & theme with zero scroll/Choreographer CPU cost.
 */
@Composable
fun LiquidAtmosphericBackground(
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit
) {
  val isDark = isSystemInDarkTheme()

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(if (isDark) DarkBackdropBase else LightBackdropBase)
      .drawWithCache {
        val w = size.width
        val h = size.height

        val r1 = (w * 0.82f).coerceAtLeast(1f)
        val r2 = (w * 0.76f).coerceAtLeast(1f)
        val r3 = (w * 0.72f).coerceAtLeast(1f)

        val orb1Colors = if (!isDark) {
          listOf(Color(0xFF7DD3FC).copy(alpha = 0.46f), Color(0xFF38BDF8).copy(alpha = 0.14f), Color.Transparent)
        } else {
          listOf(Color(0xFF0284C7).copy(alpha = 0.30f), Color(0xFF0369A1).copy(alpha = 0.10f), Color.Transparent)
        }
        val orb2Colors = if (!isDark) {
          listOf(Color(0xFFC7D2FE).copy(alpha = 0.42f), Color(0xFFA5B4FC).copy(alpha = 0.12f), Color.Transparent)
        } else {
          listOf(Color(0xFF4F46E5).copy(alpha = 0.24f), Color(0xFF3730A3).copy(alpha = 0.08f), Color.Transparent)
        }
        val orb3Colors = if (!isDark) {
          listOf(Color(0xFFA5F3FC).copy(alpha = 0.40f), Color(0xFF67E8F9).copy(alpha = 0.10f), Color.Transparent)
        } else {
          listOf(Color(0xFF0D9488).copy(alpha = 0.20f), Color(0xFF115E59).copy(alpha = 0.06f), Color.Transparent)
        }

        val brush1 = Brush.radialGradient(colors = orb1Colors, center = Offset.Zero, radius = r1)
        val brush2 = Brush.radialGradient(colors = orb2Colors, center = Offset.Zero, radius = r2)
        val brush3 = Brush.radialGradient(colors = orb3Colors, center = Offset.Zero, radius = r3)

        val c1x = w * 0.88f
        val c1y = h * 0.12f
        val c2x = w * 0.08f
        val c2y = h * (if (isDark) 0.47f else 0.43f)
        val c3x = w * 0.76f
        val c3y = h * 0.87f

        onDrawBehind {
          translate(left = c1x, top = c1y) {
            drawCircle(brush = brush1, radius = r1, center = Offset.Zero)
          }
          translate(left = c2x, top = c2y) {
            drawCircle(brush = brush2, radius = r2, center = Offset.Zero)
          }
          translate(left = c3x, top = c3y) {
            drawCircle(brush = brush3, radius = r3, center = Offset.Zero)
          }
        }
      },
    content = content
  )
}

/**
 * Minimal frosted glassmorphic surface backed by native circular/rounded shapes,
 * balanced translucent tint, subtle top-edge highlight, and crisp hairline border.
 */
@Composable
fun LiquidGlassSurface(
  modifier: Modifier = Modifier,
  shape: Shape = GlassShapes.CardMedium,
  role: LiquidGlassRole = LiquidGlassRole.CONTENT_CARD,
  backgroundColor: Color? = null,
  borderColor: Color? = null,
  waterGlowColor: Color? = null,
  shadowElevation: Dp = 8.dp,
  content: @Composable BoxScope.() -> Unit
) {
  val isDark = isSystemInDarkTheme()
  val spec = remember(role) { LiquidGlassSpecs.forRole(role) }

  val resolvedBg = backgroundColor ?: if (isDark) spec.tintDark else spec.tintLight
  val sheenAlpha = if (isDark) spec.sheenAlphaDark else spec.sheenAlphaLight
  val spotColor = waterGlowColor ?: if (isDark) Color(0x50000000) else Color(0x140F172A)

  val borderStroke = remember(isDark, borderColor) {
    val brush = if (borderColor != null) {
      Brush.verticalGradient(
        colors = listOf(borderColor, borderColor.copy(alpha = 0.55f))
      )
    } else {
      Brush.verticalGradient(
        colors = listOf(
          Color.White.copy(alpha = if (isDark) 0.24f else 0.92f),
          Color.White.copy(alpha = if (isDark) 0.08f else 0.48f)
        )
      )
    }
    BorderStroke(0.9.dp, brush)
  }

  Box(
    modifier = modifier
      .then(
        if (shadowElevation > 0.dp) {
          Modifier.shadow(
            elevation = shadowElevation,
            shape = shape,
            ambientColor = if (isDark) Color(0x45000000) else Color(0x100F172A),
            spotColor = spotColor
          )
        } else {
          Modifier
        }
      )
      .clip(shape)
      .background(resolvedBg)
      .drawWithCache {
        val sheenBrush = Brush.verticalGradient(
          colors = listOf(
            Color.White.copy(alpha = sheenAlpha * 0.65f),
            Color.Transparent
          ),
          startY = 0f,
          endY = (size.height * 0.45f).coerceAtLeast(1f)
        )
        onDrawBehind {
          drawRect(brush = sheenBrush)
        }
      }
      .border(border = borderStroke, shape = shape),
    content = content
  )
}

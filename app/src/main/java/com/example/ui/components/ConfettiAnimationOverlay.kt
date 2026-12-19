package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.glass.GlassShapes
import com.example.ui.glass.LiquidGlassRole
import com.example.ui.glass.LiquidGlassSurface
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.DarkTextPrimary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private enum class ConfettiShape {
  RECTANGLE,
  CIRCLE,
  STAR,
  DIAMOND
}

private class ConfettiParticle(
  var x: Float,
  var y: Float,
  var vx: Float,
  var vy: Float,
  var width: Float,
  var height: Float,
  var rotation: Float,
  var rotationSpeed: Float,
  var wobblePhase: Float,
  var wobbleSpeed: Float,
  val color: Color,
  val shape: ConfettiShape,
  var alpha: Float = 1f
)

/**
 * Delightful, smooth Confetti Animation Overlay.
 * Triggers 130 dual-cannon physics particles with 3D fluttering,
 * ambient air wobble, and a celebratory frosted glass banner.
 * Optimized to mutate particles in place and invalidate only the Canvas draw scope at 120Hz.
 */
@Composable
fun ConfettiAnimationOverlay(
  isVisible: Boolean,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
  celebrationTitle: String = "Daily Target Complete!",
  celebrationSubtitle: String = "100% of your tasks crushed today. Outstanding focus!"
) {
  if (!isVisible) return

  var canvasSize by remember { mutableStateOf(IntSize.Zero) }
  val particles = remember { ArrayList<ConfettiParticle>(130) }
  var frameTick by remember { mutableLongStateOf(0L) }

  val bannerScale = remember { Animatable(0.8f) }
  val isDark = isSystemInDarkTheme()

  val confettiColors = remember {
    listOf(
      Color(0xFFFBBF24), // Vibrant Gold
      Color(0xFF38BDF8), // Electric Cyan
      Color(0xFFA855F7), // Radiant Purple
      Color(0xFF10B981), // Emerald Green
      Color(0xFFF43F5E), // Rose Pink
      Color(0xFF6366F1), // Indigo
      Color(0xFFFFFFFF)  // Pearlescent White
    )
  }

  val bannerBorderBrush = remember {
    Brush.linearGradient(
      listOf(
        Color(0xFFFBBF24).copy(alpha = 0.85f),
        Color(0xFF38BDF8).copy(alpha = 0.65f),
        Color(0xFFA855F7).copy(alpha = 0.75f)
      )
    )
  }

  val trophyBgBrush = remember {
    Brush.linearGradient(
      listOf(Color(0xFFFBBF24), Color(0xFFF59E0B))
    )
  }

  // Initialize and run the physics simulation loop
  LaunchedEffect(isVisible) {
    bannerScale.animateTo(
      targetValue = 1f,
      animationSpec = tween(durationMillis = 400)
    )

    // Wait for canvas measurement if needed
    val width = if (canvasSize.width > 0) canvasSize.width.toFloat() else 1080f
    val height = if (canvasSize.height > 0) canvasSize.height.toFloat() else 1920f

    particles.clear()
    val random = Random(System.currentTimeMillis())
    val particleCount = 130

    for (i in 0 until particleCount) {
      val isLeftCannon = i % 2 == 0
      val startX = if (isLeftCannon) width * 0.15f else width * 0.85f
      val startY = height * 0.80f

      // Angles shooting up and inward
      val angleDeg = if (isLeftCannon) {
        random.nextDouble(45.0, 75.0)
      } else {
        random.nextDouble(105.0, 135.0)
      }
      val speed = random.nextDouble(1000.0, 1750.0).toFloat()
      val rad = Math.toRadians(angleDeg)
      val vx = (speed * cos(rad)).toFloat()
      val vy = -(speed * sin(rad)).toFloat()

      val shape = when (random.nextInt(4)) {
        0 -> ConfettiShape.RECTANGLE
        1 -> ConfettiShape.CIRCLE
        2 -> ConfettiShape.DIAMOND
        else -> ConfettiShape.STAR
      }

      val particleWidth = random.nextDouble(10.0, 22.0).toFloat()
      val particleHeight = if (shape == ConfettiShape.RECTANGLE) random.nextDouble(14.0, 28.0).toFloat() else particleWidth

      particles.add(
        ConfettiParticle(
          x = startX,
          y = startY,
          vx = vx,
          vy = vy,
          width = particleWidth,
          height = particleHeight,
          rotation = random.nextFloat() * 360f,
          rotationSpeed = random.nextDouble(-400.0, 400.0).toFloat(),
          wobblePhase = random.nextFloat() * 6.28f,
          wobbleSpeed = random.nextDouble(4.0, 10.0).toFloat(),
          color = confettiColors[random.nextInt(confettiColors.size)],
          shape = shape,
          alpha = 1f
        )
      )
    }

    // Run frame-by-frame simulation for ~3.8 seconds
    var lastTimeNanos = 0L
    var elapsedSeconds = 0f
    val totalDuration = 3.8f

    while (elapsedSeconds < totalDuration) {
      withFrameNanos { nowNanos ->
        if (lastTimeNanos != 0L) {
          val dt = ((nowNanos - lastTimeNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
          elapsedSeconds += dt

          // Physics update
          val gravity = 950f
          val drag = 0.985f

          // Fade out during the last 0.8 seconds
          val remainingTime = totalDuration - elapsedSeconds
          val globalAlpha = (remainingTime / 0.8f).coerceIn(0f, 1f)

          for (idx in 0 until particles.size) {
            val p = particles[idx]
            p.vy += gravity * dt
            p.vx *= drag
            p.vy *= drag

            p.wobblePhase += p.wobbleSpeed * dt
            val airWobbleX = sin(p.wobblePhase) * 45f * dt

            p.x += (p.vx * dt) + airWobbleX
            p.y += p.vy * dt
            p.rotation += p.rotationSpeed * dt
            p.alpha = globalAlpha
          }
          frameTick = nowNanos
        }
        lastTimeNanos = nowNanos
      }
    }

    onDismiss()
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .onSizeChanged { canvasSize = it },
    contentAlignment = Alignment.TopCenter
  ) {
    // 1. Confetti Particle Canvas (Only draw scope reads frameTick)
    Canvas(modifier = Modifier.fillMaxSize()) {
      @Suppress("UNUSED_VARIABLE")
      val tick = frameTick
      val maxH = size.height + 50f
      for (idx in 0 until particles.size) {
        val p = particles[idx]
        if (p.y > maxH || p.alpha <= 0f) continue

        // 3D tumbling flutter factor: cos(wobblePhase) scales horizontal dimension
        val flutterScale = cos(p.wobblePhase)
        val drawnWidth = (p.width * kotlin.math.abs(flutterScale)).coerceAtLeast(2f)

        rotate(degrees = p.rotation, pivot = Offset(p.x, p.y)) {
          when (p.shape) {
            ConfettiShape.RECTANGLE -> {
              drawRect(
                color = p.color,
                topLeft = Offset(p.x - drawnWidth / 2f, p.y - p.height / 2f),
                size = Size(drawnWidth, p.height),
                alpha = p.alpha
              )
            }
            ConfettiShape.CIRCLE -> {
              drawCircle(
                color = p.color,
                radius = drawnWidth / 2f,
                center = Offset(p.x, p.y),
                alpha = p.alpha
              )
            }
            ConfettiShape.DIAMOND, ConfettiShape.STAR -> {
              drawRect(
                color = p.color,
                topLeft = Offset(p.x - drawnWidth / 2f, p.y - drawnWidth / 2f),
                size = Size(drawnWidth, drawnWidth),
                alpha = p.alpha
              )
            }
          }
        }
      }
    }

    // 2. Celebratory Liquid Glass Banner
    LiquidGlassSurface(
      modifier = Modifier
        .padding(top = 70.dp, start = 20.dp, end = 20.dp)
        .graphicsLayer {
          val s = bannerScale.value
          scaleX = s
          scaleY = s
        },
      shape = GlassShapes.CardLarge,
      role = LiquidGlassRole.ELEVATED_SHEET,
      waterGlowColor = Color(0xFFFBBF24).copy(alpha = 0.35f),
      shadowElevation = 16.dp
    ) {
      Box(
        modifier = Modifier
          .border(
            width = 1.4.dp,
            brush = bannerBorderBrush,
            shape = GlassShapes.CardLarge
          )
          .clickable(onClick = onDismiss)
          .padding(horizontal = 20.dp, vertical = 18.dp)
          .testTag("celebration_confetti_banner")
      ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f)
        ) {
          // Sparkling Trophy badge
          Box(
            modifier = Modifier
              .size(46.dp)
              .clip(CircleShape)
              .background(trophyBgBrush),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Filled.AutoAwesome,
              contentDescription = "Celebration",
              tint = Color.White,
              modifier = Modifier.size(24.dp)
            )
          }

          Spacer(modifier = Modifier.width(14.dp))

          Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = celebrationTitle,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (isDark) DarkTextPrimary else TextPrimary
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "100%",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = AccentGreen
              )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = celebrationSubtitle,
              fontSize = 12.sp,
              color = if (isDark) Color(0xFFCBD5E1) else TextSecondary,
              maxLines = 2
            )
          }
        }

        IconButton(
          onClick = onDismiss,
          modifier = Modifier.size(28.dp)
        ) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "Dismiss",
            tint = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
            modifier = Modifier.size(18.dp)
          )
        }
      }
      }
    }
  }
}

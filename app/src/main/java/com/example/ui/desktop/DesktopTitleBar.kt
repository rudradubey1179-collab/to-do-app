package com.example.ui.desktop

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.KeyboardCommandKey
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.sync.SyncConnectionState
import com.example.ui.glass.ContinuousSquircleShape
import com.example.ui.glass.GlassShapes
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.DarkTextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Windows-native Frameless Acrylic / Mica Title Bar.
 *
 * Implements:
 * 1. Borderless window drag region with seamless desktop chrome integration.
 * 2. Active peer sync indicator: glowing teal pulse when synchronized with mobile.
 * 3. Quick Command Palette trigger (`Ctrl + K`).
 * 4. Windows standard system control cluster (Minimize, Maximize/Restore, Close).
 */
@Composable
fun DesktopTitleBar(
  syncState: SyncConnectionState,
  isMaximized: Boolean = false,
  onOpenCommandPalette: () -> Unit = {},
  onMinimize: () -> Unit = {},
  onToggleMaximize: () -> Unit = {},
  onClose: () -> Unit = {},
  modifier: Modifier = Modifier
) {
  val isConnected = syncState is SyncConnectionState.Connected
  val peerLabel = when (syncState) {
    is SyncConnectionState.Connected -> "Synced: ${syncState.peerName} (${syncState.latencyMs}ms)"
    is SyncConnectionState.Listening -> "LAN Listening (${syncState.port})"
    is SyncConnectionState.Discovering -> "Searching LAN..."
    is SyncConnectionState.Error -> "Sync Error"
    SyncConnectionState.Disconnected -> "Peer Offline"
  }

  val syncGlowAlpha by animateFloatAsState(
    targetValue = if (isConnected) 1.0f else 0.4f,
    animationSpec = spring(stiffness = Spring.StiffnessLow),
    label = "syncGlow"
  )

  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(40.dp)
      .background(Color(0xFF090E17).copy(alpha = 0.88f))
      .drawWithCache {
        val bottomBorderBrush = Brush.horizontalGradient(
          listOf(
            Color.White.copy(alpha = 0.05f),
            Color.White.copy(alpha = 0.18f),
            Color(0xFF38BDF8).copy(alpha = 0.25f),
            Color.White.copy(alpha = 0.05f)
          )
        )
        onDrawBehind {
          drawLine(
            brush = bottomBorderBrush,
            start = Offset(0f, size.height),
            end = Offset(size.width, size.height),
            strokeWidth = 1.dp.toPx()
          )
        }
      }
      .padding(horizontal = 12.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxSize(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      // Left: Horological Branding + Active Cloud/LAN Sync Indicator
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        // App emblem
        Box(
          modifier = Modifier
            .size(16.dp)
            .clip(CircleShape)
            .background(
              Brush.radialGradient(
                listOf(Color(0xFF38BDF8), Color(0xFF2563EB))
              )
            )
        )

        Text(
          text = "AURA WORKSTATION",
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 1.6.sp,
          color = Color(0xFF38BDF8)
        )

        // Peer-to-Peer Wi-Fi Live Sync Status Badge
        Box(
          modifier = Modifier
            .clip(GlassShapes.Badge)
            .background(
              if (isConnected) Color(0xFF10B981).copy(alpha = 0.16f)
              else Color.White.copy(alpha = 0.06f)
            )
            .border(
              0.5.dp,
              if (isConnected) Color(0xFF10B981).copy(alpha = 0.40f) else Color.White.copy(alpha = 0.12f),
              GlassShapes.Badge
            )
            .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
          ) {
            Box(
              modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(if (isConnected) Color(0xFF10B981) else Color(0xFF94A3B8))
                .graphicsLayer {
                  alpha = syncGlowAlpha
                }
            )

            Icon(
              imageVector = if (isConnected) Icons.Filled.Wifi else Icons.Filled.WifiOff,
              contentDescription = null,
              tint = if (isConnected) Color(0xFF10B981) else Color(0xFF94A3B8),
              modifier = Modifier.size(11.dp)
            )

            Text(
              text = peerLabel,
              fontSize = 10.sp,
              fontWeight = FontWeight.Medium,
              color = if (isConnected) Color(0xFF34D399) else TextSecondary
            )
          }
        }
      }

      // Center: Global Command Palette Quick Trigger (Ctrl + K)
      Box(
        modifier = Modifier
          .clip(ContinuousSquircleShape(10.dp))
          .background(Color.White.copy(alpha = 0.06f))
          .border(0.5.dp, Color.White.copy(alpha = 0.14f), ContinuousSquircleShape(10.dp))
          .clickable { onOpenCommandPalette() }
          .padding(horizontal = 14.dp, vertical = 4.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Icon(
            imageVector = Icons.Filled.Search,
            contentDescription = "Search",
            tint = Color(0xFF94A3B8),
            modifier = Modifier.size(13.dp)
          )
          Text(
            text = "Type a command or search topics...",
            fontSize = 11.sp,
            color = Color(0xFF94A3B8)
          )
          Box(
            modifier = Modifier
              .clip(GlassShapes.MicroBadge)
              .background(Color.White.copy(alpha = 0.10f))
              .padding(horizontal = 5.dp, vertical = 1.dp)
          ) {
            Text(
              text = "Ctrl + K",
              fontSize = 9.sp,
              fontWeight = FontWeight.Bold,
              color = Color(0xFFCBD5E1)
            )
          }
        }
      }

      // Right: Windows Window Controls (Minimize, Maximize, Close)
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        DesktopWindowControlButton(
          icon = Icons.Filled.Minimize,
          contentDescription = "Minimize",
          onClick = onMinimize
        )
        DesktopWindowControlButton(
          icon = Icons.Filled.CropSquare,
          contentDescription = if (isMaximized) "Restore" else "Maximize",
          onClick = onToggleMaximize
        )
        DesktopWindowControlButton(
          icon = Icons.Filled.Close,
          contentDescription = "Close",
          isClose = true,
          onClick = onClose
        )
      }
    }
  }
}

@Composable
private fun DesktopWindowControlButton(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  contentDescription: String,
  isClose: Boolean = false,
  onClick: () -> Unit
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isHovered by interactionSource.collectIsHoveredAsState()

  val hoverBg = if (isClose) {
    if (isHovered) Color(0xFFE11D48) else Color.Transparent
  } else {
    if (isHovered) Color.White.copy(alpha = 0.10f) else Color.Transparent
  }

  Box(
    modifier = Modifier
      .size(width = 36.dp, height = 28.dp)
      .clip(GlassShapes.MicroBadge)
      .background(hoverBg)
      .clickable(
        interactionSource = interactionSource,
        indication = null,
        onClick = onClick
      ),
    contentAlignment = Alignment.Center
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = if (isClose && isHovered) Color.White else Color(0xFFCBD5E1),
      modifier = Modifier.size(13.dp)
    )
  }
}

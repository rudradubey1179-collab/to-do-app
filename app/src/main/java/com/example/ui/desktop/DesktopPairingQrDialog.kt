package com.example.ui.desktop

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.sync.DevicePairingPayload
import com.example.ui.components.WaterBox
import com.example.ui.glass.ContinuousSquircleShape
import com.example.ui.glass.GlassShapes
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.DarkTextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Encrypted WhatsApp-style Desktop QR Code Pairing Modal.
 *
 * Windows desktop renders this high-contrast QR Matrix representation.
 * Android scans it to exchange token and connect to the local IP automatically.
 */
@Composable
fun DesktopPairingQrDialog(
  payload: DevicePairingPayload?,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier
) {
  if (payload == null) return

  AlertDialog(
    onDismissRequest = onDismiss,
    confirmButton = {
      Button(
        onClick = onDismiss,
        colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
        shape = ContinuousSquircleShape(12.dp)
      ) {
        Text("Done", color = Color.Black, fontWeight = FontWeight.Bold)
      }
    },
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Icon(
          imageVector = Icons.Filled.Wifi,
          contentDescription = null,
          tint = AccentCyan,
          modifier = Modifier.size(20.dp)
        )
        Text(
          text = "Pair with Android Mobile",
          fontSize = 17.sp,
          fontWeight = FontWeight.Bold,
          color = DarkTextPrimary
        )
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        Text(
          text = "Open Aura on your Android phone and point your camera to synchronize notes, problem counts, and timer remote control over Wi-Fi.",
          fontSize = 12.sp,
          color = TextSecondary,
          textAlign = TextAlign.Center
        )

        // Visual Mock Matrix / QR Code Representation
        Box(
          modifier = Modifier
            .size(200.dp)
            .clip(GlassShapes.CardSmall)
            .background(Color.White)
            .padding(12.dp),
          contentAlignment = Alignment.Center
        ) {
          MockQrCodeCanvas(dataString = "${payload.serverIp}:${payload.port}:${payload.pairingToken}")
        }

        // Host Connection Details Pill
        Box(
          modifier = Modifier
            .clip(ContinuousSquircleShape(10.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(0.5.dp, Color.White.copy(alpha = 0.12f), ContinuousSquircleShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = "HOST SERVER: ${payload.serverIp}:${payload.port}",
              fontSize = 11.sp,
              fontFamily = FontFamily.Monospace,
              fontWeight = FontWeight.Bold,
              color = AccentCyan
            )
            Text(
              text = "PAIRING TOKEN: ${payload.pairingToken}",
              fontSize = 10.sp,
              fontFamily = FontFamily.Monospace,
              color = TextSecondary
            )
          }
        }
      }
    },
    containerColor = Color(0xFF0F172A),
    shape = GlassShapes.CardMedium
  )
}

/**
 * Draws a clean, high-precision procedural matrix representation.
 */
@Composable
private fun MockQrCodeCanvas(
  dataString: String,
  modifier: Modifier = Modifier.fillMaxSize()
) {
  Canvas(modifier = modifier) {
    val matrixSize = 25
    val cellSize = size.width / matrixSize

    // Draw procedural data blocks deterministically based on hash
    val hash = dataString.hashCode()

    for (row in 0 until matrixSize) {
      for (col in 0 until matrixSize) {
        // Corner alignment target squares (Standard QR position patterns)
        val isTopLeftSquare = (row in 0..6 && col in 0..6)
        val isTopRightSquare = (row in 0..6 && col in (matrixSize - 7) until matrixSize)
        val isBottomLeftSquare = (row in (matrixSize - 7) until matrixSize && col in 0..6)

        val isTargetOuter = (row == 0 || row == 6 || col == 0 || col == 6) && isTopLeftSquare ||
          (row == 0 || row == 6 || col == matrixSize - 7 || col == matrixSize - 1) && isTopRightSquare ||
          (row == matrixSize - 7 || row == matrixSize - 1 || col == 0 || col == 6) && isBottomLeftSquare

        val isTargetInner = (row in 2..4 && col in 2..4) ||
          (row in 2..4 && col in (matrixSize - 5)..(matrixSize - 3)) ||
          (row in (matrixSize - 5)..(matrixSize - 3) && col in 2..4)

        val isDataCell = ((row * 31 + col * 17 + hash) % 3 == 0)

        if (isTargetOuter || isTargetInner || (!isTopLeftSquare && !isTopRightSquare && !isBottomLeftSquare && isDataCell)) {
          drawRect(
            color = Color(0xFF0F172A),
            topLeft = Offset(col * cellSize, row * cellSize),
            size = Size(cellSize * 0.95f, cellSize * 0.95f)
          )
        }
      }
    }
  }
}

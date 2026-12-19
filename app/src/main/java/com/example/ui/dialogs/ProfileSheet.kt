package com.example.ui.dialogs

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
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.sync.AuraSyncEngine
import com.example.data.sync.DiscoveredPeer
import com.example.data.sync.LocalProfile
import com.example.data.sync.SyncConnectionState

/**
 * Apple x One UI Minimal Profile Sheet.
 *
 * Strictly obeys:
 * - 60-30-10 tonal hierarchy (Obsidian #0A0A0C / #141417 / #1C1C21 vs Light #F4F4F6 / #FFFFFF / #FAFAFC)
 * - Single accent: System Blue (#0A84FF dark / #007AFF light)
 * - Concentric Radius Law (R_inner = max(0, R_outer - padding))
 * - Zero gradients, zero "sync/backup/recover" labels, zero unsolicited blurbs
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSheet(
  sheetState: SheetState,
  profile: LocalProfile,
  connectionState: SyncConnectionState,
  discoveredPeers: List<DiscoveredPeer>,
  lastHostIp: String,
  onUpdateDisplayName: (String) -> Unit,
  onConnectPeer: (hostIp: String, port: Int, code: String) -> Unit,
  onDisconnectPeer: () -> Unit,
  onDismiss: () -> Unit
) {
  val isDark = isSystemInDarkTheme()

  // Strict Apple x One UI Palette
  val sheetCanvas = if (isDark) Color(0xFF0A0A0C) else Color(0xFFF4F4F6)
  val cardLevel1 = if (isDark) Color(0xFF141417) else Color(0xFFFFFFFF)
  val cardLevel2 = if (isDark) Color(0xFF1C1C21) else Color(0xFFFAFAFC)
  val hairline = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
  val activeHairline = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.12f)
  val primaryInk = if (isDark) Color(0xFFF5F5F7) else Color(0xFF111114)
  val secondaryInk = if (isDark) Color(0xFF98989F) else Color(0xFF63636B)
  val tertiaryInk = if (isDark) Color(0xFF5E5E66) else Color(0xFF9A9AA3)
  val systemBlue = if (isDark) Color(0xFF0A84FF) else Color(0xFF007AFF)
  val systemGreen = Color(0xFF30D158)
  val systemRed = Color(0xFFFF453A)

  var nameDraft by remember(profile.displayName) { mutableStateOf(profile.displayName) }
  var selectedIp by remember {
    mutableStateOf(discoveredPeers.firstOrNull()?.ip ?: lastHostIp)
  }
  var selectedPort by remember {
    mutableStateOf(discoveredPeers.firstOrNull()?.port ?: AuraSyncEngine.TCP_SYNC_PORT)
  }
  var ipEditedManually by remember { mutableStateOf(false) }
  var codeDraft by remember { mutableStateOf("") }

  val firstDiscoveredIp = discoveredPeers.firstOrNull()?.ip
  val firstDiscoveredPort = discoveredPeers.firstOrNull()?.port
  androidx.compose.runtime.LaunchedEffect(firstDiscoveredIp, firstDiscoveredPort, lastHostIp) {
    if (ipEditedManually) return@LaunchedEffect
    if (!firstDiscoveredIp.isNullOrBlank()) {
      selectedIp = firstDiscoveredIp
      selectedPort = firstDiscoveredPort ?: AuraSyncEngine.TCP_SYNC_PORT
    } else if (selectedIp.isBlank() && lastHostIp.isNotBlank()) {
      selectedIp = lastHostIp
    }
  }

  val isConnected = connectionState is SyncConnectionState.Connected
  val isConnecting = connectionState is SyncConnectionState.Discovering

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = sheetCanvas,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    dragHandle = {
      Box(
        modifier = Modifier
          .padding(top = 12.dp, bottom = 6.dp)
          .size(width = 36.dp, height = 4.dp)
          .clip(CircleShape)
          .background(if (isDark) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.16f))
      )
    }
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 32.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      // Top Header Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Profile",
          fontSize = 24.sp,
          fontWeight = FontWeight.SemiBold,
          letterSpacing = (-0.5).sp,
          color = primaryInk
        )

        IconButton(
          onClick = onDismiss,
          modifier = Modifier.testTag("btn_close_profile")
        ) {
          Icon(
            imageVector = Icons.Outlined.Close,
            contentDescription = "Close",
            tint = secondaryInk,
            modifier = Modifier.size(20.dp)
          )
        }
      }

      // Identity Card (Outer 24dp, Padding 16dp -> Inner elements 12dp/Circle)
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(24.dp))
          .background(cardLevel1)
          .border(1.dp, hairline, RoundedCornerShape(24.dp))
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          Box(
            modifier = Modifier
              .size(48.dp)
              .clip(CircleShape)
              .background(systemBlue.copy(alpha = 0.12f))
              .border(1.dp, systemBlue.copy(alpha = 0.24f), CircleShape),
            contentAlignment = Alignment.Center
          ) {
            if (nameDraft.isNotBlank()) {
              Text(
                text = nameDraft.trim().first().uppercase(),
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = systemBlue
              )
            } else {
              Icon(
                imageVector = Icons.Outlined.Person,
                contentDescription = "Profile",
                tint = systemBlue,
                modifier = Modifier.size(22.dp)
              )
            }
          }

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = nameDraft.trim().ifBlank { profile.deviceName },
              fontSize = 16.sp,
              fontWeight = FontWeight.SemiBold,
              color = primaryInk
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = profile.deviceName,
              fontSize = 13.sp,
              color = secondaryInk
            )
          }
        }

        OutlinedTextField(
          value = nameDraft,
          onValueChange = {
            nameDraft = it
            onUpdateDisplayName(it)
          },
          singleLine = true,
          placeholder = {
            Text(
              text = "Name",
              fontSize = 14.sp,
              color = tertiaryInk
            )
          },
          textStyle = TextStyle(fontSize = 14.sp, color = primaryInk),
          shape = RoundedCornerShape(12.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = systemBlue,
            unfocusedBorderColor = hairline,
            focusedContainerColor = cardLevel2,
            unfocusedContainerColor = cardLevel2,
            cursorColor = systemBlue
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("input_profile_name")
        )
      }

      // Windows Device Connection Card (Outer 24dp, Padding 16dp)
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(24.dp))
          .background(cardLevel1)
          .border(1.dp, hairline, RoundedCornerShape(24.dp))
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Icon(
              imageVector = Icons.Outlined.Computer,
              contentDescription = "Windows",
              tint = secondaryInk,
              modifier = Modifier.size(18.dp)
            )
            Text(
              text = "Windows",
              fontSize = 15.sp,
              fontWeight = FontWeight.SemiBold,
              color = primaryInk
            )
          }

          // Status Pill
          val statusDotColor = when {
            isConnected -> systemGreen
            isConnecting -> systemBlue
            connectionState is SyncConnectionState.Error -> systemRed
            else -> tertiaryInk
          }
          val statusText = when (connectionState) {
            is SyncConnectionState.Connected -> "Connected"
            is SyncConnectionState.Discovering -> "Connecting"
            is SyncConnectionState.Error -> connectionState.message
            else -> "Offline"
          }

          Row(
            modifier = Modifier
              .clip(CircleShape)
              .background(
                if (isConnected) systemGreen.copy(alpha = 0.12f)
                else cardLevel2
              )
              .border(1.dp, hairline, CircleShape)
              .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Box(
              modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(statusDotColor)
            )
            Text(
              text = statusText,
              fontSize = 12.sp,
              fontWeight = FontWeight.Medium,
              color = when {
                isConnected -> systemGreen
                connectionState is SyncConnectionState.Error -> systemRed
                else -> secondaryInk
              }
            )
          }
        }

        if (isConnected && connectionState is SyncConnectionState.Connected) {
          // Connected Peer Card (Concentric: 24dp outer - 16dp parent padding -> 12dp inner tile)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(cardLevel2)
              .border(1.dp, hairline, RoundedCornerShape(12.dp))
              .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = connectionState.peerDisplayName.ifBlank { connectionState.peerName },
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = primaryInk
              )
              if (connectionState.peerIp.isNotBlank()) {
                Text(
                  text = connectionState.peerIp,
                  fontSize = 12.sp,
                  color = secondaryInk,
                  style = TextStyle(fontFeatureSettings = "tnum")
                )
              }
            }

            ProfileTactilePill(
              label = "Disconnect",
              containerColor = systemRed.copy(alpha = 0.12f),
              contentColor = systemRed,
              onClick = onDisconnectPeer,
              modifier = Modifier.testTag("btn_disconnect_windows")
            )
          }
        } else {
          // Discovered nearby Windows devices on same Wi-Fi
          AnimatedVisibility(
            visible = discoveredPeers.isNotEmpty(),
            enter = fadeIn(),
            exit = fadeOut()
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(cardLevel2)
                .border(1.dp, hairline, RoundedCornerShape(12.dp))
            ) {
              discoveredPeers.forEachIndexed { idx, peer ->
                val isSelected = selectedIp == peer.ip
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                      ipEditedManually = true
                      selectedIp = peer.ip
                      selectedPort = peer.port
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.Wifi,
                      contentDescription = "Wi-Fi",
                      tint = if (isSelected) systemBlue else secondaryInk,
                      modifier = Modifier.size(16.dp)
                    )
                    Column {
                      Text(
                        text = peer.displayName.ifBlank { peer.deviceName },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = primaryInk
                      )
                      Text(
                        text = peer.ip,
                        fontSize = 12.sp,
                        color = secondaryInk,
                        style = TextStyle(fontFeatureSettings = "tnum")
                      )
                    }
                  }

                  Box(
                    modifier = Modifier
                      .size(18.dp)
                      .clip(CircleShape)
                      .border(
                        width = if (isSelected) 5.dp else 1.5.dp,
                        color = if (isSelected) systemBlue else activeHairline,
                        shape = CircleShape
                      )
                  )
                }

                if (idx < discoveredPeers.lastIndex) {
                  HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    thickness = 1.dp,
                    color = hairline
                  )
                }
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            OutlinedTextField(
              value = selectedIp,
              onValueChange = {
                ipEditedManually = true
                selectedIp = it
              },
              singleLine = true,
              placeholder = {
                Text(
                  text = "IP Address",
                  fontSize = 14.sp,
                  color = tertiaryInk
                )
              },
              keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Next
              ),
              textStyle = TextStyle(
                fontSize = 14.sp,
                color = primaryInk,
                fontFeatureSettings = "tnum"
              ),
              shape = RoundedCornerShape(12.dp),
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = systemBlue,
                unfocusedBorderColor = hairline,
                focusedContainerColor = cardLevel2,
                unfocusedContainerColor = cardLevel2,
                cursorColor = systemBlue
              ),
              modifier = Modifier
                .weight(1.3f)
                .testTag("input_windows_ip")
            )

            OutlinedTextField(
              value = codeDraft,
              onValueChange = { raw ->
                val digits = raw.filter { it.isDigit() }.take(6)
                codeDraft = digits
              },
              singleLine = true,
              placeholder = {
                Text(
                  text = "Code",
                  fontSize = 14.sp,
                  color = tertiaryInk
                )
              },
              keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
              ),
              keyboardActions = KeyboardActions(
                onDone = {
                  if (codeDraft.length == 6 && !isConnecting) {
                    onConnectPeer(selectedIp, selectedPort, codeDraft)
                  }
                }
              ),
              textStyle = TextStyle(
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = primaryInk,
                fontFeatureSettings = "tnum",
                letterSpacing = 2.sp
              ),
              shape = RoundedCornerShape(12.dp),
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = systemBlue,
                unfocusedBorderColor = hairline,
                focusedContainerColor = cardLevel2,
                unfocusedContainerColor = cardLevel2,
                cursorColor = systemBlue
              ),
              modifier = Modifier
                .weight(1f)
                .testTag("input_pairing_code")
            )
          }

          val canConnect = codeDraft.length == 6 && !isConnecting
          ProfileTactilePill(
            label = if (isConnecting) "Connecting..." else "Connect",
            containerColor = if (canConnect) systemBlue else systemBlue.copy(alpha = 0.35f),
            contentColor = Color.White,
            enabled = canConnect,
            onClick = { onConnectPeer(selectedIp, selectedPort, codeDraft) },
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("btn_connect_windows")
          )
        }
      }
    }
  }
}

@Composable
private fun ProfileTactilePill(
  label: String,
  containerColor: Color,
  contentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (isPressed && enabled) 0.97f else 1f,
    animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium),
    label = "profilePillScale"
  )

  Box(
    modifier = modifier
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
      }
      .clip(CircleShape)
      .background(containerColor)
      .clickable(
        interactionSource = interactionSource,
        indication = null,
        enabled = enabled,
        onClick = onClick
      )
      .padding(horizontal = 18.dp, vertical = 12.dp),
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = label,
      fontSize = 14.sp,
      fontWeight = FontWeight.SemiBold,
      color = contentColor
    )
  }
}
